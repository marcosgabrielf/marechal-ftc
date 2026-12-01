# Robô FTC Marechal: programação, testes e autonomia

**Projeto:** robô da equipe Marechal para o desafio FTC BIOBUZZ  
**Versão documentada:** v5-final, 30/11/2026

## Objetivo

Programar um robô capaz de ser dirigido por dois controles, coletar e lançar bolinhas, usar uma webcam para identificar as tags da colmeia e executar uma sequência autônoma com segurança. O projeto foi desenvolvido em Java para o REV Control Hub, com testes graduais no robô real e ajustes a partir da telemetria da Driver Station.

## O que foi desenvolvido

No TeleOp, um analógico acelera ou dá ré e o outro faz curvas. Há inversão da frente para facilitar a condução quando o robô está voltado para o mecanismo oposto. O segundo controle opera coletor, garra, lançador e alimentação. A velocidade do lançador é ajustada em ticks/s, e o servo que empurra a bola só recebe comando de alimentação depois que o lançador informa estar pronto. A tela mostra velocidade alvo e medida, bateria, câmera, tags e estado dos mecanismos.

A webcam reconhece os grupos AprilTag da aliança escolhida. O cálculo da mira considera a posição aproximada da lente em relação à saída da bola. O TeleOp pode mostrar a correção sem mover o robô; a mira ativa depende de uma opção no Config. Para o autônomo, criamos dois caminhos: gravar e repetir uma condução real, ou escrever uma lista simples de passos ANDAR, GIRAR, ATIRAR e ESPERAR. O executor mede encoders e IMU, aplica rampas, respeita tempos limite e interrompe o movimento se detectar roda parada ou erro persistente. Cada execução gera um relatório com planejado, medido, erro e motivo de parada.

## Medições e decisões

Foram salvas três medições de distância, com médias de **1881,8 ticks/m no lado esquerdo** e **1872,7 ticks/m no direito**. Um disparo a **61 pol** foi calibrado em **1250 ticks/s**; outros pontos ainda precisam de testes antes de compor uma curva de recomendação. Também foram registrados relatórios CSV das gravações, aproximadamente a 20 amostras por segundo, para comparar os comandos enviados com ticks, IMU e mecanismos.

## Estado atual e próximos testes

O código v5-final foi compilado no Control Hub. As cinco variantes do autônomo por passos continuam vazias de propósito: falta medir os trajetos reais na arena. A orientação do IMU, o sentido de cada movimento e o acerto do lançamento precisam ser confirmados em ensaios curtos. O próximo passo é preencher uma variante, testar cada passo isoladamente, comparar o relatório com a fita e a orientação observada e só então executar a lista completa. A repetição de percurso gravado permanece disponível como plano B.
