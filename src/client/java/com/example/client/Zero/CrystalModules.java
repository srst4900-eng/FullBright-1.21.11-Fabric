package com.example.client.zero;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Crystal, Cart and Bow groups. */
public class CrystalModules {

	public static void register(List<Module> list) {
		list.add(new AutoCrystal());
		list.add(new CrystalAura());
		list.add(new CrystalDefender());
		list.add(new AutoAnchor("AutoAnchor", false));
		list.add(new AutoAnchor("SafeAnchor", true));
		list.add(new KeyAnchor());
		list.add(new AutoCart());
		list.add(new FastCart());
		list.add(new AutoXBowCart());
		list.add(new OverloadCart());
		list.add(new QuantumCart());
		list.add(new CartBlocker());
		list.add(new BowAimbot());
		list.add(new BowSpam());
	}

	private static boolean obsidianBase(Minecraft mc, BlockPos p) {
		BlockState s = mc.level.getBlockState(p);
		return s.is(Blocks.OBSIDIAN) || s.is(Blocks.BEDROCK);
	}

	// --------------------------------------------------------------------- Crystal

	/** While you hold use on obsidian or bedrock: places an end crystal and breaks it. */
	static class AutoCrystal extends Module {
		final Setting place = addBool("Place", true);
		final Setting brk = addBool("Break", true);
		final Setting needUse = addBool("Require Use Key", true);
		final Setting placeDelay = addNum("Place Delay", 100, 0, 500, 50).unit(" ms");
		final Setting breakDelay = addNum("Break Delay", 50, 0, 500, 50).unit(" ms");
		private int placeCool;
		private int breakCool;

		AutoCrystal() {
			super("AutoCrystal", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (placeCool > 0) placeCool--;
			if (breakCool > 0) breakCool--;
			if (needUse.on && !mc.options.keyUse.isDown()) return;

			if (brk.on && breakCool == 0 && mc.hitResult instanceof EntityHitResult r
					&& r.getEntity().getType() == EntityType.END_CRYSTAL) {
				FluxCombat.attack(mc, r.getEntity());
				breakCool = FluxCombat.ticks(breakDelay.num);
				return;
			}
			if (!place.on || placeCool > 0 || !mc.player.getMainHandItem().is(Items.END_CRYSTAL)) return;
			BlockHitResult b = FluxCombat.lookedBlock(mc);
			if (b == null || b.getDirection() != Direction.UP) return;
			BlockPos base = b.getBlockPos();
			if (!obsidianBase(mc, base)) return;
			if (!mc.level.getBlockState(base.above()).isAir() || !mc.level.getBlockState(base.above(2)).isAir()) return;
			if (FluxCombat.useOn(mc, base, Direction.UP)) placeCool = FluxCombat.ticks(placeDelay.num);
		}
	}

	/** The classic hit crystal combo: breaks crystals next to the target and places new ones. */
	static class CrystalAura extends Module {
		final Setting range = addNum("Target Range", 7, 3, 12, 0.5).unit(" m");
		final Setting minSelf = addNum("Min Self Distance", 2.5, 1, 6, 0.5).unit(" m");
		final Setting item = addMode("Allowed Item", "Sword/Axe", "Crystal", "Any");
		final Setting placeDelay = addNum("Place Delay", 100, 0, 500, 50).unit(" ms");
		final Setting breakDelay = addNum("Break Delay", 50, 0, 500, 50).unit(" ms");
		private int cool;

		CrystalAura() {
			super("CrystalAura", Category.COMBAT);
		}

		private boolean holdingAllowed(LocalPlayer me) {
			ItemStack held = me.getMainHandItem();
			String m = item.mode();
			if (m.equals("Any")) return true;
			if (m.equals("Crystal")) return held.is(Items.END_CRYSTAL);
			return FluxCombat.sword(held) || FluxCombat.axe(held);
		}

		private BlockPos findBase(Minecraft mc, Player t) {
			BlockPos c = t.blockPosition();
			Vec3 eye = mc.player.getEyePosition();
			BlockPos best = null;
			double bd = Double.MAX_VALUE;
			for (int dx = -3; dx <= 3; dx++) {
				for (int dy = -2; dy <= 0; dy++) {
					for (int dz = -3; dz <= 3; dz++) {
						BlockPos p = c.offset(dx, dy, dz);
						if (!obsidianBase(mc, p)) continue;
						if (!mc.level.getBlockState(p.above()).isAir() || !mc.level.getBlockState(p.above(2)).isAir()) continue;
						Vec3 spot = Vec3.atCenterOf(p.above());
						if (eye.distanceTo(Vec3.atCenterOf(p).add(0.0, 0.5, 0.0)) > 4.5) continue;
						if (mc.player.position().distanceTo(spot) < minSelf.num) continue;
						double d = t.position().distanceToSqr(spot);
						if (d < bd) {
							bd = d;
							best = p;
						}
					}
				}
			}
			return best;
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (cool > 0) {
				cool--;
				return;
			}
			LocalPlayer me = mc.player;
			if (!holdingAllowed(me)) return;
			Player t = FluxCombat.nearest(mc, range.num);
			if (t == null) return;

			Entity crystal = null;
			double bd = 9.0;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() != EntityType.END_CRYSTAL || me.distanceTo(e) > 4.5) continue;
				if (me.distanceTo(e) < minSelf.num) continue;
				double d = e.distanceToSqr(t);
				if (d < bd) {
					bd = d;
					crystal = e;
				}
			}
			if (crystal != null) {
				FluxCombat.attack(mc, crystal);
				cool = FluxCombat.ticks(breakDelay.num);
				return;
			}
			int slot = FluxCombat.hotbar(mc, Items.END_CRYSTAL);
			if (slot == -1) return;
			BlockPos base = findBase(mc, t);
			if (base == null) return;
			int prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, slot);
			FluxCombat.useOn(mc, base, Direction.UP);
			FluxCombat.select(mc, prev);
			cool = FluxCombat.ticks(placeDelay.num);
		}
	}

	/** Walls you off from end crystals and respawn anchors that are about to blow. */
	static class CrystalDefender extends Module {
		final Setting range = addNum("Range", 6, 3, 8, 0.5).unit(" m");
		final Setting anchors = addBool("Anchors", true);
		private int cool;

		CrystalDefender() {
			super("CrystalDefender", Category.COMBAT);
		}

		private Vec3 findThreat(Minecraft mc) {
			LocalPlayer me = mc.player;
			Vec3 best = null;
			double bd = range.num * range.num;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() != EntityType.END_CRYSTAL) continue;
				double d = me.distanceToSqr(e);
				if (d < bd) {
					bd = d;
					best = e.position();
				}
			}
			if (best != null || !anchors.on) return best;
			BlockPos c = me.blockPosition();
			for (int dx = -4; dx <= 4; dx++) {
				for (int dy = -2; dy <= 3; dy++) {
					for (int dz = -4; dz <= 4; dz++) {
						BlockPos p = c.offset(dx, dy, dz);
						if (!mc.level.getBlockState(p).is(Blocks.RESPAWN_ANCHOR)) continue;
						double d = Vec3.atCenterOf(p).distanceToSqr(me.position());
						if (d < bd) {
							bd = d;
							best = Vec3.atCenterOf(p);
						}
					}
				}
			}
			return best;
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			if (cool > 0) {
				cool--;
				return;
			}
			Vec3 threat = findThreat(mc);
			if (threat == null) return;
			int slot = FluxCombat.hotbar(mc, Items.OBSIDIAN);
			if (slot == -1) {
				slot = FluxCombat.findHotbar(mc, s -> s.getItem() instanceof BlockItem && !s.is(Items.TNT)
					&& !s.is(Items.COBWEB) && !s.is(Items.RESPAWN_ANCHOR) && !s.is(Items.END_CRYSTAL));
			}
			if (slot == -1) return;
			LocalPlayer me = mc.player;
			Vec3 d = threat.subtract(me.position());
			Direction h = Math.abs(d.x) > Math.abs(d.z)
				? (d.x > 0 ? Direction.EAST : Direction.WEST)
				: (d.z > 0 ? Direction.SOUTH : Direction.NORTH);
			BlockPos feet = me.blockPosition().relative(h);
			int prev = FluxCombat.selected(mc);
			FluxCombat.select(mc, slot);
			boolean placed = FluxCombat.placeAt(mc, feet) || FluxCombat.placeAt(mc, feet.above());
			FluxCombat.select(mc, prev);
			if (placed) cool = 3;
		}
	}

	/** Charges a respawn anchor with glowstone, then blows it up. */
	static class AnchorMacro {
		BlockPos pos;
		int stage;
		int timer;

		void start(BlockPos p) {
			pos = p;
			stage = 1;
			timer = 0;
		}

		boolean busy() {
			return stage != 0;
		}

		void tick(Minecraft mc, int stepDelay) {
			if (stage == 0) return;
			if (timer > 0) {
				timer--;
				return;
			}
			if (!mc.level.getBlockState(pos).is(Blocks.RESPAWN_ANCHOR)) {
				stage = 0;
				return;
			}
			int prev = FluxCombat.selected(mc);
			if (stage == 1) {
				int gs = FluxCombat.hotbar(mc, Items.GLOWSTONE);
				if (gs == -1) {
					stage = 0;
					return;
				}
				FluxCombat.select(mc, gs);
				boolean ok = FluxCombat.useOn(mc, pos, FluxCombat.bestFace(mc, pos));
				FluxCombat.select(mc, prev);
				stage = ok ? 2 : 0;
				timer = stepDelay;
				return;
			}
			int safe = FluxCombat.findHotbar(mc, s -> !s.is(Items.GLOWSTONE));
			if (safe != -1) FluxCombat.select(mc, safe);
			FluxCombat.useOn(mc, pos, FluxCombat.bestFace(mc, pos));
			FluxCombat.select(mc, prev);
			stage = 0;
		}
	}

	/** AutoAnchor, and SafeAnchor which first puts a glowstone shield between you and the anchor. */
	static class AutoAnchor extends Module {
		final Setting range = addNum("Enemy Range", 6, 2, 10, 0.5).unit(" m");
		final Setting delay = addNum("Step Delay", 100, 0, 500, 50).unit(" ms");
		private final AnchorMacro macro = new AnchorMacro();
		private final boolean shield;

		AutoAnchor(String name, boolean shield) {
			super(name, Category.COMBAT);
			this.shield = shield;
		}

		private BlockPos findAnchor(Minecraft mc, Player t) {
			BlockPos c = t.blockPosition();
			Vec3 eye = mc.player.getEyePosition();
			BlockPos best = null;
			double bd = Double.MAX_VALUE;
			for (int dx = -3; dx <= 3; dx++) {
				for (int dy = -2; dy <= 3; dy++) {
					for (int dz = -3; dz <= 3; dz++) {
						BlockPos p = c.offset(dx, dy, dz);
						if (!mc.level.getBlockState(p).is(Blocks.RESPAWN_ANCHOR)) continue;
						if (eye.distanceTo(Vec3.atCenterOf(p)) > 4.5) continue;
						double d = t.position().distanceToSqr(Vec3.atCenterOf(p));
						if (d < bd) {
							bd = d;
							best = p;
						}
					}
				}
			}
			return best;
		}

		/** Puts one shield block down. True while the shield is still being built. */
		private boolean building(Minecraft mc, BlockPos anchor) {
			if (!shield) return false;
			int gs = FluxCombat.hotbar(mc, Items.GLOWSTONE);
			if (gs == -1) return false;
			LocalPlayer me = mc.player;
			Vec3 d = Vec3.atCenterOf(anchor).subtract(me.position());
			Direction h = Math.abs(d.x) > Math.abs(d.z)
				? (d.x > 0 ? Direction.EAST : Direction.WEST)
				: (d.z > 0 ? Direction.SOUTH : Direction.NORTH);
			BlockPos c = me.blockPosition().relative(h);
			if (c.equals(anchor) || c.above().equals(anchor)) return false;
			BlockPos[] cells = {c, c.above()};
			for (BlockPos p : cells) {
				if (!mc.level.getBlockState(p).isAir()) continue;
				int prev = FluxCombat.selected(mc);
				FluxCombat.select(mc, gs);
				boolean ok = FluxCombat.placeAt(mc, p);
				FluxCombat.select(mc, prev);
				return ok;
			}
			return false;
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			macro.tick(mc, FluxCombat.ticks(delay.num));
			if (macro.busy()) return;
			Player t = FluxCombat.nearest(mc, range.num);
			if (t == null) return;
			BlockPos a = findAnchor(mc, t);
			if (a == null || building(mc, a)) return;
			macro.start(a);
		}
	}

	/** One key press runs the anchor macro on the block you are looking at. */
	static class KeyAnchor extends CombatModules.OneShot {
		private final AnchorMacro macro = new AnchorMacro();
		private BlockPos pending;
		private int phase;
		private int wait;

		KeyAnchor() {
			super("KeyAnchor");
		}

		@Override
		public void onEnable() {
			super.onEnable();
			phase = 0;
			pending = null;
		}

		@Override
		boolean step(Minecraft mc) {
			if (phase == 0) {
				BlockHitResult b = FluxCombat.lookedBlock(mc);
				if (b == null) return true;
				if (mc.level.getBlockState(b.getBlockPos()).is(Blocks.RESPAWN_ANCHOR)) {
					macro.start(b.getBlockPos());
					phase = 2;
					return false;
				}
				int slot = FluxCombat.hotbar(mc, Items.RESPAWN_ANCHOR);
				if (slot == -1) return true;
				int prev = FluxCombat.selected(mc);
				FluxCombat.select(mc, slot);
				boolean ok = FluxCombat.useOn(mc, b.getBlockPos(), b.getDirection());
				FluxCombat.select(mc, prev);
				if (!ok) return true;
				pending = b.getBlockPos().relative(b.getDirection());
				wait = 2;
				phase = 1;
				return false;
			}
			if (phase == 1) {
				if (--wait > 0) return false;
				macro.start(pending);
				phase = 2;
				return false;
			}
			macro.tick(mc, 2);
			return !macro.busy();
		}
	}

	// ------------------------------------------------------------------------ Cart

	/** Places a rail, then TNT minecarts on it, and can shoot them with a loaded crossbow. */
	static class CartRoutine {
		BlockPos rail;
		int stage;
		int timer;
		int carts;
		int placed;
		boolean shoot;

		void start(BlockPos at, int cartCount, boolean shootAfter) {
			rail = at;
			carts = cartCount;
			shoot = shootAfter;
			placed = 0;
			stage = 1;
			timer = 0;
		}

		boolean busy() {
			return stage != 0;
		}

		void tick(Minecraft mc) {
			if (stage == 0) return;
			if (timer > 0) {
				timer--;
				return;
			}
			int prev = FluxCombat.selected(mc);
			if (stage == 1) {
				if (!mc.level.getBlockState(rail).is(BlockTags.RAILS)) {
					int r = FluxCombat.hotbar(mc, Items.RAIL);
					if (r == -1) {
						stage = 0;
						return;
					}
					FluxCombat.select(mc, r);
					boolean ok = FluxCombat.placeAt(mc, rail);
					FluxCombat.select(mc, prev);
					if (!ok) {
						stage = 0;
						return;
					}
				}
				stage = 2;
				timer = 2;
				return;
			}
			if (stage == 2) {
				int c = FluxCombat.hotbar(mc, Items.TNT_MINECART);
				if (c == -1 || !mc.level.getBlockState(rail).is(BlockTags.RAILS)) {
					stage = 0;
					return;
				}
				FluxCombat.select(mc, c);
				FluxCombat.useOn(mc, rail, Direction.UP);
				FluxCombat.select(mc, prev);
				if (++placed >= carts) {
					stage = shoot ? 3 : 0;
					timer = 2;
				}
				return;
			}
			int x = FluxCombat.hotbar(mc, Items.CROSSBOW);
			if (x != -1) {
				FluxCombat.select(mc, x);
				FluxCombat.useAt(mc, Vec3.atCenterOf(rail).add(0.0, -0.2, 0.0));
				FluxCombat.select(mc, prev);
			}
			stage = 0;
		}
	}

	/** Places a rail and a TNT minecart where your burning arrow is about to come down. */
	static class AutoCart extends Module {
		final Setting reach = addNum("Reach", 4.5, 2, 5, 0.5).unit(" m");
		private final CartRoutine routine = new CartRoutine();
		private final Set<Integer> seen = new HashSet<>();
		private final Set<Integer> mine = new HashSet<>();
		private final Set<Integer> done = new HashSet<>();

		AutoCart() {
			super("AutoCart", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			routine.tick(mc);
			if (routine.busy()) return;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() != EntityType.ARROW) continue;
				int id = e.getId();
				if (seen.add(id) && e.distanceTo(mc.player) < 3.5f) mine.add(id);
				if (!mine.contains(id) || done.contains(id) || !e.isOnFire()) continue;
				BlockHitResult hit = FluxCombat.landing(mc, e, 0.05);
				if (hit == null) continue;
				done.add(id);
				BlockPos cell = hit.getBlockPos().relative(hit.getDirection());
				if (mc.player.getEyePosition().distanceTo(Vec3.atCenterOf(cell)) > reach.num) continue;
				routine.start(cell, 1, false);
				return;
			}
			if (seen.size() > 400) {
				seen.clear();
				mine.clear();
				done.clear();
			}
		}
	}

	/** Every time you place a rail by hand, it puts a TNT minecart on it. */
	static class FastCart extends Module {
		private final CartRoutine routine = new CartRoutine();
		private BlockPos pending;
		private int wait;

		FastCart() {
			super("FastCart", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			routine.tick(mc);
			if (routine.busy()) return;
			if (mc.options.keyUse.isDown() && mc.player.getMainHandItem().is(Items.RAIL)) {
				BlockHitResult b = FluxCombat.lookedBlock(mc);
				if (b != null) {
					pending = b.getBlockPos().relative(b.getDirection());
					wait = 6;
				}
			}
			if (pending == null) return;
			if (mc.level.getBlockState(pending).is(BlockTags.RAILS)) {
				routine.start(pending, 1, false);
				pending = null;
			} else if (--wait <= 0) {
				pending = null;
			}
		}
	}

	/** Cart combo on the nearest player: rail, TNT minecarts, then shoot them. */
	static class CartCombo extends CombatModules.OneShot {
		private final CartRoutine routine = new CartRoutine();
		private final int carts;
		private boolean started;

		CartCombo(String name, int carts) {
			super(name);
			this.carts = carts;
		}

		@Override
		public void onEnable() {
			super.onEnable();
			started = false;
		}

		@Override
		boolean step(Minecraft mc) {
			if (!started) {
				Player t = FluxCombat.nearest(mc, 5.0);
				if (t == null) return true;
				routine.start(t.blockPosition(), carts, true);
				started = true;
				return false;
			}
			routine.tick(mc);
			return !routine.busy();
		}
	}

	static class AutoXBowCart extends CartCombo {
		AutoXBowCart() {
			super("AutoXBowCart", 1);
		}
	}

	static class OverloadCart extends CartCombo {
		OverloadCart() {
			super("OverloadCart", 2);
		}
	}

	/** One shot: pearls to the nearest player, then runs the crossbow cart combo on them. */
	static class QuantumCart extends CombatModules.OneShot {
		private final CartRoutine routine = new CartRoutine();
		private int phase;
		private int wait;

		QuantumCart() {
			super("QuantumCart");
		}

		@Override
		public void onEnable() {
			super.onEnable();
			phase = 0;
		}

		@Override
		boolean step(Minecraft mc) {
			if (phase == 0) {
				Player t = FluxCombat.nearest(mc, 40.0);
				if (t == null) return true;
				float[] r = FluxCombat.pearlArc(mc, t.position());
				if (r == null || !FluxCombat.throwPearl(mc, r[0], r[1])) return true;
				phase = 1;
				wait = 30;
				return false;
			}
			if (phase == 1) {
				if (--wait > 0) return false;
				Player t = FluxCombat.nearest(mc, 5.0);
				if (t == null) return true;
				routine.start(t.blockPosition(), 1, true);
				phase = 2;
				return false;
			}
			routine.tick(mc);
			return !routine.busy();
		}
	}

	/** Protects you from TNT minecarts by breaking them or raising a shield. */
	static class CartBlocker extends Module {
		final Setting method = addMode("Method", "Break", "Shield");
		final Setting range = addNum("Range", 4.0, 2, 8, 0.5).unit(" m");
		private FluxCombat.KeyHold use;
		private int cool;

		CartBlocker() {
			super("CartBlocker", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (use == null) use = new FluxCombat.KeyHold(mc.options.keyUse);
			use.tick();
			if (!FluxCombat.free(mc)) return;
			if (cool > 0) {
				cool--;
				return;
			}
			LocalPlayer me = mc.player;
			Entity cart = null;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() == EntityType.TNT_MINECART && me.distanceTo(e) <= range.num) {
					cart = e;
					break;
				}
			}
			if (cart == null) return;
			if (method.mode().equals("Break")) {
				if (me.distanceTo(cart) <= 3.0f) {
					FluxCombat.attack(mc, cart);
					cool = 4;
				}
				return;
			}
			if (!me.getOffhandItem().is(Items.SHIELD)) {
				int s = FluxCombat.hotbar(mc, Items.SHIELD);
				if (s == -1) return;
				FluxCombat.select(mc, s);
			}
			use.set(true, 10);
			cool = 10;
		}

		@Override
		public void onDisable() {
			if (use != null) use.cancel();
		}
	}

	// ------------------------------------------------------------------------- Bow

	/** While you draw a bow, charge a trident or hold a crossbow, aims at the best target. */
	static class BowAimbot extends Module {
		final Setting range = addNum("Range", 50, 10, 100, 1).unit(" m");
		final Setting fov = addNum("FOV", 90, 10, 360, 10).unit(" deg");
		final Setting smooth = addNum("Smoothness", 50, 5, 100, 5).unit("%");
		final Setting visible = addBool("Visible Only", true);

		BowAimbot() {
			super("BowAimbot", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			LocalPlayer me = mc.player;
			ItemStack held = me.getMainHandItem();
			double speed;
			if (held.is(Items.BOW) && me.isUsingItem()) {
				double f = Math.min(me.getTicksUsingItem() / 20.0, 1.0);
				speed = Math.max((f * f + f * 2.0) / 3.0, 0.1) * 3.0;
			} else if (held.is(Items.CROSSBOW) && mc.options.keyUse.isDown()) {
				speed = 3.15;
			} else if (held.is(Items.TRIDENT) && me.isUsingItem()) {
				speed = 2.5;
			} else {
				return;
			}
			Player best = null;
			double bestAngle = fov.num / 2.0;
			Vec3 eye = me.getEyePosition();
			for (Player p : mc.level.players()) {
				if (!FluxCombat.valid(mc, p) || me.distanceTo(p) > range.num) continue;
				if (visible.on && !me.hasLineOfSight(p)) continue;
				float dy = Math.abs(Mth.wrapDegrees(
					FluxCombat.yawTo(eye, p.getBoundingBox().getCenter()) - me.getYRot()));
				if (dy < bestAngle) {
					bestAngle = dy;
					best = p;
				}
			}
			if (best != null) FluxCombat.aimProjectile(mc, best, speed, 0.05, smooth.num / 100.0);
		}
	}

	/** Keeps a bow firing while you hold use: draws, releases at the set charge, draws again. */
	static class BowSpam extends Module {
		final Setting draw = addNum("Draw Ticks", 20, 3, 20, 1).unit(" ticks");

		BowSpam() {
			super("BowSpam", Category.COMBAT);
		}

		@Override
		public void onTick(Minecraft mc) {
			if (!FluxCombat.free(mc)) return;
			LocalPlayer me = mc.player;
			if (!mc.options.keyUse.isDown() || !me.getMainHandItem().is(Items.BOW)) return;
			if (me.isUsingItem() && me.getTicksUsingItem() >= draw.num) {
				mc.gameMode.releaseUsingItem(me);
				mc.gameMode.useItem(me, InteractionHand.MAIN_HAND);
			}
		}
	}
										}
