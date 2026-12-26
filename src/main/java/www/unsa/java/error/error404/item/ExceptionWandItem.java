package www.unsa.java.error.error404.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import www.unsa.java.error.error404.network.CrashType;

import java.util.List;

/**
 * ExceptionWand — 异常法杖。
 * 右键：对 8 格内最近的实体施放一个随机异常。
 * 潜行右键：随机抽取一个异常类型，只用来"看"不触发。
 */
public class ExceptionWandItem extends Item {
    private final CrashType[] pool;
    private final boolean fatal;

    public ExceptionWandItem(CrashType[] pool, boolean fatal) {
        super(new Properties().stacksTo(1));
        this.pool = pool;
        this.fatal = fatal;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isCrouching()) {
            CrashType t = pool[level.random.nextInt(pool.length)];
            player.displayClientMessage(Component.literal(t.javaException()), true);
            return InteractionResultHolder.success(stack);
        }

        if (level.isClientSide) return InteractionResultHolder.success(stack);

        var target = player.level().getEntities(player,
                player.getBoundingBox().inflate(8.0), e -> e instanceof net.minecraft.world.entity.LivingEntity)
            .stream()
            .filter(e -> e != player)
            .findFirst()
            .orElse(null);

        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.0f);

        if (target instanceof net.minecraft.world.entity.LivingEntity living) {
            CrashType chosen = pool[level.random.nextInt(pool.length)];
            if (living instanceof Player victim) {
                CompoundTag data = victim.getPersistentData();
                data.putString(ExceptionItem.TAG_CRASH_TYPE, chosen.name());
                data.putBoolean(ExceptionItem.TAG_CAUSES_CRASH, fatal);
                data.putBoolean(ExceptionItem.TAG_IS_SUICIDE, false);
            }
            living.hurt(player.damageSources().genericKill(), Float.MAX_VALUE);
        }

        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7右键：对 8 格内最近实体施放随机异常"));
        tooltip.add(Component.literal("§7潜行右键：预览一个随机异常类型"));
    }
}