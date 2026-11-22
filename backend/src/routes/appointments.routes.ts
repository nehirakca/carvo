import { Router, Response } from 'express';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { optionalAuth, AuthenticatedRequest } from '../middleware/auth';

const router = Router();

// GET /api/appointments
// Danışman ve tarihe göre randevuları listeler
router.get('/', async (req, res: Response) => {
  try {
    const { consultant_id, date, status } = req.query;

    const whereClause: any = {};

    if (consultant_id && typeof consultant_id === 'string' && consultant_id !== 'ALL') {
      whereClause.consultant_id = consultant_id;
    }

    if (date && typeof date === 'string') {
      whereClause.appointment_date = date;
    }

    if (status && typeof status === 'string' && status !== 'ALL') {
      whereClause.status = status;
    }

    const appointments = await prisma.appointment.findMany({
      where: whereClause,
      orderBy: [
        { appointment_date: 'asc' },
        { appointment_time: 'asc' },
      ],
      include: {
        customer: {
          select: {
            id: true,
            full_name: true,
            phone: true,
            email: true,
          },
        },
        consultant: {
          select: {
            id: true,
            full_name: true,
            phone: true,
          },
        },
        vehicle: {
          select: {
            id: true,
            brand: true,
            series_model: true,
            plate: true,
            cover_image_url: true,
            price: true,
          },
        },
      },
    });

    return sendSuccess(res, appointments, `${appointments.length} randevu listelendi`);
  } catch (error: any) {
    console.error('List appointments error:', error);
    return sendError(res, 'Randevular listelenirken hata oluştu: ' + error.message, 500);
  }
});

// POST /api/appointments
// Yeni randevu oluşturur ve aynı saat/danışman çakışmasını doğrular
router.post('/', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const {
      appointment_date,
      appointment_time,
      type,
      vehicle_id,
      customer_id,
      consultant_id,
      notes,
    } = req.body;

    if (!appointment_date || !appointment_time || !customer_id) {
      return sendError(res, 'Randevu tarihi, saati ve müşteri seçimi zorunludur.', 400);
    }

    // Danışman belirlenmesi: istekten veya oturum açan kullanıcıdan veya ilk danışmandan
    let effectiveConsultantId = consultant_id || req.user?.id;
    if (!effectiveConsultantId) {
      const firstConsultant = await prisma.user.findFirst({
        where: { role: 'CONSULTANT' },
      });
      effectiveConsultantId = firstConsultant?.id;
    }

    if (!effectiveConsultantId) {
      return sendError(res, 'Geçerli bir satış danışmanı belirlenemedi.', 400);
    }

    // ÇAKIŞMA KONTROLÜ: Aynı danışmanın aynı tarih ve saatte aktif randevusu var mı?
    const conflict = await prisma.appointment.findFirst({
      where: {
        consultant_id: effectiveConsultantId,
        appointment_date: appointment_date.trim(),
        appointment_time: appointment_time.trim(),
        status: { not: 'CANCELLED' },
      },
    });

    if (conflict) {
      return sendError(
        res,
        'Seçilen danışmanın belirtilen tarih ve saatte başka bir randevusu mevcuttur! Lütfen farklı bir saat seçiniz.',
        400
      );
    }

    const newAppointment = await prisma.appointment.create({
      data: {
        appointment_date: appointment_date.trim(),
        appointment_time: appointment_time.trim(),
        type: type || 'TEST_DRIVE',
        status: 'SCHEDULED',
        vehicle_id: vehicle_id || null,
        customer_id: customer_id.trim(),
        consultant_id: effectiveConsultantId,
        notes: notes ? notes.trim() : null,
      },
      include: {
        customer: true,
        consultant: true,
        vehicle: true,
      },
    });

    return sendSuccess(res, newAppointment, 'Randevu başarıyla takvime eklendi', 201);
  } catch (error: any) {
    console.error('Create appointment error:', error);
    return sendError(res, 'Randevu oluşturulamadı: ' + error.message, 500);
  }
});

// PATCH /api/appointments/:id/status
router.patch('/:id/status', async (req, res: Response) => {
  try {
    const { id } = req.params;
    const { status } = req.body;

    if (!status || !['SCHEDULED', 'COMPLETED', 'CANCELLED'].includes(status)) {
      return sendError(res, 'Geçersiz randevu durumu.', 400);
    }

    const updated = await prisma.appointment.update({
      where: { id },
      data: { status },
      include: { customer: true, vehicle: true },
    });

    return sendSuccess(res, updated, `Randevu durumu '${status}' olarak güncellendi`);
  } catch (error: any) {
    return sendError(res, 'Durum güncellenemedi: ' + error.message, 500);
  }
});

export default router;
