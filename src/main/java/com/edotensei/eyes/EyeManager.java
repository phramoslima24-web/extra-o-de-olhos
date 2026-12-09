package com.edotensei.eyes;

import com.edotensei.EdoTenseiAddon;
import com.edotensei.entity.CorpseEntity;
import com.edotensei.entity.HokageEntity;
import com.edotensei.network.EyeProcedurePacket;
import com.edotensei.network.EyesSyncPacket;
import com.edotensei.network.ModNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Logica de SERVIDOR do sistema de olhos: extracao em cadaveres, retirada dos proprios olhos,
 * instalacao/substituicao e a ponte que liga/desliga os poderes originais do Narutoto.
 * Toda validacao acontece aqui; o cliente so envia pedidos.
 */
public final class EyeManager {
    private EyeManager() {}

    public static final int REMOVE_TICKS = 60;
    public static final String CORPSE_MASK_TAG = "edotensei_eyes_extracted";

    private static final Map<UUID, Removal> REMOVALS = new HashMap<>();

    private static final class Removal {
        final EyeSide side;
        int ticksLeft;

        Removal(EyeSide side, int ticksLeft) {
            this.side = side;
            this.ticksLeft = ticksLeft;
        }
    }

    // ------------------------------------------------------------------ sincronizacao

    public static void syncToSelfAndTrackers(ServerPlayer player, PlayerEyes eyes) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new EyesSyncPacket(player.getUUID(), eyes.left, eyes.right));
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        PlayerEyes eyes = PlayerEyes.load(target);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new EyesSyncPacket(target.getUUID(), eyes.left, eyes.right));
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static Component eyeName(Eye eye) {
        return Component.translatable("eye.edotensei." + eye.type.id);
    }

    private static Component sideName(EyeSide side) {
        return Component.translatable("eye_side.edotensei." + side.id);
    }

    // ------------------------------------------------------------------ extracao em cadaveres

    /** Retorna true se o evento de interacao deve ser consumido (o alvo e um cadaver). */
    public static boolean extractFromCorpse(ServerPlayer player, Entity corpse) {
        String entityId;
        int mask;
        if (corpse instanceof CorpseEntity c) {
            entityId = c.getEntityTypeId();
            mask = c.getExtractedEyes();
        } else if (corpse instanceof HokageEntity h && h.isDeadOrDying()) {
            // Hokages "convocados" por um jogador nao tem olhos para extrair (evita duplicacao)
            if (h.getOwnerUUID() != null) {
                player.displayClientMessage(Component.translatable("message.edotensei.eye_corpse_none"), true);
                return true;
            }
            entityId = EdoTenseiAddon.MODID + ":" + h.getKind().id;
            mask = h.getPersistentData().getInt(CORPSE_MASK_TAG);
        } else {
            return false;
        }
        if (corpse.isRemoved() || player.distanceToSqr(corpse) > 16.0D || !player.isAlive()) return true;

        EyeSources.Source source = EyeSources.get(entityId);
        if (source == null) {
            player.displayClientMessage(Component.translatable("message.edotensei.eye_corpse_none"), true);
            return true;
        }
        EyeSide picked = null;
        for (EyeSide side : EyeSide.values()) {
            int bit = 1 << side.ordinal();
            if (source.has(side) && (mask & bit) == 0) {
                picked = side;
                break;
            }
        }
        if (picked == null) {
            player.displayClientMessage(Component.translatable("message.edotensei.eye_corpse_done"), true);
            return true;
        }
        // Marca ANTES de entregar o item: a extracao e atomica no servidor e nao pode se repetir.
        mask |= 1 << picked.ordinal();
        if (corpse instanceof CorpseEntity c) c.setExtractedEyes(mask);
        else corpse.getPersistentData().putInt(CORPSE_MASK_TAG, mask);

        Eye eye = new Eye(source.type(), source.owner());
        giveOrDrop(player, EyeItems.create(eye));
        player.swing(InteractionHand.MAIN_HAND, true);
        if (corpse.level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(new Vector3f(0.65F, 0.02F, 0.02F), 1.2F),
                    corpse.getX(), corpse.getY() + 0.3D, corpse.getZ(), 18, 0.25D, 0.1D, 0.25D, 0.02D);
            level.playSound(null, corpse.getX(), corpse.getY(), corpse.getZ(), SoundEvents.SLIME_SQUISH,
                    SoundSource.PLAYERS, 1.0F, 0.7F);
            level.playSound(null, corpse.getX(), corpse.getY(), corpse.getZ(), SoundEvents.PLAYER_HURT,
                    SoundSource.PLAYERS, 0.4F, 1.4F);
        }
        player.displayClientMessage(Component.translatable("message.edotensei.eye_extracted", eyeName(eye)), true);
        return true;
    }

    // ------------------------------------------------------------------ retirar os proprios olhos

    public static boolean isRemoving(ServerPlayer player) {
        return REMOVALS.containsKey(player.getUUID());
    }

    public static void startRemoval(ServerPlayer player, EyeSide side) {
        if (!player.isAlive() || player.isSpectator()) return;
        if (REMOVALS.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.edotensei.eye_busy"), true);
            return;
        }
        PlayerEyes eyes = PlayerEyes.load(player);
        if (!eyes.initialized) {
            initialize(player, eyes);
            eyes = PlayerEyes.load(player);
        }
        if (eyes.get(side).type == EyeType.REMOVED) {
            player.displayClientMessage(Component.translatable("message.edotensei.eye_already_removed", sideName(side)), true);
            return;
        }
        REMOVALS.put(player.getUUID(), new Removal(side, REMOVE_TICKS));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, REMOVE_TICKS + 10, 2, false, false, true));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new EyeProcedurePacket(EyeProcedurePacket.START, side.ordinal(), REMOVE_TICKS));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    public static void cancelRemoval(ServerPlayer player) {
        Removal removal = REMOVALS.remove(player.getUUID());
        if (removal != null) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new EyeProcedurePacket(EyeProcedurePacket.CANCEL, removal.side.ordinal(), 0));
        }
    }

    /** Chamado a cada tick do servidor para cada jogador. */
    public static void tickRemoval(ServerPlayer player) {
        Removal removal = REMOVALS.get(player.getUUID());
        if (removal == null) return;
        if (!player.isAlive()) {
            REMOVALS.remove(player.getUUID());
            return;
        }
        removal.ticksLeft--;
        if (removal.ticksLeft % 8 == 0 && player.level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(new Vector3f(0.6F, 0.0F, 0.0F), 0.9F),
                    player.getX(), player.getEyeY() - 0.1D, player.getZ(), 4, 0.15D, 0.05D, 0.15D, 0.0D);
            level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.6F, 0.8F);
        }
        if (removal.ticksLeft <= 0) {
            REMOVALS.remove(player.getUUID());
            completeRemoval(player, removal.side);
        }
    }

    private static void completeRemoval(ServerPlayer player, EyeSide side) {
        PlayerEyes eyes = PlayerEyes.load(player);
        Eye eye = eyes.get(side);
        if (eye.type == EyeType.REMOVED) return; // ja removido: nunca gera item duplicado
        // Estado primeiro, item depois
        eyes.set(side, Eye.REMOVED);
        eyes.save(player);
        giveOrDrop(player, EyeItems.create(eye));
        enforce(player, eyes, true, false);
        syncToSelfAndTrackers(player, eyes);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new EyeProcedurePacket(EyeProcedurePacket.DONE, side.ordinal(), 0));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0F, 0.5F);
        player.displayClientMessage(Component.translatable("message.edotensei.eye_removed", sideName(side)), true);
    }

    // ------------------------------------------------------------------ instalar / substituir

    public static void install(ServerPlayer player, InteractionHand hand, EyeSide side) {
        if (!player.isAlive()) return;
        if (REMOVALS.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.edotensei.eye_busy"), true);
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        Eye incoming = EyeItems.describe(stack);
        if (incoming == null) return;
        PlayerEyes eyes = PlayerEyes.load(player);
        if (!eyes.initialized) {
            initialize(player, eyes);
            eyes = PlayerEyes.load(player);
        }
        Eye current = eyes.get(side);
        if (current.type != EyeType.REMOVED && current.equals(incoming)) {
            player.displayClientMessage(Component.translatable("message.edotensei.eye_same", sideName(side)), true);
            return;
        }
        // Consome o item ANTES de devolver o olho antigo (impede duplicacao)
        stack.shrink(1);
        eyes.set(side, incoming);
        eyes.save(player);
        if (current.type != EyeType.REMOVED) giveOrDrop(player, EyeItems.create(current));
        enforce(player, eyes, true, false);
        syncToSelfAndTrackers(player, eyes);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.displayClientMessage(Component.translatable("message.edotensei.eye_installed", eyeName(incoming), sideName(side)), true);
    }

    /** Usado pelo comando administrativo: define um olho diretamente. */
    public static void forceSet(ServerPlayer player, EyeSide side, Eye eye) {
        PlayerEyes eyes = PlayerEyes.load(player);
        if (!eyes.initialized) initialize(player, eyes);
        eyes = PlayerEyes.load(player);
        eyes.set(side, eye);
        eyes.save(player);
        enforce(player, eyes, true, false);
        syncToSelfAndTrackers(player, eyes);
    }

    // ------------------------------------------------------------------ ponte com o Narutoto

    private static final String ADV_BYAKUGAN = "narutoto:learn_byakugan";
    private static final String ADV_SHARINGAN = "narutoto:learn_sharingan";
    private static final String ADV_MANGEKYO = "narutoto:learn_mangekyo_sasuke";
    private static final String ADV_ETERNAL = "narutoto:learn_eternal_sasuke";

    @Nullable
    private static Advancement advancement(ServerPlayer player, String id) {
        return player.server.getAdvancements().getAdvancement(new ResourceLocation(id));
    }

    private static boolean isDone(ServerPlayer player, String id) {
        Advancement adv = advancement(player, id);
        return adv != null && player.getAdvancements().getOrStartProgress(adv).isDone();
    }

    private static void setAdvancement(ServerPlayer player, String id, boolean wanted) {
        Advancement adv = advancement(player, id);
        if (adv == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (wanted && !progress.isDone()) {
            List<String> remaining = new ArrayList<>();
            for (String criterion : progress.getRemainingCriteria()) remaining.add(criterion);
            for (String criterion : remaining) player.getAdvancements().award(adv, criterion);
        } else if (!wanted && progress.hasProgress()) {
            List<String> completed = new ArrayList<>();
            for (String criterion : progress.getCompletedCriteria()) completed.add(criterion);
            for (String criterion : completed) player.getAdvancements().revoke(adv, criterion);
        }
    }

    /** Le o estado ja existente do Narutoto (cla / transplante original) e converte para olhos. */
    public static void initialize(ServerPlayer player, PlayerEyes eyes) {
        Object vars = NarutoBridge.vars(player);
        if (vars == null) return;
        boolean advS = isDone(player, ADV_SHARINGAN);
        boolean advB = isDone(player, ADV_BYAKUGAN);
        int level = isDone(player, ADV_ETERNAL) ? 3 : isDone(player, ADV_MANGEKYO) ? 2 : 1;
        String owner = NarutoBridge.getString(vars, "mangekyo_owner").toLowerCase();
        Eye sharingan = new Eye(EyeType.sharinganOfLevel(level), level >= 2 ? owner : "");
        Eye byakugan = Eye.of(EyeType.BYAKUGAN);
        boolean tS = NarutoBridge.getBoolean(vars, "sharingan_transplant");
        boolean tB = NarutoBridge.getBoolean(vars, "byakugan_transplant");
        if (advS && advB) {
            eyes.left = sharingan;
            eyes.right = byakugan;
        } else if (advS) {
            eyes.left = sharingan;
            eyes.right = tS ? Eye.NORMAL : sharingan; // transplante original = um olho so
        } else if (advB) {
            eyes.left = byakugan;
            eyes.right = tB ? Eye.NORMAL : byakugan;
        }
        eyes.initialized = true;
        eyes.save(player);
        syncToSelfAndTrackers(player, eyes);
    }

    /** Absorve olhos instalados pelo sistema original do Narutoto (itens *_eyeball). */
    private static boolean adoptOriginalTransplants(ServerPlayer player, PlayerEyes eyes, Object vars) {
        boolean changed = false;
        if (NarutoBridge.getBoolean(vars, "sharingan_transplant") && !eyes.hasFamily(EyeType.Family.SHARINGAN)
                && isDone(player, ADV_SHARINGAN)) {
            EyeSide slot = freeSlot(eyes);
            if (slot != null) {
                eyes.set(slot, Eye.of(EyeType.SHARINGAN));
                NarutoBridge.setBoolean(vars, "sharingan_transplant", false);
                changed = true;
            }
        }
        if (NarutoBridge.getBoolean(vars, "byakugan_transplant") && !eyes.has(EyeType.BYAKUGAN)
                && isDone(player, ADV_BYAKUGAN)) {
            EyeSide slot = freeSlot(eyes);
            if (slot != null) {
                eyes.set(slot, Eye.of(EyeType.BYAKUGAN));
                NarutoBridge.setBoolean(vars, "byakugan_transplant", false);
                changed = true;
            }
        }
        return changed;
    }

    @Nullable
    private static EyeSide freeSlot(PlayerEyes eyes) {
        if (eyes.left.type == EyeType.NORMAL) return EyeSide.LEFT;
        if (eyes.right.type == EyeType.NORMAL) return EyeSide.RIGHT;
        return null;
    }

    /**
     * Mantem os poderes ORIGINAIS do Narutoto coerentes com os olhos: libera/retira as conquistas que
     * habilitam Byakugan/Sharingan e desliga o poder se nao existir nenhum olho que o suporte.
     * Os efeitos em si (visao, jutsus, etc.) continuam sendo executados pelo Narutoto.
     */
    public static void enforce(ServerPlayer player, PlayerEyes eyes, boolean full) {
        enforce(player, eyes, full, true);
    }

    /**
     * @param allowPromotion false logo apos retirar/instalar um olho: a forma ativa e REBAIXADA ao nivel dos olhos
     *                       restantes (nunca promove o olho que sobrou).
     */
    public static void enforce(ServerPlayer player, PlayerEyes eyes, boolean full, boolean allowPromotion) {
        Object vars = NarutoBridge.vars(player);
        if (vars == null || !eyes.initialized) return;

        boolean eyesChanged = adoptOriginalTransplants(player, eyes, vars);
        boolean varsChanged = eyesChanged;

        // Evolucao: o Narutoto evolui a forma (Sharingan -> Mangekyou -> Eterno) de forma global.
        // Quando a forma ativa passa do nivel dos olhos, os olhos de MAIOR nivel evoluem junto
        // (olhos enxertados de nivel menor continuam como estao).
        int form = (int) NarutoBridge.getDouble(vars, "if_sharigan", 0);
        int maxLevel = eyes.sharinganLevel();
        if (allowPromotion && maxLevel > 0 && form > maxLevel && form <= 3) {
            for (EyeSide side : EyeSide.values()) {
                Eye eye = eyes.get(side);
                if (eye.type.family == EyeType.Family.SHARINGAN && eye.type.level == maxLevel) {
                    String owner = eye.owner.isEmpty() ? NarutoBridge.getString(vars, "mangekyo_owner").toLowerCase() : eye.owner;
                    eyes.set(side, new Eye(EyeType.sharinganOfLevel(form), owner));
                    eyesChanged = true;
                }
            }
        }
        if (eyesChanged) {
            eyes.save(player);
            syncToSelfAndTrackers(player, eyes);
            full = true;
        }

        boolean hasByakugan = eyes.has(EyeType.BYAKUGAN);
        int level = eyes.sharinganLevel();
        boolean forced = false;

        // O sistema de transplante original (um olho so) e substituido por este: manter as flags desligadas
        if (NarutoBridge.getBoolean(vars, "sharingan_transplant")) {
            NarutoBridge.setBoolean(vars, "sharingan_transplant", false);
            varsChanged = true;
        }
        if (NarutoBridge.getBoolean(vars, "byakugan_transplant")) {
            NarutoBridge.setBoolean(vars, "byakugan_transplant", false);
            varsChanged = true;
        }

        if (!hasByakugan && NarutoBridge.getDouble(vars, "if_byakugan", 0) != 0) {
            NarutoBridge.setDouble(vars, "if_byakugan", 0);
            forced = true;
            varsChanged = true;
        }
        if (form >= 1 && form <= 3) {
            int allowed = level == 0 ? 0 : Math.min(form, level);
            if (allowed != form) {
                NarutoBridge.setDouble(vars, "if_sharigan", allowed);
                forced = true;
                varsChanged = true;
            }
        }
        if (level >= 2) {
            String owner = "";
            for (EyeSide side : EyeSide.values()) {
                Eye eye = eyes.get(side);
                if (eye.type.family == EyeType.Family.SHARINGAN && eye.type.level >= 2 && !eye.owner.isEmpty()) owner = eye.owner;
            }
            if (!owner.isEmpty() && !owner.equals(NarutoBridge.getString(vars, "mangekyo_owner"))) {
                NarutoBridge.setString(vars, "mangekyo_owner", owner);
                varsChanged = true;
            }
        }
        if (varsChanged) NarutoBridge.sync(vars, player);

        if (forced) {
            int formNow = (int) NarutoBridge.getDouble(vars, "if_sharigan", 0);
            boolean anyActive = NarutoBridge.getDouble(vars, "if_byakugan", 0) == 1 || (formNow >= 1 && formNow <= 4);
            if (!anyActive) player.removeEffect(MobEffects.NIGHT_VISION);
        }

        if (full) {
            setAdvancement(player, ADV_BYAKUGAN, hasByakugan);
            setAdvancement(player, ADV_SHARINGAN, level >= 1);
            setAdvancement(player, ADV_MANGEKYO, level >= 2);
            setAdvancement(player, ADV_ETERNAL, level >= 3);
        }
    }

    public static void forget(ServerPlayer player) {
        REMOVALS.remove(player.getUUID());
    }
}
