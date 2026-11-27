const fs = require('fs');
let code = fs.readFileSync('src/services/userService.ts', 'utf8');

code = `import { User, Connection, Block, Report, Suggestion } from '../types';
import { useDataStore } from '../store/dataStore';

const INITIAL_CONNECTIONS: Connection[] = [
  {
    id: 'c-1',
    userId: 'u-curr',
    connectedUserId: 'u-mateus',
    connectedUserName: 'Mateus Manuel',
    connectedUserAvatar: 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150',
    connectedUserPhone: '912345678',
    connectedUserLocation: 'Luanda, Talatona, Kilamba',
    status: 'accepted',
    createdAt: new Date().toISOString()
  },
  {
    id: 'c-2',
    userId: 'u-curr',
    connectedUserId: 'u-ana',
    connectedUserName: 'Ana Paula Costa',
    connectedUserAvatar: 'https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150',
    connectedUserPhone: '934567890',
    connectedUserLocation: 'Luanda, Talatona, Kilamba',
    status: 'accepted',
    createdAt: new Date().toISOString()
  }
];

export function getStoredConnections(): Connection[] {
  const conns = useDataStore.getState().connections;
  if (!conns || conns.length === 0) {
    useDataStore.getState().setConnections(INITIAL_CONNECTIONS);
    return INITIAL_CONNECTIONS;
  }
  return conns;
}

export function saveStoredConnections(connections: Connection[]) {
  useDataStore.getState().setConnections(connections);
}

export function getStoredBlocks(): Block[] {
  return useDataStore.getState().blocks || [];
}
export function saveStoredBlocks(blocks: Block[]) {
  useDataStore.getState().setBlocks(blocks);
}

export function getStoredReports(): Report[] {
  return useDataStore.getState().reports || [];
}
export function saveStoredReports(reports: Report[]) {
  useDataStore.getState().setReports(reports);
}

export function getStoredSuggestions(): Suggestion[] {
  return useDataStore.getState().suggestions || [];
}
export function saveStoredSuggestions(suggestions: Suggestion[]) {
  useDataStore.getState().setSuggestions(suggestions);
}
`;

fs.writeFileSync('src/services/userService.ts', code);
