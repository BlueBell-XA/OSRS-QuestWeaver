package com.questweaver.planner;

import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Surface approaches to the one-hub eagle network. The player uses a carried rope on the selected eagle. */
@lombok.EqualsAndHashCode
final class EagleTravel
{
	static final EagleTravel NONE = new EagleTravel(false, false, false, false);

	enum Outpost
	{
		POLAR("polar", new WorldPoint(2752, 3794, 0)),
		JUNGLE("jungle", new WorldPoint(2514, 2895, 0)),
		DESERT("desert", new WorldPoint(3405, 3158, 0));

		final String name;
		final WorldPoint approach;

		Outpost(String name, WorldPoint approach)
		{
			this.name = name;
			this.approach = approach;
		}
	}

	private final boolean rope, polar, jungle, desert;

	private EagleTravel(boolean rope, boolean polar, boolean jungle, boolean desert)
	{
		this.rope = rope;
		this.polar = polar;
		this.jungle = jungle;
		this.desert = desert;
	}

	static EagleTravel observe(Client client, TripSupplies.Snapshot items, boolean finished)
	{
		if (!finished || items == null || items.carried(ItemID.ROPE) == 0) return NONE;
		return new EagleTravel(true, client.getRealSkillLevel(Skill.AGILITY) >= 35,
			client.getVarbitValue(VarbitID.EAGLEPEAK_UNBLOCKED_JUNGLE) > 0,
			client.getVarbitValue(VarbitID.EAGLEPEAK_UNBLOCKED_DESERT) > 0);
	}

	TravelLeg best(WorldPoint from, WorldPoint to, boolean immediate)
	{
		if (!rope || !immediate || from == null || to == null) return null;
		var entrance = EaglesPeakProgress.ENTRANCE;
		boolean insideHub = EaglesPeakProgress.chamber(from) == EaglesPeakProgress.Chamber.MAIN;
		var source = insideHub ? entrance : from;
		if (source.getPlane() != 0 || to.getPlane() != 0) return null;
		int bestCost = source.distanceTo2D(to) - 40;
		TravelLeg best = null;
		for (Outpost outpost : Outpost.values())
		{
			if (outpost == Outpost.POLAR && !polar || outpost == Outpost.DESERT && !desert) continue;
			TravelLeg leg;
			if (source.distanceTo2D(entrance) <= 145 && to.distanceTo2D(outpost.approach) <= 145)
			{
				var name = "Fly on the " + outpost.name + " eagle";
				leg = new TravelLeg(entrance, outpost.approach, "Eagles' Peak cavern",
					"Enter Eagles' Peak, go through the eagle door and use your rope on the " + outpost.name + " eagle.",
					name, 100);
			}
			else if (!insideHub && source.distanceTo2D(outpost.approach) <= 145 && to.distanceTo2D(entrance) <= 145
				&& (outpost != Outpost.JUNGLE || jungle))
			{
				leg = new TravelLeg(outpost.approach, entrance, outpost.name + " eagle eyrie",
					"Enter the eyrie and use your rope on the eagle to travel to Eagles' Peak. Leave via the rocky outcrop.",
					"Fly to Eagles' Peak", 100);
			}
			else continue;
			int cost = leg.cost(source, to);
			if (cost >= bestCost) continue;
			best = insideHub ? new TravelLeg(EaglesPeakProgress.EYRIE, leg.arrival, leg.location, leg.instruction,
				leg.overlay.get(1), 38) : leg;
			bestCost = cost;
		}
		return best;
	}
}
