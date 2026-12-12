import { Router, Response } from 'express';
import bcrypt from 'bcryptjs';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { authenticateToken, generateToken, requireRoles, AuthenticatedRequest } from '../middleware/auth';

const router = Router();

// POST /api/auth/login (E-posta veya Telefon Numarası ile giriş)
router.post('/login', async (req, res: Response) => {
  try {
    const { email, identifier, password } = req.body;
    const rawLogin = String(identifier || email || '').trim();

    if (!rawLogin || !password) {
      return sendError(res, 'E-posta/telefon ve şifre zorunludur.', 400);
    }

    const cleanLower = rawLogin.toLowerCase();
    const normalizedPhone = rawLogin.replace(/\s+/g, '');

    const user = await prisma.user.findFirst({
      where: {
        OR: [
          { email: cleanLower },
          { phone: rawLogin },
          { phone: normalizedPhone },
        ],
      },
    });

    if (!user) {
      return sendError(res, 'Kullanıcı bulunamadı veya hatalı bilgiler.', 401);
    }

    const isMatch = await bcrypt.compare(password, user.password_hash);
    if (!isMatch) {
      return sendError(res, 'Hatalı şifre girdiniz.', 401);
    }

    const payload = {
      id: user.id,
      email: user.email,
      role: user.role,
      full_name: user.full_name,
    };

    const token = generateToken(payload);

    return sendSuccess(
      res,
      {
        token,
        user: {
          id: user.id,
          full_name: user.full_name,
          email: user.email,
          phone: user.phone,
          role: user.role,
          branch_id: user.branch_id,
          avatar_url: user.avatar_url,
          created_at: user.created_at,
        },
      },
      'Giriş başarılı'
    );
  } catch (error: any) {
    console.error('Login error:', error);
    return sendError(res, 'Giriş yapılırken sunucu hatası oluştu: ' + error.message, 500);
  }
});

// GET /api/auth/me
router.get('/me', authenticateToken, async (req: AuthenticatedRequest, res: Response) => {
  try {
    if (!req.user) {
      return sendError(res, 'Oturum bilgisi bulunamadı.', 401);
    }

    const user = await prisma.user.findUnique({
      where: { id: req.user.id },
      select: {
        id: true,
        full_name: true,
        email: true,
        phone: true,
        role: true,
        branch_id: true,
        avatar_url: true,
        created_at: true,
      },
    });

    if (!user) {
      return sendError(res, 'Kullanıcı bulunamadı.', 404);
    }

    return sendSuccess(res, user, 'Kullanıcı profili getirildi');
  } catch (error: any) {
    return sendError(res, 'Profil bilgisi alınamadı: ' + error.message, 500);
  }
});

// POST /api/auth/register (Hesap Ekle / Kayıt Ol)
router.post('/register', async (req, res: Response) => {
  try {
    const { full_name, email, password, phone, role, branch_id } = req.body;

    if (!full_name || !email || !password) {
      return sendError(res, 'Ad Soyad, E-posta ve şifre zorunludur.', 400);
    }

    const cleanEmail = email.trim().toLowerCase();
    const existing = await prisma.user.findUnique({
      where: { email: cleanEmail },
    });

    if (existing) {
      return sendError(res, 'Bu e-posta adresiyle kayıtlı bir hesap zaten mevcut.', 400);
    }

    const hashedPassword = await bcrypt.hash(password, 10);
    const validRole = role && ['ADMIN', 'CONSULTANT', 'CUSTOMER'].includes(role) ? role : 'CUSTOMER';

    const newUser = await prisma.user.create({
      data: {
        full_name: full_name.trim(),
        email: cleanEmail,
        password_hash: hashedPassword,
        phone: phone ? phone.trim() : null,
        role: validRole,
        branch_id: branch_id || 'CRV-MERKEZ-01',
        avatar_url: `https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80`,
      },
    });

    const payload = {
      id: newUser.id,
      email: newUser.email,
      role: newUser.role,
      full_name: newUser.full_name,
    };

    const token = generateToken(payload);

    return sendSuccess(
      res,
      {
        token,
        user: {
          id: newUser.id,
          full_name: newUser.full_name,
          email: newUser.email,
          phone: newUser.phone,
          role: newUser.role,
          branch_id: newUser.branch_id,
          avatar_url: newUser.avatar_url,
          created_at: newUser.created_at,
        },
      },
      'Hesap başarıyla oluşturuldu ve giriş yapıldı',
      201
    );
  } catch (error: any) {
    console.error('Register error:', error);
    return sendError(res, 'Hesap oluşturulamadı: ' + error.message, 500);
  }
});

// GET /api/auth/consultants (Danışmanları Listele)
router.get('/consultants', async (req, res: Response) => {
  try {
    const consultants = await prisma.user.findMany({
      where: { role: 'CONSULTANT' },
      select: {
        id: true,
        full_name: true,
        email: true,
        phone: true,
        role: true,
        branch_id: true,
        avatar_url: true,
      },
      orderBy: { full_name: 'asc' },
    });

    return sendSuccess(res, consultants, `${consultants.length} danışman listelendi`);
  } catch (error: any) {
    return sendError(res, 'Danışmanlar getirilemedi: ' + error.message, 500);
  }
});

// GET /api/auth/users (Personel & Kullanıcı Listesi - Sadece Patron / ADMIN)
router.get('/users', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const users = await prisma.user.findMany({
      select: {
        id: true,
        full_name: true,
        email: true,
        phone: true,
        role: true,
        branch_id: true,
        avatar_url: true,
        created_at: true,
      },
      orderBy: [{ role: 'asc' }, { full_name: 'asc' }],
    });

    return sendSuccess(res, users, `${users.length} kullanıcı listelendi`);
  } catch (error: any) {
    return sendError(res, 'Kullanıcı listesi alınamadı: ' + error.message, 500);
  }
});

// POST /api/auth/staff (Patron tarafından yeni personel ekleme - oturum değiştirmeden)
router.post('/staff', authenticateToken, requireRoles(['ADMIN']), async (req: AuthenticatedRequest, res: Response) => {
  try {
    const { full_name, email, password, phone, role, branch_id } = req.body;
    if (!full_name || !email || !password) {
      return sendError(res, 'Ad Soyad, E-posta ve şifre zorunludur.', 400);
    }

    const cleanEmail = email.trim().toLowerCase();
    const existing = await prisma.user.findUnique({ where: { email: cleanEmail } });
    if (existing) {
      return sendError(res, 'Bu e-posta adresiyle kayıtlı bir kullanıcı zaten mevcut.', 400);
    }

    const hashedPassword = await bcrypt.hash(password, 10);
    const validRole = role && ['ADMIN', 'CONSULTANT', 'CUSTOMER'].includes(role) ? role : 'CONSULTANT';

    const created = await prisma.user.create({
      data: {
        full_name: full_name.trim(),
        email: cleanEmail,
        password_hash: hashedPassword,
        phone: phone ? phone.trim() : null,
        role: validRole,
        branch_id: branch_id || 'CRV-MERKEZ-01',
        avatar_url: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80',
      },
      select: {
        id: true,
        full_name: true,
        email: true,
        phone: true,
        role: true,
        branch_id: true,
        avatar_url: true,
        created_at: true,
      },
    });

    return sendSuccess(res, created, `${created.full_name} başarıyla kadroya eklendi`, 201);
  } catch (error: any) {
    return sendError(res, 'Personel eklenemedi: ' + error.message, 500);
  }
});

export default router;
