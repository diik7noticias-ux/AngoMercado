const fs = require('fs');

for (const file of ['src/components/screens/LoginScreen.tsx', 'src/components/screens/RegisterScreen.tsx']) {
  let code = fs.readFileSync(file, 'utf8');
  code = code.replace(/import \{.*?\} from '\.\.\/\.\.\/services\/store';/, '');
  fs.writeFileSync(file, code);
}
