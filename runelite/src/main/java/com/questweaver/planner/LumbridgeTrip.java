package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.helpers.quests.clientofkourend.ClientOfKourend.Store;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.runelite.api.QuestState;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

/** Reviewed checkpoint definitions and the observations that advance them. */
public final class LumbridgeTrip
{
	static final WorldPoint NORTH_FARMS = new WorldPoint(3172, 3296, 0);
	static final WorldPoint CASTLE_BANK = new WorldPoint(3208, 3220, 0);
	static final WorldPoint CELLAR_TRAPDOOR = new WorldPoint(3209, 3216, 0);
	static final WorldPoint SPINNING_WHEEL = new WorldPoint(3209, 3212, 0);
	static final WorldPoint TOWER = new WorldPoint(3104, 3162, 0);
	static final WorldPoint AUBURY = new WorldPoint(3253, 3401, 0);
	static final WorldPoint DRAYNOR_MANOR = new WorldPoint(3117, 3353, 0);

	static final WorldPoint WILDERNESS_MAGE = new WorldPoint(3102, 3557, 0);
	static final WorldPoint VARROCK_MAGE = new WorldPoint(3259, 3383, 0);
	static final WorldPoint PERSTEN = new WorldPoint(3285, 3232, 0);
	static final WorldPoint PORT_SARIM_DOCK = new WorldPoint(3054, 3245, 0);
	static final WorldPoint PISCARILIUS_DOCK = new WorldPoint(1824, 3690, 0);
	static final WorldPoint DARK_ALTAR = new WorldPoint(1712, 3883, 0);

	public static final class Stop extends CheckpointConstants implements Comparable<Stop>
	{
		public final QuestHelperQuest quest;
		public final String title;
		public final String location;
		public final String instruction;
		final WorldPoint destination;
		private final String name;
		private final int index;

		Stop(String name, int index)
		{
			this.name = name;
			this.index = index;
			var definition = CheckpointDefinitions.forName(name);
			quest = definition.quest;
			title = definition.title;
			location = definition.location;
			instruction = definition.instruction;
			destination = definition.destination;
		}

		public String name()
		{
			return name;
		}

		public int ordinal()
		{
			return index;
		}

		public static Stop[] values()
		{
			return Catalogue.ORDERED.clone();
		}

		public static Stop valueOf(String name)
		{
			var stop = Catalogue.BY_NAME.get(java.util.Objects.requireNonNull(name));
			if (stop == null)
				throw new IllegalArgumentException("Unknown checkpoint: " + name);
			return stop;
		}

		@Override
		public int compareTo(Stop other)
		{
			return Integer.compare(index, other.index);
		}

		@Override
		public String toString()
		{
			return name;
		}

		// Lazy indexing lets a single checkpoint initialise without starting the full catalogue.
		private static class Catalogue
		{
			private static final Stop[] ORDERED = CheckpointConstants.ordered();
			private static final java.util.Map<String, Stop> BY_NAME = java.util.Arrays.stream(ORDERED)
				.collect(java.util.stream.Collectors.toUnmodifiableMap(Stop::name, stop -> stop));
		}
	}

	private LumbridgeTrip() {}

	static boolean inCastleCellar(WorldPoint point)
	{
		return point != null && point.getPlane() == 0 && point.getX() >= 3206 && point.getX() <= 3221
			&& point.getY() >= 9613 && point.getY() <= 9626;
	}

	static List<List<Stop>> chains(QuestState cook, QuestState sheep, QuestState rune, int runeProgress,
		boolean packageClaimed, boolean notesClaimed, Set<Stop> skipped)
	{
		var chains = new ArrayList<List<Stop>>();
		if (cook != QuestState.FINISHED)
		{
			addRemaining(chains, cook == QuestState.NOT_STARTED ? List.of(Stop.MEET_COOK, Stop.FINISH_COOK)
				: List.of(Stop.FINISH_COOK), skipped);
		}
		if (sheep != QuestState.FINISHED)
		{
			addRemaining(chains, List.of(Stop.HELP_FRED), skipped);
		}
		if (rune != QuestState.FINISHED)
		{
			var runeChain = List.of(Stop.MEET_DUKE, Stop.GET_PACKAGE, Stop.GET_NOTES, Stop.RETURN_NOTES);
			// The dialogue can advance the varp before the player accepts the quest item.
			int checkpoint = rune == QuestState.NOT_STARTED ? 0
				: runeProgress < 3 || runeProgress == 3 && !packageClaimed ? 1
				: runeProgress < 5 || !notesClaimed ? 2 : 3;
			addRemaining(chains, runeChain.subList(checkpoint, runeChain.size()), skipped);
		}
		return List.copyOf(chains);
	}

	static List<List<Stop>> withTreasure(List<List<Stop>> chains, QuestState state, int progress, Set<Stop> skipped)
	{
		if (state == QuestState.FINISHED)
		{
			return chains;
		}
		var updated = new ArrayList<>(chains);
		var treasure = List.of(Stop.MEET_VEOS, Stop.DIG_AT_BOB, Stop.DIG_AT_CASTLE, Stop.DIG_AT_JAIL, Stop.DIG_AT_MARKET,
			Stop.RETURN_CASKET);
		int checkpoint = state == QuestState.NOT_STARTED ? 0 : Math.max(0, Math.min(treasure.size() - 1, progress - 1));
		addRemaining(updated, treasure.subList(checkpoint, treasure.size()), skipped);
		return List.copyOf(updated);
	}

	static void addRemaining(List<List<Stop>> chains, List<Stop> chain, Set<Stop> skipped)
	{
		// A skipped prerequisite pauses that chain until live progress supersedes it or the player restores it.
		int length = 0;
		while (length < chain.size() && !skipped.contains(chain.get(length)))
		{
			length++;
		}
		if (length > 0)
		{
			chains.add(chain.subList(0, length));
		}
	}

	static int runeInput(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GET_PACKAGE: return ItemID.AIR_TALISMAN;
			case CheckpointId.GET_NOTES: return ItemID.RESEARCH_PACKAGE;
			case CheckpointId.RETURN_NOTES: return ItemID.RESEARCH_NOTES;
			default: return 0;
		}
	}

	/** Sheep Shearer stores partial hand-ins in its quest varp, starting at 1. */
	public static int remainingWool(QuestState sheep, int progress)
	{
		if (sheep == QuestState.FINISHED)
		{
			return 0;
		}
		return sheep == QuestState.NOT_STARTED ? 20 : 20 - Math.max(0, Math.min(19, progress - 1));
	}
}
