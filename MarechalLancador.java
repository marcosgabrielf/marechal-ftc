package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

/** Controla a velocidade do lancador e autoriza a alimentacao pelo servo pux. */
final class MarechalLancador {
    private final DcMotorEx motor;
    private int alvo;
    private int posicaoInicial;
    private long inicioVerificacaoNs;
    private long inicioEstavelNs;
    private long inicioForaNs;
    private long inicioSemSinalNs;
    private boolean encoderValidado;
    private boolean falhaEncoder;
    private boolean pronto;
    private double velocidade;
    private String estado = "PARADO";

    MarechalLancador(DcMotorEx motor) {
        this(motor, MarechalConfig.LANCADOR_ALVO_INICIAL);
    }

    MarechalLancador(DcMotorEx motor, int alvoInicial) {
        this.motor = motor;
        this.alvo = Math.max(MarechalConfig.LANCADOR_ALVO_MINIMO,
            Math.min(MarechalConfig.LANCADOR_ALVO_MAXIMO, alvoInicial));
        motor.setZeroPowerBehavior(MarechalConfig.ZERO_LANCADOR);
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        motor.setPower(0);
    }

    void ajustarAlvo(int direcao) {
        definirAlvo(alvo + direcao * MarechalConfig.LANCADOR_PASSO);
    }

    void definirAlvo(int novoAlvo) {
        int limitado = Math.max(MarechalConfig.LANCADOR_ALVO_MINIMO,
            Math.min(MarechalConfig.LANCADOR_ALVO_MAXIMO, novoAlvo));
        if (limitado == alvo) return;
        alvo = limitado;
        pronto = false;
        inicioEstavelNs = 0;
        inicioForaNs = 0;
    }

    void atualizar(boolean acionado) {
        long agora = System.nanoTime();
        if (!acionado) {
            motor.setPower(0);
            inicioVerificacaoNs = 0;
            inicioEstavelNs = 0;
            inicioForaNs = 0;
            inicioSemSinalNs = 0;
            encoderValidado = false;
            falhaEncoder = false;
            pronto = false;
            velocidade = 0;
            estado = "PARADO";
            return;
        }

        if (falhaEncoder) {
            motor.setPower(0);
            pronto = false;
            estado = "ENCODER SEM SINAL; solte RT";
            return;
        }

        if (!encoderValidado) {
            if (inicioVerificacaoNs == 0) {
                motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
                posicaoInicial = motor.getCurrentPosition();
                inicioVerificacaoNs = agora;
                motor.setPower(MarechalConfig.LANCADOR_POTENCIA_VERIFICACAO);
            }
            velocidade = Math.abs(motor.getVelocity());
            if (Math.abs(motor.getCurrentPosition() - posicaoInicial) >= 10 &&
                    velocidade >= 100.0) {
                encoderValidado = true;
                motor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
                motor.setVelocity(alvo);
                estado = "ACELERANDO";
            } else if (agora - inicioVerificacaoNs >=
                    MarechalConfig.LANCADOR_TEMPO_ENCODER_NS) {
                motor.setPower(0);
                falhaEncoder = true;
                estado = "ENCODER SEM SINAL; solte RT";
            } else {
                estado = "VERIFICANDO ENCODER";
            }
            pronto = false;
            return;
        }

        motor.setVelocity(alvo);
        velocidade = Math.abs(motor.getVelocity());
        if (velocidade < 50.0) {
            if (inicioSemSinalNs == 0) inicioSemSinalNs = agora;
            if (agora - inicioSemSinalNs >=
                    MarechalConfig.LANCADOR_TEMPO_SEM_SINAL_NS) {
                motor.setPower(0);
                falhaEncoder = true;
                pronto = false;
                estado = "ENCODER SEM SINAL; solte RT";
                return;
            }
        } else {
            inicioSemSinalNs = 0;
        }

        if (pronto) {
            // A bola causa uma queda breve de velocidade: evitar liga/desliga do pux.
            boolean podeManter = velocidade >= alvo - MarechalConfig.LANCADOR_SAIDA_ABAIXO &&
                velocidade <= alvo + MarechalConfig.LANCADOR_SAIDA_ACIMA;
            if (podeManter) {
                inicioForaNs = 0;
            } else if (inicioForaNs == 0) {
                inicioForaNs = agora;
            } else if (agora - inicioForaNs >= MarechalConfig.LANCADOR_TEMPO_FORA_NS) {
                pronto = false;
                inicioEstavelNs = 0;
                inicioForaNs = 0;
            }
        } else {
            boolean naFaixa = velocidade >= alvo - MarechalConfig.LANCADOR_ENTRADA_ABAIXO &&
                velocidade <= alvo + MarechalConfig.LANCADOR_ENTRADA_ACIMA;
            if (naFaixa) {
                if (inicioEstavelNs == 0) inicioEstavelNs = agora;
                pronto = agora - inicioEstavelNs >= MarechalConfig.LANCADOR_TEMPO_ESTAVEL_NS;
            } else {
                inicioEstavelNs = 0;
            }
        }
        estado = pronto ? "PRONTO PARA ALIMENTAR" : "ACELERANDO";
    }

    int alvo() { return alvo; }
    double velocidade() { return velocidade; }
    boolean pronto() { return pronto; }
    String estado() { return estado; }

    void parar() { motor.setPower(0); }
}
