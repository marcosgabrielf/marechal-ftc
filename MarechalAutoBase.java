package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.util.ElapsedTime;

/**
 * Base SEGURA para a fase autonoma de 30 segundos.
 * Nao executa trajetos sem antes calibrar encoders e pista.
 * Portas confirmadas: MOTOR 0 direito e MOTOR 1 esquerdo.
 */
@Autonomous(name = "Marechal - Auto Base", group = "Equipe")
public class MarechalAutoBase extends LinearOpMode {

    private DcMotor direito;
    private DcMotor esquerdo;

    @Override
    public void runOpMode() throws InterruptedException {
        direito = hardwareMap.get(DcMotor.class, MarechalConfig.DIREITO);
        esquerdo = hardwareMap.get(DcMotor.class, MarechalConfig.ESQUERDO);

        direito.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        esquerdo.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);

        direito.setPower(0);
        esquerdo.setPower(0);

        telemetry.addData("Versao", MarechalConfig.VERSAO);
        telemetry.addLine("Auto Base: SEM MOVIMENTO por padrao.");
        telemetry.addLine("Calibrar distancias e area de teste.");
        telemetry.update();
        waitForStart();

        ElapsedTime tempo = new ElapsedTime();
        tempo.reset();

        try {
            // Mantido como modo seguro de espera para a fase autonoma.
            while (opModeIsActive() && tempo.seconds() < 30.0) {
                telemetry.addData("Autonomo", MarechalConfig.format("%.1f / 30 s", tempo.seconds()));
                telemetry.addLine("Aguardando plano calibrado de pista.");
                telemetry.update();
                idle();
            }
        } finally {
            direito.setPower(0);
            esquerdo.setPower(0);
        }
    }
}
