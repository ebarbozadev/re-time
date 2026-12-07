# Evidências e critérios de aceite — revisão integrada 07/12/2026

## Evidência efetivamente obtida
- Núcleo Kotlin puro: 16 verificações independentes passaram via kotlinc/JVM 1.9; blob DomainLogic da primeira revisão conferido por SHA Git, commit da1b23d. Casos: união de spans, carry-in de sessão, múltiplas atividades, lock, exclusão, agenda overnight/limite exclusivo, dias, precedência, exceção, falha aberta e essencial, comparação ausente, sugestão com 7 dias e regra de categoria. Testes não demonstram a precisão do SO.
- GitHub Actions Android: run [47744071533](https://github.com/ebarbozadev/re-time/actions/runs/47744071533) falhou antes do build por sdkmanager indisponível; setup do SDK corrigido. Run [47744191817](https://github.com/ebarbozadev/re-time/actions/runs/47744191817), commit bec39fe: checksum wrapper, SDK, :androidApp:assembleDebug e :shared:testDebugUnitTest concluídos, APK debug existente; log BUILD SUCCESSFUL in 2m 56s. Avisos de APIs de desenho obsoletas e expect/actual beta. Não é validação de runtime.
- Run [47744752625](https://github.com/ebarbozadev/re-time/actions/runs/47744752625), commit 7f96772: primeira tentativa falhou em resolução do plugin KSP antes de compilar; segunda tentativa concluída com sucesso, incluindo build, testes e verificação do APK.
- Núcleo revisado: 17 verificações independentes passaram, acrescentando a exigência de permissão na pausa. SHA do blob local e remoto coincidente: 9e3dfbbc1147f500a535a453d4fb888344abc541.
- Revisão de código 282d33f: [Android run 47745299628](https://github.com/ebarbozadev/re-time/actions/runs/47745299628) e [iOS run 47745299617](https://github.com/ebarbozadev/re-time/actions/runs/47745299617) disparados. No último acompanhamento, build Android e Xcode build sem assinatura em andamento; Xcode selecionado e XcodeGen com checksum verificado e projeto gerado com sucesso. Verificar conclusão diretamente nos logs.
- Linux local: sem Android SDK, Gradle e Xcode; DNS bloqueou aquisição local. CI remoto é evidência do build; não executamos no Samsung/iPhone do mantenedor nesta sessão.
- Referência visual original reinspecionada: fundo claro, texto escuro, azul, divisores, listas, cinco destinos, gráficos, hierarquia de métricas e pausa. Implementação compara esses elementos por revisão de código; não houve screenshot da revisão integrada. Fonte do sistema provisória, Inter não incorporada, tema escuro e ajustes finos pendentes; não declarar fidelidade pixel-perfect.

## Matriz por versão (sem liberação)
| Versão | Código de desenvolvimento | Gate ainda aberto |
|---|---|---|
| V0.2 | Importação UsageEvents, união de duração, sessões/aberturas/desbloqueio estimados, listener de notificações, Room e catálogo, categorias e filtros, histórico e dashboard; worker opcional | Medir cobertura, precisão e persistência, revogação e reinício; histórico real de notificações só após consentimento |
| V0.3 | Regras diárias/semanais/sessão/aberturas/horários/intervalo/permanente/pausa; escopo app/categoria, dias, três níveis, perfis, exceções; redirecionamento experimental | Limites por contadores ainda não disparam bloqueios rígidos; validar intervenção, extensão, modo multijanela, segurança e MVP no Samsung |
| V0.4 | Dia/semana/mês, classificação por sessão, comparações qualificadas, mapa de calor, linha do tempo, metas, CSV | Qualidade e denominadores, período customizado, relatórios avançados e classificação retroativa |
| V0.5 | Perfis manuais/agendados, padrões do dia, recomendações de revisão de limite, pausa com contagem real | Teste de intervenção e histórico, notificações/insights inteligentes avançados, foco/descanso e recorrência completa |
| V0.6 | CI, guardas de segurança, exclusão, deduplicação, fuso, tema e semântica acessível inicial, worker opcional | Bateria/latência, Android/iOS reais, auditoria de acessibilidade, fontes/idiomas, integração Room e backup, migrações |
| V0.7 | Host SwiftUI, integração framework compartilhado, autorização/seleção, monitor e shield, report e shield action | Compilar Xcode, configurar conta/entitlements e testar iPhone real; paridade limitada, sem extração de report |
| V0.8 | Backup RTB1 de configurações, restore desativado, exportação CSV, rascunho de política e checklist | Conta/provedor/backend opcional, backup histórico, segurança e restore, nome/IDs, assinatura, TestFlight/Play, aprovação |
 
## Roteiro de aceitação no Samsung (T01–T23)
Use apps não essenciais e dados sintéticos; nunca publique capturas pessoais ou logs sensíveis.
1. T01/T14/T18: instalar debug, iniciar offline sem login; negar permissões, navegar e verificar — em dados indisponíveis.
2. T02/T03/T04/T10: conceder Usage Access; use dois apps por intervalos cronometrados, compare duração por app e união total com Bem-estar Digital; repetir atualização, atravessar meia-noite, mudar fuso e usar PiP/multiwindow. Registrar valor de referência, observado, diferença absoluta e cobertura, sem assumir equivalência das métricas.
3. T05/T06/T12: reiniciar, desligar/ligar a opção periódica, bateria baixa, revogar permissões durante uso, excluir app de monitoramento/controle/produtividade separadamente. Verificar ausência de nova coleta não autorizada e histórico salvo explicitamente identificado.
4. T07–T09/T11: criar regras app/categoria, aviso, horários, bloqueio permanente, perfil e exceção, usar somente apps de teste; conferir prevalência e saída segura. Nunca testar restrição em app de emergência, launcher, ajustes ou telefone. Contador estimado não deve impor bloqueio. Desativar serviço e consentimento; dispositivo deve continuar utilizável.
5. T15: enviar notificações de teste, atualizar/remover/repostar; verificar deduplicação e ausência de conteúdo no banco/exportação.
6. T16/T17: classificar sessão; total não deve mudar. Testar sugestão somente se houver evidência suficiente; recusar deve preservar regra.
7. T13/T19/T23: criar dados sintéticos; reiniciar, atualizar, exportar CSV, fazer backup RTB1, restaurar, conferir regras/perfis desativados. Senha incorreta/corrupção devem falhar sem alterar configuração. Excluir histórico e atualizar sem reimportar antes do marco. Migração futura e exclusão por período pendentes.
8. T21: leitor de tela, fonte ampliada, contraste, rotação, cinco áreas, toque, texto longo e tema; comparar screenshots com referência local. PT-BR implementado; tradução EN e Inter pendentes.
9. T22: medir baseline sem monitoramento, depois uso+notificações, worker, intervenção ativa durante testes prolongados. Registrar modelo, SO, duração, bateria inicial/final, uso, latência observada, reinício e falhas. Definir orçamento somente após medições.
10. T20: macOS/Xcode, build unsigned e assinado para iPhone, autorizar individualmente, selecionar apps não essenciais, conferir report, threshold, shield, limpeza/revogação, ausência de trânsito de report para host. Simulador não comprova Screen Time. Validar autorização Apple para app e extensões.

Nenhum cenário de hardware foi marcado aprovado nesta sessão. Cada evidência futura deve registrar commit, plataforma, modelo, versão SO, passos, esperado, observado e resultado.
