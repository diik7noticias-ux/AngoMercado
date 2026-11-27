const fs = require('fs');

for (const file of ['src/components/screens/LoginScreen.tsx', 'src/components/screens/RegisterScreen.tsx']) {
  let code = fs.readFileSync(file, 'utf8');
  code = `import { setStoredCurrentUser, setStoredToken, getStoredCurrentUser } from '../../services/userService';\n` + code;
  fs.writeFileSync(file, code);
}
