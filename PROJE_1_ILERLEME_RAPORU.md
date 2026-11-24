<div align="center">

# T.C.
# DOKUZ EYLÜL ÜNİVERSİTESİ
### FEN FAKÜLTESİ
### BİLGİSAYAR BİLİMLERİ BÖLÜMÜ

<br/>

<img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/carvo_logo_brand.jpg" width="360" style="border-radius: 8px; margin: 15px 0;" />

<br/>

# CARVO — DİJİTAL OTOMOTİV YÖNETİMİ MOBİL UYGULAMASI
### Premium Araç Portföyü, CRM, Randevu ve Sözleşme Yönetim Ekosistemi

<br/>

## 1. İLERLEME RAPORU
**(PROJECT PROGRESS REPORT #1)**

<br/>

| **Akademik Bilgi** | **Detay** |
| :--- | :--- |
| **Üniversite** | Dokuz Eylül Üniversitesi |
| **Fakülte** | Fen Fakültesi |
| **Bölüm** | Bilgisayar Bilimleri Bölümü |
| **Dersin Adı** | Mobil Uygulama Geliştirme |
| **Eğitim-Öğretim Yılı / Dönemi** | 2024 – 2025 Eğitim-Öğretim Yılı, Güz Dönemi |
| **Dersi Veren Öğretim Üyesi** | **Prof. Dr. Efendi NASİBOĞLU** |
| **Proje Paketi** | Paket A (Backend Çekirdek + Android Temel Modüller) & Paket B Entegrasyonu |
| **Teslim Tarihi** | 24 Kasım 2024 |

<br/>

### PROJE EKİP ÜYELERİ

| Öğrenci No | Adı Soyadı | Projedeki Rolü / Sorumluluk Alanı | Katkı Oranı |
| :---: | :---: | :---: | :---: |
| **2022280143** | **Nazife Boharalı** | **Geliştirici 1 (Paket A Sorumlusu):** Backend Mimari, Prisma DB, REST API, Auth/RBAC, Portföy, Detaylı Araç İnceleme, Randevu Çakışma Kontrolü, Sözleşme & PDF | %50 |
| **2023280085** | **Nehir Akca** | **Geliştirici 2 (Paket B Sorumlusu):** Yapay Zeka Araç Değerleme, Kredi Simülasyonu, Piyasa & Satış Analitiği, e-Danışman AI Asistanı | %50 |

<br/>

---
**İzmir, 2024**
</div>

<div style="page-break-after: always;"></div>

# İÇİNDEKİLER

1. [YÖNETİCİ ÖZETİ (EXECUTIVE SUMMARY)](#1-yönetici-özeti-executive-summary)
2. [PROJE TANIMI, AMACI VE PROBLEM SAHASI](#2-proje-tanimi-amaci-ve-problem-sahasi)
3. [SİSTEM MİMARİSİ VE TEKNOLOJİ YIĞINI](#3-sistem-mimarisi-ve-teknoloji-yiğini)
   - 3.1. [Genel Sistem Mimarisi](#31-genel-sistem-mimarisi)
   - 3.2. [Kullanılan Teknolojiler ve Kütüphaneler](#32-kullanilan-teknolojiler-ve-kütüphaneler)
   - 3.3. [Backend-First ve Clean Architecture Yaklaşımı](#33-backend-first-ve-clean-architecture-yaklaşimi)
4. [VERİTABANI VE İLİŞKİSEL VERİ MODELİ](#4-veritabani-ve-ilişkisel-veri-modeli)
   - 4.1. [Entity-Relationship (ER) Diyagramı](#41-entity-relationship-er-diyagrami)
   - 4.2. [Prisma ORM Tablo ve Alan Tanımları](#42-prisma-orm-tablo-ve-alan-tanimlari)
   - 4.3. [Kapsamlı Test ve Başlangıç Verileri (Seed Veritabanı)](#43-kapsamli-test-ve-başlangiç-verileri-seed-veritabani)
5. [BACKEND REST API OMURGASI VE GÜVENLİK (RBAC)](#5-backend-rest-api-omurgasi-ve-güvenlik-rbac)
   - 5.1. [Kimlik Doğrulama ve Rol Bazlı Yetkilendirme (JWT & RBAC)](#51-kimlik-doğrulama-ve-rol-bazli-yetkilendirme-jwt--rbac)
   - 5.2. [REST API Uç Noktaları Tablosu](#52-rest-api-uç-noktalari-tablosu)
6. [GELİŞTİRİLEN MODÜLLER VE FONKSİYONEL DETAYLAR](#6-geliştirilen-modüller-ve-fonksiyonel-detaylar)
   - 6.1. [Açılış Animasyonu (Splash Screen) ve Kurumsal Kimlik](#61-açiliş-animasyonu-splash-screen-ve-kurumsal-kimlik)
   - 6.2. [Kullanıcı Girişi ve Yeni Hesap Ekleme (Auth & Register)](#62-kullanici-girişi-ve-yeni-hesap-ekleme-auth--register)
   - 6.3. [Ana Dashboard (Home Screen) ve Hızlı İşlemler Matrisi](#63-ana-dashboard-home-screen-ve-hizli-işlemler-matrisi)
   - 6.4. [Araç Portföyü ve Dinamik Filtreleme (Portfolio Screen)](#64-araç-portföyü-ve-dinamik-filtreleme-portfolio-screen)
   - 6.5. [Kapsamlı Araç Detay ve 10 Nokta Ekspertiz Ekranı (Vehicle Detail Screen)](#65-kapsamli-araç-detay-ve-10-nokta-ekspertiz-ekrani-vehicle-detail-screen)
   - 6.6. [Danışman Seçimli & Çakışma Korumalı Randevu Takvimi (Create Appointment)](#66-danişman-seçimli--çakişma-korumali-randevu-takvimi-create-appointment)
   - 6.7. [4 Adımlı Yeni Araç İlan Girişi Sihirbazı (Add Listing Wizard)](#67-4-adimli-yeni-araç-ilan-girişi-sihirbazi-add-listing-wizard)
   - 6.8. [Plaka ve Şasi No ile Araç & Tramer Sorgulama (Vehicle Lookup - SBM Simülasyonu)](#68-plaka-ve-şasi-no-ile-araç--tramer-sorgulama-vehicle-lookup---sbm-simülasyonu)
   - 6.9. [Müşterilerim CRM Yönetim Paneli (Customers CRM)](#69-müşterilerim-crm-yönetim-paneli-customers-crm)
   - 6.10. [4 Adımlı Satış Sözleşmesi Hazırlama ve Yerel PDF Üretimi (Contract Management)](#610-4-adimli-satiş-sözleşmesi-hazirlama-ve-yerel-pdf-üretimi-contract-management)
   - 6.11. [Geliştirici 2 (Paket B) Modül Entegrasyon Altyapısı](#611-geliştirici-2-paket-b-modül-entegrasyon-altyapisi)
7. [GERÇEK EKRAN GÖRÜNTÜLERİ VE ARAYÜZ ANALİZİ (SAYFA DÜZENİ VE OPTİMİZASYON)](#7-gerçek-ekran-görüntüleri-ve-arayüz-analizi-sayfa-düzeni-ve-optimizasyon)
8. [GÖREV DAĞILIMI VE 1. DÖNEM TAMAMLANMA TABLOSU](#8-görev-dağilimi-ve-1-dönem-tamamlanma-tablosu)
9. [KARŞILAŞILAN MÜHENDİSLİK PROBLEMLERİ VE ÇÖZÜMLERİ](#9-karşilaşilan-mühendislik-problemleri-ve-çözümleri)
10. [2. AŞAMA (SONRAKİ ADIMLAR) HEDEFLERİ](#10-2-aşama-sonraki-adimlar-hedefleri)

---

# 1. YÖNETİCİ ÖZETİ (EXECUTIVE SUMMARY)

**Carvo**, lüks ve kurumsal ikinci el otomotiv pazarında galeri yöneticileri, yetkili satış danışmanları ve alıcı müşteriler arasındaki operasyonel süreçleri dijitalleştiren, uçtan uca native bir Android mobil uygulaması ve REST API platformudur. 

Dokuz Eylül Üniversitesi Fen Fakültesi Bilgisayar Bilimleri Bölümü bünyesinde yürütülen bu bitirme/proje çalışmasında, geleneksel otomotiv satış süreçlerinde karşılaşılan veri dağınıklığı, ekspertiz şeffaflığı eksikliği, satış danışmanlarının test sürüşü randevularındaki saat çakışmaları ve sözleşmelerin el ile tanzimi sırasında yaşanan zaman kayıpları hedeflenmiştir.

Projede **Backend-First** geliştirme metodolojisi benimsenmiş; önce ilişkisel veritabanı şeması ve güçlü bir REST API omurgası kurulmuş, ardından Android tarafında **Kotlin** ve **Jetpack Compose** (Material Design 3) teknolojileri kullanılarak modern, yüksek performanslı ve reaktif bir arayüz inşa edilmiştir.

Bu 1. İlerleme Raporu kapsamında, projenin **Paket A** (Geliştirici 1 - Nazife Boharalı) kapsamındaki tüm çekirdek backend servisleri, 6 ilişkisel veritabanı tablosu, 100 araçlık genişletilmiş veri havuzu, JWT/RBAC yetkilendirme sistemi ve Android istemcisindeki tüm temel fonksiyonel ekranlar eksiksiz olarak tamamlanmış, derlenmiş ve test edilmiştir.

---

# 2. PROJE TANIMI, AMACI VE PROBLEM SAHASI

### Problem Tanımı
1. **Veri Dağınıklığı:** Araç ilanları farklı platformlarda dağılmakta; galeri stoğu, müşteri talepleri ve finansal veriler tek bir merkezden izlenememektedir.
2. **Ekspertiz ve Güven Sorunu:** Araçların hasar durumu, değişen/boyalı parça bilgisi ve tramer tutarları müşterilere dağınık sunulmakta, bu durum güven kaybına yol açmaktadır.
3. **Randevu Çakışmaları:** Satış danışmanlarının randevu takvimleri senkronize olmadığı için aynı gün ve saatte birden fazla müşteriye test sürüşü veya sözleşme randevusu verilebilmektedir.
4. **Resmi Evrak Bürokrasi:** Satış sözleşmelerinin manuel düzenlenmesi zaman almakta, T.C. kimlik doğrulama hataları ve mobil ortamda resmi PDF sözleşmesi üretememe sorunları yaşanmaktadır.

### Projenin Amaç ve Hedefleri
- **Tek Merkezden Yönetim:** 100+ araçlık dinamik portföyü tüm teknik özellikleri, ekspertiz detayları ve fotoğraflarıyla tek bir panelde toplamak.
- **Akıllı Randevu & Çakışma Önleme Motoru:** Danışman bazlı takvim kontrolü yaparak, dolu saatlerin seçilmesini müşteri tarafında otomatik olarak engelleyen mekanizmayı devreye almak.
- **Hukuki Geçerliliği Olan PDF Sözleşme Üretimi:** Android cihaz üzerinde harici internet bağımlılığı olmadan, 11 haneli T.C. kimlik algoritma doğrulamalı resmi araç satış ve kapora sözleşmesi üretmek ve cihazda depolamak.
- **Rol Bazlı Kullanıcı Deneyimi:** Yönetici (ADMIN), Satış Danışmanı (CONSULTANT) ve Müşteri (CUSTOMER) rollerine göre ayrıştırılmış yetki sınırları tanımlamak.

---

# 3. SİSTEM MİMARİSİ VE TEKNOLOJİ YIĞINI

## 3.1. Genel Sistem Mimarisi

Carvo projesi, istemci (Client-side) ve sunucu (Server-side) katmanlarının birbirinden bağımsız çalışabildiği, REST mimarisi prensiplerine tam uyumlu bir dağıtık mimari üzerinde tasarlanmıştır.

```mermaid
graph TD
    subgraph "ANDROID CLIENT (KOTLIN & JETPACK COMPOSE)"
        UI["Jetpack Compose UI (Material 3)"]
        VM["CarvoViewModel (StateFlow & Coroutines)"]
        Repo["Retrofit 2 & OkHttp 3 API Client"]
        PDF["ContractPdfHelper (Native Android Graphics PDF)"]
        UI --> VM
        VM --> Repo
        VM --> PDF
    end

    subgraph "REST API SERVER (NODE.JS + EXPRESS + TYPESCRIPT)"
        Router["Express Router & Middleware"]
        AuthMid["JWT & RBAC (Role-Based Access Control)"]
        Controller["Business Logic & Conflict Engines"]
        Prisma["Prisma ORM Client 5.22"]
        Router --> AuthMid
        AuthMid --> Controller
        Controller --> Prisma
    end

    subgraph "DATABASE LAYER"
        DB[("Relational Database (SQLite / PostgreSQL)")]
        Prisma --> DB
    end

    Repo -- "HTTP/JSON (Port: 3000 / 10.0.2.2)" --> Router
```

## 3.2. Kullanılan Teknolojiler ve Kütüphaneler

| Katman | Teknoloji / Kütüphane | Sürüm | Kullanım Amacı |
| :--- | :--- | :---: | :--- |
| **Mobil Dil** | Kotlin | `2.0.21` | Modern, tip güvenli, asenkron Android programlama |
| **Arayüz (UI)** | Jetpack Compose & Material 3 | `1.7.5` | Bildirimsel (Declarative) modern arayüz bileşenleri |
| **Navigasyon** | Navigation Compose | `2.8.3` | Ekranlar arası tip güvenli rota ve argüman transferi |
| **Ağ İstemcisi** | Retrofit 2 + OkHttp 3 | `2.11.0` | REST API tüketimi, JSON seri/deserializasyon |
| **Görsel Yükleme** | Coil Compose | `2.7.0` | Asenkron görsel önbellekleme ve render |
| **PDF Motoru** | `android.graphics.pdf.PdfDocument` | Native | Cihaz üzerinde internet olmadan resmi A4 PDF üretimi |
| **Dosya Paylaşımı** | Android FileProvider | AndroidX | `content://` URI ile güvenli PDF açma ve paylaşma |
| **Sunucu Çatısı** | Node.js & Express.js | `4.21.1` | Yüksek eşzamanlı REST API mikroservis sunucusu |
| **Sunucu Dili** | TypeScript | `5.6.3` | Tip güvenli backend kodlama |
| **ORM Katmanı** | Prisma ORM | `5.22.0` | Şema modelleme, migration ve tip güvenli DB sorguları |
| **Kimlik & Şifreleme** | JSON Web Token (JWT) & Bcrypt | `9.0.2` | Güvenli oturum açma ve parola hashleme |

## 3.3. Backend-First ve Clean Architecture Yaklaşımı
Projede **MVVM (Model - View - ViewModel)** tasarım deseni uygulanmıştır:
- **Model:** Backend ile paylaşılan veri transfer nesneleri (`Models.kt`).
- **View:** Yalnızca UI çiziminden ve kullanıcı etkileşiminden sorumlu Composable fonksiyonlar (`HomeScreen`, `PortfolioScreen`, `VehicleDetailScreen`, `CreateAppointmentScreen`, `AuthScreen`, `CreateContractScreen`).
- **ViewModel:** İş mantığını yöneten, Compose ekranlarına yaşam döngüsüne duyarlı `StateFlow` akışları sağlayan `CarvoViewModel`.

---

# 4. VERİTABANI VE İLİŞKİSEL VERİ MODELİ

## 4.1. Entity-Relationship (ER) Diyagramı

```mermaid
erDiagram
    USERS ||--o{ VEHICLES : "ekler/danismanlik_yapar"
    USERS ||--o{ APPOINTMENTS : "randevu_alır/verir"
    USERS ||--o{ CONTRACTS : "duzenler"
    CUSTOMERS ||--o{ APPOINTMENTS : "randevuya_katilir"
    CUSTOMERS ||--o{ CONTRACTS : "sozlesme_imzalar"
    VEHICLES ||--o{ APPOINTMENTS : "randevuya_konudur"
    VEHICLES ||--o{ CONTRACTS : "satisa_konudur"
    VEHICLES ||--o{ VALUATIONS_AI_LOGS : "degerleme_yapilir"

    USERS {
        string id PK
        string email UK
        string password_hash
        string full_name
        string phone
        string role "ADMIN | CONSULTANT | CUSTOMER"
        string branch_id
        string avatar_url
    }

    VEHICLES {
        string id PK
        string plate UK
        string vin UK
        string brand
        string series_model
        int year
        int km
        string fuel_type
        string transmission
        string body_type
        string color
        float price
        string status "ACTIVE | RESERVED | PENDING_APPROVAL | SOLD"
        string damage_status
        float tramer_amount
        string inspection_valid_until
        string consultant_id FK
    }

    CUSTOMERS {
        string id PK
        string full_name
        string phone UK
        string email
        string lead_status "HOT | WARM | COLD"
        string notes
    }

    APPOINTMENTS {
        string id PK
        string appointment_date
        string appointment_time
        string type "TEST_DRIVE | APPRAISAL | DELIVERY | CONTRACT"
        string status "SCHEDULED | COMPLETED | CANCELLED"
        string vehicle_id FK
        string customer_id FK
        string consultant_id FK
    }

    CONTRACTS {
        string id PK
        string contract_no UK
        string tc_kimlik
        string buyer_name
        float sale_price
        float deposit_amount
        string payment_method
        string status "DRAFT | SIGNED | COMPLETED"
        string vehicle_id FK
        string customer_id FK
    }

    VALUATIONS_AI_LOGS {
        string id PK
        float calculated_min_price
        float calculated_max_price
        float confidence_score
        string vehicle_id FK
    }
```

## 4.2. Prisma ORM Tablo ve Alan Tanımları
Veritabanı şeması `backend/prisma/schema.prisma` dosyasında modellenmiş olup şu 6 temel varlığı barındırır:
1. **users:** Sistemdeki yöneticiler, satış danışmanları ve müşterilerin hesap bilgileri ve rolleri.
2. **vehicles:** 100 adet araçlık kurumsal portföy, teknik özellikler, fiyat, durum ve ekspertiz hasar kayıtları.
3. **customers:** CRM müşteri kayıtları, iletişim detayları, potansiyel müşteri (Lead) statüleri.
4. **appointments:** Showroom, test sürüşü ve ekspertiz randevuları; tarih, saat, danışman ve araç ilişkileri.
5. **contracts:** Noter ve satış sözleşmeleri; 11 haneli T.C. kimlik, satış ve kapora bedelleri.
6. **valuations_ai_logs:** Yapay zeka modülü için tahmin ve ekspertiz değerleme log kayıtları.

## 4.3. Kapsamlı Test ve Başlangıç Verileri (Seed Veritabanı)
Geliştirme ve test süreçleri için `backend/prisma/seed.ts` dosyası ile şu gerçekçi veriler sisteme yüklenmiştir:
- **100 Adet Premium Araç:** 18 farklı marka (Porsche, Mercedes-Benz, BMW, Audi, Land Rover, Volvo, Volkswagen, Tesla, Ferrari, Maserati vb.) kapsayan, gerçekçi plaka, kilometre, yakıt, vites, tramer ve kaporta durumları.
- **4 Yönetici (ADMIN):** Başta Proje Sorumlusu Nazife Boharalı (Genel Müdür) olmak üzere üst yönetim hesapları.
- **10 Satış Danışmanı (CONSULTANT):** Ahmet Yılmaz, Burcu Yıldız, Can Demir, Deniz Arda vb. farklı şubelerde (Maslak, Kadıköy, Merkez, Ankara, İzmir) görevli uzman danışmanlar.
- **30 Kurumsal CRM Müşterisi:** Farklı Lead statülerine (HOT, WARM, COLD) sahip zengin müşteri portföyü.
- **16 Aktif Randevu ve 8 Satış Sözleşmesi:** Test sürüşü, ekspertiz ve teslimat aşamasında randevu verileri.

---

# 5. BACKEND REST API OMURGASI VE GÜVENLİK (RBAC)

## 5.1. Kimlik Doğrulama ve Rol Bazlı Yetkilendirme (JWT & RBAC)
Sistemde Bearer Token tabanlı **JSON Web Token (JWT)** mekanizması kullanılmıştır:
- Kullanıcı şifreleri veritabanında asla açık tutulmaz; **Bcrypt (salt: 10)** ile hashlenir.
- Oturum açıldığında üretilen JWT token'ı Android tarafında `RetrofitClient.authToken` üzerinde saklanır ve `Authorization: Bearer <TOKEN>` başlığıyla iletilir.
- **RBAC Yetki Kuralları:**
  - `ADMIN`: Yeni araç onaylama (`PATCH /api/vehicles/:id/approve`), tüm danışmanların randevularını yönetme, sözleşme onaylama yetkisine sahiptir.
  - `CONSULTANT`: Yeni araç ilanı girme, kendi randevularını görüntüleme, müşteri CRM kayıtlarını güncelleme yetkisine sahiptir.
  - `CUSTOMER`: Araç portföyünü inceleme, sorgulama yapma ve uygun saatlere randevu oluşturma yetkisine sahiptir.

## 5.2. REST API Uç Noktaları Tablosu

| Metot | Uç Nokta (Endpoint) | Yetki Seviyesi | Açıklama ve İş Mantığı |
| :---: | :--- | :---: | :--- |
| `POST` | `/api/auth/login` | Public | E-posta ve şifre ile JWT token ve kullanıcı profili üretir. |
| `POST` | `/api/auth/register` | Public | Yeni danışman, müşteri veya yönetici hesabı oluşturur. |
| `GET` | `/api/auth/me` | Authenticated | Token sahibi aktif kullanıcının yetki ve profil bilgilerini döner. |
| `GET` | `/api/auth/consultants` | Public | Randevu ve atamalar için aktif satış danışmanlarını listeler. |
| `GET` | `/api/vehicles` | Public | Portföydeki araçları arama (`q`) ve durum (`status`) filtresiyle döner. |
| `POST` | `/api/vehicles` | Consultant / Admin | 4 adımlı form ile yeni araç ilanı oluşturur (Varsayılan: `PENDING_APPROVAL`). |
| `PATCH`| `/api/vehicles/:id/approve` | **Admin Only** | Onay bekleyen ilanı satışa açar (`status: ACTIVE`). |
| `GET` | `/api/vehicles/lookup` | Public | Plaka veya Şasi No (VIN) ile SBM Tramer ve rehin geçmişini sorgular. |
| `GET` | `/api/customers` | Authenticated | CRM müşteri listesini arama filtresiyle döndürür. |
| `POST` | `/api/customers` | Authenticated | Yeni CRM müşteri kartı kaydeder (Telefon formatı doğrulamalı). |
| `PATCH`| `/api/customers/:id/status`| Authenticated | Müşteri satış eğilimini günceller (`HOT`, `WARM`, `COLD`). |
| `GET` | `/api/appointments` | Public / Auth | Danışman ve tarihe göre filtrelenmiş randevuları döner. |
| `POST` | `/api/appointments` | Public / Auth | **Çakışma Kontrollü:** Danışmanın o saatte randevusu varsa 400 hatası üretir. |
| `GET` | `/api/contracts` | Authenticated | Geçmiş ve aktif satış sözleşmelerini listeler. |
| `POST` | `/api/contracts` | Authenticated | 11 haneli T.C. kimlik algoritmasını doğrulayıp sözleşme kaydeder. |

---

# 6. GELİŞTİRİLEN MODÜLLER VE FONKSİYONEL DETAYLAR

## 6.1. Açılış Animasyonu (Splash Screen) ve Kurumsal Kimlik
- **Kaynak Dosya:** `SplashScreen.kt`
- **Tasarım Standartları:** Koyu lacivert arka plan (`CarvoNavyDark`), merkezde altın oranlı ve kenarları asla kırpılmayan Carvo marka amblemi (`carvo_app_logo`), arkada nabız gibi atan altın ışıltı (`Pulse Glow Animation`) ve yaylı ölçeklenme efekti (`Spring Animation`).
- **Geçiş:** 2.2 saniyelik şık açılış sekansının ardından ana kontrol paneline akıcı geçiş sağlanır.

## 6.2. Kullanıcı Girişi ve Yeni Hesap Ekleme (Auth & Register)
- **Kaynak Dosya:** `AuthScreen.kt`
- **Giriş Yap Sekmesi:** Kurumsal e-posta ve parola girişi, şifre göster/gizle ikonu, hızlı tek tıkla test giriş butonları (**👑 Yönetici** ve **💼 Danışman**).
- **Hesap Ekle Sekmesi:** Ad Soyad, E-posta, Telefon Numarası, Parola, Rol Seçimi (*Danışman*, *Müşteri*, *Yönetici*) ve Şube Listesi (*CRV-MASLAK-02*, *CRV-KADIKOY-03*, *CRV-MERKEZ-01*, vb.).
- **Entegrasyon:** Başarılı giriş veya kayıt sonrası ana sayfadaki istatistikler ve yetkiler dinamik güncellenir.

## 6.3. Ana Dashboard (Home Screen) ve Hızlı İşlemler Matrisi
- **Kaynak Dosya:** `HomeScreen.kt`
- **Üst Panel:** Aktif oturum sahibi (Nazife Boharalı - Genel Müdür), hızlı profil/giriş butonu ve tek dokunuşla rol değiştirici çip (`ADMIN` ⟷ `CONSULTANT`).
- **Canlı Metrik Şeridi:** 
  - **100 Araç** (Aktif Portföy Stoğu)
  - **30 Kişi** (Kayıtlı CRM Müşteri Havuzu)
  - **Online** (Node.js REST API Bağlantı Sağlık Göstergesi)
- **Hızlı Araç Sorgulama Banner'ı:** Plaka ve Şasi No ile SBM sorgulamasına tek tıkla erişim.
- **İlan Entegrasyon Platformları:** Sahibinden.com, Arabam.com ve Carvo Showroom vitrin entegrasyonu.
- **12 Modüllü Grid:** Paket A ve Paket B'ye ait tüm modüllere açılan 3 sütunlu modern işlem ızgarası.
- **5 Sekmeli Alt Navigasyon Barı:** Ana Sayfa, Favoriler, Raporlarım, Bildirimler, Profil.

## 6.4. Araç Portföyü ve Dinamik Filtreleme (Portfolio Screen)
- **Kaynak Dosya:** `PortfolioScreen.kt`
- **Arama ve Sıralama:** Marka, model veya plakaya göre anlık canlı arama; fiyata göre artan/azalan sıralama düğmesi.
- **Statü Filtreleri:** Tümü, Satışta (`ACTIVE`), Onay Bekliyor (`PENDING_APPROVAL`), Kaporalı (`RESERVED`), Satıldı (`SOLD`).
- **Kart Mimarisi Düzeltmesi (Önemli Mühendislik İyileştirmesi):**
  - Önceki versiyonda araç başlığı ile fiyat yan yana yer aldığı için uzun isimlerde fiyat metni alt alta kırılmaktaydı (`5.90\n0.00\n0 ₺`).
  - Yeni mimaride araç başlığı 1. satırda tam genişliğe yayılmıştır.
  - Kart üzerindeki hasar rozeti ("Sağ Yan Çizik Boyalı") kaldırılarak kart ferahlatılmıştır.
  - Fiyat etiketi (`5.900.000 ₺`), kartın alt satırına belirgin altın sarısı fontla taşınmıştır.
  - Kartın tamamı tıklanabilir yapılarak doğrudan Araç Detay Ekranına bağlanmıştır.

## 6.5. Kapsamlı Araç Detay ve 10 Nokta Ekspertiz Ekranı (Vehicle Detail Screen)
- **Kaynak Dosya:** `VehicleDetailScreen.kt`
- **Hero Görsel & Plaka:** Büyük araç kapak fotoğrafı, mavi TR bandı içeren kabartmalı plaka rozeti ve araç statüsü.
- **Fiyat ve Finans:** Belirgin fiyat gösterimi, KDV durumu ve ilan referans numarası.
- **Teknik Özellikler Tablosu:** Model yılı, kilometre, yakıt türü, vites tipi, kasa tipi, dış renk, motor gücü (HP), motor hacmi (cc), çekiş sistemi (4x4 AWD) ve doğrulanmış şasi numarası (VIN).
- **Kapsamlı Ekspertiz, Hasar & Tramer Raporu:**
  - SBM onaylı toplam tramer hasar kaydı tutarı rozeti (Hasarsız ise yeşil, tramer varsa turuncu uyarı).
  - Kaporta ve boya durumunun detaylı metin açıklaması.
  - **10 Nokta Ekspertiz Matrisi:** Motor Kaputu, Tavan, Bagaj Kapağı, Sağ Yan Parçalar, Sol Yan Parçalar, Tamponlar, Şasi & Podye, Hava Yastıkları (Airbag), Direkler/Marşpiyel ve TÜVTÜRK Muayene Geçerlilik Tarihi (24.11.2027).
- **Yetkili Danışman Kartı:** Araçtan sorumlu danışmanın adı, şubesi, telefon numarası ve tek dokunuşla telefon araması başlatma (`Intent.ACTION_DIAL`).
- **Sabit Alt Aksiyon Barı:** "Randevu Al" (araç ID'sini otomatik aktarır) ve "Sözleşme Hazırla" butonları.

## 6.6. Danışman Seçimli & Çakışma Korumalı Randevu Takvimi (Create Appointment)
- **Kaynak Dosya:** `CreateAppointmentScreen.kt`
- **Yetkili Danışman Seçimi:** Veritabanındaki aktif 10 danışmanın ad ve şubeleriyle listelendiği dropdown.
- **Anlık Çakışma Tespit Algoritması:**
  $$\text{BookedSlots} = \{ A.\text{time} \mid A \in \text{Appointments}, A.\text{consultantId} = \text{SelectedId} \land A.\text{date} = \text{SelectedDate} \land A.\text{status} \neq \text{'CANCELLED'} \}$$
- **Kullanıcı Engelleme:** Danışmanın o saatte başka bir randevusu varsa ilgili buton üzeri çizgili ve kırmızı `[10:00 DOLU]` olarak kilitlenir; müşterinin mükerrer randevu alması engellenir.
- **Randevu Nedenleri:** Test Sürüşü, Ekspertiz & Alım, Araç Teslimatı, Sözleşme & İmza, Genel Danışmanlık.

## 6.7. 4 Adımlı Yeni Araç İlan Girişi Sihirbazı (Add Listing Wizard)
- **Kaynak Dosya:** `AddListingScreen.kt`
- **Adım 1 (Temel Bilgiler):** Plaka, Şasi No, Marka ve Seri/Model seçimi.
- **Adım 2 (Teknik Özellikler):** Yıl, Kilometre, Yakıt Tipi, Vites Türü, Kasa Tipi ve Renk.
- **Adım 3 (Fiyat & Ekspertiz):** Satış Fiyatı, Maliyet Fiyatı, Tramer Hasar Tutarı ve Kaporta Durumu.
- **Adım 4 (Önizleme & Onay):** Kart önizlemesi ve ilanın yönetici onay havuzuna (`PENDING_APPROVAL`) gönderilmesi.

## 6.8. Plaka ve Şasi No ile Araç & Tramer Sorgulama (Vehicle Lookup - SBM Simülasyonu)
- **Kaynak Dosya:** `VehicleLookupScreen.kt`
- Türkiye Sigorta Bilgi ve Gözetim Merkezi (SBM) veri formatında araç sorgulama.
- Plaka veya Şasi No girildiğinde; geçmiş hasar kayıtları, ağır hasar/pert durumu, güncel rehin/haciz kaydı ve TÜVTÜRK muayene geçerlilik süresi anında listelenir.

## 6.9. Müşterilerim CRM Yönetim Paneli (Customers CRM)
- **Kaynak Dosya:** `CustomersScreen.kt`
- Müşteri arama çubuğu ve yeni müşteri ekleme modalı.
- Müşterilerin potansiyel alım durumuna göre renklendirilmiş Lead rozetleri:
  - **Sıcak Müşteri (HOT - Kırmızı):** Alıma hazır, kredi veya peşinat aşamasında.
  - **Ilık Müşteri (WARM - Turuncu):** Araç inceleme ve düşünme aşamasında.
  - **Soğuk Müşteri (COLD - Mavi):** Genel bilgi talebi.
- Müşteri kartı üzerinden tek dokunuşla Telefon Arama ve WhatsApp mesajı başlatma aksiyonları.

## 6.10. 4 Adımlı Satış Sözleşmesi Hazırlama ve Yerel PDF Üretimi (Contract Management)
- **Kaynak Dosyalar:** `CreateContractScreen.kt` ve `ContractPdfHelper.kt`
- **T.C. Kimlik Algoritması:** 11 haneli T.C. kimlik algoritma kuralını (tek/çift hane kontrolleri, 10. ve 11. hane formülleri) doğrulayan istemci içi matematiksel filtre.
- **Cihaz Üzerinde Resmi PDF Üretimi:**
  - Harici internet veya üçüncü parti sunucuya bağımlı olmaksızın, Android platformunun `android.graphics.pdf.PdfDocument` API'si ile vektörel kurumsal sözleşme belgesi çizilir.
  - Lacivert başlık şeridi, Carvo logosu, araç künyesi, alıcı/satıcı bilgileri, ödeme planı ve ıslak imza kutucukları oluşturulur.
  - Üretilen PDF dosyası `Environment.DIRECTORY_DOCUMENTS` dizinine kaydedilir ve `FileProvider` ile anında cihazdaki PDF görüntüleyicide açılır.

## 6.11. Geliştirici 2 (Paket B) Modül Entegrasyon Altyapısı
- **Kaynak Dosyalar:** `Dev2PlaceholderScreens.kt` ve `backend/src/routes/dev2_stubs.routes.ts`
- Ekip ortağı Nehir Akca'nın geliştireceği modüller için navigasyon rotaları, Material 3 arayüz iskeletleri ve backend API stubs hazır olarak bağlanmıştır:
  - *Yapay Zeka Destekli Araç Değerleme* (`/valuation`)
  - *Taşıt Kredisi ve Taksit Simülasyonu* (`/loan_calculator`)
  - *e-Danışman AI Asistanı* (`/ai_advisor`)
  - *Piyasa ve Likidite Analizi* (`/market_analysis`)
  - *Galeri Satış Performans Analitiği* (`/sales_analysis`)
  - *Satılan Araçlar ve Sözleşme Arşivi* (`/archive`)

---

# 7. GERÇEK EKRAN GÖRÜNTÜLERİ VE ARAYÜZ ANALİZİ (SAYFA DÜZENİ VE OPTİMİZASYON)

> [!NOTE]
> Yazdırılabilir A4 rapor standartlarına tam uyum sağlamak amacıyla ekran görüntüleri yan yana iki sütunlu matris düzeninde konumlandırılmış, sayfa taşmalarını önleyici yükseklik ve genişlik kısıtlamaları (`max-height: 440px`) uygulanmıştır.

<div style="page-break-inside: avoid; margin-bottom: 25px;">

### Sayfa Grubu 1: Ana Dashboard ve Araç Portföyü

<table align="center" style="width: 100%; border: none; border-collapse: collapse;">
  <tr style="border: none;">
    <td align="center" style="width: 50%; border: none; vertical-align: top; padding: 10px;">
      <img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/emulator_home.png" style="width: 220px; max-height: 440px; border-radius: 12px; border: 1px solid #CBD5E1; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />
      <br/><br/>
      <b>Şekil 1:</b> Ana Dashboard ve Canlı Metrik Paneli
      <br/>
      <small style="color: #64748B;">Logo, aktif metrikler (100 Araç, 30 Müşteri), SBM banner'ı ve 12'li modül matrisi.</small>
    </td>
    <td align="center" style="width: 50%; border: none; vertical-align: top; padding: 10px;">
      <img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/emulator_portfolio2.png" style="width: 220px; max-height: 440px; border-radius: 12px; border: 1px solid #CBD5E1; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />
      <br/><br/>
      <b>Şekil 2:</b> Araç Portföyü ve İlan Listesi
      <br/>
      <small style="color: #64748B;">Tek satır başlık, alt satıra taşınan altın sarısı fiyat (5.900.000 ₺) ve hasarsızlık rozetleri.</small>
    </td>
  </tr>
</table>

</div>

<div style="page-break-after: always;"></div>

<div style="page-break-inside: avoid; margin-bottom: 25px;">

### Sayfa Grubu 2: Araç Detay ve Ekspertiz Raporu

<table align="center" style="width: 100%; border: none; border-collapse: collapse;">
  <tr style="border: none;">
    <td align="center" style="width: 50%; border: none; vertical-align: top; padding: 10px;">
      <img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/emulator_detail.png" style="width: 220px; max-height: 440px; border-radius: 12px; border: 1px solid #CBD5E1; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />
      <br/><br/>
      <b>Şekil 3:</b> Araç Detayı ve Teknik Özellikler
      <br/>
      <small style="color: #64748B;">Büyük kapak görseli, TR plaka, KDV durumu, motor gücü, vites ve şasi no tablosu.</small>
    </td>
    <td align="center" style="width: 50%; border: none; vertical-align: top; padding: 10px;">
      <img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/emulator_detail_damage.png" style="width: 220px; max-height: 440px; border-radius: 12px; border: 1px solid #CBD5E1; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />
      <br/><br/>
      <b>Şekil 4:</b> 10 Nokta Ekspertiz ve Danışman İletişimi
      <br/>
      <small style="color: #64748B;">16.000 ₺ Tramer hasar tutarı, parça ekspertiz durumu ve doğrudan danışman arama kartı.</small>
    </td>
  </tr>
</table>

</div>

<div style="page-break-after: always;"></div>

<div style="page-break-inside: avoid; margin-bottom: 25px;">

### Sayfa Grubu 3: Kimlik Doğrulama (Giriş Yap & Hesap Ekle)

<table align="center" style="width: 100%; border: none; border-collapse: collapse;">
  <tr style="border: none;">
    <td align="center" style="width: 50%; border: none; vertical-align: top; padding: 10px;">
      <img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/emulator_auth_real.png" style="width: 220px; max-height: 440px; border-radius: 12px; border: 1px solid #CBD5E1; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />
      <br/><br/>
      <b>Şekil 5:</b> Kullanıcı Girişi (Giriş Yap Sekmesi)
      <br/>
      <small style="color: #64748B;">Kırpılmasız altın logo, e-posta, parola, şifre göster/gizle ve hızlı test rolleri.</small>
    </td>
    <td align="center" style="width: 50%; border: none; vertical-align: top; padding: 10px;">
      <img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/emulator_auth_register.png" style="width: 220px; max-height: 440px; border-radius: 12px; border: 1px solid #CBD5E1; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />
      <br/><br/>
      <b>Şekil 6:</b> Yeni Hesap Ekleme (Kayıt Sekmesi)
      <br/>
      <small style="color: #64748B;">Ad Soyad, E-posta, Telefon, Rol seçimi (Danışman, Müşteri, Yönetici) ve şube seçici.</small>
    </td>
  </tr>
</table>

</div>

<div style="page-break-after: always;"></div>

<div style="page-break-inside: avoid; margin-bottom: 25px;">

### Sayfa Grubu 4: Akıllı Randevu Takvimi ve Çakışma Önleme

<table align="center" style="width: 100%; border: none; border-collapse: collapse;">
  <tr style="border: none;">
    <td align="center" style="width: 50%; border: none; vertical-align: top; padding: 10px;">
      <img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/emulator_appointment.png" style="width: 220px; max-height: 440px; border-radius: 12px; border: 1px solid #CBD5E1; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />
      <br/><br/>
      <b>Şekil 7:</b> Randevu Planlama ve Danışman Seçimi
      <br/>
      <small style="color: #64748B;">10 danışman arasından seçim, danışman künyesi ve müsait saat seçimi.</small>
    </td>
    <td align="center" style="width: 50%; border: none; vertical-align: top; padding: 10px;">
      <img src="file:///Users/nazifeboharali/.gemini/antigravity/brain/e71c116d-96a3-491b-893c-9b2137d9209b/portfolio_issue_before.jpg" style="width: 220px; max-height: 440px; border-radius: 12px; border: 1px solid #CBD5E1; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1);" />
      <br/><br/>
      <b>Şekil 8:</b> Çözülen Önceki Kart Tasarımı (Önce / Sonra)
      <br/>
      <small style="color: #64748B;">Önceki versiyonda fiyatın basamak basamak kırıldığı hatalı görünüm ve hasar etiketi.</small>
    </td>
  </tr>
</table>

</div>

---

# 8. GÖREV DAĞILIMI VE 1. DÖNEM TAMAMLANMA TABLOSU

| Modül / İş Paketi | Sorumlu Geliştirici | Paket | Durum | Tamamlanma Yüzdesi |
| :--- | :---: | :---: | :---: | :---: |
| **Backend Mimari & Prisma ORM Kurulumu** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **100 Araç, 10 Danışman, 30 Müşteri Seed DB** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **JWT & Rol Bazlı Yetkilendirme (RBAC)** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Açılış Animasyonu (Splash Screen) & Logo** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Giriş Yap ve Hesap Ekle Ekranları (Auth)** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Ana Dashboard ve Canlı İstatistikler** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Araç Portföyü, Filtreleme ve Fiyat Düzeltmesi**| Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Kapsamlı Araç Detay ve 10 Nokta Ekspertiz** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Danışman Seçimli & Çakışma Önlemeli Randevu**| Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **4 Adımlı Yeni Araç İlan Girişi Sihirbazı** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Plaka/Şasi No SBM Hasar & Muayene Sorgulama**| Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Müşterilerim CRM Yönetimi & Lead Takibi** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **4 Adımlı Sözleşme & Native PDF Motoru** | Nazife Boharalı | Paket A | **Tamamlandı** | %100 |
| **Yapay Zeka Destekli Araç Değerleme** | Nehir Akca | Paket B | *Altyapı Hazır (Stubs)* | %25 (2. Dönem Hedefi) |
| **Taşıt Kredisi Simülasyonu** | Nehir Akca | Paket B | *Altyapı Hazır (Stubs)* | %25 (2. Dönem Hedefi) |
| **e-Danışman AI Asistanı** | Nehir Akca | Paket B | *Altyapı Hazır (Stubs)* | %25 (2. Dönem Hedefi) |
| **Piyasa & Satış Analitiği** | Nehir Akca | Paket B | *Altyapı Hazır (Stubs)* | %25 (2. Dönem Hedefi) |

---

# 9. KARŞILAŞILAN MÜHENDİSLİK PROBLEMLERİ VE ÇÖZÜMLERİ

1. **Uzun İsimli Araçlarda Fiyatın Kırılması Problemi:**
   - *Sorun:* Porsche Macan gibi uzun model isimlerinde, fiyat etiketi sağda sıkışıp basamak basamak alta kırılıyordu (`5.90\n0.00\n0 ₺`).
   - *Çözüm:* Arayüz hiyerarşisi yeniden düzenlendi. Araç başlığına tüm satır tahsis edildi; "Sağ Yan Çizik Boyalı" hasar etiketi kart üzerinden kaldırılarak temizlendi ve fiyat alt satırda altın rengiyle konumlandırıldı.
2. **Aynı Danışmana Mükerrer Randevu Verilmesi Sorunu:**
   - *Sorun:* Müşteriler danışmanın dolu olduğu saatleri göremiyor ve randevu çakışması yaşanıyordu.
   - *Çözüm:* Backend ve istemci düzeyinde reaktif filtreleme geliştirildi. Seçilen danışmanın seçilen tarihteki aktif randevuları taranarak, dolu saat butonları `[10:00 DOLU]` olarak kırmızı renkte kilitlendi ve tıklanamaz hale getirildi.
3. **Android 10+ Ortamında Sözleşme İndirme Hatası:**
   - *Sorun:* Scoped Storage kısıtlamaları nedeniyle harici depolamaya yazma ve uzaktaki mock dosyayı indirme aşamasında hata alınıyordu.
   - *Çözüm:* Native `android.graphics.pdf.PdfDocument` motoru ve `FileProvider` mimarisi kuruldu. A4 standartlarında resmi sözleşme PDF'i doğrudan cihazın `Documents` dizininde üretilerek hatasız açılması sağlandı.
4. **Emülatörün Açılışta Kapanması (Process Terminated):**
   - *Sorun:* Android emülatörü başlatılırken `The emulator process for AVD has terminated` hatası veriyordu.
   - *Çözüm:* Yapılan incelemede ana makinede boş disk alanının 481 MB'a düştüğü tespit edildi. Android Studio Device Manager üzerinden emülatörün `userdata` dosyaları temizlenerek (Wipe Data) ve disk alanı açılarak sorun çözüldü.

---

# 10. 2. AŞAMA (SONRAKİ ADIMLAR) HEDEFLERİ

Projenin bir sonraki ilerleme döneminde aşağıdaki hedeflerin gerçekleştirilmesi planlanmaktadır:
1. **Yapay Zeka Destekli Fiyat Değerleme Motoru:** Makine öğrenimi algoritmaları ve araç ekspertiz verileriyle ikinci el piyasa değerini tahmin eden modelin backend ve mobil entegrasyonu.
2. **e-Danışman Akıllı Asistanı (LLM Entegrasyonu):** Müşterilerin bütçesine ve ihtiyaçlarına göre uygun araç öneren yapay zeka chatbot modülünün geliştirilmesi.
3. **Canlı Piyasa ve Satış Grafikleri:** MPAndroidChart veya Compose Charts kütüphaneleriyle aylık galeri satış ciroları, danışman performans grafikleri ve amortisman analizlerinin görselleştirilmesi.
4. **Push Bildirim Servisi (FCM):** Randevu saati yaklaşan müşterilere ve yeni ilan onayı bekleyen yöneticilere Firebase Cloud Messaging ile anlık bildirim gönderilmesi.
5. **Kapsamlı Birim ve UI Testleri:** JUnit 5, Mockk ve Compose UI Test araçları ile %80+ test kapsamına ulaşılması.

---

<div align="center">
<br/>
<b>Rapor Sonu — Carvo Geliştirme Ekibi</b><br/>
<i>Nazife Boharalı & Nehir Akca</i><br/>
Dokuz Eylül Üniversitesi, Fen Fakültesi, Bilgisayar Bilimleri Bölümü
</div>
