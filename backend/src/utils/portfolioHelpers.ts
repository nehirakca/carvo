import prisma from '../prisma';

export function computeDaysInStock(vehicle: any): number {
  if (vehicle.status === 'SOLD' && typeof vehicle.days_in_stock === 'number') {
    return vehicle.days_in_stock;
  }
  const entry = vehicle.stock_entry_date ? new Date(vehicle.stock_entry_date) : new Date(vehicle.created_at);
  const end = vehicle.sold_at ? new Date(vehicle.sold_at) : new Date();
  return Math.max(1, Math.round((end.getTime() - entry.getTime()) / (1000 * 60 * 60 * 24)));
}

export function enrichVehicleForRole(vehicle: any, role?: string) {
  const expensesList = Array.isArray(vehicle.expenses) ? vehicle.expenses : [];
  const totalExpenses = expensesList.reduce((acc: number, e: any) => acc + (Number(e.amount) || 0), 0);
  const costPrice = Number(vehicle.cost_price) || 0;
  const totalCost = costPrice + totalExpenses;
  const effectiveSalePrice =
    vehicle.status === 'SOLD' && vehicle.sold_price
      ? Number(vehicle.sold_price)
      : Number(vehicle.price) || 0;
  const estimatedNetProfit = effectiveSalePrice - totalCost;
  const profitMarginPct = totalCost > 0 ? Number(((estimatedNetProfit / totalCost) * 100).toFixed(1)) : 0;
  const daysInStock = computeDaysInStock(vehicle);

  if (role === 'ADMIN') {
    return {
      ...vehicle,
      total_expenses: totalExpenses,
      total_cost: totalCost,
      estimated_net_profit: estimatedNetProfit,
      profit_margin_pct: profitMarginPct,
      days_in_stock: daysInStock,
    };
  }

  // CONSULTANT / CUSTOMER: maliyet, masraf, kâr ve satış/alıcı detaylarını gizle
  const {
    cost_price,
    expenses,
    sale,
    sold_price,
    buyer_name,
    buyer_phone,
    remaining_balance,
    notary_note,
    ...publicFields
  } = vehicle;

  return {
    ...publicFields,
    days_in_stock: role === 'CONSULTANT' ? daysInStock : undefined,
  };
}

export async function computeAdminKpi() {
  const allVehicles = await prisma.vehicle.findMany({
    include: { expenses: true, sale: true },
  });

  const now = new Date();
  const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);

  let activeCount = 0;
  let activeTotalCost = 0;
  let activeMarketValue = 0;
  let preparationCount = 0;
  let preparationTotalExpense = 0;
  let pendingApprovalCount = 0;
  let monthlySoldCount = 0;
  let monthlyTurnover = 0;
  let monthlyNetProfit = 0;
  let totalSoldDays = 0;
  let soldWithDaysCount = 0;

  for (const v of allVehicles) {
    const expSum = v.expenses.reduce((sum, e) => sum + (e.amount || 0), 0);
    const totalCost = (v.cost_price || 0) + expSum;

    if (v.status === 'ACTIVE' || v.status === 'RESERVED') {
      activeCount++;
      activeTotalCost += totalCost;
      activeMarketValue += v.price || 0;
    } else if (v.status === 'PREPARATION') {
      preparationCount++;
      preparationTotalExpense += expSum;
    } else if (v.status === 'PENDING_APPROVAL') {
      pendingApprovalCount++;
    } else if (v.status === 'SOLD') {
      const days = computeDaysInStock(v);
      totalSoldDays += days;
      soldWithDaysCount++;

      const soldDate = v.sold_at ? new Date(v.sold_at) : v.sale?.sale_date ? new Date(v.sale.sale_date) : null;
      if (soldDate && soldDate >= startOfMonth) {
        monthlySoldCount++;
        const sPrice = v.sold_price ?? v.sale?.final_sale_price ?? v.price ?? 0;
        monthlyTurnover += sPrice;
        monthlyNetProfit += sPrice - totalCost;
      }
    }
  }

  const avgDaysToSell = soldWithDaysCount > 0 ? Number((totalSoldDays / soldWithDaysCount).toFixed(1)) : 0;

  return {
    active_count: activeCount,
    active_total_cost: activeTotalCost,
    active_market_value: activeMarketValue,
    preparation_count: preparationCount,
    preparation_total_expense: preparationTotalExpense,
    pending_approval_count: pendingApprovalCount,
    monthly_sold_count: monthlySoldCount,
    monthly_turnover: monthlyTurnover,
    monthly_net_profit: monthlyNetProfit,
    average_days_to_sell: avgDaysToSell,
  };
}

export async function closeVehicleSaleRecord(vehicleId: string, body: any, closedByUserId?: string) {
  const finalSalePrice = Number(body.final_sale_price ?? body.sold_price);
  const buyerName = body.buyer_name ? String(body.buyer_name).trim() : '';
  const buyerPhone = body.buyer_phone ? String(body.buyer_phone).trim() : null;
  const paymentMethod = body.payment_method || 'CASH';
  const remainingBalance = body.remaining_balance ? Number(body.remaining_balance) : 0;
  const notaryNote = body.notary_note ? String(body.notary_note).trim() : null;
  const saleDateStr = body.sale_date || body.sold_at;
  const tradeInVehicle = body.trade_in_vehicle;

  if (!finalSalePrice || finalSalePrice <= 0 || !buyerName) {
    throw new Error('VALIDATION:Gerçekleşen satış fiyatı ve alıcı adı soyadı zorunludur.');
  }

  const existing = await prisma.vehicle.findUnique({
    where: { id: vehicleId },
    include: { expenses: true },
  });

  if (!existing) {
    throw new Error('NOT_FOUND:Araç bulunamadı.');
  }

  let createdTradeInId: string | null = null;
  if (paymentMethod === 'TRADE_IN_CASH' && tradeInVehicle && tradeInVehicle.plate && tradeInVehicle.brand) {
    const cleanTradePlate = String(tradeInVehicle.plate).trim().toUpperCase();
    const randomVin = `TRD${Date.now().toString().slice(-14)}`;
    const tradeInCost = Number(tradeInVehicle.cost_price || 0);
    const createdTradeIn = await prisma.vehicle.create({
      data: {
        plate: cleanTradePlate,
        vin: tradeInVehicle.vin || randomVin,
        brand: String(tradeInVehicle.brand).trim(),
        series_model: String(tradeInVehicle.series_model || 'Takas Aracı').trim(),
        year: parseInt(String(tradeInVehicle.year || 2021), 10),
        km: parseInt(String(tradeInVehicle.km || 50000), 10),
        fuel_type: tradeInVehicle.fuel_type || 'Benzin',
        transmission: tradeInVehicle.transmission || 'Otomatik',
        price: Math.round(tradeInCost * 1.12) || 1000000,
        cost_price: tradeInCost,
        status: 'PREPARATION',
        acquisition_type: 'TRADE_IN',
        damage_status: 'Ekspertiz Bekleniyor',
        location_city: existing.location_city || 'İstanbul',
        location_district: existing.location_district || 'Maslak',
        city_district: existing.city_district || 'İstanbul/Maslak',
        consultant_id: existing.consultant_id || closedByUserId || null,
        cover_image_url: 'https://images.unsplash.com/photo-1549399542-7e3f8b79c341?auto=format&fit=crop&w=800&q=80',
      },
    });
    createdTradeInId = createdTradeIn.id;
  }

  const soldDateObj = saleDateStr ? new Date(saleDateStr) : new Date();
  const entryDate = existing.stock_entry_date ? new Date(existing.stock_entry_date) : new Date(existing.created_at);
  const daysInStock = Math.max(1, Math.round((soldDateObj.getTime() - entryDate.getTime()) / (1000 * 60 * 60 * 24)));
  const totalExpenses = existing.expenses.reduce((s, e) => s + (e.amount || 0), 0);
  const totalCostSnapshot = (existing.cost_price || 0) + totalExpenses;
  const netProfit = finalSalePrice - totalCostSnapshot;

  await prisma.vehicleSale.upsert({
    where: { vehicle_id: vehicleId },
    create: {
      vehicle_id: vehicleId,
      buyer_name: buyerName,
      buyer_phone: buyerPhone,
      final_sale_price: finalSalePrice,
      total_cost_snapshot: totalCostSnapshot,
      net_profit: netProfit,
      payment_method: paymentMethod,
      remaining_balance: remainingBalance,
      trade_in_vehicle_id: createdTradeInId,
      sale_date: soldDateObj,
      days_in_stock: daysInStock,
      notary_note: notaryNote,
      closed_by: closedByUserId || null,
    },
    update: {
      buyer_name: buyerName,
      buyer_phone: buyerPhone,
      final_sale_price: finalSalePrice,
      total_cost_snapshot: totalCostSnapshot,
      net_profit: netProfit,
      payment_method: paymentMethod,
      remaining_balance: remainingBalance,
      trade_in_vehicle_id: createdTradeInId,
      sale_date: soldDateObj,
      days_in_stock: daysInStock,
      notary_note: notaryNote,
      closed_by: closedByUserId || null,
    },
  });

  const updated = await prisma.vehicle.update({
    where: { id: vehicleId },
    data: {
      status: 'SOLD',
      sold_price: finalSalePrice,
      sold_at: soldDateObj,
      buyer_name: buyerName,
      buyer_phone: buyerPhone,
      payment_method: paymentMethod,
      remaining_balance: remainingBalance,
      notary_note: notaryNote,
      trade_in_vehicle_id: createdTradeInId,
      days_in_stock: daysInStock,
    },
    include: {
      expenses: { orderBy: { created_at: 'desc' } },
      sale: true,
      consultant: { select: { id: true, full_name: true, phone: true } },
      approver: { select: { id: true, full_name: true } },
    },
  });

  await prisma.notification.create({
    data: {
      target_role: 'ADMIN',
      title: `Satış Kapatıldı: ${existing.plate}`,
      message: `${existing.brand} ${existing.series_model} (${buyerName}) satışı kapatıldı.`,
      category: 'SALE',
      target_route: 'portfolio',
      related_id: existing.id,
    },
  });

  return updated;
}
