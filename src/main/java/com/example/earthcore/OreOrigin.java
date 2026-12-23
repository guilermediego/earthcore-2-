package com.example.earthcore;

import java.util.Set;

// Decide se um minério pode sair numa dimensão. Sem classes do Minecraft, para poder ser testada isoladamente.
final class OreOrigin {
    private OreOrigin() {}

    /**
     * @param dimension  dimensão da máquina
     * @param marked     origem definida pelas tags earthcore:synth/*, ou null
     * @param generated  dimensões cuja geração de mundo coloca o minério (vazio = desconhecido)
     * @param ground     dimensões indicadas pelas tags c:ores_in_ground/* (vazio = sem tag)
     */
    static <D> boolean allowed(D dimension, D marked, Set<D> generated, Set<D> ground) {
        if (marked != null) {
            return dimension.equals(marked);
        }
        if (!generated.isEmpty()) {
            return generated.contains(dimension);
        }
        return ground.isEmpty() || ground.contains(dimension);
    }
}
