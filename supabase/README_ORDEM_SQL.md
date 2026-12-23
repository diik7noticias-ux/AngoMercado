# Ordem de Execução dos Scripts SQL (Supabase)

Todos os scripts abaixo são idempotentes (seguros para re-executar no SQL Editor). Para uma base de dados **nova**, execute exatamente por esta ordem:

1. `setup.sql` — Esquema base, tabelas, funções iniciais e Storage.
2. `translation_cache.sql` — Cache de tradução.
3. `trilho_b_fase1_complemento.sql` — Complemento de RPCs de chat.
4. `trilho_b_realtime_broadcast.sql` — Broadcast Realtime para chat.
5. `trilho_b_seguranca_verificacao.sql` — Regras de verificação de identidade.
6. `trilho_c_admin_verificacao_auditoria.sql` — Auditoria e validação de admin.
7. `trilho_d_chat_e_conexoes_fix.sql` — Correções iniciais de chat e conexões.
8. `trilho_e_blindagem_seguranca.sql` — `seller_secrets`, `device_secret`, rate-limit e proteção de PIN.
9. `trilho_f_blindagem_total.sql` — Bloqueio de acesso anónimo direto em tabelas privadas e views públicas.
10. `trilho_g_conexoes_e_pesquisa_fix.sql` — Correções de conexões e pesquisa pública.
11. `trilho_h_chat_definitivo_fix.sql` — Unificação de membros de conversa, RPCs de chat com `device_secret` e broadcast resiliente.
12. `trilho_i_publicacao_e_recuperacao_fix.sql` — Recuperação de conta (manter/trocar número), bloqueio de conflito de telefone e rotação de `device_secret`.
13. `trilho_j_melhorias_completas.sql` — Edição/renovação autenticada de publicações (`update_my_feed_post_rpc`), validação prévia do Código Master (`check_recovery_code_rpc`) e registo leve de erros (`app_error_logs`).

> **Nota:** `reset_and_seed_admin.sql` serve apenas para inicializar/redefinir manualmente a conta de administrador principal e **não** deve ser executado em produção com dados reais sem revisão.
