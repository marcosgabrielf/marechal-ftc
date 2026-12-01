package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.Gamepad;

/** A vibracao e opcional: falhas do controle nunca param o robo. */
final class MarechalVibracao {
    private boolean lancadorProntoAntes;
    private boolean bateriaBaixaAntes;
    private boolean fimPartidaAvisado;

    void frenteInvertida(Gamepad controle1) {
        vibrar(controle1, MarechalConfig.VIBRACAO_FRENTE_MS);
    }

    void atualizarLancador(Gamepad controle2, boolean pronto) {
        if (pronto && !lancadorProntoAntes)
            vibrar(controle2, MarechalConfig.VIBRACAO_LANCADOR_MS);
        lancadorProntoAntes = pronto;
    }

    void atualizarBateria(Gamepad controle1, double tensao) {
        boolean baixa = Double.isFinite(tensao) &&
            tensao < MarechalDiagnostico.BATERIA_BAIXA_V;
        if (baixa && !bateriaBaixaAntes)
            vibrar(controle1, MarechalConfig.VIBRACAO_BATERIA_BAIXA_MS);
        bateriaBaixaAntes = baixa;
    }

    void atualizarFimPartida(Gamepad controle1, Gamepad controle2,
                            double segundosDesdeStart) {
        if (fimPartidaAvisado || segundosDesdeStart <
                MarechalConfig.TELEOP_DURACAO_S -
                MarechalConfig.TELEOP_AVISO_FIM_ANTES_S) return;
        fimPartidaAvisado = true;
        vibrar(controle1, MarechalConfig.VIBRACAO_FIM_PARTIDA_MS);
        vibrar(controle2, MarechalConfig.VIBRACAO_FIM_PARTIDA_MS);
    }

    private static void vibrar(Gamepad controle, int duracaoMs) {
        try {
            if (controle != null) controle.rumble(duracaoMs);
        } catch (Throwable ignorado) {
            // Alguns controles nao oferecem vibracao; a conducao continua.
        }
    }
}
