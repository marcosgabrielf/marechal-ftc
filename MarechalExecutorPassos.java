package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.IMU;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;

/** Executa uma lista de passos tanto no teste quanto em um autonomo futuro. */
final class MarechalExecutorPassos {
    interface Permissao { boolean ativo(); }

    static final class Resultado {
        final int numero;
        final String planejado, status;
        final double cm, graus, segundos, erro, alimentacaoS;
        Resultado(int numero, String planejado, String status,
                  double cm, double graus, double segundos, double erro,
                  double alimentacaoS) {
            this.numero = numero;
            this.planejado = planejado;
            this.status = status;
            this.cm = cm;
            this.graus = graus;
            this.segundos = segundos;
            this.erro = erro;
            this.alimentacaoS = alimentacaoS;
        }
        String linha() {
            String distancia = Double.isFinite(cm) ? MarechalConfig.format("%+.1f cm", cm) :
                "sem calibracao";
            String angulo = Double.isFinite(graus) ?
                MarechalConfig.format("%+.1f graus", graus) : "sem IMU";
            String base = MarechalConfig.format("%d | %s | medido %s, %s, %.2f s",
                numero, planejado, distancia, angulo, segundos);
            if (planejado.startsWith("ATIRAR")) base += MarechalConfig.format(
                " (alimentacao %.2f s)", alimentacaoS);
            String desvio = Double.isFinite(erro) ? MarechalConfig.format("%+.1f %s",
                erro,
                planejado.startsWith("ANDAR") ? "cm" :
                    planejado.startsWith("GIRAR") ? "graus" : "s") : "indisponivel";
            return base + " | erro " + desvio + " | " + status;
        }
    }

    private final LinearOpMode modo;
    private final DcMotor esquerdo, direito, coletor;
    private final CRServo pux;
    private final MarechalLancador lancador;
    private final IMU imu;
    private final AprilTagProcessor tags;
    private final String alianca;
    private final MarechalCalibracao.Dados calibracao;
    private final long prazoFinalNs;
    private double yawAnterior = Double.NaN, yawAcumulado;
    private double ultimaAlimentacaoS;

    MarechalExecutorPassos(LinearOpMode modo, DcMotor esquerdo, DcMotor direito,
                           DcMotor coletor, CRServo pux, MarechalLancador lancador,
                           IMU imu, AprilTagProcessor tags, String alianca,
                           MarechalCalibracao.Dados calibracao) {
        this(modo, esquerdo, direito, coletor, pux, lancador, imu, tags,
            alianca, calibracao, Long.MAX_VALUE);
    }

    MarechalExecutorPassos(LinearOpMode modo, DcMotor esquerdo, DcMotor direito,
                           DcMotor coletor, CRServo pux, MarechalLancador lancador,
                           IMU imu, AprilTagProcessor tags, String alianca,
                           MarechalCalibracao.Dados calibracao, long prazoFinalNs) {
        this.modo = modo;
        this.esquerdo = esquerdo;
        this.direito = direito;
        this.coletor = coletor;
        this.pux = pux;
        this.lancador = lancador;
        this.imu = imu;
        this.tags = tags;
        this.alianca = alianca;
        this.calibracao = calibracao;
        this.prazoFinalNs = prazoFinalNs;
    }

    List<Resultado> executar(MarechalPercursos.Passo[] passos, int primeiro,
                             int ultimo, Permissao permissao) {
        List<Resultado> resultados = new ArrayList<Resultado>();
        long inicioTotal = System.nanoTime();
        yawAnterior = Double.NaN;
        yawAcumulado = 0;
        try {
            for (int i = primeiro; i <= ultimo && i < passos.length; i++) {
                if (!podeContinuar(permissao, inicioTotal)) break;
                Resultado resultado;
                try { resultado = executarPasso(passos[i], i + 1, permissao, inicioTotal); }
                catch (RuntimeException erro) {
                    resultado = new Resultado(i + 1, passos[i].descricao(),
                        "FALHA: " + erro.getClass().getSimpleName(),
                        Double.NaN, Double.NaN, 0, Double.NaN, 0);
                }
                resultados.add(resultado);
                parar();
                if (!resultado.status.startsWith("OK")) break;
            }
        } finally { parar(); }
        return resultados;
    }

    private Resultado executarPasso(MarechalPercursos.Passo passo, int numero,
                                    Permissao permissao, long inicioTotal) {
        long inicio = System.nanoTime();
        ultimaAlimentacaoS = 0;
        int ticksE = esquerdo.getCurrentPosition(), ticksD = direito.getCurrentPosition();
        double yawInicial = yaw();
        String status;
        if (!Double.isFinite(passo.valor) ||
                (passo.tipo == MarechalPercursos.Tipo.ATIRAR ||
                    passo.tipo == MarechalPercursos.Tipo.ESPERAR) && passo.valor < 0 ||
                passo.tipo == MarechalPercursos.Tipo.ATIRAR &&
                    passo.valor > MarechalConfig.PASSO_ALIMENTACAO_MAX_S) {
            status = "PASSO INVALIDO";
        } else if (passo.tipo == MarechalPercursos.Tipo.ANDAR) {
            status = andar(passo, permissao, inicioTotal);
        } else if (passo.tipo == MarechalPercursos.Tipo.GIRAR) {
            status = girar(passo, permissao, inicioTotal);
        } else if (passo.tipo == MarechalPercursos.Tipo.ATIRAR) {
            status = atirar(passo, permissao, inicioTotal);
        } else {
            status = esperar(passo.valor, permissao, inicioTotal);
        }
        parar();
        double segundos = (System.nanoTime() - inicio) / 1e9;
        double graus = yaw() - yawInicial;
        if (!Double.isFinite(yawInicial)) graus = Double.NaN;
        double cm = distanciaCm(ticksE, ticksD, passo);
        double erro = passo.tipo == MarechalPercursos.Tipo.ANDAR ? passo.valor - cm :
            passo.tipo == MarechalPercursos.Tipo.GIRAR ? passo.valor - graus :
            passo.tipo == MarechalPercursos.Tipo.ATIRAR ?
                passo.valor - ultimaAlimentacaoS : passo.valor - segundos;
        return new Resultado(numero, passo.descricao(), status, cm, graus,
            segundos, erro, ultimaAlimentacaoS);
    }

    private String andar(MarechalPercursos.Passo passo, Permissao permissao,
                         long inicioTotal) {
        if (!calibrado()) return "BLOQUEADO: SEM CALIBRACAO DE DISTANCIA";
        if (passo.velocidade == null) return "PASSO INVALIDO: VELOCIDADE";
        if (Math.abs(passo.valor) <= MarechalConfig.PASSO_RETA_TOLERANCIA_CM)
            return "OK";
        long inicio = System.nanoTime();
        double limite = Math.min(18.0, Math.max(2.0,
            Math.abs(passo.valor) / (passo.velocidade == MarechalPercursos.Velocidade.LENTA ?
                12.0 : 25.0) + 2.0));
        double base = passo.velocidade == MarechalPercursos.Velocidade.LENTA ?
            MarechalConfig.PASSO_ANDAR_LENTO : MarechalConfig.PASSO_ANDAR_NORMAL;
        int inicioE = esquerdo.getCurrentPosition(), inicioD = direito.getCurrentPosition();
        int anteriorE = inicioE, anteriorD = inicioD;
        long verificarStall = inicio;
        double rumo = yaw();
        long erroRodasDesde = 0, erroAnguloDesde = 0;
        while (podeContinuar(permissao, inicioTotal)) {
            double tempo = (System.nanoTime() - inicio) / 1e9;
            if (tempo >= limite) return "TEMPO LIMITE";
            int atualE = esquerdo.getCurrentPosition(), atualD = direito.getCurrentPosition();
            double cmE = 100.0 * Math.abs(atualE - inicioE) / calibracao.metroEsquerdo;
            double cmD = 100.0 * Math.abs(atualD - inicioD) / calibracao.metroDireito;
            double avancou = (cmE + cmD) / 2.0;
            double restante = Math.abs(passo.valor) - avancou;
            if (restante <= MarechalConfig.PASSO_RETA_TOLERANCIA_CM) return "OK";
            long agoraNs = System.nanoTime();
            erroRodasDesde = inicioExcesso(erroRodasDesde,
                Math.abs(cmE - cmD) > MarechalConfig.PASSO_ERRO_RODAS_CM, agoraNs);
            if (persistente(erroRodasDesde, agoraNs)) return "ERRO DE RODA";
            double angulo = yaw();
            if (Double.isFinite(rumo) && !Double.isFinite(angulo)) return "FALHA IMU";
            erroAnguloDesde = inicioExcesso(erroAnguloDesde,
                Double.isFinite(rumo) && Math.abs(angulo - rumo) >
                    MarechalConfig.PASSO_ERRO_ANGULO_GRAUS, agoraNs);
            if (persistente(erroAnguloDesde, agoraNs)) return "ERRO DE ANGULO";
            if ((System.nanoTime() - verificarStall) / 1e9 >= MarechalConfig.PASSO_STALL_S) {
                if (Math.abs(atualE - anteriorE) < MarechalConfig.PASSO_STALL_TICKS ||
                        Math.abs(atualD - anteriorD) < MarechalConfig.PASSO_STALL_TICKS)
                    return "RODA PARADA";
                anteriorE = atualE; anteriorD = atualD;
                verificarStall = System.nanoTime();
            }
            double rampa = Math.min(1.0, Math.min(avancou + 2.0, restante) /
                MarechalConfig.PASSO_RAMPA_CM);
            double potencia = Math.max(MarechalConfig.PASSO_POTENCIA_MINIMA, base * rampa);
            // O sinal de avanco foi confirmado no modo Calibrar Ticks.
            double direcao = Math.signum(passo.valor) *
                MarechalConfig.CALIBRAR_SENTIDO_TRACAO;
            double correcao = Double.isFinite(rumo) && Double.isFinite(angulo) ?
                limitar((angulo - rumo) * MarechalConfig.PASSO_RETA_GANHO_IMU,
                    -MarechalConfig.PASSO_RETA_CORRECAO_MAX,
                    MarechalConfig.PASSO_RETA_CORRECAO_MAX) : 0;
            esquerdo.setPower(limitar(direcao * potencia + correcao, -1, 1));
            direito.setPower(limitar(direcao * potencia - correcao, -1, 1));
            mostrar(passo, tempo, avancou, angulo);
            modo.idle();
        }
        return fimInterrompido(inicioTotal);
    }

    private String girar(MarechalPercursos.Passo passo, Permissao permissao,
                         long inicioTotal) {
        if (imu == null || !Double.isFinite(yaw())) return "BLOQUEADO: SEM IMU";
        long inicio = System.nanoTime();
        double inicioYaw = yaw();
        double limite = Math.min(10.0, Math.max(2.0, Math.abs(passo.valor) / 45.0 + 2.0));
        int anteriorE = esquerdo.getCurrentPosition(), anteriorD = direito.getCurrentPosition();
        int inicioE = anteriorE, inicioD = anteriorD;
        long verificarStall = inicio;
        long erroRodasDesde = 0, erroAnguloDesde = 0;
        while (podeContinuar(permissao, inicioTotal)) {
            double tempo = (System.nanoTime() - inicio) / 1e9;
            if (tempo >= limite) return "TEMPO LIMITE";
            double medido = yaw() - inicioYaw;
            if (!Double.isFinite(medido)) return "FALHA IMU";
            double erro = passo.valor - medido;
            if (Math.abs(erro) <= MarechalConfig.PASSO_GIRO_TOLERANCIA_GRAUS)
                return "OK";
            int atualE = esquerdo.getCurrentPosition(), atualD = direito.getCurrentPosition();
            long agoraNs = System.nanoTime();
            if (calibrado()) {
                double cmE = 100.0 * Math.abs(atualE - inicioE) /
                    calibracao.metroEsquerdo;
                double cmD = 100.0 * Math.abs(atualD - inicioD) /
                    calibracao.metroDireito;
                erroRodasDesde = inicioExcesso(erroRodasDesde,
                    Math.abs(cmE - cmD) > MarechalConfig.PASSO_ERRO_RODAS_CM, agoraNs);
                if (persistente(erroRodasDesde, agoraNs)) return "ERRO DE RODA";
            }
            boolean anguloIncompativel = medido * Math.signum(passo.valor) <
                -MarechalConfig.PASSO_ERRO_ANGULO_GRAUS ||
                (medido - passo.valor) * Math.signum(passo.valor) >
                MarechalConfig.PASSO_ERRO_ANGULO_GRAUS;
            if (calibracao != null && calibracao.medicoesGrau > 0 &&
                    Double.isFinite(calibracao.grauEsquerdo) &&
                    Double.isFinite(calibracao.grauDireito)) {
                double encoderGraus = Math.signum(passo.valor) * 0.5 *
                    (Math.abs(atualE - inicioE) / calibracao.grauEsquerdo +
                     Math.abs(atualD - inicioD) / calibracao.grauDireito);
                anguloIncompativel |= Math.abs(encoderGraus - medido) >
                    MarechalConfig.PASSO_ERRO_ANGULO_GRAUS;
            }
            erroAnguloDesde = inicioExcesso(erroAnguloDesde,
                anguloIncompativel, agoraNs);
            if (persistente(erroAnguloDesde, agoraNs)) return "ERRO DE ANGULO";
            if ((System.nanoTime() - verificarStall) / 1e9 >= MarechalConfig.PASSO_STALL_S) {
                if (Math.abs(atualE - anteriorE) < MarechalConfig.PASSO_STALL_TICKS ||
                        Math.abs(atualD - anteriorD) < MarechalConfig.PASSO_STALL_TICKS)
                    return "RODA PARADA";
                anteriorE = atualE; anteriorD = atualD;
                verificarStall = System.nanoTime();
            }
            double potencia = limitar(Math.abs(erro) * MarechalConfig.PASSO_GIRO_GANHO,
                MarechalConfig.PASSO_GIRO_MINIMO, MarechalConfig.PASSO_GIRO_MAXIMO);
            esquerdo.setPower(-Math.signum(erro) * potencia);
            direito.setPower(Math.signum(erro) * potencia);
            mostrar(passo, tempo, 0, medido);
            modo.idle();
        }
        return fimInterrompido(inicioTotal);
    }

    private String atirar(MarechalPercursos.Passo passo, Permissao permissao,
                          long inicioTotal) {
        if (passo.alvo < MarechalConfig.LANCADOR_ALVO_MINIMO ||
                passo.alvo > MarechalConfig.LANCADOR_ALVO_MAXIMO)
            return "ALVO DE TICKS INVALIDO";
        String mira = alinhar(permissao, inicioTotal);
        if ("RODA PARADA".equals(mira)) return mira;
        if (!podeContinuar(permissao, inicioTotal))
            return fimInterrompido(inicioTotal);
        lancador.definirAlvo(passo.alvo);
        long inicio = System.nanoTime();
        while (podeContinuar(permissao, inicioTotal) &&
                (System.nanoTime() - inicio) / 1e9 < MarechalConfig.PASSO_LIMITE_PRONTO_S) {
            lancador.atualizar(true);
            if (lancador.pronto()) break;
            if (lancador.estado().startsWith("ENCODER SEM SINAL"))
                return "FALHA ENCODER LANCADOR";
            mostrar(passo, (System.nanoTime() - inicio) / 1e9,
                lancador.velocidade(), yaw());
            modo.idle();
        }
        if (!podeContinuar(permissao, inicioTotal))
            return fimInterrompido(inicioTotal);
        if (!lancador.pronto()) return "TEMPO LIMITE: LANCADOR NAO PRONTO";
        inicio = System.nanoTime();
        while (podeContinuar(permissao, inicioTotal) &&
                (System.nanoTime() - inicio) / 1e9 < passo.valor) {
            lancador.atualizar(true);
            coletor.setPower(MarechalConfig.COLETOR_POTENCIA);
            pux.setPower(MarechalConfig.PUX_POTENCIA);
            mostrar(passo, (System.nanoTime() - inicio) / 1e9,
                lancador.velocidade(), yaw());
            modo.idle();
        }
        ultimaAlimentacaoS = (System.nanoTime() - inicio) / 1e9;
        if (!podeContinuar(permissao, inicioTotal))
            return fimInterrompido(inicioTotal);
        return "OK".equals(mira) ? "OK" : "OK SEM MIRA: " + mira;
    }

    private String alinhar(Permissao permissao, long inicioTotal) {
        if (tags == null || !MarechalTags.escolhida(alianca)) return "SEM TAG";
        // Descarta qualquer resultado acumulado antes deste passo. A mira
        // depende exclusivamente das imagens recebidas depois de iniciar ATIRAR.
        try { tags.getFreshDetections(); }
        catch (RuntimeException erro) { return "FALHA CAMERA"; }
        long inicio = System.nanoTime(), ultimoPulso = 0;
        long ultimaImagemNs = 0;
        boolean viuTag = false;
        int anteriorE = esquerdo.getCurrentPosition(),
            anteriorD = direito.getCurrentPosition();
        long verificarStall = inicio;
        while (podeContinuar(permissao, inicioTotal) &&
                (System.nanoTime() - inicio) / 1e9 < MarechalConfig.PASSO_LIMITE_MIRA_S) {
            List<AprilTagDetection> novas;
            try { novas = tags.getFreshDetections(); }
            catch (RuntimeException erro) { pararRodas(); return "FALHA CAMERA"; }
            if (novas != null) {
                ultimaImagemNs = System.nanoTime();
                AprilTagClusterDetection alvo = MarechalTags.melhorAlvo(novas, alianca);
                if (alvo != null) {
                    viuTag = true;
                    double lateral = alvo.ftcPose.x * 2.54 +
                        MarechalConfig.MIRA_CAMERA_DIREITA_SAIDA_CM +
                        MarechalConfig.MIRA_BOCA_DIREITA_TAG_CM;
                    double frente = alvo.ftcPose.y * 2.54 -
                        MarechalConfig.MIRA_CAMERA_ATRAS_SAIDA_CM;
                    if (Double.isFinite(lateral) && Double.isFinite(frente) && frente > 0) {
                        double erro = Math.toDegrees(Math.atan2(-lateral, frente));
                        if (Math.abs(erro) <= MarechalConfig.MIRA_TOLERANCIA_GRAUS) {
                            pararRodas(); return "OK";
                        }
                        double potencia = limitar(Math.abs(erro) * MarechalConfig.MIRA_GANHO,
                            MarechalConfig.MIRA_GIRO_MINIMO,
                            MarechalConfig.MIRA_GIRO_MAXIMO);
                        esquerdo.setPower(erro > 0 ? -potencia : potencia);
                        direito.setPower(erro > 0 ? potencia : -potencia);
                        ultimoPulso = System.nanoTime();
                    }
                }
            }
            if (ultimoPulso == 0 || System.nanoTime() - ultimoPulso >
                    MarechalConfig.MIRA_PULSO_IMAGEM_NS) pararRodas();
            if (viuTag && System.nanoTime() - ultimaImagemNs >
                    MarechalConfig.MIRA_IMAGEM_MAXIMA_NS) {
                pararRodas();
                return "IMAGEM ANTIGA";
            }
            if (ultimoPulso != 0 && (System.nanoTime() - verificarStall) / 1e9 >=
                    MarechalConfig.PASSO_STALL_S) {
                int atualE = esquerdo.getCurrentPosition(),
                    atualD = direito.getCurrentPosition();
                if (Math.abs(atualE - anteriorE) < MarechalConfig.PASSO_STALL_TICKS ||
                        Math.abs(atualD - anteriorD) < MarechalConfig.PASSO_STALL_TICKS) {
                    pararRodas();
                    return "RODA PARADA";
                }
                anteriorE = atualE; anteriorD = atualD;
                verificarStall = System.nanoTime();
            }
            if (!viuTag && (System.nanoTime() - inicio) / 1e9 > 0.6) break;
            modo.idle();
        }
        pararRodas();
        return viuTag ? "LIMITE MIRA" : "SEM TAG";
    }

    private String esperar(double segundos, Permissao permissao, long inicioTotal) {
        long inicio = System.nanoTime();
        int inicioE = esquerdo.getCurrentPosition(),
            inicioD = direito.getCurrentPosition();
        double rumo = yaw();
        long erroRodasDesde = 0, erroAnguloDesde = 0;
        while (podeContinuar(permissao, inicioTotal) &&
                (System.nanoTime() - inicio) / 1e9 < segundos) {
            long agoraNs = System.nanoTime();
            int deltaE = Math.abs(esquerdo.getCurrentPosition() - inicioE);
            int deltaD = Math.abs(direito.getCurrentPosition() - inicioD);
            boolean rodaMoveu = calibrado() ?
                100.0 * deltaE / calibracao.metroEsquerdo >
                    MarechalConfig.PASSO_ERRO_RODAS_CM ||
                100.0 * deltaD / calibracao.metroDireito >
                    MarechalConfig.PASSO_ERRO_RODAS_CM :
                deltaE > MarechalConfig.PASSO_ERRO_RODAS_TICKS ||
                deltaD > MarechalConfig.PASSO_ERRO_RODAS_TICKS;
            erroRodasDesde = inicioExcesso(erroRodasDesde, rodaMoveu, agoraNs);
            if (persistente(erroRodasDesde, agoraNs)) return "ERRO DE RODA";
            double angulo = yaw();
            if (Double.isFinite(rumo) && !Double.isFinite(angulo)) return "FALHA IMU";
            erroAnguloDesde = inicioExcesso(erroAnguloDesde,
                Double.isFinite(rumo) && Math.abs(angulo - rumo) >
                    MarechalConfig.PASSO_ERRO_ANGULO_GRAUS, agoraNs);
            if (persistente(erroAnguloDesde, agoraNs)) return "ERRO DE ANGULO";
            mostrar(MarechalPercursos.ESPERAR(segundos),
                (System.nanoTime() - inicio) / 1e9, 0, angulo);
            modo.idle();
        }
        return podeContinuar(permissao, inicioTotal) ? "OK" :
            fimInterrompido(inicioTotal);
    }

    private void mostrar(MarechalPercursos.Passo passo, double tempo,
                         double medido, double angulo) {
        modo.telemetry.addData("PASSO", passo.descricao());
        modo.telemetry.addData("Tempo", MarechalConfig.format("%.1f s", tempo));
        modo.telemetry.addData("Medido", MarechalConfig.format("%.1f / %.1f", medido, angulo));
        modo.telemetry.update();
    }

    private boolean calibrado() {
        return calibracao != null && calibracao.medicoesMetro > 0 &&
            Double.isFinite(calibracao.metroEsquerdo) &&
            Double.isFinite(calibracao.metroDireito) &&
            calibracao.metroEsquerdo > 0 && calibracao.metroDireito > 0;
    }

    private double distanciaCm(int inicioE, int inicioD,
                               MarechalPercursos.Passo passo) {
        if (!calibrado()) return Double.NaN;
        double e = 100.0 * Math.abs(esquerdo.getCurrentPosition() - inicioE) /
            calibracao.metroEsquerdo;
        double d = 100.0 * Math.abs(direito.getCurrentPosition() - inicioD) /
            calibracao.metroDireito;
        if (passo.tipo == MarechalPercursos.Tipo.ANDAR)
            return Math.signum(passo.valor) * (e + d) / 2.0;
        // Em um giro, as rodas andam em sentidos opostos: estimativa de
        // translacao residual do centro, nao soma do percurso das rodas.
        return (e - d) / 2.0;
    }

    private double yaw() {
        if (imu == null) return Double.NaN;
        try {
            double atual = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES) *
                MarechalConfig.IMU_SINAL_YAW;
            if (!Double.isFinite(atual)) return Double.NaN;
            if (Double.isFinite(yawAnterior)) {
                double delta = atual - yawAnterior;
                while (delta > 180) delta -= 360;
                while (delta < -180) delta += 360;
                yawAcumulado += delta;
            }
            yawAnterior = atual;
            return yawAcumulado;
        } catch (RuntimeException erro) { return Double.NaN; }
    }

    private boolean podeContinuar(Permissao permissao, long inicioTotal) {
        return System.nanoTime() < prazoFinalNs &&
            modo.opModeIsActive() && permissao.ativo() &&
            (System.nanoTime() - inicioTotal) / 1e9 < MarechalConfig.PASSO_LIMITE_TOTAL_S;
    }

    private String fimInterrompido(long inicioTotal) {
        return System.nanoTime() >= prazoFinalNs ? "LIMITE AUTO 30 S" :
            (System.nanoTime() - inicioTotal) / 1e9 >=
            MarechalConfig.PASSO_LIMITE_TOTAL_S ? "LIMITE TOTAL 28 S" : "SOLTO / STOP";
    }

    private static long inicioExcesso(long anterior, boolean excedeu, long agoraNs) {
        return excedeu ? (anterior == 0 ? agoraNs : anterior) : 0;
    }

    private static boolean persistente(long desdeNs, long agoraNs) {
        return desdeNs != 0 && agoraNs - desdeNs >=
            MarechalConfig.PASSO_ERRO_PERSISTENCIA_NS;
    }

    void pararRodas() {
        esquerdo.setPower(0);
        direito.setPower(0);
    }

    void parar() {
        pararRodas();
        coletor.setPower(0);
        pux.setPower(0);
        lancador.atualizar(false);
    }

    static String salvarRelatorio(int variante, List<Resultado> resultados,
                                 double totalSegundos, boolean passoUnico) {
        return salvarRelatorio(variante, resultados, totalSegundos, passoUnico,
            MarechalConfig.PASSO_LIMITE_TOTAL_S);
    }

    static String salvarRelatorio(int variante, List<Resultado> resultados,
                                 double totalSegundos, boolean passoUnico,
                                 double limiteSegundos) {
        try {
            File pasta = new File(MarechalRelatorio.PASTA);
            if (!pasta.isDirectory() && !pasta.mkdirs())
                throw new IOException("Nao foi possivel criar pasta dos relatorios");
            File arquivo = new File(pasta, MarechalConfig.format(
                "passos_v%d_%s_%d.txt", variante, passoUnico ? "teste" : "lista",
                System.currentTimeMillis()));
            File temporario = new File(arquivo.getPath() + ".tmp");
            Writer saida = new OutputStreamWriter(new FileOutputStream(temporario), "UTF-8");
            try {
                saida.write(MarechalConfig.format(
                    "Variante %d | %s | %.2f / %.2f s\n",
                    variante, passoUnico ? "passo isolado" : "lista",
                    totalSegundos, limiteSegundos));
                for (Resultado r : resultados) saida.write(r.linha() + "\n");
                if (resultados.isEmpty()) saida.write("Nenhum passo executado.\n");
            } finally { saida.close(); }
            if (!temporario.renameTo(arquivo))
                throw new IOException("Nao foi possivel concluir o relatorio");
            return arquivo.getAbsolutePath();
        } catch (IOException erro) { return "FALHA RELATORIO: " + erro.getMessage(); }
        catch (RuntimeException erro) {
            return "FALHA RELATORIO: " + erro.getClass().getSimpleName();
        }
    }

    private static double limitar(double valor, double min, double max) {
        return Math.max(min, Math.min(max, valor));
    }
}
