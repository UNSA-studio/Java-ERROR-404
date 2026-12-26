package www.unsa.java.error.error404.enchantment;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import www.unsa.java.error.error404.JavaError404;
import www.unsa.java.error.error404.network.CrashType;
import www.unsa.java.error.error404.util.CrashHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * 附魔的实际效果。
 * 1.21.1 的附魔定义是数据包 JSON（data/java_error_404/enchantment/*.json），
 * 但效果逻辑要自己在 Java 里接事件 —— 这里提供统一的查询与触发入口。
 *
 * 四个附魔：
 *  - exception_propagation 异常传播：命中时把异常类型扩散给附近敌人
 *  - exception_chain       异常连锁：连续命中同一目标会累加自动化级别
 *  - memory_leak           内存泄漏：每次命中在目标身上泄漏一块内存
 *  - recursion             递归深潜：等级越高，投出的错误越深（栈溢出）
 */
public class ModEnchantments {

    public static final ResourceKey<Enchantment> EXCEPTION_PROPAGATION = key("exception_propagation");
    public static final ResourceKey<Enchantment> EXCEPTION_CHAIN = key("exception_chain");
    public static final ResourceKey<Enchantment> MEMORY_LEAK = key("memory_leak");
    public static final ResourceKey<Enchantment> RECURSION = key("recursion");

    private static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(JavaError404.MODID, name));
    }

    /** 读取附魔等级，没有这个附魔就返回 0 */
    public static int level(ItemStack stack, ServerLevel level, ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = level.registryAccess()
            .registryOrThrow(Registries.ENCHANTMENT)
            .getHolder(key)
            .orElse(null);
        if (holder == null) return 0;
        return net.minecraft.world.item.enchantment.EnchantmentHelper
            .getItemEnchantmentLevel(holder, stack);
    }

    public static int exceptionPropagation(ItemStack stack, ServerLevel level) {
        return level(stack, level, EXCEPTION_PROPAGATION);
    }

    public static int exceptionChain(ItemStack stack, ServerLevel level) {
        return level(stack, level, EXCEPTION_CHAIN);
    }

    public static int memoryLeak(ItemStack stack, ServerLevel level) {
        return level(stack, level, MEMORY_LEAK);
    }

    public static int recursion(ItemStack stack, ServerLevel level) {
        return level(stack, level, RECURSION);
    }

    /**
     * 附魔：递归深潜 —— 等级越高，最终抛出的错误越"深"。
     * Lv1 = StackOverflowError，Lv2 = OutOfMemoryError，Lv3 = 两者叠加（先溢出再 OOM）。
     */
    public static CrashType recursionType(int level, CrashType base) {
        if (level <= 0) return base;
        return switch (level) {
            case 1 -> CrashType.STACK_OVERFLOW;
            case 2 -> CrashType.OUT_OF_MEMORY;
            default -> CrashType.CLASS_NOT_FOUND; // 最深：类型都找不到
        };
    }
}