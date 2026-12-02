package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import java.util.Locale;

/** Valores compartilhados pelos modos Marechal. */
final class MarechalConfig {
    private MarechalConfig() { }

    static final String VERSAO = "v7";

    static final String DIREITO = "direito";
    static final String ESQUERDO = "esquerdo";
    static final String LANCADOR = "lancador";
    static final String COLETOR = "coletor";
    static final String GARRA = "garra";
    static final String PUX = "pux";
    static final String IMU = "imu"; // Nome confirmado em 1.xml no Control Hub.

    // HIPOTESE para o primeiro teste: Hub plano, logo para cima e USB para frente.
    // Confira a montagem real antes de usar o IMU para controlar movimento.
    static final RevHubOrientationOnRobot.LogoFacingDirection IMU_LOGO_FACING =
        RevHubOrientationOnRobot.LogoFacingDirection.UP;
    static final RevHubOrientationOnRobot.UsbFacingDirection IMU_USB_FACING =
        RevHubOrientationOnRobot.UsbFacingDirection.FORWARD;
    static final double IMU_SINAL_YAW = 1.0;

    static final DcMotorSimple.Direction DIRECAO_DIREITO = DcMotorSimple.Direction.REVERSE;
    static final DcMotorSimple.Direction DIRECAO_ESQUERDO = DcMotorSimple.Direction.REVERSE;
    static final DcMotor.ZeroPowerBehavior ZERO_TRACAO = DcMotor.ZeroPowerBehavior.BRAKE;
    static final DcMotor.ZeroPowerBehavior ZERO_COLETOR = DcMotor.ZeroPowerBehavior.BRAKE;
    static final DcMotor.ZeroPowerBehavior ZERO_LANCADOR = DcMotor.ZeroPowerBehavior.FLOAT;

    static final double TRACAO_INICIAL = 0.85;
    static final double TRACAO_MINIMA = 0.40;
    static final double TRACAO_MAXIMA = 1.00;
    static final double TRACAO_PASSO = 0.05;
    static final double TRACAO_ZONA_MORTA = 0.05;
    static final double TRACAO_ACELERACAO_S = 4.5;
    static final double TRACAO_DESACELERACAO_S = 3.0;
    static final double TRACAO_GANHO_TICK = 0.002;
    static final double TRACAO_CORRECAO_MAXIMA = 0.18;
    static final int TRACAO_FOLGA_TICKS = 15;

    // Controles e padroes do modo de calibracao de tracao.
    static final double CALIBRAR_POTENCIA_RETO = 0.22;
    static final double CALIBRAR_POTENCIA_GIRO = 0.16;
    static final double CALIBRAR_SENTIDO_TRACAO = -1.0;
    static final int CALIBRAR_DISTANCIA_INICIAL_CM = 100;
    static final int CALIBRAR_DISTANCIA_MINIMA_CM = 1;
    static final int CALIBRAR_DISTANCIA_MAXIMA_CM = 500;
    static final int CALIBRAR_MIN_TICKS = 20;
    static final int CALIBRAR_MAX_MEDICOES = 30;
    static final double CALIBRAR_MIN_GIRO_GRAUS = 10.0;
    static final double CALIBRAR_AVISO_VARIACAO_PCT = 3.0;
    static final long CALIBRAR_SEGURAR_B_NS = 1_000_000_000L;
    static final double CALIBRAR_PADRAO_TICKS_POR_METRO = Double.NaN;
    static final double CALIBRAR_PADRAO_TICKS_POR_GRAU = Double.NaN;

    static final int LANCADOR_ALVO_INICIAL = 1250;
    static final int LANCADOR_ALVO_MINIMO = 700;
    static final int LANCADOR_ALVO_MAXIMO = 2200;
    static final int LANCADOR_PASSO = 50;
    static final double LANCADOR_ENTRADA_ABAIXO = 50.0;
    static final double LANCADOR_ENTRADA_ACIMA = 100.0;
    static final double LANCADOR_SAIDA_ABAIXO = 200.0;
    static final double LANCADOR_SAIDA_ACIMA = 250.0;
    static final long LANCADOR_TEMPO_ESTAVEL_NS = 200_000_000L;
    static final long LANCADOR_TEMPO_FORA_NS = 150_000_000L;
    static final long LANCADOR_TEMPO_ENCODER_NS = 1_500_000_000L;
    static final long LANCADOR_TEMPO_SEM_SINAL_NS = 600_000_000L;
    static final double LANCADOR_POTENCIA_VERIFICACAO = 0.50;
    static final double LANCADOR_POTENCIA_DESATOLAR = -0.40;

    static final double MIRA_GANHO = 0.015;
    static final boolean MIRA_ATIVA = true;
    static final double MIRA_GIRO_MINIMO = 0.10;
    static final double MIRA_GIRO_MAXIMO = 0.23;
    // A mira do TeleOp usa pulsos curtos; a tracao precisa vencer o atrito
    // imediatamente, sem gastar o pulso na rampa do controle manual.
    static final double MIRA_TELEOP_GIRO_MINIMO = 0.27;
    static final double MIRA_TELEOP_GIRO_MAXIMO = 0.32;
    static final long MIRA_TELEOP_PULSO_LONGO_NS = 80_000_000L;
    static final long MIRA_TELEOP_PULSO_CURTO_NS = 35_000_000L;
    static final long MIRA_TELEOP_PAUSA_NS = 180_000_000L;
    static final double MIRA_TELEOP_LIMIAR_PULSO_CURTO_GRAUS = 6.0;
    static final double MIRA_TELEOP_REABRIR_GRAUS = 4.5;
    static final long MIRA_TELEOP_REABRIR_NS = 300_000_000L;
    static final double MIRA_TOLERANCIA_GRAUS = 2.0;
    static final double MIRA_FAIXA_CALIBRADA_POL = 3.0;
    // Distancia (pol) -> velocidade (ticks/s). Preencha as tres linhas vazias
    // somente depois de medir disparos reais. NaN significa NAO CALIBRADO.
    static final double[][] MIRA_TABELA_DISTANCIA_TICKS = {
        {61.0, 1250.0},               // CALIBRADO
        {Double.NaN, Double.NaN},      // NAO CALIBRADO: {distancia, ticks/s}
        {Double.NaN, Double.NaN},      // NAO CALIBRADO: {distancia, ticks/s}
        {Double.NaN, Double.NaN}       // NAO CALIBRADO: {distancia, ticks/s}
    };
    static final long MIRA_IMAGEM_MAXIMA_NS = 400_000_000L;
    static final long MIRA_PULSO_IMAGEM_NS = 50_000_000L;
    static final double MIRA_LIMITE_REPETIR_S = 3.0;
    // Medidas aproximadas: lente em relacao ao centro de saida da bola.
    static final double MIRA_CAMERA_ATRAS_SAIDA_CM = 29.5;
    static final double MIRA_CAMERA_DIREITA_SAIDA_CM = 11.0;
    static final double MIRA_CAMERA_ACIMA_SAIDA_CM = 13.0;
    // Manual BIOBUZZ, figuras 9-11 e 9-15: 25,25 - 7,00 = 18,25 cm.
    // Referencia fisica do manual; a pose do cluster SDK ja aponta para a boca,
    // portanto esta altura NAO deve ser somada novamente a ftcPose.
    static final double MIRA_BOCA_ACIMA_TAG_CM = 18.25;
    static final double MIRA_BOCA_DIREITA_TAG_CM = 0.0;
    // Compensacao calibrada na arena, usada por TeleOp e autonomos.
    static final double MIRA_COMPENSACAO_PADRAO_GRAUS = 15.0;
    static final double MIRA_AJUSTE_PASSO_GRAUS = 1.0;
    static final double MIRA_AJUSTE_MAXIMO_GRAUS = 20.0;

    static final double COLETOR_POTENCIA = 1.00;
    static final double PUX_POTENCIA = 1.00;
    static final double GARRA_RETORNO = 0.50;
    static final double GARRA_BATIDA = 1.00;
    static final double DURACAO_MAXIMA_GRAVACAO_S = 25.0;
    static final int NUMERO_SLOTS = 10;
    static final long INTERVALO_AMOSTRA_NS = 50_000_000L;
    // Repeticao: ganhos e limites iniciais para validar no piso com um slot curto.
    static final double REPETIR_GANHO_IMU = 0.009;
    static final double REPETIR_CORRECAO_IMU_MAX = 0.10;
    static final double REPETIR_ERRO_ANGULO_GRAUS = 20.0;
    static final double REPETIR_ERRO_RODA_CM = 15.0;
    static final int REPETIR_ERRO_RODA_TICKS = 200;
    static final double REPETIR_POTENCIA_PARADA = 0.08;
    static final double REPETIR_POTENCIA_STALL = 0.16;
    static final double REPETIR_LIMITE_ESPERA_TIRO_S = 3.0;
    // Slot 2 (azul F1): tempo adicional para a quarta bolinha atravessar o puxador.
    static final double REPETIR_SLOT_2_ALIMENTACAO_EXTRA_S = 1.0;
    static final double REPETIR_LIMITE_RETORNO_MIRA_S = 2.0;
    static final int REPETIR_TOLERANCIA_RETORNO_TICKS = 4;
    static final double RELATORIO_TRECHO_MINIMO_S = 0.15;
    static final double RELATORIO_ANGULO_PROXIMO_GRAUS = 5.0;
    // Executor de passos: potencias e limites conservadores para os primeiros testes.
    static final double PASSO_ANDAR_LENTO = 0.27;
    static final double PASSO_ANDAR_NORMAL = 0.40;
    static final double PASSO_RETA_TEMPO_EXTRA_S = 3.5;
    // Abaixo de 0,27 a tracao energiza, mas nao vence o atrito no giro.
    static final double PASSO_GIRO_MINIMO = 0.27;
    static final double PASSO_GIRO_MAXIMO = 0.30;
    static final double PASSO_GIRO_GANHO = 0.012;
    static final double PASSO_GIRO_TOLERANCIA_GRAUS = 2.0;
    static final double PASSO_RETA_TOLERANCIA_CM = 2.0;
    static final double PASSO_RETA_GANHO_IMU = 0.012;
    static final double PASSO_RETA_CORRECAO_MAX = 0.12;
    static final double PASSO_RAMPA_CM = 15.0;
    static final double PASSO_POTENCIA_MINIMA = 0.27;
    static final double PASSO_STALL_S = 0.65;
    static final int PASSO_STALL_TICKS = 4;
    static final double PASSO_LIMITE_TOTAL_S = 28.0;
    static final double PASSO_LIMITE_PRONTO_S = 5.0;
    static final double PASSO_LIMITE_RECUPERACAO_S = 3.0;
    static final double PASSO_LIMITE_MIRA_S = 3.0;
    static final double PASSO_ALIMENTACAO_MAX_S = 12.0;
    static final int PASSO_MAXIMO = 10;
    static final double PASSO_ERRO_RODAS_CM = 8.0;
    static final int PASSO_ERRO_RODAS_TICKS = 80;
    static final double PASSO_ERRO_ANGULO_GRAUS = 12.0;
    static final long PASSO_ERRO_PERSISTENCIA_NS = 500_000_000L;
    static final double AUTO_LIMITE_TOTAL_S = 30.0;
    static final long TEMPO_SEGURAR_Y_NS = 400_000_000L;
    static final double GATILHO_ATIVO = 0.20;
    static final int VIBRACAO_FRENTE_MS = 150;
    static final int VIBRACAO_LANCADOR_MS = 200;
    static final int VIBRACAO_BATERIA_BAIXA_MS = 450;
    static final int VIBRACAO_FIM_PARTIDA_MS = 700;
    static final double TELEOP_DURACAO_S = 120.0;
    static final double TELEOP_AVISO_FIM_ANTES_S = 1.0;
    static final long TELEOP_LEITURA_BATERIA_NS = 1_000_000_000L;

    static String format(String modelo, Object... valores) {
        return String.format(Locale.US, modelo, valores);
    }
}
