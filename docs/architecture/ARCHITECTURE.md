# Arquitetura

KMP/Compose; app Android separado, shared (commonMain/androidMain/iosMain), iOS host Swift/SwiftUI e extensões. UI -> apresentação (estado, navegação) -> domínio (casos de uso puros) -> interfaces -> dados e adaptadores. Room/SQLite, DataStore, coroutines/Flow. Sem backend no MVP. WorkManager para processamento periódico tolerante a atraso, não bloqueio em tempo real.

Contratos: CapabilityProvider, UsageSource, UsageRepository, RuleRepository, RuleEvaluator, RestrictionAdapter, IntegrityMonitor, InsightEngine, Clock/TimeZoneProvider. Ingestão idempotente -> normalização -> sessões/agregados -> UI. Regras -> avaliação determinística -> intervenção nativa -> resultado efetivo. Não encaminhar relatório iOS restrito à persistência compartilhada. App Groups apenas para estado permitido. Separar suporte de autorização e qualidade. Gradle módulos iniciais pequenos, subdividir conforme necessidade.

## Baseline V0.1 provisório
Kotlin 2.2.21, Compose 1.9.3, AGP 8.11.1, Gradle 8.13, JDK 17; compile/target SDK 36 e min SDK 26 são escolhas técnicas provisórias para prova Android, não decisão final de distribuição. iOS targets arm64 e simulatorArm64/x64; host Xcode/extensões e entitlement pendentes. Compatibilidade documental: SOURCES. Não houve build neste ambiente. Compatibilidade documental de Kotlin/AGP/Gradle e API 36 verificada; Gradle Wrapper oficial 8.13 fixado por checksum. Validar dependências resolvidas, SDK e build em ambiente apropriado. IDs com.ebarbozadev.retime.dev temporários.

## Implementação integrada (07/12/2026)
- `shared`: DomainLogic, ProductState, ProductActions, ProductScreen e Room KMP; estado explícito e adaptadores Android/iOS. Preferências ficam em meta/Room nesta revisão, não DataStore (decisão técnica provisória; não altera os requisitos).
- `androidApp`: AndroidUsageImporter, ProductRepository, listener de notificação, serviço de intervenção e Activity, MonitoringWorker (WorkManager 2.10.5), BackupFiles. KSP 2.2.21-2.0.4, Room 2.8.4, SQLite bundled 2.6.2, coroutines 1.10.2. Build Android e testes passaram em bec39fe; verificar CI atual. WorkManager opcional, intervalo solicitado de 30 min, sujeito ao SO e bateria; sem cronômetro contínuo.
- `iosApp`: XcodeGen, SwiftUI, Family Controls individual, quatro extensões. App Group de host/monitor apenas para configurações/tokens autorizados; relatório isolado. Host e framework compartilhado ainda precisam ser compilados e validados no Xcode.
- IDs e versão 0.1.0-dev permanecem provisórios até os gates; nenhuma conta/back-end é exigida ou configurada. Não interpretar código antecipado como encerramento de fases.
