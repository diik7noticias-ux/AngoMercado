const fs = require('fs');

// 1. Update server.ts
let serverContent = fs.readFileSync('server.ts', 'utf8');

// Increase uploadBodyParser limit from 10mb to 50mb
serverContent = serverContent.replace(
  "const uploadBodyParser = express.json({ limit: '10mb' });",
  "const uploadBodyParser = express.json({ limit: '50mb' });"
);

// Update /api/storage/vercel-blob in server.ts to add catch and DataURL fallback
const oldVercelBlobRoute = `// Endpoint para Upload de Mídia para o Vercel Blob (ou fallback Supabase)
app.post('/api/storage/vercel-blob', uploadBodyParser, async (req, res) => {
  try {
    const { fileName, fileData, contentType, bucket = 'messages' } = req.body;
    if (!fileName || !fileData) {
      return res.status(400).json({ error: 'fileName e fileData são obrigatórios.' });
    }

    // Se houver token do Vercel Blob configurado nas variáveis de ambiente
    if (process.env.BLOB_READ_WRITE_TOKEN) {
      const base64Data = fileData.replace(/^data:.*?;base64,/, '');
      const buffer = Buffer.from(base64Data, 'base64');
      const blob = await put(\`konectado/\${bucket}/\${Date.now()}_\${fileName}\`, buffer, {
        access: 'public',
        contentType: contentType || 'image/webp'
      });
      return res.json({ url: blob.url, isVercelBlob: true });
    }

    // Fallback para Supabase Storage
    const admin = getSupabaseAdmin();
    if (admin) {
      const base64Data = fileData.replace(/^data:.*?;base64,/, '');
      const buffer = Buffer.from(base64Data, 'base64');
      const targetBucket = bucket || 'messages';
      const cleanPath = \`media/\${Date.now()}_\${fileName}\`;
      
      let uploadRes = await admin.storage
        .from(targetBucket)
        .upload(cleanPath, buffer, {
          contentType: contentType || 'image/webp',
          upsert: true
        });

      // Se falhar no bucket de mensagens, tenta no bucket de posts
      if (uploadRes.error && targetBucket !== 'posts') {
        uploadRes = await admin.storage
          .from('posts')
          .upload(cleanPath, buffer, {
            contentType: contentType || 'image/webp',
            upsert: true
          });
      }

      if (!uploadRes.error && uploadRes.data) {
        const usedBucket = uploadRes.error ? 'posts' : targetBucket;
        const { data: pubUrl } = admin.storage.from(usedBucket).getPublicUrl(cleanPath);
        if (pubUrl?.publicUrl) {
          return res.json({ url: pubUrl.publicUrl, isVercelBlob: false });
        }
      } else {
        console.error('Erro ao fazer upload no Supabase Storage:', uploadRes.error);
      }
    }

    return res.status(500).json({ error: 'Falha ao guardar o ficheiro no Vercel Blob e no Supabase Storage.' });
  } catch (err: any) {
    console.error('Erro no endpoint de upload Vercel Blob:', err);
    console.error('API Error:', err);
    res.status(500).json({ error: 'Erro interno do servidor' });
  }
});`;

const newVercelBlobRoute = `// Endpoint para Upload de Mídia para o Vercel Blob (ou fallback Supabase/DataURL)
app.post('/api/storage/vercel-blob', uploadBodyParser, async (req, res) => {
  try {
    const { fileName, fileData, contentType, bucket = 'messages' } = req.body;
    if (!fileName || !fileData) {
      return res.status(400).json({ error: 'fileName e fileData são obrigatórios.' });
    }

    // 1. Tentar Vercel Blob
    if (process.env.BLOB_READ_WRITE_TOKEN) {
      try {
        const base64Data = fileData.replace(/^data:.*?;base64,/, '');
        const buffer = Buffer.from(base64Data, 'base64');
        const blob = await put(\`konectado/\${bucket}/\${Date.now()}_\${fileName}\`, buffer, {
          access: 'public',
          contentType: contentType || 'video/mp4'
        });
        return res.json({ url: blob.url, isVercelBlob: true });
      } catch (blobErr) {
        console.error('Erro no Vercel Blob API:', blobErr);
      }
    }

    // 2. Tentar Supabase Storage
    const admin = getSupabaseAdmin();
    if (admin) {
      try {
        const base64Data = fileData.replace(/^data:.*?;base64,/, '');
        const buffer = Buffer.from(base64Data, 'base64');
        const targetBucket = bucket || 'messages';
        const cleanPath = \`media/\${Date.now()}_\${fileName}\`;
        
        let uploadRes = await admin.storage
          .from(targetBucket)
          .upload(cleanPath, buffer, {
            contentType: contentType || 'video/mp4',
            upsert: true
          });

        if (uploadRes.error && targetBucket !== 'posts') {
          uploadRes = await admin.storage
            .from('posts')
            .upload(cleanPath, buffer, {
              contentType: contentType || 'video/mp4',
              upsert: true
            });
        }

        if (!uploadRes.error && uploadRes.data) {
          const usedBucket = uploadRes.error ? 'posts' : targetBucket;
          const { data: pubUrl } = admin.storage.from(usedBucket).getPublicUrl(cleanPath);
          if (pubUrl?.publicUrl) {
            return res.json({ url: pubUrl.publicUrl, isVercelBlob: false });
          }
        }
      } catch (spErr) {
        console.error('Erro no Supabase Storage upload:', spErr);
      }
    }

    // 3. Fallback gracioso para DataURL se serviços externos não estiverem disponíveis
    if (typeof fileData === 'string' && fileData.startsWith('data:')) {
      return res.json({ url: fileData, isFallbackDataUrl: true });
    }

    return res.status(500).json({ error: 'Falha ao guardar o ficheiro no servidor.' });
  } catch (err: any) {
    console.error('Erro no endpoint de upload Vercel Blob:', err);
    res.status(500).json({ error: 'Erro interno no upload de mídia' });
  }
});`;

serverContent = serverContent.replace(oldVercelBlobRoute, newVercelBlobRoute);
fs.writeFileSync('server.ts', serverContent);
console.log('Updated server.ts!');

// 2. Update src/utils/seedGenerator.ts
let seedContent = fs.readFileSync('src/utils/seedGenerator.ts', 'utf8');

const oldVideoSeedFunc = `export async function generateVideoSeed(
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
}`;

const newVideoSeedFunc = `export async function generateVideoSeed(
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
    await new Promise<void>((resolve) => {
      const timeout = setTimeout(() => resolve(), 4000);
      video.onloadedmetadata = () => {
        clearTimeout(timeout);
        resolve();
      };
      video.onloadeddata = () => {
        clearTimeout(timeout);
        resolve();
      };
      video.onerror = () => {
        clearTimeout(timeout);
        resolve();
      };
    });
    // Validar duração máxima de vídeo para estados Crítico/Emergência
    if (config?.maxVideoDuration && video.duration && video.duration > config.maxVideoDuration) {
      URL.revokeObjectURL(videoUrl);
      throw new Error(\`O vídeo excede a duração máxima permitida (\${config.maxVideoDuration} segundos).\`);
    }
    video.currentTime = 0.1;
    await new Promise<void>((resolve) => {
      const timeout = setTimeout(() => resolve(), 1500);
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
    if (err.message && err.message.includes('duração máxima')) {
      throw err;
    }
    return { thumbnailSeed: fallbackSeed, videoBlob: file };
  }
}`;

seedContent = seedContent.replace(oldVideoSeedFunc, newVideoSeedFunc);
fs.writeFileSync('src/utils/seedGenerator.ts', seedContent);
console.log('Updated seedGenerator.ts!');

// 3. Update src/utils/mediaUploader.ts
let uploaderContent = fs.readFileSync('src/utils/mediaUploader.ts', 'utf8');

const oldMediaUploaderCode = `  if (isVideo) {
    try {
      const { thumbnailSeed, videoBlob } = await generateVideoSeed(file, { maxVideoDuration: compConfig.maxVideoDuration });
      const uploadedUrl = await uploadBlobToVercelBlob(videoBlob, file.name || \`video_\${Date.now()}.mp4\`, file.type || 'video/mp4', bucket);
      await recordUploadBytes(videoBlob.size || file.size);
      return {
        url: uploadedUrl,
        type: 'video',
        seed: thumbnailSeed,
        storagePath: uploadedUrl
      };
    } catch (videoErr: any) {
      // Propagar o erro genérico se for erro de validação de duração
      if (videoErr.message && videoErr.message.includes("Não foi possível processar")) {
        throw videoErr;
      }
      throw new Error("Não foi possível processar o ficheiro. Tente novamente mais tarde.");
    }
  }`;

const newMediaUploaderCode = `  if (isVideo) {
    try {
      const { thumbnailSeed, videoBlob } = await generateVideoSeed(file, { maxVideoDuration: compConfig.maxVideoDuration });
      const uploadedUrl = await uploadBlobToVercelBlob(videoBlob, file.name || \`video_\${Date.now()}.mp4\`, file.type || 'video/mp4', bucket);
      await recordUploadBytes(videoBlob.size || file.size);
      return {
        url: uploadedUrl,
        type: 'video',
        seed: thumbnailSeed,
        storagePath: uploadedUrl
      };
    } catch (videoErr: any) {
      console.error("Erro no processamento/upload do vídeo:", videoErr);
      if (videoErr.message) {
        throw videoErr;
      }
      throw new Error("Não foi possível processar o vídeo. Tente novamente mais tarde.");
    }
  }`;

uploaderContent = uploaderContent.replace(oldMediaUploaderCode, newMediaUploaderCode);

// Update uploadBlobToVercelBlob & uploadBlobToStorageFallback in mediaUploader.ts
const oldUploadVercelFunc = `async function uploadBlobToVercelBlob(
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
}`;

const newUploadVercelFunc = `async function uploadBlobToVercelBlob(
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
      const data = await response.json();
      if (data.url && typeof data.url === 'string') {
        return data.url;
      }
    }
    // Fallback se API Vercel Blob falhar
    return await uploadBlobToStorageFallback(blob, bucket, fileName, contentType);
  } catch (err) {
    console.warn('Erro ao carregar no Vercel Blob API. A tentar fallback:', err);
    try {
      return await uploadBlobToStorageFallback(blob, bucket, fileName, contentType);
    } catch (fallbackErr) {
      // Se ambos falharem, garante que a mídia é preservada via DataURL sem interromper a mensagem
      const fallbackUrl = await blobToDataUrl(blob);
      if (fallbackUrl) return fallbackUrl;
      throw fallbackErr;
    }
  }
}`;

uploaderContent = uploaderContent.replace(oldUploadVercelFunc, newUploadVercelFunc);

const oldStorageFallbackFunc = `async function uploadBlobToStorageFallback(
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
        fileName: fileName || \`upload_\${Date.now()}\`,
        fileType
      })
    });
    if (!response.ok) {
      throw new Error(\`Erro API presigned URL: \${response.statusText}\`);
    }
    const { signedUrl, publicUrl } = await response.json();
    if (!signedUrl) throw new Error('Signed URL não retornada');
    const uploadRes = await fetch(signedUrl, {
      method: 'PUT',
      body: blob,
      headers: { 'Content-Type': fileType }
    });
    if (!uploadRes.ok) {
      throw new Error(\`Erro ao enviar ficheiro para a URL assinada: \${uploadRes.statusText}\`);
    }
    if (publicUrl && typeof publicUrl === 'string' && !publicUrl.startsWith('data:')) {
      return publicUrl;
    }
    throw new Error('Public URL do Supabase Storage inválida.');
  } catch (err: any) {
    console.error('Fallback Supabase Storage falhou:', err?.message || err);
    throw new Error('Falha ao enviar ficheiro. Não foi possível guardar o anexo no servidor.');
  }
}`;

const newStorageFallbackFunc = `async function uploadBlobToStorageFallback(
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
        fileName: fileName || \`upload_\${Date.now()}\`,
        fileType
      })
    });
    if (!response.ok) {
      throw new Error(\`Erro API presigned URL: \${response.statusText}\`);
    }
    const { signedUrl, publicUrl } = await response.json();
    if (!signedUrl) throw new Error('Signed URL não retornada');
    const uploadRes = await fetch(signedUrl, {
      method: 'PUT',
      body: blob,
      headers: { 'Content-Type': fileType }
    });
    if (!uploadRes.ok) {
      throw new Error(\`Erro ao enviar ficheiro para a URL assinada: \${uploadRes.statusText}\`);
    }
    if (publicUrl && typeof publicUrl === 'string' && !publicUrl.startsWith('data:')) {
      return publicUrl;
    }
    throw new Error('Public URL do Supabase Storage inválida.');
  } catch (err: any) {
    console.error('Fallback Supabase Storage falhou:', err?.message || err);
    const dataUrl = await blobToDataUrl(blob);
    if (dataUrl) return dataUrl;
    throw new Error('Falha ao enviar ficheiro. Não foi possível guardar o anexo no servidor.');
  }
}`;

uploaderContent = uploaderContent.replace(oldStorageFallbackFunc, newStorageFallbackFunc);
fs.writeFileSync('src/utils/mediaUploader.ts', uploaderContent);
console.log('Updated mediaUploader.ts!');
