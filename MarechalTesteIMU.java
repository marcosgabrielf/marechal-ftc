package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.IMU;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;

/** Teste isolado do IMU; nao aciona motores ou servos. */
@TeleOp(name = "Marechal - Teste IMU", group = "Equipe")
public class MarechalTesteIMU extends LinearOpMode {
    @Override
    public void runOpMode() throws InterruptedException {
        IMU imu = hardwareMap.tryGet(IMU.class, MarechalConfig.IMU);
        String erro = null;
        if (imu == null) {
            erro = "IMU nao encontrado como '" + MarechalConfig.IMU + "'";
        } else {
            try {
                RevHubOrientationOnRobot orientacao = new RevHubOrientationOnRobot(
                    MarechalConfig.IMU_LOGO_FACING, MarechalConfig.IMU_USB_FACING);
                imu.initialize(new IMU.Parameters(orientacao));
                imu.resetYaw();
            } catch (RuntimeException falha) {
                erro = "Falha ao iniciar IMU: " + falha.getClass().getSimpleName();
            }
        }

        boolean xAntes = false;
        while (!isStopRequested()) {
            if (!isStarted()) telemetry.addData("Versao", MarechalConfig.VERSAO);
            telemetry.addLine(isStarted() ? "TESTE IMU" : "INIT: pode girar o robo agora");
            telemetry.addLine("Controle 1: toque X para zerar o angulo.");
            telemetry.addLine("Gire o robo a esquerda, visto de cima: angulo deve AUMENTAR (+).");
            telemetry.addData("IMU", MarechalConfig.IMU);
            telemetry.addData("Montagem assumida", MarechalConfig.format("logo %s, USB %s",
                MarechalConfig.IMU_LOGO_FACING, MarechalConfig.IMU_USB_FACING));
            telemetry.addData("Sinal aplicado", MarechalConfig.format("%+.0f",
                MarechalConfig.IMU_SINAL_YAW));
            if (erro != null) {
                telemetry.addData("ERRO", erro);
            } else {
                if (gamepad1.x && !xAntes) {
                    try { imu.resetYaw(); }
                    catch (RuntimeException falha) {
                        erro = "Falha ao zerar IMU: " + falha.getClass().getSimpleName();
                    }
                }
                if (erro == null) {
                    try {
                        YawPitchRollAngles angulos = imu.getRobotYawPitchRollAngles();
                        double yaw = angulos.getYaw(AngleUnit.DEGREES);
                        telemetry.addData("ANGULO (+ esquerda)", MarechalConfig.format(
                            "%+.1f graus", MarechalConfig.IMU_SINAL_YAW * yaw));
                        telemetry.addData("Yaw bruto", MarechalConfig.format("%+.1f graus", yaw));
                        telemetry.addData("Pitch / Roll", MarechalConfig.format("%+.1f / %+.1f graus",
                            angulos.getPitch(AngleUnit.DEGREES),
                            angulos.getRoll(AngleUnit.DEGREES)));
                    } catch (RuntimeException falha) {
                        erro = "Falha ao ler IMU: " + falha.getClass().getSimpleName();
                        telemetry.addData("ERRO", erro);
                    }
                }
            }
            xAntes = gamepad1.x;
            telemetry.addLine(MarechalConfig.format(
                "Se esquerda der NEGATIVO: mude IMU_SINAL_YAW no MarechalConfig para %+.1f.",
                -MarechalConfig.IMU_SINAL_YAW));
            telemetry.addLine("Se o yaw quase nao mudar: confira IMU_LOGO_FACING e IMU_USB_FACING.");
            telemetry.update();
            idle();
        }
    }
}
