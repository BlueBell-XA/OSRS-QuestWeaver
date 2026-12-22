package com.questweaver.planner;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Observations for disguise recovery and partially completed tribal keys. */
final class GoblinTempleProgress
{
	static final WorldPoint CAVE_ENTRANCE = new WorldPoint(2624, 3393, 0);
	static final WorldPoint SOUTH_STAIRS = new WorldPoint(2714, 5283, 0);
	static final List<Integer> POTIONS = List.of(ItemID.LOTG_1DOSEGOBLIN, ItemID.LOTG_2DOSEGOBLIN,
		ItemID.LOTG_3DOSEGOBLIN, ItemID.LOTG_4DOSEGOBLIN);
	static final List<Integer> BLACK_DISGUISE = List.of(ItemID.GOBLIN_ARMOUR_BLACK, ItemID.GOLEM_INK);

	static final class Tribe
	{
		final Stop stop;
		final int key;
		final int mail;
		final int dye;
		final String colour;
		final String source;

		Tribe(Stop stop, int key, int mail, int dye, String colour, String source)
		{
			this.stop = stop;
			this.key = key;
			this.mail = mail;
			this.dye = dye;
			this.colour = colour;
			this.source = source;
		}
	}

	// Match the embedded guide's order. Black is obtained before the bleaching errand.
	static final List<Tribe> TRIBES = List.of(
		new Tribe(LOTG_BLACK_KEY, ItemID.LOTG_KEY_BLACK, ItemID.GOBLIN_ARMOUR_BLACK, ItemID.GOLEM_INK, "black", ""),
		new Tribe(LOTG_PURPLE, ItemID.LOTG_KEY_PURPLE, ItemID.GOBLIN_ARMOUR_PURPLE, ItemID.PURPLEDYE, "purple",
			"Mix red and blue dyes from Aggie in Draynor Village"),
		new Tribe(LOTG_ORANGE, ItemID.LOTG_KEY_ORANGE, ItemID.GOBLIN_ARMOUR_ORANGE, ItemID.ORANGEDYE, "orange",
			"Mix red and yellow dyes from Aggie in Draynor Village"),
		new Tribe(LOTG_BLUE, ItemID.LOTG_KEY_BLUE, ItemID.GOBLIN_ARMOUR_DARKBLUE, ItemID.BLUEDYE, "blue",
			"Take two woad leaves and five coins to Aggie in Draynor Village"),
		new Tribe(LOTG_YELLOW, ItemID.LOTG_KEY_YELLOW, ItemID.GOBLIN_ARMOUR_YELLOW, ItemID.YELLOWDYE, "yellow",
			"Take two onions and five coins to Aggie in Draynor Village"),
		new Tribe(LOTG_WHITE, ItemID.LOTG_KEY_WHITE, ItemID.GOBLIN_ARMOUR_WHITE, -1, "white", ""));

	final boolean disguised;
	final boolean selecting;
	final boolean knowsWhitefish;
	final boolean hasPotion;
	final boolean inTemple;
	final boolean inCrypt;
	final boolean inMachineArea;
	final boolean hasBlackMail;
	final List<Tribe> missingKeys;
	private final IntPredicate owns;
	private final boolean hasItems;

	GoblinTempleProgress(Client client, WorldPoint player, TripSupplies.Snapshot items, IntPredicate owns)
	{
		this.owns = owns;
		hasItems = items != null;
		disguised = client.getVarbitValue(VarbitID.LOTG_PLAYER_IS_A_GOBLIN) == 1;
		var widget = client.getWidget(InterfaceID.LotgMakeover.CONFIRM);
		selecting = widget != null && !widget.isHidden();
		knowsWhitefish = client.getVarbitValue(VarbitID.LOTG_KNOW_ABOUT_FISH) == 1;
		hasPotion = POTIONS.stream().anyMatch(owns::test);
		inTemple = inRegion(player, 14915);
		inCrypt = inRegion(player, 14916);
		inMachineArea = inSouthDungeon(player) || inYubiusk(player);
		hasBlackMail = owns.test(ItemID.GOBLIN_ARMOUR_BLACK);
		var missing = new ArrayList<Tribe>();
		for (Tribe tribe : TRIBES)
			if (!owns.test(tribe.key)) missing.add(tribe);
		missingKeys = List.copyOf(missing);
	}

	boolean needsTransformation()
	{
		return !disguised && !selecting && !inTemple && !inCrypt;
	}

	boolean needsPotion()
	{
		return hasItems && needsTransformation() && !hasPotion;
	}

	boolean needsWhiteMail()
	{
		return !owns.test(ItemID.LOTG_KEY_WHITE) && !owns.test(ItemID.GOBLIN_ARMOUR_WHITE);
	}

	void addOutstandingKeys(List<Stop> remaining)
	{
		if (!owns.test(ItemID.LOTG_KEY_BLACK))
		{
			if (hasItems && !hasBlackMail) remaining.add(LOTG_BLACK_MAIL);
			remaining.add(LOTG_BLACK_KEY);
		}
		if (needsWhiteMail())
		{
			if (!knowsWhitefish) remaining.add(LOTG_AGGIE);
			if (!owns.test(ItemID.LOTG_WHITEFISH)) remaining.add(LOTG_WHITEFISH);
			// A previously obtained black key does not imply its mail survived.
			if (hasItems && !hasBlackMail && owns.test(ItemID.LOTG_KEY_BLACK)) remaining.add(LOTG_BLACK_MAIL);
			remaining.add(LOTG_BLEACH);
		}
		for (Tribe tribe : missingKeys)
			if (tribe.stop != LOTG_BLACK_KEY) remaining.add(tribe.stop);
		remaining.add(LOTG_CRYPT);
	}

	static boolean inRegion(WorldPoint point, int region)
	{
		return point != null && point.getRegionID() == region;
	}

	static boolean inSouthDungeon(WorldPoint point)
	{
		return inRegion(point, 10833) || point != null && point.getPlane() == 3
			&& LunarProgress.in(point, 2680, 5200, 2751, 5252);
	}

	static boolean inYubiusk(WorldPoint point)
	{
		return inRegion(point, 14148);
	}

	static boolean inCaveOrTemple(WorldPoint point)
	{
		return inRegion(point, 10393) || inRegion(point, 14915) || inRegion(point, 14916);
	}
}
