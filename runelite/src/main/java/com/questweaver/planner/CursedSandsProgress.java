package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class CursedSandsProgress
{
	static final WorldPoint ULLEK_ENTRANCE = new WorldPoint(3409, 2848, 0);
	static final WorldPoint MAISA_CAMP = new WorldPoint(3378, 2792, 0);
	static final WorldPoint NECROPOLIS_OBELISK = new WorldPoint(3313, 2720, 0);
	static final WorldPoint AKP = new WorldPoint(3283, 2704, 0);
	private static final WorldPoint AKP_STONES = new WorldPoint(3291, 2700, 0);
	private static final WorldPoint AKP_SHORE = new WorldPoint(3293, 2706, 0);
	static final List<Integer> MEAT = List.of(ItemID.COOKED_MEAT, ItemID.RAW_BEEF, ItemID.RAW_BEAR_MEAT,
		ItemID.RAW_BOAR_MEAT, ItemID.RAW_RAT_MEAT, ItemID.RAW_CHICKEN);
	static final List<Integer> SCEPTRES = List.of(ItemID.PHARAOHS_SCEPTRE, ItemID.PHARAOHS_SCEPTRE_CHARGED,
		ItemID.PHARAOHS_SCEPTRE_CHARGED_INITIAL);

	enum Area { SURFACE, MAGES, LEVERS, RIDDLE, TOMB, PASSAGE, ARENA }

	final int stage;
	final Area area;
	final boolean owesPartisan;
	final boolean owesCirclet;
	final boolean communeAvailable;
	final int circletCharges;
	private final WorldPoint player;
	private final IntPredicate owned;
	private final IntPredicate carried;
	private final boolean pyramidInspected;
	private final boolean tabletRead;
	private final boolean leverSet;
	private final boolean rotating;
	private final boolean inGuardFight;
	private final boolean inAkhFight;

	CursedSandsProgress(Client client, int stage, WorldPoint player, IntPredicate owned, IntPredicate carried)
	{
		this.stage = stage;
		this.player = player;
		this.owned = owned;
		this.carried = carried;
		area = area(player);
		pyramidInspected = client.getVarbitValue(VarbitID.BCS_INVESTIGATED_ENTRY) > 0;
		tabletRead = client.getVarbitValue(VarbitID.BCS_FOUND_MOULD) >= 2;
		var scarabWidget = client.getWidget(750, 3);
		rotating = scarabWidget != null && !scarabWidget.isHidden();
		leverSet = stage == 44 && area == Area.LEVERS && leverPulled(client);
		boolean localInstance = client.isInInstancedRegion() && necropolis(player);
		inGuardFight = stage == 18 && (localInstance || npcLoaded(client, NpcID.BCS_NECROPOLIS_HEADGUARD_COMBAT));
		inAkhFight = stage == 98 && (localInstance || npcLoaded(client, NpcID.BCS_MENAPHITE_AKH_COMBAT));
		owesPartisan = client.getVarbitValue(VarbitID.BCS_OWED_PARTISAN) > 0;
		owesCirclet = client.getVarbitValue(VarbitID.BCS_OWED_CIRCLET) > 0;
		communeAvailable = client.getVarbitValue(VarbitID.PHARAOHS_SCEPTRE_NECROPOLIS) == 0
			&& SCEPTRES.stream().anyMatch(owned::test);
		circletCharges = client.getVarbitValue(VarbitID.BUFF_WATER_CIRCLET_CHARGES);
	}

	private static boolean leverPulled(Client client)
	{
		var view = client.getTopLevelWorldView();
		if (view == null || view.getScene() == null) return false;
		var local = LocalPoint.fromWorld(view, BCS_LEVER_S.destination);
		if (local == null) return false;
		var tile = view.getScene().getTiles()[0][local.getSceneX()][local.getSceneY()];
		if (tile == null) return false;
		if (tile.getWallObject() != null && tile.getWallObject().getId() == ObjectID.BCS_TOMB_LEVER_ON) return true;
		for (var object : tile.getGameObjects())
		{
			if (object != null && object.getId() == ObjectID.BCS_TOMB_LEVER_ON) return true;
		}
		return false;
	}

	private static boolean npcLoaded(Client client, int id)
	{
		var view = client.getTopLevelWorldView();
		if (view == null || view.npcs() == null) return false;
		for (var npc : view.npcs())
		{
			if (npc != null && npc.getId() == id) return true;
		}
		return false;
	}

	static Area area(WorldPoint point)
	{
		if (point == null || point.getY() < 9217 || point.getY() > 9277) return Area.SURFACE;
		if (inside(point, 3433, 9240, 3446, 9256, 2)) return Area.MAGES;
		if (inside(point, 3404, 9241, 3432, 9255, 2))
			return point.getX() >= 3428 ? Area.PASSAGE : Area.ARENA;
		if (inside(point, 3406, 9217, 3440, 9277, 0)) return Area.LEVERS;
		if (inside(point, 3390, 9240, 3405, 9256, 0)) return Area.RIDDLE;
		if (inside(point, 3365, 9240, 3389, 9254, 0)) return Area.TOMB;
		return Area.SURFACE;
	}

	static boolean ullek(WorldPoint point)
	{
		return inside(point, 3388, 2803, 3416, 2821, 0) || inside(point, 3388, 2821, 3445, 2858, 0)
			|| inside(point, 3393, 2793, 3404, 2803, 0) || inside(point, 3400, 2799, 3412, 2802, 0);
	}

	static boolean necropolis(WorldPoint point)
	{
		return inside(point, 3274, 2688, 3390, 2764, 0);
	}

	static boolean akpIsland(WorldPoint point)
	{
		return inside(point, 3275, 2698, 3291, 2710, 0);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return area(point) == Area.SURFACE ? point : ULLEK_ENTRANCE;
	}

	boolean insideSurfaceFight()
	{
		return inGuardFight || inAkhFight;
	}

	static TravelLeg akpCrossing(boolean mainlandBound)
	{
		return new TravelLeg(mainlandBound ? AKP_STONES : AKP_SHORE, mainlandBound ? AKP_SHORE : AKP_STONES,
			"Necropolis stepping stones", "Cross the stepping stones between the fairy ring and the Necropolis.",
			"Cross the stepping stones", 12);
	}

	private static boolean inside(WorldPoint point, int west, int south, int east, int north, int plane)
	{
		return point != null && point.getPlane() == plane && point.getX() >= west && point.getX() <= east
			&& point.getY() >= south && point.getY() <= north;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (stage < 2) route.add(BCS_START);
		if (stage < 4 || stage < 6 && !owned.test(ItemID.BCS_MAISA_MESSAGE)) route.add(BCS_MESSAGE);
		if (stage < 6) route.add(BCS_READ_MESSAGE);
		if (stage < 14) route.add(BCS_MAISA);
		if (communeAvailable && stage >= 14 && stage < 26 && necropolis(player)) route.add(BCS_COMMUNE);
		if (stage < 16 && !pyramidInspected) route.add(BCS_PYRAMID);
		if (stage < 18 || stage == 18 && !inGuardFight) route.add(BCS_GUARD_START);
		if (stage < 20) route.add(BCS_GUARD);
		if (stage < 22) route.add(BCS_AFTER_GUARD);
		if (stage < 26) route.add(BCS_CLIFFS);
		if (stage < 38) addEmblem(route);
		if (stage < 68) addDungeon(route);
		if (stage < 72)
		{
			appendDungeonExit(route, stage < 68 ? Area.ARENA : area);
			if (stage < 68 || ullek(player) || area != Area.SURFACE) route.add(BCS_RUINS_OUT);
			route.add(BCS_NARDAH);
		}
		if (stage < 76)
		{
			if (MEAT.stream().noneMatch(owned::test)) route.add(BCS_BEEF);
			route.add(BCS_STONES);
		}
		if (stage < 80)
		{
			if (!owned.test(ItemID.BCS_LILY)) route.add(BCS_LILY);
			route.add(BCS_ZAHUR_LILY);
		}
		if (stage < 82) route.add(BCS_ZAHUR);
		if (stage < 84) route.add(BCS_CHEMISTRY);
		if (stage < 88 || stage < 90 && !owned.test(ItemID.BCS_CURE_CRATE)) route.add(BCS_GET_CURE);
		if (stage < 90) route.add(BCS_DELIVER_CURE);
		if (stage < 92) route.add(BCS_SOPHANEM);
		if (stage < 98 || stage == 98 && !inAkhFight) route.add(BCS_AKH_START);
		if (stage < 100) route.add(BCS_AKH);
		if (stage < 102) route.add(BCS_OSMAN);
		route.add(BCS_FINISH);
		return route;
	}

	private void addEmblem(List<Stop> route)
	{
		boolean hasEmblem = owned.test(ItemID.BCS_EMBLEM);
		boolean hasMould = owned.test(ItemID.BCS_EMBLEM_MOULD);
		boolean hasChest = owned.test(ItemID.BCS_CHEST);
		boolean dig = stage < 36 && !hasEmblem && !hasMould && !hasChest;
		boolean insideRuins = ullek(player);
		if (stage < 32 && !owned.test(ItemID.TINDERBOX))
		{
			if (insideRuins) route.add(BCS_RUINS_OUT_LIGHT);
			route.add(BCS_TINDERBOX);
			insideRuins = false;
		}
		if (dig && !owned.test(ItemID.SPADE))
		{
			if (insideRuins) route.add(BCS_RUINS_OUT_LIGHT);
			route.add(BCS_SPADE);
			insideRuins = false;
		}
		if (stage < 32)
		{
			if (!insideRuins) route.add(BCS_RUINS_IN);
			insideRuins = true;
			if (stage < 28) route.add(BCS_FURNACE);
			if (stage < 30) route.add(BCS_COAL);
			route.add(BCS_FIRE);
		}
		if (dig && !tabletRead)
		{
			if (!owned.test(ItemID.BCS_TABLET))
			{
				if (!insideRuins) route.add(BCS_RUINS_IN);
				insideRuins = true;
				route.add(BCS_WELL);
			}
			route.add(BCS_READ_TABLET);
		}
		if (dig)
		{
			if (insideRuins) route.add(BCS_RUINS_OUT_DIG);
			insideRuins = false;
			route.add(BCS_DIG);
		}
		if (!hasEmblem && stage < 36)
		{
			if (!hasMould) route.add(BCS_OPEN_CHEST);
			if (!insideRuins) route.add(BCS_RUINS_BACK);
			insideRuins = true;
			route.add(BCS_CAST);
		}
		if (!rotating)
		{
			if (!insideRuins) route.add(BCS_RUINS_BACK);
			route.add(BCS_PILLAR);
		}
		route.add(BCS_ROTATE);
	}

	private void addDungeon(List<Stop> route)
	{
		Area predicted = area;
		if (predicted == Area.SURFACE)
		{
			if (stage >= 38 && !ullek(player)) route.add(BCS_RUINS_BACK);
			route.add(stage < 42 ? BCS_ENTER : BCS_REENTER);
			predicted = Area.MAGES;
		}
		if (stage < 42) route.add(BCS_MAGES);
		boolean recoverKey = stage == 56 && !(area == Area.SURFACE ? owned : carried).test(ItemID.BCS_TOMB_KEY);
		if (stage < 56 || recoverKey)
		{
			if (predicted == Area.MAGES) route.add(BCS_DOWN);
			if (stage < 46)
			{
				if (!leverSet) route.add(BCS_LEVER_S);
				route.add(BCS_LEVER_N);
			}
			if (predicted != Area.RIDDLE && predicted != Area.TOMB) route.add(BCS_RIDDLE_DOOR);
			if (stage < 48) route.add(BCS_RIDDLE);
			if (predicted != Area.TOMB) route.add(BCS_TOMB_DOOR);
			if (stage < 54) route.add(BCS_SPIRIT);
			route.add(BCS_KEY);
			predicted = Area.TOMB;
		}
		if (predicted == Area.TOMB) route.add(BCS_TOMB_BACK);
		if (predicted == Area.TOMB || predicted == Area.RIDDLE) route.add(BCS_RIDDLE_BACK);
		if (predicted == Area.TOMB || predicted == Area.RIDDLE || predicted == Area.LEVERS)
		{
			route.add(BCS_UP);
			predicted = Area.MAGES;
		}
		if (stage < 62)
		{
			if (predicted == Area.MAGES) route.add(stage <= 56 ? BCS_UNLOCK_BOSS : BCS_BOSS_DOOR);
			if (predicted == Area.PASSAGE) route.add(BCS_PRIEST_INNER);
			route.add(BCS_CHAMPION);
			predicted = Area.ARENA;
		}
		if (predicted == Area.MAGES) route.add(BCS_PRIEST_OUTER);
		if (predicted != Area.ARENA) route.add(BCS_PRIEST_INNER);
		route.add(BCS_SCABARAS);
	}

	private static void appendDungeonExit(List<Stop> route, Area start)
	{
		if (start == Area.TOMB) route.add(BCS_TOMB_BACK);
		if (start == Area.TOMB || start == Area.RIDDLE) route.add(BCS_RIDDLE_BACK);
		if (start == Area.TOMB || start == Area.RIDDLE || start == Area.LEVERS) route.add(BCS_UP);
		if (start == Area.ARENA) route.add(BCS_LEAVE_ARENA);
		if (start == Area.ARENA || start == Area.PASSAGE) route.add(BCS_LEAVE_PASSAGE);
		if (start != Area.SURFACE) route.add(BCS_LEAVE_DUNGEON);
	}

	List<Stop> outstandingRewards()
	{
		var claims = new ArrayList<Stop>();
		if (owesCirclet) claims.add(BCS_CIRCLET);
		if (owesPartisan) claims.add(BCS_PARTISAN);
		return claims;
	}
}
