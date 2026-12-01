# Robô FTC Marechal: programação, testes e autonomia

**Projeto:** robô da equipe Marechal para o desafio FTC BIOBUZZ  
**Versão documentada:** v6, 30/11/2026

## Objetivo

Programar um robô capaz de ser dirigido por dois controles, coletar e lançar bolinhas, usar uma webcam para identificar as tags da colmeia e executar uma sequência autônoma com segurança. O projeto foi desenvolvido em Java para o REV Control Hub, com testes graduais no robô real e ajustes a partir da telemetria da Driver Station.

## O que foi desenvolvido

No TeleOp, um analógico acelera ou dá ré e o outro faz curvas. Há inversão da frente para facilitar a condução quando o robô está voltado para o mecanismo oposto. O segundo controle opera coletor, garra, lançador e alimentação. A velocidade do lançador é ajustada em ticks/s, e o servo que empurra a bola só recebe comando de alimentação depois que o lançador informa estar pronto. A tela mostra velocidade alvo e medida, bateria, câmera, tags e estado dos mecanismos.

A webcam reconhece os grupos AprilTag da aliança escolhida. O cálculo da mira considera a posição aproximada da lente em relação à saída da bola. O TeleOp pode mostrar a correção sem mover o robô. A mira ativa depende de uma opção no Config.

O Auto Passos executa uma lista de comandos `ANDAR`, `GIRAR`, `ATIRAR` e `ESPERAR`, medindo deslocamento e giro com encoders e IMU. O Auto Repetir reproduz uma condução gravada e usa os ticks e o rumo do IMU para acompanhar a trajetória. Nos tiros gravados com a tração parada, tenta alinhar pela AprilTag e retoma o rumo antes de continuar. Os dois modos registram o resultado em relatórios de execução.

## Medições e decisões

Foram salvas três medições de distância, com médias de **1881,8 ticks/m no lado esquerdo** e **1872,7 ticks/m no direito**. Um disparo a **61 pol** foi calibrado em **1250 ticks/s**; outros pontos ainda precisam de testes antes de compor uma curva de recomendação. Também foram registrados relatórios CSV das gravações, aproximadamente a 20 amostras por segundo, para comparar os comandos enviados com ticks, IMU e mecanismos.

## Estado atual e próximos testes

A v6 passou por compilação em Java 8 com interfaces simuladas do SDK FTC. A compilação no Control Hub e a validação física ainda estão pendentes. As cinco variantes do Auto Passos continuam vazias até a medição dos trajetos na arena. Nos ensaios, a equipe vai conferir a orientação do IMU, o sentido dos movimentos e o acerto do lançamento. No Auto Passos, o ensaio compara a distância e o giro de cada passo com o relatório antes de executar a lista. No Auto Repetir, compara o percurso pilotado com a reprodução, incluindo o alinhamento no tiro parado e a retomada do rumo.
