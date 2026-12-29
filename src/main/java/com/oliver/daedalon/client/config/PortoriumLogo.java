package com.oliver.daedalon.client.config;

import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** One filtered texture, sampled only while a settings page is visible. */
final class PortoriumLogo {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("daedalon", "textures/gui/daedalon-logo-gui.png");
    private static final int FRAME_WIDTH = 256;
    private static final int FRAME_HEIGHT = 91;
    private static final int COLUMNS = 8;
    private static final int FRAME_COUNT = 156;
    // The last row contains unused cells. Include it in the UV scale but never play those cells.
    static final int SHEET_HEIGHT = ((FRAME_COUNT + COLUMNS - 1) / COLUMNS) * FRAME_HEIGHT;
    static final int TOP = 7;
    static final int HEIGHT = 32;
    static final int WIDTH = Math.round(HEIGHT * FRAME_WIDTH / (float) FRAME_HEIGHT);

    private PortoriumLogo() { }

    static boolean available(ResourceManager resources) {
        return resources.getResource(TEXTURE).isPresent();
    }

    static boolean fits(DaedalonConfigLayout.Frame panel, boolean available) {
        return available && panel.contentWidth() >= WIDTH
                && panel.contentHeight() >= DaedalonConfigLayout.BUTTON_HEIGHT;
    }

    static int frameAt(long milliseconds) {
        return Math.floorMod(milliseconds / 50L, FRAME_COUNT);
    }

    static void draw(GuiGraphicsExtractor context, int centerX, int panelTop) {
        int frame = frameAt(Util.getMillis());
        context.blit(GuiPipeline.TEXTURED, TEXTURE, centerX - WIDTH / 2, panelTop + TOP, (float) (frame % COLUMNS * FRAME_WIDTH), (float) (frame / COLUMNS * FRAME_HEIGHT),
                    WIDTH, HEIGHT, FRAME_WIDTH, FRAME_HEIGHT, COLUMNS * FRAME_WIDTH, SHEET_HEIGHT);
    }
}
