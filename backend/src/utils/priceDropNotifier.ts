import prisma from '../prisma';

interface PriceDropParams {
  vehicleId: string;
  plate: string;
  brand: string;
  seriesModel: string;
  year: number;
  oldPrice: number;
  newPrice: number;
}

function formatTry(amount: number): string {
  return `${Math.round(amount).toLocaleString('tr-TR')} ₺`;
}

/**
 * Bir aracın satış fiyatı düştüğünde, o aracı favorilerine eklemiş tüm aktif kullanıcılara
 * otomatik "Fiyat Düştü" bildirimi oluşturur ve bilgilendirilen kullanıcı sayısını döner.
 */
export async function notifyFavoritedUsersOnPriceDrop(params: PriceDropParams): Promise<number> {
  const { vehicleId, plate, brand, seriesModel, year, oldPrice, newPrice } = params;

  if (!Number.isFinite(oldPrice) || !Number.isFinite(newPrice) || oldPrice <= 0 || newPrice <= 0) {
    return 0;
  }
  if (newPrice >= oldPrice) {
    return 0;
  }

  const favorites = await prisma.favorite.findMany({
    where: { vehicle_id: vehicleId },
    include: {
      user: {
        select: { id: true, role: true, is_active: true },
      },
    },
  });

  const activeFavUsers = favorites.filter((f) => f.user && f.user.is_active);
  if (activeFavUsers.length === 0) {
    return 0;
  }

  const dropAmount = oldPrice - newPrice;
  const dropPercent = Math.max(1, Math.round((dropAmount / oldPrice) * 100));
  const title = 'Favori Aracında Fiyat Düştü!';
  const message = `Favorilerinize eklediğiniz ${year} ${brand} ${seriesModel} (${plate}) aracının fiyatı ${formatTry(oldPrice)} yerine ${formatTry(newPrice)} oldu (${formatTry(dropAmount)} / %${dropPercent} indirim).`;

  await prisma.notification.createMany({
    data: activeFavUsers.map((fav) => ({
      user_id: fav.user_id,
      target_role: fav.user.role || 'CUSTOMER',
      title,
      message,
      category: 'PRICE_DROP',
      target_route: `vehicle_detail/${vehicleId}`,
      related_id: vehicleId,
      is_read: false,
    })),
  });

  return activeFavUsers.length;
}
