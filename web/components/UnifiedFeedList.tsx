import { Inbox } from "lucide-react";
import { UnifiedFeedItem } from "@/lib/format";
import UnifiedFeedCard from "./UnifiedFeedCard";

interface UnifiedFeedListProps {
  items: UnifiedFeedItem[];
  emptyMessage?: string;
}

export default function UnifiedFeedList({
  items,
  emptyMessage = "Sem publicações disponíveis no momento.",
}: UnifiedFeedListProps) {
  if (items.length === 0) {
    return (
      <div className="mx-3 my-6 flex flex-col items-center justify-center rounded-2xl border border-dashed border-white/15 bg-konexao-surface/50 px-6 py-14 text-center sm:mx-0">
        <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl border border-white/10 bg-white/5 text-slate-400">
          <Inbox className="h-6 w-6" aria-hidden="true" />
        </div>
        <p className="text-base font-semibold text-slate-200">{emptyMessage}</p>
        <p className="mt-1.5 text-sm text-slate-400">
          Experimente outro filtro de categoria, província ou termo de pesquisa.
        </p>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-3 px-3 sm:px-0">
      {items.map((item) => (
        <UnifiedFeedCard key={`${item.kind}-${item.id}`} item={item} />
      ))}
    </div>
  );
}
