const fs = require('fs');
let code = fs.readFileSync('src/components/screens/SubScreenView.tsx', 'utf8');

code = code.replace(/const saved = localStorage\.getItem\('konexao_conectados_v2'\);/g, 'const saved = null;');
code = code.replace(/localStorage\.setItem\('konexao_conectados_v2'[^;]+;/g, '');
code = code.replace(/const saved = localStorage\.getItem\('konexao_solicitacoes_v2'\);/g, 'const saved = null;');
code = code.replace(/localStorage\.setItem\('konexao_solicitacoes_v2'[^;]+;/g, '');

fs.writeFileSync('src/components/screens/SubScreenView.tsx', code);
