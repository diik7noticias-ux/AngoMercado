export interface Contact {
  id: string;
  name: string;
  phone: string;
  avatar?: string;
  status?: string;
}

export type UserStatus = 'active' | 'dormant' | 'deleted';
export type ThemePreference = 'Claro' | 'Escuro';
export type LanguageLocale = 'Português' | 'English' | 'Français';

export interface User {
  id: string;
  fullName: string;
  phone: string;
  pinHash: string;
  securityAnswerHash: string;
  birthday?: string;
  gender?: 'Masculino' | 'Feminino' | 'Outro';
  maritalStatus?: 'Solteiro' | 'Casado' | 'Noivo' | 'Procurando' | 'Divorciado' | 'Viúvo' | string;
  profilePhotoUrl: string;
  countryId: string;
  countryName: string;
  provinceId: string;
  provinceName: string;
  municipalityId: string;
  municipalityName: string;
  neighborhoodId?: string;
  neighborhoodName: string;
  status: UserStatus;
  role?: 'admin' | 'user' | string;
  tier?: 'standard' | 'active' | 'community_leader';
  badge?: 'Membro Ativo' | 'Pilar da Comunidade' | 'Membro' | 'Pilar' | string | null;
  lastActivity?: string;
  createdAt: string;
  locale: LanguageLocale;
  themePrefs: ThemePreference;
  chatBgTheme?: string;
  lastSecurityChange?: string;
  connectionsCount?: number;
  theme?: 'Claro' | 'Escuro';
  platform_background?: string;
  chat_background_type?: string;
  chat_background_value?: string;
  biography?: string;
  wellbeing_limit_daily?: number;
  wellbeing_warning_interval?: number;
  wellbeingDailyLimit?: number;
  wellbeingPauseIntervalMinutes?: number;
  is_seed?: boolean;
  isSeed?: boolean;
  seed_category?: 'comunidade' | 'mundo' | 'mercado' | string;
  seedCategory?: 'comunidade' | 'mundo' | 'mercado' | string;
  seed_status?: 'active' | 'paused' | string;
  seedStatus?: 'active' | 'paused' | string;
}

export type PostType = 'mundo' | 'comunidade' | 'mercado';
export type PostEmotionalCategory = 'humor' | 'debate' | 'alerta';

export interface SeedData {
  seed: string;
  width?: number;
  height?: number;
  type?: 'image' | 'video' | 'audio' | 'waveform';
}

export type ProductCondition = 'Novo' | 'Usado' | 'Antigo';

export interface Post {
  id: string;
  userId: string;
  authorName: string;
  authorAvatar: string;
  authorPhone: string;
  authorCountry: string;
  authorProvince: string;
  authorMunicipality: string;
  authorMunicipalityId?: string;
  authorNeighborhood: string;
  authorTier?: 'standard' | 'active' | 'community_leader';
  authorConnectionsCount: number;
  type: PostType;
  title?: string;
  description: string;
  mediaUrls: string[];
  media_urls?: string[];
  mediaSeeds?: Array<{ seed?: string; width?: number; height?: number } | string>;
  media_seeds?: Array<{ seed: string; width?: number; height?: number } | SeedData | string>;
  storage_paths?: string[];
  isVideo?: boolean;
  videoUrl?: string;
  bgMusicUrl?: string;
  bgMusicTitle?: string;
  // Market specific fields
  price?: number;
  currency?: string;
  condition?: ProductCondition;
  negotiable?: boolean;
  categoryId?: string;
  categoryName?: string;
  // Emotional Category (for Comunidade)
  category?: PostEmotionalCategory | string;
  // Metadata
  viewsCount: number;
  reactionsCount: number;
  commentsCount: number;
  userReacted?: boolean;
  userReaction?: ReactionType;
  userSaved?: boolean;
  createdAt: string;
  expiresAt: string; // 72h default for Mundo/Comunidade
  status: 'active' | 'expired' | 'republished';
  authorBadge?: string | null;
  isFeatured?: boolean;
  featuredUntil?: string | null;
  isSeed?: boolean;
  is_seed?: boolean;
  authorIsSeed?: boolean;
  author_is_seed?: boolean;
  seedCategory?: string;
  viewsByMunicipality?: Record<string, number>;
  reachedCountries?: string[];
}

export interface SeedAgent {
  id: string;
  fullName: string;
  category: 'comunidade' | 'mundo' | 'mercado';
  avatar: string;
  status: 'active' | 'paused';
  postsCount: number;
  commentsCount: number;
  pendingRepliesCount: number;
  biography?: string;
  lastPostAt?: string;
}

export interface SeedCommentReplyDraft {
  id: string;
  commentId: string;
  postId: string;
  postTitle?: string;
  postExcerpt?: string;
  postType: string;
  userCommentText: string;
  userCommentAuthor: string;
  userCommentAvatar?: string;
  suggestedReply: string;
  agentId: string;
  agentName: string;
  agentAvatar: string;
  agentCategory: string;
  confidenceScore: number;
  status: 'pending' | 'approved' | 'rejected' | 'auto_published';
  createdAt: string;
}

export interface SeedAgentSettings {
  autoPostEnabled: boolean;
  autoReplyEnabled: boolean;
  confidenceThreshold: number;
  dailyFrequencyCarlos: number;
  dailyFrequencyMarta: number;
  dailyFrequencyJoao: number;
}

export interface AdminStats {
  totalUsers: number;
  newUsersToday: number;
  activePosts: number;
  pendingReports: number;
  activeConversations: number;
  growthAnalysis: string;
}

export interface AgentActivity {
  id: string;
  createdAt: string;
  type: string;
  decision: string;
  reason: string;
  status: 'Executada' | 'Pendente' | 'Revertida' | 'Investigada' | 'Ignorada';
  confidence?: number;
  payload?: any;
}

export interface AgentConfig {
  level1Threshold: number; // e.g., 90
  level2Threshold: number; // e.g., 98
  emergencyStop: boolean;
  intervalMinutes: number;
}

export interface Comment {
  id: string;
  postId: string;
  userId: string;
  userName: string;
  userAvatar: string;
  text: string;
  createdAt: string;
  parentCommentId?: string;
  isEdited?: boolean;
  replies?: Comment[];
  reactions?: Record<string, ReactionType>;
  reactionCounts?: Record<ReactionType, number>;
  userReaction?: ReactionType;
}

export type ReactionType = 'adorei' | 'sorriso' | 'odio' | 'raiva';

export interface Reaction {
  postId: string;
  userId: string;
  type: ReactionType;
}

export interface Connection {
  id: string;
  userId: string;
  connectedUserId: string;
  connectedUserName: string;
  connectedUserAvatar: string;
  connectedUserPhone: string;
  connectedUserLocation: string;
  status: 'pending' | 'accepted' | 'blocked_partial' | 'blocked_full';
  createdAt: string;
}

export type ConversationType = 'direct' | 'community' | 'market';

export interface Conversation {
  id: string;
  type: ConversationType;
  participantIds: string[];
  participantNames: Record<string, string>;
  participantAvatars: Record<string, string>;
  participantPhones?: Record<string, string>;
  participantLocations?: Record<string, string>;
  lastMessageText?: string;
  lastMessageTime?: string;
  lastInteractionType?: 'message' | 'call_completed' | 'call_missed';
  callDurationMinutes?: number;
  unreadCount: number;
  isFavorite?: boolean;
  isOnline?: boolean;
}

export interface Message {
  id: string;
  conversationId: string;
  senderId: string;
  senderName: string;
  text?: string;
  imageUrl?: string;
  audioUrl?: string;
  media_urls?: string[];
  media_seeds?: Array<{ seed: string; width?: number; height?: number } | SeedData | string>;
  storage_paths?: string[];
  fileExpired?: boolean;
  file_expired?: boolean;
  createdAt: string;
  isEdited?: boolean;
  reactions?: Record<string, ReactionType>;
  reactionCounts?: Record<ReactionType, number>;
  userReaction?: ReactionType;
}

export interface CallLog {
  id: string;
  callerId: string;
  callerName: string;
  callerPhone: string;
  calleeId: string;
  calleeName: string;
  calleePhone: string;
  calleeLocation: string;
  startTime: string;
  endTime?: string;
  status: 'completed' | 'missed';
  durationSeconds: number;
  attempts: number;
}

export interface DailyCallUsage {
  userId: string;
  callDate: string; // YYYY-MM-DD
  durationMinutes: number;
}

export type BlockType = 'partial' | 'full';

export interface Block {
  blockerId: string;
  blockedId: string;
  type: BlockType;
}

export interface Report {
  id: string;
  reporterId: string;
  targetType: 'post' | 'comment' | 'user';
  targetId: string;
  targetSummary?: string;
  reason: string;
  status: 'pending' | 'reviewing' | 'resolved';
  createdAt: string;
}

export interface Suggestion {
  id: string;
  userId: string;
  userName: string;
  text: string;
  presetChoice?: string;
  createdAt: string;
}

export interface Country {
  id: string;
  name: string;
  code: string;
}

export interface Province {
  id: string;
  countryId: string;
  name: string;
}

export interface Municipality {
  id: string;
  provinceId: string;
  name: string;
}

export interface Neighborhood {
  id: string;
  municipalityId: string;
  name: string;
  count: number;
}

export interface Category {
  id: string;
  name: string;
}

export interface LiveStream {
  id: string;
  authorId: string;
  authorName: string;
  authorAvatar: string;
  neighborhoodName: string;
  title: string;
  activeViewers: number;
  createdAt: string;
}

export interface Notification {
  id: string;
  user_id: string;
  type:
    | 'comment'
    | 'reaction'
    | 'share'
    | 'community_comment'
    | 'community_reaction'
    | 'community_live'
    | 'market_message'
    | 'market_reaction'
    | 'connection_request'
    | 'connection_accepted'
    | 'post_expiring';
  message: string;
  reference_type: 'post' | 'comment' | 'message' | 'connection';
  reference_id: string;
  is_read: boolean;
  created_at: string;
}

export interface UserDailyUsage {
  id: string;
  user_id: string;
  date: string; // YYYY-MM-DD
  posts_viewed: number;
  session_start: string;
  pauses_taken?: number;
  limits_exceeded?: number;
  created_at: string;
  updated_at: string;
}

export interface WellbeingAdminMetrics {
  totalViewsToday: number;
  viewsByCategory: {
    humor: number;
    ajuda: number;
    debate: number;
    outros: number;
  };
  categoryPercentages: {
    humor: number;
    ajuda: number;
    debate: number;
  };
  totalPostsByCategory: {
    humor: number;
    ajuda: number;
    debate: number;
  };
  usersReachedLimitToday: number;
  usersExceededLimitToday: number;
  warningsEffectiveness: {
    pausesTaken: number;
    continued: number;
    pauseRatePercent: number;
  };
  hourlyViewsToday: Array<{ hour: number; views: number }>;
  topConsumers: Array<{
    userId: string;
    userName: string;
    userAvatar: string;
    postsViewed: number;
    limitDaily: number;
    exceeded: boolean;
  }>;
  aiRecommendations: Array<{
    id: string;
    level: 'info' | 'warning' | 'critical';
    title: string;
    message: string;
    created_at: string;
  }>;
}

