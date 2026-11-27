const fs = require('fs');
let code = fs.readFileSync('src/hooks/useConnections.ts', 'utf8');
code = code.replace(/\{ \.\.\.c, status \} : c/, '{ ...c, status: status as Connection["status"] } : c');
fs.writeFileSync('src/hooks/useConnections.ts', code);
