package com.edotensei.eyes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionHand;

/** Pontos de entrada do cliente (chamados por itens e pacotes via DistExecutor). */
public final class EyeClientHooks {
    private EyeClientHooks() {}

    private static final int NONE = 0;
    private static final int ACTIVE = 1;
    private static final int FADE = 2;
    private static final float FADE_TICKS = 30.0F;
    private static final float MAX_ALPHA = 0.78F; // nunca chega a tela totalmente preta

    private static int state = NONE;
    private static int side;
    private static int duration = 60;
    private static int clientTicks;
    private static float startTick;
    private static float fadeStart;
    private static float fadeFrom;

    public static void openTransplantScreen(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new EyeTransplantScreen(hand));
    }

    public static void procedure(int mode, int eyeSide, int ticks) {
        if (mode == 0) {
            state = ACTIVE;
            side = eyeSide;
            duration = Math.max(1, ticks);
            startTick = clientTicks;
        } else if (mode == 1) {
            if (state == ACTIVE) beginFade(1.0F);
        } else {
            state = NONE;
        }
    }

    private static void beginFade(float from) {
        state = FADE;
        fadeStart = clientTicks;
        fadeFrom = from;
    }

    static void clientTick() {
        clientTicks++;
        if (Minecraft.getInstance().player == null) state = NONE;
    }

    static void reset() {
        state = NONE;
    }

    static void renderOverlay(GuiGraphics g, float partial, int w, int h) {
        if (state == NONE) return;
        float now = clientTicks + partial;
        float strength;
        if (state == ACTIVE) {
            float t = Math.min(1.0F, Math.max(0.0F, (now - startTick) / duration));
            strength = t * t * (3.0F - 2.0F * t);
            if (now - startTick > duration + 40) state = NONE; // seguranca caso o servidor nao responda
        } else {
            float t = (now - fadeStart) / FADE_TICKS;
            if (t >= 1.0F) {
                state = NONE;
                return;
            }
            strength = fadeFrom * (1.0F - t);
        }
        boolean leftEye = side == 0;
        int half = w / 2;
        int x0 = leftEye ? 0 : half;
        // Escurecimento de METADE da tela, com borda suave junto ao centro
        for (int i = 0; i < half; i += 4) {
            float dist = leftEye ? (float) i / half : 1.0F - (float) i / half; // 0 = borda da tela, 1 = centro
            float falloff = dist < 0.6F ? 1.0F : Math.max(0.0F, 1.0F - (dist - 0.6F) / 0.4F);
            int a = (int) (255.0F * MAX_ALPHA * strength * falloff);
            if (a <= 0) continue;
            int xs = x0 + i;
            g.fill(xs, 0, Math.min(xs + 4, leftEye ? half : w), h, (a << 24) | 0x0C0000);
        }
        // Pulso vermelho na borda externa
        float pulse = 0.5F + 0.5F * (float) Math.sin(now * 0.6F);
        int edgeAlpha = (int) (160.0F * strength * (0.5F + 0.5F * pulse));
        int ex = leftEye ? 0 : w - 6;
        g.fill(ex, 0, ex + 6, h, (edgeAlpha << 24) | 0x8A0A0A);
        // Corte: linha vermelha que cresce a partir da borda ate o olho
        int lineLen = (int) (half * 0.85F * strength);
        int ly = (int) (h * 0.45F);
        int lx0 = leftEye ? 0 : w - lineLen;
        g.fill(lx0, ly, lx0 + lineLen, ly + 2, ((int) (230.0F * strength) << 24) | 0xC01818);
        // Gotas de sangue escorrendo na metade escura
        for (int i = 0; i < 7; i++) {
            int gx = x0 + 12 + (i * 53) % Math.max(1, half - 24);
            int gy = (int) ((now * (2.0F + i % 3) + i * 41) % h);
            g.fill(gx, gy, gx + 2, gy + 7, ((int) (200.0F * strength) << 24) | 0x9A0C0C);
        }
    }
}
