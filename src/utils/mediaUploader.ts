import { generateImageSeed, generateVideoSeed, generateAudioSeed } from './seedGenerator';
import { apiFetch } from './api';
import { useAppStore } from '../store';

export interface UploadedMediaItem {
  url: string;
  type: 'image' | 'video' | 'audio';
  seed?: string;
  width?: number;
  height?: number;
  storagePath?: string;
  file?: File;
}

export interface StorageLimitInfo {
  used_today: number;
  limit_today: number;
  remaining_today: number;
  percent_used: number;
  month_used: number;
  month_quota: number;
  days_remaining: number;
  storage_state?: 'Normal' | 'Alerta' | 'Crítico' | 'Emergência';
  compression?: {
    quality: number;
    resolution: number;
    maxVideoDuration?: number;
  };
}

/**
 * Consulta a API para verificar o limite diário de armazenamento disponível.
 */
export async function checkStorageLimit(): Promise<StorageLimitInfo> {
  try {
    const res = await apiFetch('/api/usage/storage-limit');
    if (res.ok) {
      return await res.json();
    }
  } catch (err) {
    console.warn('Não foi possível verificar limite de armazenamento:', err);
  }
  // Fallback seguro se a API falhar
  return {
    used_today: 0,
    limit_today: 35 * 1024 * 1024,
    remaining_today: 35 * 1024 * 1024,
    percent_used: 0,
    month_used: 0,
    month_quota: 1024 * 1024 * 1024,
    days_remaining: 30
  };
}

/**
 * Registas os bytes carregados no consumo diário.
 */
async function recordUploadBytes(bytes: number): Promise<void> {
  try {
    await apiFetch('/api/usage/record-upload', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ bytes })
    });
  } catch (err) {
    console.warn('Erro ao registar consumo de armazenamento:', err);
  }
}

/**
 * Carrega um ficheiro de mídia gerando a sua semente matemática (16x16) e enviando
 * o ficheiro comprimido diretamente para o Vercel Blob (com fallback para Supabase Storage).
 */
export async function uploadMediaFile(
  file: File,
  bucket: 'posts' | 'avatars' | 'chat' | 'messages' = 'posts'
): Promise<UploadedMediaItem> {
  // 1. Verificar limite de armazenamento diário antes do upload
  const limitInfo = await checkStorageLimit();
  
  // Bloqueio parcial no estado Emergência baseado no tier
  if (limitInfo.storage_state === 'Emergência') {
    const user = useAppStore.getState().currentUser;
    const tier = user?.tier || 'standard';
    
    if (tier === 'standard') {
      throw new Error("Sistema em modo de Emergência. Uploads restritos a membros Ativos e Chefes de Comunidade.");
    }
  }

  const isVideo = file.type.startsWith('video/');
  const isAudio = file.type.startsWith('audio/');
  const compConfig = limitInfo.compression || { quality: 0.6, resolution: 800 };

  let processedBlob: Blob | File = file;
  let mediaType: 'image' | 'video' | 'audio' = 'image';
  let seed: string | undefined;
  let width: number | undefined;
  let height: number | undefined;
  let uploadFileName = file.name || `upload_${Date.now()}`;
  let uploadContentType = file.type || 'application/octet-stream';

  // 2. Aplica a compressão / semente (seedGenerator) antes de validar o tamanho final
  if (isVideo) {
    mediaType = 'video';
    try {
      const { thumbnailSeed, videoBlob } = await generateVideoSeed(file, { maxVideoDuration: compConfig.maxVideoDuration });
      seed = thumbnailSeed;
      processedBlob = videoBlob;
      uploadFileName = file.name || `video_${Date.now()}.mp4`;
      uploadContentType = file.type || 'video/mp4';
    } catch (videoErr: any) {
      if (videoErr.message) throw videoErr;
      throw new Error("Não foi possível processar o ficheiro. Tente novamente mais tarde.");
    }
  } else if (isAudio) {
    mediaType = 'audio';
    const { waveformSeed, audioBlob } = await generateAudioSeed(file);
    seed = waveformSeed;
    processedBlob = audioBlob;
    uploadFileName = file.name || `audio_${Date.now()}.webm`;
    uploadContentType = file.type || 'audio/webm';
  } else {
    mediaType = 'image';
    const { seed: imgSeed, webpBlob, width: w, height: h } = await generateImageSeed(file, { quality: compConfig.quality, resolution: compConfig.resolution });
    seed = imgSeed;
    processedBlob = webpBlob;
    width = w;
    height = h;
    uploadFileName = file.name ? file.name.replace(/\.[^/.]+$/, '') + '.webp' : `photo_${Date.now()}.webp`;
    uploadContentType = 'image/webp';
  }

  // 3. Verifica se o ficheiro comprimido tem mais de 50 MB ou excede o limite de armazenamento restante
  const MAX_FILE_SIZE = 50 * 1024 * 1024; // 50 MB
  const finalSize = processedBlob.size;

  if (finalSize > MAX_FILE_SIZE) {
    throw new Error("Não foi possível processar o ficheiro. Tente novamente mais tarde.");
  }

  if (finalSize > Math.max(0, limitInfo.remaining_today)) {
    throw new Error("Sistema em alta demanda. Tente novamente dentro de alguns minutos.");
  }

  // 4. Faz upload do ficheiro comprimido
  const uploadedUrl = await uploadBlobToVercelBlob(processedBlob, uploadFileName, uploadContentType, bucket);
  await recordUploadBytes(finalSize);

  try {
    const user = useAppStore.getState().currentUser;
    await apiFetch('/api/storage/compression-metric', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        tipo: mediaType,
        tamanho_original: file.size,
        tamanho_comprimido: finalSize,
        user_id: user?.id || null
      })
    });
  } catch (err) {
    console.warn('Não foi possível registar métrica de compressão:', err);
  }

  return {
    url: uploadedUrl,
    type: mediaType,
    seed,
    width,
    height,
    storagePath: uploadedUrl
  };
}

/**
 * Envia um Blob para o Vercel Blob via API server-side, com fallback para Presigned URL do Supabase e DataURL.
 */
async function uploadBlobToVercelBlob(
  blob: Blob | File,
  fileName: string,
  contentType: string,
  bucket: string
): Promise<string> {
  try {
    const dataUrl = await blobToDataUrl(blob);
    if (!dataUrl) throw new Error('Falha ao converter Blob');

    const response = await apiFetch('/api/storage/vercel-blob', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        fileName,
        fileData: dataUrl,
        contentType,
        bucket
      })
    });

    if (response.ok) {
      const { url } = await response.json();
      if (url && typeof url === 'string' && !url.startsWith('data:')) {
        return url;
      }
    }

    // Fallback se API Vercel Blob falhar
    return await uploadBlobToStorageFallback(blob, bucket, fileName, contentType);
  } catch (err) {
    console.warn('Erro ao carregar no Vercel Blob API. A tentar fallback:', err);
    return await uploadBlobToStorageFallback(blob, bucket, fileName, contentType);
  }
}

/**
 * Fallback para Supabase Storage via Presigned URL
 */
async function uploadBlobToStorageFallback(
  blob: Blob | File,
  bucket: string,
  fileName: string,
  fileType: string
): Promise<string> {
  try {
    const response = await apiFetch('/api/storage/presigned-url', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        bucket,
        fileName: fileName || `upload_${Date.now()}`,
        fileType
      })
    });

    if (!response.ok) {
      throw new Error(`Erro API presigned URL: ${response.statusText}`);
    }

    const { signedUrl, publicUrl } = await response.json();
    if (!signedUrl) throw new Error('Signed URL não retornada');

    const uploadRes = await fetch(signedUrl, {
      method: 'PUT',
      body: blob,
      headers: { 'Content-Type': fileType }
    });

    if (!uploadRes.ok) {
      throw new Error(`Erro ao enviar ficheiro para a URL assinada: ${uploadRes.statusText}`);
    }

    if (publicUrl && typeof publicUrl === 'string' && !publicUrl.startsWith('data:')) {
      return publicUrl;
    }

    throw new Error('Public URL do Supabase Storage inválida.');
  } catch (err: any) {
    console.error('Fallback Supabase Storage falhou:', err?.message || err);
    throw new Error('Falha ao enviar ficheiro. Não foi possível guardar o anexo no servidor.');
  }
}

function blobToDataUrl(blob: Blob): Promise<string> {
  return new Promise((resolve) => {
    const reader = new FileReader();
    reader.onloadend = () => {
      resolve((reader.result as string) || '');
    };
    reader.onerror = () => {
      resolve('');
    };
    reader.readAsDataURL(blob);
  });
}
