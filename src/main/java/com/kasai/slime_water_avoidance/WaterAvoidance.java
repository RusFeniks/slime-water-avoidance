package com.kasai.slime_water_avoidance;

import com.ludwici.slimeoverhaul.entity.custom.BaseSlime;
import com.ludwici.slimeoverhaul.entity.custom.elementals.EarthSlime;
import com.ludwici.slimeoverhaul.entity.custom.elementals.FlameSlime;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;

/** Проверки воды и выбор безопасного направления прыжка. */
public final class WaterAvoidance {
    /** Насколько вперёд проверяем воду: примерно на один прыжок с небольшим запасом. */
    private static final int SCAN_DISTANCE = 4;

    /** Вода бывает и на уровне ног, и на блок ниже (обычный пруд), и на блок выше. */
    private static final int[] Y_OFFSETS = {0, -1, 1, -2};

    /** Кандидаты на направление: сначала чуть в сторону, затем вдоль берега, затем назад. */
    private static final float[] DIRECTION_OFFSETS = {
        0.0F, 45.0F, -45.0F, 90.0F, -90.0F, 135.0F, -135.0F, 180.0F
    };

    private WaterAvoidance() {
    }

    /** Миксины затрагивают только земляного и огненного слизней. */
    public static boolean isApplicable(BaseSlime slime) {
        return slime instanceof EarthSlime || slime instanceof FlameSlime;
    }

    /** Цель слизня стоит в воде. */
    public static boolean isTargetInWater(BaseSlime slime) {
        return slime.getTarget() != null && slime.getTarget().isInWater();
    }

    /** Yaw, соответствующий направлению от слизня к цели. */
    public static float yawTowards(BaseSlime slime, Entity target) {
        double deltaX = target.getX() - slime.getX();
        double deltaZ = target.getZ() - slime.getZ();
        return (float) Math.toDegrees(Math.atan2(-deltaX, deltaZ));
    }

    /** Нет ли воды на пути прыжка в этом направлении. */
    private static boolean isDirectionClear(BaseSlime slime, float yawDegrees) {
        LevelAccessor level = slime.level();
        BlockPos origin = slime.blockPosition();
        float radians = yawDegrees * Mth.DEG_TO_RAD;
        for (int distance = 1; distance <= SCAN_DISTANCE; distance++) {
            BlockPos pos = origin.offset(
                Math.round(-Mth.sin(radians) * distance),
                0,
                Math.round(Mth.cos(radians) * distance)
            );
            if (hasWater(level, pos)) {
                return false;
            }
        }
        return true;
    }

    /** Ближайшее к желаемому направление, не ведущее в воду. */
    public static float safeDirection(BaseSlime slime, float desiredYaw) {
        if (isDirectionClear(slime, desiredYaw)) {
            return desiredYaw;
        }

        for (float offset : DIRECTION_OFFSETS) {
            if (offset == 0.0F) {
                continue;
            }
            float candidate = desiredYaw + offset;
            if (isDirectionClear(slime, candidate)) {
                return candidate;
            }
        }
        return desiredYaw;
    }

    /** Направление к ближайшему сухому блоку, когда слизень уже в воде. */
    public static float dryDirection(BaseSlime slime) {
        LevelAccessor level = slime.level();
        BlockPos origin = slime.blockPosition();

        for (int radius = 1; radius <= 8; radius++) {
            for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                    if (Math.max(Math.abs(offsetX), Math.abs(offsetZ)) != radius) {
                        continue;
                    }
                    BlockPos pos = origin.offset(offsetX, 0, offsetZ);
                    BlockPos below = pos.below();
                    if (hasWater(level, pos) || level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                        continue;
                    }
                    // Вперёд = (-sin(yaw), cos(yaw)), поэтому yaw = atan2(-dx, dz).
                    return (float) Math.toDegrees(Math.atan2(-offsetX, offsetZ));
                }
            }
        }
        return slime.getYRot();
    }

    /** Вода на любом из проверяемых уровней по Y. */
    private static boolean hasWater(LevelAccessor level, BlockPos pos) {
        for (int yOffset : Y_OFFSETS) {
            if (level.getFluidState(pos.offset(0, yOffset, 0)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }
}
