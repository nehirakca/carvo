import fs from 'fs';
import path from 'path';
import bcrypt from 'bcryptjs';
import crypto from 'crypto';
import prisma from '../prisma';
import { resolveDefaultVehicleCoordinates } from './portfolioHelpers';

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
  const n = raw.trim().toLowerCase();
  if (!n || n.includes('yok') || n.includes('hatasız') || n.includes('boyasız')) return null;
  if (n.includes('bagaj')) return 'Bagaj Kapağı';
  if (n.includes('kaput')) return 'Motor Kaputu';
  if (n.includes('tavan')) return 'Tavan';
  if (n.includes('ön tampon')) return 'Ön Tampon';
  if (n.includes('arka tampon')) return 'Arka Tampon';
  if (n.includes('sol ön çamurluk')) return 'Sol Ön Çamurluk';
  if (n.includes('sol ön kapı')) return 'Sol Ön Kapı';
  if (n.includes('sol arka kapı')) return 'Sol Arka Kapı';
  if (n.includes('sol arka çamurluk')) return 'Sol Arka Çamurluk';
  if (n.includes('sağ ön çamurluk')) return 'Sağ Ön Çamurluk';
  if (n.includes('sağ ön kapı')) return 'Sağ Ön Kapı';
  if (n.includes('sağ arka kapı')) return 'Sağ Arka Kapı';
  if (n.includes('sağ arka çamurluk')) return 'Sağ Arka Çamurluk';
  return null;
}

function buildExpertiseJson(degisenParca: string, boyaliParca: string, hasarOzeti: string): string {
  const map: Record<string, string> = {};
  for (const part of EXPERTISE_PARTS) map[part] = 'ORIJINAL';
  const paintCode = (hasarOzeti || '').toLowerCase().includes('lokal') ? 'LOKAL_BOYALI' : 'BOYALI';
  for (const t of (boyaliParca || '').split(',')) {
    const m = mapPartName(t);
    if (m) map[m] = paintCode;
  }
  for (const t of (degisenParca || '').split(',')) {
    const m = mapPartName(t);
    if (m) map[m] = 'DEGISEN';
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

/**
 * Bulut (Render + Supabase) ilk açılışında veritabanı boşsa demo kullanıcıları,
 * 58 adet gerçek carvo.json aracını, örnek müşterileri, randevuları ve sözleşmeleri
 * tek seferlik ve güvenli (idempotent) şekilde doldurur.
 */
export async function bootstrapCloudDatabaseIfEmpty(): Promise<void> {
  try {
    const existingUsers = await prisma.user.count();
    if (existingUsers > 0) {
      const existingVehicles = await prisma.vehicle.count();
      console.log(`✅ Veritabanı hazır (${existingUsers} kullanıcı, ${existingVehicles} araç).`);
      return;
    }

    console.log('🌱 Boş veritabanı algılandı — Carvo başlangıç verileri yükleniyor...');

    const [adminPassword, consultantPassword, customerPassword] = await Promise.all([
      bcrypt.hash('admin123', 10),
      bcrypt.hash('consultant123', 10),
      bcrypt.hash('customer123', 10),
    ]);

    const admins = await Promise.all([
      prisma.user.create({
        data: {
          full_name: 'Kerem Karahan',
          email: 'admin@carvo.com',
          phone: '05321112233',
          password_hash: adminPassword,
          role: 'ADMIN',
          branch_id: 'CRV-MERKEZ-01',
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
        },
      }),
    ]);

    const defaultAdmin = admins[0];

    const consultantSpecs = [
      { name: 'Ahmet Yılmaz', email: 'ahmet@carvo.com', phone: '05332223344', branch: 'CRV-MERKEZ-01' },
      { name: 'Can Demir', email: 'can.demir@carvo.com', phone: '05342224455', branch: 'CRV-MERKEZ-01' },
      { name: 'Zeynep Kaya', email: 'zeynep.kaya@carvo.com', phone: '05353335566', branch: 'CRV-MASLAK-02' },
      { name: 'Emre Şahin', email: 'emre.sahin@carvo.com', phone: '05364446677', branch: 'CRV-MASLAK-02' },
      { name: 'Burcu Yıldız', email: 'burcu.yildiz@carvo.com', phone: '05375557788', branch: 'CRV-KADIKOY-03' },
      { name: 'Seda Koç', email: 'seda.koc@carvo.com', phone: '05397779900', branch: 'CRV-ANKARA-04' },
      { name: 'Deniz Arda', email: 'deniz.arda@carvo.com', phone: '05319991122', branch: 'CRV-IZMIR-05' },
    ];

    const consultants = await Promise.all(
      consultantSpecs.map((c) =>
        prisma.user.create({
          data: {
            full_name: c.name,
            email: c.email,
            phone: c.phone,
            password_hash: consultantPassword,
            role: 'CONSULTANT',
            branch_id: c.branch,
          },
        })
      )
    );

    const customersUsers = await Promise.all([
      prisma.user.create({
        data: {
          full_name: 'Ahmet Kaya',
          email: 'musteri@carvo.com',
          phone: '05329876543',
          password_hash: customerPassword,
          role: 'CUSTOMER',
          branch_id: 'CRV-MASLAK-02',
        },
      }),
      prisma.user.create({
        data: {
          full_name: 'Selin Yılmaz',
          email: 'selin.musteri@carvo.com',
          phone: '05338765432',
          password_hash: customerPassword,
          role: 'CUSTOMER',
          branch_id: 'CRV-KADIKOY-03',
        },
      }),
    ]);

    // 58 gerçek aracı prisma/carvo.json dosyasından yükle
    const jsonCandidates = [
      path.join(process.cwd(), 'prisma', 'carvo.json'),
      path.join(__dirname, '..', '..', 'prisma', 'carvo.json'),
    ];
    const jsonPath = jsonCandidates.find((p) => fs.existsSync(p));
    const createdVehicles: any[] = [];

    if (jsonPath) {
      const rawVehicles: CarvoJsonVehicle[] = JSON.parse(fs.readFileSync(jsonPath, 'utf8'));
      for (let i = 0; i < rawVehicles.length; i++) {
        const car = rawVehicles[i];
        const plate = car.plaka.trim().toUpperCase();
        const vin = `CRV2026CARVO${String(i + 1).padStart(5, '0')}`;
        const seriesModel = buildSeriesModel(car.seri, car.model);
        const loc = resolveLocationFromPlate(plate);
        const coords = resolveDefaultVehicleCoordinates(null, null, loc.city, loc.district);
        const consultant = consultants[i % consultants.length];

        const parsedImages = (() => {
          try {
            const arr = JSON.parse(car.images_json);
            if (Array.isArray(arr) && arr.length > 0) return JSON.stringify(arr);
          } catch {}
          return JSON.stringify([car.cover_image_url]);
        })();

        // İlk 4 araçtan 2'sini SOLD, 1'ini RESERVED, 1'ini PENDING_APPROVAL yap ki rapor/analiz/onay dolu gelsin
        let status = 'ACTIVE';
        if (i === rawVehicles.length - 1) status = 'PENDING_APPROVAL';
        else if (i === rawVehicles.length - 2) status = 'RESERVED';
        else if (i === rawVehicles.length - 3 || i === rawVehicles.length - 4) status = 'SOLD';

        const price = Number(car.fiyat);
        const costPrice = Math.round(price * 0.91);
        const stockEntry = new Date(Date.now() - (10 + (i % 35)) * 86400000);

        const created = await prisma.vehicle.create({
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
            price,
            cost_price: costPrice,
            status,
            acquisition_type: i % 5 === 0 ? 'TRADE_IN' : 'OWN',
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
            location_lat: coords.latitude,
            location_lng: coords.longitude,
            latitude: coords.latitude,
            longitude: coords.longitude,
            stock_entry_date: stockEntry,
            deposit_amount: status === 'RESERVED' ? 50000 : 0,
            sold_price: status === 'SOLD' ? price : null,
            sold_at: status === 'SOLD' ? new Date(Date.now() - 3 * 86400000) : null,
            buyer_name: status === 'SOLD' ? 'Ahmet Kaya' : null,
            payment_method: status === 'SOLD' ? 'EFT' : null,
            days_in_stock: status === 'SOLD' ? 14 : null,
            consultant_id: consultant.id,
            approved_by: status === 'PENDING_APPROVAL' ? null : defaultAdmin.id,
          },
        });
        createdVehicles.push(created);

        if (status === 'SOLD') {
          await prisma.vehicleSale.create({
            data: {
              vehicle_id: created.id,
              buyer_name: 'Ahmet Kaya',
              buyer_phone: '05329876543',
              final_sale_price: price,
              total_cost_snapshot: costPrice,
              net_profit: price - costPrice,
              payment_method: 'CASH',
              days_in_stock: 14,
              closed_by: consultant.id,
            },
          });
        }
      }
    }

    // Örnek CRM müşterileri + Randevu + Sözleşme + Hoşgeldin mesajı
    const primaryVehicle = createdVehicles[0];
    const soldVehicle = createdVehicles.find((v) => v.status === 'SOLD') || primaryVehicle;

    const crmCustomer = await prisma.customer.create({
      data: {
        full_name: 'Ahmet Kaya',
        phone: '05329876543',
        email: 'musteri@carvo.com',
        customer_type: 'BUYER',
        lead_status: 'NEGOTIATION',
        interested_vehicle_id: primaryVehicle?.id || null,
        budget_min: 1200000,
        budget_max: 2400000,
        notes: 'Otomatik vites, düşük kilometreli araç arıyor.',
        consultant_id: consultants[0].id,
      },
    });

    await prisma.customer.create({
      data: {
        full_name: 'Selin Yılmaz',
        phone: '05338765432',
        email: 'selin.musteri@carvo.com',
        customer_type: 'TRADE_IN',
        lead_status: 'POTENTIAL',
        interested_vehicle_id: createdVehicles[1]?.id || null,
        budget_min: 1500000,
        budget_max: 3000000,
        notes: 'Mevcut aracını takasa verip SUV almak istiyor.',
        consultant_id: consultants[0].id,
        last_contact_at: new Date(Date.now() - 8 * 86400000),
      },
    });

    if (primaryVehicle) {
      const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
      await prisma.appointment.create({
        data: {
          appointment_date: tomorrow,
          appointment_time: '14:30',
          type: 'TEST_DRIVE',
          status: 'CONFIRMED',
          vehicle_id: primaryVehicle.id,
          customer_id: crmCustomer.id,
          consultant_id: consultants[0].id,
          notes: 'Carvo Maslak Showroom test sürüşü.',
        },
      });
    }

    if (soldVehicle) {
      await prisma.contract.create({
        data: {
          contract_no: 'CRV-2026-0001',
          contract_type: 'SALE',
          buyer_name: 'Ahmet Kaya',
          buyer_tc: '12345678901',
          vehicle_id: soldVehicle.id,
          total_price: soldVehicle.price,
          payment_method: 'EFT',
          deposit_amount: 50000,
          delivery_date: new Date().toISOString().slice(0, 10),
          status: 'SIGNED',
        },
      });
    }

    await prisma.directMessage.create({
      data: {
        id: crypto.randomUUID(),
        sender_id: consultants[0].id,
        receiver_id: customersUsers[0].id,
        vehicle_id: primaryVehicle?.id || null,
        content:
          'Merhaba! Carvo satış danışmanınız olarak beğendiğiniz araçlar, ekspertiz detayları ve test sürüşü hakkında size yardımcı olmaya hazırım.',
        is_read: 0,
        created_at: new Date().toISOString(),
      },
    });

    await prisma.notification.create({
      data: {
        target_role: 'ALL',
        title: 'Carvo Bulut Sistemi Aktif!',
        message: `${createdVehicles.length} ekspertizli araç vitrinde yayında.`,
        category: 'SHOWROOM',
      },
    });

    console.log(`🎉 Carvo başlangıç verileri yüklendi: ${admins.length + consultants.length + customersUsers.length} kullanıcı, ${createdVehicles.length} araç.`);
  } catch (err) {
    console.error('bootstrapCloudDatabaseIfEmpty hatası:', err);
  }
}
