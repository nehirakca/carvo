import { Router, Response } from 'express';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { optionalAuth, authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';
import { enrichVehicleForRole, computeAdminKpi, closeVehicleSaleRecord } from '../utils/portfolioHelpers';

const router = Router();

// GET /api/portfolio
// Üst KPI özetleri, durum filtreleri, stok yaşı ve rol bazlı maliyet/kâr verisi döner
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
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    const enrichedVehicles = vehicles.map((v) => enrichVehicleForRole(v, role));
    const kpi = role === 'ADMIN' ? await computeAdminKpi() : null;

    return sendSuccess(
      res,
      {
        kpi,
        vehicles: enrichedVehicles,
      },
      `${enrichedVehicles.length} adet araç portföyü getirildi`
    );
  } catch (error: any) {
    console.error('Portfolio error:', error);
    return sendError(res, 'Portföy getirilemedi: ' + error.message, 500);
  }
});

// POST /api/portfolio/:id/expenses (Masraf ekle - Sadece ADMIN)
router.post('/:id/expenses', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { id } = req.params;
    const category = req.body.expense_type || req.body.category;
    const { amount, description, receipt_image_url, expense_date } = req.body;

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
        receipt_image_url: receipt_image_url || null,
        expense_date: expense_date ? new Date(expense_date) : new Date(),
        created_by: req.user?.id || null,
      },
    });

    const updated = await prisma.vehicle.findUnique({
      where: { id },
      include: {
        expenses: { orderBy: { created_at: 'desc' } },
        sale: true,
        consultant: { select: { id: true, full_name: true, phone: true } },
        approver: { select: { id: true, full_name: true } },
      },
    });

    return sendSuccess(res, enrichVehicleForRole(updated, req.user?.role), 'Masraf kalemi eklendi ve maliyet güncellendi', 201);
  } catch (error: any) {
    return sendError(res, 'Masraf eklenemedi: ' + error.message, 500);
  }
});

// POST /api/portfolio/:id/close-sale (Tek Adımda Satış Kapatma - Sadece ADMIN)
router.post('/:id/close-sale', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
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
    console.error('Close sale error:', error);
    return sendError(res, 'Satış kapatılamadı: ' + msg, 500);
  }
});

export default router;
