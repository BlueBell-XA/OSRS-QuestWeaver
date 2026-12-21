package com.questweaver.planner;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Reusable flights with unnoted fuel from the current inventory. */
@lombok.EqualsAndHashCode
final class BalloonTravel
{
	static final BalloonTravel NONE = new BalloonTravel(false, List.of(), List.of());
	static final WorldPoint PORT_SARIM = new WorldPoint(3047, 3236, 0);
	static final WorldPoint ENTRANA_DOCK = new WorldPoint(2834, 3335, 0);
	static final WorldPoint TAVERLEY = new WorldPoint(2937, 3421, 0);
	private final boolean members;
	private final List<Station> departures;
	private final List<Station> arrivals;

	enum Station
	{
		ENTRANA("Entrana", 2807, 3356, ItemID.LOGS, 20, 0),
		TAV("Taverley", TAVERLEY.getX(), TAVERLEY.getY(), ItemID.LOGS, 20, 0),
		CRAFT("Crafting Guild", 2934, 3299, ItemID.OAK_LOGS, 30, VarbitID.ZEP_MULTI_CRAFT),
		VARROCK("Varrock Lumber Yard", 3298, 3483, ItemID.WILLOW_LOGS, 40, VarbitID.ZEP_MULTI_VARR),
		CASTLE_WARS("Castle Wars", 2462, 3109, ItemID.YEW_LOGS, 50, VarbitID.ZEP_MULTI_CAST),
		GRAND_TREE("Grand Tree", 2480, 3462, ItemID.MAGIC_LOGS, 60, VarbitID.ZEP_MULTI_GNO);

		final String name;
		final WorldPoint point;
		final int log, level, flag;

		Station(String name, int x, int y, int log, int level, int flag)
		{
			this.name = name;
			point = new WorldPoint(x, y, 0);
			this.log = log;
			this.level = level;
			this.flag = flag;
		}
	}

	private BalloonTravel(boolean members, Collection<Station> departures, Collection<Station> arrivals)
	{
		this.members = members;
		this.departures = List.copyOf(departures);
		this.arrivals = List.copyOf(arrivals);
	}

	static BalloonTravel observe(Client client, TripSupplies.Snapshot items, boolean members, boolean questFinished)
	{
		if (!members) return NONE;
		var open = EnumSet.noneOf(Station.class);
		if (questFinished)
			for (Station station : Station.values())
				if (station.flag == 0 || client.getVarbitValue(station.flag) > 0) open.add(station);
		var arrivals = EnumSet.noneOf(Station.class);
		if (items != null && !open.isEmpty() && client.getWeight() <= 40)
		{
			int firemaking = client.getBoostedSkillLevel(Skill.FIREMAKING);
			for (Station station : open)
			{
				if (firemaking >= station.level && items.carried(station.log) > 0
					&& (station != Station.ENTRANA || entranaReady(client, items))) arrivals.add(station);
			}
		}
		if (arrivals.isEmpty()) open.clear();
		return new BalloonTravel(true, open, arrivals);
	}

	private static boolean entranaReady(Client client, TripSupplies.Snapshot items)
	{
		if (items == null || !items.equipment.isEmpty()) return false;
		for (var stack : items.inventory)
		{
			var item = client.getItemDefinition(stack.itemId);
			if (item == null || item.getInventoryActions() == null) return false;
			for (String action : item.getInventoryActions())
				if ("Wield".equals(action) || "Wear".equals(action) || "Equip".equals(action)) return false;
		}
		return true;
	}

	TravelLeg best(WorldPoint from, WorldPoint to, boolean firstLeg)
	{
		if (!members || from == null || to == null) return null;
		boolean fromIsland = RegionalRoute.entranaIsland(from);
		boolean toIsland = RegionalRoute.entranaIsland(to);
		TravelLeg best = null;
		if (fromIsland != toIsland && localMainland(fromIsland ? to : from))
		{
			best = fromIsland
				? new TravelLeg(ENTRANA_DOCK, PORT_SARIM, "Entrana ferry", "Take the monks' boat to Port Sarim.", "Sail to Port Sarim", 38)
				: new TravelLeg(PORT_SARIM, ENTRANA_DOCK, "Port Sarim monks",
					"Bank prohibited weapons and armour. Ask the monks for passage to Entrana.", "Sail to Entrana", 38);
		}
		if (!firstLeg || arrivals.isEmpty() || from.getPlane() != 0 || to.getPlane() != 0)
			return best;
		if ((!fromIsland && !localMainland(from)) || (!toIsland && !localMainland(to))) return best;
		int bestCost = best == null ? from.distanceTo2D(to) : best.cost(from, to);
		for (Station departure : departures)
		{
			if (fromIsland != (departure == Station.ENTRANA) || from.distanceTo2D(departure.point) > 150) continue;
			for (Station arrival : arrivals)
			{
				if (arrival == departure || toIsland != (arrival == Station.ENTRANA) || to.distanceTo2D(arrival.point) > 150) continue;
				String action = "Fly to " + arrival.name;
				var leg = new TravelLeg(departure.point, arrival.point, departure.name + " balloon",
					"Use the balloon and select " + arrival.name + ". Spend one unnoted destination log.", action, 22);
				if (leg.cost(from, to) < bestCost)
				{
					best = leg;
					bestCost = leg.cost(from, to);
				}
			}
		}
		return best;
	}

	private static boolean localMainland(WorldPoint point)
	{
		return point.getX() >= 2350 && point.getX() <= 3550 && point.getY() >= 3000 && point.getY() < 4000;
	}
}
