# Privacidade

Uso individual, consentido, offline e local-first. Coletar somente dados autorizados necessários; não coletar conteúdo de mensagem, remetente, texto de notificação, capturas, navegação privada ou dados de terceiros. Não vender dados, anúncios, telemetria ou conta obrigatória no MVP. Permissões separadas e revogáveis. Diferenciar lacunas e zero. Não extrair relatório sensível iOS da extensão; sem rede/IPC/arquivos para contornar sandbox. Excluir histórico por período/completo, derivados coerentes. Backup opcional futuro somente dados permitidos, consentimento, criptografia e restauração. Não publicar dados reais no GitHub. Antes das lojas: revisar LGPD e obrigações pertinentes, política pública, Data safety/App Privacy, permissões, SDKs e entitlement; não é parecer jurídico nem política pública definitiva.

## Implementação observável — revisão de desenvolvimento
| Dado | Origem/finalidade | Destino |
|---|---|---|
| Identificador/nome de app, sessão, duração, abertura, dia/fuso, aproximação de desbloqueio | Acesso ao uso autorizado; dashboard/controle | Room privado do app |
| Identificador de app, instante, hash para deduplicação da notificação | Listener autorizado; contagem | Room privado, sem conteúdo, remetente ou texto |
| Regra, perfil, meta, categoria, classificação, preferências e evento de intervenção | Configuração e ação voluntária | Room privado |
| Tokens opacos/seleção/limite iOS | Family Controls individual | App Group host/monitor autorizado; relatório não compartilhado |
| Dados de DeviceActivityReport | API do sistema | Renderização dentro da extensão, sem exportar para host/servidor |

A coleta de uso em segundo plano é opção explícita; o worker checa autorização e opção antes de importar. Desligar atualização em segundo plano não apaga histórico nem desativa outras permissões. Revogar permissões no sistema. Consentimento de intervenção separado, revogável; serviço com `isAccessibilityTool=false` e sem acesso ao conteúdo das janelas. Sem telemetria/anúncios/servidor/conta nesta revisão.

Excluir histórico remove registros locais e impede importar janela anterior; não elimina dados do Tempo de Uso/Bem-estar Digital do SO nem arquivos exportados pelo usuário. Retenção indefinida local até exclusão, janela de tela de 90 dias; política de intervalos/limpeza automática pendente. Android desativa backup automático e transferência dos arquivos privados do app. O banco Android usa SQLCipher, com chave aleatória protegida pelo Android Keystore; a chave é específica da instalação e não é recuperável após sua perda ou desinstalação. Durante a atualização, o banco anterior é copiado e conferido antes de ser removido; não há garantia de apagamento físico seguro na memória flash. CSV exportado mediante escolha explícita não é criptografado e pode conter dados sensíveis; o usuário controla o destino. Backup RTB1 de configurações usa PBKDF2-HMAC-SHA256 (310.000 iterações, salt aleatório) e AES-256-GCM com nonce aleatório; não contém histórico/conta, restauração desativa regras e perfis. A senha não é recuperável. Validar corrupção, senha errada e restauração em dispositivo antes de distribuição. Não publicar arquivos de usuário em GitHub.

Este é um inventário técnico, não uma política pública definitiva. Veja [preparação comercial](../planning/COMMERCIAL_READINESS.md).
