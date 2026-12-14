package com.gt6ce.xray;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 配置文件（{@code config/gt6ce_xray.json}）。
 *
 * <p>刻意不用 NeoForge 的 Config 系统：方块清单是任意长度的动态集合，手写 JSON 更直观，
 * 也方便玩家直接分享预设。</p>
 */
public final class XrayConfig {
    public enum Mode {
        /** 完全关闭，不进行任何过滤。 */
        OFF,
        /** 透视：隐藏清单里的填充方块，矿石与其它方块保持可见。 */
        XRAY,
        /** 隔离：只显示关注清单里的方块，其余全部隐藏，用于追踪岩层。 */
        ISOLATE
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public Mode mode = Mode.OFF;
    /** 透视模式下被隐藏的方块 ID。 */
    public List<String> hidden = new ArrayList<>();
    /** 隔离模式/描边高亮关注的方块 ID。 */
    public List<String> focus = new ArrayList<>();
    /** 全亮：忽略方块光照，方便看暗处矿脉。 */
    public boolean fullbright = true;
    /** 是否给关注方块画线框。 */
    public boolean outline = false;
    /** 线框扫描半径（方块）。 */
    public int outlineRadius = 48;
    /** GUI 是否列出全部方块（默认只列自动识别出的岩石/矿物类）。 */
    public boolean showAllBlocks = false;
    /** 是否在左上角显示当前模式与全亮状态。 */
    public boolean showHud = true;

    public static XrayConfig load() {
        Path path = path();
        try {
            if (Files.exists(path)) {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                // 记事本等编辑器会写入 BOM，Gson 会因此解析失败，这里先剥掉。
                if (!json.isEmpty() && json.charAt(0) == '\uFEFF') {
                    json = json.substring(1);
                }
                XrayConfig loaded = GSON.fromJson(json, XrayConfig.class);
                if (loaded != null) {
                    XrayFilter.setConfig(loaded.sanitized());
                    GT6CEXray.LOGGER.info("已加载配置 {}：mode={}，隐藏 {} 项，关注 {} 项",
                            path.getFileName(), XrayFilter.config().mode,
                            XrayFilter.config().hidden.size(), XrayFilter.config().focus.size());
                    return XrayFilter.config();
                }
            }
        } catch (IOException | JsonSyntaxException e) {
            GT6CEXray.LOGGER.warn("无法读取 {}，将使用默认配置", path, e);
        }
        XrayConfig fresh = new XrayConfig();
        try {
            fresh.hidden.addAll(BlockClassifier.defaultHiddenIds());
        } catch (RuntimeException e) {
            GT6CEXray.LOGGER.warn("生成默认隐藏清单失败（注册表或标签尚未就绪）", e);
        }
        XrayFilter.setConfig(fresh);
        GT6CEXray.LOGGER.info("使用默认配置：隐藏 {} 项", fresh.hidden.size());
        return fresh;
    }


    public void save() {
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            GT6CEXray.LOGGER.error("保存 {} 失败", path, e);
        }
    }

    private XrayConfig sanitized() {
        if (mode == null) {
            mode = Mode.OFF;
        }
        if (hidden == null) {
            hidden = new ArrayList<>();
        }
        if (focus == null) {
            focus = new ArrayList<>();
        }
        hidden.removeIf(s -> s == null || s.isBlank());
        focus.removeIf(s -> s == null || s.isBlank());
        outlineRadius = Math.max(8, Math.min(128, outlineRadius));
        return this;
    }

    private static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve(GT6CEXray.MODID + ".json");
    }
}
