# Capacidades por plataforma

Disponibilidade documental ou hipótese, não garantia de teste.
| Recurso | Android | iOS |
|---|---|---|
| Tempo por app/categoria | UsageStats, permissão | DeviceActivityReport isolado |
| Apps visíveis | PackageManager/visibilidade | Seleção/tokens opacos |
| Histórico anterior | Janela disponível | Limitado |
| Sessões/aberturas/desbloqueios | Inferência a validar | Limitado, métricas não equivalentes |
| Ociosidade real | Não prometer | Não prometer |
| Notificações | Listener consentido, metadados | Contagens em relatórios |
| Limites app/categoria/horário | POC necessária | DeviceActivity/ManagedSettings, POC |
| Bloqueios e extensão | Acessibilidade somente se elegível/consentida | Shield/ManagedSettings |
| Pausa, sessão, aberturas, intervalos | A validar | Limitado |
| Perfis/recorrências | A validar | A validar |
| Histórico próprio, timeline, reclassificação | Viável a validar | Restrito |
| Recomendações | Locais, a validar | Somente evidência permitida |
| Exportação/backup | Dados consentidos | Não extrair relatório protegido |

Estados de suporte: supported/limited/unsupported/unknown; permissão authorized/denied/notRequested/revoked; qualidade complete/partial/estimated/unavailable. Exibir motivo/alternativa; não ocultar lacunas. Gates V0.1: Android histórico antes/depois de autorização, eventos Samsung e intervenção segura; iOS FamilyControls individual, seleção, monitor, shield, report e isolamento em iPhone real. Sem paridade prometida.
