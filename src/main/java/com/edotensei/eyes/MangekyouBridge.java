package com.edotensei.eyes;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

/**
 * Ponte OPCIONAL (por reflexao, sem dependencia de compilacao) com o addon Mangekyou
 * (mod id "narutoto_mangekyou", pacote com.narutotoaddon.mangekyou).
 *
 * Os olhos Mangekyou extraidos (Itachi, Shisui, Madara, Sasuke) passam a conceder os IMPLANTES e, com eles,
 * todas as habilidades do Mangekyou (Amaterasu, Tsukuyomi, Izanagi/Izanami, Susanoo, Rewind, Time Stop...).
 * Retirar o olho retira so o implante que ESTE addon concedeu. Sem o Mangekyou instalado, nada aqui faz nada.
 */
public final class MangekyouBridge {
    private MangekyouBridge() {}

    public static final String MOD_ID = "narutoto_mangekyou";

    private static final String IMPLANTS_CLASS = "com.narutotoaddon.mangekyou.Implants";
    private static final String IMPLANT_CLASS = "com.narutotoaddon.mangekyou.Implant";
    private static final String CLIENT_STATE_CLASS = "com.narutotoaddon.mangekyou.ClientState";

    // Chaves de NBT do proprio Mangekyou (dados persistentes do jogador)
    private static final String TAG_EYES = "mkaddon_eyes";
    private static final String TAG_ACTIVE = "mkaddon_implant";
    private static final String TAG_BLIND_MASK = "mkaddon_blind_mask";

    /** Donos de olho que possuem implante no Mangekyou (o id do implante e o proprio dono). */
    private static final Set<String> OWNERS = Set.of("itachi", "shisui", "madara", "sasuke");

    private static Boolean loaded;

    /** O addon Mangekyou esta instalado? */
    public static boolean isLoaded() {
        if (loaded == null) {
            try {
                loaded = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
            } catch (Throwable t) {
                return false;
            }
        }
        return loaded;
    }

    // ------------------------------------------------------------------ olho -> implante

    /** Implante (id) que um olho concede, ou null. O Mangekyou Eterno vem dos olhos do Itachi, entao mantem o Itachi. */
    @Nullable
    public static String implantIdOf(@Nullable Eye eye) {
        if (eye == null) return null;
        if (eye.type == EyeType.MANGEKYO && OWNERS.contains(eye.owner)) return eye.owner;
        if (eye.type == EyeType.ETERNAL) return "itachi";
        return null;
    }

    private static Set<String> desired(PlayerEyes eyes) {
        Set<String> out = new LinkedHashSet<>();
        String l = implantIdOf(eyes.left);
        String r = implantIdOf(eyes.right);
        if (l != null) out.add(l);
        if (r != null) out.add(r);
        return out;
    }

    private static List<String> parse(String csv) {
        List<String> out = new ArrayList<>();
        if (csv == null) return out;
        for (String s : csv.split(",")) {
            String id = s.trim();
            if (!id.isEmpty() && !out.contains(id)) out.add(id);
        }
        return out;
    }

    // ------------------------------------------------------------------ reflexao (servidor)

    private static boolean resolved;
    private static boolean ok;
    private static Method byId;
    private static Method apply;
    private static Method syncImplant;

    private static synchronized boolean resolve() {
        if (resolved) return ok;
        resolved = true;
        try {
            Class<?> implants = Class.forName(IMPLANTS_CLASS);
            Class<?> implant = Class.forName(IMPLANT_CLASS);
            byId = implant.getMethod("byId", String.class);
            apply = implants.getMethod("apply", ServerPlayer.class, implant);
            syncImplant = implants.getMethod("sync", ServerPlayer.class);
            ok = true;
        } catch (Throwable t) {
            ok = false;
        }
        return ok;
    }

    @Nullable
    private static Object implantObject(String id) {
        try {
            return byId.invoke(null, id);
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean applyImplant(ServerPlayer player, Object implant) {
        try {
            Object result = apply.invoke(null, player, implant);
            return result instanceof Boolean && (Boolean) result;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void syncToClients(ServerPlayer player) {
        try {
            syncImplant.invoke(null, player);
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------ sincronizacao

    /**
     * Deixa os implantes do Mangekyou coerentes com os olhos instalados: concede o implante de cada olho Mangekyou
     * (Itachi / Shisui / Madara / Sasuke) e retira os que ESTE addon concedeu e nao tem mais olho correspondente.
     * Barato: so mexe no Mangekyou quando ha diferenca. Cegueira do Mangekyou: enquanto cego, nao entram implantes novos
     * (regra do proprio Mangekyou); quem cura e {@link #onInstalled}.
     */
    public static void sync(ServerPlayer player, PlayerEyes eyes) {
        if (!isLoaded() || !resolve()) return;
        Set<String> desired = desired(eyes);
        Set<String> granted = new LinkedHashSet<>(parse(eyes.grantedImplants));
        if (desired.isEmpty() && granted.isEmpty()) return;

        CompoundTag data = player.getPersistentData();
        List<String> current = parse(data.getString(TAG_EYES));
        String active = data.getString(TAG_ACTIVE);
        if (!active.isEmpty() && !current.contains(active)) current.add(active); // saves antigos so tinham o olho ativo

        boolean grantedChanged = false;

        // 1) retira o que este addon concedeu e nao esta mais nos olhos
        boolean removed = false;
        for (String id : new ArrayList<>(granted)) {
            if (desired.contains(id)) continue;
            granted.remove(id);
            grantedChanged = true;
            if (current.remove(id)) removed = true;
        }
        if (removed) {
            data.putString(TAG_EYES, String.join(",", current));
            String act = data.getString(TAG_ACTIVE);
            if (!current.contains(act)) {
                if (current.isEmpty()) data.remove(TAG_ACTIVE);
                else data.putString(TAG_ACTIVE, current.get(0));
            }
            syncToClients(player);
        }

        // 2) concede o que os olhos pedem (o proprio Mangekyou cuida de jutsus, barra, som e sincronizacao)
        boolean blind = (data.getInt(TAG_BLIND_MASK) & 3) != 0;
        if (!blind) {
            for (String id : desired) {
                if (current.contains(id)) continue;
                Object implant = implantObject(id);
                if (implant == null) continue;
                if (applyImplant(player, implant)) {
                    current.add(id);
                    granted.add(id);
                    grantedChanged = true;
                }
            }
        }

        if (grantedChanged) {
            eyes.grantedImplants = String.join(",", granted);
            eyes.save(player);
        }
    }

    /**
     * Chamado logo depois de instalar um olho. Se o jogador esta cego (Izanagi/Izanami do Mangekyou) e o olho e o
     * Mangekyou do MESMO personagem que causou a cegueira, o Mangekyou devolve a visao (mesma regra dos itens dele).
     */
    public static void onInstalled(ServerPlayer player, PlayerEyes eyes, Eye incoming) {
        if (!isLoaded() || !resolve()) return;
        String id = implantIdOf(incoming);
        if (id == null) return;
        CompoundTag data = player.getPersistentData();
        if ((data.getInt(TAG_BLIND_MASK) & 3) == 0) return;
        boolean had = parse(data.getString(TAG_EYES)).contains(id);
        Object implant = implantObject(id);
        if (implant == null) return;
        if (applyImplant(player, implant) && !had) {
            Set<String> granted = new LinkedHashSet<>(parse(eyes.grantedImplants));
            granted.add(id);
            eyes.grantedImplants = String.join(",", granted);
            eyes.save(player);
        }
    }

    // ------------------------------------------------------------------ cliente (render)

    private static boolean clientResolved;
    private static boolean clientOk;
    private static Method csGet;
    private static Method csBlind;
    private static Method csBlindOwner;
    private static Field implantIdField;

    private static synchronized boolean resolveClient() {
        if (clientResolved) return clientOk;
        clientResolved = true;
        try {
            Class<?> state = Class.forName(CLIENT_STATE_CLASS);
            Class<?> implant = Class.forName(IMPLANT_CLASS);
            csGet = state.getMethod("get", UUID.class);
            csBlind = state.getMethod("blind", UUID.class);
            csBlindOwner = state.getMethod("blindOwner", UUID.class);
            implantIdField = implant.getField("id");
            clientOk = true;
        } catch (Throwable t) {
            clientOk = false;
        }
        return clientOk;
    }

    @Nullable
    private static String idOf(@Nullable Object implant) {
        if (implant == null) return null;
        try {
            Object id = implantIdField.get(implant);
            return id == null ? null : id.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Implante ativo do jogador no cliente (o que o Mangekyou usa para desenhar), ou null. */
    @Nullable
    public static String clientImplantId(UUID player) {
        if (!isLoaded() || !resolveClient()) return null;
        try {
            return idOf(csGet.invoke(null, player));
        } catch (Throwable t) {
            return null;
        }
    }

    /** Mascara de cegueira (bit 1 = olho esquerdo, bit 2 = olho direito). */
    public static int clientBlind(UUID player) {
        if (!isLoaded() || !resolveClient()) return 0;
        try {
            Object value = csBlind.invoke(null, player);
            return value instanceof Integer ? (Integer) value : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Implante cujo Izanagi/Izanami causou a cegueira atual, ou null. */
    @Nullable
    public static String clientBlindOwnerId(UUID player) {
        if (!isLoaded() || !resolveClient()) return null;
        try {
            return idOf(csBlindOwner.invoke(null, player));
        } catch (Throwable t) {
            return null;
        }
    }

    // ------------------------------------------------------------------ habilidades (usadas pelos revividos)

    private static boolean fireResolved;
    private static Method placeAroundMethod;

    /** Planta o fogo preto do Amaterasu do Mangekyou ao redor de um ponto. false se o Mangekyou nao esta presente. */
    public static boolean placeBlackFire(ServerLevel level, BlockPos pos, int radius) {
        if (!isLoaded()) return false;
        try {
            if (!fireResolved) {
                fireResolved = true;
                placeAroundMethod = Class.forName("com.narutotoaddon.mangekyou.BlackFire")
                        .getMethod("placeAround", ServerLevel.class, BlockPos.class, int.class);
            }
            if (placeAroundMethod == null) return false;
            Object planted = placeAroundMethod.invoke(null, level, pos, radius);
            return planted instanceof Integer && (Integer) planted > 0;
        } catch (Throwable t) {
            return false;
        }
    }
}
