# V0.8 — preparação comercial (rascunho, não distribuição)

## Situação
Conta permanece opcional por decisão aprovada. Não há provedor de autenticação, backend, sincronização, anúncios, monetização, telemetria ou submissão às lojas. Backup local RTB1 de configurações e CSV são implementação inicial, sem backup do histórico nem sincronização. IDs com.ebarbozadev.retime.dev, nome, ícone final, idioma, versão, retenção, suporte e contato são provisórios. Não fechar P-01/P-02/P-03/P-13/P-17/P-18 sem decisão/evidência.

## Checklist pré-beta Android
- [ ] Confirmar nome/marca, ID definitivo, SDK/versão e requisitos de conta/track vigentes.
- [ ] Testar Samsung real, permissões, privacidade, acessibilidade, bateria, restauração e exclusão; sem falha crítica.
- [ ] Revisar política AccessibilityService: Re:Time não é ferramenta destinada a deficiência; flag false. Explicar uso determinístico voluntário, dados de pacote/horário e destino local. Consentimento destacado antes do acesso, opção de recusa e revogação. Validar elegibilidade, formulário, descrição de loja e vídeo real. Não prometer aprovação.
- [ ] Revisar permissões do manifest mesclado, dependências, dados coletados/compartilhados, formulário Data Safety, classificação etária e política pública com contato válido.
- [ ] Gerar AAB release depois de definir ID e keystore local/segredo protegido; nunca commitá-los. Testar assinatura, instalação e atualização do pacote. Escolher track de teste, não publicar automaticamente.

## Checklist pré-beta iOS
- [ ] Mac/Xcode e iPhone real, Apple Developer Team e App IDs definitivos.
- [ ] App Group para configuração host/monitor; não incluir report no grupo.
- [ ] Solicitar entitlement Family Controls de distribuição para app e quatro extensões; conferir aprovação e perfis assinados.
- [ ] Validar Screen Time real, revogação, selection tokens, relatório isolado, threshold e shield. Não equiparar pickups a desbloqueios nem exportar dados protegidos.
- [ ] App Privacy, política pública, SDKs/manifest de privacidade, screenshots, classificação e requisitos de conta.
- [ ] Archive/assinatura e TestFlight apenas com titular e aprovação.

## Texto base de política de privacidade (não publicável até completar dados do responsável)
Re:Time é um aplicativo de monitoramento e autocontrole voluntário. O funcionamento local não exige conta. Com permissões escolhidas, o app observa identificadores de aplicativos, intervalos de uso e eventos disponibilizados pelo sistema, além da contagem de notificações sem ler conteúdo. O serviço de intervenção Android usa mudanças do aplicativo ativo, regras configuradas por você e consentimento específico; não acessa o conteúdo da janela. Configurações e observações são guardadas localmente; o Re:Time não opera um servidor de coleta nesta revisão. No iOS, os relatórios de uso são exibidos na extensão autorizada e não exportados. Você pode desativar permissões, desligar a atualização periódica, excluir histórico local e exportar dados por sua iniciativa. A exclusão do app não elimina os dados nativos do sistema ou arquivos que você tenha exportado. O CSV não é criptografado. O backup de configurações criptografado requer senha e não inclui o histórico. Arquivos escolhidos pelo usuário podem ser armazenados por provedores externos sob as respectivas políticas. Não há promessa de proteção contra acesso a dispositivo desbloqueado/comprometido. Finalizar identidade e contato do responsável, bases/finalidades, direitos/solicitações e prazos de retenção, conforme legislação aplicável; revisar com orientação adequada.

## Decisão pendente de conta/backup
Comparar provedor de login, backend e custos, escopos mínimos, dados sincronizáveis, criptografia/chaves, exclusão de conta, revogação, migração, conflitos e restore. Login só após adesão voluntária; manter todos os recursos locais. Não sincronizar Screen Time protegido nem iniciar conta/backend sem decisão.

## Referências oficiais consultadas em 07/12/2026
- Google Play — AccessibilityService: https://support.google.com/googleplay/android-developer/answer/10964491?hl=pt-BR
- Google Play — permissões sensíveis: https://support.google.com/googleplay/android-developer/answer/16558241?hl=pt-BR
- Apple — Family Controls: https://developer.apple.com/documentation/familycontrols/requesting-the-family-controls-entitlement
- Apple — App Privacy: https://developer.apple.com/app-store/app-privacy-details/
- Android — WorkManager: https://developer.android.com/jetpack/androidx/releases/work
Rever as regras no momento da submissão; esta preparação não garante aprovação nem constitui parecer jurídico.
