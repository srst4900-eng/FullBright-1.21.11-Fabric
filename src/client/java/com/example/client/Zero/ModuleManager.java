package com.example.client.zero;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class ModuleManager {
    public static final List<Module> MODULES = new ArrayList<>();
    private static Module hud;

    public static void init() {
        hud = new Module("HUD", Category.MISC);
        hud.setEnabled(true);
        MODULES.add(hud);

        MODULES.add(new Module("Fullbright", Category.RENDER) {
            @Override
            public void onTick(Minecraft mc) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
            }

            @Override
            public void onDisable() {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) mc.player.removeEffect(MobEffects.NIGHT_VISION);
            }
        });

        MODULES.add(new Module("Sprint", Category.PLAYER) {
            @Override
            public void onTick(Minecraft mc) {
                if (mc.options.keyUp.isDown() && !mc.player.horizontalCollision
                        && !mc.player.isUsingItem() && mc.player.getFoodData().getFoodLevel() > 6) {
                    mc.player.setSprinting(true);
                }
            }
        });

        CombatModules.register(MODULES);
		FluxSettings.register(MODULES);
    }

    public static boolean hudOn() {
        return hud != null && hud.isEnabled();
    }
	}
