import { PrismaClient } from '@prisma/client';
import bcrypt from 'bcryptjs';

const prisma = new PrismaClient();

async function main() {
  console.log('--- Carvo (ZAYN Otomotiv) Veritabanı Başlatılıyor (Seed) ---');

  // Temizlik
  await prisma.contract.deleteMany();
  await prisma.appointment.deleteMany();
  await prisma.customer.deleteMany();
  await prisma.valuationAiLog.deleteMany();
  await prisma.vehicle.deleteMany();
  await prisma.user.deleteMany();

  // 1. Kullanıcılar
  const adminPassword = await bcrypt.hash('admin123', 10);
  const consultantPassword = await bcrypt.hash('consultant123', 10);
  const customerPassword = await bcrypt.hash('customer123', 10);

  const admin = await prisma.user.create({
    data: {
      full_name: 'Yönetici (Admin)',
      email: 'admin@zaynotomotiv.com',
      phone: '05321112233',
      password_hash: adminPassword,
      role: 'ADMIN',
      branch_id: 'ZAYN-MERKEZ-01',
      avatar_url: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80',
    },
  });

  const consultant = await prisma.user.create({
    data: {
      full_name: 'Ahmet Yılmaz',
      email: 'ahmet@zaynotomotiv.com',
      phone: '05332223344',
      password_hash: consultantPassword,
      role: 'CONSULTANT',
      branch_id: 'ZAYN-MERKEZ-01',
      avatar_url: 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&w=200&q=80',
    },
  });

  const customerUser = await prisma.user.create({
    data: {
      full_name: 'Mehmet Demir',
      email: 'mehmet@example.com',
      phone: '05554443322',
      password_hash: customerPassword,
      role: 'CUSTOMER',
      avatar_url: 'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&w=200&q=80',
    },
  });

  console.log(`Kullanıcılar eklendi: Admin (${admin.email}), Danışman (${consultant.email}), Müşteri (${customerUser.email})`);

  // 2. Araçlar (3 Başlangıç Aracı)
  const v1 = await prisma.vehicle.create({
    data: {
      plate: '34 ABC 123',
      vin: 'WVGZZZ5NZLM123456',
      brand: 'Volkswagen',
      series_model: 'Tiguan 1.5 TSI Elegance',
      year: 2020,
      km: 48000,
      fuel_type: 'Benzin',
      transmission: 'Otomatik',
      body_type: 'SUV',
      color: 'Beyaz',
      price: 1780000,
      cost_price: 1650000,
      status: 'ACTIVE',
      acquisition_type: 'OWN',
      damage_status: 'Hatasız / Boyasız',
      tramer_amount: 0,
      inspection_valid_until: '2027-04-15',
      cover_image_url: 'https://images.unsplash.com/photo-1583121274602-3e2820c69888?auto=format&fit=crop&w=800&q=80',
      images_json: JSON.stringify([
        'https://images.unsplash.com/photo-1583121274602-3e2820c69888?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1552519507-da3b142c6e3d?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1617788138017-80ad40651399?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80',
      ]),
      consultant_id: consultant.id,
      approved_by: admin.id,
    },
  });

  const v2 = await prisma.vehicle.create({
    data: {
      plate: '35 XYZ 456',
      vin: 'VF3MCBHZHJS654321',
      brand: 'Peugeot',
      series_model: '3008 1.6 BlueHDi Allure',
      year: 2018,
      km: 89000,
      fuel_type: 'Dizel',
      transmission: 'Otomatik',
      body_type: 'SUV',
      color: 'Metalik Gri',
      price: 1450000,
      cost_price: 1320000,
      status: 'ACTIVE',
      acquisition_type: 'CONSIGNMENT',
      damage_status: 'Sağ Ön Çamurluk Boyalı',
      tramer_amount: 4500,
      inspection_valid_until: '2026-09-20',
      cover_image_url: 'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd?auto=format&fit=crop&w=800&q=80',
      images_json: JSON.stringify([
        'https://images.unsplash.com/photo-1542282088-72c9c27ed0cd?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1552519507-da3b142c6e3d?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1617788138017-80ad40651399?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80',
      ]),
      consultant_id: consultant.id,
      approved_by: admin.id,
    },
  });

  const v3 = await prisma.vehicle.create({
    data: {
      plate: '06 DEF 789',
      vin: 'VF1RFB00767891234',
      brand: 'Renault',
      series_model: 'Megane 1.3 TCe Joy',
      year: 2021,
      km: 35000,
      fuel_type: 'Benzin',
      transmission: 'Manuel',
      body_type: 'Sedan',
      color: 'Beyaz',
      price: 980000,
      cost_price: 890000,
      status: 'ACTIVE',
      acquisition_type: 'OWN',
      damage_status: 'Hatasız / Tramersiz',
      tramer_amount: 0,
      inspection_valid_until: '2027-11-05',
      cover_image_url: 'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb?auto=format&fit=crop&w=800&q=80',
      images_json: JSON.stringify([
        'https://images.unsplash.com/photo-1621007947382-bb3c3994e3fb?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1552519507-da3b142c6e3d?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1617788138017-80ad40651399?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80',
      ]),
      consultant_id: consultant.id,
      approved_by: admin.id,
    },
  });

  // Ekstra: 1 Onay Bekleyen Araç
  const v4 = await prisma.vehicle.create({
    data: {
      plate: '16 BUR 999',
      vin: 'WAUZZZF27NA012984',
      brand: 'Audi',
      series_model: 'A3 Sedan 35 TFSI Advanced',
      year: 2022,
      km: 26000,
      fuel_type: 'Benzin',
      transmission: 'Otomatik',
      body_type: 'Sedan',
      color: 'Siyah',
      price: 2150000,
      cost_price: 2000000,
      status: 'PENDING_APPROVAL',
      acquisition_type: 'TRADE_IN',
      damage_status: 'Sol Ön Çamurluk Lokal Boyalı',
      tramer_amount: 3200,
      inspection_valid_until: '2027-08-10',
      cover_image_url: 'https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a?auto=format&fit=crop&w=800&q=80',
      images_json: JSON.stringify([
        'https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a?auto=format&fit=crop&w=800&q=80',
        'https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=800&q=80',
      ]),
      consultant_id: consultant.id,
    },
  });

  console.log('Araçlar oluşturuldu: Tiguan, 3008, Megane, Audi A3 (Onay Bekliyor)');

  // 3. Müşteri Kayıtları
  const c1 = await prisma.customer.create({
    data: {
      full_name: 'Mehmet Demir',
      tc_tax_no: '28471928374',
      phone: '05554443322',
      email: 'mehmet@example.com',
      customer_type: 'BUYER',
      lead_status: 'POTENTIAL',
      interested_vehicle_id: v1.id,
      budget_min: 1600000,
      budget_max: 1800000,
      notes: 'Tiguan için nakit alıcı, ekspertiz randevusu istedi.',
      consultant_id: consultant.id,
    },
  });

  const c2 = await prisma.customer.create({
    data: {
      full_name: 'Selin Kaya',
      tc_tax_no: '49281746201',
      phone: '05443332211',
      email: 'selin.kaya@email.com',
      customer_type: 'BUYER',
      lead_status: 'CREDIT_STAGE',
      interested_vehicle_id: v2.id,
      budget_min: 1350000,
      budget_max: 1500000,
      notes: 'Peugeot 3008 için %40 taşıt kredisi başvurusu yaptı.',
      consultant_id: consultant.id,
    },
  });

  const c3 = await prisma.customer.create({
    data: {
      full_name: 'Burak Öztürk',
      tc_tax_no: '18273645192',
      phone: '05307778899',
      email: 'burak.ozturk@gmail.com',
      customer_type: 'TRADE_IN',
      lead_status: 'NEGOTIATION',
      interested_vehicle_id: v3.id,
      budget_min: 800000,
      budget_max: 1000000,
      notes: 'Eski Clio aracını takasa verip Megane almak istiyor.',
      consultant_id: consultant.id,
    },
  });

  console.log('Müşteriler eklendi: Mehmet Demir, Selin Kaya, Burak Öztürk');

  // 4. Randevu
  const app1 = await prisma.appointment.create({
    data: {
      appointment_date: '2026-11-25',
      appointment_time: '14:30',
      type: 'TEST_DRIVE',
      status: 'SCHEDULED',
      vehicle_id: v1.id,
      customer_id: c1.id,
      consultant_id: consultant.id,
      notes: 'Mehmet Bey ile Tiguan 1.5 TSI test sürüşü ve showroom ziyareti.',
    },
  });

  console.log(`Randevu oluşturuldu: ${app1.appointment_date} ${app1.appointment_time}`);

  // 5. Örnek Sözleşme
  const contract1 = await prisma.contract.create({
    data: {
      contract_no: 'ZAYN-2026-0001',
      contract_type: 'SALE',
      seller_name: 'ZAYN Otomotiv Tic. Ltd. Şti.',
      seller_tax_tc: '9870123456',
      buyer_name: 'Mehmet Demir',
      buyer_tc: '28471928374',
      vehicle_id: v1.id,
      total_price: 1780000,
      payment_method: 'EFT',
      deposit_amount: 50000,
      delivery_date: '2026-11-28',
      status: 'DRAFT',
      pdf_url: 'https://zaynotomotiv.com/contracts/ZAYN-2026-0001.pdf',
    },
  });

  console.log(`Örnek sözleşme oluşturuldu: ${contract1.contract_no}`);
  console.log('--- Başlangıç Verileri Başarıyla Yüklendi ---');
}

main()
  .catch((e) => {
    console.error(e);
    process.exit(1);
  })
  .finally(async () => {
    await prisma.$disconnect();
  });
