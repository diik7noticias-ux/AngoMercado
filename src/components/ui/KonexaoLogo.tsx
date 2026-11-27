import React, { useState } from 'react';

interface KonexaoLogoProps {
  className?: string;
  size?: number | string;
  showText?: boolean;
  textClassName?: string;
  onClick?: () => void;
}

export const KonexaoLogo: React.FC<KonexaoLogoProps> = ({
  className = "w-10 h-10",
  size,
  showText = false,
  textClassName = "font-black text-xl tracking-tight text-gray-900",
  onClick
}) => {
  const [imgSrc, setImgSrc] = useState('/logo.svg');
  const style = size ? { width: size, height: size } : undefined;

  return (
    <div 
      className={`inline-flex items-center gap-2.5 select-none ${onClick ? 'cursor-pointer' : ''}`}
      onClick={onClick}
    >
      <div className={`relative flex items-center justify-center shrink-0 overflow-hidden rounded-2xl bg-indigo-600/10 ${className}`} style={style}>
        <img
          src={imgSrc}
          alt="Konexão"
          referrerPolicy="no-referrer"
          className="w-full h-full object-cover"
          onError={() => {
            if (imgSrc === '/logo.svg') setImgSrc('/logo-192.png');
            else if (imgSrc === '/logo-192.png') setImgSrc('/logo-512.png');
            else if (imgSrc === '/logo-512.png') setImgSrc('/logo.jpg');
            else setImgSrc('data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100" viewBox="0 0 100 100"><rect width="100" height="100" rx="25" fill="%234F46E5"/><text x="50" y="55" font-size="50" font-weight="bold" fill="white" text-anchor="middle" dominant-baseline="middle">K</text></svg>');
          }}
        />
      </div>

      {showText && (
        <span className={textClassName}>
          Konexão
        </span>
      )}
    </div>
  );
};

