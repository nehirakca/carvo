import { Router, Response } from 'express';
import fs from 'fs';
import path from 'path';
import crypto from 'crypto';
import prisma from '../prisma';
import { authenticateToken, AuthenticatedRequest } from '../middleware/auth';
import { sendSuccess, sendError } from '../utils/response';

/**
 * Dijital Evrak Merkezi & Evrak Yükleme Rotaları — /api/documents/*
 * Desteklenen türler: RUHSAT, EKSPERTIZ, VEKALETNAME, NOTER_DEVIR, SIGORTA, KASKO, SOZLESME, DIGER
 * Dosya yükleme: Base64 JSON (PDF / JPG / PNG / WEBP — 18 MB'a kadar) -> /uploads/documents/
 */
const router = Router();
router.use(authenticateToken);

interface VehicleDocumentRow {
  id: string;
  title: string;
  doc_type: string;
  file_url: string;
  file_name: string;
  mime_type: string;
  file_size_bytes: number | null;
  expiry_date: string | null;
  notes: string | null;
  vehicle_id: string | null;
  contract_id: string | null;
  uploaded_by_id: string | null;
  is_customer_visible: number | boolean;
  created_at: string;
}

const ALLOWED_DOC_TYPES = [
  'RUHSAT',
  'EKSPERTIZ',
  'VEKALETNAME',
  'NOTER_DEVIR',
  'SIGORTA',
  'KASKO',
  'SOZLESME',
  'DIGER',
];

async function ensureDocumentsTable(): Promise<void> {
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

function extFromMimeOrName(mimeType?: string, fileName?: string): string {
  const mime = (mimeType || '').toLowerCase();
  if (mime.includes('pdf')) return '.pdf';
  if (mime.includes('png')) return '.png';
  if (mime.includes('webp')) return '.webp';
  if (mime.includes('jpeg') || mime.includes('jpg')) return '.jpg';

  const ext = path.extname(fileName || '').toLowerCase();
  if (['.pdf', '.jpg', '.jpeg', '.png', '.webp'].includes(ext)) return ext;
  return '.pdf';
}

function daysUntilIso(isoDate?: string | null): number | null {
  if (!isoDate || !/^\d{4}-\d{2}-\d{2}/.test(isoDate)) return null;
  const target = new Date(`${isoDate.slice(0, 10)}T00:00:00`);
  if (Number.isNaN(target.getTime())) return null;
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.round((target.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
}

// GET /api/documents
router.get('/', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = (req.user?.role || '').toUpperCase();
    const vehicleId = typeof req.query.vehicle_id === 'string' ? req.query.vehicle_id.trim() : '';
    const docType = typeof req.query.doc_type === 'string' ? req.query.doc_type.trim().toUpperCase() : 'ALL';
    const q = typeof req.query.q === 'string' ? req.query.q.trim().toLocaleLowerCase('tr-TR') : '';

    await ensureDocumentsTable();

    const conditions: string[] = [];
    const params: any[] = [];
    if (vehicleId) {
      conditions.push('vehicle_id = ?');
      params.push(vehicleId);
    }
    if (docType && docType !== 'ALL') {
      conditions.push('doc_type = ?');
      params.push(docType);
    }
    if (role === 'CUSTOMER') {
      conditions.push('is_customer_visible = 1');
    }

    const whereSql = conditions.length > 0 ? `WHERE ${conditions.join(' AND ')}` : '';
    const [docsRaw, vehicles, users] = await Promise.all([
      prisma.$queryRawUnsafe<VehicleDocumentRow[]>(
        `SELECT * FROM vehicle_documents ${whereSql} ORDER BY created_at DESC`,
        ...params
      ),
      prisma.vehicle.findMany({
        where: role === 'CONSULTANT' ? { consultant_id: userId } : {},
        select: { id: true, plate: true, brand: true, series_model: true, consultant_id: true },
      }),
      prisma.user.findMany({
        select: { id: true, full_name: true },
      }),
    ]);

    const vehicleMap = new Map(vehicles.map((v) => [v.id, v]));
    const userMap = new Map(users.map((u) => [u.id, u.full_name]));

    let visibleDocs = docsRaw || [];
    if (role === 'CONSULTANT') {
      const myVehicleIds = new Set(vehicles.map((v) => v.id));
      visibleDocs = visibleDocs.filter(
        (d) => d.uploaded_by_id === userId || (d.vehicle_id != null && myVehicleIds.has(d.vehicle_id))
      );
    }

    const enriched = visibleDocs
      .map((d) => {
        const v = d.vehicle_id ? vehicleMap.get(d.vehicle_id) : null;
        const expiryDays = daysUntilIso(d.expiry_date);
        return {
          id: d.id,
          title: d.title,
          doc_type: d.doc_type,
          file_url: d.file_url,
          file_name: d.file_name,
          mime_type: d.mime_type,
          file_size_bytes: d.file_size_bytes != null ? Number(d.file_size_bytes) : null,
          expiry_date: d.expiry_date,
          expiry_days_remaining: expiryDays,
          is_expired: expiryDays !== null && expiryDays < 0,
          is_expiring_soon: expiryDays !== null && expiryDays >= 0 && expiryDays <= 30,
          notes: d.notes,
          vehicle_id: d.vehicle_id,
          vehicle_label: v ? `${v.brand} ${v.series_model} (${v.plate})` : null,
          vehicle_plate: v?.plate || null,
          contract_id: d.contract_id,
          uploaded_by_id: d.uploaded_by_id,
          uploaded_by_name: d.uploaded_by_id ? userMap.get(d.uploaded_by_id) || 'Carvo Personeli' : 'Carvo',
          is_customer_visible: Boolean(d.is_customer_visible),
          created_at: d.created_at,
        };
      })
      .filter((d) => {
        if (!q) return true;
        return (
          d.title.toLocaleLowerCase('tr-TR').includes(q) ||
          d.file_name.toLocaleLowerCase('tr-TR').includes(q) ||
          (d.vehicle_label || '').toLocaleLowerCase('tr-TR').includes(q) ||
          (d.notes || '').toLocaleLowerCase('tr-TR').includes(q)
        );
      });

    return sendSuccess(
      res,
      {
        total_count: enriched.length,
        expiring_count: enriched.filter((d) => d.is_expired || d.is_expiring_soon).length,
        documents: enriched,
        vehicles: vehicles.map((v) => ({
          id: v.id,
          label: `${v.brand} ${v.series_model} (${v.plate})`,
        })),
      },
      `${enriched.length} evrak listelendi`
    );
  } catch (error: any) {
    console.error('List documents error:', error);
    return sendError(res, 'Evraklar getirilemedi: ' + error.message, 500);
  }
});

// POST /api/documents/upload
router.post('/upload', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = (req.user?.role || '').toUpperCase();
    if (!['ADMIN', 'CONSULTANT'].includes(role)) {
      return sendError(res, 'Evrak yükleme yetkiniz yok.', 403);
    }

    await ensureDocumentsTable();

    const {
      title,
      doc_type,
      file_base64,
      file_name,
      mime_type,
      vehicle_id,
      contract_id,
      expiry_date,
      notes,
      is_customer_visible,
    } = req.body || {};

    if (!title || !String(title).trim()) {
      return sendError(res, 'Evrak başlığı zorunludur.', 400);
    }
    if (!file_base64 || typeof file_base64 !== 'string') {
      return sendError(res, 'Lütfen yüklenecek PDF veya görsel dosyasını seçin.', 400);
    }

    const normalizedType = ALLOWED_DOC_TYPES.includes(String(doc_type || '').toUpperCase())
      ? String(doc_type).toUpperCase()
      : 'DIGER';

    const cleanB64 = file_base64.replace(/^data:[^;]+;base64,/, '').trim();
    const buffer = Buffer.from(cleanB64, 'base64');

    if (buffer.length === 0) {
      return sendError(res, 'Dosya içeriği boş veya geçersiz.', 400);
    }
    if (buffer.length > 18 * 1024 * 1024) {
      return sendError(res, 'Dosya boyutu en fazla 18 MB olabilir.', 413);
    }

    const ext = extFromMimeOrName(mime_type, file_name);
    const docsDir = path.join(process.cwd(), 'uploads', 'documents');
    if (!fs.existsSync(docsDir)) {
      fs.mkdirSync(docsDir, { recursive: true });
    }

    const uniqueName = `doc_${normalizedType.toLowerCase()}_${Date.now()}_${crypto.randomBytes(4).toString('hex')}${ext}`;
    fs.writeFileSync(path.join(docsDir, uniqueName), buffer);

    const safeMime =
      mime_type ||
      (ext === '.pdf'
        ? 'application/pdf'
        : ext === '.png'
        ? 'image/png'
        : ext === '.webp'
        ? 'image/webp'
        : 'image/jpeg');

    const visibleToCustomer =
      typeof is_customer_visible === 'boolean' ? is_customer_visible : normalizedType === 'EKSPERTIZ';

    const id = crypto.randomUUID();
    const createdAt = new Date().toISOString();
    const safeExpiry =
      typeof expiry_date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(expiry_date.trim())
        ? expiry_date.trim()
        : null;

    await prisma.$executeRawUnsafe(
      `INSERT INTO vehicle_documents (
        id, title, doc_type, file_url, file_name, mime_type, file_size_bytes,
        expiry_date, notes, vehicle_id, contract_id, uploaded_by_id, is_customer_visible, created_at
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      id,
      String(title).trim(),
      normalizedType,
      `/uploads/documents/${uniqueName}`,
      file_name ? String(file_name).trim() : uniqueName,
      safeMime,
      buffer.length,
      safeExpiry,
      notes ? String(notes).trim() : null,
      vehicle_id ? String(vehicle_id) : null,
      contract_id ? String(contract_id) : null,
      userId,
      visibleToCustomer ? 1 : 0,
      createdAt
    );

    const rows = await prisma.$queryRawUnsafe<VehicleDocumentRow[]>(
      `SELECT * FROM vehicle_documents WHERE id = ? LIMIT 1`,
      id
    );
    const created = rows[0];
    return sendSuccess(
      res,
      { ...created, is_customer_visible: Boolean(created.is_customer_visible) },
      'Evrak başarıyla yüklendi',
      201
    );
  } catch (error: any) {
    console.error('Upload document error:', error);
    return sendError(res, 'Evrak yüklenemedi: ' + error.message, 500);
  }
});

// DELETE /api/documents/:id
router.delete('/:id', async (req: AuthenticatedRequest, res: Response) => {
  try {
    const userId = req.user!.id;
    const role = (req.user?.role || '').toUpperCase();
    const { id } = req.params;

    await ensureDocumentsTable();
    const rows = await prisma.$queryRawUnsafe<VehicleDocumentRow[]>(
      `SELECT * FROM vehicle_documents WHERE id = ? LIMIT 1`,
      id
    );
    if (!rows || rows.length === 0) {
      return sendError(res, 'Evrak bulunamadı.', 404);
    }
    const existing = rows[0];

    if (role !== 'ADMIN' && existing.uploaded_by_id !== userId) {
      return sendError(res, 'Bu evrağı silme yetkiniz yok.', 403);
    }

    await prisma.$executeRawUnsafe(`DELETE FROM vehicle_documents WHERE id = ?`, id);

    try {
      if (existing.file_url.startsWith('/uploads/documents/')) {
        const diskPath = path.join(process.cwd(), existing.file_url.replace(/^\//, ''));
        if (fs.existsSync(diskPath)) {
          fs.unlinkSync(diskPath);
        }
      }
    } catch (_) {}

    return sendSuccess(res, { id }, 'Evrak silindi');
  } catch (error: any) {
    console.error('Delete document error:', error);
    return sendError(res, 'Evrak silinemedi: ' + error.message, 500);
  }
});

export default router;
