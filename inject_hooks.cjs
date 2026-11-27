const fs = require('fs');

const files = [
  { path: 'src/pages/MundoFeed.tsx', match: /export const MundoFeed: React\.FC<MundoFeedProps> = \(\{[^}]+\}\) => \{/ },
  { path: 'src/pages/MercadoFeed.tsx', match: /export const MercadoFeed: React\.FC<MercadoFeedProps> = \(\{[^}]+\}\) => \{/ },
  { path: 'src/pages/ComunidadeFeed.tsx', match: /export const ComunidadeFeed: React\.FC<ComunidadeFeedProps> = \(\{[^}]+\}\) => \{/ }
];

for (const { path, match } of files) {
  let code = fs.readFileSync(path, 'utf8');
  const matched = code.match(match);
  if (matched) {
    code = code.replace(
      matched[0],
      `${matched[0]}
  const { comments, addComment } = useComments();
  const { connections } = useConnections();
  const { savedPostIds, toggleSavedPost } = useSavedPosts();
  const { conversations, updateConversations, messages, updateMessages } = useChat({ currentUser: undefined });
`
    );
  }
  fs.writeFileSync(path, code);
}
