import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { X, UserX, CheckCircle, ArrowLeft } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { useAppStore } from '../store';
import { apiFetch } from '../utils/api';
import { KonexaoLogo } from '../components/ui/KonexaoLogo';
import { AuthorProfileModal } from '../components/feed/AuthorProfileModal';

export const ConexoesPage: React.FC = () => {
  const { currentUser } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const { conversations, setConversations, setActiveConversation } = useAppStore();

  const [conexoesTab, setConexoesTab] = useState<'conectados' | 'solicitacoes'>(
    (location.state as any)?.initialTab || 'conectados'
  );
  const [selectedAuthorModal, setSelectedAuthorModal] = useState<any | null>(null);
  const [blockModalUser, setBlockModalUser] = useState<any | null>(null);
  const [conectadosList, setConectadosList] = useState<any[]>([]);
  const [solicitacoesList, setSolicitacoesList] = useState<any[]>([]);

  useEffect(() => {
    if (!currentUser) {
      setConectadosList([]);
      setSolicitacoesList([]);
      return;
    }
    apiFetch('/api/connections')
      .then(res => res.json())
      .then(data => {
        if (Array.isArray(data)) {
          const connected = data.filter((c: any) => c.status === 'accepted').map((c: any) => {
            const otherName = c.otherUserName || c.connectedUserName;
            const otherPhone = c.otherUserPhone || c.connectedUserPhone;
            const otherAvatar = c.otherUserAvatar || c.connectedUserAvatar;
            return {
              id: c.id,
              otherUserId: c.userId === currentUser?.id ? c.connectedUserId : c.userId,
              name: otherName || 'Utilizador',
              role: otherPhone || 'Konectado',
              phone: otherPhone,
              img: otherAvatar || 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150'
            };
          });
          const requests = data.filter((c: any) => c.status === 'pending' && c.connectedUserId === currentUser?.id).map((c: any) => {
            const senderName = c.requesterName || c.otherUserName || c.connectedUserName || 'Utilizador';
            const senderPhone = c.requesterPhone || c.otherUserPhone || c.connectedUserPhone;
            const senderAvatar = c.requesterAvatar || c.otherUserAvatar || c.connectedUserAvatar;
            return {
              id: c.id,
              otherUserId: c.userId,
              name: senderName,
              role: senderPhone || 'Solicitante',
              phone: senderPhone,
              img: senderAvatar || 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150'
            };
          });
          setConectadosList(connected);
          setSolicitacoesList(requests);
        } else {
          setConectadosList(data.connected || []);
          setSolicitacoesList(data.requests || []);
        }
      })
      .catch(console.error);
  }, [currentUser?.id]);

  const handleOpenUserModal = (authorData: any) => {
    const isOwn = Boolean(
      currentUser &&
        ((authorData?.id && currentUser.id && authorData.id === currentUser.id) ||
          (authorData?.name && (currentUser.fullName || (currentUser as any).name) && authorData.name === (currentUser.fullName || (currentUser as any).name)) ||
          (authorData?.phone && currentUser.phone && authorData.phone === currentUser.phone))
    );
    if (isOwn) {
      navigate('/perfil');
    } else {
      setSelectedAuthorModal(authorData);
    }
  };

  const handleAcceptRequest = async (request: any) => {
    try {
      await apiFetch(`/api/connections/${request.id}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: 'accepted' })
      });
      setSolicitacoesList(prev => prev.filter((s) => s.id !== request.id));
      setConectadosList(prev => [request, ...prev]);
    } catch (err) {
      console.error('Error accepting connection request:', err);
    }
  };

  const handleRejectRequest = async (id: string) => {
    try {
      await apiFetch(`/api/connections/${id}`, { method: 'DELETE' });
      setSolicitacoesList(prev => prev.filter((s) => s.id !== id));
    } catch (err) {
      console.error('Error rejecting connection request:', err);
    }
  };

  const handleDisconnect = async (id: string) => {
    try {
      await apiFetch(`/api/connections/${id}`, { method: 'DELETE' });
      setConectadosList(prev => prev.filter((c) => c.id !== id));
    } catch (err) {
      console.error('Error disconnecting connection:', err);
    }
  };

  const handleOpenChat = async (item: any) => {
    const targetUserId = item.otherUserId || item.id;
    try {
      const res = await apiFetch('/api/conversations', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ participantId: targetUserId, type: 'direct' })
      });
      if (res.ok) {
        const conv = await res.json();
        setConversations([conv, ...conversations.filter(c => c.id !== conv.id)]);
        setActiveConversation(conv);
      }
    } catch (e) {
      console.error('Error opening chat from connection:', e);
    }
    navigate('/conversas');
  };

  const handleApplyBlock = async (type: 'partial' | 'full') => {
    if (!blockModalUser) return;
    try {
      await apiFetch('/api/blocks', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          blockedId: blockModalUser.id || blockModalUser.user_id,
          type
        })
      });
      setConectadosList(prev => prev.filter(c => c.id !== blockModalUser.id));
      setSolicitacoesList(prev => prev.filter(s => s.id !== blockModalUser.id));
    } catch (err) {
      console.error('Error applying block:', err);
    } finally {
      setBlockModalUser(null);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-gray-50 flex flex-col overflow-y-auto">
      <header className="sticky top-0 z-30 bg-white border-b border-gray-100 shadow-xs">
        <div className="max-w-md mx-auto w-full h-16 px-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <KonexaoLogo className="w-8 h-8" />
          </div>

          <h2 className="font-black text-gray-900 text-base tracking-tight">Konexões</h2>

          <button
            onClick={() => navigate(-1)}
            className="w-11 h-11 rounded-full bg-gray-100 hover:bg-gray-200 flex items-center justify-center text-gray-700 font-bold transition-colors shrink-0"
            title="Voltar"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
        </div>
      </header>

      <main className="flex-1 max-w-md mx-auto w-full p-4 space-y-4 pb-12">
        {!currentUser ? (
          <div className="bg-white rounded-3xl p-8 shadow-sm border border-gray-100 text-center space-y-4">
            <h3 className="font-black text-gray-900 text-base">Konexões</h3>
            <p className="text-xs text-gray-600 leading-relaxed">
              Está em modo de acesso livre. Entre na sua conta ou crie uma para adicionar e gerir as suas conexões.
            </p>
            <div className="grid grid-cols-2 gap-2.5 pt-1">
              <button
                onClick={() => navigate('/login')}
                className="py-2.5 px-4 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-bold text-xs shadow-sm cursor-pointer"
              >
                Entrar
              </button>
              <button
                onClick={() => navigate('/register')}
                className="py-2.5 px-4 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-800 font-bold text-xs cursor-pointer"
              >
                Criar Conta
              </button>
            </div>
          </div>
        ) : (
        <div className="space-y-4">
          <div className="grid grid-cols-2 gap-2 bg-gray-200/60 p-1 rounded-2xl">
            <button
              onClick={() => setConexoesTab('conectados')}
              className={`py-2.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                conexoesTab === 'conectados'
                  ? 'bg-white text-indigo-600 shadow-sm'
                  : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              {currentUser?.gender === 'Feminino' ? 'Konectadas' : 'Konectados'} ({conectadosList.length})
            </button>
            <button
              onClick={() => setConexoesTab('solicitacoes')}
              className={`py-2.5 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                conexoesTab === 'solicitacoes'
                  ? 'bg-white text-indigo-600 shadow-sm'
                  : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              Solicitações ({solicitacoesList.length})
            </button>
          </div>

          {conexoesTab === 'conectados' && (
            <div className="space-y-3">
              {conectadosList.length === 0 ? (
                <div className="bg-white rounded-3xl p-8 text-center text-gray-600 text-xs font-semibold border border-gray-100">
                  Ainda não possui {currentUser?.gender === 'Feminino' ? 'Konectadas' : 'Konectados'}.
                </div>
              ) : (
                conectadosList.map((item, i) => (
                  <div
                    key={item.id || i}
                    className="p-4 bg-white rounded-3xl border border-gray-100 shadow-xs space-y-3"
                  >
                    <div className="flex items-center gap-3">
                      <img
                        src={item.img}
                        alt={item.name}
                        onClick={() => handleOpenUserModal({
                          id: item.id,
                          name: item.name,
                          avatar: item.img,
                          phone: item.phone,
                          province: item.role,
                          isConnected: true
                        })}
                        className="w-12 h-12 rounded-full object-cover shadow-xs border border-gray-100 cursor-pointer hover:opacity-80 transition-opacity"
                      />
                      <div>
                        <h4
                          onClick={() => handleOpenUserModal({
                            id: item.id,
                            name: item.name,
                            avatar: item.img,
                            phone: item.phone,
                            province: item.role,
                            isConnected: true
                          })}
                          className="font-bold text-sm text-gray-900 leading-tight cursor-pointer hover:text-indigo-600 hover:underline transition-colors"
                        >
                          {item.name}
                        </h4>
                        <span className="text-xs text-gray-600 font-medium block mt-0.5">{item.role}</span>
                      </div>
                    </div>

                    <div className="grid grid-cols-3 gap-2 pt-2 border-t border-gray-100">
                      {item.id !== currentUser?.id && item.phone !== currentUser?.phone ? (
                        <button
                          onClick={() => handleOpenChat(item)}
                          className="py-2 px-1 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 font-extrabold text-[10px] rounded-xl transition-all text-center flex items-center justify-center gap-1 active:scale-95 cursor-pointer"
                        >
                          Conversar
                        </button>
                      ) : (
                        <div className="py-2 px-1 bg-gray-50 text-gray-400 font-bold text-[10px] rounded-xl text-center flex items-center justify-center">
                          A sua conta
                        </div>
                      )}

                      <button
                        onClick={() => handleDisconnect(item.id)}
                        className="py-2 px-1 bg-gray-100 hover:bg-gray-200 text-gray-600 font-extrabold text-[10px] rounded-xl transition-all text-center flex items-center justify-center gap-1 active:scale-95 cursor-pointer"
                      >
                        Deskonectar
                      </button>

                      <button
                        onClick={() => setBlockModalUser(item)}
                        className="py-2 px-1 bg-red-50 hover:bg-red-100 text-red-600 font-extrabold text-[10px] rounded-xl transition-all text-center flex items-center justify-center gap-1 active:scale-95 cursor-pointer"
                      >
                        Bloquear
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          )}

          {conexoesTab === 'solicitacoes' && (
            <div className="space-y-3">
              {solicitacoesList.length === 0 ? (
                <div className="bg-white rounded-3xl p-8 text-center text-gray-600 text-xs font-semibold border border-gray-100">
                  Nenhuma solicitação de Konexão pendente.
                </div>
              ) : (
                solicitacoesList.map((item, i) => (
                  <div
                    key={item.id || i}
                    className="p-4 bg-white rounded-3xl border border-gray-100 shadow-xs space-y-3"
                  >
                    <div className="flex items-center gap-3">
                      <img
                        src={item.img}
                        alt={item.name}
                        onClick={() => handleOpenUserModal({
                          id: item.id,
                          name: item.name,
                          avatar: item.img,
                          phone: item.phone,
                          province: item.role,
                          isConnected: false
                        })}
                        className="w-12 h-12 rounded-full object-cover shadow-xs border border-gray-100 cursor-pointer hover:opacity-80 transition-opacity"
                      />
                      <div>
                        <h4
                          onClick={() => handleOpenUserModal({
                            id: item.id,
                            name: item.name,
                            avatar: item.img,
                            phone: item.phone,
                            province: item.role,
                            isConnected: false
                          })}
                          className="font-bold text-sm text-gray-900 leading-tight cursor-pointer hover:text-indigo-600 hover:underline transition-colors"
                        >
                          {item.name}
                        </h4>
                        <span className="text-xs text-gray-600 font-medium block mt-0.5">{item.role}</span>
                      </div>
                    </div>

                    <div className="grid grid-cols-2 gap-2 pt-2 border-t border-gray-100">
                      <button
                        onClick={() => handleAcceptRequest(item)}
                        className="py-2 px-3 bg-indigo-600 hover:bg-indigo-500 text-white font-extrabold text-[11px] rounded-xl transition-all text-center flex items-center justify-center gap-1 active:scale-95 cursor-pointer shadow-xs"
                      >
                        Aceitar
                      </button>
                      <button
                        onClick={() => handleRejectRequest(item.id)}
                        className="py-2 px-3 bg-gray-200 hover:bg-gray-300 text-gray-700 font-extrabold text-[11px] rounded-xl transition-all text-center flex items-center justify-center gap-1 active:scale-95 cursor-pointer"
                      >
                        Recusar
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          )}

          {selectedAuthorModal && (
            <AuthorProfileModal
              author={selectedAuthorModal}
              currentUser={currentUser}
              onClose={() => setSelectedAuthorModal(null)}
              onEditProfile={() => {
                setSelectedAuthorModal(null);
                navigate('/perfil');
              }}
              onStartChat={(author) => {
                setSelectedAuthorModal(null);
                handleOpenChat({ name: author.name, img: author.avatar || '', phone: author.phone || '' });
              }}
              onDisconnect={(author) => {
                handleDisconnect(author.id);
              }}
            />
          )}

          {blockModalUser && (
            <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
              <div className="bg-white rounded-3xl p-6 max-w-sm w-full shadow-2xl space-y-4 max-h-[90vh] overflow-y-auto">
                <h3 className="font-black text-gray-900 text-base">Bloquear {blockModalUser.name}</h3>

                <div className="space-y-3 text-xs text-gray-600">
                  <div className="p-3 bg-amber-50 rounded-2xl border border-amber-200">
                    <span className="font-bold text-amber-900 block mb-0.5">Bloqueio Parcial</span>
                    <p className="text-[11px]">
                      Pode ver publicações e perfil, mas não pode interagir (comentar, reagir ou enviar mensagens diretas).
                    </p>
                    <button
                      onClick={() => handleApplyBlock('partial')}
                      className="mt-2 text-[10px] font-bold text-amber-800 underline cursor-pointer"
                    >
                      Aplicar Bloqueio Parcial
                    </button>
                  </div>

                  <div className="p-3 bg-red-50 rounded-2xl border border-red-200">
                    <span className="font-bold text-red-900 block mb-0.5">Bloqueio Total</span>
                    <p className="text-[11px]">
                      Não é encontrado em nenhuma parte da plataforma, exceto no Mercado para ver anúncios públicos.
                    </p>
                    <button
                      onClick={() => handleApplyBlock('full')}
                      className="mt-2 text-[10px] font-bold text-red-800 underline cursor-pointer"
                    >
                      Aplicar Bloqueio Total
                    </button>
                  </div>
                </div>

                <button
                  onClick={() => setBlockModalUser(null)}
                  className="w-full py-2.5 bg-gray-100 hover:bg-gray-200 text-gray-700 font-bold text-xs rounded-xl transition-colors"
                >
                  Cancelar
                </button>
              </div>
            </div>
          )}
        </div>
        )}
      </main>
    </div>
  );
};
