package org.firstinspires.ftc.teamcode;

import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import java.util.List;
import java.util.Locale;

/** Grupos BIOBUZZ do manual, secao 9.9, figura 9-17. */
final class MarechalTags {
    static final String AZUL = "BLUE";
    static final String VERMELHO = "RED";
    private static final String RED_SCORING = "RED SCORING";   // IDs 30-33
    private static final String RED_AUDIENCE = "RED AUDIENCE"; // IDs 34-37
    private static final String BLUE_AUDIENCE = "BLUE AUDIENCE"; // IDs 38-41
    private static final String BLUE_SCORING = "BLUE SCORING"; // IDs 42-45

    private MarechalTags() { }

    static boolean escolhida(String alianca) {
        return AZUL.equals(alianca) || VERMELHO.equals(alianca);
    }

    static String nomeAlianca(String alianca) {
        return AZUL.equals(alianca) ? "AZUL" :
            VERMELHO.equals(alianca) ? "VERMELHA" : "ALIAN\u00c7A N\u00c3O ESCOLHIDA";
    }

    static boolean alvoValido(AprilTagClusterDetection celula, String alianca) {
        if (!escolhida(alianca) || celula == null || celula.metadata == null ||
                celula.ftcPose == null || celula.metadata.name == null) return false;
        String nome = celula.metadata.name.trim().toUpperCase(Locale.US);
        boolean grupoCorreto = AZUL.equals(alianca) ?
            BLUE_AUDIENCE.equals(nome) || BLUE_SCORING.equals(nome) :
            RED_AUDIENCE.equals(nome) || RED_SCORING.equals(nome);
        return grupoCorreto && Double.isFinite(celula.ftcPose.roll) &&
            Math.abs(celula.ftcPose.roll) < 90.0;
    }

    static AprilTagClusterDetection melhorAlvo(List<AprilTagDetection> deteccoes,
                                                String alianca) {
        if (deteccoes == null) return null;
        AprilTagClusterDetection melhor = null;
        for (AprilTagDetection deteccao : deteccoes) {
            if (!(deteccao instanceof AprilTagClusterDetection)) continue;
            AprilTagClusterDetection celula = (AprilTagClusterDetection) deteccao;
            if (!alvoValido(celula, alianca)) continue;
            if (melhor == null || Math.abs(celula.ftcPose.bearing) <
                    Math.abs(melhor.ftcPose.bearing)) melhor = celula;
        }
        return melhor;
    }

    static String vistos(List<AprilTagDetection> deteccoes) {
        if (deteccoes == null || deteccoes.isEmpty()) return "NENHUMA";
        StringBuilder nomes = new StringBuilder();
        for (AprilTagDetection deteccao : deteccoes) {
            if (!(deteccao instanceof AprilTagClusterDetection)) continue;
            AprilTagClusterDetection grupo = (AprilTagClusterDetection) deteccao;
            String nome = grupo.metadata == null ? "SEM NOME" : grupo.metadata.name;
            if (nome == null) nome = "SEM NOME";
            if (nomes.length() > 0) nomes.append(" | ");
            nomes.append(nome).append(" (IDs ").append(ids(nome)).append(")");
        }
        return nomes.length() == 0 ? "NENHUMA" : nomes.toString();
    }

    private static String ids(String nomeOriginal) {
        String nome = nomeOriginal.trim().toUpperCase(Locale.US);
        if (RED_SCORING.equals(nome)) return "30-33";
        if (RED_AUDIENCE.equals(nome)) return "34-37";
        if (BLUE_AUDIENCE.equals(nome)) return "38-41";
        if (BLUE_SCORING.equals(nome)) return "42-45";
        return "DESCONHECIDOS";
    }
}
