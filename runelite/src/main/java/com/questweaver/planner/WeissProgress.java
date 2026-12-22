package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.helpers.quests.makingfriendswithmyarm.WeissSteppingStones;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntBiFunction;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Story, supplies and arrival location for the quest's mainland and Weiss visits. */
final class WeissProgress
{
	static final WorldPoint DOCK = new WorldPoint(2709, 3735, 0);
	static final WorldPoint LANDING = new WorldPoint(2859, 3967, 0);
	private static final WorldPoint TOWN = new WorldPoint(2877, 3947, 0);
	private static final int BOAT_COST = 45;
	private final WorldPoint player;
	private final IntUnaryOperator owned;
	private final boolean fightInstance;
	private final boolean stonesReady;
	private final boolean knowsSupplies;
	final int phase;
	final boolean hasRope;
	final boolean hasPickaxe;
	final boolean waterReady;

	WeissProgress(Client client, WorldPoint player, int phase, TripSupplies.Snapshot items, IntUnaryOperator owned)
	{
		this.player = player;
		this.phase = phase;
		this.owned = owned;
		fightInstance = prison(player) || inTown(player) && client.isInInstancedRegion() && phase >= 145;
		stonesReady = phase >= 65 && phase < 75 && inCave(player) && WeissSteppingStones.hasCompletePath(client);
		knowsSupplies = items != null && (!items.bankAccess || items.bank.isPresent());
		// Use the wreck on arrival if the tools are still in a distant bank.
		boolean atLanding = phase >= 35 && phase <= 41 && atShore(player) && items != null;
		hasRope = (atLanding ? items.carried(ItemID.ROPE) : owned.applyAsInt(ItemID.ROPE)) > 0;
		hasPickaxe = ItemCollections.PICKAXES.getItems().stream().anyMatch(id -> atLanding
			? items.carried(id) > 0 || items.equipment.stream().anyMatch(stack -> stack.itemId == id)
			: owned.applyAsInt(id) > 0);
		waterReady = items != null && items.carried(ItemID.BUCKET_WATER) > 0;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase < 10) route.add(WEISS_START);
		if (phase < 20) route.add(WEISS_MY_ARM);
		if (phase < 25) route.add(WEISS_LARRY);
		if (phase < 30) route.add(WEISS_LARRY_READY);
		if (phase < 35) route.add(WEISS_SAIL);
		if (phase < 40 && !hasPickaxe) route.add(WEISS_WRECK);
		if (phase < 40) route.add(WEISS_MINE_ATTEMPT);
		if (phase < 45)
		{
			if ((phase >= 40 || hasPickaxe) && (!hasRope || !hasPickaxe)) route.add(WEISS_WRECK);
			route.add(WEISS_CLIMB);
		}
		if (phase < 46 && !inTown(player)) route.add(WEISS_LEDGE);
		if (phase < 50) route.add(WEISS_BOULDER);
		if (phase < 65) route.add(WEISS_SNEAK);
		if (phase < 75)
		{
			if (!stonesReady) route.add(WEISS_STONES);
			route.add(WEISS_CLEAR);
		}
		if (phase < 85) route.add(WEISS_MOTHER);
		if (phase < 110) route.add(WEISS_PLAN);
		if (phase < 120) route.add(WEISS_WISE);
		if (phase < 122 || phase == 125) route.add(WEISS_BUILD_COFFIN);
		if ((phase < 132 || phase == 132 && knowsSupplies) && owned.applyAsInt(ItemID.MY2ARM_POTION) == 0)
			route.add(WEISS_POTION);
		if (phase < 135)
		{
			route.add(WEISS_WISE_POTION);
			route.add(WEISS_COFFIN);
		}
		else if (phase == 135 && owned.applyAsInt(ItemID.MY2ARM_COFFIN) == 0
			&& (knowsSupplies || player != null && player.distanceTo2D(WEISS_COFFIN.destination) <= 12))
		{
			// The dialogue advances before the coffin is picked up. In Draynor the player can still collect it.
			route.add(WEISS_COFFIN);
		}
		if (route.contains(WEISS_COFFIN) || !inTown(player) && !fightInstance)
			route.add(WEISS_CAVE_RETURN);
		if (phase < 140) route.add(WEISS_DELIVERY);
		if (phase < 145) route.add(WEISS_PRISON_PLAN);
		if (phase < 145 || phase < 175 && !fightInstance) route.add(WEISS_PRISON);
		if (phase < 150) route.add(WEISS_MUSHROOM);
		if (phase < 155) route.add(WEISS_SNOWFLAKE);
		if (phase < 160) route.add(WEISS_DONT_KNOW);
		if (phase < 170)
		{
			if (!waterReady) route.add(WEISS_FILL);
			route.add(WEISS_EXTINGUISH);
		}
		if (phase < 175) route.add(WEISS_FIGHT_MOTHER);
		if (phase < 178) route.add(WEISS_AFTER_MY_ARM);
		if (phase < 180) route.add(WEISS_AFTER_WISE);
		if (phase < 185) route.add(WEISS_AFTER_SNOW);
		if (phase < 195)
		{
			if (phase < 190 && owned.applyAsInt(ItemID.MY2ARM_GOATPOO) == 0) route.add(WEISS_DUNG);
			route.add(WEISS_DUNG_HAND);
		}
		if (phase < 196) route.add(WEISS_NOTES);
		route.add(WEISS_FINISH);
		return route;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.WEISS_START: return Map.of(Skill.FIREMAKING, 66);
			case CheckpointId.WEISS_CLIMB: case CheckpointId.WEISS_LEDGE: return Map.of(Skill.AGILITY, 68);
			case CheckpointId.WEISS_CLEAR: return Map.of(Skill.MINING, 72);
			case CheckpointId.WEISS_BUILD_COFFIN: return Map.of(Skill.CONSTRUCTION, 35);
			default: return Map.of();
		}
	}

	static boolean atShore(WorldPoint point)
	{
		return LunarProgress.in(point, 2844, 3959, 2861, 3972);
	}

	static boolean inTown(WorldPoint point)
	{
		return LunarProgress.in(point, 2835, 3915, 2893, 3958) && !LunarProgress.in(point, 2844, 3955, 2860, 3958);
	}

	private static boolean inCave(WorldPoint point)
	{
		return LunarProgress.in(point, 2698, 5777, 2741, 5817);
	}

	private static boolean prison(WorldPoint point)
	{
		return LunarProgress.in(point, 2830, 10326, 2856, 10351);
	}

	static boolean inWeiss(WorldPoint point)
	{
		return atShore(point) || inTown(point) || inCave(point) || prison(point)
			|| LunarProgress.in(point, 2844, 3955, 2860, 3958);
	}

	private static WorldPoint surface(WorldPoint point)
	{
		if (inCave(point)) return LANDING;
		if (prison(point)) return TOWN;
		return point;
	}

	boolean staysInside(Stop stop)
	{
		return inWeiss(player) && inWeiss(stop.destination)
			|| insideStronghold()
			&& MyArmProgress.surface(stop.destination) == MyArmProgress.STRONGHOLD_DOOR;
	}

	boolean insideStronghold()
	{
		return MyArmProgress.inStronghold(player) || MyArmProgress.onRoof(player);
	}

	WorldPoint approach(Stop stop)
	{
		if (!inWeiss(player) && inWeiss(stop.destination)) return DOCK;
		return MyArmProgress.surface(surface(stop.destination));
	}

	TravelLeg boat(Stop stop)
	{
		if (player == null || stop == WEISS_SAIL) return null;
		if (inWeiss(player) && !inWeiss(stop.destination))
			return new TravelLeg(LANDING, DOCK, "Weiss landing",
				"Return to the landing and take Larry’s boat to Rellekka.", "Take Larry’s boat back", BOAT_COST);
		if (inWeiss(stop.destination) && !inWeiss(player) && player.distanceTo2D(DOCK) <= 12)
			return new TravelLeg(DOCK, LANDING, "Larry’s boat",
				"Board Larry’s boat and select Travel to Weiss.", "Travel to Weiss", BOAT_COST);
		return null;
	}

	static TravelLeg arrival(WorldPoint player, boolean carriedBasalt)
	{
		if (carriedBasalt)
			return new TravelLeg(player, NORTH_SNOWFLAKE.destination, "Icy basalt", "Use the carried icy basalt to teleport to Weiss.",
				"Teleport to Weiss", 12);
		if (player.distanceTo2D(DOCK) <= 12)
			return new TravelLeg(DOCK, LANDING, "Larry’s boat", "Board Larry’s boat and select Travel to Weiss.",
				"Travel to Weiss", BOAT_COST);
		return null;
	}

	static int distance(WorldPoint from, WorldPoint to, ToIntBiFunction<WorldPoint, WorldPoint> mainland)
	{
		if (inWeiss(from) && inWeiss(to))
			return surface(from).distanceTo2D(surface(to)) + (inCave(from) != inCave(to) || prison(from) != prison(to) ? 25 : 0);
		if (inWeiss(from)) return surface(from).distanceTo2D(LANDING) + BOAT_COST + mainland.applyAsInt(DOCK, to);
		return mainland.applyAsInt(from, DOCK) + BOAT_COST + LANDING.distanceTo2D(surface(to));
	}
}
