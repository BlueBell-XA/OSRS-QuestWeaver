package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Quest flags and stored items that distinguish re-entry and partial progress within a journal stage. */
final class GuthixProgress
{
	static final WorldPoint MOVARIO_ENTRY = new WorldPoint(2519, 3249, 0);
	static final WorldPoint FORTRESS_ENTRY = new WorldPoint(3016, 3514, 0);
	static final WorldPoint CHASM_SURFACE = new WorldPoint(3169, 3173, 0);
	static final WorldPoint SARIM = new WorldPoint(3014, 3258, 0);
	static final WorldPoint DRAYNOR = new WorldPoint(3085, 3243, 0);
	static final WorldPoint FALADOR = new WorldPoint(2989, 3342, 0);
	static final List<Integer> SQUALL_ROBES = List.of(ItemID.WGS_DARK_SQUALL_HOOD,
		ItemID.WGS_DARK_SQUALL_ROBE_TOP, ItemID.WGS_DARK_SQUALL_ROBE_BOTTOM);
	static final List<Integer> ELITE_ARMOUR = List.of(ItemID.ELITE_BLACK_FULL_HELM,
		ItemID.ELITE_BLACK_PLATEBODY, ItemID.ELITE_BLACK_PLATELEGS);
	static final List<Integer> TRAP_LOGS = List.of(ItemID.LOGS, ItemID.OAK_LOGS, ItemID.WILLOW_LOGS, ItemID.TEAK_LOGS,
		ItemID.MAPLE_LOGS, ItemID.MAHOGANY_LOGS, ItemID.YEW_LOGS, ItemID.MAGIC_LOGS, ItemID.ARCTIC_PINE_LOG,
		ItemID.BLISTERWOOD_LOGS, ItemID.ACHEY_TREE_LOGS);

	private final int stage;
	private final WorldPoint player;
	private final IntPredicate owns;
	final TearsProgress lantern;
	final boolean barbarianFarming;
	final boolean eliteFremennik;
	final boolean laundererPaid;
	final int trap;
	final int contactsLeft;
	private final boolean lunarSpellbook;
	private final boolean usingStandard;
	private final boolean seedGiven;
	private final boolean sarimTeleportAvailable;
	private final boolean draynorTeleportAvailable;
	private final boolean seenChapel;
	final boolean recoveredRunes;
	final boolean silifFed;
	final boolean silifRestored;
	private final boolean laundererLead;
	private final boolean ghommal;
	private final boolean harrallak;
	private final boolean sloane;
	private final boolean knownStores;

	GuthixProgress(Client client, int stage, WorldPoint player, TripSupplies.Snapshot items, IntPredicate owns, TearsProgress lantern)
	{
		this.stage = stage;
		this.player = player;
		this.owns = owns;
		this.lantern = lantern;
		barbarianFarming = client.getVarbitValue(VarbitID.BRUT_FARMING_PLANTING) >= 3;
		eliteFremennik = client.getVarbitValue(VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE) == 1;
		int launderer = client.getVarbitValue(VarbitID.WGS_WASHERMAN);
		laundererPaid = launderer >= 2;
		laundererLead = launderer >= 4;
		trap = client.getVarbitValue(VarbitID.WGS_PIT_TRAP_BROAV);
		contactsLeft = incomplete(client, VarbitID.WGS_CYRISUS_RECRUIT, VarbitID.WGS_TURAEL_RECRUIT,
			VarbitID.WGS_MAZCHNA_RECRUIT, VarbitID.WGS_DURADEL_RECRUIT);
		int spellbook = client.getVarbitValue(VarbitID.SPELLBOOK);
		lunarSpellbook = spellbook == 2;
		usingStandard = spellbook == 0;
		seedGiven = client.getVarbitValue(VarbitID.WGS_SNAPDRAGON_SEED_GIVEN) > 0;
		sarimTeleportAvailable = client.getVarbitValue(VarbitID.WGS_SARIM_TELEPORT_USED) == 0;
		draynorTeleportAvailable = client.getVarbitValue(VarbitID.WGS_DRAYNOR_TELEPORT_USED) == 0;
		seenChapel = stage >= 670 || stage >= 630 && atChapel(player);
		recoveredRunes = client.getVarbitValue(VarbitID.WGS_MOVARIO_RUNE_CHEST) > 0;
		silifFed = client.getVarbitValue(VarbitID.WGS_SILIF_GIVEN_FOOD) > 0;
		silifRestored = client.getVarbitValue(VarbitID.WGS_SILIF_GIVEN_POTION) > 0;
		ghommal = client.getVarbitValue(VarbitID.WGS_GHOMMAL_RECRUIT) > 0;
		harrallak = client.getVarbitValue(VarbitID.WGS_HARRALLAK_RECRUIT) > 0;
		sloane = client.getVarbitValue(VarbitID.WGS_SLOANE_RECRUIT) > 0;
		knownStores = items != null && (items.bank.isPresent() || !items.bankAccess);
	}

	private static int incomplete(Client client, int... recruits)
	{
		int remaining = 0;
		for (int recruit : recruits)
			if (client.getVarbitValue(recruit) == 0) remaining++;
		return remaining;
	}

	List<Stop> remaining(List<Stop> stops, int[] ends)
	{
		var route = new ArrayList<Stop>();
		for (int i = 0; i < stops.size(); i++)
		{
			Stop stop = stops.get(i);
			if (stage >= ends[i]) continue;
			if (stop == WGS_LANTERN_SAPPHIRE)
			{
				if (!inTemple(player) && (stage < 890 || !route.isEmpty()))
					for (Stop preparation : lantern.lanternPreparation()) route.add(lanternStop(preparation));
				continue;
			}
			if (needed(stop)) route.add(stop);
		}

		// The journal persists progress through these interiors even if the character leaves.
		if (stage >= 10 && (stage < 21 || stage == 21 && knownStores && !hasNotes()) && !inMovarioBase(player))
			route.add(0, WGS_BASE);
		if ((stage >= 470 && stage < 600 || stage >= 630 && stage < 670 && !seenChapel) && !inFortress(player))
		{
			int index = !route.isEmpty() && route.get(0) == WGS_STANDARD ? 1 : 0;
			route.add(index, WGS_FORTRESS);
		}
		if (stage >= 740 && stage < 890 && !inTemple(player))
		{
			// Re-enter after any needed lantern work, even if the previous descent was saved.
			int index = 0;
			while (index < route.size() && isLanternPreparation(route.get(index))) index++;
			route.add(index, WGS_ABYSS);
		}
		return route;
	}

	private boolean needed(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.WGS_LAUNDERER: return !laundererLead;
			case CheckpointId.WGS_TRAP: return (stage < 6 || knownStores) && !owns.test(ItemID.WGS_BROAV_UNCONCIOUS) && !owns.test(ItemID.WGS_BROAV);
			case CheckpointId.WGS_BROAV: return (stage < 6 || knownStores) && !owns.test(ItemID.WGS_BROAV);
			case CheckpointId.WGS_SHIRT: return stage >= 6 && knownStores && !owns.test(ItemID.WGS_DIRTYCLOTHES);
			case CheckpointId.WGS_WEIGHT: return stage < 21 || inMovarioBase(player) || knownStores && !hasNotes();
			case CheckpointId.WGS_DRAYNOR_LIFT: return draynorTeleportAvailable
				&& (stage < 30 || !LunarProgress.in(player, 3066, 3220, 3110, 3264));
			case CheckpointId.WGS_SEED: return !seedGiven && !owns.test(ItemID.SNAPDRAGON_SEED);
			case CheckpointId.WGS_SARIM_LIFT: return sarimTeleportAvailable
				&& (stage < 35 || !seedGiven && !owns.test(ItemID.SNAPDRAGON_SEED)
					|| !LunarProgress.in(player, 2911, 3188, 3137, 3308));
			case CheckpointId.WGS_LUNAR: return contactsLeft > 0 && !lunarSpellbook;
			case CheckpointId.WGS_CONTACT: return contactsLeft > 0;
			case CheckpointId.WGS_SERUM: return !owns.test(ItemID.WGS_SUPER_TRUTH_SERUM);
			case CheckpointId.WGS_GHOMMAL: return !ghommal;
			case CheckpointId.WGS_HARRALLAK: return !harrallak;
			case CheckpointId.WGS_SLOANE: return !sloane;
			case CheckpointId.WGS_STANDARD: return stage < 41 && contactsLeft > 0 || !usingStandard;
			case CheckpointId.WGS_LANTERN_OIL: case CheckpointId.WGS_LANTERN_LIGHT: return false;
			case CheckpointId.WGS_TELEORB: return !seenChapel;
			case CheckpointId.WGS_ABYSS: return !inTemple(player);
			case CheckpointId.WGS_RETURN: return stage < 890 || inTemple(player);
			default: return true;
		}
	}

	private boolean hasNotes()
	{
		return owns.test(ItemID.WGS_RESEARCHNOTES_1) && owns.test(ItemID.WGS_RESEARCHNOTES_2);
	}

	boolean hasSquallRobes()
	{
		return SQUALL_ROBES.stream().allMatch(owns::test);
	}

	boolean hasEliteArmour()
	{
		return ELITE_ARMOUR.stream().allMatch(owns::test);
	}

	private static Stop lanternStop(Stop preparation)
	{
		switch (preparation.ordinal())
		{
			case CheckpointId.TOG_LENS: return WGS_LANTERN_SAPPHIRE;
			case CheckpointId.TOG_OIL: return WGS_LANTERN_OIL;
			case CheckpointId.TOG_LIGHT: return WGS_LANTERN_LIGHT;
			default: throw new IllegalArgumentException("Unexpected lantern preparation " + preparation);
		}
	}

	static boolean isLanternPreparation(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.WGS_LANTERN_SAPPHIRE: case CheckpointId.WGS_LANTERN_OIL: case CheckpointId.WGS_LANTERN_LIGHT: return true;
			default: return false;
		}
	}

	Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.WGS_LANTERN_SAPPHIRE: return TearsProgress.skills(TOG_LENS);
			case CheckpointId.WGS_LANTERN_LIGHT: return TearsProgress.skills(TOG_LIGHT);
			default: return Map.of();
		}
	}

	boolean staysInside(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.WGS_DOOR: case CheckpointId.WGS_LIBRARY: case CheckpointId.WGS_STUDY: case CheckpointId.WGS_NOTES: case CheckpointId.WGS_WEIGHT:
				return inMovarioBase(player);
			case CheckpointId.WGS_CHARGE: case CheckpointId.WGS_CATACOMBS: case CheckpointId.WGS_DISGUISES: case CheckpointId.WGS_SILIF: case CheckpointId.WGS_ESCORT:
			case CheckpointId.WGS_SUROK: case CheckpointId.WGS_SUROK_ORB: case CheckpointId.WGS_TELEORB:
				return inFortress(player);
			case CheckpointId.WGS_CHAPEL: return atChapel(player);
			case CheckpointId.WGS_MOVARIO: case CheckpointId.WGS_ABYSS: return inChasm(player);
			case CheckpointId.WGS_SKULL: case CheckpointId.WGS_DOLMENS: case CheckpointId.WGS_BALANCE: case CheckpointId.WGS_STONE: case CheckpointId.WGS_DEMONS: case CheckpointId.WGS_RETURN:
				return inTemple(player);
			default: return false;
		}
	}

	static boolean inMovarioBase(WorldPoint point)
	{
		return LunarProgress.in(point, 4097, 4931, 4156, 4988)
			|| LunarProgress.in(point, 4166, 4942, 4190, 4968)
			|| LunarProgress.in(point, 4207, 4973, 4214, 4986);
	}

	static boolean inFortress(WorldPoint point)
	{
		return LunarProgress.in(point, 1862, 4230, 1873, 4247)
			|| LunarProgress.in(point, 4090, 4665, 4160, 4861);
	}

	private static boolean atChapel(WorldPoint point)
	{
		return LunarProgress.in(point, 2893, 3777, 2958, 3854);
	}

	private static boolean inChasm(WorldPoint point)
	{
		return LunarProgress.in(point, 3205, 9484, 3263, 9537);
	}

	static boolean inTemple(WorldPoint point)
	{
		return LunarProgress.in(point, 4040, 4546, 4078, 4613)
			|| LunarProgress.in(point, 4107, 5065, 4152, 5116)
			|| LunarProgress.in(point, 4025, 4350, 4160, 4480);
	}

	static boolean interior(WorldPoint point)
	{
		return inMovarioBase(point) || inFortress(point) || inTemple(point);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inMovarioBase(point)) return MOVARIO_ENTRY;
		if (inFortress(point)) return FORTRESS_ENTRY;
		if (inTemple(point) || inChasm(point)) return CHASM_SURFACE;
		return point;
	}
}
