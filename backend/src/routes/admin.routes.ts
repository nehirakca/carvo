import { Router, Response } from 'express';
import fs from 'fs';
import path from 'path';
import crypto from 'crypto';
import bcrypt from 'bcryptjs';
import prisma from '../prisma';
import { authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';
import {
  enrichVehicleForRole,
  computeAdminKpi,
  closeVehicleSaleRecord,
  resolveDefaultVehicleCoordinates,
} from '../utils/portfolioHelpers';
import {
  exportAdminVehiclesExcel,
  exportAdminCustomersExcel,
} from '../utils/archiveExport';
import { notifyMatchingSavedSearches } from '../utils/savedSearchMatcher';

/**
 * İşletme Sahibi (ADMIN) Modülü Rotaları — /api/admin/*
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 */
const router = Router();

// Tüm /api/admin/* uç noktaları yalnızca ADMIN rolüne açıktır
router.use(authenticateToken, requireRoles(['ADMIN']));

function normalizeLocationOut(v: any) {
  const coords = resolveDefaultVehicleCoordinates(
    v.latitude ?? v.location_lat,
    v.longitude ?? v.location_lng,
    v.location_city,
    v.location_district
  );
  return {
    ...v,
    city: v.location_city ?? null,
    district: v.location_district ?? null,
    full_address: v.location_address ?? null,
    latitude: coords.latitude,
    longitude: coords.longitude,
    location_lat: coords.latitude,
    location_lng: coords.longitude,
    media_source: v.media_source ?? null,
  };
}

// GET /api/admin/health
router.get('/health', async (_req: AuthenticatedRequest, res: Response) => {
  try {
    const vehicleCount = await prisma.vehicle.count();
    return sendSuccess(res, { module: 'ADMIN', status: 'READY', vehicleCount }, 'Admin modülü aktif');
  } catch (err: any) {
    return sendError(res, err.message || 'Admin health hatası', 500);
  }
});

// 0. POST /api/admin/upload-photo — Gerçek kamera/galeri fotoğrafı yükleme (Base64 JPEG -> /uploads/...)
router.get('/export/vehicles/excel', exportAdminVehiclesExcel);
router.get('/export/customers/excel', exportAdminCustomersExcel);

router.post('/upload-photo', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const rawBase64 = req.body?.imageBase64 || req.body?.image_base64 || req.body?.base64;
    if (!rawBase64 || typeof rawBase64 !== 'string') {
      return sendError(res, 'Geçerli bir fotoğraf verisi (imageBase64) gönderilmelidir.', 400);
    }

    const cleaned = rawBase64.replace(/^data:image\/\w+;base64,/, '');
    const buffer = Buffer.from(cleaned, 'base64');
    if (buffer.length === 0) {
      return sendError(res, 'Boş fotoğraf verisi.', 400);
    }

    const uploadsDir = path.join(process.cwd(), 'uploads');
    if (!fs.existsSync(uploadsDir)) {
      fs.mkdirSync(uploadsDir, { recursive: true });
    }

    const uniqueId = crypto.randomBytes(6).toString('hex');
    const filename = `carvo_admin_${Date.now()}_${uniqueId}.jpg`;
    const filePath = path.join(uploadsDir, filename);
    fs.writeFileSync(filePath, buffer);

    const publicUrl = `/uploads/${filename}`;
    return sendSuccess(res, { url: publicUrl, filename }, 'Fotoğraf başarıyla yüklendi', 201);
  } catch (err: any) {
    return sendError(res, err.message || 'Fotoğraf yüklenemedi', 500);
  }
});

// 1. GET /api/admin/vehicles — Galerideki TÜM araçlar (filtre kısıtlaması yok)
router.get('/vehicles', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { status, consultant_id, search } = req.query;
    const where: any = {};

    if (status && String(status).toUpperCase() !== 'ALL') {
      where.status = String(status).toUpperCase();
    }
    if (consultant_id && String(consultant_id).trim() !== '') {
      where.consultant_id = String(consultant_id).trim();
    }

    const vehicles = await prisma.vehicle.findMany({
      where,
      include: {
        expenses: { orderBy: { expense_date: 'desc' } },
        sale: true,
        consultant: {
          select: { id: true, full_name: true, phone: true, email: true, role: true },
        },
      },
      orderBy: { created_at: 'desc' },
    });

    let enriched = vehicles.map((v) => normalizeLocationOut(enrichVehicleForRole(v, 'ADMIN')));

    if (search && String(search).trim() !== '') {
      const q = String(search).trim().toLocaleLowerCase('tr-TR');
      enriched = enriched.filter(
        (v: any) =>
          (v.brand || '').toLocaleLowerCase('tr-TR').includes(q) ||
          (v.series_model || '').toLocaleLowerCase('tr-TR').includes(q) ||
          (v.plate || '').toLocaleLowerCase('tr-TR').includes(q) ||
          (v.consultant?.full_name || '').toLocaleLowerCase('tr-TR').includes(q)
      );
    }

    const [kpi, consultants] = await Promise.all([
      computeAdminKpi(),
      prisma.user.findMany({
        where: { role: { in: ['CONSULTANT', 'ADMIN'] }, is_active: true },
        select: { id: true, full_name: true, role: true },
        orderBy: { full_name: 'asc' },
      }),
    ]);

    return sendSuccess(
      res,
      {
        vehicles: enriched,
        total: enriched.length,
        kpi,
        consultants,
      },
      'Tüm galeri araç portföyü listelendi'
    );
  } catch (err: any) {
    return sendError(res, err.message || 'Araç portföyü alınamadı', 500);
  }
});

// 2. POST /api/admin/vehicles — Doğrudan ACTIVE yayını (Gerçek yüklenen fotoğraflarla, sahte stok URL yok)
router.post('/vehicles', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const body = req.body || {};
    const brand = String(body.brand || '').trim();
    const seriesModel = String(body.series_model || '').trim();
    const plate = String(body.plate || `34 CRV ${Math.floor(100 + Math.random() * 899)}`)
      .trim()
      .toUpperCase();
    const vin = String(body.vin || `CRV${Date.now().toString().slice(-14)}`)
      .trim()
      .toUpperCase();

    if (!brand || !seriesModel) {
      return sendError(res, 'Marka ve seri/model alanları zorunludur.', 400);
    }

    const city = String(body.city || body.location_city || 'İstanbul').trim();
    const district = String(body.district || body.location_district || 'Maslak').trim();
    const fullAddress =
      body.full_address || body.location_address
        ? String(body.full_address || body.location_address).trim()
        : `${district}, ${city}`;
    const lat = body.latitude ?? body.location_lat ?? null;
    const lng = body.longitude ?? body.location_lng ?? null;
    const mediaSourceRaw = String(body.media_source || 'GALLERY_PICKER').toUpperCase();
    const mediaSource = mediaSourceRaw === 'CAMERA_LIVE' ? 'CAMERA_LIVE' : 'GALLERY_PICKER';

    const uploadedImages: string[] = Array.isArray(body.images)
      ? body.images.filter((u: any) => typeof u === 'string' && u.trim().length > 0)
      : [];

    const imagesJsonStr =
      uploadedImages.length > 0
        ? JSON.stringify(uploadedImages)
        : typeof body.images_json === 'string'
          ? body.images_json
          : JSON.stringify([]);

    // Gerçek yüklenen fotoğraf URL'si kullanılır; sabit/sahte stok araç URL'si eklenmez
    const coverImage: string | null =
      body.cover_image_url && String(body.cover_image_url).trim().length > 0
        ? String(body.cover_image_url).trim()
        : uploadedImages.length > 0
          ? uploadedImages[0]
          : null;

    const expertiseJsonStr =
      typeof body.expertise_json === 'string'
        ? body.expertise_json
        : body.expertise
          ? JSON.stringify(body.expertise)
          : null;

    const created = await prisma.vehicle.create({
      data: {
        plate,
        vin,
        brand,
        series_model: seriesModel,
        package_name: body.package_name ? String(body.package_name).trim() : null,
        year: Number(body.year) || new Date().getFullYear(),
        km: Number(body.km) || 0,
        fuel_type: String(body.fuel_type || 'Benzin'),
        transmission: String(body.transmission || 'Otomatik'),
        body_type: body.body_type ? String(body.body_type) : null,
        color: body.color ? String(body.color) : null,
        engine_power_hp: body.engine_power_hp ? Number(body.engine_power_hp) : null,
        engine_capacity_cc: body.engine_capacity_cc ? Number(body.engine_capacity_cc) : null,
        traction: body.traction ? String(body.traction) : null,
        price: Number(body.price) || 0,
        cost_price: body.cost_price !== undefined ? Number(body.cost_price) : null,
        status: 'ACTIVE',
        acquisition_type: String(body.acquisition_type || 'OWN'),
        damage_status: String(body.damage_status || 'Hatasız / Boyasız'),
        expertise_json: expertiseJsonStr,
        engine_mechanic_status: String(body.engine_mechanic_status || 'Kusursuz (%95+)'),
        mechanic_notes: body.mechanic_notes ? String(body.mechanic_notes) : null,
        tramer_amount: Number(body.tramer_amount) || 0,
        inspection_valid_until: body.inspection_valid_until ? String(body.inspection_valid_until) : null,
        cover_image_url: coverImage,
        images_json: imagesJsonStr,
        media_source: mediaSource,
        location_city: city,
        location_district: district,
        city_district: `${city}/${district}`,
        location_address: fullAddress,
        location_lat: lat !== null ? Number(lat) : null,
        location_lng: lng !== null ? Number(lng) : null,
        latitude: lat !== null ? Number(lat) : null,
        longitude: lng !== null ? Number(lng) : null,
        consultant_id: body.consultant_id || req.user?.id || null,
        approved_by: req.user?.id || null,
      },
      include: {
        expenses: true,
        consultant: { select: { id: true, full_name: true, phone: true } },
      },
    });

    notifyMatchingSavedSearches(created).catch(() => {});

    return sendSuccess(
      res,
      normalizeLocationOut(enrichVehicleForRole(created, 'ADMIN')),
      'Araç ilanı Carvo vitrininde doğrudan ACTIVE statüsünde yayınlandı',
      201
    );
  } catch (err: any) {
    if (err.code === 'P2002') {
      return sendError(res, 'Bu plaka veya şasi numarası (VIN) sistemde zaten kayıtlı.', 409);
    }
    return sendError(res, err.message || 'Araç ilanı oluşturulamadı', 500);
  }
});

// 3. PATCH /api/admin/vehicles/:id/approve
router.patch('/vehicles/:id/approve', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const vehicleId = String(req.params.id);
    const existing = await prisma.vehicle.findUnique({ where: { id: vehicleId } });
    if (!existing) {
      return sendError(res, 'Araç bulunamadı.', 404);
    }

    const updated = await prisma.vehicle.update({
      where: { id: vehicleId },
      data: {
        status: 'ACTIVE',
        approved_by: req.user?.id || null,
      },
      include: {
        expenses: true,
        consultant: { select: { id: true, full_name: true, phone: true } },
      },
    });

    if (existing.consultant_id) {
      await prisma.notification.create({
        data: {
          target_role: 'CONSULTANT',
          user_id: existing.consultant_id,
          title: 'İlanınız Onaylandı',
          message: `${existing.brand} ${existing.series_model} (${existing.plate}) ilanınız Carvo yönetimi tarafından onaylanarak yayına alındı.`,
          category: 'APPROVAL',
          target_route: `vehicle_detail/${existing.id}`,
          related_id: existing.id,
        },
      });
    }

    notifyMatchingSavedSearches(updated).catch(() => {});

    return sendSuccess(
      res,
      normalizeLocationOut(enrichVehicleForRole(updated, 'ADMIN')),
      'İlan onaylandı ve ACTIVE statüsüne alındı'
    );
  } catch (err: any) {
    return sendError(res, err.message || 'İlan onaylanamadı', 500);
  }
});

// 3.1 POST /api/admin/vehicles/:id/close-sale
router.post('/vehicles/:id/close-sale', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const result = await closeVehicleSaleRecord(String(req.params.id), req.body, req.user?.id);
    return sendSuccess(res, result, 'Satış başarıyla kapatıldı ve arşivlendi');
  } catch (err: any) {
    const msg = String(err.message || '');
    if (msg.startsWith('VALIDATION:')) return sendError(res, msg.replace('VALIDATION:', ''), 400);
    if (msg.startsWith('NOT_FOUND:')) return sendError(res, msg.replace('NOT_FOUND:', ''), 404);
    return sendError(res, msg || 'Satış kapatılamadı', 500);
  }
});

// 4. GET /api/admin/customers — Tüm müşteriler + ilişkili danışman listesi
router.get('/customers', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { type, search, include_archived } = req.query;
    const where: any = {};

    if (include_archived !== 'true') {
      where.is_archived = false;
    }
    if (type && String(type).toUpperCase() !== 'ALL') {
      where.customer_type = String(type).toUpperCase();
    }

    let [customers, consultants] = await Promise.all([
      prisma.customer.findMany({
        where,
        include: {
          consultant: { select: { id: true, full_name: true, phone: true, email: true } },
          interested_vehicle: {
            select: { id: true, brand: true, series_model: true, year: true, plate: true, price: true },
          },
        },
        orderBy: { last_contact_at: 'desc' },
      }),
      prisma.user.findMany({
        where: { role: { in: ['CONSULTANT', 'ADMIN'] }, is_active: true },
        select: { id: true, full_name: true, phone: true, email: true, role: true },
        orderBy: { full_name: 'asc' },
      }),
    ]);

    if (search && String(search).trim() !== '') {
      const q = String(search).trim().toLocaleLowerCase('tr-TR');
      customers = customers.filter(
        (c) =>
          c.full_name.toLocaleLowerCase('tr-TR').includes(q) ||
          c.phone.toLocaleLowerCase('tr-TR').includes(q) ||
          (c.consultant?.full_name || '').toLocaleLowerCase('tr-TR').includes(q)
      );
    }

    return sendSuccess(
      res,
      { customers, total: customers.length, consultants },
      'Tüm galeri müşterileri listelendi'
    );
  } catch (err: any) {
    return sendError(res, err.message || 'Müşteriler alınamadı', 500);
  }
});

// 4.1 POST /api/admin/customers — UTF-8 Türkçe karakter destekli yeni müşteri ekleme
router.post('/customers', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { full_name, phone, email, customer_type, budget_min, budget_max, notes, consultant_id } = req.body || {};
    if (!full_name || !phone) {
      return sendError(res, 'Müşteri adı soyadı ve telefon numarası zorunludur.', 400);
    }

    // Mükerrer müşteri kontrolü (aynı telefon numarasıyla ikinci kayıt engeli)
    const normPhone = String(phone).replace(/\D/g, '').slice(-10);
    if (normPhone.length >= 7) {
      const existingCustomers = await prisma.customer.findMany({
        select: { id: true, full_name: true, phone: true },
      });
      const dup = existingCustomers.find(
        (c) => String(c.phone || '').replace(/\D/g, '').slice(-10) === normPhone
      );
      if (dup) {
        return sendError(
          res,
          `Bu telefon numarasıyla kayıtlı bir müşteri zaten mevcut (${dup.full_name}). Mükerrer kayıt engellendi.`,
          409
        );
      }
    }
    const created = await prisma.customer.create({
      data: {
        full_name: String(full_name).trim(),
        phone: String(phone).trim(),
        email: email ? String(email).trim() : null,
        customer_type: String(customer_type || 'BUYER').toUpperCase(),
        budget_min: budget_min ? Number(budget_min) : null,
        budget_max: budget_max ? Number(budget_max) : null,
        notes: notes ? String(notes).trim() : null,
        consultant_id: consultant_id || null,
      },
      include: {
        consultant: { select: { id: true, full_name: true, phone: true } },
      },
    });
    return sendSuccess(res, created, 'Müşteri başarıyla eklendi', 201);
  } catch (err: any) {
    return sendError(res, err.message || 'Müşteri eklenemedi', 500);
  }
});

// 4.2 PATCH /api/admin/customers/:id/assign-consultant — Müşteriye hızlı danışman atama
router.patch('/customers/:id/assign-consultant', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const customerId = String(req.params.id);
    const consultantId = req.body?.consultant_id ? String(req.body.consultant_id) : null;
    const updated = await prisma.customer.update({
      where: { id: customerId },
      data: { consultant_id: consultantId },
      include: {
        consultant: { select: { id: true, full_name: true, phone: true } },
        interested_vehicle: { select: { id: true, brand: true, series_model: true, plate: true } },
      },
    });
    return sendSuccess(res, updated, 'İlgilenen danışman güncellendi');
  } catch (err: any) {
    return sendError(res, err.message || 'Danışman atanamadı', 500);
  }
});

// 4.3 PUT /api/admin/customers/:id — Müşteri bilgilerini güncelleme
router.put('/customers/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const customerId = String(req.params.id);
    const {
      full_name,
      phone,
      email,
      customer_type,
      budget_min,
      budget_max,
      notes,
      consultant_id,
      interested_vehicle_id,
    } = req.body || {};

    if (!full_name || !phone) {
      return sendError(res, 'Müşteri adı soyadı ve telefon numarası zorunludur.', 400);
    }

    // Mükerrer müşteri kontrolü (aynı telefon numarasıyla ikinci kayıt engeli)
    const normPhone = String(phone).replace(/\D/g, '').slice(-10);
    if (normPhone.length >= 7) {
      const existingCustomers = await prisma.customer.findMany({
        select: { id: true, full_name: true, phone: true },
      });
      const dup = existingCustomers.find(
        (c) => c.id !== customerId && String(c.phone || '').replace(/\D/g, '').slice(-10) === normPhone
      );
      if (dup) {
        return sendError(
          res,
          `Bu telefon numarasıyla kayıtlı bir müşteri zaten mevcut (${dup.full_name}). Mükerrer kayıt engellendi.`,
          409
        );
      }
    }

    const updated = await prisma.customer.update({
      where: { id: customerId },
      data: {
        full_name: String(full_name).trim(),
        phone: String(phone).trim(),
        email: email ? String(email).trim() : null,
        customer_type: customer_type ? String(customer_type).toUpperCase() : undefined,
        budget_min: budget_min !== undefined && budget_min !== null ? Number(budget_min) : null,
        budget_max: budget_max !== undefined && budget_max !== null ? Number(budget_max) : null,
        notes: notes ? String(notes).trim() : null,
        consultant_id: consultant_id !== undefined ? (consultant_id || null) : undefined,
        interested_vehicle_id: interested_vehicle_id !== undefined ? (interested_vehicle_id || null) : undefined,
      },
      include: {
        consultant: { select: { id: true, full_name: true, phone: true } },
        interested_vehicle: { select: { id: true, brand: true, series_model: true, plate: true } },
      },
    });
    return sendSuccess(res, updated, 'Müşteri bilgileri güncellendi');
  } catch (err: any) {
    return sendError(res, err.message || 'Müşteri güncellenemedi', 500);
  }
});

// 4.4 DELETE /api/admin/customers/:id — Müşteri silme (randevu geçmişini koruyarak güvenli arşiv/silme)
router.delete('/customers/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const customerId = String(req.params.id);
    const apptCount = await prisma.appointment.count({ where: { customer_id: customerId } });
    if (apptCount > 0) {
      await prisma.customer.update({
        where: { id: customerId },
        data: { is_archived: true },
      });
    } else {
      await prisma.customer.delete({ where: { id: customerId } });
    }
    return sendSuccess(res, { id: customerId, deleted: true }, 'Müşteri başarıyla silindi');
  } catch (err: any) {
    return sendError(res, err.message || 'Müşteri silinemedi', 500);
  }
});

// 5. GET /api/admin/appointments
router.get('/appointments', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { status, consultant_id } = req.query;
    const where: any = {};

    if (status && String(status).toUpperCase() !== 'ALL') {
      where.status = String(status).toUpperCase();
    }
    if (consultant_id && String(consultant_id).trim() !== '') {
      where.consultant_id = String(consultant_id).trim();
    }

    const appointments = await prisma.appointment.findMany({
      where,
      include: {
        customer: { select: { id: true, full_name: true, phone: true, customer_type: true } },
        consultant: { select: { id: true, full_name: true, phone: true } },
        vehicle: { select: { id: true, brand: true, series_model: true, year: true, plate: true, price: true } },
      },
      orderBy: [{ appointment_date: 'asc' }, { appointment_time: 'asc' }],
    });

    return sendSuccess(res, { appointments, total: appointments.length }, 'Tüm galeri randevuları listelendi');
  } catch (err: any) {
    return sendError(res, err.message || 'Randevular alınamadı', 500);
  }
});

// 5.1 PATCH /api/admin/appointments/:id/status
router.patch('/appointments/:id/status', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const status = String(req.body?.status || '').toUpperCase();
    if (!['PENDING', 'CONFIRMED', 'SCHEDULED', 'COMPLETED', 'CANCELLED'].includes(status)) {
      return sendError(res, 'Geçersiz randevu durumu.', 400);
    }

    const updated = await prisma.appointment.update({
      where: { id: String(req.params.id) },
      data: { status },
      include: {
        customer: { select: { id: true, full_name: true, phone: true } },
        consultant: { select: { id: true, full_name: true } },
        vehicle: { select: { id: true, brand: true, series_model: true, plate: true } },
      },
    });

    return sendSuccess(res, updated, 'Randevu durumu güncellendi');
  } catch (err: any) {
    return sendError(res, err.message || 'Randevu güncellenemedi', 500);
  }
});

// 6. GET /api/admin/archive
router.get('/archive', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const tab = String(req.query.tab || 'all').toLowerCase();
    const q = String(req.query.q || '').trim().toLocaleLowerCase('tr-TR');

    const [archivedVehiclesRaw, contractsRaw, archivedCustomersRaw] = await Promise.all([
      prisma.vehicle.findMany({
        where: { status: { in: ['SOLD', 'ARCHIVED'] } },
        include: {
          expenses: true,
          sale: true,
          consultant: { select: { id: true, full_name: true } },
        },
        orderBy: { sold_at: 'desc' },
      }),
      prisma.contract.findMany({
        include: {
          vehicle: { select: { id: true, brand: true, series_model: true, year: true, plate: true } },
        },
        orderBy: { created_at: 'desc' },
      }),
      prisma.customer.findMany({
        where: { OR: [{ is_archived: true }, { lead_status: 'CLOSED' }] },
        include: {
          consultant: { select: { id: true, full_name: true } },
          interested_vehicle: { select: { id: true, brand: true, series_model: true, plate: true } },
        },
        orderBy: { last_contact_at: 'desc' },
      }),
    ]);

    let vehicles = archivedVehiclesRaw.map((v) => normalizeLocationOut(enrichVehicleForRole(v, 'ADMIN')));
    let contracts = contractsRaw;
    let customers = archivedCustomersRaw;

    if (q) {
      vehicles = vehicles.filter(
        (v: any) =>
          (v.brand || '').toLocaleLowerCase('tr-TR').includes(q) ||
          (v.series_model || '').toLocaleLowerCase('tr-TR').includes(q) ||
          (v.plate || '').toLocaleLowerCase('tr-TR').includes(q) ||
          (v.buyer_name || '').toLocaleLowerCase('tr-TR').includes(q)
      );
      contracts = contracts.filter(
        (c) =>
          c.contract_no.toLocaleLowerCase('tr-TR').includes(q) ||
          c.buyer_name.toLocaleLowerCase('tr-TR').includes(q) ||
          (c.vehicle?.plate || '').toLocaleLowerCase('tr-TR').includes(q) ||
          (c.vehicle?.brand || '').toLocaleLowerCase('tr-TR').includes(q)
      );
      customers = customers.filter(
        (c) =>
          c.full_name.toLocaleLowerCase('tr-TR').includes(q) ||
          c.phone.toLocaleLowerCase('tr-TR').includes(q) ||
          (c.consultant?.full_name || '').toLocaleLowerCase('tr-TR').includes(q)
      );
    }

    const counts = {
      vehicles: vehicles.length,
      contracts: contracts.length,
      customers: customers.length,
    };

    if (tab === 'vehicles') {
      return sendSuccess(res, { tab: 'vehicles', items: vehicles, vehicles, counts }, 'Arşiv araçları listelendi');
    }
    if (tab === 'contracts') {
      return sendSuccess(res, { tab: 'contracts', items: contracts, contracts, counts }, 'Arşiv sözleşmeleri listelendi');
    }
    if (tab === 'customers') {
      return sendSuccess(res, { tab: 'customers', items: customers, customers, counts }, 'Arşiv müşterileri listelendi');
    }

    return sendSuccess(res, { tab: 'all', vehicles, contracts, customers, counts }, 'Tüm arşiv kayıtları listelendi');
  } catch (err: any) {
    return sendError(res, err.message || 'Arşiv kayıtları alınamadı', 500);
  }
});

// 7. GET /api/admin/reports/executive — İşletme Sahibinin kendi & galeri geneli raporu
router.get('/reports/executive', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const adminId = req.user?.id;
    const [allVehicles, consultants, totalCustomers, totalAppointments, kpi] = await Promise.all([
      prisma.vehicle.findMany({
        include: {
          expenses: true,
          sale: true,
          consultant: { select: { id: true, full_name: true } },
        },
      }),
      prisma.user.findMany({
        where: { role: 'CONSULTANT', is_active: true },
        select: { id: true, full_name: true, email: true, phone: true },
      }),
      prisma.customer.count(),
      prisma.appointment.count(),
      computeAdminKpi(),
    ]);

    const soldVehicles = allVehicles.filter((v) => v.status === 'SOLD');
    let totalRevenue = 0;
    let totalCost = 0;
    let totalExpenses = 0;
    let totalNetProfit = 0;
    let totalDaysInStock = 0;

    for (const v of soldVehicles) {
      const exp = v.expenses.reduce((s, e) => s + (e.amount || 0), 0);
      const rev = v.sale?.final_sale_price ?? v.sold_price ?? v.price ?? 0;
      const cost = v.sale?.total_cost_snapshot ?? (v.cost_price || 0) + exp;
      const profit = v.sale?.net_profit ?? rev - cost;
      totalRevenue += rev;
      totalCost += cost;
      totalExpenses += exp;
      totalNetProfit += profit;
      totalDaysInStock += v.sale?.days_in_stock ?? v.days_in_stock ?? 18;
    }

    const myEntered = allVehicles.filter((v) => v.consultant_id === adminId || v.approved_by === adminId);
    const myClosed = soldVehicles.filter((v) => v.sale?.closed_by === adminId || v.consultant_id === adminId);
    const myRevenue = myClosed.reduce(
      (sum, v) => sum + (v.sale?.final_sale_price ?? v.sold_price ?? v.price ?? 0),
      0
    );

    const avgDaysToSell =
      soldVehicles.length > 0 ? Math.round(totalDaysInStock / soldVehicles.length) : 0;
    const stockTurnoverRate =
      allVehicles.length > 0 ? Number(((soldVehicles.length / allVehicles.length) * 100).toFixed(1)) : 0;

    const consultantPerformance = consultants
      .map((c) => {
        const owned = allVehicles.filter((v) => v.consultant_id === c.id);
        const sold = owned.filter((v) => v.status === 'SOLD');
        const revenue = sold.reduce(
          (sum, v) => sum + (v.sale?.final_sale_price ?? v.sold_price ?? v.price ?? 0),
          0
        );
        const netProfit = sold.reduce((sum, v) => {
          const exp = v.expenses.reduce((s, e) => s + (e.amount || 0), 0);
          const rev = v.sale?.final_sale_price ?? v.sold_price ?? v.price ?? 0;
          return sum + (v.sale?.net_profit ?? rev - ((v.cost_price || 0) + exp));
        }, 0);
        return {
          consultant_id: c.id,
          full_name: c.full_name,
          active_vehicles: owned.filter((v) => v.status === 'ACTIVE' || v.status === 'RESERVED').length,
          pending_approval: owned.filter((v) => v.status === 'PENDING_APPROVAL').length,
          sold_count: sold.length,
          total_revenue: revenue,
          net_profit: netProfit,
        };
      })
      .sort((a, b) => b.total_revenue - a.total_revenue);

    return sendSuccess(
      res,
      {
        company_name: 'Carvo',
        executive_profile: {
          full_name: 'Kerem Karahan',
          title: 'İşletme Sahibi',
        },
        owner_summary: {
          entered_or_approved_vehicles: myEntered.length,
          closed_sales_count: myClosed.length,
          closed_sales_revenue: myRevenue,
        },
        summary: {
          total_vehicles: allVehicles.length,
          active_vehicles: allVehicles.filter((v) => v.status === 'ACTIVE').length,
          reserved_vehicles: allVehicles.filter((v) => v.status === 'RESERVED').length,
          preparation_vehicles: allVehicles.filter((v) => v.status === 'PREPARATION').length,
          pending_approval_vehicles: allVehicles.filter((v) => v.status === 'PENDING_APPROVAL').length,
          sold_vehicles: soldVehicles.length,
          total_customers: totalCustomers,
          total_appointments: totalAppointments,
          total_revenue: totalRevenue,
          total_cost: totalCost,
          total_expenses: totalExpenses,
          total_net_profit: totalNetProfit,
          profit_margin_pct:
            totalRevenue > 0 ? Number(((totalNetProfit / totalRevenue) * 100).toFixed(1)) : 0,
          average_days_to_sell: avgDaysToSell,
          stock_turnover_rate: stockTurnoverRate,
        },
        kpi,
        consultant_performance: consultantPerformance,
      },
      'İşletme sahibi yönetici raporu hazırlandı'
    );
  } catch (err: any) {
    return sendError(res, err.message || 'Yönetici raporu oluşturulamadı', 500);
  }
});

// 7.1 GET /api/admin/reports/consultants — Tüm danışmanların detaylı bireysel performans raporları
router.get('/reports/consultants', async (_req: AuthenticatedRequest, res: Response) => {
  try {
    const [consultants, allVehicles, allCustomers, allAppointments] = await Promise.all([
      prisma.user.findMany({
        where: { role: 'CONSULTANT', is_active: true },
        select: { id: true, full_name: true, email: true, phone: true, branch_id: true },
        orderBy: { full_name: 'asc' },
      }),
      prisma.vehicle.findMany({ include: { expenses: true, sale: true } }),
      prisma.customer.findMany(),
      prisma.appointment.findMany(),
    ]);

    const reports = consultants
      .map((c) => {
        const myVehicles = allVehicles.filter((v) => v.consultant_id === c.id);
        const mySold = myVehicles.filter((v) => v.status === 'SOLD');
        const myCustomers = allCustomers.filter((cu) => cu.consultant_id === c.id);
        const myAppointments = allAppointments.filter((ap) => ap.consultant_id === c.id);

        const totalRevenue = mySold.reduce(
          (sum, v) => sum + (v.sale?.final_sale_price ?? v.sold_price ?? v.price ?? 0),
          0
        );
        const totalNetProfit = mySold.reduce((sum, v) => {
          const exp = v.expenses.reduce((s, e) => s + (e.amount || 0), 0);
          const rev = v.sale?.final_sale_price ?? v.sold_price ?? v.price ?? 0;
          return sum + (v.sale?.net_profit ?? rev - ((v.cost_price || 0) + exp));
        }, 0);
        // %1.5 satış primi hesabı
        const commissionAmount = Math.round(totalRevenue * 0.015);

        return {
          consultant_id: c.id,
          full_name: c.full_name,
          email: c.email,
          phone: c.phone,
          branch_id: c.branch_id || 'CRV-MERKEZ-01',
          customer_count: myCustomers.length,
          appointment_count: myAppointments.length,
          entered_vehicles_count: myVehicles.length,
          active_vehicles_count: myVehicles.filter((v) => v.status === 'ACTIVE' || v.status === 'RESERVED').length,
          sold_count: mySold.length,
          total_revenue: totalRevenue,
          net_profit: totalNetProfit,
          commission_amount: commissionAmount,
          commission_status: mySold.length > 0 ? 'Hak Edildi' : 'Beklemede',
        };
      })
      .sort((a, b) => b.total_revenue - a.total_revenue);

    return sendSuccess(res, { consultants: reports, total: reports.length }, 'Danışman performans raporları listelendi');
  } catch (err: any) {
    return sendError(res, err.message || 'Danışman raporları alınamadı', 500);
  }
});

// 8. GET /api/admin/notifications
router.get('/notifications', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const [notifications, pendingApprovalVehicles] = await Promise.all([
      prisma.notification.findMany({
        where: {
          OR: [{ target_role: 'ADMIN' }, { target_role: 'ALL' }, { user_id: req.user?.id }],
        },
        orderBy: { created_at: 'desc' },
        take: 50,
      }),
      prisma.vehicle.findMany({
        where: { status: 'PENDING_APPROVAL' },
        include: { consultant: { select: { id: true, full_name: true } } },
        orderBy: { created_at: 'desc' },
      }),
    ]);

    const unreadCount = notifications.filter((n) => !n.is_read).length;

    return sendSuccess(
      res,
      {
        notifications,
        unread_count: unreadCount,
        pending_approvals: pendingApprovalVehicles.map((v) => ({
          vehicle_id: v.id,
          title: `${v.brand} ${v.series_model} (${v.plate})`,
          price: v.price,
          consultant_name: v.consultant?.full_name || 'Danışman',
          created_at: v.created_at,
        })),
      },
      'Yönetici bildirimleri listelendi'
    );
  } catch (err: any) {
    return sendError(res, err.message || 'Bildirimler alınamadı', 500);
  }
});

// 8.1 PATCH /api/admin/notifications/:id/read
router.patch('/notifications/:id/read', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const updated = await prisma.notification.update({
      where: { id: String(req.params.id) },
      data: { is_read: true },
    });
    return sendSuccess(res, updated, 'Bildirim okundu olarak işaretlendi');
  } catch (err: any) {
    return sendError(res, err.message || 'Bildirim güncellenemedi', 500);
  }
});

// 9. PERSONEL & KULLANICI YÖNETİMİ (GET / POST / PUT / DELETE /api/admin/users)
router.get('/users', async (_req: AuthenticatedRequest, res: Response) => {
  try {
    const users = await prisma.user.findMany({
      where: { is_active: true },
      select: {
        id: true,
        full_name: true,
        email: true,
        phone: true,
        role: true,
        branch_id: true,
        is_active: true,
        created_at: true,
      },
      orderBy: [{ role: 'asc' }, { full_name: 'asc' }],
    });
    return sendSuccess(res, { users, total: users.length }, 'Kullanıcılar listelendi');
  } catch (err: any) {
    return sendError(res, err.message || 'Kullanıcılar alınamadı', 500);
  }
});

router.post('/users', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { full_name, email, phone, password, role, branch_id } = req.body || {};
    if (!full_name || !email) {
      return sendError(res, 'Ad soyad ve e-posta alanları zorunludur.', 400);
    }
    const passwordHash = await bcrypt.hash(String(password || 'consultant123'), 10);
    const created = await prisma.user.create({
      data: {
        full_name: String(full_name).trim(),
        email: String(email).trim().toLowerCase(),
        phone: phone ? String(phone).trim() : null,
        password_hash: passwordHash,
        role: String(role || 'CONSULTANT').toUpperCase(),
        branch_id: branch_id ? String(branch_id).trim() : 'CRV-MERKEZ-01',
        is_active: true,
      },
      select: {
        id: true,
        full_name: true,
        email: true,
        phone: true,
        role: true,
        branch_id: true,
        is_active: true,
      },
    });
    return sendSuccess(res, created, 'Yeni personel başarıyla eklendi', 201);
  } catch (err: any) {
    if (err.code === 'P2002') {
      return sendError(res, 'Bu e-posta adresi ile kayıtlı kullanıcı zaten mevcut.', 409);
    }
    return sendError(res, err.message || 'Personel eklenemedi', 500);
  }
});

router.put('/users/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = String(req.params.id);
    const { full_name, email, phone, role, branch_id } = req.body || {};
    if (!full_name || !email) {
      return sendError(res, 'Ad soyad ve e-posta alanları zorunludur.', 400);
    }
    const updated = await prisma.user.update({
      where: { id: userId },
      data: {
        full_name: String(full_name).trim(),
        email: String(email).trim().toLowerCase(),
        phone: phone ? String(phone).trim() : null,
        role: role ? String(role).toUpperCase() : undefined,
        branch_id: branch_id ? String(branch_id).trim() : null,
      },
      select: {
        id: true,
        full_name: true,
        email: true,
        phone: true,
        role: true,
        branch_id: true,
        is_active: true,
      },
    });
    return sendSuccess(res, updated, 'Kullanıcı bilgileri güncellendi');
  } catch (err: any) {
    if (err.code === 'P2002') {
      return sendError(res, 'Bu e-posta adresi başka bir kullanıcıda kayıtlı.', 409);
    }
    return sendError(res, err.message || 'Kullanıcı güncellenemedi', 500);
  }
});

router.delete('/users/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = String(req.params.id);
    if (userId === req.user?.id) {
      return sendError(res, 'Kendi aktif yönetici hesabınızı silemezsiniz.', 400);
    }
    // İlişkili randevu/araç kayıtlarını bozmamak için pasife alma (soft-delete)
    await prisma.user.update({
      where: { id: userId },
      data: { is_active: false },
    });
    return sendSuccess(res, { id: userId, deleted: true }, 'Kullanıcı başarıyla silindi');
  } catch (err: any) {
    return sendError(res, err.message || 'Kullanıcı silinemedi', 500);
  }
});

export default router;
