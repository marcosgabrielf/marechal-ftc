package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.IMU;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Mede ticks por metro e por grau; X e o unico comando de movimento. */
@TeleOp(name = "Marechal - Calibrar Ticks", group = "Equipe")
public class MarechalCalibrarTicks extends LinearOpMode {
    private static final class Medicao {
        final double referencia, esquerdo, direito, deriva;

        Medicao(double referencia, double esquerdo, double direito, double deriva) {
            this.referencia = referencia;
            this.esquerdo = esquerdo;
            this.direito = direito;
            this.deriva = deriva;
        }
    }

    private static final class Resumo {
        final int quantidade;
        final double esquerdo, direito, media, variacaoPct;

        Resumo(List<Medicao> medicoes) {
            quantidade = medicoes.size();
            if (quantidade == 0) {
                esquerdo = direito = media = variacaoPct = Double.NaN;
                return;
            }
            double somaEsquerdo = 0, somaDireito = 0;
            double menorEsquerdo = Double.POSITIVE_INFINITY, maiorEsquerdo = 0;
            double menorDireito = Double.POSITIVE_INFINITY, maiorDireito = 0;
            for (Medicao m : medicoes) {
                somaEsquerdo += m.esquerdo;
                somaDireito += m.direito;
                menorEsquerdo = Math.min(menorEsquerdo, m.esquerdo);
                maiorEsquerdo = Math.max(maiorEsquerdo, m.esquerdo);
                menorDireito = Math.min(menorDireito, m.direito);
                maiorDireito = Math.max(maiorDireito, m.direito);
            }
            esquerdo = somaEsquerdo / quantidade;
            direito = somaDireito / quantidade;
            media = (esquerdo + direito) / 2.0;
            variacaoPct = quantidade < 2 ? 0 : Math.max(
                (maiorEsquerdo - menorEsquerdo) / esquerdo,
                (maiorDireito - menorDireito) / direito) * 100.0;
        }
    }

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
        esquerdo.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        direito.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);

        IMU imu = hardwareMap.tryGet(IMU.class, MarechalConfig.IMU);
        String falhaImu = null;
        if (imu == null) {
            falhaImu = "IMU nao encontrado: " + MarechalConfig.IMU;
        } else {
            try {
                if (!imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(
                        MarechalConfig.IMU_LOGO_FACING, MarechalConfig.IMU_USB_FACING))))
                    falhaImu = "IMU nao inicializou; movimento bloqueado.";
            } catch (RuntimeException erro) {
                falhaImu = "Falha ao iniciar IMU: " + erro.getClass().getSimpleName();
            }
        }

        MarechalCalibracao.Dados salvos = MarechalCalibracao.padrao();
        String avisoArquivo = null;
        try { salvos = MarechalCalibracao.carregar(hardwareMap.appContext); }
        catch (IOException erro) { avisoArquivo = erro.getMessage(); }

        List<Medicao> distancias = new ArrayList<Medicao>();
        List<Medicao> giros = new ArrayList<Medicao>();
        boolean paginaGiro = false;
        int distanciaCm = MarechalConfig.CALIBRAR_DISTANCIA_INICIAL_CM;
        boolean aAntes = false, yAntes = false, lbAntes = false, rbAntes = false;
        boolean cimaAntes = false, baixoAntes = false, esquerdaAntes = false, direitaAntes = false;
        boolean bSalvo = false, registradoDesdeReset = false;
        boolean exigirSoltarX = true;
        long inicioBNs = 0;
        double anguloAcumulado = 0, yawAnterior = 0;
        String situacao = "A zera; segure X para mover; Y registra.";

        try {
            while (opModeInInit()) {
                telemetry.addData("Versao", MarechalConfig.VERSAO);
                telemetry.addLine(">>> CALIBRAR TICKS: MOTORES PARADOS NA INIT <<<");
                telemetry.addLine("START inicia. Somente X segurado move o robo.");
                telemetry.addData("IMU", falhaImu == null ? "PRONTO" : falhaImu);
                telemetry.addData("Arquivo", avisoArquivo == null ?
                    "calibracao separada dos percursos" : avisoArquivo);
                telemetry.update();
                idle();
            }
            if (isStopRequested()) return;
            if (falhaImu == null) {
                try { yawAnterior = zerar(esquerdo, direito, imu); }
                catch (RuntimeException erro) {
                    falhaImu = "Falha ao zerar IMU: " + erro.getClass().getSimpleName();
                }
            }
            while (opModeIsActive()) {
                boolean a = gamepad1.a, b = gamepad1.b, x = gamepad1.x;
                boolean y = gamepad1.y, lb = gamepad1.left_bumper;
                boolean rb = gamepad1.right_bumper;
                if (!x) exigirSoltarX = false;
                if (a || b || y || lb || rb) exigirSoltarX = true;
                // Soltar X corta imediatamente; nao zerar a potencia a cada
                // iteracao enquanto X permanece segurado (evita trancos).
                if (!x || a || b || y || lb || rb) {
                    esquerdo.setPower(0);
                    direito.setPower(0);
                }

                if (rb && !rbAntes) {
                    paginaGiro = !paginaGiro;
                    registradoDesdeReset = false;
                    inicioBNs = 0;
                    bSalvo = false;
                    if (falhaImu == null) {
                        try { yawAnterior = zerar(esquerdo, direito, imu); anguloAcumulado = 0; }
                        catch (RuntimeException erro) {
                            falhaImu = "Falha ao zerar IMU: " + erro.getClass().getSimpleName();
                        }
                    }
                    situacao = "Pagina trocada e sensores zerados.";
                }
                rbAntes = rb;

                if (a && !aAntes && falhaImu == null) {
                    try {
                        yawAnterior = zerar(esquerdo, direito, imu);
                        anguloAcumulado = 0;
                        registradoDesdeReset = false;
                        situacao = "Encoders e IMU zerados; pronto para nova medicao.";
                    } catch (RuntimeException erro) {
                        falhaImu = "Falha ao zerar IMU: " + erro.getClass().getSimpleName();
                    }
                }
                aAntes = a;

                if (!paginaGiro) {
                    if (gamepad1.dpad_up && !cimaAntes) distanciaCm++;
                    if (gamepad1.dpad_down && !baixoAntes) distanciaCm--;
                    if (gamepad1.dpad_right && !direitaAntes) distanciaCm += 10;
                    if (gamepad1.dpad_left && !esquerdaAntes) distanciaCm -= 10;
                    distanciaCm = Math.max(MarechalConfig.CALIBRAR_DISTANCIA_MINIMA_CM,
                        Math.min(MarechalConfig.CALIBRAR_DISTANCIA_MAXIMA_CM, distanciaCm));
                }
                cimaAntes = gamepad1.dpad_up;
                baixoAntes = gamepad1.dpad_down;
                esquerdaAntes = gamepad1.dpad_left;
                direitaAntes = gamepad1.dpad_right;

                if (falhaImu == null) {
                    try {
                        double yaw = imu.getRobotYawPitchRollAngles()
                            .getYaw(AngleUnit.DEGREES) * MarechalConfig.IMU_SINAL_YAW;
                        if (!Double.isFinite(yaw))
                            throw new IllegalStateException("Yaw invalido");
                        double passo = yaw - yawAnterior;
                        while (passo > 180.0) passo -= 360.0;
                        while (passo < -180.0) passo += 360.0;
                        anguloAcumulado += passo;
                        yawAnterior = yaw;
                    } catch (RuntimeException erro) {
                        falhaImu = "Falha ao ler IMU: " + erro.getClass().getSimpleName();
                    }
                }

                int ticksEsquerdo = esquerdo.getCurrentPosition();
                int ticksDireito = direito.getCurrentPosition();
                List<Medicao> medicoes = paginaGiro ? giros : distancias;
                if (lb && !lbAntes) {
                    if (!medicoes.isEmpty()) {
                        medicoes.remove(medicoes.size() - 1);
                        situacao = "Ultima medicao descartada. A zera para medir de novo.";
                    } else situacao = "Nenhuma medicao para descartar.";
                }
                lbAntes = lb;

                if (y && !yAntes && falhaImu == null) {
                    if (registradoDesdeReset) {
                        situacao = "Ja registrou este ensaio; toque A para novo ensaio.";
                    } else if (medicoes.size() >= MarechalConfig.CALIBRAR_MAX_MEDICOES) {
                        situacao = "Limite de medicoes; descarte com LB ou salve com B.";
                    } else if (Math.abs(ticksEsquerdo) < MarechalConfig.CALIBRAR_MIN_TICKS ||
                            Math.abs(ticksDireito) < MarechalConfig.CALIBRAR_MIN_TICKS) {
                        situacao = "Ticks insuficientes: confira os cabos dos encoders.";
                    } else if (paginaGiro) {
                        if (anguloAcumulado < MarechalConfig.CALIBRAR_MIN_GIRO_GRAUS) {
                            situacao = anguloAcumulado < 0 ?
                                "Giro esquerdo negativo: confira IMU_SINAL_YAW." :
                                "Gire pelo menos 10 graus antes de Y.";
                        } else {
                            medicoes.add(new Medicao(anguloAcumulado,
                                Math.abs(ticksEsquerdo) / anguloAcumulado,
                                Math.abs(ticksDireito) / anguloAcumulado, 0));
                            registradoDesdeReset = true;
                            situacao = "Giro registrado: ticks/grau de cada lado.";
                        }
                    } else {
                        medicoes.add(new Medicao(distanciaCm,
                            Math.abs(ticksEsquerdo) * 100.0 / distanciaCm,
                            Math.abs(ticksDireito) * 100.0 / distanciaCm,
                            anguloAcumulado));
                        registradoDesdeReset = true;
                        situacao = "Distancia registrada: confira ticks/cm e deriva.";
                    }
                }
                yAntes = y;

                Resumo resumo = new Resumo(medicoes);
                if (b) {
                    if (inicioBNs == 0) inicioBNs = System.nanoTime();
                    if (!bSalvo && System.nanoTime() - inicioBNs >=
                            MarechalConfig.CALIBRAR_SEGURAR_B_NS) {
                        bSalvo = true;
                        if (resumo.quantidade == 0) {
                            situacao = "Sem medicoes: registre com Y antes de salvar.";
                        } else {
                            MarechalCalibracao.Dados novos = paginaGiro ?
                                salvos.comGrau(resumo.esquerdo, resumo.direito,
                                    resumo.variacaoPct, resumo.quantidade) :
                                salvos.comMetro(resumo.esquerdo, resumo.direito,
                                    resumo.variacaoPct, resumo.quantidade);
                            try {
                                MarechalCalibracao.salvar(hardwareMap.appContext, novos);
                                salvos = novos;
                                situacao = "MEDIA SALVA no arquivo de calibracao.";
                                avisoArquivo = null;
                            } catch (IOException erro) {
                                situacao = "FALHA AO SALVAR: " + erro.getMessage();
                            }
                        }
                    }
                } else {
                    inicioBNs = 0;
                    bSalvo = false;
                }

                boolean mover = falhaImu == null && x && !exigirSoltarX &&
                    !a && !b && !y && !lb && !rb;
                if (mover) {
                    if (paginaGiro) {
                        esquerdo.setPower(-MarechalConfig.CALIBRAR_SENTIDO_TRACAO *
                            MarechalConfig.CALIBRAR_POTENCIA_GIRO);
                        direito.setPower(MarechalConfig.CALIBRAR_SENTIDO_TRACAO *
                            MarechalConfig.CALIBRAR_POTENCIA_GIRO);
                    } else {
                        esquerdo.setPower(MarechalConfig.CALIBRAR_SENTIDO_TRACAO *
                            MarechalConfig.CALIBRAR_POTENCIA_RETO);
                        direito.setPower(MarechalConfig.CALIBRAR_SENTIDO_TRACAO *
                            MarechalConfig.CALIBRAR_POTENCIA_RETO);
                    }
                } else {
                    esquerdo.setPower(0);
                    direito.setPower(0);
                }

                telemetry.addLine(paginaGiro ?
                    ">>> GIRO: TICKS POR GRAU E / D / MEDIA <<<" :
                    ">>> DISTANCIA: TICKS POR METRO E / D / MEDIA <<<");
                if (resumo.quantidade > 0) {
                    telemetry.addData("ESQ / DIR / MEDIA", MarechalConfig.format(
                        "%.1f / %.1f / %.1f", resumo.esquerdo, resumo.direito, resumo.media));
                    telemetry.addData("Medicoes", resumo.quantidade);
                    telemetry.addData("Variacao", resumo.quantidade < 2 ?
                        "SEM REPETICAO" : MarechalConfig.format("%.1f%% %s",
                            resumo.variacaoPct, resumo.variacaoPct >
                                MarechalConfig.CALIBRAR_AVISO_VARIACAO_PCT ?
                                "AVISO: ACIMA DE 3%" : "OK"));
                    telemetry.addData("Diferenca E-D", MarechalConfig.format(
                        "%+.1f (%.1f%%)", resumo.esquerdo - resumo.direito,
                        Math.abs(resumo.esquerdo - resumo.direito) / resumo.media * 100.0));
                    Medicao ultima = medicoes.get(medicoes.size() - 1);
                    if (paginaGiro) {
                        telemetry.addData("Ultimo giro", MarechalConfig.format(
                            "%.1f graus", ultima.referencia));
                    } else {
                        telemetry.addData("Ultima distancia", MarechalConfig.format(
                            "%.0f cm", ultima.referencia));
                        telemetry.addData("Ultimo ticks/cm E/D/media", MarechalConfig.format(
                            "%.2f / %.2f / %.2f", ultima.esquerdo / 100.0,
                            ultima.direito / 100.0,
                            (ultima.esquerdo + ultima.direito) / 200.0));
                        telemetry.addData("Diferenca ultima E-D", MarechalConfig.format(
                            "%+.2f ticks/cm", (ultima.esquerdo - ultima.direito) / 100.0));
                        telemetry.addData("Deriva ultima", MarechalConfig.format(
                            "%+.1f graus", ultima.deriva));
                    }
                } else {
                    telemetry.addLine("Nenhuma medicao nesta pagina.");
                }
                telemetry.addData("Salvo E / D / media", paginaGiro ?
                    valores(salvos.grauEsquerdo, salvos.grauDireito) :
                    valores(salvos.metroEsquerdo, salvos.metroDireito));
                telemetry.addData("Medicoes salvas", paginaGiro ?
                    salvos.medicoesGrau : salvos.medicoesMetro);
                telemetry.addData("Ticks brutos E / D", ticksEsquerdo + " / " + ticksDireito);
                telemetry.addData("Sinal encoder E / D", sinal(ticksEsquerdo) + " / " +
                    sinal(ticksDireito));
                telemetry.addData("IMU (+ esquerda)", MarechalConfig.format(
                    "%+.1f graus", anguloAcumulado));
                if (!paginaGiro)
                    telemetry.addData("Fita: distancia digitada", distanciaCm + " cm");
                telemetry.addData("Movimento", mover ? "X SEGURADO" :
                    x && exigirSoltarX ? "SOLTE X E APERTE NOVAMENTE" : "PARADO");
                telemetry.addData("Situacao", situacao);
                if (falhaImu != null)
                    telemetry.addData("BLOQUEADO: IMU", falhaImu);
                if (avisoArquivo != null)
                    telemetry.addData("AVISO ARQUIVO", avisoArquivo);
                telemetry.addLine("A zera; X move; Y registra; LB descarta; B 1 s salva.");
                telemetry.addLine("RB troca pagina. D-pad: cima/baixo +/-1 cm; dir/esq +/-10 cm.");
                telemetry.update();
                idle();
            }
        } finally {
            esquerdo.setPower(0);
            direito.setPower(0);
            esquerdo.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            direito.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        }
    }

    private static double zerar(DcMotor esquerdo, DcMotor direito, IMU imu) {
        esquerdo.setPower(0);
        direito.setPower(0);
        esquerdo.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        direito.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        esquerdo.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        direito.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        imu.resetYaw();
        double yaw = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES) *
            MarechalConfig.IMU_SINAL_YAW;
        if (!Double.isFinite(yaw)) throw new IllegalStateException("Yaw invalido");
        return yaw;
    }

    private static String sinal(int ticks) {
        return ticks > 0 ? "+" : ticks < 0 ? "-" : "0";
    }

    private static String valores(double esquerdo, double direito) {
        return Double.isFinite(esquerdo) && Double.isFinite(direito) ?
            MarechalConfig.format("%.1f / %.1f / %.1f", esquerdo, direito,
                (esquerdo + direito) / 2.0) : "NAO CALIBRADO";
    }
}
