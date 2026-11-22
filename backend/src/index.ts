import express from 'express';
import cors from 'cors';
import dotenv from 'dotenv';
import authRoutes from './routes/auth.routes';
import vehiclesRoutes from './routes/vehicles.routes';
import customersRoutes from './routes/customers.routes';
import appointmentsRoutes from './routes/appointments.routes';
import contractsRoutes from './routes/contracts.routes';
import {
  valuationsRouter,
  loansRouter,
  aiAdvisorRouter,
  analyticsRouter,
  archiveRouter,
} from './routes/dev2_stubs.routes';
import prisma from './prisma';

dotenv.config();

const app = express();
const PORT = process.env.PORT || 3000;

// Middleware
app.use(cors({ origin: '*' }));
app.use(express.json({ limit: '10mb' }));
app.use(express.urlencoded({ extended: true, limit: '10mb' }));

// Health Check
app.get('/', (req, res) => {
  res.json({
    name: 'Carvo (ZAYN Otomotiv) REST API',
    status: 'ONLINE',
    version: '1.0.0',
    timestamp: new Date().toISOString(),
  });
});

app.get('/api/health', (req, res) => {
  res.json({
    status: 'UP',
    database: 'CONNECTED',
    uptime: process.uptime(),
  });
});

// Geliştirici 1 (Paket A) Rotaları
app.use('/api/auth', authRoutes);
app.use('/api/vehicles', vehiclesRoutes);
app.use('/api/customers', customersRoutes);
app.use('/api/appointments', appointmentsRoutes);
app.use('/api/contracts', contractsRoutes);

// Geliştirici 2 (Paket B) Modüler Router Stubs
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
  console.log(`🚗 Carvo (ZAYN Otomotiv) REST API Sunucusu Aktif!`);
  console.log(`📍 Port: http://localhost:${PORT}`);
  console.log(`📱 Android Emülatör: http://10.0.2.2:${PORT}`);
  console.log(`=======================================================`);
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
