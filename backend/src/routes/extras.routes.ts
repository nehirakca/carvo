import { Router, Response } from 'express';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { authenticateToken, AuthenticatedRequest } from '../middleware/auth';
import { computeAdminKpi } from '../utils/portfolioHelpers';

const router = Router();

// GET /api/favorites
router.get('/favorites', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    if (!req.user) {
      return sendError(res, 'Oturum gereklidir.', 401);
    }

    const favorites = await prisma.favorite.findMany({
      where: { user_id: req.user.id },
      orderBy: { created_at: 'desc' },
      select: { vehicle_id: true },
    });

    const vehicleIds = favorites.map((f) => f.vehicle_id);
    return sendSuccess(res, vehicleIds, `${vehicleIds.length} favori araç listelendi`);
  } catch (error: any) {
    return sendError(res, 'Favoriler getirilemedi: ' + error.message, 500);
  }
});

// POST /api/favorites/toggle
router.post('/favorites/toggle', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    if (!req.user) {
      return sendError(res, 'Oturum gereklidir.', 401);
    }
    const { vehicle_id } = req.body;
    if (!vehicle_id) {
      return sendError(res, 'vehicle_id zorunludur.', 400);
    }

    const existing = await prisma.favorite.findUnique({
      where: {
        user_id_vehicle_id: {
          user_id: req.user.id,
          vehicle_id,
        },
      },
    });

    let favorited = false;
    if (existing) {
      await prisma.favorite.delete({ where: { id: existing.id } });
      favorited = false;
    } else {
      await prisma.favorite.create({
        data: {
          user_id: req.user.id,
          vehicle_id,
        },
      });
      favorited = true;
    }

    const allFavs = await prisma.favorite.findMany({
      where: { user_id: req.user.id },
      select: { vehicle_id: true },
    });

    return sendSuccess(
      res,
      {
        favorited,
        vehicle_ids: allFavs.map((f) => f.vehicle_id),
      },
      favorited
        ? 'Araç favorilere eklendi • Fiyat düştüğünde bildirim alacaksınız'
        : 'Araç favorilerden çıkarıldı'
    );
  } catch (error: any) {
    return sendError(res, 'Favori güncellenemedi: ' + error.message, 500);
  }
});

// GET /api/notifications
router.get('/notifications', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    if (!req.user) {
      return sendError(res, 'Oturum gereklidir.', 401);
    }

    const notifications = await prisma.notification.findMany({
      where: {
        OR: [
          { user_id: req.user.id },
          { target_role: req.user.role },
          { target_role: 'ALL' },
        ],
      },
      orderBy: { created_at: 'desc' },
      take: 40,
    });

    return sendSuccess(res, notifications, `${notifications.length} bildirim getirildi`);
  } catch (error: any) {
    return sendError(res, 'Bildirimler getirilemedi: ' + error.message, 500);
  }
});

// PATCH /api/notifications/:id/read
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

// PATCH /api/notifications/read-all
router.patch('/notifications/read-all', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    if (!req.user) {
      return sendError(res, 'Oturum gereklidir.', 401);
    }

    await prisma.notification.updateMany({
      where: {
        is_read: false,
        OR: [
          { user_id: req.user.id },
          { target_role: req.user.role },
          { target_role: 'ALL' },
        ],
      },
      data: { is_read: true },
    });

    return sendSuccess(res, { updated: true }, 'Tüm bildirimler okundu işaretlendi');
  } catch (error: any) {
    return sendError(res, 'Bildirimler güncellenemedi: ' + error.message, 500);
  }
});

// GET /api/reports/summary (Rol Bazlı Canlı Özet Rapor)
router.get('/reports/summary', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    if (!req.user) {
      return sendError(res, 'Oturum gereklidir.', 401);
    }

    const role = req.user.role;
    if (role === 'ADMIN') {
      const kpi = await computeAdminKpi();
      const pendingAppointments = await prisma.appointment.count({ where: { status: 'PENDING' } });
      const totalContracts = await prisma.contract.count();
      return sendSuccess(
        res,
        {
          role,
          active_vehicles: kpi.active_count,
          active_market_value: kpi.active_market_value,
          preparation_vehicles: kpi.preparation_count,
          pending_approvals: kpi.pending_approval_count,
          sold_this_month: kpi.monthly_sold_count,
          monthly_turnover: kpi.monthly_turnover,
          monthly_net_profit: kpi.monthly_net_profit,
          pending_appointments: pendingAppointments,
          total_contracts: totalContracts,
          average_days_to_sell: kpi.average_days_to_sell,
        },
        'Yönetici özet raporu getirildi'
      );
    }

    if (role === 'CONSULTANT') {
      const activeVehicles = await prisma.vehicle.count({ where: { status: 'ACTIVE' } });
      const pendingApprovals = await prisma.vehicle.count({ where: { status: 'PENDING_APPROVAL' } });
      const totalCustomers = await prisma.customer.count();
      const totalAppointments = await prisma.appointment.count();
      const totalContracts = await prisma.contract.count();
      return sendSuccess(
        res,
        {
          role,
          active_vehicles: activeVehicles,
          pending_approvals: pendingApprovals,
          total_customers: totalCustomers,
          total_appointments: totalAppointments,
          total_contracts: totalContracts,
        },
        'Danışman çalışma raporu getirildi'
      );
    }

    // CUSTOMER
    const customerRows = await prisma.customer.findMany({
      where: { OR: [{ email: req.user.email }, { full_name: req.user.full_name }] },
      select: { id: true },
    });
    const cIds = customerRows.map((c) => c.id);
    const myAppointments = cIds.length
      ? await prisma.appointment.count({ where: { customer_id: { in: cIds } } })
      : 0;
    const pendingAppts = cIds.length
      ? await prisma.appointment.count({ where: { customer_id: { in: cIds }, status: 'PENDING' } })
      : 0;
    const confirmedAppts = cIds.length
      ? await prisma.appointment.count({ where: { customer_id: { in: cIds }, status: { in: ['CONFIRMED', 'SCHEDULED'] } } })
      : 0;
    const favoritesCount = await prisma.favorite.count({ where: { user_id: req.user.id } });
    const activeShowroomCount = await prisma.vehicle.count({ where: { status: 'ACTIVE' } });

    return sendSuccess(
      res,
      {
        role,
        my_appointments: myAppointments,
        pending_appointments: pendingAppts,
        confirmed_appointments: confirmedAppts,
        favorites_count: favoritesCount,
        active_showroom_count: activeShowroomCount,
      },
      'Müşteri özet raporu getirildi'
    );
  } catch (error: any) {
    return sendError(res, 'Rapor özeti getirilemedi: ' + error.message, 500);
  }
});

export default router;
