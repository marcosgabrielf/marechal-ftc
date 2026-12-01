package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.IMU;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Dirija o percurso uma vez; X inicia e X termina e salva a gravacao. */
@TeleOp(name = "Marechal - Gravar Percurso", group = "Equipe")
public class MarechalGravarPercurso extends LinearOpMode {
    @Override
    public void runOpMode() throws InterruptedException {
        DcMotor esquerdo = hardwareMap.get(DcMotor.class, MarechalConfig.ESQUERDO);
        DcMotor direito = hardwareMap.get(DcMotor.class, MarechalConfig.DIREITO);
        esquerdo.setDirection(MarechalConfig.DIRECAO_ESQUERDO);
        direito.setDirection(MarechalConfig.DIRECAO_DIREITO);
        esquerdo.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        direito.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        esquerdo.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        direito.setZeroPowerBehavior(MarechalConfig.ZERO_TRACAO);
        esquerdo.setPower(0);
        direito.setPower(0);
        DcMotor coletor = hardwareMap.get(DcMotor.class, MarechalConfig.COLETOR);
        CRServo pux = hardwareMap.get(CRServo.class, MarechalConfig.PUX);
        MarechalLancador lancador = new MarechalLancador(
            hardwareMap.get(DcMotorEx.class, MarechalConfig.LANCADOR));
        coletor.setPower(0);
        pux.setPower(0);
        IMU imu = null;
        try {
            imu = hardwareMap.tryGet(IMU.class, MarechalConfig.IMU);
            if (imu != null && !imu.initialize(new IMU.Parameters(
                    new RevHubOrientationOnRobot(MarechalConfig.IMU_LOGO_FACING,
                        MarechalConfig.IMU_USB_FACING)))) imu = null;
        } catch (RuntimeException erro) { imu = null; }

        MarechalComandos comandos = new MarechalComandos();
        MarechalVibracao vibracao = new MarechalVibracao();
        MarechalTracao tracao = new MarechalTracao();
        int slot = 1;
        while (opModeInInit()) {
            telemetry.addData("Versao", MarechalConfig.VERSAO);
            comandos.atualizar(gamepad1, gamepad2);
            if (comandos.inverterFrente) {
                tracao.alternarFrente();
                vibracao.frenteInvertida(gamepad1);
            }
            if (comandos.slotAnterior)
                slot = Math.max(1, slot - 1);
            if (comandos.slotProximo)
                slot = Math.min(MarechalConfig.NUMERO_SLOTS, slot + 1);
            telemetry.addLine("GRAVAR: D-pad esquerda/direita escolhe o slot.");
            telemetry.addData("Slot selecionado", slot + " / " + MarechalConfig.NUMERO_SLOTS);
            telemetry.addData("Situacao", MarechalGravacao.existe(hardwareMap.appContext, slot)
                ? "OCUPADO: gravar substitui este slot" : "VAZIO");
            telemetry.addLine("START ativa; X comeca a gravar; X salva.");
            telemetry.addLine("Y por 0,4 s inverte a frente a qualquer momento.");
            telemetry.addLine("G2 A/B garra e RB desatolar: DESATIVADOS aqui.");
            telemetry.addData("Frente", tracao.frenteInvertida() ? "OPOSTA" : "PADRAO");
            telemetry.update();
            idle();
        }
        if (isStopRequested()) return;

        List<MarechalGravacao.Amostra> amostras = new ArrayList<MarechalGravacao.Amostra>();
        List<MarechalRelatorio.Amostra> relatorio =
            new ArrayList<MarechalRelatorio.Amostra>();
        List<String> resumo = new ArrayList<String>();
        boolean gravando = false;
        long inicioNs = 0;
        long ultimaAmostraNs = 0;
        int inicioEsquerdo = 0, inicioDireito = 0;
        String estado = "AGUARDANDO X PARA INICIAR";

        try {
            while (opModeIsActive()) {
                long agora = System.nanoTime();
                comandos.atualizar(gamepad1, gamepad2);
                if (comandos.inverterFrente) {
                    tracao.alternarFrente();
                    vibracao.frenteInvertida(gamepad1);
                }
                if (comandos.gravar) {
                    if (!gravando) {
                        amostras.clear();
                        relatorio.clear();
                        resumo.clear();
                        MarechalTracao novaTracao = new MarechalTracao();
                        if (tracao.frenteInvertida()) novaTracao.alternarFrente();
                        tracao = novaTracao;
                        inicioNs = agora;
                        ultimaAmostraNs = agora;
                        inicioEsquerdo = esquerdo.getCurrentPosition();
                        inicioDireito = direito.getCurrentPosition();
                        amostras.add(new MarechalGravacao.Amostra(0, 0, 0,
                            0, 0, false, lancador.alvo(), 0, 0));
                        try {
                            if (imu != null) imu.resetYaw();
                            adicionarRelatorio(relatorio, imu, 0, comandos,
                                0, 0, 0, 0, lancador, 0, 0);
                        } catch (RuntimeException erro) { relatorio.clear(); }
                        gravando = true;
                        estado = "GRAVANDO: DIRIJA O PERCURSO";
                    } else {
                        gravando = false;
                        esquerdo.setPower(0);
                        direito.setPower(0);
                        coletor.setPower(0);
                        pux.setPower(0);
                        lancador.atualizar(false);
                        estado = salvar(amostras, relatorio, resumo, imu, inicioNs, agora,
                            esquerdo.getCurrentPosition() - inicioEsquerdo,
                            direito.getCurrentPosition() - inicioDireito,
                            lancador.alvo(), slot);
                    }
                }

                if (gravando) {
                    double decorrido = (agora - inicioNs) / 1.0e9;
                    if (decorrido >= MarechalConfig.DURACAO_MAXIMA_GRAVACAO_S) {
                        gravando = false;
                        esquerdo.setPower(0);
                        direito.setPower(0);
                        coletor.setPower(0);
                        pux.setPower(0);
                        lancador.atualizar(false);
                        estado = salvar(amostras, relatorio, resumo, imu, inicioNs,
                            inicioNs + (long) (MarechalConfig.DURACAO_MAXIMA_GRAVACAO_S * 1.0e9),
                            esquerdo.getCurrentPosition() - inicioEsquerdo,
                            direito.getCurrentPosition() - inicioDireito,
                            lancador.alvo(), slot);
                    } else {
                        if (comandos.lancadorMais) lancador.ajustarAlvo(1);
                        if (comandos.lancadorMenos) lancador.ajustarAlvo(-1);
                        tracao.atualizar(comandos.andar,
                            comandos.girar, comandos.preciso);
                        esquerdo.setPower(tracao.esquerda());
                        direito.setPower(tracao.direita());
                        boolean atirar = comandos.atirar;
                        lancador.atualizar(atirar);
                        double coletorPedido = comandos.potenciaColetor();
                        double puxPedido = coletorPedido;
                        coletor.setPower(coletorPedido);
                        pux.setPower(puxPedido > 0 && !lancador.pronto() ? 0 :
                            puxPedido * MarechalConfig.PUX_POTENCIA);
                        if (agora - ultimaAmostraNs >= MarechalConfig.INTERVALO_AMOSTRA_NS) {
                            int ticksE = esquerdo.getCurrentPosition() - inicioEsquerdo;
                            int ticksD = direito.getCurrentPosition() - inicioDireito;
                            amostras.add(new MarechalGravacao.Amostra(decorrido,
                                tracao.esquerda(), tracao.direita(),
                                ticksE, ticksD,
                                atirar, lancador.alvo(), coletorPedido, puxPedido));
                            try {
                                adicionarRelatorio(relatorio, imu, decorrido, comandos,
                                    tracao.esquerda(), tracao.direita(), ticksE, ticksD,
                                    lancador, pux.getPower(), coletor.getPower());
                            } catch (RuntimeException erro) { relatorio.clear(); }
                            ultimaAmostraNs = agora;
                        }
                    }
                } else {
                    esquerdo.setPower(0);
                    direito.setPower(0);
                    coletor.setPower(0);
                    pux.setPower(0);
                    lancador.atualizar(false);
                }
                vibracao.atualizarLancador(gamepad2, lancador.pronto());

                telemetry.addData("Estado", estado);
                telemetry.addData("Slot", slot);
                telemetry.addData("Frente", tracao.frenteInvertida() ?
                    "OPOSTA (Y alterna)" : "PADRAO (Y alterna)");
                if (resumo.isEmpty()) {
                    telemetry.addLine("Controle 1: esquerdo frente/re, direito vira.");
                    telemetry.addLine("X: comecar / terminar e salvar");
                    telemetry.addLine("Y: segure 0,4 s; vale antes, durante e depois.");
                    telemetry.addLine("Controle 2: RT lancador, LT alimenta, LB reverte, DPAD +/-50.");
                    telemetry.addLine("G2 A/B garra e RB desatolar: DESATIVADOS aqui.");
                } else telemetry.addLine("X: nova gravacao; resumo alterna a cada 4 s.");
                telemetry.addData("Lancador", MarechalConfig.format(
                    "%d alvo / %.0f atual / %s",
                    lancador.alvo(), lancador.velocidade(), lancador.estado()));
                if (gravando) {
                    telemetry.addData("Tempo gravado", MarechalConfig.format(
                        "%.1f / %.0f s",
                        Math.min((agora - inicioNs) / 1.0e9,
                            MarechalConfig.DURACAO_MAXIMA_GRAVACAO_S),
                        MarechalConfig.DURACAO_MAXIMA_GRAVACAO_S));
                }
                if (!resumo.isEmpty()) {
                    telemetry.addLine(">>> RESUMO DOS TRECHOS <<<");
                    int pagina = (int) ((System.nanoTime() / 4_000_000_000L) %
                        ((resumo.size() + 3) / 4));
                    int primeiro = pagina * 4;
                    telemetry.addData("Pagina", (pagina + 1) + " / " +
                        ((resumo.size() + 3) / 4));
                    for (int i = primeiro; i < Math.min(primeiro + 4, resumo.size()); i++)
                        telemetry.addLine(resumo.get(i));
                }
                telemetry.update();
                idle();
            }
        } finally {
            esquerdo.setPower(0);
            direito.setPower(0);
            coletor.setPower(0);
            pux.setPower(0);
            lancador.parar();
        }
    }

    private String salvar(List<MarechalGravacao.Amostra> amostras,
                          List<MarechalRelatorio.Amostra> relatorio,
                          List<String> resumo, IMU imu,
                          long inicioNs, long fimNs, int ticksEsquerdo,
                          int ticksDireito, int alvoLancador, int slot) {
        double duracao = Math.min(MarechalConfig.DURACAO_MAXIMA_GRAVACAO_S,
            (fimNs - inicioNs) / 1.0e9);
        amostras.add(new MarechalGravacao.Amostra(duracao, 0, 0,
            ticksEsquerdo, ticksDireito, false, alvoLancador, 0, 0));
        try {
            MarechalGravacao.Trajeto trajeto = new MarechalGravacao.Trajeto(amostras, duracao);
            MarechalGravacao.salvar(hardwareMap.appContext, trajeto, slot);
            String estado = MarechalConfig.format("SLOT %d SALVO: %.1f s.", slot, duracao);
            try {
                double yaw = lerYaw(imu, relatorio);
                relatorio.add(new MarechalRelatorio.Amostra(duracao, 0, 0, 0, 0,
                    ticksEsquerdo, ticksDireito, yaw, alvoLancador, 0,
                    false, false, 0, 0, false));
                MarechalCalibracao.Dados calibracao;
                try { calibracao = MarechalCalibracao.carregar(hardwareMap.appContext); }
                catch (IOException erro) { calibracao = MarechalCalibracao.padrao(); }
                resumo.addAll(MarechalRelatorio.linhas(relatorio,
                    MarechalRelatorio.trechos(relatorio), calibracao,
                    trajeto.polaridadeEsquerda, trajeto.polaridadeDireita));
                MarechalRelatorio.salvar(slot, relatorio, resumo);
                estado += " CSV E TRECHOS SALVOS.";
            } catch (IOException erro) {
                estado += " AVISO: relatorios nao salvos: " + erro.getMessage();
            } catch (RuntimeException erro) {
                estado += " AVISO: falha nos relatorios: " + erro.getClass().getSimpleName();
            }
            return estado;
        } catch (IOException erro) {
            return "NAO SALVO: " + erro.getMessage();
        }
    }

    private static void adicionarRelatorio(List<MarechalRelatorio.Amostra> amostras,
                                           IMU imu, double tempo, MarechalComandos comandos,
                                           double potenciaE, double potenciaD,
                                           int ticksE, int ticksD, MarechalLancador lancador,
                                           double pux, double coletor) {
        amostras.add(new MarechalRelatorio.Amostra(tempo, comandos.andar,
            comandos.girar, potenciaE, potenciaD, ticksE, ticksD,
            lerYaw(imu, amostras), lancador.alvo(), lancador.velocidade(),
            comandos.atirar, comandos.coletar, pux, coletor, lancador.pronto()));
    }

    private static double lerYaw(IMU imu, List<MarechalRelatorio.Amostra> amostras) {
        if (imu == null) return Double.NaN;
        try {
            double bruto = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES) *
                MarechalConfig.IMU_SINAL_YAW;
            if (!Double.isFinite(bruto)) return Double.NaN;
            if (amostras.isEmpty()) return bruto;
            double anterior = amostras.get(amostras.size() - 1).yaw;
            if (!Double.isFinite(anterior)) return bruto;
            double delta = bruto - anterior;
            while (delta > 180) delta -= 360;
            while (delta < -180) delta += 360;
            return anterior + delta;
        } catch (RuntimeException erro) { return Double.NaN; }
    }
}
