import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';

export const PrivacyPolicyPage: React.FC = () => {
  const navigate = useNavigate();
  
  // Obter data de hoje dinamicamente (formato DD/MM/AAAA)
  const today = new Date().toLocaleDateString('pt-PT');

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col font-sans">
      <header className="bg-white border-b border-gray-100 p-4 sticky top-0 z-10 flex items-center shadow-xs">
        <button
          onClick={() => navigate(-1)}
          className="mr-3 p-2 rounded-full bg-gray-50 hover:bg-gray-100 text-gray-700 transition-colors"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="text-xl font-bold text-gray-900 tracking-tight">Privacidade</h1>
      </header>

      <main className="flex-1 max-w-3xl mx-auto p-5 w-full pb-12">
        <div className="bg-white p-6 sm:p-8 rounded-2xl shadow-xs border border-gray-100 text-gray-800 leading-relaxed">
          <h2 className="text-2xl font-black text-gray-900 mb-2">Política de Privacidade do Konexão</h2>
          
          <p className="mb-8 text-gray-600">
            A Diik7 está comprometida em proteger a sua privacidade. Esta política explica quais dados recolhemos, como os utilizamos e os seus direitos.
          </p>

          <section className="mb-8">
            <h3 className="text-lg font-bold text-gray-900 mb-3">1. Dados que recolhemos</h3>
            <ul className="list-disc pl-5 space-y-2 text-gray-700">
              <li><strong>Informações da conta:</strong> nome completo, número de telefone, PIN e resposta de segurança (encriptados).</li>
              <li><strong>Localização:</strong> país, província/estado, município e bairro (escrita livre).</li>
              <li><strong>Conteúdo que publica:</strong> textos, imagens, vídeos e transmissões em direto.</li>
              <li><strong>Comunicações:</strong> mensagens de texto e imagens trocadas entre utilizadores.</li>
              <li><strong>Dados de uso:</strong> visualizações, reações, comentários e interações com publicações.</li>
              <li><strong>Informação técnica:</strong> endereço IP e tipo de navegador para garantir a segurança da plataforma.</li>
            </ul>
          </section>

          <section className="mb-8">
            <h3 className="text-lg font-bold text-gray-900 mb-3">2. Como utilizamos os seus dados</h3>
            <ul className="list-disc pl-5 space-y-2 text-gray-700">
              <li>Para fornecer e melhorar a plataforma Konexão.</li>
              <li>Para conectar utilizadores com base na sua localização (comunidade).</li>
              <li>Para gerir publicações no Mercado e facilitar conversas entre utilizadores.</li>
              <li>Para enviar notificações de interações (comentários, reações, mensagens).</li>
              <li>Para prevenir abusos e garantir a segurança de todos.</li>
            </ul>
          </section>

          <section className="mb-8">
            <h3 className="text-lg font-bold text-gray-900 mb-3">3. Partilha de dados</h3>
            <ul className="list-disc pl-5 space-y-2 text-gray-700">
              <li>Não vendemos, alugamos ou partilhamos os seus dados pessoais com terceiros para fins comerciais.</li>
              <li>Os seus dados são armazenados exclusivamente nos nossos servidores e apenas processados para o funcionamento estrito da plataforma.</li>
            </ul>
          </section>

          <section className="mb-8">
            <h3 className="text-lg font-bold text-gray-900 mb-3">4. Armazenamento e segurança</h3>
            <ul className="list-disc pl-5 space-y-2 text-gray-700">
              <li>As suas palavras-passe e PIN são encriptados.</li>
              <li>Todas as comunicações com a plataforma são protegidas por encriptação.</li>
              <li>As publicações expiram automaticamente após 72 horas e são eliminadas definitivamente após 7 dias.</li>
              <li>As imagens de chat expiram após 15 dias.</li>
            </ul>
          </section>

          <section className="mb-8">
            <h3 className="text-lg font-bold text-gray-900 mb-3">5. Os seus direitos</h3>
            <ul className="list-disc pl-5 space-y-2 text-gray-700">
              <li>Pode aceder, corrigir ou eliminar os seus dados a qualquer momento nas Configurações da sua conta.</li>
              <li>Pode solicitar a eliminação total da sua conta, o que remove todos os seus dados permanentemente.</li>
              <li>Para questões sobre privacidade, contacte-nos através da secção "Sugestão" na plataforma.</li>
            </ul>
          </section>

          <section className="mb-8">
            <h3 className="text-lg font-bold text-gray-900 mb-3">6. Alterações a esta política</h3>
            <ul className="list-disc pl-5 space-y-2 text-gray-700">
              <li>Quaisquer alterações serão comunicadas através da plataforma. O uso continuado do Konexão implica a aceitação das novas condições.</li>
            </ul>
          </section>

          <div className="mt-10 pt-6 border-t border-gray-100">
            <p className="text-sm font-medium text-gray-500">
              Última atualização: {today}
            </p>
          </div>
        </div>
      </main>
    </div>
  );
};
