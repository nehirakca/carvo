import prisma from '../prisma';

const TR_MONTH_SHORT = ['Oca', 'Şub', 'Mar', 'Nis', 'May', 'Haz', 'Tem', 'Ağu', 'Eyl', 'Eki', 'Kas', 'Ara'];
const TR_MONTH_LONG = [
  'Ocak',
  'Şubat',
  'Mart',
  'Nisan',
  'Mayıs',
  'Haziran',
  'Temmuz',
  'Ağustos',
  'Eylül',
  'Ekim',
  'Kasım',
  'Aralık',
];

const KNOWN_BRANCH_LABELS: Record<string, string> = {
  'CRV-MERKEZ-01': 'Merkez Şube',
  'CRV-MASLAK-02': 'Maslak Şube',
  'CRV-KADIKOY-03': 'Kadıköy Şube',
  'CRV-ANKARA-04': 'Ankara Şube',
  'CRV-IZMIR-05': 'İzmir Şube',
};

function formatBranchLabel(branchId: string): string {
  if (KNOWN_BRANCH_LABELS[branchId]) return KNOWN_BRANCH_LABELS[branchId];
  return branchId
    .replace(/^CRV-/i, '')
    .replace(/-\d+$/, '')
    .split(/[-_\s]+/)
    .filter(Boolean)
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase())
    .join(' ');
}

function toMonthKey(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  return `${y}-${m}`;
}

function formatMonthLong(monthKey: string): string {
  const [yStr, mStr] = monthKey.split('-');
  const mIdx = Number(mStr) - 1;
  if (mIdx >= 0 && mIdx < 12) {
    return `${TR_MONTH_LONG[mIdx]} ${yStr}`;
  }
  return monthKey;
}

function formatMonthShort(monthKey: string): string {
  const [, mStr] = monthKey.split('-');
  const mIdx = Number(mStr) - 1;
  return mIdx >= 0 && mIdx < 12 ? TR_MONTH_SHORT[mIdx] : monthKey;
}

function shiftMonth(year: number, monthIndex0: number, delta: number): { year: number; monthIndex0: number } {
  const d = new Date(year, monthIndex0 + delta, 1);
  return { year: d.getFullYear(), monthIndex0: d.getMonth() };
}

function normalizeModelGroup(brand: string, seriesModel: string): { key: string; displayBase: string } {
  const cleanBrand = (brand || '').trim();
  const seriesTokens = (seriesModel || '').trim().split(/\s+/).filter(Boolean);
  const firstToken = seriesTokens[0] || '';
  const displayBase = firstToken ? `${cleanBrand} ${firstToken}` : cleanBrand || 'Diğer';
  return {
    key: displayBase.toLocaleLowerCase('tr-TR'),
    displayBase,
  };
}

function formatSignedPercent(pct: number): string {
  const rounded = Number(pct.toFixed(1));
  const absFormatted = Math.abs(rounded).toFixed(1).replace('.', ',');
  if (rounded > 0) return `+%${absFormatted}`;
  if (rounded < 0) return `-%${absFormatted}`;
  return '%0,0';
}

// ============================================================================
// 1. DİNAMİK VERİTABANI SATIŞ ANALİZİ (Şube + Ay + Gerçek Trend + Marka Dağılımı)
// ============================================================================
export async function computeLiveSalesAnalytics(branchParam?: string, monthParam?: string) {
  const selectedBranch = branchParam && branchParam.trim() !== '' ? branchParam.trim() : 'ALL';
  const selectedMonth = monthParam && monthParam.trim() !== '' ? monthParam.trim() : 'ALL';

  const [soldVehicles, branchUsers] = await Promise.all([
    prisma.vehicle.findMany({
      where: {
        OR: [{ status: 'SOLD' }, { sale: { isNot: null } }],
      },
      include: {
        consultant: { select: { id: true, full_name: true, branch_id: true } },
        expenses: true,
        sale: true,
      },
      orderBy: { sold_at: 'desc' },
    }),
    prisma.user.findMany({
      where: { branch_id: { not: null } },
      select: { branch_id: true },
      distinct: ['branch_id'],
    }),
  ]);

  // Gerçek şube listesini veritabanından topla
  const branchCodeSet = new Set<string>();
  for (const u of branchUsers) {
    if (u.branch_id && u.branch_id.trim()) branchCodeSet.add(u.branch_id.trim());
  }
  for (const v of soldVehicles) {
    if (v.consultant?.branch_id && v.consultant.branch_id.trim()) {
      branchCodeSet.add(v.consultant.branch_id.trim());
    }
  }
  const availableBranches = [
    { code: 'ALL', label: 'Tüm Şubeler' },
    ...Array.from(branchCodeSet)
      .sort()
      .map((code) => ({ code, label: formatBranchLabel(code) })),
  ];

  // Her satılan araç için efektif tarih, fiyat, kâr ve şube bilgisini hesapla
  const normalizedSales = soldVehicles.map((v) => {
    const rawDate = v.sale?.sale_date ?? v.sold_at ?? v.created_at;
    const saleDate = new Date(rawDate);
    const salePrice = Number(v.sale?.final_sale_price ?? v.sold_price ?? v.price ?? 0);
    const expSum = v.expenses.reduce((s, e) => s + Number(e.amount || 0), 0);
    const totalCost =
      v.sale?.total_cost_snapshot != null
        ? Number(v.sale.total_cost_snapshot)
        : Number(v.cost_price ?? salePrice * 0.9) + expSum;
    const netProfit =
      v.sale?.net_profit != null ? Number(v.sale.net_profit) : salePrice - totalCost;
    const daysInStock = Number(v.sale?.days_in_stock ?? v.days_in_stock ?? 14);
    const branchId = v.consultant?.branch_id?.trim() || 'UNASSIGNED';

    return {
      id: v.id,
      brand: v.brand || 'Diğer',
      bodyType: (v.body_type || 'Diğer').trim(),
      saleDate,
      monthKey: toMonthKey(saleDate),
      salePrice,
      totalCost,
      netProfit,
      daysInStock: daysInStock > 0 ? daysInStock : 1,
      branchId,
    };
  });

  // Gerçek ay listesini veritabanından topla (en yeniden eskiye)
  const uniqueMonthKeys = Array.from(new Set(normalizedSales.map((s) => s.monthKey))).sort((a, b) =>
    b.localeCompare(a)
  );
  const availableMonths = [
    { key: 'ALL', label: 'Tüm Dönemler' },
    ...uniqueMonthKeys.map((key) => ({ key, label: formatMonthLong(key) })),
  ];

  // Şube filtresi uygula
  const branchFiltered =
    selectedBranch === 'ALL'
      ? normalizedSales
      : normalizedSales.filter((s) => s.branchId === selectedBranch);

  // Ay filtresi uygula (KPI & marka dağılımı için)
  const kpiFiltered =
    selectedMonth === 'ALL'
      ? branchFiltered
      : branchFiltered.filter((s) => s.monthKey === selectedMonth);

  const totalSalesCount = kpiFiltered.length;
  const totalRevenue = kpiFiltered.reduce((sum, s) => sum + s.salePrice, 0);
  const totalNetProfit = kpiFiltered.reduce((sum, s) => sum + s.netProfit, 0);
  const avgDaysToSell =
    totalSalesCount > 0
      ? Number((kpiFiltered.reduce((sum, s) => sum + s.daysInStock, 0) / totalSalesCount).toFixed(1))
      : 0;
  const avgProfitMarginPct =
    totalRevenue > 0 ? Number(((totalNetProfit / totalRevenue) * 100).toFixed(1)) : 0;

  // 6 Aylık Gerçek Zaman Çizelgesi (son 6 ay — seçili aya veya veritabanındaki en güncel satış ayına kadar)
  const anchorMonthKey =
    selectedMonth !== 'ALL'
      ? selectedMonth
      : uniqueMonthKeys[0] || toMonthKey(new Date());
  const [anchorY, anchorM] = anchorMonthKey.split('-').map(Number);

  const sixMonthKeys: string[] = [];
  for (let i = -5; i <= 0; i++) {
    const shifted = shiftMonth(anchorY, anchorM - 1, i);
    sixMonthKeys.push(`${shifted.year}-${String(shifted.monthIndex0 + 1).padStart(2, '0')}`);
  }

  const rawTrend = sixMonthKeys.map((mk) => {
    const bucket = branchFiltered.filter((s) => s.monthKey === mk);
    const count = bucket.length;
    const revenue = bucket.reduce((sum, s) => sum + s.salePrice, 0);
    const profit = bucket.reduce((sum, s) => sum + s.netProfit, 0);
    return {
      month_key: mk,
      month: formatMonthShort(mk),
      month_long: formatMonthLong(mk),
      sales_count: count,
      revenue: Math.round(revenue),
      net_profit: Math.round(profit),
    };
  });

  const maxTrendCount = Math.max(1, ...rawTrend.map((t) => t.sales_count));
  const maxTrendRevenue = Math.max(1, ...rawTrend.map((t) => t.revenue));

  const monthlyTrend = rawTrend.map((t) => ({
    ...t,
    bar_count_ratio: Number((t.sales_count / maxTrendCount).toFixed(3)),
    bar_revenue_ratio: Number((t.revenue / maxTrendRevenue).toFixed(3)),
  }));

  // En yüksek satış yapılan ay (gerçek veriden)
  const peakPoint = rawTrend.reduce(
    (best, cur) => (cur.sales_count > best.sales_count ? cur : best),
    rawTrend[0]
  );
  const peakLabel =
    peakPoint && peakPoint.sales_count > 0
      ? `En Yüksek: ${peakPoint.sales_count} Adet (${peakPoint.month_long.split(' ')[0]})`
      : 'Bu dönemde satış kaydı yok';

  // Büyüme oranı (önceki aya göre gerçek karşılaştırma)
  const lastBucket = rawTrend[rawTrend.length - 1];
  const prevBucket = rawTrend[rawTrend.length - 2];
  let growthLabel = 'Veri birikiyor';
  let growthPositive = true;
  if (selectedMonth === 'ALL') {
    if (prevBucket && prevBucket.sales_count > 0) {
      const pct = ((lastBucket.sales_count - prevBucket.sales_count) / prevBucket.sales_count) * 100;
      growthPositive = pct >= 0;
      growthLabel = `Son ay ${formatSignedPercent(pct)}`;
    } else if (totalSalesCount > 0) {
      growthLabel = `${uniqueMonthKeys.length} aktif satış ayı`;
    }
  } else {
    if (prevBucket && prevBucket.sales_count > 0) {
      const pct = ((lastBucket.sales_count - prevBucket.sales_count) / prevBucket.sales_count) * 100;
      growthPositive = pct >= 0;
      growthLabel = `Önceki aya göre ${formatSignedPercent(pct)}`;
    } else if (lastBucket.sales_count > 0) {
      growthLabel = 'Önceki ayda satış yok';
    } else {
      growthLabel = 'Bu ayda satış yok';
      growthPositive = false;
    }
  }

  // En Çok Satan Markalar (gerçek veritabanı oranları)
  const brandCounts = new Map<string, number>();
  const bodyCounts = new Map<string, number>();
  for (const s of kpiFiltered) {
    brandCounts.set(s.brand, (brandCounts.get(s.brand) || 0) + 1);
    bodyCounts.set(s.bodyType, (bodyCounts.get(s.bodyType) || 0) + 1);
  }

  const sortedBrands = Array.from(brandCounts.entries()).sort((a, b) => b[1] - a[1]);
  const topBrands: Array<{ brand: string; count: number; share_percent: number }> = [];
  if (totalSalesCount > 0) {
    const head = sortedBrands.slice(0, 3);
    const tailCount = sortedBrands.slice(3).reduce((sum, [, c]) => sum + c, 0);
    let usedPct = 0;
    head.forEach(([brand, count], idx) => {
      const isLast = idx === head.length - 1 && tailCount === 0;
      const pct = isLast ? Math.max(0, 100 - usedPct) : Math.round((count / totalSalesCount) * 100);
      usedPct += pct;
      topBrands.push({ brand, count, share_percent: pct });
    });
    if (tailCount > 0) {
      topBrands.push({
        brand: 'Diğer',
        count: tailCount,
        share_percent: Math.max(1, 100 - usedPct),
      });
    }
  }

  const topBrand = topBrands[0];
  const topBodyEntry = Array.from(bodyCounts.entries()).sort((a, b) => b[1] - a[1])[0];
  const activeBranchLabel =
    availableBranches.find((b) => b.code === selectedBranch)?.label || 'Tüm Şubeler';
  const activeMonthLabel =
    availableMonths.find((m) => m.key === selectedMonth)?.label || 'Tüm Dönemler';

  let aiNote: string;
  if (totalSalesCount === 0) {
    aiNote = `${activeBranchLabel} (${activeMonthLabel}) için veritabanında tamamlanmış satış kaydı bulunmuyor. Yeni satış kapandığında grafikler otomatik güncellenir.`;
  } else {
    const bodyShare =
      topBodyEntry && totalSalesCount > 0
        ? Math.round((topBodyEntry[1] / totalSalesCount) * 100)
        : 0;
    aiNote = `${activeBranchLabel} kapsamında toplam ${totalSalesCount} araç satışı gerçekleşti. En çok tercih edilen marka %${topBrand?.share_percent || 0} pay ile ${topBrand?.brand || '-'}, öne çıkan kasa tipi ise %${bodyShare} ile ${topBodyEntry?.[0] || 'Genel'} oldu (ortalama stokta kalma: ${avgDaysToSell} gün).`;
  }

  return {
    selected_branch: selectedBranch,
    selected_branch_label: activeBranchLabel,
    selected_month: selectedMonth,
    selected_month_label: activeMonthLabel,
    available_branches: availableBranches,
    available_months: availableMonths,
    total_sales_count: totalSalesCount,
    total_revenue: Math.round(totalRevenue),
    total_net_profit: Math.round(totalNetProfit),
    avg_days_to_sell: avgDaysToSell,
    profit_margin_pct: avgProfitMarginPct,
    growth_label: growthLabel,
    growth_positive: growthPositive,
    peak_label: peakLabel,
    monthly_trend: monthlyTrend,
    top_brands: topBrands,
    ai_note: aiNote,
  };
}

// ============================================================================
// 2. DİNAMİK VERİTABANI PİYASA ANALİZİ (Gerçek Modeller, Fiyatlar, Şehirler, Trend)
// ============================================================================
export async function computeLiveMarketAnalytics(
  modelParam?: string,
  regionParam?: string,
  monthsParam?: number
) {
  const selectedModel = modelParam && modelParam.trim() !== '' ? modelParam.trim() : 'ALL';
  const selectedRegion = regionParam && regionParam.trim() !== '' ? regionParam.trim() : 'Tüm Türkiye';
  const monthsWindow = monthsParam === 3 || monthsParam === 12 ? monthsParam : 6;

  const vehicles = await prisma.vehicle.findMany({
    where: {
      status: { in: ['PENDING_APPROVAL', 'ACTIVE', 'RESERVED', 'SOLD', 'ARCHIVED', 'PREPARATION'] },
    },
    select: {
      id: true,
      brand: true,
      series_model: true,
      year: true,
      km: true,
      price: true,
      sold_price: true,
      status: true,
      fuel_type: true,
      body_type: true,
      location_city: true,
      days_in_stock: true,
      stock_entry_date: true,
      sold_at: true,
      created_at: true,
      _count: {
        select: {
          favorites: true,
          appointments: true,
        },
      },
    },
  });

  // Gerçek şehir listesini veritabanından topla
  const citySet = new Set<string>();
  for (const v of vehicles) {
    const city = (v.location_city || '').trim();
    if (city) citySet.add(city);
  }
  const availableRegions = [
    'Tüm Türkiye',
    ...Array.from(citySet).sort((a, b) => a.localeCompare(b, 'tr-TR')),
  ];

  // Gerçek marka/model gruplarını veritabanından oluştur
  const groupStats = new Map<
    string,
    { key: string; displayBase: string; count: number; minYear: number; maxYear: number }
  >();
  for (const v of vehicles) {
    const { key, displayBase } = normalizeModelGroup(v.brand, v.series_model);
    const cur = groupStats.get(key);
    if (!cur) {
      groupStats.set(key, {
        key,
        displayBase,
        count: 1,
        minYear: v.year,
        maxYear: v.year,
      });
    } else {
      cur.count += 1;
      if (v.year < cur.minYear) cur.minYear = v.year;
      if (v.year > cur.maxYear) cur.maxYear = v.year;
    }
  }

  const sortedGroups = Array.from(groupStats.values())
    .sort((a, b) => b.count - a.count || a.displayBase.localeCompare(b.displayBase, 'tr-TR'))
    .slice(0, 20);

  const availableModels = [
    {
      key: 'ALL',
      label: `Tüm Portföy (${vehicles.length} Araç)`,
      count: vehicles.length,
    },
    ...sortedGroups.map((g) => ({
      key: g.key,
      label:
        g.minYear === g.maxYear
          ? `${g.displayBase} (${g.minYear})`
          : `${g.displayBase} (${g.minYear}-${g.maxYear})`,
      count: g.count,
    })),
  ];

  // Filtre uygula (bölge + model)
  const regionFiltered =
    selectedRegion === 'Tüm Türkiye'
      ? vehicles
      : vehicles.filter(
          (v) => (v.location_city || '').trim().toLocaleLowerCase('tr-TR') === selectedRegion.toLocaleLowerCase('tr-TR')
        );

  const filtered =
    selectedModel === 'ALL'
      ? regionFiltered
      : regionFiltered.filter(
          (v) => normalizeModelGroup(v.brand, v.series_model).key === selectedModel.toLocaleLowerCase('tr-TR')
        );

  const activeModelObj =
    availableModels.find((m) => m.key === selectedModel.toLocaleLowerCase('tr-TR')) ||
    availableModels[0];

  const vehicleCount = filtered.length;
  const prices = filtered
    .map((v) => Number(v.sold_price ?? v.price ?? 0))
    .filter((p) => p > 0);

  const priceMin = prices.length > 0 ? Math.min(...prices) : 0;
  const priceMax = prices.length > 0 ? Math.max(...prices) : 0;
  const priceAvg =
    prices.length > 0 ? Math.round(prices.reduce((s, p) => s + p, 0) / prices.length) : 0;

  // Ortalama satış süresi (gerçek days_in_stock veya stokta geçen gün)
  const nowMs = Date.now();
  const soldDaysList = filtered
    .filter((v) => v.status === 'SOLD' && v.days_in_stock != null && v.days_in_stock > 0)
    .map((v) => Number(v.days_in_stock));
  const fallbackDaysList = filtered.map((v) => {
    if (v.days_in_stock != null && v.days_in_stock > 0) return Number(v.days_in_stock);
    const entry = new Date(v.stock_entry_date || v.created_at).getTime();
    const diff = Math.max(1, Math.round((nowMs - entry) / (1000 * 60 * 60 * 24)));
    return Math.min(diff, 180);
  });
  const effectiveDaysList = soldDaysList.length > 0 ? soldDaysList : fallbackDaysList;
  const avgSaleDays =
    effectiveDaysList.length > 0
      ? Math.round(effectiveDaysList.reduce((s, d) => s + d, 0) / effectiveDaysList.length)
      : 0;

  // Gerçek veritabanı sinyallerinden Talep Endeksi (1.0 - 10.0)
  let demandScore = 0;
  if (vehicleCount > 0) {
    const soldOrReserved = filtered.filter((v) => v.status === 'SOLD' || v.status === 'RESERVED').length;
    const sellThroughRatio = soldOrReserved / vehicleCount; // 0..1
    const totalInteractions = filtered.reduce(
      (sum, v) => sum + (v._count.favorites || 0) + (v._count.appointments || 0) * 2,
      0
    );
    const interactionPerVehicle = Math.min(1, totalInteractions / Math.max(1, vehicleCount * 3));
    const speedBonus = avgSaleDays > 0 ? Math.max(0, Math.min(1, (45 - avgSaleDays) / 40)) : 0.5;
    demandScore = Number((4.5 + sellThroughRatio * 2.8 + interactionPerVehicle * 1.5 + speedBonus * 1.2).toFixed(1));
    demandScore = Math.max(1.0, Math.min(9.9, demandScore));
  }
  const demandLabel =
    vehicleCount === 0
      ? 'Veri Yok'
      : demandScore >= 8.5
        ? `Çok Yüksek (${demandScore}/10)`
        : demandScore >= 7.0
          ? `Yüksek (${demandScore}/10)`
          : demandScore >= 5.0
            ? `Orta (${demandScore}/10)`
            : `Düşük (${demandScore}/10)`;

  // Gerçek Fiyat Grafiği Noktaları:
  // 1) Araçların tarihleri >= 2 farklı aya dağılıyorsa -> gerçek aylık ortalama fiyat zaman serisi
  // 2) Tüm araçlar tek bir günde/ayda eklendiyse -> gerçek model yılına göre ortalama fiyat eğrisi
  const datedEntries = filtered
    .map((v) => ({
      date: new Date(v.sold_at || v.stock_entry_date || v.created_at),
      price: Number(v.sold_price ?? v.price ?? 0),
      year: v.year,
    }))
    .filter((x) => x.price > 0);

  const distinctMonths = Array.from(new Set(datedEntries.map((x) => toMonthKey(x.date)))).sort();

  let chartMode: 'MONTHLY' | 'BY_YEAR' = 'MONTHLY';
  let chartTitle = `Fiyat Değişim Trendi (Son ${monthsWindow} Ay)`;
  let priceTrend: Array<{ label: string; avg_price: number; count: number; normalized: number }> = [];

  if (distinctMonths.length >= 2) {
    chartMode = 'MONTHLY';
    const latestKey = distinctMonths[distinctMonths.length - 1];
    const [ly, lm] = latestKey.split('-').map(Number);
    const windowKeys: string[] = [];
    for (let i = -(monthsWindow - 1); i <= 0; i++) {
      const sh = shiftMonth(ly, lm - 1, i);
      windowKeys.push(`${sh.year}-${String(sh.monthIndex0 + 1).padStart(2, '0')}`);
    }

    const rawPoints = windowKeys.map((mk) => {
      const bucket = datedEntries.filter((e) => toMonthKey(e.date) === mk);
      const avg = bucket.length > 0 ? Math.round(bucket.reduce((s, e) => s + e.price, 0) / bucket.length) : 0;
      return { label: formatMonthShort(mk), avg_price: avg, count: bucket.length };
    });

    // Boş ara ayları komşu gerçek fiyatlarla yumuşakça doldur
    let lastKnown = rawPoints.find((p) => p.avg_price > 0)?.avg_price || priceAvg;
    const filledPoints = rawPoints.map((p) => {
      if (p.avg_price > 0) {
        lastKnown = p.avg_price;
        return p;
      }
      return { ...p, avg_price: lastKnown };
    });

    const pMin = Math.min(...filledPoints.map((p) => p.avg_price));
    const pMax = Math.max(...filledPoints.map((p) => p.avg_price));
    const span = Math.max(1, pMax - pMin);
    priceTrend = filledPoints.map((p) => ({
      ...p,
      normalized: pMax === pMin ? 0.55 : Number((0.18 + ((p.avg_price - pMin) / span) * 0.72).toFixed(3)),
    }));
  } else if (datedEntries.length > 0) {
    // Model yılı bazlı gerçek fiyat dağılımı (veritabanındaki gerçek araç yılları & fiyatları)
    chartMode = 'BY_YEAR';
    chartTitle = 'Model Yılına Göre Gerçek Fiyat Eğrisi';
    const yearMap = new Map<number, number[]>();
    for (const e of datedEntries) {
      const arr = yearMap.get(e.year) || [];
      arr.push(e.price);
      yearMap.set(e.year, arr);
    }
    const sortedYears = Array.from(yearMap.entries())
      .sort((a, b) => a[0] - b[0])
      .slice(-Math.min(monthsWindow, 6));

    const rawPoints = sortedYears.map(([yr, list]) => ({
      label: String(yr),
      avg_price: Math.round(list.reduce((s, p) => s + p, 0) / list.length),
      count: list.length,
    }));

    const pMin = Math.min(...rawPoints.map((p) => p.avg_price));
    const pMax = Math.max(...rawPoints.map((p) => p.avg_price));
    const span = Math.max(1, pMax - pMin);
    priceTrend = rawPoints.map((p) => ({
      ...p,
      normalized: pMax === pMin ? 0.55 : Number((0.18 + ((p.avg_price - pMin) / span) * 0.72).toFixed(3)),
    }));
  }

  let trendPctNum = 0;
  if (priceTrend.length >= 2 && priceTrend[0].avg_price > 0) {
    const first = priceTrend[0].avg_price;
    const last = priceTrend[priceTrend.length - 1].avg_price;
    trendPctNum = ((last - first) / first) * 100;
  }
  const trendPctLabel = formatSignedPercent(trendPctNum);

  // Yakıt dağılımı özeti (AI notunda gerçek veri olarak kullanılır)
  const fuelCounts = new Map<string, number>();
  for (const v of filtered) {
    const f = (v.fuel_type || 'Diğer').trim();
    fuelCounts.set(f, (fuelCounts.get(f) || 0) + 1);
  }
  const topFuel = Array.from(fuelCounts.entries()).sort((a, b) => b[1] - a[1])[0];

  const aiNote =
    vehicleCount === 0
      ? `${selectedRegion} bölgesinde seçilen araç kriterine uygun kayıt veritabanında bulunamadı. Farklı bir bölge veya model seçebilirsiniz.`
      : `Veritabanındaki ${vehicleCount} gerçek araç kaydına göre ${activeModelObj.label} ortalama ${priceAvg.toLocaleString('tr-TR')} TL bandında işlem görüyor. Ortalama satış/stok süresi ${avgSaleDays} gün, en yaygın yakıt tipi ise ${topFuel?.[0] || 'Benzin'} (%${Math.round(((topFuel?.[1] || 0) / vehicleCount) * 100)}).`;

  return {
    selected_model_key: activeModelObj.key,
    selected_model_label: activeModelObj.label,
    selected_region: selectedRegion,
    period_months: monthsWindow,
    period_label: `Son ${monthsWindow} Ay`,
    chart_mode: chartMode,
    chart_title: chartTitle,
    vehicle_count: vehicleCount,
    price_min: priceMin,
    price_avg: priceAvg,
    price_max: priceMax,
    trend_pct_label: trendPctLabel,
    trend_positive: trendPctNum >= 0,
    avg_sale_days: avgSaleDays,
    demand_score: demandScore,
    demand_label: demandLabel,
    price_trend: priceTrend,
    available_models: availableModels,
    available_regions: availableRegions,
    ai_note: aiNote,
  };
}
