import React, { useState, useRef, useEffect } from 'react';
import { Heart, Flag } from 'lucide-react';
import { ReactionType, User } from '../../types';

interface ReactionPickerProps {
  userReacted?: boolean;
  userReaction?: ReactionType;
  reactionsCount: number;
  reactionCounts?: Record<ReactionType, number>;
  onReaction?: () => void;
  onReactionSelect?: (type: ReactionType) => void;
  onReport?: () => void;
  showReport?: boolean;
  currentUser?: User | null;
}

export const ReactionPicker: React.FC<ReactionPickerProps> = ({
  userReacted,
  userReaction,
  reactionsCount,
  reactionCounts,
  onReaction,
  onReactionSelect,
  onReport,
  showReport = true,
  currentUser
}) => {
  const [showPicker, setShowPicker] = useState(false);
  const [isTouch, setIsTouch] = useState(false);
  const pickerRef = useRef<HTMLDivElement>(null);
  const pressTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const isLongPress = useRef(false);

  useEffect(() => {
    function handleTouchStart() {
      setIsTouch(true);
    }
    window.addEventListener('touchstart', handleTouchStart, { passive: true });
    
    function handleClickOutside(event: Event) {
      if (pickerRef.current && !pickerRef.current.contains(event.target as Node)) {
        setShowPicker(false);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('touchstart', handleClickOutside);
    return () => {
      window.removeEventListener('touchstart', handleTouchStart);
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('touchstart', handleClickOutside);
    };
  }, []);

  const reactionsList = [
    { type: 'adorei' as ReactionType, label: 'Adorei', icon: '❤️' },
    { type: 'sorriso' as ReactionType, label: 'Sorriso', icon: '😊' },
    { type: 'raiva' as ReactionType, label: 'Raiva', icon: '🤬' },
    { type: 'odio' as ReactionType, label: 'Ódio', icon: '😠' } // 😠 (Ódio) stays last!
  ];

  const hasReacted = userReacted || !!userReaction;

  const handlePressStart = () => {
    if (!currentUser) return;
    isLongPress.current = false;
    if (pressTimer.current) clearTimeout(pressTimer.current);
    pressTimer.current = setTimeout(() => {
      setShowPicker(true);
      isLongPress.current = true;
    }, 450); // 450ms press opens picker
  };

  const handlePressEnd = () => {
    if (pressTimer.current) {
      clearTimeout(pressTimer.current);
      pressTimer.current = null;
    }
  };

  const handleMainClick = (e: React.MouseEvent) => {
    e.stopPropagation();
    if (!currentUser) return; // Visitors cannot react

    if (isLongPress.current) {
      isLongPress.current = false;
      return;
    }

    setShowPicker((prev) => !prev);
  };

  const getMainIcon = () => {
    if (!hasReacted) return <Heart className="w-4 h-4 text-gray-500 hover:text-red-500" />;
    const activeReaction = userReaction || 'adorei';
    switch (activeReaction) {
      case 'adorei':
        return <span className="text-base">❤️</span>;
      case 'sorriso':
        return <span className="text-base">😊</span>;
      case 'raiva':
        return <span className="text-base">🤬</span>;
      case 'odio':
        return <span className="text-base">😠</span>;
      default:
        return <Heart className="w-4 h-4 text-red-500 fill-red-500" />;
    }
  };

  return (
    <div className="relative flex items-center gap-2" ref={pickerRef}>
      <div className="relative flex items-center">
        <button
          onClick={handleMainClick}
          onTouchStart={handlePressStart}
          onTouchEnd={handlePressEnd}
          onMouseDown={handlePressStart}
          onMouseUp={handlePressEnd}
          onMouseLeave={handlePressEnd}
          onMouseEnter={() => {
            if (!isTouch && currentUser) {
              setShowPicker(true);
            }
          }}
          className={`flex items-center gap-1.5 px-2 py-1 rounded-full transition-colors cursor-pointer ${
            hasReacted ? 'bg-red-50 text-red-600 font-bold' : 'hover:bg-gray-100 text-gray-500'
          }`}
          title={currentUser ? "Reagir (Pressione e segure para mais opções)" : "Inicie sessão para reagir"}
          aria-label="Reagir"
        >
          {getMainIcon()}
          <span className="font-medium text-xs text-gray-700">{reactionsCount}</span>
        </button>

        {/* Reaction Picker Popup */}
        {showPicker && currentUser && (
          <div
            className="absolute bottom-full left-0 mb-2 bg-white rounded-full shadow-xl border border-gray-100 px-3 py-1.5 flex items-center gap-2.5 z-40 animate-in fade-in slide-in-from-bottom-2 duration-150"
            onMouseLeave={() => setShowPicker(false)}
          >
            {reactionsList.map((r) => (
              <button
                key={r.type}
                onClick={(e) => {
                  e.stopPropagation();
                  if (onReactionSelect) {
                    onReactionSelect(r.type);
                  } else if (onReaction) {
                    onReaction(); // fall back to standard toggle
                  }
                  setShowPicker(false);
                }}
                className="hover:scale-125 transition-transform p-1 cursor-pointer text-lg"
                title={r.label}
              >
                {r.icon}
              </button>
            ))}
          </div>
        )}
      </div>

      {/* Flag / Denunciar */}
      {showReport && onReport && (
        <button
          onClick={(e) => {
            e.stopPropagation();
            onReport();
          }}
          className="flex items-center gap-1 text-gray-400 hover:text-red-500 transition-colors p-1 rounded-full hover:bg-red-50 cursor-pointer"
          title="Denunciar publicação"
          aria-label="Denunciar publicação"
        >
          <Flag className="w-4 h-4" />
        </button>
      )}
    </div>
  );
};
