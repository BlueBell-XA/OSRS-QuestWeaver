package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.helpers.quests.monkeymadnessii.MonkeyMadnessII;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class MonkeyMadnessTwoProgress
{
	static final List<Integer> NINJA = List.of(ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_NINJA_MONKEY,
		ItemID.MM_MONKEY_GREEGREE_FOR_MEDIUM_NINJA_MONKEY);
	static final List<Integer> NOTES = List.of(ItemID.MM2_MYSTERIOUS_NOTE, ItemID.MM2_MYSTERIOUS_NOTE_LEMON,
		ItemID.MM2_MYSTERIOUS_NOTE_HEATED, ItemID.MM2_GLOUGHS_NOTE);
	static final List<Integer> SLASH = List.of(ItemID.KNIFE, ItemID.BRONZE_SCIMITAR, ItemID.IRON_SCIMITAR,
		ItemID.STEEL_SCIMITAR, ItemID.MITHRIL_SCIMITAR, ItemID.ADAMANT_SCIMITAR, ItemID.RUNE_SCIMITAR, ItemID.DRAGON_SCIMITAR);
	static final WorldPoint DAERO = new WorldPoint(2466, 3495, 0);
	static final WorldPoint LUMDO = new WorldPoint(2803, 2707, 0);
	private static final Set<Stop> ATOLL = Set.of(MM2_GARKOR, MM2_AWOW, MM2_PLAN, MM2_ARCHER, MM2_TRACK,
		MM2_AGILITY, MM2_TANK, MM2_KRUK, MM2_PAW, MM2_GREEGREE, MM2_AWOW_KRUK, MM2_GARKOR_KRUK,
		MM2_LEADERS, MM2_SMITH, MM2_FLEET, MM2_PLATFORM, MM2_CHARGES, MM2_GARKOR_LAB, MM2_BARS, MM2_LAB,
		MM2_ONYX, MM2_INCUBATOR, MM2_GARKOR_REPORT, MM2_AWOW_REPORT, MM2_GARKOR_LAST);
	private final Client client;
	private final IntUnaryOperator owned;
	private final WorldPoint player;
	final int stage, agility, charges, gorillas, note;
	final boolean shortcut, tank, inMaze, inKrukRoom, inLab, onPlatform, inCrashSite, chargedOnyx,
		deconstructedOnyx, readyBrush, krukDisguise, defeatedKob, defeatedKeef;
	private final boolean triedTranslation;

	MonkeyMadnessTwoProgress(Client client, ConfigManager config, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.client = client;
		this.owned = owned;
		this.player = player;
		this.stage = stage;
		agility = client.getRealSkillLevel(Skill.AGILITY);
		note = has(ItemID.MM2_GLOUGHS_NOTE) ? 3 : has(ItemID.MM2_MYSTERIOUS_NOTE_HEATED) ? 2
			: has(ItemID.MM2_MYSTERIOUS_NOTE_LEMON) ? 1 : has(ItemID.MM2_MYSTERIOUS_NOTE) ? 0 : -1;
		shortcut = flag(VarbitID.MM2_MAZE_RETURN);
		inMaze = maze(player);
		inKrukRoom = inside(player, 2518, 9202, 2548, 9227) && inMaze;
		tank = !shortcut && (tankArea(player) || !inMaze && agility < 70 && has(ItemID.WOODPLANK)
			&& SLASH.stream().anyMatch(this::has) && ItemCollections.PICKAXES.getItems().stream().anyMatch(this::has));
		inLab = lab(player);
		onPlatform = platform(player);
		inCrashSite = crashSite(player);
		chargedOnyx = has(ItemID.MM2_CHARGED_ONYX);
		deconstructedOnyx = has(ItemID.MM2_DECONSTRUCTED_ONYX);
		readyBrush = has(ItemID.MM2_BRUSH_GRAPEJUICE);
		krukDisguise = has(ItemID.MM2_KRUK_GREEGREE);
		defeatedKob = flag(VarbitID.MM2_TROLL_DEFEATED);
		defeatedKeef = flag(VarbitID.MM2_OGRE_DEFEATED);
		triedTranslation = stage == 6 && MonkeyMadnessII.observedTranslationAttempt(client, config);
		charges = 6 - Integer.bitCount(client.getVarbitValue(VarbitID.MM2_PLATFORM_TARGETS) & 63);
		gorillas = Math.max(0, 3 - client.getVarbitValue(VarbitID.MM2_BREACH_KC));
	}

	boolean has(int id) { return owned.applyAsInt(id) > 0; }
	private boolean flag(int id) { return client.getVarbitValue(id) > 0; }

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (stage < 5) route.add(MM2_START);
		if (stage < 9) investigation(route);
		if (stage <= 9)
		{
			if (!flag(VarbitID.MM2_ZEP_GNOME_PILOT) && !RegionalRoute.entranaIsland(player)) route.add(MM2_LORI);
			route.add(MM2_AUGUSTE);
		}
		if (stage <= 10) route.add(MM2_ENTRANA_REPORT);
		if (stage <= 55) kruk(route);
		if (stage <= 64)
		{
			if (!defeatedKob) route.add(MM2_KOB);
			if (!defeatedKeef) route.add(MM2_KEEF);
		}
		if (stage <= 65) route.add(MM2_LEADERS);
		if (stage <= 66) route.add(MM2_SMITH);
		if (stage <= 70) route.add(MM2_FLEET);
		if (stage <= 71 && charges > 0)
		{
			if (!onPlatform) route.add(MM2_PLATFORM);
			route.add(MM2_CHARGES);
		}
		if (stage <= 75) route.add(MM2_GARKOR_LAB);
		if (stage <= 80)
		{
			if (!inLab) route.add(MM2_BARS);
			route.add(MM2_LAB);
		}
		if (stage <= 95) route.add(MM2_ONYX);
		if (stage <= 100) route.add(MM2_INCUBATOR);
		if (stage <= 105) route.add(MM2_GARKOR_REPORT);
		if (stage <= 110) route.add(MM2_AWOW_REPORT);
		if (stage <= 120) route.add(MM2_GARKOR_LAST);
		if (stage <= 125) route.add(MM2_NARNODE_SIEGE);
		if (stage <= 130) route.add(MM2_NIEVE);
		if (stage <= 140) route.add(MM2_BREACH);
		if (stage <= 155) route.add(MM2_CAVERN);
		if (stage <= 165) route.add(MM2_GLOUGH);
		if (stage <= 180 && (stage < 180 || inCrashSite)) route.add(MM2_EXIT);
		route.add(MM2_FINISH);
		return route;
	}

	private void investigation(List<Stop> route)
	{
		if (stage <= 5)
		{
			if (!flag(VarbitID.MM2_ANTIAS_CLUE))
			{
				if (client.getVarbitValue(VarbitID.MM2_FOUND_HANDKERCHIEF) < 2 && !has(ItemID.MM2_ANITAS_HANDKERCHIEF))
					route.add(MM2_HANDKERCHIEF);
				route.add(MM2_ANITA);
			}
			if (note < 0 || note < 3 && !readyBrush && !has(ItemID.MM2_BRUSH)) route.add(MM2_SEARCH);
			if (note < 1) route.add(MM2_LEMON);
			if (note < 2) route.add(MM2_HEAT);
			if (!flag(VarbitID.MM2_READ_NOTE)) route.add(MM2_GRAPES);
		}
		if (stage <= 6)
		{
			// The failed translation keeps the same main phase. The guide handles its dialogue and journal.
			if (!triedTranslation)
			{
				if (!has(ItemID.GRANDTREE_TRANSLATIONBOOK)) route.add(MM2_BOOK);
				route.add(MM2_TRANSLATE);
			}
			route.add(MM2_KING_NOTE);
		}
		if (stage <= 7) route.add(MM2_ANITA_NOTE);
		route.add(MM2_RETURN_NOTE);
	}

	private void kruk(List<Stop> route)
	{
		if (stage <= 15) route.add(MM2_GARKOR);
		if (stage <= 20) route.add(MM2_AWOW);
		if (stage <= 25) route.add(MM2_PLAN);
		if (stage <= 30) route.add(MM2_ARCHER);
		if (stage <= 35 && !inMaze) route.add(MM2_TRACK);
		if (stage <= 40)
		{
			if (!shortcut && !inKrukRoom) route.add(tank ? MM2_TANK : MM2_AGILITY);
			route.add(MM2_KRUK);
		}
		if (stage <= 45 && !krukDisguise)
		{
			if (!has(ItemID.MM2_KRUK_REMAINS)) route.add(MM2_PAW);
			route.add(MM2_GREEGREE);
		}
		if (stage <= 50) route.add(MM2_AWOW_KRUK);
		route.add(MM2_GARKOR_KRUK);
	}

	boolean insideFor(Stop stop)
	{
		return atoll(stop) && (MonkeyRoute.onApeAtoll(player) || inMaze || inLab || onPlatform || MonkeyRoute.inTunnel(player))
			|| inCrashSite && (stop == MM2_CAVERN || stop == MM2_GLOUGH || stop == MM2_EXIT)
			|| stop == MM2_KOB && inside(player, 2820, 10048, 2862, 10110)
			|| player != null && player.getPlane() > 0 && stop.destination != null
				&& (inside(player, 2475, 3461, 2489, 3470) || inside(player, 2387, 3512, 2391, 3517));
	}

	static boolean atoll(Stop stop) { return ATOLL.contains(stop); }

	WorldPoint surface()
	{
		if (inMaze || inLab) return MM2_TRACK.destination;
		if (onPlatform) return MM2_PLATFORM.destination;
		if (inCrashSite) return MM2_CAVERN.destination;
		if (MonkeyRoute.inTunnel(player)) return MM2_GREEGREE.destination;
		if (inside(player, 2820, 10048, 2862, 10110)) return MM2_KOB.destination;
		return player;
	}
	static boolean localAtoll(WorldPoint point)
	{
		return MonkeyRoute.onApeAtoll(point) || MonkeyRoute.inTunnel(point) || maze(point) || lab(point) || platform(point);
	}

	private static boolean inside(WorldPoint point, int x1, int y1, int x2, int y2)
	{
		return point != null && point.getX() >= x1 && point.getX() <= x2 && point.getY() >= y1 && point.getY() <= y2;
	}

	private static boolean maze(WorldPoint point)
	{
		return point != null && (point.getPlane() == 1 && inside(point, 2304, 9000, 2680, 9400) || tankArea(point));
	}

	private static boolean tankArea(WorldPoint point)
	{
		return inside(point, 2481, 9040, 2660, 9134) && point.getPlane() <= 1;
	}

	private static boolean lab(WorldPoint point) { return inside(point, 2199, 5446, 2220, 5493); }

	private static boolean platform(WorldPoint point)
	{
		return inside(point, 2066, 5385, 2100, 5432) && point.getPlane() > 0;
	}

	private static boolean crashSite(WorldPoint point)
	{
		return inside(point, 1979, 5560, 2047, 5622) || inside(point, 2050, 5643, 2167, 5690);
	}
}
