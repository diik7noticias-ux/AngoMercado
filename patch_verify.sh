sed -i '4545c\async function verifyStorageAndAutomate() {\n  if (!process.env.SUPABASE_URL) return;' server.ts
