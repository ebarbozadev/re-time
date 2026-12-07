# Revisão visual RT-003

Referência: quatro pranchas enviadas pelo mantenedor em 07/12/2026; mantidas fora do repositório público. As amostras de cor foram medidas em regiões da interface e convertidas nos tokens documentados no design system. Não copiar moldura do aparelho, números demonstrativos, horário ou estados de permissão das imagens. O sistema desenha status bar/cutout.

## Matriz de comparação
| Área | Critério |
|---|---|
| Hoje | Cartão lavanda suave com métrica grande, título, ícone informativo, gráfico de três linhas, indicadores com ícones, lista agrupada |
| Apps | Busca com lupa, chips, ícone/linha de app, chevron, divisores |
| Controle | Hero de escudo, CTA, cartões funcionais de perfis/regras/histórico; estados reais |
| Análises | Seletor de período, calendário, cartão métrico, gráfico, comparação, mapa e linha do tempo |
| Ajustes | Ícones semânticos, toggles, permissões, aparência, painel, dados e privacidade |
| Modais | Campos com rótulos externos, cantos 18dp, confirmação preenchida se válida, cancelar e voltar |
| Global | Inter, fundo frio, azul, área de toque, hierarquia, barra nativa com contraste, seleção inferior |

## Evidência automática
O workflow Visual smoke Android usa um emulador descartável, API 35, viewport 1080x2340 com densidade 420 (aprox. 411dp), dados reais do próprio emulador e nenhum dado do mantenedor. Captura as cinco áreas e dois modais, mais as seções de ajustes. PNGs efêmeros em Actions (sete dias), nunca commitados. A execução do workflow não significa comparação pixel a pixel; inspecionar capturas, contrastes, clipping, texto e estados. Emulador sem terceiros não prova bloqueios. Testar também fonte ampliada, tema escuro, teclado, rotação e Samsung real.
