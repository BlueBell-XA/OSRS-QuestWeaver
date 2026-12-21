package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class ElidProgress
{
	static final WorldPoint WATERFALL = new WorldPoint(3370, 3132, 0);
	static final WorldPoint CREVICE = new WorldPoint(3373, 2905, 0);
	static final List<Integer> KNIVES = List.of(ItemID.KNIFE, ItemID.FLETCHING_KNIFE);

	enum Channel
	{
		STAB(ELID_WHITE, ELID_WHITE_DOOR, ELID_THIEVE, VarbitID.ELID_WHITEGOLEM, VarbitID.ELID_THIEVINGCHANNEL, Skill.THIEVING),
		SLASH(ELID_GREY, ELID_GREY_DOOR, ELID_MINE, VarbitID.ELID_GREYGOLEM, VarbitID.ELID_MININGCHANNEL, Skill.MINING),
		CRUSH(ELID_BLACK, ELID_BLACK_DOOR, ELID_SHOOT, VarbitID.ELID_BLACKGOLEM, VarbitID.ELID_RANGINGCHANNEL, Skill.RANGED);

		final Stop fight, door, clear;
		final int defeated, cleared;
		final Skill skill;

		Channel(Stop fight, Stop door, Stop clear, int defeated, int cleared, Skill skill)
		{
			this.fight = fight;
			this.door = door;
			this.clear = clear;
			this.defeated = defeated;
			this.cleared = cleared;
			this.skill = skill;
		}
	}

	final int stage;
	final int attack;
	final boolean ropeObservedAtSource;
	final boolean ropeObservedAtCrevice;
	final boolean topMissing;
	final boolean bottomMissing;
	private final boolean[] defeated = new boolean[3];
	private final boolean[] cleared = new boolean[3];
	private final WorldPoint player;
	private final IntPredicate has;
	private final Map<Stop, Integer> boosts;

	ElidProgress(Client client, int stage, WorldPoint player, IntPredicate owned, IntPredicate ready)
	{
		this.stage = stage;
		attack = client.getRealSkillLevel(Skill.ATTACK);
		this.player = player;
		has = internal(player) ? ready : owned;
		topMissing = !has.test(ItemID.ELID_ROBETOP);
		bottomMissing = !has.test(ItemID.ELID_ROBEBOTTOMS);
		for (Channel channel : Channel.values())
		{
			defeated[channel.ordinal()] = client.getVarbitValue(channel.defeated) > 0;
			cleared[channel.ordinal()] = stage >= 30 || client.getVarbitValue(channel.cleared) > 0;
		}
		ropeObservedAtSource = observedObject(client, player, WATERFALL, ObjectID.ELID_CLIMBING_ROPE_ROOT);
		// The crevice click target is present before the rope is attached. Use the rope object itself as evidence.
		ropeObservedAtCrevice = observedObject(client, player, CREVICE, ObjectID.ELID_CLIMBING_ROPE);
		int ranged = Math.min(client.getRealSkillLevel(Skill.RANGED), client.getBoostedSkillLevel(Skill.RANGED));
		boosts = Map.of(
			ELID_KEY, boostItem(client, Skill.MAGIC, 33, 2, ItemID.WIZARDS_MIND_BOMB),
			ELID_THIEVE, boostItem(client, Skill.THIEVING, 37, 1, ItemID.BANDIT_BREW),
			ELID_MINE, Math.max(boostItem(client, Skill.MINING, 37, 1, ItemID.DWARVEN_STOUT),
				boostItem(client, Skill.MINING, 37, 2, ItemID.MATURE_DWARVEN_STOUT)),
			ELID_SHOOT, boostItem(client, Skill.RANGED, 37, 4 + ranged / 10,
				ItemID._1DOSERANGERSPOTION, ItemID._2DOSERANGERSPOTION, ItemID._3DOSERANGERSPOTION, ItemID._4DOSERANGERSPOTION));
	}

	private int boostItem(Client client, Skill skill, int threshold, int increase, int... items)
	{
		int current = client.getBoostedSkillLevel(skill);
		if (current >= threshold || Math.min(current, client.getRealSkillLevel(skill)) + increase < threshold) return 0;
		for (int item : items) if (has.test(item)) return item;
		return 0;
	}

	int boost(Stop stop)
	{
		return boosts.getOrDefault(stop, 0);
	}

	private static boolean observedObject(Client client, WorldPoint player, WorldPoint anchor, int id)
	{
		if (player == null || player.distanceTo2D(anchor) > 16) return false;
		var view = client.getTopLevelWorldView();
		if (view == null || view.getScene() == null) return false;
		var local = LocalPoint.fromWorld(view, anchor);
		if (local == null) return false;
		var tile = view.getScene().getTiles()[anchor.getPlane()][local.getSceneX()][local.getSceneY()];
		if (tile == null) return false;
		if (tile.getDecorativeObject() != null && tile.getDecorativeObject().getId() == id) return true;
		if (tile.getGroundObject() != null && tile.getGroundObject().getId() == id) return true;
		for (var object : tile.getGameObjects())
		{
			if (object != null && object.getId() == id) return true;
		}
		return false;
	}

	static boolean source(WorldPoint point)
	{
		return LunarProgress.in(point, 3336, 9532, 3384, 9600);
	}

	private static boolean entrance(WorldPoint point)
	{
		return LunarProgress.in(point, 3343, 9532, 3356, 9544);
	}

	static boolean crevice(WorldPoint point)
	{
		return LunarProgress.in(point, 3362, 9298, 3380, 9329);
	}

	static boolean internal(WorldPoint point)
	{
		return source(point) || crevice(point);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (source(point)) return WATERFALL;
		return crevice(point) ? CREVICE : point;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		if (stop == ELID_KEY) return Map.of(Skill.MAGIC, 33);
		for (Channel channel : Channel.values())
			if (stop == channel.clear) return Map.of(channel.skill, 37);
		return Map.of();
	}

	boolean needsCombat(Channel channel)
	{
		return !cleared[channel.ordinal()] && !defeated[channel.ordinal()];
	}

	boolean pending(Channel channel)
	{
		return !cleared[channel.ordinal()];
	}

	boolean insideFor(Stop stop)
	{
		if (crevice(player)) return true;
		if (!source(player)) return false;
		if (entrance(player) || stop == ELID_SOURCE_OUT || stop == ELID_SPIRITS || stop == ELID_NORTH) return true;
		for (Channel channel : Channel.values())
			if (stop == channel.clear && inRoom(channel, player)) return true;
		return false;
	}

	List<Stop> prefix()
	{
		if (stage >= 35) return List.of();
		var route = new ArrayList<Stop>();
		if (stage < 10) route.add(ELID_START);
		boolean needsEntrance = !source(player) || entrance(player);
		if (stage < 20 || needsEntrance && !has.test(ItemID.ELID_BALLAD))
			route.add(ELID_BALLAD);
		if (!needsEntrance) return route;
		boolean tornTopMissing = topMissing && !has.test(ItemID.ELID_ROBETOP_TORN);
		boolean tornBottomMissing = bottomMissing && !has.test(ItemID.ELID_ROBEBOTTOMS_TORN);
		boolean missingKey = !has.test(ItemID.ELID_KEY);
		if (source(player) && (tornTopMissing || tornBottomMissing || topMissing || bottomMissing || missingKey
			|| !has.test(ItemID.ELID_BALLAD)))
		{
			route.clear();
			route.add(ELID_SOURCE_RESTOCK);
			if (!has.test(ItemID.ELID_BALLAD)) route.add(ELID_BALLAD);
		}
		if (tornTopMissing || tornBottomMissing) route.add(ELID_CUPBOARD);
		if (topMissing) route.add(ELID_SEW_TOP);
		if (bottomMissing) route.add(ELID_SEW_BOTTOM);
		if (missingKey) route.add(ELID_KEY);
		if (!source(player) || route.contains(ELID_SOURCE_RESTOCK)) route.add(ELID_ENTER);
		route.add(ELID_ROBE_DOOR);
		return route;
	}

	List<Stop> lane(Channel channel)
	{
		if (!pending(channel)) return List.of();
		if (needsCombat(channel)) return List.of(channel.fight, channel.door, channel.clear);
		if (inRoom(channel, player)) return List.of(channel.clear);
		return List.of(channel.door, channel.clear);
	}

	private static boolean inRoom(Channel channel, WorldPoint point)
	{
		switch (channel)
		{
			case STAB: return LunarProgress.in(point, 3360, 9535, 3369, 9541);
			case SLASH: return LunarProgress.in(point, 3375, 9543, 3381, 9550);
			default: return LunarProgress.in(point, 3373, 9553, 3380, 9561);
		}
	}

	List<Stop> suffix()
	{
		var route = new ArrayList<Stop>();
		if (stage < 30) route.add(ELID_NORTH);
		if (stage < 35) route.add(ELID_SPIRITS);
		if (stage < 35 || source(player)) route.add(ELID_SOURCE_OUT);
		if (stage < 40) route.add(ELID_MAYOR);
		boolean statuette = has.test(ItemID.ELID_STATUETTE);
		if (stage < 55 || !statuette)
		{
			boolean sole = has.test(ItemID.ELID_SOLE);
			if (!sole && stage < 55)
			{
				if (crevice(player)) route.add(ELID_CREVICE_RESTOCK);
				if (!has.test(ItemID.ELID_SHOES)) route.add(ELID_SHOES);
				route.add(ELID_SOLE);
			}
			if (!crevice(player) || route.contains(ELID_CREVICE_RESTOCK)) route.add(ELID_CREVICE);
			if (stage < 50) route.add(ELID_GENIE);
			route.add(ELID_TRADE);
		}
		if (stage < 55 || !statuette || crevice(player)) route.add(ELID_CREVICE_OUT);
		route.add(ELID_FINISH);
		return route;
	}
}
