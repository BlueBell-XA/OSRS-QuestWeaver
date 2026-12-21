package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class BetweenRockProgress
{
	static final WorldPoint DONDAKAN = new WorldPoint(2822, 10167, 0);
	static final WorldPoint FERRY_OUT = new WorldPoint(2829, 10129, 0);
	static final WorldPoint FERRY_BACK = new WorldPoint(2854, 10142, 0);
	static final WorldPoint DWARVEN_MINE = new WorldPoint(3019, 3450, 0);
	static final WorldPoint KHORVAK = new WorldPoint(2867, 9876, 0);
	static final List<Integer> MOULDS = List.of(ItemID.AMMO_MOULD, ItemID.DOUBLE_AMMO_MOULD);

	private static final Set<Integer> AVATARS = Set.of(NpcID.DWARF_ROCK_AVATAR_MAGE, NpcID.DWARF_ROCK_AVATAR_MAGE_GREEN,
		NpcID.DWARF_ROCK_AVATAR_MAGE_YELLOW, NpcID.DWARF_ROCK_AVATAR_ARCHER, NpcID.DWARF_ROCK_AVATAR_ARCHER_GREEN,
		NpcID.DWARF_ROCK_AVATAR_ARCHER_YELLOW, NpcID.DWARF_ROCK_AVATAR_WARRIOR, NpcID.DWARF_ROCK_AVATAR_WARRIOR_GREEN,
		NpcID.DWARF_ROCK_AVATAR_WARRIOR_YELLOW);

	final int stage;
	final boolean charmed;
	final int goldOre;
	final boolean realm;
	final boolean ordinaryMould;
	final boolean doubleMould;
	final boolean chargedWealth;
	final int coins;
	private final WorldPoint player;
	private final boolean avatar;
	private final boolean firedGold;
	private final boolean testedGold;
	private final boolean solved;
	private final IntPredicate owns;

	BetweenRockProgress(Client client, int stage, TripSupplies.Snapshot items, WorldPoint player, IntPredicate owns)
	{
		this.stage = stage;
		this.owns = owns;
		this.player = player;
		charmed = items != null && items.equipment.stream().anyMatch(stack -> stack.itemId == ItemID.RING_OF_CHAROS_UNLOCKED);
		goldOre = items == null ? 0 : items.carried(ItemID.GOLD_ORE);
		coins = items == null ? 0 : items.carried(ItemID.COINS);
		realm = inRealm(player);
		avatar = realm && avatarNearby(client);
		testedGold = flag(client, VarbitID.DWARFROCK_GOLD_CANNONBALL);
		firedGold = flag(client, VarbitID.DWARFROCK_FIRED_GOLD_CANNONBALL);
		solved = flag(client, VarbitID.DWARFROCK_SCHEMATICS_SOLVED) || owns.test(ItemID.DWARF_ROCK_SCHEMATIC_ASSEMBLED);
		ordinaryMould = owns.test(ItemID.AMMO_MOULD);
		doubleMould = owns.test(ItemID.DOUBLE_AMMO_MOULD);
		chargedWealth = items != null && ItemCollections.RING_OF_WEALTHS.getItems().stream().anyMatch(id -> items.carried(id) > 0
				|| items.equipment.stream().anyMatch(stack -> stack.itemId == id));
	}

	Stop next()
	{
		switch (stage)
		{
			case 20: return hasMould() ? ROCK_ROLAD : ROCK_MOULD;
			case 30:
				if (owns.test(ItemID.DWARF_ROCK_BOOK)) return ROCK_READ_BOOK;
				if (owns.test(ItemID.DWARF_ROCK_PAGEX3)) return ROCK_BOOK;
				if (!owns.test(ItemID.DWARF_ROCK_PAGE2)) return ROCK_CART_PAGE;
				if (!owns.test(ItemID.DWARF_ROCK_PAGE1)) return ROCK_SCORPION_PAGE;
				return owns.test(ItemID.DWARF_ROCK_PAGE3) ? ROCK_BOOK : ROCK_MINING_PAGE;
			case 60:
				if (firedGold) return ROCK_SHOT_REPORT;
				if (owns.test(ItemID.DWARF_ROCK_CANNONBALL_GOLD)) return ROCK_SHOOT_GOLD;
				if (testedGold) return hasMould() ? ROCK_CANNONBALL : ROCK_MOULD;
				return ROCK_SHOW_GOLD;
			case 80: return schematicNext();
			case 90:
				if (!realm) return owns.test(ItemID.DWARF_GOLDROCK_HELMET) ? ROCK_LAUNCH : ROCK_REMAKE_HELMET;
				if (avatar) return ROCK_AVATAR;
				return goldOre >= 6 ? ROCK_FLAME : ROCK_MINE_GOLD;
			default: return null;
		}
	}

	private Stop schematicNext()
	{
		boolean helmet = owns.test(ItemID.DWARF_GOLDROCK_HELMET);
		if (solved) return helmet ? ROCK_LAUNCH : ROCK_REMAKE_HELMET;
		if (!owns.test(ItemID.DWARF_ROCK_BASE_SCHEMATIC)) return ROCK_BASE_PLAN;
		if (!owns.test(ItemID.DWARF_ROCK_SCHEMATIC2)) return ROCK_ENGINEER_PLAN;
		if (owns.test(ItemID.DWARF_ROCK_SCHEMATIC3)) return ROCK_ASSEMBLE;
		return helmet ? ROCK_KHORVAK : ROCK_HELMET;
	}

	boolean hasMould()
	{
		return ordinaryMould || doubleMould;
	}

	int inboundFare()
	{
		return charmed ? 0 : 2;
	}

	int outboundFare()
	{
		return charmed ? 0 : Math.min(2, coins);
	}

	int fareFor(Stop stop)
	{
		if (realm || stop.destination == null) return 0;
		if (acrossFerry(stop.destination)) return acrossFerry(player) ? 0 : inboundFare();
		return acrossFerry(player) ? outboundFare() : 0;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.ROCK_CANNONBALL: return Map.of(Skill.SMITHING, 35);
			case CheckpointId.ROCK_HELMET: case CheckpointId.ROCK_REMAKE_HELMET: return Map.of(Skill.SMITHING, 50);
			case CheckpointId.ROCK_LAUNCH: return Map.of(Skill.DEFENCE, 30, Skill.MINING, 40);
			case CheckpointId.ROCK_MINE_GOLD: return Map.of(Skill.MINING, 40);
			default: return Map.of();
		}
	}

	static boolean inRealm(WorldPoint point)
	{
		return within(point, 2306, 4928, 2440, 4990);
	}

	static boolean acrossFerry(WorldPoint point)
	{
		return within(point, 2816, 10140, 2878, 10176);
	}

	static boolean dwarvenMine(WorldPoint point)
	{
		return within(point, 2960, 9696, 3062, 9854);
	}

	static boolean boundForMine(WorldPoint from, WorldPoint to)
	{
		return acrossFerry(to) && !acrossFerry(from) && !inRealm(from);
	}

	static TravelLeg ferry(WorldPoint from, WorldPoint to, BetweenRockProgress live)
	{
		return ferryWithAccess(from, to, ferryAccess(live));
	}

	@lombok.Value
	static class FerryAccess
	{
		boolean charmed;
		boolean chargedWealth;
		int inboundFare;
		int outboundFare;
	}

	static FerryAccess ferryAccess(BetweenRockProgress live)
	{
		return live == null ? new FerryAccess(false, false, 2, 2)
			: new FerryAccess(live.charmed, live.chargedWealth, live.inboundFare(), live.outboundFare());
	}

	static TravelLeg ferryWithAccess(WorldPoint from, WorldPoint to, FerryAccess access)
	{
		if (from == null || to == null) return null;
		if (acrossFerry(from) && !acrossFerry(to) && !inRealm(to))
			return new TravelLeg(FERRY_BACK, FERRY_OUT, "River Kelda ferry",
				access.charmed ? "Charm the Dwarven Ferryman to return for free." : "Take the ferryman back to the entrance shore. He will take up to two carried coins.",
				"Return to the entrance shore", 16, access.outboundFare);
		if (!boundForMine(from, to)) return null;
		int fare = access.inboundFare;
		if (GiantDwarfProgress.inCaves(from))
			return new TravelLeg(FERRY_OUT, FERRY_BACK, "River Kelda ferry",
				fare == 0 ? "Charm the Dwarven Ferryman to reach Dondakan for free." : "Pay the Dwarven Ferryman two coins to cross towards Dondakan.",
				"Take the ferry to Dondakan’s side", 16, fare);
		return new TravelLeg(GiantDwarfProgress.ENTRANCE, FERRY_BACK, "Keldagrim south-west mine",
			"Enter the cave east of Rellekka, take the passage between the statues and use the Dwarven Ferryman.",
			"Enter the cave and cross the River Kelda", 60, fare);
	}

	static TravelLeg wealth(WorldPoint from, WorldPoint to)
	{
		if (!boundForMine(from, to) || from == null || from.getPlane() != 0 || from.getY() >= 6400) return null;
		return new TravelLeg(from, DONDAKAN, "Ring of wealth",
			"Use a charged ring of wealth to teleport to Dondakan’s rock.", "Teleport to Dondakan’s rock", 12);
	}

	private static boolean avatarNearby(Client client)
	{
		var local = client.getLocalPlayer();
		var world = local == null ? client.getTopLevelWorldView() : local.getWorldView();
		if (world == null || world.npcs() == null) return false;
		for (var npc : world.npcs())
		{
			if (AVATARS.contains(npc.getId())) return true;
		}
		return false;
	}

	private static boolean flag(Client client, int id)
	{
		return client.getVarbitValue(id) == 1;
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX && point.getY() >= minY && point.getY() <= maxY;
	}
}
