package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class MiscellaniaProgress
{
	static final WorldPoint RELLEKKA_DOCK = new WorldPoint(2629, 3693, 0);
	static final WorldPoint ISLAND_DOCK = new WorldPoint(2578, 3845, 0);
	static final WorldPoint DUNGEON_EXIT = new WorldPoint(2612, 3868, 0);
	static final WorldPoint ETCETERIA_BANK = new WorldPoint(2612, 3900, 0);
	static final List<Integer> CAKES = List.of(ItemID.CAKE, ItemID.CHOCOLATE_CAKE);
	static final List<Integer> RINGS = List.of(ItemID.GOLD_RING, ItemID.SAPPHIRE_RING, ItemID.EMERALD_RING,
		ItemID.RUBY_RING, ItemID.DIAMOND_RING);
	static final List<Integer> BOWS = List.of(ItemID.SHORTBOW, ItemID.LONGBOW, ItemID.OAK_SHORTBOW, ItemID.OAK_LONGBOW,
		ItemID.WILLOW_SHORTBOW, ItemID.WILLOW_LONGBOW, ItemID.MAPLE_SHORTBOW, ItemID.MAPLE_LONGBOW,
		ItemID.YEW_SHORTBOW, ItemID.YEW_LONGBOW);
	private static final List<Stop> FIRES = List.of(ROY_FIRE1, ROY_FIRE2, ROY_FIRE3, ROY_FIRE4, ROY_FIRE5);
	private static final int REQUIRED_APPROVAL = 96;

	private final Client client;
	private final IntUnaryOperator owned;
	private final WorldPoint player;
	final int approval;
	final boolean brand;
	final boolean flowersGiven;
	final boolean heirGiftGiven;
	final int liftStage;
	final boolean enteredDungeon;
	final boolean crevicePropped;
	final boolean swingRoped;
	final int coalNeeded;
	final boolean canMineCoal;

	MiscellaniaProgress(Client client, IntUnaryOperator owned, WorldPoint player)
	{
		this.client = client;
		this.owned = owned;
		this.player = player;
		approval = client.getVarbitValue(VarbitID.MISC_APPROVAL);
		brand = flag(VarbitID.MISC_PARTNER_MULTIVAR);
		flowersGiven = flag(VarbitID.MISC_S1_GIVE);
		heirGiftGiven = flag(VarbitID.MISC_S2_GIVE);
		liftStage = client.getVarbitValue(VarbitID.ROYAL_LIFTSTAGE);
		enteredDungeon = client.getVarbitValue(VarbitID.ROYAL_MISC) >= 60;
		crevicePropped = flag(VarbitID.ROYAL_MISC_USEDMININGPROP);
		swingRoped = flag(VarbitID.ROYAL_MISC_ROPELOC);
		coalNeeded = Math.max(0, 5 - client.getVarbitValue(VarbitID.ROYAL_COALINENGINE));
		canMineCoal = client.getBoostedSkillLevel(Skill.MINING) >= 30;
	}

	List<Stop> throne(int phase)
	{
		var route = new ArrayList<Stop>();
		boolean trusted = flag(VarbitID.MISC_ACCEPTEDTORULE) || phase >= 20;
		if (!trusted && !flowersGiven && ItemCollections.FLOWERS.getItems().stream().noneMatch(this::has))
			route.add(THR_FLOWERS);
		if (phase == 0) route.add(THR_START);
		if (!trusted)
		{
			boolean readyForGift = flag(VarbitID.MISC_S2_D1) && flag(VarbitID.MISC_S2_D2) && flag(VarbitID.MISC_S2_D3);
			boolean readyForRing = flag(VarbitID.MISC_S3_EMOTE);
			if (!readyForRing && (!readyForGift || heirGiftGiven)) route.add(THR_COURT);
			if (phase > 0 && !heirGiftGiven) route.add(brand ? THR_CAKE : THR_BOW);
			route.add(THR_RING);
		}
		if (phase <= 10) route.add(THR_SIGRID);
		if (phase <= 20) route.add(THR_VARGAS);
		if (phase <= 30) route.add(THR_SIGRID_TERMS);
		if (phase <= 60 && !has(ItemID.MISC_GOOD_ANTHEM) && !has(ItemID.MISC_TREATY))
		{
			if (!has(ItemID.MISC_AWFUL_ANTHEM)) route.add(THR_ANTHEM);
			route.add(THR_TRANSLATE);
		}
		if (phase <= 60 && !has(ItemID.MISC_TREATY)) route.add(THR_TREATY);
		if (phase <= 70) route.add(THR_REPORT);
		if (phase <= 80)
		{
			if (!has(ItemID.MISC_GIANT_PEN))
			{
				if (!has(ItemID.MISC_GIANT_NIB)) route.add(THR_NIB);
				route.add(THR_PEN);
			}
			route.add(THR_PEN_REPORT);
		}
		if (approval < REQUIRED_APPROVAL) route.add(approvalStop());
		route.add(THR_FINISH);
		return route;
	}

	private Stop approvalStop()
	{
		if (client.getBoostedSkillLevel(Skill.MINING) >= 35) return THR_MINE;
		if (client.getBoostedSkillLevel(Skill.WOODCUTTING) >= 45) return THR_CHOP;
		return THR_APPROVAL;
	}

	int approvalFlowerBudget(int phase)
	{
		int baseline = phase >= 90 ? approval : Math.max(32, approval);
		// Budget proportionally to the published estimate of 152 purchases from 25% approval.
		return 15 * ((152 * Math.max(0, REQUIRED_APPROVAL - baseline) + 63) / 64);
	}

	List<Stop> royal(int phase)
	{
		var route = new ArrayList<Stop>();
		int misc = client.getVarbitValue(VarbitID.ROYAL_MISC);
		int etc = client.getVarbitValue(VarbitID.ROYAL_ETC);
		if (phase == 0) route.add(ROY_START);
		if (phase <= 10) route.add(ROY_PARTNER);
		if (misc < 10) route.add(ROY_VARGAS);
		if (misc < 20 && !flag(VarbitID.ROYAL_MISC_VILLAGERS_ABOUTTHEFTS)) route.add(ROY_GARDENER);
		if (misc < 20 && etc < 20)
		{
			if (etc < 10) route.add(ROY_SIGRID);
			if (!flag(VarbitID.ROYAL_ETC_VILLAGERS_ABOUTTHEFTS)) route.add(ROY_MATILDA);
			route.add(ROY_REPORT_EAST);
		}
		if (misc < 20) route.add(ROY_REPORT_WEST);
		if (misc < 30) route.add(ROY_GHRIM);
		if (misc < 40) route.add(ROY_SAILOR);
		if (misc < 50) route.add(ROY_SCROLL);
		if (misc < 120)
		{
			if (!inDungeon(player)) route.add(ROY_ENTER);
			if (misc < 80) route.add(ROY_DONAL);
			boolean beforeCrevice = !inDungeon(player) || within(player, 2494, 2508, 10240, 10281)
				|| within(player, 2494, 2539, 10240, 10274);
			if (!crevicePropped || beforeCrevice) route.add(ROY_CREVICE);
			if (liftStage < 6) route.add(ROY_SCAFFOLD);
			if (liftStage < 7 && coalNeeded > 0) route.add(ROY_FUEL);
			if (liftStage < 7 || beforeCrevice || inLiftRoom(player)) route.add(ROY_LIFT);
			if (liftStage < 7 || beforeCrevice || inPlankRoom(player)) route.add(ROY_TUNNEL);

			int chapters = Math.min(FIRES.size(), client.getVarbitValue(VarbitID.ROYAL_MISC_NUMBEROFCHAPTERS));
			// Leaving the caves can require crossing the rope again even though it remains attached.
			if (liftStage < 7 || beforeCrevice || inBeforeSwing(player)) route.add(ROY_SWING);
			route.addAll(FIRES.subList(chapters, FIRES.size()));
			if (misc < 110)
			{
				// The caves only open once the game counts the whole diary as read, which moves the quest to 100.
				if (misc < 100) route.add(ROY_DIARY);
				route.add(ROY_KIDS);
			}
			route.add(ROY_BOSS);
		}
		if (etc < 40)
		{
			if (misc < 120 || inDungeon(player)) route.add(ROY_ESCAPE);
			else if (!has(ItemID.ROYAL_BOX)) route.add(ROY_RECOVER_BOX);
			route.add(ROY_BOX);
		}
		route.add(ROY_FINISH);
		return route;
	}

	private boolean flag(int id)
	{
		return client.getVarbitValue(id) > 0;
	}

	private boolean has(int id)
	{
		return owned.applyAsInt(id) > 0;
	}

	private static boolean within(WorldPoint p, int minX, int maxX, int minY, int maxY)
	{
		return p != null && p.getX() >= minX && p.getX() <= maxX && p.getY() >= minY && p.getY() <= maxY;
	}

	static boolean onIslands(WorldPoint p)
	{
		return within(p, 2491, 2627, 3835, 3904);
	}

	static boolean inDungeon(WorldPoint p)
	{
		return within(p, 2494, 2625, 10240, 10304);
	}

	private static boolean inLiftRoom(WorldPoint point)
	{
		return within(point, 2501, 2509, 10282, 10291) && point.getPlane() == 0;
	}

	private static boolean inPlankRoom(WorldPoint point)
	{
		return within(point, 2508, 2512, 10282, 10293) && point.getPlane() == 1;
	}

	private static boolean inBeforeSwing(WorldPoint point)
	{
		return inLiftRoom(point) || inPlankRoom(point) || within(point, 2509, 2540, 10290, 10301);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inDungeon(point) ? ROY_ENTER.destination : point;
	}

	static TravelLeg ferry(WorldPoint from, WorldPoint to, boolean available)
	{
		if (from == null || to == null || !available || inDungeon(from)) return null;
		boolean leaving = onIslands(from);
		if (leaving == onIslands(to)) return null;
		return leaving
			? new TravelLeg(ISLAND_DOCK, RELLEKKA_DOCK, "Miscellania sailor", "Take the longboat to Rellekka.", "Longboat to Rellekka", 18)
			: new TravelLeg(RELLEKKA_DOCK, ISLAND_DOCK, "Rellekka sailor", "Take the longboat to Miscellania.", "Longboat to Miscellania", 18);
	}

	static TravelLeg arrival(WorldPoint from, WorldPoint to, boolean longboat, boolean chargedRing)
	{
		var ferry = ferry(from, to, longboat);
		if (ferry == null || !chargedRing || !onIslands(to)) return ferry;
		var teleport = new TravelLeg(from, THR_FLOWERS.destination, "Ring of wealth", "Rub the charged ring and select Miscellania.",
			"Teleport to Miscellania", 10);
		return teleport.cost(from, to) < ferry.cost(from, to) ? teleport : ferry;
	}
}
