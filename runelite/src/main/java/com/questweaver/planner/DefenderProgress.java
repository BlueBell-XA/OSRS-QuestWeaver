package com.questweaver.planner;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** Evidence for the sequential trail, reusable mist bottles and partially completed palace investigation. */
final class DefenderProgress
{
	static final WorldPoint INN = new WorldPoint(3283, 3501, 0);
	static final WorldPoint TRAPDOOR = new WorldPoint(3343, 3515, 0);
	static final WorldPoint CAMDOZAAL_ENTRANCE = new WorldPoint(3000, 3494, 0);
	static final WorldPoint ROVIN = new WorldPoint(3205, 3498, 2);
	static final WorldPoint LIBRARY = new WorldPoint(3211, 3493, 0);
	static final int BOTTLES_PER_GATE = 3;

	final boolean following;
	final boolean inBase;
	final boolean inForge;
	final boolean inInvasion;
	final boolean lostShield;
	final boolean hasDeposit;
	final boolean hasCore;
	final boolean hasImbued;
	final boolean hasList;
	final boolean readCensus;
	final boolean forgeScene;
	final int full;
	final int empty;
	final int mining;
	final List<Stop> remainingTrail;
	final List<Stop> remainingInterviews;

	DefenderProgress(Client client, WorldPoint player, TripSupplies.Snapshot items, IntPredicate owns, int stage)
	{
		int follower = client.getVarpValue(VarPlayerID.FOLLOWER_NPC) >> 16;
		following = follower == NpcID.ELIAS_WHITE_VIS || follower == NpcID.ELIAS_WHITE_CUTSCENE || follower == NpcID.DOV_ELIAS_WHITE_FOLLOWER;
		inBase = inBase(player);
		inForge = inForge(player);
		inInvasion = inInvasion(player);
		forgeScene = stage >= 34 && stage <= 38 && client.getVarbitValue(VarbitID.CUTSCENE_STATUS) == 1;
		boolean knownStores = items != null && (items.bank.isPresent() || !items.bankAccess);
		lostShield = stage >= 40 && stage < 50 && knownStores && !owns.test(ItemID.DOV_SHIELD_OF_ARRAV);
		hasDeposit = owns.test(ItemID.CAMDOZAAL_BARRONITE_DEPOSIT);
		hasCore = owns.test(ItemID.CAMDOZAAL_GOLEM_CORE_CHAOS);
		hasImbued = owns.test(ItemID.DOV_IMBUED_BARRONITE);
		hasList = owns.test(ItemID.DOV_NAME_LIST);
		readCensus = client.getVarbitValue(VarbitID.DOV_READ_CENSUS) != 0;
		full = items == null ? 0 : Math.min(BOTTLES_PER_GATE,
			items.carried(ItemID.DOV_MIST_BOTTLE_FULL) + items.banked(ItemID.DOV_MIST_BOTTLE_FULL));
		empty = items == null ? 0 : Math.min(BOTTLES_PER_GATE - full,
			items.carried(ItemID.DOV_MIST_BOTTLE_EMPTY) + items.banked(ItemID.DOV_MIST_BOTTLE_EMPTY));
		mining = client.getBoostedSkillLevel(Skill.MINING);
		remainingTrail = outstanding(client, ObservedSteps.TRAIL, ObservedSteps.TRAIL_FLAGS);
		remainingInterviews = outstanding(client, ObservedSteps.INTERVIEWS, ObservedSteps.INTERVIEW_FLAGS);
	}

	// Checkpoint definitions use the coordinates above before the Stop enum has finished initialising.
	private static final class ObservedSteps
	{
		private static final List<Stop> TRAIL = List.of(DOV_PLANT, DOV_ROCK, DOV_SOUTH_PLANT, DOV_KEY, DOV_BUSH, DOV_NORTH_BUSH);
		private static final int[] TRAIL_FLAGS = {VarbitID.DOV_HUNTING_TRAIL_1, VarbitID.DOV_HUNTING_TRAIL_2,
			VarbitID.DOV_HUNTING_TRAIL_3, VarbitID.DOV_HUNTING_TRAIL_4, VarbitID.DOV_HUNTING_TRAIL_5, VarbitID.DOV_HUNTING_TRAIL_6};
		private static final List<Stop> INTERVIEWS = List.of(DOV_ROALD, DOV_AEONISIG, DOV_PRYSIN, DOV_ROMEO, DOV_HORVIK, DOV_HALEN);
		private static final int[] INTERVIEW_FLAGS = {VarbitID.DOV_SHIELD_ROALD, VarbitID.DOV_SHIELD_AEONISIG, VarbitID.DOV_SHIELD_PRYSIN,
			VarbitID.DOV_SHIELD_ROMEO, VarbitID.DOV_SHIELD_HORVIK, VarbitID.DOV_SHIELD_HAIG};
	}

	private static List<Stop> outstanding(Client client, List<Stop> stops, int[] flags)
	{
		var remaining = new ArrayList<Stop>();
		for (int i = 0; i < flags.length; i++)
			if (client.getVarbitValue(flags[i]) == 0) remaining.add(stops.get(i));
		return List.copyOf(remaining);
	}

	static boolean inBase(WorldPoint point)
	{
		return point != null && point.getRegionID() == 14151;
	}

	static boolean inForge(WorldPoint point)
	{
		return LunarProgress.in(point, 2897, 5757, 3047, 5869);
	}

	static boolean inInvasion(WorldPoint point)
	{
		return LunarProgress.in(point, 3899, 4890, 3970, 4991);
	}
}
