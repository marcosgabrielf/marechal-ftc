# Robô FTC Marechal — v6

Código Java para o Control Hub REV, com direção teleoperada, lançador controlado por encoder, mira por AprilTag e calibração de tração. A equipe tem dois modos autônomos: **Auto Passos**, com uma lista editável, e **Auto Repetir**, com um percurso gravado ao pilotar. A versão aparece na tela INIT de todos os modos.

## Arquivos principais

| Arquivo | Função |
| --- | --- |
| `MarechalConfig.java` | Nomes de hardware, sentidos, potências, limites, mira, versão e parâmetros de segurança. |
| `MarechalTeleOp.java`, `MarechalComandos.java`, `MarechalTracao.java` | Direção e mecanismos no TeleOp. |
| `MarechalLancador.java`, `MarechalVibracao.java` | Velocidade do lançador, autorização do alimentador e avisos dos controles. |
| `MarechalTags.java`, `MarechalRecomendacao.java` | Filtro das tags e recomendação de ticks/s pela distância. |
| `MarechalGravarPercurso.java`, `MarechalGravacao.java`, `MarechalRelatorio.java` | Gravação binária e relatórios CSV/texto. |
| `MarechalAutoRepetir.java`, `MarechalExecutorRepetir.java`, `MarechalTracaoRepetir.java` | Seleção do slot, execução da gravação e correção de tração. |
| `MarechalImu.java`, `MarechalMira.java` | Ângulo relativo para gravação e repetição, e alinhamento por AprilTag nos autônomos. |
| `MarechalPercursos.java`, `MarechalExecutorPassos.java`, `MarechalAutoPassos.java` | Variantes editáveis, executor seguro e autônomo por passos. |
| `MarechalTestarPercurso.java` | Teste de lista ou passo isolado, com parada ao soltar o botão. |
| `MarechalCalibrarTicks.java`, `MarechalCalibracao.java` | Medição e armazenamento da calibração de tração e conferência do IMU. |

Consulte o [mapeamento dos controles](MAPEAMENTO.md), as [medições de calibração](CALIBRACAO.md), o [guia dos percursos por passos](PERCURSOS.md) e o [guia dos relatórios](RELATORIOS_GRAVACAO.md).

## Antes de dirigir

Na Driver Station, selecione `Marechal - TeleOp`, aperte INIT, confira `Versao: v6`, escolha a aliança com X (azul) ou B (vermelho) do controle 1 e observe câmera e bateria. Depois de START, o analógico esquerdo acelera/dá ré e o direito vira. Y segurado por 0,4 s inverte a frente. LB ativa direção precisa. D-pad cima/baixo ajusta o limite de tração em 5%. `MIRA_ATIVA` está desligada por padrão. RB do controle 1 só gira para a tag quando essa opção for ligada no Config. O D-pad esquerdo/direito ajusta a mira em ±1°.

No controle 2, RT acelera o lançador; D-pad cima/baixo muda o alvo em ±50 ticks/s; LT liga o coletor e alimenta pelo servo `pux` somente quando o lançador está pronto; LB reverte coletor e `pux`; RB reverte o lançador para desatolar. A/B comandam as posições `GARRA_RETORNO` e `GARRA_BATIDA` do Config, atualmente 0,50 e 1,00. X aplica uma recomendação da webcam quando houver uma válida. O alvo inicial é 1250 ticks/s. Bateria baixa aparece na telemetria e tenta vibrar o controle 1; o fim da partida tenta vibrar os dois controles. A falta de vibração não altera os comandos.

## Calibrar o lançador e os ticks

O lançador usa **ticks por segundo**, não RPM diretamente. Para ajustar, mantenha RT, observe `Lancador alvo`, `Lancador atual` e `Lancador estado` na telemetria, e teste disparos reais. Use o D-pad do controle 2 para variar em passos de 50 ticks/s e anote distância, alvo, velocidade estabilizada e resultado. O ponto medido até agora é **61 pol → 1250 ticks/s**; as outras três linhas da tabela em `MarechalConfig.java` estão vazias e não participam da recomendação. Para converter: `RPM = ticks/s × 60 ÷ ticks por volta do eixo medido`; confirme os ticks por volta e a relação de engrenagens antes de atribuir um valor em RPM à roda lançadora.

Para a tração, use `Marechal - Calibrar Ticks`. Na página DISTÂNCIA: A zera encoders/IMU, X segurado move devagar, meça a distância com fita, ajuste centímetros no D-pad, Y registra, LB descarta e B segurado por 1 s salva a média. RB abre a página GIRO. A zera, X segurado gira à esquerda, Y registra ticks/grau pelo IMU e B segurado salva. Ao girar à esquerda, confira se o ângulo mostrado em `IMU (+ esquerda)` aumenta. Faça mais de uma medição. A calibração salva fica separada dos percursos.

## Gravar, editar e executar o autônomo

`Marechal - Gravar Percurso` grava até 25 s: escolha um dos 10 slots na INIT pelo D-pad esquerdo/direito, START, toque X para iniciar e novamente para salvar. Cada gravação gera CSV e resumo dos trechos. Em `Marechal - Auto Repetir`, selecione o slot e a aliança na INIT e largue do mesmo ponto e orientação da gravação. O replay acompanha os ticks gravados e corrige o rumo pelo IMU quando os dois estiverem disponíveis. Slots antigos continuam funcionando com sua referência de encoder.

Para usar a AprilTag, grave o tiro com a tração parada e escolha a aliança na INIT. O replay tenta alinhar antes de alimentar e retoma o rumo quando ainda há movimento ou outro tiro gravado. Tiros gravados em movimento seguem o rumo do slot. Se o lançador perder velocidade, a alimentação e o tempo gravado pausam. A espera pelo lançador é limitada a 3 s por tiro. Todas as pausas contam no prazo de 30 s a partir do START. O relatório de repetição fica em `/sdcard/FIRST/Marechal/relatorios/`.

Edite as variantes 1 a 5 em `MarechalPercursos.java`, com até 10 linhas por lista: `ANDAR(89, Velocidade.NORMAL)`, `GIRAR(90)`, `ATIRAR(0.8)` ou `ESPERAR(1.0)`. A mesma lista é usada nas duas alianças a partir de largadas correspondentes. **Todas as listas estão vazias nesta versão**; o autônomo fica parado e mostra `PERCURSO AUSENTE/CORROMPIDO` até uma lista ser preenchida e compilada. No modo `Marechal - Testar Percurso`, selecione variante e passo na INIT; segure RT para a lista ou X para um único passo. Soltar interrompe; fora do teste, os joysticks reposicionam.

No `Marechal - Auto Passos`, escolha variante com D-pad esquerda/direita e aliança com X/B na INIT. A tela mostra a soma estimada dos tempos contra 30 s. Após START, a lista válida roda sozinha. Erro persistente de roda/ângulo, roda parada, falta de calibração/IMU, tempo do passo e prazo total interrompem a execução e mostram o motivo. A câmera só tenta alinhar durante ATIRAR, com imagens novas. O relatório de cada execução é salvo na mesma pasta dos relatórios. Aos 30 s, tudo para.

## Parâmetros no Config

- `VERSAO`, nomes de hardware e direções: identifique a configuração carregada no Hub.
- `IMU_LOGO_FACING`, `IMU_USB_FACING` e `IMU_SINAL_YAW` dependem da montagem real do Hub. Confira o sentido do ângulo na página GIRO de `Marechal - Calibrar Ticks`.
- `LANCADOR_ALVO_INICIAL`, limites e `LANCADOR_PASSO`: velocidade alvo em ticks/s e ajuste de 50.
- `MIRA_ATIVA`, offsets da webcam, tolerância, ganho e tabela distância→ticks/s: controle e recomendação da mira.
- `PASSO_*`: potências, rampas, tolerâncias, erro de roda/ângulo por 0,5 s, prazo do passo e total de 28 s; `AUTO_LIMITE_TOTAL_S` corta aos 30 s.
- `REPETIR_*`: ganho e tolerâncias do replay, potência mínima para detectar roda parada e limites de espera e retorno da mira.
- `TELEOP_DURACAO_S`, limite de bateria e `VIBRACAO_*`: avisos dos controles. O limite de bateria fica em `MarechalDiagnostico.java`.

## Limitações conhecidas

O código da v6 compilou em Java 8 com interfaces simuladas do SDK FTC. Os testes simulados cobriram a leitura de slots antigos e novos, a correção de rumo, a mira, a alimentação e os cortes por falha ou tempo. A compilação no Control Hub e os ensaios no robô ainda estão pendentes para a v6.

As cinco variantes de passos ainda não foram medidas no campo nem testadas em movimento. A orientação física do Control Hub continua uma hipótese no Config. A conversão ticks/s→RPM precisa da contagem de ticks por volta e da relação mecânica. A tabela de tiro tem só um ponto calibrado; fora dele, não há extrapolação. A webcam pode faltar, perder a tag ou não suportar imagens recentes; a tração manual e os passos sem mira continuam. A rotação de 180° entre alianças está indicada pelas figuras do manual, mas as coordenadas do CAD Parasolid local não foram validadas num visualizador. Encoders não medem deslizamento da roda no piso. A vibração depende do controle e da Driver Station.

## Changelog

- **v6** — Auto Repetir com correção de rumo pelo IMU, leitura de slots antigos, mira por AprilTag nos tiros parados, retomada de rumo, proteção de tração, prazo de 30 s e relatório por execução. A alimentação espera pelo lançador por um tempo limitado. Os modos isolados Auto Mira, Teste Garra e Teste IMU foram removidos.
- **v5-final — 30/11/2026:** autônomo por passos, validação na INIT, corte por erro persistente e limite de 30 s; relatórios por execução; versão na INIT; bateria no TeleOp e vibrações protegidas; guias consolidados.
- **Etapas anteriores:** TeleOp de dois controles, lançador com alvo ajustável e trava do alimentador, mira por AprilTag, gravação/repetição de slots, calibração de ticks e relatórios CSV/trechos.

## Checklist de testes antes da partida

- [ ] Compile a v6 no Control Hub. Confira `Versao: v6` na Driver Station e a configuração de hardware.
- [ ] Bateria carregada; tensão visível no TeleOp; controles conectados.
- [ ] Em Calibrar Ticks, o giro à esquerda aumenta o ângulo do IMU e as medidas estão salvas.
- [ ] Teste curta distância e um giro isolado em área livre; confira sentidos e parada ao soltar X/RT.
- [ ] Lançador atinge alvo, alimentador só atua quando pronto, garra e coletor funcionam.
- [ ] Se usar câmera, escolha aliança e confirme tag nova e desvio coerente.
- [ ] Preencha, compile e teste a variante; confira estimativa abaixo de 30 s e relatório da execução.
- [ ] Grave e repita uma reta, uma curva e um tiro parado seguido de deslocamento. Faça uma tentativa com a tag visível e outra sem tag. Compare ponto final, rumo e acertos com os relatórios. Confira se STOP corta os motores.
- [ ] Registre o modo, o slot ou a variante, o que era esperado, o resultado observado e a sugestão da equipe. Guarde os relatórios com as anotações.
