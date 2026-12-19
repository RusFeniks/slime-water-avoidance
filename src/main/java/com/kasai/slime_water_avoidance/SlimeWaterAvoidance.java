package com.kasai.slime_water_avoidance;

import net.neoforged.fml.common.Mod;

/**
 * Миксины меняют поведение земляного и огненного слизней из Slime Overhaul:
 * они не прыгают в воду и выбираются из неё даже при наличии цели.
 */
@Mod(SlimeWaterAvoidance.MODID)
public class SlimeWaterAvoidance {
    public static final String MODID = "slime_water_avoidance";

    public SlimeWaterAvoidance() {
        // Только миксины, регистрации нет.
    }
}
