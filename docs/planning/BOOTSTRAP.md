# Primeiro ciclo V0.1

1. Inspecionar ambiente: JDK 17, Android Studio, SDK 36, Gradle 8.13; Samsung/ADB. Mac/Xcode/iPhone para iOS; registrar bloqueio se indisponível.
2. Wrapper oficial já incluído na branch de RT-001/002. Validar o checksum SHA-256 do JAR conforme gradle/README.md. Não é necessário instalar Gradle global. Instalar SDK Android 36, Build Tools 35.0.0 e JDK 17; aceitar licenças.
3. No Windows, executar .\scripts\verify-android.ps1; no Linux/macOS, verificar o JAR e executar ./gradlew --no-daemon :androidApp:assembleDebug :shared:testDebugUnitTest. Registrar resultado real. Corrigir compatibilidade sem alterar produto.
4. RT-003/004: tokens, empty state, capabilities e relógio.
5. RT-005/006/007: POC isoladas de permissões, eventos, intervenção segura e relatório nativo. Preservar funções essenciais.
6. RT-008: Room KMP mínimo, migração, idempotência. Revisar riscos antes de V0.2.

## Prompt Codex
Leia README, AGENTS, GOVERNANCE, decisões, pendências, arquitetura, capacidades, roadmap e backlog. Inspecione o scaffold publicado. Execute RT-001/002 primeiro: verifique wrapper oficial, confirme SDK e JDK, compile, teste e corrija o que for necessário, sem mudar escopo. Preserve Android/iOS. Não simule iOS em Windows. Não declare build ou teste sem evidência. Registre comandos, resultados, diffs, bloqueios e próximos passos; atualize backlog/changelog. Não avance V0.2.

A referência visual fica local; o pacote original contém especificação integral. Estes documentos versionados são versões operacionais condensadas, não substituição silenciosa do pacote original.
