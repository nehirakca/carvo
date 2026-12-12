import { Response } from 'express';
import fs from 'fs';
import ExcelJS from 'exceljs';
import PDFDocument from 'pdfkit';
import prisma from '../prisma';
import { AuthenticatedRequest } from '../middleware/auth';
import { sendError } from './response';

function formatDateTr(d: Date | string | null | undefined): string {
  if (!d) return '-';
  const date = typeof d === 'string' ? new Date(d) : d;
  if (isNaN(date.getTime())) return String(d);
  return date.toLocaleDateString('tr-TR');
}

function formatTl(v: number | null | undefined): string {
  const num = Number(v || 0);
  return `${num.toLocaleString('tr-TR', { maximumFractionDigits: 0 })} TL`;
}

function resolveUnicodeFont(): { regular?: string; bold?: string } {
  const regularCandidates = [
    '/System/Library/Fonts/Supplemental/Arial.ttf',
    '/Library/Fonts/Arial.ttf',
    '/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',
  ];
  const boldCandidates = [
    '/System/Library/Fonts/Supplemental/Arial Bold.ttf',
    '/Library/Fonts/Arial Bold.ttf',
    '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',
  ];
  return {
    regular: regularCandidates.find((p) => fs.existsSync(p)),
    bold: boldCandidates.find((p) => fs.existsSync(p)),
  };
}

function styleHeaderRow(sheet: ExcelJS.Worksheet) {
  const headerRow = sheet.getRow(1);
  headerRow.height = 26;
  headerRow.eachCell((cell) => {
    cell.fill = {
      type: 'pattern',
      pattern: 'solid',
      fgColor: { argb: 'FF1B263B' },
    };
    cell.font = {
      name: 'Calibri',
      size: 11,
      bold: true,
      color: { argb: 'FFFFFFFF' },
    };
    cell.alignment = { vertical: 'middle', horizontal: 'center', wrapText: true };
    cell.border = {
      bottom: { style: 'medium', color: { argb: 'FFC59B27' } },
    };
  });
}

/**
 * GET /api/archive/export/excel
 * ADMIN -> tüm galeri arşivi | CONSULTANT -> yalnızca consultant_id === req.user.id
 */
export async function exportArchiveExcel(req: AuthenticatedRequest, res: Response) {
  try {
    const isAdmin = req.user?.role === 'ADMIN';
    const userId = req.user?.id;

    const vehicleWhere: any = { status: { in: ['SOLD', 'ARCHIVED'] } };
    const customerWhere: any = { OR: [{ is_archived: true }, { lead_status: 'CLOSED' }] };
    const contractWhere: any = {};

    if (!isAdmin && userId) {
      vehicleWhere.consultant_id = userId;
      customerWhere.consultant_id = userId;
      contractWhere.vehicle = { consultant_id: userId };
    }

    const [vehicles, contracts, customers] = await Promise.all([
      prisma.vehicle.findMany({
        where: vehicleWhere,
        include: {
          expenses: true,
          sale: true,
          consultant: { select: { full_name: true } },
        },
        orderBy: { sold_at: 'desc' },
      }),
      prisma.contract.findMany({
        where: contractWhere,
        include: {
          vehicle: { select: { plate: true, brand: true, series_model: true } },
        },
        orderBy: { created_at: 'desc' },
      }),
      prisma.customer.findMany({
        where: customerWhere,
        include: {
          consultant: { select: { full_name: true } },
          interested_vehicle: { select: { brand: true, series_model: true, plate: true } },
        },
        orderBy: { last_contact_at: 'desc' },
      }),
    ]);

    const workbook = new ExcelJS.Workbook();
    workbook.creator = 'Carvo Otomotiv A.Ş.';
    workbook.created = new Date();

    // 1. SHEET: Satılan Araçlar
    const sVehicles = workbook.addWorksheet('Satılan Araçlar');
    sVehicles.columns = [
      { header: 'Plaka', key: 'plate', width: 14 },
      { header: 'Marka/Model', key: 'model', width: 26 },
      { header: 'Yıl', key: 'year', width: 8 },
      { header: 'KM', key: 'km', width: 12 },
      { header: 'Alış Maliyeti (TL)', key: 'cost', width: 18 },
      { header: 'Toplam Masraf (TL)', key: 'expense', width: 18 },
      { header: 'Satış Fiyatı (TL)', key: 'salePrice', width: 18 },
      { header: 'Net Kâr/Zarar (TL)', key: 'netProfit', width: 18 },
      { header: 'Stokta Kalma Süresi (Gün)', key: 'days', width: 22 },
      { header: 'Satış Tarihi', key: 'saleDate', width: 14 },
      { header: 'Alıcı Adı', key: 'buyer', width: 22 },
      { header: 'Ödeme Yöntemi', key: 'payment', width: 16 },
      { header: 'Sorumlu Danışman', key: 'consultant', width: 22 },
    ];
    styleHeaderRow(sVehicles);

    vehicles.forEach((v) => {
      const totalExp = v.expenses.reduce((sum, e) => sum + (e.amount || 0), 0);
      const costPrice = v.cost_price || 0;
      const salePrice = v.sale?.final_sale_price ?? v.sold_price ?? v.price ?? 0;
      const netProfit = v.sale?.net_profit ?? salePrice - (costPrice + totalExp);
      const daysInStock = v.sale?.days_in_stock ?? v.days_in_stock ?? 1;

      sVehicles.addRow({
        plate: v.plate,
        model: `${v.brand} ${v.series_model}`,
        year: v.year,
        km: v.km,
        cost: costPrice,
        expense: totalExp,
        salePrice,
        netProfit,
        days: daysInStock,
        saleDate: formatDateTr(v.sale?.sale_date ?? v.sold_at),
        buyer: v.sale?.buyer_name ?? v.buyer_name ?? '-',
        payment: v.sale?.payment_method ?? v.payment_method ?? 'Nakit / Havale',
        consultant: v.consultant?.full_name ?? 'Merkez',
      });
    });

    const lastDataRow = vehicles.length + 1;
    const totalRowIdx = lastDataRow + 1;
    const totalRow = sVehicles.getRow(totalRowIdx);
    totalRow.getCell(1).value = 'TOPLAM';
    totalRow.getCell(5).value = vehicles.length > 0 ? { formula: `SUM(E2:E${lastDataRow})` } : 0;
    totalRow.getCell(6).value = vehicles.length > 0 ? { formula: `SUM(F2:F${lastDataRow})` } : 0;
    totalRow.getCell(7).value = vehicles.length > 0 ? { formula: `SUM(G2:G${lastDataRow})` } : 0;
    totalRow.getCell(8).value = vehicles.length > 0 ? { formula: `SUM(H2:H${lastDataRow})` } : 0;
    totalRow.font = { bold: true, color: { argb: 'FF1B263B' } };
    totalRow.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFFEF3C7' } };

    ['E', 'F', 'G', 'H'].forEach((col) => {
      sVehicles.getColumn(col).numFmt = '#,##0 "₺"';
    });
    sVehicles.getColumn('D').numFmt = '#,##0';

    // 2. SHEET: Sözleşmeler
    const sContracts = workbook.addWorksheet('Sözleşmeler');
    sContracts.columns = [
      { header: 'Sözleşme No', key: 'no', width: 18 },
      { header: 'Türü', key: 'type', width: 14 },
      { header: 'Araç Plakası', key: 'plate', width: 14 },
      { header: 'Marka/Model', key: 'model', width: 24 },
      { header: 'Satıcı Unvan', key: 'seller', width: 22 },
      { header: 'Alıcı Ad Soyad', key: 'buyer', width: 22 },
      { header: 'Sözleşme Bedeli (TL)', key: 'price', width: 18 },
      { header: 'Kapora (TL)', key: 'deposit', width: 15 },
      { header: 'Ödeme Yöntemi', key: 'payment', width: 15 },
      { header: 'Teslimat Tarihi', key: 'delivery', width: 15 },
      { header: 'Durum', key: 'status', width: 12 },
    ];
    styleHeaderRow(sContracts);

    contracts.forEach((c) => {
      sContracts.addRow({
        no: c.contract_no,
        type: c.contract_type,
        plate: c.vehicle?.plate ?? '-',
        model: c.vehicle ? `${c.vehicle.brand} ${c.vehicle.series_model}` : '-',
        seller: c.seller_name || 'Carvo Otomotiv A.Ş.',
        buyer: c.buyer_name,
        price: c.total_price,
        deposit: c.deposit_amount,
        payment: c.payment_method,
        delivery: c.delivery_date,
        status: c.status,
      });
    });
    ['G', 'H'].forEach((col) => {
      sContracts.getColumn(col).numFmt = '#,##0 "₺"';
    });

    // 3. SHEET: Arşiv Müşteriler
    const sCustomers = workbook.addWorksheet('Arşiv Müşteriler');
    sCustomers.columns = [
      { header: 'Ad Soyad', key: 'name', width: 22 },
      { header: 'Telefon', key: 'phone', width: 16 },
      { header: 'E-Posta', key: 'email', width: 24 },
      { header: 'Müşteri Tipi', key: 'type', width: 14 },
      { header: 'İlgilendiği Araç', key: 'vehicle', width: 24 },
      { header: 'Bütçe Aralığı', key: 'budget', width: 24 },
      { header: 'Sorumlu Danışman', key: 'consultant', width: 22 },
      { header: 'Son Görüşme Tarihi', key: 'lastContact', width: 18 },
    ];
    styleHeaderRow(sCustomers);

    customers.forEach((cust) => {
      const budgetStr =
        cust.budget_min || cust.budget_max
          ? `${formatTl(cust.budget_min)} - ${formatTl(cust.budget_max)}`
          : '-';
      sCustomers.addRow({
        name: cust.full_name,
        phone: cust.phone,
        email: cust.email || '-',
        type: cust.customer_type,
        vehicle: cust.interested_vehicle
          ? `${cust.interested_vehicle.brand} ${cust.interested_vehicle.series_model} (${cust.interested_vehicle.plate})`
          : '-',
        budget: budgetStr,
        consultant: cust.consultant?.full_name ?? 'Atanmamış',
        lastContact: formatDateTr(cust.last_contact_at),
      });
    });

    const today = new Date().toISOString().slice(0, 10);
    const filename = `Carvo_Arsiv_Raporu_${today}.xlsx`;

    res.setHeader(
      'Content-Type',
      'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    );
    res.setHeader('Content-Disposition', `attachment; filename="${filename}"`);

    await workbook.xlsx.write(res);
    res.end();
  } catch (err: any) {
    console.error('Excel export error:', err);
    return sendError(res, err.message || 'Excel dosyası oluşturulamadı', 500);
  }
}

/**
 * GET /api/archive/export/pdf/:type/:id
 * :type = vehicle | contract
 */
export async function exportArchivePdf(req: AuthenticatedRequest, res: Response) {
  try {
    const type = String(req.params.type || '').toLowerCase();
    const id = String(req.params.id || '');
    const isAdmin = req.user?.role === 'ADMIN';
    const userId = req.user?.id;

    if (type !== 'vehicle' && type !== 'contract') {
      return sendError(res, 'Geçersiz belge türü. Yalnızca vehicle veya contract desteklenir.', 400);
    }

    const doc = new PDFDocument({ size: 'A4', margin: 42 });
    const fonts = resolveUnicodeFont();
    const regularFont = fonts.regular || 'Helvetica';
    const boldFont = fonts.bold || 'Helvetica-Bold';

    const drawHeader = (docTitle: string, subtitle: string) => {
      doc.rect(0, 0, doc.page.width, 86).fill('#1B263B');
      doc.rect(0, 86, doc.page.width, 4).fill('#C59B27');
      doc
        .fillColor('#C59B27')
        .font(boldFont)
        .fontSize(20)
        .text('CARVO OTOMOTİV A.Ş.', 42, 22);
      doc
        .fillColor('#FFFFFF')
        .font(regularFont)
        .fontSize(11)
        .text(docTitle, 42, 48);
      doc
        .fillColor('#CBD5E1')
        .font(regularFont)
        .fontSize(9.5)
        .text(`Belge Tarihi: ${formatDateTr(new Date())}  |  ${subtitle}`, 42, 65);
      doc.moveDown(3.2);
      doc.fillColor('#1B263B');
    };

    const drawSectionTitle = (title: string) => {
      doc.moveDown(0.5);
      doc.font(boldFont).fontSize(12).fillColor('#1B263B').text(title);
      const y = doc.y + 2;
      doc.moveTo(42, y).lineTo(doc.page.width - 42, y).strokeColor('#C59B27').lineWidth(1).stroke();
      doc.moveDown(0.5);
    };

    const drawRow = (label: string, value: string) => {
      const startY = doc.y;
      doc.font(boldFont).fontSize(10).fillColor('#475569').text(label, 42, startY, { width: 180 });
      doc.font(regularFont).fontSize(10).fillColor('#0F172A').text(value || '-', 226, startY, { width: 325 });
      doc.moveDown(0.35);
    };

    if (type === 'vehicle') {
      const vehicle = await prisma.vehicle.findUnique({
        where: { id },
        include: {
          expenses: true,
          sale: true,
          consultant: { select: { full_name: true, phone: true } },
        },
      });
      if (!vehicle) return sendError(res, 'Araç kaydı bulunamadı.', 404);
      if (!isAdmin && vehicle.consultant_id !== userId) {
        return sendError(res, 'Bu araç belgesine erişim yetkiniz yok.', 403);
      }

      const filename = `Carvo_Arac_Belgesi_${vehicle.plate.replace(/\s+/g, '_')}.pdf`;
      res.setHeader('Content-Type', 'application/pdf');
      res.setHeader('Content-Disposition', `attachment; filename="${filename}"`);
      doc.pipe(res);

      drawHeader('RESMİ ARŞİV & ARAÇ SATIŞ BELGESİ', `Plaka: ${vehicle.plate}`);

      drawSectionTitle('1. Araç Kimlik & Teknik Bilgileri');
      drawRow('Plaka / Şasi (VIN):', `${vehicle.plate}  /  ${vehicle.vin}`);
      drawRow('Marka / Seri / Model:', `${vehicle.brand} ${vehicle.series_model} ${vehicle.package_name || ''}`.trim());
      drawRow('Model Yılı / KM:', `${vehicle.year}  |  ${vehicle.km.toLocaleString('tr-TR')} km`);
      drawRow('Yakıt / Vites:', `${vehicle.fuel_type}  |  ${vehicle.transmission}`);
      drawRow('Konum:', `${vehicle.location_city || 'İstanbul'} / ${vehicle.location_district || 'Maslak'}`);
      drawRow('Durum:', vehicle.status);

      drawSectionTitle('2. Ekspertiz & Tramer Özeti');
      drawRow('Hasar Durumu:', vehicle.damage_status || 'Hatasız / Boyasız');
      drawRow('Tramer Kaydı:', formatTl(vehicle.tramer_amount));
      drawRow('Motor / Mekanik:', vehicle.engine_mechanic_status || 'Kusursuz');
      drawRow('Muayene Geçerlilik:', vehicle.inspection_valid_until || '-');

      drawSectionTitle('3. Satış & Ödeme Özeti');
      const totalExp = vehicle.expenses.reduce((s, e) => s + (e.amount || 0), 0);
      const salePrice = vehicle.sale?.final_sale_price ?? vehicle.sold_price ?? vehicle.price;
      const netProfit = vehicle.sale?.net_profit ?? salePrice - ((vehicle.cost_price || 0) + totalExp);
      drawRow('Satış Fiyatı:', formatTl(salePrice));
      if (isAdmin) {
        drawRow('Alış Maliyeti / Masraf:', `${formatTl(vehicle.cost_price)}  /  ${formatTl(totalExp)}`);
        drawRow('Net Kâr / Zarar:', formatTl(netProfit));
      }
      drawRow('Alıcı Adı / Telefon:', `${vehicle.sale?.buyer_name || vehicle.buyer_name || '-'} (${vehicle.sale?.buyer_phone || vehicle.buyer_phone || '-'})`);
      drawRow('Ödeme Yöntemi:', vehicle.sale?.payment_method || vehicle.payment_method || 'Nakit / Havale');
      drawRow('Satış Tarihi:', formatDateTr(vehicle.sale?.sale_date || vehicle.sold_at));
      drawRow('Sorumlu Danışman:', vehicle.consultant?.full_name || 'Carvo Merkez');
      if (vehicle.sale?.notary_note || vehicle.notary_note) {
        drawRow('Noter / Teslimat Notu:', vehicle.sale?.notary_note || vehicle.notary_note || '-');
      }
    } else {
      const contract = await prisma.contract.findUnique({
        where: { id },
        include: {
          vehicle: {
            include: { consultant: { select: { full_name: true } } },
          },
        },
      });
      if (!contract) return sendError(res, 'Sözleşme kaydı bulunamadı.', 404);
      if (!isAdmin && contract.vehicle?.consultant_id !== userId) {
        return sendError(res, 'Bu sözleşme belgesine erişim yetkiniz yok.', 403);
      }

      const filename = `Carvo_Sozlesme_${contract.contract_no}.pdf`;
      res.setHeader('Content-Type', 'application/pdf');
      res.setHeader('Content-Disposition', `attachment; filename="${filename}"`);
      doc.pipe(res);

      drawHeader('RESMİ DİJİTAL ARAÇ SATIŞ SÖZLEŞMESİ', `Sözleşme No: ${contract.contract_no}`);

      drawSectionTitle('1. Taraf Bilgileri');
      drawRow('Satıcı Unvan:', contract.seller_name || 'Carvo Otomotiv A.Ş.');
      drawRow('Satıcı Vergi / TC No:', contract.seller_tax_tc || '-');
      drawRow('Alıcı Ad Soyad:', contract.buyer_name);
      drawRow('Alıcı TC Kimlik No:', contract.buyer_tc);

      drawSectionTitle('2. Sözleşme Konusu Araç');
      if (contract.vehicle) {
        drawRow('Plaka / Şasi:', `${contract.vehicle.plate}  /  ${contract.vehicle.vin}`);
        drawRow('Marka / Model:', `${contract.vehicle.brand} ${contract.vehicle.series_model}`);
        drawRow('Yıl / KM:', `${contract.vehicle.year}  |  ${contract.vehicle.km.toLocaleString('tr-TR')} km`);
        drawRow('Ekspertiz / Tramer:', `${contract.vehicle.damage_status || 'Hatasız'} | Tramer: ${formatTl(contract.vehicle.tramer_amount)}`);
      }

      drawSectionTitle('3. Ödeme Planı & Teslimat');
      drawRow('Sözleşme Türü / Durum:', `${contract.contract_type}  |  ${contract.status}`);
      drawRow('Toplam Sözleşme Bedeli:', formatTl(contract.total_price));
      drawRow('Alınan Kapora:', formatTl(contract.deposit_amount));
      drawRow('Kalan Bakiye:', formatTl(Math.max(0, contract.total_price - contract.deposit_amount)));
      drawRow('Ödeme Yöntemi:', contract.payment_method);
      drawRow('Teslimat Tarihi:', contract.delivery_date);
    }

    doc.moveDown(2);
    doc
      .font(regularFont)
      .fontSize(9)
      .fillColor('#64748B')
      .text(
        'Bu belge Carvo Dijital Otomotiv Yönetim Platformu tarafından otomatik üretilmiştir. Elektronik arşiv kaydı geçerlidir.',
        42,
        doc.page.height - 65,
        { align: 'center', width: doc.page.width - 84 }
      );

    doc.end();
  } catch (err: any) {
    console.error('PDF export error:', err);
    if (!res.headersSent) {
      return sendError(res, err.message || 'PDF belgesi oluşturulamadı', 500);
    }
  }
}

/**
 * GET /api/admin/export/vehicles/excel?scope=ALL|SOLD|RESERVED
 * Tüm araç portföyü, satışı gerçekleşenler veya kaporası alınanlar için Excel (.xlsx) üretir.
 */
export async function exportAdminVehiclesExcel(req: AuthenticatedRequest, res: Response) {
  try {
    const scope = String(req.query.scope || 'ALL').toUpperCase();
    const where: any = {};
    let sheetName = 'Tüm Araç Portföyü';
    let filePrefix = 'Carvo_Tum_Arac_Portfoyu';

    if (scope === 'SOLD') {
      where.status = 'SOLD';
      sheetName = 'Satışı Gerçekleşenler';
      filePrefix = 'Carvo_Satilan_Araclar';
    } else if (scope === 'RESERVED') {
      where.status = 'RESERVED';
      sheetName = 'Kaporası Alınanlar';
      filePrefix = 'Carvo_Kaporali_Araclar';
    }

    const vehicles = await prisma.vehicle.findMany({
      where,
      include: {
        expenses: true,
        sale: true,
        consultant: { select: { full_name: true } },
      },
      orderBy: { created_at: 'desc' },
    });

    const workbook = new ExcelJS.Workbook();
    workbook.creator = 'Carvo Otomotiv A.Ş.';
    workbook.created = new Date();

    const sheet = workbook.addWorksheet(sheetName);
    sheet.columns = [
      { header: 'Plaka', key: 'plate', width: 14 },
      { header: 'Marka / Model', key: 'model', width: 26 },
      { header: 'Yıl', key: 'year', width: 8 },
      { header: 'KM', key: 'km', width: 12 },
      { header: 'Durum', key: 'status', width: 16 },
      { header: 'Alış Maliyeti (TL)', key: 'cost', width: 18 },
      { header: 'Masraf (TL)', key: 'expense', width: 15 },
      { header: 'Satış / Liste Fiyatı (TL)', key: 'price', width: 20 },
      { header: 'Kapora Tutarı (TL)', key: 'deposit', width: 18 },
      { header: 'Net Kâr (TL)', key: 'profit', width: 18 },
      { header: 'Stok Günü', key: 'days', width: 12 },
      { header: 'Alıcı / Kapora Notu', key: 'note', width: 24 },
      { header: 'Sorumlu Danışman', key: 'consultant', width: 22 },
    ];
    styleHeaderRow(sheet);

    vehicles.forEach((v) => {
      const exp = v.expenses.reduce((s, e) => s + (e.amount || 0), 0);
      const cost = v.cost_price || 0;
      const effectivePrice = v.status === 'SOLD' ? (v.sale?.final_sale_price ?? v.sold_price ?? v.price) : v.price;
      const profit = v.status === 'SOLD'
        ? (v.sale?.net_profit ?? effectivePrice - (cost + exp))
        : effectivePrice - (cost + exp);

      sheet.addRow({
        plate: v.plate,
        model: `${v.brand} ${v.series_model}`,
        year: v.year,
        km: v.km,
        status: v.status,
        cost,
        expense: exp,
        price: effectivePrice,
        deposit: v.deposit_amount || 0,
        profit,
        days: v.sale?.days_in_stock ?? v.days_in_stock ?? 1,
        note: v.status === 'RESERVED'
          ? (v.deposit_note || 'Kapora alındı')
          : (v.sale?.buyer_name || v.buyer_name || '-'),
        consultant: v.consultant?.full_name || 'Merkez',
      });
    });

    const lastRow = vehicles.length + 1;
    const totalRow = sheet.getRow(lastRow + 1);
    totalRow.getCell(1).value = 'TOPLAM';
    totalRow.getCell(6).value = vehicles.length > 0 ? { formula: `SUM(F2:F${lastRow})` } : 0;
    totalRow.getCell(7).value = vehicles.length > 0 ? { formula: `SUM(G2:G${lastRow})` } : 0;
    totalRow.getCell(8).value = vehicles.length > 0 ? { formula: `SUM(H2:H${lastRow})` } : 0;
    totalRow.getCell(9).value = vehicles.length > 0 ? { formula: `SUM(I2:I${lastRow})` } : 0;
    totalRow.getCell(10).value = vehicles.length > 0 ? { formula: `SUM(J2:J${lastRow})` } : 0;
    totalRow.font = { bold: true, color: { argb: 'FF1B263B' } };
    totalRow.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFFEF3C7' } };

    ['F', 'G', 'H', 'I', 'J'].forEach((col) => {
      sheet.getColumn(col).numFmt = '#,##0 "₺"';
    });
    sheet.getColumn('D').numFmt = '#,##0';

    const today = new Date().toISOString().slice(0, 10);
    const filename = `${filePrefix}_${today}.xlsx`;

    res.setHeader(
      'Content-Type',
      'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    );
    res.setHeader('Content-Disposition', `attachment; filename="${filename}"`);
    await workbook.xlsx.write(res);
    res.end();
  } catch (err: any) {
    console.error('Portfolio Excel export error:', err);
    return sendError(res, err.message || 'Araç portföyü Excel dosyası oluşturulamadı', 500);
  }
}

/**
 * GET /api/admin/export/customers/excel
 * Tüm galeri müşterilerini ilgilenen danışman bilgisiyle Excel (.xlsx) olarak dışa aktarır.
 */
export async function exportAdminCustomersExcel(_req: AuthenticatedRequest, res: Response) {
  try {
    const customers = await prisma.customer.findMany({
      where: { is_archived: false },
      include: {
        consultant: { select: { full_name: true } },
        interested_vehicle: { select: { brand: true, series_model: true, plate: true } },
      },
      orderBy: { last_contact_at: 'desc' },
    });

    const workbook = new ExcelJS.Workbook();
    workbook.creator = 'Carvo Otomotiv A.Ş.';
    workbook.created = new Date();

    const sheet = workbook.addWorksheet('Müşterilerim');
    sheet.columns = [
      { header: 'Ad Soyad', key: 'name', width: 24 },
      { header: 'Telefon', key: 'phone', width: 16 },
      { header: 'E-Posta', key: 'email', width: 24 },
      { header: 'Müşteri Tipi', key: 'type', width: 14 },
      { header: 'Durum', key: 'status', width: 15 },
      { header: 'İlgilendiği Araç', key: 'vehicle', width: 26 },
      { header: 'Bütçe Aralığı', key: 'budget', width: 24 },
      { header: 'İlgilenen Danışman', key: 'consultant', width: 22 },
      { header: 'Notlar', key: 'notes', width: 28 },
      { header: 'Son Görüşme', key: 'lastContact', width: 16 },
    ];
    styleHeaderRow(sheet);

    customers.forEach((c) => {
      const budgetStr =
        c.budget_min || c.budget_max
          ? `${formatTl(c.budget_min)} - ${formatTl(c.budget_max)}`
          : '-';
      sheet.addRow({
        name: c.full_name,
        phone: c.phone,
        email: c.email || '-',
        type: c.customer_type,
        status: c.lead_status,
        vehicle: c.interested_vehicle
          ? `${c.interested_vehicle.brand} ${c.interested_vehicle.series_model} (${c.interested_vehicle.plate})`
          : '-',
        budget: budgetStr,
        consultant: c.consultant?.full_name || 'Atanmamış',
        notes: c.notes || '-',
        lastContact: formatDateTr(c.last_contact_at),
      });
    });

    const today = new Date().toISOString().slice(0, 10);
    const filename = `Carvo_Musteriler_${today}.xlsx`;

    res.setHeader(
      'Content-Type',
      'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    );
    res.setHeader('Content-Disposition', `attachment; filename="${filename}"`);
    await workbook.xlsx.write(res);
    res.end();
  } catch (err: any) {
    console.error('Customers Excel export error:', err);
    return sendError(res, err.message || 'Müşteriler Excel dosyası oluşturulamadı', 500);
  }
}
