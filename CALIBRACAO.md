# Calibracao da tracao Marechal

Registro consolidado a partir da foto da Driver Station (30/11/2026) e do arquivo `marechal_calibracao_tracao_v1.properties` recuperado do Control Hub no backup `backups/percursos_20261201_161744/` (01/12/2026, gravado em `30/11/2026 16:40:27 GMT-04:00`).

## Distancia — salva no Control Hub

| Medida | Valor |
| --- | ---: |
| Medicoes salvas | 3 |
| Motor esquerdo | 1881,83 ticks/m (`1881.8333333333333`) |
| Motor direito | 1872,67 ticks/m (`1872.6666666666667`) |
| Media | 1877,25 ticks/m |
| Diferenca E - D | 9,17 ticks/m (aprox. 0,49% da media) |
| Variacao entre medicoes (`variacaoMetroPct`) | 1,25% (`1.2548949804200782`, abaixo do limite de aviso de 3,0%) |

O arquivo `.properties` armazena apenas o resumo consolidado acima (`medicoesMetro=3` e `variacaoMetroPct`); as tres medicoes individuais e a distancia exata medida na fita em cada uma nao ficam gravadas no arquivo. Na foto da Driver Station, o campo `Fita: distancia digitada` estava em `100 cm`.

## Giro

No arquivo salvo no Control Hub (`medicoesGrau=0`), `grauEsquerdo=NaN`, `grauDireito=NaN` e `variacaoGrauPct=0.0`: a calibracao de ticks/grau ainda nao foi registrada.

## Uso no codigo

O modo `Marechal - Calibrar Ticks` salva a calibracao em `marechal_calibracao_tracao_v1.properties`, separado dos percursos. O `Auto Passos` usa esses valores para medir distancia em `ANDAR` e verificar o giro em `GIRAR` (quando `medicoesGrau > 0`). O `Auto Repetir` usa os ticks por metro para verificar se o erro de roda excede a tolerancia em centimetros (`REPETIR_ERRO_RODA_CM = 15,0`).

Para fazer uma nova medicao de distancia ou giro: `A` zera encoders e IMU, `X` segurado move o robo, `D-pad` ajusta a distancia real em centimetros (na pagina `DISTANCIA`), `RB` alterna entre `DISTANCIA` e `GIRO`, `Y` registra a medicao, `LB` descarta a ultima e `B` segurado por 1 s salva a media. Para fazer copia de seguranca do arquivo de calibracao no PC, use `python marechal_saves.py backup`.
