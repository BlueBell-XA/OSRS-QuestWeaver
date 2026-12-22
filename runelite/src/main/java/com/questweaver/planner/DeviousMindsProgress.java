package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The journal combines several distinct item and travel states into the same stage. */
final class DeviousMindsProgress
{
	static final List<Integer> POUCHES = List.of(ItemID.RCU_POUCH_COLOSSAL, ItemID.RCU_POUCH_LARGE);
	static final List<Integer> DAMAGED_POUCHES = List.of(ItemID.RCU_POUCH_COLOSSAL_DEGRADE, ItemID.RCU_POUCH_LARGE_DEGRADE);
	static final List<Integer> ILLUMINATED = List.of(ItemID.DEVIOUS_GLOWINGPOUCH_COLOSSAL, ItemID.DEVIOUS_GLOWINGPOUCH);
	static final List<Integer> STRINGS = List.of(ItemID.BOW_STRING, ItemID.BOWSTRING_SPOOL);
	private final WorldPoint player;
	private final int stage;
	private final IntPredicate owns;
	private final boolean gotr;

	DeviousMindsProgress(WorldPoint player, int stage, IntPredicate owns, boolean gotr)
	{
		this.player = player;
		this.stage = stage;
		this.owns = owns;
		this.gotr = gotr;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		boolean entrana = RegionalRoute.entranaIsland(player);
		if (stage < 10) stops.add(DEV_START);
		if (stage < 30)
		{
			// If the bow-sword was lost after crafting it, rebuild only the missing stages.
			if (!owns.test(ItemID.DEVIOUS_BOWSWORD))
			{
				if (!owns.test(ItemID.DEVIOUS_SLENDERBLADE)) stops.add(DEV_BLADE);
				stops.add(DEV_STRING);
			}
		}
		boolean packed = ILLUMINATED.stream().anyMatch(owns::test);
		if (stage == 40 && !packed && !owns.test(ItemID.DEVIOUS_GLOWINGORB))
		{
			// The altar cutscene used up the pouch. The High Priest still has to be told before the monk's body appears.
			stops.add(DEV_ALTAR);
		}
		else if (stage < 50)
		{
			if (!packed && POUCHES.stream().noneMatch(owns::test))
				stops.add(DAMAGED_POUCHES.stream().anyMatch(owns::test) ? DEV_REPAIR : gotr ? DEV_GUARDIAN : DEV_POUCH);
			if (stage < 30) stops.add(DEV_WEAPON);
			if (!packed)
			{
				if (stage >= 30 && !owns.test(ItemID.DEVIOUS_GLOWINGORB)) stops.add(DEV_ORB);
				stops.add(DEV_ILLUMINATE);
			}
			// Inside the Abyss or the Law Altar, continue the current trip. An orb recovery
			// on the mainland resets the approach even if the player is currently inside.
			boolean needsMainland = stops.contains(DEV_ORB) || stops.contains(DEV_WEAPON)
				|| stops.contains(DEV_POUCH) || stops.contains(DEV_GUARDIAN) || stops.contains(DEV_REPAIR);
			if (!entrana || needsMainland)
			{
				if (needsMainland || !inAbyss(player) && !inLawAltar(player))
					stops.add(DEV_ABYSS);
				if (!inLawAltar(player) || stops.contains(DEV_ABYSS)) stops.add(DEV_RIFT);
				stops.add(DEV_EXIT);
			}
			stops.add(DEV_ALTAR);
		}
		if (stage < 60)
		{
			if (stage < 50 || entrana) stops.add(DEV_LEAVE);
			stops.add(DEV_BODY);
		}
		if (stage < 70)
		{
			if (stage < 60 || !entrana) stops.add(DEV_SAIL);
			stops.add(DEV_PRIEST);
		}
		if (stage < 70 || entrana) stops.add(DEV_RETURN);
		stops.add(DEV_FINISH);
		return stops;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.DEV_START: return Map.of(Skill.RUNECRAFT, 50, Skill.FLETCHING, 50);
			case CheckpointId.DEV_BLADE: return Map.of(Skill.SMITHING, 65);
			case CheckpointId.DEV_STRING: return Map.of(Skill.FLETCHING, 50);
			case CheckpointId.DEV_ILLUMINATE: return Map.of(Skill.RUNECRAFT, 50);
			default: return Map.of();
		}
	}

	boolean staysInside(Stop stop)
	{
		return inAbyss(player) && (stop == DEV_RIFT || stop == DEV_REPAIR)
			|| inLawAltar(player) && stop == DEV_EXIT
			|| RegionalRoute.entranaIsland(player) && (stop == DEV_ALTAR || stop == DEV_LEAVE || stop == DEV_PRIEST || stop == DEV_RETURN);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inAbyss(point)) return DEV_ABYSS.destination;
		return inLawAltar(point) ? SandProgress.ENTRANA_DOCK : point;
	}

	private static boolean inAbyss(WorldPoint point)
	{
		return LunarProgress.in(point, 3005, 4800, 3070, 4860);
	}

	private static boolean inLawAltar(WorldPoint point)
	{
		return LunarProgress.in(point, 2429, 4801, 2480, 4850);
	}
}
