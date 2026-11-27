import React, { useState, useEffect, useRef } from 'react';
import { Mic, MicOff, Volume2, VolumeX, PhoneOff, Minimize2, MapPin, Radio, Video, VideoOff, PhoneCall } from 'lucide-react';
import { KonexaoLogo } from '../ui/KonexaoLogo';
import { supabase } from '../../utils/supabase';
import { apiFetch } from '../../utils/api';
import { useAppStore } from '../../store';

export const iceServers = [
  { urls: 'stun:stun.l.google.com:19302' },
  { urls: 'stun:stun1.l.google.com:19302' },
  { urls: 'stun:stun2.l.google.com:19302' },
  { urls: 'stun:stun3.l.google.com:19302' },
  { urls: 'stun:stun4.l.google.com:19302' },
];

interface VoiceCallOverlayProps {
  contact: {
    id: string;
    name: string;
    phone: string;
    location: string;
    avatar?: string;
    callType?: 'voz' | 'video';
    conversationId?: string;
    isIncoming?: boolean;
  };
  onEndCall: (durationSeconds: number) => void;
}

export const VoiceCallOverlay: React.FC<VoiceCallOverlayProps> = ({ contact, onEndCall }) => {
  const [callDuration, setCallDuration] = useState(0);
  const [connectingSeconds, setConnectingSeconds] = useState(0);
  const [showNoAnswerModal, setShowNoAnswerModal] = useState(false);
  const [isMuted, setIsMuted] = useState(false);
  const [isSpeaker, setIsSpeaker] = useState(true);
  const [isVideoOff, setIsVideoOff] = useState(false);
  const [isMinimized, setIsMinimized] = useState(false);
  const [callStatus, setCallStatus] = useState<'connecting' | 'connected'>('connecting');
  const [mediaErrorMsg, setMediaErrorMsg] = useState<string | null>(null);

  const localVideoRef = useRef<HTMLVideoElement | null>(null);
  const remoteVideoRef = useRef<HTMLVideoElement | null>(null);
  const peerConnectionRef = useRef<RTCPeerConnection | null>(null);
  const localStreamRef = useRef<MediaStream | null>(null);

  const isVideoCall = contact.callType === 'video';
  const channelName = `call-room-${contact.conversationId || contact.id}`;

  const triggerMissedCallNotification = () => {
    // Notify recipient and register in system notifications + messages
    apiFetch('/api/notifications/missed-call', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        callerName: contact.name,
        conversationId: contact.conversationId,
        recipientId: contact.id
      })
    }).catch(console.error);

    // Update conversation unread badge in Zustand store
    const storeConvs = useAppStore.getState().conversations;
    const updated = storeConvs.map((c) => {
      if (c.id === contact.conversationId || (contact.id && c.participantIds?.includes(contact.id))) {
        return {
          ...c,
          lastMessageText: '📞 Chamada de voz perdida',
          lastMessageTime: new Date().toISOString(),
          unreadCount: (c.unreadCount || 0) + 1
        };
      }
      return c;
    });
    useAppStore.getState().setConversations(updated);
  };

  const handleFinishCall = (durationSecs: number) => {
    if (callStatus === 'connecting' || durationSecs === 0) {
      triggerMissedCallNotification();
    }
    onEndCall(durationSecs);
  };

  // WebRTC Initialization & Realtime Signaling
  useEffect(() => {
    // If outgoing call, trigger push notification to recipient
    if (!contact.isIncoming && contact.id) {
      apiFetch('/api/calls/start', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          recipientId: contact.id,
          callType: isVideoCall ? 'video' : 'voz',
          conversationId: contact.conversationId,
          callerName: contact.name
        })
      }).catch(console.error);
    }

    const rawUrl = (import.meta as any).env.VITE_SUPABASE_URL;
    if (!rawUrl || rawUrl.includes('placeholder')) {
      setCallStatus('connected');
      return;
    }

    const existingChannel = supabase.getChannels().find((c: any) => c.topic === `realtime:${channelName}`);
    if (existingChannel) {
      supabase.removeChannel(existingChannel);
    }
    let channel = supabase.channel(channelName);

    const initWebRTC = async () => {
      try {
        const pc = new RTCPeerConnection({ iceServers });
        peerConnectionRef.current = pc;

        // Get local user media
        try {
          const stream = await navigator.mediaDevices.getUserMedia({
            audio: true,
            video: isVideoCall
          });
          localStreamRef.current = stream;

          if (localVideoRef.current && isVideoCall) {
            localVideoRef.current.srcObject = stream;
          }

          stream.getTracks().forEach((track) => pc.addTrack(track, stream));
        } catch (mediaErr) {
          console.warn('Microphone/Camera permission notice:', mediaErr);
          setMediaErrorMsg('Permissão de microfone/câmara negada nas definições do navegador');
        }

        // On remote track received
        pc.ontrack = (event) => {
          if (remoteVideoRef.current && event.streams[0]) {
            remoteVideoRef.current.srcObject = event.streams[0];
            setCallStatus('connected');
          }
        };

        // ICE candidate handler
        pc.onicecandidate = (event) => {
          if (event.candidate) {
            channel.send({
              type: 'broadcast',
              event: 'ice-candidate',
              payload: { candidate: event.candidate }
            });
          }
        };

        pc.onconnectionstatechange = () => {
          if (pc.connectionState === 'connected') {
            setCallStatus('connected');
          }
        };

        // Listen for signaling events via Realtime Broadcast
        channel
          .on('broadcast', { event: 'callee-ready' }, async () => {
            if (!pc || contact.isIncoming) return;
            // Caller receives callee-ready, creates and sends offer
            try {
              const offer = await pc.createOffer();
              await pc.setLocalDescription(offer);
              channel.send({
                type: 'broadcast',
                event: 'offer',
                payload: { offer }
              });
            } catch (err) {
              console.error('Offer generation error:', err);
            }
          })
          .on('broadcast', { event: 'offer' }, async ({ payload }) => {
            if (!pc || !contact.isIncoming) return; // Only callee handles offer
            try {
              await pc.setRemoteDescription(new RTCSessionDescription(payload.offer));
              const answer = await pc.createAnswer();
              await pc.setLocalDescription(answer);
              channel.send({
                type: 'broadcast',
                event: 'answer',
                payload: { answer }
              });
              setCallStatus('connected');
            } catch (err) {
              console.error('Error handling offer:', err);
            }
          })
          .on('broadcast', { event: 'answer' }, async ({ payload }) => {
            if (!pc || contact.isIncoming) return; // Only caller handles answer
            try {
              await pc.setRemoteDescription(new RTCSessionDescription(payload.answer));
              setCallStatus('connected');
            } catch (err) {
              console.error('Error handling answer:', err);
            }
          })
          .on('broadcast', { event: 'ice-candidate' }, async ({ payload }) => {
            if (!pc) return;
            try {
              await pc.addIceCandidate(new RTCIceCandidate(payload.candidate));
            } catch (e) {
              console.error('ICE Candidate error:', e);
            }
          })
          .on('broadcast', { event: 'end-call' }, () => {
            onEndCall(callDuration);
          })
          .subscribe(async (status) => {
            if (status === 'SUBSCRIBED') {
              if (contact.isIncoming) {
                // Callee is ready
                channel.send({
                  type: 'broadcast',
                  event: 'callee-ready',
                  payload: {}
                });
              } else {
                // Caller is ready, we can wait for callee-ready.
                // But just in case callee is already subscribed, let's also send an offer right away
                try {
                  const offer = await pc.createOffer();
                  await pc.setLocalDescription(offer);
                  channel.send({
                    type: 'broadcast',
                    event: 'offer',
                    payload: { offer }
                  });
                } catch (err) {
                  console.error('Offer generation error:', err);
                }
              }
            }
          });
      } catch (err) {
        console.error('WebRTC initialization failed:', err);
      }
    };

    initWebRTC();

    return () => {
      if (peerConnectionRef.current) {
        peerConnectionRef.current.close();
      }
      if (localStreamRef.current) {
        localStreamRef.current.getTracks().forEach((track) => track.stop());
      }
      supabase.removeChannel(channel);
    };
  }, [channelName, isVideoCall, onEndCall]);

  // Handle Mute & Video Toggle
  useEffect(() => {
    if (localStreamRef.current) {
      localStreamRef.current.getAudioTracks().forEach((track) => {
        track.enabled = !isMuted;
      });
      localStreamRef.current.getVideoTracks().forEach((track) => {
        track.enabled = !isVideoOff;
      });
    }
  }, [isMuted, isVideoOff]);

  // Service Worker Ongoing Call Notification Integration
  useEffect(() => {
    if (callStatus === 'connected') {
      if ('serviceWorker' in navigator && navigator.serviceWorker.controller) {
        navigator.serviceWorker.controller.postMessage({
          type: 'SHOW_ONGOING_CALL',
          title: `Em chamada com ${contact.name}`,
          body: 'Chamada ativa em curso...',
          tag: 'ongoing-call',
          requireInteraction: false,
          silent: true
        });
      }
    }

    return () => {
      if ('serviceWorker' in navigator && navigator.serviceWorker.controller) {
        navigator.serviceWorker.controller.postMessage({
          type: 'CLOSE_ONGOING_CALL'
        });
      }
    };
  }, [callStatus, contact.name]);

  // Call duration and 1-minute ringing timeout
  useEffect(() => {
    const interval = setInterval(() => {
      if (callStatus === 'connecting') {
        setConnectingSeconds((prev) => {
          if (prev + 1 >= 60) {
            setShowNoAnswerModal(true);
            return 60;
          }
          return prev + 1;
        });
      } else if (callStatus === 'connected') {
        setCallDuration((prev) => prev + 1);
      }
    }, 1000);

    return () => {
      clearInterval(interval);
    };
  }, [callStatus]);

  const handleRetryCall = () => {
    setShowNoAnswerModal(false);
    setConnectingSeconds(0);
    setCallStatus('connecting');
  };

  const formatTimer = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  if (isMinimized) {
    return (
      <div
        onClick={() => setIsMinimized(false)}
        className="fixed bottom-20 right-4 z-50 bg-gray-900 text-white rounded-full px-4 py-2.5 shadow-2xl border border-indigo-500 flex items-center gap-3 cursor-pointer animate-pulse"
      >
        {isVideoCall ? <Video className="w-4 h-4 text-indigo-400" /> : <Radio className="w-4 h-4 text-green-400" />}
        <span className="text-xs font-bold">{contact.name}</span>
        <span className="text-xs text-green-400 font-mono">
          {callStatus === 'connecting' ? `${60 - connectingSeconds}s` : formatTimer(callDuration)}
        </span>
      </div>
    );
  }

  return (
    <div className="fixed inset-0 z-50 bg-gradient-to-b from-gray-900 via-indigo-950 to-gray-950 text-white flex flex-col justify-between p-6 animate-in fade-in duration-300">
      {mediaErrorMsg && (
        <div className="mb-3 bg-red-500/90 text-white text-xs font-bold px-4 py-2.5 rounded-2xl border border-red-400 text-center shadow-lg animate-in fade-in">
          {mediaErrorMsg}
        </div>
      )}
      {/* 1-Minute Ringing Timeout Modal */}
      {showNoAnswerModal && (
        <div className="fixed inset-0 z-60 bg-black/80 backdrop-blur-md flex items-center justify-center p-4 animate-in fade-in">
          <div className="bg-gray-900 border border-white/15 rounded-3xl p-6 max-w-xs w-full text-center shadow-2xl space-y-4">
            <div className="relative mx-auto w-16 h-16">
              <img
                src={contact.avatar || 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150'}
                alt={contact.name}
                className="w-16 h-16 rounded-full object-cover border-2 border-red-500/60 opacity-80"
              />
              <div className="absolute -bottom-1 -right-1 w-7 h-7 rounded-full bg-red-600 text-white flex items-center justify-center shadow-md">
                <PhoneOff className="w-3.5 h-3.5" />
              </div>
            </div>

            <div className="space-y-1">
              <h3 className="font-black text-base text-white">
                {contact.name} não atende
              </h3>
              <p className="text-xs text-gray-300">
                A chamada atingiu o tempo limite de espera (1 minuto).
              </p>
            </div>

            <div className="space-y-2 pt-2">
              <button
                onClick={handleRetryCall}
                className="w-full py-3 bg-indigo-600 hover:bg-indigo-500 text-white font-bold text-xs rounded-2xl flex items-center justify-center gap-2 transition-all active:scale-95 shadow-lg shadow-indigo-600/30 cursor-pointer"
              >
                <PhoneCall className="w-4 h-4" />
                <span>Voltar a Ligar</span>
              </button>

              <button
                onClick={() => {
                  setShowNoAnswerModal(false);
                  onEndCall(0);
                }}
                className="w-full py-2.5 bg-white/10 hover:bg-white/20 text-gray-300 font-bold text-xs rounded-2xl transition-colors cursor-pointer"
              >
                Fechar
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Fixed Topbar */}
      <div className="flex items-center justify-between border-b border-white/10 pb-4 z-20">
        <div className="flex items-center gap-2">
          <KonexaoLogo size={32} />
          <span className="font-black text-lg tracking-tight">Konexão</span>
        </div>

        <span className="text-xs font-bold uppercase tracking-widest text-indigo-300">
          Chamada de {contact.name}
        </span>

        <button
          onClick={() => setIsMinimized(true)}
          className="p-2 rounded-full bg-white/10 hover:bg-white/20 text-white transition-colors"
          title="Minimizar chamada"
        >
          <Minimize2 className="w-5 h-5" />
        </button>
      </div>

      {/* Center Display */}
      {isVideoCall ? (
        <div className="my-auto relative w-full max-w-md mx-auto aspect-[3/4] bg-gray-900/80 rounded-3xl border border-white/10 overflow-hidden flex flex-col items-center justify-center shadow-2xl">
          {/* Main Remote Video Stream */}
          <div className="absolute inset-0 z-0 bg-black flex items-center justify-center">
            <video
              ref={remoteVideoRef}
              autoPlay
              playsInline
              className="w-full h-full object-cover"
            />
            {!remoteVideoRef.current?.srcObject && (
              <img
                src={contact.avatar || 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=800'}
                alt={contact.name}
                className="w-full h-full object-cover filter brightness-90 absolute inset-0"
              />
            )}
            <div className="absolute inset-0 bg-gradient-to-t from-gray-950 via-transparent to-gray-950/60" />
          </div>

          {/* Self Camera Picture-in-Picture */}
          <div className="absolute top-4 right-4 z-10 w-24 h-32 rounded-2xl bg-black border-2 border-white/30 overflow-hidden shadow-xl flex items-center justify-center">
            {isVideoOff ? (
              <div className="flex flex-col items-center gap-1 text-gray-500">
                <VideoOff className="w-5 h-5" />
                <span className="text-[9px] font-bold">Câmera Off</span>
              </div>
            ) : (
              <video
                ref={localVideoRef}
                autoPlay
                playsInline
                muted
                className="w-full h-full object-cover"
              />
            )}
          </div>

          {/* Remote Contact Info Overlay */}
          <div className="absolute bottom-6 left-6 right-6 z-10 text-left">
            <h2 className="font-black text-xl text-white mb-0.5">Chamada de {contact.name}</h2>
            <p className="text-xs text-indigo-200 flex items-center gap-1 mb-2">
              <MapPin className="w-3 h-3 text-indigo-400" />
              {contact.location}
            </p>
            <div className="flex items-center gap-2">
              <div
                onClick={() => setCallStatus('connected')}
                className="inline-flex items-center gap-1.5 px-3 py-1 bg-black/50 backdrop-blur-md rounded-full text-xs font-bold font-mono text-green-400 border border-white/10 cursor-pointer"
              >
                {callStatus === 'connecting' ? (
                  <>
                    <span className="w-2 h-2 rounded-full bg-amber-400 animate-pulse" />
                    <span>A chamar... ({60 - connectingSeconds}s)</span>
                  </>
                ) : (
                  <>
                    <span className="w-2 h-2 rounded-full bg-green-400 animate-pulse" />
                    <span>{formatTimer(callDuration)}</span>
                  </>
                )}
              </div>
              <span className="text-[10px] text-indigo-300/80 font-medium flex items-center gap-1">
                <Radio className="w-3 h-3 text-indigo-400 shrink-0" />
                <span>Chamada direta entre dispositivos</span>
              </span>
            </div>
          </div>
        </div>
      ) : (
        /* Voice Call Center Visualizer */
        <div className="my-auto flex flex-col items-center text-center">
          <audio ref={remoteVideoRef as any} autoPlay />
          <div className="relative mb-6">
            <div className="absolute inset-0 rounded-full bg-indigo-500/20 animate-ping scale-150" />
            <div className="absolute inset-0 rounded-full bg-indigo-500/30 animate-pulse scale-125" />

            <img
              src={contact.avatar || 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300'}
              alt={contact.name}
              className="w-32 h-32 rounded-full object-cover border-4 border-indigo-500 shadow-2xl relative z-10"
            />
          </div>

          <h2 className="font-black text-2xl text-white mb-1">Chamada de {contact.name}</h2>
          <p className="text-xs text-indigo-200 font-medium mb-1">{contact.phone}</p>
          <p className="text-xs text-gray-500 flex items-center justify-center gap-1 mb-3">
            <MapPin className="w-3.5 h-3.5 text-indigo-400" />
            {contact.location}
          </p>

          <div className="flex flex-col items-center gap-2">
            <div
              onClick={() => setCallStatus('connected')}
              className="px-4 py-1.5 bg-white/10 backdrop-blur-md rounded-full text-xs font-bold tracking-wider font-mono text-green-400 border border-white/10 cursor-pointer flex items-center gap-2"
            >
              {callStatus === 'connecting' ? (
                <>
                  <span className="w-2 h-2 rounded-full bg-amber-400 animate-pulse" />
                  <span>A chamar... ({60 - connectingSeconds}s)</span>
                </>
              ) : (
                <>
                  <span className="w-2 h-2 rounded-full bg-green-400 animate-pulse" />
                  <span>{formatTimer(callDuration)}</span>
                </>
              )}
            </div>

            <span className="text-[10px] text-indigo-300/80 font-medium flex items-center gap-1 mt-1">
              <Radio className="w-3 h-3 text-indigo-400 shrink-0" />
              <span>Chamada direta entre dispositivos</span>
            </span>
          </div>
        </div>
      )}

      {/* Call Controls */}
      <div className="pb-8 max-w-sm mx-auto w-full flex items-center justify-around z-20">
        <button
          onClick={() => setIsMuted(!isMuted)}
          className={`w-14 h-14 rounded-full flex items-center justify-center shadow-lg transition-all active:scale-90 ${
            isMuted ? 'bg-red-500 text-white' : 'bg-white/10 hover:bg-white/20 text-white'
          }`}
          title={isMuted ? 'Ativar Microfone' : 'Silenciar Microfone'}
        >
          {isMuted ? <MicOff className="w-6 h-6" /> : <Mic className="w-6 h-6" />}
        </button>

        {isVideoCall && (
          <button
            onClick={() => setIsVideoOff(!isVideoOff)}
            className={`w-14 h-14 rounded-full flex items-center justify-center shadow-lg transition-all active:scale-90 ${
              isVideoOff ? 'bg-red-500 text-white' : 'bg-white/10 hover:bg-white/20 text-white'
            }`}
            title={isVideoOff ? 'Ligar Câmera' : 'Desligar Câmera'}
          >
            {isVideoOff ? <VideoOff className="w-6 h-6" /> : <Video className="w-6 h-6" />}
          </button>
        )}

        <button
          onClick={() => handleFinishCall(callDuration)}
          className="w-18 h-18 rounded-full bg-red-600 hover:bg-red-700 text-white flex items-center justify-center shadow-2xl shadow-red-600/50 active:scale-90 transition-transform cursor-pointer"
          title="Desligar Chamada"
        >
          <PhoneOff className="w-8 h-8" />
        </button>

        <button
          onClick={() => setIsSpeaker(!isSpeaker)}
          className={`w-14 h-14 rounded-full flex items-center justify-center shadow-lg transition-all active:scale-90 ${
            isSpeaker ? 'bg-indigo-500 text-white' : 'bg-white/10 hover:bg-white/20 text-white'
          }`}
          title="Altifalante"
        >
          {isSpeaker ? <Volume2 className="w-6 h-6" /> : <VolumeX className="w-6 h-6" />}
        </button>
      </div>
    </div>
  );
};
