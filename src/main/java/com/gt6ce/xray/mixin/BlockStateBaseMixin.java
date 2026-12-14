package com.gt6ce.xray.mixin;

import com.gt6ce.xray.XrayFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 关掉环境光遮蔽（AO）造成的压暗。
 *
 * <p>为了透视，我们把所有面都强制渲染了（{@code Block.shouldRenderFace} 恒 true），
 * 于是大量"埋在地层里"的面也进入渲染。这些面四个方向都被实心方块包围，AO 会把每个顶点
 * 的 shade 压到 0.2 左右——即使光照明亮（0xF000F0），画面看上去也是黑的。
 *
 * <p>过滤开启时把 shade 恒定为 1.0，让方块呈现纯粹的贴图颜色。</p>
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    @Inject(method = "getShadeBrightness", at = @At("HEAD"), cancellable = true)
    private void gt6ce_xray$flattenShade(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (XrayFilter.active()) {
            cir.setReturnValue(1.0F);
        }
    }
}
