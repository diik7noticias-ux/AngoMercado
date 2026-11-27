/**
 * Konectado - Utilitário de Geração de Sementes (seedGenerator)
 * 
 * Responsável por extrair sementes ultraleves (< 200 bytes) a partir de ficheiros de imagem,
 * vídeo e áudio, bem como otimizar imagens para formato WebP compactado.
 */

export interface ImageSeedResult {
  seed: string;
  webpBlob: Blob;
  width: number;
  height: number;
}

export interface VideoSeedResult {
  thumbnailSeed: string;
  videoBlob: Blob;
}

export interface AudioSeedResult {
  waveformSeed: string;
  audioBlob: Blob;
}

/**
 * Converte dados de imagem de um canvas para uma string hexadecimal compacta de semente.
 * Amostra os pixéis num grid de 16x16 (256 pixéis RGB) para gerar uma semente visual de alta definição.
 */
function extractHexSeedFromCanvas(ctx: CanvasRenderingContext2D, width: number, height: number, gridSize = 16): string {
  const sampleCanvas = document.createElement('canvas');
  sampleCanvas.width = gridSize;
  sampleCanvas.height = gridSize;
  const sampleCtx = sampleCanvas.getContext('2d');
  if (!sampleCtx) return 'default_seed_hex';

  sampleCtx.drawImage(ctx.canvas, 0, 0, width, height, 0, 0, gridSize, gridSize);
  const imgData = sampleCtx.getImageData(0, 0, gridSize, gridSize);
  let hex = '';

  for (let i = 0; i < imgData.data.length; i += 4) {
    const r = imgData.data[i].toString(16).padStart(2, '0');
    const g = imgData.data[i + 1].toString(16).padStart(2, '0');
    const b = imgData.data[i + 2].toString(16).padStart(2, '0');
    hex += `${r}${g}${b}`;
  }

  return hex || 'default_seed_hex';
}

/**
 * 1. Gera a semente de imagem e comprime-a para WebP (máx. 800px de largura, qualidade 0.6 por padrão).
 */
export async function generateImageSeed(
  file: File,
  config?: { quality: number; resolution: number }
): Promise<ImageSeedResult> {
  return new Promise((resolve) => {
    const fallbackSeed = 'img_error_seed';
    const reader = new FileReader();

    reader.onerror = () => {
      resolve({
        seed: fallbackSeed,
        webpBlob: file,
        width: config?.resolution || 800,
        height: Math.round((config?.resolution || 800) * 0.75)
      });
    };

    reader.onload = (e) => {
      const img = new Image();

      img.onerror = () => {
        resolve({
          seed: fallbackSeed,
          webpBlob: file,
          width: config?.resolution || 800,
          height: Math.round((config?.resolution || 800) * 0.75)
        });
      };

      img.onload = () => {
        try {
          const originalWidth = img.width || 800;
          const originalHeight = img.height || 600;

          // Redimensionar para no máximo a resolução do config mantendo proporção
          let targetWidth = originalWidth;
          let targetHeight = originalHeight;
          const maxWidth = config?.resolution || 800;

          if (targetWidth > maxWidth) {
            targetHeight = Math.round((targetHeight * maxWidth) / targetWidth);
            targetWidth = maxWidth;
          }

          const canvas = document.createElement('canvas');
          canvas.width = targetWidth;
          canvas.height = targetHeight;
          const ctx = canvas.getContext('2d');

          if (!ctx) {
            resolve({
              seed: fallbackSeed,
              webpBlob: file,
              width: originalWidth,
              height: originalHeight
            });
            return;
          }

          ctx.drawImage(img, 0, 0, targetWidth, targetHeight);

          // Extrair semente hexadecimal compacta
          const seed = extractHexSeedFromCanvas(ctx, targetWidth, targetHeight);

          // Exportar para WebP com a qualidade do config
          const exportQuality = config && typeof config.quality === 'number' ? config.quality : 0.6;
          canvas.toBlob(
            (blob) => {
              resolve({
                seed,
                webpBlob: blob || file,
                width: originalWidth,
                height: originalHeight
              });
            },
            'image/webp',
            exportQuality
          );
        } catch (err) {
          console.error('Erro ao processar imagem em generateImageSeed:', err);
          resolve({
            seed: fallbackSeed,
            webpBlob: file,
            width: config?.resolution || 800,
            height: Math.round((config?.resolution || 800) * 0.75)
          });
        }
      };

      img.src = e.target?.result as string;
    };

    reader.readAsDataURL(file);
  });
}

/**
 * 2. Extrai o primeiro frame de um vídeo e gera a semente do thumbnail, opcionalmente validando duração.
 */
export async function generateVideoSeed(
  file: File,
  config?: { maxVideoDuration?: number }
): Promise<VideoSeedResult> {
  const fallbackSeed = 'video_default_seed';

  try {
    const videoUrl = URL.createObjectURL(file);
    const video = document.createElement('video');
    video.muted = true;
    video.playsInline = true;
    video.preload = 'metadata';
    video.src = videoUrl;

    await new Promise<void>((resolve, reject) => {
      const timeout = setTimeout(() => resolve(), 3000);
      video.onloadeddata = () => {
        clearTimeout(timeout);
        resolve();
      };
      video.onerror = () => {
        clearTimeout(timeout);
        reject(new Error('Falha ao carregar vídeo'));
      };
    });

    // Validar duração máxima de vídeo para estados Crítico/Emergência
    if (config?.maxVideoDuration && video.duration > config.maxVideoDuration) {
      URL.revokeObjectURL(videoUrl);
      throw new Error("Não foi possível processar o ficheiro. Tente novamente mais tarde.");
    }

    video.currentTime = 0.1;

    await new Promise<void>((resolve) => {
      const timeout = setTimeout(() => resolve(), 1000);
      video.onseeked = () => {
        clearTimeout(timeout);
        resolve();
      };
    });

    const canvas = document.createElement('canvas');
    canvas.width = 16;
    canvas.height = 16;
    const ctx = canvas.getContext('2d');

    if (ctx) {
      ctx.drawImage(video, 0, 0, 16, 16);
      const thumbnailSeed = extractHexSeedFromCanvas(ctx, 16, 16);
      URL.revokeObjectURL(videoUrl);
      return { thumbnailSeed, videoBlob: file };
    }

    URL.revokeObjectURL(videoUrl);
    return { thumbnailSeed: fallbackSeed, videoBlob: file };
  } catch (err: any) {
    console.error('Erro ao gerar semente de vídeo:', err);
    // Se for o erro de validação de duração, propagar!
    if (err.message && err.message.includes("Não foi possível processar")) {
      throw err;
    }
    return { thumbnailSeed: fallbackSeed, videoBlob: file };
  }
}

/**
 * 3. Analisa o ficheiro de áudio e extrai uma forma de onda (waveform) simplificada de 100 pontos.
 */
export async function generateAudioSeed(file: File): Promise<AudioSeedResult> {
  const fallbackSeed = '0'.repeat(100);

  try {
    const arrayBuffer = await file.arrayBuffer();
    const AudioCtxClass = window.AudioContext || (window as any).webkitAudioContext;

    if (!AudioCtxClass) {
      return { waveformSeed: fallbackSeed, audioBlob: file };
    }

    const audioCtx = new AudioCtxClass();
    const audioBuffer = await audioCtx.decodeAudioData(arrayBuffer);
    const channelData = audioBuffer.getChannelData(0);
    const totalSamples = 100;
    const blockSize = Math.floor(channelData.length / totalSamples);
    const waveformPoints: number[] = [];

    for (let i = 0; i < totalSamples; i++) {
      const start = i * blockSize;
      let sum = 0;

      for (let j = 0; j < blockSize; j++) {
        sum += Math.abs(channelData[start + j] || 0);
      }

      const avg = sum / (blockSize || 1);
      // Normaliza para um dígito inteiro de 0 a 9 para formar uma string ultracompacta
      const scaled = Math.min(9, Math.floor(avg * 25));
      waveformPoints.push(scaled);
    }

    await audioCtx.close();
    const waveformSeed = waveformPoints.join('');

    return {
      waveformSeed: waveformSeed || fallbackSeed,
      audioBlob: file
    };
  } catch (err) {
    console.error('Erro ao gerar semente de áudio:', err);
    return { waveformSeed: fallbackSeed, audioBlob: file };
  }
}

/**
 * Converte uma semente hexadecimal compacta (ou objeto com semente) de volta para uma Data URL (PNG)
 * para ser usada diretamente como poster de vídeo ou placeholder.
 */
export function getPosterFromSeed(seed: string | { seed?: string | any; width?: number; height?: number; type?: string } | undefined): string | undefined {
  if (!seed) return undefined;
  
  let seedString: string | undefined = undefined;
  if (typeof seed === 'string') {
    seedString = seed;
  } else if (seed && typeof seed === 'object') {
    if (typeof seed.seed === 'string') {
      seedString = seed.seed;
    } else if (typeof seed.seed === 'object' && typeof (seed.seed as any)?.seed === 'string') {
      seedString = (seed.seed as any).seed;
    }
  }

  if (!seedString) return undefined;
  
  try {
    const hex = seedString.replace(/[^0-9a-fA-F]/g, '');
    if (!hex || hex.length < 6) return undefined;
    
    const totalPixels = Math.floor(hex.length / 6);
    const gridSize = Math.round(Math.sqrt(totalPixels)) || 4;
    
    const canvas = document.createElement('canvas');
    canvas.width = gridSize;
    canvas.height = gridSize;
    const ctx = canvas.getContext('2d');
    if (!ctx) return undefined;
    
    const imgData = ctx.createImageData(gridSize, gridSize);
    
    for (let i = 0; i < gridSize * gridSize; i++) {
      const hexChunk = hex.slice(i * 6, (i + 1) * 6).padEnd(6, '80');
      const r = parseInt(hexChunk.slice(0, 2), 16) || 128;
      const g = parseInt(hexChunk.slice(2, 4), 16) || 128;
      const b = parseInt(hexChunk.slice(4, 6), 16) || 128;
      
      const idx = i * 4;
      imgData.data[idx] = r;
      imgData.data[idx + 1] = g;
      imgData.data[idx + 2] = b;
      imgData.data[idx + 3] = 255;
    }
    
    ctx.putImageData(imgData, 0, 0);
    return canvas.toDataURL('image/png');
  } catch (err) {
    console.error('Erro ao converter semente para poster:', err);
    return undefined;
  }
}

