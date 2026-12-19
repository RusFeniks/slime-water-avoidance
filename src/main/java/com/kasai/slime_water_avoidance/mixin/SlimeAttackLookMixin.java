package com.kasai.slime_water_avoidance.mixin;

import com.kasai.slime_water_avoidance.WaterAvoidance;
import com.ludwici.slimeoverhaul.entity.custom.BaseSlime;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Атакующий гол поворачивает тело к цели каждый тик. Если цель в воде (или слизень сам в ней),
 * это конфликтует с направлением к берегу и выглядит как дёрганье — подавляем поворот.
 */
@Mixin(targets = "com.ludwici.slimeoverhaul.entity.custom.BaseSlime$SlimeAttackGoal", remap = false)
public abstract class SlimeAttackLookMixin {
    @Final
    @Shadow(remap = false)
    private BaseSlime slime;

    @Redirect(
        method = "tick",
        remap = false,
        at = @At(
            value = "INVOKE",
            target = "Lcom/ludwici/slimeoverhaul/entity/custom/BaseSlime;lookAt(Lnet/minecraft/world/entity/Entity;FF)V",
            remap = false
        )
    )
    private void rift$lookAt(BaseSlime slime, Entity target, float maxYRotIncrease, float maxXRotIncrease) {
        if (WaterAvoidance.isApplicable(this.slime)
            && (this.slime.isInWater() || WaterAvoidance.isTargetInWater(this.slime))) {
            return;
        }
        slime.lookAt(target, maxYRotIncrease, maxXRotIncrease);
    }
}
