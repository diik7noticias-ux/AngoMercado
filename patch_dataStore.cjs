const fs = require('fs');
let code = fs.readFileSync('src/store/dataStore.ts', 'utf8');

code = code.replace(
  /interface DataState \{/,
  `import { User } from '../types';\n\ninterface DataState {\n  currentUser: User | null;\n  setCurrentUser: (user: User | null) => void;`
);

code = code.replace(
  /\(set\) => \(\{/,
  `(set) => ({\n      currentUser: null,\n      setCurrentUser: (currentUser) => set({ currentUser }),`
);

fs.writeFileSync('src/store/dataStore.ts', code);
