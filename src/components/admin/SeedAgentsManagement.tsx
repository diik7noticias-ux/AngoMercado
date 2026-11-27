import React, { useState, useEffect } from 'react';
import {
  Bot,
  Sparkles,
  RefreshCw,
  Send,
  CheckCircle2,
  XCircle,
  Edit3,
  Sliders,
  Database,
  Copy,
  Check,
  MessageSquare,
  FileText,
  UserCheck,
  SlidersHorizontal,
  Flame,
  Zap,
  Globe,
  Store,
  Users,
  AlertCircle,
  Loader2
} from 'lucide-react';
import { apiFetch, parseResponse } from '../../utils/api';
import { SeedAgent, SeedCommentReplyDraft, SeedAgentSettings } from '../../types';

interface SeedAgentsManagementProps {
  showToast: (msg: string) => void;
}

export const SeedAgentsManagement: React.FC<SeedAgentsManagementProps> = ({ showToast }) => {
  const [agents, setAgents] = useState<SeedAgent[]>([]);
  const [drafts, setDrafts] = useState<SeedCommentReplyDraft[]>([]);
  const [settings, setSettings] = useState<SeedAgentSettings>({
    autoPostEnabled: true,
    autoReplyEnabled: true,
    confidenceThreshold: 80,
    dailyFrequencyCarlos: 2,
    dailyFrequencyMarta: 2,
    dailyFrequencyJoao: 1,
  });
  const [loading, setLoading] = useState(true);
  const [savingSettings, setSavingSettings] = useState(false);
  const [generatingAgentId, setGeneratingAgentId] = useState<string | null>(null);

  // Generate Post Modal
  const [generatingForAgent, setGeneratingForAgent] = useState<SeedAgent | null>(null);
  const [customTopic, setCustomTopic] = useState('');
  const [customCategory, setCustomCategory] = useState('humor');
  const [isGeneratingPost, setIsGeneratingPost] = useState(false);

  // Edit Draft Modal
  const [editingDraft, setEditingDraft] = useState<SeedCommentReplyDraft | null>(null);
  const [draftReplyText, setDraftReplyText] = useState('');
  const [isSavingDraft, setIsSavingDraft] = useState(false);

  // SQL Script Modal
  const [showSqlModal, setShowSqlModal] = useState(false);
  const [copiedSql, setCopiedSql] = useState(false);

  // Mistral API Key Test State
  const [testingMistral, setTestingMistral] = useState(false);
  const [mistralTestResult, setMistralTestResult] = useState<{
    success: boolean;
    configured: boolean;
    durationMs?: number;
    message?: string;
    error?: string;
    response?: string;
  } | null>(null);

  const handleTestMistralKey = async () => {
    setTestingMistral(true);
    setMistralTestResult(null);
    try {
      const resFetch = await apiFetch('/api/admin/test-mistral-key', {
        method: 'POST',
      });
      const res = await parseResponse<any>(resFetch);
      setMistralTestResult(res);
      if (res?.success) {
        showToast('MISTRAL_API_KEY a responder com sucesso!');
      } else {
        showToast(res?.message || 'Falha ao testar chave Mistral.');
      }
    } catch (e: any) {
      setMistralTestResult({
        success: false,
        configured: true,
        message: e.message || 'Erro de conexão ao testar a chave.',
      });
      showToast('Erro ao testar chave Mistral.');
    } finally {
      setTestingMistral(false);
    }
  };

  const supabaseSqlScript = `-- ==============================================================================
-- KONEXÃO: MIGRAÇÃO PARA PERFIS SEED & AGENTES COMUNITÁRIOS DE IA (MISTRAL)
-- Execute este script no SQL Editor do seu Supabase Dashboard
-- ==============================================================================

-- 1. Adicionar colunas de suporte aos Perfis Seed na tabela 'users' e 'posts'
ALTER TABLE users ADD COLUMN IF NOT EXISTS biography TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS badge VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_seed BOOLEAN DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS seed_category VARCHAR(50) DEFAULT NULL;
ALTER TABLE users ADD COLUMN IF NOT EXISTS seed_status VARCHAR(50) DEFAULT 'active';
ALTER TABLE posts ADD COLUMN IF NOT EXISTS is_seed BOOLEAN DEFAULT FALSE;

-- 2. Inserir ou atualizar os 3 Perfis Seed oficiais da Konexão (UUIDs válidos)
INSERT INTO users (
  id, 
  full_name, 
  phone, 
  profile_photo_url, 
  pin_hash, 
  security_answer_hash, 
  country_id, 
  country_name, 
  province_id, 
  province_name, 
  municipality_id, 
  municipality_name, 
  neighborhood_name, 
  status, 
  role, 
  tier, 
  badge, 
  is_seed, 
  seed_category, 
  seed_status,
  biography
) VALUES 
(
  'a0000000-0000-4000-a000-000000000001',
  'Carlos Mendes',
  'seed_carlos_mendes',
  'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&fit=crop&crop=faces',
  '$2b$10$abcdefghijklmnopqrstuv',
  '$2b$10$abcdefghijklmnopqrstuv',
  'angola',
  'Angola',
  'luanda',
  'Luanda',
  'luanda',
  'Luanda',
  'Maianga',
  'active',
  'user',
  'active',
  'Equipa Konexão',
  true,
  'comunidade',
  'active',
  'Membro da Equipa Konexão. Dinamizador da Comunidade com humor, avisos cívicos e espírito de união para os nossos bairros.'
),
(
  'a0000000-0000-4000-a000-000000000002',
  'Marta Fernandes',
  'seed_marta_fernandes',
  'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=300&fit=crop&crop=faces',
  '$2b$10$abcdefghijklmnopqrstuv',
  '$2b$10$abcdefghijklmnopqrstuv',
  'angola',
  'Angola',
  'luanda',
  'Luanda',
  'luanda',
  'Luanda',
  'Ingombota',
  'active',
  'user',
  'active',
  'Equipa Konexão',
  true,
  'mundo',
  'active',
  'Membro da Equipa Konexão. Apaixonada por comportamento humano, psicologia de relacionamentos, autores consagrados e bem-estar.'
),
(
  'a0000000-0000-4000-a000-000000000003',
  'João Baptista',
  'seed_joao_baptista',
  'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=300&fit=crop&crop=faces',
  '$2b$10$abcdefghijklmnopqrstuv',
  '$2b$10$abcdefghijklmnopqrstuv',
  'angola',
  'Angola',
  'luanda',
  'Luanda',
  'luanda',
  'Luanda',
  'Talatona',
  'active',
  'user',
  'active',
  'Equipa Konexão',
  true,
  'mercado',
  'active',
  'Membro da Equipa Konexão. Empreendedorismo prático, dicas de vendas, gatilhos de confiança e fortalecimento do comércio local.'
)
ON CONFLICT (id) DO UPDATE SET
  full_name = EXCLUDED.full_name,
  profile_photo_url = EXCLUDED.profile_photo_url,
  is_seed = true,
  seed_category = EXCLUDED.seed_category,
  seed_status = EXCLUDED.seed_status,
  badge = 'Equipa Konexão',
  biography = EXCLUDED.biography;

-- 3. Tabela opcional para histórico e rascunhos de respostas a comentários
CREATE TABLE IF NOT EXISTS seed_comment_replies (
  id VARCHAR(255) PRIMARY KEY,
  comment_id VARCHAR(255),
  post_id VARCHAR(255),
  user_comment_text TEXT,
  user_comment_author VARCHAR(255),
  user_comment_avatar TEXT,
  suggested_reply TEXT,
  agent_id VARCHAR(255),
  agent_name VARCHAR(255),
  agent_category VARCHAR(50),
  confidence_score NUMERIC(5, 2) DEFAULT 85.00,
  status VARCHAR(50) DEFAULT 'pending', -- pending, approved, rejected, auto_published
  created_at TIMESTAMPTZ DEFAULT NOW(),
  updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- 4. Criar índice para buscas eficientes de conexões e filtragem de perfis seed
CREATE INDEX IF NOT EXISTS idx_users_is_seed ON users(is_seed);
CREATE INDEX IF NOT EXISTS idx_users_seed_category ON users(seed_category);`;

  const fetchData = async () => {
    setLoading(true);
    try {
      const [agentsFetch, draftsFetch, settingsFetch] = await Promise.all([
        apiFetch('/api/admin/seed-agents'),
        apiFetch('/api/admin/seed-agents/drafts'),
        apiFetch('/api/admin/seed-agents/settings'),
      ]);

      const [agentsRes, draftsRes, settingsRes] = await Promise.all([
        parseResponse<{ agents: SeedAgent[] }>(agentsFetch),
        parseResponse<SeedCommentReplyDraft[]>(draftsFetch),
        parseResponse<SeedAgentSettings>(settingsFetch),
      ]);

      if (agentsRes && agentsRes.agents) {
        setAgents(agentsRes.agents);
      }
      if (draftsRes && Array.isArray(draftsRes)) {
        setDrafts(draftsRes);
      }
      if (settingsRes) {
        setSettings(settingsRes);
      }
    } catch (err) {
      console.error('Failed to load seed agents data', err);
      showToast('Erro ao carregar dados dos agentes.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  const handleSaveSettings = async () => {
    setSavingSettings(true);
    try {
      await apiFetch('/api/admin/seed-agents/settings', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(settings),
      });
      showToast('Configurações dos agentes guardadas com sucesso!');
    } catch (e) {
      showToast('Erro ao guardar configurações.');
    } finally {
      setSavingSettings(false);
    }
  };

  const handleGeneratePostForAgent = async (agent: SeedAgent, topic?: string, customCat?: string) => {
    const seedUserId = agent.id;
    const seedCategory = customCat || agent.category;

    console.log('A gerar publicação para:', seedUserId, seedCategory);
    setGeneratingAgentId(agent.id);
    setIsGeneratingPost(true);

    try {
      const resFetch = await apiFetch('/api/admin/seed-agents/generate-post', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          seedUserId,
          seedCategory,
          agentId: seedUserId,
          category: seedCategory,
          topic: topic?.trim() || undefined,
          customTopic: topic?.trim() || undefined,
        }),
      });

      if (!resFetch.ok) {
        let errMsg = `Erro ${resFetch.status} ao gerar publicação.`;
        try {
          const errData = await resFetch.json();
          if (errData?.error) errMsg = errData.error;
        } catch (_) {}
        throw new Error(errMsg);
      }

      const res = await resFetch.json();
      showToast(res?.message || `Publicação gerada e publicada com sucesso para ${agent.fullName}!`);
      setGeneratingForAgent(null);
      setCustomTopic('');
      fetchData();
    } catch (e: any) {
      console.error('Erro na geração seed:', e);
      showToast(e.message || 'Erro ao gerar publicação com Mistral AI.');
    } finally {
      setGeneratingAgentId(null);
      setIsGeneratingPost(false);
    }
  };

  const handleGeneratePost = async () => {
    if (!generatingForAgent) return;
    const targetCategory = generatingForAgent.category === 'comunidade' ? customCategory : generatingForAgent.category;
    await handleGeneratePostForAgent(generatingForAgent, customTopic, targetCategory);
  };

  const handleApproveDraft = async (draftId: string) => {
    try {
      await apiFetch(`/api/admin/seed-agents/drafts/${draftId}/approve`, {
        method: 'POST',
      });
      showToast('Resposta aprovada e publicada no feed!');
      fetchData();
    } catch (e) {
      showToast('Erro ao aprovar resposta.');
    }
  };

  const handleRejectDraft = async (draftId: string) => {
    try {
      await apiFetch(`/api/admin/seed-agents/drafts/${draftId}/reject`, {
        method: 'POST',
      });
      showToast('Rascunho descartado.');
      fetchData();
    } catch (e) {
      showToast('Erro ao descartar rascunho.');
    }
  };

  const handleSaveAndPublishEditedDraft = async () => {
    if (!editingDraft || !draftReplyText.trim()) return;
    setIsSavingDraft(true);
    try {
      await apiFetch(`/api/admin/seed-agents/drafts/${editingDraft.id}/edit`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ replyText: draftReplyText }),
      });
      showToast('Resposta editada e publicada com sucesso!');
      setEditingDraft(null);
      setDraftReplyText('');
      fetchData();
    } catch (e) {
      showToast('Erro ao publicar resposta editada.');
    } finally {
      setIsSavingDraft(false);
    }
  };

  const handleApproveAllHighConfidence = async () => {
    try {
      const resFetch = await apiFetch('/api/admin/seed-agents/drafts/process-all', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ minConfidence: settings.confidenceThreshold }),
      });
      const res = await parseResponse<{ message?: string; count?: number }>(resFetch);
      showToast(res?.message || `${res?.count || 0} respostas publicadas!`);
      fetchData();
    } catch (e) {
      showToast('Erro ao aprovar respostas em lote.');
    }
  };

  const handleCopySql = () => {
    navigator.clipboard.writeText(supabaseSqlScript);
    setCopiedSql(true);
    showToast('Código SQL copiado para a área de transferência!');
    setTimeout(() => setCopiedSql(false), 3000);
  };

  const pendingDrafts = drafts.filter((d) => d.status === 'pending');

  return (
    <div className="space-y-6 max-w-6xl mx-auto">
      {/* HEADER */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-gray-200 pb-4">
        <div>
          <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
            <Bot className="w-6 h-6 text-indigo-600" />
            <span>Perfis Seed & Agentes Comunitários 🤖</span>
          </h1>
          <p className="text-xs text-gray-500 mt-1">
            Geração de conteúdo inteligente com Mistral AI (2 posts/dia Comunidade e Mundo, 1/dia Mercado) e respostas automáticas por confiança.
          </p>
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          <button
            onClick={() => setShowSqlModal(true)}
            className="flex items-center gap-1.5 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 text-xs font-bold px-3.5 py-2 rounded-xl border border-indigo-200 transition-colors shadow-xs cursor-pointer"
          >
            <Database className="w-3.5 h-3.5" />
            <span>Ver SQL do Supabase</span>
          </button>

          <button
            onClick={fetchData}
            className="flex items-center gap-1.5 bg-white hover:bg-gray-50 text-gray-700 text-xs font-bold px-3.5 py-2 rounded-xl border border-gray-200 transition-colors shadow-xs cursor-pointer"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Atualizar</span>
          </button>
        </div>
      </div>

      {/* MISTRAL API KEY DIAGNOSTIC CARD */}
      <div className="bg-gradient-to-r from-purple-50 via-indigo-50 to-white rounded-2xl border border-indigo-100 p-5 shadow-xs">
        <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-indigo-600 flex items-center justify-center text-white shrink-0 shadow-sm">
              <Zap className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-sm font-bold text-gray-900">Diagnóstico da Chave Mistral AI (MISTRAL_API_KEY)</h3>
              <p className="text-xs text-gray-600">
                Verifique em tempo real se a chave configurada na Vercel está ativa e a responder a chamadas da API.
              </p>
            </div>
          </div>
          <button
            onClick={handleTestMistralKey}
            disabled={testingMistral}
            className="flex items-center gap-2 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold px-4 py-2.5 rounded-xl transition-all shadow-sm cursor-pointer disabled:opacity-50 shrink-0"
          >
            {testingMistral ? (
              <>
                <RefreshCw className="w-4 h-4 animate-spin" />
                <span>Testando Conexão...</span>
              </>
            ) : (
              <>
                <Sparkles className="w-4 h-4" />
                <span>Testar Chave Mistral Agora</span>
              </>
            )}
          </button>
        </div>

        {mistralTestResult && (
          <div className={`mt-4 p-3.5 rounded-xl border text-xs flex items-start gap-3 ${
            mistralTestResult.success ? 'bg-emerald-50 border-emerald-200 text-emerald-900' : 'bg-red-50 border-red-200 text-red-900'
          }`}>
            {mistralTestResult.success ? (
              <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
            ) : (
              <AlertCircle className="w-5 h-5 text-red-600 shrink-0 mt-0.5" />
            )}
            <div className="space-y-1 flex-1">
              <p className="font-bold">
                {mistralTestResult.success ? 'Conexão Bem-Sucedida com a Mistral AI!' : 'Falha na Conexão com a Mistral AI'}
              </p>
              <p>{mistralTestResult.message}</p>
              {mistralTestResult.durationMs && (
                <p className="text-[11px] opacity-75">Tempo de resposta: {mistralTestResult.durationMs}ms</p>
              )}
              {mistralTestResult.response && (
                <p className="font-mono bg-white/60 p-1.5 rounded border border-emerald-200/50 mt-1">
                  Resposta do Modelo: "{mistralTestResult.response}"
                </p>
              )}
            </div>
          </div>
        )}
      </div>

      {/* 3 AGENT PROFILE CARDS */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        {agents.map((agent) => {
          const isCarlos = agent.category === 'comunidade' || agent.fullName.includes('Carlos');
          const isMarta = agent.category === 'mundo' || agent.fullName.includes('Marta');
          const isJoao = agent.category === 'mercado' || agent.fullName.includes('João');

          return (
            <div
              key={agent.id}
              className={`bg-white rounded-2xl shadow-sm border p-5 flex flex-col justify-between transition-all hover:shadow-md ${
                isCarlos
                  ? 'border-amber-200/80 bg-gradient-to-b from-amber-50/20 to-white'
                  : isMarta
                  ? 'border-indigo-200/80 bg-gradient-to-b from-indigo-50/20 to-white'
                  : 'border-emerald-200/80 bg-gradient-to-b from-emerald-50/20 to-white'
              }`}
            >
              <div>
                <div className="flex items-start justify-between gap-3 mb-3">
                  <div className="flex items-center gap-3">
                    <img
                      src={agent.avatar}
                      alt={agent.fullName}
                      className="w-13 h-13 rounded-full object-cover border-2 border-white shadow-md ring-2 ring-indigo-500/20"
                    />
                    <div>
                      <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-1">
                        {agent.fullName}
                      </h3>
                      <div className="flex items-center gap-1.5 mt-0.5">
                        <span
                          className={`text-[9px] font-extrabold uppercase px-2 py-0.5 rounded-full ${
                            isCarlos
                              ? 'bg-amber-100 text-amber-800 border border-amber-200'
                              : isMarta
                              ? 'bg-indigo-100 text-indigo-800 border border-indigo-200'
                              : 'bg-emerald-100 text-emerald-800 border border-emerald-200'
                          }`}
                        >
                          {agent.category.toUpperCase()}
                        </span>
                        <span className="text-[10px] text-gray-500 font-medium">Equipa Konexão</span>
                      </div>
                    </div>
                  </div>

                  <span className="inline-flex items-center gap-1 text-[10px] font-bold bg-green-50 text-green-700 px-2 py-0.5 rounded-full border border-green-200">
                    🟢 Ativo
                  </span>
                </div>

                <p className="text-xs text-gray-600 mb-4 leading-relaxed line-clamp-3">
                  {agent.biography}
                </p>

                {/* STATS */}
                <div className="grid grid-cols-3 gap-2 bg-gray-50 rounded-xl p-2.5 mb-4 border border-gray-100 text-center">
                  <div>
                    <span className="text-[10px] font-bold text-gray-400 uppercase block">Posts</span>
                    <span className="font-black text-gray-900 text-sm">{agent.postsCount || 0}</span>
                  </div>
                  <div>
                    <span className="text-[10px] font-bold text-gray-400 uppercase block">Respostas</span>
                    <span className="font-black text-gray-900 text-sm">{agent.commentsCount || 0}</span>
                  </div>
                  <div>
                    <span className="text-[10px] font-bold text-gray-400 uppercase block">Rascunhos</span>
                    <span className={`font-black text-sm ${(agent.pendingRepliesCount || 0) > 0 ? 'text-amber-600' : 'text-gray-900'}`}>
                      {agent.pendingRepliesCount || 0}
                    </span>
                  </div>
                </div>

                {/* THEMATIC FOCUS */}
                <div className="space-y-1 mb-4 text-[11px]">
                  <span className="font-bold text-gray-700 block">Foco de Conteúdo Universal:</span>
                  {isCarlos && (
                    <p className="text-gray-600 italic">
                      "Humor do cotidiano comunitário (foco principal em humor saudável), alertas cívicos e espírito de união entre vizinhos."
                    </p>
                  )}
                  {isMarta && (
                    <p className="text-gray-600 italic">
                      "Psicologia de relacionamentos, autores consagrados mundiais (Kahneman, Carnegie, Frankl) e perguntas provocativas para debates."
                    </p>
                  )}
                  {isJoao && (
                    <p className="text-gray-600 italic">
                      "Dicas de vendas práticas, gatilhos de confiança, prova social, precificação e fortalecimento do comércio de proximidade."
                    </p>
                  )}
                </div>
              </div>

              {/* ACTIONS */}
              <div className="space-y-2">
                <button
                  type="button"
                  id={`btn-generate-post-${agent.id}`}
                  onClick={() => handleGeneratePostForAgent(agent)}
                  disabled={generatingAgentId === agent.id}
                  className="w-full py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white font-bold text-xs rounded-xl shadow-sm flex items-center justify-center gap-1.5 transition-all cursor-pointer active:scale-98 disabled:opacity-60 disabled:cursor-not-allowed"
                >
                  {generatingAgentId === agent.id ? (
                    <>
                      <Loader2 className="w-3.5 h-3.5 animate-spin text-white" />
                      <span>A gerar com Mistral AI...</span>
                    </>
                  ) : (
                    <>
                      <Sparkles className="w-3.5 h-3.5 text-amber-300" />
                      <span>Gerar Publicação com Mistral</span>
                    </>
                  )}
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setGeneratingForAgent(agent);
                    setCustomTopic('');
                    setCustomCategory(agent.category === 'comunidade' ? 'humor' : agent.category);
                  }}
                  className="w-full py-1.5 bg-gray-50 hover:bg-gray-100 text-gray-600 font-semibold text-[11px] rounded-lg border border-gray-200 flex items-center justify-center gap-1 transition-colors cursor-pointer"
                >
                  <span>✏️ Personalizar Tema / Tópico...</span>
                </button>
              </div>
            </div>
          );
        })}
      </div>

      {/* AUTOPILOT & AUTO-REPLY SETTINGS */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-6">
        <div className="flex items-center justify-between border-b border-gray-100 pb-3">
          <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2">
            <SlidersHorizontal className="w-4 h-4 text-indigo-600" />
            <span>Configuração do Piloto Automático & Limiar de Confiança da IA</span>
          </h3>

          <button
            onClick={handleSaveSettings}
            disabled={savingSettings}
            className="flex items-center gap-1.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold px-4 py-2 rounded-xl shadow-xs transition-colors cursor-pointer"
          >
            <Check className="w-3.5 h-3.5" />
            <span>{savingSettings ? 'A guardar...' : 'Guardar Configurações'}</span>
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {/* LEFT: TOGGLES */}
          <div className="space-y-4">
            <div className="flex items-center justify-between p-3.5 bg-gray-50 rounded-xl border border-gray-100">
              <div>
                <span className="text-xs font-bold text-gray-900 block">Automação de Publicações Diárias (Apenas Fotos)</span>
                <span className="text-[11px] text-gray-500">
                  Gera posts automaticamente para Carlos (3x - foco em Humor), Marta (3x - Mundo) e João (2x - Mercado) com até 4 fotos por post e marca d'água oficial.
                </span>
              </div>
              <input
                type="checkbox"
                checked={settings.autoPostEnabled}
                onChange={(e) => setSettings({ ...settings, autoPostEnabled: e.target.checked })}
                className="w-5 h-5 accent-indigo-600 rounded cursor-pointer"
              />
            </div>

            <div className="flex items-center justify-between p-3.5 bg-gray-50 rounded-xl border border-gray-100">
              <div>
                <span className="text-xs font-bold text-gray-900 block">Respostas Automáticas a Comentários</span>
                <span className="text-[11px] text-gray-500">
                  Responde a comentários nos posts seed quando a confiança for superior ao limiar configurado.
                </span>
              </div>
              <input
                type="checkbox"
                checked={settings.autoReplyEnabled}
                onChange={(e) => setSettings({ ...settings, autoReplyEnabled: e.target.checked })}
                className="w-5 h-5 accent-indigo-600 rounded cursor-pointer"
              />
            </div>
          </div>

          {/* RIGHT: CONFIDENCE THRESHOLD SLIDER */}
          <div className="p-4 bg-gray-50 rounded-xl border border-gray-100 space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold text-gray-900">Limiar de Confiança para Auto-Resposta</span>
              <span className="text-xs font-black text-indigo-600 bg-indigo-50 px-2 py-0.5 rounded-full border border-indigo-200">
                {settings.confidenceThreshold}%
              </span>
            </div>

            <input
              type="range"
              min="50"
              max="99"
              value={settings.confidenceThreshold}
              onChange={(e) => setSettings({ ...settings, confidenceThreshold: Number(e.target.value) })}
              className="w-full accent-indigo-600 cursor-pointer"
            />

            <div className="flex justify-between text-[10px] text-gray-400 font-semibold">
              <span>50% (Mais permissivo)</span>
              <span>80% (Recomendado)</span>
              <span>99% (Super rigoroso)</span>
            </div>

            <p className="text-[11px] text-gray-600 leading-relaxed bg-white p-2.5 rounded-lg border border-gray-200/70">
              💡 <strong>Regra:</strong> Comentários com pontuação <strong>≥ {settings.confidenceThreshold}%</strong> são respondidos e publicados de imediato. Abaixo desse valor, são salvos na fila de rascunhos para a sua aprovação manual.
            </p>
          </div>
        </div>
      </div>

      {/* PENDING COMMENT REPLIES DRAFTS QUEUE */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-gray-100 pb-3">
          <div>
            <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2">
              <MessageSquare className="w-4 h-4 text-indigo-600" />
              <span>Fila de Rascunhos de Respostas ({pendingDrafts.length} pendentes)</span>
            </h3>
            <p className="text-xs text-gray-500 mt-0.5">
              Respostas avaliadas com menor confiança ou geradas em modo de revisão manual.
            </p>
          </div>

          {pendingDrafts.length > 0 && (
            <button
              onClick={handleApproveAllHighConfidence}
              className="flex items-center gap-1.5 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 text-xs font-bold px-3 py-1.5 rounded-xl border border-indigo-200 transition-colors cursor-pointer"
            >
              <Zap className="w-3.5 h-3.5 text-amber-500" />
              <span>Aprovar Todos (≥{settings.confidenceThreshold}%)</span>
            </button>
          )}
        </div>

        {pendingDrafts.length === 0 ? (
          <div className="text-center py-10 space-y-2">
            <CheckCircle2 className="w-8 h-8 text-emerald-500 mx-auto" />
            <p className="text-xs font-bold text-gray-700">Tudo limpo! Não há rascunhos pendentes de aprovação.</p>
            <p className="text-[11px] text-gray-400">
              Quando os utilizadores comentarem nas publicações dos agentes, as respostas abaixo do limiar aparecerão aqui.
            </p>
          </div>
        ) : (
          <div className="space-y-3 max-h-[500px] overflow-y-auto pr-1">
            {pendingDrafts.map((draft) => (
              <div
                key={draft.id}
                className="bg-gray-50 rounded-2xl p-4 border border-gray-100 space-y-3 transition-colors hover:border-gray-200"
              >
                {/* POST & USER CONTEXT */}
                <div className="flex items-start justify-between gap-3 text-xs">
                  <div>
                    <span className="text-[10px] font-bold text-gray-400 uppercase tracking-wider block">
                      Post: {draft.postTitle || 'Publicação do Feed'} ({draft.postType})
                    </span>
                    <div className="flex items-center gap-2 mt-1">
                      <span className="font-bold text-gray-800">{draft.userCommentAuthor} comentou:</span>
                    </div>
                    <p className="text-gray-700 italic mt-0.5 bg-white p-2 rounded-lg border border-gray-200/60">
                      "{draft.userCommentText}"
                    </p>
                  </div>

                  <div className="text-right shrink-0">
                    <span
                      className={`text-[10px] font-extrabold px-2 py-0.5 rounded-full border ${
                        draft.confidenceScore >= 80
                          ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                          : draft.confidenceScore >= 60
                          ? 'bg-amber-50 text-amber-700 border-amber-200'
                          : 'bg-rose-50 text-rose-700 border-rose-200'
                      }`}
                    >
                      {draft.confidenceScore}% Confiança
                    </span>
                  </div>
                </div>

                {/* SUGGESTED REPLY */}
                <div className="bg-indigo-50/60 p-3 rounded-xl border border-indigo-100 space-y-1">
                  <div className="flex items-center gap-2">
                    <img
                      src={draft.agentAvatar}
                      alt={draft.agentName}
                      className="w-5 h-5 rounded-full object-cover border border-indigo-200"
                    />
                    <span className="text-[11px] font-bold text-indigo-950">
                      Resposta sugerida por {draft.agentName}:
                    </span>
                  </div>
                  <p className="text-xs text-indigo-900 font-medium leading-relaxed pl-7">
                    {draft.suggestedReply}
                  </p>
                </div>

                {/* BUTTONS */}
                <div className="flex items-center justify-end gap-2 pt-1">
                  <button
                    onClick={() => handleRejectDraft(draft.id)}
                    className="flex items-center gap-1 bg-white hover:bg-rose-50 text-rose-600 text-xs font-bold px-3 py-1.5 rounded-xl border border-rose-200 transition-colors cursor-pointer"
                  >
                    <XCircle className="w-3.5 h-3.5" />
                    <span>Descartar</span>
                  </button>

                  <button
                    onClick={() => {
                      setEditingDraft(draft);
                      setDraftReplyText(draft.suggestedReply);
                    }}
                    className="flex items-center gap-1 bg-white hover:bg-gray-100 text-gray-700 text-xs font-bold px-3 py-1.5 rounded-xl border border-gray-200 transition-colors cursor-pointer"
                  >
                    <Edit3 className="w-3.5 h-3.5" />
                    <span>Editar</span>
                  </button>

                  <button
                    onClick={() => handleApproveDraft(draft.id)}
                    className="flex items-center gap-1 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold px-3.5 py-1.5 rounded-xl shadow-xs transition-colors cursor-pointer"
                  >
                    <CheckCircle2 className="w-3.5 h-3.5 text-emerald-300" />
                    <span>Aprovar & Publicar</span>
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* GENERATE POST MODAL */}
      {generatingForAgent && (
        <div className="fixed inset-0 bg-gray-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-in fade-in">
          <div className="bg-white border border-gray-100 w-full max-w-lg rounded-3xl p-6 space-y-4 shadow-2xl">
            <div className="flex items-center justify-between border-b border-gray-100 pb-3">
              <div className="flex items-center gap-3">
                <img
                  src={generatingForAgent.avatar}
                  alt={generatingForAgent.fullName}
                  className="w-10 h-10 rounded-full object-cover border"
                />
                <div>
                  <h3 className="font-extrabold text-gray-900 text-base">
                    Criar Publicação com {generatingForAgent.fullName}
                  </h3>
                  <span className="text-[10px] font-bold text-indigo-600 uppercase">
                    Categoria: {generatingForAgent.category}
                  </span>
                </div>
              </div>
              <button
                onClick={() => setGeneratingForAgent(null)}
                className="p-1 text-gray-400 hover:text-gray-600 cursor-pointer"
              >
                ✕
              </button>
            </div>

            {generatingForAgent.category === 'comunidade' && (
              <div className="space-y-1.5">
                <label className="text-xs font-bold text-gray-700">Subcategoria da Comunidade</label>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setCustomCategory('humor')}
                    className={`py-2 px-3 rounded-xl border text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer ${
                      customCategory === 'humor'
                        ? 'bg-amber-500 text-white border-amber-500'
                        : 'bg-gray-50 text-gray-700 border-gray-200'
                    }`}
                  >
                    😂 Humor do Cotidiano
                  </button>
                  <button
                    type="button"
                    onClick={() => setCustomCategory('alerta')}
                    className={`py-2 px-3 rounded-xl border text-xs font-bold flex items-center justify-center gap-1.5 cursor-pointer ${
                      customCategory === 'alerta'
                        ? 'bg-indigo-600 text-white border-indigo-600'
                        : 'bg-gray-50 text-gray-700 border-gray-200'
                    }`}
                  >
                    📢 Alerta Cívico / Bairro
                  </button>
                </div>
              </div>
            )}

            <div className="space-y-1.5">
              <label className="text-xs font-bold text-gray-700">
                Tópico ou Ideia Específica (Opcional)
              </label>
              <textarea
                value={customTopic}
                onChange={(e) => setCustomTopic(e.target.value)}
                placeholder={
                  generatingForAgent.category === 'comunidade'
                    ? 'Ex: Situação engraçada nos táxis ou aviso sobre saneamento na Maianga...'
                    : generatingForAgent.category === 'mundo'
                    ? 'Ex: Como aplicar o princípio de Dale Carnegie em conversas de casal...'
                    : 'Ex: 3 gatilhos mentais para aumentar vendas de roupas na praça...'
                }
                rows={3}
                className="w-full bg-white border border-gray-200 rounded-xl p-3 text-xs text-gray-900 placeholder-gray-400 focus:outline-none focus:border-indigo-500 shadow-xs"
              />
              <span className="text-[10px] text-gray-400 block">
                Se deixar em branco, a IA escolherá automaticamente um tema de alto valor e engajamento.
              </span>
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                onClick={() => setGeneratingForAgent(null)}
                className="px-4 py-2.5 bg-gray-100 hover:bg-gray-200 text-gray-700 text-xs font-bold rounded-xl cursor-pointer"
              >
                Cancelar
              </button>
              <button
                onClick={handleGeneratePost}
                disabled={isGeneratingPost}
                className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-xl shadow-md flex items-center gap-2 cursor-pointer disabled:opacity-50"
              >
                <Sparkles className="w-3.5 h-3.5 text-amber-300" />
                <span>{isGeneratingPost ? 'A gerar com Mistral AI...' : 'Gerar & Publicar'}</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* EDIT DRAFT MODAL */}
      {editingDraft && (
        <div className="fixed inset-0 bg-gray-900/50 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-in fade-in">
          <div className="bg-white border border-gray-100 w-full max-w-lg rounded-3xl p-6 space-y-4 shadow-2xl">
            <div className="flex items-center justify-between border-b border-gray-100 pb-3">
              <h3 className="font-extrabold text-gray-900 text-base flex items-center gap-2">
                <Edit3 className="w-4 h-4 text-indigo-600" />
                <span>Editar Resposta do Agente ({editingDraft.agentName})</span>
              </h3>
              <button
                onClick={() => setEditingDraft(null)}
                className="p-1 text-gray-400 hover:text-gray-600 cursor-pointer"
              >
                ✕
              </button>
            </div>

            <div className="bg-gray-50 p-3 rounded-xl border border-gray-100 space-y-1 text-xs">
              <span className="text-[10px] font-bold text-gray-400 uppercase">
                Comentário de {editingDraft.userCommentAuthor}
              </span>
              <p className="text-gray-800 italic">"{editingDraft.userCommentText}"</p>
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-bold text-gray-700">Texto da Resposta</label>
              <textarea
                value={draftReplyText}
                onChange={(e) => setDraftReplyText(e.target.value)}
                rows={4}
                className="w-full bg-white border border-gray-200 rounded-xl p-3 text-xs text-gray-900 placeholder-gray-400 focus:outline-none focus:border-indigo-500 shadow-xs"
              />
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                onClick={() => setEditingDraft(null)}
                className="px-4 py-2.5 bg-gray-100 hover:bg-gray-200 text-gray-700 text-xs font-bold rounded-xl cursor-pointer"
              >
                Cancelar
              </button>
              <button
                onClick={handleSaveAndPublishEditedDraft}
                disabled={isSavingDraft}
                className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-xl shadow-md flex items-center gap-2 cursor-pointer"
              >
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>{isSavingDraft ? 'A publicar...' : 'Guardar & Publicar no Feed'}</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* SQL SCRIPT MODAL */}
      {showSqlModal && (
        <div className="fixed inset-0 bg-gray-900/60 backdrop-blur-xs flex items-center justify-center p-4 z-50 animate-in fade-in">
          <div className="bg-white border border-gray-100 w-full max-w-2xl rounded-3xl p-6 space-y-4 shadow-2xl flex flex-col max-h-[85vh]">
            <div className="flex items-center justify-between border-b border-gray-100 pb-3">
              <div className="flex items-center gap-2">
                <Database className="w-5 h-5 text-indigo-600" />
                <h3 className="font-extrabold text-gray-900 text-base">
                  Script SQL para Supabase (Perfis Seed & Agentes)
                </h3>
              </div>
              <button
                onClick={() => setShowSqlModal(false)}
                className="p-1 text-gray-400 hover:text-gray-600 cursor-pointer"
              >
                ✕
              </button>
            </div>

            <p className="text-xs text-gray-500 leading-relaxed">
              Copie o código SQL abaixo e execute no <strong>SQL Editor</strong> do seu painel Supabase para criar as colunas de suporte aos perfis seed e criar os registos dos 3 agentes.
            </p>

            <div className="relative flex-1 min-h-[300px] overflow-hidden rounded-xl border border-gray-800 bg-gray-950 p-4">
              <pre className="text-[11px] font-mono text-emerald-400 overflow-x-auto h-full pr-12 leading-relaxed">
                {supabaseSqlScript}
              </pre>

              <button
                onClick={handleCopySql}
                className="absolute top-3 right-3 p-2 rounded-xl bg-gray-800 hover:bg-gray-700 text-white text-xs font-bold flex items-center gap-1.5 shadow-md border border-gray-700 cursor-pointer"
                title="Copiar SQL"
              >
                {copiedSql ? <Check className="w-4 h-4 text-emerald-400" /> : <Copy className="w-4 h-4 text-gray-200" />}
                <span>{copiedSql ? 'Copiado!' : 'Copiar'}</span>
              </button>
            </div>

            <div className="flex justify-between items-center pt-2">
              <span className="text-[11px] text-gray-400 font-semibold">
                Compatível com PostgreSQL 14+ e Supabase.
              </span>
              <button
                onClick={() => setShowSqlModal(false)}
                className="px-5 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-xl shadow-xs cursor-pointer"
              >
                Fechar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
