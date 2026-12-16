import Link from "next/link";
import { APP_DOWNLOAD_URL } from "@/lib/format";

export const dynamic = "force-dynamic";
export const revalidate = 0;

export default function NotFound() {
  return (
    <div className="mx-auto flex max-w-xl flex-col items-center justify-center px-4 py-20 text-center">
      <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-8">
        <span className="text-4xl font-black text-konexao-primary">404</span>
        <h1 className="mt-3 text-2xl font-extrabold text-white">
          Conteúdo não encontrado
        </h1>
        <p className="mt-2 text-sm text-slate-300">
          Este anúncio ou perfil pode ter expirado ou sido removido pelo autor.
        </p>
        <div className="mt-6 flex flex-wrap justify-center gap-3">
          <Link
            href="/"
            className="inline-flex min-h-[42px] items-center justify-center rounded-xl bg-konexao-primary px-5 py-2.5 text-sm font-bold text-white transition hover:brightness-110"
          >
            Voltar ao início
          </Link>
          <a
            href={APP_DOWNLOAD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[42px] items-center justify-center rounded-xl bg-konexao-accent px-5 py-2.5 text-sm font-bold text-slate-950 transition hover:brightness-110"
          >
            Baixar App
          </a>
        </div>
      </div>
    </div>
  );
}
