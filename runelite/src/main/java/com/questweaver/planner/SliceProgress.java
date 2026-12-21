package com.questweaver.planner;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** Quest observations shared by the route and the packing model. */
final class SliceProgress
{
	static final WorldPoint SWAMP_ENTRANCE = new WorldPoint(3169, 3172, 0);
	static final WorldPoint GOBLIN_VILLAGE = new WorldPoint(2957, 3512, 0);

	static final class Artefact
	{
		final String name;
		final int dirty;
		final int clean;
		final int flag;

		Artefact(String name, int dirty, int clean, int flag)
		{
			this.name = name;
			this.dirty = dirty;
			this.clean = clean;
			this.flag = flag;
		}
	}

	private static final List<Artefact> FINDS = List.of(
		new Artefact("armour shard", ItemID.SLICE_ARTIFACT_1_DIRTY, ItemID.SLICE_ARTIFACT_1_CLEAN, VarbitID.SLICE_ARTIFACT_1),
		new Artefact("shield fragment", ItemID.SLICE_ARTIFACT_2_DIRTY, ItemID.SLICE_ARTIFACT_2_CLEAN, VarbitID.SLICE_ARTIFACT_2),
		new Artefact("helmet fragment", ItemID.SLICE_ARTIFACT_3_DIRTY, ItemID.SLICE_ARTIFACT_3_CLEAN, VarbitID.SLICE_ARTIFACT_3),
		new Artefact("sword fragment", ItemID.SLICE_ARTIFACT_4_DIRTY, ItemID.SLICE_ARTIFACT_4_CLEAN, VarbitID.SLICE_ARTIFACT_4),
		new Artefact("axe head", ItemID.SLICE_ARTIFACT_5_DIRTY, ItemID.SLICE_ARTIFACT_5_CLEAN, VarbitID.SLICE_ARTIFACT_5),
		new Artefact("mace artefact", ItemID.SLICE_ARTIFACT_6_DIRTY, ItemID.SLICE_ARTIFACT_6_CLEAN, VarbitID.SLICE_ARTIFACT_6));

	final List<Artefact> missing;
	final List<Artefact> dirty;
	final List<Artefact> clean;
	final boolean following;
	final boolean ropePlaced;
	final boolean sigmundWeakened;
	final boolean needMace;
	final int specialEnergy;

	SliceProgress(Client client, TripSupplies.Snapshot items, IntPredicate owns, boolean finalRoom)
	{
		var toDig = new ArrayList<Artefact>();
		var toClean = new ArrayList<Artefact>();
		var toHandIn = new ArrayList<Artefact>();
		for (Artefact find : FINDS)
		{
			int state = client.getVarbitValue(find.flag);
			// The hand-in flag survives relogs and takes precedence over anything in the bank.
			if (state >= 2) continue;
			if (owns.test(find.clean)) toHandIn.add(find);
			else if (owns.test(find.dirty) || items == null && state == 1) toClean.add(find);
			else toDig.add(find);
		}
		missing = List.copyOf(toDig);
		dirty = List.copyOf(toClean);
		clean = List.copyOf(toHandIn);
		int follower = client.getVarpValue(VarPlayerID.FOLLOWER_NPC) >> 16;
		following = follower == NpcID.SLICE_ZANIK_FOLLOWER || client.getVarbitValue(VarbitID.SLICE_ZANIK_AT_DIG) == 0;
		ropePlaced = client.getVarbitValue(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE) == 1;
		sigmundWeakened = finalRoom && seesWeakSigmund(client);
		needMace = items != null && !owns.test(ItemID.ANCIENT_GOBLIN_MACE) && !sigmundWeakened;
		specialEnergy = client.getVarpValue(VarPlayerID.SA_ENERGY);
	}

	static boolean insideVillageScene(WorldPoint point)
	{
		return LunarProgress.in(point, 2434, 5409, 2459, 5438);
	}

	static boolean inTower(WorldPoint point)
	{
		return point != null && point.getPlane() == 2 && LunarProgress.in(point, 2440, 5416, 2447, 5418);
	}

	static boolean inBase(WorldPoint point)
	{
		return LunarProgress.in(point, 2393, 5525, 2414, 5560) || inFinalRoom(point);
	}

	static boolean inFinalRoom(WorldPoint point)
	{
		return LunarProgress.in(point, 2532, 5509, 2553, 5520);
	}

	private static boolean seesWeakSigmund(Client client)
	{
		var player = client.getLocalPlayer();
		var world = player == null ? client.getTopLevelWorldView() : player.getWorldView();
		if (world == null || world.npcs() == null) return false;
		for (var npc : world.npcs())
		{
			if (npc.getId() == NpcID.SLICE_SIGMUND_NOPRAYER) return true;
		}
		return false;
	}
}
