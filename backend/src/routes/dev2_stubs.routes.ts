import { Router, Request, Response } from 'express';
import { sendSuccess } from '../utils/response';

// 1. Valuations Router (/api/valuations)
export const valuationsRouter = Router();

valuationsRouter.post('/calculate', (req: Request, res: Response) => {
  const { brand, series_model, year, km, damage_status } = req.body;
  const basePrice = 1200000;
  const yearBonus = ((year || 2020) - 2015) * 50000;
  const kmDeduction = ((km || 50000) / 10000) * 15000;
  const estimatedAvg = Math.max(300000, basePrice + yearBonus - kmDeduction);
  const estimatedMin = Math.round(estimatedAvg * 0.93);
  const estimatedMax = Math.round(estimatedAvg * 1.07);

  return sendSuccess(res, {
    brand: brand || 'Volkswagen',
    series_model: series_model || 'Tiguan 1.5 TSI',
    year: year || 2020,
    km: km || 48000,
    damage_status: damage_status || 'Hatasız / Boyasız',
    estimated_min: estimatedMin,
    estimated_avg: Math.round(estimatedAvg),
    estimated_max: estimatedMax,
    demand_index: 8.7, // 10 üzerinden talep endeksi
    market_liquidity_days: 14, // Ortalama satış süresi
    ai_summary_note: 'Araç piyasada yüksek likiditeye sahip. Talep endeksi güçlü.',
  }, 'Yapay Zeka destekli araç piyasa değerleme hesaplandı');
});

// 2. Loans Router (/api/loans)
export const loansRouter = Router();

loansRouter.post('/simulate', (req: Request, res: Response) => {
  const { vehicle_price, down_payment, term_months, interest_rate } = req.body;
  const price = parseFloat(vehicle_price || 1000000);
  const down = parseFloat(down_payment || 300000);
  const loanAmount = Math.max(0, price - down);
  const months = parseInt(term_months || 36, 10);
  const monthlyRate = parseFloat(interest_rate || 3.49) / 100;

  // Standart Kredi Taksit Formülü
  const factor = Math.pow(1 + monthlyRate, months);
  const monthlyInstallment = Math.round((loanAmount * monthlyRate * factor) / (factor - 1));
  const totalPayment = monthlyInstallment * months;
  const totalInterest = totalPayment - loanAmount;

  return sendSuccess(res, {
    vehicle_price: price,
    down_payment: down,
    loan_amount: loanAmount,
    term_months: months,
    interest_rate: parseFloat((monthlyRate * 100).toFixed(2)),
    monthly_installment: monthlyInstallment,
    total_payment: totalPayment,
    total_interest: totalInterest,
    annual_cost_rate: 48.5,
  }, 'Taşıt kredisi ödeme planı simüle edildi');
});

// 3. AI Advisor Router (/api/ai)
export const aiAdvisorRouter = Router();

aiAdvisorRouter.post('/advisor-chat', (req: Request, res: Response) => {
  const { message, context_vehicle_id } = req.body;
  const userMsg = (message || '').toLowerCase();

  let replyText = 'Merhaba! Carvo Otomotiv e-Danışman Yapay Zeka asistanıyım. Size portföyümüzdeki araçlar, güncel piyasa trendleri ve en uygun finansman seçenekleri hakkında yardımcı olabilirim.';

  if (userMsg.includes('fiyat') || userMsg.includes('bütçe') || userMsg.includes('değer')) {
    replyText = 'Portföyümüzdeki araçlar güncel piyasa endekslerine göre fiyatlandırılmıştır. Dilediğiniz araç için anında değerleme ve takas desteği sunabiliriz.';
  } else if (userMsg.includes('kredi') || userMsg.includes('faiz') || userMsg.includes('taksit')) {
    replyText = 'Anlaşmalı bankalarımızla 36 aya varan vadelerle uygun taşıt kredisi imkanları sunuyoruz. Taşıt Kredisi Hesaplama modülümüzden taksitlerinizi inceleyebilirsiniz.';
  } else if (userMsg.includes('randevu') || userMsg.includes('test')) {
    replyText = 'Showroomumuzda ilgilendiğiniz araç için hemen bir test sürüşü veya ekspertiz randevusu oluşturabilirsiniz. Randevu Oluştur menüsünü kullanabilirsiniz.';
  }

  return sendSuccess(res, {
    reply: replyText,
    recommended_vehicles: [
      {
        id: 'v1',
        brand: 'Volkswagen',
        series_model: 'Tiguan 1.5 TSI',
        price: 1780000,
        plate: '34 ABC 123',
      },
    ],
  }, 'e-Danışman yanıtı üretildi');
});

// 4. Analytics Router (/api/analytics)
export const analyticsRouter = Router();

analyticsRouter.get('/sales', (req: Request, res: Response) => {
  return sendSuccess(res, {
    monthly_sales_count: 18,
    monthly_turnover: 28450000,
    top_selling_brands: [
      { brand: 'Volkswagen', count: 7, share_percent: 38 },
      { brand: 'Peugeot', count: 5, share_percent: 27 },
      { brand: 'Renault', count: 4, share_percent: 22 },
      { brand: 'Audi', count: 2, share_percent: 13 },
    ],
    average_days_to_sell: 16.4,
    profit_margin_average: 7.8,
  }, 'Satış analizi verileri getirildi');
});

analyticsRouter.get('/market', (req: Request, res: Response) => {
  return sendSuccess(res, {
    market_trend: 'STABLE_UP',
    index_change_monthly: '+2.4%',
    most_searched_models: ['Volkswagen Tiguan', 'Peugeot 3008', 'Fiat Egea', 'Renault Megane'],
    fuel_preference_ratio: {
      benzin: 46,
      dizel: 31,
      hibrit: 18,
      elektrik: 5,
    },
  }, 'Piyasa analizi trend verileri getirildi');
});

// 5. Archive Router (/api/archive)
export const archiveRouter = Router();

archiveRouter.get('/', (req: Request, res: Response) => {
  return sendSuccess(res, {
    archived_vehicles_count: 12,
    archived_contracts_count: 34,
    items: [],
  }, 'Arşiv kayıtları listelendi');
});
