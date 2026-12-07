# Governança

Repositório público: trate todo commit, issue e PR como divulgação pública. Nenhuma licença aberta foi definida.

## Versionar
Código próprio, testes sintéticos, Gradle Wrapper (scripts/JAR/properties), catálogo de versões, manifests e entitlements sem segredos, schemas Room e migrações, documentação revisada, ADRs, scripts e ativos autorizados. Fixar versões; não publicar builds como código.

## Nunca versionar
Senhas, tokens, credenciais, chaves privadas, certificados de assinatura, provisioning profiles, arquivos locais SDK/IDE, dados reais de uso, backups, bancos, logs sensíveis, screenshots pessoais, dumps, APK/AAB/IPA, caches. Referência visual aprovada permanece local até revisão de direitos. Usar dados sintéticos em testes/previews.

## Fluxo
Por decisão explícita do mantenedor, desenvolver e publicar diretamente na branch main, sem criar branches ou PRs por padrão. Commits convencionais com RT-xxx quando pertinente, pequenos e rastreáveis. Revisar diff, testes e segredos antes de cada commit. Não force-push main. A publicação não equivale a validação técnica; registrar testes pendentes e não liberar versões sem os gates. Registrar evidências e limitações. Alterações de escopo exigem decisão. Não introduzir licença, telemetria, backend ou dependências de alto risco sem aprovação.

## Configuração administrativa recomendada (não aplicada)
Proteger main contra exclusão/force push; avaliar checks compatíveis com commits diretos quando CI existir; habilitar secret scanning/push protection se disponíveis. Não exigir revisão externa sem alternativa para mantenedor individual. GitHub Secrets para CI futuro, acesso mínimo. Considerar repositório privado antes de divulgar código comercial.

## Incidente
Revogar/rotacionar imediatamente um segredo vazado, avaliar exposição e coordenar remoção do histórico e caches. .gitignore não protege arquivos já rastreados.
