package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Uses the current flail intermediate and the quest-specific locations to resume Sins of the Father. */
final class SinsProgress
{
	static final WorldPoint GRAVE_DOCK = new WorldPoint(3681, 3180, 0);
	static final int GRAVE_CROSSING_COST = 16;

	private final int stage;
	private final boolean mounted;
	private final boolean enchanted;
	private final boolean carved;
	private final boolean flail;
	final boolean useTablet;
	final boolean instanced;

	SinsProgress(Client client, int stage, IntPredicate owns)
	{
		this.stage = stage;
		mounted = owns.test(ItemID.SILVER_SICKLE_RUBY);
		enchanted = owns.test(ItemID.SILVER_SICKLE_RUBY_ENCHANTED);
		carved = owns.test(ItemID.BLISTERWOOD_SICKLE);
		flail = owns.test(ItemID.BLISTERWOOD_FLAIL);
		useTablet = owns.test(ItemID.POH_TABLET_ENCHANTRUBY) || client.getVarbitValue(VarbitID.SPELLBOOK) != 0
			|| client.getBoostedSkillLevel(Skill.MAGIC) < 49;
		instanced = client.isInInstancedRegion();
	}

	Stop next()
	{
		if (stage != 118) return null;
		if (flail) return SIN_ARM;
		if (carved) return SIN_FLAIL;
		if (enchanted) return SIN_CARVE;
		return mounted ? SIN_ENCHANT : SIN_RUBY;
	}

	static boolean vampyreBasement(WorldPoint point)
	{
		return within(point, 3074, 9767, 3081, 9779);
	}

	static boolean graveyard(WorldPoint point)
	{
		return within(point, 3675, 3170, 3713, 3196);
	}

	static boolean darkmeyer(WorldPoint point)
	{
		return within(point, 3608, 3330, 3677, 3398);
	}

	static boolean inFight(WorldPoint point)
	{
		return within(point, 3560, 3348, 3584, 3371);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (vampyreBasement(point)) return VAMP_FIGHT.destination;
		if (inLab(point)) return SIN_LAB.destination;
		if (inCrypt(point)) return SIN_KROY.destination;
		return point;
	}

	static TravelLeg graveyardBoat(WorldPoint from, WorldPoint to)
	{
		if (from == null || to == null) return null;
		boolean atGraveyard = graveyard(from);
		if (atGraveyard == graveyard(to)) return null;
		return atGraveyard
			? new TravelLeg(GRAVE_DOCK, SIN_GRAVE_BOAT.destination, "Icyene Graveyard boat", "Take the boat to Burgh de Rott.",
				"Sail to Burgh de Rott", GRAVE_CROSSING_COST)
			: new TravelLeg(SIN_GRAVE_BOAT.destination, GRAVE_DOCK, "Burgh de Rott boat", "Choose Icyene Graveyard at the boat.",
				"Sail to Icyene Graveyard", GRAVE_CROSSING_COST);
	}

	boolean interior(Stop stop, WorldPoint player)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.SIN_KROY: return inCrypt(player);
			case CheckpointId.SIN_PATER: return within(player, 3402, 9880, 3443, 9907);
			case CheckpointId.SIN_TREK:
				return within(player, 2080, 5000, 2104, 5048) || within(player, 2320, 5000, 2345, 5024)
					|| within(player, 2390, 5002, 2403, 5023);
			case CheckpointId.SIN_GRAVE_REPORT: case CheckpointId.SIN_VANESCULA: case CheckpointId.SIN_PUZZLE: case CheckpointId.SIN_TEAM: case CheckpointId.SIN_REPORT_LAB:
			case CheckpointId.SIN_DISGUISE_REPORT: case CheckpointId.SIN_DAMIEN_REPORT: case CheckpointId.SIN_ARM: case CheckpointId.SIN_BRIEF: case CheckpointId.SIN_AFTERMATH:
				return graveyard(player);
			case CheckpointId.SIN_LAB: case CheckpointId.SIN_BLOODVELD: case CheckpointId.SIN_BOOK: return inLab(player)
				|| within(player, 3623, 9681, 3639, 9702);
			case CheckpointId.SIN_DAMIEN: return within(player, 3712, 3352, 3728, 3370) && player.getPlane() == 1;
			case CheckpointId.SIN_DARKMEYER: return darkmeyer(player) || within(player, 2376, 4616, 2399, 4638);
			case CheckpointId.SIN_DESMODUS: case CheckpointId.SIN_MORDAN: case CheckpointId.SIN_MARIA: case CheckpointId.SIN_ARBORETUM:
			case CheckpointId.SIN_VALVES: case CheckpointId.SIN_LOGS: return darkmeyer(player);
			case CheckpointId.SIN_DISGUISE: case CheckpointId.SIN_VERTIDA: case CheckpointId.SIN_RUBY: case CheckpointId.SIN_ENCHANT: case CheckpointId.SIN_CARVE: case CheckpointId.SIN_FLAIL:
			case CheckpointId.SIN_FINISH: return within(player, 3588, 9609, 3606, 9619);
			case CheckpointId.SIN_VANSTROM: return graveyard(player) || instanced && inFight(player);
			default: return false;
		}
	}

	private static boolean inCrypt(WorldPoint point)
	{
		return within(point, 3724, 9751, 3744, 9775) && point.getPlane() == 1;
	}

	private static boolean inLab(WorldPoint point)
	{
		return within(point, 3585, 9722, 3638, 9752) || within(point, 3623, 9681, 3639, 9702);
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
