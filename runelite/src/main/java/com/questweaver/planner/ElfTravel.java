package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

/** Observed transport for the Ardougne and Tirannwn quest chain. */
@lombok.EqualsAndHashCode
final class ElfTravel
{
	static final WorldPoint TYRAS = new WorldPoint(2142, 3122, 0);
	static final WorldPoint KHAZARD = new WorldPoint(2674, 3144, 0);
	static final WorldPoint ARDOUGNE = new WorldPoint(2661, 3305, 0);
	static final WorldPoint LLETYA = new WorldPoint(2330, 3171, 0);
	static final WorldPoint PRIFDDINAS = new WorldPoint(3264, 6066, 0);
	static final int CHARTER_FARE = 3200;
	private static final WorldPoint ARANDAR_GATE = new WorldPoint(2396, 3306, 0);
	private static final WorldPoint ARANDAR_FOREST = new WorldPoint(2288, 3271, 0);
	static final ElfTravel NONE = new ElfTravel(false, false, false, null, 0);

	private final boolean members;
	private final boolean plagueComplete;
	private final boolean regicideComplete;
	private final boolean prifddinasOpen;
	private final boolean publicLletya;
	private final boolean hasTablet;
	private final boolean hasCrystal;
	private final boolean canPay;
	final int agility;

	ElfTravel(boolean members, boolean plagueComplete, boolean regicideComplete, TripSupplies.Snapshot items, int agility)
	{
		this(members, plagueComplete, regicideComplete, false, true, items, agility);
	}

	ElfTravel(boolean members, boolean plagueComplete, boolean regicideComplete, boolean prifddinasOpen,
		boolean publicLletya, TripSupplies.Snapshot items, int agility)
	{
		this.members = members;
		this.plagueComplete = plagueComplete;
		this.regicideComplete = regicideComplete;
		this.prifddinasOpen = prifddinasOpen;
		this.publicLletya = publicLletya;
		this.agility = agility;
		boolean canTeleport = items != null && items.carried(ItemID.ETHENEA) == 0
			&& items.carried(ItemID.LIQUID_HONEY) == 0 && items.carried(ItemID.SULPHURIC_BROLINE) == 0;
		hasTablet = canTeleport && items.carried(ItemID.POH_TABLET_ARDOUGNETELEPORT) > 0;
		hasCrystal = canTeleport && (items.carried(ItemID.PRIF_TELEPORT_CRYSTAL) > 0
			|| ItemCollections.TELEPORT_CRYSTAL.getItems().stream().anyMatch(id -> items.carried(id) > 0));
		canPay = items != null && items.carried(ItemID.COINS) >= CHARTER_FARE;
	}

	static boolean insideTirannwn(WorldPoint point)
	{
		return point != null && point.getX() >= 2113 && point.getX() <= 2390
			&& point.getY() >= 3050 && point.getY() <= 3334;
	}

	static boolean insideTyras(WorldPoint point)
	{
		return point != null && point.getX() >= 2132 && point.getX() <= 2194
			&& point.getY() >= 3112 && point.getY() <= 3149;
	}

	static boolean undergroundPass(WorldPoint point)
	{
		return point != null && (point.getX() >= 2304 && point.getX() <= 2500 && point.getY() >= 9586 && point.getY() <= 9921
			|| point.getX() >= 2110 && point.getX() <= 2177 && point.getY() >= 4544 && point.getY() <= 4739);
	}

	static int passCost(WorldPoint from, WorldPoint to)
	{
		boolean fromPass = undergroundPass(from);
		boolean toPass = undergroundPass(to);
		if (fromPass && toPass && Math.abs(from.getY() - to.getY()) > 500)
		{
			return 150; // The lower cavern is mapped onto a different coordinate range.
		}
		if (fromPass == toPass) return -1;
		WorldPoint surface = fromPass ? to : from;
		if (surface.getY() < 2950 || surface.getY() >= 3600) return -1;
		WorldPoint entrance = insideTirannwn(surface) ? new WorldPoint(2335, 3171, 0) : Stop.UP_ENTER.destination;
		return surface.distanceTo2D(entrance) + 170;
	}

	TravelLeg best(WorldPoint from, WorldPoint to, Set<Stop> visited, boolean current)
	{
		if (!members || from == null || to == null) return null;
		boolean outside = from.getY() >= 2950 && from.getY() < 3520 && from.getX() >= 2100;
		if (current && hasCrystal && (outside || MourningProgress.insideTemple(from) || inPrifddinas(from)))
		{
			if (prifddinasOpen && inPrifddinas(to))
			{
				TravelLeg crystal = crystal(from, to, PRIFDDINAS, "Prifddinas");
				if (crystal != null) return crystal;
			}
			if (publicLletya && to.getX() >= 2310 && to.getX() <= 2370 && to.getY() >= 3151 && to.getY() <= 3196)
			{
				TravelLeg crystal = crystal(from, to, LLETYA, "Lletya");
				if (crystal != null) return crystal;
			}
		}
		boolean available = regicideComplete || visited.contains(Stop.REG_FINISH);
		if (outside && insideTirannwn(from) != insideTirannwn(to) && to.getY() >= 2950 && to.getY() < 3520
			&& to.getX() >= 2100 && !KaramjaTravel.island(from) && !KaramjaTravel.island(to))
		{
			boolean west = insideTirannwn(to);
			TravelLeg charter = current && canPay && (available || !west && insideTyras(from))
				? west ? charter(KHAZARD, TYRAS, "Port Khazard", "Port Tyras")
				: charter(TYRAS, KHAZARD, "Port Tyras", "Port Khazard") : null;
			var pass = (available || !west) && agility >= 56
				? west ? arandar(ARANDAR_GATE, ARANDAR_FOREST) : arandar(ARANDAR_FOREST, ARANDAR_GATE) : null;
			if (charter != null && (pass == null || charter.cost(from, to) < pass.cost(from, to))) return charter;
			if (pass != null) return pass;
		}
		if (hasTablet && current && plagueComplete && outside && to.getX() >= 2430 && to.getX() <= 2730
			&& to.getY() >= 3160 && to.getY() <= 3550)
		{
			var tablet = new TravelLeg(from, ARDOUGNE, "Ardougne teleport tablet",
				"Break an Ardougne teleport tablet, then continue from the market.", "Break an Ardougne teleport tablet", 12);
			if (tablet.cost(from, to) + 24 < from.distanceTo2D(to)) return tablet;
		}
		return null;
	}

	private static boolean inPrifddinas(WorldPoint point)
	{
		return point.getX() >= 3200 && point.getX() <= 3391 && point.getY() >= 5956 && point.getY() <= 6111;
	}

	private static TravelLeg crystal(WorldPoint from, WorldPoint to, WorldPoint arrival, String name)
	{
		var leg = new TravelLeg(from, arrival, "Teleport crystal", "Use the charged teleport crystal to reach " + name + ".",
			"Teleport to " + name, 12);
		return leg.cost(from, to) + 24 < from.distanceTo2D(to) ? leg : null;
	}

	private static TravelLeg charter(WorldPoint from, WorldPoint to, String source, String destination)
	{
		String action = "Charter to " + destination;
		return new TravelLeg(from, to, source + " charter dock", action + ". Budget 3,200 coins before discounts.",
			action, 24, CHARTER_FARE);
	}

	private static TravelLeg arandar(WorldPoint from, WorldPoint to)
	{
		return new TravelLeg(from, to, "Arandar pass", "Follow Arandar through the mountain pass.",
			"Cross through Arandar", 130);
	}
}
