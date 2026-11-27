const fs = require('fs');

let code = fs.readFileSync('src/pages/MercadoFeed.tsx', 'utf8');

code = code.replace(
  /<div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">[\s\S]*?<\/div>\s*\{\/\* CATEGORY FILTER MODAL \*\/\}/,
  `<BaseFeedLayout 
    posts={filteredProducts}
    onShareClick={() => setToastMsg('Link do produto copiado!')}
    onDeleteClick={(postId) => {
      if (confirm('Esta ação é irreversível. Desejas eliminar este anúncio?')) {
        deletePost(postId);
        setToastMsg('Anúncio eliminado');
      }
    }}
    onChatClick={(p) => setActiveChatProduct(p)}
    onToast={(msg) => setToastMsg(msg)}
    hideComments={true}
  />
  {/* CATEGORY FILTER MODAL */}`
);

fs.writeFileSync('src/pages/MercadoFeed.tsx', code);
