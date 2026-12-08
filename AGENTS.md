# AGENTS.md — Re:Time

Leia README, GOVERNANCE, decisões e requisitos, matriz de capacidades, roadmap e backlog. O pacote original ReTime_Especificacao_v1.0.zip é a referência integral; estes documentos versionados são consolidações operacionais. Se disponível, consulte a imagem local docs/design/references/approved-interface.png. Não publique a imagem. Não altere escopo por conta própria.

Identifique RT-xxx, RF/RNF e DEC; inspecione ambiente e diff; faça plano; implemente mudança mínima; execute comandos disponíveis; registre resultado real e bloqueios. Atualize backlog/changelog. Não marque versão concluída sem gates. Não invente builds, testes, dados, permissões ou aprovação.

Stack KMP/Compose, Room/SQLite, DataStore, coroutines/Flow, adaptadores nativos. Núcleo sem APIs de plataforma, relógio injetável, estado observável. Use APIs públicas, consentimento, saída segura e funções essenciais. Não impedir desinstalação ou revogação. Não contornar sandbox iOS. Não coletar conteúdo de notificação. Sem backend, anúncios, telemetria, conta obrigatória, gamificação, controle parental ou desktop no MVP. Sugestões não modificam regras sem autorização. Trate indisponível/estimado/parcial separadamente de zero. Fakes só em testes/previews. Preserve a direção atual de minimalismo expressivo aprovada pelo mantenedor, conforme docs/design/DESIGN_SYSTEM.md, e acessibilidade.

Definition of done: critérios, teste aplicável, build real quando possível, estados de permissão/erro/ausência, privacidade, rastreabilidade. Registre impedimentos e proponha decisão quando necessária. Não começar V0.2 sem revisão dos gates V0.1.

## Fluxo Git aprovado pelo mantenedor
Trabalhar diretamente em main. Não criar branch ou PR sem solicitação explícita. Antes de publicar, conferir a cabeça atual, revisar o diff e evitar sobrescrever alterações de terceiros. Manter commits pequenos, rastreáveis e sem force-push; registrar testes e bloqueios. A regra de gates da V0.1 permanece.
