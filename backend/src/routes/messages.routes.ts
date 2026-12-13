import { Router, Response } from 'express';
import crypto from 'crypto';
import prisma from '../prisma';
import { authenticateToken, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';

/**
 * Uygulama İçi Mesajlaşma Rotaları (Müşteri <-> Satış Danışmanı) — /api/messages/*
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 *
 * schema.prisma ile çakışma olmaması için direct_messages tablosu otomatik oluşturulur.
 */
const router = Router();

interface DirectMessageRow {
  id: string;
  sender_id: string;
  receiver_id: string;
  vehicle_id: string | null;
  content: string;
  is_read: number;
  created_at: string;
}

let tableReady = false;

async function ensureMessagesTable(): Promise<void> {
  if (tableReady) return;
  await prisma.$executeRawUnsafe(`
    CREATE TABLE IF NOT EXISTS direct_messages (
      id TEXT PRIMARY KEY,
      sender_id TEXT NOT NULL,
      receiver_id TEXT NOT NULL,
      vehicle_id TEXT,
      content TEXT NOT NULL,
      is_read INTEGER NOT NULL DEFAULT 0,
      created_at TEXT NOT NULL
    )
  `);
  await prisma.$executeRawUnsafe(`
    CREATE INDEX IF NOT EXISTS idx_dm_sender_receiver
    ON direct_messages (sender_id, receiver_id, created_at)
  `);

  // Tablo boşsa müşteri & satış danışmanı arasında 1 başlangıç karşılama mesajı oluştur
  const countRows = await prisma.$queryRawUnsafe<Array<{ cnt: number }>>(
    `SELECT COUNT(*) as cnt FROM direct_messages`
  );
  const existingCount = Number(countRows?.[0]?.cnt || 0);
  if (existingCount === 0) {
    const [demoConsultant, demoCustomer] = await Promise.all([
      prisma.user.findFirst({ where: { role: 'CONSULTANT' }, orderBy: { created_at: 'asc' } }),
      prisma.user.findFirst({ where: { role: 'CUSTOMER' }, orderBy: { created_at: 'asc' } }),
    ]);
    if (demoConsultant && demoCustomer) {
      const nowIso = new Date().toISOString();
      await prisma.$executeRawUnsafe(
        `INSERT INTO direct_messages (id, sender_id, receiver_id, vehicle_id, content, is_read, created_at)
         VALUES (?, ?, ?, NULL, ?, 0, ?)`,
        crypto.randomUUID(),
        demoConsultant.id,
        demoCustomer.id,
        'Merhaba! Carvo satış danışmanınız olarak beğendiğiniz araçlar, ekspertiz detayları ve test sürüşü hakkında size yardımcı olmaya hazırım.',
        nowIso
      );
    }
  }

  tableReady = true;
}

router.use(authenticateToken);

// 1. GET /api/messages/threads
// Kullanıcının mevcut sohbet listesi + yeni sohbet başlatabileceği karşı taraf kişileri
router.get('/threads', async (req: AuthenticatedRequest, res: Response) => {
  try {
    await ensureMessagesTable();
    const myId = req.user!.id;
    const myRole = req.user!.role;

    const rows = await prisma.$queryRawUnsafe<DirectMessageRow[]>(
      `SELECT id, sender_id, receiver_id, vehicle_id, content, is_read, created_at
       FROM direct_messages
       WHERE sender_id = ? OR receiver_id = ?
       ORDER BY created_at DESC`,
      myId,
      myId
    );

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

    // Yeni sohbet başlatılabilecek kişiler: Müşteri ise Satış Danışmanları, Danışman/Admin ise Müşteriler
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
// Seçilen kişi ile tüm mesaj geçmişini kronolojik döner ve gelenleri okundu işaretler
router.get('/thread/:peerId', async (req: AuthenticatedRequest, res: Response) => {
  try {
    await ensureMessagesTable();
    const myId = req.user!.id;
    const { peerId } = req.params;

    const peer = await prisma.user.findUnique({
      where: { id: peerId },
      select: { id: true, full_name: true, role: true, phone: true, branch_id: true },
    });
    if (!peer) {
      return sendError(res, 'Mesajlaşma kişisi bulunamadı.', 404);
    }

    await prisma.$executeRawUnsafe(
      `UPDATE direct_messages SET is_read = 1
       WHERE sender_id = ? AND receiver_id = ? AND is_read = 0`,
      peerId,
      myId
    );

    const rows = await prisma.$queryRawUnsafe<DirectMessageRow[]>(
      `SELECT id, sender_id, receiver_id, vehicle_id, content, is_read, created_at
       FROM direct_messages
       WHERE (sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)
       ORDER BY created_at ASC`,
      myId,
      peerId,
      peerId,
      myId
    );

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

    const safePeer =
      req.user?.role === 'CUSTOMER' ? { ...peer, phone: null } : peer;

    return sendSuccess(res, { peer: safePeer, messages }, `${messages.length} mesaj getirildi`);
  } catch (error: any) {
    console.error('Messages thread error:', error);
    return sendError(res, 'Sohbet geçmişi alınamadı: ' + error.message, 500);
  }
});

// 3. POST /api/messages/send
// Yeni mesaj gönderir ve alıcıya bildirim oluşturur
router.post('/send', async (req: AuthenticatedRequest, res: Response) => {
  try {
    await ensureMessagesTable();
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

    await prisma.$executeRawUnsafe(
      `INSERT INTO direct_messages (id, sender_id, receiver_id, vehicle_id, content, is_read, created_at)
       VALUES (?, ?, ?, ?, ?, 0, ?)`,
      id,
      myId,
      receiverId,
      vehicleId,
      content,
      createdAt
    );

    // Alıcıya uygulama içi bildirim bırak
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
    await ensureMessagesTable();
    const myId = req.user!.id;
    const rows = await prisma.$queryRawUnsafe<Array<{ cnt: number }>>(
      `SELECT COUNT(*) as cnt FROM direct_messages WHERE receiver_id = ? AND is_read = 0`,
      myId
    );
    return sendSuccess(res, { unread_count: Number(rows?.[0]?.cnt || 0) }, 'Okunmamış mesaj sayısı');
  } catch (error: any) {
    return sendError(res, 'Okunmamış sayısı alınamadı: ' + error.message, 500);
  }
});

export default router;
