package com.questweaver.planner;

import com.questhelper.helpers.quests.ragandboneman.RagBoneState;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questhelper.questinfo.QuestHelperQuest.RAG_AND_BONE_MAN_I;
import static com.questhelper.questinfo.QuestHelperQuest.RAG_AND_BONE_MAN_II;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class RagBoneProgress
{
	private static final int BATCH_SIZE = 8;
	private static final WorldPoint ODD_OLD_MAN = new WorldPoint(3362, 3502, 0);
	private static final WorldPoint BOILER = new WorldPoint(3360, 3505, 0);
	private static final WorldPoint VINEGAR = new WorldPoint(3085, 3251, 0);
	private static final List<Source> SOURCES = List.of(
		new Source("RAG1_RAT", RagBoneState.GIANT_RAT_BONE, "giant rat", "South-east Varrock", 3289, 3373),
		new Source("RAG1_UNICORN", RagBoneState.UNICORN_BONE, "unicorn", "South-east Varrock", 3285, 3351),
		new Source("RAG1_BEAR", RagBoneState.BEAR_RIBS, "bear", "South-east Varrock", 3295, 3354),
		new Source("RAG1_RAM", RagBoneState.RAM_SKULL, "ram", "South Varrock", 3253, 3350),
		new Source("RAG1_GOBLIN", RagBoneState.GOBLIN_SKULL, "goblin", "Lumbridge", 3252, 3251),
		new Source("RAG1_FROG", RagBoneState.BIG_FROG_LEG, "big frog", "Lumbridge Swamp", 3216, 3182),
		new Source("RAG1_MONKEY", RagBoneState.MONKEY_PAW, "monkey", "Karamja", 2886, 3167),
		new Source("RAG1_BAT", RagBoneState.GIANT_BAT_WING, "giant bat", "Karamja Volcano Dungeon entrance", 2857, 3169),
		new Source("RAG2_BAT", RagBoneState.BAT_WING, "small bat near the limestone quarry", "Silvarea", 3367, 3486),
		new Source("RAG2_COW", RagBoneState.UNDEAD_COW_RIBS, "undead cow", "Port Phasmatys", 3617, 3526),
		new Source("RAG2_EXPERIMENT", RagBoneState.EXPERIMENT_BONE, "experiment", "Experiment cave entrance", 3578, 3528),
		new Source("RAG2_WEREWOLF", RagBoneState.WEREWOLF_BONE, "werewolf", "Canifis", 3491, 3487),
		new Source("RAG2_GHOUL", RagBoneState.GHOUL_BONE, "ghoul", "Canifis", 3434, 3461),
		new Source("RAG2_ZOMBIE", RagBoneState.ZOMBIE_BONE, "zombie", "Varrock Sewers entrance", 3237, 3458),
		new Source("RAG2_RAT", RagBoneState.RAT_BONE, "dungeon rat", "Varrock Sewers entrance", 3237, 3458),
		new Source("RAG2_GOBLIN", RagBoneState.CAVE_GOBLIN_SKULL, "cave goblin", "Lumbridge Swamp Caves entrance", 3169, 3172),
		new Source("RAG2_JACKAL", RagBoneState.JACKAL_BONE, "jackal", "Kharidian Desert", 3400, 2997),
		new Source("RAG2_SNAKE", RagBoneState.SNAKE_SPINE, "desert snake", "Kharidian Desert", 3400, 3035),
		new Source("RAG2_LIZARD", RagBoneState.DESERT_LIZARD_BONE, "massive desert lizard", "Kharidian Desert", 3439, 3036),
		new Source("RAG2_VULTURE", RagBoneState.VULTURE_WING, "vulture", "Kharidian Desert", 3348, 2875),
		new Source("RAG2_SEAGULL", RagBoneState.SEAGULL_WING, "seagull", "Port Sarim", 3033, 3235),
		new Source("RAG2_ICE", RagBoneState.ICE_GIANT_RIBS, "ice giant", "Asgarnian Ice Dungeon entrance", 3008, 3150),
		new Source("RAG2_MOGRE", RagBoneState.MOGRE_BONE, "mogre", "Mudskipper Point", 2982, 3113),
		new Source("RAG2_JOGRE", RagBoneState.JOGRE_BONE, "jogre", "Karamja", 2921, 3051),
		new Source("RAG2_MOSS", RagBoneState.MOSS_GIANT_BONE, "moss giant", "Brimhaven Dungeon entrance", 2745, 3155),
		new Source("RAG2_FIRE", RagBoneState.FIRE_GIANT_BONE, "fire giant", "Brimhaven Dungeon entrance", 2745, 3155),
		new Source("RAG2_DRAGON", RagBoneState.BABY_DRAGON_BONE, "baby blue dragon", "Taverley Dungeon entrance", 2884, 3397),
		new Source("RAG2_TROLL", RagBoneState.TROLL_BONE, "troll", "Keldagrim cave entrance", 2732, 3713),
		new Source("RAG2_RABBIT", RagBoneState.RABBIT_BONE, "rabbit", "Rellekka", 2738, 3637),
		new Source("RAG2_BASILISK", RagBoneState.BASILISK_BONE, "basilisk", "Fremennik Slayer Dungeon entrance", 2798, 3615),
		new Source("RAG2_DAGANNOTH", RagBoneState.DAGANNOTH_RIBS, "dagannoth", "Waterbirth ferry, Rellekka", 2620, 3685),
		new Source("RAG2_TERRORBIRD", RagBoneState.TERRORBIRD_WING, "terrorbird", "Tree Gnome Stronghold", 2379, 3433),
		new Source("RAG2_WOLF", RagBoneState.WOLF_BONE, "level-64 wolf", "Feldip Hills", 2591, 2966),
		new Source("RAG2_OGRE", RagBoneState.OGRE_RIBS, "ogre", "Feldip Hills", 2570, 2975),
		new Source("RAG2_ZOGRE", RagBoneState.ZOGRE_BONE, "zogre", "Jiggig", 2460, 3048));

	final boolean swampRope;
	private final IntUnaryOperator owned;
	private final long journal;
	private final int installed;
	private final int boiler;
	private final boolean second;

	RagBoneProgress(Client client, IntUnaryOperator owned, long journal, boolean second)
	{
		this.owned = owned;
		this.journal = journal;
		this.second = second;
		swampRope = client.getVarbitValue(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE) == 1;
		boiler = client.getVarbitValue(VarbitID.RAG_BOILER);
		installed = boiler >= 2 ? client.getVarbitValue(VarbitID.RAG_POTBOILER) : 0;
	}

	private static final class Source
	{
		final String checkpoint;
		final RagBoneState bone;
		final String monster;
		final String area;
		final int x;
		final int y;

		Source(String checkpoint, RagBoneState bone, String monster, String area, int x, int y)
		{
			this.checkpoint = checkpoint;
			this.bone = bone;
			this.monster = monster;
			this.area = area;
			this.x = x;
			this.y = y;
		}

		boolean second()
		{
			return checkpoint.startsWith("RAG2_");
		}

		Stop stop()
		{
			return Stop.valueOf(checkpoint);
		}
	}

	static List<Stop> definitionStops(boolean second)
	{
		var stops = new ArrayList<Stop>();
		stops.add(second ? RAG2_START : RAG1_START);
		stops.add(second ? RAG2_REVIEW : RAG1_REVIEW);
		for (Source source : SOURCES)
			if (source.second() == second) stops.add(source.stop());
		stops.addAll(second ? List.of(RAG2_VINEGAR, RAG2_MIX, RAG2_BOIL, RAG2_HAND, RAG2_REMAINING_BATCHES, RAG2_FINISH)
			: List.of(RAG1_VINEGAR, RAG1_MIX, RAG1_BOIL, RAG1_HAND, RAG1_FINISH));
		return List.copyOf(stops);
	}

	static RagBoneState sourceBone(Stop stop)
	{
		for (Source source : SOURCES)
			if (source.checkpoint.equals(stop.name())) return source.bone;
		return null;
	}

	static RagBoneState.TripWork tripWork(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.RAG1_REVIEW: case CheckpointId.RAG2_REVIEW: return RagBoneState.TripWork.REVIEW;
			case CheckpointId.RAG1_VINEGAR: case CheckpointId.RAG2_VINEGAR: return RagBoneState.TripWork.VINEGAR;
			case CheckpointId.RAG1_MIX: case CheckpointId.RAG2_MIX: return RagBoneState.TripWork.MIX;
			case CheckpointId.RAG1_BOIL: case CheckpointId.RAG2_BOIL: return RagBoneState.TripWork.BOIL;
			case CheckpointId.RAG1_HAND: case CheckpointId.RAG2_HAND: return RagBoneState.TripWork.HAND;
			default: return null;
		}
	}

	static boolean atHandIn(WorldPoint point)
	{
		return point != null && ODD_OLD_MAN.distanceTo(point) <= 12;
	}

	static long carriedPolished(TripSupplies.Snapshot supplies, boolean second)
	{
		long mask = 0;
		for (Source source : SOURCES)
		{
			if (source.second() == second && supplies.carried(source.bone.getBoneCleanedItem().getId()) > 0)
				mask |= 1L << source.bone.getBoilerVarbitValue();
		}
		return mask;
	}

	static CheckpointDefinitions.Definition definition(String name)
	{
		boolean second = name.startsWith("RAG2_");
		QuestHelperQuest quest = second ? RAG_AND_BONE_MAN_II : RAG_AND_BONE_MAN_I;
		for (Source source : SOURCES)
		{
			if (source.checkpoint.equals(name))
				return new CheckpointDefinitions.Definition(quest, "Collect the " + source.bone.getBoneItem().getName().toLowerCase(java.util.Locale.ROOT),
					source.area, "Defeat a " + source.monster + " and take the quest drop. Use the guide for access and exact targets.",
					new WorldPoint(source.x, source.y, 0));
		}
		switch (name.substring(5))
		{
			case "START": return new CheckpointDefinitions.Definition(quest, "Speak to the Odd Old Man", "Silvarea",
				"Ask the Odd Old Man about the bones he needs.", ODD_OLD_MAN);
			case "REVIEW": return new CheckpointDefinitions.Definition(quest, "Open the quest journal", "Quest journal",
				"Open this quest’s journal to confirm which bones the Odd Old Man has accepted.", null);
			case "VINEGAR": return new CheckpointDefinitions.Definition(quest, "Buy vinegar from Fortunato", "Draynor market",
				"Buy the outstanding jugs of vinegar at one coin each. Work in batches that fit your inventory.", VINEGAR);
			case "MIX": return new CheckpointDefinitions.Definition(quest, "Put bones in vinegar", "Supplies",
				"Use jugs on empty pots. Then use each raw quest bone on a pot of vinegar.", null);
			case "BOIL": return new CheckpointDefinitions.Definition(quest, "Polish bones on the pot-boiler", "Silvarea",
				"Add a log and a bone in vinegar, light the log, then collect the polished bone after it boils.", BOILER);
			case "HAND": return new CheckpointDefinitions.Definition(quest, "Hand in polished bones", "Silvarea",
				"Give the polished bones to the Odd Old Man, then open the journal to record which he accepted.", ODD_OLD_MAN);
			case "REMAINING_BATCHES": return new CheckpointDefinitions.Definition(quest, "Process the remaining bone batches", "Silvarea",
				"Buy any remaining vinegar, then prepare, polish and hand in the rest of the bones in batches.", BOILER);
			case "FINISH": return new CheckpointDefinitions.Definition(quest, "Finish with the Odd Old Man", "Silvarea",
				second ? "Speak to the Odd Old Man and claim your rewards." : "Finish the conversation with the Odd Old Man.", ODD_OLD_MAN);
			default: throw new IllegalArgumentException("No bone checkpoint for " + name);
		}
	}

	private boolean hasRaw(RagBoneState bone)
	{
		return owned.applyAsInt(bone.getBoneItem().getId()) > 0;
	}

	private boolean hasPot(RagBoneState bone)
	{
		return owned.applyAsInt(bone.getBoneInVinegarItem().getId()) > 0;
	}

	private boolean hasPolished(RagBoneState bone)
	{
		return owned.applyAsInt(bone.getBoneCleanedItem().getId()) > 0;
	}

	private boolean inBoiler(RagBoneState bone)
	{
		return installed == bone.getBoilerVarbitValue();
	}

	enum State { MISSING, RAW, POTTED, IN_BOILER, POLISHED, ACCEPTED }

	private State state(RagBoneState bone)
	{
		if (bone.isAccepted(journal)) return State.ACCEPTED;
		if (hasPolished(bone)) return State.POLISHED;
		if (inBoiler(bone)) return State.IN_BOILER;
		if (hasPot(bone)) return State.POTTED;
		return hasRaw(bone) ? State.RAW : State.MISSING;
	}

	List<RagBoneState> bones(State stage)
	{
		return SOURCES.stream().filter(s -> s.second() == second && state(s.bone) == stage)
			.map(s -> s.bone).limit(BATCH_SIZE).collect(java.util.stream.Collectors.toList());
	}

	int vinegarNeeded()
	{
		return Math.max(0, bones(State.RAW).size() - owned.applyAsInt(ItemID.RAG_POT_VINEGAR)
			- owned.applyAsInt(ItemID.RAG_VINEGAR));
	}

	int logsNeeded()
	{
		return Math.max(0, bones(State.POTTED).size() - (boiler == 1 ? 1 : 0));
	}

	boolean needsTinderbox()
	{
		return logsNeeded() > 0 || boiler == 1 || boiler == 2;
	}

	int boilingCost(boolean remainingBatches)
	{
		int missing = 0;
		int awaitingBoiler = 0;
		int batch = 0;
		for (Source source : SOURCES)
		{
			if (source.second() != second) continue;
			State step = state(source.bone);
			if (step == State.MISSING) missing++;
			else if (step != State.ACCEPTED) batch++;
			if (step == State.RAW || step == State.POTTED || step == State.IN_BOILER) awaitingBoiler++;
		}
		// Twenty ticks per bone excludes the player's time reloading the boiler between pots.
		if (remainingBatches) return missing * 20;
		return (awaitingBoiler + (batch < BATCH_SIZE ? missing : 0)) * 20;
	}

	List<Stop> remaining(int phase)
	{
		Stop finish = second ? RAG2_FINISH : RAG1_FINISH;
		if (phase >= (second ? 5 : 3)) return List.of(finish);

		var route = new ArrayList<Stop>();
		boolean starting = phase < (second ? 4 : 2);
		if (starting) route.add(second ? RAG2_START : RAG1_START);
		if (!starting && !RagBoneState.journalReviewed(journal, second))
			route.add(second ? RAG2_REVIEW : RAG1_REVIEW);

		var missing = new ArrayList<Stop>();
		int ready = 0;
		for (Source source : SOURCES)
		{
			if (source.second() != second) continue;
			State state = state(source.bone);
			if (state == State.MISSING) missing.add(source.stop());
			else if (state != State.ACCEPTED) ready++;
		}

		boolean processBatch = !starting && (missing.isEmpty() || ready >= BATCH_SIZE);
		if (processBatch) addPreparation(route, false);
		route.addAll(missing);
		if (!processBatch) addPreparation(route, !missing.isEmpty());
		else if (second && !missing.isEmpty()) route.add(RAG2_REMAINING_BATCHES);
		route.add(finish);
		return route;
	}

	private void addPreparation(List<Stop> route, boolean afterGathering)
	{
		boolean raw = !bones(State.RAW).isEmpty();
		boolean unpolished = !bones(State.POTTED).isEmpty() || !bones(State.IN_BOILER).isEmpty();
		if (afterGathering || raw && vinegarNeeded() > 0) route.add(second ? RAG2_VINEGAR : RAG1_VINEGAR);
		if (afterGathering || raw) route.add(second ? RAG2_MIX : RAG1_MIX);
		if (afterGathering || raw || unpolished) route.add(second ? RAG2_BOIL : RAG1_BOIL);
		if (afterGathering || raw || unpolished || !bones(State.POLISHED).isEmpty())
			route.add(second ? RAG2_HAND : RAG1_HAND);
	}
}
