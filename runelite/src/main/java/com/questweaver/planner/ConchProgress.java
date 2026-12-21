package com.questweaver.planner;

import com.questhelper.requirements.util.Port;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Resumes the Great Conch stories from quest flags, the active boat and the local scene. */
final class ConchProgress
{
	static final WorldPoint CONCH = Port.THE_SUMMER_SHORE.getGangplankLocation();
	static final WorldPoint REMOTE = new WorldPoint(2962, 2605, 0);
	static final WorldPoint PEARL = new WorldPoint(3354, 2216, 0);
	static final WorldPoint ROCK = new WorldPoint(2809, 2509, 0);
	static final WorldPoint LIGHT = new WorldPoint(2849, 2327, 0);
	static final WorldPoint ZENITH = new WorldPoint(2874, 2506, 0);
	static final WorldPoint CONCH_BANK = new WorldPoint(3181, 2419, 0);
	private static final List<WorldPoint> MAIN_DOCKS = List.of(Port.PORT_SARIM.getGangplankLocation(),
		Port.PORT_KHAZARD.getGangplankLocation(), Port.RUINS_OF_UNKAH.getGangplankLocation());
	static final List<Integer> MATERIALS = List.of(ItemID.SEA_SHELL, ItemID.TORTUGAN_SCUTE, ItemID.JATOBA_LOGS);
	static final List<Stop> GATHER = List.of(TT_SHELLS, TT_SCUTES, TT_LOGS);
	static final List<Integer> REEF_DIVE_HELMETS = List.of(ItemID.TRR_DIVING_HELMET, ItemID.HUNDRED_PIRATE_DIVING_HELMET);
	static final List<Integer> REEF_DIVE_APPARATUS = List.of(ItemID.TRR_DIVING_BACKPACK, ItemID.HUNDRED_PIRATE_DIVING_BACKPACK);
	static final int SHIELD_REPLACEMENT_COINS = 2500;
	private static final int[] TRAIL_VARS = {VarbitID.TT_HUNTING_TRAIL_1, VarbitID.TT_HUNTING_TRAIL_2,
		VarbitID.TT_HUNTING_TRAIL_3, VarbitID.TT_HUNTING_TRAIL_4, VarbitID.TT_HUNTING_TRAIL_5};
	private static final List<Stop> TRAIL = List.of(TT_MONUMENT, TT_PLANT_WEST, TT_ROCKSLIDE, TT_PLANT_NORTH, TT_PLANT_EAST);
	private static final int[] CASE_VARS = {VarbitID.TRR_DISPLAY_CASE_1, VarbitID.TRR_DISPLAY_CASE_2,
		VarbitID.TRR_DISPLAY_CASE_3, VarbitID.TRR_DISPLAY_CASE_4};
	private static final List<Stop> CASES = List.of(RR_CASE_ONE, RR_CASE_TWO, RR_CASE_THREE, RR_CASE_FOUR);

	enum Repair
	{
		KRILL_STALL(TT_KRILL_STALL, VarbitID.TT_REPAIR_KRILL_STALL, 1, 1, 2),
		KRILL_WALL(TT_KRILL_WALL, VarbitID.TT_REPAIR_KRILL_WALL, 0, 2, 2),
		STROM_WALL(TT_STROM_WALL, VarbitID.TT_REPAIR_STROM_WALL, 0, 2, 2),
		STROM_CRATES(TT_STROM_CRATES, VarbitID.TT_REPAIR_STROM_CRATES, 2, 0, 1),
		COCO_STALL(TT_COCO_STALL, VarbitID.TT_REPAIR_COCO_STALL, 1, 1, 2),
		COCO_CRATES(TT_COCO_CRATES, VarbitID.TT_REPAIR_COCO_CRATES, 2, 0, 1);

		final Stop stop;
		final int varbit;
		final int[] need;

		Repair(Stop stop, int varbit, int shells, int scutes, int logs)
		{
			this.stop = stop;
			this.varbit = varbit;
			this.need = new int[] {shells, scutes, logs};
		}

		boolean ready(int[] carried)
		{
			for (int i = 0; i < need.length; i++) if (carried[i] < need[i]) return false;
			return true;
		}
	}

	final WorldPoint player;
	final int tortuganStage, reefStage;
	final boolean boarded, diving, onZenith, lobsterPresent, redRockTeleport, freeShieldClaimed;
	final List<Repair> remainingRepairs = new ArrayList<>();
	private final List<Stop> outstandingTrail = new ArrayList<>(), unreadCases = new ArrayList<>();
	private final IntUnaryOperator owned, carried;
	private final int freeSlots;

	ConchProgress(Client client, int tortuganStage, int reefStage, WorldPoint player, IntUnaryOperator owned,
		IntUnaryOperator carried, int freeSlots)
	{
		this.player = player;
		this.tortuganStage = tortuganStage;
		this.reefStage = reefStage;
		this.owned = owned;
		this.carried = carried;
		this.freeSlots = freeSlots;
		boarded = client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT) == 1;
		diving = client.getVarbitValue(VarbitID.PLAYER_DIVING) == 1;
		freeShieldClaimed = client.getVarbitValue(VarbitID.TT_FREE_SHIELD) > 0;
		redRockTeleport = client.getVarbitValue(VarbitID.SAILORS_AMULET_REDROCK) > 0 && carried.applyAsInt(ItemID.SAILORS_AMULET) > 0;
		boolean diveStory = reefStage >= 28 && reefStage <= 40;
		var local = diveStory ? client.getLocalPlayer() : null;
		var view = diveStory ? local == null ? client.getTopLevelWorldView() : local.getWorldView() : null;
		boolean spencerNearby = false;
		boolean foundLobster = false;
		if (view != null && view.npcs() != null)
			for (var npc : view.npcs())
			{
				// The ship's local view identifies the Zenith even while its world entity moves.
				spencerNearby |= npc.getId() == NpcID.TRR_SPENCER_BRENTWOOD_VIS;
				foundLobster |= npc.getId() == NpcID.TRR_GIANT_LOBSTER;
			}
		onZenith = !diving && spencerNearby;
		lobsterPresent = diving && foundLobster;
		for (Repair repair : Repair.values())
			if (client.getVarbitValue(repair.varbit) < 2) remainingRepairs.add(repair);
		for (int i = 0; i < TRAIL_VARS.length; i++)
			if (client.getVarbitValue(TRAIL_VARS[i]) == 0) outstandingTrail.add(TRAIL.get(i));
		for (int i = 0; i < CASE_VARS.length; i++)
			if (client.getVarbitValue(CASE_VARS[i]) == 0) unreadCases.add(CASES.get(i));
	}

	boolean has(int id) { return owned.applyAsInt(id) > 0; }

	List<Stop> tortugans()
	{
		var out = new ArrayList<Stop>();
		if (tortuganStage < 8)
		{
			if (!atRemote()) out.add(TT_REMOTE);
			if (tortuganStage <= 2) out.add(TT_START);
			if (tortuganStage <= 4)
			{
				if (!has(ItemID.TT_BANDAGES))
				{
					if (!has(ItemID.PALM_LEAF)) out.add(TT_PALM);
					if (!has(ItemID.SEAWEED)) out.add(TT_SEAWEED);
					out.add(TT_BANDAGE);
				}
				out.add(TT_HEAL);
			}
			out.add(TT_FLOOPA);
		}
		if (tortuganStage < 34)
		{
			if (!atConch() && !gryphonCave(player) || tortuganStage < 8) out.add(TT_CONCH_SAIL);
			if (tortuganStage <= 13) out.add(TT_KOREL);
			if (tortuganStage <= 16) out.add(TT_RALEY);
			if (tortuganStage <= 18) addRepairs(out);
			if (tortuganStage <= 20) out.add(TT_REPAIR_REPORT);
			if (tortuganStage <= 24) out.addAll(outstandingTrail);
			if (tortuganStage <= 26) out.add(TT_CLEAR);
			if (tortuganStage <= 28 || tortuganStage == 30 && !gryphonCave(player)) out.add(TT_LAIR);
			if (tortuganStage <= 30) out.add(TT_GRYPHON);
			out.add(TT_GRYPHON_REPORT);
		}
		if (tortuganStage <= 38 && !has(ItemID.TORTUGAN_SHIELD))
		{
			if (tortuganStage >= 34 && !atConch()) out.add(TT_CONCH_SAIL);
			out.add(TT_SHIELD);
		}
		if (tortuganStage <= 40 && !atPearl()) out.add(TT_PEARL_SAIL);
		if (tortuganStage <= 38) out.add(TT_SHELLBANE);
		if (tortuganStage <= 40) out.add(TT_PEARL_REPORT);
		if (tortuganStage <= 40 || !atConch()) out.add(TT_RETURN);
		out.add(TT_FINISH);
		return out;
	}

	private void addRepairs(List<Stop> out)
	{
		int[] available = MATERIALS.stream().mapToInt(carried::applyAsInt).toArray();
		var missing = new ArrayList<Repair>();
		// Free inventory by completing funded repairs before collecting another batch.
		for (Repair repair : remainingRepairs)
		{
			if (repair.ready(available))
			{
				out.add(repair.stop);
				for (int i = 0; i < available.length; i++) available[i] -= repair.need[i];
			}
			else missing.add(repair);
		}
		if (!missing.isEmpty())
		{
			Repair next = missing.stream()
				.min(java.util.Comparator.comparingInt(repair -> missing(repair.need, available))).orElseThrow();
			int[] batch = collectionTarget();
			for (int i = 0; i < MATERIALS.size(); i++)
				if (batch[i] > available[i]) out.add(GATHER.get(i));
			// Keep the first usable repair immediately after its collection trips.
			out.add(next.stop);
			missing.remove(next);
		}
		for (int i = 0; i < MATERIALS.size(); i++)
		{
			int material = i;
			int sum = missing.stream().mapToInt(repair -> repair.need[material]).sum();
			if (sum > available[i] && !out.contains(GATHER.get(i))) out.add(GATHER.get(i));
		}
		for (Repair repair : missing) out.add(repair.stop);
	}

	/** Prefer a complete batch. In a crowded inventory fund one repair, then reassess after using its materials. */
	int[] collectionTarget()
	{
		int[] held = MATERIALS.stream().mapToInt(carried::applyAsInt).toArray();
		int[] total = new int[MATERIALS.size()];
		for (Repair repair : remainingRepairs)
			for (int i = 0; i < total.length; i++) total[i] += repair.need[i];
		if (missing(total, held) <= freeSlots) return total;
		return remainingRepairs.stream().filter(repair -> !repair.ready(held))
			.min(java.util.Comparator.comparingInt(repair -> missing(repair.need, held)))
			.map(repair -> repair.need.clone()).orElse(total);
	}

	private static int missing(int[] need, int[] held)
	{
		int count = 0;
		for (int i = 0; i < need.length; i++) count += Math.max(0, need[i] - held[i]);
		return count;
	}

	List<Stop> reef()
	{
		var out = new ArrayList<Stop>();
		if (reefStage <= 8)
		{
			if (!atConch()) out.add(RR_CONCH);
			if (reefStage <= 2) out.add(RR_START);
			if (reefStage <= 4) out.add(RR_FINN);
			if (reefStage <= 6) out.add(RR_KATT);
			out.add(RR_FLOOPA);
		}
		if (reefStage <= 16)
		{
			if (reefStage <= 8 || !atRock()) out.add(RR_ROCK);
			if (reefStage <= 12) out.add(RR_RECEPTION);
			if (reefStage <= 14) out.addAll(unreadCases);
			out.add(RR_PAXTON);
		}
		if (reefStage <= 18) out.add(RR_SHIPS);
		if (reefStage <= 24)
		{
			if (reefStage <= 18 || !atLight()) out.add(RR_LIGHT);
			if (reefStage <= 22) out.add(RR_PIRATES);
			out.add(RR_BETHEL);
		}
		if (reefStage <= 26)
		{
			if (reefStage < 26 || !atRock()) out.add(RR_BACK_ROCK);
			out.add(RR_BACK_PAXTON);
		}
		if (reefStage <= 38)
		{
			if (reefStage < 28 || !diving && !onZenith) out.add(RR_ZENITH);
			if (reefStage <= 36)
			{
				if (!diving || reefStage < 28)
				{
					if (!has(ItemID.MEDALLION_OF_THE_DEEP)
						&& (REEF_DIVE_HELMETS.stream().noneMatch(this::has) || REEF_DIVE_APPARATUS.stream().noneMatch(this::has))) out.add(RR_GEAR);
					out.add(RR_DIVE);
				}
				if (reefStage <= 30) out.add(RR_SPENCER);
				if (reefStage <= 32)
				{
					if (!lobsterPresent) out.add(RR_FIRST_DREDGER);
					out.add(RR_LOBSTER);
				}
				if (reefStage <= 34) out.add(RR_NORTH_DREDGER);
				out.add(RR_EAST_DREDGER);
			}
			out.add(RR_ZENITH_REPORT);
		}
		if (reefStage < 40 || diving || onZenith) out.add(RR_DISEMBARK);
		if (reefStage < 40 || !atConch()) out.add(RR_RETURN);
		out.add(RR_FINISH);
		return out;
	}

	static Repair work(Stop stop)
	{
		for (Repair repair : Repair.values()) if (repair.stop == stop) return repair;
		return null;
	}

	static boolean covers(Stop stop)
	{
		switch (stop.quest)
		{
			case TROUBLED_TORTUGANS: case THE_RED_REEF: return true;
			default: return false;
		}
	}

	boolean atConch() { return !boarded && conch(player); }
	boolean atRemote() { return !boarded && region(player, 2946, 2598, 2974, 2619); }
	boolean atPearl() { return !boarded && pearl(player); }
	boolean atRock() { return !boarded && rock(player); }
	boolean atLight() { return !boarded && light(player); }

	static boolean conch(WorldPoint point) { return region(point, 3095, 2353, 3221, 2508); }
	static boolean rock(WorldPoint point)
	{
		return region(point, 2785, 2500, 2808, 2529) || region(point, 2809, 2507, 2810, 2512);
	}
	static boolean light(WorldPoint point) { return region(point, 2849, 2319, 2867, 2335); }
	static boolean pearl(WorldPoint point) { return point != null && point.getRegionID() == 13346; }
	static boolean gryphonCave(WorldPoint point) { return point != null && point.getRegionID() == 12682; }

	private static boolean region(WorldPoint p, int west, int south, int east, int north)
	{
		return p != null && p.getX() >= west && p.getX() <= east && p.getY() >= south && p.getY() <= north;
	}

	static boolean voyage(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.TT_REMOTE: case CheckpointId.TT_CONCH_SAIL: case CheckpointId.TT_PEARL_SAIL: case CheckpointId.TT_RETURN:
			case CheckpointId.RR_CONCH: case CheckpointId.RR_ROCK: case CheckpointId.RR_SHIPS: case CheckpointId.RR_LIGHT: case CheckpointId.RR_BACK_ROCK:
			case CheckpointId.RR_ZENITH: case CheckpointId.RR_RETURN: return true;
			default: return EarlySailingProgress.voyage(stop);
		}
	}

	static WorldPoint embark(WorldPoint point)
	{
		if (EarlySailingProgress.dognose(point)) return EarlySailingProgress.DOGNOSE;
		if (point != null && point.distanceTo2D(EarlySailingProgress.CATHERBY) <= 68) return EarlySailingProgress.CATHERBY;
		if (conch(point) || gryphonCave(point)) return CONCH;
		if (rock(point)) return ROCK;
		if (light(point)) return LIGHT;
		if (pearl(point)) return PEARL;
		if (region(point, 2946, 2598, 2974, 2619)) return REMOTE;
		if (PandemoniumProgress.onIsland(point)) return PandemoniumProgress.ISLAND_DOCK;
		return point == null ? MAIN_DOCKS.get(0) : MAIN_DOCKS.stream()
			.min(java.util.Comparator.comparingInt(point::distanceTo2D)).orElseThrow();
	}

	static TravelLeg sailingLeg(WorldPoint from, Stop stop, boolean aboard)
	{
		WorldPoint origin = aboard && from != null ? from : embark(from);
		String action = aboard ? stop.instruction
			: "Board an available boat or recover it through a shipwright. " + stop.instruction;
		return new TravelLeg(origin, stop.destination, stop.location, action, action,
			Math.max(25, origin.distanceTo2D(stop.destination) + 25));
	}

	static TravelLeg crossing(WorldPoint from, WorldPoint to, FairyTravel.Access rings)
	{
		if (from == null || to == null || conch(from) == conch(to) || conch(to) && !rings.greatConch) return null;
		if (from.getY() >= 6400 || to.getY() >= 6400) return null;
		boolean inbound = conch(to);
		WorldPoint departure = inbound ? embark(from) : CONCH;
		WorldPoint arrival = inbound ? CONCH : embark(to);
		String action = inbound ? "Board your boat and sail to The Summer Shore on The Great Conch."
			: "Board your boat at The Summer Shore and sail to a mainland dock.";
		var sailing = new TravelLeg(departure, arrival, "Great Conch crossing", action, action,
			departure.distanceTo2D(arrival) + 25);
		var fairy = FairyTravel.best(from, to, rings);
		return fairy != null && fairy.cost(from, to) < sailing.cost(from, to) ? fairy : sailing;
	}

	TravelLeg alternative(Stop stop, FairyTravel.Access rings)
	{
		if (boarded || diving || onZenith || player == null) return null;
		if (stop == RR_ROCK && redRockTeleport && !atConch())
			return new TravelLeg(player, ROCK, "Sailors’ amulet", "Teleport to Red Rock with your sailors’ amulet.",
				"Use the Red Rock teleport", 12);
		// The first visit with Floopa and the return from a battle use the boat needed for the next leg.
		return stop == RR_CONCH ? FairyTravel.best(player, CONCH, rings) : null;
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (gryphonCave(point)) return TT_LAIR.destination;
		return region(point, 2816, 8896, 2879, 8959) ? ZENITH : point;
	}

	boolean insideFor(Stop stop)
	{
		return boarded && voyage(stop) || diving && stop.quest == RR_DIVE.quest
			|| onZenith && stop.quest == RR_DIVE.quest || gryphonCave(player) && stop.quest == TT_LAIR.quest
			|| atRemote() && tortuganStage < 8 && stop.quest == TT_START.quest
			|| atPearl() && (stop == TT_SHELLBANE || stop == TT_PEARL_REPORT || stop == TT_RETURN)
			|| atLight() && (stop == RR_PIRATES || stop == RR_BETHEL || stop == RR_BACK_ROCK);
	}

	boolean nativeSeaTarget(Stop stop)
	{
		return boarded && player != null && (stop == RR_ZENITH || stop == RR_SHIPS)
			&& player.distanceTo2D(stop.destination) <= 35;
	}
}
