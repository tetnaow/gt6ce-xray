package com.gt6ce.xray.mixin;

import com.gt6ce.xray.GT6CEXray;
import com.gt6ce.xray.XrayFilter;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 全亮：透视/隔离模式下把方块光照拉满，方便看清地下暗处的矿脉。
 *
 * <p>{@code LevelRenderer.getLightColor} 是方块渲染（含 AO 缓存）的取光入口，
 * 改这里既覆盖平滑光照也覆盖平面光照，而且完全不动世界数据。</p>
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Unique
    private static final int GT6CE_XRAY_FULL_BRIGHT = 0xF000F0;

    @Unique
    private static boolean gt6ce_xray$logged;

    @Inject(
            method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void gt6ce_xray$fullbright(BlockAndTintGetter level, BlockState state, BlockPos pos,
                                              CallbackInfoReturnable<Integer> cir) {
        if (!gt6ce_xray$logged) {
            gt6ce_xray$logged = true;
            GT6CEXray.LOGGER.info("全亮 Mixin 已生效：fullbright={}", XrayFilter.fullbright());
        }
        if (XrayFilter.fullbright()) {
            cir.setReturnValue(GT6CE_XRAY_FULL_BRIGHT);
        }
    }
}
