# Carvo (ZAYN Otomotiv) — Dijital Otomotiv Yönetimi Mobil Uygulaması

> **Proje Kodu:** `com.example.carvo` (Android Native Kotlin Jetpack Compose & Node.js/Express/TypeScript/Prisma REST API)  
> **Sorumlu Geliştirici 1 (Paket A):** Nazife Boharalı (2022280143)  
> **Ekip Ortağı (Paket B):** Nehir Akca (2023280085)  

---

## 🏛️ Mimari ve Proje Yapısı

Bu proje **Backend-First** stratejisiyle geliştirilmiştir. Kök dizinde:
- `/backend`: Node.js + Express + TypeScript + Prisma ORM (SQLite / PostgreSQL) REST API omurgası.
- `/app`: Android Kotlin (Jetpack Compose, Material 3, Navigation Compose, Retrofit 2 + OkHttp + Gson, Coil, MVVM) native mobil uygulaması.

```text
├── backend/
│   ├── prisma/
│   │   ├── schema.prisma          # 6 Ortak Tablo (User, Vehicle, Customer, Appointment, Contract, ValuationAiLog)
│   │   ├── seed.ts                # ZAYN Otomotiv başlangıç verileri (Admin, Danışman, Müşteri, 4 Araç)
│   │   └── dev.db                 # SQLite veritabanı dosyası
│   ├── src/
│   │   ├── middleware/auth.ts     # JWT ve Rol Bazlı Yetkilendirme (RBAC)
│   │   ├── routes/
│   │   │   ├── auth.routes.ts         # POST /api/auth/login, GET /api/auth/me
│   │   │   ├── vehicles.routes.ts     # GET/POST /api/vehicles, PATCH /:id/approve, GET /lookup
│   │   │   ├── customers.routes.ts    # GET/POST /api/customers, PATCH /:id
│   │   │   ├── appointments.routes.ts # GET/POST /api/appointments (Çakışma kontrolü ile)
│   │   │   ├── contracts.routes.ts    # GET/POST /api/contracts (11 haneli T.C. doğrulamalı)
│   │   │   └── dev2_stubs.routes.ts   # Geliştirici 2 modülleri için hazır router stubs
│   │   ├── utils/response.ts      # Standart { success, message, data } yanıt formatı
│   │   ├── prisma.ts              # PrismaClient singleton
│   │   └── index.ts               # Sunucu başlatıcı ve CORS ayarları
│   └── package.json
└── app/
    ├── src/main/
    │   ├── AndroidManifest.xml    # İnternet izni ve usesCleartextTraffic ayarı
    │   └── java/com/example/carvo/
    │       ├── data/
    │       │   ├── api/CarvoApi.kt        # Retrofit API arayüzleri
    │       │   ├── api/RetrofitClient.kt  # 10.0.2.2:3000 emülatör istemcisi & OkHttp
    │       │   └── model/Models.kt        # Ortak data class'lar & ApiResponse<T>
    │       ├── ui/
    │       │   ├── navigation/NavGraph.kt # 13 ekranlı Compose NavHost
    │       │   ├── theme/                 # Koyu Lacivert (#1B263B) ve Altın (#C59B27) Teması
    │       │   ├── viewmodel/CarvoViewModel.kt
    │       │   └── screens/
    │       │       ├── HomeScreen.kt              # Showroom header, platformlar, 12 modül
    │       │       ├── PortfolioScreen.kt         # Araç portföyü, filtreler, admin onayla
    │       │       ├── AddListingScreen.kt        # 4 Adımlı İlan Gir Stepper'ı
    │       │       ├── VehicleLookupScreen.kt     # TR plakalı Tramer & TÜVTÜRK sorgu ekranı
    │       │       ├── CustomersScreen.kt         # CRM müşteri kartları, Telefon & WhatsApp
    │       │       ├── CreateAppointmentScreen.kt # Çakışmasız Randevu Planlama
    │       │       ├── CreateContractScreen.kt    # 4 Adımlı Sözleşme Stepper'ı & PDF
    │       │       └── Dev2PlaceholderScreens.kt  # Geliştirici 2 entegrasyon ekranları
    │       └── MainActivity.kt
    └── build.gradle.kts
```

---

## 🎨 Görsel Kimlik & Renk Paleti

- **Ana Marka Rengi:** Koyu Lacivert (`#1B263B` / `0xFF1B263B`)
- **Vurgu & İkon Rengi:** Altın (`#C59B27` / `0xFFC59B27`)
- **Kart Zemini:** Beyaz (`#FFFFFF`)
- **Sayfa Zemini:** Açık Gri (`#F4F6F9`)
- **Başarı Rengi:** Yeşil (`#16A34A`)
- **Uyarı & Kapora:** Turuncu (`#EA580C`)
- **Onay Bekliyor:** Kehribar Sarı (`#D97706`)

---

## ⚡ Çalıştırma

### Backend REST API'sini Başlatma
```bash
cd backend
npm install
npx prisma generate
npx prisma db push
npx ts-node prisma/seed.ts
npm start
```
Sunucu `http://localhost:3000` (Android emülatörde `http://10.0.2.2:3000`) üzerinde aktif olacaktır.

### Android Uygulamasını Derleme ve Başlatma
Android Studio üzerinden projeyi açıp emülatörde çalıştırabilir veya terminalden:
```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
./gradlew assembleDebug
```
Üretilen APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## 👥 Ekip Görev Dağılımı

| Modül / Ekran | Sorumlu Geliştirici | REST API & Android Karşılığı |
|---|---|---|
| **Veritabanı & Sunucu Çekirdeği** | Nazife Boharalı (Geliştirici 1) | Prisma Şeması (6 Tablo), Express TS, Seed |
| **Auth & RBAC** | Nazife Boharalı (Geliştirici 1) | `POST /api/auth/login`, `GET /api/auth/me` |
| **Ana Dashboard & Navigasyon** | Nazife Boharalı (Geliştirici 1) | `HomeScreen.kt` (5 Sekmeli Alt Bar, 12 Hızlı Buton) |
| **Araç Portföyüm** | Nazife Boharalı (Geliştirici 1) | `GET /api/vehicles`, `PATCH /approve` -> `PortfolioScreen.kt` |
| **4 Adımlı İlan Gir** | Nazife Boharalı (Geliştirici 1) | `POST /api/vehicles` -> `AddListingScreen.kt` |
| **Araç Sorgulama (Tramer & Muayene)** | Nazife Boharalı (Geliştirici 1) | `GET /api/vehicles/lookup` -> `VehicleLookupScreen.kt` |
| **Müşterilerim CRM** | Nazife Boharalı (Geliştirici 1) | `GET/POST /api/customers` -> `CustomersScreen.kt` |
| **Randevu Oluştur** | Nazife Boharalı (Geliştirici 1) | `GET/POST /api/appointments` -> `CreateAppointmentScreen.kt` |
| **4 Adımlı Sözleşme Hazırla** | Nazife Boharalı (Geliştirici 1) | `GET/POST /api/contracts` -> `CreateContractScreen.kt` |
| **Değerleme & Kredi Hesapla** | Nehir Akca (Geliştirici 2) | `/api/valuations`, `/api/loans` (Router stubs hazır) |
| **Piyasa & Satış Analizi** | Nehir Akca (Geliştirici 2) | `/api/analytics/sales`, `/api/analytics/market` |
| **Arşiv & AI e-Danışman** | Nehir Akca (Geliştirici 2) | `/api/archive`, `/api/ai/advisor-chat` |
