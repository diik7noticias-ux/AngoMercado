import React, { useEffect, useState } from 'react';
import { HardDrive, AlertTriangle } from 'lucide-react';
import { checkStorageLimit, StorageLimitInfo } from '../../utils/mediaUploader';
import { useAppStore } from '../../store';

interface StorageLimitIndicatorProps {
  className?: string;
  compact?: boolean;
}

export const StorageLimitIndicator: React.FC<StorageLimitIndicatorProps> = ({
  className = '',
  compact = false
}) => {
  const currentUser = useAppStore((state) => state.currentUser);
  const [info, setInfo] = useState<StorageLimitInfo | null>(null);
  const [loading, setLoading] = useState(true);

  const fetchLimit = async () => {
    setLoading(true);
    const data = await checkStorageLimit();
    setInfo(data);
    setLoading(false);
  };

  useEffect(() => {
    fetchLimit();
  }, []);

  if (!currentUser || currentUser.role !== 'admin') {
    return null;
  }

  if (loading || !info) {
    return null;
  }

  const usedMB = (info.used_today / (1024 * 1024)).toFixed(1);
  const limitMB = (info.limit_today / (1024 * 1024)).toFixed(1);
  const remainingMB = (info.remaining_today / (1024 * 1024)).toFixed(1);
  const isHighUsage = info.percent_used >= 80;

  if (compact) {
    return (
      <div className={`flex items-center gap-2 text-xs font-medium ${isHighUsage ? 'text-amber-600' : 'text-slate-500'} ${className}`}>
        <HardDrive className="w-3.5 h-3.5" />
        <span>Storage hoje: {usedMB} / {limitMB} MB ({info.percent_used}%)</span>
      </div>
    );
  }

  return (
    <div className={`p-3.5 bg-slate-50 rounded-xl border border-slate-200/80 shadow-xs text-xs ${className}`}>
      <div className="flex items-center justify-between mb-2">
        <div className="flex items-center gap-1.5 font-semibold text-slate-700">
          <HardDrive className="w-4 h-4 text-indigo-600" />
          <span>Capacidade Diária de Storage</span>
        </div>
        <span className="font-bold text-slate-900">
          {usedMB} MB / {limitMB} MB
        </span>
      </div>

      {/* Barra de Progresso */}
      <div className="w-full bg-slate-200 h-2 rounded-full overflow-hidden mb-2">
        <div
          className={`h-full transition-all duration-500 rounded-full ${
            info.percent_used >= 90
              ? 'bg-red-500'
              : info.percent_used >= 80
              ? 'bg-amber-500'
              : 'bg-indigo-600'
          }`}
          style={{ width: `${Math.min(100, info.percent_used)}%` }}
        />
      </div>

      <div className="flex items-center justify-between text-slate-500 text-[11px]">
        <span>Restante hoje: <strong className="text-slate-800">{remainingMB} MB</strong></span>
        <span>{info.days_remaining} dias restatantes no mês</span>
      </div>

      {/* Aviso quando consumo excede 80% */}
      {isHighUsage && (
        <div className="mt-2.5 p-2 bg-amber-50 border border-amber-200 rounded-lg text-amber-800 flex items-center gap-2 text-[11px]">
          <AlertTriangle className="w-4 h-4 text-amber-600 shrink-0" />
          <span>
            {info.percent_used >= 100
              ? 'Atingiu o limite diário de armazenamento. Novos ficheiros pesados serão bloqueados até amanhã.'
              : 'Atenção: Atingiu mais de 80% da quota diária de armazenamento.'}
          </span>
        </div>
      )}
    </div>
  );
};
