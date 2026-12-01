package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import java.util.function.BooleanSupplier;

/** Acompanha as referencias de roda e de rumo da gravacao. */
final class MarechalTracaoRepetir {
    static final class Pose {
        final int esquerdo, direito;
        final double yaw;

        Pose(int esquerdo, int direito, double yaw) {
            this.esquerdo = esquerdo;
            this.direito = direito;
            this.yaw = yaw;
        }
    }

    private static final class Roda {
        final DcMotor motor;
        final int inicio, polaridade;
        final double limiteTicks;
        double erro = Double.NaN, maximo = Double.NaN;
        private int ticksVigia, sentidoVigia;
        private long inicioVigia, desvioDesde;

        Roda(DcMotor motor, int polaridade, double ticksPorMetro) {
            this.motor = motor;
            this.inicio = motor.getCurrentPosition();
            this.polaridade = polaridade;
            limiteTicks = Double.isFinite(ticksPorMetro) && ticksPorMetro > 0 ?
                ticksPorMetro * MarechalConfig.REPETIR_ERRO_RODA_CM / 100.0 :
                MarechalConfig.REPETIR_ERRO_RODA_TICKS;
        }

        double corrigir(double referencia, int ticks) {
            if (polaridade == 0) return 0;
            erro = referencia - ((long) ticks - inicio);
            maximo = atualizarMaximo(maximo, erro);
            double excesso = Math.max(0, Math.abs(erro) - MarechalConfig.TRACAO_FOLGA_TICKS);
            return polaridade * Math.copySign(Math.min(MarechalConfig.TRACAO_CORRECAO_MAXIMA,
                excesso * MarechalConfig.TRACAO_GANHO_TICK), erro);
        }

        String vigiar(int ticks, double potencia, long agora) {
            if (polaridade == 0) return null;
            desvioDesde = inicioExcesso(desvioDesde, Math.abs(erro) > limiteTicks, agora);
            if (travada(ticks, potencia, agora)) return "RODA PARADA";
            return persistente(desvioDesde, agora) ? "ERRO DE POSICAO DA RODA" : null;
        }

        boolean travada(int ticks, double potencia, long agora) {
            if (polaridade == 0) return false;
            int sentido = Math.abs(potencia) >= MarechalConfig.REPETIR_POTENCIA_STALL ?
                (int) Math.signum(potencia) * polaridade : 0;
            if (sentido == 0 || sentido != sentidoVigia ||
                    ((long) ticks - ticksVigia) * sentido >= MarechalConfig.PASSO_STALL_TICKS) {
                sentidoVigia = sentido;
                ticksVigia = ticks;
                inicioVigia = agora;
                return false;
            }
            return (agora - inicioVigia) / 1e9 >= MarechalConfig.PASSO_STALL_S;
        }

        void reiniciarVigia() {
            sentidoVigia = 0;
            desvioDesde = 0;
        }
    }

    private final Roda esquerda, direita;
    private final MarechalImu imu;
    private long desvioDesde;
    private boolean comparouRumo;
    private final boolean referenciaGravada;
    private double erroRumo = Double.NaN, maximoRumo = Double.NaN;

    MarechalTracaoRepetir(DcMotor esquerdo, DcMotor direito, MarechalImu imu,
                         MarechalGravacao.Trajeto trajeto, MarechalCalibracao.Dados calibracao) {
        boolean calibrado = calibracao.medicoesMetro > 0;
        esquerda = new Roda(esquerdo, trajeto.polaridadeEsquerda,
            calibrado ? calibracao.metroEsquerdo : Double.NaN);
        direita = new Roda(direito, trajeto.polaridadeDireita,
            calibrado ? calibracao.metroDireito : Double.NaN);
        this.imu = imu;
        referenciaGravada = trajeto.temAngulo();
        imu.iniciar();
    }

    String aplicar(MarechalGravacao.Amostra a, MarechalGravacao.Amostra b,
                   double fracao, long agora) {
        int ticksE = esquerda.motor.getCurrentPosition(), ticksD = direita.motor.getCurrentPosition();
        double correcaoE = esquerda.corrigir(misturar(a.ticksEsquerdo, b.ticksEsquerdo, fracao), ticksE);
        double correcaoD = direita.corrigir(misturar(a.ticksDireito, b.ticksDireito, fracao), ticksD);
        double baseE = misturar(a.esquerda, b.esquerda, fracao);
        double baseD = misturar(a.direita, b.direita, fracao);
        double yaw = imu.ler();
        erroRumo = misturar(a.yaw, b.yaw, fracao) - yaw;
        double giro = 0;
        if (Double.isFinite(erroRumo)) {
            comparouRumo = true;
            maximoRumo = atualizarMaximo(maximoRumo, erroRumo);
            if (Math.max(Math.abs(baseE), Math.abs(baseD)) > MarechalConfig.REPETIR_POTENCIA_PARADA &&
                    Math.abs(erroRumo) > MarechalConfig.MIRA_TOLERANCIA_GRAUS)
                giro = limitar(erroRumo * MarechalConfig.REPETIR_GANHO_IMU,
                    MarechalConfig.REPETIR_CORRECAO_IMU_MAX);
        }
        double potenciaE = limitar(baseE + limitar(correcaoE - giro,
            MarechalConfig.TRACAO_CORRECAO_MAXIMA), 1);
        double potenciaD = limitar(baseD + limitar(correcaoD + giro,
            MarechalConfig.TRACAO_CORRECAO_MAXIMA), 1);
        String falha = esquerda.vigiar(ticksE, potenciaE, agora);
        if (falha != null) return falha + " ESQUERDA";
        falha = direita.vigiar(ticksD, potenciaD, agora);
        if (falha != null) return falha + " DIREITA";
        desvioDesde = inicioExcesso(desvioDesde,
            Math.abs(erroRumo) > MarechalConfig.REPETIR_ERRO_ANGULO_GRAUS, agora);
        if (persistente(desvioDesde, agora)) return "ERRO DE RUMO";
        esquerda.motor.setPower(potenciaE);
        direita.motor.setPower(potenciaD);
        return null;
    }

    Pose pose() {
        return new Pose(esquerda.motor.getCurrentPosition(), direita.motor.getCurrentPosition(), imu.ler());
    }

    boolean podeRestaurar(Pose pose) {
        return Double.isFinite(pose.yaw) || (esquerda.polaridade != 0 && direita.polaridade != 0);
    }

    String restaurar(Pose antes, LinearOpMode modo, BooleanSupplier continuar, Runnable durante) {
        long inicio = System.nanoTime();
        try {
            while (continuar.getAsBoolean() &&
                    (System.nanoTime() - inicio) / 1e9 < MarechalConfig.REPETIR_LIMITE_RETORNO_MIRA_S) {
                Pose atual = pose();
                double erro = antes.yaw - atual.yaw;
                double erroE = (long) antes.esquerdo - atual.esquerdo;
                double erroD = (long) antes.direito - atual.direito;
                double potenciaE, potenciaD;
                if (Double.isFinite(erro)) {
                    if (Math.abs(erro) <= MarechalConfig.MIRA_TOLERANCIA_GRAUS) return null;
                    potenciaD = potenciaRetorno(erro, MarechalConfig.MIRA_GANHO);
                    potenciaE = -potenciaD;
                } else {
                    potenciaE = Math.abs(erroE) <= MarechalConfig.REPETIR_TOLERANCIA_RETORNO_TICKS ? 0 :
                        potenciaRetorno(erroE, MarechalConfig.TRACAO_GANHO_TICK) * esquerda.polaridade;
                    potenciaD = Math.abs(erroD) <= MarechalConfig.REPETIR_TOLERANCIA_RETORNO_TICKS ? 0 :
                        potenciaRetorno(erroD, MarechalConfig.TRACAO_GANHO_TICK) * direita.polaridade;
                    if (Math.abs(erroE) <= MarechalConfig.REPETIR_TOLERANCIA_RETORNO_TICKS &&
                            Math.abs(erroD) <= MarechalConfig.REPETIR_TOLERANCIA_RETORNO_TICKS) return null;
                    if (esquerda.polaridade == 0 || direita.polaridade == 0)
                        return "SEM REFERENCIA DE RUMO";
                }
                long agora = System.nanoTime();
                if (esquerda.travada(atual.esquerdo, potenciaE, agora)) return "RODA PARADA ESQUERDA";
                if (direita.travada(atual.direito, potenciaD, agora)) return "RODA PARADA DIREITA";
                if (!continuar.getAsBoolean()) break;
                esquerda.motor.setPower(potenciaE);
                direita.motor.setPower(potenciaD);
                durante.run();
                modo.idle();
            }
            return "LIMITE DE RETORNO";
        } finally { parar(); }
    }

    void parar() {
        MarechalMira.parar(esquerda.motor, direita.motor);
        esquerda.reiniciarVigia();
        direita.reiniciarVigia();
        desvioDesde = 0;
    }

    String sensores() {
        String rumo = !referenciaGravada ? "SEM RUMO GRAVADO" : Double.isFinite(erroRumo) ?
            "IMU CORRIGINDO" : comparouRumo ? "IMU OU REFERENCIA PERDIDA" : "IMU SEM REFERENCIA";
        return MarechalConfig.format("Encoder E %s / D %s | %s",
            esquerda.polaridade != 0 ? "ATIVO" : "SEM REFERENCIA",
            direita.polaridade != 0 ? "ATIVO" : "SEM REFERENCIA", rumo);
    }

    String erros() { return formatarErros(esquerda.erro, direita.erro, erroRumo); }
    String maximos() { return formatarErros(esquerda.maximo, direita.maximo, maximoRumo); }

    private static String formatarErros(double ticksE, double ticksD, double rumo) {
        return MarechalConfig.format("E %s / D %s ticks | rumo %s graus",
            medida(ticksE), medida(ticksD), medida(rumo));
    }

    private static String medida(double valor) {
        return Double.isFinite(valor) ? MarechalConfig.format("%.1f", valor) : "--";
    }

    private static double atualizarMaximo(double maximo, double valor) {
        return Double.isFinite(maximo) ? Math.max(maximo, Math.abs(valor)) : Math.abs(valor);
    }

    private static double potenciaRetorno(double erro, double ganho) {
        return Math.copySign(Math.max(MarechalConfig.MIRA_GIRO_MINIMO,
            Math.min(MarechalConfig.MIRA_GIRO_MAXIMO, Math.abs(erro) * ganho)), erro);
    }

    private static long inicioExcesso(long desde, boolean excedeu, long agora) {
        return excedeu ? (desde == 0 ? agora : desde) : 0;
    }

    private static boolean persistente(long desde, long agora) {
        return desde != 0 && agora - desde >= MarechalConfig.PASSO_ERRO_PERSISTENCIA_NS;
    }

    private static double misturar(double a, double b, double fracao) {
        if (fracao <= 0) return a;
        return a + (b - a) * fracao;
    }

    private static double limitar(double valor, double limite) {
        return Math.max(-limite, Math.min(limite, valor));
    }
}
