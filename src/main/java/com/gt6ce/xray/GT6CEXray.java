package com.gt6ce.xray;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

import com.gt6ce.xray.client.ClientSetup;

/**
 * GT6CE Xray —— 纯客户端地层透视辅助。
 *
 * <p>整个模组只在客户端加载：所有过滤都发生在本地区块网格构建阶段，不读取也不改写任何服务端数据，
 * 也不注册任何网络包。</p>
 */
@Mod(value = GT6CEXray.MODID, dist = Dist.CLIENT)
public final class GT6CEXray {
    public static final String MODID = "gt6ce_xray";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GT6CEXray(IEventBus modBus) {
        ClientSetup.init(modBus);
        LOGGER.info("GT6CE Xray initialised (client-only, no networking).");
    }
}
