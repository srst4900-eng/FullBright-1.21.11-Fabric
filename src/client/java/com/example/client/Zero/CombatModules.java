package com.example.client.zero;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class CombatModules {

	private static Player nearest(Minecraft mc, double range) {
		Player best = null;
		double bestDist = range * range;
		for (Player p : mc.level.players()) {
			if (p == mc.player || !p.isAlive()) continue;
			double d = mc.player.distanceToSqr(p);
			if (d < bestDist) {
				bestDist = d;
				best = p;
			}
		}
		return best;
	}

	public static void register(List<Module> list) {

		list.add(new Module("AimAssist", Category.COMBAT) {
			@Override
			public void onTick(Minecraft mc) {
				if (mc.level == null || mc.screen != null) return;
				Player t = nearest(mc, 4.5);
				if (t == null) return;
				Vec3 eye = mc.player.getEyePosition();
				Vec3 to = t.getBoundingBox().getCenter();
				double dx = to.x - eye.x;
				double dy = to.y - eye.y;
				double dz = to.z - eye.z;
				double flat = Math.sqrt(dx * dx + dz * dz);
				float wantYaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
				float wantPitch = (float) (-(Math.atan2(dy, flat) * 180.0 / Math.PI));
				float dyaw = Mth.wrapDegrees(wantYaw - mc.player.getYRot());
				float dpitch = wantPitch - mc.player.getXRot();
				if (Math.abs(dyaw) > 60.0f) return;
				float step = 3.0f;
				mc.player.setYRot(mc.player.getYRot() + Mth.clamp(dyaw, -step, step));
				mc.player.setXRot(Mth.clamp(mc.player.getXRot() + Mth.clamp(dpitch, -step, step), -90.0f, 90.0f));
			}
		});

		list.add(new Module("TriggerBot", Category.COMBAT) {
			@Override
			public void onTick(Minecraft mc) {
				if (mc.gameMode == null || mc.hitResult == null || mc.screen != null) return;
				if (mc.hitResult.getType() != HitResult.Type.ENTITY) return;
				Entity e = ((EntityHitResult) mc.hitResult).getEntity();
				if (!(e instanceof Player) || !e.isAlive()) return;
				if (mc.player.getAttackStrengthScale(0.5f) < 0.95f) return;
				mc.gameMode.attack(mc.player, e);
				mc.player.swing(InteractionHand.MAIN_HAND);
			}
		});

		list.add(new Module("AutoInvTotem", Category.COMBAT) {
			@Override
			public void onTick(Minecraft mc) {
				if (mc.gameMode == null || !(mc.screen instanceof InventoryScreen)) return;
				if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;
				for (int slot = 9; slot <= 44; slot++) {
					if (mc.player.inventoryMenu.getSlot(slot).getItem().is(Items.TOTEM_OF_UNDYING)) {
						mc.gameMode.handleInventoryMouseClick(
							mc.player.inventoryMenu.containerId, slot, 40, ClickType.SWAP, mc.player);
						return;
					}
				}
			}
		});
	}
  }
