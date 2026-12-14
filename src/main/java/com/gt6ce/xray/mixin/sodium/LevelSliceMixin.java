package com.gt6ce.xray.mixin.sodium;

import com.gt6ce.xray.XrayFilter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sodium 版的区块网格过滤。
 *
 * <p>Sodium 不使用 {@code BlockRenderDispatcher}，它把要渲染的区块数据复制进
 * {@code LevelSlice}，然后由 {@code ChunkBuilderMeshingTask} 遍历。所有读取都经过
 * {@code LevelSlice.getBlockState}，所以让被隐藏的方块在这里变成空气，就等于同时做到了三件事：</p>
 *
 * <ol>
 *   <li>该方块自己不产生几何体（遍历时 {@code isAir()} 直接跳过，流体同理）；</li>
 *   <li>邻居的面剔除（{@code BlockOcclusionCache.shouldDrawSide} 也读这个方法）看到空气，
 *       于是矿石朝向被隐藏方块的一面会被画出来，不会只剩"空洞"；</li>
 *   <li>遮挡图（{@code VisGraph.setOpaque}）不再把被隐藏的岩石算作实心，
 *       深处被岩石包住的区块也就不会被 Sodium 判成"看不见"。</li>
 * </ol>
 *
 * <p>光照不用单独处理：Sodium 的 {@code LightDataAccess} 对非实心格子会调用
 * {@code LevelRenderer.getLightColor}，本模组已有的全亮 Mixin 就在那里生效。</p>
 *
 * <p>目标类以字符串声明，避免编译期依赖 Sodium；是否 apply 由
 * {@code SodiumCompatMixinPlugin} 在运行时决定。</p>
 */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice")
public abstract class LevelSliceMixin {
    private static boolean gt6ce_xray$probeLogged;

    @Inject(
            method = "getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void gt6ce_xray$hideBlock(int blockX, int blockY, int blockZ,
                                      CallbackInfoReturnable<BlockState> cir) {
        BlockState state = cir.getReturnValue();
        if (state == null) {
            return;
        }
        if (!gt6ce_xray$probeLogged) {
            gt6ce_xray$probeLogged = true;
            com.gt6ce.xray.GT6CEXray.LOGGER.info("Sodium Mixin 已生效：LevelSlice 取块 {}，过滤激活={}",
                    state, XrayFilter.active());
        }
        if (XrayFilter.hides(state)) {
            cir.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
