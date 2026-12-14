package com.gt6ce.xray.mixin;

import com.gt6ce.xray.XrayFilter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 区块网格构建时丢弃被过滤的方块。
 *
 * <p>只有 {@code SectionCompiler} 走 {@code renderBatched}，物品栏/手持渲染走
 * {@code renderSingleBlock}，所以这里取消不会影响 GUI 与掉落物外观。</p>
 */
@Mixin(BlockRenderDispatcher.class)
public abstract class BlockRenderDispatcherMixin {
    private static boolean gt6ce_xray$probeLogged;

    @Inject(
            method = "renderBatched(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;"
                    + "Lnet/neoforged/neoforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void gt6ce_xray$hideBlock(BlockState state, BlockPos pos, BlockAndTintGetter level, PoseStack poseStack,
                                      VertexConsumer consumer, boolean checkSides, RandomSource random,
                                      ModelData modelData, RenderType renderType, CallbackInfo ci) {
        if (!gt6ce_xray$probeLogged) {
            gt6ce_xray$probeLogged = true;
            com.gt6ce.xray.GT6CEXray.LOGGER.info("Mixin 已生效：首个方块 {}，过滤激活={}", state,
                    XrayFilter.active());
        }
        if (XrayFilter.hides(state)) {
            ci.cancel();
        }
    }
}
