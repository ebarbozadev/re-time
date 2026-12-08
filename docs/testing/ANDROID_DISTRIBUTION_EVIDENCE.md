# RT-032 — assinatura e atualização Android — 07/12/2026

## Builds locais

- `scripts/build-release.ps1 -VersionCode 1`: `BUILD SUCCESSFUL in 4m 24s`; 118 tarefas, 96 executadas e 22 reutilizadas.
- `scripts/build-release.ps1 -VersionCode 2`: `BUILD SUCCESSFUL in 1m 3s`; 118 tarefas, 19 executadas e 99 reutilizadas.
- AAB e APK release gerados para ambas as versões, pacote `com.ebarbozadev.retime`. Debug mantém `.dev`.
- `:shared:testDebugUnitTest` incluído nas execuções; tarefa reutilizada pelo Gradle. Relatórios existentes: 21 testes, zero falhas/erros/ignorados (DomainLogic 11, FoundationScreen 4, UsageObservation 6). Não afirmar que foram todos reexecutados nesta mudança.
- `apksigner verify` confirmou APK com assinatura v2/RSA 4096 nas duas versões e mesmo SHA-256 do certificado: `3ffb5f589a1404dd0622fa06a27ee3579a9856923132f907140852001f6715e9`.
- Teste sem configuração de assinatura: `:androidApp:validateReleaseSigning` recusou a execução com a mensagem esperada; proteção contra release sem credenciais confirmada.
- `jarsigner -verify` retornou `jar verified` e código 0 para o AAB inicial. Avisos: certificado autoassinado, ausência de timestamp e diferença de leitura JarFile/JarInputStream no ZIP de bundle; isso não comprova aceitação pelo Play Console. Nenhum envio ao Google foi realizado.
- Avisos preexistentes do build: expect/actual beta, API de curvas obsoleta e símbolos nativos mantidos. Lint vital de release passou.

## Instalação e atualização no emulador

- Dispositivo: `ReTime_API_36`, Android 16/API 36, `emulator-5554`.
- APK versão 1: `adb install -r` → `Success`; `am start -W` → `Status: ok`, processo ativo.
- APK versão 2 sobre a versão 1: `adb install -r` → `Success`; `am start -W` → `Status: ok`, processo ativo.
- `dumpsys package` confirmou incremento de `versionCode=1` para `versionCode=2` e manutenção de `firstInstallTime=2026-12-07 21:28:21`. Não foi realizada desinstalação.
- Essa verificação demonstra atualização com identidade/assinatura consistentes no emulador. Não testa migração de banco, dados pessoais, atualização pelo Obtainium/Google Play nem Samsung físico.

## Estado externo e pendências

### Canal gratuito publicado e conferido

- Commits `91a811b`, `4c3ce92` e `0baab5a` publicados em main. Ajustados o contexto de caminho temporário do runner e a serialização `additionalSettings` exigida pelo Obtainium 1.7.5 durante a validação inicial.
- [Execução 47955775906](https://github.com/ebarbozadev/re-time/actions/runs/47955775906) concluída com `success`: configuração da assinatura, build release, testes de unidade, artefatos e publicação.
- [Pré-versão v0.1.0-internal.1003](https://github.com/ebarbozadev/re-time/releases/tag/v0.1.0-internal.1003) publicada automaticamente, contendo `retime.apk`, `retime.aab`, `SHA256SUMS.txt` e `obtainium.json`.
- APK baixado do release público: hash SHA-256 correspondente ao manifesto e certificado de assinatura correspondente à chave local de distribuição, verificados com `apksigner`.
- Obtainium 1.7.5 oficial instalado no emulador após validar o certificado oficial. Link de importação corrigido e testado: app importado com sucesso.
- Tela de detalhes do Obtainium inspecionada: versão instalada `0.1.0-internal.2`, versão disponível `v0.1.0-internal.1003`, arquivo `retime.apk`, repositório correto, certificado correto e botão Update habilitado. Isso confirma detecção da atualização publicada; a instalação dessa versão pelo Obtainium não foi acionada.
- Link de importação HTTPS conferido por decodificação e comparação com `distribution/obtainium.json`. Faixa de pré-lançamentos e filtro exclusivo do APK habilitados.
- Mantenedor preferiu o link para instalação no celular. Nenhum Samsung conectado ou instalação em aparelho físico nesta etapa. A instalação inicial no celular e eventuais autorizações do Android ficam a cargo do mantenedor.

- Na primeira etapa de validação local, nenhum pagamento, upload à loja ou publicação de GitHub Release foi realizado.
- Cadastro de desenvolvedor Play ainda incompleto. Após discutir taxa/identificação, o mantenedor autorizou o canal gratuito GitHub + Obtainium e escolheu receber o link, sem conectar o celular.
- Os quatro secrets de assinatura foram cadastrados com o CLI oficial no armazenamento de secrets de `ebarbozadev/re-time`; listagem de nomes e `ANDROID_RELEASE_ENABLED=true` verificadas. Os valores não foram exibidos, incluídos em commits ou publicados em arquivos. Autenticação existente usada sem criação de token adicional.
- Workflow de publicação de pré-versões ativado para main, com testes, assinatura, APK/AAB, hashes e configuração Obtainium. Primeira publicação e detecção no Obtainium confirmadas acima. Não é validação de loja ou de hardware físico.
- Chave e senhas fora do repositório, protegidas por ACL para usuário/SYSTEM. APK/AAB e cópias de validação ficam em caminhos ignorados pelo Git. Sintaxe do script PowerShell e `git diff --check` verificados.
- Não fecha RT-032, gates de privacidade/acessibilidade/distribuição ou V0.1.
