package com.example.client.zero;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class CombatModules {

	/** Every combat module is added to the GUI from here. */
	public static void register(List<Module> list) {
		FluxSettings.register(list);
		list.add(new AutoMace());
		list.add(new TriggerBot());
		list.add(new AntiMiss());
		list.add(new HitSelect());
		list.add(new SwordHit());
		list.add(new SpearReach());
		list.add(new ShiftTap());
		list.add(new WTap());
		list.add(new Strafe());
		list.add(new AutoJumpReset());
		list.add(new AutoHeal());
		list.add(new AutoExtinguish());
		list.add(new AutoWater());
		list.add(new AutoLava());
		list.add(new AutoPearl());
		list.add(new PearlChase());
		list.add(new PearlWebber());
		MaceModules.register(list);
		CrystalModules.register(list);
		list.add(new Targets());
	}

	// ------------------------------------------------------------- building blocks

	/** Decides which players every combat module may aim at and hit. */
	static class Targets extends Module {
		static Targets instance;
		final Setting creative = addBool("Ignore Creative", true);
		final Setting invisible = addBool("Ignore Invisible", false);

		Targets() {
			super("Targets", Category.COMBAT);
			instance = this;
		}

		static boolean allows(Player p) {
			Targets t = instance;
			if (t == null || !t.isEnabled()) return true;
			if (t.creative.on && p.isCreative()) return false;
			return !(t.invisible.on && p.isInvisible());
		}
	}

	/** A module you switch on to run once: it turns itself off when it is done. */
	abstract static class OneShot extends Module {
		private boolean armed;
		private int age;

		OneShot(String name) {
			super(name, Category.COMBAT);
		}

		@Override
		public void onEnable() {
			armed = true;
			age = 0;
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!armed || !FluxCombat.free(mc)) return;
			if (++age > 200 || step(mc)) {
				armed = false;
				setEnabled(false);
			}
		}

		/** Called every free tick. Return true when the job is finished. */
		abstract boolean step(Minecraft mc);
	}

	/** Places a bucket of water or lava, waits, then scoops it back up. */
	static class BucketJob {
		private int stage;
		private int timer;
		private Vec3 spot;

		boolean busy() {
			return stage != 0;
		}

		boolean place(Minecraft mc, Item bucket, Vec3 at, int wait) {
			int slot = FluxCombat.hotbar(mc, bucket);
			if (slot == -1) return false;
			int prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, slot);
			FluxCombat.useAt(mc, at);
			FluxCombat.select(mc, prev);
			spot = at;
			stage = 1;
			timer = Math.max(1, wait);
			return true;
		}

		/** True on the tick the bucket was scooped back up. */
		boolean tick(Minecraft mc) {
			if (stage != 1 || --timer > 0) return false;
			stage = 0;
			int slot = FluxCombat.hotbar(mc, Items.BUCKET);
			if (slot == -1) return true;
			int prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, slot);
			FluxCombat.useAt(mc, spot);
			FluxCombat.select(mc, prev);
			return true;
		}
	}

	// ------------------------------------------------------------------ Sword / SMP

	static class TriggerBot extends Module {
		final Setting onlyWeapon = addBool("Only Weapon", true);
		final Setting charge = addNum("Min Charge", 0.95, 0.5, 1.0, 0.05);

		TriggerBot() {
			super("TriggerBot", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (onlyWeapon.on && !FluxCombat.weapon(mc.player.getMainHandItem())) return;
			Player p = FluxCombat.lookedPlayer(mc);
			if (p == null) return;
			if (mc.player.getAttackStrengthScale(0.5f) < charge.num) return;
			FluxCombat.attack(mc, p);
		}
	}

	/** Throws away clicks that would hit nothing so they never reset your cooldown. */
	static class AntiMiss extends Module {
		final Setting onlyWeapon = addBool("Only Weapon", true);

		AntiMiss() {
			super("AntiMiss", Category.COMBAT);
		}

		@Override
		public void onClick(Minecraft mc) {
			if (onlyWeapon.on && !FluxCombat.weapon(mc.player.getMainHandItem())) return;
			if (mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.MISS) return;
			while (mc.options.keyAttack.consumeClick()) {
			}
		}
	}

	/** Holds back clicks that would land while the target is still in its hurt animation. */
	static class HitSelect extends Module {
		final Setting maxHurt = addNum("Max Hurt Time", 1, 0, 9, 1);

		HitSelect() {
			super("HitSelect", Category.COMBAT);
		}

		@Override
		public void onClick(Minecraft mc) {
			Player p = FluxCombat.lookedPlayer(mc);
			if (p == null || p.hurtTime <= maxHurt.num) return;
			while (mc.options.keyAttack.consumeClick()) {
			}
		}
	}

	/** Left-click an enemy with a non-sword item: swaps to your sword for that hit, then back. */
	static class SwordHit extends Module {
		private int prev = -1;

		SwordHit() {
			super("SwordHit", Category.COMBAT);
		}

		@Override
		public void onClick(Minecraft mc) {
			if (prev != -1 || !mc.options.keyAttack.isDown()) return;
			if (FluxCombat.sword(mc.player.getMainHandItem()) || !FluxCombat.onPlayer(mc)) return;
			int slot = FluxCombat.findHotbar(mc, FluxCombat::sword);
			if (slot == -1) return;
			prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, slot);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (prev == -1 || !FluxCombat.ingame(mc)) return;
			FluxCombat.select(mc, prev);
			prev = -1;
		}

		@Override
		public void onDisable() {
			Minecraft mc = Minecraft.getInstance();
			if (prev != -1 && mc.player != null) FluxCombat.select(mc, prev);
			prev = -1;
		}
	}

	/** Sword hits from spear reach: briefly swaps to a hotbar spear to hit a target out of sword range. */
	static class SpearReach extends Module {
		final Setting reach = addNum("Reach", 4.5, 3, 6, 0.5).unit(" m");
		final Setting cone = addNum("Aim Cone", 25, 5, 60, 5).unit(" deg");

		SpearReach() {
			super("SpearReach", Category.COMBAT);
		}

		@Override
		public void onClick(Minecraft mc) {
			if (!mc.options.keyAttack.isDown()) return;
			LocalPlayer me = mc.player;
			if (me.getAttackStrengthScale(0.5f) < 0.9f) return;
			if (!FluxCombat.sword(me.getMainHandItem()) || FluxCombat.onPlayer(mc)) return;
			int spear = FluxCombat.findHotbar(mc, FluxCombat::spear);
			if (spear == -1) return;
			Player t = FluxCombat.nearest(mc, reach.num);
			if (t == null) return;
			Vec3 eye = me.getEyePosition();
			float off = Math.abs(Mth.wrapDegrees(FluxCombat.yawTo(eye, t.getBoundingBox().getCenter()) - me.getYRot()));
			if (off > cone.num) return;
			int prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, spear);
			FluxCombat.attack(mc, t);
			FluxCombat.select(mc, prev);
		}
	}

	/** Crouches for a moment when you are hit to cut the knockback. */
	static class ShiftTap extends Module {
		final Setting hold = addNum("Hold", 2, 1, 6, 1).unit(" ticks");
		private FluxCombat.KeyHold shift;
		private int lastHurt;

		ShiftTap() {
			super("ShiftTap", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (shift == null) shift = new FluxCombat.KeyHold(mc.options.keyShift);
			shift.tick();
			if (!FluxCombat.free(mc)) return;
			int h = mc.player.hurtTime;
			if (h > 0 && lastHurt == 0) shift.set(true, (int) hold.num);
			lastHurt = h;
		}

		@Override
		public void onDisable() {
			if (shift != null) shift.cancel();
		}
	}

	/** After one of your hits lands, drops your sprint for a tick so the next hit knocks back again. */
	static class WTap extends Module {
		final Setting release = addNum("Release", 1, 1, 4, 1).unit(" ticks");
		private final FluxCombat.HitWatch watch = new FluxCombat.HitWatch();
		private FluxCombat.KeyHold forward;
		private FluxCombat.KeyHold sprint;

		WTap() {
			super("WTap", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (forward == null) {
				forward = new FluxCombat.KeyHold(mc.options.keyUp);
				sprint = new FluxCombat.KeyHold(mc.options.keySprint);
			}
			forward.tick();
			sprint.tick();
			if (!FluxCombat.free(mc)) return;
			if (watch.hit(mc) && mc.player.isSprinting()) {
				int n = (int) release.num;
				forward.set(false, n);
				sprint.set(true, n + 1);
				mc.player.setSprinting(false);
			}
		}

		@Override
		public void onDisable() {
			if (forward != null) {
				forward.cancel();
				sprint.cancel();
			}
		}
	}

	/** After you hit a target, steps sideways for a moment to dodge the reply. */
	static class Strafe extends Module {
		final Setting duration = addNum("Duration", 4, 1, 10, 1).unit(" ticks");
		final Setting side = addMode("Direction", "Alternate", "Left", "Right");
		private final FluxCombat.HitWatch watch = new FluxCombat.HitWatch();
		private FluxCombat.KeyHold left;
		private FluxCombat.KeyHold right;
		private boolean flip;

		Strafe() {
			super("Strafe", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (left == null) {
				left = new FluxCombat.KeyHold(mc.options.keyLeft);
				right = new FluxCombat.KeyHold(mc.options.keyRight);
			}
			left.tick();
			right.tick();
			if (!FluxCombat.free(mc) || !watch.hit(mc)) return;
			String m = side.mode();
			boolean goLeft;
			if (m.equals("Left")) goLeft = true;
			else if (m.equals("Right")) goLeft = false;
			else {
				flip = !flip;
				goLeft = flip;
			}
			(goLeft ? left : right).set(true, (int) duration.num);
		}

		@Override
		public void onDisable() {
			if (left != null) {
				left.cancel();
				right.cancel();
			}
		}
	}

	/** Jumps on the tick you get hit to cut the knockback you take. */
	static class AutoJumpReset extends Module {
		final Setting chance = addNum("Chance", 100, 0, 100, 5).unit("%");
		private FluxCombat.KeyHold jump;
		private int lastHurt;

		AutoJumpReset() {
			super("AutoJumpReset", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (jump == null) jump = new FluxCombat.KeyHold(mc.options.keyJump);
			jump.tick();
			if (!FluxCombat.free(mc)) return;
			int h = mc.player.hurtTime;
			if (h > 0 && lastHurt == 0 && mc.player.onGround() && Math.random() * 100.0 < chance.num) jump.set(true, 1);
			lastHurt = h;
		}

		@Override
		public void onDisable() {
			if (jump != null) jump.cancel();
		}
	}

	/** Splashes a healing potion at your feet when your health gets low. */
	static class AutoHeal extends Module {
		final Setting health = addNum("Health", 10, 2, 19, 1).unit(" hp");
		final Setting gap = addNum("Cooldown", 800, 100, 5000, 50).unit(" ms");
		final Setting lookDown = addBool("Look Down", true);
		private int cool;

		AutoHeal() {
			super("AutoHeal", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (cool > 0) {
				cool--;
				return;
			}
			LocalPlayer me = mc.player;
			if (me.getHealth() > health.num) return;
			int slot = FluxCombat.findHotbar(mc, FluxCombat::healing);
			if (slot == -1) return;
			int prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, slot);
			if (lookDown.on) FluxCombat.use(mc, me.getYRot(), 90.0f);
			else mc.gameMode.useItem(me, InteractionHand.MAIN_HAND);
			FluxCombat.select(mc, prev);
			cool = FluxCombat.ticks(gap.num);
		}
	}

	/** Puts out fire on you by placing water at your feet, then picks it back up. */
	static class AutoExtinguish extends Module {
		final Setting pickup = addNum("Pickup Delay", 400, 100, 2000, 50).unit(" ms");
		private final BucketJob job = new BucketJob();
		private int cool;

		AutoExtinguish() {
			super("AutoExtinguish", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (job.tick(mc)) cool = 20;
			if (cool > 0) cool--;
			LocalPlayer me = mc.player;
			if (job.busy() || cool > 0 || me.isInWater()) return;
			if (me.isOnFire() || me.isInLava()) {
				job.place(mc, Items.WATER_BUCKET, me.position(), FluxCombat.ticks(pickup.num));
			}
		}
	}

	/** Drops water at a nearby enemy's feet to slow them, then scoops it up. */
	static class AutoWater extends Module {
		final Setting range = addNum("Range", 4.0, 2, 4.5, 0.5).unit(" m");
		final Setting pickup = addNum("Pickup Delay", 500, 100, 2000, 50).unit(" ms");
		final Setting gap = addNum("Cooldown", 1500, 0, 5000, 100).unit(" ms");
		private final BucketJob job = new BucketJob();
		private int cool;

		AutoWater() {
			super("AutoWater", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (job.tick(mc)) cool = FluxCombat.ticks(gap.num);
			if (cool > 0) cool--;
			if (job.busy() || cool > 0) return;
			Player t = FluxCombat.nearest(mc, range.num);
			if (t == null) return;
			job.place(mc, Items.WATER_BUCKET, t.position(), FluxCombat.ticks(pickup.num));
		}
	}

	/** One shot: places lava where you are looking, then picks it back up. */
	static class AutoLava extends OneShot {
		final Setting pickup = addNum("Pickup Delay", 600, 100, 3000, 50).unit(" ms");
		private final BucketJob job = new BucketJob();
		private boolean started;

		AutoLava() {
			super("AutoLava");
		}

		@Override
		public void onEnable() {
			super.onEnable();
			started = false;
		}

		@Override
		boolean step(Minecraft mc) {
			if (!started) {
				BlockHitResult b = FluxCombat.lookedBlock(mc);
				if (b == null || !job.place(mc, Items.LAVA_BUCKET, b.getLocation(), FluxCombat.ticks(pickup.num))) return true;
				started = true;
				return false;
			}
			return job.tick(mc);
		}
	}

	/** Throws an ender pearl onto an enemy who runs away. */
	static class AutoPearl extends Module {
		final Setting trigger = addNum("Trigger Distance", 8, 4, 30, 1).unit(" m");
		final Setting maxRange = addNum("Max Range", 30, 10, 60, 1).unit(" m");
		final Setting gap = addNum("Cooldown", 2000, 500, 10000, 100).unit(" ms");
		private int cool;

		AutoPearl() {
			super("AutoPearl", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (cool > 0) {
				cool--;
				return;
			}
			Player t = FluxCombat.nearest(mc, maxRange.num);
			if (t == null || mc.player.distanceTo(t) < trigger.num) return;
			float[] r = FluxCombat.pearlArc(mc, t.position());
			if (r != null && FluxCombat.throwPearl(mc, r[0], r[1])) cool = FluxCombat.ticks(gap.num);
		}
	}

	/** When an enemy throws a pearl, predicts where it lands and throws yours there. */
	static class PearlChase extends Module {
		final Setting maxDist = addNum("Max Distance", 40, 10, 80, 1).unit(" m");
		final Setting gap = addNum("Cooldown", 1500, 500, 10000, 100).unit(" ms");
		private final FluxCombat.PearlWatch watch = new FluxCombat.PearlWatch();
		private int cool;

		PearlChase() {
			super("PearlChase", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.ingame(mc)) return;
			List<Entity> fresh = watch.fresh(mc);
			if (cool > 0) cool--;
			if (cool > 0 || mc.screen != null) return;
			for (Entity e : fresh) {
				BlockHitResult hit = FluxCombat.landing(mc, e, 0.03);
				if (hit == null) continue;
				Vec3 land = hit.getLocation();
				if (mc.player.getEyePosition().distanceTo(land) > maxDist.num) continue;
				float[] r = FluxCombat.pearlArc(mc, land);
				if (r != null && FluxCombat.throwPearl(mc, r[0], r[1])) {
					cool = FluxCombat.ticks(gap.num);
					return;
				}
			}
		}
	}

	/** Places a cobweb in the cell an enemy pearl is about to land in. */
	static class PearlWebber extends Module {
		final Setting reach = addNum("Reach", 4.5, 2, 5, 0.5).unit(" m");
		private final FluxCombat.PearlWatch watch = new FluxCombat.PearlWatch();

		PearlWebber() {
			super("PearlWebber", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.ingame(mc)) return;
			List<Entity> fresh = watch.fresh(mc);
			if (mc.screen != null) return;
			int web = FluxCombat.hotbar(mc, Items.COBWEB);
			if (web == -1) return;
			for (Entity e : fresh) {
				BlockHitResult hit = FluxCombat.landing(mc, e, 0.03);
				if (hit == null) continue;
				BlockPos cell = hit.getBlockPos().relative(hit.getDirection());
				if (mc.player.getEyePosition().distanceTo(Vec3.atCenterOf(cell)) > reach.num) continue;
				int prev = FluxCombat.selected(mc);
				FluxCombat.select(mc, web);
				FluxCombat.placeAt(mc, cell);
				FluxCombat.select(mc, prev);
			}
		}
	}
			}
