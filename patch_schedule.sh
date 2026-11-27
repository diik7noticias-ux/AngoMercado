sed -i '3730c\  if (promotionInterval) clearInterval(promotionInterval);\n  try {\n  if (!process.env.SUPABASE_URL) return;' server.ts
sed -i '3748c\  } catch (err) {\n    console.error("Supabase n\\u00e3o configurado, n\\u00e3o foi poss\\u00edvel iniciar o agendamento:", err);\n  }\n}' server.ts
