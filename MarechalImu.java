package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/** Angulo continuo, positivo para a esquerda, relativo ao inicio do percurso. */
final class MarechalImu {
    private final IMU imu;
    private double anterior, angulo;
    private boolean referenciaValida;

    MarechalImu(HardwareMap hardware) {
        IMU encontrado;
        try {
            encontrado = hardware.tryGet(IMU.class, MarechalConfig.IMU);
            if (encontrado != null && !encontrado.initialize(new IMU.Parameters(
                    new RevHubOrientationOnRobot(MarechalConfig.IMU_LOGO_FACING,
                        MarechalConfig.IMU_USB_FACING)))) encontrado = null;
        } catch (RuntimeException erro) { encontrado = null; }
        imu = encontrado;
    }

    boolean disponivel() { return imu != null; }

    double iniciar() {
        anterior = lerBruto();
        referenciaValida = Double.isFinite(anterior);
        angulo = 0;
        return referenciaValida ? angulo : Double.NaN;
    }

    double ler() {
        if (!referenciaValida) return Double.NaN;
        double atual = lerBruto();
        if (!Double.isFinite(atual)) {
            // Sem referencia continua, nao volte a corrigir com um angulo incerto.
            referenciaValida = false;
            return Double.NaN;
        }
        double delta = atual - anterior;
        if (delta > 180) delta -= 360;
        if (delta < -180) delta += 360;
        anterior = atual;
        angulo += delta;
        return angulo;
    }

    private double lerBruto() {
        if (imu == null) return Double.NaN;
        try {
            double bruto = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES) *
                MarechalConfig.IMU_SINAL_YAW;
            return Double.isFinite(bruto) && Math.abs(bruto) <= 180 ? bruto : Double.NaN;
        } catch (RuntimeException erro) { return Double.NaN; }
    }
}
