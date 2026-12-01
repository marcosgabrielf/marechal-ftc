package org.firstinspires.ftc.teamcode;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

/** Le e salva calibracao de tracao separada dos percursos gravados. */
final class MarechalCalibracao {
    private static final String ARQUIVO = "marechal_calibracao_tracao_v1.properties";

    static final class Dados {
        final double metroEsquerdo, metroDireito, grauEsquerdo, grauDireito;
        final double variacaoMetroPct, variacaoGrauPct;
        final int medicoesMetro, medicoesGrau;

        Dados(double metroEsquerdo, double metroDireito,
              double grauEsquerdo, double grauDireito,
              double variacaoMetroPct, double variacaoGrauPct,
              int medicoesMetro, int medicoesGrau) {
            this.metroEsquerdo = metroEsquerdo;
            this.metroDireito = metroDireito;
            this.grauEsquerdo = grauEsquerdo;
            this.grauDireito = grauDireito;
            this.variacaoMetroPct = variacaoMetroPct;
            this.variacaoGrauPct = variacaoGrauPct;
            this.medicoesMetro = medicoesMetro;
            this.medicoesGrau = medicoesGrau;
        }

        Dados comMetro(double esquerdo, double direito, double variacao, int medicoes) {
            return new Dados(esquerdo, direito, grauEsquerdo, grauDireito,
                variacao, variacaoGrauPct, medicoes, medicoesGrau);
        }

        Dados comGrau(double esquerdo, double direito, double variacao, int medicoes) {
            return new Dados(metroEsquerdo, metroDireito, esquerdo, direito,
                variacaoMetroPct, variacao, medicoesMetro, medicoes);
        }
    }

    private MarechalCalibracao() { }

    static Dados padrao() {
        return new Dados(MarechalConfig.CALIBRAR_PADRAO_TICKS_POR_METRO,
            MarechalConfig.CALIBRAR_PADRAO_TICKS_POR_METRO,
            MarechalConfig.CALIBRAR_PADRAO_TICKS_POR_GRAU,
            MarechalConfig.CALIBRAR_PADRAO_TICKS_POR_GRAU, 0, 0, 0, 0);
    }

    static Dados carregar(Context contexto) throws IOException {
        File base = contexto.getFileStreamPath(ARQUIVO);
        recuperar(base);
        if (!base.exists()) return padrao();
        Properties propriedades = new Properties();
        FileInputStream entrada = new FileInputStream(base);
        try { propriedades.load(entrada); }
        finally { entrada.close(); }
        try {
            if (!"1".equals(propriedades.getProperty("versao")))
                throw new IOException("Versao de calibracao desconhecida.");
            Dados dados = new Dados(
                numero(propriedades, "metroEsquerdo"),
                numero(propriedades, "metroDireito"),
                numero(propriedades, "grauEsquerdo"),
                numero(propriedades, "grauDireito"),
                numero(propriedades, "variacaoMetroPct"),
                numero(propriedades, "variacaoGrauPct"),
                Integer.parseInt(propriedades.getProperty("medicoesMetro")),
                Integer.parseInt(propriedades.getProperty("medicoesGrau")));
            validar(dados);
            return dados;
        } catch (RuntimeException erro) {
            throw new IOException("Arquivo de calibracao invalido.", erro);
        }
    }

    static void salvar(Context contexto, Dados dados) throws IOException {
        validar(dados);
        File base = contexto.getFileStreamPath(ARQUIVO);
        File temporario = new File(base.getPath() + ".tmp");
        File reserva = new File(base.getPath() + ".bak");
        recuperar(base);
        Properties propriedades = new Properties();
        propriedades.setProperty("versao", "1");
        propriedades.setProperty("metroEsquerdo", Double.toString(dados.metroEsquerdo));
        propriedades.setProperty("metroDireito", Double.toString(dados.metroDireito));
        propriedades.setProperty("grauEsquerdo", Double.toString(dados.grauEsquerdo));
        propriedades.setProperty("grauDireito", Double.toString(dados.grauDireito));
        propriedades.setProperty("variacaoMetroPct", Double.toString(dados.variacaoMetroPct));
        propriedades.setProperty("variacaoGrauPct", Double.toString(dados.variacaoGrauPct));
        propriedades.setProperty("medicoesMetro", Integer.toString(dados.medicoesMetro));
        propriedades.setProperty("medicoesGrau", Integer.toString(dados.medicoesGrau));
        FileOutputStream saida = new FileOutputStream(temporario);
        try {
            propriedades.store(saida, "Marechal - calibracao de tracao v1");
            saida.getFD().sync();
        } finally { saida.close(); }
        try {
            if (base.exists()) {
                if (reserva.exists() && !reserva.delete())
                    throw new IOException("Nao foi possivel limpar a reserva anterior.");
                if (!base.renameTo(reserva))
                    throw new IOException("Nao foi possivel reservar a calibracao anterior.");
            }
            if (!temporario.renameTo(base))
                throw new IOException("Nao foi possivel concluir a calibracao.");
            if (reserva.exists()) reserva.delete();
        } finally {
            recuperar(base);
            if (temporario.exists()) temporario.delete();
        }
    }

    private static double numero(Properties propriedades, String chave) {
        return Double.parseDouble(propriedades.getProperty(chave));
    }

    private static void validar(Dados dados) throws IOException {
        if (!taxaValida(dados.metroEsquerdo, dados.medicoesMetro) ||
                !taxaValida(dados.metroDireito, dados.medicoesMetro) ||
                !taxaValida(dados.grauEsquerdo, dados.medicoesGrau) ||
                !taxaValida(dados.grauDireito, dados.medicoesGrau) ||
                !Double.isFinite(dados.variacaoMetroPct) || dados.variacaoMetroPct < 0 ||
                !Double.isFinite(dados.variacaoGrauPct) || dados.variacaoGrauPct < 0)
            throw new IOException("Valores de calibracao invalidos.");
    }

    private static boolean taxaValida(double taxa, int medicoes) {
        return medicoes == 0 ? Double.isNaN(taxa) :
            medicoes > 0 && Double.isFinite(taxa) && taxa > 0;
    }

    private static void recuperar(File base) throws IOException {
        File reserva = new File(base.getPath() + ".bak");
        if (!base.exists() && reserva.exists() && !reserva.renameTo(base))
            throw new IOException("Nao foi possivel recuperar a calibracao anterior.");
    }
}
