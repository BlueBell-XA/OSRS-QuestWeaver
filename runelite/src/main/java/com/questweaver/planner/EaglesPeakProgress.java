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

final class EaglesPeakProgress
{
	static final WorldPoint ENTRANCE = new WorldPoint(2329, 3495, 0);
	static final WorldPoint EYRIE = new WorldPoint(2028, 4963, 3);
	static final List<Integer> FEATHER_IDS = List.of(ItemID.EAGLEPEAK_CRYSTAL_FEATHER3,
		ItemID.EAGLEPEAK_CRYSTAL_FEATHER2, ItemID.EAGLEPEAK_CRYSTAL_FEATHER1);

	enum Chamber { MAIN, BRONZE, SILVER, GOLD, OUTSIDE }

	final int stage, feathers, winches, tracks, goldBirds, disguiseFeathers, disguiseFee, disguiseMaterials, disguiseSlots;
	final boolean recoverDisguise, boxTrapsUnlocked;
	final boolean bronzeInserted, silverInserted, goldInserted;
	final Chamber chamber;
	private final IntUnaryOperator owned;
	private final int chat;
	private final boolean lifted, goldOpen;

	EaglesPeakProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.owned = owned;
		this.stage = stage;
		chamber = chamber(player);
		chat = client.getVarbitValue(VarbitID.EAGLEPEAK_NICKOLAUS_CHAT);
		tracks = client.getVarbitValue(VarbitID.EAGLEPEAK_PUZZLE2_TRACKING);
		bronzeInserted = stage >= 20 || bit(client, VarbitID.EAGLEPEAK_EAGLEDOOR_FEATHER3);
		silverInserted = stage >= 20 || tracks >= 6;
		goldInserted = stage >= 20 || bit(client, VarbitID.EAGLEPEAK_EAGLEDOOR_FEATHER1);
		lifted = bit(client, VarbitID.EAGLEPEAK_PUZZLE3_NETTRAP);
		winches = (int) List.of(VarbitID.EAGLEPEAK_PUZZLE3_WINCH1, VarbitID.EAGLEPEAK_PUZZLE3_WINCH2,
			VarbitID.EAGLEPEAK_PUZZLE3_WINCH3, VarbitID.EAGLEPEAK_PUZZLE3_WINCH4).stream().filter(id -> !bit(client, id)).count();
		goldBirds = (int) List.of(VarbitID.EAGLEPEAK_PUZZLE1_MECHBIRD1, VarbitID.EAGLEPEAK_PUZZLE1_MECHBIRD2,
			VarbitID.EAGLEPEAK_PUZZLE1_MECHBIRD3, VarbitID.EAGLEPEAK_PUZZLE1_MECHBIRD4,
			VarbitID.EAGLEPEAK_PUZZLE1_MECHBIRD5).stream().filter(id -> !bit(client, id)).count();
		goldOpen = bit(client, VarbitID.EAGLEPEAK_PUZZLE1_MECHBIRD3);
		feathers = Math.min(10, owned.applyAsInt(ItemID.HUNTING_EAGLE_FEATHER));
		int missingSets = Math.max(0, 2 - Math.min(owned.applyAsInt(ItemID.HUNTING_FAKE_BEAK),
			owned.applyAsInt(ItemID.HUNTING_EAGLE_CAPE)));
		recoverDisguise = chat >= 5 && missingSets > 0 && stage <= 20;
		disguiseFeathers = recoverDisguise ? 5 * missingSets : 10;
		disguiseFee = recoverDisguise ? 25 * missingSets : 50;
		disguiseMaterials = recoverDisguise ? missingSets : 1;
		disguiseSlots = recoverDisguise ? 2 * missingSets : 4;
		boxTrapsUnlocked = stage >= 35;
	}

	private static boolean bit(Client client, int id) { return client.getVarbitValue(id) > 0; }
	boolean has(int id) { return owned.applyAsInt(id) > 0; }

	List<Stop> prefix()
	{
		var out = new ArrayList<Stop>();
		if (stage < 5) out.add(EP_START);
		if (stage <= 10)
		{
			if (!has(ItemID.EAGLEPEAK_METAL_FEATHER))
			{
				if (!has(ItemID.HUNTING_BOOK_OF_BIRDS) || stage == 10) out.add(EP_BOOK);
				if (stage < 10) out.add(EP_READ);
			}
			out.add(EP_ENTER);
		}
		if (stage <= 15 && chat < 3) out.add(EP_CALL);
		if (stage <= 15 && chat < 5 || recoverDisguise)
		{
			if (feathers < disguiseFeathers) out.add(EP_FEATHERS);
			out.add(EP_TAILOR);
		}
		return out;
	}

	List<List<Stop>> chambers()
	{
		if (stage >= 20) return List.of();
		var bronze = new ArrayList<Stop>();
		if (!bronzeInserted && !has(FEATHER_IDS.get(0)))
		{
			if (!lifted && winches == 4) bronze.add(EP_BRONZE_TRAP);
			if (winches > 0) bronze.add(EP_WINCHES);
			bronze.add(EP_BRONZE_TAKE);
		}
		var silver = new ArrayList<Stop>();
		if (!silverInserted && !has(FEATHER_IDS.get(1)))
		{
			if (tracks == 0) silver.add(EP_TRACK);
			if (tracks < 2) silver.add(EP_ROCKS_WEST);
			if (tracks < 3) silver.add(EP_ROCKS_EAST);
			if (tracks < 4) silver.add(EP_OPENING);
			if (tracks < 5) silver.add(EP_KEBBIT);
			silver.add(EP_SILVER_TAKE);
		}
		List<Stop> gold = goldInserted || has(FEATHER_IDS.get(2)) ? List.of()
			: goldOpen ? List.of(EP_GOLD_TAKE) : List.of(EP_GOLD_PUZZLE, EP_GOLD_TAKE);
		return List.of(bronze, silver, gold);
	}

	List<Stop> suffix()
	{
		var out = new ArrayList<Stop>();
		if (stage < 20) out.add(EP_DOOR);
		if (stage <= 20) out.add(EP_RESCUE);
		if (!boxTrapsUnlocked) out.add(EP_TRAIN);
		if (boxTrapsUnlocked && !has(ItemID.HUNTING_FERRET)) out.add(EP_FERRET);
		out.add(EP_FINISH);
		return out;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		return stop == EP_START || stop == EP_TRACK || stop == EP_FERRET ? Map.of(Skill.HUNTER, 27) : Map.of();
	}

	boolean insideFor(Stop stop)
	{
		if (chamber == Chamber.OUTSIDE) return false;
		switch (stop.ordinal())
		{
			case CheckpointId.EP_BRONZE_TRAP: case CheckpointId.EP_WINCHES: case CheckpointId.EP_BRONZE_TAKE: return chamber == Chamber.BRONZE;
			case CheckpointId.EP_TRACK: case CheckpointId.EP_ROCKS_WEST: case CheckpointId.EP_ROCKS_EAST: case CheckpointId.EP_OPENING: case CheckpointId.EP_KEBBIT: case CheckpointId.EP_SILVER_TAKE:
				return chamber == Chamber.SILVER;
			case CheckpointId.EP_GOLD_PUZZLE: case CheckpointId.EP_GOLD_TAKE: return chamber == Chamber.GOLD;
			default: return true;
		}
	}

	static Chamber chamber(WorldPoint point)
	{
		if (point == null) return Chamber.OUTSIDE;
		if (point.getPlane() == 3 && within(point, 1983, 4940, 2035, 4987)) return Chamber.MAIN;
		if (point.getPlane() != 2) return Chamber.OUTSIDE;
		if (within(point, 1967, 4904, 1982, 4922)) return Chamber.BRONZE;
		if (within(point, 1925, 4863, 1976, 4887)) return Chamber.SILVER;
		if (within(point, 1924, 4890, 1959, 4921) || within(point, 1959, 4890, 1985, 4901)) return Chamber.GOLD;
		return Chamber.OUTSIDE;
	}

	private static boolean within(WorldPoint point, int x1, int y1, int x2, int y2)
	{
		return point.getX() >= x1 && point.getX() <= x2 && point.getY() >= y1 && point.getY() <= y2;
	}
}
