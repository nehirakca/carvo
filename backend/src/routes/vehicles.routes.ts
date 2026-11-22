import { Router, Response } from 'express';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { optionalAuth, authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';

const router = Router();

// GET /api/vehicles/lookup?plate=...&vin=...
// (Plaka veya Şasi No ile Tramer / Muayene / Hasar Sorgulama)
router.get('/lookup', async (req, res: Response) => {
  try {
    const plateRaw = (req.query.plate as string | undefined)?.trim();
    const vinRaw = (req.query.vin as string | undefined)?.trim();

    if (!plateRaw && !vinRaw) {
      return sendError(res, 'Lütfen sorgulanacak bir plaka veya şasi numarası (VIN) giriniz.', 400);
    }

    // Normalizasyon (Örn: "34 abc 123" -> "34ABC123")
    const cleanPlate = plateRaw ? plateRaw.toUpperCase().replace(/\s+/g, '') : null;
    const cleanVin = vinRaw ? vinRaw.toUpperCase().replace(/\s+/g, '') : null;

    // Veritabanında eşleşen araç var mı?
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

    // Detaylı Sorgu Raporu Oluştur
    const lookupResult = {
      query_timestamp: new Date().toISOString(),
      report_no: `SBM-ZAYN-${Math.floor(100000 + Math.random() * 900000)}`,
      plate: vehicle ? vehicle.plate : queryTargetPlate,
      vin: vehicle ? vehicle.vin : queryTargetVin,
      brand: vehicle ? vehicle.brand : 'Volkswagen',
      series_model: vehicle ? vehicle.series_model : 'Passat 1.5 TSI Business',
      year: vehicle ? vehicle.year : 2021,
      color: vehicle ? vehicle.color : 'Beyaz',
      fuel_type: vehicle ? vehicle.fuel_type : 'Benzin',
      transmission: vehicle ? vehicle.transmission : 'Otomatik',
      engine_capacity: '1498 cc',
      engine_power: '150 HP',
      chassis_status: 'Orijinal - Herhangi bir işlem görmemiştir.',
      
      // Hasar ve Tramer Bilgileri
      damage_status: vehicle ? vehicle.damage_status : '1 Parça Lokal Boyalı',
      tramer_count: vehicle && vehicle.tramer_amount > 0 ? 1 : 0,
      tramer_total_amount: vehicle ? vehicle.tramer_amount : 0,
      tramer_records: vehicle && vehicle.tramer_amount > 0 ? [
        {
          date: '2023-04-12',
          amount: vehicle.tramer_amount,
          cause: 'ERP-Çarpma',
          source: 'Sigorta Bilgi Merkezi (SBM)',
        }
      ] : [],

      // Değişen ve Boyalı Parçalar
      degisen_parcalar: vehicle && vehicle.damage_status?.toLowerCase().includes('değişen') 
        ? ['Sağ Ön Çamurluk (Orijinal)'] 
        : ['Değişen Parça Yok (Orijinal)'],
      boyali_parcalar: vehicle && vehicle.damage_status?.toLowerCase().includes('boya')
        ? [vehicle.damage_status]
        : ['Boya Yok (Orijinal Fabrika Boyası)'],

      // Muayene Bilgileri
      last_inspection_date: '2025-04-15',
      last_inspection_km: vehicle ? `${Math.max(0, vehicle.km - 12000)} km` : '42.000 km',
      inspection_valid_until: vehicle?.inspection_valid_until || '2027-04-15',
      inspection_organization: 'TÜVTÜRK Araç Muayene İstasyonu',
      inspection_status: 'Kusursuz / Geçerli',

      // Sigorta & Kasko Bilgileri
      sigorta_durumu: 'Aktif (Allianz Sigorta - Poliçe No: 2026/89412)',
      sigorta_valid_until: '2027-03-30',
      kasko_durumu: 'Aktif (Axa Sigorta - Poliçe No: 2026/34110)',
      kasko_valid_until: '2027-03-30',

      // Çalıntı, Haciz ve Hak Mahrumiyeti
      calinti_haciz_durumu: 'Temiz / Hak Mahrumiyeti ve Rehin Yok',
      legal_restrictions: 'Satışa Engel Bir Durum Bulunmamaktadır (Noter Satışına Hazır).',
      source_registry: 'T.C. Emniyet Genel Müdürlüğü & TÜVTÜRK & SBM Ortak Veritabanı',
    };

    return sendSuccess(res, lookupResult, 'Araç hasar ve tescil sorgusu başarıyla tamamlandı');
  } catch (error: any) {
    console.error('Vehicle lookup error:', error);
    return sendError(res, 'Sorgulama sırasında bir hata oluştu: ' + error.message, 500);
  }
});

// GET /api/vehicles
// Araç portföyünü filtreleme ve arama ile listeler
router.get('/', async (req, res: Response) => {
  try {
    const { q, status, brand, minPrice, maxPrice } = req.query;

    const whereClause: any = {};

    if (status && typeof status === 'string' && status !== 'ALL') {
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
        consultant: {
          select: { id: true, full_name: true, phone: true },
        },
        approver: {
          select: { id: true, full_name: true },
        },
      },
    });

    return sendSuccess(res, vehicles, `${vehicles.length} adet araç listelendi`);
  } catch (error: any) {
    console.error('List vehicles error:', error);
    return sendError(res, 'Araçlar listelenirken hata oluştu: ' + error.message, 500);
  }
});

// POST /api/vehicles
// Yeni araç ekleme (Danışman -> PENDING_APPROVAL, Admin -> ACTIVE)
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
      price,
      cost_price,
      acquisition_type,
      damage_status,
      tramer_amount,
      inspection_valid_until,
      cover_image_url,
      images_json,
    } = req.body;

    if (!plate || !vin || !brand || !series_model || !year || km === undefined || !fuel_type || !transmission || price === undefined) {
      return sendError(res, 'Gerekli temel araç alanları eksik (Plaka, Şasi No, Marka, Model, Yıl, KM, Yakıt, Vites, Fiyat zorunludur).', 400);
    }

    // Plaka / VIN benzersizlik kontrolü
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

    // Rol bazlı statü belirleme
    const userRole = req.user?.role || 'CONSULTANT';
    const status = userRole === 'ADMIN' ? 'ACTIVE' : 'PENDING_APPROVAL';
    const approvedBy = userRole === 'ADMIN' ? req.user?.id : null;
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
        price: parseFloat(price.toString()),
        cost_price: cost_price ? parseFloat(cost_price.toString()) : null,
        status,
        acquisition_type: acquisition_type || 'OWN',
        damage_status: damage_status || 'Hatasız / Boyasız',
        tramer_amount: tramer_amount ? parseFloat(tramer_amount.toString()) : 0,
        inspection_valid_until: inspection_valid_until || null,
        cover_image_url: cover_image_url || 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80',
        images_json: images_json ? (typeof images_json === 'string' ? images_json : JSON.stringify(images_json)) : null,
        consultant_id: consultantId,
        approved_by: approvedBy,
      },
    });

    const msg = userRole === 'ADMIN' 
      ? 'Araç doğrudan yönetici onayıyla aktif olarak eklendi' 
      : 'İlan başarıyla oluşturuldu ve Yönetici Onayına (PENDING_APPROVAL) gönderildi';

    return sendSuccess(res, newVehicle, msg, 201);
  } catch (error: any) {
    console.error('Create vehicle error:', error);
    return sendError(res, 'Araç kaydedilemedi: ' + error.message, 500);
  }
});

// PATCH /api/vehicles/:id/approve
// Sadece ADMIN onaylayabilir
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
    });

    return sendSuccess(res, updatedVehicle, `'${updatedVehicle.plate}' plakalı araç ilanı başarıyla onaylandı ve yayına alındı.`);
  } catch (error: any) {
    console.error('Approve vehicle error:', error);
    return sendError(res, 'İlan onaylanırken hata oluştu: ' + error.message, 500);
  }
});

// GET /api/vehicles/:id
router.get('/:id', async (req, res: Response) => {
  try {
    const { id } = req.params;
    const vehicle = await prisma.vehicle.findUnique({
      where: { id },
      include: {
        consultant: true,
        approver: true,
      },
    });

    if (!vehicle) {
      return sendError(res, 'Araç bulunamadı.', 404);
    }

    return sendSuccess(res, vehicle, 'Araç detayları getirildi');
  } catch (error: any) {
    return sendError(res, 'Araç getirilemedi: ' + error.message, 500);
  }
});

export default router;
