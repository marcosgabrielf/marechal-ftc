package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.List;

/** Primeiro passo autonomo: gira ate a colmeia e para, sem deslocar ou disparar. */
@Autonomous(name = "Marechal - Auto Mira (teste)", group = "Equipe")
public class MarechalAutoMira extends LinearOpMode {
    private boolean cameraFalhou;
    private String tagsVisiveis = "NENHUMA";
    @Override
    public void runOpMode() throws InterruptedException {
        DcMotor esquerdo = hardwareMap.get(DcMotor.class, MarechalConfig.ESQUERDO);
        DcMotor direito = hardwareMap.get(DcMotor.class, MarechalConfig.DIREITO);
        esquerdo.setDirection(MarechalConfig.DIRECAO_ESQUERDO);
        direito.setDirection(MarechalConfig.DIRECAO_DIREITO);
        esquerdo.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        direito.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        esquerdo.setPower(0);
        direito.setPower(0);

        AprilTagProcessor tags = null;
        VisionPortal portal = null;
        String avisoCamera = "WEBCAM AUSENTE: SEM MIRA";
        try {
            List<WebcamName> cameras = hardwareMap.getAll(WebcamName.class);
            if (!cameras.isEmpty()) {
                tags = new AprilTagProcessor.Builder()
                    .setTagLibrary(AprilTagGameDatabase.getBioBuzzTagLibrary())
                    .build();
                tags.setDecimation(2);
                portal = new VisionPortal.Builder()
                    .setCamera(cameras.get(0))
                    .addProcessor(tags)
                    .build();
                avisoCamera = "WEBCAM PRONTA";
            }
        } catch (RuntimeException erro) {
            if (portal != null) {
                try { portal.close(); } catch (RuntimeException ignorado) { }
                portal = null;
            }
            tags = null;
            avisoCamera = "FALHA NA WEBCAM: SEM MIRA";
        }

        try {
            String alianca = "BLUE";
            while (opModeInInit()) {
                telemetry.addData("Versao", MarechalConfig.VERSAO);
                if (gamepad1.x) alianca = "BLUE";
                if (gamepad1.b) alianca = "RED";
                AprilTagClusterDetection alvo = encontrarAlvo(tags, alianca);
                telemetry.addLine("AUTO MIRA: X azul, B vermelho na INIT.");
                telemetry.addLine("START gira no lugar; nao avanca nem dispara.");
                telemetry.addData("Webcam", cameraFalhou ?
                    "FALHA NA WEBCAM: SEM MIRA" : avisoCamera);
                telemetry.addData("Tags vistas", tagsVisiveis);
                telemetry.addData("Alianca", alianca);
                telemetry.addData("Celula", alvo != null ? alvo.metadata.name : "NAO VISIVEL");
                if (alvo != null)
                    telemetry.addData("Desvio", MarechalConfig.format("%.1f graus",
                        (double) alvo.ftcPose.bearing));
                telemetry.update();
                idle();
            }
            if (isStopRequested()) return;

            ElapsedTime tempo = new ElapsedTime();
            boolean alinhado = false;
            while (opModeIsActive() && !alinhado && tempo.seconds() <
                    MarechalConfig.MIRA_LIMITE_TESTE_S) {
                AprilTagClusterDetection alvo = encontrarAlvo(tags, alianca);
                double esquerda = 0;
                double direita = 0;
                String estado = "AGUARDANDO CELULA";
                if (alvo != null) {
                    double erro = alvo.ftcPose.bearing;
                    if (Math.abs(erro) <= MarechalConfig.MIRA_TOLERANCIA_GRAUS) {
                        alinhado = true;
                        estado = "ALINHADO";
                    } else {
                        double giro = Range.clip(Math.abs(erro) * MarechalConfig.MIRA_GANHO,
                            MarechalConfig.MIRA_GIRO_MINIMO,
                            MarechalConfig.MIRA_GIRO_MAXIMO);
                        esquerda = erro > 0 ? -giro : giro;
                        direita = -esquerda;
                        estado = "GIRANDO";
                    }
                    telemetry.addData("Celula", alvo.metadata.name);
                    telemetry.addData("Desvio", MarechalConfig.format("%.1f graus", erro));
                    telemetry.addData("Distancia", MarechalConfig.format("%.1f pol",
                        (double) alvo.ftcPose.range));
                }
                esquerdo.setPower(esquerda);
                direito.setPower(direita);
                telemetry.addData("Auto Mira", estado);
                if (cameraFalhou)
                    telemetry.addData("Webcam", "FALHA NA WEBCAM: SEM MIRA");
                telemetry.addData("Tempo", MarechalConfig.format("%.1f / %.1f s",
                    tempo.seconds(), MarechalConfig.MIRA_LIMITE_TESTE_S));
                telemetry.update();
                idle();
            }

            esquerdo.setPower(0);
            direito.setPower(0);
            while (opModeIsActive() && tempo.seconds() < 30.0) {
                telemetry.addData("Auto Mira", alinhado ? "ALINHADO: PARADO" :
                    "TEMPO ESGOTADO: PARADO");
                telemetry.update();
                idle();
            }
        } finally {
            esquerdo.setPower(0);
            direito.setPower(0);
            if (portal != null) portal.close();
        }
    }

    private AprilTagClusterDetection encontrarAlvo(AprilTagProcessor tags, String alianca) {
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
}
