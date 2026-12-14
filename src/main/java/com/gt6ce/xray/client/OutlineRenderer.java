package com.gt6ce.xray.client;

import com.gt6ce.xray.XrayFilter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * 关注方块的线框描边。
 *
 * <p>用区块 section 的 {@code maybeHas} 先做一次调色板级筛选，只有真正含关注方块的
 * section 才会逐个方块扫描，避免每帧遍历上万个位置。</p>
 */
public final class OutlineRenderer {
    private static final int MAX_BOXES = 6000;

    private OutlineRenderer() {
    }

    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        if (!XrayFilter.outlineEnabled()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }

        Vec3 camera = event.getCamera().getPosition();
        int radius = XrayFilter.config().outlineRadius;
        int cameraX = (int) Math.floor(camera.x);
        int cameraY = (int) Math.floor(camera.y);
        int cameraZ = (int) Math.floor(camera.z);

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);

        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        int drawn = 0;
        int chunkRadius = (radius >> 4) + 1;
        int centerChunkX = SectionPos.blockToSectionCoord(cameraX);
        int centerChunkZ = SectionPos.blockToSectionCoord(cameraZ);

        for (int dx = -chunkRadius; dx <= chunkRadius && drawn < MAX_BOXES; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius && drawn < MAX_BOXES; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(centerChunkX + dx, centerChunkZ + dz);
                if (chunk == null) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                int minSectionY = level.getMinSection();
                int chunkX = chunk.getPos().getMinBlockX();
                int chunkZ = chunk.getPos().getMinBlockZ();

                for (int index = 0; index < sections.length && drawn < MAX_BOXES; index++) {
                    LevelChunkSection section = sections[index];
                    if (section == null || section.hasOnlyAir() || !section.maybeHas(XrayFilter::isFocus)) {
                        continue;
                    }
                    int baseY = (minSectionY + index) << 4;

                    for (int localY = 0; localY < 16 && drawn < MAX_BOXES; localY++) {
                        int worldY = baseY + localY;
                        if (Math.abs(worldY - cameraY) > radius) {
                            continue;
                        }
                        for (int localX = 0; localX < 16 && drawn < MAX_BOXES; localX++) {
                            int worldX = chunkX + localX;
                            if (Math.abs(worldX - cameraX) > radius) {
                                continue;
                            }
                            for (int localZ = 0; localZ < 16; localZ++) {
                                int worldZ = chunkZ + localZ;
                                if (Math.abs(worldZ - cameraZ) > radius) {
                                    continue;
                                }
                                BlockState state = section.getBlockState(localX, localY, localZ);
                                if (!XrayFilter.isFocus(state)) {
                                    continue;
                                }
                                AABB box = new AABB(worldX, worldY, worldZ, worldX + 1, worldY + 1, worldZ + 1)
                                        .inflate(0.0015);
                                if (!event.getFrustum().isVisible(box)) {
                                    continue;
                                }
                                LevelRenderer.renderLineBox(poseStack, lines, box, 0.25F, 0.95F, 1.0F, 0.85F);
                                if (++drawn >= MAX_BOXES) {
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }

        buffers.endBatch(RenderType.lines());
        poseStack.popPose();
    }
}
