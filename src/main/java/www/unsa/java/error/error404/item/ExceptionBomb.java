package www.unsa.java.error.error404.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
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
 * ExceptionBomb — 异常手雷的弹体。
 * 命中实体时把异常写进目标（玩家走 persistent data → 死亡逻辑），并立即致命一击。
 */
public class ExceptionBomb extends ThrowableItemProjectile {
    public static final String TAG_BOMB = "java_error_404_bomb_type";

    public ExceptionBomb(EntityType<? extends ExceptionBomb> type, Level level) {
        super(type, level);
    }

    public ExceptionBomb(Level level, LivingEntity shooter, CrashType crashType, boolean fatal) {
        super(ModEntities.EXCEPTION_BOMB.get(), shooter, level);
        CompoundTag tag = getPersistentData();
        tag.putString("j404_bomb_type", crashType.name());
        tag.putBoolean("j404_bomb_fatal", fatal);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.EXCEPTION_GRENADE_FATAL.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;

        String typeName = getPersistentData().getString("j404_bomb_type");
        boolean fatal = getPersistentData().getBoolean("j404_bomb_fatal");
        CrashType crashType;
        try { crashType = CrashType.valueOf(typeName); }
        catch (IllegalArgumentException e) { crashType = CrashType.NULL_POINTER; }

        if (result.getEntity() instanceof LivingEntity living) {
            if (living instanceof Player victim) {
                CompoundTag data = victim.getPersistentData();
                data.putString(ExceptionItem.TAG_CRASH_TYPE, crashType.name());
                data.putBoolean(ExceptionItem.TAG_CAUSES_CRASH, fatal);
                data.putBoolean(ExceptionItem.TAG_IS_SUICIDE, false);
            }
            living.hurt(damageSources().genericKill(), Float.MAX_VALUE);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) discard();
    }
}