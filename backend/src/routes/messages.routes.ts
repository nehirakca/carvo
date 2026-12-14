import { Router, Response } from 'express';
import crypto from 'crypto';
import prisma from '../prisma';
import { authenticateToken, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';

/**
 * Uygulama İçi Mesajlaşma Rotaları (Müşteri <-> Satış Danışmanı) — /api/messages/*
 * Hem SQLite hem PostgreSQL (Supabase) ile %100 uyumlu saf Prisma ORM sorguları.
 */
const router = Router();

let welcomeSeedChecked = false;

async function ensureWelcomeMessageIfEmpty(): Promise<void> {
  if (welcomeSeedChecked) return;
  try {
    const existingCount = await prisma.directMessage.count();
    if (existingCount === 0) {
      const [demoConsultant, demoCustomer] = await Promise.all([
        prisma.user.findFirst({ where: { role: 'CONSULTANT' }, orderBy: { created_at: 'asc' } }),
        prisma.user.findFirst({ where: { role: 'CUSTOMER' }, orderBy: { created_at: 'asc' } }),
      ]);
      if (demoConsultant && demoCustomer) {
        await prisma.directMessage.create({
          data: {
            id: crypto.randomUUID(),
            sender_id: demoConsultant.id,
            receiver_id: demoCustomer.id,
            vehicle_id: null,
            content:
              'Merhaba! Carvo satış danışmanınız olarak beğendiğiniz araçlar, ekspertiz detayları ve test sürüşü hakkında size yardımcı olmaya hazırım.',
            is_read: 0,
            created_at: new Date().toISOString(),
          },
        });
      }
    }
    welcomeSeedChecked = true;
  } catch (err) {
    console.warn('ensureWelcomeMessageIfEmpty warning:', err);
  }
}

router.use(authenticateToken);

// 1. GET /api/messages/threads
router.get('/threads', async (req: AuthenticatedRequest, res: Response) => {
  try {
    await ensureWelcomeMessageIfEmpty();
    const myId = req.user!.id;
    const myRole = req.user!.role;

    const rows = await prisma.directMessage.findMany({
      where: {
        OR: [{ sender_id: myId }, { receiver_id: myId }],
      },
      orderBy: { created_at: 'desc' },
    });

    const threadMap = new Map<
      string,
      {
        peer_id: string;
        last_message: string;
        last_message_at: string;
        unread_count: number;
        vehicle_id: string | null;
      }
    >();

    for (const r of rows) {
      const peerId = r.sender_id === myId ? r.receiver_id : r.sender_id;
      const existing = threadMap.get(peerId);
      const isUnreadIncoming = r.receiver_id === myId && Number(r.is_read) === 0;
      if (!existing) {
        threadMap.set(peerId, {
          peer_id: peerId,
          last_message: r.content,
          last_message_at: r.created_at,
          unread_count: isUnreadIncoming ? 1 : 0,
          vehicle_id: r.vehicle_id,
        });
      } else if (isUnreadIncoming) {
        existing.unread_count += 1;
      }
    }

    const peerIds = Array.from(threadMap.keys());
    const peers =
      peerIds.length > 0
        ? await prisma.user.findMany({
            where: { id: { in: peerIds } },
            select: { id: true, full_name: true, role: true, phone: true, branch_id: true },
          })
        : [];
    const peerById = new Map(peers.map((p) => [p.id, p]));

    const hidePeerPhone = myRole === 'CUSTOMER';

    const threads = Array.from(threadMap.values()).map((t) => {
      const p = peerById.get(t.peer_id);
      return {
        peer_id: t.peer_id,
        peer_name: p?.full_name || 'Carvo Kullanıcısı',
        peer_role: p?.role || 'CONSULTANT',
        peer_phone: hidePeerPhone ? null : p?.phone || null,
        peer_branch: p?.branch_id || null,
        last_message: t.last_message,
        last_message_at: t.last_message_at,
        unread_count: t.unread_count,
        vehicle_id: t.vehicle_id,
      };
    });

    const targetRoles = myRole === 'CUSTOMER' ? ['CONSULTANT'] : ['CUSTOMER', 'CONSULTANT'];
    const contacts = await prisma.user.findMany({
      where: {
        id: { not: myId },
        role: { in: targetRoles },
        is_active: true,
      },
      orderBy: { full_name: 'asc' },
      select: { id: true, full_name: true, role: true, phone: true, branch_id: true },
      take: 30,
    });

    const totalUnread = threads.reduce((sum, t) => sum + t.unread_count, 0);

    return sendSuccess(
      res,
      {
        total_unread: totalUnread,
        threads,
        available_contacts: contacts.map((c) => ({
          id: c.id,
          full_name: c.full_name,
          role: c.role,
          phone: hidePeerPhone ? null : c.phone,
          branch_id: c.branch_id,
        })),
      },
      `${threads.length} sohbet listelendi`
    );
  } catch (error: any) {
    console.error('Messages threads error:', error);
    return sendError(res, 'Mesajlar getirilemedi: ' + error.message, 500);
  }
});

// 2. GET /api/messages/thread/:peerId
router.get('/thread/:peerId', async (req: AuthenticatedRequest, res: Response) => {
  try {
    await ensureWelcomeMessageIfEmpty();
    const myId = req.user!.id;
    const { peerId } = req.params;

    const peer = await prisma.user.findUnique({
      where: { id: peerId },
      select: { id: true, full_name: true, role: true, phone: true, branch_id: true },
    });
    if (!peer) {
      return sendError(res, 'Mesajlaşma kişisi bulunamadı.', 404);
    }

    await prisma.directMessage.updateMany({
      where: {
        sender_id: peerId,
        receiver_id: myId,
        is_read: 0,
      },
      data: { is_read: 1 },
    });

    const rows = await prisma.directMessage.findMany({
      where: {
        OR: [
          { sender_id: myId, receiver_id: peerId },
          { sender_id: peerId, receiver_id: myId },
        ],
      },
      orderBy: { created_at: 'asc' },
    });

    const messages = rows.map((r) => ({
      id: r.id,
      sender_id: r.sender_id,
      receiver_id: r.receiver_id,
      vehicle_id: r.vehicle_id,
      content: r.content,
      is_read: Number(r.is_read) === 1,
      is_mine: r.sender_id === myId,
      created_at: r.created_at,
    }));

    const safePeer = req.user?.role === 'CUSTOMER' ? { ...peer, phone: null } : peer;

    return sendSuccess(res, { peer: safePeer, messages }, `${messages.length} mesaj getirildi`);
  } catch (error: any) {
    console.error('Messages thread error:', error);
    return sendError(res, 'Sohbet geçmişi alınamadı: ' + error.message, 500);
  }
});

// 3. POST /api/messages/send
router.post('/send', async (req: AuthenticatedRequest, res: Response) => {
  try {
    await ensureWelcomeMessageIfEmpty();
    const myId = req.user!.id;
    const receiverId = req.body?.receiver_id ? String(req.body.receiver_id).trim() : '';
    const content = req.body?.content ? String(req.body.content).trim() : '';
    const vehicleId = req.body?.vehicle_id ? String(req.body.vehicle_id).trim() : null;

    if (!receiverId || !content) {
      return sendError(res, 'Alıcı ve mesaj içeriği zorunludur.', 400);
    }

    const receiver = await prisma.user.findUnique({
      where: { id: receiverId },
      select: { id: true, full_name: true, role: true },
    });
    if (!receiver) {
      return sendError(res, 'Alıcı kullanıcı bulunamadı.', 404);
    }

    const id = crypto.randomUUID();
    const createdAt = new Date().toISOString();

    await prisma.directMessage.create({
      data: {
        id,
        sender_id: myId,
        receiver_id: receiverId,
        vehicle_id: vehicleId,
        content,
        is_read: 0,
        created_at: createdAt,
      },
    });

    const senderName = req.user?.full_name || 'Carvo Kullanıcısı';
    await prisma.notification.create({
      data: {
        user_id: receiverId,
        target_role: receiver.role,
        title: `Yeni Mesaj: ${senderName}`,
        message: content.length > 90 ? `${content.slice(0, 87)}...` : content,
        category: 'INFO',
        target_route: 'messages',
        related_id: myId,
      },
    });

    return sendSuccess(
      res,
      {
        id,
        sender_id: myId,
        receiver_id: receiverId,
        vehicle_id: vehicleId,
        content,
        is_read: false,
        is_mine: true,
        created_at: createdAt,
      },
      'Mesaj gönderildi',
      201
    );
  } catch (error: any) {
    console.error('Send message error:', error);
    return sendError(res, 'Mesaj gönderilemedi: ' + error.message, 500);
  }
});

// 4. GET /api/messages/unread-count
router.get('/unread-count', async (req: AuthenticatedRequest, res: Response) => {
  try {
    await ensureWelcomeMessageIfEmpty();
    const myId = req.user!.id;
    const count = await prisma.directMessage.count({
      where: {
        receiver_id: myId,
        is_read: 0,
      },
    });
    return sendSuccess(res, { unread_count: count }, 'Okunmamış mesaj sayısı');
  } catch (error: any) {
    return sendError(res, 'Okunmamış sayısı alınamadı: ' + error.message, 500);
  }
});

export default router;
