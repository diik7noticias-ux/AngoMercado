import { UnifiedFeedItem } from "@/lib/format";
import UnifiedFeedCard from "./UnifiedFeedCard";

interface UnifiedFeedGridProps {
  items: UnifiedFeedItem[];
  emptyMessage?: string;
}

export default function UnifiedFeedGrid({
  items,
  emptyMessage = "Sem publicações disponíveis no momento.",
}: UnifiedFeedGridProps) {
  if (items.length === 0) {
    return (
      <div className="rounded-2xl border border-dashed border-white/15 bg-konexao-surface/40 px-6 py-14 text-center">
        <p className="text-base font-semibold text-slate-200">{emptyMessage}</p>
        <p className="mt-2 text-sm text-slate-400">
          Experimente outro filtro de categoria ou província, ou volte mais tarde.
        </p>
      </div>
    );
  }

  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 lg:gap-5">
      {items.map((item) => (
        <UnifiedFeedCard key={`${item.kind}-${item.id}`} item={item} />
      ))}
    </div>
  );
}
