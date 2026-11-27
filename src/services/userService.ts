import { User, Connection, Block, Report, Suggestion } from '../types';
import { useAppStore } from '../store';
import { INITIAL_CONNECTIONS } from '../mocks';

export function getStoredConnections(): Connection[] {
  const conns = useAppStore.getState().connections;
  if (!conns || conns.length === 0) {
    useAppStore.getState().setConnections(INITIAL_CONNECTIONS);
    return INITIAL_CONNECTIONS;
  }
  return conns;
}

export function saveStoredConnections(connections: Connection[]) {
  useAppStore.getState().setConnections(connections);
}

export function getStoredBlocks(): Block[] {
  return useAppStore.getState().blocks || [];
}
export function saveStoredBlocks(blocks: Block[]) {
  useAppStore.getState().setBlocks(blocks);
}

export function getStoredReports(): Report[] {
  return useAppStore.getState().reports || [];
}
export function saveStoredReports(reports: Report[]) {
  useAppStore.getState().setReports(reports);
}

export function getStoredSuggestions(): Suggestion[] {
  return useAppStore.getState().suggestions || [];
}
export function saveStoredSuggestions(suggestions: Suggestion[]) {
  useAppStore.getState().setSuggestions(suggestions);
}

export function getStoredCurrentUser(): User | null {
  return useAppStore.getState().currentUser;
}
export function setStoredCurrentUser(user: User | null) {
  useAppStore.getState().setCurrentUser(user);
}
export function clearStoredCurrentUser() {
  useAppStore.getState().setCurrentUser(null);
}
