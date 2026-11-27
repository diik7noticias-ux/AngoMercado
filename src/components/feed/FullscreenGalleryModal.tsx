import React, { useState } from 'react';
import { Download, ChevronLeft, ChevronRight } from 'lucide-react';
import { SeedImage } from '../common/SeedImage';
import { FullscreenOverlay } from '../common/FullscreenOverlay';
import { getPosterFromSeed } from '../../utils/seedGenerator';

interface FullscreenGalleryModalProps {
  mediaUrls: string[];
  mediaSeeds?: Array<{ seed?: string; width?: number; height?: number } | string>;
  media_seeds?: Array<{ seed?: string; width?: number; height?: number } | string>;
  initialIndex?: number;
  isVideo?: boolean;
  onClose: () => void;
}

export const FullscreenGalleryModal: React.FC<FullscreenGalleryModalProps> = ({
  mediaUrls,
  mediaSeeds,
  media_seeds,
  initialIndex = 0,
  isVideo = false,
  onClose
}) => {
  const [currentIndex, setCurrentIndex] = useState(initialIndex);
  const [isPlaying] = useState(true);
  const [isMuted] = useState(false);

  if (!mediaUrls || (mediaUrls || []).length === 0) return null;

  const currentMedia = mediaUrls[currentIndex] || mediaUrls[0];
  const seeds = mediaSeeds || media_seeds;
  const currentSeed = seeds?.[currentIndex] || seeds?.[0];

  const isCurrentVideo =
    isVideo ||
    (currentSeed && typeof currentSeed === 'object' && (currentSeed as any)?.type === 'video') ||
    (typeof currentMedia === 'string' && (/\.(mp4|webm|mov|mkv|avi|ogv)(\?.*)?$/i.test(currentMedia) || currentMedia.includes('video/')));

  const handleNext = () => {
    setCurrentIndex((prev) => (prev + 1) % (mediaUrls || []).length);
  };

  const handlePrev = () => {
    setCurrentIndex((prev) => (prev - 1 + (mediaUrls || []).length) % (mediaUrls || []).length);
  };

  const handleDownload = () => {
    const link = document.createElement('a');
    link.href = currentMedia;
    link.download = `konexao_media_${Date.now()}.jpg`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  const titleText = (mediaUrls || []).length > 1 ? `${currentIndex + 1} / ${(mediaUrls || []).length}` : undefined;

  return (
    <FullscreenOverlay isOpen={true} onClose={onClose} title={titleText}>
      {/* Top action bar */}
      <div className="absolute top-3 left-4 sm:top-4 sm:left-4 z-[10000] flex items-center gap-3 pointer-events-auto">
        <button
          onClick={handleDownload}
          className="min-w-[44px] min-h-[44px] w-11 h-11 rounded-full bg-black/60 hover:bg-black/80 flex items-center justify-center text-white backdrop-blur-md border border-white/10 transition-colors cursor-pointer"
          title="Transferir Mídia"
        >
          <Download className="w-5 h-5" />
        </button>
      </div>

      {/* Main Media Container */}
      <div className="relative flex-1 flex items-center justify-center p-2 select-none overflow-hidden w-full h-full">
        {/* Previous Button */}
        {mediaUrls.length > 1 && (
          <button
            onClick={handlePrev}
            className="absolute left-3 z-20 min-w-[44px] min-h-[44px] w-11 h-11 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors border border-white/10 backdrop-blur-md cursor-pointer"
            aria-label="Anterior"
          >
            <ChevronLeft className="w-6 h-6" />
          </button>
        )}

        {/* Media content */}
        {isCurrentVideo ? (
          <div className="relative max-w-full max-h-full flex items-center justify-center w-full h-full px-2">
            <video
              src={currentMedia}
              autoPlay={isPlaying}
              controls
              playsInline
              muted={isMuted}
              poster={getPosterFromSeed(currentSeed)}
              className="max-h-[85vh] max-w-full w-auto rounded-2xl object-contain shadow-2xl"
            />
          </div>
        ) : (
          <div className="relative max-w-full max-h-full flex items-center justify-center w-full h-full px-2">
            <SeedImage
              src={currentMedia}
              seed={currentSeed}
              alt="Galeria em tela cheia"
              className="max-h-[85vh] max-w-full object-contain rounded-xl shadow-2xl transition-all duration-300"
            />
          </div>
        )}

        {/* Next Button */}
        {(mediaUrls || []).length > 1 && (
          <button
            onClick={handleNext}
            className="absolute right-3 z-20 min-w-[44px] min-h-[44px] w-11 h-11 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80 transition-colors border border-white/10 backdrop-blur-md cursor-pointer"
            aria-label="Seguinte"
          >
            <ChevronRight className="w-6 h-6" />
          </button>
        )}
      </div>

      {/* Bottom Thumbnail Strip if multiple */}
      {mediaUrls.length > 1 && (
        <div className="p-3 bg-black/40 backdrop-blur-md flex items-center justify-center gap-2 overflow-x-auto no-scrollbar z-10">
          {mediaUrls.map((url, idx) => (
            <button
              key={idx}
              onClick={() => setCurrentIndex(idx)}
              className={`w-12 h-12 rounded-lg overflow-hidden border-2 transition-all cursor-pointer ${
                idx === currentIndex ? 'border-indigo-500 scale-105 shadow-md' : 'border-transparent opacity-50'
              }`}
            >
              <img src={url} alt={`thumb-${idx}`} className="w-full h-full object-cover" />
            </button>
          ))}
        </div>
      )}
    </FullscreenOverlay>
  );
};

