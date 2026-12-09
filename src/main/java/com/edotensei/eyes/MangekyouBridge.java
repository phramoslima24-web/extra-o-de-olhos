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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

/**
 * Ponte OPCIONAL (por reflexao, sem dependencia de compilacao) com o addon Mangekyou
 * (mod id "narutoto_mangekyou", pacote com.narutotoaddon.mangekyou).
 *
 * Os olhos Mangekyou/Eterno extraidos (Itachi, Shisui, Madara, Sasuke) concedem os IMPLANTES e, com eles, todas as
 * habilidades do Mangekyou (Amaterasu, Tsukuyomi, Izanagi/Izanami, Susanoo, Rewind, Time Stop...).
 * Os poderes sao PERMANENTES: depois de instalar o olho uma vez, retira-lo nao tira as habilidades. Elas so FUNCIONAM
 * enquanto o jogador estiver com o Mangekyou Sharingan ativo (o proprio addon Mangekyou recusa o uso com "need_mangekyou"
 * quando o estagio do dojutsu e menor que 2). Sem o Mangekyou instalado, nada aqui faz nada.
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
    private static final String TAG_AWAKENED = "mkaddon_awakened";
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

    /**
     * Implante (id) que um olho concede, ou null. O Mangekyou Eterno e de um personagem (Itachi, Shisui, Madara ou
     * Sasuke) e concede o implante dele; um Eterno sem dono conhecido (comando/saves antigos) mantem o Itachi.
     */
    @Nullable
    public static String implantIdOf(@Nullable Eye eye) {
        if (eye == null) return null;
        if (eye.type == EyeType.MANGEKYO && OWNERS.contains(eye.owner)) return eye.owner;
        if (eye.type == EyeType.ETERNAL) return OWNERS.contains(eye.owner) ? eye.owner : "itachi";
        return null;
    }

    /** O dono tem Mangekyou (e Mangekyou Eterno) proprio no addon Mangekyou? */
    public static boolean isOwner(@Nullable String owner) {
        return owner != null && OWNERS.contains(owner);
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
    private static Method grantBar;

    private static synchronized boolean resolve() {
        if (resolved) return ok;
        resolved = true;
        try {
            Class<?> implants = Class.forName(IMPLANTS_CLASS);
            Class<?> implant = Class.forName(IMPLANT_CLASS);
            byId = implant.getMethod("byId", String.class);
            apply = implants.getMethod("apply", ServerPlayer.class, implant);
            syncImplant = implants.getMethod("sync", ServerPlayer.class);
            grantBar = implants.getMethod("grantBar", ServerPlayer.class);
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

    /**
     * Concede o implante gravando direto nos dados do Mangekyou, SEM passar por Implants.apply: assim nunca aparece a
     * mensagem "voce ja possui o Mangekyou de..." (nem repete a cada tick) e nao ha como falhar e tentar de novo.
     */
    private static void addQuietly(ServerPlayer player, String id, boolean makeActive) {
        CompoundTag data = player.getPersistentData();
        List<String> list = parse(data.getString(TAG_EYES));
        if (!list.contains(id)) list.add(id);
        data.putString(TAG_EYES, String.join(",", list));
        if (makeActive || data.getString(TAG_ACTIVE).isEmpty()) data.putString(TAG_ACTIVE, id);
        data.putBoolean(TAG_AWAKENED, true);
        syncToClients(player);
        try {
            grantBar.invoke(null, player); // jutsus na barra do Narutoto (so se o Mangekyou estiver ativo)
        } catch (Throwable ignored) {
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
     * Tudo que precisa ter sido instalado ao menos uma vez para liberar o Rinne Sharingan: os 4 Mangekyous e o Rinnegan.
     * O Byakugan NAO e exigido (mas, se instalado, continua sendo registrado) e o Mangekyou do Obito tambem nao existe aqui.
     */
    private static final List<String> RINNE_REQUIREMENTS = List.of("itachi", "shisui", "madara", "sasuke", "rinnegan");

    /**
     * Poderes PERMANENTES: instalou um olho Mangekyou (Itachi / Shisui / Madara / Sasuke) uma vez e o implante do
     * Mangekyou, com todas as habilidades, fica para sempre, mesmo retirando o olho (elas so funcionam com o Mangekyou
     * Sharingan ativo). O mesmo registro libera o Rinne Sharingan quando os 4 Mangekyous e o Rinnegan ja foram
     * instalados alguma vez (Byakugan e Mangekyou do Obito sao opcionais / nao contam).
     * Cegueira do Mangekyou: enquanto cego, nao entram implantes novos (regra dele); quem cura e {@link #onInstalled}.
     */
    public static void sync(ServerPlayer player, PlayerEyes eyes) {
        if (!isLoaded() || !resolve()) return;
        Set<String> ever = new LinkedHashSet<>(parse(eyes.everEyes));
        boolean changed = false;
        for (String id : desired(eyes)) if (ever.add(id)) changed = true;
        if (eyes.has(EyeType.BYAKUGAN) && ever.add("byakugan")) changed = true;
        if (eyes.has(EyeType.RINNEGAN) && ever.add("rinnegan")) changed = true;

        CompoundTag data = player.getPersistentData();
        boolean blind = (data.getInt(TAG_BLIND_MASK) & 3) != 0;
        if (!blind) {
            List<String> current = parse(data.getString(TAG_EYES));
            String active = data.getString(TAG_ACTIVE);
            if (!active.isEmpty() && !current.contains(active)) current.add(active);
            for (String id : ever) {
                if (OWNERS.contains(id) && !current.contains(id)) {
                    addQuietly(player, id, false);
                    current.add(id);
                }
            }
            if (ever.containsAll(RINNE_REQUIREMENTS)) {
                if (!eyes.rinneUnlocked) {
                    eyes.rinneUnlocked = true;
                    changed = true;
                    addQuietly(player, "rinne", true);
                    player.sendSystemMessage(Component.translatable("message.edotensei.rinne_unlocked"));
                } else if (!current.contains("rinne")) {
                    addQuietly(player, "rinne", false);
                }
            }
        }
        if (changed) {
            eyes.everEyes = String.join(",", ever);
            eyes.save(player);
        }
    }

    /**
     * Chamado logo depois de instalar um olho.
     * <ul>
     *   <li>Se o jogador esta cego (Izanagi/Izanami do Mangekyou) e o olho e o Mangekyou do MESMO personagem que causou a
     *       cegueira, o Mangekyou devolve a visao (mesma regra dos itens dele).</li>
     *   <li>Senao, o personagem do olho instalado vira o implante ATIVO (como o implante por item fazia): o Susanoo e a
     *       aparencia passam a ser os dele. Os implantes anteriores e suas habilidades continuam.</li>
     * </ul>
     */
    public static void onInstalled(ServerPlayer player, PlayerEyes eyes, Eye incoming) {
        if (!isLoaded() || !resolve()) return;
        String id = implantIdOf(incoming);
        if (id == null) return;
        if ((player.getPersistentData().getInt(TAG_BLIND_MASK) & 3) == 0) {
            addQuietly(player, id, true);
            return;
        }
        Object implant = implantObject(id);
        if (implant != null) applyImplant(player, implant);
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
