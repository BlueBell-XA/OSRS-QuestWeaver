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

/** The hold and deck use separate progress flags for partial repairs, plunder and loading the game cannon. */
final class CabinFeverProgress
{
	static final WorldPoint DECK = new WorldPoint(1815, 4834, 1);
	private final WorldPoint player;
	private final IntUnaryOperator quantity;
	private final int sabotage;
	private final List<Integer> hull;
	private final int cannon;
	private final int ammo;
	private final boolean dirty;
	private final boolean loadedIncorrectly;

	CabinFeverProgress(Client client, WorldPoint player, IntUnaryOperator quantity)
	{
		this.player = player;
		this.quantity = quantity;
		sabotage = client.getVarbitValue(VarbitID.FEVER_GUNPOWDER_BARREL);
		hull = List.of(client.getVarbitValue(VarbitID.FEVER_HOLE_1), client.getVarbitValue(VarbitID.FEVER_HOLE_2),
			client.getVarbitValue(VarbitID.FEVER_HOLE_3));
		cannon = client.getVarbitValue(VarbitID.FEVER_CANNON);
		ammo = client.getVarbitValue(VarbitID.FEVER_CANNON_AMMO);
		dirty = client.getVarbitValue(VarbitID.FEVER_CANNON_CLEAN) == 1;
		loadedIncorrectly = client.getVarbitValue(VarbitID.FEVER_CANNON_GONNA_BLOW) == 1;
	}

	List<Stop> remaining(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(CFV_START);
		if (!atSea(player)) route.add(CFV_SAIL);
		boolean onEnemyShip = enemyShip(player);
		// Destroying the enemy cannon advances the phase while the player is still on the enemy deck.
		if (onEnemyShip && phase >= 40 && (phase < 70 || phase >= 80)) route.add(CFV_SWING_BACK);
		if (phase < 40)
		{
			if (sabotage != 1)
			{
				if (!onEnemyShip)
				{
					if (quantity.applyAsInt(ItemID.ROPE) < 4 || sabotage != 2 && !has(ItemID.FEVER_FUSE)
						|| !hasTinderbox())
						route.add(CFV_SABOTAGE_KIT);
					route.add(CFV_SWING_OUT);
				}
				if (sabotage != 2) route.add(CFV_ATTACH);
				route.add(CFV_LIGHT);
			}
			if (sabotage != 1 || onEnemyShip) route.add(CFV_SWING_BACK);
		}
		if (phase < 50) route.add(CFV_SABOTAGE_REPORT);
		if (phase < 60)
		{
			if (needsRepairSupplies()) route.add(CFV_REPAIR_KIT);
			addHole(route, 0, CFV_PLANK_ONE, CFV_SEAL_ONE);
			addHole(route, 1, CFV_PLANK_TWO, CFV_SEAL_TWO);
			addHole(route, 2, CFV_PLANK_THREE, CFV_SEAL_THREE);
		}
		if (phase < 70) route.add(CFV_REPAIR_REPORT);
		if (phase < 80)
		{
			boolean haveLoot = quantity.applyAsInt(ItemID.FEVER_PLUNDER) >= 10;
			if (!haveLoot)
			{
				if (!onEnemyShip || phase < 40) route.add(CFV_LOOT_CROSS);
				route.add(CFV_LOOT);
			}
			if (!haveLoot || onEnemyShip) route.add(CFV_LOOT_RETURN);
			route.add(CFV_DEPOSIT);
		}
		if (phase < 90) route.add(CFV_LOOT_REPORT);
		if (phase < 100 || phase >= 110 && cannon == 1)
		{
			if (!has(ItemID.FEVER_CANNON)) route.add(CFV_BARREL);
			route.add(CFV_RESTORE);
		}
		if (phase < 110) route.add(CFV_GUN_REPORT);
		if (phase < 120)
		{
			if (phase == 110 && loadedIncorrectly) route.add(CFV_RESET);
			if (phase == 110 && dirty) route.add(CFV_CLEAN);
			if (phase < 110 || needsCannonSupplies(true)) route.add(CFV_CANISTER_KIT);
			route.add(CFV_CANISTER);
		}
		if (phase < 130) route.add(CFV_BALL_REPORT);
		if (phase >= 130 && (loadedIncorrectly || ammo == 2)) route.add(CFV_RESET);
		if (phase >= 130 && dirty) route.add(CFV_CLEAN);
		if (phase < 130 || needsCannonSupplies(false)) route.add(CFV_BALL_KIT);
		route.add(CFV_FINISH);
		return route;
	}

	int planks()
	{
		return (int) hull.stream().filter(stage -> stage == 0).count() * 2;
	}

	int tacks()
	{
		return planks() * 5;
	}

	int paste()
	{
		return (int) hull.stream().filter(stage -> stage < 2).count();
	}

	boolean needsRepairSupplies()
	{
		return quantity.applyAsInt(ItemID.FEVER_REPAIR_PLANK) < planks()
			|| quantity.applyAsInt(ItemID.FEVER_TACK) < tacks() || quantity.applyAsInt(ItemID.SWAMPPASTE) < paste()
			|| planks() > 0 && !has(ItemID.HAMMER) && !has(ItemID.IMCANDO_HAMMER) && !has(ItemID.IMCANDO_HAMMER_OFFHAND);
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.CFV_SWING_OUT: case CheckpointId.CFV_SWING_BACK: case CheckpointId.CFV_LOOT_CROSS: case CheckpointId.CFV_LOOT_RETURN:
				return Map.of(Skill.AGILITY, 42);
			case CheckpointId.CFV_PLANK_ONE: case CheckpointId.CFV_PLANK_TWO: case CheckpointId.CFV_PLANK_THREE:
				return Map.of(Skill.CRAFTING, 45);
			default: return Map.of();
		}
	}

	private void addHole(List<Stop> route, int index, Stop plank, Stop seal)
	{
		int stage = hull.get(index);
		if (stage == 0) route.add(plank);
		if (stage < 2) route.add(seal);
	}

	private boolean has(int item)
	{
		return quantity.applyAsInt(item) > 0;
	}

	private boolean hasTinderbox()
	{
		return has(ItemID.TINDERBOX) || has(ItemID.FEVER_TINDERBOX);
	}

	boolean sabotageFuseAttached()
	{
		return sabotage == 2;
	}

	boolean cannonAmmoLoaded(boolean canister)
	{
		return !loadedIncorrectly && ammo == (canister ? 2 : 1);
	}

	boolean cannonFuseAttached(boolean canister)
	{
		return cannon == 3 && cannonAmmoLoaded(canister);
	}

	private boolean needsCannonSupplies(boolean canister)
	{
		int ammunition = canister ? ItemID.FEVER_CANNISTER : ItemID.FEVER_CANNON_BALL;
		return !has(ItemID.FEVER_CANNON_PROD) || !hasTinderbox()
			|| !cannonAmmoLoaded(canister) && !has(ammunition) || !cannonFuseAttached(canister) && !has(ItemID.FEVER_FUSE);
	}

	static boolean atSea(WorldPoint point)
	{
		return point != null && point.getX() >= 1812 && point.getX() <= 1827 && point.getY() >= 4820 && point.getY() <= 4843;
	}

	boolean atSea()
	{
		return atSea(player);
	}

	private static boolean enemyShip(WorldPoint point)
	{
		return atSea(point) && point.getX() >= 1822;
	}
}
