import type { Metadata } from "next";

export const dynamic = "force-dynamic";
export const revalidate = 0;

export const metadata: Metadata = {
  title: "Política de Privacidade",
  description: "Política de privacidade e proteção de dados da vitrine web Konexão.",
};

export default function PrivacidadePage() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-10 sm:px-6">
      <div className="rounded-3xl border border-white/10 bg-konexao-surface/70 p-6 sm:p-8">
        <h1 className="text-3xl font-extrabold text-white">Política de Privacidade</h1>
        <div className="mt-5 space-y-4 text-sm leading-relaxed text-slate-300 sm:text-base">
          <p>
            Esta versão web funciona exclusivamente em modo de leitura pública para exibição de
            produtos e perfis comerciais autorizados pelos utilizadores na aplicação Konexão.
          </p>
          <p>
            Não recolhemos palavras-passe, dados bancários nem documentos de verificação (como
            Bilhete de Identidade) através do site público. As funcionalidades de conta, chat
            privado e carteira estão disponíveis apenas no aplicativo oficial Android.
          </p>
          <p>
            Apenas as informações públicas dos anúncios (título, descrição, preço, localização,
            imagens e perfil público do anunciante) são consultadas para apresentação nas páginas.
          </p>
          <p className="text-xs text-slate-400">Última atualização: 2026.</p>
        </div>
      </div>
    </div>
  );
}
