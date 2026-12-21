package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Resolves the current Temple Knight visit from game state before ranking the route. */
final class TempleKnightProgress
{
	private static final List<Map.Entry<Integer, Stop>> CLUES = List.of(
		// The final clue takes priority, matching the guide when a scan changes the active mission.
		Map.entry(VarbitID.WANTED_MISSION4, WANTED_SOLUS),
		Map.entry(VarbitID.WANTED_MISSION2, WANTED_GUILD),
		Map.entry(VarbitID.WANTED_MISSION3, WANTED_MINE),
		Map.entry(VarbitID.WANTED_MISSION5, WANTED_MUSA),
		Map.entry(VarbitID.WANTED_MISSION6, WANTED_DRAYNOR),
		Map.entry(VarbitID.WANTED_MISSION7, WANTED_GOBLIN),
		Map.entry(VarbitID.WANTED_MISSION8, WANTED_ARDOUGNE),
		Map.entry(VarbitID.WANTED_MISSION9, WANTED_TREE),
		Map.entry(VarbitID.WANTED_MISSION10, WANTED_SHRINE),
		Map.entry(VarbitID.WANTED_MISSION11, WANTED_ALI),
		Map.entry(VarbitID.WANTED_MISSION12, WANTED_WIZARDS),
		Map.entry(VarbitID.WANTED_MISSION13, WANTED_BRIMHAVEN),
		Map.entry(VarbitID.WANTED_MISSION14, WANTED_CASTLE_WARS),
		Map.entry(VarbitID.WANTED_MISSION15, WANTED_RELLEKKA),
		Map.entry(VarbitID.WANTED_MISSION16, WANTED_WOOD),
		Map.entry(VarbitID.WANTED_MISSION17, WANTED_TOWER),
		Map.entry(VarbitID.WANTED_MISSION18, WANTED_YANILLE),
		Map.entry(VarbitID.WANTED_MISSION19, WANTED_SWAMP));

	private final int stage;
	private final Stop next;
	private final boolean recoverOrb;

	TempleKnightProgress(Client client, int stage, boolean hasHat, boolean missingOrb)
	{
		this.stage = stage;
		switch (stage)
		{
			case 3: next = client.getVarbitValue(VarbitID.WANTED_JOKE_OPTION) == 1 ? WANTED_TIFFY : WANTED_SQUIRE; break;
			case 4: next = WANTED_TIFFY; break;
			case 5: next = WANTED_AMIK; break;
			case 6: next = WANTED_ASSIGN; break;
			case 7: next = WANTED_ORB; break;
			case 8: next = investigation(client); break;
			case 9: next = CLUES.stream().filter(clue -> client.getVarbitValue(clue.getKey()) == 1)
				.map(Map.Entry::getValue).findFirst().orElse(WANTED_CANIFIS); break;
			case 10: next = hasHat ? WANTED_FINISH : WANTED_HAT; break;
			default: next = WANTED_START;
		}
		recoverOrb = missingOrb && (stage == 8 || stage == 9 || next == WANTED_HAT);
	}

	List<Stop> remaining(List<Stop> route)
	{
		List<Stop> remaining;
		if (stage == 9)
		{
			// Future clue locations are unknown. Replan from the new mission flag after each scan.
			remaining = next == WANTED_SOLUS ? List.of(next, WANTED_FINISH) : List.of(next, WANTED_SOLUS, WANTED_FINISH);
		}
		else if (next == WANTED_HAT) remaining = List.of(next, WANTED_FINISH);
		else remaining = route.subList(route.indexOf(next), route.size());
		if (!recoverOrb) return remaining;

		var recovery = new ArrayList<Stop>();
		recovery.add(WANTED_RECLAIM);
		recovery.addAll(remaining);
		return recovery;
	}

	private static Stop investigation(Client client)
	{
		if (client.getVarbitValue(VarbitID.WANTED_LORD_D_EXPOSITION) == 1) return WANTED_ESSENCE;
		int knight = client.getVarbitValue(VarbitID.WANTED_DAQUARIUS_HINT);
		if (knight == 2) return WANTED_DEBRIEF;
		if (knight == 1) return WANTED_KNIGHT;
		return client.getVarbitValue(VarbitID.WANTED_COMMORB_INTEL) == 1 ? WANTED_DAQUARIUS : WANTED_SAVANT;
	}

	static boolean inTrials(WorldPoint player)
	{
		return within(player, 2438, 4934, 2492, 4987);
	}

	static boolean isInterior(Stop stop, WorldPoint player)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.WANTED_DAQUARIUS: case CheckpointId.WANTED_KNIGHT: case CheckpointId.WANTED_DEBRIEF:
				return within(player, 2814, 9670, 2944, 9854) || within(player, 2944, 9769, 2971, 9803);
			case CheckpointId.WANTED_MINE: return within(player, 3260, 9580, 3345, 9645);
			case CheckpointId.WANTED_SWAMP: return within(player, 3144, 9538, 3260, 9602);
			case CheckpointId.WANTED_SOLUS: return within(player, 2880, 4806, 2938, 4861);
			default: return false;
		}
	}

	private static boolean within(WorldPoint player, int west, int south, int east, int north)
	{
		return player != null && player.getPlane() == 0 && player.getX() >= west && player.getX() <= east
			&& player.getY() >= south && player.getY() <= north;
	}
}
