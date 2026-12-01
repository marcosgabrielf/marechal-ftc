# Relatorios da gravacao e da repeticao

O percurso de repeticao fica no arquivo binario do slot. Na v6, novas gravacoes salvam o angulo do IMU junto com os ticks, e o leitor aceita o formato anterior. Ao terminar uma gravacao com X ou ao atingir 25 s, o robo tambem tenta salvar dois textos do mesmo slot em `/sdcard/FIRST/Marechal/relatorios/`:

- `slot_01_amostras.csv`: aproximadamente uma linha a cada 50 ms (20 Hz), mais a primeira e a ultima amostra.
- `slot_01_trechos.txt`: resumo por intervalos RETA, GIRO, CURVA, PARADO ou TIRO. O numero `01` muda conforme o slot.

No CSV, `joystick_andar` e o eixo Y esquerdo e `joystick_girar` e o eixo X direito. Valores com modulo ate 0,05 aparecem como zero. As potencias sao as aplicadas aos motores. Os ticks sao relativos ao inicio da gravacao. O angulo do IMU e acumulado, em graus, com positivo para esquerda. Campo de angulo vazio indica IMU indisponivel. `alimentacao_pedida` representa LT do controle 2; `pux_potencia` e a potencia realmente aplicada ao servo apos a trava de velocidade do lancador. O coletor mostra a potencia realmente aplicada. Os booleanos usam 1/0. Numeros usam ponto decimal.

O tipo de cada trecho vem dos comandos, e nao dos encoders ou do IMU: RT ou LT = TIRO; ambos os eixos de tracao = CURVA; so avanco/re = RETA; so giro = GIRO; nenhum = PARADO. Trechos de menos de 0,15 s sao ignorados; trechos vizinhos do mesmo tipo sao unidos. A distancia usa a calibracao salva em ticks por metro e a polaridade observada dos encoders. Se nao houver calibracao ou polaridade confiavel, o texto mostra os ticks brutos E/D. O angulo vem do IMU. A sugestao arredonda cm e graus para inteiros e aproxima angulos a 0, 90 ou 180 graus quando estiverem a ate 5 graus desses valores. Ela serve para leitura humana; nao vira passos do autonomo.

O Auto Repetir grava `repeticao_slot_01_<tempo>.txt` na mesma pasta depois de parar. O arquivo mostra motivo de termino, tempo percorrido, referencias de sensor e erros de tracao e rumo. Cada janela de tiro mostra resultado da mira, tempo de espera, tempo previsto e tempo em que o alimentador recebeu potencia.

Para copiar todos os relatorios para este computador, conecte o PC a rede do Control Hub e execute no PowerShell:

```powershell
& 'C:\Users\WillianPC\AppData\Local\Android\Sdk\platform-tools\adb.exe' connect 192.168.43.1:5555
& 'C:\Users\WillianPC\AppData\Local\Android\Sdk\platform-tools\adb.exe' pull /sdcard/FIRST/Marechal/relatorios .\relatorios
```

Depois, os arquivos estarao na pasta `relatorios` do diretorio atual. Tambem e possivel usar USB com ADB; nesse caso, confirme o dispositivo com `adb devices` antes do `pull`.

Se aparecer um aviso sobre os textos na telemetria, o slot binario ja foi salvo. O aviso nao impede a repeticao do percurso.
