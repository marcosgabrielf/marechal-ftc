# Calibracao da tracao Marechal

Registro feito em 30/11/2026 a partir da foto da Driver Station enviada na conversa.

## Distancia — salva

| Medida | Valor |
| --- | ---: |
| Medicoes salvas | 3 |
| Motor esquerdo | 1881.8 ticks/m |
| Motor direito | 1872.7 ticks/m |
| Media | 1877.3 ticks/m |
| Diferenca E - D | 9.1 ticks/m (aprox. 0.49% da media) |

Os valores acima sao os que aparecem em `Salvo E / D / media` na foto. As tres medicoes individuais e a variacao entre elas nao estao visiveis, portanto nao foram reconstruidas. `Fita: distancia digitada: 100 cm` e o valor selecionado no momento da foto; isso nao confirma a distancia usada em cada uma das tres medicoes.

## Giro

Ainda sem valor de ticks/grau informado nesta conversa.

## Uso no codigo

O modo `Marechal - Calibrar Ticks` salva a calibracao em `marechal_calibracao_tracao_v1.properties`, separado dos percursos. O Auto Passos usa esses valores para medir distancia e verificar o giro. O Auto Repetir usa os ticks por metro para verificar se o erro de roda excede a tolerancia em centimetros. Para repetir uma medicao: A zera, X segurado move, D-pad ajusta a distancia real, Y registra; B segurado por 1 s salva a media.
