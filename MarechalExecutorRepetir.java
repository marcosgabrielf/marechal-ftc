package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import java.util.ArrayList;
import java.util.List;

/** Reproduz o slot e coordena as pausas que nao fazem parte do tempo gravado. */
final class MarechalExecutorRepetir {
    private static final class Tiro {
        final int numero;
        final double inicio, fim, extraPlanejado;
        final double potenciaPux, potenciaColetor;
        final boolean emMovimento;
        final boolean precisaRetomarRumo;
        MarechalTracaoRepetir.Pose antesDaMira;
        double espera, alimentacao;
        String mira = "PENDENTE", alimentador = "PENDENTE";
        boolean ignorarAlimentacao;

        Tiro(int numero, List<MarechalGravacao.Amostra> amostras, int indice,
             double extraPlanejado) {
            this.numero = numero;
            this.extraPlanejado = extraPlanejado;
            inicio = amostras.get(indice).tempo;
            boolean movimento = false;
            MarechalGravacao.Amostra ultima = amostras.get(indice);
            while (indice < amostras.size() - 1 && amostras.get(indice).pedeTiro()) {
                MarechalGravacao.Amostra a = amostras.get(indice++);
                ultima = a;
                movimento |= rodaEmMovimento(a) || rodaEmMovimento(amostras.get(indice));
            }
            fim = amostras.get(indice).tempo;
            potenciaPux = ultima.pux * MarechalConfig.PUX_POTENCIA;
            potenciaColetor = ultima.coletor;
            emMovimento = movimento;
            boolean retomar = false;
            for (int i = indice; i < amostras.size() && !retomar; i++)
                retomar = rodaEmMovimento(amostras.get(i)) || amostras.get(i).pedeTiro();
            precisaRetomarRumo = retomar;
        }

        private static boolean rodaEmMovimento(MarechalGravacao.Amostra a) {
            return Math.max(Math.abs(a.esquerda), Math.abs(a.direita)) >
                MarechalConfig.REPETIR_POTENCIA_PARADA;
        }

        String linha() {
            return MarechalConfig.format(
                "Tiro %d @ %.2f s | mira: %s | alimentador: %s | ligado %.2f / %.2f s | esperou %.2f s",
                numero, inicio, mira, alimentador, alimentacao,
                fim - inicio + extraPlanejado, espera);
        }
    }

    private final LinearOpMode modo;
    private final DcMotor esquerdo, direito, coletor;
    private final CRServo pux;
    private final MarechalLancador lancador;
    private AprilTagProcessor tags;
    private final String alianca;
    private final int slot;
    private final long prazo;
    private final MarechalGravacao.Trajeto trajeto;
    private final MarechalTracaoRepetir tracao;
    private final List<Tiro> tiros = new ArrayList<Tiro>();
    private double tempoPercurso, totalAlimentado;
    private long ultimaTelemetria;
    private boolean perdeuAlimentacao;

    MarechalExecutorRepetir(LinearOpMode modo, DcMotor esquerdo, DcMotor direito,
                           DcMotor coletor, CRServo pux, MarechalLancador lancador,
                           MarechalImu imu, AprilTagProcessor tags, String alianca, int slot,
                           MarechalGravacao.Trajeto trajeto, MarechalCalibracao.Dados calibracao,
                           long prazo) {
        this.modo = modo;
        this.esquerdo = esquerdo;
        this.direito = direito;
        this.coletor = coletor;
        this.pux = pux;
        this.lancador = lancador;
        this.tags = tags;
        this.alianca = alianca;
        this.slot = slot;
        this.trajeto = trajeto;
        this.prazo = prazo;
        tracao = new MarechalTracaoRepetir(esquerdo, direito, imu, trajeto, calibracao);
    }

    String executar() {
        List<MarechalGravacao.Amostra> amostras = trajeto.amostras;
        int indice = 0, ultimaAmostra = amostras.size() - 1;
        Tiro tiro = null;
        boolean pulsoAlimentador = false, esperando = false, manterRumoFinal = false;
        long anterior = System.nanoTime();
        try {
            while (true) {
                long agora = Math.min(System.nanoTime(), prazo);
                double intervalo = Math.max(0, agora - anterior) / 1e9;
                anterior = agora;
                if (esperando) tiro.espera += intervalo;
                else tempoPercurso = Math.min(trajeto.duracao, tempoPercurso + intervalo);
                if (pulsoAlimentador) {
                    tiro.alimentacao += intervalo;
                    totalAlimentado += intervalo;
                }
                if (!ativo()) return fimInterrompido();

                // Nao pule uma borda de tiro mesmo se este ciclo atrasar.
                while (indice < ultimaAmostra && amostras.get(indice + 1).tempo <= tempoPercurso) {
                    boolean eraTiro = amostras.get(indice).pedeTiro();
                    double marco = amostras.get(++indice).tempo;
                    while (indice < ultimaAmostra && amostras.get(indice + 1).tempo == marco) indice++;
                    if (eraTiro != amostras.get(indice).pedeTiro()) {
                        tempoPercurso = marco;
                        break;
                    }
                }
                MarechalGravacao.Amostra a = amostras.get(indice);
                if (tiro != null && (!a.pedeTiro() || tempoPercurso >= tiro.fim)) {
                    if (tiro.extraPlanejado > 0 && !tiro.ignorarAlimentacao) {
                        String falha = alimentarExtra(tiro);
                        if (falha != null) return falha;
                    }
                    pux.setPower(0);
                    if (!tiro.ignorarAlimentacao) tiro.alimentador = "CONCLUIDO";
                    if (tiro.antesDaMira != null) {
                        if (tiro.precisaRetomarRumo) {
                            String falha = retornarDaMira(tiro, a);
                            if (falha != null) return falha;
                        } else manterRumoFinal = true;
                    }
                    tiro = null;
                    pulsoAlimentador = false;
                    esperando = false;
                    anterior = System.nanoTime();
                }
                if (tempoPercurso >= trajeto.duracao || indice == ultimaAmostra) {
                    return perdeuAlimentacao ? "CONCLUIDO COM FALHA DE ALIMENTACAO" : "CONCLUIDO";
                }

                lancador.definirAlvo(a.alvoLancador);
                lancador.atualizar(a.lancadorAtivo);

                if (a.pedeTiro() && tiro == null) {
                    double extra = slot == 2 && tiros.isEmpty() ?
                        MarechalConfig.REPETIR_SLOT_2_ALIMENTACAO_EXTRA_S : 0;
                    tiro = new Tiro(tiros.size() + 1, amostras, indice, extra);
                    tiros.add(tiro);
                    String falha = prepararMira(tiro, a);
                    if (!ativo()) return fimInterrompido();
                    if (falha != null) return falha;
                    anterior = System.nanoTime();
                    lancador.atualizar(true);
                }
                if (!ativo()) return fimInterrompido();
                if (tiro != null && !tiro.ignorarAlimentacao && !lancador.pronto()) {
                    if (lancador.estado().startsWith("ENCODER SEM SINAL")) {
                        tiro.alimentador = "FALHA ENCODER DO LANCADOR";
                        tiro.ignorarAlimentacao = true;
                    } else if (tiro.espera >= MarechalConfig.REPETIR_LIMITE_ESPERA_TIRO_S) {
                        tiro.alimentador = "LIMITE DE ESPERA PELO LANCADOR";
                        tiro.ignorarAlimentacao = true;
                    }
                    perdeuAlimentacao |= tiro.ignorarAlimentacao;
                }

                esperando = tiro != null && !tiro.ignorarAlimentacao && !lancador.pronto();
                double potenciaPux = a.pux > 0 &&
                    (tiro == null || tiro.ignorarAlimentacao || esperando) ? 0 :
                    a.pux * MarechalConfig.PUX_POTENCIA;
                if (esperando || manterRumoFinal || (tiro != null && tiro.antesDaMira != null)) {
                    tracao.parar();
                } else {
                    MarechalGravacao.Amostra b = amostras.get(indice + 1);
                    double fracao = b.tempo <= a.tempo ? 0 :
                        Math.min(1, Math.max(0, (tempoPercurso - a.tempo) / (b.tempo - a.tempo)));
                    String falha = tracao.aplicar(a, b, fracao, System.nanoTime());
                    if (falha != null) return falha;
                }
                coletor.setPower(esperando || (tiro != null && tiro.ignorarAlimentacao) ?
                    0 : a.coletor);
                pux.setPower(potenciaPux);
                pulsoAlimentador = potenciaPux > 0;
                if (tiro != null && !tiro.ignorarAlimentacao)
                    tiro.alimentador = esperando ? "AGUARDANDO VELOCIDADE" : "ALIMENTANDO";
                mostrar(tiro, esperando ? "AGUARDANDO LANCADOR" : "REPRODUZINDO");
                modo.idle();
            }
        } finally {
            if (tiro != null && !tiro.ignorarAlimentacao &&
                    !"CONCLUIDO".equals(tiro.alimentador)) tiro.alimentador = "INTERROMPIDO";
            tracao.parar();
            coletor.setPower(0);
            pux.setPower(0);
            lancador.parar();
        }
    }

    /** Pausa o relogio da gravacao e prolonga apenas o tiro do slot 2. */
    private String alimentarExtra(Tiro tiro) {
        tracao.parar();
        long anterior = System.nanoTime();
        double esperaExtra = 0;
        coletor.setPower(0);
        pux.setPower(0);
        while (tiro.alimentacao < tiro.fim - tiro.inicio + tiro.extraPlanejado) {
            if (!ativo()) return fimInterrompido();
            long agora = System.nanoTime();
            double intervalo = Math.max(0, agora - anterior) / 1e9;
            anterior = agora;
            lancador.atualizar(true);
            if (lancador.pronto()) {
                coletor.setPower(tiro.potenciaColetor);
                pux.setPower(tiro.potenciaPux);
                tiro.alimentacao += intervalo;
                totalAlimentado += intervalo;
            } else {
                coletor.setPower(0);
                pux.setPower(0);
                esperaExtra += intervalo;
                tiro.espera += intervalo;
                if (esperaExtra >= MarechalConfig.REPETIR_LIMITE_ESPERA_TIRO_S ||
                        lancador.estado().startsWith("ENCODER SEM SINAL")) {
                    tiro.alimentador = "VELOCIDADE INSUFICIENTE NO EXTRA";
                    tiro.ignorarAlimentacao = true;
                    perdeuAlimentacao = true;
                    break;
                }
            }
            mostrar(tiro, "ALIMENTACAO EXTRA SLOT 2");
            modo.idle();
        }
        coletor.setPower(0);
        pux.setPower(0);
        return null;
    }

    private String prepararMira(Tiro tiro, MarechalGravacao.Amostra a) {
        if (tiro.emMovimento) tiro.mira = "RUMO GRAVADO (TIRO EM MOVIMENTO)";
        else if (tags == null) tiro.mira = "SEM CAMERA";
        else if (!MarechalTags.escolhida(alianca)) tiro.mira = "SEM ALIANCA";
        else {
            MarechalTracaoRepetir.Pose antes = tracao.pose();
            if (tiro.precisaRetomarRumo && !tracao.podeRestaurar(antes)) {
                tiro.mira = "SEM REFERENCIA PARA RETOMAR O RUMO";
                return null;
            }
            pararParaManobra();
            mostrar(tiro, "MIRANDO");
            tiro.mira = MarechalMira.alinhar(modo, esquerdo, direito, tags, alianca,
                MarechalConfig.MIRA_LIMITE_REPETIR_S, this::ativo,
                () -> lancador.atualizar(true), trajeto.temEncoders());
            if ("FALHA CAMERA".equals(tiro.mira)) tags = null;
            if ("RODA PARADA".equals(tiro.mira)) return "RODA PARADA DURANTE A MIRA";
            if (!ativo()) return fimInterrompido();
            tiro.antesDaMira = antes;
            if (!"OK".equals(tiro.mira)) return retornarDaMira(tiro, a);
        }
        return null;
    }

    private String retornarDaMira(Tiro tiro, MarechalGravacao.Amostra a) {
        pararParaManobra();
        mostrar(tiro, "RETOMANDO RUMO GRAVADO");
        String falha = tracao.restaurar(tiro.antesDaMira, modo, this::ativo,
            () -> lancador.atualizar(a.lancadorAtivo));
        if (!ativo()) return fimInterrompido();
        if (falha != null) return "FALHA AO RETOMAR RUMO: " + falha;
        tiro.antesDaMira = null;
        return null;
    }

    private void pararParaManobra() {
        tracao.parar();
        pux.setPower(0);
        coletor.setPower(0);
    }

    private boolean ativo() { return System.nanoTime() < prazo && modo.opModeIsActive(); }

    private String fimInterrompido() {
        return System.nanoTime() >= prazo ? "LIMITE AUTO 30 S" : "STOP";
    }

    private void mostrar(Tiro tiro, String fase) {
        long agora = System.nanoTime();
        if (agora - ultimaTelemetria < 100_000_000L) return;
        ultimaTelemetria = agora;
        modo.telemetry.addData("Auto Repetir", fase);
        modo.telemetry.addData("Percurso / total restante", MarechalConfig.format(
            "%.2f / %.2f s | %.2f s", tempoPercurso, trajeto.duracao,
            Math.max(0, prazo - agora) / 1e9));
        modo.telemetry.addData("Sensores", tracao.sensores());
        modo.telemetry.addData("Erros", tracao.erros());
        modo.telemetry.addData("Lancador", MarechalConfig.format("%.0f / %d ticks/s | %s",
            lancador.velocidade(), lancador.alvo(), lancador.estado()));
        if (tiro != null) modo.telemetry.addData("Tiro", tiro.linha());
        modo.telemetry.update();
    }

    List<String> relatorio(String resultado) {
        List<String> linhas = new ArrayList<String>();
        linhas.add("Resultado: " + resultado);
        linhas.add(MarechalConfig.format("Percurso reproduzido: %.2f / %.2f s",
            tempoPercurso, trajeto.duracao));
        linhas.add("Sensores de percurso: " + tracao.sensores());
        linhas.add("Ultimos erros: " + tracao.erros());
        linhas.add("Maiores erros absolutos: " + tracao.maximos());
        linhas.add(MarechalConfig.format("Alimentador ligado para tiro: %.2f s", totalAlimentado));
        for (Tiro tiro : tiros) linhas.add(tiro.linha());
        return linhas;
    }
}
