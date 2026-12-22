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
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Uses the patch and barrel counters to resume the brewery's two collection jobs. */
final class RumDealProgress
{
	static final List<Integer> SEA_CREATURES = List.of(ItemID.DEAL_SLUGLING, ItemID.DEAL_KARAMTHULHU, ItemID.INACTIVEPET_SQUID);
	static final WorldPoint LANDING = new WorldPoint(2151, 5088, 0);
	private final WorldPoint player;
	private final IntUnaryOperator quantity;
	private final int patch;
	private final int barrel;
	private final boolean canFish;
	private final boolean spiritPresent;

	RumDealProgress(Client client, WorldPoint player, IntUnaryOperator quantity)
	{
		this.player = player;
		this.quantity = quantity;
		patch = client.getVarbitValue(VarbitID.DEAL_FARMING);
		barrel = Math.max(0, Math.min(5, client.getVarbitValue(VarbitID.DEAL_BARREL)));
		canFish = client.getBoostedSkillLevel(Skill.FISHING) >= 50;
		spiritPresent = spiritPresent(client, player);
	}

	List<Stop> remaining(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase < 2 || !onIsland(player)) route.add(RUM_START);
		if (phase < 3 || phase < 5 && patch < 4 && !has(ItemID.DEAL_BLINDWEED_SEED)) route.add(RUM_SEED);
		if (phase < 5 && !has(ItemID.DEAL_BLINDWEED))
		{
			if (patch < 3) route.add(RUM_RAKE);
			if (patch < 4) route.add(RUM_PLANT);
			if (patch < 5) route.add(RUM_WAIT);
			route.add(RUM_HARVEST);
		}
		if (phase < 6) route.add(RUM_PLANT_REPORT);
		if (phase < 7) route.add(RUM_ADD_PLANT);
		if (phase < 8) route.add(RUM_WATER_REPORT);
		if (phase < 9 && !has(ItemID.DEAL_STAGNANT_BUCKET)) route.add(RUM_WATER);
		if (phase < 10) route.add(RUM_ADD_WATER);
		if (phase < 11) route.add(RUM_SLUG_REPORT);
		if (phase < 12)
		{
			if (missingCreatures() > 0) route.add(canFish ? RUM_FISH : RUM_SWABS);
			if (barrel < 5) route.add(RUM_ADD_SLUGS);
			route.add(RUM_LEVER);
		}
		if (phase < 13) route.add(RUM_SPIRIT_REPORT);
		if (phase < 14)
		{
			if (!has(ItemID.DEAL_WRENCH_BLESSED)) route.add(RUM_BLESS);
			if (!spiritPresent) route.add(RUM_CONTROL);
			route.add(RUM_SPIRIT);
		}
		if (phase < 15) route.add(RUM_SPIDER_REPORT);
		if (phase < 16)
		{
			if (!has(ItemID.DEAL_SPIDER_BODY)) route.add(RUM_SPIDER);
			route.add(RUM_ADD_SPIDER);
		}
		if (phase < 17) route.add(RUM_BREW_REPORT);
		if (phase < 18)
		{
			if (!has(ItemID.DEAL_BUCKET_SWILL)) route.add(RUM_TAP);
			route.add(RUM_DONNIE);
		}
		route.add(RUM_FINISH);
		return route;
	}

	int missingCreatures()
	{
		return Math.max(0, 5 - barrel - SEA_CREATURES.stream().mapToInt(quantity::applyAsInt).sum());
	}

	int outstandingCreatures()
	{
		return 5 - barrel;
	}

	boolean waiting()
	{
		return patch == 4;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.RUM_PLANT: return Map.of(Skill.FARMING, 40);
			case CheckpointId.RUM_FISH: return Map.of(Skill.FISHING, 50);
			case CheckpointId.RUM_BLESS: return Map.of(Skill.PRAYER, 47);
			case CheckpointId.RUM_CONTROL: return Map.of(Skill.CRAFTING, 42);
			default: return Map.of();
		}
	}

	static boolean onIsland(WorldPoint point)
	{
		return point != null && point.getPlane() <= 2 && point.getX() >= 2110 && point.getX() <= 2178
			&& point.getY() >= 5054 && point.getY() <= 5185;
	}

	private boolean has(int item)
	{
		return quantity.applyAsInt(item) > 0;
	}

	private static boolean spiritPresent(Client client, WorldPoint player)
	{
		if (!onIsland(player) || player.getPlane() != 1) return false;
		var world = client.getTopLevelWorldView();
		if (world == null || world.npcs() == null) return false;
		for (var npc : world.npcs())
		{
			if (npc.getId() == NpcID.DEAL_EVIL_SPIRIT) return true;
		}
		return false;
	}
}
