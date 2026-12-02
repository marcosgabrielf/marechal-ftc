package org.firstinspires.ftc.teamcode;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;

/** Relatorio opcional; nunca participa do formato binario da gravacao. */
final class MarechalRelatorio {
    static final String PASTA = "/sdcard/FIRST/Marechal/relatorios";

    static final class Amostra {
        final double tempo, andar, girar, potenciaE, potenciaD, yaw;
        final int ticksE, ticksD, alvo;
        final double velocidade, pux, coletor;
        final boolean lancador, alimentacao, pronto;

        Amostra(double tempo, double andar, double girar,
                double potenciaE, double potenciaD, int ticksE, int ticksD,
                double yaw, int alvo, double velocidade, boolean lancador,
                boolean alimentacao, double pux, double coletor, boolean pronto) {
            this.tempo = tempo;
            this.andar = zonaMorta(andar);
            this.girar = zonaMorta(girar);
            this.potenciaE = potenciaE;
            this.potenciaD = potenciaD;
            this.ticksE = ticksE;
            this.ticksD = ticksD;
            this.yaw = yaw;
            this.alvo = alvo;
            this.velocidade = velocidade;
            this.lancador = lancador;
            this.alimentacao = alimentacao;
            this.pux = pux;
            this.coletor = coletor;
            this.pronto = pronto;
        }
    }

    static final class Trecho {
        final String tipo;
        final int inicio, fim;
        Trecho(String tipo, int inicio, int fim) {
            this.tipo = tipo;
            this.inicio = inicio;
            this.fim = fim;
        }
    }

    private MarechalRelatorio() { }

    private static double zonaMorta(double valor) {
        return Math.abs(valor) <= MarechalConfig.TRACAO_ZONA_MORTA ? 0 : valor;
    }

    private static String tipo(Amostra a) {
        // Os tipos sao definidos exclusivamente pelos comandos do operador.
        if (a.lancador || a.alimentacao) return "TIRO";
        if (a.andar != 0 && a.girar != 0) return "CURVA";
        if (a.andar != 0) return "RETA";
        if (a.girar != 0) return "GIRO";
        return "PARADO";
    }

    static List<Trecho> trechos(List<Amostra> amostras) {
        List<Trecho> brutos = new ArrayList<Trecho>();
        for (int i = 0; i + 1 < amostras.size(); i++) {
            String tipo = tipo(amostras.get(i));
            if (!brutos.isEmpty() && brutos.get(brutos.size() - 1).tipo.equals(tipo)) {
                Trecho anterior = brutos.remove(brutos.size() - 1);
                brutos.add(new Trecho(tipo, anterior.inicio, i + 1));
            } else brutos.add(new Trecho(tipo, i, i + 1));
        }
        List<Trecho> resultado = new ArrayList<Trecho>();
        for (Trecho trecho : brutos) {
            double duracao = amostras.get(trecho.fim).tempo -
                amostras.get(trecho.inicio).tempo;
            if (duracao + 1e-9 < MarechalConfig.RELATORIO_TRECHO_MINIMO_S) continue;
            if (!resultado.isEmpty() && resultado.get(resultado.size() - 1).tipo.equals(trecho.tipo)) {
                Trecho anterior = resultado.remove(resultado.size() - 1);
                resultado.add(new Trecho(trecho.tipo, anterior.inicio, trecho.fim));
            } else resultado.add(trecho);
        }
        return resultado;
    }

    static List<String> linhas(List<Amostra> amostras, List<Trecho> trechos,
                               MarechalCalibracao.Dados calibracao,
                               int polaridadeE, int polaridadeD) {
        List<String> linhas = new ArrayList<String>();
        boolean calibrado = calibracao != null && calibracao.medicoesMetro > 0 &&
            Double.isFinite(calibracao.metroEsquerdo) &&
            Double.isFinite(calibracao.metroDireito) &&
            calibracao.metroEsquerdo > 0 && calibracao.metroDireito > 0 &&
            polaridadeE != 0 && polaridadeD != 0;
        for (Trecho trecho : trechos) {
            Amostra a = amostras.get(trecho.inicio), b = amostras.get(trecho.fim);
            int deltaE = b.ticksE - a.ticksE, deltaD = b.ticksD - a.ticksD;
            double cm = calibrado ? 50.0 * (
                deltaE * polaridadeE / calibracao.metroEsquerdo +
                deltaD * polaridadeD / calibracao.metroDireito) : Double.NaN;
            double angulo = Double.isFinite(a.yaw) && Double.isFinite(b.yaw) ?
                b.yaw - a.yaw : Double.NaN;
            String deslocamento = calibrado ? MarechalConfig.format("%+.1f cm", cm) :
                MarechalConfig.format("ticks E/D %+d/%+d (sem calibracao)", deltaE, deltaD);
            String giro = Double.isFinite(angulo) ?
                MarechalConfig.format("%+.1f graus", angulo) : "sem IMU";
            String sugestao = calibrado ? MarechalConfig.format("%+d cm", Math.round(cm)) :
                MarechalConfig.format("ticks E/D %+d/%+d", deltaE, deltaD);
            if (Double.isFinite(angulo)) sugestao += MarechalConfig.format(
                ", %+d graus", arredondarAngulo(angulo));
            linhas.add(MarechalConfig.format(
                "%s %.2f-%.2f s | distancia %s | IMU %s | sugestao arredondada: %s",
                trecho.tipo, a.tempo, b.tempo, deslocamento, giro, sugestao));
        }
        return linhas;
    }

    private static long arredondarAngulo(double angulo) {
        long inteiro = Math.round(angulo);
        long proximo90 = Math.round(angulo / 90.0) * 90;
        if (Math.abs(angulo - proximo90) <= MarechalConfig.RELATORIO_ANGULO_PROXIMO_GRAUS &&
                Math.abs(proximo90) <= 180) return proximo90;
        return inteiro;
    }

    static void salvar(int slot, List<Amostra> amostras,
                       List<String> resumo) throws IOException {
        File pasta = new File(PASTA);
        if (!pasta.isDirectory() && !pasta.mkdirs())
            throw new IOException("Nao foi possivel criar " + PASTA);
        String prefixo = MarechalConfig.format("slot_%02d", slot);
        StringBuilder csv = new StringBuilder();
        csv.append("tempo_s,joystick_andar,joystick_girar,potencia_esq,potencia_dir,")
            .append("ticks_esq,ticks_dir,imu_graus,lancador_ativo,alvo_ticks_s,")
            .append("atual_ticks_s,lancador_pronto,alimentacao_pedida,pux_potencia,")
            .append("coletor_potencia\n");
        for (Amostra a : amostras) {
            csv.append(MarechalConfig.format("%.3f,%.4f,%.4f,%.4f,%.4f,%d,%d,",
                a.tempo, a.andar, a.girar, a.potenciaE, a.potenciaD, a.ticksE, a.ticksD));
            if (Double.isFinite(a.yaw)) csv.append(MarechalConfig.format("%.2f", a.yaw));
            csv.append(MarechalConfig.format(",%d,%d,%.1f,%d,%d,%.3f,%.3f\n",
                a.lancador ? 1 : 0, a.alvo, a.velocidade, a.pronto ? 1 : 0,
                a.alimentacao ? 1 : 0, a.pux, a.coletor));
        }
        StringBuilder texto = new StringBuilder();
        texto.append("Marechal - resumo do percurso, slot ").append(slot)
            .append(" | ").append(MarechalSlots.nome(slot)).append('\n');
        texto.append("Tipo pelos controles; trechos menores que 0,15 s ignorados.\n");
        texto.append("Distancia assinada no centro do robo; IMU: + esquerda.\n");
        texto.append("Sugestoes arredondadas sao informativas, nao passos autonomos.\n\n");
        if (resumo.isEmpty()) texto.append("Nenhum trecho de pelo menos 0,15 s.\n");
        for (String linha : resumo) texto.append(linha).append('\n');
        // Cada arquivo de texto e opcional e substituido apenas quando completo.
        escrever(new File(pasta, prefixo + "_amostras.csv"), csv.toString());
        escrever(new File(pasta, prefixo + "_trechos.txt"), texto.toString());
    }

    static String salvarRepeticao(int slot, String alianca, double segundos, List<String> linhas) {
        try {
            File pasta = new File(PASTA);
            if (!pasta.isDirectory() && !pasta.mkdirs())
                throw new IOException("Nao foi possivel criar " + PASTA);
            File arquivo = new File(pasta, MarechalConfig.format("repeticao_slot_%02d_%d.txt",
                slot, System.currentTimeMillis()));
            StringBuilder texto = new StringBuilder(MarechalConfig.format(
                "Marechal - Auto Repetir | slot %02d | %s | %s | %.2f s totais\n", slot,
                MarechalSlots.nome(slot), MarechalTags.nomeAlianca(alianca), segundos));
            for (String linha : linhas) texto.append(linha).append('\n');
            escrever(arquivo, texto.toString());
            return arquivo.getAbsolutePath();
        } catch (IOException | RuntimeException erro) {
            return "FALHA RELATORIO: " + erro.getMessage();
        }
    }

    private static void escrever(File destino, String conteudo) throws IOException {
        File temporario = new File(destino.getPath() + ".tmp");
        Writer saida = new OutputStreamWriter(new FileOutputStream(temporario), "UTF-8");
        try {
            saida.write(conteudo);
            saida.flush();
        } finally { saida.close(); }
        if (destino.exists() && !destino.delete())
            throw new IOException("Nao foi possivel substituir " + destino.getName());
        if (!temporario.renameTo(destino))
            throw new IOException("Nao foi possivel concluir " + destino.getName());
    }
}
