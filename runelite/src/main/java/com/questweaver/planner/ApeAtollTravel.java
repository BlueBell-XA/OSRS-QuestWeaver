package com.questweaver.planner;

import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** The regular island passage, and personal teleports when their supplies are actually carried. */
@lombok.EqualsAndHashCode
final class ApeAtollTravel
{
	static final ApeAtollTravel NONE = new ApeAtollTravel(false, false, false);
	static final WorldPoint GRAND_TREE = new WorldPoint(2465, 3496, 0);
	private static final WorldPoint HANGAR = new WorldPoint(2392, 9889, 0);
	private static final WorldPoint CRASH_ISLAND = new WorldPoint(2891, 2724, 0);
	private static final WorldPoint TEMPLE = new WorldPoint(2805, 2784, 1);
	private final boolean passage, cast, seedPod;

	private ApeAtollTravel(boolean passage, boolean cast, boolean seedPod)
	{
		this.passage = passage;
		this.cast = cast;
		this.seedPod = seedPod;
	}

	static ApeAtollTravel observe(Client client, TripSupplies.Snapshot supplies, boolean monkeyOne,
		boolean awowogei, boolean monkeyTwo)
	{
		boolean canTeleport = supplies != null && client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 0
			&& (client.getTopLevelWorldView() == null || !client.getTopLevelWorldView().isInstance());
		boolean cast = canTeleport && awowogei && client.getBoostedSkillLevel(Skill.MAGIC) >= 64
			&& client.getVarbitValue(VarbitID.SPELLBOOK) == 0 && supplies.carried(ItemID.BANANA) > 0
			&& supplies.carried(ItemID.LAWRUNE) >= 2 && supplies.carried(ItemID.WATERRUNE) >= 2 && supplies.carried(ItemID.FIRERUNE) >= 2;
		return new ApeAtollTravel(monkeyOne || monkeyTwo, cast,
			canTeleport && monkeyTwo && supplies.carried(ItemID.MM2_ROYAL_SEED_POD) > 0);
	}

	TravelLeg best(WorldPoint from, WorldPoint to, boolean firstLeg, boolean plannedPassage)
	{
		if (this == NONE || from == null || to == null || !passage && !plannedPassage) return null;
		boolean fromAtoll = MonkeyRoute.onApeAtoll(from);
		boolean toAtoll = MonkeyRoute.onApeAtoll(to);
		TravelLeg boat = null;
		if (fromAtoll != toAtoll)
		{
			if (fromAtoll)
				boat = new TravelLeg(MonkeyMadnessTwoProgress.LUMDO, GRAND_TREE, "Lumdo's boat",
					"Sail to Crash Island with Lumdo, then ask Waydar to fly you back to the Grand Tree.", "Return via Crash Island", 75);
			else if (near(from, HANGAR, 40))
				boat = new TravelLeg(HANGAR, MonkeyMadnessTwoProgress.LUMDO, "Waydar",
					"Fly with Waydar to Crash Island, then sail with Lumdo to Ape Atoll.", "Continue to Ape Atoll", 65);
			else if (near(from, CRASH_ISLAND, 45))
				boat = new TravelLeg(CRASH_ISLAND, MonkeyMadnessTwoProgress.LUMDO, "Lumdo",
					"Ask Lumdo to sail to Ape Atoll.", "Sail to Ape Atoll", 30);
			else
				boat = new TravelLeg(MonkeyMadnessTwoProgress.DAERO, MonkeyMadnessTwoProgress.LUMDO, "Daero, upstairs in the Grand Tree",
					"Use Daero's Travel option. Fly with Waydar to Crash Island, then sail with Lumdo.", "Travel to Ape Atoll", 120);
		}
		else if (!toAtoll && near(from, CRASH_ISLAND, 45))
			boat = new TravelLeg(CRASH_ISLAND, GRAND_TREE, "Waydar", "Ask Waydar to fly to the Grand Tree.", "Fly to the Grand Tree", 35);
		if (!firstLeg || !surface(from) || fromAtoll && toAtoll) return boat;
		TravelLeg shortcut = null;
		if (toAtoll && cast && !RegionalRoute.entranaIsland(from))
			shortcut = new TravelLeg(from, TEMPLE, "Standard spellbook", "Cast Ape Atoll Teleport, then leave the temple.",
				"Cast Ape Atoll Teleport", 16);
		else if (!toAtoll && seedPod && to.distanceTo2D(GRAND_TREE) <= 150)
			shortcut = new TravelLeg(from, GRAND_TREE, "Royal seed pod", "Commune with your carried royal seed pod.",
				"Commune with the royal seed pod", 10);
		int baseline = boat != null ? boat.cost(from, to) : from.distanceTo2D(to);
		return shortcut != null && shortcut.cost(from, to) < baseline ? shortcut : boat;
	}

	private static boolean surface(WorldPoint point)
	{
		return point.getPlane() <= 1 && point.getY() >= 2687 && point.getY() <= 3960 && point.getX() >= 2200 && point.getX() <= 3550;
	}

	private static boolean near(WorldPoint point, WorldPoint anchor, int range)
	{
		return point.distanceTo2D(anchor) <= range;
	}
}
