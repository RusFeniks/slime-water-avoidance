package com.kasai.slime_water_avoidance.mixin;

import com.kasai.slime_water_avoidance.WaterAvoidance;
import com.ludwici.slimeoverhaul.entity.custom.BaseSlime;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Подменяет направление прыжка в спокойном состоянии и при агрессии.
 * При контакте с водой направление к суше перекрывает даже атакующий гол.
 */
@Mixin(targets = {
    "com.ludwici.slimeoverhaul.entity.custom.BaseSlime$SlimeRandomDirectionGoal",
    "com.ludwici.slimeoverhaul.entity.custom.BaseSlime$SlimeAttackGoal"
})
public abstract class SlimeGoalMixin {
    // Классы Slime Overhaul не маппируются: multi-target миксин обязан отключить ремап.
    @Final
    @Shadow(remap = false)
    private BaseSlime slime;

    @ModifyArg(
        method = "tick",
        remap = false,
        at = @At(
            value = "INVOKE",
            target = "Lcom/ludwici/slimeoverhaul/entity/custom/BaseSlime$SlimeMoveControl;setDirection(FZ)V",
            remap = false
        ),
        index = 0
    )
    private float rift$safeDirection(float yawDegrees) {
        if (!WaterAvoidance.isApplicable(this.slime)) {
            return yawDegrees;
        }
        if (this.slime.isInWater()) {
            return WaterAvoidance.dryDirection(this.slime);
        }
        if (WaterAvoidance.isTargetInWater(this.slime)) {
            // Цель в воде: держим постоянную сторону вдоль берега, считая от позиции цели,
            // а не от текущего yRot — иначе направление «закручивается» каждый тик.
            assert this.slime.getTarget() != null;
            float towardTarget = WaterAvoidance.yawTowards(this.slime, this.slime.getTarget());
            return WaterAvoidance.safeDirection(this.slime, towardTarget + 90.0F);
        }
        return WaterAvoidance.safeDirection(this.slime, yawDegrees);
    }
}
