import React, { useState, useRef, useEffect } from 'react';
import { Play, Pause } from 'lucide-react';

export interface AudioWaveformPlayerProps {
  src: string;
  seed?: string | { seed?: string; width?: number; height?: number; type?: string } | any;
  isMe?: boolean;
  className?: string;
}

export const AudioWaveformPlayer: React.FC<AudioWaveformPlayerProps> = ({
  src,
  seed,
  isMe = false,
  className = ''
}) => {
  const [isPlaying, setIsPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const audioRef = useRef<HTMLAudioElement | null>(null);

  // Extract seed string if available
  let seedStr = '';
  if (typeof seed === 'string') {
    seedStr = seed;
  } else if (seed && typeof seed === 'object') {
    if (typeof seed.seed === 'string') {
      seedStr = seed.seed;
    } else if (typeof seed.seed === 'object' && typeof (seed.seed as any)?.seed === 'string') {
      seedStr = (seed.seed as any).seed;
    }
  }

  // Parse digits from seed string (generateAudioSeed yields 100 digits from 0-9)
  const digits = seedStr ? seedStr.replace(/[^0-9]/g, '').split('').map(Number) : [];
  const hasWaveformSeed = digits.length >= 5;

  useEffect(() => {
    // Reset playback state when src changes
    setIsPlaying(false);
    setCurrentTime(0);
    setDuration(0);
  }, [src]);

  const togglePlay = (e: React.MouseEvent) => {
    e.stopPropagation();
    if (!audioRef.current) return;

    if (isPlaying) {
      audioRef.current.pause();
      setIsPlaying(false);
    } else {
      audioRef.current
        .play()
        .then(() => setIsPlaying(true))
        .catch((err) => console.error('Erro ao reproduzir áudio:', err));
    }
  };

  const handleTimeUpdate = () => {
    if (audioRef.current) {
      setCurrentTime(audioRef.current.currentTime);
    }
  };

  const handleLoadedMetadata = () => {
    if (audioRef.current) {
      setDuration(audioRef.current.duration || 0);
    }
  };

  const handleEnded = () => {
    setIsPlaying(false);
    setCurrentTime(0);
  };

  const handleSeek = (e: React.MouseEvent<HTMLDivElement>) => {
    e.stopPropagation();
    if (!audioRef.current || !duration || !isFinite(duration)) return;

    const rect = e.currentTarget.getBoundingClientRect();
    const clickX = e.clientX - rect.left;
    const pct = Math.max(0, Math.min(1, clickX / rect.width));
    const newTime = pct * duration;

    audioRef.current.currentTime = newTime;
    setCurrentTime(newTime);
  };

  const formatTime = (secs: number) => {
    if (!secs || !isFinite(secs) || isNaN(secs)) return '0:00';
    const m = Math.floor(secs / 60);
    const s = Math.floor(secs % 60);
    return `${m}:${s < 10 ? '0' : ''}${s}`;
  };

  // If no waveform seed is available, render fallback standard audio element
  if (!hasWaveformSeed) {
    return (
      <div className={`my-1 ${className}`}>
        <audio controls src={src} className="w-full max-w-[240px] h-9 rounded-lg" />
      </div>
    );
  }

  // Downsample digits to ~32 bars for optimal responsive visual layout
  const targetBars = 32;
  const step = digits.length / targetBars;
  const bars: number[] = [];
  for (let i = 0; i < targetBars; i++) {
    const idx = Math.floor(i * step);
    const val = digits[idx] ?? 3;
    bars.push(val);
  }

  const progressPct = duration > 0 ? currentTime / duration : 0;

  return (
    <div
      className={`flex items-center gap-2.5 p-2 px-3 rounded-2xl select-none transition-all my-1 max-w-[280px] ${
        isMe
          ? 'bg-indigo-600/20 border border-white/20 text-white'
          : 'bg-white border border-gray-200 text-gray-900 shadow-2xs'
      } ${className}`}
    >
      <audio
        ref={audioRef}
        src={src}
        onTimeUpdate={handleTimeUpdate}
        onLoadedMetadata={handleLoadedMetadata}
        onEnded={handleEnded}
        preload="metadata"
      />

      {/* Play / Pause Stylized Button */}
      <button
        onClick={togglePlay}
        className={`w-9 h-9 rounded-full flex items-center justify-center shrink-0 shadow-sm transition-transform active:scale-95 cursor-pointer ${
          isMe
            ? 'bg-white text-indigo-700 hover:bg-white/90'
            : 'bg-indigo-600 text-white hover:bg-indigo-700'
        }`}
        title={isPlaying ? 'Pausar áudio' : 'Reproduzir áudio'}
      >
        {isPlaying ? (
          <Pause className="w-4 h-4 fill-current" />
        ) : (
          <Play className="w-4 h-4 fill-current ml-0.5" />
        )}
      </button>

      {/* Waveform & Time Info */}
      <div className="flex-1 flex flex-col justify-center gap-1 min-w-0">
        {/* Waveform Bars Container */}
        <div
          onClick={handleSeek}
          className="flex items-center gap-0.5 h-6 cursor-pointer py-1 group"
          title="Clique para ir para este ponto"
        >
          {bars.map((barVal, idx) => {
            const barPct = idx / targetBars;
            const isPlayed = barPct <= progressPct;
            // Height between 20% and 100%
            const barHeight = Math.max(20, Math.min(100, (barVal / 9) * 100));

            let barBgClass = '';
            if (isMe) {
              barBgClass = isPlayed ? 'bg-white' : 'bg-indigo-300/40';
            } else {
              barBgClass = isPlayed ? 'bg-indigo-600' : 'bg-gray-300';
            }

            return (
              <span
                key={idx}
                className={`flex-1 rounded-full transition-all duration-150 ${barBgClass} group-hover:opacity-90`}
                style={{ height: `${barHeight}%` }}
              />
            );
          })}
        </div>

        {/* Time Labels */}
        <div className="flex items-center justify-between text-[10px] font-bold tracking-tight opacity-80">
          <span>{formatTime(currentTime)}</span>
          <span>{duration > 0 ? formatTime(duration) : ''}</span>
        </div>
      </div>
    </div>
  );
};
