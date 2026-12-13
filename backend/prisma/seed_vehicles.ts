import { PrismaClient } from '@prisma/client';
import fs from 'fs';
import path from 'path';

const prisma = new PrismaClient();

interface CarvoJsonVehicle {
  marka: string;
  seri: string;
  model: string;
  baslik: string;
  yil: number;
  kilometre: number;
  vites_tipi: string;
  yakit_tipi: string;
  kasa_tipi: string;
  renk: string;
  fiyat: number;
  hasar_ozeti: string;
  tramer_tutar: number;
  cover_image_url: string;
  images_json: string;
  plaka: string;
  plaka_kaynagi: string;
  rapor_no: string;
  tramer_kayit_sayisi: number;
  degisen_parca: string;
  boyali_parca: string;
  muayene_gecerlilik: string;
  son_muayene_km: number;
  trafik_sigortasi: string;
  kasko_durumu: string;
  rehin_haciz: string;
}

const EXPERTISE_PARTS = [
  'Motor Kaputu',
  'Tavan',
  'Bagaj Kapağı',
  'Ön Tampon',
  'Arka Tampon',
  'Sol Ön Çamurluk',
  'Sol Ön Kapı',
  'Sol Arka Kapı',
  'Sol Arka Çamurluk',
  'Sağ Ön Çamurluk',
  'Sağ Ön Kapı',
  'Sağ Arka Kapı',
  'Sağ Arka Çamurluk',
];

function mapPartName(raw: string): string | null {
  const normalized = raw.trim().toLowerCase();
  if (!normalized || normalized.includes('yok') || normalized.includes('hatasız') || normalized.includes('boyasız')) {
    return null;
  }
  if (normalized.includes('bagaj')) return 'Bagaj Kapağı';
  if (normalized.includes('kaput')) return 'Motor Kaputu';
  if (normalized.includes('tavan')) return 'Tavan';
  if (normalized.includes('ön tampon')) return 'Ön Tampon';
  if (normalized.includes('arka tampon')) return 'Arka Tampon';
  if (normalized.includes('sol ön çamurluk')) return 'Sol Ön Çamurluk';
  if (normalized.includes('sol ön kapı')) return 'Sol Ön Kapı';
  if (normalized.includes('sol arka kapı')) return 'Sol Arka Kapı';
  if (normalized.includes('sol arka çamurluk')) return 'Sol Arka Çamurluk';
  if (normalized.includes('sağ ön çamurluk')) return 'Sağ Ön Çamurluk';
  if (normalized.includes('sağ ön kapı')) return 'Sağ Ön Kapı';
  if (normalized.includes('sağ arka kapı')) return 'Sağ Arka Kapı';
  if (normalized.includes('sağ arka çamurluk')) return 'Sağ Arka Çamurluk';
  return null;
}

function buildExpertiseJson(degisenParca: string, boyaliParca: string, hasarOzeti: string): string {
  const map: Record<string, string> = {};
  for (const part of EXPERTISE_PARTS) {
    map[part] = 'ORIJINAL';
  }

  const paintCode = hasarOzeti.toLowerCase().includes('lokal') ? 'LOKAL_BOYALI' : 'BOYALI';
  for (const token of (boyaliParca || '').split(',')) {
    const mapped = mapPartName(token);
    if (mapped) map[mapped] = paintCode;
  }
  for (const token of (degisenParca || '').split(',')) {
    const mapped = mapPartName(token);
    if (mapped) map[mapped] = 'DEGISEN';
  }

  return JSON.stringify(map);
}

function resolveLocationFromPlate(plaka: string): { city: string; district: string } {
  const code = (plaka || '').trim().split(/\s+/)[0];
  switch (code) {
    case '35':
      return { city: 'İzmir', district: 'Bornova' };
    case '34':
      return { city: 'İstanbul', district: 'Maslak' };
    case '06':
      return { city: 'Ankara', district: 'Çankaya' };
    case '41':
      return { city: 'Kocaeli', district: 'İzmit' };
    case '33':
      return { city: 'Mersin', district: 'Yenişehir' };
    case '52':
      return { city: 'Ordu', district: 'Altınordu' };
    case '57':
      return { city: 'Sinop', district: 'Merkez' };
    default:
      return { city: 'İstanbul', district: 'Maslak' };
  }
}

function buildSeriesModel(seri: string, model: string): string {
  const s = (seri || '').trim();
  const m = (model || '').trim();
  if (!s) return m || 'Standart';
  if (!m) return s;
  if (m.toLowerCase().startsWith(s.toLowerCase())) return m;
  return `${s} ${m}`;
}

async function main() {
  const jsonPath = path.join(__dirname, 'carvo.json');
  if (!fs.existsSync(jsonPath)) {
    throw new Error(`carvo.json bulunamadı: ${jsonPath}`);
  }

  const rawVehicles: CarvoJsonVehicle[] = JSON.parse(fs.readFileSync(jsonPath, 'utf8'));
  const uploadsRoot = path.join(process.cwd(), 'uploads');

  // 1. Mevcut kullanıcıları, müşterileri ve danışmanları oku (KESİNLİKLE SİLME)
  const consultants = await prisma.user.findMany({
    where: { role: 'CONSULTANT', is_active: true },
    orderBy: { created_at: 'asc' },
    select: { id: true, full_name: true },
  });
  const defaultAdmin = await prisma.user.findFirst({
    where: { role: 'ADMIN' },
    orderBy: { created_at: 'asc' },
    select: { id: true, full_name: true },
  });

  console.log(`Mevcut kullanıcılar korunuyor: ${consultants.length} aktif danışman, admin: ${defaultAdmin?.full_name ?? 'yok'}`);

  // 2. YALNIZCA araç kayıtları ve araçlara bağlı alt kayıtları temizle
  const unlinkedCustomers = await prisma.customer.updateMany({
    where: { interested_vehicle_id: { not: null } },
    data: { interested_vehicle_id: null },
  });
  const unlinkedAppointments = await prisma.appointment.updateMany({
    where: { vehicle_id: { not: null } },
    data: { vehicle_id: null },
  });
  const unlinkedValuations = await prisma.valuationAiLog.updateMany({
    where: { vehicle_id: { not: null } },
    data: { vehicle_id: null },
  });
  const unlinkedMessages = await prisma.directMessage.updateMany({
    where: { vehicle_id: { not: null } },
    data: { vehicle_id: null },
  });

  const deletedTours = await prisma.vehicleTour360.deleteMany();
  const deletedFavorites = await prisma.favorite.deleteMany();
  const deletedExpenses = await prisma.vehicleExpense.deleteMany();
  const deletedSales = await prisma.vehicleSale.deleteMany();
  const deletedContracts = await prisma.contract.deleteMany();
  const deletedVehicles = await prisma.vehicle.deleteMany();

  console.log('Temizlenen araç & bağlı alt kayıtlar:', {
    vehicles: deletedVehicles.count,
    vehicleExpenses: deletedExpenses.count,
    vehicleSales: deletedSales.count,
    favorites: deletedFavorites.count,
    contracts: deletedContracts.count,
    vehicleTours360: deletedTours.count,
    unlinkedCustomers: unlinkedCustomers.count,
    unlinkedAppointments: unlinkedAppointments.count,
    unlinkedValuations: unlinkedValuations.count,
    unlinkedMessages: unlinkedMessages.count,
  });

  // 3. carvo.json araçlarını temiz şekilde veritabanına yaz
  let insertedCount = 0;
  let missingImageCount = 0;

  for (let i = 0; i < rawVehicles.length; i++) {
    const car = rawVehicles[i];
    const plate = car.plaka.trim().toUpperCase();
    const vin = `CRV2026CARVO${String(i + 1).padStart(5, '0')}`;
    const seriesModel = buildSeriesModel(car.seri, car.model);
    const loc = resolveLocationFromPlate(plate);
    const consultant = consultants.length > 0 ? consultants[i % consultants.length] : null;

    // Görsel dosyasının diskte var olduğunu doğrula
    const relImg = (car.cover_image_url || '').replace(/^\/+/, '');
    const imgFullPath = path.join(process.cwd(), relImg);
    if (!fs.existsSync(imgFullPath)) {
      missingImageCount++;
      console.warn(`UYARI: Görsel diskte bulunamadı -> ${imgFullPath} (${plate})`);
    }

    const parsedImages = (() => {
      try {
        const arr = JSON.parse(car.images_json);
        if (Array.isArray(arr) && arr.length > 0) return JSON.stringify(arr);
      } catch {
        // fallback below
      }
      return JSON.stringify([car.cover_image_url]);
    })();

    await prisma.vehicle.create({
      data: {
        plate,
        vin,
        brand: car.marka.trim(),
        series_model: seriesModel,
        package_name: car.baslik?.trim() || `${car.marka} ${seriesModel} (${car.yil})`,
        year: Number(car.yil),
        km: Number(car.kilometre),
        fuel_type: car.yakit_tipi.trim(),
        transmission: car.vites_tipi.trim(),
        body_type: car.kasa_tipi?.trim() || null,
        color: car.renk?.trim() || null,
        price: Number(car.fiyat),
        cost_price: Math.round(Number(car.fiyat) * 0.92),
        status: 'ACTIVE',
        acquisition_type: 'OWN',
        damage_status: car.hasar_ozeti?.trim() || 'Hatasız / Boyasız',
        expertise_json: buildExpertiseJson(car.degisen_parca, car.boyali_parca, car.hasar_ozeti),
        engine_mechanic_status: 'Kusursuz (%95+)',
        tramer_amount: Number(car.tramer_tutar) || 0,
        tramer_kayit_sayisi: Number(car.tramer_kayit_sayisi) || 0,
        plaka_kaynagi: car.plaka_kaynagi?.trim() || 'ornek',
        rapor_no: car.rapor_no?.trim() || null,
        degisen_parca: car.degisen_parca?.trim() || 'Değişen Parça Yok (Orijinal)',
        boyali_parca: car.boyali_parca?.trim() || 'Hatasız / Boyasız (Kusursuz)',
        inspection_valid_until: car.muayene_gecerlilik?.trim() || null,
        muayene_gecerlilik: car.muayene_gecerlilik?.trim() || null,
        son_muayene_km: car.son_muayene_km != null ? Number(car.son_muayene_km) : null,
        trafik_sigortasi: car.trafik_sigortasi?.trim() || null,
        kasko_durumu: car.kasko_durumu?.trim() || null,
        rehin_haciz: car.rehin_haciz?.trim() || null,
        cover_image_url: car.cover_image_url,
        images_json: parsedImages,
        media_source: 'SEED_CARVO_JSON',
        location_city: loc.city,
        location_district: loc.district,
        city_district: `${loc.city}/${loc.district}`,
        consultant_id: consultant?.id ?? null,
        approved_by: defaultAdmin?.id ?? null,
      },
    });
    insertedCount++;
  }

  console.log(`Toplam ${insertedCount} araç carvo.json üzerinden eklendi (eksik görsel: ${missingImageCount}).`);
  console.log(`Uploads dizini: ${uploadsRoot}`);
}

main()
  .catch((err) => {
    console.error('Vehicle seed hatası:', err);
    process.exit(1);
  })
  .finally(async () => {
    await prisma.$disconnect();
  });
