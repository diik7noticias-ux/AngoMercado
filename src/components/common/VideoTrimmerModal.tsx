import React, { useState, useRef, useEffect } from 'react';
import { X, Play, Pause, Scissors, Clock } from 'lucide-react';

interface VideoTrimmerModalProps {
  file: File;
  maxDurationSeconds?: number;
  onConfirm: (trimmedFile: File, startTime: number, endTime: number) => void;
  onCancel: () => void;
}

export const VideoTrimmerModal: React.FC<VideoTrimmerModalProps> = ({
  file,
  maxDurationSeconds = 120,
  onConfirm,
  onCancel
}) => {
  const videoRef = useRef<HTMLVideoElement>(null);
  const [videoUrl, setVideoUrl] = useState<string>('');
  const [duration, setDuration] = useState<number>(0);
  const [isPlaying, setIsPlaying] = useState<boolean>(false);
  const [currentTime, setCurrentTime] = useState<number>(0);

  // Trim range (in seconds)
  const [startTime, setStartTime] = useState<number>(0);
  const [endTime, setEndTime] = useState<number>(0);

  // Active dragging state ('start' | 'end' | 'center' | null)
  const [draggingMode, setDraggingMode] = useState<'start' | 'end' | 'center' | null>(null);
  const dragStartClientX = useRef<number>(0);
  const dragStartStartTime = useRef<number>(0);
  const dragStartEndTime = useRef<number>(0);

  const timelineRef = useRef<HTMLDivElement>(null);

  const MAX_LIMIT_SECONDS = maxDurationSeconds;

  useEffect(() => {
    const url = URL.createObjectURL(file);
    setVideoUrl(url);
    return () => {
      URL.revokeObjectURL(url);
    };
  }, [file]);

  const handleLoadedMetadata = () => {
    if (videoRef.current) {
      const dur = videoRef.current.duration || 0;
      setDuration(dur);
      if (dur <= MAX_LIMIT_SECONDS) {
        // Video is shorter than or equal to 2 minutes: cover full width
        setStartTime(0);
        setEndTime(dur);
      } else {
        // Longer than 2 minutes: default to first 2 minutes
        setStartTime(0);
        setEndTime(MAX_LIMIT_SECONDS);
      }
    }
  };

  const handleTimeUpdate = () => {
    if (videoRef.current) {
      const t = videoRef.current.currentTime;
      setCurrentTime(t);
      if (t > endTime) {
        videoRef.current.currentTime = startTime;
      }
    }
  };

  const togglePlay = () => {
    if (!videoRef.current) return;
    if (isPlaying) {
      videoRef.current.pause();
      setIsPlaying(false);
    } else {
      if (currentTime < startTime || currentTime >= endTime) {
        videoRef.current.currentTime = startTime;
      }
      videoRef.current.play();
      setIsPlaying(true);
    }
  };

  // Pointer Down handlers for start handle, end handle, or center block
  const handlePointerDown = (mode: 'start' | 'end' | 'center') => (e: React.PointerEvent) => {
    e.preventDefault();
    e.stopPropagation();
    setDraggingMode(mode);
    dragStartClientX.current = e.clientX;
    dragStartStartTime.current = startTime;
    dragStartEndTime.current = endTime;
  };

  useEffect(() => {
    const handlePointerMove = (e: PointerEvent) => {
      if (!draggingMode || !timelineRef.current || duration <= 0) return;
      const rect = timelineRef.current.getBoundingClientRect();
      const deltaX = e.clientX - dragStartClientX.current;
      const deltaTime = (deltaX / rect.width) * duration;

      if (draggingMode === 'start') {
        const newStart = Math.max(0, Math.min(dragStartStartTime.current + deltaTime, endTime - 0.5));
        if (endTime - newStart > MAX_LIMIT_SECONDS) {
          setStartTime(endTime - MAX_LIMIT_SECONDS);
        } else {
          setStartTime(newStart);
        }
        if (videoRef.current) videoRef.current.currentTime = startTime;
      } else if (draggingMode === 'end') {
        const span = dragStartEndTime.current - dragStartStartTime.current;
        const maxAllowedEnd = Math.min(duration, startTime + MAX_LIMIT_SECONDS);
        const newEnd = Math.max(startTime + 0.5, Math.min(dragStartEndTime.current + deltaTime, maxAllowedEnd));
        setEndTime(newEnd);
      } else if (draggingMode === 'center') {
        const span = dragStartEndTime.current - dragStartStartTime.current;
        let newStart = dragStartStartTime.current + deltaTime;
        let newEnd = dragStartEndTime.current + deltaTime;

        if (newStart < 0) {
          newStart = 0;
          newEnd = span;
        }
        if (newEnd > duration) {
          newEnd = duration;
          newStart = duration - span;
        }
        setStartTime(newStart);
        setEndTime(newEnd);
      }
    };

    const handlePointerUp = () => {
      setDraggingMode(null);
    };

    if (draggingMode) {
      window.addEventListener('pointermove', handlePointerMove);
      window.addEventListener('pointerup', handlePointerUp);
    }
    return () => {
      window.removeEventListener('pointermove', handlePointerMove);
      window.removeEventListener('pointerup', handlePointerUp);
    };
  }, [draggingMode, duration, startTime, endTime]);

  const handleConfirmTrim = () => {
    onConfirm(file, startTime, endTime);
  };

  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = Math.floor(seconds % 60);
    return `${mins}:${secs < 10 ? '0' : ''}${secs}`;
  };

  const selectedDuration = endTime - startTime;
  const leftPercent = duration > 0 ? (startTime / duration) * 100 : 0;
  const rightPercent = duration > 0 ? 100 - (endTime / duration) * 100 : 0;

  return (
    <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl w-full max-w-md overflow-hidden shadow-2xl flex flex-col">
        
        {/* Header */}
        <div className="px-5 py-3 border-b border-gray-100 flex items-center justify-between bg-gray-50">
          <div className="flex items-center gap-2">
            <div className="w-7 h-7 rounded-full bg-emerald-100 text-emerald-700 flex items-center justify-center">
              <Scissors className="w-3.5 h-3.5" />
            </div>
            <span className="font-semibold text-gray-900 text-sm">Cortar Vídeo (Palitos Externos)</span>
          </div>
          <button
            onClick={onCancel}
            className="p-1 text-gray-400 hover:text-gray-700 rounded-full hover:bg-gray-200 transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Video Preview */}
        <div className="relative bg-black aspect-[16/9] flex items-center justify-center group">
          <video
            ref={videoRef}
            src={videoUrl}
            onLoadedMetadata={handleLoadedMetadata}
            onTimeUpdate={handleTimeUpdate}
            onEnded={() => setIsPlaying(false)}
            className="max-h-56 w-full object-contain"
            playsInline
          />
          <button
            onClick={togglePlay}
            className="absolute inset-0 flex items-center justify-center bg-black/20 opacity-0 group-hover:opacity-100 transition-opacity"
          >
            <div className="w-12 h-12 rounded-full bg-white text-gray-900 flex items-center justify-center shadow-md">
              {isPlaying ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5 ml-0.5" />}
            </div>
          </button>

          <div className="absolute bottom-2 right-2 bg-black/70 text-white text-[11px] px-2 py-0.5 rounded-md flex items-center gap-1">
            <Clock className="w-3 h-3 text-emerald-400" />
            <span>{formatTime(currentTime)} / {formatTime(duration)}</span>
          </div>
        </div>

        {/* Trimmer Controls */}
        <div className="p-5 bg-white flex flex-col gap-4">
          <div className="flex justify-between items-center text-xs text-gray-600 font-medium">
            <span>Duração: <strong className="text-emerald-600">{formatTime(selectedDuration)}</strong> (Máx {formatTime(MAX_LIMIT_SECONDS)})</span>
            <span>{formatTime(startTime)} - {formatTime(endTime)}</span>
          </div>

          {/* Timeline Container with External Sticks ("Palitos fora do nivelador") */}
          <div className="relative pt-6 pb-2">
            <div
              ref={timelineRef}
              className="relative h-12 bg-gray-100 rounded-lg overflow-visible border border-gray-200 select-none flex items-center shadow-inner"
            >
              {/* Background track indicator */}
              <div className="absolute inset-0 bg-gray-200 rounded-lg opacity-60" />

              {/* Inactive region overlay left */}
              <div
                className="absolute top-0 bottom-0 left-0 bg-black/30 rounded-l-lg pointer-events-none"
                style={{ width: `${leftPercent}%` }}
              />

              {/* Inactive region overlay right */}
              <div
                className="absolute top-0 bottom-0 right-0 bg-black/30 rounded-r-lg pointer-events-none"
                style={{ width: `${rightPercent}%` }}
              />

              {/* Active Center Draggable Region (Mover o dedo no centro move todo o separador) */}
              <div
                className="absolute top-0 bottom-0 bg-emerald-500/20 border-t-2 border-b-2 border-emerald-600 cursor-grab active:cursor-grabbing z-10 flex items-center justify-center"
                style={{
                  left: `${leftPercent}%`,
                  right: `${rightPercent}%`
                }}
                onPointerDown={handlePointerDown('center')}
              >
                <div className="text-[10px] text-emerald-800 font-bold bg-white/80 px-1.5 py-0.5 rounded shadow-xs pointer-events-none">
                  Mover
                </div>
              </div>

              {/* Start Handle / Palito Externo Esquerdo (Fora do nivelador para máxima visibilidade) */}
              <div
                className="absolute -top-5 bottom-0 w-6 -ml-3 flex flex-col items-center cursor-ew-resize z-30 group"
                style={{ left: `${leftPercent}%` }}
                onPointerDown={handlePointerDown('start')}
              >
                <div className="w-5 h-5 bg-emerald-600 rounded-md shadow-md flex items-center justify-center text-white text-[10px] font-bold group-hover:scale-110 transition-transform">
                  ◀
                </div>
                {/* Palito para baixo vertical fora do track */}
                <div className="w-1.5 h-12 bg-emerald-600 rounded-b-md shadow-md group-hover:bg-emerald-700 transition-colors mt-0.5" />
              </div>

              {/* End Handle / Palito Externo Direito (Fora do nivelador) */}
              <div
                className="absolute -top-5 bottom-0 w-6 -ml-3 flex flex-col items-center cursor-ew-resize z-30 group"
                style={{ left: `${100 - rightPercent}%` }}
                onPointerDown={handlePointerDown('end')}
              >
                <div className="w-5 h-5 bg-emerald-600 rounded-md shadow-md flex items-center justify-center text-white text-[10px] font-bold group-hover:scale-110 transition-transform">
                  ▶
                </div>
                {/* Palito para baixo vertical fora do track */}
                <div className="w-1.5 h-12 bg-emerald-600 rounded-b-md shadow-md group-hover:bg-emerald-700 transition-colors mt-0.5" />
              </div>
            </div>
          </div>
          <p className="text-[11px] text-gray-400 text-center">
            Dica: arraste os palitos externos para ajustar os limites ou toque no centro para mover o corte inteiro.
          </p>
        </div>

        {/* Footer */}
        <div className="px-5 py-3 bg-gray-50 border-t border-gray-100 flex items-center justify-end gap-2">
          <button
            onClick={onCancel}
            className="px-3.5 py-1.5 text-xs font-medium text-gray-700 bg-white border border-gray-300 rounded-lg hover:bg-gray-100"
          >
            Cancelar
          </button>
          <button
            onClick={handleConfirmTrim}
            className="px-4 py-1.5 text-xs font-semibold text-white bg-emerald-600 rounded-lg hover:bg-emerald-700 shadow-sm flex items-center gap-1.5"
          >
            <Scissors className="w-3.5 h-3.5" />
            <span>Usar Corte ({formatTime(selectedDuration)})</span>
          </button>
        </div>

      </div>
    </div>
  );
};
