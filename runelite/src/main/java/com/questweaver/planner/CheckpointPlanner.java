package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import com.questweaver.planner.TripSupplies.Action;
import com.questweaver.planner.TripSupplies.Pack;
import com.questweaver.planner.TripSupplies.Snapshot;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.*;

/** Interleaves ordered checkpoint chains by estimated travel and preparation cost. */
final class CheckpointPlanner
{
	private static final int BEAM_WIDTH = 48;
	private static final int SWITCH_MARGIN = 18;
	private static final int TRAVEL_CACHE_DEPTHS = 4;
	private static final Comparator<Candidate> WORST_CANDIDATE_FIRST = Comparator
		.comparingInt((Candidate candidate) -> candidate.rank).thenComparingInt(candidate -> candidate.order).reversed();
	private static final List<WorldPoint> KOUREND_BANKS = List.of(new WorldPoint(1799, 3781, 0),
		new WorldPoint(1748, 3601, 0), new WorldPoint(1640, 3945, 0));
	private static final List<WorldPoint> MAINLAND_BANKS = List.of(CASTLE_BANK, new WorldPoint(2445, 3425, 0),
		new WorldPoint(2655, 3283, 0), new WorldPoint(2612, 3093, 0), new WorldPoint(3164, 3489, 0));
	private static final WorldPoint NARDAH_BANK = new WorldPoint(3429, 2891, 0);
	private static final List<WorldPoint> VARLAMORE_BANKS = List.of(new WorldPoint(1666, 3118, 0),
		new WorldPoint(1519, 3229, 0), new WorldPoint(1404, 3361, 0), VarlamoreTravel.TAL_TEKLAN_BANK);
	// The direct checkpoint checks in distance(), travelLeg(), bankNearRoute() and ElfTravel.best().
	// The other transport unlocks are represented by their own fields on TravelAccess.
	private static final Set<Stop> DIRECT_TRAVEL_UNLOCKS = Set.of(Stop.FISHCON_FINISH, Stop.GIANT_START, Stop.ROCK_FINISH,
		Stop.DORG_FINISH, Stop.SLICE_FINISH, Stop.ALI_FREE, Stop.ALI_FINISH, Stop.CT_FINISH, Stop.CORS_FINISH,
		Stop.MM_REWARD, Stop.REG_FINISH, Stop.DAWN_FINISH, Stop.AID_BANKER);

	@lombok.EqualsAndHashCode
	static final class TravelAccess
	{
		final boolean freeMinecart;
		final boolean spiritTrees;
		final boolean strongholdDeparture;
		final boolean varlamoreEntry;
		final boolean regionalQuetzal;
		final boolean camTorumLanding;
		final boolean poisonWasteTree;
		final boolean salvePassage;
		final boolean ectophial;
		final boolean trollheimSpell;
		final FairyTravel.Access fairies;
		final ElfTravel elves;
		final Set<Stop> completed;
		final boolean firstLeg;
		final boolean fossilIsland;
		final int lunarPassage;
		final boolean drakansMedallion;
		final boolean darkmeyerMedallion;
		final boolean castleMedallion;
		final BetweenRockProgress.FerryAccess betweenRock;
		final DesertTravel desert;
		private BalloonTravel balloons = BalloonTravel.NONE;
		private ApeAtollTravel apeAtoll = ApeAtollTravel.NONE;
		private EagleTravel eagleTravel = EagleTravel.NONE;
		private int tollCoins;

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding, false);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding,
				poisonWasteTree, false, false);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding,
				poisonWasteTree, salvePassage, ectophial, false);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding,
				poisonWasteTree, salvePassage, ectophial, trollheimSpell, FairyTravel.Access.NONE);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding,
				poisonWasteTree, salvePassage, ectophial, trollheimSpell, fairies, ElfTravel.NONE, Set.of(), false);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies,
			ElfTravel elves, Set<Stop> completed, boolean firstLeg)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding,
				poisonWasteTree, salvePassage, ectophial, trollheimSpell, fairies, elves, completed, firstLeg, false);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies,
			ElfTravel elves, Set<Stop> completed, boolean firstLeg, boolean fossilIsland)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding, poisonWasteTree,
				salvePassage, ectophial, trollheimSpell, fairies, elves, completed, firstLeg, fossilIsland, 0);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies,
			ElfTravel elves, Set<Stop> completed, boolean firstLeg, boolean fossilIsland, int lunarPassage)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding, poisonWasteTree,
				salvePassage, ectophial, trollheimSpell, fairies, elves, completed, firstLeg, fossilIsland, lunarPassage, false);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies,
			ElfTravel elves, Set<Stop> completed, boolean firstLeg, boolean fossilIsland, int lunarPassage, boolean drakansMedallion)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding, poisonWasteTree,
				salvePassage, ectophial, trollheimSpell, fairies, elves, completed, firstLeg, fossilIsland, lunarPassage, drakansMedallion, false);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies, ElfTravel elves,
			Set<Stop> completed, boolean firstLeg, boolean fossilIsland, int lunarPassage, boolean drakansMedallion, boolean darkmeyerMedallion)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding, poisonWasteTree,
				salvePassage, ectophial, trollheimSpell, fairies, elves, completed, firstLeg, fossilIsland, lunarPassage,
				drakansMedallion, darkmeyerMedallion, false);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies, ElfTravel elves,
			Set<Stop> completed, boolean firstLeg, boolean fossilIsland, int lunarPassage, boolean drakansMedallion,
			boolean darkmeyerMedallion, boolean castleMedallion)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding,
				poisonWasteTree, salvePassage, ectophial, trollheimSpell, fairies, elves, completed, firstLeg, fossilIsland,
				lunarPassage, drakansMedallion, darkmeyerMedallion, castleMedallion, null);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies, ElfTravel elves,
			Set<Stop> completed, boolean firstLeg, boolean fossilIsland, int lunarPassage, boolean drakansMedallion,
			boolean darkmeyerMedallion, boolean castleMedallion, BetweenRockProgress betweenRock)
		{
			this(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry, regionalQuetzal, camTorumLanding,
				poisonWasteTree, salvePassage, ectophial, trollheimSpell, fairies, elves, completed, firstLeg, fossilIsland,
				lunarPassage, drakansMedallion, darkmeyerMedallion, castleMedallion,
				BetweenRockProgress.ferryAccess(betweenRock), DesertTravel.NONE);
		}

		TravelAccess(boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture,
			boolean varlamoreEntry, boolean regionalQuetzal, boolean camTorumLanding, boolean poisonWasteTree,
			boolean salvePassage, boolean ectophial, boolean trollheimSpell, FairyTravel.Access fairies, ElfTravel elves,
			Set<Stop> completed, boolean firstLeg, boolean fossilIsland, int lunarPassage, boolean drakansMedallion,
			boolean darkmeyerMedallion, boolean castleMedallion, BetweenRockProgress.FerryAccess betweenRock, DesertTravel desert)
		{
			this.freeMinecart = freeMinecart;
			this.spiritTrees = spiritTrees;
			this.strongholdDeparture = strongholdDeparture;
			this.varlamoreEntry = varlamoreEntry;
			this.regionalQuetzal = regionalQuetzal;
			this.camTorumLanding = camTorumLanding;
			this.poisonWasteTree = poisonWasteTree;
			this.salvePassage = salvePassage;
			this.ectophial = ectophial;
			this.trollheimSpell = trollheimSpell;
			this.fairies = fairies;
			this.elves = elves;
			this.completed = completed;
			this.firstLeg = firstLeg;
			this.fossilIsland = fossilIsland;
			this.lunarPassage = lunarPassage;
			this.drakansMedallion = drakansMedallion;
			this.darkmeyerMedallion = drakansMedallion && darkmeyerMedallion;
			this.castleMedallion = drakansMedallion && castleMedallion;
			this.betweenRock = betweenRock == null ? BetweenRockProgress.ferryAccess(null) : betweenRock;
			this.desert = desert;
			tollCoins = firstLeg ? desert.coins : 0;
		}

		TravelAccess reserveCheckpointCoins(int committedCoins)
		{
			int available = Math.max(0, tollCoins - committedCoins);
			if (available == tollCoins) return this;
			var reserved = new TravelAccess(freeMinecart, spiritTrees, strongholdDeparture, varlamoreEntry,
				regionalQuetzal, camTorumLanding, poisonWasteTree, salvePassage, ectophial, trollheimSpell, fairies, elves,
				completed, firstLeg, fossilIsland, lunarPassage, drakansMedallion, darkmeyerMedallion, castleMedallion, betweenRock, desert);
			reserved.tollCoins = available;
			reserved.balloons = balloons;
			reserved.apeAtoll = apeAtoll;
			reserved.eagleTravel = eagleTravel;
			return reserved;
		}

		TravelAccess withBalloons(BalloonTravel access)
		{
			balloons = access;
			return this;
		}

		TravelAccess withApeAtoll(ApeAtollTravel travel)
		{
			apeAtoll = travel;
			return this;
		}

		TravelAccess withEagles(EagleTravel travel)
		{
			eagleTravel = travel;
			return this;
		}
	}

	private CheckpointPlanner() {}

	static final class Route
	{
		final List<Stop> stops;
		final CheckpointSet visited;
		private final int[] chainHeads;
		final WorldPoint position;
		final int travel;
		final int preparation;
		final int bankVisits;

		Route(List<Stop> stops, CheckpointSet visited, int[] chainHeads, WorldPoint position,
			int travel, int preparation, int bankVisits)
		{
			this.stops = stops;
			this.visited = visited;
			this.chainHeads = chainHeads;
			this.position = position;
			this.travel = travel;
			this.preparation = preparation;
			this.bankVisits = bankVisits;
		}

		int cost()
		{
			return travel + preparation;
		}
	}

	/** Immutable membership index for the catalogue's generated checkpoint ordinals. */
	static final class CheckpointSet extends AbstractSet<Stop>
	{
		private static final Stop[] CATALOGUE = Stop.values();
		private static final CheckpointSet EMPTY = new CheckpointSet(new BitSet(), 0, 0);

		private final BitSet bits;
		private final int count;
		private final int hash;

		private CheckpointSet(BitSet bits, int count, int hash)
		{
			this.bits = bits;
			this.count = count;
			this.hash = hash;
		}

		CheckpointSet addCheckpoint(Stop stop)
		{
			if (bits.get(stop.ordinal())) return this;
			var updated = (BitSet) bits.clone();
			updated.set(stop.ordinal());
			return new CheckpointSet(updated, count + 1, hash + stop.hashCode());
		}

		@Override
		public int size()
		{
			return count;
		}

		@Override
		public boolean contains(Object candidate)
		{
			return candidate instanceof Stop && bits.get(((Stop) candidate).ordinal());
		}

		@Override
		public Iterator<Stop> iterator()
		{
			var ordinals = bits.stream().iterator();
			return new Iterator<Stop>()
			{
				@Override
				public boolean hasNext()
				{
					return ordinals.hasNext();
				}

				@Override
				public Stop next()
				{
					return CATALOGUE[ordinals.nextInt()];
				}
			};
		}

		@Override
		public boolean equals(Object other)
		{
			return other instanceof CheckpointSet ? bits.equals(((CheckpointSet) other).bits) : super.equals(other);
		}

		@Override
		public int hashCode()
		{
			return hash;
		}
	}

	static Route plan(List<List<Stop>> chains, WorldPoint player, Snapshot items, int wool, int delivered,
		boolean needTalisman, boolean needNotes, Stop previous)
	{
		return plan(chains, player, items, wool, delivered, needTalisman, needNotes, previous, null, null, null, Map.of());
	}

	static Route plan(List<List<Stop>> chains, WorldPoint player, Snapshot items, int wool, int delivered,
		boolean needTalisman, boolean needNotes, Stop previous, RunecraftRoute runecraft, KourendRoute kourend,
		HouseRoute houses, Map<Stop, Set<Stop>> requirements)
	{
		return plan(chains, player, items, wool, delivered, needTalisman, needNotes, previous, runecraft, kourend,
			houses, null, requirements);
	}

	static Route plan(List<List<Stop>> chains, WorldPoint player, Snapshot items, int wool, int delivered,
		boolean needTalisman, boolean needNotes, Stop previous, RunecraftRoute runecraft, KourendRoute kourend,
		HouseRoute houses, KingdomRoute kingdom, Map<Stop, Set<Stop>> requirements)
	{
		return plan(chains, player, items, wool, delivered, needTalisman, needNotes, previous, runecraft, kourend,
			houses, kingdom, null, requirements);
	}

	static Route plan(List<List<Stop>> chains, WorldPoint player, Snapshot items, int wool, int delivered,
		boolean needTalisman, boolean needNotes, Stop previous, RunecraftRoute runecraft, KourendRoute kourend,
		HouseRoute houses, KingdomRoute kingdom, GnomeRoute gnome, Map<Stop, Set<Stop>> requirements)
	{
		return plan(chains, player, items, wool, delivered, needTalisman, needNotes, previous, runecraft, kourend,
			houses, kingdom, gnome, null, requirements);
	}

	static Route plan(List<List<Stop>> chains, WorldPoint player, Snapshot items, int wool, int delivered,
		boolean needTalisman, boolean needNotes, Stop previous, RunecraftRoute runecraft, KourendRoute kourend,
		HouseRoute houses, KingdomRoute kingdom, GnomeRoute gnome, RegionalRoute regional, Map<Stop, Set<Stop>> requirements)
	{
		return solve(prepare(chains, player, items, wool, delivered, needTalisman, needNotes,
			runecraft, kourend, houses, kingdom, gnome, regional, requirements), previous);
	}

	static SearchInput prepare(List<List<Stop>> chains, WorldPoint player, Snapshot items, int wool, int delivered,
		boolean needTalisman, boolean needNotes, RunecraftRoute runecraft, KourendRoute kourend,
		HouseRoute houses, KingdomRoute kingdom, GnomeRoute gnome, RegionalRoute regional, Map<Stop, Set<Stop>> requirements)
	{
		var visits = new HashMap<Stop, Visit>();
		for (var chain : chains)
		{
			for (int index = 0; index < chain.size(); index++)
			{
				Stop stop = chain.get(index);
				boolean observed = index == 0;
				int runeInput = observed ? requiredRuneItem(stop, needTalisman, needNotes) : 0;
				Pack pack = stop.quest == QuestHelperQuest.X_MARKS_THE_SPOT && !observed ? null
					: makePack(stop, items, wool, delivered, runeInput);
				if (RunecraftRoute.isRunecraftContinuation(stop))
				{
					pack = items != null && observed && runecraft != null ? TripSupplies.runecraftPack(items, stop, runecraft.progress(stop)) : null;
				}
				if (KourendRoute.supports(stop))
				{
					pack = items != null && observed && kourend != null
						? TripSupplies.kourendPack(items, stop, kourend.progress, KourendRoute.inKourend(player)) : null;
				}
				if (HouseRoute.supports(stop))
				{
					pack = items != null && observed && houses != null ? TripSupplies.housePack(items, stop, houses) : null;
				}
				if (KingdomRoute.supports(stop))
				{
					pack = items != null && observed && kingdom != null ? TripSupplies.kingdomPack(items, stop, kingdom) : null;
				}
				if (GnomeRoute.supports(stop))
				{
					pack = items != null && observed && gnome != null ? TripSupplies.gnomePack(items, stop, gnome) : null;
				}
				if (RegionalRoute.supports(stop))
				{
					pack = items != null && observed && regional != null ? TripSupplies.regionalPack(items, stop, regional) : null;
				}
				visits.put(stop, visit(stop, pack, runeInput, items, observed ? runecraft : null, regional, player, observed));
			}
		}

		WorldPoint start = ForgettableProgress.inTunnels(player) ? ForgettableProgress.SECRET_CART
			: regional != null && regional.eaglesPeak != null && regional.eaglesPeak.chamber != EaglesPeakProgress.Chamber.OUTSIDE
				? EaglesPeakProgress.ENTRANCE
			: regional != null && regional.firstLight != null && regional.firstLight.inBurrow ? AtFirstLightProgress.BURROW_ENTRANCE
			: regional != null && regional.elementalWorkshop != null && regional.elementalWorkshop.downstairs()
				? ElementalWorkshopProgress.ENTRANCE
			: regional != null && regional.ardougneQuests != null && regional.ardougneQuests.surface() != player
				? regional.ardougneQuests.surface()
			: regional != null && regional.witchaven != null && WitchavenProgress.surface(player) != player
				? WitchavenProgress.surface(player)
			: regional != null && regional.conch != null && ConchProgress.surface(player) != player
				? ConchProgress.surface(player)
			: regional != null && regional.hauntedMine != null && HauntedMineProgress.inside(player)
				? HauntedMineProgress.surface(player)
			: regional != null && regional.ruff != null && regional.ruff.inFight ? Stop.RUFF_CHALLENGE.destination
			: regional != null && regional.monkeyTwo != null && regional.monkeyTwo.surface() != player
				? regional.monkeyTwo.surface()
			: regional != null && regional.curseArrav != null && regional.curseArrav.inTomb ? CurseArravProgress.MASTABA
			: regional != null && regional.curseArrav != null && (regional.curseArrav.inTunnels || regional.curseArrav.inFort)
				? CurseArravProgress.TROLLHEIM
			: regional != null && regional.curseArrav != null && regional.curseArrav.inBase ? CurseArravProgress.BASE
			: DefenderProgress.inBase(player) ? DefenderProgress.TRAPDOOR
			: DefenderProgress.inForge(player) ? DefenderProgress.CAMDOZAAL_ENTRANCE
			: DefenderProgress.inInvasion(player) ? DefenderProgress.LIBRARY
			: regional != null && regional.whatLies != null && (regional.whatLies.inMaze || regional.whatLies.inRift)
				? regional.whatLies.access.destination
			: regional != null && regional.belowIce != null && regional.belowIce.chamber ? BelowIceProgress.ENTRANCE
			: GoblinTempleProgress.inCaveOrTemple(player) ? GoblinTempleProgress.CAVE_ENTRANCE
			: GoblinTempleProgress.inSouthDungeon(player) || GoblinTempleProgress.inYubiusk(player) ? GoblinTempleProgress.SOUTH_STAIRS
			: DorgeshTransit.inStation(player) ? DorgeshTransit.CITY_STATION
			: SliceProgress.inBase(player) ? SliceProgress.SWAMP_ENTRANCE
			: SliceProgress.insideVillageScene(player) ? SliceProgress.GOBLIN_VILLAGE
			: BetweenRockProgress.dwarvenMine(player) ? BetweenRockProgress.DWARVEN_MINE
			: regional != null && regional.feastRescue != null && FeastRescueProgress.surface(player) != player ? player
			: regional != null && regional.zogre != null && ZogreProgress.surface(player) != player ? player
			: DorgeshTransit.inApproach(player) || DwarvenProgress.inTunnel(player)
				|| GiantDwarfProgress.inCity(player) || GiantDwarfProgress.inCaves(player)
				|| BetweenRockProgress.acrossFerry(player) ? player
			: surface(TheatreProgress.surface(BloodMoonProgress.surface(
			SinsProgress.surface(HallowvaleProgress.surface(MyrequeProgress.surface(DwarvenProgress.cannonSurface(player)))))));
		Stop runecraftInterior = runecraft == null ? null : runecraft.interiorStop(player);
		Stop houseInterior = runecraftInterior != null || houses == null ? runecraftInterior : houses.interiorStop(player, chains);
		Stop kingdomInterior = houseInterior != null || kingdom == null ? houseInterior : kingdom.interiorStop(player, chains);
		Stop gnomeInterior = kingdomInterior != null || gnome == null ? kingdomInterior : gnome.interiorStop(chains);
		Stop interior = gnomeInterior != null || regional == null ? gnomeInterior : regional.interiorStop(chains);
		boolean lockInterior = interior != null && requirements.getOrDefault(interior, Set.of()).isEmpty()
			&& chains.stream().anyMatch(chain -> chain.get(0) == interior);
		var passive = new HashSet<Stop>();
		boolean hasReadyAction = false;
		if (regional != null)
		{
			for (var chain : chains)
			{
				Stop head = chain.get(0);
				if (regional.passiveWait(head)) passive.add(head);
				else if (requirements.getOrDefault(head, Set.of()).isEmpty()) hasReadyAction = true;
			}
		}
		var routes = new ArrayList<List<Stop>>(chains.size());
		chains.forEach(chain -> routes.add(List.copyOf(chain)));
		var prerequisites = new HashMap<Stop, Set<Stop>>();
		requirements.forEach((stop, required) -> prerequisites.put(stop, Set.copyOf(required)));
		return new SearchInput(start, List.copyOf(routes), Map.copyOf(visits), Map.copyOf(prerequisites),
			lockInterior ? interior : null, hasReadyAction ? Set.copyOf(passive) : Set.of(),
			items != null && items.bankLive, observeTravel(houses, gnome, regional, false));
	}

	/** Inputs to route search after reading the current game state on the client thread. */
	@lombok.Value
	static class SearchInput
	{
		WorldPoint start;
		List<List<Stop>> chains;
		Map<Stop, Visit> visits;
		Map<Stop, Set<Stop>> requirements;
		Stop interior;
		Set<Stop> passive;
		boolean bankOpen;
		TravelObservation travel;

		boolean canReuseAt(SearchInput current, int walkingMargin)
		{
			// Walking a few tiles changes the estimate, while plane, access and packing changes can invalidate a route.
			boolean nearby = Objects.equals(start, current.start) || start != null && current.start != null
				&& start.getPlane() == current.start.getPlane() && start.distanceTo2D(current.start) <= walkingMargin;
			return nearby && bankOpen == current.bankOpen && travel.equals(current.travel)
				&& hasSameCheckpoints(current) && visits.equals(current.visits);
		}

		/** A route remains valid, though perhaps no longer the shortest, while the same checkpoints are ready. */
		boolean hasSameCheckpoints(SearchInput current)
		{
			return interior == current.interior && passive.equals(current.passive)
				&& requirements.equals(current.requirements) && chains.equals(current.chains);
		}

		boolean hasReadyQuest(QuestHelperQuest quest)
		{
			return readyHeads(chains, Set.of(), new int[chains.size()], requirements, interior, passive).stream()
				.anyMatch(stop -> stop.quest == quest);
		}
	}

	static TravelObservation observeTravel(HouseRoute houses, GnomeRoute gnome, RegionalRoute regional, boolean instanced)
	{
		boolean tower = houses != null && houses.towerComplete;
		boolean village = gnome != null && gnome.village == net.runelite.api.QuestState.FINISHED;
		boolean grand = gnome != null && gnome.grand == net.runelite.api.QuestState.FINISHED;
		if (regional == null)
		{
			return new TravelObservation(new TravelAccess(tower, village, grand, false, false, false),
				FairyTravel.Observation.NONE, false, false);
		}
		var fairies = regional.observeFairyTravel();
		boolean darkmeyer = regional.finished(QuestHelperQuest.SINS_OF_THE_FATHER);
		boolean castle = regional.bloodMoon != null && regional.bloodMoon.castleTeleportUnlocked;
		var checkpoints = new HashSet<Stop>();
		if (regional.finished(QuestHelperQuest.THE_FINAL_DAWN)) checkpoints.add(Stop.DAWN_FINISH);
		if (regional.myreque != null && (regional.myreque.burghBankOpen || regional.finished(QuestHelperQuest.IN_AID_OF_THE_MYREQUE)))
			checkpoints.add(Stop.AID_BANKER);
		Set<Stop> unlocked = Set.copyOf(transportUnlocks(checkpoints, regional.finished(QuestHelperQuest.FISHING_CONTEST),
			regional.giantDwarf != null && regional.giantDwarf.started, regional.finished(QuestHelperQuest.BETWEEN_A_ROCK),
			regional.finished(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN), regional.finished(QuestHelperQuest.ANOTHER_SLICE_OF_HAM),
			regional.hasFreeAlKharidGate(), regional.finished(QuestHelperQuest.CONTACT), regional.finished(QuestHelperQuest.THE_CORSAIR_CURSE)));
		var observed = new TravelAccess(tower, village, grand, regional.finished(QuestHelperQuest.CHILDREN_OF_THE_SUN),
			regional.finished(QuestHelperQuest.TWILIGHTS_PROMISE), regional.camTorumLanding, regional.poisonWasteTree,
			regional.hasSalvePassage(), regional.hasChargedEctophial(), regional.canCastTrollheim(), fairies.project(Set.of()),
			regional.elves, unlocked, true, regional.finished(QuestHelperQuest.BONE_VOYAGE), regional.lunarPassage(),
			!instanced && regional.hasDrakansMedallion(), darkmeyer, castle,
			BetweenRockProgress.ferryAccess(regional.betweenRock), regional.desert)
			.withBalloons(regional.balloons).withApeAtoll(regional.apeAtollTravel).withEagles(regional.eagleTravel);
		return new TravelObservation(observed, fairies, darkmeyer, castle);
	}

	@lombok.Value
	static class TravelObservation
	{
		TravelAccess observed;
		FairyTravel.Observation fairies;
		boolean darkmeyer;
		boolean castle;

		TravelAccess project(Set<Stop> visited, boolean firstLeg)
		{
			Set<Stop> completed = new HashSet<>();
			for (Stop unlock : DIRECT_TRAVEL_UNLOCKS)
			{
				if (observed.completed.contains(unlock) || visited.contains(unlock)) completed.add(unlock);
			}
			return new TravelAccess(observed.freeMinecart || visited.contains(Stop.TOWER_REPORT),
				observed.spiritTrees || visited.contains(Stop.TREE_REWARD),
				observed.strongholdDeparture || visited.contains(Stop.GRAND_STONE),
				observed.varlamoreEntry || visited.contains(Stop.SUN_FINISH),
				observed.regionalQuetzal || visited.contains(Stop.PROM_FINISH), observed.camTorumLanding,
				observed.poisonWasteTree || visited.contains(Stop.PATH_CHIME),
				observed.salvePassage || visited.contains(Stop.PIP_BLESS), observed.ectophial || visited.contains(Stop.AHOY_FINISH),
				firstLeg && observed.trollheimSpell, fairies.project(visited), observed.elves, completed, firstLeg,
				observed.fossilIsland || visited.contains(Stop.BV_FINISH),
				visited.contains(Stop.LD_SAIL) ? 125 : visited.contains(Stop.LD_BOARD) ? 20 : observed.lunarPassage,
				observed.drakansMedallion || visited.contains(Stop.HOPE_FINISH), darkmeyer || visited.contains(Stop.SIN_FINISH),
				castle || visited.contains(Stop.BLOOD_CASTLE_SHRINE), observed.betweenRock,
				observed.desert.withUzer(visited.contains(Stop.GLM_FINISH)))
				.withBalloons(observed.balloons).withApeAtoll(observed.apeAtoll).withEagles(observed.eagleTravel);
		}
	}

	static Route solve(SearchInput input, Stop previous)
	{
		return solve(input, previous, () -> false);
	}

	static Route solve(SearchInput input, Stop previous, BooleanSupplier cancelled)
	{
		if (cancelled.getAsBoolean()) throw new CancellationException();
		var chainsByCheckpoint = new HashMap<Stop, List<Integer>>();
		for (int index = 0; index < input.chains.size(); index++)
		{
			for (Stop stop : input.chains.get(index))
				chainsByCheckpoint.computeIfAbsent(stop, missing -> new ArrayList<>()).add(index);
		}
		var candidates = List.of(new Route(List.of(), CheckpointSet.EMPTY, new int[input.chains.size()], input.start, 0, 0, 0));
		var travelByAccess = new HashMap<TravelAccess, SearchTravel>();
		int count = input.visits.size();
		for (int depth = 0; depth < count; depth++)
		{
			if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) throw new CancellationException();
			var expanded = new PriorityQueue<Candidate>(BEAM_WIDTH, WORST_CANDIDATE_FIRST);
			var retainedStates = new HashMap<SearchState, Candidate>();
			int order = 0;
			// Nearby depths often revisit the same pairs with identical transport access.
			// Clear older estimates to bound growth during a long search.
			if (depth % TRAVEL_CACHE_DEPTHS == 0) travelByAccess.clear();
			var headsByHistory = new HashMap<Set<Stop>, List<Stop>>();
			boolean firstLeg = depth == 0;
			for (Route route : candidates)
			{
				var travel = travelByAccess.computeIfAbsent(input.travel.project(route.visited, firstLeg), SearchTravel::new);

				var heads = headsByHistory.computeIfAbsent(route.visited, visited -> readyHeads(input.chains, visited,
					route.chainHeads, input.requirements, firstLeg ? input.interior : null, firstLeg ? input.passive : Set.of()));
				for (Stop stop : heads)
				{
					Candidate candidate = score(route, stop, input.visits.get(stop),
						input.bankOpen && firstLeg ? input.start : null, travel, previous, order++);
					if (expanded.size() == BEAM_WIDTH && candidate.rank >= expanded.element().rank) continue;

					// The same visited checkpoints and arrival tile have the same available successors.
					// Rank already includes the fixed cost of switching away from the active guide.
					SearchState state = candidate.state();
					Candidate equivalent = retainedStates.get(state);
					if (equivalent != null)
					{
						if (equivalent.rank <= candidate.rank) continue;
						expanded.remove(equivalent);
					}
					else if (expanded.size() == BEAM_WIDTH)
					{
						retainedStates.remove(expanded.remove().state());
					}
					expanded.add(candidate);
					retainedStates.put(state, candidate);
				}
			}
			if (expanded.isEmpty())
			{
				break;
			}
			// Preserve encounter order among equally ranked states.
			var retained = new Route[expanded.size()];
			for (int index = retained.length - 1; index >= 0; index--)
			{
				Candidate candidate = expanded.remove();
				retained[index] = candidate.materialise(input.chains, chainsByCheckpoint.get(candidate.stop));
			}
			candidates = List.of(retained);
		}
		return candidates.get(0);
	}

	private static List<Stop> readyHeads(List<List<Stop>> chains, Set<Stop> visited, int[] chainHeads,
		Map<Stop, Set<Stop>> requirements, Stop interior, Set<Stop> suppressPassiveWait)
	{
		var ready = new ArrayList<Stop>();
		for (int index = 0; index < chainHeads.length; index++)
		{
			var chain = chains.get(index);
			int head = chainHeads[index];
			if (head == chain.size()) continue;
			Stop stop = chain.get(head);
			// A blocked head still prevents later checkpoints in the same chain from starting.
			if ((interior == null || interior == stop)
				&& !suppressPassiveWait.contains(stop)
				&& visited.containsAll(requirements.getOrDefault(stop, Set.of())))
			{
				ready.add(stop);
			}
		}
		return ready;
	}

	private static final class Candidate
	{
		private final Route parent;
		private final Stop stop;
		private final WorldPoint position;
		private final int travel;
		private final int preparation;
		private final int bankVisits;
		private final int rank;
		private final int order;
		private SearchState state;

		Candidate(Route parent, Stop stop, WorldPoint position, int travel, int preparation, int bankVisits, Stop previous, int order)
		{
			this.parent = parent;
			this.stop = stop;
			this.position = position;
			this.travel = travel;
			this.preparation = preparation;
			this.bankVisits = bankVisits;
			this.order = order;
			// Keep following the current guide through small changes in location or estimates.
			Stop first = parent.stops.isEmpty() ? stop : parent.stops.get(0);
			this.rank = travel + preparation + (previous != null && first != previous ? SWITCH_MARGIN : 0);
		}

		SearchState state()
		{
			if (state == null) state = new SearchState(parent.visited.addCheckpoint(stop), position);
			return state;
		}

		Route materialise(List<List<Stop>> chains, List<Integer> affectedChains)
		{
			var stops = new ArrayList<Stop>(parent.stops.size() + 1);
			stops.addAll(parent.stops);
			stops.add(stop);
			var visited = state().visited;
			var chainHeads = parent.chainHeads.clone();
			for (int index : affectedChains)
			{
				var chain = chains.get(index);
				int head = chainHeads[index];
				// Shared checkpoints can already be complete when another chain reaches them.
				while (head < chain.size() && visited.contains(chain.get(head))) head++;
				chainHeads[index] = head;
			}
			return new Route(Collections.unmodifiableList(stops), visited, chainHeads, position, travel, preparation, bankVisits);
		}
	}

	@lombok.Value
	private static class SearchState
	{
		CheckpointSet visited;
		WorldPoint position;
	}

	private static final class SearchTravel
	{
		private final TravelAccess access;
		private final Map<WorldPoint, Map<WorldPoint, Integer>> distances = new HashMap<>();

		SearchTravel(TravelAccess access)
		{
			this.access = access;
		}

		SearchTravel reserveCheckpointCoins(int coins)
		{
			TravelAccess reserved = access.reserveCheckpointCoins(coins);
			// A checkpoint's reserved coins can change which toll routes are feasible.
			return reserved == access ? this : new SearchTravel(reserved);
		}

		int distance(WorldPoint from, WorldPoint to)
		{
			return distances.computeIfAbsent(from, start -> new HashMap<>())
				.computeIfAbsent(to, end -> CheckpointPlanner.distance(from, end, access));
		}
	}

	static int requiredRuneItem(Stop stop, boolean needTalisman, boolean needNotes)
	{
		return (stop == Stop.GET_PACKAGE && !needTalisman) || (stop == Stop.RETURN_NOTES && !needNotes)
			? 0 : runeInput(stop);
	}

	static Pack makePack(Stop stop, Snapshot items, int wool, int delivered, int runeInput)
	{
		if (items == null)
		{
			return null;
		}
		if (stop.quest == QuestHelperQuest.RUNE_MYSTERIES)
		{
			return TripSupplies.runePack(items, stop, runeInput);
		}
		if (stop.quest == QuestHelperQuest.X_MARKS_THE_SPOT)
		{
			return TripSupplies.treasurePack(items, stop, false);
		}
		return TripSupplies.pack(items, stop == Stop.HELP_FRED ? wool : 0,
			stop == Stop.FINISH_COOK, delivered);
	}

	private static Visit visit(Stop stop, Pack pack, int runeInput, Snapshot items, RunecraftRoute runecraft, RegionalRoute regional,
		WorldPoint player, boolean observed)
	{
		var approach = new ArrayList<WorldPoint>();
		int preparation = 0;
		if (stop == Stop.MIZGOG_BEADS) preparation += EarlyQuestProgress.beadPreparation(pack);
		if (stop == Stop.BIM_ATLAS) preparation += 120;
		if (stop == Stop.FX_BARDUR) preparation += 300;
		if (stop == Stop.FX_SHIELD) preparation += 960;
		if (stop == Stop.FX_PUZZLE || stop == Stop.FX_TYPHOR || stop == Stop.FX_JORM) preparation += 150;
		if (stop == Stop.OL_KEY || stop == Stop.OL_COAST_KEY || stop == Stop.OL_REPAIR_W || stop == Stop.OL_REPAIR_E) preparation += 30;
		if (stop == Stop.OL_BOSS) preparation += 80;
		if (stop == Stop.CT_LADDER || stop == Stop.CT_BOSS_LADDER || stop == Stop.CT_MAZE_UP
			|| stop == Stop.CT_FIRST_MAZE_UP || stop == Stop.CT_RESUPPLY) preparation += 70;
		if (stop == Stop.CT_SCARAB) preparation += 220;
		if (stop == Stop.ELID_WHITE || stop == Stop.ELID_GREY || stop == Stop.ELID_BLACK) preparation += 90;
		if (stop == Stop.EJ_FLIGHT || stop == Stop.EJ_GRAND_TREE) preparation += 90;
		if (stop == Stop.MM2_AGILITY) preparation += 440;
		if (stop == Stop.MM2_TANK) preparation += 330;
		if (stop == Stop.MM2_KRUK || stop == Stop.MM2_KOB || stop == Stop.MM2_KEEF) preparation += 160;
		if (stop == Stop.MM2_CHARGES)
			preparation += 70 * (observed && regional != null ? regional.monkeyTwo.charges : 6);
		if (stop == Stop.MM2_LAB || stop == Stop.MM2_CAVERN || stop == Stop.MM2_GLOUGH) preparation += 260;
		if (stop == Stop.EP_WINCHES) preparation += 12 * (observed && regional != null ? regional.eaglesPeak.winches : 4);
		if (stop == Stop.EP_GOLD_PUZZLE) preparation += 150;
		if (stop == Stop.EP_TRAIN || stop == Stop.EP_FERRET || stop == Stop.AFL_TAILS) preparation += 65;
		if (stop == Stop.EW1_ORE || stop == Stop.EW2_ORE)
		{
			int count = stop == Stop.EW1_ORE ? 1 : 2;
			if (observed && regional != null && regional.elementalWorkshop != null)
			{
				var progress = regional.elementalWorkshop;
				count = Math.max(0, (stop == Stop.EW1_ORE ? progress.firstTarget : progress.secondTarget)
					- progress.bars - progress.ore);
			}
			preparation += 38 * count;
		}
		if (stop == Stop.EW2_PIPES || stop == Stop.EW2_QUENCH) preparation += 65;
		if (stop == Stop.EW2_HEAT || stop == Stop.EW2_COGS) preparation += 35;
		// Underground travel is scored separately from the surface approach. These allowances are in walking tiles.
		if (stop == Stop.CW_RED) preparation += 80;
		if (stop == Stop.CW_BLACK) preparation += 100;
		if (stop == Stop.CW_WHITE) preparation += 120;
		if (stop == Stop.CW_BLUE) preparation += 115;
		if (stop == Stop.MONK_BLANKET) preparation += 40;
		if (stop == Stop.HMI_SOUTH || stop == Stop.HMI_NORTH) preparation += 70;
		if (stop == Stop.HMI_CART_SEND) preparation += 35 + (observed && regional != null ? regional.hauntedMine.leversRemaining : 8) * 12;
		if (stop == Stop.HMI_DAYTH) preparation += 145;
		if (stop == Stop.MOR_SHADES) preparation += 45 * (observed && regional != null ? MorttonProgress.shadesLeft(regional.mortton.stage) : 5);
		if (stop == Stop.MOR_REPAIR) preparation += (observed && regional != null ? Math.max(0, 100 - regional.mortton.repair) : 100) * 4;
		if (stop == Stop.MOR_SANCTITY) preparation += (observed && regional != null
			? Math.max(0, MorttonProgress.OIL_SANCTITY - regional.mortton.sanctity) : MorttonProgress.OIL_SANCTITY) * 6;
		if (stop == Stop.SHF_LEECH || stop == Stop.SHF_FINISH) preparation += 55;
		if (stop == Stop.WT_TOBAN_ENTER || stop == Stop.WT_GREW || stop == Stop.WT_GREW_RETURN) preparation += 45;
		if (stop == Stop.WT_TOOTH) preparation += 80;
		if (stop == Stop.WT_CAVES) preparation += 220;
		if (stop == Stop.WT_SCOUT || stop == Stop.WT_MAD) preparation += 70;
		if (stop == Stop.WT_SHAMANS) preparation += 20 * (observed && regional != null ? regional.watchtower.missingShamans : 6);
		if (stop == Stop.BCS_GUARD || stop == Stop.BCS_MAGES) preparation += 140;
		if (stop == Stop.BCS_CHAMPION || stop == Stop.BCS_AKH) preparation += 330;
		if (stop == Stop.BCS_CHEMISTRY || stop == Stop.BCS_RIDDLE) preparation += 55;
		if (stop == Stop.GY_SAIL) preparation += 180;
		if (GraveyardProgress.ECHOES.contains(stop) || stop == Stop.GY_MINIONS) preparation += 75;
		if (stop == Stop.GY_BOSS) preparation += 270;
		if (stop == Stop.BIM_GUARDIAN) preparation += 40;
		if (stop == Stop.WLB_RIFT) preparation += 240;
		if (stop == Stop.WLB_TUNNEL || stop == Stop.WLB_RUINS || stop == Stop.WLB_MAZE) preparation += 100;
		if (stop == Stop.WLB_ABYSS || stop == Stop.WLB_OUTLAWS) preparation += 75;
		if (stop == Stop.DOV_MIST_ONE || stop == Stop.DOV_MIST_TWO)
			preparation += (DefenderProgress.BOTTLES_PER_GATE - (observed && regional != null ? regional.defender.full : 0)) * 35;
		if (stop == Stop.DOV_MINE) preparation += 45;
		if (stop == Stop.DOV_CORE) preparation += 150;
		if (stop == Stop.COA_GOLEM || stop == Stop.COA_TILES || stop == Stop.COA_DECODER) preparation += 85;
		if (stop == Stop.COA_FIGHT) preparation += 220;
		if (stop == Stop.FA_OGRE || stop == Stop.FA_SCORPION) preparation += 55;
		if (stop == Stop.FA_BOUNCER) preparation += 125;
		if (stop == Stop.GSH_BOUNCER) preparation += 200;
		if (stop == Stop.GSH_CRACK) preparation += 35;
		if (stop == Stop.ARM_FAVOUR) preparation += Math.max(0, 60 - (regional == null ? 0 : regional.myArm.favour)) * 14;
		if (stop == Stop.ARM_BARNABY || stop == Stop.ARM_RETURN) preparation += 55;
		if (stop == Stop.ARM_BABY) preparation += 80;
		if (stop == Stop.ARM_GIANT) preparation += 220;
		if (stop == Stop.SWAN_AMBUSH || stop == Stop.SWAN_QUEEN) preparation += 180;
		if (stop == Stop.SWAN_FISH) preparation += 150;
		if (stop == Stop.SWAN_POTTERY || stop == Stop.SWAN_PRESS) preparation += 45;
		if (stop == Stop.COLD_COURSE) preparation += 200;
		if (stop == Stop.COLD_WAR_ROOM || stop == Stop.COLD_WATCH) preparation += 60;
		if (stop == Stop.COLD_ICELORDS) preparation += 150;
		if (stop == Stop.WEISS_CLIMB || stop == Stop.WEISS_LEDGE || stop == Stop.WEISS_SNEAK) preparation += 75;
		if (stop == Stop.WEISS_STONES) preparation += 100;
		if (stop == Stop.WEISS_DONT_KNOW || stop == Stop.WEISS_FIGHT_MOTHER) preparation += 240;
		if (stop == Stop.NORTH_EVELOT) preparation += 180;
		if (stop == Stop.NORTH_ASSASSIN) preparation += 300;
		if (stop == Stop.NORTH_CREATURE) preparation += 550;
		if (stop == Stop.NORTH_LOCK || stop == Stop.NORTH_BRAZIERS) preparation += 75;
		if (stop.quest == QuestHelperQuest.HIS_FAITHFUL_SERVANTS && stop.ordinal() >= Stop.HFS_DHAROK.ordinal()
			&& stop.ordinal() <= Stop.HFS_VERAC.ordinal()) preparation += 90;
		if (stop == Stop.HFS_TUNNEL || stop == Stop.HFS_LAST) preparation += 70;
		if (stop == Stop.GD_FIRST_TRANSLATE || stop == Stop.GD_MOLCH_TRANSLATE || stop == Stop.GD_SHRINE_TRANSLATE
			|| stop == Stop.GD_MORRA_TRANSLATE) preparation += 80;
		if (stop == Stop.HC_RAFT || stop == Stop.HC_RETURN_RAFT || stop == Stop.HC_RETURN_SCROLL_RAFT) preparation += 35;
		if (stop == Stop.HC_FIGHT) preparation += 50;
		if (stop == Stop.SAND_ENTRANA || stop == Stop.SAND_RETURN) preparation += 45;
		if (stop == Stop.WGS_DRAYNOR_LIFT || stop == Stop.WGS_SARIM_LIFT || stop == Stop.WGS_TELEORB) preparation += 15;
		if (stop == Stop.WGS_TRAP || stop == Stop.WGS_WEIGHT || stop == Stop.WGS_CHAPEL) preparation += 90;
		if (stop == Stop.WGS_ASSASSINS || stop == Stop.WGS_MERCENARIES || stop == Stop.WGS_LIBRARY) preparation += 135;
		if (stop == Stop.WGS_DISGUISES || stop == Stop.WGS_SKULL) preparation += 300;
		if (stop == Stop.WGS_SUROK || stop == Stop.WGS_DEMONS || stop == Stop.WGS_BALANCE) preparation += 420;
		if (stop == Stop.WGS_DOLMENS) preparation += 650;
		if (stop == Stop.FEUD_SAFE || stop == Stop.FEUD_DUNG || stop == Stop.TOUR_SIAD || stop == Stop.TOUR_DRIVER) preparation += 50;
		if (stop == Stop.FEUD_TOUGH_GUY || stop == Stop.FEUD_CHAMPION || stop == Stop.TOUR_CAPTAIN) preparation += 90;
		if (stop == Stop.TOUR_PRISON_WORK) preparation += 150;
		if (stop == Stop.DT1_BLOOD_SAIL || stop == Stop.DT1_BLOOD_RETURN) preparation += 45;
		if (stop == Stop.DEV_SAIL || stop == Stop.DEV_LEAVE || stop == Stop.DEV_RETURN) preparation += 45;
		if (stop == Stop.CURSE_SAIL || stop == Stop.CURSE_RETURN) preparation += 45;
		if (stop == Stop.DEV_ABYSS || stop == Stop.DEV_RIFT) preparation += 45;
		if (stop == Stop.DEV_POUCH || stop == Stop.DEV_GUARDIAN) preparation += 600;
		if (stop == Stop.DEV_REPAIR) preparation += 75;
		if (stop == Stop.DT1_SHADOW_CROSS) preparation += 180;
		if (stop == Stop.DT1_SMOKE_FIGHT || stop == Stop.DT1_BLOOD_FIGHT) preparation += 150;
		if (stop == Stop.DT1_SHADOW_FIGHT || stop == Stop.DT1_ICE_KAMIL || stop == Stop.DT1_ICE_TROLLS) preparation += 220;
		if (stop == Stop.DT1_PYRAMID_1 || stop == Stop.DT1_PYRAMID_2 || stop == Stop.DT1_PYRAMID_3) preparation += 120;
		if (stop == Stop.COA_RUBBLE_ONE || stop == Stop.COA_RUBBLE_TWO || stop == Stop.COA_RUBBLE_THREE
			|| stop == Stop.COA_RUBBLE_FOUR) preparation += 65;
		if (stop == Stop.SLICE_DIG || stop == Stop.SLICE_CLEAN || stop == Stop.SLICE_STEALTH) preparation += 45;
		if (stop == Stop.SLICE_SNIPERS || stop == Stop.SLICE_FIGHT) preparation += 80;
		if (stop == Stop.ROCK_MINE_GOLD || stop == Stop.ROCK_AVATAR) preparation += 120;
		if (stop == Stop.ROCK_CART_PAGE || stop == Stop.ROCK_SCORPION_PAGE || stop == Stop.ROCK_MINING_PAGE) preparation += 35;
		// Budget roughly ten route-cost units for each of the expected seventeen kills.
		if (stop == Stop.FR_LYRE_DROP) preparation += 170;
		if (stop == Stop.FORGET_WOLF_OUT || stop == Stop.FORGET_WOLF_BACK) preparation += 35;
		if (stop == Stop.FORGET_TRACKS_ONE || stop == Stop.FORGET_TRACKS_TWO || stop == Stop.FORGET_TRACKS_THREE) preparation += 120;
		if (stop == Stop.GIANT_START) preparation += 55;
		if (stop == Stop.GIANT_ORDERS) preparation += 250;
		if (stop == Stop.CANNON_CAVE || stop == Stop.CANNON_REPAIR) preparation += 45;
		if (stop == Stop.FISHCON_CATCH) preparation += 12;
		// The raid stages represent whole fights. Their preparation costs are estimates.
		switch (stop.ordinal())
		{
			case CheckpointId.RAG1_BOIL:
				if (regional != null && regional.ragFirst != null) preparation += regional.ragFirst.boilingCost(false);
				break;
			case CheckpointId.RAG2_BOIL: case CheckpointId.RAG2_REMAINING_BATCHES:
				if (regional != null && regional.ragSecond != null)
					preparation += regional.ragSecond.boilingCost(stop == Stop.RAG2_REMAINING_BATCHES);
				break;
			case CheckpointId.NIGHT_MAIDEN: case CheckpointId.NIGHT_BLOAT: case CheckpointId.NIGHT_NYLOCAS: case CheckpointId.NIGHT_SOTETSEG:
			case CheckpointId.NIGHT_XARPUS: case CheckpointId.NIGHT_VERZIK: preparation += 120; break;
			case CheckpointId.NIGHT_RAID_CONTINUE: case CheckpointId.NIGHT_SPECTATE: preparation += 300; break;
			case CheckpointId.BLOOD_CASTLE_GALLERY: case CheckpointId.BLOOD_CASTLE_FREE: case CheckpointId.BLOOD_CASTLE_IVAN:
			case CheckpointId.BLOOD_STOCKPILE: case CheckpointId.BLOOD_COG: preparation += 180; break;
			case CheckpointId.BLOOD_FOREST: case CheckpointId.BLOOD_FINAL_FIGHT: preparation += 300; break;
			case CheckpointId.BLOOD_DRAKAN_ONE: case CheckpointId.BLOOD_DRAKAN_TWO: case CheckpointId.BLOOD_DRAKAN_THREE:
			case CheckpointId.BLOOD_DEFEND: case CheckpointId.BLOOD_THEATRE_FIGHT: case CheckpointId.BLOOD_WYRD: preparation += 120; break;
			default: break;
		}
		boolean bank = pack != null && items.bankAccess && stop != Stop.FR_PEER && (!pack.withdrawals.isEmpty() || pack.deposit > 0);
		if (pack != null)
		{
			preparation += pack.deposit * 4;
			if (bank)
			{
				preparation += 16;
			}
			if (stop == Stop.FINISH_COOK && pack.entries.stream().anyMatch(entry -> entry.getAction() == Action.OBTAIN
				&& (entry.getItemId() == ItemID.EGG || entry.getItemId() == ItemID.POT_FLOUR
					|| entry.getItemId() == ItemID.BUCKET_MILK)))
			{
				if (pack.entries.stream().anyMatch(entry -> entry.getAction() == Action.OBTAIN
					&& (entry.getItemId() == ItemID.POT_EMPTY || entry.getItemId() == ItemID.BUCKET_EMPTY)))
				{
					approach.add(Stop.MEET_COOK.destination);
					preparation += 12;
				}
				approach.add(NORTH_FARMS);
				preparation += 20;
			}
			if (stop == Stop.HELP_FRED && pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOOL))
			{
				approach.add(stop.destination);
				approach.add(SPINNING_WHEEL);
				preparation += 24;
			}
			if (stop.quest == QuestHelperQuest.X_MARKS_THE_SPOT && pack.entries.stream().anyMatch(entry ->
				entry.getItemId() == ItemID.SPADE && entry.getAction() == Action.OBTAIN))
			{
				approach.add(DRAYNOR_MANOR);
				preparation += 10;
			}

			if (runeInput != 0 && items.carried(runeInput) == 0 && items.banked(runeInput) == 0)
			{
				approach.add(runeInput == ItemID.AIR_TALISMAN ? Stop.MEET_DUKE.destination
					: runeInput == ItemID.RESEARCH_PACKAGE ? TOWER : AUBURY);
				preparation += 10;
			}
		}
		// The quest teleports have scripted arrival surfaces. Underground coordinates cannot
		// be subtracted from surface map coordinates to estimate a walk.
		WorldPoint end = stop.destination;
		if (stop == Stop.MIZGOG_BEADS && EarlyQuestProgress.buyingBeads(pack)) end = EarlyQuestProgress.BEAD_EXCHANGE;
		if (RagThirdProgress.illusionStop(stop)) end = Stop.RAG3_RETURN.destination;
		if (stop == Stop.ROY_ESCAPE) end = MiscellaniaProgress.DUNGEON_EXIT;
		if (stop == Stop.SAND_TELEPORT) end = SandProgress.BETTY;
		if (stop == Stop.SAND_ENTRANA) end = SandProgress.ENTRANA_DOCK;
		if (stop == Stop.SAND_RETURN) end = SandProgress.SARIM;
		if (stop == Stop.FA_FREE || stop == Stop.FA_REENTER) end = FightArenaProgress.ARENA;
		if (stop == Stop.FA_EXIT) end = FightArenaProgress.ENTRANCE;
		if (stop == Stop.WGS_DRAYNOR_LIFT) end = GuthixProgress.DRAYNOR;
		if (stop == Stop.WGS_SARIM_LIFT) end = GuthixProgress.SARIM;
		if (stop == Stop.WGS_TELEORB) end = Stop.WGS_CHAPEL.destination;
		if (stop == Stop.WGS_RETURN) end = GuthixProgress.FALADOR;
		if (stop == Stop.TOUR_ESCAPE) end = TouristProgress.CAMP_GATE;
		if (stop == Stop.DT1_BLOOD_SAIL) end = SandProgress.ENTRANA_DOCK;
		if (stop == Stop.DT1_BLOOD_RETURN) end = SandProgress.SARIM;
		if (stop == Stop.DEV_SAIL || stop == Stop.DEV_EXIT) end = SandProgress.ENTRANA_DOCK;
		if (stop == Stop.CURSE_SAIL) end = SandProgress.ENTRANA_DOCK;
		if (stop == Stop.CURSE_RETURN) end = SandProgress.SARIM;
		if (stop == Stop.GSH_CAVE) end = new WorldPoint(2620, 9800, 0);
		if (stop == Stop.GSH_CRACK) end = Stop.GSH_BOUNCER.destination;
		if (stop == Stop.ARM_BARNABY) end = Stop.ARM_BRIMHAVEN.destination;
		if (stop == Stop.ARM_RETURN) end = Stop.ARM_BARNABY.destination;
		if (stop == Stop.SWAN_SEEDS || stop == Stop.SWAN_REPLACE_SEEDS)
		{
			preparation += 25;
			end = Stop.SWAN_START.destination;
		}
		if (stop == Stop.COLD_TELEPORT || stop == Stop.COLD_SHOW_SUIT || stop == Stop.COLD_LARRY_ICE
			|| stop == Stop.COLD_ESCAPE)
		{
			preparation += 30;
			end = ColdWarProgress.LANDING;
		}
		if (stop == Stop.COLD_RUINS || stop == Stop.COLD_ZOO_TRAVEL)
		{
			preparation += 30;
			end = Stop.COLD_START.destination;
		}
		if (stop == Stop.WEISS_SAIL)
		{
			preparation += 45;
			end = WeissProgress.LANDING;
		}
		if (stop == Stop.WEISS_CLEAR || stop == Stop.WEISS_CAVE_RETURN) end = Stop.WEISS_DELIVERY.destination;
		if (stop == Stop.NORTH_DESCEND) end = Stop.NORTH_PRISON.destination;
		if (stop == Stop.NORTH_PRISON) end = Stop.NORTH_VAULT_HAZEEL.destination;
		if (stop == Stop.NORTH_CREVICE) end = Stop.NORTH_CREATURE.destination;
		if (stop == Stop.NORTH_TELEPORT) end = Stop.NORTH_START.destination;
		if (stop == Stop.GD_MOLCH_BOAT || stop == Stop.GD_MOLCH_OUT)
		{
			preparation += 25;
			end = stop == Stop.GD_MOLCH_BOAT ? GardenDeathProgress.ISLAND : GardenDeathProgress.MOLCH_SHORE_ESTIMATE;
		}
		if (stop == Stop.HFS_EXIT || stop == Stop.HFS_EXIT_EARLY) end = Stop.HFS_START.destination;
		if (stop == Stop.NORTH_RAFT || stop == Stop.NORTH_RAFT_RETURN)
		{
			preparation += 25;
			end = Stop.NORTH_HAZEEL.destination;
		}
		if (stop == Stop.HC_CAVE_INTRO || stop == Stop.HC_CAVE_VISIT || stop == Stop.HC_POISON_CAVE
			|| stop == Stop.HC_RETURN_CAVE || stop == Stop.HC_RETURN_RAFT) end = Stop.HC_RAFT.destination;
		if (stop == Stop.HC_RAFT || stop == Stop.HC_RETURN_SCROLL_RAFT) end = Stop.HC_RETURN_RAFT.destination;
		if (stop == Stop.HC_EXIT_POISON || stop == Stop.HC_EXIT_VALVES || stop == Stop.HC_CAVE_OUT) end = Stop.HC_CAVE_VISIT.destination;
		if (stop == Stop.HC_KEY_LADDER || stop == Stop.HC_KITCHEN_POISON) end = Stop.HC_KEY_EXIT.destination;
		if (stop == Stop.HC_KEY_EXIT || stop == Stop.HC_EXIT_KITCHEN) end = Stop.HC_KITCHEN_POISON.destination;
		if (stop == Stop.DEV_LEAVE || stop == Stop.DEV_RETURN) end = SandProgress.SARIM;
		if (stop == Stop.DEV_ABYSS) end = new WorldPoint(3039, 4808, 0);
		if (stop == Stop.DEV_RIFT) end = Stop.DEV_EXIT.destination;
		if (stop == Stop.COA_VICTORY) end = CurseArravProgress.OASIS;
		if (stop == Stop.WLB_INFUSE && regional != null && regional.whatLies != null)
			end = regional.whatLies.access.destination;
		if (stop == Stop.SLICE_OLDAK) end = SliceProgress.GOBLIN_VILLAGE;
		if (stop == Stop.SLICE_FINISH) end = DorgeshTransit.CITY_STATION;
		if (stop == Stop.PAND_SALVAGE) end = PandemoniumProgress.PUB;
		if (stop == Stop.ROCK_KHORVAK) end = BetweenRockProgress.KHORVAK;
		if (stop == Stop.ROCK_LAUNCH) end = Stop.ROCK_MINE_GOLD.destination;
		if (stop == Stop.ROCK_AVATAR) end = BetweenRockProgress.DONDAKAN;
		if (stop == Stop.LC_FINISH)
		{
			end = FairyTravel.ZANARIS_ENTRANCE;
		}
		if (stop == Stop.SONG_LIBRARY)
		{
			end = Stop.SONG_FORGOTTEN.destination;
		}
		if (stop == Stop.MC_KEEP) end = Stop.MC_BONES.destination;
		if (stop == Stop.HG_PRIEST) end = Stop.HG_HIGH_PRIEST.destination;
		if (stop == Stop.HG_TITAN) end = Stop.HG_FISHER.destination;
		if (stop == Stop.HG_GRAIL) end = new WorldPoint(2649, 4684, 2);
		if (stop == Stop.KR_STATUE) end = Stop.KR_ESCAPE.destination;
		if (stop == Stop.KR_ARTHUR) end = Stop.KR_UNIFORM.destination;
		if (stop == Stop.DS_SAIL) end = Stop.DS_SHORTCUT.destination;
		if (stop == Stop.DS_SHORTCUT || stop == Stop.DS_VOLCANO) end = Stop.DS_ELVARG.destination;
		if (stop == Stop.ARRAV_STRAVEN || stop == Stop.ARRAV_JOIN) end = Stop.ARRAV_PHOENIX_SHIELD.destination;
		if (stop == Stop.HE_TAV_ENTRY) end = new WorldPoint(2884, 9797, 0);
		if (stop == Stop.HE_ENTRANA) end = Stop.HE_FIREBIRD.destination;
		if (stop == Stop.HE_ICE) end = new WorldPoint(2865, 9948, 0);
		if (stop == Stop.FC_BOOT) end = new WorldPoint(2984, 9810, 0);
		if (stop == Stop.FC_MINE) end = new WorldPoint(2732, 9680, 0);
		if (stop == Stop.FC_CHRONOZON) end = new WorldPoint(3087, 9936, 0);
		if (stop == Stop.LG_WINCH) end = Stop.LG_CRYSTALS.destination;
		if (stop == Stop.IC_ROCK) end = Stop.IC_MEMORY.destination;
		if (stop == Stop.GC_MILK || stop == Stop.GC_FISH) end = Stop.GC_REUNITE.destination;
		if (stop == Stop.BV_FINISH) end = FossilIslandTravel.CAMP;
		if (stop == Stop.LD_BOARD) end = LunarTravel.COVE;
		if (stop == Stop.LD_SAIL) end = LunarTravel.DOCK;
		if (stop == Stop.DM_ENTER) end = Stop.DM_FIGHT.destination;
		if (stop == Stop.DM_FIGHT) end = Stop.DM_ENTER.destination;
		if (stop == Stop.FORGET_START) end = Stop.FORGET_DWARF.destination;
		if (stop == Stop.FORGET_WOLF_OUT) end = ForgettableProgress.WOLF_CART;
		if (stop == Stop.FORGET_WOLF_BACK || stop == Stop.FORGET_CUTSCENE) end = GiantDwarfProgress.CARTS;
		if (stop == Stop.GIANT_START) end = Stop.GIANT_VELDABAN.destination;
		if (stop == Stop.GIANT_THURGO) end = Stop.GIANT_RIKI.destination;
		if (stop == Stop.BLOOD_AMBUSH) end = BloodMoonProgress.ambushArrival();
		if (stop == Stop.BLOOD_TOMB) end = Stop.BLOOD_TUNNEL.destination;
		if (stop == Stop.BLOOD_DAEYALT) end = BloodMoonProgress.CASTLE_ARRIVAL;
		if (stop == Stop.PIP_BLESS)
		{
			end = MorytaniaRoute.TEMPLE_EAST;
		}
		if (stop == Stop.PIP_LOAD_ONE || stop == Stop.PIP_LOAD_TWO || stop == Stop.PIP_ESSENCE)
		{
			// Future loads need a restock even though their inventory cannot yet be observed.
			if (!observed)
			{
				approach.add(MorytaniaRoute.VARROCK_EAST_BANK);
				preparation += 16;
			}
			else if (pack != null && regional != null && regional.morytania != null
				&& pack.entries.stream().anyMatch(entry -> entry.getAction() == Action.OBTAIN || entry.getAction() == Action.BUY))
			{
				approach.add(regional.morytania.canMineEssence && items.ironman ? AUBURY : MorytaniaRoute.VARROCK_EAST_BANK);
				preparation += 16;
			}
		}
		if (stop == Stop.TEMPLE_ABYSS)
		{
			WorldPoint entry = runecraft == null ? VARROCK_MAGE : runecraft.abyssApproach(player);
			if (entry != null) approach.add(entry);
			end = PERSTEN;
			preparation += 95;
		}
		else if (stop == Stop.TEMPLE_TOWER && (runecraft == null || runecraft.templeProgress == 60
			&& !runecraft.towerTeleportUsed))
		{
			approach.add(PERSTEN);
			preparation += 30;
		}
		else if (runecraft != null && runecraft.interiorStop(player) == stop)
		{
			preparation += stop == Stop.TEMPLE_TUTORIAL ? 120 : 25;
		}
		else if (stop == Stop.GRAND_SHIPYARD && (!observed || GnomeRoute.atQuestGlider(player)))
		{
			// This is the quest's one-time glider. It does not require the post-quest transport unlock.
			approach.add(Stop.GRAND_ESCAPE.destination);
			preparation += 35;
		}
		else if (stop == Stop.PROM_TEOMAT && (!observed || VarlamoreTravel.inVarlamore(player)
			&& player.distanceTo2D(Stop.PROM_RENU.destination) < 70))
		{
			// The tutorial flight is available after feeding Renu, before public routes unlock.
			approach.add(Stop.PROM_RENU.destination);
			preparation += 16;
		}
		else if (stop == Stop.PATH_HAZELMERE && (!observed || RegionalRoute.inGlouphrieSewer(player)))
		{
			approach.add(Stop.PATH_SEWER.destination);
			preparation += 35;
		}
		else if (stop == Stop.SIN_GRAVE_BOAT)
		{
			approach.add(stop.destination);
			end = SinsProgress.GRAVE_DOCK;
			preparation += SinsProgress.GRAVE_CROSSING_COST;
		}
		else if (stop == Stop.SIN_TREK)
		{
			if (!observed || regional == null || regional.sins == null || !regional.sins.interior(stop, player))
				approach.add(stop.destination);
			end = Stop.SIN_IVAN.destination;
			preparation += 95;
		}
		else if (stop == Stop.HALLOW_LAUNCH)
		{
			approach.add(HallowvaleProgress.BOATHOUSE);
			end = HallowvaleProgress.LANDING;
			preparation += HallowvaleProgress.CROSSING_COST;
		}
		else if (stop == Stop.RFD_S_RETURN)
		{
			approach.add(stop.destination);
			end = Stop.RFD_S_REPORT.destination;
			preparation += 16;
		}
		else if (stop == Stop.PTR_SAIL || stop == Stop.PTR_RETURN)
		{
			approach.add(stop.destination);
			end = stop == Stop.PTR_SAIL ? PirateTreasureProgress.MUSA_DOCK : Stop.PTR_SAIL.destination;
			preparation += 16;
		}
		else if (stop == Stop.RUM_START)
		{
			approach.add(stop.destination);
			end = RumDealProgress.LANDING;
			preparation += 25;
		}
		else if (stop == Stop.CFV_SAIL)
		{
			approach.add(stop.destination);
			end = CabinFeverProgress.DECK;
			preparation += 25;
		}
		else if (stop == Stop.CFV_FINISH)
		{
			approach.add(stop.destination);
			end = new WorldPoint(3681, 2963, 0);
		}
		else if (stop == Stop.BRA_PASSAGE)
		{
			approach.add(stop.destination);
			end = BrainRobberyProgress.MOS_HARBOUR;
			preparation += 25;
		}
		else if (stop == Stop.BRA_START || stop == Stop.BRA_BOOK_RETURN || stop == Stop.BRA_DOCTOR_RETURN)
		{
			if (stop == Stop.BRA_START && observed && BrainRobberyProgress.harmony(player))
			{
				approach.add(Stop.BRA_REPORT.destination);
			}
			else if (stop != Stop.BRA_START && (!observed || !BrainRobberyProgress.mos(player)))
			{
				approach.add(Stop.BRA_PASSAGE.destination);
				preparation += 25;
			}
			else approach.add(stop.destination);
			end = Stop.BRA_REPORT.destination;
			preparation += 16;
		}
		else if (stop == Stop.RUM_WAIT)
		{
			preparation += 300;
		}
		else if (stop == Stop.RUM_SWABS)
		{
			approach.add(stop.destination);
			// Estimate eight seconds per swab and a 3-in-128 drop chance per kill.
			preparation += (regional == null || regional.rumDeal == null ? 5 : regional.rumDeal.missingCreatures()) * 342;
		}
		else if (stop == Stop.RFD_M_ATOLL || stop == Stop.RFD_M_CRASH || stop == Stop.RFD_M_RETURN)
		{
			approach.add(stop.destination);
			end = stop == Stop.RFD_M_CRASH ? Stop.RFD_M_RETURN.destination : Stop.RFD_M_CRASH.destination;
			preparation += stop == Stop.RFD_M_ATOLL ? 100 : 16;
		}
		else if (stop == Stop.SEARCH_BOAT)
		{
			approach.add(stop.destination);
			end = new WorldPoint(3499, 3378, 0);
			preparation += 16;
		}
		else if (stop == Stop.LC_ENTRANA)
		{
			boolean belowEntrana = observed && RegionalRoute.entranaDungeon(player);
			if (!belowEntrana) approach.add(observed && RegionalRoute.entranaIsland(player) ? new WorldPoint(2820, 3374, 0) : stop.destination);
			end = Stop.LC_BRANCH.destination;
			preparation += belowEntrana ? 30 : 75;
		}
		else if (stop == Stop.LC_BRANCH && observed && !RegionalRoute.entranaDungeon(player))
		{
			approach.add(RegionalRoute.entranaIsland(player) ? new WorldPoint(2820, 3374, 0) : Stop.LC_ENTRANA.destination);
			preparation += 65;
		}
		else if (stop == Stop.RFD_A_BRANCH)
		{
			if (!observed || !RegionalRoute.entranaDungeon(player))
			{
				approach.add(observed && RegionalRoute.entranaIsland(player) ? new WorldPoint(2820, 3374, 0) : Stop.LC_ENTRANA.destination);
				preparation += 65;
			}
		}
		else if (stop == Stop.KNIGHT_ORE)
		{
			if (!observed || !EarlyQuestProgress.iceDungeon(player)) approach.add(EarlyQuestProgress.ICE_DUNGEON_ENTRANCE);
			preparation += 45;
		}
		else if (stop == Stop.REG_PASS)
		{
			if (!observed || !ElfTravel.undergroundPass(player) && !ElfTravel.insideTirannwn(player))
			{
				approach.add(stop.destination);
			}
			// The guide continues from the eastern cave to Iorwerth before advancing this checkpoint.
			end = Stop.REG_RECIPE.destination;
			preparation += observed && ElfTravel.insideTirannwn(player) ? 60 : 320;
		}
		else if (stop == Stop.GIANT_IMCANDO)
		{
			approach.add(stop.destination);
			end = new WorldPoint(3211, 3494, 0);
			approach.add(end);
		}
		else if (stop == Stop.GIANT_START && observed && GiantDwarfProgress.inCaves(player))
		{
			approach.add(GiantDwarfProgress.BOATMAN);
		}
		else if (stop == Stop.PAND_WRECK || stop == Stop.PAND_SAIL_SARIM || stop == Stop.PAND_SAIL_HOME)
		{
			var departure = stop == Stop.PAND_SAIL_SARIM ? PandemoniumProgress.ISLAND_DOCK : PandemoniumProgress.SARIM_DOCK;
			if (!observed || regional == null || !regional.pandemonium.boarded) approach.add(departure);
			preparation += stop == Stop.PAND_WRECK ? 150 : PandemoniumProgress.ISLAND_PASSAGE;
		}
		else if (JourneyProgress.atTree(stop) && regional != null && regional.journey != null)
		{
			end = regional.journey.patch.point;
			approach.add(end);
		}
		else if (stop.quest == QuestHelperQuest.WATCHTOWER && stop.destination != null)
		{
			end = WatchtowerProgress.surface(stop.destination);
			approach.add(end);
			if (stop == Stop.WT_TOBAN_ENTER) end = Stop.WT_BONES.destination;
		}
		else if (ArdougneQuestProgress.covers(stop) && stop.destination != null)
		{
			end = ArdougneQuestProgress.travelTarget(stop);
			approach.add(stop == Stop.TOT_TELEPORT ? stop.destination : end);
			// The crate experiment delivers the player inside Handelmort mansion.
			if (stop == Stop.TOT_TELEPORT) end = ArdougneQuestProgress.MANSION;
		}
		else if (ConchProgress.covers(stop) && stop.destination != null)
		{
			end = ConchProgress.surface(stop.destination);
			if (!ConchProgress.voyage(stop)) approach.add(end);
			if (stop == Stop.TT_GRYPHON || stop == Stop.TT_SHELLBANE || stop == Stop.RR_BETHEL
				|| stop == Stop.RR_PIRATES || stop == Stop.RR_LOBSTER || stop == Stop.RR_SHIPS) preparation += 150;
		}
		else if (stop == Stop.FFG_VOYAGE || stop == Stop.FFG_CAVERN)
		{
			if (stop == Stop.FFG_CAVERN)
			{
				if (!observed || regional == null || regional.fallenGrace == null || !regional.fallenGrace.boarded)
					approach.add(stop.destination);
				end = Stop.FFG_MORTIMER.destination;
			}
			// The client guide supplies the sailing destination. Estimate the offshore leg separately from walking.
			preparation += stop == Stop.FFG_VOYAGE ? 180 : 45;
		}
		else if (stop == Stop.FFG_STAIRS || stop == Stop.GRIM_BASEMENT || stop == Stop.GRIM_CLOUD || stop == Stop.GRIM_SHRINK)
		{
			approach.add(stop.destination);
			if (stop == Stop.FFG_STAIRS) end = Stop.FFG_ANGEL.destination;
			else if (stop == Stop.GRIM_BASEMENT) end = Stop.GRIM_PIANO.destination;
			else if (stop == Stop.GRIM_CLOUD) end = Stop.GRIM_GLOD.destination;
			else end = new WorldPoint(2282, 5543, 0);
			preparation += 10;
		}
		else if (stop == Stop.GRIM_MOUSE)
		{
			approach.add(stop.destination);
			end = Stop.GRIM_SHRINK.destination;
			preparation += 45;
		}
		else if (stop == Stop.GA_ENTER || stop == Stop.GA_EXIT)
		{
			approach.add(stop.destination);
			end = stop == Stop.GA_ENTER ? Stop.GA_FIGHT.destination : Stop.GA_ENTER.destination;
			preparation += 10;
		}
		else if (stop == Stop.WOTW_BASEMENT || stop == Stop.WOTW_BASEMENT_CLUES || stop == Stop.WOTW_HOS_REPORT
			|| stop == Stop.WOTW_PISC_TRAVEL)
		{
			if (!observed || regional == null || regional.writing == null || !regional.writing.inBasement)
				approach.add(Stop.WOTW_BASEMENT.destination);
			end = stop == Stop.WOTW_PISC_TRAVEL ? Stop.WOTW_PISC_HUDSON.destination : new WorldPoint(1749, 9934, 0);
			preparation += 10;
		}
		else if (stop == Stop.WOTW_CERTIFICATE || stop == Stop.WOTW_COMPOST || stop == Stop.WOTW_FARMER || stop == Stop.WOTW_MONK)
		{
			approach.add(stop.destination);
		}
		else if (stop == Stop.WOTW_ISLAND || stop == Stop.WOTW_HIDEOUT)
		{
			approach.add(stop.destination);
			end = stop == Stop.WOTW_ISLAND ? Stop.WOTW_HIDEOUT.destination : Stop.WOTW_FINISH.destination;
			preparation += 15;
		}
		else if (stop == Stop.OBS_DESCEND || stop == Stop.OBS_DESCEND_TOWER || stop == Stop.OBS_SURFACE || stop == Stop.OBS_ASCEND_TOWER
			|| stop == Stop.SCR_DUNGEON || stop == Stop.RAT_SEWER)
		{
			approach.add(stop.destination);
			switch (stop.ordinal())
			{
				case CheckpointId.OBS_DESCEND: case CheckpointId.OBS_DESCEND_TOWER: end = ObservatoryProgress.RECEPTION_STAIRS; break;
				case CheckpointId.OBS_SURFACE: end = ObservatoryProgress.ENTRANCE; break;
				case CheckpointId.OBS_ASCEND_TOWER: end = ObservatoryProgress.TOWER; break;
				case CheckpointId.SCR_DUNGEON: end = ScorpionProgress.TAVERLEY_LADDER; break;
				case CheckpointId.RAT_SEWER: end = RatcatchersProgress.SEWER_LADDER; break;
				default: break;
			}
			preparation += 10;
		}
		else if (stop == Stop.RAT_POISON_CELLAR)
		{
			if (!observed || !ArdougneQuestProgress.inClockTowerCellar(player))
				approach.add(ArdougneQuestProgress.TOWER);
			end = RatcatchersProgress.RAT_POISON;
			preparation += 35;
		}
		else if (stop == Stop.RAT_FELKRASH || stop == Stop.RAT_FINISH)
		{
			if (!observed || !RatcatchersProgress.pits(player)) approach.add(RatcatchersProgress.SARIM);
			end = new WorldPoint(2978, 9640, 0);
			preparation += 10;
		}
		else if (stop == Stop.MYS_BOARD || stop == Stop.CORS_SAIL || stop == Stop.FDR_ENTER)
		{
			approach.add(stop.destination);
			end = stop == Stop.MYS_BOARD ? ManorMysteryProgress.ISLAND_LANDING
				: stop == Stop.CORS_SAIL ? CorsairProgress.DOCK : Stop.FDR_COMMISSION.destination;
			preparation += stop == Stop.MYS_BOARD ? ManorMysteryProgress.ROWBOAT_COST
				: stop == Stop.CORS_SAIL ? CorsairProgress.PASSAGE_SECONDS : 20;
		}
		else if (stop.quest == QuestHelperQuest.HAUNTED_MINE && stop.destination != null)
		{
			end = HauntedMineProgress.surface(stop.destination);
			approach.add(end);
		}
		else if (stop.quest == QuestHelperQuest.A_SHELL_OF_A_FRIEND && SnailProgress.island(stop.destination))
		{
			approach.add(SnailProgress.ISLAND_ENTRY);
		}
		else if (EarlySailingProgress.covers(stop) && stop.destination != null)
		{
			if (!ConchProgress.voyage(stop)) approach.add(end);
			if (stop == Stop.PT_COLLECT || stop == Stop.PT_LOAD || stop == Stop.PT_UNLOAD || stop == Stop.PT_DELIVER) preparation += 20;
			if (stop == Stop.CA_AUDIT || stop == Stop.CA_FILL) preparation += 45;
			if (stop == Stop.CQ_FINISH) preparation += 90;
		}
		else if (regional != null && regional.lunarViaAbyss(stop))
		{
			if (!observed || !WitchavenProgress.abyss(player)) approach.add(WitchavenProgress.ABYSS_MAGE);
			preparation += 80;
		}
		else if (WitchavenProgress.covers(stop) && stop.destination != null)
		{
			var altar = WitchavenProgress.altar(stop);
			end = WitchavenProgress.surface(stop.destination);
			var progress = regional == null ? null : regional.witchaven;
			if (altar != null && progress != null && progress.useAbyss(altar)
				&& (!observed || !altar.inside(player)))
			{
				if (!observed || !WitchavenProgress.abyss(player)) approach.add(WitchavenProgress.ABYSS_MAGE);
				// Approximate the Abyss route and return portal interaction in walking tiles.
				preparation += 80;
			}
			else approach.add(end);
			if (stop == Stop.SEA_SAIL || stop == Stop.SEA_KENT_SAIL || stop == Stop.SEA_KENT_RETURN
				|| stop == Stop.SEA_RETURN || stop == Stop.SM_SAIL || stop == Stop.SM_RETURN) preparation += 35;
			if (stop == Stop.SM_SCAN || stop == Stop.SM_SEAL) preparation += 65;
			if (stop == Stop.SM_BOSS) preparation += 120;
		}
		else if (stop != Stop.WLB_INFUSE && stop != Stop.AHOY_ISLAND && !MonkeyRoute.supports(stop)
			&& !RegionalRoute.inventoryAction(stop) && stop.destination != null)
		{
			approach.add(stop == Stop.MIZGOG_BEADS ? end : stop.destination);
		}
		var conch = regional == null ? null : regional.conch;
		var early = regional == null ? null : regional.earlySailing;
		boolean aboard = EarlySailingProgress.covers(stop) ? early != null && early.aboard : conch != null && conch.boarded;
		boolean fromBoat = observed && ConchProgress.voyage(stop) && aboard;
		var earlyPassage = early != null && observed && !fromBoat ? early.passage(stop) : null;
		return new Visit(approach, end, preparation, bank, AlKharidTravel.committedCoins(pack), fromBoat, earlyPassage,
			RegionalRoute.inventoryAction(stop));
	}

	private static Candidate score(Route route, Stop stop, Visit visit, WorldPoint openBankPosition, SearchTravel searchTravel,
		Stop previous, int order)
	{
		SearchTravel estimate = searchTravel.reserveCheckpointCoins(visit.committedCoins);
		WorldPoint cursor = route.position;
		int travel = route.travel;
		int crossing = 0;
		boolean chooseDwarf = DwarvenProgress.atEitherDwarf(stop);
		if (visit.bank)
		{
			WorldPoint firstTarget = chooseDwarf ? DwarvenProgress.fishingSide(cursor)
				: MonkeyRoute.supports(stop) ? MonkeyRoute.approach(stop, cursor)
				: visit.approach.isEmpty() ? visit.end : visit.approach.get(0);
			if (firstTarget == null)
			{
				firstTarget = cursor == null ? Stop.MM_DAERO.destination : cursor;
			}
			WorldPoint bank = openBankPosition == null
				? bankNearRoute(cursor, firstTarget, estimate) : openBankPosition;
			travel += estimate.distance(cursor, bank);
			cursor = bank;
		}
		List<WorldPoint> approach = chooseDwarf ? List.of(DwarvenProgress.fishingSide(cursor)) : visit.approach;
		for (WorldPoint point : approach)
		{
			travel += estimate.distance(cursor, point);
			cursor = point;
		}
		WorldPoint end = chooseDwarf || visit.inventoryAction || visit.end == null ? cursor : visit.end;
		if (stop == Stop.EJ_FLIGHT) end = BalloonTravel.TAVERLEY;
		if (stop == Stop.EJ_GRAND_TREE) end = BalloonTravel.Station.GRAND_TREE.point;
		if (stop == Stop.AHOY_ISLAND)
		{
			end = MorytaniaRoute.DRAGONTOOTH_DIG;
			travel += MorytaniaRoute.onDragontooth(cursor) ? estimate.distance(cursor, end)
				: estimate.distance(cursor, stop.destination) + MorytaniaRoute.travelFromPortToDig();
		}
		if (stop == Stop.RAT_DIRECTIONS)
		{
			end = RatcatchersProgress.MANSION_ARRIVAL;
			crossing = 15;
		}
		if (MonkeyRoute.supports(stop))
		{
			WorldPoint target = MonkeyRoute.approach(stop, cursor);
			if (target != null)
			{
				travel += cursor != null && MonkeyRoute.audienceRoad(stop, cursor)
					? cursor.distanceTo2D(target) : estimate.distance(cursor, target);
			}
			crossing = MonkeyRoute.crossingCost(stop, cursor);
			end = MonkeyRoute.estimateEnd(stop, cursor);
		}
		if (ConchProgress.voyage(stop))
		{
			var sailing = ConchProgress.sailingLeg(cursor, stop, route.stops.isEmpty() && visit.fromBoat && !visit.bank);
			var ring = stop == Stop.RR_CONCH ? FairyTravel.best(cursor, ConchProgress.CONCH, estimate.access.fairies) : null;
			crossing = sailing.cost(cursor == null ? sailing.departure : cursor, end);
			if (ring != null) crossing = Math.min(crossing, ring.cost(cursor, end));
			if (visit.earlyPassage != null && cursor != null) crossing = Math.min(crossing, visit.earlyPassage.cost(cursor, end));
		}
		return new Candidate(route, stop, end, travel + crossing, route.preparation + visit.preparation,
			route.bankVisits + (visit.bank ? 1 : 0), previous, order);
	}

	private static WorldPoint bankNearRoute(WorldPoint start, WorldPoint end, SearchTravel estimate)
	{
		TravelAccess access = estimate.access;
		if (ConchProgress.conch(start)) return ConchProgress.CONCH_BANK;
		if (FoundryProgress.inside(start) && FoundryProgress.inside(end)) return FoundryProgress.BANK;
		if (access.completed.contains(Stop.CORS_FINISH) && CorsairProgress.cove(start) && CorsairProgress.cove(end))
			return CorsairProgress.YUSUF_BANK;
		var islesSide = FremennikIslesProgress.side(start);
		if (islesSide == FremennikIslesProgress.side(end))
		{
			if (islesSide == FremennikIslesProgress.Side.JATIZSO) return FremennikIslesProgress.JATIZSO_BANK;
			if (islesSide == FremennikIslesProgress.Side.NEITIZNOT) return FremennikIslesProgress.NEITIZNOT_BANK;
		}
		if (MiscellaniaProgress.onIslands(MiscellaniaProgress.surface(start))
			&& MiscellaniaProgress.onIslands(MiscellaniaProgress.surface(end))) return MiscellaniaProgress.ETCETERIA_BANK;
		if (DorgeshTransit.dorgeshSide(start) && DorgeshTransit.dorgeshSide(end)) return DorgeshTransit.CITY_BANK;
		if (GiantDwarfProgress.inCity(start) && GiantDwarfProgress.inCity(end)) return GiantDwarfProgress.BANK;
		if (access.lunarPassage >= 125 && LunarTravel.island(start) && LunarTravel.island(end)) return LunarTravel.BANK;
		if (ContactProgress.nearSophanem(start) && ContactProgress.nearSophanem(end))
			return access.completed.contains(Stop.CT_FINISH) ? ContactProgress.BANK : NARDAH_BANK;
		var banks = VarlamoreTravel.inVarlamore(start) || VarlamoreTravel.inVarlamore(end) ? VARLAMORE_BANKS
			: KourendRoute.inKourend(start) || KourendRoute.inKourend(end) ? KOUREND_BANKS : MAINLAND_BANKS;
		if (banks == MAINLAND_BANKS && access.salvePassage
			&& (MorytaniaRoute.eastOfSalve(start) || MorytaniaRoute.eastOfSalve(end)))
		{
			banks = new ArrayList<>(banks);
			banks.add(MorytaniaRoute.CANIFIS_BANK);
			if (access.completed.contains(Stop.AID_BANKER)) banks.add(MorytaniaRoute.BURGH_BANK);
		}
		// Score each bank once so the current best detour can be reused.
		WorldPoint nearest = banks.get(0);
		int bestCost = estimate.distance(start, nearest) + estimate.distance(nearest, end);
		for (int i = 1; i < banks.size(); i++)
		{
			WorldPoint bank = banks.get(i);
			int cost = estimate.distance(start, bank) + estimate.distance(bank, end);
			if (cost < bestCost)
			{
				nearest = bank;
				bestCost = cost;
			}
		}
		return nearest;
	}

	static TravelLeg travelLeg(WorldPoint from, WorldPoint to, boolean freeMinecart, boolean spiritTrees, boolean strongholdDeparture)
	{
		return travelLeg(from, to, new TravelAccess(freeMinecart, spiritTrees, strongholdDeparture, false, false, false));
	}

	private static WorldPoint westernQuestAnchor(WorldPoint p)
	{
		if (ObservatoryProgress.dungeon(p)) return ObservatoryProgress.ENTRANCE;
		if (RatcatchersProgress.sewer(p)) return RatcatchersProgress.SEWER;
		if (RatcatchersProgress.mansion(p)) return Stop.RAT_JIMMY.destination;
		if (RatcatchersProgress.pits(p)) return RatcatchersProgress.SARIM;
		if (ArdougneQuestProgress.inClockTowerCellar(p)) return ArdougneQuestProgress.TOWER;
		return p;
	}

	private static TravelLeg westernQuestExit(WorldPoint from, WorldPoint to)
	{
		if (from == null || to == null || westernQuestAnchor(from).equals(westernQuestAnchor(to))) return null;
		if (RatcatchersProgress.sewer(from))
			return new TravelLeg(RatcatchersProgress.SEWER_LADDER, RatcatchersProgress.SEWER, "Varrock sewers",
				"Climb the ladder to the Varrock manhole.", "Return to Varrock", 12);
		if (RatcatchersProgress.pits(from))
			return new TravelLeg(RatcatchersProgress.PIT_LADDER, RatcatchersProgress.SARIM, "Port Sarim Rat Pits",
				"Climb up the ladder into Port Sarim.", "Leave the Rat Pits", 12);
		if (RatcatchersProgress.mansion(from))
			return new TravelLeg(Stop.RAT_TRELLIS.destination, Stop.RAT_JIMMY.destination, "Mansion grounds",
				"Return to Ardougne via the trellis, or use an available teleport.", "Leave the mansion for Ardougne", 20);
		if (ScorpionProgress.dungeon(from) && !ScorpionProgress.dungeon(to) && !ScorpionProgress.TAVERLEY.equals(to))
			return new TravelLeg(ScorpionProgress.TAVERLEY_LADDER, ScorpionProgress.TAVERLEY, "Taverley Dungeon",
				"Return to the entrance ladder and climb up to Taverley.", "Climb the entrance ladder", 20);
		if (ObservatoryProgress.dungeon(from) && !ObservatoryProgress.tower(to))
			return new TravelLeg(ObservatoryProgress.RECEPTION_STAIRS, ObservatoryProgress.ENTRANCE, "Observatory tunnels",
				"Climb the northern staircase to the reception building.", "Return to the reception", 12);
		return null;
	}

	static TravelLeg travelLeg(WorldPoint from, WorldPoint to, TravelAccess access)
	{
		var dragontoothReturn = MorytaniaRoute.returnFromDragontooth(from, to);
		if (dragontoothReturn != null) return dragontoothReturn;
		var varlamoreExit = VarlamoreTravel.leaveInterior(from, to, access.completed.contains(Stop.DAWN_FINISH));
		if (varlamoreExit != null) return varlamoreExit;
		if (to != null && DragonSlayerTwoProgress.onUngael(from) && !DragonSlayerTwoProgress.onUngael(to))
			return DragonSlayerTwoProgress.leaveUngael(from);
		if (from != null && DragonSlayerTwoProgress.onUngael(to) && !DragonSlayerTwoProgress.onUngael(from))
		{
			var approach = travelLeg(from, Stop.D2_TORFINN.destination, access);
			return approach == null ? DragonSlayerTwoProgress.toUngael() : approach;
		}
		if (to != null && DragonSlayerTwoProgress.inCavern(from) && !DragonSlayerTwoProgress.inCavern(to))
			return DragonSlayerTwoProgress.leaveAncientCavern(from);
		if (to != null && DragonSlayerTwoProgress.inShayzienCrypt(from) && !DragonSlayerTwoProgress.inShayzienCrypt(to))
		{
			return DragonSlayerTwoProgress.leaveShayzienCrypt(from);
		}
		if (Stop.D2_DREAM_POTION.destination.equals(to) && DragonSlayerTwoProgress.inTrollStronghold(from))
		{
			return DragonSlayerTwoProgress.leaveTrollStronghold(from);
		}
		if (DragonSlayerTwoProgress.inDream(to) && !DragonSlayerTwoProgress.inDream(from))
		{
			return travelLeg(from, Stop.D2_DREAM_ENTER.destination, access);
		}
		if (to != null && DragonSlayerTwoProgress.onLithkren(from) && !DragonSlayerTwoProgress.onLithkren(to))
		{
			return DragonSlayerTwoProgress.leaveLithkren(from);
		}
		if (DragonSlayerTwoProgress.onLithkren(to) && !DragonSlayerTwoProgress.onLithkren(from))
		{
			// Use the west Fossil Island shore as the surface approach to Lithkren, beyond the Digsite barge.
			return travelLeg(from, Stop.D2_LITHKREN.destination, access);
		}
		var routeExit = westernQuestExit(from, to);
		if (routeExit != null) return routeExit;
		if (from != null && to != null && ManorMysteryProgress.island(from) && !ManorMysteryProgress.island(to))
			return new TravelLeg(ManorMysteryProgress.ISLAND_LANDING, ManorMysteryProgress.BOAT, "Manor rowboat",
				"Take the rowboat south of the manor back to Lumbridge Swamp.", "Board the rowboat", ManorMysteryProgress.ROWBOAT_COST);
		var corsairFerry = access.completed.contains(Stop.CORS_FINISH) ? CorsairProgress.ferry(from, to) : null;
		if (corsairFerry != null) return corsairFerry;
		var conch = ConchProgress.crossing(from, to, access.fairies);
		if (conch != null) return conch;
		var balloon = access.balloons.best(from, to, access.firstLeg);
		if (balloon != null && (RegionalRoute.entranaIsland(from) || RegionalRoute.entranaIsland(to))) return balloon;
		var atoll = access.apeAtoll.best(from, to, access.firstLeg, access.completed.contains(Stop.MM_REWARD));
		if (atoll != null && (MonkeyRoute.onApeAtoll(from) || MonkeyRoute.onApeAtoll(to)))
		{
			if (RegionalRoute.entranaIsland(from)) return travelLeg(from, MonkeyMadnessTwoProgress.DAERO, access);
			return atoll;
		}
		TravelLeg dorgesh = dorgeshLeg(from, to, access);
		if (dorgesh != null) return dorgesh;
		TravelLeg rock = rockLeg(from, to, access);
		if (rock != null) return rock;
		TravelLeg crossingKeldagrim = GiantDwarfProgress.crossing(from, to, access.completed.contains(Stop.GIANT_START));
		if (crossingKeldagrim != null)
		{
			if (GiantDwarfProgress.inCity(from) || GiantDwarfProgress.inCaves(from)) return crossingKeldagrim;
			TravelLeg approach = travelLeg(from, crossingKeldagrim.departure, access);
			return approach == null ? crossingKeldagrim : approach;
		}
		TravelLeg castle = access.castleMedallion ? BloodMoonProgress.medallion(from, to) : null;
		if (castle != null) return castle;
		TravelLeg tunnel = access.completed.contains(Stop.FISHCON_FINISH) ? DwarvenProgress.passage(from, to) : null;
		if (DwarvenProgress.inTunnel(from) && tunnel != null) return tunnel;
		TravelLeg medallion = access.drakansMedallion
			? TasteOfHopeProgress.medallion(from, SinsProgress.surface(HallowvaleProgress.surface(to)), access.darkmeyerMedallion) : null;
		if (medallion != null) return medallion;
		TravelLeg graveyardBoat = SinsProgress.graveyardBoat(from, to);
		if (graveyardBoat != null)
		{
			if (SinsProgress.graveyard(from)) return graveyardBoat;
			TravelLeg approach = travelLeg(from, graveyardBoat.departure, access);
			return approach == null ? graveyardBoat : approach;
		}
		TravelLeg myrequeBoat = HallowvaleProgress.crossing(from, to);
		if (myrequeBoat != null)
		{
			if (HallowvaleProgress.insideMeiyerditch(from)) return myrequeBoat;
			TravelLeg approach = travelLeg(from, HallowvaleProgress.BOATHOUSE, access);
			return approach == null ? myrequeBoat : approach;
		}
		TravelLeg lunar = LunarTravel.crossing(from, to, access.lunarPassage);
		if (lunar != null)
		{
			if (LunarTravel.region(from) != 0) return lunar;
			TravelLeg approach = travelLeg(from, LunarTravel.RELLEKKA, access);
			return approach == null ? lunar : approach;
		}
		TravelLeg barge = access.fossilIsland ? FossilIslandTravel.crossing(from, to) : null;
		if (barge != null)
		{
			if (FossilIslandTravel.onIsland(from)) return barge;
			TravelLeg approach = travelLeg(from, FossilIslandTravel.DIGSITE, access);
			return approach != null ? approach : barge;
		}
		TravelLeg elf = access.elves.best(from, to, access.completed, access.firstLeg);
		if (elf != null) return elf;
		TravelLeg fairy = FairyTravel.best(from, to, access.fairies);
		var eagle = access.eagleTravel.best(from, to, access.firstLeg);
		if (eagle != null && (fairy == null || eagle.cost(from, to) < fairy.cost(from, to))) fairy = eagle;
		if (atoll != null && (fairy == null || atoll.cost(from, to) < fairy.cost(from, to))) fairy = atoll;
		TravelLeg desert = access.desert.firstLeg(from, to, access.firstLeg);
		if (balloon != null && (fairy == null || balloon.cost(from, to) < fairy.cost(from, to))) fairy = balloon;
		if (desert != null && (fairy == null || access.desert.cost(from, to, desert, access.firstLeg) <= fairy.cost(from, to)))
			return desert;
		TravelLeg alKharid = AlKharidTravel.crossing(from, to,
			access.completed.contains(Stop.ALI_FREE) || access.completed.contains(Stop.ALI_FINISH),
			access.tollCoins);
		if (alKharid != null && (fairy == null || alKharid.cost(from, to) <= fairy.cost(from, to))) return alKharid;
		if (tunnel != null && fairy != null && tunnel.cost(from, to) < fairy.cost(from, to)) fairy = tunnel;
		if (fairy != null)
		{
			TravelLeg sea = KaramjaTravel.bestCrossing(from, to, access.strongholdDeparture);
			return sea != null && sea.cost(from, to) < fairy.cost(from, to) ? sea : fairy;
		}
		if (access.fairies.necropolis && CursedSandsProgress.akpIsland(from) && !CursedSandsProgress.akpIsland(to))
			return CursedSandsProgress.akpCrossing(true);
		if (access.fairies.zanaris && !FairyTravel.inZanaris(from)
			&& (FairyTravel.inZanaris(to) || access.fairies.rings && FairyTravel.inOtherRealm(to)))
		{
			// Overseas legs still have to reach the swamp before the shed is usable.
			return travelLeg(from, FairyTravel.SHED, access);
		}
		// The summit anchor is enough to compare the approach. Only the first leg can spend observed runes.
		if (access.trollheimSpell && from != null && to != null && from.getY() >= 3000 && from.getY() < 3900
			&& (from.getY() < 3520 || from.getX() < 2944)
			&& to.getX() >= 2820 && to.getX() <= 2894 && to.getY() >= 3673 && to.getY() <= 3744)
		{
			var summit = new WorldPoint(2891, 3678, 0);
			var spell = new TravelLeg(from, summit, "Trollheim Teleport", "Cast Trollheim Teleport, then follow the mountain path.",
				"Cast Trollheim Teleport", 12);
			if (spell.cost(from, to) + 20 < from.distanceTo2D(to)) return spell;
		}
		if (KaramjaTravel.island(from))
		{
			if (KaramjaTravel.island(to))
			{
				return null;
			}
			TravelLeg crossing = KaramjaTravel.bestCrossing(from, to, access.strongholdDeparture);
			if (crossing != null) return crossing;
		}
		if (KaramjaTravel.island(to))
		{
			if (KourendRoute.inKourend(from)) return KourendRoute.ferry(from, KaramjaTravel.SARIM);
			if (VarlamoreTravel.inVarlamore(from))
			{
				return VarlamoreTravel.best(from, KaramjaTravel.SARIM, access.varlamoreEntry, access.regionalQuetzal,
					access.camTorumLanding);
			}
			TravelLeg crossing = KaramjaTravel.bestCrossing(from, to, access.strongholdDeparture);
			if (crossing != null) return crossing;
		}
		if (access.varlamoreEntry && KourendRoute.inKourend(from) && VarlamoreTravel.inVarlamore(to))
		{
			return KourendRoute.ferry(from, PORT_SARIM_DOCK);
		}
		TravelLeg quetzal = VarlamoreTravel.best(from, to, access.varlamoreEntry, access.regionalQuetzal, access.camTorumLanding);
		if (quetzal != null)
		{
			return quetzal;
		}
		TravelLeg crossing = KourendRoute.ferry(from, to);
		if (crossing != null)
		{
			return crossing;
		}
		TravelLeg cart = MinecartRoute.freeRide(from, to, access.freeMinecart);
		if (cart != null)
		{
			return cart;
		}
		TravelLeg salve = MorytaniaRoute.travel(from, to, access.salvePassage, access.ectophial);
		if (salve != null)
		{
			return salve;
		}
		TravelLeg glider = GnomeGliderRoute.best(from, to, access.strongholdDeparture);
		TravelLeg finalLeg = glider != null ? glider : SpiritTreeRoute.best(from, to, access.spiritTrees,
			access.strongholdDeparture, access.poisonWasteTree);
		return tunnel != null && (finalLeg == null || tunnel.cost(from, to) < finalLeg.cost(from, to)) ? tunnel : finalLeg;
	}

	static int distance(WorldPoint from, WorldPoint to, TravelAccess access)
	{
		return distance(from, to, access, 3);
	}

	private static int distance(WorldPoint from, WorldPoint to, TravelAccess access, int connections)
	{
		if (from == null || to == null) return 0;
		var varlamoreExit = VarlamoreTravel.leaveInterior(from, to, access.completed.contains(Stop.DAWN_FINISH));
		if (varlamoreExit != null)
			return varlamoreExit.cost(from, varlamoreExit.arrival) + distance(varlamoreExit.arrival, to, access, connections);
		var dragontoothReturn = MorytaniaRoute.returnFromDragontooth(from, to);
		if (dragontoothReturn != null)
			return dragontoothReturn.cost(from, dragontoothReturn.arrival) + distance(dragontoothReturn.arrival, to, access, connections);
		WorldPoint fromAnchor = westernQuestAnchor(from);
		WorldPoint toAnchor = westernQuestAnchor(to);
		if (fromAnchor != from || toAnchor != to)
		{
			if (fromAnchor.equals(toAnchor)) return from.distanceTo2D(to);
			return 20 + distance(fromAnchor, toAnchor, access, connections);
		}
		if (ManorMysteryProgress.island(from) && !ManorMysteryProgress.island(to))
			return from.distanceTo2D(ManorMysteryProgress.ISLAND_LANDING) + ManorMysteryProgress.ROWBOAT_COST
				+ distance(ManorMysteryProgress.BOAT, to, access, connections);
		if (FoundryProgress.inside(from) != FoundryProgress.inside(to))
		{
			var walkingOutside = FoundryProgress.inside(from) ? to : from;
			return 20 + distance(walkingOutside, FoundryProgress.ENTRANCE, access, connections);
		}
		if (CorsairProgress.cavern(from) != CorsairProgress.cavern(to))
		{
			var surface = CorsairProgress.cavern(from) ? to : from;
			return 15 + distance(surface, CorsairProgress.TESS_ENTRANCE, access, connections);
		}
		var corsairFerry = access.completed.contains(Stop.CORS_FINISH) ? CorsairProgress.ferry(from, to) : null;
		if (corsairFerry != null) return corsairFerry.cost(from, to);
		var elidFrom = ElidProgress.surface(from);
		var elidTo = ElidProgress.surface(to);
		if (elidFrom != from && elidFrom == elidTo) return from.distanceTo2D(to);
		if (elidFrom != from || elidTo != to)
			return 12 + distance(elidFrom, elidTo, access, connections);
		var sandsFrom = CursedSandsProgress.surface(from);
		var sandsTo = CursedSandsProgress.surface(to);
		if (sandsFrom != from && sandsTo != to)
			return from.getPlane() == to.getPlane() ? from.distanceTo2D(to) : 18 + from.distanceTo2D(to);
		if (sandsFrom != from || sandsTo != to) return 20 + distance(sandsFrom, sandsTo, access, connections);
		var fromContact = ContactProgress.layer(from);
		var toContact = ContactProgress.layer(to);
		if (fromContact != ContactProgress.Layer.SURFACE || toContact != ContactProgress.Layer.SURFACE)
		{
			if (fromContact == toContact) return from.getRegionID() == to.getRegionID() ? from.distanceTo2D(to) : 38;
			return ContactProgress.transitionCost(fromContact, toContact)
				+ distance(ContactProgress.surface(from), ContactProgress.surface(to), access, connections);
		}
		boolean fromBrineCavern = OlafsQuestProgress.inCave(from);
		boolean toBrineCavern = OlafsQuestProgress.inCave(to);
		if (fromBrineCavern && toBrineCavern) return from.distanceTo2D(to);
		if (fromBrineCavern || toBrineCavern)
			return 18 + distance(OlafsQuestProgress.surface(from), OlafsQuestProgress.surface(to), access, connections);
		var graveyardFrom = GraveyardProgress.surface(from);
		var graveyardTo = GraveyardProgress.surface(to);
		if (graveyardFrom != from && graveyardTo == graveyardFrom) return from.distanceTo2D(to);
		if (graveyardFrom != from || graveyardTo != to)
			return 18 + distance(graveyardFrom, graveyardTo, access, connections);
		var weissmere = GraveyardProgress.crossing(from, to);
		if (weissmere != null)
			return weissmere.cost(weissmere.departure, weissmere.arrival)
				+ distance(from, weissmere.departure, access, connections) + distance(weissmere.arrival, to, access, connections);
		boolean fromStoneChamber = FremennikExilesProgress.chamber(from);
		boolean toStoneChamber = FremennikExilesProgress.chamber(to);
		if (fromStoneChamber && toStoneChamber) return from.distanceTo2D(to);
		if (fromStoneChamber || toStoneChamber)
			return 15 + distance(FremennikExilesProgress.surface(from), FremennikExilesProgress.surface(to), access, connections);
		var stoneFerry = FremennikExilesProgress.ferry(from, to);
		if (stoneFerry != null)
			return stoneFerry.cost(stoneFerry.departure, stoneFerry.arrival)
				+ distance(from, stoneFerry.departure, access, connections) + distance(stoneFerry.arrival, to, access, connections);
		if (DorgeshTransit.dorgeshSide(from) && DorgeshTransit.dorgeshSide(to))
			return DorgeshTransit.cityAnchor(from).distanceTo2D(DorgeshTransit.cityAnchor(to));
		TravelLeg rail = DorgeshTransit.rail(from, to, access.completed.contains(Stop.SLICE_FINISH));
		if (rail != null)
		{
			return rail.cost(from, rail.arrival) + distance(rail.arrival, DorgeshTransit.cityAnchor(to), access, connections);
		}
		var dorgesh = DorgeshTransit.access(from, to, access.completed.contains(Stop.DORG_FINISH));
		if (dorgesh != null)
		{
			if (DorgeshTransit.dorgeshSide(from))
				return dorgesh.cost(DorgeshTransit.cityAnchor(from), dorgesh.arrival)
					+ distance(dorgesh.arrival, to, access, connections);
			int approach = DorgeshTransit.inApproach(from) ? from.distanceTo2D(dorgesh.departure)
				: distance(from, dorgesh.departure, access, connections);
			return approach + dorgesh.cost(dorgesh.departure, DorgeshTransit.cityAnchor(to));
		}
		TravelLeg wealth = rockWealth(from, to, access);
		if (wealth != null) return wealth.cost(from, to);
		TravelLeg ferry = BetweenRockProgress.ferryWithAccess(from, to, access.betweenRock);
		if (ferry != null)
		{
			if (BetweenRockProgress.acrossFerry(from))
				return ferry.cost(from, ferry.arrival) + distance(ferry.arrival, to, access, connections);
			if (GiantDwarfProgress.inCity(from))
				return distance(from, BetweenRockProgress.FERRY_OUT, access, connections) + 16
					+ BetweenRockProgress.FERRY_BACK.distanceTo2D(to);
			return distance(from, ferry.departure, access, connections) + ferry.cost(ferry.departure, to);
		}
		var keldagrim = GiantDwarfProgress.crossing(from, to, access.completed.contains(Stop.GIANT_START));
		if (keldagrim != null)
		{
			int direct = keldagrim.cost(from, to);
			if (!GiantDwarfProgress.inCity(from) && !GiantDwarfProgress.inCaves(from))
				return direct - from.distanceTo2D(keldagrim.departure) + distance(from, keldagrim.departure, access, connections);
			return direct;
		}
		TravelLeg castle = access.castleMedallion ? BloodMoonProgress.medallion(from, to) : null;
		if (castle != null) return castle.cost(from, to);
		boolean fromCastle = BloodMoonProgress.castleLobby(from);
		boolean toCastle = BloodMoonProgress.castleLobby(to);
		if (fromCastle != toCastle)
			return 120 + distance(fromCastle ? Stop.BLOOD_TOMB.destination : from,
				toCastle ? Stop.BLOOD_TOMB.destination : to, access, connections);
		TravelLeg medallion = access.drakansMedallion
			? TasteOfHopeProgress.medallion(from, SinsProgress.surface(HallowvaleProgress.surface(to)), access.darkmeyerMedallion) : null;
		if (medallion != null) return medallion.cost(from, SinsProgress.surface(HallowvaleProgress.surface(to)));
		TravelLeg graveyardBoat = SinsProgress.graveyardBoat(from, to);
		if (graveyardBoat != null)
			return SinsProgress.GRAVE_CROSSING_COST + distance(from, graveyardBoat.departure, access, connections)
				+ distance(graveyardBoat.arrival, to, access, connections);
		TravelLeg myrequeBoat = HallowvaleProgress.crossing(from, to);
		if (myrequeBoat != null)
			return HallowvaleProgress.CROSSING_COST + distance(from, myrequeBoat.departure, access, connections)
				+ distance(myrequeBoat.arrival, to, access, connections);
		WorldPoint questFrom = prerequisiteCaveEntrance(from);
		WorldPoint questTo = prerequisiteCaveEntrance(to);
		if ((questFrom != from || questTo != to) && !questFrom.equals(questTo))
			return 36 + distance(questFrom, questTo, access, connections);
		WorldPoint dragonTwoFrom = DragonSlayerTwoProgress.surface(from);
		WorldPoint dragonTwoTo = DragonSlayerTwoProgress.surface(to);
		if (dragonTwoFrom != from || dragonTwoTo != to)
		{
			if (dragonTwoFrom.equals(dragonTwoTo)) return from.distanceTo2D(to);
			return 36 + distance(dragonTwoFrom, dragonTwoTo, access, connections);
		}
		WorldPoint dreamFrom = DreamMentorProgress.surface(from);
		WorldPoint dreamTo = DreamMentorProgress.surface(to);
		if (dreamFrom != from || dreamTo != to)
		{
			if (dreamFrom.equals(dreamTo)) return from.distanceTo2D(to);
			return 24 + distance(dreamFrom, dreamTo, access, connections);
		}
		WorldPoint campFrom = TouristProgress.surface(from);
		WorldPoint campTo = TouristProgress.surface(to);
		if (campFrom != from || campTo != to)
		{
			if (campFrom.equals(campTo)) return Math.min(50, from.distanceTo2D(to));
			return 24 + distance(campFrom, campTo, access, connections);
		}
		WorldPoint ancientFrom = AncientTreasureProgress.surface(from);
		WorldPoint ancientTo = AncientTreasureProgress.surface(to);
		if (ancientFrom != from || ancientTo != to)
		{
			if (ancientFrom.equals(ancientTo)) return Math.min(130, from.distanceTo2D(to));
			return 28 + distance(ancientFrom, ancientTo, access, connections);
		}
		boolean fromRift = SoulBaneProgress.inRift(from);
		boolean toRift = SoulBaneProgress.inRift(to);
		if (fromRift != toRift)
			return 20 + distance(fromRift ? Stop.SOUL_ENTER.destination : from, toRift ? Stop.SOUL_ENTER.destination : to, access, connections);
		if (fromRift) return Math.min(75, from.distanceTo2D(to) + 8 * Math.abs(from.getPlane() - to.getPlane()));
		boolean fromAsylum = RagThirdProgress.inAsylum(from);
		boolean toAsylum = RagThirdProgress.inAsylum(to);
		if (fromAsylum != toAsylum)
			return 25 + distance(fromAsylum ? Stop.RAG3_REENTER.destination : from,
				toAsylum ? Stop.RAG3_REENTER.destination : to, access, connections);
		if (fromAsylum) return from.distanceTo2D(to);
		WorldPoint miscFrom = MiscellaniaProgress.surface(from);
		WorldPoint miscTo = MiscellaniaProgress.surface(to);
		if (miscFrom != from || miscTo != to)
		{
			if (miscFrom.equals(miscTo)) return from.distanceTo2D(to) + 8 * Math.abs(from.getPlane() - to.getPlane());
			return 20 + distance(miscFrom, miscTo, access, connections);
		}
		var miscFerry = MiscellaniaProgress.ferry(from, to, true);
		if (miscFerry != null)
			return miscFerry.cost(miscFerry.departure, miscFerry.arrival)
				+ distance(from, miscFerry.departure, access, connections) + distance(miscFerry.arrival, to, access, connections);
		boolean fromKendal = MountainDaughterProgress.inCave(from);
		boolean toKendal = MountainDaughterProgress.inCave(to);
		if (fromKendal != toKendal)
			return 18 + distance(fromKendal ? Stop.MD_CAVE.destination : from,
				toKendal ? Stop.MD_CAVE.destination : to, access, connections);
		if (fromKendal) return from.distanceTo2D(to);
		boolean fromTrollCaves = FremennikIslesProgress.inCaves(from);
		boolean toTrollCaves = FremennikIslesProgress.inCaves(to);
		if (fromTrollCaves != toTrollCaves)
			return 20 + distance(fromTrollCaves ? Stop.FI_CAVE.destination : from,
				toTrollCaves ? Stop.FI_CAVE.destination : to, access, connections);
		if (fromTrollCaves) return from.distanceTo2D(to);
		var islesFerry = FremennikIslesProgress.ferry(from, to, true);
		if (islesFerry != null)
			return islesFerry.cost(islesFerry.departure, islesFerry.arrival)
				+ distance(from, islesFerry.departure, access, connections) + distance(islesFerry.arrival, to, access, connections);
		boolean fromTowerBasement = TowerOfLifeProgress.inBasement(from);
		boolean toTowerBasement = TowerOfLifeProgress.inBasement(to);
		if (fromTowerBasement != toTowerBasement)
			return 15 + distance(fromTowerBasement ? Stop.TOL_ENTER.destination : from,
				toTowerBasement ? Stop.TOL_ENTER.destination : to, access, connections);
		WorldPoint brainFrom = BrainRobberyProgress.surface(from);
		WorldPoint brainTo = BrainRobberyProgress.surface(to);
		if (brainFrom != from || brainTo != to)
		{
			if (brainFrom.equals(brainTo)) return Math.min(70, from.distanceTo2D(to) + 8 * Math.abs(from.getPlane() - to.getPlane()));
			return 20 + distance(brainFrom, brainTo, access, connections);
		}
		boolean fromCabin = CabinFeverProgress.atSea(from);
		boolean toCabin = CabinFeverProgress.atSea(to);
		if (fromCabin != toCabin)
			return 25 + distance(fromCabin ? Stop.CFV_SAIL.destination : from,
				toCabin ? Stop.CFV_SAIL.destination : to, access, connections);
		if (fromCabin) return from.distanceTo2D(to) + 8 * Math.abs(from.getPlane() - to.getPlane());
		boolean fromBraindeath = RumDealProgress.onIsland(from);
		boolean toBraindeath = RumDealProgress.onIsland(to);
		if (fromBraindeath != toBraindeath)
			return 25 + distance(fromBraindeath ? Stop.RUM_START.destination : from,
				toBraindeath ? Stop.RUM_START.destination : to, access, connections);
		if (fromBraindeath) return from.distanceTo2D(to) + 8 * Math.abs(from.getPlane() - to.getPlane());
		WorldPoint zogreFrom = ZogreProgress.surface(from);
		WorldPoint zogreTo = ZogreProgress.surface(to);
		if (zogreFrom != from || zogreTo != to)
		{
			if (zogreFrom.equals(zogreTo)) return Math.min(75, from.distanceTo2D(to) + 8 * Math.abs(from.getPlane() - to.getPlane()));
			return 20 + distance(zogreFrom, zogreTo, access, connections);
		}
		WorldPoint feastFrom = FeastRescueProgress.surface(from);
		WorldPoint feastTo = FeastRescueProgress.surface(to);
		if (feastFrom != from || feastTo != to)
		{
			if (feastFrom.equals(feastTo)) return Math.min(65, from.distanceTo2D(to) + 6 * Math.abs(from.getPlane() - to.getPlane()));
			return 20 + distance(feastFrom, feastTo, access, connections);
		}
		if (EarlyQuestProgress.iceDungeon(from) || EarlyQuestProgress.iceDungeon(to))
		{
			if (EarlyQuestProgress.iceDungeon(from) && EarlyQuestProgress.iceDungeon(to)) return from.distanceTo2D(to);
			return 45 + distance(EarlyQuestProgress.iceDungeon(from) ? EarlyQuestProgress.ICE_DUNGEON_ENTRANCE : from,
				EarlyQuestProgress.iceDungeon(to) ? EarlyQuestProgress.ICE_DUNGEON_ENTRANCE : to, access, connections);
		}
		WorldPoint lighthouseFrom = LighthouseProgress.surface(from);
		WorldPoint lighthouseTo = LighthouseProgress.surface(to);
		if (lighthouseFrom != from || lighthouseTo != to)
		{
			if (lighthouseFrom.equals(lighthouseTo)) return Math.min(65, from.distanceTo2D(to) + 6 * Math.abs(from.getPlane() - to.getPlane()));
			return 20 + distance(lighthouseFrom, lighthouseTo, access, connections);
		}
		WorldPoint uzerFrom = UzerProgress.surface(from);
		WorldPoint uzerTo = UzerProgress.surface(to);
		if (uzerFrom != from || uzerTo != to)
		{
			if (uzerFrom.equals(uzerTo)) return Math.min(65, from.distanceTo2D(to) + 12 * Math.abs(from.getPlane() - to.getPlane()));
			return 20 + distance(uzerFrom, uzerTo, access, connections);
		}
		WorldPoint witchFrom = WitchHouseProgress.surface(from);
		WorldPoint witchTo = WitchHouseProgress.surface(to);
		if (witchFrom != from || witchTo != to)
		{
			if (witchFrom.equals(witchTo)) return Math.min(18, from.distanceTo2D(to));
			return 10 + distance(witchFrom, witchTo, access, connections);
		}
		WorldPoint enakhraFrom = EnakhraProgress.surface(from);
		WorldPoint enakhraTo = EnakhraProgress.surface(to);
		if (enakhraFrom != from || enakhraTo != to)
		{
			if (enakhraFrom.equals(enakhraTo)) return Math.min(90, from.distanceTo2D(to) + 6 * Math.abs(from.getPlane() - to.getPlane()));
			return 25 + distance(enakhraFrom, enakhraTo, access, connections);
		}
		WorldPoint gardenFrom = GardenDeathProgress.surface(from);
		WorldPoint gardenTo = GardenDeathProgress.surface(to);
		if (gardenFrom != from || gardenTo != to)
		{
			if (gardenFrom.equals(gardenTo)) return Math.min(45, from.distanceTo2D(to));
			return 15 + distance(gardenFrom, gardenTo, access, connections);
		}
		WorldPoint barrowsFrom = BarrowsProgress.surface(from);
		WorldPoint barrowsTo = BarrowsProgress.surface(to);
		if (barrowsFrom != from || barrowsTo != to)
		{
			if (barrowsFrom.equals(barrowsTo)) return Math.min(45, from.distanceTo2D(to));
			return 15 + distance(barrowsFrom, barrowsTo, access, connections);
		}
		WorldPoint northFrom = SecretsNorthProgress.surface(from);
		WorldPoint northTo = SecretsNorthProgress.surface(to);
		if (northFrom != from || northTo != to)
		{
			if (northFrom.equals(northTo)) return Math.min(100, from.distanceTo2D(to));
			return 25 + distance(northFrom, northTo, access, connections);
		}
		WorldPoint desertTwoFrom = DesertTwoProgress.surface(from);
		WorldPoint desertTwoTo = DesertTwoProgress.surface(to);
		if (desertTwoFrom != from || desertTwoTo != to)
		{
			if (desertTwoFrom.equals(desertTwoTo)) return Math.min(140, from.distanceTo2D(to));
			return 30 + distance(desertTwoFrom, desertTwoTo, access, connections);
		}
		if (WeissProgress.inWeiss(from) || WeissProgress.inWeiss(to))
			return WeissProgress.distance(from, to, (start, end) -> distance(start, end, access, connections));
		if (ColdWarProgress.island(from) || ColdWarProgress.island(to))
			return ColdWarProgress.distance(from, to, (start, end) -> distance(start, end, access, connections));
		WorldPoint swanFrom = SwanSongProgress.surface(from);
		WorldPoint swanTo = SwanSongProgress.surface(to);
		if (swanFrom != from || swanTo != to)
		{
			if (swanFrom.equals(swanTo)) return Math.min(25, from.distanceTo2D(to));
			return 20 + distance(swanFrom, swanTo, access, connections);
		}
		WorldPoint armFrom = MyArmProgress.surface(from);
		WorldPoint armTo = MyArmProgress.surface(to);
		if (armFrom != from || armTo != to)
		{
			if (armFrom.equals(armTo)) return Math.min(85, from.distanceTo2D(to));
			return 35 + distance(armFrom, armTo, access, connections);
		}
		WorldPoint hazeelFrom = HazeelCultProgress.surface(from);
		WorldPoint hazeelTo = HazeelCultProgress.surface(to);
		if (hazeelFrom != from || hazeelTo != to)
		{
			if (hazeelFrom.equals(hazeelTo))
				return Math.min(85, from.distanceTo2D(to));
			return 25 + distance(hazeelFrom, hazeelTo, access, connections);
		}
		WorldPoint shadowFrom = GeneralsShadowProgress.surface(from);
		WorldPoint shadowTo = GeneralsShadowProgress.surface(to);
		if (shadowFrom != from || shadowTo != to)
		{
			if (shadowFrom.equals(shadowTo)) return Math.min(90, from.distanceTo2D(to));
			return 45 + distance(shadowFrom, shadowTo, access, connections);
		}
		WorldPoint curseFrom = GhostlyRobesProgress.surface(from);
		WorldPoint curseTo = GhostlyRobesProgress.surface(to);
		if (curseFrom != from || curseTo != to)
		{
			if (curseFrom.equals(curseTo)) return Math.min(90, from.distanceTo2D(to));
			return 45 + distance(curseFrom, curseTo, access, connections);
		}
		WorldPoint deviousFrom = DeviousMindsProgress.surface(from);
		WorldPoint deviousTo = DeviousMindsProgress.surface(to);
		if (deviousFrom != from || deviousTo != to)
		{
			if (deviousFrom.equals(deviousTo)) return Math.min(60, from.distanceTo2D(to));
			return 35 + distance(deviousFrom, deviousTo, access, connections);
		}
		WorldPoint guthixFrom = GuthixProgress.surface(from);
		WorldPoint guthixTo = GuthixProgress.surface(to);
		if (guthixFrom != from || guthixTo != to)
		{
			if (guthixFrom.equals(guthixTo)) return Math.min(40, from.distanceTo2D(to));
			return 36 + distance(guthixFrom, guthixTo, access, connections);
		}
		WorldPoint lunarFrom = LunarProgress.surface(from);
		WorldPoint lunarTo = LunarProgress.surface(to);
		if (lunarFrom != from || lunarTo != to)
		{
			if (lunarFrom.equals(lunarTo)) return 24;
			return 24 + distance(lunarFrom, lunarTo, access, connections);
		}
		Stop trialFrom = from.getY() >= 10000 ? FremennikProgress.interior(from) : null;
		Stop trialTo = to.getY() >= 10000 ? FremennikProgress.interior(to) : null;
		if (trialFrom != null || trialTo != null)
		{
			if (trialFrom == trialTo) return from.distanceTo2D(to);
			return 24 + distance(trialFrom == null ? from : trialFrom.destination,
				trialTo == null ? to : trialTo.destination, access, connections);
		}
		WorldPoint digFrom = DigsiteProgress.surface(from);
		WorldPoint digTo = DigsiteProgress.surface(to);
		if (digFrom != from || digTo != to)
		{
			if (digFrom.equals(digTo)) return 25;
			return 25 + distance(digFrom, digTo, access, connections);
		}
		if (BoneVoyageProgress.sailing(from) || BoneVoyageProgress.sailing(to))
			return 45 + distance(BoneVoyageProgress.sailing(from) ? FossilIslandTravel.DIGSITE : from,
				BoneVoyageProgress.sailing(to) ? FossilIslandTravel.DIGSITE : to, access, connections);
		if (RegionalRoute.entranaDungeon(from) && FairyTravel.SHED.equals(to))
		{
			// The dungeon exit is a player-operated teleport. Use the swamp approach as the estimate.
			return 85;
		}
		WorldPoint camelotFrom = CamelotProgress.surfaceAnchor(from);
		WorldPoint camelotTo = CamelotProgress.surfaceAnchor(to);
		if (camelotFrom != from || camelotTo != to)
		{
			// The route crosses a scripted entrance or exit rather than walking between map templates.
			if (!camelotFrom.equals(camelotTo))
				return 24 + distance(camelotFrom, camelotTo, access, connections);
			if (camelotFrom == from || camelotTo == to) return 24;
		}
		WorldPoint dragonFrom = DragonProgress.surfaceAnchor(from);
		WorldPoint dragonTo = DragonProgress.surfaceAnchor(to);
		if (dragonFrom != from || dragonTo != to)
		{
			if (DragonProgress.atCrandor(from) && DragonProgress.atCrandor(to)) return 36;
			if (!dragonFrom.equals(dragonTo)) return 32 + distance(dragonFrom, dragonTo, access, connections);
			if (dragonFrom == from || dragonTo == to) return 32;
		}
		if (ArravProgress.inPhoenixBase(from) != ArravProgress.inPhoenixBase(to))
		{
			WorldPoint surface = ArravProgress.inPhoenixBase(from) ? to : from;
			if (surface.getY() >= 2950 && surface.getY() < 4000) return 12 + surface.distanceTo2D(Stop.ARRAV_STRAVEN.destination);
		}
		WorldPoint heroesFrom = HeroesProgress.surfaceAnchor(from);
		WorldPoint heroesTo = HeroesProgress.surfaceAnchor(to);
		if (heroesFrom != from || heroesTo != to)
		{
			if (!heroesFrom.equals(heroesTo)) return 30 + distance(heroesFrom, heroesTo, access, connections);
			if (heroesFrom == from || heroesTo == to) return 30;
		}
		WorldPoint legendsFrom = LegendsProgress.surfaceAnchor(from);
		WorldPoint legendsTo = LegendsProgress.surfaceAnchor(to);
		if (legendsFrom != from || legendsTo != to)
		{
			if (!legendsFrom.equals(legendsTo)) return 40 + distance(legendsFrom, legendsTo, access, connections);
			if (legendsFrom == from || legendsTo == to) return 40;
			if (Math.abs(from.getY() - to.getY()) > 1000) return 55;
		}
		if (CrestProgress.underground(from) || CrestProgress.underground(to))
		{
			WorldPoint crestFrom = crestSurface(from);
			WorldPoint crestTo = crestSurface(to);
			if (!crestFrom.equals(crestTo)) return 35 + distance(crestFrom, crestTo, access, connections);
			if (crestFrom == from || crestTo == to) return 35;
		}
		if (CatQuestProgress.inPyramid(from) != CatQuestProgress.inPyramid(to))
		{
			WorldPoint surface = CatQuestProgress.inPyramid(from) ? to : from;
			if (surface.getY() < 4000) return 45 + surface.distanceTo2D(Stop.IC_MEMORY.destination);
		}
		int pass = ElfTravel.passCost(from, to);
		if (pass >= 0) return pass;
		var ride = travelLeg(from, to, access);
		if (access.desert.isLeg(ride)) return access.desert.cost(from, to, ride, access.firstLeg);
		if (ride == null)
		{
			int song = SongProgress.travelCost(from, to);
			if (song >= 0) return song;
			int temple = MourningProgress.templeTravelCost(from, to);
			if (temple >= 0) return temple;
		}
		if (ride != null && connections > 0
			&& (access.lunarPassage >= 20 && LunarTravel.region(from) != LunarTravel.region(to)
				|| access.fossilIsland && (FossilIslandTravel.onIsland(from) != FossilIslandTravel.onIsland(to))
				|| access.fairies.rings && FairyTravel.requiresRealmConnection(ride.arrival, to)
				|| FairyTravel.inZanaris(ride.arrival) && !FairyTravel.inZanaris(to) && FairyTravel.inOtherRealm(from)
				|| FairyTravel.inZanaris(ride.arrival) != FairyTravel.inZanaris(to)
				&& FairyTravel.inZanaris(from) != FairyTravel.inZanaris(to)
			|| (KaramjaTravel.island(from) || KaramjaTravel.island(to)
				|| access.varlamoreEntry && (VarlamoreTravel.inVarlamore(from) || VarlamoreTravel.inVarlamore(to)))
			&& (VarlamoreTravel.inVarlamore(ride.arrival) != VarlamoreTravel.inVarlamore(to)
				|| VarlamoreTravel.inAldarin(ride.arrival) != VarlamoreTravel.inAldarin(to)
				|| KourendRoute.inKourend(ride.arrival) != KourendRoute.inKourend(to)
				|| KaramjaTravel.island(ride.arrival) != KaramjaTravel.island(to))))
		{
			return ride.cost(from, ride.arrival) + distance(ride.arrival, to, access, connections - 1);
		}
		return ride == null ? from.distanceTo2D(to) : ride.cost(from, to);
	}

	private static TravelLeg dorgeshLeg(WorldPoint from, WorldPoint to, TravelAccess access)
	{
		TravelLeg rail = DorgeshTransit.rail(from, to, access.completed.contains(Stop.SLICE_FINISH));
		if (rail != null) return rail;
		TravelLeg tunnel = DorgeshTransit.access(from, to, access.completed.contains(Stop.DORG_FINISH));
		if (tunnel == null || DorgeshTransit.dorgeshSide(from) || DorgeshTransit.inApproach(from)) return tunnel;
		TravelLeg approach = travelLeg(from, tunnel.departure, access);
		return approach == null ? tunnel : approach;
	}

	private static TravelLeg rockWealth(WorldPoint from, WorldPoint to, TravelAccess access)
	{
		return access.firstLeg && access.completed.contains(Stop.ROCK_FINISH)
			&& access.betweenRock.isChargedWealth() ? BetweenRockProgress.wealth(from, to) : null;
	}

	private static TravelLeg rockLeg(WorldPoint from, WorldPoint to, TravelAccess access)
	{
		TravelLeg wealth = rockWealth(from, to, access);
		if (wealth != null) return wealth;
		TravelLeg ferry = BetweenRockProgress.ferryWithAccess(from, to, access.betweenRock);
		if (ferry == null || BetweenRockProgress.acrossFerry(from) || GiantDwarfProgress.inCaves(from)) return ferry;
		if (GiantDwarfProgress.inCity(from))
			return GiantDwarfProgress.crossing(from, BetweenRockProgress.FERRY_OUT, true);
		TravelLeg approach = travelLeg(from, GiantDwarfProgress.ENTRANCE, access);
		return approach == null ? ferry : approach;
	}

	static Set<Stop> transportUnlocks(Set<Stop> completed, boolean fishingContest, boolean enteredKeldagrim)
	{
		return transportUnlocks(completed, fishingContest, enteredKeldagrim, false);
	}

	static Set<Stop> transportUnlocks(Set<Stop> completed, boolean fishingContest, boolean enteredKeldagrim, boolean defeatedArzinian)
	{
		return transportUnlocks(completed, fishingContest, enteredKeldagrim, defeatedArzinian, false, false);
	}

	static Set<Stop> transportUnlocks(Set<Stop> completed, boolean fishingContest, boolean enteredKeldagrim,
		boolean defeatedArzinian, boolean enteredDorgesh, boolean openedRail)
	{
		return transportUnlocks(completed, fishingContest, enteredKeldagrim, defeatedArzinian, enteredDorgesh, openedRail, false, false);
	}

	static Set<Stop> transportUnlocks(Set<Stop> completed, boolean fishingContest, boolean enteredKeldagrim,
		boolean defeatedArzinian, boolean enteredDorgesh, boolean openedRail, boolean freeAlKharid, boolean sophanemBank)
	{
		return transportUnlocks(completed, fishingContest, enteredKeldagrim, defeatedArzinian, enteredDorgesh, openedRail,
			freeAlKharid, sophanemBank, false);
	}

	static Set<Stop> transportUnlocks(Set<Stop> completed, boolean fishingContest, boolean enteredKeldagrim,
		boolean defeatedArzinian, boolean enteredDorgesh, boolean openedRail, boolean freeAlKharid, boolean sophanemBank,
		boolean corsairBank)
	{
		if ((!fishingContest || completed.contains(Stop.FISHCON_FINISH))
			&& (!enteredKeldagrim || completed.contains(Stop.GIANT_START))
			&& (!defeatedArzinian || completed.contains(Stop.ROCK_FINISH))
			&& (!enteredDorgesh || completed.contains(Stop.DORG_FINISH))
			&& (!openedRail || completed.contains(Stop.SLICE_FINISH))
			&& (!freeAlKharid || completed.contains(Stop.ALI_FREE))
			&& (!sophanemBank || completed.contains(Stop.CT_FINISH))
			&& (!corsairBank || completed.contains(Stop.CORS_FINISH))) return completed;
		var unlocked = new HashSet<>(completed);
		if (fishingContest) unlocked.add(Stop.FISHCON_FINISH);
		if (enteredKeldagrim) unlocked.add(Stop.GIANT_START);
		if (defeatedArzinian) unlocked.add(Stop.ROCK_FINISH);
		if (enteredDorgesh) unlocked.add(Stop.DORG_FINISH);
		if (openedRail) unlocked.add(Stop.SLICE_FINISH);
		if (freeAlKharid) unlocked.add(Stop.ALI_FREE);
		if (sophanemBank) unlocked.add(Stop.CT_FINISH);
		if (corsairBank) unlocked.add(Stop.CORS_FINISH);
		return unlocked;
	}

	static WorldPoint prerequisiteCaveEntrance(WorldPoint point)
	{
		if (FoundryProgress.inside(point)) return FoundryProgress.ENTRANCE;
		if (LumbridgeTrip.inCastleCellar(point)) return LumbridgeTrip.CELLAR_TRAPDOOR;
		WorldPoint cannonSurface = DwarvenProgress.cannonSurface(point);
		if (cannonSurface != point) return cannonSurface;
		if (DemonSlayerProgress.inSewer(point)) return DemonSlayerProgress.SEWER_ENTRANCE;
		if (IkovProgress.inDungeon(point)) return Stop.IKOV_BOOTS.destination;
		WorldPoint dorgeshuunEntrance = DorgeshuunProgress.entrance(point);
		if (dorgeshuunEntrance != point) return dorgeshuunEntrance;
		if (LostTribeProgress.inTunnels(point)) return Stop.TRIBE_RUBBLE.destination;
		if (LostTribeProgress.inHamHideout(point)) return Stop.TRIBE_HAM.destination;
		if (FenkenstrainProgress.inCave(point)) return Stop.FEN_EXPERIMENT.destination;
		return TheatreProgress.surface(BloodMoonProgress.surface(SinsProgress.surface(HallowvaleProgress.surface(MyrequeProgress.surface(point)))));
	}

	private static WorldPoint surface(WorldPoint point)
	{
		if (LumbridgeTrip.inCastleCellar(point)) return LumbridgeTrip.CELLAR_TRAPDOOR;
		if (point != null && point.getX() >= 3094 && point.getX() <= 3125
			&& point.getY() >= 9553 && point.getY() <= 9582)
		{
			return TOWER;
		}
		// Underground and instanced coordinates outside the model are not a usable walking origin.
		return point != null && point.getY() < 6400 ? point : null;
	}

	private static WorldPoint crestSurface(WorldPoint point)
	{
		if (!CrestProgress.underground(point)) return point;
		return point.getX() < 2800 ? Stop.FC_MINE.destination : Stop.FC_CHRONOZON.destination;
	}

	@lombok.EqualsAndHashCode
	private static final class Visit
	{
		final List<WorldPoint> approach;
		final WorldPoint end;
		final int preparation;
		final boolean bank;

		final int committedCoins;
		final boolean fromBoat;
		final TravelLeg earlyPassage;
		final boolean inventoryAction;

		Visit(List<WorldPoint> approach, WorldPoint end, int preparation, boolean bank, int committedCoins,
			boolean fromBoat, TravelLeg earlyPassage, boolean inventoryAction)
		{
			this.approach = List.copyOf(approach);
			this.end = end;
			this.preparation = preparation;
			this.bank = bank;
			this.committedCoins = committedCoins;
			this.fromBoat = fromBoat;
			this.earlyPassage = earlyPassage;
			this.inventoryAction = inventoryAction;
		}
	}
}
