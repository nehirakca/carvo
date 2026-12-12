import { PrismaClient } from '@prisma/client';
import bcrypt from 'bcryptjs';

const prisma = new PrismaClient();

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

function buildExpertiseJson(damageText: string): string {
  const map: Record<string, string> = {};
  EXPERTISE_PARTS.forEach((p) => {
    map[p] = 'ORIJINAL';
  });
  const lower = damageText.toLowerCase();
  if (lower.includes('sağ ön çamurluk') && lower.includes('boyalı')) {
    map['Sağ Ön Çamurluk'] = 'BOYALI';
  } else if (lower.includes('sol iki kapı')) {
    map['Sol Ön Kapı'] = 'LOKAL_BOYALI';
    map['Sol Arka Kapı'] = 'LOKAL_BOYALI';
  } else if (lower.includes('bagaj')) {
    map['Bagaj Kapağı'] = 'LOKAL_BOYALI';
  } else if (lower.includes('ön tampon') && lower.includes('değişen')) {
    map['Ön Tampon'] = 'DEGISEN';
  } else if (lower.includes('sol ön çamurluk') && lower.includes('değişen')) {
    map['Sol Ön Çamurluk'] = 'DEGISEN';
  } else if (lower.includes('sağ yan')) {
    map['Sağ Ön Kapı'] = 'LOKAL_BOYALI';
    map['Sağ Arka Kapı'] = 'LOKAL_BOYALI';
  }
  return JSON.stringify(map);
}

async function main() {
  console.log('--- Carvo v2.0 Veritabanı Güncelleniyor (100 Araç, 3 Rol, Masraf, Lokasyon & Satış Verileri) ---');

  // 1. Temizlik
  await prisma.notification.deleteMany();
  await prisma.favorite.deleteMany();
  await prisma.vehicleSale.deleteMany();
  await prisma.vehicleExpense.deleteMany();
  await prisma.contract.deleteMany();
  await prisma.appointment.deleteMany();
  await prisma.customer.deleteMany();
  await prisma.valuationAiLog.deleteMany();
  await prisma.vehicle.deleteMany();
  await prisma.user.deleteMany();

  // 2. Şifreler
  const adminPassword = await bcrypt.hash('admin123', 10);
  const consultantPassword = await bcrypt.hash('consultant123', 10);
  const customerPassword = await bcrypt.hash('customer123', 10);

  // 3. YETKİLİ KİŞİLER & YÖNETİCİLER (4 Patron / Admin)
  const admins = await Promise.all([
    prisma.user.create({
      data: {
        full_name: 'Nazife Boharalı (Genel Müdür)',
        email: 'admin@carvo.com',
        phone: '05321112233',
        password_hash: adminPassword,
        role: 'ADMIN',
        branch_id: 'CRV-MERKEZ-01',
        avatar_url: 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?auto=format&fit=crop&w=200&q=80',
      },
    }),
    prisma.user.create({
      data: {
        full_name: 'Nehir Akca (Sistem Yöneticisi)',
        email: 'nehir@carvo.com',
        phone: '05331114455',
        password_hash: adminPassword,
        role: 'ADMIN',
        branch_id: 'CRV-MERKEZ-01',
        avatar_url: 'https://images.unsplash.com/photo-1580489944761-15a19d654956?auto=format&fit=crop&w=200&q=80',
      },
    }),
    prisma.user.create({
      data: {
        full_name: 'Kemal Arslan (Operasyon & Onay Müdürü)',
        email: 'kemal.arslan@carvo.com',
        phone: '05352226677',
        password_hash: adminPassword,
        role: 'ADMIN',
        branch_id: 'CRV-MASLAK-02',
        avatar_url: 'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&w=200&q=80',
      },
    }),
    prisma.user.create({
      data: {
        full_name: 'Aylin Çetin (Finans Direktörü)',
        email: 'aylin.cetin@carvo.com',
        phone: '05363337788',
        password_hash: adminPassword,
        role: 'ADMIN',
        branch_id: 'CRV-MERKEZ-01',
        avatar_url: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80',
      },
    }),
  ]);

  const defaultAdmin = admins[0];

  // 4. SATIŞ DANIŞMANLARI (10 Çalışan / Consultant)
  const consultantData = [
    { name: 'Ahmet Yılmaz', email: 'ahmet@carvo.com', phone: '05332223344', branch: 'CRV-MERKEZ-01' },
    { name: 'Can Demir', email: 'can.demir@carvo.com', phone: '05342224455', branch: 'CRV-MERKEZ-01' },
    { name: 'Zeynep Kaya', email: 'zeynep.kaya@carvo.com', phone: '05353335566', branch: 'CRV-MASLAK-02' },
    { name: 'Emre Şahin', email: 'emre.sahin@carvo.com', phone: '05364446677', branch: 'CRV-MASLAK-02' },
    { name: 'Burcu Yıldız', email: 'burcu.yildiz@carvo.com', phone: '05375557788', branch: 'CRV-KADIKOY-03' },
    { name: 'Murat Aydın', email: 'murat.aydin@carvo.com', phone: '05386668899', branch: 'CRV-KADIKOY-03' },
    { name: 'Seda Koç', email: 'seda.koc@carvo.com', phone: '05397779900', branch: 'CRV-ANKARA-04' },
    { name: 'Berk Özkan', email: 'berk.ozkan@carvo.com', phone: '05308880011', branch: 'CRV-ANKARA-04' },
    { name: 'Deniz Arda', email: 'deniz.arda@carvo.com', phone: '05319991122', branch: 'CRV-IZMIR-05' },
    { name: 'Merve Çelik', email: 'merve.celik@carvo.com', phone: '05320002233', branch: 'CRV-IZMIR-05' },
  ];

  const consultants = await Promise.all(
    consultantData.map((c, index) =>
      prisma.user.create({
        data: {
          full_name: c.name,
          email: c.email,
          phone: c.phone,
          password_hash: consultantPassword,
          role: 'CONSULTANT',
          branch_id: c.branch,
          avatar_url: `https://images.unsplash.com/photo-${1500000000000 + index * 100000}?auto=format&fit=crop&w=200&q=80`,
        },
      })
    )
  );

  // 4.1 MÜŞTERİ HESAPLARI (2 Customer)
  const customerAccounts = await Promise.all([
    prisma.user.create({
      data: {
        full_name: 'Ahmet Kaya (Müşteri)',
        email: 'musteri@carvo.com',
        phone: '05329876543',
        password_hash: customerPassword,
        role: 'CUSTOMER',
        branch_id: 'CRV-MASLAK-02',
        avatar_url: 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&w=200&q=80',
      },
    }),
    prisma.user.create({
      data: {
        full_name: 'Selin Yılmaz (Müşteri)',
        email: 'selin.musteri@carvo.com',
        phone: '05338765432',
        password_hash: customerPassword,
        role: 'CUSTOMER',
        branch_id: 'CRV-KADIKOY-03',
        avatar_url: 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?auto=format&fit=crop&w=200&q=80',
      },
    }),
  ]);

  console.log(`4 Yönetici, 10 Satış Danışmanı ve 2 Müşteri hesabı oluşturuldu.`);

  // 5. 100 ADET GERÇEKÇİ ARAÇ VERİSİ
  const vehicleTemplates = [
    // 1-10 Volkswagen
    { brand: 'Volkswagen', model: 'Tiguan 1.5 TSI Elegance', year: 2022, km: 38000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Beyaz', price: 1890000, cost: 1750000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Volkswagen', model: 'Passat 1.5 TSI Business', year: 2021, km: 54000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Gri', price: 1650000, cost: 1520000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Volkswagen', model: 'Golf 1.0 eTSI R-Line', year: 2023, km: 18000, fuel: 'Hibrit', trans: 'Otomatik', body: 'Hatchback', color: 'Mavi', price: 1480000, cost: 1380000, hp: 110, cc: 999, img: 'https://images.unsplash.com/photo-1541899481282-d53bffe3c35d' },
    { brand: 'Volkswagen', model: 'T-Roc 1.5 TSI Style', year: 2022, km: 31000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Kırmızı', price: 1420000, cost: 1320000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Volkswagen', model: 'Arteon 2.0 TDI Elegance', year: 2020, km: 72000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Siyah', price: 2350000, cost: 2180000, hp: 150, cc: 1968, img: 'https://images.unsplash.com/photo-1552519507-da3b142c6e3d' },
    { brand: 'Volkswagen', model: 'Polo 1.0 TSI Life', year: 2023, km: 12000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Beyaz', price: 980000, cost: 910000, hp: 95, cc: 999, img: 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341' },
    { brand: 'Volkswagen', model: 'Touareg 3.0 V6 TDI R-Line', year: 2019, km: 98000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Füme', price: 3850000, cost: 3600000, hp: 286, cc: 2967, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Volkswagen', model: 'Taigo 1.0 TSI Style', year: 2023, km: 24000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Yeşil', price: 1320000, cost: 1230000, hp: 110, cc: 999, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Volkswagen', model: 'Tiguan Allspace 2.0 TDI', year: 2021, km: 61000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Gümüş', price: 2100000, cost: 1950000, hp: 150, cc: 1968, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Volkswagen', model: 'Passat Variant 2.0 TDI Elegance', year: 2020, km: 84000, fuel: 'Dizel', trans: 'Otomatik', body: 'Station Wagon', color: 'Mavi', price: 1790000, cost: 1650000, hp: 150, cc: 1968, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },

    // 11-20 BMW
    { brand: 'BMW', model: '320i M Sport', year: 2022, km: 29000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Portimao Mavi', price: 2850000, cost: 2680000, hp: 170, cc: 1597, img: 'https://images.unsplash.com/photo-1555215695-3004980ad54e' },
    { brand: 'BMW', model: '520i Special Edition M Sport', year: 2021, km: 48000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Siyah', price: 3450000, cost: 3250000, hp: 170, cc: 1597, img: 'https://images.unsplash.com/photo-1523983388277-336a66bf9bcd' },
    { brand: 'BMW', model: '420i Gran Coupe M Sport', year: 2023, km: 16000, fuel: 'Benzin', trans: 'Otomatik', body: 'Coupe', color: 'Brooklyn Gri', price: 3200000, cost: 3000000, hp: 170, cc: 1597, img: 'https://images.unsplash.com/photo-1555215695-3004980ad54e' },
    { brand: 'BMW', model: 'X1 sDrive18i xLine', year: 2023, km: 21000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Beyaz', price: 2450000, cost: 2300000, hp: 136, cc: 1499, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'BMW', model: 'X3 xDrive20d M Sport', year: 2021, km: 58000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Karbon Siyah', price: 3600000, cost: 3380000, hp: 190, cc: 1995, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'BMW', model: '118i Sport Line', year: 2022, km: 34000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Kırmızı', price: 1850000, cost: 1720000, hp: 136, cc: 1499, img: 'https://images.unsplash.com/photo-1541899481282-d53bffe3c35d' },
    { brand: 'BMW', model: '216d Gran Coupe First Edition', year: 2021, km: 63000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Gri', price: 1780000, cost: 1650000, hp: 116, cc: 1496, img: 'https://images.unsplash.com/photo-1555215695-3004980ad54e' },
    { brand: 'BMW', model: 'X5 xDrive30d M Sport', year: 2020, km: 82000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Safir Siyah', price: 5400000, cost: 5100000, hp: 265, cc: 2993, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'BMW', model: 'i4 eDrive40 M Sport', year: 2023, km: 14000, fuel: 'Elektrik', trans: 'Otomatik', body: 'Sedan', color: 'Tanzanit Mavi', price: 3750000, cost: 3500000, hp: 340, cc: 0, img: 'https://images.unsplash.com/photo-1555215695-3004980ad54e' },
    { brand: 'BMW', model: '330i xDrive M Sport', year: 2022, km: 27000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Beyaz', price: 3100000, cost: 2900000, hp: 258, cc: 1998, img: 'https://images.unsplash.com/photo-1523983388277-336a66bf9bcd' },

    // 21-30 Mercedes-Benz
    { brand: 'Mercedes-Benz', model: 'C200d AMG Edition 1', year: 2022, km: 32000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Selenit Gri', price: 2950000, cost: 2780000, hp: 160, cc: 1597, img: 'https://images.unsplash.com/photo-1617788138017-80ad40651399' },
    { brand: 'Mercedes-Benz', model: 'E200 Exclusive', year: 2021, km: 45000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Obsidyen Siyah', price: 3850000, cost: 3620000, hp: 197, cc: 1991, img: 'https://images.unsplash.com/photo-1618843479313-40f8afb4b4d8' },
    { brand: 'Mercedes-Benz', model: 'A200 AMG', year: 2023, km: 15000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Kutup Beyazı', price: 2150000, cost: 2000000, hp: 163, cc: 1332, img: 'https://images.unsplash.com/photo-1605559424843-9e4c228bf1c2' },
    { brand: 'Mercedes-Benz', model: 'CLA200 AMG+', year: 2022, km: 28000, fuel: 'Benzin', trans: 'Otomatik', body: 'Coupe', color: 'Dağ Grisi', price: 2480000, cost: 2320000, hp: 163, cc: 1332, img: 'https://images.unsplash.com/photo-1617788138017-80ad40651399' },
    { brand: 'Mercedes-Benz', model: 'GLA200 Progressive', year: 2022, km: 36000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Kozmos Siyah', price: 2380000, cost: 2220000, hp: 163, cc: 1332, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Mercedes-Benz', model: 'GLC220d 4MATIC AMG', year: 2021, km: 52000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Selenit Gri', price: 4100000, cost: 3850000, hp: 194, cc: 1950, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Mercedes-Benz', model: 'C180 AMG Comfort', year: 2021, km: 41000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'İridyum Gümüş', price: 2650000, cost: 2480000, hp: 156, cc: 1595, img: 'https://images.unsplash.com/photo-1617788138017-80ad40651399' },
    { brand: 'Mercedes-Benz', model: 'EQB 350 4MATIC AMG', year: 2023, km: 11000, fuel: 'Elektrik', trans: 'Otomatik', body: 'SUV', color: 'Kot Grisi', price: 2750000, cost: 2580000, hp: 292, cc: 0, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Mercedes-Benz', model: 'E300d 4MATIC AMG', year: 2020, km: 74000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Siyah', price: 4250000, cost: 3980000, hp: 245, cc: 1950, img: 'https://images.unsplash.com/photo-1618843479313-40f8afb4b4d8' },
    { brand: 'Mercedes-Benz', model: 'GLB200 4MATIC AMG 7 Kişilik', year: 2022, km: 39000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Beyaz', price: 2790000, cost: 2600000, hp: 163, cc: 1332, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },

    // 31-40 Audi
    { brand: 'Audi', model: 'A3 Sedan 35 TFSI Advanced', year: 2023, km: 17000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Manhattan Gri', price: 2180000, cost: 2020000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a' },
    { brand: 'Audi', model: 'A4 Sedan 40 TDI Quattro Advanced', year: 2021, km: 53000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Navarra Mavi', price: 2750000, cost: 2550000, hp: 204, cc: 1968, img: 'https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a' },
    { brand: 'Audi', model: 'A6 Sedan 40 TDI Quattro Design', year: 2020, km: 68000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Mit Siyah', price: 3950000, cost: 3700000, hp: 204, cc: 1968, img: 'https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a' },
    { brand: 'Audi', model: 'Q3 35 TFSI S-Line', year: 2022, km: 28000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Kronos Gri', price: 2450000, cost: 2280000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Audi', model: 'Q5 40 TDI Quattro S-Line', year: 2021, km: 59000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Daytona Gri', price: 3800000, cost: 3550000, hp: 204, cc: 1968, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Audi', model: 'A5 Sportback 40 TDI S-Line', year: 2022, km: 31000, fuel: 'Dizel', trans: 'Otomatik', body: 'Coupe', color: 'Tango Kırmızı', price: 3350000, cost: 3120000, hp: 204, cc: 1968, img: 'https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a' },
    { brand: 'Audi', model: 'Q2 35 TFSI Design', year: 2022, km: 35000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Buz Beyazı', price: 1680000, cost: 1560000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Audi', model: 'Q7 50 TDI Quattro S-Line', year: 2019, km: 92000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Orka Siyah', price: 5200000, cost: 4900000, hp: 286, cc: 2967, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Audi', model: 'A3 Sportback 30 TFSI', year: 2021, km: 46000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Beyaz', price: 1820000, cost: 1700000, hp: 110, cc: 999, img: 'https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a' },
    { brand: 'Audi', model: 'A4 allroad 40 TDI Quattro', year: 2020, km: 76000, fuel: 'Dizel', trans: 'Otomatik', body: 'Station Wagon', color: 'Yeşil', price: 2900000, cost: 2700000, hp: 190, cc: 1968, img: 'https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a' },

    // 41-48 Peugeot
    { brand: 'Peugeot', model: '3008 1.5 BlueHDi Allure', year: 2022, km: 39000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Tekno Gri', price: 1680000, cost: 1550000, hp: 130, cc: 1499, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Peugeot', model: '2008 1.2 PureTech GT', year: 2023, km: 19000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Elixir Kırmızı', price: 1450000, cost: 1340000, hp: 130, cc: 1199, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Peugeot', model: '408 1.2 PureTech GT', year: 2023, km: 14000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Obsesyon Mavi', price: 1790000, cost: 1660000, hp: 130, cc: 1199, img: 'https://images.unsplash.com/photo-1552519507-da3b142c6e3d' },
    { brand: 'Peugeot', model: '5008 1.5 BlueHDi GT 7 Kişilik', year: 2021, km: 62000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Sedefli Beyaz', price: 1980000, cost: 1840000, hp: 130, cc: 1499, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Peugeot', model: '208 1.2 PureTech Allure', year: 2022, km: 33000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Faro Sarı', price: 1050000, cost: 970000, hp: 100, cc: 1199, img: 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341' },
    { brand: 'Peugeot', model: '308 1.2 PureTech GT', year: 2023, km: 21000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Zeytin Yeşili', price: 1520000, cost: 1410000, hp: 130, cc: 1199, img: 'https://images.unsplash.com/photo-1541899481282-d53bffe3c35d' },
    { brand: 'Peugeot', model: '508 1.5 BlueHDi GT Line', year: 2020, km: 74000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Nera Siyah', price: 1650000, cost: 1520000, hp: 130, cc: 1499, img: 'https://images.unsplash.com/photo-1552519507-da3b142c6e3d' },
    { brand: 'Peugeot', model: '3008 1.6 PureTech GT', year: 2021, km: 47000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Platin Gri', price: 1720000, cost: 1590000, hp: 180, cc: 1598, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },

    // 49-56 Renault
    { brand: 'Renault', model: 'Megane Sedan 1.3 TCe Touch', year: 2022, km: 41000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Beyaz', price: 1120000, cost: 1040000, hp: 140, cc: 1332, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Renault', model: 'Clio 1.0 TCe X-Tronic Icon', year: 2023, km: 18000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Demir Mavi', price: 930000, cost: 860000, hp: 90, cc: 999, img: 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341' },
    { brand: 'Renault', model: 'Austral 1.3 Mild Hybrid Esprit Alpine', year: 2023, km: 16000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Saten Mat Gri', price: 1950000, cost: 1820000, hp: 160, cc: 1332, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Renault', model: 'Captur 1.3 TCe EDC R.S. Line', year: 2022, km: 37000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Alev Kırmızı', price: 1340000, cost: 1240000, hp: 140, cc: 1332, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Renault', model: 'Megane E-Tech Iconic %100 Elektrikli', year: 2023, km: 12000, fuel: 'Elektrik', trans: 'Otomatik', body: 'Hatchback', color: 'Gece Mavisi', price: 1680000, cost: 1560000, hp: 220, cc: 0, img: 'https://images.unsplash.com/photo-1541899481282-d53bffe3c35d' },
    { brand: 'Renault', model: 'Talisman 2.0 dCi Icon', year: 2020, km: 82000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Kozmos Mavi', price: 1450000, cost: 1330000, hp: 160, cc: 1997, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Renault', model: 'Kadjar 1.3 TCe Touch Roof', year: 2020, km: 68000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Beyaz', price: 1250000, cost: 1150000, hp: 140, cc: 1332, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Renault', model: 'Clio 1.5 Blue dCi Touch', year: 2021, km: 64000, fuel: 'Dizel', trans: 'Manuel', body: 'Hatchback', color: 'Titanyum Gri', price: 880000, cost: 810000, hp: 115, cc: 1461, img: 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341' },

    // 57-62 Volvo
    { brand: 'Volvo', model: 'XC40 Recharge Plus Single Motor', year: 2023, km: 16000, fuel: 'Elektrik', trans: 'Otomatik', body: 'SUV', color: 'Fjord Mavi', price: 2650000, cost: 2480000, hp: 238, cc: 0, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Volvo', model: 'XC60 B5 AWD Plus Dark', year: 2022, km: 41000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Kristal Beyaz', price: 3950000, cost: 3700000, hp: 250, cc: 1969, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Volvo', model: 'XC90 B6 AWD Inscription', year: 2021, km: 62000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Oniks Siyah', price: 5850000, cost: 5500000, hp: 300, cc: 1969, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Volvo', model: 'S60 B4 Plus Dark', year: 2022, km: 29000, fuel: 'Hibrit', trans: 'Otomatik', body: 'Sedan', color: 'Platin Gri', price: 2850000, cost: 2650000, hp: 197, cc: 1969, img: 'https://images.unsplash.com/photo-1552519507-da3b142c6e3d' },
    { brand: 'Volvo', model: 'S90 B5 AWD Inscription', year: 2021, km: 57000, fuel: 'Hibrit', trans: 'Otomatik', body: 'Sedan', color: 'Huş Açık Bej', price: 3650000, cost: 3400000, hp: 250, cc: 1969, img: 'https://images.unsplash.com/photo-1552519507-da3b142c6e3d' },
    { brand: 'Volvo', model: 'V60 Cross Country B5 AWD', year: 2021, km: 53000, fuel: 'Hibrit', trans: 'Otomatik', body: 'Station Wagon', color: 'Çam Yeşili', price: 2950000, cost: 2750000, hp: 250, cc: 1969, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },

    // 63-68 Toyota
    { brand: 'Toyota', model: 'Corolla 1.5 Dream Multidrive S', year: 2023, km: 21000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Buzul Beyazı', price: 1190000, cost: 1100000, hp: 123, cc: 1490, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Toyota', model: 'C-HR 1.8 Hybrid Passion X-Pack', year: 2022, km: 38000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Metalik Gri - Siyah Tavan', price: 1480000, cost: 1370000, hp: 122, cc: 1798, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Toyota', model: 'RAV4 2.5 Hybrid Passion AWD', year: 2021, km: 49000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Gece Mavisi', price: 2750000, cost: 2550000, hp: 222, cc: 2487, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Toyota', model: 'Yaris Cross 1.5 Hybrid Dream', year: 2023, km: 17000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Kuvars Kahve', price: 1380000, cost: 1280000, hp: 116, cc: 1490, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Toyota', model: 'Corolla Cross 1.8 Hybrid Passion', year: 2023, km: 14000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Galaksi Beyaz', price: 1780000, cost: 1650000, hp: 140, cc: 1798, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Toyota', model: 'Yaris 1.5 Dream Multidrive S', year: 2022, km: 32000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Alev Kırmızı', price: 1040000, cost: 960000, hp: 125, cc: 1490, img: 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341' },

    // 69-74 Hyundai
    { brand: 'Hyundai', model: 'Tucson 1.6 T-GDI Elite Plus 4x4', year: 2023, km: 19000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Amazon Gri', price: 1890000, cost: 1760000, hp: 180, cc: 1598, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Hyundai', model: 'i20 1.4 MPI Style Plus', year: 2022, km: 34000, fuel: 'Benzin', trans: 'Otomatik', body: 'Hatchback', color: 'Kutup Beyazı', price: 890000, cost: 820000, hp: 100, cc: 1368, img: 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341' },
    { brand: 'Hyundai', model: 'Elantra 1.6 D-CVVT Smart', year: 2022, km: 28000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Yoğun Mavi', price: 1220000, cost: 1130000, hp: 123, cc: 1598, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Hyundai', model: 'Bayon 1.4 MPI Elite', year: 2023, km: 15000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Mangrov Yeşil', price: 1120000, cost: 1040000, hp: 100, cc: 1368, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Hyundai', model: 'Ioniq 5 72.6 kWh Progressive 4x4', year: 2023, km: 11000, fuel: 'Elektrik', trans: 'Otomatik', body: 'SUV', color: 'Mat Altın Gri', price: 2450000, cost: 2280000, hp: 305, cc: 0, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Hyundai', model: 'Kona 1.6 T-GDI N-Line', year: 2022, km: 31000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Siber Gümüş', price: 1450000, cost: 1350000, hp: 198, cc: 1598, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },

    // 75-79 Honda
    { brand: 'Honda', model: 'Civic Sedan 1.5 VTEC Executive+', year: 2023, km: 22000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Platin Beyaz', price: 1680000, cost: 1560000, hp: 182, cc: 1498, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Honda', model: 'CR-V 2.0 i-MMD Hybrid Executive', year: 2021, km: 56000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Kristal Siyah', price: 2650000, cost: 2450000, hp: 184, cc: 1993, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Honda', model: 'HR-V 1.5 e:HEV Advance', year: 2023, km: 17000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Meteor Gri', price: 1720000, cost: 1600000, hp: 131, cc: 1498, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Honda', model: 'City 1.5 i-VTEC Elegance', year: 2022, km: 38000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Gümüş', price: 970000, cost: 890000, hp: 121, cc: 1498, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Honda', model: 'Jazz 1.5 e:HEV Crosstar', year: 2022, km: 29000, fuel: 'Hibrit', trans: 'Otomatik', body: 'Hatchback', color: 'Kırmızı', price: 1250000, cost: 1160000, hp: 109, cc: 1498, img: 'https://images.unsplash.com/photo-1541899481282-d53bffe3c35d' },

    // 80-84 Fiat
    { brand: 'Fiat', model: 'Egea Cross 1.6 Multijet Lounge', year: 2023, km: 24000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Paprika Turuncu', price: 1150000, cost: 1060000, hp: 130, cc: 1598, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Fiat', model: 'Egea Sedan 1.4 Fire Urban', year: 2022, km: 46000, fuel: 'Benzin', trans: 'Manuel', body: 'Sedan', color: 'Bulut Beyazı', price: 740000, cost: 680000, hp: 95, cc: 1368, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Fiat', model: '500X 1.3 FireFly Cross Plus', year: 2021, km: 51000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'İtalyan Mavi', price: 1190000, cost: 1100000, hp: 150, cc: 1332, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Fiat', model: 'Egea Cross 1.5 T4 Hibrit Lounge', year: 2023, km: 16000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Gri', price: 1280000, cost: 1180000, hp: 130, cc: 1469, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Fiat', model: '500e La Prima %100 Elektrik', year: 2023, km: 9000, fuel: 'Elektrik', trans: 'Otomatik', body: 'Hatchback', color: 'Gül Kurusu', price: 1350000, cost: 1250000, hp: 118, cc: 0, img: 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341' },

    // 85-88 Ford
    { brand: 'Ford', model: 'Focus 1.5 EcoBlue Titanium Plus', year: 2022, km: 42000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Manyetik Gri', price: 1420000, cost: 1320000, hp: 120, cc: 1499, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Ford', model: 'Kuga 1.5 EcoBoost ST-Line', year: 2022, km: 34000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Lucid Kırmızı', price: 1850000, cost: 1720000, hp: 150, cc: 1497, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Ford', model: 'Puma 1.0 EcoBoost mHEV Style', year: 2023, km: 19000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Çöl Sarısı', price: 1290000, cost: 1190000, hp: 125, cc: 999, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Ford', model: 'Mondeo 2.0 TDCi Titanium', year: 2019, km: 94000, fuel: 'Dizel', trans: 'Otomatik', body: 'Sedan', color: 'Siyah', price: 1250000, cost: 1150000, hp: 180, cc: 1997, img: 'https://images.unsplash.com/photo-1552519507-da3b142c6e3d' },

    // 89-92 Skoda
    { brand: 'Skoda', model: 'Octavia 1.5 e-TEC Premium', year: 2023, km: 23000, fuel: 'Hibrit', trans: 'Otomatik', body: 'Sedan', color: 'Lava Mavi', price: 1680000, cost: 1560000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb' },
    { brand: 'Skoda', model: 'Superb 1.5 TSI Crystal L&K', year: 2022, km: 38000, fuel: 'Benzin', trans: 'Otomatik', body: 'Sedan', color: 'Büyü Siyah', price: 2350000, cost: 2180000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1552519507-da3b142c6e3d' },
    { brand: 'Skoda', model: 'Kodiaq 2.0 TDI 4x4 Sportline', year: 2021, km: 62000, fuel: 'Dizel', trans: 'Otomatik', body: 'SUV', color: 'Çelik Gri', price: 2750000, cost: 2550000, hp: 200, cc: 1968, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Skoda', model: 'Kamiq 1.0 TSI Elite', year: 2022, km: 31000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Ay Beyazı', price: 1280000, cost: 1190000, hp: 110, cc: 999, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },

    // 93-95 Cupra
    { brand: 'Cupra', model: 'Formentor 1.5 TSI VZ-Line', year: 2023, km: 16000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Mat Petrol Mavi', price: 2050000, cost: 1910000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Cupra', model: 'Leon 1.5 e-TSI DSG', year: 2023, km: 14000, fuel: 'Hibrit', trans: 'Otomatik', body: 'Hatchback', color: 'Manyetik Gri', price: 1720000, cost: 1600000, hp: 150, cc: 1498, img: 'https://images.unsplash.com/photo-1541899481282-d53bffe3c35d' },
    { brand: 'Cupra', model: 'Ateca 2.0 TSI 300 HP 4Drive', year: 2021, km: 45000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Siyah', price: 2650000, cost: 2450000, hp: 300, cc: 1984, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },

    // 96-97 Porsche
    { brand: 'Porsche', model: 'Macan 2.0 PDK Sport Chrono', year: 2022, km: 26000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Volkan Gri', price: 5900000, cost: 5500000, hp: 265, cc: 1984, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
    { brand: 'Porsche', model: 'Taycan 4S Performance Plus', year: 2022, km: 21000, fuel: 'Elektrik', trans: 'Otomatik', body: 'Sedan', color: 'Gentian Mavi', price: 6800000, cost: 6350000, hp: 571, cc: 0, img: 'https://images.unsplash.com/photo-1617788138017-80ad40651399' },

    // 98-100 Nissan
    { brand: 'Nissan', model: 'Qashqai 1.3 DIG-T Designpack', year: 2022, km: 33000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Manyetik Kırmızı', price: 1540000, cost: 1430000, hp: 158, cc: 1332, img: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd' },
    { brand: 'Nissan', model: 'X-Trail 1.5 e-POWER e-4ORCE Platinum', year: 2023, km: 15000, fuel: 'Hibrit', trans: 'Otomatik', body: 'SUV', color: 'Şampanya Beyaz', price: 2890000, cost: 2700000, hp: 213, cc: 1497, img: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888' },
    { brand: 'Nissan', model: 'Juke 1.0 DIG-T Tekna', year: 2022, km: 38000, fuel: 'Benzin', trans: 'Otomatik', body: 'SUV', color: 'Fuji Beyaz', price: 1180000, cost: 1090000, hp: 114, cc: 999, img: 'https://images.unsplash.com/photo-1503376780353-7e6692767b70' },
  ];

  const damageOptions = [
    { text: 'Hatasız / Boyasız / Tramersiz', tramer: 0 },
    { text: 'Hatasız / Boyasız (Kusursuz)', tramer: 0 },
    { text: 'Sağ Ön Çamurluk Boyalı', tramer: 4500 },
    { text: 'Sol İki Kapı Çizik Boyalı', tramer: 8200 },
    { text: 'Bagaj Kapağı Lokal Boyalı', tramer: 3800 },
    { text: 'Ön Tampon Değişen (Plastik Parça)', tramer: 6000 },
    { text: 'Sol Ön Çamurluk Değişen (Orijinal)', tramer: 12500 },
    { text: 'Sağ Yan Çizik Boyalı', tramer: 16000 },
  ];

  const locations = [
    { city: 'İstanbul', district: 'Maslak', address: 'AOS 55. Sokak No:12 Maslak, Sarıyer/İstanbul', lat: 41.1082, lng: 29.0201 },
    { city: 'İstanbul', district: 'Kadıköy', address: 'Bağdat Cad. No:240 Kızıltoprak, Kadıköy/İstanbul', lat: 40.9801, lng: 29.0485 },
    { city: 'Ankara', district: 'Çankaya', address: 'Turan Güneş Blv. No:45 Çankaya/Ankara', lat: 39.8825, lng: 32.8597 },
    { city: 'İzmir', district: 'Alsancak', address: 'Talatpaşa Blv. No:88 Konak/İzmir', lat: 38.4361, lng: 27.1436 },
  ];

  const mechanicStatuses = [
    'Kusursuz (%95+)',
    'İyi (%85-94)',
    'Kusursuz (%95+)',
    'Bakım Yeni Yapıldı (%92)',
  ];

  const paymentMethods = ['CASH_TRANSFER', 'CREDIT', 'TRADE_IN_CASH', 'INSTALLMENT'];
  const buyerNames = [
    'Kerem Yüksel', 'Dilara Tunç', 'Okan Aktaş', 'Selin Güneş', 'Murat Karaca',
    'İrem Başaran', 'Tarık Özsoy', 'Gizem Tek', 'Emre Sönmez', 'Cemre Aydın',
    'Burak Koçak', 'Nihan Yıldırım', 'Furkan Kılıç', 'Aslı Demirci', 'Umut Kaya', 'Deniz Polat'
  ];

  const cityPlates = ['34', '06', '35', '16', '07', '41', '54', '26', '01', '38'];
  const alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';

  const now = new Date();
  const createdVehicles: any[] = [];

  for (let i = 0; i < vehicleTemplates.length; i++) {
    const t = vehicleTemplates[i];
    const consultant = consultants[i % consultants.length];
    const loc = locations[i % locations.length];

    let plate: string;
    if (i < 20) {
      plate = `34 CRV ${String(i + 1).padStart(3, '0')}`;
    } else {
      const city = cityPlates[i % cityPlates.length];
      const letter1 = alphabet[(i * 3) % 26];
      const letter2 = alphabet[(i * 7 + 1) % 26];
      const letter3 = alphabet[(i * 11 + 2) % 26];
      const num = 100 + ((i * 37) % 900);
      plate = `${city} ${letter1}${letter2}${letter3} ${num}`;
    }

    const vinPrefixes = ['WVGZZZ', 'WBA', 'WDB', 'WAUZZZ', 'VF3', 'VF1', 'YV1', 'JTDK', 'KMH', 'SHS'];
    const prefix = vinPrefixes[i % vinPrefixes.length];
    const vin = `${prefix}${String(1000000000 + i * 9876543).substring(0, 11)}`;

    // Statü dağılımı: 58 ACTIVE, 12 PREPARATION, 8 RESERVED, 6 PENDING_APPROVAL, 16 SOLD
    let status = 'ACTIVE';
    if (i >= 58 && i < 70) status = 'PREPARATION';
    else if (i >= 70 && i < 78) status = 'RESERVED';
    else if (i >= 78 && i < 84) status = 'PENDING_APPROVAL';
    else if (i >= 84) status = 'SOLD';

    const damage = damageOptions[i % damageOptions.length];
    const acquisition = i % 3 === 0 ? 'OWN' : i % 3 === 1 ? 'CONSIGNMENT' : 'TRADE_IN';

    const ageDays = 4 + ((i * 3) % 58);
    const stockEntryDate = new Date(now.getTime() - ageDays * 24 * 60 * 60 * 1000);

    // Sold details if SOLD
    let soldPrice: number | null = null;
    let soldAt: Date | null = null;
    let buyerName: string | null = null;
    let buyerPhone: string | null = null;
    let paymentMethod: string | null = null;
    let remainingBalance = 0;
    let notaryNote: string | null = null;
    let daysInStock: number | null = null;
    let tradeInVehicleId: string | null = null;

    if (status === 'SOLD') {
      const soldIdx = i - 84; // 0..15
      const soldDaysAgo = soldIdx < 8 ? (soldIdx % 10) + 1 : 20 + (soldIdx % 30);
      soldAt = new Date(now.getTime() - soldDaysAgo * 24 * 60 * 60 * 1000);
      daysInStock = Math.max(6, ageDays - soldDaysAgo + 8);
      soldPrice = Math.round(t.price * (soldIdx % 5 === 0 ? 0.99 : 1.015));
      buyerName = buyerNames[soldIdx % buyerNames.length];
      buyerPhone = `053${2 + (soldIdx % 7)}${1000000 + soldIdx * 43211}`;
      paymentMethod = paymentMethods[soldIdx % paymentMethods.length];
      remainingBalance = paymentMethod === 'INSTALLMENT' ? Math.round(soldPrice * 0.25) : 0;
      notaryNote = `İstanbul ${12 + soldIdx}. Noterliği üzerinden devir tamamlandı. Yevmiye No: 2026/${4500 + soldIdx}`;
      if (paymentMethod === 'TRADE_IN_CASH' && createdVehicles.length > 5) {
        tradeInVehicleId = createdVehicles[soldIdx % 5].id;
      }
    }

    const vehicle = await prisma.vehicle.create({
      data: {
        plate,
        vin,
        brand: t.brand,
        series_model: t.model,
        package_name: t.model.split(' ').slice(-1)[0] || 'Standart',
        year: t.year,
        km: t.km,
        fuel_type: t.fuel,
        transmission: t.trans,
        body_type: t.body,
        color: t.color,
        engine_power_hp: t.hp,
        engine_capacity_cc: t.cc,
        traction: t.body === 'SUV' && t.price > 2500000 ? '4x4 AWD' : 'Önden Çekiş',
        price: t.price,
        cost_price: t.cost,
        status,
        acquisition_type: acquisition,
        damage_status: damage.text,
        expertise_json: buildExpertiseJson(damage.text),
        engine_mechanic_status: mechanicStatuses[i % mechanicStatuses.length],
        mechanic_notes: 'Periyodik bakım ve alt takım kontrolleri Carvo servisinde yapılmıştır.',
        tramer_amount: damage.tramer,
        inspection_valid_until: `202${6 + (i % 3)}-0${1 + (i % 9)}-${10 + (i % 18)}`,
        cover_image_url: `${t.img}?auto=format&fit=crop&w=800&q=80`,
        images_json: JSON.stringify([
          `${t.img}?auto=format&fit=crop&w=800&q=80`,
          'https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=800&q=80',
          'https://images.unsplash.com/photo-1552519507-da3b142c6e3d?auto=format&fit=crop&w=800&q=80',
          'https://images.unsplash.com/photo-1617788138017-80ad40651399?auto=format&fit=crop&w=800&q=80',
          'https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80',
        ]),
        location_city: loc.city,
        location_district: loc.district,
        city_district: `${loc.city}/${loc.district}`,
        location_address: loc.address,
        location_lat: loc.lat,
        location_lng: loc.lng,
        latitude: loc.lat,
        longitude: loc.lng,
        stock_entry_date: stockEntryDate,
        deposit_amount: status === 'RESERVED' ? 50000 : 0,
        deposit_note: status === 'RESERVED' ? '50.000 ₺ kapora alındı, noter devri bekleniyor.' : null,
        sold_price: soldPrice,
        sold_at: soldAt,
        buyer_name: buyerName,
        buyer_phone: buyerPhone,
        payment_method: paymentMethod,
        remaining_balance: remainingBalance,
        notary_note: notaryNote,
        trade_in_vehicle_id: tradeInVehicleId,
        days_in_stock: daysInStock,
        consultant_id: consultant.id,
        approved_by: status === 'ACTIVE' || status === 'SOLD' ? defaultAdmin.id : null,
      },
    });

    // Gerçekçi Masraf Kalemleri ekle
    const expenseBatch: { category: string; amount: number; description: string }[] = [
      { category: 'EKSPERTIZ', amount: 4500, description: 'TSE Onaylı 13 Nokta Ekspertiz Raporu' },
    ];
    if (i % 2 === 0) {
      expenseBatch.push({ category: 'KUAFOR', amount: 6500, description: 'Detaylı iç/dış kuaför ve pasta cila' });
    }
    if (i % 3 === 0 || status === 'PREPARATION') {
      expenseBatch.push({ category: 'MEKANIK_BAKIM', amount: 14000, description: 'Yağ, filtre ve fren balata bakımı' });
    }

    await prisma.vehicleExpense.createMany({
      data: expenseBatch.map((exp) => ({
        vehicle_id: vehicle.id,
        category: exp.category,
        amount: exp.amount,
        description: exp.description,
        created_by: defaultAdmin.id,
      })),
    });

    if (status === 'SOLD' && soldPrice !== null) {
      const expTotal = expenseBatch.reduce((acc, x) => acc + x.amount, 0);
      const totalCostSnap = (t.cost || 0) + expTotal;
      await prisma.vehicleSale.create({
        data: {
          vehicle_id: vehicle.id,
          buyer_name: buyerName || 'Alıcı',
          buyer_phone: buyerPhone,
          final_sale_price: soldPrice,
          total_cost_snapshot: totalCostSnap,
          net_profit: soldPrice - totalCostSnap,
          payment_method: paymentMethod || 'CASH',
          remaining_balance: remainingBalance,
          trade_in_vehicle_id: tradeInVehicleId,
          sale_date: soldAt || new Date(),
          days_in_stock: daysInStock || 14,
          notary_note: notaryNote,
          closed_by: defaultAdmin.id,
        },
      });
    }

    createdVehicles.push(vehicle);
  }

  console.log(`Tam 100 adet araç (ekspertiz, lokasyon, masraf ve satış verileriyle) oluşturuldu.`);

  // 6. GENİŞ MÜŞTERİ PORTFÖYÜ (30 Müşteri)
  const customerNames = [
    'Mehmet Demir', 'Selin Kaya', 'Burak Öztürk', 'Ayşe Yılmaz', 'Tolga Çelik',
    'Fatma Şahin', 'Onur Koç', 'Ebru Arslan', 'Serkan Aydın', 'Derya Aksoy',
    'Hakan Yıldız', 'Gamze Güler', 'Volkan Doğan', 'Gizem Erdem', 'Oğuzhan Kurt',
    'Büşra Yavuz', 'Emirhan Tekin', 'Cansu Polat', 'Barış Özdemir', 'Tuğba Taş',
    'Alperen Bulut', 'Ece Güven', 'Yiğit Korkmaz', 'Zehra Aslan', 'Kaan Avcı',
    'Melis Karahan', 'Sinan Şimşek', 'Ezgi Yaman', 'Taylan Çetin', 'Nazlı Özer'
  ];

  const customerTypes = ['BUYER', 'SELLER', 'TRADE_IN', 'FLEET'];
  const leadStatuses = ['POTENTIAL', 'CREDIT_STAGE', 'NEGOTIATION', 'CLOSED'];

  const createdCustomers: any[] = [];

  for (let i = 0; i < customerNames.length; i++) {
    const name = customerNames[i];
    const consultant = consultants[i % consultants.length];
    const interestedVehicle = createdVehicles[i % createdVehicles.length];

    const customer = await prisma.customer.create({
      data: {
        full_name: name,
        tc_tax_no: `${10000000000 + i * 2948174 + 11}`,
        phone: `05${30 + (i % 10)}${1000000 + i * 14283}`,
        email: `${name.toLowerCase().replace(/[^a-z]/g, '')}@gmail.com`,
        customer_type: customerTypes[i % customerTypes.length],
        lead_status: leadStatuses[i % leadStatuses.length],
        interested_vehicle_id: interestedVehicle.id,
        budget_min: interestedVehicle.price * 0.85,
        budget_max: interestedVehicle.price * 1.05,
        notes: `${interestedVehicle.brand} ${interestedVehicle.series_model} için ilgileniyor. Ekspertiz ve takas incelemesi planlandı.`,
        consultant_id: consultant.id,
      },
    });

    createdCustomers.push(customer);
  }

  // Müşteri kullanıcı hesabı için de bir Customer kaydı oluştur
  const appCustomerRecord = await prisma.customer.create({
    data: {
      full_name: customerAccounts[0].full_name,
      tc_tax_no: '34567890123',
      phone: customerAccounts[0].phone || '05329876543',
      email: customerAccounts[0].email,
      customer_type: 'BUYER',
      lead_status: 'POTENTIAL',
      interested_vehicle_id: createdVehicles[0].id,
      budget_min: 1500000,
      budget_max: 2500000,
      notes: 'Mobil uygulama üzerinden kayıtlı müşteri.',
      consultant_id: consultants[0].id,
    },
  });

  console.log(`31 kayıtlı CRM müşterisi oluşturuldu.`);

  // 7. RANDEVULAR (18 Randevu — PENDING, CONFIRMED, SCHEDULED, COMPLETED)
  const appointmentTypes = ['TEST_DRIVE', 'APPRAISAL', 'DELIVERY', 'CONTRACT'];
  const hours = ['10:00', '11:30', '14:00', '15:30', '16:30'];

  for (let i = 0; i < 18; i++) {
    const cust = i < 3 ? appCustomerRecord : createdCustomers[i];
    const veh = createdVehicles[i];
    const cons = consultants[i % consultants.length];
    const day = 12 + (i % 15);
    const apptStatus = i < 5 ? 'PENDING' : i < 10 ? 'CONFIRMED' : i < 14 ? 'SCHEDULED' : 'COMPLETED';

    await prisma.appointment.create({
      data: {
        appointment_date: `2026-12-${String(day).padStart(2, '0')}`,
        appointment_time: hours[i % hours.length],
        type: appointmentTypes[i % appointmentTypes.length],
        status: apptStatus,
        vehicle_id: veh.id,
        customer_id: cust.id,
        consultant_id: cons.id,
        notes: `${cust.full_name} ile ${veh.brand} ${veh.series_model} randevusu.`,
      },
    });
  }

  console.log(`18 randevu (onay bekleyen & onaylı) oluşturuldu.`);

  // 8. SÖZLEŞMELER (8 Sözleşme)
  for (let i = 0; i < 8; i++) {
    const cust = createdCustomers[i];
    const veh = createdVehicles[i];
    const contractNo = `CRV-2026-K${String(1001 + i)}`;

    await prisma.contract.create({
      data: {
        contract_no: contractNo,
        contract_type: i % 2 === 0 ? 'SALE' : 'DEPOSIT',
        seller_name: 'Carvo Otomotiv A.Ş.',
        seller_tax_tc: '9870123456',
        buyer_name: cust.full_name,
        buyer_tc: cust.tc_tax_no || '28471928374',
        vehicle_id: veh.id,
        total_price: veh.price,
        payment_method: i % 3 === 0 ? 'CASH' : i % 3 === 1 ? 'EFT' : 'CREDIT',
        deposit_amount: i % 2 === 0 ? 0 : 50000,
        delivery_date: `2026-12-${18 + (i % 10)}`,
        status: 'SIGNED',
        pdf_url: `https://carvo.com/contracts/${contractNo}.pdf`,
      },
    });
  }

  // 9. FAVORİLER (Müşteri hesabı için)
  await prisma.favorite.createMany({
    data: [
      { user_id: customerAccounts[0].id, vehicle_id: createdVehicles[0].id },
      { user_id: customerAccounts[0].id, vehicle_id: createdVehicles[10].id },
      { user_id: customerAccounts[0].id, vehicle_id: createdVehicles[20].id },
    ],
  });

  // 10. BİLDİRİMLER
  await prisma.notification.createMany({
    data: [
      {
        target_role: 'ADMIN',
        title: '6 İlan Onayınızı Bekliyor',
        message: 'Satış danışmanlarının eklediği 6 yeni araç ilanı incelemenizi ve yayın onayınızı bekliyor.',
        category: 'APPROVAL',
        target_route: 'portfolio',
      },
      {
        target_role: 'ADMIN',
        title: '5 Yeni Müşteri Randevu Talebi',
        message: 'Test sürüşü ve ekspertiz için bekleyen randevu taleplerini danışmanlara atayabilirsiniz.',
        category: 'APPOINTMENT',
        target_route: 'manage_appointments',
      },
      {
        target_role: 'ADMIN',
        title: 'Aylık Satış Hedefi Güncellemesi',
        message: 'Bu ay 8 araç satışı kapatıldı. Güncel kâr analizini Portföy ekranından inceleyebilirsiniz.',
        category: 'SALE',
        target_route: 'portfolio',
      },
      {
        target_role: 'CONSULTANT',
        title: 'Yeni Test Sürüşü Ataması',
        message: 'Maslak Showroom için 2 yeni test sürüşü randevusu takviminize eklendi.',
        category: 'APPOINTMENT',
        target_route: 'reports',
      },
      {
        target_role: 'CUSTOMER',
        title: 'Carvo Showroom’a Hoş Geldiniz',
        message: 'Onaylı ve 13 nokta ekspertiz garantili 58 aktif aracı inceleyip test sürüşü randevusu alabilirsiniz.',
        category: 'SHOWROOM',
        target_route: 'portfolio',
      },
      {
        target_role: 'CUSTOMER',
        title: 'Randevu Talebiniz Alındı',
        message: 'Volkswagen Tiguan test sürüşü talebiniz yönetici onayına iletildi.',
        category: 'APPOINTMENT',
        target_route: 'reports',
      },
    ],
  });

  console.log('=== TÜM v2.0 VERİLERİ BAŞARIYLA YÜKLENDİ ===');
}

main()
  .catch((e) => {
    console.error('Seed hatası:', e);
    process.exit(1);
  })
  .finally(async () => {
    await prisma.$disconnect();
  });
