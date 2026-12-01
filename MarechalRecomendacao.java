package org.firstinspires.ftc.teamcode;

/** Interpola apenas entre pontos medidos, sem extrapolar. */
final class MarechalRecomendacao {
    static final class Resultado {
        final int ticks;
        final String estado;

        Resultado(int ticks, String estado) {
            this.ticks = ticks;
            this.estado = estado;
        }

        boolean disponivel() { return ticks > 0; }
    }

    private static final Resultado SEM_CALIBRACAO =
        new Resultado(0, "SEM CALIBRA\u00c7\u00c3O");

    private MarechalRecomendacao() { }

    static Resultado calcular(double distanciaPol) {
        if (!Double.isFinite(distanciaPol) || distanciaPol <= 0)
            return SEM_CALIBRACAO;
        double menorDistancia = Double.NEGATIVE_INFINITY;
        double maiorDistancia = Double.POSITIVE_INFINITY;
        double menorTicks = 0, maiorTicks = 0;
        double distanciaPontoMaisProximo = Double.POSITIVE_INFINITY;
        for (double[] ponto : MarechalConfig.MIRA_TABELA_DISTANCIA_TICKS) {
            if (ponto == null || ponto.length < 2 || !Double.isFinite(ponto[0]) ||
                    !Double.isFinite(ponto[1]) || ponto[0] <= 0 ||
                    ponto[1] < MarechalConfig.LANCADOR_ALVO_MINIMO ||
                    ponto[1] > MarechalConfig.LANCADOR_ALVO_MAXIMO) continue;
            double diferenca = Math.abs(distanciaPol - ponto[0]);
            distanciaPontoMaisProximo = Math.min(distanciaPontoMaisProximo, diferenca);
            if (diferenca < 1e-6)
                return new Resultado((int) Math.round(ponto[1]), "CALIBRADO");
            if (ponto[0] < distanciaPol && ponto[0] > menorDistancia) {
                menorDistancia = ponto[0];
                menorTicks = ponto[1];
            }
            if (ponto[0] > distanciaPol && ponto[0] < maiorDistancia) {
                maiorDistancia = ponto[0];
                maiorTicks = ponto[1];
            }
        }
        if (!Double.isFinite(menorDistancia) || !Double.isFinite(maiorDistancia))
            return SEM_CALIBRACAO;
        double fracao = (distanciaPol - menorDistancia) /
            (maiorDistancia - menorDistancia);
        int ticks = (int) Math.round(menorTicks + fracao * (maiorTicks - menorTicks));
        return new Resultado(ticks,
            distanciaPontoMaisProximo <= MarechalConfig.MIRA_FAIXA_CALIBRADA_POL ?
                "CALIBRADO" : "INTERPOLADO");
    }
}
