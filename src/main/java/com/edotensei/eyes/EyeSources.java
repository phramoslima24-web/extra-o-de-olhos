package com.edotensei.eyes;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Quais cadaveres possuem quais olhos. Para suportar um novo cla/Dojutsu basta acrescentar uma linha em
 * {@link #register}. Cadaveres que nao estao aqui NAO permitem extracao.
 */
public final class EyeSources {
    private EyeSources() {}

    /** Olhos que um tipo de ninja possui: tipo, dono (textura do Mangekyou) e quais lados existem. */
    public record Source(EyeType type, String owner, boolean left, boolean right) {
        public boolean has(EyeSide side) {
            return side == EyeSide.LEFT ? left : right;
        }
    }

    private static final Map<String, Source> SOURCES = new HashMap<>();

    private static void register(String entityId, EyeType type, String owner, boolean left, boolean right) {
        SOURCES.put(entityId, new Source(type, owner, left, right));
    }

    static {
        // Cla Uchiha
        register("narutoto:uchiha_npc_1", EyeType.SHARINGAN, "", true, true);
        register("narutoto:uchiha_npc_2", EyeType.SHARINGAN, "", true, true);
        register("narutoto:uchiha_npc_3", EyeType.SHARINGAN, "", true, true);
        register("narutoto:itachi_npc", EyeType.MANGEKYO, "itachi", true, true);
        register("narutoto:sasuke_npc", EyeType.MANGEKYO, "sasuke", true, true);
        // Kakashi so tem o Sharingan no olho esquerdo
        register("narutoto:kakashi_npc", EyeType.SHARINGAN, "", true, false);
        register("narutoto:kakashi_test_npc", EyeType.SHARINGAN, "", true, false);
        // Cla Hyuga
        register("narutoto:hyuga_npc", EyeType.BYAKUGAN, "", true, true);
        register("narutoto:neji_npc", EyeType.BYAKUGAN, "", true, true);
        // Pain (Nagato): Rinnegan
        register("narutoto:pain_npc", EyeType.RINNEGAN, "pain", true, true);
        // Hokages revividos/mortos do Edo Tensei que possuem Mangekyou
        register("edotensei:madara", EyeType.MANGEKYO, "madara", true, true);
        register("edotensei:shisui", EyeType.MANGEKYO, "shisui", true, true);
    }

    @Nullable
    public static Source get(String entityId) {
        return SOURCES.get(entityId);
    }
}
