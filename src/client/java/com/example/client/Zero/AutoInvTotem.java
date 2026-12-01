package com.example.client.zero;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

public class AutoInvTotem extends Module {
	private final Setting auto = addBool("Auto", false);
	private boolean openedByUs = false;

	public AutoInvTotem() {
		super("AutoInvTotem", Category.COMBAT);
	}

	private int findTotem(Minecraft mc) {
		for (int slot = 9; slot <= 44; slot++) {
			if (mc.player.inventoryMenu.getSlot(slot).getItem().is(Items.TOTEM_OF_UNDYING)) return slot;
		}
		return -1;
	}

	private void closeIfOurs(Minecraft mc) {
		if (openedByUs && mc.screen instanceof InventoryScreen) {
			mc.player.closeContainer();
		}
		openedByUs = false;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.gameMode == null) return;

		if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
			closeIfOurs(mc);
			return;
		}

		int slot = findTotem(mc);
		if (slot == -1) {
			closeIfOurs(mc);
			return;
		}

		if (mc.screen instanceof InventoryScreen) {
			mc.gameMode.handleInventoryMouseClick(
				mc.player.inventoryMenu.containerId, slot, 40, ClickType.SWAP, mc.player);
			return;
		}

		if (auto.on && mc.screen == null) {
			mc.setScreen(new InventoryScreen(mc.player));
			openedByUs = true;
		}
	}
  }
