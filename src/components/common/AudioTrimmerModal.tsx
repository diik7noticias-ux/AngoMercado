import React, { useState, useRef, useEffect } from 'react';
import { X, Play, Pause, Scissors, Clock, Music } from 'lucide-react';

interface AudioTrimmerModalProps {
  file: File;
  maxDurationSeconds?: number;
  onConfirm: (trimmedFile: File, startTime: number, endTime: number) => void;
  onCancel: () => void;
}

export const AudioTrimmerModal: React.FC<AudioTrimmerModalProps> = ({
  file,
  maxDurationSeconds = 120,
  onConfirm,
  onCancel
}) => {
  const audioRef = useRef<HTMLAudioElement>(null);
  const [audioUrl, setAudioUrl] = useState<string>('');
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
    setAudioUrl(url);
    return () => {
      URL.revokeObjectURL(url);
    };
  }, [file]);

  const handleLoadedMetadata = () => {
    if (audioRef.current) {
      const dur = audioRef.current.duration || 0;
      setDuration(dur);
      if (dur <= MAX_LIMIT_SECONDS) {
        setStartTime(0);
        setEndTime(dur);
      } else {
        setStartTime(0);
        setEndTime(MAX_LIMIT_SECONDS);
      }
    }
  };

  const handleTimeUpdate = () => {
    if (audioRef.current) {
      const t = audioRef.current.currentTime;
      setCurrentTime(t);
      if (t > endTime) {
        audioRef.current.currentTime = startTime;
      }
    }
  };

  const togglePlay = () => {
    if (!audioRef.current) return;
    if (isPlaying) {
      audioRef.current.pause();
      setIsPlaying(false);
    } else {
      if (currentTime < startTime || currentTime >= endTime) {
        audioRef.current.currentTime = startTime;
      }
      audioRef.current.play();
      setIsPlaying(true);
    }
  };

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
        if (audioRef.current) audioRef.current.currentTime = startTime;
      } else if (draggingMode === 'end') {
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

  // Generate a fake but highly aesthetic static waveform array for the player visualizer
  const waveformBars = [15, 30, 45, 25, 60, 40, 80, 50, 75, 45, 90, 65, 35, 55, 70, 40, 30, 50, 85, 60, 45, 30, 20, 40, 60, 75, 50, 35, 55, 80, 95, 70, 40, 60, 30, 20, 15, 30, 50, 65, 80, 40, 55, 75, 90, 60, 45, 35, 50, 70];

  return (
    <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl w-full max-w-md overflow-hidden shadow-2xl flex flex-col">
        
        {/* Header */}
        <div className="px-5 py-4 border-b border-gray-100 flex items-center justify-between bg-gray-50">
          <div className="flex items-center gap-2">
            <div className="w-8 h-8 rounded-full bg-indigo-100 text-indigo-700 flex items-center justify-center">
              <Music className="w-4 h-4" />
            </div>
            <div className="flex flex-col">
              <span className="font-bold text-gray-900 text-xs">Cortar Música / Áudio</span>
              <span className="text-[10px] text-gray-500 truncate max-w-[240px]">{file.name}</span>
            </div>
          </div>
          <button
            onClick={onCancel}
            className="p-1 text-gray-400 hover:text-gray-700 rounded-full hover:bg-gray-200 transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Audio Player Core */}
        <div className="p-6 bg-gradient-to-b from-gray-50 to-white border-b border-gray-100 flex flex-col items-center justify-center gap-4">
          <audio
            ref={audioRef}
            src={audioUrl}
            onLoadedMetadata={handleLoadedMetadata}
            onTimeUpdate={handleTimeUpdate}
            onEnded={() => setIsPlaying(false)}
            className="hidden"
          />

          {/* Animated Waveform Visualizer */}
          <div className="w-full h-16 flex items-center justify-between px-2 gap-0.5">
            {waveformBars.map((height, idx) => {
              const barPercent = (idx / waveformBars.length) * 100;
              const isSelected = barPercent >= leftPercent && barPercent <= (100 - rightPercent);
              const isActive = isPlaying && currentTime > 0 && barPercent <= (currentTime / duration) * 100;

              return (
                <div
                  key={idx}
                  style={{ height: `${height}%` }}
                  className={`w-full rounded-full transition-all duration-300 ${
                    isActive
                      ? 'bg-indigo-600'
                      : isSelected
                      ? 'bg-indigo-400'
                      : 'bg-gray-200'
                  }`}
                />
              );
            })}
          </div>

          {/* Player controls */}
          <div className="flex items-center justify-center gap-4 w-full">
            <button
              onClick={togglePlay}
              className="w-12 h-12 rounded-full bg-indigo-600 text-white flex items-center justify-center shadow-md hover:bg-indigo-700 active:scale-95 transition-all"
            >
              {isPlaying ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5 ml-0.5" />}
            </button>
            <div className="flex flex-col text-left">
              <span className="text-xs font-semibold text-gray-800">
                {formatTime(currentTime)} / {formatTime(duration)}
              </span>
              <span className="text-[10px] text-gray-400">Arraste os limites para cortar</span>
            </div>
          </div>
        </div>

        {/* Trimmer Controls */}
        <div className="p-5 bg-white flex flex-col gap-4">
          <div className="flex justify-between items-center text-xs text-gray-600 font-medium">
            <span>Duração: <strong className="text-indigo-600">{formatTime(selectedDuration)}</strong> (Máx {formatTime(MAX_LIMIT_SECONDS)})</span>
            <span>{formatTime(startTime)} - {formatTime(endTime)}</span>
          </div>

          {/* Timeline Container with External Sticks */}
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

              {/* Active Center Draggable Region */}
              <div
                className="absolute top-0 bottom-0 bg-indigo-500/20 border-t-2 border-b-2 border-indigo-600 cursor-grab active:cursor-grabbing z-10 flex items-center justify-center"
                style={{
                  left: `${leftPercent}%`,
                  right: `${rightPercent}%`
                }}
                onPointerDown={handlePointerDown('center')}
              >
                <div className="text-[10px] text-indigo-800 font-bold bg-white/80 px-1.5 py-0.5 rounded shadow-xs pointer-events-none">
                  Mover
                </div>
              </div>

              {/* Start Handle / Palito Externo Esquerdo */}
              <div
                className="absolute -top-5 bottom-0 w-6 -ml-3 flex flex-col items-center cursor-ew-resize z-30 group"
                style={{ left: `${leftPercent}%` }}
                onPointerDown={handlePointerDown('start')}
              >
                <div className="w-5 h-5 bg-indigo-600 rounded-md shadow-md flex items-center justify-center text-white text-[10px] font-bold group-hover:scale-110 transition-transform">
                  ◀
                </div>
                <div className="w-1.5 h-12 bg-indigo-600 rounded-b-md shadow-md group-hover:bg-indigo-700 transition-colors mt-0.5" />
              </div>

              {/* End Handle / Palito Externo Direito */}
              <div
                className="absolute -top-5 bottom-0 w-6 -ml-3 flex flex-col items-center cursor-ew-resize z-30 group"
                style={{ left: `${100 - rightPercent}%` }}
                onPointerDown={handlePointerDown('end')}
              >
                <div className="w-5 h-5 bg-indigo-600 rounded-md shadow-md flex items-center justify-center text-white text-[10px] font-bold group-hover:scale-110 transition-transform">
                  ▶
                </div>
                <div className="w-1.5 h-12 bg-indigo-600 rounded-b-md shadow-md group-hover:bg-indigo-700 transition-colors mt-0.5" />
              </div>
            </div>
          </div>
          <p className="text-[11px] text-gray-400 text-center">
            Dica: arraste os limites para selecionar até 2 minutos de música.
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
            className="px-4 py-1.5 text-xs font-semibold text-white bg-indigo-600 rounded-lg hover:bg-indigo-700 shadow-sm flex items-center gap-1.5"
          >
            <Scissors className="w-3.5 h-3.5" />
            <span>Usar Corte ({formatTime(selectedDuration)})</span>
          </button>
        </div>

      </div>
    </div>
  );
};
