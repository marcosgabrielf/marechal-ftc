package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Alinhamento por imagens novas, compartilhado pelos dois autonomos. */
final class MarechalMira {
    private MarechalMira() { }

    static String alinhar(LinearOpMode modo, DcMotor esquerdo, DcMotor direito,
                          AprilTagProcessor tags, String alianca, double limiteS,
                          BooleanSupplier continuar, Runnable durante, boolean vigiarEncoders) {
        if (tags == null || !MarechalTags.escolhida(alianca)) return "SEM TAG";
        long inicio = System.nanoTime(), anterior = inicio, fimPulso = inicio;
        long ultimaTag = 0, tempoEnergizado = 0;
        boolean pulsoAtivo = false;
        int anteriorE = esquerdo.getCurrentPosition(), anteriorD = direito.getCurrentPosition();
        try {
            // Consome a deteccao que ficou na fila antes do pedido de mira.
            try { tags.getFreshDetections(); }
            catch (RuntimeException erro) { return "FALHA CAMERA"; }
            while (continuar.getAsBoolean()) {
                long agora = System.nanoTime();
                if ((agora - inicio) / 1e9 >= limiteS) break;
                if (pulsoAtivo) tempoEnergizado += agora - anterior;
                anterior = agora;
                if (pulsoAtivo && agora >= fimPulso) {
                    parar(esquerdo, direito);
                    pulsoAtivo = false;
                }
                if (vigiarEncoders && tempoEnergizado / 1e9 >= MarechalConfig.PASSO_STALL_S) {
                    int atualE = esquerdo.getCurrentPosition(), atualD = direito.getCurrentPosition();
                    if (Math.abs((long) atualE - anteriorE) < MarechalConfig.PASSO_STALL_TICKS ||
                            Math.abs((long) atualD - anteriorD) < MarechalConfig.PASSO_STALL_TICKS)
                        return "RODA PARADA";
                    anteriorE = atualE;
                    anteriorD = atualD;
                    tempoEnergizado = 0;
                }
                if (durante != null) durante.run();
                List<AprilTagDetection> novas;
                try { novas = tags.getFreshDetections(); }
                catch (RuntimeException erro) { return "FALHA CAMERA"; }
                if (novas != null) {
                    double erro = desvio(MarechalTags.melhorAlvo(novas, alianca));
                    if (Double.isFinite(erro)) {
                        ultimaTag = System.nanoTime();
                        if (Math.abs(erro) <= MarechalConfig.MIRA_TOLERANCIA_GRAUS) return "OK";
                        if (!continuar.getAsBoolean()) return "INTERROMPIDA";
                        if ((System.nanoTime() - inicio) / 1e9 >= limiteS) break;
                        double potencia = Math.max(MarechalConfig.MIRA_GIRO_MINIMO,
                            Math.min(MarechalConfig.MIRA_GIRO_MAXIMO,
                                Math.abs(erro) * MarechalConfig.MIRA_GANHO));
                        esquerdo.setPower(-Math.copySign(potencia, erro));
                        direito.setPower(Math.copySign(potencia, erro));
                        // Conta somente o intervalo energizado, mesmo com imagens esparsas.
                        long comando = System.nanoTime();
                        if (!pulsoAtivo) anterior = comando;
                        pulsoAtivo = true;
                        fimPulso = comando + MarechalConfig.MIRA_PULSO_IMAGEM_NS;
                    } else if (pulsoAtivo) {
                        parar(esquerdo, direito);
                        pulsoAtivo = false;
                    }
                }
                if (ultimaTag == 0 && (agora - inicio) / 1e9 >= 0.6) return "SEM TAG";
                if (ultimaTag != 0 && agora - ultimaTag >= MarechalConfig.MIRA_IMAGEM_MAXIMA_NS)
                    return "TAG PERDIDA OU IMAGEM ANTIGA";
                modo.idle();
            }
            if (!continuar.getAsBoolean()) return "INTERROMPIDA";
            return ultimaTag == 0 ? "SEM TAG" : "LIMITE MIRA";
        } finally { parar(esquerdo, direito); }
    }

    private static double desvio(AprilTagClusterDetection alvo) {
        if (alvo == null) return Double.NaN;
        double lateral = alvo.ftcPose.x * 2.54 + MarechalConfig.MIRA_CAMERA_DIREITA_SAIDA_CM +
            MarechalConfig.MIRA_BOCA_DIREITA_TAG_CM;
        double frente = alvo.ftcPose.y * 2.54 - MarechalConfig.MIRA_CAMERA_ATRAS_SAIDA_CM;
        return Double.isFinite(lateral) && Double.isFinite(frente) && frente > 0 ?
            Math.toDegrees(Math.atan2(-lateral, frente)) : Double.NaN;
    }

    static void parar(DcMotor esquerdo, DcMotor direito) {
        esquerdo.setPower(0);
        direito.setPower(0);
    }
}
