# Mapeamento dos controles Marechal

**Modos:** `Marechal - TeleOp` e `Marechal - Gravar Percurso`. O controle 1 dirige; o controle 2 opera os mecanismos. No modo Gravar, selecione o slot na tela INIT, aperte START e use X para iniciar e salvar.

O rótulo de versão da INIT vem de `MarechalConfig.VERSAO`. A pasta `v7` ainda exibe `Versao: v6`. O [README](README.md#antes-de-dirigir) indica como atualizar o rótulo.

## Controle 1 — tracao e gravacao

| Entrada | TeleOp | Gravar Percurso |
| --- | --- | --- |
| Analogico esquerdo, para frente/tras | Acelera e da re | Mesmo comando, durante a gravacao |
| Analogico direito, para os lados | Vira | Mesmo comando, durante a gravacao |
| LB segurado | Direcao precisa, com potencia reduzida | Mesmo comando, durante a gravacao |
| Y segurado por 0,4 s | Inverte o lado da frente uma vez por pressionamento | Inverte tambem na INIT, antes, durante ou depois da gravacao |
| D-pad cima/baixo | Aumenta/diminui o limite de tracao em 5% por toque | Sem funcao |
| D-pad esquerda/direita | Ajuste fino da mira em +1/-1 grau por toque, partindo de +15 graus (limite de +/-20 graus) | Escolhe o slot de 1 a 10 na INIT |
| X | Na INIT, escolhe alianca azul | Primeiro toque inicia; segundo toque salva no slot selecionado |
| B | Na INIT, escolhe alianca vermelha | Sem funcao |
| A | Sem funcao | Sem funcao |
| RB segurado | Mira por AprilTag com `MIRA_ATIVA = true` no Config da v7 | Sem funcao |

## Controle 2 — lancador e mecanismos

| Entrada | TeleOp | Gravar Percurso |
| --- | --- | --- |
| RT segurado | Liga o lancador no alvo de ticks/s | Mesmo comando, durante a gravacao |
| D-pad cima/baixo | Ajusta o alvo do lancador em +50/-50 ticks/s por toque | Mesmo comando, durante a gravacao |
| LT segurado | Liga o coletor; o `pux` alimenta apenas quando o lancador estiver pronto | Mesmo comando, durante a gravacao |
| LB segurado | Reverte coletor e `pux` | Mesmo comando, durante a gravacao |
| RB segurado | Reverte o lancador com potencia limitada para desatolar; tem prioridade sobre RT e bloqueia o `pux` | **Desativado** |
| A | Retorna a garra para 0,50 | **Desativado** |
| B | Leva a garra a posicao de batida 1,00 | **Desativado** |
| X | Aplica ao alvo do lancador a velocidade recomendada pela webcam, se houver calibracao valida | Sem funcao |
| Y | Sem funcao | Sem funcao |

Ao inverter a frente, o controle 1 tenta vibrar. Quando o lancador fica pronto para alimentar, o controle 2 tenta vibrar. No TeleOp, bateria abaixo de 11,0 V provoca um aviso de vibracao no controle 1 ao entrar nessa faixa; a tensao tambem aparece na telemetria. Os dois controles recebem um aviso de fim de partida aproximadamente um segundo antes dos 120 s de TeleOp. Todas as vibracoes sao opcionais e protegidas contra falha do controle.

No TeleOp, a webcam mostra a celula, o desvio bruto da tag, a distancia, o roll e o desvio corrigido para a saida da bola. Essa leitura e passiva: nao gira o robo. Sem webcam, todos os comandos continuam funcionando.

A tabela de distancia para ticks/s fica em `MarechalConfig.java`. Somente 61 pol -> 1250 ticks/s esta preenchido. Os outros tres pontos marcados `NAO CALIBRADO` sao ignorados. A recomendacao so aparece com alianca escolhida, celula visivel e imagem recente; fora da faixa calibrada aparece `SEM CALIBRACAO`. A velocidade do lancador nunca muda automaticamente por causa da camera.

Enquanto RB do controle 1 estiver pressionado, a mira mantém o mesmo grupo AprilTag da aliança e usa o horário de captura para reconhecer imagens novas. Um quadro pode iniciar um pulso de 35 ms se o desvio corrigido for de até 6°, ou de 80 ms se for maior. Após o pulso, a mira espera 180 ms para estabilizar antes de aceitar outro quadro para giro. Ao alinhar dentro de 2°, fica parada até medir um desvio acima de 4,5° por pelo menos 300 ms. Soltar RB devolve a direção manual. Sem webcam, tag válida ou aliança escolhida, a tração fica parada enquanto RB estiver pressionado.

A telemetria do TeleOp mostra FPS da câmera, grupo selecionado, contagem de imagens com alvo, horário de captura e tempo desde a última imagem com alvo.

O modo Gravar guarda as potencias das rodas, os encoders, o angulo do IMU quando disponivel e os pedidos do lancador, coletor e `pux`. O Auto Repetir tambem le os slots do formato anterior.

## Auto Repetir: checagem na INIT

No controle 1, D-pad esquerda/direita seleciona o slot. Os slots 1 a 6 exibem a largada e definem a alianca automaticamente; consulte [SLOTS.md](SLOTS.md). Nos slots livres 7 a 10, X escolhe azul e B escolhe vermelho. A tela mostra a alianca, a webcam, os nomes dos grupos AprilTag vistos, a tensao da bateria e os avisos. Sem escolha de alianca em um slot livre, o percurso ainda roda, mas a mira automatica fica desativada. A webcam ausente ou com falha tambem nao bloqueia o percurso.

Posicione o robo no mesmo ponto e orientacao da gravacao. A tela indica a referencia dos encoders e do IMU. A webcam alinha nos tiros gravados com a tracao parada. O replay preserva o movimento registrado nos demais tiros. O prazo de 30 s comeca no START e inclui as pausas.

## Calibrar Ticks

No modo `Marechal - Calibrar Ticks`, somente o controle 1 e usado. RB alterna entre DISTANCIA e GIRO; A zera os encoders e o IMU. Segurar X move o robo devagar apenas enquanto o botao estiver pressionado: reto na primeira pagina e girando a esquerda na segunda. Na pagina DISTANCIA, ajuste os centimetros medidos com a fita pelo D-pad (cima/baixo: +/-1; direita/esquerda: +/-10), comecando em 100 cm. Y registra a medicao, LB descarta a ultima e B segurado por 1 segundo salva a media da pagina. O arquivo `marechal_calibracao_tracao_v1.properties` e separado das gravacoes de percurso. Joysticks ficam desativados neste modo.

Resultados anotados a partir dos testes: [CALIBRACAO.md](CALIBRACAO.md).

## Testar Percurso e Auto Passos

| Entrada do controle 1 | Testar Percurso | Auto Passos |
| --- | --- | --- |
| D-pad esquerda/direita na INIT | Escolhe variante 1 a 5 | Escolhe variante 1 a 5 |
| D-pad cima/baixo | Escolhe o passo isolado | Sem funcao |
| X na INIT | Escolhe alianca azul | Escolhe alianca azul |
| B na INIT | Escolhe alianca vermelha | Escolhe alianca vermelha |
| RT segurado depois de START | Executa a lista; soltar interrompe | Sem funcao: a lista valida inicia sozinha |
| X segurado depois de START | Executa somente o passo escolhido; soltar interrompe | Sem funcao |
| Analogico esquerdo / direito fora dos testes | Reposiciona o robo: frente/re / curva | Sem funcao |

Na INIT, os dois modos mostram estado da câmera, tags vistas e compensação de mira. O `Marechal - Auto Passos` mostra `PERCURSO AUSENTE/CORROMPIDO` e fica parado se a variante estiver vazia ou inválida. A estimativa na tela é comparada com 30 s e o executor tem limite de 28 s. As variantes 1 a 3 estão vazias e as variantes 4 e 5 são de ensaio. [MarechalPercursos.java](MarechalPercursos.java)

