import express from 'express';
import cors from 'cors';
import dotenv from 'dotenv';
import path from 'path';
import fs from 'fs';
import authRoutes from './routes/auth.routes';
import vehiclesRoutes from './routes/vehicles.routes';
import portfolioRoutes from './routes/portfolio.routes';
import customersRoutes from './routes/customers.routes';
import appointmentsRoutes from './routes/appointments.routes';
import contractsRoutes from './routes/contracts.routes';
import extrasRoutes from './routes/extras.routes';
import adminRoutes from './routes/admin.routes';
import consultantRoutes from './routes/consultant.routes';
import customerRoutes from './routes/customer.routes';
import messagesRoutes from './routes/messages.routes';
import tasksRoutes from './routes/tasks.routes';
import documentsRoutes from './routes/documents.routes';
import tradeInRoutes from './routes/tradeIn.routes';
import {
  valuationsRouter,
  loansRouter,
  aiAdvisorRouter,
  analyticsRouter,
  archiveRouter,
} from './routes/dev2_stubs.routes';
import prisma from './prisma';
import { bootstrapCloudDatabaseIfEmpty } from './utils/cloudBootstrap';
import { isSupabaseStorageEnabled } from './utils/supabaseStorage';

dotenv.config();

const app = express();
const PORT = process.env.PORT || 3000;

// Uploads klasörü
const uploadsDir = path.join(process.cwd(), 'uploads');
if (!fs.existsSync(uploadsDir)) {
  fs.mkdirSync(uploadsDir, { recursive: true });
}

// Middleware
app.use(cors({ origin: '*' }));
app.use(express.json({ limit: '25mb' }));
app.use(express.urlencoded({ extended: true, limit: '25mb' }));
app.use('/api', (_req, res, next) => {
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  next();
});
app.use(
  '/uploads',
  express.static(uploadsDir, {
    acceptRanges: true,
    setHeaders: (res, filePath) => {
      res.setHeader('Cross-Origin-Resource-Policy', 'cross-origin');
      res.setHeader('Accept-Ranges', 'bytes');
      const lower = filePath.toLowerCase();
      if (lower.endsWith('.mp4')) {
        res.setHeader('Content-Type', 'video/mp4');
      } else if (lower.endsWith('.mov')) {
        res.setHeader('Content-Type', 'video/quicktime');
      } else if (lower.endsWith('.webm')) {
        res.setHeader('Content-Type', 'video/webm');
      } else if (lower.endsWith('.pdf')) {
        res.setHeader('Content-Type', 'application/pdf');
      }
    },
  })
);

// Health Check
app.get('/', (req, res) => {
  res.json({
    name: 'Carvo REST API',
    status: 'ONLINE',
    version: '2.0.0',
    timestamp: new Date().toISOString(),
  });
});

app.get('/api/health', async (req, res) => {
  const dbUrl = (process.env.DATABASE_URL || '').trim();
  const dbProvider = dbUrl.startsWith('postgres') ? 'postgresql' : 'sqlite';
  try {
    const [users, vehicles] = await Promise.all([prisma.user.count(), prisma.vehicle.count()]);
    res.json({
      status: 'UP',
      database: 'CONNECTED',
      database_provider: dbProvider,
      storage: isSupabaseStorageEnabled() ? 'SUPABASE_STORAGE' : 'LOCAL_UPLOADS',
      counts: { users, vehicles },
      version: '2.0.0',
      uptime: process.uptime(),
    });
  } catch (err: any) {
    res.status(500).json({
      status: 'DEGRADED',
      database: 'ERROR',
      database_provider: dbProvider,
      error: err?.message || 'DB error',
    });
  }
});

// Geliştirici 1 (Paket A) Rotaları
app.use('/api/auth', authRoutes);
app.use('/api/vehicles', vehiclesRoutes);
app.use('/api/portfolio', portfolioRoutes);
app.use('/api/customers', customersRoutes);
app.use('/api/appointments', appointmentsRoutes);
app.use('/api/contracts', contractsRoutes);
app.use('/api/admin', adminRoutes);
app.use('/api/consultant', consultantRoutes);
app.use('/api/customer', customerRoutes);
app.use('/api/messages', messagesRoutes);
app.use('/api/tasks', tasksRoutes);
app.use('/api/documents', documentsRoutes);
app.use('/api/trade-in-offers', tradeInRoutes);
app.use('/api', extrasRoutes);

// Geliştirici 2 (Paket B) Modüler Routerları
app.use('/api/valuations', valuationsRouter);
app.use('/api/loans', loansRouter);
app.use('/api/ai', aiAdvisorRouter);
app.use('/api/analytics', analyticsRouter);
app.use('/api/archive', archiveRouter);

// 404 Handler
app.use((req, res) => {
  res.status(404).json({
    success: false,
    message: `İstenen endpoint bulunamadı: ${req.method} ${req.originalUrl}`,
  });
});

// Error Handler
app.use((err: any, req: express.Request, res: express.Response, next: express.NextFunction) => {
  console.error('Unhandled server error:', err);
  res.status(500).json({
    success: false,
    message: 'Sunucu içi beklenmeyen bir hata oluştu: ' + (err.message || err),
  });
});

// Sunucuyu Başlat
const server = app.listen(PORT, () => {
  console.log(`=======================================================`);
  console.log(`🚗 Carvo v2.0 REST API Sunucusu Aktif!`);
  console.log(`📍 Port: http://localhost:${PORT}`);
  console.log(`📱 Android Emülatör: http://10.0.2.2:${PORT}`);
  console.log(`☁️  Depolama: ${isSupabaseStorageEnabled() ? 'Supabase Storage' : 'Yerel /uploads'}`);
  console.log(`=======================================================`);
  bootstrapCloudDatabaseIfEmpty().catch(() => {});
});

// Graceful Shutdown
process.on('SIGINT', async () => {
  console.log('\nSunucu kapatılıyor...');
  await prisma.$disconnect();
  server.close(() => {
    console.log('Sunucu sonlandırıldı.');
    process.exit(0);
  });
});

export default app;
