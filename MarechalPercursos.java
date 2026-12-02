package org.firstinspires.ftc.teamcode;

/** Edite aqui os percursos. Cada linha executavel e um passo, na ordem escrita.
 * Exemplo: para mudar "passo 3: 89 cm", altere o numero da terceira linha
 * da variante escolhida para ANDAR(89, NORMAL).
 * Positivo em ANDAR = frente; negativo = re. Positivo em GIRAR = esquerda.
 * A mesma lista serve para azul e vermelho: posicione o robo no ponto
 * correspondente, com a orientacao rodada em 180 graus.
 */
final class MarechalPercursos {
    enum Velocidade { LENTA, NORMAL }
    enum Tipo { ANDAR, GIRAR, ATIRAR, ESPERAR }

    static final class Passo {
        final Tipo tipo;
        final double valor;
        final Velocidade velocidade;
        final int alvo;
        private Passo(Tipo tipo, double valor, Velocidade velocidade, int alvo) {
            this.tipo = tipo;
            this.valor = valor;
            this.velocidade = velocidade;
            this.alvo = alvo;
        }
        String descricao() {
            if (tipo == Tipo.ANDAR) return MarechalConfig.format("ANDAR %+.0f cm %s",
                valor, velocidade);
            if (tipo == Tipo.GIRAR) return MarechalConfig.format("GIRAR %+.0f graus", valor);
            if (tipo == Tipo.ATIRAR) return MarechalConfig.format(
                "ATIRAR %.1f s @ %d ticks/s", valor, alvo);
            return MarechalConfig.format("ESPERAR %.1f s", valor);
        }
    }

    static Passo ANDAR(double cm, Velocidade velocidade) {
        return new Passo(Tipo.ANDAR, cm, velocidade, 0);
    }
    static Passo GIRAR(double graus) {
        return new Passo(Tipo.GIRAR, graus, null, 0);
    }
    static Passo ATIRAR(double alimentarSegundos) {
        return ATIRAR(alimentarSegundos, MarechalConfig.LANCADOR_ALVO_INICIAL);
    }
    static Passo ATIRAR(double alimentarSegundos, int ticksPorSegundo) {
        return new Passo(Tipo.ATIRAR, alimentarSegundos, null, ticksPorSegundo);
    }
    static Passo ESPERAR(double segundos) {
        return new Passo(Tipo.ESPERAR, segundos, null, 0);
    }

    // VARIANTE 1 - preencha com movimentos medidos. Vazia = autonomo parado.
    static final Passo[] VARIANTE_1 = {
        // ANDAR(89, Velocidade.NORMAL), // exemplo de passo de tracao
        // GIRAR(90),                    // exemplo: esquerda
        // ATIRAR(0.8),                  // exemplo: alvo padrao 1250
    };

    // VARIANTES 2 e 3 - mesmo formato, ainda sem trajeto medido.
    static final Passo[] VARIANTE_2 = { };
    static final Passo[] VARIANTE_3 = { };

    // VARIANTE 4 - ensaio da mira e do lancador, sem deslocamento.
    // Primeiro teste sem bolinhas, de frente para a tag.
    static final Passo[] VARIANTE_4 = {
        ATIRAR(10.0, 1250),
    };

    // VARIANTE 5 - ensaio curto em area livre, sem lancador.
    // Testar primeiro um passo por vez em "Marechal - Testar Percurso".
    static final Passo[] VARIANTE_5 = {
        ANDAR(20, Velocidade.LENTA),
        GIRAR(30),
        GIRAR(-30),
        ANDAR(-20, Velocidade.LENTA),
    };

    private MarechalPercursos() { }

    static Passo[] variante(int numero) {
        Passo[] passos;
        switch (numero) {
            case 1: passos = VARIANTE_1; break;
            case 2: passos = VARIANTE_2; break;
            case 3: passos = VARIANTE_3; break;
            case 4: passos = VARIANTE_4; break;
            case 5: passos = VARIANTE_5; break;
            default: throw new IllegalArgumentException("Variante de 1 a 5.");
        }
        return passos;
    }

    static String validar(Passo[] passos) {
        if (passos == null || passos.length == 0 ||
                passos.length > MarechalConfig.PASSO_MAXIMO)
            return "PERCURSO AUSENTE/CORROMPIDO";
        for (Passo passo : passos) {
            if (passo == null || passo.tipo == null || !Double.isFinite(passo.valor))
                return "PERCURSO AUSENTE/CORROMPIDO";
            if (passo.tipo == Tipo.ANDAR && (passo.velocidade == null ||
                    Math.abs(passo.valor) > 500.0) ||
                passo.tipo == Tipo.GIRAR && Math.abs(passo.valor) > 360.0 ||
                passo.tipo == Tipo.ATIRAR && (passo.valor <= 0 ||
                    passo.valor > MarechalConfig.PASSO_ALIMENTACAO_MAX_S ||
                    passo.alvo < MarechalConfig.LANCADOR_ALVO_MINIMO ||
                    passo.alvo > MarechalConfig.LANCADOR_ALVO_MAXIMO) ||
                passo.tipo == Tipo.ESPERAR &&
                    (passo.valor < 0 || passo.valor > MarechalConfig.AUTO_LIMITE_TOTAL_S))
                return "PERCURSO AUSENTE/CORROMPIDO";
        }
        return null;
    }

    static double estimarSegundos(Passo[] passos) {
        double soma = 0;
        for (Passo passo : passos) {
            if (passo.tipo == Tipo.ANDAR) soma += Math.min(18.0, Math.max(2.0,
                Math.abs(passo.valor) / (passo.velocidade == Velocidade.LENTA ?
                    12.0 : 25.0) + MarechalConfig.PASSO_RETA_TEMPO_EXTRA_S));
            else if (passo.tipo == Tipo.GIRAR) soma += Math.min(10.0,
                Math.max(2.0, Math.abs(passo.valor) / 45.0 + 2.0));
            else if (passo.tipo == Tipo.ATIRAR) soma +=
                MarechalConfig.PASSO_LIMITE_MIRA_S +
                MarechalConfig.PASSO_LIMITE_PRONTO_S + passo.valor;
            else soma += passo.valor;
        }
        return soma;
    }
}
