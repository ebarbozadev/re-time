# Arquitetura

KMP/Compose; app Android separado, shared (commonMain/androidMain/iosMain), iOS host Swift/SwiftUI e extensões. UI -> apresentação (estado, navegação) -> domínio (casos de uso puros) -> interfaces -> dados e adaptadores. Room/SQLite, DataStore, coroutines/Flow. Sem backend no MVP. WorkManager para processamento periódico tolerante a atraso, não bloqueio em tempo real.

Contratos: CapabilityProvider, UsageSource, UsageRepository, RuleRepository, RuleEvaluator, RestrictionAdapter, IntegrityMonitor, InsightEngine, Clock/TimeZoneProvider. Ingestão idempotente -> normalização -> sessões/agregados -> UI. Regras -> avaliação determinística -> intervenção nativa -> resultado efetivo. Não encaminhar relatório iOS restrito à persistência compartilhada. App Groups apenas para estado permitido. Separar suporte de autorização e qualidade. Gradle módulos iniciais pequenos, subdividir conforme necessidade.

## Baseline V0.1 provisório
Kotlin 2.2.21, Compose 1.9.3, AGP 8.11.1, Gradle 8.13, JDK 17; compile/target SDK 36 e min SDK 26 são escolhas técnicas provisórias para prova Android, não decisão final de distribuição. iOS targets arm64 e simulatorArm64/x64; host Xcode/extensões e entitlement pendentes. Compatibilidade documental: SOURCES. Não houve build neste ambiente. Compatibilidade documental de Kotlin/AGP/Gradle e API 36 verificada; Gradle Wrapper oficial 8.13 fixado por checksum. Validar dependências resolvidas, SDK e build em ambiente apropriado. IDs com.ebarbozadev.retime.dev temporários.
