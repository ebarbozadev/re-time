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

## POC Android V0.1
A leitura de eventos autorizados e o processamento local em memória foram implementados, ainda sem validação Android desta revisão. O cálculo observa intervalos de atividades em primeiro plano: união temporal no total e durações por app, com possível sobreposição entre apps. Eventos de tela/lock encerram ou suspendem observação; omissões do SO, transições de múltiplas atividades, multijanela, reinícios, corte de histórico e estado inicial podem introduzir erros. KEYGUARD_HIDDEN é uma aproximação de desbloqueios; não há notificação, persistência, bloqueio ou paridade iOS. Nome/ícone podem ser indisponíveis por visibilidade; usa ID como alternativa. Não interpretar ausência como zero.

## Revisão integrada 07/12/2026
| Capacidade | Android | iOS |
|---|---|---|
| Observação de uso | Eventos reais, estimativas, Room e importação | Relatório nativo isolado, código não validado |
| Notificações | Novas chaves após conexão consentida; sem conteúdo | Contagem nativa no relatório, a validar |
| Sessões e aberturas | Reconstrução estimada, sem promessa de cobertura | Sem histórico próprio de sessões |
| Desbloqueios | KEYGUARD_HIDDEN quando disponível | Pickups não equivalentes |
| Limites individuais/coletivos | Editor e motor, contadores temporais estimados sem bloqueio rígido | POC de único limite coletivo diário para seleção |
| Horários, bloqueio, pausa | Intervenção experimental, apps não essenciais, consentimento | Shield threshold experimental, sem equivalência de pausa |
| Perfis, metas, histórico, exportação | Implementação inicial local | Recursos nativos limitados; não extrair dados de report |
| Backup | Configurações criptografadas, sem conta/histórico | Não implementado |
O Android compilou no CI antes dos ajustes finais; testes de integração/precisão/hardware e iOS continuam abertos. Nenhuma promessa de paridade.
