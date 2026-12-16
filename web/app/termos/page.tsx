import type { Metadata } from "next";

export const dynamic = "force-dynamic";
export const revalidate = 0;

export const metadata: Metadata = {
  title: "Termos de Utilização",
  description: "Termos e condições de utilização da vitrine pública Konexão.",
};

export default function TermosPage() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-10 sm:px-6">
      <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-6 sm:p-8">
        <h1 className="text-3xl font-extrabold text-white">Termos de Utilização</h1>
        <div className="mt-5 space-y-4 text-sm leading-relaxed text-slate-300 sm:text-base">
          <p>
            Ao aceder ao site público da Konexão, concorda em utilizar a plataforma apenas para
            consulta legítima de produtos e perfis comerciais anunciados pelos utilizadores.
          </p>
          <p>
            Cada anunciante é inteiramente responsável pela veracidade das informações, imagens,
            preços em Kwanza e disponibilidade dos bens ou serviços publicados.
          </p>
          <p>
            A Konexão reserva-se o direito de remover anúncios que violem a legislação angolana,
            direitos de terceiros ou as regras de segurança da comunidade.
          </p>
          <p className="text-xs text-slate-400">Última atualização: 2026.</p>
        </div>
      </div>
    </div>
  );
}
