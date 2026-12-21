package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The manor stages remember which puzzles were solved even if a key or clue is lost. */
final class ManorMysteryProgress
{
	static final WorldPoint BOAT = new WorldPoint(3240, 3140, 0);
	static final WorldPoint ISLAND_LANDING = new WorldPoint(1638, 4800, 0);
	static final int ROWBOAT_COST = 20;
	private static final List<Integer> CANDLES = List.of(VarbitID.MISTMYST_CANDLE4, VarbitID.MISTMYST_CANDLE3,
		VarbitID.MISTMYST_CANDLE1, VarbitID.MISTMYST_CANDLE2);
	final int stage, candlesLeft;
	final boolean onIsland;
	private final IntUnaryOperator owned;

	ManorMysteryProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.stage = stage;
		this.owned = owned;
		onIsland = island(player);
		candlesLeft = (int) CANDLES.stream().filter(id -> client.getVarbitValue(id) == 0).count();
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage <= 5) stops.add(MYS_START);
		if (!onIsland) stops.add(MYS_BOARD);
		if (stage <= 20 && !has(ItemID.BUCKET_EMPTY)) stops.add(MYS_BUCKET);
		if (stage <= 15) stops.add(MYS_BARREL_SCENE);
		if (stage <= 20) stops.add(MYS_DRAIN);
		if (stage <= 25)
		{
			if (!has(ItemID.MISTMYST_FRONTDOOR_KEY)) stops.add(MYS_MANOR_KEY);
			stops.add(MYS_ENTRY);
		}
		if (stage <= 40 && !has(ItemID.KNIFE)) stops.add(MYS_KNIFE);
		if (stage <= 30) stops.add(MYS_TOPAZ);
		if (stage <= 35)
		{
			if (!has(ItemID.MISTMYST_CLUE_LIBRARY)) stops.add(MYS_NOTE_LIBRARY);
			stops.add(MYS_READ_LIBRARY);
		}
		if (stage <= 40) stops.add(MYS_PAINTING);
		if (stage <= 45)
		{
			if (!has(ItemID.MISTMYST_RUBY_KEY)) stops.add(MYS_RUBY_KEY);
			stops.add(MYS_RUBY_DOOR);
		}
		if (stage <= 55 && !has(ItemID.TINDERBOX)) stops.add(MYS_TINDERBOX);
		if (stage <= 50 && candlesLeft > 0) stops.add(MYS_CANDLES);
		if (stage <= 55) stops.add(MYS_FUSE);
		if (stage <= 60) stops.add(MYS_EXPLOSION);
		if (stage <= 65) stops.add(MYS_TREE);
		if (stage <= 70)
		{
			if (!has(ItemID.MISTMYST_CLUE_OUTSIDE)) stops.add(MYS_NOTE_GARDEN);
			stops.add(MYS_READ_GARDEN);
		}
		if (stage <= 75) stops.add(MYS_PIANO);
		if (stage <= 80)
		{
			if (!has(ItemID.MISTMYST_EMERALD_KEY)) stops.add(MYS_EMERALD_KEY);
			stops.add(MYS_EMERALD_DOOR);
		}
		if (stage <= 85) stops.add(MYS_DIAMOND_DOOR);
		if (stage <= 90)
		{
			if (!has(ItemID.MISTMYST_CLUE_KITCHEN)) stops.add(MYS_NOTE_KITCHEN);
			stops.add(MYS_READ_KITCHEN);
		}
		if (stage <= 95)
		{
			if (stage > 40 && !has(ItemID.KNIFE)) stops.add(MYS_KNIFE);
			stops.add(MYS_FIREPLACE);
		}
		if (stage <= 100) stops.add(MYS_GEMS);
		if (stage <= 105)
		{
			if (!has(ItemID.MISTMYST_SAPPHIRE_KEY)) stops.add(MYS_SAPPHIRE_KEY);
			stops.add(MYS_SAPPHIRE_DOOR);
		}
		if (stage <= 111) stops.add(MYS_MIRROR);
		if (stage <= 115) stops.add(MYS_REVEAL);
		if (stage <= 120)
		{
			if (!has(ItemID.MISTMYST_CUTSCENE_KNIFE)) stops.add(MYS_KILLER_KNIFE);
			stops.add(MYS_ABIGALE);
		}
		if (stage <= 125) stops.add(MYS_EXIT_ROOM);
		stops.add(MYS_FINISH);
		return stops;
	}

	private boolean has(int id) { return owned.applyAsInt(id) > 0; }

	static boolean island(WorldPoint p)
	{
		return p != null && p.getX() >= 1600 && p.getX() <= 1679 && p.getY() >= 4800 && p.getY() <= 4852;
	}
}
