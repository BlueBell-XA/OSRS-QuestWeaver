package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Harmony's repairs, shipping crate and surgery hand-ins each have independent game evidence. */
final class BrainRobberyProgress
{
	static final WorldPoint MOS_HARBOUR = new WorldPoint(3681, 2963, 0);
	private final WorldPoint player;
	private final IntUnaryOperator quantity;
	private final boolean ironman;
	final boolean canCraftCats;
	final boolean stairs;
	private final boolean readBook;
	private final int fenk;
	private final int crate;
	private final int door;
	private final boolean bossAppeared;
	final int clamps;
	final int tongs;
	final int jars;
	final int staples;
	final int hammers;

	BrainRobberyProgress(Client client, WorldPoint player, IntUnaryOperator quantity, boolean ironman)
	{
		this.player = player;
		this.quantity = quantity;
		this.ironman = ironman;
		canCraftCats = client.getRealSkillLevel(Skill.CRAFTING) >= 16;
		stairs = client.getVarbitValue(VarbitID.BRAIN_BROKEN_STEPS) >= 1;
		readBook = client.getVarbitValue(VarbitID.BRAIN_READ_PRAYERS) >= 1;
		fenk = client.getVarbitValue(VarbitID.BRAIN_FENK_PUZZLE);
		crate = client.getVarbitValue(VarbitID.BRAIN_CRATE);
		door = client.getVarbitValue(VarbitID.BRAIN_BARREL_SETUP);
		bossAppeared = client.getVarbitValue(VarbitID.BRAIN_SEEN_WALLBREAKER) >= 1;
		clamps = outstanding(client, VarbitID.BRAIN_CLAMP_GIVEN, 1);
		tongs = outstanding(client, VarbitID.BRAIN_TONGS_GIVEN, 1);
		jars = outstanding(client, VarbitID.BRAIN_JARS_GIVEN, 3);
		staples = outstanding(client, VarbitID.BRAIN_STAPLES_GIVEN, 30);
		hammers = outstanding(client, VarbitID.BRAIN_HAMMER_GIVEN, 1);
	}

	List<Stop> remaining(int stage)
	{
		var route = new ArrayList<Stop>();
		if (stage < 10)
		{
			if (!mos(player) && !harmony(player)) route.add(BRA_PASSAGE);
			route.add(BRA_START);
		}
		if (stage < 20)
		{
			if (!underwater(player) && !peepRoom(player)) route.add(BRA_TUNNEL);
			if (!stairs) route.add(BRA_STAIRS);
			route.add(BRA_SPY);
		}
		if (stage < 30) route.add(BRA_REPORT);
		if (stage < 50)
		{
			if (!has(ItemID.BRAIN_FOG_BOOK)) route.add(BRA_BOOK);
			if (!readBook || !has(ItemID.BRAIN_FOG_BOOK)) route.add(BRA_READ);
			if (!harmony(player) || route.contains(BRA_BOOK)) route.add(BRA_BOOK_RETURN);
			route.add(BRA_PRAY);
		}
		if (stage < 60) route.add(BRA_CURE_REPORT);
		if (stage < 70) shipping(route);
		if (stage < 80)
		{
			if (!harmony(player) || route.contains(BRA_SHIP)) route.add(BRA_DOCTOR_RETURN);
			route.add(BRA_TOOLS_LIST);
		}
		else if (!harmony(player)) route.add(BRA_DOCTOR_RETURN);
		if (stage < 100) surgery(route);
		if (stage < 110) route.add(BRA_MONKS_REPORT);
		if (stage < 120)
		{
			if (!bossAppeared) route.add(BRA_MIGOR);
			route.add(BRA_BOSS);
		}
		route.add(BRA_FINISH);
		return route;
	}

	private void shipping(List<Stop> route)
	{
		if (fenk < 2) route.add(BRA_DOCTOR);
		// Rufus only issues the shipping order after inspecting the filled crate.
		if (fenk < 3) route.add(BRA_RUFUS);
		if (crate < 4 && missingCats() > 0) route.add(BRA_CATS);
		if (crate < 2) route.add(BRA_WALLS);
		if (crate < 3) route.add(BRA_BOTTOM);
		if (crate < 4) route.add(BRA_FILL);
		if (crate < 5) route.add(BRA_WHISTLE);
		route.add(BRA_SHIP);
	}

	private void surgery(List<Stop> route)
	{
		if (door < 5)
		{
			if (door < 2 && !has(ItemID.BRAIN_INV_GUN_POWDER_BARREL) || door < 3 && !has(ItemID.BRAIN_FUSE)
				|| door < 4 && !has(ItemID.TINDERBOX)) route.add(BRA_SHIP_SUPPLIES);
			if (door < 2) route.add(BRA_PLACE_KEG);
			if (door < 3) route.add(BRA_PLACE_FUSE);
			route.add(BRA_OPEN_DOOR);
		}
		if (clamps > quantity.applyAsInt(ItemID.BRAIN_INV_CRANIAL_CLAMP) || tongs > quantity.applyAsInt(ItemID.BRAIN_INV_TONGS)
			|| jars > quantity.applyAsInt(ItemID.BRAIN_INV_BELL_JAR) || staples > quantity.applyAsInt(ItemID.BRAIN_INV_SKULL_STAPLE))
			route.add(BRA_SOREBONES);
		route.add(BRA_TOOLS_HAND_IN);
	}

	int missingCats()
	{
		return Math.max(0, 10 - quantity.applyAsInt(ItemID.BRAIN_INV_WOODEN_CAT));
	}

	Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.BRA_STAIRS: case CheckpointId.BRA_BOTTOM: return Map.of(Skill.CONSTRUCTION, 30);
			case CheckpointId.BRA_PRAY: return Map.of(Skill.PRAYER, 50);
			case CheckpointId.BRA_CATS: return ironman ? Map.of(Skill.CRAFTING, 16) : Map.of();
			default: return Map.of();
		}
	}

	private boolean has(int item)
	{
		return quantity.applyAsInt(item) > 0;
	}

	private static int outstanding(Client client, int flag, int required)
	{
		return Math.max(0, required - client.getVarbitValue(flag));
	}

	static boolean harmony(WorldPoint point)
	{
		return in(point, 3771, 2813, 3840, 2881) || underwater(point) || windmillBasement(point);
	}

	static boolean mos(WorldPoint point)
	{
		return in(point, 3642, 2924, 3855, 3077);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (underwater(point)) return BRA_TUNNEL.destination;
		if (windmillBasement(point)) return BRA_REPORT.destination;
		return point;
	}

	private static boolean underwater(WorldPoint point)
	{
		return in(point, 3777, 9242, 3835, 9267);
	}

	private static boolean peepRoom(WorldPoint point)
	{
		return in(point, 3817, 2842, 3821, 2846);
	}

	private static boolean windmillBasement(WorldPoint point)
	{
		return in(point, 3778, 9219, 3792, 9232);
	}

	private static boolean in(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX && point.getY() >= minY && point.getY() <= maxY;
	}
}
