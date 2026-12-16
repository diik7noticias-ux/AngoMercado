import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { notFound } from "next/navigation";
import ShareButton from "@/components/ShareButton";
import {
  APP_DOWNLOAD_URL,
  cleanProductDescription,
  extractFeedPostMedia,
  formatLocation,
  resolveMediaUrl,
} from "@/lib/format";
import { fetchFeedPostById } from "@/lib/supabase";

export const dynamic = "force-dynamic";
export const revalidate = 0;

interface PostDetailPageProps {
  params: {
    id: string;
  };
}

export async function generateMetadata({ params }: PostDetailPageProps): Promise<Metadata> {
  const postId = decodeURIComponent(params.id);
  const post = await fetchFeedPostById(postId);

  if (!post) {
    return {
      title: "Publicação — Konexão",
      description: "Veja esta publicação na comunidade Konexão.",
    };
  }

  const cleanDesc = cleanProductDescription(post.description);
  const title = post.title || cleanDesc.slice(0, 60) || "Publicação na Comunidade";
  const { primaryImage } = extractFeedPostMedia(post);

  return {
    title: `${title} — ${post.author_name || "Konexão"}`,
    description: cleanDesc.slice(0, 160),
    openGraph: {
      title: `${title} — ${post.author_name || "Konexão"}`,
      description: cleanDesc.slice(0, 160),
      images: primaryImage ? [{ url: primaryImage }] : undefined,
    },
  };
}

export default async function PostDetailPage({ params }: PostDetailPageProps) {
  const postId = decodeURIComponent(params.id);
  const post = await fetchFeedPostById(postId);

  if (!post) {
    notFound();
  }

  const authorName = post.author_name || "Membro Konexão";
  const authorAvatar = resolveMediaUrl(post.author_avatar, "avatars");
  const locationText = formatLocation(null, null, post.author_location || "Luanda, AO");
  const cleanDesc = cleanProductDescription(post.description);
  const { images } = extractFeedPostMedia(post);
  const authorProfileHref =
    !post.is_seed && post.author_id?.trim()
      ? `/perfil/${encodeURIComponent(post.author_id.trim())}`
      : null;

  const authorBlock = (
    <div className="flex items-center gap-3.5">
      <div className="relative flex h-12 w-12 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-konexao-primary/50 bg-konexao-primary/20 text-lg font-black text-white">
        {authorAvatar ? (
          <Image src={authorAvatar} alt={authorName} fill unoptimized sizes="48px" className="object-cover" />
        ) : (
          <span>{authorName.charAt(0).toUpperCase()}</span>
        )}
      </div>
      <div>
        <h2 className="text-base font-extrabold text-white sm:text-lg">{authorName}</h2>
        <p className="text-xs text-slate-400">📍 {locationText}</p>
      </div>
    </div>
  );

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 sm:py-10">
      <div className="mb-6 flex items-center justify-between">
        <Link
          href="/"
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-400 transition hover:text-white sm:text-sm"
        >
          ← Voltar para a página inicial
        </Link>
      </div>

      <article className="overflow-hidden rounded-3xl border border-white/10 bg-konexao-surface/75 p-6 shadow-2xl sm:p-8">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-white/10 pb-6">
          {authorProfileHref ? (
            <Link
              href={authorProfileHref}
              className="transition hover:opacity-85"
              title={`Ver perfil de ${authorName}`}
            >
              {authorBlock}
            </Link>
          ) : (
            authorBlock
          )}

          {(post.is_seed || post.author_badge) && (
            <span className="rounded-full border border-indigo-500/40 bg-indigo-500/15 px-3 py-1 text-xs font-semibold text-indigo-300">
              {post.is_seed ? "🤖 Agente IA" : post.author_badge}
            </span>
          )}
        </div>

        {post.title && (
          <h1 className="mt-6 text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
            {post.title}
          </h1>
        )}

        {images.length > 0 && (
          <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2">
            {images.map((imgUrl, idx) => (
              <div key={idx} className="relative aspect-[4/3] w-full overflow-hidden rounded-2xl border border-white/10 bg-black/50">
                <Image
                  src={imgUrl}
                  alt={`${post.title || "Publicação"} - Imagem ${idx + 1}`}
                  fill
                  unoptimized
                  sizes="(max-width: 768px) 100vw, 50vw"
                  className="object-cover"
                />
              </div>
            ))}
          </div>
        )}

        <div className="mt-6 whitespace-pre-line text-sm leading-relaxed text-slate-200 sm:text-base">
          {cleanDesc}
        </div>

        <div className="mt-8 flex flex-wrap items-center justify-between gap-4 border-t border-white/10 pt-6 text-xs text-slate-400 sm:text-sm">
          <div className="flex items-center gap-5">
            <span className="flex items-center gap-1 font-semibold text-white">👍 {post.likes_count} reações</span>
            <span className="flex items-center gap-1 font-semibold text-white">💬 {post.comments_count} comentários</span>
            <span className="flex items-center gap-1 font-semibold text-white">👁️ {post.views_count} visualizações</span>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <ShareButton
              title={post.title || `Publicação de ${authorName}`}
              text={cleanDesc.slice(0, 120)}
            />
            <a
              href={APP_DOWNLOAD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex min-h-[44px] items-center justify-center rounded-xl bg-konexao-primary px-5 py-2.5 text-xs font-extrabold text-white shadow-lg shadow-konexao-primary/25 transition hover:brightness-110 sm:text-sm"
            >
              Ver no app Konexão
            </a>
          </div>
        </div>
      </article>
    </div>
  );
}
