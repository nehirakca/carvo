import { Router, Response } from 'express';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { optionalAuth, authenticateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';

const router = Router();

async function updateAppointmentById(id: string, body: any) {
  const { status, consultant_id, notes } = body;
  const existing = await prisma.appointment.findUnique({ where: { id } });
  if (!existing) {
    throw new Error('NOT_FOUND:Randevu bulunamadı.');
  }

  if (status && !['PENDING', 'CONFIRMED', 'SCHEDULED', 'COMPLETED', 'CANCELLED'].includes(status)) {
    throw new Error('VALIDATION:Geçersiz randevu durumu.');
  }

  if (consultant_id && consultant_id !== existing.consultant_id) {
    const conflict = await prisma.appointment.findFirst({
      where: {
        id: { not: id },
        consultant_id,
        appointment_date: existing.appointment_date,
        appointment_time: existing.appointment_time,
        status: { not: 'CANCELLED' },
      },
    });
    if (conflict) {
      throw new Error('VALIDATION:Seçilen danışman bu tarih ve saatte başka bir randevuya sahiptir.');
    }
  }

  const data: any = {};
  if (status) data.status = status;
  if (consultant_id) data.consultant_id = consultant_id;
  if (notes !== undefined) data.notes = notes;

  const updated = await prisma.appointment.update({
    where: { id },
    data,
    include: { customer: true, consultant: true, vehicle: true },
  });

  if (status === 'CONFIRMED' || consultant_id) {
    await prisma.notification.create({
      data: {
        target_role: 'CUSTOMER',
        title: 'Randevunuz Güncellendi',
        message: `${updated.appointment_date} ${updated.appointment_time} tarihli randevunuz için danışman (${updated.consultant?.full_name}) atandı.`,
        category: 'APPOINTMENT',
        target_route: 'reports',
        related_id: updated.id,
      },
    });
  }

  return updated;
}

// GET /api/appointments/admin (Sadece Patron / ADMIN - PENDING talepler en üstte)
router.get('/admin', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const appointments = await prisma.appointment.findMany({
      orderBy: [
        { appointment_date: 'asc' },
        { appointment_time: 'asc' },
      ],
      include: {
        customer: { select: { id: true, full_name: true, phone: true, email: true } },
        consultant: { select: { id: true, full_name: true, phone: true } },
        vehicle: { select: { id: true, brand: true, series_model: true, plate: true, cover_image_url: true, price: true } },
      },
    });

    const sorted = appointments.sort((a, b) => {
      const score = (s: string) => (s === 'PENDING' ? 0 : s === 'CONFIRMED' || s === 'SCHEDULED' ? 1 : 2);
      return score(a.status) - score(b.status);
    });

    return sendSuccess(res, sorted, `${sorted.length} gelen randevu listelendi`);
  } catch (error: any) {
    return sendError(res, 'Gelen randevular getirilemedi: ' + error.message, 500);
  }
});

// PATCH /api/appointments/admin/:id (Patron onayı / danışman ataması)
router.patch('/admin/:id', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const updated = await updateAppointmentById(req.params.id, req.body);
    return sendSuccess(res, updated, 'Randevu yönetici tarafından güncellendi');
  } catch (error: any) {
    const msg = String(error.message || '');
    if (msg.startsWith('NOT_FOUND:')) return sendError(res, msg.replace('NOT_FOUND:', ''), 404);
    if (msg.startsWith('VALIDATION:')) return sendError(res, msg.replace('VALIDATION:', ''), 400);
    return sendError(res, 'Randevu güncellenemedi: ' + msg, 500);
  }
});

// GET /api/appointments
// Danışman ve tarihe göre randevuları listeler; CUSTOMER ise sadece kendi randevularını döner
router.get('/', optionalAuth, async (req: AuthenticatedRequest, res: Response) => {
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

    if (req.user?.role === 'CUSTOMER') {
      const customerRecords = await prisma.customer.findMany({
        where: {
          OR: [
            { email: req.user.email },
            { full_name: req.user.full_name },
          ],
        },
        select: { id: true },
      });
      const customerIds = customerRecords.map((c) => c.id);
      whereClause.customer_id = { in: customerIds.length > 0 ? customerIds : ['__none__'] };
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

    if (!appointment_date || !appointment_time) {
      return sendError(res, 'Randevu tarihi ve saati zorunludur.', 400);
    }

    let effectiveCustomerId = customer_id ? String(customer_id).trim() : '';

    // Eğer müşteri kendi oturumuyla randevu alıyorsa Customer kaydını otomatik bul veya oluştur
    if (!effectiveCustomerId && req.user) {
      let existingCustomer = await prisma.customer.findFirst({
        where: { email: req.user.email },
      });
      if (!existingCustomer) {
        const userRecord = await prisma.user.findUnique({ where: { id: req.user.id } });
        existingCustomer = await prisma.customer.create({
          data: {
            full_name: req.user.full_name,
            email: req.user.email,
            phone: userRecord?.phone || '05000000000',
            customer_type: 'BUYER',
            lead_status: 'POTENTIAL',
            interested_vehicle_id: vehicle_id || null,
          },
        });
      }
      effectiveCustomerId = existingCustomer.id;
    }

    if (!effectiveCustomerId) {
      return sendError(res, 'Randevu için müşteri seçimi zorunludur.', 400);
    }

    // Danışman belirlenmesi: istekten veya ilk aktif danışmandan
    let effectiveConsultantId = consultant_id;
    if (!effectiveConsultantId && req.user?.role === 'CONSULTANT') {
      effectiveConsultantId = req.user.id;
    }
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

    // Müşteri talepleri Yönetici onayına (PENDING) düşer; çalışan/yönetici direkt SCHEDULED açar
    const initialStatus = req.user?.role === 'CUSTOMER' ? 'PENDING' : 'SCHEDULED';

    const newAppointment = await prisma.appointment.create({
      data: {
        appointment_date: appointment_date.trim(),
        appointment_time: appointment_time.trim(),
        type: type || 'TEST_DRIVE',
        status: initialStatus,
        vehicle_id: vehicle_id || null,
        customer_id: effectiveCustomerId,
        consultant_id: effectiveConsultantId,
        notes: notes ? notes.trim() : null,
      },
      include: {
        customer: true,
        consultant: true,
        vehicle: true,
      },
    });

    if (initialStatus === 'PENDING') {
      await prisma.notification.create({
        data: {
          target_role: 'ADMIN',
          title: 'Yeni Randevu Talebi',
          message: `${newAppointment.customer?.full_name || 'Müşteri'}, ${appointment_date} ${appointment_time} için randevu talep etti.`,
          category: 'APPOINTMENT',
          related_id: newAppointment.id,
        },
      });
    }

    const msg = initialStatus === 'PENDING'
      ? 'Randevu talebiniz alındı ve galeri yönetici onayına gönderildi'
      : 'Randevu başarıyla takvime eklendi';

    return sendSuccess(res, newAppointment, msg, 201);
  } catch (error: any) {
    console.error('Create appointment error:', error);
    return sendError(res, 'Randevu oluşturulamadı: ' + error.message, 500);
  }
});

// PATCH /api/appointments/:id (Patron onayı, danışman ataması, durum ve not güncelleme)
router.patch('/:id', authenticateToken, requireRoles(['ADMIN', 'CONSULTANT']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const updated = await updateAppointmentById(req.params.id, req.body);
    return sendSuccess(res, updated, 'Randevu güncellendi');
  } catch (error: any) {
    const msg = String(error.message || '');
    if (msg.startsWith('NOT_FOUND:')) return sendError(res, msg.replace('NOT_FOUND:', ''), 404);
    if (msg.startsWith('VALIDATION:')) return sendError(res, msg.replace('VALIDATION:', ''), 400);
    return sendError(res, 'Randevu güncellenemedi: ' + msg, 500);
  }
});

// PATCH /api/appointments/:id/status (Geriye dönük uyumluluk)
router.patch('/:id/status', async (req, res: Response) => {
  try {
    const { id } = req.params;
    const { status } = req.body;

    if (!status || !['PENDING', 'CONFIRMED', 'SCHEDULED', 'COMPLETED', 'CANCELLED'].includes(status)) {
      return sendError(res, 'Geçersiz randevu durumu.', 400);
    }

    const updated = await prisma.appointment.update({
      where: { id },
      data: { status },
      include: { customer: true, consultant: true, vehicle: true },
    });

    return sendSuccess(res, updated, `Randevu durumu '${status}' olarak güncellendi`);
  } catch (error: any) {
    return sendError(res, 'Durum güncellenemedi: ' + error.message, 500);
  }
});

export default router;
