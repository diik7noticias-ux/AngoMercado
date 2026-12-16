import { PublicFeedPost } from "@/lib/format";
import FeedPostCard from "./FeedPostCard";

interface FeedPostGridProps {
  posts: PublicFeedPost[];
  emptyMessage?: string;
}

export default function FeedPostGrid({
  posts,
  emptyMessage = "Ainda não há publicações na comunidade.",
}: FeedPostGridProps) {
  if (!posts || posts.length === 0) {
    return (
      <div className="rounded-2xl border border-white/10 bg-konexao-surface/55 p-8 text-center">
        <p className="text-sm text-slate-400">{emptyMessage}</p>
      </div>
    );
  }

  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {posts.map((post) => (
        <FeedPostCard key={post.id} post={post} />
      ))}
    </div>
  );
}
