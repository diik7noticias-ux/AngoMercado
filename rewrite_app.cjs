const fs = require('fs');

let content = fs.readFileSync('src/App.tsx', 'utf8');

const importRegex = /import\s+\{\s*([A-Za-z0-9_]+)\s*\}\s+from\s+'(\.\/pages\/[^']+)';/g;

let lazyDeclarations = '';

content = content.replace(importRegex, (match, p1, p2) => {
    lazyDeclarations += `const ${p1} = React.lazy(() => import('${p2}').then(m => ({ default: m.${p1} })));\n`;
    return '';
});

// also need to insert the lazy declarations after the last import
const lastImportIndex = content.lastIndexOf('import ');
const endOfLastImport = content.indexOf('\n', lastImportIndex) + 1;

content = content.slice(0, endOfLastImport) + '\n' + lazyDeclarations + '\n' + content.slice(endOfLastImport);

// Add Suspense
content = content.replace(/<Routes>/g, '<React.Suspense fallback={<div className="flex justify-center items-center p-8"><div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-indigo-500"></div></div>}>\n<Routes>');
content = content.replace(/<\/Routes>/g, '</Routes>\n</React.Suspense>');

fs.writeFileSync('src/App.tsx', content, 'utf8');
