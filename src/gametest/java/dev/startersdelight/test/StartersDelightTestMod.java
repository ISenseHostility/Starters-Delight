package dev.startersdelight.test;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod("startersdelight_test")
public class StartersDelightTestMod {
    public StartersDelightTestMod() {
        if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("startersdelight.visualtest")) VisualTest.start();
    }
}
