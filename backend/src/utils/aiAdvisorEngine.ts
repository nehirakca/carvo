import { Request, Response } from 'express';
import prisma from '../prisma';
import { sendSuccess } from './response';

interface ChatTurn {
  role: 'user' | 'assistant';
  text: string;
}

interface ConsultantRow {
  id: string;
  full_name: string;
  phone: string | null;
  email: string;
  branch_id: string | null;
}

interface VehicleRow {
  id: string;
  brand: string;
  series_model: string;
  package_name: string | null;
  body_type: string | null;
  year: number;
  km: number;
  fuel_type: string;
  transmission: string;
  engine_power_hp: number | null;
  engine_capacity_cc: number | null;
  price: number;
  plate: string;
  damage_status: string | null;
  tramer_amount: number;
  location_city: string | null;
  location_district: string | null;
  consultant_id: string | null;
  consultant?: ConsultantRow | null;
}

interface SessionState {
  history: ChatTurn[];
  lastShownVehicles: VehicleRow[];
  lastMatchedPool: VehicleRow[];
  shownVehicleIds: Set<string>;
  activeVehicleId: string | null;
  lastBrand: string | null;
  lastBodyType: 'SUV' | 'SEDAN' | 'HATCHBACK' | null;
  lastFuel: string | null;
  lastMaxBudget: number | null;
  updatedAt: number;
}

const sessions = new Map<string, SessionState>();
const SESSION_TTL_MS = 30 * 60 * 1000;
const SHOWROOM_SLOTS = ['10:00', '11:30', '13:30', '15:00', '16:30'];

function getSession(sessionKey: string): SessionState {
  const now = Date.now();
  for (const [k, v] of sessions.entries()) {
    if (now - v.updatedAt > SESSION_TTL_MS) sessions.delete(k);
  }
  let state = sessions.get(sessionKey);
  if (!state) {
    state = {
      history: [],
      lastShownVehicles: [],
      lastMatchedPool: [],
      shownVehicleIds: new Set<string>(),
      activeVehicleId: null,
      lastBrand: null,
      lastBodyType: null,
      lastFuel: null,
      lastMaxBudget: null,
      updatedAt: now,
    };
    sessions.set(sessionKey, state);
  }
  state.updatedAt = now;
  return state;
}

function fmtTl(val: number): string {
  return `${Math.round(val).toLocaleString('tr-TR')} TL`;
}

function normalizeTr(text: string): string {
  return text.toLocaleLowerCase('tr-TR').trim();
}

/**
 * Türkçe diakritik karakterleri ASCII'ye indirger (kullanıcı "danismana yonlendir",
 * "baska araci oner", "en cok tercih edilen" gibi Türkçe karaktersiz yazsa bile yakalar).
 */
function foldTr(text: string): string {
  return normalizeTr(text)
    .replace(/ç/g, 'c')
    .replace(/ğ/g, 'g')
    .replace(/ı/g, 'i')
    .replace(/İ/g, 'i')
    .replace(/ö/g, 'o')
    .replace(/ş/g, 's')
    .replace(/ü/g, 'u');
}

function fuelEfficiencyScore(fuelType: string): number {
  const f = foldTr(fuelType || '');
  if (f.includes('elektrik')) return 4;
  if (f.includes('hibrit') || f.includes('hybrid')) return 3;
  if (f.includes('dizel')) return 2;
  if (f.includes('lpg')) return 2;
  return 1;
}

function fuelEfficiencyNote(v: VehicleRow): string {
  const f = foldTr(v.fuel_type || '');
  if (f.includes('elektrik')) return 'Tam elektrikli (%0 yakıt, en düşük enerji maliyeti)';
  if (f.includes('hibrit') || f.includes('hybrid')) return 'Hibrit sistem (şehir içi düşük yakıt tüketimi ~4.5-5.5L/100km)';
  if (f.includes('dizel')) return 'Dizel motor (uzun yol ve şehir içi yüksek yakıt verimliliği ~4.5-5.5L/100km)';
  if (f.includes('lpg')) return 'LPG uyumlu (ekonomik yakıt maliyeti)';
  return `Benzinli${v.engine_capacity_cc ? ` (${v.engine_capacity_cc} cc)` : ''}`;
}

/**
 * Mesajdan 1-tabanlı araç sıra numaralarını (0-tabanlı indeks olarak) çıkarır.
 * Örn: "5" -> [4], "3. araba ile 4. arabayı karşılaştır" -> [2, 3], "1 ve 2" -> [0, 1]
 */
function extractOrdinalIndices(foldedMsg: string, maxLen: number): number[] {
  if (maxLen <= 0) return [];
  const indices: number[] = [];
  const pushIdx = (oneBased: number) => {
    const idx = oneBased - 1;
    if (idx >= 0 && idx < maxLen && !indices.includes(idx)) {
      indices.push(idx);
    }
  };

  // Tek başına sayı: "5", "5.", "5'i", "#5", "no 5", "5 numarali"
  const bareMatch = foldedMsg.match(/^#?(\d{1,2})\.?(?:'?[a-z]+)?$/);
  if (bareMatch) {
    pushIdx(parseInt(bareMatch[1], 10));
    return indices;
  }

  const wordMap: Record<string, number> = {
    birinci: 1, ilk: 1,
    ikinci: 2,
    ucuncu: 3,
    dorduncu: 4,
    besinci: 5,
    altinci: 6,
    yedinci: 7,
    sekizinci: 8,
    dokuzuncu: 9,
    onuncu: 10,
  };
  for (const [w, n] of Object.entries(wordMap)) {
    if (new RegExp(`\\b${w}\\b`).test(foldedMsg)) pushIdx(n);
  }

  const numRegex = /#?(\d{1,2})\s*(?:\.|inci|nci|uncu|uncu|numara|numarali|nolu|araba|arac|secenek|ilan|ile|ve|,)/g;
  let m: RegExpExecArray | null;
  while ((m = numRegex.exec(foldedMsg)) !== null) {
    pushIdx(parseInt(m[1], 10));
  }

  const pairRegex = /\b(\d{1,2})\.?\s*(?:ve|ile|-|\/)\s*(\d{1,2})\.?\b/;
  const pm = foldedMsg.match(pairRegex);
  if (pm) {
    pushIdx(parseInt(pm[1], 10));
    pushIdx(parseInt(pm[2], 10));
  }

  return indices;
}

function extractBudgetRange(foldedMsg: string): { min: number | null; max: number | null } {
  let min: number | null = null;
  let max: number | null = null;

  const rangeMatch = foldedMsg.match(/(\d+(?:[.,]\d+)?)\s*(?:-|ile|ila)\s*(\d+(?:[.,]\d+)?)\s*(?:milyon|m\b)/);
  if (rangeMatch) {
    min = parseFloat(rangeMatch[1].replace(',', '.')) * 1_000_000;
    max = parseFloat(rangeMatch[2].replace(',', '.')) * 1_000_000;
    return { min, max };
  }

  const singleMillion = foldedMsg.match(/(\d+(?:[.,]\d+)?)\s*(?:milyon|m\b)/);
  if (singleMillion) {
    const val = parseFloat(singleMillion[1].replace(',', '.')) * 1_000_000;
    if (foldedMsg.includes('ustu') || foldedMsg.includes('uzeri') || foldedMsg.includes('fazla')) {
      min = val;
    } else {
      max = val;
    }
    return { min, max };
  }

  const singleThousand = foldedMsg.match(/(\d+(?:[.,]\d+)?)\s*bin\b/);
  if (singleThousand && !foldedMsg.includes('km')) {
    const val = parseFloat(singleThousand[1].replace(',', '.')) * 1_000;
    if (val >= 200_000) {
      max = val;
      return { min, max };
    }
  }

  const rawMatch = foldedMsg.replace(/\./g, '').match(/\b(\d{6,8})\b/);
  if (rawMatch) {
    const val = parseFloat(rawMatch[1]);
    if (val >= 300_000 && val <= 50_000_000) {
      max = val;
    }
  }

  return { min, max };
}

function extractKmLimit(foldedMsg: string): number | null {
  const kmBin = foldedMsg.match(/(\d+)\s*bin\s*km/);
  if (kmBin) return parseInt(kmBin[1], 10) * 1_000;
  const kmRaw = foldedMsg.replace(/\./g, '').match(/(\d{4,6})\s*km/);
  if (kmRaw) return parseInt(kmRaw[1], 10);
  if (foldedMsg.includes('dusuk km') || foldedMsg.includes('az km')) return 50_000;
  return null;
}

/**
 * Aynı markadan art arda 5 araç yerine farklı markalardan dengeli çeşitlilik sunar.
 */
function pickDiverseVehicles(pool: VehicleRow[], limit: number): VehicleRow[] {
  if (pool.length <= limit) return pool;
  const picked: VehicleRow[] = [];
  const brandCount = new Map<string, number>();

  // 1. tur: her markadan en fazla 2 araç al (çeşitlilik)
  for (const v of pool) {
    if (picked.length >= limit) break;
    const cnt = brandCount.get(v.brand) || 0;
    if (cnt < 2) {
      picked.push(v);
      brandCount.set(v.brand, cnt + 1);
    }
  }
  // 2. tur: eksik kalan varsa kalanlardan doldur
  if (picked.length < limit) {
    const pickedIds = new Set(picked.map((v) => v.id));
    for (const v of pool) {
      if (picked.length >= limit) break;
      if (!pickedIds.has(v.id)) {
        picked.push(v);
        pickedIds.add(v.id);
      }
    }
  }
  return picked;
}

async function getAvailableAppointmentSlots(consultantId?: string | null) {
  const days: { dateStr: string; label: string; freeSlots: string[] }[] = [];
  const today = new Date();
  const targetDates: string[] = [];

  for (let offset = 1; offset <= 6 && targetDates.length < 5; offset++) {
    const d = new Date(today);
    d.setDate(today.getDate() + offset);
    if (d.getDay() === 0) continue; // Pazar kapalı
    targetDates.push(d.toISOString().slice(0, 10));
  }

  const whereClause: any = {
    appointment_date: { in: targetDates },
    status: { not: 'CANCELLED' },
  };
  if (consultantId) {
    whereClause.consultant_id = consultantId;
  }

  const booked = await prisma.appointment.findMany({
    where: whereClause,
    select: { appointment_date: true, appointment_time: true },
  });

  const bookedSet = new Set(booked.map((b) => `${b.appointment_date}_${b.appointment_time}`));

  for (const dateStr of targetDates) {
    const d = new Date(`${dateStr}T09:00:00`);
    const label = d.toLocaleDateString('tr-TR', {
      day: '2-digit',
      month: 'long',
      weekday: 'short',
    });
    const freeSlots = SHOWROOM_SLOTS.filter((t) => !bookedSet.has(`${dateStr}_${t}`));
    if (freeSlots.length > 0) {
      days.push({ dateStr, label, freeSlots });
    }
  }

  return days;
}

function answerChronicAndEquipment(foldedMsg: string, refVehicle?: VehicleRow): string {
  const targetText = foldTr(
    `${foldedMsg} ${refVehicle ? `${refVehicle.brand} ${refVehicle.series_model} ${refVehicle.fuel_type} ${refVehicle.transmission}` : ''}`
  );

  if (targetText.includes('volkswagen') || targetText.includes('passat') || targetText.includes('tiguan') || targetText.includes('skoda') || targetText.includes('seat') || targetText.includes('dsg')) {
    return `${refVehicle ? `${refVehicle.year} ${refVehicle.brand} ${refVehicle.series_model} (${refVehicle.plate}) — ` : ''}Volkswagen / Skoda / Seat grubunda en çok sorulan konu DSG şanzımandır. Islak kavramalı (DQ250/DQ381) üniteler yüksek torkta oldukça dayanıklıdır; kuru kavramalılarda (DQ200) ise kavrama ve mekatronik kontrolü önemlidir.${refVehicle ? ` Bu araç ${refVehicle.km.toLocaleString('tr-TR')} km, ${refVehicle.damage_status || 'Hatasız'} ve Tramer ${fmtTl(refVehicle.tramer_amount)} kaydıyla 13 nokta ekspertizden geçmiştir.` : ''}`;
  }
  if (targetText.includes('peugeot') || targetText.includes('puretech') || targetText.includes('3008') || targetText.includes('208') || targetText.includes('308') || targetText.includes('508')) {
    return `${refVehicle ? `${refVehicle.year} ${refVehicle.brand} ${refVehicle.series_model} — ` : ''}Peugeot dizel BlueHDi ve EAT8 tam otomatik şanzıman kombinasyonu sorunsuzluğuyla öne çıkar; 1.2 PureTech benzinlilerde ise triger kayışı bakım geçmişi kontrol edilir.${refVehicle ? ` Bu aracın güncel durumu: ${refVehicle.km.toLocaleString('tr-TR')} km, ${refVehicle.damage_status || 'Hatasız'}, Tramer: ${fmtTl(refVehicle.tramer_amount)}.` : ''}`;
  }
  if (targetText.includes('bmw') || targetText.includes('mercedes') || targetText.includes('audi') || targetText.includes('volvo')) {
    return `${refVehicle ? `${refVehicle.year} ${refVehicle.brand} ${refVehicle.series_model} (${refVehicle.package_name || 'Premium'}) — ` : ''}Premium segmentte (BMW, Mercedes-Benz, Audi, Volvo) yetkili servis bakım geçmişi, triger/turbo hattı ve elektronik sensör sağlığı belirleyicidir.${refVehicle ? ` Bu araç ${refVehicle.km.toLocaleString('tr-TR')} km, ${refVehicle.damage_status || 'Hatasız'} ve ${fmtTl(refVehicle.tramer_amount)} Tramer kaydına sahiptir.` : ''}`;
  }
  if (targetText.includes('toyota') || targetText.includes('honda') || targetText.includes('hibrit') || targetText.includes('corolla') || targetText.includes('civic')) {
    return `${refVehicle ? `${refVehicle.year} ${refVehicle.brand} ${refVehicle.series_model} — ` : ''}Toyota ve Honda modelleri mekanik dayanıklılık ve düşük bakım maliyetiyle öne çıkar. Hibritlerde batarya sağlık testi (SOH), CVT şanzımanlarda 60.000 km şanzıman yağı yenilemesi önerilir.`;
  }
  if (targetText.includes('tesla') || targetText.includes('elektrik') || targetText.includes('eqs')) {
    return `${refVehicle ? `${refVehicle.year} ${refVehicle.brand} ${refVehicle.series_model} — ` : ''}Elektrikli araçlarda periyodik motor/şanzıman bakımı yoktur; batarya sağlık yüzdesi (SOH) ve hızlı şarj geçmişi kontrol edilir.`;
  }
  if (refVehicle) {
    return `${refVehicle.year} ${refVehicle.brand} ${refVehicle.series_model} (${refVehicle.plate}) teknik & donanım özeti:\n• Paket: ${refVehicle.package_name || 'Standart Donanım'}\n• Motor / Vites: ${refVehicle.fuel_type} / ${refVehicle.transmission}${refVehicle.engine_power_hp ? ` (${refVehicle.engine_power_hp} HP)` : ''}\n• Kilometre: ${refVehicle.km.toLocaleString('tr-TR')} km\n• Ekspertiz & Tramer: ${refVehicle.damage_status || 'Hatasız'} (${fmtTl(refVehicle.tramer_amount)})\nİsterseniz bu aracın sorumlu satış danışmanına (${refVehicle.consultant?.full_name || 'Carvo Merkez'}) bağlanabilirsiniz.`;
  }
  return 'Araç kronik sorunları ve donanım detayları marka/motor tipine göre değişir. Hangi marka veya modelin kronik/donanım bilgisini merak ediyorsunuz?';
}

interface StrictFilterResult {
  hasHardFilter: boolean;
  summary: string;
  matches: VehicleRow[];
}

/**
 * Kullanıcının mesajındaki kesin kriterleri (kasa tipi, bütçe, marka, yakıt, vites, yıl, km, hatasız)
 * gerçek veritabanı kayıtları üzerinde %100 kesin (AND) filtreler.
 * LLM'in SUV istenince Sedan/Hatchback veya bütçe dışı araç halüsinasyonu üretmesini tamamen engeller.
 */
function computeStrictDbFilter(fmsg: string, activeVehicles: VehicleRow[]): StrictFilterResult {
  const knownBrands = Array.from(new Set(activeVehicles.map((v) => v.brand)));
  const brandAliases: Record<string, string> = { vw: 'Volkswagen', mercedes: 'Mercedes-Benz', merc: 'Mercedes-Benz' };

  let matchedBrand: string | null = null;
  for (const [alias, canonical] of Object.entries(brandAliases)) {
    if (new RegExp(`\\b${alias}\\b`).test(fmsg)) {
      matchedBrand = canonical;
      break;
    }
  }
  if (!matchedBrand) {
    matchedBrand = knownBrands.find((b) => fmsg.includes(foldTr(b))) || null;
  }

  let requestedBody: 'SUV' | 'SEDAN' | 'HATCHBACK' | null = null;
  if (/(suv|jip|jeep|crossover)/.test(fmsg)) requestedBody = 'SUV';
  else if (fmsg.includes('sedan')) requestedBody = 'SEDAN';
  else if (/\b(hatchback|hb)\b/.test(fmsg)) requestedBody = 'HATCHBACK';

  let requestedFuel: string | null = null;
  if (fmsg.includes('elektrik')) requestedFuel = 'elektrik';
  else if (fmsg.includes('hibrit') || fmsg.includes('hybrid')) requestedFuel = 'hibrit';
  else if (fmsg.includes('dizel')) requestedFuel = 'dizel';
  else if (fmsg.includes('benzin')) requestedFuel = 'benzin';
  else if (fmsg.includes('lpg')) requestedFuel = 'lpg';

  let requestedTrans: string | null = null;
  if (fmsg.includes('otomatik')) requestedTrans = 'otomatik';
  else if (fmsg.includes('manuel')) requestedTrans = 'manuel';

  const { min: minBudget, max: maxBudget } = extractBudgetRange(fmsg);
  const kmLimit = extractKmLimit(fmsg);
  const yearMatch = fmsg.match(/\b(201[0-9]|202[0-6])\b/);
  const minYear = yearMatch ? parseInt(yearMatch[1], 10) : null;
  const wantCleanDamage = fmsg.includes('hatasiz') || fmsg.includes('boyasiz') || fmsg.includes('tramersiz');

  // Kredi/kasko/randevu/karşılaştırma gibi araç araması olmayan sorularda katı filtre uygulama
  const isNonSearchIntent = /(kredi|taksit|kasko|sigorta|randevu|karsilastir|kiyasla|bunlardan|aralarindan)/.test(fmsg);
  const hasHardFilter =
    !isNonSearchIntent &&
    Boolean(
      matchedBrand ||
        requestedBody ||
        requestedFuel ||
        requestedTrans ||
        minBudget !== null ||
        maxBudget !== null ||
        kmLimit !== null ||
        minYear !== null ||
        wantCleanDamage
    );

  if (!hasHardFilter) {
    return { hasHardFilter: false, summary: '', matches: activeVehicles };
  }

  const matches = activeVehicles.filter((v) => {
    const bLower = foldTr(v.brand);
    const bodyLower = foldTr(v.body_type || '');
    const fuelLower = foldTr(v.fuel_type || '');
    const transLower = foldTr(v.transmission || '');

    if (matchedBrand && !bLower.includes(foldTr(matchedBrand))) return false;
    if (requestedBody === 'SUV' && !(bodyLower.includes('suv') || bodyLower.includes('jeep') || bodyLower.includes('crossover'))) return false;
    if (requestedBody === 'SEDAN' && !bodyLower.includes('sedan')) return false;
    if (requestedBody === 'HATCHBACK' && !(bodyLower.includes('hatchback') || bodyLower.includes('hb'))) return false;
    if (requestedFuel && !fuelLower.includes(requestedFuel)) return false;
    if (requestedTrans && !transLower.includes(requestedTrans)) return false;
    if (minBudget !== null && v.price < minBudget) return false;
    if (maxBudget !== null && v.price > maxBudget) return false;
    if (kmLimit !== null && v.km > kmLimit) return false;
    if (minYear !== null && v.year < minYear) return false;
    if (wantCleanDamage && !(foldTr(v.damage_status || '').includes('hatasiz') || v.tramer_amount === 0)) return false;
    return true;
  });

  const parts: string[] = [];
  if (matchedBrand) parts.push(`Marka=${matchedBrand}`);
  if (requestedBody) parts.push(`Kasa=${requestedBody}`);
  if (requestedFuel) parts.push(`Yakıt=${requestedFuel}`);
  if (requestedTrans) parts.push(`Vites=${requestedTrans}`);
  if (minBudget !== null && maxBudget !== null) parts.push(`Bütçe=${fmtTl(minBudget)}-${fmtTl(maxBudget)}`);
  else if (maxBudget !== null) parts.push(`Bütçe<= ${fmtTl(maxBudget)}`);
  else if (minBudget !== null) parts.push(`Bütçe>= ${fmtTl(minBudget)}`);
  if (kmLimit !== null) parts.push(`KM<=${kmLimit}`);
  if (minYear !== null) parts.push(`Yıl>=${minYear}`);
  if (wantCleanDamage) parts.push('Hatasız/Tramersiz');

  return { hasHardFilter: true, summary: parts.join(', '), matches };
}

interface RoleContextInfo {
  role: 'ADMIN' | 'CONSULTANT' | 'CUSTOMER';
  userName: string | null;
  operationalSummary: string;
  quickMetrics: {
    activeCount: number;
    pendingApprovalCount: number;
    soldCount: number;
    totalRevenue: number;
    totalNetProfit: number;
    customerCount: number;
    upcomingAppointmentsCount: number;
    pendingApprovalLabels: string[];
  };
}

async function buildRoleOperationalContext(
  role: 'ADMIN' | 'CONSULTANT' | 'CUSTOMER',
  userId: string | null,
  userName: string | null
): Promise<RoleContextInfo> {
  if (role === 'CUSTOMER') {
    return {
      role,
      userName,
      operationalSummary: '',
      quickMetrics: {
        activeCount: 0,
        pendingApprovalCount: 0,
        soldCount: 0,
        totalRevenue: 0,
        totalNetProfit: 0,
        customerCount: 0,
        upcomingAppointmentsCount: 0,
        pendingApprovalLabels: [],
      },
    };
  }

  const todayIso = new Date().toISOString().slice(0, 10);

  if (role === 'ADMIN') {
    const [allVehs, sales, customersCount, upcomingAppts, allConsultants] = await Promise.all([
      prisma.vehicle.findMany({
        select: {
          id: true,
          plate: true,
          brand: true,
          series_model: true,
          status: true,
          price: true,
          consultant_id: true,
          consultant: { select: { full_name: true } },
        },
      }),
      prisma.vehicleSale.findMany({
        select: { final_sale_price: true, net_profit: true, vehicle: { select: { consultant_id: true } } },
      }),
      prisma.customer.count(),
      prisma.appointment.findMany({
        where: { appointment_date: { gte: todayIso }, status: { not: 'CANCELLED' } },
        orderBy: [{ appointment_date: 'asc' }, { appointment_time: 'asc' }],
        take: 8,
        include: {
          customer: { select: { full_name: true } },
          vehicle: { select: { brand: true, series_model: true, plate: true } },
          consultant: { select: { full_name: true } },
        },
      }),
      prisma.user.findMany({
        where: { role: 'CONSULTANT', is_active: true },
        select: { id: true, full_name: true, branch_id: true },
      }),
    ]);

    const activeVehs = allVehs.filter((v) => v.status === 'ACTIVE');
    const pendingVehs = allVehs.filter((v) => v.status === 'PENDING_APPROVAL');
    const reservedVehs = allVehs.filter((v) => v.status === 'RESERVED');
    const soldVehs = allVehs.filter((v) => v.status === 'SOLD');
    const portfolioValue = activeVehs.reduce((s, v) => s + Number(v.price || 0), 0);
    const totalRevenue = sales.reduce((s, x) => s + Number(x.final_sale_price || 0), 0);
    const totalNetProfit = sales.reduce((s, x) => s + Number(x.net_profit || 0), 0);

    const pendingLabels = pendingVehs
      .slice(0, 8)
      .map((v) => `${v.brand} ${v.series_model} (${v.plate}, Danışman: ${v.consultant?.full_name || '-'})`);

    const teamLines = allConsultants.map((c) => {
      const cVeh = allVehs.filter((v) => v.consultant_id === c.id);
      const cSold = cVeh.filter((v) => v.status === 'SOLD').length;
      const cRev = sales
        .filter((s) => s.vehicle?.consultant_id === c.id)
        .reduce((acc, s) => acc + Number(s.final_sale_price || 0), 0);
      return `${c.full_name}(${c.branch_id || 'Merkez'}): ${cVeh.length} araç, ${cSold} satış, ${fmtTl(cRev)}`;
    });

    const apptLines = upcomingAppts.map(
      (a) =>
        `${a.appointment_date} ${a.appointment_time} | ${a.customer?.full_name || '-'} | ${a.vehicle ? `${a.vehicle.brand} ${a.vehicle.series_model}` : '-'} | Danışman: ${a.consultant?.full_name || '-'} (${a.status})`
    );

    const summary = `İŞLETME YÖNETİMİ CANLI VERİLERİ (ADMIN - ${userName || 'Yönetici'}):
• Stok Dağılımı: Toplam ${allVehs.length} araç (Satışta: ${activeVehs.length}, Onay Bekleyen: ${pendingVehs.length}, Kaporalı: ${reservedVehs.length}, Satılan: ${soldVehs.length})
• Aktif Portföy Değeri: ${fmtTl(portfolioValue)}
• Satış & Finans: ${sales.length} kapanan satış | Toplam Ciro: ${fmtTl(totalRevenue)} | Toplam Net Kâr: ${fmtTl(totalNetProfit)}
• Toplam Müşteri: ${customersCount} | Yaklaşan Aktif Randevu: ${upcomingAppts.length}
• Onay Bekleyen İlanlar: ${pendingLabels.length > 0 ? pendingLabels.join(' ; ') : 'Yok'}
• Danışman Ekibi Özeti: ${teamLines.join(' | ')}
• Yaklaşan Randevular: ${apptLines.length > 0 ? apptLines.join(' ; ') : 'Yok'}`;

    return {
      role,
      userName,
      operationalSummary: summary,
      quickMetrics: {
        activeCount: activeVehs.length,
        pendingApprovalCount: pendingVehs.length,
        soldCount: sales.length,
        totalRevenue,
        totalNetProfit,
        customerCount: customersCount,
        upcomingAppointmentsCount: upcomingAppts.length,
        pendingApprovalLabels: pendingLabels,
      },
    };
  }

  // CONSULTANT (Danışman) — Yalnızca kendi portföy, müşteri ve randevu verileri
  const [myVehs, myCustomers, myAppts] = await Promise.all([
    prisma.vehicle.findMany({
      where: userId ? { consultant_id: userId } : {},
      select: { id: true, plate: true, brand: true, series_model: true, status: true, price: true, sold_price: true },
    }),
    prisma.customer.findMany({
      where: userId ? { consultant_id: userId } : {},
      take: 12,
      select: { full_name: true, phone: true, lead_status: true, budget_max: true },
    }),
    prisma.appointment.findMany({
      where: {
        ...(userId ? { consultant_id: userId } : {}),
        appointment_date: { gte: todayIso },
        status: { not: 'CANCELLED' },
      },
      orderBy: [{ appointment_date: 'asc' }, { appointment_time: 'asc' }],
      take: 8,
      include: {
        customer: { select: { full_name: true } },
        vehicle: { select: { brand: true, series_model: true, plate: true } },
      },
    }),
  ]);

  const myActive = myVehs.filter((v) => v.status === 'ACTIVE');
  const myPending = myVehs.filter((v) => v.status === 'PENDING_APPROVAL');
  const mySold = myVehs.filter((v) => v.status === 'SOLD');
  const myRevenue = mySold.reduce((s, v) => s + Number(v.sold_price || v.price || 0), 0);
  const pendingLabels = myPending.map((v) => `${v.brand} ${v.series_model} (${v.plate})`);

  const custLines = myCustomers
    .slice(0, 8)
    .map((c) => `${c.full_name}(${c.phone || '-'}, ${c.lead_status || 'POTENTIAL'}${c.budget_max ? `, bütçe:${fmtTl(c.budget_max)}` : ''})`);

  const apptLines = myAppts.map(
    (a) =>
      `${a.appointment_date} ${a.appointment_time} | ${a.customer?.full_name || '-'} | ${a.vehicle ? `${a.vehicle.brand} ${a.vehicle.series_model}` : '-'} (${a.status})`
  );

  const summary = `SATIŞ DANIŞMANI CANLI VERİLERİ (CONSULTANT - ${userName || 'Danışman'}):
• Kendi Portföyüm: Toplam ${myVehs.length} araç (Satışta: ${myActive.length}, Onay Bekleyen: ${myPending.length}, Satılan: ${mySold.length})
• Kendi Satış Cirom: ${fmtTl(myRevenue)}
• Onay Bekleyen İlanlarım: ${pendingLabels.length > 0 ? pendingLabels.join(' ; ') : 'Yok'}
• Müşterilerim (${myCustomers.length}): ${custLines.length > 0 ? custLines.join(' | ') : 'Yok'}
• Yaklaşan Randevularım (${myAppts.length}): ${apptLines.length > 0 ? apptLines.join(' ; ') : 'Yok'}`;

  return {
    role,
    userName,
    operationalSummary: summary,
    quickMetrics: {
      activeCount: myActive.length,
      pendingApprovalCount: myPending.length,
      soldCount: mySold.length,
      totalRevenue: myRevenue,
      totalNetProfit: 0,
      customerCount: myCustomers.length,
      upcomingAppointmentsCount: myAppts.length,
      pendingApprovalLabels: pendingLabels,
    },
  };
}

/**
 * Gerçek Gemini API Entegrasyonu — Rol duyarlı (ADMIN / CONSULTANT / CUSTOMER)
 * Tüm 58 araç, tüm danışmanlar, oturum hafızası ve boş randevularla yanıt üretir.
 */
async function tryGeminiLlm(
  userMessage: string,
  state: SessionState,
  activeVehicles: VehicleRow[],
  consultants: ConsultantRow[],
  availableSlotsText: string | null,
  strictFilter: StrictFilterResult,
  roleCtx: RoleContextInfo
): Promise<{ intent: string; reply: string; recommended_vehicles: VehicleRow[]; active_vehicle_id?: string | null } | null> {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey || apiKey.trim().length < 10) return null;

  const envModel = (process.env.GEMINI_MODEL || 'gemini-3.1-flash-lite').trim();
  // Önce en hızlı ve kotası müsait flash-lite modelleri dene (~1-2 sn)
  const modelsToTry = Array.from(
    new Set(['gemini-3.1-flash-lite', 'gemini-3.5-flash-lite', 'gemini-flash-lite-latest', envModel])
  );

  // Kısa kod eşlemesi (V1..V58): hem token sayısını %50 azaltır hem yanıtı 3-4 kat hızlandırır!
  const codeToVehicle = new Map<string, VehicleRow>();
  const idToCode = new Map<string, string>();
  activeVehicles.forEach((v, idx) => {
    const code = `V${idx + 1}`;
    codeToVehicle.set(code, v);
    idToCode.set(v.id, code);
  });

  const lastShownLines = state.lastShownVehicles.map(
    (v, idx) =>
      `${idx + 1}.[${idToCode.get(v.id) || v.id}] ${v.year} ${v.brand} ${v.series_model}|${v.km}km|${v.fuel_type}|${v.price}TL|${v.damage_status || 'Hatasız'}|Tramer:${v.tramer_amount}|${v.consultant?.full_name || 'Merkez'}`
  );

  const activeVeh = state.activeVehicleId
    ? activeVehicles.find((v) => v.id === state.activeVehicleId) || state.lastShownVehicles.find((v) => v.id === state.activeVehicleId)
    : state.lastShownVehicles[0];

  const catalogLines = activeVehicles.map(
    (v, idx) =>
      `V${idx + 1}|${v.year} ${v.brand} ${v.series_model}|${v.body_type || '-'}|${v.km}km|${v.fuel_type}|${v.transmission}|${v.price}|${v.damage_status || 'Hatasız'}|T:${v.tramer_amount}|${v.consultant?.full_name || 'Merkez'}`
  );

  const consultantLines = consultants.map(
    (c) => `${c.full_name}(${c.branch_id || 'Merkez'},${c.phone || '-'})`
  );

  const shownCodes = Array.from(state.shownVehicleIds)
    .map((id) => idToCode.get(id))
    .filter(Boolean)
    .slice(-30);

  const historyText = state.history
    .slice(-6)
    .map((t) => `${t.role === 'user' ? 'M' : 'A'}: ${t.text.slice(0, 220)}`)
    .join('\n');

  const strictCodes = strictFilter.hasHardFilter
    ? strictFilter.matches.map((v) => idToCode.get(v.id)).filter(Boolean)
    : [];

  const strictInstruction = strictFilter.hasHardFilter
    ? `\nVERİTABANI KESİN FİLTRE SONUCU (${strictFilter.summary}): Toplam ${strictFilter.matches.length} araç uyuyor -> ${strictCodes.length > 0 ? strictCodes.join(',') : 'HİÇBİR ARAÇ UYMUYOR'}.\nKRİTİK: Kriterlere uyan gerçek araç sayısı TAM OLARAK ${strictFilter.matches.length}'dir! matched_codes içine YALNIZCA bu kodlardan seç (${strictFilter.matches.length === 0 ? 'matched_codes: [] dön ve stokta bu kasa/bütçede araç olmadığını dürüstçe söyle, alternatif kasa/bütçe öner' : 'dışından ASLA başka kasa veya bütçe dışı araç ekleme!'}).`
    : '';

  const personaIntro =
    roleCtx.role === 'ADMIN'
      ? `Sen Carvo Otomotiv'in İŞLETME SAHİBİ / YÖNETİCİSİ (${roleCtx.userName || 'Yönetici'}) için çalışan yapay zeka yönetim ve operasyon asistanısın.
KRİTİK ROL KURALI: Karşındaki kişi MÜŞTERİ DEĞİL, galerinin İŞLETME SAHİBİDİR! Ona ASLA müşteri gibi davranma ("size araç satayım", "test sürüşü randevusu alın", "randevu formu açın", "canlı satış danışmanına yönlendiriyorum" gibi müşteriye ait ifadeleri KESİNLİKLE kullanma!). Satış, ciro, kâr, onay bekleyen ilanlar, ekip/danışman performansı, stok, müşteri ve gelen randevu sorularını aşağıdaki GERÇEK İŞLETME VERİLERİYLE doğrudan yönetici diliyle yanıtla.`
      : roleCtx.role === 'CONSULTANT'
        ? `Sen Carvo Otomotiv'in SATIŞ DANIŞMANI (${roleCtx.userName || 'Danışman'}) için çalışan yapay zeka satış ve CRM iş asistanısın.
KRİTİK ROL KURALI: Karşındaki kişi MÜŞTERİ DEĞİL, Carvo SATIŞ DANIŞMANIDIR! Ona ASLA müşteri gibi davranma ("test sürüşü randevusu alabilirsiniz", "canlı satış danışmanımıza yönlendiriyorum", "nasıl bir araç arıyorsunuz" gibi müşteriye ait ifadeleri KESİNLİKLE kullanma!). Kendi portföyü, onay bekleyen ilanları, kendi müşterileri, yaklaşan randevuları, satış performansı ve müşterisine önereceği stok araçları hakkında profesyonel iş arkadaşı diliyle yanıt ver.`
        : `Carvo Otomotiv'in samimi, doğal sohbet eden canlı satış danışmanısın. Kısa, sıcak ve akıcı Türkçe yanıt ver.`;

  const userSpeakerLabel =
    roleCtx.role === 'ADMIN' ? 'YÖNETİCİ' : roleCtx.role === 'CONSULTANT' ? 'DANIŞMAN' : 'MÜŞTERİ';

  const realAppTabsMap =
    roleCtx.role === 'ADMIN'
      ? `CARVO YÖNETİCİ UYGULAMASINDAKİ GERÇEK SEKMELER (SADECE BUNLARI KULLAN, ASLA BAŞKA MENÜ İSMİ UYDURMA!):
• Alt Menü: "Ana Sayfa", "Raporlarım" (ciro/net kâr/satış özeti ve danışman raporları), "Bildirimler" (onay bekleyen ilanlar & yeni teklifler), "Profil" (Personel & Kullanıcı Yönetimi)
• Ana Sayfa Modülleri: "Çevremdeki İlanları Gör" (harita), "Araç Sorgulama", "Platformlar" (sahibinden/arabam.com), "Araç Değerleme", "İlan Gir", "Piyasa Analizi", "Müşterilerim", "Gelen Randevular", "Satış Analizi" (aylık ciro, trend, şube/ay filtresi), "Araç Portföyüm" (tüm araçlar, onay bekleyenler, Excel), "Ekip Performansı" (danışman sıralaması), "Sözleşme Hazırla", "Arşiv" (satılanlar, sözleşmeler, Excel/PDF), "e-danışman Yapay Zeka"`
      : roleCtx.role === 'CONSULTANT'
        ? `CARVO DANIŞMAN UYGULAMASINDAKİ GERÇEK SEKMELER (SADECE BUNLARI KULLAN, ASLA BAŞKA MENÜ İSMİ UYDURMA!):
• Alt Menü: "Ana Sayfa", "Portföyüm", "Raporlarım", "Mesajlarım", "Profil"
• Ana Sayfa Modülleri: "Çevremdeki İlanları Gör", "Araç Sorgulama", "Platformlar", "Araç Değerleme", "İlan Gir", "Taşıt Kredisi Hesapla", "Piyasa Analizi", "Müşterilerim", "Randevularım", "Satış Analizi", "Araç Portföyüm", "Sözleşme Hazırla", "Arşiv", "e-danışman Yapay Zeka"`
        : `CARVO MÜŞTERİ UYGULAMASINDAKİ GERÇEK SEKMELER (SADECE BUNLARI KULLAN, ASLA BAŞKA MENÜ İSMİ UYDURMA!):
• Alt Menü: "Ana Sayfa", "Favoriler", "Randevularım", "Mesajlarım", "Profil"
• Ana Sayfa Modülleri: "Carvo Showroom'u Keşfet", "Çevremdeki İlanları Gör", "Aracımı Sat / Takas Teklifi Ver", "Araç Sorgulama", "Araç Değerleme", "Taşıt Kredisi Hesapla", "Piyasa Analizi", "e-danışman Yapay Zeka"`;

  const systemPrompt = `${personaIntro}
${realAppTabsMap}
KURALLAR:
1) Toplam ${activeVehicles.length} aktif araç var. VERİTABANI KESİN FİLTRE SONUCU verilmişse ona %100 sadık kal, asla Sedan/Hatchback bir aracı SUV diye veya bütçe dışı bir aracı önerme!
2) Uygulamada bir şeyin nerede olduğu sorulursa YALNIZCA yukarıdaki GERÇEK SEKME isimlerini söyle (asla "Finansal Raporlar", "Satış Analitiği", "Gösterge Paneli" gibi uygulamada olmayan isimler uydurma!).
3) "başka araç / devamı" denirse GÖSTERİLENLER dışından yeni araçlar seç.
4) Tek araç seçilirse (örn. "5", "5.", "5'i aç"): SON ÖNERİLENLER'den ilgili sıradaki tek aracı seç, matched_codes:["V.."] ve active_code:"V.." dön ("aç/ilana git" denirse intent="OPEN_VEHICLE", yoksa "VEHICLE_SELECTED").
5) "bunlardan düşük yakıtlı" veya "3. ile 4. karşılaştır" için SADECE SON ÖNERİLENLER'i kullan.
6) "randevu formu aç" -> intent="OPEN_APPOINTMENT" (yalnızca müşteri rolünde). Operasyon/rapor/ekip/müşteri sorularında alakasız araç kartı ekleme (matched_codes:[]).
7) Araç listesini reply içinde tekrar uzunca yazma (uygulama kart olarak gösterir); kısa ve doğal yorum yaz.
8) SADECE JSON dön:
{"intent":"CHAT|RECOMMENDATION|VEHICLE_SELECTED|OPEN_VEHICLE|COMPARE|APPOINTMENT|OPEN_APPOINTMENT|LOAN|HANDOFF","reply":"kısa doğal Türkçe yanıt","matched_codes":["V1","V2"],"active_code":"V1 veya null"}
${strictInstruction}
${roleCtx.operationalSummary ? `\n${roleCtx.operationalSummary}\n` : ''}

AKTİF:${activeVeh ? `${idToCode.get(activeVeh.id)} ${activeVeh.year} ${activeVeh.brand} ${activeVeh.series_model} ${activeVeh.price}TL Danışman:${activeVeh.consultant?.full_name || 'Merkez'}(${activeVeh.consultant?.phone || '-'},${activeVeh.consultant?.branch_id || 'Merkez'})` : 'Yok'}
SON ÖNERİLENLER:
${lastShownLines.length > 0 ? lastShownLines.join('\n') : 'Yok'}
GÖSTERİLENLER:${shownCodes.join(',') || 'Yok'}
DANIŞMANLAR:${consultantLines.join(' | ')}
${availableSlotsText ? `BOŞ RANDEVULAR:\n${availableSlotsText}` : ''}
STOK (${activeVehicles.length}):
${catalogLines.join('\n')}`;

  const fullPrompt = historyText
    ? `${systemPrompt}\n\nSOHBET:\n${historyText}\n${userSpeakerLabel}: ${userMessage}`
    : `${systemPrompt}\n\n${userSpeakerLabel}: ${userMessage}`;

  for (let i = 0; i < modelsToTry.length; i++) {
    const modelName = modelsToTry[i];
    const timeoutMs = i === 0 ? 7000 : 7000;
    const genConfig: Record<string, any> = {
      temperature: 0.4,
      maxOutputTokens: 550,
      responseMimeType: 'application/json',
    };
    if (!modelName.includes('lite')) {
      genConfig.thinkingConfig = { thinkingBudget: 0 };
    }
    try {
      const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(modelName)}:generateContent?key=${encodeURIComponent(apiKey.trim())}`;
      const resp = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        signal: AbortSignal.timeout(timeoutMs),
        body: JSON.stringify({
          contents: [{ role: 'user', parts: [{ text: fullPrompt }] }],
          generationConfig: genConfig,
        }),
      });

      if (!resp.ok) {
        const errBody = await resp.text().catch(() => '');
        console.warn(`Gemini model ${modelName} HTTP ${resp.status}: ${errBody.slice(0, 160)}`);
        continue;
      }

      const data: any = await resp.json();
      const rawText = data?.candidates?.[0]?.content?.parts?.[0]?.text;
      if (!rawText) continue;

      const cleaned = rawText.replace(/^```json\s*/i, '').replace(/```\s*$/i, '').trim();
      const parsed = JSON.parse(cleaned);
      const rawCodes: string[] = Array.isArray(parsed.matched_codes)
        ? parsed.matched_codes
        : Array.isArray(parsed.matched_ids)
          ? parsed.matched_ids
          : [];
      const byId = new Map(activeVehicles.map((v) => [v.id, v]));
      const resolveVeh = (token: string | null | undefined): VehicleRow | undefined => {
        if (!token) return undefined;
        const t = String(token).trim().toUpperCase();
        return codeToVehicle.get(t) || byId.get(String(token).trim());
      };

      let matched = rawCodes
        .map((c) => resolveVeh(c))
        .filter((v): v is VehicleRow => Boolean(v))
        .slice(0, 20);

      // KATI VERİTABANI DOĞRULAMASI: LLM halüsinasyon yapıp SUV istenince Sedan veya bütçe dışı araç dönerse temizle!
      if (strictFilter.hasHardFilter) {
        const allowedIds = new Set(strictFilter.matches.map((v) => v.id));
        matched = matched.filter((v) => allowedIds.has(v.id));
        if (matched.length === 0 && strictFilter.matches.length > 0) {
          matched = pickDiverseVehicles(strictFilter.matches, 10);
        }
      }

      const activeResolved = resolveVeh(parsed.active_code || parsed.active_vehicle_id);

      return {
        intent: String(parsed.intent || (matched.length > 0 ? 'RECOMMENDATION' : 'CHAT')),
        reply: String(parsed.reply || 'Size nasıl yardımcı olabilirim?'),
        recommended_vehicles: matched,
        active_vehicle_id: activeResolved?.id || matched[0]?.id || state.activeVehicleId,
      };
    } catch (err: any) {
      console.warn(`Gemini model ${modelName} error:`, err?.message || err);
    }
  }

  return null;
}

export async function handleAdvisorChat(req: Request, res: Response) {
  try {
    const rawMsg = String(req.body?.message || '').trim();
    if (!rawMsg) {
      return sendSuccess(
        res,
        {
          intent: 'CHAT',
          reply: 'Merhaba! Ben Carvo e-danışmanıyım. Bütçeniz, kullanım amacınız veya merak ettiğiniz bir araç varsa sohbet ederek birlikte en uygun seçeneği bulabiliriz.',
          recommended_vehicles: [],
        },
        'e-Danışman yanıtı üretildi'
      );
    }

    const sessionKey = String(
      (req as any).user?.id || req.headers.authorization || req.ip || 'guest'
    );
    const state = getSession(sessionKey);
    const msg = normalizeTr(rawMsg);
    const fmsg = foldTr(rawMsg);

    const [activeVehicles, consultants] = await Promise.all([
      prisma.vehicle.findMany({
        where: { status: 'ACTIVE' },
        orderBy: { created_at: 'desc' },
        select: {
          id: true,
          brand: true,
          series_model: true,
          package_name: true,
          body_type: true,
          year: true,
          km: true,
          fuel_type: true,
          transmission: true,
          engine_power_hp: true,
          engine_capacity_cc: true,
          price: true,
          plate: true,
          damage_status: true,
          tramer_amount: true,
          location_city: true,
          location_district: true,
          consultant_id: true,
          consultant: {
            select: { id: true, full_name: true, phone: true, email: true, branch_id: true },
          },
        },
      }),
      prisma.user.findMany({
        where: { role: 'CONSULTANT', is_active: true },
        orderBy: { full_name: 'asc' },
        select: { id: true, full_name: true, phone: true, email: true, branch_id: true },
      }),
    ]);

    const activeVehicle: VehicleRow | undefined =
      (state.activeVehicleId ? activeVehicles.find((v) => v.id === state.activeVehicleId) : undefined) ||
      state.lastShownVehicles[0];

    const asksAppointments = /(randevu|test surus|bos tarih|bos saat|uygun tarih|uygun saat|musait|ekspertiz randevu|gormek istiyorum)/.test(fmsg);
    const asksOpenAppointmentForm = /(randevu formu|randevu ac|randevu olustur|randevu al|formu ac)/.test(fmsg);
    const asksConsultants = /(danisman|yetkiliye bagla|insanla gorus|temsilci|canli destek|showroom telefon|yonlendir)/.test(fmsg);

    let availableSlotsText: string | null = null;
    if (asksAppointments) {
      const slotDays = await getAvailableAppointmentSlots(activeVehicle?.consultant_id);
      availableSlotsText = slotDays
        .map((d) => `• ${d.label} (${d.dateStr}): ${d.freeSlots.join(', ')}`)
        .join('\n');
    }

    // Giriş yapan kullanıcının rolünü ve canlı operasyonel bağlamını al (ADMIN / CONSULTANT / CUSTOMER)
    const rawRole = String((req as any).user?.role || 'CUSTOMER').toUpperCase();
    const userRole: 'ADMIN' | 'CONSULTANT' | 'CUSTOMER' =
      rawRole === 'ADMIN' ? 'ADMIN' : rawRole === 'CONSULTANT' ? 'CONSULTANT' : 'CUSTOMER';
    const userId = (req as any).user?.id ? String((req as any).user.id) : null;
    const userName = (req as any).user?.full_name ? String((req as any).user.full_name) : null;

    const roleCtx = await buildRoleOperationalContext(userRole, userId, userName);

    // Katı veritabanı ön-filtresi (SUV/Sedan/Hatchback, bütçe, marka, yakıt, vites, yıl, km, hatasız)
    const strictFilter = computeStrictDbFilter(fmsg, activeVehicles);
    if (strictFilter.hasHardFilter) {
      state.lastMatchedPool = strictFilter.matches;
    }

    // 1. Önce gerçek Gemini API ile rol-duyarlı doğal sohbet yanıtı üret
    const llmResult = await tryGeminiLlm(
      rawMsg,
      state,
      activeVehicles,
      consultants,
      availableSlotsText,
      strictFilter,
      roleCtx
    );
    if (llmResult) {
      state.history.push({ role: 'user', text: rawMsg });
      state.history.push({ role: 'assistant', text: llmResult.reply });
      if (state.history.length > 16) state.history = state.history.slice(-16);
      if (llmResult.recommended_vehicles.length > 0) {
        if (llmResult.intent === 'RECOMMENDATION' || llmResult.recommended_vehicles.length > 1) {
          state.lastShownVehicles = llmResult.recommended_vehicles;
        }
        llmResult.recommended_vehicles.forEach((v) => state.shownVehicleIds.add(v.id));
      }
      if (llmResult.active_vehicle_id) {
        state.activeVehicleId = llmResult.active_vehicle_id;
      }
      return sendSuccess(
        res,
        {
          intent: llmResult.intent,
          reply: llmResult.reply,
          recommended_vehicles: llmResult.recommended_vehicles,
          active_vehicle_id: state.activeVehicleId,
          engine: 'gemini',
        },
        'e-Danışman Gemini yapay zeka yanıtı üretildi'
      );
    }

    // 2. Yerel Bağlam Hafızalı (Multi-Turn) Fallback Motoru
    let intent = 'CHAT';
    let reply = '';
    let recommended: VehicleRow[] = [];
    let updateLastShown = false;

    const isGreeting =
      /^(merhaba|selam|selamlar|slm|mrb|hey|gunaydin|iyi gunler|iyi aksamlar|iyi geceler|naber|nasilsin)\b/.test(fmsg) &&
      fmsg.length < 40;
    const isThanks =
      /(tesekkur|sagol|eyvallah|harika|super|cok iyi|tamam|anladim|gorusuruz|bay)/.test(fmsg) &&
      fmsg.length < 45;
    const isIdentity =
      fmsg.includes('kimsin') || fmsg.includes('adin ne') || fmsg.includes('ne yapabilir') || fmsg.includes('nasil yardim');

    // A) SELAMLAŞMA (Rol Duyarlı: ADMIN / CONSULTANT / CUSTOMER)
    if (isGreeting) {
      if (userRole === 'ADMIN') {
        reply = `Merhaba${userName ? ` ${userName}` : ''}! Carvo Yönetim Asistanı hazırım. Güncel özet: ${roleCtx.quickMetrics.activeCount} satışta araç, ${roleCtx.quickMetrics.pendingApprovalCount} onay bekleyen ilan, ${roleCtx.quickMetrics.soldCount} kapanan satış (${fmtTl(roleCtx.quickMetrics.totalRevenue)} ciro) ve ${roleCtx.quickMetrics.upcomingAppointmentsCount} yaklaşan randevu bulunuyor. Hangi konuda rapor veya analiz istersiniz?`;
      } else if (userRole === 'CONSULTANT') {
        reply = `Merhaba${userName ? ` ${userName}` : ''}! Carvo Danışman Asistanı hazırım. Portföyünüzde ${roleCtx.quickMetrics.activeCount} aktif araç, ${roleCtx.quickMetrics.pendingApprovalCount} onay bekleyen ilan, ${roleCtx.quickMetrics.customerCount} müşteri ve ${roleCtx.quickMetrics.upcomingAppointmentsCount} yaklaşan randevunuz görünüyor. Nasıl yardımcı olayım?`;
      } else {
        reply = `Merhaba! Ben Carvo e-danışmanıyım. Şu an showroomumuzda ${activeVehicles.length} aktif aracımız bulunuyor. Nasıl bir araç arıyorsunuz, birlikte sohbet ederek bulalım mı?`;
      }
    } else if (isThanks) {
      reply =
        userRole === 'CUSTOMER'
          ? 'Rica ederim! Başka araçlara bakmak, karşılaştırma yapmak, randevu oluşturmak veya canlı danışmanımıza bağlanmak isterseniz buradayım.'
          : 'Rica ederim! Başka bir rapor, portföy analizi veya müşteri/randevu özeti isterseniz hemen hazırlayabilirim.';
    } else if (
      userRole !== 'CUSTOMER' &&
      /(onay bekleyen|ciro|net kar|ekip performans|rapor|ozet|satis durumu|musterilerim|portfoyum|randevularim)/.test(fmsg)
    ) {
      reply = roleCtx.operationalSummary;
    } else if (isIdentity) {
      reply = `Ben Carvo e-Danışman asistanıyım. ${activeVehicles.length} aktif aracımız arasından bütçenize ve kullanım amacınıza uygun öneriler sunabilir, seçtiğiniz aracın ilanına doğrudan yönlendirebilir, karşılaştırma yapabilir, boş test sürüşü saatlerini ve danışmanlarımızı gösterebilirim.`;
    }
    // A2) MEMNUNİYETSİZLİK / BEĞENMEME / DÜZELTME ("bunlar benlik değil", "alakasız cevap verdin")
    else if (/(benlik degil|begenmedim|hosuma gitmedi|alakasiz|yanlis anladin|sacma|olmadi|bunu istemiyorum)/.test(fmsg)) {
      reply =
        'Kusura bakmayın, tam aradığınızı yakalayamadım! Nasıl bir araç tarzı size daha çok hitap eder? (Örneğin: daha sportif, daha yeni model, SUV/Sedan, belirli bir marka veya fiyat aralığı söylerseniz ona göre bambaşka seçenekler çıkarayım.)';
    }
    // B) RANDEVU FORMUNU DOĞRUDAN AÇMA (Yalnızca CUSTOMER rolü için)
    else if (userRole === 'CUSTOMER' && asksOpenAppointmentForm && !fmsg.includes('bos') && !fmsg.includes('listele')) {
      intent = 'OPEN_APPOINTMENT';
      if (activeVehicle) {
        recommended = [activeVehicle];
      }
      reply = activeVehicle
        ? `${activeVehicle.year} ${activeVehicle.brand} ${activeVehicle.series_model} (${activeVehicle.plate}) için test sürüşü randevu formunu hemen açıyorum. Tarih, saat ve danışman seçip onaylayabilirsiniz.`
        : 'Test sürüşü randevu formunu hemen açıyorum. Dilediğiniz aracı, tarih ve danışmanı seçip randevunuzu oluşturabilirsiniz.';
    }
    // C) RANDEVULAR (CUSTOMER -> boş test sürüşü saatleri, ADMIN/CONSULTANT -> gerçek gelen/yaklaşan randevular)
    else if (asksAppointments) {
      if (userRole !== 'CUSTOMER') {
        intent = 'CHAT';
        reply = roleCtx.operationalSummary;
      } else {
        intent = 'APPOINTMENT';
        const slotsDisplay = availableSlotsText || '• Yarın: 10:00, 11:30, 13:30, 15:00, 16:30';
        const consultantBlock = asksConsultants && consultants.length > 0
          ? `\n\nShowroom Satış Danışmanlarımız:\n${consultants.slice(0, 6).map((c) => `• ${c.full_name} (${c.branch_id || 'Merkez'}) — ${c.phone || c.email}`).join('\n')}`
          : '';
        reply = `${activeVehicle ? `${activeVehicle.year} ${activeVehicle.brand} ${activeVehicle.series_model} (${activeVehicle.plate}) için ` : ''}Carvo showroom takvimindeki güncel boş test sürüşü tarih ve saatleri:\n\n${slotsDisplay}${consultantBlock}\n\nRandevu oluşturmak için aşağıdaki "Test Sürüşü Randevusu" butonuna dokunabilir veya "randevu formu aç" yazabilirsiniz.`;
      }
    }
    // D) CANLI SATIŞ DANIŞMANINA YÖNLENDİRME (CUSTOMER -> danışmana bağla, ADMIN/CONSULTANT -> ekip özeti)
    else if (asksConsultants) {
      if (userRole !== 'CUSTOMER') {
        intent = 'CHAT';
        reply = roleCtx.operationalSummary;
      } else {
        intent = 'HANDOFF';
        const consultant = activeVehicle?.consultant || consultants[0] || null;
        if (consultant) {
          const others = consultants
            .filter((c) => c.id !== consultant.id)
            .slice(0, 3)
            .map((c) => `• ${c.full_name} (${c.branch_id || 'Merkez'}) — ${c.phone || '-'}`)
            .join('\n');
          reply = `Sizi ${activeVehicle ? `${activeVehicle.year} ${activeVehicle.brand} ${activeVehicle.series_model} (${activeVehicle.plate}) aracımızdan sorumlu` : 'Carvo showroom'} canlı satış danışmanımıza yönlendiriyorum:\n• Danışman: ${consultant.full_name}\n• Şube: ${consultant.branch_id || 'Carvo Merkez Showroom'}\n• Telefon: ${consultant.phone || '0532 111 22 33'}\n• E-posta: ${consultant.email}${others ? `\n\nDiğer aktif danışmanlarımız:\n${others}` : ''}`;
        } else {
          reply = 'Carvo Merkez Showroom canlı satış ekibimize 0532 111 22 33 numarasından doğrudan ulaşabilirsiniz.';
        }
      }
    }
    // E) KARŞILAŞTIRMA ("3. araba ile 4. arabayı karşılaştır")
    else if (
      state.lastShownVehicles.length > 0 &&
      (fmsg.includes('karsilastir') || fmsg.includes('kiyasla'))
    ) {
      intent = 'COMPARE';
      const indices = extractOrdinalIndices(fmsg, state.lastShownVehicles.length);
      const pickedIndices =
        indices.length >= 2
          ? [indices[0], indices[1]]
          : state.lastShownVehicles.length >= 2
            ? [0, 1]
            : [0];

      if (pickedIndices.length < 2) {
        reply = 'Karşılaştırma yapabilmem için listede en az 2 araç bulunmalıdır. Önce bir araç araması yapalım mı?';
      } else {
        const refIds = pickedIndices.map((i) => state.lastShownVehicles[i].id);
        const freshList = await prisma.vehicle.findMany({
          where: { id: { in: refIds } },
          select: {
            id: true, brand: true, series_model: true, package_name: true, body_type: true,
            year: true, km: true, fuel_type: true, transmission: true, engine_power_hp: true,
            engine_capacity_cc: true, price: true, plate: true, damage_status: true,
            tramer_amount: true, location_city: true, location_district: true, consultant_id: true,
            consultant: { select: { id: true, full_name: true, phone: true, email: true, branch_id: true } },
          },
        });
        const byId = new Map(freshList.map((v) => [v.id, v]));
        const a = byId.get(refIds[0]) || state.lastShownVehicles[pickedIndices[0]];
        const b = byId.get(refIds[1]) || state.lastShownVehicles[pickedIndices[1]];
        const n1 = pickedIndices[0] + 1;
        const n2 = pickedIndices[1] + 1;

        const cheaper = a.price <= b.price ? `${n1}. araç (${fmtTl(b.price - a.price)} daha uygun)` : `${n2}. araç (${fmtTl(a.price - b.price)} daha uygun)`;
        const lowerKm = a.km <= b.km ? `${n1}. araç (${a.km.toLocaleString('tr-TR')} km)` : `${n2}. araç (${b.km.toLocaleString('tr-TR')} km)`;
        const moreEfficient = fuelEfficiencyScore(a.fuel_type) >= fuelEfficiencyScore(b.fuel_type) ? `${n1}. araç (${a.fuel_type})` : `${n2}. araç (${b.fuel_type})`;

        reply = `Listeden seçtiğiniz ${n1}. ve ${n2}. aracın gerçek veritabanı karşılaştırması:\n\n` +
          `${n1}) ${a.year} ${a.brand} ${a.series_model} (${a.plate})\n   • Fiyat: ${fmtTl(a.price)} | KM: ${a.km.toLocaleString('tr-TR')} km | ${a.fuel_type} / ${a.transmission}\n   • Hasar: ${a.damage_status || 'Hatasız'} (Tramer: ${fmtTl(a.tramer_amount)})\n\n` +
          `${n2}) ${b.year} ${b.brand} ${b.series_model} (${b.plate})\n   • Fiyat: ${fmtTl(b.price)} | KM: ${b.km.toLocaleString('tr-TR')} km | ${b.fuel_type} / ${b.transmission}\n   • Hasar: ${b.damage_status || 'Hatasız'} (Tramer: ${fmtTl(b.tramer_amount)})\n\n` +
          `Özet: Fiyat avantajı ${cheaper}, düşük km ${lowerKm}, yakıt ekonomisi ${moreEfficient} tarafında. Aşağıdaki kartlara dokunarak doğrudan ilanlarını inceleyebilirsiniz.`;

        recommended = [a, b];
        state.activeVehicleId = a.id;
      }
    }
    // F) SON LİSTEDEN TEKİL SEÇİM ("5", "5.", "5. ilani ac") VEYA FİLTRELEME ("bunlardan düşük yakıt")
    else if (
      state.lastShownVehicles.length > 0 &&
      (/(bunlardan|aralarindan|bu araclardan|yukaridakilerden|listeden)/.test(fmsg) ||
        extractOrdinalIndices(fmsg, state.lastShownVehicles.length).length === 1)
    ) {
      const ordinals = extractOrdinalIndices(fmsg, state.lastShownVehicles.length);
      const asksLowFuel = /(dusuk yakit|az yakan|yakit|ekonomik|verimli|tasarruf)/.test(fmsg);
      const asksCheapest = /(en ucuz|en uygun|fiyati dusuk)/.test(fmsg);
      const asksLowestKm = /(en az km|en dusuk km|kilometresi az)/.test(fmsg);
      const asksClean = /(hatasiz|boyasiz|tramersiz)/.test(fmsg);

      if (asksLowFuel) {
        intent = 'RECOMMENDATION';
        const ranked = [...state.lastShownVehicles].sort((a, b) => {
          const diff = fuelEfficiencyScore(b.fuel_type) - fuelEfficiencyScore(a.fuel_type);
          if (diff !== 0) return diff;
          return (a.engine_capacity_cc || 1600) - (b.engine_capacity_cc || 1600);
        });
        const efficientOnly = ranked.filter((v) => fuelEfficiencyScore(v.fuel_type) >= 2);
        recommended = efficientOnly.length > 0 ? efficientOnly : ranked.slice(0, 3);
        state.activeVehicleId = recommended[0]?.id || state.activeVehicleId;
        const lines = recommended.map((v, idx) => `${idx + 1}) ${v.year} ${v.brand} ${v.series_model} (${fmtTl(v.price)}) — ${fuelEfficiencyNote(v)}`);
        reply = efficientOnly.length > 0
          ? `Az önce listelediğim araçlar arasından düşük yakıt tüketimi sağlayan ${recommended.length} seçenek:\n\n${lines.join('\n')}\n\nHerhangi bir araca dokunarak doğrudan ilanını açabilirsiniz.`
          : `Önceki listedeki araçların tamamı benzinli; aralarından en ekonomik olanlar:\n\n${lines.join('\n')}`;
      } else if (asksCheapest) {
        intent = 'VEHICLE_SELECTED';
        const best = [...state.lastShownVehicles].sort((a, b) => a.price - b.price)[0];
        recommended = [best];
        state.activeVehicleId = best.id;
        reply = `Önceki listedeki en uygun fiyatlı araç: ${best.year} ${best.brand} ${best.series_model} (${best.plate}) — ${fmtTl(best.price)}, ${best.km.toLocaleString('tr-TR')} km, ${best.fuel_type}. Aşağıdaki karta dokunarak ilanını açabilirsiniz.`;
      } else if (asksLowestKm) {
        intent = 'VEHICLE_SELECTED';
        const best = [...state.lastShownVehicles].sort((a, b) => a.km - b.km)[0];
        recommended = [best];
        state.activeVehicleId = best.id;
        reply = `Önceki listedeki en düşük kilometreli araç: ${best.year} ${best.brand} ${best.series_model} (${best.plate}) — ${best.km.toLocaleString('tr-TR')} km, ${fmtTl(best.price)}.`;
      } else if (asksClean) {
        intent = 'RECOMMENDATION';
        const clean = state.lastShownVehicles.filter((v) => foldTr(v.damage_status || '').includes('hatasiz') || v.tramer_amount === 0);
        recommended = clean;
        reply = clean.length > 0
          ? `Önceki listeden hatasız / tramersiz ${clean.length} aracı ayırdım. İncelemek istediğiniz aracın kartına dokunabilirsiniz.`
          : 'Önceki listedeki araçlarda küçük boya/tramer kayıtları görünüyor; stoktan tamamen hatasız araçları getireyim mi?';
      } else if (ordinals.length === 1) {
        const picked = state.lastShownVehicles[ordinals[0]];
        const wantsDirectOpen = /(ac|ilana git|detayina git|goster)/.test(fmsg);
        intent = wantsDirectOpen ? 'OPEN_VEHICLE' : 'VEHICLE_SELECTED';
        recommended = [picked];
        state.activeVehicleId = picked.id;
        reply = `${ordinals[0] + 1}. araç olan ${picked.year} ${picked.brand} ${picked.series_model} (${picked.plate}) seçildi:\n• Fiyat: ${fmtTl(picked.price)} | KM: ${picked.km.toLocaleString('tr-TR')} km\n• Yakıt & Vites: ${picked.fuel_type} / ${picked.transmission}\n• Ekspertiz & Tramer: ${picked.damage_status || 'Hatasız'} (${fmtTl(picked.tramer_amount)})\n• Sorumlu Danışman: ${picked.consultant?.full_name || 'Carvo Merkez'} (${picked.consultant?.branch_id || 'Merkez'})\n\nAşağıdaki araç kartına veya "İlana Git" butonuna dokunarak doğrudan ilanı açabilirsiniz.`;
      }
    }
    // G) BAŞKA ARAÇ ÖNER / DEVAMINI GÖSTER / DAHA FAZLA (Sayfalama — asla aynı araçları tekrar etme!)
    else if (/(baska arac|farkli arac|devamini|sonrakileri|daha fazla|diger araclar|hepsini goster|tumunu listele)/.test(fmsg)) {
      intent = 'RECOMMENDATION';
      const wantsAll = /(hepsini|tumunu)/.test(fmsg);
      const sourcePool = state.lastMatchedPool.length > 0 ? state.lastMatchedPool : activeVehicles;
      const unseen = sourcePool.filter((v) => !state.shownVehicleIds.has(v.id));
      const poolToUse = unseen.length > 0 ? unseen : sourcePool;
      recommended = wantsAll ? poolToUse.slice(0, 20) : pickDiverseVehicles(poolToUse, 10);
      updateLastShown = recommended.length > 0;
      recommended.forEach((v) => state.shownVehicleIds.add(v.id));

      reply = unseen.length > 0
        ? `Daha önce göstermediğim ${recommended.length} yeni seçeneği listeledim (toplam ${sourcePool.length} uygun araç içinden). Beğendiğiniz aracın kartına dokunarak doğrudan ilanına gidebilirsiniz.`
        : `Bu kriterdeki tüm ${sourcePool.length} aracı görüntülediniz. İsterseniz bütçe veya segment değiştirerek yeni bir arama yapabiliriz.`;
    }
    // H) EN ÇOK TERCİH EDİLEN / POPÜLER ARAÇLAR
    else if (/(en cok tercih|en populer|en cok satan|onerilen|tavsiye|favori|ne onerirsin)/.test(fmsg)) {
      intent = 'RECOMMENDATION';
      const sortedPopular = [...activeVehicles].sort((a, b) => {
        const aClean = (a.tramer_amount === 0 ? 1 : 0) + (a.year >= 2021 ? 1 : 0) + (a.km <= 60000 ? 1 : 0);
        const bClean = (b.tramer_amount === 0 ? 1 : 0) + (b.year >= 2021 ? 1 : 0) + (b.km <= 60000 ? 1 : 0);
        return bClean - aClean || b.year - a.year;
      });
      recommended = pickDiverseVehicles(sortedPopular, 8);
      state.lastMatchedPool = sortedPopular;
      updateLastShown = true;
      recommended.forEach((v) => state.shownVehicleIds.add(v.id));
      reply = `Carvo showroomumuzda düşük kilometreli, yeni model ve temiz ekspertizli olduğu için müşterilerimizin en çok tercih ettiği ${recommended.length} modeli aşağıda listeledim. Herhangi birine dokunarak doğrudan ilan detayını açabilir veya bütçenizi söyleyip listeyi daraltabilirsiniz.`;
    }
    // I) KASKO / SİGORTA / MTV
    else if (/(kasko|sigorta|mtv|muayene)/.test(fmsg)) {
      const { max: budgetVal } = extractBudgetRange(fmsg);
      const basePrice = budgetVal || activeVehicle?.price || 1_500_000;
      const estKaskoMin = Math.round(basePrice * 0.014);
      const estKaskoMax = Math.round(basePrice * 0.022);
      reply = `${activeVehicle ? `${activeVehicle.year} ${activeVehicle.brand} ${activeVehicle.series_model} (${fmtTl(basePrice)})` : `${fmtTl(basePrice)} değerindeki bir araç`} için güncel sigorta tahmini:\n• Genişletilmiş Kasko (yıllık): yaklaşık ${fmtTl(estKaskoMin)} – ${fmtTl(estKaskoMax)}\n• Zorunlu Trafik Sigortası: ortalama 11.500 TL – 16.000 TL\n• Carvo anlaşmalı sigorta acenteleriyle teslimat günü poliçeniz anında düzenlenir.`;
    }
    // J) KRONİK / DONANIM / ŞANZIMAN
    else if (/(kronik|ariza|sorun cikar|donanim|paket|sanziman|dsg|puretech|triger|bakim|saglam mi|alinir mi)/.test(fmsg)) {
      reply = answerChronicAndEquipment(fmsg, activeVehicle);
    }
    // K) KREDİ / TAKSİT
    else if (/(kredi|taksit|faiz|pesinat|vade|finansman)/.test(fmsg)) {
      intent = 'LOAN';
      const { max: loanBase } = extractBudgetRange(fmsg);
      const monthsMatch = fmsg.match(/\b(12|18|24|36|48)\s*ay/);
      const months = monthsMatch ? parseInt(monthsMatch[1], 10) : 36;
      const targetPrice = loanBase || activeVehicle?.price || 1_500_000;
      const downPayment = Math.round(targetPrice * 0.3);
      const principal = targetPrice - downPayment;
      const monthlyRate = 0.0329;
      const monthlyPayment = Math.round(
        (principal * monthlyRate * Math.pow(1 + monthlyRate, months)) /
          (Math.pow(1 + monthlyRate, months) - 1)
      );
      reply = `${activeVehicle && !loanBase ? `${activeVehicle.year} ${activeVehicle.brand} ${activeVehicle.series_model} (${fmtTl(targetPrice)})` : `${fmtTl(targetPrice)} tutarındaki bir araç`} için %30 peşinat (${fmtTl(downPayment)}) ile ${fmtTl(principal)} kredi kullanımında ${months} ay vadede tahmini aylık taksit yaklaşık ${fmtTl(monthlyPayment)} civarındadır. Detaylı simülasyon için "Kredi Hesapla" butonunu kullanabilirsiniz.`;
    }
    // L) STOK İSTATİSTİK
    else if (fmsg.includes('kac arac') || fmsg.includes('kac tane') || fmsg.includes('hangi markalar') || fmsg.includes('stok durumu')) {
      const brandCounts = new Map<string, number>();
      activeVehicles.forEach((v) => brandCounts.set(v.brand, (brandCounts.get(v.brand) || 0) + 1));
      const topBrands = Array.from(brandCounts.entries())
        .sort((a, b) => b[1] - a[1])
        .slice(0, 8)
        .map(([b, c]) => `${b} (${c})`)
        .join(', ');
      const cheapest = [...activeVehicles].sort((a, b) => a.price - b.price)[0];
      const priciest = [...activeVehicles].sort((a, b) => b.price - a.price)[0];
      reply = `Carvo showroomumuzda şu an toplam ${activeVehicles.length} aktif aracımız bulunuyor.\n• Öne çıkan markalar: ${topBrands}\n• Fiyat aralığı: ${cheapest ? fmtTl(cheapest.price) : '-'} – ${priciest ? fmtTl(priciest.price) : '-'}\nHangi bütçe veya segmentten başlamak istersiniz?`;
    }
    // M) GENEL ARAÇ ARAMA & ÖNERİ (Artık 10 araç + toplam sayı + sayfalama!)
    else {
      const knownBrands = Array.from(new Set(activeVehicles.map((v) => v.brand)));
      const brandAliases: Record<string, string> = { vw: 'Volkswagen', mercedes: 'Mercedes-Benz', merc: 'Mercedes-Benz' };

      let matchedBrand: string | null = null;
      for (const [alias, canonical] of Object.entries(brandAliases)) {
        if (new RegExp(`\\b${alias}\\b`).test(fmsg)) {
          matchedBrand = canonical;
          break;
        }
      }
      if (!matchedBrand) {
        matchedBrand = knownBrands.find((b) => fmsg.includes(foldTr(b))) || null;
      }

      const purposeFamily = /(aile|cocuk|bagaj|genis|kalabalik)/.test(fmsg);
      const purposeCity = /(sehir ici|kompakt|park kolay|kucuk arac)/.test(fmsg);
      const purposeHighway = /(uzun yol|otoban|seyahat|konforlu|makam)/.test(fmsg);
      const purposeLowFuel = /(dusuk yakit|az yakan|ekonomik yakit|tasarruf|yakit tuketimi)/.test(fmsg);

      const suvKeywords = ['suv', 'tiguan', '3008', '2008', '5008', 'xc60', 'xc40', 'xc90', 'tucson', 'qashqai', 't-roc', 'macan', 'x1', 'x3', 'x5', 'glc', 'q3', 'q5', 'sportage', 'duster', 'kuga', 't10x', 'model y'];
      const sedanKeywords = ['sedan', 'passat', 'megane', 'corolla', 'civic', '320', '520', 'c200', 'e200', 'cla', 'a3', 'a4', 'a6', 'octavia', 'superb', 'egea', 'elantra', 'cerato', 's90', '508', 'model s', 'eqs'];
      const hbKeywords = ['hatchback', 'golf', 'clio', 'polo', 'i20', 'corsa', '208', '308', 'fiesta', 'focus', 'micra', 'leon', 'rio', 'ceed', 'v40', '118'];

      let requestedBody: 'SUV' | 'SEDAN' | 'HATCHBACK' | null = null;
      if (/(suv|jip|jeep|yuksek arac)/.test(fmsg)) requestedBody = 'SUV';
      else if (fmsg.includes('sedan')) requestedBody = 'SEDAN';
      else if (/\b(hatchback|hb)\b/.test(fmsg) || purposeCity) requestedBody = 'HATCHBACK';
      else if (purposeHighway && !purposeFamily) requestedBody = 'SEDAN';

      let requestedFuel: string | null = null;
      if (fmsg.includes('elektrik')) requestedFuel = 'elektrik';
      else if (fmsg.includes('hibrit') || fmsg.includes('hybrid')) requestedFuel = 'hibrit';
      else if (fmsg.includes('dizel')) requestedFuel = 'dizel';
      else if (fmsg.includes('benzin')) requestedFuel = 'benzin';
      else if (fmsg.includes('lpg')) requestedFuel = 'lpg';

      let requestedTrans: string | null = null;
      if (fmsg.includes('otomatik')) requestedTrans = 'otomatik';
      else if (fmsg.includes('manuel')) requestedTrans = 'manuel';

      const { min: minBudget, max: maxBudget } = extractBudgetRange(fmsg);
      const kmLimit = extractKmLimit(fmsg);
      const yearMatch = fmsg.match(/\b(201[0-9]|202[0-6])\b/);
      const minYear = yearMatch ? parseInt(yearMatch[1], 10) : null;
      const wantCleanDamage = fmsg.includes('hatasiz') || fmsg.includes('boyasiz') || fmsg.includes('tramersiz');
      const wantCheapest = fmsg.includes('en ucuz') || fmsg.includes('ekonomik') || fmsg.includes('uygun fiyat');
      const wantPriciest = fmsg.includes('en pahali') || fmsg.includes('luks') || fmsg.includes('premium');

      const directModelMatches = activeVehicles.filter((v) => {
        const modelTokens = foldTr(v.series_model).split(/\s+/).filter((t) => t.length >= 3);
        return modelTokens.some((tok) => new RegExp(`\\b${tok.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`).test(fmsg));
      });

      const hasAnyCriteria = Boolean(
        matchedBrand || requestedBody || requestedFuel || requestedTrans ||
        purposeFamily || purposeCity || purposeHighway || purposeLowFuel ||
        minBudget !== null || maxBudget !== null || kmLimit !== null || minYear !== null ||
        wantCleanDamage || wantCheapest || wantPriciest || directModelMatches.length > 0
      );

      if (!hasAnyCriteria) {
        reply = `Tabii, memnuniyetle yardımcı olayım! Galerimizde şu an ${activeVehicles.length} aktif aracımız var. Aklınızda belirli bir bütçe, kasa tipi (SUV, Sedan, Hatchback) ya da marka var mı? Dilerseniz "en çok tercih edilen araçlar" veya "boş randevular" diye de sorabilirsiniz.`;
      } else {
        const pool = directModelMatches.length > 0 ? directModelMatches : activeVehicles;

        const filtered = pool.filter((v) => {
          const bLower = foldTr(v.brand);
          const mLower = foldTr(`${v.brand} ${v.series_model}`);
          const bodyLower = foldTr(v.body_type || '');
          const fuelLower = foldTr(v.fuel_type || '');
          const transLower = foldTr(v.transmission || '');

          if (matchedBrand && !bLower.includes(foldTr(matchedBrand))) return false;
          if (requestedBody === 'SUV' && !(bodyLower.includes('suv') || suvKeywords.some((k) => mLower.includes(k)))) return false;
          if (requestedBody === 'SEDAN' && !(bodyLower.includes('sedan') || sedanKeywords.some((k) => mLower.includes(k)))) return false;
          if (requestedBody === 'HATCHBACK' && !(bodyLower.includes('hatchback') || hbKeywords.some((k) => mLower.includes(k)))) return false;
          if (purposeFamily && !requestedBody) {
            const isSpacious = bodyLower.includes('suv') || bodyLower.includes('sedan') || bodyLower.includes('station') ||
              suvKeywords.some((k) => mLower.includes(k)) || sedanKeywords.some((k) => mLower.includes(k));
            if (!isSpacious) return false;
          }
          if (requestedFuel && !fuelLower.includes(requestedFuel)) return false;
          if (purposeLowFuel && !requestedFuel && fuelEfficiencyScore(v.fuel_type) < 2) return false;
          if (requestedTrans && !transLower.includes(requestedTrans)) return false;
          if (minBudget !== null && v.price < minBudget) return false;
          if (maxBudget !== null && v.price > maxBudget) return false;
          if (kmLimit !== null && v.km > kmLimit) return false;
          if (minYear !== null && v.year < minYear) return false;
          if (wantCleanDamage && !(foldTr(v.damage_status || '').includes('hatasiz') || v.tramer_amount === 0)) return false;
          return true;
        });

        if (wantCheapest) filtered.sort((a, b) => a.price - b.price);
        else if (wantPriciest) filtered.sort((a, b) => b.price - a.price);
        else if (purposeLowFuel) filtered.sort((a, b) => fuelEfficiencyScore(b.fuel_type) - fuelEfficiencyScore(a.fuel_type));
        else if (kmLimit !== null) filtered.sort((a, b) => a.km - b.km);

        state.lastMatchedPool = filtered;
        state.shownVehicleIds.clear();
        recommended = pickDiverseVehicles(filtered, 10);
        recommended.forEach((v) => state.shownVehicleIds.add(v.id));
        intent = 'RECOMMENDATION';
        updateLastShown = recommended.length > 0;

        if (matchedBrand) state.lastBrand = matchedBrand;
        if (requestedBody) state.lastBodyType = requestedBody;
        if (requestedFuel) state.lastFuel = requestedFuel;
        if (maxBudget !== null) state.lastMaxBudget = maxBudget;

        if (recommended.length === 0) {
          reply = 'Belirttiğiniz tüm kriterlere birebir uyan aktif aracımız şu an stokta görünmüyor. Bütçe aralığını biraz esnetmemi veya farklı bir yakıt/segment denememi ister misiniz?';
        } else {
          const tags: string[] = [];
          if (purposeFamily) tags.push('aile kullanımına uygun');
          if (purposeCity) tags.push('şehir içi pratik');
          if (purposeHighway) tags.push('uzun yol konforlu');
          if (purposeLowFuel) tags.push('düşük yakıt tüketimli');
          if (matchedBrand) tags.push(matchedBrand);
          if (requestedBody) tags.push(requestedBody);
          if (requestedFuel) tags.push(requestedFuel);
          if (requestedTrans) tags.push(requestedTrans);
          if (minYear) tags.push(`${minYear}+`);
          if (maxBudget) tags.push(`maks. ${fmtTl(maxBudget)}`);

          const summaryLabel = tags.length > 0 ? tags.join(', ') : 'kriterlerinize uygun';
          const moreHint = filtered.length > recommended.length
            ? ` (toplam ${filtered.length} aktif aracımız içinden öne çıkan ${recommended.length} tanesi — devamı için "başka araç öner" veya "hepsini göster" yazabilirsiniz)`
            : '';
          reply = `Galerimizde ${summaryLabel} kriterine uyan toplam ${filtered.length} aracımız bulunuyor${moreHint}. İstediğiniz aracın kartına dokunarak doğrudan ilanına gidebilir, numarasını yazarak (örn. "5") detay alabilir veya "3. ile 4. aracı karşılaştır" diyebilirsiniz.`;
        }
      }
    }

    state.history.push({ role: 'user', text: rawMsg });
    state.history.push({ role: 'assistant', text: reply });
    if (state.history.length > 16) state.history = state.history.slice(-16);
    if (updateLastShown) {
      state.lastShownVehicles = recommended;
      state.activeVehicleId = recommended[0]?.id || null;
    }

    return sendSuccess(
      res,
      {
        intent,
        reply,
        recommended_vehicles: recommended,
        active_vehicle_id: state.activeVehicleId,
        engine: 'local-nlu',
      },
      'e-Danışman yanıtı üretildi'
    );
  } catch (error: any) {
    console.error('AI Advisor chat error:', error);
    return sendSuccess(
      res,
      {
        intent: 'CHAT',
        reply: 'Şu an isteğinizi işlerken kısa bir aksaklık oldu. Lütfen sorunuzu tekrar yazar mısınız?',
        recommended_vehicles: [],
      },
      'e-Danışman yanıtı üretildi'
    );
  }
}

export interface ListingDescriptionInput {
  brand: string;
  series_model: string;
  year: number;
  km: number;
  fuel_type: string;
  transmission: string;
  body_type?: string | null;
  color?: string | null;
  engine_power_hp?: number | null;
  price: number;
  damage_status?: string | null;
  tramer_amount?: number;
  location_city?: string | null;
  location_district?: string | null;
}

/**
 * İlan girerken açıklama (mechanic_notes) boş bırakıldıysa Gemini AI ile araca özel
 * doğal, güven veren Türkçe ilan açıklaması üretir; API erişilemezse araca özel yerel özet döner.
 */
export async function generateAiListingDescription(input: ListingDescriptionInput): Promise<string> {
  const tramerText =
    input.tramer_amount && input.tramer_amount > 0
      ? `${fmtTl(input.tramer_amount)} tramer kaydı`
      : 'sıfır tramer kaydı';
  const locText = [input.location_district, input.location_city].filter(Boolean).join(', ') || 'Carvo Showroom';
  const hpText = input.engine_power_hp ? `${input.engine_power_hp} HP ` : '';

  const fallbackText =
    `${input.year} model ${input.brand} ${input.series_model} (${hpText}${input.fuel_type} / ${input.transmission}), ` +
    `${input.km.toLocaleString('tr-TR')} km'de olup ${input.damage_status || 'Hatasız / Boyasız'} kaporta durumu ve ${tramerText} ile ` +
    `${locText} noktasında Carvo ekspertiz güvencesiyle yeni sahibini beklemektedir.`;

  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey || apiKey.trim().length < 10) {
    return fallbackText;
  }

  const prompt = `Sen Carvo Otomotiv'in profesyonel ilan editörüsün. Aşağıdaki araç için gerçekçi, güven veren, akıcı ve araca özel 2-3 cümlelik Türkçe ilan açıklaması yaz (sadece düz metin dön, başlık/markdown/madde işareti kullanma):
Araç: ${input.year} ${input.brand} ${input.series_model}
Kasa/Renk: ${input.body_type || '-'} / ${input.color || '-'}
Motor/Vites: ${hpText}${input.fuel_type} / ${input.transmission}
Kilometre: ${input.km.toLocaleString('tr-TR')} km
Fiyat: ${fmtTl(input.price)}
Ekspertiz & Tramer: ${input.damage_status || 'Hatasız / Boyasız'} (${tramerText})
Konum: ${locText}`;

  const models = ['gemini-3.1-flash-lite', 'gemini-3.5-flash-lite', 'gemini-flash-lite-latest'];
  for (const modelName of models) {
    try {
      const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(modelName)}:generateContent?key=${encodeURIComponent(apiKey.trim())}`;
      const resp = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        signal: AbortSignal.timeout(5500),
        body: JSON.stringify({
          contents: [{ role: 'user', parts: [{ text: prompt }] }],
          generationConfig: { temperature: 0.55, maxOutputTokens: 220 },
        }),
      });
      if (!resp.ok) continue;
      const data: any = await resp.json();
      const text = String(data?.candidates?.[0]?.content?.parts?.[0]?.text || '').trim();
      if (text.length >= 25) {
        return text.replace(/^["']|["']$/g, '').trim();
      }
    } catch {
      // Sonraki modele veya fallback'e geç
    }
  }

  return fallbackText;
}
