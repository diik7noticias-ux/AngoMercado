const fs = require('fs');

let code = fs.readFileSync('src/pages/MercadoFeed.tsx', 'utf8');

code = code.replace(
  /<div className="space-y-4">[\s\S]*?<\/div>\s*\{\/\* QUICK CHAT MODAL FROM MERCADO \*\/\}/,
  `<BaseFeedLayout 
    posts={filteredProducts}
    onShareClick={() => setToastMsg('Link do anúncio copiado!')}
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
  {/* QUICK CHAT MODAL FROM MERCADO */}`
);

fs.writeFileSync('src/pages/MercadoFeed.tsx', code);
