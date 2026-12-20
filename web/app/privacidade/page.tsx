import type { Metadata } from "next";

export const dynamic = "force-dynamic";
export const revalidate = 0;

export const metadata: Metadata = {
  title: "Política de Privacidade",
  description: "Política de privacidade e proteção de dados da plataforma web Konexão.",
};

export default function PrivacidadePage() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-10 sm:px-6">
      <div className="rounded-2xl border border-white/10 bg-konexao-surface p-6 sm:p-8">
        <h1 className="text-2xl font-extrabold text-white sm:text-3xl">
          Política de Privacidade
        </h1>
        <div className="mt-5 space-y-4 text-sm leading-relaxed text-slate-300 sm:text-base">
          <p>
            A versão web da Konexão permite explorar o feed unificado público, iniciar
            sessão com o seu número de telefone e PIN de 6 dígitos (através de sessão
            segura em cookie HttpOnly) e editar os dados públicos do seu perfil.
          </p>
          <p>
            O PIN é processado de forma criptográfica para validação de sessão e nunca é
            armazenado em texto simples no navegador. Os contactos telefónicos de contas
            pessoais (<strong className="text-white">PERSON</strong>) não são expostos
            publicamente no site; apenas contas comerciais autorizadas apresentam
            contacto direto.
          </p>
          <p>
            Operações sensíveis — como criação de conta, verificação de Bilhete de
            Identidade (BI), alteração de foto de perfil, chat em tempo real e gestão da
            carteira — são realizadas exclusivamente no aplicativo oficial Android.
          </p>
          <p className="text-xs text-slate-400">Última atualização: Dezembro de 2026.</p>
        </div>
      </div>
    </div>
  );
}
