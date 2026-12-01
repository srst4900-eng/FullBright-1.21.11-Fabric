package com.example.client;

import com.example.client.zero.ClickGui;
import com.example.client.zero.Module;
import com.example.client.zero.ModuleManager;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class ExampleModClient implements ClientModInitializer {
	public static KeyMapping guiKey;

	@Override
	public void onInitializeClient() {
		ModuleManager.init();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("modid", "zero"));
		guiKey = KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.zero.gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (guiKey.consumeClick()) {
				mc.setScreen(new ClickGui());
			}
			if (mc.player != null) {
				for (Module m : ModuleManager.MODULES) {
					if (m.isEnabled()) m.onTick(mc);
				}
			}
		});

		HudRenderCallback.EVENT.register((g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!ModuleManager.hudOn()) return;
			int y = 4;
			g.drawString(mc.font, "Zero Client", 4, y, 0xFF55FFFF);
			y += 11;
			for (Module m : ModuleManager.MODULES) {
				if (m.isEnabled() && !m.name.equals("HUD")) {
					g.drawString(mc.font, m.name, 4, y, 0xFFFFFFFF);
					y += 10;
				}
			}
		});
	}
}
