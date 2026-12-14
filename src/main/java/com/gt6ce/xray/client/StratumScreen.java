package com.gt6ce.xray.client;

import com.gt6ce.xray.StratumPresets;
import com.gt6ce.xray.XrayConfig;
import com.gt6ce.xray.XrayFilter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * 地层选择页：一个按钮对应一种岩层，点一下就把该岩层设为"关注"并切到隔离模式，
 * 画面立刻只剩这一层，用来追踪它的走向。
 *
 * <p>可以连续点多个，按钮会保持勾选状态，等于同时只看这几层。
 * 一个条目可能包含多个方块（例如「原版石头」= 石头 + 深板岩）。</p>
 */
public class StratumScreen extends Screen {
    private static final int COLUMNS = 2;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 4;

    private final Screen parent;
    private final List<Entry> entries = new ArrayList<>();

    private record Entry(StratumPresets.Stratum stratum, List<Block> blocks, Button button) {
    }

    public StratumScreen(Screen parent) {
        super(Component.literal("地层预设"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        entries.clear();
        List<StratumPresets.Stratum> strata = StratumPresets.available();
        int width = Math.min(this.width - 40, 420);
        int left = (this.width - width) / 2;
        int buttonWidth = (width - GAP) / COLUMNS;
        int rows = (strata.size() + COLUMNS - 1) / COLUMNS;
        int totalHeight = rows * (BUTTON_HEIGHT + GAP) - GAP;
        int top = Math.max(40, (this.height - totalHeight) / 2 - 10);

        for (int i = 0; i < strata.size(); i++) {
            StratumPresets.Stratum stratum = strata.get(i);
            List<Block> blocks = StratumPresets.resolveAll(stratum);
            if (blocks.isEmpty()) {
                continue;
            }
            int column = i % COLUMNS;
            int row = i / COLUMNS;
            Button button = Button.builder(label(stratum, blocks), b -> toggle(stratum, blocks))
                    .bounds(left + column * (buttonWidth + GAP), top + row * (BUTTON_HEIGHT + GAP), buttonWidth, BUTTON_HEIGHT)
                    .build();
            addRenderableWidget(button);
            entries.add(new Entry(stratum, blocks, button));
        }

        int bottom = this.height - 30;
        addRenderableWidget(Button.builder(Component.literal("清空关注"), b -> {
            XrayFilter.clearFocus();
            XrayFilter.config().mode = XrayConfig.Mode.OFF;
            XrayFilter.commit();
            updateLabels();
        }).bounds(left, bottom, (width - GAP * 2) / 3, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.literal("全部隐藏(透视)"), b -> {
            XrayFilter.config().mode = XrayConfig.Mode.XRAY;
            XrayFilter.commit();
            updateLabels();
        }).bounds(left + (width - GAP * 2) / 3 + GAP, bottom, (width - GAP * 2) / 3, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.literal("返回"), b -> this.onClose())
                .bounds(left + ((width - GAP * 2) / 3 + GAP) * 2, bottom, (width - GAP * 2) / 3, BUTTON_HEIGHT).build());

        updateLabels();
    }

    private void toggle(StratumPresets.Stratum stratum, List<Block> blocks) {
        boolean selected = isSelected(blocks);
        for (Block block : blocks) {
            XrayFilter.setFocus(block, !selected);
        }
        XrayFilter.config().mode = XrayFilter.config().focus.isEmpty()
                ? XrayConfig.Mode.OFF
                : XrayConfig.Mode.ISOLATE;
        XrayFilter.commit();
        updateLabels();
    }

    private static boolean isSelected(List<Block> blocks) {
        for (Block block : blocks) {
            if (!XrayFilter.isFocusBlock(block)) {
                return false;
            }
        }
        return true;
    }

    private static Component label(StratumPresets.Stratum stratum, List<Block> blocks) {
        return Component.literal(stratum.zhName());
    }

    private void updateLabels() {
        for (Entry entry : entries) {
            boolean selected = isSelected(entry.blocks());
            entry.button().setMessage(Component.literal((selected ? "✔ " : "") + entry.stratum().zhName()));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font, "点选岩层即进入隔离模式，只显示选中的层", this.width / 2, 30, 0xFFA0A0A0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        XrayFilter.commit();
        Minecraft.getInstance().setScreen(parent);
    }
}
