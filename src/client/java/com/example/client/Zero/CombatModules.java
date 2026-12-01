package com.example.client.zero;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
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

	private static boolean isWeapon(ItemStack s) {
		return s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.is(Items.MACE) || s.is(Items.TRIDENT);
	}

	private static boolean holdingWeapon(Minecraft mc) {
		return isWeapon(mc.player.getMainHandItem());
	}

	private static int findHotbar(Minecraft mc, Predicate<ItemStack> p) {
		for (int i = 0; i < 9; i++) {
			if (p.test(mc.player.getInventory().getItem(i))) return i;
		}
		return -1;
	}

	private static void select(Minecraft mc, int slot) {
		mc.player.getInventory().setSelectedSlot(slot);
	}

	private static void hit(Minecraft mc, Entity target) {
		mc.gameMode.attack(mc.player, target);
		mc.player.swing(InteractionHand.MAIN_HAND);
	}

	public static void register(List<Module> list) {

		list.add(new Module("AimAssist", Category.COMBAT) {
			final Setting fov = addNum("FOV", 90, 10, 360, 10);
			final Setting range = addNum("Range", 4.5, 1, 8, 0.5);
			final Setting speed = addNum("Speed", 3, 1, 20, 1);
			final Setting vertical = addBool("Vertical", true);
			final Setting onlyWeapon = addBool("OnlyWeapon", false);

			@Override
			public void onTick(Minecraft mc) {
				if (mc.level == null || mc.screen != null) return;
				if (onlyWeapon.on && !holdingWeapon(mc)) return;
				Player t = nearest(mc, range.num);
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
				if (Math.abs(dyaw) > fov.num / 2.0) return;
				float step = (float) speed.num;
				mc.player.setYRot(mc.player.getYRot() + Mth.clamp(dyaw, -step, step));
				if (vertical.on) {
					mc.player.setXRot(Mth.clamp(mc.player.getXRot() + Mth.clamp(dpitch, -step, step), -90.0f, 90.0f));
				}
			}
		});

		list.add(new Module("TriggerBot", Category.COMBAT) {
			final Setting onlyWeapon = addBool("OnlyWeapon", true);
			final Setting charge = addNum("MinCharge", 0.95, 0.5, 1.0, 0.05);

			@Override
			public void onTick(Minecraft mc) {
				if (mc.gameMode == null || mc.hitResult == null || mc.screen != null) return;
				if (onlyWeapon.on && !holdingWeapon(mc)) return;
				if (mc.hitResult.getType() != HitResult.Type.ENTITY) return;
				Entity e = ((EntityHitResult) mc.hitResult).getEntity();
				if (!(e instanceof Player) || !e.isAlive()) return;
				if (mc.player.getAttackStrengthScale(0.5f) < charge.num) return;
				hit(mc, e);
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

		list.add(new Module("ShieldBreaker", Category.COMBAT) {
			final Setting switchBack = addBool("SwitchBack", true);
			int prev = -1;

			@Override
			public void onTick(Minecraft mc) {
				if (mc.gameMode == null || mc.hitResult == null || mc.screen != null) return;
				Player blocker = null;
				if (mc.hitResult.getType() == HitResult.Type.ENTITY) {
					Entity e = ((EntityHitResult) mc.hitResult).getEntity();
					if (e instanceof Player p && p.isBlocking()) blocker = p;
				}
				if (blocker == null) {
					if (prev != -1 && switchBack.on) {
						select(mc, prev);
						prev = -1;
					}
					return;
				}
				if (!mc.player.getMainHandItem().is(ItemTags.AXES)) {
					int axe = findHotbar(mc, s -> s.is(ItemTags.AXES));
					if (axe == -1) return;
					if (prev == -1) prev = mc.player.getInventory().getSelectedSlot();
					select(mc, axe);
					return;
				}
				if (mc.player.getAttackStrengthScale(0.5f) >= 0.95f) hit(mc, blocker);
			}
		});

		list.add(new Module("AutoMace", Category.COMBAT) {
			final Setting minFall = addNum("MinFall", 1.5, 0.5, 10, 0.5);
			final Setting range = addNum("Range", 4, 2, 6, 0.5);
			final Setting switchBack = addBool("SwitchBack", true);
			int prev = -1;

			@Override
			public void onTick(Minecraft mc) {
				if (mc.level == null || mc.gameMode == null) return;
				Player t = nearest(mc, range.num);
				boolean falling = !mc.player.onGround() && mc.player.fallDistance >= minFall.num;
				if (t == null || !falling) {
					if (prev != -1 && switchBack.on && mc.player.onGround()) {
						select(mc, prev);
						prev = -1;
					}
					return;
				}
				if (!mc.player.getMainHandItem().is(Items.MACE)) {
					int mace = findHotbar(mc, s -> s.is(Items.MACE));
					if (mace == -1) return;
					if (prev == -1) prev = mc.player.getInventory().getSelectedSlot();
					select(mc, mace);
					return;
				}
				if (mc.player.getAttackStrengthScale(0.5f) >= 0.95f) hit(mc, t);
			}
		});
	}
}
