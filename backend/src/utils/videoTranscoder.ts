import { execFile } from 'child_process';
import fs from 'fs';
import path from 'path';

let cachedFfmpegPath: string | null | undefined;

function resolveFfmpegPath(): string | null {
  if (cachedFfmpegPath !== undefined) return cachedFfmpegPath;
  try {
    // eslint-disable-next-line @typescript-eslint/no-var-requires
    const staticPath = require('ffmpeg-static') as string | null;
    if (staticPath && fs.existsSync(staticPath)) {
      cachedFfmpegPath = staticPath;
      return cachedFfmpegPath;
    }
  } catch {
    // ffmpeg-static yüklü değilse sistem PATH'inde aranır
  }
  cachedFfmpegPath = 'ffmpeg';
  return cachedFfmpegPath;
}

/**
 * Yüklenen herhangi bir videoyu (Samsung HEVC/hvc1, 4K, HDR, MOV, WebM veya moov-at-end MP4)
 * tüm Android cihazlar, emülatörler ve iOS'ta sorunsuz oynayan
 * H.264 (Baseline/Main, yuv420p, maks 720p) + AAC + faststart MP4 formatına dönüştürür.
 */
export async function transcodeVideoToUniversalMp4(
  inputPath: string,
  outputPath: string
): Promise<boolean> {
  const ffmpegBin = resolveFfmpegPath();
  if (!ffmpegBin) return false;

  const args = [
    '-y',
    '-i',
    inputPath,
    '-vf',
    "scale='min(1280,iw)':'min(720,ih)':force_original_aspect_ratio=decrease,scale=trunc(iw/2)*2:trunc(ih/2)*2",
    '-c:v',
    'libx264',
    '-profile:v',
    'main',
    '-level:v',
    '3.1',
    '-pix_fmt',
    'yuv420p',
    '-preset',
    'veryfast',
    '-crf',
    '24',
    '-c:a',
    'aac',
    '-b:a',
    '128k',
    '-ac',
    '2',
    '-movflags',
    '+faststart',
    outputPath,
  ];

  return new Promise<boolean>((resolve) => {
    execFile(
      ffmpegBin,
      args,
      { timeout: 120000, maxBuffer: 10 * 1024 * 1024 },
      (err) => {
        if (err) {
          console.error('Video transcode error:', err.message);
          resolve(false);
          return;
        }
        try {
          const stat = fs.statSync(outputPath);
          resolve(stat.size > 0);
        } catch {
          resolve(false);
        }
      }
    );
  });
}

/**
 * Ham video tamponunu geçici dosyaya yazar, evrensel H.264 MP4'e dönüştürür;
 * dönüştürme başarısız olursa orijinal dosyayı yedek olarak korur.
 */
export async function saveUniversalVideoFile(
  uploadsDir: string,
  baseNameWithoutExt: string,
  originalExt: string,
  buffer: Buffer
): Promise<{ fileName: string; sizeBytes: number; transcoded: boolean }> {
  const rawName = `${baseNameWithoutExt}_raw.${originalExt}`;
  const rawPath = path.join(uploadsDir, rawName);
  const finalName = `${baseNameWithoutExt}.mp4`;
  const finalPath = path.join(uploadsDir, finalName);

  fs.writeFileSync(rawPath, buffer);

  const ok = await transcodeVideoToUniversalMp4(rawPath, finalPath);
  if (ok && fs.existsSync(finalPath)) {
    try {
      fs.unlinkSync(rawPath);
    } catch {
      // ignore cleanup error
    }
    const stat = fs.statSync(finalPath);
    return { fileName: finalName, sizeBytes: stat.size, transcoded: true };
  }

  // Fallback: ffmpeg kullanılamazsa orijinal dosyayı koru
  const fallbackName = `${baseNameWithoutExt}.${originalExt}`;
  const fallbackPath = path.join(uploadsDir, fallbackName);
  if (rawPath !== fallbackPath) {
    fs.renameSync(rawPath, fallbackPath);
  }
  return { fileName: fallbackName, sizeBytes: buffer.length, transcoded: false };
}
