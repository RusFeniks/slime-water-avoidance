package com.kasai.slime_water_avoidance.mixin;

import com.ludwici.slimeoverhaul.entity.custom.elementals.FlameSlime;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Огненный слизень в воде выпускает пар. Применяется только на клиенте. */
@Mixin(LivingEntity.class)
public abstract class FlameSlimeSteamMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void rift$steam(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof FlameSlime flameSlime) || !flameSlime.isAlive() || !flameSlime.isInWater()) {
            return;
        }
        var random = self.getRandom();

        // Шипение как при встрече лавы и воды, но не каждый тик.
        if (self.tickCount % 20 == 0) {
            self.playSound(SoundEvents.LAVA_EXTINGUISH, 0.25F, 0.9F + random.nextFloat() * 0.2F);
        }

        if (self.tickCount % 3 != 0) {
            return;
        }

        for (int i = 0; i < 4; i++) {
            self.level().addParticle(
                ParticleTypes.WHITE_SMOKE,
                self.getX() + (random.nextDouble() - 0.5),
                self.getY() + self.getBbHeight() * 0.7 + random.nextDouble() * 0.2,
                self.getZ() + (random.nextDouble() - 0.5),
                (random.nextDouble() - 0.5) * 0.02,
                0.02 + random.nextDouble() * 0.03,
                (random.nextDouble() - 0.5) * 0.02
            );
        }
    }
}
