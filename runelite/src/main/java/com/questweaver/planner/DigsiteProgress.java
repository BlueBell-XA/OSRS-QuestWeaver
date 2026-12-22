package com.questweaver.planner;

import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import com.questweaver.planner.LumbridgeTrip.Stop;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class DigsiteProgress
{
	final boolean teaGiven;
	final boolean westRope;
	final boolean eastRope;
	final boolean powderIdentified;
	final boolean liquidIdentified;
	final boolean mixedLiquids;
	final boolean mixedCharcoal;
	private final boolean inspectedBricks;
	private final int stage;
	private final IntPredicate owns;

	DigsiteProgress(Client client, int stage, IntPredicate owns)
	{
		this.stage = stage;
		this.owns = owns;
		teaGiven = client.getVarbitValue(VarbitID.ITDIGSITETEA) != 0;
		westRope = client.getVarbitValue(VarbitID.ITDIGSITEWINCH1) != 0;
		eastRope = client.getVarbitValue(VarbitID.ITDIGSITEWINCH2) != 0;
		inspectedBricks = client.getVarbitValue(VarbitID.ITDIGSITEHINT) != 0;
		powderIdentified = owns.test(ItemID.AMMONIUM_NITRATE);
		liquidIdentified = owns.test(ItemID.NITROGLYCERIN);
		mixedCharcoal = owns.test(ItemID.POSTCHARCOALMIXTURE);
		mixedLiquids = mixedCharcoal || owns.test(ItemID.PRECHARCOALMIXTURE);
	}

	Stop head(Stop defaultHead)
	{
		switch (stage)
		{
			case 1: return owns.test(ItemID.RECOMMENDEDLETTER) ? DG_FIRST_ATTEMPT : DG_LETTER;
			case 5: return owns.test(ItemID.DIGTALISMAN) ? DG_INVITATION : DG_TALISMAN;
			case 6:
				if (owns.test(ItemID.DIGCOMPOUND)) return DG_CLEAR;
				if (mixedLiquids || powderIdentified && liquidIdentified) return DG_MIX;
				if ((powderIdentified || owns.test(ItemID.UNIDENTIFIED_POWDER))
					&& (liquidIdentified || owns.test(ItemID.UNIDENTIFIED_LIQUID))) return DG_ANALYSE;
				if (owns.test(ItemID.DIGCHESTKEY) || powderIdentified || owns.test(ItemID.UNIDENTIFIED_POWDER))
					return DG_REAGENTS;
				return inspectedBricks ? DG_DOUG : DG_WINCH;
			case 8: return owns.test(ItemID.ZAROSSTONETABLET) ? DG_FINISH : DG_TABLET;
			default: return defaultHead;
		}
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		// The examiner allows the quest to begin before the study phase skill checks.
		return stop == DG_STUDY_ONE ? Map.of(Skill.AGILITY, 10, Skill.HERBLORE, 10, Skill.THIEVING, 25) : Map.of();
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (point == null || point.getX() < 3330 || point.getX() > 3395 || point.getY() < 9730 || point.getY() > 9845)
			return point;
		return point.getX() < 3365 && point.getY() >= 9800 ? DG_DOUG.destination : DG_WINCH.destination;
	}
}
