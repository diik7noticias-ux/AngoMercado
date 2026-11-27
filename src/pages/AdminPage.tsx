import React, { useState, useEffect } from 'react';
import {
  BarChart3,
  Users,
  FileText,
  Lightbulb,
  AlertTriangle,
  Bot,
  Settings,
  LogOut,
  Search,
  CheckCircle2,
  XCircle,
  Shield,
  ShieldCheck,
  Award,
  Pin,
  Trash2,
  Send,
  RefreshCw,
  Eye,
  Sliders,
  Bell,
  AlertCircle,
  TrendingUp,
  MessageSquare,
  Activity,
  UserCheck,
  UserX,
  Sparkles,
  ChevronRight,
  Menu,
  X,
  Loader2,
  HardDrive,
  Database,
  Clock,
  Archive,
  Heart,
  Smile,
  HelpCircle,
  Scale
} from 'lucide-react';
import { User, AdminStats, AgentActivity, AgentConfig } from '../types';
import { apiFetch } from '../utils/api';
import { SeedAgentsManagement } from '../components/admin/SeedAgentsManagement';

interface AdminPageProps {
  currentUser: User | null;
  onBackToHome: () => void;
}

type AdminSection =
  | 'overview'
  | 'wellbeing'
  | 'seed_agents'
  | 'users'
  | 'posts'
  | 'suggestions'
  | 'reports'
  | 'agent_activity'
  | 'agent_settings'
  | 'promotions'
  | 'storage_cleanup'
  | 'compression';

export const AdminPage: React.FC<AdminPageProps> = ({ currentUser, onBackToHome }) => {
  const [activeSection, setActiveSection] = useState<AdminSection>('overview');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  // Storage & Cleanup state
  const [cleanupStats, setCleanupStats] = useState<any | null>(null);
  const [loadingCleanupStats, setLoadingCleanupStats] = useState(false);
  const [triggeringPostCleanup, setTriggeringPostCleanup] = useState(false);
  const [triggeringMessageCleanup, setTriggeringMessageCleanup] = useState(false);

  // Compression & Metrics state
  const [compressionStats, setCompressionStats] = useState<any | null>(null);
  const [loadingCompression, setLoadingCompression] = useState(false);

  // Stats state
  const [stats, setStats] = useState<AdminStats | null>(null);
  const [loadingStats, setLoadingStats] = useState(true);

  // Users state
  const [users, setUsers] = useState<any[]>([]);
  const [loadingUsers, setLoadingUsers] = useState(false);
  const [userStatusFilter, setUserStatusFilter] = useState<'all' | 'active' | 'suspended'>('all');
  const [userBadgeFilter, setUserBadgeFilter] = useState<'all' | 'with_badge' | 'no_badge'>('all');
  const [userSearch, setUserSearch] = useState('');
  const [selectedUserIds, setSelectedUserIds] = useState<string[]>([]);
  const [inspectUserActivity, setInspectUserActivity] = useState<any | null>(null);

  // Posts state
  const [posts, setPosts] = useState<any[]>([]);
  const [loadingPosts, setLoadingPosts] = useState(false);
  const [postTypeFilter, setPostTypeFilter] = useState<string>('all');
  const [postSearch, setPostSearch] = useState('');

  // Suggestions state
  const [suggestions, setSuggestions] = useState<any[]>([]);
  const [loadingSuggestions, setLoadingSuggestions] = useState(false);
  const [suggestionCategoryFilter, setSuggestionCategoryFilter] = useState<string>('all');
  const [respondingSuggestion, setRespondingSuggestion] = useState<any | null>(null);
  const [responseText, setResponseText] = useState('');

  // Reports state
  const [reports, setReports] = useState<any[]>([]);
  const [loadingReports, setLoadingReports] = useState(false);

  // Agent activity state
  const [activities, setActivities] = useState<AgentActivity[]>([]);
  const [loadingActivities, setLoadingActivities] = useState(false);

  // Agent config state
  const [agentConfig, setAgentConfig] = useState<AgentConfig>({
    level1Threshold: 90,
    level2Threshold: 98,
    emergencyStop: false,
    intervalMinutes: 15,
  });
  const [loadingConfig, setLoadingConfig] = useState(false);
  const [triggeringAI, setTriggeringAI] = useState(false);
  const [checkingAnomalies, setCheckingAnomalies] = useState(false);

  // Broadcast Notification Modal
  const [notifyModalOpen, setNotifyModalOpen] = useState(false);
  const [notifyMessage, setNotifyMessage] = useState('');
  const [sendingNotify, setSendingNotify] = useState(false);

  // Feedback Toast
  const [toast, setToast] = useState<string | null>(null);

  const [healthCheck, setHealthCheck] = useState<{
    storageUsedPercent: number;
    currentState: 'Normal' | 'Alerta' | 'Crítico' | 'Emergência';
    actionsTaken: any[];
    lastCheckTime?: string;
  } | null>(null);
  const [loadingHealth, setLoadingHealth] = useState(false);
  const [phaseInfo, setPhaseInfo] = useState<any>(null);
  const [promotionsList, setPromotionsList] = useState<any[]>([]);
  const [loadingPhase, setLoadingPhase] = useState(false);
  const [triggeringPromotion, setTriggeringPromotion] = useState(false);

  // Wellbeing & Emotional Categories state
  const [wellbeingMetrics, setWellbeingMetrics] = useState<any | null>(null);
  const [loadingWellbeing, setLoadingWellbeing] = useState(false);

  const fetchWellbeingMetrics = async () => {
    setLoadingWellbeing(true);
    try {
      const res = await apiFetch('/api/admin/wellbeing/metrics');
      if (res.ok) {
        const data = await res.json();
        setWellbeingMetrics(data);
      }
    } catch (err) {
      console.error('Erro ao obter métricas de bem-estar:', err);
    } finally {
      setLoadingWellbeing(false);
    }
  };

  const fetchPhaseData = async () => {
    setLoadingPhase(true);
    try {
      const [phaseRes, listRes] = await Promise.all([
        apiFetch('/api/admin/phase'),
        apiFetch('/api/admin/ia-actions')
      ]);
      if (phaseRes.ok) setPhaseInfo(await phaseRes.json());
      if (listRes.ok) setPromotionsList(await listRes.json());
    } catch (err) {
      console.error(err);
    } finally {
      setLoadingPhase(false);
    }
  };

  const handleTriggerPromotions = async () => {
    if (!window.confirm('Deseja forçar a execução da atribuição automática agora?')) return;
    setTriggeringPromotion(true);
    try {
      const res = await apiFetch('/api/admin/promote-users', { method: 'POST' });
      if (res.ok) {
        alert('Promoções executadas com sucesso!');
        fetchPhaseData();
      } else {
        alert('Erro ao executar promoções.');
      }
    } catch (err) {
      console.error(err);
    } finally {
      setTriggeringPromotion(false);
    }
  };

  const handleSetPhase = async (newPhase: number) => {
    if (!window.confirm(`Deseja alterar manualmente a plataforma para a Fase ${newPhase}?`)) return;
    setLoadingPhase(true);
    try {
      const res = await apiFetch('/api/admin/phase', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ phase: newPhase })
      });
      if (res.ok) fetchPhaseData();
    } catch (err) {
      console.error(err);
    } finally {
      setLoadingPhase(false);
    }
  };

  const fetchHealthCheck = async () => {
    setLoadingHealth(true);
    try {
      const res = await fetch('/api/admin/health-check');
      if (res.ok) {
        const data = await res.json();
        setHealthCheck(data);
      }
    } catch (err) {
      console.error('Erro ao buscar health-check:', err);
    } finally {
      setLoadingHealth(false);
    }
  };

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3500);
  };

  // Load health check on mount and on a regular interval
  useEffect(() => {
    fetchHealthCheck();
    const interval = setInterval(fetchHealthCheck, 30000);
    return () => clearInterval(interval);
  }, []);

  // Load section data
  useEffect(() => {
    if (activeSection === 'overview') fetchStats();
    if (activeSection === 'users') fetchUsers();
    if (activeSection === 'posts') fetchPosts();
    if (activeSection === 'suggestions') fetchSuggestions();
    if (activeSection === 'reports') fetchReports();
    if (activeSection === 'agent_activity') fetchActivities();
    if (activeSection === 'agent_settings') fetchConfig();
    if (activeSection === 'storage_cleanup') fetchCleanupStats();
    if (activeSection === 'compression') fetchCompressionStats();
    if (activeSection === 'promotions') fetchPhaseData();
    if (activeSection === 'wellbeing') fetchWellbeingMetrics();
  }, [
    activeSection,
    userStatusFilter,
    userBadgeFilter,
    userSearch,
    postTypeFilter,
    postSearch
  ]);

  const fetchCompressionStats = async () => {
    setLoadingCompression(true);
    try {
      const res = await fetch('/api/admin/compression-stats');
      if (res.ok) {
        const data = await res.json();
        setCompressionStats(data);
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoadingCompression(false);
    }
  };

  const fetchCleanupStats = async () => {
    setLoadingCleanupStats(true);
    try {
      const [statsRes, healthRes] = await Promise.all([
        fetch('/api/admin/storage-cleanup/stats'),
        fetch('/api/admin/health-check')
      ]);

      if (statsRes.ok) {
        const data = await statsRes.json();
        setCleanupStats(data);
      }
      if (healthRes.ok) {
        const data = await healthRes.json();
        setHealthCheck(data);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingCleanupStats(false);
    }
  };

  const handleTriggerPostsCleanup = async () => {
    if (!window.confirm('Tem a certeza de que deseja executar manualmente a limpeza de publicações expiradas (>72h)?')) return;
    setTriggeringPostCleanup(true);
    try {
      const res = await fetch('/api/admin/storage-cleanup/trigger-posts', { method: 'POST' });
      const data = await res.json();
      if (res.ok) {
        showToast(data.message || 'Limpeza de posts concluída!');
        fetchCleanupStats();
      } else {
        showToast(data.error || 'Erro na limpeza de posts');
      }
    } catch (e) {
      showToast('Erro ao ligar ao servidor');
    } finally {
      setTriggeringPostCleanup(false);
    }
  };

  const handleTriggerMessagesCleanup = async () => {
    if (!window.confirm('Tem a certeza de que deseja executar a limpeza de ficheiros de mensagens com mais de 15 dias? Os textos das conversas serão preservados.')) return;
    setTriggeringMessageCleanup(true);
    try {
      const res = await fetch('/api/admin/storage-cleanup/trigger-messages', { method: 'POST' });
      const data = await res.json();
      if (res.ok) {
        showToast(data.message || 'Limpeza de ficheiros de mensagens concluída!');
        fetchCleanupStats();
      } else {
        showToast(data.error || 'Erro na limpeza de ficheiros');
      }
    } catch (e) {
      showToast('Erro ao ligar ao servidor');
    } finally {
      setTriggeringMessageCleanup(false);
    }
  };

  const fetchStats = async () => {
    setLoadingStats(true);
    try {
      const res = await fetch('/api/admin/stats');
      if (res.ok) {
        const data = await res.json();
        setStats(data);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingStats(false);
    }
  };

  const fetchUsers = async () => {
    setLoadingUsers(true);
    try {
      const params = new URLSearchParams({
        status: userStatusFilter,
        badge: userBadgeFilter,
        search: userSearch,
      });
      const res = await fetch(`/api/admin/users?${params.toString()}`);
      if (res.ok) {
        const data = await res.json();
        setUsers(data);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingUsers(false);
    }
  };

  const fetchPosts = async () => {
    setLoadingPosts(true);
    try {
      const params = new URLSearchParams({
        type: postTypeFilter,
        search: postSearch,
      });
      const res = await fetch(`/api/admin/posts?${params.toString()}`);
      if (res.ok) {
        const data = await res.json();
        setPosts(data);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingPosts(false);
    }
  };

  const fetchSuggestions = async () => {
    setLoadingSuggestions(true);
    try {
      const res = await fetch('/api/admin/suggestions');
      if (res.ok) {
        const data = await res.json();
        setSuggestions(data);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingSuggestions(false);
    }
  };

  const fetchReports = async () => {
    setLoadingReports(true);
    try {
      const res = await fetch('/api/admin/reports');
      if (res.ok) {
        const data = await res.json();
        setReports(data);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingReports(false);
    }
  };

  const internalHeaders = {
    'x-internal-key': 'konexao-internal-agent-key-2026'
  };

  const fetchActivities = async () => {
    setLoadingActivities(true);
    try {
      const res = await fetch('/api/admin/agent/activity', { headers: internalHeaders });
      if (res.ok) {
        const data = await res.json();
        setActivities(data);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingActivities(false);
    }
  };

  const fetchConfig = async () => {
    setLoadingConfig(true);
    try {
      const res = await fetch('/api/admin/agent/config', { headers: internalHeaders });
      if (res.ok) {
        const data = await res.json();
        setAgentConfig(data);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingConfig(false);
    }
  };

  // User Actions
  const handleSetBadge = async (userId: string, badge: string | null) => {
    try {
      const res = await fetch(`/api/admin/users/${userId}/badge`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ badge }),
      });
      if (res.ok) {
        showToast(badge ? `Selo de ${badge} concedido com sucesso!` : 'Selo removido com sucesso.');
        fetchUsers();
      }
    } catch (e) {
      showToast('Erro ao atualizar selo');
    }
  };

  const handleToggleSuspendUser = async (userId: string, currentStatus: string) => {
    const nextStatus = currentStatus === 'suspended' ? 'active' : 'suspended';
    try {
      const res = await fetch(`/api/admin/users/${userId}/suspend`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: nextStatus }),
      });
      if (res.ok) {
        showToast(nextStatus === 'suspended' ? 'Utilizador suspenso com sucesso.' : 'Conta de utilizador reativada!');
        fetchUsers();
      }
    } catch (e) {
      showToast('Erro ao alterar estado do utilizador');
    }
  };

  const handleDeleteUser = async (userId: string) => {
    if (!window.confirm('Tem a certeza de que deseja apagar permanentemente este utilizador?')) return;
    try {
      const res = await fetch(`/api/admin/users/${userId}`, { method: 'DELETE' });
      if (res.ok) {
        showToast('Utilizador apagado com sucesso.');
        fetchUsers();
      }
    } catch (e) {
      showToast('Erro ao apagar utilizador');
    }
  };

  const handleInspectActivity = async (userId: string) => {
    try {
      const res = await fetch(`/api/admin/users/${userId}/activity`);
      if (res.ok) {
        const data = await res.json();
        setInspectUserActivity(data);
      }
    } catch (e) {
      showToast('Erro ao carregar atividade do utilizador');
    }
  };

  // Post Actions
  const handleDeletePost = async (postId: string) => {
    if (!window.confirm('Deseja eliminar esta publicação?')) return;
    try {
      const res = await fetch(`/api/admin/posts/${postId}`, { method: 'DELETE' });
      if (res.ok) {
        showToast('Publicação removida com sucesso.');
        fetchPosts();
      }
    } catch (e) {
      showToast('Erro ao remover publicação');
    }
  };

  const handleToggleFeaturePost = async (postId: string, currentFeatured: boolean) => {
    try {
      const res = await fetch(`/api/admin/posts/${postId}/feature`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ featured: !currentFeatured }),
      });
      if (res.ok) {
        showToast(!currentFeatured ? 'Publicação destacada por 24 horas!' : 'Destaque removido.');
        fetchPosts();
      }
    } catch (e) {
      showToast('Erro ao alterar destaque da publicação');
    }
  };

  // Suggestion Response Action
  const handleRespondSuggestion = async () => {
    if (!respondingSuggestion || !responseText.trim()) return;
    try {
      const res = await fetch(`/api/admin/suggestions/${respondingSuggestion.id}/respond`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ responseText }),
      });
      if (res.ok) {
        showToast('Resposta enviada ao utilizador!');
        setRespondingSuggestion(null);
        setResponseText('');
        fetchSuggestions();
      }
    } catch (e) {
      showToast('Erro ao enviar resposta');
    }
  };

  // Report Resolve Action
  const handleResolveReport = async (reportId: string, action: 'archive' | 'remove_content') => {
    try {
      const res = await fetch(`/api/admin/reports/${reportId}/resolve`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ action }),
      });
      if (res.ok) {
        showToast(action === 'remove_content' ? 'Conteúdo removido e denúncia resolvida.' : 'Denúncia arquivada.');
        fetchReports();
      }
    } catch (e) {
      showToast('Erro ao resolver denúncia');
    }
  };

  // Agent Activity Action
  const handleApproveActivity = async (id: string) => {
    try {
      const res = await fetch(`/api/admin/agent/activity/${id}/approve`, { method: 'POST', headers: internalHeaders });
      if (res.ok) {
        showToast('Ação aprovada e executada pelo Agente.');
        fetchActivities();
      }
    } catch (e) {
      showToast('Erro ao aprovar ação');
    }
  };

  const handleRevertActivity = async (id: string) => {
    try {
      const res = await fetch(`/api/admin/agent/activity/${id}/revert`, { method: 'POST', headers: internalHeaders });
      if (res.ok) {
        showToast('Ação revertida com sucesso.');
        fetchActivities();
      }
    } catch (e) {
      showToast('Erro ao reverter ação');
    }
  };

  const handleUpdateActivityStatus = async (id: string, status: 'Investigada' | 'Ignorada' | 'Executada' | 'Revertida') => {
    try {
      const res = await fetch(`/api/admin/agent/activity/${id}/status`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...internalHeaders },
        body: JSON.stringify({ status }),
      });
      if (res.ok) {
        showToast(`Estado da anomalia alterado para ${status}.`);
        fetchActivities();
      }
    } catch (e) {
      showToast('Erro ao atualizar estado');
    }
  };

  const handleCheckAnomalies = async () => {
    setCheckingAnomalies(true);
    try {
      const res = await fetch('/api/admin/agent/anomalies', { method: 'POST', headers: internalHeaders });
      if (res.ok) {
        const data = await res.json();
        showToast(data.message || 'Análise de anomalias concluída!');
        fetchActivities();
      }
    } catch (e) {
      showToast('Erro ao analisar anomalias');
    } finally {
      setCheckingAnomalies(false);
    }
  };

  // Update Agent Config
  const handleSaveConfig = async (newCfg: Partial<AgentConfig>) => {
    try {
      const updated = { ...agentConfig, ...newCfg };
      const res = await fetch('/api/admin/agent/config', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', ...internalHeaders },
        body: JSON.stringify(updated),
      });
      if (res.ok) {
        const data = await res.json();
        setAgentConfig(data);
        showToast('Configurações do Agente atualizadas!');
      }
    } catch (e) {
      showToast('Erro ao guardar configurações');
    }
  };

  // Trigger AI Agent Scan
  const handleTriggerAIScan = async () => {
    setTriggeringAI(true);
    try {
      const res = await fetch('/api/admin/agent/analyze', { method: 'POST', headers: internalHeaders });
      if (res.ok) {
        const data = await res.json();
        showToast(data.message || 'Análise da IA concluída com sucesso!');
        if (activeSection === 'overview') fetchStats();
        if (activeSection === 'agent_activity') fetchActivities();
      }
    } catch (e) {
      showToast('Erro ao disparar análise da IA');
    } finally {
      setTriggeringAI(false);
    }
  };

  // Broadcast Notification
  const handleSendBroadcastNotification = async () => {
    if (!notifyMessage.trim()) return;
    setSendingNotify(true);
    try {
      const targetType = selectedUserIds.length > 0 ? 'specific' : 'all';
      const res = await fetch('/api/admin/notify', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          targetType,
          targetUserIds: selectedUserIds,
          message: notifyMessage,
        }),
      });
      if (res.ok) {
        const data = await res.json();
        showToast(`Notificação enviada para ${data.count} utilizador(es)!`);
        setNotifyModalOpen(false);
        setNotifyMessage('');
        setSelectedUserIds([]);
      }
    } catch (e) {
      showToast('Erro ao enviar notificação');
    } finally {
      setSendingNotify(false);
    }
  };

  const navItems = [
    { id: 'overview', label: 'Visão Geral', icon: BarChart3 },
    { id: 'seed_agents', label: 'Perfis Seed & Bots 🤖', icon: Bot },
    { id: 'wellbeing', label: 'Consumo & Bem-Estar 🧘', icon: Heart },
    { id: 'users', label: 'Gestão de Utilizadores', icon: Users },
    { id: 'posts', label: 'Gestão de Publicações', icon: FileText },
    { id: 'suggestions', label: 'Central de Sugestões', icon: Lightbulb },
    { id: 'reports', label: 'Central de Denúncias', icon: AlertTriangle },
    { id: 'agent_activity', label: 'Atividade do Agente 🤖', icon: Activity },
    { id: 'agent_settings', label: 'Configurações do Agente', icon: Sliders },
    { id: 'storage_cleanup', label: 'Retenção & Storage 💾', icon: HardDrive },
    { id: 'compression', label: 'Compressão & Métricas 📊', icon: TrendingUp },
    { id: 'promotions', label: 'Promoção de Utilizadores 👑', icon: Award },
  ];

  return (
    <div className="min-h-screen bg-gray-50 text-gray-900 flex flex-col font-sans antialiased selection:bg-indigo-500 selection:text-white">
      {/* Toast */}
      {toast && (
        <div className="fixed top-20 right-6 z-50 bg-indigo-600 text-white font-semibold text-xs px-4 py-3 rounded-xl shadow-xl flex items-center gap-2 border border-indigo-400/30 animate-in fade-in slide-in-from-top-3">
          <Sparkles className="w-4 h-4 text-amber-300 shrink-0" />
          <span>{toast}</span>
        </div>
      )}

      {/* TOPBAR - Glassmorphism */}
      <header className="h-16 bg-white/70 backdrop-blur-xl border-b border-gray-100 px-4 md:px-6 flex items-center justify-between sticky top-0 z-40">
        <div className="flex items-center gap-3">
          <button
            onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
            className="md:hidden p-2 rounded-lg text-gray-500 hover:text-gray-900 hover:bg-gray-100"
          >
            {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>
          
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-indigo-600 to-indigo-500 flex items-center justify-center text-white font-black text-lg shadow-md shadow-indigo-600/20">
              K
            </div>
            <div className="hidden sm:block">
              <span className="font-black tracking-tight text-gray-900 text-base leading-none block">Konexão</span>
              <span className="text-[10px] font-bold text-indigo-600 uppercase tracking-widest block">Painel de Controlo</span>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-2 md:gap-4">
          <div className="hidden md:flex items-center gap-2 bg-indigo-50 border border-indigo-100 px-3 py-1.5 rounded-full text-xs font-semibold text-indigo-700">
            <ShieldCheck className="w-4 h-4 text-indigo-600" />
            <span>Super Admin</span>
          </div>

          <button
            onClick={onBackToHome}
            className="flex items-center gap-2 bg-gray-100 hover:bg-gray-200 text-gray-700 hover:text-gray-900 text-xs font-bold px-3.5 py-2 rounded-xl border border-gray-200 transition-all shadow-xs group"
          >
            <LogOut className="w-4 h-4 group-hover:-translate-x-0.5 transition-transform" />
            <span>Sair do Painel</span>
          </button>
        </div>
      </header>

      {/* BODY WRAPPER */}
      <div className="flex-1 flex overflow-hidden">
        {/* LEFT SIDEBAR */}
        <aside
          className={`fixed md:static inset-y-16 left-0 w-64 bg-white border-r border-gray-100 flex flex-col justify-between p-3 z-30 transition-transform duration-200 ${
            mobileMenuOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'
          }`}
        >
          <div className="space-y-1">
            <div className="px-3 py-2 text-[10px] font-bold text-gray-400 uppercase tracking-wider">
              Navegação
            </div>

            {navItems.map((item) => {
              const Icon = item.icon;
              const isActive = activeSection === item.id;
              return (
                <button
                  key={item.id}
                  onClick={() => {
                    setActiveSection(item.id as AdminSection);
                    setMobileMenuOpen(false);
                  }}
                  className={`w-full flex items-center gap-3 px-3.5 py-2.5 text-xs font-bold transition-all text-left group ${
                    isActive
                      ? 'bg-indigo-50 text-indigo-600 rounded-xl'
                      : 'text-gray-600 hover:text-gray-900 hover:bg-gray-50 rounded-xl'
                  }`}
                >
                  <Icon
                    className={`w-4 h-4 transition-transform group-hover:scale-110 ${
                      isActive ? 'text-indigo-600' : 'text-gray-400 group-hover:text-indigo-600'
                    }`}
                  />
                  <span className="truncate">{item.label}</span>
                </button>
              );
            })}
          </div>

          {/* AI Trigger Quick Button in Sidebar */}
          <div className="p-3 bg-indigo-50/60 rounded-2xl border border-indigo-100 space-y-2 mt-4">
            <div className="flex items-center gap-2 text-xs font-bold text-indigo-900">
              <Bot className="w-4 h-4 text-indigo-600 animate-pulse" />
              <span>Agente Autónomo</span>
            </div>
            <p className="text-[10px] text-gray-600 leading-relaxed">
              Dispare verificações contínuas de segurança e atribuição automática de selos.
            </p>
            <button
              onClick={handleTriggerAIScan}
              disabled={triggeringAI}
              className="w-full flex items-center justify-center gap-2 bg-indigo-500 hover:bg-indigo-600 disabled:opacity-50 text-white rounded-full px-4 py-2 text-xs font-bold transition-all shadow-sm cursor-pointer"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${triggeringAI ? 'animate-spin' : ''}`} />
              <span>{triggeringAI ? 'Analisando...' : 'Análise IA Agora'}</span>
            </button>
          </div>
        </aside>

        {/* RIGHT CONTENT AREA */}
        <main className="flex-1 overflow-y-auto p-4 md:p-8 bg-gray-50">
          {/* Alertas Inteligentes de Storage */}
          {healthCheck && healthCheck.currentState !== 'Normal' && (
            <div className={`mb-6 max-w-7xl mx-auto p-4 rounded-2xl border flex items-start gap-3.5 shadow-sm animate-in fade-in slide-in-from-top-3 ${
              healthCheck.currentState === 'Alerta'
                ? 'bg-amber-50 border-amber-200 text-amber-900'
                : healthCheck.currentState === 'Crítico'
                  ? 'bg-rose-50 border-rose-200 text-rose-900'
                  : 'bg-red-100 border-red-300 text-red-950 animate-pulse'
            }`}>
              <AlertTriangle className={`w-5 h-5 mt-0.5 shrink-0 ${
                healthCheck.currentState === 'Alerta'
                  ? 'text-amber-600'
                  : 'text-rose-600'
              }`} />
              <div className="flex-1 space-y-1">
                <div className="flex items-center gap-2 flex-wrap">
                  <span className="font-extrabold text-xs uppercase tracking-wider">
                    Aviso do Agente Autónomo: Estado de {healthCheck.currentState} ⚠️
                  </span>
                  <span className={`text-[10px] font-extrabold px-2 py-0.5 rounded-full border ${
                    healthCheck.currentState === 'Alerta'
                      ? 'bg-amber-100 border-amber-300 text-amber-800'
                      : 'bg-rose-100 border-rose-300 text-rose-800'
                  }`}>
                    Uso total de Storage em {healthCheck.storageUsedPercent}%
                  </span>
                </div>
                <p className="text-xs font-semibold opacity-90 leading-relaxed">
                  {healthCheck.currentState === 'Alerta' && (
                    "O uso de armazenamento ultrapassou 70%. O Agente iniciou compressão agressiva automática nas publicações e agendou limpezas preventivas diárias."
                  )}
                  {healthCheck.currentState === 'Crítico' && (
                    "O uso de armazenamento ultrapassou 80%. Compressão extrema ativa, limite diário de uploads reduzido para 70% de quota e limpezas forçadas em curso (posts >48h, mensagens >10d)."
                  )}
                  {healthCheck.currentState === 'Emergência' && (
                    "CRÍTICO: O uso de armazenamento ultrapassou 90%. Uploads restritos apenas a utilizadores verificados, limite de uploads diário reduzido para 50%, e limpeza de emergência imediata ativa (posts >24h, mensagens >5d)."
                  )}
                </p>
                {healthCheck.actionsTaken && healthCheck.actionsTaken.length > 0 && (
                  <div className="pt-2 text-[11px] font-bold border-t border-current/10 mt-2">
                    Última ação automática: {healthCheck.actionsTaken[0].description} ({new Date(healthCheck.actionsTaken[0].executed_at).toLocaleTimeString()})
                  </div>
                )}
              </div>
            </div>
          )}

          {/* SECTION 1: VISÃO GERAL (OVERVIEW) */}
          {activeSection === 'overview' && (
            <div className="space-y-6 max-w-7xl mx-auto">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-gray-200 pb-4">
                <div>
                  <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                    <BarChart3 className="w-6 h-6 text-indigo-600" />
                    <span>Visão Geral do Konexão</span>
                  </h1>
                  <p className="text-xs text-gray-500 mt-1">
                    Métricas em tempo real e análise preditiva alimentada por Inteligência Artificial
                  </p>
                </div>

                <button
                  onClick={fetchStats}
                  className="self-start sm:self-auto flex items-center gap-2 bg-white hover:bg-gray-50 text-gray-700 text-xs font-bold px-3.5 py-2 rounded-xl border border-gray-200 transition-colors shadow-xs"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${loadingStats ? 'animate-spin' : ''}`} />
                  <span>Atualizar Métricas</span>
                </button>
              </div>

              {/* METRICS CARDS GRID */}
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                <div className="bg-white rounded-2xl shadow-sm p-4 space-y-2">
                  <span className="text-xs text-gray-500 uppercase tracking-widest block">
                    Total Utilizadores
                  </span>
                  <div className="text-3xl font-black text-gray-900">
                    {loadingStats ? '...' : stats?.totalUsers || 0}
                  </div>
                  <span className="text-[10px] font-semibold text-emerald-600 flex items-center gap-1">
                    <TrendingUp className="w-3 h-3" /> Registados
                  </span>
                </div>

                <div className="bg-white rounded-2xl shadow-sm p-4 space-y-2">
                  <span className="text-xs text-gray-500 uppercase tracking-widest block">
                    Novos Hoje
                  </span>
                  <div className="text-3xl font-black text-gray-900">
                    {loadingStats ? '...' : stats?.newUsersToday || 0}
                  </div>
                  <span className="text-[10px] font-semibold text-indigo-600">Últimas 24h</span>
                </div>

                <div className="bg-white rounded-2xl shadow-sm p-4 space-y-2">
                  <span className="text-xs text-gray-500 uppercase tracking-widest block">
                    Publicações Ativas
                  </span>
                  <div className="text-3xl font-black text-gray-900">
                    {loadingStats ? '...' : stats?.activePosts || 0}
                  </div>
                  <span className="text-[10px] font-semibold text-gray-500">Feed Ativo</span>
                </div>

                <div className="bg-white rounded-2xl shadow-sm p-4 space-y-2">
                  <span className="text-xs text-gray-500 uppercase tracking-widest block">
                    Denúncias Pendentes
                  </span>
                  <div className="text-3xl font-black text-gray-900">
                    {loadingStats ? '...' : stats?.pendingReports || 0}
                  </div>
                  <span className="text-[10px] font-semibold text-amber-600">Requer atenção</span>
                </div>
              </div>

              {/* IA CRESCIMENTO ANÁLISE CARD - Análise Preditiva */}
              <div className="bg-indigo-50 border border-indigo-100 rounded-2xl p-4 space-y-3">
                <div className="flex items-center gap-2 text-indigo-900 font-extrabold text-sm">
                  <Bot className="w-5 h-5 text-indigo-600" />
                  <span>Análise Preditiva de Crescimento do Agente IA 🤖</span>
                </div>
                <p className="text-sm text-indigo-900 leading-relaxed italic">
                  "{stats?.growthAnalysis || 'A carregar análise de inteligência...'}"
                </p>
              </div>

              {/* RECENT AGENT ACTIONS TABLE - Registo de Ações */}
              <div className="bg-white rounded-2xl shadow-sm p-5 space-y-4">
                <div className="flex items-center justify-between">
                  <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2">
                    <Activity className="w-4 h-4 text-indigo-600" />
                    <span>Registo Recente de Ações Autónomas</span>
                  </h3>
                  <button
                    onClick={() => setActiveSection('agent_activity')}
                    className="text-xs font-bold text-indigo-600 hover:text-indigo-700 flex items-center gap-1"
                  >
                    <span>Ver Todas</span>
                    <ChevronRight className="w-3.5 h-3.5" />
                  </button>
                </div>

                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-gray-100 text-gray-400 text-[10px] uppercase font-extrabold">
                        <th className="py-2.5 px-3">Data/Hora</th>
                        <th className="py-2.5 px-3">Tipo de Ação</th>
                        <th className="py-2.5 px-3">Decisão do Agente</th>
                        <th className="py-2.5 px-3">Estado</th>
                      </tr>
                    </thead>
                    <tbody className="font-medium">
                      {(stats?.recentActivities || []).map((act) => (
                        <tr key={act.id} className="border-b border-gray-50 py-2 hover:bg-gray-50/80">
                          <td className="py-3 px-3 text-gray-500 whitespace-nowrap">
                            {new Date(act.createdAt).toLocaleString('pt-PT')}
                          </td>
                          <td className="py-3 px-3 font-bold text-indigo-600">
                            {act.type}
                          </td>
                          <td className="py-3 px-3 text-gray-700 max-w-md truncate">
                            {act.decision}
                          </td>
                          <td className="py-3 px-3 whitespace-nowrap">
                            <span
                              className={`text-xs rounded-full px-2 py-0.5 font-bold ${
                                act.status === 'Executada'
                                  ? 'bg-green-50 text-green-600'
                                  : act.status === 'Pendente'
                                  ? 'bg-amber-50 text-amber-600'
                                  : 'bg-rose-50 text-rose-600'
                              }`}
                            >
                              {act.status}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* SECTION: CONSUMO CONSCIENTE & BEM-ESTAR (CATEGORIAS EMOCIONAIS) */}
          {activeSection === 'wellbeing' && (
            <div className="space-y-6 max-w-7xl mx-auto animate-in fade-in duration-200">
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-gray-200 pb-4">
                <div>
                  <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                    <Heart className="w-6 h-6 text-emerald-600" />
                    <span>Consumo Consciente & Categorias Emocionais</span>
                  </h1>
                  <p className="text-xs text-gray-500 mt-1">
                    Monitorização em tempo real do clima comunitário, equilíbrio emocional e saúde digital da vizinhança.
                  </p>
                </div>

                <button
                  onClick={fetchWellbeingMetrics}
                  disabled={loadingWellbeing}
                  className="flex items-center gap-2 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white text-xs font-bold px-4 py-2 rounded-xl shadow-md transition-all cursor-pointer"
                >
                  <RefreshCw className={`w-4 h-4 ${loadingWellbeing ? 'animate-spin' : ''}`} />
                  <span>{loadingWellbeing ? 'A atualizar...' : 'Atualizar Métricas'}</span>
                </button>
              </div>

              {/* CARDS DAS 3 CATEGORIAS EMOCIONAIS */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                {/* Humor */}
                <div className="bg-white p-5 rounded-2xl shadow-sm border border-amber-200/80 relative overflow-hidden">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <div className="w-9 h-9 rounded-xl bg-amber-100 flex items-center justify-center text-amber-600">
                        <Smile className="w-5 h-5" />
                      </div>
                      <div>
                        <span className="text-xs font-bold text-amber-900 block">Humor & Leveza</span>
                        <span className="text-[10px] text-amber-600 font-semibold">Comédia, risos e descontração</span>
                      </div>
                    </div>
                    <span className="text-xl font-black text-amber-600">
                      {wellbeingMetrics?.categories?.percentages?.humor || 0}%
                    </span>
                  </div>
                  <div className="mt-4 flex items-baseline justify-between border-t border-amber-50 pt-3">
                    <span className="text-2xl font-black text-gray-900">
                      {wellbeingMetrics?.categories?.humor || 0}
                    </span>
                    <span className="text-[11px] font-bold text-gray-500">publicações ativas</span>
                  </div>
                </div>

                {/* Ajuda */}
                <div className="bg-white p-5 rounded-2xl shadow-sm border border-blue-200/80 relative overflow-hidden">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <div className="w-9 h-9 rounded-xl bg-blue-100 flex items-center justify-center text-blue-600">
                        <HelpCircle className="w-5 h-5" />
                      </div>
                      <div>
                        <span className="text-xs font-bold text-blue-900 block">Ajuda Comunitária</span>
                        <span className="text-[10px] text-blue-600 font-semibold">Solidariedade, dúvidas e apoio</span>
                      </div>
                    </div>
                    <span className="text-xl font-black text-blue-600">
                      {wellbeingMetrics?.categories?.percentages?.ajuda || 0}%
                    </span>
                  </div>
                  <div className="mt-4 flex items-baseline justify-between border-t border-blue-50 pt-3">
                    <span className="text-2xl font-black text-gray-900">
                      {wellbeingMetrics?.categories?.ajuda || 0}
                    </span>
                    <span className="text-[11px] font-bold text-gray-500">publicações ativas</span>
                  </div>
                </div>

                {/* Debate */}
                <div className="bg-white p-5 rounded-2xl shadow-sm border border-purple-200/80 relative overflow-hidden">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <div className="w-9 h-9 rounded-xl bg-purple-100 flex items-center justify-center text-purple-600">
                        <Scale className="w-5 h-5" />
                      </div>
                      <div>
                        <span className="text-xs font-bold text-purple-900 block">Debate & Reflexão</span>
                        <span className="text-[10px] text-purple-600 font-semibold">Opiniões e conversas profundas</span>
                      </div>
                    </div>
                    <span className="text-xl font-black text-purple-600">
                      {wellbeingMetrics?.categories?.percentages?.debate || 0}%
                    </span>
                  </div>
                  <div className="mt-4 flex items-baseline justify-between border-t border-purple-50 pt-3">
                    <span className="text-2xl font-black text-gray-900">
                      {wellbeingMetrics?.categories?.debate || 0}
                    </span>
                    <span className="text-[11px] font-bold text-gray-500">publicações ativas</span>
                  </div>
                </div>
              </div>

              {/* BARRA DE DISTRIBUIÇÃO EMOCIONAL */}
              <div className="bg-white p-5 rounded-2xl shadow-sm border border-gray-100 space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-xs font-extrabold text-gray-900 uppercase tracking-wider">
                    Distribuição Emocional do Feed Comunitário
                  </h3>
                  <span className="text-xs font-bold text-gray-500">
                    Total: {wellbeingMetrics?.categories?.total || 0} publicações analisadas
                  </span>
                </div>

                <div className="h-3 w-full bg-gray-100 rounded-full overflow-hidden flex">
                  <div
                    style={{ width: `${wellbeingMetrics?.categories?.percentages?.humor || 33}%` }}
                    className="bg-amber-400 h-full transition-all duration-500"
                    title={`Humor: ${wellbeingMetrics?.categories?.percentages?.humor || 0}%`}
                  />
                  <div
                    style={{ width: `${wellbeingMetrics?.categories?.percentages?.ajuda || 33}%` }}
                    className="bg-blue-500 h-full transition-all duration-500"
                    title={`Ajuda: ${wellbeingMetrics?.categories?.percentages?.ajuda || 0}%`}
                  />
                  <div
                    style={{ width: `${wellbeingMetrics?.categories?.percentages?.debate || 34}%` }}
                    className="bg-purple-500 h-full transition-all duration-500"
                    title={`Debate: ${wellbeingMetrics?.categories?.percentages?.debate || 0}%`}
                  />
                </div>

                <div className="flex items-center justify-between text-[11px] font-bold text-gray-600 pt-1">
                  <div className="flex items-center gap-1.5">
                    <span className="w-2.5 h-2.5 rounded-full bg-amber-400" />
                    <span>Humor ({wellbeingMetrics?.categories?.percentages?.humor || 0}%)</span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <span className="w-2.5 h-2.5 rounded-full bg-blue-500" />
                    <span>Ajuda ({wellbeingMetrics?.categories?.percentages?.ajuda || 0}%)</span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <span className="w-2.5 h-2.5 rounded-full bg-purple-500" />
                    <span>Debate ({wellbeingMetrics?.categories?.percentages?.debate || 0}%)</span>
                  </div>
                </div>
              </div>

              {/* MÉTRICAS DE CONSUMO CONSCIENTE DE HOJE */}
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
                <div className="bg-white p-4 rounded-2xl shadow-sm border border-gray-100">
                  <span className="text-[10px] uppercase font-bold text-gray-400 block">Utilizadores Monitorizados Hoje</span>
                  <span className="text-xl font-black text-gray-900 block mt-1">
                    {wellbeingMetrics?.usage?.activeUsersCount || 0}
                  </span>
                </div>

                <div className="bg-white p-4 rounded-2xl shadow-sm border border-gray-100">
                  <span className="text-[10px] uppercase font-bold text-gray-400 block">Tempo Médio Diário</span>
                  <span className="text-xl font-black text-emerald-600 block mt-1">
                    {wellbeingMetrics?.usage?.avgMinutesPerUser || 0} min
                  </span>
                </div>

                <div className="bg-white p-4 rounded-2xl shadow-sm border border-gray-100">
                  <span className="text-[10px] uppercase font-bold text-gray-400 block">Pausas Conscientes Acolhidas</span>
                  <span className="text-xl font-black text-indigo-600 block mt-1">
                    {wellbeingMetrics?.usage?.totalPausesTaken || 0}
                  </span>
                </div>

                <div className="bg-white p-4 rounded-2xl shadow-sm border border-gray-100">
                  <span className="text-[10px] uppercase font-bold text-gray-400 block">Taxa de Atingimento de Limite</span>
                  <span className="text-xl font-black text-amber-600 block mt-1">
                    {wellbeingMetrics?.usage?.limitReachRate || 0}%
                  </span>
                </div>
              </div>

              {/* DIAGNÓSTICOS & ALERTAS DA IA ADMINISTRATIVA */}
              <div className="bg-gradient-to-br from-indigo-900 to-indigo-950 rounded-2xl p-6 text-white shadow-md border border-indigo-800 space-y-4">
                <div className="flex items-center justify-between flex-wrap gap-2">
                  <div className="flex items-center gap-2.5">
                    <div className="w-8 h-8 rounded-xl bg-indigo-500/30 flex items-center justify-center text-indigo-300">
                      <Sparkles className="w-4 h-4 animate-pulse" />
                    </div>
                    <div>
                      <h3 className="font-extrabold text-sm text-white">
                        Diagnóstico & Recomendações do Agente IA
                      </h3>
                      <p className="text-[11px] text-indigo-200">
                        Análise preditiva do bem-estar comunitário e sugestões de moderação proativa.
                      </p>
                    </div>
                  </div>
                </div>

                <div className="space-y-2 pt-2 border-t border-indigo-800/80">
                  {wellbeingMetrics?.aiInsights && wellbeingMetrics.aiInsights.length > 0 ? (
                    wellbeingMetrics.aiInsights.map((insight: string, idx: number) => (
                      <div
                        key={idx}
                        className="p-3 bg-white/5 border border-white/10 rounded-xl text-xs text-indigo-100 leading-relaxed flex items-start gap-2"
                      >
                        <Bot className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
                        <span>{insight}</span>
                      </div>
                    ))
                  ) : (
                    <div className="p-3 bg-white/5 border border-white/10 rounded-xl text-xs text-indigo-200">
                      O Agente IA indica que o ecossistema emocional e os níveis de consumo consciente estão perfeitamente estáveis e balanceados hoje.
                    </div>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* SECTION 2: GESTÃO DE UTILIZADORES */}
          {activeSection === 'users' && (
            <div className="space-y-6 max-w-7xl mx-auto">
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-gray-200 pb-4">
                <div>
                  <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                    <Users className="w-6 h-6 text-indigo-600" />
                    <span>Gestão de Utilizadores</span>
                  </h1>
                  <p className="text-xs text-gray-500 mt-1">
                    Pesquise, gira permissões, selos de distinção e suspensões de contas
                  </p>
                </div>

                {selectedUserIds.length > 0 && (
                  <button
                    onClick={() => setNotifyModalOpen(true)}
                    className="flex items-center gap-2 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold px-4 py-2 rounded-xl shadow-md transition-all cursor-pointer"
                  >
                    <Bell className="w-4 h-4" />
                    <span>Notificar Selecionados ({selectedUserIds.length})</span>
                  </button>
                )}
              </div>

              {/* FILTERS & SEARCH ROW */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div className="relative">
                  <Search className="w-4 h-4 absolute left-3 top-3 text-gray-400" />
                  <input
                    type="text"
                    value={userSearch}
                    onChange={(e) => setUserSearch(e.target.value)}
                    placeholder="Pesquisar por nome ou telefone..."
                    className="w-full bg-white border border-gray-200 rounded-xl pl-9 pr-3 py-2 text-xs text-gray-900 placeholder-gray-400 focus:outline-none focus:border-indigo-500 shadow-xs"
                  />
                </div>

                <div className="flex bg-white p-1 rounded-xl border border-gray-200 text-xs font-bold text-gray-500 shadow-xs">
                  <button
                    onClick={() => setUserStatusFilter('all')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      userStatusFilter === 'all' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Todos
                  </button>
                  <button
                    onClick={() => setUserStatusFilter('active')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      userStatusFilter === 'active' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Ativos
                  </button>
                  <button
                    onClick={() => setUserStatusFilter('suspended')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      userStatusFilter === 'suspended' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Suspensos
                  </button>
                </div>

                <div className="flex bg-white p-1 rounded-xl border border-gray-200 text-xs font-bold text-gray-500 shadow-xs">
                  <button
                    onClick={() => setUserBadgeFilter('all')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      userBadgeFilter === 'all' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Todos Selos
                  </button>
                  <button
                    onClick={() => setUserBadgeFilter('with_badge')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      userBadgeFilter === 'with_badge' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Com Selo
                  </button>
                  <button
                    onClick={() => setUserBadgeFilter('no_badge')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      userBadgeFilter === 'no_badge' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Sem Selo
                  </button>
                </div>
              </div>

              {/* USERS TABLE */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-gray-100 text-gray-400 text-[10px] uppercase font-extrabold bg-gray-50/80">
                        <th className="py-3 px-3 w-8 text-center">
                          <input
                            type="checkbox"
                            checked={selectedUserIds.length === users.length && users.length > 0}
                            onChange={(e) => {
                              if (e.target.checked) setSelectedUserIds(users.map((u) => u.id));
                              else setSelectedUserIds([]);
                            }}
                            className="rounded border-gray-300 bg-white text-indigo-600 focus:ring-0 cursor-pointer"
                          />
                        </th>
                        <th className="py-3 px-3">Utilizador</th>
                        <th className="py-3 px-3">Contacto</th>
                        <th className="py-3 px-3">Localização</th>
                        <th className="py-3 px-3">Selo</th>
                        <th className="py-3 px-3">Estado</th>
                        <th className="py-3 px-3 text-right">Ações</th>
                      </tr>
                    </thead>
                    <tbody className="font-medium divide-y divide-gray-50">
                      {loadingUsers ? (
                        <tr>
                          <td colSpan={7} className="py-8 text-center text-gray-400">
                            <div className="flex items-center justify-center gap-2">
                              <Loader2 className="w-5 h-5 animate-spin text-indigo-600" />
                              <span>A carregar utilizadores...</span>
                            </div>
                          </td>
                        </tr>
                      ) : users.length === 0 ? (
                        <tr>
                          <td colSpan={7} className="py-8 text-center text-gray-400">
                            Nenhum utilizador encontrado com os filtros selecionados.
                          </td>
                        </tr>
                      ) : (
                        users.map((u) => {
                          const isSelected = selectedUserIds.includes(u.id);
                          return (
                            <tr key={u.id} className="hover:bg-gray-50/80">
                              <td className="py-3 px-3 text-center">
                                <input
                                  type="checkbox"
                                  checked={isSelected}
                                  onChange={(e) => {
                                    if (e.target.checked)
                                      setSelectedUserIds([...selectedUserIds, u.id]);
                                    else
                                      setSelectedUserIds(selectedUserIds.filter((id) => id !== u.id));
                                  }}
                                  className="rounded border-gray-300 bg-white text-indigo-600 focus:ring-0 cursor-pointer"
                                />
                              </td>
                              <td className="py-3 px-3">
                                <div className="flex items-center gap-2.5">
                                  <img
                                    src={u.profilePhotoUrl || 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150'}
                                    alt={u.fullName}
                                    className="w-8 h-8 rounded-full object-cover border border-gray-200"
                                  />
                                  <div>
                                    <span className="font-extrabold text-gray-900 block">
                                      {u.fullName}
                                    </span>
                                    <div className="flex gap-2 items-center mt-1">
                                      {u.role === 'admin' && (
                                        <span className="text-[9px] font-black text-indigo-600 uppercase bg-indigo-50 px-1.5 py-0.5 rounded-sm">
                                          Admin
                                        </span>
                                      )}
                                      <span className="text-[9px] font-bold text-gray-500 uppercase bg-gray-100 px-1.5 py-0.5 rounded-sm">
                                        {u.tier === 'community_leader' ? 'Chefe' : u.tier === 'active' ? 'Ativo' : 'Standard'}
                                      </span>
                                    </div>
                                  </div>
                                </div>
                              </td>
                              <td className="py-3 px-3 text-gray-600 font-mono">
                                {u.phone}
                              </td>
                              <td className="py-3 px-3 text-gray-600">
                                {u.municipalityName}, {u.provinceName}
                              </td>
                              <td className="py-3 px-3">
                                {u.badge ? (
                                  <span className="inline-flex items-center gap-1 bg-green-50 border border-green-200 text-green-700 text-[10px] font-bold px-2 py-0.5 rounded-full">
                                    <span>
                                      {u.badge.toLowerCase().includes('pilar') ? '🟣' : '🟢'}
                                    </span>
                                    <span>{u.badge}</span>
                                  </span>
                                ) : (
                                  <span className="text-gray-400 text-[10px]">Sem selo</span>
                                )}
                              </td>
                              <td className="py-3 px-3">
                                <span
                                  className={`px-2 py-0.5 rounded-full text-xs font-bold ${
                                    u.status === 'suspended'
                                      ? 'bg-amber-50 text-amber-600'
                                      : 'bg-green-50 text-green-600'
                                  }`}
                                >
                                  {u.status === 'suspended' ? 'Suspenso' : 'Ativo'}
                                </span>
                              </td>
                              <td className="py-3 px-3 text-right">
                                <div className="flex items-center justify-end gap-1">
                                  <button
                                    onClick={() => handleInspectActivity(u.id)}
                                    title="Ver Atividade"
                                    className="p-1.5 hover:bg-gray-100 rounded-lg text-gray-500 hover:text-gray-900 transition-colors cursor-pointer"
                                  >
                                    <Eye className="w-4 h-4" />
                                  </button>

                                  <button
                                    onClick={() => handleSetBadge(u.id, u.badge ? null : 'Membro Ativo')}
                                    title="Alternar Selo Membro"
                                    className="p-1.5 hover:bg-gray-100 rounded-lg text-green-600 hover:text-green-700 transition-colors cursor-pointer"
                                  >
                                    <Award className="w-4 h-4" />
                                  </button>

                                  <button
                                    onClick={() => handleToggleSuspendUser(u.id, u.status)}
                                    title={u.status === 'suspended' ? 'Ativar Conta' : 'Suspender Conta'}
                                    className="p-1.5 hover:bg-gray-100 rounded-lg text-amber-600 hover:text-amber-700 transition-colors cursor-pointer"
                                  >
                                    {u.status === 'suspended' ? (
                                      <UserCheck className="w-4 h-4 text-green-600" />
                                    ) : (
                                      <UserX className="w-4 h-4 text-amber-600" />
                                    )}
                                  </button>

                                  <button
                                    onClick={() => handleDeleteUser(u.id)}
                                    title="Apagar Conta"
                                    className="p-1.5 hover:bg-gray-100 rounded-lg text-rose-600 hover:text-rose-700 transition-colors cursor-pointer"
                                  >
                                    <Trash2 className="w-4 h-4" />
                                  </button>
                                </div>
                              </td>
                            </tr>
                          );
                        })
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* SECTION 3: GESTÃO DE PUBLICAÇÕES */}
          {activeSection === 'posts' && (
            <div className="space-y-6 max-w-7xl mx-auto">
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-gray-200 pb-4">
                <div>
                  <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                    <FileText className="w-6 h-6 text-indigo-600" />
                    <span>Gestão de Publicações</span>
                  </h1>
                  <p className="text-xs text-gray-500 mt-1">
                    Modere conteúdos, destaque publicações relevantes ou remova violações
                  </p>
                </div>
              </div>

              {/* POST FILTERS */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div className="relative">
                  <Search className="w-4 h-4 absolute left-3 top-3 text-gray-400" />
                  <input
                    type="text"
                    value={postSearch}
                    onChange={(e) => setPostSearch(e.target.value)}
                    placeholder="Pesquisar publicação por título, texto ou autor..."
                    className="w-full bg-white border border-gray-200 rounded-xl pl-9 pr-3 py-2 text-xs text-gray-900 placeholder-gray-400 focus:outline-none focus:border-indigo-500 shadow-xs"
                  />
                </div>

                <div className="flex bg-white p-1 rounded-xl border border-gray-200 text-xs font-bold text-gray-500 shadow-xs">
                  <button
                    onClick={() => setPostTypeFilter('all')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      postTypeFilter === 'all' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Todas
                  </button>
                  <button
                    onClick={() => setPostTypeFilter('mundo')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      postTypeFilter === 'mundo' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Mundo
                  </button>
                  <button
                    onClick={() => setPostTypeFilter('comunidade')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      postTypeFilter === 'comunidade' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Comunidade
                  </button>
                  <button
                    onClick={() => setPostTypeFilter('mercado')}
                    className={`flex-1 py-1.5 rounded-lg transition-colors cursor-pointer ${
                      postTypeFilter === 'mercado' ? 'bg-indigo-600 text-white' : 'hover:text-gray-900'
                    }`}
                  >
                    Mercado
                  </button>
                </div>
              </div>

              {/* POSTS CARDS GRID */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {loadingPosts ? (
                  <div className="col-span-full py-12 flex items-center justify-center gap-2 text-gray-400 text-xs">
                    <Loader2 className="w-5 h-5 animate-spin text-indigo-600" />
                    <span>A carregar publicações...</span>
                  </div>
                ) : posts.length === 0 ? (
                  <div className="col-span-full py-12 text-center text-gray-400 text-xs">
                    Nenhuma publicação encontrada.
                  </div>
                ) : (
                  posts.map((p) => (
                    <div
                      key={p.id}
                      className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-3 flex flex-col justify-between"
                    >
                      <div className="space-y-2">
                        <div className="flex items-center justify-between">
                          <span className="px-2 py-0.5 rounded-md text-[10px] font-black uppercase bg-indigo-50 text-indigo-700 border border-indigo-100">
                            {p.type}
                          </span>
                          {p.isFeatured && (
                            <span className="flex items-center gap-1 px-2 py-0.5 rounded-md text-[10px] font-black bg-amber-50 text-amber-700 border border-amber-200">
                              <Pin className="w-3 h-3" /> Destacado
                            </span>
                          )}
                        </div>

                        <div className="flex items-center gap-2">
                          <span className="text-xs font-bold text-gray-900">{p.authorName}</span>
                          <span className="text-[10px] text-gray-400">• {p.authorProvince}</span>
                        </div>

                        {p.title && (
                          <h4 className="font-extrabold text-sm text-gray-900 line-clamp-1">
                            {p.title}
                          </h4>
                        )}

                        <p className="text-xs text-gray-600 line-clamp-3 leading-relaxed">
                          {p.description}
                        </p>
                      </div>

                      <div className="flex items-center justify-between pt-3 border-t border-gray-100 text-xs text-gray-500">
                        <div className="flex items-center gap-3">
                          <span>👁️ {p.viewsCount}</span>
                          <span>❤️ {p.reactionsCount}</span>
                          <span>💬 {p.commentsCount}</span>
                        </div>

                        <div className="flex items-center gap-2">
                          <button
                            onClick={() => handleToggleFeaturePost(p.id, p.isFeatured)}
                            className={`px-2.5 py-1 rounded-lg text-xs font-bold border transition-colors flex items-center gap-1 cursor-pointer ${
                              p.isFeatured
                                ? 'bg-amber-50 text-amber-700 border-amber-200'
                                : 'bg-gray-50 hover:bg-gray-100 text-gray-700 border-gray-200'
                            }`}
                          >
                            <Pin className="w-3.5 h-3.5" />
                            <span>{p.isFeatured ? 'Remover Destaque' : 'Destacar 24h'}</span>
                          </button>

                          <button
                            onClick={() => handleDeletePost(p.id)}
                            className="p-1.5 bg-rose-50 hover:bg-rose-100 text-rose-600 rounded-lg border border-rose-200 transition-colors cursor-pointer"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </div>
                    </div>
                  ))
                )}
              </div>
            </div>
          )}

          {/* SECTION 4: CENTRAL DE SUGESTÕES */}
          {activeSection === 'suggestions' && (
            <div className="space-y-6 max-w-7xl mx-auto">
              <div className="border-b border-gray-200 pb-4">
                <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                  <Lightbulb className="w-6 h-6 text-indigo-600" />
                  <span>Central de Sugestões dos Utilizadores</span>
                </h1>
                <p className="text-xs text-gray-500 mt-1">
                  Analise o feedback enviado pela comunidade com categorização automática da IA
                </p>
              </div>

              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-gray-100 text-gray-400 text-[10px] uppercase font-extrabold bg-gray-50/80">
                        <th className="py-3 px-3">Data</th>
                        <th className="py-3 px-3">Utilizador</th>
                        <th className="py-3 px-3">Categoria (IA)</th>
                        <th className="py-3 px-3">Prioridade</th>
                        <th className="py-3 px-3">Resumo da Sugestão</th>
                        <th className="py-3 px-3">Estado</th>
                        <th className="py-3 px-3 text-right">Ação</th>
                      </tr>
                    </thead>
                    <tbody className="font-medium divide-y divide-gray-50">
                      {loadingSuggestions ? (
                        <tr>
                          <td colSpan={7} className="py-8 text-center text-gray-400">
                            <div className="flex items-center justify-center gap-2">
                              <Loader2 className="w-5 h-5 animate-spin text-indigo-600" />
                              <span>A carregar sugestões...</span>
                            </div>
                          </td>
                        </tr>
                      ) : suggestions.length === 0 ? (
                        <tr>
                          <td colSpan={7} className="py-8 text-center text-gray-400">
                            Nenhuma sugestão recebida até ao momento.
                          </td>
                        </tr>
                      ) : (
                        suggestions.map((s) => (
                          <tr key={s.id} className="hover:bg-gray-50/80">
                            <td className="py-3 px-3 text-gray-500 whitespace-nowrap">
                              {new Date(s.createdAt).toLocaleDateString('pt-PT')}
                            </td>
                            <td className="py-3 px-3 font-bold text-gray-900">
                              {s.userName}
                            </td>
                            <td className="py-3 px-3">
                              <span className="px-2 py-0.5 rounded-full text-[10px] font-black uppercase bg-indigo-50 text-indigo-700 border border-indigo-100">
                                {s.category}
                              </span>
                            </td>
                            <td className="py-3 px-3">
                              <span
                                className={`px-2 py-0.5 rounded-full text-xs font-bold ${
                                  s.priority === 'alta'
                                    ? 'bg-rose-50 text-rose-600'
                                    : 'bg-amber-50 text-amber-600'
                                }`}
                              >
                                {s.priority}
                              </span>
                            </td>
                            <td className="py-3 px-3 text-gray-700 max-w-sm">
                              <p className="line-clamp-2">{s.originalText}</p>
                            </td>
                            <td className="py-3 px-3 whitespace-nowrap">
                              <span
                                className={`px-2 py-0.5 rounded-full text-xs font-bold ${
                                  s.status === 'responded'
                                    ? 'bg-green-50 text-green-600'
                                    : 'bg-gray-100 text-gray-600'
                                }`}
                              >
                                {s.status === 'responded' ? 'Respondida' : 'Pendente'}
                              </span>
                            </td>
                            <td className="py-3 px-3 text-right">
                              <button
                                onClick={() => {
                                  setRespondingSuggestion(s);
                                  setResponseText(
                                    `Agradecemos a sua valiosa sugestão sobre "${s.category}". A nossa equipa irá analisar e implementar esta melhoria em breve!`
                                  );
                                }}
                                className="px-3 py-1 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-xs font-bold transition-all shadow-xs cursor-pointer"
                              >
                                Responder
                              </button>
                            </td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* SECTION 5: CENTRAL DE DENÚNCIAS */}
          {activeSection === 'reports' && (
            <div className="space-y-6 max-w-7xl mx-auto">
              <div className="border-b border-gray-200 pb-4">
                <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                  <AlertTriangle className="w-6 h-6 text-amber-600" />
                  <span>Central de Denúncias e Moderação</span>
                </h1>
                <p className="text-xs text-gray-500 mt-1">
                  Gerencie relatórios de abuso, spam e conteúdos ofensivos reportados
                </p>
              </div>

              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-gray-100 text-gray-400 text-[10px] uppercase font-extrabold bg-gray-50/80">
                        <th className="py-3 px-3">Data</th>
                        <th className="py-3 px-3">Tipo Alvo</th>
                        <th className="py-3 px-3">Motivo da Denúncia</th>
                        <th className="py-3 px-3">Resumo do Conteúdo</th>
                        <th className="py-3 px-3">Estado</th>
                        <th className="py-3 px-3 text-right">Ação</th>
                      </tr>
                    </thead>
                    <tbody className="font-medium divide-y divide-gray-50">
                      {loadingReports ? (
                        <tr>
                          <td colSpan={6} className="py-8 text-center text-gray-400">
                            <div className="flex items-center justify-center gap-2">
                              <Loader2 className="w-5 h-5 animate-spin text-indigo-600" />
                              <span>A carregar denúncias...</span>
                            </div>
                          </td>
                        </tr>
                      ) : reports.length === 0 ? (
                        <tr>
                          <td colSpan={6} className="py-8 text-center text-gray-400">
                            Sem denúncias pendentes no momento.
                          </td>
                        </tr>
                      ) : (
                        reports.map((r) => (
                          <tr key={r.id} className="hover:bg-gray-50/80">
                            <td className="py-3 px-3 text-gray-500 whitespace-nowrap">
                              {new Date(r.createdAt).toLocaleDateString('pt-PT')}
                            </td>
                            <td className="py-3 px-3 font-bold text-amber-600 uppercase">
                              {r.targetType}
                            </td>
                            <td className="py-3 px-3 font-semibold text-gray-900">
                              {r.reason}
                            </td>
                            <td className="py-3 px-3 text-gray-600 max-w-sm truncate">
                              {r.targetSummary}
                            </td>
                            <td className="py-3 px-3 whitespace-nowrap">
                              <span
                                className={`px-2 py-0.5 rounded-full text-xs font-bold ${
                                  r.status === 'resolved'
                                    ? 'bg-green-50 text-green-600'
                                    : 'bg-amber-50 text-amber-600'
                                }`}
                              >
                                {r.status === 'resolved' ? 'Resolvida' : 'Pendente'}
                              </span>
                            </td>
                            <td className="py-3 px-3 text-right whitespace-nowrap">
                              <div className="flex items-center justify-end gap-2">
                                <button
                                  onClick={() => handleResolveReport(r.id, 'remove_content')}
                                  className="px-2.5 py-1 bg-rose-50 hover:bg-rose-100 text-rose-600 border border-rose-200 rounded-lg text-xs font-bold transition-all cursor-pointer"
                                >
                                  Remover Conteúdo
                                </button>
                                <button
                                  onClick={() => handleResolveReport(r.id, 'archive')}
                                  className="px-2.5 py-1 bg-gray-100 hover:bg-gray-200 text-gray-700 rounded-lg text-xs font-bold transition-all cursor-pointer"
                                >
                                  Arquivar
                                </button>
                              </div>
                            </td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* SECTION 6: ATIVIDADE DO AGENTE 🤖 */}
          {activeSection === 'agent_activity' && (
            <div className="space-y-6 max-w-7xl mx-auto">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-gray-200 pb-4">
                <div>
                  <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                    <Activity className="w-6 h-6 text-indigo-600" />
                    <span>Atividade Autónoma do Agente de IA 🤖</span>
                  </h1>
                  <p className="text-xs text-gray-500 mt-1">
                    Auditoria em tempo real de decisões, ações automáticas e propostas de moderação
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    onClick={handleCheckAnomalies}
                    disabled={checkingAnomalies}
                    className="flex items-center gap-2 bg-indigo-500 hover:bg-indigo-600 disabled:opacity-50 text-white text-xs font-bold px-4 py-2 rounded-full shadow-sm transition-all cursor-pointer"
                  >
                    <AlertTriangle className={`w-3.5 h-3.5 ${checkingAnomalies ? 'animate-spin' : ''}`} />
                    <span>{checkingAnomalies ? 'Analisando...' : 'Análise de Anomalias 🔍'}</span>
                  </button>
                  <button
                    onClick={handleTriggerAIScan}
                    disabled={triggeringAI}
                    className="flex items-center gap-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white text-xs font-bold px-4 py-2 rounded-full shadow-sm transition-all cursor-pointer"
                  >
                    <RefreshCw className={`w-3.5 h-3.5 ${triggeringAI ? 'animate-spin' : ''}`} />
                    <span>{triggeringAI ? 'Analisando...' : 'Análise IA Agora'}</span>
                  </button>
                </div>
              </div>

              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 overflow-hidden">
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-gray-100 text-gray-400 text-[10px] uppercase font-extrabold bg-gray-50/80">
                        <th className="py-3 px-3">Data/Hora</th>
                        <th className="py-3 px-3">Tipo</th>
                        <th className="py-3 px-3">Decisão da IA</th>
                        <th className="py-3 px-3">Justificação do Modelo</th>
                        <th className="py-3 px-3">Confiança</th>
                        <th className="py-3 px-3">Estado</th>
                        <th className="py-3 px-3 text-right">Ação Humana</th>
                      </tr>
                    </thead>
                    <tbody className="font-medium divide-y divide-gray-50">
                      {loadingActivities ? (
                        <tr>
                          <td colSpan={7} className="py-8 text-center text-gray-400">
                            <div className="flex items-center justify-center gap-2">
                              <Loader2 className="w-5 h-5 animate-spin text-indigo-600" />
                              <span>A carregar atividades do agente...</span>
                            </div>
                          </td>
                        </tr>
                      ) : activities.length === 0 ? (
                        <tr>
                          <td colSpan={7} className="py-8 text-center text-gray-400">
                            Sem registo de atividades do agente.
                          </td>
                        </tr>
                      ) : (
                        activities.map((a) => (
                          <tr key={a.id} className="hover:bg-gray-50/80 border-b border-gray-50 py-2">
                            <td className="py-3 px-3 text-gray-500 whitespace-nowrap font-mono text-[11px]">
                              {new Date(a.createdAt).toLocaleString('pt-PT')}
                            </td>
                            <td className="py-3 px-3 font-bold text-indigo-600">
                              {a.type}
                            </td>
                            <td className="py-3 px-3 text-gray-900 font-semibold max-w-xs">
                              {a.decision}
                            </td>
                            <td className="py-3 px-3 text-gray-600 max-w-sm">
                              {a.reason}
                            </td>
                            <td className="py-3 px-3 font-mono font-bold text-green-600">
                              {a.confidence ? `${a.confidence}%` : 'N/D'}
                            </td>
                            <td className="py-3 px-3 whitespace-nowrap">
                              <span
                                className={`px-2 py-0.5 rounded-full text-xs font-bold ${
                                  a.status === 'Executada'
                                    ? 'bg-green-50 text-green-600'
                                    : a.status === 'Investigada'
                                    ? 'bg-blue-50 text-blue-600'
                                    : a.status === 'Ignorada'
                                    ? 'bg-gray-100 text-gray-500'
                                    : a.status === 'Pendente'
                                    ? 'bg-amber-50 text-amber-600'
                                    : 'bg-rose-50 text-rose-600'
                                }`}
                              >
                                {a.status}
                              </span>
                            </td>
                            <td className="py-3 px-3 text-right whitespace-nowrap">
                              <div className="flex items-center justify-end gap-1.5">
                                {a.type === 'anomalia_detetada' ? (
                                  <>
                                    {a.status !== 'Investigada' && (
                                      <button
                                        onClick={() => handleUpdateActivityStatus(a.id, 'Investigada')}
                                        className="px-2 py-1 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-xs font-bold transition-all shadow-xs cursor-pointer"
                                      >
                                        Investigada
                                      </button>
                                    )}
                                    {a.status !== 'Ignorada' && (
                                      <button
                                        onClick={() => handleUpdateActivityStatus(a.id, 'Ignorada')}
                                        className="px-2 py-1 bg-gray-100 hover:bg-gray-200 text-gray-700 rounded-lg text-xs font-bold transition-all border border-gray-200 cursor-pointer"
                                      >
                                        Ignorar
                                      </button>
                                    )}
                                  </>
                                ) : (
                                  <>
                                    {a.status === 'Pendente' && (
                                      <button
                                        onClick={() => handleApproveActivity(a.id)}
                                        className="px-2.5 py-1 bg-green-600 hover:bg-green-700 text-white rounded-lg text-xs font-bold transition-all shadow-xs cursor-pointer"
                                      >
                                        Aprovar
                                      </button>
                                    )}
                                    {a.status !== 'Revertida' && (
                                      <button
                                        onClick={() => handleRevertActivity(a.id)}
                                        className="px-2.5 py-1 bg-rose-50 hover:bg-rose-100 text-rose-600 rounded-lg text-xs font-bold transition-all border border-rose-200 cursor-pointer"
                                      >
                                        Reverter
                                      </button>
                                    )}
                                  </>
                                )}
                              </div>
                            </td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {/* SECTION 7: CONFIGURAÇÕES DO AGENTE */}
          {activeSection === 'agent_settings' && (
            <div className="space-y-6 max-w-4xl mx-auto">
              <div className="border-b border-gray-200 pb-4">
                <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                  <Sliders className="w-6 h-6 text-indigo-600" />
                  <span>Configurações & Níveis de Autonomia da IA</span>
                </h1>
                <p className="text-xs text-gray-500 mt-1">
                  Defina o nível de confiança necessário para ações autónomas ou ative o modo de emergência
                </p>
              </div>

              {/* EMERGENCY STOP TOGGLE */}
              <div className="bg-rose-50 border border-rose-200 p-5 rounded-2xl flex items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex items-center gap-2 text-rose-700 font-extrabold text-sm">
                    <AlertTriangle className="w-5 h-5 text-rose-600" />
                    <span>Botão de Paragem de Emergência</span>
                  </div>
                  <p className="text-xs text-gray-600 leading-relaxed">
                    Pausa imediatamente todas as ações automáticas da IA. O agente continuará a gerar análises, mas não tomará decisões sem aprovação humana.
                  </p>
                </div>

                <label className="relative inline-flex items-center cursor-pointer shrink-0">
                  <input
                    type="checkbox"
                    checked={agentConfig.emergencyStop}
                    onChange={(e) => handleSaveConfig({ emergencyStop: e.target.checked })}
                    className="sr-only peer"
                  />
                  <div className="w-12 h-6 bg-gray-300 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-rose-600"></div>
                </label>
              </div>

              {/* AUTONOMY THRESHOLDS */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-6">
                <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2 border-b border-gray-100 pb-3">
                  <Bot className="w-4 h-4 text-indigo-600" />
                  <span>Níveis de Autonomia baseados na Margem de Confiança</span>
                </h3>

                <div className="space-y-4">
                  <div className="space-y-2">
                    <div className="flex items-center justify-between text-xs font-bold">
                      <span className="text-gray-700">
                        Nível 1 - Apenas Sugestão (Confiança &lt; {agentConfig.level1Threshold}%)
                      </span>
                      <span className="text-indigo-600 font-mono">{agentConfig.level1Threshold}%</span>
                    </div>
                    <input
                      type="range"
                      min="70"
                      max="95"
                      value={agentConfig.level1Threshold}
                      onChange={(e) => handleSaveConfig({ level1Threshold: Number(e.target.value) })}
                      className="w-full accent-indigo-600 bg-gray-200 h-2 rounded-lg cursor-pointer"
                    />
                    <p className="text-[11px] text-gray-500">
                      Decisões com confiança inferior a este limiar ficam pendentes na tab de atividade para revisão humana.
                    </p>
                  </div>

                  <div className="space-y-2 pt-4 border-t border-gray-100">
                    <div className="flex items-center justify-between text-xs font-bold">
                      <span className="text-gray-700">
                        Nível 2 & 3 - Ação Autónoma Automática (Confiança &gt;= {agentConfig.level2Threshold}%)
                      </span>
                      <span className="text-green-600 font-mono">{agentConfig.level2Threshold}%</span>
                    </div>
                    <input
                      type="range"
                      min="90"
                      max="100"
                      value={agentConfig.level2Threshold}
                      onChange={(e) => handleSaveConfig({ level2Threshold: Number(e.target.value) })}
                      className="w-full accent-green-600 bg-gray-200 h-2 rounded-lg cursor-pointer"
                    />
                    <p className="text-[11px] text-gray-500">
                      Decisões com altíssima precisão (ex.: remoção de spam comprovado, concessão de selos por reputação) são executadas autonomamente sem sobressaltos.
                    </p>
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* SECTION 8: GESTÃO DE RETENÇÃO E ARMAZENAMENTO (STORAGE CLEANUP) */}
          {activeSection === 'promotions' && (
            <div className="space-y-6 animate-in fade-in slide-in-from-bottom-4 duration-500">
              <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 mb-6">
                <div>
                  <h2 className="text-2xl font-black text-gray-900 tracking-tight flex items-center gap-2">
                    <Award className="w-6 h-6 text-amber-500" />
                    Atribuição Automática
                  </h2>
                  <p className="text-sm text-gray-500 font-medium mt-1">
                    Gerencie as fases da plataforma e veja o histórico de promoções automáticas.
                  </p>
                </div>
                <div className="flex gap-2">
                  <button
                    onClick={handleTriggerPromotions}
                    disabled={triggeringPromotion}
                    className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white font-bold text-sm rounded-xl shadow-md flex items-center gap-2 transition-all disabled:opacity-50 cursor-pointer"
                  >
                    {triggeringPromotion ? <Loader2 className="w-4 h-4 animate-spin" /> : <Sparkles className="w-4 h-4" />}
                    Executar Agora
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <div className="lg:col-span-1 space-y-6">
                  <div className="bg-white rounded-3xl p-6 shadow-sm border border-gray-100">
                    <h3 className="text-lg font-bold text-gray-900 mb-4 flex items-center gap-2">
                      <Activity className="w-5 h-5 text-indigo-500" /> Fase da Plataforma
                    </h3>
                    {loadingPhase ? (
                      <div className="flex items-center justify-center py-8"><Loader2 className="w-6 h-6 animate-spin text-indigo-500" /></div>
                    ) : (
                      <div className="space-y-4">
                        <div className="p-4 bg-indigo-50 rounded-2xl border border-indigo-100 flex flex-col items-center justify-center text-center">
                          <span className="text-xs font-bold text-indigo-600 uppercase tracking-wider mb-1">Fase Atual</span>
                          <span className="text-4xl font-black text-indigo-900">{phaseInfo?.currentPhase || 1}</span>
                        </div>
                        <div className="space-y-2">
                          <p className="text-xs text-gray-600 flex justify-between"><span>Total de Utilizadores:</span> <strong>{phaseInfo?.usersCount || 0}</strong></p>
                          <p className="text-xs text-gray-600 flex justify-between"><span>Uso de Storage:</span> <strong>{phaseInfo?.storagePercentage?.toFixed(2) || 0}%</strong></p>
                        </div>
                        <div className="pt-4 border-t border-gray-100">
                          <p className="text-xs font-bold text-gray-500 mb-2">Forçar Fase Manualmente:</p>
                          <div className="flex gap-2">
                            {[1, 2, 3].map(p => (
                              <button key={p} onClick={() => handleSetPhase(p)} className={`flex-1 py-1.5 text-xs font-bold rounded-xl border ${phaseInfo?.currentPhase === p ? 'bg-indigo-600 text-white border-indigo-600' : 'bg-gray-50 text-gray-600 hover:bg-gray-100 border-gray-200'}`}>{p}</button>
                            ))}
                          </div>
                        </div>
                      </div>
                    )}
                  </div>
                </div>

                <div className="lg:col-span-2">
                  <div className="bg-white rounded-3xl p-6 shadow-sm border border-gray-100">
                    <h3 className="text-lg font-bold text-gray-900 mb-4 flex items-center gap-2">
                      <Users className="w-5 h-5 text-indigo-500" /> Histórico de Promoções
                    </h3>
                    {loadingPhase ? (
                      <div className="flex items-center justify-center py-8"><Loader2 className="w-6 h-6 animate-spin text-indigo-500" /></div>
                    ) : promotionsList.filter(a => a.action_type === 'promotion').length === 0 ? (
                      <div className="text-center py-12 text-gray-500 text-sm font-medium">Nenhuma promoção registada ainda.</div>
                    ) : (
                      <div className="space-y-3">
                        {promotionsList.filter(a => a.action_type === 'promotion').map((action: any) => (
                          <div key={action.id} className="p-4 rounded-2xl border border-gray-100 bg-gray-50/50 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                            <div>
                              <p className="font-bold text-sm text-gray-900">{action.users?.full_name || 'Utilizador Desconhecido'}</p>
                              <p className="text-xs text-gray-500">Fase {action.details?.phase || 1} • {new Date(action.created_at).toLocaleString('pt-PT')}</p>
                            </div>
                            <div className="flex items-center gap-2 bg-white px-3 py-1.5 rounded-xl border border-gray-100 shadow-sm">
                               <span className="text-xs font-bold text-gray-500">{action.details?.from || 'standard'}</span>
                               <ChevronRight className="w-3 h-3 text-gray-400" />
                               <span className={`text-xs font-black ${action.details?.to === 'community_leader' ? 'text-amber-600' : 'text-blue-600'}`}>{action.details?.to}</span>
                            </div>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                </div>
              </div>
            </div>
          )}
          {activeSection === 'storage_cleanup' && (
            <div className="space-y-6 max-w-6xl mx-auto">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-gray-200 pb-4">
                <div>
                  <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                    <HardDrive className="w-6 h-6 text-indigo-600" />
                    <span>Gestão de Retenção & Armazenamento 💾</span>
                  </h1>
                  <p className="text-xs text-gray-500 mt-1">
                    Monitorização de cuotas do Vercel Blob/Supabase Storage e execução de tarefas de limpeza automática
                  </p>
                </div>

                <button
                  onClick={fetchCleanupStats}
                  className="self-start sm:self-auto flex items-center gap-2 bg-white hover:bg-gray-50 text-gray-700 text-xs font-bold px-3.5 py-2 rounded-xl border border-gray-200 transition-colors shadow-xs cursor-pointer"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${loadingCleanupStats ? 'animate-spin' : ''}`} />
                  <span>Atualizar Dados</span>
                </button>
              </div>

              {/* CARDS DE ESTATÍSTICA E REGRAS */}
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-gray-500 uppercase tracking-wider">Storage Mensal</span>
                    <Database className="w-4 h-4 text-indigo-600" />
                  </div>
                  <div className="text-2xl font-black text-gray-900">
                    {loadingCleanupStats ? '...' : `${cleanupStats?.monthUsedMB || 0} MB`}
                  </div>
                  <div className="space-y-1">
                    <div className="w-full bg-gray-100 h-2 rounded-full overflow-hidden">
                      <div
                        className="bg-indigo-600 h-full transition-all duration-500"
                        style={{ width: `${cleanupStats?.monthUsedPercent || 0}%` }}
                      ></div>
                    </div>
                    <div className="flex justify-between text-[10px] text-gray-500 font-semibold">
                      <span>{cleanupStats?.monthUsedPercent || 0}% do limite mensal</span>
                      <span>1024 MB Grátis</span>
                    </div>
                  </div>
                </div>

                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-gray-500 uppercase tracking-wider">Mensagens (Ficheiros)</span>
                    <Clock className="w-4 h-4 text-amber-500" />
                  </div>
                  <div className="text-2xl font-black text-gray-900">
                    {loadingCleanupStats ? '...' : `${cleanupStats?.expiredMessageFilesCleaned || 0}`}
                  </div>
                  <span className="text-[10px] font-semibold text-gray-500 block">
                    Ficheiros expirados (&gt;15 dias) limpos
                  </span>
                </div>

                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-gray-500 uppercase tracking-wider">Posts Expirados</span>
                    <Archive className="w-4 h-4 text-rose-500" />
                  </div>
                  <div className="text-2xl font-black text-gray-900">
                    {loadingCleanupStats ? '...' : `${cleanupStats?.expiredPostsPendingClean || 0}`}
                  </div>
                  <span className="text-[10px] font-semibold text-rose-600 block">
                    Posts no feed &gt;72h pendentes de limpeza
                  </span>
                </div>

                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-gray-500 uppercase tracking-wider">Mídia em Mensagens</span>
                    <MessageSquare className="w-4 h-4 text-emerald-500" />
                  </div>
                  <div className="text-2xl font-black text-gray-900">
                    {loadingCleanupStats ? '...' : `${cleanupStats?.pendingMessageFilesToClean || 0}`}
                  </div>
                  <span className="text-[10px] font-semibold text-emerald-600 block">
                    Mensagens com foto/áudio &gt;15d para apagar
                  </span>
                </div>
              </div>

              {/* PAINEL DE AÇÕES DE LIMPEZA MANUAL */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-4 flex flex-col justify-between">
                  <div className="space-y-2">
                    <div className="flex items-center gap-2 text-indigo-900 font-extrabold text-base">
                      <Clock className="w-5 h-5 text-indigo-600" />
                      <span>Limpeza de Ficheiros de Mensagens (15 Dias)</span>
                    </div>
                    <p className="text-xs text-gray-600 leading-relaxed">
                      Apaga imagens e áudios armazenados no Vercel Blob / Supabase Storage que pertençam a conversas com mais de 15 dias.
                      <strong className="block text-indigo-700 mt-1">
                        Nota: O histórico de mensagens em texto permanece intacto e os ficheiros são substituídos pela etiqueta "Ficheiro expirado".
                      </strong>
                    </p>
                  </div>

                  <button
                    onClick={handleTriggerMessagesCleanup}
                    disabled={triggeringMessageCleanup}
                    className="w-full flex items-center justify-center gap-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 text-white font-bold text-xs py-3 rounded-xl transition-all shadow-xs cursor-pointer"
                  >
                    <Trash2 className={`w-4 h-4 ${triggeringMessageCleanup ? 'animate-spin' : ''}`} />
                    <span>{triggeringMessageCleanup ? 'A limpar ficheiros...' : 'Executar Limpeza de Ficheiros (>15 dias)'}</span>
                  </button>
                </div>

                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-4 flex flex-col justify-between">
                  <div className="space-y-2">
                    <div className="flex items-center gap-2 text-rose-900 font-extrabold text-base">
                      <Archive className="w-5 h-5 text-rose-600" />
                      <span>Limpeza de Publicações do Feed (72 Horas)</span>
                    </div>
                    <p className="text-xs text-gray-600 leading-relaxed">
                      Remove do feed de notícias e do banco de dados todas as publicações com mais de 72 horas e elimina as respetivas imagens do storage.
                      <strong className="block text-rose-700 mt-1">
                        Garante um feed sempre fresco, focado no tempo presente e previne sobrecarga de custos de dados.
                      </strong>
                    </p>
                  </div>

                  <button
                    onClick={handleTriggerPostsCleanup}
                    disabled={triggeringPostCleanup}
                    className="w-full flex items-center justify-center gap-2 bg-rose-600 hover:bg-rose-700 disabled:opacity-50 text-white font-bold text-xs py-3 rounded-xl transition-all shadow-xs cursor-pointer"
                  >
                    <Trash2 className={`w-4 h-4 ${triggeringPostCleanup ? 'animate-spin' : ''}`} />
                    <span>{triggeringPostCleanup ? 'A limpar posts...' : 'Executar Limpeza de Posts (>72h)'}</span>
                  </button>
                </div>
              </div>

              {/* ROTINAS AUTOMÁTICAS AGENDADAS (VERCEL CRON JOBS) */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-4">
                <div className="flex items-center justify-between border-b border-gray-100 pb-3">
                  <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2">
                    <Bot className="w-4 h-4 text-indigo-600" />
                    <span>Automações Agendadas do Sistema (Cron Jobs Ativos)</span>
                  </h3>
                  <span className="bg-emerald-50 text-emerald-700 text-[10px] font-extrabold px-2.5 py-1 rounded-full border border-emerald-200 flex items-center gap-1">
                    <CheckCircle2 className="w-3 h-3 text-emerald-600" /> Ativas em Produção
                  </span>
                </div>

                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-gray-100 text-gray-400 font-bold uppercase text-[10px]">
                        <th className="py-2.5 px-3">Tarefa de Limpeza</th>
                        <th className="py-2.5 px-3">Rota do Servidor</th>
                        <th className="py-2.5 px-3">Frequência / Horário</th>
                        <th className="py-2.5 px-3">Política de Retenção</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-gray-50 text-gray-700 font-medium">
                      <tr>
                        <td className="py-3 px-3 font-bold text-gray-900">Limpeza do Feed de Publicações</td>
                        <td className="py-3 px-3 font-mono text-[11px] text-indigo-600">/api/cron/cleanup-posts</td>
                        <td className="py-3 px-3">Todos os dias às 03:00 UTC</td>
                        <td className="py-3 px-3">
                          <span className="bg-rose-50 text-rose-700 px-2 py-0.5 rounded-md font-bold text-[10px]">
                            Limites de 72h
                          </span>
                        </td>
                      </tr>
                      <tr>
                        <td className="py-3 px-3 font-bold text-gray-900">Limpeza de Ficheiros em Mensagens</td>
                        <td className="py-3 px-3 font-mono text-[11px] text-indigo-600">/api/cron/cleanup-message-files</td>
                        <td className="py-3 px-3">Todos os dias às 04:00 UTC</td>
                        <td className="py-3 px-3">
                          <span className="bg-amber-50 text-amber-700 px-2 py-0.5 rounded-md font-bold text-[10px]">
                            15 Dias (Ficheiros) / Texto Permanente
                          </span>
                        </td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>

              {/* MATRIZ DE DECISÃO INTELIGENTE DE STORAGE (AGENTE AUTÓNOMO) */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-4">
                <div className="border-b border-gray-100 pb-3">
                  <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2">
                    <Sliders className="w-4 h-4 text-indigo-600" />
                    <span>Matriz de Decisão do Agente Autónomo (Regras Ativas)</span>
                  </h3>
                  <p className="text-[11px] text-gray-500 mt-0.5">
                    Definições dinâmicas de compressão de imagens, taxas de bitrate de áudio/vídeo e limites diários reativos aplicados de hora a hora pela IA.
                  </p>
                </div>

                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs border border-gray-100 rounded-xl overflow-hidden">
                    <thead>
                      <tr className="bg-gray-50 border-b border-gray-100 text-gray-500 font-bold uppercase text-[10px]">
                        <th className="py-3 px-4">Estado</th>
                        <th className="py-3 px-4">Ocupação %</th>
                        <th className="py-3 px-4">Compressão / Resolução</th>
                        <th className="py-3 px-4">Retenção Ativa</th>
                        <th className="py-3 px-4">Limite Diário (Carryover)</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-gray-50 text-gray-700 font-semibold">
                      <tr className={healthCheck?.currentState === 'Normal' ? 'bg-indigo-50/20' : ''}>
                        <td className="py-3 px-4">
                          <span className="bg-emerald-50 text-emerald-700 px-2 py-1 rounded-full text-[10px] font-bold border border-emerald-200">
                            Normal
                          </span>
                        </td>
                        <td className="py-3 px-4 text-gray-900">&lt; 70%</td>
                        <td className="py-3 px-4">Normal (q=0.6, 800px)</td>
                        <td className="py-3 px-4">Feed: 72h / Mensagens: 15d</td>
                        <td className="py-3 px-4">Limite padrão (Rollover 2.0× max)</td>
                      </tr>
                      <tr className={healthCheck?.currentState === 'Alerta' ? 'bg-amber-50/40' : ''}>
                        <td className="py-3 px-4">
                          <span className="bg-amber-50 text-amber-700 px-2 py-1 rounded-full text-[10px] font-bold border border-amber-200">
                            Alerta (Stress)
                          </span>
                        </td>
                        <td className="py-3 px-4 text-gray-900">70% – 80%</td>
                        <td className="py-3 px-4">Agressiva (q=0.4, 600px)</td>
                        <td className="py-3 px-4">Limpeza preventiva de hora a hora</td>
                        <td className="py-3 px-4">Rollover reduzido para 1.5× max</td>
                      </tr>
                      <tr className={healthCheck?.currentState === 'Crítico' ? 'bg-rose-50/40' : ''}>
                        <td className="py-3 px-4">
                          <span className="bg-rose-50 text-rose-700 px-2 py-1 rounded-full text-[10px] font-bold border border-rose-200">
                            Crítico
                          </span>
                        </td>
                        <td className="py-3 px-4 text-gray-900">80% – 90%</td>
                        <td className="py-3 px-4">Extrema (q=0.2, 400px, máx 30s vídeo)</td>
                        <td className="py-3 px-4">Limpeza forçada (Feed: 48h / Mensagens: 10d)</td>
                        <td className="py-3 px-4">Quota reduzida para 70% (Rollover 0×)</td>
                      </tr>
                      <tr className={healthCheck?.currentState === 'Emergência' ? 'bg-red-50' : ''}>
                        <td className="py-3 px-4">
                          <span className="bg-red-100 text-red-800 px-2 py-1 rounded-full text-[10px] font-bold border border-red-200 animate-pulse">
                            Emergência
                          </span>
                        </td>
                        <td className="py-3 px-4 text-gray-900">&gt;= 90%</td>
                        <td className="py-3 px-4">Extrema (q=0.2, 400px, máx 30s vídeo)</td>
                        <td className="py-3 px-4">Limpeza imediata (Feed: 24h / Mensagens: 5d)</td>
                        <td className="py-3 px-4">Bloqueio parcial (Apenas Verificados), Quota 50%</td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>

              {/* HISTÓRICO DE AÇÕES DO AGENTE AUTÓNOMO */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-4">
                <div className="flex items-center justify-between border-b border-gray-100 pb-3">
                  <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2">
                    <Bot className="w-4 h-4 text-indigo-600 animate-pulse" />
                    <span>Ações Inteligentes Recentes (Histórico de Automação IA)</span>
                  </h3>
                  {healthCheck && (
                    <span className="text-[10px] font-bold text-gray-400">
                      Último varrimento: {new Date(healthCheck.lastCheckTime || Date.now()).toLocaleTimeString()}
                    </span>
                  )}
                </div>

                {healthCheck?.actionsTaken && healthCheck.actionsTaken.length > 0 ? (
                  <div className="space-y-3 max-h-96 overflow-y-auto pr-1">
                    {healthCheck.actionsTaken.map((act: any) => (
                      <div key={act.id} className="flex items-start gap-3 p-3 bg-gray-50 rounded-xl border border-gray-100 text-xs transition-colors hover:bg-gray-100/50">
                        <div className="p-1.5 rounded-lg bg-indigo-50 text-indigo-600 shrink-0">
                          <Bot className="w-4 h-4" />
                        </div>
                        <div className="flex-1 space-y-0.5">
                          <div className="flex items-center justify-between">
                            <span className="font-extrabold text-indigo-950 uppercase tracking-wide text-[9px]">
                              {act.action_type === 'mudança_estado_storage' ? 'Estado Alterado ⚡' : 'Correção Preventiva 🛠️'}
                            </span>
                            <span className="text-[10px] text-gray-400 font-semibold">
                              {new Date(act.executed_at).toLocaleString()}
                            </span>
                          </div>
                          <p className="text-gray-700 font-semibold leading-relaxed">
                            {act.description}
                          </p>
                        </div>
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="text-center py-8 text-xs text-gray-400 font-semibold">
                    Nenhuma ação de automação registada pelo Agente Autónomo até ao momento.
                  </div>
                )}
              </div>
            </div>
          )}
          {activeSection === 'compression' && (
            <div className="space-y-6 max-w-6xl mx-auto">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-gray-200 pb-4">
                <div>
                  <h1 className="text-xl md:text-2xl font-extrabold text-gray-900 flex items-center gap-2">
                    <TrendingUp className="w-6 h-6 text-indigo-600" />
                    <span>Compressão & Métricas 📊</span>
                  </h1>
                  <p className="text-xs text-gray-500 mt-1">
                    Monitorização de tamanhos originais vs. comprimidos e eficiência de armazenamento de mídia
                  </p>
                </div>

                <button
                  onClick={fetchCompressionStats}
                  className="self-start sm:self-auto flex items-center gap-2 bg-white hover:bg-gray-50 text-gray-700 text-xs font-bold px-3.5 py-2 rounded-xl border border-gray-200 transition-colors shadow-xs cursor-pointer"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${loadingCompression ? 'animate-spin' : ''}`} />
                  <span>Atualizar Métricas</span>
                </button>
              </div>

              {/* ALERTS SECTION */}
              {compressionStats?.alerts && compressionStats.alerts.length > 0 && (
                <div className="space-y-2">
                  {compressionStats.alerts.map((alert: any, idx: number) => (
                    <div key={idx} className={`p-4 rounded-2xl border flex items-start gap-3 ${
                      alert.level === 'critical' ? 'bg-rose-50 border-rose-200 text-rose-900' : 'bg-amber-50 border-amber-200 text-amber-900'
                    }`}>
                      <AlertTriangle className={`w-5 h-5 mt-0.5 shrink-0 ${alert.level === 'critical' ? 'text-rose-600' : 'text-amber-600'}`} />
                      <div className="flex-1">
                        <span className="font-bold text-xs uppercase tracking-wider block">
                          Alerta do Agente de Compressão ({alert.level === 'critical' ? 'Crítico' : 'Aviso'})
                        </span>
                        <p className="text-xs font-medium mt-0.5">{alert.message}</p>
                      </div>
                    </div>
                  ))}
                </div>
              )}

              {/* STATS CARDS */}
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-2">
                  <span className="text-xs font-bold text-gray-500 uppercase tracking-wider">Média 7 Dias</span>
                  <div className="text-3xl font-black text-gray-900">
                    {loadingCompression ? '...' : `${compressionStats?.avg_ratio_7d || 0}%`}
                  </div>
                  <span className="text-[10px] font-semibold text-indigo-600">Taxa de compressão (comprimido / original)</span>
                </div>

                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-2">
                  <span className="text-xs font-bold text-gray-500 uppercase tracking-wider">Média 30 Dias</span>
                  <div className="text-3xl font-black text-gray-900">
                    {loadingCompression ? '...' : `${compressionStats?.avg_ratio_30d || 0}%`}
                  </div>
                  <span className="text-[10px] font-semibold text-emerald-600">Eficiência mensal</span>
                </div>

                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-2">
                  <span className="text-xs font-bold text-gray-500 uppercase tracking-wider">Alertas Ativos</span>
                  <div className="text-3xl font-black text-gray-900">
                    {loadingCompression ? '...' : `${compressionStats?.alerts?.length || 0}`}
                  </div>
                  <span className="text-[10px] font-semibold text-amber-600">Requer supervisão</span>
                </div>

                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4 space-y-2">
                  <span className="text-xs font-bold text-gray-500 uppercase tracking-wider">Estado da IA</span>
                  <div className="text-2xl font-black text-emerald-600 flex items-center gap-2">
                    <CheckCircle2 className="w-5 h-5 text-emerald-600" />
                    <span>Monitorizando</span>
                  </div>
                  <span className="text-[10px] font-semibold text-gray-500">Verificação a cada 6h</span>
                </div>
              </div>

              {/* DISTRIBUTION BY FILE TYPE */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-4">
                <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2 border-b border-gray-100 pb-3">
                  <HardDrive className="w-4 h-4 text-indigo-600" />
                  <span>Estatísticas Detalhadas por Tipo de Ficheiro</span>
                </h3>

                <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                  {['image', 'video', 'audio'].map((typeKey) => {
                    const item = compressionStats?.distribution_by_type?.[typeKey] || { count: 0, avg_ratio: 0, original_bytes: 0, compressed_bytes: 0 };
                    const savedBytes = Math.max(0, item.original_bytes - item.compressed_bytes);
                    const savedMB = (savedBytes / (1024 * 1024)).toFixed(2);
                    const origMB = (item.original_bytes / (1024 * 1024)).toFixed(2);
                    const typeLabel = typeKey === 'image' ? 'Imagens (WebP)' : typeKey === 'video' ? 'Vídeos MP4' : 'Áudios WebM';

                    return (
                      <div key={typeKey} className="bg-gray-50 rounded-2xl p-4 border border-gray-100 space-y-3">
                        <div className="flex items-center justify-between">
                          <span className="font-extrabold text-xs text-gray-900 uppercase tracking-wider">{typeLabel}</span>
                          <span className="bg-indigo-100 text-indigo-700 text-[10px] font-bold px-2 py-0.5 rounded-full">
                            {item.count} ficheiros
                          </span>
                        </div>
                        <div className="space-y-1 text-xs">
                          <div className="flex justify-between text-gray-600">
                            <span>Taxa Média:</span>
                            <span className="font-black text-gray-900">{item.avg_ratio}%</span>
                          </div>
                          <div className="flex justify-between text-gray-600">
                            <span>Tamanho Original:</span>
                            <span className="font-bold text-gray-900">{origMB} MB</span>
                          </div>
                          <div className="flex justify-between text-gray-600">
                            <span>Espaço Poupado:</span>
                            <span className="font-black text-emerald-600">{savedMB} MB</span>
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* RECENT METRICS TABLE */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 space-y-4">
                <h3 className="font-extrabold text-gray-900 text-sm flex items-center gap-2 border-b border-gray-100 pb-3">
                  <Activity className="w-4 h-4 text-indigo-600" />
                  <span>Registo Recente de Uploads & Compressão</span>
                </h3>

                <div className="overflow-x-auto">
                  <table className="w-full text-left text-xs">
                    <thead>
                      <tr className="border-b border-gray-100 text-gray-400 font-bold uppercase text-[10px]">
                        <th className="py-2.5 px-3">Data / Hora</th>
                        <th className="py-2.5 px-3">Tipo</th>
                        <th className="py-2.5 px-3">Original</th>
                        <th className="py-2.5 px-3">Comprimido</th>
                        <th className="py-2.5 px-3">Taxa (%)</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-gray-50 text-gray-700 font-medium">
                      {compressionStats?.recent_metrics && compressionStats.recent_metrics.length > 0 ? (
                        compressionStats.recent_metrics.map((row: any, i: number) => (
                          <tr key={i} className="hover:bg-gray-50">
                            <td className="py-2.5 px-3">{new Date(row.created_at).toLocaleString()}</td>
                            <td className="py-2.5 px-3 uppercase font-bold text-indigo-600">{row.tipo}</td>
                            <td className="py-2.5 px-3">{(Number(row.tamanho_original) / (1024 * 1024)).toFixed(2)} MB</td>
                            <td className="py-2.5 px-3">{(Number(row.tamanho_comprimido) / (1024 * 1024)).toFixed(2)} MB</td>
                            <td className="py-2.5 px-3 font-bold text-gray-900">{row.compression_ratio}%</td>
                          </tr>
                        ))
                      ) : (
                        <tr>
                          <td colSpan={5} className="py-6 text-center text-gray-400">Nenhum registo de compressão recente encontrado.</td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {activeSection === 'seed_agents' && (
            <SeedAgentsManagement showToast={showToast} />
          )}
        </main>
      </div>

      {/* INSPECT USER ACTIVITY MODAL */}
      {inspectUserActivity && (
        <div className="fixed inset-0 bg-gray-900/40 backdrop-blur-xs flex items-center justify-center p-4 z-50">
          <div className="bg-white border border-gray-100 w-full max-w-md rounded-2xl p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-gray-100 pb-3">
              <h3 className="font-extrabold text-gray-900 text-base flex items-center gap-2">
                <Users className="w-5 h-5 text-indigo-600" />
                <span>Atividade de {inspectUserActivity.fullName}</span>
              </h3>
              <button
                onClick={() => setInspectUserActivity(null)}
                className="p-1 text-gray-400 hover:text-gray-600 cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-3 text-xs">
              <div className="bg-gray-50 p-3 rounded-xl border border-gray-100 space-y-1">
                <span className="text-gray-500 text-[10px] uppercase font-bold block">
                  Idade da Conta
                </span>
                <span className="text-base font-extrabold text-gray-900">
                  {inspectUserActivity.accountAgeDays} dias
                </span>
              </div>

              <div className="bg-gray-50 p-3 rounded-xl border border-gray-100 space-y-1">
                <span className="text-gray-500 text-[10px] uppercase font-bold block">
                  Dias Ativos (Mês)
                </span>
                <span className="text-base font-extrabold text-indigo-600">
                  {inspectUserActivity.loginDaysMonth} dias
                </span>
              </div>

              <div className="bg-gray-50 p-3 rounded-xl border border-gray-100 space-y-1">
                <span className="text-gray-500 text-[10px] uppercase font-bold block">
                  Posts (Últimos 30d)
                </span>
                <span className="text-base font-extrabold text-gray-900">
                  {inspectUserActivity.postsCount30}
                </span>
              </div>

              <div className="bg-gray-50 p-3 rounded-xl border border-gray-100 space-y-1">
                <span className="text-gray-500 text-[10px] uppercase font-bold block">
                  Comentários (30d)
                </span>
                <span className="text-base font-extrabold text-gray-900">
                  {inspectUserActivity.commentsCount30}
                </span>
              </div>
            </div>

            <button
              onClick={() => setInspectUserActivity(null)}
              className="w-full bg-gray-100 hover:bg-gray-200 text-gray-800 font-bold text-xs py-2.5 rounded-xl transition-colors cursor-pointer"
            >
              Fechar Relatório
            </button>
          </div>
        </div>
      )}

      {/* RESPOND SUGGESTION MODAL */}
      {respondingSuggestion && (
        <div className="fixed inset-0 bg-gray-900/40 backdrop-blur-xs flex items-center justify-center p-4 z-50">
          <div className="bg-white border border-gray-100 w-full max-w-lg rounded-2xl p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-gray-100 pb-3">
              <h3 className="font-extrabold text-gray-900 text-base flex items-center gap-2">
                <Lightbulb className="w-5 h-5 text-indigo-600" />
                <span>Responder à Sugestão de {respondingSuggestion.userName}</span>
              </h3>
              <button
                onClick={() => setRespondingSuggestion(null)}
                className="p-1 text-gray-400 hover:text-gray-600 cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="bg-indigo-50/50 p-3 rounded-xl border border-indigo-100 space-y-1 text-xs">
              <span className="text-indigo-600 font-bold uppercase text-[10px]">Sugestão Original</span>
              <p className="text-gray-700 italic">"{respondingSuggestion.originalText}"</p>
            </div>

            <div className="space-y-1">
              <label className="text-xs font-bold text-gray-700">Resposta da Administração</label>
              <textarea
                value={responseText}
                onChange={(e) => setResponseText(e.target.value)}
                rows={4}
                className="w-full bg-white border border-gray-200 rounded-xl p-3 text-xs text-gray-900 placeholder-gray-400 focus:outline-none focus:border-indigo-500 shadow-xs"
              />
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                onClick={() => setRespondingSuggestion(null)}
                className="px-4 py-2 bg-gray-100 hover:bg-gray-200 text-gray-700 text-xs font-bold rounded-xl cursor-pointer"
              >
                Cancelar
              </button>
              <button
                onClick={handleRespondSuggestion}
                className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-xl shadow-xs flex items-center gap-1.5 cursor-pointer"
              >
                <Send className="w-3.5 h-3.5" />
                <span>Enviar Resposta</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* BROADCAST NOTIFICATION MODAL */}
      {notifyModalOpen && (
        <div className="fixed inset-0 bg-gray-900/40 backdrop-blur-xs flex items-center justify-center p-4 z-50">
          <div className="bg-white border border-gray-100 w-full max-w-md rounded-2xl p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-gray-100 pb-3">
              <h3 className="font-extrabold text-gray-900 text-base flex items-center gap-2">
                <Bell className="w-5 h-5 text-indigo-600" />
                <span>Enviar Notificação Push</span>
              </h3>
              <button
                onClick={() => setNotifyModalOpen(false)}
                className="p-1 text-gray-400 hover:text-gray-600 cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <p className="text-xs text-gray-500">
              {selectedUserIds.length > 0
                ? `A enviar para ${selectedUserIds.length} utilizador(es) selecionado(s).`
                : 'A enviar para TODOS os utilizadores da plataforma.'}
            </p>

            <div className="space-y-1">
              <label className="text-xs font-bold text-gray-700">Mensagem</label>
              <textarea
                value={notifyMessage}
                onChange={(e) => setNotifyMessage(e.target.value)}
                placeholder="Escreva a notificação que será exibida..."
                rows={3}
                className="w-full bg-white border border-gray-200 rounded-xl p-3 text-xs text-gray-900 placeholder-gray-400 focus:outline-none focus:border-indigo-500 shadow-xs"
              />
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                onClick={() => setNotifyModalOpen(false)}
                className="px-4 py-2 bg-gray-100 hover:bg-gray-200 text-gray-700 text-xs font-bold rounded-xl cursor-pointer"
              >
                Cancelar
              </button>
              <button
                onClick={handleSendBroadcastNotification}
                disabled={sendingNotify}
                className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-xl shadow-xs flex items-center gap-1.5 cursor-pointer"
              >
                <Send className="w-3.5 h-3.5" />
                <span>{sendingNotify ? 'A enviar...' : 'Disparar Notificação'}</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
