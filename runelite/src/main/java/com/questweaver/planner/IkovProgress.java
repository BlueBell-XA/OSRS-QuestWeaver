package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.requirements.conditional.ObjectCondition;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class IkovProgress
{
	static final int THROWN_AMMO_TARGET = 50;
	private static final int[] KNIFE_LEVELS = {1, 1, 5, 10, 20, 30, 40, 60};
	private static final int[] DART_LEVELS = {1, 1, 5, 10, 20, 30, 40, 50, 60};
	private static final int[] AXE_LEVELS = {1, 1, 5, 20, 30, 40, 61};
	private static final WorldPoint BRACKET = new WorldPoint(2671, 9804, 0);
	static final WorldPoint WOODS_ENTRANCE = new WorldPoint(2659, 3492, 0);
	final int stage;
	final int weight;
	final int thieving;
	final int arrows;
	final int weapon;
	final boolean thrown;
	final boolean hasBoots;
	final boolean hasStaff;
	final boolean hasShortcut;
	private final boolean leverInstalled;
	private final boolean leverPulled;
	private final boolean inArrowCavern;
	private final boolean inGuardianRoom;
	private final IntPredicate owns;

	IkovProgress(Client client, TripSupplies.Snapshot items, IntPredicate owns, int stage, WorldPoint player)
	{
		this.stage = stage;
		this.owns = owns;
		weight = client.getWeight();
		thieving = client.getBoostedSkillLevel(Skill.THIEVING);
		arrows = items == null ? 0 : items.carried(ItemID.ICE_ARROW) + items.banked(ItemID.ICE_ARROW)
			+ items.equipment.stream().filter(item -> item.itemId == ItemID.ICE_ARROW).mapToInt(item -> item.quantity).sum();
		int ranged = client.getRealSkillLevel(Skill.RANGED);
		var throwables = new ArrayList<Integer>();
		addTiers(throwables, ItemCollections.THROWING_KNIVES.getItems(), KNIFE_LEVELS, ranged, 4);
		addTiers(throwables, ItemCollections.DARTS.getItems(), DART_LEVELS, ranged, 4);
		addTiers(throwables, ItemCollections.THROWING_AXES.getItems(), AXE_LEVELS, ranged, 1);
		int selectedThrown = select(throwables, items, owns);
		int selectedBow = select(bows(ranged), items, owns);
		thrown = selectedThrown != 0 || selectedBow == 0;
		weapon = selectedThrown != 0 ? selectedThrown : selectedBow != 0 ? selectedBow : ItemID.BRONZE_KNIFE;
		hasBoots = owns.test(ItemID.IKOV_BOOTSOFLIGHTNESS) || owns.test(ItemID.IKOV_BOOTSOFLIGHTNESSWORN);
		hasStaff = owns.test(ItemID.IKOV_STAFFOFARMARDYL);
		hasShortcut = owns.test(ItemID.IKOV_SHINYKEY);
		boolean nearBracket = stage >= 10 && stage <= 30 && player != null && player.distanceTo2D(BRACKET) <= 23;
		leverPulled = nearBracket && new ObjectCondition(ObjectID.IKOV_LEVERDOWN, BRACKET).check(client);
		leverInstalled = leverPulled || nearBracket && new ObjectCondition(ObjectID.IKOV_MENDEDLEVER, BRACKET).check(client);
		inArrowCavern = LunarProgress.in(player, 2657, 9785, 2692, 9800)
			|| LunarProgress.in(player, 2657, 9800, 2666, 9802) || LunarProgress.in(player, 2682, 9799, 2749, 9852);
		inGuardianRoom = LunarProgress.in(player, 2633, 9894, 2651, 9914);
	}

	private static void addTiers(List<Integer> allowed, List<Integer> items, int[] levels, int ranged, int variants)
	{
		// Knife and dart collections group each metal with its three poisoned variants.
		for (int tier = 0; tier < levels.length; tier++)
			if (ranged >= levels[tier]) allowed.addAll(items.subList(tier * variants, (tier + 1) * variants));
	}

	private static List<Integer> bows(int ranged)
	{
		var bows = new ArrayList<Integer>();
		if (ranged >= 40) bows.addAll(List.of(ItemID.YEW_SHORTBOW, ItemID.YEW_LONGBOW, ItemID.TRAIL_COMPOSITE_BOW_YEW));
		if (ranged >= 50) bows.addAll(List.of(ItemID.MAGIC_SHORTBOW, ItemID.MAGIC_SHORTBOW_I, ItemID.MAGIC_LONGBOW));
		if (ranged >= 60) bows.add(ItemID.DARKBOW);
		return bows;
	}

	private static int select(List<Integer> candidates, TripSupplies.Snapshot items, IntPredicate owns)
	{
		if (items != null)
		{
			for (var piece : items.equipment)
				if (candidates.contains(piece.itemId)) return piece.itemId;
			for (int candidate : candidates)
				if (items.carried(candidate) > 0) return candidate;
		}
		return candidates.stream().filter(owns::test).findFirst().orElse(0);
	}

	int arrowTarget() { return thrown ? 1 : 20; }

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (stage == 0) route.add(IKOV_START);
		if (stage < 40)
		{
			if (arrows < arrowTarget())
			{
				boolean hasLever = owns.test(ItemID.IKOV_LEVER);
				if (!leverInstalled && !inArrowCavern && !hasLever)
				{
					if (!hasBoots && weight > -1) route.add(IKOV_BOOTS);
					if (weight > -1) route.add(IKOV_LIGHTEN);
					route.add(IKOV_BRIDGE);
				}
				if (!inArrowCavern && !leverPulled) route.add(IKOV_LEVER);
				route.add(IKOV_ARROWS);
			}
			if (stage <= 10) route.add(IKOV_DISARM);
			if (stage <= 20) route.add(IKOV_PULL_TRAP);
			route.add(IKOV_LESARKUS);
		}
		if (stage < 60) route.add(IKOV_WINELDA);
		if (stage < 70 && !hasStaff)
		{
			if (!hasShortcut) route.add(IKOV_KEY);
			if (!inGuardianRoom) route.add(IKOV_WALL);
			route.add(IKOV_CHOICE);
		}
		if (stage == 70 && !owns.test(ItemID.IKOV_PENDANTOFARMARDYL)) route.add(IKOV_PENDANT);
		route.add(IKOV_FINISH);
		return route;
	}

	static boolean inDungeon(WorldPoint point)
	{
		return LunarProgress.in(point, 2625, 9759, 2749, 9914);
	}
}
