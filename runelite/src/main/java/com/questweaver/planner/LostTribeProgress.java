package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class LostTribeProgress
{
	private final int stage;
	private final IntPredicate owns;
	private final boolean foundRobes;

	LostTribeProgress(Client client, IntPredicate owns, int stage)
	{
		this.stage = stage;
		this.owns = owns;
		foundRobes = client.getVarbitValue(VarbitID.LOST_TRIBE_HAM) >= 1;
	}

	List<Stop> remaining(List<Stop> stops, Stop defaultHead)
	{
		Stop head = defaultHead;
		if (stage == 4) head = owns.test(ItemID.LOST_TRIBE_BROOCH) ? TRIBE_BROOCH_DUKE : TRIBE_BROOCH;
		if (stage == 5) head = owns.test(ItemID.LOST_TRIBE_BOOK) ? TRIBE_READ : TRIBE_BOOK;
		if (stage == 9)
		{
			head = owns.test(ItemID.LOST_TRIBE_SILVERWARE) ? TRIBE_TREATY : foundRobes ? TRIBE_HAM
				: owns.test(ItemID.LOST_TRIBE_CHEST_KEY) ? TRIBE_CHEST : TRIBE_KEY;
		}
		var tail = new ArrayList<>(stops.subList(stops.indexOf(head), stops.size()));
		if (stage == 10 && !owns.test(ItemID.LOST_TRIBE_TREATY)) tail.add(0, TRIBE_TREATY);
		return tail;
	}

	static Map<Skill, Integer> skills(Stop stop, boolean alreadyInside)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.TRIBE_START: return Map.of(Skill.AGILITY, 13, Skill.THIEVING, 13, Skill.MINING, 17);
			case CheckpointId.TRIBE_RUBBLE: return Map.of(Skill.MINING, 17);
			case CheckpointId.TRIBE_BROOCH: return Map.of(Skill.AGILITY, 13);
			case CheckpointId.TRIBE_MISTAG: case CheckpointId.TRIBE_FINISH: return alreadyInside ? Map.of() : Map.of(Skill.AGILITY, 13);
			case CheckpointId.TRIBE_KEY: return Map.of(Skill.THIEVING, 13);
			default: return Map.of();
		}
	}

	static boolean inHamHideout(WorldPoint point)
	{
		return LunarProgress.in(point, 3140, 9600, 3190, 9655);
	}

	static boolean inTunnels(WorldPoint point)
	{
		return LunarProgress.in(point, 3208, 9600, 3327, 9661);
	}
}
