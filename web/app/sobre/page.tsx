import type { Metadata } from "next";
import { Download } from "lucide-react";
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
      <div className="rounded-2xl border border-white/10 bg-konexao-surface p-6 sm:p-8">
        <h1 className="text-2xl font-extrabold text-white sm:text-3xl">
          Sobre a Konexão
        </h1>
        <div className="mt-5 space-y-4 text-sm leading-relaxed text-slate-300 sm:text-base">
          <p>
            A <strong className="text-white">Konexão — onde tudo é mais fácil</strong> nasceu
            para ligar compradores, vendedores, empreendedores e comunidades em todas as
            províncias de Angola de forma simples, rápida e segura.
          </p>
          <p>
            O site da Konexão funciona exclusivamente como{" "}
            <strong className="text-white">vitrine pública para visitantes</strong>: sem
            registo nem início de sessão no navegador, pode explorar o feed unificado em
            tempo real, pesquisar produtos e temas, filtrar por categoria e província,
            consultar perfis públicos, reagir, comentar e enviar sugestões de melhoria.
          </p>
          <p>
            Por segurança da sua conta e dos seus dados, todas as operações pessoais e
            comerciais — como criar conta, iniciar sessão, verificar o Bilhete de Identidade
            (BI), publicar anúncios, editar o perfil, conversar em tempo real e gerir a
            carteira — são realizadas exclusivamente no{" "}
            <strong className="text-white">aplicativo oficial Konexão para Android</strong>.
          </p>
        </div>
        <div className="mt-6">
          <a
            href={APP_DOWNLOAD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl bg-konexao-accent px-5 py-2.5 text-sm font-extrabold text-slate-950 transition hover:brightness-110"
          >
            <Download className="h-4 w-4" aria-hidden="true" />
            <span>Baixar Aplicativo Android</span>
          </a>
        </div>
      </div>
    </div>
  );
}
