# Gravações do Auto Repetir

| Slot | Aliança | Posição inicial | Orientação / observação |
| --- | --- | --- | --- |
| 1 | Azul | D1 | Alinhado com a cesta |
| 2 | Azul | F1 | Encostado no lado da equipe (+1,0 s extra no 1º tiro) |
| 3 | Azul | D6 | Alinhado com a cesta |
| 4 | Vermelha | C6 | Alinhado com a cesta |
| 5 | Vermelha | C1 | Alinhado com a cesta |
| 6 | Vermelha | A6 | Encostado no lado da equipe |
| 7–10 | Livre (`X`/`B`) | Largada não definida | Escolha manual de aliança na INIT |

No `Marechal - Auto Repetir`, selecione o slot com `D-pad esquerda/direita`. A INIT mostra a posição de largada e seleciona a aliança automaticamente para os slots 1 a 6. `X` (azul) e `B` (vermelho) só escolhem aliança nos slots livres 7 a 10. Posicione o robô na mesma posição e orientação em que o percurso foi gravado.

O `Marechal - Gravar Percurso` também mostra o nome da largada e o inclui no resumo `_trechos.txt`. Gravar de novo no mesmo slot substitui o trajeto, mas mantém o nome fixo da tabela em [MarechalSlots.java](MarechalSlots.java). Os arquivos `.bin` não foram renomeados: assim, as gravações atuais continuam compatíveis.

Na repetição do **slot 2**, o primeiro tiro recebe **1,0 s** adicional de alimentação efetiva (`REPETIR_SLOT_2_ALIMENTACAO_EXTRA_S`). O robô pausa o relógio da trajetória nesse tempo extra, mantém os motores de tração parados e o lançador ativo, e só aciona o `pux` quando o lançador está pronto. A espera adicional tem limite próprio de 3,0 s (`REPETIR_LIMITE_ESPERA_TIRO_S`): se não recuperar velocidade nesse prazo (ou ocorrer falha de encoder), o tiro registra `VELOCIDADE INSUFICIENTE NO EXTRA` e a trajetória segue adiante. Os demais slots e os arquivos gravados não mudam.

## Backup e restauração dos saves

O backup local verificado em `backups/percursos_20261201_161744/` (e `backups/percursos_20261201_161744.zip`, copiado em 01/12/2026 de `192.168.43.1:5555`) contém `marechal_calibracao_tracao_v1.properties`, os slots **1 a 6 no formato v3** (21,96 s a 25,00 s), o **slot 10 no formato v2** (25,00 s) e o arquivo legado `marechal_trajeto_gravado_v1.bin`. Antes de regravar um slot no Control Hub, use [marechal_saves.py](marechal_saves.py):

```powershell
python marechal_saves.py backup
python marechal_saves.py verify backups/percursos_20261201_161744
python marechal_saves.py restore backups/percursos_20261201_161744 --slot 2
```

A restauração exige o OpMode parado na Driver Station, cria um novo backup automático antes de gravar no Hub, pede confirmação digitando `RESTAURAR` e confere o hash SHA-256 após a cópia.
