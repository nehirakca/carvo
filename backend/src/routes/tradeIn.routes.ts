import { Router, Response } from 'express';
import prisma from '../prisma';
import { authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';

/**
 * Yönetici (ADMIN) ve Satış Danışmanı (CONSULTANT) Takas / Satış Teklifleri İnceleme Rotaları
 * /api/trade-in-offers/*
 */
const router = Router();
router.use(authenticateToken, requireRoles(['ADMIN', 'CONSULTANT']));

// 1. GET /api/trade-in-offers
// Tüm müşteri satış/takas tekliflerini zenginleştirilmiş halde listeler
router.get('/', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const statusFilter = typeof req.query.status === 'string' ? req.query.status.trim().toUpperCase() : 'ALL';

    const [offersRaw, users, vehicles] = await Promise.all([
      prisma.tradeInOffer.findMany({
        where: statusFilter !== 'ALL' ? { status: statusFilter } : {},
        orderBy: { created_at: 'desc' },
      }),
      prisma.user.findMany({
        select: { id: true, full_name: true, phone: true, email: true, role: true },
      }),
      prisma.vehicle.findMany({
        select: { id: true, brand: true, series_model: true, year: true, plate: true, price: true, cover_image_url: true },
      }),
    ]);

    const userMap = new Map(users.map((u) => [u.id, u]));
    const vehicleMap = new Map(vehicles.map((v) => [v.id, v]));

    const enriched = offersRaw.map((o) => {
      const customer = userMap.get(o.user_id);
      const reviewer = o.reviewed_by_id ? userMap.get(o.reviewed_by_id) : null;
      const targetV = o.target_vehicle_id ? vehicleMap.get(o.target_vehicle_id) : null;
      const effectiveTargetPrice = o.target_vehicle_price ?? targetV?.price ?? null;
      const effectiveOfferPrice = o.counter_offer_price ?? o.expected_price ?? null;
      const computedDiff =
        o.price_difference ??
        (effectiveTargetPrice != null && effectiveOfferPrice != null
          ? effectiveTargetPrice - effectiveOfferPrice
          : null);

      return {
        ...o,
        customer_name: customer?.full_name || 'Carvo Müşteri',
        customer_phone: o.contact_phone || customer?.phone || null,
        customer_email: customer?.email || null,
        reviewer_name: reviewer?.full_name || null,
        target_vehicle_price: effectiveTargetPrice,
        target_vehicle_cover: targetV?.cover_image_url || null,
        price_difference: computedDiff,
      };
    });

    const stats = {
      total: enriched.length,
      pending: enriched.filter((o) => o.status === 'PENDING' || o.status === 'REVIEWING').length,
      approved: enriched.filter((o) => o.status === 'APPROVED').length,
      counter_offer: enriched.filter((o) => o.status === 'COUNTER_OFFER').length,
      rejected: enriched.filter((o) => o.status === 'REJECTED').length,
    };

    return sendSuccess(res, { stats, offers: enriched }, `${enriched.length} takas/satış teklifi listelendi`);
  } catch (error: any) {
    console.error('Staff list trade-in offers error:', error);
    return sendError(res, 'Takas teklifleri getirilemedi: ' + error.message, 500);
  }
});

// 2. PATCH /api/trade-in-offers/:id/review
// Yönetici veya Satış Danışmanı teklifi onaylar, reddeder veya revize fiyat (counter_offer_price) sunar
router.patch('/:id/review', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const reviewerId = req.user!.id;
    const reviewerName = req.user?.full_name || 'Carvo Uzman Ekibi';
    const { id } = req.params;
    const { status, counter_offer_price, consultant_note } = req.body || {};

    const nextStatus = String(status || '').trim().toUpperCase();
    if (!['APPROVED', 'REJECTED', 'COUNTER_OFFER', 'REVIEWING'].includes(nextStatus)) {
      return sendError(res, 'Geçersiz inceleme durumu. (APPROVED, REJECTED, COUNTER_OFFER)', 400);
    }

    const existing = await prisma.tradeInOffer.findUnique({ where: { id } });
    if (!existing) {
      return sendError(res, 'Takas teklifi bulunamadı.', 404);
    }

    let revisedPrice: number | null = existing.counter_offer_price;
    if (nextStatus === 'COUNTER_OFFER') {
      const parsed = Number(counter_offer_price);
      if (!Number.isFinite(parsed) || parsed <= 0) {
        return sendError(res, 'Revize teklif için geçerli bir fiyat (TL) giriniz.', 400);
      }
      revisedPrice = parsed;
    } else if (counter_offer_price !== undefined && counter_offer_price !== null && counter_offer_price !== '') {
      const parsed = Number(counter_offer_price);
      if (Number.isFinite(parsed) && parsed > 0) revisedPrice = parsed;
    }

    const basePriceForDiff = revisedPrice ?? existing.expected_price;
    const updatedDiff =
      existing.target_vehicle_price != null && basePriceForDiff != null
        ? existing.target_vehicle_price - basePriceForDiff
        : existing.price_difference;

    const updated = await prisma.tradeInOffer.update({
      where: { id },
      data: {
        status: nextStatus,
        counter_offer_price: revisedPrice,
        price_difference: updatedDiff,
        consultant_note: consultant_note !== undefined ? String(consultant_note).trim() || null : existing.consultant_note,
        reviewed_by_id: reviewerId,
        reviewed_at: new Date(),
      },
    });

    // Müşteriye otomatik durum bildirimi gönder
    const vehicleTitle = `${existing.year} ${existing.brand} ${existing.series_model}`;
    const fmt = (n: number) => `${Math.round(n).toLocaleString('tr-TR')} TL`;

    let notifTitle = 'Takas Teklifiniz Güncellendi';
    let notifMsg = '';
    if (nextStatus === 'APPROVED') {
      notifTitle = 'Takas Teklifiniz Onaylandı!';
      notifMsg = `${vehicleTitle} için verdiğiniz teklif ${reviewerName} tarafından onaylandı.${
        updated.consultant_note ? ` Not: ${updated.consultant_note}` : ''
      }`;
    } else if (nextStatus === 'COUNTER_OFFER' && revisedPrice != null) {
      notifTitle = 'Takas Teklifinize Revize Fiyat Sunuldu';
      const diffTxt =
        updatedDiff != null
          ? updatedDiff >= 0
            ? ` (Üzerine ödenecek fark: ${fmt(updatedDiff)})`
            : ` (Alıcıya ödenecek fark: ${fmt(Math.abs(updatedDiff))})`
          : '';
      notifMsg = `${vehicleTitle} aracınız için ${reviewerName} tarafından revize takas bedeli sunuldu: ${fmt(revisedPrice)}${diffTxt}.${
        updated.consultant_note ? ` Not: ${updated.consultant_note}` : ''
      }`;
    } else if (nextStatus === 'REJECTED') {
      notifTitle = 'Takas Teklifiniz Değerlendirildi';
      notifMsg = `${vehicleTitle} için sunduğunuz teklif maalesef onaylanamadı.${
        updated.consultant_note ? ` Açıklama: ${updated.consultant_note}` : ''
      }`;
    }

    if (notifMsg) {
      await prisma.notification.create({
        data: {
          user_id: existing.user_id,
          target_role: 'CUSTOMER',
          title: notifTitle,
          message: notifMsg,
          category: 'TRADE_IN',
          target_route: 'sell_trade_in',
          related_id: existing.id,
          is_read: false,
        },
      });
    }

    const responseMsg =
      nextStatus === 'APPROVED'
        ? 'Takas teklifi onaylandı ve müşteriye bildirim gönderildi.'
        : nextStatus === 'COUNTER_OFFER'
        ? 'Revize takas fiyatı kaydedildi ve müşteriye iletildi.'
        : 'Teklif reddedildi ve müşteriye bildirim gönderildi.';

    return sendSuccess(res, updated, responseMsg);
  } catch (error: any) {
    console.error('Review trade-in offer error:', error);
    return sendError(res, 'Teklif güncellenemedi: ' + error.message, 500);
  }
});

export default router;
