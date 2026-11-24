---
marp: true
theme: gaia
_class: lead
paginate: true
backgroundColor: #0D1B2A
color: #FFFFFF
---

# DİJİTAL OTOMOTİV YÖNETİMİ VE MOBİL UYGULAMA PROJESİ
### 1. Ara Değerlendirme Sunumu

**Dokuz Eylül Üniversitesi • Fen Fakültesi • Bilgisayar Bilimleri Bölümü**  
2026 Güz Dönemi Mobil Programlama II  
**Dersi Veren:** Prof. Dr. Efendi NASİBOĞLU  
**Grup Üyeleri:** Nazife Boharalı (2022280143) & Nehir Akca (2023280085)  

---

## Sektörel Darboğazlar ve Carvo Çözümü

### Mevcut Sorunlar
- Dağınık stok ve veri yönetimi
- Ekspertiz ve hasar şeffaflığı eksikliği
- Danışman randevularında saat çakışmaları
- Manuel sözleşme düzenleme kayıpları

### Carvo Çözüm Yaklaşımı
- 100+ araçlık merkezi dijital portföy
- 10 nokta doğrulanmış dijital ekspertiz
- Çakışma önleyici akıllı randevu takvimi
- Cihazda anında resmi PDF sözleşme

---

## Sistem Mimarisi & Teknoloji Yığını

- **Node.js & Express REST API** omurgası
- **TypeScript** ile uçtan uca tip güvenliği
- **Prisma ORM:** 6 ilişkisel tablo mimarisi
- **100 Araçlık** zengin seed veri havuzu
- **Native Kotlin 2.0** ve Jetpack Compose M3
- **MVVM Tasarım Deseni** ve StateFlow akışları
- **Retrofit 2 & OkHttp:** Yüksek hızlı veri iletimi

---

## Modül 1 • Kimlik Doğrulama & Rol Yönetimi

- **JWT Token** tabanlı güvenli oturum
- **Bcrypt (Salt: 10)** ile şifrelenmiş parolalar
- **Rol Ayrımı:** Yönetici, Danışman, Müşteri
- **Tek Tıkla Giriş:** Hızlı test butonları
- **Yeni Hesap Ekleme:** Rol ve şube seçimi
- **5 Şube Desteği:** Maslak, Kadıköy, Merkez vb.

---

## Modül 2 • Merkezi Yönetim Dashboard

- **100 Araç** aktif portföy sayaç kartı
- **30 Müşteri** kayıtlı CRM havuz metriği
- **Online** canlı sunucu bağlantı göstergesi
- **Hızlı Araç Sorgulama:** Plaka & VIN banner'ı
- **İlan Platformları:** Çoklu vitrin desteği
- **12 Modüllü Grid:** Hızlı işlem matrisi

---

## Modül 3 • 100 Araçlık Dinamik Portföy

- **Canlı Arama:** Marka, model veya plaka
- **Statü Filtreleri:** Satışta, Kaporalı, Satıldı
- **Fiyat Sıralama:** Artan / azalan düzen
- **Geniş Başlık Mimarisi:** Kırılmayan temiz metin
- **Altın Sarısı Fiyat (5.900.000 ₺):** Belirgin konum
- **Detaya Tek Dokunuş:** Tıklanabilir kart yapısı

---

## Modül 4 • Araç Detay & 10 Nokta Ekspertiz

- **10 Teknik Özellik:** HP, cc, 4x4 AWD, şasi no
- **SBM Tramer Tutarı:** Doğrulanmış hasar kaydı
- **10 Nokta Ekspertiz:** Kaput, tavan, şasi, airbag
- **TÜVTÜRK Muayenesi:** Geçerlilik tarihi göstergesi
- **Yetkili Danışman Kartı:** Tek tıkla arama
- **Hızlı Aksiyon:** Randevu al & sözleşme hazırla

---

## Modül 5 • Akıllı Randevu & Çakışma Önleme

- **10 Aktif Danışman:** Şube ve iletişim künyesi
- **Randevu Nedenleri:** Test sürüşü, ekspertiz, teslim
- **Canlı Müsaitlik Kontrolü:** Anlık takvim taraması
- **Dolu Saat Kilitlenmesi:** [DOLU] etiketi ve engel
- **Mükerrer Randevu İptali:** Sıfır çakışma garantisi
- **Müşteri & Araç Bağlama:** Otomatik CRM eşleme

---

## Mühendislik Çözümleri & Teknik Zorluklar

- **1. Metin Sıkışması ve Fiyat Kırılması:**
  - Fiyat alt satıra taşındı, hasar etiketi temizlendi.
- **2. Danışman Randevu Çakışması:**
  - Dolu saatler taranarak butonlar kırmızı renkle kilitlendi.
- **3. Scoped Storage PDF Üretimi:**
  - Native Android PdfDocument ile internetsiz resmi PDF sağlandı.

---

## 2. Aşama Hedefleri (Gelecek Planı)

- **Yapay Zeka Değerleme:** Makine öğrenimiyle anlık piyasa fiyat tahmini
- **Kredi Simülasyonu:** Anlaşmalı bankalarla dinamik ödeme planı
- **e-Danışman AI:** Müşteriye özel akıllı araç öneri chatbotu
- **Satış Analitiği:** Canlı ciro, stok devir ve danışman grafikleri

<br/>

# Dinlediğiniz için teşekkürler.
