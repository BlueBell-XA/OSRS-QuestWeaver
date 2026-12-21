package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class DorgeshuunProgress
{
	static final List<Integer> DISGUISE = List.of(ItemID.HAM_HOOD, ItemID.HAM_SHIRT, ItemID.HAM_ROBE,
		ItemID.HAM_GLOVES, ItemID.HAM_BOOTS, ItemID.HAM_CLOAK, ItemID.HAM_BADGE);
	private static final Map<Stop, Integer> CHECKED_STEPS = Map.ofEntries(
		Map.entry(DORG_DUKE, VarbitID.DTTD_TOUR_DUKE), Map.entry(DORG_SUN, VarbitID.DTTD_TOUR_SUN),
		Map.entry(DORG_CITIZEN, VarbitID.DTTD_TOUR_CITIZENS), Map.entry(DORG_CHURCH, VarbitID.DTTD_TOUR_PRIEST),
		Map.entry(DORG_GOBLIN, VarbitID.DTTD_TOUR_GOBLINS), Map.entry(DORG_SHOP, VarbitID.DTTD_TOUR_SHOP),
		Map.entry(DORG_GUARD_ONE, VarbitID.DTTD_GUARD_1_DEAD), Map.entry(DORG_GUARD_TWO, VarbitID.DTTD_GUARD_2_DEAD),
		Map.entry(DORG_GUARD_THREE, VarbitID.DTTD_GUARD_3_DEAD), Map.entry(DORG_GUARD_FOUR, VarbitID.DTTD_GUARD_4_DEAD),
		Map.entry(DORG_GUARD_FIVE, VarbitID.DTTD_GUARD_5_DEAD));
	private static final WorldPoint SWAMP_ENTRANCE = new WorldPoint(3169, 3172, 0);
	private final TreeSet<Stop> satisfied = new TreeSet<Stop>();
	private final TripSupplies.Snapshot items;
	private final IntPredicate owns;
	private final WorldPoint player;
	final int stage;
	final boolean following;
	final boolean clearedRubble;
	final boolean necklaceRoute;
	final boolean collectingTears;
	final int handsOccupied;
	private final boolean talkedToJohanhus;
	private final boolean millGuardsCleared;

	DorgeshuunProgress(Client client, TripSupplies.Snapshot items, IntPredicate owns, int stage, WorldPoint player,
		boolean completedTears)
	{
		this.items = items;
		this.owns = owns;
		this.player = player;
		this.stage = stage;
		int follower = client.getVarpValue(VarPlayerID.FOLLOWER_NPC) >> 16;
		following = follower == NpcID.DTTD_ZANIK_FOLLOWER || follower == NpcID.DTTD_ZANIK_FOLLOWER_HAM;
		clearedRubble = client.getVarbitValue(VarbitID.LOST_TRIBE_HOLE_2_DUG) > 0;
		necklaceRoute = completedTears && ItemCollections.GAMES_NECKLACES.getItems().stream().anyMatch(owns::test);
		collectingTears = client.getVarbitValue(VarbitID.DTTD_COLLECTING_TEARS) > 0;
		handsOccupied = TripSupplies.occupiedHands(client);
		talkedToJohanhus = client.getVarbitValue(VarbitID.DTTD_TOUR_HAM_JOHANHUS) > 0;
		millGuardsCleared = client.getVarbitValue(VarbitID.DTTD_MILL_GUARDS_DEAD) >= 3;
		CHECKED_STEPS.forEach((stop, flag) -> {
			if (client.getVarbitValue(flag) > 0) satisfied.add(stop);
		});
	}

	int equippedPieces(int id)
	{
		return items == null ? 0 : items.equipment.stream().anyMatch(item -> item.itemId == id) ? 1 : 0;
	}

	private boolean needsClothing(int sets)
	{
		return items == null || DISGUISE.stream().anyMatch(id -> items.carried(id) + items.banked(id) + equippedPieces(id) < sets);
	}

	List<Stop> remaining(List<Stop> stops, Stop defaultHead)
	{
		Stop clothing = items != null && items.ironman ? DORG_ROBES : DORG_BUY;
		Stop head = defaultHead;
		switch (stage)
		{
			case 1: case 2: head = needsClothing(2) ? clothing : DORG_ZANIK; break;
			case 3: head = DORG_DUKE; break;
			case 4: head = talkedToJohanhus && LostTribeProgress.inHamHideout(player) ? DORG_DEACON : DORG_HAM; break;
			case 5: head = inStoreroom(player) ? DORG_GUARD_ONE : DORG_STORE; break;
			case 6: head = owns.test(ItemID.DTTD_DEAD_ZANIK) ? DORG_RUBBLE : DORG_BODY; break;
			case 9: head = inMill(player) ? DORG_MILL_GUARDS : owns.test(ItemID.DTTD_ZANIK_CRATE) ? DORG_MILL : DORG_CRATE; break;
			case 10: head = millGuardsCleared ? DORG_SIGMUND : DORG_MILL_GUARDS; break;
			default: break;
		}

		var route = new ArrayList<>(stops.subList(stops.indexOf(head), stops.size()));
		route.removeIf(satisfied::contains);
		route.remove(clothing == DORG_ROBES ? DORG_BUY : DORG_ROBES);
		if (stage == 0 && !needsClothing(2)) route.remove(clothing);
		if (clearedRubble || necklaceRoute || inSwamp(player) || inJunaRoom(player)) route.remove(DORG_RUBBLE);
		if (millGuardsCleared) route.remove(DORG_MILL_GUARDS);
		boolean needsFollower = stage >= 3 && stage <= 5 && !inStoreroom(player) && !LostTribeProgress.inHamHideout(player)
			|| stage == 9 && head == DORG_CRATE;
		if (needsFollower && !following) route.add(0, DORG_ZANIK);
		if ((stage == 4 || stage == 5 && !inStoreroom(player) || stage == 9 && !inMill(player)) && needsClothing(1))
			route.add(0, clothing);
		return route;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.DORG_STORE: return Map.of(Skill.THIEVING, 23);
			case CheckpointId.DORG_GUARD_TWO: return Map.of(Skill.AGILITY, 23);
			default: return Map.of();
		}
	}

	static boolean inStoreroom(WorldPoint point) { return LunarProgress.in(point, 2566, 5185, 2577, 5204); }
	static boolean inSwamp(WorldPoint point) { return LunarProgress.in(point, 3138, 9536, 3261, 9601); }
	static boolean inJunaRoom(WorldPoint point) { return LunarProgress.in(point, 3205, 9484, 3263, 9537); }
	static boolean inMill(WorldPoint point)
	{
		return LunarProgress.in(point, 3204, 9661, 3246, 9663) || LunarProgress.in(point, 1991, 5056, 2030, 5097);
	}

	static WorldPoint entrance(WorldPoint point)
	{
		if (inStoreroom(point)) return DORG_HAM.destination;
		if (inMill(point)) return DORG_MILL.destination;
		if (inJunaRoom(point) || inSwamp(point)) return SWAMP_ENTRANCE;
		return point;
	}
}
