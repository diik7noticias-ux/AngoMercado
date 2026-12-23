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
            A versão web da Konexão foi desenhada exclusivamente para visitantes: não existe
            início de sessão, criação de conta nem armazenamento de cookies de autenticação no
            navegador.
          </p>
          <p>
            Para proteger a comunidade contra spam e abuso, os comentários, reações, denúncias
            e sugestões enviados pelo site utilizam proteção temporária por limite de endereço
            IP (tratado de forma criptográfica em hash, sem expor o seu IP em texto simples).
          </p>
          <p>
            Os contactos telefónicos de contas pessoais (
            <strong className="text-white">PERSON</strong>) nunca são expostos publicamente no
            site; apenas contas comerciais autorizadas apresentam contacto direto. Todas as
            operações de conta, verificação de Bilhete de Identidade (BI), chat em tempo real e
            carteira são feitas exclusivamente no aplicativo oficial Android Konexão.
          </p>
          <p className="text-xs text-slate-400">Última atualização: Dezembro de 2026.</p>
        </div>
      </div>
    </div>
  );
}
