package com.questweaver.planner;

import com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials.PlanningEvidence;
import com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials.Trial;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.vars.AccountType;

import static com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials.PlanningEvidence.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class FremennikProgress
{
	static final List<Stop> TRADE = List.of(FR_THORA, FR_COCKTAIL, FR_TOKEN, FR_CONTRACT, FR_FORECAST,
		FR_FISH_MAP, FR_FISH, FR_BOWSTRING, FR_HUNT_MAP, FR_STATEMENT, FR_TRADE_BOOTS, FR_BALLAD, FR_FLOWER);
	private static final List<Integer> TRADE_ITEMS = List.of(ItemID.VIKING_PROMISSARY_NOTE2, ItemID.VIKING_LEGENDARY_COCKTAIL,
		ItemID.VIKING_CHAMPION_TOKEN, ItemID.VIKING_PROMISSARY_NOTE3, ItemID.VIKING_WEATHER_FORECAST, ItemID.VIKING_ANOTHER_MAP,
		ItemID.VIKING_UNIQUE_FISH, ItemID.VIKING_BOWSTRING, ItemID.VIKING_MAP_TO_HUNTING_GROUNDS, ItemID.VIKING_PROMISSARY_NOTE,
		ItemID.VIKING_NEW_BOOTS, ItemID.VIKING_SONG, ItemID.VIKING_RARE_FLOWER);
	static final List<Stop> TERMINALS = List.of(FR_PERFORM, FR_DRINK, FR_RETURN_TALISMAN, FR_FLOWER, FR_THORVALD, FR_SWENSEN, FR_PEER);
	final PlanningEvidence evidence;
	final boolean ultimate;
	final int stage;
	private final IntPredicate owns;
	private final boolean canCut;
	private final boolean canShape;
	private final boolean canString;

	FremennikProgress(Client client, PlanningEvidence evidence, int stage, IntPredicate owns)
	{
		this.evidence = evidence;
		this.stage = stage;
		this.owns = owns;
		ultimate = client.getAccountType() == AccountType.ULTIMATE_IRONMAN;
		canCut = client.getBoostedSkillLevel(Skill.WOODCUTTING) >= 40;
		canShape = client.getBoostedSkillLevel(Skill.FLETCHING) >= 25;
		canString = client.getBoostedSkillLevel(Skill.CRAFTING) >= 40;
	}

	boolean needsJournal()
	{
		return stage > 0 && stage < 8 && evidence.votes.size() != stage - 1;
	}

	List<List<Stop>> outstanding()
	{
		var branches = new ArrayList<List<Stop>>();
		for (Trial trial : Trial.values())
		{
			if (evidence.votes.contains(trial)) continue;
			switch (trial)
			{
				case OLAF: branches.add(olaf()); break;
				case MANNI: branches.add(manni()); break;
				case SIGLI: branches.add(sigli()); break;
				case SIGMUND: branches.add(sigmund()); break;
				case THORVALD: branches.add(List.of(FR_THORVALD)); break;
				case SWENSEN: branches.add(List.of(FR_SWENSEN)); break;
				case PEER: branches.add(List.of(FR_PEER)); break;
			}
		}
		return branches;
	}

	private List<Stop> olaf()
	{
		var stops = new ArrayList<Stop>();
		if (!evidence.flags.contains(OLAF_STARTED)) stops.add(FR_OLAF);
		if (!owns.test(ItemID.VIKING_ENCHANTED_STRUNG_LYRE))
		{
			if (!owns.test(ItemID.VIKING_STRUNG_LYRE))
			{
				boolean unstrung = owns.test(ItemID.VIKING_UNSTRUNG_LYRE);
				boolean branch = owns.test(ItemID.VIKING_MUSICAL_TREE_BRANCH);
				boolean finishedWool = owns.test(ItemID.VIKING_GOLDEN_WOOL);
				if ((unstrung || (branch || canCut) && canShape) && canString)
				{
					if (!finishedWool && !owns.test(ItemID.VIKING_GOLDEN_FLEECE))
					{
						if (!evidence.flags.contains(LALLI_SPOKEN)) stops.add(FR_LALLI);
						if (!owns.test(ItemID.VT_USELESS_ROCK) && !evidence.flags.contains(ROCK_ADDED)) stops.add(FR_ROCK);
						stops.add(FR_STEW);
					}
					if (!unstrung)
					{
						if (!branch) stops.add(FR_BRANCH);
						stops.add(FR_SHAPE);
					}
					if (!finishedWool) stops.add(FR_SPIN);
					stops.add(FR_STRING);
				}
				else stops.add(FR_LYRE_DROP);
			}
			stops.add(FR_ENCHANT);
		}
		stops.add(FR_PERFORM);
		return stops;
	}

	private List<Stop> manni()
	{
		var stops = new ArrayList<Stop>();
		boolean placed = evidence.flags.contains(OBJECT_PLACED);
		boolean replaced = evidence.flags.contains(BEER_REPLACED);
		if (!evidence.flags.contains(MANNI_STARTED) && !placed && !replaced) stops.add(FR_MANNI);
		if (!placed && !replaced && !owns.test(ItemID.VIKING_FIRECRACKER) && !owns.test(ItemID.VIKING_FIRECRACKER_LIT))
			stops.add(FR_OBJECT);
		if (!replaced && !owns.test(ItemID.VIKING_LOW_ALCAHOL_BEERKEG)) stops.add(FR_LOW_KEG);
		if (!placed && !replaced) stops.add(FR_PIPE);
		stops.add(FR_DRINK);
		return stops;
	}

	private List<Stop> sigli()
	{
		if (owns.test(ItemID.VIKING_DRAUGEN_TALISMAN)) return List.of(FR_RETURN_TALISMAN);
		return owns.test(ItemID.VIKING_DRAUGEN_TALISMAN_UNCHARGED)
			? List.of(FR_DRAUGEN, FR_RETURN_TALISMAN) : List.of(FR_SIGLI, FR_DRAUGEN, FR_RETURN_TALISMAN);
	}

	private List<Stop> sigmund()
	{
		for (int index = TRADE_ITEMS.size() - 1; index >= 0; index--)
		{
			if (owns.test(TRADE_ITEMS.get(index))) return TRADE.subList(index, TRADE.size());
		}
		var stops = new ArrayList<Stop>();
		if (!evidence.flags.contains(CASK_REQUESTED)) stops.add(FR_SIGMUND);
		stops.add(FR_NOTE);
		stops.addAll(TRADE);
		return stops;
	}

	static int exchangeItem(Stop stop)
	{
		return TRADE_ITEMS.get(TRADE.indexOf(stop));
	}

	static Trial trial(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.FR_OLAF: case CheckpointId.FR_LYRE_DROP: case CheckpointId.FR_LALLI: case CheckpointId.FR_ROCK: case CheckpointId.FR_STEW:
			case CheckpointId.FR_BRANCH: case CheckpointId.FR_SHAPE: case CheckpointId.FR_SPIN: case CheckpointId.FR_STRING: case CheckpointId.FR_ENCHANT: case CheckpointId.FR_PERFORM: return Trial.OLAF;
			case CheckpointId.FR_MANNI: case CheckpointId.FR_OBJECT: case CheckpointId.FR_LOW_KEG: case CheckpointId.FR_PIPE: case CheckpointId.FR_DRINK: return Trial.MANNI;
			case CheckpointId.FR_SIGLI: case CheckpointId.FR_DRAUGEN: case CheckpointId.FR_RETURN_TALISMAN: return Trial.SIGLI;
			case CheckpointId.FR_SIGMUND: case CheckpointId.FR_NOTE: case CheckpointId.FR_THORA: case CheckpointId.FR_COCKTAIL: case CheckpointId.FR_TOKEN: case CheckpointId.FR_CONTRACT: case CheckpointId.FR_FORECAST:
			case CheckpointId.FR_FISH_MAP: case CheckpointId.FR_FISH: case CheckpointId.FR_BOWSTRING: case CheckpointId.FR_HUNT_MAP: case CheckpointId.FR_STATEMENT: case CheckpointId.FR_TRADE_BOOTS:
			case CheckpointId.FR_BALLAD: case CheckpointId.FR_FLOWER: return Trial.SIGMUND;
			case CheckpointId.FR_THORVALD: return Trial.THORVALD;
			case CheckpointId.FR_SWENSEN: return Trial.SWENSEN;
			case CheckpointId.FR_PEER: return Trial.PEER;
			default: return null;
		}
	}

	static Stop interior(WorldPoint point)
	{
		if (point == null) return null;
		int x = point.getX(), y = point.getY();
		if (x >= 2641 && x <= 2672 && y >= 10064 && y <= 10099 && point.getPlane() == 2) return FR_THORVALD;
		if (x >= 2626 && x <= 2674 && y >= 10001 && y <= 10044) return FR_SWENSEN;
		if (x >= 2629 && x <= 2638 && y >= 3659 && y <= 3666) return FR_PEER;
		return null;
	}
}
