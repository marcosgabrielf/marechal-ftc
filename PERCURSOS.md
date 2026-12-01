# Percursos por passos

Edite apenas [MarechalPercursos.java](MarechalPercursos.java) para montar as variantes 1 a 5. Cada linha executavel do bloco de uma variante e um passo, na ordem escrita, com limite de 10 passos. Para trocar o terceiro passo para 89 cm, deixe a terceira linha como `ANDAR(89, Velocidade.NORMAL)`. Recompile no Control Hub depois de editar.

| Passo | Exemplo | Sentido |
| --- | --- | --- |
| ANDAR | `ANDAR(89, Velocidade.NORMAL)` | cm positivos = frente; negativos = re |
| GIRAR | `GIRAR(90)` | graus positivos = esquerda, relativos ao inicio do passo |
| ATIRAR | `ATIRAR(0.8)` | mira se a tag aparecer, espera o lancador pronto e alimenta por 0,8 s; alvo padrao 1250 ticks/s |
| ATIRAR | `ATIRAR(0.8, 1300)` | mesmo passo com alvo escolhido |
| ESPERAR | `ESPERAR(1.0)` | espera um segundo, parado |

As cinco variantes estao vazias. O autonomo mostra `PERCURSO AUSENTE/CORROMPIDO` na INIT e permanece parado ate preencher a lista de uma variante com medidas de campo. O arquivo nao converte automaticamente o resumo do gravador em passos.

## Autonomo por passos

Selecione `Marechal - Auto Passos`. Na INIT, D-pad esquerda/direita escolhe a variante, X escolhe a alianca azul e B a vermelha. A INIT mostra a soma conservadora dos tempos dos passos contra 30 s e destaca quando ultrapassa o limite. Ao apertar START, a lista valida e executada uma vez. O executor para se uma roda travar, se o desvio entre as rodas ou o erro de angulo persistir acima dos limites do Config por 0,5 s, ou ao atingir os limites de tempo. A webcam so tenta alinhar durante o passo ATIRAR, usando imagens novas. Aos 30 s, todos os mecanismos param. O antigo `Marechal - Auto Repetir` continua disponivel como plano B.

## Teste na Driver Station

Selecione `Marechal - Testar Percurso`. Na INIT, D-pad esquerda/direita escolhe a variante; cima/baixo escolhe o passo; X seleciona azul e B vermelho para a tag. Aperte START. Segure RT do controle 1 para executar toda a variante ou segure X para executar somente o passo selecionado. Soltar o botao interrompe imediatamente. Depois de soltar, use joystick esquerdo (frente/re) e direito (curva) para reposicionar. E necessario soltar e apertar novamente para iniciar outro teste.

Sem calibracao salva de ticks por metro, ANDAR fica bloqueado. Sem IMU, GIRAR fica bloqueado. A webcam e opcional: ATIRAR continua sem mira quando ela ou a tag faltar. Confira antes o sentido positivo do IMU no modo `Marechal - Teste IMU` (+ ao girar para esquerda). O executor usa o sentido de avanco definido na calibracao de ticks; teste primeiro um ANDAR curto em area livre.

Cada execucao cria um arquivo `passos_vN_lista_<tempo>.txt` ou `passos_vN_teste_<tempo>.txt` em `/sdcard/FIRST/Marechal/relatorios/`. A telemetria alterna as paginas do ultimo relatorio. Para copiar os arquivos por Wi-Fi, use o comando ADB `pull` descrito em [RELATORIOS_GRAVACAO.md](RELATORIOS_GRAVACAO.md).

## Correspondencia entre aliancas

O manual BIOBUZZ, figuras 9-3, 9-4, 9-17 e 10-7, mostra a disposicao correspondente por rotacao de 180 graus em torno do centro: coluna A vermelha corresponde a F azul; B a E; C a D; linha 1 corresponde a 6, 2 a 5, 3 a 4. Assim, uma largada em A1 corresponde a F6, e a zona de carregamento/estacionamento vermelha no lado esquerdo superior corresponde a azul no lado direito inferior (aproximadamente A5 ↔ F2). As celulas vermelhas de pontuacao e audiencia correspondem, respectivamente, as celulas azuis de audiencia e pontuacao apos a rotacao. A regra permite varias largadas dentro do proprio lado; nao ha um par unico obrigatorio. Escolha e marque o mesmo ponto relativo para ambas, com orientacoes separadas por 180 graus.

O CAD local `am-5850 BIOBUZZ.x_t` contem componentes nomeados das celulas e tags vermelhas e azuis. O arquivo Parasolid nao foi aberto em um visualizador CAD nesta sessao; portanto a transformacao geometrica foi verificada pelas figuras do manual, sem validacao independente das coordenadas exatas do CAD. Nao aplique reflexao de percurso: com largada e orientacao correspondentes, a mesma lista de ANDAR/GIRAR deve ser usada nas duas aliancas.
