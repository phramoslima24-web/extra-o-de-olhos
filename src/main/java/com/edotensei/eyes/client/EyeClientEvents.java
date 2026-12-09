package com.edotensei.eyes.client;

import com.edotensei.EdoTenseiAddon;
import com.edotensei.eyes.ClientEyeCache;
import com.edotensei.network.ModNetwork;
import com.edotensei.network.RemoveEyePacket;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos de cliente do sistema de olhos: tecla P, efeito de tela, e camada de render por olho. */
public final class EyeClientEvents {
    private EyeClientEvents() {}

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    public static final KeyMapping REMOVE_EYE = new KeyMapping("key.edotensei.remove_eye", InputConstants.KEY_P, "key.categories.edotensei");

    @Mod.EventBusSubscriber(modid = EdoTenseiAddon.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        private ModBus() {}

        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent event) {
            event.register(REMOVE_EYE);
        }

        @SubscribeEvent
        public static void onOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("eye_removal", (gui, graphics, partialTick, width, height) ->
                    EyeClientHooks.renderOverlay(graphics, partialTick, width, height));
        }
    }

    @Mod.EventBusSubscriber(modid = EdoTenseiAddon.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBus {
        private ForgeBus() {}

        /** Camadas do Narutoto que desenham os dois olhos de uma vez: sao substituidas pela EyeLayer. */
        private static final Set<String> REPLACED = new HashSet<>();
        private static final Set<PlayerRenderer> PATCHED = Collections.newSetFromMap(new WeakHashMap<>());
        private static Field layersField;

        static {
            REPLACED.add("net.mcreator.narutoto.client.ByakuganRenderProcedure");
            REPLACED.add("net.mcreator.narutoto.client.SharinganRenderProcedure");
            REPLACED.add("net.mcreator.narutoto.client.MangekyoRenderProcedure");
            REPLACED.add("net.mcreator.narutoto.client.EternalRenderProcedure");
            REPLACED.add("net.mcreator.narutoto.client.RinneganRenderProcedure");
            // Addon Mangekyou: a camada dele desenha os DOIS olhos de uma vez; a nossa desenha cada olho (e usa as texturas dele)
            REPLACED.add("com.narutotoaddon.mangekyou.EyeLayer");
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            EyeClientHooks.clientTick();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) {
                while (REMOVE_EYE.consumeClick()) {
                    // descarta cliques com menu aberto
                }
                return;
            }
            while (REMOVE_EYE.consumeClick()) {
                // P = olho esquerdo, SHIFT + P = olho direito
                ModNetwork.CHANNEL.sendToServer(new RemoveEyePacket(mc.player.isShiftKeyDown()));
            }
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientEyeCache.clear();
            EyeClientHooks.reset();
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @SubscribeEvent
        public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
            PlayerRenderer renderer = event.getRenderer();
            if (!PATCHED.add(renderer)) return;
            try {
                if (layersField == null) {
                    for (Field f : LivingEntityRenderer.class.getDeclaredFields()) {
                        if (List.class.isAssignableFrom(f.getType())) {
                            f.setAccessible(true);
                            layersField = f;
                            break;
                        }
                    }
                }
                if (layersField == null) return;
                List<RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>> layers =
                        (List<RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>>) layersField.get(renderer);
                Iterator<RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>> it = layers.iterator();
                while (it.hasNext()) {
                    if (REPLACED.contains(it.next().getClass().getName())) it.remove();
                }
                layers.add(new EyeLayer(renderer));
            } catch (Throwable t) {
                LOGGER.error("Nao foi possivel instalar a camada de olhos independentes", t);
            }
        }
    }
}
