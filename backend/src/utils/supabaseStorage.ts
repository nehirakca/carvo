import fs from 'fs';
import path from 'path';

const DEFAULT_BUCKET = 'carvo-media';

let bucketChecked = false;

function getSupabaseConfig() {
  const url = (process.env.SUPABASE_URL || '').trim().replace(/\/+$/, '');
  const serviceKey = (process.env.SUPABASE_SERVICE_ROLE_KEY || '').trim();
  const bucket = (process.env.SUPABASE_STORAGE_BUCKET || DEFAULT_BUCKET).trim() || DEFAULT_BUCKET;
  return { url, serviceKey, bucket };
}

export function isSupabaseStorageEnabled(): boolean {
  const { url, serviceKey } = getSupabaseConfig();
  return Boolean(url && serviceKey);
}

async function ensurePublicBucket(): Promise<void> {
  if (bucketChecked) return;
  const { url, serviceKey, bucket } = getSupabaseConfig();
  if (!url || !serviceKey) return;

  try {
    const checkRes = await fetch(`${url}/storage/v1/bucket/${encodeURIComponent(bucket)}`, {
      method: 'GET',
      headers: {
        Authorization: `Bearer ${serviceKey}`,
        apikey: serviceKey,
      },
    });

    if (checkRes.ok) {
      bucketChecked = true;
      return;
    }

    if (checkRes.status === 404 || checkRes.status === 400) {
      const createRes = await fetch(`${url}/storage/v1/bucket`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${serviceKey}`,
          apikey: serviceKey,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          id: bucket,
          name: bucket,
          public: true,
        }),
      });
      if (createRes.ok || createRes.status === 409) {
        bucketChecked = true;
      } else {
        const body = await createRes.text().catch(() => '');
        console.error(`Supabase bucket create failed (${createRes.status}): ${body}`);
      }
    } else {
      const body = await checkRes.text().catch(() => '');
      console.error(`Supabase bucket check failed (${checkRes.status}): ${body}`);
    }
  } catch (err) {
    console.warn('Supabase bucket check warning:', err);
  }
}

export interface UploadAssetParams {
  folder: string; // e.g. "photos", "avatars", "videos", "documents"
  fileName: string;
  buffer: Buffer;
  contentType: string;
  localSubdir?: string; // e.g. "" for /uploads/<fileName>, "documents" for /uploads/documents/<fileName>
}

/**
 * SUPABASE_URL + SUPABASE_SERVICE_ROLE_KEY tanımlıysa dosyayı kalıcı Supabase Storage
 * public bucket'ına yükleyip HTTPS URL döner. Tanımlı değilse yerel /uploads/ klasörüne yazar.
 */
export async function uploadPublicAsset(params: UploadAssetParams): Promise<string> {
  const { folder, fileName, buffer, contentType, localSubdir } = params;

  if (isSupabaseStorageEnabled()) {
    const { url, serviceKey, bucket } = getSupabaseConfig();
    await ensurePublicBucket();

    const cleanFolder = folder.replace(/^\/+|\/+$/g, '');
    const objectPath = cleanFolder ? `${cleanFolder}/${fileName}` : fileName;
    const uploadEndpoint = `${url}/storage/v1/object/${encodeURIComponent(bucket)}/${objectPath
      .split('/')
      .map(encodeURIComponent)
      .join('/')}`;

    const res = await fetch(uploadEndpoint, {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${serviceKey}`,
        apikey: serviceKey,
        'Content-Type': contentType || 'application/octet-stream',
        'x-upsert': 'true',
      },
      body: new Uint8Array(buffer),
    });

    if (res.ok) {
      return `${url}/storage/v1/object/public/${encodeURIComponent(bucket)}/${objectPath
        .split('/')
        .map(encodeURIComponent)
        .join('/')}`;
    }

    const errText = await res.text().catch(() => '');
    console.error(`Supabase Storage upload failed (${res.status}): ${errText} — yerel diske yedekleniyor.`);
  }

  // Yerel disk fallback (/uploads veya /uploads/<localSubdir>)
  const baseUploadsDir = path.join(process.cwd(), 'uploads');
  const targetDir = localSubdir ? path.join(baseUploadsDir, localSubdir) : baseUploadsDir;
  if (!fs.existsSync(targetDir)) {
    fs.mkdirSync(targetDir, { recursive: true });
  }
  fs.writeFileSync(path.join(targetDir, fileName), buffer);

  return localSubdir ? `/uploads/${localSubdir}/${fileName}` : `/uploads/${fileName}`;
}

/**
 * Supabase Storage URL veya yerel /uploads/ yolundaki dosyayı güvenle siler.
 */
export async function deletePublicAsset(fileUrl?: string | null): Promise<void> {
  if (!fileUrl) return;

  try {
    if (isSupabaseStorageEnabled() && fileUrl.includes('/storage/v1/object/public/')) {
      const { url, serviceKey } = getSupabaseConfig();
      const marker = '/storage/v1/object/public/';
      const idx = fileUrl.indexOf(marker);
      if (idx >= 0) {
        const rest = fileUrl.slice(idx + marker.length);
        const slashIdx = rest.indexOf('/');
        if (slashIdx > 0) {
          const bucket = rest.slice(0, slashIdx);
          const objectPath = rest.slice(slashIdx + 1);
          await fetch(`${url}/storage/v1/object/${bucket}/${objectPath}`, {
            method: 'DELETE',
            headers: {
              Authorization: `Bearer ${serviceKey}`,
              apikey: serviceKey,
            },
          });
          return;
        }
      }
    }

    if (fileUrl.startsWith('/uploads/')) {
      const diskPath = path.join(process.cwd(), fileUrl.replace(/^\/+/, ''));
      if (fs.existsSync(diskPath)) {
        fs.unlinkSync(diskPath);
      }
    }
  } catch (err) {
    console.warn('deletePublicAsset warning:', err);
  }
}
