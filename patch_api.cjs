const fs = require('fs');
let code = fs.readFileSync('src/utils/api.ts', 'utf8');

code = `export const apiFetch = async (url: string, options: RequestInit = {}) => {
  return fetch(url, {
    ...options,
    credentials: 'include',
  });
};
`;

fs.writeFileSync('src/utils/api.ts', code);
