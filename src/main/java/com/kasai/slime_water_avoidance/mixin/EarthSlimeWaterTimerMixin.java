package com.kasai.slime_water_avoidance.mixin;

import com.ludwici.slimeoverhaul.entity.custom.elementals.EarthSlime;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Грязевой слизень, долго пробывший в воде, превращается в зелёного на единицу меньше. */
@Mixin(LivingEntity.class)
public abstract class EarthSlimeWaterTimerMixin {
    /** 10 секунд при 20 тиках в секунду. */
    @Unique
    private static final int TRANSFORM_TICKS = 200;

    @Unique
    private int rift$waterTicks;

    @Inject(method = "tick", at = @At("TAIL"))
    private void rift$trackWater(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof EarthSlime earth) || !earth.isAlive() || self.level().isClientSide) {
            return;
        }

        if (!earth.isInWater()) {
            this.rift$waterTicks = 0;
            return;
        }
        if (++this.rift$waterTicks < TRANSFORM_TICKS) {
            return;
        }
        this.rift$waterTicks = 0;

        int size = earth.getSize();
        double x = earth.getX();
        double y = earth.getY();
        double z = earth.getZ();
        float yRot = earth.getYRot();
        var motion = earth.getDeltaMovement();

        // Грязь смылась: лут и эффект перед превращением или исчезновением.
        rift$dropDirt(self, x, y, z);
        earth.discard();

        if (size <= 1) {
            return;
        }

        Slime slime = EntityType.SLIME.create(self.level());
        if (slime == null) {
            return;
        }
        slime.setSize(size - 1, true);
        slime.setPos(x, y, z);
        slime.setYRot(yRot);
        slime.setDeltaMovement(motion);
        self.level().addFreshEntity(slime);
    }

    /** Смытая грязь: 1–3 шарика, всплеск воды и звук слизня. */
    @Unique
    private static void rift$dropDirt(LivingEntity self, double x, double y, double z) {
        var random = self.getRandom();

        Item item = BuiltInRegistries.ITEM.get(
            ResourceLocation.fromNamespaceAndPath("slimeoverhaul", "earth_slime_ball")
        );

        self.level().addFreshEntity(new ItemEntity(
            self.level(), x, y, z,
            new ItemStack(item, 1 + random.nextInt(2))
        ));

        for (int i = 0; i < 20; i++) {
            self.level().addParticle(
                ParticleTypes.SPLASH,
                x + (random.nextDouble() - 0.5) * 0.8,
                y + random.nextDouble() * 0.5,
                z + (random.nextDouble() - 0.5) * 0.8,
                (random.nextDouble() - 0.5) * 0.15,
                random.nextDouble() * 0.15,
                (random.nextDouble() - 0.5) * 0.15
            );
        }
        self.playSound(SoundEvents.SLIME_SQUISH, 1.0F, 0.8F + random.nextFloat() * 0.4F);
    }
}
