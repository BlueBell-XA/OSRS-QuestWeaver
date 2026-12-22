package com.questweaver.planner;

import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import com.questhelper.collections.ItemCollections;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Observed repairs, supplies and quest phases that change the Myreque route. */
final class MyrequeProgress
{
	private final int searchStage;
	private final int aidStage;
	private final int furnaceState;
	private final boolean mould;
	private final boolean rod;
	private final boolean enchanted;
	private final boolean finishedRod;
	final int bridgeSections;
	final int crateAxes;
	final int crateFood;
	final int crateTinderboxes;
	final boolean crateMackerel;
	final boolean boardsRemoved;
	final boolean burghBankOpen;
	final boolean followerOut;

	MyrequeProgress(Client client, int searchStage, int aidStage, IntPredicate owns)
	{
		this.searchStage = searchStage;
		this.aidStage = aidStage;
		bridgeSections = 3 - client.getVarbitValue(VarbitID.BRIDGERUNG1)
			- client.getVarbitValue(VarbitID.BRIDGERUNG2) - client.getVarbitValue(VarbitID.BRIDGERUNG3);
		furnaceState = client.getVarbitValue(VarbitID.BURGH_FURNACE_FIX);
		crateAxes = Math.max(0, 10 - client.getVarbitValue(VarbitID.BURGH_AXES_CRATE));
		crateFood = Math.max(0, 10 - client.getVarbitValue(VarbitID.BURGH_FOOD_CRATE));
		crateTinderboxes = Math.max(0, 3 - client.getVarbitValue(VarbitID.BURGH_TINDERBOX_CRATE));
		crateMackerel = client.getVarbitValue(VarbitID.BURGH_FOOD_TYPE) == 1;
		boardsRemoved = client.getVarbitValue(VarbitID.IVANDIS_TOMB_BOARDS) == 1;
		burghBankOpen = client.getVarbitValue(VarbitID.BURGH_BANK_TELLER) == 1;
		followerOut = aidStage >= 230 && aidStage < 315 && client.getFollower() != null;
		mould = owns.test(ItemID.BURGH_ROD_CLAY);
		rod = owns.test(ItemID.BURGH_ROD_COMMAND1);
		enchanted = owns.test(ItemID.BURGH_ROD_COMMAND2);
		finishedRod = ItemCollections.ROD_OF_IVANDIS.getItems().stream().anyMatch(owns::test);
	}

	Stop next(QuestHelperQuest quest, WorldPoint player)
	{
		if (quest == QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE)
		{
			// Quest stage can stay at 25 through both the bridge repairs and Curpile’s questions.
			if (searchStage >= 25 && searchStage < 55)
				return bridgeSections > 0 && !within(player, 3480, 3431, 3513, 3464) ? SEARCH_BRIDGE : SEARCH_CURPILE;
			return null;
		}
		if (aidStage >= 205 && aidStage < 230)
		{
			if (furnaceState >= 3) return AID_SHOP_FIGHT;
			if (furnaceState == 2) return AID_LIGHT;
			return aidStage == 205 ? AID_FURNACE : aidStage < 220 ? AID_COAL : AID_LIGHT;
		}
		if (aidStage >= 375 && aidStage < 420)
		{
			if (finishedRod) return AID_FINISH;
			if (enchanted) return AID_WELL;
			if (rod) return AID_ENCHANT;
			// A lost intermediate can be recreated from the latest item still available.
			return mould ? AID_CAST_ROD : AID_MOULD;
		}
		return null;
	}

	static boolean interior(Stop stop, WorldPoint point)
	{
		if (point == null) return false;
		switch (stop.ordinal())
		{
			case CheckpointId.SEARCH_BRIDGE: case CheckpointId.SEARCH_CURPILE:
				return within(point, 3480, 3373, 3530, 3464);
			case CheckpointId.SEARCH_INTRO: case CheckpointId.SEARCH_CREW: case CheckpointId.SEARCH_WEAPONS: case CheckpointId.SEARCH_FIGHT: case CheckpointId.SEARCH_EXIT:
			case CheckpointId.SEARCH_WALL: case CheckpointId.AID_START: case CheckpointId.AID_HIDEOUT: case CheckpointId.AID_POLMAFI:
				return inHideout(point);
			case CheckpointId.AID_IVAN:
				return inHideout(point) || within(point, 2845, 4550, 2872, 4575)
					|| within(point, 2824, 4576, 2847, 4599);
			case CheckpointId.AID_RUBBLE: case CheckpointId.AID_FINISH: return inBasement(point);
			case CheckpointId.AID_DREZEL: case CheckpointId.AID_LIBRARY: case CheckpointId.AID_WELL:
				return within(point, 3402, 9880, 3443, 9907) || within(point, 3351, 9899, 3362, 9905);
			case CheckpointId.AID_MOULD: return inHideout(point) || within(point, 3490, 9858, 3517, 9882);
			default: return false;
		}
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inHideout(point) || within(point, 3490, 9858, 3517, 9882))
			return new WorldPoint(3495, 3464, 0);
		if (inBasement(point)) return AID_RUBBLE.destination;
		return point;
	}

	private static boolean inHideout(WorldPoint point)
	{
		return within(point, 3450, 9792, 3504, 9847) || within(point, 3502, 9829, 3515, 9846);
	}

	private static boolean inBasement(WorldPoint point)
	{
		return within(point, 3489, 9622, 3500, 9632);
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
