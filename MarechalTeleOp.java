package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import java.util.List;

/**
 * TeleOp inicial do robo FTC Marechal.
 * Os nomes devem coincidir com Robot Configuration.
 * Portas confirmadas: MOTOR 0 direito, MOTOR 1 esquerdo,
 * MOTOR 2 lancador, MOTOR 3 coletor/pegador.
 * SERVO 0 garra, SERVO 1 pux (rotacao continua).
 * Teste as rodas suspensas e os mecanismos sem bolas.
 */
@TeleOp(name = "Marechal - TeleOp", group = "Equipe")
public class MarechalTeleOp extends LinearOpMode {

    private DcMotor direito;
    private DcMotor esquerdo;
    private DcMotorEx lancador;
    private DcMotor coletor;
    private Servo garraPosicao;
    private CRServo garraContinua;
    private CRServo pux;

    @Override
    public void runOpMode() throws InterruptedException {
        direito = hardwareMap.get(DcMotor.class, MarechalConfig.DIREITO);
        esquerdo = hardwareMap.get(DcMotor.class, MarechalConfig.ESQUERDO);
        lancador = hardwareMap.get(DcMotorEx.class, MarechalConfig.LANCADOR);
        coletor = hardwareMap.get(DcMotor.class, MarechalConfig.COLETOR);
        garraPosicao = hardwareMap.tryGet(Servo.class, MarechalConfig.GARRA);
        garraContinua = hardwareMap.tryGet(CRServo.class, MarechalConfig.GARRA);
        pux = hardwareMap.tryGet(CRServo.class, MarechalConfig.PUX);

        // Inverter se os testes mostrarem sentidos incorretos.
        direito.setDirection(MarechalConfig.DIRECAO_DIREITO);
        esquerdo.setDirection(MarechalConfig.DIRECAO_ESQUERDO);

        direito.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        esquerdo.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        coletor.setZeroPowerBehavior(MarechalConfig.ZERO_COLETOR);
        MarechalLancador controleLancador = new MarechalLancador(lancador);

        direito.setPower(0);
        esquerdo.setPower(0);
        lancador.setPower(0);
        coletor.setPower(0);
        if (pux != null) pux.setPower(0);
        if (garraContinua != null) garraContinua.setPower(0);

        VisionPortal portal = null;
        AprilTagProcessor tags = null;
        String estadoCamera = "WEBCAM AUSENTE";
        String alianca = "";
        String tagsVisiveis = "NENHUMA";
        try {
            try {
                List<WebcamName> cameras = hardwareMap.getAll(WebcamName.class);
                if (!cameras.isEmpty()) {
                    tags = new AprilTagProcessor.Builder()
                        .setTagLibrary(AprilTagGameDatabase.getBioBuzzTagLibrary())
                        .build();
                    tags.setDecimation(2);
                    portal = new VisionPortal.Builder().setCamera(cameras.get(0))
                        .addProcessor(tags).build();
                    estadoCamera = "INICIANDO";
                }
            } catch (RuntimeException erro) {
                estadoCamera = "FALHA NA WEBCAM";
                if (portal != null) {
                    try { portal.close(); } catch (RuntimeException ignorado) { }
                    portal = null;
                }
                tags = null;
            }
            while (opModeInInit()) {
                if (gamepad1.x) alianca = MarechalTags.AZUL;
                if (gamepad1.b) alianca = MarechalTags.VERMELHO;
                if (tags != null) {
                    try {
                        tagsVisiveis = MarechalTags.vistos(tags.getDetections());
                        estadoCamera = String.valueOf(portal.getCameraState());
                    } catch (RuntimeException erro) {
                        estadoCamera = "FALHA NA WEBCAM";
                        tagsVisiveis = "FALHA NA LEITURA";
                        tags = null;
                    }
                }
                double bateria = MarechalDiagnostico.tensaoBateria(hardwareMap);
                telemetry.addData("Versao", MarechalConfig.VERSAO);
                telemetry.addLine("INIT: X azul, B vermelho. START inicia.");
                telemetry.addLine("Camera Stream: menu de 3 pontos na Driver Station.");
                telemetry.addLine(MarechalTags.escolhida(alianca) ?
                    ">>> ALIANCA: " + MarechalTags.nomeAlianca(alianca) + " <<<" :
                    ">>> " + MarechalTags.nomeAlianca(alianca) + " <<<");
                telemetry.addData("Webcam", estadoCamera);
                telemetry.addData("Mira ativa", MarechalConfig.MIRA_ATIVA ?
                    "LIGADA: RB G1" : "DESLIGADA: RB G1 SEM EFEITO");
                telemetry.addData("Tags vistas", tagsVisiveis);
                telemetry.addData("Bateria", Double.isNaN(bateria) ? "SEM LEITURA" :
                    MarechalConfig.format("%.1f V", bateria));
                if (!MarechalTags.escolhida(alianca))
                    telemetry.addLine("AVISO: escolha a alianca com X ou B.");
                if (tags == null)
                    telemetry.addLine("AVISO: sem webcam; dirigir continua disponivel.");
                else if ("ERROR".equals(estadoCamera) || "CLOSED".equals(estadoCamera))
                    telemetry.addLine("AVISO: webcam indisponivel; dirigir continua disponivel.");
                else if ("NENHUMA".equals(tagsVisiveis))
                    telemetry.addLine("AVISO: nenhuma tag visivel.");
                if (Double.isNaN(bateria))
                    telemetry.addLine("AVISO: tensao da bateria indisponivel.");
                else if (bateria < MarechalDiagnostico.BATERIA_BAIXA_V)
                    telemetry.addLine("AVISO: bateria baixa; confira a carga.");
                if (garraPosicao == null)
                    telemetry.addLine("AVISO: garra nao encontrada como servo de posicao.");
                if (pux == null)
                    telemetry.addLine("AVISO: pux nao encontrado.");
                telemetry.update();
                idle();
            }
            if (isStopRequested()) return;
            MarechalTracao tracao = new MarechalTracao();
            MarechalComandos comandos = new MarechalComandos();
            MarechalVibracao vibracao = new MarechalVibracao();
            boolean desatolandoAntes = false;
            double ajusteGraus = MarechalConfig.MIRA_COMPENSACAO_PADRAO_GRAUS;
            AprilTagClusterDetection ultimoAlvo = null;
            long ultimaImagemNs = 0;
            long ultimaCapturaNs = Long.MIN_VALUE;
            long capturaObservadaNs = 0;
            int imagensNovas = 0;
            long ultimoPulsoMiraNs = 0;
            long duracaoPulsoMiraNs = 0;
            boolean miraPressionadaAntes = false;
            boolean miraAlinhada = false;
            long inicioDesvioPersistenteNs = 0;
            String grupoMiraTravado = null;
            long inicioTeleOpNs = System.nanoTime();
            long ultimaLeituraBateriaNs = 0;
            double tensaoBateria = Double.NaN;
            while (opModeIsActive()) {
                long agoraNs = System.nanoTime();
                if (ultimaLeituraBateriaNs == 0 || agoraNs - ultimaLeituraBateriaNs >=
                        MarechalConfig.TELEOP_LEITURA_BATERIA_NS) {
                    tensaoBateria = MarechalDiagnostico.tensaoBateria(hardwareMap);
                    ultimaLeituraBateriaNs = agoraNs;
                    vibracao.atualizarBateria(gamepad1, tensaoBateria);
                }
                vibracao.atualizarFimPartida(gamepad1, gamepad2,
                    (agoraNs - inicioTeleOpNs) / 1e9);
                comandos.atualizar(gamepad1, gamepad2);
                if (!comandos.solicitarMira || !miraPressionadaAntes) {
                    grupoMiraTravado = null;
                    miraAlinhada = false;
                    inicioDesvioPersistenteNs = 0;
                }
                if (comandos.inverterFrente) {
                    tracao.alternarFrente();
                    vibracao.frenteInvertida(gamepad1);
                }
                if (comandos.limiteMais) tracao.ajustarLimite(1);
                if (comandos.limiteMenos) tracao.ajustarLimite(-1);
                if (comandos.slotAnterior)
                    ajusteGraus = Math.min(MarechalConfig.MIRA_AJUSTE_MAXIMO_GRAUS,
                        ajusteGraus + MarechalConfig.MIRA_AJUSTE_PASSO_GRAUS);
                if (comandos.slotProximo)
                    ajusteGraus = Math.max(-MarechalConfig.MIRA_AJUSTE_MAXIMO_GRAUS,
                        ajusteGraus - MarechalConfig.MIRA_AJUSTE_PASSO_GRAUS);

                AprilTagClusterDetection alvo = null;
                boolean imagemNova = false;
                if (tags != null) {
                    try {
                        // getDetections() pode repetir a ultima lista. O instante de
                        // captura identifica um quadro novo sem depender de
                        // getFreshDetections(), que pode devolver null neste Hub.
                        List<AprilTagDetection> deteccoes = tags.getDetections();
                        AprilTagClusterDetection candidato =
                            MarechalTags.melhorAlvo(deteccoes, alianca);
                        if (comandos.solicitarMira) {
                            // Manter o mesmo grupo enquanto RB esta pressionado.
                            // Os grupos AUDIENCE e SCORING podem aparecer alternados.
                            if (grupoMiraTravado == null && candidato != null)
                                grupoMiraTravado = candidato.metadata.name;
                            if (grupoMiraTravado != null) {
                                candidato = null;
                                if (deteccoes != null) {
                                    for (AprilTagDetection deteccao : deteccoes) {
                                        if (!(deteccao instanceof AprilTagClusterDetection))
                                            continue;
                                        AprilTagClusterDetection grupo =
                                            (AprilTagClusterDetection) deteccao;
                                        if (MarechalTags.alvoValido(grupo, alianca) &&
                                                grupoMiraTravado.equals(grupo.metadata.name) &&
                                                (candidato == null ||
                                                Math.abs(grupo.ftcPose.bearing) <
                                                Math.abs(candidato.ftcPose.bearing)))
                                            candidato = grupo;
                                    }
                                }
                            }
                        }
                        long capturaNs = candidato == null ? Long.MIN_VALUE :
                            candidato.frameAcquisitionNanoTime;
                        capturaObservadaNs = capturaNs == Long.MIN_VALUE ? 0 : capturaNs;
                        if (capturaNs > 0 && capturaNs != ultimaCapturaNs) {
                            // O primeiro quadro apenas estabelece a referencia:
                            // nunca gira com uma deteccao guardada antes de START.
                            imagemNova = ultimaCapturaNs != Long.MIN_VALUE;
                            ultimaCapturaNs = capturaNs;
                            ultimaImagemNs = System.nanoTime();
                            ultimoAlvo = candidato;
                            tagsVisiveis = MarechalTags.vistos(deteccoes);
                            imagensNovas++;
                        } else if (candidato == null) {
                            ultimoAlvo = null;
                            tagsVisiveis = MarechalTags.vistos(deteccoes);
                        }
                        estadoCamera = String.valueOf(portal.getCameraState());
                        if (ultimaImagemNs != 0 && System.nanoTime() - ultimaImagemNs <=
                                MarechalConfig.MIRA_IMAGEM_MAXIMA_NS)
                            alvo = ultimoAlvo;
                        else {
                            ultimoAlvo = null;
                            tagsVisiveis = "IMAGEM ANTIGA";
                        }
                    } catch (RuntimeException erro) {
                        estadoCamera = "FALHA NA WEBCAM";
                        tagsVisiveis = "FALHA NA LEITURA";
                        tags = null;
                        ultimoAlvo = null;
                    }
                }
                double desvioCorrigido = Double.NaN;
                double lateralCm = Double.NaN;
                double frenteCm = Double.NaN;
                if (alvo != null) {
                    // Pose do cluster BIOBUZZ ja indica a boca; corrigir so a
                    // posicao da lente em relacao a saida da bola.
                    lateralCm = alvo.ftcPose.x * 2.54 +
                        MarechalConfig.MIRA_CAMERA_DIREITA_SAIDA_CM +
                        MarechalConfig.MIRA_BOCA_DIREITA_TAG_CM;
                    frenteCm = alvo.ftcPose.y * 2.54 -
                        MarechalConfig.MIRA_CAMERA_ATRAS_SAIDA_CM;
                    if (Double.isFinite(lateralCm) && Double.isFinite(frenteCm) &&
                            frenteCm > 0.0)
                        desvioCorrigido = Math.toDegrees(Math.atan2(
                            -lateralCm, frenteCm)) + ajusteGraus;
                }
                if (comandos.solicitarMira && imagemNova &&
                        Double.isFinite(desvioCorrigido)) {
                    double erroAbsoluto = Math.abs(desvioCorrigido);
                    if (erroAbsoluto <= MarechalConfig.MIRA_TOLERANCIA_GRAUS) {
                        miraAlinhada = true;
                        inicioDesvioPersistenteNs = 0;
                    } else if (miraAlinhada) {
                        if (erroAbsoluto <= MarechalConfig.MIRA_TELEOP_REABRIR_GRAUS)
                            inicioDesvioPersistenteNs = 0;
                        else if (inicioDesvioPersistenteNs == 0)
                            inicioDesvioPersistenteNs = agoraNs;
                        else if (agoraNs - inicioDesvioPersistenteNs >=
                                MarechalConfig.MIRA_TELEOP_REABRIR_NS) {
                            miraAlinhada = false;
                            inicioDesvioPersistenteNs = 0;
                        }
                    }
                }
                String estadoMira;
                if (!MarechalConfig.MIRA_ATIVA) {
                    ultimoPulsoMiraNs = 0;
                    tracao.atualizar(comandos.andar, comandos.girar, comandos.preciso);
                    estadoMira = "DESLIGADA NO CONFIG; RB SEM EFEITO";
                } else if (!comandos.solicitarMira) {
                    ultimoPulsoMiraNs = 0;
                    if (miraPressionadaAntes) tracao.pararMira();
                    tracao.atualizar(comandos.andar, comandos.girar, comandos.preciso);
                    estadoMira = "MANUAL; segure RB para mirar";
                } else if (alvo == null || !Double.isFinite(desvioCorrigido)) {
                    ultimoPulsoMiraNs = 0;
                    tracao.pararMira();
                    estadoMira = alvo == null ? "SEM CELULA DA ALIANCA / IMAGEM ANTIGA" :
                        "POSE INVALIDA: PARADO";
                } else if (miraAlinhada) {
                    ultimoPulsoMiraNs = 0;
                    tracao.pararMira();
                    estadoMira = "ALINHADO";
                } else if (ultimoPulsoMiraNs != 0 && agoraNs - ultimoPulsoMiraNs <
                        duracaoPulsoMiraNs) {
                    // Uma imagem nova durante o pulso nao prolonga o movimento.
                    estadoMira = "PULSO DA IMAGEM ATUAL";
                } else if (ultimoPulsoMiraNs != 0 && agoraNs - ultimoPulsoMiraNs <
                        duracaoPulsoMiraNs + MarechalConfig.MIRA_TELEOP_PAUSA_NS) {
                    tracao.pararMira();
                    estadoMira = "ESTABILIZANDO";
                } else if (!imagemNova) {
                    tracao.pararMira();
                    estadoMira = "AGUARDANDO IMAGEM NOVA";
                } else {
                    double giro = Math.max(MarechalConfig.MIRA_TELEOP_GIRO_MINIMO,
                        Math.min(MarechalConfig.MIRA_TELEOP_GIRO_MAXIMO,
                            Math.abs(desvioCorrigido) * MarechalConfig.MIRA_GANHO));
                    double esquerdaMira = desvioCorrigido > 0 ? -giro : giro;
                    tracao.atualizarMira(esquerdaMira, -esquerdaMira);
                    duracaoPulsoMiraNs = Math.abs(desvioCorrigido) <=
                        MarechalConfig.MIRA_TELEOP_LIMIAR_PULSO_CURTO_GRAUS ?
                        MarechalConfig.MIRA_TELEOP_PULSO_CURTO_NS :
                        MarechalConfig.MIRA_TELEOP_PULSO_LONGO_NS;
                    ultimoPulsoMiraNs = agoraNs;
                    estadoMira = desvioCorrigido > 0 ?
                        "GIRANDO A ESQUERDA" : "GIRANDO A DIREITA";
                }
                miraPressionadaAntes = MarechalConfig.MIRA_ATIVA && comandos.solicitarMira;
                double potenciaEsquerda = tracao.esquerda();
                double potenciaDireita = tracao.direita();
                esquerdo.setPower(potenciaEsquerda);
                direito.setPower(potenciaDireita);
                MarechalRecomendacao.Resultado recomendacao = alvo == null ? null :
                    MarechalRecomendacao.calcular(alvo.ftcPose.range);

                // RT acelera o lancador; LT coleta. Pux so alimenta na velocidade alvo.
                if (comandos.lancadorMais) {
                    controleLancador.ajustarAlvo(1);
                }
                if (comandos.lancadorMenos) {
                    controleLancador.ajustarAlvo(-1);
                }
                if (comandos.aplicarRecomendacao && recomendacao != null &&
                        recomendacao.disponivel())
                    controleLancador.definirAlvo(recomendacao.ticks);
                boolean desatolando = comandos.desatolar;
                if (desatolando) {
                    // RB tem prioridade sobre RT. Soltar RB para imediatamente.
                    if (!desatolandoAntes) {
                        controleLancador.atualizar(false);
                        lancador.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
                    }
                    lancador.setPower(MarechalConfig.LANCADOR_POTENCIA_DESATOLAR);
                } else {
                    controleLancador.atualizar(comandos.atirar);
                }
                desatolandoAntes = desatolando;
                vibracao.atualizarLancador(gamepad2,
                    !desatolando && controleLancador.pronto());
                double potenciaColetor = comandos.potenciaColetor();
                coletor.setPower(potenciaColetor);
                double potenciaPux = 0.0;
                if (!desatolando) {
                    if (potenciaColetor > 0.0 && controleLancador.pronto()) {
                        potenciaPux = MarechalConfig.PUX_POTENCIA;
                    } else if (potenciaColetor < 0.0) {
                        potenciaPux = -MarechalConfig.PUX_POTENCIA;
                    }
                }
                if (pux != null) pux.setPower(potenciaPux);

                // A retorna a garra; B leva a posicao de batida calibrada.
                if (garraPosicao != null) {
                    if (comandos.garraRetorno) {
                        garraPosicao.setPosition(MarechalConfig.GARRA_RETORNO);
                    } else if (comandos.garraBatida) {
                        garraPosicao.setPosition(MarechalConfig.GARRA_BATIDA);
                    }
                }

                telemetry.addData("Alianca", MarechalTags.nomeAlianca(alianca));
                telemetry.addData("Bateria", Double.isNaN(tensaoBateria) ?
                    "SEM LEITURA" : MarechalConfig.format("%.2f V", tensaoBateria));
                if (Double.isFinite(tensaoBateria) &&
                        tensaoBateria < MarechalDiagnostico.BATERIA_BAIXA_V)
                    telemetry.addLine("AVISO: BATERIA BAIXA");
                String cameraFps = "SEM CAMERA";
                if (portal != null) {
                    try { cameraFps = MarechalConfig.format("%.1f", portal.getFps()); }
                    catch (RuntimeException erro) { cameraFps = "SEM LEITURA"; }
                }
                telemetry.addData("Webcam", estadoCamera);
                telemetry.addData("Camera FPS", cameraFps);
                telemetry.addData("Grupo da mira", grupoMiraTravado == null ?
                    "AGUARDANDO ALVO" : grupoMiraTravado);
                telemetry.addData("Imagens com alvo", imagensNovas);
                telemetry.addData("Captura tag", capturaObservadaNs == 0 ?
                    "SEM TIMESTAMP" : Long.toString(capturaObservadaNs));
                telemetry.addData("Ultima imagem", ultimaImagemNs == 0 ? "NENHUMA" :
                    MarechalConfig.format("%.0f ms atras",
                        (System.nanoTime() - ultimaImagemNs) / 1e6));
                telemetry.addData("Tags vistas", tagsVisiveis);
                telemetry.addData("Mira RB", estadoMira);
                telemetry.addData("Celula", alvo == null ? "SEM ALVO DA ALIANCA" :
                    alvo.metadata.name);
                if (alvo != null) {
                    telemetry.addData("Desvio tag", MarechalConfig.format("%.1f graus",
                        (double) alvo.ftcPose.bearing));
                    telemetry.addData("Distancia tag", MarechalConfig.format("%.1f pol",
                        (double) alvo.ftcPose.range));
                    telemetry.addData("Lancador recomendado", recomendacao.disponivel() ?
                        MarechalConfig.format("%d ticks/s - %s (G2 X aplica)",
                            recomendacao.ticks, recomendacao.estado) : recomendacao.estado);
                    telemetry.addData("Roll", MarechalConfig.format("%.1f graus",
                        (double) alvo.ftcPose.roll));
                    if (Double.isFinite(desvioCorrigido)) {
                        telemetry.addData("Desvio corrigido", MarechalConfig.format(
                            "%.1f graus", desvioCorrigido));
                        double alturaCm = alvo.ftcPose.z * 2.54 +
                            MarechalConfig.MIRA_CAMERA_ACIMA_SAIDA_CM;
                        if (Double.isFinite(alturaCm))
                            telemetry.addData("Elevacao geometrica", MarechalConfig.format(
                                "%.1f graus (estimativa)", Math.toDegrees(Math.atan2(
                                    alturaCm, Math.hypot(lateralCm, frenteCm)))));
                    } else {
                        telemetry.addData("Desvio corrigido", "ALVO PROXIMO/POSE INVALIDA");
                    }
                }
                telemetry.addData("Ajuste mira", MarechalConfig.format(
                    "%+.0f graus (D-pad E/D)", ajusteGraus));
                telemetry.addData("Esquerdo", MarechalConfig.format("%.2f", potenciaEsquerda));
                telemetry.addData("Direito", MarechalConfig.format("%.2f", potenciaDireita));
                telemetry.addData("Analogicos G1", MarechalConfig.format("Y %.2f X %.2f",
                    comandos.andar, comandos.girar));
                telemetry.addData("Direcao", comandos.preciso ? "PRECISA" : "NORMAL");
                telemetry.addData("Frente", tracao.frenteInvertida() ? "OPOSTA (Y alterna)" : "PADRAO (Y alterna)");
                telemetry.addData("Limite tracao", MarechalConfig.format("%.0f%%", tracao.limite() * 100.0));
                telemetry.addData("Lancador alvo", MarechalConfig.format("%d ticks/s", controleLancador.alvo()));
                telemetry.addData("Lancador atual", MarechalConfig.format("%.0f ticks/s", controleLancador.velocidade()));
                telemetry.addData("Lancador estado", desatolando ?
                    "REVERSO: segure RB" : controleLancador.estado());
                telemetry.addData("Coletor", MarechalConfig.format("%.2f", potenciaColetor));
                telemetry.addData("Pux", pux != null ? MarechalConfig.format("%.2f", potenciaPux) : "NAO ENCONTRADO");
                telemetry.addData("Garra", garraPosicao != null ? "Servo de posicao" :
                    garraContinua != null ? "CONFIGURAR SERVO 0 COMO SERVO" : "NAO ENCONTRADA");
                telemetry.addData("Entradas G2", MarechalConfig.format("LT %.2f LB %b A %b B %b",
                    comandos.gatilhoColetor, comandos.reverter,
                    comandos.botaoGarraA, comandos.botaoGarraB));
                telemetry.update();
                idle();
            }
        } finally {
            direito.setPower(0);
            esquerdo.setPower(0);
            lancador.setPower(0);
            coletor.setPower(0);
            if (pux != null) pux.setPower(0);
            if (garraContinua != null) garraContinua.setPower(0);
            if (portal != null) {
                try { portal.close(); } catch (RuntimeException ignorado) { }
            }
        }
    }
}
