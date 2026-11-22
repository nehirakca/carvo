# Carvo (ZAYN Otomotiv) REST API Sunucusu

**ZAYN Otomotiv Tic. Ltd. Şti.** dijital otomotiv yönetim platformu backend omurgası.

- **Sorumlu Geliştirici 1 (Paket A):** Nazife Boharalı (2022280143)
- **Ekip Ortağı (Paket B):** Nehir Akca (2023280085)
- **Teknoloji Yığını:** Node.js, Express, TypeScript, Prisma ORM, SQLite / PostgreSQL, JWT, BCrypt, CORS

---

## 🚀 Başlatma Talimatları

```bash
# 1. Bağımlılıkları yükleyin
npm install

# 2. Prisma veritabanını oluşturun ve şemayı eşitleyin
npx prisma generate
npx prisma db push

# 3. Başlangıç verilerini (Admin, Danışman, Müşteri, Araçlar) yükleyin
npx prisma db seed # veya npx ts-node prisma/seed.ts

# 4. Geliştirme sunucusunu başlatın
npm run dev

# veya derleyip çalıştırın
npm run build
npm start
```

- **Yerel Port:** `http://localhost:3000`
- **Android Emülatör Köprüsü:** `http://10.0.2.2:3000`

---

## 📊 Ortak Veritabanı Tabloları (Prisma Şeması)

1. **`users`**: Yönetici (`ADMIN`), Satış Danışmanı (`CONSULTANT`), Müşteri (`CUSTOMER`)
2. **`vehicles`**: Merkezi araç portföyü, plaka, şasi no, km, fiyat, onay durumu (`PENDING_APPROVAL`, `ACTIVE`, `RESERVED`, `SOLD`)
3. **`customers`**: CRM müşteri kayıtları, ilgilenilen araç, bütçe ve talep takibi
4. **`appointments`**: Test sürüşü, ekspertiz, araç teslimatı ve sözleşme randevuları (çakışma kontrolü ile)
5. **`contracts`**: 4 adımlı dijital satış, konsinye ve kapora sözleşmeleri
6. **`valuations_ai_logs`**: Yapay zeka değerleme ve e-danışman kayıtları

---

## 📡 API Uç Noktaları Sözleşmesi

Tüm endpoint'ler `{ success: boolean, message: string, data: any }` standart yapısında yanıt döner.

### 1. Kimlik Doğrulama & Oturum (Auth)
- `POST /api/auth/login`: `{ email, password }` -> JWT token ve kullanıcı profili
- `GET /api/auth/me`: Bearer token ile oturum açan kullanıcı bilgisi

### 2. Araç Portföyü & Sorgulama (Vehicles & Lookup)
- `GET /api/vehicles`: Portföydeki araçları listeleme (filtreler: `q`, `status`, `brand`, `minPrice`, `maxPrice`)
- `POST /api/vehicles`: Yeni araç ekleme (Danışman eklerse `PENDING_APPROVAL`, Admin eklerse `ACTIVE`)
- `PATCH /api/vehicles/:id/approve`: Yönetici onayı (`ADMIN` rolü ile `ACTIVE` statüsüne geçirir)
- `GET /api/vehicles/lookup?plate=...&vin=...`: Plaka veya Şasi No ile Tramer, hasar, muayene, sigorta ve rehin sorgulama

### 3. Müşteri Yönetimi (CRM)
- `GET /api/customers`: Aktif müşterileri arama ve listeleme
- `POST /api/customers`: Yeni potansiyel alıcı/satıcı müşteri oluşturma
- `PATCH /api/customers/:id`: Müşteri aşama durumu güncelleme (`POTENTIAL`, `CREDIT_STAGE`, `NEGOTIATION`, `CLOSED`)

### 4. Randevu Planlama (Appointments)
- `GET /api/appointments`: Danışman ve tarihe göre randevuları listeleme
- `POST /api/appointments`: Yeni randevu oluşturma (aynı danışman & saat çakışması önlenir)

### 5. Sözleşme Yönetimi (Contracts)
- `GET /api/contracts`: Sözleşmeleri listeleme
- `GET /api/contracts/:id`: Sözleşme detayını getirme
- `POST /api/contracts`: 4 adımlı resmi satış sözleşmesi oluşturma (11 haneli T.C. doğrulaması, kapora ve araç statü güncellemesi)

### 6. Geliştirici 2 Modüler Router Stubs (Paket B)
- `POST /api/valuations/calculate`: Yapay zeka destekli piyasa değerleme
- `POST /api/loans/simulate`: Taşıt kredisi taksit ve faiz simülatörü
- `POST /api/ai/advisor-chat`: e-Danışman AI sohbet asistanı
- `GET /api/analytics/sales`: Satış ve ciro analitikleri
- `GET /api/analytics/market`: İkinci el otomotiv piyasa endeksleri
- `GET /api/archive`: Arşivlenmiş araç ve sözleşmeler
