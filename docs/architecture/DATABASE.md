# Banco conceitual

Room Multiplatform + SQLite e DataStore; sem servidor. IDs internos estáveis, UTC + zone ID e chaves de período, escopo por dispositivo. Não extrair dados restritos iOS.
| Entidade | Escopo |
|---|---|
| devices | id, plataforma, fuso |
| applications | id, device, identificador permitido, nome, categoria, classificação, exclusões |
| categories | id, nome, ordem |
| classifications | id, nome, ordem, cor opcional |
| usage_events | fonte, timestamp, tipo, fingerprint, qualidade |
| usage_sessions | app, início/fim, origem, qualidade, classificação/override |
| daily_usage | device/app/período, duração, aberturas, cobertura |
| device_daily_stats | duração interativa, desbloqueios, notificações, cobertura |
| notification_events | app, timestamp, dedupKey, qualidade; sem conteúdo |
| control_rules | escopo, tipo, limite, nível, versão, ativo |
| rule_schedules | regra, dia, início/fim, recorrência |
| rule_counters | regra/versão/período, consumo, qualidade |
| rule_exceptions | regra, escopo, concessão/expiração, duração, justificativa opcional |
| restriction_events | regra, app, timestamp, resultado, motivo |
| profiles | id, nome, agenda, ativo |
| profile_rules | perfil/regra |
| goals | métrica, escopo, período, alvo/direção |
| insights | tipo, período, evidência, qualidade |
| recommendations | insight, alteração sugerida, estado, confirmação |
| dashboard_widgets | tipo, posição, preferências |
| monitoring_gaps | capacidade, intervalo, motivo, resolução |
| settings | preferências tipadas |

Ingestão idempotente, cursor com sobreposição, gravação atômica, índices por device/app/tempo e regra/período. Sessão cruzando dia reparte duração sem nova abertura. Não somar simultaneidade como tempo físico. Exclusão coerente de brutos e derivados, não reimportar dados excluídos sem política. Histórico consolidado indefinido aprovado; retenção bruta de 90 dias apenas proposta (P-06). Backup futuro somente dados permitidos, consentidos, schema versionado, criptografia e restore validados. Não ativar descarte automático antes de aprovação.

## Schema implementado v1
Tabelas Room: days, app_days, sessions, app_settings, rules, profiles, goals, notifications, extensions, interventions, meta. Não persistimos conteúdo de notificações nem eventos brutos de uso; o importador reconstrói sessões a partir de eventos disponíveis. Snapshot de dia é substituído em transação, sem somar reimportações; dias arquivados não são reprocessados automaticamente. A janela de importação é de até 7 dias solicitados, não garantia de disponibilidade. Tela lê até 90 dias armazenados; CSV exporta registros locais disponíveis. Sem expiração automática definida. Exclusão completa grava marco temporal para bloquear reimportação anterior; exclusão de intervalo e efeitos retroativos de categorias/classificações ainda precisam fechar P-06/P-10/P-20. Alteração de classificação manual é preservada se os limites da sessão coincidirem. Contadores de categoria usam união de sessões, classificação histórica da categoria ainda usa a configuração atual. Room exporta schema durante build; não inventar JSON de schema nem aceitar migração destrutiva. Validação de banco em dispositivo, restore e migrações futuras pendentes.

No Android, o banco usa SQLCipher e uma chave aleatória protegida pelo Android Keystore. A migração conserva o banco original até verificar os registros, a integridade e a abertura pelo Room. Se uma interrupção deixar ambos os bancos presentes, seus dados são comparados novamente antes da limpeza; divergência interrompe a operação e preserva os arquivos. A transferência automática dos dados privados é desativada, pois a chave é vinculada à instalação. Isso não constitui garantia de apagamento físico dos dados antigos na memória flash. iOS mantém sua implementação de armazenamento própria.
