package org.firstinspires.ftc.teamcode;

/** Mistura de aceleracao e curva para os dois motores de tracao. */
final class MarechalTracao {
    private double limite = MarechalConfig.TRACAO_INICIAL;
    private boolean frenteInvertida;
    private double esquerda;
    private double direita;
    private long ultimoTempoNs;

    void atualizar(double joystickEsquerdoY, double joystickDireitoX,
                   boolean modoPreciso) {
        // Apenas Y do esquerdo e X do direito: diagonais leves nao alteram o comando.
        double acelerador = curva(-joystickEsquerdoY, 0.15) * limite;
        if (frenteInvertida) acelerador = -acelerador;
        double giro = curva(joystickDireitoX, 0.25) * limite * 0.75;
        if (modoPreciso) {
            acelerador *= 0.55;
            giro *= 0.55;
        }

        double alvoEsquerda = acelerador + giro;
        double alvoDireita = acelerador - giro;
        double maior = Math.max(Math.abs(alvoEsquerda), Math.abs(alvoDireita));
        if (maior > limite) {
            alvoEsquerda *= limite / maior;
            alvoDireita *= limite / maior;
        }

        aplicarAlvo(alvoEsquerda, alvoDireita);
    }

    void atualizarMira(double alvoEsquerda, double alvoDireita) {
        esquerda = alvoEsquerda;
        direita = alvoDireita;
        ultimoTempoNs = System.nanoTime();
    }

    void pararMira() {
        esquerda = 0;
        direita = 0;
        ultimoTempoNs = System.nanoTime();
    }

    double esquerda() { return esquerda; }
    double direita() { return direita; }
    double limite() { return limite; }
    boolean frenteInvertida() { return frenteInvertida; }

    void alternarFrente() {
        frenteInvertida = !frenteInvertida;
    }

    void ajustarLimite(int direcao) {
        limite = Math.max(MarechalConfig.TRACAO_MINIMA,
            Math.min(MarechalConfig.TRACAO_MAXIMA,
                Math.round((limite + direcao * MarechalConfig.TRACAO_PASSO) * 100.0) / 100.0));
    }

    private void aplicarAlvo(double alvoEsquerda, double alvoDireita) {
        long agora = System.nanoTime();
        double intervalo = ultimoTempoNs == 0 ? 0.04 :
            Math.min(0.10, Math.max(0.0, (agora - ultimoTempoNs) / 1.0e9));
        ultimoTempoNs = agora;
        esquerda = aproximar(esquerda, alvoEsquerda, intervalo);
        direita = aproximar(direita, alvoDireita, intervalo);
    }

    private static double curva(double entrada, double pesoCubico) {
        double valor = Math.abs(entrada);
        if (valor <= MarechalConfig.TRACAO_ZONA_MORTA) return 0.0;
        double ajustado = (valor - MarechalConfig.TRACAO_ZONA_MORTA) /
            (1.0 - MarechalConfig.TRACAO_ZONA_MORTA);
        double suave = (1.0 - pesoCubico) * ajustado +
            pesoCubico * ajustado * ajustado * ajustado;
        return Math.copySign(suave, entrada);
    }

    private static double aproximar(double atual, double alvo, double intervalo) {
        double taxa = Math.abs(alvo) < Math.abs(atual) ?
            MarechalConfig.TRACAO_DESACELERACAO_S :
            MarechalConfig.TRACAO_ACELERACAO_S;
        double passo = taxa * intervalo;
        if (alvo > atual) return Math.min(alvo, atual + passo);
        return Math.max(alvo, atual - passo);
    }
}
