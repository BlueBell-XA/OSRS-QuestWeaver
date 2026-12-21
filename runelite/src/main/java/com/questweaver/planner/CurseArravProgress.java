package com.questweaver.planner;

import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Independent tomb locks, jar contents and heist positions observed by the planner. */
final class CurseArravProgress
{
	static final WorldPoint OASIS = new WorldPoint(3505, 3037, 0);
	static final WorldPoint MASTABA = new WorldPoint(3486, 3023, 0);
	static final WorldPoint TROLLHEIM = new WorldPoint(2821, 3744, 0);
	static final WorldPoint BASE = new WorldPoint(3343, 3515, 0);
	final int stage;
	final int northLever;
	final int southLever;
	final boolean northKey;
	final boolean southKey;
	final boolean puzzleDisabled;
	final boolean oil;
	final boolean berries;
	final boolean jar;
	final boolean plan;
	final boolean key;
	final boolean code;
	final boolean strips;
	final boolean knownStores;
	final boolean inTomb;
	final boolean inBasement;
	final boolean inTunnels;
	final boolean inFort;
	final boolean inBase;
	final boolean inSewer;
	final boolean inStorage;
	final boolean pastFireTraps;
	final boolean arena;
	final boolean canMakeGrapple;
	final boolean canHuntGrapple;
	final boolean ownsGrapple;

	CurseArravProgress(Client client, WorldPoint point, TripSupplies.Snapshot items, IntPredicate owns, int stage)
	{
		this.stage = stage;
		northLever = client.getVarbitValue(VarbitID.COA_MASTABA_LEVER_1);
		southLever = client.getVarbitValue(VarbitID.COA_MASTABA_LEVER_2);
		northKey = owns.test(ItemID.COA_MASTABA_KEY_1);
		southKey = owns.test(ItemID.COA_MASTABA_KEY_2);
		puzzleDisabled = client.getVarbitValue(VarbitID.COA_FLOOR_PUZZLE_DISABLED) == 1;
		oil = owns.test(ItemID.COA_CANOPIC_JAR_OIL);
		berries = owns.test(ItemID.COA_CANOPIC_JAR_OIL_BERRIES);
		jar = owns.test(ItemID.COA_CANOPIC_JAR_COMPLETE);
		plan = owns.test(ItemID.COA_BASE_PLANS);
		key = owns.test(ItemID.COA_BASE_KEY);
		code = owns.test(ItemID.COA_CODE_KEY);
		strips = owns.test(ItemID.COA_DECODER_STRIPS);
		knownStores = items != null && (items.bank.isPresent() || !items.bankAccess);
		inBasement = inBasement(point);
		inTomb = inBasement || LunarProgress.in(point, 3842, 4547, 3900, 4603);
		inTunnels = inTunnels(point);
		inFort = inFort(point);
		inSewer = inRegion(point, 14919);
		inBase = inBase(point);
		inStorage = LunarProgress.in(point, 3605, 4563, 3614, 4571);
		pastFireTraps = LunarProgress.in(point, 3621, 4578, 3645, 4589);
		arena = pastFireTraps || LunarProgress.in(point, 3613, 4579, 3625, 4587);
		canMakeGrapple = client.getBoostedSkillLevel(Skill.SMITHING) >= 59
			&& client.getBoostedSkillLevel(Skill.FLETCHING) >= 59;
		canHuntGrapple = client.getRealSkillLevel(Skill.FIREMAKING) >= 35;
		ownsGrapple = owns.test(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE);
	}

	static boolean inBasement(WorldPoint point)
	{
		return LunarProgress.in(point, 3719, 4674, 3770, 4732) || LunarProgress.in(point, 3845, 4674, 3900, 4732);
	}

	static boolean inTunnels(WorldPoint point)
	{
		return inRegion(point, 11167) || inRegion(point, 11168) || inRegion(point, 11068);
	}

	static boolean inFort(WorldPoint point)
	{
		return LunarProgress.in(point, 2848, 3865, 2863, 3873);
	}

	static boolean inBase(WorldPoint point)
	{
		return inRegion(point, 14919) || LunarProgress.in(point, 3523, 4538, 3645, 4615);
	}

	static boolean interior(WorldPoint point)
	{
		return inBasement(point) || LunarProgress.in(point, 3842, 4547, 3900, 4603)
			|| inTunnels(point) || inFort(point) || inBase(point);
	}

	private static boolean inRegion(WorldPoint point, int region)
	{
		return point != null && point.getRegionID() == region;
	}
}
