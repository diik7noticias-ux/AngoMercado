import Link from "next/link";
import { APP_DOWNLOAD_URL } from "@/lib/format";

export default function Header() {
  return (
    <header className="sticky top-0 z-40 border-b border-white/10 bg-konexao-surface/95 backdrop-blur">
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 py-3 sm:px-6">
        <Link
          href="/"
          className="flex items-center gap-2.5 text-lg font-extrabold tracking-tight text-white transition hover:opacity-90 sm:text-xl"
        >
          <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-konexao-primary text-base font-black text-white shadow-md shadow-konexao-primary/30">
            K
          </span>
          <span>Konexão</span>
        </Link>

        <div className="flex items-center gap-2 sm:gap-3">
          <a
            href={APP_DOWNLOAD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[40px] items-center justify-center rounded-xl border border-white/20 px-3 py-2 text-xs font-semibold text-slate-200 transition hover:border-konexao-primary hover:text-white sm:px-4 sm:text-sm"
            title="Use no app Konexão Android"
          >
            Entrar <span className="ml-1 hidden text-slate-400 sm:inline">• Use no app</span>
          </a>

          <a
            href={APP_DOWNLOAD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[40px] items-center justify-center rounded-xl bg-konexao-accent px-3.5 py-2 text-xs font-bold text-slate-950 shadow-md shadow-konexao-accent/20 transition hover:brightness-110 sm:px-4 sm:text-sm"
          >
            Baixar App
          </a>
        </div>
      </div>
    </header>
  );
}
