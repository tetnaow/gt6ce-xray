package com.gt6ce.xray;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 渲染期使用的过滤状态。
 *
 * <p>这里保存的是解析好的 {@link Block} 集合，区块网格构建时只做 O(1) 的集合查找，
 * 不碰字符串也不碰配置对象。</p>
 */
public final class XrayFilter {
    private static XrayConfig config = new XrayConfig();
    private static Set<Block> hidden = Set.of();
    private static Set<Block> focus = Set.of();

    private XrayFilter() {
    }

    public static XrayConfig config() {
        return config;
    }

    public static void setConfig(XrayConfig newConfig) {
        config = newConfig;
        rebuild();
    }

    private static void rebuild() {
        hidden = resolve(config.hidden);
        focus = resolve(config.focus);
    }

    private static Set<Block> resolve(Iterable<String> ids) {
        Set<Block> out = new LinkedHashSet<>();
        if (ids == null) {
            return out;
        }
        for (String raw : ids) {
            ResourceLocation key = ResourceLocation.tryParse(raw);
            if (key == null) {
                continue;
            }
            BuiltInRegistries.BLOCK.getOptional(key).ifPresent(out::add);
        }
        return out;
    }

    public static boolean active() {
        return config.mode != XrayConfig.Mode.OFF && (!hidden.isEmpty() || !focus.isEmpty());
    }

    public static XrayConfig.Mode mode() {
        return config.mode;
    }

    /** 该方块状态是否应该在区块网格里被丢弃。 */
    public static boolean hides(BlockState state) {
        if (!active() || state.isAir()) {
            return false;
        }
        Block block = state.getBlock();
        if (config.mode == XrayConfig.Mode.ISOLATE) {
            return !focus.contains(block);
        }
        // XRAY：矿石永远保留，避免把要看的矿一起藏掉。
        if (BlockClassifier.isOre(state)) {
            return false;
        }
        return hidden.contains(block);
    }

    public static boolean isFocus(BlockState state) {
        return active() && focus.contains(state.getBlock());
    }

    /** 隐藏方块之后要让相邻矿石的朝向面也画出来，否则只会看到"空洞"。 */
    public static boolean forceAllFaces() {
        return active();
    }

    public static boolean fullbright() {
        return active() && config.fullbright;
    }

    public static boolean outlineEnabled() {
        return active() && config.outline && !focus.isEmpty();
    }

    // ---- GUI 编辑入口 -------------------------------------------------------

    public static boolean isHiddenBlock(Block block) {
        return hidden.contains(block);
    }

    public static boolean isFocusBlock(Block block) {
        return focus.contains(block);
    }

    public static void setHidden(Block block, boolean value) {
        toggleId(config.hidden, BlockClassifier.path(block), value);
        rebuild();
    }

    public static void setFocus(Block block, boolean value) {
        toggleId(config.focus, BlockClassifier.path(block), value);
        rebuild();
    }

    public static void clearHidden() {
        config.hidden.clear();
        rebuild();
    }

    public static void clearFocus() {
        config.focus.clear();
        rebuild();
    }

    public static void addAllHidden(Iterable<Block> blocks) {
        for (Block block : blocks) {
            String id = BlockClassifier.path(block);
            if (!config.hidden.contains(id)) {
                config.hidden.add(id);
            }
        }
        rebuild();
    }

    public static void addAllFocus(Iterable<Block> blocks) {
        for (Block block : blocks) {
            String id = BlockClassifier.path(block);
            if (!config.focus.contains(id)) {
                config.focus.add(id);
            }
        }
        rebuild();
    }

    private static void toggleId(java.util.List<String> list, String id, boolean value) {
        if (value) {
            if (!list.contains(id)) {
                list.add(id);
            }
        } else {
            list.remove(id);
        }
    }

    /** 配置变化后落盘并要求客户端重建区块网格。 */
    public static void commit() {
        config.save();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.levelRenderer != null) {
            minecraft.levelRenderer.allChanged();
        }
    }
}
