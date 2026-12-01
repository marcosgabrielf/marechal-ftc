package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.ElapsedTime;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import java.io.IOException;
import java.util.List;

/** Repete percurso e mecanismos, corrigindo cada roda pelo proprio encoder. */
@Autonomous(name = "Marechal - Auto Repetir", group = "Equipe")
public class MarechalAutoRepetir extends LinearOpMode {
    private boolean cameraFalhou;
    private String tagsVisiveis = "NENHUMA";

    @Override
    public void runOpMode() throws InterruptedException {
        DcMotor esquerdo = hardwareMap.get(DcMotor.class, MarechalConfig.ESQUERDO);
        DcMotor direito = hardwareMap.get(DcMotor.class, MarechalConfig.DIREITO);
        esquerdo.setDirection(MarechalConfig.DIRECAO_ESQUERDO);
        direito.setDirection(MarechalConfig.DIRECAO_DIREITO);
        esquerdo.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        direito.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        esquerdo.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        direito.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        esquerdo.setPower(0);
        direito.setPower(0);
        DcMotor coletor = hardwareMap.get(DcMotor.class, MarechalConfig.COLETOR);
        CRServo pux = hardwareMap.get(CRServo.class, MarechalConfig.PUX);
        MarechalLancador lancador = new MarechalLancador(
            hardwareMap.get(DcMotorEx.class, MarechalConfig.LANCADOR));
        coletor.setPower(0);
        pux.setPower(0);
        AprilTagProcessor tags = null;
        VisionPortal portal = null;
        String estadoCamera = "WEBCAM AUSENTE";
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
            estadoCamera = "FALHA NA WEBCAM: SEM MIRA";
            cameraFalhou = true;
            if (portal != null) {
                try { portal.close(); } catch (RuntimeException ignorado) { }
                portal = null;
            }
            tags = null;
        }

        MarechalGravacao.Trajeto trajeto = null;
        String erroLeitura = null;

        try {
            String alianca = "";
            int slot = 1;
            int slotCarregado = 0;
            boolean slotEsquerdaAntes = false, slotDireitaAntes = false;
            while (opModeInInit()) {
                telemetry.addData("Versao", MarechalConfig.VERSAO);
                if (gamepad1.x) alianca = MarechalTags.AZUL;
                if (gamepad1.b) alianca = MarechalTags.VERMELHO;
                if (gamepad1.dpad_left && !slotEsquerdaAntes)
                    slot = Math.max(1, slot - 1);
                if (gamepad1.dpad_right && !slotDireitaAntes)
                    slot = Math.min(MarechalConfig.NUMERO_SLOTS, slot + 1);
                slotEsquerdaAntes = gamepad1.dpad_left;
                slotDireitaAntes = gamepad1.dpad_right;
                if (slot != slotCarregado) {
                    slotCarregado = slot;
                    trajeto = null;
                    erroLeitura = null;
                    try {
                        trajeto = MarechalGravacao.carregar(hardwareMap.appContext, slot);
                    } catch (IOException erro) {
                        erroLeitura = erro.getMessage();
                    }
                }
                AprilTagClusterDetection alvoInit = encontrarAlvo(tags, alianca);
                if (portal != null && !cameraFalhou) {
                    try { estadoCamera = String.valueOf(portal.getCameraState()); }
                    catch (RuntimeException erro) { cameraFalhou = true; }
                }
                double bateria = MarechalDiagnostico.tensaoBateria(hardwareMap);
                telemetry.addLine("INIT: X azul, B vermelho. START inicia.");
                telemetry.addLine(MarechalTags.escolhida(alianca) ?
                    ">>> ALIANCA: " + MarechalTags.nomeAlianca(alianca) + " <<<" :
                    ">>> " + MarechalTags.nomeAlianca(alianca) + " <<<");
                telemetry.addLine("D-pad esquerda/direita: escolhe a gravacao.");
                telemetry.addData("Slot selecionado", slot + " / " + MarechalConfig.NUMERO_SLOTS);
                telemetry.addData("Webcam", cameraFalhou ? "FALHA: SEM MIRA" : estadoCamera);
                telemetry.addData("Tags vistas", tagsVisiveis);
                telemetry.addData("Alvo", alvoInit == null ? "NAO VISIVEL" : alvoInit.metadata.name);
                telemetry.addData("Bateria", Double.isNaN(bateria) ? "SEM LEITURA" :
                    MarechalConfig.format("%.1f V", bateria));
                if (!MarechalTags.escolhida(alianca))
                    telemetry.addLine("AVISO: escolha a alianca com X ou B.");
                if (cameraFalhou || tags == null)
                    telemetry.addLine("AVISO: sem mira; percurso ainda funciona.");
                else if ("ERROR".equals(estadoCamera) || "CLOSED".equals(estadoCamera))
                    telemetry.addLine("AVISO: webcam indisponivel; percurso ainda funciona.");
                else if ("NENHUMA".equals(tagsVisiveis))
                    telemetry.addLine("AVISO: nenhuma tag visivel; sem mira por enquanto.");
                if (Double.isNaN(bateria))
                    telemetry.addLine("AVISO: tensao da bateria indisponivel.");
                else if (bateria < MarechalDiagnostico.BATERIA_BAIXA_V)
                    telemetry.addLine("AVISO: bateria baixa; confira a carga.");
                if (trajeto == null) {
                    telemetry.addLine("SLOT VAZIO: use Gravar Percurso.");
                    if (erroLeitura != null) telemetry.addData("Erro", erroLeitura);
                } else {
                    telemetry.addLine("Posicione no mesmo ponto e direcao da gravacao.");
                    telemetry.addData("Duracao", decimal(trajeto.duracao) + " s");
                    telemetry.addData("Amostras", trajeto.amostras.size());
                    telemetry.addData("Correcao dos encoders",
                        trajeto.temEncoders() ? "ATIVA" : "SEM MOVIMENTO MEDIDO");
                }
                telemetry.update();
                idle();
            }
            if (isStopRequested()) return;

            ElapsedTime tempo = new ElapsedTime();
            String resultado = trajeto == null ? "SLOT VAZIO: PARADO" :
                "SLOT " + slot + " CONCLUIDO";
            if (trajeto != null) {
                String estadoMira = tags == null ? estadoCamera :
                    !MarechalTags.escolhida(alianca) ? "ALIANCA NAO ESCOLHIDA: SEM MIRA" :
                    "SEM TAG VISIVEL";
                if (encontrarAlvo(tags, alianca) != null)
                    estadoMira = alinhar(tags, alianca, esquerdo, direito,
                        coletor, pux, lancador, false);
                int inicioEsquerdo = esquerdo.getCurrentPosition();
                int inicioDireito = direito.getCurrentPosition();
                int indice = 0;
                double pausaMira = 0;
                boolean alimentacaoAntes = false;
                tempo.reset();
                while (opModeIsActive() && tempo.seconds() - pausaMira < trajeto.duracao &&
                        tempo.seconds() < MarechalConfig.DURACAO_MAXIMA_GRAVACAO_S + 10.0) {
                    double agora = tempo.seconds() - pausaMira;
                    while (indice + 1 < trajeto.amostras.size() - 1 &&
                            trajeto.amostras.get(indice + 1).tempo <= agora)
                        indice++;
                    MarechalGravacao.Amostra a = trajeto.amostras.get(indice);
                    MarechalGravacao.Amostra b = trajeto.amostras.get(indice + 1);
                    double intervalo = b.tempo - a.tempo;
                    double fracao = intervalo <= 0 ? 0 :
                        limitar((agora - a.tempo) / intervalo, 0, 1);
                    double baseEsquerda = misturar(a.esquerda, b.esquerda, fracao);
                    double baseDireita = misturar(a.direita, b.direita, fracao);
                    double alvoEsquerdo = misturar(a.ticksEsquerdo, b.ticksEsquerdo, fracao);
                    double alvoDireito = misturar(a.ticksDireito, b.ticksDireito, fracao);
                    boolean alimentando = a.pux > 0;
                    if (alimentando && !alimentacaoAntes &&
                            encontrarAlvo(tags, alianca) != null) {
                        double inicioPausa = tempo.seconds();
                        estadoMira = alinhar(tags, alianca, esquerdo, direito,
                            coletor, pux, lancador, a.lancadorAtivo);
                        pausaMira += tempo.seconds() - inicioPausa;
                        // O giro da mira muda os encoders: continue o trajeto
                        // a partir desta nova orientacao, sem desfazer o alinhamento.
                        inicioEsquerdo = esquerdo.getCurrentPosition() -
                            (int) Math.round(alvoEsquerdo);
                        inicioDireito = direito.getCurrentPosition() -
                            (int) Math.round(alvoDireito);
                        alimentacaoAntes = true;
                        continue;
                    }
                    alimentacaoAntes = alimentando;
                    double erroEsquerdo = alvoEsquerdo -
                        (esquerdo.getCurrentPosition() - inicioEsquerdo);
                    double erroDireito = alvoDireito -
                        (direito.getCurrentPosition() - inicioDireito);
                    double potenciaEsquerda = baseEsquerda;
                    double potenciaDireita = baseDireita;
                    if (trajeto.polaridadeEsquerda != 0)
                        potenciaEsquerda += correcao(erroEsquerdo) * trajeto.polaridadeEsquerda;
                    if (trajeto.polaridadeDireita != 0)
                        potenciaDireita += correcao(erroDireito) * trajeto.polaridadeDireita;
                    esquerdo.setPower(limitar(potenciaEsquerda, -1, 1));
                    direito.setPower(limitar(potenciaDireita, -1, 1));

                    int alvo = a.alvoLancador;
                    if (alvo != lancador.alvo())
                        lancador.ajustarAlvo((alvo - lancador.alvo()) /
                            MarechalConfig.LANCADOR_PASSO);
                    lancador.atualizar(a.lancadorAtivo);
                    coletor.setPower(a.coletor);
                    pux.setPower(a.pux > 0 && !lancador.pronto() ? 0 : a.pux);

                    telemetry.addData("Repetindo", decimal(agora) + " / " +
                        decimal(trajeto.duracao) + " s");
                    telemetry.addData("Erro rodas E/D", Math.round(erroEsquerdo) +
                        " / " + Math.round(erroDireito) + " ticks");
                    telemetry.addData("Lancador", lancador.alvo() + " / " +
                        Math.round(lancador.velocidade()) + " / " + lancador.estado());
                    telemetry.addData("Mira webcam", cameraFalhou ?
                        "FALHA: SEM MIRA; PERCURSO CONTINUA" : estadoMira);
                    telemetry.addData("Tags vistas", tagsVisiveis);
                    telemetry.update();
                    idle();
                }
            }

            esquerdo.setPower(0);
            direito.setPower(0);
            coletor.setPower(0);
            pux.setPower(0);
            lancador.atualizar(false);
            while (opModeIsActive() && tempo.seconds() < 30.0) {
                telemetry.addData("Auto Repetir", resultado);
                telemetry.update();
                idle();
            }
        } finally {
            esquerdo.setPower(0);
            direito.setPower(0);
            coletor.setPower(0);
            pux.setPower(0);
            lancador.parar();
            if (portal != null) portal.close();
        }
    }

    private String alinhar(AprilTagProcessor tags, String alianca,
                          DcMotor esquerdo, DcMotor direito, DcMotor coletor,
                          CRServo pux, MarechalLancador lancador,
                          boolean manterLancador) {
        ElapsedTime relogio = new ElapsedTime();
        double dentroDesde = -1;
        String estado = "INTERROMPIDO";
        coletor.setPower(0);
        pux.setPower(0);
        while (opModeIsActive() && relogio.seconds() <
                MarechalConfig.MIRA_LIMITE_REPETIR_S) {
            AprilTagClusterDetection alvo = encontrarAlvo(tags, alianca);
            if (alvo == null) {
                estado = cameraFalhou ? "FALHA NA WEBCAM" : "TAG PERDIDA";
                break;
            }
            double erro = alvo.ftcPose.bearing;
            double giro = 0;
            if (Math.abs(erro) <= MarechalConfig.MIRA_TOLERANCIA_GRAUS) {
                if (dentroDesde < 0) dentroDesde = relogio.seconds();
                if (relogio.seconds() - dentroDesde >= 0.20) {
                    estado = "ALINHADO";
                    break;
                }
            } else {
                dentroDesde = -1;
                giro = limitar(Math.abs(erro) * MarechalConfig.MIRA_GANHO,
                    MarechalConfig.MIRA_GIRO_MINIMO,
                    MarechalConfig.MIRA_GIRO_MAXIMO);
                if (erro > 0) giro = -giro;
            }
            esquerdo.setPower(giro);
            direito.setPower(-giro);
            lancador.atualizar(manterLancador);
            telemetry.addData("Mira webcam", decimal(erro) + " graus / " +
                alvo.metadata.name);
            telemetry.update();
            idle();
        }
        esquerdo.setPower(0);
        direito.setPower(0);
        if (opModeIsActive() && relogio.seconds() >=
                MarechalConfig.MIRA_LIMITE_REPETIR_S &&
                "INTERROMPIDO".equals(estado))
            estado = "LIMITE DE TEMPO";
        return estado;
    }

    private AprilTagClusterDetection encontrarAlvo(AprilTagProcessor tags,
                                                            String alianca) {
        if (tags == null) return null;
        AprilTagClusterDetection melhor = null;
        List<AprilTagDetection> deteccoes;
        try {
            deteccoes = tags.getDetections();
        } catch (RuntimeException erro) {
            cameraFalhou = true;
            tagsVisiveis = "FALHA NA LEITURA";
            return null;
        }
        tagsVisiveis = MarechalTags.vistos(deteccoes);
        if (deteccoes == null) return null;
        for (AprilTagDetection deteccao : deteccoes) {
            if (!(deteccao instanceof AprilTagClusterDetection)) continue;
            AprilTagClusterDetection celula = (AprilTagClusterDetection) deteccao;
            if (!MarechalTags.alvoValido(celula, alianca)) continue;
            if (melhor == null || Math.abs(celula.ftcPose.bearing) <
                    Math.abs(melhor.ftcPose.bearing)) melhor = celula;
        }
        return melhor;
    }

    private static double correcao(double erro) {
        if (Math.abs(erro) <= MarechalConfig.TRACAO_FOLGA_TICKS) return 0;
        return limitar(Math.copySign(Math.abs(erro) -
            MarechalConfig.TRACAO_FOLGA_TICKS, erro) *
            MarechalConfig.TRACAO_GANHO_TICK,
            -MarechalConfig.TRACAO_CORRECAO_MAXIMA,
            MarechalConfig.TRACAO_CORRECAO_MAXIMA);
    }

    private static double misturar(double a, double b, double fracao) {
        return a + (b - a) * fracao;
    }

    private static String decimal(double valor) {
        return MarechalConfig.format("%.1f", valor);
    }

    private static double limitar(double valor, double minimo, double maximo) {
        return Math.max(minimo, Math.min(maximo, valor));
    }
}
