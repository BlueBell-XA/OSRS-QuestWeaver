package com.questweaver.planner;

import com.questhelper.helpers.quests.murdermystery.MurderMystery.Evidence;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.function.IntPredicate;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Resolves travel checkpoints whose intermediate work shares a single quest stage. */
final class CamelotProgress
{
	private CamelotProgress() {}

	static Stop next(QuestHelperQuest quest, int stage, WorldPoint player, IntPredicate owns, int whistles,
		Evidence evidence)
	{
		switch (quest)
		{
			case MERLINS_CRYSTAL:
				if (stage != 4) return null;
				if (!owns.test(ItemID.BAT_BONES)) return MC_BONES;
				if (!owns.test(ItemID.UNLIT_BLACK_CANDLE) && !owns.test(ItemID.LIT_BLACK_CANDLE)) return MC_CANDLE;
				if (!owns.test(ItemID.EXCALIBUR)) return atJeweller(player) ? MC_BREAD : MC_LADY;
				// The guide tracks the inscription dialogue and may already be ready for the ritual.
				return atRitual(player) ? MC_RITUAL : MC_WORDS;
			case HOLY_GRAIL:
				if (stage == 3) return RegionalRoute.entranaIsland(player) ? HG_HIGH_PRIEST : HG_PRIEST;
				if (stage == 4 || stage == 7)
				{
					if (beyondTitan(player) || owns.test(ItemID.GRAIL_BELL)) return HG_FISHER;
					if (whistles >= 2 || inFirstRealm(player)) return HG_TITAN;
					return owns.test(ItemID.HOLY_TABLE_NAPKIN) ? HG_WHISTLES : HG_NAPKIN;
				}
				if (stage == 8) return owns.test(ItemID.MAGIC_GOLDEN_FEATHER) ? HG_PERCIVAL : HG_FEATHER;
				if (stage == 9) return owns.test(ItemID.HOLY_GRAIL) ? HG_FINISH : HG_GRAIL;
				return null;
			case MURDER_MYSTERY:
				if (stage != 1) return null;
				if (evidence == Evidence.SUSPECT_CHECKED || evidence == Evidence.POISON_CONFIRMED) return MM_SUSPECT;
				return evidence == Evidence.POISON_LEAD || owns.test(ItemID.MURDERFINGERPRINT) ? MM_POISON : MM_PRINTS;
			case KINGS_RANSOM:
				// The keep progress survives a teleport. Return through the statue before resuming it.
				return stage >= 45 && stage < 70 && !inKeep(player) ? KR_STATUE : null;
			default:
				return null;
		}
	}

	static boolean atJeweller(WorldPoint point)
	{
		return within(point, 3013, 3243, 3020, 3251);
	}

	private static boolean atRitual(WorldPoint point)
	{
		return within(point, 2777, 3512, 2783, 3517);
	}

	private static boolean beyondTitan(WorldPoint point)
	{
		return within(point, 2752, 4671, 2790, 4734) || within(point, 2791, 4688, 2808, 4707)
			|| within(point, 2791, 4708, 2798, 4710);
	}

	static boolean inFirstRealm(WorldPoint point)
	{
		return beyondTitan(point) || within(point, 2790, 4670, 2815, 4735);
	}

	static boolean inRestoredRealm(WorldPoint point)
	{
		return within(point, 2625, 4672, 2683, 4733);
	}

	static boolean inKeep(WorldPoint point)
	{
		return within(point, 1897, 4265, 1913, 4288) || within(point, 1688, 4248, 1704, 4266);
	}

	static boolean inCourt(WorldPoint point)
	{
		return within(point, 1807, 4263, 1830, 4284);
	}

	static boolean inFortress(WorldPoint point)
	{
		return within(point, 3007, 3504, 3032, 3519) || inFortressBasement(point);
	}

	static boolean inFortressBasement(WorldPoint point)
	{
		return within(point, 1862, 4229, 1873, 4264);
	}

	static boolean inManor(WorldPoint point)
	{
		return within(point, 2729, 3572, 2749, 3584);
	}

	static boolean inLeFaye(WorldPoint point)
	{
		return within(point, 2764, 3395, 2781, 3410);
	}

	static WorldPoint surfaceAnchor(WorldPoint point)
	{
		if (inFirstRealm(point) || inRestoredRealm(point)) return HG_TITAN.destination;
		if (inKeep(point)) return KR_STATUE.destination;
		if (inCourt(point)) return KR_TRIAL.destination;
		if (inFortressBasement(point)) return BK_LISTEN.destination;
		return point;
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
