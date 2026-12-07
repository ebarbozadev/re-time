# Re:Time

Aplicativo de monitoramento, autocontrole, análise comportamental e produtividade. Samsung primeiro; Android e iOS desde a concepção, lojas futuramente.

**Estado: V0.1 em desenvolvimento.** O mantenedor relatou execução da primeira tela no emulador; a nova revisão introduz a interface de cinco destinos, busca e detalhes de apps e prova de conceito de observação de uso via eventos reais do Android. A nova revisão ainda não foi compilada no ambiente desta sessão. Não há APK verificado desta revisão, persistência Room, motor de bloqueio, monitoramento contínuo ou host Xcode pronto. Os documentos são consolidações operacionais do pacote integral ReTime_Especificacao_v1.0.zip.

## Comece aqui
- [AGENTS](AGENTS.md), [governança](GOVERNANCE.md), [segurança](SECURITY.md), [contribuição](CONTRIBUTING.md).
- [Visão](docs/requirements/PRODUCT_VISION.md), [requisitos](docs/requirements/REQUIREMENTS.md), [decisões](docs/decisions/DECISIONS.md), [pendências](docs/decisions/OPEN_QUESTIONS.md).
- [Arquitetura](docs/architecture/ARCHITECTURE.md), [capacidades](docs/architecture/PLATFORM_CAPABILITIES.md), [banco](docs/architecture/DATABASE.md), [motor](docs/architecture/RULE_ENGINE.md), [fontes](docs/architecture/SOURCES.md).
- [Design](docs/design/DESIGN_SYSTEM.md), [telas](docs/design/SCREENS.md), [referência local](docs/design/references/README.md).
- [Privacidade](docs/privacy/PRIVACY.md), [testes](docs/testing/TESTING.md), [roadmap](docs/planning/ROADMAP.md), [backlog](docs/planning/BACKLOG.md), [bootstrap](docs/planning/BOOTSTRAP.md), [changelog](CHANGELOG.md).

## Desenvolvimento Windows (RT-001/002)

Instale Android Studio, SDK Android 36, Build Tools 35.0.0 e JDK 17. Configure JAVA_HOME e ANDROID_HOME ou deixe o Android Studio gerar local.properties (não versionado). Aceite as licenças do SDK. O Gradle Wrapper oficial já está incluído; não precisa instalar Gradle global.

```powershell
git clone https://github.com/ebarbozadev/re-time.git
cd re-time
.\scripts\verify-android.ps1
```

O fluxo aprovado é de commits diretos em main. O script verifica o SHA-256 do JAR, executa o wrapper, compila o Android e roda os testes de unidade. Em caso de sucesso, o APK fica em androidApp/build/outputs/apk/debug/androidApp-debug.apk. Para instalação, use Android Studio e depuração USB autorizada no Samsung. iOS exige macOS/Xcode; host e extensões ainda pendentes.

[Registro de execução e impedimentos](docs/testing/RT-001-002_BUILD_EVIDENCE.md). Não declare sucesso antes dos testes. Sem licença aberta do aplicativo; wrapper Gradle tem licença upstream própria. Não publicar dados reais, segredos ou referência visual sem revisão.

### Testar a revisão visual e a POC Android

Atualize a main, sincronize/recompile o projeto no Android Studio e execute androidApp. Abra outros apps do emulador durante algum tempo; retorne ao Re:Time, conceda acesso ao uso e toque Atualizar. O gráfico e os aplicativos dependem dos eventos reais disponibilizados pelo sistema. Duração observada é uma estimativa parcial, não tempo de tela certificado. Sem eventos suficientes, a interface mostra — em vez de inventar valores. A aba Controle ainda não aplica regras. Veja [evidência e roteiro da POC](docs/testing/RT-003-005_USAGE_POC.md).
