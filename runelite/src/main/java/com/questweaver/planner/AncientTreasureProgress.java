package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Observation of the four independently resumable diamond routes and the pyramid. */
final class AncientTreasureProgress
{
	static final WorldPoint SMOKE_WELL = new WorldPoint(3310, 2962, 0);
	static final WorldPoint SHADOW_LADDER = new WorldPoint(2547, 3421, 0);
	static final WorldPoint SEWER_LADDER = new WorldPoint(3084, 3272, 0);
	static final WorldPoint PYRAMID_TOP = new WorldPoint(3233, 2897, 0);
	static final List<Integer> MASKS = java.util.stream.Stream.concat(
		java.util.stream.Stream.of(ItemID.SLAYER_FACEMASK, ItemID.GASMASK), ItemCollections.SLAYER_HELMETS.getItems().stream())
		.collect(java.util.stream.Collectors.toUnmodifiableList());
	static final List<Integer> ICE_GLOVES = List.of(ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE);
	static final List<Integer> SWEETS = List.of(ItemID.CAKE, ItemID.PARTIAL_CAKE, ItemID.CAKE_SLICE, ItemID.CHOCOLATE_CAKE,
		ItemID.PARTIAL_CHOCOLATE_CAKE, ItemID.CHOCOLATE_SLICE, ItemID.APPLE_PIE, ItemID.HALF_AN_APPLE_PIE, ItemID.BANANA,
		ItemID.CHOCOLATE_BAR, ItemID.CHOCOLATY_MILK, ItemID.COOKING_APPLE, ItemID.ORANGE, ItemID.ORANGE_CHUNKS,
		ItemID.ORANGE_SLICES, ItemID.PINEAPPLE_CHUNKS, ItemID.PINEAPPLE_RING, ItemID.PINEAPPLE_PIZZA,
		ItemID.HALF_PINEAPPLE_PIZZA, ItemID.REDBERRIES, ItemID.REDBERRY_PIE, ItemID.HALF_A_REDBERRY_PIE);
	static final List<Integer> BLOOD_POTS = List.of(ItemID.FD_SILVER_POT, ItemID.FD_SILVER_POT_BLESSED,
		ItemID.FD_SILVER_POT_BLOOD_BLESSED, ItemID.FD_SILVER_POT_BLOOD_GARLIC_BLESSED, ItemID.FD_SILVER_POT_BLOOD_SPICED_BLESSED,
		ItemID.FD_SILVER_POT_BLOOD_GARLIC_SPICED_BLESSED);

	enum Diamond
	{
		SMOKE(ItemID.FD_DIAMOND_FIRE, VarbitID.FD_COLUMN_FIRE, DT1_PLACE_SMOKE),
		SHADOW(ItemID.FD_DARK_DIAMOND, VarbitID.FD_COLUMN_SHADOW, DT1_PLACE_SHADOW),
		BLOOD(ItemID.FD_BLOOD_DIAMOND, VarbitID.FD_COLUMN_BLOOD, DT1_PLACE_BLOOD),
		ICE(ItemID.FD_ICEDIAMOND, VarbitID.FD_COLUMN_ICE, DT1_PLACE_ICE);

		final int item;
		final int column;
		final Stop placement;

		Diamond(int item, int column, Stop placement)
		{
			this.item = item;
			this.column = column;
			this.placement = placement;
		}
	}

	private final WorldPoint player;
	private final int stage;
	private final IntPredicate owns;
	private final boolean storesKnown;
	final boolean ultimate;
	final boolean maskOwned;
	final int slayer;
	final int[] mirrors;
	private final boolean smokeGate;
	private final boolean warmKey;
	private final boolean smokeChestOpened;
	private final boolean killedFareed;
	private final boolean[] smokeTorches;
	private final int shadow;
	final boolean unlockedChest;
	private final int blood;
	final int pot;
	final boolean fightingDessous;
	private final int ice;
	final int trollsLeft;
	final boolean iceGloves;
	private final boolean standardSpellbook;
	private final boolean[] columns;

	AncientTreasureProgress(Client client, WorldPoint player, int stage, TripSupplies.Snapshot items, IntPredicate owns)
	{
		this.player = player;
		this.stage = stage;
		this.owns = owns;
		storesKnown = items != null && (items.bank.isPresent() || !items.bankAccess);
		ultimate = items != null && !items.bankAccess;
		maskOwned = MASKS.stream().anyMatch(owns::test);
		slayer = client.getRealSkillLevel(Skill.SLAYER);
		iceGloves = ICE_GLOVES.stream().anyMatch(owns::test);
		standardSpellbook = client.getVarbitValue(VarbitID.SPELLBOOK) == 0;
		mirrors = new int[] { shortfall(client, VarbitID.FD_MAGICLOG, 12), shortfall(client, VarbitID.FD_STEELBAR, 6),
			shortfall(client, VarbitID.FD_GLASS, 6), shortfall(client, VarbitID.FD_ASH, 1),
			shortfall(client, VarbitID.FD_CHARCOAL, 1), shortfall(client, VarbitID.FD_BLOODRUNE, 1),
			shortfall(client, VarbitID.FD_BONES, 1) };
		smokeGate = client.getVarbitValue(VarbitID.FD_FIREWARGATE) > 0;
		warmKey = owns.test(ItemID.FD_FIREKEY);
		smokeChestOpened = client.getVarbitValue(VarbitID.FD_FIRECHEST) > 0;
		killedFareed = client.getVarbitValue(VarbitID.FD_KILLED_FIREWARRIOR) > 0;
		smokeTorches = new boolean[] { client.getVarbitValue(VarbitID.FD_TORCH_COUNT1) > 0,
			client.getVarbitValue(VarbitID.FD_TORCH_COUNT2) > 0, client.getVarbitValue(VarbitID.FD_TORCH_COUNT4) > 0,
			client.getVarbitValue(VarbitID.FD_TORCH_COUNT3) > 0 };
		shadow = client.getVarbitValue(VarbitID.FD_SHADOWWARRIOR_QUEST);
		unlockedChest = client.getVarbitValue(VarbitID.FD_BANDITCHEST_DISARMED) > 0;
		blood = client.getVarbitValue(VarbitID.FDVW_SUBQUEST);
		pot = bestPot(owns);
		fightingDessous = blood == 2 && isFightingDessous(client, player);
		ice = client.getVarbitValue(VarbitID.FD_ICEWARRIOR_SUBQUEST);
		trollsLeft = shortfall(client, VarbitID.FD_ICEWARRIOR_TROLLSKILLED, 5);
		columns = new boolean[Diamond.values().length];
		for (Diamond diamond : Diamond.values())
			columns[diamond.ordinal()] = client.getVarbitValue(diamond.column) > 0;
	}

	private static int bestPot(IntPredicate owns)
	{
		for (int i = BLOOD_POTS.size() - 1; i >= 0; i--)
			if (owns.test(BLOOD_POTS.get(i))) return i + 1;
		return 0;
	}

	private static int shortfall(Client client, int varbit, int required)
	{
		return Math.max(0, required - client.getVarbitValue(varbit));
	}

	private static boolean isFightingDessous(Client client, WorldPoint player)
	{
		if (!LunarProgress.in(player, 3553, 3389, 3587, 3416)) return false;
		var view = client.getTopLevelWorldView();
		var local = client.getLocalPlayer();
		if (view == null || view.npcs() == null || local == null) return false;
		for (var npc : view.npcs())
			if (npc.getId() == NpcID.BLOODDIAMOND_VAMPIREWARRIOR && npc.getInteracting() == local)
				return true;
		return false;
	}

	List<Stop> intro()
	{
		var route = new ArrayList<Stop>();
		if (stage == 0) route.add(DT1_START);
		if (stage >= 1 && stage < 4 && storesKnown && !owns.test(ItemID.FOUR_DIAMONDS_ETCHINGS)
			&& !owns.test(ItemID.FOUR_DIAMONDS_TRANSLATION_PRIMER) && stage == 1) route.add(DT1_ETCHINGS);
		if (stage < 4 && !owns.test(ItemID.FOUR_DIAMONDS_TRANSLATION_PRIMER)) route.add(DT1_EXPERT);
		if (stage < 6) route.add(DT1_TRANSLATION);
		if (stage < 8) route.add(DT1_TAVERN);
		if (stage < 9) route.add(DT1_EBLIS);
		if (stage < 10) route.add(DT1_MATERIALS);
		if (stage < 11) route.add(DT1_MIRRORS);
		return route;
	}

	boolean placed(Diamond diamond)
	{
		return stage >= 13 || columns[diamond.ordinal()];
	}

	boolean needsTreat()
	{
		return ice == 0;
	}

	boolean needsWarmKey()
	{
		return !smokeGate && !killedFareed;
	}

	boolean needsSmokeTorches()
	{
		return needsWarmKey() && !warmKey && !smokeChestOpened;
	}

	List<Stop> branch(Diamond diamond)
	{
		if (placed(diamond) || owns.test(diamond.item)) return List.of();
		switch (diamond)
		{
			case SMOKE: return smoke();
			case SHADOW: return shadow();
			case BLOOD: return blood();
			case ICE: return ice();
			default: throw new IllegalArgumentException("Unknown diamond " + diamond);
		}
	}

	private List<Stop> smoke()
	{
		var route = new ArrayList<Stop>();
		if (!killedFareed && !iceGloves && !standardSpellbook) route.add(DT1_SMOKE_SPELLBOOK);
		if (!inSmoke(player)) route.add(DT1_SMOKE_ENTRY);
		if (needsWarmKey())
		{
			if (needsSmokeTorches())
			{
				var torches = List.of(DT1_SMOKE_NE, DT1_SMOKE_SE, DT1_SMOKE_NW, DT1_SMOKE_SW);
				for (int i = 0; i < torches.size(); i++)
					if (!smokeTorches[i]) route.add(torches.get(i));
			}
			if (!warmKey) route.add(DT1_SMOKE_KEY);
			route.add(DT1_SMOKE_GATE);
		}
		else if (!inFareedRoom(player)) route.add(DT1_SMOKE_GATE);

		route.add(killedFareed ? DT1_SMOKE_RECOVER : DT1_SMOKE_FIGHT);
		return route;
	}

	private List<Stop> shadow()
	{
		var route = new ArrayList<Stop>();
		if (shadow < 2) route.add(DT1_SHADOW_RASOLO);
		if (shadow < 3)
		{
			if (!owns.test(ItemID.FD_SWORD_CROSS)) route.add(DT1_SHADOW_CROSS);
			route.add(DT1_SHADOW_RING);
		}
		else if (!inShadow(player) && storesKnown && !owns.test(ItemID.FD_RING_VISIBILITY))
			route.add(DT1_SHADOW_REPLACE);

		if (!inShadow(player)) route.add(DT1_SHADOW_ENTER);
		if (shadow < 5) route.add(DT1_SHADOW_FIGHT);
		route.add(DT1_SHADOW_RECOVER);
		return route;
	}

	private List<Stop> blood()
	{
		if (blood >= 3) return List.of(DT1_BLOOD_CLAIM);
		if (fightingDessous) return List.of(DT1_BLOOD_FIGHT, DT1_BLOOD_CLAIM);

		var route = new ArrayList<Stop>();
		if (blood < 2) route.add(DT1_BLOOD_MALAK);
		if (pot == 0)
		{
			if (!inSewer(player)) route.add(DT1_BLOOD_SEWER);
			route.add(DT1_BLOOD_POT);
		}
		if (pot < 2)
		{
			if (!RegionalRoute.entranaIsland(player)) route.add(DT1_BLOOD_SAIL);
			route.add(DT1_BLOOD_BLESS);
		}
		if (pot < 2 || RegionalRoute.entranaIsland(player)) route.add(DT1_BLOOD_RETURN);
		if (pot < 3) route.add(DT1_BLOOD_FILL);
		if (pot < 4 || pot == 5) route.add(DT1_BLOOD_GARLIC);
		if (pot < 5) route.add(DT1_BLOOD_SPICE);
		route.add(DT1_BLOOD_FIGHT);
		route.add(DT1_BLOOD_CLAIM);
		return route;
	}

	private List<Stop> ice()
	{
		if (ice >= 5) return List.of(DT1_ICE_RECOVER);
		if (ice == 4 && !onBridge(player)) return List.of(DT1_ICE_RECOVER);
		var route = new ArrayList<Stop>();
		if (!owns.test(ItemID.DEATH_SPIKEDBOOTS) && !onBridge(player)) route.add(DT1_ICE_BOOTS);
		if (ice < 2) route.add(DT1_ICE_CHILD);
		if (!inIce(player)) route.add(DT1_ICE_ENTRY);
		if (ice < 3)
		{
			if (trollsLeft > 0) route.add(DT1_ICE_TROLLS);
			if (!onIcePath(player)) route.add(DT1_ICE_CAVE);
			route.add(DT1_ICE_KAMIL);
		}
		if (!onBridge(player))
		{
			if (player == null || player.getPlane() != 1 || !onIcePath(player)) route.add(DT1_ICE_LEDGE);
			route.add(DT1_ICE_BRIDGE);
		}
		route.add(DT1_ICE_BLOCKS);
		return route;
	}

	List<Stop> pyramid()
	{
		var route = List.of(DT1_PYRAMID, DT1_PYRAMID_1, DT1_PYRAMID_2, DT1_PYRAMID_3, DT1_PYRAMID_DOOR, DT1_FINISH);
		return route.subList(pyramidFloor(player), route.size());
	}

	private static int pyramidFloor(WorldPoint point)
	{
		if (point == null) return 0;
		if (LunarProgress.in(point, 3227, 9310, 3239, 9323)) return 5;
		if (LunarProgress.in(point, 3186, 9269, 3266, 9339)) return 4;
		if (LunarProgress.in(point, 2758, 4935, 2811, 4980) && point.getPlane() == 1) return 3;
		if (LunarProgress.in(point, 2823, 4936, 2874, 4977) && point.getPlane() == 2) return 2;
		if (LunarProgress.in(point, 2893, 4944, 2931, 4973) && point.getPlane() == 3) return 1;
		return 0;
	}

	Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.DT1_SMOKE_ENTRY: case CheckpointId.DT1_SMOKE_KEY: case CheckpointId.DT1_SMOKE_GATE: case CheckpointId.DT1_SMOKE_FIGHT: case CheckpointId.DT1_SMOKE_RECOVER:
				return maskOwned ? Map.of() : Map.of(Skill.SLAYER, 10);
			case CheckpointId.DT1_SMOKE_NE: case CheckpointId.DT1_SMOKE_SE: case CheckpointId.DT1_SMOKE_NW: case CheckpointId.DT1_SMOKE_SW:
				return maskOwned ? Map.of(Skill.FIREMAKING, 50) : Map.of(Skill.FIREMAKING, 50, Skill.SLAYER, 10);
			case CheckpointId.DT1_SHADOW_CROSS: return unlockedChest ? Map.of() : Map.of(Skill.THIEVING, 53);
			case CheckpointId.DT1_PLACE_BLOOD: case CheckpointId.DT1_PLACE_ICE: case CheckpointId.DT1_PLACE_SHADOW: case CheckpointId.DT1_PLACE_SMOKE:
				return Map.of(Skill.MAGIC, 50);
			default: return Map.of();
		}
	}

	static Diamond diamond(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.DT1_SMOKE_SPELLBOOK: case CheckpointId.DT1_SMOKE_ENTRY: case CheckpointId.DT1_SMOKE_NE: case CheckpointId.DT1_SMOKE_SE: case CheckpointId.DT1_SMOKE_NW: case CheckpointId.DT1_SMOKE_SW:
			case CheckpointId.DT1_SMOKE_KEY: case CheckpointId.DT1_SMOKE_GATE: case CheckpointId.DT1_SMOKE_FIGHT: case CheckpointId.DT1_SMOKE_RECOVER: case CheckpointId.DT1_PLACE_SMOKE:
				return Diamond.SMOKE;
			case CheckpointId.DT1_SHADOW_RASOLO: case CheckpointId.DT1_SHADOW_CROSS: case CheckpointId.DT1_SHADOW_RING: case CheckpointId.DT1_SHADOW_REPLACE:
			case CheckpointId.DT1_SHADOW_ENTER: case CheckpointId.DT1_SHADOW_FIGHT: case CheckpointId.DT1_SHADOW_RECOVER: case CheckpointId.DT1_PLACE_SHADOW:
				return Diamond.SHADOW;
			case CheckpointId.DT1_BLOOD_MALAK: case CheckpointId.DT1_BLOOD_SEWER: case CheckpointId.DT1_BLOOD_POT: case CheckpointId.DT1_BLOOD_SAIL: case CheckpointId.DT1_BLOOD_BLESS:
			case CheckpointId.DT1_BLOOD_RETURN: case CheckpointId.DT1_BLOOD_FILL: case CheckpointId.DT1_BLOOD_GARLIC: case CheckpointId.DT1_BLOOD_SPICE:
			case CheckpointId.DT1_BLOOD_FIGHT: case CheckpointId.DT1_BLOOD_CLAIM: case CheckpointId.DT1_PLACE_BLOOD:
				return Diamond.BLOOD;
			case CheckpointId.DT1_ICE_BOOTS: case CheckpointId.DT1_ICE_CHILD: case CheckpointId.DT1_ICE_ENTRY: case CheckpointId.DT1_ICE_TROLLS: case CheckpointId.DT1_ICE_CAVE:
			case CheckpointId.DT1_ICE_KAMIL: case CheckpointId.DT1_ICE_LEDGE: case CheckpointId.DT1_ICE_BRIDGE: case CheckpointId.DT1_ICE_BLOCKS: case CheckpointId.DT1_ICE_RECOVER:
			case CheckpointId.DT1_PLACE_ICE:
				return Diamond.ICE;
			default: return null;
		}
	}

	boolean staysInside(Stop stop)
	{
		if (pyramidFloor(player) > 0) return pyramid().contains(stop);
		switch (stop.ordinal())
		{
			case CheckpointId.DT1_SMOKE_NE: case CheckpointId.DT1_SMOKE_SE: case CheckpointId.DT1_SMOKE_NW: case CheckpointId.DT1_SMOKE_SW: case CheckpointId.DT1_SMOKE_KEY:
			case CheckpointId.DT1_SMOKE_GATE: case CheckpointId.DT1_SMOKE_FIGHT: case CheckpointId.DT1_SMOKE_RECOVER: return inSmoke(player);
			case CheckpointId.DT1_SHADOW_FIGHT: case CheckpointId.DT1_SHADOW_RECOVER: return inShadow(player);
			case CheckpointId.DT1_BLOOD_POT: return inSewer(player);
			case CheckpointId.DT1_BLOOD_BLESS: case CheckpointId.DT1_BLOOD_RETURN: return RegionalRoute.entranaIsland(player);
			case CheckpointId.DT1_BLOOD_FIGHT: return fightingDessous;
			case CheckpointId.DT1_ICE_TROLLS: case CheckpointId.DT1_ICE_CAVE: case CheckpointId.DT1_ICE_KAMIL: case CheckpointId.DT1_ICE_LEDGE: case CheckpointId.DT1_ICE_BRIDGE:
			case CheckpointId.DT1_ICE_BLOCKS: return inIce(player);
			default: return false;
		}
	}

	static boolean inSmoke(WorldPoint point)
	{
		// The northern boundary of the well is just south of the Tourist Trap mines.
		return LunarProgress.in(point, 3199, 9345, 3328, 9407);
	}

	private static boolean inFareedRoom(WorldPoint point)
	{
		return LunarProgress.in(point, 3305, 9360, 3326, 9393);
	}

	static boolean inShadow(WorldPoint point)
	{
		return LunarProgress.in(point, 2624, 5051, 2757, 5125);
	}

	static boolean inSewer(WorldPoint point)
	{
		return LunarProgress.in(point, 3078, 9641, 3129, 9699);
	}

	private static boolean onIcePath(WorldPoint point)
	{
		return LunarProgress.in(point, 2872, 3714, 2903, 3771) || LunarProgress.in(point, 2817, 3748, 2892, 3869);
	}

	private static boolean onBridge(WorldPoint point)
	{
		return LunarProgress.in(point, 2823, 3807, 2855, 3812) && point.getPlane() == 2;
	}

	private static boolean inIce(WorldPoint point)
	{
		return LunarProgress.in(point, 2839, 3716, 2868, 3741) || onIcePath(point);
	}

	static boolean interior(WorldPoint point)
	{
		return inSmoke(point) || inShadow(point) || inSewer(point) || pyramidFloor(point) > 0;
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inSmoke(point)) return SMOKE_WELL;
		if (inShadow(point)) return SHADOW_LADDER;
		if (inSewer(point)) return SEWER_LADDER;
		if (pyramidFloor(point) > 0) return PYRAMID_TOP;
		return point;
	}
}
