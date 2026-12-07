# Changelog

## Planejamento v1.0 — 06/12/2026
DEC-001–061 aprovadas. Produto, arquitetura, roadmap, design e especificação original consolidados.

## V0.1 — início, não liberada
Governança e documentação operacional versionadas; scaffold KMP/Compose inicial e tela honesta de permissão/estado. Versões provisórias fixadas. Build, Gradle Wrapper, iOS/Xcode, provas de conceito e persistência ainda precisam ser validados; não há APK verificado.

## V0.1 — RT-001/002 em andamento
- Wrapper oficial Gradle 8.13, checksum da distribuição e licença upstream.
- Configuração Android Compose revisada, quatro testes de estado de autorização, script Windows para build/testes.
- Evidência: docs/testing/RT-001-002_BUILD_EVIDENCE.md. SDK/Gradle e DNS indisponíveis no ambiente; nenhum build, APK ou teste executado com sucesso ainda. Sem avanço para V0.2.

## Governança — fluxo direto em main
- PR #1 incorporado a main por autorização explícita do mantenedor, com build/testes ainda pendentes.
- Commits futuros diretamente em main, sem branches/PRs por padrão. Gates, evidências, segurança e proibição de force-push permanecem.

## V0.1 — interface navegável e observação Android (RT-003/004/005)
- Cinco destinos, dashboard, gráfico por hora, listagem pesquisável com ícones acessíveis, detalhe de app, análises do dia e ajustes; layout orientado pela imagem aprovada. Controles ainda não implementados identificados explicitamente.
- Consulta UsageEvents em segundo plano com permissão, relatório somente em memória, estimativa parcial por app e união temporal para evitar dupla contagem. Desbloqueios são eventos KEYGUARD_HIDDEN; notificações indisponíveis.
- Seis verificações do núcleo puro Kotlin executadas via kotlinc/JVM; código do núcleo conferido pelo hash Git. Não houve build Gradle, teste Compose ou execução Android da nova revisão nesta sessão. Mantenedor relata que a revisão anterior abriu no emulador. Gate V0.1 continua aberto.
