import { Router, Response } from 'express';
import crypto from 'crypto';
import prisma from '../prisma';
import { authenticateToken, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';

/**
 * Görev ve Otomatik Gecikme Hatırlatıcıları Rotaları — /api/tasks/*
 * Erişim: ADMIN (tüm galeri görevleri + gecikmeleri) ve CONSULTANT (kendi görevleri + portföy gecikmeleri)
 */
const router = Router();
router.use(authenticateToken);

interface OperationTaskRow {
  id: string;
  title: string;
  description: string | null;
  category: string;
  priority: string;
  status: string;
  due_date: string;
  assigned_to_id: string | null;
  created_by_id: string | null;
  vehicle_id: string | null;
  customer_id: string | null;
  completed_at: string | null;
  created_at: string;
}

interface VehicleDocumentMiniRow {
  id: string;
  title: string;
  expiry_date: string | null;
  vehicle_id: string | null;
  uploaded_by_id: string | null;
}

async function ensureOperationTasksTable(): Promise<void> {
  await prisma.$executeRawUnsafe(`
    CREATE TABLE IF NOT EXISTS operation_tasks (
      id TEXT PRIMARY KEY,
      title TEXT NOT NULL,
      description TEXT,
      category TEXT NOT NULL DEFAULT 'GENERAL',
      priority TEXT NOT NULL DEFAULT 'MEDIUM',
      status TEXT NOT NULL DEFAULT 'PENDING',
      due_date TEXT NOT NULL,
      assigned_to_id TEXT,
      created_by_id TEXT,
      vehicle_id TEXT,
      customer_id TEXT,
      completed_at TEXT,
      created_at TEXT NOT NULL
    )
  `);
}

async function ensureDocumentsTableMini(): Promise<void> {
  await prisma.$executeRawUnsafe(`
    CREATE TABLE IF NOT EXISTS vehicle_documents (
      id TEXT PRIMARY KEY,
      title TEXT NOT NULL,
      doc_type TEXT NOT NULL,
      file_url TEXT NOT NULL,
      file_name TEXT NOT NULL,
      mime_type TEXT NOT NULL DEFAULT 'application/pdf',
      file_size_bytes INTEGER,
      expiry_date TEXT,
      notes TEXT,
      vehicle_id TEXT,
      contract_id TEXT,
      uploaded_by_id TEXT,
      is_customer_visible INTEGER NOT NULL DEFAULT 0,
      created_at TEXT NOT NULL
    )
  `);
}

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

    await ensureOperationTasksTable();
    await ensureDocumentsTableMini();

    const isAdmin = role === 'ADMIN';
    const todayIso = getTodayIso();
    const now = new Date();

    const [tasksRaw, vehicles, customers, appointments, documents, staffUsers] = await Promise.all([
      isAdmin
        ? prisma.$queryRawUnsafe<OperationTaskRow[]>(
            `SELECT * FROM operation_tasks ORDER BY CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END ASC, due_date ASC, created_at DESC`
          )
        : prisma.$queryRawUnsafe<OperationTaskRow[]>(
            `SELECT * FROM operation_tasks WHERE assigned_to_id = ? OR created_by_id = ? ORDER BY CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END ASC, due_date ASC, created_at DESC`,
            userId,
            userId
          ),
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
      prisma.$queryRawUnsafe<VehicleDocumentMiniRow[]>(
        `SELECT id, title, expiry_date, vehicle_id, uploaded_by_id FROM vehicle_documents WHERE expiry_date IS NOT NULL AND expiry_date != ''`
      ),
      prisma.user.findMany({
        where: { role: { in: ['ADMIN', 'CONSULTANT'] }, is_active: true },
        select: { id: true, full_name: true, role: true },
        orderBy: { full_name: 'asc' },
      }),
    ]);

    const userMap = new Map(staffUsers.map((u) => [u.id, u.full_name]));
    const vehicleMap = new Map(vehicles.map((v) => [v.id, v]));
    const customerMap = new Map(customers.map((c) => [c.id, c]));

    const enrichedTasks = (tasksRaw || []).map((t) => {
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

    await ensureOperationTasksTable();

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
    const id = crypto.randomUUID();
    const createdAt = new Date().toISOString();
    const normCategory = (category || 'GENERAL').toString().toUpperCase();
    const normPriority = ['LOW', 'MEDIUM', 'HIGH'].includes(String(priority || '').toUpperCase())
      ? String(priority).toUpperCase()
      : 'MEDIUM';

    await prisma.$executeRawUnsafe(
      `INSERT INTO operation_tasks (
        id, title, description, category, priority, status, due_date,
        assigned_to_id, created_by_id, vehicle_id, customer_id, completed_at, created_at
      ) VALUES (?, ?, ?, ?, ?, 'PENDING', ?, ?, ?, ?, ?, NULL, ?)`,
      id,
      String(title).trim(),
      description ? String(description).trim() : null,
      normCategory,
      normPriority,
      dueDateStr,
      assigneeId,
      userId,
      vehicle_id ? String(vehicle_id) : null,
      customer_id ? String(customer_id) : null,
      createdAt
    );

    if (assigneeId && assigneeId !== userId) {
      await prisma.notification
        .create({
          data: {
            target_role: 'CONSULTANT',
            user_id: assigneeId,
            title: 'Yeni Operasyon Görevi Atandı',
            message: `"${String(title).trim()}" görevi size atandı. Son tarih: ${dueDateStr}`,
            category: 'INFO',
            target_route: 'tasks_reminders',
            related_id: id,
          },
        })
        .catch(() => {});
    }

    const rows = await prisma.$queryRawUnsafe<OperationTaskRow[]>(
      `SELECT * FROM operation_tasks WHERE id = ? LIMIT 1`,
      id
    );
    return sendSuccess(res, rows[0], 'Görev başarıyla oluşturuldu', 201);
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

    await ensureOperationTasksTable();
    const rows = await prisma.$queryRawUnsafe<OperationTaskRow[]>(
      `SELECT * FROM operation_tasks WHERE id = ? LIMIT 1`,
      id
    );
    if (!rows || rows.length === 0) {
      return sendError(res, 'Görev bulunamadı.', 404);
    }
    const existing = rows[0];

    if (role !== 'ADMIN' && existing.assigned_to_id !== userId && existing.created_by_id !== userId) {
      return sendError(res, 'Bu görevi güncelleme yetkiniz yok.', 403);
    }

    const { status, title, description, priority, due_date } = req.body || {};
    const nextStatus = status ? String(status).toUpperCase() : existing.status;
    const nextTitle = title ? String(title).trim() : existing.title;
    const nextDesc = description !== undefined ? (description ? String(description).trim() : null) : existing.description;
    const nextPriority = priority ? String(priority).toUpperCase() : existing.priority;
    const nextDue = due_date ? String(due_date).trim() : existing.due_date;
    const completedAt = nextStatus === 'COMPLETED' ? new Date().toISOString() : null;

    await prisma.$executeRawUnsafe(
      `UPDATE operation_tasks SET title = ?, description = ?, priority = ?, due_date = ?, status = ?, completed_at = ? WHERE id = ?`,
      nextTitle,
      nextDesc,
      nextPriority,
      nextDue,
      nextStatus,
      completedAt,
      id
    );

    const updatedRows = await prisma.$queryRawUnsafe<OperationTaskRow[]>(
      `SELECT * FROM operation_tasks WHERE id = ? LIMIT 1`,
      id
    );
    return sendSuccess(res, updatedRows[0], 'Görev güncellendi');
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

    await ensureOperationTasksTable();
    const rows = await prisma.$queryRawUnsafe<OperationTaskRow[]>(
      `SELECT * FROM operation_tasks WHERE id = ? LIMIT 1`,
      id
    );
    if (!rows || rows.length === 0) {
      return sendError(res, 'Görev bulunamadı.', 404);
    }
    const existing = rows[0];

    if (role !== 'ADMIN' && existing.created_by_id !== userId && existing.assigned_to_id !== userId) {
      return sendError(res, 'Bu görevi silme yetkiniz yok.', 403);
    }

    await prisma.$executeRawUnsafe(`DELETE FROM operation_tasks WHERE id = ?`, id);
    return sendSuccess(res, { id }, 'Görev silindi');
  } catch (error: any) {
    console.error('Delete task error:', error);
    return sendError(res, 'Görev silinemedi: ' + error.message, 500);
  }
});

export default router;
