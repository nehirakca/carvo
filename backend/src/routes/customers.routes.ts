import { Router, Response } from 'express';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { optionalAuth, AuthenticatedRequest } from '../middleware/auth';

const router = Router();

// GET /api/customers
// Aktif (is_archived = false) müşterileri listeler ve arama yapar
router.get('/', async (req, res: Response) => {
  try {
    const { search, customer_type, lead_status } = req.query;

    const whereClause: any = {
      is_archived: false,
    };

    if (customer_type && typeof customer_type === 'string' && customer_type !== 'ALL') {
      whereClause.customer_type = customer_type;
    }

    if (lead_status && typeof lead_status === 'string' && lead_status !== 'ALL') {
      whereClause.lead_status = lead_status;
    }

    if (search && typeof search === 'string') {
      const q = search.trim();
      whereClause.OR = [
        { full_name: { contains: q } },
        { phone: { contains: q } },
        { email: { contains: q } },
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
          select: {
            id: true,
            full_name: true,
            phone: true,
          },
        },
      },
    });

    return sendSuccess(res, customers, `${customers.length} müşteri kaydı listelendi`);
  } catch (error: any) {
    console.error('List customers error:', error);
    return sendError(res, 'Müşteriler alınamadı: ' + error.message, 500);
  }
});

// POST /api/customers
// Yeni müşteri oluşturur
router.post('/', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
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
      consultant_id,
    } = req.body;

    if (!full_name || !phone) {
      return sendError(res, 'Müşteri adı ve telefon numarası zorunludur.', 400);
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

    const assignedConsultantId = consultant_id || req.user?.id || null;

    const newCustomer = await prisma.customer.create({
      data: {
        full_name: full_name.trim(),
        tc_tax_no: tc_tax_no ? tc_tax_no.trim() : null,
        phone: phone.trim(),
        email: email ? email.trim().toLowerCase() : null,
        customer_type: customer_type || 'BUYER',
        lead_status: lead_status || 'POTENTIAL',
        interested_vehicle_id: interested_vehicle_id || null,
        budget_min: budget_min ? parseFloat(budget_min.toString()) : null,
        budget_max: budget_max ? parseFloat(budget_max.toString()) : null,
        notes: notes ? notes.trim() : null,
        consultant_id: assignedConsultantId,
        last_contact_at: new Date(),
      },
      include: {
        interested_vehicle: true,
      },
    });

    return sendSuccess(res, newCustomer, 'Yeni müşteri kaydı başarıyla oluşturuldu', 201);
  } catch (error: any) {
    console.error('Create customer error:', error);
    return sendError(res, 'Müşteri kaydedilemedi: ' + error.message, 500);
  }
});

// PATCH /api/customers/:id
// Müşteri bilgisi / statü güncelleme
router.patch('/:id', async (req, res: Response) => {
  try {
    const { id } = req.params;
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
      is_archived,
    } = req.body;

    const customer = await prisma.customer.findUnique({ where: { id } });
    if (!customer) {
      return sendError(res, 'Müşteri kaydı bulunamadı.', 404);
    }

    const updated = await prisma.customer.update({
      where: { id },
      data: {
        ...(full_name && { full_name: full_name.trim() }),
        ...(tc_tax_no !== undefined && { tc_tax_no: tc_tax_no ? tc_tax_no.trim() : null }),
        ...(phone && { phone: phone.trim() }),
        ...(email !== undefined && { email: email ? email.trim().toLowerCase() : null }),
        ...(customer_type && { customer_type }),
        ...(lead_status && { lead_status }),
        ...(interested_vehicle_id !== undefined && { interested_vehicle_id }),
        ...(budget_min !== undefined && { budget_min: budget_min ? parseFloat(budget_min.toString()) : null }),
        ...(budget_max !== undefined && { budget_max: budget_max ? parseFloat(budget_max.toString()) : null }),
        ...(notes !== undefined && { notes }),
        ...(is_archived !== undefined && { is_archived: Boolean(is_archived) }),
        last_contact_at: new Date(),
      },
      include: {
        interested_vehicle: true,
      },
    });

    return sendSuccess(res, updated, 'Müşteri kaydı güncellendi');
  } catch (error: any) {
    console.error('Update customer error:', error);
    return sendError(res, 'Müşteri güncellenemedi: ' + error.message, 500);
  }
});

// GET /api/customers/:id
router.get('/:id', async (req, res: Response) => {
  try {
    const { id } = req.params;
    const customer = await prisma.customer.findUnique({
      where: { id },
      include: {
        interested_vehicle: true,
        consultant: true,
        appointments: true,
      },
    });

    if (!customer) {
      return sendError(res, 'Müşteri bulunamadı.', 404);
    }

    return sendSuccess(res, customer, 'Müşteri detayları getirildi');
  } catch (error: any) {
    return sendError(res, 'Müşteri detayları alınamadı: ' + error.message, 500);
  }
});

export default router;
