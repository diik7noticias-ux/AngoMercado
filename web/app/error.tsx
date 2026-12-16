'use client';

import { useEffect } from 'react';
import Link from 'next/link';

export default function Error({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <div className="mx-auto flex max-w-xl flex-col items-center justify-center px-4 py-20 text-center">
      <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-8">
        <h1 className="text-2xl font-extrabold text-white">Algo deu errado!</h1>
        <p className="mt-2 text-sm text-slate-300">
          Ocorreu um erro ao carregar esta página. Tente novamente ou volte ao início.
        </p>
        <div className="mt-6 flex flex-wrap justify-center gap-3">
          <button
            onClick={() => reset()}
            className="inline-flex min-h-[42px] items-center justify-center rounded-xl bg-konexao-primary px-5 py-2.5 text-sm font-bold text-white transition hover:brightness-110"
          >
            Tentar novamente
          </button>
          <Link
            href="/"
            className="inline-flex min-h-[42px] items-center justify-center rounded-xl bg-konexao-surface border border-white/20 px-5 py-2.5 text-sm font-bold text-white transition hover:bg-white/10"
          >
            Início
          </Link>
        </div>
      </div>
    </div>
  );
}
