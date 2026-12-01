package com.example.client.zero;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AimAssist extends Module {
	private final Setting fov = addNum("FOV", 90, 10, 360, 10);
	private final Setting range = addNum("Range", 4.5, 1, 8, 0.5);
	private final Setting smooth = addNum("Smooth", 30, 5, 100, 5);
	private final Setting maxSpeed = addNum("MaxSpeed", 12, 1, 40, 1);
	private final Setting deadzone = addNum("Deadzone", 1, 0, 5, 0.5);
	private final Setting aimAt = addMode("AimAt", "Chest", "Eyes", "Feet", "Closest");
	private final Setting priority = addMode("Priority", "Angle", "Distance", "Health");
	private final Setting vertical = addBool("Vertical", true);
	private final Setting onlyWeapon = addBool("OnlyWeapon", false);
	private final Setting clickOnly = addBool("ClickOnly", false);
	private final Setting visibleOnly = addBool("VisibleOnly", true);

	public AimAssist() {
		super("AimAssist", Category.COMBAT);
	}

	private static boolean isWeapon(ItemStack s) {
		return s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.is(Items.MACE) || s.is(Items.TRIDENT);
	}

	private Vec3 aimPoint(Player p, Vec3 eye) {
		AABB box = p.getBoundingBox();
		String mode = aimAt.mode();
		double y;
		if (mode.equals("Eyes")) y = p.getEyeY();
		else if (mode.equals("Feet")) y = box.minY + 0.2;
		else if (mode.equals("Closest")) y = Mth.clamp(eye.y, box.minY, box.maxY);
		else y = box.minY + (box.maxY - box.minY) * 0.65;
		return new Vec3(p.getX(), y, p.getZ());
	}

	private static float yawTo(Vec3 eye, Vec3 to) {
		return (float) (Math.atan2(to.z - eye.z, to.x - eye.x) * 180.0 / Math.PI) - 90.0f;
	}

	private static float pitchTo(Vec3 eye, Vec3 to) {
		double flat = Math.sqrt((to.x - eye.x) * (to.x - eye.x) + (to.z - eye.z) * (to.z - eye.z));
		return (float) (-(Math.atan2(to.y - eye.y, flat) * 180.0 / Math.PI));
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.level == null || mc.screen != null) return;
		LocalPlayer me = mc.player;
		if (onlyWeapon.on && !isWeapon(me.getMainHandItem())) return;
		if (clickOnly.on && !mc.options.keyAttack.isDown()) return;

		Vec3 eye = me.getEyePosition();
		Player best = null;
		double bestScore = Double.MAX_VALUE;
		for (Player p : mc.level.players()) {
			if (p == me || !p.isAlive() || p.isSpectator()) continue;
			if (me.distanceToSqr(p) > range.num * range.num) continue;
			if (visibleOnly.on && !me.hasLineOfSight(p)) continue;
			float dy = Mth.wrapDegrees(yawTo(eye, aimPoint(p, eye)) - me.getYRot());
			if (Math.abs(dy) > fov.num / 2.0) continue;
			double score;
			String pr = priority.mode();
			if (pr.equals("Distance")) score = me.distanceToSqr(p);
			else if (pr.equals("Health")) score = p.getHealth();
			else score = Math.abs(dy);
			if (score < bestScore) {
				bestScore = score;
				best = p;
			}
		}
		if (best == null) return;

		Vec3 to = aimPoint(best, eye);
		float dyaw = Mth.wrapDegrees(yawTo(eye, to) - me.getYRot());
		float dpitch = pitchTo(eye, to) - me.getXRot();
		if (Math.hypot(dyaw, dpitch) < deadzone.num) return;

		float k = (float) (smooth.num / 100.0);
		float max = (float) maxSpeed.num;
		me.setYRot(me.getYRot() + Mth.clamp(dyaw * k, -max, max));
		if (vertical.on) {
			me.setXRot(Mth.clamp(me.getXRot() + Mth.clamp(dpitch * k, -max, max), -90.0f, 90.0f));
		}
	}
  }
