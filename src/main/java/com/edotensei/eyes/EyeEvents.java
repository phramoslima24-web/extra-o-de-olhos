package com.edotensei.eyes;

import com.edotensei.EdoTenseiAddon;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos de servidor do sistema de olhos: persistencia, sincronizacao, tick e comando de teste. */
@Mod.EventBusSubscriber(modid = EdoTenseiAddon.MODID)
public final class EyeEvents {
    private EyeEvents() {}

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        EyeManager.tickRemoval(player);
        if (player.tickCount < 40 || player.tickCount % 5 != 0) return;
        PlayerEyes eyes = PlayerEyes.load(player);
        if (!eyes.initialized) {
            EyeManager.initialize(player, eyes);
            eyes = PlayerEyes.load(player);
        }
        EyeManager.enforce(player, eyes, player.tickCount % 100 == 0);
    }

    /** Os olhos sobrevivem a morte: copia os dados persistentes para o novo corpo do jogador. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(PlayerEyes.KEY, 10)) {
            event.getEntity().getPersistentData().put(PlayerEyes.KEY, old.getCompound(PlayerEyes.KEY).copy());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) EyeManager.syncToSelfAndTrackers(player, PlayerEyes.load(player));
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            EyeManager.forget(player);
            EyeManager.syncToSelfAndTrackers(player, PlayerEyes.load(player));
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) EyeManager.syncToSelfAndTrackers(player, PlayerEyes.load(player));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) EyeManager.forget(player);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) EyeManager.cancelRemoval(player);
    }

    /** Quem comeca a enxergar outro jogador recebe os olhos dele (para a renderizacao). */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        if (event.getEntity() instanceof ServerPlayer viewer && target instanceof ServerPlayer other) {
            EyeManager.syncTo(viewer, other);
        }
    }

    /** /olhos status | /olhos definir <jogador> <esquerdo|direito> <normal|removido|byakugan|sharingan|mangekyo|eternal|rinnegan> [dono] */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("olhos")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("jogador", EntityArgument.player())
                                .executes(ctx -> status(ctx.getSource(), EntityArgument.getPlayer(ctx, "jogador")))))
                .then(Commands.literal("definir")
                        .then(Commands.argument("jogador", EntityArgument.player())
                                .then(Commands.argument("lado", StringArgumentType.word())
                                        .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(new String[]{"esquerdo", "direito"}, b))
                                        .then(Commands.argument("tipo", StringArgumentType.word())
                                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                        new String[]{"normal", "removido", "byakugan", "sharingan", "mangekyo", "eternal", "rinnegan"}, b))
                                                .executes(ctx -> define(ctx.getSource(), EntityArgument.getPlayer(ctx, "jogador"),
                                                        StringArgumentType.getString(ctx, "lado"), StringArgumentType.getString(ctx, "tipo"), ""))
                                                .then(Commands.argument("dono", StringArgumentType.word())
                                                        .executes(ctx -> define(ctx.getSource(), EntityArgument.getPlayer(ctx, "jogador"),
                                                                StringArgumentType.getString(ctx, "lado"), StringArgumentType.getString(ctx, "tipo"),
                                                                StringArgumentType.getString(ctx, "dono")))))))));
    }

    private static int status(CommandSourceStack source, ServerPlayer target) {
        PlayerEyes eyes = PlayerEyes.load(target);
        source.sendSuccess(() -> Component.literal(target.getGameProfile().getName() + ": esquerdo = " + eyes.left.type.id
                + (eyes.left.owner.isEmpty() ? "" : " (" + eyes.left.owner + ")") + ", direito = " + eyes.right.type.id
                + (eyes.right.owner.isEmpty() ? "" : " (" + eyes.right.owner + ")")), false);
        return 1;
    }

    private static int define(CommandSourceStack source, ServerPlayer target, String lado, String tipo, String dono) {
        EyeSide side = lado.startsWith("e") ? EyeSide.LEFT : lado.startsWith("d") ? EyeSide.RIGHT : null;
        EyeType type = null;
        for (EyeType candidate : EyeType.values()) if (candidate.id.equals(tipo) || (tipo.equals("removido") && candidate == EyeType.REMOVED)) type = candidate;
        if (side == null || type == null) {
            source.sendFailure(Component.literal("Uso: /olhos definir <jogador> <esquerdo|direito> <normal|removido|byakugan|sharingan|mangekyo|eternal|rinnegan> [dono]"));
            return 0;
        }
        EyeManager.forceSet(target, side, new Eye(type, dono));
        source.sendSuccess(() -> Component.literal("Olho definido."), true);
        return 1;
    }
}
