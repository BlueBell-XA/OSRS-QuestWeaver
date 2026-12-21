package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class DragonSlayerTwoProgress
{
	private static final WorldPoint LITHKREN_LANDING = new WorldPoint(3583, 3973, 0);
	private static final WorldPoint UNGAEL_LANDING = new WorldPoint(2277, 4034, 0);
	private static final WorldPoint UNGAEL_BOAT = new WorldPoint(2275, 4032, 0);

	enum Key { KOUREND, MORYTANIA, FREMENNIK, KARAMJA }

	private static final List<Stop> MAP_STOPS = List.of(D2_CHEST_ONE, D2_CHEST_TWO, D2_FUNGI, D2_BRIAR, D2_MUSHTREE);
	private static final int[][] MAP_ITEMS = {
		{ItemID.FOSSIL_MAP_PIECE_A1, ItemID.FOSSIL_MAP_PIECE_A3, ItemID.FOSSIL_MAP_PIECE_A4, ItemID.FOSSIL_MAP_PIECE_A6, ItemID.FOSSIL_MAP_PIECE_B1},
		{ItemID.FOSSIL_MAP_PIECE_B2, ItemID.FOSSIL_MAP_PIECE_B4, ItemID.FOSSIL_MAP_PIECE_B5},
		{ItemID.FOSSIL_MAP_PIECE_C1, ItemID.FOSSIL_MAP_PIECE_C3, ItemID.FOSSIL_MAP_PIECE_C4, ItemID.FOSSIL_MAP_PIECE_C5},
		{ItemID.FOSSIL_MAP_PIECE_D2, ItemID.FOSSIL_MAP_PIECE_D4, ItemID.FOSSIL_MAP_PIECE_D5, ItemID.FOSSIL_MAP_PIECE_D6, ItemID.FOSSIL_MAP_PIECE_E1, ItemID.FOSSIL_MAP_PIECE_E2, ItemID.FOSSIL_MAP_PIECE_E3},
		{ItemID.FOSSIL_MAP_PIECE_E5, ItemID.FOSSIL_MAP_PIECE_F2, ItemID.FOSSIL_MAP_PIECE_F4, ItemID.FOSSIL_MAP_PIECE_F5, ItemID.FOSSIL_MAP_PIECE_F6},
	};
	private static final int[][] MAP_FLAGS = {
		{VarbitID.FOSSIL_MAP_PIECE_A1, VarbitID.FOSSIL_MAP_PIECE_A3, VarbitID.FOSSIL_MAP_PIECE_A4, VarbitID.FOSSIL_MAP_PIECE_A6, VarbitID.FOSSIL_MAP_PIECE_B1},
		{VarbitID.FOSSIL_MAP_PIECE_B2, VarbitID.FOSSIL_MAP_PIECE_B4, VarbitID.FOSSIL_MAP_PIECE_B5},
		{VarbitID.FOSSIL_MAP_PIECE_C1, VarbitID.FOSSIL_MAP_PIECE_C3, VarbitID.FOSSIL_MAP_PIECE_C4, VarbitID.FOSSIL_MAP_PIECE_C5},
		{VarbitID.FOSSIL_MAP_PIECE_D2, VarbitID.FOSSIL_MAP_PIECE_D4, VarbitID.FOSSIL_MAP_PIECE_D5, VarbitID.FOSSIL_MAP_PIECE_D6, VarbitID.FOSSIL_MAP_PIECE_E1, VarbitID.FOSSIL_MAP_PIECE_E2, VarbitID.FOSSIL_MAP_PIECE_E3},
		{VarbitID.FOSSIL_MAP_PIECE_E5, VarbitID.FOSSIL_MAP_PIECE_F2, VarbitID.FOSSIL_MAP_PIECE_F4, VarbitID.FOSSIL_MAP_PIECE_F5, VarbitID.FOSSIL_MAP_PIECE_F6},
	};
	static final List<Stop> KEY_STOPS = List.of(D2_AMELIA, D2_CRYPT, D2_RELDO, D2_SARAH, D2_AVA, D2_SWAMP,
		D2_BRUNDT, D2_TORFINN, D2_VORKATH, D2_UNGAEL_KEY, D2_JUNGLE);
	private final TreeMap<Stop, Integer> mapMissing = new TreeMap<>();
	private final IntPredicate owns;
	final int stage;
	final int frem;
	final int mory;
	final int zeah;
	final int karam;
	final int headsUnlit;
	final boolean cavern;
	final int firemaking;
	final int agility;
	final boolean standard;
	final boolean eliteFremennik;
	final boolean brazierLit;
	final boolean inDream;
	private final boolean brundt;
	private final boolean amik;
	private final boolean lathas;
	private final List<Integer> carriedMapPieces;
	private final List<Integer> bankedMapPieces;
	private final int inventoryFree;

	DragonSlayerTwoProgress(Client client, int stage, TripSupplies.Snapshot items, IntPredicate owns, WorldPoint player)
	{
		this.stage = stage;
		this.owns = owns;
		frem = client.getVarbitValue(VarbitID.DS2_FREM);
		mory = client.getVarbitValue(VarbitID.DS2_MORY);
		zeah = client.getVarbitValue(VarbitID.DS2_ZEAH);
		karam = client.getVarbitValue(VarbitID.DS2_KARAM);
		int unlit = 0;
		for (int flag : List.of(VarbitID.DS2_DRAGON_HEAD_WEST, VarbitID.DS2_DRAGON_HEAD_NORTH, VarbitID.DS2_DRAGON_HEAD_EAST))
			if (client.getVarbitValue(flag) == 0) unlit++;
		headsUnlit = unlit;
		cavern = client.getVarbitValue(VarbitID.BRUT_CRAFT_SHIP) > 0 || inCavern(player);
		firemaking = client.getRealSkillLevel(Skill.FIREMAKING);
		agility = client.getBoostedSkillLevel(Skill.AGILITY);
		standard = client.getVarbitValue(VarbitID.SPELLBOOK) == 0;
		eliteFremennik = client.getVarbitValue(VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE) > 0;
		brazierLit = client.getVarbitValue(VarbitID.LUNAR_BRAZIER_LIT) > 0;
		inDream = inDream(player);
		brundt = client.getVarbitValue(VarbitID.DS2_BRUNDT) > 0;
		amik = client.getVarbitValue(VarbitID.DS2_AMIK) > 0;
		lathas = client.getVarbitValue(VarbitID.DS2_LATHAS) > 0;
		var carried = new ArrayList<Integer>();
		var banked = new ArrayList<Integer>();
		for (int group = 0; group < MAP_STOPS.size(); group++)
		{
			int missing = 0;
			for (int piece = 0; piece < MAP_ITEMS[group].length; piece++)
			{
				int id = MAP_ITEMS[group][piece];
				if (client.getVarbitValue(MAP_FLAGS[group][piece]) == 0)
				{
					if (items != null && items.carried(id) > 0) carried.add(id);
					else if (items != null && items.banked(id) > 0) banked.add(id);
					else missing++;
				}
			}
			mapMissing.put(MAP_STOPS.get(group), missing);
		}
		carriedMapPieces = List.copyOf(carried);
		bankedMapPieces = List.copyOf(banked);
		inventoryFree = items == null ? 28 : Math.max(0, 28 - items.inventory.size());
	}

	int mapMissing(Stop stop) { return mapMissing.getOrDefault(stop, 0); }
	boolean has(int item) { return owns.test(item); }

	private boolean needsPartialMapHandIn()
	{
		return stage == 40 && !carriedMapPieces.isEmpty()
			&& mapMissing.values().stream().filter(missing -> missing > 0).findFirst().orElse(0) > inventoryFree;
	}

	List<Integer> mapHandInItems()
	{
		if (needsPartialMapHandIn() || bankedMapPieces.isEmpty()) return carriedMapPieces;
		var batch = new ArrayList<>(carriedMapPieces);
		// Give Dallas the held pieces first if no slots remain. With an empty batch, request one withdrawal
		// so packing can tell the player to free a slot before the next trip to Dallas.
		int withdrawals = carriedMapPieces.isEmpty() ? Math.max(1, inventoryFree) : inventoryFree;
		batch.addAll(bankedMapPieces.subList(0, Math.min(bankedMapPieces.size(), withdrawals)));
		return batch;
	}

	List<Stop> remaining(List<Stop> stops, Stop defaultHead)
	{
		Stop head = stage == 40 ? D2_CHEST_ONE : stage >= 125 && stage < 130 ? D2_AMELIA
			: stage == 130 ? D2_FORGE_LIGHT : stage == 160 ? D2_RECRUIT_BRUNDT : defaultHead;
		if (stage == 105) head = D2_HERB;
		var route = new ArrayList<>(stops.subList(stops.indexOf(head), stops.size()));
		route.removeIf(stop -> mapMissing.containsKey(stop) && mapMissing(stop) == 0);
		if (needsPartialMapHandIn())
		{
			// Replan the remaining searches after Dallas frees inventory space.
			return List.of(D2_MAP_HAND);
		}
		if (stage <= 105 && (owns.test(ItemID.DREAM_VIAL_WEED) || owns.test(ItemID.DREAM_VIAL_FULL)
			|| owns.test(ItemID.EADGAR_GOUTWEED_HERB))) route.remove(D2_HERB);
		if (owns.test(ItemID.DREAM_VIAL_FULL)) route.remove(D2_DREAM_POTION);

		if (zeah >= 20) route.remove(D2_AMELIA);
		if (zeah >= 35) route.remove(D2_CRYPT);
		if (mory >= 25) route.remove(D2_RELDO);
		if (mory >= 35) route.remove(D2_SARAH);
		if (mory >= 50) route.remove(D2_AVA);
		if (mory >= 55) route.remove(D2_SWAMP);
		if (frem >= 10) route.remove(D2_BRUNDT);
		if (frem >= 20) route.remove(D2_TORFINN);
		if (frem >= 30) route.remove(D2_VORKATH);
		if (frem >= 35) route.remove(D2_UNGAEL_KEY);
		if (karam >= 20) route.remove(D2_JUNGLE);
		if (cavern) route.remove(D2_OTTO);
		else if (stage == 130) route.add(0, D2_OTTO);
		if (headsUnlit == 0) route.remove(D2_FORGE_LIGHT);
		if (brundt) route.remove(D2_RECRUIT_BRUNDT);
		if (amik) route.remove(D2_RECRUIT_AMIK);
		if (lathas) route.remove(D2_RECRUIT_ARDY);
		return route;
	}

	static Key key(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.D2_AMELIA: case CheckpointId.D2_CRYPT: return Key.KOUREND;
			case CheckpointId.D2_RELDO: case CheckpointId.D2_SARAH: case CheckpointId.D2_AVA: case CheckpointId.D2_SWAMP: return Key.MORYTANIA;
			case CheckpointId.D2_BRUNDT: case CheckpointId.D2_TORFINN: case CheckpointId.D2_VORKATH: case CheckpointId.D2_UNGAEL_KEY: return Key.FREMENNIK;
			case CheckpointId.D2_JUNGLE: return Key.KARAMJA;
			default: return null;
		}
	}

	static boolean inCavern(WorldPoint point)
	{
		return LunarProgress.in(point, 1727, 5270, 1794, 5385) || LunarProgress.in(point, 1545, 4873, 1567, 4892);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inCavern(point)) return D2_FORGE.destination;
		if (onLithkren(point)) return D2_LITHKREN.destination;
		if (LunarProgress.in(point, 2849, 9640, 2880, 9699)) return D2_CRANDOR.destination;
		if (inShayzienCrypt(point)) return D2_CRYPT.destination;
		if (LunarProgress.in(point, 2810, 9216, 2910, 9295)) return D2_JUNGLE.destination;
		if (inDream(point)) return D2_DREAM_ENTER.destination;
		if (onUngael(point)) return D2_TORFINN.destination;
		if (inFleet(point)) return D2_FLEET.destination;
		return point;
	}

	static boolean onLithkren(WorldPoint point)
	{
		// The rowboat lands on the south-east shore, outside the ruin itself.
		return LunarProgress.in(point, 3520, 3968, 3601, 4031) || LunarProgress.in(point, 3515, 10360, 3570, 10490)
			|| LunarProgress.in(point, 1539, 5059, 1596, 5107);
	}

	static boolean onUngael(WorldPoint point)
	{
		return LunarProgress.in(point, 2240, 4031, 2303, 4095) || LunarProgress.in(point, 2254, 10454, 2294, 10487);
	}

	static TravelLeg toUngael()
	{
		return new TravelLeg(D2_TORFINN.destination, UNGAEL_LANDING, "Torfinn’s dock in Rellekka",
			"Speak to Torfinn on the dock to sail to Ungael.", "Sail to Ungael with Torfinn", 25);
	}

	static TravelLeg leaveUngael(WorldPoint player)
	{
		boolean inLab = player.getY() > 10000;
		String action = inLab ? "Climb out of the Ungael laboratory, then take Torfinn’s boat back to Rellekka."
			: "Take Torfinn’s boat at the south end of Ungael back to Rellekka.";
		return new TravelLeg(inLab ? player : UNGAEL_BOAT, D2_TORFINN.destination, "Ungael return boat", action, action, inLab ? 100 : 25);
	}

	static TravelLeg leaveAncientCavern(WorldPoint player)
	{
		String action = "Return to the lower floor, then ride an aged log out of the Ancient Cavern.";
		// The shore near Hadley’s house is a surface anchor. RuneLite supplies the actual landing tile afterwards.
		return new TravelLeg(player, new WorldPoint(2515, 3430, 0), "Ancient Cavern exit", action, action, 90);
	}

	static boolean inFleet(WorldPoint point)
	{
		return LunarProgress.in(point, 1694, 5528, 1710, 5558) && point.getPlane() == 1
			|| LunarProgress.in(point, 1600, 5600, 1726, 5758);
	}

	static boolean inDream(WorldPoint point)
	{
		return LunarProgress.in(point, 1815, 5196, 1833, 5232) && point.getPlane() == 2;
	}

	static boolean inShayzienCrypt(WorldPoint point)
	{
		return LunarProgress.in(point, 1470, 9910, 1540, 9990) && point.getPlane() >= 1 && point.getPlane() <= 3;
	}

	static TravelLeg leaveShayzienCrypt(WorldPoint player)
	{
		String action = "Retrace the stairs and ladders to the top floor, then climb out to the Graveyard of Heroes.";
		return new TravelLeg(player, D2_CRYPT.destination, "Shayzien crypt exit", action, action, 110);
	}

	static boolean inTrollStronghold(WorldPoint point)
	{
		return LunarProgress.in(point, 2820, 10048, 2901, 10110);
	}

	static TravelLeg leaveTrollStronghold(WorldPoint player)
	{
		String action = "Retrace the stairs through the Troll Stronghold kitchen and leave through the surface entrance.";
		return new TravelLeg(player, D2_HERB.destination, "Troll Stronghold exit", action, action, 55);
	}

	static TravelLeg leaveLithkren(WorldPoint player)
	{
		boolean inRuins = player.getY() > 10000 || player.getPlane() > 0 || LunarProgress.in(player, 1539, 5059, 1596, 5107)
			|| LunarProgress.in(player, 3549, 3990, 3556, 4002);
		String action = inRuins ? "Retrace the stairs and trapdoor to the surface, then take the south-east rowboat back to Fossil Island."
			: "Take the rowboat on the south-east shore back to Fossil Island.";
		return new TravelLeg(inRuins ? player : LITHKREN_LANDING, D2_LITHKREN.destination,
			"Lithkren rowboat", action, action, inRuins ? 85 : 20);
	}
}
