# RT-001 / RT-002 — evidência de execução

## Inspeção efetivamente realizada
- Revisados AGENTS, README, GOVERNANCE, todos os documentos em docs/ e arquivos Gradle/Kotlin/manifest do commit cc6694f.
- Linux x86_64 (kernel 6.18.64), OpenJDK 21.0.12.1 disponível. Nenhum gradle, adb, sdkmanager ou xcodebuild encontrado no PATH; diretórios usuais de SDK/cache não encontrados.
- curl para services.gradle.org: código 6, DNS indisponível. git ls-remote para GitHub: falhou na resolução do host. Logo, não foi possível instalar SDK/Gradle, clonar via Git ou executar o build neste ambiente. A conexão GitHub permite inspecionar e publicar arquivos, não acessar a máquina Windows do mantenedor.
- Kotlin 2.2.21 suporta Gradle 7.6.3–8.14 e AGP até 8.11.1 conforme matriz oficial. AGP 8.11 suporta API 36, Gradle 8.13, JDK 17 e Build Tools 35.0.0. Compose 1.9.3 usa plugin de compilação com a mesma versão do Kotlin.
- Wrapper oficial da tag v8.13.0 recuperado e JAR republicado com SHA Git idêntico ao upstream. A distribuição foi fixada com SHA-256 oficial. Ver gradle/README.md.

## Alterações
- Wrapper oficial e licença upstream; gradlew executável; configuração de checksum.
- Compose build feature explícita nos módulos Android; quatro testes de mensagens de estado (não substituem testes de coleta).
- Script de verificação Windows: hash do wrapper, versão Gradle, assembleDebug, testDebugUnitTest, existência do APK.

## Resultado e gates
| Verificação | Resultado |
|---|---|
| Revisão de documentos e código | Realizada |
| Compatibilidade documental de versões | Verificada |
| Wrapper, scripts e configuração | Recuperados e versionados; execução pendente |
| SDK Android no ambiente desta sessão | Ausente |
| Build Android / APK | Não executado |
| Testes Kotlin | Não executados |
| Host Xcode, hardware Samsung/iPhone e POC | Não verificados |
| RT-001 / RT-002 | Em andamento |
| Gate V0.1 | Aberto; V0.2 não autorizada |

Em Windows, instalar JDK 17 e SDK 36 + Build Tools 35.0.0 pelo Android Studio, configurar JAVA_HOME e SDK (ANDROID_HOME ou local.properties ignorado pelo Git), aceitar licenças. Executar scripts/verify-android.ps1. Registrar resultado e falhas com comandos e logs sanitizados. Nenhum dado pessoal, APK ou cache deve ser commitado. O workflow Android, se publicado e habilitado, oferece evidência independente; não assumir sucesso pela existência do arquivo YAML.

## Retorno do mantenedor
O mantenedor informou que conseguiu abrir o projeto e executá-lo no emulador, visualizando a tela inicial de permissão. É evidência relatada de execução da revisão anterior, não resultado de logs/testes automatizados ou da nova POC. RT-001/002 seguem em andamento (iOS e CI pendentes).
