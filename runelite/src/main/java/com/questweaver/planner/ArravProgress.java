package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class ArravProgress
{
	static final QuestHelperQuest QUEST = QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG;
	private final int phoenix;
	private final int blackArm;
	private final boolean charlieMet;
	private final boolean shieldGiven;

	ArravProgress(Client client)
	{
		phoenix = client.getVarpValue(VarPlayerID.PHOENIXGANG);
		blackArm = client.getVarpValue(VarPlayerID.BLACKARMGANG);
		charlieMet = client.getVarbitValue(VarbitID.SOA_CHARLIE_MET) == 1;
		shieldGiven = client.getVarbitValue(VarbitID.SOA_SHIELD_GIVEN) == 1;
	}

	QuestHelperQuest guide()
	{
		return blackArm() ? QuestHelperQuest.SHIELD_OF_ARRAV_BLACK_ARM_GANG : QUEST;
	}

	private boolean blackArm()
	{
		// Speaking to Charlie can start that branch before Katrine offers the crossbow task.
		return blackArm >= 3 || phoenix < 9 && blackArm >= 2 || phoenix < 8 && charlieMet;
	}

	List<Stop> remaining(IntPredicate owns, int crossbows)
	{
		if (owns.test(ItemID.ARRAVCERTIFICATE)) return List.of(ARRAV_FINISH);
		if (owns.test(ItemID.ARRAVCERTIFICATE_LFT) && owns.test(ItemID.ARRAVCERTIFICATE_RHT))
			return List.of(ARRAV_COMBINE, ARRAV_FINISH);
		if (owns.test(blackArm() ? ItemID.ARRAVCERTIFICATE_RHT : ItemID.ARRAVCERTIFICATE_LFT))
			return List.of(ARRAV_TRADE, ARRAV_COMBINE, ARRAV_FINISH);
		if (shieldGiven || owns.test(ItemID.ARRAVSHIELD1) || owns.test(ItemID.ARRAVSHIELD2))
			return List.of(ARRAV_CURATOR, ARRAV_TRADE, ARRAV_COMBINE, ARRAV_FINISH);

		var stops = new ArrayList<Stop>();
		if (phoenix < 3 && blackArm < 1) stops.add(ARRAV_START);
		if (blackArm())
		{
			if (blackArm < 2)
			{
				if (!charlieMet) stops.add(ARRAV_CHARLIE);
				stops.add(ARRAV_KATRINE);
			}
			if (blackArm <= 2)
			{
				if (crossbows < 2) stops.add(ARRAV_STOREROOM);
				stops.add(ARRAV_CROSSBOWS);
			}
			stops.add(ARRAV_BLACK_SHIELD);
		}
		else
		{
			if (phoenix < 4) stops.add(ARRAV_BARAEK);
			if (phoenix < 8) stops.add(ARRAV_STRAVEN);
			if (phoenix <= 8)
			{
				if (!owns.test(ItemID.INTELLIGENCE_REPORT)) stops.add(ARRAV_REPORT);
				stops.add(ARRAV_JOIN);
			}
			stops.add(ARRAV_PHOENIX_SHIELD);
		}
		stops.addAll(List.of(ARRAV_CURATOR, ARRAV_TRADE, ARRAV_COMBINE, ARRAV_FINISH));
		return stops;
	}

	static boolean inPhoenixBase(WorldPoint point)
	{
		return point != null && point.getX() >= 3232 && point.getX() <= 3254 && point.getY() >= 9761 && point.getY() <= 9786;
	}
}
