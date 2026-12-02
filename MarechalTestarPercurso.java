package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.IMU;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import java.io.IOException;
import java.util.List;

/** Testa a lista ou um unico passo; soltou RT/X, motores param. */
@TeleOp(name = "Marechal - Testar Percurso", group = "Equipe")
public class MarechalTestarPercurso extends LinearOpMode {
    @Override
    public void runOpMode() throws InterruptedException {
        DcMotor esquerdo = hardwareMap.get(DcMotor.class, MarechalConfig.ESQUERDO);
        DcMotor direito = hardwareMap.get(DcMotor.class, MarechalConfig.DIREITO);
        esquerdo.setDirection(MarechalConfig.DIRECAO_ESQUERDO);
        direito.setDirection(MarechalConfig.DIRECAO_DIREITO);
        esquerdo.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        direito.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        esquerdo.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        direito.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        esquerdo.setPower(0);
        direito.setPower(0);
        DcMotor coletor = hardwareMap.get(DcMotor.class, MarechalConfig.COLETOR);
        CRServo pux = hardwareMap.get(CRServo.class, MarechalConfig.PUX);
        MarechalLancador lancador = new MarechalLancador(
            hardwareMap.get(DcMotorEx.class, MarechalConfig.LANCADOR));
        coletor.setPower(0);
        pux.setPower(0);

        IMU imu = null;
        String estadoImu = "SEM IMU: GIRO BLOQUEADO";
        try {
            IMU encontrado = hardwareMap.tryGet(IMU.class, MarechalConfig.IMU);
            if (encontrado != null && encontrado.initialize(new IMU.Parameters(
                    new RevHubOrientationOnRobot(MarechalConfig.IMU_LOGO_FACING,
                        MarechalConfig.IMU_USB_FACING)))) {
                imu = encontrado;
                estadoImu = "PRONTO";
            }
        } catch (RuntimeException erro) { estadoImu = "FALHA IMU: GIRO BLOQUEADO"; }

        MarechalCalibracao.Dados calibracao = MarechalCalibracao.padrao();
        try { calibracao = MarechalCalibracao.carregar(hardwareMap.appContext); }
        catch (IOException erro) { /* O executor bloqueara ANDAR e avisara. */ }
        boolean temCalibracao = calibracao.medicoesMetro > 0 &&
            Double.isFinite(calibracao.metroEsquerdo) &&
            Double.isFinite(calibracao.metroDireito);

        VisionPortal portal = null;
        AprilTagProcessor tags = null;
        String estadoCamera = "SEM WEBCAM: TIRO SEM MIRA";
        String tagsVisiveis = "NENHUMA";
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
            if (portal != null) {
                try { portal.close(); } catch (RuntimeException ignorado) { }
            }
            portal = null;
            tags = null;
            estadoCamera = "FALHA WEBCAM: TIRO SEM MIRA";
        }

        int variante = 1, selecionado = 0;
        String alianca = "";
        boolean esquerdaAntes = false, direitaAntes = false;
        boolean cimaAntes = false, baixoAntes = false;
        MarechalTracao tracao = new MarechalTracao();
        List<MarechalExecutorPassos.Resultado> ultimo = null;
        String arquivo = "NENHUMA EXECUCAO";
        double total = 0;
        try {
            while (opModeInInit()) {
                if (portal != null) {
                    try {
                        estadoCamera = String.valueOf(portal.getCameraState());
                        tagsVisiveis = MarechalTags.vistos(tags.getDetections());
                    } catch (RuntimeException erro) {
                        estadoCamera = "FALHA WEBCAM: TIRO SEM MIRA";
                        tagsVisiveis = "FALHA NA LEITURA";
                    }
                }
                telemetry.addData("Versao", MarechalConfig.VERSAO);
                if (gamepad1.dpad_left && !esquerdaAntes)
                    variante = Math.max(1, variante - 1);
                if (gamepad1.dpad_right && !direitaAntes)
                    variante = Math.min(5, variante + 1);
                esquerdaAntes = gamepad1.dpad_left;
                direitaAntes = gamepad1.dpad_right;
                MarechalPercursos.Passo[] passos = MarechalPercursos.variante(variante);
                if (gamepad1.dpad_up && !cimaAntes)
                    selecionado = Math.max(0, selecionado - 1);
                if (passos.length > 0 && gamepad1.dpad_down && !baixoAntes)
                    selecionado = Math.min(passos.length - 1, selecionado + 1);
                selecionado = passos.length == 0 ? 0 :
                    Math.max(0, Math.min(selecionado, passos.length - 1));
                cimaAntes = gamepad1.dpad_up;
                baixoAntes = gamepad1.dpad_down;
                if (gamepad1.x) alianca = MarechalTags.AZUL;
                if (gamepad1.b) alianca = MarechalTags.VERMELHO;
                telemetry.addLine("TESTAR PERCURSO: START habilita testes.");
                telemetry.addLine("INIT: D-pad esq/dir variante, cima/baixo passo; X azul, B vermelho.");
                telemetry.addData("Variante", variante);
                telemetry.addData("Passo escolhido", passos.length == 0 ? "VAZIO" :
                    (selecionado + 1) + ": " + passos[selecionado].descricao());
                telemetry.addData("Alianca", MarechalTags.nomeAlianca(alianca));
                telemetry.addData("Compensacao mira", MarechalConfig.format("%+.0f graus",
                    MarechalConfig.MIRA_COMPENSACAO_PADRAO_GRAUS));
                telemetry.addData("IMU", estadoImu);
                telemetry.addData("Calibracao", temCalibracao ? "PRONTA" :
                    "AUSENTE: ANDAR BLOQUEADO");
                telemetry.addData("Camera", estadoCamera);
                telemetry.addData("Tags vistas", tagsVisiveis);
                telemetry.addLine("RT segurado = lista; X segurado = passo escolhido.");
                telemetry.addLine("Soltar para imediatamente. Joysticks reposicionam fora do teste.");
                telemetry.update();
                idle();
            }
            if (isStopRequested()) return;

            boolean travaTeste = gamepad1.x || gamepad1.right_trigger >
                MarechalConfig.GATILHO_ATIVO;
            while (opModeIsActive()) {
                MarechalPercursos.Passo[] passos = MarechalPercursos.variante(variante);
                if (gamepad1.dpad_up && !cimaAntes)
                    selecionado = Math.max(0, selecionado - 1);
                if (passos.length > 0 && gamepad1.dpad_down && !baixoAntes)
                    selecionado = Math.min(passos.length - 1, selecionado + 1);
                selecionado = passos.length == 0 ? 0 :
                    Math.max(0, Math.min(selecionado, passos.length - 1));
                cimaAntes = gamepad1.dpad_up;
                baixoAntes = gamepad1.dpad_down;
                boolean rt = gamepad1.right_trigger > MarechalConfig.GATILHO_ATIVO;
                boolean x = gamepad1.x;
                if (!rt && !x) travaTeste = false;
                if (!travaTeste && passos.length > 0 && (rt || x)) {
                    travaTeste = true;
                    esquerdo.setPower(0);
                    direito.setPower(0);
                    MarechalExecutorPassos executor = new MarechalExecutorPassos(this,
                        esquerdo, direito, coletor, pux, lancador, imu, tags,
                        alianca, calibracao);
                    final boolean lista = rt;
                    long inicio = System.nanoTime();
                    ultimo = executor.executar(passos, lista ? 0 : selecionado,
                        lista ? passos.length - 1 : selecionado,
                        new MarechalExecutorPassos.Permissao() {
                            @Override public boolean ativo() {
                                return lista ? gamepad1.right_trigger >
                                    MarechalConfig.GATILHO_ATIVO : gamepad1.x;
                            }
                        });
                    total = (System.nanoTime() - inicio) / 1e9;
                    arquivo = MarechalExecutorPassos.salvarRelatorio(
                        variante, ultimo, total, !lista);
                    tracao = new MarechalTracao();
                }
                if (!rt && !x) {
                    tracao.atualizar(gamepad1.left_stick_y, gamepad1.right_stick_x,
                        gamepad1.left_bumper);
                    esquerdo.setPower(tracao.esquerda());
                    direito.setPower(tracao.direita());
                } else {
                    esquerdo.setPower(0);
                    direito.setPower(0);
                }
                telemetry.addData("Variante / passo", variante + " / " + (selecionado + 1));
                if (passos.length > 0)
                    telemetry.addData("Passo escolhido", passos[selecionado].descricao());
                telemetry.addData("Teste", rt || x ? "SOLTE PARA REARMAR" :
                    "RT LISTA; X PASSO; JOYSTICKS REPOSICIONAM");
                telemetry.addData("IMU", estadoImu);
                telemetry.addData("Calibracao", temCalibracao ? "PRONTA" :
                    "SEM CALIBRACAO: ANDAR BLOQUEADO");
                telemetry.addData("Camera", estadoCamera);
                if (ultimo != null) {
                    telemetry.addLine(">>> ULTIMA EXECUCAO <<<");
                    telemetry.addData("Total / limite", MarechalConfig.format(
                        "%.2f / %.0f s", total, MarechalConfig.PASSO_LIMITE_TOTAL_S));
                    if (!ultimo.isEmpty()) {
                        int paginas = (ultimo.size() + 2) / 3;
                        int pagina = (int) ((System.nanoTime() / 4_000_000_000L) % paginas);
                        telemetry.addData("Pagina", (pagina + 1) + " / " + paginas);
                        for (int i = pagina * 3;
                                i < Math.min((pagina + 1) * 3, ultimo.size()); i++)
                            telemetry.addLine(ultimo.get(i).linha());
                    }
                    telemetry.addData("Relatorio", arquivo);
                }
                telemetry.update();
                idle();
            }
        } finally {
            esquerdo.setPower(0);
            direito.setPower(0);
            coletor.setPower(0);
            pux.setPower(0);
            lancador.parar();
            if (portal != null) {
                try { portal.close(); } catch (RuntimeException ignorado) { }
            }
        }
    }
}
