package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Resume from the script's current illusion scene and each separately recorded asylum action. */
final class RagThirdProgress
{
	static final Map<Stop, Integer> LAMPS = Map.of(RAG3_PRAYER, ItemID.RAG3_PRAYER_LAMP, RAG3_SLAYER, ItemID.RAG3_SLAYER_LAMP);
	static final int LAMP_XP = 10000;
	private static final int COW_BONE_FLAG = 11;
	private final int firstBone;
	private final int illusion;
	final boolean inAsylum;
	private final boolean hasKey;
	private final boolean hasEarProtection;
	private final boolean bansheeKilled;
	private final boolean codeOpen;
	private final boolean firstStone;
	private final boolean secondStone;
	private final boolean thirdStone;
	private final boolean fourthStone;

	RagThirdProgress(Client client, IntUnaryOperator carried)
	{
		firstBone = client.getVarbitValue(VarbitID.RAG3_FIRST_BONE);
		illusion = client.getVarbitValue(VarbitID.RAG_QUEST_3_IN_ILLUSION);
		inAsylum = client.getVarbitValue(VarbitID.RAG_QUEST_3_IN_ASYLUM) == 1;
		hasKey = carried.applyAsInt(ItemID.RAG3_KEY) > 0;
		hasEarProtection = ItemCollections.EAR_PROTECTION.getItems().stream().anyMatch(id -> carried.applyAsInt(id) > 0);
		bansheeKilled = client.getVarbitValue(VarbitID.RAG3_BANSHEE_KILLED) == 1;
		codeOpen = client.getVarbitValue(VarbitID.RAG3_ASYLUM_GATE_CODE) == 1;
		firstStone = client.getVarbitValue(VarbitID.RAG_QUEST_3_GATESTONE_1) == 1;
		secondStone = client.getVarbitValue(VarbitID.RAG_QUEST_3_GATESTONE_2) == 1;
		thirdStone = client.getVarbitValue(VarbitID.RAG_QUEST_3_GATESTONE_3) == 1;
		fourthStone = client.getVarbitValue(VarbitID.RAG_QUEST_3_GATESTONE_4) == 1;
	}

	List<Stop> remaining(int stage)
	{
		var route = new ArrayList<Stop>();
		if (stage < 2) route.add(RAG3_START);
		if (stage < 6)
		{
			if (firstBone != COW_BONE_FLAG) route.add(RAG3_COW);
			if (firstBone == 0 || firstBone == COW_BONE_FLAG) route.add(RAG3_CHICKEN);
		}
		if (stage < 8) route.add(RAG3_RETURN);
		if (stage < 18) route.add(stage < 8 ? RAG3_ILLUSION : scene());
		if (stage < 20) route.add(RAG3_PIT);
		if (stage >= 20 && stage < 28 && !inAsylum) route.add(RAG3_REENTER);
		if (stage < 22) route.add(RAG3_CREATURE);
		if (stage < 24)
		{
			if (!firstStone) route.add(RAG3_STONE1);
			if (!hasKey || !secondStone && !bansheeKilled && !hasEarProtection) route.add(RAG3_DESK);
			if (!secondStone)
			{
				if (!bansheeKilled) route.add(RAG3_BANSHEE);
				route.add(RAG3_STONE2);
			}
			if (!thirdStone)
			{
				if (!codeOpen) route.add(RAG3_LOCK);
				route.add(RAG3_STONE3);
			}
			if (!fourthStone) route.add(RAG3_STONE4);
		}
		if (stage < 26) route.add(RAG3_DESCEND);
		if (stage < 28) route.add(RAG3_BOSS);
		route.add(RAG3_FINISH);
		return route;
	}

	private Stop scene()
	{
		switch (illusion)
		{
			case 1: return RAG3_DEATH;
			case 2: return RAG3_ROMEO;
			case 3: return RAG3_TUTORIAL;
			case 4: return RAG3_CAMDOZAAL;
			case 5: return RAG3_WIZARDS;
			case 6: return RAG3_TOLNA;
			default: return RAG3_ILLUSION;
		}
	}

	static Skill lampSkill(Stop stop)
	{
		return stop == RAG3_PRAYER ? Skill.PRAYER : Skill.SLAYER;
	}

	static boolean inAsylum(WorldPoint point)
	{
		if (point == null || point.getPlane() != 0) return false;
		int region = point.getRegionID();
		// The asylum and boss room occupy adjacent map regions.
		return region == RAG3_CREATURE.destination.getRegionID() || region == RAG3_BOSS.destination.getRegionID();
	}

	static boolean illusionStop(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.RAG3_ILLUSION: case CheckpointId.RAG3_DEATH: case CheckpointId.RAG3_ROMEO: case CheckpointId.RAG3_TUTORIAL: case CheckpointId.RAG3_CAMDOZAAL:
			case CheckpointId.RAG3_WIZARDS: case CheckpointId.RAG3_TOLNA: case CheckpointId.RAG3_PIT: return true;
			default: return false;
		}
	}
}
