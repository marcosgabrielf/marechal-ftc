# Mapeamento dos controles Marechal

**Modos:** `Marechal - TeleOp` e `Marechal - Gravar Percurso`. O controle 1 dirige; o controle 2 opera os mecanismos. No modo Gravar, selecione o slot na tela INIT, aperte START e use X para iniciar e salvar.

Todas as telas INIT mostram a constante `VERSAO` de `MarechalConfig.java`. A versao desta copia e `v5-final`.

## Controle 1 — tracao e gravacao

| Entrada | TeleOp | Gravar Percurso |
| --- | --- | --- |
| Analogico esquerdo, para frente/tras | Acelera e da re | Mesmo comando, durante a gravacao |
| Analogico direito, para os lados | Vira | Mesmo comando, durante a gravacao |
| LB segurado | Direcao precisa, com potencia reduzida | Mesmo comando, durante a gravacao |
| Y segurado por 0,4 s | Inverte o lado da frente uma vez por pressionamento | Inverte tambem na INIT, antes, durante ou depois da gravacao |
| D-pad cima/baixo | Aumenta/diminui o limite de tracao em 5% por toque | Sem funcao |
| D-pad esquerda/direita | Ajuste fino da mira passiva em +1/-1 grau por toque (limite de +/-20 graus) | Escolhe o slot de 1 a 10 na INIT |
| X | Na INIT, escolhe alianca azul | Primeiro toque inicia; segundo toque salva no slot selecionado |
| B | Na INIT, escolhe alianca vermelha | Sem funcao |
| A | Sem funcao | Sem funcao |
| RB segurado | Mira ativa somente se `MIRA_ATIVA = true` no Config; desligada por padrao | Sem funcao |

## Controle 2 — lancador e mecanismos

| Entrada | TeleOp | Gravar Percurso |
| --- | --- | --- |
| RT segurado | Liga o lancador no alvo de ticks/s | Mesmo comando, durante a gravacao |
| D-pad cima/baixo | Ajusta o alvo do lancador em +50/-50 ticks/s por toque | Mesmo comando, durante a gravacao |
| LT segurado | Liga o coletor; o `pux` alimenta apenas quando o lancador estiver pronto | Mesmo comando, durante a gravacao |
| LB segurado | Reverte coletor e `pux` | Mesmo comando, durante a gravacao |
| RB segurado | Reverte o lancador com potencia limitada para desatolar; tem prioridade sobre RT e bloqueia o `pux` | **Desativado** |
| A | Retorna a garra para 0,50 | **Desativado** |
| B | Leva a garra a posicao de batida 0,54 | **Desativado** |
| X | Aplica ao alvo do lancador a velocidade recomendada pela webcam, se houver calibracao valida | Sem funcao |
| Y | Sem funcao | Sem funcao |

Ao inverter a frente, o controle 1 tenta vibrar. Quando o lancador fica pronto para alimentar, o controle 2 tenta vibrar. No TeleOp, bateria abaixo de 11,0 V provoca um aviso de vibracao no controle 1 ao entrar nessa faixa; a tensao tambem aparece na telemetria. Os dois controles recebem um aviso de fim de partida aproximadamente um segundo antes dos 120 s de TeleOp. Todas as vibracoes sao opcionais e protegidas contra falha do controle.

No TeleOp, a webcam mostra a celula, o desvio bruto da tag, a distancia, o roll e o desvio corrigido para a saida da bola. Essa leitura e passiva: nao gira o robo. Sem webcam, todos os comandos continuam funcionando.

A tabela de distancia para ticks/s fica em `MarechalConfig.java`. Somente 61 pol -> 1250 ticks/s esta preenchido. Os outros tres pontos marcados `NAO CALIBRADO` sao ignorados. A recomendacao so aparece com alianca escolhida, celula visivel e imagem recente; fora da faixa calibrada aparece `SEM CALIBRACAO`. A velocidade do lancador nunca muda automaticamente por causa da camera.

`MIRA_ATIVA` fica desligada por padrao. Com ela desligada, RB do controle 1 nao altera a tracao e a tela avisa. Com ela ligada, a mira gira somente enquanto RB estiver pressionado, usando o desvio corrigido e apenas uma vez por imagem nova. Soltar RB devolve a direcao manual.

O modo Gravar guarda as potencias das rodas, os encoders e os pedidos do lancador, coletor e `pux`. O formato dos arquivos de gravacao permanece o mesmo.

## Auto Repetir: checagem na INIT

No controle 1, X escolhe azul, B escolhe vermelho e D-pad esquerda/direita seleciona o slot. A tela mostra a alianca, a webcam, os nomes dos grupos AprilTag vistos, a tensao da bateria e os avisos. Sem escolha de alianca, o percurso ainda roda, mas a mira automatica fica desativada. A webcam ausente ou com falha tambem nao bloqueia o percurso.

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

O modo `Marechal - Auto Passos` mostra `PERCURSO AUSENTE/CORROMPIDO` na INIT e fica parado se a variante estiver vazia ou invalida. A estimativa conservadora de tempo aparece contra 30 s; o aviso fica em destaque se ultrapassar o limite. A lista fica em [MarechalPercursos.java](MarechalPercursos.java), atualmente com as cinco variantes vazias. O antigo `Marechal - Auto Repetir` continua como plano B.

## Modos isolados

No `Marechal - Teste IMU`, o controle 1 usa X para zerar o angulo; girar o robo a esquerda deve mostrar positivo. No `Marechal - Teste Garra`, o controle 2 usa A/B para diminuir/aumentar a posicao em 0,02 e X para voltar a 0,50. `Marechal - Auto Base` permanece parado; `Marechal - Auto Mira (teste)` gira para a tag selecionada apos START, sem andar ou disparar.
