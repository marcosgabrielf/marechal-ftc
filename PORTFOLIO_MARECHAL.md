# Robô FTC Marechal: programação, testes e autonomia

**Projeto:** robô da equipe Marechal para o desafio FTC BIOBUZZ  
**Versão documentada:** v7, 01/12/2026

## Objetivo

Programar um robô capaz de ser dirigido por dois controles, coletar e lançar bolinhas, usar uma webcam para identificar as tags da colmeia e executar uma sequência autônoma com segurança. O projeto foi desenvolvido em Java para o REV Control Hub, com testes graduais no robô real, calibração salva no controlador e ajustes a partir da telemetria da Driver Station.

## O que foi desenvolvido na v7

No **TeleOp**, o analógico esquerdo acelera ou dá ré e o direito faz curvas, com mistura linear/cúbica, rampa de aceleração/desaceleração, modo preciso e inversão da frente ao segurar `Y` por 0,4 s. O segundo controle opera coletor, garra (`0,50` retorno / `1,00` batida), lançador em ticks/s e alimentação pelo servo `pux`, travada até o lançador atingir prontidão com histerese. A telemetria exibe tensão da bateria (com aviso de vibração abaixo de 11,0 V), fim de partida, câmera, FPS, timestamp de captura, tags e estado dos mecanismos.

A **mira por AprilTag** agora fica ativa por padrão no TeleOp (`MIRA_ATIVA = true` ao segurar `RB` do controle 1) e compartilha com os autônomos a compensação calibrada de **+15°** (`MIRA_COMPENSACAO_PADRAO_GRAUS`). Tanto o TeleOp quanto `MarechalMira` usam `frameAcquisitionNanoTime` para detectar quadros novos (ignorando a primeira detecção anterior ao acionamento), travam o grupo da aliança durante a manobra e aplicam pulsos curtos de giro (`0,27–0,32`, de 35 ms ou 80 ms, com pausa de 180 ms), além de histerese de reabertura no TeleOp.

No **Auto Passos**, `MarechalExecutorPassos` executa listas de `ANDAR`, `GIRAR`, `ATIRAR` e `ESPERAR` com encoders, IMU, limite de 28 s no executor e prazo de 30 s no autônomo. Na v7, o piso de potência da marcha lenta e do giro subiu para `0,27`, a reta ganhou `3,5 s` de margem no timeout, e `ATIRAR` mede o tempo **efetivo** de alimentação (pausando coletor e `pux` se o lançador perder velocidade, com até 3 s para recuperar). As variantes 1 a 3 continuam vazias para trajetos de partida; as variantes 4 e 5 trazem ensaios isolados de mira/tiro e tração.

No **Auto Repetir**, `MarechalSlots` identifica as largadas e seleciona automaticamente a aliança nos slots 1 a 6 (1–3 Azul, 4–6 Vermelho; 7–10 livres). O executor acompanha encoders e IMU, alinha pela tag nos tiros parados, retoma o rumo após o tiro e adiciona **+1,0 s** de alimentação efetiva no primeiro tiro do slot 2 (Azul F1). Os relatórios de gravação e execução passaram a registrar o nome da largada, e `marechal_saves.py` automatiza backup, verificação SHA-256/MD5 e restauração dos slots e da calibração via ADB.

## Medições, calibração e backups registrados

- **Tração (`marechal_calibracao_tracao_v1.properties`):** 3 medições salvas em 30/11/2026 com médias de **1881,8 ticks/m (esquerdo)**, **1872,7 ticks/m (direito)**, média geral **1877,3 ticks/m** e variação de **1,25%** entre medições (`medicoesGrau = 0`, giro ainda não calibrado).
- **Lançador e mira:** 1 ponto calibrado na tabela em **61 pol → 1250 ticks/s** (demais linhas em `NAO CALIBRADO`), compensação de mira padrão em **+15°** e potência mínima de piso em **0,27**.
- **Percursos salvos no Control Hub (`backups/percursos_20261201_161744/`):** backup verificado em 01/12/2026 contendo a calibração de tração, **6 slots no formato v3 com IMU** (slots 1 a 6, entre 21,96 s e 25,00 s), **1 slot no formato v2** (slot 10, 25,00 s) e 1 arquivo legado (`v1.bin`).

## Estado atual e próximos passos

A base da v6 foi compilada em Java 8 com interfaces simuladas do SDK FTC, e os dados atuais do Control Hub foram copiados e verificados no backup local da v7. As alterações específicas da v7 foram conferidas no código-fonte, porém **ainda não passaram por compilação e validação física conjunta no Control Hub** — inclusive `MarechalConfig.VERSAO` ainda exibe `"v6"` na tela INIT até ser atualizado para `"v7"` e recompilado. Os próximos ensaios devem confirmar a mira pulsada com +15°, testar as variantes 4 e 5 no `Testar Percurso`, validar o tiro extra do slot 2 no `Auto Repetir` e preencher as variantes 1 a 3 e mais pontos de distância do lançador na arena.
