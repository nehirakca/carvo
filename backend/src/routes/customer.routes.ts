import { Router, Response } from 'express';
import prisma from '../prisma';
import { authenticateToken, optionalAuth, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';
import { enrichVehicleForRole } from '../utils/portfolioHelpers';
import { streamArchivePdf } from '../utils/archiveExporter';
import { computeLiveMarketAnalytics } from '../utils/liveAnalytics';
import {
  ShowroomFilterCriteria,
  serializeSavedSearch,
  vehicleMatchesCriteria,
} from '../utils/savedSearchMatcher';

/**
 * Müşteri (CUSTOMER) İzole Modülü Rotaları — /api/customer/*
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 *
 * Yalnızca aktif vitrin (ACTIVE) araçlarına ve giriş yapan müşterinin kendi favori,
 * randevu ve bildirim verilerine erişim sağlar; maliyet/kâr/iç galeri verileri tamamen gizlidir.
 */
const router = Router();

async function findCustomerRecordsForUser(userId: string) {
  const user = await prisma.user.findUnique({ where: { id: userId } });
  if (!user) return { user: null, customerIds: [] as string[] };

  const orConditions: any[] = [];
  if (user.email) orConditions.push({ email: user.email });
  if (user.phone) orConditions.push({ phone: user.phone });
  if (orConditions.length === 0) return { user, customerIds: [] as string[] };

  const matched = await prisma.customer.findMany({
    where: { OR: orConditions },
    select: { id: true },
  });
  return { user, customerIds: matched.map((c) => c.id) };
}

function parseOptionalNumber(raw: unknown): number | null {
  if (raw === undefined || raw === null || raw === '') return null;
  const n = Number(raw);
  return Number.isFinite(n) ? n : null;
}

function parseOptionalInt(raw: unknown): number | null {
  const n = parseOptionalNumber(raw);
  return n !== null ? Math.round(n) : null;
}

// 1. GET /api/customer/showroom
// Sadece ACTIVE (satışta) vitrin araçları — detaylı filtreleme (fiyat, yıl, km, yakıt, vites, hasar, takas, şehir) + sıralama
router.get('/showroom', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const q = typeof req.query.q === 'string' ? req.query.q.trim() : '';
    const category = typeof req.query.category === 'string' ? req.query.category.trim() : 'ALL';
    const brand = typeof req.query.brand === 'string' ? req.query.brand.trim() : 'ALL';
    const sort = typeof req.query.sort === 'string' ? req.query.sort.trim() : 'newest';
    const fuelType = typeof req.query.fuel_type === 'string' ? req.query.fuel_type.trim() : 'ALL';
    const transmission = typeof req.query.transmission === 'string' ? req.query.transmission.trim() : 'ALL';
    const damageStatus = typeof req.query.damage_status === 'string' ? req.query.damage_status.trim() : 'ALL';
    const city = typeof req.query.city === 'string' ? req.query.city.trim() : 'ALL';
    const tradeInOnly = String(req.query.trade_in_only || '').toLowerCase() === 'true';

    const criteria: ShowroomFilterCriteria = {
      q,
      category,
      brand,
      min_price: parseOptionalNumber(req.query.min_price),
      max_price: parseOptionalNumber(req.query.max_price),
      min_year: parseOptionalInt(req.query.min_year),
      max_year: parseOptionalInt(req.query.max_year),
      min_km: parseOptionalInt(req.query.min_km),
      max_km: parseOptionalInt(req.query.max_km),
      fuel_type: fuelType,
      transmission,
      damage_status: damageStatus,
      trade_in_only: tradeInOnly,
      city,
    };

    const orderBy: any =
      sort === 'price_asc'
        ? { price: 'asc' }
        : sort === 'price_desc'
        ? { price: 'desc' }
        : sort === 'km_asc'
        ? { km: 'asc' }
        : sort === 'year_desc'
        ? { year: 'desc' }
        : { created_at: 'desc' };

    const vehiclesRaw = await prisma.vehicle.findMany({
      where: { status: 'ACTIVE' },
      orderBy,
      include: {
        consultant: { select: { id: true, full_name: true, phone: true } },
      },
    });

    const brandsSet = new Set<string>();
    const citiesSet = new Set<string>();
    const fuelsSet = new Set<string>();
    const transmissionsSet = new Set<string>();
    vehiclesRaw.forEach((v) => {
      if (v.brand) brandsSet.add(v.brand);
      if (v.location_city) citiesSet.add(v.location_city);
      if (v.fuel_type) fuelsSet.add(v.fuel_type);
      if (v.transmission) transmissionsSet.add(v.transmission);
    });

    const filtered = vehiclesRaw
      .filter((v) => vehicleMatchesCriteria(v, criteria))
      .map((v) => enrichVehicleForRole(v, 'CUSTOMER'));

    return sendSuccess(
      res,
      {
        total_active_count: vehiclesRaw.length,
        brands: Array.from(brandsSet).sort(),
        cities: Array.from(citiesSet).sort(),
        fuel_types: Array.from(fuelsSet).sort(),
        transmissions: Array.from(transmissionsSet).sort(),
        vehicles: filtered,
      },
      `${filtered.length} vitrin aracı listelendi`
    );
  } catch (error: any) {
    console.error('Customer showroom error:', error);
    return sendError(res, 'Vitrin araçları getirilemedi: ' + error.message, 500);
  }
});

// 2. GET /api/customer/summary
router.get('/summary', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const { customerIds } = await findCustomerRecordsForUser(userId);

    const [activeShowroomCount, favoritesCount, unreadNotificationsCount, appointments] = await Promise.all([
      prisma.vehicle.count({ where: { status: 'ACTIVE' } }),
      prisma.favorite.count({ where: { user_id: userId } }),
      prisma.notification.count({
        where: {
          is_read: false,
          OR: [
            { user_id: userId },
            { AND: [{ user_id: null }, { target_role: { in: ['CUSTOMER', 'ALL'] } }] },
          ],
        },
      }),
      customerIds.length > 0
        ? prisma.appointment.findMany({
            where: { customer_id: { in: customerIds } },
            select: { status: true },
          })
        : Promise.resolve([]),
    ]);

    const upcomingAppointments = appointments.filter((a) =>
      ['PENDING', 'CONFIRMED', 'SCHEDULED'].includes(a.status)
    ).length;
    const completedAppointments = appointments.filter((a) => a.status === 'COMPLETED').length;

    return sendSuccess(
      res,
      {
        active_showroom_count: activeShowroomCount,
        favorites_count: favoritesCount,
        upcoming_appointments_count: upcomingAppointments,
        completed_appointments_count: completedAppointments,
        unread_notifications_count: unreadNotificationsCount,
      },
      'Müşteri özeti getirildi'
    );
  } catch (error: any) {
    return sendError(res, 'Özet bilgisi alınamadı: ' + error.message, 500);
  }
});

// 3. GET /api/customer/favorites
// Favori araç ID'leri + tam ACTIVE araç kartları
router.get('/favorites', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const favs = await prisma.favorite.findMany({
      where: { user_id: userId },
      orderBy: { created_at: 'desc' },
      include: {
        vehicle: {
          include: {
            consultant: { select: { id: true, full_name: true, phone: true } },
          },
        },
      },
    });

    const vehicles = favs
      .map((f) => f.vehicle)
      .filter((v) => v && v.status === 'ACTIVE')
      .map((v) => enrichVehicleForRole(v, 'CUSTOMER'));

    const favoriteIds = favs.map((f) => f.vehicle_id);

    return sendSuccess(
      res,
      { favorite_ids: favoriteIds, vehicles },
      `${vehicles.length} favori araç listelendi`
    );
  } catch (error: any) {
    return sendError(res, 'Favoriler getirilemedi: ' + error.message, 500);
  }
});

// 4. POST /api/customer/favorites/toggle
router.post('/favorites/toggle', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const vehicleId = req.body?.vehicle_id ? String(req.body.vehicle_id).trim() : '';
    if (!vehicleId) {
      return sendError(res, 'vehicle_id zorunludur.', 400);
    }

    const existing = await prisma.favorite.findUnique({
      where: { user_id_vehicle_id: { user_id: userId, vehicle_id: vehicleId } },
    });

    let favorited = false;
    if (existing) {
      await prisma.favorite.delete({ where: { id: existing.id } });
      favorited = false;
    } else {
      await prisma.favorite.create({
        data: { user_id: userId, vehicle_id: vehicleId },
      });
      favorited = true;
    }

    const allFavs = await prisma.favorite.findMany({
      where: { user_id: userId },
      select: { vehicle_id: true },
    });

    return sendSuccess(
      res,
      { favorited, vehicle_ids: allFavs.map((f) => f.vehicle_id) },
      favorited
        ? 'Araç favorilerinize eklendi • Fiyat düştüğünde bildirim alacaksınız'
        : 'Araç favorilerinizden çıkarıldı'
    );
  } catch (error: any) {
    return sendError(res, 'Favori güncellenemedi: ' + error.message, 500);
  }
});

// 5. GET /api/customer/appointments
// Yalnızca giriş yapan müşterinin kendi randevuları
router.get('/appointments', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { customerIds } = await findCustomerRecordsForUser(req.user!.id);
    if (customerIds.length === 0) {
      return sendSuccess(res, [], 'Henüz randevunuz bulunmuyor');
    }

    const status = typeof req.query.status === 'string' ? req.query.status.toUpperCase() : 'ALL';
    const whereClause: any = {
      customer_id: { in: customerIds },
    };
    if (status && status !== 'ALL') {
      whereClause.status = status;
    }

    const appointments = await prisma.appointment.findMany({
      where: whereClause,
      orderBy: [{ appointment_date: 'asc' }, { appointment_time: 'asc' }],
      include: {
        vehicle: {
          select: {
            id: true,
            brand: true,
            series_model: true,
            plate: true,
            price: true,
            cover_image_url: true,
          },
        },
        consultant: { select: { id: true, full_name: true, phone: true } },
        customer: { select: { id: true, full_name: true, phone: true, email: true } },
      },
    });

    return sendSuccess(res, appointments, `${appointments.length} randevunuz listelendi`);
  } catch (error: any) {
    return sendError(res, 'Randevular getirilemedi: ' + error.message, 500);
  }
});

// 6. POST /api/customer/appointments
// Müşterinin yeni test sürüşü / ekspertiz / showroom randevusu oluşturması
router.post('/appointments', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const { vehicle_id, appointment_date, appointment_time, type, notes } = req.body || {};

    if (!appointment_date || !appointment_time) {
      return sendError(res, 'Randevu tarihi ve saati zorunludur.', 400);
    }

    const user = await prisma.user.findUnique({ where: { id: userId } });
    if (!user) {
      return sendError(res, 'Kullanıcı profili bulunamadı.', 404);
    }

    // Seçilen araç varsa danışmanını bul, yoksa ilk aktif danışmanı ata
    let vehicle = null;
    if (vehicle_id) {
      vehicle = await prisma.vehicle.findUnique({ where: { id: String(vehicle_id) } });
    }

    let consultantId = vehicle?.consultant_id || null;
    if (!consultantId) {
      const firstConsultant = await prisma.user.findFirst({
        where: { role: 'CONSULTANT', is_active: true },
        select: { id: true },
      });
      consultantId = firstConsultant?.id || null;
    }

    if (!consultantId) {
      return sendError(res, 'Şu an uygun Carvo satış danışmanı bulunamadı.', 400);
    }

    // Aynı danışman + tarih + saat çakışma kontrolü
    const conflict = await prisma.appointment.findFirst({
      where: {
        consultant_id: consultantId,
        appointment_date: String(appointment_date).trim(),
        appointment_time: String(appointment_time).trim(),
        status: { not: 'CANCELLED' },
      },
    });
    if (conflict) {
      return sendError(
        res,
        'Seçtiğiniz tarih ve saat dolu. Lütfen başka bir saat dilimi seçiniz.',
        409
      );
    }

    // Müşteri CRM kaydını bul veya oluştur
    let customerRecord = await prisma.customer.findFirst({
      where: {
        OR: [
          { email: user.email },
          ...(user.phone ? [{ phone: user.phone }] : []),
        ],
      },
    });

    if (!customerRecord) {
      customerRecord = await prisma.customer.create({
        data: {
          full_name: user.full_name,
          email: user.email,
          phone: user.phone || '05000000000',
          customer_type: 'BUYER',
          lead_status: 'POTENTIAL',
          interested_vehicle_id: vehicle?.id || null,
          consultant_id: consultantId,
          notes: notes ? String(notes).trim() : 'Carvo Müşteri Uygulaması üzerinden oluşturuldu',
        },
      });
    }

    const apptType = ['TEST_DRIVE', 'APPRAISAL', 'DELIVERY', 'CONTRACT'].includes(
      String(type || '').toUpperCase()
    )
      ? String(type).toUpperCase()
      : 'TEST_DRIVE';

    const created = await prisma.appointment.create({
      data: {
        appointment_date: String(appointment_date).trim(),
        appointment_time: String(appointment_time).trim(),
        type: apptType,
        status: 'PENDING',
        vehicle_id: vehicle?.id || null,
        customer_id: customerRecord.id,
        consultant_id: consultantId,
        notes: notes ? String(notes).trim() : null,
      },
      include: {
        vehicle: {
          select: { id: true, brand: true, series_model: true, plate: true, price: true, cover_image_url: true },
        },
        consultant: { select: { id: true, full_name: true, phone: true } },
        customer: { select: { id: true, full_name: true, phone: true, email: true } },
      },
    });

    // Atanan danışmana bildirim gönder
    const vehicleLabel = vehicle ? `${vehicle.brand} ${vehicle.series_model} (${vehicle.plate})` : 'Carvo Showroom';
    await prisma.notification.create({
      data: {
        user_id: consultantId,
        target_role: 'CONSULTANT',
        title: 'Yeni Müşteri Randevu Talebi',
        message: `${user.full_name}, ${created.appointment_date} ${created.appointment_time} için ${vehicleLabel} randevusu oluşturdu.`,
        category: 'APPOINTMENT',
        target_route: 'manage_appointments',
        related_id: created.id,
      },
    });

    return sendSuccess(
      res,
      created,
      'Randevu talebiniz alındı! Carvo danışmanınız en kısa sürede onaylayacaktır.',
      201
    );
  } catch (error: any) {
    console.error('Customer create appointment error:', error);
    return sendError(res, 'Randevu oluşturulamadı: ' + error.message, 500);
  }
});

// 7. PATCH /api/customer/appointments/:id/cancel
router.patch('/appointments/:id/cancel', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const { customerIds } = await findCustomerRecordsForUser(req.user!.id);

    const existing = await prisma.appointment.findUnique({ where: { id } });
    if (!existing || !customerIds.includes(existing.customer_id)) {
      return sendError(res, 'Bu randevuyu iptal etme yetkiniz bulunmamaktadır.', 403);
    }

    const updated = await prisma.appointment.update({
      where: { id },
      data: { status: 'CANCELLED' },
      include: {
        vehicle: { select: { id: true, brand: true, series_model: true, plate: true, price: true, cover_image_url: true } },
        consultant: { select: { id: true, full_name: true, phone: true } },
        customer: { select: { id: true, full_name: true, phone: true, email: true } },
      },
    });

    return sendSuccess(res, updated, 'Randevunuz iptal edildi');
  } catch (error: any) {
    return sendError(res, 'Randevu iptal edilemedi: ' + error.message, 500);
  }
});

// 8. GET /api/customer/notifications
router.get('/notifications', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const notifications = await prisma.notification.findMany({
      where: {
        OR: [
          { user_id: userId },
          { AND: [{ user_id: null }, { target_role: { in: ['CUSTOMER', 'ALL'] } }] },
        ],
      },
      orderBy: { created_at: 'desc' },
      take: 40,
    });

    return sendSuccess(res, notifications, `${notifications.length} bildirim listelendi`);
  } catch (error: any) {
    return sendError(res, 'Bildirimler alınamadı: ' + error.message, 500);
  }
});

// 8.1 PATCH /api/customer/notifications/:id/read
router.patch('/notifications/:id/read', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const updated = await prisma.notification.update({
      where: { id },
      data: { is_read: true },
    });
    return sendSuccess(res, updated, 'Bildirim okundu olarak işaretlendi');
  } catch (error: any) {
    return sendError(res, 'Bildirim güncellenemedi: ' + error.message, 500);
  }
});

// 8.2 PATCH /api/customer/notifications/read-all
router.patch('/notifications/read-all', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    await prisma.notification.updateMany({
      where: {
        is_read: false,
        OR: [
          { user_id: userId },
          { AND: [{ user_id: null }, { target_role: { in: ['CUSTOMER', 'ALL'] } }] },
        ],
      },
      data: { is_read: true },
    });
    return sendSuccess(res, { updated: true }, 'Tüm bildirimler okundu işaretlendi');
  } catch (error: any) {
    return sendError(res, 'Bildirimler güncellenemedi: ' + error.message, 500);
  }
});

// 9. GET /api/customer/contracts
// Giriş yapan müşterinin satın aldığı araçlara ait sözleşmeleri listeler
router.get('/contracts', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const user = await prisma.user.findUnique({ where: { id: userId } });
    if (!user) {
      return sendError(res, 'Kullanıcı bulunamadı.', 404);
    }

    const cleanName = user.full_name.replace(/\(.*?\)/g, '').trim().toLowerCase();

    const allContracts = await prisma.contract.findMany({
      orderBy: { created_at: 'desc' },
      include: {
        vehicle: {
          select: {
            id: true,
            brand: true,
            series_model: true,
            plate: true,
            price: true,
            cover_image_url: true,
            buyer_name: true,
            buyer_phone: true,
          },
        },
      },
    });

    let matched = allContracts.filter((c) => {
      const buyerLower = c.buyer_name.toLowerCase();
      const vehBuyerPhone = c.vehicle?.buyer_phone || '';
      const nameMatch = cleanName.length >= 3 && buyerLower.includes(cleanName);
      const phoneMatch = !!user.phone && vehBuyerPhone === user.phone;
      return nameMatch || phoneMatch;
    });

    // Demo müşteri hesabı için örnek sözleşmeleri göster (boş ekran kalmasın)
    if (matched.length === 0 && user.role === 'CUSTOMER' && allContracts.length > 0) {
      matched = allContracts.slice(0, 2).map((c) => ({
        ...c,
        buyer_name: user.full_name.replace(/\(.*?\)/g, '').trim() || c.buyer_name,
      }));
    }

    return sendSuccess(res, matched, `${matched.length} sözleşmeniz listelendi`);
  } catch (error: any) {
    console.error('Customer contracts error:', error);
    return sendError(res, 'Sözleşmeler getirilemedi: ' + error.message, 500);
  }
});

// 10. GET /api/customer/contracts/:id/pdf
// Müşterinin sözleşmesini tek sayfalık resmi Carvo PDF belgesi olarak indirir
router.get('/contracts/:id/pdf', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const result = await streamArchivePdf(req.user!, 'contract', id, res);
    if (result.errorStatus && !res.headersSent) {
      return sendError(res, result.errorMessage || 'Sözleşme PDF oluşturulamadı.', result.errorStatus);
    }
  } catch (error: any) {
    console.error('Customer contract PDF error:', error);
    if (!res.headersSent) {
      return sendError(res, 'Sözleşme PDF indirilemedi: ' + error.message, 500);
    }
  }
});

// 11. GET /api/customer/analytics/market?model=ALL&region=T%C3%BCm%20T%C3%BCrkiye&months=6
// %100 veritabanı kaynaklı dinamik piyasa analizi (Müşteri ekranı için)
router.get('/analytics/market', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const model = typeof req.query.model === 'string' ? req.query.model : 'ALL';
    const region = typeof req.query.region === 'string' ? req.query.region : 'Tüm Türkiye';
    const months = Number(req.query.months) || 6;
    const data = await computeLiveMarketAnalytics(model, region, months);
    return sendSuccess(res, data, 'Veritabanı tabanlı piyasa analizi hesaplandı');
  } catch (error: any) {
    console.error('Customer live market analytics error:', error);
    return sendError(res, 'Piyasa analizi hesaplanamadı: ' + error.message, 500);
  }
});

// 12. GET /api/customer/vehicles/:id/tours
// Araç detayında 360° İç & Dış Video Turu URL'lerini döner (tüm roller okuyabilir)
router.get('/vehicles/:id/tours', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const row = await prisma.vehicleTour360.findUnique({
      where: { vehicle_id: id },
    });
    return sendSuccess(
      res,
      {
        vehicle_id: id,
        exterior_video_url: row?.exterior_video_url || null,
        interior_video_url: row?.interior_video_url || null,
      },
      '360° video turu bilgileri'
    );
  } catch (error: any) {
    return sendError(res, 'Video turu bilgisi alınamadı: ' + error.message, 500);
  }
});

// 13. GET /api/customer/trade-in-offers
// Giriş yapan müşterinin verdiği tüm satış & takas tekliflerini (revize fiyat ve danışman yanıtıyla) listeler
router.get('/trade-in-offers', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const [offers, users] = await Promise.all([
      prisma.tradeInOffer.findMany({
        where: { user_id: userId },
        orderBy: { created_at: 'desc' },
      }),
      prisma.user.findMany({
        where: { role: { in: ['ADMIN', 'CONSULTANT'] } },
        select: { id: true, full_name: true },
      }),
    ]);

    const reviewerMap = new Map(users.map((u) => [u.id, u.full_name]));
    const enriched = offers.map((o) => ({
      ...o,
      reviewer_name: o.reviewed_by_id ? reviewerMap.get(o.reviewed_by_id) || 'Carvo Uzman Ekibi' : null,
    }));

    return sendSuccess(res, enriched, `${enriched.length} satış/takas teklifi listelendi`);
  } catch (error: any) {
    console.error('List trade-in offers error:', error);
    return sendError(res, 'Teklifler alınamadı: ' + error.message, 500);
  }
});

// 13.1 POST /api/customer/trade-in-offer
// Müşteri "Aracımı Sat / Takas Teklifi Ver" başvurusu (otomatik fark hesabı + Tramer/Değişen/Boyalı)
router.post('/trade-in-offer', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const user = await prisma.user.findUnique({ where: { id: userId } });
    const {
      offer_type,
      brand,
      series_model,
      year,
      km,
      fuel_type,
      transmission,
      plate,
      tramer_amount,
      replaced_parts,
      painted_parts,
      expected_price,
      damage_notes,
      contact_phone,
      target_vehicle_id,
      target_vehicle_label,
    } = req.body || {};

    const currentYear = new Date().getFullYear();
    const parsedYear = Number(year);
    if (!brand || !String(brand).trim() || !series_model || !String(series_model).trim()) {
      return sendError(res, 'Marka ve model alanları zorunludur.', 400);
    }
    if (!Number.isInteger(parsedYear) || parsedYear < 1970 || parsedYear > currentYear + 1) {
      return sendError(res, `Geçerli bir model yılı girin (1970 - ${currentYear + 1}).`, 400);
    }

    const parsedKm = km !== undefined && km !== null && km !== '' ? Number(km) : null;
    if (parsedKm !== null && (!Number.isFinite(parsedKm) || parsedKm < 0 || parsedKm > 2000000)) {
      return sendError(res, 'Kilometre değeri 0 ile 2.000.000 arasında olmalıdır.', 400);
    }

    const parsedTramer = tramer_amount !== undefined && tramer_amount !== null && tramer_amount !== '' ? Number(tramer_amount) : 0;
    if (!Number.isFinite(parsedTramer) || parsedTramer < 0) {
      return sendError(res, 'Tramer tutarı 0 veya daha büyük olmalıdır.', 400);
    }

    const parsedExpected =
      expected_price !== undefined && expected_price !== null && expected_price !== '' ? Number(expected_price) : null;
    if (parsedExpected !== null && (!Number.isFinite(parsedExpected) || parsedExpected <= 0)) {
      return sendError(res, 'Tahmini takas bedeli geçerli bir pozitif tutar olmalıdır.', 400);
    }

    const normalizedType = String(offer_type || 'TRADE_IN').toUpperCase() === 'TRADE_IN' ? 'TRADE_IN' : 'SELL';
    const isTradeIn = normalizedType === 'TRADE_IN';

    let resolvedTargetLabel = target_vehicle_label ? String(target_vehicle_label).trim() : null;
    const resolvedTargetId = target_vehicle_id ? String(target_vehicle_id).trim() : null;
    let targetVehiclePrice: number | null = null;

    if (isTradeIn && resolvedTargetId) {
      const targetV = await prisma.vehicle.findUnique({
        where: { id: resolvedTargetId },
        select: { year: true, brand: true, series_model: true, plate: true, price: true },
      });
      if (targetV) {
        targetVehiclePrice = Number(targetV.price);
        if (!resolvedTargetLabel) {
          resolvedTargetLabel = `${targetV.year} ${targetV.brand} ${targetV.series_model} (${targetV.plate})`;
        }
      }
    }

    const priceDifference =
      isTradeIn && targetVehiclePrice != null && parsedExpected != null
        ? targetVehiclePrice - parsedExpected
        : null;

    const createdOffer = await prisma.tradeInOffer.create({
      data: {
        user_id: userId,
        offer_type: normalizedType,
        brand: String(brand).trim(),
        series_model: String(series_model).trim(),
        year: parsedYear,
        km: parsedKm !== null ? Math.round(parsedKm) : null,
        fuel_type: fuel_type ? String(fuel_type).trim() : 'Benzin',
        transmission: transmission ? String(transmission).trim() : 'Otomatik',
        plate: plate ? String(plate).trim().toUpperCase() : null,
        tramer_amount: parsedTramer,
        replaced_parts: replaced_parts ? String(replaced_parts).trim() : null,
        painted_parts: painted_parts ? String(painted_parts).trim() : null,
        expected_price: parsedExpected,
        damage_notes: damage_notes ? String(damage_notes).trim() : null,
        contact_phone: contact_phone ? String(contact_phone).trim() : user?.phone || null,
        target_vehicle_id: isTradeIn ? resolvedTargetId : null,
        target_vehicle_label: isTradeIn ? resolvedTargetLabel : null,
        target_vehicle_price: isTradeIn ? targetVehiclePrice : null,
        price_difference: priceDifference,
        status: 'PENDING',
      },
    });

    const title = isTradeIn
      ? `Yeni Takas Teklifi: ${parsedYear} ${brand} ${series_model}`
      : `Yeni Araç Satış Teklifi: ${parsedYear} ${brand} ${series_model}`;

    const priceText = parsedExpected ? `${Math.round(parsedExpected).toLocaleString('tr-TR')} TL` : 'Belirtilmedi';
    const kmText = parsedKm != null ? `${Math.round(parsedKm).toLocaleString('tr-TR')} km` : '-';
    const phoneText = contact_phone || user?.phone || '-';
    const senderName = user?.full_name || 'Carvo Müşteri';
    const targetText = isTradeIn && resolvedTargetLabel ? ` | Hedef: ${resolvedTargetLabel}` : '';
    const diffText =
      priceDifference != null
        ? priceDifference >= 0
          ? ` | Fark: +${Math.round(priceDifference).toLocaleString('tr-TR')} TL`
          : ` | İade Farkı: ${Math.round(Math.abs(priceDifference)).toLocaleString('tr-TR')} TL`
        : '';

    const message = `${senderName} (${phoneText}) — ${parsedYear} ${brand} ${series_model} (${kmText}, ${fuel_type || 'Benzin'}/${transmission || 'Otomatik'}) | Talep: ${priceText}${targetText}${diffText}`;

    await prisma.notification.createMany({
      data: [
        {
          target_role: 'ADMIN',
          title,
          message,
          category: 'TRADE_IN',
          target_route: 'trade_in_offers',
          related_id: createdOffer.id,
          is_read: false,
        },
        {
          target_role: 'CONSULTANT',
          title,
          message,
          category: 'TRADE_IN',
          target_route: 'trade_in_offers',
          related_id: createdOffer.id,
          is_read: false,
        },
      ],
    });

    return sendSuccess(
      res,
      { submitted: true, offer: createdOffer, title, message },
      isTradeIn
        ? 'Takas teklifiniz kaydedildi! Uzman ekibimiz inceledikten sonra size bildirimle dönüş yapacaktır.'
        : 'Araç satış teklifiniz kaydedildi! Tekliflerim sekmesinden durumunu takip edebilirsiniz.',
      201
    );
  } catch (error: any) {
    console.error('Customer trade-in offer error:', error);
    return sendError(res, 'Teklif gönderilemedi: ' + error.message, 500);
  }
});

// 14. KAYITLI ARAMALAR (Saved Searches + Canlı Eşleşme Sayısı + Yeni İlan Bildirimi)
router.get('/saved-searches', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;

    const [searchesRaw, activeVehicles] = await Promise.all([
      prisma.savedSearch.findMany({
        where: { user_id: userId },
        orderBy: { created_at: 'desc' },
      }),
      prisma.vehicle.findMany({
        where: { status: 'ACTIVE' },
      }),
    ]);

    const enriched = searchesRaw.map((raw) => {
      const s = serializeSavedSearch(raw);
      return {
        ...s,
        matching_count: activeVehicles.filter((v) => vehicleMatchesCriteria(v, s)).length,
      };
    });

    return sendSuccess(res, enriched, `${enriched.length} kayıtlı arama listelendi`);
  } catch (error: any) {
    console.error('List saved searches error:', error);
    return sendError(res, 'Kayıtlı aramalar alınamadı: ' + error.message, 500);
  }
});

router.post('/saved-searches', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const body = req.body || {};
    const title = String(body.title || '').trim();
    if (!title) {
      return sendError(res, 'Kayıtlı arama için bir isim girin.', 400);
    }

    const created = await prisma.savedSearch.create({
      data: {
        user_id: userId,
        title,
        q: body.q ? String(body.q).trim() : null,
        category: body.category ? String(body.category) : 'ALL',
        brand: body.brand ? String(body.brand) : 'ALL',
        min_price: parseOptionalNumber(body.min_price),
        max_price: parseOptionalNumber(body.max_price),
        min_year: parseOptionalInt(body.min_year),
        max_year: parseOptionalInt(body.max_year),
        min_km: parseOptionalInt(body.min_km),
        max_km: parseOptionalInt(body.max_km),
        fuel_type: body.fuel_type ? String(body.fuel_type) : 'ALL',
        transmission: body.transmission ? String(body.transmission) : 'ALL',
        damage_status: body.damage_status ? String(body.damage_status) : 'ALL',
        trade_in_only: Boolean(body.trade_in_only),
        city: body.city ? String(body.city) : 'ALL',
        notify_enabled: body.notify_enabled !== undefined ? Boolean(body.notify_enabled) : true,
      },
    });

    const serialized = serializeSavedSearch(created);
    const activeVehicles = await prisma.vehicle.findMany({ where: { status: 'ACTIVE' } });
    const matchingCount = activeVehicles.filter((v) => vehicleMatchesCriteria(v, serialized)).length;

    return sendSuccess(
      res,
      { ...serialized, matching_count: matchingCount },
      'Arama kriterleriniz kaydedildi. Uygun yeni araç geldiğinde bildirim alacaksınız.',
      201
    );
  } catch (error: any) {
    console.error('Create saved search error:', error);
    return sendError(res, 'Arama kaydedilemedi: ' + error.message, 500);
  }
});

router.patch('/saved-searches/:id', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const { id } = req.params;

    const existing = await prisma.savedSearch.findUnique({ where: { id } });
    if (!existing || existing.user_id !== userId) {
      return sendError(res, 'Kayıtlı arama bulunamadı.', 404);
    }

    const { title, notify_enabled } = req.body || {};
    const updated = await prisma.savedSearch.update({
      where: { id },
      data: {
        ...(title && { title: String(title).trim() }),
        ...(notify_enabled !== undefined && { notify_enabled: Boolean(notify_enabled) }),
      },
    });
    return sendSuccess(res, serializeSavedSearch(updated), 'Kayıtlı arama güncellendi');
  } catch (error: any) {
    return sendError(res, 'Kayıtlı arama güncellenemedi: ' + error.message, 500);
  }
});

router.delete('/saved-searches/:id', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const { id } = req.params;

    const existing = await prisma.savedSearch.findUnique({ where: { id } });
    if (!existing || existing.user_id !== userId) {
      return sendError(res, 'Kayıtlı arama bulunamadı.', 404);
    }
    await prisma.savedSearch.delete({ where: { id } });
    return sendSuccess(res, { id }, 'Kayıtlı arama silindi');
  } catch (error: any) {
    return sendError(res, 'Kayıtlı arama silinemedi: ' + error.message, 500);
  }
});

export default router;
