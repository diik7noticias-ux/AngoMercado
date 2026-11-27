import { useState, useEffect, useCallback, useRef } from 'react';
import { User } from '../types';
import { apiFetch } from '../utils/api';

interface UseWellbeingOptions {
  currentUser: User | null;
  onTakePause?: () => void;
}

export function useWellbeing({ currentUser, onTakePause }: UseWellbeingOptions) {
  const defaultLimit = currentUser?.wellbeing_limit_daily ?? 60;
  const defaultInterval = currentUser?.wellbeing_warning_interval ?? 12;

  const todayStr = new Date().toISOString().split('T')[0];
  const storageKey = `konexao_wellbeing_${currentUser?.id || 'guest'}_${todayStr}`;
  const acknowledgedKey = `konexao_wellbeing_ack_${currentUser?.id || 'guest'}_${todayStr}`;

  const [postsViewedToday, setPostsViewedToday] = useState<number>(() => {
    try {
      const saved = localStorage.getItem(storageKey);
      return saved ? parseInt(saved, 10) : 0;
    } catch {
      return 0;
    }
  });

  const [sinceLastWarning, setSinceLastWarning] = useState<number>(0);
  const [showSoftWarning, setShowSoftWarning] = useState(false);
  const [showDailyLimitModal, setShowDailyLimitModal] = useState(false);
  const [hasAcknowledgedLimitToday, setHasAcknowledgedLimitToday] = useState<boolean>(() => {
    try {
      return localStorage.getItem(acknowledgedKey) === 'true';
    } catch {
      return false;
    }
  });

  // Keep a ref to avoid duplicate views for the same post in a single render session
  const viewedPostIds = useRef<Set<string>>(new Set());

  // Fetch initial usage from server on mount
  useEffect(() => {
    if (!currentUser?.id) return;
    let isMounted = true;

    apiFetch('/api/wellbeing/today')
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (isMounted && data && typeof data.posts_viewed === 'number') {
          setPostsViewedToday((prev) => Math.max(prev, data.posts_viewed));
          try {
            localStorage.setItem(storageKey, Math.max(postsViewedToday, data.posts_viewed).toString());
          } catch {}
        }
      })
      .catch(() => {});

    return () => {
      isMounted = false;
    };
  }, [currentUser?.id, storageKey]);

  // Record a post view
  const recordPostView = useCallback(
    (postId?: string, category?: string) => {
      if (postId && viewedPostIds.current.has(postId)) {
        return; // already viewed in this session
      }
      if (postId) {
        viewedPostIds.current.add(postId);
      }

      setPostsViewedToday((prev) => {
        const nextTotal = prev + 1;
        try {
          localStorage.setItem(storageKey, nextTotal.toString());
        } catch {}

        // Check if daily limit reached
        if (nextTotal >= defaultLimit && !hasAcknowledgedLimitToday) {
          setShowDailyLimitModal(true);
        }

        return nextTotal;
      });

      setSinceLastWarning((prev) => {
        const nextWarning = prev + 1;
        // Check if interval warning reached
        if (nextWarning >= defaultInterval) {
          setShowSoftWarning(true);
        }
        return nextWarning;
      });

      // Non-blocking async sync with backend
      if (currentUser?.id) {
        apiFetch('/api/wellbeing/view', {
          method: 'POST',
          body: JSON.stringify({ postId, category })
        }).catch((err) => {
          console.warn('Silent sync of wellbeing view:', err?.message);
        });
      }
    },
    [currentUser?.id, defaultLimit, defaultInterval, hasAcknowledgedLimitToday, storageKey]
  );

  // Dismiss soft warning (continue viewing)
  const handleDismissSoftWarning = useCallback(() => {
    setShowSoftWarning(false);
    setSinceLastWarning(0);

    if (currentUser?.id) {
      apiFetch('/api/wellbeing/action', {
        method: 'POST',
        body: JSON.stringify({ action: 'continue_warning' })
      }).catch(() => {});
    }
  }, [currentUser?.id]);

  // Take a conscious pause
  const handleTakePause = useCallback(() => {
    setShowSoftWarning(false);
    setSinceLastWarning(0);

    if (currentUser?.id) {
      apiFetch('/api/wellbeing/action', {
        method: 'POST',
        body: JSON.stringify({ action: 'pause' })
      }).catch(() => {});
    }

    if (onTakePause) {
      onTakePause();
    }
  }, [currentUser?.id, onTakePause]);

  // Continue past daily limit
  const handleContinuePastLimit = useCallback(() => {
    setShowDailyLimitModal(false);
    setHasAcknowledgedLimitToday(true);
    try {
      localStorage.setItem(acknowledgedKey, 'true');
    } catch {}

    if (currentUser?.id) {
      apiFetch('/api/wellbeing/action', {
        method: 'POST',
        body: JSON.stringify({ action: 'continue_limit' })
      }).catch(() => {});
    }
  }, [currentUser?.id, acknowledgedKey]);

  const estimatedMinutes = Math.max(1, Math.round((postsViewedToday * 45) / 60));

  return {
    postsViewedToday,
    sinceLastWarning,
    showSoftWarning,
    showDailyLimitModal,
    hasAcknowledgedLimitToday,
    limitDaily: defaultLimit,
    warningInterval: defaultInterval,
    estimatedMinutes,
    recordPostView,
    dismissSoftWarning: handleDismissSoftWarning,
    takePause: handleTakePause,
    continuePastLimit: handleContinuePastLimit
  };
}
