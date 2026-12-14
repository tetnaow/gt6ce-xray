package com.gt6ce.xray.client;

import com.gt6ce.xray.BlockClassifier;
import com.gt6ce.xray.XrayConfig;
import com.gt6ce.xray.XrayFilter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 快捷键呼出的可视化配置界面。
 *
 * <p>每行方块有两个开关：{@code 隐} 表示透视模式下隐藏它，{@code 焦} 表示隔离模式下只保留它
 * （同时作为描边高亮的目标）。改动立即生效并写入配置文件。</p>
 */
public class XrayScreen extends Screen {
    private static final int ROW_HEIGHT = 20;
    private static final int TOGGLE_WIDTH = 22;
    private static final int TOGGLE_HEIGHT = 16;
    private static final int SCROLLBAR_WIDTH = 6;

    private final List<Block> allBlocks = new ArrayList<>();
    private final List<Block> shownBlocks = new ArrayList<>();

    private EditBox searchBox;
    private Button modeOff;
    private Button modeXray;
    private Button modeIsolate;
    private Button optFullbright;
    private Button optOutline;
    private Button optShowAll;

    private int scroll;
    private int listX;
    private int listY;
    private int listWidth;
    private int listHeight;
    private String query = "";
    private boolean draggingScrollbar;
    private double scrollDragOffset;

    public XrayScreen() {
        super(Component.literal("GT6CE Xray"));
    }

    @Override
    protected void init() {
        rebuildSource();

        int contentWidth = Math.min(this.width - 40, 460);
        int left = (this.width - contentWidth) / 2;
        int buttonWidth = (contentWidth - 8) / 3;
        int y = 24;

        modeOff = Button.builder(Component.literal("关闭"), b -> setMode(XrayConfig.Mode.OFF))
                .bounds(left, y, buttonWidth, 20).build();
        modeXray = Button.builder(Component.literal("透视"), b -> setMode(XrayConfig.Mode.XRAY))
                .bounds(left + buttonWidth + 4, y, buttonWidth, 20).build();
        modeIsolate = Button.builder(Component.literal("隔离"), b -> setMode(XrayConfig.Mode.ISOLATE))
                .bounds(left + (buttonWidth + 4) * 2, y, buttonWidth, 20).build();
        addRenderableWidget(modeOff);
        addRenderableWidget(modeXray);
        addRenderableWidget(modeIsolate);

        y += 24;
        int optionWidth = (contentWidth - 12) / 4;
        optFullbright = Button.builder(Component.literal("全亮"), b -> {
            XrayFilter.config().fullbright = !XrayFilter.config().fullbright;
            XrayFilter.commit();
            updateLabels();
        }).bounds(left, y, optionWidth, 20).build();
        optOutline = Button.builder(Component.literal("描边"), b -> {
            XrayFilter.config().outline = !XrayFilter.config().outline;
            XrayFilter.commit();
            updateLabels();
        }).bounds(left + optionWidth + 4, y, optionWidth, 20).build();
        optShowAll = Button.builder(Component.literal("全部方块"), b -> {
            XrayFilter.config().showAllBlocks = !XrayFilter.config().showAllBlocks;
            rebuildSource();
            refresh();
            updateLabels();
        }).bounds(left + (optionWidth + 4) * 2, y, optionWidth, 20).build();
        addRenderableWidget(optFullbright);
        addRenderableWidget(optOutline);
        addRenderableWidget(optShowAll);
        addRenderableWidget(Button.builder(Component.literal("地层…"), b -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(new StratumScreen(this));
            }
        }).bounds(left + (optionWidth + 4) * 3, y, optionWidth, 20).build());

        y += 24;
        searchBox = new EditBox(this.font, left, y, contentWidth, 18, Component.literal("搜索方块 ID"));
        searchBox.setHint(Component.literal("搜索方块 ID / 名称…"));
        searchBox.setResponder(text -> {
            query = text == null ? "" : text.toLowerCase(Locale.ROOT).trim();
            refresh();
        });
        addRenderableWidget(searchBox);

        y += 22;
        listX = left;
        listY = y;
        listWidth = contentWidth;
        listHeight = Math.max(40, this.height - 38 - y);

        int bottomY = this.height - 30;
        int presetWidth = (contentWidth - 64 - 16) / 4;
        addRenderableWidget(Button.builder(Component.literal("岩石预设"), b -> {
            XrayFilter.clearHidden();
            XrayFilter.addAllHidden(BlockClassifier.rockPresetBlocks());
            XrayFilter.commit();
            refresh();
        }).bounds(left, bottomY, presetWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("矿石预设"), b -> {
            // 矿石预设 = 隐藏全部填充方块 + 关注全部矿石，并直接切到透视模式。
            XrayFilter.clearHidden();
            XrayFilter.addAllHidden(BlockClassifier.fillerBlocks());
            XrayFilter.clearFocus();
            XrayFilter.addAllFocus(BlockClassifier.oreBlocks());
            XrayFilter.config().mode = XrayConfig.Mode.XRAY;
            XrayFilter.commit();
            updateLabels();
            refresh();
        }).bounds(left + presetWidth + 4, bottomY, presetWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("清空隐藏"), b -> {
            XrayFilter.clearHidden();
            XrayFilter.commit();
            refresh();
        }).bounds(left + (presetWidth + 4) * 2, bottomY, presetWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("清空关注"), b -> {
            XrayFilter.clearFocus();
            XrayFilter.commit();
            refresh();
        }).bounds(left + (presetWidth + 4) * 3, bottomY, presetWidth, 20).build());

        addRenderableWidget(Button.builder(Component.literal("完成"), b -> this.onClose())
                .bounds(left + contentWidth - 64, bottomY, 64, 20).build());

        updateLabels();
        refresh();
    }

    private void rebuildSource() {
        allBlocks.clear();
        allBlocks.addAll(BlockClassifier.candidates(XrayFilter.config().showAllBlocks));
    }

    private void refresh() {
        shownBlocks.clear();
        for (Block block : allBlocks) {
            if (query.isEmpty() || matches(block, query)) {
                shownBlocks.add(block);
            }
        }
        clampScroll();
    }

    private static boolean matches(Block block, String needle) {
        String id = BlockClassifier.path(block);
        return id.contains(needle) || block.getName().getString().toLowerCase(Locale.ROOT).contains(needle);
    }

    private int maxScroll() {
        return Math.max(0, shownBlocks.size() * ROW_HEIGHT - listHeight);
    }

    private void clampScroll() {
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
    }

    private void setMode(XrayConfig.Mode mode) {
        XrayConfig config = XrayFilter.config();
        config.mode = mode;
        if (mode == XrayConfig.Mode.XRAY && config.hidden.isEmpty()) {
            XrayFilter.addAllHidden(BlockClassifier.rockPresetBlocks());
        }
        XrayFilter.commit();
        updateLabels();
    }

    private void updateLabels() {
        XrayConfig config = XrayFilter.config();
        modeOff.setMessage(Component.literal((config.mode == XrayConfig.Mode.OFF ? "▶ " : "") + "关闭"));
        modeXray.setMessage(Component.literal((config.mode == XrayConfig.Mode.XRAY ? "▶ " : "") + "透视"));
        modeIsolate.setMessage(Component.literal((config.mode == XrayConfig.Mode.ISOLATE ? "▶ " : "") + "隔离"));
        optFullbright.setMessage(Component.literal("全亮: " + (config.fullbright ? "开" : "关")));
        optOutline.setMessage(Component.literal("描边: " + (config.outline ? "开" : "关")));
        optShowAll.setMessage(Component.literal("全部方块: " + (config.showAllBlocks ? "开" : "关")));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);
        renderList(graphics, mouseX, mouseY);

        String status = switch (XrayFilter.mode()) {
            case OFF -> "当前：关闭";
            case XRAY -> "当前：透视（隐藏 " + XrayFilter.config().hidden.size() + " 种方块）";
            case ISOLATE -> "当前：隔离（只显示 " + XrayFilter.config().focus.size() + " 种方块）";
        };
        graphics.drawString(this.font, status, listX, this.height - 44, 0xFFB0B0B0, false);
        graphics.drawString(this.font, "X / ESC 关闭菜单 · 滚轮或拖拽滚动条翻页", listX, this.height - 16, 0xFF808080, false);
    }

    private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(listX - 1, listY - 1, listX + listWidth + 1, listY + listHeight + 1, 0xA0000000);
        graphics.enableScissor(listX, listY, listX + listWidth, listY + listHeight);

        int hiddenX = toggleHiddenX();
        int focusX = toggleFocusX();

        for (int i = 0; i < shownBlocks.size(); i++) {
            int rowY = listY + i * ROW_HEIGHT - scroll;
            if (rowY + ROW_HEIGHT <= listY || rowY >= listY + listHeight) {
                continue;
            }
            Block block = shownBlocks.get(i);
            boolean hovered = mouseX >= listX && mouseX < listX + listWidth
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            graphics.fill(listX, rowY, listX + listWidth, rowY + ROW_HEIGHT, hovered ? 0x40FFFFFF : 0x20000000);

            graphics.renderItem(new ItemStack(block), listX + 2, rowY + 2);
            graphics.drawString(this.font, block.getName().getString(), listX + 22, rowY + 2, 0xFFFFFFFF, false);
            graphics.drawString(this.font, BlockClassifier.path(block), listX + 22, rowY + 11, 0xFF909090, false);

            drawToggle(graphics, hiddenX, rowY + 2, "隐", XrayFilter.isHiddenBlock(block), 0xFFD05050);
            drawToggle(graphics, focusX, rowY + 2, "焦", XrayFilter.isFocusBlock(block), 0xFF40C0C0);
        }

        graphics.disableScissor();

        if (maxScroll() > 0) {
            int trackX = scrollbarX();
            graphics.fill(trackX, listY, trackX + SCROLLBAR_WIDTH, listY + listHeight, 0x60000000);
            int thumbY = thumbY();
            int thumbHeight = thumbHeight();
            graphics.fill(trackX + 1, thumbY, trackX + SCROLLBAR_WIDTH - 1, thumbY + thumbHeight,
                    draggingScrollbar ? 0xFFE8E8E8 : 0xFF9E9E9E);
        }
    }

    // ---- 滚动条 -------------------------------------------------------------

    private int scrollbarX() {
        return listX + listWidth - SCROLLBAR_WIDTH;
    }

    private int thumbHeight() {
        int content = shownBlocks.size() * ROW_HEIGHT;
        if (content <= listHeight) {
            return listHeight;
        }
        return Math.max(20, listHeight * listHeight / content);
    }

    private int thumbY() {
        int max = maxScroll();
        int span = listHeight - thumbHeight();
        if (max <= 0 || span <= 0) {
            return listY;
        }
        return listY + span * scroll / max;
    }

    /** 把滑块拖到指定 y，反算滚动量。 */
    private void scrollToThumb(int thumbTop) {
        int max = maxScroll();
        int span = listHeight - thumbHeight();
        if (max <= 0 || span <= 0) {
            return;
        }
        int clamped = Math.max(listY, Math.min(listY + span, thumbTop));
        scroll = (clamped - listY) * max / span;
        clampScroll();
    }

    private boolean insideScrollbar(double mouseX, double mouseY) {
        return maxScroll() > 0
                && mouseX >= scrollbarX() - 2 && mouseX < listX + listWidth
                && mouseY >= listY && mouseY < listY + listHeight;
    }

    private void drawToggle(GuiGraphics graphics, int x, int y, String label, boolean active, int activeColor) {
        graphics.fill(x, y, x + TOGGLE_WIDTH, y + TOGGLE_HEIGHT, active ? activeColor : 0x60000000);
        graphics.fill(x, y, x + TOGGLE_WIDTH, y + 1, 0xFF000000);
        graphics.fill(x, y + TOGGLE_HEIGHT - 1, x + TOGGLE_WIDTH, y + TOGGLE_HEIGHT, 0xFF000000);
        graphics.fill(x, y, x + 1, y + TOGGLE_HEIGHT, 0xFF000000);
        graphics.fill(x + TOGGLE_WIDTH - 1, y, x + TOGGLE_WIDTH, y + TOGGLE_HEIGHT, 0xFF000000);
        graphics.drawCenteredString(this.font, label, x + TOGGLE_WIDTH / 2, y + 4,
                active ? 0xFF000000 : 0xFFE0E0E0);
    }

    private int toggleFocusX() {
        return listX + listWidth - TOGGLE_WIDTH - 12;
    }

    private int toggleHiddenX() {
        return toggleFocusX() - TOGGLE_WIDTH - 4;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (insideScrollbar(mouseX, mouseY)) {
            int thumbTop = thumbY();
            if (mouseY >= thumbTop && mouseY < thumbTop + thumbHeight()) {
                scrollDragOffset = mouseY - thumbTop;
            } else {
                // 点空白处直接把滑块跳过去，相当于快速翻页。
                scrollDragOffset = thumbHeight() / 2.0;
                scrollToThumb((int) (mouseY - scrollDragOffset));
            }
            draggingScrollbar = true;
            return true;
        }
        if (mouseX >= listX && mouseX < listX + listWidth && mouseY >= listY && mouseY < listY + listHeight) {
            int index = (int) ((mouseY - listY + scroll) / ROW_HEIGHT);
            if (index >= 0 && index < shownBlocks.size()) {
                int rowY = listY + index * ROW_HEIGHT - scroll;
                Block block = shownBlocks.get(index);
                if (insideToggle(mouseX, mouseY, toggleHiddenX(), rowY)) {
                    XrayFilter.setHidden(block, !XrayFilter.isHiddenBlock(block));
                    XrayFilter.commit();
                    return true;
                }
                if (insideToggle(mouseX, mouseY, toggleFocusX(), rowY)) {
                    XrayFilter.setFocus(block, !XrayFilter.isFocusBlock(block));
                    XrayFilter.commit();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar) {
            scrollToThumb((int) (mouseY - scrollDragOffset));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean wasDragging = draggingScrollbar;
        draggingScrollbar = false;
        if (wasDragging) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private static boolean insideToggle(double mouseX, double mouseY, int x, int rowY) {
        return mouseX >= x && mouseX < x + TOGGLE_WIDTH && mouseY >= rowY + 2 && mouseY < rowY + 2 + TOGGLE_HEIGHT;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= listX && mouseX < listX + listWidth && mouseY >= listY && mouseY < listY + listHeight) {
            scroll -= (int) (scrollY * ROW_HEIGHT);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        XrayFilter.commit();
        super.onClose();
    }
}
