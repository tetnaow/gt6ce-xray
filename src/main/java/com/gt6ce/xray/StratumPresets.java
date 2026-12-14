package com.gt6ce.xray;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * GT6CE 的岩层清单。
 *
 * <p>一个条目可以对应多个方块（比如"原版石头"同时包含石头与深板岩）。
 * GT6CE 的方块命名在不同版本间变过：1.0.9 是 {@code gt6ce:stone_marble_stone}，
 * 早期版本是 {@code gt6ce:stone_marble}。所以解析时按候选顺序尝试：
 * {@code <base>_stone} → {@code gt6ce:<base>} → {@code minecraft:<base>}。</p>
 */
public final class StratumPresets {
    public record Stratum(String zhName, List<String> bases) {
        public Stratum(String zhName, String... bases) {
            this(zhName, List.of(bases));
        }
    }

    private static final List<Stratum> STRATA = List.of(
            // 原版方块：GT6CE 的世界生成会把它们当作地层铺开
            new Stratum("原版石头", "stone", "deepslate"),
            new Stratum("花岗岩", "granite"),
            new Stratum("闪长岩", "diorite"),
            new Stratum("安山岩", "andesite"),
            new Stratum("凝灰岩", "tuff"),
            new Stratum("玄武岩", "basalt"),
            // GT6CE 自己的岩层
            new Stratum("石灰岩", "stone_limestone"),
            new Stratum("大理石", "stone_marble"),
            new Stratum("页岩", "stone_shale"),
            new Stratum("板岩", "stone_slate"),
            new Stratum("石英岩", "stone_quartzite"),
            new Stratum("绿片岩", "stone_greenschist"),
            new Stratum("蓝片岩", "stone_blueschist"),
            new Stratum("黑花岗岩", "stone_granite_black"),
            new Stratum("红花岗岩", "stone_granite_red"),
            new Stratum("金伯利岩", "stone_kimberlite"),
            new Stratum("科马提岩", "stone_komatiite"),
            new Stratum("石膏", "stone_gypsum"),
            new Stratum("盐岩", "stone_salt")
    );

    private StratumPresets() {
    }

    public static List<Stratum> all() {
        return STRATA;
    }

    /** 解析条目对应的所有方块；模组没装或版本改名就返回空列表。 */
    public static List<Block> resolveAll(Stratum stratum) {
        Set<Block> out = new LinkedHashSet<>();
        for (String base : stratum.bases()) {
            resolveBase(base).ifPresent(out::add);
        }
        return new ArrayList<>(out);
    }

    private static Optional<Block> resolveBase(String base) {
        String[] candidates = {
                "gt6ce:" + base + "_stone",
                "gt6ce:" + base,
                "minecraft:" + base
        };
        for (String candidate : candidates) {
            ResourceLocation key = ResourceLocation.tryParse(candidate);
            if (key == null) {
                continue;
            }
            Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(key);
            if (block.isPresent()) {
                return block;
            }
        }
        return Optional.empty();
    }

    /** 只返回当前游戏里真实存在的岩层。 */
    public static List<Stratum> available() {
        List<Stratum> out = new ArrayList<>();
        for (Stratum stratum : STRATA) {
            if (!resolveAll(stratum).isEmpty()) {
                out.add(stratum);
            }
        }
        return out;
    }
}
