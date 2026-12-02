package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/** Seleciona o slot e inicia a reproducao do percurso gravado. */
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
        MarechalImu imu = new MarechalImu(hardwareMap);
        MarechalCalibracao.Dados calibracao;
        try { calibracao = MarechalCalibracao.carregar(hardwareMap.appContext); }
        catch (IOException erro) { calibracao = MarechalCalibracao.padrao(); }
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
                if (gamepad1.dpad_left && !slotEsquerdaAntes)
                    slot = Math.max(1, slot - 1);
                if (gamepad1.dpad_right && !slotDireitaAntes)
                    slot = Math.min(MarechalConfig.NUMERO_SLOTS, slot + 1);
                String aliancaDoSlot = MarechalSlots.alianca(slot);
                if (MarechalTags.escolhida(aliancaDoSlot)) alianca = aliancaDoSlot;
                else {
                    if (slot != slotCarregado) alianca = "";
                    if (gamepad1.x) alianca = MarechalTags.AZUL;
                    if (gamepad1.b) alianca = MarechalTags.VERMELHO;
                }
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
                telemetry.addLine("INIT: START inicia. Slots 1-6 escolhem a alianca.");
                telemetry.addLine(MarechalTags.escolhida(alianca) ?
                    ">>> ALIANCA: " + MarechalTags.nomeAlianca(alianca) + " <<<" :
                    ">>> " + MarechalTags.nomeAlianca(alianca) + " <<<");
                telemetry.addLine("D-pad esquerda/direita: escolhe a gravacao.");
                telemetry.addData("Slot selecionado", slot + " / " + MarechalConfig.NUMERO_SLOTS);
                telemetry.addLine(">>> LARGADA: " + MarechalSlots.nome(slot) + " <<<");
                if (!MarechalTags.escolhida(aliancaDoSlot))
                    telemetry.addLine("Slot livre: X azul / B vermelho.");
                telemetry.addData("Webcam", cameraFalhou ? "FALHA: SEM MIRA" : estadoCamera);
                telemetry.addData("Compensacao mira", MarechalConfig.format("%+.0f graus",
                    MarechalConfig.MIRA_COMPENSACAO_PADRAO_GRAUS));
                telemetry.addData("Tags vistas", tagsVisiveis);
                telemetry.addData("IMU", imu.disponivel() ? "PRONTO" : "INDISPONIVEL");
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
                    telemetry.addData("Referencia por encoder", "E " +
                        (trajeto.polaridadeEsquerda != 0 ? "SIM" : "NAO") + " / D " +
                        (trajeto.polaridadeDireita != 0 ? "SIM" : "NAO"));
                    telemetry.addData("Rumo gravado", trajeto.temAngulo() ? "SIM" : "NAO");
                }
                telemetry.update();
                idle();
            }
            if (isStopRequested()) return;

            long inicio = System.nanoTime();
            long prazo = inicio + (long) (MarechalConfig.AUTO_LIMITE_TOTAL_S * 1e9);
            if (slotCarregado == 0) {
                try { trajeto = MarechalGravacao.carregar(hardwareMap.appContext, slot); }
                catch (IOException erro) { erroLeitura = erro.getMessage(); }
            }
            String resultado;
            List<String> linhas;
            if (trajeto == null) {
                resultado = "SLOT INDISPONIVEL: " + erroLeitura;
                linhas = Collections.singletonList("Resultado: " + resultado);
            } else {
                MarechalExecutorRepetir executor = new MarechalExecutorRepetir(this,
                    esquerdo, direito, coletor, pux, lancador, imu,
                    cameraFalhou ? null : tags, alianca, slot, trajeto, calibracao, prazo);
                try { resultado = executor.executar(); }
                catch (RuntimeException erro) {
                    resultado = "FALHA: " + erro.getClass().getSimpleName();
                }
                linhas = executor.relatorio(resultado);
            }
            String arquivo = MarechalRelatorio.salvarRepeticao(slot, alianca,
                (System.nanoTime() - inicio) / 1e9, linhas);
            telemetry.addData("Auto Repetir", resultado);
            telemetry.addData("Largada", MarechalSlots.nome(slot));
            telemetry.addData("Relatorio", arquivo);
            telemetry.update();
            while (opModeIsActive() && System.nanoTime() < prazo) idle();
        } finally {
            esquerdo.setPower(0);
            direito.setPower(0);
            coletor.setPower(0);
            pux.setPower(0);
            lancador.parar();
            if (portal != null) portal.close();
        }
    }

    private AprilTagClusterDetection encontrarAlvo(AprilTagProcessor tags,
                                                            String alianca) {
        if (tags == null || cameraFalhou) return null;
        List<AprilTagDetection> deteccoes;
        try {
            deteccoes = tags.getDetections();
        } catch (RuntimeException erro) {
            cameraFalhou = true;
            tagsVisiveis = "FALHA NA LEITURA";
            return null;
        }
        tagsVisiveis = MarechalTags.vistos(deteccoes);
        return MarechalTags.melhorAlvo(deteccoes, alianca);
    }

    private static String decimal(double valor) {
        return MarechalConfig.format("%.1f", valor);
    }
}
