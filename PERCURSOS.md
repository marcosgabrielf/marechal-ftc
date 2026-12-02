# Percursos por passos

Edite apenas [MarechalPercursos.java](MarechalPercursos.java) para montar as variantes 1 a 5. Cada linha executavel do bloco de uma variante e um passo, na ordem escrita, com limite de 10 passos. Para trocar o terceiro passo para 89 cm, deixe a terceira linha como `ANDAR(89, Velocidade.NORMAL)`. Recompile no Control Hub depois de editar.

| Passo | Exemplo | Sentido |
| --- | --- | --- |
| ANDAR | `ANDAR(89, Velocidade.NORMAL)` | cm positivos = frente; negativos = re |
| GIRAR | `GIRAR(90)` | graus positivos = esquerda, relativos ao inicio do passo |
| ATIRAR | `ATIRAR(0.8)` | tenta alinhar pela tag e acumula 0,8 s de alimentacao com o lancador pronto; alvo padrao 1250 ticks/s |
| ATIRAR | `ATIRAR(0.8, 1300)` | mesmo passo com alvo escolhido |
| ESPERAR | `ESPERAR(1.0)` | espera um segundo, parado |

As variantes 1 a 3 estao vazias. A variante 4 testa a mira e o lancador sem deslocamento: `ATIRAR(10.0, 1250)`; o puxador so alimenta com o lancador pronto e acumula 10 s de alimentacao efetiva. Execute primeiro sem bolinhas, de frente para a tag e com a alianca escolhida. A variante 5 e um ensaio de tracao sem disparo: andar 20 cm devagar, girar +30 graus, girar -30 graus e voltar 20 cm. Use somente em area livre e teste cada passo com o botao segurado no modo `Marechal - Testar Percurso` antes de executar a lista no autonomo. O arquivo nao converte automaticamente o resumo do gravador em passos.

## Autonomo por passos

Selecione `Marechal - Auto Passos`. Na INIT, D-pad esquerda/direita escolhe a variante, X escolhe a aliança azul e B a vermelha. A tela mostra câmera, tags vistas e compensação de mira. A estimativa soma os tempos previstos dos passos e a espera inicial do lançador, sem contar eventuais pausas de recuperação. A tela compara a estimativa com 30 s. Ao apertar START, a lista válida roda uma vez. O executor limita a lista a 28 s e o autônomo tem prazo de 30 s a partir do START. O executor também para se detectar roda travada, erro persistente de roda ou ângulo acima dos limites do Config, ou estouro do tempo de um passo.

Na v7, a potência da marcha lenta é 0,27. O giro usa potência de 0,27 a 0,30 e o cálculo do tempo limite da reta inclui 3,5 s de margem antes de aplicar o teto de 18 s. Os valores ficam em `MarechalConfig.java`.

`ATIRAR` é o único passo que usa a mira. O alinhamento usa a compensação padrão de +15° e mantém o mesmo grupo da tag durante a tentativa. O passo espera até 5 s pelo lançador e permite uma nova tentativa se o encoder falhar durante a partida. Se o lançador perder velocidade durante a alimentação, o coletor e o puxador pausam por até 3 s para recuperar. A duração configurada pode chegar a 12 s de alimentação efetiva, dentro do prazo da execução.

## Teste na Driver Station

Selecione `Marechal - Testar Percurso`. Na INIT, D-pad esquerda/direita escolhe a variante; cima/baixo escolhe o passo; X seleciona azul e B vermelho para a tag. Aperte START. Segure RT do controle 1 para executar toda a variante ou segure X para executar somente o passo selecionado. Soltar o botao interrompe imediatamente. Depois de soltar, use joystick esquerdo (frente/re) e direito (curva) para reposicionar. E necessario soltar e apertar novamente para iniciar outro teste.

Sem calibracao salva de ticks por metro, ANDAR fica bloqueado. Sem IMU, GIRAR fica bloqueado. A webcam e opcional: ATIRAR continua sem mira quando ela ou a tag faltar. Na pagina GIRO de `Marechal - Calibrar Ticks`, confira se o angulo do IMU aumenta ao girar para a esquerda. O executor usa o sentido de avanco definido na calibracao de ticks; teste primeiro um ANDAR curto em area livre.

Cada execucao cria um arquivo `passos_vN_lista_<tempo>.txt` ou `passos_vN_teste_<tempo>.txt` em `/sdcard/FIRST/Marechal/relatorios/`. A telemetria alterna as paginas do ultimo relatorio. Para copiar os arquivos por Wi-Fi, use o comando ADB `pull` descrito em [RELATORIOS_GRAVACAO.md](RELATORIOS_GRAVACAO.md).

## Correspondencia entre aliancas

O manual BIOBUZZ, figuras 9-3, 9-4, 9-17 e 10-7, mostra a disposicao correspondente por rotacao de 180 graus em torno do centro: coluna A vermelha corresponde a F azul; B a E; C a D; linha 1 corresponde a 6, 2 a 5, 3 a 4. Assim, uma largada em A1 corresponde a F6, e a zona de carregamento/estacionamento vermelha no lado esquerdo superior corresponde a azul no lado direito inferior (aproximadamente A5 ↔ F2). As celulas vermelhas de pontuacao e audiencia correspondem, respectivamente, as celulas azuis de audiencia e pontuacao apos a rotacao. A regra permite varias largadas dentro do proprio lado; nao ha um par unico obrigatorio. Escolha e marque o mesmo ponto relativo para ambas, com orientacoes separadas por 180 graus. [Manual preservado na pasta v6](../v6/MANUAL.pdf)

O CAD local `am-5850 BIOBUZZ.x_t` contem componentes nomeados das celulas e tags vermelhas e azuis. O arquivo Parasolid nao foi aberto em um visualizador CAD nesta sessao; portanto a transformacao geometrica foi verificada pelas figuras do manual, sem validacao independente das coordenadas exatas do CAD. Nao aplique reflexao de percurso: com largada e orientacao correspondentes, a mesma lista de ANDAR/GIRAR deve ser usada nas duas aliancas.
