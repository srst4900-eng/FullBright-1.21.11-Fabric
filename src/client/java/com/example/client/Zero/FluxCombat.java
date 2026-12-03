package com.example.client.zero;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shared helpers used by every combat module. */
final class FluxCombat {

	private FluxCombat() {}

	// ---------------------------------------------------------------- state

	static boolean ingame(Minecraft mc) {
		return mc.player != null && mc.level != null && mc.gameMode != null;
	}

	/** In a world and no screen (chat, GUI, inventory) open. */
	static boolean free(Minecraft mc) {
		return ingame(mc) && mc.screen == null;
	}

	static int ticks(double ms) {
		return (int) Math.ceil(ms / 50.0);
	}

	// --------------------------------------------------------------- hotbar

	static int selected(Minecraft mc) {
		return mc.player.getInventory().getSelectedSlot();
	}

	static void select(Minecraft mc, int slot) {
		if (slot >= 0 && slot < 9) mc.player.getInventory().setSelectedSlot(slot);
	}

	static int findHotbar(Minecraft mc, Predicate<ItemStack> p) {
		for (int i = 0; i < 9; i++) {
			if (p.test(mc.player.getInventory().getItem(i))) return i;
		}
		return -1;
	}

	static int hotbar(Minecraft mc, Item item) {
		return findHotbar(mc, s -> s.is(item));
	}

	// ---------------------------------------------------------------- items

	static boolean sword(ItemStack s) {
		return s.is(ItemTags.SWORDS);
	}

	static boolean axe(ItemStack s) {
		return s.is(ItemTags.AXES);
	}

	/** Spears are matched by registry name so this compiles on any version. */
	static boolean spear(ItemStack s) {
		return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("_spear");
	}

	static boolean weapon(ItemStack s) {
		return sword(s) || axe(s) || spear(s) || s.is(Items.MACE) || s.is(Items.TRIDENT);
	}

	static boolean healing(ItemStack s) {
		return s.is(Items.SPLASH_POTION) && s.getHoverName().getString().toLowerCase().contains("heal");
	}

	// -------------------------------------------------------------- targets

	static boolean valid(Minecraft mc, Player p) {
		if (p == mc.player || !p.isAlive() || p.isSpectator()) return false;
		return CombatModules.Targets.allows(p);
	}

	static Player nearest(Minecraft mc, double range) {
		Player best = null;
		double bd = range * range;
		for (Player p : mc.level.players()) {
			if (!valid(mc, p)) continue;
			double d = mc.player.distanceToSqr(p);
			if (d <= bd) {
				bd = d;
				best = p;
			}
		}
		return best;
	}

	/** The player under your crosshair, or null. */
	static Player lookedPlayer(Minecraft mc) {
		if (mc.hitResult instanceof EntityHitResult r && r.getEntity() instanceof Player p && valid(mc, p)) return p;
		return null;
	}

	static boolean onPlayer(Minecraft mc) {
		return lookedPlayer(mc) != null;
	}

	/** The block under your crosshair, or null. */
	static BlockHitResult lookedBlock(Minecraft mc) {
		if (mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) return b;
		return null;
	}

	static void attack(Minecraft mc, Entity e) {
		mc.gameMode.attack(mc.player, e);
		mc.player.swing(InteractionHand.MAIN_HAND);
	}

	// ------------------------------------------------------------- rotation

	static float yawTo(Vec3 eye, Vec3 to) {
		return (float) (Math.atan2(to.z - eye.z, to.x - eye.x) * 180.0 / Math.PI) - 90.0f;
	}

	static float pitchTo(Vec3 eye, Vec3 to) {
		double flat = Math.sqrt((to.x - eye.x) * (to.x - eye.x) + (to.z - eye.z) * (to.z - eye.z));
		return (float) (-(Math.atan2(to.y - eye.y, flat) * 180.0 / Math.PI));
	}

	static void lookAt(LocalPlayer me, Vec3 to) {
		Vec3 eye = me.getEyePosition();
		me.setYRot(yawTo(eye, to));
		me.setXRot(Mth.clamp(pitchTo(eye, to), -90.0f, 90.0f));
	}

	/** Moves the camera a fraction k of the way to yaw/pitch, at most max degrees per axis. */
	static void turnTo(LocalPlayer me, float yaw, float pitch, double k, double max) {
		float dy = Mth.wrapDegrees(yaw - me.getYRot());
		float dp = pitch - me.getXRot();
		me.setYRot(me.getYRot() + (float) Mth.clamp(dy * k, -max, max));
		me.setXRot(Mth.clamp(me.getXRot() + (float) Mth.clamp(dp * k, -max, max), -90.0f, 90.0f));
	}

	/**
	 * Uses the held item while looking at yaw/pitch, then puts the camera back.
	 * The server gets the aimed direction, you never see the camera move.
	 */
	static void use(Minecraft mc, float yaw, float pitch) {
		LocalPlayer me = mc.player;
		float oy = me.getYRot();
		float ox = me.getXRot();
		me.setYRot(yaw);
		me.setXRot(pitch);
		mc.gameMode.useItem(me, InteractionHand.MAIN_HAND);
		me.setYRot(oy);
		me.setXRot(ox);
	}

	static void useAt(Minecraft mc, Vec3 to) {
		Vec3 eye = mc.player.getEyePosition();
		use(mc, yawTo(eye, to), Mth.clamp(pitchTo(eye, to), -90.0f, 90.0f));
	}

	// --------------------------------------------------------------- blocks

	static boolean solid(Minecraft mc, BlockPos p) {
		return !mc.level.getBlockState(p).isAir() && mc.level.getBlockState(p).getFluidState().isEmpty();
	}

	/** The face of the block whose centre is closest to your eyes. */
	static Direction bestFace(Minecraft mc, BlockPos pos) {
		Vec3 eye = mc.player.getEyePosition();
		Direction best = Direction.UP;
		double bd = Double.MAX_VALUE;
		for (Direction d : Direction.values()) {
			Vec3 c = Vec3.atCenterOf(pos).add(d.getStepX() * 0.5, d.getStepY() * 0.5, d.getStepZ() * 0.5);
			double dist = eye.distanceToSqr(c);
			if (dist < bd) {
				bd = dist;
				best = d;
			}
		}
		return best;
	}

	/** Right-clicks one face of a block with the held item. False if it is out of reach. */
	static boolean useOn(Minecraft mc, BlockPos support, Direction face) {
		Vec3 hit = Vec3.atCenterOf(support).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		if (mc.player.getEyePosition().distanceTo(hit) > 4.5) return false;
		mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, support, false));
		mc.player.swing(InteractionHand.MAIN_HAND);
		return true;
	}

	/** Places the held block on top of the support block. */
	static boolean placeOn(Minecraft mc, BlockPos support) {
		return useOn(mc, support, Direction.UP);
	}

	/** Places the held block into an empty cell by clicking any solid neighbour. */
	static boolean placeAt(Minecraft mc, BlockPos cell) {
		if (!mc.level.getBlockState(cell).isAir()) return false;
		Direction[] order = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};
		for (Direction d : order) {
			BlockPos support = cell.relative(d);
			if (!solid(mc, support)) continue;
			if (useOn(mc, support, d.getOpposite())) return true;
		}
		return false;
	}

	// ------------------------------------------------------------ ballistics

	/**
	 * Finds yaw/pitch so a thrown or shot projectile passes closest to "to".
	 * Returns {yaw, pitch}, or null if it cannot get within maxErr blocks.
	 */
	static float[] arc(Vec3 from, Vec3 to, double speed, double gravity, double drag, double maxErr) {
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		double dist = Math.sqrt(dx * dx + dz * dz);
		double rise = to.y - from.y;
		float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
		float bestPitch = 0.0f;
		double bestErr = Double.MAX_VALUE;
		for (float pitch = -89.0f; pitch <= 60.0f; pitch += 0.5f) {
			double rad = Math.toRadians(pitch);
			double vh = Math.cos(rad) * speed;
			double vy = -Math.sin(rad) * speed;
			double x = 0.0;
			double y = 0.0;
			double err = Double.MAX_VALUE;
			for (int t = 0; t < 120; t++) {
				x += vh;
				y += vy;
				double ex = x - dist;
				double ey = y - rise;
				err = Math.min(err, Math.sqrt(ex * ex + ey * ey));
				vh *= drag;
				vy = vy * drag - gravity;
				if (x > dist + 4.0 && vy < 0.0 && y < rise - 4.0) break;
			}
			if (err < bestErr) {
				bestErr = err;
				bestPitch = pitch;
			}
		}
		return bestErr <= maxErr ? new float[] {yaw, bestPitch} : null;
	}

	/** Pearl throw angles from your eyes to a point. */
	static float[] pearlArc(Minecraft mc, Vec3 to) {
		Vec3 from = mc.player.getEyePosition().add(0.0, -0.1, 0.0);
		return arc(from, to, 1.5, 0.03, 0.99, 2.5);
	}

	/** Swaps to a hotbar pearl, throws it at yaw/pitch, swaps back. */
	static boolean throwPearl(Minecraft mc, float yaw, float pitch) {
		int slot = hotbar(mc, Items.ENDER_PEARL);
		if (slot == -1) return false;
		int prev = selected(mc);
		select(mc, slot);
		use(mc, yaw, pitch);
		select(mc, prev);
		return true;
	}

	/** Turns toward a moving target so a bow, crossbow or trident shot will hit. */
	static boolean aimProjectile(Minecraft mc, Entity target, double speed, double gravity, double k) {
		LocalPlayer me = mc.player;
		Vec3 from = me.getEyePosition().add(0.0, -0.1, 0.0);
		Vec3 centre = target.getBoundingBox().getCenter();
		double dist = from.distanceTo(centre);
		Vec3 to = centre.add(target.getDeltaMovement().scale(dist / Math.max(speed, 0.5)));
		float[] r = arc(from, to, speed, gravity, 0.99, 4.0);
		if (r == null) return false;
		turnTo(me, r[0], r[1], k, 30.0);
		return true;
	}

	/** Where a flying projectile will hit a block, or null. */
	static BlockHitResult landing(Minecraft mc, Entity e, double gravity) {
		Vec3 pos = e.position();
		Vec3 vel = e.getDeltaMovement();
		for (int i = 0; i < 160; i++) {
			Vec3 next = pos.add(vel);
			BlockHitResult hit = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
			if (hit.getType() != HitResult.Type.MISS) return hit;
			pos = next;
			vel = vel.scale(0.99).add(0.0, -gravity, 0.0);
			if (pos.y < -128.0) return null;
		}
		return null;
	}

	// -------------------------------------------------------------- helpers

	/** Detects the moment one of your hits lands on a player. */
	static final class HitWatch {
		private float last = 1.0f;

		boolean hit(Minecraft mc) {
			float s = mc.player.getAttackStrengthScale(0.0f);
			boolean h = last > 0.5f && s < 0.2f && onPlayer(mc);
			last = s;
			return h;
		}
	}

	/** Presses or releases a key for a few ticks, then puts it back. Call tick() every tick. */
	static final class KeyHold {
		private final KeyMapping key;
		private int left;
		private boolean orig;

		KeyHold(KeyMapping key) {
			this.key = key;
		}

		void set(boolean down, int ticks) {
			if (left == 0) orig = key.isDown();
			key.setDown(down);
			left = Math.max(left, Math.max(1, ticks));
		}

		void tick() {
			if (left > 0 && --left == 0) key.setDown(orig);
		}

		boolean active() {
			return left > 0;
		}

		void cancel() {
			if (left > 0) {
				left = 0;
				key.setDown(orig);
			}
		}
	}

	/** Spots ender pearls thrown by other players. */
	static final class PearlWatch {
		private final Set<Integer> seen = new HashSet<>();

		/** Pearls that appeared since the last call (your own are skipped). */
		List<Entity> fresh(Minecraft mc) {
			List<Entity> out = new ArrayList<>();
			Set<Integer> now = new HashSet<>();
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() != EntityType.ENDER_PEARL) continue;
				now.add(e.getId());
				if (seen.add(e.getId()) && e.distanceTo(mc.player) >= 3.0f) out.add(e);
			}
			seen.retainAll(now);
			return out;
		}
	}
                 }
