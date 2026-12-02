package com.example.client.zero;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class FluxSettings {

	static int ticks(double ms) {
		return (int) Math.ceil(ms / 50.0);
	}

	static float yawTo(Vec3 eye, Vec3 to) {
		return (float) (Math.atan2(to.z - eye.z, to.x - eye.x) * 180.0 / Math.PI) - 90.0f;
	}

	static float pitchTo(Vec3 eye, Vec3 to) {
		double flat = Math.sqrt((to.x - eye.x) * (to.x - eye.x) + (to.z - eye.z) * (to.z - eye.z));
		return (float) (-(Math.atan2(to.y - eye.y, flat) * 180.0 / Math.PI));
	}

	static Vec3 point(LivingEntity e) {
		AABB b = e.getBoundingBox();
		return new Vec3(e.getX(), b.minY + (b.maxY - b.minY) * 0.65, e.getZ());
	}

	static boolean weapon(ItemStack s) {
		return s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.is(Items.MACE) || s.is(Items.TRIDENT);
	}

	static class AimAssistFlux extends Module {
		final Setting hT = addHeader("Targets");
		final Setting players = addBool("Players", true);
		final Setting hostile = addBool("Hostile Mobs", false);
		final Setting neutral = addBool("Neutral Mobs", false);
		final Setting other = addBool("Other Living", false);
		final Setting visible = addBool("Visible Only", true);
		final Setting sticky = addBool("Sticky Targeting", false);
		final Setting hA = addHeader("Aim");
		final Setting aimMode = addMode("Aim Mode", "Smooth", "Blatant");
		final Setting axis = addMode("Aim Axis", "Both", "Horizontal", "Vertical");
		final Setting range = addNum("Range", 4.5, 1, 8, 0.5).unit(" m");
		final Setting fov = addNum("Aim FOV", 90, 10, 360, 10).unit(" deg");
		final Setting hStr = addNum("Horizontal Strength", 60, 5, 100, 5).unit("%");
		final Setting vStr = addNum("Vertical Strength", 40, 5, 100, 5).unit("%");
		final Setting smooth = addNum("Aim Smoothness", 0, 0, 90, 5).unit("%");
		final Setting hC = addHeader("Conditions");
		final Setting onlyWeapon = addBool("Only Weapon", false);
		final Setting clickOnly = addBool("Click Only", false);
		final Setting hD = addHeader("Delays");
		final Setting switchDelay = addNum("Target Switch Delay", 100, 0, 1000, 50).unit(" ms");
		final Setting settleMs = addNum("Weapon Settle", 100, 0, 1000, 50).unit(" ms");

		LivingEntity target;
		int switchCool = 0;
		int settleTicks = 0;
		int lastSlot = -1;

		AimAssistFlux() {
			super("AimAssist", Category.COMBAT);
		}

		private boolean allowed(Minecraft mc, LivingEntity e) {
			if (e == mc.player || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) return false;
			if (e instanceof Player) return players.on;
			if (e instanceof Enemy) return hostile.on;
			if (e instanceof NeutralMob) return neutral.on;
			return other.on;
		}

		@Override
		public void onTick(Minecraft mc) {
			if (mc.level == null || mc.screen != null) return;
			LocalPlayer me = mc.player;
			int slot = me.getInventory().getSelectedSlot();
			if (slot != lastSlot) {
				lastSlot = slot;
				settleTicks = ticks(settleMs.num);
			}
			if (settleTicks > 0) {
				settleTicks--;
				return;
			}
			if (switchCool > 0) switchCool--;
			if (onlyWeapon.on && !weapon(me.getMainHandItem())) return;
			if (clickOnly.on && !mc.options.keyAttack.isDown()) return;

			Vec3 eye = me.getEyePosition();
			LivingEntity best = null;
			double bestAngle = 1.0e9;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (!(e instanceof LivingEntity le) || !allowed(mc, le)) continue;
				if (me.distanceTo(le) > range.num) continue;
				if (visible.on && !me.hasLineOfSight(le)) continue;
				float dy = Math.abs(Mth.wrapDegrees(yawTo(eye, point(le)) - me.getYRot()));
				if (dy > fov.num / 2.0) continue;
				if (dy < bestAngle) {
					bestAngle = dy;
					best = le;
				}
			}
			if (target != null) {
				float td = Math.abs(Mth.wrapDegrees(yawTo(eye, point(target)) - me.getYRot()));
				if (!allowed(mc, target) || me.distanceTo(target) > range.num || td > fov.num / 2.0) target = null;
			}
			if (target == null) {
				target = best;
				switchCool = ticks(switchDelay.num);
			} else if (best != null && best != target && !sticky.on && switchCool <= 0) {
				target = best;
				switchCool = ticks(switchDelay.num);
			}
			if (target == null) return;

			Vec3 to = point(target);
			float dyaw = Mth.wrapDegrees(yawTo(eye, to) - me.getYRot());
			float dpitch = pitchTo(eye, to) - me.getXRot();
			boolean blatant = aimMode.mode().equals("Blatant");
			double keep = 1.0 - smooth.num / 100.0;
			double kh = blatant ? 1.0 : hStr.num / 100.0 * keep;
			double kv = blatant ? 1.0 : vStr.num / 100.0 * keep;
			double yawStep = axis.mode().equals("Vertical") ? 0.0 : dyaw * kh;
			double pitchStep = axis.mode().equals("Horizontal") ? 0.0 : dpitch * kv;
			me.turn(yawStep / 0.15, pitchStep / 0.15);
		}
	}

	static class ShieldBreakFlux extends Module {
		final Setting hT = addHeader("Trigger");
		final Setting trigger = addMode("Trigger", "On Swing", "Auto");
		final Setting wield = addMode("Wielded Item", "Sword", "Sword + Axe", "Anything");
		final Setting maxDist = addNum("Max Distance", 3.0, 1, 6, 0.5).unit(" m");
		final Setting hO = addHeader("Odds");
		final Setting success = addNum("Success Rate", 100, 10, 100, 5).unit("%");
		final Setting hTi = addHeader("Timing");
		final Setting swapWait = addNum("Swap Wait", 50, 0, 500, 25).unit(" ms");
		final Setting swapBack = addBool("Swap Back", true);
		final Setting backDelay = addNum("Swap Back Delay", 50, 0, 500, 25).unit(" ms");
		final Setting gap = addNum("Attempt Gap", 250, 0, 2000, 50).unit(" ms");
		final Setting retry = addNum("Retry Lockout", 1500, 0, 5000, 100).unit(" ms");
		final Setting minCharge = addNum("Min Charge", 0, 0, 1, 0.05);
		final Setting hA = addHeader("Aim");
		final Setting facing = addMode("Facing", "Off", "Smooth", "Instant");

		int state = 0;
		int timer = 0;
		int tries = 0;
		int prev = -1;
		int lock = 0;
		int lastId = -1;
		long lastTick = -100000;
		Player victim;

		ShieldBreakFlux() {
			super("AutoShieldBreak", Category.COMBAT);
		}

		private boolean heldOk(ItemStack s) {
			String m = wield.mode();
			if (m.equals("Anything")) return true;
			if (m.equals("Sword")) return s.is(ItemTags.SWORDS);
			return s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES);
		}

		private void face(LocalPlayer me, Player t) {
			String f = facing.mode();
			if (f.equals("Off")) return;
			Vec3 to = t.getBoundingBox().getCenter();
			if (f.equals("Instant")) {
				FluxCombat.lookAt(me, to, 0);
				return;
			}
			Vec3 eye = me.getEyePosition();
			me.turn(Mth.wrapDegrees(yawTo(eye, to) - me.getYRot()) * 0.6 / 0.15,
				(pitchTo(eye, to) - me.getXRot()) * 0.6 / 0.15);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (mc.gameMode == null || mc.level == null || mc.screen != null) return;
			LocalPlayer me = mc.player;
			if (lock > 0) lock--;

			if (state == 1) {
				if (timer > 0) {
					timer--;
					return;
				}
				if (victim == null || !victim.isAlive()) {
					state = 2;
					timer = 0;
					return;
				}
				if (me.getAttackStrengthScale(0.5f) < minCharge.num && tries++ < 20) return;
				face(me, victim);
				mc.gameMode.attack(me, victim);
				me.swing(InteractionHand.MAIN_HAND);
				state = 2;
				timer = ticks(backDelay.num);
				return;
			}
			if (state == 2) {
				if (timer > 0) {
					timer--;
					return;
				}
				if (swapBack.on && prev != -1) FluxCombat.select(mc, prev);
				prev = -1;
				state = 0;
				victim = null;
				lock = ticks(gap.num);
				return;
			}

			if (lock > 0) return;
			if (trigger.mode().equals("On Swing") && !mc.options.keyAttack.isDown()) return;
			if (!heldOk(me.getMainHandItem())) return;
			Player t = null;
			double bd = maxDist.num * maxDist.num;
			for (Player p : mc.level.players()) {
				if (p == me || !p.isAlive() || !p.isBlocking()) continue;
				double d = me.distanceToSqr(p);
				if (d < bd) {
					bd = d;
					t = p;
				}
			}
			if (t == null) return;
			long now = mc.level.getGameTime();
			if (t.getId() == lastId && now - lastTick < ticks(retry.num)) return;
			if (Math.random() * 100.0 > success.num) {
				lock = ticks(gap.num);
				return;
			}
			int axe = FluxCombat.findHotbar(mc, s -> s.is(ItemTags.AXES));
			if (axe == -1) return;
			victim = t;
			lastId = t.getId();
			lastTick = now;
			tries = 0;
			if (me.getMainHandItem().is(ItemTags.AXES)) {
				prev = -1;
				timer = 0;
			} else {
				prev = FluxCombat.selected(mc);
				FluxCombat.select(mc, axe);
				timer = ticks(swapWait.num);
			}
			state = 1;
		}
	}

	static class TotemFlux extends Module {
		final Setting hB = addHeader("Behavior");
		final Setting autoOpen = addBool("Auto Open", true);
		final Setting autoClose = addBool("Auto Close", true);
		final Setting refill = addBool("Refill While Open", true);
		final Setting keepHotbar = addBool("Keep Hotbar Totem", true);
		final Setting hD = addHeader("Delays");
		final Setting reaction = addNum("Reaction", 80, 0, 500, 10).unit(" ms");
		final Setting step = addNum("Step Delay", 50, 0, 300, 10).unit(" ms");

		int react = 0;
		int wait = 0;
		boolean opened = false;

		TotemFlux() {
			super("AutoTotem", Category.COMBAT);
		}

		private int find(Minecraft mc, boolean hotbar) {
			int from = hotbar ? 36 : 9;
			int to = hotbar ? 44 : 35;
			for (int slot = from; slot <= to; slot++) {
				if (mc.player.inventoryMenu.getSlot(slot).getItem().is(Items.TOTEM_OF_UNDYING)) return slot;
			}
			return -1;
		}

		private void click(Minecraft mc, int slot) {
			mc.gameMode.handleInventoryMouseClick(
				mc.player.inventoryMenu.containerId, slot, 40, ClickType.SWAP, mc.player);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (mc.gameMode == null) return;
			LocalPlayer me = mc.player;
			boolean screenOpen = mc.screen instanceof InventoryScreen;
			if (me.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
				react = ticks(reaction.num);
				if (opened) {
					if (autoClose.on && screenOpen) me.closeContainer();
					opened = false;
				}
				return;
			}
			if (react > 0) {
				react--;
				return;
			}
			if (wait > 0) {
				wait--;
				return;
			}
			int inv = find(mc, false);
			int hot = find(mc, true);
			int slot;
			if (keepHotbar.on) slot = inv != -1 ? inv : hot;
			else slot = hot != -1 ? hot : inv;
			if (slot == -1) {
				if (opened && autoClose.on && screenOpen) me.closeContainer();
				opened = false;
				return;
			}
			if (slot >= 36) {
				click(mc, slot);
				wait = ticks(step.num);
				return;
			}
			if (screenOpen) {
				if (refill.on || opened) {
					click(mc, slot);
					wait = ticks(step.num);
				}
				return;
			}
			if (mc.screen == null && autoOpen.on) {
				mc.setScreen(new InventoryScreen(me));
				opened = true;
				wait = ticks(step.num);
			}
		}
	}

	static class WebFlux extends Module {
		final Setting hT = addHeader("Trigger");
		final Setting trigger = addMode("Trigger", "Proximity", "On Hit", "Next Hit", "One Shot");
		final Setting coverage = addMode("Coverage", "Feet", "Head", "Full");
		final Setting range = addNum("Range", 4.5, 2, 6, 0.5).unit(" m");
		final Setting hTi = addHeader("Timing");
		final Setting delay = addNum("Delay", 200, 0, 2000, 50).unit(" ms");
		final Setting swapBack = addBool("Swap Back", true);

		float last = 1.0f;
		boolean armed = true;
		int cool = 0;

		WebFlux() {
			super("AutoWeb", Category.COMBAT);
		}

		@Override
		public void onEnable() {
			armed = true;
		}

		@Override
		public void onTick(Minecraft mc) {
			if (mc.gameMode == null || mc.screen != null) return;
			LocalPlayer me = mc.player;
			float s = me.getAttackStrengthScale(0.0f);
			boolean hit = last > 0.5f && s < 0.2f && FluxCombat.onPlayer(mc);
			last = s;
			if (cool > 0) {
				cool--;
				return;
			}
			String trig = trigger.mode();
			Player t;
			if (trig.equals("On Hit") || trig.equals("Next Hit")) {
				if (!hit || (trig.equals("Next Hit") && !armed)) return;
				t = (Player) ((EntityHitResult) mc.hitResult).getEntity();
			} else {
				if (trig.equals("One Shot") && !armed) return;
				t = FluxCombat.nearest(mc, range.num);
			}
			if (t == null || me.distanceTo(t) > range.num) return;
			int web = FluxCombat.findHotbar(mc, it -> it.is(Items.COBWEB));
			if (web == -1) return;

			BlockPos feet = t.blockPosition();
			List<BlockPos> wants = new ArrayList<>();
			String cov = coverage.mode();
			if (cov.equals("Feet") || cov.equals("Full")) wants.add(feet);
			if (cov.equals("Head") || cov.equals("Full")) wants.add(feet.above());

			int prev = FluxCombat.selected(mc);
			int placed = 0;
			for (BlockPos p : wants) {
				if (!mc.level.getBlockState(p).isAir() || mc.level.getBlockState(p.below()).isAir()) continue;
				Vec3 hitPos = Vec3.atCenterOf(p.below()).add(0, 0.5, 0);
				if (me.getEyePosition().distanceTo(hitPos) > 4.5) continue;
				FluxCombat.select(mc, web);
				FluxCombat.placeOn(mc, p.below());
				placed++;
			}
			if (swapBack.on || placed == 0) FluxCombat.select(mc, prev);
			if (placed > 0) {
				cool = ticks(delay.num);
				if (trig.equals("Next Hit")) armed = false;
				if (trig.equals("One Shot")) {
					armed = false;
					setEnabled(false);
				}
			}
		}
	}

	public static void register(List<Module> list) {
		list.removeIf(m -> m.name.equals("AimAssist") || m.name.equals("AutoShieldBreak")
			|| m.name.equals("ShieldBreaker") || m.name.equals("AutoTotem") || m.name.equals("AutoWeb"));
		list.add(new AimAssistFlux());
		list.add(new ShieldBreakFlux());
		list.add(new TotemFlux());
		list.add(new WebFlux());
	}
                    }
