import React from 'react';

interface FeedSkeletonLoaderProps {
  label?: string;
  count?: number;
}

export const FeedSkeletonLoader: React.FC<FeedSkeletonLoaderProps> = ({
  label = 'A processar publicações com a base de dados...',
  count = 3
}) => {
  return (
    <div className="space-y-4 w-full">
      {/* Cartões Skeleton Simulados */}
      {Array.from({ length: count }).map((_, i) => (
        <div
          key={i}
          className="bg-white dark:bg-gray-800 rounded-2xl p-4 border border-gray-100 dark:border-gray-700/60 shadow-sm space-y-3 animate-pulse"
        >
          {/* Header do Post */}
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-gray-200 dark:bg-gray-700" />
            <div className="flex-1 space-y-1.5">
              <div className="w-28 h-3.5 bg-gray-200 dark:bg-gray-700 rounded-md" />
              <div className="w-20 h-2.5 bg-gray-150 dark:bg-gray-750 rounded-md bg-gray-200/60 dark:bg-gray-700/60" />
            </div>
          </div>

          {/* Conteúdo do Post */}
          <div className="space-y-2 pt-1">
            <div className="w-3/4 h-3 bg-gray-200 dark:bg-gray-700 rounded-md" />
            <div className="w-full h-3 bg-gray-200 dark:bg-gray-700 rounded-md" />
            <div className="w-1/2 h-3 bg-gray-200 dark:bg-gray-700 rounded-md" />
          </div>

          {/* Media Placeholder */}
          <div className="w-full h-36 bg-gray-150 dark:bg-gray-700/50 rounded-xl mt-2" />
        </div>
      ))}
    </div>
  );
};
