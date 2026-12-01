package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.VoltageSensor;

/** Leituras simples para a checagem antes de START. */
final class MarechalDiagnostico {
    static final double BATERIA_BAIXA_V = 11.0;

    private MarechalDiagnostico() { }

    static double tensaoBateria(HardwareMap mapa) {
        double menor = Double.POSITIVE_INFINITY;
        try {
            for (VoltageSensor sensor : mapa.voltageSensor) {
                double leitura = sensor.getVoltage();
                if (Double.isFinite(leitura) && leitura > 0 && leitura < menor)
                    menor = leitura;
            }
        } catch (RuntimeException erro) {
            return Double.NaN;
        }
        return menor == Double.POSITIVE_INFINITY ? Double.NaN : menor;
    }
}
