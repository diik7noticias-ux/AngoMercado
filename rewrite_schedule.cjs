const fs = require('fs');
let code = fs.readFileSync('server.ts', 'utf8');

const regex = /async function schedulePromotions\(\) \{[\s\S]*?\}\n\nsetTimeout/m;
const replacement = `async function schedulePromotions() {
  if (promotionInterval) clearInterval(promotionInterval);
  try {
    if (!process.env.SUPABASE_URL) return;
    
    const admin = getSupabaseAdmin();
    let { data: phaseData } = await admin.from('platform_phases').select('*').order('started_at', { ascending: false }).limit(1).single();
    const phase = phaseData ? phaseData.phase : 1;
    
    let ms = 24 * 60 * 60 * 1000;
    if (phase === 2) ms = 7 * 24 * 60 * 60 * 1000;
    if (phase === 3) ms = 30 * 24 * 60 * 60 * 1000;
    
    promotionInterval = setInterval(async () => {
      try {
        console.log('A executar promoção automática de utilizadores... ', new Date());
        await executePromotions();
      } catch (e) {
        console.error('Erro na promoção automática:', e);
      }
    }, ms);
  } catch (err) {
    console.error("Supabase não configurado, não foi possível iniciar o agendamento:", err);
  }
}

setTimeout`;
code = code.replace(regex, replacement);
fs.writeFileSync('server.ts', code);
