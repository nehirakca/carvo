import { Router, Response } from 'express';
import prisma from '../prisma';
import { authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';

/**
 * İşletme Sahibi (ADMIN) Modülü Rotaları — /api/admin/*
 * Dosya Sahibi: Nazife Boharalı (feat/admin-panel)
 *
 * Faz 1'de buraya eklenecek endpoint'ler:
 * - GET   /api/admin/vehicles
 * - POST  /api/admin/vehicles
 * - PATCH /api/admin/vehicles/:id/approve
 * - GET   /api/admin/customers
 * - GET   /api/admin/appointments
 * - GET   /api/admin/archive?tab=vehicles|contracts|customers
 * - GET   /api/admin/reports/executive
 * - GET   /api/admin/notifications
 */
const router = Router();

router.use(authenticateToken, requireRoles(['ADMIN']));

router.get('/health', async (_req: AuthenticatedRequest, res: Response) => {
  try {
    const vehicleCount = await prisma.vehicle.count();
    return sendSuccess(res, { module: 'ADMIN', status: 'READY', vehicleCount }, 'Admin modülü aktif');
  } catch (err: any) {
    return sendError(res, err.message || 'Admin health hatası', 500);
  }
});

export default router;
