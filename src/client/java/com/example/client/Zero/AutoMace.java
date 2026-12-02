package com.example.client.zero;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class AutoMace extends Module {
	private final Setting stun = addMode("StunSlam", "Always", "OnlyBlocking", "Off");
	private final Setting fallOnly = addBool("FallOnly", true);
	private final Setting minFall = addNum("MinFall", 1.5, 0.5, 10, 0.5);
	private final Setting swapRange = addNum("SwapRange", 6, 2, 12, 0.5);
	private final Setting hitRange = addNum("HitRange", 3, 2, 6, 0.5);
	private final Setting stunCharge = addNum("StunCharge", 0.5, 0, 1, 0.05);
	private final Setting charge = addNum("MinCharge", 0.5, 0, 1, 0.05);
	private final Setting aimMode = addMode("Aim", "Instant", "Smooth", "Off");
	private final Setting switchBack = addBool("SwitchBack", true)
    private final Setting hTrigger = addHeader("Trigger");
	private final Setting stun = addMode("Stun Slam", "Always", "OnlyBlocking", "Off");
	private final Setting fallOnly = addBool("Fall Only", true);
	private final Setting minFall = addNum("Min Fall", 1.5, 0.5, 10, 0.5).unit(" m");
	private final Setting hRange = addHeader("Range");
	private final Setting swapRange = addNum("Swap Range", 6, 2, 12, 0.5).unit(" m");
	private final Setting hitRange = addNum("Hit Range", 3, 2, 6, 0.5).unit(" m");
	private final Setting hTiming = addHeader("Timing");
	private final Setting stunCharge = addNum("Stun Charge", 0.5, 0, 1, 0.05);
	private final Setting charge = addNum("Min Charge", 0.5, 0, 1, 0.05);
	private final Setting switchBack = addBool("Swap Back", true);
	private final Setting hAim = addHeader("Aim");
	private final Setting aimMode = addMode("Aim Mode", "Instant", "Smooth", "Off");
	private final Setting visibleOnly = addBool("Visible Only", true);
	private int prev = -1;
	private int cooldown = 0;
	private boolean stunDone = false;

	public AutoMace() {
		super("AutoMace", Category.COMBAT);
	}

	private static int findHotbar(Minecraft mc, Predicate<ItemStack> p) {
		for (int i = 0; i < 9; i++) {
			if (p.test(mc.player.getInventory().getItem(i))) return i;
		}
		return -1;
	}

	private void restore(Minecraft mc) {
		if (prev != -1) {
			if (switchBack.on && mc.player != null) {
				mc.player.getInventory().setSelectedSlot(prev);
			}
			prev = -1;
		}
	}

	private void reset(Minecraft mc) {
		stunDone = false;
		restore(mc);
	}

	private Player target(Minecraft mc, LocalPlayer me) {
		Player best = null;
		double bestDist = swapRange.num * swapRange.num;
		for (Player p : mc.level.players()) {
			if (p == me || !p.isAlive() || p.isSpectator()) continue;
			double d = me.distanceToSqr(p);
			if (d > bestDist) continue;
			if (visibleOnly.on && !me.hasLineOfSight(p)) continue;
			bestDist = d;
			best = p;
		}
		return best;
	}

	private void aim(LocalPlayer me, Player t) {
		String mode = aimMode.mode();
		if (mode.equals("Off")) return;
		Vec3 eye = me.getEyePosition();
		Vec3 to = t.getBoundingBox().getCenter();
		double dx = to.x - eye.x;
		double dy = to.y - eye.y;
		double dz = to.z - eye.z;
		double flat = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
		float pitch = (float) (-(Math.atan2(dy, flat) * 180.0 / Math.PI));
		if (mode.equals("Instant")) {
			me.setYRot(Mth.wrapDegrees(yaw));
			me.setXRot(Mth.clamp(pitch, -90.0f, 90.0f));
		} else {
			float dyaw = Mth.wrapDegrees(yaw - me.getYRot());
			float dpitch = pitch - me.getXRot();
			me.setYRot(me.getYRot() + Mth.clamp(dyaw * 0.5f, -30.0f, 30.0f));
			me.setXRot(Mth.clamp(me.getXRot() + Mth.clamp(dpitch * 0.5f, -30.0f, 30.0f), -90.0f, 90.0f));
		}
	}

	@Override
	public void onDisable() {
		reset(Minecraft.getInstance());
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.level == null || mc.gameMode == null || mc.screen != null) return;
		LocalPlayer me = mc.player;

		if (cooldown > 0) {
			cooldown--;
			reset(mc);
			return;
		}

		Player t = target(mc, me);
		boolean falling = !me.onGround() && me.fallDistance > 0.3;
		boolean ready = fallOnly.on ? falling : true;
		if (t == null || !ready) {
			reset(mc);
			return;
		}

		double dist = Math.sqrt(t.getBoundingBox().distanceToSqr(me.getEyePosition()));

		boolean wantStun = !stun.mode().equals("Off") && !stunDone
			&& (stun.mode().equals("Always") || t.isBlocking());
		int axe = findHotbar(mc, s -> s.is(ItemTags.AXES));
		if (wantStun && axe != -1) {
			if (!me.getMainHandItem().is(ItemTags.AXES)) {
				if (prev == -1) prev = me.getInventory().getSelectedSlot();
				me.getInventory().setSelectedSlot(axe);
				return;
			}
			aim(me, t);
			if (dist <= hitRange.num && me.getAttackStrengthScale(0.5f) >= stunCharge.num) {
				mc.gameMode.attack(me, t);
				me.swing(InteractionHand.MAIN_HAND);
				stunDone = true;
			}
			return;
		}

		if (!me.getMainHandItem().is(Items.MACE)) {
			int mace = findHotbar(mc, s -> s.is(Items.MACE));
			if (mace == -1) return;
			if (prev == -1) prev = me.getInventory().getSelectedSlot();
			me.getInventory().setSelectedSlot(mace);
			return;
		}

		aim(me, t);
		boolean smash = !fallOnly.on || me.fallDistance >= minFall.num;
		if (dist <= hitRange.num && smash && me.getAttackStrengthScale(0.5f) >= charge.num) {
			mc.gameMode.attack(me, t);
			me.swing(InteractionHand.MAIN_HAND);
			cooldown = 10;
			reset(mc);
		}
	}
		}
