export default function FeedSkeleton({ count = 5 }: { count?: number }) {
  return (
    <div className="mx-auto max-w-6xl px-0 py-4 sm:px-6 sm:py-6">
      <div className="flex gap-6 lg:gap-8">
        {/* Sidebar skeleton (desktop) */}
        <div className="hidden w-64 shrink-0 space-y-4 lg:block">
          <div className="h-24 animate-pulse rounded-2xl border border-white/10 bg-konexao-surface" />
          <div className="h-96 animate-pulse rounded-2xl border border-white/10 bg-konexao-surface" />
        </div>

        {/* Feed single column skeleton */}
        <div className="mx-auto w-full max-w-[700px] flex-1">
          <div className="mb-4 flex gap-2 px-3 lg:hidden">
            {[1, 2, 3, 4].map((chip) => (
              <div
                key={chip}
                className="h-9 w-24 shrink-0 animate-pulse rounded-full bg-konexao-surface"
              />
            ))}
          </div>

          <div className="flex flex-col gap-3 px-3 sm:px-0">
            {Array.from({ length: count }).map((_, idx) => (
              <div
                key={idx}
                className="animate-pulse space-y-3 rounded-2xl border border-white/10 bg-konexao-surface p-4"
              >
                <div className="flex items-center gap-3">
                  <div className="h-10 w-10 shrink-0 rounded-full bg-white/10" />
                  <div className="flex-1 space-y-2">
                    <div className="h-3.5 w-36 rounded bg-white/10" />
                    <div className="h-2.5 w-24 rounded bg-white/10" />
                  </div>
                  <div className="h-5 w-14 rounded-md bg-white/10" />
                </div>

                <div className="aspect-[4/3] w-full rounded-xl bg-white/5" />

                <div className="space-y-2">
                  <div className="h-4 w-3/4 rounded bg-white/10" />
                  <div className="h-3 w-full rounded bg-white/5" />
                  <div className="h-3 w-2/3 rounded bg-white/5" />
                </div>

                <div className="flex items-center justify-between border-t border-white/10 pt-3">
                  <div className="flex gap-3">
                    <div className="h-3.5 w-10 rounded bg-white/10" />
                    <div className="h-3.5 w-10 rounded bg-white/10" />
                    <div className="h-3.5 w-10 rounded bg-white/10" />
                  </div>
                  <div className="h-8 w-24 rounded-xl bg-white/10" />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
