package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.collections.NpcCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class CatQuestProgress
{
	static final List<Integer> JARS = List.of(ItemID.ICS_LITTLE_CANOPIC_JAR_LIVER, ItemID.ICS_LITTLE_CANOPIC_JAR_INTESTINES,
		ItemID.ICS_LITTLE_CANOPIC_JAR_STOMACH, ItemID.ICS_LITTLE_CANOPIC_JAR_LUNGS);
	static final List<Integer> CAT_AMULETS = List.of(ItemID.TWOCATS_AMULETOFCATSPEAK, ItemID.ICS_LITTLE_AMULET_OF_CATSPEAK);
	final boolean follower;
	final boolean haveCat;
	final boolean saltGiven;
	final boolean sapGiven;
	final boolean linenGiven;
	final boolean logsGiven;
	final boolean gatheredSaltWater;
	final boolean tokenGiven;
	final int garden;
	final int fire;
	final int feed;
	final boolean bedMade;
	final boolean haircut;
	private final int littleStage;
	private final int tailStage;
	private final boolean littleComplete;
	private final IntPredicate owns;

	CatQuestProgress(Client client, IntPredicate owns, int littleStage, int tailStage, boolean littleComplete)
	{
		this.owns = owns;
		this.littleStage = littleStage;
		this.tailStage = tailStage;
		this.littleComplete = littleComplete;
		var npc = client.getFollower();
		follower = npc != null && NpcCollections.getCats().contains(npc.getId());
		haveCat = follower || ItemCollections.CATS.getItems().stream().anyMatch(owns::test);
		saltGiven = littleStage == 15 && client.getVarbitValue(VarbitID.ICS_GOTSALT) == 1;
		sapGiven = littleStage == 15 && client.getVarbitValue(VarbitID.ICS_GOTSAP) == 1;
		linenGiven = littleStage == 15 && client.getVarbitValue(VarbitID.ICS_GOTLINEN) == 1;
		logsGiven = littleStage == 15 && client.getVarbitValue(VarbitID.ICS_LITTLE_CARPENTER_MULTI) == 1;
		gatheredSaltWater = littleStage == 15 && owns.test(ItemID.ICS_LITTLE_SALTWATERBUCKET);
		tokenGiven = littleStage == 6 && client.getVarbitValue(VarbitID.ICS_GIVENSPHINXSTATUE) == 1;
		garden = tailStage == 40 ? client.getVarbitValue(VarbitID.TWOCATS_CHORES_TIDYGARDEN) : 0;
		fire = tailStage == 40 ? client.getVarbitValue(VarbitID.TWOCATS_CHORES_WARMHUMAN) : 0;
		feed = tailStage == 40 ? client.getVarbitValue(VarbitID.TWOCATS_CHORES_FEEDHUMAN) : 0;
		bedMade = tailStage == 40 && client.getVarbitValue(VarbitID.TWOCATS_CHORES_TIDYHOUSE) == 1;
		haircut = tailStage == 40 && client.getVarbitValue(VarbitID.TWOCATS_CHORES_TIDYHUMAN) == 8;
	}

	Stop gertrudeStop(int stage)
	{
		return stage == 4 ? owns.test(ItemID.GERTRUDEKITTENS) ? GC_REUNITE : GC_NEST : null;
	}

	List<Stop> littleRoute(List<Stop> route, Stop stageHead, boolean gertrudeComplete)
	{
		// The jar from the first flashback is already carried before the guardian encounter.
		Stop first = littleStage == 15 ? IC_LINEN : stageHead;
		var stops = new ArrayList<Stop>();
		if (gertrudeComplete && !haveCat && littleStage < 24) stops.add(IC_CAT);
		for (Stop stop : route.subList(route.indexOf(first), route.size()))
		{
			if (stop == IC_CAT) continue;
			if (littleStage == 15 && !needsEmbalmingStop(stop)) continue;
			// A Slayer bag avoids the trip to the lake and the suntrap.
			if ((stop == IC_SALTWATER || stop == IC_SUNTRAP)
				&& (owns.test(ItemID.SLAYER_BAG_OF_SALT) || owns.test(ItemID.ICS_LITTLE_PILEOFSALT))) continue;
			stops.add(stop);
		}
		return stops;
	}

	private boolean needsEmbalmingStop(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.IC_LINEN: return !linenGiven && !owns.test(ItemID.ICS_LITTLE_LINEN);
			case CheckpointId.IC_SALTWATER: return !saltGiven && !gatheredSaltWater;
			case CheckpointId.IC_SUNTRAP: return !saltGiven;
			case CheckpointId.IC_EMBALMER: return !saltGiven || !sapGiven || !linenGiven;
			default: return true;
		}
	}

	List<Stop> tailRoute(List<Stop> route, Stop stageHead)
	{
		var stops = new ArrayList<Stop>();
		if (littleComplete && tailStage < 65)
		{
			if (!haveCat) stops.add(TC_CAT);
			if (CAT_AMULETS.stream().noneMatch(owns::test)) stops.add(TC_REPLACE);
			if (tailStage >= 15 && !owns.test(ItemID.TWOCATS_AMULETOFCATSPEAK)) stops.add(TC_REENCHANT);
		}
		Stop first = tailStage == 40 ? TC_GARDEN : stageHead;
		for (Stop stop : route.subList(route.indexOf(first), route.indexOf(TC_FINISH) + 1))
		{
			if (stop == TC_GARDEN && garden >= 4 || stop == TC_CHORES && choresDone()) continue;
			if (stop == TC_WAIT && garden == 8) continue;
			stops.add(stop);
			if (stop == TC_WAIT && waiting()) break;
		}
		return stops;
	}

	boolean waiting()
	{
		return tailStage == 40 && garden >= 4 && garden < 8 && choresDone();
	}

	private boolean choresDone()
	{
		return bedMade && fire == 2 && feed == 4 && haircut;
	}

	static boolean inPyramid(WorldPoint point)
	{
		return point != null && point.getX() >= 3273 && point.getX() <= 3313 && point.getY() >= 9170 && point.getY() <= 9204;
	}
}
