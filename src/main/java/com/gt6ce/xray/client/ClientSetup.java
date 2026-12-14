package com.gt6ce.xray.client;

import com.gt6ce.xray.GT6CEXray;
import com.gt6ce.xray.XrayConfig;
import com.gt6ce.xray.XrayFilter;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

/** 客户端装配：快捷键、配置加载、每帧逻辑、线框渲染。 */
public final class ClientSetup {
    public static final String KEY_CATEGORY = "key.categories." + GT6CEXray.MODID;
    public static final KeyMapping OPEN_MENU = new KeyMapping(
            "key." + GT6CEXray.MODID + ".open",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            KEY_CATEGORY);

    private ClientSetup() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientSetup::registerKeys);
        modBus.addListener(ClientSetup::onClientSetup);
        NeoForge.EVENT_BUS.addListener(ClientSetup::onClientTick);
        NeoForge.EVENT_BUS.addListener(OutlineRenderer::onRenderLevelStage);
        NeoForge.EVENT_BUS.addListener(HudOverlay::onRenderGui);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_MENU);
    }

    /** 注册表已经就绪，这时才能安全地按方块 ID 解析默认清单。 */
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            XrayConfig.load();
            GT6CEXray.LOGGER.info("渲染后端：{}",
                    ModList.get().isLoaded("sodium")
                            ? "Sodium（LevelSlice 过滤）"
                            : "原版（区块网格过滤）");
        });
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (OPEN_MENU.consumeClick()) {
            if (minecraft.screen == null && minecraft.level != null) {
                minecraft.setScreen(new XrayScreen());
            }
        }
    }
}
