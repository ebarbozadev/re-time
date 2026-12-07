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
