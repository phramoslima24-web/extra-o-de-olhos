package com.edotensei.eyes.client;

import com.edotensei.eyes.EyeType;
import net.minecraft.client.gui.GuiGraphics;

/** Desenha um olho estilizado (sem texturas externas) para a interface de transplante. */
final class EyePainter {
    private EyePainter() {}

    private static void ellipse(GuiGraphics g, int cx, int cy, int rx, int ry, int color) {
        for (int dy = -ry; dy <= ry; dy++) {
            double f = 1.0D - (double) (dy * dy) / (double) (ry * ry);
            int half = (int) Math.round(rx * Math.sqrt(Math.max(0.0D, f)));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    static void drawEye(GuiGraphics g, int cx, int cy, int rx, int ry, EyeType type) {
        if (type == EyeType.REMOVED) {
            ellipse(g, cx, cy, rx, ry, 0xFF1A0505);
            ellipse(g, cx, cy, rx - 4, ry - 3, 0xFF3A0808);
            ellipse(g, cx, cy + 1, rx / 2, ry / 2, 0xFF100000);
            return;
        }
        ellipse(g, cx, cy, rx + 2, ry + 2, 0xFF202020);
        ellipse(g, cx, cy, rx, ry, 0xFFEFEFEF);
        int ir = Math.max(4, ry - 1);
        int iris;
        switch (type) {
            case BYAKUGAN:
                iris = 0xFFD9D4F2;
                break;
            case SHARINGAN:
                iris = 0xFFC41414;
                break;
            case MANGEKYO:
                iris = 0xFF9E0A0A;
                break;
            case ETERNAL:
                iris = 0xFF5A0A5A;
                break;
            case RINNEGAN:
                iris = 0xFFB9A4DC;
                break;
            default:
                iris = 0xFF4A3220;
                break;
        }
        ellipse(g, cx, cy, ir, ir, iris);
        switch (type) {
            case BYAKUGAN:
                ellipse(g, cx, cy, ir - 3, ir - 3, 0xFFEDEAFA);
                ellipse(g, cx, cy, 2, 2, 0xFFB8B2DC);
                break;
            case SHARINGAN:
                ellipse(g, cx, cy, 2, 2, 0xFF000000);
                g.fill(cx - 1, cy - ir + 2, cx + 2, cy - ir + 5, 0xFF000000);
                g.fill(cx - ir + 3, cy + 2, cx - ir + 6, cy + 5, 0xFF000000);
                g.fill(cx + ir - 5, cy + 2, cx + ir - 2, cy + 5, 0xFF000000);
                break;
            case MANGEKYO:
                ellipse(g, cx, cy, 2, 2, 0xFF000000);
                for (int i = -ir + 3; i <= ir - 3; i += 2) {
                    g.fill(cx + i, cy + i / 2, cx + i + 2, cy + i / 2 + 2, 0xFF000000);
                    g.fill(cx + i, cy - i / 2, cx + i + 2, cy - i / 2 + 2, 0xFF000000);
                }
                break;
            case ETERNAL:
                ellipse(g, cx, cy, 3, 3, 0xFF000000);
                g.fill(cx - 1, cy - ir + 2, cx + 2, cy + ir - 1, 0xFF000000);
                g.fill(cx - ir + 2, cy - 1, cx + ir - 1, cy + 2, 0xFF000000);
                break;
            case RINNEGAN:
                for (int r = ir - 2; r > 2; r -= 3) {
                    ellipse(g, cx, cy, r, r, ((r / 3) % 2 == 0) ? 0xFF6E4FA8 : 0xFFD6C8F0);
                }
                ellipse(g, cx, cy, 2, 2, 0xFF1A0F2E);
                break;
            default:
                ellipse(g, cx, cy, 3, 3, 0xFF000000);
                break;
        }
    }
}
