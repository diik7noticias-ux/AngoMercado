import Image from "next/image";
import Link from "next/link";
import {
  PublicFeedPost,
  cleanProductDescription,
  extractFeedPostMedia,
  formatLocation,
  resolveMediaUrl,
} from "@/lib/format";

interface FeedPostCardProps {
  post: PublicFeedPost;
}

export default function FeedPostCard({ post }: FeedPostCardProps) {
  const authorAvatar = resolveMediaUrl(post.author_avatar, "avatars");
  const authorName = post.author_name || "Membro Konexão";
  const locationText = formatLocation(null, null, post.author_location || "Luanda, AO");
  const cleanDesc = cleanProductDescription(post.description);
  const { primaryImage } = extractFeedPostMedia(post);
  const authorProfileHref =
    !post.is_seed && post.author_id?.trim()
      ? `/perfil/${encodeURIComponent(post.author_id.trim())}`
      : null;

  const authorHeaderContent = (
    <div className="flex min-w-0 items-center gap-2.5">
      <div className="relative flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-full border border-konexao-primary/40 bg-konexao-primary/25 text-sm font-bold text-white">
        {authorAvatar ? (
          <Image src={authorAvatar} alt={authorName} fill unoptimized sizes="36px" className="object-cover" />
        ) : (
          <span>{authorName.charAt(0).toUpperCase()}</span>
        )}
      </div>
      <div className="min-w-0">
        <p className="truncate text-xs font-bold text-white">{authorName}</p>
        <p className="truncate text-[11px] text-slate-400">📍 {locationText}</p>
      </div>
    </div>
  );

  return (
    <article className="group flex flex-col justify-between overflow-hidden rounded-2xl border border-white/10 bg-konexao-surface/75 p-4 transition duration-200 hover:-translate-y-0.5 hover:border-konexao-primary/60 hover:shadow-lg hover:shadow-konexao-primary/10 sm:p-5">
      <div>
        <div className="flex items-center justify-between gap-3 border-b border-white/10 pb-3">
          {authorProfileHref ? (
            <Link
              href={authorProfileHref}
              className="min-w-0 transition hover:opacity-85"
              title={`Ver perfil de ${authorName}`}
            >
              {authorHeaderContent}
            </Link>
          ) : (
            authorHeaderContent
          )}

          {(post.is_seed || post.author_badge) && (
            <span className="shrink-0 rounded-full border border-indigo-500/35 bg-indigo-500/15 px-2.5 py-0.5 text-[10px] font-semibold text-indigo-300">
              {post.is_seed ? "🤖 Agente IA" : post.author_badge}
            </span>
          )}
        </div>

        {primaryImage && (
          <Link href={`/post/${encodeURIComponent(post.id)}`} className="block">
            <div className="relative mt-3 aspect-[16/9] w-full overflow-hidden rounded-xl bg-black/40">
              <Image
                src={primaryImage}
                alt={post.title || "Publicação"}
                fill
                unoptimized
                sizes="(max-width: 768px) 100vw, 33vw"
                className="object-cover transition duration-300 group-hover:scale-105"
              />
            </div>
          </Link>
        )}

        <div className="mt-3.5 space-y-2">
          {post.title && (
            <Link
              href={`/post/${encodeURIComponent(post.id)}`}
              className="line-clamp-2 text-sm font-extrabold leading-snug text-white transition group-hover:text-konexao-primary sm:text-[15px]"
            >
              {post.title}
            </Link>
          )}

          <p className="line-clamp-3 text-xs leading-relaxed text-slate-300 sm:text-sm">
            {cleanDesc}
          </p>
        </div>
      </div>

      <div className="mt-4 flex items-center justify-between border-t border-white/10 pt-3 text-xs text-slate-400">
        <div className="flex items-center gap-3">
          <span title="Reações">👍 {post.likes_count}</span>
          <span title="Comentários">💬 {post.comments_count}</span>
          <span title="Visualizações">👁️ {post.views_count}</span>
        </div>

        <Link
          href={`/post/${encodeURIComponent(post.id)}`}
          className="font-semibold text-konexao-primary transition hover:underline"
        >
          Ver mais →
        </Link>
      </div>
    </article>
  );
}
