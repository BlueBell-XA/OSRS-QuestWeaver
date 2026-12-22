package com.questweaver.planner;

import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Tracks Betty’s intermediate products independently of the quest journal’s single serum stage. */
final class SandProgress
{
	static final WorldPoint BERT = new WorldPoint(2551, 3099, 0);
	static final WorldPoint BELL = new WorldPoint(2598, 3085, 0);
	static final WorldPoint BETTY = new WorldPoint(3014, 3258, 0);
	static final WorldPoint SANDY = new WorldPoint(2790, 3175, 0);
	static final WorldPoint SARIM = new WorldPoint(3047, 3236, 0);
	static final WorldPoint MAZION = new WorldPoint(2815, 3340, 0);
	static final WorldPoint ENTRANA_DOCK = new WorldPoint(2833, 3335, 0);

	final boolean sand;
	final boolean water;
	final boolean juice;
	final boolean dye;
	final boolean roseLens;
	final boolean serum;
	final boolean vialPlaced;
	final boolean mixedByBetty;
	final boolean teleportAvailable;
	final boolean inYanille;
	final boolean onEntrana;
	final boolean knownStores;
	final boolean orb;
	final boolean recording;
	final boolean head;
	final boolean sandyRota;

	SandProgress(Client client, WorldPoint player, TripSupplies.Snapshot items, IntPredicate owns)
	{
		sand = owns.test(ItemID.HANDSAND_SAND);
		water = owns.test(ItemID.HANDSAND_BOTTLE_WATER);
		juice = owns.test(ItemID.HANDSAND_REDBERRY_JUICE);
		dye = owns.test(ItemID.HANDSAND_PINK_DYE);
		roseLens = owns.test(ItemID.HANDSAND_ROSE_LENS);
		serum = owns.test(ItemID.HANDSAND_TRUTHSERUM);
		vialPlaced = client.getVarbitValue(VarbitID.HANDSAND_COUNTER_MULTI) == 1;
		mixedByBetty = client.getVarbitValue(VarbitID.HANDSAND_SERUM) == 5;
		teleportAvailable = client.getVarbitValue(VarbitID.HANDSAND_TELE) == 0;
		inYanille = LunarProgress.in(player, 2528, 3063, 2628, 3122);
		onEntrana = RegionalRoute.entranaIsland(player);
		knownStores = items != null && (items.bank.isPresent() || !items.bankAccess);
		orb = owns.test(ItemID.HANDSAND_ORB_STORAGE);
		recording = owns.test(ItemID.HANDSAND_ORB_RECORDING);
		head = owns.test(ItemID.HANDSAND_WIZHEAD);
		sandyRota = owns.test(ItemID.HANDSAND_ROTA_SANDY);
	}
}
