import { Post, Comment, User, Connection } from '../types';
import { useAppStore } from '../store';

export const POST_STORAGE_KEYS = {
  POSTS: 'konexao_posts',
  COMMENTS: 'konexao_comments',
  SAVED_POSTS: 'konexao_saved_posts'
};

const INITIAL_POSTS: Post[] = [];

export function getStoredPosts(): Post[] {
  const posts = useAppStore.getState().posts;
  if (!posts || posts.length === 0) {
    useAppStore.getState().setPosts(INITIAL_POSTS);
    return INITIAL_POSTS;
  }
  return posts;
}

export function saveStoredPosts(posts: Post[]) {
  useAppStore.getState().setPosts(posts);
}

export function getStoredComments(): Comment[] {
  return useAppStore.getState().comments || [];
}

export function saveStoredComments(comments: Comment[]) {
  useAppStore.getState().setComments(comments);
}

export function getStoredSavedPostIds(): string[] {
  return useAppStore.getState().savedPosts || [];
}

export function saveStoredSavedPostIds(ids: string[]) {
  useAppStore.getState().setSavedPosts(ids);
}

export function getHierarchicalSortedPosts(
  posts: Post[],
  activeUser: User | null,
  connections: Connection[],
  postType: string,
  searchQuery: string = ''
): Post[] {
  let list = [...posts];
  if (searchQuery) {
    const q = searchQuery.toLowerCase();
    list = list.filter(p => p.description?.toLowerCase().includes(q) || p.authorName?.toLowerCase().includes(q));
  }
  return list.sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
}

export function notifyConnectionsOnNewPost(post: Post) {
  // simple mock
}
