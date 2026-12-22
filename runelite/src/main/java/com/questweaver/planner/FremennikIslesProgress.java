package com.questweaver.planner;

import com.questhelper.helpers.quests.thefremennikisles.TheFremennikIsles.TaxVisit;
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

final class FremennikIslesProgress
{
	enum Side { MAINLAND, JATIZSO, NEITIZNOT }

	static final WorldPoint MORD_MAINLAND = new WorldPoint(2644, 3709, 0);
	static final WorldPoint MARIA_MAINLAND = new WorldPoint(2644, 3710, 0);
	static final WorldPoint JATIZSO_DOCK = new WorldPoint(2420, 3781, 0);
	static final WorldPoint NEITIZNOT_DOCK = new WorldPoint(2311, 3781, 0);
	static final WorldPoint JATIZSO_BANK = new WorldPoint(2416, 3801, 0);
	static final WorldPoint NEITIZNOT_BANK = new WorldPoint(2337, 3807, 0);
	static final List<Integer> JESTER = List.of(ItemID.FRISD_JESTER_HAT, ItemID.FRISD_JESTER_TOP,
		ItemID.FRISD_JESTER_LEGS, ItemID.FRISD_JESTER_BOOTS);
	static final List<Integer> TAX_BAGS = List.of(ItemID.FRISD_TAXBAG_EMPTY, ItemID.FRISD_TAXBAG_LIGHT,
		ItemID.FRISD_TAXBAG_NORMAL, ItemID.FRISD_TAXBAG_HEFTY, ItemID.FRISD_TAXBAG_BULGING);

	final int ore;
	final int oreNote;
	final int oreCount;
	final boolean ironman;
	final boolean westRepaired;
	final boolean eastRepaired;
	private final boolean oreMerchantPaid;
	private final boolean armourMerchantPaid;
	private final boolean weaponMerchantPaid;
	private final boolean cookPaid;
	private final boolean fishMerchantPaid;
	private final boolean landladyPaid;
	private final boolean dressedPerformance;
	private final int trollsLeft;
	private final WorldPoint player;
	private final IntUnaryOperator owned;
	private final int woodcutting;

	FremennikIslesProgress(Client client, WorldPoint player, IntUnaryOperator owned, boolean ironman)
	{
		this.player = player;
		this.owned = owned;
		this.ironman = ironman;
		int mining = client.getRealSkillLevel(Skill.MINING);
		ore = mining >= 55 ? ItemID.MITHRIL_ORE : mining <= 1 ? ItemID.TIN_ORE : ItemID.COAL;
		oreNote = mining >= 55 ? ItemID.Cert.MITHRIL_ORE : mining <= 1 ? ItemID.Cert.TIN_ORE : ItemID.Cert.COAL;
		oreCount = mining >= 55 ? 6 : mining <= 1 ? 8 : 7;
		woodcutting = client.getBoostedSkillLevel(Skill.WOODCUTTING);
		westRepaired = flag(client, VarbitID.FRIS_M_B3);
		eastRepaired = flag(client, VarbitID.FRIS_M_B4);
		oreMerchantPaid = flag(client, VarbitID.FRISD_OREMERCHANT_TAXCOLLECTED);
		armourMerchantPaid = flag(client, VarbitID.FRISD_ARMOURMERCHANT_TAXCOLLECTED);
		weaponMerchantPaid = flag(client, VarbitID.FRISD_WEAPONMERCHANT_TAXCOLLECTED);
		cookPaid = flag(client, VarbitID.FRISD_COOK_TAXCOLLECTED);
		fishMerchantPaid = flag(client, VarbitID.FRISD_FISHMONGER_TAXCOLLECTED);
		landladyPaid = flag(client, VarbitID.FRISD_PUB_TAXCOLLECTED);
		dressedPerformance = client.getVarbitValue(VarbitID.MINIMAP_STATE) == 2;
		trollsLeft = client.getVarbitValue(VarbitID.FRIS_TASK);
	}

	private static boolean flag(Client client, int id)
	{
		return client.getVarbitValue(id) == 1;
	}

	int curedHidesNeeded()
	{
		return (owned.applyAsInt(ItemID.YAK_HIDE_ARMOUR_BODY) == 0 ? 2 : 0)
			+ (owned.applyAsInt(ItemID.YAK_HIDE_ARMOUR_GREAVES) == 0 ? 1 : 0);
	}

	boolean craftSplitLogs(int required)
	{
		return ironman || woodcutting >= 56 && owned.applyAsInt(ItemID.ARCTIC_PINE_LOG) >= required;
	}

	Map<Skill, Integer> skills(Stop stop, int stage)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.FI_SPLIT:
				return craftSplitLogs(splitLogsMissing(stage)) ? Map.of(Skill.WOODCUTTING, 56) : Map.of();
			case CheckpointId.FI_BRIDGE_W: case CheckpointId.FI_BRIDGE_E: return Map.of(Skill.CONSTRUCTION, 20);
			case CheckpointId.FI_HIDES: return ironman ? Map.of(Skill.CRAFTING, owned.applyAsInt(ItemID.YAK_HIDE_ARMOUR_BODY) == 0 ? 46 : 43) : Map.of();
			case CheckpointId.FI_MAKE_SHIELD: return ironman ? Map.of(Skill.WOODCUTTING, 56) : Map.of();
			default: return Map.of();
		}
	}

	int splitLogsMissing(int stage)
	{
		return Math.max(0, splitLogsNeeded(stage) - owned.applyAsInt(ItemID.ARCTIC_PINE_SPLIT));
	}

	int splitLogsNeeded(int stage)
	{
		return stage < 140 ? 8 : (westRepaired ? 0 : 4) + (eastRepaired ? 0 : 4);
	}

	List<Stop> remaining(int stage)
	{
		var route = new ArrayList<Stop>();
		if (stage < 5) route.add(FI_START);
		if (stage < 20) route.add(FI_TUNA);
		if (stage < 30) route.add(FI_ASK_ORE);
		if (stage < 40) route.add(FI_ORE);
		if (stage < 50) route.add(FI_JESTER_ORDER);
		if (stage < 60)
		{
			if (JESTER.stream().anyMatch(id -> owned.applyAsInt(id) == 0)) route.add(FI_OUTFIT);
			if (stage < 55 && !dressedPerformance) route.add(FI_SLUG_ONE);
			route.add(FI_SPY_ONE);
		}
		if (stage < 90) route.add(FI_REPORT_ONE);
		if (stage < 100) route.add(FI_MAWNIS);
		if (stage < 110) route.add(FI_ROPES);
		if (stage < 130)
		{
			if (owned.applyAsInt(ItemID.ARCTIC_PINE_SPLIT) < 8) route.add(FI_SPLIT);
			route.add(FI_LOGS);
		}
		if (stage < 140) route.add(FI_BRIEF);
		if (stage < 150)
		{
			if (stage >= 140 && (!westRepaired || !eastRepaired) && splitLogsMissing(stage) > 0) route.add(FI_SPLIT);
			if (!westRepaired) route.add(FI_BRIDGE_W);
			if (!eastRepaired) route.add(FI_BRIDGE_E);
		}
		if (stage < 160) route.add(FI_BRIDGE_REPORT);
		if (stage < 200) route.add(FI_TAX_START);
		if (stage < 210)
		{
			// The game reuses merchant flags for both taxes. Read them only for the current round.
			if (stage < 200 || !oreMerchantPaid && !armourMerchantPaid) route.add(FI_TAX_HRING);
			if (stage < 200 || !weaponMerchantPaid) route.add(FI_TAX_SKULI);
			if (stage < 200 || !cookPaid && !fishMerchantPaid) route.add(FI_TAX_KEEPA);
			if (stage < 200 || !landladyPaid) route.add(FI_TAX_VANLIGGA);
			route.add(FI_TAX_REPORT);
		}
		if (stage < 230)
		{
			if (stage < 210 || !armourMerchantPaid) route.add(FI_BEARD_RAUM);
			if (stage < 210 || !oreMerchantPaid) route.add(FI_BEARD_HRING);
			if (stage < 210 || !weaponMerchantPaid) route.add(FI_BEARD_SKULI);
			if (stage < 210 || !cookPaid) route.add(FI_BEARD_KEEPA);
			if (stage < 210 || !fishMerchantPaid) route.add(FI_BEARD_FLOSI);
			route.add(FI_BEARD_REPORT);
		}
		if (stage < 240)
		{
			// The same chest can replace pieces lost between performances.
			if (stage >= 60 && JESTER.stream().anyMatch(id -> owned.applyAsInt(id) == 0)) route.add(FI_OUTFIT);
			if (stage < 235 && !dressedPerformance) route.add(FI_SLUG_TWO);
			route.add(FI_SPY_TWO);
		}
		if (stage < 260) route.add(FI_REPORT_TWO);
		if (stage < 270) route.add(FI_DECREE);
		if (stage < 275) route.add(FI_DELIVER_DECREE);
		if (stage < 280) route.add(FI_RITES);
		if (stage < 290)
		{
			if (curedHidesNeeded() > 0) route.add(FI_HIDES);
			route.add(FI_ARMOUR);
		}
		if (stage < 300)
		{
			if (owned.applyAsInt(ItemID.FREMMENIK_ROUND_SHIELD) == 0) route.add(FI_MAKE_SHIELD);
			route.add(FI_SHIELD);
		}
		if (stage < 330 && owned.applyAsInt(ItemID.FRISR_TROLLKINGHEAD) == 0)
		{
			if (!inCaves(player)) route.add(FI_CAVE);
			if (stage < 320)
			{
				if (!inKingRoom(player) && (!inCaves(player) || trollsLeft > 0)) route.add(FI_TROLLS);
				route.add(FI_KING);
			}
			route.add(FI_HEAD);
		}
		if (stage < 330) route.add(FI_HEAD_REPORT);
		route.add(FI_FINISH);
		return route;
	}

	private static boolean inKingRoom(WorldPoint p)
	{
		return p != null && p.getPlane() == 1 && within(p, 2374, 2396, 10242, 10261);
	}

	static boolean inCaves(WorldPoint p)
	{
		return inKingRoom(p) || p != null && p.getPlane() == 1 && within(p, 2373, 2412, 10262, 10300);
	}

	static Side side(WorldPoint p)
	{
		if (p == null) return Side.MAINLAND;
		if (inCaves(p) || within(p, 2304, 2368, 3775, 3842)
			|| within(p, 2368, 2383, 3826, 3842) || within(p, 2306, 2431, 3843, 3913)) return Side.NEITIZNOT;
		if (within(p, 2369, 2432, 3777, 3825) || within(p, 2402, 2434, 3825, 3842)) return Side.JATIZSO;
		return Side.MAINLAND;
	}

	private static boolean within(WorldPoint p, int minX, int maxX, int minY, int maxY)
	{
		return p.getX() >= minX && p.getX() <= maxX && p.getY() >= minY && p.getY() <= maxY;
	}

	static TravelLeg ferry(WorldPoint from, WorldPoint to, boolean available)
	{
		if (!available || from == null || to == null || inCaves(from)) return null;
		Side start = side(from);
		Side finish = side(to);
		if (start == finish) return null;
		if (start == Side.JATIZSO)
			return new TravelLeg(JATIZSO_DOCK, MORD_MAINLAND, "Mord Gunnars", "Take Mord’s ferry to Rellekka.", "Ferry to Rellekka", 18);
		if (start == Side.NEITIZNOT)
			return new TravelLeg(NEITIZNOT_DOCK, MARIA_MAINLAND, "Maria Gunnars", "Take Maria’s ferry to Rellekka.", "Ferry to Rellekka", 18);
		return finish == Side.JATIZSO
			? new TravelLeg(MORD_MAINLAND, JATIZSO_DOCK, "Mord Gunnars", "Take Mord’s ferry to Jatizso.", "Ferry to Jatizso", 18)
			: new TravelLeg(MARIA_MAINLAND, NEITIZNOT_DOCK, "Maria Gunnars", "Take Maria’s ferry to Neitiznot.", "Ferry to Neitiznot", 18);
	}

	static TaxVisit taxVisit(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.FI_TAX_HRING: return TaxVisit.TAX_HRING;
			case CheckpointId.FI_TAX_SKULI: return TaxVisit.TAX_SKULI;
			case CheckpointId.FI_TAX_KEEPA: return TaxVisit.TAX_KEEPA;
			case CheckpointId.FI_TAX_VANLIGGA: return TaxVisit.TAX_VANLIGGA;
			case CheckpointId.FI_BEARD_HRING: return TaxVisit.BEARD_HRING;
			case CheckpointId.FI_BEARD_RAUM: return TaxVisit.BEARD_RAUM;
			case CheckpointId.FI_BEARD_SKULI: return TaxVisit.BEARD_SKULI;
			case CheckpointId.FI_BEARD_KEEPA: return TaxVisit.BEARD_KEEPA;
			case CheckpointId.FI_BEARD_FLOSI: return TaxVisit.BEARD_FLOSI;
			default: return null;
		}
	}
}
