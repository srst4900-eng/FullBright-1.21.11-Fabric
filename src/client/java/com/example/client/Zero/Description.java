package com.example.client.zero;

import java.util.HashMap;
import java.util.Map;

public class Description {
	private static final Map<String, String> MAP = new HashMap<>();

	private static void d(String name, String text) {
		MAP.put(name, text);
	}

	static {
		// Sword / SMP
		d("AimAssist", "Gently pulls your crosshair toward nearby targets while you aim and fight. Tune strength, FOV and smoothness.");
		d("AntiMiss", "Throws away clicks that would hit nothing so you do not waste your attack cooldown.");
		d("AutoExtinguish", "Puts out fire on you by placing water at your feet while you burn, then scoops it back up.");
		d("AutoHeal", "Splashes a healing potion at your feet when your health drops under the threshold.");
		d("AutoJumpReset", "Jumps on the tick you get hit to cut the knockback you take.");
		d("AutoLava", "One shot: places lava where you are looking, then picks it back up.");
		d("AutoPearl", "Throws an ender pearl at an enemy who gets too far away so the fight keeps going.");
		d("AutoShieldBreak", "When an enemy blocks, swaps to your axe, hits to disable the shield, then returns to your weapon.");
		d("AutoTotem", "Keeps a Totem of Undying in your offhand and refills it right after a pop, even by opening your inventory.");
		d("AutoWater", "Drops water at a nearby enemy's feet to slow them, then scoops it back up.");
		d("AutoWeb", "Places cobwebs at an enemy's feet or head so they cannot run. Works on proximity, on hit, or one shot.");
		d("HitSelect", "Holds back clicks that would not count, like hitting a target still in its hurt animation.");
		d("PearlChase", "When an enemy throws a pearl, predicts where it lands and throws yours to follow.");
		d("PearlWebber", "Places a cobweb where an enemy's thrown pearl is about to land.");
		d("ShiftTap", "Crouches briefly when you are hit to reduce knockback.");
		d("SpearReach", "Sword in hand: swaps to a hotbar spear for a moment to hit a target past sword reach.");
		d("Strafe", "After you land a hit, steps sideways for a moment to dodge the reply.");
		d("SwordHit", "Swaps to your hotbar sword when you left-click an enemy with another item, and back after.");
		d("TriggerBot", "Attacks automatically when your crosshair is on a target and your attack is charged.");
		d("WTap", "Resets your sprint right after you hit so the next hit knocks back again.");

		// Mace
		d("AutoMace", "While you fall onto a player it swaps to your mace, lines up and smashes, then swaps back. It can stun with an axe first.");
		d("MaceDoubleTap", "Elytra mace combo: glide at a target, smash with the mace, then tap again with a sword or axe.");
		d("BreachSwap", "When you hit an armored enemy with a sword or axe, swaps to your mace for the follow up.");
		d("AntiMace", "Answers a mace dive: when an enemy falls on you with a mace it sidesteps or raises a shield.");
		d("FallWeb", "When an enemy dives at you with a mace, puts cobwebs where you stand to kill their fall.");
		d("AlienHighCharge", "Wind charge at your feet to launch high, then taps jump in the air to open your elytra.");
		d("PerfectWindcharge", "Times your jump to the moment a wind charge reaches you.");

		// Pearl
		d("PearlCatch", "One shot: throws a pearl where you look, or straight up. Pick the style.");
		d("ChompzaInstaCatch", "One shot: straight-up pearl catch.");
		d("PearlGrapple", "One shot: throws an ender pearl that intercepts the nearest player.");
		d("PearlDisrupter", "When an enemy throws a pearl to escape, hits them right away if they are in reach.");

		// Spear
		d("SpearMaceDoubleTap", "Lands a spear hit, waits a moment, then swaps to the mace for the second hit.");
		d("TridentAssist", "While you charge a trident it aims at the nearest player and can let go at the right charge.");

		// Crystal
		d("AutoCrystal", "While you hold use on obsidian or bedrock, places an end crystal and breaks it.");
		d("CrystalAura", "The classic hit crystal combo: breaks crystals next to the target and places new ones.");
		d("CrystalDefender", "Walls you off from end crystals and respawn anchors that are about to blow.");
		d("AutoAnchor", "Respawn anchor helper: charges an anchor near an enemy with glowstone, then blows it.");
		d("SafeAnchor", "Like AutoAnchor, but puts a glowstone shield between you and the anchor first.");
		d("KeyAnchor", "One shot: runs the anchor macro on the block you are looking at.");

		// Cart
		d("AutoCart", "Places a rail and a TNT minecart where your burning arrow is about to come down.");
		d("FastCart", "Every time you place a rail by hand, it puts a TNT minecart on it.");
		d("AutoXBowCart", "One shot: places a rail and a TNT minecart under the nearest player, then shoots it with a loaded crossbow.");
		d("OverloadCart", "One shot: like AutoXBowCart but with two TNT minecarts stacked on the same rail.");
		d("QuantumCart", "One shot: pearls to the nearest player, then runs the crossbow cart combo on them.");
		d("CartBlocker", "Protects you from TNT minecarts by breaking them or raising a shield.");

		// Bow
		d("BowAimbot", "While you draw a bow, charge a trident or hold a crossbow, aims at the best target with drop and lead.");
		d("BowSpam", "Keeps a bow firing while you hold use: draws, releases at the set charge, draws again.");

		// Other
		d("Targets", "Decides which players every combat module is allowed to aim at and hit.");
		d("HUD", "Optional on-screen overlay with a module list and watermark.");
		d("Fullbright", "Makes everything fully bright with a hidden night vision effect.");
		d("ESP", "Makes other players glow so you can see them through walls.");
		d("Sprint", "Keeps you sprinting while you move forward.");
	}

	public static String get(String name) {
		return MAP.getOrDefault(name, "No description yet.");
	}
}
