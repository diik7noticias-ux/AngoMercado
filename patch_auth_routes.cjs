const fs = require('fs');
let code = fs.readFileSync('server.ts', 'utf8');

const cookieConfig = `res.cookie('token', token, { httpOnly: true, secure: process.env.NODE_ENV === 'production', sameSite: 'strict', maxAge: 7 * 24 * 60 * 60 * 1000 });`;

// Replace in register
code = code.replace(
  /const token = await generateToken\(newUser\.id\);\s+res\.json\(\{/,
  `const token = await generateToken(newUser.id);\n    ${cookieConfig}\n    res.json({`
);

// Replace in login
code = code.replace(
  /const token = await generateToken\(user\.id\);\s+res\.json\(\{/,
  `const token = await generateToken(user.id);\n    ${cookieConfig}\n    res.json({`
);

// Add logout
if (!code.includes('/api/auth/logout')) {
  code = code.replace(
    /app\.get\('\/api\/health'/,
    `app.post('/api/auth/logout', (req, res) => {
  res.clearCookie('token');
  res.json({ success: true });
});

app.get('/api/health'`
  );
}

fs.writeFileSync('server.ts', code);
