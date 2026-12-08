# Re:Time

Aplicativo de monitoramento, autocontrole, análise comportamental e produtividade. Samsung primeiro; Android e iOS desde a concepção, lojas futuramente.

**Instalar no Android e receber atualizações:** [configurar o Re:Time no Obtainium](distribution/README.md). Builds de teste pessoal, assinados e distribuídos pelo GitHub Releases.

**Estado: revisão de desenvolvimento integrada das metas V0.2–V0.8; não é release concluído.** Android tem interface de cinco áreas, observação de uso, Room/SQLite, notificações, categorias, regras, perfis, metas, análises, recomendações, intervenções experimentais e backup local de configurações. iOS tem host SwiftUI e quatro extensões Screen Time em desenvolvimento. Build Android e testes unitários passaram em `bec39fe` ([CI](https://github.com/ebarbozadev/re-time/actions/runs/47744191817)) e `7f96772` ([CI, tentativa 2](https://github.com/ebarbozadev/re-time/actions/runs/47744752625)). A revisão de código `282d33f` tem [CI Android](https://github.com/ebarbozadev/re-time/actions/runs/47745299628) e [CI iOS sem assinatura](https://github.com/ebarbozadev/re-time/actions/runs/47745299617); consultar conclusão antes de liberar. Hardware, cobertura dos dados, bloqueios, iOS e distribuição ainda têm gates abertos. Os documentos originais e decisões DEC-001–061 continuam vigentes.

## Comece aqui
- [AGENTS](AGENTS.md), [governança](GOVERNANCE.md), [segurança](SECURITY.md), [contribuição](CONTRIBUTING.md).
- [Visão](docs/requirements/PRODUCT_VISION.md), [requisitos](docs/requirements/REQUIREMENTS.md), [decisões](docs/decisions/DECISIONS.md), [pendências](docs/decisions/OPEN_QUESTIONS.md).
- [Arquitetura](docs/architecture/ARCHITECTURE.md), [capacidades](docs/architecture/PLATFORM_CAPABILITIES.md), [banco](docs/architecture/DATABASE.md), [motor](docs/architecture/RULE_ENGINE.md), [fontes](docs/architecture/SOURCES.md).
- [Design](docs/design/DESIGN_SYSTEM.md), [telas](docs/design/SCREENS.md), [referência local](docs/design/references/README.md).
- [Privacidade](docs/privacy/PRIVACY.md), [testes](docs/testing/TESTING.md), [roadmap](docs/planning/ROADMAP.md), [backlog](docs/planning/BACKLOG.md), [bootstrap](docs/planning/BOOTSTRAP.md), [changelog](CHANGELOG.md).

## Desenvolvimento Windows (RT-001/002)

Para preparar versões assinadas e receber atualizações no celular, consulte [distribuição Android](docs/planning/ANDROID_DISTRIBUTION.md).

Instale Android Studio, SDK Android 36, Build Tools 35.0.0 e JDK 17. Configure JAVA_HOME e ANDROID_HOME ou deixe o Android Studio gerar local.properties (não versionado). Aceite as licenças do SDK. O Gradle Wrapper oficial já está incluído; não precisa instalar Gradle global.

```powershell
git clone https://github.com/ebarbozadev/re-time.git
cd re-time
.\scripts\verify-android.ps1
```

O fluxo aprovado é de commits diretos em main. O script verifica o SHA-256 do JAR, executa o wrapper, compila o Android e roda os testes de unidade. Em caso de sucesso, o APK fica em androidApp/build/outputs/apk/debug/androidApp-debug.apk. Para instalação, use Android Studio e depuração USB autorizada no Samsung. iOS exige macOS/Xcode, geração do projeto XcodeGen, configuração da Apple Developer Team e entitlements; veja [instruções iOS](iosApp/README.md).

[Registro de execução e impedimentos](docs/testing/RT-001-002_BUILD_EVIDENCE.md). Não declare sucesso antes dos testes. Sem licença aberta do aplicativo; wrapper Gradle tem licença upstream própria. Não publicar dados reais, segredos ou referência visual sem revisão.

### Testar a revisão integrada Android

1. Atualize `main`, sincronize o Gradle e execute `androidApp`.
2. Navegue pelas cinco áreas sem permissões. Nenhuma duração deve ser inventada.
3. Autorize o acesso ao uso, use outros aplicativos e retorne ao Re:Time. Toque Atualizar.
4. Em Apps, selecione um app, configure categoria/classificação/exclusões. Em Controle, configure limites e perfis voluntários. Contadores estimados não disparam bloqueios rígidos.
5. Em Ajustes, autorize separadamente notificações, atualização periódica opcional e intervenções voluntárias. Teste bloqueio por horário apenas em aplicativo não essencial. Assegure que é possível cancelar/revogar.
6. Consulte Análises, metas, recomendações e exportação. Teste persistência, exclusão, backup/restauração com dados sintéticos.
7. Siga o [roteiro de evidências e lacunas](docs/testing/V02-V08_EVIDENCE.md) e [preparação comercial](docs/planning/COMMERCIAL_READINESS.md).

A importação usa eventos disponibilizados pelo sistema; tempo observado não equivale a tempo de tela certificado. O histórico armazenado não é enviado para servidor; exportação CSV é voluntária e contém dados sensíveis. Backup criptografado é apenas de configurações. Não publique dados, chaves ou backups reais no repositório.
