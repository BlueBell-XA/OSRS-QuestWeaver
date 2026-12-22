package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class JourneyProgress
{
	static final WorldPoint AUGUSTE = new WorldPoint(2809, 3354, 0);
	static final List<Integer> SAPLINGS = List.of(ItemID.ZEP_PLANTPOT_WILLOW_SAPLING, ItemID.PLANTPOT_WILLOW_SAPLING);
	static final List<Integer> SECATEURS = List.of(ItemID.SECATEURS, ItemID.FAIRY_ENCHANTED_SECATEURS);
	static final List<Integer> CANDLES = List.of(ItemID.UNLIT_CANDLE, ItemID.UNLIT_BLACK_CANDLE);

	enum Patch
	{
		TAVERLEY("Taverley", 2678, new WorldPoint(2936, 3438, 0)),
		FALADOR("Falador Park", 2679, new WorldPoint(3002, 3373, 0)),
		LUMBRIDGE("Lumbridge Castle", 2681, new WorldPoint(3193, 3229, 0)),
		VARROCK("Varrock Palace", 11957, new WorldPoint(3228, 3458, 0)),
		GNOME("Gnome Stronghold", 2687, new WorldPoint(2436, 3419, 0));

		final String name;
		final int varbit;
		final WorldPoint point;

		Patch(String name, int varbit, WorldPoint point)
		{
			this.name = name;
			this.varbit = varbit;
			this.point = point;
		}
	}

	static final class PatchState
	{
		final int raw;
		final long minute;

		PatchState(int raw, long minute)
		{
			this.raw = raw;
			this.minute = minute;
		}

		boolean growing() { return raw >= 15 && raw <= 21; }
		boolean ready() { return raw == 22 || raw >= 192 && raw <= 197; }
		boolean willow() { return growing() || ready() || raw == 23 || diseased(); }
		boolean empty() { return raw >= 0 && raw <= 3; }
		boolean diseased() { return raw >= 80 && raw <= 84 || raw == 86; }
		boolean dead() { return raw >= 144 && raw <= 148 || raw == 150; }

		long waitMinutes(long now)
		{
			// A new observation is a reference point for a recheck, rather than the exact farming tick.
			int checkAfter = growing() ? 40 : raw == 23 ? 30 : 0;
			return Math.max(0, checkAfter - Math.max(0, now - minute));
		}
	}

	final int stage;
	final int branches;
	final int sandbags;
	final boolean wantsSand, wantsSilk, wantsRed, wantsYellow, wantsBowl, flying, ironman;
	final Patch patch;
	final PatchState tree;
	final long waitMinutes;
	private final boolean hasStructure, hasBalloon, hasSapling;

	JourneyProgress(Client client, ConfigManager config, int stage, WorldPoint player, IntUnaryOperator owned,
		boolean ironman, long minute)
	{
		this.stage = stage;
		this.ironman = ironman;
		branches = Math.max(0, 12 - owned.applyAsInt(ItemID.WILLOW_BRANCH));
		sandbags = Math.min(8, owned.applyAsInt(ItemID.ZEP_SANDBAG));
		wantsSand = stage < 80 && client.getVarbitValue(VarbitID.ZEP_SANDBAGS) == 0;
		wantsSilk = stage < 80 && client.getVarbitValue(VarbitID.ZEP_SILK) == 0;
		wantsRed = stage < 80 && client.getVarbitValue(VarbitID.ZEP_RDYE) == 0;
		wantsYellow = stage < 80 && client.getVarbitValue(VarbitID.ZEP_YDYE) == 0;
		wantsBowl = stage < 80 && client.getVarbitValue(VarbitID.ZEP_BOWL) == 0;
		flying = stage == 90 && flightControls(client);
		hasStructure = owned.applyAsInt(ItemID.ZEP_TEST_BALLOON_STRUC) > 0;
		hasBalloon = owned.applyAsInt(ItemID.ZEP_TEST_BALLOON) > 0;
		hasSapling = SAPLINGS.stream().anyMatch(item -> owned.applyAsInt(item) > 0);
		var seen = stage >= 60 && stage < 90 && branches > 0 && ironman ? observePatches(client, config, player, minute)
			: new EnumMap<Patch, PatchState>(Patch.class);
		patch = choosePatch(seen, player, minute);
		tree = seen.get(patch);
		waitMinutes = tree == null ? 0 : tree.waitMinutes(minute);
	}

	static long nowMinute()
	{
		return Instant.now().getEpochSecond() / 60;
	}

	static boolean flightControls(Client client)
	{
		var controls = client.getWidget(471, 1);
		return controls != null && !controls.isHidden() && controls.getText() != null
			&& controls.getText().contains("Balloon Controls");
	}

	private static Map<Patch, PatchState> observePatches(Client client, ConfigManager config, WorldPoint player, long minute)
	{
		var results = new EnumMap<Patch, PatchState>(Patch.class);
		for (Patch patch : Patch.values())
		{
			String key = "journeyWillow" + patch.name();
			PatchState previous = config == null || config.getRSProfileKey() == null ? null
				: decode(config.getRSProfileConfiguration("questweaver", key));
			if (player != null && player.getPlane() == 0 && player.distanceTo2D(patch.point) <= 14)
			{
				int raw = client.getVarbitValue(patch.varbit);
				if (previous == null || previous.raw != raw || previous.minute > minute
					|| (previous.growing() || raw == 23) && previous.waitMinutes(minute) == 0)
				{
					previous = new PatchState(raw, minute);
					if (config != null && config.getRSProfileKey() != null)
						config.setRSProfileConfiguration("questweaver", key, raw + "," + minute);
				}
			}
			if (previous != null && previous.minute <= minute) results.put(patch, previous);
		}
		return results;
	}

	private static PatchState decode(String stored)
	{
		if (stored == null) return null;
		String[] values = stored.split(",", 2);
		if (values.length != 2) return null;
		try
		{
			return new PatchState(Integer.parseInt(values[0]), Long.parseLong(values[1]));
		}
		catch (NumberFormatException ignored)
		{
			return null;
		}
	}

	private static Patch choosePatch(Map<Patch, PatchState> seen, WorldPoint player, long minute)
	{
		Comparator<Patch> nearby = Comparator.comparingInt(patch -> player == null ? 0 : player.distanceTo2D(patch.point));
		return seen.keySet().stream().filter(patch -> seen.get(patch).willow())
			.min(Comparator.<Patch>comparingLong(patch -> seen.get(patch).waitMinutes(minute)).thenComparing(nearby))
			.orElseGet(() -> List.of(Patch.values()).stream()
				.filter(patch -> !seen.containsKey(patch) || seen.get(patch).empty() || seen.get(patch).dead())
				.min(nearby).orElse(Patch.TAVERLEY));
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		if (stop == EJ_START) return Map.of(Skill.FIREMAKING, 20, Skill.FARMING, 30, Skill.CRAFTING, 36);
		if (stop == EJ_CANDLE) return Map.of(Skill.CRAFTING, 36);
		if (stop == EJ_PLANT) return Map.of(Skill.FARMING, 30);
		if (stop == EJ_LAUNCH) return Map.of(Skill.FIREMAKING, 20);
		if (stop == EJ_GRAND_TREE) return Map.of(Skill.FIREMAKING, 60);
		return Map.of();
	}

	List<Stop> prefix()
	{
		var route = new ArrayList<Stop>();
		if (stage < 20) route.add(EJ_START);
		if (stage <= 20)
		{
			if (!hasStructure && !hasBalloon) route.add(EJ_STRUCTURE);
			if (!hasBalloon) route.add(EJ_CANDLE);
			route.add(EJ_PROTOTYPE);
		}
		if (stage < 60) route.add(EJ_POTATO);
		if (stage < 70) route.add(EJ_AFTER);
		return route;
	}

	List<Stop> materials()
	{
		if (stage >= 80) return List.of();
		return wantsSand && sandbags < 8 ? List.of(EJ_SAND, EJ_MATERIALS) : List.of(EJ_MATERIALS);
	}

	List<Stop> willow()
	{
		if (stage >= 90 || branches == 0) return List.of();
		if (!ironman) return List.of(EJ_BUY_BRANCHES);
		if (tree == null || tree.empty() || tree.dead())
		{
			var route = new ArrayList<Stop>();
			if (tree == null && stage >= 70 && !hasSapling) route.add(EJ_CHECK_TREE);
			if (tree != null && tree.dead()) route.add(EJ_CLEAR_TREE);
			if (stage >= 70 && !hasSapling) route.add(EJ_SAPLING);
			route.add(EJ_PLANT);
			route.add(EJ_WAIT_TREE);
			route.add(EJ_CHECK_HEALTH);
			route.add(EJ_WAIT_BRANCHES);
			route.add(EJ_PRUNE);
			return route;
		}
		if (tree.diseased()) return List.of(EJ_CURE_TREE, EJ_WAIT_TREE, EJ_CHECK_HEALTH, EJ_WAIT_BRANCHES, EJ_PRUNE);
		if (tree.growing()) return waitMinutes > 0 ? List.of(EJ_WAIT_TREE, EJ_CHECK_HEALTH, EJ_WAIT_BRANCHES, EJ_PRUNE)
			: List.of(EJ_CHECK_HEALTH, EJ_WAIT_BRANCHES, EJ_PRUNE);
		if (tree.raw == 22) return List.of(EJ_CHECK_HEALTH, EJ_WAIT_BRANCHES, EJ_PRUNE);
		if (tree.raw == 23 && waitMinutes > 0) return List.of(EJ_WAIT_BRANCHES, EJ_PRUNE);
		if (!tree.willow()) return List.of(EJ_CHECK_TREE);
		return List.of(EJ_PRUNE);
	}

	List<Stop> suffix()
	{
		var route = new ArrayList<Stop>();
		if (stage < 90) route.add(EJ_BASKET);
		if (stage < 100)
		{
			if (!flying) route.add(EJ_LAUNCH);
			route.add(EJ_FLIGHT);
		}
		route.add(EJ_FINISH);
		return route;
	}

	static boolean atTree(Stop stop)
	{
		return stop == EJ_CHECK_TREE || stop == EJ_CLEAR_TREE || stop == EJ_PLANT || stop == EJ_CHECK_HEALTH
			|| stop == EJ_CURE_TREE || stop == EJ_PRUNE;
	}
}
