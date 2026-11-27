import React, { useEffect, useRef, useState } from 'react';
import { Play } from 'lucide-react';
import { getPosterFromSeed } from '../../utils/seedGenerator';

interface SeedImageProps {
  src: string;
  seed?: string | { seed?: string; width?: number; height?: number };
  alt?: string;
  className?: string;
  isVideo?: boolean;
  withWatermark?: boolean;
  protectedMedia?: boolean;
  onClick?: () => void;
}

export const SeedImage: React.FC<SeedImageProps> = ({
  src,
  seed,
  alt = '',
  className = '',
  isVideo = false,
  withWatermark = true,
  protectedMedia = true,
  onClick
}) => {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const videoPlayerRef = useRef<HTMLVideoElement | null>(null);
  const videoContainerRef = useRef<HTMLDivElement | null>(null);
  const [isLoaded, setIsLoaded] = useState(false);
  const [isPlayingVideo, setIsPlayingVideo] = useState(false);

  const seedString = typeof seed === 'object' ? seed?.seed : seed;
  const seedType = typeof seed === 'object' ? (seed as any)?.type : undefined;

  const isVid = isVideo || seedType === 'video' || (typeof src === 'string' && (/\.(mp4|webm|mov|mkv|avi|ogv)(\?.*)?$/i.test(src) || src.includes('video/') || src.startsWith('data:video/') || src.startsWith('blob:')));

  const posterUrl = getPosterFromSeed(seed);

  // Pause video if scrolled out of viewport
  useEffect(() => {
    if (!isPlayingVideo || !videoContainerRef.current) return;
    const container = videoContainerRef.current;

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting || entry.intersectionRatio < 0.25) {
            if (videoPlayerRef.current && !videoPlayerRef.current.paused) {
              videoPlayerRef.current.pause();
            }
          }
        });
      },
      { threshold: [0, 0.25, 0.5] }
    );

    observer.observe(container);
    return () => observer.disconnect();
  }, [isPlayingVideo]);

  useEffect(() => {
    if (!seedString || !canvasRef.current) return;
    const canvas = canvasRef.current;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const hex = seedString.replace(/[^0-9a-fA-F]/g, '');
    const totalPixels = Math.floor(hex.length / 6) || 16;
    const gridSize = Math.round(Math.sqrt(totalPixels)) || 4;

    canvas.width = gridSize;
    canvas.height = gridSize;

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
  }, [seedString]);

  if (isVid && isPlayingVideo) {
    return (
      <div ref={videoContainerRef} className={`relative ${className}`}>
        <video
          ref={videoPlayerRef}
          src={src}
          controls
          autoPlay
          poster={posterUrl}
          className="w-full h-full object-cover rounded-xl"
        />
        <button
          onClick={(e) => {
            e.stopPropagation();
            setIsPlayingVideo(false);
          }}
          className="absolute top-2 right-2 bg-black/60 text-white p-1 rounded-full text-xs z-20 hover:bg-black/80"
          title="Fechar reprodução"
        >
          ✕
        </button>
      </div>
    );
  }

  return (
    <div
      onClick={(e) => {
        setIsPlayingVideo(false);
        if (onClick) onClick();
      }}
      onContextMenu={(e) => {
        if (protectedMedia) {
          e.preventDefault();
          e.stopPropagation();
        }
      }}
      className={`relative overflow-hidden bg-gray-100/60 select-none ${className}`}
      style={protectedMedia ? { WebkitTouchCallout: 'none', userSelect: 'none' } : undefined}
    >
      {/* 1. Placeholder em Canvas renderizado instantaneamente a partir da Semente */}
      {seedString && (
        <canvas
          ref={canvasRef}
          className={`absolute inset-0 w-full h-full object-cover filter blur-md scale-110 transition-opacity duration-500 pointer-events-none ${
            isLoaded ? 'opacity-0' : 'opacity-100'
          }`}
        />
      )}

      {/* 2. Carregamento da imagem / vídeo em background com transição suave */}
      {isVid ? (
        <div className="relative w-full h-full">
          <video
            src={src}
            preload="metadata"
            muted
            poster={posterUrl}
            onLoadedData={() => setIsLoaded(true)}
            className={`w-full h-full object-cover transition-opacity duration-500 pointer-events-none ${
              isLoaded || Boolean(posterUrl) ? 'opacity-100' : 'opacity-0'
            }`}
          />
          <button
            onClick={(e) => {
              e.stopPropagation();
              setIsPlayingVideo(true);
            }}
            className="absolute inset-0 flex items-center justify-center bg-black/30 hover:bg-black/40 transition-colors group cursor-pointer z-10"
          >
            <div className="w-12 h-12 rounded-full bg-white/90 text-indigo-600 flex items-center justify-center shadow-lg group-hover:scale-110 transition-transform">
              <Play className="w-6 h-6 fill-current ml-0.5" />
            </div>
          </button>
        </div>
      ) : (
        <img
          src={src}
          alt={alt}
          draggable={false}
          onLoad={() => setIsLoaded(true)}
          className={`w-full h-full object-cover transition-opacity duration-500 pointer-events-none ${
            isLoaded ? 'opacity-100' : 'opacity-0'
          }`}
        />
      )}

      {/* 3. Camada de Marca D'Água Konexão */}
      {withWatermark && isLoaded && (
        <div className="absolute bottom-2 right-2 z-10 pointer-events-none flex items-center gap-1 bg-black/40 backdrop-blur-xs px-2 py-0.5 rounded-md border border-white/10 shadow-xs">
          <span className="text-[9px] font-black tracking-wider text-white/90 uppercase">
            Konexão
          </span>
          <span className="text-[8px] font-medium text-indigo-200/80">
            • oficial
          </span>
        </div>
      )}

      {/* 4. Overlay invisível para proteção contra captura de clique direito e download direto */}
      {protectedMedia && (
        <div
          className="absolute inset-0 z-5 bg-transparent pointer-events-auto cursor-pointer"
          onContextMenu={(e) => {
            e.preventDefault();
            e.stopPropagation();
          }}
        />
      )}
    </div>
  );
};
