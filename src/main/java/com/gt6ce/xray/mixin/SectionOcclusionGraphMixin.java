package com.gt6ce.xray.mixin;

import com.gt6ce.xray.XrayFilter;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 关闭区块级遮挡剔除。
 *
 * <p>原版会把被整片石头包住的 section 判定为"看不见"从而完全不渲染——那样透视时地下深处
 * 的矿石也永远不画出来。过滤开启时这里直接把视锥内所有 section 都加入渲染列表，
 * 让"被隐藏方块背后"的矿石有几何体可画。</p>
 */
@Mixin(SectionOcclusionGraph.class)
public abstract class SectionOcclusionGraphMixin {
    @Shadow
    @Final
    private ViewArea viewArea;

    @Inject(method = "addSectionsInFrustum", at = @At("HEAD"), cancellable = true)
    private void gt6ce_xray$renderAllSections(Frustum frustum, List<SectionRenderDispatcher.RenderSection> output,
                                               CallbackInfo ci) {
        if (!XrayFilter.active() || this.viewArea == null) {
            return;
        }
        for (SectionRenderDispatcher.RenderSection section : this.viewArea.sections) {
            if (section != null && frustum.isVisible(section.getBoundingBox())) {
                output.add(section);
            }
        }
        ci.cancel();
    }
}
