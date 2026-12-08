# Revisão de segurança — dezembro de 2026

Esta revisão cobre código e configurações do repositório, manifesto e permissões Android, coleta local, armazenamento e exportação, assinatura e distribuição, histórico Git e dependências resolvidas. Ela não demonstra que o projeto está livre de vulnerabilidades nem identifica a origem de tentativas de acesso a contas externas.

## Mudanças e verificação

- O banco Android passou a usar SQLCipher e chave aleatória protegida pelo Android Keystore. A migração mantém o banco anterior até comparar os dados e validar a cópia e o schema. Testes instrumentados cobrem banco Room, dados em WAL, exportação interrompida, chave incorreta e origem inválida. Quando arquivos antigo e novo coexistem, a comparação é repetida antes de excluir o antigo.
- O backup e a transferência automáticos dos dados privados Android são desabilitados. Exportações CSV continuam sendo arquivos não criptografados escolhidos pelo usuário; células com prefixos de fórmula são neutralizadas.
- A permissão de Internet é removida explicitamente do manifesto final. Serviços exportados exigem as permissões de sistema correspondentes; o serviço de acessibilidade não solicita conteúdo de janela.
- Dependências vulneráveis identificadas nas árvores de build e testes foram atualizadas ou restringidas. Consultas à base OSV das coordenadas resolvidas não retornaram avisos conhecidos na data da revisão. Esse resultado depende das versões, da cobertura da base e do momento da consulta; não cobre vulnerabilidades ainda desconhecidas.
- Gradle Wrapper e distribuição usam hashes fixados; versões das ações são fixadas. A compilação de release exige assinatura e agora depende dos testes instrumentados Android e da validação iOS no CI.
- A varredura Gitleaks do histórico Git não encontrou segredos conforme suas regras. A pesquisa não prova ausência de todas as credenciais possíveis, inclusive fora do repositório.

## Limites e acompanhamento

Os testes Android usam emulador; confirmar migração e intervenções em aparelhos físicos, especialmente após atualização da versão instalada. O build e os testes iOS exigem macOS e são verificados no CI; recursos Apple e permissões reais exigem dispositivo e conta compatíveis. Exportações CSV são responsabilidade do destino escolhido. Não se garante exclusão física dos dados legados em armazenamento flash, nem recuperação do banco se a chave vinculada à instalação for perdida. A verificação integral de checksums de todas as dependências Maven ainda não foi configurada. Repetir varreduras e revisão sempre que dependências, permissões ou distribuição mudarem.
