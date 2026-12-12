import { Response } from 'express';
import fs from 'fs';
import ExcelJS from 'exceljs';
import PDFDocument from 'pdfkit';
import prisma from '../prisma';
import { AuthUserPayload } from '../middleware/auth';
import { computeDaysInStock } from './portfolioHelpers';

const NAVY_HEX = 'FF1B263B';
const NAVY_PDF = '#1B263B';
const GOLD_HEX = 'FFC59B27';
const GOLD_PDF = '#C59B27';
const GOLD_SOFT_HEX = 'FFF5E6BE';
const BG_LIGHT_HEX = 'FFF4F6F9';
const BORDER_HEX = 'FFE2E8F0';
const SUCCESS_HEX = 'FF16A34A';
const DANGER_HEX = 'FFC62828';
const TEXT_MUTED_PDF = '#64748B';

function formatDateTR(input?: Date | string | null): string {
  if (!input) return '-';
  const d = typeof input === 'string' ? new Date(input) : input;
  if (Number.isNaN(d.getTime())) return String(input).slice(0, 10);
  const dd = String(d.getDate()).padStart(2, '0');
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const yyyy = d.getFullYear();
  return `${dd}.${mm}.${yyyy}`;
}

function formatCurrencyTR(amount?: number | null): string {
  const val = Number(amount || 0);
  return `${val.toLocaleString('tr-TR', { maximumFractionDigits: 0 })} TL`;
}

function paymentMethodLabel(method?: string | null): string {
  switch ((method || '').toUpperCase()) {
    case 'CASH':
    case 'CASH_TRANSFER':
      return 'Nakit / Havale';
    case 'EFT':
      return 'EFT / Havale';
    case 'CREDIT':
    case 'LOAN':
      return 'Taşıt Kredisi';
    case 'TRADE_IN_CASH':
      return 'Takas + Nakit';
    case 'INSTALLMENT':
      return 'Taksitli Ödeme';
    default:
      return method || 'Belirtilmedi';
  }
}

function contractTypeLabel(type?: string | null): string {
  switch ((type || '').toUpperCase()) {
    case 'SALE':
      return 'Satış Sözleşmesi';
    case 'CONSIGNMENT':
      return 'Konsinye Sözleşmesi';
    case 'DEPOSIT':
      return 'Kapora Sözleşmesi';
    default:
      return type || 'Satış';
  }
}

function contractStatusLabel(status?: string | null): string {
  switch ((status || '').toUpperCase()) {
    case 'SIGNED':
      return 'İmzalandı';
    case 'ARCHIVED':
      return 'Arşivlendi';
    case 'DRAFT':
      return 'Taslak';
    default:
      return status || '-';
  }
}

function customerTypeLabel(type?: string | null): string {
  switch ((type || '').toUpperCase()) {
    case 'BUYER':
      return 'Alıcı';
    case 'SELLER':
      return 'Satıcı';
    case 'TRADE_IN':
      return 'Takas';
    case 'FLEET':
      return 'Filo';
    default:
      return type || 'Alıcı';
  }
}

function resolvePdfFonts(): { regular: string; bold: string } {
  const candidates: Array<{ regular: string; bold: string }> = [
    { regular: 'C:\\Windows\\Fonts\\arial.ttf', bold: 'C:\\Windows\\Fonts\\arialbd.ttf' },
    { regular: 'C:\\Windows\\Fonts\\segoeui.ttf', bold: 'C:\\Windows\\Fonts\\segoeuib.ttf' },
    { regular: 'C:\\Windows\\Fonts\\calibri.ttf', bold: 'C:\\Windows\\Fonts\\calibrib.ttf' },
    {
      regular: '/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',
      bold: '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',
    },
    {
      regular: '/System/Library/Fonts/Supplemental/Arial.ttf',
      bold: '/System/Library/Fonts/Supplemental/Arial Bold.ttf',
    },
  ];

  for (const pair of candidates) {
    if (fs.existsSync(pair.regular) && fs.existsSync(pair.bold)) {
      return pair;
    }
  }
  return { regular: 'Helvetica', bold: 'Helvetica-Bold' };
}

function styleHeaderRow(row: ExcelJS.Row) {
  row.height = 28;
  row.eachCell((cell) => {
    cell.fill = {
      type: 'pattern',
      pattern: 'solid',
      fgColor: { argb: NAVY_HEX },
    };
    cell.font = {
      name: 'Calibri',
      size: 11,
      bold: true,
      color: { argb: 'FFFFFFFF' },
    };
    cell.alignment = { vertical: 'middle', horizontal: 'center', wrapText: true };
    cell.border = {
      top: { style: 'thin', color: { argb: NAVY_HEX } },
      bottom: { style: 'medium', color: { argb: GOLD_HEX } },
      left: { style: 'thin', color: { argb: 'FF2E3F5E' } },
      right: { style: 'thin', color: { argb: 'FF2E3F5E' } },
    };
  });
}

function styleDataRow(row: ExcelJS.Row, isEven: boolean) {
  row.height = 22;
  row.eachCell({ includeEmpty: true }, (cell) => {
    cell.font = { name: 'Calibri', size: 10.5, color: { argb: 'FF1B263B' } };
    cell.alignment = { vertical: 'middle' };
    if (isEven) {
      cell.fill = {
        type: 'pattern',
        pattern: 'solid',
        fgColor: { argb: BG_LIGHT_HEX },
      };
    }
    cell.border = {
      top: { style: 'thin', color: { argb: BORDER_HEX } },
      bottom: { style: 'thin', color: { argb: BORDER_HEX } },
      left: { style: 'thin', color: { argb: BORDER_HEX } },
      right: { style: 'thin', color: { argb: BORDER_HEX } },
    };
  });
}

function styleTotalRow(row: ExcelJS.Row) {
  row.height = 26;
  row.eachCell({ includeEmpty: true }, (cell) => {
    cell.fill = {
      type: 'pattern',
      pattern: 'solid',
      fgColor: { argb: GOLD_SOFT_HEX },
    };
    cell.font = {
      name: 'Calibri',
      size: 11,
      bold: true,
      color: { argb: NAVY_HEX },
    };
    cell.alignment = { vertical: 'middle' };
    cell.border = {
      top: { style: 'medium', color: { argb: GOLD_HEX } },
      bottom: { style: 'double', color: { argb: NAVY_HEX } },
      left: { style: 'thin', color: { argb: BORDER_HEX } },
      right: { style: 'thin', color: { argb: BORDER_HEX } },
    };
  });
}

/**
 * 1. Toplu Arşiv Excel (.xlsx) Akışı — Rol Bazlı Veri İzolasyonu
 */
export async function streamArchiveExcel(user: AuthUserPayload, res: Response): Promise<void> {
  const isConsultant = user.role === 'CONSULTANT';

  const [vehicles, contracts, customers] = await Promise.all([
    prisma.vehicle.findMany({
      where: {
        status: { in: ['SOLD', 'ARCHIVED'] },
        ...(isConsultant ? { consultant_id: user.id } : {}),
      },
      orderBy: [{ sold_at: 'desc' }, { created_at: 'desc' }],
      include: {
        expenses: true,
        sale: true,
        consultant: { select: { id: true, full_name: true } },
      },
    }),
    prisma.contract.findMany({
      where: isConsultant ? { vehicle: { consultant_id: user.id } } : {},
      orderBy: { created_at: 'desc' },
      include: {
        vehicle: {
          select: {
            id: true,
            plate: true,
            brand: true,
            series_model: true,
          },
        },
      },
    }),
    prisma.customer.findMany({
      where: {
        ...(isConsultant ? { consultant_id: user.id } : {}),
        OR: [{ is_archived: true }, { lead_status: 'CLOSED' }],
      },
      orderBy: { last_contact_at: 'desc' },
      include: {
        interested_vehicle: {
          select: { plate: true, brand: true, series_model: true },
        },
        consultant: { select: { full_name: true } },
      },
    }),
  ]);

  const workbook = new ExcelJS.Workbook();
  workbook.creator = 'Carvo';
  workbook.created = new Date();
  workbook.modified = new Date();

  const currencyFormat = '#,##0 "₺"';
  const kmFormat = '#,##0';

  // =========================================================================
  // SHEET 1: Satılan Araçlar
  // =========================================================================
  const vehicleSheet = workbook.addWorksheet('Satılan Araçlar', {
    views: [{ state: 'frozen', ySplit: 1 }],
  });

  vehicleSheet.columns = [
    { header: 'Plaka', key: 'plate', width: 15 },
    { header: 'Marka / Model', key: 'model', width: 26 },
    { header: 'Yıl', key: 'year', width: 8 },
    { header: 'KM', key: 'km', width: 13 },
    { header: 'Alış Maliyeti (TL)', key: 'cost', width: 20 },
    { header: 'Toplam Masraf (TL)', key: 'expenses', width: 20 },
    { header: 'Satış Fiyatı (TL)', key: 'salePrice', width: 20 },
    { header: 'Net Kâr/Zarar (TL)', key: 'netProfit', width: 20 },
    { header: 'Stokta Kalma Süresi (Gün)', key: 'daysInStock', width: 22 },
    { header: 'Satış Tarihi', key: 'soldDate', width: 15 },
    { header: 'Alıcı Adı', key: 'buyerName', width: 22 },
    { header: 'Ödeme Yöntemi', key: 'paymentMethod', width: 18 },
    { header: 'Sorumlu Danışman', key: 'consultant', width: 22 },
  ];

  styleHeaderRow(vehicleSheet.getRow(1));
  vehicleSheet.autoFilter = 'A1:M1';

  vehicles.forEach((v, idx) => {
    const costPrice = Number(v.cost_price || 0);
    const totalExpenses = v.expenses.reduce((acc, e) => acc + (Number(e.amount) || 0), 0);
    const salePrice = Number(v.sold_price ?? v.sale?.final_sale_price ?? v.price ?? 0);
    const netProfit =
      v.sale?.net_profit !== undefined && v.sale?.net_profit !== null
        ? Number(v.sale.net_profit)
        : salePrice - (costPrice + totalExpenses);
    const daysInStock = computeDaysInStock(v);
    const soldDateVal = v.sold_at || v.sale?.sale_date || v.created_at;

    const row = vehicleSheet.addRow({
      plate: v.plate,
      model: `${v.brand} ${v.series_model}`,
      year: v.year,
      km: v.km,
      cost: costPrice,
      expenses: totalExpenses,
      salePrice,
      netProfit,
      daysInStock,
      soldDate: formatDateTR(soldDateVal),
      buyerName: v.buyer_name || v.sale?.buyer_name || '-',
      paymentMethod: paymentMethodLabel(v.payment_method || v.sale?.payment_method),
      consultant: v.consultant?.full_name || '-',
    });

    styleDataRow(row, idx % 2 === 1);
    row.getCell('year').alignment = { vertical: 'middle', horizontal: 'center' };
    row.getCell('km').numFmt = kmFormat;
    row.getCell('cost').numFmt = currencyFormat;
    row.getCell('expenses').numFmt = currencyFormat;
    row.getCell('salePrice').numFmt = currencyFormat;
    row.getCell('netProfit').numFmt = currencyFormat;
    row.getCell('netProfit').font = {
      name: 'Calibri',
      size: 10.5,
      bold: true,
      color: { argb: netProfit >= 0 ? SUCCESS_HEX : DANGER_HEX },
    };
    row.getCell('daysInStock').alignment = { vertical: 'middle', horizontal: 'center' };
    row.getCell('soldDate').alignment = { vertical: 'middle', horizontal: 'center' };
  });

  // Toplam Ciro ve Toplam Net Kâr Formül Satırı
  const lastVehicleRow = vehicles.length + 1;
  const totalVehicleRow = vehicleSheet.addRow({
    plate: 'GENEL TOPLAM',
    model: `${vehicles.length} Araç`,
    year: '',
    km: '',
    cost: vehicles.length > 0 ? { formula: `SUM(E2:E${lastVehicleRow})` } : 0,
    expenses: vehicles.length > 0 ? { formula: `SUM(F2:F${lastVehicleRow})` } : 0,
    salePrice: vehicles.length > 0 ? { formula: `SUM(G2:G${lastVehicleRow})` } : 0,
    netProfit: vehicles.length > 0 ? { formula: `SUM(H2:H${lastVehicleRow})` } : 0,
    daysInStock: vehicles.length > 0 ? { formula: `ROUND(AVERAGE(I2:I${lastVehicleRow}),1)` } : 0,
    soldDate: '',
    buyerName: 'Toplam Ciro & Net Kâr',
    paymentMethod: '',
    consultant: '',
  });
  styleTotalRow(totalVehicleRow);
  totalVehicleRow.getCell('cost').numFmt = currencyFormat;
  totalVehicleRow.getCell('expenses').numFmt = currencyFormat;
  totalVehicleRow.getCell('salePrice').numFmt = currencyFormat;
  totalVehicleRow.getCell('netProfit').numFmt = currencyFormat;
  totalVehicleRow.getCell('daysInStock').alignment = { vertical: 'middle', horizontal: 'center' };

  // =========================================================================
  // SHEET 2: Sözleşmeler
  // =========================================================================
  const contractSheet = workbook.addWorksheet('Sözleşmeler', {
    views: [{ state: 'frozen', ySplit: 1 }],
  });

  contractSheet.columns = [
    { header: 'Sözleşme No', key: 'contractNo', width: 20 },
    { header: 'Türü', key: 'type', width: 20 },
    { header: 'Araç Plakası', key: 'plate', width: 15 },
    { header: 'Marka / Model', key: 'model', width: 26 },
    { header: 'Satıcı Unvan', key: 'seller', width: 20 },
    { header: 'Alıcı Ad Soyad', key: 'buyer', width: 22 },
    { header: 'Sözleşme Bedeli (TL)', key: 'totalPrice', width: 22 },
    { header: 'Kapora (TL)', key: 'deposit', width: 18 },
    { header: 'Ödeme Yöntemi', key: 'paymentMethod', width: 18 },
    { header: 'Teslimat Tarihi', key: 'deliveryDate', width: 16 },
    { header: 'Durum', key: 'status', width: 14 },
  ];

  styleHeaderRow(contractSheet.getRow(1));
  contractSheet.autoFilter = 'A1:K1';

  contracts.forEach((c, idx) => {
    const row = contractSheet.addRow({
      contractNo: c.contract_no,
      type: contractTypeLabel(c.contract_type),
      plate: c.vehicle?.plate || '-',
      model: c.vehicle ? `${c.vehicle.brand} ${c.vehicle.series_model}` : '-',
      seller: 'Carvo',
      buyer: c.buyer_name,
      totalPrice: Number(c.total_price || 0),
      deposit: Number(c.deposit_amount || 0),
      paymentMethod: paymentMethodLabel(c.payment_method),
      deliveryDate: formatDateTR(c.delivery_date),
      status: contractStatusLabel(c.status),
    });

    styleDataRow(row, idx % 2 === 1);
    row.getCell('totalPrice').numFmt = currencyFormat;
    row.getCell('deposit').numFmt = currencyFormat;
    row.getCell('deliveryDate').alignment = { vertical: 'middle', horizontal: 'center' };
    row.getCell('status').alignment = { vertical: 'middle', horizontal: 'center' };
  });

  const lastContractRow = contracts.length + 1;
  const totalContractRow = contractSheet.addRow({
    contractNo: 'TOPLAM',
    type: `${contracts.length} Sözleşme`,
    plate: '',
    model: '',
    seller: '',
    buyer: '',
    totalPrice: contracts.length > 0 ? { formula: `SUM(G2:G${lastContractRow})` } : 0,
    deposit: contracts.length > 0 ? { formula: `SUM(H2:H${lastContractRow})` } : 0,
    paymentMethod: '',
    deliveryDate: '',
    status: '',
  });
  styleTotalRow(totalContractRow);
  totalContractRow.getCell('totalPrice').numFmt = currencyFormat;
  totalContractRow.getCell('deposit').numFmt = currencyFormat;

  // =========================================================================
  // SHEET 3: Arşiv Müşteriler
  // =========================================================================
  const customerSheet = workbook.addWorksheet('Arşiv Müşteriler', {
    views: [{ state: 'frozen', ySplit: 1 }],
  });

  customerSheet.columns = [
    { header: 'Ad Soyad', key: 'fullName', width: 24 },
    { header: 'Telefon', key: 'phone', width: 17 },
    { header: 'E-Posta', key: 'email', width: 26 },
    { header: 'Müşteri Tipi', key: 'type', width: 15 },
    { header: 'İlgilendiği Araç', key: 'vehicle', width: 28 },
    { header: 'Bütçe Aralığı', key: 'budget', width: 26 },
    { header: 'Sorumlu Danışman', key: 'consultant', width: 22 },
    { header: 'Son Görüşme Tarihi', key: 'lastContact', width: 18 },
  ];

  styleHeaderRow(customerSheet.getRow(1));
  customerSheet.autoFilter = 'A1:H1';

  customers.forEach((cu, idx) => {
    const budgetText =
      cu.budget_min || cu.budget_max
        ? `${cu.budget_min ? formatCurrencyTR(cu.budget_min) : '-'} - ${
            cu.budget_max ? formatCurrencyTR(cu.budget_max) : '-'
          }`
        : '-';
    const vehicleText = cu.interested_vehicle
      ? `${cu.interested_vehicle.brand} ${cu.interested_vehicle.series_model} (${cu.interested_vehicle.plate})`
      : '-';

    const row = customerSheet.addRow({
      fullName: cu.full_name,
      phone: cu.phone,
      email: cu.email || '-',
      type: customerTypeLabel(cu.customer_type),
      vehicle: vehicleText,
      budget: budgetText,
      consultant: cu.consultant?.full_name || '-',
      lastContact: formatDateTR(cu.last_contact_at),
    });

    styleDataRow(row, idx % 2 === 1);
    row.getCell('type').alignment = { vertical: 'middle', horizontal: 'center' };
    row.getCell('lastContact').alignment = { vertical: 'middle', horizontal: 'center' };
  });

  const todayStr = new Date().toISOString().slice(0, 10);
  const fileName = `Carvo_Arsiv_Raporu_${todayStr}.xlsx`;

  res.setHeader(
    'Content-Type',
    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  );
  res.setHeader('Content-Disposition', `attachment; filename="${fileName}"`);

  await workbook.xlsx.write(res);
  res.end();
}

/**
 * 2. Tekil İşlem PDF Belgesi — vehicle | contract (Tek Sayfa A4, Türkçe UTF-8)
 */
export async function streamArchivePdf(
  user: AuthUserPayload,
  type: string,
  id: string,
  res: Response
): Promise<{ errorStatus?: number; errorMessage?: string }> {
  const normalizedType = type.toLowerCase();
  if (normalizedType !== 'vehicle' && normalizedType !== 'contract') {
    return { errorStatus: 400, errorMessage: 'Geçersiz belge türü. "vehicle" veya "contract" olmalıdır.' };
  }

  const isConsultant = user.role === 'CONSULTANT';
  const fonts = resolvePdfFonts();

  if (normalizedType === 'vehicle') {
    const vehicle = await prisma.vehicle.findUnique({
      where: { id },
      include: {
        expenses: true,
        sale: true,
        consultant: { select: { id: true, full_name: true, phone: true } },
      },
    });

    if (!vehicle) {
      return { errorStatus: 404, errorMessage: 'Arşiv araç kaydı bulunamadı.' };
    }
    if (isConsultant && vehicle.consultant_id !== user.id) {
      return { errorStatus: 403, errorMessage: 'Bu aracın belgesine erişim yetkiniz bulunmamaktadır.' };
    }

    const safePlate = vehicle.plate.replace(/[^A-Za-z0-9_-]/g, '_');
    const fileName = `Carvo_Arac_Belgesi_${safePlate}.pdf`;
    res.setHeader('Content-Type', 'application/pdf');
    res.setHeader('Content-Disposition', `attachment; filename="${fileName}"`);

    const doc = new PDFDocument({ size: 'A4', margin: 40 });
    doc.pipe(res);

    drawPdfHeader(
      doc,
      fonts,
      'ARAÇ SATIŞ & ARŞİV BELGESİ',
      `Plaka: ${vehicle.plate}`,
      `Tarih: ${formatDateTR(new Date())}`
    );

    let y = 115;

    // 1. Araç Kimlik & Teknik Özellikler
    y = drawPdfSectionHeader(doc, fonts, y, '1. ARAÇ KİMLİK VE TEKNİK ÖZELLİKLER');
    y = drawPdfFieldRow(doc, fonts, y, 'Plaka / Şasi No (VIN)', `${vehicle.plate}  |  ${vehicle.vin}`);
    y = drawPdfFieldRow(doc, fonts, y, 'Marka / Seri & Model', `${vehicle.brand} ${vehicle.series_model} (${vehicle.year})`);
    y = drawPdfFieldRow(
      doc,
      fonts,
      y,
      'Kilometre / Yakıt / Vites',
      `${vehicle.km.toLocaleString('tr-TR')} km  •  ${vehicle.fuel_type}  •  ${vehicle.transmission}`
    );
    y = drawPdfFieldRow(
      doc,
      fonts,
      y,
      'Kasa Tipi / Renk',
      `${vehicle.body_type || '-'}  •  ${vehicle.color || '-'}`
    );
    y = drawPdfFieldRow(
      doc,
      fonts,
      y,
      'Konum',
      `${vehicle.location_district || 'Maslak'}, ${vehicle.location_city || 'İstanbul'}`
    );

    y += 10;

    // 2. Ekspertiz & Tramer Özeti
    y = drawPdfSectionHeader(doc, fonts, y, '2. EKSPERTİZ VE TRAMER ÖZETİ');
    y = drawPdfFieldRow(doc, fonts, y, 'Hasar / Boya Durumu', vehicle.damage_status || 'Hatasız / Boyasız');
    y = drawPdfFieldRow(doc, fonts, y, 'Tramer Hasar Kaydı', formatCurrencyTR(vehicle.tramer_amount));
    y = drawPdfFieldRow(doc, fonts, y, 'Motor & Mekanik', vehicle.engine_mechanic_status || 'Kusursuz (%95+)');
    y = drawPdfFieldRow(doc, fonts, y, 'Muayene Geçerlilik', vehicle.inspection_valid_until || '-');
    if (vehicle.notary_note || vehicle.sale?.notary_note) {
      y = drawPdfFieldRow(
        doc,
        fonts,
        y,
        'Noter / Arşiv Notu',
        vehicle.notary_note || vehicle.sale?.notary_note || '-'
      );
    }

    y += 10;

    // 3. Satış & Ödeme Planı
    const salePrice = Number(vehicle.sold_price ?? vehicle.sale?.final_sale_price ?? vehicle.price ?? 0);
    const totalExpenses = vehicle.expenses.reduce((s, e) => s + (Number(e.amount) || 0), 0);
    const costPrice = Number(vehicle.cost_price || 0);
    const netProfit =
      vehicle.sale?.net_profit !== undefined && vehicle.sale?.net_profit !== null
        ? Number(vehicle.sale.net_profit)
        : salePrice - (costPrice + totalExpenses);
    const remaining = Number(vehicle.remaining_balance ?? vehicle.sale?.remaining_balance ?? 0);

    y = drawPdfSectionHeader(doc, fonts, y, '3. SATIŞ VE ÖDEME PLANI');
    y = drawPdfFieldRow(doc, fonts, y, 'Satıcı Kuruluş', 'Carvo');
    y = drawPdfFieldRow(doc, fonts, y, 'Alıcı Ad Soyad', vehicle.buyer_name || vehicle.sale?.buyer_name || '-');
    y = drawPdfFieldRow(doc, fonts, y, 'Alıcı Telefon', vehicle.buyer_phone || vehicle.sale?.buyer_phone || '-');
    y = drawPdfFieldRow(doc, fonts, y, 'Gerçekleşen Satış Fiyatı', formatCurrencyTR(salePrice), true);
    y = drawPdfFieldRow(doc, fonts, y, 'Ödeme Yöntemi', paymentMethodLabel(vehicle.payment_method || vehicle.sale?.payment_method));
    y = drawPdfFieldRow(doc, fonts, y, 'Kalan Bakiye', formatCurrencyTR(remaining));
    y = drawPdfFieldRow(doc, fonts, y, 'Satış Tarihi / Stok Süresi', `${formatDateTR(vehicle.sold_at || vehicle.sale?.sale_date)}  (${computeDaysInStock(vehicle)} gün)`);
    y = drawPdfFieldRow(doc, fonts, y, 'Sorumlu Danışman', vehicle.consultant?.full_name || '-');

    if (!isConsultant) {
      y = drawPdfFieldRow(
        doc,
        fonts,
        y,
        'Maliyet / Masraf / Net Kâr',
        `${formatCurrencyTR(costPrice)}  |  ${formatCurrencyTR(totalExpenses)}  |  ${formatCurrencyTR(netProfit)}`,
        true
      );
    }

    drawPdfFooter(
      doc,
      fonts,
      'Carvo Yetkili / Danışman',
      vehicle.consultant?.full_name || 'Carvo',
      'Alıcı / Müşteri',
      vehicle.buyer_name || vehicle.sale?.buyer_name || 'Alıcı İmza'
    );

    doc.end();
    return {};
  }

  // CONTRACT PDF
  const contract = await prisma.contract.findUnique({
    where: { id },
    include: {
      vehicle: {
        include: {
          consultant: { select: { id: true, full_name: true, phone: true } },
        },
      },
    },
  });

  if (!contract) {
    return { errorStatus: 404, errorMessage: 'Sözleşme kaydı bulunamadı.' };
  }
  if (isConsultant && contract.vehicle?.consultant_id !== user.id) {
    return { errorStatus: 403, errorMessage: 'Bu sözleşme belgesine erişim yetkiniz bulunmamaktadır.' };
  }

  const safeNo = contract.contract_no.replace(/[^A-Za-z0-9_-]/g, '_');
  const fileName = `Carvo_Sozlesme_${safeNo}.pdf`;
  res.setHeader('Content-Type', 'application/pdf');
  res.setHeader('Content-Disposition', `attachment; filename="${fileName}"`);

  const doc = new PDFDocument({ size: 'A4', margin: 40 });
  doc.pipe(res);

  drawPdfHeader(
    doc,
    fonts,
    'RESMİ SÖZLEŞME ARŞİV BELGESİ',
    `Sözleşme No: ${contract.contract_no}`,
    `Tarih: ${formatDateTR(contract.created_at)}`
  );

  let y = 115;

  // 1. Taraflar
  y = drawPdfSectionHeader(doc, fonts, y, '1. SÖZLEŞME TARAFLARI');
  y = drawPdfFieldRow(doc, fonts, y, 'Satıcı Unvan', 'Carvo');
  y = drawPdfFieldRow(doc, fonts, y, 'Satıcı Vergi / MERSİS No', contract.seller_tax_tc || '9870123456');
  y = drawPdfFieldRow(doc, fonts, y, 'Sorumlu Danışman', contract.vehicle?.consultant?.full_name || '-');
  y = drawPdfFieldRow(doc, fonts, y, 'Alıcı Ad Soyad', contract.buyer_name);
  y = drawPdfFieldRow(doc, fonts, y, 'Alıcı T.C. Kimlik No', contract.buyer_tc);

  y += 10;

  // 2. Araç & Ekspertiz Özeti
  const v = contract.vehicle;
  y = drawPdfSectionHeader(doc, fonts, y, '2. SÖZLEŞME KONUSU ARAÇ VE EKSPERTİZ ÖZETİ');
  y = drawPdfFieldRow(doc, fonts, y, 'Plaka / Şasi No (VIN)', `${v.plate}  |  ${v.vin}`);
  y = drawPdfFieldRow(doc, fonts, y, 'Marka / Seri & Model', `${v.brand} ${v.series_model} (${v.year})`);
  y = drawPdfFieldRow(
    doc,
    fonts,
    y,
    'Kilometre / Yakıt / Vites',
    `${v.km.toLocaleString('tr-TR')} km  •  ${v.fuel_type}  •  ${v.transmission}`
  );
  y = drawPdfFieldRow(doc, fonts, y, 'Ekspertiz / Hasar Durumu', v.damage_status || 'Hatasız / Boyasız');
  y = drawPdfFieldRow(doc, fonts, y, 'Tramer Kaydı / Muayene', `${formatCurrencyTR(v.tramer_amount)}  •  Muayene: ${v.inspection_valid_until || '-'}`);

  y += 10;

  // 3. Ödeme Planı & Teslimat
  const remainingAmount = Math.max(0, Number(contract.total_price || 0) - Number(contract.deposit_amount || 0));
  y = drawPdfSectionHeader(doc, fonts, y, '3. ÖDEME PLANI VE TESLİMAT KOŞULLARI');
  y = drawPdfFieldRow(doc, fonts, y, 'Sözleşme Türü / Durumu', `${contractTypeLabel(contract.contract_type)}  •  ${contractStatusLabel(contract.status)}`);
  y = drawPdfFieldRow(doc, fonts, y, 'Toplam Sözleşme Bedeli', formatCurrencyTR(contract.total_price), true);
  y = drawPdfFieldRow(doc, fonts, y, 'Alınan Kapora Tutarı', formatCurrencyTR(contract.deposit_amount));
  y = drawPdfFieldRow(doc, fonts, y, 'Kalan Ödeme Tutarı', formatCurrencyTR(remainingAmount), true);
  y = drawPdfFieldRow(doc, fonts, y, 'Ödeme Yöntemi', paymentMethodLabel(contract.payment_method));
  y = drawPdfFieldRow(doc, fonts, y, 'Planlanan Teslimat Tarihi', formatDateTR(contract.delivery_date));

  drawPdfFooter(
    doc,
    fonts,
    'Satıcı Yetkili (Carvo)',
    v.consultant?.full_name || 'Carvo Yetkilisi',
    'Alıcı / Müşteri',
    contract.buyer_name
  );

  doc.end();
  return {};
}

function drawPdfHeader(
  doc: PDFKit.PDFDocument,
  fonts: { regular: string; bold: string },
  subtitle: string,
  rightLine1: string,
  rightLine2: string
) {
  doc.rect(0, 0, 595.28, 88).fill(NAVY_PDF);
  doc.rect(0, 88, 595.28, 5).fill(GOLD_PDF);

  doc
    .font(fonts.bold)
    .fontSize(22)
    .fillColor('#FFFFFF')
    .text('CARVO', 40, 22, { lineBreak: false });

  doc
    .font(fonts.bold)
    .fontSize(10.5)
    .fillColor(GOLD_PDF)
    .text(subtitle, 40, 52, { lineBreak: false });

  doc
    .font(fonts.bold)
    .fontSize(10)
    .fillColor('#FFFFFF')
    .text(rightLine1, 320, 28, { width: 235, align: 'right', lineBreak: false });

  doc
    .font(fonts.regular)
    .fontSize(9.5)
    .fillColor('#E2E8F0')
    .text(rightLine2, 320, 48, { width: 235, align: 'right', lineBreak: false });
}

function drawPdfSectionHeader(
  doc: PDFKit.PDFDocument,
  fonts: { regular: string; bold: string },
  y: number,
  title: string
): number {
  doc.rect(40, y, 515.28, 22).fill('#F4F6F9');
  doc.rect(40, y, 4, 22).fill(GOLD_PDF);
  doc
    .font(fonts.bold)
    .fontSize(10.5)
    .fillColor(NAVY_PDF)
    .text(title, 52, y + 6, { lineBreak: false });
  return y + 30;
}

function drawPdfFieldRow(
  doc: PDFKit.PDFDocument,
  fonts: { regular: string; bold: string },
  y: number,
  label: string,
  value: string,
  highlight = false
): number {
  doc
    .font(fonts.regular)
    .fontSize(9.5)
    .fillColor(TEXT_MUTED_PDF)
    .text(label, 48, y, { width: 175, lineBreak: false });

  doc
    .font(highlight ? fonts.bold : fonts.regular)
    .fontSize(9.5)
    .fillColor(highlight ? NAVY_PDF : '#1E293B')
    .text(value, 228, y, { width: 320, lineBreak: false, ellipsis: true });

  doc
    .moveTo(48, y + 15)
    .lineTo(548, y + 15)
    .lineWidth(0.5)
    .strokeColor('#E2E8F0')
    .stroke();

  return y + 20;
}

function drawPdfFooter(
  doc: PDFKit.PDFDocument,
  fonts: { regular: string; bold: string },
  leftTitle: string,
  leftName: string,
  rightTitle: string,
  rightName: string
) {
  const footerY = 710;

  doc.rect(40, footerY, 240, 68).lineWidth(0.8).strokeColor('#CBD5E1').stroke();
  doc.rect(315, footerY, 240, 68).lineWidth(0.8).strokeColor('#CBD5E1').stroke();

  doc
    .font(fonts.bold)
    .fontSize(9.5)
    .fillColor(NAVY_PDF)
    .text(leftTitle, 50, footerY + 10, { width: 220, align: 'center', lineBreak: false });
  doc
    .font(fonts.regular)
    .fontSize(9)
    .fillColor(TEXT_MUTED_PDF)
    .text(leftName, 50, footerY + 46, { width: 220, align: 'center', lineBreak: false });

  doc
    .font(fonts.bold)
    .fontSize(9.5)
    .fillColor(NAVY_PDF)
    .text(rightTitle, 325, footerY + 10, { width: 220, align: 'center', lineBreak: false });
  doc
    .font(fonts.regular)
    .fontSize(9)
    .fillColor(TEXT_MUTED_PDF)
    .text(rightName, 325, footerY + 46, { width: 220, align: 'center', lineBreak: false });

  doc
    .font(fonts.regular)
    .fontSize(8)
    .fillColor(TEXT_MUTED_PDF)
    .text(
      'Bu belge Carvo Dijital Arşiv Sistemi tarafından elektronik ortamda oluşturulmuştur.',
      40,
      795,
      { width: 515, align: 'center', lineBreak: false }
    );
}


function leadStatusLabel(status?: string | null): string {
  switch ((status || '').toUpperCase()) {
    case 'POTENTIAL':
      return 'Potansiyel';
    case 'CREDIT_STAGE':
      return 'Kredi Aşaması';
    case 'NEGOTIATION':
      return 'Pazarlıkta';
    case 'CLOSED':
      return 'Kapatıldı';
    default:
      return status || '-';
  }
}

function vehicleStatusLabel(status?: string | null): string {
  switch ((status || '').toUpperCase()) {
    case 'PENDING_APPROVAL':
      return 'Yönetici Onayı Bekliyor';
    case 'ACTIVE':
      return 'Satışta';
    case 'RESERVED':
      return 'Kaporalı';
    case 'PREPARATION':
      return 'Hazırlıkta';
    case 'SOLD':
      return 'Satıldı';
    case 'ARCHIVED':
      return 'Arşiv';
    default:
      return status || '-';
  }
}

/**
 * 3. Danışman Müşterilerim Excel (.xlsx) Dışa Aktarma
 * Yalnızca consultant_id === user.id olan aktif müşteriler (KVKK izole)
 */
export async function streamConsultantCustomersExcel(
  user: AuthUserPayload,
  res: Response
): Promise<void> {
  const customers = await prisma.customer.findMany({
    where: {
      consultant_id: user.id,
      is_archived: false,
    },
    orderBy: { last_contact_at: 'desc' },
    include: {
      interested_vehicle: {
        select: { plate: true, brand: true, series_model: true },
      },
    },
  });

  const workbook = new ExcelJS.Workbook();
  workbook.creator = 'Carvo';
  workbook.created = new Date();
  workbook.modified = new Date();

  const currencyFormat = '#,##0 "₺"';
  const sheet = workbook.addWorksheet('Müşterilerim', {
    views: [{ state: 'frozen', ySplit: 1 }],
  });

  sheet.columns = [
    { header: 'Ad Soyad', key: 'fullName', width: 24 },
    { header: 'Telefon', key: 'phone', width: 17 },
    { header: 'E-Posta', key: 'email', width: 26 },
    { header: 'T.C. / Vergi No', key: 'tcTaxNo', width: 17 },
    { header: 'Müşteri Tipi', key: 'type', width: 14 },
    { header: 'Aşama Durumu', key: 'leadStatus', width: 16 },
    { header: 'İlgilendiği Araç', key: 'vehicle', width: 28 },
    { header: 'Min Bütçe (TL)', key: 'budgetMin', width: 18 },
    { header: 'Max Bütçe (TL)', key: 'budgetMax', width: 18 },
    { header: 'Görüşme Notları', key: 'notes', width: 32 },
    { header: 'Son Görüşme Tarihi', key: 'lastContact', width: 18 },
  ];

  styleHeaderRow(sheet.getRow(1));
  sheet.autoFilter = 'A1:K1';

  customers.forEach((cu, idx) => {
    const vehicleText = cu.interested_vehicle
      ? `${cu.interested_vehicle.brand} ${cu.interested_vehicle.series_model} (${cu.interested_vehicle.plate})`
      : '-';

    const row = sheet.addRow({
      fullName: cu.full_name,
      phone: cu.phone,
      email: cu.email || '-',
      tcTaxNo: cu.tc_tax_no || '-',
      type: customerTypeLabel(cu.customer_type),
      leadStatus: leadStatusLabel(cu.lead_status),
      vehicle: vehicleText,
      budgetMin: cu.budget_min ? Number(cu.budget_min) : '',
      budgetMax: cu.budget_max ? Number(cu.budget_max) : '',
      notes: cu.notes || '-',
      lastContact: formatDateTR(cu.last_contact_at),
    });

    styleDataRow(row, idx % 2 === 1);
    row.getCell('type').alignment = { vertical: 'middle', horizontal: 'center' };
    row.getCell('leadStatus').alignment = { vertical: 'middle', horizontal: 'center' };
    if (cu.budget_min) row.getCell('budgetMin').numFmt = currencyFormat;
    if (cu.budget_max) row.getCell('budgetMax').numFmt = currencyFormat;
    row.getCell('lastContact').alignment = { vertical: 'middle', horizontal: 'center' };
  });

  const lastRow = customers.length + 1;
  const totalRow = sheet.addRow({
    fullName: 'TOPLAM MÜŞTERİ',
    phone: `${customers.length} Kayıt`,
    email: '',
    tcTaxNo: '',
    type: '',
    leadStatus: '',
    vehicle: 'Ortalama Bütçe',
    budgetMin: customers.length > 0 ? { formula: `IFERROR(AVERAGE(H2:H${lastRow}),0)` } : 0,
    budgetMax: customers.length > 0 ? { formula: `IFERROR(AVERAGE(I2:I${lastRow}),0)` } : 0,
    notes: `Sorumlu Danışman: ${user.full_name}`,
    lastContact: formatDateTR(new Date()),
  });
  styleTotalRow(totalRow);
  totalRow.getCell('budgetMin').numFmt = currencyFormat;
  totalRow.getCell('budgetMax').numFmt = currencyFormat;

  const todayStr = new Date().toISOString().slice(0, 10);
  const fileName = `Carvo_Musterilerim_${todayStr}.xlsx`;
  res.setHeader(
    'Content-Type',
    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  );
  res.setHeader('Content-Disposition', `attachment; filename="${fileName}"`);

  await workbook.xlsx.write(res);
  res.end();
}

/**
 * 4. Danışman Araç Portföyüm Excel (.xlsx) Dışa Aktarma
 * scope: ALL (Tümü — 3 sekmeli) | SOLD (Satışı Gerçekleşenler) | RESERVED (Kaporası Alınanlar)
 */
export async function streamConsultantVehiclesExcel(
  user: AuthUserPayload,
  scopeRaw: string | undefined,
  res: Response
): Promise<void> {
  const scope = ['ALL', 'SOLD', 'RESERVED'].includes((scopeRaw || 'ALL').toUpperCase())
    ? (scopeRaw || 'ALL').toUpperCase()
    : 'ALL';

  const allVehicles = await prisma.vehicle.findMany({
    where: {
      consultant_id: user.id,
      ...(scope === 'SOLD' ? { status: 'SOLD' } : scope === 'RESERVED' ? { status: 'RESERVED' } : {}),
    },
    orderBy: [{ created_at: 'desc' }],
    include: {
      sale: true,
    },
  });

  const soldVehicles = allVehicles.filter((v) => v.status === 'SOLD');
  const reservedVehicles = allVehicles.filter((v) => v.status === 'RESERVED');

  const workbook = new ExcelJS.Workbook();
  workbook.creator = 'Carvo';
  workbook.created = new Date();
  workbook.modified = new Date();

  const currencyFormat = '#,##0 "₺"';
  const kmFormat = '#,##0';

  const addAllSheet = (rows: typeof allVehicles) => {
    const sheet = workbook.addWorksheet('Tüm Portföyüm', {
      views: [{ state: 'frozen', ySplit: 1 }],
    });
    sheet.columns = [
      { header: 'Plaka', key: 'plate', width: 15 },
      { header: 'Marka / Model', key: 'model', width: 26 },
      { header: 'Yıl', key: 'year', width: 8 },
      { header: 'KM', key: 'km', width: 13 },
      { header: 'Yakıt / Vites', key: 'fuelGear', width: 20 },
      { header: 'Durum', key: 'status', width: 22 },
      { header: 'İlan Fiyatı (TL)', key: 'price', width: 19 },
      { header: 'Alınan Kapora (TL)', key: 'deposit', width: 19 },
      { header: 'Satış Fiyatı (TL)', key: 'soldPrice', width: 19 },
      { header: 'Stok Yaşı (Gün)', key: 'daysInStock', width: 16 },
      { header: 'Konum', key: 'location', width: 20 },
      { header: 'Hasar / Tramer', key: 'damage', width: 26 },
    ];
    styleHeaderRow(sheet.getRow(1));
    sheet.autoFilter = 'A1:L1';

    rows.forEach((v, idx) => {
      const sPrice = v.status === 'SOLD' ? Number(v.sold_price ?? v.sale?.final_sale_price ?? v.price ?? 0) : 0;
      const deposit = Number(v.deposit_amount || 0);
      const row = sheet.addRow({
        plate: v.plate,
        model: `${v.brand} ${v.series_model}`,
        year: v.year,
        km: v.km,
        fuelGear: `${v.fuel_type} / ${v.transmission}`,
        status: vehicleStatusLabel(v.status),
        price: Number(v.price || 0),
        deposit,
        soldPrice: sPrice,
        daysInStock: computeDaysInStock(v),
        location: `${v.location_district || 'Maslak'}, ${v.location_city || 'İstanbul'}`,
        damage: `${v.damage_status || 'Hatasız'} (${formatCurrencyTR(v.tramer_amount)})`,
      });
      styleDataRow(row, idx % 2 === 1);
      row.getCell('year').alignment = { vertical: 'middle', horizontal: 'center' };
      row.getCell('km').numFmt = kmFormat;
      row.getCell('status').alignment = { vertical: 'middle', horizontal: 'center' };
      row.getCell('price').numFmt = currencyFormat;
      row.getCell('deposit').numFmt = currencyFormat;
      row.getCell('soldPrice').numFmt = currencyFormat;
      row.getCell('daysInStock').alignment = { vertical: 'middle', horizontal: 'center' };
    });

    const lastRow = rows.length + 1;
    const totalRow = sheet.addRow({
      plate: 'GENEL TOPLAM',
      model: `${rows.length} Araç`,
      year: '',
      km: '',
      fuelGear: '',
      status: '',
      price: rows.length > 0 ? { formula: `SUM(G2:G${lastRow})` } : 0,
      deposit: rows.length > 0 ? { formula: `SUM(H2:H${lastRow})` } : 0,
      soldPrice: rows.length > 0 ? { formula: `SUM(I2:I${lastRow})` } : 0,
      daysInStock: rows.length > 0 ? { formula: `ROUND(AVERAGE(J2:J${lastRow}),1)` } : 0,
      location: `Danışman: ${user.full_name}`,
      damage: '',
    });
    styleTotalRow(totalRow);
    totalRow.getCell('price').numFmt = currencyFormat;
    totalRow.getCell('deposit').numFmt = currencyFormat;
    totalRow.getCell('soldPrice').numFmt = currencyFormat;
    totalRow.getCell('daysInStock').alignment = { vertical: 'middle', horizontal: 'center' };
  };

  const addSoldSheet = (rows: typeof allVehicles) => {
    const sheet = workbook.addWorksheet('Satışı Gerçekleşenler', {
      views: [{ state: 'frozen', ySplit: 1 }],
    });
    sheet.columns = [
      { header: 'Plaka', key: 'plate', width: 15 },
      { header: 'Marka / Model', key: 'model', width: 26 },
      { header: 'Yıl', key: 'year', width: 8 },
      { header: 'KM', key: 'km', width: 13 },
      { header: 'İlan Fiyatı (TL)', key: 'listPrice', width: 19 },
      { header: 'Satış Fiyatı (TL)', key: 'salePrice', width: 20 },
      { header: 'Alıcı Ad Soyad', key: 'buyerName', width: 22 },
      { header: 'Alıcı Telefon', key: 'buyerPhone', width: 17 },
      { header: 'Ödeme Yöntemi', key: 'paymentMethod', width: 18 },
      { header: 'Satış Tarihi', key: 'soldDate', width: 15 },
      { header: 'Stok Süresi (Gün)', key: 'daysInStock', width: 17 },
      { header: 'Noter / Satış Notu', key: 'notaryNote', width: 28 },
    ];
    styleHeaderRow(sheet.getRow(1));
    sheet.autoFilter = 'A1:L1';

    rows.forEach((v, idx) => {
      const salePrice = Number(v.sold_price ?? v.sale?.final_sale_price ?? v.price ?? 0);
      const row = sheet.addRow({
        plate: v.plate,
        model: `${v.brand} ${v.series_model}`,
        year: v.year,
        km: v.km,
        listPrice: Number(v.price || 0),
        salePrice,
        buyerName: v.buyer_name || v.sale?.buyer_name || '-',
        buyerPhone: v.buyer_phone || v.sale?.buyer_phone || '-',
        paymentMethod: paymentMethodLabel(v.payment_method || v.sale?.payment_method),
        soldDate: formatDateTR(v.sold_at || v.sale?.sale_date || v.created_at),
        daysInStock: computeDaysInStock(v),
        notaryNote: v.notary_note || v.sale?.notary_note || '-',
      });
      styleDataRow(row, idx % 2 === 1);
      row.getCell('year').alignment = { vertical: 'middle', horizontal: 'center' };
      row.getCell('km').numFmt = kmFormat;
      row.getCell('listPrice').numFmt = currencyFormat;
      row.getCell('salePrice').numFmt = currencyFormat;
      row.getCell('salePrice').font = {
        name: 'Calibri',
        size: 10.5,
        bold: true,
        color: { argb: SUCCESS_HEX },
      };
      row.getCell('soldDate').alignment = { vertical: 'middle', horizontal: 'center' };
      row.getCell('daysInStock').alignment = { vertical: 'middle', horizontal: 'center' };
    });

    const lastRow = rows.length + 1;
    const totalRow = sheet.addRow({
      plate: 'TOPLAM SATIŞ',
      model: `${rows.length} Araç`,
      year: '',
      km: '',
      listPrice: rows.length > 0 ? { formula: `SUM(E2:E${lastRow})` } : 0,
      salePrice: rows.length > 0 ? { formula: `SUM(F2:F${lastRow})` } : 0,
      buyerName: 'Toplam Ciro',
      buyerPhone: '',
      paymentMethod: '',
      soldDate: '',
      daysInStock: rows.length > 0 ? { formula: `ROUND(AVERAGE(K2:K${lastRow}),1)` } : 0,
      notaryNote: `Danışman: ${user.full_name}`,
    });
    styleTotalRow(totalRow);
    totalRow.getCell('listPrice').numFmt = currencyFormat;
    totalRow.getCell('salePrice').numFmt = currencyFormat;
    totalRow.getCell('daysInStock').alignment = { vertical: 'middle', horizontal: 'center' };
  };

  const addReservedSheet = (rows: typeof allVehicles) => {
    const sheet = workbook.addWorksheet('Kaporası Alınanlar', {
      views: [{ state: 'frozen', ySplit: 1 }],
    });
    sheet.columns = [
      { header: 'Plaka', key: 'plate', width: 15 },
      { header: 'Marka / Model', key: 'model', width: 26 },
      { header: 'Yıl', key: 'year', width: 8 },
      { header: 'KM', key: 'km', width: 13 },
      { header: 'Yakıt / Vites', key: 'fuelGear', width: 20 },
      { header: 'İlan Fiyatı (TL)', key: 'price', width: 19 },
      { header: 'Alınan Kapora (TL)', key: 'deposit', width: 20 },
      { header: 'Kalan Bakiye (TL)', key: 'remaining', width: 20 },
      { header: 'Kapora Notu', key: 'depositNote', width: 28 },
      { header: 'Stok Yaşı (Gün)', key: 'daysInStock', width: 16 },
      { header: 'Konum', key: 'location', width: 20 },
    ];
    styleHeaderRow(sheet.getRow(1));
    sheet.autoFilter = 'A1:K1';

    rows.forEach((v, idx) => {
      const price = Number(v.price || 0);
      const deposit = Number(v.deposit_amount || 0);
      const remaining = Math.max(0, price - deposit);
      const row = sheet.addRow({
        plate: v.plate,
        model: `${v.brand} ${v.series_model}`,
        year: v.year,
        km: v.km,
        fuelGear: `${v.fuel_type} / ${v.transmission}`,
        price,
        deposit,
        remaining,
        depositNote: v.deposit_note || '-',
        daysInStock: computeDaysInStock(v),
        location: `${v.location_district || 'Maslak'}, ${v.location_city || 'İstanbul'}`,
      });
      styleDataRow(row, idx % 2 === 1);
      row.getCell('year').alignment = { vertical: 'middle', horizontal: 'center' };
      row.getCell('km').numFmt = kmFormat;
      row.getCell('price').numFmt = currencyFormat;
      row.getCell('deposit').numFmt = currencyFormat;
      row.getCell('deposit').font = {
        name: 'Calibri',
        size: 10.5,
        bold: true,
        color: { argb: 'FFE65100' },
      };
      row.getCell('remaining').numFmt = currencyFormat;
      row.getCell('daysInStock').alignment = { vertical: 'middle', horizontal: 'center' };
    });

    const lastRow = rows.length + 1;
    const totalRow = sheet.addRow({
      plate: 'TOPLAM KAPORALI',
      model: `${rows.length} Araç`,
      year: '',
      km: '',
      fuelGear: '',
      price: rows.length > 0 ? { formula: `SUM(F2:F${lastRow})` } : 0,
      deposit: rows.length > 0 ? { formula: `SUM(G2:G${lastRow})` } : 0,
      remaining: rows.length > 0 ? { formula: `SUM(H2:H${lastRow})` } : 0,
      depositNote: `Danışman: ${user.full_name}`,
      daysInStock: rows.length > 0 ? { formula: `ROUND(AVERAGE(J2:J${lastRow}),1)` } : 0,
      location: '',
    });
    styleTotalRow(totalRow);
    totalRow.getCell('price').numFmt = currencyFormat;
    totalRow.getCell('deposit').numFmt = currencyFormat;
    totalRow.getCell('remaining').numFmt = currencyFormat;
    totalRow.getCell('daysInStock').alignment = { vertical: 'middle', horizontal: 'center' };
  };

  if (scope === 'ALL') {
    addAllSheet(allVehicles);
    addSoldSheet(soldVehicles);
    addReservedSheet(reservedVehicles);
  } else if (scope === 'SOLD') {
    addSoldSheet(soldVehicles);
  } else {
    addReservedSheet(reservedVehicles);
  }

  const todayStr = new Date().toISOString().slice(0, 10);
  const scopeSlug =
    scope === 'SOLD' ? 'Satilanlar' : scope === 'RESERVED' ? 'Kaporalilar' : 'Tumu';
  const fileName = `Carvo_Portfoyum_${scopeSlug}_${todayStr}.xlsx`;

  res.setHeader(
    'Content-Type',
    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  );
  res.setHeader('Content-Disposition', `attachment; filename="${fileName}"`);

  await workbook.xlsx.write(res);
  res.end();
}
