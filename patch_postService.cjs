const fs = require('fs');
let code = fs.readFileSync('src/services/postService.ts', 'utf8');

code = `import { Post, Comment, User, Connection } from '../types';
import { useDataStore } from '../store/dataStore';

export const POST_STORAGE_KEYS = {
  POSTS: 'konexao_posts',
  COMMENTS: 'konexao_comments',
  SAVED_POSTS: 'konexao_saved_posts'
};

const INITIAL_POSTS: Post[] = [];

export function getStoredPosts(): Post[] {
  const posts = useDataStore.getState().posts;
  if (!posts || posts.length === 0) {
    useDataStore.getState().setPosts(INITIAL_POSTS);
    return INITIAL_POSTS;
  }
  return posts;
}

export function saveStoredPosts(posts: Post[]) {
  useDataStore.getState().setPosts(posts);
  window.dispatchEvent(new Event('konexao-posts-updated'));
}

export function getStoredComments(): Comment[] {
  return useDataStore.getState().comments || [];
}

export function saveStoredComments(comments: Comment[]) {
  useDataStore.getState().setComments(comments);
  window.dispatchEvent(new Event('konexao-comments-updated'));
}

export function getStoredSavedPostIds(): string[] {
  return useDataStore.getState().savedPosts || [];
}

export function saveStoredSavedPostIds(ids: string[]) {
  useDataStore.getState().setSavedPosts(ids);
  window.dispatchEvent(new Event('konexao-saved-posts-updated'));
}
`;
fs.writeFileSync('src/services/postService.ts', code);
