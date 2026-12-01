package com.example.client.zero;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class CombatModules {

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

		list.add(new AimAssist());

		list.add(new AutoMace());

		list.add(new AutoInvTotem());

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
	}
						   }
