const fs = require('fs');

const feeds = [
  'src/pages/MundoFeed.tsx',
  'src/pages/ComunidadeFeed.tsx',
  'src/pages/MercadoFeed.tsx'
];

for (const file of feeds) {
  let code = fs.readFileSync(file, 'utf8');

  // Remove handleAddComment
  code = code.replace(/const handleAddComment = \([\s\S]*?setNewCommentText\(''\);\s*\};/g, '');
  
  // Remove handleSubmitReport
  code = code.replace(/const handleSubmitReport = \([\s\S]*?setSelectedReportPreset\(''\);\s*\};/g, '');

  // Remove AUTHOR PROFILE MODAL section
  code = code.replace(/\{\/\*\s*AUTHOR PROFILE MODAL\s*\*\/\}[\s\S]*?onStartChat=\{[\s\S]*?\}\s*\/>\s*\)\}/, '');
  code = code.replace(/\{\/\*\s*AUTHOR PROFILE MODAL\s*\*\/\}[\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');
  code = code.replace(/\{selectedAuthorModal && \([\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');

  // Remove COMMENTS DRAWER section
  code = code.replace(/\{\/\*\s*COMMENTS DRAWER\s*\*\/\}[\s\S]*?\}\s*\/>/, '');
  code = code.replace(/<CommentDrawer[\s\S]*?\}\s*\/>/, '');

  // Remove REPORT MODAL section
  code = code.replace(/\{\/\*\s*REPORT MODAL\s*\*\/\}[\s\S]*?Denunciar Publicação[\s\S]*?<\/div>\s*<\/div>\s*\)\}/, '');
  code = code.replace(/\{\/\*\s*REPORT MODAL\s*\*\/\}[\s\S]*?Denunciar[\s\S]*?<\/div>\s*<\/div>\s*\)\}/, '');
  code = code.replace(/\{activeReportPost && \([\s\S]*?targetType="post"[\s\S]*?onClose=\{[^}]+\}\s*\/>\s*\)\}/, '');

  // Also in MercadoFeed, handleReportProduct
  code = code.replace(/const handleReportProduct = \([\s\S]*?setSelectedReportPreset\(''\);\s*\};/g, '');

  fs.writeFileSync(file, code);
}
