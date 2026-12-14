import prisma from '../prisma';

export interface ShowroomFilterCriteria {
  q?: string | null;
  category?: string | null;
  brand?: string | null;
  min_price?: number | null;
  max_price?: number | null;
  min_year?: number | null;
  max_year?: number | null;
  min_km?: number | null;
  max_km?: number | null;
  fuel_type?: string | null;
  transmission?: string | null;
  damage_status?: string | null;
  trade_in_only?: boolean | null;
  city?: string | null;
}

export interface SavedSearchRow {
  id: string;
  user_id: string;
  title: string;
  q: string | null;
  category: string | null;
  brand: string | null;
  min_price: number | null;
  max_price: number | null;
  min_year: number | null;
  max_year: number | null;
  min_km: number | null;
  max_km: number | null;
  fuel_type: string | null;
  transmission: string | null;
  damage_status: string | null;
  trade_in_only: number | boolean;
  city: string | null;
  notify_enabled: number | boolean;
  created_at: string;
}

export async function ensureSavedSearchesTable(): Promise<void> {
  await prisma.$executeRawUnsafe(`
    CREATE TABLE IF NOT EXISTS saved_searches (
      id TEXT PRIMARY KEY,
      user_id TEXT NOT NULL,
      title TEXT NOT NULL,
      q TEXT,
      category TEXT DEFAULT 'ALL',
      brand TEXT DEFAULT 'ALL',
      min_price REAL,
      max_price REAL,
      min_year INTEGER,
      max_year INTEGER,
      min_km INTEGER,
      max_km INTEGER,
      fuel_type TEXT DEFAULT 'ALL',
      transmission TEXT DEFAULT 'ALL',
      damage_status TEXT DEFAULT 'ALL',
      trade_in_only INTEGER NOT NULL DEFAULT 0,
      city TEXT DEFAULT 'ALL',
      notify_enabled INTEGER NOT NULL DEFAULT 1,
      created_at TEXT NOT NULL
    )
  `);
}

function normalizeTr(value: unknown): string {
  return String(value ?? '')
    .trim()
    .toLocaleLowerCase('tr-TR');
}

export function matchCategoryFilter(vehicle: any, category: string): boolean {
  const cat = (category || 'ALL').toUpperCase();
  if (cat === 'ALL' || cat === '') return true;
  const body = normalizeTr(vehicle.body_type);
  const model = normalizeTr(vehicle.series_model);
  const fuel = normalizeTr(vehicle.fuel_type);

  switch (cat) {
    case 'SUV':
      return (
        body.includes('suv') ||
        [
          'tiguan',
          '3008',
          '2008',
          'xc60',
          'tucson',
          'qashqai',
          'macan',
          'x3',
          'glc',
          'q5',
          'sportage',
          'duster',
          't10x',
        ].some((k) => model.includes(k))
      );
    case 'SEDAN':
      return (
        body.includes('sedan') ||
        ['passat', 'megane', 'corolla', 'civic', '320', '520', 'c200', 'e200', 'a4', 'octavia', 'egea'].some(
          (k) => model.includes(k)
        )
      );
    case 'HATCHBACK':
      return (
        body.includes('hatchback') ||
        ['golf', 'clio', 'polo', 'i20', 'corsa', 'micra', 'leon', 'a180'].some((k) => model.includes(k))
      );
    case 'HYBRID_ELECTRIC':
      return fuel.includes('hibrit') || fuel.includes('elektrik') || fuel.includes('hybrid') || fuel.includes('electric');
    default:
      return true;
  }
}

export function matchDamageFilter(vehicle: any, damageStatus?: string | null): boolean {
  const mode = (damageStatus || 'ALL').toUpperCase();
  if (mode === 'ALL' || mode === '') return true;

  const dmgText = normalizeTr(vehicle.damage_status);
  const replacedText = normalizeTr(vehicle.degisen_parca);
  const paintedText = normalizeTr(vehicle.boyali_parca);
  const tramer = Number(vehicle.tramer_amount || 0);

  const hasReplaced =
    (replacedText.length > 0 && replacedText !== 'yok' && replacedText !== 'yoktur' && replacedText !== '-') ||
    dmgText.includes('değişen') ||
    dmgText.includes('degisen');

  const hasPainted =
    (paintedText.length > 0 && paintedText !== 'yok' && paintedText !== 'yoktur' && paintedText !== '-') ||
    (dmgText.includes('boyalı') && !dmgText.includes('boyasız')) ||
    (dmgText.includes('boyali') && !dmgText.includes('boyasiz'));

  switch (mode) {
    case 'DAMAGE_FREE':
      return !hasReplaced && !hasPainted && tramer <= 0;
    case 'NO_REPLACED':
      return !hasReplaced;
    case 'PAINTED':
      return hasPainted;
    default:
      return true;
  }
}

export function vehicleMatchesCriteria(vehicle: any, criteria: ShowroomFilterCriteria): boolean {
  const q = normalizeTr(criteria.q);
  const brand = (criteria.brand || 'ALL').trim();
  const category = (criteria.category || 'ALL').trim();
  const fuel = (criteria.fuel_type || 'ALL').trim();
  const transmission = (criteria.transmission || 'ALL').trim();
  const city = (criteria.city || 'ALL').trim();

  if (brand && brand.toUpperCase() !== 'ALL') {
    if (normalizeTr(vehicle.brand) !== normalizeTr(brand)) return false;
  }

  if (!matchCategoryFilter(vehicle, category)) return false;

  if (q) {
    const searchable = [
      vehicle.brand,
      vehicle.series_model,
      vehicle.package_name,
      vehicle.plate,
      vehicle.location_city,
      vehicle.location_district,
      vehicle.fuel_type,
      vehicle.transmission,
    ]
      .map(normalizeTr)
      .join(' ');
    if (!searchable.includes(q)) return false;
  }

  const price = Number(vehicle.price || 0);
  if (criteria.min_price != null && !Number.isNaN(criteria.min_price) && price < criteria.min_price) {
    return false;
  }
  if (criteria.max_price != null && !Number.isNaN(criteria.max_price) && price > criteria.max_price) {
    return false;
  }

  const year = Number(vehicle.year || 0);
  if (criteria.min_year != null && !Number.isNaN(criteria.min_year) && year < criteria.min_year) {
    return false;
  }
  if (criteria.max_year != null && !Number.isNaN(criteria.max_year) && year > criteria.max_year) {
    return false;
  }

  const km = Number(vehicle.km || 0);
  if (criteria.min_km != null && !Number.isNaN(criteria.min_km) && km < criteria.min_km) {
    return false;
  }
  if (criteria.max_km != null && !Number.isNaN(criteria.max_km) && km > criteria.max_km) {
    return false;
  }

  if (fuel && fuel.toUpperCase() !== 'ALL') {
    const vf = normalizeTr(vehicle.fuel_type);
    const targetFuel = normalizeTr(fuel);
    if (!vf.includes(targetFuel)) return false;
  }

  if (transmission && transmission.toUpperCase() !== 'ALL') {
    const vt = normalizeTr(vehicle.transmission);
    const targetTrans = normalizeTr(transmission);
    if (targetTrans === 'otomatik') {
      if (!vt.includes('otomatik') && !vt.includes('dsg') && !vt.includes('cvt') && !vt.includes('eat')) {
        return false;
      }
    } else if (!vt.includes(targetTrans)) {
      return false;
    }
  }

  if (!matchDamageFilter(vehicle, criteria.damage_status)) return false;

  if (criteria.trade_in_only) {
    const acq = String(vehicle.acquisition_type || '').toUpperCase();
    if (acq === 'CONSIGNMENT') return false;
  }

  if (city && city.toUpperCase() !== 'ALL') {
    const vCity = normalizeTr(vehicle.location_city || vehicle.city_district || '');
    if (!vCity.includes(normalizeTr(city))) return false;
  }

  return true;
}

export function serializeSavedSearch(row: SavedSearchRow) {
  return {
    id: row.id,
    user_id: row.user_id,
    title: row.title,
    q: row.q,
    category: row.category || 'ALL',
    brand: row.brand || 'ALL',
    min_price: row.min_price != null ? Number(row.min_price) : null,
    max_price: row.max_price != null ? Number(row.max_price) : null,
    min_year: row.min_year != null ? Number(row.min_year) : null,
    max_year: row.max_year != null ? Number(row.max_year) : null,
    min_km: row.min_km != null ? Number(row.min_km) : null,
    max_km: row.max_km != null ? Number(row.max_km) : null,
    fuel_type: row.fuel_type || 'ALL',
    transmission: row.transmission || 'ALL',
    damage_status: row.damage_status || 'ALL',
    trade_in_only: Boolean(row.trade_in_only),
    city: row.city || 'ALL',
    notify_enabled: Boolean(row.notify_enabled),
    created_at: row.created_at,
  };
}

/**
 * Yeni bir araç ACTIVE durumuna geçtiğinde kayıtlı araması eşleşen müşterilere
 * otomatik uygulama içi bildirim gönderir.
 */
export async function notifyMatchingSavedSearches(vehicle: any): Promise<number> {
  try {
    if (!vehicle || vehicle.status !== 'ACTIVE') return 0;

    await ensureSavedSearchesTable();
    const savedSearches = await prisma.$queryRawUnsafe<SavedSearchRow[]>(
      `SELECT * FROM saved_searches WHERE notify_enabled = 1`
    );

    if (!savedSearches || savedSearches.length === 0) return 0;

    const notifiedUsers = new Set<string>();
    const priceStr = new Intl.NumberFormat('tr-TR').format(Math.round(Number(vehicle.price || 0)));

    for (const raw of savedSearches) {
      const s = serializeSavedSearch(raw);
      if (notifiedUsers.has(s.user_id)) continue;
      if (!vehicleMatchesCriteria(vehicle, s)) continue;

      notifiedUsers.add(s.user_id);
      await prisma.notification.create({
        data: {
          target_role: 'CUSTOMER',
          user_id: s.user_id,
          title: 'Kayıtlı Aramanıza Uygun Yeni Araç!',
          message: `"${s.title}" aramanıza uyan ${vehicle.year} ${vehicle.brand} ${vehicle.series_model} (${priceStr} ₺) Carvo Showroom'da yayına alındı.`,
          category: 'SHOWROOM',
          target_route: `vehicle_detail/${vehicle.id}`,
          related_id: vehicle.id,
        },
      });
    }

    return notifiedUsers.size;
  } catch (err) {
    console.error('notifyMatchingSavedSearches error:', err);
    return 0;
  }
}
