package com.gt6ce.xray.mixin;

import com.gt6ce.xray.XrayFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 透视时关闭面剔除：被隐藏的邻居方块不再"挡住"矿石的朝向面，
 * 否则矿石只会剩下裸露在空气里的那一两个面，看起来像残缺的坑。
 */
@Mixin(Block.class)
public abstract class BlockMixin {
    @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
    private static void gt6ce_xray$forceRenderFace(BlockState state, BlockGetter level, BlockPos pos, Direction side,
                                                   BlockPos neighborPos, CallbackInfoReturnable<Boolean> cir) {
        if (XrayFilter.forceAllFaces()) {
            cir.setReturnValue(true);
        }
    }
}
