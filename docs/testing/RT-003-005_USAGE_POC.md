# RT-003/004/005 — interface e observação de uso

## Escopo
Referência visual aprovada reinspecionada (imagem local, não publicada). DEC-039–048, DEC-055/056, RF-001–005 e RF-030, RNF-002/004/007/010. V0.1 continua: prova de conceito e base visual, não lançamento da V0.2. S05, S08, S09, S13, S23, S32 e S37 têm uma base navegável; nenhuma tela é considerada concluída. Fonte do sistema temporária; não há Inter licenciado, comparação anterior, períodos semana/mês, filtros por categoria, edição de regra, perfis, pausa, bloqueio, produtividade ou notificações reais ainda. Não simular controles.

## Observação técnica
AndroidUsageReader consulta UsageStatsManager.queryEvents do início do dia anterior até o momento atual para reduzir perda do estado inicial. Apenas eventos relevantes são tratados; não persistir nem transmitir conteúdo. A união de intervalos ativos dentro do dia evita dupla contagem no total; apps simultâneos podem ter durações sobrepostas. Horários locais derivados de ZonedDateTime, inclusive dias com mudança de hora. Eventos de bloqueio/desligamento e reinício limpam estado ativo. A soma é estimativa parcial e não equivale ao Bem-estar Digital. O fim da última sessão pode ser estimado; perdas de eventos e estado inicial desconhecido afetam precisão. Não confundir KEYGUARD_HIDDEN com desbloqueios biométricos exatos. Ausência de duração não significa zero. Não comparar períodos incompletos. Visibilidade limitada a apps permitidos; ícone/nome têm fallback.

## Evidências reais
- O mantenedor relata que executou a versão anterior no emulador e viu a permissão.
- Núcleo UsageObservation.kt compilado localmente com kotlinc-jvm 1.9.0, JRE 21.0.12.1, em harness independente de Gradle/Compose, com seis verificações sintéticas: sobreposição e corte do dia, atividades do mesmo app, lock/off e contagem, ausência, reset e formatação. Resultado: 6 passaram. Hash Git do arquivo local: 3ed3195b5d768b26755bd97f41f801e514ed2939 (idêntico ao blob publicado). Equivalentes em commonTest foram escritos, mas não executados pelo Gradle. Não é prova de compatibilidade com o build do projeto.
- SDK Android, Gradle e adb ausentes neste ambiente; curl para services.gradle.org falhou com DNS código 6. Não compilou Android/Compose nem executou a POC em emulador ou Samsung nesta sessão. CI, iOS, Room e intervenções pendentes.

## Roteiro de aceitação no emulador (pendente)
1. git pull origin main; sincronizar Gradle e executar androidApp. Registrar resultado de assembleDebug e testDebugUnitTest.
2. Negar permissão: navegar pelos cinco destinos sem dados fictícios; conferir estado e botão de ajustes.
3. Usar dois apps por alguns minutos; conceder acesso ao uso; voltar ao Re:Time, atualizar. Conferir tempo observado, gráfico, ordem e busca; abrir detalhe. Se não houver eventos, conferir estado indisponível.
4. Bloquear/desbloquear a tela e alternar apps. Comparar aproximação com Bem-estar Digital quando disponível, registrar divergências, sem afirmar equivalência.
5. Revogar acesso; voltar ao app e confirmar que o relatório anterior é limpo. Testar reinício, rotação, fonte ampliada, nomes longos e multiwindow.
6. Controle: conferir aviso explícito de indisponibilidade e ausência de bloqueios. Ajustes: verificar que não há login nem persistência dos dados.
7. Comparar screenshot da nova revisão com referência local; corrigir tipografia, espaçamentos e acessibilidade antes de aprovação visual.

Gates permanecem abertos. Não publicar dados pessoais, logs reais ou referência visual no GitHub.
