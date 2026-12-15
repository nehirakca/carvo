import express, { Router, Response } from 'express';
import path from 'path';
import fs from 'fs';
import crypto from 'crypto';
import prisma from '../prisma';
import { authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';
import {
  computeDaysInStock,
  enrichVehicleForRole,
  resolveDefaultVehicleCoordinates,
} from '../utils/portfolioHelpers';
import {
  streamConsultantCustomersExcel,
  streamConsultantVehiclesExcel,
} from '../utils/archiveExporter';
import {
  computeLiveMarketAnalytics,
  computeLiveSalesAnalytics,
} from '../utils/liveAnalytics';
import { notifyFavoritedUsersOnPriceDrop } from '../utils/priceDropNotifier';
import { saveUniversalVideoFile } from '../utils/videoTranscoder';
import { generateAiListingDescription } from '../utils/aiAdvisorEngine';
import { isSupabaseStorageEnabled, uploadPublicAsset } from '../utils/supabaseStorage';

/**
 * Satış Danışmanı (CONSULTANT) İzole Modülü Rotaları — /api/consultant/*
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 *
 * Tüm endpoint'ler JWT içindeki req.user.id ile tam KVKK veri izolasyonu sağlar.
 */
const router = Router();

router.use(authenticateToken, requireRoles(['CONSULTANT', 'ADMIN']));

function mapVehicleWithLocationAliases(vehicle: any, includeSaleFields = false) {
  const base = includeSaleFields
    ? {
        ...vehicle,
        days_in_stock: computeDaysInStock(vehicle),
      }
    : enrichVehicleForRole(vehicle, 'CONSULTANT');

  const locationCity = vehicle.location_city ?? null;
  const locationDistrict = vehicle.location_district ?? null;
  const locationAddress = vehicle.location_address ?? null;
  const coords = resolveDefaultVehicleCoordinates(
    vehicle.latitude ?? vehicle.location_lat,
    vehicle.longitude ?? vehicle.location_lng,
    locationCity,
    locationDistrict
  );

  return {
    ...base,
    city: locationCity,
    district: locationDistrict,
    full_address: locationAddress,
    location_city: locationCity,
    location_district: locationDistrict,
    location_address: locationAddress,
    latitude: coords.latitude,
    longitude: coords.longitude,
    location_lat: coords.latitude,
    location_lng: coords.longitude,
    media_source: vehicle.media_source ?? null,
    days_in_stock: computeDaysInStock(vehicle),
  };
}

function normalizeStatusQuery(raw?: string): string | null {
  if (!raw) return null;
  const cleaned = raw.trim();
  if (!cleaned || cleaned.toUpperCase() === 'ALL' || cleaned.toLowerCase() === 'tümü') {
    return null;
  }
  const map: Record<string, string> = {
    'yönetici onayı bekliyor': 'PENDING_APPROVAL',
    'onay bekliyor': 'PENDING_APPROVAL',
    pending_approval: 'PENDING_APPROVAL',
    satışta: 'ACTIVE',
    aktif: 'ACTIVE',
    active: 'ACTIVE',
    kaporalı: 'RESERVED',
    rezerve: 'RESERVED',
    reserved: 'RESERVED',
    hazırlıkta: 'PREPARATION',
    preparation: 'PREPARATION',
    satıldı: 'SOLD',
    sold: 'SOLD',
    arşiv: 'ARCHIVED',
    archived: 'ARCHIVED',
  };
  return map[cleaned.toLowerCase()] || cleaned.toUpperCase();
}

// GET /api/consultant/health
router.get('/health', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const myVehicles = await prisma.vehicle.count({
      where: { consultant_id: consultantId },
    });
    return sendSuccess(
      res,
      { module: 'CONSULTANT', status: 'READY', consultantId, myVehicles },
      'Carvo Danışman modülü aktif'
    );
  } catch (err: any) {
    return sendError(res, err.message || 'Consultant health hatası', 500);
  }
});

// 1. GET /api/consultant/vehicles
// Yalnızca consultant_id === req.user.id olan araçları döner; opsiyonel ?status= ve ?q= destekler.
router.get('/vehicles', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const statusParam = normalizeStatusQuery(req.query.status as string | undefined);
    const qParam = typeof req.query.q === 'string' ? req.query.q.trim() : '';

    const whereClause: any = {
      consultant_id: consultantId,
    };

    if (statusParam) {
      whereClause.status = statusParam;
    } else {
      whereClause.status = { notIn: ['SOLD', 'ARCHIVED'] };
    }

    if (qParam) {
      whereClause.OR = [
        { plate: { contains: qParam } },
        { brand: { contains: qParam } },
        { series_model: { contains: qParam } },
        { location_city: { contains: qParam } },
        { location_district: { contains: qParam } },
      ];
    }

    const vehicles = await prisma.vehicle.findMany({
      where: whereClause,
      orderBy: { created_at: 'desc' },
      include: {
        expenses: true,
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    const mapped = vehicles.map((v) => mapVehicleWithLocationAliases(v, false));
    return sendSuccess(res, mapped, `${mapped.length} adet danışman aracı listelendi`);
  } catch (error: any) {
    console.error('Consultant list vehicles error:', error);
    return sendError(res, 'Araç portföyü getirilemedi: ' + error.message, 500);
  }
});

// 2. POST /api/consultant/vehicles
// Danışmanın eklediği yeni aracı zorunlu PENDING_APPROVAL ile kaydeder ve tüm ADMIN'lere bildirim oluşturur.
router.post('/vehicles', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const body = req.body || {};

    const plate = body.plate ? String(body.plate).trim().toUpperCase() : '';
    const brand = body.brand ? String(body.brand).trim() : '';
    const seriesModel = body.series_model ? String(body.series_model).trim() : '';
    const year = parseInt(String(body.year ?? ''), 10);
    const km = parseInt(String(body.km ?? '0'), 10);
    const price = parseFloat(String(body.price ?? ''));

    if (!plate || !brand || !seriesModel || Number.isNaN(year) || Number.isNaN(price) || price <= 0) {
      return sendError(
        res,
        'Plaka, marka, seri/model, yıl ve geçerli satış fiyatı alanları zorunludur.',
        400
      );
    }

    const vin = body.vin && String(body.vin).trim().length > 0
      ? String(body.vin).trim().toUpperCase()
      : `CRV${Date.now()}${Math.floor(10 + Math.random() * 89)}`.slice(0, 17);

    const resolvedCity = String(body.location_city ?? body.city ?? 'İstanbul').trim() || 'İstanbul';
    const resolvedDistrict = String(body.location_district ?? body.district ?? 'Maslak').trim() || 'Maslak';
    const resolvedAddressRaw = body.location_address ?? body.full_address ?? null;
    const resolvedAddress = resolvedAddressRaw ? String(resolvedAddressRaw).trim() : null;
    const resolvedCityDistrict = body.city_district
      ? String(body.city_district).trim()
      : `${resolvedCity}/${resolvedDistrict}`;

    const parsedLat =
      body.latitude !== undefined && body.latitude !== null && body.latitude !== ''
        ? Number(body.latitude)
        : body.location_lat !== undefined && body.location_lat !== null && body.location_lat !== ''
        ? Number(body.location_lat)
        : null;
    const parsedLng =
      body.longitude !== undefined && body.longitude !== null && body.longitude !== ''
        ? Number(body.longitude)
        : body.location_lng !== undefined && body.location_lng !== null && body.location_lng !== ''
        ? Number(body.location_lng)
        : null;

    const validLat = parsedLat !== null && !Number.isNaN(parsedLat) ? parsedLat : null;
    const validLng = parsedLng !== null && !Number.isNaN(parsedLng) ? parsedLng : null;

    const mediaSourceRaw = body.media_source ? String(body.media_source).trim().toUpperCase() : null;
    const mediaSource =
      mediaSourceRaw === 'CAMERA_LIVE' || mediaSourceRaw === 'GALLERY_PICKER'
        ? mediaSourceRaw
        : null;

    const existingPlate = await prisma.vehicle.findUnique({ where: { plate } });
    if (existingPlate) {
      return sendError(res, `${plate} plakalı araç Carvo sisteminde zaten kayıtlı.`, 409);
    }

    const existingVin = await prisma.vehicle.findUnique({ where: { vin } });
    if (existingVin) {
      return sendError(res, `${vin} şasi numaralı araç Carvo sisteminde zaten kayıtlı.`, 409);
    }

    // En az 2 görsel zorunluluğu kontrolü
    let parsedImages: string[] = [];
    if (body.images_json) {
      try {
        const arr = JSON.parse(String(body.images_json));
        if (Array.isArray(arr)) {
          parsedImages = arr.map((u) => String(u).trim()).filter((u) => u.length > 0);
        }
      } catch {
        // geçersiz JSON ise boş kabul edilir
      }
    }
    if (parsedImages.length < 2) {
      return sendError(res, 'İlan yayınlamak için en az 2 araç fotoğrafı eklemelisiniz.', 400);
    }

    const isAdmin = req.user?.role === 'ADMIN';
    const rawMechanicNotes = body.mechanic_notes ? String(body.mechanic_notes).trim() : '';
    const finalMechanicNotes =
      rawMechanicNotes.length > 0
        ? rawMechanicNotes
        : await generateAiListingDescription({
            brand,
            series_model: seriesModel,
            year,
            km: Number.isNaN(km) ? 0 : km,
            fuel_type: body.fuel_type ? String(body.fuel_type).trim() : 'Benzin',
            transmission: body.transmission ? String(body.transmission).trim() : 'Otomatik',
            body_type: body.body_type ? String(body.body_type).trim() : null,
            color: body.color ? String(body.color).trim() : null,
            engine_power_hp: body.engine_power_hp ? parseInt(String(body.engine_power_hp), 10) || null : null,
            price,
            damage_status: body.damage_status ? String(body.damage_status).trim() : 'Hatasız / Boyasız',
            tramer_amount: body.tramer_amount ? parseFloat(String(body.tramer_amount)) || 0 : 0,
            location_city: resolvedCity,
            location_district: resolvedDistrict,
          });

    const created = await prisma.vehicle.create({
      data: {
        plate,
        vin,
        brand,
        series_model: seriesModel,
        package_name: body.package_name ? String(body.package_name).trim() : null,
        year,
        km: Number.isNaN(km) ? 0 : km,
        fuel_type: body.fuel_type ? String(body.fuel_type).trim() : 'Benzin',
        transmission: body.transmission ? String(body.transmission).trim() : 'Otomatik',
        body_type: body.body_type ? String(body.body_type).trim() : null,
        color: body.color ? String(body.color).trim() : null,
        engine_power_hp: body.engine_power_hp ? parseInt(String(body.engine_power_hp), 10) || null : null,
        engine_capacity_cc: body.engine_capacity_cc ? parseInt(String(body.engine_capacity_cc), 10) || null : null,
        traction: body.traction ? String(body.traction).trim() : null,
        price,
        cost_price: body.cost_price ? parseFloat(String(body.cost_price)) || null : null,
        status: isAdmin ? 'ACTIVE' : 'PENDING_APPROVAL', // ADMIN doğrudan ACTIVE, CONSULTANT yönetici onayına gider
        acquisition_type: body.acquisition_type ? String(body.acquisition_type).trim() : 'OWN',
        damage_status: body.damage_status ? String(body.damage_status).trim() : 'Hatasız / Boyasız',
        expertise_json: body.expertise_json ? String(body.expertise_json) : null,
        engine_mechanic_status: body.engine_mechanic_status
          ? String(body.engine_mechanic_status).trim()
          : 'Kusursuz (%95+)',
        mechanic_notes: finalMechanicNotes,
        tramer_amount: body.tramer_amount ? parseFloat(String(body.tramer_amount)) || 0 : 0,
        tramer_kayit_sayisi: body.tramer_amount && parseFloat(String(body.tramer_amount)) > 0 ? 1 : 0,
        inspection_valid_until: body.inspection_valid_until
          ? String(body.inspection_valid_until).trim()
          : null,
        muayene_gecerlilik: body.inspection_valid_until
          ? String(body.inspection_valid_until).trim()
          : null,
        cover_image_url: body.cover_image_url ? String(body.cover_image_url).trim() : null,
        images_json: body.images_json ? String(body.images_json) : null,
        media_source: mediaSource,
        location_city: resolvedCity,
        location_district: resolvedDistrict,
        city_district: resolvedCityDistrict,
        location_address: resolvedAddress,
        latitude: validLat,
        longitude: validLng,
        location_lat: validLat,
        location_lng: validLng,
        consultant_id: consultantId,
        approved_by: isAdmin ? req.user!.id : null,
      },
      include: {
        consultant: { select: { id: true, full_name: true, phone: true } },
      },
    });

    // 360° İç & Dış Video Turu URL'leri varsa veritabanına kaydet
    const tourExteriorUrl = body.tour_360_exterior_url
      ? String(body.tour_360_exterior_url).trim()
      : null;
    const tourInteriorUrl = body.tour_360_interior_url
      ? String(body.tour_360_interior_url).trim()
      : null;

    if (tourExteriorUrl || tourInteriorUrl) {
      await prisma.vehicleTour360.upsert({
        where: { vehicle_id: created.id },
        create: {
          vehicle_id: created.id,
          exterior_video_url: tourExteriorUrl,
          interior_video_url: tourInteriorUrl,
          created_at: new Date().toISOString(),
        },
        update: {
          exterior_video_url: tourExteriorUrl,
          interior_video_url: tourInteriorUrl,
        },
      });
    }

    if (!isAdmin) {
      // Tüm ADMIN kullanıcılarına "Yeni İlan Onayı Bekliyor" bildirimi ekle
      const admins = await prisma.user.findMany({
        where: { role: 'ADMIN' },
        select: { id: true },
      });

      const consultantName = req.user?.full_name || 'Satış Danışmanı';
      const notifMessage = `${consultantName}, ${created.brand} ${created.series_model} (${created.plate}) aracını yönetici onayına gönderdi.`;

      if (admins.length > 0) {
        await prisma.notification.createMany({
          data: admins.map((admin) => ({
            user_id: admin.id,
            target_role: 'ADMIN',
            title: 'Yeni İlan Onayı Bekliyor',
            message: notifMessage,
            category: 'APPROVAL',
            target_route: `vehicle_detail/${created.id}`,
            related_id: created.id,
          })),
        });
      } else {
        await prisma.notification.create({
          data: {
            target_role: 'ADMIN',
            title: 'Yeni İlan Onayı Bekliyor',
            message: notifMessage,
            category: 'APPROVAL',
            target_route: `vehicle_detail/${created.id}`,
            related_id: created.id,
          },
        });
      }
    }

    return sendSuccess(
      res,
      mapVehicleWithLocationAliases(created, false),
      isAdmin ? 'İlan başarıyla yayına alındı' : 'İlanınız yönetici onayına gönderildi',
      201
    );
  } catch (error: any) {
    console.error('Consultant create vehicle error:', error);
    return sendError(res, 'İlan oluşturulamadı: ' + error.message, 500);
  }
});

// 2.1 PATCH /api/consultant/vehicles/:id
// Danışmanın yalnızca kendi sorumlu olduğu ilanı (Admin tüm ilanları) düzenlemesini sağlar.
router.patch('/vehicles/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = req.user!.role;
    const { id } = req.params;
    const body = req.body || {};

    const existing = await prisma.vehicle.findUnique({ where: { id } });
    if (!existing) {
      return sendError(res, 'Düzenlenecek araç bulunamadı.', 404);
    }

    if (role === 'CONSULTANT' && existing.consultant_id && existing.consultant_id !== userId) {
      return sendError(res, 'Yalnızca kendi sorumlu olduğunuz araç ilanlarını düzenleyebilirsiniz.', 403);
    }

    const updateData: any = {};

    if (body.plate !== undefined && String(body.plate).trim().length > 0) {
      const nextPlate = String(body.plate).trim().toUpperCase();
      if (nextPlate !== existing.plate) {
        const dup = await prisma.vehicle.findUnique({ where: { plate: nextPlate } });
        if (dup && dup.id !== id) {
          return sendError(res, `${nextPlate} plakalı başka bir araç sistemde zaten kayıtlı.`, 409);
        }
        updateData.plate = nextPlate;
      }
    }
    if (body.brand !== undefined && String(body.brand).trim()) {
      updateData.brand = String(body.brand).trim();
    }
    if (body.series_model !== undefined && String(body.series_model).trim()) {
      updateData.series_model = String(body.series_model).trim();
    }
    if (body.year !== undefined) {
      const parsedYear = parseInt(String(body.year), 10);
      if (!Number.isNaN(parsedYear) && parsedYear >= 1950 && parsedYear <= 2030) {
        updateData.year = parsedYear;
      }
    }
    if (body.km !== undefined) {
      const parsedKm = parseInt(String(body.km), 10);
      if (!Number.isNaN(parsedKm) && parsedKm >= 0) {
        updateData.km = parsedKm;
      }
    }
    if (body.price !== undefined) {
      const parsedPrice = parseFloat(String(body.price));
      if (!Number.isNaN(parsedPrice) && parsedPrice > 0) {
        updateData.price = parsedPrice;
      }
    }
    if (body.fuel_type !== undefined && String(body.fuel_type).trim()) {
      updateData.fuel_type = String(body.fuel_type).trim();
    }
    if (body.transmission !== undefined && String(body.transmission).trim()) {
      updateData.transmission = String(body.transmission).trim();
    }
    if (body.body_type !== undefined) {
      updateData.body_type = body.body_type ? String(body.body_type).trim() : null;
    }
    if (body.color !== undefined) {
      updateData.color = body.color ? String(body.color).trim() : null;
    }
    if (body.engine_power_hp !== undefined) {
      const parsedHp = parseInt(String(body.engine_power_hp), 10);
      if (!Number.isNaN(parsedHp) && parsedHp > 0) {
        updateData.engine_power_hp = parsedHp;
      }
    }
    if (body.engine_capacity_cc !== undefined) {
      const parsedCc = parseInt(String(body.engine_capacity_cc), 10);
      if (!Number.isNaN(parsedCc) && parsedCc >= 0) {
        updateData.engine_capacity_cc = parsedCc;
      }
    }
    if (body.traction !== undefined) {
      updateData.traction = body.traction ? String(body.traction).trim() : null;
    }
    if (body.damage_status !== undefined) {
      updateData.damage_status = body.damage_status ? String(body.damage_status).trim() : null;
    }
    if (body.expertise_json !== undefined) {
      updateData.expertise_json = body.expertise_json ? String(body.expertise_json) : null;
    }
    if (body.engine_mechanic_status !== undefined) {
      updateData.engine_mechanic_status = body.engine_mechanic_status
        ? String(body.engine_mechanic_status).trim()
        : null;
    }
    if (body.tramer_amount !== undefined) {
      const parsedTramer = parseFloat(String(body.tramer_amount));
      if (!Number.isNaN(parsedTramer) && parsedTramer >= 0) {
        updateData.tramer_amount = parsedTramer;
        updateData.tramer_kayit_sayisi = parsedTramer > 0 ? Math.max(1, existing.tramer_kayit_sayisi || 1) : 0;
      }
    }
    if (body.inspection_valid_until !== undefined) {
      const val = body.inspection_valid_until ? String(body.inspection_valid_until).trim() : null;
      updateData.inspection_valid_until = val;
      updateData.muayene_gecerlilik = val;
    }
    if (body.mechanic_notes !== undefined) {
      updateData.mechanic_notes = body.mechanic_notes ? String(body.mechanic_notes).trim() : null;
    }
    if (body.location_city !== undefined && String(body.location_city).trim()) {
      updateData.location_city = String(body.location_city).trim();
    }
    if (body.location_district !== undefined && String(body.location_district).trim()) {
      updateData.location_district = String(body.location_district).trim();
    }
    if (updateData.location_city || updateData.location_district) {
      const cityVal = updateData.location_city || existing.location_city || 'İstanbul';
      const distVal = updateData.location_district || existing.location_district || 'Maslak';
      updateData.city_district = `${cityVal}/${distVal}`;
    }
    if (body.location_address !== undefined) {
      updateData.location_address = body.location_address ? String(body.location_address).trim() : null;
    }
    if (body.status !== undefined && String(body.status).trim()) {
      const normalizedStatus = normalizeStatusQuery(String(body.status));
      const allowedStatuses = ['PENDING_APPROVAL', 'PREPARATION', 'ACTIVE', 'RESERVED', 'SOLD', 'ARCHIVED'];
      if (normalizedStatus && allowedStatuses.includes(normalizedStatus)) {
        updateData.status = normalizedStatus;
        if (normalizedStatus === 'SOLD') {
          updateData.sold_at = existing.sold_at ?? new Date();
          updateData.sold_price = updateData.price ?? existing.sold_price ?? existing.price;
        } else {
          updateData.sold_at = null;
        }
      }
    }

    const updated = await prisma.vehicle.update({
      where: { id },
      data: updateData,
      include: {
        expenses: true,
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    let priceDropNotifiedCount = 0;
    if (updateData.price !== undefined && updated.price < existing.price) {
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
        ? `İlan güncellendi • Favoriye ekleyen ${priceDropNotifiedCount} müşteriye fiyat düşüşü bildirimi gönderildi`
        : 'İlan bilgileri güncellendi';

    return sendSuccess(
      res,
      mapVehicleWithLocationAliases(updated, false),
      msg
    );
  } catch (error: any) {
    console.error('Consultant update vehicle error:', error);
    return sendError(res, 'İlan güncellenemedi: ' + error.message, 500);
  }
});

// 2.2 DELETE /api/consultant/vehicles/:id
// Danışmanın yalnızca kendi sorumlu olduğu ilanı (Admin tüm ilanları) kalıcı olarak siler.
router.delete('/vehicles/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = req.user!.role;
    const { id } = req.params;

    const existing = await prisma.vehicle.findUnique({ where: { id } });
    if (!existing) {
      return sendError(res, 'Silinecek ilan bulunamadı.', 404);
    }

    if (role === 'CONSULTANT' && existing.consultant_id && existing.consultant_id !== userId) {
      return sendError(res, 'Yalnızca kendi sorumlu olduğunuz araç ilanlarını silebilirsiniz.', 403);
    }

    // İlişkili alt kayıtları güvenli şekilde temizle / bağlantısını kaldır (FK hatasını önle)
    await prisma.vehicleTour360.deleteMany({ where: { vehicle_id: id } }).catch(() => {});

    await prisma.customer.updateMany({ where: { interested_vehicle_id: id }, data: { interested_vehicle_id: null } }).catch(() => {});
    await prisma.appointment.updateMany({ where: { vehicle_id: id }, data: { vehicle_id: null } }).catch(() => {});
    await prisma.favorite.deleteMany({ where: { vehicle_id: id } }).catch(() => {});
    await prisma.vehicleExpense.deleteMany({ where: { vehicle_id: id } }).catch(() => {});
    await prisma.vehicleSale.deleteMany({ where: { vehicle_id: id } }).catch(() => {});
    await prisma.contract.deleteMany({ where: { vehicle_id: id } }).catch(() => {});

    await prisma.vehicle.delete({ where: { id } });

    return sendSuccess(
      res,
      { deleted: true, id },
      `${existing.brand} ${existing.series_model} (${existing.plate}) ilanı silindi`
    );
  } catch (error: any) {
    console.error('Consultant delete vehicle error:', error);
    return sendError(res, 'İlan silinemedi: ' + error.message, 500);
  }
});

// 2.6 POST /api/consultant/vehicles/:id/restore
// Danışman arşivindeki aracı tekrar Aktif (Satışta) portföye geri yükler
router.post('/vehicles/:id/restore', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = req.user!.role;
    const { id } = req.params;

    const existing = await prisma.vehicle.findUnique({ where: { id } });
    if (!existing) {
      return sendError(res, 'Geri yüklenecek araç bulunamadı.', 404);
    }
    if (role === 'CONSULTANT' && existing.consultant_id && existing.consultant_id !== userId) {
      return sendError(res, 'Yalnızca kendi sorumlu olduğunuz araçları geri yükleyebilirsiniz.', 403);
    }

    await prisma.vehicleSale.deleteMany({ where: { vehicle_id: id } }).catch(() => {});
    const restored = await prisma.vehicle.update({
      where: { id },
      data: {
        status: 'ACTIVE',
        sold_at: null,
        sold_price: null,
      },
    });

    return sendSuccess(
      res,
      restored,
      `${existing.brand} ${existing.series_model} (${existing.plate}) tekrar Satışta (Aktif) portföye geri yüklendi.`
    );
  } catch (error: any) {
    console.error('Consultant restore vehicle error:', error);
    return sendError(res, 'Araç geri yüklenemedi: ' + error.message, 500);
  }
});

// 3. GET /api/consultant/customers
// Yalnızca consultant_id === req.user.id olan müşterileri listeler (KVKK izolasyonu).
// ?archived=all -> hem aktif hem arşiv, ?archived=true -> yalnızca arşiv, varsayılan -> aktif
router.get('/customers', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const { search, customer_type, lead_status, archived } = req.query;

    const whereClause: any = {
      consultant_id: consultantId,
    };

    const archivedMode = typeof archived === 'string' ? archived.trim().toLowerCase() : 'false';
    if (archivedMode === 'true') {
      whereClause.is_archived = true;
    } else if (archivedMode !== 'all') {
      whereClause.is_archived = false;
    }

    if (customer_type && typeof customer_type === 'string' && customer_type !== 'ALL') {
      whereClause.customer_type = customer_type;
    }

    if (lead_status && typeof lead_status === 'string' && lead_status !== 'ALL') {
      whereClause.lead_status = lead_status;
    }

    if (search && typeof search === 'string' && search.trim().length > 0) {
      const q = search.trim();
      whereClause.OR = [
        { full_name: { contains: q } },
        { phone: { contains: q } },
        { email: { contains: q } },
        { notes: { contains: q } },
      ];
    }

    const customers = await prisma.customer.findMany({
      where: whereClause,
      orderBy: { last_contact_at: 'desc' },
      include: {
        interested_vehicle: {
          select: {
            id: true,
            brand: true,
            series_model: true,
            plate: true,
            price: true,
            cover_image_url: true,
          },
        },
        consultant: {
          select: { id: true, full_name: true, phone: true },
        },
      },
    });

    return sendSuccess(res, customers, `${customers.length} kayıtlı müşteriniz listelendi`);
  } catch (error: any) {
    console.error('Consultant list customers error:', error);
    return sendError(res, 'Müşteriler getirilemedi: ' + error.message, 500);
  }
});

// 4. POST /api/consultant/customers
// Yeni müşteriyi otomatik olarak consultant_id = req.user.id ile kaydeder.
router.post('/customers', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const {
      full_name,
      tc_tax_no,
      phone,
      email,
      customer_type,
      lead_status,
      interested_vehicle_id,
      budget_min,
      budget_max,
      notes,
    } = req.body || {};

    if (!full_name || !String(full_name).trim() || !phone || !String(phone).trim()) {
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
        tc_tax_no: tc_tax_no ? String(tc_tax_no).trim() : null,
        phone: String(phone).trim(),
        email: email ? String(email).trim().toLowerCase() : null,
        customer_type: customer_type ? String(customer_type).trim().toUpperCase() : 'BUYER',
        lead_status: lead_status ? String(lead_status).trim().toUpperCase() : 'POTENTIAL',
        interested_vehicle_id: interested_vehicle_id ? String(interested_vehicle_id).trim() : null,
        budget_min: budget_min !== undefined && budget_min !== null && budget_min !== ''
          ? parseFloat(String(budget_min)) || null
          : null,
        budget_max: budget_max !== undefined && budget_max !== null && budget_max !== ''
          ? parseFloat(String(budget_max)) || null
          : null,
        notes: notes ? String(notes).trim() : null,
        consultant_id: consultantId, // ZORUNLU izolasyon
        last_contact_at: new Date(),
      },
      include: {
        interested_vehicle: {
          select: {
            id: true,
            brand: true,
            series_model: true,
            plate: true,
            price: true,
            cover_image_url: true,
          },
        },
        consultant: {
          select: { id: true, full_name: true, phone: true },
        },
      },
    });

    return sendSuccess(res, created, 'Yeni müşteri kaydınız oluşturuldu', 201);
  } catch (error: any) {
    console.error('Consultant create customer error:', error);
    return sendError(res, 'Müşteri oluşturulamadı: ' + error.message, 500);
  }
});

// 4.1 PATCH /api/consultant/customers/:id (Sadece danışmanın kendi müşterisi)
router.patch('/customers/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const { id } = req.params;

    const existing = await prisma.customer.findUnique({ where: { id } });
    if (!existing || existing.consultant_id !== consultantId) {
      return sendError(res, 'Bu müşteri kaydına erişim yetkiniz bulunmamaktadır.', 403);
    }

    const { lead_status, notes, is_archived, customer_type } = req.body || {};
    const updateData: any = { last_contact_at: new Date() };
    const nextLeadStatus = lead_status ? String(lead_status).trim().toUpperCase() : null;
    if (nextLeadStatus) updateData.lead_status = nextLeadStatus;
    if (customer_type) updateData.customer_type = String(customer_type).toUpperCase();
    if (notes !== undefined) updateData.notes = notes ? String(notes).trim() : null;
    if (typeof is_archived === 'boolean') updateData.is_archived = is_archived;

    // Satış tamamlandığında müşteri otomatik olarak Arşiv sekmesine taşınır;
    // aktif aşamaya geri alınırsa arşivden çıkarılır.
    let autoArchivedNote = '';
    if (nextLeadStatus === 'CLOSED' || nextLeadStatus === 'CLOSED_WON') {
      updateData.is_archived = true;
      autoArchivedNote = ' (Arşiv sekmesine taşındı)';
    } else if (
      nextLeadStatus &&
      ['POTENTIAL', 'CREDIT_STAGE', 'NEGOTIATION', 'DEPOSIT_PAID'].includes(nextLeadStatus) &&
      typeof is_archived !== 'boolean'
    ) {
      updateData.is_archived = false;
    }

    const updated = await prisma.customer.update({
      where: { id },
      data: updateData,
      include: {
        interested_vehicle: {
          select: { id: true, brand: true, series_model: true, plate: true, price: true, cover_image_url: true },
        },
        consultant: { select: { id: true, full_name: true, phone: true } },
      },
    });

    // Müşterinin ilgilendiği araç varsa aşama değişimini eş zamanlı olarak ilana yansıt
    let syncedVehicleNote = '';
    if (nextLeadStatus && existing.interested_vehicle_id) {
      const linkedVehicle = await prisma.vehicle.findUnique({
        where: { id: existing.interested_vehicle_id },
      });

      if (linkedVehicle) {
        if (nextLeadStatus === 'DEPOSIT_PAID') {
          await prisma.vehicle.update({
            where: { id: linkedVehicle.id },
            data: {
              status: 'RESERVED',
              buyer_name: existing.full_name,
              buyer_phone: existing.phone,
              sold_at: null,
            },
          });
          syncedVehicleNote = ` • ${linkedVehicle.plate} ilanı 'Kaporalı' olarak güncellendi`;
        } else if (nextLeadStatus === 'CLOSED' || nextLeadStatus === 'CLOSED_WON') {
          await prisma.vehicle.update({
            where: { id: linkedVehicle.id },
            data: {
              status: 'SOLD',
              sold_at: linkedVehicle.sold_at ?? new Date(),
              sold_price: linkedVehicle.sold_price ?? linkedVehicle.price,
              buyer_name: existing.full_name,
              buyer_phone: existing.phone,
            },
          });
          syncedVehicleNote = ` • ${linkedVehicle.plate} ilanı 'Satıldı' olarak güncellendi`;
        } else if (
          (nextLeadStatus === 'POTENTIAL' || nextLeadStatus === 'CLOSED_LOST') &&
          (linkedVehicle.status === 'RESERVED' || linkedVehicle.status === 'SOLD')
        ) {
          await prisma.vehicle.update({
            where: { id: linkedVehicle.id },
            data: {
              status: 'ACTIVE',
              sold_at: null,
            },
          });
          syncedVehicleNote = ` • ${linkedVehicle.plate} ilanı tekrar 'Satışta' durumuna alındı`;
        }
      }
    }

    return sendSuccess(res, updated, `Müşteri aşaması güncellendi${autoArchivedNote}${syncedVehicleNote}`);
  } catch (error: any) {
    return sendError(res, 'Müşteri güncellenemedi: ' + error.message, 500);
  }
});

// 4.2 DELETE /api/consultant/customers/:id (Sadece danışmanın kendi müşterisi)
router.delete('/customers/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const role = req.user!.role;
    const { id } = req.params;

    const existing = await prisma.customer.findUnique({ where: { id } });
    if (!existing) {
      return sendError(res, 'Silinecek müşteri kaydı bulunamadı.', 404);
    }
    if (role === 'CONSULTANT' && existing.consultant_id !== consultantId) {
      return sendError(res, 'Bu müşteri kaydını silme yetkiniz bulunmamaktadır.', 403);
    }

    // FK hatası olmaması için müşteriye bağlı randevuları temizle
    await prisma.appointment.deleteMany({ where: { customer_id: id } });
    await prisma.customer.delete({ where: { id } });

    return sendSuccess(
      res,
      { deleted: true, id },
      `${existing.full_name} müşteri kaydı silindi`
    );
  } catch (error: any) {
    console.error('Consultant delete customer error:', error);
    return sendError(res, 'Müşteri silinemedi: ' + error.message, 500);
  }
});

// 5. GET /api/consultant/appointments
// Yalnızca consultant_id === req.user.id olan randevuları kronolojik sırayla döner.
router.get('/appointments', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const { status, type } = req.query;

    const whereClause: any = {
      consultant_id: consultantId,
    };

    if (status && typeof status === 'string' && status !== 'ALL') {
      whereClause.status = status.toUpperCase();
    }

    if (type && typeof type === 'string' && type !== 'ALL') {
      whereClause.type = type.toUpperCase();
    }

    const appointments = await prisma.appointment.findMany({
      where: whereClause,
      orderBy: [
        { appointment_date: 'asc' },
        { appointment_time: 'asc' },
      ],
      include: {
        customer: {
          select: { id: true, full_name: true, phone: true, email: true },
        },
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
        consultant: {
          select: { id: true, full_name: true, phone: true },
        },
      },
    });

    return sendSuccess(res, appointments, `${appointments.length} randevu kronolojik olarak listelendi`);
  } catch (error: any) {
    console.error('Consultant list appointments error:', error);
    return sendError(res, 'Randevular getirilemedi: ' + error.message, 500);
  }
});

// 5.1 PATCH /api/consultant/appointments/:id (Sadece danışmanın kendi randevusu)
router.patch('/appointments/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const { id } = req.params;
    const { status, notes } = req.body || {};

    const existing = await prisma.appointment.findUnique({ where: { id } });
    if (!existing || existing.consultant_id !== consultantId) {
      return sendError(res, 'Bu randevuya erişim yetkiniz bulunmamaktadır.', 403);
    }

    if (status && !['PENDING', 'CONFIRMED', 'SCHEDULED', 'COMPLETED', 'CANCELLED'].includes(status)) {
      return sendError(res, 'Geçersiz randevu durumu.', 400);
    }

    const updated = await prisma.appointment.update({
      where: { id },
      data: {
        ...(status ? { status } : {}),
        ...(notes !== undefined ? { notes } : {}),
      },
      include: {
        customer: { select: { id: true, full_name: true, phone: true, email: true } },
        vehicle: {
          select: { id: true, brand: true, series_model: true, plate: true, price: true, cover_image_url: true },
        },
        consultant: { select: { id: true, full_name: true, phone: true } },
      },
    });

    return sendSuccess(res, updated, 'Randevu durumu güncellendi');
  } catch (error: any) {
    return sendError(res, 'Randevu güncellenemedi: ' + error.message, 500);
  }
});

// 6. GET /api/consultant/archive?tab=vehicles|contracts|customers
// Yalnızca bu danışmanın SOLD/ARCHIVED araçları, kendi araçlarına ait sözleşmeler ve arşivli müşteriler.
router.get('/archive', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const tabRaw = typeof req.query.tab === 'string' ? req.query.tab.toLowerCase() : 'vehicles';
    const tab = ['vehicles', 'contracts', 'customers'].includes(tabRaw) ? tabRaw : 'vehicles';
    const q = typeof req.query.q === 'string' ? req.query.q.trim().toLowerCase() : '';

    const [archivedVehiclesRaw, consultantContractsRaw, archivedCustomersRaw] = await Promise.all([
      prisma.vehicle.findMany({
        where: {
          consultant_id: consultantId,
          status: { in: ['SOLD', 'ARCHIVED'] },
        },
        orderBy: [{ sold_at: 'desc' }, { created_at: 'desc' }],
        include: {
          sale: true,
          consultant: { select: { id: true, full_name: true, phone: true } },
        },
      }),
      prisma.contract.findMany({
        where: {
          vehicle: { consultant_id: consultantId },
        },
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
            },
          },
        },
      }),
      prisma.customer.findMany({
        where: {
          consultant_id: consultantId,
          OR: [{ is_archived: true }, { lead_status: 'CLOSED' }],
        },
        orderBy: { last_contact_at: 'desc' },
        include: {
          interested_vehicle: {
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
        },
      }),
    ]);

    const vehiclesMapped = archivedVehiclesRaw
      .map((v) => ({
        ...mapVehicleWithLocationAliases(v, false),
        sold_price: v.sold_price ?? v.sale?.final_sale_price ?? v.price,
        sold_at: v.sold_at ?? v.sale?.sale_date ?? null,
        buyer_name: v.buyer_name ?? v.sale?.buyer_name ?? null,
        notary_note: v.notary_note ?? v.sale?.notary_note ?? null,
      }))
      .filter((v) => {
        if (!q) return true;
        return (
          v.plate.toLowerCase().includes(q) ||
          v.brand.toLowerCase().includes(q) ||
          v.series_model.toLowerCase().includes(q) ||
          (v.buyer_name && v.buyer_name.toLowerCase().includes(q))
        );
      });

    const contractsFiltered = consultantContractsRaw.filter((c) => {
      if (!q) return true;
      return (
        c.contract_no.toLowerCase().includes(q) ||
        c.buyer_name.toLowerCase().includes(q) ||
        (c.vehicle?.plate && c.vehicle.plate.toLowerCase().includes(q)) ||
        (c.vehicle?.brand && c.vehicle.brand.toLowerCase().includes(q))
      );
    });

    const customersFiltered = archivedCustomersRaw.filter((cu) => {
      if (!q) return true;
      return (
        cu.full_name.toLowerCase().includes(q) ||
        cu.phone.toLowerCase().includes(q) ||
        (cu.email && cu.email.toLowerCase().includes(q))
      );
    });

    return sendSuccess(
      res,
      {
        tab,
        counts: {
          vehicles: vehiclesMapped.length,
          contracts: contractsFiltered.length,
          customers: customersFiltered.length,
        },
        vehicles: vehiclesMapped,
        contracts: contractsFiltered,
        customers: customersFiltered,
      },
      'Danışman arşivi getirildi'
    );
  } catch (error: any) {
    console.error('Consultant archive error:', error);
    return sendError(res, 'Arşiv verileri alınamadı: ' + error.message, 500);
  }
});

// 7. GET /api/consultant/reports/performance
// Danışmanın kişisel satış adedi, aylık hedef gerçekleşme oranı, kazandırdığı araç adedi, ciro katkısı ve prim/komisyon dökümü.
router.get('/reports/performance', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;

    const [myVehicles, myCustomersCount, myAppointments, myContractsCount] = await Promise.all([
      prisma.vehicle.findMany({
        where: { consultant_id: consultantId },
        include: { sale: true },
        orderBy: { created_at: 'desc' },
      }),
      prisma.customer.count({
        where: { consultant_id: consultantId },
      }),
      prisma.appointment.findMany({
        where: { consultant_id: consultantId },
        select: { status: true },
      }),
      prisma.contract.count({
        where: { vehicle: { consultant_id: consultantId } },
      }),
    ]);

    const now = new Date();
    const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);
    const monthlyTarget = 5;
    const commissionRatePct = 1.5; // %1.5 satış primi
    const acquisitionBonusPerVehicle = 2500; // Portföye kazandırılan her aktif/satılan araç başına 2.500 TL

    const soldVehicles = myVehicles.filter((v) => v.status === 'SOLD');
    const activeCount = myVehicles.filter((v) => v.status === 'ACTIVE').length;
    const reservedCount = myVehicles.filter((v) => v.status === 'RESERVED').length;
    const pendingApprovalCount = myVehicles.filter((v) => v.status === 'PENDING_APPROVAL').length;
    const acquiredVehiclesCount = myVehicles.length;

    let monthlySoldCount = 0;
    let totalTurnoverContribution = 0;
    let monthlyTurnoverContribution = 0;
    let totalSalesCommission = 0;

    const commissionBreakdown = soldVehicles.map((v) => {
      const salePrice = Number(v.sold_price ?? v.sale?.final_sale_price ?? v.price ?? 0);
      const soldDate = v.sold_at ? new Date(v.sold_at) : v.sale?.sale_date ? new Date(v.sale.sale_date) : null;
      const isThisMonth = soldDate !== null && soldDate >= startOfMonth;
      const commissionAmount = Math.round((salePrice * commissionRatePct) / 100);

      totalTurnoverContribution += salePrice;
      totalSalesCommission += commissionAmount;
      if (isThisMonth) {
        monthlySoldCount++;
        monthlyTurnoverContribution += salePrice;
      }

      return {
        vehicle_id: v.id,
        plate: v.plate,
        vehicle_title: `${v.brand} ${v.series_model}`,
        year: v.year,
        sold_at: soldDate ? soldDate.toISOString() : v.created_at.toISOString(),
        sale_price: salePrice,
        commission_rate_pct: commissionRatePct,
        commission_amount: commissionAmount,
      };
    });

    const qualifiedAcquiredCount = myVehicles.filter((v) =>
      ['ACTIVE', 'RESERVED', 'SOLD'].includes(v.status)
    ).length;
    const acquisitionBonusTotal = qualifiedAcquiredCount * acquisitionBonusPerVehicle;
    const totalCommissionEarned = totalSalesCommission + acquisitionBonusTotal;

    const effectiveSoldForTarget = monthlySoldCount > 0 ? monthlySoldCount : soldVehicles.length;
    const targetAchievementPct = Math.min(
      100,
      Math.round((effectiveSoldForTarget / monthlyTarget) * 100)
    );

    const completedAppointmentsCount = myAppointments.filter((a) => a.status === 'COMPLETED').length;
    const upcomingAppointmentsCount = myAppointments.filter((a) =>
      ['PENDING', 'CONFIRMED', 'SCHEDULED'].includes(a.status)
    ).length;

    return sendSuccess(
      res,
      {
        consultant_id: consultantId,
        consultant_name: req.user?.full_name || 'Carvo Danışmanı',
        monthly_sales_target: monthlyTarget,
        monthly_sold_count: monthlySoldCount,
        total_sold_count: soldVehicles.length,
        target_achievement_pct: targetAchievementPct,
        acquired_vehicles_count: acquiredVehiclesCount,
        active_vehicles_count: activeCount,
        reserved_vehicles_count: reservedCount,
        pending_approval_count: pendingApprovalCount,
        turnover_contribution: totalTurnoverContribution,
        monthly_turnover_contribution: monthlyTurnoverContribution,
        commission_rate_pct: commissionRatePct,
        sales_commission_earned: totalSalesCommission,
        acquisition_bonus_earned: acquisitionBonusTotal,
        total_commission_earned: totalCommissionEarned,
        total_customers_count: myCustomersCount,
        total_contracts_count: myContractsCount,
        completed_appointments_count: completedAppointmentsCount,
        upcoming_appointments_count: upcomingAppointmentsCount,
        commission_breakdown: commissionBreakdown,
      },
      'Danışman performans ve prim raporu hesaplandı'
    );
  } catch (error: any) {
    console.error('Consultant performance report error:', error);
    return sendError(res, 'Performans raporu hesaplanamadı: ' + error.message, 500);
  }
});

// 8. GET /api/consultant/notifications
// Yeni müşteri/randevu atamaları ve ilan onay/revize uyarılarını yalnızca bu danışman için listeler.
router.get('/notifications', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;

    const notifications = await prisma.notification.findMany({
      where: {
        OR: [
          { user_id: consultantId },
          { AND: [{ user_id: null }, { target_role: 'CONSULTANT' }] },
        ],
      },
      orderBy: { created_at: 'desc' },
      take: 50,
    });

    return sendSuccess(res, notifications, `${notifications.length} danışman bildirimi listelendi`);
  } catch (error: any) {
    console.error('Consultant notifications error:', error);
    return sendError(res, 'Bildirimler getirilemedi: ' + error.message, 500);
  }
});

// 8.1 PATCH /api/consultant/notifications/:id/read
router.patch('/notifications/:id/read', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;
    const { id } = req.params;

    const existing = await prisma.notification.findUnique({ where: { id } });
    if (
      !existing ||
      (existing.user_id && existing.user_id !== consultantId) ||
      (!existing.user_id && existing.target_role !== 'CONSULTANT')
    ) {
      return sendError(res, 'Bu bildirime erişim yetkiniz bulunmamaktadır.', 403);
    }

    const updated = await prisma.notification.update({
      where: { id },
      data: { is_read: true },
    });

    return sendSuccess(res, updated, 'Bildirim okundu olarak işaretlendi');
  } catch (error: any) {
    return sendError(res, 'Bildirim güncellenemedi: ' + error.message, 500);
  }
});

// 8.2 PATCH /api/consultant/notifications/read-all
router.patch('/notifications/read-all', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const consultantId = req.user!.id;

    await prisma.notification.updateMany({
      where: {
        is_read: false,
        OR: [
          { user_id: consultantId },
          { AND: [{ user_id: null }, { target_role: 'CONSULTANT' }] },
        ],
      },
      data: { is_read: true },
    });

    return sendSuccess(res, { updated: true }, 'Tüm danışman bildirimleri okundu işaretlendi');
  } catch (error: any) {
    return sendError(res, 'Bildirimler güncellenemedi: ' + error.message, 500);
  }
});

// 9. GET /api/consultant/customers/export/excel
// Danışmanın yalnızca kendine ait aktif müşterilerini Excel (.xlsx) olarak indirir
router.get('/customers/export/excel', async (req: AuthenticatedRequest, res: Response) => {
  try {
    await streamConsultantCustomersExcel(req.user!, res);
  } catch (error: any) {
    console.error('Consultant customers Excel export error:', error);
    if (!res.headersSent) {
      return sendError(res, 'Müşteri Excel raporu oluşturulamadı: ' + error.message, 500);
    }
  }
});

// 10. GET /api/consultant/vehicles/export/excel?scope=ALL|SOLD|RESERVED
// Danışmanın araç portföyünü (Tümü / Satışı Gerçekleşenler / Kaporası Alınanlar) Excel (.xlsx) olarak indirir
router.get('/vehicles/export/excel', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const scope = typeof req.query.scope === 'string' ? req.query.scope : 'ALL';
    await streamConsultantVehiclesExcel(req.user!, scope, res);
  } catch (error: any) {
    console.error('Consultant vehicles Excel export error:', error);
    if (!res.headersSent) {
      return sendError(res, 'Araç portföyü Excel raporu oluşturulamadı: ' + error.message, 500);
    }
  }
});

// 11. GET /api/consultant/analytics/sales?branch=ALL&month=ALL
// %100 veritabanı kaynaklı dinamik satış analizi (şube, ay, 6 aylık trend ve marka dağılımı)
router.get('/analytics/sales', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const branch = typeof req.query.branch === 'string' ? req.query.branch : 'ALL';
    const month = typeof req.query.month === 'string' ? req.query.month : 'ALL';
    const data = await computeLiveSalesAnalytics(branch, month);
    return sendSuccess(res, data, 'Veritabanı tabanlı satış analizi hesaplandı');
  } catch (error: any) {
    console.error('Live sales analytics error:', error);
    return sendError(res, 'Satış analizi hesaplanamadı: ' + error.message, 500);
  }
});

// 12. GET /api/consultant/analytics/market?model=ALL&region=T%C3%BCm%20T%C3%BCrkiye&months=6
// %100 veritabanı kaynaklı dinamik piyasa analizi (gerçek modeller, fiyat dağılımı ve trend)
router.get('/analytics/market', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const model = typeof req.query.model === 'string' ? req.query.model : 'ALL';
    const region = typeof req.query.region === 'string' ? req.query.region : 'Tüm Türkiye';
    const months = Number(req.query.months) || 6;
    const data = await computeLiveMarketAnalytics(model, region, months);
    return sendSuccess(res, data, 'Veritabanı tabanlı piyasa analizi hesaplandı');
  } catch (error: any) {
    console.error('Live market analytics error:', error);
    return sendError(res, 'Piyasa analizi hesaplanamadı: ' + error.message, 500);
  }
});

// 13. POST /api/consultant/upload-video?tour_type=EXTERIOR|INTERIOR
// 360° İç/Dış Video Turu yükleme (Ham ikili video akışı, 60 MB limit, /uploads/ altına kaydeder)
router.post(
  '/upload-video',
  express.raw({ type: '*/*', limit: '60mb' }),
  async (req: AuthenticatedRequest, res: Response) => {
    try {
      const tourTypeRaw =
        typeof req.query.tour_type === 'string' ? req.query.tour_type.trim().toUpperCase() : 'EXTERIOR';
      const tourType = tourTypeRaw === 'INTERIOR' ? 'INTERIOR' : 'EXTERIOR';

      const buffer = Buffer.isBuffer(req.body) ? req.body : null;
      if (!buffer || buffer.length === 0) {
        return sendError(res, 'Yüklenecek video verisi boş.', 400);
      }

      const contentType = String(req.headers['content-type'] || 'video/mp4').toLowerCase();
      const ext = contentType.includes('webm')
        ? 'webm'
        : contentType.includes('quicktime') || contentType.includes('mov')
          ? 'mov'
          : 'mp4';

      const uploadsDir = path.join(process.cwd(), 'uploads');
      if (!fs.existsSync(uploadsDir)) {
        fs.mkdirSync(uploadsDir, { recursive: true });
      }

      const baseName = `tour360_${tourType.toLowerCase()}_${Date.now()}_${crypto.randomBytes(4).toString('hex')}`;
      const saved = await saveUniversalVideoFile(uploadsDir, baseName, ext, buffer);

      let finalUrl = `/uploads/${saved.fileName}`;
      if (isSupabaseStorageEnabled()) {
        const diskPath = path.join(uploadsDir, saved.fileName);
        if (fs.existsSync(diskPath)) {
          const videoBytes = fs.readFileSync(diskPath);
          finalUrl = await uploadPublicAsset({
            folder: 'videos',
            fileName: saved.fileName,
            buffer: videoBytes,
            contentType: saved.fileName.endsWith('.mp4') ? 'video/mp4' : contentType,
          });
          fs.unlink(diskPath, () => {});
        }
      }

      return sendSuccess(
        res,
        {
          url: finalUrl,
          tour_type: tourType,
          size_bytes: saved.sizeBytes,
          transcoded: saved.transcoded,
        },
        `360° ${tourType === 'INTERIOR' ? 'İç' : 'Dış'} video turu sunucuya yüklendi`,
        201
      );
    } catch (error: any) {
      console.error('Upload 360 video error:', error);
      return sendError(res, 'Video yüklenemedi: ' + error.message, 500);
    }
  }
);

export default router;
