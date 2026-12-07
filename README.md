# Re:Time

Aplicativo de monitoramento do tempo digital, autocontrole, análise comportamental e produtividade.

**Estado:** planejamento v1.0 aprovado; implementação V0.1 ainda não iniciada. Android (Samsung) é o primeiro alvo de testes; iOS é alvo arquitetural desde o início. Publicação nas lojas é futura, condicionada à viabilidade, políticas e autorizações. Não há APK, projeto Gradle/Xcode ou build validado ainda.

## Comece aqui

1. [AGENTS.md](AGENTS.md): regras para agentes de programação.
2. [Governança](GOVERNANCE.md), [segurança](SECURITY.md) e [contribuição](CONTRIBUTING.md).
3. [Visão](docs/requirements/PRODUCT_VISION.md), [requisitos](docs/requirements/REQUIREMENTS.md), [decisões](docs/decisions/DECISIONS.md) e [pendências](docs/decisions/OPEN_QUESTIONS.md).
4. [Arquitetura](docs/architecture/ARCHITECTURE.md), [capacidades](docs/architecture/PLATFORM_CAPABILITIES.md), [banco](docs/architecture/DATABASE.md) e [motor de regras](docs/architecture/RULE_ENGINE.md).
5. [Design system](docs/design/DESIGN_SYSTEM.md), [telas](docs/design/SCREENS.md) e [referência visual local](docs/design/references/README.md).
6. [Privacidade](docs/privacy/PRIVACY.md), [testes](docs/testing/TESTING.md) e [fontes](docs/architecture/SOURCES.md).
7. [Roadmap](docs/planning/ROADMAP.md), [backlog](docs/planning/BACKLOG.md), [bootstrap V0.1](docs/planning/BOOTSTRAP.md) e [CHANGELOG](CHANGELOG.md).

## Desenvolvimento local

```powershell
git clone https://github.com/ebarbozadev/re-time.git
cd re-time
git switch -c feat/v0.1-foundation
```

Abra esta pasta no Codex ou editor e use o prompt de `docs/planning/BOOTSTRAP.md`. A primeira tarefa é gerar o scaffold executável e verificar o build Android. O iOS exige macOS/Xcode para compilação/assinatura; não declarar validação sem evidência. A primeira versão pessoal utilizável está planejada para V0.3.

## Dados e direitos

Repositório público não significa licença de código aberto. Não foi escolhida uma licença. Não publicar chaves, dados reais, dumps, logs, backups, APKs ou imagens de referência sem autorização. O nome Re:Time foi aprovado para o projeto, não verificado comercialmente. Ver GOVERNANCE.md.
