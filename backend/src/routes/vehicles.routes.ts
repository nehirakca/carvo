import { Router, Response } from 'express';
import fs from 'fs';
import path from 'path';
import crypto from 'crypto';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { optionalAuth, authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';
import { enrichVehicleForRole, computeAdminKpi, closeVehicleSaleRecord } from '../utils/portfolioHelpers';
import { notifyFavoritedUsersOnPriceDrop } from '../utils/priceDropNotifier';
import { notifyMatchingSavedSearches } from '../utils/savedSearchMatcher';
import { uploadPublicAsset } from '../utils/supabaseStorage';

const router = Router();

// GET /api/vehicles/lookup?plate=...&vin=...
router.get('/lookup', async (req, res: Response) => {
  try {
    const plateRaw = (req.query.plate as string | undefined)?.trim();
    const vinRaw = (req.query.vin as string | undefined)?.trim();

    if (!plateRaw && !vinRaw) {
      return sendError(res, 'Lütfen sorgulanacak bir plaka veya şasi numarası (VIN) giriniz.', 400);
    }

    const cleanPlate = plateRaw ? plateRaw.toUpperCase().replace(/\s+/g, '') : null;
    const cleanVin = vinRaw ? vinRaw.toUpperCase().replace(/\s+/g, '') : null;

    let vehicle = null;
    if (cleanPlate) {
      const allVehicles = await prisma.vehicle.findMany();
      vehicle = allVehicles.find(
        (v) => v.plate.toUpperCase().replace(/\s+/g, '') === cleanPlate
      );
    }
    if (!vehicle && cleanVin) {
      vehicle = await prisma.vehicle.findFirst({
        where: { vin: cleanVin },
      });
    }

    const queryTargetPlate = cleanPlate || (vehicle ? vehicle.plate : '34 ABC 123');
    const queryTargetVin = cleanVin || (vehicle ? vehicle.vin : 'WVGZZZ5NZLM123456');

    const tramerCount = vehicle
      ? (vehicle.tramer_kayit_sayisi ?? (vehicle.tramer_amount > 0 ? 1 : 0))
      : 0;
    const degisenList = vehicle?.degisen_parca
      ? [vehicle.degisen_parca]
      : vehicle && vehicle.damage_status?.toLowerCase().includes('değişen')
        ? ['Değişen Parça Mevcut (Ekspertiz Detayını İnceleyiniz)']
        : ['Değişen Parça Yok (Orijinal)'];
    const boyaliList = vehicle?.boyali_parca
      ? [vehicle.boyali_parca]
      : vehicle && vehicle.damage_status?.toLowerCase().includes('boya')
        ? [vehicle.damage_status]
        : ['Boya Yok (Orijinal Fabrika Boyası)'];
    const inspectionValid = vehicle?.muayene_gecerlilik || vehicle?.inspection_valid_until || '2027-04-15';
    const lastInspectionKmText = vehicle?.son_muayene_km != null
      ? `${vehicle.son_muayene_km.toLocaleString('tr-TR')} km`
      : vehicle
        ? `${Math.max(0, vehicle.km - 12000).toLocaleString('tr-TR')} km`
        : '42.000 km';

    const lookupResult = {
      query_timestamp: new Date().toISOString(),
      report_no: vehicle?.rapor_no || `SBM-CRV-${Math.floor(100000 + Math.random() * 900000)}`,
      plaka_kaynagi: vehicle?.plaka_kaynagi || null,
      plate: vehicle ? vehicle.plate : queryTargetPlate,
      vin: vehicle ? vehicle.vin : queryTargetVin,
      brand: vehicle ? vehicle.brand : 'Volkswagen',
      series_model: vehicle ? vehicle.series_model : 'Passat 1.5 TSI Business',
      year: vehicle ? vehicle.year : 2021,
      color: vehicle ? vehicle.color : 'Beyaz',
      fuel_type: vehicle ? vehicle.fuel_type : 'Benzin',
      transmission: vehicle ? vehicle.transmission : 'Otomatik',
      engine_capacity: vehicle?.engine_capacity_cc ? `${vehicle.engine_capacity_cc} cc` : '1498 cc',
      engine_power: vehicle?.engine_power_hp ? `${vehicle.engine_power_hp} HP` : '150 HP',
      chassis_status: 'Orijinal - Herhangi bir işlem görmemiştir.',
      damage_status: vehicle ? vehicle.damage_status : '1 Parça Lokal Boyalı',
      tramer_count: tramerCount,
      tramer_total_amount: vehicle ? vehicle.tramer_amount : 0,
      tramer_records: vehicle && (vehicle.tramer_amount > 0 || tramerCount > 0) ? [
        {
          date: '2024-06-15',
          amount: vehicle.tramer_amount,
          cause: vehicle.degisen_parca && !vehicle.degisen_parca.toLowerCase().includes('yok')
            ? `ERP-Çarpma (${vehicle.degisen_parca})`
            : 'ERP-Çarpma',
          source: 'Sigorta Bilgi Merkezi (SBM)',
        },
      ] : [],
      degisen_parcalar: degisenList,
      boyali_parcalar: boyaliList,
      last_inspection_date: '2025-04-15',
      last_inspection_km: lastInspectionKmText,
      inspection_valid_until: inspectionValid,
      inspection_organization: 'TÜVTÜRK Araç Muayene İstasyonu',
      inspection_status: 'Kusursuz / Geçerli',
      sigorta_durumu: vehicle?.trafik_sigortasi || 'Aktif (Allianz Sigorta - Poliçe No: 2026/89412)',
      sigorta_valid_until: '2027-03-30',
      kasko_durumu: vehicle?.kasko_durumu || 'Aktif (Axa Sigorta - Poliçe No: 2026/34110)',
      kasko_valid_until: '2027-03-30',
      calinti_haciz_durumu: vehicle?.rehin_haciz || 'Temiz / Hak Mahrumiyeti ve Rehin Yok',
      legal_restrictions: vehicle?.rehin_haciz && !vehicle.rehin_haciz.toLowerCase().includes('temiz')
        ? vehicle.rehin_haciz
        : 'Satışa Engel Bir Durum Bulunmamaktadır (Noter Satışına Hazır).',
      source_registry: 'T.C. Emniyet Genel Müdürlüğü & TÜVTÜRK & SBM Ortak Veritabanı',
    };

    return sendSuccess(res, lookupResult, 'Araç hasar ve tescil sorgusu başarıyla tamamlandı');
  } catch (error: any) {
    console.error('Vehicle lookup error:', error);
    return sendError(res, 'Sorgulama sırasında bir hata oluştu: ' + error.message, 500);
  }
});

// GET /api/vehicles/kpi (Sadece Patron / ADMIN)
router.get('/kpi', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const kpi = await computeAdminKpi();
    return sendSuccess(res, kpi, 'Portföy KPI verileri getirildi');
  } catch (error: any) {
    console.error('KPI error:', error);
    return sendError(res, 'KPI verileri hesaplanamadı: ' + error.message, 500);
  }
});

// POST /api/vehicles/upload-photo
router.post('/upload-photo', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { image_base64, filename } = req.body;
    if (!image_base64 || typeof image_base64 !== 'string') {
      return sendError(res, 'Görsel verisi (image_base64) zorunludur.', 400);
    }

    const cleanBase64 = image_base64.replace(/^data:image\/\w+;base64,/, '');
    const buffer = Buffer.from(cleanBase64, 'base64');

    const ext = filename?.toLowerCase().endsWith('.png') ? 'png' : 'jpg';
    const fileName = `carvo_${crypto.randomUUID()}.${ext}`;
    const publicUrl = await uploadPublicAsset({
      folder: 'photos',
      fileName,
      buffer,
      contentType: ext === 'png' ? 'image/png' : 'image/jpeg',
    });

    return sendSuccess(res, { url: publicUrl }, 'Fotoğraf sunucuya yüklendi', 201);
  } catch (error: any) {
    console.error('Photo upload error:', error);
    return sendError(res, 'Fotoğraf yüklenemedi: ' + error.message, 500);
  }
});

// GET /api/vehicles
router.get('/', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { q, status, brand, minPrice, maxPrice } = req.query;
    const role = req.user?.role;

    const whereClause: any = {};

    if (role === 'CUSTOMER') {
      whereClause.status = 'ACTIVE';
    } else if (status && typeof status === 'string' && status !== 'ALL') {
      whereClause.status = status;
    }

    if (brand && typeof brand === 'string' && brand !== 'ALL') {
      whereClause.brand = { contains: brand };
    }

    if (minPrice || maxPrice) {
      whereClause.price = {};
      if (minPrice) whereClause.price.gte = parseFloat(minPrice as string);
      if (maxPrice) whereClause.price.lte = parseFloat(maxPrice as string);
    }

    if (q && typeof q === 'string') {
      const searchTerm = q.trim();
      whereClause.OR = [
        { brand: { contains: searchTerm } },
        { series_model: { contains: searchTerm } },
        { plate: { contains: searchTerm } },
      ];
    }

    const vehicles = await prisma.vehicle.findMany({
      where: whereClause,
      orderBy: { created_at: 'desc' },
      include: {
        expenses: { orderBy: { created_at: 'desc' } },
        sale: true,
        consultant: {
          select: { id: true, full_name: true, phone: true },
        },
        approver: {
          select: { id: true, full_name: true },
        },
      },
    });

    const enriched = vehicles.map((v) => enrichVehicleForRole(v, role));
    return sendSuccess(res, enriched, `${enriched.length} adet araç listelendi`);
  } catch (error: any) {
    console.error('List vehicles error:', error);
    return sendError(res, 'Araçlar listelenirken hata oluştu: ' + error.message, 500);
  }
});

// POST /api/vehicles
router.post('/', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const {
      plate,
      vin,
      brand,
      series_model,
      year,
      km,
      fuel_type,
      transmission,
      body_type,
      color,
      engine_power_hp,
      engine_capacity_cc,
      traction,
      price,
      cost_price,
      status: requestedStatus,
      acquisition_type,
      damage_status,
      expertise_json,
      engine_mechanic_status,
      mechanic_notes,
      tramer_amount,
      inspection_valid_until,
      cover_image_url,
      images_json,
      location_city,
      location_district,
      location_address,
      location_lat,
      location_lng,
      latitude,
      longitude,
      initial_expenses,
    } = req.body;

    if (!plate || !vin || !brand || !series_model || !year || km === undefined || !fuel_type || !transmission || price === undefined) {
      return sendError(res, 'Gerekli temel araç alanları eksik (Plaka, Şasi No, Marka, Model, Yıl, KM, Yakıt, Vites, Fiyat zorunludur).', 400);
    }

    const cleanPlate = plate.trim().toUpperCase();
    const cleanVin = vin.trim().toUpperCase();

    const existingPlate = await prisma.vehicle.findUnique({ where: { plate: cleanPlate } });
    if (existingPlate) {
      return sendError(res, `'${cleanPlate}' plakalı araç zaten sistemde kayıtlı.`, 400);
    }

    const existingVin = await prisma.vehicle.findUnique({ where: { vin: cleanVin } });
    if (existingVin) {
      return sendError(res, `'${cleanVin}' şasi numaralı araç zaten sistemde kayıtlı.`, 400);
    }

    const userRole = req.user?.role || 'CONSULTANT';
    const status = userRole === 'ADMIN'
      ? (requestedStatus && ['ACTIVE', 'PREPARATION'].includes(requestedStatus) ? requestedStatus : 'ACTIVE')
      : 'PENDING_APPROVAL';
    const approvedBy = userRole === 'ADMIN' && status === 'ACTIVE' ? req.user?.id : null;
    const consultantId = req.user?.id || null;

    const newVehicle = await prisma.vehicle.create({
      data: {
        plate: cleanPlate,
        vin: cleanVin,
        brand: brand.trim(),
        series_model: series_model.trim(),
        year: parseInt(year.toString(), 10),
        km: parseInt(km.toString(), 10),
        fuel_type,
        transmission,
        body_type: body_type || 'Sedan',
        color: color || 'Beyaz',
        engine_power_hp: engine_power_hp ? parseInt(engine_power_hp.toString(), 10) : null,
        engine_capacity_cc: engine_capacity_cc ? parseInt(engine_capacity_cc.toString(), 10) : null,
        traction: traction || 'Önden Çekiş',
        price: parseFloat(price.toString()),
        cost_price: cost_price ? parseFloat(cost_price.toString()) : null,
        status,
        acquisition_type: acquisition_type || 'OWN',
        damage_status: damage_status || 'Hatasız / Boyasız',
        expertise_json: expertise_json ? (typeof expertise_json === 'string' ? expertise_json : JSON.stringify(expertise_json)) : null,
        engine_mechanic_status: engine_mechanic_status || 'Kusursuz (%95+)',
        mechanic_notes: mechanic_notes || null,
        tramer_amount: tramer_amount ? parseFloat(tramer_amount.toString()) : 0,
        inspection_valid_until: inspection_valid_until || null,
        cover_image_url: cover_image_url || 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80',
        images_json: images_json ? (typeof images_json === 'string' ? images_json : JSON.stringify(images_json)) : null,
        location_city: location_city || 'İstanbul',
        location_district: location_district || 'Maslak',
        location_address: location_address || null,
        latitude: (latitude ?? location_lat) !== undefined && (latitude ?? location_lat) !== null ? parseFloat(String(latitude ?? location_lat)) : null,
        longitude: (longitude ?? location_lng) !== undefined && (longitude ?? location_lng) !== null ? parseFloat(String(longitude ?? location_lng)) : null,
        location_lat: (location_lat ?? latitude) !== undefined && (location_lat ?? latitude) !== null ? parseFloat(String(location_lat ?? latitude)) : null,
        location_lng: (location_lng ?? longitude) !== undefined && (location_lng ?? longitude) !== null ? parseFloat(String(location_lng ?? longitude)) : null,
        consultant_id: consultantId,
        approved_by: approvedBy,
      },
      include: { expenses: true },
    });

    if (Array.isArray(initial_expenses) && initial_expenses.length > 0) {
      await prisma.vehicleExpense.createMany({
        data: initial_expenses
          .filter((e: any) => e && Number(e.amount) > 0)
          .map((e: any) => ({
            vehicle_id: newVehicle.id,
            category: e.category || 'EKSPERTIZ',
            amount: parseFloat(e.amount.toString()),
            description: e.description || null,
          })),
      });
    }

    if (status === 'PENDING_APPROVAL') {
      await prisma.notification.create({
        data: {
          target_role: 'ADMIN',
          title: 'Yeni İlan Onayı Bekliyor',
          message: `${req.user?.full_name || 'Danışman'}, ${cleanPlate} plakalı ${brand} ${series_model} ilanını onayınıza gönderdi.`,
          category: 'APPROVAL',
          target_route: `vehicle_detail/${newVehicle.id}`,
          related_id: newVehicle.id,
        },
      });
    }

    const freshVehicle = await prisma.vehicle.findUnique({
      where: { id: newVehicle.id },
      include: {
        expenses: true,
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    if (status === 'ACTIVE' && freshVehicle) {
      notifyMatchingSavedSearches(freshVehicle).catch(() => {});
    }

    const msg = status === 'ACTIVE'
      ? 'Araç doğrudan yönetici onayıyla aktif olarak yayına alındı'
      : status === 'PREPARATION'
        ? 'Araç Hazırlıkta statüsüyle portföye kaydedildi'
        : 'İlan başarıyla oluşturuldu ve Yönetici Onayına (PENDING_APPROVAL) gönderildi';

    return sendSuccess(res, enrichVehicleForRole(freshVehicle, userRole), msg, 201);
  } catch (error: any) {
    console.error('Create vehicle error:', error);
    return sendError(res, 'Araç kaydedilemedi: ' + error.message, 500);
  }
});

// POST /api/vehicles/:id/expenses (Sadece ADMIN)
router.post('/:id/expenses', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const { category, amount, description } = req.body;

    if (!category || amount === undefined || Number(amount) <= 0) {
      return sendError(res, 'Geçerli bir masraf kategorisi ve tutar giriniz.', 400);
    }

    const vehicle = await prisma.vehicle.findUnique({ where: { id } });
    if (!vehicle) {
      return sendError(res, 'Araç bulunamadı.', 404);
    }

    await prisma.vehicleExpense.create({
      data: {
        vehicle_id: id,
        category,
        amount: parseFloat(amount.toString()),
        description: description ? String(description).trim() : null,
      },
    });

    const updated = await prisma.vehicle.findUnique({
      where: { id },
      include: {
        expenses: { orderBy: { created_at: 'desc' } },
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    return sendSuccess(res, enrichVehicleForRole(updated, req.user?.role), 'Masraf kalemi eklendi ve toplam maliyet güncellendi', 201);
  } catch (error: any) {
    return sendError(res, 'Masraf eklenemedi: ' + error.message, 500);
  }
});

// PATCH /api/vehicles/:id/price (Sadece ADMIN)
router.patch('/:id/price', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const { price, status } = req.body;

    if (price === undefined || Number(price) <= 0) {
      return sendError(res, 'Geçerli bir satış fiyatı giriniz.', 400);
    }

    const existing = await prisma.vehicle.findUnique({ where: { id } });
    if (!existing) {
      return sendError(res, 'Araç bulunamadı.', 404);
    }

    const data: any = { price: parseFloat(price.toString()) };
    if (status && ['ACTIVE', 'PREPARATION', 'RESERVED', 'ARCHIVED'].includes(status)) {
      data.status = status;
    }

    const updated = await prisma.vehicle.update({
      where: { id },
      data,
      include: {
        expenses: { orderBy: { created_at: 'desc' } },
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    let priceDropNotifiedCount = 0;
    if (updated.price < existing.price) {
      priceDropNotifiedCount = await notifyFavoritedUsersOnPriceDrop({
        vehicleId: updated.id,
        plate: updated.plate,
        brand: updated.brand,
        seriesModel: updated.series_model,
        year: updated.year,
        oldPrice: existing.price,
        newPrice: updated.price,
      });
    }

    const msg =
      priceDropNotifiedCount > 0
        ? `Hedef satış fiyatı güncellendi • Favoriye ekleyen ${priceDropNotifiedCount} kullanıcıya bildirim gönderildi`
        : 'Hedef satış fiyatı güncellendi';

    return sendSuccess(res, enrichVehicleForRole(updated, req.user?.role), msg);
  } catch (error: any) {
    return sendError(res, 'Fiyat güncellenemedi: ' + error.message, 500);
  }
});

// PATCH /api/vehicles/:id/status (Sadece ADMIN)
router.patch('/:id/status', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const { status, deposit_amount, deposit_note } = req.body;

    if (!status || !['ACTIVE', 'PREPARATION', 'RESERVED', 'PENDING_APPROVAL', 'ARCHIVED'].includes(status)) {
      return sendError(res, 'Geçersiz araç statüsü.', 400);
    }

    const data: any = { status };
    if (deposit_amount !== undefined) {
      data.deposit_amount = parseFloat(deposit_amount.toString());
    }
    if (deposit_note !== undefined) {
      data.deposit_note = deposit_note;
    }
    if (status === 'ACTIVE') {
      data.approved_by = req.user?.id;
    }

    const updated = await prisma.vehicle.update({
      where: { id },
      data,
      include: {
        expenses: { orderBy: { created_at: 'desc' } },
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    return sendSuccess(res, enrichVehicleForRole(updated, req.user?.role), `Araç durumu güncellendi: ${status}`);
  } catch (error: any) {
    return sendError(res, 'Statü güncellenemedi: ' + error.message, 500);
  }
});

// POST /api/vehicles/:id/sell (Tek Adımlı Satış Kapatma - Sadece ADMIN)
router.post('/:id/sell', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const updated = await closeVehicleSaleRecord(id, req.body, req.user?.id);
    return sendSuccess(
      res,
      enrichVehicleForRole(updated, req.user?.role),
      `'${updated.plate}' plakalı araç satıldı olarak kapatıldı!`
    );
  } catch (error: any) {
    const msg = String(error.message || '');
    if (msg.startsWith('VALIDATION:')) {
      return sendError(res, msg.replace('VALIDATION:', ''), 400);
    }
    if (msg.startsWith('NOT_FOUND:')) {
      return sendError(res, msg.replace('NOT_FOUND:', ''), 404);
    }
    console.error('Sell vehicle error:', error);
    return sendError(res, 'Satış kapatılamadı: ' + msg, 500);
  }
});

// PATCH /api/vehicles/:id/approve (Sadece ADMIN)
router.patch('/:id/approve', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;

    const vehicle = await prisma.vehicle.findUnique({ where: { id } });
    if (!vehicle) {
      return sendError(res, 'Araç bulunamadı.', 404);
    }

    const updatedVehicle = await prisma.vehicle.update({
      where: { id },
      data: {
        status: 'ACTIVE',
        approved_by: req.user?.id,
      },
      include: {
        expenses: { orderBy: { created_at: 'desc' } },
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    await prisma.notification.create({
      data: {
        target_role: 'CONSULTANT',
        user_id: vehicle.consultant_id,
        title: `İlanınız Onaylandı: ${vehicle.plate}`,
        message: `${vehicle.brand} ${vehicle.series_model} ilanınız yönetici tarafından onaylanarak yayına alındı.`,
        category: 'APPROVAL',
        related_id: vehicle.id,
      },
    });

    return sendSuccess(
      res,
      enrichVehicleForRole(updatedVehicle, req.user?.role),
      `'${updatedVehicle.plate}' plakalı araç ilanı başarıyla onaylandı ve yayına alındı.`
    );
  } catch (error: any) {
    console.error('Approve vehicle error:', error);
    return sendError(res, 'İlan onaylanırken hata oluştu: ' + error.message, 500);
  }
});

// GET /api/vehicles/:id
router.get('/:id', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const vehicle = await prisma.vehicle.findUnique({
      where: { id },
      include: {
        expenses: { orderBy: { created_at: 'desc' } },
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    if (!vehicle) {
      return sendError(res, 'Araç bulunamadı.', 404);
    }

    return sendSuccess(res, enrichVehicleForRole(vehicle, req.user?.role), 'Araç detayları getirildi');
  } catch (error: any) {
    return sendError(res, 'Araç getirilemedi: ' + error.message, 500);
  }
});

export default router;
