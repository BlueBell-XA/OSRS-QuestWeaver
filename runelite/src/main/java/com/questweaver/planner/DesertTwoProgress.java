package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.requirements.util.Spellbook;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Live phase evidence for the vault, research, four independent expeditions and final gauntlet. */
final class DesertTwoProgress
{
	static final Map<Skill, Integer> START_LEVELS = Map.of(Skill.MAGIC, 75, Skill.FIREMAKING, 75,
		Skill.THIEVING, 70, Skill.HERBLORE, 62, Skill.RUNECRAFT, 60, Skill.CONSTRUCTION, 60);
	static final List<Stop> TOTEMS = List.of(DT2_BLOOD, DT2_SHADOW, DT2_SMOKE, DT2_ICE);
	static final List<Integer> MEDALLIONS = List.of(ItemID.DT2_MEDALLION_VARDORVIS, ItemID.DT2_MEDALLION_PERSERIYA,
		ItemID.DT2_MEDALLION_SUCELLUS, ItemID.DT2_MEDALLION_WHISPERER);

	enum Expedition
	{
		VARDORVIS("DT2_V_", VarbitID.DT2_STRANGLEWOOD, 56, DT2_V_RETURN),
		LEVIATHAN("DT2_L_", VarbitID.DT2_SCAR, 50, DT2_L_RETURN),
		DUKE("DT2_D_", VarbitID.DT2_GHORROCK, 70, DT2_D_RETURN),
		WHISPERER("DT2_W_", VarbitID.DT2_LASSAR, 48, DT2_W_RETURN);

		final String prefix;
		final int journal;
		final int placed;
		final Stop handIn;

		Expedition(String prefix, int journal, int placed, Stop handIn)
		{
			this.prefix = prefix;
			this.journal = journal;
			this.placed = placed;
			this.handIn = handIn;
		}
	}

	private final Client client;
	private final WorldPoint player;
	private final IntPredicate owns;
	final int phase;
	private final boolean ancient;

	DesertTwoProgress(Client client, WorldPoint player, int phase, IntPredicate owns)
	{
		this.client = client;
		this.player = player;
		this.phase = phase;
		this.owns = owns;
		ancient = client.getVarbitValue(VarbitID.SPELLBOOK) == Spellbook.ANCIENT.getId();
	}

	static List<Stop> catalogue()
	{
		return Arrays.stream(Stop.values()).filter(stop -> stop.quest == QuestHelperQuest.DESERT_TREASURE_II)
			.collect(java.util.stream.Collectors.toList());
	}

	static Expedition expedition(Stop stop)
	{
		for (var expedition : Expedition.values())
			if (stop.name().startsWith(expedition.prefix)) return expedition;
		return null;
	}

	List<Stop> opening()
	{
		var result = new ArrayList<Stop>();
		if (phase < 4)
		{
			if (!ancient) result.add(DT2_BOOK);
			result.add(DT2_START);
		}
		before(result, phase, 6, DT2_ASGARNIA);
		if (phase < 8)
		{
			if (!flag(VarbitID.DT2_VAULT_PLAQUE)) result.add(DT2_PLAQUE);
			if (!flag(VarbitID.DT2_VAULT_STATUE_VARDORVIS)) result.add(DT2_STATUE_V);
			if (!flag(VarbitID.DT2_VAULT_STATUE_WHISPERER)) result.add(DT2_STATUE_W);
			if (!flag(VarbitID.DT2_VAULT_STATUE_SUCELLUS)) result.add(DT2_STATUE_D);
			if (!flag(VarbitID.DT2_VAULT_STATUE_PERSERIYA)) result.add(DT2_STATUE_L);
		}
		before(result, phase, 10, DT2_REPORT);
		before(result, phase, 12, DT2_BALANDO);
		if (phase < 42 && !(inDigsite(player) || inWarRoom(player))) result.add(DT2_WINCH);
		before(result, phase, 18, DT2_BANIKAN);
		if (phase < 20)
		{
			if (!ItemCollections.PICKAXES.getItems().stream().anyMatch(owns::test))
				result.add(DT2_PICKAXE);
			result.add(DT2_MINE);
		}
		before(result, phase, 24, DT2_GUARDIAN);
		before(result, phase, 28, DT2_BANIKAN_DOWN);
		before(result, phase, 30, DT2_GOLEM);
		if (phase < 32)
		{
			var totems = remainingTotems();
			if (!ancient && phase >= 4 && !totems.isEmpty()) result.add(DT2_BOOK);
			result.addAll(totems);
			if (!owns.test(ItemID.DT2_CHARGED_CELL))
			{
				if (!owns.test(ItemID.DT2_UNCHARGED_CELL)) result.add(DT2_CELLS);
				result.add(DT2_IMBUE);
			}
			result.add(DT2_CHARGE);
		}
		before(result, phase, 34, DT2_PUZZLE);
		before(result, phase, 36, DT2_OPERATE);
		if (phase < 38)
		{
			if (value(VarbitID.DT2_WAR_ROOM_SEARCH_VARDORVIS) < 2) result.add(DT2_RECORD_V);
			if (value(VarbitID.DT2_WAR_ROOM_SEARCH_PERSERIYA) < 2) result.add(DT2_RECORD_L);
			if (value(VarbitID.DT2_WAR_ROOM_SEARCH_SUCELLUS) < 2) result.add(DT2_RECORD_D);
			if (value(VarbitID.DT2_WAR_ROOM_SEARCH_WHISPERER) < 2) result.add(DT2_RECORD_W);
		}
		before(result, phase, 42, DT2_FROST);
		return result;
	}

	List<Stop> remainingTotems()
	{
		var result = new ArrayList<Stop>();
		if (phase >= 32) return result;
		if (!flag(VarbitID.DT2_WAR_ROOM_BLOOD_TOTEM)) result.add(DT2_BLOOD);
		if (!flag(VarbitID.DT2_WAR_ROOM_SHADOW_TOTEM)) result.add(DT2_SHADOW);
		if (!flag(VarbitID.DT2_WAR_ROOM_SMOKE_TOTEM)) result.add(DT2_SMOKE);
		if (!flag(VarbitID.DT2_WAR_ROOM_ICE_TOTEM)) result.add(DT2_ICE);
		return result;
	}

	List<Stop> branch(Expedition expedition)
	{
		int progress = value(expedition.journal);
		if (phase >= 86 || progress >= expedition.placed) return List.of();
		var result = new ArrayList<Stop>();
		switch (expedition)
		{
			case VARDORVIS: vardorvis(result, progress); break;
			case LEVIATHAN: leviathan(result, progress); break;
			case DUKE: duke(result, progress); break;
			case WHISPERER: whisperer(result, progress); break;
		}
		result.add(expedition.handIn);
		return result;
	}

	private void vardorvis(List<Stop> result, int progress)
	{
		before(result, progress, 4, DT2_V_ELISSA);
		before(result, progress, 6, DT2_V_BARUS);
		if (progress < 8 || progress < 10 && !owns.test(ItemID.DT2_KASONDE_POTION)) result.add(DT2_V_NOTE);
		before(result, progress, 10, DT2_V_DRINK);
		before(result, progress, 16, DT2_V_BOAT);
		before(result, progress, 18, DT2_V_KASONDE);
		before(result, progress, 22, DT2_V_DEFEND);
		before(result, progress, 24, DT2_V_REPORT);
		if (progress < 34)
		{
			if (value(VarbitID.DT2_STRANGLEWOOD_INGREDIENT_1) < 2) result.add(DT2_V_HERB);
			if (!flag(VarbitID.DT2_STRANGLEWOOD_INGREDIENT_2)) result.add(DT2_V_BERRY);
			result.add(DT2_V_DEFEND_HERB);
		}
		before(result, progress, 38, DT2_V_SERUM);
		before(result, progress, 42, DT2_V_BOSS);
		before(result, progress, 48, DT2_V_KEY);
		before(result, progress, 50, DT2_V_FIGHT_K);
		before(result, progress, 54, DT2_V_MEDALLION);
	}

	private void leviathan(List<Stop> result, int progress)
	{
		before(result, progress, 4, DT2_L_TEMPLE);
		before(result, progress, 8, DT2_L_DEMONS);
		before(result, progress, 14, DT2_L_PERSTEN);
		scarRoom(result, progress, 18, 20, DT2_L_TABLET1, DT2_L_TETHER, DT2_L_CATALYST, DT2_L_GROWTH, DT2_L_BOAT1);
		scarRoom(result, progress, 26, 28, DT2_L_TABLET2, DT2_L_AXON, DT2_L_NERVES, DT2_L_SUMMON, DT2_L_BOAT2);
		scarRoom(result, progress, 34, 36, DT2_L_TABLET3, DT2_L_MEMORY, DT2_L_LEECH, DT2_L_TREE, DT2_L_BOAT3);
		before(result, progress, 38, DT2_L_READY);
		before(result, progress, 42, DT2_L_BOSS);
		before(result, progress, 48, DT2_L_MEDALLION);
	}

	private void scarRoom(List<Stop> result, int progress, int tabletRead, int roomDone,
		Stop tablet, Stop first, Stop second, Stop third, Stop boat)
	{
		if (progress >= roomDone) return;
		boolean solving = progress >= tabletRead;
		if (!solving) result.add(tablet);
		// The client reuses these flags across the three rooms. Read them only for the active room.
		if (!solving || !flag(VarbitID.DT2_SCAR_MAZE_CHALLENGE_1_DONE)) result.add(first);
		if (!solving || !flag(VarbitID.DT2_SCAR_MAZE_CHALLENGE_2_DONE)) result.add(second);
		if (!solving || !flag(VarbitID.DT2_SCAR_MAZE_CHALLENGE_3_DONE)) result.add(third);
		result.add(boat);
	}

	private void duke(List<Stop> result, int progress)
	{
		if (progress < 10 && !inPrison(player))
		{
			if (!inGhorrock(player)) result.add(DT2_D_WEISS);
			result.add(DT2_D_PRISON);
		}
		before(result, progress, 20, DT2_D_CELL);
		before(result, progress, 24, DT2_D_GATE);
		if (progress < 50)
		{
			if (!owns.test(ItemID.DT2_GHORROCK_DIAMOND_KEY))
			{
				if (!owns.test(ItemID.DT2_GHORROCK_RUBY_KEY))
				{
					if (!owns.test(ItemID.DT2_GHORROCK_SAPPHIRE_KEY)) result.add(DT2_D_SAPPHIRE);
					if (!owns.test(ItemID.DT2_GHORROCK_EMERALD_KEY)) result.add(DT2_D_EMERALD);
					result.add(DT2_D_RUBY);
				}
				result.add(DT2_D_DIAMOND);
			}
			result.add(DT2_D_RECORDS);
		}
		before(result, progress, 54, DT2_D_FIREWORK);
		before(result, progress, 58, DT2_D_JHALLAN);
		before(result, progress, 64, DT2_D_BOSS);
		if (!owns.test(ItemID.DT2_MEDALLION_SUCELLUS)) result.add(DT2_D_MEDALLION);
	}

	private void whisperer(List<Stop> result, int progress)
	{
		before(result, progress, 4, DT2_W_CAMDOZAAL);
		before(result, progress, 6, DT2_W_ROPE);
		if (progress < 16)
		{
			if (!flag(VarbitID.DT2_LASSAR_SHADOW_BLOCKER_SCHEMATIC)) result.add(DT2_W_BLOCKER);
			result.add(DT2_W_KETLA);
		}
		if (progress < 26)
		{
			if (!flag(VarbitID.DT2_LASSAR_SHADOW_TORCH_T1_SCHEMATIC)) result.add(DT2_W_TORCH);
			if (!flag(VarbitID.DT2_LASSAR_REVITALISING_IDOL_SCHEMATIC)) result.add(DT2_W_IDOL);
			if (!flag(VarbitID.DT2_LASSAR_SHADOW_TORCH_T2_SCHEMATIC)) result.add(DT2_W_SUPERIOR);
			if (!flag(VarbitID.DT2_LASSAR_ANIMA_PORTAL_SCHEMATIC)) result.add(DT2_W_ANIMA);
		}
		before(result, progress, 28, DT2_W_PERFECT);
		if (!flag(VarbitID.DT2_LASSAR_SHADOW_TORCH_T3_SCHEMATIC) && progress < 42) result.add(DT2_W_VISION);
		before(result, progress, 44, DT2_W_BOSS);
		if (!owns.test(ItemID.DT2_MEDALLION_WHISPERER)) result.add(DT2_W_MEDALLION);
	}

	List<Stop> closing()
	{
		var result = new ArrayList<Stop>();
		before(result, phase, 88, DT2_AMBUSH);
		if (phase < 92)
		{
			if (!flag(VarbitID.DT2_HIDEOUT_GATE_UNLOCKED))
			{
				if (!owns.test(ItemID.DT2_PURSUER_HAIRCLIP)) result.add(DT2_HAIRPIN);
				result.add(DT2_CELL);
			}
			if (phase < 88 || flag(VarbitID.HOLDING_INVENTORY_LOCATION)) result.add(DT2_GEAR);
			result.add(DT2_ALTAR);
		}
		before(result, phase, 94, DT2_STRANGER);
		if (phase < 98 && (phase < 94 || MEDALLIONS.stream().noneMatch(owns::test))) result.add(DT2_FINAL_MED);
		if (phase < 112 && !inFinalRoom(player)) result.add(DT2_DESCEND);
		before(result, phase, 112, DT2_WIGHTS);
		result.add(DT2_FINISH);
		result.add(DT2_LAMPS);
		return result;
	}

	void addLanes(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires, Set<Stop> skipped)
	{
		var opening = opening();
		LumbridgeTrip.addRemaining(chains, opening, skipped);
		if (opening.stream().anyMatch(skipped::contains))
		{
			blocked.put(DT2_FINISH, "Restore the skipped vault or Digsite research checkpoint.");
			return;
		}

		var handIns = new TreeSet<Stop>();
		for (var expedition : Expedition.values())
		{
			var branch = branch(expedition);
			if (branch.isEmpty()) continue;
			LumbridgeTrip.addRemaining(chains, branch, skipped);
			if (!opening.isEmpty() && !skipped.contains(branch.get(0))) requires.put(branch.get(0), Set.of(DT2_FROST));
			if (branch.stream().noneMatch(skipped::contains)) handIns.add(expedition.handIn);
			else blocked.put(DT2_FINISH, "Restore the skipped medallion expedition before returning to the vault.");
		}
		if (blocked.containsKey(DT2_FINISH)) return;
		var closing = closing();
		LumbridgeTrip.addRemaining(chains, closing, skipped);
		if (!handIns.isEmpty() && !skipped.contains(closing.get(0))) requires.put(closing.get(0), Set.copyOf(handIns));
	}

	List<Stop> remaining()
	{
		var result = opening();
		for (var expedition : Expedition.values()) result.addAll(branch(expedition));
		result.addAll(closing());
		return result;
	}

	private static void before(List<Stop> route, int value, int threshold, Stop stop)
	{
		if (value < threshold) route.add(stop);
	}

	private int value(int varbit)
	{
		return client.getVarbitValue(varbit);
	}

	private boolean flag(int varbit)
	{
		return value(varbit) > 0;
	}

	boolean insideFor(Stop stop)
	{
		if (stop == DT2_BOOK || stop == DT2_V_DRINK) return false;
		if (inVault(player)) return inVault(stop.destination) || stop == DT2_DESCEND;
		if (inWarRoom(player) || inDigsite(player)) return inWarRoom(stop.destination) || inDigsite(stop.destination) || stop == DT2_WINCH;
		if (inHideout(player)) return inHideout(stop.destination) || stop == DT2_STRANGER;
		if (inFinalRoom(player)) return inFinalRoom(stop.destination);
		var branch = expedition(stop);
		return branch != null && region(player) == branch && stop != branch.handIn;
	}

	boolean travellingToWeiss(Stop stop)
	{
		return expedition(stop) == Expedition.DUKE && stop != DT2_D_RETURN && player != null
			&& !(WeissProgress.inWeiss(player) || inGhorrock(player) || inPrison(player));
	}

	private static Expedition region(WorldPoint point)
	{
		if (in(point, 1087, 3264, 1261, 3458) || in(point, 1160, 9740, 1210, 9780)
			|| in(point, 1177, 9810, 1190, 9846)) return Expedition.VARDORVIS;
		if (in(point, 2006, 6424, 2065, 6448) || in(point, 2175, 6400, 2244, 6467)
			|| in(point, 1725, 6400, 1794, 6467) || in(point, 1856, 6400, 1926, 6467)
			|| in(point, 2060, 6356, 2110, 6388)) return Expedition.LEVIATHAN;
		if (inGhorrock(point) || inPrison(point)) return Expedition.DUKE;
		if (in(point, 2558, 6269, 2755, 6475) || in(point, 2284, 6262, 2501, 6476)
			|| in(point, 2750, 6270, 2815, 6340) || in(point, 3222, 6294, 3239, 6313)) return Expedition.WHISPERER;
		return null;
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inVault(point) || inFinalRoom(point)) return DT2_START.destination;
		if (inDigsite(point) || inWarRoom(point)) return DT2_WINCH.destination;
		if (inHideout(point)) return DT2_STRANGER.destination;
		var branch = region(point);
		if (point == null || point.getY() < 6000 || branch == null) return point;
		switch (branch)
		{
			case VARDORVIS: return DT2_V_KASONDE.destination;
			case LEVIATHAN: return DT2_L_TEMPLE.destination;
			case DUKE: return DT2_D_WEISS.destination;
			case WHISPERER: return DT2_W_CAMDOZAAL.destination;
			default: return point;
		}
	}

	private static boolean inVault(WorldPoint point)
	{
		return point != null && point.getPlane() == 1
			&& (in(point, 3925, 9620, 3949, 9643) || in(point, 3159, 6421, 3181, 6442));
	}

	private static boolean inDigsite(WorldPoint point) { return in(point, 3400, 9800, 3419, 9824); }
	private static boolean inWarRoom(WorldPoint point) { return in(point, 2767, 6425, 2807, 6459); }
	private static boolean inHideout(WorldPoint point) { return in(point, 3082, 9243, 3122, 9271); }
	private static boolean inFinalRoom(WorldPoint point) { return in(point, 3275, 6397, 3314, 6463); }
	private static boolean inPrison(WorldPoint point)
	{
		return in(point, 2872, 6334, 3009, 6463) || in(point, 3010, 6414, 3069, 6461)
			|| in(point, 3035, 6364, 3044, 6373);
	}
	private static boolean inGhorrock(WorldPoint point)
	{
		return in(point, 2825, 10323, 2860, 10355) || in(point, 2890, 10290, 2936, 10360);
	}

	private static boolean in(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && LunarProgress.in(point, west, south, east, north);
	}
}
