package com.gt6ce.xray.client;

import com.gt6ce.xray.XrayFilter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * 左上角的轻量状态指示。
 *
 * <p>透视/隔离生效时显示当前模式与「全亮」实际状态——因为打开菜单时世界会被压暗，
 * 菜单里的开关状态不够直观，这个 HUD 可以在正常游戏画面里直接核对。</p>
 */
public final class HudOverlay {
    private HudOverlay() {
    }

    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (!XrayFilter.active() || !XrayFilter.config().showHud) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        String mode = switch (XrayFilter.mode()) {
            case OFF -> "关闭";
            case XRAY -> "透视";
            case ISOLATE -> "隔离";
        };
        String text = "GT6CE Xray · " + mode + " · 全亮 " + (XrayFilter.fullbright() ? "开" : "关");
        int color = XrayFilter.fullbright() ? 0xFF66FFAA : 0xFFAAAAAA;
        graphics.drawString(minecraft.font, text, 4, 4, color, true);
    }
}
