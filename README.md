# Re:Time

Aplicativo de monitoramento, autocontrole, análise comportamental e produtividade. Samsung primeiro; Android e iOS desde a concepção, lojas futuramente.

**Estado: V0.1 iniciada, scaffold não compilado.** Há código inicial Android/KMP, interface básica que indica ausência de coleta e checagem de permissão de uso. Não há APK verificado, Gradle Wrapper completo, persistência Room, bloqueio, monitoramento de tempo ou host Xcode pronto. Os documentos são consolidações operacionais do pacote integral ReTime_Especificacao_v1.0.zip.

## Comece aqui
- [AGENTS](AGENTS.md), [governança](GOVERNANCE.md), [segurança](SECURITY.md), [contribuição](CONTRIBUTING.md).
- [Visão](docs/requirements/PRODUCT_VISION.md), [requisitos](docs/requirements/REQUIREMENTS.md), [decisões](docs/decisions/DECISIONS.md), [pendências](docs/decisions/OPEN_QUESTIONS.md).
- [Arquitetura](docs/architecture/ARCHITECTURE.md), [capacidades](docs/architecture/PLATFORM_CAPABILITIES.md), [banco](docs/architecture/DATABASE.md), [motor](docs/architecture/RULE_ENGINE.md), [fontes](docs/architecture/SOURCES.md).
- [Design](docs/design/DESIGN_SYSTEM.md), [telas](docs/design/SCREENS.md), [referência local](docs/design/references/README.md).
- [Privacidade](docs/privacy/PRIVACY.md), [testes](docs/testing/TESTING.md), [roadmap](docs/planning/ROADMAP.md), [backlog](docs/planning/BACKLOG.md), [bootstrap](docs/planning/BOOTSTRAP.md), [changelog](CHANGELOG.md).

## Desenvolvimento Windows
Instale Android Studio, SDK Android 36 e JDK 17 (ou JDK compatível com AGP). Use Gradle 8.13 oficial para gerar o wrapper inicial; ainda não está incluído. Em PowerShell:

```powershell
git clone https://github.com/ebarbozadev/re-time.git
cd re-time
git switch -c feat/v0.1-foundation
gradle wrapper --gradle-version 8.13 --distribution-type bin
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :shared:testDebugUnitTest
```

Se Gradle não estiver instalado, baixe a distribuição oficial em https://gradle.org/releases/ e use seu bin/gradle.bat; valide checksum oficial. Abra o projeto no Android Studio, sincronize, configure o SDK local sem versionar local.properties, conecte o Samsung com depuração USB autorizada e execute androidApp depois de build bem-sucedido. Ou abra Codex nesta pasta e siga BOOTSTRAP.md. Não instalar APK que não foi gerado/verificado. iOS necessita macOS/Xcode. Sem licença aberta definida; não publicar dados reais, segredos ou referência visual sem revisão.
