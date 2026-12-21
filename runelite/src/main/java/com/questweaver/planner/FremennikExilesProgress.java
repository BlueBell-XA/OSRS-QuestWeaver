package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.EnumID;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class FremennikExilesProgress
{
	private static final WorldPoint STONE_DOCK = new WorldPoint(2468, 3992, 0);
	static final List<Integer> LETTERS = List.of(ItemID.VIKINGEXILE_LETTER, ItemID.VIKINGEXILE_LETTERREADONLY);
	static final List<Integer> SHIELDS = List.of(ItemID.VIKINGEXILE_V_SHIELD, ItemID.V_SHIELD);
	static final List<Integer> RODS = List.of(ItemID.FISHING_ROD, ItemID.FLY_FISHING_ROD, ItemID.BRUT_FISHING_ROD);
	static final List<Integer> GLOVES = List.of(ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE);
	private static final List<Integer> POUCHES = List.of(ItemID.BH_RUNE_POUCH, ItemID.BH_RUNE_POUCH_TROUVER,
		ItemID.DIVINE_RUNE_POUCH, ItemID.DIVINE_RUNE_POUCH_TROUVER);
	private static final int[] RUNE_TYPES = {VarbitID.RUNE_POUCH_TYPE_1, VarbitID.RUNE_POUCH_TYPE_2, VarbitID.RUNE_POUCH_TYPE_3,
		VarbitID.RUNE_POUCH_TYPE_4, VarbitID.RUNE_POUCH_TYPE_5, VarbitID.RUNE_POUCH_TYPE_6};
	private static final int[] RUNE_COUNTS = {VarbitID.RUNE_POUCH_QUANTITY_1, VarbitID.RUNE_POUCH_QUANTITY_2, VarbitID.RUNE_POUCH_QUANTITY_3,
		VarbitID.RUNE_POUCH_QUANTITY_4, VarbitID.RUNE_POUCH_QUANTITY_5, VarbitID.RUNE_POUCH_QUANTITY_6};

	final boolean eliteDiary;
	final boolean bardurShortcut;
	final boolean charos;
	final int oreNeeded;
	final int barsNeeded;
	final int astralsInPouch;
	final int defenceRemaining;
	private final boolean askedAboutParts;
	private final boolean killedYoungling;
	private final boolean readLetter;
	private final boolean rockInGeyser;
	private final int rockInfo;
	private final int stage;
	private final boolean bardurReady;
	private final boolean onIsland;
	private final boolean inChamber;
	private final boolean inDefence;
	private final IntUnaryOperator owned;

	FremennikExilesProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned, IntUnaryOperator carried,
		boolean inInstance)
	{
		this.stage = stage;
		this.owned = owned;
		onIsland = island(player);
		inChamber = chamber(player);
		inDefence = inInstance && invasion(player);
		defenceRemaining = Math.max(0, 30 - client.getVarbitValue(VarbitID.VIKINGEXILE_BASILISK_KILLS));
		eliteDiary = client.getVarbitValue(VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE) == 1;
		askedAboutParts = client.getVarbitValue(VarbitID.VIKINGEXILE_SHIELD_INFO) > 0
			&& client.getVarbitValue(VarbitID.VIKINGEXILE_GLASS_INFO) > 0
			&& client.getVarbitValue(VarbitID.VIKINGEXILE_SIGIL_INFO) > 0
			&& client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_INFO) > 0;
		killedYoungling = client.getVarbitValue(VarbitID.VIKINGEXILE_YOUNGLING_KILLED) == 1;
		readLetter = client.getVarbitValue(VarbitID.VIKINGEXILE_LETTER_READ) == 1;
		rockInGeyser = client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_GONE) == 1;
		rockInfo = client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_INFO);
		bardurShortcut = client.getRealSkillLevel(Skill.AGILITY) >= 85;
		charos = has(ItemID.RING_OF_CHAROS_UNLOCKED);
		bardurReady = (charos || owned.applyAsInt(ItemID.COINS) >= 150_000) && (bardurShortcut
			|| client.getRealSkillLevel(Skill.RANGED) >= 40 && has(ItemID.VT_USELESS_ROCK) && has(ItemID.RUNE_THROWNAXE));
		barsNeeded = Math.max(0, 3 - owned.applyAsInt(ItemID.QUEST_LUNAR_MAGIC_BAR));
		oreNeeded = Math.max(0, barsNeeded - owned.applyAsInt(ItemID.QUEST_LUNAR_MAGIC_ORE));
		astralsInPouch = pouchAstrals(client, carried);
	}

	private static int pouchAstrals(Client client, IntUnaryOperator carried)
	{
		if (POUCHES.stream().noneMatch(id -> carried.applyAsInt(id) > 0)) return 0;
		var runeIds = client.getEnum(EnumID.RUNEPOUCH_RUNE);
		if (runeIds == null) return 0;
		int amount = 0;
		for (int slot = 0; slot < RUNE_TYPES.length; slot++)
		{
			int type = client.getVarbitValue(RUNE_TYPES[slot]);
			if (type > 0 && runeIds.getIntValue(type) == ItemID.ASTRALRUNE)
				amount += client.getVarbitValue(RUNE_COUNTS[slot]);
		}
		return amount;
	}

	private boolean has(int item)
	{
		return owned.applyAsInt(item) > 0;
	}

	List<Stop> prefix()
	{
		var route = new ArrayList<Stop>();
		if (stage < 35 && owned.applyAsInt(ItemID.KEG_OF_BEER) < 2) route.add(FX_KEGS);
		if (stage < 10) route.add(FX_START);
		if (stage < 15) route.add(FX_FREY);
		if (stage < 20)
		{
			if (!killedYoungling) route.add(FX_YOUNG);
			if (!readLetter || LETTERS.stream().noneMatch(this::has)) route.add(FX_LETTER);
			if (!has(ItemID.VIKINGEXILE_FANG)) route.add(FX_FANG);
			if (!has(ItemID.VIKINGEXILE_GLAND)) route.add(FX_GLAND);
			route.add(FX_EVIDENCE);
		}
		if (stage < 35) route.add(FX_BRUNDT);
		if (stage < 50 || stage == 50 && !hasRestoredShield() && !askedAboutParts) route.add(FX_EXILE);
		return route;
	}

	List<List<Stop>> components()
	{
		if (stage > 50 || hasRestoredShield()) return List.of();
		var branches = new ArrayList<List<Stop>>();
		if (!has(ItemID.VIKING_SHIELD)) branches.add(List.of(bardurReady ? FX_BARDUR : FX_SHIELD));
		if (!has(ItemID.VIKINGEXILE_LUNARGLASS_ENCHANTED))
			branches.add(has(ItemID.VIKINGEXILE_LUNARGLASS_IMBUED) ? List.of(FX_ALTAR) : List.of(FX_GLASS, FX_ALTAR));
		if (!has(ItemID.VIKINGEXILE_V_SIGIL_ENCHANTED))
		{
			var sigil = new ArrayList<Stop>();
			if (!has(ItemID.VIKINGEXILE_V_SIGIL_UNENCHANTED))
			{
				if (oreNeeded > 0) sigil.add(FX_ORE);
				if (barsNeeded > 0) sigil.add(FX_BAR);
				sigil.add(FX_SIGIL);
			}
			sigil.add(FX_BLESS);
			branches.add(sigil);
		}
		if (!has(ItemID.VIKINGEXILE_POLISHING_ROCK))
		{
			var rock = new ArrayList<Stop>();
			if (!rockInGeyser)
			{
				if (rockInfo < 2) rock.add(FX_GEYSER);
				if (rockInfo < 3) rock.add(FX_PEER);
				rock.add(FX_SOAK);
			}
			rock.add(FX_FISH);
			branches.add(rock);
		}
		return branches;
	}

	boolean needsSeal()
	{
		return !eliteDiary && !has(ItemID.LUNAR_SEAL_OF_PASSAGE)
			&& components().stream().anyMatch(component -> needsLunarAccess(component.get(0)));
	}

	static boolean needsLunarAccess(Stop stop)
	{
		return stop == FX_GLASS || stop == FX_ALTAR || stop == FX_ORE;
	}

	List<Stop> suffix()
	{
		var route = new ArrayList<Stop>();
		if (stage <= 50 && !hasRestoredShield()) route.add(FX_COMBINE);
		if (stage <= 50) route.add(FX_REPORT);
		if (stage >= 35 && stage < 70 && owned.applyAsInt(ItemID.KEG_OF_BEER) < 2) route.add(FX_RASOLO);
		if (stage < 70) route.add(FX_TOAST);
		if (stage < 77 || stage < 85 && !inDefence && defenceRemaining > 0) route.add(FX_LONGHALL);
		if (stage < 85) route.add(FX_DEFEND);
		if (stage < 120 && !onIsland && !inChamber) route.add(FX_SAIL);
		if (stage < 90) route.add(FX_ISLE);
		if (stage < 95) route.add(FX_PUZZLE);
		if (stage < 120 && !inChamber) route.add(FX_ENTER);
		if (stage < 105) route.add(FX_TYPHOR);
		if (stage < 115) route.add(FX_JORM);
		if (stage < 120) route.add(FX_FINALE);
		route.add(FX_FINISH);
		return route;
	}

	private boolean hasRestoredShield()
	{
		return SHIELDS.stream().anyMatch(this::has);
	}

	static boolean chamber(WorldPoint p)
	{
		return p != null && p.getPlane() == 0 && p.getX() >= 2437 && p.getX() <= 2477 && p.getY() >= 10364 && p.getY() <= 10404;
	}

	static boolean island(WorldPoint p)
	{
		return p != null && p.getX() >= 2436 && p.getX() <= 2493 && p.getY() >= 3986 && p.getY() <= 4033;
	}

	static WorldPoint surface(WorldPoint point)
	{
		return chamber(point) ? FX_ENTER.destination : point;
	}

	static boolean invasion(WorldPoint point)
	{
		return point != null && point.distanceTo2D(FX_DEFEND.destination) < 30;
	}

	static TravelLeg ferry(WorldPoint from, WorldPoint to)
	{
		if (from == null || to == null || island(from) == island(to)) return null;
		return island(from)
			? new TravelLeg(STONE_DOCK, FX_SAIL.destination, "Island of Stone dock", "Ask Haskell at the boat to return to Rellekka.",
				"Take the boat to Rellekka", 22)
			: new TravelLeg(FX_SAIL.destination, STONE_DOCK, "Rellekka docks", "Board the Fremennik boat to the Island of Stone.",
				"Take the boat to the Island of Stone", 22);
	}
}
