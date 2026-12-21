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

final class ForgettableProgress
{
	static final WorldPoint GARDEN = new WorldPoint(2854, 10203, 0);
	static final WorldPoint VAT = new WorldPoint(2918, 10195, 1);
	private static final WorldPoint BARREL = new WorldPoint(2917, 10193, 1);
	static final WorldPoint WOLF_CART = new WorldPoint(2875, 9868, 0);
	static final WorldPoint SECRET_CART = new WorldPoint(2919, 10164, 0);

	final boolean beerGiven;
	final boolean raked;
	final boolean handPlanting;
	final boolean rowdyRequestKnown;
	final boolean returnTicket;
	final boolean outwardTicket;
	final int wolfFare;
	final int vat;
	final int barrel;
	final int handsOccupied;
	private final int farm;
	private final boolean rowdySeed;
	private final boolean khorvakSeed;
	private final boolean gaussSeed;
	private final boolean wolf;
	private final boolean inventoryObserved;
	private final Integer barrelObject;
	private final IntPredicate owns;

	ForgettableProgress(Client client, TripSupplies.Snapshot items, WorldPoint player, IntPredicate owns)
	{
		this.owns = owns;
		inventoryObserved = items != null;
		beerGiven = flag(client, VarbitID.FORGET_BEER_GIVEN);
		rowdyRequestKnown = flag(client, VarbitID.FORGET_SEED2_TOLD);
		rowdySeed = flag(client, VarbitID.FORGET_SEED2_GIVEN);
		gaussSeed = flag(client, VarbitID.FORGET_SEED3_GIVEN);
		khorvakSeed = flag(client, VarbitID.FORGET_SEED4_GIVEN);
		farm = client.getVarbitValue(VarbitID.FORGET_FARMING);
		raked = farm >= 3;
		handPlanting = flag(client, VarbitID.BRUT_FARMING_PLANTING);
		vat = client.getVarbitValue(VarbitID.BREWING_VAT_VARBIT_1);
		barrel = client.getVarbitValue(VarbitID.BREWING_BARREL_VARBIT_1);
		barrelObject = barrel > 0 && player != null && player.getPlane() == 1 ? observeBarrel(client) : null;
		handsOccupied = TripSupplies.occupiedHands(client);
		wolf = DwarvenProgress.inTunnel(player);
		outwardTicket = owns.test(ItemID.DWARF_MINECART_TICKET_KELDA_WHITEWOLF);
		returnTicket = owns.test(ItemID.DWARF_MINECART_TICKET_WHITEWOLF_KELDA);
		wolfFare = items != null && items.equipment.stream().anyMatch(stack -> stack.itemId == ItemID.RING_OF_CHAROS_UNLOCKED)
			? 50 : 100;
	}

	List<Stop> seeds()
	{
		var stops = new ArrayList<Stop>();
		if (!wolf && !rowdySeed && !rowdyRequestKnown) stops.add(FORGET_ROWDY_ASK);
		if (!khorvakSeed)
		{
			if (!wolf) stops.add(FORGET_WOLF_OUT);
			stops.add(FORGET_KHORVAK);
			stops.add(FORGET_WOLF_BACK);
		}
		else if (wolf)
		{
			stops.add(FORGET_WOLF_BACK);
		}
		if (wolf && !rowdySeed && !rowdyRequestKnown) stops.add(FORGET_ROWDY_ASK);
		if (!gaussSeed) stops.add(FORGET_GAUSS);
		if (!rowdySeed) stops.add(FORGET_ROWDY);
		stops.add(FORGET_RIND);
		return stops;
	}

	Stop farming()
	{
		if (farm >= 8) return FORGET_HARVEST;
		return farm >= 4 ? FORGET_GROW_WAIT : FORGET_PLANT;
	}

	Stop brewing()
	{
		if (owns.test(ItemID.KELDA_STOUT)) return FORGET_STOUT;
		if (vat == 69 || vat == 70) return FORGET_BREW_WAIT;
		if (vat == 71) return barrel == 0 ? FORGET_VALVE : FORGET_CLEAR_VAT;
		if (vat == 68) return FORGET_YEAST;
		if (vat == 0 && (barrelObject == null ? barrel >= 3 : barrelObject == ObjectID.BARREL_KELDA_STOUT))
			return FORGET_DRAW;
		if (vat > 2 || barrel != 0) return FORGET_CLEAR_VAT;
		if (inventoryObserved && !owns.test(ItemID.KELDA_HOPS)) return FORGET_HOPS_RECOVERY;
		if (vat == 2) return FORGET_ADD_HOPS;
		return vat == 1 ? FORGET_MALT : FORGET_WATER;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		if (stop == FORGET_PLANT) return Map.of(Skill.FARMING, 17);
		if (stop == FORGET_ADD_HOPS || stop == FORGET_YEAST) return Map.of(Skill.COOKING, 22);
		return Map.of();
	}

	static boolean inTunnels(WorldPoint player)
	{
		return player != null && player.getX() >= 1859 && player.getX() <= 1918
			&& player.getY() >= 4931 && player.getY() <= 4991;
	}

	static boolean isWait(Stop stop)
	{
		return stop == FORGET_GROW_WAIT || stop == FORGET_BREW_WAIT;
	}

	private static Integer observeBarrel(Client client)
	{
		var world = client.getTopLevelWorldView();
		if (world == null || world.getScene() == null) return null;
		var local = LocalPoint.fromWorld(world, BARREL);
		if (local == null) return null;
		var tile = world.getScene().getTiles()[BARREL.getPlane()][local.getSceneX()][local.getSceneY()];
		if (tile == null || tile.getGameObjects() == null) return null;
		for (var object : tile.getGameObjects())
		{
			if (object == null) continue;
			if (object.getId() == ObjectID.BARREL_KELDA_STOUT) return object.getId();
			if (object.getId() != ObjectID.BREWING_BARREL_1) continue;
			var definition = client.getObjectDefinition(object.getId());
			var exposed = definition != null && definition.getImpostorIds() != null ? definition.getImpostor() : null;
			if (exposed != null) return exposed.getId();
		}
		return null;
	}

	private static boolean flag(Client client, int id)
	{
		return client.getVarbitValue(id) == 1;
	}
}
