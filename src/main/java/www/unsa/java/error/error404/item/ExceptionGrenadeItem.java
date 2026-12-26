package www.unsa.java.error.error404.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import www.unsa.java.error.error404.network.CrashType;

/**
 * ExceptionGrenade — 异常手雷。
 * 右键投出，命中实体时把异常写到目标身上并立即致命，
 * 目标玩家会收到对应的异常（致命走 JVM 崩溃 / 非致命走断连）。
 */
public class ExceptionGrenadeItem extends Item {
    private final CrashType crashType;
    private final boolean fatal;

    public ExceptionGrenadeItem(CrashType crashType, boolean fatal) {
        super(new Properties().stacksTo(16));
        this.crashType = crashType;
        this.fatal = fatal;
    }

    public CrashType getCrashType() { return crashType; }
    public boolean isFatal() { return fatal; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5f, 0.4f / (level.random.nextFloat() * 0.4f + 0.8f));

        if (!level.isClientSide) {
            ExceptionBomb bomb = new ExceptionBomb(level, player, crashType, fatal);
            bomb.setItem(stack);
            bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.5f, 1.0f);
            level.addFreshEntity(bomb);
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}