package org.firstinspires.ftc.teamcode;

/** Identidade e largada dos percursos gravados. O numero e o arquivo nao mudam. */
final class MarechalSlots {
    private static final String[] NOMES = {
        "", "AZUL D1 - alinhado com a cesta",
        "AZUL F1 - encostado no lado da equipe",
        "AZUL D6 - alinhado com a cesta",
        "VERMELHO C6 - alinhado com a cesta",
        "VERMELHO C1 - alinhado com a cesta",
        "VERMELHO A6 - encostado no lado da equipe"
    };

    private MarechalSlots() { }

    static String nome(int slot) {
        return slot >= 1 && slot < NOMES.length ? NOMES[slot] :
            "LIVRE - largada nao definida";
    }

    static String alianca(int slot) {
        if (slot >= 1 && slot <= 3) return MarechalTags.AZUL;
        if (slot >= 4 && slot <= 6) return MarechalTags.VERMELHO;
        return "";
    }
}
