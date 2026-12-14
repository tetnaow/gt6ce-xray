package com.gt6ce.xray;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 根据标签与方块 ID 猜测一个方块是"矿石"还是"岩石/泥土这类填充方块"。
 *
 * <p>目标是开箱即用：GT6CE 的岩层方块（{@code stone_marble} 之类）、原版石头泥土、
 * 以及常见矿物模组的矿石都能被自动归类，玩家再在 GUI 里微调。</p>
 */
public final class BlockClassifier {
    private static final TagKey<Block> C_ORES = BlockTags.create(ResourceLocation.fromNamespaceAndPath("c", "ores"));
    private static final TagKey<Block> FORGE_ORES = BlockTags.create(ResourceLocation.fromNamespaceAndPath("forge", "ores"));
    private static final TagKey<Block> C_STONES = BlockTags.create(ResourceLocation.fromNamespaceAndPath("c", "stones"));
    private static final TagKey<Block> C_COBBLESTONES = BlockTags.create(ResourceLocation.fromNamespaceAndPath("c", "cobblestones"));

    /** 岩层/土壤类 ID 前缀，覆盖原版与 GT6CE 的命名习惯。 */
    private static final String[] FILLER_PREFIXES = {
            "stone", "rock", "dirt", "grass_block", "sand", "gravel", "clay", "deepslate", "tuff",
            "granite", "diorite", "andesite", "basalt", "marble", "limestone", "slate", "shale",
            "schist", "kimberlite", "quartzite", "komatiite", "calcite", "mud", "snow_block",
            "moss_block", "podzol", "mycelium", "soul_soil", "blackstone", "dripstone", "pointed_dripstone"
    };

    /**
     * 「岩石预设」的白名单：打开后只有这些岩石保持可见，其余填充方块（含紫水晶洞那一套）全部隐藏。
     *
     * <p>原版五种 + GT6CE 的十一种岩层。GT6CE 1.0.9 的岩层方块带 {@code _stone} 后缀，
     * 早期版本没有，两种命名都列进白名单。</p>
     */
    private static final Set<String> PRESET_KEPT_ROCKS = Set.of(
            // 原版：花岗岩、闪长岩、安山岩、凝灰岩、玄武岩
            "minecraft:granite", "minecraft:diorite", "minecraft:andesite", "minecraft:tuff", "minecraft:basalt",
            // GT6CE 岩层（带 _stone 与不带 _stone 两种命名）
            "gt6ce:stone_limestone", "gt6ce:stone_limestone_stone",
            "gt6ce:stone_marble", "gt6ce:stone_marble_stone",
            "gt6ce:stone_shale", "gt6ce:stone_shale_stone",
            "gt6ce:stone_slate", "gt6ce:stone_slate_stone",
            "gt6ce:stone_blueschist", "gt6ce:stone_blueschist_stone",
            "gt6ce:stone_greenschist", "gt6ce:stone_greenschist_stone",
            "gt6ce:stone_quartzite", "gt6ce:stone_quartzite_stone",
            "gt6ce:stone_komatiite", "gt6ce:stone_komatiite_stone",
            "gt6ce:stone_kimberlite", "gt6ce:stone_kimberlite_stone",
            "gt6ce:stone_granite_black", "gt6ce:stone_granite_black_stone",
            "gt6ce:stone_granite_red", "gt6ce:stone_granite_red_stone");

    /** 名字不像地层、但视觉上属于"洞穴装饰"的方块：一律按填充块处理，两个预设都会隐藏。 */
    private static final Set<String> FORCED_FILLER = Set.of(
            "minecraft:smooth_basalt", "minecraft:calcite",
            "minecraft:amethyst_block", "minecraft:budding_amethyst",
            "minecraft:amethyst_cluster", "minecraft:large_amethyst_bud",
            "minecraft:medium_amethyst_bud", "minecraft:small_amethyst_bud");

    /** 名字像石头、但带交互界面的功能方块，藏掉会让人对着空气点右键。 */
    private static final Set<String> NON_TERRAIN_BLOCKS = Set.of("minecraft:stonecutter");

    private BlockClassifier() {
    }

    public static boolean isOre(BlockState state) {
        if (state.is(C_ORES) || state.is(FORGE_ORES)) {
            return true;
        }
        // 注意：必须用去掉命名空间的 path 来匹配，否则 "gt6ce:ore_gold" 永远匹配不到 "ore" 前缀。
        String name = name(state.getBlock());
        return name.startsWith("ore") || name.endsWith("_ore") || name.endsWith("_ores") || name.contains("_ore_");
    }

    public static boolean isFiller(BlockState state) {
        if (isOre(state)) {
            return false;
        }
        Block block = state.getBlock();
        // 有方块实体的多半是机器/容器，不要因为名字像石头就误伤。
        if (block instanceof EntityBlock || NON_TERRAIN_BLOCKS.contains(path(block))) {
            return false;
        }
        // 紫水晶洞这类"洞穴装饰"：名字不含地层关键词，但视觉上必须能一起隐藏。
        if (FORCED_FILLER.contains(path(block))) {
            return true;
        }
        if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(C_STONES) || state.is(C_COBBLESTONES)) {
            return true;
        }
        String name = name(block);
        for (String prefix : FILLER_PREFIXES) {
            if (name.equals(prefix) || name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /** 默认透视清单：注册表里所有被判定为填充方块的东西，但保留原版花岗岩/闪长岩/安山岩/玄武岩。 */
    public static List<String> defaultHiddenIds() {
        List<String> ids = new ArrayList<>();
        for (Block block : rockPresetBlocks()) {
            ids.add(path(block));
        }
        ids.sort(Comparator.naturalOrder());
        return ids;
    }

    /** 「岩石预设」用的方块：全部填充方块，去掉原版那四种装饰性岩石。 */
    public static List<Block> rockPresetBlocks() {
        return fillerBlocks(true);
    }

    /** 全部填充方块（不含矿石）。 */
    public static List<Block> fillerBlocks() {
        return fillerBlocks(false);
    }

    private static List<Block> fillerBlocks(boolean keepDecorativeRocks) {
        List<Block> blocks = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            if (state.isAir() || !isFiller(state)) {
                continue;
            }
            if (keepDecorativeRocks && PRESET_KEPT_ROCKS.contains(path(block))) {
                continue;
            }
            blocks.add(block);
        }
        blocks.sort(Comparator.comparing(BlockClassifier::path));
        return blocks;
    }

    /** 全部矿石方块。 */
    public static List<Block> oreBlocks() {
        List<Block> blocks = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (isOre(block.defaultBlockState())) {
                blocks.add(block);
            }
        }
        blocks.sort(Comparator.comparing(BlockClassifier::path));
        return blocks;
    }

    /** GUI 里列出的候选方块：默认只列"岩石 + 矿石 + 已选中的"，可切换为全部方块。 */
    public static List<Block> candidates(boolean showAll) {
        Set<Block> out = new LinkedHashSet<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            if (state.isAir() || block.asItem() == net.minecraft.world.item.Items.AIR) {
                continue;
            }
            if (showAll || isFiller(state) || XrayFilter.isHiddenBlock(block) || XrayFilter.isFocusBlock(block)) {
                out.add(block);
            }
        }
        List<Block> list = new ArrayList<>(out);
        list.sort(Comparator.comparing(BlockClassifier::path));
        return list;
    }

    /** 完整 ID（含命名空间），用于配置与显示。 */
    public static String path(Block block) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        return key == null ? "minecraft:air" : key.toString().toLowerCase(Locale.ROOT);
    }

    /** 去掉命名空间的方块名，用于前缀/后缀匹配。 */
    private static String name(Block block) {
        String path = path(block);
        int colon = path.indexOf(':');
        return colon >= 0 ? path.substring(colon + 1) : path;
    }
}
