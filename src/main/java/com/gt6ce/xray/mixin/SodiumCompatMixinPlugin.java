package com.gt6ce.xray.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * 让 {@code gt6ce_xray.sodium.mixins.json} 只在装了 Sodium（或兼容的 Sodium 分支）时生效。
 *
 * <p>Mixin 配置本身是静态的，没装 Sodium 时直接 apply 会因为找不到目标类而崩游戏，
 * 所以这里用 {@link IMixinConfigPlugin#shouldApplyMixin} 在真正 apply 的那一刻检查目标类是否存在：
 * 早于任何 Sodium 代码执行，也不依赖 ModList 是否已经初始化。</p>
 */
public final class SodiumCompatMixinPlugin implements IMixinConfigPlugin {
    /** 取一个 Sodium 核心类作为探针；能读到它的 class 资源就说明 Sodium 在类路径上。 */
    private static final String SODIUM_PROBE_CLASS = "net.caffeinemc.mods.sodium.client.world.LevelSlice";
    private static final String SODIUM_PROBE_RESOURCE = "net/caffeinemc/mods/sodium/client/world/LevelSlice.class";

    private Boolean sodiumPresent;

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return sodiumPresent();
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    private boolean sodiumPresent() {
        Boolean cached = this.sodiumPresent;
        if (cached == null) {
            cached = detect(Thread.currentThread().getContextClassLoader());
            this.sodiumPresent = cached;
        }
        return cached;
    }

    private static boolean detect(ClassLoader loader) {
        if (loader != null && loader.getResource(SODIUM_PROBE_RESOURCE) != null) {
            return true;
        }
        try {
            // 资源方式失败时再退回类加载探测（不初始化，避免提前触发 Sodium 的静态初始化）。
            Class.forName(SODIUM_PROBE_CLASS, false, loader != null ? loader : SodiumCompatMixinPlugin.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
