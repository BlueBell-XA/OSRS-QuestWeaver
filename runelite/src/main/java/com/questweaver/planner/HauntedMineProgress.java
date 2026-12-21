package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Distinguishes a local fungus pickup, its cart delivery and the recovered light source. */
final class HauntedMineProgress
{
	static final WorldPoint SOUTH = new WorldPoint(3429, 3225, 0);
	static final WorldPoint NORTH = new WorldPoint(3430, 3233, 0);
	private static final int[] LEVER_VARS = {VarbitID.HAUNTEDMINE_LEVER_B, VarbitID.HAUNTEDMINE_LEVER_A,
		VarbitID.HAUNTEDMINE_LEVER_C, VarbitID.HAUNTEDMINE_LEVER_D, VarbitID.HAUNTEDMINE_LEVER_E,
		VarbitID.HAUNTEDMINE_LEVER_I, VarbitID.HAUNTEDMINE_LEVER_J, VarbitID.HAUNTEDMINE_LEVER_K};
	private static final int[] LEVER_TARGETS = {1, 1, 0, 0, 1, 1, 0, 0};

	final int stage, leversRemaining;
	final boolean valvePowered;
	private final WorldPoint player;
	private final IntUnaryOperator owned, carried;
	private final boolean knowsKey, valveUnlocked, cartLoaded, fungusArrived;

	HauntedMineProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned, IntUnaryOperator carried)
	{
		this.stage = stage;
		this.player = player;
		this.owned = owned;
		this.carried = carried;
		knowsKey = flag(client, VarbitID.HAUNTEDMINE_HEARDABOUTKEY);
		valveUnlocked = flag(client, VarbitID.HAUNTEDMINE_LIFTPOWEREDONCE);
		valvePowered = flag(client, VarbitID.HAUNTEDMINE_LIFTPOWEREDNOW);
		cartLoaded = flag(client, VarbitID.HAUNTEDMINE_BEGINCART_FUNGUS);
		fungusArrived = flag(client, VarbitID.HAUNTEDMINE_ENDCART_FUNGUS);
		int wrong = 0;
		for (int i = 0; i < LEVER_VARS.length; i++)
			if (client.getVarbitValue(LEVER_VARS[i]) != LEVER_TARGETS[i]) wrong++;
		leversRemaining = wrong;
	}

	private static boolean flag(Client client, int id) { return client.getVarbitValue(id) > 0; }
	private boolean has(int id) { return owned.applyAsInt(id) > 0; }
	boolean needsLiftKey() { return !valveUnlocked; }

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage == 0 || !knowsKey && !valveUnlocked && !has(ItemID.HAUNTEDMINE_LIFT_KEY)) out.add(HMI_ZEALOT);
		if (!valveUnlocked && !has(ItemID.HAUNTEDMINE_LIFT_KEY)) out.add(HMI_LIFT_KEY);

		boolean carryingFungus = carried.applyAsInt(ItemID.GLOWING_FUNGUS) > 0;
		boolean lower = flooded(player) || dayth(player) || crystal(player);
		boolean usableLight = carryingFungus && (northUpper(player) || collecting(player) || liftRoom(player) || lower);
		if (!usableLight)
		{
			if (!fungusArrived)
			{
				if (!cartRoom(player)) out.add(HMI_SOUTH);
				if (!cartLoaded)
				{
					if (!carryingFungus) out.add(HMI_FUNGUS);
					out.add(HMI_CART_LOAD);
				}
				out.add(HMI_CART_SEND);
			}
			if (!fungusArrived || !northUpper(player) && !collecting(player)) out.add(HMI_NORTH);
			out.add(HMI_COLLECT);
		}

		boolean missingChisel = ItemCollections.CHISEL.getItems().stream().noneMatch(this::has);
		if (missingChisel && (!lower || !usableLight)) out.add(HMI_CHISEL);
		if (!lower || !usableLight)
		{
			if (!valvePowered || !usableLight) out.add(HMI_VALVE);
			out.add(HMI_LIFT);
		}

		if (!has(ItemID.HAUNTEDMINE_REWARD_KEY))
		{
			if (!usableLight || !dayth(player)) out.add(HMI_DAYTH_STAIRS);
			if (stage < 9) out.add(HMI_DAYTH);
			out.add(HMI_CRYSTAL_KEY);
		}
		if (!has(ItemID.HAUNTEDMINE_REWARD_KEY) || !crystal(player)) out.add(HMI_CRYSTAL_STAIRS);
		// A chisel spawn above the lift provides a recovery path without a bank trip.
		if (missingChisel && lower && usableLight) out.add(HMI_CHISEL);
		out.add(HMI_FINISH);
		return out;
	}

	static boolean cartRoom(WorldPoint p)
	{
		return in(p, 2757, 4483, 2795, 4545) && !collecting(p) && !liftRoom(p);
	}

	private static boolean collecting(WorldPoint p) { return in(p, 2772, 4535, 2776, 4542); }
	private static boolean liftRoom(WorldPoint p)
	{
		return in(p, 2798, 4489, 2812, 4532) || in(p, 2794, 4524, 2797, 4532);
	}
	private static boolean flooded(WorldPoint p) { return in(p, 2688, 4432, 2753, 4472); }
	private static boolean dayth(WorldPoint p)
	{
		return in(p, 2779, 4441, 2815, 4474) || in(p, 2774, 4457, 2779, 4465);
	}
	private static boolean crystal(WorldPoint p)
	{
		return in(p, 2762, 4418, 2780, 4449) || in(p, 2762, 4421, 2810, 4439)
			|| in(p, 2797, 4440, 2808, 4450) || in(p, 2758, 4450, 2776, 4456);
	}
	private static boolean northUpper(WorldPoint p)
	{
		return in(p, 3404, 9628, 3439, 9662) || in(p, 2765, 4577, 2814, 4605)
			|| in(p, 2770, 4575, 2775, 4576) || in(p, 2709, 4518, 2744, 4543)
			|| in(p, 2693, 4496, 2724, 4517) || in(p, 2694, 4493, 2698, 4495) || in(p, 2721, 4492, 2724, 4496);
	}
	static boolean inside(WorldPoint p)
	{
		return northUpper(p) || cartRoom(p) || collecting(p) || liftRoom(p) || flooded(p) || dayth(p) || crystal(p)
			|| in(p, 3409, 9616, 3431, 9627) || in(p, 2780, 4558, 2815, 4576)
			|| in(p, 2710, 4484, 2741, 4517) || in(p, 2708, 4559, 2736, 4600);
	}

	static WorldPoint surface(WorldPoint p)
	{
		if (northUpper(p) || collecting(p) || liftRoom(p) || flooded(p) || dayth(p) || crystal(p)) return NORTH;
		return inside(p) ? SOUTH : p;
	}

	private static boolean in(WorldPoint p, int west, int south, int east, int north)
	{
		return p != null && p.getX() >= west && p.getX() <= east && p.getY() >= south && p.getY() <= north;
	}

}
