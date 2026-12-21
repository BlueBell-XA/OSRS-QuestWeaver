package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.questhelper.questinfo.QuestVarbits;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.QuestState;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.Test;

class PlannerTest
{
	@Test
	void leavesNeypotzliAndCamTorumBeforeContinuingToTheTeomat()
	{
		var player = new WorldPoint(1440, 9639, 1);
		var destination = Stop.HEART_START.destination;
		var access = CheckpointPlanner.observeTravel(null, null, null, false).project(Set.of(), true);
		var first = CheckpointPlanner.travelLeg(player, destination, access);
		assertNotNull(first);
		assertEquals(new WorldPoint(1440, 9613, 1), first.departure);
		assertEquals(new WorldPoint(1440, 9602, 1), first.arrival);
		assertEquals(0, first.coins);
		var second = CheckpointPlanner.travelLeg(first.arrival, destination, access);
		assertNotNull(second);
		assertEquals(new WorldPoint(1440, 9508, 1), second.departure);
		assertEquals(new WorldPoint(1436, 3131, 0), second.arrival);
		assertEquals(0, second.coins);
		assertNull(VarlamoreTravel.leaveInterior(player, new WorldPoint(1433, 9632, 1), false));
		assertTrue(VarlamoreTravel.staysInInterior(Stop.MOON_WARDEN, player));
		assertTrue(VarlamoreTravel.staysInInterior(Stop.DAWN_KEYSTONE, player));
		assertFalse(VarlamoreTravel.staysInInterior(Stop.DAWN_TAL, player));
		assertEquals(first.cost(player, first.arrival) + second.cost(first.arrival, second.arrival)
			+ second.arrival.distanceTo2D(destination), CheckpointPlanner.distance(player, destination, access));
	}

	@Test
	void leavesTonaliBeforeTheMainlandFlightAfterClaimingTheFinalDawn()
	{
		var player = new WorldPoint(1315, 9355, 2);
		var destination = CapeCompletion.DRAYNOR_BANK;
		var observation = CheckpointPlanner.observeTravel(null, null, null, false);
		assertNull(CheckpointPlanner.travelLeg(player, destination, observation.project(Set.of(Stop.SUN_FINISH), true)));
		var access = observation.project(Set.of(Stop.SUN_FINISH, Stop.DAWN_FINISH), true);
		var lift = CheckpointPlanner.travelLeg(player, destination, access);
		assertNotNull(lift);
		assertEquals(new WorldPoint(1311, 9428, 2), lift.departure);
		assertEquals(new WorldPoint(1310, 3103, 0), lift.arrival);
		var flight = CheckpointPlanner.travelLeg(lift.arrival, destination, access);
		assertNotNull(flight);
		assertEquals("Sunrise Palace landing site", flight.location);
		assertEquals(lift.cost(player, lift.arrival) + CheckpointPlanner.distance(lift.arrival, destination, access),
			CheckpointPlanner.distance(player, destination, access));
	}

	@Test
	void routeSearchStopsAtTheNextDepthWhenItsRequestIsCancelled()
	{
		var stops = List.of(Stop.MEET_COOK, Stop.FINISH_COOK);
		var input = CheckpointPlanner.prepare(List.of(stops), Stop.MEET_COOK.destination, null, 0, 0,
			false, false, null, null, null, null, null, null, Map.of());
		var cancellationChecks = new AtomicInteger();

		assertThrows(CancellationException.class,
			() -> CheckpointPlanner.solve(input, null, () -> cancellationChecks.incrementAndGet() >= 3));
		assertEquals(3, cancellationChecks.get());
		assertEquals(stops, CheckpointPlanner.solve(input, null).stops);
	}

	@Test
	void changesFirstCheckpointWithSuppliesLocationAndPartialProgress()
	{
		var chains = LumbridgeTrip.chains(QuestState.IN_PROGRESS, QuestState.IN_PROGRESS, QuestState.FINISHED,
			0, false, false, Set.of());
		var ingredients = List.of(stack(ItemID.EGG, 1), stack(ItemID.BUCKET_MILK, 1), stack(ItemID.POT_FLOUR, 1));
		var wool = Collections.nCopies(12, stack(ItemID.BALL_OF_WOOL, 1));
		var readyCook = snapshot(ingredients, Optional.empty(), true);
		// With the empty vessels already packed, the trip can go straight to Fred and the farms.
		var woolAndVessels = new java.util.ArrayList<>(wool);
		woolAndVessels.addAll(List.of(stack(ItemID.BUCKET_EMPTY, 1), stack(ItemID.POT_EMPTY, 1)));
		var readyFred = snapshot(woolAndVessels, Optional.empty(), true);
		var castle = Stop.MEET_COOK.destination;
		var farm = Stop.HELP_FRED.destination;
		int remainingWool = LumbridgeTrip.remainingWool(QuestState.IN_PROGRESS, 9);
		assertEquals(12, remainingWool);
		assertEquals(Stop.FINISH_COOK, CheckpointPlanner.plan(chains, castle, readyCook, remainingWool,
			0, false, false, null).stops.get(0));
		assertEquals(Stop.HELP_FRED, CheckpointPlanner.plan(chains, castle, readyFred, remainingWool,
			0, false, false, null).stops.get(0));
		var both = new java.util.ArrayList<>(ingredients);
		both.addAll(wool);
		var ready = snapshot(both, Optional.empty(), false);
		assertEquals(Stop.HELP_FRED, CheckpointPlanner.plan(chains, farm, ready, remainingWool,
			0, false, false, null).stops.get(0));
		assertEquals(Stop.FINISH_COOK, CheckpointPlanner.plan(chains, castle, ready, remainingWool,
			0, false, false, null).stops.get(0));
	}

	@Test
	void resumesRuneMysteriesAndKeepsCheckpointDependenciesAfterSkip()
	{
		assertEquals(List.of(List.of(Stop.GET_PACKAGE, Stop.GET_NOTES, Stop.RETURN_NOTES)),
			LumbridgeTrip.chains(QuestState.FINISHED, QuestState.FINISHED, QuestState.IN_PROGRESS, 3, false, false, Set.of()));
		assertEquals(List.of(List.of(Stop.GET_NOTES, Stop.RETURN_NOTES)),
			LumbridgeTrip.chains(QuestState.FINISHED, QuestState.FINISHED, QuestState.IN_PROGRESS, 5, true, false, Set.of()));
		assertEquals(List.of(List.of(Stop.RETURN_NOTES)),
			LumbridgeTrip.chains(QuestState.FINISHED, QuestState.FINISHED, QuestState.IN_PROGRESS, 5, true, true,
				Set.of(Stop.GET_NOTES)));
		assertTrue(LumbridgeTrip.chains(QuestState.FINISHED, QuestState.FINISHED, QuestState.IN_PROGRESS, 4, true,
			false, Set.of(Stop.GET_NOTES)).isEmpty());
	}

	@Test
	void estimatesTheSameObjectivesFromTheFarmAgainstQuestByQuestOrder()
	{
		var chains = LumbridgeTrip.chains(QuestState.NOT_STARTED, QuestState.NOT_STARTED, QuestState.NOT_STARTED,
			0, false, false, Set.of());
		var contents = new java.util.ArrayList<>(Collections.nCopies(20, stack(ItemID.BALL_OF_WOOL, 1)));
		contents.addAll(List.of(stack(ItemID.EGG, 1), stack(ItemID.BUCKET_MILK, 1), stack(ItemID.POT_FLOUR, 1)));
		var inventory = snapshot(contents, Optional.empty(), false);
		var start = Stop.HELP_FRED.destination;
		var woven = CheckpointPlanner.plan(chains, start, inventory, 20, 0, false, false, null);
		var sequential = chains.stream().flatMap(List::stream).collect(Collectors.toList());
		assertEquals(Set.copyOf(sequential), Set.copyOf(woven.stops));
		assertEquals(Stop.HELP_FRED, woven.stops.get(0));
		assertEquals(0, woven.bankVisits);
		assertEquals(0, woven.preparation);

		// With all ingredients carried, each stop takes exactly one walking leg in this fixture.
		int baseline = 0;
		var cursor = start;
		for (Stop stop : sequential)
		{
			baseline += cursor.distanceTo2D(stop.destination);
			cursor = stop.destination;
		}
		assertTrue(woven.travel < baseline, woven.travel + " versus " + baseline);
		System.out.printf("Ready supplies replay: %d vs %d estimated tiles, 0 bank visits, 0 preparation, 0 training%n",
			woven.travel, baseline);
	}

	@Test
	void findsTheMinimumWalkingCostForEightIndependentQuestStartsAndTheSameFinish()
	{
		var starts = List.of(Stop.HERD_START, Stop.RFO_START, Stop.OBS_START, Stop.DAD_START,
			Stop.PL_START, Stop.HISTORY_START, Stop.ERNEST_START, Stop.IKOV_START);
		var origin = LumbridgeTrip.CASTLE_BANK;
		var finish = Stop.MEET_DUKE;
		var objectives = new java.util.ArrayList<>(starts);
		objectives.add(finish);
		var chains = objectives.stream().map(List::of).collect(Collectors.toList());
		var route = CheckpointPlanner.plan(chains, origin, null, 0, 0, false, false, null,
			null, null, null, Map.of(finish, Set.copyOf(starts)));

		assertEquals(Set.copyOf(objectives), Set.copyOf(route.stops));
		assertEquals(objectives.size(), route.stops.size());
		assertEquals(finish, route.stops.get(route.stops.size() - 1));
		assertEquals(0, route.bankVisits);
		assertEquals(0, route.preparation);
		int exact = minimumWalkingCost(starts, origin, finish.destination, 0);
		assertEquals(exact, route.travel, route.stops::toString);
	}

	private static int minimumWalkingCost(List<Stop> starts, WorldPoint position, WorldPoint finish, int visited)
	{
		if (Integer.bitCount(visited) == starts.size()) return position.distanceTo2D(finish);
		int minimum = Integer.MAX_VALUE;
		for (int index = 0; index < starts.size(); index++)
		{
			int flag = 1 << index;
			if ((visited & flag) != 0) continue;
			WorldPoint next = starts.get(index).destination;
			minimum = Math.min(minimum, position.distanceTo2D(next) + minimumWalkingCost(starts, next, finish, visited | flag));
		}
		return minimum;
	}

	@Test
	void advancesPastAnAlreadyCompletedCheckpointSharedByTwoChains()
	{
		var chains = List.of(List.of(Stop.MEET_COOK, Stop.FINISH_COOK),
			List.of(Stop.HELP_FRED, Stop.FINISH_COOK, Stop.MEET_DUKE));
		var route = CheckpointPlanner.plan(chains, Stop.MEET_COOK.destination, null, 0, 0, false, false, null,
			null, null, null, Map.of(Stop.HELP_FRED, Set.of(Stop.FINISH_COOK)));
		assertEquals(List.of(Stop.MEET_COOK, Stop.FINISH_COOK, Stop.HELP_FRED, Stop.MEET_DUKE), route.stops);
	}

	@Test
	void comparesWovenAndSequentialDwarvenAndDruidicRoutes()
	{
		var client = mock(Client.class);
		when(client.getAccountType()).thenReturn(AccountType.IRONMAN);
		int[] journal = {1};
		when(client.getIntStack()).thenReturn(journal);
		doAnswer(call -> {
			int id = call.getArgument(1);
			journal[0] = id == FISHING_CONTEST.getId() ? 2 : 1;
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());

		var start = DwarvenProgress.WEST_TUNNEL;
		var finish = Stop.DRUID_FINISH.destination;
		var items = snapshot(List.of(stack(ItemID.HAMMER, 1), stack(ItemID.RAW_BEEF, 1), stack(ItemID.RAW_CHICKEN, 1),
			stack(ItemID.RAW_BEAR_MEAT, 1), stack(ItemID.RAW_RAT_MEAT, 1)), Optional.empty(), true);
		var region = new RegionalRoute(client, items, start);
		var eligible = region.extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
		var chains = eligible.chains.stream().filter(chain -> chain.contains(Stop.DRUID_START) || chain.contains(Stop.CANNON_START))
			.collect(Collectors.toList());
		assertEquals(2, chains.size());

		// Force the quest-by-quest orders with dependencies so every policy uses the same per-stop packing estimates.
		var woven = CheckpointPlanner.plan(chains, start, items, 0, 0, false, false,
			null, null, null, null, null, null, region, Map.of(Stop.DRUID_FINISH, Set.of(Stop.CANNON_FINISH)));
		var cannonFirst = CheckpointPlanner.plan(chains, start, items, 0, 0, false, false,
			null, null, null, null, null, null, region, Map.of(Stop.DRUID_START, Set.of(Stop.CANNON_FINISH)));
		var ritualFirst = CheckpointPlanner.plan(chains, start, items, 0, 0, false, false,
			null, null, null, null, null, null, region, Map.of(Stop.CANNON_START, Set.of(Stop.DRUID_FINISH)));
		var access = CheckpointPlanner.observeTravel(null, null, region, false).project(ritualFirst.visited, true);
		int returnToKaqemeex = CheckpointPlanner.distance(ritualFirst.position, finish, access);

		var objectives = chains.stream().flatMap(List::stream).collect(Collectors.toSet());
		for (var route : List.of(woven, cannonFirst, ritualFirst))
		{
			assertEquals(objectives.size(), route.stops.size());
			assertEquals(objectives, Set.copyOf(route.stops));
			assertEquals(0, route.bankVisits);
			assertEquals(woven.preparation, route.preparation);
		}
		assertEquals(finish, woven.position);
		assertEquals(finish, cannonFirst.position);
		assertTrue(woven.travel < Math.min(cannonFirst.travel, ritualFirst.travel + returnToKaqemeex));
		System.out.printf("Taverley comparison: %d woven, %d Cannon first and %d Ritual first (including return); "
				+ "%d preparation, 0 bank visits and 0 training in each route%n",
			woven.travel, cannonFirst.travel, ritualFirst.travel + returnToKaqemeex, woven.preparation);
	}

	@Test
	void comparesBrimstailsRouteWithClaimingMarlosRewardBeforeStarting()
	{
		var client = mock(Client.class);
		when(client.getAccountType()).thenReturn(AccountType.IRONMAN);
		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(4);
		when(client.getSkillExperience(Skill.CONSTRUCTION)).thenReturn(Experience.getXpForLevel(5) - 30);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(46);
		when(client.getVarbitValue(QuestVarbits.QUEST_DADDYS_HOME.getId())).thenReturn(10);
		int[] journal = {2};
		when(client.getIntStack()).thenReturn(journal);
		doAnswer(call -> {
			int id = call.getArgument(1);
			journal[0] = id == DADDYS_HOME.getId() ? 0 : id == THE_EYES_OF_GLOUPHRIE.getId() ? 1 : 2;
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());

		var start = Stop.EYES_START.destination;
		var inventory = snapshot(List.of(stack(ItemID.EYEGLO_MAGIC_GLUE, 1), stack(ItemID.OAK_LOGS, 1),
			stack(ItemID.MAPLE_LOGS, 1), stack(ItemID.POH_SAW, 1), stack(ItemID.HAMMER, 1)), Optional.empty(), true);
		var region = new RegionalRoute(client, inventory, start);
		var gnome = new GnomeRoute(client, inventory, start);
		var empty = new HouseRoute.Plan(List.of(), Map.of(), Map.of());
		var available = region.extend(gnome.extend(empty, Set.of(), region.canScheduleYarloReward(Set.of())), Set.of());
		var chains = available.chains.stream().filter(chain -> chain.contains(Stop.DAD_FINISH) || chain.contains(Stop.EYES_REPORT))
			.collect(Collectors.toList());
		assertEquals(2, chains.size());
		assertEquals(Set.of(Stop.DAD_FINISH), available.requires.get(Stop.EYES_REPAIR));
		assertFalse(available.skillGaps.stream().anyMatch(gap -> gap.getCheckpoint().quest == THE_EYES_OF_GLOUPHRIE));
		var sequentialGates = Map.of(Stop.EYES_START, Set.of(Stop.DAD_FINISH), Stop.EYES_REPAIR, Set.of(Stop.DAD_FINISH));
		var woven = CheckpointPlanner.plan(chains, start, inventory, 0, 0, false, false,
			null, null, null, null, null, gnome, region, available.requires);
		var sequential = CheckpointPlanner.plan(chains, start, inventory, 0, 0, false, false,
			null, null, null, null, null, gnome, region, sequentialGates);

		var objectives = chains.stream().flatMap(List::stream).collect(Collectors.toSet());
		for (var route : List.of(woven, sequential))
		{
			assertEquals(objectives, Set.copyOf(route.stops));
			assertEquals(objectives.size(), route.stops.size());
			assertTrue(route.stops.indexOf(Stop.DAD_FINISH) < route.stops.indexOf(Stop.EYES_REPAIR));
			assertEquals(Stop.EYES_REPORT.destination, route.position);
			assertEquals(0, route.bankVisits);
		}
		assertEquals(Stop.DAD_FINISH, sequential.stops.get(0));
		assertEquals(sequential.preparation, woven.preparation);
		assertTrue(woven.travel <= sequential.travel, () -> woven.travel + " versus " + sequential.travel);
		System.out.printf("Brimstail comparison: %d woven (%s first) and %d sequential travel, %d preparation each, 0 bank visits and 0 training%n",
			woven.travel, woven.stops.get(0), sequential.travel, woven.preparation);
	}

	@Test
	void comparesArdougneErrandsBeforeReturningToTheSameCave()
	{
		var valves = List.of(Stop.HC_WEST, Stop.HC_BRIDGE, Stop.HC_EAST, Stop.HC_ZOO, Stop.HC_MONASTERY);
		var finish = Stop.HC_CAVE_VISIT;
		var start = finish.destination;
		var errands = List.of(Stop.BIO_JERICO, Stop.BIO_BIRDS);
		var chains = new java.util.ArrayList<List<Stop>>();
		valves.forEach(valve -> chains.add(List.of(valve)));
		chains.add(errands);
		chains.add(List.of(finish));
		var objectives = chains.stream().flatMap(List::stream).collect(Collectors.toSet());
		var beforeCave = new java.util.HashSet<>(objectives);
		beforeCave.remove(finish);
		var wovenGates = Map.of(finish, Set.copyOf(beforeCave));
		var valvesFirst = Map.of(finish, Set.copyOf(beforeCave), Stop.BIO_JERICO, Set.copyOf(valves));
		var couriersFirst = new java.util.HashMap<>(wovenGates);
		valves.forEach(valve -> couriersFirst.put(valve, Set.of(Stop.BIO_BIRDS)));
		// The Biohazard errands obtain and use their supplies locally. All three orders end at the cave.
		var supplies = snapshot(List.of(), Optional.empty(), true);
		var woven = CheckpointPlanner.plan(chains, start, supplies, 0, 0, false, false, null, null, null, null, wovenGates);
		var valvesThenBirds = CheckpointPlanner.plan(chains, start, supplies, 0, 0, false, false, null, null, null, null, valvesFirst);
		var birdsThenValves = CheckpointPlanner.plan(chains, start, supplies, 0, 0, false, false, null, null, null, null, couriersFirst);
		for (var route : List.of(woven, valvesThenBirds, birdsThenValves))
		{
			assertEquals(objectives.size(), route.stops.size());
			assertEquals(objectives, Set.copyOf(route.stops));
			assertEquals(finish, route.stops.get(route.stops.size() - 1));
			assertEquals(0, route.bankVisits);
			assertEquals(0, route.preparation);
		}
		assertEquals(woven.position, valvesThenBirds.position);
		assertEquals(woven.position, birdsThenValves.position);
		assertTrue(woven.travel < Math.min(valvesThenBirds.travel, birdsThenValves.travel),
			() -> woven.travel + " vs " + valvesThenBirds.travel + " and " + birdsThenValves.travel);
		System.out.printf("Ardougne comparison: %d woven, %d valves first, %d Biohazard first; zero bank visits, preparation or training%n",
			woven.travel, valvesThenBirds.travel, birdsThenValves.travel);
	}

	@Test
	void reusingTheFeudCamelStopAvoidsASecondDesertCrossing()
	{
		var bank = new WorldPoint(3308, 3121, 0);
		var camelPen = Stop.FEUD_DUNG.destination;
		assertEquals(camelPen, Stop.ARM_DUNG_DESERT.destination);
		// Both accounts use the same walking route and keep five coins available for each entry.
		// They end back at Shantay bank with three filled buckets for My Arm’s patch.
		var funds = new TripSupplies.Stack(ItemID.COINS, 5, false);
		var desert = DesertTravel.observe(mock(Client.class), snapshot(List.of(funds), Optional.empty(), true), true);
		var outbound = desert.firstLeg(bank, camelPen, true);
		var inbound = desert.firstLeg(camelPen, bank, true);
		assertNotNull(outbound);
		assertNotNull(inbound);
		assertEquals(5, outbound.coins);
		assertEquals(0, inbound.coins);
		int roundTrip = desert.cost(bank, camelPen, outbound, true) + desert.cost(camelPen, bank, inbound, true);
		assertEquals(334, roundTrip);
		System.out.printf("Pollnivneach comparison: %d travel units with shared gathering, %d on two separate trips%n",
			roundTrip, 2 * roundTrip);
	}

	@Test
	void distinguishesLiveBankUnopenedAndClosedBank()
	{
		var bank = List.of(stack(ItemID.BALL_OF_WOOL, 20), stack(ItemID.EGG, 1),
			stack(ItemID.BUCKET_MILK, 1), stack(ItemID.POT_FLOUR, 1));
		var fresh = TripSupplies.pack(snapshot(List.of(), Optional.of(bank), false), 20, true, 0);
		assertTrue(fresh.bankConfirmed);
		assertTrue(fresh.withdrawals.contains("Withdraw 20 × ball of wool (unnoted)"));
		assertTrue(fresh.withdrawals.contains("Withdraw 1 × egg (unnoted)"));
		assertEquals(0, fresh.leaveFree);
		var unknown = TripSupplies.pack(snapshot(List.of(), Optional.empty(), false), 20, true, 0);
		assertFalse(unknown.bankConfirmed);
		assertTrue(unknown.withdrawals.isEmpty());
		assertTrue(contains(unknown, TripSupplies.Action.OBTAIN, ItemID.WOOL, 20));
		assertEquals(21, unknown.leaveFree);
		var knownEmpty = TripSupplies.pack(snapshot(List.of(), Optional.of(List.of()), false), 20, true, 0);
		assertTrue(knownEmpty.bankConfirmed);
	}

	@Test
	void notedWoolStillOccupiesASlotAndEquipmentIsSeparate()
	{
		var inv = List.of(new TripSupplies.Stack(ItemID.BALL_OF_WOOL, 20, true), stack(ItemID.COINS, 600));
		var equipment = Collections.nCopies(11, stack(ItemID.RUNE_FULL_HELM, 1));
		var data = new TripSupplies.Snapshot(inv, equipment, Optional.empty(), true);
		var pack = TripSupplies.pack(data, 20, true, 0);
		assertEquals(21, pack.leaveFree);
		assertEquals(0, pack.deposit);
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getAction() == TripSupplies.Action.BUY));
		assertTrue(contains(pack, TripSupplies.Action.OBTAIN, ItemID.WOOL, 20));
	}

	@Test
	void accountsForPeakWhenWoolIsConsumedBeforeFlourAndMilk()
	{
		var nearlyFull = Collections.nCopies(12, stack(ItemID.LOGS, 1));
		var overfull = TripSupplies.pack(snapshot(nearlyFull, Optional.empty(), false), 20, true, 0);
		assertEquals(5, overfull.deposit);
		assertEquals(21, overfull.leaveFree);
		var later = TripSupplies.pack(snapshot(nearlyFull, Optional.empty(), false), 0, true,
			TripSupplies.EGG_DELIVERED | TripSupplies.MILK_DELIVERED);
		assertEquals(0, later.deposit);
		assertTrue(later.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.EGG || entry.getItemId() == ItemID.BUCKET_MILK));
	}

	@Test
	void theSameTwoQuestsCanUseOnePreparationInEitherOrder()
	{
		var bank = List.of(stack(ItemID.BALL_OF_WOOL, 20), stack(ItemID.BUCKET_MILK, 1),
			stack(ItemID.POT_FLOUR, 1));
		var departure = TripSupplies.pack(snapshot(List.of(), Optional.of(bank), false), 20, true, 0);
		assertEquals(0, departure.deposit);
		assertTrue(contains(departure, TripSupplies.Action.OBTAIN, ItemID.EGG, 1));

		// Compare Cook → Fred → Cook with Cook → Cook → Fred. Both start with the same single withdrawal.
		for (var order : List.of(List.of(Stop.MEET_COOK, Stop.HELP_FRED, Stop.FINISH_COOK),
			List.of(Stop.MEET_COOK, Stop.FINISH_COOK, Stop.HELP_FRED)))
		{
			var inventory = new java.util.ArrayList<>(bank);
			for (Stop stop : order)
			{
				if (stop == Stop.FINISH_COOK)
				{
					inventory.add(stack(ItemID.EGG, 1));
					assertTrue(snapshot(inventory, Optional.empty(), false).hasAllIngredients(0));
					inventory.removeIf(item -> item.itemId != ItemID.BALL_OF_WOOL && item.itemId != ItemID.COINS);
				}
				else if (stop == Stop.HELP_FRED)
				{
					assertEquals(20, snapshot(inventory, Optional.empty(), false).carried(ItemID.BALL_OF_WOOL));
					inventory.removeIf(item -> item.itemId == ItemID.BALL_OF_WOOL);
					inventory.add(stack(ItemID.COINS, 300));
				}
			}
			assertEquals(1, inventory.size());
			assertEquals(ItemID.COINS, inventory.get(0).itemId);
		}
	}

	@Test
	void eligibleMoonsUnlocksShadowsAndApproachesGlouphrieAtTheLevel52Floor()
	{
		var xp = characterExperience(52);
		// Moons' Fishing award can satisfy a second Shadows gate as well as Slayer.
		xp.put(Skill.FISHING, Experience.getXpForLevel(45) - 4_000);
		var completed = Set.of(CHILDREN_OF_THE_SUN, TWILIGHTS_PROMISE, A_PORCINE_OF_INTEREST, X_MARKS_THE_SPOT,
			THE_EYES_OF_GLOUPHRIE, THE_GRAND_TREE, TREE_GNOME_VILLAGE, WATERFALL_QUEST);
		var result = SlayerForecast.forecast(xp, completed, false);
		assertEquals(List.of(PERILOUS_MOON, SHADOWS_OF_CUSTODIA, THE_HEART_OF_DARKNESS),
			result.order.stream().map(source -> source.quest).collect(Collectors.toList()));
		assertEquals(Experience.getXpForLevel(52), result.confirmed);
		assertEquals(result.confirmed + 58_000, result.projected);
		assertEquals(2_380, result.trainingXp());
		assertTrue(result.otherPathGatesMet);
	}

	@Test
	void secondCharacterDoesNotGetCompletedOrSelfUnlockingRewards()
	{
		var xp = characterExperience(53);
		var completed = Set.of(CHILDREN_OF_THE_SUN, PERILOUS_MOON, THE_HEART_OF_DARKNESS, A_PORCINE_OF_INTEREST);
		var result = SlayerForecast.forecast(xp, completed, true);
		assertEquals(List.of(X_MARKS_THE_SPOT), result.order.stream().map(s -> s.quest).collect(Collectors.toList()));
		assertEquals(result.confirmed + 300, result.projected);
		assertTrue(result.trainingXp() > 2_380);
		assertFalse(result.otherPathGatesMet);
	}

	private static EnumMap<Skill, Integer> characterExperience(int slayer)
	{
		var result = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : Skill.values())
		{
			result.put(skill, Experience.getXpForLevel(60));
		}
		result.put(Skill.SLAYER, Experience.getXpForLevel(slayer));
		return result;
	}

	private static boolean contains(TripSupplies.Pack pack, TripSupplies.Action action, int id, int quantity)
	{
		return pack.entries.stream().anyMatch(entry -> entry.getAction() == action
			&& entry.getItemId() == id && entry.getQuantity() == quantity);
	}

	private static TripSupplies.Stack stack(int id, int qty)
	{
		return new TripSupplies.Stack(id, qty, false);
	}

	private static TripSupplies.Snapshot snapshot(List<TripSupplies.Stack> inv,
		Optional<List<TripSupplies.Stack>> bank, boolean iron)
	{
		return new TripSupplies.Snapshot(inv, List.of(), bank, iron);
	}
}
