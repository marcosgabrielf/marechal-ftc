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
        long inicio = System.nanoTime(), anterior = inicio;
        long fimPulso = 0, proximoPulso = 0;
        long ultimaTag = 0, ultimaCaptura = Long.MIN_VALUE, tempoEnergizado = 0;
        boolean pulsoAtivo = false;
        String grupoTravado = null;
        int anteriorE = esquerdo.getCurrentPosition(), anteriorD = direito.getCurrentPosition();
        try {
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
                List<AprilTagDetection> deteccoes;
                try { deteccoes = tags.getDetections(); }
                catch (RuntimeException erro) { return "FALHA CAMERA"; }
                AprilTagClusterDetection alvo = MarechalTags.melhorAlvo(deteccoes, alianca);
                if (grupoTravado == null && alvo != null)
                    grupoTravado = alvo.metadata.name;
                if (grupoTravado != null) {
                    alvo = null;
                    if (deteccoes != null) {
                        for (AprilTagDetection deteccao : deteccoes) {
                            if (!(deteccao instanceof AprilTagClusterDetection)) continue;
                            AprilTagClusterDetection grupo = (AprilTagClusterDetection) deteccao;
                            if (MarechalTags.alvoValido(grupo, alianca) &&
                                    grupoTravado.equals(grupo.metadata.name) &&
                                    (alvo == null || Math.abs(grupo.ftcPose.bearing) <
                                    Math.abs(alvo.ftcPose.bearing))) alvo = grupo;
                        }
                    }
                }
                long captura = alvo == null ? Long.MIN_VALUE : alvo.frameAcquisitionNanoTime;
                if (captura > 0 && captura != ultimaCaptura) {
                    boolean primeiraImagem = ultimaCaptura == Long.MIN_VALUE;
                    ultimaCaptura = captura;
                    ultimaTag = agora;
                    if (!primeiraImagem) {
                        double erro = desvio(alvo);
                        modo.telemetry.addData("Mira grupo", grupoTravado);
                        modo.telemetry.addData("Mira desvio", Double.isFinite(erro) ?
                            MarechalConfig.format("%+.1f graus", erro) : "POSE INVALIDA");
                        modo.telemetry.update();
                        if (Double.isFinite(erro) && Math.abs(erro) <=
                                MarechalConfig.MIRA_TOLERANCIA_GRAUS) return "OK";
                        if (Double.isFinite(erro) && !pulsoAtivo && agora >= proximoPulso) {
                            if (!continuar.getAsBoolean()) return "INTERROMPIDA";
                            double potencia = Math.max(MarechalConfig.MIRA_TELEOP_GIRO_MINIMO,
                                Math.min(MarechalConfig.MIRA_TELEOP_GIRO_MAXIMO,
                                    Math.abs(erro) * MarechalConfig.MIRA_GANHO));
                            esquerdo.setPower(-Math.copySign(potencia, erro));
                            direito.setPower(Math.copySign(potencia, erro));
                            anterior = System.nanoTime();
                            pulsoAtivo = true;
                            long duracao = Math.abs(erro) <=
                                MarechalConfig.MIRA_TELEOP_LIMIAR_PULSO_CURTO_GRAUS ?
                                MarechalConfig.MIRA_TELEOP_PULSO_CURTO_NS :
                                MarechalConfig.MIRA_TELEOP_PULSO_LONGO_NS;
                            fimPulso = anterior + duracao;
                            proximoPulso = fimPulso + MarechalConfig.MIRA_TELEOP_PAUSA_NS;
                        }
                    }
                } else if (alvo == null && pulsoAtivo) {
                    parar(esquerdo, direito);
                    pulsoAtivo = false;
                }
                if (ultimaTag == 0 && (agora - inicio) / 1e9 >= 1.0) return "SEM TAG";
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
            Math.toDegrees(Math.atan2(-lateral, frente)) +
                MarechalConfig.MIRA_COMPENSACAO_PADRAO_GRAUS : Double.NaN;
    }

    static void parar(DcMotor esquerdo, DcMotor direito) {
        esquerdo.setPower(0);
        direito.setPower(0);
    }
}
