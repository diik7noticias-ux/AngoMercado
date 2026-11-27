const fs = require('fs');

const feeds = [
  'src/pages/MundoFeed.tsx',
  'src/pages/ComunidadeFeed.tsx',
  'src/pages/MercadoFeed.tsx'
];

for (const file of feeds) {
  let code = fs.readFileSync(file, 'utf8');

  // Add import if missing
  if (!code.includes('BaseFeedLayout')) {
    code = code.replace(
      /import \{ PostCard \} from '\.\.\/components\/feed\/PostCard';/,
      "import { PostCard } from '../components/feed/PostCard';\nimport { BaseFeedLayout } from '../components/feed/BaseFeedLayout';"
    );
  }

  // Find where the posts mapping starts.
  // Usually it looks like: <div className="space-y-4"> ... filteredPosts.map ... 
  
  if (file.includes('MundoFeed')) {
    code = code.replace(
      /<div className="space-y-4">[\s\S]*?<\/div>(\s*\{\/\* FULLSCREEN GALLERY MODAL \*\/\})/,
      `<BaseFeedLayout 
        posts={filteredPosts}
        onShareClick={(p) => setActiveSharePost(p)}
        onEditClick={(p) => {
          setEditingPost(p);
          setEditTitle(p.title || '');
          setEditDescription(p.description);
        }}
        onDeleteClick={handleDeletePost}
        onToast={showToast}
      />$1`
    );
  } else if (file.includes('ComunidadeFeed')) {
    code = code.replace(
      /<div className="space-y-4">[\s\S]*?<\/div>(\s*\{\/\* COMMENTS DRAWER \*\/\})/,
      `<BaseFeedLayout 
        posts={filteredPosts}
        onShareClick={() => showToast('Link da publicação copiado!')}
        onDeleteClick={handleDeletePostWrapper}
        onToast={showToast}
      />$1`
    );
  } else if (file.includes('MercadoFeed')) {
    code = code.replace(
      /<div className="space-y-4">[\s\S]*?<\/div>(\s*\{\/\* MODALS \*\/\})/,
      `<BaseFeedLayout 
        posts={filteredPosts}
        onShareClick={() => setToastMsg('Link do produto copiado!')}
        onDeleteClick={handleDeleteProduct}
        onChatClick={(p) => setActiveChatProduct(p)}
        onToast={(msg) => setToastMsg(msg)}
        hideComments={true}
      />$1`
    );
  }
  fs.writeFileSync(file, code);
}
