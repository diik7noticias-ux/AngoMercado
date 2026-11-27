const fs = require('fs');

const feeds = [
  'src/pages/MundoFeed.tsx',
  'src/pages/ComunidadeFeed.tsx',
  'src/pages/MercadoFeed.tsx'
];

for (const file of feeds) {
  let code = fs.readFileSync(file, 'utf8');

  // Remove states
  code = code.replace(/const \[selectedAuthorModal, setSelectedAuthorModal\] = useState<any>\(null\);\s*/, '');
  code = code.replace(/const \[activeGalleryPost, setActiveGalleryPost\] = useState<Post \| null>\(null\);\s*/, '');
  code = code.replace(/const \[activeReportPost, setActiveReportPost\] = useState<Post \| null>\(null\);\s*/, '');
  code = code.replace(/const \[activeCommentPost, setActiveCommentPost\] = useState<Post \| null>\(null\);\s*/, '');
  
  // Remove JSX for these modals
  code = code.replace(/\{\/\* FULLSCREEN GALLERY MODAL \*\/\}[\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');
  code = code.replace(/\{\/\* AUTHOR PROFILE MODAL \*\/\}[\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');
  code = code.replace(/\{\/\* COMMENTS DRAWER \*\/\}[\s\S]*?onAddComment=\{[^}]+\}\s*\/>\s*\)\}/, '');
  code = code.replace(/\{\/\* REPORT MODAL \*\/\}[\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');
  
  // In Mercado, DenunciaScreen is called like this:
  code = code.replace(/\{activeReportPost && \([\s\S]*?targetType="post"[\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');
  code = code.replace(/\{selectedAuthorModal && \([\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');
  code = code.replace(/\{activeGalleryPost && \([\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');

  fs.writeFileSync(file, code);
}
