# Distribuição e atualizações Android — RT-032

Preparação solicitada em 07/12/2026. Canal gratuito GitHub Releases + Obtainium escolhido pelo mantenedor. Não é liberação de produção nem fechamento dos gates; nenhuma publicação em loja.

Builds assinados 1 e 2 gerados com sucesso; instalação da versão 1 e atualização para a versão 2 confirmadas no emulador, sem desinstalar. Ver [evidência de distribuição](../testing/ANDROID_DISTRIBUTION_EVIDENCE.md).

## Identidade e assinatura

- Pacote de distribuição preparado: `com.ebarbozadev.retime`.
- Debug mantém `com.ebarbozadev.retime.dev`, instalado separadamente. A instalação de distribuição não migra o banco do debug.
- Cada atualização precisa de um `versionCode` maior e da mesma chave de assinatura. Não apagar dados ou desinstalar para atualizar a mesma distribuição.
- Chave RSA de upload e configuração local ficam em `%USERPROFILE%/.android/retime-release/`, com acesso restrito ao usuário e SYSTEM. Não são versionadas. Fazer backup protegido dessa pasta; não enviar chave ou senhas pelo chat.
- A assinatura de APK distribuído diretamente usa essa chave. No Google Play, escolher e manter a assinatura de app do Play App Signing; a chave de upload pode ser diferente da chave que assina os APKs da loja. Não prometer atualização entre canais com certificados diferentes.

## Gerar uma versão assinada no Windows

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\build-release.ps1 -VersionCode 1
```

Usar um código maior nas versões seguintes. O script confere o wrapper, executa testes e gera:

- `androidApp/build/outputs/bundle/release/androidApp-release.aab`: envio ao Google Play.
- `androidApp/build/outputs/apk/release/androidApp-release.apk`: distribuição direta/testes.

O Gradle recusa release sem configuração de assinatura. É possível selecionar outro arquivo protegido com `RETIME_SIGNING_PROPERTIES` ou usar `RETIME_KEYSTORE_PATH`, `RETIME_STORE_PASSWORD`, `RETIME_KEY_ALIAS`, `RETIME_KEY_PASSWORD`. Não colocar senhas na linha de comando ou em arquivos versionados.

## Geração no GitHub Actions

O workflow `.github/workflows/android-release.yml` prepara os dois arquivos assinados e hashes SHA-256 e publica uma pré-versão no GitHub Releases após build/testes bem-sucedidos. Não faz upload para lojas.

Antes de ativá-lo, configurar estes secrets no repositório usando a mesma chave local:

| Secret | Conteúdo |
|---|---|
| `RETIME_KEYSTORE_BASE64` | Keystore codificado em Base64, sem quebras de linha |
| `RETIME_STORE_PASSWORD` | Senha do keystore |
| `RETIME_KEY_ALIAS` | Alias da chave |
| `RETIME_KEY_PASSWORD` | Senha da chave |

Rodar manualmente por Actions → Android signed test bundle. A variável `ANDROID_RELEASE_ENABLED=true` habilita geração e publicação em pushes dos caminhos de código/configuração a main. O código de versão é `1000 + github.run_number`; uma reexecução mantém o mesmo código. Os arquivos no GitHub Releases são o canal permanente; os artefatos adicionais do Actions expiram após 14 dias. Uma falha não publica a versão.

Os quatro secrets foram configurados pelo CLI oficial no repositório e a variável de ativação foi verificada em 07/12/2026. Chave e senhas foram enviadas apenas ao armazenamento criptografado de secrets, sem inclusão no Git, logs ou releases. O workflow só publica a partir de main. A [primeira execução concluída](https://github.com/ebarbozadev/re-time/actions/runs/47955775906) publicou a pré-versão `0.1.0-internal.1003`; o Obtainium do emulador identificou o APK como atualização disponível.

## Opção Google Play

A conta Google atual ainda precisa concluir o cadastro de desenvolvedor. O Play Console exige taxa única de US$ 25, confirmação de identidade e etapas de verificação aplicáveis. Não houve pagamento nem submissão nesta preparação.

Após cadastro e aprovação: criar Re:Time, conferir o pacote antes do primeiro envio, ativar Play App Signing, enviar o AAB à faixa de teste interno e cadastrar os testadores. Instalar pelo link de participação. A Play Store poderá entregar atualizações conforme as configurações do aparelho; novos builds precisam ser enviados e liberados na faixa. Isso não implica aprovação para produção.

## Alternativa gratuita para uso pessoal

GitHub Releases pode hospedar o APK assinado de cada versão. O Obtainium pode acompanhar esse repositório e notificar/instalar atualizações, conforme as permissões e confirmações do Android. Não exige publicação na Play Store nem a taxa do Play Console.

No Brasil, a verificação de desenvolvedores também afeta distribuição fora da Play Store em dispositivos certificados. Para uso pessoal sem intenção comercial, a conta gratuita de distribuição limitada no Android Developer Console permite até 50 dispositivos autorizados, não exige documento governamental e usa autorização por link/QR. Ainda exige Conta Google com verificação em duas etapas e perfil com nome/endereço. Confirmar a elegibilidade para a fase pessoal do Re:Time; uma futura distribuição comercial tem requisitos diferentes.

O canal foi escolhido. [Instruções de instalação e link de importação](../../distribution/README.md) já incluem pré-lançamentos e filtro exclusivo para `retime.apk`. O mantenedor optou por receber o link no celular, sem conexão USB. Cadastro do pacote/dispositivos no Android Developer Console continua necessário se exigido pelo aparelho. Não confundir os artefatos temporários do Actions com releases permanentes acompanhados pelo Obtainium.

## Fontes verificadas em 07/12/2026

- [Cadastro do Play Console](https://support.google.com/googleplay/android-developer/answer/6112435?hl=pt-BR).
- [Teste interno](https://support.google.com/googleplay/android-developer/answer/9845334?hl=pt-BR).
- [Assinatura Android](https://developer.android.com/studio/publish/app-signing).
- [Distribuição limitada gratuita](https://developer.android.com/developer-verification/guides/limited-distribution).
- [Obtainium](https://obtainium.imranr.dev/).
