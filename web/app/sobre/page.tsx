import type { Metadata } from "next";
import { APP_DOWNLOAD_URL } from "@/lib/format";

export const dynamic = "force-dynamic";
export const revalidate = 0;

export const metadata: Metadata = {
  title: "Sobre a Konexão",
  description: "Conheça a missão e o funcionamento da plataforma Konexão em Angola.",
};

export default function SobrePage() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-10 sm:px-6">
      <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-6 sm:p-8">
        <h1 className="text-3xl font-extrabold text-white">Sobre a Konexão</h1>
        <div className="mt-5 space-y-4 text-sm leading-relaxed text-slate-300 sm:text-base">
          <p>
            A <strong className="text-white">Konexão — onde tudo é mais fácil</strong> nasceu
            para ligar compradores, vendedores, empreendedores e comunidades em todas as
            províncias de Angola de forma simples, rápida e segura.
          </p>
          <p>
            Neste portal público pode explorar os anúncios mais recentes da vitrine, ver
            detalhes em Kwanza (Kz), localizar produtos por província e município e consultar
            perfis públicos de vendedores verificados.
          </p>
          <p>
            Para publicar os seus produtos, conversar em tempo real, gerir a carteira digital ou
            participar nos feeds da Comunidade e do Mundo, descarregue a aplicação oficial para
            Android.
          </p>
        </div>
        <div className="mt-6">
          <a
            href={APP_DOWNLOAD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[44px] items-center justify-center rounded-xl bg-konexao-accent px-5 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
          >
            Baixar Aplicativo Android
          </a>
        </div>
      </div>
    </div>
  );
}
