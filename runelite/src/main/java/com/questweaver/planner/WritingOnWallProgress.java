package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static net.runelite.api.gameval.VarbitID.*;

final class WritingOnWallProgress
{
	private final Client client;
	private final int stage;
	private final WorldPoint player;
	final boolean inBasement, inHideout;

	WritingOnWallProgress(Client client, int stage, WorldPoint player)
	{
		this.client = client;
		this.stage = stage;
		this.player = player;
		inBasement = within(1745, 9933, 1750, 9938, 0);
		inHideout = within(1620, 9931, 1626, 9946, 0);
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0) stops.add(WOTW_START);
		if (stage <= 2) stops.add(WOTW_HUDSON);
		if (stage <= 6) addLandsEnd(stops);
		if (stage <= 8) stops.add(WOTW_LANDS_REPORT);
		if (stage <= 10) stops.add(WOTW_LANDS_BETTY);
		if (stage <= 12) stops.add(WOTW_UNCLE_HOUSE);
		if (stage <= 14) stops.add(WOTW_WINDOW);
		if (stage <= 16) stops.add(WOTW_BASEMENT);
		if (stage <= 18) addHosidius(stops);
		if (stage <= 20) stops.add(WOTW_PISC_TRAVEL);
		if (stage <= 22) stops.add(WOTW_PISC_HUDSON);
		if (stage <= 24) stops.add(WOTW_CELL);
		if (stage <= 26 && value(WOTW_PLANK_REMOVED) == 0) stops.add(WOTW_PLANK);
		if (stage <= 30) addPiscarilius(stops);
		if (stage <= 32) stops.add(WOTW_PISC_REPORT);
		if (stage <= 34)
		{
			if (stage == 34 && inPrison()) stops.add(WOTW_EXIT_CELL);
			stops.add(WOTW_SHAY_TENT);
		}
		if (stage <= 38) addShayzien(stops);
		if (stage <= 42)
		{
			if (!inHideout) stops.add(WOTW_ISLAND);
			stops.add(WOTW_HIDEOUT);
		}
		stops.add(WOTW_FINISH);
		return stops;
	}

	private void addLandsEnd(List<Stop> stops)
	{
		if (value(WOTW_LANDS_END_NOTIFY) > 0) return;
		if (value(WOTW_LANDS_END_NEWS) < 2 || value(WOTW_LANDS_END_LETTER) < 2
			|| value(WOTW_LANDS_END_WALL) < 2 || value(WOTW_LANDS_END_HANDS) == 0) stops.add(WOTW_BODY);
		if (missing(WOTW_LANDS_END_BUTCHER_QUESTIONED, WOTW_LANDS_END_KNIFE)) stops.add(WOTW_BUTCHER);
		if (value(WOTW_LANDS_END_HUGOR_ALIBI) == 0) stops.add(WOTW_HUGOR);
		if (missing(WOTW_LANDS_END_BETTY_ALIBI, WOTW_LANDS_END_HISTORY)) stops.add(WOTW_BETTY_CLUES);
	}

	private void addHosidius(List<Stop> stops)
	{
		if (value(WOTW_HOSIDIUS_NOTIFY) == 0)
		{
			if (missing(WOTW_HOSIDIUS_HEAD, WOTW_HOSIDIUS_UNFINISHED_DRINK, WOTW_HOSIDIUS_DRINK_SHELVES,
				WOTW_HOSIDIUS_UNCLE_JOB, WOTW_HOSIDIUS_UNCLE_DRINKING_HABITS)) stops.add(WOTW_BASEMENT_CLUES);
			if (value(WOTW_HOSIDIUS_CERTIFICATE) < 2) stops.add(WOTW_CERTIFICATE);
			if (value(WOTW_HOSIDIUS_HEAD) < 3) stops.add(WOTW_COMPOST);
			if (value(WOTW_HOSIDIUS_STRANGER_INFO) == 0) stops.add(WOTW_FARMER);
			if (value(WOTW_HOSIDIUS_CONFRONTATION_INFO) == 0) stops.add(WOTW_MONK);
		}
		stops.add(WOTW_HOS_REPORT);
	}

	private void addPiscarilius(List<Stop> stops)
	{
		if (stage <= 26 || inPrison()) stops.add(WOTW_ESCAPE);
		if (value(WOTW_PISCARILIUS_NOTIFY) > 0) return;
		if (missing(WOTW_PISCARILIUS_HEAD, WOTW_PISCARILIUS_TORSO, WOTW_PISCARILIUS_FEET))
			stops.add(WOTW_PISC_BODY);
		if (missing(WOTW_PISCARILIUS_BLOOD, WOTW_PISCARILIUS_DAGGER)) stops.add(WOTW_PISC_DRAWERS);
		if (missing(WOTW_PISCARILIUS_BED, WOTW_PISCARILIUS_WARDROBE)) stops.add(WOTW_PISC_UPPER);
	}

	private void addShayzien(List<Stop> stops)
	{
		if (value(WOTW_SHAYZIEN_NOTIFY) == 0)
		{
			if (missing(WOTW_SHAYZIEN_EYES, WOTW_SHAYZIEN_HANDS, WOTW_SHAYZIEN_DRINK_SHELVES)
				|| value(WOTW_SHAYZIEN_WALL) < 2) stops.add(WOTW_SHAY_BODY);
			if (value(WOTW_SHAYZIEN_WITNESS) == 0) stops.add(WOTW_KYLE);
		}
		stops.add(WOTW_SHAY_HUDSON);
	}

	private boolean inPrison()
	{
		return within(1784, 3779, 1789, 3782, 0);
	}

	private boolean within(int minX, int minY, int maxX, int maxY, int plane)
	{
		return player != null && player.getPlane() == plane && player.getX() >= minX && player.getX() <= maxX
			&& player.getY() >= minY && player.getY() <= maxY;
	}

	private int value(int varbit)
	{
		return client.getVarbitValue(varbit);
	}

	private boolean missing(int... varbits)
	{
		for (int varbit : varbits)
			if (value(varbit) == 0) return true;
		return false;
	}
}
