import { useState, useCallback, useEffect } from 'react';
import { Connection } from '../types';
import { apiFetch } from '../utils/api';
import { useAppStore } from '../store';

export const useConnections = () => {
  const currentUser = useAppStore((state) => state.currentUser);
  const [connections, setConnections] = useState<Connection[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(false);

  const fetchConnections = useCallback(async () => {
    if (!currentUser) {
      setConnections([]);
      return;
    }
    setIsLoading(true);
    try {
      const res = await apiFetch('/api/connections');
      if (res.ok) {
        const data = await res.json();
        setConnections(data || []);
      }
    } catch (err) {
      console.error('Error fetching connections:', err);
    } finally {
      setIsLoading(false);
    }
  }, [currentUser]);

  useEffect(() => {
    fetchConnections();
  }, [fetchConnections]);

  const addConnection = useCallback(async (connectedUserId: string) => {
    try {
      const res = await apiFetch('/api/connections', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ connectedUserId })
      });
      if (res.ok) {
        await fetchConnections();
      }
    } catch (err) {
      console.error('Error adding connection:', err);
    }
  }, [fetchConnections]);

  const updateConnectionStatus = useCallback(async (id: string, status: 'accepted' | 'rejected') => {
    try {
      if (status === 'rejected') {
        const res = await apiFetch(`/api/connections/${id}`, { method: 'DELETE' });
        if (res.ok) {
          setConnections(prev => prev.filter(c => c.id !== id));
        }
      } else {
        const res = await apiFetch(`/api/connections/${id}`, {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ status })
        });
        if (res.ok) {
          setConnections(prev => prev.map(c => c.id === id ? { ...c, status: 'accepted' } : c));
        }
      }
    } catch (err) {
      console.error('Error updating connection status:', err);
    }
  }, []);

  const removeConnection = useCallback(async (id: string) => {
    try {
      const res = await apiFetch(`/api/connections/${id}`, { method: 'DELETE' });
      if (res.ok) {
        setConnections(prev => prev.filter(c => c.id !== id));
      }
    } catch (err) {
      console.error('Error removing connection:', err);
    }
  }, []);

  return {
    connections,
    isLoading,
    refreshConnections: fetchConnections,
    addConnection,
    updateConnectionStatus,
    removeConnection
  };
};
