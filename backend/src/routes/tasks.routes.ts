import { Router, Response } from 'express';
import prisma from '../prisma';
import { authenticateToken, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';

/**
 * Görev ve Otomatik Gecikme Hatırlatıcıları Rotaları — /api/tasks/*
 * SQLite & PostgreSQL (Supabase) ile %100 uyumlu saf Prisma ORM sorguları.
 */
const router = Router();
router.use(authenticateToken);

function getTodayIso(): string {
  const now = new Date();
  const yyyy = now.getFullYear();
  const mm = String(now.getMonth() + 1).padStart(2, '0');
  const dd = String(now.getDate()).padStart(2, '0');
  return `${yyyy}-${mm}-${dd}`;
}

function diffDays(dateA: Date, dateB: Date): number {
  const ms = dateA.getTime() - dateB.getTime();
  return Math.floor(ms / (1000 * 60 * 60 * 24));
}

function daysUntilIso(isoDate?: string | null): number | null {
  if (!isoDate || !/^\d{4}-\d{2}-\d{2}/.test(isoDate)) return null;
  const target = new Date(`${isoDate.slice(0, 10)}T00:00:00`);
  if (Number.isNaN(target.getTime())) return null;
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.round((target.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
}

// GET /api/tasks
router.get('/', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = (req.user?.role || '').toUpperCase();
    if (!['ADMIN', 'CONSULTANT'].includes(role)) {
      return sendError(res, 'Bu modüle yalnızca İşletme Sahibi veya Danışman erişebilir.', 403);
    }

    const isAdmin = role === 'ADMIN';
    const todayIso = getTodayIso();
    const now = new Date();

    const taskWhere: any = isAdmin
      ? {}
      : {
          OR: [{ assigned_to_id: userId }, { created_by_id: userId }],
        };

    const [tasksRaw, vehicles, customers, appointments, documents, staffUsers] = await Promise.all([
      prisma.operationTask.findMany({
        where: taskWhere,
        orderBy: [{ due_date: 'asc' }, { created_at: 'desc' }],
      }),
      prisma.vehicle.findMany({
        where: isAdmin ? {} : { consultant_id: userId },
        select: {
          id: true,
          plate: true,
          brand: true,
          series_model: true,
          status: true,
          stock_entry_date: true,
          created_at: true,
          consultant_id: true,
        },
      }),
      prisma.customer.findMany({
        where: isAdmin ? { is_archived: false } : { is_archived: false, consultant_id: userId },
        select: {
          id: true,
          full_name: true,
          phone: true,
          lead_status: true,
          last_contact_at: true,
          consultant_id: true,
        },
      }),
      prisma.appointment.findMany({
        where: isAdmin
          ? { status: { in: ['PENDING', 'SCHEDULED', 'CONFIRMED'] } }
          : { consultant_id: userId, status: { in: ['PENDING', 'SCHEDULED', 'CONFIRMED'] } },
        include: {
          customer: { select: { full_name: true } },
          vehicle: { select: { brand: true, series_model: true, plate: true } },
        },
      }),
      prisma.vehicleDocument.findMany({
        where: {
          expiry_date: { not: null },
        },
        select: {
          id: true,
          title: true,
          expiry_date: true,
          vehicle_id: true,
          uploaded_by_id: true,
        },
      }),
      prisma.user.findMany({
        where: { role: { in: ['ADMIN', 'CONSULTANT'] }, is_active: true },
        select: { id: true, full_name: true, role: true },
        orderBy: { full_name: 'asc' },
      }),
    ]);

    const userMap = new Map(staffUsers.map((u) => [u.id, u.full_name]));
    const vehicleMap = new Map(vehicles.map((v) => [v.id, v]));
    const customerMap = new Map(customers.map((c) => [c.id, c]));

    const sortedTasks = [...tasksRaw].sort((a, b) => {
      const aDone = a.status === 'COMPLETED' ? 1 : 0;
      const bDone = b.status === 'COMPLETED' ? 1 : 0;
      if (aDone !== bDone) return aDone - bDone;
      return a.due_date.localeCompare(b.due_date);
    });

    const enrichedTasks = sortedTasks.map((t) => {
      const dueDiff = daysUntilIso(t.due_date);
      const isOverdue = t.status !== 'COMPLETED' && dueDiff !== null && dueDiff < 0;
      const v = t.vehicle_id ? vehicleMap.get(t.vehicle_id) : null;
      const c = t.customer_id ? customerMap.get(t.customer_id) : null;
      return {
        id: t.id,
        title: t.title,
        description: t.description,
        category: t.category,
        priority: t.priority,
        status: t.status,
        due_date: t.due_date,
        is_overdue: isOverdue,
        days_remaining: dueDiff,
        assigned_to_id: t.assigned_to_id,
        assigned_to_name: t.assigned_to_id ? userMap.get(t.assigned_to_id) || 'Atanmış Danışman' : 'Atanmamış',
        created_by_id: t.created_by_id,
        vehicle_id: t.vehicle_id,
        vehicle_label: v ? `${v.brand} ${v.series_model} (${v.plate})` : null,
        customer_id: t.customer_id,
        customer_name: c ? c.full_name : null,
        completed_at: t.completed_at,
        created_at: t.created_at,
      };
    });

    interface AutoReminder {
      id: string;
      type: string;
      severity: 'HIGH' | 'MEDIUM' | 'LOW';
      title: string;
      subtitle: string;
      days_metric: number;
      target_route: string | null;
      related_id: string | null;
      action_label: string;
    }

    const reminders: AutoReminder[] = [];

    for (const v of vehicles) {
      if (v.status === 'ACTIVE') {
        const entry = v.stock_entry_date || v.created_at;
        const days = Math.max(0, diffDays(now, new Date(entry)));
        if (days >= 25) {
          reminders.push({
            id: `stale_vehicle_${v.id}`,
            type: 'STALE_LISTING',
            severity: days >= 45 ? 'HIGH' : 'MEDIUM',
            title: `Stokta Uzun Bekleyen İlan (${days} Gün)`,
            subtitle: `${v.brand} ${v.series_model} (${v.plate}) — Fiyat veya ilan güncellemesi önerilir.`,
            days_metric: days,
            target_route: `vehicle_detail/${v.id}`,
            related_id: v.id,
            action_label: 'İlanı İncele',
          });
        }
      } else if (v.status === 'PENDING_APPROVAL' || v.status === 'PREPARATION') {
        const days = Math.max(0, diffDays(now, new Date(v.created_at)));
        reminders.push({
          id: `pending_vehicle_${v.id}`,
          type: 'EXPERTISE_OR_APPROVAL',
          severity: days >= 3 ? 'HIGH' : 'MEDIUM',
          title:
            v.status === 'PENDING_APPROVAL'
              ? 'Yönetici Onayı Bekleyen Araç'
              : 'Ekspertiz / Hazırlık Aşamasındaki Araç',
          subtitle: `${v.brand} ${v.series_model} (${v.plate}) • ${days} gündür bekliyor.`,
          days_metric: days,
          target_route: `vehicle_detail/${v.id}`,
          related_id: v.id,
          action_label: 'Araca Git',
        });
      }
    }

    for (const c of customers) {
      if (['CLOSED', 'CLOSED_WON'].includes((c.lead_status || '').toUpperCase())) continue;
      const daysSinceContact = Math.max(0, diffDays(now, new Date(c.last_contact_at)));
      if (daysSinceContact >= 5) {
        reminders.push({
          id: `customer_followup_${c.id}`,
          type: 'CUSTOMER_FOLLOWUP',
          severity: daysSinceContact >= 10 ? 'HIGH' : 'MEDIUM',
          title: `Geciken Müşteri Dönüşü (${daysSinceContact} Gün)`,
          subtitle: `${c.full_name} (${c.phone}) ile ${daysSinceContact} gündür yeni görüşme kaydı yok.`,
          days_metric: daysSinceContact,
          target_route: 'customers',
          related_id: c.id,
          action_label: 'Müşterilere Git',
        });
      }
    }

    for (const appt of appointments) {
      const diff = daysUntilIso(appt.appointment_date);
      if (diff !== null && diff <= 1) {
        const isPast = diff < 0;
        const vLabel = appt.vehicle ? `${appt.vehicle.brand} ${appt.vehicle.series_model}` : 'Genel Görüşme';
        reminders.push({
          id: `appointment_${appt.id}`,
          type: 'APPOINTMENT_REMINDER',
          severity: isPast ? 'HIGH' : 'MEDIUM',
          title: isPast
            ? `Gecikmiş / Kapatılmamış Randevu (${Math.abs(diff)} Gün)`
            : diff === 0
            ? `Bugünkü Randevu (${appt.appointment_time})`
            : `Yarınki Randevu (${appt.appointment_time})`,
          subtitle: `${appt.customer?.full_name || 'Müşteri'} • ${vLabel} (${appt.appointment_date})`,
          days_metric: diff,
          target_route: 'manage_appointments',
          related_id: appt.id,
          action_label: 'Randevulara Git',
        });
      }
    }

    const allowedVehicleIds = new Set(vehicles.map((v) => v.id));
    for (const doc of documents || []) {
      if (!doc.expiry_date) continue;
      if (!isAdmin && doc.vehicle_id && !allowedVehicleIds.has(doc.vehicle_id) && doc.uploaded_by_id !== userId) {
        continue;
      }
      const diff = daysUntilIso(doc.expiry_date);
      if (diff !== null && diff <= 30) {
        const v = doc.vehicle_id ? vehicleMap.get(doc.vehicle_id) : null;
        reminders.push({
          id: `doc_expiry_${doc.id}`,
          type: 'DOCUMENT_EXPIRING',
          severity: diff <= 7 ? 'HIGH' : 'MEDIUM',
          title:
            diff < 0
              ? `Süresi Dolmuş Evrak (${Math.abs(diff)} Gün)`
              : `Evrak Geçerliliği Yaklaşıyor (${diff} Gün)`,
          subtitle: `${doc.title}${v ? ` • ${v.plate}` : ''} (Son geçerlilik: ${doc.expiry_date})`,
          days_metric: diff,
          target_route: 'documents_center',
          related_id: doc.id,
          action_label: 'Evraklara Git',
        });
      }
    }

    const sevRank: Record<string, number> = { HIGH: 0, MEDIUM: 1, LOW: 2 };
    reminders.sort((a, b) => (sevRank[a.severity] ?? 2) - (sevRank[b.severity] ?? 2));

    const overdueCount = enrichedTasks.filter((t) => t.is_overdue).length;
    const pendingCount = enrichedTasks.filter((t) => t.status !== 'COMPLETED').length;
    const completedCount = enrichedTasks.filter((t) => t.status === 'COMPLETED').length;

    return sendSuccess(
      res,
      {
        today: todayIso,
        stats: {
          pending: pendingCount,
          overdue: overdueCount,
          completed: completedCount,
          auto_reminders_count: reminders.length,
        },
        tasks: enrichedTasks,
        reminders,
        staff: staffUsers,
        vehicles: vehicles.map((v) => ({
          id: v.id,
          label: `${v.brand} ${v.series_model} (${v.plate})`,
        })),
      },
      'Görevler ve gecikme hatırlatıcıları getirildi'
    );
  } catch (error: any) {
    console.error('List tasks error:', error);
    return sendError(res, 'Görevler alınamadı: ' + error.message, 500);
  }
});

// POST /api/tasks
router.post('/', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = (req.user?.role || '').toUpperCase();
    if (!['ADMIN', 'CONSULTANT'].includes(role)) {
      return sendError(res, 'Görev oluşturma yetkiniz yok.', 403);
    }

    const { title, description, category, priority, due_date, assigned_to_id, vehicle_id, customer_id } =
      req.body || {};

    if (!title || !String(title).trim()) {
      return sendError(res, 'Görev başlığı zorunludur.', 400);
    }

    const dueDateStr =
      typeof due_date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(due_date.trim())
        ? due_date.trim()
        : getTodayIso();

    const assigneeId = role === 'ADMIN' && assigned_to_id ? String(assigned_to_id) : userId;

    const created = await prisma.operationTask.create({
      data: {
        title: String(title).trim(),
        description: description ? String(description).trim() : null,
        category: (category || 'GENERAL').toString().toUpperCase(),
        priority: ['LOW', 'MEDIUM', 'HIGH'].includes(String(priority || '').toUpperCase())
          ? String(priority).toUpperCase()
          : 'MEDIUM',
        status: 'PENDING',
        due_date: dueDateStr,
        assigned_to_id: assigneeId,
        created_by_id: userId,
        vehicle_id: vehicle_id ? String(vehicle_id) : null,
        customer_id: customer_id ? String(customer_id) : null,
      },
    });

    if (assigneeId && assigneeId !== userId) {
      await prisma.notification
        .create({
          data: {
            target_role: 'CONSULTANT',
            user_id: assigneeId,
            title: 'Yeni Operasyon Görevi Atandı',
            message: `"${created.title}" görevi size atandı. Son tarih: ${created.due_date}`,
            category: 'INFO',
            target_route: 'tasks_reminders',
            related_id: created.id,
          },
        })
        .catch(() => {});
    }

    return sendSuccess(res, created, 'Görev başarıyla oluşturuldu', 201);
  } catch (error: any) {
    console.error('Create task error:', error);
    return sendError(res, 'Görev oluşturulamadı: ' + error.message, 500);
  }
});

// PATCH /api/tasks/:id
router.patch('/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = (req.user?.role || '').toUpperCase();
    const { id } = req.params;

    const existing = await prisma.operationTask.findUnique({ where: { id } });
    if (!existing) {
      return sendError(res, 'Görev bulunamadı.', 404);
    }

    if (role !== 'ADMIN' && existing.assigned_to_id !== userId && existing.created_by_id !== userId) {
      return sendError(res, 'Bu görevi güncelleme yetkiniz yok.', 403);
    }

    const { status, title, description, priority, due_date } = req.body || {};
    const nextStatus = status ? String(status).toUpperCase() : existing.status;

    const updated = await prisma.operationTask.update({
      where: { id },
      data: {
        ...(title && { title: String(title).trim() }),
        ...(description !== undefined && { description: description ? String(description).trim() : null }),
        ...(priority && { priority: String(priority).toUpperCase() }),
        ...(due_date && { due_date: String(due_date).trim() }),
        status: nextStatus,
        completed_at: nextStatus === 'COMPLETED' ? new Date() : null,
      },
    });

    return sendSuccess(res, updated, 'Görev güncellendi');
  } catch (error: any) {
    console.error('Update task error:', error);
    return sendError(res, 'Görev güncellenemedi: ' + error.message, 500);
  }
});

// DELETE /api/tasks/:id
router.delete('/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = (req.user?.role || '').toUpperCase();
    const { id } = req.params;

    const existing = await prisma.operationTask.findUnique({ where: { id } });
    if (!existing) {
      return sendError(res, 'Görev bulunamadı.', 404);
    }

    if (role !== 'ADMIN' && existing.created_by_id !== userId && existing.assigned_to_id !== userId) {
      return sendError(res, 'Bu görevi silme yetkiniz yok.', 403);
    }

    await prisma.operationTask.delete({ where: { id } });
    return sendSuccess(res, { id }, 'Görev silindi');
  } catch (error: any) {
    console.error('Delete task error:', error);
    return sendError(res, 'Görev silinemedi: ' + error.message, 500);
  }
});

export default router;
