# Testes

Unidade KMP determinística; integração Room/migrações/ingestão; UI acessível e estados; Samsung/iPhone reais com versão, configuração, evidência e resultado. Simulador não substitui Screen Time.

- T01: Instalação e permissão negada.
- T02: Importação/reimportação idempotente.
- T03: Sessão cruzando meia-noite.
- T04: Multijanela/PiP/tela bloqueada.
- T05: Reinício/economia de bateria/interrupção.
- T06: Revogação durante restrição.
- T07: Limites de app e categoria.
- T08: Flexível mais rigoroso.
- T09: Regras seg/sáb e renovação.
- T10: Fuso/horário/relógio.
- T11: Emergência, desativação, desinstalação.
- T12: Exclusões independentes.
- T13: Exclusão de intervalo e total.
- T14: Dado ausente/denominador zero.
- T15: Notificações repetidas e privacidade.
- T16: Reclassificação sem alterar uso.
- T17: Recomendação com autorização.
- T18: Offline sem login.
- T19: Migração do banco.
- T20: iOS autorização, shield e report.
- T21: Acessibilidade, fonte ampliada, PT/EN.
- T22: Bateria e latência medidas.
- T23: Backup/restore futuro.

V0.1: build/testes e POC críticas, riscos. V0.3: MVP Samsung, T01–14/T18/T21 aplicáveis, sem falha crítica. V0.6: teste prolongado, orçamento de bateria e recuperação. V0.7: iPhone real e matriz atualizada. V1.0: gates de loja. Nenhum teste de hardware validado ainda.
