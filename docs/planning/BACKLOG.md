# Backlog

RT-032 (07/12/2026): canal gratuito GitHub Releases + Obtainium operacional: build/testes remotos e publicação automática da pré-versão 0.1.0-internal.1003 concluídos; APK público com assinatura/hash verificados; importação e detecção da atualização confirmadas no Obtainium do emulador. Mantenedor recebeu caminho por link; instalação no celular e demais gates de distribuição/hardware permanecem pendentes. Nenhuma publicação em loja ou fechamento de gate. Ver [distribuição Android](ANDROID_DISTRIBUTION.md) e [evidência](../testing/ANDROID_DISTRIBUTION_EVIDENCE.md).

Revisão 07/12/2026: código de desenvolvimento das metas V0.2–V0.8 implementado em paralelo sob solicitação do mantenedor. Isso não encerra os gates da V0.1 nem libera versões. Build Android/testes/ existência do APK confirmados em bec39fe; CI da revisão atual deve ser conferido. Hardware e dados reais pendentes. Para evidências, escopo exato e lacunas consulte [V02-V08_EVIDENCE](../testing/V02-V08_EVIDENCE.md).

- RT-001: V0.1 scaffold KMP/Compose, Gradle, build Android/iOS.
- RT-002: V0.1 source sets, testes, CI.
- RT-003: V0.1 tokens e estado real/vazio.
- RT-004: V0.1 modelos, relógio, capabilities e qualidade.
- RT-005: V0.1 POC Android UsageStats, autorização, cobertura Samsung.
- RT-006: V0.1 POC intervenção segura e política acessibilidade.
- RT-007: V0.1 POC iOS autorização, seleção, shield, relatório.
- RT-008: V0.1 Room, migração e ingestão idempotente.
- RT-009: V0.2 onboarding/permissões/importação.
- RT-010: V0.2 sessões/aberturas.
- RT-011: V0.2 persistência, agregados, retenção/exclusão.
- RT-012: V0.2 apps, categorias, classificações e exclusões.
- RT-013: V0.2 dashboard e histórico.
- RT-014: V0.2 integridade.
- RT-015: V0.3 fechar semântica motor e testar.
- RT-016: V0.3 editor individual/coletivo/dia.
- RT-017: V0.3 contadores, horários, precedência.
- RT-018: V0.3 intervenção e teste Samsung.
- RT-019: V0.3 extensão básica.
- RT-020: V0.3 MVP offline, APK validado.
- RT-021: V0.4 notificações.
- RT-022: V0.4 produtividade, comparações, timeline.
- RT-023: V0.4 metas, relatórios, dashboard.
- RT-024: V0.5 limites avançados e perfis.
- RT-025: V0.5 pausa, extensão, notificações.
- RT-026: V0.5 insights e recomendações.
- RT-027: V0.6 bateria, latência, recuperação.
- RT-028: V0.6 acessibilidade, tema, idioma, privacidade.
- RT-029: V0.7 iOS integração.
- RT-030: V0.7 iPhone e lacunas.
- RT-031: V0.8 conta/backup/restauração/exportação.
- RT-032: V0.8 marca, políticas, entitlement.
- RT-033: V1.0 testes e publicação.

RT-001/002: primeiro build e wrapper; RT-004/005–007: provas críticas; RT-008: persistência mínima. Consulte pacote original para vínculos RF/DEC e aceite detalhado.

## Estado de execução por grupo
| RT | Estado de código | Aceite pendente |
|---|---|---|
| 001–002 | Gradle/CI Android, testes KMP, host iOS preparado | Build da revisão atual e build iOS sem assinatura |
| 003–005 | Tokens, cinco áreas, domínio e leitura de uso | Comparação visual em dispositivo, cobertura Samsung |
| 006–008 | POC voluntária Android/iOS, Room v1 | Intervenção, iPhone, integração Room/migração |
| 009–014 | Importação, sessões, catálogo, categorias, histórico e permissões | Cobertura, background, exclusões/retensão e UX |
| 015–020 | Editor e motor, agendas e exceções; bloqueio experimental | Limites temporais confiáveis, extensão completa, teste Samsung |
| 021–023 | Notificações observadas, produtividade, gráficos, metas e CSV | Comparações de qualidade, sessões e relatórios avançados |
| 024–026 | Perfis, pausa, padrões e recomendação local | Cenários de intervenção e regras avançadas |
| 027–028 | Guardas, tema, background, segurança e CI | Bateria, latência, acessibilidade real, PT/EN |
| 029–030 | Host/4 extensões e integração KMP | Xcode, permissões, iPhone e parity |
| 031–032 | CSV e backup de configurações, preparação documental | Conta/provedor, backup histórico, marca, formulários, distribuição |
| 033 | Não iniciado | Gates das versões anteriores e lojas |

Nenhum grupo acima representa aceite integral. Não marcar tarefas finalizadas apenas por código ou build unitário.

## Refinamento RT-003 (07/12/2026)
Código atualizado a partir das quatro novas pranchas de referência. Conferir build Android/iOS, screenshot em resolução equivalente, fonte e pesos, densidade, cores, foco/teclado, estado vazio/sem permissão, contraste da barra do sistema, tema escuro e fontes ampliadas. Não confundir revisão de código e referência raster com comparação pixel a pixel do app executado.

### V0.2 — redesign da experiência e consolidação do monitoramento
RT-003/005, RNF-007: componentes expressivos, navegação, calendário civil, filtros, gráficos e seletores, atualização em primeiro plano, ícone Android. Testes adicionais de agregação e comparação. Preservar as funcionalidades e gates de qualidade/privacidade. Build e execução em emulador/Samsung, comparação visual e consumo da atualização automática devem ser verificados; iOS nativo precisa de revisão própria. Sem tag de release.

## Ciclo UX — integração e confiabilidade
| ID | Estado desta revisão |
|---|---|
| UX-001 | Onboarding de nove etapas, progresso local persistente; etapas opcionais e modo sem conta. Validar retomada/erros. |
| UX-002 | Guia de acesso de uso/notificações e consentimento de intervenção; retorno Android reavalia permissões. Envio de alertas pendente. |
| UX-003 | Reconstrução de sessões v2 e teste sintético de transições, trocas e bloqueio; validação em Samsung obrigatória. Arquivos antigos preservados com frequência indisponível. |
| UX-004 | Registro inicial/customizado, seleção/busca, sugestões locais explícitas, criação/renomeação/mescla/exclusão/ordem; cores e ícones customizáveis e backup completo do catálogo pendentes. |
| UX-005 | Preservada precedência, intervenção segura e limites estimados sem bloqueio rígido; perfil/regra em transação, desativação ao mesclar categorias. Avisos antecipados e política de edição rigorosa a definir/validar. |
| UX-006 | Estados de acesso, loading, erro, frequência antiga e perfil pendente; auditoria de todos os estados continua. |
| UX-007/008 | Assistente de quatro etapas, múltiplos apps como regras individuais, categorias coletivas, seletores de hora/minuto/duração/dias, revisão. |
| UX-009 | Perfis com associação explícita, status, horário, regras simultâneas; regras desassociadas/desativadas; testes em hardware pendentes. |
| UX-010 | Tokens de duração, animação de métricas, barras e onboarding; transições completas, gestos, redução de movimento e esqueletos pendentes. |
| UX-011/012/016 | Detalhes Atividade/Controle/Organização, filtros de usados/instalados/excluídos/sistema e gráficos existentes tocáveis. Drilldown completo e precisão pendentes. |
| UX-013/014 | Modo offline e backup criptografado de configurações preservados. Login real e recuperação de histórico em nuvem requerem provedor, credenciais, arquitetura e autorização; não simulados. |
| UX-015/017/018/019/020 | Acessibilidade, idiomas, notificações inteligentes, personalização avançada e temas continuam no backlog; validação de dispositivos contínua. |
Nenhum gate de hardware encerrado. Não marcar release V0.2 concluída.

### Revisão de indicadores e regras
O gráfico mostra o intervalo selecionado; a distribuição respeita classificações existentes e distingue sugestões locais de apps não reconhecidos. Detalhes explicam a sessão e os horários observados. Ao criar uma regra a partir de um aplicativo, o alvo fica restrito a ele; o assistente explica regras independentes. Interruptores compartilhados animam a transição. Limites de tempo usam dados estimados: quando atingidos, apresentam uma tela com opção de continuar; limites estimados não garantem bloqueio. A tela exige consentimento e serviço de acessibilidade, sem coletar conteúdo. Confirmar intervenções e contagens no Samsung físico, inclusive permissões e comportamento após voltar ao app.
