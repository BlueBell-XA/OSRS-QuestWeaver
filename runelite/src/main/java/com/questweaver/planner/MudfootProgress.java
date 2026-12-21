package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class MudfootProgress
{
	private final int stage;
	private final int follower;

	MudfootProgress(Client client, int stage)
	{
		this.stage = stage;
		// The upper half of the follower varplayer is the NPC ID used by the guide.
		follower = client.getVarpValue(VarPlayerID.FOLLOWER_NPC) >>> 16;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage <= 2) stops.add(MBA_START);
		if (stage <= 4 || stage == 6 && follower != NpcID.MBA_MUDFOOT_FOLLOWER) stops.add(MBA_MUDFOOT);
		if (stage <= 6) stops.add(MBA_CONFRONT);
		if (stage <= 8) stops.add(MBA_HARLAN);
		if (stage <= 12) stops.add(MBA_RANGER);
		if (stage <= 14) stops.add(MBA_RANGER_REPORT);
		if (stage <= 16 && (stage < 16 || follower != NpcID.MBA_MUDFOOT_FOLLOWER_SPEAR)) stops.add(MBA_WINDMILL);
		if (stage <= 18) stops.add(MBA_MAGE);
		if (stage <= 20) stops.add(MBA_MAGE_REPORT);
		if (stage <= 22 && (stage < 22 || follower != NpcID.MBA_MUDFOOT_FOLLOWER_SPEAR)) stops.add(MBA_HIDEOUT);
		if (stage <= 24) stops.add(MBA_WARRIOR);
		if (stage <= 26) stops.add(MBA_WARRIOR_REPORT);
		if (stage <= 28 && (stage < 28 || follower != NpcID.MBA_MUDFOOT_FOLLOWER_SPEAR)) stops.add(MBA_GRAVEYARD);
		stops.add(MBA_FINISH);
		return stops;
	}
}
