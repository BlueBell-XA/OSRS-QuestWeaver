package com.questweaver.planner;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

import com.questhelper.helpers.quests.belowicemountain.BelowIceMountain.Recruit;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

/** Observed branch progress and the two guardian approaches. */
final class BelowIceProgress
{
	static final WorldPoint ENTRANCE = new WorldPoint(3000, 3494, 0);
	static final List<Integer> DRINKS = List.of(ItemID.BEER, ItemID.ASGARNIAN_ALE, ItemID.DWARVEN_STOUT, ItemID.WIZARDS_MIND_BOMB);

	final int stage;
	final int mining;
	final boolean chamber;
	final boolean cutscene;
	private final int checkal;
	private final int marley;
	private final int burntof;
	private final boolean hasSandwich;

	BelowIceProgress(Client client, int stage, boolean hasSandwich)
	{
		this.stage = stage;
		this.hasSandwich = hasSandwich;
		checkal = client.getVarbitValue(VarbitID.BIM_CHECKAL);
		marley = client.getVarbitValue(VarbitID.BIM_MARLEY);
		burntof = client.getVarbitValue(VarbitID.BIM_BURNTOF);
		mining = client.getBoostedSkillLevel(Skill.MINING);
		cutscene = client.getVarbitValue(VarbitID.CUTSCENE_STATUS) == 1;
		chamber = stage >= 30 && (cutscene || guardianVisible(client));
	}

	List<List<Stop>> recruitment()
	{
		return List.of(
			checkal == 40 ? List.of() : checkal >= 15 ? List.of(BIM_FLEX)
				: checkal >= 5 ? List.of(BIM_ATLAS, BIM_FLEX) : List.of(BIM_CHECKAL, BIM_ATLAS, BIM_FLEX),
			marleySteps(),
			burntof == 40 ? List.of() : burntof >= 10 ? List.of(BIM_RPS)
				: burntof == 5 ? List.of(BIM_BEER, BIM_RPS) : List.of(BIM_BURNTOF, BIM_BEER, BIM_RPS));
	}

	private List<Stop> marleySteps()
	{
		if (marley == 40) return List.of();
		if (marley == 35) return List.of(BIM_MARLEY_CONFIRM);
		// A banked sandwich still needs a withdrawal, but removes only the preparation step.
		if (marley == 0) return hasSandwich ? List.of(BIM_MARLEY, BIM_RECIPE, BIM_FEED, BIM_MARLEY_CONFIRM)
			: List.of(BIM_MARLEY, BIM_RECIPE, BIM_MAKE, BIM_FEED, BIM_MARLEY_CONFIRM);
		if (marley == 5) return hasSandwich ? List.of(BIM_RECIPE, BIM_FEED, BIM_MARLEY_CONFIRM)
			: List.of(BIM_RECIPE, BIM_MAKE, BIM_FEED, BIM_MARLEY_CONFIRM);
		return hasSandwich ? List.of(BIM_FEED, BIM_MARLEY_CONFIRM) : List.of(BIM_MAKE, BIM_FEED, BIM_MARLEY_CONFIRM);
	}

	List<Stop> finale()
	{
		if (stage >= 40) return List.of(BIM_FINISH);
		if (stage >= 30) return chamber ? List.of(BIM_GUARDIAN, BIM_FINISH) : List.of(BIM_REENTER, BIM_GUARDIAN, BIM_FINISH);
		return List.of(BIM_ENTER, BIM_GUARDIAN, BIM_FINISH);
	}

	static Recruit recruit(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.BIM_CHECKAL: case CheckpointId.BIM_ATLAS: case CheckpointId.BIM_FLEX: return Recruit.CHECKAL;
			case CheckpointId.BIM_MARLEY: case CheckpointId.BIM_RECIPE: case CheckpointId.BIM_MAKE: case CheckpointId.BIM_FEED: case CheckpointId.BIM_MARLEY_CONFIRM: return Recruit.MARLEY;
			case CheckpointId.BIM_BURNTOF: case CheckpointId.BIM_BEER: case CheckpointId.BIM_RPS: return Recruit.BURNTOF;
			default: return null;
		}
	}

	private static boolean guardianVisible(Client client)
	{
		var player = client.getLocalPlayer();
		var world = player == null ? client.getTopLevelWorldView() : player.getWorldView();
		if (world == null || world.npcs() == null) return false;
		for (var npc : world.npcs())
			if (npc.getId() == NpcID.BIM_GOLEM_BOSS || npc.getId() == NpcID.BIM_GOLEM_GUARDIAN_CUTSCENE) return true;
		return false;
	}
}
