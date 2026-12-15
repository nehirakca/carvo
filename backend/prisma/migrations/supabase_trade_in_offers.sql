-- ============================================================================
-- Carvo Otomotiv — trade_in_offers Tablosu + Foreign Keys + RLS Politikaları
-- Veritabanı: Supabase (PostgreSQL)
-- ============================================================================

CREATE TABLE IF NOT EXISTS public.trade_in_offers (
  id                   TEXT PRIMARY KEY DEFAULT gen_random_uuid()::text,
  user_id              TEXT NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
  offer_type           TEXT NOT NULL DEFAULT 'TRADE_IN'
                       CHECK (offer_type IN ('SELL', 'TRADE_IN')),

  -- Kullanıcının Takas / Satış İçin Sunduğu Araç
  brand                TEXT NOT NULL,
  series_model         TEXT NOT NULL,
  year                 INTEGER NOT NULL CHECK (year >= 1970 AND year <= 2030),
  km                   INTEGER CHECK (km IS NULL OR (km >= 0 AND km <= 2000000)),
  fuel_type            TEXT DEFAULT 'Benzin',
  transmission         TEXT DEFAULT 'Otomatik',
  plate                TEXT,
  tramer_amount        DOUBLE PRECISION NOT NULL DEFAULT 0 CHECK (tramer_amount >= 0),
  replaced_parts       TEXT,
  painted_parts        TEXT,
  damage_notes         TEXT,
  contact_phone        TEXT,

  -- Talep Edilen Bedel & Hedef Portföy Aracı + Otomatik Fark
  expected_price       DOUBLE PRECISION CHECK (expected_price IS NULL OR expected_price >= 0),
  target_vehicle_id    TEXT REFERENCES public.vehicles(id) ON DELETE SET NULL,
  target_vehicle_label TEXT,
  target_vehicle_price DOUBLE PRECISION,
  price_difference     DOUBLE PRECISION, -- Pozitif: Üzerine Ödenecek Tutar | Negatif: Alıcıya Ödenecek Fark

  -- Danışman / Yönetici İnceleme ve Revize Teklif
  status               TEXT NOT NULL DEFAULT 'PENDING'
                       CHECK (status IN ('PENDING', 'REVIEWING', 'APPROVED', 'REJECTED', 'COUNTER_OFFER')),
  counter_offer_price  DOUBLE PRECISION CHECK (counter_offer_price IS NULL OR counter_offer_price >= 0),
  consultant_note      TEXT,
  reviewed_by_id       TEXT REFERENCES public.users(id) ON DELETE SET NULL,
  reviewed_at          TIMESTAMPTZ,
  created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_trade_in_offers_user
  ON public.trade_in_offers (user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_trade_in_offers_status
  ON public.trade_in_offers (status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_trade_in_offers_target_vehicle
  ON public.trade_in_offers (target_vehicle_id);

-- ============================================================================
-- ROW LEVEL SECURITY (RLS) POLİTİKALARI
-- ============================================================================
ALTER TABLE public.trade_in_offers ENABLE ROW LEVEL SECURITY;

-- 1. Müşteri yalnızca kendi takas/satış tekliflerini görebilir
DROP POLICY IF EXISTS "trade_in_customer_select_own" ON public.trade_in_offers;
CREATE POLICY "trade_in_customer_select_own"
  ON public.trade_in_offers
  FOR SELECT
  USING (auth.uid()::text = user_id);

-- 2. Müşteri yalnızca kendi adına ve status = 'PENDING' olarak teklif oluşturabilir
DROP POLICY IF EXISTS "trade_in_customer_insert_own" ON public.trade_in_offers;
CREATE POLICY "trade_in_customer_insert_own"
  ON public.trade_in_offers
  FOR INSERT
  WITH CHECK (
    auth.uid()::text = user_id
    AND status = 'PENDING'
  );

-- 3. İşletme Sahibi (ADMIN) ve Satış Danışmanı (CONSULTANT) tüm teklifleri görüntüleyebilir
DROP POLICY IF EXISTS "trade_in_staff_select_all" ON public.trade_in_offers;
CREATE POLICY "trade_in_staff_select_all"
  ON public.trade_in_offers
  FOR SELECT
  USING (
    EXISTS (
      SELECT 1 FROM public.users u
      WHERE u.id = auth.uid()::text
        AND u.role IN ('ADMIN', 'CONSULTANT')
        AND u.is_active = true
    )
  );

-- 4. İşletme Sahibi (ADMIN) ve Satış Danışmanı (CONSULTANT) teklifleri onaylayabilir / reddedebilir / revize sunabilir
DROP POLICY IF EXISTS "trade_in_staff_update_review" ON public.trade_in_offers;
CREATE POLICY "trade_in_staff_update_review"
  ON public.trade_in_offers
  FOR UPDATE
  USING (
    EXISTS (
      SELECT 1 FROM public.users u
      WHERE u.id = auth.uid()::text
        AND u.role IN ('ADMIN', 'CONSULTANT')
        AND u.is_active = true
    )
  )
  WITH CHECK (
    status IN ('PENDING', 'REVIEWING', 'APPROVED', 'REJECTED', 'COUNTER_OFFER')
  );
