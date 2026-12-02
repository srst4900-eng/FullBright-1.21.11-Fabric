package com.example.client.zero;

import java.util.HashMap;
import java.util.Map;

public class Descriptions {
	private static final Map<String, String> MAP = new HashMap<>();

	private static void d(String name, String text) {
		MAP.put(name, text);
	}

	static {
		d("AimAssist", "Gently pulls your crosshair toward nearby targets while you aim and fight. Tune strength, FOV and smoothness.");
		d("AutoMace", "While you fall onto a player it swaps to your mace, lines up and smashes, then swaps back. It can stun with an axe first.");
		d("AutoShieldBreak", "When an enemy blocks, swaps to your axe, hits to disable the shield, then returns to your weapon.");
		d("AutoTotem", "Keeps a Totem of Undying in your offhand and refills it right after a pop, even by opening your inventory.");
		d("AutoInvTotem", "Moves a totem to your offhand whenever you open your inventory, or opens it for you with Auto on.");
		d("AutoWeb", "Places cobwebs at an enemy's feet or head so they cannot run. Works on proximity, on hit, or one shot.");
		d("AutoWater", "Drops water at a nearby enemy's feet to slow them, then scoops it back up.");
		d("AutoLava", "One shot: places lava where you are looking, then picks it back up.");
		d("AutoExtinguish", "Puts out fire on you by placing water at your feet while you burn.");
		d("AutoHeal", "Throws a splash healing potion at your feet when your health drops under the threshold.");
		d("AutoJumpReset", "Jumps on the tick you get hit to cut the knockback you take.");
		d("AutoPearl", "Throws an ender pearl at an enemy who gets too far away so the fight keeps going.");
		d("PearlChase", "When an enemy throws a pearl, predicts where it lands and throws yours to follow.");
		d("PearlWebber", "Places a cobweb where an enemy's thrown pearl is about to land.");
		d("ShiftTap", "Crouches briefly when you are hit to reduce knockback.");
		d("WTap", "Resets your sprint right after you hit so the next hit knocks back again.");
		d("Strafe", "After you land a hit, steps sideways for a moment to dodge the reply.");
		d("SwordHit", "Swaps to your hotbar sword when your crosshair is on a player, and back when it leaves.");
		d("TriggerBot", "Attacks automatically when your crosshair is on a target and your attack is charged.");
		d("AntiMiss", "Throws away clicks that would hit nothing so you do not waste your attack cooldown.");
		d("HitSelect", "Holds back clicks that would not count, like hitting a target still in its hurt animation.");
		d("AutoCrystal", "Places end crystals beside the nearest player and breaks them, with self damage limits.");
		d("Crystaloptimization", "Makes AutoCrystal remove each crystal the moment it is hit so the next one places sooner.");
		d("AnchorAura", "Places a respawn anchor next to the target, charges it with glowstone and detonates it.");
		d("SafeAnchor", "Like AnchorAura, but puts a block between you and the anchor first.");
		d("AutoCart", "Places a rail and a TNT minecart at the target's feet and lights it.");
		d("AutoSafeCart", "AutoCart with a block placed between you and the cart.");
		d("AutoXbowCart", "Sets up the TNT minecart and shoots it with a loaded crossbow.");
		d("AutoDoublepop", "When an enemy totem pops, hits right away and speeds up crystal and anchor timing.");
		d("AutoSpearDoublepop", "When an enemy totem pops, swaps to a spear and charges at them.");
		d("SpearAim", "While you charge a spear, smoothly aims at the nearest player.");
		d("HUD", "Optional on-screen overlay with a module list and watermark.");
		d("Fullbright", "Makes everything fully bright with a hidden night vision effect.");
		d("ESP", "Makes other players glow so you can see them through walls.");
		d("Sprint", "Keeps you sprinting while you move forward.");
	}

	public static String get(String name) {
		return MAP.getOrDefault(name, "No description yet.");
	}
}
