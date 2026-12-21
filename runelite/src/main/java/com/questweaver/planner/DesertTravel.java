package com.questweaver.planner;

import java.util.EnumSet;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Shantay Pass and the carpet routes from its southern stand. */
@lombok.EqualsAndHashCode
final class DesertTravel
{
	static final WorldPoint PASS_GATE = new WorldPoint(3304, 3116, 0);
	static final WorldPoint PASS_SOUTH = new WorldPoint(3304, 3115, 0);
	static final WorldPoint NORTHERN_SHOP = new WorldPoint(3303, 3122, 0);
	private static final WorldPoint SHANTAY_RUG = new WorldPoint(3310, 3108, 0);
	private static final WorldPoint POLLNIVNEACH_RUG = new WorldPoint(3351, 3002, 0);
	private static final WorldPoint BEDABIN_RUG = new WorldPoint(3180, 3044, 0);
	static final WorldPoint UZER_RUG = new WorldPoint(3467, 3110, 0);
	static final DesertTravel NONE = new DesertTravel(false, false, false, 0, 0, 200, Set.of());
	final boolean available;
	final boolean freeEntry;
	private final boolean uzer;
	final int passes;
	final int coins;
	final int fare;
	private final Set<LocalTeleport> teleports;

	private enum LocalTeleport
	{
		JALTEVAS(CursedSandsProgress.NECROPOLIS_OBELISK, "Pharaoh's sceptre", "Choose Jaltevas on the charged sceptre."),
		NARDAH_AMULET(new WorldPoint(3425, 2928, 0), "Desert amulet 4", "Use the amulet's Nardah teleport."),
		NARDAH_SCROLL(new WorldPoint(3421, 2917, 0), "Nardah teleport", "Use a Nardah teleport scroll.");

		final WorldPoint arrival;
		final String item;
		final String instruction;

		LocalTeleport(WorldPoint arrival, String item, String instruction)
		{
			this.arrival = arrival;
			this.item = item;
			this.instruction = instruction;
		}
	}

	private DesertTravel(boolean available, boolean freeEntry, boolean uzer, int passes, int coins, int fare, Set<LocalTeleport> teleports)
	{
		this.available = available;
		this.freeEntry = freeEntry;
		this.uzer = uzer;
		this.passes = passes;
		this.coins = coins;
		this.fare = fare;
		this.teleports = Set.copyOf(teleports);
	}

	static DesertTravel observe(Client client, TripSupplies.Snapshot items, boolean members)
	{
		int coins = items == null ? 0 : items.carried(ItemID.COINS);
		if (!members) return coins == 0 ? NONE : new DesertTravel(false, false, false, 0, coins, 200, Set.of());

		boolean freeEntry = client.getVarbitValue(VarbitID.DESERT_DIARY_ELITE_COMPLETE) > 0;
		boolean freeCarpet = freeEntry || client.getVarbitValue(VarbitID.DESERT_DIARY_HARD_COMPLETE) > 0;
		boolean charos = items != null && (items.carried(ItemID.RING_OF_CHAROS_UNLOCKED) > 0
			|| items.equipment.stream().anyMatch(item -> item.itemId == ItemID.RING_OF_CHAROS_UNLOCKED));
		var teleports = EnumSet.noneOf(LocalTeleport.class);
		if (items != null)
		{
			if (client.getVarbitValue(VarbitID.PHARAOHS_SCEPTRE_NECROPOLIS) > 0
				&& (ready(items, ItemID.PHARAOHS_SCEPTRE_CHARGED) || ready(items, ItemID.PHARAOHS_SCEPTRE_CHARGED_INITIAL)))
				teleports.add(LocalTeleport.JALTEVAS);
			if (ready(items, ItemID.DESERT_AMULET_ELITE)) teleports.add(LocalTeleport.NARDAH_AMULET);
			if (items.carried(ItemID.TELEPORTSCROLL_NARDAH) > 0) teleports.add(LocalTeleport.NARDAH_SCROLL);
		}
		return new DesertTravel(true, freeEntry, false, items == null ? 0 : items.carried(ItemID.SHANTAY_PASS),
			coins, freeCarpet ? 0 : charos ? 100 : 200, teleports);
	}

	private static boolean ready(TripSupplies.Snapshot items, int id)
	{
		return items.carried(id) > 0 || items.equipment.stream().anyMatch(stack -> stack.itemId == id);
	}

	DesertTravel withUzer(boolean unlocked)
	{
		return unlocked && available && !uzer ? new DesertTravel(available, freeEntry, true, passes, coins, fare, teleports) : this;
	}

	TravelLeg firstLeg(WorldPoint from, WorldPoint to, boolean observedFunds)
	{
		if (!available || from == null || to == null) return null;
		var ground = groundLeg(from, to, observedFunds);
		var teleport = teleport(from, to, observedFunds);
		if (teleport != null && (ground == null || teleport.cost(from, to) < cost(from, to, ground, observedFunds))) return teleport;
		return ground;
	}

	private TravelLeg groundLeg(WorldPoint from, WorldPoint to, boolean observedFunds)
	{
		if (outsideToDesert(from, to))
		{
			if (!freeEntry && (!observedFunds || passes == 0 && coins < 5)) return null;
			boolean buy = !freeEntry && passes == 0;
			String instruction = buy ? "Buy a Shantay pass for five coins and pass through the gate."
				: freeEntry ? "Use your Desert Diary access to enter through Shantay Pass."
				: "Use your pass to enter the desert.";
			return new TravelLeg(buy ? NORTHERN_SHOP : PASS_GATE, PASS_SOUTH, "Shantay Pass", instruction,
				buy ? "Buy a pass and enter" : "Enter the desert", buy ? 10 : 4, buy ? 5 : 0);
		}
		var carpet = bestCarpet(from, to, observedFunds ? coins : 0);
		if (carpet != null) return carpet;
		if (outsideToDesert(to, from))
			return new TravelLeg(PASS_SOUTH, PASS_GATE, "Shantay Pass", "Pass through the gate towards Al Kharid. Leaving is free.",
				"Leave the desert", 4);
		return null;
	}

	private TravelLeg teleport(WorldPoint from, WorldPoint to, boolean observedFunds)
	{
		if (!inDesert(to) || !LunarProgress.in(from, 1350, 2540, 3800, 3519)) return null;
		TravelLeg best = null;
		int bestCost = from.distanceTo2D(to) - 20;
		for (LocalTeleport option : teleports)
		{
			if (!observedFunds && option != LocalTeleport.NARDAH_AMULET || option.arrival.distanceTo2D(to) > 100) continue;
			var leg = new TravelLeg(from, option.arrival, option.item, option.instruction, option.instruction, 12);
			if (leg.cost(from, to) < bestCost)
			{
				bestCost = leg.cost(from, to);
				best = leg;
			}
		}
		return best;
	}

	boolean isTeleport(TravelLeg leg)
	{
		return leg != null && teleports.stream().anyMatch(option -> option.item.equals(leg.location));
	}

	int cost(WorldPoint from, WorldPoint to, TravelLeg leg, boolean observedFunds)
	{
		if (leg.arrival.equals(PASS_SOUTH))
		{
			var carpet = bestCarpet(PASS_SOUTH, to, observedFunds ? Math.max(0, coins - leg.coins) : 0);
			if (carpet != null)
				return leg.cost(from, PASS_SOUTH) + carpet.cost(PASS_SOUTH, to);
		}
		return leg.cost(from, to);
	}

	boolean isLeg(TravelLeg leg)
	{
		return leg != null && (leg.location.equals("Shantay Pass") || leg.departure.equals(SHANTAY_RUG)
			|| leg.departure.equals(POLLNIVNEACH_RUG) || leg.departure.equals(BEDABIN_RUG) || leg.departure.equals(UZER_RUG)
			|| isTeleport(leg));
	}

	private TravelLeg bestCarpet(WorldPoint from, WorldPoint to, int availableCoins)
	{
		if (availableCoins < fare || !inDesert(from) || !inDesert(to) && !northOfPass(to)) return null;
		var poll = bestDirection(from, to, POLLNIVNEACH_RUG, "north Pollnivneach", 63, 58);
		var bedabin = bestDirection(from, to, BEDABIN_RUG, "Bedabin Camp", 77, 73);
		var route = poll.cost(from, to) <= bedabin.cost(from, to) ? poll : bedabin;
		if (uzer)
		{
			var uzerRide = bestDirection(from, to, UZER_RUG, "Uzer", 67, 63);
			if (uzerRide.cost(from, to) < route.cost(from, to)) route = uzerRide;
		}
		int walk = outsideToDesert(to, from) ? from.distanceTo2D(PASS_SOUTH) + 4 + PASS_GATE.distanceTo2D(to)
			: from.distanceTo2D(to);
		return route.cost(from, to) < walk ? route : null;
	}

	private TravelLeg bestDirection(WorldPoint from, WorldPoint to, WorldPoint destination, String name, int outbound, int inbound)
	{
		var there = carpet(SHANTAY_RUG, destination, "Shantay Pass rug merchant", name, outbound);
		var back = carpet(destination, SHANTAY_RUG, name + " rug merchant", "Shantay Pass", inbound);
		return there.cost(from, to) <= back.cost(from, to) ? there : back;
	}

	private TravelLeg carpet(WorldPoint start, WorldPoint end, String location, String destination, int ticks)
	{
		String payment = fare == 0 ? "free" : fare + " coins";
		String ring = fare == 100 ? " Wear your activated ring of charos for the discount." : "";
		return new TravelLeg(start, end, location, "Take the carpet to " + destination + " (" + payment + ")." + ring,
			"Ride to " + destination + " (" + payment + ")", ticks, fare);
	}

	static boolean inDesert(WorldPoint point)
	{
		return LunarProgress.in(point, 3120, 2720, 3600, 3115) || CursedSandsProgress.necropolis(point);
	}

	static boolean outsideToDesert(WorldPoint from, WorldPoint to)
	{
		return northOfPass(from) && inDesert(to);
	}

	private static boolean northOfPass(WorldPoint point)
	{
		return LunarProgress.in(point, 2950, 3116, 3630, 3720);
	}
}
