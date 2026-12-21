package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class GardenProgress
{
	enum Plot
	{
		PINK_ORCHID(VarbitID.GARDEN_ORCHIDS_PINK_VARBIT, ItemID.GARDEN_ORCHID_PINK_SEED, 3, 7),
		YELLOW_ORCHID(VarbitID.GARDEN_ORCHIDS_YELLOW_VARBIT, ItemID.GARDEN_ORCHID_YELLOW_SEED, 3, 7),
		VINE(VarbitID.GARDEN_VINES_VARBIT, ItemID.GARDEN_VINE_SEED, 4, 7),
		SNOWDROP(VarbitID.GARDEN_SNOWDROPS_VARBIT, ItemID.GARDEN_SNOWDROP_SEED, 4, 7),
		DELPHINIUM(VarbitID.GARDEN_DELPHINIUMS_VARBIT, ItemID.GARDEN_DELPHINIUM_SEED, 4, 7),
		PINK_ROSE(VarbitID.GARDEN_ROSEBUSH_PINK_VARBIT, ItemID.GARDEN_ROSEBUSH_SEED_PINK, 4, 7),
		RED_ROSE(VarbitID.GARDEN_ROSEBUSH_RED_VARBIT, ItemID.GARDEN_ROSEBUSH_SEED_RED, 4, 7),
		WHITE_ROSE(VarbitID.GARDEN_ROSEBUSH_WHITE_VARBIT, ItemID.GARDEN_ROSEBUSH_SEED_WHITE, 4, 7),
		TREE(VarbitID.GARDEN_WHITE_TREE_VARBIT, ItemID.GARDEN_WHITE_TREE_PLANTPOT_SAPLING, 1, 8);

		final int flag;
		final int seed;
		final int quantity;
		final int ripe;

		Plot(int flag, int seed, int quantity, int ripe)
		{
			this.flag = flag;
			this.seed = seed;
			this.quantity = quantity;
			this.ripe = ripe;
		}
	}

	private enum Crop { UNKNOWN, EMPTY, DISEASED, GROWING, READY }
	private final EnumMap<Plot, Integer> plots = new EnumMap<>(Plot.class);
	private final TripSupplies.Snapshot items;
	private final IntPredicate owns;
	final int stage;
	final boolean ringInWell;
	final boolean movedDoctor;
	final boolean barbarianPlanting;
	final int trolley;
	private final int elstan;
	private final int lyra;
	private final int kragen;
	private final int dantaera;
	private final int althric;
	private final int bernald;
	private final boolean kingPlaced;
	private final boolean saradominPlaced;
	private final Crop marigold;
	private final Crop onions;
	private final Crop cabbages;

	GardenProgress(Client client, TripSupplies.Snapshot items, IntPredicate owns, WorldPoint player, int stage, boolean movedDoctor)
	{
		this.items = items;
		this.owns = owns;
		this.stage = stage;
		this.movedDoctor = movedDoctor;
		barbarianPlanting = client.getVarbitValue(VarbitID.BRUT_FARMING_PLANTING) > 0;
		ringInWell = client.getVarbitValue(VarbitID.GARDEN_RING_IN_WELL_VARBIT) == 1;
		trolley = client.getVarbitValue(VarbitID.GARDEN_TROLLEY_VARBIT);
		elstan = client.getVarbitValue(VarbitID.GARDEN_ELSTAN_VARBIT);
		lyra = client.getVarbitValue(VarbitID.GARDEN_LYRA_VARBIT);
		kragen = client.getVarbitValue(VarbitID.GARDEN_KRAGEN_VARBIT);
		dantaera = client.getVarbitValue(VarbitID.GARDEN_DANTAERA_VARBIT);
		althric = client.getVarbitValue(VarbitID.GARDEN_ALTHRIC_VARBIT);
		bernald = client.getVarbitValue(VarbitID.GARDEN_BERNALD_VARBIT);
		kingPlaced = client.getVarbitValue(VarbitID.GARDEN_KING_STATUE_VARBIT) == 2;
		saradominPlaced = client.getVarbitValue(VarbitID.GARDEN_SARADOMIN_STATUE_VARBIT) == 2;
		for (Plot plot : Plot.values()) plots.put(plot, client.getVarbitValue(plot.flag));

		// Farming channels are reused in other regions. Read their growth values only near the matching patch.
		marigold = near(player, GOT_MARIGOLD) ? flower(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_C)) : Crop.UNKNOWN;
		onions = allotments(client, player, GOT_ONIONS, VarbitID.GARDEN_PATCH_7_VARBIT, VarbitID.GARDEN_PATCH_8_VARBIT, 13);
		cabbages = allotments(client, player, GOT_CABBAGES, VarbitID.GARDEN_PATCH_5_VARBIT, VarbitID.GARDEN_PATCH_6_VARBIT, 20);
	}

	private static boolean near(WorldPoint point, Stop stop)
	{
		return point != null && point.getPlane() == 0 && point.distanceTo2D(stop.destination) <= 18;
	}

	private static Crop flower(int value)
	{
		if (value == 12) return Crop.READY;
		if (value >= 137 && value <= 139) return Crop.DISEASED;
		if (value >= 8 && value <= 11 || value >= 72 && value <= 75) return Crop.GROWING;
		return Crop.EMPTY;
	}

	private static Crop allotments(Client client, WorldPoint player, Stop stop, int flagA, int flagB, int cropStart)
	{
		boolean plantedA = client.getVarbitValue(flagA) > 0;
		boolean plantedB = client.getVarbitValue(flagB) > 0;
		if (!plantedA && !plantedB) return Crop.EMPTY;
		if (!near(player, stop)) return Crop.UNKNOWN;
		Crop a = plantedA ? allotment(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_A), cropStart) : Crop.EMPTY;
		Crop b = plantedB ? allotment(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_B), cropStart) : Crop.EMPTY;
		return a.ordinal() >= b.ordinal() ? a : b;
	}

	private static Crop allotment(int value, int cropStart)
	{
		int growth = value - cropStart;
		if (growth >= 4 && growth <= 6) return Crop.READY;
		if (growth >= 129 && growth <= 131) return Crop.DISEASED;
		if (growth >= 0 && growth <= 3 || growth >= 64 && growth <= 67) return Crop.GROWING;
		return Crop.EMPTY;
	}

	boolean planted(Plot plot) { return plots.get(plot) >= 4; }
	boolean grown() { return plots.entrySet().stream().allMatch(plot -> plot.getValue() >= plot.getKey().ripe); }
	boolean needsCompost(Plot plot) { return plots.get(plot) == 0; }
	boolean owns(int item) { return owns.test(item); }
	boolean needsMarigold() { return elstan < 4; }

	private boolean confirmedMissing(int item, int quantity)
	{
		return items != null && (!items.bankAccess || items.bank.isPresent()) && items.carried(item) + items.banked(item) < quantity;
	}

	boolean hasRing()
	{
		return owns.test(ItemID.RING_OF_CHAROS) || owns.test(ItemID.RING_OF_CHAROS_UNLOCKED);
	}

	boolean ringMissing()
	{
		return !ringInWell && !hasRing() && confirmedMissing(ItemID.RING_OF_CHAROS_UNLOCKED, 1);
	}

	Stop activeStatue()
	{
		return trolley == 2 && !kingPlaced ? GOT_KING_PLACE : trolley == 1 && !saradominPlaced ? GOT_SARA_PLACE : null;
	}

	private List<Stop> elstan()
	{
		if (elstan >= 4) return lost(Plot.DELPHINIUM) ? List.of(GOT_DELPHINIUMS) : List.of();
		if (elstan == 3) return List.of(GOT_DELPHINIUMS);
		if (elstan == 0) return List.of(GOT_ELSTAN, GOT_MARIGOLD, GOT_PICK_MARIGOLD, GOT_DELPHINIUMS);
		if (elstan == 1 || marigold == Crop.EMPTY) return List.of(GOT_MARIGOLD, GOT_PICK_MARIGOLD, GOT_DELPHINIUMS);
		if (marigold == Crop.DISEASED) return List.of(GOT_CURE_MARIGOLD, GOT_PICK_MARIGOLD, GOT_DELPHINIUMS);
		return marigold == Crop.GROWING ? List.of() : List.of(GOT_PICK_MARIGOLD, GOT_DELPHINIUMS);
	}

	private static List<Stop> field(int progress, Crop crop, boolean lostSeeds, Stop intro, Stop sow, Stop cure, Stop reward)
	{
		if (progress >= 3) return lostSeeds ? List.of(reward) : List.of();
		if (progress == 0) return List.of(intro, sow, reward);
		if (progress == 2 || crop == Crop.READY || crop == Crop.UNKNOWN) return List.of(reward);
		if (crop == Crop.EMPTY) return List.of(sow, reward);
		return crop == Crop.DISEASED ? List.of(cure, reward) : List.of();
	}

	boolean lost(Plot plot)
	{
		return !planted(plot) && confirmedMissing(plot.seed, plot.quantity);
	}

	private boolean rosesMissing()
	{
		return List.of(Plot.PINK_ROSE, Plot.RED_ROSE, Plot.WHITE_ROSE).stream()
			.anyMatch(plot -> !planted(plot) && (items == null || items.carried(plot.seed) + items.banked(plot.seed) < plot.quantity));
	}

	private List<Stop> roses()
	{
		var lane = new ArrayList<Stop>();
		if (rosesMissing())
		{
			if (althric == 0) lane.add(GOT_ALTHRIC);
			if (althric < 2 && !ringInWell && (hasRing() || althric == 0 || !ringMissing())) lane.add(GOT_WELL);
			lane.add(GOT_ROSES);
		}
		if (ringInWell || lane.contains(GOT_WELL)) lane.add(GOT_FISH);
		return lane;
	}

	private List<Stop> tree()
	{
		if (planted(Plot.TREE)) return List.of();
		if (owns.test(Plot.TREE.seed)) return List.of(GOT_TREE);
		if (owns.test(ItemID.GARDEN_WHITE_TREE_PLANTPOT_SHOOT_WATERED)) return List.of();
		if (owns.test(ItemID.GARDEN_WHITE_TREE_PLANTPOT_SHOOT)) return List.of(GOT_WATER, GOT_TREE);
		if (owns.test(ItemID.GARDEN_WHITE_TREE_SHOOT)) return List.of(GOT_POT, GOT_WATER, GOT_TREE);
		return dantaera == 0 ? List.of(GOT_DANTAERA, GOT_SHOOT, GOT_POT, GOT_WATER, GOT_TREE)
			: List.of(GOT_SHOOT, GOT_POT, GOT_WATER, GOT_TREE);
	}

	private List<Stop> vines()
	{
		if (bernald >= 5) return lost(Plot.VINE) ? List.of(GOT_VINE_SEEDS) : List.of();
		if (bernald == 4) return List.of(GOT_VINE_SEEDS);
		if (bernald == 3) return owns.test(ItemID.PLANT_CURE_STRONG) ? List.of(GOT_VINE_CURE, GOT_VINE_SEEDS)
			: List.of(GOT_MIX_CURE, GOT_VINE_CURE, GOT_VINE_SEEDS);
		if (bernald == 2) return List.of(GOT_ALAIN, GOT_MIX_CURE, GOT_VINE_CURE, GOT_VINE_SEEDS);
		if (bernald == 1) return List.of(GOT_FIRST_CURE, GOT_ALAIN, GOT_MIX_CURE, GOT_VINE_CURE, GOT_VINE_SEEDS);
		return List.of(GOT_BERNALD, GOT_FIRST_CURE, GOT_ALAIN, GOT_MIX_CURE, GOT_VINE_CURE, GOT_VINE_SEEDS);
	}

	private List<Stop> statues()
	{
		if (kingPlaced && saradominPlaced) return List.of();
		var lane = new ArrayList<Stop>();
		if (activeStatue() != null) lane.add(activeStatue());
		else if (!owns.test(ItemID.GARDEN_TROLLEY_OBJ)) lane.add(GOT_TROLLEY);
		if (!kingPlaced && !lane.contains(GOT_KING_PLACE)) lane.addAll(List.of(GOT_KING_LOAD, GOT_KING_PLACE));
		if (!saradominPlaced && !lane.contains(GOT_SARA_PLACE)) lane.addAll(List.of(GOT_SARA_LOAD, GOT_SARA_PLACE));
		return lane;
	}

	void addLanes(List<List<Stop>> chains, Map<Stop, Set<Stop>> requires, Map<Stop, String> blocked, Set<Stop> skipped)
	{
		var roseLane = roses();
		boolean restoreBeforeRoses = ringMissing() && (althric == 0 || !rosesMissing());
		boolean ringReady = !ringMissing() && !ringInWell;
		Stop ringDependency = ringMissing() ? GOT_REPLACE_RING : ringInWell ? GOT_FISH : null;
		boolean rosesAdded = add(chains, requires, blocked, skipped, roseLane,
			restoreBeforeRoses ? Set.of(GOT_REPLACE_RING) : Set.of());
		if (ringMissing())
			ringReady = add(chains, requires, blocked, skipped, List.of(GOT_REPLACE_RING),
				restoreBeforeRoses || roseLane.isEmpty() ? Set.of() : Set.of(GOT_ROSES));
		if (ringInWell) ringReady = rosesAdded;
		var ring = ringDependency == null ? Set.<Stop>of() : Set.of(ringDependency);

		var elstanLane = elstan();
		var lyraLane = field(lyra, onions, lost(Plot.PINK_ORCHID) || lost(Plot.YELLOW_ORCHID),
			GOT_LYRA, GOT_ONIONS, GOT_CURE_ONIONS, GOT_ORCHIDS);
		var kragenLane = field(kragen, cabbages, lost(Plot.SNOWDROP),
			GOT_KRAGEN, GOT_CABBAGES, GOT_CURE_CABBAGES, GOT_SNOWDROPS);
		var vineLane = vines();
		var treeLane = tree();
		var pendingChecks = new TreeMap<Stop, List<Stop>>();
		if (elstan == 2 && marigold == Crop.UNKNOWN && elstanLane.contains(GOT_PICK_MARIGOLD))
			pendingChecks.put(GOT_DELPHINIUMS, elstanLane);
		if (lyra == 1 && onions == Crop.UNKNOWN) pendingChecks.put(GOT_ORCHIDS, lyraLane);
		if (kragen == 1 && cabbages == Crop.UNKNOWN) pendingChecks.put(GOT_SNOWDROPS, kragenLane);
		boolean growing = elstan == 2 && marigold == Crop.GROWING && elstanLane.isEmpty()
			|| lyra == 1 && onions == Crop.GROWING || kragen == 1 && cabbages == Crop.GROWING;
		if (elstan == 2 && marigold == Crop.GROWING && elstanLane.isEmpty()) blocked.put(GOT_DELPHINIUMS, "Elstan’s marigold is growing.");
		if (lyra == 1 && onions == Crop.GROWING) blocked.put(GOT_ORCHIDS, "Lyra’s onions are growing.");
		if (kragen == 1 && cabbages == Crop.GROWING) blocked.put(GOT_SNOWDROPS, "Kragen’s cabbages are growing.");

		var plantingInputs = new TreeSet<Stop>();
		var beforeWell = new TreeSet<Stop>();
		boolean seedsReachable = rosesAdded && !growing;
		if (rosesAdded && roseLane.contains(GOT_ROSES)) plantingInputs.add(GOT_ROSES);
		for (var lane : List.of(elstanLane, lyraLane, kragenLane, vineLane))
		{
			if (lane.isEmpty() || pendingChecks.containsValue(lane)) continue;
			Stop end = lane.get(lane.size() - 1);
			Stop first = lane.get(0);
			boolean needsRing = first == GOT_ELSTAN || first == GOT_LYRA || first == GOT_KRAGEN || first == GOT_BERNALD;
			if (needsRing && !ringReady || !add(chains, requires, blocked, skipped, lane, needsRing ? ring : Set.of()))
				seedsReachable = false;
			else
			{
				plantingInputs.add(end);
				if (needsRing) beforeWell.add(first);
			}
		}
		var checkAfter = new TreeSet<>(plantingInputs);
		if (!treeLane.isEmpty() && (treeLane.get(0) != GOT_DANTAERA || ringReady)
			&& add(chains, requires, blocked, skipped, treeLane, treeLane.get(0) == GOT_DANTAERA ? ring : Set.of()))
		{
			if (treeLane.contains(GOT_WATER)) checkAfter.add(GOT_WATER);
			if (treeLane.contains(GOT_DANTAERA)) beforeWell.add(GOT_DANTAERA);
		}
		if (ringDependency == null && roseLane.contains(GOT_WELL) && !beforeWell.isEmpty())
			requires.put(GOT_WELL, Set.copyOf(beforeWell));
		for (var check : pendingChecks.entrySet())
		{
			if (add(chains, requires, blocked, skipped, check.getValue(), checkAfter)) plantingInputs.add(check.getKey());
			else seedsReachable = false;
		}
		if (treeLane.isEmpty() && !planted(Plot.TREE)) blocked.put(GOT_TREE, "Wait for the watered cutting to become a sapling.");
		boolean otherPlotsPlanted = plots.entrySet().stream().allMatch(plot -> plot.getKey() == Plot.TREE || plot.getValue() >= 4);
		if (!otherPlotsPlanted && seedsReachable)
			add(chains, requires, blocked, skipped, List.of(GOT_PLANT), plantingInputs);

		var plantFirst = new TreeSet<Stop>();
		if (!otherPlotsPlanted && has(chains, GOT_PLANT)) plantFirst.add(GOT_PLANT);
		if (!planted(Plot.TREE) && has(chains, GOT_TREE)) plantFirst.add(GOT_TREE);
		var statueLane = statues();
		boolean statuesAdded = add(chains, requires, blocked, skipped, statueLane, activeStatue() == null ? plantFirst : Set.of());
		if (!grown())
		{
			blocked.put(GOT_REVIEW, "The palace garden needs all nine plants fully grown before Ellamaria can review it.");
			blocked.put(GOT_FINISH, "Finish growing the palace garden first.");
			return;
		}
		if (statuesAdded && ringReady)
		{
			var done = new TreeSet<Stop>();
			if (!statueLane.isEmpty()) done.add(statueLane.get(statueLane.size() - 1));
			done.addAll(ring);
			add(chains, requires, blocked, skipped, List.of(GOT_REVIEW, GOT_FINISH), done);
		}
	}

	private static boolean has(List<List<Stop>> chains, Stop stop)
	{
		return chains.stream().anyMatch(chain -> chain.contains(stop));
	}

	private static boolean add(List<List<Stop>> chains, Map<Stop, Set<Stop>> requires, Map<Stop, String> blocked,
		Set<Stop> skipped, List<Stop> lane, Set<Stop> dependencies)
	{
		if (lane.isEmpty()) return true;
		int next = 0;
		while (next < lane.size() && !skipped.contains(lane.get(next))) next++;
		if (next > 0)
		{
			chains.add(List.copyOf(lane.subList(0, next)));
			if (!dependencies.isEmpty()) requires.put(lane.get(0), Set.copyOf(dependencies));
		}
		if (next == lane.size()) return true;
		blocked.put(lane.get(lane.size() - 1), "Restore the skipped garden checkpoint to finish this task.");
		return false;
	}
}
