import { Router, Response } from 'express';
import bcrypt from 'bcryptjs';
import prisma from '../prisma';
import { sendSuccess, sendError } from '../utils/response';
import { authenticateToken, generateToken, AuthenticatedRequest } from '../middleware/auth';

const router = Router();

// POST /api/auth/login
router.post('/login', async (req, res: Response) => {
  try {
    const { email, password } = req.body;

    if (!email || !password) {
      return sendError(res, 'E-posta ve şifre zorunludur.', 400);
    }

    const user = await prisma.user.findUnique({
      where: { email: email.trim().toLowerCase() },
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

export default router;
