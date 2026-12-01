package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.Gamepad;

/** Traduz os dois gamepads em comandos e eventos de um toque. */
final class MarechalComandos {
    double andar, girar, gatilhoColetor;
    boolean preciso, atirar, coletar, reverter, desatolar, solicitarMira;
    boolean gravar, inverterFrente, limiteMais, limiteMenos;
    boolean lancadorMais, lancadorMenos, garraRetorno, garraBatida;
    boolean botaoGarraA, botaoGarraB;
    boolean aplicarRecomendacao;
    boolean slotAnterior, slotProximo;

    private boolean xAntes, yConsumido;
    private boolean x2Antes;
    private boolean cimaAntes, baixoAntes, esquerdaAntes, direitaAntes;
    private boolean lancadorCimaAntes, lancadorBaixoAntes;
    private boolean garraAAntes, garraBAntes;
    private long inicioYNs;

    void atualizar(Gamepad controle1, Gamepad controle2) {
        long agora = System.nanoTime();
        andar = controle1.left_stick_y;
        girar = controle1.right_stick_x;
        gatilhoColetor = controle2.left_trigger;
        preciso = controle1.left_bumper;
        solicitarMira = controle1.right_bumper;
        gravar = controle1.x && !xAntes;
        xAntes = controle1.x;
        aplicarRecomendacao = controle2.x && !x2Antes;
        x2Antes = controle2.x;

        inverterFrente = false;
        if (controle1.y) {
            if (inicioYNs == 0) inicioYNs = agora;
            if (!yConsumido && agora - inicioYNs >=
                    MarechalConfig.TEMPO_SEGURAR_Y_NS) {
                inverterFrente = true;
                yConsumido = true;
            }
        } else {
            inicioYNs = 0;
            yConsumido = false;
        }

        limiteMais = controle1.dpad_up && !cimaAntes;
        limiteMenos = controle1.dpad_down && !baixoAntes;
        slotAnterior = controle1.dpad_left && !esquerdaAntes;
        slotProximo = controle1.dpad_right && !direitaAntes;
        cimaAntes = controle1.dpad_up;
        baixoAntes = controle1.dpad_down;
        esquerdaAntes = controle1.dpad_left;
        direitaAntes = controle1.dpad_right;

        lancadorMais = controle2.dpad_up && !lancadorCimaAntes;
        lancadorMenos = controle2.dpad_down && !lancadorBaixoAntes;
        lancadorCimaAntes = controle2.dpad_up;
        lancadorBaixoAntes = controle2.dpad_down;
        atirar = controle2.right_trigger > MarechalConfig.GATILHO_ATIVO;
        coletar = controle2.left_trigger > MarechalConfig.GATILHO_ATIVO;
        reverter = controle2.left_bumper;
        desatolar = controle2.right_bumper;
        botaoGarraA = controle2.a;
        botaoGarraB = controle2.b;
        garraRetorno = botaoGarraA && !garraAAntes;
        garraBatida = botaoGarraB && !garraBAntes;
        garraAAntes = controle2.a;
        garraBAntes = controle2.b;
    }

    double potenciaColetor() {
        return reverter ? -MarechalConfig.COLETOR_POTENCIA :
            coletar ? MarechalConfig.COLETOR_POTENCIA : 0;
    }
}
