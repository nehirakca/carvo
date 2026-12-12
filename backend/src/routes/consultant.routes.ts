import { Router, Response } from 'express';
import prisma from '../prisma';
import { authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';

/**
 * Satış Danışmanı (CONSULTANT) İzole Modülü Rotaları — /api/consultant/*
 * Dosya Sahibi: Nehir Akca (feat/consultant-panel)
 *
 * Faz 1'de buraya eklenecek endpoint'ler (tamamı req.user.id ile izole):
 * - GET  /api/consultant/vehicles
 * - POST /api/consultant/vehicles (status = PENDING_APPROVAL + yönetici bildirimi)
 * - GET  /api/consultant/customers
 * - POST /api/consultant/customers
 * - GET  /api/consultant/appointments
 * - GET  /api/consultant/archive?tab=vehicles|contracts|customers
 * - GET  /api/consultant/reports/performance
 * - GET  /api/consultant/notifications
 */
const router = Router();

router.use(authenticateToken, requireRoles(['CONSULTANT', 'ADMIN']));

router.get('/health', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const myVehicles = await prisma.vehicle.count({
      where: { consultant_id: req.user?.id },
    });
    return sendSuccess(
      res,
      { module: 'CONSULTANT', status: 'READY', consultantId: req.user?.id, myVehicles },
      'Danışman modülü aktif'
    );
  } catch (err: any) {
    return sendError(res, err.message || 'Consultant health hatası', 500);
  }
});

export default router;
