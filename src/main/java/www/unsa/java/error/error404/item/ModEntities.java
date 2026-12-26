package www.unsa.java.error.error404.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import www.unsa.java.error.error404.JavaError404;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(Registries.ENTITY_TYPE, JavaError404.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ExceptionBomb>> EXCEPTION_BOMB =
        ENTITIES.register("exception_bomb", () ->
            EntityType.Builder.<ExceptionBomb>of(ExceptionBomb::new, MobCategory.MISC)
                .sized(0.25f, 0.25f)
                .clientTrackingRange(4)
                .updateInterval(10)
                .build("exception_bomb"));
}