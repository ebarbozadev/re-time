# Re:Time iOS — implementação nativa em desenvolvimento

Host SwiftUI com cinco destinos, integração da base Compose KMP e quatro extensões:
Device Activity Monitor, Report, Shield Configuration e Shield Action. Não foi compilado nem executado em iPhone nesta sessão. O relatório é exibido dentro da extensão isolada; não recebe App Group e nunca exporta dados. O App Group do host/monitor armazena somente configuração e tokens opacos autorizados. Nesta POC o limite diário coletivo usa seleção explícita de apps e um único monitor; não há regras Android sincronizadas, níveis múltiplos, pausa, histórico de sessões ou paridade. A remoção do agendamento limpa o escudo voluntário. A POC não é uma aprovação da V0.7.

## Ambiente e geração
macOS, Xcode compatível com Kotlin/Native 2.2.21, JDK 17, SDK Android 36 para configuração do projeto Gradle, XcodeGen. XcodeGen foi escolhido provisoriamente para gerar o projeto sem versionar arquivos específicos da máquina. Use uma versão revisada de https://github.com/yonaskolb/XcodeGen/releases; exemplo de instalação local: brew install xcodegen. Em iosApp, execute xcodegen generate e abra ReTime.xcodeproj. Inspecione os Info.plist gerados com o template do Xcode utilizado (especialmente EXAppExtensionAttributes da extensão Report).
- Selecione sua Apple Developer Team em todos os cinco targets. IDs com.ebarbozadev.retime.dev e grupo são provisórios; cadastre App IDs e App Group autorizados, ajuste project.yml e NativeShared/ScreenTimeConfig.swift se necessário.
- Family Controls deve estar habilitado no app e extensões; solicite entitlement de distribuição de cada alvo para App Store/TestFlight. Não publique certificados, chaves ou provisioning profiles.
- Script Gradle embedAndSignAppleFrameworkForXcode compila/vincula ReTimeShared antes de compilar Swift. Desative sandbox de scripts no host conforme configuração.
- Para compilar sem assinatura no simulador: xcodebuild -project ReTime.xcodeproj -scheme ReTime -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build.
- Teste autorizado em iPhone real: negação/revogação, seleção de apps não essenciais, relatório nativo, limite pequeno, callback/shield, renovação, desativação e saída segura. Compare com Screen Time, não com métricas Android de desbloqueio. Simulador não confirma Screen Time.
- A configuração diária 00:00–23:59 é provisória e deixa o minuto final fora; validar calendário e callbacks reais antes de fechar P-03/P-09/P-16.

Referências: https://developer.apple.com/documentation/familycontrols/authorizationcenter ; https://developer.apple.com/documentation/deviceactivity/deviceactivityreport ; https://developer.apple.com/documentation/deviceactivity/deviceactivitymonitor ; https://developer.apple.com/documentation/managedsettingsui ; https://kotlinlang.org/docs/multiplatform/multiplatform-direct-integration.html
