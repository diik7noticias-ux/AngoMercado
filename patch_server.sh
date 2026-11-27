sed -i "s/import helmet from 'helmet';/import helmet from 'helmet';\nimport cookieParser from 'cookie-parser';/" server.ts
sed -i "s/app.use(express.json({ limit: '10mb' }));/app.use(express.json({ limit: '10mb' }));\napp.use(cookieParser());/" server.ts
