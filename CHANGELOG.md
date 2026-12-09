# Changelog

## UX ? indicadores, regras e interven??es
- Gr?fico destaca o hor?rio selecionado; distribui??o apresenta classifica??es existentes e sugest?es identificadas. Detalhes esclarecem sess?es e hor?rios observados.
- Regra criada pelo detalhe mant?m o app, explica perfil independente; interruptores animados e bot?o duplicado de perfil removido.
- Limite observado apresenta tela volunt?ria com op??o de continuar, mesmo quando avisos breves s?o suprimidos; dados estimados n?o garantem bloqueio. Validado em emulador; hardware f?sico pendente.

## RT-032 — preparação de distribuição Android — 07/12/2026
- Canal gratuito GitHub Releases + Obtainium autorizado; publicação automática de pré-versões assinadas configurada, com secrets protegidos e link de importação que inclui a faixa de testes.
- Identidade `com.ebarbozadev.retime` para release, preservando `.dev` no debug, versões configuráveis e bloqueio de release sem assinatura.
- Chave de upload criada fora do repositório em diretório protegido; script Windows e workflow para gerar AAB/APK assinados com testes e hashes.
- Builds assinados 1 e 2 concluídos e atualização 1 → 2 verificada no emulador, com mesma assinatura e sem desinstalação; evidência em `docs/testing/ANDROID_DISTRIBUTION_EVIDENCE.md`.
- Publicação/atualizações pela loja ainda dependem do cadastro e da configuração do canal; alternativa gratuita documentada. Nenhum pagamento, publicação em loja ou gate concluído.

## Planejamento v1.0 — 06/12/2026
DEC-001–061 aprovadas. Produto, arquitetura, roadmap, design e especificação original consolidados.

## V0.1 — início, não liberada
Governança e documentação operacional versionadas; scaffold KMP/Compose inicial e tela honesta de permissão/estado. Versões provisórias fixadas. Build, Gradle Wrapper, iOS/Xcode, provas de conceito e persistência ainda precisam ser validados; não há APK verificado.

## V0.1 — RT-001/002 em andamento
- Wrapper oficial Gradle 8.13, checksum da distribuição e licença upstream.
- Configuração Android Compose revisada, quatro testes de estado de autorização, script Windows para build/testes.
- Evidência: docs/testing/RT-001-002_BUILD_EVIDENCE.md. SDK/Gradle e DNS indisponíveis no ambiente; nenhum build, APK ou teste executado com sucesso ainda. Sem avanço para V0.2.

## Governança — fluxo direto em main
- PR #1 incorporado a main por autorização explícita do mantenedor, com build/testes ainda pendentes.
- Commits futuros diretamente em main, sem branches/PRs por padrão. Gates, evidências, segurança e proibição de force-push permanecem.

## V0.1 — interface navegável e observação Android (RT-003/004/005)
- Cinco destinos, dashboard, gráfico por hora, listagem pesquisável com ícones acessíveis, detalhe de app, análises do dia e ajustes; layout orientado pela imagem aprovada. Controles ainda não implementados identificados explicitamente.
- Consulta UsageEvents em segundo plano com permissão, relatório somente em memória, estimativa parcial por app e união temporal para evitar dupla contagem. Desbloqueios são eventos KEYGUARD_HIDDEN; notificações indisponíveis.
- Seis verificações do núcleo puro Kotlin executadas via kotlinc/JVM; código do núcleo conferido pelo hash Git. Não houve build Gradle, teste Compose ou execução Android da nova revisão nesta sessão. Mantenedor relata que a revisão anterior abriu no emulador. Gate V0.1 continua aberto.

## 07/12/2026 — revisão integrada de desenvolvimento (metas V0.2–V0.8; gates abertos)
- Domínio KMP: sessões, união temporal, regras, agendas, precedência, exceções, comparações e sugestões locais; 16 casos independentes passaram na primeira revisão.
- Room KMP/SQLite: snapshots idempotentes, sessões, notificações sem conteúdo, regras, perfis, metas e preferências; exclusão local com marco contra reimportação. Schema v1, migrações futuras ainda não exercitadas.
- Android: dashboard, detalhes, pesquisa e filtros, organização, editor de regras, perfis, análise por período, distribuição por classificação, mapa horário, linha do tempo, metas e recomendações. Personalização de seções, tema e estados sem dados.
- Intervenções experimentais com consentimento separado, somente apps elegíveis, pausa, redirecionamento voluntário, registro e saída segura. Limites calculados por eventos estimados ainda não bloqueiam rigidamente; avisos e agendas sujeitos a validação.
- V0.6: CI, testes unitários, atualização periódica opcional, proteção de funções essenciais, datas civis/fuso, checagens de autorização e tratamento de falhas; medições em hardware pendentes.
- iOS: host SwiftUI, autorização individual, seleção de apps, limite diário coletivo experimental, monitor, report isolado e shields; geração XcodeGen. Não afirmar execução de Screen Time sem iPhone real.
- V0.8: exportação CSV, backup e restauração de configurações criptografadas, rascunho de privacidade e checklist de beta. Conta, sincronização, histórico em backup, assinatura, entitlements e lojas pendentes.
- CI: build Android + testes e APK verificado em bec39fe, run 47744191817. Revisão posterior encontrou falha de resolução de KSP, reexecução solicitada; o estado do CI atual deve ser consultado antes de liberar. Sem tag/release V0.2–V0.8.
- Referência visual aprovada revisada; sem screenshot da revisão integrada, fonte do sistema provisória e personalização visual adicional pendente. [Evidências](docs/testing/V02-V08_EVIDENCE.md).

### Evidências posteriores do mesmo ciclo
- Revisão 7f96772: a segunda tentativa do run 47744752625 passou (build, testes, APK). Primeira falha de resolução KSP permanece registrada.
- Domínio revisado (blob 9e3dfbbc1147f500a535a453d4fb888344abc541): 17 verificações locais passaram, incluindo pausa condicionada à permissão.
- Revisão 282d33f: workflows Android 47745299628 e iOS 47745299617 disparados; consultar logs/conclusão. Não substituem gates de hardware. 

## 07/12/2026 — refinamento editorial RT-003 / RNF-007
- Quatro novas pranchas do mantenedor convertidas em tokens, tipografia Inter licenciada, componentes, cartões métricos, gráfico, listas compactas, navegação, estado vazio Controle, subáreas funcionais e ajustes com ícones.
- Campos com rótulos externos, diálogos próprios, confirmação preenchida, switches e seletores consistentes, barra de status/navegação com contraste por tema.
- Sem mudanças em banco, monitoramento ou motor de regras; avisos de dados estimados e consentimentos preservados. Referência local não publicada. CI da revisão e comparação de screenshots em dispositivo ainda necessários para aceite visual.

## Redesign da experiência — V0.2 em desenvolvimento (07/12/2026)
- Minimalismo expressivo, novas paletas claras/escuras, métrica e controle com heróis azuis, calendário, distribuição por classificação, ícone Android, filtros e barras de progresso, modelos de perfil, abas de análises e ajustes compactos.
- Informação técnica em diálogos e submenus sem remover consentimentos ou ocultar a natureza estimada dos dados; cálculo de comparações com janelas observadas equivalentes, uso noturno total, sem números demonstrativos.
- Atualização automática ao retornar e a cada 90s em primeiro plano com autorização; gráficos interativos, animação de indicadores, seletores de duração e feedback tátil. Banco/engine não alterados.
- Testes de cálculo e smoke script adaptados. Build, screenshots e aceite da revisão dependem do CI e do dispositivo; iOS SwiftUI ainda não atualizado. 

## Ciclo UX — produto integrado (07/12/2026)
- Agrupamento de sessões v2: transições internas do mesmo app com intervalo até 1s são aproximadas como uma sessão se não houver troca de app/bloqueio/reset. Entradas de duração nula e desbloqueios duplicados não contam. Frequência histórica anterior omitida em detalhes e CSV, sem apagar dados arquivados; dias em andamento reimportados quando disponíveis. Não equivale a abertura real certificada; medir contra referência no Samsung.
- Onboarding local de nove etapas com retomada, objetivo, guia de permissão, importação, organização explícita, tema, meta opcional, continuidade sem conta e painel.
- Categorias/classificações gerenciadas com lista inicial, seleção, busca, sugestões explícitas, renomeação, mescla, remoção protegida e reordenação; alterações de categoria não apagam histórico. Mescla desativa regras afetadas para revisão; sem cores/ícones personalizados definitivos.
- Filtros de apps, detalhe dividido, central de diagnóstico, assistente de regra em 4 etapas, horários por seletores, associação de regras a perfis e proteção contra reativação inesperada ao desassociar.
- MotionSpec e animações parciais, testes sintéticos e smoke script atualizados. Sem provedor de autenticação ou sincronização; backup segue local e somente de configurações. iOS nativo não atualizado. Gates e CI permanecem obrigatórios.
