package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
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

/** Executa somente a variante valida selecionada na INIT. */
@Autonomous(name = "Marechal - Auto Passos", group = "Equipe")
public class MarechalAutoPassos extends LinearOpMode {
    @Override
    public void runOpMode() throws InterruptedException {
        DcMotor esquerdo = null, direito = null, coletor = null;
        CRServo pux = null;
        MarechalLancador lancador = null;
        String falhaHardware = null;
        try {
            esquerdo = hardwareMap.get(DcMotor.class, MarechalConfig.ESQUERDO);
            direito = hardwareMap.get(DcMotor.class, MarechalConfig.DIREITO);
            coletor = hardwareMap.get(DcMotor.class, MarechalConfig.COLETOR);
            pux = hardwareMap.get(CRServo.class, MarechalConfig.PUX);
            esquerdo.setDirection(MarechalConfig.DIRECAO_ESQUERDO);
            direito.setDirection(MarechalConfig.DIRECAO_DIREITO);
            esquerdo.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            direito.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            esquerdo.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
            direito.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
            esquerdo.setPower(0);
            direito.setPower(0);
            coletor.setPower(0);
            pux.setPower(0);
            lancador = new MarechalLancador(hardwareMap.get(DcMotorEx.class,
                MarechalConfig.LANCADOR));
        } catch (RuntimeException erro) {
            falhaHardware = "FALHA HARDWARE: " + erro.getClass().getSimpleName();
        }

        IMU imu = null;
        String estadoImu = "SEM IMU: GIRAR BLOQUEADO";
        try {
            IMU encontrado = hardwareMap.tryGet(IMU.class, MarechalConfig.IMU);
            if (encontrado != null && encontrado.initialize(new IMU.Parameters(
                    new RevHubOrientationOnRobot(MarechalConfig.IMU_LOGO_FACING,
                        MarechalConfig.IMU_USB_FACING)))) {
                imu = encontrado;
                estadoImu = "PRONTO";
            }
        } catch (RuntimeException erro) { estadoImu = "FALHA IMU: GIRAR BLOQUEADO"; }

        MarechalCalibracao.Dados calibracao = MarechalCalibracao.padrao();
        try { calibracao = MarechalCalibracao.carregar(hardwareMap.appContext); }
        catch (IOException erro) { /* ANDAR sera bloqueado e a INIT avisara. */ }
        boolean calibrado = calibracao.medicoesMetro > 0 &&
            Double.isFinite(calibracao.metroEsquerdo) &&
            Double.isFinite(calibracao.metroDireito);

        VisionPortal portal = null;
        AprilTagProcessor tags = null;
        String estadoCamera = "SEM WEBCAM: ATIRAR SEM MIRA";
        String tagsVisiveis = "NENHUMA";
        try {
            List<WebcamName> cameras = hardwareMap.getAll(WebcamName.class);
            if (!cameras.isEmpty()) {
                tags = new AprilTagProcessor.Builder()
                    .setTagLibrary(AprilTagGameDatabase.getBioBuzzTagLibrary()).build();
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
            estadoCamera = "FALHA WEBCAM: ATIRAR SEM MIRA";
        }

        int variante = 1;
        String alianca = "";
        boolean esquerdaAntes = false, direitaAntes = false;
        MarechalPercursos.Passo[] passos = null;
        String erroPercurso = "PERCURSO AUSENTE/CORROMPIDO";
        double estimativa = Double.NaN;
        try {
            while (opModeInInit()) {
                if (portal != null) {
                    try {
                        estadoCamera = String.valueOf(portal.getCameraState());
                        tagsVisiveis = MarechalTags.vistos(tags.getDetections());
                    } catch (RuntimeException erro) {
                        estadoCamera = "FALHA WEBCAM: ATIRAR SEM MIRA";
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
                if (gamepad1.x) alianca = MarechalTags.AZUL;
                if (gamepad1.b) alianca = MarechalTags.VERMELHO;

                passos = null;
                erroPercurso = "PERCURSO AUSENTE/CORROMPIDO";
                estimativa = Double.NaN;
                try {
                    passos = MarechalPercursos.variante(variante);
                    erroPercurso = MarechalPercursos.validar(passos);
                    if (erroPercurso == null)
                        estimativa = MarechalPercursos.estimarSegundos(passos);
                } catch (RuntimeException erro) { passos = null; }
                catch (LinkageError erro) { passos = null; }

                telemetry.addLine(">>> AUTO POR PASSOS: INIT <<<");
                telemetry.addLine("D-pad esquerda/direita: variante 1 a 5; X azul, B vermelho.");
                telemetry.addData("Variante", variante);
                telemetry.addData("Alianca", MarechalTags.nomeAlianca(alianca));
                telemetry.addData("Compensacao mira", MarechalConfig.format("%+.0f graus",
                    MarechalConfig.MIRA_COMPENSACAO_PADRAO_GRAUS));
                telemetry.addData("Percurso", erroPercurso == null ?
                    passos.length + " PASSOS VALIDOS" :
                    ">>> PERCURSO AUSENTE/CORROMPIDO: FICARA PARADO <<<");
                telemetry.addData("Estimativa / limite", Double.isFinite(estimativa) ?
                    MarechalConfig.format("%.1f / %.0f s", estimativa,
                        MarechalConfig.AUTO_LIMITE_TOTAL_S) : "SEM ESTIMATIVA");
                if (estimativa > MarechalConfig.AUTO_LIMITE_TOTAL_S)
                    telemetry.addLine(">>> AVISO FORTE: SOMA PASSA DE 30 S; CORTARA A EXECUCAO <<<");
                telemetry.addData("IMU", estadoImu);
                telemetry.addData("Calibracao", calibrado ? "PRONTA" :
                    "AUSENTE: ANDAR BLOQUEADO");
                telemetry.addData("Camera", estadoCamera);
                telemetry.addData("Tags vistas", tagsVisiveis);
                if (!MarechalTags.escolhida(alianca))
                    telemetry.addLine("ALIANCA NAO ESCOLHIDA: ATIRAR SEM MIRA");
                if (falhaHardware != null) telemetry.addData("BLOQUEADO", falhaHardware);
                telemetry.update();
                idle();
            }
            if (isStopRequested()) return;

            long inicioAutoNs = System.nanoTime();
            long prazoFinalNs = inicioAutoNs +
                (long) (MarechalConfig.AUTO_LIMITE_TOTAL_S * 1e9);
            String estadoFinal;
            List<MarechalExecutorPassos.Resultado> resultados = null;
            String arquivo = null;
            // Revalidar no START: nenhuma lista invalida pode acionar motores.
            if (falhaHardware != null) estadoFinal = falhaHardware;
            else if (erroPercurso != null || passos == null ||
                    MarechalPercursos.validar(passos) != null)
                estadoFinal = "PERCURSO AUSENTE/CORROMPIDO: PARADO";
            else {
                MarechalExecutorPassos executor = new MarechalExecutorPassos(this,
                    esquerdo, direito, coletor, pux, lancador, imu, tags,
                    alianca, calibracao, prazoFinalNs);
                final long fim = prazoFinalNs;
                resultados = executor.executar(passos, 0, passos.length - 1,
                    new MarechalExecutorPassos.Permissao() {
                        @Override public boolean ativo() {
                            return System.nanoTime() < fim;
                        }
                    });
                executor.parar();
                double duracao = (System.nanoTime() - inicioAutoNs) / 1e9;
                arquivo = MarechalExecutorPassos.salvarRelatorio(variante,
                    resultados, duracao, false, MarechalConfig.AUTO_LIMITE_TOTAL_S);
                estadoFinal = resultados.isEmpty() ? "NENHUM PASSO EXECUTADO" :
                    resultados.get(resultados.size() - 1).status;
                if (resultados.size() == passos.length && estadoFinal.startsWith("OK"))
                    estadoFinal = "LISTA CONCLUIDA";
            }

            if (esquerdo != null) esquerdo.setPower(0);
            if (direito != null) direito.setPower(0);
            if (coletor != null) coletor.setPower(0);
            if (pux != null) pux.setPower(0);
            if (lancador != null) lancador.atualizar(false);
            while (opModeIsActive() && System.nanoTime() < prazoFinalNs) {
                telemetry.addData("AUTO", estadoFinal);
                telemetry.addData("Variante / alianca", variante + " / " +
                    MarechalTags.nomeAlianca(alianca));
                telemetry.addData("Tempo / limite", MarechalConfig.format("%.1f / 30 s",
                    (System.nanoTime() - inicioAutoNs) / 1e9));
                if (resultados != null && !resultados.isEmpty()) {
                    int paginas = (resultados.size() + 2) / 3;
                    int pagina = (int) ((System.nanoTime() / 4_000_000_000L) % paginas);
                    telemetry.addData("Relatorio pagina", (pagina + 1) + " / " + paginas);
                    for (int i = pagina * 3;
                            i < Math.min((pagina + 1) * 3, resultados.size()); i++)
                        telemetry.addLine(resultados.get(i).linha());
                }
                if (arquivo != null) telemetry.addData("Arquivo", arquivo);
                telemetry.update();
                idle();
            }
        } finally {
            if (esquerdo != null) esquerdo.setPower(0);
            if (direito != null) direito.setPower(0);
            if (coletor != null) coletor.setPower(0);
            if (pux != null) pux.setPower(0);
            if (lancador != null) lancador.parar();
            if (portal != null) {
                try { portal.close(); } catch (RuntimeException ignorado) { }
            }
        }
    }
}
