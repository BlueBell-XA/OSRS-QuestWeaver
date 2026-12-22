package com.questweaver.planner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.runelite.api.coords.WorldPoint;

/** Public fairy rings and the two approaches to Zanaris used by the itinerary. */
final class FairyTravel
{
	static final WorldPoint SHED = new WorldPoint(3202, 3169, 0);
	static final WorldPoint ZANARIS_ENTRANCE = new WorldPoint(2452, 4473, 0);
	private static final Ring ZANARIS = new Ring("BKS", "Zanaris", new WorldPoint(2412, 4434, 0));
	private static final Ring COSMIC = new Ring("CKP", "Cosmic plane", new WorldPoint(2075, 4848, 0));
	private static final Ring GORAK = new Ring("DIR", "Gorak plane", new WorldPoint(3038, 5348, 0));
	private static final Ring HIDEOUT = new Ring("AJS", "Fairy Queen’s hideout", new WorldPoint(2328, 4426, 0));
	private static final Ring AIR = new Ring("AIR", "Island south-east of Ardougne", new WorldPoint(2700, 3247, 0));
	private static final Ring DLR = new Ring("DLR", "Islet south of the Poison Waste", new WorldPoint(2213, 3099, 0));
	private static final List<Ring> KOUREND = List.of(
		new Ring("DJR", "Chasm of Fire", new WorldPoint(1455, 3658, 0)),
		new Ring("BLS", "South of Mount Quidamortem", new WorldPoint(1295, 3493, 0)));
	private static final Ring KARAMJA = new Ring("CKR", "Tai Bwo Wannai", new WorldPoint(2801, 3003, 0));
	private static final Ring NECROPOLIS = new Ring("AKP", "Necropolis", CursedSandsProgress.AKP);
	private static final Ring CONCH = new Ring("CJQ", "The Great Conch", new WorldPoint(3178, 2447, 0));
	private static final List<Ring> MAINLAND = List.of(
		new Ring("DIS", "Wizards' Tower", new WorldPoint(3108, 3149, 0)),
		new Ring("AIQ", "Mudskipper Point", new WorldPoint(2996, 3114, 0)),
		new Ring("BIQ", "Kalphite Hive", new WorldPoint(3251, 3095, 0)),
		new Ring("DLQ", "North of Nardah", new WorldPoint(3423, 3016, 0)),
		new Ring("BLR", "Legends’ Guild", new WorldPoint(2740, 3351, 0)),
		new Ring("AJR", "Fremennik Slayer Cave", new WorldPoint(2780, 3613, 0)),
		new Ring("AKQ", "Piscatoris Hunter area", new WorldPoint(2319, 3619, 0)),
		new Ring("ALP", "Lighthouse", new WorldPoint(2503, 3636, 0)),
		new Ring("DKS", "Polar Hunter area", new WorldPoint(2744, 3719, 0)),
		new Ring("CJR", "Sinclair Mansion", new WorldPoint(2705, 3576, 0)),
		new Ring("BKR", "Mort Myre", new WorldPoint(3469, 3431, 0)),
		new Ring("ALQ", "Haunted Woods", new WorldPoint(3597, 3495, 0)),
		new Ring("CKS", "Canifis", new WorldPoint(3447, 3470, 0)));
	private static final List<Ring> MAINLAND_WITH_NECROPOLIS;

	static
	{
		var options = new ArrayList<>(MAINLAND);
		options.add(NECROPOLIS);
		MAINLAND_WITH_NECROPOLIS = List.copyOf(options);
	}

	private FairyTravel() {}

	private static final class Ring
	{
		final String code;
		final String name;
		final WorldPoint point;

		Ring(String code, String name, WorldPoint point)
		{
			this.code = code;
			this.name = name;
			this.point = point;
		}
	}

	@lombok.EqualsAndHashCode
	static final class Access
	{
		static final Access NONE = new Access(false, false, false, false);
		final boolean zanaris;
		final boolean rings;
		final boolean staffless;
		final boolean kourend;
		final boolean necropolis;
		final boolean greatConch;

		Access(boolean zanaris, boolean rings, boolean staffless, boolean kourend)
		{
			this(zanaris, rings, staffless, kourend, false);
		}

		Access(boolean zanaris, boolean rings, boolean staffless, boolean kourend, boolean necropolis)
		{
			this(zanaris, rings, staffless, kourend, necropolis, false);
		}

		Access(boolean zanaris, boolean rings, boolean staffless, boolean kourend, boolean necropolis, boolean greatConch)
		{
			this.zanaris = zanaris;
			this.rings = rings;
			this.staffless = staffless;
			this.kourend = kourend;
			this.necropolis = necropolis;
			this.greatConch = greatConch;
		}
	}

	@lombok.Value
	static class Observation
	{
		static final Observation NONE = new Observation(true, false, false, false, false, false, false, false);

		boolean blocked;
		boolean staff;
		boolean zanaris;
		boolean permission;
		boolean staffless;
		boolean kourend;
		boolean necropolis;
		boolean greatConch;

		Access project(java.util.Set<LumbridgeTrip.Stop> visited)
		{
			if (blocked) return Access.NONE;
			boolean lostCity = visited.contains(LumbridgeTrip.Stop.LC_FINISH);
			boolean canTravel = staff || lostCity;
			return new Access(canTravel && (zanaris || lostCity),
				canTravel && (permission || visited.contains(LumbridgeTrip.Stop.FT2_PERMISSION)), staffless,
				kourend || visited.contains(LumbridgeTrip.Stop.KOUREND_FINISH),
				necropolis || visited.contains(LumbridgeTrip.Stop.BCS_MAISA) || visited.contains(LumbridgeTrip.Stop.BCS_FINISH),
				greatConch || visited.contains(LumbridgeTrip.Stop.TT_CONCH_SAIL) || visited.contains(LumbridgeTrip.Stop.TT_FINISH));
		}
	}

	static boolean inZanaris(WorldPoint point)
	{
		return point != null && point.getX() >= 2368 && point.getX() <= 2495
			&& point.getY() >= 4353 && point.getY() <= 4479;
	}

	static TravelLeg best(WorldPoint from, WorldPoint to, Access access)
	{
		if (from == null || to == null) return null;
		Ring fromRealm = otherRealm(from);
		Ring toRealm = otherRealm(to);
		String equip = access.staffless ? "" : "Equip your dramen or lunar staff. ";
		if (fromRealm != null || toRealm != null)
		{
			if (!access.rings || fromRealm == toRealm) return null;
			if (toRealm == HIDEOUT)
			{
				Ring entrance = fromRealm != null ? fromRealm : hideoutEntrance(from, access);
				if (entrance == null) return best(from, ZANARIS.point, access);
				return new TravelLeg(entrance.point, HIDEOUT.point, entrance.name + " fairy ring",
					equip + "Bring Nuff’s certificate. Use AIR, DLR, DJQ and AJS in order. Continue with the next code if you have already started.",
					"Use the hideout ring sequence", 64);
			}
			if (fromRealm != null)
			{
				return new TravelLeg(fromRealm.point, ZANARIS.point, fromRealm.name + " fairy ring",
					equip + "Use the ring to return to Zanaris.", "Return to Zanaris", 16);
			}
			if (inZanaris(from))
			{
				String action = "Dial " + toRealm.code + " for " + toRealm.name;
				return new TravelLeg(ZANARIS.point, toRealm.point, "Zanaris fairy ring", equip + action + ".", action, 16);
			}
			// Enter Zanaris before using a quest-specific ring code.
			return best(from, ZANARIS.point, access);
		}
		boolean startInZanaris = inZanaris(from);
		boolean endInZanaris = inZanaris(to);
		boolean startSurface = surface(from);
		boolean endSurface = surface(to);
		if (startInZanaris && endInZanaris || !startInZanaris && !startSurface) return null;
		if (!endInZanaris && !endSurface && !KaramjaTravel.island(to) && !VarlamoreTravel.inVarlamore(to)) return null;
		TravelLeg best = null;
		if (endInZanaris && access.zanaris && !KourendRoute.inKourend(from) && !KaramjaTravel.island(from))
		{
			best = new TravelLeg(SHED, ZANARIS_ENTRANCE, "Lumbridge Swamp shed",
				equip + "Enter the shed to reach Zanaris.", "Enter the shed to Zanaris", 12);
		}
		else if (startInZanaris && !endInZanaris)
		{
			best = new TravelLeg(ZANARIS_ENTRANCE, SHED, "Northern Zanaris exit",
				"Use the northern fairy ring to return to Lumbridge Swamp.", "Leave Zanaris", 12);
		}
		if (!access.rings || !endInZanaris && !endSurface) return best;
		List<Ring> entrances = startInZanaris ? List.of(ZANARIS) : rings(from, access);
		List<Ring> exits = endInZanaris ? List.of(ZANARIS) : rings(to, access);
		boolean crossesKaramja = KaramjaTravel.island(from) != KaramjaTravel.island(to);
		// For Karamja the caller compares the ring with the sea crossing. There is no direct walk.
		int bestCost = best != null ? best.cost(from, to) : crossesKaramja ? Integer.MAX_VALUE : from.distanceTo2D(to) - 24;
		for (Ring entrance : entrances)
		{
			for (Ring exit : exits)
			{
				if (entrance == exit) continue;
				// A ring saves the walking leg only when both approaches are within reach of it.
				if (endSurface && exit.point.distanceTo2D(to) > 230 || startSurface && entrance.point.distanceTo2D(from) > 230) continue;
				String action = "Dial " + exit.code + " for " + exit.name;
				int approach = entrance == NECROPOLIS && !CursedSandsProgress.akpIsland(from) ? 12 : 0;
				int departure = exit == NECROPOLIS && !CursedSandsProgress.akpIsland(to) ? 12 : 0;
				String onward = departure == 0 ? "" : " Cross the stepping stones to the mainland after arriving.";
				var leg = new TravelLeg(entrance.point, exit.point, entrance.name + " fairy ring",
					equip + action + "." + onward, action, 16 + approach + departure);
				if (leg.cost(from, to) < bestCost)
				{
					bestCost = leg.cost(from, to);
					best = leg;
				}
			}
		}
		return best;
	}

	private static Ring hideoutEntrance(WorldPoint from, Access access)
	{
		if (inZanaris(from)) return ZANARIS;
		if (!surface(from)) return null;
		return rings(from, access).stream().filter(ring -> from.distanceTo2D(ring.point) <= 230)
			.min(Comparator.comparingInt(ring -> from.distanceTo2D(ring.point))).orElse(null);
	}

	static boolean inOtherRealm(WorldPoint point)
	{
		return otherRealm(point) != null;
	}

	static boolean requiresRealmConnection(WorldPoint arrival, WorldPoint target)
	{
		Ring realm = otherRealm(target);
		return realm != null && otherRealm(arrival) != realm;
	}

	private static Ring otherRealm(WorldPoint point)
	{
		if (point == null || point.getPlane() != 0) return null;
		int x = point.getX();
		int y = point.getY();
		if (x >= 2060 && x <= 2098 && y >= 4806 && y <= 4862) return COSMIC;
		if (x >= 3009 && x <= 3072 && y >= 5312 && y <= 5380) return GORAK;
		if (x >= 2324 && x <= 2367 && y >= 4420 && y <= 4468) return HIDEOUT;
		// AIR and DLR are isolated islands used between steps of the hideout sequence.
		if (point.distanceTo2D(AIR.point) <= 6) return AIR;
		if (point.distanceTo2D(DLR.point) <= 6) return DLR;
		return null;
	}

	private static List<Ring> rings(WorldPoint point, Access access)
	{
		if (ConchProgress.conch(point)) return access.greatConch ? List.of(CONCH) : List.of();
		if (KourendRoute.inKourend(point)) return access.kourend ? KOUREND : List.of();
		if (KaramjaTravel.island(point)) return List.of(KARAMJA);
		if (CursedSandsProgress.akpIsland(point)) return access.necropolis ? List.of(NECROPOLIS) : List.of();
		return !access.necropolis || point.distanceTo2D(NECROPOLIS.point) > 230 ? MAINLAND : MAINLAND_WITH_NECROPOLIS;
	}

	private static boolean surface(WorldPoint point)
	{
		// A Karamja quest target can be upstairs and still have an ordinary approach from a ring.
		if (KaramjaTravel.island(point) && point.getY() < 4000) return true;
		return point.getPlane() == 0 && (ConchProgress.conch(point) || KourendRoute.inKourend(point)
			|| KaramjaTravel.island(point) || point.getX() >= 1350 && point.getX() <= 3800
			&& (point.getY() >= 3000 && point.getY() < 4000 || DesertTravel.inDesert(point))
			&& !VarlamoreTravel.inVarlamore(point));
	}
}
