package com.example.client.zero;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Mace, Spear and Pearl groups. */
public class MaceModules {

	public static void register(List<Module> list) {
		list.add(new MaceDoubleTap());
		list.add(new SpearMaceDoubleTap());
		list.add(new BreachSwap());
		list.add(new AntiMace());
		list.add(new FallWeb());
		list.add(new AlienHighCharge());
		list.add(new PerfectWindcharge());
		list.add(new TridentAssist());
		list.add(new PearlCatch());
		list.add(new ChompzaInstaCatch());
		list.add(new PearlGrapple());
		list.add(new PearlDisrupter());
	}

	private static boolean armored(Player p) {
		return !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
			|| !p.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
			|| !p.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
			|| !p.getItemBySlot(EquipmentSlot.FEET).isEmpty();
	}

	// ----------------------------------------------------------------------- Mace

	/** Elytra mace combo: glide at a target, smash with the mace, then tap again with a sword or axe. */
	static class MaceDoubleTap extends Module {
		final Setting range = addNum("Range", 24, 6, 64, 1).unit(" m");
		final Setting swapRange = addNum("Swap Range", 10, 4, 20, 1).unit(" m");
		final Setting hit = addNum("Hit Range", 3.0, 2, 6, 0.5).unit(" m");
		final Setting aim = addBool("Aim While Gliding", true);
		final Setting second = addBool("Second Tap", true);
		final Setting delay = addNum("Post-Hit Delay", 150, 0, 1000, 50).unit(" ms");
		private int prev = -1;
		private int stage;
		private int timer;
		private Player victim;

		MaceDoubleTap() {
			super("MaceDoubleTap", Category.COMBAT);
		}

		private void restore(Minecraft mc) {
			if (prev != -1) FluxCombat.select(mc, prev);
			prev = -1;
			stage = 0;
			victim = null;
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			LocalPlayer me = mc.player;
			if (stage == 1) {
				if (--timer > 0) return;
				if (victim != null && victim.isAlive() && me.distanceTo(victim) <= hit.num + 0.5) {
					int s = FluxCombat.findHotbar(mc, w -> FluxCombat.sword(w) || FluxCombat.axe(w));
					if (s != -1) {
						FluxCombat.select(mc, s);
						FluxCombat.attack(mc, victim);
					}
				}
				restore(mc);
				return;
			}
			if (!me.isFallFlying()) {
				if (prev != -1) restore(mc);
				return;
			}
			Player t = FluxCombat.nearest(mc, range.num);
			if (t == null) return;
			if (aim.on) {
				FluxCombat.turnTo(me, FluxCombat.yawTo(me.getEyePosition(), t.getBoundingBox().getCenter()),
					FluxCombat.pitchTo(me.getEyePosition(), t.getBoundingBox().getCenter()), 0.5, 30.0);
			}
			double d = Math.sqrt(t.getBoundingBox().distanceToSqr(me.getEyePosition()));
			if (d > swapRange.num) return;
			int mace = FluxCombat.hotbar(mc, Items.MACE);
			if (mace == -1) return;
			if (prev == -1) prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, mace);
			if (d > hit.num || me.getAttackStrengthScale(0.5f) < 0.8f) return;
			FluxCombat.attack(mc, t);
			if (second.on) {
				victim = t;
				stage = 1;
				timer = Math.max(1, FluxCombat.ticks(delay.num));
			} else {
				restore(mc);
			}
		}

		@Override
		public void onDisable() {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) restore(mc);
		}
	}

	/** Lands a spear hit, then swaps to the mace for the second hit. */
	static class SpearMaceDoubleTap extends Module {
		final Setting reach = addNum("Reach", 4.5, 3, 6, 0.5).unit(" m");
		final Setting delay = addNum("Swap Delay", 200, 0, 1000, 50).unit(" ms");
		final Setting fallOnly = addBool("Fall Only", false);
		private int stage;
		private int timer;
		private int prev = -1;
		private int cool;
		private Player victim;

		SpearMaceDoubleTap() {
			super("SpearMaceDoubleTap", Category.COMBAT);
		}

		private void finish(Minecraft mc) {
			if (prev != -1) FluxCombat.select(mc, prev);
			prev = -1;
			stage = 0;
			victim = null;
			cool = 20;
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			LocalPlayer me = mc.player;
			if (cool > 0) {
				cool--;
				return;
			}
			if (stage == 0) {
				if (fallOnly.on && me.fallDistance < 1.5) return;
				Player t = FluxCombat.nearest(mc, reach.num);
				if (t == null) return;
				int spear = FluxCombat.findHotbar(mc, FluxCombat::spear);
				if (spear == -1 || FluxCombat.hotbar(mc, Items.MACE) == -1) return;
				if (prev == -1) prev = FluxCombat.selected(mc);
				FluxCombat.select(mc, spear);
				if (me.getAttackStrengthScale(0.5f) < 0.9f) return;
				FluxCombat.attack(mc, t);
				victim = t;
				stage = 1;
				timer = Math.max(1, FluxCombat.ticks(delay.num));
				return;
			}
			if (--timer > 0) return;
			if (victim == null || !victim.isAlive() || me.distanceTo(victim) > reach.num) {
				finish(mc);
				return;
			}
			int mace = FluxCombat.hotbar(mc, Items.MACE);
			if (mace == -1) {
				finish(mc);
				return;
			}
			FluxCombat.select(mc, mace);
			if (me.getAttackStrengthScale(0.5f) < 0.5f && timer > -40) return;
			FluxCombat.attack(mc, victim);
			finish(mc);
		}

		@Override
		public void onDisable() {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) finish(mc);
		}
	}

	/** After a sword or axe hit lands on an armored enemy, swaps to your mace for the follow up. */
	static class BreachSwap extends Module {
		final Setting backDelay = addNum("Swap Back Delay", 300, 50, 2000, 50).unit(" ms");
		private final FluxCombat.HitWatch watch = new FluxCombat.HitWatch();
		private int prev = -1;
		private int timer;

		BreachSwap() {
			super("BreachSwap", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.ingame(mc)) return;
			if (prev != -1) {
				if (--timer <= 0) {
					FluxCombat.select(mc, prev);
					prev = -1;
				}
				return;
			}
			if (!FluxCombat.free(mc) || !watch.hit(mc)) return;
			Player p = FluxCombat.lookedPlayer(mc);
			ItemStack held = mc.player.getMainHandItem();
			if (p == null || !armored(p) || !(FluxCombat.sword(held) || FluxCombat.axe(held))) return;
			int mace = FluxCombat.hotbar(mc, Items.MACE);
			if (mace == -1) return;
			prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, mace);
			timer = Math.max(1, FluxCombat.ticks(backDelay.num));
		}

		@Override
		public void onDisable() {
			Minecraft mc = Minecraft.getInstance();
			if (prev != -1 && mc.player != null) FluxCombat.select(mc, prev);
			prev = -1;
		}
	}

	/** Answers an enemy mace dive by sidestepping or raising a shield. */
	static class AntiMace extends Module {
		final Setting range = addNum("Range", 8, 3, 16, 1).unit(" m");
		final Setting response = addMode("Response", "Strafe", "Shield");
		private FluxCombat.KeyHold left;
		private FluxCombat.KeyHold right;
		private FluxCombat.KeyHold use;
		private boolean flip;
		private int cool;

		AntiMace() {
			super("AntiMace", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (left == null) {
				left = new FluxCombat.KeyHold(mc.options.keyLeft);
				right = new FluxCombat.KeyHold(mc.options.keyRight);
				use = new FluxCombat.KeyHold(mc.options.keyUse);
			}
			left.tick();
			right.tick();
			use.tick();
			if (!FluxCombat.free(mc)) return;
			if (cool > 0) {
				cool--;
				return;
			}
			LocalPlayer me = mc.player;
			for (Player p : mc.level.players()) {
				if (!FluxCombat.valid(mc, p) || !p.getMainHandItem().is(Items.MACE)) continue;
				if (me.distanceTo(p) > range.num) continue;
				if (p.getY() - me.getY() < 2.0 || p.getDeltaMovement().y > -0.4) continue;
				if (response.mode().equals("Shield")) {
					if (!me.getOffhandItem().is(Items.SHIELD)) {
						int s = FluxCombat.hotbar(mc, Items.SHIELD);
						if (s == -1) return;
						FluxCombat.select(mc, s);
					}
					use.set(true, 12);
				} else {
					flip = !flip;
					(flip ? left : right).set(true, 6);
				}
				cool = 20;
				return;
			}
		}

		@Override
		public void onDisable() {
			if (left != null) {
				left.cancel();
				right.cancel();
				use.cancel();
			}
		}
	}

	/** When an enemy dives at you with a mace, puts cobwebs where you stand to kill their fall. */
	static class FallWeb extends Module {
		final Setting range = addNum("Range", 6, 3, 10, 0.5).unit(" m");
		private int cool;

		FallWeb() {
			super("FallWeb", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (cool > 0) {
				cool--;
				return;
			}
			int web = FluxCombat.hotbar(mc, Items.COBWEB);
			if (web == -1) return;
			LocalPlayer me = mc.player;
			for (Player p : mc.level.players()) {
				if (!FluxCombat.valid(mc, p) || !p.getMainHandItem().is(Items.MACE)) continue;
				if (me.distanceTo(p) > range.num || p.getY() < me.getY() + 1.5 || p.getDeltaMovement().y > -0.2) continue;
				int prev = FluxCombat.selected(mc);
				FluxCombat.select(mc, web);
				BlockPos feet = me.blockPosition();
				FluxCombat.placeAt(mc, feet);
				FluxCombat.placeAt(mc, feet.above());
				FluxCombat.select(mc, prev);
				cool = 20;
				return;
			}
		}
	}

	/** Wind charge under your feet to launch up, then taps jump in the air to open your elytra. */
	static class AlienHighCharge extends Module {
		final Setting elytra = addBool("Auto Elytra", true);
		final Setting gap = addNum("Cooldown", 1500, 300, 5000, 100).unit(" ms");
		private FluxCombat.KeyHold jump;
		private int cool;
		private int window;

		AlienHighCharge() {
			super("AlienHighCharge", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (jump == null) jump = new FluxCombat.KeyHold(mc.options.keyJump);
			jump.tick();
			if (!FluxCombat.free(mc)) return;
			LocalPlayer me = mc.player;
			if (cool > 0) cool--;
			if (window > 0) window--;
			if (me.onGround()) {
				if (cool == 0) {
					int slot = FluxCombat.hotbar(mc, Items.WIND_CHARGE);
					if (slot != -1) {
						int prev = FluxCombat.selected(mc);
						FluxCombat.select(mc, slot);
						FluxCombat.use(mc, me.getYRot(), 90.0f);
						FluxCombat.select(mc, prev);
						jump.set(true, 1);
						cool = FluxCombat.ticks(gap.num);
						window = 60;
					}
				}
				return;
			}
			if (elytra.on && window > 0 && !me.isFallFlying() && me.getDeltaMovement().y < -0.05
					&& me.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
				jump.set(true, 1);
				window = 0;
			}
		}

		@Override
		public void onDisable() {
			if (jump != null) jump.cancel();
		}
	}

	/** Times your jump to the moment a wind charge reaches you. */
	static class PerfectWindcharge extends Module {
		final Setting trigger = addNum("Trigger Distance", 2.0, 1, 4, 0.25).unit(" m");
		private FluxCombat.KeyHold jump;

		PerfectWindcharge() {
			super("PerfectWindcharge", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (jump == null) jump = new FluxCombat.KeyHold(mc.options.keyJump);
			jump.tick();
			if (!FluxCombat.free(mc) || !mc.player.onGround()) return;
			Vec3 me = mc.player.position();
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() != EntityType.WIND_CHARGE) continue;
				if (e.position().distanceTo(me) <= trigger.num) {
					jump.set(true, 1);
					return;
				}
			}
		}

		@Override
		public void onDisable() {
			if (jump != null) jump.cancel();
		}
	}

	// ---------------------------------------------------------------------- Spear

	/** While you charge a trident it aims at the nearest player and can let go at the right time. */
	static class TridentAssist extends Module {
		final Setting aim = addBool("Aim", true);
		final Setting release = addBool("Auto Release", true);
		final Setting charge = addNum("Release Charge", 10, 10, 40, 1).unit(" ticks");
		final Setting range = addNum("Range", 30, 5, 60, 1).unit(" m");
		final Setting smooth = addNum("Smoothness", 50, 5, 100, 5).unit("%");

		TridentAssist() {
			super("TridentAssist", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			LocalPlayer me = mc.player;
			if (!me.isUsingItem() || !me.getUseItem().is(Items.TRIDENT)) return;
			Player t = FluxCombat.nearest(mc, range.num);
			if (t == null) return;
			if (aim.on) FluxCombat.aimProjectile(mc, t, 2.5, 0.05, smooth.num / 100.0);
			if (release.on && me.getTicksUsingItem() >= charge.num) mc.gameMode.releaseUsingItem(me);
		}
	}

	// ----------------------------------------------------------------------- Pearl

	/** One shot: throws a pearl where you look, or straight up. */
	static class PearlCatch extends CombatModules.OneShot {
		final Setting style = addMode("Style", "Aimed", "Straight Up");

		PearlCatch() {
			super("PearlCatch");
		}

		@Override
		boolean step(Minecraft mc) {
			LocalPlayer me = mc.player;
			float pitch = style.mode().equals("Straight Up") ? -90.0f : me.getXRot();
			FluxCombat.throwPearl(mc, me.getYRot(), pitch);
			return true;
		}
	}

	/** One shot: straight up pearl catch. */
	static class ChompzaInstaCatch extends CombatModules.OneShot {
		ChompzaInstaCatch() {
			super("ChompzaInstaCatch");
		}

		@Override
		boolean step(Minecraft mc) {
			FluxCombat.throwPearl(mc, mc.player.getYRot(), -90.0f);
			return true;
		}
	}

	/** One shot: throws a pearl that intercepts the nearest player. */
	static class PearlGrapple extends CombatModules.OneShot {
		final Setting range = addNum("Range", 30, 8, 60, 1).unit(" m");
		final Setting lead = addNum("Lead", 5, 0, 20, 1).unit(" ticks");

		PearlGrapple() {
			super("PearlGrapple");
		}

		@Override
		boolean step(Minecraft mc) {
			Player t = FluxCombat.nearest(mc, range.num);
			if (t == null) return true;
			Vec3 to = t.position().add(t.getDeltaMovement().scale(lead.num));
			float[] r = FluxCombat.pearlArc(mc, to);
			if (r != null) FluxCombat.throwPearl(mc, r[0], r[1]);
			return true;
		}
	}

	/** When an enemy throws a pearl to escape, hits them straight away if they are in reach. */
	static class PearlDisrupter extends Module {
		final Setting reach = addNum("Reach", 4.0, 2, 6, 0.5).unit(" m");
		private final FluxCombat.PearlWatch watch = new FluxCombat.PearlWatch();
		private Player victim;
		private int hold;

		PearlDisrupter() {
			super("PearlDisrupter", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.ingame(mc)) return;
			for (Entity e : watch.fresh(mc)) {
				Player thrower = null;
				double bd = 9.0;
				for (Player p : mc.level.players()) {
					if (!FluxCombat.valid(mc, p)) continue;
					double d = p.distanceToSqr(e);
					if (d < bd) {
						bd = d;
						thrower = p;
					}
				}
				if (thrower != null) {
					victim = thrower;
					hold = 10;
				}
			}
			if (hold > 0) hold--;
			else victim = null;
			if (victim == null || mc.screen != null || !victim.isAlive()) return;
			LocalPlayer me = mc.player;
			if (me.distanceTo(victim) <= reach.num && me.getAttackStrengthScale(0.5f) >= 0.9f) {
				FluxCombat.attack(mc, victim);
				victim = null;
				hold = 0;
			}
		}
	}
                               }
