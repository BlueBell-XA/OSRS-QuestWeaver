package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.helpers.miniquests.hisfaithfulservants.BarrowsBrother;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.QuestHelperConfig;
import com.questhelper.helpers.quests.murdermystery.MurderMystery;
import com.questhelper.helpers.quests.legendsquest.LegendsQuest.PlanningProgress;
import com.questhelper.helpers.quests.ragandboneman.RagBoneGroups;
import com.questhelper.helpers.quests.ragandboneman.RagBoneState;
import com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials;
import com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials.PlanningEvidence;
import com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials.Trial;
import com.questhelper.helpers.quests.murdermystery.MurderMystery.Evidence;
import com.questhelper.questinfo.QuestVarPlayer;
import com.questhelper.questinfo.QuestVarbits;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.Experience;
import net.runelite.api.GameObject;
import net.runelite.api.Scene;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import org.junit.jupiter.api.Test;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RegionalRouteTest
{
	private final Client client = mock(Client.class);
	private final Map<QuestHelperQuest, Integer> statuses = new EnumMap<>(QuestHelperQuest.class);

	RegionalRouteTest()
	{
		int[] stack = new int[1];
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			int id = call.getArgument(1, Integer.class);
			stack[0] = statuses.entrySet().stream().filter(entry -> entry.getKey().getId() == id)
				.mapToInt(Map.Entry::getValue).findFirst().orElse(2);
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(60);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(60);
		when(client.getSkillExperience(any(Skill.class))).thenReturn(Experience.getXpForLevel(60));
		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
	}

	@Test
	void sheepShearerProjectsTheGettingAheadCraftingGateUntilXpIsObserved()
	{
		statuses.put(GETTING_AHEAD, 1);
		statuses.put(SHEEP_SHEARER, 0);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(29);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(30) - 100);
		var route = new RegionalRoute(client, null, GA_START.destination);
		assertTrue(route.extend(empty(), Set.of()).blocked.containsKey(GA_START));

		var wool = new HouseRoute.Plan(List.of(List.of(HELP_FRED)), Map.of(), Map.of());
		var projected = route.extend(wool, Set.of());
		assertEquals(Set.of(HELP_FRED), projected.requires.get(GA_START));
		assertFalse(projected.blocked.containsKey(GA_START));

		statuses.put(SHEEP_SHEARER, 2);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(30);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(30) + 50);
		var observed = new RegionalRoute(client, null, GA_START.destination).extend(empty(), Set.of());
		assertFalse(observed.requires.containsKey(GA_START));
		assertTrue(observed.chains.stream().anyMatch(chain -> chain.get(0) == GA_START));
	}

	@Test
	void fallenGraceKeepsBoatEntryAndSkipsAlreadyDefeatedTrolls()
	{
		statuses.put(FALLEN_FROM_GRACE, 0);
		when(client.getVarbitValue(VarbitID.FFG)).thenReturn(11);
		var core = new TripSupplies.Snapshot(List.of(stack(ItemID.SUNSTONE_CORE)), List.of(), Optional.empty(), true);
		var coast = new RegionalRoute(client, core, FFG_CAVERN.destination);
		assertEquals(FFG_CAVERN, coast.fallenGrace.remaining().get(0));
		assertTrue(coast.fallenGrace.remaining().contains(FFG_TROLLS));
		when(client.getVarbitValue(VarbitID.FFG_TROLLS_KILLED)).thenReturn(1);
		var cavern = new RegionalRoute(client, core, FFG_TROLL_REPORT.destination);
		assertEquals(List.of(FFG_TROLL_REPORT, FFG_GOLEM, FFG_REPAIR), cavern.fallenGrace.remaining().subList(0, 3));
		assertFalse(cavern.fallenGrace.remaining().contains(FFG_TROLLS));
	}

	@Test
	void fallenGraceKeepsAnObservedStaircaseUnlockAcrossReentry()
	{
		statuses.put(FALLEN_FROM_GRACE, 0);
		when(client.getVarbitValue(VarbitID.FFG)).thenReturn(16);
		when(client.getVarbitValue(VarbitID.FFG_KEY_USED)).thenReturn(1);
		var entry = new RegionalRoute(client, null, FFG_GOLEM.destination);
		assertEquals(List.of(FFG_STAIRS, FFG_ANGEL, FFG_BODY, FFG_LETTER, FFG_FINISH), entry.fallenGrace.remaining());
		when(client.getVarbitValue(VarbitID.FFG)).thenReturn(18);
		var note = new TripSupplies.Snapshot(List.of(stack(ItemID.FFG_FINAL_NOTE)), List.of(), Optional.empty(), false);
		var exit = new RegionalRoute(client, note, FFG_BODY.destination);
		assertEquals(List.of(FFG_LETTER, FFG_FINISH), exit.fallenGrace.remaining());
	}

	@Test
	void grimTalesPreservesTheSecondPotionAcrossTheMouseSection()
	{
		statuses.put(GRIM_TALES, 0);
		when(client.getVarbitValue(VarbitID.GRIM_QUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.GRIM_DWARFQUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.GRIM_GIVEN_FEATHER)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.GRIM_PIANO_USED)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.GRIM_TURNIP), stack(ItemID.TARROMINVIAL),
			stack(ItemID.GRIM_SHRINKING_POTION)), List.of(), Optional.empty(), true);
		var before = new RegionalRoute(client, supplies, GRIM_PIANO.destination);
		assertEquals(1, before.grim.potionsNeeded);
		assertEquals(GRIM_BREW, before.grim.remaining().get(0));
		assertTrue(TripSupplies.regionalPack(supplies, GRIM_BREW, before).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.TARROMINVIAL && e.getQuantity() == 1));
		var inside = new RegionalRoute(client, supplies, GRIM_MOUSE.destination);
		assertEquals(0, inside.grim.potionsNeeded);
		assertEquals(GRIM_MOUSE, inside.grim.remaining().get(0));
	}

	@Test
	void grimTalesAcceptsTheCurrentWoodcuttingBoostAndSkipsWateredBeans()
	{
		statuses.put(GRIM_TALES, 0);
		when(client.getVarbitValue(VarbitID.GRIM_QUEST)).thenReturn(30);
		when(client.getVarbitValue(VarbitID.GRIM_STALK_STATE)).thenReturn(2);
		var climbing = new RegionalRoute(client, null, GRIM_CLOUD.destination);
		assertEquals(GRIM_CLOUD, climbing.grim.remaining().get(0));
		when(client.getVarbitValue(VarbitID.GRIM_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.GRIM_STALK_STATE)).thenReturn(3);
		when(client.getRealSkillLevel(Skill.WOODCUTTING)).thenReturn(68);
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(71);
		var boosted = new RegionalRoute(client, null, GRIM_CHOP.destination);
		assertTrue(boosted.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == GRIM_CHOP));
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(68);
		var expired = new RegionalRoute(client, null, GRIM_CHOP.destination);
		assertFalse(expired.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == GRIM_CHOP));
	}

	@Test
	void grimTalesReplacesLostOglerootWithoutReturningToThePiano()
	{
		statuses.put(GRIM_TALES, 0);
		when(client.getVarbitValue(VarbitID.GRIM_QUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.GRIM_GIVEN_FEATHER)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.GRIM_DWARFQUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.GRIM_HEAD_FOUND)).thenReturn(1);
		var partial = new TripSupplies.Snapshot(List.of(stack(ItemID.GRIM_TURNIP)), List.of(), Optional.empty(), true);
		var firstVisit = new RegionalRoute(client, partial, GRIM_ROOT.destination);
		assertEquals(List.of(GRIM_ROOT, GRIM_BREW, GRIM_SHRINK), firstVisit.grim.remaining().subList(0, 3));
		assertTrue(TripSupplies.regionalPack(partial, GRIM_ROOT, firstVisit).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.GRIM_TURNIP && entry.getQuantity() == 1
				&& entry.getAction() == TripSupplies.Action.OBTAIN));

		when(client.getVarbitValue(VarbitID.GRIM_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.GRIM_STALK_STATE)).thenReturn(2);
		var afterLoss = new RegionalRoute(client, null, GRIM_SHRINK_BEAN.destination);
		assertEquals(List.of(GRIM_ROOT, GRIM_BREW, GRIM_SHRINK_BEAN, GRIM_CHOP, GRIM_FINISH), afterLoss.grim.remaining());
		var replacement = new RegionalRoute(client, partial, GRIM_ROOT.destination);
		assertEquals(List.of(GRIM_BREW, GRIM_SHRINK_BEAN, GRIM_CHOP, GRIM_FINISH), replacement.grim.remaining());
	}

	@Test
	void taiTrioUsesTheJournalToSkipHandedInSupplies()
	{
		when(client.macroExpand(anyString())).thenAnswer(call -> call.getArgument(0));
		var title = mock(Widget.class);
		when(title.getText()).thenReturn("Tai Bwo Wannai Trio");
		when(client.getWidget(InterfaceID.Questjournal.TITLE >>> 16, InterfaceID.Questjournal.TITLE & 65535)).thenReturn(title);
		var journal = mock(Widget.class);
		when(journal.getText()).thenReturn("<str>He has successfully caught a Karambwan.<br>"
			+ "<str>Tamayu has slain the Shaikahan!<br><str>I have given him sliced banana in Karamja rum.");
		when(journal.getStaticChildren()).thenReturn(new Widget[0]);
		when(client.getWidget(InterfaceID.Questjournal.TEXTLAYER >>> 16, InterfaceID.Questjournal.TEXTLAYER & 65535)).thenReturn(journal);
		var trio = new TaiTrioProgress(client, null, 3, id -> id == ItemID.TBWT_KARAMBWAN_VESSEL_LOADED_WITH_KARAMBWANJI ? 1 : 0, true);
		assertFalse(trio.remaining().contains(TRIO_JOURNAL));
		assertFalse(trio.remaining().contains(TRIO_HUNT));
		assertFalse(trio.remaining().contains(TRIO_RUM));
		assertTrue(trio.remaining().contains(TRIO_TINSAY));
	}

	@Test
	void taiTrioSeparatesTheFirstVesselFromTheResearchRequest()
	{
		statuses.put(TAI_BWO_WANNAI_TRIO, 0);
		when(client.getVarpValue(VarPlayerID.TBWT_MAIN)).thenReturn(3);
		when(client.macroExpand(anyString())).thenAnswer(call -> call.getArgument(0));
		var title = mock(Widget.class);
		when(title.getText()).thenReturn("Tai Bwo Wannai Trio");
		when(client.getWidget(InterfaceID.Questjournal.TITLE >>> 16, InterfaceID.Questjournal.TITLE & 65535)).thenReturn(title);
		var journal = mock(Widget.class);
		when(journal.getText()).thenReturn("to <col=800000>Tinsay<col=000080> and retrieve");
		when(journal.getStaticChildren()).thenReturn(new Widget[0]);
		when(client.getWidget(InterfaceID.Questjournal.TEXTLAYER >>> 16, InterfaceID.Questjournal.TEXTLAYER & 65535)).thenReturn(journal);
		var vessels = new TripSupplies.Snapshot(List.of(stack(ItemID.TBWT_KARAMBWAN_VESSEL),
			stack(ItemID.TBWT_KARAMBWAN_VESSEL_LOADED_WITH_KARAMBWANJI)), List.of(), Optional.empty(), true);
		var before = new RegionalRoute(client, vessels, TRIO_TIADECHE.destination);
		assertTrue(before.taiTrio.remaining().contains(TRIO_TIADECHE));
		assertFalse(before.taiTrio.remaining().contains(TRIO_FISH));
		assertEquals(2, TripSupplies.regionalPack(vessels, TRIO_TIADECHE, before).entries.stream()
			.filter(entry -> entry.getAction() == TripSupplies.Action.KEEP && entry.getQuantity() == 1).count());
		assertFalse(TripSupplies.regionalPack(vessels, TRIO_TIADECHE, before).entries.stream()
			.anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN));
		var twoEmpty = new TripSupplies.Snapshot(List.of(stack(ItemID.TBWT_KARAMBWAN_VESSEL),
			stack(ItemID.TBWT_KARAMBWAN_VESSEL)), List.of(), Optional.empty(), true);
		var noBait = new RegionalRoute(client, twoEmpty, TRIO_TIADECHE.destination);
		assertEquals(List.of(TRIO_BAIT, TRIO_TIADECHE), noBait.taiTrio.remaining().subList(0, 2));
		var missing = TripSupplies.regionalPack(twoEmpty, TRIO_TIADECHE, noBait).entries.stream()
			.filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN).collect(java.util.stream.Collectors.toList());
		assertEquals(1, missing.size());
		assertEquals(ItemID.TBWT_RAW_KARAMBWANJI, missing.get(0).getItemId());

		when(journal.getText()).thenReturn("<str>He has successfully caught a Karambwan.");
		var spare = new TripSupplies.Snapshot(List.of(stack(ItemID.TBWT_KARAMBWAN_VESSEL)), List.of(), Optional.empty(), true);
		var after = new RegionalRoute(client, spare, TRIO_TIADECHE.destination);
		assertTrue(after.taiTrio.remaining().contains(TRIO_TIADECHE));
		assertTrue(after.taiTrio.remaining().contains(TRIO_FISH));
		assertTrue(TripSupplies.regionalPack(spare, TRIO_TIADECHE, after).entries.isEmpty());
	}

	@Test
	void taiTrioUsesAFurnaceBelowBaseFiremakingAndOnlyGatesAnIronReplacementFish()
	{
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(29);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(31);
		var iron = new TaiTrioProgress(client, null, 3, id -> id == ItemID.TBWT_BURNT_KARAMBWAN ? 1 : 0, true);
		assertTrue(iron.remaining().contains(TRIO_FURNACE));
		assertFalse(iron.remaining().contains(TRIO_BURN));
		assertTrue(iron.remaining().contains(TRIO_FISH));
		assertEquals(Map.of(Skill.FISHING, 65), TaiTrioProgress.skills(TRIO_FISH));
		var standard = new TaiTrioProgress(client, null, 3, id -> id == ItemID.TBWT_BURNT_KARAMBWAN ? 1 : 0, false);
		assertFalse(standard.remaining().contains(TRIO_FISH));
		assertTrue(standard.remaining().contains(TRIO_POISON));
		assertEquals(List.of(TRIO_FINISH), new TaiTrioProgress(client, null, 4, id -> 0, true).remaining());
	}

	@Test
	void taiTrioShowsTheBaseCookingRequirementAtTheKarambwanStep()
	{
		statuses.put(TAI_BWO_WANNAI_TRIO, 0);
		when(client.getVarpValue(VarPlayerID.TBWT_MAIN)).thenReturn(3);
		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(29);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(31);
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(Experience.getXpForLevel(29));
		var plan = new RegionalRoute(client, null, TRIO_POISON.destination).extend(empty(), Set.of());
		int missingXp = Experience.getXpForLevel(30) - Experience.getXpForLevel(29);
		assertEquals("Have base Cooking 30 for this checkpoint. " + missingXp + " XP after scheduled rewards.",
			plan.blocked.get(TRIO_POISON));
		assertFalse(plan.chains.stream().anyMatch(chain -> chain.contains(TRIO_POISON)));
	}

	@Test
	void taiTrioFairyRingApproachAccountsForTheSeaAndTheStairs()
	{
		var access = new FairyTravel.Access(true, true, false, false);
		var from = new WorldPoint(3058, 3311, 0);
		var to = TRIO_START.destination;
		assertEquals(1, to.getPlane());
		var inbound = FairyTravel.best(from, to, access);
		assertNotNull(inbound);
		assertEquals(new WorldPoint(2801, 3003, 0), inbound.arrival);
		var outbound = FairyTravel.best(to, from, access);
		assertNotNull(outbound);
		assertEquals(inbound.arrival, outbound.departure);
		assertFalse(KaramjaTravel.island(outbound.arrival));
	}

	@Test
	void gettingAheadLeavesTheCaveBeforeTheReportAndSkipsOwnedMaterials()
	{
		statuses.put(GETTING_AHEAD, 0);
		when(client.getVarbitValue(VarbitID.GA)).thenReturn(14);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.SOFTCLAY), stack(ItemID.WOODPLANK),
			stack(ItemID.WOODPLANK)), List.of(), Optional.empty(), true);
		var cave = new RegionalRoute(client, supplies, GA_FIGHT.destination);
		assertEquals(List.of(GA_EXIT, GA_REPORT, GA_MARY_PLAN, GA_SHAPE), cave.gettingAhead.remaining().subList(0, 4));
		assertEquals(GA_EXIT, cave.interiorStop(cave.extend(empty(), Set.of()).chains));
	}

	@Test
	void gettingAheadUsesCostumeNeedleAndOnlyTheOutstandingNails()
	{
		statuses.put(GETTING_AHEAD, 0);
		when(client.getVarbitValue(VarbitID.GA)).thenReturn(22);
		var fur = new TripSupplies.Snapshot(List.of(stack(ItemID.GA_CLAYHEAD), stack(ItemID.COSTUMENEEDLE),
			stack(ItemID.GREY_WOLF_FUR)), List.of(), Optional.empty(), true);
		var sewing = TripSupplies.regionalPack(fur, GA_FUR, new RegionalRoute(client, fur, GA_FUR.destination));
		assertTrue(sewing.entries.stream().allMatch(entry -> entry.getAction() == TripSupplies.Action.KEEP));
		assertFalse(sewing.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.THREAD));

		when(client.getVarbitValue(VarbitID.GA)).thenReturn(30);
		var mount = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.NAILS_IRON, 3, false),
			stack(ItemID.GA_BLOODHEAD), stack(ItemID.WOODPLANK), stack(ItemID.WOODPLANK), stack(ItemID.HAMMER),
			stack(ItemID.POH_SAW)), List.of(), Optional.empty(), true);
		var plan = TripSupplies.regionalPack(mount, GA_MOUNT, new RegionalRoute(client, mount, GA_MOUNT.destination));
		assertEquals(3, plan.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
			&& entry.getItemId() == ItemID.NAILS_IRON).findFirst().orElseThrow().getQuantity());
	}

	@Test
	void mudfootRejoinsTheCurrentFollowerAndRunsOnAFreeWorld()
	{
		statuses.put(MUDFOOTS_BIG_ADVENTURE, 0);
		when(client.getVarbitValue(VarbitID.MBA)).thenReturn(16);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var missing = new RegionalRoute(client, bag, MBA_WINDMILL.destination, false);
		assertTrue(missing.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == MBA_WINDMILL));
		when(client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(NpcID.MBA_MUDFOOT_FOLLOWER_SPEAR << 16);
		var ready = new RegionalRoute(client, bag, MBA_MAGE.destination, false);
		assertEquals(MBA_MAGE, ready.mudfoot.remaining().get(0));
		assertFalse(ready.mudfoot.remaining().contains(MBA_RANGER));
		assertEquals(3, TripSupplies.regionalPack(bag, MBA_MAGE, ready).leaveFree);
	}

	@Test
	void mudfootPlansTheFourLampSlotsAndRemovesTheStopWhenTheLampsAreSpent()
	{
		statuses.put(MUDFOOTS_BIG_ADVENTURE, 0);
		when(client.getVarbitValue(VarbitID.MBA)).thenReturn(30);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var before = new RegionalRoute(client, bag, MBA_FINISH.destination, false);
		assertEquals(List.of(MBA_FINISH), before.mudfoot.remaining());
		assertEquals(5, TripSupplies.regionalPack(bag, MBA_FINISH, before).leaveFree);
		var coins = new TripSupplies.Snapshot(List.of(stack(ItemID.COINS)), List.of(), Optional.empty(), true);
		assertEquals(4, TripSupplies.regionalPack(coins, MBA_FINISH, before).leaveFree);
		statuses.put(MUDFOOTS_BIG_ADVENTURE, 2);
		var lamps = new TripSupplies.Snapshot(List.of(stack(ItemID.MBA_LAMP)), List.of(), Optional.empty(), true);
		var carried = new RegionalRoute(client, lamps, MBA_FINISH.destination, false).extend(empty(), Set.of());
		assertTrue(carried.chains.contains(List.of(MBA_LAMPS)));
		var spent = new RegionalRoute(client, bag, MBA_FINISH.destination, false).extend(empty(), Set.of());
		assertFalse(spent.chains.contains(List.of(MBA_LAMPS)));
	}

	@Test
	void writingOnTheWallSkipsInspectedFurnitureAndRecoversFromThePrisonCell()
	{
		statuses.put(THE_WRITINGS_ON_THE_WALL, 0);
		when(client.getVarbitValue(VarbitID.WOTW)).thenReturn(30);
		for (int bit : List.of(VarbitID.WOTW_PISCARILIUS_HEAD, VarbitID.WOTW_PISCARILIUS_TORSO, VarbitID.WOTW_PISCARILIUS_FEET,
			VarbitID.WOTW_PISCARILIUS_BLOOD, VarbitID.WOTW_PISCARILIUS_DAGGER))
			when(client.getVarbitValue(bit)).thenReturn(1);
		var house = new RegionalRoute(client, null, WOTW_PISC_UPPER.destination);
		assertEquals(List.of(WOTW_PISC_UPPER, WOTW_PISC_REPORT, WOTW_SHAY_TENT), house.writing.remaining().subList(0, 3));
		when(client.getVarbitValue(VarbitID.WOTW)).thenReturn(34);
		var cell = new RegionalRoute(client, null, WOTW_EXIT_CELL.destination);
		assertEquals(List.of(WOTW_EXIT_CELL, WOTW_SHAY_TENT), cell.writing.remaining().subList(0, 2));
	}

	@Test
	void writingOnTheWallRoutesToTheHideoutAndResumesInsideIt()
	{
		statuses.put(THE_WRITINGS_ON_THE_WALL, 0);
		when(client.getVarbitValue(VarbitID.WOTW)).thenReturn(42);
		var island = new RegionalRoute(client, null, WOTW_ISLAND.destination);
		assertEquals(WOTW_ISLAND, island.writing.remaining().get(0));
		var hideout = new RegionalRoute(client, null, WOTW_HIDEOUT.destination);
		assertEquals(List.of(WOTW_HIDEOUT, WOTW_FINISH), hideout.writing.remaining());
		assertEquals(WOTW_HIDEOUT, hideout.interiorStop(hideout.extend(empty(), Set.of()).chains));
	}

	@Test
	void newLeafResumesTheStewWithOnlyTheMissingServing()
	{
		statuses.put(A_NEW_LEAF, 0);
		when(client.getVarbitValue(VarbitID.ANL)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.FARMGUILD_CONTRACT_COUNT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ANL_STEW_STATE)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.ANL_STEW_TOLD_WHO_TO_DELIVER_TO)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ANL_STEW_GIVEN_JANE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ANL_STEW_GIVEN_KONAR)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.ANL_PERFECT_STEW)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, LEAF_FILL.destination);
		assertEquals(List.of(LEAF_FILL, LEAF_SERGEANT, LEAF_MARY, LEAF_STEW_REPORT), route.leaf.remaining().subList(0, 4));
		assertTrue(TripSupplies.regionalPack(items, LEAF_FILL, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.BOWL_EMPTY && entry.getQuantity() == 1));
	}

	@Test
	void newLeafSeparatesTheContractFromInstantStewGrowth()
	{
		statuses.put(A_NEW_LEAF, 0);
		when(client.getVarbitValue(VarbitID.ANL)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.ANL_STEW_STATE)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.ANL_TOLD_TO_GET_BOOK)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FARMGUILD_CONTRACT_TYPE)).thenReturn(1);
		var working = new RegionalRoute(client, null, LEAF_BOOK.destination);
		assertEquals(List.of(LEAF_CONTRACT_WORK, LEAF_CONTRACT_TURN, LEAF_BOOK), working.leaf.remaining().subList(0, 3));
		when(client.getVarbitValue(VarbitID.FARMGUILD_CONTRACT_COMPLETE)).thenReturn(1);
		assertEquals(LEAF_CONTRACT_TURN, new RegionalRoute(client, null, LEAF_BOOK.destination).leaf.remaining().get(0));
		when(client.getVarbitValue(VarbitID.FARMGUILD_CONTRACT_COUNT)).thenReturn(1);
		assertEquals(LEAF_BOOK, new RegionalRoute(client, null, LEAF_BOOK.destination).leaf.remaining().get(0));
	}

	@Test
	void newLeafSkipsPlacedSpiesAndOnlySchedulesAnUnusedCarriedLamp()
	{
		statuses.put(A_NEW_LEAF, 0);
		when(client.getVarbitValue(VarbitID.ANL)).thenReturn(35);
		when(client.getVarbitValue(VarbitID.ANL_STEW_STATE)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.ANL_SPY_1_PLACED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ANL_SPY_3_PLACED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ANL_SPY_5_PLACED)).thenReturn(1);
		var spies = new TripSupplies.Snapshot(List.of(stack(ItemID.ANL_SPROUT_SPY), stack(ItemID.ANL_SPROUT_SPY)),
			List.of(), Optional.empty(), false);
		assertEquals(List.of(LEAF_HOSIDIUS, LEAF_PHASMATYS, LEAF_SPIES_REPORT),
			new RegionalRoute(client, spies, LEAF_HOSIDIUS.destination).leaf.remaining().subList(0, 3));
		statuses.put(A_NEW_LEAF, 2);
		var lamp = new TripSupplies.Snapshot(List.of(stack(ItemID.ANL_COMBAT_LAMP)), List.of(), Optional.empty(), false);
		assertTrue(new RegionalRoute(client, lamp, LEAF_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(LEAF_LAMP)));
		when(client.getVarbitValue(VarbitID.ANL_REWARD_LAMP_USED)).thenReturn(1);
		assertFalse(new RegionalRoute(client, lamp, LEAF_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(LEAF_LAMP)));
	}

	@Test
	void antiquitiesResumesTheUnquestionedWitnessAndTheHeldStoreroomKey()
	{
		statuses.put(ETHICALLY_ACQUIRED_ANTIQUITIES, 0);
		when(client.getVarbitValue(VarbitID.EAA)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.EAA_QUESTIONED_CITIZEN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.EAA_QUESTIONED_TOURIST)).thenReturn(1);
		assertEquals(List.of(ANTI_ACADEMIC, ANTI_REGULUS),
			new RegionalRoute(client, null, ANTI_ACADEMIC.destination).antiquities.remaining().subList(0, 2));
		when(client.getVarbitValue(VarbitID.EAA)).thenReturn(12);
		var sail = new TripSupplies.Snapshot(List.of(stack(ItemID.EAA_FIXED_SAIL)), List.of(), Optional.empty(), true);
		assertEquals(ANTI_RETURN_SAIL, new RegionalRoute(client, sail, ANTI_SAIL.destination).antiquities.remaining().get(0));
		when(client.getVarbitValue(VarbitID.EAA)).thenReturn(24);
		var key = new TripSupplies.Snapshot(List.of(stack(ItemID.EAA_STORE_ROOM_KEY)), List.of(), Optional.empty(), true);
		assertEquals(ANTI_CRATE, new RegionalRoute(client, key, ANTI_CRATE.destination).antiquities.remaining().get(0));
	}

	@Test
	void idesOfMilkResumesInAFreeWorldAndAffordsTheOptionalRewardTwoSlots()
	{
		statuses.put(THE_IDES_OF_MILK, 0);
		when(client.getVarbitValue(VarbitID.COWQUEST)).thenReturn(18);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var route = new RegionalRoute(client, bag, MILK_ENTER.destination, false);
		assertTrue(route.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.contains(MILK_ENTER)));
		var pen = mock(WorldView.class);
		when(client.getTopLevelWorldView()).thenReturn(pen);
		when(pen.isInstance()).thenReturn(true);
		assertEquals(MILK_FIGHT, new RegionalRoute(client, bag, MILK_ENTER.destination, false).milk.remaining().get(0));
		statuses.put(THE_IDES_OF_MILK, 2);
		when(client.getVarbitValue(VarbitID.COWQUEST)).thenReturn(22);
		var awaiting = new RegionalRoute(client, bag, MILK_CLAIM.destination, false);
		assertTrue(awaiting.extend(empty(), Set.of()).chains.contains(List.of(MILK_CLAIM)));
		assertEquals(2, TripSupplies.regionalPack(bag, MILK_CLAIM, awaiting).leaveFree);
		when(client.getVarbitValue(VarbitID.COWQUEST_REWARD)).thenReturn(1);
		var lamp = new TripSupplies.Snapshot(List.of(stack(ItemID.COWBOSS_REWARD_LAMP)), List.of(), Optional.empty(), false);
		var claimed = new RegionalRoute(client, lamp, MILK_CLAIM.destination, false).extend(empty(), Set.of()).chains;
		assertFalse(claimed.contains(List.of(MILK_CLAIM)));
		assertTrue(claimed.contains(List.of(MILK_LAMP)));
		when(client.getVarbitValue(VarbitID.COWBOSS_REWARD_LAMP)).thenReturn(1);
		assertFalse(new RegionalRoute(client, lamp, MILK_CLAIM.destination, false).extend(empty(), Set.of()).chains.contains(List.of(MILK_LAMP)));
	}

	@Test
	void observatoryQuestPacksOnlyTheOutstandingHandInsAndTheCorrectLensMaterials()
	{
		statuses.put(OBSERVATORY_QUEST, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_OBSERVATORY_QUEST.getId())).thenReturn(2);
		var glass = new TripSupplies.Snapshot(List.of(stack(ItemID.MOLTEN_GLASS)), List.of(), Optional.empty(), true);
		var reception = new RegionalRoute(client, glass, OBS_BRONZE.destination);
		assertEquals(List.of(OBS_BRONZE, OBS_GLASS, OBS_DESCEND), reception.observatory.remaining().subList(0, 3));
		var materials = TripSupplies.regionalPack(glass, OBS_BRONZE, reception);
		assertTrue(materials.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.WOODPLANK));
		assertTrue(materials.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRONZE_BAR && entry.getQuantity() == 1));

		when(client.getVarpValue(QuestVarPlayer.QUEST_OBSERVATORY_QUEST.getId())).thenReturn(5);
		var mouldAndGlass = new TripSupplies.Snapshot(List.of(stack(ItemID.LENS_MOULD), stack(ItemID.MOLTEN_GLASS)),
			List.of(), Optional.empty(), true);
		var lens = new RegionalRoute(client, mouldAndGlass, OBS_LENS_REPORT.destination);
		assertEquals(OBS_MAKE_LENS, lens.observatory.remaining().get(0));
		assertTrue(TripSupplies.regionalPack(mouldAndGlass, OBS_MAKE_LENS, lens).entries.stream()
			.allMatch(entry -> entry.getAction() == TripSupplies.Action.KEEP));
	}

	@Test
	void observatoryQuestSkipsTheUnlockedGateAndOnlyProjectsAnObservedConstellation()
	{
		statuses.put(OBSERVATORY_QUEST, 0);
		int quest = QuestVarPlayer.QUEST_OBSERVATORY_QUEST.getId();
		when(client.getVarpValue(quest)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.OBSERVATORY_GATELOCK)).thenReturn(1);
		var tunnels = new RegionalRoute(client, null, OBS_MOULD.destination);
		assertFalse(tunnels.observatory.remaining().contains(OBS_KEY));
		assertFalse(tunnels.observatory.remaining().contains(OBS_GATE));
		assertEquals(OBS_GUARD, tunnels.interiorStop(tunnels.extend(empty(), Set.of()).chains));
		when(client.getVarpValue(quest)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.OBSERVATORY_STARSIGN)).thenReturn(10);
		assertEquals(Map.of(Skill.CRAFTING, 2250), new RegionalRoute(client, null, OBS_VIEW.destination).observatory.forecast());
		when(client.getVarbitValue(VarbitID.OBSERVATORY_SCOPELOOKED)).thenReturn(1);
		var viewed = new RegionalRoute(client, null, OBS_VIEW.destination);
		assertEquals(List.of(OBS_FINISH), viewed.observatory.remaining());
		assertEquals(Map.of(Skill.CRAFTING, 2250, Skill.ATTACK, 875), viewed.observatory.forecast());
		assertEquals(2, RegionalRoute.questPointsAt(OBS_FINISH));
	}

	@Test
	void scorpionCatcherKeepsTheOtherLanesOpenWhenBasePrayerIsTooLow()
	{
		statuses.put(SCORPION_CATCHER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SCORPION_CATCHER.getId())).thenReturn(2);
		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(30);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(31);
		when(client.getSkillExperience(Skill.PRAYER)).thenReturn(Experience.getXpForLevel(30));
		var cage = new TripSupplies.Snapshot(List.of(stack(ItemID.SCORPIONCAGEA)), List.of(), Optional.empty(), false);
		var plan = new RegionalRoute(client, cage, SCR_OUTPOST.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(SCR_OUTPOST)));
		assertTrue(plan.blocked.get(SCR_MONASTERY).contains("base Prayer 31"));
		assertTrue(plan.blocked.containsKey(SCR_FINISH));
		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(31);
		var ready = new RegionalRoute(client, cage, SCR_OUTPOST.destination).extend(empty(), Set.of());
		assertEquals(Set.of(SCR_MONASTERY, SCR_OUTPOST), ready.requires.get(SCR_FINISH));
	}

	@Test
	void scorpionCatcherChoosesASingleBestCageAndRespectsBothTaverleyShortcuts()
	{
		statuses.put(SCORPION_CATCHER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SCORPION_CATCHER.getId())).thenReturn(2);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.SCORPIONCAGEA), stack(ItemID.SCORPIONCAGEBC)),
			List.of(), Optional.empty(), true);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(70);
		var pipe = new RegionalRoute(client, items, ScorpionProgress.TAVERLEY);
		assertTrue(pipe.scorpions.caught(ScorpionProgress.OUTPOST_SCORPION));
		assertTrue(pipe.scorpions.caught(ScorpionProgress.MONASTERY_SCORPION));
		assertFalse(pipe.scorpions.caught(ScorpionProgress.TAVERLEY_SCORPION));
		assertTrue(pipe.scorpions.taverley().contains(SCR_PIPE));
		assertFalse(pipe.scorpions.taverley().contains(SCR_JAILER));
		var pack = TripSupplies.regionalPack(items, SCR_TAVERLEY, pipe);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SCORPIONCAGEBC));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SCORPIONCAGEA));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(80);
		assertTrue(new RegionalRoute(client, items, ScorpionProgress.TAVERLEY).scorpions.taverley().contains(SCR_SPIKES));
	}

	@Test
	void ratcatchersUsesAlreadyBaitedHolesAndMakesOnlyTheMissingCheese()
	{
		statuses.put(RATCATCHERS, 0);
		when(client.getVarbitValue(VarbitID.RATCATCH_VAR)).thenReturn(50);
		when(client.getVarbitValue(VarbitID.RATCATCH_RATHOLE_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.RATCATCH_RATHOLE_3)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.ICS_LITTLE_AMULET_OF_CATSPEAK), stack(ItemID.KITTENOBJECT),
			stack(ItemID.RATCATCHERS_POISONEDCHEESE), stack(ItemID.RAT_POISON)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, new WorldPoint(3269, 3379, 1));
		assertEquals(2, route.ratcatchers.holes);
		assertEquals(List.of(RAT_MIX_CHEESE, RAT_BAIT, RAT_JACK_POISON), route.ratcatchers.remaining().subList(0, 3));
		var mix = TripSupplies.regionalPack(items, RAT_MIX_CHEESE, route);
		assertTrue(mix.entries.stream().anyMatch(e -> e.getItemId() == ItemID.CHEESE && e.getQuantity() == 1));
		assertFalse(mix.entries.stream().anyMatch(e -> e.getItemId() == ItemID.RAT_POISON && e.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void ratcatchersKeepsTheSewerCountAndMansionFloorProgressAcrossRoutes()
	{
		statuses.put(RATCATCHERS, 0);
		when(client.getVarbitValue(VarbitID.RATCATCH_VAR)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.RATCATCH_OMETER)).thenReturn(6);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.KITTENOBJECT), stack(ItemID.ICS_LITTLE_AMULET_OF_CATSPEAK)),
			List.of(), Optional.empty(), false);
		var sewers = new RegionalRoute(client, supplies, RAT_SEWER_CATCH.destination);
		assertEquals(2, sewers.ratcatchers.sewerRats);
		assertEquals(RAT_SEWER_CATCH, sewers.ratcatchers.remaining().get(0));
		when(client.getVarbitValue(VarbitID.RATCATCH_VAR)).thenReturn(30);
		for (int flag : List.of(VarbitID.VC_RATON_OFF1, VarbitID.VC_RATON_OFF2, VarbitID.VC_RATON_OFF3, VarbitID.VC_RATON_OFF4))
			when(client.getVarbitValue(flag)).thenReturn(1);
		var mansion = new RegionalRoute(client, supplies, RAT_DOWNSTAIRS.destination);
		assertEquals(2, mansion.ratcatchers.downstairs);
		assertEquals(List.of(RAT_DOWNSTAIRS, RAT_JIMMY_REPORT), mansion.ratcatchers.remaining().subList(0, 2));
		assertFalse(mansion.ratcatchers.remaining().contains(RAT_UPSTAIRS));
	}

	@Test
	void ratcatchersCanForecastTheKeldagrimVisitFromStartingTheGiantDwarf()
	{
		statuses.put(RATCATCHERS, 0);
		statuses.put(THE_GIANT_DWARF, 1);
		when(client.getVarbitValue(VarbitID.RATCATCH_VAR)).thenReturn(90);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.KITTENOBJECT), stack(ItemID.ICS_LITTLE_AMULET_OF_CATSPEAK)),
			List.of(), Optional.empty(), false);
		var projected = new RegionalRoute(client, supplies, RAT_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(GIANT_START), projected.requires.get(RAT_JOE));
		statuses.put(THE_GIANT_DWARF, 0);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_QUEST)).thenReturn(6);
		var live = new RegionalRoute(client, supplies, RAT_START.destination).extend(empty(), Set.of());
		assertFalse(live.requires.getOrDefault(RAT_JOE, Set.of()).contains(GIANT_START));
	}

	@Test
	void ratcatchersUsesTheActivatedRingFeeAndReusesTheMusicAndCharm()
	{
		statuses.put(RATCATCHERS, 0);
		when(client.getVarbitValue(VarbitID.RATCATCH_VAR)).thenReturn(115);
		var ring = new TripSupplies.Snapshot(List.of(stack(ItemID.SNAKE_FLUTE)), List.of(stack(ItemID.RING_OF_CHAROS_UNLOCKED)),
			Optional.empty(), false);
		var route = new RegionalRoute(client, ring, RAT_CHARMER.destination);
		var pack = TripSupplies.regionalPack(ring, RAT_CHARMER, route);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.COINS && e.getQuantity() == 51));
		when(client.getVarbitValue(VarbitID.RATCATCH_VAR)).thenReturn(120);
		var both = new TripSupplies.Snapshot(List.of(stack(ItemID.SNAKE_FLUTE), stack(ItemID.RATCATCHERS_MUSIC)),
			List.of(), Optional.empty(), false);
		var music = new RegionalRoute(client, both, RAT_PLAY.destination);
		assertEquals(List.of(RAT_PLAY, RAT_FINISH), music.ratcatchers.remaining());
		assertEquals(2, RegionalRoute.questPointsAt(RAT_FINISH));
	}

	@Test
	void misthalinMysteryResumesTheFireplaceFromTheIslandOrItsRowboat()
	{
		statuses.put(MISTHALIN_MYSTERY, 0);
		when(client.getVarbitValue(VarbitID.MISTMYST_PROGRESS)).thenReturn(100);
		var island = new RegionalRoute(client, null, MYS_GEMS.destination, false);
		assertEquals(MYS_GEMS, island.interiorStop(island.extend(empty(), Set.of()).chains));
		assertFalse(island.manorMystery.remaining().contains(MYS_FIREPLACE));
		assertFalse(island.manorMystery.remaining().contains(MYS_PIANO));
		var mainland = new RegionalRoute(client, null, ManorMysteryProgress.BOAT, false);
		assertEquals(List.of(MYS_BOARD, MYS_GEMS), mainland.manorMystery.remaining().subList(0, 2));
		var returnBoat = CheckpointPlanner.travelLeg(MYS_FINISH.destination, new WorldPoint(3208, 3208, 0),
			false, false, false);
		assertEquals(ManorMysteryProgress.ISLAND_LANDING, returnBoat.departure);
		assertEquals(ManorMysteryProgress.BOAT, returnBoat.arrival);
	}

	@Test
	void misthalinMysteryPreservesLitCandlesAndReservesTheRewardSlots()
	{
		statuses.put(MISTHALIN_MYSTERY, 0);
		when(client.getVarbitValue(VarbitID.MISTMYST_PROGRESS)).thenReturn(50);
		when(client.getVarbitValue(VarbitID.MISTMYST_CANDLE4)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MISTMYST_CANDLE3)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MISTMYST_CANDLE1)).thenReturn(1);
		var tinderbox = new TripSupplies.Snapshot(List.of(stack(ItemID.TINDERBOX)), List.of(), Optional.empty(), true);
		var candleRoom = new RegionalRoute(client, tinderbox, MYS_CANDLES.destination, false);
		assertEquals(1, candleRoom.manorMystery.candlesLeft);
		assertEquals(MYS_CANDLES, candleRoom.manorMystery.remaining().get(0));
		assertFalse(candleRoom.manorMystery.remaining().contains(MYS_TINDERBOX));
		when(client.getVarbitValue(VarbitID.MISTMYST_PROGRESS)).thenReturn(130);
		var full = new TripSupplies.Snapshot(java.util.Collections.nCopies(27, stack(ItemID.LOGS)),
			List.of(), Optional.empty(), false);
		var finished = new RegionalRoute(client, full, MYS_FINISH.destination, false);
		assertEquals(List.of(MYS_FINISH), finished.manorMystery.remaining());
		assertEquals(2, TripSupplies.regionalPack(full, MYS_FINISH, finished).deposit);
		assertEquals(1, RegionalRoute.questPointsAt(MYS_FINISH));
	}

	@Test
	void corsairCurseKeepsTheCompletedAccountsAndDebunksOnlyThePendingTheory()
	{
		statuses.put(THE_CORSAIR_CURSE, 0);
		when(client.getVarbitValue(VarbitID.CORSCURS_PROGRESS)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.CORSCURS_NAVIGATOR)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.CORSCURS_THIEF)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.CORSCURS_CABINBOY)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.CORSCURS_COOK)).thenReturn(3);
		var cove = new RegionalRoute(client, null, CorsairProgress.DOCK, false);
		assertEquals(List.of(CORS_TELESCOPE_REPORT, CORS_THEORIES), cove.corsair.remaining().subList(0, 2));
		assertTrue(cove.corsair.remaining().stream().noneMatch(s -> Set.of(CORS_TESS, CORS_RELIC, CORS_DOLL, CORS_TELESCOPE).contains(s)));
		assertEquals(CORS_TELESCOPE_REPORT, cove.interiorStop(cove.extend(empty(), Set.of()).chains));
		assertEquals(CORS_SAIL, new RegionalRoute(client, null, CorsairProgress.RIMMINGTON, false).corsair.remaining().get(0));
	}

	@Test
	void corsairCurseUsesLocalQuestItemsAndUnlocksTheCompletedFerry()
	{
		statuses.put(THE_CORSAIR_CURSE, 0);
		when(client.getVarbitValue(VarbitID.CORSCURS_PROGRESS)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.CORSCURS_NAVIGATOR)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.CORSCURS_THIEF)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.CORSCURS_CABINBOY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.CORSCURS_COOK)).thenReturn(1);
		var relic = new TripSupplies.Snapshot(List.of(stack(ItemID.CORSCURS_RELIC), stack(ItemID.SPADE)),
			List.of(), Optional.empty(), false);
		var route = new RegionalRoute(client, relic, CorsairProgress.DOCK, false);
		assertEquals(List.of(CORS_TESS, CORS_DOLL, CORS_TELESCOPE), route.corsair.remaining().subList(0, 3));
		assertTrue(TripSupplies.regionalPack(relic, CORS_TESS, route).entries.stream()
			.allMatch(e -> e.getAction() == TripSupplies.Action.KEEP && e.getItemId() == ItemID.CORSCURS_RELIC));
		var before = CheckpointPlanner.travelLeg(CorsairProgress.RIMMINGTON, CorsairProgress.DOCK, false, false, false);
		assertTrue(before == null || !CorsairProgress.DOCK.equals(before.arrival));
		var unlocks = CheckpointPlanner.transportUnlocks(Set.of(), false, false, false, false, false, false, false, true);
		var after = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false, false,
			false, FairyTravel.Access.NONE, ElfTravel.NONE, unlocks, true);
		var passenger = CheckpointPlanner.travelLeg(CorsairProgress.RIMMINGTON, CorsairProgress.DOCK, after);
		assertEquals(CorsairProgress.DOCK, passenger.arrival);
		assertTrue(passenger.instruction.contains("Colin"));
		assertEquals(2, RegionalRoute.questPointsAt(CORS_FINISH));
	}

	@Test
	void sleepingGiantsNeedsBaseSmithingAndCanUseTheKnightsSwordReward()
	{
		statuses.put(SLEEPING_GIANTS, 1);
		when(client.getRealSkillLevel(Skill.SMITHING)).thenReturn(14);
		when(client.getBoostedSkillLevel(Skill.SMITHING)).thenReturn(16);
		when(client.getSkillExperience(Skill.SMITHING)).thenReturn(Experience.getXpForLevel(14));
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.HAMMER)), List.of(), Optional.empty(), true);
		var atEntrance = new RegionalRoute(client, items, FoundryProgress.ENTRANCE);
		assertTrue(atEntrance.extend(empty(), Set.of()).blocked.get(FDR_START).contains("base Smithing 15"));
		statuses.put(THE_KNIGHTS_SWORD, 1);
		var projected = new RegionalRoute(client, items, FoundryProgress.ENTRANCE).extend(empty(), Set.of());
		assertTrue(projected.requires.get(FDR_START).contains(KNIGHT_FINISH));
		assertNull(new RegionalRoute(client, items, FoundryProgress.ENTRANCE, false).foundry);
	}

	@Test
	void sleepingGiantsPacksOnlyTheUnfinishedRepairAndReservesCrateSpace()
	{
		statuses.put(SLEEPING_GIANTS, 0);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_REPAIR_POLISH)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_REPAIR_GRIND)).thenReturn(2);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.IMCANDO_HAMMER), stack(ItemID.OAK_LOGS),
			new TripSupplies.Stack(ItemID.NAILS_IRON, 2, false), new TripSupplies.Stack(ItemID.NAILS_BRONZE, 3, false)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, FDR_REPAIR_HAMMER.destination);
		assertEquals(FDR_REPAIR_HAMMER, route.interiorStop(route.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(items, FDR_REPAIR_HAMMER, route);
		assertTrue(pack.entries.stream().allMatch(e -> e.getAction() == TripSupplies.Action.KEEP));
		assertTrue(pack.entries.stream().noneMatch(e -> e.getItemId() == ItemID.WOOL || e.getItemId() == ItemID.CHISEL));

		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS)).thenReturn(25);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_TUTORIAL)).thenReturn(10);
		var twelve = new TripSupplies.Snapshot(java.util.Collections.nCopies(12, stack(ItemID.LOGS)), List.of(), Optional.empty(), true);
		var crate = new RegionalRoute(client, twelve, FDR_CRATE.destination);
		assertEquals(FDR_CRATE, crate.foundry.remaining().get(0));
		assertEquals(4, TripSupplies.regionalPack(twelve, FDR_CRATE, crate).deposit);
	}

	@Test
	void sleepingGiantsUsesTheCrucibleContentsAndClearsBothHandsForThePreform()
	{
		statuses.put(SLEEPING_GIANTS, 0);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS)).thenReturn(25);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_TUTORIAL)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.GIANTS_FOUNDRY_BRONZE_COUNT)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.GIANTS_FOUNDRY_IRON_COUNT)).thenReturn(7);
		var empty = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var crucible = new RegionalRoute(client, empty, FDR_FILL.destination);
		assertEquals(FDR_FILL, crucible.foundry.remaining().get(0));
		assertTrue(TripSupplies.regionalPack(empty, FDR_FILL, crucible).instructions.stream()
			.anyMatch(instruction -> instruction.contains("11 bars")));

		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_TUTORIAL)).thenReturn(45);
		var worn = mock(net.runelite.api.ItemContainer.class);
		when(client.getItemContainer(net.runelite.api.gameval.InventoryID.WORN)).thenReturn(worn);
		when(worn.getItem(net.runelite.api.EquipmentInventorySlot.WEAPON.getSlotIdx()))
			.thenReturn(new net.runelite.api.Item(ItemID.BRONZE_SWORD, 1));
		when(worn.getItem(net.runelite.api.EquipmentInventorySlot.SHIELD.getSlotIdx()))
			.thenReturn(new net.runelite.api.Item(ItemID.WOODEN_SHIELD, 1));
		var gloves = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.ICE_GLOVES)), Optional.empty(), true);
		var ready = new RegionalRoute(client, gloves, FDR_TAKE.destination);
		assertEquals(FDR_TAKE, ready.foundry.remaining().get(0));
		assertEquals(2, TripSupplies.regionalPack(gloves, FDR_TAKE, ready).leaveFree);
	}

	@Test
	void sleepingGiantsResumesTheStoredSwordAtTheRemainingWorkSection()
	{
		statuses.put(SLEEPING_GIANTS, 0);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS)).thenReturn(25);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_TUTORIAL)).thenReturn(50);
		when(client.getVarbitValue(VarbitID.GIANTS_FOUNDRY_PREFORM_COMPLETION)).thenReturn(675);
		when(client.getVarbitValue(VarbitID.GIANTS_FOUNDRY_PREFORM_STORED)).thenReturn(1);
		var stored = new RegionalRoute(client, null, FDR_STORAGE.destination);
		assertEquals(List.of(FDR_STORAGE, FDR_SHAPE_POLISH, FDR_FINISH), stored.foundry.remaining());
		when(client.getVarbitValue(VarbitID.GIANTS_FOUNDRY_PREFORM_STORED)).thenReturn(0);
		var withSword = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.GIANTS_FOUNDRY_PREFORM)), Optional.empty(), true);
		assertEquals(List.of(FDR_SHAPE_POLISH, FDR_FINISH),
			new RegionalRoute(client, withSword, FDR_SHAPE_POLISH.destination).foundry.remaining());
		assertEquals(Map.of(Skill.SMITHING, 6000), RegionalRoute.rewards(SLEEPING_GIANTS));
		assertEquals(1, RegionalRoute.questPointsAt(FDR_FINISH));
	}

	@Test
	void daddysHomePacksOnlyTheUnfinishedFurniture()
	{
		statuses.put(DADDYS_HOME, 0);
		when(client.getVarbitValue(VarbitID.DADDYSHOME_STATUS)).thenReturn(5);
		for (var piece : YarloProgress.Furniture.values())
			when(client.getVarbitValue(piece.flag)).thenReturn(piece == YarloProgress.Furniture.EAST_TABLE ? 2 : 3);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.WOODPLANK)), List.of(stack(ItemID.WEARABLE_SAW)),
			Optional.empty(), true);
		var route = new RegionalRoute(client, items, DAD_EAST_TABLE.destination);
		assertEquals(List.of(DAD_EAST_TABLE, DAD_INSPECT, DAD_FINISH), route.yarlo.remaining());
		var pack = TripSupplies.regionalPack(items, DAD_EAST_TABLE, route);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOODPLANK
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 2));
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.CLOTH
			|| entry.getItemId() == ItemID.DADDYSHOME_WAXWOOD_PLANK || entry.getItemId() == ItemID.POH_SAW));
		assertEquals(542, java.util.Arrays.stream(YarloProgress.Furniture.values()).mapToInt(piece -> piece.xp).sum());
		assertEquals(Map.of(Skill.CONSTRUCTION, 400), RegionalRoute.rewards(DADDYS_HOME));
		assertEquals(1, RegionalRoute.questPointsAt(DAD_FINISH));
	}

	@Test
	void daddysHomeCombinesSawmillSuppliesAndOffersTheObservedCrateAfterCompletion()
	{
		statuses.put(DADDYS_HOME, 0);
		when(client.getVarbitValue(VarbitID.DADDYSHOME_STATUS)).thenReturn(5);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.DADDYSHOME_WAXWOOD_LOGS, 3, false),
			stack(ItemID.WOODPLANK), stack(ItemID.CLOTH)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, DAD_MILL.destination);
		assertEquals(DAD_MILL, route.yarlo.remaining().get(0));
		var millPack = TripSupplies.regionalPack(items, DAD_MILL, route);
		assertTrue(millPack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.LOGS && e.getQuantity() == 9));
		assertTrue(millPack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.CLOTH
			&& e.getAction() == TripSupplies.Action.OBTAIN && e.getQuantity() == 4));
		assertTrue(millPack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.COINS && e.getQuantity() == 3500));
		statuses.put(DADDYS_HOME, 2);
		var reward = new TripSupplies.Snapshot(List.of(stack(ItemID.DADDYSHOME_REWARD)), List.of(), Optional.empty(), false);
		assertTrue(new RegionalRoute(client, reward, DAD_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(DAD_CRATE)));
		assertFalse(new RegionalRoute(client, null, DAD_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(DAD_CRATE)));
	}

	@Test
	void ruffSituationUsesDenFlagsAndRecoversTheDogAfterARelog()
	{
		statuses.put(A_RUFF_SITUATION, 0);
		when(client.getVarbitValue(VarbitID.DOGQUEST)).thenReturn(25);
		when(client.getVarbitValue(VarbitID.DOGQ_STRAY_DEN_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DOGQ_STRAY_DEN_3)).thenReturn(1);
		var clues = new RegionalRoute(client, null, RUFF_NEWS.destination).ruff.remaining();
		assertEquals(List.of(RUFF_NEWS, RUFF_SCENT), clues.subList(0, 2));
		assertFalse(clues.contains(RUFF_BOX));
		assertFalse(clues.contains(RUFF_BEDDING));
		when(client.getVarbitValue(VarbitID.DOGQUEST)).thenReturn(55);
		when(client.getVarbitValue(VarbitID.DOGQ_STRAY_FOLLOWER)).thenReturn(1);
		assertEquals(RUFF_RECOVER_DOG, new RegionalRoute(client, null, RUFF_NEWS.destination).ruff.remaining().get(0));
		when(client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(net.runelite.api.gameval.NpcID.DOGQ_STRAY_DOG_FOLLOWER << 16 | 42);
		assertEquals(RUFF_PICKLENOSE, new RegionalRoute(client, null, RUFF_PICKLENOSE.destination).ruff.remaining().get(0));
	}

	@Test
	void ruffSituationReusesAStuffedDogAndOnlyRecoversTheMissingPuppy()
	{
		statuses.put(A_RUFF_SITUATION, 0);
		when(client.getVarbitValue(VarbitID.DOGQUEST)).thenReturn(65);
		var materials = new TripSupplies.Snapshot(List.of(stack(ItemID.COSTUMENEEDLE), stack(ItemID.GRAIN),
			stack(ItemID.GREY_WOLF_FUR)), List.of(), Optional.empty(), true);
		var sewing = new RegionalRoute(client, materials, RUFF_PICKLENOSE.destination);
		assertEquals(RUFF_SEW, sewing.ruff.remaining().get(0));
		assertTrue(TripSupplies.regionalPack(materials, RUFF_SEW, sewing).entries.stream()
			.noneMatch(e -> e.getItemId() == ItemID.THREAD || e.getItemId() == ItemID.NEEDLE));
		var toy = new TripSupplies.Snapshot(List.of(stack(ItemID.DOGQ_STUFFED_DOG)), List.of(), Optional.empty(), true);
		assertEquals(RUFF_TRADE, new RegionalRoute(client, toy, RUFF_TRADE.destination).ruff.remaining().get(0));
		when(client.getVarbitValue(VarbitID.DOGQUEST)).thenReturn(66);
		assertEquals(RUFF_TRADE, new RegionalRoute(client, null, RUFF_TRADE.destination).ruff.remaining().get(0));

		when(client.getVarbitValue(VarbitID.DOGQUEST)).thenReturn(115);
		var two = new TripSupplies.Snapshot(List.of(stack(ItemID.DOGQ_PUPPY_ONE_OBJECT), stack(ItemID.DOGQ_PUPPY_THREE_OBJECT)),
			List.of(), Optional.empty(), false);
		var puppies = new RegionalRoute(client, two, RUFF_FINISH.destination);
		assertEquals(List.of(RUFF_PUPPIES, RUFF_FINISH), puppies.ruff.remaining());
		assertEquals(List.of(ItemID.DOGQ_PUPPY_TWO_OBJECT), TripSupplies.regionalPack(two, RUFF_PUPPIES, puppies).entries.stream()
			.filter(e -> e.getAction() == TripSupplies.Action.OBTAIN).map(TripSupplies.Entry::getItemId)
			.collect(java.util.stream.Collectors.toList()));
		assertEquals(1, RegionalRoute.questPointsAt(RUFF_FINISH));
	}

	@Test
	void beeFarmRecoversTheBoxAndUsesWornGearWithoutRepeatingTheCrate()
	{
		statuses.put(THE_BIRDS_AND_THE_WASPS, 0);
		when(client.getVarbitValue(VarbitID.BAW)).thenReturn(15);
		assertEquals(BAW_DEALER, new RegionalRoute(client, null, BAW_DEALER.destination).beeFarm.remaining().get(0));
		var box = new TripSupplies.Snapshot(List.of(stack(ItemID.BAW_BEE_BOX)), List.of(), Optional.empty(), true);
		assertEquals(BAW_RETURN_BEES, new RegionalRoute(client, box, BAW_DEALER.destination).beeFarm.remaining().get(0));
		when(client.getVarbitValue(VarbitID.BAW)).thenReturn(25);
		when(client.getVarbitValue(VarbitID.BAW_SPOKEN_ABOUT_WASPS)).thenReturn(1);
		var net = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.BAW_WASP_STING, 37, false)),
			List.of(stack(ItemID.BAW_BEE_HUNTER_HAT), stack(ItemID.HUNTING_BUTTERFLY_NET)), Optional.empty(), true);
		var hunt = new RegionalRoute(client, net, BAW_CATCH_WASPS.destination);
		assertEquals(BAW_CATCH_WASPS, hunt.beeFarm.remaining().get(0));
		assertFalse(hunt.beeFarm.remaining().contains(BAW_EQUIPMENT));
	}

	@Test
	void beeFarmRequiresBothBirdCatchesAndFeathersAndMakesOnlyMissingDarts()
	{
		statuses.put(THE_BIRDS_AND_THE_WASPS, 0);
		when(client.getVarbitValue(VarbitID.BAW)).thenReturn(35);
		when(client.getVarbitValue(VarbitID.BAW_SPOKEN_ABOUT_BIRDS)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BAW_BIRDS_CAUGHT)).thenReturn(4);
		var feathers = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.BAW_BROWN_FEATHER, 50, false)),
			List.of(), Optional.empty(), true);
		assertEquals(BAW_CATCH_BIRDS, new RegionalRoute(client, feathers, BAW_CATCH_BIRDS.destination).beeFarm.remaining().get(0));
		when(client.getVarbitValue(VarbitID.BAW_BIRDS_CAUGHT)).thenReturn(5);
		assertEquals(BAW_BIRD_REPORT, new RegionalRoute(client, feathers, BAW_CATCH_BIRDS.destination).beeFarm.remaining().get(0));

		when(client.getVarbitValue(VarbitID.BAW)).thenReturn(45);
		var inProgress = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.BAW_WASP_DART, 32, false),
			new TripSupplies.Stack(ItemID.BAW_WASP_STING, 18, false), new TripSupplies.Stack(ItemID.BAW_BROWN_FEATHER, 18, false)),
			List.of(), Optional.empty(), true);
		var darts = new RegionalRoute(client, inProgress, BAW_FINISH.destination);
		assertEquals(List.of(BAW_DARTS, BAW_FINISH), darts.beeFarm.remaining());
		assertTrue(TripSupplies.regionalPack(inProgress, BAW_DARTS, darts).entries.stream()
			.allMatch(e -> e.getAction() == TripSupplies.Action.KEEP && e.getQuantity() == 18));
		assertEquals(Map.of(Skill.HUNTER, 1000, Skill.FLETCHING, 250), RegionalRoute.rewards(THE_BIRDS_AND_THE_WASPS));
		assertEquals(1, RegionalRoute.questPointsAt(BAW_FINISH));
	}

	@Test
	void hauntedMineResumesLoadedCartAndUsesTheNorthEntranceForDeliveredFungus()
	{
		statuses.put(HAUNTED_MINE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_HAUNTED_MINE.getId())).thenReturn(4);
		when(client.getVarbitValue(VarbitID.HAUNTEDMINE_HEARDABOUTKEY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HAUNTEDMINE_BEGINCART_FUNGUS)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.HAUNTEDMINE_LIFT_KEY)), List.of(), Optional.empty(), true);
		var puzzle = new WorldPoint(2789, 4504, 0);
		var loaded = new RegionalRoute(client, items, puzzle);
		assertEquals(HMI_CART_SEND, loaded.interiorStop(loaded.extend(empty(), Set.of()).chains));
		assertEquals(List.of(HMI_CART_SEND, HMI_NORTH, HMI_COLLECT), loaded.hauntedMine.remaining().subList(0, 3));

		when(client.getVarbitValue(VarbitID.HAUNTEDMINE_ENDCART_FUNGUS)).thenReturn(1);
		var delivered = new RegionalRoute(client, items, HauntedMineProgress.SOUTH);
		assertEquals(List.of(HMI_NORTH, HMI_COLLECT), delivered.hauntedMine.remaining().subList(0, 2));
		assertFalse(delivered.hauntedMine.remaining().contains(HMI_SOUTH));
	}

	@Test
	void hauntedMineRecoversTheCrystalKeyAfterCombatAndAllowsAnObservedCraftingBoost()
	{
		statuses.put(HAUNTED_MINE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_HAUNTED_MINE.getId())).thenReturn(9);
		when(client.getVarbitValue(VarbitID.HAUNTEDMINE_LIFTPOWEREDONCE)).thenReturn(1);
		var light = new TripSupplies.Snapshot(List.of(stack(ItemID.GLOWING_FUNGUS), stack(ItemID.CHISEL)),
			List.of(), Optional.empty(), true);
		var chamber = new WorldPoint(2795, 4465, 0);
		var recover = new RegionalRoute(client, light, chamber);
		assertEquals(HMI_CRYSTAL_KEY, recover.hauntedMine.remaining().get(0));
		assertFalse(recover.hauntedMine.remaining().contains(HMI_DAYTH));

		var ready = new TripSupplies.Snapshot(List.of(stack(ItemID.GLOWING_FUNGUS), stack(ItemID.CHISEL),
			stack(ItemID.HAUNTEDMINE_REWARD_KEY)), List.of(), Optional.empty(), true);
		var crystal = HMI_FINISH.destination;
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(34);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(34));
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(34);
		assertTrue(new RegionalRoute(client, ready, crystal).extend(empty(), Set.of()).blocked.containsKey(HMI_FINISH));
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(35);
		assertEquals(HMI_FINISH, new RegionalRoute(client, ready, crystal).interiorStop(List.of(List.of(HMI_FINISH))));
		assertTrue(new RegionalRoute(client, ready, crystal).extend(empty(), Set.of()).chains.contains(List.of(HMI_FINISH)));
		assertEquals(2, RegionalRoute.questPointsAt(HMI_FINISH));
	}

	@Test
	void shadesOfMorttonResumesPersonalSanctityAtTheSharedTempleAndCountsDoses()
	{
		statuses.put(SHADES_OF_MORTTON, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SHADES_OF_MORTTON.getId())).thenReturn(60);
		when(client.getVarpValue(VarPlayerID.TEMPLE_REPAIRED_P)).thenReturn(100);
		when(client.getVarpValue(VarPlayerID.TEMPLE_SANCTITY_P)).thenReturn(9);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.OLIVEOIL1), stack(ItemID.OLIVEOIL2),
			stack(ItemID.MORT_SERUM1)), List.of(), Optional.empty(), true);
		var below = new RegionalRoute(client, items, MorttonProgress.TEMPLE).mortton;
		assertFalse(below.remaining().contains(MOR_REPAIR));
		assertFalse(below.remaining().contains(MOR_OIL_SUPPLY));
		assertTrue(below.remaining().contains(MOR_SANCTITY));

		when(client.getVarpValue(VarPlayerID.TEMPLE_SANCTITY_P)).thenReturn(10);
		var atThreshold = new RegionalRoute(client, items, MorttonProgress.TEMPLE);
		assertFalse(atThreshold.mortton.remaining().contains(MOR_SANCTITY));
		assertTrue(atThreshold.mortton.remaining().contains(MOR_SACRED));
		var oil = TripSupplies.regionalPack(items, MOR_SACRED, atThreshold);
		assertTrue(oil.entries.stream().anyMatch(e -> e.getItemId() == ItemID.OLIVEOIL2));
		assertFalse(oil.entries.stream().anyMatch(e -> e.getItemId() == ItemID.OLIVEOIL4));
	}

	@Test
	void shadesOfMorttonCanFinishWithATemporaryCureAndRespectsExistingKillProgress()
	{
		statuses.put(SHADES_OF_MORTTON, 0);
		int quest = QuestVarPlayer.QUEST_SHADES_OF_MORTTON.getId();
		when(client.getVarpValue(quest)).thenReturn(30);
		assertEquals(2, MorttonProgress.shadesLeft(new RegionalRoute(client, null, MOR_SHADES.destination).mortton.stage));
		when(client.getVarpValue(quest)).thenReturn(80);
		var serum = new TripSupplies.Snapshot(List.of(stack(ItemID.MORT_SERUM1)), List.of(), Optional.empty(), true);
		var needsCure = new RegionalRoute(client, serum, MOR_FINISH.destination);
		assertEquals(List.of(MOR_FINISH_CURE, MOR_FINISH), needsCure.mortton.remaining());
		assertTrue(TripSupplies.regionalPack(serum, MOR_FINISH_CURE, needsCure).entries.stream()
			.allMatch(entry -> entry.getItemId() == ItemID.MORT_SERUM1));
		when(client.getVarpValue(VarPlayerID.MORTTONMULTI)).thenReturn(1 << 1);
		assertEquals(List.of(MOR_FINISH), new RegionalRoute(client, null, MOR_FINISH.destination).mortton.remaining());
		assertEquals(3, RegionalRoute.questPointsAt(MOR_FINISH));
	}

	@Test
	void shadesOfMorttonResumesTheShopAfterRazmireRelapsesAndOnlyPacksTwoRemainsForHisReport()
	{
		statuses.put(SHADES_OF_MORTTON, 0);
		int quest = QuestVarPlayer.QUEST_SHADES_OF_MORTTON.getId();
		when(client.getVarpValue(quest)).thenReturn(50);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.MORT_SERUM2),
			new TripSupplies.Stack(ItemID.SHADE_BONES1, 2, false)), List.of(), Optional.empty(), true);
		var afflicted = new RegionalRoute(client, supplies, MOR_OIL_SUPPLY.destination);
		assertEquals(List.of(MOR_RAZ_RECURE, MOR_OIL_SUPPLY), afflicted.mortton.remaining().subList(0, 2));
		when(client.getVarpValue(VarPlayerID.MORTTONMULTI)).thenReturn(1 << 3);
		var coherent = new RegionalRoute(client, supplies, MOR_OIL_SUPPLY.destination);
		assertEquals(MOR_OIL_SUPPLY, coherent.mortton.remaining().get(0));
		var remains = TripSupplies.regionalPack(supplies, MOR_RAZ_REPORT, coherent);
		assertTrue(remains.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SHADE_BONES1
			&& entry.getAction() == TripSupplies.Action.KEEP && entry.getQuantity() == 2));
	}

	@Test
	void shellOfAFriendUsesPartialDewAndBranchesAndSkipsTheFirstFeeding()
	{
		statuses.put(A_SHELL_OF_A_FRIEND, 0);
		when(client.getVarbitValue(VarbitID.SNAILQUEST)).thenReturn(6);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.SNAILQUEST_HEALING_DEW, 6, false),
			stack(ItemID.SNAILQUEST_HEALING_BRANCH)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, SHF_HEAL.destination);
		assertEquals(1, route.snail.branchesNeeded());
		assertEquals(List.of(SHF_BRANCHES, SHF_STRIP, SHF_HEAL), route.snail.remaining().subList(0, 3));
		assertFalse(route.snail.remaining().contains(SHF_FEED));
		assertTrue(route.snail.remaining().contains(SHF_SECOND_LEAVES));

		when(client.getVarbitValue(VarbitID.SNAILQUEST)).thenReturn(12);
		var shelterSupplies = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.SNAILQUEST_SHELTER, 5, false)),
			List.of(stack(ItemID.BRONZE_AXE)), Optional.empty(), true);
		var shelter = new RegionalRoute(client, shelterSupplies, SHF_SHELTER.destination);
		assertEquals(SHF_SHELTER, shelter.snail.remaining().get(0));
		assertFalse(shelter.snail.remaining().contains(SHF_AXE));
		assertFalse(shelter.snail.remaining().contains(SHF_STICKS));
		var noAxe = new TripSupplies.Snapshot(shelterSupplies.inventory, List.of(), Optional.of(List.of()), true);
		var needsAxe = new RegionalRoute(client, noAxe, SHF_SHELTER.destination);
		assertEquals(SHF_SHELTER, needsAxe.snail.remaining().get(0));
		assertTrue(TripSupplies.regionalPack(noAxe, SHF_SHELTER, needsAxe).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.BRONZE_AXE && entry.getAction() == TripSupplies.Action.OBTAIN
				&& entry.getDetail().isEmpty()));

		statuses.put(A_SHELL_OF_A_FRIEND, 2);
		assertNull(new RegionalRoute(client, items, SHF_FINISH.destination).snail);
		assertEquals(2, RegionalRoute.questPointsAt(SHF_FINISH));
	}

	@Test
	void pryingTimesReadsTheMatchingPortTaskSlotAndResumesLoadedCargo()
	{
		statuses.put(PRYING_TIMES, 0);
		when(client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_ID)).thenReturn(999);
		when(client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_CARGO_DELIVERED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.PORT_TASK_SLOT_2_ID)).thenReturn(EarlySailingProgress.LOOTY_TASK);
		when(client.getVarbitValue(VarbitID.PORT_TASK_SLOT_2_CARGO_TAKEN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
		var underway = new RegionalRoute(client, null, new WorldPoint(3048, 3072, 0));
		assertEquals(PT_CARGO_SAIL, underway.earlySailing.prying().get(0));
		assertFalse(underway.earlySailing.prying().contains(PT_COLLECT));
		assertFalse(underway.earlySailing.prying().contains(PT_LOAD));
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK)).thenReturn(1);
		var docked = new RegionalRoute(client, null, EarlySailingProgress.HOME);
		assertEquals(List.of(PT_UNLOAD, PT_DELIVER, PT_REPORT), docked.earlySailing.prying().subList(0, 3));
		when(client.getVarbitValue(VarbitID.PORT_TASK_SLOT_2_CARGO_DELIVERED)).thenReturn(1);
		assertEquals(PT_REPORT, new RegionalRoute(client, null, EarlySailingProgress.HOME).earlySailing.prying().get(0));
	}

	@Test
	void pryingTimesPacksTheFareWhenTheBoatIsOnTheIsland()
	{
		statuses.put(PRYING_TIMES, 1);
		var sarim = EarlySailingProgress.SARIM;
		var bank = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.COINS, 100, false))), true);
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK))
			.thenReturn(com.questhelper.requirements.util.Port.PANDEMONIUM.getId());
		var boatOnIsland = new RegionalRoute(client, bank, sarim);
		assertTrue(TripSupplies.regionalPack(bank, PT_START_PASSAGE, boatOnIsland).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.COINS && entry.getQuantity() == 30 && entry.getAction() == TripSupplies.Action.WITHDRAW));

		var bankWithRing = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.RING_OF_CHAROS_UNLOCKED))), true);
		var hasRing = new RegionalRoute(client, bankWithRing, sarim);
		var freePassage = TripSupplies.regionalPack(bankWithRing, PT_START_PASSAGE, hasRing);
		assertTrue(freePassage.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.RING_OF_CHAROS_UNLOCKED
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(freePassage.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS));

		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK))
			.thenReturn(com.questhelper.requirements.util.Port.PORT_SARIM.getId());
		var boatAtSarim = new RegionalRoute(client, bank, sarim);
		assertFalse(TripSupplies.regionalPack(bank, PT_START_PASSAGE, boatAtSarim).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS));
	}

	@Test
	void pryingTimesBoardsBeforeDrinkingAndReusesTheCrowbarAfterTheChartFlag()
	{
		statuses.put(PRYING_TIMES, 0);
		when(client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(25);
		var inventory = List.of(new TripSupplies.Stack(ItemID.SAILING_CHARTING_CROWBAR, 1, false),
			new TripSupplies.Stack(ItemID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES, 1, false));
		var items = new TripSupplies.Snapshot(inventory, List.of(), Optional.empty(), true);
		var ashore = new RegionalRoute(client, items, PT_START.destination);
		assertEquals(List.of(PT_STOUT_BOARD, PT_STOUT), ashore.earlySailing.prying().subList(0, 2));
		assertFalse(ashore.earlySailing.prying().contains(PT_TEST));
		when(client.getVarbitValue(VarbitID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES_COMPLETE)).thenReturn(1);
		var charted = new RegionalRoute(client, items, PT_START.destination);
		assertEquals(List.of(PT_TEST_REPORT, PT_FINISH), charted.earlySailing.prying());
	}

	@Test
	void currentAffairsReusesACompletedFormAndDoesNotBuyTheFishingKitTwice()
	{
		statuses.put(CURRENT_AFFAIRS, 0);
		when(client.getVarbitValue(VarbitID.CURRENT_AFFAIRS)).thenReturn(10);
		for (int id : List.of(VarbitID.CURRENT_AFFAIRS_FORM_Q1, VarbitID.CURRENT_AFFAIRS_FORM_Q2,
			VarbitID.CURRENT_AFFAIRS_FORM_Q3, VarbitID.CURRENT_AFFAIRS_FORM_Q4, VarbitID.CURRENT_AFFAIRS_FORM_Q5,
			VarbitID.CURRENT_AFFAIRS_FORM_Q6, VarbitID.CURRENT_AFFAIRS_FORM_Q7, VarbitID.CURRENT_AFFAIRS_FORM_Q8))
			when(client.getVarbitValue(id)).thenReturn(1);
		var form = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.CURRENT_AFFAIRS_FORM, 1, false)),
			List.of(), Optional.empty(), true);
		var completedForm = new RegionalRoute(client, form, CA_FORM.destination);
		assertEquals(CA_FORM, completedForm.earlySailing.affairs().get(0));
		assertFalse(completedForm.earlySailing.affairs().contains(CA_CHARCOAL));
		when(client.getVarbitValue(VarbitID.CURRENT_AFFAIRS)).thenReturn(20);
		var noKit = new RegionalRoute(client, form, CA_KIT.destination);
		assertTrue(TripSupplies.regionalPack(form, CA_KIT, noKit).entries.stream().anyMatch(e ->
			e.getItemId() == ItemID.COINS && e.getQuantity() == EarlySailingProgress.MAYOR_KIT_COINS));
		when(client.getVarbitValue(VarbitID.CURRENT_AFFAIRS_KIT_PURCHASED)).thenReturn(1);
		var lostKit = new RegionalRoute(client, form, CA_KIT.destination);
		assertFalse(TripSupplies.regionalPack(form, CA_KIT, lostKit).entries.stream().anyMatch(e -> e.getItemId() == ItemID.COINS));
	}

	@Test
	void currentAffairsReturnsDirectlyAfterTheCurrentWasChartedOutsideTheTrip()
	{
		statuses.put(CURRENT_AFFAIRS, 0);
		when(client.getVarbitValue(VarbitID.CURRENT_AFFAIRS)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SAILING_CHARTING_CURRENT_DUCK_CATHERBY_BAY_COMPLETE)).thenReturn(1);
		var route = new RegionalRoute(client, null, EarlySailingProgress.DUCK_END);
		assertEquals(List.of(CA_SAIL_RETURN, CA_FINISH), route.earlySailing.affairs());
		assertEquals(CA_SAIL_RETURN, route.interiorStop(route.extend(empty(), Set.of()).chains));
	}

	@Test
	void crabQuestReturnsShellsWhenFullAndPreservesAcceptedShellsAcrossReentry()
	{
		statuses.put(CRAB_QUEST, 0);
		when(client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(25);
		when(client.getVarbitValue(VarbitID.CRAB_PUT_BACK_IN_INSTANCE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.CRAB_SEASHELL_3)).thenReturn(1);
		var inventory = new java.util.ArrayList<TripSupplies.Stack>();
		inventory.add(new TripSupplies.Stack(ItemID.CRAB_SHELL_6, 1, false));
		for (int i = 0; i < 27; i++) inventory.add(new TripSupplies.Stack(ItemID.POT_EMPTY, 1, false));
		var items = new TripSupplies.Snapshot(inventory, List.of(), Optional.empty(), false);
		var full = new RegionalRoute(client, items, CQ_SHELL_SIX.destination);
		assertEquals(CQ_SHELL_BATCH, full.earlySailing.crab().get(0));
		assertFalse(full.earlySailing.crab().contains(CQ_SHELL_THREE));
		assertFalse(full.earlySailing.crab().contains(CQ_SHELL_SIX));
		when(client.getVarbitValue(VarbitID.CRAB_PUT_BACK_IN_INSTANCE)).thenReturn(0);
		var reentry = new RegionalRoute(client, items, EarlySailingProgress.DOGNOSE);
		assertEquals(CQ_BOTTLE, reentry.earlySailing.crab().get(0));
		assertFalse(reentry.earlySailing.crab().contains(CQ_SHELL_THREE));
	}

	@Test
	void crabQuestKeepsInstrumentPartsAndFinishesWithEnoughBandmates()
	{
		statuses.put(CRAB_QUEST, 0);
		when(client.getVarbitValue(VarbitID.CRAB_PUT_BACK_IN_INSTANCE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(37);
		when(client.getVarbitValue(VarbitID.CRAB_FLOATSAM_HIDDEN)).thenReturn(3);
		var components = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.CRAB_BOWSTRING, 1, false),
			new TripSupplies.Stack(ItemID.CRAB_BARREL, 1, false)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, components, EarlySailingProgress.DOGNOSE);
		assertEquals(List.of(CQ_NET, CQ_FLOTSAM, CQ_PLANK, CQ_INSTRUMENT), route.earlySailing.crab().subList(0, 4));
		when(client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(47);
		when(client.getVarbitValue(VarbitID.CRAB_PARTIAL_COMPLETE)).thenReturn(1);
		var recruitDone = new RegionalRoute(client, components, EarlySailingProgress.DOGNOSE);
		assertEquals(List.of(CQ_FINISH), recruitDone.earlySailing.crab());
		assertEquals(0, TripSupplies.regionalPack(components, CQ_BOTTLE, recruitDone).leaveFree);
	}

	@Test
	void crabQuestRewardCanCloseTheSailingGapForTroubledTortugans()
	{
		statuses.put(CRAB_QUEST, 1);
		statuses.put(TROUBLED_TORTUGANS, 1);
		when(client.getRealSkillLevel(Skill.SAILING)).thenReturn(44);
		when(client.getBoostedSkillLevel(Skill.SAILING)).thenReturn(46);
		when(client.getSkillExperience(Skill.SAILING)).thenReturn(Experience.getXpForLevel(45) - 100);
		var route = new RegionalRoute(client, null, EarlySailingProgress.DOGNOSE).extend(empty(), Set.of());
		assertTrue(route.requires.get(TT_REMOTE).contains(CQ_FINISH));
		assertEquals(1, RegionalRoute.questPointsAt(PT_FINISH));
		assertEquals(1, RegionalRoute.questPointsAt(CA_FINISH));
		assertEquals(1, RegionalRoute.questPointsAt(CQ_FINISH));
	}

	@Test
	void tortugansResumeAfterTheBandageAndKeepTheLiveSailingDeparture()
	{
		statuses.put(TROUBLED_TORTUGANS, 0);
		when(client.getVarbitValue(VarbitID.TT)).thenReturn(8);
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
		var position = new WorldPoint(3020, 2481, 0);
		var route = new RegionalRoute(client, null, position);
		assertEquals(TT_CONCH_SAIL, route.conch.tortugans().get(0));
		assertFalse(route.conch.tortugans().contains(TT_HEAL));
		var sailing = ConchProgress.sailingLeg(position, TT_CONCH_SAIL, route.conch.boarded);
		assertEquals(position, sailing.departure);
		assertEquals(ConchProgress.CONCH, sailing.arrival);
	}

	@Test
	void tortugansBudgetOnlyUnfinishedRepairsAndPrioritiseRepairsAlreadyFunded()
	{
		statuses.put(TROUBLED_TORTUGANS, 0);
		when(client.getVarbitValue(VarbitID.TT)).thenReturn(18);
		when(client.getVarbitValue(VarbitID.TT_REPAIR_KRILL_STALL)).thenReturn(2);
		var empty = new RegionalRoute(client, null, TT_RALEY.destination);
		assertArrayEquals(new int[] {5, 5, 8}, empty.conch.collectionTarget());
		var carried = List.of(new TripSupplies.Stack(ItemID.TORTUGAN_SCUTE, 1, false),
			new TripSupplies.Stack(ItemID.TORTUGAN_SCUTE, 1, false),
			new TripSupplies.Stack(ItemID.JATOBA_LOGS, 1, false),
			new TripSupplies.Stack(ItemID.JATOBA_LOGS, 1, false));
		var crowded = new java.util.ArrayList<>(carried);
		for (int i = 0; i < 22; i++) crowded.add(new TripSupplies.Stack(ItemID.POT_EMPTY, 1, false));
		var items = new TripSupplies.Snapshot(crowded, List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, TT_RALEY.destination);
		var stops = route.conch.tortugans();
		assertEquals(TT_KRILL_WALL, stops.get(0));
		assertFalse(stops.contains(TT_KRILL_STALL));
		assertEquals(5, stops.stream().filter(stop -> ConchProgress.work(stop) != null).count());
		var pack = TripSupplies.regionalPack(items, TT_KRILL_WALL, route);
		assertTrue(pack.entries.stream().noneMatch(e -> e.getItemId() == ItemID.SEA_SHELL));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.HAMMER));
	}

	@Test
	void tortugansUseTheFreeShieldOnceAndBudgetCoinsForAReplacement()
	{
		statuses.put(TROUBLED_TORTUGANS, 0);
		when(client.getVarbitValue(VarbitID.TT)).thenReturn(36);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.COINS, 2500, false))), true);
		var unclaimed = new RegionalRoute(client, items, TT_SHIELD.destination);
		assertEquals(TT_SHIELD, unclaimed.conch.tortugans().get(0));
		assertTrue(TripSupplies.regionalPack(items, TT_SHIELD, unclaimed).entries.isEmpty());
		when(client.getVarbitValue(VarbitID.TT_FREE_SHIELD)).thenReturn(1);
		var lost = new RegionalRoute(client, items, TT_SHIELD.destination);
		assertTrue(TripSupplies.regionalPack(items, TT_SHIELD, lost).entries.stream().anyMatch(e ->
			e.getItemId() == ItemID.COINS && e.getAction() == TripSupplies.Action.WITHDRAW && e.getQuantity() == 2500));
	}

	@Test
	void conchFairyRingRequiresTheVisitAndAUsableFairyRingNetwork()
	{
		var source = new WorldPoint(3108, 3149, 0);
		var locked = new FairyTravel.Access(true, true, false, false, false, false);
		assertNull(ConchProgress.crossing(source, ConchProgress.CONCH, locked));
		var noStaff = new FairyTravel.Access(false, false, false, false, false, true);
		var sailing = ConchProgress.crossing(source, ConchProgress.CONCH, noStaff);
		assertTrue(sailing.instruction.contains("sail"));
		var unlocked = new FairyTravel.Access(true, true, false, false, false, true);
		var ring = ConchProgress.crossing(source, ConchProgress.CONCH, unlocked);
		assertTrue(ring.instruction.contains("CJQ"));
		assertEquals(new WorldPoint(3178, 2447, 0), ring.arrival);
	}

	@Test
	void redReefWaitsForTroubledTortugansAndChecksBaseSailing()
	{
		statuses.put(TROUBLED_TORTUGANS, 1);
		statuses.put(THE_RED_REEF, 1);
		var ready = new RegionalRoute(client, null, TT_RALEY.destination).extend(empty(), Set.of());
		assertTrue(ready.requires.get(RR_START).contains(TT_FINISH));
		assertEquals(1, RegionalRoute.questPointsAt(TT_FINISH));
		assertEquals(2, RegionalRoute.questPointsAt(RR_FINISH));
		statuses.put(TROUBLED_TORTUGANS, 2);
		when(client.getRealSkillLevel(Skill.SAILING)).thenReturn(51);
		when(client.getBoostedSkillLevel(Skill.SAILING)).thenReturn(55);
		when(client.getSkillExperience(Skill.SAILING)).thenReturn(Experience.getXpForLevel(51));
		var gated = new RegionalRoute(client, null, TT_RALEY.destination).extend(empty(), Set.of());
		assertTrue(gated.blocked.get(RR_START).contains("Sailing 52"));
	}

	@Test
	void redReefResumesPartialExhibitsAndKeepsOwnedShipRepairKits()
	{
		statuses.put(THE_RED_REEF, 0);
		when(client.getVarbitValue(VarbitID.TRR)).thenReturn(14);
		when(client.getVarbitValue(VarbitID.TRR_DISPLAY_CASE_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.TRR_DISPLAY_CASE_3)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.BOAT_REPAIR_KIT_TEAK, 2, false)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.BOAT_REPAIR_KIT_OAK, 3, false))), false);
		var route = new RegionalRoute(client, items, RR_RECEPTION.destination);
		assertEquals(List.of(RR_CASE_TWO, RR_CASE_FOUR, RR_PAXTON, RR_SHIPS), route.conch.reef().subList(0, 4));
		var pack = TripSupplies.regionalPack(items, RR_SHIPS, route);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.BOAT_REPAIR_KIT_OAK
			&& e.getAction() == TripSupplies.Action.WITHDRAW && e.getQuantity() == 3));
		assertTrue(pack.instructions.stream().anyMatch(line -> line.contains("Ranged or Magic")));
	}

	@Test
	void redReefResumesTheNorthernDredgerWithoutRepeatingTheLobster()
	{
		statuses.put(THE_RED_REEF, 0);
		when(client.getVarbitValue(VarbitID.TRR)).thenReturn(34);
		when(client.getVarbitValue(VarbitID.PLAYER_DIVING)).thenReturn(1);
		var gear = List.of(new TripSupplies.Stack(ItemID.TRR_DIVING_HELMET, 1, false),
			new TripSupplies.Stack(ItemID.TRR_DIVING_BACKPACK, 1, false));
		var items = new TripSupplies.Snapshot(List.of(), gear, Optional.empty(), true);
		var underwater = new RegionalRoute(client, items, RR_NORTH_DREDGER.destination);
		assertEquals(List.of(RR_NORTH_DREDGER, RR_EAST_DREDGER, RR_ZENITH_REPORT),
			underwater.conch.reef().subList(0, 3));
		assertEquals(RR_NORTH_DREDGER, underwater.interiorStop(underwater.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.PLAYER_DIVING)).thenReturn(0);
		var interrupted = new RegionalRoute(client, items, RR_PAXTON.destination);
		assertEquals(List.of(RR_ZENITH, RR_DIVE, RR_NORTH_DREDGER),
			interrupted.conch.reef().subList(0, 3));
		assertTrue(TripSupplies.regionalPack(items, RR_DIVE, interrupted).entries.stream()
			.noneMatch(e -> e.getItemId() == ItemID.TRR_DIVING_HELMET || e.getItemId() == ItemID.TRR_DIVING_BACKPACK));
	}

	@Test
	void redReefCanUseTheFishbowlHelmetAndDivingApparatusFromTheOpenBank()
	{
		statuses.put(THE_RED_REEF, 0);
		when(client.getVarbitValue(VarbitID.TRR)).thenReturn(28);
		var personalGear = List.of(new TripSupplies.Stack(ItemID.HUNDRED_PIRATE_DIVING_HELMET, 1, false),
			new TripSupplies.Stack(ItemID.HUNDRED_PIRATE_DIVING_BACKPACK, 1, false));
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(personalGear), true);
		var route = new RegionalRoute(client, items, RR_PAXTON.destination);
		assertFalse(route.conch.reef().contains(RR_GEAR));
		var pack = TripSupplies.regionalPack(items, RR_ZENITH, route);
		for (int id : List.of(ItemID.HUNDRED_PIRATE_DIVING_HELMET, ItemID.HUNDRED_PIRATE_DIVING_BACKPACK))
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == id
				&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 1));
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.TRR_DIVING_HELMET
			|| entry.getItemId() == ItemID.TRR_DIVING_BACKPACK));
	}

	@Test
	void seaSlugResumesFromTheIslandAndUsesExistingDrySticks()
	{
		statuses.put(SEA_SLUG, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SEA_SLUG.getId())).thenReturn(6);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.DRY_STICKS, 1, false),
			new TripSupplies.Stack(ItemID.TORCH_UNLIT, 1, false)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, SEA_KENT.destination);
		assertEquals(List.of(SEA_KENT_RETURN, SEA_LIGHT, SEA_RESCUE_LADDER, SEA_RESCUE),
			route.witchaven.sea().subList(0, 4));
		assertEquals(SEA_KENT_RETURN, route.interiorStop(route.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(items, SEA_LIGHT, route).entries.stream()
			.noneMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void seaSlugChecksBoostedFiremakingAtTheTorchAndSkipsTheGateWithALitTorch()
	{
		statuses.put(SEA_SLUG, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SEA_SLUG.getId())).thenReturn(6);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(28);
		when(client.getSkillExperience(Skill.FIREMAKING)).thenReturn(Experience.getXpForLevel(28));
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(29);
		assertTrue(new RegionalRoute(client, null, SEA_BAILEY.destination).extend(empty(), Set.of())
			.blocked.get(SEA_LIGHT).contains("Firemaking 30"));
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(30);
		assertFalse(new RegionalRoute(client, null, SEA_BAILEY.destination).extend(empty(), Set.of()).blocked.containsKey(SEA_LIGHT));
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(28);
		var torch = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.TORCH_LIT, 1, false)),
			List.of(), Optional.empty(), true);
		var ready = new RegionalRoute(client, torch, SEA_KENNITH.destination);
		assertEquals(SEA_RESCUE, ready.witchaven.sea().get(0));
		assertFalse(ready.extend(empty(), Set.of()).blocked.containsKey(SEA_LIGHT));
	}

	@Test
	void slugMenaceRequiresSeaSlugAndBaseRunecraftAndSlayer()
	{
		statuses.put(SEA_SLUG, 1);
		statuses.put(THE_SLUG_MENACE, 1);
		var forecast = new RegionalRoute(client, null, SM_START.destination).extend(empty(), Set.of());
		assertTrue(forecast.requires.get(SM_START).contains(SEA_FINISH));
		assertEquals(1, RegionalRoute.questPointsAt(SEA_FINISH));
		assertEquals(1, RegionalRoute.questPointsAt(SM_FINISH));
		statuses.put(SEA_SLUG, 2);
		for (var skill : List.of(Skill.RUNECRAFT, Skill.SLAYER))
		{
			when(client.getRealSkillLevel(skill)).thenReturn(29);
			when(client.getBoostedSkillLevel(skill)).thenReturn(31);
			when(client.getSkillExperience(skill)).thenReturn(Experience.getXpForLevel(29));
		}
		String reason = new RegionalRoute(client, null, SM_START.destination).extend(empty(), Set.of()).blocked.get(SM_START);
		assertTrue(reason.contains("base Runecraft 30"));
		assertTrue(reason.contains("base Slayer 30"));
	}

	@Test
	void slugMenaceReusesInterviewsAndCollectedPages()
	{
		statuses.put(THE_SLUG_MENACE, 0);
		when(client.getVarbitValue(VarbitID.SLUG2_MAIN)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SLUG2_NPC_TRACK1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SLUG2_NPC_TRACK3)).thenReturn(1);
		var route = new RegionalRoute(client, null, SM_HOBB.destination);
		assertEquals(List.of(SM_HOBB, SM_REPORT, SM_RUINS), route.witchaven.menacePrefix().subList(0, 3));
		when(client.getVarbitValue(VarbitID.SLUG2_MAIN)).thenReturn(9);
		when(client.getVarbitValue(VarbitID.SLUG2_TORNPAGES)).thenReturn(1);
		var pages = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.SLUG2_PAGE1, 1, false),
			new TripSupplies.Stack(ItemID.SLUG2_PAGE2, 1, false), new TripSupplies.Stack(ItemID.SLUG2_SEASLUG_YOUNG, 1, false)),
			List.of(), Optional.empty(), false);
		var collected = new RegionalRoute(client, pages, SM_FRAGMENTS.destination);
		assertEquals(List.of(SM_PASTE, SM_SAIL, SM_GLUE, SM_REPAIR, SM_RETURN), collected.witchaven.menacePrefix());
		when(client.getVarbitValue(VarbitID.SLUG2_MAIN)).thenReturn(10);
		var lostSlug = new RegionalRoute(client, null, SM_GLUE.destination);
		assertEquals(List.of(SM_SLUG, SM_SAIL, SM_GLUE), lostSlug.witchaven.menacePrefix().subList(0, 3));
	}

	@Test
	void slugMenaceSkipsAppliedAndChargedRunesAndOnlyPacksTheUnsealedTypes()
	{
		statuses.put(THE_SLUG_MENACE, 0);
		when(client.getVarbitValue(VarbitID.SLUG2_MAIN)).thenReturn(11);
		when(client.getVarbitValue(VarbitID.SLUG2_FIXED_PAGE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SLUG2_USED_AIR_RUNE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SLUG2_USED_WATER_RUNE)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.SLUG2_RUNE_EARTH_BLANK, 2, false),
			new TripSupplies.Stack(ItemID.SLUG2_RUNE_FIRE, 1, false)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.SLUG2_RUNE_MIND, 1, false))), true);
		var route = new RegionalRoute(client, items, SM_EARTH.destination);
		assertTrue(route.witchaven.menacePrefix().isEmpty());
		assertEquals(List.of(SM_EARTH), route.witchaven.altars());
		assertEquals(Set.of(SM_EARTH), route.extend(empty(), Set.of()).requires.get(SM_SEAL));
		var pack = TripSupplies.regionalPack(items, SM_SEAL, route);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SLUG2_RUNE_MIND
			&& e.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().noneMatch(e -> e.getItemId() == ItemID.SLUG2_RUNE_AIR || e.getItemId() == ItemID.SLUG2_RUNE_WATER));
	}

	@Test
	void slugMenacePlansIndependentAltarsAndReplacesOnlyShatteredBlankTypes()
	{
		statuses.put(THE_SLUG_MENACE, 0);
		when(client.getVarbitValue(VarbitID.SLUG2_MAIN)).thenReturn(11);
		when(client.getVarbitValue(VarbitID.SLUG2_FIXED_PAGE)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.SLUG2_RUNE_AIR_BLANK, 2, false),
			new TripSupplies.Stack(ItemID.SLUG2_RUNE_WATER_BLANK, 2, false),
			new TripSupplies.Stack(ItemID.SLUG2_RUNE_FIRE, 1, false), new TripSupplies.Stack(ItemID.SLUG2_RUNE_MIND, 1, false)),
			List.of(new TripSupplies.Stack(ItemID.TIARA_AIR, 1, false)), Optional.empty(), true);
		var route = new RegionalRoute(client, items, SM_AIR.destination);
		var plan = route.extend(empty(), Set.of());
		assertEquals(1, route.witchaven.missingBlanks());
		assertEquals(Set.of(SM_AIR, SM_WATER, SM_EARTH), plan.requires.get(SM_SEAL));
		assertEquals(Set.of(SM_SHAPE), plan.requires.get(SM_EARTH));
		assertFalse(plan.requires.containsKey(SM_AIR));
		var pack = TripSupplies.regionalPack(items, SM_SHAPE, route);
		assertEquals(3, pack.entries.stream().filter(e -> e.getItemId() == ItemID.BLANKRUNE).findFirst().orElseThrow().getQuantity());
		assertFalse(route.witchaven.useAbyss(WitchavenProgress.Altar.AIR));
		assertTrue(route.witchaven.useAbyss(WitchavenProgress.Altar.WATER));
		var abyss = new RegionalRoute(client, items, new WorldPoint(3039, 4835, 0));
		assertTrue(abyss.witchaven.useAbyss(WitchavenProgress.Altar.AIR));
	}

	@Test
	void clockTowerConfirmsFittedCogsAndPlacesACarriedCogBeforeCollectingAnother()
	{
		statuses.put(CLOCK_TOWER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CLOCK_TOWER.getId())).thenReturn(2);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.BLUECOG, 1, false)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.WHITECOG, 1, false))), false);
		assertEquals(List.of(CW_JOURNAL), new RegionalRoute(client, items, ArdougneQuestProgress.TOWER).ardougneQuests.tower());
		var title = mock(Widget.class);
		var contents = mock(Widget.class);
		int titleId = InterfaceID.Questjournal.TITLE;
		int bodyId = InterfaceID.Questjournal.TEXTLAYER;
		when(client.getWidget(titleId >>> 16, titleId & 0xffff)).thenReturn(title);
		when(client.getWidget(bodyId >>> 16, bodyId & 0xffff)).thenReturn(contents);
		when(title.getText()).thenReturn("Clock Tower");
		when(contents.getText()).thenReturn("<str>I have successfully placed the Red Cog on its spindle.</str>");
		var route = new RegionalRoute(client, items, ArdougneQuestProgress.TOWER);
		assertEquals(List.of(CW_BLUE_FIT, CW_WHITE_FIT, CW_WATER, CW_BLACK, CW_BLACK_FIT, CW_FINISH),
			route.ardougneQuests.tower());
		assertTrue(TripSupplies.regionalPack(items, CW_WHITE_FIT, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.WHITECOG && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void clockTowerUsesAnEquippedOrBankedCoolingOptionAndStartsBlueWhenAlreadyAtTheZoo()
	{
		statuses.put(CLOCK_TOWER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CLOCK_TOWER.getId())).thenReturn(1);
		var gloves = new TripSupplies.Snapshot(List.of(), List.of(new TripSupplies.Stack(ItemID.ICE_GLOVES, 1, false)),
			Optional.empty(), true);
		var zoo = new RegionalRoute(client, gloves, ArdougneQuestProgress.ZOO);
		assertEquals(List.of(CW_BLUE_LADDER, CW_BLUE, CW_BLUE_FIT), zoo.ardougneQuests.tower().subList(0, 3));
		assertFalse(zoo.ardougneQuests.tower().contains(CW_WATER));
		assertTrue(TripSupplies.regionalPack(gloves, CW_BLACK, zoo).entries.isEmpty());
		var jug = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.JUG_WATER, 1, false))), false);
		var route = new RegionalRoute(client, jug, ArdougneQuestProgress.TOWER);
		assertFalse(route.ardougneQuests.tower().contains(CW_WATER));
		assertTrue(TripSupplies.regionalPack(jug, CW_BLACK, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.JUG_WATER && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void monksFriendPacksWaterAndEitherCartMaterialThenStopsAskingForDeliveredWater()
	{
		statuses.put(MONKS_FRIEND, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_MONKS_FRIEND.getId())).thenReturn(40);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.JUG_WATER, 1, false), new TripSupplies.Stack(ItemID.WOODPLANK, 1, false))), true);
		var route = new RegionalRoute(client, items, MONK_CEDRIC.destination);
		assertEquals(List.of(MONK_WATER, MONK_CART, MONK_WOOD, MONK_FINISH), route.ardougneQuests.monk());
		assertEquals(Set.of(ItemID.JUG_WATER, ItemID.WOODPLANK),
			TripSupplies.regionalPack(items, MONK_WATER, route).entries.stream()
				.filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW)
				.map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toSet()));
		when(client.getVarpValue(QuestVarPlayer.QUEST_MONKS_FRIEND.getId())).thenReturn(60);
		var afterWater = new RegionalRoute(client, items, MONK_CEDRIC.destination);
		assertEquals(List.of(MONK_WOOD, MONK_FINISH), afterWater.ardougneQuests.monk());
		assertTrue(TripSupplies.regionalPack(items, MONK_WOOD, afterWater).entries.stream()
			.noneMatch(entry -> entry.getItemId() == ItemID.JUG_WATER));
	}

	@Test
	void weavingCedricWithTheZooLadderReducesTravelForTheSameHandIns()
	{
		statuses.put(CLOCK_TOWER, 0);
		statuses.put(MONKS_FRIEND, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CLOCK_TOWER.getId())).thenReturn(4);
		when(client.getVarpValue(QuestVarPlayer.QUEST_MONKS_FRIEND.getId())).thenReturn(60);
		var title = mock(Widget.class);
		var journal = mock(Widget.class);
		int titleId = InterfaceID.Questjournal.TITLE;
		int bodyId = InterfaceID.Questjournal.TEXTLAYER;
		when(client.getWidget(titleId >>> 16, titleId & 0xffff)).thenReturn(title);
		when(client.getWidget(bodyId >>> 16, bodyId & 0xffff)).thenReturn(journal);
		when(title.getText()).thenReturn("Clock Tower");
		when(journal.getText()).thenReturn("I have successfully placed the Red Cog. I have successfully placed the Black Cog. "
			+ "I have successfully placed the White Cog.");
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.LOGS, 1, false)),
			List.of(), Optional.empty(), false);
		var start = MONK_CEDRIC.destination;
		var regional = new RegionalRoute(client, items, start);
		var clock = regional.ardougneQuests.tower();
		var monk = regional.ardougneQuests.monk();
		var clockThenMonk = new java.util.ArrayList<>(clock);
		clockThenMonk.addAll(monk);
		var monkThenClock = new java.util.ArrayList<>(monk);
		monkThenClock.addAll(clock);
		var woven = CheckpointPlanner.plan(List.of(clock, monk), start, items, 0, 0, false, false,
			null, null, null, null, null, null, regional, Map.of());
		var firstBaseline = CheckpointPlanner.plan(List.of(clockThenMonk), start, items, 0, 0, false, false,
			null, null, null, null, null, null, regional, Map.of());
		var secondBaseline = CheckpointPlanner.plan(List.of(monkThenClock), start, items, 0, 0, false, false,
			null, null, null, null, null, null, regional, Map.of());
		assertEquals(Set.copyOf(clockThenMonk), woven.visited);
		assertEquals(MONK_WOOD, woven.stops.get(0));
		assertEquals(0, woven.bankVisits);
		assertEquals(firstBaseline.preparation, woven.preparation);
		assertEquals(secondBaseline.preparation, woven.preparation);
		assertEquals(0, firstBaseline.bankVisits + secondBaseline.bankVisits);
		int sequentialTravel = Math.min(firstBaseline.travel, secondBaseline.travel);
		assertTrue(woven.travel < sequentialTravel);
		System.out.println("South Ardougne comparison: woven travel " + woven.travel + ", best sequential travel "
			+ sequentialTravel + ", preparation " + woven.preparation + ", bank visits " + woven.bankVisits);
		assertEquals(1, RegionalRoute.questPointsAt(CW_FINISH));
		assertEquals(1, RegionalRoute.questPointsAt(MONK_FINISH));
	}

	@Test
	void tribalTotemAllowsABoostAtTheStairsAndContinuesAfterItExpiresUpstairs()
	{
		statuses.put(TRIBAL_TOTEM, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TRIBAL_TOTEM.getId())).thenReturn(4);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(20);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(19));
		var blocked = new RegionalRoute(client, null, TOT_STAIRS.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(TOT_STAIRS).contains("21"));
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(21);
		var ready = new RegionalRoute(client, null, TOT_STAIRS.destination);
		assertEquals(TOT_STAIRS, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(19);
		var upstairs = new RegionalRoute(client, null, TOT_CHEST.destination);
		assertEquals(List.of(TOT_CHEST, TOT_EXIT, TOT_FINISH), upstairs.ardougneQuests.totem());
		assertFalse(upstairs.extend(empty(), Set.of()).blocked.containsKey(TOT_STAIRS));
	}

	@Test
	void tribalTotemRecoversAMissingLabelAndUsesTheExistingBarnabyCrossing()
	{
		statuses.put(TRIBAL_TOTEM, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TRIBAL_TOTEM.getId())).thenReturn(1);
		var withoutLabel = new RegionalRoute(client, null, TOT_LABEL.destination);
		assertEquals(TOT_LABEL, withoutLabel.ardougneQuests.totem().get(0));
		var bankedLabel = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.TRIBAL_TOTEM_LABEL, 1, false))), true);
		var labelled = new RegionalRoute(client, bankedLabel, TOT_LABEL.destination);
		assertEquals(TOT_CRATE, labelled.ardougneQuests.totem().get(0));
		assertTrue(TripSupplies.regionalPack(bankedLabel, TOT_CRATE, labelled).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.TRIBAL_TOTEM_LABEL && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var ferry = CheckpointPlanner.travelLeg(TOT_START.destination, TOT_LABEL.destination, false, false, false);
		assertTrue(ferry.instruction.contains("Captain Barnaby"));
		assertEquals(30, ferry.coins);
		assertNull(KaramjaTravel.crossing(TOT_START.destination, TOT_START.destination));
	}

	@Test
	void tribalTotemRecoversFromTheSewerAndLeavesTheMansionWithTheTotem()
	{
		statuses.put(TRIBAL_TOTEM, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TRIBAL_TOTEM.getId())).thenReturn(4);
		var sewer = new RegionalRoute(client, null, new WorldPoint(2565, 9730, 0));
		assertEquals(List.of(TOT_SEWER_EXIT, TOT_TELEPORT), sewer.ardougneQuests.totem().subList(0, 2));
		var totem = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.TRIBAL_TOTEM, 1, false)),
			List.of(), Optional.empty(), false);
		assertEquals(List.of(TOT_EXIT, TOT_FINISH), new RegionalRoute(client, totem, TOT_CHEST.destination).ardougneQuests.totem());
		assertEquals(List.of(TOT_FINISH), new RegionalRoute(client, totem, TOT_FINISH.destination).ardougneQuests.totem());
	}

	@Test
	void firstWorkshopResumesWaterControlsAndDoesNotRequireNeedleForTheRepairedBellows()
	{
		statuses.put(ELEMENTAL_WORKSHOP_I, 0);
		when(client.getVarpValue(VarPlayerID.ELEMENTAL_WORKSHOP_BITS)).thenReturn((1 << 1) | (1 << 15));
		when(client.getVarbitValue(VarbitID.ELEMENTAL_WORKSHOP_GATE1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_WORKSHOP_BELLOWS)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK_SLASHED, 1, false)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, new WorldPoint(2720, 9906, 0));
		var remaining = route.elementalWorkshop.first();
		assertEquals(List.of(EW1_WATER_RESET, EW1_WATER_EAST, EW1_WATER_WEST, EW1_WHEEL, EW1_AIR),
			remaining.subList(0, 5));
		assertFalse(remaining.contains(EW1_BELLOWS));
		assertFalse(remaining.contains(EW1_NEEDLE));
		when(client.getVarbitValue(VarbitID.ELEMENTAL_WORKSHOP_SWITCH)).thenReturn(1);
		var ready = new RegionalRoute(client, items, new WorldPoint(2720, 9906, 0));
		assertEquals(EW1_AIR, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
	}

	@Test
	void workshopForecastUsesTwoSpareBarsAfterMakingTheShield()
	{
		statuses.put(ELEMENTAL_WORKSHOP_I, 0);
		statuses.put(ELEMENTAL_WORKSHOP_II, 1);
		when(client.getVarpValue(VarPlayerID.ELEMENTAL_WORKSHOP_BITS)).thenReturn((1 << 1) | (1 << 15));
		for (int flag : List.of(VarbitID.ELEMENTAL_WORKSHOP_BELLOWS, VarbitID.ELEMENTAL_WORKSHOP_BELLOWS_SWITCH,
			VarbitID.ELEMENTAL_WORKSHOP_SWITCH, VarbitID.ELEMENTAL_WORKSHOP_FIRE))
			when(client.getVarbitValue(flag)).thenReturn(1);
		var pack = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.COAL, 12, false),
			new TripSupplies.Stack(ItemID.ELEMENTAL_WORKSHOP_ORE, 3, false),
			new TripSupplies.Stack(ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK_SLASHED, 1, false)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, pack, new WorldPoint(2720, 9891, 0));
		assertEquals(3, route.elementalWorkshop.firstTarget);
		var plan = route.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(EW1_SMELT, EW1_FINISH)));
		var sequel = plan.chains.stream().filter(chain -> chain.get(0) == EW2_BOOK).findFirst().orElseThrow();
		assertEquals(Set.of(EW1_FINISH), plan.requires.get(EW2_BOOK));
		assertFalse(sequel.contains(EW2_SMELT));
		assertFalse(sequel.contains(EW2_ORE));
		assertTrue(sequel.contains(EW2_CLAW) && sequel.contains(EW2_LOAD));
		assertTrue(TripSupplies.regionalPack(pack, EW1_SMELT, route).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.COAL && entry.getAction() == TripSupplies.Action.KEEP && entry.getQuantity() == 12));
		assertEquals(Map.of(Skill.SMITHING, 5000, Skill.CRAFTING, 5000), RegionalRoute.rewards(ELEMENTAL_WORKSHOP_I));
		assertEquals(Map.of(Skill.SMITHING, 7500, Skill.CRAFTING, 7500), RegionalRoute.rewards(ELEMENTAL_WORKSHOP_II));
		assertEquals(1, RegionalRoute.questPointsAt(EW2_FINISH));
	}

	@Test
	void firstWorkshopDoesNotDelayTheShieldForMissingSequelCoal()
	{
		statuses.put(ELEMENTAL_WORKSHOP_I, 0);
		statuses.put(ELEMENTAL_WORKSHOP_II, 1);
		var pack = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ELEMENTAL_WORKSHOP_BAR, 1, false)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.COAL, 8, false))), true);
		var route = new RegionalRoute(client, pack, EW1_ENTER.destination);
		assertEquals(1, route.elementalWorkshop.firstTarget);
		assertFalse(route.elementalWorkshop.first().contains(EW1_SMELT));
		assertTrue(route.elementalWorkshop.second(true).containsAll(List.of(EW2_ORE, EW2_SMELT)));
	}

	@Test
	void secondWorkshopKeepsTheBarInTheCoolingTankAndSkipsRepairedMachinery()
	{
		statuses.put(ELEMENTAL_WORKSHOP_II, 0);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_MAIN)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_FIRE_STATE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_EARTH_PIPE_1_STATE)).thenReturn(13);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_EARTH_PIPE_2_STATE)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_EARTH_PIPE_3_STATE)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_WATER_STATE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_AIR_COG1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_AIR_COG2)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_AIR_COG3)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_WATER_DOOR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_JIG_STATE)).thenReturn(3);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ELEMENTAL_WORKSHOP_HELM_BOOK, 1, false)),
			List.of(), Optional.empty(), false);
		var grinding = new RegionalRoute(client, items, new WorldPoint(1953, 5161, 2));
		assertTrue(grinding.elementalWorkshop.barInMachine);
		assertEquals(0, grinding.elementalWorkshop.secondTarget);
		assertEquals(List.of(EW2_QUENCH, EW2_DRY, EW2_PRIMED, EW2_EXTRACTOR, EW2_POWER, EW2_MIND_BAR, EW2_FINISH),
			grinding.elementalWorkshop.second(false));
		assertTrue(TripSupplies.regionalPack(items, EW2_QUENCH, grinding).entries.isEmpty());
	}

	@Test
	void secondWorkshopChecksMagicAtTheExtractorButCollectsAnAlreadyPoweredBar()
	{
		statuses.put(ELEMENTAL_WORKSHOP_II, 0);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_MAIN)).thenReturn(9);
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_MIND_JIG)).thenReturn(1);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(19);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ELEMENTAL_WORKSHOP_HELM_BOOK, 1, false)),
			List.of(), Optional.empty(), true);
		var extractor = new WorldPoint(1962, 5150, 0);
		assertTrue(new RegionalRoute(client, items, extractor).extend(empty(), Set.of()).blocked.get(EW2_POWER).contains("Magic 20"));
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(20);
		var ready = new RegionalRoute(client, items, extractor);
		assertEquals(EW2_POWER, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_MIND_JIG)).thenReturn(2);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(0);
		var charged = new RegionalRoute(client, items, extractor);
		assertEquals(List.of(EW2_MIND_BAR, EW2_FINISH), charged.elementalWorkshop.second(false));
	}

	@Test
	void workshopUsesTheObservedKeyRingAndRecoversAMissingHatchKey()
	{
		var config = mock(ConfigManager.class);
		when(config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "batteredkey")).thenReturn("true");
		var progress = new ElementalWorkshopProgress(client, config, EW2_ENTER.destination,
			id -> id == ItemID.FAVOUR_KEY_RING || id == ItemID.ELEMENTAL_WORKSHOP_HELM_BOOK ? 1 : 0,
			id -> 0, true, 4, false);
		assertTrue(progress.ringKey);
		assertEquals(List.of(EW2_ENTER, EW2_HATCH_KEY, EW2_HATCH), progress.second(false).subList(0, 3));
		when(config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "batteredkey")).thenReturn(null);
		var unconfirmed = new ElementalWorkshopProgress(client, config, EW2_ENTER.destination,
			id -> id == ItemID.FAVOUR_KEY_RING || id == ItemID.ELEMENTAL_WORKSHOP_HELM_BOOK ? 1 : 0,
			id -> 0, true, 4, false);
		assertEquals(EW2_KEY, unconfirmed.second(false).get(0));
	}

	@Test
	void eaglesPeakAllowsCurrentHunterWhileFirstLightRequiresBaseHunter()
	{
		statuses.put(EAGLES_PEAK, 1);
		when(client.getRealSkillLevel(Skill.HUNTER)).thenReturn(26);
		when(client.getBoostedSkillLevel(Skill.HUNTER)).thenReturn(26);
		when(client.getSkillExperience(Skill.HUNTER)).thenReturn(Experience.getXpForLevel(26));
		assertTrue(new RegionalRoute(client, null, EP_START.destination).extend(empty(), Set.of())
			.blocked.get(EP_START).contains("Hunter 27"));
		when(client.getBoostedSkillLevel(Skill.HUNTER)).thenReturn(27);
		assertTrue(new RegionalRoute(client, null, EP_START.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == EP_START));
		statuses.put(EAGLES_PEAK, 2);
		statuses.put(AT_FIRST_LIGHT, 1);
		when(client.getRealSkillLevel(Skill.HUNTER)).thenReturn(45);
		when(client.getBoostedSkillLevel(Skill.HUNTER)).thenReturn(46);
		when(client.getSkillExperience(Skill.HUNTER)).thenReturn(Experience.getXpForLevel(45));
		assertTrue(new RegionalRoute(client, null, AFL_START.destination).extend(empty(), Set.of())
			.blocked.get(AFL_START).contains("Hunter 46"));
	}

	@Test
	void eaglesPeakResumesIndependentFeatherChambersAndSkipsInsertedFeathers()
	{
		statuses.put(EAGLES_PEAK, 0);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_QUEST)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_NICKOLAUS_CHAT)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_PUZZLE3_WINCH1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_PUZZLE3_WINCH2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_PUZZLE3_NETTRAP)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_PUZZLE2_TRACKING)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_PUZZLE1_MECHBIRD3)).thenReturn(1);
		var disguise = List.of(new TripSupplies.Stack(ItemID.HUNTING_FAKE_BEAK, 1, false),
			new TripSupplies.Stack(ItemID.HUNTING_EAGLE_CAPE, 1, false));
		var items = new TripSupplies.Snapshot(disguise, disguise, Optional.empty(), true);
		var route = new RegionalRoute(client, items, new WorldPoint(1970, 4919, 2));
		var plan = route.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(EP_WINCHES, EP_BRONZE_TAKE)));
		assertEquals(EP_WINCHES, route.interiorStop(plan.chains));
		assertEquals(Set.of(EP_BRONZE_TAKE, EP_GOLD_TAKE), plan.requires.get(EP_DOOR));
		assertTrue(TripSupplies.regionalPack(items, EP_DOOR, route).entries.stream()
			.noneMatch(entry -> entry.getItemId() == ItemID.EAGLEPEAK_CRYSTAL_FEATHER2));
	}

	@Test
	void eaglesPeakBudgetsOneReplacementAndKeepsNickolausSpareDisguise()
	{
		statuses.put(EAGLES_PEAK, 0);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_QUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_NICKOLAUS_CHAT)).thenReturn(5);
		var worn = List.of(new TripSupplies.Stack(ItemID.HUNTING_FAKE_BEAK, 1, false),
			new TripSupplies.Stack(ItemID.HUNTING_EAGLE_CAPE, 1, false));
		var loneDisguise = new TripSupplies.Snapshot(List.of(), worn, Optional.empty(), true);
		var route = new RegionalRoute(client, loneDisguise, EP_TAILOR.destination);
		assertEquals(List.of(EP_FEATHERS, EP_TAILOR), route.eaglesPeak.prefix());
		var replacement = TripSupplies.regionalPack(loneDisguise, EP_TAILOR, route);
		assertTrue(replacement.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.HUNTING_EAGLE_FEATHER
			&& entry.getQuantity() == 5));
		assertTrue(replacement.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 25));
		var spare = new TripSupplies.Snapshot(worn, worn, Optional.empty(), true);
		var ready = new RegionalRoute(client, spare, EP_RESCUE.destination);
		assertTrue(ready.eaglesPeak.prefix().isEmpty());
		var rescue = TripSupplies.regionalPack(spare, EP_RESCUE, ready);
		assertTrue(rescue.entries.stream().allMatch(entry -> entry.getAction() == TripSupplies.Action.KEEP
			&& entry.getQuantity() == 1));
	}

	@Test
	void eaglesPeakRecoversMissingFerretAndProjectsHunterIntoFirstLight()
	{
		statuses.put(EAGLES_PEAK, 0);
		statuses.put(AT_FIRST_LIGHT, 1);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_QUEST)).thenReturn(35);
		when(client.getRealSkillLevel(Skill.HUNTER)).thenReturn(45);
		when(client.getBoostedSkillLevel(Skill.HUNTER)).thenReturn(45);
		when(client.getSkillExperience(Skill.HUNTER)).thenReturn(Experience.getXpForLevel(46) - 2500);
		var pack = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.HUNTING_BOX_TRAP, 1, false)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, pack, EP_FERRET.destination);
		assertTrue(route.eaglesPeak.boxTrapsUnlocked);
		assertEquals(List.of(EP_FERRET, EP_FINISH), route.eaglesPeak.suffix());
		var plan = route.extend(empty(), Set.of());
		assertEquals(Set.of(EP_FINISH), plan.requires.get(AFL_START));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == AFL_START && chain.contains(AFL_FINISH) && !chain.contains(AFL_TRAP)));
		assertEquals(2, RegionalRoute.questPointsAt(EP_FINISH));
		assertEquals(Map.of(Skill.HUNTER, 2500), RegionalRoute.rewards(EAGLES_PEAK));
		assertEquals(Map.of(Skill.HUNTER, 4500, Skill.CONSTRUCTION, 800, Skill.HERBLORE, 500),
			RegionalRoute.rewards(AT_FIRST_LIGHT));
	}

	@Test
	void firstLightReusesPartialPoulticeSuppliesAndOnlySourcesOneRemainingTail()
	{
		statuses.put(AT_FIRST_LIGHT, 0);
		when(client.getVarbitValue(VarbitID.AFL)).thenReturn(5);
		var items = new TripSupplies.Snapshot(List.of(ItemID.AFL_LEAF1, ItemID.HUNTING_JERBOA_TAIL, ItemID.HUNTING_BOX_TRAP)
			.stream().map(id -> new TripSupplies.Stack(id, 1, false)).collect(java.util.stream.Collectors.toList()),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, AFL_FOX.destination);
		assertEquals(List.of(AFL_STICKY, AFL_TAILS, AFL_MIX, AFL_HEAL), route.firstLight.remaining().subList(0, 4));
		var packing = TripSupplies.regionalPack(items, AFL_TAILS, route);
		assertTrue(packing.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
			&& entry.getItemId() == ItemID.HUNTING_JERBOA_TAIL && entry.getQuantity() == 1));
		assertTrue(packing.entries.stream().allMatch(entry -> entry.getAction() != TripSupplies.Action.BUY));
	}

	@Test
	void firstLightKeepsTheDeliveredReportAndUsesTheCostumeNeedle()
	{
		statuses.put(AT_FIRST_LIGHT, 0);
		when(client.getVarbitValue(VarbitID.AFL)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.AFL_REPORT)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(ItemID.HUNTING_JERBOA_TAIL, ItemID.AFL_FUR_PREPPED, ItemID.COSTUMENEEDLE)
			.stream().map(id -> new TripSupplies.Stack(id, 1, false)).collect(java.util.stream.Collectors.toList()),
			List.of(), Optional.empty(), false);
		var route = new RegionalRoute(client, items, new WorldPoint(1552, 9460, 0));
		assertEquals(List.of(AFL_BED, AFL_FINISH), route.firstLight.remaining());
		assertEquals(AFL_BED, route.interiorStop(route.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(items, AFL_BED, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COSTUMENEEDLE && entry.getAction() == TripSupplies.Action.KEEP));
		when(client.getVarbitValue(VarbitID.AFL_BEDREPAIR)).thenReturn(1);
		assertEquals(List.of(AFL_FINISH), new RegionalRoute(client, items, AFL_START.destination).firstLight.remaining());
	}

	@Test
	void eagleTravelUsesTheHubAndChecksRopeAndReturnAccess()
	{
		var peak = EaglesPeakProgress.ENTRANCE;
		var jungle = EagleTravel.Outpost.JUNGLE.approach;
		var desert = EagleTravel.Outpost.DESERT.approach;
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ROPE, 1, false)),
			List.of(), Optional.empty(), true);
		assertNull(EagleTravel.observe(client, items, false).best(peak, jungle, true));
		assertNull(EagleTravel.observe(client, null, true).best(peak, jungle, true));
		var unlocked = EagleTravel.observe(client, items, true);
		assertNotNull(unlocked.best(peak, jungle, true));
		assertNull(unlocked.best(jungle, peak, true));
		assertNull(unlocked.best(peak, desert, true));
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_UNBLOCKED_JUNGLE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.EAGLEPEAK_UNBLOCKED_DESERT)).thenReturn(1);
		var grown = EagleTravel.observe(client, items, true);
		assertNotNull(grown.best(jungle, peak, true));
		assertNotNull(grown.best(peak, desert, true));
		assertNull(grown.best(jungle, desert, true));
		var quetzal = VarlamoreTravel.best(new WorldPoint(1697, 3140, 0), AFL_START.destination, true, true, false);
		assertTrue(quetzal.instruction.contains("Hunter Guild"));
	}

	@Test
	void monkeyTwoNeedsTheGrandTreeFlightAndUsesBaseStartSkills()
	{
		statuses.put(MONKEY_MADNESS_II, 1);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(69);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(70);
		when(client.getVarbitValue(VarbitID.ZEP_QUEST)).thenReturn(110);
		var pendingFlight = new RegionalRoute(client, null, MM2_START.destination).extend(empty(), Set.of());
		assertTrue(pendingFlight.chains.contains(List.of(EJ_GRAND_TREE)));
		assertEquals(Set.of(EJ_GRAND_TREE), pendingFlight.requires.get(MM2_START));
		when(client.getVarbitValue(VarbitID.ZEP_MULTI_GNO)).thenReturn(1);
		var unlocked = new RegionalRoute(client, null, MM2_START.destination).extend(empty(), Set.of());
		assertFalse(unlocked.requires.getOrDefault(MM2_START, Set.of()).contains(EJ_GRAND_TREE));
		assertTrue(unlocked.chains.stream().anyMatch(chain -> chain.get(0) == MM2_START));
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(68);
		when(client.getBoostedSkillLevel(Skill.SLAYER)).thenReturn(69);
		assertTrue(new RegionalRoute(client, null, MM2_START.destination).extend(empty(), Set.of())
			.blocked.get(MM2_START).contains("Slayer 69"));
		assertEquals(4, RegionalRoute.questPointsAt(MM2_FINISH));
		assertEquals(Map.of(Skill.SLAYER, 80000, Skill.AGILITY, 60000, Skill.THIEVING, 50000, Skill.HUNTER, 50000),
			RegionalRoute.rewards(MONKEY_MADNESS_II));
	}

	@Test
	void monkeyTwoForecastsTheFlightOnlyAfterEnlightenedJourney()
	{
		statuses.put(MONKEY_MADNESS_II, 1);
		statuses.put(ENLIGHTENED_JOURNEY, 0);
		statuses.put(WATCHTOWER, 0);
		when(client.getVarbitValue(VarbitID.ZEP_QUEST)).thenReturn(100);
		when(client.getVarpValue(VarPlayerID.ITWATCHTOWER)).thenReturn(12);
		for (int flag : WatchtowerProgress.PILLARS) when(client.getVarbitValue(flag)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(69);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(70);
		var plan = new RegionalRoute(client, null, MM2_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(EJ_FINISH), plan.requires.get(EJ_GRAND_TREE));
		assertEquals(Set.of(WT_FINISH, EJ_FINISH, EJ_GRAND_TREE), plan.requires.get(MM2_START));
		for (boolean ironman : List.of(false, true))
		{
			var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), ironman);
			var route = new RegionalRoute(client, items, EJ_GRAND_TREE.destination);
			var logs = TripSupplies.regionalPack(items, EJ_GRAND_TREE, route).entries.stream()
				.filter(entry -> entry.getItemId() == ItemID.MAGIC_LOGS).findFirst().orElseThrow();
			assertEquals(ironman ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY, logs.getAction());
			assertEquals(3, logs.getQuantity());
			assertEquals("", logs.getDetail());
		}
	}

	@Test
	void monkeyTwoReusesPartiallyDecodedNotesAndObservedTranslation()
	{
		statuses.put(MONKEY_MADNESS_II, 0);
		when(client.getVarbitValue(VarbitID.MM2_PROGRESS)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.MM2_ANTIAS_CLUE)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(
			new TripSupplies.Stack(ItemID.MM2_MYSTERIOUS_NOTE_HEATED, 1, false),
			new TripSupplies.Stack(ItemID.MM2_BRUSH_GRAPEJUICE, 1, false)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, MM2_SEARCH.destination);
		assertEquals(MM2_GRAPES, route.monkeyTwo.remaining().get(0));
		assertEquals(Set.of(ItemID.MM2_MYSTERIOUS_NOTE_HEATED, ItemID.MM2_BRUSH_GRAPEJUICE),
			TripSupplies.regionalPack(items, MM2_GRAPES, route).entries.stream().map(TripSupplies.Entry::getItemId)
				.collect(java.util.stream.Collectors.toSet()));
		var config = mock(ConfigManager.class);
		when(config.getRSProfileKey()).thenReturn("observed-player");
		when(config.getRSProfileConfiguration("questweaver", "monkeyMadnessTwoTriedTranslation")).thenReturn("true");
		assertEquals(MM2_KING_NOTE, new MonkeyMadnessTwoProgress(client, config, 6, MM2_START.destination, id -> 0).remaining().get(0));
		assertEquals(MM2_BOOK, new MonkeyMadnessTwoProgress(client, null, 6, MM2_START.destination, id -> 0).remaining().get(0));
	}

	@Test
	void monkeyTwoChoosesKrukRouteFromGearAndResumesFromTheShortcut()
	{
		Set<Integer> gear = Set.of(ItemID.WOODPLANK, ItemID.KNIFE, ItemID.BRONZE_PICKAXE);
		var ready = new MonkeyMadnessTwoProgress(client, null, 40, MM2_TRACK.destination, id -> gear.contains(id) ? 1 : 0);
		assertEquals(MM2_TANK, ready.remaining().get(0));
		assertEquals(MM2_AGILITY, new MonkeyMadnessTwoProgress(client, null, 40, MM2_TRACK.destination, id -> 0)
			.remaining().get(0));
		when(client.getVarbitValue(VarbitID.MM2_MAZE_RETURN)).thenReturn(1);
		assertEquals(MM2_KRUK, new MonkeyMadnessTwoProgress(client, null, 40, MM2_TRACK.destination, id -> 0)
			.remaining().get(0));
	}

	@Test
	void monkeyTwoUsesIndependentCommanderFlagsAndPreservesPlatformProgress()
	{
		statuses.put(MONKEY_MADNESS_II, 0);
		when(client.getVarbitValue(VarbitID.MM2_PROGRESS)).thenReturn(60);
		var both = new RegionalRoute(client, null, MM2_KEEF.destination).extend(empty(), Set.of());
		assertTrue(both.chains.contains(List.of(MM2_KOB)));
		assertTrue(both.chains.contains(List.of(MM2_KEEF)));
		assertEquals(Set.of(MM2_KOB, MM2_KEEF), both.requires.get(MM2_LEADERS));
		when(client.getVarbitValue(VarbitID.MM2_OGRE_DEFEATED)).thenReturn(1);
		assertEquals(MM2_KOB, new RegionalRoute(client, null, MM2_KEEF.destination).monkeyTwo.remaining().get(0));
		when(client.getVarbitValue(VarbitID.MM2_PROGRESS)).thenReturn(71);
		when(client.getVarbitValue(VarbitID.MM2_PLATFORM_TARGETS)).thenReturn(0b001111);
		var platform = new RegionalRoute(client, null, new WorldPoint(2098, 5413, 2));
		assertEquals(2, platform.monkeyTwo.charges);
		assertEquals(MM2_CHARGES, platform.interiorStop(platform.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.MM2_PLATFORM_TARGETS)).thenReturn(63);
		assertEquals(MM2_GARKOR_LAB, new RegionalRoute(client, null, MM2_PLATFORM.destination).monkeyTwo.remaining().get(0));
	}

	@Test
	void apeAtollTravelUsesOnlyCarriedSpellSuppliesAndTheObservedRoyalSeedPod()
	{
		var start = new WorldPoint(3210, 3222, 0);
		var destination = MM2_GARKOR.destination;
		var supplies = new TripSupplies.Snapshot(List.of(
			new TripSupplies.Stack(ItemID.BANANA, 1, false),
			new TripSupplies.Stack(ItemID.LAWRUNE, 2, false),
			new TripSupplies.Stack(ItemID.FIRERUNE, 2, false),
			new TripSupplies.Stack(ItemID.WATERRUNE, 2, false),
			new TripSupplies.Stack(ItemID.MM2_ROYAL_SEED_POD, 1, false)), List.of(), Optional.empty(), false);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(64);
		var transport = ApeAtollTravel.observe(client, supplies, true, true, true);
		assertEquals("Cast Ape Atoll Teleport", transport.best(start, destination, true, false).overlay.get(1));
		assertEquals("Travel to Ape Atoll", transport.best(start, destination, false, false).overlay.get(1));
		assertEquals("Commune with the royal seed pod", transport.best(start, MM2_START.destination, true, false).overlay.get(1));
		when(client.getVarbitValue(VarbitID.INSIDE_WILDERNESS)).thenReturn(1);
		assertNull(ApeAtollTravel.observe(client, supplies, true, true, true).best(start, MM2_START.destination, true, false));
	}

	@Test
	void watchtowerStartsBeforeTheLaterSkillsAndSeparatesMarketFromBridge()
	{
		statuses.put(WATCHTOWER, 1);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(17);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(17);
		assertTrue(new RegionalRoute(client, null, WT_START.destination).extend(empty(), Set.of())
			.blocked.get(WT_START).contains("Agility 18"));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(18);
		assertTrue(new RegionalRoute(client, null, WT_START.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == WT_START && chain.contains(WT_CAKE)));
		statuses.put(WATCHTOWER, 0);
		when(client.getVarpValue(VarPlayerID.ITWATCHTOWER)).thenReturn(4);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(24);
		var plan = new RegionalRoute(client, null, WT_GATE.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(WT_CAKE)));
		assertTrue(plan.blocked.get(WT_BRIDGE).contains("Agility 25"));
	}

	@Test
	void watchtowerResumesRelicDeliveriesAndWithdrawsOnlyMissingSupplies()
	{
		statuses.put(WATCHTOWER, 0);
		when(client.getVarpValue(VarPlayerID.ITWATCHTOWER)).thenReturn(2);
		var items = new TripSupplies.Snapshot(List.of(ItemID.OGRETOOTH, ItemID.STOLEN_GOLD, ItemID.RELICPART3)
			.stream().map(id -> new TripSupplies.Stack(id, 1, false)).collect(java.util.stream.Collectors.toList()),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.ROPE, 1, false))), true);
		var route = new RegionalRoute(client, items, WT_TOBAN_ENTER.destination);
		var stops = route.watchtower.remaining();
		assertEquals(List.of(WT_GREW_RETURN, WT_OG_RETURN, WT_RELIC, WT_GATE), stops.subList(0, 4));
		var pack = TripSupplies.regionalPack(items, WT_GREW_RETURN, route);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ROPE
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.OGRETOOTH
			&& entry.getAction() == TripSupplies.Action.KEEP));
	}

	@Test
	void watchtowerResumesTheSkavidTourFromCharacterEvidence()
	{
		var config = mock(ConfigManager.class);
		when(config.getRSProfileKey()).thenReturn("first-character");
		for (int i = 1; i <= 4; i++)
			when(config.getRSProfileConfiguration("questweaver", "watchtowerSKAVID_" + i)).thenReturn("true");
		var restored = new WatchtowerProgress(client, config, 6, WT_CAVES.destination, item -> item == ItemID.SKAVIDMAP ? 1 : 0);
		assertEquals(WT_MAD, restored.remaining().get(0));
		when(config.getRSProfileKey()).thenReturn("second-character");
		for (int i = 1; i <= 4; i++)
			when(config.getRSProfileConfiguration("questweaver", "watchtowerSKAVID_" + i)).thenReturn(null);
		var separate = new WatchtowerProgress(client, config, 6, WT_CAVES.destination, item -> item == ItemID.SKAVIDMAP ? 1 : 0);
		assertEquals(WT_CAVES, separate.remaining().get(0));
	}

	@Test
	void watchtowerRecoversEntrySuppliesAndSkipsDefeatedShamans()
	{
		statuses.put(WATCHTOWER, 0);
		when(client.getVarpValue(VarPlayerID.ITWATCHTOWER)).thenReturn(10);
		for (int flag : List.of(VarbitID.WATCHTOWER_SHAMAN_1, VarbitID.WATCHTOWER_SHAMAN_2,
			VarbitID.WATCHTOWER_SHAMAN_3, VarbitID.WATCHTOWER_SHAMAN_4, VarbitID.WATCHTOWER_SHAMAN_5))
			when(client.getVarbitValue(flag)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(ItemID.MAGIC_OGRE_POTION, ItemID.POWERING_CRYSTAL1, ItemID.POWERING_CRYSTAL2)
			.stream().map(id -> new TripSupplies.Stack(id, 1, false)).collect(java.util.stream.Collectors.toList()),
			List.of(), Optional.empty(), false);
		var outside = new RegionalRoute(client, items, WT_REENTER.destination);
		assertEquals(List.of(WT_MAP, WT_NIGHTSHADE, WT_REENTER, WT_SHAMANS, WT_MINE),
			outside.watchtower.remaining().subList(0, 5));
		var inside = new RegionalRoute(client, items, WT_SHAMANS.destination);
		assertEquals(1, inside.watchtower.missingShamans);
		assertEquals(WT_SHAMANS, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(items, WT_SHAMANS, inside).entries.stream()
			.noneMatch(entry -> entry.getItemId() == ItemID.NIGHTSHADE));
		when(client.getVarbitValue(VarbitID.WATCHTOWER_SHAMAN_6)).thenReturn(1);
		var cleared = new RegionalRoute(client, items, WT_MINE.destination);
		assertEquals(List.of(WT_CYAN, WT_MINE, WT_CRYSTALS, WT_PILLARS, WT_FINISH), cleared.watchtower.remaining());
	}

	@Test
	void watchtowerKeepsPlacedCrystalsAndOffersTheScrollOnlyWhenObserved()
	{
		statuses.put(WATCHTOWER, 0);
		when(client.getVarpValue(VarPlayerID.ITWATCHTOWER)).thenReturn(12);
		for (int flag : WatchtowerProgress.PILLARS) when(client.getVarbitValue(flag)).thenReturn(1);
		assertEquals(List.of(WT_FINISH), new RegionalRoute(client, null, WT_FINISH.destination).watchtower.remaining());
		assertEquals(4, RegionalRoute.questPointsAt(WT_FINISH));
		assertEquals(Map.of(Skill.MAGIC, 15250), RegionalRoute.rewards(WATCHTOWER));
		statuses.put(WATCHTOWER, 2);
		var withScroll = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.WATCHTOWERSPELL, 1, false)),
			List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, withScroll, WT_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(WT_SCROLL)));
		assertFalse(new RegionalRoute(client, null, WT_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(WT_SCROLL)));
	}

	@Test
	void journeyStartsWithTwentyPointsAndProjectsItsExactRewards()
	{
		statuses.put(ENLIGHTENED_JOURNEY, 1);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(19);
		assertTrue(new RegionalRoute(client, null, EJ_START.destination).extend(empty(), Set.of())
			.blocked.get(EJ_START).contains("20 quest points"));
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(20);
		when(client.getRealSkillLevel(Skill.FARMING)).thenReturn(29);
		when(client.getBoostedSkillLevel(Skill.FARMING)).thenReturn(30);
		var plan = new RegionalRoute(client, null, EJ_START.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == EJ_START && chain.contains(EJ_PROTOTYPE)));
		assertEquals(1, RegionalRoute.questPointsAt(EJ_FINISH));
		assertEquals(Map.of(Skill.FIREMAKING, 4000, Skill.FARMING, 3000, Skill.CRAFTING, 2000, Skill.WOODCUTTING, 1500),
			RegionalRoute.rewards(ENLIGHTENED_JOURNEY));
	}

	@Test
	void journeyKeepsBranchesAndMaterialDeliveryIndependent()
	{
		statuses.put(ENLIGHTENED_JOURNEY, 0);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.ZEP_QUEST)).thenReturn(70);
		for (int flag : List.of(VarbitID.ZEP_RDYE, VarbitID.ZEP_YDYE, VarbitID.ZEP_SILK,
			VarbitID.ZEP_SANDBAGS, VarbitID.ZEP_LOGS))
			when(client.getVarbitValue(flag)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var route = new RegionalRoute(client, items, JourneyProgress.AUGUSTE);
		var plan = route.extend(empty(), Set.of());
		assertEquals(Set.of(EJ_MATERIALS, EJ_BUY_BRANCHES), plan.requires.get(EJ_BASKET));
		assertEquals(List.of(ItemID.BOWL_EMPTY), TripSupplies.regionalPack(items, EJ_MATERIALS, route).entries.stream()
			.map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
	}

	@Test
	void ironmanJourneyUsesProfileObservedGrowthAndPrunesOnlyUntilEnoughBranchesAreOwned()
	{
		var config = mock(ConfigManager.class);
		when(config.getRSProfileKey()).thenReturn("willow-profile");
		when(config.getRSProfileConfiguration("questweaver", "journeyWillowTAVERLEY")).thenReturn("15,1000");
		var waiting = new JourneyProgress(client, config, 80, JourneyProgress.AUGUSTE, item -> 0, true, 1020);
		assertEquals(JourneyProgress.Patch.TAVERLEY, waiting.patch);
		assertEquals(20, waiting.waitMinutes);
		assertEquals(EJ_WAIT_TREE, waiting.willow().get(0));
		var due = new JourneyProgress(client, config, 80, JourneyProgress.AUGUSTE, item -> 0, true, 1041);
		assertEquals(EJ_CHECK_HEALTH, due.willow().get(0));
		when(client.getVarbitValue(JourneyProgress.Patch.TAVERLEY.varbit)).thenReturn(192);
		var mature = new JourneyProgress(client, config, 80, JourneyProgress.Patch.TAVERLEY.point, item -> 0, true, 1041);
		assertEquals(List.of(EJ_PRUNE), mature.willow());
		verify(config).setRSProfileConfiguration("questweaver", "journeyWillowTAVERLEY", "192,1041");
		assertTrue(new JourneyProgress(client, config, 80, JourneyProgress.Patch.TAVERLEY.point,
			item -> item == ItemID.WILLOW_BRANCH ? 12 : 0, true, 1041).willow().isEmpty());
		statuses.put(ENLIGHTENED_JOURNEY, 0);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.ZEP_QUEST)).thenReturn(70);
		when(client.getVarbitValue(JourneyProgress.Patch.TAVERLEY.varbit)).thenReturn(16);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, JourneyProgress.Patch.TAVERLEY.point);
		var plan = route.extend(empty(), Set.of());
		assertTrue(route.passiveWait(EJ_WAIT_TREE));
		assertTrue(plan.chains.contains(List.of(EJ_SAND, EJ_MATERIALS)));
		assertEquals(Set.of(EJ_MATERIALS, EJ_PRUNE), plan.requires.get(EJ_BASKET));
	}

	@Test
	void journeyFlightContinuesFromVisibleControlsAndGrandTreeUnlockUsesItsOwnFlag()
	{
		statuses.put(ENLIGHTENED_JOURNEY, 0);
		when(client.getVarbitValue(VarbitID.ZEP_QUEST)).thenReturn(90);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var route = new RegionalRoute(client, items, JourneyProgress.AUGUSTE);
		assertEquals(List.of(EJ_LAUNCH, EJ_FLIGHT, EJ_FINISH), route.journey.suffix());
		assertTrue(TripSupplies.regionalPack(items, EJ_LAUNCH, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.LOGS && entry.getQuantity() == 10));
		var controls = mock(Widget.class);
		when(controls.getText()).thenReturn("Balloon Controls");
		when(client.getWidget(471, 1)).thenReturn(controls);
		assertEquals(List.of(EJ_FLIGHT, EJ_FINISH),
			new RegionalRoute(client, items, JourneyProgress.AUGUSTE).journey.suffix());

		statuses.put(ENLIGHTENED_JOURNEY, 2);
		statuses.put(MONKEY_MADNESS_II, 1);
		when(client.getVarbitValue(VarbitID.ZEP_QUEST)).thenReturn(110);
		assertTrue(new RegionalRoute(client, items, JourneyProgress.AUGUSTE).extend(empty(), Set.of())
			.chains.contains(List.of(EJ_GRAND_TREE)));
		when(client.getVarbitValue(VarbitID.ZEP_IF_CURRENT_MAP)).thenReturn(7);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(59);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(59);
		var inFlight = new RegionalRoute(client, items, JourneyProgress.AUGUSTE);
		assertEquals(EJ_GRAND_TREE, inFlight.interiorStop(inFlight.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(items, EJ_GRAND_TREE, inFlight).entries.isEmpty());
		when(client.getVarbitValue(VarbitID.ZEP_MULTI_GNO)).thenReturn(1);
		assertFalse(new RegionalRoute(client, items, JourneyProgress.AUGUSTE).extend(empty(), Set.of())
			.chains.contains(List.of(EJ_GRAND_TREE)));
	}

	@Test
	void balloonTransportChecksUnlockWeightAndCurrentUnnotedFuel()
	{
		var from = BalloonTravel.Station.TAV.point;
		var to = BalloonTravel.Station.GRAND_TREE.point;
		var fuel = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.MAGIC_LOGS, 1, false)),
			List.of(), Optional.empty(), false);
		assertNull(BalloonTravel.observe(client, fuel, true, true).best(from, to, true));
		when(client.getVarbitValue(VarbitID.ZEP_MULTI_GNO)).thenReturn(1);
		when(client.getWeight()).thenReturn(40);
		var transport = BalloonTravel.observe(client, fuel, true, true);
		assertNotNull(transport.best(from, to, true));
		assertNull(transport.best(from, to, false));
		when(client.getWeight()).thenReturn(41);
		assertNull(BalloonTravel.observe(client, fuel, true, true).best(from, to, true));
		when(client.getWeight()).thenReturn(0);
		var banked = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.MAGIC_LOGS, 1, true)),
			List.of(), Optional.of(fuel.inventory), false);
		assertNull(BalloonTravel.observe(client, banked, true, true).best(from, to, true));
	}

	@Test
	void elidStartsWithoutSkillGatesAndSchedulesIndependentChannels()
	{
		statuses.put(SPIRITS_OF_THE_ELID, 1);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, ELID_START.destination).extend(empty(), Set.of());
		assertTrue(route.chains.stream().anyMatch(chain -> chain.get(0) == ELID_START && chain.contains(ELID_ROBE_DOOR)));
		assertTrue(route.chains.contains(List.of(ELID_GREY, ELID_GREY_DOOR, ELID_MINE)));
		assertEquals(Set.of(ELID_ROBE_DOOR), route.requires.get(ELID_WHITE));
		assertEquals(Set.of(ELID_THIEVE, ELID_MINE, ELID_SHOOT), route.requires.get(ELID_NORTH));
		assertEquals(2, RegionalRoute.questPointsAt(ELID_FINISH));
		for (boolean ironman : List.of(true, false))
		{
			var supplies = new TripSupplies.Snapshot(List.of(), List.of(),
				Optional.of(List.of(new TripSupplies.Stack(ItemID.THREAD, 1, false))), ironman);
			var sewing = new RegionalRoute(client, supplies, ELID_SEW_TOP.destination);
			var pack = TripSupplies.regionalPack(supplies, ELID_SEW_TOP, sewing);
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NEEDLE
				&& entry.getAction() == (ironman ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)
				&& entry.getDetail().isEmpty()));
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.THREAD
				&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		}
		when(client.getRealSkillLevel(Skill.ATTACK)).thenReturn(40);
		var spear = new TripSupplies.Stack(ItemID.TBWT_RUNE_SPEAR_KP, 1, false);
		var bankedSpear = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(spear)), true);
		var fight = new RegionalRoute(client, bankedSpear, ELID_WHITE.destination);
		assertTrue(TripSupplies.regionalPack(bankedSpear, ELID_WHITE, fight).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.TBWT_RUNE_SPEAR_KP
				&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertEquals(Map.of(Skill.PRAYER, 8000, Skill.THIEVING, 1000, Skill.MAGIC, 1000),
			RegionalRoute.rewards(SPIRITS_OF_THE_ELID));
	}

	@Test
	void elidUsesBoostableChecksAndKeepsOtherChannelsAvailable()
	{
		statuses.put(SPIRITS_OF_THE_ELID, 0);
		when(client.getVarbitValue(VarbitID.ELIDQUEST)).thenReturn(27);
		when(client.getVarbitValue(VarbitID.ELID_WHITEGOLEM)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ELID_THIEVINGCHANNEL)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ELID_GREYGOLEM)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(36);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(36);
		var emptyBag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var blocked = new RegionalRoute(client, emptyBag, ELID_MINE.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(ELID_MINE).contains("Mining 37"));
		assertTrue(blocked.chains.contains(List.of(ELID_BLACK, ELID_BLACK_DOOR, ELID_SHOOT)));
		assertTrue(blocked.chains.stream().noneMatch(chain -> chain.contains(ELID_WHITE) || chain.contains(ELID_FINISH)));
		var stout = new TripSupplies.Stack(ItemID.DWARVEN_STOUT, 1, false);
		var bag = new TripSupplies.Snapshot(List.of(stout), List.of(), Optional.empty(), true);
		var ready = new RegionalRoute(client, bag, ELID_MINE.destination);
		assertEquals(Set.of(ELID_MINE, ELID_SHOOT), ready.extend(empty(), Set.of()).requires.get(ELID_NORTH));
		assertTrue(TripSupplies.regionalPack(bag, ELID_MINE, ready).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.DWARVEN_STOUT && e.getAction() == TripSupplies.Action.KEEP));
	}

	@Test
	void elidRepairsOnlyTheMissingRobeAndRequiresTheStandardSpellbook()
	{
		statuses.put(SPIRITS_OF_THE_ELID, 0);
		when(client.getVarbitValue(VarbitID.ELIDQUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ELID_BALLAD, 1, false),
			new TripSupplies.Stack(ItemID.ELID_ROBETOP, 1, false), new TripSupplies.Stack(ItemID.ELID_ROBEBOTTOMS_TORN, 1, false)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, bag, ELID_KEY.destination);
		assertEquals(List.of(ELID_SEW_BOTTOM, ELID_KEY, ELID_ENTER, ELID_ROBE_DOOR), route.elid.prefix());
		assertTrue(route.extend(empty(), Set.of()).blocked.get(ELID_KEY).contains("standard spellbook"));
	}

	@Test
	void elidBringsTheSoleBeforeDescendingAndResumesWithTheStatuette()
	{
		statuses.put(SPIRITS_OF_THE_ELID, 0);
		when(client.getVarbitValue(VarbitID.ELIDQUEST)).thenReturn(40);
		var kit = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ELID_SHOES, 1, false)),
			List.of(), Optional.empty(), true);
		var outside = new RegionalRoute(client, kit, ELID_MAYOR.destination);
		assertEquals(List.of(ELID_SOLE, ELID_CREVICE, ELID_GENIE, ELID_TRADE), outside.elid.suffix().subList(0, 4));
		when(client.getVarbitValue(VarbitID.ELIDQUEST)).thenReturn(55);
		var prize = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ELID_STATUETTE, 1, false)),
			List.of(), Optional.empty(), true);
		var inside = new RegionalRoute(client, prize, ELID_TRADE.destination);
		assertEquals(List.of(ELID_CREVICE_OUT, ELID_FINISH), inside.elid.suffix());
		assertEquals(ELID_CREVICE_OUT, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void elidUnlocksNardahRestorationForLaterDesertCombat()
	{
		statuses.put(BENEATH_CURSED_SANDS, 0);
		when(client.getVarbitValue(VarbitID.BCS)).thenReturn(92);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(17);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var atShrine = new RegionalRoute(client, bag, ELID_FINISH.destination);
		var supplies = TripSupplies.regionalPack(bag, BCS_AKH_START, atShrine);
		assertTrue(supplies.instructions.stream()
			.anyMatch(line -> line.contains("restored Elidinis statuette")));
		assertTrue(supplies.entries.stream().anyMatch(entry -> entry.getDetail().contains("restored Nardah fountain")));
		statuses.put(SPIRITS_OF_THE_ELID, 1);
		var locked = new RegionalRoute(client, bag, ELID_FINISH.destination);
		assertFalse(locked.nardahRestoration);
		assertFalse(locked.nardahFountain);
	}

	@Test
	void cursedSandsUsesBaseLevelsAndProjectsTheContactHandoff()
	{
		statuses.put(CONTACT, 1);
		statuses.put(BENEATH_CURSED_SANDS, 1);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(61);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(70);
		var gated = new RegionalRoute(client, bag, BCS_START.destination).extend(empty(), Set.of());
		assertTrue(gated.blocked.get(BCS_START).contains("Agility 62"));
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(62);
		var route = new RegionalRoute(client, bag, BCS_START.destination);
		var open = route.extend(empty(), Set.of());
		assertTrue(open.requires.get(BCS_START).contains(CT_FINISH));
		var sands = open.chains.stream().filter(chain -> chain.get(0) == BCS_START).findFirst().orElseThrow();
		assertTrue(sands.indexOf(BCS_FURNACE) < sands.indexOf(BCS_DIG));
		assertTrue(sands.indexOf(BCS_LEVER_N) < sands.indexOf(BCS_RIDDLE));
		assertTrue(sands.indexOf(BCS_CHAMPION) < sands.indexOf(BCS_CHEMISTRY));
		assertTrue(sands.indexOf(BCS_CHEMISTRY) < sands.indexOf(BCS_AKH));
		assertEquals(Set.copyOf(sands).size(), sands.size());
		assertEquals(Map.of(Skill.AGILITY, 50000), RegionalRoute.rewards(BENEATH_CURSED_SANDS));
		assertEquals(2, RegionalRoute.questPointsAt(BCS_FINISH));
	}

	@Test
	void cursedSandsResumesFromAMouldOrTabletWithoutRepeatingEarlierFurnaceWork()
	{
		statuses.put(BENEATH_CURSED_SANDS, 0);
		when(client.getVarbitValue(VarbitID.BCS)).thenReturn(34);
		when(client.getVarbitValue(VarbitID.BCS_FOUND_MOULD)).thenReturn(2);
		var mould = new TripSupplies.Stack(ItemID.BCS_EMBLEM_MOULD, 1, false);
		var bank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(mould)), true);
		var ready = new RegionalRoute(client, bank, BCS_CAST.destination);
		assertEquals(List.of(BCS_CAST, BCS_PILLAR, BCS_ROTATE), ready.cursedSands.remaining().subList(0, 3));
		var pack = TripSupplies.regionalPack(bank, BCS_CAST, ready);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.BCS_EMBLEM_MOULD
			&& e.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().noneMatch(e -> e.getItemId() == ItemID.COAL || e.getItemId() == ItemID.TINDERBOX));
		var spade = new TripSupplies.Stack(ItemID.SPADE, 1, false);
		var tools = new TripSupplies.Snapshot(List.of(spade), List.of(), Optional.empty(), true);
		var lostChest = new RegionalRoute(client, tools, BCS_CAST.destination).cursedSands.remaining();
		assertEquals(List.of(BCS_RUINS_OUT_DIG, BCS_DIG, BCS_OPEN_CHEST), lostChest.subList(0, 3));
		assertFalse(lostChest.contains(BCS_WELL));
	}

	@Test
	void cursedSandsPreservesSolvedTombWorkAndReentersTheAkhFight()
	{
		statuses.put(BENEATH_CURSED_SANDS, 0);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		when(client.getVarbitValue(VarbitID.BCS)).thenReturn(46);
		var riddle = new RegionalRoute(client, bag, BCS_RIDDLE.destination);
		assertEquals(BCS_RIDDLE, riddle.interiorStop(riddle.extend(empty(), Set.of()).chains));
		assertFalse(riddle.cursedSands.remaining().contains(BCS_LEVER_S));
		when(client.getVarbitValue(VarbitID.BCS)).thenReturn(56);
		var lostKey = new RegionalRoute(client, bag, BCS_MAGES.destination).cursedSands.remaining();
		assertEquals(List.of(BCS_DOWN, BCS_RIDDLE_DOOR, BCS_TOMB_DOOR, BCS_KEY), lostKey.subList(0, 4));
		assertFalse(lostKey.contains(BCS_RIDDLE));
		when(client.getVarbitValue(VarbitID.BCS)).thenReturn(98);
		var outside = new RegionalRoute(client, bag, BCS_AKH_START.destination);
		assertEquals(List.of(BCS_AKH_START, BCS_AKH), outside.cursedSands.remaining().subList(0, 2));
		when(client.isInInstancedRegion()).thenReturn(true);
		var inside = new RegionalRoute(client, bag, BCS_AKH_START.destination);
		assertEquals(BCS_AKH, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void cursedSandsTracksTheTimedSouthernLeverFromTheScene()
	{
		var view = mock(WorldView.class);
		var scene = mock(Scene.class);
		var tile = mock(Tile.class);
		var lever = mock(GameObject.class);
		when(client.getTopLevelWorldView()).thenReturn(view);
		when(view.getScene()).thenReturn(scene);
		when(view.getBaseX()).thenReturn(3392);
		when(view.getBaseY()).thenReturn(9216);
		when(view.getSizeX()).thenReturn(104);
		when(view.getSizeY()).thenReturn(104);
		var tiles = new Tile[4][104][104];
		tiles[0][47][9] = tile;
		when(scene.getTiles()).thenReturn(tiles);
		when(tile.getGameObjects()).thenReturn(new GameObject[]{lever});
		when(lever.getId()).thenReturn(ObjectID.BCS_TOMB_LEVER_ON);
		var pulled = new CursedSandsProgress(client, 44, BCS_LEVER_S.destination, ignored -> false, ignored -> false);
		assertEquals(BCS_LEVER_N, pulled.remaining().get(0));
		when(lever.getId()).thenReturn(-1);
		var reset = new CursedSandsProgress(client, 44, BCS_LEVER_S.destination, ignored -> false, ignored -> false);
		assertEquals(List.of(BCS_LEVER_S, BCS_LEVER_N), reset.remaining().subList(0, 2));
	}

	@Test
	void cursedSandsClaimsOnlyOwedRewardsAndUsesObservedCircletCharges()
	{
		when(client.getVarbitValue(VarbitID.BCS_OWED_CIRCLET)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var after = new RegionalRoute(client, bag, BCS_FINISH.destination).extend(empty(), Set.of());
		assertTrue(after.chains.contains(List.of(BCS_CIRCLET)));
		assertFalse(after.chains.contains(List.of(BCS_PARTISAN)));
		statuses.put(BENEATH_CURSED_SANDS, 0);
		when(client.getVarbitValue(VarbitID.BCS)).thenReturn(92);
		when(client.getVarbitValue(VarbitID.BUFF_WATER_CIRCLET_CHARGES)).thenReturn(6);
		var circlet = new TripSupplies.Stack(ItemID.WATER_CIRCLET_CHARGED, 1, false);
		var wearing = new TripSupplies.Snapshot(List.of(), List.of(circlet), Optional.empty(), true);
		var fight = new RegionalRoute(client, wearing, BCS_AKH_START.destination);
		assertTrue(TripSupplies.regionalPack(wearing, BCS_AKH_START, fight).entries.stream()
			.noneMatch(e -> e.getItemId() == ItemID.WATER_SKIN4));
		when(client.getVarbitValue(VarbitID.BUFF_WATER_CIRCLET_CHARGES)).thenReturn(1);
		var nearlyEmpty = new RegionalRoute(client, wearing, BCS_AKH_START.destination);
		assertTrue(TripSupplies.regionalPack(wearing, BCS_AKH_START, nearlyEmpty).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.WATER_SKIN4));
	}

	@Test
	void necropolisTravelRequiresTheVisitedRingAndAnUnlockedChargedSceptre()
	{
		var from = new WorldPoint(3108, 3149, 0);
		var to = CursedSandsProgress.NECROPOLIS_OBELISK;
		var locked = new FairyTravel.Access(true, true, true, false, false);
		var open = new FairyTravel.Access(true, true, true, false, true);
		var withoutAkp = FairyTravel.best(from, to, locked);
		assertTrue(withoutAkp == null || !CursedSandsProgress.AKP.equals(withoutAkp.arrival));
		assertEquals(CursedSandsProgress.AKP, FairyTravel.best(from, to, open).arrival);
		assertEquals(new WorldPoint(3293, 2706, 0), CursedSandsProgress.akpCrossing(true).arrival);
		statuses.put(BENEATH_CURSED_SANDS, 0);
		when(client.getVarbitValue(VarbitID.BCS)).thenReturn(14);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(70);
		assertFalse(new RegionalRoute(client, null, to).fairyTravel(Set.of()).necropolis);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(62);
		assertTrue(new RegionalRoute(client, null, to).fairyTravel(Set.of()).necropolis);
		var sceptre = new TripSupplies.Stack(ItemID.PHARAOHS_SCEPTRE_CHARGED, 1, false);
		var inventory = new TripSupplies.Snapshot(List.of(sceptre), List.of(), Optional.empty(), true);
		assertNull(DesertTravel.observe(client, inventory, true).firstLeg(from, to, true));
		when(client.getVarbitValue(VarbitID.PHARAOHS_SCEPTRE_NECROPOLIS)).thenReturn(1);
		var desert = DesertTravel.observe(client, inventory, true);
		assertEquals(to, desert.firstLeg(from, to, true).arrival);
		assertNull(desert.firstLeg(from, to, false));
	}

	@Test
	void contactDependsOnBothDesertQuestsAndForecastsBothDescentsAndBankUnlock()
	{
		statuses.put(CONTACT, 1);
		statuses.put(PRINCE_ALI_RESCUE, 1);
		statuses.put(ICTHLARINS_LITTLE_HELPER, 1);
		var bag = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.KITTENOBJECT, 1, false)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, bag, CT_START.destination);
		var plan = route.extend(empty(), Set.of());
		assertEquals(Set.of(ALI_FINISH, IC_FINISH), plan.requires.get(CT_START));
		var dungeon = plan.chains.stream().filter(chain -> chain.get(0) == CT_START).findFirst().orElseThrow();
		assertTrue(dungeon.indexOf(CT_MAISA) < dungeon.indexOf(CT_OSMAN));
		assertTrue(dungeon.indexOf(CT_FIRST_CHASM_UP) < dungeon.indexOf(CT_OSMAN));
		assertTrue(dungeon.indexOf(CT_RETURN) < dungeon.indexOf(CT_SCARAB));
		assertTrue(dungeon.indexOf(CT_FINISH) < dungeon.indexOf(CT_LAMP));
		assertEquals(2, route.contact.wishes);
		assertEquals(1, RegionalRoute.questPointsAt(CT_FINISH));
		assertEquals(Map.of(Skill.THIEVING, 7000), RegionalRoute.rewards(CONTACT));
		assertEquals(Set.of(CT_FINISH), CheckpointPlanner.transportUnlocks(Set.of(), false, false, false, false, false, false, true));
	}

	@Test
	void contactBuysOnlyMissingLightSuppliesAndSupportsUnextinguishableGear()
	{
		statuses.put(CONTACT, 0);
		when(client.getVarbitValue(VarbitID.CONTACT)).thenReturn(40);
		var supplies = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.COINS, 200, false),
			new TripSupplies.Stack(ItemID.TINDERBOX, 1, false)), List.of(), Optional.empty(), true);
		var bank = new RegionalRoute(client, supplies, ContactProgress.BANK);
		assertEquals(CT_LIGHT, bank.interiorStop(bank.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(supplies, CT_LIGHT, bank);
		assertEquals(200, AlKharidTravel.committedCoins(pack));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TORCH_UNLIT
			&& entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TINDERBOX
			&& entry.getAction() == TripSupplies.Action.BUY));
		var shortOnCoins = new TripSupplies.Snapshot(List.of(stack(ItemID.TINDERBOX)), List.of(), Optional.of(List.of()), true);
		var shortPack = TripSupplies.regionalPack(shortOnCoins, CT_LIGHT,
			new RegionalRoute(client, shortOnCoins, ContactProgress.BANK));
		assertEquals("Make another 200 GP.", shortPack.coinShortfallAdvice(false));
		var headgear = new TripSupplies.Snapshot(List.of(), List.of(new TripSupplies.Stack(ItemID.SEERS_HEADBAND_EASY, 1, false)),
			Optional.empty(), true);
		var ready = new RegionalRoute(client, headgear, ContactProgress.BANK);
		assertEquals(CT_MAZE, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(headgear, CT_MAZE, ready).entries.isEmpty());
	}

	@Test
	void contactRelightsAfterAFallAndAvoidsRepeatingKaleefOrTheScarab()
	{
		statuses.put(CONTACT, 0);
		var supplies = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.TORCH_UNLIT, 1, false),
			new TripSupplies.Stack(ItemID.TINDERBOX, 1, false)), List.of(), Optional.empty(), true);
		when(client.getVarbitValue(VarbitID.CONTACT)).thenReturn(40);
		var fallen = new RegionalRoute(client, supplies, new WorldPoint(2150, 4387, 1));
		assertEquals(List.of(CT_IGNITE, CT_PIT, CT_LADDER), fallen.contact.remaining().subList(0, 3));
		when(client.getVarbitValue(VarbitID.CONTACT)).thenReturn(50);
		var read = new RegionalRoute(client, supplies, CT_MAISA.destination);
		assertEquals(CT_MAISA, read.interiorStop(read.extend(empty(), Set.of()).chains));
		assertFalse(read.contact.remaining().contains(CT_NOTES));
		when(client.getVarbitValue(VarbitID.CONTACT)).thenReturn(60);
		var firstExit = new RegionalRoute(client, supplies, CT_MAISA.destination);
		assertEquals(List.of(CT_FIRST_CHASM_UP, CT_FIRST_MAZE_UP, CT_FIRST_BANK_UP, CT_OSMAN),
			firstExit.contact.remaining().subList(0, 4));
		when(client.getVarbitValue(VarbitID.CONTACT)).thenReturn(110);
		var won = new RegionalRoute(client, supplies, CT_REPORT.destination);
		assertEquals(CT_REPORT, won.interiorStop(won.extend(empty(), Set.of()).chains));
		assertFalse(won.contact.remaining().contains(CT_SCARAB));
	}

	@Test
	void contactWishesResumeFromTheVarbitAndDistinguishUnknownBankFromLostLamp()
	{
		statuses.put(CONTACT, 2);
		when(client.getVarbitValue(VarbitID.CONTACT)).thenReturn(130);
		when(client.getVarbitValue(VarbitID.CONTACT_USED_REWARD_LAMP)).thenReturn(1);
		var lamp = new TripSupplies.Stack(ItemID.CONTACT_LANTERN, 1, false);
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(lamp)), true);
		var route = new RegionalRoute(client, banked, CT_FINISH.destination);
		assertEquals(List.of(CT_LAMP), route.contact.rewards());
		assertEquals(1, route.contact.wishes);
		assertTrue(TripSupplies.regionalPack(banked, CT_LAMP, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.CONTACT_LANTERN && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var unknown = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, unknown, CT_FINISH.destination).contact.rewards().isEmpty());
		var lost = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		assertTrue(new RegionalRoute(client, lost, CT_FINISH.destination).contact.rewards().isEmpty());
		when(client.getVarbitValue(VarbitID.CONTACT_USED_REWARD_LAMP)).thenReturn(0);
		assertEquals(List.of(CT_REPLACE_LAMP, CT_LAMP), new RegionalRoute(client, lost, CT_FINISH.destination).contact.rewards());
		when(client.getVarbitValue(VarbitID.CONTACT_USED_REWARD_LAMP)).thenReturn(2);
		assertTrue(new RegionalRoute(client, lost, CT_FINISH.destination).contact.rewards().isEmpty());
	}

	@Test
	void contactWishFollowsAnEligiblePreferenceAndFallsBackToTheObservedSkillGap()
	{
		statuses.put(CONTACT, 2);
		statuses.put(KINGS_RANSOM, 0);
		statuses.put(DRAGON_SLAYER_II, 0);
		when(client.getVarbitValue(VarbitID.CONTACT)).thenReturn(130);
		when(client.getVarbitValue(VarbitID.CONTACT_USED_REWARD_LAMP)).thenReturn(1);
		when(client.getSkillExperience(Skill.DEFENCE)).thenReturn(Experience.getXpForLevel(65) - 500);
		var lamp = new TripSupplies.Snapshot(List.of(stack(ItemID.CONTACT_LANTERN)), List.of(), Optional.empty(), false);
		var preferred = new RegionalRoute(client, lamp, CT_FINISH.destination, true, Evidence.UNKNOWN, false,
			PlanningProgress.UNKNOWN, PlanningEvidence.UNKNOWN, 0, false, null,
			com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress.UNKNOWN,
			0, false, null, Set.of(Skill.DEFENCE, Skill.AGILITY));
		assertEquals(Skill.DEFENCE, preferred.contact.lampSkill);
		assertEquals(1, preferred.contact.wishes);
		assertTrue(TripSupplies.regionalPack(lamp, CT_LAMP, preferred).instructions.stream()
			.anyMatch(line -> line.contains("7,000 XP") && line.contains("Defence")));
		assertEquals(Skill.MAGIC, new RegionalRoute(client, lamp, CT_FINISH.destination).contact.lampSkill);
		assertEquals(Experience.getXpForLevel(65) - 500, client.getSkillExperience(Skill.DEFENCE));
	}

	@Test
	void princeAliOffersIndependentPreparationsInFreeWorldsAndJoinsThemBeforeLeela()
	{
		statuses.put(PRINCE_ALI_RESCUE, 1);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, bag, ALI_START.destination, false);
		var plan = route.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(ALI_START, ALI_OSMAN)));
		assertTrue(plan.chains.contains(List.of(ALI_WIG, ALI_YELLOW, ALI_DYE)));
		assertTrue(plan.chains.contains(List.of(ALI_PASTE)));
		assertTrue(plan.chains.contains(List.of(ALI_PRINT, ALI_KEY_LUM)));
		assertEquals(Set.of(ALI_OSMAN), plan.requires.get(ALI_WIG));
		assertEquals(Set.of(ALI_OSMAN, ALI_DYE, ALI_PASTE, ALI_KEY_LUM), plan.requires.get(ALI_LEELA));
		var escapePack = TripSupplies.regionalPack(bag, ALI_LEELA, route);
		assertTrue(escapePack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BEER
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 3));
		assertTrue(route.extend(empty(), Set.of(ALI_PRINT)).chains.stream().noneMatch(chain -> chain.contains(ALI_FINISH)));
		assertEquals(3, RegionalRoute.questPointsAt(ALI_FINISH));
		assertEquals(Map.of(Skill.SMITHING, 500, Skill.CRAFTING, 500), RegionalRoute.rewards(PRINCE_ALI_RESCUE));
	}

	@Test
	void princeAliUsesAvailableDisguiseComponentsAndKeepsTheKeyPrintAcrossAResume()
	{
		statuses.put(PRINCE_ALI_RESCUE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_PRINCE_ALI_RESCUE.getId())).thenReturn(20);
		var bag = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.JUG_WATER, 1, false)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.KEYPRINT, 1, false),
				new TripSupplies.Stack(ItemID.PLAINWIG, 1, false), new TripSupplies.Stack(ItemID.YELLOWDYE, 1, false))), true);
		var route = new RegionalRoute(client, bag, ALI_KEY_EDGE.destination, false);
		var plan = route.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(ALI_DYE)));
		assertTrue(plan.chains.contains(List.of(ALI_KEY_EDGE)));
		assertTrue(plan.chains.stream().noneMatch(chain -> chain.contains(ALI_PRINT)));
		var pack = TripSupplies.regionalPack(bag, ALI_KEY_EDGE, route);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.KEYPRINT
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(TripSupplies.regionalPack(bag, ALI_PASTE, route).entries.stream()
			.noneMatch(entry -> entry.getItemId() == ItemID.BUCKET_WATER));

		var afterKeyLoss = new PrinceAliProgress(client, 20, ALI_LEELA.destination, ignored -> 0, true);
		assertTrue(afterKeyLoss.remaining().contains(ALI_REPLACE));
		assertFalse(afterKeyLoss.remaining().contains(ALI_PRINT));
	}

	@Test
	void princeAliPacksOneRemainingBeerAndResumesInsideTheCellWithoutTheKey()
	{
		statuses.put(PRINCE_ALI_RESCUE, 0);
		int phase = QuestVarPlayer.QUEST_PRINCE_ALI_RESCUE.getId();
		when(client.getVarpValue(phase)).thenReturn(33);
		var bag = new TripSupplies.Snapshot(List.of(
			new TripSupplies.Stack(ItemID.BLONDWIG, 1, false), new TripSupplies.Stack(ItemID.SKINPASTE, 1, false),
			new TripSupplies.Stack(ItemID.PINK_SKIRT, 1, false), new TripSupplies.Stack(ItemID.ROPE, 1, false)),
			List.of(), Optional.empty(), true);
		var joe = new RegionalRoute(client, bag, ALI_JOE.destination, false);
		assertTrue(TripSupplies.regionalPack(bag, ALI_JOE, joe).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.BEER && entry.getQuantity() == 1));
		when(client.getVarpValue(phase)).thenReturn(50);
		var cell = new RegionalRoute(client, bag, ALI_FREE.destination, false);
		var plan = cell.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(ALI_FREE, ALI_FINISH)));
		assertEquals(ALI_FREE, cell.interiorStop(plan.chains));
		assertTrue(TripSupplies.regionalPack(bag, ALI_FREE, cell).entries.stream()
			.noneMatch(entry -> entry.getItemId() == ItemID.PRINCESKEY || entry.getItemId() == ItemID.BEER));
		when(client.getVarpValue(phase)).thenReturn(100);
		assertTrue(new RegionalRoute(client, bag, ALI_FREE.destination, false).hasFreeAlKharidGate());
	}

	@Test
	void alKharidTollUsesOnlyObservedCoinsAndCanBeReplannedAfterTheRescue()
	{
		var west = new WorldPoint(3230, 3228, 0);
		var east = new WorldPoint(3293, 3228, 0);
		var walking = AlKharidTravel.crossing(west, east, false, 9);
		assertEquals(0, walking.coins);
		assertTrue(walking.departure.getY() > west.getY());
		var paid = AlKharidTravel.crossing(west, east, false, 10);
		assertEquals(10, paid.coins);
		assertTrue(paid.cost(west, east) < walking.cost(west, east));

		statuses.put(PRINCE_ALI_RESCUE, 0);
		var purse = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.COINS, 10, false)), List.of(),
			Optional.empty(), true);
		var rescue = new RegionalRoute(client, purse, west, false);
		var dye = TripSupplies.regionalPack(purse, ALI_YELLOW, rescue);
		assertEquals(5, AlKharidTravel.committedCoins(dye));
		var beforeRelease = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false,
			false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, false, 0, false, false, false, null, rescue.desert);
		var reserved = beforeRelease.reserveCheckpointCoins(AlKharidTravel.committedCoins(dye));
		assertEquals(walking.departure, CheckpointPlanner.travelLeg(west, east, reserved).departure);
		assertEquals(10, CheckpointPlanner.travelLeg(west, east, beforeRelease).coins);

		var afterRelease = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false,
			false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(ALI_FREE), false);
		var gate = CheckpointPlanner.travelLeg(east, west, afterRelease);
		assertEquals(paid.departure, gate.arrival);
		assertEquals(0, gate.coins);
	}

	@Test
	void plansTheFullRegionalChainAndHonoursThePorcineAndPromiseRewardGates()
	{
		for (QuestHelperQuest quest : List.of(A_PORCINE_OF_INTEREST, CHILDREN_OF_THE_SUN, TWILIGHTS_PROMISE,
			PERILOUS_MOON, THE_HEART_OF_DARKNESS, SHADOWS_OF_CUSTODIA))
		{
			statuses.put(quest, 1);
		}
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(47);
		when(client.getBoostedSkillLevel(Skill.SLAYER)).thenReturn(49);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(Experience.getXpForLevel(48) - 1000);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(47);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(48) - 3000);

		var model = new RegionalRoute(client, null, SUN_START.destination);
		var forecast = model.extend(empty(), Set.of());
		assertEquals(Set.of(SUN_FINISH), forecast.requires.get(PROM_START));
		assertEquals(Set.of(PORC_REWARD, PROM_FINISH), forecast.requires.get(MOON_START));
		assertEquals(Set.of(PORC_REWARD, PROM_FINISH), forecast.requires.get(HEART_START));
		assertTrue(forecast.blocked.get(SHAD_START).contains("base Slayer 54"));
		var route = CheckpointPlanner.plan(forecast.chains, SUN_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, model, forecast.requires).stops;
		assertEquals(48, route.size());
		assertTrue(route.indexOf(PORC_REWARD) < route.indexOf(MOON_START));
		assertTrue(route.indexOf(PROM_FINISH) < route.indexOf(HEART_START));
		var skipped = model.extend(empty(), Set.of(PORC_REWARD));
		assertTrue(skipped.blocked.get(MOON_START).contains("1000 XP"));

		statuses.put(A_PORCINE_OF_INTEREST, 2);
		assertTrue(new RegionalRoute(client, null, SUN_START.destination).extend(empty(), Set.of())
			.blocked.get(MOON_START).contains("1000 XP"));
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(48);
		assertEquals(Set.of(PROM_FINISH), new RegionalRoute(client, null, SUN_START.destination)
			.extend(empty(), Set.of()).requires.get(MOON_START));
	}

	@Test
	void usesTheMoonsRewardForCustodiaWithoutAddingUnneededPorcineWork()
	{
		statuses.put(A_PORCINE_OF_INTEREST, 1);
		statuses.put(PERILOUS_MOON, 1);
		statuses.put(SHADOWS_OF_CUSTODIA, 1);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(50);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(Experience.getXpForLevel(54) - 40000);
		var model = new RegionalRoute(client, null, SHAD_START.destination);
		assertEquals(Set.of(MOON_FINISH), model.extend(empty(), Set.of()).requires.get(SHAD_START));
		assertTrue(model.extend(empty(), Set.of(MOON_CAMPS)).blocked.get(SHAD_START).contains("39000 XP"));
		statuses.put(PERILOUS_MOON, 2);
		assertTrue(new RegionalRoute(client, null, SHAD_START.destination).extend(empty(), Set.of())
			.blocked.get(SHAD_START).contains("39000 XP"));
	}

	@Test
	void resumesPorcineAfterTheTrophyAndAccountsForACompletedCustodiaHandIn()
	{
		statuses.put(A_PORCINE_OF_INTEREST, 0);
		statuses.put(SHADOWS_OF_CUSTODIA, 0);
		when(client.getVarbitValue(VarbitID.PORCINE)).thenReturn(30);
		when(client.getVarbitValue(VarbitID.SOC)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.SOC_BOWSMADE)).thenReturn(2);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.PORCINE_SOURHOG_TROPHY, 1, false),
			new TripSupplies.Stack(ItemID.MAPLE_LOGS, 1, false)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.MAPLE_LOGS, 1, false))), true);
		var model = new RegionalRoute(client, items, new WorldPoint(3164, 9676, 0));
		var plan = model.extend(empty(), Set.of());
		assertEquals(PORC_SARAH_RETURN, model.interiorStop(plan.chains));
		var pack = TripSupplies.regionalPack(items, SHAD_WALL, model);
		assertTrue(pack.withdrawals.contains("Withdraw 1 × maple logs (unnoted)"));
		assertEquals(2, pack.entries.stream().filter(entry -> entry.getItemId() == ItemID.MAPLE_LOGS
			&& entry.getAction() == TripSupplies.Action.OBTAIN).findFirst().orElseThrow().getQuantity());
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.WILLOW_LONGBOW));
	}

	@Test
	void confirmsThePublicCrossingAndRequiresTheBuiltCamTorumLanding()
	{
		var fortis = new WorldPoint(1697, 3140, 0);
		var camTorum = new WorldPoint(1446, 3108, 0);
		var varrock = new WorldPoint(3281, 3413, 0);
		assertNull(VarlamoreTravel.best(varrock, fortis, false, false, false));
		assertEquals("Varrock east gate", VarlamoreTravel.best(varrock, fortis, true, false, false).location);
		assertNull(VarlamoreTravel.best(fortis, camTorum, true, false, false));
		var built = VarlamoreTravel.best(fortis, camTorum, true, true, true);
		assertEquals(camTorum, built.arrival);
		var unbuilt = VarlamoreTravel.best(fortis, camTorum, true, true, false);
		assertEquals(new WorldPoint(1437, 3171, 0), unbuilt.arrival);
		var access = new CheckpointPlanner.TravelAccess(true, false, false, true, false, false);
		assertEquals("Port Piscarilius docks", CheckpointPlanner.travelLeg(DIV_START.destination, fortis, access).location);
		assertEquals("Sunrise Palace landing site", CheckpointPlanner.travelLeg(fortis, DIV_START.destination, access).location);
	}

	@Test
	void schedulesGlouphrieAndDawnAfterTheHandInsThatCoverTheirBaseGates()
	{
		for (QuestHelperQuest quest : List.of(THE_PATH_OF_GLOUPHRIE, THE_FINAL_DAWN, PERILOUS_MOON, THE_HEART_OF_DARKNESS))
		{
			statuses.put(quest, 1);
		}
		statuses.put(WATERFALL_QUEST, 0);
		when(client.getRealSkillLevel(Skill.STRENGTH)).thenReturn(59);
		when(client.getSkillExperience(Skill.STRENGTH)).thenReturn(Experience.getXpForLevel(60) - 13750);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(52);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(Experience.getXpForLevel(56) - 48000);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(65);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(66) - 8000);
		when(client.getRealSkillLevel(Skill.RUNECRAFT)).thenReturn(51);
		when(client.getSkillExperience(Skill.RUNECRAFT)).thenReturn(Experience.getXpForLevel(52) - 5000);
		var base = new HouseRoute.Plan(List.of(List.of(FALL_CHALICE)), Map.of(), Map.of());
		var forecast = new RegionalRoute(client, null, PATH_START.destination).extend(base, Set.of());
		assertEquals(Set.of(FALL_CHALICE, MOON_FINISH, HEART_FINISH), forecast.requires.get(PATH_START));
		assertEquals(Set.of(MOON_FINISH, HEART_FINISH), forecast.requires.get(DAWN_START));
		var skipped = new RegionalRoute(client, null, PATH_START.destination).extend(base, Set.of(MOON_FINISH));
		assertTrue(skipped.blocked.get(DAWN_START).contains("Finish Perilous Moons"));

		statuses.put(PERILOUS_MOON, 2);
		statuses.put(THE_HEART_OF_DARKNESS, 2);
		statuses.put(WATERFALL_QUEST, 2);
		var awaitingExperience = new RegionalRoute(client, null, PATH_START.destination).extend(empty(), Set.of());
		assertTrue(awaitingExperience.blocked.get(PATH_START).contains("48000 XP"));
		assertTrue(awaitingExperience.blocked.get(DAWN_START).contains("5000 XP"));
		when(client.getRealSkillLevel(Skill.STRENGTH)).thenReturn(60);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(56);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(66);
		when(client.getRealSkillLevel(Skill.RUNECRAFT)).thenReturn(52);
		var eligible = new RegionalRoute(client, null, PATH_START.destination).extend(empty(), Set.of());
		assertTrue(eligible.chains.stream().anyMatch(chain -> chain.get(0) == PATH_START));
		assertTrue(eligible.chains.stream().anyMatch(chain -> chain.get(0) == DAWN_START));
	}

	@Test
	void creditsOnlyCarriedGlouphrieLampsAsASeparateManualAction()
	{
		statuses.put(THE_FINAL_DAWN, 1);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(65);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(66) - 5000);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.POG_THIEVING_LAMP, 1, false)),
			List.of(), Optional.empty(), false);
		var model = new RegionalRoute(client, items, DAWN_START.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(Set.of(PATH_LAMPS), plan.requires.get(DAWN_START));
		assertEquals(List.of("Rub the Thieving lamp for 5000 XP."), TripSupplies.regionalPack(items, PATH_LAMPS, model).instructions);
		assertTrue(model.extend(empty(), Set.of(PATH_LAMPS)).blocked.get(DAWN_START).contains("5000 XP"));

		var emptyBag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var afterRemoval = new RegionalRoute(client, emptyBag, DAWN_START.destination).extend(empty(), Set.of());
		assertTrue(afterRemoval.blocked.get(DAWN_START).contains("5000 XP"));
		statuses.put(THE_PATH_OF_GLOUPHRIE, 1);
		var projected = new RegionalRoute(client, emptyBag, DAWN_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(PATH_HAZELMERE), projected.requires.get(DAWN_START));
		assertFalse(projected.chains.contains(List.of(PATH_LAMPS)));
		assertEquals(Experience.getXpForLevel(66) - 5_000, client.getSkillExperience(Skill.THIEVING));
		statuses.put(THE_PATH_OF_GLOUPHRIE, 2);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(66);
		assertEquals(DAWN_START, new RegionalRoute(client, emptyBag, DAWN_START.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void resumesInTonaliAndUsesOnlyAnUnlockedApproachToPoisonWasteAndAldarin()
	{
		statuses.put(THE_FINAL_DAWN, 0);
		when(client.getVarbitValue(VarbitID.VMQ4)).thenReturn(62);
		var arena = new WorldPoint(1310, 9500, 1);
		var dawn = new RegionalRoute(client, null, arena);
		assertEquals(DAWN_METZLI, dawn.interiorStop(dawn.extend(empty(), Set.of()).chains));

		statuses.put(THE_PATH_OF_GLOUPHRIE, 0);
		when(client.getVarbitValue(VarbitID.POG)).thenReturn(36);
		assertFalse(new RegionalRoute(client, null, PATH_CHIME.destination).poisonWasteTree);
		when(client.getVarbitValue(VarbitID.POG)).thenReturn(38);
		assertTrue(new RegionalRoute(client, null, PATH_CHIME.destination).poisonWasteTree);
		var exchange = new WorldPoint(3183, 3509, 0);
		var locked = SpiritTreeRoute.best(exchange, PATH_SEWER.destination, true, true, false);
		assertFalse(locked != null && locked.instruction.contains("Poison Waste"));
		assertTrue(SpiritTreeRoute.best(exchange, PATH_SEWER.destination, true, true, true).instruction.contains("Poison Waste"));

		var mainland = new WorldPoint(1697, 3140, 0);
		var paidCrossing = VarlamoreTravel.best(mainland, ISLE_START.destination, true, false, false);
		assertEquals("Sunset Coast docks", paidCrossing.location);
		assertEquals(20, paidCrossing.coins);
		assertTrue(VarlamoreTravel.best(mainland, ISLE_START.destination, true, true, false).instruction.contains("Renu"));
	}

	private static HouseRoute.Plan empty()
	{
		return new HouseRoute.Plan(List.of(), Map.of(), Map.of());
	}

	@Test
	void karamjaPrerequisiteChainUsesOnlyScheduledHandInsForOneSmallFavour()
	{
		for (QuestHelperQuest quest : List.of(DRUIDIC_RITUAL, JUNGLE_POTION, SHILO_VILLAGE, ONE_SMALL_FAVOUR))
		{
			statuses.put(quest, 1);
		}
		when(client.getRealSkillLevel(Skill.HERBLORE)).thenReturn(16);
		when(client.getBoostedSkillLevel(Skill.HERBLORE)).thenReturn(16);
		when(client.getSkillExperience(Skill.HERBLORE)).thenReturn(Experience.getXpForLevel(18) - 1025);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(20);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(20);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(20));

		var model = new RegionalRoute(client, null, DRUID_START.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(Set.of(DRUID_FINISH), plan.requires.get(JUNGLE_START));
		assertEquals(Set.of(JUNGLE_FINISH), plan.requires.get(SHILO_START));
		assertEquals(Set.of(DRUID_FINISH, JUNGLE_FINISH, SHILO_FINISH), plan.requires.get(FAVOUR_START));
		var route = CheckpointPlanner.plan(plan.chains, DRUID_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, model, plan.requires);
		assertEquals(66, route.stops.size());
		assertTrue(route.stops.indexOf(JUNGLE_FINISH) < route.stops.indexOf(SHILO_START));
		assertTrue(route.stops.indexOf(SHILO_FINISH) < route.stops.indexOf(FAVOUR_START));

		var skipped = model.extend(empty(), Set.of(SHILO_FINISH));
		assertTrue(skipped.blocked.get(FAVOUR_START).contains("Finish Shilo Village"));
	}

	@Test
	void preservesPreparedMeatAndOnlyAsksForTheUnfinishedPartOfTheRitual()
	{
		statuses.put(DRUIDIC_RITUAL, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_DRUIDIC_RITUAL.getId())).thenReturn(2);
		var meat = new TripSupplies.Snapshot(List.of(stack(ItemID.ENCHANTED_BEAR_MEAT), stack(ItemID.ENCHANTED_BEEF),
			stack(ItemID.ENCHANTED_CHICKEN)), List.of(), Optional.of(List.of(stack(ItemID.RAW_RAT_MEAT))), true);
		var model = new RegionalRoute(client, meat, DRUID_CAULDRON.destination);
		assertEquals(DRUID_CAULDRON, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(meat, DRUID_CAULDRON, model);
		assertEquals(List.of("Withdraw 1 × raw rat meat (unnoted)"), pack.withdrawals);

		var enchanted = new TripSupplies.Snapshot(List.of(stack(ItemID.ENCHANTED_BEAR_MEAT), stack(ItemID.ENCHANTED_BEEF),
			stack(ItemID.ENCHANTED_CHICKEN), stack(ItemID.ENCHANTED_RAT_MEAT)), List.of(), Optional.empty(), true);
		model = new RegionalRoute(client, enchanted, DRUID_CAULDRON.destination);
		assertEquals(DRUID_HAND_IN, model.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void shiloCanStartBeforeTheSkillGatesAndResumesFromTheCarriedCorpse()
	{
		statuses.put(SHILO_VILLAGE, 1);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(31);
		var plan = new RegionalRoute(client, null, SHILO_START.destination).extend(empty(), Set.of());
		assertEquals(List.of(SHILO_START, SHILO_BELT), plan.chains.get(0));
		assertTrue(plan.blocked.get(SHILO_FISSURE).contains("Agility 32"));

		statuses.put(SHILO_VILLAGE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SHILO_VILLAGE.getId())).thenReturn(8);
		var shard = new TripSupplies.Snapshot(List.of(stack(ItemID.ZQBONESHARD)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, shard, SHILO_CAIRN.destination).extend(empty(), Set.of()).chains.isEmpty());
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(32);
		assertEquals(SHILO_CAIRN, new RegionalRoute(client, shard, SHILO_CAIRN.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));

		when(client.getVarpValue(QuestVarPlayer.QUEST_SHILO_VILLAGE.getId())).thenReturn(13);
		var corpse = new TripSupplies.Snapshot(List.of(stack(ItemID.ZQCORPSE)), List.of(), Optional.empty(), true);
		assertEquals(List.of(SHILO_FINISH), new RegionalRoute(client, corpse, SHILO_FIGHT.destination)
			.extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void shiloProjectsBothCraftingRewardsAndKeepsTheUncoveredAgilityGap()
	{
		statuses.put(SHILO_VILLAGE, 1);
		statuses.put(MURDER_MYSTERY, 1);
		statuses.put(OBSERVATORY_QUEST, 1);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(950);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(Experience.getLevelForXp(950));
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(Experience.getLevelForXp(950));
		var projected = new RegionalRoute(client, null, SHILO_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(OBS_FINISH, MM_SUSPECT), projected.requires.get(SHILO_CAIRN));
		assertFalse(projected.blocked.containsKey(SHILO_CAIRN));

		int agilityXp = Experience.getXpForLevel(31);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(agilityXp);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(31);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(31);
		statuses.put(SHILO_VILLAGE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SHILO_VILLAGE.getId())).thenReturn(8);
		var shard = new TripSupplies.Snapshot(List.of(stack(ItemID.ZQBONESHARD)), List.of(), Optional.empty(), true);
		var missingAgility = new RegionalRoute(client, shard, SHILO_CAIRN.destination).extend(empty(), Set.of());
		int remaining = Experience.getXpForLevel(32) - agilityXp;
		assertTrue(missingAgility.skillGaps.contains(new SkillGap(SHILO_CAIRN, Skill.AGILITY, 32, remaining)));
		assertFalse(missingAgility.skillGaps.stream().anyMatch(gap ->
			gap.getCheckpoint() == SHILO_CAIRN && gap.getSkill() == Skill.CRAFTING));
		assertTrue(missingAgility.blocked.get(SHILO_CAIRN).contains(remaining + " XP after scheduled rewards"));
	}

	@Test
	void shiloRechecksAgilityAndCraftingOnlyWhenThePlayerStillNeedsThem()
	{
		statuses.put(SHILO_VILLAGE, 0);
		int quest = QuestVarPlayer.QUEST_SHILO_VILLAGE.getId();
		when(client.getVarpValue(quest)).thenReturn(9);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(19);
		var necklace = List.of(stack(ItemID.ZQDEADBEADS));
		var shard = new TripSupplies.Snapshot(List.of(stack(ItemID.ZQBONESHARD)), necklace, Optional.empty(), true);
		var door = new RegionalRoute(client, shard, SHILO_DOOR.destination).extend(empty(), Set.of());
		assertTrue(door.blocked.get(SHILO_DOOR).contains("Crafting 20"));
		var key = new TripSupplies.Snapshot(List.of(stack(ItemID.ZQBONEKEY)), necklace, Optional.empty(), true);
		var keyedDoor = new RegionalRoute(client, key, SHILO_DOOR.destination).extend(empty(), Set.of());
		assertFalse(keyedDoor.blocked.containsKey(SHILO_DOOR));
		assertEquals(SHILO_DOOR, keyedDoor.chains.get(0).get(0));

		when(client.getVarpValue(quest)).thenReturn(14);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(31);
		var corpse = new TripSupplies.Snapshot(List.of(stack(ItemID.ZQCORPSE)), necklace, Optional.empty(), true);
		var outside = new RegionalRoute(client, corpse, SHILO_FINISH.destination).extend(empty(), Set.of());
		assertTrue(outside.blocked.get(SHILO_FINISH).contains("Agility 32"));
		var inside = new RegionalRoute(client, corpse, new WorldPoint(2767, 9365, 0)).extend(empty(), Set.of());
		assertFalse(inside.blocked.containsKey(SHILO_FINISH));
		assertEquals(List.of(SHILO_FINISH), inside.chains.get(0));
	}

	@Test
	void favourRechecksTheTeaBoostAndPacksOnlyBarsForBrokenVanePieces()
	{
		statuses.put(ONE_SMALL_FAVOUR, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_ONE_SMALL_FAVOUR.getId())).thenReturn(80);
		when(client.getBoostedSkillLevel(Skill.HERBLORE)).thenReturn(17);
		var model = new RegionalRoute(client, null, FAVOUR_TEA.destination);
		assertTrue(model.extend(empty(), Set.of()).blocked.get(FAVOUR_TEA).contains("Herblore 18"));
		when(client.getBoostedSkillLevel(Skill.HERBLORE)).thenReturn(18);
		assertEquals(FAVOUR_TEA, new RegionalRoute(client, null, FAVOUR_TEA.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));

		when(client.getVarpValue(QuestVarPlayer.QUEST_ONE_SMALL_FAVOUR.getId())).thenReturn(180);
		var inventory = List.of(stack(ItemID.FAVOUR_PILLAR_BROKEN), stack(ItemID.HAMMER));
		var pack = new TripSupplies.Snapshot(inventory, List.of(), Optional.empty(), true);
		model = new RegionalRoute(client, pack, FAVOUR_VANE.destination);
		assertEquals(List.of(ItemID.IRON_BAR), TripSupplies.regionalPack(pack, FAVOUR_VANE, model).entries.stream()
			.filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN)
			.map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
	}

	@Test
	void karamjaApproachChargesForTheCrossingAndNeverRecommendsAShoreWalk()
	{
		var sarim = KaramjaTravel.SARIM;
		var ardy = new WorldPoint(2683, 3275, 0);
		var jungle = JUNGLE_START.destination;
		assertEquals("Port Sarim Karamja dock", CheckpointPlanner.travelLeg(sarim, jungle, false, false, false).location);
		assertEquals("East Ardougne dock", CheckpointPlanner.travelLeg(ardy, jungle, false, false, false).location);
		assertNull(KaramjaTravel.crossing(jungle, SHILO_START.destination));
		assertNull(CheckpointPlanner.travelLeg(new WorldPoint(2772, 3228, 0), SHILO_DOOR.destination, false, true, true));
		assertFalse(KaramjaTravel.island(new WorldPoint(2958, 3214, 0)));
		assertTrue(KaramjaTravel.island(new WorldPoint(2972, 2965, 0)));
		assertEquals(30, KaramjaTravel.crossing(HG_WHISTLES.destination, HG_TITAN.destination).coins);
		assertEquals(30, KaramjaTravel.crossing(HG_TITAN.destination, HG_FINISH.destination).coins);
		var titanSupplies = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.MAGIC_WHISTLE, 2, false),
			stack(ItemID.EXCALIBUR)), List.of(), Optional.empty(), true);
		var titan = new RegionalRoute(client, titanSupplies, HG_WHISTLES.destination);
		assertTrue(TripSupplies.regionalPack(titanSupplies, HG_TITAN, titan).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 30));
		var grandTree = new WorldPoint(2465, 3501, 3);
		assertEquals(0, CheckpointPlanner.travelLeg(grandTree, SHILO_START.destination, false, true, true).coins);
		assertEquals(30, CheckpointPlanner.travelLeg(grandTree, SHILO_START.destination, false, true, false).coins);

		var bank = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.COINS, 13, false)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.COINS, 200, false))), true);
		var model = new RegionalRoute(client, bank, sarim);
		assertEquals(List.of("Withdraw 17 coins"), TripSupplies.regionalPack(bank, JUNGLE_START, model).withdrawals);
	}

	@Test
	void preferredFletchingRewardRemainsEligibleWhenSinsAlsoNeedsAttack()
	{
		statuses.put(SINS_OF_THE_FATHER, 1);
		when(client.getRealSkillLevel(Skill.FLETCHING)).thenReturn(55);
		when(client.getSkillExperience(Skill.FLETCHING)).thenReturn(148_660);
		when(client.getRealSkillLevel(Skill.ATTACK)).thenReturn(46);
		when(client.getSkillExperience(Skill.ATTACK)).thenReturn(79_623);
		var regional = new RegionalRoute(client, null, SIN_START.destination);
		var gaps = regional.preferredRewardGaps(Set.of(Skill.FLETCHING));
		assertTrue(gaps.stream().anyMatch(gap -> gap.getCheckpoint() == SIN_START && gap.getSkill() == Skill.FLETCHING
			&& gap.getXpAfterRewards() == Experience.getXpForLevel(60) - 148_660));
	}

	@Test
	void favourLampsStayAPlayerActionAfterTheHandInUntilTheLastLampLeaves()
	{
		statuses.put(ONE_SMALL_FAVOUR, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_ONE_SMALL_FAVOUR.getId())).thenReturn(275);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.THOSF_REWARD_LAMP)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, FAVOUR_FINISH.destination);
		assertEquals(List.of(FAVOUR_LAMPS), model.extend(empty(), Set.of()).chains.get(0));
		assertTrue(RegionalRoute.inventoryAction(FAVOUR_LAMPS));
		assertEquals(List.of("Spend each remaining lamp on an eligible skill for 10,000 XP."),
			TripSupplies.regionalPack(bag, FAVOUR_LAMPS, model).instructions);
		var keyRing = new TripSupplies.Snapshot(List.of(stack(ItemID.FAVOUR_KEY_RING)), List.of(), Optional.empty(), true);
		var reclaim = new RegionalRoute(client, keyRing, FAVOUR_FINISH.destination);
		assertEquals(FAVOUR_FINISH, reclaim.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(keyRing, FAVOUR_FINISH, reclaim).entries.isEmpty());
		statuses.put(ONE_SMALL_FAVOUR, 2);
		assertTrue(new RegionalRoute(client, null, FAVOUR_FINISH.destination).extend(empty(), Set.of()).chains.isEmpty());
	}

	private static TripSupplies.Stack stack(int id)
	{
		return new TripSupplies.Stack(id, 1, false);
	}

	@Test
	void trollPrerequisitesAndAgilityForecastDependOnTheHandIns()
	{
		for (var quest : List.of(DEATH_PLATEAU, TROLL_STRONGHOLD, TROLL_ROMANCE, EADGARS_RUSE, DRUIDIC_RITUAL))
		{
			statuses.put(quest, 1);
		}
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(26);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(26);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(Experience.getXpForLevel(28) - 1900);
		var model = new RegionalRoute(client, null, DEATH_START.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(Set.of(DEATH_FINISH), plan.requires.get(TS_START));
		assertEquals(Set.of(TS_FINISH), plan.requires.get(ROMANCE_START));
		assertEquals(Set.of(TS_FINISH, DRUID_FINISH), plan.requires.get(EAD_START));
		var route = CheckpointPlanner.plan(plan.chains, DEATH_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, model, plan.requires).stops;
		assertTrue(route.indexOf(DEATH_FINISH) < route.indexOf(TS_START));
		assertTrue(route.indexOf(TS_FINISH) < route.indexOf(ROMANCE_START));
		assertTrue(route.indexOf(DRUID_FINISH) < route.indexOf(EAD_START));
		statuses.put(TROLL_STRONGHOLD, 2);
		assertTrue(new RegionalRoute(client, null, DEATH_START.destination).extend(empty(), Set.of())
			.blocked.get(ROMANCE_START).contains("1900 XP"));
	}

	@Test
	void strongholdCanStartBeforeTheRocksAndResumeInsideWithAnExpiredBoost()
	{
		statuses.put(TROLL_STRONGHOLD, 1);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(14);
		var start = new RegionalRoute(client, null, TS_START.destination).extend(empty(), Set.of());
		assertEquals(List.of(TS_START), start.chains.get(0));
		assertTrue(start.blocked.get(TS_DAD).contains("Agility 15"));

		statuses.put(TROLL_STRONGHOLD, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TROLL_STRONGHOLD.getId())).thenReturn(20);
		var bank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.TROLL_KEY_PRISON))), false);
		var resume = new RegionalRoute(client, bank, new WorldPoint(2832, 10081, 1)).extend(empty(), Set.of());
		assertEquals(List.of(TS_RESCUE, TS_FINISH), resume.chains.get(0));
		when(client.getVarpValue(QuestVarPlayer.QUEST_TROLL_STRONGHOLD.getId())).thenReturn(40);
		when(client.getVarbitValue(VarbitID.TROLL_FREED_EADGAR)).thenReturn(1);
		assertEquals(List.of(TS_FINISH), new RegionalRoute(client, null, TS_FINISH.destination).extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void partialDeathPlateauUsesOwnedQuestItemsAndCountsOnlyUnnotedFood()
	{
		statuses.put(DEATH_PLATEAU, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_DEATH_PLATEAU.getId())).thenReturn(70);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.DEATH_SPIKEDBOOTS),
			new TripSupplies.Stack(ItemID.BREAD, 6, false), new TripSupplies.Stack(ItemID.TROUT, 20, true)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.TROUT, 8, false))), true);
		var model = new RegionalRoute(client, supplies, DEATH_MAP.destination);
		assertEquals(List.of(DEATH_MAP, DEATH_FINISH), model.extend(empty(), Set.of()).chains.get(0));
		var pack = TripSupplies.regionalPack(supplies, DEATH_MAP, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.BREAD && e.getQuantity() == 4
			&& e.getAction() == TripSupplies.Action.OBTAIN));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.TROUT && e.getQuantity() == 2
			&& e.getAction() == TripSupplies.Action.OBTAIN));
		assertEquals(List.of(DEATH_FINISH), new RegionalRoute(client,
			new TripSupplies.Snapshot(List.of(stack(ItemID.DEATH_SECRETWAYMAP)), List.of(), Optional.empty(), true),
			DEATH_FINISH.destination).extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void eadgarUsesCarriedParrotAndAReadyPotionSurvivesBoostExpiry()
	{
		statuses.put(EADGARS_RUSE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_EADGARS_RUSE.getId())).thenReturn(30);
		var parrot = new TripSupplies.Snapshot(List.of(stack(ItemID.EADGAR_DRUNK_PARROT)), List.of(), Optional.empty(), true);
		assertEquals(EAD_PARROT, new RegionalRoute(client, parrot, EAD_ZOO.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarpValue(QuestVarPlayer.QUEST_EADGARS_RUSE.getId())).thenReturn(80);
		when(client.getBoostedSkillLevel(Skill.HERBLORE)).thenReturn(30);
		assertTrue(new RegionalRoute(client, null, EAD_POTION.destination).extend(empty(), Set.of())
			.blocked.get(EAD_POTION).contains("Herblore 31"));
		var potion = new TripSupplies.Snapshot(List.of(stack(ItemID.EADGAR_GROUND_TROLL_THISTLE_POTION)),
			List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, potion, EAD_POTION.destination);
		assertEquals(EAD_POTION, model.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(potion, EAD_POTION, model).entries.stream()
			.noneMatch(e -> e.getItemId() == ItemID.RANARRVIAL));
	}

	@Test
	void romanceUsesYewAndPreparedWaxAndRechecksTheSleddingBoost()
	{
		statuses.put(TROLL_ROMANCE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TROLL_ROMANCE.getId())).thenReturn(22);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.TROLLROMANCE_TOBOGGON), stack(ItemID.TROLLROMANCE_WAX)),
			List.of(), Optional.of(List.of(stack(ItemID.YEW_LOGS))), false);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(27);
		var model = new RegionalRoute(client, bag, ROMANCE_SLED.destination);
		assertEquals(List.of(ROMANCE_WAX), model.extend(empty(), Set.of()).chains.get(0));
		assertTrue(model.extend(empty(), Set.of()).blocked.get(ROMANCE_FLOWER).contains("Agility 28"));
		var wax = TripSupplies.regionalPack(bag, ROMANCE_WAX, model);
		assertFalse(wax.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SWAMP_TAR));
		var sled = TripSupplies.regionalPack(bag, ROMANCE_SLED, model);
		assertTrue(sled.entries.stream().anyMatch(e -> e.getItemId() == ItemID.YEW_LOGS
			&& e.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void trollheimSpellNeedsLiveCompletionBookLevelAndCarriedRunes()
	{
		statuses.put(EADGARS_RUSE, 0);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(61);
		var runes = List.of(new TripSupplies.Stack(ItemID.FIRERUNE, 2, false),
			new TripSupplies.Stack(ItemID.LAWRUNE, 2, false));
		var bag = new TripSupplies.Snapshot(runes, List.of(), Optional.empty(), false);
		var bank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(runes), false);
		var origin = EAD_START.destination;
		assertFalse(new RegionalRoute(client, bag, origin).canCastTrollheim());
		statuses.put(EADGARS_RUSE, 2);
		assertFalse(new RegionalRoute(client, bank, origin).canCastTrollheim());
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		assertFalse(new RegionalRoute(client, bag, origin).canCastTrollheim());
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		assertTrue(new RegionalRoute(client, bag, origin).canCastTrollheim());
		var access = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false, false, true);
		assertEquals("Trollheim Teleport", CheckpointPlanner.travelLeg(origin, ROMANCE_START.destination, access).location);
		assertNull(CheckpointPlanner.travelLeg(EAD_POTION.destination, ROMANCE_START.destination, access));
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(60);
		assertFalse(new RegionalRoute(client, bag, origin).canCastTrollheim());
	}

	@Test
	void lostCityStartsBelowItsSkillGatesAndResumesWithABankedBranch()
	{
		statuses.put(LOST_CITY, 1);
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(35);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(30);
		var start = new RegionalRoute(client, null, LC_START.destination).extend(empty(), Set.of());
		assertEquals(List.of(LC_START, LC_SHAMUS), start.chains.get(0));
		assertTrue(start.blocked.get(LC_ENTRANA).contains("Woodcutting 36"));

		statuses.put(LOST_CITY, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_LOST_CITY.getId())).thenReturn(3);
		var bank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.DRAMEN_BRANCH))), false);
		assertTrue(new RegionalRoute(client, bank, LC_START.destination).extend(empty(), Set.of())
			.blocked.get(LC_STAFF).contains("Crafting 31"));
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(31);
		var resume = new RegionalRoute(client, bank, LC_START.destination);
		assertEquals(List.of(LC_STAFF, LC_FINISH), resume.extend(empty(), Set.of()).chains.get(0));
		assertTrue(TripSupplies.regionalPack(bank, LC_STAFF, resume).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.DRAMEN_BRANCH && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void fairyTalePrerequisitesAndMartinWaitControlTheRemainingItinerary()
	{
		for (var quest : List.of(LOST_CITY, NATURE_SPIRIT, FAIRYTALE_I__GROWING_PAINS, FAIRYTALE_II__CURE_A_QUEEN))
		{
			statuses.put(quest, 1);
		}
		var future = new RegionalRoute(client, null, LC_START.destination);
		var plan = future.extend(empty(), Set.of());
		assertEquals(Set.of(LC_FINISH, NATURE_FINISH), plan.requires.get(FT1_START));
		assertEquals(Set.of(FT1_FINISH), plan.requires.get(FT2_START));
		var itinerary = CheckpointPlanner.plan(plan.chains, LC_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, future, plan.requires).stops;
		assertTrue(itinerary.indexOf(LC_FINISH) < itinerary.indexOf(FT1_START));
		assertTrue(itinerary.indexOf(FT1_FINISH) < itinerary.indexOf(FT2_START));

		statuses.replaceAll((quest, stage) -> 2);
		statuses.put(FAIRYTALE_II__CURE_A_QUEEN, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_FAIRYTALE_II_CURE_A_QUEEN.getId())).thenReturn(5);
		var waiting = new RegionalRoute(client, null, FT2_START.destination).extend(empty(), Set.of());
		assertTrue(waiting.chains.isEmpty());
		assertTrue(waiting.blocked.get(FT2_RETURN).contains("crops"));
		when(client.getVarbitValue(QuestVarbits.QUEST_FAIRYTALE_II_CURE_A_QUEEN.getId())).thenReturn(10);
		assertEquals(FT2_RETURN, new RegionalRoute(client, null, FT2_START.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void mortiferUsesTheLoggedInCharactersAssignmentAndOpenBank()
	{
		statuses.put(FAIRYTALE_I__GROWING_PAINS, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_FAIRYTALE_I_GROWING_PAINS.getId())).thenReturn(60);
		when(client.getVarbitValue(VarbitID.FAIRY_NATURE_ALLITEMS)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FAIRY_NATURE_ITEM1)).thenReturn(14);
		when(client.getVarbitValue(VarbitID.FAIRY_NATURE_ITEM2)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.FAIRY_NATURE_ITEM3)).thenReturn(16);
		var bank = new TripSupplies.Snapshot(List.of(stack(ItemID.BABYDRAGON_BONES)), List.of(),
			Optional.of(List.of(stack(ItemID.UNCUT_DIAMOND))), true);
		var player = FT1_ENCHANT.destination;
		var model = new RegionalRoute(client, bank, player);
		assertEquals(FT1_ENCHANT, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(bank, FT1_ENCHANT, model);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.VOLENCIA_MOSS
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.UNCUT_DIAMOND
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		when(client.getVarbitValue(VarbitID.FAIRY_NATURE_ALLITEMS)).thenReturn(0);
		assertTrue(new RegionalRoute(client, bank, player).fairyIngredients.isEmpty());
		when(client.getVarbitValue(VarbitID.FAIRY_NATURE_ALLITEMS)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FAIRY_NATURE_ITEM1)).thenReturn(0);
		assertEquals(ItemID.WHITE_BERRIES, new RegionalRoute(client, bank, player).fairyIngredients.get(0).getId());
	}

	@Test
	void choosesLiveRingAccessBeforeTheLaterFairytaleCompletionGates()
	{
		statuses.put(FAIRYTALE_II__CURE_A_QUEEN, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_FAIRYTALE_II_CURE_A_QUEEN.getId())).thenReturn(20);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(39);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(44);
		when(client.getBoostedSkillLevel(Skill.FARMING)).thenReturn(20);
		when(client.getBoostedSkillLevel(Skill.HERBLORE)).thenReturn(20);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.DRAMEN_STAFF), stack(ItemID.FAIRYTALE2_NUFFS_CERTIFICATE)),
			List.of(), Optional.empty(), false);
		var locked = new RegionalRoute(client, bag, FT2_CERT.destination);
		assertFalse(locked.fairyTravel(Set.of()).rings);
		assertTrue(locked.fairyTravel(Set.of(FT2_PERMISSION)).rings);
		assertTrue(locked.extend(empty(), Set.of()).chains.get(0).contains(FT2_PERMISSION));
		assertTrue(locked.extend(empty(), Set.of()).blocked.get(FT2_STEAL).contains("base Thieving 40"));

		when(client.getVarbitValue(VarbitID.FAIRYRING_PERMISSION)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.FAIRY2_CERTIFICUTE_EXAMINED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FAIRY2_SIGN_READ)).thenReturn(4);
		when(client.getVarbitValue(QuestVarbits.QUEST_FAIRYTALE_II_CURE_A_QUEEN.getId())).thenReturn(40);
		var unlocked = new RegionalRoute(client, bag, FT2_CERT.destination);
		assertEquals(List.of(FT2_HIDEOUT), unlocked.extend(empty(), Set.of()).chains.get(0));
		var ride = FairyTravel.best(new WorldPoint(3108, 3149, 0), new WorldPoint(3443, 3440, 0), unlocked.fairyTravel(Set.of()));
		assertEquals(new WorldPoint(3469, 3431, 0), ride.arrival);
		assertTrue(ride.instruction.contains("Equip your dramen or lunar staff"));
		var bank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.DRAMEN_STAFF))), false);
		assertFalse(new RegionalRoute(client, bank, FT2_CERT.destination).fairyTravel(Set.of()).rings);
		var lunar = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_MOONCLAN_LIMINAL_STAFF)), List.of(), Optional.empty(), false);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(145);
		assertFalse(new RegionalRoute(client, lunar, FT2_CERT.destination).fairyTravel(Set.of()).rings);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(155);
		assertTrue(new RegionalRoute(client, lunar, FT2_CERT.destination).fairyTravel(Set.of()).rings);
		when(client.getVarbitValue(VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE)).thenReturn(1);
		assertTrue(new RegionalRoute(client, bank, FT2_CERT.destination).fairyTravel(Set.of()).rings);
		var returnToNuff = FairyTravel.best(FT2_CERT.destination, FT2_NUFF.destination, unlocked.fairyTravel(Set.of()));
		assertNotNull(returnToNuff);
		assertEquals(new WorldPoint(2328, 4426, 0), returnToNuff.arrival);
		assertTrue(returnToNuff.instruction.contains("Nuff’s certificate"));
		assertTrue(returnToNuff.instruction.contains("AIR, DLR, DJQ and AJS"));
	}

	@Test
	void fairyQuestLegsReturnThroughZanarisBeforeChangingPlanes()
	{
		var access = new FairyTravel.Access(true, true, false, false);
		var zanaris = new WorldPoint(2412, 4434, 0);
		var cosmic = new WorldPoint(2075, 4848, 0);
		var gorak = new WorldPoint(3038, 5348, 0);
		var toFlower = FairyTravel.best(zanaris, FT2_FLOWER.destination, access);
		assertNotNull(toFlower);
		assertEquals(cosmic, toFlower.arrival);
		assertTrue(toFlower.instruction.contains("Dial CKP"));
		assertNull(FairyTravel.best(cosmic, FT2_FLOWER.destination, access));

		var fromFlower = FairyTravel.best(FT2_FLOWER.destination, FT2_CLAW.destination, access);
		assertNotNull(fromFlower);
		assertEquals(cosmic, fromFlower.departure);
		assertEquals(zanaris, fromFlower.arrival);
		var toGorak = FairyTravel.best(zanaris, FT2_CLAW.destination, access);
		assertNotNull(toGorak);
		assertEquals(gorak, toGorak.arrival);
		assertTrue(toGorak.instruction.contains("Dial DIR"));
		assertNull(FairyTravel.best(zanaris, FT2_CLAW.destination, new FairyTravel.Access(true, false, false, false)));
		var itineraryAccess = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false,
			false, false, false, false, access);
		assertEquals(fromFlower.cost(FT2_FLOWER.destination, zanaris) + toGorak.cost(zanaris, FT2_CLAW.destination),
			CheckpointPlanner.distance(FT2_FLOWER.destination, FT2_CLAW.destination, itineraryAccess));

		for (var intermediateRing : List.of(new WorldPoint(2700, 3247, 0), new WorldPoint(2213, 3099, 0)))
		{
			var toHideout = FairyTravel.best(intermediateRing, FT2_HIDEOUT.destination, access);
			assertNotNull(toHideout);
			assertEquals(intermediateRing, toHideout.departure);
			assertEquals(new WorldPoint(2328, 4426, 0), toHideout.arrival);
		}
	}

	@Test
	void preparedMagicEssenceAndSharedLampFollowObservedInventory()
	{
		statuses.put(FAIRYTALE_II__CURE_A_QUEEN, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_FAIRYTALE_II_CURE_A_QUEEN.getId())).thenReturn(72);
		when(client.getBoostedSkillLevel(Skill.FARMING)).thenReturn(48);
		when(client.getBoostedSkillLevel(Skill.HERBLORE)).thenReturn(56);
		var unfinished = new TripSupplies.Snapshot(List.of(stack(ItemID.FAIRYTALE2_STARFLOWERVIAL), stack(ItemID.FAIRYTALE2_GORAK_CLAWS)),
			List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, unfinished, FT2_FLOWER.destination).extend(empty(), Set.of())
			.blocked.get(FT2_POTION).contains("Herblore 57"));
		when(client.getVarbitValue(QuestVarbits.QUEST_FAIRYTALE_II_CURE_A_QUEEN.getId())).thenReturn(73);
		var finishedPotion = new TripSupplies.Snapshot(List.of(stack(ItemID._1DOSEMAGICESS)), List.of(), Optional.empty(), true);
		assertEquals(List.of(FT2_QUEEN, FT2_FINISH), new RegionalRoute(client, finishedPotion, FT2_QUEEN.destination)
			.extend(empty(), Set.of()).chains.get(0));

		statuses.put(FAIRYTALE_II__CURE_A_QUEEN, 2);
		statuses.put(A_TAIL_OF_TWO_CATS, 0);
		var lamp = new TripSupplies.Snapshot(List.of(stack(ItemID.TWOCATS_REWARDLAMP)), List.of(), Optional.empty(), false);
		assertTrue(new RegionalRoute(client, lamp, FT2_QUEEN.destination).extend(empty(), Set.of()).chains.contains(List.of(FT2_LAMP)));
		assertFalse(new RegionalRoute(client, null, FT2_QUEEN.destination).extend(empty(), Set.of()).chains.contains(List.of(FT2_LAMP)));
	}

	@Test
	void elfChainUsesProjectedPassExperienceAndCanStartRegicideWithoutTheMessenger()
	{
		for (var quest : List.of(PLAGUE_CITY, BIOHAZARD, UNDERGROUND_PASS, REGICIDE, ROVING_ELVES, WATERFALL_QUEST))
		{
			statuses.put(quest, 1);
		}
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(55);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(55);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(Experience.getXpForLevel(56) - 2700);
		var base = new HouseRoute.Plan(List.of(List.of(FALL_CHALICE)), Map.of(), Map.of());
		var model = new RegionalRoute(client, null, PL_START.destination);
		var plan = model.extend(base, Set.of());
		assertEquals(Set.of(PL_FINISH), plan.requires.get(BIO_START));
		assertEquals(Set.of(BIO_FINISH), plan.requires.get(UP_START));
		assertEquals(Set.of(UP_FINISH), plan.requires.get(REG_START));
		assertEquals(Set.of(REG_FINISH, FALL_CHALICE), plan.requires.get(ROV_START));
		var route = CheckpointPlanner.plan(plan.chains, PL_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, model, plan.requires).stops;
		assertTrue(route.indexOf(UP_FINISH) < route.indexOf(REG_GUARD));
		assertTrue(route.indexOf(REG_FINISH) < route.indexOf(ROV_START));

		statuses.replaceAll((quest, stage) -> 2);
		statuses.put(REGICIDE, 1);
		var beforeMessenger = new RegionalRoute(client, null, REG_START.destination).extend(empty(), Set.of());
		assertFalse(beforeMessenger.blocked.containsKey(REG_START));
		assertTrue(beforeMessenger.chains.stream().anyMatch(chain -> chain.get(0) == REG_START));
		assertTrue(beforeMessenger.blocked.get(REG_GUARD).contains("Agility 56"));
		assertTrue(beforeMessenger.skillGaps.stream().anyMatch(gap -> gap.getCheckpoint() == REG_GUARD
			&& gap.getSkill() == Skill.AGILITY && gap.getXpAfterRewards() == 2700));
		when(client.getVarpValue(QuestVarPlayer.QUEST_REGICIDE.getId())).thenReturn(1);
		var ready = new RegionalRoute(client, null, REG_START.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.get(0).contains(REG_START));
		assertTrue(ready.blocked.get(REG_GUARD).contains("Agility 56"));
	}

	@Test
	void plagueCityWaterAndWarrantResumeFromCurrentEvidence()
	{
		statuses.put(PLAGUE_CITY, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_PLAGUE_CITY.getId())).thenReturn(5);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.BUCKET_WATER),
			new TripSupplies.Stack(ItemID.BUCKET_WATER, 20, true)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, PL_WATER.destination);
		assertEquals(PL_WATER, model.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(bag, PL_WATER, model).entries.stream().anyMatch(e ->
			e.getItemId() == ItemID.BUCKET_WATER && e.getAction() == TripSupplies.Action.OBTAIN && e.getQuantity() == 1));
		when(client.getVarpValue(QuestVarPlayer.QUEST_PLAGUE_CITY.getId())).thenReturn(27);
		assertEquals(PL_BRAVEK, new RegionalRoute(client, bag, PL_BRAVEK.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));
		var warrant = new TripSupplies.Snapshot(List.of(stack(ItemID.WARRANT)), List.of(), Optional.empty(), false);
		assertEquals(PL_ELENA, new RegionalRoute(client, warrant, PL_BRAVEK.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarpValue(QuestVarPlayer.QUEST_PLAGUE_CITY.getId())).thenReturn(28);
		assertEquals(List.of(PL_FINISH), new RegionalRoute(client, null, PL_ELENA.destination)
			.extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void rovingElvesResumesFromThePebbleAndTheWaterfallInterior()
	{
		statuses.put(REGICIDE, 2);
		statuses.put(WATERFALL_QUEST, 2);
		statuses.put(ROVING_ELVES, 0);
		int phase = QuestVarPlayer.QUEST_ROVING_ELVES.getId();
		when(client.getVarpValue(phase)).thenReturn(3);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var missing = new RegionalRoute(client, bag, ROV_PEBBLE.destination).extend(empty(), Set.of());
		assertTrue(missing.chains.contains(List.of(ROV_PEBBLE, ROV_GUARD, ROV_BLESS, ROV_PLANT, ROV_FINISH)));
		var banked = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST))), true);
		var withPebble = new RegionalRoute(client, banked, ROV_GUARD.destination);
		assertTrue(withPebble.extend(empty(), Set.of()).chains.contains(List.of(ROV_GUARD, ROV_BLESS, ROV_PLANT, ROV_FINISH)));
		assertTrue(TripSupplies.regionalPack(banked, ROV_GUARD, withPebble).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var insideTomb = new RegionalRoute(client, bag, new WorldPoint(2540, 9820, 0));
		assertTrue(insideTomb.extend(empty(), Set.of()).chains.contains(List.of(ROV_GUARD, ROV_BLESS, ROV_PLANT, ROV_FINISH)));
		assertTrue(TripSupplies.regionalPack(bag, ROV_GUARD, insideTomb).entries.isEmpty());
		when(client.getVarpValue(phase)).thenReturn(4);
		var seed = new TripSupplies.Snapshot(List.of(stack(ItemID.ROVING_NEW_CONSECRATION_SEED)), List.of(), Optional.empty(), true);
		var chamber = new RegionalRoute(client, seed, new WorldPoint(2604, 9911, 0));
		assertTrue(chamber.extend(empty(), Set.of()).chains.contains(List.of(ROV_PLANT, ROV_FINISH)));
		var pack = TripSupplies.regionalPack(seed, ROV_PLANT, chamber);
		assertEquals(Set.of(ItemID.ROVING_NEW_CONSECRATION_SEED, ItemID.SPADE),
			pack.entries.stream().map(TripSupplies.Entry::getItemId).collect(Collectors.toSet()));
	}

	@Test
	void biohazardDistinguishesCourierHandInsFromMissingSupplies()
	{
		statuses.put(BIOHAZARD, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_BIOHAZARD.getId())).thenReturn(12);
		var partial = new TripSupplies.Snapshot(List.of(stack(ItemID.PLAGUESAMPLE), stack(ItemID.LIQUID_HONEY),
			stack(ItemID.POH_TABLET_ARDOUGNETELEPORT)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, partial, BIO_CHEMIST.destination);
		assertEquals(BIO_CHEMIST, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(partial, BIO_CHEMIST, model);
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.ETHENEA || e.getItemId() == ItemID.SULPHURIC_BROLINE));
		assertNull(model.elves.best(BIO_CHEMIST.destination, PL_START.destination, Set.of(), true));
		assertEquals(BIO_VARROCK, new RegionalRoute(client, partial, BIO_VARROCK.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void passPackRejectsArrowsThatDoNotFitTheBow()
	{
		statuses.put(UNDERGROUND_PASS, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_UNDERGROUND_PASS.getId())).thenReturn(2);
		when(client.getRealSkillLevel(Skill.RANGED)).thenReturn(23);
		when(client.getBoostedSkillLevel(Skill.RANGED)).thenReturn(25);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.RUNE_ARROW)), List.of(stack(ItemID.WILLOW_SHORTBOW)),
			Optional.of(List.of(stack(ItemID.MITHRIL_ARROW))), true);
		var model = new RegionalRoute(client, bag, UP_BRIDGE.destination);
		assertEquals(UP_BRIDGE, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(bag, UP_BRIDGE, model);
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.RUNE_ARROW));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.MITHRIL_ARROW && e.getAction() == TripSupplies.Action.WITHDRAW));

		var prepared = new TripSupplies.Snapshot(List.of(stack(ItemID.MITHRIL_UNLITARROW), stack(ItemID.RUNE_LITARROW)),
			List.of(stack(ItemID.WILLOW_SHORTBOW)), Optional.empty(), true);
		var preparedRoute = new RegionalRoute(client, prepared, UP_BRIDGE.destination);
		var fireArrows = TripSupplies.regionalPack(prepared, UP_BRIDGE, preparedRoute);
		assertTrue(fireArrows.entries.stream().anyMatch(e -> e.getItemId() == ItemID.MITHRIL_UNLITARROW
			&& e.getAction() == TripSupplies.Action.KEEP));
		assertFalse(fireArrows.entries.stream().anyMatch(e -> e.getItemId() == ItemID.RUNE_LITARROW
			|| e.getItemId() == ItemID.BRONZE_ARROW));

		when(client.getBoostedSkillLevel(Skill.RANGED)).thenReturn(23);
		when(client.getSkillExperience(Skill.RANGED)).thenReturn(Experience.getXpForLevel(25) - 500);
		var shortfall = new RegionalRoute(client, bag, UP_BRIDGE.destination).extend(empty(), Set.of());
		assertTrue(shortfall.blocked.get(UP_BRIDGE).contains("500 XP"));

		when(client.getVarpValue(QuestVarPlayer.QUEST_UNDERGROUND_PASS.getId())).thenReturn(3);
		var beforePit = new RegionalRoute(client, bag, new WorldPoint(2435, 9726, 0));
		assertTrue(TripSupplies.regionalPack(bag, UP_ORBS, beforePit).entries.stream().anyMatch(e -> e.getItemId() == ItemID.ROPE));
		var pastPit = new RegionalRoute(client, bag, UP_ORBS.destination);
		assertFalse(TripSupplies.regionalPack(bag, UP_ORBS, pastPit).entries.stream().anyMatch(e -> e.getItemId() == ItemID.ROPE));
	}

	@Test
	void regicideResumesAtTheCatapultWithASuppliedBomb()
	{
		statuses.put(REGICIDE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_REGICIDE.getId())).thenReturn(11);
		when(client.getVarbitValue(VarbitID.REGICIDE_GIVEN_RABBIT)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.REGICIDE_BARREL_LID_FUSED)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, REG_CATAPULT.destination);
		assertEquals(REG_CATAPULT, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(bag, REG_CATAPULT, model);
		assertEquals(List.of(ItemID.REGICIDE_BARREL_LID_FUSED, ItemID.TINDERBOX), pack.entries.stream().map(TripSupplies.Entry::getItemId)
			.collect(java.util.stream.Collectors.toList()));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TINDERBOX
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void tyrasCharterAndArdougneTabletUseDifferentObservedUnlocks()
	{
		statuses.put(PLAGUE_CITY, 0);
		statuses.put(REGICIDE, 0);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(51);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.POH_TABLET_ARDOUGNETELEPORT),
			new TripSupplies.Stack(ItemID.COINS, 3200, false)), List.of(), Optional.empty(), false);
		var model = new RegionalRoute(client, bag, ElfTravel.KHAZARD);
		assertNull(model.elves.best(ElfTravel.KHAZARD, ElfTravel.TYRAS, Set.of(), true));
		assertNull(model.elves.best(BIO_CHEMIST.destination, PL_START.destination, Set.of(), true));
		assertEquals(ElfTravel.KHAZARD, model.elves.best(ElfTravel.TYRAS, ElfTravel.KHAZARD, Set.of(), true).arrival);
		statuses.put(PLAGUE_CITY, 2);
		statuses.put(REGICIDE, 2);
		var complete = new RegionalRoute(client, bag, ElfTravel.KHAZARD);
		var charter = complete.elves.best(ElfTravel.KHAZARD, ElfTravel.TYRAS, Set.of(), true);
		assertEquals(ElfTravel.TYRAS, charter.arrival);
		assertEquals(3200, charter.coins);
		assertNull(complete.elves.best(ElfTravel.KHAZARD, ElfTravel.TYRAS, Set.of(), false));
		assertEquals(ElfTravel.ARDOUGNE, complete.elves.best(BIO_CHEMIST.destination, PL_START.destination, Set.of(), true).arrival);
	}

	@Test
	void sheepHerderResumesFromFlagsEvenWhenTheJournalStageHasNotChanged()
	{
		statuses.put(SHEEP_HERDER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SHEEP_HERDER.getId())).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SHEEPHERDER_SHEEP_A)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.SHEEPHERDER_SHEEP_B)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SHEEPHERDER_SHEEP_C)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.POISONED_FEED)), List.of(stack(ItemID.CATTLEPROD)),
			Optional.empty(), true);
		var model = new RegionalRoute(client, bag, HERD_PEN.destination);
		assertEquals(List.of("yellow"), model.mourning.sheepToHerd);
		assertEquals(HERD_PEN, model.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(bag, HERD_PEN, model).instructions.contains("Loose sheep: yellow."));
		when(client.getVarbitValue(VarbitID.SHEEPHERDER_SHEEP_C)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SHEEPHERDER_SHEEP_D)).thenReturn(2);
		var ready = new TripSupplies.Snapshot(List.of(stack(ItemID.SHEEPBONESB)), List.of(), Optional.empty(), true);
		var recovery = new RegionalRoute(client, ready, HERD_PEN.destination);
		assertEquals(HERD_BONES, recovery.extend(empty(), Set.of()).chains.get(0).get(0));
		var bones = TripSupplies.regionalPack(ready, HERD_BONES, recovery);
		assertEquals(1, bones.leaveFree);
		assertTrue(bones.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SHEEPBONESB
			&& entry.getAction() == TripSupplies.Action.KEEP));
		assertEquals(List.of(ItemID.SHEEPBONESC, ItemID.SHEEPBONESD), bones.entries.stream()
			.filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN).map(TripSupplies.Entry::getItemId)
			.collect(java.util.stream.Collectors.toList()));
		assertFalse(bones.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SHEEPBONESA));
		for (int colour : List.of(VarbitID.SHEEPHERDER_SHEEP_B, VarbitID.SHEEPHERDER_SHEEP_C, VarbitID.SHEEPHERDER_SHEEP_D))
			when(client.getVarbitValue(colour)).thenReturn(6);
		assertEquals(List.of(HERD_FINISH), new RegionalRoute(client, bag, HERD_PEN.destination).extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void chompyRequiresCraftedArrowsAndAppliesSkillGatesAtEachAction()
	{
		statuses.put(BIG_CHOMPY_BIRD_HUNTING, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_BIG_CHOMPY_BIRD_HUNTING.getId())).thenReturn(5);
		when(client.getRealSkillLevel(Skill.FLETCHING)).thenReturn(4);
		when(client.getBoostedSkillLevel(Skill.FLETCHING)).thenReturn(4);
		when(client.getSkillExperience(Skill.FLETCHING)).thenReturn(Experience.getXpForLevel(5) - 1);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(29);
		var supplied = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.OGRE_ARROW))), false);
		var model = new RegionalRoute(client, supplied, CHOMPY_ARROWS.destination);
		var waiting = model.extend(empty(), Set.of());
		assertTrue(waiting.blocked.get(CHOMPY_ARROWS).contains("1 XP"));
		var pack = TripSupplies.regionalPack(supplied, CHOMPY_ARROWS, model);
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.OGRE_ARROW));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.FEATHER && e.getQuantity() == 40));

		when(client.getBoostedSkillLevel(Skill.FLETCHING)).thenReturn(5);
		when(client.getRealSkillLevel(Skill.RANGED)).thenReturn(29);
		when(client.getBoostedSkillLevel(Skill.RANGED)).thenReturn(30);
		when(client.getSkillExperience(Skill.RANGED)).thenReturn(Experience.getXpForLevel(30) - 500);
		var readyToCraft = new RegionalRoute(client, supplied, CHOMPY_ARROWS.destination).extend(empty(), Set.of());
		assertEquals(CHOMPY_ARROWS, readyToCraft.chains.get(0).get(0));
		assertTrue(readyToCraft.blocked.get(CHOMPY_HUNT).contains("500 XP"));

		when(client.getRealSkillLevel(Skill.RANGED)).thenReturn(30);
		var readyToHunt = new RegionalRoute(client, supplied, CHOMPY_ARROWS.destination).extend(empty(), Set.of());
		assertTrue(readyToHunt.chains.get(0).contains(CHOMPY_HUNT));
		assertTrue(readyToHunt.blocked.get(CHOMPY_COOK).contains("Cooking 30"));

		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(29);
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(Experience.getXpForLevel(30) - 100);
		var cookReward = new HouseRoute.Plan(List.of(List.of(FINISH_COOK)), Map.of(), Map.of());
		var projected = new RegionalRoute(client, supplied, CHOMPY_ARROWS.destination).extend(cookReward, Set.of());
		assertEquals(Set.of(FINISH_COOK), projected.requires.get(CHOMPY_COOK));
		assertFalse(projected.blocked.containsKey(CHOMPY_COOK));

		when(client.getVarpValue(QuestVarPlayer.QUEST_BIG_CHOMPY_BIRD_HUNTING.getId())).thenReturn(55);
		var cooked = new TripSupplies.Snapshot(List.of(stack(ItemID.COOKED_S_CHOMPY)), List.of(), Optional.empty(), true);
		assertEquals(List.of(CHOMPY_FINISH), new RegionalRoute(client, cooked, CHOMPY_COOK.destination)
			.extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void mourningsEndRequiresBothSideQuestsAndCanUseTheChompyRangedReward()
	{
		statuses.put(MOURNINGS_END_PART_I, 1);
		statuses.put(MOURNINGS_END_PART_II, 1);
		statuses.put(BIG_CHOMPY_BIRD_HUNTING, 0);
		statuses.put(SHEEP_HERDER, 1);
		when(client.getVarpValue(QuestVarPlayer.QUEST_BIG_CHOMPY_BIRD_HUNTING.getId())).thenReturn(60);
		when(client.getRealSkillLevel(Skill.RANGED)).thenReturn(59);
		when(client.getBoostedSkillLevel(Skill.RANGED)).thenReturn(63);
		when(client.getSkillExperience(Skill.RANGED)).thenReturn(Experience.getXpForLevel(60) - 700);
		var model = new RegionalRoute(client, null, HERD_START.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(Set.of(CHOMPY_FINISH, HERD_FINISH), plan.requires.get(ME1_START));
		assertEquals(Set.of(ME1_FINISH), plan.requires.get(ME2_START));
		var actual = model.extend(empty(), Set.of(CHOMPY_FINISH));
		assertTrue(actual.blocked.get(ME1_START).contains("700 XP"));
		var ordered = CheckpointPlanner.plan(plan.chains, HERD_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, model, plan.requires).stops;
		assertTrue(ordered.indexOf(CHOMPY_FINISH) < ordered.indexOf(ME1_START));
		assertTrue(ordered.indexOf(ME1_FINISH) < ordered.indexOf(ME2_START));
	}

	@Test
	void mournerDyePackUsesLoadedAmmoAndOnlyTheOutstandingColours()
	{
		statuses.put(MOURNINGS_END_PART_I, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_MOURNINGS_END_PART_I.getId())).thenReturn(5);
		when(client.getVarbitValue(VarbitID.MOURNING_DYE_CHAT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MOURNING_SHEEP_GREEN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MOURNING_SHEEP_RED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MOURNING_GUN_AMMO)).thenReturn(4);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.MOURNING_PAINT_GUN),
			stack(ItemID.MOURNING_OGRE_BELLOWS_BLUE)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, ME1_TOADS.destination);
		assertEquals(ME1_TOADS, model.extend(empty(), Set.of()).chains.get(0).get(0));
		assertEquals(List.of("blue"), model.mourning.toadsNeeded.stream().map(paint -> paint.colour)
			.collect(java.util.stream.Collectors.toList()));
		var pack = TripSupplies.regionalPack(bag, ME1_TOADS, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.MOURNING_OGRE_BELLOWS_BLUE));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.YELLOWDYE || e.getItemId() == ItemID.BLUEDYE));
		when(client.getVarbitValue(VarbitID.MOURNING_GUN_AMMO)).thenReturn(3);
		var loadedBlue = new RegionalRoute(client, bag, ME1_TOADS.destination);
		assertEquals(List.of("yellow"), loadedBlue.mourning.toadsNeeded.stream().map(paint -> paint.colour)
			.collect(java.util.stream.Collectors.toList()));
		when(client.getVarbitValue(VarbitID.MOURNING_SHEEP_YELLOW)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MOURNING_SHEEP_BLUE)).thenReturn(1);
		assertEquals(ME1_REPORT, new RegionalRoute(client, bag, ME1_REPORT.destination).extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void templeUsesChestFlagsAndKeepsTheTalismanAndThorgelRoutesDistinct()
	{
		statuses.put(MOURNINGS_END_PART_II, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_MOURNINGS_END_PART_II.getId())).thenReturn(40);
		when(client.getVarbitValue(VarbitID.MOURNING_TEMPLE_PARTS_2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MOURNING_TEMPLE_PARTS_3)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.MOURNING_CRYSTAL_NEW_SAMPLE)), List.of(),
			Optional.empty(), true);
		var model = new RegionalRoute(client, bag, ME2_LIGHT3.destination);
		assertEquals(ME2_LIGHT3, model.extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarbitValue(VarbitID.MOURNING_LIGHT_DOOR_1_C_FIRST_TIME)).thenReturn(1);
		var thorgel = new RegionalRoute(client, bag, ME2_DEATH.destination);
		assertEquals(ME2_DEATH, thorgel.extend(empty(), Set.of()).chains.get(0).get(0));
		var thorgelPack = TripSupplies.regionalPack(bag, ME2_DEATH, thorgel);
		assertTrue(thorgelPack.instructions.stream().anyMatch(s -> s.contains("Thorgel")));
		assertTrue(thorgelPack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.DEATH_TALISMAN
			&& e.getAction() == TripSupplies.Action.OBTAIN && e.getQuantity() == 1 && e.getDetail().isEmpty()));
		var catalytic = new TripSupplies.Snapshot(bag.inventory, List.of(stack(ItemID.TIARA_CATALYTIC)), Optional.empty(), true);
		var direct = new RegionalRoute(client, catalytic, ME2_DEATH.destination);
		assertEquals(ME2_CHARGE, direct.extend(empty(), Set.of()).chains.get(0).get(0));
		assertFalse(TripSupplies.regionalPack(catalytic, ME2_CHARGE, direct).entries.stream().anyMatch(e -> e.getItemId() == ItemID.DEATH_TALISMAN));
		var charged = new TripSupplies.Snapshot(List.of(stack(ItemID.MOURNING_CRYSTAL_NEW_POWERED)), List.of(), Optional.empty(), true);
		assertEquals(List.of(ME2_SEAL, ME2_FINISH), new RegionalRoute(client, charged, ME2_CHARGE.destination)
			.extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void templePackingRequiresTheExcavationKeyUnlessTheProfileRecordsItOnTheKeyRing()
	{
		statuses.put(MOURNINGS_END_PART_II, 0);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.FAVOUR_KEY_RING)), List.of(), Optional.empty(), true);
		var unconfirmed = new RegionalRoute(client, bag, ME2_KEY.destination);
		var unconfirmedPack = TripSupplies.regionalPack(bag, ME2_SAMPLE, unconfirmed);
		assertTrue(unconfirmedPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MOURNING_EXCAVATION_KEY));
		var config = mock(ConfigManager.class);
		when(config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "newkey")).thenReturn("true");
		var confirmed = new RegionalRoute(client, bag, ME2_KEY.destination, true, Evidence.UNKNOWN, false,
			PlanningProgress.UNKNOWN, PlanningEvidence.UNKNOWN, 0, false, null,
			com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress.UNKNOWN, 0, false, config, Set.of());
		var confirmedPack = TripSupplies.regionalPack(bag, ME2_SAMPLE, confirmed);
		assertTrue(confirmedPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.FAVOUR_KEY_RING));
		assertFalse(confirmedPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MOURNING_EXCAVATION_KEY));
	}

	@Test
	void lletyaTransportUsesOnlyACarriedCrystalCharge()
	{
		statuses.put(MOURNINGS_END_PART_I, 0);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.MOURNING_TELEPORT_CRYSTAL_1)), List.of(), Optional.empty(), true);
		var origin = ME1_SOAP.destination;
		var model = new RegionalRoute(client, bag, origin);
		assertEquals(ElfTravel.LLETYA, model.elves.best(origin, ME1_ARIANWYN.destination, Set.of(), true).arrival);
		assertEquals("Arandar pass", model.elves.best(origin, ME1_ARIANWYN.destination, Set.of(), false).location);
		var bank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(bag.inventory), true);
		assertFalse("Teleport crystal".equals(new RegionalRoute(client, bank, origin).elves
			.best(origin, ME1_ARIANWYN.destination, Set.of(), true).location));
	}

	@Test
	void songStartRequiresThePrerequisitesAndUsesOnlyBaseOrProjectedLevels()
	{
		statuses.put(SONG_OF_THE_ELVES, 1);
		statuses.put(MOURNINGS_END_PART_II, 0);
		statuses.put(MAKING_HISTORY, 1);
		when(client.getVarbitValue(QuestVarbits.QUEST_MOURNINGS_END_PART_II.getId())).thenReturn(50);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(70);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(70);
		when(client.getSkillExperience(any(Skill.class))).thenReturn(Experience.getXpForLevel(70));
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(69);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(72);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(Experience.getXpForLevel(70) - 59000);

		var model = new RegionalRoute(client, null, SONG_START.destination);
		var forecast = model.extend(empty(), Set.of());
		assertEquals(Set.of(ME2_FINISH, HISTORY_FINISH), forecast.requires.get(SONG_START));
		var steps = CheckpointPlanner.plan(forecast.chains, SONG_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, model, forecast.requires).stops;
		assertTrue(steps.indexOf(ME2_FINISH) >= 0 && steps.indexOf(ME2_FINISH) < steps.indexOf(SONG_START));
		assertTrue(steps.indexOf(HISTORY_FINISH) >= 0 && steps.indexOf(HISTORY_FINISH) < steps.indexOf(SONG_START));
		assertEquals(8, RegionalRoute.rewards(SONG_OF_THE_ELVES).size());
		assertTrue(RegionalRoute.rewards(SONG_OF_THE_ELVES).values().stream().allMatch(xp -> xp == 40000));
		statuses.put(MOURNINGS_END_PART_II, 2);
		assertTrue(new RegionalRoute(client, null, SONG_START.destination).extend(empty(), Set.of())
			.blocked.get(SONG_START).contains("59000 XP"));
	}

	@Test
	void songUsesWesternSupportFlagsAndResumesInsideTheLibrary()
	{
		statuses.put(SONG_OF_THE_ELVES, 0);
		int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
		when(client.getVarbitValue(stage)).thenReturn(40);
		var west = new RegionalRoute(client, null, SONG_WEST.destination);
		assertEquals(SONG_WEST, west.extend(empty(), Set.of()).chains.get(0).get(0));
		for (int flag : List.of(VarbitID.SOTE_WEST_FOOD1, VarbitID.SOTE_WEST_FOOD2, VarbitID.SOTE_WEST_FOOD3,
			VarbitID.SOTE_WEST_CHURCH, VarbitID.SOTE_WEST_NURSE, VarbitID.SOTE_WEST_GENERAL_STORE))
		{
			when(client.getVarbitValue(flag)).thenReturn(1);
		}
		assertEquals(SONG_EAST, new RegionalRoute(client, null, SONG_WEST.destination).extend(empty(), Set.of()).chains.get(0).get(0));

		when(client.getVarbitValue(stage)).thenReturn(107);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var inside = new RegionalRoute(client, bag, SONG_TRAHAEARN_SEAL.destination);
		assertEquals(SONG_TRAHAEARN_SEAL, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
		assertEquals(0, TripSupplies.regionalPack(bag, SONG_TRAHAEARN_SEAL, inside).leaveFree);
		var outside = new RegionalRoute(client, bag, SONG_LIBRARY.destination);
		assertEquals(8, TripSupplies.regionalPack(bag, SONG_TRAHAEARN_SEAL, outside).leaveFree);
	}

	@Test
	void songKeepsTheBattleCheckpointOnlyInsideTheArdougneInstance()
	{
		statuses.put(SONG_OF_THE_ELVES, 0);
		int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
		when(client.getVarbitValue(stage)).thenReturn(42);
		var west = new WorldPoint(2549, 3314, 0);
		var publicCity = new RegionalRoute(client, null, west);
		assertNull(publicCity.interiorStop(publicCity.extend(empty(), Set.of()).chains));

		when(client.isInInstancedRegion()).thenReturn(true);
		var firstBattle = new RegionalRoute(client, null, west);
		assertEquals(SONG_UPRISING, firstBattle.interiorStop(firstBattle.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(stage)).thenReturn(45);
		var basement = new RegionalRoute(client, null, new WorldPoint(2040, 4639, 0));
		assertEquals(SONG_BASEMENT, basement.interiorStop(basement.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(stage)).thenReturn(46);
		var castle = new RegionalRoute(client, null, new WorldPoint(2585, 3297, 1));
		assertEquals(SONG_KNIGHTS, castle.interiorStop(castle.extend(empty(), Set.of()).chains));
	}

	@Test
	void songUsesTheElderFlagsAndPacksOnlyTheOutstandingExplosives()
	{
		statuses.put(SONG_OF_THE_ELVES, 0);
		statuses.put(DRAGON_SLAYER_II, 1);
		int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
		when(client.getVarbitValue(stage)).thenReturn(82);
		for (boolean ironman : List.of(false, true))
		{
			var emptyBank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), ironman);
			var route = new RegionalRoute(client, emptyBank, SONG_TRAHAEARN.destination);
			var missing = TripSupplies.regionalPack(emptyBank, SONG_TRAHAEARN, route).entries;
			assertTrue(missing.stream().anyMatch(entry -> entry.getItemId() == ItemID.RUNITE_BAR
				&& entry.getQuantity() == 1 && entry.getDetail().isEmpty()
				&& entry.getAction() == (ironman ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)));

			var hasBar = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.RUNITE_BAR))), ironman);
			var bankedRoute = new RegionalRoute(client, hasBar, SONG_TRAHAEARN.destination);
			assertTrue(TripSupplies.regionalPack(hasBar, SONG_TRAHAEARN, bankedRoute).entries.stream()
				.anyMatch(entry -> entry.getItemId() == ItemID.RUNITE_BAR && entry.getAction() == TripSupplies.Action.WITHDRAW));
		}
		when(client.getVarbitValue(stage)).thenReturn(160);
		when(client.getVarbitValue(VarbitID.SOTE_ITHELL)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SOTE_MEILYR)).thenReturn(1);
		assertEquals(SONG_STATUE, new RegionalRoute(client, null, SONG_STATUE.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarbitValue(VarbitID.SOTE_ITHELL)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.SOTE_MEILYR)).thenReturn(3);
		assertEquals(SONG_DIG_PRIF, new RegionalRoute(client, null, SONG_DIG_PRIF.destination).extend(empty(), Set.of()).chains.get(0).get(0));

		when(client.getVarbitValue(stage)).thenReturn(167);
		when(client.getVarbitValue(VarbitID.SOTE_UPASS_HOLE_1)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SOTE_UPASS_HOLE_2)).thenReturn(2);
		var bag = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.SOTE_EXPLOSIVE_POTION, 3, false)),
			List.of(), Optional.empty(), true);
		var camp = new RegionalRoute(client, bag, SONG_HOLES.destination);
		assertEquals(SONG_HOLES, camp.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(bag, SONG_HOLES, camp);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SOTE_EXPLOSIVE_POTION
			&& e.getQuantity() == 2 && e.getAction() == TripSupplies.Action.OBTAIN));
		for (int hole : List.of(VarbitID.SOTE_UPASS_HOLE_3, VarbitID.SOTE_UPASS_HOLE_4, VarbitID.SOTE_UPASS_HOLE_5,
			VarbitID.SOTE_UPASS_HOLE_6, VarbitID.SOTE_UPASS_HOLE_7))
		{
			when(client.getVarbitValue(hole)).thenReturn(2);
		}
		assertEquals(SONG_DEFEND, new RegionalRoute(client, bag, SONG_HOLES.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarbitValue(stage)).thenReturn(188);
		assertEquals(List.of(SONG_FINISH), new RegionalRoute(client, bag, SONG_FINISH.destination).extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void prifddinasCrystalNeedsObservedCompletionAndACarriedCharge()
	{
		statuses.put(SONG_OF_THE_ELVES, 0);
		int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
		when(client.getVarbitValue(stage)).thenReturn(152);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.MOURNING_TELEPORT_CRYSTAL_1)), List.of(), Optional.empty(), true);
		var origin = SONG_START.destination;
		var battle = new RegionalRoute(client, bag, origin).elves.best(origin, ElfTravel.LLETYA, Set.of(), true);
		assertTrue(battle == null || !"Teleport crystal".equals(battle.location));
		when(client.getVarbitValue(stage)).thenReturn(188);
		var forecast = new RegionalRoute(client, bag, origin).elves.best(origin, ElfTravel.PRIFDDINAS, Set.of(SONG_FINISH), true);
		assertTrue(forecast == null || !ElfTravel.PRIFDDINAS.equals(forecast.arrival));

		statuses.put(SONG_OF_THE_ELVES, 2);
		var unlocked = new RegionalRoute(client, bag, origin).elves.best(origin, ElfTravel.PRIFDDINAS, Set.of(), true);
		assertEquals(ElfTravel.PRIFDDINAS, unlocked.arrival);
		var bank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(bag.inventory), true);
		var banked = new RegionalRoute(client, bank, origin).elves.best(origin, ElfTravel.PRIFDDINAS, Set.of(), true);
		assertTrue(banked == null || !ElfTravel.PRIFDDINAS.equals(banked.arrival));
	}

	@Test
	void fortressUsesLiveQuestPointsOrAHandInThatHasStillToHappen()
	{
		statuses.put(BLACK_KNIGHTS_FORTRESS, 1);
		statuses.put(MURDER_MYSTERY, 0);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(9);
		when(client.getVarpValue(QuestVarPlayer.QUEST_MURDER_MYSTERY.getId())).thenReturn(1);
		var model = new RegionalRoute(client, null, BK_START.destination);
		var forecast = model.extend(empty(), Set.of());
		assertEquals(Set.of(MM_SUSPECT), forecast.requires.get(BK_START));
		assertTrue(model.extend(empty(), Set.of(MM_SUSPECT)).blocked.get(BK_START).contains("12 quest points"));

		statuses.put(MURDER_MYSTERY, 2);
		assertTrue(new RegionalRoute(client, null, BK_START.destination).extend(empty(), Set.of()).blocked.containsKey(BK_START));
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(12);
		var freeWorld = new RegionalRoute(client, null, BK_START.destination, false).extend(empty(), Set.of());
		assertEquals(BK_START, freeWorld.chains.get(0).get(0));
		assertFalse(freeWorld.requires.containsKey(BK_START));
	}

	@Test
	void merlinUsesObservedIngredientsAndDoesNotRequireAttackTwenty()
	{
		statuses.put(MERLINS_CRYSTAL, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_MERLINS_CRYSTAL.getId())).thenReturn(4);
		when(client.getRealSkillLevel(Skill.ATTACK)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.BAT_BONES), stack(ItemID.LIT_BLACK_CANDLE),
			stack(ItemID.EXCALIBUR)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, MC_RITUAL.destination);
		assertEquals(MC_RITUAL, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(bag, MC_RITUAL, model);
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.TINDERBOX));
		when(client.getVarpValue(QuestVarPlayer.QUEST_MERLINS_CRYSTAL.getId())).thenReturn(5);
		assertEquals(List.of(MC_CRYSTAL, MC_FINISH), new RegionalRoute(client, bag, MC_CRYSTAL.destination).extend(empty(), Set.of()).chains.get(0));
		assertEquals(Map.of(Skill.FIREMAKING, 1000), RegionalRoute.rewards(MERLINS_CRYSTAL));
	}

	@Test
	void grailAllowsTheOpeningButRequiresBaseAttackAtTheTitan()
	{
		statuses.put(HOLY_GRAIL, 1);
		when(client.getRealSkillLevel(Skill.ATTACK)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.ATTACK)).thenReturn(22);
		var opening = new RegionalRoute(client, null, HG_START.destination).extend(empty(), Set.of());
		assertTrue(opening.chains.get(0).contains(HG_WHISTLES));
		assertTrue(opening.blocked.get(HG_TITAN).contains("base Attack 20"));
		assertFalse(opening.chains.get(0).contains(HG_FINISH));

		statuses.put(HOLY_GRAIL, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_HOLY_GRAIL.getId())).thenReturn(8);
		var oneWhistle = new TripSupplies.Snapshot(List.of(stack(ItemID.MAGIC_WHISTLE), stack(ItemID.MAGIC_GOLDEN_FEATHER)),
			List.of(), Optional.of(List.of(stack(ItemID.MAGIC_WHISTLE))), true);
		var afterFight = new RegionalRoute(client, oneWhistle, HG_PERCIVAL.destination);
		assertEquals(HG_PERCIVAL, afterFight.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(oneWhistle, HG_PERCIVAL, afterFight);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.MAGIC_WHISTLE
			&& e.getQuantity() == 1 && e.getAction() == TripSupplies.Action.WITHDRAW));
		when(client.getVarpValue(QuestVarPlayer.QUEST_HOLY_GRAIL.getId())).thenReturn(9);
		var grail = new TripSupplies.Snapshot(List.of(stack(ItemID.HOLY_GRAIL)), List.of(), Optional.empty(), true);
		assertEquals(List.of(HG_FINISH), new RegionalRoute(client, grail, HG_FINISH.destination).extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void murderMysteryResumesFromEvidenceInTheCurrentProfile()
	{
		statuses.put(MURDER_MYSTERY, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_MURDER_MYSTERY.getId())).thenReturn(1);
		var config = mock(ConfigManager.class);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.MURDERFINGERPRINT), stack(ItemID.MURDERPOT2)),
			List.of(), Optional.empty(), true);
		var unknown = new RegionalRoute(client, bag, MM_POISON.destination, true, MurderMystery.observedEvidence(config, true));
		assertEquals(MM_POISON, unknown.extend(empty(), Set.of()).chains.get(0).get(0));
		when(config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "murdermysterytalkedtopoisonsalesman")).thenReturn("true");
		assertEquals(MurderMystery.Evidence.UNKNOWN, MurderMystery.observedEvidence(config, true));
		when(config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "murdermysterytalkedtopoisonsalesmanpot")).thenReturn("true");
		var resumed = new RegionalRoute(client, bag, MM_SUSPECT.destination, true, MurderMystery.observedEvidence(config, true));
		assertEquals(List.of(MM_SUSPECT), resumed.extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void ransomDependsOnTheHolyGrailHandInAndLastFavourLamp()
	{
		statuses.put(KINGS_RANSOM, 1);
		statuses.put(HOLY_GRAIL, 0);
		statuses.put(ONE_SMALL_FAVOUR, 0);
		when(client.getRealSkillLevel(Skill.DEFENCE)).thenReturn(64);
		when(client.getBoostedSkillLevel(Skill.DEFENCE)).thenReturn(67);
		when(client.getSkillExperience(Skill.DEFENCE)).thenReturn(Experience.getXpForLevel(65) - 15000);
		when(client.getVarpValue(QuestVarPlayer.QUEST_HOLY_GRAIL.getId())).thenReturn(9);
		when(client.getVarpValue(QuestVarPlayer.QUEST_ONE_SMALL_FAVOUR.getId())).thenReturn(275);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.HOLY_GRAIL)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, KR_START.destination);
		assertEquals(Set.of(HG_FINISH, FAVOUR_LAMPS), model.extend(empty(), Set.of()).requires.get(KR_START));
		statuses.put(HOLY_GRAIL, 2);
		assertTrue(new RegionalRoute(client, bag, KR_START.destination).extend(empty(), Set.of())
			.blocked.get(KR_START).contains("15000 XP"));
	}

	@Test
	void ransomUsesReturnedCluesAndAcceptsAnEquippedPlateskirt()
	{
		statuses.put(KINGS_RANSOM, 0);
		when(client.getVarbitValue(VarbitID.KR_QUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.KR_CLUE_NOTE)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.KR_CLUE_FORM)),
			List.of(stack(ItemID.BLACK_PLATESKIRT_TRIM), stack(ItemID.BLACK_PLATEBODY), stack(ItemID.BLACK_FULL_HELM)),
			Optional.empty(), true);
		var cluePack = TripSupplies.regionalPack(bag, KR_CLUES, new RegionalRoute(client, bag, KR_CLUES.destination));
		assertFalse(cluePack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.KR_CLUE_NOTE));
		assertTrue(cluePack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.KR_CLUE_ARMOUR));
		when(client.getVarbitValue(VarbitID.KR_QUEST)).thenReturn(75);
		var fortressPack = TripSupplies.regionalPack(bag, KR_ARTHUR, new RegionalRoute(client, bag, KR_ARTHUR.destination));
		assertFalse(fortressPack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.BLACK_PLATELEGS));
		for (boolean ironman : List.of(false, true))
		{
			var partial = new TripSupplies.Snapshot(List.of(), List.of(),
				Optional.of(List.of(stack(ItemID.BLACK_PLATEBODY))), ironman);
			var route = new RegionalRoute(client, partial, KR_ARTHUR.destination);
			var entries = TripSupplies.regionalPack(partial, KR_ARTHUR, route).entries;
			assertTrue(entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BLACK_PLATEBODY
				&& entry.getAction() == TripSupplies.Action.WITHDRAW));
			assertTrue(entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BLACK_FULL_HELM
				&& entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));
			assertTrue(entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ENAKH_GRANITE_TINY
				&& entry.getAction() == (ironman ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)
				&& entry.getDetail().isEmpty()));
		}

		statuses.put(KINGS_RANSOM, 2);
		var held = new TripSupplies.Snapshot(List.of(stack(ItemID.KR_REWARD_LAMP)), List.of(), Optional.empty(), true);
		assertEquals(List.of(KR_LAMP), new RegionalRoute(client, held, KR_FINISH.destination).extend(empty(), Set.of()).chains.get(0));
		assertTrue(new RegionalRoute(client, null, KR_FINISH.destination).extend(empty(), Set.of()).chains.isEmpty());
	}

	@Test
	void dragonSlayerWaitsForAnOutstandingPointAwardOnAFreeWorld()
	{
		statuses.put(DRAGON_SLAYER_I, 1);
		statuses.put(BLACK_KNIGHTS_FORTRESS, 0);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(29);
		when(client.getVarpValue(QuestVarPlayer.QUEST_BLACK_KNIGHTS_FORTRESS.getId())).thenReturn(3);
		var regional = new RegionalRoute(client, null, DS_START.destination, false);
		var plan = regional.extend(empty(), Set.of());
		assertEquals(Set.of(BK_FINISH), plan.requires.get(DS_START));
		var ordered = CheckpointPlanner.plan(plan.chains, DS_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, regional, plan.requires).stops;
		assertTrue(ordered.indexOf(BK_FINISH) >= 0 && ordered.indexOf(BK_FINISH) < ordered.indexOf(DS_START));
		assertTrue(regional.extend(empty(), Set.of(BK_FINISH)).blocked.get(DS_START).contains("32 quest points"));
		statuses.put(BLACK_KNIGHTS_FORTRESS, 2);
		assertTrue(new RegionalRoute(client, null, DS_START.destination, false).extend(empty(), Set.of()).blocked.containsKey(DS_START));
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(32);
		assertEquals(DS_START, new RegionalRoute(client, null, DS_START.destination, false).extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void dragonSlayerUsesPartiallyConsumedDoorAndHullSupplies()
	{
		statuses.put(DRAGON_SLAYER_I, 0);
		when(client.getVarpValue(VarPlayerID.DRAGONQUEST)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.DRAGONSLAYER_SECRET_TOLD)).thenReturn(1);
		when(client.getVarpValue(VarPlayerID.DRAGONQUESTVAR)).thenReturn((1 << 17) | (1 << 19));
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.BOWL_UNFIRED)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, DS_THALZAR.destination, false);
		assertEquals(DS_THALZAR, route.extend(empty(), Set.of()).chains.get(0).get(0));
		var door = TripSupplies.regionalPack(items, DS_THALZAR, route);
		assertFalse(door.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SILK || e.getItemId() == ItemID.LOBSTER_POT));
		assertTrue(door.entries.stream().anyMatch(e -> e.getItemId() == ItemID.WIZARDS_MIND_BOMB));

		when(client.getVarpValue(VarPlayerID.DRAGONQUEST)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.DRAGONSLAYER_SHIP_TWOTHIRD_FIXED)).thenReturn(1);
		var hull = new TripSupplies.Snapshot(List.of(stack(ItemID.DRAGONMAP), stack(ItemID.ANTIDRAGONBREATHSHIELD),
			new TripSupplies.Stack(ItemID.NAILS, 15, false)), List.of(), Optional.empty(), true);
		var bought = new RegionalRoute(client, hull, DS_REPAIR.destination, false);
		assertEquals(DS_REPAIR, bought.extend(empty(), Set.of()).chains.get(0).get(0));
		var repair = TripSupplies.regionalPack(hull, DS_REPAIR, bought);
		assertTrue(repair.entries.stream().anyMatch(e -> e.getItemId() == ItemID.NAILS && e.getQuantity() == 15
			&& e.getAction() == TripSupplies.Action.OBTAIN));
		assertTrue(repair.entries.stream().anyMatch(e -> e.getItemId() == ItemID.WOODPLANK && e.getQuantity() == 1));
		assertFalse(repair.entries.stream().anyMatch(e -> e.getItemId() == ItemID.COINS));
	}

	@Test
	void dragonSlayerUsesOnlyAvailableWormbrainMethodsAndKeepsTheCrandorUnlock()
	{
		statuses.put(DRAGON_SLAYER_I, 0);
		when(client.getVarpValue(VarPlayerID.DRAGONQUEST)).thenReturn(2);
		var funded = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.COINS, 10000, false), stack(ItemID.LAWRUNE)),
			List.of(stack(ItemID.STAFF_OF_AIR)), Optional.empty(), true);
		var standard = new RegionalRoute(client, funded, DS_LOZAR.destination, false);
		var cast = TripSupplies.regionalPack(funded, DS_LOZAR, standard);
		assertTrue(cast.entries.stream().anyMatch(e -> e.getItemId() == ItemID.LAWRUNE));
		assertFalse(cast.entries.stream().anyMatch(e -> e.getItemId() == ItemID.COINS || e.getItemId() == ItemID.AIRRUNE));
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		var otherBook = new RegionalRoute(client, funded, DS_LOZAR.destination);
		assertTrue(TripSupplies.regionalPack(funded, DS_LOZAR, otherBook).entries.stream().anyMatch(e -> e.getItemId() == ItemID.COINS));

		when(client.getVarpValue(VarPlayerID.DRAGONQUEST)).thenReturn(8);
		// Leaving Crandor without opening the shortcut unlocks it, so the ship is not needed again.
		assertEquals(DS_VOLCANO, new RegionalRoute(client, funded, DS_SAIL.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		assertEquals(DS_SHORTCUT, new RegionalRoute(client, funded, DS_SHORTCUT.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarpValue(VarPlayerID.DRAGONQUESTVAR)).thenReturn(1 << 6);
		assertEquals(DS_VOLCANO, new RegionalRoute(client, funded, DS_SAIL.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		assertEquals(DS_ELVARG, new RegionalRoute(client, funded, DS_ELVARG.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		assertEquals(DS_ELVARG, new RegionalRoute(client, funded, DS_SHORTCUT.destination).extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void arravFollowsEitherGangAndResumesAtTheObservedCertificate()
	{
		statuses.put(SHIELD_OF_ARRAV_PHOENIX_GANG, 0);
		when(client.getVarpValue(VarPlayerID.PHOENIXGANG)).thenReturn(8);
		var intel = new TripSupplies.Snapshot(List.of(stack(ItemID.INTELLIGENCE_REPORT)), List.of(), Optional.empty(), true);
		var phoenix = new RegionalRoute(client, intel, ARRAV_JOIN.destination, false);
		assertEquals(SHIELD_OF_ARRAV_PHOENIX_GANG, phoenix.arrav.guide());
		assertEquals(ARRAV_JOIN, phoenix.extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarpValue(VarPlayerID.BLACKARMGANG)).thenReturn(2);
		var blackArm = new RegionalRoute(client, intel, ARRAV_STOREROOM.destination, false);
		assertEquals(SHIELD_OF_ARRAV_BLACK_ARM_GANG, blackArm.arrav.guide());
		assertEquals(ARRAV_STOREROOM, blackArm.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(intel, ARRAV_STOREROOM, blackArm).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.PHOENIXKEY2 && e.getAction() == TripSupplies.Action.OBTAIN));

		var crossbows = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.PHOENIX_CROSSBOW, 2, false)),
			List.of(), Optional.empty(), true);
		assertEquals(ARRAV_CROSSBOWS, new RegionalRoute(client, crossbows, ARRAV_KATRINE.destination, false)
			.extend(empty(), Set.of()).chains.get(0).get(0));
		var halves = new TripSupplies.Snapshot(List.of(stack(ItemID.ARRAVCERTIFICATE_RHT)), List.of(),
			Optional.of(List.of(stack(ItemID.ARRAVCERTIFICATE_LFT))), true);
		var combine = new RegionalRoute(client, halves, ARRAV_CURATOR.destination, false);
		assertEquals(List.of(ARRAV_COMBINE, ARRAV_FINISH), combine.extend(empty(), Set.of()).chains.get(0));
		assertTrue(TripSupplies.regionalPack(halves, ARRAV_COMBINE, combine).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.ARRAVCERTIFICATE_LFT && e.getAction() == TripSupplies.Action.WITHDRAW));
		when(client.getVarbitValue(VarbitID.SOA_SHIELD_GIVEN)).thenReturn(1);
		var borrowedHalf = new TripSupplies.Snapshot(List.of(stack(ItemID.ARRAVCERTIFICATE_LFT)), List.of(), Optional.empty(), true);
		assertEquals(ARRAV_CURATOR, new RegionalRoute(client, borrowedHalf, ARRAV_CURATOR.destination, false)
			.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void heroesUsesScheduledPrerequisitePointsAndOrdersTheThreeProofsBeforeTheReward()
	{
		statuses.put(HEROES_QUEST, 1);
		statuses.put(DRAGON_SLAYER_I, 0);
		statuses.put(SHIELD_OF_ARRAV_PHOENIX_GANG, 0);
		statuses.put(MERLINS_CRYSTAL, 0);
		statuses.put(LOST_CITY, 0);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(43);
		when(client.getVarpValue(VarPlayerID.DRAGONQUEST)).thenReturn(9);
		when(client.getVarpValue(QuestVarPlayer.QUEST_MERLINS_CRYSTAL.getId())).thenReturn(6);
		when(client.getVarpValue(QuestVarPlayer.QUEST_LOST_CITY.getId())).thenReturn(3);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.ARRAVCERTIFICATE), stack(ItemID.DRAMEN_STAFF),
			stack(ItemID.OILY_FISHING_ROD), stack(ItemID.SMITHING_UNIFORM_GLOVES_ICE)), List.of(), Optional.empty(), true);
		var regional = new RegionalRoute(client, bag, HE_START.destination);
		var forecast = regional.extend(empty(), Set.of());
		assertEquals(Set.of(DS_FINISH, ARRAV_FINISH, MC_FINISH, LC_FINISH), forecast.requires.get(HE_START));
		assertEquals(Set.of(HE_START), forecast.requires.get(HE_TAV_ENTRY));
		assertEquals(Set.of(HE_START), forecast.requires.get(HE_STRAVEN));
		assertEquals(Set.of(HE_START), forecast.requires.get(HE_ENTRANA));
		assertEquals(Set.of(HE_START, HE_COOK, HE_STRAVEN_RETURN, HE_FIREBIRD), forecast.requires.get(HE_FINISH));
		var ordered = CheckpointPlanner.plan(forecast.chains, HE_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, regional, forecast.requires).stops;
		assertTrue(ordered.contains(HE_FINISH));
		for (var terminal : Set.of(HE_COOK, HE_STRAVEN_RETURN, HE_FIREBIRD))
			assertTrue(ordered.indexOf(terminal) >= 0 && ordered.indexOf(terminal) < ordered.indexOf(HE_FINISH));
		assertTrue(regional.extend(empty(), Set.of(ARRAV_FINISH)).blocked.get(HE_START).contains("Shield of Arrav"));
		assertEquals(12, RegionalRoute.rewards(HEROES_QUEST).size());
	}

	@Test
	void heroesCanPursueTheArmbandWhileTheEelAndIceProofsAreGated()
	{
		statuses.put(HEROES_QUEST, 0);
		when(client.getVarpValue(VarPlayerID.HEROQUEST)).thenReturn(7);
		when(client.getVarpValue(VarPlayerID.BLACKARMGANG)).thenReturn(4);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(52);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(49);
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(Experience.getXpForLevel(53) - 325);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(Experience.getXpForLevel(50) - 475);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.RAW_LAVA_EEL)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, bag, HE_TROBERT.destination);
		var plan = route.extend(empty(), Set.of());
		assertEquals(List.of(HE_TROBERT, HE_MANSION, HE_BLACK_GRIP, HE_CHEST, HE_KATRINE_RETURN), plan.chains.get(0));
		assertTrue(plan.blocked.get(HE_COOK).contains("Cooking 53 (325 XP)"));
		assertTrue(plan.blocked.get(HE_ICE).contains("Mining 50 (475 XP)"));
		assertEquals(List.of(new SkillGap(HE_COOK, Skill.COOKING, 53, 325),
			new SkillGap(HE_ICE, Skill.MINING, 50, 475)), plan.skillGaps);
		assertTrue(plan.blocked.containsKey(HE_FINISH));

		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(53);
		var glove = new TripSupplies.Snapshot(bag.inventory, List.of(stack(ItemID.SMITHING_UNIFORM_GLOVES_ICE)), Optional.empty(), true);
		var ready = new RegionalRoute(client, glove, HE_TROBERT.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.contains(List.of(HE_COOK)));
		assertTrue(ready.chains.contains(List.of(HE_ENTRANA, HE_FIREBIRD)));
		assertTrue(ready.skillGaps.isEmpty());
		assertEquals(Set.of(HE_COOK, HE_KATRINE_RETURN, HE_FIREBIRD), ready.requires.get(HE_FINISH));
	}

	@Test
	void heroesDisguiseBudgetsOnlyForMissingArmourAfterCarriedAndBankedCoins()
	{
		statuses.put(HEROES_QUEST, 0);
		when(client.getVarpValue(VarPlayerID.HEROQUEST)).thenReturn(9);
		when(client.getVarpValue(VarPlayerID.BLACKARMGANG)).thenReturn(4);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.ID_PAPERS), new TripSupplies.Stack(ItemID.COINS, 500, false)),
			List.of(stack(ItemID.BLACK_FULL_HELM)),
			Optional.of(List.of(stack(ItemID.BLACK_PLATEBODY), new TripSupplies.Stack(ItemID.COINS, 1_000, false))), true);
		var regional = new RegionalRoute(client, bag, HE_MANSION.destination);
		var pack = TripSupplies.regionalPack(bag, HE_MANSION, regional);
		assertEquals("Make another 996 GP.", pack.coinShortfallAdvice(false));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BLACK_PLATEBODY
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BLACK_PLATELEGS
			&& entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));
	}

	@Test
	void heroesRecognisesAnOilyPearlRodAndTheDustyKeyRingWithoutRepeatingPreparation()
	{
		statuses.put(HEROES_QUEST, 0);
		when(client.getVarpValue(VarPlayerID.HEROQUEST)).thenReturn(6);
		when(client.getBoostedSkillLevel(Skill.FISHING)).thenReturn(53);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(69);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.MASTER_THIEF_ARMBAND), stack(ItemID.HOT_FEATHER),
			stack(ItemID.FAVOUR_KEY_RING), stack(ItemID.FISHING_BAIT)),
			List.of(stack(ItemID.FISHINGROD_PEARL_OILY)), Optional.empty(), true);
		var keyRing = new RegionalRoute(client, items, HE_TAV_ENTRY.destination, true,
			MurderMystery.Evidence.UNKNOWN, true);
		assertEquals(List.of(HE_TAV_ENTRY, HE_FISH, HE_COOK), keyRing.extend(empty(), Set.of()).chains.get(0));
		var packing = TripSupplies.regionalPack(items, HE_TAV_ENTRY, keyRing);
		assertTrue(packing.entries.stream().anyMatch(e -> e.getItemId() == ItemID.FAVOUR_KEY_RING));
		assertFalse(packing.entries.stream().anyMatch(e -> e.getItemId() == ItemID.OILY_FISHING_ROD || e.getItemId() == ItemID.DUSTY_KEY));
		assertTrue(new RegionalRoute(client, items, HE_TAV_ENTRY.destination).extend(empty(), Set.of()).chains.get(0).contains(HE_DUSTY));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(70);
		assertFalse(new RegionalRoute(client, items, HE_TAV_ENTRY.destination).extend(empty(), Set.of()).chains.get(0).contains(HE_DUSTY));
	}

	@Test
	void heroesKeepsThePartnerCheckpointAndCanReclaimTheArmband()
	{
		statuses.put(HEROES_QUEST, 0);
		when(client.getVarpValue(VarPlayerID.HEROQUEST)).thenReturn(4);
		var proofs = new TripSupplies.Snapshot(List.of(stack(ItemID.LAVA_EEL), stack(ItemID.HOT_FEATHER), stack(ItemID.PETECANDLESTICK)),
			List.of(), Optional.empty(), true);
		var waiting = new RegionalRoute(client, proofs, HE_PHOENIX_KEY.destination);
		var plan = waiting.extend(empty(), Set.of());
		assertEquals(HE_PHOENIX_KEY, plan.chains.get(0).get(0));
		assertTrue(waiting.extend(empty(), Set.of(HE_PHOENIX_KEY)).blocked.containsKey(HE_FINISH));
		when(client.getVarpValue(VarPlayerID.HEROQUEST)).thenReturn(6);
		var returnToStraven = new RegionalRoute(client, proofs, HE_STRAVEN_RETURN.destination);
		assertEquals(List.of(HE_STRAVEN_RETURN), returnToStraven.extend(empty(), Set.of()).chains.get(0));
		assertFalse(TripSupplies.regionalPack(proofs, HE_STRAVEN_RETURN, returnToStraven).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.PETECANDLESTICK));
	}

	@Test
	void familyCrestPacksOnlyTheOutstandingJewelleryAndUsesTheCorrectSpellbook()
	{
		statuses.put(FAMILY_CREST, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_FAMILY_CREST.getId())).thenReturn(7);
		var partlyMade = new TripSupplies.Snapshot(List.of(stack(ItemID.PERFECT_RUBY_RING), stack(ItemID.PERFECT_GOLD_ORE)),
			List.of(), Optional.of(List.of(stack(ItemID.UNCUT_RUBY))), true);
		var regional = new RegionalRoute(client, partlyMade, FC_SMELT.destination);
		assertEquals(FC_SMELT, regional.extend(empty(), Set.of()).chains.get(0).get(0));
		var craft = TripSupplies.regionalPack(partlyMade, FC_CRAFT, regional);
		assertTrue(craft.entries.stream().anyMatch(e -> e.getItemId() == ItemID.UNCUT_RUBY && e.getQuantity() == 1
			&& e.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(craft.entries.stream().anyMatch(e -> e.getItemId() == ItemID.PERFECT_GOLD_BAR && e.getAction() == TripSupplies.Action.OBTAIN));
		assertFalse(craft.entries.stream().anyMatch(e -> e.getItemId() == ItemID.RING_MOULD));
		assertTrue(craft.entries.stream().anyMatch(e -> e.getItemId() == ItemID.NECKLACE_MOULD));
		assertEquals(Map.of(Skill.MINING, 2000, Skill.SMITHING, 2000, Skill.CRAFTING, 2000), RegionalRoute.rewards(FAMILY_CREST));

		when(client.getVarpValue(QuestVarPlayer.QUEST_FAMILY_CREST.getId())).thenReturn(10);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		assertTrue(new RegionalRoute(client, partlyMade, FC_CHRONOZON.destination).extend(empty(), Set.of())
			.blocked.get(FC_CHRONOZON).contains("standard spellbook"));
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		var staff = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.STAFF_OF_AIR)), Optional.empty(), true);
		var fight = TripSupplies.regionalPack(staff, FC_CHRONOZON, new RegionalRoute(client, staff, FC_CHRONOZON.destination));
		assertTrue(fight.entries.stream().anyMatch(e -> e.getItemId() == ItemID.DEATHRUNE && e.getQuantity() == 4));
		assertFalse(fight.entries.stream().anyMatch(e -> e.getItemId() == ItemID.AIRRUNE));
		var noStaff = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.AIRRUNE, 12, false)),
			List.of(), Optional.empty(), true);
		var shortOfAir = TripSupplies.regionalPack(noStaff, FC_CHRONOZON, new RegionalRoute(client, noStaff, FC_CHRONOZON.destination));
		assertTrue(shortOfAir.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.AIRRUNE
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 1));
	}

	@Test
	void familyCrestPacksCookedFishAndKeepsTheSparePoisonCure()
	{
		statuses.put(FAMILY_CREST, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_FAMILY_CREST.getId())).thenReturn(2);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.RELICYMS_BALM1)), List.of(),
			Optional.of(List.of(stack(ItemID.RAW_TUNA), stack(ItemID.BASS), stack(ItemID._4DOSEANTIPOISON),
				stack(ItemID._1DOSEANTIPOISON))), true);
		var model = new RegionalRoute(client, supplies, FC_CALEB.destination);
		var fish = TripSupplies.regionalPack(supplies, FC_CALEB, model);
		assertTrue(fish.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TUNA
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getDetail().isEmpty()));
		assertTrue(fish.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BASS
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(fish.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.RAW_TUNA));
		assertTrue(fish.instructions.isEmpty());
		var standard = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var standardPack = TripSupplies.regionalPack(standard, FC_CALEB, new RegionalRoute(client, standard, FC_CALEB.destination));
		assertTrue(standardPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TUNA
			&& entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));
		when(client.getVarpValue(QuestVarPlayer.QUEST_FAMILY_CREST.getId())).thenReturn(9);
		var healer = new RegionalRoute(client, supplies, FC_JOHN.destination);
		var potion = TripSupplies.regionalPack(supplies, FC_JOHN, healer);
		assertEquals(List.of(ItemID._1DOSEANTIPOISON),
			potion.entries.stream().map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
	}

	@Test
	void legendsStartCanDependOnFamilyCrestQuestPointsAndItsMiningReward()
	{
		statuses.put(LEGENDS_QUEST, 1);
		statuses.put(FAMILY_CREST, 0);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(106);
		when(client.getVarpValue(QuestVarPlayer.QUEST_FAMILY_CREST.getId())).thenReturn(10);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(51);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(51);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(Experience.getXpForLevel(52) - 1500);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.FAMILY_CREST)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, LG_START.destination);
		var forecast = model.extend(empty(), Set.of());
		assertEquals(Set.of(FC_FINISH), forecast.requires.get(LG_START));
		assertEquals(Set.of(FC_FINISH), forecast.requires.get(LG_BOULDERS));
		assertTrue(forecast.chains.stream().anyMatch(chain -> chain.contains(LG_FINISH)));

		statuses.put(FAMILY_CREST, 2);
		assertTrue(new RegionalRoute(client, bag, LG_START.destination).extend(empty(), Set.of())
			.blocked.get(LG_START).contains("107 quest points"));
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(107);
		var actual = new RegionalRoute(client, bag, LG_START.destination).extend(empty(), Set.of());
		assertTrue(actual.blocked.get(LG_BOULDERS).contains("Mining 52"));
		assertFalse(actual.chains.stream().anyMatch(chain -> chain.contains(LG_FINISH)));
	}

	@Test
	void legendsResumesTheQuizAndRuneWallUsingObservedProgress()
	{
		statuses.put(LEGENDS_QUEST, 0);
		int questVar = QuestVarPlayer.QUEST_LEGENDS_QUEST.getId();
		when(client.getVarpValue(questVar)).thenReturn(1);
		var supply = new TripSupplies.Snapshot(List.of(stack(ItemID.THKARAMJAMAP)), List.of(), Optional.empty(), true);
		var mapping = new RegionalRoute(client, supply, LG_MIDDLE.destination, true, MurderMystery.Evidence.UNKNOWN,
			false, new PlanningProgress(5, 0, false, false));
		var remaining = mapping.extend(empty(), Set.of()).chains.get(0);
		assertEquals(LG_MIDDLE, remaining.get(0));
		assertFalse(remaining.contains(LG_EAST));
		assertEquals(1, mapping.legends.sheetsLeft(LG_MIDDLE));
		when(client.getVarpValue(questVar)).thenReturn(8);
		var wall = new RegionalRoute(client, supply, LG_RUNES.destination, true, MurderMystery.Evidence.UNKNOWN,
			false, new PlanningProgress(0, 4, true, false));
		assertEquals(LG_RUNES, wall.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(supply, LG_RUNES, wall);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.LAWRUNE && e.getQuantity() == 1));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SOULRUNE || e.getItemId() == ItemID.MINDRUNE));
	}

	@Test
	void legendsAvoidsRebrewingAndRequiresTheLastTrainingChoiceBeforeTheFinalHandIn()
	{
		statuses.put(LEGENDS_QUEST, 0);
		int questVar = QuestVarPlayer.QUEST_LEGENDS_QUEST.getId();
		when(client.getVarpValue(questVar)).thenReturn(15);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.BRAVERY_POT), stack(ItemID.STAFFORB)),
			List.of(stack(ItemID.STAFF_OF_WATER)), Optional.empty(), true);
		var orb = new RegionalRoute(client, bag, LG_ORB.destination);
		assertEquals(LG_ORB, orb.extend(empty(), Set.of()).chains.get(0).get(0));
		var casting = TripSupplies.regionalPack(bag, LG_ORB, orb);
		assertTrue(casting.entries.stream().anyMatch(e -> e.getItemId() == ItemID.COSMICRUNE && e.getQuantity() == 3));
		assertFalse(casting.entries.stream().anyMatch(e -> e.getItemId() == ItemID.WATERRUNE));
		when(client.getVarpValue(questVar)).thenReturn(65);
		var training = new RegionalRoute(client, bag, LG_TRAIN.destination);
		assertEquals(List.of(LG_TRAIN, LG_FINISH), training.extend(empty(), Set.of()).chains.get(0));
		assertEquals(1, training.legends.trainingLeft());
		assertTrue(RegionalRoute.rewards(LEGENDS_QUEST).isEmpty());
		when(client.getVarpValue(questVar)).thenReturn(70);
		assertEquals(List.of(LG_FINISH), new RegionalRoute(client, bag, LG_FINISH.destination).extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void legendsBowlDistinguishesMissingPrayerXpFromDrainedPrayerPoints()
	{
		statuses.put(LEGENDS_QUEST, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_LEGENDS_QUEST.getId())).thenReturn(8);
		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(41);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(41);
		int target = Experience.getXpForLevel(42);
		when(client.getSkillExperience(Skill.PRAYER)).thenReturn(target - 500);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.BOOK_OF_BINDING), stack(ItemID.GOLDBOWL_EMPTY)),
			List.of(), Optional.empty(), true);
		var shortfall = new RegionalRoute(client, bag, LG_BLESS.destination).extend(empty(), Set.of());
		assertTrue(shortfall.skillGaps.contains(new SkillGap(LG_BLESS, Skill.PRAYER, 42, 500)));
		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(42);
		when(client.getSkillExperience(Skill.PRAYER)).thenReturn(target);
		var drained = new RegionalRoute(client, bag, LG_BLESS.destination).extend(empty(), Set.of());
		assertTrue(drained.blocked.get(LG_BLESS).contains("42 current Prayer points"));
		assertFalse(drained.skillGaps.stream().anyMatch(gap -> gap.getCheckpoint() == LG_BLESS));
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(42);
		assertEquals(LG_BLESS, new RegionalRoute(client, bag, LG_BLESS.destination).extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void legendsTreeNeedsHerbloreEvenWhenTheBraveryPotionWasPreparedEarlier()
	{
		statuses.put(LEGENDS_QUEST, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_LEGENDS_QUEST.getId())).thenReturn(25);
		when(client.getRealSkillLevel(Skill.HERBLORE)).thenReturn(44);
		when(client.getBoostedSkillLevel(Skill.HERBLORE)).thenReturn(44);
		when(client.getSkillExperience(Skill.HERBLORE)).thenReturn(Experience.getXpForLevel(45) - 600);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.YOMMISEEDS_GERM), stack(ItemID.GOLDBOWLBLESS_PURE),
			stack(ItemID.RUNE_AXE)), List.of(), Optional.empty(), true);
		var blocked = new RegionalRoute(client, bag, LG_TREE.destination).extend(empty(), Set.of());
		assertTrue(blocked.skillGaps.contains(new SkillGap(LG_TREE, Skill.HERBLORE, 45, 600)));
		assertTrue(blocked.blocked.get(LG_TREE).contains("600 XP"));
		when(client.getBoostedSkillLevel(Skill.HERBLORE)).thenReturn(45);
		var ready = new RegionalRoute(client, bag, LG_TREE.destination).extend(empty(), Set.of());
		assertEquals(LG_TREE, ready.chains.get(0).get(0));
	}

	@Test
	void legendsGuildAndSouthernKaramjaUseThePublicRingsWhenAvailable()
	{
		WorldPoint guild = new WorldPoint(2740, 3351, 0);
		var ring = FairyTravel.best(guild, LG_WEST.destination, new FairyTravel.Access(true, true, false, false));
		assertEquals(new WorldPoint(2801, 3003, 0), ring.arrival);
		assertTrue(ring.instruction.contains("Equip your dramen or lunar staff"));
		assertNull(FairyTravel.best(guild, LG_WEST.destination, FairyTravel.Access.NONE));
	}

	@Test
	void gertrudeUsesThePreparedSardineAndResumesWithTheKittenAlreadyFound()
	{
		statuses.put(GERTRUDES_CAT, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_GERTRUDES_CAT.getId())).thenReturn(3);
		var seasoned = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.SEASONED_SARDINE))), true);
		var route = new RegionalRoute(client, seasoned, GC_FISH.destination);
		assertEquals(GC_FISH, route.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(seasoned, GC_FISH, route);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SEASONED_SARDINE && e.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.RAW_SARDINE || e.getItemId() == ItemID.BUCKET_MILK));
		when(client.getVarpValue(QuestVarPlayer.QUEST_GERTRUDES_CAT.getId())).thenReturn(4);
		var kitten = new TripSupplies.Snapshot(List.of(stack(ItemID.GERTRUDEKITTENS)), List.of(), Optional.empty(), true);
		assertEquals(List.of(GC_REUNITE, GC_FINISH), new RegionalRoute(client, kitten, GC_REUNITE.destination).extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void sophanemQuestsUseTheKittenAndAmuletHandInsInOrder()
	{
		statuses.put(GERTRUDES_CAT, 0);
		statuses.put(ICTHLARINS_LITTLE_HELPER, 1);
		statuses.put(A_TAIL_OF_TWO_CATS, 1);
		when(client.getVarpValue(QuestVarPlayer.QUEST_GERTRUDES_CAT.getId())).thenReturn(5);
		var forecast = new RegionalRoute(client, null, GC_FINISH.destination).extend(empty(), Set.of());
		assertEquals(Set.of(GC_FINISH), forecast.requires.get(IC_START));
		assertEquals(Set.of(IC_FINISH), forecast.requires.get(TC_START));
		assertFalse(forecast.chains.stream().anyMatch(chain -> chain.contains(IC_CAT) || chain.contains(TC_REPLACE)));

		statuses.put(GERTRUDES_CAT, 2);
		statuses.put(ICTHLARINS_LITTLE_HELPER, 2);
		var lost = new RegionalRoute(client, null, TC_START.destination).extend(empty(), Set.of());
		assertEquals(List.of(TC_CAT, TC_REPLACE, TC_START), lost.chains.get(0).subList(0, 3));
	}

	@Test
	void sophanemResumesTheAssignedJarAndDoesNotCollectDeliveredRitualSupplies()
	{
		statuses.put(ICTHLARINS_LITTLE_HELPER, 0);
		when(client.getVarbitValue(VarbitID.ICS_LITTLE_VAR)).thenReturn(11);
		var jar = new TripSupplies.Snapshot(List.of(stack(ItemID.KITTENOBJECT), stack(ItemID.ICS_LITTLE_CANOPIC_JAR_INTESTINES)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, jar, IC_JAR.destination);
		assertEquals(IC_JAR, route.extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarbitValue(VarbitID.ICS_LITTLE_VAR)).thenReturn(12);
		var afterGuardian = new RegionalRoute(client, jar, IC_RETURN_JAR.destination);
		assertEquals(IC_RETURN_JAR, afterGuardian.extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarbitValue(VarbitID.ICS_LITTLE_VAR)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.ICS_GOTSALT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ICS_GOTLINEN)).thenReturn(1);
		var partial = new RegionalRoute(client, jar, IC_EMBALMER.destination);
		assertEquals(IC_EMBALMER, partial.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(jar, IC_EMBALMER, partial);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.ICS_LITTLE_SAP_BUCKET));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SLAYER_BAG_OF_SALT || e.getItemId() == ItemID.COINS));
		when(client.getVarbitValue(VarbitID.ICS_GOTSAP)).thenReturn(1);
		assertEquals(IC_CARPENTER, new RegionalRoute(client, jar, IC_EMBALMER.destination).extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void unferthsGrowingPotatoesFreeThePlannerToPursueOtherQuests()
	{
		statuses.put(A_TAIL_OF_TWO_CATS, 0);
		statuses.put(DORICS_QUEST, 1);
		when(client.getVarbitValue(VarbitID.TWOCATS_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.TWOCATS_CHORES_TIDYGARDEN)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.TWOCATS_CHORES_TIDYHOUSE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.TWOCATS_CHORES_WARMHUMAN)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.TWOCATS_CHORES_FEEDHUMAN)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.TWOCATS_CHORES_TIDYHUMAN)).thenReturn(8);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.KITTENOBJECT), stack(ItemID.TWOCATS_AMULETOFCATSPEAK)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, TC_CHORES.destination);
		var forecast = route.extend(empty(), Set.of());
		assertTrue(forecast.chains.contains(List.of(TC_WAIT)));
		assertTrue(forecast.blocked.get(TC_REPORT).contains("still growing"));
		var ordered = CheckpointPlanner.plan(forecast.chains, TC_CHORES.destination, null, 0, 0, false, false,
			TC_WAIT, null, null, null, null, null, route, forecast.requires).stops;
		assertEquals(DORIC_DELIVER, ordered.get(0));
		when(client.getVarbitValue(VarbitID.TWOCATS_CHORES_TIDYGARDEN)).thenReturn(8);
		assertTrue(new RegionalRoute(client, items, TC_CHORES.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == TC_REPORT));
	}

	@Test
	void tailRewardUsesOneSharedLampActionAndReservesRoomForThePresent()
	{
		var rewards = new TripSupplies.Snapshot(List.of(stack(ItemID.TWOCATS_PRESENT), stack(ItemID.TWOCATS_REWARDLAMP)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, rewards, TC_FINISH.destination);
		var actions = route.extend(empty(), Set.of());
		assertTrue(actions.chains.contains(List.of(TC_PRESENT)));
		assertTrue(actions.chains.contains(List.of(TC_LAMP)));
		assertFalse(actions.chains.contains(List.of(FT2_LAMP)));
		assertEquals(2, TripSupplies.regionalPack(rewards, TC_PRESENT, route).leaveFree);
	}

	@Test
	void avaProjectsThePriestHandInAndUsesOnlyTheRemainingOfferingSupplies()
	{
		statuses.put(ANIMAL_MAGNETISM, 1);
		statuses.put(PRIEST_IN_PERIL, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_PRIEST_IN_PERIL.getId())).thenReturn(90);
		var route = new RegionalRoute(client, null, AN_START.destination);
		assertEquals(Set.of(PIP_REWARD), route.extend(empty(), Set.of()).requires.get(AN_START));

		statuses.put(ANIMAL_MAGNETISM, 0);
		statuses.put(PRIEST_IN_PERIL, 2);
		when(client.getVarbitValue(VarbitID.ANMA_MAIN)).thenReturn(100);
		var partial = new TripSupplies.Snapshot(List.of(stack(ItemID.ANMA_CHICKEN_SACK_FULL),
			new TripSupplies.Stack(ItemID.ECTOTOKEN, 5, false), stack(ItemID.BUCKET_ECTOPLASM), stack(ItemID.POT_BONEMEAL)),
			List.of(), Optional.empty(), true);
		var preparing = new RegionalRoute(client, partial, AN_ECTO.destination);
		assertEquals(AN_ECTO, preparing.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(partial, AN_ECTO, preparing);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.POT_BONEMEAL && e.getQuantity() == 1));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.POT_EMPTY || e.getItemId() == ItemID.BUCKET_EMPTY));
		var ready = new TripSupplies.Snapshot(List.of(stack(ItemID.ANMA_CHICKEN_SACK_FULL),
			new TripSupplies.Stack(ItemID.ECTOTOKEN, 10, false)), List.of(), Optional.empty(), true);
		var buying = new RegionalRoute(client, ready, AN_CHICKENS.destination);
		assertEquals(AN_CHICKENS, buying.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(ready, AN_CHICKENS, buying).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.ECTOTOKEN && e.getQuantity() == 10));
	}

	@Test
	void digsiteLetsThePlayerStartBeforeTheStudySkillGate()
	{
		statuses.put(THE_DIG_SITE, 1);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(24);
		var route = new RegionalRoute(client, null, DG_START.destination);
		var blocked = route.extend(empty(), Set.of());
		assertEquals(List.of(DG_START, DG_LETTER, DG_FIRST_ATTEMPT), blocked.chains.get(0));
		assertTrue(blocked.blocked.get(DG_STUDY_ONE).contains("Thieving 25"));
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(24);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(25);
		var boosted = new RegionalRoute(client, null, DG_START.destination).extend(empty(), Set.of());
		assertTrue(boosted.chains.get(0).contains(DG_FINISH));
	}

	@Test
	void digsiteResumesFromAnIdentifiedReagentOrPreparedTablet()
	{
		statuses.put(THE_DIG_SITE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_DIG_SITE.getId())).thenReturn(5);
		var qualified = new TripSupplies.Snapshot(List.of(stack(ItemID.TROWEL)), List.of(), Optional.empty(), true);
		var excavation = new RegionalRoute(client, qualified, DG_EXAM_THREE.destination);
		assertEquals(DG_TALISMAN, excavation.extend(empty(), Set.of()).chains.get(0).get(0));
		var talisman = new TripSupplies.Snapshot(List.of(stack(ItemID.DIGTALISMAN)), List.of(), Optional.empty(), true);
		var examiner = new RegionalRoute(client, talisman, DG_TALISMAN.destination);
		assertEquals(DG_INVITATION, examiner.extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_DIG_SITE.getId())).thenReturn(6);
		when(client.getVarbitValue(VarbitID.ITDIGSITEWINCH1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ITDIGSITEWINCH2)).thenReturn(1);
		var liquidAndPowder = new TripSupplies.Snapshot(List.of(stack(ItemID.NITROGLYCERIN)),
			List.of(), Optional.of(List.of(stack(ItemID.UNIDENTIFIED_POWDER))), true);
		var dig = new RegionalRoute(client, liquidAndPowder, DG_ANALYSE.destination);
		assertEquals(DG_ANALYSE, dig.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(liquidAndPowder, DG_ANALYSE, dig).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.UNIDENTIFIED_POWDER && e.getAction() == TripSupplies.Action.WITHDRAW));
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_DIG_SITE.getId())).thenReturn(8);
		var tablet = new TripSupplies.Snapshot(List.of(stack(ItemID.ZAROSSTONETABLET)), List.of(), Optional.empty(), true);
		var finish = new RegionalRoute(client, tablet, new WorldPoint(3373, 9746, 0));
		assertEquals(List.of(List.of(DG_FINISH)), finish.extend(empty(), Set.of()).chains);
		assertEquals(DG_FINISH, finish.interiorStop(finish.extend(empty(), Set.of()).chains));
	}

	@Test
	void boneVoyageCanProjectCleaningAfterTheDigSiteHandIn()
	{
		statuses.put(THE_DIG_SITE, 0);
		statuses.put(BONE_VOYAGE, 1);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_DIG_SITE.getId())).thenReturn(8);
		when(client.getVarbitValue(VarbitID.VM_KUDOS)).thenReturn(94);
		when(client.getVarbitValue(VarbitID.VM_NATHIS_REWARD_GIVEN)).thenReturn(1);
		when(client.getVarbitValue(intThat(id -> id >= VarbitID.VM_STAFF_OF_ARMADYL && id <= VarbitID.VM_RUNES))).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VM_DOV)).thenReturn(1);
		var route = new RegionalRoute(client, null, DG_FINISH.destination);
		var plan = route.extend(empty(), Set.of());
		assertEquals(Set.of(DG_FINISH), plan.requires.get(BV_KUDOS_FINDS));
		assertEquals(Set.of(DG_FINISH, BV_KUDOS_FINDS), plan.requires.get(BV_START));
		var replay = CheckpointPlanner.plan(plan.chains, DG_FINISH.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, route, plan.requires).stops;
		assertTrue(replay.contains(BV_START));
		assertTrue(replay.indexOf(DG_FINISH) < replay.indexOf(BV_KUDOS_FINDS));
		assertTrue(replay.indexOf(BV_KUDOS_FINDS) < replay.indexOf(BV_START));
		assertTrue(route.extend(empty(), Set.of(BV_KUDOS_FINDS)).blocked.get(BV_START).contains("94 observed"));
	}

	@Test
	void boneVoyageUsesOneRemainingQuizDisplayOrRequiresAReport()
	{
		statuses.put(BONE_VOYAGE, 1);
		when(client.getVarbitValue(VarbitID.VM_KUDOS)).thenReturn(99);
		when(client.getVarbitValue(intThat(id -> id >= VarbitID.VM_DIGSITE_SYMBOL_ANC && id <= VarbitID.VM_RUNES))).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VM_DOV)).thenReturn(1);
		when(client.getVarbitValue(intThat(id -> id >= VarbitID.VM_NATHIS_DRAGON_DISPLAY && id < VarbitID.VM_NATHIS_LEECH_DISPLAY))).thenReturn(1);
		var quiz = new RegionalRoute(client, null, BV_KUDOS_QUIZ.destination);
		assertEquals(1, quiz.museum.remainingDisplays);
		assertEquals(Set.of(BV_KUDOS_QUIZ), quiz.extend(empty(), Set.of()).requires.get(BV_START));
		assertEquals(Set.of(BV_KUDOS_QUIZ), quiz.extend(empty(), Set.of()).requires.get(BV_KUDOS_REWARD));

		statuses.put(RUNE_MYSTERIES, 1);
		when(client.getVarbitValue(VarbitID.VM_RUNES)).thenReturn(0);
		when(client.getVarbitValue(VarbitID.VM_NATHIS_DISPLAY_ALLDONE)).thenReturn(1);
		var report = new RegionalRoute(client, null, BV_KUDOS_HISTORY.destination);
		assertTrue(report.extend(empty(), Set.of()).blocked.get(BV_START).contains("99 observed"));
		var plan = report.extend(new HouseRoute.Plan(List.of(List.of(RETURN_NOTES)), Map.of(), Map.of()), Set.of());
		assertEquals(Set.of(RETURN_NOTES), plan.requires.get(BV_KUDOS_HISTORY));
		assertEquals(Set.of(BV_KUDOS_HISTORY), plan.requires.get(BV_START));
	}

	@Test
	void boneVoyageUsesTheGuildGateAndBudgetsOnlyOutstandingPotionIngredients()
	{
		statuses.put(BONE_VOYAGE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_BONE_VOYAGE.getId())).thenReturn(11);
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(59);
		assertEquals(BV_GATE, new RegionalRoute(client, null, BV_GATE.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(60);
		assertEquals(BV_GUILD, new RegionalRoute(client, null, BV_GATE.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarbitValue(QuestVarbits.QUEST_BONE_VOYAGE.getId())).thenReturn(25);
		when(client.getVarbitValue(VarbitID.FOSSILQUEST_LUCKY_CHARM)).thenReturn(2);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.VODKA), stack(ItemID.MARRENTILLVIAL)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, supplies, BV_POTION.destination);
		assertEquals(List.of(BV_POTION, BV_HAND_POTION, BV_FINISH), route.extend(empty(), Set.of()).chains.get(0));
		var pack = TripSupplies.regionalPack(supplies, BV_POTION, route);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.VODKA && e.getQuantity() == 1
			&& e.getAction() == TripSupplies.Action.BUY && e.getDetail().contains("Funch")));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.MARRENTILLVIAL && e.getAction() == TripSupplies.Action.KEEP));
	}

	@Test
	void fossilIslandQuickTravelRequiresTheVoyageUnlock()
	{
		var access = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false);
		assertNull(CheckpointPlanner.travelLeg(BV_START.destination, FossilIslandTravel.CAMP, access));
		var unlocked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false,
			false, false, false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, true);
		assertEquals(FossilIslandTravel.CAMP, CheckpointPlanner.travelLeg(BV_START.destination, FossilIslandTravel.CAMP, unlocked).arrival);
		assertEquals(FossilIslandTravel.DIGSITE, CheckpointPlanner.travelLeg(FossilIslandTravel.CAMP, BV_START.destination, unlocked).arrival);
	}

	@Test
	void fremennikTrialsRunIndependentlyAndPeerUsuallyTakesTheLastVote()
	{
		statuses.put(THE_FREMENNIK_TRIALS, 1);
		var model = new RegionalRoute(client, null, FR_SWENSEN.destination);
		var initial = model.extend(empty(), Set.of());
		assertEquals(Set.of(FR_START), initial.requires.get(FR_SWENSEN));
		assertEquals(Set.copyOf(FremennikProgress.TERMINALS), initial.requires.get(FR_FINISH));
		assertEquals(Set.of(FR_START, FR_SWENSEN, FR_THORVALD, FR_PERFORM, FR_DRINK, FR_RETURN_TALISMAN, FR_FLOWER),
			initial.requires.get(FR_PEER));

		statuses.put(THE_FREMENNIK_TRIALS, 0);
		when(client.getVarpValue(VarPlayerID.VIKING)).thenReturn(1);
		var ready = new RegionalRoute(client, null, FR_SWENSEN.destination);
		var open = ready.extend(empty(), Set.of());
		var route = CheckpointPlanner.plan(open.chains, FR_SWENSEN.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, ready, open.requires).stops;
		assertEquals(FR_SWENSEN, route.get(0));
		assertTrue(route.indexOf(FR_PEER) < route.indexOf(FR_FINISH));
		assertTrue(ready.extend(empty(), Set.of(FR_SWENSEN)).blocked.get(FR_FINISH).contains("Restore"));
	}

	@Test
	void fremennikTrialsResumeTheOutstandingVotesAndCanFinishWithoutLocalHistory()
	{
		statuses.put(THE_FREMENNIK_TRIALS, 0);
		when(client.getVarpValue(VarPlayerID.VIKING)).thenReturn(4);
		var evidence = new PlanningEvidence(Set.of(Trial.OLAF, Trial.MANNI, Trial.SIGMUND), Set.of());
		var pack = new TripSupplies.Snapshot(List.of(stack(ItemID.VIKING_DRAUGEN_TALISMAN)), List.of(), Optional.empty(), true);
		var observed = new RegionalRoute(client, pack, FR_RETURN_TALISMAN.destination, true, Evidence.UNKNOWN,
			false, PlanningProgress.UNKNOWN, evidence).extend(empty(), Set.of());
		assertTrue(observed.chains.contains(List.of(FR_RETURN_TALISMAN)));
		assertEquals(Set.of(FR_RETURN_TALISMAN, FR_SWENSEN, FR_THORVALD, FR_PEER), observed.requires.get(FR_FINISH));
		assertFalse(observed.chains.stream().anyMatch(chain -> chain.contains(FR_LYRE_DROP) || chain.contains(FR_DRAUGEN)));
		assertEquals(List.of(List.of(FR_SYNC)), new RegionalRoute(client, pack, FR_START.destination).extend(empty(), Set.of()).chains);
		when(client.getVarpValue(VarPlayerID.VIKING)).thenReturn(8);
		assertEquals(List.of(List.of(FR_FINISH)), new RegionalRoute(client, pack, FR_FINISH.destination).extend(empty(), Set.of()).chains);
	}

	@Test
	void fremennikJournalReconcilesPerCharacterVotesOnlyWhenTheLiveCountMatches()
	{
		var config = mock(ConfigManager.class);
		var title = mock(Widget.class);
		var content = mock(Widget.class);
		when(client.macroExpand(anyString())).thenAnswer(call -> call.getArgument(0));
		when(client.getWidget(InterfaceID.Questjournal.TITLE >>> 16, InterfaceID.Questjournal.TITLE & 0xffff)).thenReturn(title);
		when(client.getWidget(InterfaceID.Questjournal.TEXTLAYER >>> 16, InterfaceID.Questjournal.TEXTLAYER & 0xffff)).thenReturn(content);
		when(title.getText()).thenReturn("The Fremennik Trials");
		when(content.getStaticChildren()).thenReturn(new Widget[0]);
		when(content.getText()).thenReturn("I now have the Bard's vote. I now have the Seer's vote.");
		String group = QuestHelperConfig.QUEST_BACKGROUND_GROUP;
		when(config.getRSProfileConfiguration(group, "fremmytrialsfinishedmanni")).thenReturn("true");
		assertEquals(Set.of(Trial.MANNI), TheFremennikTrials.planningEvidence(client, config, 4).votes);
		verify(config, never()).setRSProfileConfiguration(eq(group), anyString(), anyString());
		assertEquals(Set.of(Trial.OLAF, Trial.PEER), TheFremennikTrials.planningEvidence(client, config, 3).votes);
		verify(config).setRSProfileConfiguration(group, "fremmytrialscompletedolaf", "true");
		verify(config).setRSProfileConfiguration(group, "fremmytrialspeerfinished", "true");
		verify(config).unsetRSProfileConfiguration(group, "fremmytrialsfinishedmanni");
	}

	@Test
	void fremennikLyreUsesDropsOrResumesCraftingWithTheItemsAndCurrentBoost()
	{
		statuses.put(THE_FREMENNIK_TRIALS, 0);
		when(client.getVarpValue(VarPlayerID.VIKING)).thenReturn(1);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(39);
		var evidence = new PlanningEvidence(Set.of(), Set.of(PlanningEvidence.OLAF_STARTED));
		var pack = new TripSupplies.Snapshot(List.of(stack(ItemID.VIKING_UNSTRUNG_LYRE), stack(ItemID.VIKING_GOLDEN_WOOL),
			stack(ItemID.RAW_MANTARAY)), List.of(), Optional.empty(), true);
		var below = new RegionalRoute(client, pack, FR_START.destination, true, Evidence.UNKNOWN, false, PlanningProgress.UNKNOWN, evidence);
		assertTrue(below.extend(empty(), Set.of()).chains.contains(List.of(FR_LYRE_DROP, FR_ENCHANT, FR_PERFORM)));
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(40);
		var boosted = new RegionalRoute(client, pack, FR_START.destination, true, Evidence.UNKNOWN, false, PlanningProgress.UNKNOWN, evidence);
		assertTrue(boosted.extend(empty(), Set.of()).chains.contains(List.of(FR_STRING, FR_ENCHANT, FR_PERFORM)));
		var offering = TripSupplies.regionalPack(pack, FR_ENCHANT, boosted);
		assertTrue(offering.entries.stream().anyMatch(e -> e.getItemId() == ItemID.RAW_MANTARAY && e.getAction() == TripSupplies.Action.KEEP));
		assertFalse(offering.entries.stream().anyMatch(e -> e.getItemId() == ItemID.RAW_SHARK));
	}

	@Test
	void fremennikTrialsResumeMannisPreparedObjectAndSigmundsBallad()
	{
		statuses.put(THE_FREMENNIK_TRIALS, 0);
		when(client.getVarpValue(VarPlayerID.VIKING)).thenReturn(1);
		var evidence = new PlanningEvidence(Set.of(), Set.of(PlanningEvidence.MANNI_STARTED));
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.VIKING_FIRECRACKER_LIT), stack(ItemID.VIKING_LOW_ALCAHOL_BEERKEG)),
			List.of(), Optional.of(List.of(stack(ItemID.VIKING_SONG))), true);
		var model = new RegionalRoute(client, supplies, FR_PIPE.destination, true, Evidence.UNKNOWN, false, PlanningProgress.UNKNOWN, evidence);
		var open = model.extend(empty(), Set.of());
		assertTrue(open.chains.contains(List.of(FR_PIPE, FR_DRINK)));
		assertTrue(open.chains.contains(List.of(FR_BALLAD, FR_FLOWER)));
		assertFalse(TripSupplies.regionalPack(supplies, FR_PIPE, model).entries.stream().anyMatch(e -> e.getItemId() == ItemID.TINDERBOX));
		assertTrue(TripSupplies.regionalPack(supplies, FR_BALLAD, model).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.VIKING_SONG && e.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void ultimateIronmanKeepsPeerIndependentAndResumesInsideWithoutEmptyingPuzzleItems()
	{
		statuses.put(THE_FREMENNIK_TRIALS, 0);
		when(client.getVarpValue(VarPlayerID.VIKING)).thenReturn(1);
		when(client.getAccountType()).thenReturn(AccountType.ULTIMATE_IRONMAN);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.VIKING_RED_HERRING)), List.of(), Optional.empty(), true, false);
		var outside = new RegionalRoute(client, supplies, FR_PEER.destination);
		assertFalse(outside.extend(empty(), Set.of()).requires.containsKey(FR_PEER));
		assertTrue(TripSupplies.regionalPack(supplies, FR_PEER, outside).instructions.stream()
			.anyMatch(instruction -> instruction.contains("Ultimate Ironman")));
		var inside = new RegionalRoute(client, supplies, new WorldPoint(2635, 3663, 2));
		assertEquals(FR_PEER, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
		assertEquals(0, TripSupplies.regionalPack(supplies, FR_PEER, inside).leaveFree);
	}

	@Test
	void fremennikFairyRingsUseTheVerifiedLandingsOnlyWithNetworkAccess()
	{
		var wizardsTower = new WorldPoint(3108, 3149, 0);
		var slayerCave = new WorldPoint(2780, 3613, 0);
		var sinclairMansion = new WorldPoint(2705, 3576, 0);
		assertNull(FairyTravel.best(wizardsTower, slayerCave, FairyTravel.Access.NONE));
		var enabled = new FairyTravel.Access(true, true, false, false);
		var cave = FairyTravel.best(wizardsTower, slayerCave, enabled);
		assertEquals(slayerCave, cave.arrival);
		assertTrue(cave.instruction.contains("AJR"));
		var mansion = FairyTravel.best(wizardsTower, sinclairMansion, enabled);
		assertEquals(sinclairMansion, mansion.arrival);
		assertTrue(mansion.instruction.contains("CJR"));
	}

	@Test
	void lunarDiplomacyCanUseTheFremennikCraftingRewardButNeedsTheBaseLevelToStart()
	{
		statuses.put(LUNAR_DIPLOMACY, 1);
		statuses.put(THE_FREMENNIK_TRIALS, 0);
		when(client.getVarpValue(VarPlayerID.VIKING)).thenReturn(8);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(65);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(63);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(61) - 2000);
		var lunar = new RegionalRoute(client, null, LD_START.destination);
		assertEquals(Set.of(FR_FINISH), lunar.extend(empty(), Set.of()).requires.get(LD_START));
		assertTrue(lunar.extend(empty(), Set.of(FR_FINISH)).blocked.get(LD_START).contains("base Crafting 61"));

		statuses.put(THE_FREMENNIK_TRIALS, 2);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(61);
		assertTrue(new RegionalRoute(client, null, LD_START.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == LD_START && chain.contains(LD_FINISH)));
	}

	@Test
	void lunarShipResumesUnwipedSymbolsAndRefuelsTheQuestLanternWhenNeeded()
	{
		statuses.put(LUNAR_DIPLOMACY, 0);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(114);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_SYMBOLPRES2)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_SYMBOLPRES3)).thenReturn(2);
		var lit = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE),
			stack(ItemID.BULLSEYE_LANTERN_LIT_LUNAR_QUEST)), List.of(), Optional.empty(), true);
		var ship = new RegionalRoute(client, lit, LD_CHART.destination);
		var sequence = ship.extend(empty(), Set.of()).chains.get(0);
		assertEquals(List.of(LD_CHART, LD_CHEST, LD_PILLAR, LD_SAIL), sequence.subList(0, 4));
		assertEquals(LD_CHART, ship.interiorStop(ship.extend(empty(), Set.of()).chains));

		var emptyLamp = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE),
			stack(ItemID.BULLSEYE_LANTERN_EMPTY_LUNAR_QUEST), stack(ItemID.SWAMP_TAR)),
			List.of(), Optional.of(List.of(stack(ItemID.BULLSEYE_LANTERN_UNLIT))), true);
		var oil = new RegionalRoute(client, emptyLamp, LD_OIL.destination);
		assertEquals(LD_OIL, oil.extend(empty(), Set.of()).chains.get(0).get(0));
		var supplies = TripSupplies.regionalPack(emptyLamp, LD_OIL, oil);
		assertFalse(supplies.entries.stream().anyMatch(item -> item.getItemId() == ItemID.BULLSEYE_LANTERN_LENS_LUNAR_QUEST));
		assertTrue(supplies.entries.stream().anyMatch(item -> item.getItemId() == ItemID.BULLSEYE_LANTERN_EMPTY_LUNAR_QUEST));
	}

	@Test
	void lunarPotionResumesFromTheMostAdvancedVialAndAStoredGroundTooth()
	{
		statuses.put(LUNAR_DIPLOMACY, 0);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(140);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_EMPTY),
			stack(ItemID.LUNAR_SEAL_OF_PASSAGE)), List.of(), Optional.of(List.of(stack(ItemID.LUNAR_MOONCLAN_LIMINAL_GUAMMARR),
			stack(ItemID.LUNAR_GROUNDTOOTH))), true);
		var lunar = new RegionalRoute(client, supplies, LD_POTION.destination);
		assertEquals(LD_POTION, lunar.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(supplies, LD_POTION, lunar);
		assertEquals(2, pack.entries.stream().filter(e -> e.getAction() == TripSupplies.Action.WITHDRAW).count());
		assertFalse(pack.entries.stream().anyMatch(e -> Set.of(ItemID.GUAM_LEAF, ItemID.MARENTILL,
			ItemID.PESTLE_AND_MORTAR, ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_EMPTY).contains(e.getItemId())));
	}

	@Test
	void lunarStaffUsesOnlyTheRemainingAltarsAndTheCurrentAccessItem()
	{
		statuses.put(LUNAR_DIPLOMACY, 0);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(145);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.DRAMEN_STAFF_FIRE), stack(ItemID.LUNAR_SEAL_OF_PASSAGE)),
			List.of(stack(ItemID.TIARA_ELEMENTAL)), Optional.empty(), true);
		var lunar = new RegionalRoute(client, supplies, LD_WATER.destination);
		assertEquals(List.of(LD_WATER, LD_EARTH, LD_STAFF_REPORT), lunar.extend(empty(), Set.of()).chains.get(0).subList(0, 3));
		var pack = TripSupplies.regionalPack(supplies, LD_WATER, lunar);
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.WATER_TALISMAN || e.getItemId() == ItemID.DRAMEN_STAFF));
		var altar = new RegionalRoute(client, supplies, new WorldPoint(2716, 4836, 0));
		assertEquals(LD_WATER, altar.interiorStop(altar.extend(empty(), Set.of()).chains));
		statuses.put(ENTER_THE_ABYSS, 2);
		var noKey = new TripSupplies.Snapshot(List.of(stack(ItemID.DRAMEN_STAFF_FIRE)), List.of(),
			Optional.of(List.of(stack(ItemID.BRONZE_PICKAXE))), true);
		var abyss = new RegionalRoute(client, noKey, LD_WATER.destination);
		assertTrue(abyss.lunarViaAbyss(LD_WATER));
		var abyssPack = TripSupplies.regionalPack(noKey, LD_WATER, abyss);
		assertTrue(abyssPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRONZE_PICKAXE
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(abyssPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WATER_TALISMAN));
		assertFalse(new RegionalRoute(client, supplies, LD_WATER.destination).lunarViaAbyss(LD_WATER));
	}

	@Test
	void lunarOutfitTracksGloveAndBootHandInsSeparatelyAndTansOnlyOutstandingHides()
	{
		statuses.put(LUNAR_DIPLOMACY, 0);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(155);
		when(client.getVarbitValue(VarbitID.LUNAR_PT2_ONEIRO_GIVEN_GLOVES)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE), stack(ItemID.LUNAR_TORSO),
			stack(ItemID.SUQKA_HIDE_UNTANNED), new TripSupplies.Stack(ItemID.COINS, 100, false)),
			List.of(), Optional.of(List.of(stack(ItemID.SUQKA_HIDE), stack(ItemID.COSTUMENEEDLE))), true);
		var lunar = new RegionalRoute(client, supplies, LD_CLOTHES.destination);
		assertEquals(2, lunar.lunar.garmentsNeeded);
		assertEquals(1, lunar.lunar.tanningNeeded);
		assertEquals(0, lunar.lunar.hidesNeeded);
		var sewing = TripSupplies.regionalPack(supplies, LD_CLOTHES, lunar);
		assertTrue(sewing.entries.stream().anyMatch(e -> e.getItemId() == ItemID.COINS && e.getQuantity() == 100));
		assertFalse(sewing.entries.stream().anyMatch(e -> e.getItemId() == ItemID.THREAD));
		var handIn = TripSupplies.regionalPack(supplies, LD_OUTFIT, lunar);
		assertTrue(handIn.entries.stream().anyMatch(e -> e.getItemId() == ItemID.LUNAR_BOOTS));
		assertFalse(handIn.entries.stream().anyMatch(e -> e.getItemId() == ItemID.LUNAR_GLOVES));
	}

	@Test
	void lunarDiplomacyRecoversTheSealOrReturnsToTheDreamWithoutRepeatingTheOutfit()
	{
		statuses.put(LUNAR_DIPLOMACY, 0);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(170);
		var empty = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		assertEquals(LD_SEAL, new RegionalRoute(client, empty, LD_DREAM.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		var withSeal = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE)), Optional.empty(), false);
		var outside = new RegionalRoute(client, withSeal, LD_DREAM.destination);
		assertEquals(List.of(LD_DREAM, LD_CHALLENGES, LD_ME, LD_FINISH), outside.extend(empty(), Set.of()).chains.get(0));
		var inside = new RegionalRoute(client, empty, LD_CHALLENGES.destination);
		assertEquals(List.of(LD_CHALLENGES, LD_ME, LD_FINISH), inside.extend(empty(), Set.of()).chains.get(0));
		assertEquals(LD_CHALLENGES, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void lunarSailingsRequireTheObservedSegmentAndReturnViaTheCove()
	{
		assertNull(LunarTravel.crossing(LunarTravel.RELLEKKA, LunarTravel.COVE, 10));
		assertEquals(LunarTravel.COVE, LunarTravel.crossing(LunarTravel.RELLEKKA, LunarTravel.COVE, 20).arrival);
		assertNull(LunarTravel.crossing(LunarTravel.COVE, LunarTravel.DOCK, 120));
		assertEquals(LunarTravel.DOCK, LunarTravel.crossing(LunarTravel.COVE, LunarTravel.DOCK, 125).arrival);
		assertEquals(LunarTravel.CAPTAIN, LunarTravel.crossing(LunarTravel.DOCK, LunarTravel.RELLEKKA, 125).arrival);
		var passage = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false, false, false,
			FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, false, 125);
		assertEquals(LunarTravel.COVE, CheckpointPlanner.travelLeg(LunarTravel.RELLEKKA, LunarTravel.DOCK, passage).arrival);
	}

	@Test
	void dreamMentorUsesTheLiveCombatGateAndCanProjectLunarMagicXp()
	{
		statuses.put(DREAM_MENTOR, 1);
		statuses.put(LUNAR_DIPLOMACY, 0);
		when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(180);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(97);
		when(client.getSkillExperience(Skill.MAGIC)).thenReturn(Experience.getXpForLevel(98) - 4000);
		var model = new RegionalRoute(client, null, DM_START.destination);
		assertEquals(84, model.dream.combat(Map.of()));
		assertEquals(Set.of(LD_FINISH), model.extend(empty(), Set.of()).requires.get(DM_START));
		assertTrue(model.extend(empty(), Set.of(LD_FINISH)).blocked.get(DM_START).contains("84 observed"));
		statuses.put(LUNAR_DIPLOMACY, 2);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(98);
		var live = new RegionalRoute(client, null, DM_START.destination).extend(empty(), Set.of());
		assertTrue(live.chains.stream().anyMatch(chain -> chain.contains(DM_START)));
	}

	@Test
	void dreamMentorPacksExactSackContentsForTheFirstVisitAndResumesPartialFeeding()
	{
		statuses.put(DREAM_MENTOR, 0);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.SACK_POTATO_5), stack(ItemID.SACK_ONION_5),
			stack(ItemID.SACK_CABBAGE_4), stack(ItemID.LUNAR_SEAL_OF_PASSAGE)), List.of(), Optional.empty(), true);
		var first = new RegionalRoute(client, supplies, DM_START.destination);
		assertEquals(14, first.dream.foodBeforeEquipment());
		var packed = TripSupplies.regionalPack(supplies, DM_START, first);
		assertEquals(3, packed.entries.stream().filter(entry -> entry.getName().startsWith("sack of")).count());
		assertFalse(packed.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN));
		assertEquals(1, packed.leaveFree);

		when(client.getVarbitValue(VarbitID.DREAM_PROG)).thenReturn(14);
		when(client.getVarbitValue(VarbitID.DREAM_HEALTH)).thenReturn(65);
		var close = new RegionalRoute(client, supplies, DM_FEED70.destination);
		assertEquals(1, close.dream.foodBeforeEquipment());
		assertEquals(DM_FEED70, close.interiorStop(close.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.DREAM_HEALTH)).thenReturn(70);
		var raised = new RegionalRoute(client, supplies, DM_TALK70.destination);
		assertEquals(DM_TALK70, raised.interiorStop(raised.extend(empty(), Set.of()).chains));
	}

	@Test
	void dreamMentorUsesVerifiedChestContentsAndDoesNotRepeatDeliveredArmament()
	{
		statuses.put(DREAM_MENTOR, 0);
		when(client.getVarbitValue(VarbitID.DREAM_PROG)).thenReturn(16);
		when(client.getVarbitValue(VarbitID.DREAM_HEALTH)).thenReturn(70);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM1)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM2)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM3)).thenReturn(27);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM4)).thenReturn(30);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM5)).thenReturn(19);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE)), List.of(),
			Optional.of(List.of(stack(ItemID.DREAM_CHEST))), true);
		var ready = new RegionalRoute(client, supplies, DM_GIVE.destination);
		assertEquals(DM_GIVE, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(supplies, DM_GIVE, ready).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.DREAM_CHEST && entry.getAction() == TripSupplies.Action.WITHDRAW));

		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(90);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM1)).thenReturn(17);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM3)).thenReturn(28);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM4)).thenReturn(29);
		when(client.getVarbitValue(VarbitID.DREAM_ARMA_ITEM5)).thenReturn(20);
		var magic = new RegionalRoute(client, supplies, DM_GIVE.destination);
		assertEquals(DM_GIVE, magic.interiorStop(magic.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(VarbitID.DREAM_ARMAMENT)).thenReturn(100);
		when(client.getVarbitValue(VarbitID.DREAM_HEALTH)).thenReturn(85);
		var given = new RegionalRoute(client, supplies, DM_FEED100.destination);
		assertEquals(3, given.dream.foodAfterEquipment());
		assertEquals(DM_FEED100, given.interiorStop(given.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.DREAM_HEALTH)).thenReturn(100);
		var nourished = new RegionalRoute(client, supplies, DM_RECOVER.destination);
		assertEquals(DM_RECOVER, nourished.interiorStop(nourished.extend(empty(), Set.of()).chains));
	}

	@Test
	void dreamMentorCanGatherGoutweedBeforeReturningToTheIslandAndBlocksIfSkipped()
	{
		statuses.put(DREAM_MENTOR, 0);
		when(client.getVarbitValue(VarbitID.DREAM_PROG)).thenReturn(24);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE), stack(ItemID.DREAM_VIAL_WATER)),
			List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, DM_GOUTWEED.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(Set.of(DM_GOUTWEED), plan.requires.get(DM_POTION));
		assertTrue(plan.chains.contains(List.of(DM_GOUTWEED)));
		assertTrue(model.extend(empty(), Set.of(DM_GOUTWEED)).blocked.get(DM_FINISH).contains("Restore"));
	}

	@Test
	void dreamMentorPotionUsesOnlyTheOutstandingIngredients()
	{
		statuses.put(DREAM_MENTOR, 0);
		when(client.getVarbitValue(VarbitID.DREAM_PROG)).thenReturn(24);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE), stack(ItemID.DREAM_VIAL_WEED),
			stack(ItemID.DREAM_ASTRAL_SHARDS)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, DM_ENTER.destination);
		assertEquals(DM_POTION, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(bag, DM_POTION, model);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.PESTLE_AND_MORTAR));
		assertFalse(pack.entries.stream().anyMatch(entry -> Set.of(ItemID.EADGAR_GOUTWEED_HERB, ItemID.ASTRALRUNE,
			ItemID.HAMMER, ItemID.DREAM_VIAL_WATER).contains(entry.getItemId())));
	}

	@Test
	void dreamMentorRetryUsesTheOpenedEncounterAndKeepsHardcoreGuidance()
	{
		statuses.put(DREAM_MENTOR, 0);
		when(client.getVarbitValue(VarbitID.DREAM_PROG)).thenReturn(24);
		when(client.getVarbitValue(VarbitID.DREAM_CUTSCENE_SEEN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.LUNAR_BRAZIER_LIT)).thenReturn(1);
		when(client.getAccountType()).thenReturn(AccountType.HARDCORE_IRONMAN);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE)), List.of(), Optional.empty(), true);
		var outside = new RegionalRoute(client, supplies, DM_ENTER.destination);
		assertEquals(List.of(DM_ENTER, DM_FIGHT, DM_FINISH), outside.extend(empty(), Set.of()).chains.get(0));
		var preparation = TripSupplies.regionalPack(supplies, DM_ENTER, outside);
		assertTrue(preparation.instructions.stream().anyMatch(line -> line.contains("Hardcore status")));
		assertFalse(preparation.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.DREAM_VIAL_FULL
			|| entry.getItemId() == ItemID.TINDERBOX));
		var inside = new RegionalRoute(client, supplies, DM_FIGHT.destination);
		assertEquals(DM_FIGHT, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void dreamMentorOffersTheBankedLampOrItsReplacementUntilUsed()
	{
		when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(0);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE)), List.of(),
			Optional.of(List.of(stack(ItemID.DREAM_LANTERN))), true);
		var banked = new RegionalRoute(client, supplies, DM_FINISH.destination);
		assertTrue(banked.extend(empty(), Set.of()).chains.contains(List.of(DM_LAMP)));
		assertTrue(TripSupplies.regionalPack(supplies, DM_LAMP, banked).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.DREAM_LANTERN && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var missing = new TripSupplies.Snapshot(List.of(stack(ItemID.LUNAR_SEAL_OF_PASSAGE)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, missing, DM_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(DM_RECLAIM)));
		when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
		assertTrue(new RegionalRoute(client, missing, DM_FINISH.destination).extend(empty(), Set.of()).chains.isEmpty());
	}

	@Test
	void dragonSlayerTwoRequiresBaseLevelsAndCanUseProjectedDreamMentorPoints()
	{
		statuses.put(DRAGON_SLAYER_II, 1);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(74);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(75);
		when(client.getRealSkillLevel(Skill.SMITHING)).thenReturn(70);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(68);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(62);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(198);
		var blocked = new RegionalRoute(client, null, D2_START.destination).extend(empty(), Set.of()).blocked.get(D2_START);
		assertTrue(blocked.contains("base Magic 75"));
		assertTrue(blocked.contains("200 quest points"));

		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(75);
		statuses.put(DREAM_MENTOR, 0);
		when(client.getVarbitValue(VarbitID.DREAM_PROG)).thenReturn(26);
		var forecast = new RegionalRoute(client, null, D2_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(DM_FINISH), forecast.requires.get(D2_START));
		assertEquals(5, RegionalRoute.questPointsAt(D2_FINISH));
	}

	@Test
	void dragonSlayerTwoResumesTheMapAndHandsInAPartialBatchWhenFull()
	{
		statuses.put(DRAGON_SLAYER_II, 0);
		when(client.getVarbitValue(VarbitID.DS2)).thenReturn(40);
		for (int flag : List.of(VarbitID.FOSSIL_MAP_PIECE_E5, VarbitID.FOSSIL_MAP_PIECE_F2,
			VarbitID.FOSSIL_MAP_PIECE_F4, VarbitID.FOSSIL_MAP_PIECE_F5))
		{
			when(client.getVarbitValue(flag)).thenReturn(1);
		}
		var inventory = new java.util.ArrayList<TripSupplies.Stack>();
		inventory.add(stack(ItemID.FOSSIL_MAP_PIECE_A1));
		for (int i = 1; i < 28; i++) inventory.add(stack(ItemID.BRONZE_AXE));
		var bank = List.of(stack(ItemID.FOSSIL_MAP_PIECE_A3), stack(ItemID.FOSSIL_MAP_PIECE_A4));
		var supplies = new TripSupplies.Snapshot(inventory, List.of(), Optional.of(bank), true);
		var model = new RegionalRoute(client, supplies, D2_CHEST_ONE.destination);
		assertEquals(1, model.dragonTwo.mapMissing(D2_MUSHTREE));
		assertEquals(List.of(List.of(D2_MAP_HAND)), model.extend(empty(), Set.of()).chains);
		var partialPack = TripSupplies.regionalPack(supplies, D2_MAP_HAND, model);
		assertEquals(0, partialPack.deposit);
		assertTrue(partialPack.withdrawals.isEmpty());
		assertEquals(List.of(ItemID.FOSSIL_MAP_PIECE_A1), partialPack.entries.stream()
			.filter(entry -> entry.getName().equals("Fossil Island map piece")).map(TripSupplies.Entry::getItemId)
			.collect(java.util.stream.Collectors.toList()));

		var afterBatch = new TripSupplies.Snapshot(inventory.subList(1, inventory.size()), List.of(), Optional.of(bank), true);
		var bankedModel = new RegionalRoute(client, afterBatch, D2_CHEST_ONE.destination);
		var recovery = TripSupplies.regionalPack(afterBatch, D2_MAP_HAND, bankedModel);
		assertEquals(1, recovery.withdrawals.size());
		assertEquals(0, recovery.deposit);
		assertTrue(recovery.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
			&& entry.getItemId() == ItemID.FOSSIL_MAP_PIECE_A3));

		when(client.getVarbitValue(VarbitID.FOSSIL_MAP_PIECE_A1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FOSSIL_MAP_PIECE_F6)).thenReturn(1);
		var resumed = new RegionalRoute(client, null, D2_CHEST_ONE.destination);
		assertEquals(4, resumed.dragonTwo.mapMissing(D2_CHEST_ONE));
		assertEquals(0, resumed.dragonTwo.mapMissing(D2_MUSHTREE));
		assertFalse(resumed.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.contains(D2_MUSHTREE)));
	}

	@Test
	void dragonSlayerTwoCanScheduleIndependentKeysAndNeedsThemBeforeTheForge()
	{
		statuses.put(DRAGON_SLAYER_II, 0);
		when(client.getVarbitValue(VarbitID.DS2)).thenReturn(125);
		when(client.getVarbitValue(VarbitID.DS2_ZEAH)).thenReturn(35);
		when(client.getVarbitValue(VarbitID.DS2_MORY)).thenReturn(35);
		when(client.getVarbitValue(VarbitID.DS2_FREM)).thenReturn(30);
		when(client.getVarbitValue(VarbitID.DS2_KARAM)).thenReturn(20);
		var model = new RegionalRoute(client, null, D2_TORFINN.destination);
		var forecast = model.extend(empty(), Set.of());
		assertTrue(forecast.chains.contains(List.of(D2_AVA, D2_SWAMP)));
		assertTrue(forecast.chains.contains(List.of(D2_UNGAEL_KEY)));
		assertEquals(Set.of(D2_SWAMP, D2_UNGAEL_KEY), forecast.requires.get(D2_OTTO));
		var skipped = model.extend(empty(), Set.of(D2_AVA));
		assertTrue(skipped.blocked.get(D2_FINISH).contains("Restore"));
		statuses.put(QuestHelperQuest.NATURE_SPIRIT, 1);
		var closedSwamp = new RegionalRoute(client, null, D2_TORFINN.destination);
		assertEquals(Set.of(NATURE_START), closedSwamp.extend(empty(), Set.of()).requires.get(D2_SWAMP));
		assertTrue(closedSwamp.extend(empty(), Set.of(NATURE_START)).blocked.get(D2_SWAMP).contains("Mort Myre gate"));
		statuses.put(QuestHelperQuest.NATURE_SPIRIT, 2);

		when(client.getVarbitValue(VarbitID.DS2)).thenReturn(130);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(34);
		assertTrue(new RegionalRoute(client, null, D2_OTTO.destination).extend(empty(), Set.of())
			.blocked.get(D2_FINISH).contains("Firemaking 35"));
		when(client.getVarbitValue(VarbitID.BRUT_CRAFT_SHIP)).thenReturn(1);
		assertEquals(D2_FORGE_LIGHT, new RegionalRoute(client, null, D2_FORGE_LIGHT.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void dragonSlayerTwoSuppliesBudgetMatchingNailsAndOnlyUnlitDragonHeads()
	{
		statuses.put(DRAGON_SLAYER_II, 0);
		when(client.getVarbitValue(VarbitID.DS2)).thenReturn(60);
		var boatStock = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.NAILS_IRON, 6, false), new TripSupplies.Stack(ItemID.NAILS, 14, false))), true);
		var boat = TripSupplies.regionalPack(boatStock, D2_ROWBOAT, new RegionalRoute(client, boatStock, D2_ROWBOAT.destination));
		assertTrue(boat.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NAILS
			&& entry.getQuantity() == 14 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(boat.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NAILS_IRON));
		assertEquals(11, boat.leaveFree);
		for (boolean ironman : List.of(false, true))
		{
			var partial = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(
				new TripSupplies.Stack(ItemID.PLANK_OAK, 3, false), new TripSupplies.Stack(ItemID.SWAMPPASTE, 4, false))), ironman);
			var pack = TripSupplies.regionalPack(partial, D2_ROWBOAT, new RegionalRoute(client, partial, D2_ROWBOAT.destination));
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.PLANK_OAK
				&& entry.getQuantity() == 3 && entry.getAction() == TripSupplies.Action.WITHDRAW));
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.PLANK_OAK
				&& entry.getQuantity() == 5 && entry.getAction() == (ironman ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)
				&& entry.getDetail().isEmpty()));
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SWAMPPASTE
				&& entry.getQuantity() == 6 && entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));
		}

		when(client.getVarbitValue(VarbitID.DS2)).thenReturn(130);
		when(client.getVarbitValue(VarbitID.DS2_DRAGON_HEAD_WEST)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DS2_DRAGON_HEAD_NORTH)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(2);
		var emptyBag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var forge = TripSupplies.regionalPack(emptyBag, D2_FORGE_LIGHT,
			new RegionalRoute(client, emptyBag, D2_FORGE_LIGHT.destination));
		for (var rune : Map.of(ItemID.FIRERUNE, 7, ItemID.AIRRUNE, 5, ItemID.BLOODRUNE, 1).entrySet())
		{
			assertTrue(forge.entries.stream().anyMatch(entry -> entry.getItemId() == rune.getKey()
				&& entry.getQuantity() == rune.getValue()));
		}
		assertTrue(forge.instructions.stream().anyMatch(line -> line.contains("Switch to the standard spellbook")));
		var vorkath = TripSupplies.regionalPack(emptyBag, D2_VORKATH,
			new RegionalRoute(client, emptyBag, D2_VORKATH.destination));
		assertTrue(vorkath.instructions.stream().anyMatch(line -> line.contains("Switch to the standard spellbook")));
	}

	@Test
	void dragonSlayerTwoPacksOnlyTheMissingLocatorOrbMaterials()
	{
		statuses.put(DRAGON_SLAYER_II, 0);
		when(client.getVarbitValue(VarbitID.DS2)).thenReturn(125);
		when(client.getVarbitValue(VarbitID.DS2_MORY)).thenReturn(35);
		for (boolean ironman : List.of(false, true))
		{
			var items = new TripSupplies.Snapshot(List.of(stack(ItemID.GLASSBLOWINGPIPE)), List.of(),
				Optional.of(List.of(stack(ItemID.MOLTEN_GLASS))), ironman);
			var pack = TripSupplies.regionalPack(items, D2_AVA, new RegionalRoute(client, items, D2_AVA.destination));
			var missing = ironman ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY;
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MOLTEN_GLASS
				&& entry.getQuantity() == 1 && entry.getAction() == TripSupplies.Action.WITHDRAW));
			for (int item : List.of(ItemID.MOLTEN_GLASS, ItemID.DRAGONSTONE))
			{
				assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == item
					&& entry.getQuantity() == 1 && entry.getAction() == missing && entry.getDetail().isEmpty()));
			}
		}
	}

	@Test
	void dragonSlayerTwoResumesTheCouncilFromObservedRecruitment()
	{
		statuses.put(DRAGON_SLAYER_II, 0);
		when(client.getVarbitValue(VarbitID.DS2)).thenReturn(160);
		when(client.getVarbitValue(VarbitID.DS2_BRUNDT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DS2_AMIK)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.ANTIDRAGONBREATHSHIELD)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, supplies, D2_RECRUIT_ARDY.destination);
		assertEquals(D2_RECRUIT_ARDY, model.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(supplies, D2_FLEET, model).leaveFree >= 4);
	}

	@Test
	void fenkenstrainCanStartEarlyAndNeedsOnlyTheAmuletCheckpointFromRestlessGhost()
	{
		statuses.put(CREATURE_OF_FENKENSTRAIN, 1);
		statuses.put(THE_RESTLESS_GHOST, 1);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(19);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(20) - 100);
		var plan = new RegionalRoute(client, null, FEN_BRAIN.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == FEN_BRAIN
			&& chain.contains(FEN_START) && chain.contains(FEN_SEW)));
		var brain = new TripSupplies.Snapshot(List.of(stack(ItemID.FENK_BRAIN)), List.of(), Optional.empty(), true);
		var brainReady = new RegionalRoute(client, brain, FEN_BRAIN.destination).extend(empty(), Set.of());
		assertTrue(brainReady.chains.stream().anyMatch(chain -> chain.get(0) == FEN_START && chain.contains(FEN_SEW)));
		assertFalse(brainReady.chains.stream().anyMatch(chain -> chain.contains(FEN_BRAIN)));
		assertEquals(Set.of(REST_AMULET), plan.requires.get(FEN_GARDENER));
		assertTrue(plan.blocked.get(FEN_SHED).contains("Crafting 20"));
		assertTrue(plan.blocked.containsKey(FEN_FINISH));
	}

	@Test
	void ragAndBoneManUsesTheMemorialUnlockBeforeFenkenstrainIsComplete()
	{
		statuses.put(CREATURE_OF_FENKENSTRAIN, 0);
		statuses.put(RAG_AND_BONE_MAN_II, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CREATURE_OF_FENKENSTRAIN.getId())).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.FENK_STAR_AMULET)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, bag, FEN_MEMORIAL.destination);
		var projected = route.extend(empty(), Set.of());
		assertEquals(Set.of(FEN_MEMORIAL), projected.requires.get(RAG2_EXPERIMENT));
		assertTrue(projected.chains.stream().anyMatch(chain -> chain.get(0) == FEN_MEMORIAL));
		assertTrue(TripSupplies.regionalPack(bag, FEN_MEMORIAL, route).entries.stream().anyMatch(entry ->
			entry.getAction() == TripSupplies.Action.KEEP && entry.getItemId() == ItemID.FENK_STAR_AMULET));

		when(client.getVarbitValue(VarbitID.FENK_COFFIN)).thenReturn(1);
		var opened = new RegionalRoute(client, null, FEN_MEMORIAL.destination).extend(empty(), Set.of());
		assertFalse(opened.requires.containsKey(RAG2_EXPERIMENT));
		assertTrue(opened.chains.stream().anyMatch(chain -> chain.contains(RAG2_EXPERIMENT)));
		assertFalse(opened.chains.stream().anyMatch(chain -> chain.contains(FEN_MEMORIAL)));
	}

	@Test
	void fenkenstrainCanRecoverTheLostAmuletOrCheckForItInTheBank()
	{
		statuses.put(CREATURE_OF_FENKENSTRAIN, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CREATURE_OF_FENKENSTRAIN.getId())).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FENK_COFFIN)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, bag, FEN_GARDENER.destination);
		var recovery = route.extend(empty(), Set.of());
		assertTrue(recovery.chains.contains(List.of(REST_AMULET)));
		assertEquals(Set.of(REST_AMULET), recovery.requires.get(FEN_GARDENER));
		assertTrue(TripSupplies.regionalPack(bag, REST_AMULET, route).instructions.stream()
			.anyMatch(line -> line.contains("Check your bank")));
		var skipped = route.extend(empty(), Set.of(REST_AMULET));
		assertFalse(skipped.chains.contains(List.of(REST_AMULET)));
		assertTrue(skipped.blocked.get(FEN_GARDENER).contains("Ghostspeak amulet"));

		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.AMULET_OF_GHOSTSPEAK))), true);
		var atBank = new RegionalRoute(client, banked, FEN_GARDENER.destination);
		assertFalse(atBank.extend(empty(), Set.of()).chains.contains(List.of(REST_AMULET)));
		assertTrue(TripSupplies.regionalPack(banked, FEN_GARDENER, atBank).entries.stream().anyMatch(entry ->
			entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getItemId() == ItemID.AMULET_OF_GHOSTSPEAK));
	}

	@Test
	void fenkenstrainTracksPartialSewingAndBrushConstruction()
	{
		statuses.put(CREATURE_OF_FENKENSTRAIN, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CREATURE_OF_FENKENSTRAIN.getId())).thenReturn(2);
		when(client.getVarbitValue(VarbitID.FENK_NEEDLE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FENK_THREADS_GIVEN)).thenReturn(3);
		var emptyBag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var stageTwo = new RegionalRoute(client, emptyBag, FEN_SEW.destination);
		var sewing = TripSupplies.regionalPack(emptyBag, FEN_SEW, stageTwo);
		assertTrue(sewing.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.THREAD && entry.getQuantity() == 2));
		assertFalse(sewing.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NEEDLE));
		assertEquals(1, sewing.leaveFree);

		when(client.getVarpValue(QuestVarPlayer.QUEST_CREATURE_OF_FENKENSTRAIN.getId())).thenReturn(3);
		when(client.getVarbitValue(VarbitID.FENK_UNLOCKED_SHED)).thenReturn(1);
		var brushBag = new TripSupplies.Snapshot(List.of(stack(ItemID.FENK_BRUSH2)), List.of(),
			Optional.of(List.of(stack(ItemID.BRONZECRAFTWIRE))), true);
		var forecourt = new RegionalRoute(client, brushBag, FEN_SHED.destination);
		assertEquals(FEN_SHED, forecourt.extend(empty(), Set.of()).chains.get(0).get(0));
		var brush = TripSupplies.regionalPack(brushBag, FEN_SHED, forecourt);
		assertTrue(brush.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRONZECRAFTWIRE
			&& entry.getQuantity() == 1 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(brush.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.AMULET_OF_GHOSTSPEAK));
	}

	@Test
	void fenkenstrainResumesAtTheFurnaceAndHonoursTheFinalThievingGate()
	{
		statuses.put(CREATURE_OF_FENKENSTRAIN, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CREATURE_OF_FENKENSTRAIN.getId())).thenReturn(3);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(24);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(24);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(25) - 100);
		var mould = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.FENK_LIGHTNING_MOULD), stack(ItemID.SILVER_BAR))), true);
		var model = new RegionalRoute(client, mould, FEN_CAST.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(FEN_CAST, plan.chains.get(0).get(0));
		assertTrue(plan.blocked.get(FEN_FINISH).contains("Thieving 25"));
		assertEquals(2, TripSupplies.regionalPack(mould, FEN_CAST, model).entries.stream()
			.filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW).count());
	}

	@Test
	void lostTribeHonoursBoostableStartGatesAndScheduledPrerequisites()
	{
		statuses.put(THE_LOST_TRIBE, 1);
		statuses.put(GOBLIN_DIPLOMACY, 1);
		statuses.put(RUNE_MYSTERIES, 0);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(16);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(Experience.getXpForLevel(17) - 1);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(17);
		var base = new HouseRoute.Plan(List.of(List.of(RETURN_NOTES)), Map.of(), Map.of());
		var ready = new RegionalRoute(client, null, TRIBE_START.destination).extend(base, Set.of());
		assertEquals(Set.of(GOBLIN_FINISH, RETURN_NOTES), ready.requires.get(TRIBE_START));

		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(16);
		var unboosted = new RegionalRoute(client, null, TRIBE_START.destination).extend(base, Set.of());
		assertTrue(unboosted.blocked.get(TRIBE_START).contains("Mining 17"));
		assertFalse(unboosted.chains.stream().anyMatch(chain -> chain.contains(TRIBE_FINISH)));
	}

	@Test
	void lostTribeResumesFromBankedEvidenceAndReissuesAMissingTreaty()
	{
		statuses.put(THE_LOST_TRIBE, 0);
		when(client.getVarbitValue(VarbitID.LOST_TRIBE_QUEST)).thenReturn(4);
		var brooch = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.LOST_TRIBE_BROOCH))), true);
		assertEquals(TRIBE_BROOCH_DUKE, new RegionalRoute(client, brooch, TRIBE_START.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));

		when(client.getVarbitValue(VarbitID.LOST_TRIBE_QUEST)).thenReturn(9);
		var key = new TripSupplies.Snapshot(List.of(stack(ItemID.LOST_TRIBE_CHEST_KEY)), List.of(), Optional.empty(), true);
		assertEquals(TRIBE_CHEST, new RegionalRoute(client, key, TRIBE_CHEST.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarbitValue(VarbitID.LOST_TRIBE_HAM)).thenReturn(1);
		assertEquals(TRIBE_HAM, new RegionalRoute(client, key, TRIBE_HAM.destination).extend(empty(), Set.of()).chains.get(0).get(0));
		when(client.getVarbitValue(VarbitID.LOST_TRIBE_QUEST)).thenReturn(10);
		assertEquals(List.of(TRIBE_TREATY, TRIBE_FINISH), new RegionalRoute(client, key, TRIBE_DUKE.destination)
			.extend(empty(), Set.of()).chains.get(0));
	}

	@Test
	void lostTribePacksTheLightSourceAndRelightingToolOnlyWhenNeeded()
	{
		statuses.put(THE_LOST_TRIBE, 0);
		when(client.getVarbitValue(VarbitID.LOST_TRIBE_QUEST)).thenReturn(7);
		var candle = new TripSupplies.Snapshot(List.of(stack(ItemID.LIT_CANDLE)), List.of(), Optional.empty(), true);
		var fragile = TripSupplies.regionalPack(candle, TRIBE_MISTAG, new RegionalRoute(client, candle, TRIBE_RUBBLE.destination));
		assertTrue(fragile.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TINDERBOX));
		assertFalse(fragile.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.UNLIT_CANDLE));
		var headband = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.SEERS_HEADBAND_EASY)), Optional.empty(), true);
		var equipped = TripSupplies.regionalPack(headband, TRIBE_MISTAG, new RegionalRoute(client, headband, TRIBE_RUBBLE.destination));
		assertTrue(equipped.entries.isEmpty());
	}

	@Test
	void dorgeshuunStartsAfterTheTreatyAndDefersStoreroomLevels()
	{
		statuses.put(DEATH_TO_THE_DORGESHUUN, 1);
		statuses.put(THE_LOST_TRIBE, 0);
		when(client.getVarbitValue(VarbitID.LOST_TRIBE_QUEST)).thenReturn(10);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(22);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(22);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(23) - 2010);
		var treaty = new TripSupplies.Snapshot(List.of(stack(ItemID.LOST_TRIBE_TREATY)), List.of(), Optional.empty(), true);
		var plan = new RegionalRoute(client, treaty, TRIBE_RUBBLE.destination).extend(empty(), Set.of());
		assertEquals(Set.of(TRIBE_FINISH), plan.requires.get(DORG_START));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.contains(DORG_HAM)));
		assertTrue(plan.blocked.get(DORG_STORE).contains("Thieving 23"));
		assertTrue(plan.blocked.containsKey(DORG_FINISH));
	}

	@Test
	void fightArenaRewardsUnlockTheQueenOfThievesBeforeTheDorgeshuunStoreroom()
	{
		statuses.put(FIGHT_ARENA, 1);
		statuses.put(THE_QUEEN_OF_THIEVES, 1);
		statuses.put(DEATH_TO_THE_DORGESHUUN, 1);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(16);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(16);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(2_750);
		var houses = new HouseRoute(client, net.runelite.api.QuestState.FINISHED, null);
		var region = new RegionalRoute(client, null, FA_START.destination);

		var plan = region.extend(houses.extend(List.of(), Set.of()), Set.of(), houses);
		assertEquals(Set.of(FA_FINISH), plan.requires.get(QUEEN_START));
		assertEquals(Set.of(FA_FINISH, QUEEN_HAND_IN), plan.requires.get(DORG_STORE));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.contains(DORG_FINISH)));
		assertFalse(plan.blocked.containsKey(QUEEN_START));
		assertTrue(plan.skillGaps.stream().noneMatch(gap -> gap.getCheckpoint() == DORG_STORE));

		var skipped = Set.of(FA_FINISH);
		plan = region.extend(houses.extend(List.of(), skipped), skipped, houses);
		assertTrue(plan.blocked.containsKey(QUEEN_START));
		assertTrue(plan.blocked.containsKey(DORG_STORE));
		assertEquals(Experience.getXpForLevel(23) - 2_750, plan.skillGaps.stream()
			.filter(gap -> gap.getCheckpoint() == DORG_STORE).findFirst().orElseThrow().getXpAfterRewards());
	}

	@Test
	void dorgeshuunCountsEachDisguisePieceAcrossEquipmentAndTheBank()
	{
		statuses.put(DEATH_TO_THE_DORGESHUUN, 0);
		when(client.getVarbitValue(VarbitID.DTTD_MAIN)).thenReturn(1);
		var bank = DorgeshuunProgress.DISGUISE.stream()
			.map(id -> new TripSupplies.Stack(id, id == ItemID.HAM_BOOTS || id == ItemID.HAM_HOOD ? 1 : 2, false))
			.collect(java.util.stream.Collectors.toList());
		var outfit = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.HAM_HOOD)), Optional.of(bank), true);
		var model = new RegionalRoute(client, outfit, DORG_ROBES.destination);
		assertEquals(DORG_ROBES, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(outfit, DORG_ROBES, model);
		var missing = pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN)
			.collect(java.util.stream.Collectors.toList());
		assertEquals(1, missing.size());
		assertEquals(ItemID.HAM_BOOTS, missing.get(0).getItemId());
		assertEquals(1, missing.get(0).getQuantity());
		assertTrue(pack.instructions.stream().anyMatch(line -> line.contains("Unequip")));

		bank.add(stack(ItemID.HAM_BOOTS));
		var complete = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.HAM_HOOD)), Optional.of(bank), true);
		assertEquals(DORG_ZANIK, new RegionalRoute(client, complete, DORG_ZANIK.destination).extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void dorgeshuunResumesTourAndRecoversTheFollowerAfterTeleporting()
	{
		statuses.put(DEATH_TO_THE_DORGESHUUN, 0);
		when(client.getVarbitValue(VarbitID.DTTD_MAIN)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.DTTD_TOUR_DUKE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DTTD_TOUR_SUN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DTTD_TOUR_PRIEST)).thenReturn(1);
		when(client.getVarpValue(VarPlayerID.FOLLOWER_NPC))
			.thenReturn(net.runelite.api.gameval.NpcID.DTTD_ZANIK_FOLLOWER << 16);
		var model = new RegionalRoute(client, null, DORG_CHURCH.destination);
		var tour = model.extend(empty(), Set.of()).chains.get(0);
		assertEquals(DORG_CITIZEN, tour.get(0));
		assertFalse(tour.contains(DORG_CHURCH));
		when(client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(0);
		var relog = new RegionalRoute(client, null, DORG_CHURCH.destination).extend(empty(), Set.of()).chains.get(0);
		assertEquals(List.of(DORG_ZANIK, DORG_CITIZEN), relog.subList(0, 2));
	}

	@Test
	void dorgeshuunResumesTheObservedGuardAndExitsTheCorrectInterior()
	{
		statuses.put(DEATH_TO_THE_DORGESHUUN, 0);
		when(client.getVarbitValue(VarbitID.DTTD_MAIN)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.DTTD_GUARD_1_DEAD)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DTTD_GUARD_2_DEAD)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DTTD_GUARD_3_DEAD)).thenReturn(1);
		var room = new RegionalRoute(client, null, DORG_GUARD_FOUR.destination);
		var plan = room.extend(empty(), Set.of());
		assertEquals(DORG_GUARD_FOUR, room.interiorStop(plan.chains));
		assertEquals(DORG_HAM.destination, CheckpointPlanner.prerequisiteCaveEntrance(DORG_GUARD_FOUR.destination));
		when(client.getVarbitValue(VarbitID.DTTD_GUARD_5_DEAD)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DTTD_GUARD_4_DEAD)).thenReturn(1);
		var after = new RegionalRoute(client, null, DORG_LISTEN.destination);
		assertEquals(DORG_LISTEN, after.interiorStop(after.extend(empty(), Set.of()).chains));
	}

	@Test
	void dorgeshuunOnlyPlansTheNecklaceRouteWithTheCompletedUnlock()
	{
		statuses.put(DEATH_TO_THE_DORGESHUUN, 0);
		statuses.put(TEARS_OF_GUTHIX, 1);
		when(client.getVarbitValue(VarbitID.DTTD_MAIN)).thenReturn(6);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.DTTD_DEAD_ZANIK)), List.of(),
			Optional.of(List.of(stack(ItemID.NECKLACE_OF_MINIGAMES_4))), true);
		var noUnlock = new RegionalRoute(client, stock, TRIBE_RUBBLE.destination);
		assertEquals(DORG_RUBBLE, noUnlock.extend(empty(), Set.of()).chains.get(0).get(0));
		statuses.put(TEARS_OF_GUTHIX, 2);
		var necklace = new RegionalRoute(client, stock, TRIBE_RUBBLE.destination);
		assertEquals(DORG_JUNA, necklace.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(stock, DORG_JUNA, necklace).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.NECKLACE_OF_MINIGAMES_4 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var lost = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		assertEquals(DORG_BODY, new RegionalRoute(client, lost, DORG_BODY.destination).extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void dorgeshuunResumesFromTheMillCrateAndObservedGuardCount()
	{
		statuses.put(DEATH_TO_THE_DORGESHUUN, 0);
		when(client.getVarbitValue(VarbitID.DTTD_MAIN)).thenReturn(9);
		var fullDisguise = DorgeshuunProgress.DISGUISE.stream().map(RegionalRouteTest::stack)
			.collect(java.util.stream.Collectors.toList());
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.DTTD_ZANIK_CRATE)), fullDisguise, Optional.empty(), true);
		var mill = new RegionalRoute(client, items, DORG_MILL.destination);
		assertEquals(DORG_MILL, mill.extend(empty(), Set.of()).chains.get(0).get(0));
		assertFalse(TripSupplies.regionalPack(items, DORG_MILL, mill).entries.stream()
			.anyMatch(entry -> DorgeshuunProgress.DISGUISE.contains(entry.getItemId())));
		when(client.getVarbitValue(VarbitID.DTTD_MAIN)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.DTTD_MILL_GUARDS_DEAD)).thenReturn(3);
		var fight = new RegionalRoute(client, items, DORG_SIGMUND.destination);
		assertEquals(List.of(DORG_SIGMUND, DORG_DRILL, DORG_FINISH), fight.extend(empty(), Set.of()).chains.get(0));
		assertEquals(1, RegionalRoute.questPointsAt(DORG_FINISH));
	}

	@Test
	void tearsOfGuthixStartsWithProjectedQuestPointsBeforeLanternTraining()
	{
		statuses.put(TEARS_OF_GUTHIX, 1);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(42);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(48);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(48);
		when(client.getSkillExperience(Skill.FIREMAKING)).thenReturn(Experience.getXpForLevel(49) - 100);
		var model = new RegionalRoute(client, null, TRIBE_RUBBLE.destination);
		assertTrue(model.extend(empty(), Set.of()).blocked.get(TOG_START).contains("43 quest points"));
		var base = new HouseRoute.Plan(List.of(List.of(TRIBE_FINISH)), Map.of(), Map.of());
		var forecast = model.extend(base, Set.of());
		assertEquals(Set.of(TRIBE_FINISH), forecast.requires.get(TOG_START));
		assertTrue(forecast.chains.stream().anyMatch(chain -> chain.contains(TOG_START)));
		assertTrue(forecast.blocked.get(TOG_LIGHT).contains("Firemaking 49"));
		assertTrue(forecast.blocked.containsKey(TOG_FINISH));
	}

	@Test
	void tearsOfGuthixUsesTheObservedFrameAndAppliesTheCorrectLensGate()
	{
		statuses.put(TEARS_OF_GUTHIX, 0);
		when(client.getVarbitValue(VarbitID.TOG_JUNA_BOWL)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(20);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(20) - 100);
		var bare = new TripSupplies.Snapshot(List.of(stack(ItemID.BULLSEYE_LANTERN_NOLENS)), List.of(), Optional.empty(), true);
		var fromFrame = new RegionalRoute(client, bare, TRIBE_RUBBLE.destination).extend(empty(), Set.of());
		assertEquals(List.of(TOG_LENS, TOG_OIL, TOG_LIGHT), fromFrame.chains.get(0).subList(0, 3));
		var oiled = new TripSupplies.Snapshot(List.of(stack(ItemID.BULLSEYE_LANTERN_UNLIT)), List.of(), Optional.empty(), true);
		var fromLantern = new RegionalRoute(client, oiled, TRIBE_RUBBLE.destination).extend(empty(), Set.of());
		assertTrue(fromLantern.blocked.get(TOG_LENS).contains("base Crafting 20"));
	}

	@Test
	void tearsOfGuthixUsesObservedLanternSuppliesAndSkipsRopeForTheCellar()
	{
		statuses.put(TEARS_OF_GUTHIX, 0);
		when(client.getVarbitValue(VarbitID.TOG_JUNA_BOWL)).thenReturn(1);
		for (boolean ironman : List.of(false, true))
		{
			var emptyBag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), ironman);
			var withoutFrame = new RegionalRoute(client, emptyBag, TRIBE_RUBBLE.destination);
			assertEquals(List.of(TOG_LENS, TOG_LIGHT), withoutFrame.extend(empty(), Set.of()).chains.get(0).subList(0, 2));
			var missingFrame = TripSupplies.regionalPack(emptyBag, TOG_LENS, withoutFrame);
			assertTrue(missingFrame.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BULLSEYE_LANTERN_UNLIT
				&& entry.getQuantity() == 1 && entry.getDetail().isEmpty()
				&& entry.getAction() == (ironman ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)));
		}
		var emptyFrame = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.BULLSEYE_LANTERN_EMPTY))), true);
		var bankedFrame = new RegionalRoute(client, emptyFrame, TRIBE_RUBBLE.destination);
		assertEquals(List.of(TOG_LENS, TOG_OIL, TOG_LIGHT), bankedFrame.extend(empty(), Set.of()).chains.get(0).subList(0, 3));
		assertTrue(TripSupplies.regionalPack(emptyFrame, TOG_LENS, bankedFrame).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.BULLSEYE_LANTERN_EMPTY && entry.getAction() == TripSupplies.Action.WITHDRAW));

		var light = new TripSupplies.Snapshot(List.of(stack(ItemID.TOG_SAPPHIRE_LANTERN_LIT)), List.of(), Optional.empty(), true);
		var surface = new RegionalRoute(client, light, TRIBE_RUBBLE.destination);
		assertTrue(TripSupplies.regionalPack(light, TOG_CROSS, surface).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ROPE));
		when(client.getVarbitValue(VarbitID.LOST_TRIBE_HOLE_2_DUG)).thenReturn(1);
		var shortcut = new RegionalRoute(client, light, TRIBE_RUBBLE.destination);
		assertFalse(TripSupplies.regionalPack(light, TOG_CROSS, shortcut).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ROPE));
	}

	@Test
	void tearsOfGuthixResumesAtTheRocksOrFromABankedStoneOrBowl()
	{
		statuses.put(TEARS_OF_GUTHIX, 0);
		when(client.getVarbitValue(VarbitID.TOG_JUNA_BOWL)).thenReturn(1);
		var emptyBag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var across = new RegionalRoute(client, emptyBag, TOG_MINE.destination);
		assertEquals(TOG_MINE, across.interiorStop(across.extend(empty(), Set.of()).chains));
		var stone = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.TOG_STONE))), true);
		var carving = new RegionalRoute(client, stone, TRIBE_RUBBLE.destination);
		assertEquals(List.of(TOG_CARVE, TOG_FINISH), carving.extend(empty(), Set.of()).chains.get(0));
		var bowl = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.TOG_BOWL))), true);
		var handIn = new RegionalRoute(client, bowl, TRIBE_RUBBLE.destination);
		assertEquals(List.of(TOG_FINISH), handIn.extend(empty(), Set.of()).chains.get(0));
		assertEquals(1, RegionalRoute.questPointsAt(TOG_FINISH));
	}

	@Test
	void gardenNeedsBaseFarmingAndCanFollowFenkenstrainsRingAward()
	{
		statuses.put(GARDEN_OF_TRANQUILLITY, 1);
		statuses.put(CREATURE_OF_FENKENSTRAIN, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CREATURE_OF_FENKENSTRAIN.getId())).thenReturn(6);
		when(client.getRealSkillLevel(Skill.FARMING)).thenReturn(24);
		when(client.getBoostedSkillLevel(Skill.FARMING)).thenReturn(25);
		when(client.getSkillExperience(Skill.FARMING)).thenReturn(Experience.getXpForLevel(25) - 100);
		var blocked = new RegionalRoute(client, null, GOT_START.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(GOT_START).contains("base Farming 25"));
		when(client.getRealSkillLevel(Skill.FARMING)).thenReturn(25);
		var ready = new RegionalRoute(client, null, GOT_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(FEN_FINISH), ready.requires.get(GOT_START));
		assertEquals(2, RegionalRoute.questPointsAt(GOT_FINISH));
	}

	@Test
	void gardenKeepsOtherSeedErrandsAvailableWhileTheMarigoldGrows()
	{
		statuses.put(GARDEN_OF_TRANQUILLITY, 0);
		when(client.getVarbitValue(VarbitID.GARDEN_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.GARDEN_ELSTAN_VARBIT)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_C)).thenReturn(8);
		var ring = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.RING_OF_CHAROS_UNLOCKED)), Optional.empty(), true);
		var model = new RegionalRoute(client, ring, GOT_MARIGOLD.destination);
		var growing = model.extend(empty(), Set.of());
		assertTrue(growing.blocked.get(GOT_DELPHINIUMS).contains("growing"));
		assertFalse(growing.chains.stream().anyMatch(chain -> chain.contains(GOT_PICK_MARIGOLD)));
		assertTrue(growing.chains.stream().anyMatch(chain -> chain.get(0) == GOT_LYRA));
		assertTrue(growing.chains.stream().anyMatch(chain -> chain.get(0) == GOT_KRAGEN));

		when(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_C)).thenReturn(12);
		var ripe = new RegionalRoute(client, ring, GOT_MARIGOLD.destination).extend(empty(), Set.of());
		assertTrue(ripe.chains.contains(List.of(GOT_PICK_MARIGOLD, GOT_DELPHINIUMS)));
		assertTrue(new RegionalRoute(client, ring, GOT_MARIGOLD.destination).extend(empty(), Set.of(GOT_DELPHINIUMS))
			.chains.contains(List.of(GOT_PICK_MARIGOLD)));
		when(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_C)).thenReturn(202);
		var dead = new RegionalRoute(client, ring, GOT_MARIGOLD.destination).extend(empty(), Set.of());
		assertTrue(dead.chains.contains(List.of(GOT_MARIGOLD, GOT_PICK_MARIGOLD, GOT_DELPHINIUMS)));
	}

	@Test
	void gardenUsesTheQuestMarkedAllotmentAndDistinguishesReadyFromDisease()
	{
		statuses.put(GARDEN_OF_TRANQUILLITY, 0);
		when(client.getVarbitValue(VarbitID.GARDEN_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.GARDEN_LYRA_VARBIT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.GARDEN_PATCH_7_VARBIT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_A)).thenReturn(143);
		when(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_B)).thenReturn(17);
		var diseased = new RegionalRoute(client, null, GOT_ONIONS.destination).extend(empty(), Set.of());
		assertTrue(diseased.chains.contains(List.of(GOT_CURE_ONIONS, GOT_ORCHIDS)));
		when(client.getVarbitValue(VarbitID.FARMING_TRANSMIT_A)).thenReturn(17);
		var ripe = new RegionalRoute(client, null, GOT_ONIONS.destination).extend(empty(), Set.of());
		assertTrue(ripe.chains.contains(List.of(GOT_ORCHIDS)));
		assertFalse(ripe.chains.stream().anyMatch(chain -> chain.contains(GOT_CURE_ONIONS)));
	}

	@Test
	void gardenWaitsForTheWhiteTreeSaplingAndUsesThePartialPotState()
	{
		statuses.put(GARDEN_OF_TRANQUILLITY, 0);
		when(client.getVarbitValue(VarbitID.GARDEN_QUEST)).thenReturn(40);
		var potted = new TripSupplies.Snapshot(List.of(stack(ItemID.GARDEN_WHITE_TREE_PLANTPOT_SHOOT)), List.of(),
			Optional.of(List.of(stack(ItemID.WATERING_CAN_3))), true);
		var needsWater = new RegionalRoute(client, potted, GOT_SHOOT.destination);
		assertTrue(needsWater.extend(empty(), Set.of()).chains.contains(List.of(GOT_WATER, GOT_TREE)));
		assertTrue(TripSupplies.regionalPack(potted, GOT_WATER, needsWater).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.WATERING_CAN_3 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var watered = new TripSupplies.Snapshot(List.of(stack(ItemID.GARDEN_WHITE_TREE_PLANTPOT_SHOOT_WATERED)), List.of(),
			Optional.empty(), true);
		var growing = new RegionalRoute(client, watered, GOT_SHOOT.destination).extend(empty(), Set.of());
		assertTrue(growing.blocked.get(GOT_TREE).contains("sapling"));
		assertFalse(growing.chains.stream().anyMatch(chain -> chain.contains(GOT_TREE)));
	}

	@Test
	void gardenRoutesTheActiveStatueWhileTheTreeGrowsThenRequiresItsDelivery()
	{
		statuses.put(GARDEN_OF_TRANQUILLITY, 0);
		when(client.getVarbitValue(VarbitID.GARDEN_QUEST)).thenReturn(40);
		for (var plot : GardenProgress.Plot.values()) when(client.getVarbitValue(plot.flag)).thenReturn(7);
		when(client.getVarbitValue(VarbitID.GARDEN_TROLLEY_VARBIT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.GARDEN_KING_STATUE_VARBIT)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.GARDEN_ELSTAN_VARBIT)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.GARDEN_LYRA_VARBIT)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.GARDEN_KRAGEN_VARBIT)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.GARDEN_BERNALD_VARBIT)).thenReturn(5);
		var model = new RegionalRoute(client, null, GOT_SARA_PLACE.destination);
		var growing = model.extend(empty(), Set.of());
		assertEquals(GOT_SARA_PLACE, model.interiorStop(growing.chains));
		assertTrue(growing.blocked.containsKey(GOT_FINISH));
		assertFalse(growing.chains.stream().anyMatch(chain -> chain.contains(GOT_PLANT)));
		when(client.getVarbitValue(VarbitID.GARDEN_WHITE_TREE_VARBIT)).thenReturn(8);
		var mature = new RegionalRoute(client, null, GOT_SARA_PLACE.destination).extend(empty(), Set.of());
		assertEquals(Set.of(GOT_SARA_PLACE), mature.requires.get(GOT_REVIEW));
		assertTrue(mature.chains.contains(List.of(GOT_REVIEW, GOT_FINISH)));
	}

	@Test
	void gardenRecoversTheRingFromTheWellAndPacksOnlyOutstandingOrchidCompost()
	{
		statuses.put(GARDEN_OF_TRANQUILLITY, 0);
		when(client.getVarbitValue(VarbitID.GARDEN_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.GARDEN_ALTHRIC_VARBIT)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.GARDEN_RING_IN_WELL_VARBIT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.GARDEN_ORCHIDS_PINK_VARBIT)).thenReturn(4);
		for (var plot : List.of(GardenProgress.Plot.PINK_ROSE, GardenProgress.Plot.WHITE_ROSE, GardenProgress.Plot.RED_ROSE))
			when(client.getVarbitValue(plot.flag)).thenReturn(4);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.BUCKET_ULTRACOMPOST))), true);
		var model = new RegionalRoute(client, bag, GOT_WELL.destination);
		var plan = model.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(GOT_FISH)));
		assertEquals(Set.of(GOT_FISH), plan.requires.get(GOT_LYRA));
		assertFalse(plan.chains.stream().anyMatch(chain -> chain.contains(GOT_REPLACE_RING)));
		var pack = TripSupplies.regionalPack(bag, GOT_PLANT, model);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BUCKET_ULTRACOMPOST
			&& entry.getQuantity() == 1 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BUCKET_COMPOST
			|| entry.getItemId() == ItemID.GARDEN_ORCHID_PINK_SEED));
	}

	@Test
	void demonSlayerCanStartOnFreeWorldsAndWeavesTheThreeKeyRoutes()
	{
		statuses.put(DEMON_SLAYER, 1);
		var starter = new RegionalRoute(client, null, DEMON_START.destination, false, Evidence.UNKNOWN);
		assertTrue(starter.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == DEMON_START));
		statuses.put(DEMON_SLAYER, 0);
		when(client.getVarbitValue(VarbitID.DEMONSLAYER_MAIN)).thenReturn(2);
		var model = new RegionalRoute(client, null, DEMON_DRAIN.destination);
		var plan = model.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(DEMON_DRAIN, DEMON_SEWER)));
		assertTrue(plan.chains.contains(List.of(DEMON_ROVIN)));
		assertTrue(plan.chains.contains(List.of(DEMON_TRAIBORN)));
		assertEquals(Set.of(DEMON_ROVIN, DEMON_SEWER, DEMON_TRAIBORN), plan.requires.get(DEMON_SWORD));
		assertTrue(model.extend(empty(), Set.of(DEMON_TRAIBORN)).blocked.containsKey(DEMON_BANISH));

		when(client.getVarbitValue(VarbitID.DELRITH_DRAIN_KEY)).thenReturn(1);
		var firstKey = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.SILVERLIGHT_KEY_2))), false);
		var partial = new RegionalRoute(client, firstKey, DEMON_DRAIN.destination).extend(empty(), Set.of());
		assertTrue(partial.chains.contains(List.of(DEMON_SEWER)));
		assertEquals(Set.of(DEMON_SEWER, DEMON_TRAIBORN), partial.requires.get(DEMON_SWORD));
	}

	@Test
	void demonSlayerCapsUnbankableBoneLoadsAndRecognisesAnotherWaterContainer()
	{
		statuses.put(DEMON_SLAYER, 0);
		when(client.getVarbitValue(VarbitID.DEMONSLAYER_MAIN)).thenReturn(2);
		var inventory = new java.util.ArrayList<TripSupplies.Stack>();
		for (int i = 0; i < 23; i++) inventory.add(stack(ItemID.POT_EMPTY));
		inventory.add(stack(ItemID.JUG_WATER));
		inventory.add(stack(ItemID.BONES));
		var ultimate = new TripSupplies.Snapshot(inventory, List.of(), Optional.empty(), true, false);
		var model = new RegionalRoute(client, ultimate, DEMON_TRAIBORN.destination);
		var bonePack = TripSupplies.regionalPack(ultimate, DEMON_TRAIBORN, model);
		assertTrue(bonePack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BONES
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 3));
		assertEquals(0, bonePack.deposit);
		var drain = TripSupplies.regionalPack(ultimate, DEMON_DRAIN, model);
		assertTrue(drain.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.JUG_WATER));
		assertFalse(drain.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BUCKET_EMPTY));
	}

	@Test
	void demonSlayerRecoversAnUnlockedSwordAndUsesOnlyObservedIncantationWords()
	{
		statuses.put(DEMON_SLAYER, 0);
		when(client.getVarbitValue(VarbitID.DEMONSLAYER_MAIN)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.DELRITH_SILVERLIGHT_CASE)).thenReturn(1);
		var model = new RegionalRoute(client, null, DEMON_SWORD.destination);
		assertEquals(List.of(List.of(DEMON_SWORD, DEMON_FIGHT, DEMON_BANISH)), model.extend(empty(), Set.of()).chains);
		assertTrue(com.questhelper.helpers.quests.demonslayer.IncantationStep.observedWords(client).isEmpty());
		when(client.getVarbitValue(VarbitID.DELRITH_INCANTATION_1)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.DELRITH_INCANTATION_2)).thenReturn(0);
		when(client.getVarbitValue(VarbitID.DELRITH_INCANTATION_3)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.DELRITH_INCANTATION_4)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DELRITH_INCANTATION_5)).thenReturn(2);
		assertEquals(List.of("Gabindo", "Carlem", "Purchai", "Aber", "Camerinthum"),
			com.questhelper.helpers.quests.demonslayer.IncantationStep.observedWords(client));
	}

	@Test
	void demonSlayerTracksArisClaimAndHeldLampsWithoutProjectingAnXpChoice()
	{
		when(client.getVarbitValue(VarbitID.DEMONSLAYER_MAIN)).thenReturn(3);
		var unclaimed = new RegionalRoute(client, null, DEMON_CLAIM.destination);
		assertTrue(unclaimed.extend(empty(), Set.of()).chains.contains(List.of(DEMON_CLAIM, DEMON_LAMPS)));
		when(client.getVarbitValue(VarbitID.DEMON_SLAYER_LAMPS)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.DEMON_SLAYER_LAMP), stack(ItemID.DEMON_SLAYER_LAMP)),
			List.of(), Optional.empty(), false);
		var claimed = new RegionalRoute(client, bag, DEMON_CLAIM.destination);
		assertEquals(List.of(List.of(DEMON_LAMPS)), claimed.extend(empty(), Set.of()).chains);
		assertEquals(Map.of(), RegionalRoute.rewards(DEMON_SLAYER));
		assertEquals(3, RegionalRoute.questPointsAt(DEMON_BANISH));
		assertTrue(new RegionalRoute(client, null, DEMON_CLAIM.destination).extend(empty(), Set.of()).chains.isEmpty());
	}

	@Test
	void ikovRequiresNegativeBridgeWeightBeforeSchedulingTheCrossing()
	{
		statuses.put(TEMPLE_OF_IKOV, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TEMPLE_OF_IKOV.getId())).thenReturn(10);
		var boots = new TripSupplies.Snapshot(List.of(stack(ItemID.IKOV_BOOTSOFLIGHTNESS)), List.of(), Optional.empty(), true);
		var heavy = new RegionalRoute(client, boots, IKOV_BOOTS.destination);
		assertEquals(List.of(List.of(IKOV_LIGHTEN)), heavy.extend(empty(), Set.of()).chains);
		assertTrue(heavy.extend(empty(), Set.of()).blocked.get(IKOV_BRIDGE).contains("−1 kg"));
		when(client.getWeight()).thenReturn(-1);
		var light = new RegionalRoute(client, boots, IKOV_BOOTS.destination);
		assertEquals(IKOV_BRIDGE, light.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void ikovUsesOneIceArrowWithALegalThrownWeaponAndSeparatesTheTrapGate()
	{
		statuses.put(TEMPLE_OF_IKOV, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TEMPLE_OF_IKOV.getId())).thenReturn(10);
		when(client.getRealSkillLevel(Skill.RANGED)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(41);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(41);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(42) - 1);
		var gear = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.BRONZE_KNIFE, 60, false)),
			List.of(stack(ItemID.ICE_ARROW), stack(ItemID.IKOV_PENDANTOFLUCIEN)), Optional.empty(), true);
		var blocked = new RegionalRoute(client, gear, IKOV_DISARM.destination);
		assertEquals(1, blocked.ikov.arrowTarget());
		assertTrue(blocked.extend(empty(), Set.of()).blocked.get(IKOV_DISARM).contains("Thieving 42"));
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(42);
		var ready = new RegionalRoute(client, gear, IKOV_DISARM.destination);
		var chain = ready.extend(empty(), Set.of()).chains.get(0);
		assertEquals(IKOV_DISARM, chain.get(0));
		assertTrue(chain.contains(IKOV_LESARKUS));
		assertFalse(chain.contains(IKOV_ARROWS));
		assertTrue(TripSupplies.regionalPack(gear, IKOV_LESARKUS, ready).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.BRONZE_KNIFE && entry.getQuantity() == IkovProgress.THROWN_AMMO_TARGET));
		var shortStack = new TripSupplies.Snapshot(List.of(),
			List.of(new TripSupplies.Stack(ItemID.BRONZE_KNIFE, 6, false), stack(ItemID.ICE_ARROW)),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.BRONZE_KNIFE, 10, false))), true);
		var shortage = TripSupplies.regionalPack(shortStack, IKOV_LESARKUS,
			new RegionalRoute(client, shortStack, IKOV_LESARKUS.destination));
		assertTrue(shortage.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRONZE_KNIFE
			&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 10));
		assertTrue(shortage.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRONZE_KNIFE
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 34));

		when(client.getRealSkillLevel(Skill.RANGED)).thenReturn(40);
		var bow = new TripSupplies.Snapshot(List.of(stack(ItemID.YEW_SHORTBOW)), List.of(), Optional.empty(), true);
		assertEquals(20, new RegionalRoute(client, bow, IKOV_BOOTS.destination).ikov.arrowTarget());
	}

	@Test
	void ikovKeepsTheTwentyRootsSeparateFromBridgePacking()
	{
		statuses.put(TEMPLE_OF_IKOV, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TEMPLE_OF_IKOV.getId())).thenReturn(40);
		var roots = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.LIMPWURT_ROOT, 20, true)),
			List.of(stack(ItemID.IKOV_PENDANTOFLUCIEN)), Optional.of(List.of(new TripSupplies.Stack(ItemID.LIMPWURT_ROOT, 12, false))), true);
		var model = new RegionalRoute(client, roots, IKOV_WINELDA.destination);
		var pack = TripSupplies.regionalPack(roots, IKOV_WINELDA, model);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LIMPWURT_ROOT
			&& entry.getQuantity() == 12 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LIMPWURT_ROOT
			&& entry.getQuantity() == 8 && entry.getAction() == TripSupplies.Action.OBTAIN && entry.getDetail().isEmpty()));
		var standard = new TripSupplies.Snapshot(roots.inventory, roots.equipment, roots.bank, false);
		var standardPack = TripSupplies.regionalPack(standard, IKOV_WINELDA, new RegionalRoute(client, standard, IKOV_WINELDA.destination));
		assertTrue(standardPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LIMPWURT_ROOT
			&& entry.getQuantity() == 8 && entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));
		assertFalse(TripSupplies.regionalPack(roots, IKOV_BRIDGE, model).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.LIMPWURT_ROOT));
	}

	@Test
	void ikovSupportsEitherEndingAndCanProjectTheMuseumReport()
	{
		statuses.put(TEMPLE_OF_IKOV, 0);
		statuses.put(BONE_VOYAGE, 1);
		when(client.getVarbitValue(VarbitID.VM_KUDOS)).thenReturn(95);
		when(client.getVarbitValue(VarbitID.VM_NATHIS_REWARD_GIVEN)).thenReturn(1);
		when(client.getVarbitValue(intThat(id -> id >= VarbitID.VM_DIGSITE_SYMBOL_ANC && id <= VarbitID.VM_RUNES))).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VM_DOV)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VM_STAFF_OF_ARMADYL)).thenReturn(0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_TEMPLE_OF_IKOV.getId())).thenReturn(60);
		var staff = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.IKOV_STAFFOFARMARDYL))), false);
		var model = new RegionalRoute(client, staff, IKOV_FINISH.destination);
		var plan = model.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(IKOV_FINISH)));
		assertEquals(Set.of(IKOV_FINISH), plan.requires.get(BV_KUDOS_HISTORY));
		assertEquals(Set.of(BV_KUDOS_HISTORY), plan.requires.get(BV_START));
		assertTrue(TripSupplies.regionalPack(staff, IKOV_FINISH, model).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.IKOV_STAFFOFARMARDYL && entry.getAction() == TripSupplies.Action.WITHDRAW));

		when(client.getVarpValue(QuestVarPlayer.QUEST_TEMPLE_OF_IKOV.getId())).thenReturn(70);
		var pendant = new TripSupplies.Snapshot(List.of(stack(ItemID.IKOV_PENDANTOFARMARDYL)), List.of(), Optional.empty(), true);
		var guardians = new RegionalRoute(client, pendant, IKOV_FINISH.destination);
		assertTrue(guardians.extend(empty(), Set.of()).chains.contains(List.of(IKOV_FINISH)));
		assertTrue(TripSupplies.regionalPack(pendant, IKOV_FINISH, guardians).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.IKOV_PENDANTOFARMARDYL));
		assertTrue(new RegionalRoute(client, null, IKOV_FINISH.destination).extend(empty(), Set.of()).chains
			.contains(List.of(IKOV_PENDANT, IKOV_FINISH)));
	}

	@Test
	void recruitmentDrivePlansPrerequisitesAndClearsGearOnlyBeforeTheTrials()
	{
		statuses.put(RECRUITMENT_DRIVE, 1);
		statuses.put(BLACK_KNIGHTS_FORTRESS, 1);
		statuses.put(DRUIDIC_RITUAL, 1);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(12);
		var forecast = new RegionalRoute(client, null, RECRUIT_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(BK_FINISH, DRUID_FINISH), forecast.requires.get(RECRUIT_START));
		assertEquals(1, RegionalRoute.questPointsAt(RECRUIT_FINISH));

		statuses.put(RECRUITMENT_DRIVE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_RECRUITMENT_DRIVE.getId())).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.COINS)), List.of(stack(ItemID.BRONZE_SWORD)),
			Optional.of(List.of()), false);
		var park = new RegionalRoute(client, items, RECRUIT_CLEAR.destination);
		assertTrue(park.extend(empty(), Set.of()).chains.contains(List.of(RECRUIT_CLEAR, RECRUIT_FINISH)));
		var clear = TripSupplies.regionalPack(items, RECRUIT_CLEAR, park);
		assertEquals(1, clear.deposit);
		assertEquals(28, clear.leaveFree);
		assertTrue(clear.instructions.get(0).contains("Unequip"));

		for (WorldPoint room : List.of(new WorldPoint(2475, 4940, 0), new WorldPoint(2457, 4962, 0)))
		{
			var trial = new RegionalRoute(client, items, room);
			assertEquals(RECRUIT_FINISH, trial.interiorStop(trial.extend(empty(), Set.of()).chains));
			assertEquals(0, TripSupplies.regionalPack(items, RECRUIT_FINISH, trial).deposit);
		}
	}

	@Test
	void wantedRequiresAbyssAndCanUseRecruitmentToReachThirtyTwoPoints()
	{
		statuses.put(WANTED, 1);
		statuses.put(RECRUITMENT_DRIVE, 1);
		statuses.put(ENTER_THE_ABYSS, 1);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(31);
		var model = new RegionalRoute(client, null, WANTED_START.destination);
		assertTrue(model.extend(empty(), Set.of()).blocked.get(WANTED_START).contains("Enter the Abyss"));
		var abyss = new HouseRoute.Plan(List.of(List.of(ABYSS_RETURN)), Map.of(), Map.of());
		assertEquals(Set.of(ABYSS_RETURN, RECRUIT_FINISH), model.extend(abyss, Set.of()).requires.get(WANTED_START));
		assertTrue(model.extend(abyss, Set.of(RECRUIT_FINISH)).blocked.get(WANTED_START).contains("32 quest points"));
		statuses.put(ENTER_THE_ABYSS, 2);
		var afterAbyss = new RegionalRoute(client, null, WANTED_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(RECRUIT_FINISH), afterAbyss.requires.get(WANTED_START));
	}

	@Test
	void wantedUpdatesTheRouteWhenTheActiveSolusClueChanges()
	{
		statuses.put(WANTED, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_WANTED.getId())).thenReturn(9);
		when(client.getVarbitValue(VarbitID.WANTED_MISSION5)).thenReturn(1);
		var atMusa = new RegionalRoute(client, null, WANTED_CANIFIS.destination).extend(empty(), Set.of());
		assertTrue(atMusa.chains.contains(List.of(WANTED_MUSA, WANTED_SOLUS, WANTED_FINISH)));

		when(client.getVarbitValue(VarbitID.WANTED_MISSION5)).thenReturn(0);
		when(client.getVarbitValue(VarbitID.WANTED_MISSION3)).thenReturn(1);
		var mine = new RegionalRoute(client, null, new WorldPoint(3317, 9612, 0));
		assertEquals(WANTED_MINE, mine.interiorStop(mine.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(VarbitID.WANTED_MISSION4)).thenReturn(1);
		var solus = new RegionalRoute(client, null, new WorldPoint(2900, 4820, 0));
		assertEquals(WANTED_SOLUS, solus.interiorStop(solus.extend(empty(), Set.of()).chains));

		var knownMissing = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), false);
		assertTrue(new RegionalRoute(client, knownMissing, WANTED_FINISH.destination).extend(empty(), Set.of())
			.chains.contains(List.of(WANTED_RECLAIM, WANTED_SOLUS, WANTED_FINISH)));

		when(client.getVarbitValue(QuestVarbits.QUEST_WANTED.getId())).thenReturn(10);
		assertTrue(new RegionalRoute(client, null, WANTED_FINISH.destination).extend(empty(), Set.of())
			.chains.contains(List.of(WANTED_HAT, WANTED_FINISH)));
		var withHat = new TripSupplies.Snapshot(List.of(stack(ItemID.WANTED_SOLUS_TROPHY)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, withHat, WANTED_FINISH.destination).extend(empty(), Set.of())
			.chains.contains(List.of(WANTED_FINISH)));
	}

	@Test
	void wantedPacksAnUnnotedBatchOfOneEssenceTypeAndOffersBothCommorbRoutes()
	{
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.WANTED_CRYSTAL_BALL),
			new TripSupplies.Stack(ItemID.BLANKRUNE, 100, true), new TripSupplies.Stack(ItemID.BLANKRUNE_HIGH, 14, false)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.BLANKRUNE_HIGH, 6, false))), true);
		var model = new RegionalRoute(client, items, WANTED_ESSENCE.destination);
		var essence = TripSupplies.regionalPack(items, WANTED_ESSENCE, model);
		assertTrue(essence.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BLANKRUNE_HIGH
			&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 6));
		assertFalse(essence.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BLANKRUNE));

		var bank = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.COINS, 10000, false))), false);
		assertTrue(TripSupplies.regionalPack(bank, WANTED_ORB, model).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.COINS && entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 10000));
		var ultimate = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true, false);
		var components = TripSupplies.regionalPack(ultimate, WANTED_ORB, model);
		assertEquals(List.of(ItemID.LAWRUNE, ItemID.SLAYER_GEM, ItemID.MOLTEN_GLASS),
			components.entries.stream().map(entry -> entry.getItemId()).collect(java.util.stream.Collectors.toList()));
		assertTrue(components.entries.stream().allMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void myrequeForecastUsesNatureSpiritAndSearchRewardsAtTheirHandIns()
	{
		statuses.put(NATURE_SPIRIT, 1);
		statuses.put(IN_SEARCH_OF_THE_MYREQUE, 1);
		statuses.put(IN_AID_OF_THE_MYREQUE, 1);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(24);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(25) - 3500);
		var plan = new RegionalRoute(client, null, SEARCH_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(NATURE_FINISH), plan.requires.get(SEARCH_START));
		assertEquals(Set.of(NATURE_FINISH, SEARCH_FINISH), plan.requires.get(AID_START));
		assertEquals(2, RegionalRoute.questPointsAt(SEARCH_FINISH));
		assertEquals(2, RegionalRoute.questPointsAt(AID_FINISH));
		var skipped = new RegionalRoute(client, null, SEARCH_START.destination).extend(empty(), Set.of(SEARCH_FINISH));
		assertTrue(skipped.blocked.get(AID_START).contains("In Search of the Myreque"));
	}

	@Test
	void searchOfTheMyrequeUsesObservedBridgeRepairsAndBoostedAgility()
	{
		statuses.put(IN_SEARCH_OF_THE_MYREQUE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_IN_SEARCH_OF_THE_MYREQUE.getId())).thenReturn(25);
		when(client.getVarbitValue(VarbitID.BRIDGERUNG1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BRIDGERUNG2)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(23);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(24);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var low = new RegionalRoute(client, items, SEARCH_BRIDGE.destination);
		assertTrue(low.extend(empty(), Set.of()).blocked.get(SEARCH_BRIDGE).contains("Agility 25"));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(25);
		var ready = new RegionalRoute(client, items, SEARCH_BRIDGE.destination);
		assertEquals(SEARCH_BRIDGE, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(items, SEARCH_BRIDGE, ready);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NAILS && entry.getQuantity() == 75));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOODPLANK && entry.getQuantity() == 1));

		when(client.getVarbitValue(VarbitID.BRIDGERUNG3)).thenReturn(1);
		var crossed = new RegionalRoute(client, items, SEARCH_CURPILE.destination);
		assertEquals(SEARCH_CURPILE, crossed.interiorStop(crossed.extend(empty(), Set.of()).chains));
	}

	@Test
	void searchOfTheMyrequePacksAllSixPlanksOnceAndResumesBelowTheHollows()
	{
		statuses.put(IN_SEARCH_OF_THE_MYREQUE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_IN_SEARCH_OF_THE_MYREQUE.getId())).thenReturn(5);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.WOODPLANK)), List.of(stack(ItemID.RING_OF_CHAROS_UNLOCKED)),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.WOODPLANK, 5, false))), false);
		var cyreg = new RegionalRoute(client, items, SEARCH_CYREG.destination);
		var pack = TripSupplies.regionalPack(items, SEARCH_CYREG, cyreg);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOODPLANK
			&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 5));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NAILS && entry.getQuantity() == 225));
		when(client.getVarbitValue(VarbitID.BRIDGERUNG1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BRIDGERUNG2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BRIDGERUNG3)).thenReturn(1);
		var repaired = new RegionalRoute(client, items, SEARCH_CYREG.destination);
		var repairedPack = TripSupplies.regionalPack(items, SEARCH_CYREG, repaired);
		assertTrue(repairedPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOODPLANK
			&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 2));
		assertFalse(repairedPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NAILS || entry.getItemId() == ItemID.HAMMER));
		var boatPack = TripSupplies.regionalPack(items, SEARCH_BOAT, repaired);
		assertFalse(boatPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOODPLANK));
		when(client.getVarpValue(QuestVarPlayer.QUEST_IN_SEARCH_OF_THE_MYREQUE.getId())).thenReturn(71);
		var below = new RegionalRoute(client, items, SEARCH_FIGHT.destination);
		assertEquals(SEARCH_FIGHT, below.interiorStop(below.extend(empty(), Set.of()).chains));
	}

	@Test
	void inAidOfTheMyrequePacksOnlyTheRemainingCrateOrder()
	{
		statuses.put(IN_AID_OF_THE_MYREQUE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_IN_AID_OF_THE_MYREQUE.getId())).thenReturn(165);
		when(client.getVarbitValue(VarbitID.BURGH_AXES_CRATE)).thenReturn(8);
		when(client.getVarbitValue(VarbitID.BURGH_TINDERBOX_CRATE)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.BURGH_FOOD_CRATE)).thenReturn(7);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.BURGH_GENERALSTORE_CRATE), stack(ItemID.SNAIL_CORPSE2)),
			List.of(), Optional.empty(), true, false);
		var snails = new RegionalRoute(client, items, AID_CRATE.destination);
		var pack = TripSupplies.regionalPack(items, AID_CRATE, snails);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRONZE_AXE && entry.getQuantity() == 2));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SNAIL_CORPSE1 && entry.getQuantity() == 2));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TINDERBOX));

		when(client.getVarbitValue(VarbitID.BURGH_FOOD_TYPE)).thenReturn(1);
		var mackerel = new RegionalRoute(client, items, AID_CRATE.destination);
		pack = TripSupplies.regionalPack(items, AID_CRATE, mackerel);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.RAW_MACKEREL && entry.getQuantity() == 3));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SNAIL_CORPSE2));
	}

	@Test
	void inAidOfTheMyrequePacksExactlyOneSwampPasteForTheBankBooth()
	{
		statuses.put(IN_AID_OF_THE_MYREQUE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_IN_AID_OF_THE_MYREQUE.getId())).thenReturn(170);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.SWAMPPASTE)), List.of(), Optional.of(List.of()), false);
		var route = new RegionalRoute(client, items, AID_BOOTH.destination);
		var pack = TripSupplies.regionalPack(items, AID_BOOTH, route);
		assertEquals(List.of(TripSupplies.Action.KEEP), pack.entries.stream()
			.filter(entry -> entry.getItemId() == ItemID.SWAMPPASTE).map(TripSupplies.Entry::getAction)
			.collect(Collectors.toList()));
	}

	@Test
	void morytaniaBanksShortenTheSupplyDetourOnlyAfterTheObservedUnlock()
	{
		statuses.put(IN_AID_OF_THE_MYREQUE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_IN_AID_OF_THE_MYREQUE.getId())).thenReturn(190);
		var start = AID_RETURN_RAZVAN.destination;
		var target = AID_FURNACE.destination;
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.HAMMER)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.STEEL_BAR, 2, false))), true);
		var steps = List.of(List.of(AID_RETURN_RAZVAN), List.of(AID_FURNACE));
		var prerequisites = Map.of(AID_FURNACE, Set.of(AID_RETURN_RAZVAN));
		var before = new RegionalRoute(client, items, start);
		var canifis = CheckpointPlanner.plan(steps, start, items, 0, 0, false, false, null,
			null, null, null, null, null, before, prerequisites);
		assertEquals(1, canifis.bankVisits);
		assertEquals(start.distanceTo2D(MorytaniaRoute.CANIFIS_BANK) + MorytaniaRoute.CANIFIS_BANK.distanceTo2D(target),
			canifis.travel);
		var access = CheckpointPlanner.observeTravel(null, null, before, false);
		assertFalse(access.project(Set.of(), false).completed.contains(AID_BANKER));
		assertTrue(access.project(Set.of(AID_BANKER), false).completed.contains(AID_BANKER));

		when(client.getVarbitValue(VarbitID.BURGH_BANK_TELLER)).thenReturn(1);
		var after = new RegionalRoute(client, items, start);
		var burgh = CheckpointPlanner.plan(steps, start, items, 0, 0, false, false, null,
			null, null, null, null, null, after, prerequisites);
		assertEquals(1, burgh.bankVisits);
		assertEquals(start.distanceTo2D(MorytaniaRoute.BURGH_BANK) + MorytaniaRoute.BURGH_BANK.distanceTo2D(target), burgh.travel);
		assertTrue(burgh.travel < canifis.travel);
	}

	@Test
	void inAidOfTheMyrequeFlagsFollowersBeforeTheEscort()
	{
		statuses.put(IN_AID_OF_THE_MYREQUE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_IN_AID_OF_THE_MYREQUE.getId())).thenReturn(280);
		var empty = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		when(client.getFollower()).thenReturn(mock(net.runelite.api.NPC.class));
		var following = new RegionalRoute(client, empty, AID_HIDEOUT.destination);
		assertTrue(TripSupplies.regionalPack(empty, AID_HIDEOUT, following).instructions.stream()
			.anyMatch(note -> note.contains("bank it before escorting Ivan")));

		when(client.getFollower()).thenReturn(null);
		var pickedUp = new TripSupplies.Snapshot(List.of(stack(ItemID.KITTENOBJECT)), List.of(), Optional.empty(), true);
		var held = new RegionalRoute(client, pickedUp, AID_HIDEOUT.destination);
		assertTrue(TripSupplies.regionalPack(pickedUp, AID_HIDEOUT, held).instructions.stream()
			.anyMatch(note -> note.contains("Ivan also refuses carried pets")));
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.KITTENOBJECT))), true);
		var cleared = new RegionalRoute(client, banked, AID_HIDEOUT.destination);
		assertTrue(TripSupplies.regionalPack(banked, AID_HIDEOUT, cleared).instructions.isEmpty());
	}

	@Test
	void inAidOfTheMyrequeUsesFurnaceFlagsAndRodItemsToResume()
	{
		statuses.put(IN_AID_OF_THE_MYREQUE, 0);
		int quest = QuestVarbits.QUEST_IN_AID_OF_THE_MYREQUE.getId();
		when(client.getVarbitValue(quest)).thenReturn(205);
		when(client.getVarbitValue(VarbitID.BURGH_FURNACE_FIX)).thenReturn(2);
		var furnace = new RegionalRoute(client, null, AID_FURNACE.destination).extend(empty(), Set.of());
		assertTrue(furnace.chains.stream().anyMatch(chain -> chain.get(0) == AID_LIGHT));
		when(client.getVarbitValue(quest)).thenReturn(390);
		var rod = new TripSupplies.Snapshot(List.of(stack(ItemID.BURGH_ROD_COMMAND1)), List.of(), Optional.empty(), false);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		var unfamiliar = new RegionalRoute(client, rod, AID_WELL.destination).extend(empty(), Set.of());
		assertTrue(unfamiliar.blocked.get(AID_ENCHANT).contains("standard spellbook"));
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(7);
		var ready = new RegionalRoute(client, rod, AID_WELL.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.contains(List.of(AID_ENCHANT, AID_WELL, AID_FINISH)));
		var missing = new RegionalRoute(client, null, AID_WELL.destination).extend(empty(), Set.of());
		assertTrue(missing.chains.stream().anyMatch(chain -> chain.get(0) == AID_MOULD));
	}

	@Test
	void hallowvaleDependsOnAidAndSeparatesBaseAndBoostedStartingLevels()
	{
		statuses.put(IN_AID_OF_THE_MYREQUE, 1);
		statuses.put(DARKNESS_OF_HALLOWVALE, 1);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(25);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(26);
		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(4);
		when(client.getBoostedSkillLevel(Skill.CONSTRUCTION)).thenReturn(5);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(32);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(33);
		var route = new RegionalRoute(client, null, HALLOW_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(AID_FINISH), route.requires.get(HALLOW_START));
		assertEquals(2, RegionalRoute.questPointsAt(HALLOW_FINISH));

		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(21);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(22);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(21));
		var blocked = new RegionalRoute(client, null, HALLOW_START.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(HALLOW_START).contains("base Thieving 22"));
	}

	@Test
	void hallowvaleResumesTheCurrentRooftopObstacleWithItsBladeAlternative()
	{
		statuses.put(DARKNESS_OF_HALLOWVALE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_DARKNESS_OF_HALLOWVALE.getId())).thenReturn(65);
		WorldPoint roof = new WorldPoint(3625, 3240, 2);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.SILVER_SICKLE)),
			List.of(), Optional.of(List.of(stack(ItemID.MYQ3_SANGUINE_LADDER_TOP))), true);
		var ladder = new RegionalRoute(client, items, roof);
		assertEquals(HALLOW_REPAIR, ladder.interiorStop(ladder.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(items, HALLOW_REPAIR, ladder).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.MYQ3_SANGUINE_LADDER_TOP && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var pack = TripSupplies.regionalPack(items, HALLOW_HIDEOUT, ladder);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SILVER_SICKLE
			&& entry.getAction() == TripSupplies.Action.KEEP));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.KNIFE));

		when(client.getVarbitValue(VarbitID.MYQ3_AGIL_LADDERTOP_WALL)).thenReturn(2);
		var fixed = new RegionalRoute(client, items, roof);
		assertEquals(HALLOW_HIDEOUT, fixed.interiorStop(fixed.extend(empty(), Set.of()).chains));
	}

	@Test
	void hallowvalePlansTheBoatInBothDirectionsAndCutsTheChutePackInHalf()
	{
		var access = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false);
		var ingress = CheckpointPlanner.travelLeg(HALLOW_START.destination, HALLOW_CITIZEN.destination, access);
		assertEquals(HallowvaleProgress.BOATHOUSE, ingress.departure);
		assertEquals(HallowvaleProgress.LANDING, ingress.arrival);
		var egress = CheckpointPlanner.travelLeg(HALLOW_CITIZEN.destination, HALLOW_FINISH.destination, access);
		assertEquals(HallowvaleProgress.LANDING, egress.departure);
		assertEquals(HallowvaleProgress.BOATHOUSE, egress.arrival);

		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var region = new RegionalRoute(client, items, HALLOW_BOAT.destination);
		var boat = TripSupplies.regionalPack(items, HALLOW_BOAT, region);
		var chute = TripSupplies.regionalPack(items, HALLOW_CHUTE, region);
		assertTrue(boat.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOODPLANK && entry.getQuantity() == 2));
		assertTrue(chute.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOODPLANK && entry.getQuantity() == 1));
		assertTrue(chute.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NAILS_IRON && entry.getQuantity() == 4));
	}

	@Test
	void hallowvaleRestoresSketchAndBookStepsAndChecksTelegrabOnlyWhenNeeded()
	{
		statuses.put(DARKNESS_OF_HALLOWVALE, 0);
		int quest = QuestVarbits.QUEST_DARKNESS_OF_HALLOWVALE.getId();
		when(client.getVarbitValue(quest)).thenReturn(250);
		assertTrue(new RegionalRoute(client, null, HALLOW_LAST_SKETCH.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == HALLOW_LAST_SKETCH));
		var sketch = new TripSupplies.Snapshot(List.of(stack(ItemID.MYQ3_CASTLE_SKETCH_3)), List.of(), Optional.empty(), false);
		assertTrue(new RegionalRoute(client, sketch, HALLOW_LAST_SKETCH.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == HALLOW_FIREPLACE));

		when(client.getVarbitValue(quest)).thenReturn(290);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		WorldPoint lab = new WorldPoint(3629, 9695, 0);
		var wrongBook = new RegionalRoute(client, null, lab).extend(empty(), Set.of());
		assertTrue(wrongBook.blocked.get(HALLOW_BOOK).contains("standard spellbook"));
		var haul = new TripSupplies.Snapshot(List.of(stack(ItemID.MYQ3_HAEMALCHEMY_VOL_1)), List.of(), Optional.empty(), false);
		var carrying = new RegionalRoute(client, haul, lab);
		assertEquals(HALLOW_HAND_BOOK, carrying.interiorStop(carrying.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		var emptyInv = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var runes = new RegionalRoute(client, emptyInv, lab);
		assertTrue(TripSupplies.regionalPack(emptyInv, HALLOW_BOOK, runes).instructions.stream()
			.anyMatch(line -> line.contains("broken rune case")));
		when(client.getVarbitValue(VarbitID.MYQ3_RUNECASE_SEARCHED)).thenReturn(1);
		var depleted = new RegionalRoute(client, emptyInv, lab);
		assertTrue(TripSupplies.regionalPack(emptyInv, HALLOW_BOOK, depleted).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.LAWRUNE && entry.getQuantity() == 1));
	}

	@Test
	void hallowvaleRecoversOnlyAnObservedMissingMessageAndTracksTomeConsumption()
	{
		statuses.put(DARKNESS_OF_HALLOWVALE, 0);
		int quest = QuestVarbits.QUEST_DARKNESS_OF_HALLOWVALE.getId();
		when(client.getVarbitValue(quest)).thenReturn(310);
		var knownEmpty = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), false);
		var missing = new RegionalRoute(client, knownEmpty, HALLOW_FINISH.destination).extend(empty(), Set.of());
		assertTrue(missing.chains.contains(List.of(HALLOW_RECOVER_SEALED, HALLOW_FINISH)));
		var unknownBank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var unknown = new RegionalRoute(client, unknownBank, HALLOW_FINISH.destination).extend(empty(), Set.of());
		assertTrue(unknown.chains.contains(List.of(HALLOW_FINISH)));

		statuses.put(DARKNESS_OF_HALLOWVALE, 2);
		for (int chapters : List.of(3, 2, 1, 0))
		{
			var inv = chapters == 0 ? List.<TripSupplies.Stack>of()
				: List.of(stack(chapters == 3 ? ItemID.MYQ3_XP_TOME_3 : chapters == 2 ? ItemID.MYQ3_XP_TOME_2 : ItemID.MYQ3_XP_TOME_1));
			var rewards = new TripSupplies.Snapshot(inv, List.of(), Optional.empty(), false);
			var region = new RegionalRoute(client, rewards, HALLOW_FINISH.destination);
			assertEquals(chapters, region.hallowvale.chapters);
			assertEquals(chapters > 0, region.extend(empty(), Set.of()).chains.contains(List.of(HALLOW_TOME)));
		}
	}

	@Test
	void tasteOfHopeUsesHallowvaleAndChecksBaseLevels()
	{
		statuses.put(DARKNESS_OF_HALLOWVALE, 1);
		statuses.put(A_TASTE_OF_HOPE, 1);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(37);
		when(client.getBoostedSkillLevel(Skill.SLAYER)).thenReturn(39);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(Experience.getXpForLevel(37));
		var low = new RegionalRoute(client, null, HOPE_START.destination).extend(empty(), Set.of());
		assertTrue(low.blocked.get(HOPE_START).contains("base Slayer 38"));

		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(38);
		var eligible = new RegionalRoute(client, null, HOPE_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(HALLOW_FINISH), eligible.requires.get(HOPE_START));
		assertEquals(1, RegionalRoute.questPointsAt(HOPE_FINISH));
	}

	@Test
	void tasteOfHopeFindsTheRightPotionStepAndKeepsPreparedIngredients()
	{
		statuses.put(A_TASTE_OF_HOPE, 0);
		int quest = QuestVarbits.QUEST_A_TASTE_OF_HOPE.getId();
		when(client.getVarbitValue(quest)).thenReturn(80);
		WorldPoint cellar = new WorldPoint(3596, 9675, 0);
		var emptyVial = new TripSupplies.Snapshot(List.of(stack(ItemID.VIAL_EMPTY)), List.of(), Optional.empty(), true, false);
		var dry = new RegionalRoute(client, emptyVial, cellar);
		assertEquals(HOPE_WATER, dry.interiorStop(dry.extend(empty(), Set.of()).chains));

		var prepared = new TripSupplies.Snapshot(List.of(stack(ItemID.MYQ4_POTION_UNFINISHED_WATER),
			stack(ItemID.MYQ4_MEAT_CRUSHED)), List.of(), Optional.empty(), true);
		var starter = new RegionalRoute(client, prepared, cellar);
		assertEquals(HOPE_TEST_POTION, starter.interiorStop(starter.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(prepared, HOPE_TEST_POTION, starter);
		assertEquals(Set.of(ItemID.MYQ4_POTION_UNFINISHED_WATER, ItemID.MYQ4_MEAT_CRUSHED),
			pack.entries.stream().map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toSet()));

		when(client.getVarbitValue(quest)).thenReturn(82);
		var blood = new RegionalRoute(client, emptyVial, cellar);
		assertEquals(HOPE_BLOOD, blood.interiorStop(blood.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(emptyVial, HOPE_BLOOD, blood).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.MYQ4_BLOOD_VIAL && entry.getDetail().contains("Safalaan")));
	}

	@Test
	void tasteOfHopeSupportsBothEnchantsAndOnlyReclaimsAnObservedMissingRod()
	{
		statuses.put(A_TASTE_OF_HOPE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_A_TASTE_OF_HOPE.getId())).thenReturn(125);
		var sickle = new TripSupplies.Snapshot(List.of(stack(ItemID.SILVER_SICKLE_EMERALD), stack(ItemID.MYQ4_CHAIN)),
			List.of(), Optional.of(List.of(stack(ItemID.POH_TABLET_ENCHANTEMERALD))), false);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		var alternate = new RegionalRoute(client, sickle, HOPE_RAL.destination);
		assertTrue(alternate.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == HOPE_ENCHANT));
		var tablet = TripSupplies.regionalPack(sickle, HOPE_ENCHANT, alternate);
		assertTrue(tablet.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.POH_TABLET_ENCHANTEMERALD
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(tablet.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COSMICRUNE));

		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		var noTablet = new TripSupplies.Snapshot(List.of(stack(ItemID.SILVER_SICKLE_EMERALD), stack(ItemID.MYQ4_CHAIN)),
			List.of(), Optional.empty(), true);
		var standard = new RegionalRoute(client, noTablet, HOPE_RAL.destination);
		assertTrue(TripSupplies.regionalPack(noTablet, HOPE_ENCHANT, standard).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.AIRRUNE && entry.getQuantity() == 3));

		var parts = List.of(stack(ItemID.SILVER_SICKLE_ENCHANTED), stack(ItemID.MYQ4_CHAIN));
		var noRod = new TripSupplies.Snapshot(parts, List.of(), Optional.of(List.of()), false);
		assertTrue(new RegionalRoute(client, noRod, HOPE_RAL.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == HOPE_RECLAIM_ROD));
		var bankedRod = new TripSupplies.Snapshot(parts, List.of(), Optional.of(List.of(stack(ItemID.BURGH_ROD_COMMAND_FINAL_9))), false);
		var assemble = new RegionalRoute(client, bankedRod, HOPE_RAL.destination);
		assertTrue(assemble.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == HOPE_ASSEMBLE));
		assertTrue(TripSupplies.regionalPack(bankedRod, HOPE_ASSEMBLE, assemble).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.BURGH_ROD_COMMAND_FINAL_9 && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void tasteOfHopeResumesTheActiveBossAndPrefersTheEquippedFlail()
	{
		statuses.put(A_TASTE_OF_HOPE, 0);
		int quest = QuestVarbits.QUEST_A_TASTE_OF_HOPE.getId();
		when(client.getVarbitValue(quest)).thenReturn(95);
		var below = new RegionalRoute(client, null, new WorldPoint(3627, 9644, 0));
		assertEquals(HOPE_ABOMINATION, below.interiorStop(below.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(quest)).thenReturn(140);
		var armed = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.IVANDIS_FLAIL)), Optional.empty(), false);
		var arena = new RegionalRoute(client, armed, new WorldPoint(2082, 4891, 0));
		assertEquals(HOPE_RANIS, arena.interiorStop(arena.extend(empty(), Set.of()).chains));
		assertFalse(TripSupplies.regionalPack(armed, HOPE_RANIS, arena).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.IVANDIS_FLAIL));
		assertTrue(arena.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.contains(HOPE_FINISH)));
	}

	@Test
	void tasteOfHopeUsesTheMedallionOnlyWithAccessAndKeepsHeldTomeAdvice()
	{
		statuses.put(A_TASTE_OF_HOPE, 2);
		var carried = new TripSupplies.Snapshot(List.of(stack(ItemID.MYQ4_XP_TOME)),
			List.of(stack(ItemID.DRAKANS_MEDALLION)), Optional.empty(), false);
		var region = new RegionalRoute(client, carried, HALLOW_START.destination);
		assertTrue(region.hasDrakansMedallion());
		assertTrue(region.extend(empty(), Set.of()).chains.contains(List.of(HOPE_TOME)));
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.DRAKANS_MEDALLION))), false);
		var missing = new RegionalRoute(client, banked, HALLOW_START.destination);
		assertFalse(missing.hasDrakansMedallion());
		assertFalse(missing.extend(empty(), Set.of()).chains.contains(List.of(HOPE_TOME)));

		var access = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false,
			false, false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, false, 0, true);
		var withoutMedallion = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false);
		assertEquals(TasteOfHopeProgress.VER_SINHAZA,
			CheckpointPlanner.travelLeg(HALLOW_START.destination, HOPE_START.destination, access).arrival);
		assertEquals(HallowvaleProgress.LANDING,
			CheckpointPlanner.travelLeg(HALLOW_START.destination, HOPE_START.destination, withoutMedallion).arrival);
		assertNull(TasteOfHopeProgress.medallion(new WorldPoint(3150, 3750, 0), HOPE_START.destination));
	}

	@Test
	void vampyreSlayerRunsOnFreeWorldsAndUsesTheVarrockSupplyBudget()
	{
		statuses.put(VAMPYRE_SLAYER, 1);
		var emptyStock = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var free = new RegionalRoute(client, emptyStock, VAMP_START.destination, false);
		assertTrue(free.extend(empty(), Set.of()).chains.contains(List.of(VAMP_START, VAMP_GARLIC, VAMP_HARLOW, VAMP_FIGHT)));
		assertEquals(3, RegionalRoute.questPointsAt(VAMP_FIGHT));
		var pack = TripSupplies.regionalPack(emptyStock, VAMP_HARLOW, free);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 3));

		var supplied = new TripSupplies.Snapshot(List.of(stack(ItemID.BEER), stack(ItemID.HAMMER), stack(ItemID.GARLIC)),
			List.of(), Optional.empty(), true);
		statuses.put(VAMPYRE_SLAYER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_VAMPYRE_SLAYER.getId())).thenReturn(1);
		var ready = new RegionalRoute(client, supplied, VAMP_START.destination, false);
		assertTrue(ready.extend(empty(), Set.of()).chains.contains(List.of(VAMP_HARLOW, VAMP_FIGHT)));
		assertFalse(TripSupplies.regionalPack(supplied, VAMP_HARLOW, ready).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS));
	}

	@Test
	void vampyreSlayerWithAPreviousStakeResumesInTheBasementAndRecoversALostOne()
	{
		statuses.put(VAMPYRE_SLAYER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_VAMPYRE_SLAYER.getId())).thenReturn(2);
		var crypt = new WorldPoint(3078, 9776, 0);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.STAKE), stack(ItemID.HAMMER)),
			List.of(), Optional.empty(), false);
		var below = new RegionalRoute(client, supplies, crypt, false);
		assertEquals(VAMP_FIGHT, below.interiorStop(below.extend(empty(), Set.of()).chains));
		var replaced = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), false);
		assertTrue(new RegionalRoute(client, replaced, crypt, false).extend(empty(), Set.of())
			.chains.contains(List.of(VAMP_HARLOW, VAMP_FIGHT)));
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.STAKE))), false);
		var recover = new RegionalRoute(client, banked, VAMP_FIGHT.destination, false);
		assertTrue(TripSupplies.regionalPack(banked, VAMP_FIGHT, recover).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.STAKE && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(TripSupplies.regionalPack(banked, VAMP_FIGHT, recover).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.HAMMER));
	}

	@Test
	void sinsOfTheFatherForecastRequiresBothQuestsAndBaseLevels()
	{
		statuses.put(SINS_OF_THE_FATHER, 1);
		statuses.put(VAMPYRE_SLAYER, 1);
		statuses.put(A_TASTE_OF_HOPE, 1);
		when(client.getRealSkillLevel(Skill.ATTACK)).thenReturn(49);
		when(client.getRealSkillLevel(Skill.WOODCUTTING)).thenReturn(62);
		when(client.getSkillExperience(Skill.ATTACK)).thenReturn(Experience.getXpForLevel(50) - 1000);
		var route = new RegionalRoute(client, null, SIN_START.destination);
		var forecast = route.extend(empty(), Set.of());
		assertEquals(Set.of(HOPE_FINISH, VAMP_FIGHT), forecast.requires.get(SIN_START), () -> forecast.blocked.get(SIN_START));
		assertTrue(route.extend(empty(), Set.of(VAMP_FIGHT)).blocked.get(SIN_START).contains("Vampyre Slayer"));
		assertEquals(2, RegionalRoute.questPointsAt(SIN_FINISH));

		when(client.getRealSkillLevel(Skill.WOODCUTTING)).thenReturn(61);
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(63);
		when(client.getSkillExperience(Skill.WOODCUTTING)).thenReturn(Experience.getXpForLevel(61));
		assertTrue(new RegionalRoute(client, null, SIN_START.destination).extend(empty(), Set.of())
			.blocked.get(SIN_START).contains("base Woodcutting 62"));
	}

	@Test
	void sinsOfTheFatherPacksOnlyMissingClothingAndEightUnnotedLogs()
	{
		statuses.put(SINS_OF_THE_FATHER, 0);
		int quest = QuestVarbits.QUEST_SINS_OF_THE_FATHER.getId();
		when(client.getVarbitValue(quest)).thenReturn(72);
		var outfit = new TripSupplies.Snapshot(List.of(stack(ItemID.VYRE_TORSO)),
			List.of(stack(ItemID.VYRE_LEGS)), Optional.empty(), true);
		var disguise = new RegionalRoute(client, outfit, SIN_DISGUISE.destination);
		assertTrue(TripSupplies.regionalPack(outfit, SIN_DISGUISE, disguise).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 650));

		when(client.getVarbitValue(quest)).thenReturn(114);
		var materials = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.BLISTERWOOD_LOGS, 2, false),
			new TripSupplies.Stack(ItemID.BLISTERWOOD_LOGS, 80, true)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.BLISTERWOOD_LOGS, 6, false))), true);
		var logs = new RegionalRoute(client, materials, SIN_VERTIDA.destination);
		assertTrue(TripSupplies.regionalPack(materials, SIN_VERTIDA, logs).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.BLISTERWOOD_LOGS && entry.getQuantity() == 6
				&& entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void sinsOfTheFatherResumesFlailCraftingAndRecognisesTheInstancedFight()
	{
		statuses.put(SINS_OF_THE_FATHER, 0);
		int quest = QuestVarbits.QUEST_SINS_OF_THE_FATHER.getId();
		when(client.getVarbitValue(quest)).thenReturn(118);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		var mounted = new TripSupplies.Snapshot(List.of(stack(ItemID.SILVER_SICKLE_RUBY)), List.of(),
			Optional.of(List.of(stack(ItemID.POH_TABLET_ENCHANTRUBY))), false);
		var enchant = new RegionalRoute(client, mounted, SIN_VERTIDA.destination);
		assertTrue(enchant.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == SIN_ENCHANT));
		assertTrue(TripSupplies.regionalPack(mounted, SIN_ENCHANT, enchant).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.POH_TABLET_ENCHANTRUBY && entry.getAction() == TripSupplies.Action.WITHDRAW));

		var carved = new TripSupplies.Snapshot(List.of(stack(ItemID.BLISTERWOOD_SICKLE)),
			List.of(stack(ItemID.IVANDIS_FLAIL)), Optional.empty(), false);
		assertTrue(new RegionalRoute(client, carved, SIN_VERTIDA.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == SIN_FLAIL));

		when(client.getVarbitValue(quest)).thenReturn(130);
		WorldPoint fight = new WorldPoint(3567, 3358, 0);
		var surface = new RegionalRoute(client, null, fight);
		assertNull(surface.interiorStop(surface.extend(empty(), Set.of()).chains));
		when(client.isInInstancedRegion()).thenReturn(true);
		var live = new RegionalRoute(client, null, fight);
		assertEquals(SIN_VANSTROM, live.interiorStop(live.extend(empty(), Set.of()).chains));
	}

	@Test
	void sinsOfTheFatherRoutesTheGraveyardBoatAndGatesTheDarkmeyerDestination()
	{
		var access = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false);
		assertEquals(SinsProgress.GRAVE_DOCK,
			CheckpointPlanner.travelLeg(SIN_BOATHOUSE.destination, SIN_GRAVE_REPORT.destination, access).arrival);
		assertEquals(SIN_GRAVE_BOAT.destination,
			CheckpointPlanner.travelLeg(SIN_GRAVE_REPORT.destination, SIN_BOATHOUSE.destination, access).arrival);

		var ver = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false,
			false, false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, false, 0, true, false);
		var darkmeyer = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false,
			false, false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, false, 0, true, true);
		assertNotEquals(TasteOfHopeProgress.DARKMEYER_ARRIVAL,
			CheckpointPlanner.travelLeg(SIN_BOATHOUSE.destination, SIN_LOGS.destination, ver).arrival);
		assertEquals(TasteOfHopeProgress.DARKMEYER_ARRIVAL,
			CheckpointPlanner.travelLeg(SIN_BOATHOUSE.destination, SIN_LOGS.destination, darkmeyer).arrival);
	}

	@Test
	void nightAtTheTheatreForecastUsesTasteOfHopeAndKeepsEarlierInvestigationForPriorClears()
	{
		statuses.put(A_TASTE_OF_HOPE, 1);
		statuses.put(A_NIGHT_AT_THE_THEATRE, 1);
		when(client.getVarpValue(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_HARD)).thenReturn(1);
		var plan = new RegionalRoute(client, null, NIGHT_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(HOPE_FINISH), plan.requires.get(NIGHT_START));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.containsAll(List.of(NIGHT_START, NIGHT_EGGS, NIGHT_HESPORI,
			NIGHT_RECOGNISE_CLEAR, NIGHT_FINISH)) && !chain.contains(NIGHT_RAID)));
		assertEquals(2, RegionalRoute.questPointsAt(NIGHT_FINISH));
	}

	@Test
	void nightAtTheTheatreRestoresMissingInvestigationItemsFromTheirSource()
	{
		statuses.put(A_NIGHT_AT_THE_THEATRE, 0);
		int quest = QuestVarbits.QUEST_A_NIGHT_AT_THE_THEATRE.getId();
		var missing = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		when(client.getVarbitValue(quest)).thenReturn(14);
		var crypt = new RegionalRoute(client, missing, NIGHT_START.destination).extend(empty(), Set.of());
		assertTrue(crypt.chains.stream().anyMatch(chain -> chain.get(0) == NIGHT_COFFIN));

		when(client.getVarbitValue(quest)).thenReturn(30);
		assertTrue(new RegionalRoute(client, missing, NIGHT_ACID.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == NIGHT_ACID));
		var acid = new TripSupplies.Snapshot(List.of(stack(ItemID.TOBQUEST_ACID)), List.of(), Optional.empty(), true, false);
		when(client.getVarbitValue(VarbitID.TOBQUEST_IN_INSTANCED_CAVE)).thenReturn(1);
		var cave = new RegionalRoute(client, acid, NIGHT_EGGS.destination);
		assertEquals(NIGHT_EGGS, cave.interiorStop(cave.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(quest)).thenReturn(46);
		var bark = new RegionalRoute(client, missing, NIGHT_BARK.destination);
		assertEquals(NIGHT_BARK, bark.interiorStop(bark.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(quest)).thenReturn(24);
		var note = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.TOBQUEST_NOTE))), false);
		var reading = new RegionalRoute(client, note, SIN_PATER.destination);
		assertTrue(reading.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == NIGHT_READ_NOTE));
		assertTrue(RegionalRoute.inventoryAction(NIGHT_READ_NOTE));
		assertTrue(TripSupplies.regionalPack(note, NIGHT_READ_NOTE, reading).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.TOBQUEST_NOTE && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void nightAtTheTheatreKeepsRaidEntrySpectatingAndPriorClearDistinct()
	{
		statuses.put(A_NIGHT_AT_THE_THEATRE, 0);
		int quest = QuestVarbits.QUEST_A_NIGHT_AT_THE_THEATRE.getId();
		when(client.getVarbitValue(quest)).thenReturn(54);
		var lobby = new RegionalRoute(client, null, NIGHT_RAID.destination).extend(empty(), Set.of());
		assertTrue(lobby.chains.stream().anyMatch(chain -> chain.get(0) == NIGHT_RAID
			&& chain.containsAll(List.of(NIGHT_MAIDEN, NIGHT_BLOAT, NIGHT_NYLOCAS, NIGHT_SOTETSEG, NIGHT_XARPUS, NIGHT_VERZIK))));

		when(client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS)).thenReturn(2);
		var corridor = new RegionalRoute(client, null, new WorldPoint(3200, 4300, 0));
		assertEquals(NIGHT_RAID_CONTINUE, corridor.interiorStop(corridor.extend(empty(), Set.of()).chains));
		assertEquals(NIGHT_XARPUS, TheatreProgress.roomFor("Xarpus"));
		assertNull(TheatreProgress.roomFor("Citizen"));

		var world = mock(net.runelite.api.WorldView.class, RETURNS_DEEP_STUBS);
		var bloat = mock(net.runelite.api.NPC.class);
		when(bloat.getName()).thenReturn("Pestilent Bloat");
		when(bloat.getWorldLocation()).thenReturn(new WorldPoint(3203, 4302, 0));
		var xarpus = mock(net.runelite.api.NPC.class);
		when(xarpus.getName()).thenReturn("Xarpus");
		when(xarpus.getWorldLocation()).thenReturn(new WorldPoint(3240, 4300, 0));
		when(world.npcs().iterator()).thenAnswer(call -> List.of(xarpus, bloat).iterator());
		when(client.getTopLevelWorldView()).thenReturn(world);
		var active = new RegionalRoute(client, null, new WorldPoint(3200, 4300, 0));
		assertEquals(NIGHT_BLOAT, active.interiorStop(active.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS)).thenReturn(3);
		var spectator = new RegionalRoute(client, null, null);
		assertTrue(spectator.extend(empty(), Set.of()).chains.contains(List.of(NIGHT_SPECTATE, NIGHT_FINISH)));

		when(client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS)).thenReturn(0);
		when(client.getVarpValue(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_STORY)).thenReturn(1);
		assertTrue(new RegionalRoute(client, null, NIGHT_RAID.destination).extend(empty(), Set.of())
			.chains.contains(List.of(NIGHT_RECOGNISE_CLEAR, NIGHT_FINISH)));

		when(client.getVarbitValue(quest)).thenReturn(80);
		when(client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS)).thenReturn(2);
		assertTrue(new RegionalRoute(client, null, null).extend(empty(), Set.of())
			.chains.contains(List.of(NIGHT_CHEST, NIGHT_FINISH)));
	}

	@Test
	void nightAtTheTheatreAcceptsDiaryLegsAndTheUpgradedFlail()
	{
		var outfit = new TripSupplies.Snapshot(List.of(stack(ItemID.POH_SAW)),
			List.of(stack(ItemID.MORYTANIA_LEGS_HARD), stack(ItemID.BLISTERWOOD_FLAIL)), Optional.empty(), false);
		var region = new RegionalRoute(client, outfit, NIGHT_START.destination);
		var crypt = TripSupplies.regionalPack(outfit, NIGHT_CRYPT, region);
		assertFalse(crypt.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.IVANDIS_FLAIL));
		var grotto = TripSupplies.regionalPack(outfit, NIGHT_GROTTO, region);
		assertFalse(grotto.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.AMULET_OF_GHOSTSPEAK));
	}

	@Test
	void nightAtTheTheatreUsesTheHeldLampCountAndUnboostedEligibleSkills()
	{
		statuses.put(A_NIGHT_AT_THE_THEATRE, 2);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(49);
		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(60);
		when(client.getRealSkillLevel(Skill.RANGED)).thenReturn(50);
		when(client.getBoostedSkillLevel(Skill.ATTACK)).thenReturn(55);
		var lamps = new TripSupplies.Snapshot(List.of(stack(ItemID.TOBQUEST_LAMP), stack(ItemID.TOBQUEST_LAMP)),
			List.of(), Optional.empty(), true);
		var region = new RegionalRoute(client, lamps, NIGHT_FINISH.destination);
		assertTrue(region.extend(empty(), Set.of()).chains.contains(List.of(NIGHT_LAMPS)));
		assertEquals(List.of(Skill.RANGED), region.theatre.lampSkills);
		assertTrue(TripSupplies.regionalPack(lamps, NIGHT_LAMPS, region).instructions.get(0).contains("2"));
		var spent = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		assertFalse(new RegionalRoute(client, spent, NIGHT_FINISH.destination).extend(empty(), Set.of())
			.chains.contains(List.of(NIGHT_LAMPS)));
	}

	@Test
	void curseStartsAfterTheTwoItemUnlocksAndWaitsForTheObservedRoute()
	{
		statuses.put(CURSE_OF_THE_EMPTY_LORD, 1);
		statuses.put(DESERT_TREASURE, 0);
		statuses.put(THE_RESTLESS_GHOST, 1);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(11);
		var forecast = new RegionalRoute(client, null, CURSE_VALDEZ.destination).extend(empty(), Set.of());
		assertEquals(Set.of(DT1_SHADOW_RING, REST_AMULET), forecast.requires.get(CURSE_VALDEZ));
		assertTrue(forecast.chains.contains(List.of(CURSE_VALDEZ)));
		assertTrue(forecast.chains.stream().flatMap(List::stream).filter(stop -> stop.quest == CURSE_OF_THE_EMPTY_LORD)
			.allMatch(stop -> stop == CURSE_VALDEZ));
	}

	@Test
	void curseUsesTheAssignedShipwreckRouteAndRequiresAnActualAmuletForEntrana()
	{
		statuses.put(CURSE_OF_THE_EMPTY_LORD, 0);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST_RANDOMISER)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST1_BACKSTORY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST2_BACKSTORY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST3_BACKSTORY)).thenReturn(1);
		var ultimate = new TripSupplies.Snapshot(List.of(stack(ItemID.SECRET_GHOST_TOP)),
			List.of(stack(ItemID.FD_RING_VISIBILITY), stack(ItemID.MORYTANIA_LEGS_MEDIUM)), Optional.empty(), true, false);
		var route = new RegionalRoute(client, ultimate, CURSE_SAIL.destination);
		var plan = route.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(CURSE_AMULET)));
		assertEquals(Set.of(CURSE_AMULET), plan.requires.get(CURSE_SAIL));
		assertTrue(plan.chains.contains(List.of(CURSE_SAIL, CURSE_LENNISSA_ENTRANA, CURSE_RETURN,
			CURSE_DHALAK_TOWER, CURSE_VIGGORA_CASTLE, CURSE_RECLAIM)));
		var crossing = TripSupplies.regionalPack(ultimate, CURSE_SAIL, route);
		assertTrue(crossing.withdrawals.isEmpty());
		assertTrue(crossing.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.AMULET_OF_GHOSTSPEAK
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		assertTrue(crossing.instructions.stream().anyMatch(line -> line.contains("Leave the ghostly robe top")));
	}

	@Test
	void curseMonasteryUsesBasePrayerAndThePlannerObservesAnAlternateCrossing()
	{
		statuses.put(CURSE_OF_THE_EMPTY_LORD, 0);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST_RANDOMISER)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST1_BACKSTORY)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(30);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(35);
		when(client.getSkillExperience(Skill.PRAYER)).thenReturn(Experience.getXpForLevel(30));
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.RING_OF_SHADOWS_UNCHARGED),
			stack(ItemID.AMULET_OF_GHOSTSPEAK_ENCHANTED)), List.of(), Optional.empty(), false);
		var route = new RegionalRoute(client, items, CURSE_RENNARD_BANDITS.destination);
		var locked = route.extend(empty(), Set.of());
		assertTrue(locked.chains.contains(List.of(CURSE_RENNARD_BANDITS, CURSE_KHARRIM_GRAVEYARD, CURSE_LENNISSA_SARIM)));
		assertTrue(locked.blocked.get(CURSE_DHALAK_MONASTERY).contains("base Prayer 31"));

		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(31);
		var unlocked = new RegionalRoute(client, items, CURSE_RENNARD_BANDITS.destination).extend(empty(), Set.of());
		assertTrue(unlocked.chains.contains(List.of(CURSE_RENNARD_BANDITS, CURSE_KHARRIM_GRAVEYARD,
			CURSE_LENNISSA_SARIM, CURSE_DHALAK_MONASTERY, CURSE_VIGGORA_SLAYER)));

		when(client.getVarbitValue(VarbitID.SECRET_GHOST_RANDOMISER)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST2_BACKSTORY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST3_BACKSTORY)).thenReturn(1);
		var entrana = new RegionalRoute(client, items, SandProgress.ENTRANA_DOCK);
		assertEquals(CURSE_LENNISSA_ENTRANA, entrana.interiorStop(entrana.extend(empty(), Set.of()).chains));
	}

	@Test
	void curseUsesTheLavaMazeLoadoutOnlyOnItsAssignedPathAndResumesUnderground()
	{
		statuses.put(CURSE_OF_THE_EMPTY_LORD, 0);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST_RANDOMISER)).thenReturn(3);
		var items = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.FD_RING_VISIBILITY),
			stack(ItemID.MORYTANIA_LEGS_ELITE)), Optional.of(List.of(stack(ItemID.KNIFE))), true);
		var route = new RegionalRoute(client, items, CURSE_RENNARD_DESERT.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.contains(List.of(CURSE_VALDEZ, CURSE_RENNARD_DESERT,
			CURSE_KHARRIM_MAZE, CURSE_LENNISSA_GNOMES, CURSE_DHALAK_PARTY, CURSE_VIGGORA_DUNGEON)));
		assertEquals(List.of("Withdraw 1 × knife (unnoted)"), TripSupplies.regionalPack(items, CURSE_KHARRIM_MAZE, route).withdrawals);
		assertTrue(TripSupplies.regionalPack(items, CURSE_KHARRIM_ALTAR, route).entries.isEmpty());

		when(client.getVarbitValue(VarbitID.SECRET_GHOST1_BACKSTORY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST2_BACKSTORY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST3_BACKSTORY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST4_BACKSTORY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST5_BACKSTORY)).thenReturn(1);
		var inside = new RegionalRoute(client, items, CURSE_VIGGORA_DUNGEON.destination);
		assertEquals(CURSE_VIGGORA_DUNGEON, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void curseRecoversLostAccessItemsAndRobesWithoutReplayingTheMiniquest()
	{
		statuses.put(THE_GENERALS_SHADOW, 1);
		var kit = new TripSupplies.Snapshot(List.of(stack(ItemID.SECRET_GHOST_BOOTS)), List.of(),
			Optional.of(List.of(stack(ItemID.SECRET_GHOST_GLOVES))), false);
		var region = new RegionalRoute(client, kit, CURSE_VALDEZ.destination);
		var plan = region.extend(empty(), Set.of());
		assertTrue(plan.chains.containsAll(List.of(List.of(CURSE_RING), List.of(CURSE_AMULET), List.of(CURSE_RECLAIM))));
		assertEquals(Set.of(CURSE_RING, CURSE_AMULET), plan.requires.get(CURSE_RECLAIM));
		var recovery = TripSupplies.regionalPack(kit, CURSE_RECLAIM, region);
		assertEquals(List.of("Withdraw 1 × ghostly gloves (unnoted)"), recovery.withdrawals);
		assertEquals(6, recovery.leaveFree);
		var unknown = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var closedBank = new RegionalRoute(client, unknown, CURSE_VALDEZ.destination);
		assertEquals(Set.of(CURSE_RING, CURSE_AMULET), closedBank.extend(empty(), Set.of()).requires.get(CURSE_RECLAIM));
		assertTrue(TripSupplies.regionalPack(unknown, CURSE_RECLAIM, closedBank).instructions.stream()
			.anyMatch(line -> line.contains("unobserved pieces")));
		assertEquals(0, RegionalRoute.questPointsAt(CURSE_VIGGORA_CASTLE));
		assertTrue(RegionalRoute.rewards(CURSE_OF_THE_EMPTY_LORD).isEmpty());
	}

	@Test
	void barcrawlSchedulesOnlyUnsignedPubsAndProjectsTheOutpostHandIn()
	{
		statuses.put(ALFRED_GRIMHANDS_BARCRAWL, 0);
		statuses.put(HORROR_FROM_THE_DEEP, 1);
		int card = 1;
		for (int bit = 3; bit <= 12; bit++) if (bit != 6 && bit != 8) card |= 1 << bit;
		when(client.getVarpValue(VarPlayerID.BARCRAWL)).thenReturn(card);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.BARCRAWL_CARD)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, stock, BC_DRAGON_INN.destination);
		var plan = model.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(BC_DRAGON_INN)));
		assertTrue(plan.chains.contains(List.of(BC_FORESTERS)));
		assertFalse(plan.chains.stream().anyMatch(c -> c.contains(BC_BLUE_MOON)));
		assertEquals(Set.of(BC_DRAGON_INN, BC_FORESTERS), plan.requires.get(BC_FINISH));
		assertEquals(Set.of(BC_FINISH), plan.requires.get(HFD_START));
		assertEquals(30, model.barcrawl.remainingCost());
		var pack = TripSupplies.regionalPack(stock, BC_DRAGON_INN, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.COINS && e.getQuantity() == 12));
		assertTrue(model.extend(empty(), Set.of(BC_DRAGON_INN)).blocked.get(HFD_START).contains("Barcrawl"));
	}

	@Test
	void barcrawlPreservesTheObservedSignaturesUntilLossIsConfirmed()
	{
		statuses.put(ALFRED_GRIMHANDS_BARCRAWL, 0);
		when(client.getVarpValue(VarPlayerID.BARCRAWL)).thenReturn(1 | (1 << 3));
		var unknown = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var knownLost = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), false);
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.BARCRAWL_CARD))), false);
		var previous = new RegionalRoute(client, unknown, BC_START.destination);
		assertEquals(158, previous.barcrawl.remainingCost());
		assertEquals(BC_REPLACE, previous.barcrawl.remaining().get(0));
		var lost = new RegionalRoute(client, knownLost, BC_START.destination);
		assertEquals(208, lost.barcrawl.remainingCost());
		assertEquals(Set.of(BC_REPLACE), lost.extend(empty(), Set.of()).requires.get(BC_BLUE_MOON));
		var ready = new RegionalRoute(client, banked, BC_START.destination);
		assertFalse(ready.barcrawl.remaining().contains(BC_REPLACE));
		assertTrue(TripSupplies.regionalPack(banked, BC_DRAGON_INN, ready).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.BARCRAWL_CARD && e.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void barcrawlUsesAChargedNecklaceAndTheLighthouseFairyRing()
	{
		var stock = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.NECKLACE_OF_MINIGAMES_8)), Optional.empty(), true);
		assertEquals(BarcrawlProgress.OUTPOST_LANDING, BarcrawlProgress.outpostJourney(BC_DRAGON_INN.destination, stock).arrival);
		assertNull(BarcrawlProgress.outpostJourney(BC_START.destination, stock));
		var ring = FairyTravel.best(FairyTravel.SHED, HFD_START.destination, new FairyTravel.Access(true, true, false, false));
		assertNotNull(ring);
		assertTrue(ring.instruction.contains("ALP"));
	}

	@Test
	void horrorResumesOneBridgeSideAndChecksTheAgilityBoostAtTheOutpost()
	{
		statuses.put(HORROR_FROM_THE_DEEP, 0);
		when(client.getVarbitValue(VarbitID.HORRORQUEST)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HORRORBRIDGELEFT)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(33);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(34);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.HAMMER)), List.of(), Optional.of(List.of()), true);
		var model = new RegionalRoute(client, stock, HFD_BRIDGE_E.destination);
		var plan = model.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(HFD_BRIDGE_E)));
		assertTrue(plan.blocked.get(HFD_KEY).contains("Agility 35"));
		var pack = TripSupplies.regionalPack(stock, HFD_BRIDGE_E, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.NAILS && e.getQuantity() == 30));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.WOODPLANK && e.getQuantity() == 1));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(35);
		assertFalse(new RegionalRoute(client, stock, HFD_BRIDGE_E.destination).extend(empty(), Set.of()).blocked.containsKey(HFD_KEY));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(34);
		assertFalse(new RegionalRoute(client, stock, HFD_KEY.destination).extend(empty(), Set.of()).blocked.containsKey(HFD_KEY));
	}

	@Test
	void horrorDoesNotPackInstalledLampPartsOrRunesAlreadyGivenToTheWall()
	{
		statuses.put(HORROR_FROM_THE_DEEP, 0);
		when(client.getVarbitValue(VarbitID.HORRORQUEST)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HORRORTAR)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HORRORLIGHT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HORRORAIR)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HORRORWATER)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HORRORSWORD)).thenReturn(1);
		var stock = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.STAFF_OF_EARTH)), Optional.empty(), true);
		var model = new RegionalRoute(client, stock, HFD_GLASS.destination);
		assertEquals(HFD_GLASS, model.interiorStop(model.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(stock, HFD_GLASS, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.MOLTEN_GLASS));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.EARTHRUNE && e.getQuantity() == 1));
		assertFalse(pack.entries.stream().anyMatch(e -> Set.of(ItemID.SWAMP_TAR, ItemID.TINDERBOX, ItemID.AIRRUNE,
			ItemID.WATERRUNE, ItemID.BRONZE_SWORD).contains(e.getItemId())));
	}

	@Test
	void horrorRewardsAreAtTheMotherAndCasketChoiceRemainsAvailable()
	{
		statuses.put(HORROR_FROM_THE_DEEP, 2);
		var casket = new TripSupplies.Snapshot(List.of(stack(ItemID.HORROR_CASKET)), List.of(), Optional.empty(), false);
		var plan = new RegionalRoute(client, casket, HFD_ENTER.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(HFD_BOOK)));
		assertFalse(RegionalRoute.inventoryAction(HFD_BOOK));
		assertTrue(RegionalRoute.plannerGuidance(HFD_BOOK));
		var inside = new RegionalRoute(client, casket, HFD_MOTHER.destination);
		assertEquals(HFD_BOOK, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
		assertEquals(HFD_ENTER.destination, LighthouseProgress.surface(HFD_BOOK.destination));
		assertEquals(2, RegionalRoute.questPointsAt(HFD_MOTHER));
		assertEquals(0, RegionalRoute.questPointsAt(HFD_BOOK));
		assertEquals(Map.of(Skill.MAGIC, 4662, Skill.STRENGTH, 4662, Skill.RANGED, 4662), RegionalRoute.rewards(HORROR_FROM_THE_DEEP));
	}

	@Test
	void comparesLighthouseBookAndRemainingScorpionsAgainstBothQuestOrders()
	{
		statuses.put(SCORPION_CATCHER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_SCORPION_CATCHER.getId())).thenReturn(2);
		var start = ScorpionProgress.TAVERLEY;
		var finish = SCR_FINISH.destination;
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.HORROR_CASKET), stack(ItemID.SCORPIONCAGEA)),
			List.of(), Optional.empty(), true);
		var regional = new RegionalRoute(client, items, start);
		var plan = regional.extend(empty(), Set.of());
		var objectives = Set.of(HFD_BOOK, SCR_OUTPOST, SCR_MONASTERY, SCR_FINISH);
		var chains = plan.chains.stream().filter(chain -> objectives.contains(chain.get(0)))
			.collect(java.util.stream.Collectors.toList());
		var captures = Set.of(SCR_MONASTERY, SCR_OUTPOST);
		assertEquals(captures, plan.requires.get(SCR_FINISH));
		assertEquals(4, chains.size());

		// Compare the same work from Taverley to Thormac, keeping each scorpion order available.
		var woven = CheckpointPlanner.plan(chains, start, items, 0, 0, false, false,
			null, null, null, null, null, null, regional, Map.of(SCR_FINISH, Set.of(HFD_BOOK, SCR_OUTPOST, SCR_MONASTERY)));
		var bookFirst = CheckpointPlanner.plan(chains, start, items, 0, 0, false, false,
			null, null, null, null, null, null, regional, Map.of(SCR_FINISH, captures,
				SCR_OUTPOST, Set.of(HFD_BOOK), SCR_MONASTERY, Set.of(HFD_BOOK)));
		var cageFirst = CheckpointPlanner.plan(chains, start, items, 0, 0, false, false,
			null, null, null, null, null, null, regional, Map.of(SCR_FINISH, captures, HFD_BOOK, Set.of(SCR_FINISH)));
		for (var route : List.of(woven, bookFirst, cageFirst))
		{
			assertEquals(objectives, Set.copyOf(route.stops));
			assertTrue(route.stops.indexOf(SCR_FINISH) > route.stops.indexOf(SCR_OUTPOST));
			assertTrue(route.stops.indexOf(SCR_FINISH) > route.stops.indexOf(SCR_MONASTERY));
			assertEquals(woven.preparation, route.preparation);
			assertEquals(0, route.bankVisits);
		}
		assertEquals(finish, woven.position);
		assertEquals(finish, bookFirst.position);
		var access = CheckpointPlanner.observeTravel(null, null, regional, false).project(cageFirst.visited, true);
		int cageFirstWithReturn = cageFirst.travel + CheckpointPlanner.distance(cageFirst.position, finish, access);
		assertTrue(woven.travel < Math.min(bookFirst.travel, cageFirstWithReturn),
			() -> "Woven " + woven.travel + ", book first " + bookFirst.travel + ", cage first " + cageFirstWithReturn);
		System.out.printf("Lighthouse comparison: %d woven, %d book first and %d cage first (including return); "
				+ "%d preparation, 0 bank visits and 0 training in each route%n",
			woven.travel, bookFirst.travel, cageFirstWithReturn, woven.preparation);
	}

	@Test
	void feastRescuesHaveIndependentProgressAndDoNotRepeatObservedHandIns()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_DWARF_QUEST)).thenReturn(50);
		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(35);
		when(client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(110);
		when(client.getVarbitValue(VarbitID._100GUIDE_PROG)).thenReturn(5);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_DWARF_COOL_ROCKCAKE),
			stack(ItemID._100GOBLIN_COMPROMISE_MUSH)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, RFD_G_FINISH.destination);
		var plan = model.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(RFD_D_FINISH)));
		assertTrue(plan.chains.contains(List.of(RFD_G_FINISH)));
		assertTrue(plan.chains.stream().flatMap(List::stream)
			.noneMatch(stop -> stop.quest == RFD_P_INSPECT.quest || stop.quest == RFD_L_INSPECT.quest));

		var lost = new TripSupplies.Snapshot(List.of(stack(ItemID._100GOBLIN_SOGGY_BREAD),
			stack(ItemID._100GOBLIN_DYED_ORANGES)), List.of(), Optional.empty(), true);
		var recovery = new RegionalRoute(client, lost, RFD_G_SLOP.destination).extend(empty(), Set.of());
		assertTrue(recovery.chains.contains(List.of(RFD_G_BAIT, RFD_G_SLOP, RFD_G_FINISH)));
	}

	@Test
	void feastRescuesPlanFromRawCakesAndRespectTheObservedCookingBoost()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_DAVE_MAIN)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_DWARF_QUEST)).thenReturn(60);
		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(40);
		when(client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(100);
		when(client.getVarbitValue(VarbitID._100GUIDE_PROG)).thenReturn(3);
		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(38);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(40);
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(Experience.getXpForLevel(38));
		var raw = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_PIRATE_RAW_FISHCAKE),
			stack(ItemID._100GUIDE_GUIDECAKE_UNCOOKED)), List.of(), Optional.empty(), true);
		var boosted = new RegionalRoute(client, raw, RFD_L_BAKE.destination).extend(empty(), Set.of());
		assertTrue(boosted.chains.contains(List.of(RFD_P_BAKE, RFD_P_FINISH)));
		assertTrue(boosted.chains.contains(List.of(RFD_L_BAKE, RFD_L_FINISH)));

		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(38);
		var expired = new RegionalRoute(client, raw, RFD_L_BAKE.destination).extend(empty(), Set.of());
		assertTrue(expired.blocked.get(RFD_L_BAKE).contains("Cooking 40"));
		assertTrue(expired.chains.contains(List.of(RFD_P_BAKE, RFD_P_FINISH)));

		var enchanted = new TripSupplies.Snapshot(List.of(stack(ItemID._100GUIDE_EGG), stack(ItemID._100GUIDE_BUCKET_MILK),
			stack(ItemID._100GUIDE_POT_FLOUR), stack(ItemID.CAKE_TIN)), List.of(), Optional.empty(), true);
		var beforeMix = new RegionalRoute(client, enchanted, RFD_L_TRAILBORN.destination).extend(empty(), Set.of());
		assertTrue(beforeMix.blocked.get(RFD_L_MIX).contains("Cooking 40"));
	}

	@Test
	void mountainDwarfPacksTheCakeSuppliesBeforeEnteringTheTunnel()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_DWARF_QUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.HUNDRED_DWARF_BEER)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.LEATHER_GLOVES)), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.HUNDRED_DWARF_ASGARNIAN_ALE, 2, false),
			new TripSupplies.Stack(ItemID.COINS, 110, false), stack(ItemID.ICE_GLOVES))), true);
		var model = new RegionalRoute(client, supplies, RFD_D_ROHAK.destination);
		var ales = TripSupplies.regionalPack(supplies, RFD_D_ALES, model);
		assertTrue(ales.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.HUNDRED_DWARF_ASGARNIAN_ALE
			&& entry.getQuantity() == 2 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var pack = TripSupplies.regionalPack(supplies, RFD_D_ROHAK, model);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS
			&& entry.getQuantity() == 100 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ICE_GLOVES
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.EGG
			&& entry.getAction() == TripSupplies.Action.BUY));
	}

	@Test
	void goblinRescuePacksTheRemainingMealBeforeVisitingMudknuckles()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(5);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.GNOME_SPICE), stack(ItemID.BLUEDYE)),
			List.of(), Optional.of(List.of(stack(ItemID._100GOBLIN_SOGGY_BREAD), stack(ItemID.ORANGE_SLICES))), true);
		var model = new RegionalRoute(client, supplies, RFD_G_CHEF.destination);
		var pack = TripSupplies.regionalPack(supplies, RFD_G_CHEF, model);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.CHARCOAL));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID._100GOBLIN_SOGGY_BREAD
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ORANGE_SLICES
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.FISHING_BAIT));
		assertFalse(pack.entries.stream().anyMatch(entry -> Set.of(ItemID.BREAD, ItemID.BUCKET_WATER, ItemID.ORANGE,
			ItemID.KNIFE).contains(entry.getItemId())));

		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(30);
		var requested = new RegionalRoute(client, supplies, RFD_G_REQUEST.destination);
		assertEquals(30, requested.progress(RFD_G_ORANGE));
		assertFalse(TripSupplies.regionalPack(supplies, RFD_G_ORANGE, requested).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.CHARCOAL));
	}

	@Test
	void lumbridgeGuidePacksTheRemainingQuizIngredientsAndTinTogether()
	{
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID._100GUIDE_PROG)).thenReturn(2);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.BUCKET_MILK)), List.of(),
			Optional.of(List.of(stack(ItemID._100GUIDE_EGG), stack(ItemID.CAKE_TIN))), true);
		var route = new RegionalRoute(client, bag, RFD_L_TRAILBORN.destination);
		var pack = TripSupplies.regionalPack(bag, RFD_L_MILK, route);
		assertEquals(List.of(ItemID._100GUIDE_EGG, ItemID.BUCKET_MILK, ItemID.POT_FLOUR, ItemID.CAKE_TIN),
			pack.entries.stream().map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID._100GUIDE_EGG
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.POT_FLOUR
			&& entry.getAction() == TripSupplies.Action.BUY));
	}

	@Test
	void feastPirateUsesTheUnderwaterSceneAndResumesFromTheMudskipperHides()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(50);
		when(client.getVarbitValue(VarbitID.HUNDRED_PIRATE_ROCKS)).thenReturn(5);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_PIRATE_KELP),
			stack(ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE), stack(ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE),
			stack(ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE), stack(ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE),
			stack(ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, RFD_P_HIDES.destination);
		var route = model.extend(empty(), Set.of()).chains.stream()
			.filter(chain -> chain.contains(RFD_P_FINISH)).findFirst().orElseThrow();
		assertEquals(RFD_P_REPORT, route.get(0));
		assertFalse(route.contains(RFD_P_DIVE));
		assertFalse(route.contains(RFD_P_HIDES));
		assertFalse(route.contains(RFD_P_ROCKS));
		assertTrue(model.feastRescue.insideFor(RFD_P_REPORT));
		assertFalse(model.feastRescue.insideFor(RFD_P_FINISH));
	}

	@Test
	void feastPirateRequestsOnlyTheRemainingUnderwaterRocks()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(50);
		when(client.getVarbitValue(VarbitID.HUNDRED_PIRATE_ROCKS)).thenReturn(3);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_PIRATE_KELP)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, RFD_P_ROCKS.destination);
		assertTrue(model.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == RFD_P_ROCKS && chain.contains(RFD_P_CAVE)));
		var pack = TripSupplies.regionalPack(bag, RFD_P_ROCKS, model);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.HUNDRED_PIRATE_ROCK
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 2));
	}

	@Test
	void feastPirateRequestsGrindingToolWhenAllRawIngredientsAreCarried()
	{
		var raw = new TripSupplies.Snapshot(List.of(stack(ItemID.RAW_COD), stack(ItemID.HUNDRED_PIRATE_KELP),
			stack(ItemID.HUNDRED_PIRATE_GIANT_CRAB_MEAT), stack(ItemID.HUNDRED_PIRATE_BREADCRUMBS)),
			List.of(), Optional.empty(), true);
		var prepared = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_PIRATE_GROUND_COD),
			stack(ItemID.HUNDRED_PIRATE_GROUND_KELP), stack(ItemID.HUNDRED_PIRATE_GROUND_GIANT_CRAB_MEAT),
			stack(ItemID.HUNDRED_PIRATE_BREADCRUMBS)), List.of(), Optional.empty(), true);
		var location = RFD_P_RECIPE.destination;
		var rawPack = TripSupplies.regionalPack(raw, RFD_P_RECIPE, new RegionalRoute(client, raw, location));
		assertTrue(rawPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.PESTLE_AND_MORTAR
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		var preparedPack = TripSupplies.regionalPack(prepared, RFD_P_RECIPE, new RegionalRoute(client, prepared, location));
		assertFalse(preparedPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.PESTLE_AND_MORTAR));
	}

	@Test
	void feastDaveRequiresApprovalBeforeReturningToTheBanquet()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_DAVE_MAIN)).thenReturn(3);
		var stew = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_DAVE_STEW)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, stew, RFD_E_TEST.destination);
		var plan = model.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(RFD_E_APPROVE, RFD_E_FINISH)));
		when(client.getVarbitValue(VarbitID.HUNDRED_DAVE_MAIN)).thenReturn(4);
		assertTrue(new RegionalRoute(client, stew, RFD_E_TEST.destination).extend(empty(), Set.of())
			.chains.contains(List.of(RFD_E_FINISH)));
		assertTrue(new RegionalRoute(client, null, RFD_E_FINISH.destination).extend(empty(), Set.of())
			.chains.contains(List.of(RFD_E_SPICES, RFD_E_TEST, RFD_E_APPROVE, RFD_E_FINISH)));
	}

	@Test
	void feastDavePacksEnoughBankedDosesWithoutReplacingAnAvailableCat()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_DAVE_MAIN)).thenReturn(3);
		var bank = List.of(stack(ItemID.KITTENOBJECT), stack(ItemID.HUNDRED_DAVE_SPICE_RED_4),
			stack(ItemID.HUNDRED_DAVE_SPICE_RED_2), stack(ItemID.HUNDRED_DAVE_SPICE_RED_1));
		var supplies = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(bank), true);
		var route = new RegionalRoute(client, supplies, RFD_E_DAVE.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.contains(List.of(RFD_E_SPICES, RFD_E_TEST, RFD_E_APPROVE, RFD_E_FINISH)));
		var pack = TripSupplies.regionalPack(supplies, RFD_E_SPICES, route);
		var withdrawals = pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW)
			.map(TripSupplies.Entry::getItemId).collect(Collectors.toSet());
		assertEquals(Set.of(ItemID.KITTENOBJECT, ItemID.HUNDRED_DAVE_SPICE_RED_4, ItemID.HUNDRED_DAVE_SPICE_RED_2), withdrawals);
	}

	@Test
	void feastSkrachReusesBalloonAndRawMeatAndGatesTheRoastOnCurrentCooking()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_DAVE_MAIN)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_DWARF_QUEST)).thenReturn(60);
		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(40);
		when(client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(110);
		when(client.getVarbitValue(VarbitID._100GUIDE_PROG)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.CHICKENQUEST)).thenReturn(20);
		when(client.getVarbitValue(QuestVarbits.QUEST_RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR.getId())).thenReturn(50);
		when(client.getVarbitValue(VarbitID._100_OGRE_PROG)).thenReturn(110);
		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(40);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(40);
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(Experience.getXpForLevel(40));
		var balloon = new TripSupplies.Snapshot(List.of(stack(ItemID._100_JUBBLY_BALLOON_TOAD_BROWN)), List.of(), Optional.empty(), true);
		var plan = new RegionalRoute(client, balloon, RFD_S_JUBBLY.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(RFD_S_JUBBLY)));
		assertTrue(plan.blocked.get(RFD_S_COOK).contains("Cooking 41"));

		// A boost cannot equip the bow, even after Big Chompy Bird Hunting is complete.
		when(client.getRealSkillLevel(Skill.RANGED)).thenReturn(29);
		when(client.getBoostedSkillLevel(Skill.RANGED)).thenReturn(30);
		when(client.getSkillExperience(Skill.RANGED)).thenReturn(Experience.getXpForLevel(30) - 500);
		var lowRanged = new RegionalRoute(client, balloon, RFD_S_JUBBLY.destination).extend(empty(), Set.of());
		assertTrue(lowRanged.blocked.getOrDefault(RFD_S_JUBBLY, "").contains("base Ranged 30"),
			() -> lowRanged.blocked.toString());

		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(41);
		var both = new TripSupplies.Snapshot(List.of(stack(ItemID._100_JUBBLY_MEAT_RAW),
			stack(ItemID._100_JUBBLY_MEAT_COOKED)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, both, RFD_S_COOK.destination).extend(empty(), Set.of())
			.chains.contains(List.of(RFD_S_COOK, RFD_S_FINISH)));
		when(client.getVarbitValue(VarbitID._100_OGRE_PROG)).thenReturn(160);
		assertTrue(new RegionalRoute(client, both, RFD_S_FINISH.destination).extend(empty(), Set.of())
			.chains.contains(List.of(RFD_S_FINISH)));
	}

	@Test
	void feastSkrachPacksTheBowAndAmmunitionTogether()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		statuses.put(ZOGRE_FLESH_EATERS, 2);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID._100_OGRE_PROG)).thenReturn(10);
		var adamant = new TripSupplies.Stack(ItemID.ZOGRE_BRUTAL_ADAMANT, 6, false);
		var composite = new TripSupplies.Snapshot(List.of(stack(ItemID.OGRE_BOW)), List.of(),
			Optional.of(List.of(stack(ItemID.ZOGRE_BOW), adamant, stack(ItemID.BALL_OF_WOOL))), true);
		var prep = TripSupplies.regionalPack(composite, RFD_S_RANTZ,
			new RegionalRoute(client, composite, RFD_S_RANTZ.destination));
		for (int id : List.of(ItemID.ZOGRE_BOW, ItemID.ZOGRE_BRUTAL_ADAMANT, ItemID.BALL_OF_WOOL))
		{
			assertTrue(prep.entries.stream().anyMatch(entry -> entry.getItemId() == id
				&& entry.getAction() == TripSupplies.Action.WITHDRAW), () -> "Missing withdrawal for " + id);
		}
		assertFalse(prep.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.OGRE_BOW));

		when(client.getVarbitValue(VarbitID._100_OGRE_PROG)).thenReturn(110);
		var mithril = new TripSupplies.Stack(ItemID.ZOGRE_BRUTAL_MITHRIL, 6, false);
		var ordinary = new TripSupplies.Snapshot(List.of(stack(ItemID.OGRE_BOW)), List.of(),
			Optional.of(List.of(mithril)), true);
		var hunt = TripSupplies.regionalPack(ordinary, RFD_S_JUBBLY,
			new RegionalRoute(client, ordinary, RFD_S_JUBBLY.destination));
		assertTrue(hunt.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ZOGRE_BRUTAL_MITHRIL
			&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 6));
		assertFalse(hunt.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.OGRE_ARROW));
	}

	@Test
	void feastSkrachPacksArrowMaterialsForAnIronmanWithoutAmmunition()
	{
		var bank = List.of(stack(ItemID.BRONZE_AXE), stack(ItemID.KNIFE), stack(ItemID.CHISEL),
			stack(ItemID.HAMMER), stack(ItemID.IRON_BAR),
			new TripSupplies.Stack(ItemID.FEATHER, 24, false), new TripSupplies.Stack(ItemID.COINS, 600, false));
		var supplies = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(bank), true);
		var prep = TripSupplies.regionalPack(supplies, RFD_S_RANTZ,
			new RegionalRoute(client, supplies, RFD_S_RANTZ.destination));
		for (int id : List.of(ItemID.BRONZE_AXE, ItemID.KNIFE, ItemID.CHISEL, ItemID.HAMMER,
			ItemID.IRON_BAR, ItemID.FEATHER, ItemID.COINS))
		{
			assertEquals(1, prep.entries.stream().filter(entry -> entry.getItemId() == id
				&& entry.getAction() == TripSupplies.Action.WITHDRAW).count(), "Withdrawal for " + id);
		}
		assertTrue(prep.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.OGRE_ARROW
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 6));
	}

	@Test
	void feastAmikResumesFromTheUncookedBruleeAndToken()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.CHICKENQUEST)).thenReturn(10);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.CHICKENQUEST_BRULEE_MIXTURE_CINAMON),
			stack(ItemID.CHICKENQUEST_DRAGON_COIN)), List.of(),
			Optional.of(List.of(stack(ItemID.ANTIDRAGONBREATHSHIELD))), true);
		var route = new RegionalRoute(client, bag, RFD_A_FLAMBE.destination);
		var plan = route.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(RFD_A_FLAMBE, RFD_A_FINISH)));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == RFD_A_BRANCH || stop == RFD_A_VANILLA));
		assertTrue(TripSupplies.regionalPack(bag, RFD_A_FLAMBE, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.ANTIDRAGONBREATHSHIELD && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void feastAmikNeedsTwoBranchesWhenZanarisStaffAndCinnamonAreMissing()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.CHICKENQUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.CHICKENQUEST_WOM_WARNING)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.CHICKENQUEST_VANILLA_POD),
			stack(ItemID.DRAMEN_BRANCH)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, supplies, RFD_A_BRANCH.destination);
		var plan = route.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == RFD_A_BRANCH));
		assertTrue(TripSupplies.regionalPack(supplies, RFD_A_BRANCH, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.DRAMEN_BRANCH && entry.getAction() == TripSupplies.Action.OBTAIN
				&& entry.getQuantity() == 1));

		var twoBranches = new TripSupplies.Snapshot(List.of(stack(ItemID.CHICKENQUEST_VANILLA_POD),
			new TripSupplies.Stack(ItemID.DRAMEN_BRANCH, 2, false)), List.of(), Optional.empty(), true);
		var shed = new WorldPoint(3201, 3169, 0);
		var next = new RegionalRoute(client, twoBranches, shed);
		assertTrue(next.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == RFD_A_SHRINE));
		assertTrue(TripSupplies.regionalPack(twoBranches, RFD_A_SHRINE, next).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.DRAMEN_BRANCH && entry.getAction() == TripSupplies.Action.KEEP
				&& entry.getQuantity() == 2));
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(30);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(30);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(31) - 150);
		when(client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(110);
		var withRewards = new RegionalRoute(client, twoBranches, shed).extend(empty(), Set.of());
		var dependencies = withRewards.requires.getOrDefault(RFD_A_SHRINE, Set.of());
		assertTrue(dependencies.contains(RFD_G_FINISH) || dependencies.contains(RFD_S_FINISH));
		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(40);
		when(client.getVarbitValue(VarbitID._100_OGRE_PROG)).thenReturn(170);
		var outside = new RegionalRoute(client, twoBranches, shed).extend(empty(), Set.of());
		assertTrue(outside.blocked.getOrDefault(RFD_A_SHRINE, "").contains("150 XP"),
			() -> "Expected a Crafting gap at the shed. Blocked: " + outside.blocked + ", dependencies: " + outside.requires);
		var inside = new RegionalRoute(client, twoBranches, RFD_A_SHRINE.destination).extend(empty(), Set.of());
		assertFalse(inside.blocked.containsKey(RFD_A_SHRINE));
	}

	@Test
	void feastAmikFinishesLairDropsBeforeLeavingForOtherIngredients()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.CHICKENQUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.CHICKENQUEST_WOM_WARNING)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var plan = new RegionalRoute(client, supplies, RFD_A_EGG.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.size() >= 3
			&& chain.subList(0, 3).equals(List.of(RFD_A_EGG, RFD_A_DRAGON, RFD_A_VANILLA))));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == RFD_A_SHRINE));
	}

	@Test
	void feastAmikCanGatherVanillaAfterStartingLegendsQuest()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		statuses.put(LEGENDS_QUEST, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.CHICKENQUEST)).thenReturn(10);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(107);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.CHICKENQUEST_DRAGON_COIN)), List.of(), Optional.empty(), true);
		var blocked = new RegionalRoute(client, bag, RFD_A_COOK.destination).extend(empty(), Set.of(LG_START));
		assertTrue(blocked.blocked.getOrDefault(RFD_A_VANILLA, "").contains("Start Legends’ Quest"), () -> blocked.blocked.toString());

		var projected = new RegionalRoute(client, bag, RFD_A_COOK.destination).extend(empty(), Set.of());
		assertEquals(Set.of(LG_START), projected.requires.get(RFD_A_VANILLA));

		statuses.put(LEGENDS_QUEST, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_LEGENDS_QUEST.getId())).thenReturn(1);
		var started = new RegionalRoute(client, bag, LG_START.destination).extend(empty(), Set.of());
		assertFalse(started.requires.getOrDefault(RFD_A_VANILLA, Set.of()).contains(LG_START));
		assertFalse(started.blocked.containsKey(RFD_A_VANILLA));
		assertTrue(started.chains.stream().anyMatch(chain -> chain.contains(RFD_A_VANILLA)));
	}

	@Test
	void feastAwowogeiRequiresBaseAgilityOnlyForTheNutTrip()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(QuestVarbits.QUEST_RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR.getId())).thenReturn(20);
		when(client.getVarbitValue(VarbitID.HUNDRED_ILM_BANANA)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.HUNDRED_ILM_NUTS)).thenReturn(10);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(47);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(51);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(Experience.getXpForLevel(47));
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(70);
		var ingredients = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_ILM_SNAKE_CORPSE),
			stack(ItemID.HUNDRED_ILM_SLICED_RED_BANANA), stack(ItemID.MM_MONKEY_GREEGREE_FOR_MEDIUM_NINJA_MONKEY),
			stack(ItemID.MM_MONKEY_GREEGREE_FOR_LARGE_ZOMBIE_MONKEY)), List.of(), Optional.empty(), true);
		var gated = new RegionalRoute(client, ingredients, RFD_M_NUTS.destination).extend(empty(), Set.of());
		assertTrue(gated.blocked.get(RFD_M_NUTS).contains("base Agility 48"));
		var prepared = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_ILM_CORRECTLY_STUFFED_SNAKE),
			stack(ItemID.MM_AMULET_OF_MONKEY_SPEAK), stack(ItemID.MM_MONKEY_GREEGREE_FOR_LARGE_ZOMBIE_MONKEY)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, prepared, RFD_M_COOK.destination).extend(empty(), Set.of())
			.chains.contains(List.of(RFD_M_COOK, RFD_M_FINISH)));
	}

	@Test
	void feastAwowogeiReturnsFromCrashIslandWithThePreparedSnake()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(QuestVarbits.QUEST_RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR.getId())).thenReturn(20);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(70);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_ILM_CORRECTLY_STUFFED_SNAKE),
			stack(ItemID.MM_AMULET_OF_MONKEY_SPEAK), stack(ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_ZOMBIE_MONKEY)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, supplies, RFD_M_SNAKE.destination).extend(empty(), Set.of());
		assertTrue(route.chains.contains(List.of(RFD_M_RETURN, RFD_M_COOK, RFD_M_FINISH)));
	}

	@Test
	void feastAwowogeiPacksTheBankedAmuletForTheHandIn()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(QuestVarbits.QUEST_RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR.getId())).thenReturn(20);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_ILM_COOKED_STUFFED_SNAKE)),
			List.of(), Optional.of(List.of(stack(ItemID.MM_AMULET_OF_MONKEY_SPEAK))), true);
		var route = new RegionalRoute(client, supplies, RFD_M_FINISH.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.contains(List.of(RFD_M_FINISH)));
		assertTrue(TripSupplies.regionalPack(supplies, RFD_M_FINISH, route).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.MM_AMULET_OF_MONKEY_SPEAK && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void feastAwowogeiCanStringAReplacementBesideTheBanquet()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(QuestVarbits.QUEST_RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR.getId())).thenReturn(20);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_ILM_COOKED_STUFFED_SNAKE),
			stack(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING)), List.of(), Optional.of(List.of(stack(ItemID.BALL_OF_WOOL))), true);
		var route = new RegionalRoute(client, supplies, RFD_M_FINISH.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.contains(List.of(RFD_M_STRING, RFD_M_FINISH)));
		assertTrue(TripSupplies.regionalPack(supplies, RFD_M_STRING, route).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.BALL_OF_WOOL && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void feastAwowogeiPacksTheRemainingToolsAndBankedIngredientsBeforeCrossing()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(70);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_ILM_BANANA)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.HUNDRED_ILM_NUTS)).thenReturn(10);
		when(client.getVarbitValue(QuestVarbits.QUEST_RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR.getId())).thenReturn(20);
		var bank = List.of(stack(ItemID.HUNDRED_ILM_SLICED_RED_BANANA), stack(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUTS),
			stack(ItemID.HUNDRED_ILM_SNAKE_CORPSE), stack(ItemID.MM_AMULET_OF_MONKEY_SPEAK), stack(ItemID.PESTLE_AND_MORTAR),
			stack(ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_ZOMBIE_MONKEY));
		var supplies = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(bank), true);
		var route = new RegionalRoute(client, supplies, RFD_M_ATOLL.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.contains(List.of(RFD_M_ATOLL, RFD_M_PREP, RFD_M_COOK, RFD_M_FINISH)));
		var entries = TripSupplies.regionalPack(supplies, RFD_M_ATOLL, route).entries;
		assertEquals(bank.stream().map(item -> item.itemId).collect(Collectors.toSet()),
			entries.stream().map(TripSupplies.Entry::getItemId).collect(Collectors.toSet()));
		assertTrue(entries.stream().allMatch(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void feastFinaleChecksPointsResumesAtTheNextMinionAndOffersOnlyAnObservedLamp()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.HUNDRED_DWARF_QUEST)).thenReturn(60);
		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(40);
		when(client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(110);
		when(client.getVarbitValue(VarbitID._100GUIDE_PROG)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.HUNDRED_DAVE_MAIN)).thenReturn(5);
		when(client.getVarbitValue(VarbitID._100_OGRE_PROG)).thenReturn(170);
		when(client.getVarbitValue(VarbitID.CHICKENQUEST)).thenReturn(20);
		when(client.getVarbitValue(QuestVarbits.QUEST_RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR.getId())).thenReturn(50);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(174);
		var locked = new RegionalRoute(client, null, RFD_F_PORTAL.destination).extend(empty(), Set.of());
		assertTrue(locked.blocked.get(RFD_F_PORTAL).contains("175 quest points"));
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(175);
		var ready = new RegionalRoute(client, null, RFD_F_PORTAL.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.contains(List.of(RFD_F_PORTAL, RFD_F_AGRITH, RFD_F_FLAMBEED, RFD_F_KARAMEL,
			RFD_F_DESSOURT, RFD_F_MOTHER, RFD_F_FINISH)));
		when(client.getVarbitValue(VarbitID.HUNDRED_MINIONSKILLED_TALLY)).thenReturn(3);
		var underway = new RegionalRoute(client, null, RFD_F_DESSOURT.destination).extend(empty(), Set.of());
		assertTrue(underway.chains.contains(List.of(RFD_F_DESSOURT, RFD_F_MOTHER, RFD_F_FINISH)));

		statuses.put(RECIPE_FOR_DISASTER_START, 2);
		var complete = new RegionalRoute(client, null, RFD_F_PORTAL.destination).extend(empty(), Set.of());
		assertFalse(complete.chains.contains(List.of(RFD_F_LAMP)));
		var lamp = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_REWARDLAMP)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, lamp, RFD_F_PORTAL.destination).extend(empty(), Set.of()).chains.contains(List.of(RFD_F_LAMP)));
	}

	@Test
	void mountainDaughterChoosesBetweenIndependentFoodAndDiplomacyTrips()
	{
		statuses.put(MOUNTAIN_DAUGHTER, 0);
		when(client.getVarbitValue(VarbitID.MDAUGHTER_QUEST_VAR)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.MDAUGHTER_RELATIONS_VAR)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.MDAUGHTER_FOOD_VAR)).thenReturn(10);
		var gear = new TripSupplies.Snapshot(List.of(stack(ItemID.LEATHER_GLOVES), stack(ItemID.BRONZE_PICKAXE),
			stack(ItemID.WOODPLANK), stack(ItemID.BRONZE_AXE), stack(ItemID.MDAUGHTER_STICK)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, gear, MD_FRUIT.destination);
		var route = model.extend(empty(), Set.of());
		assertEquals(Set.of(MD_DELIVER, MD_SEED), route.requires.get(MD_REPORT));
		assertTrue(route.chains.contains(List.of(MD_FRUIT, MD_PEEL, MD_SEED)));
		assertTrue(route.chains.contains(List.of(MD_SVIDI, MD_BRUNDT, MD_ROCK, MD_GUARANTEE, MD_DELIVER)));
		assertEquals(MD_FRUIT, CheckpointPlanner.plan(route.chains, MD_FRUIT.destination, gear, 0, 0, false, false,
			null, null, null, null, null, null, model, route.requires).stops.get(0));
		assertEquals(MD_SVIDI, CheckpointPlanner.plan(route.chains, MD_SVIDI.destination, gear, 0, 0, false, false,
			null, null, null, null, null, null, model, route.requires).stops.get(0));
		var paused = model.extend(empty(), Set.of(MD_FRUIT));
		assertTrue(paused.chains.stream().anyMatch(chain -> chain.contains(MD_DELIVER)));
		assertTrue(paused.blocked.containsKey(MD_FINISH));
	}

	@Test
	void mountainDaughterChecksBoostedAgilityAtEntryAndAtTheLake()
	{
		statuses.put(MOUNTAIN_DAUGHTER, 1);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(9);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(9);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(Experience.getXpForLevel(9));
		assertTrue(new RegionalRoute(client, null, new WorldPoint(2740, 3650, 0)).extend(empty(), Set.of())
			.blocked.get(MD_ENTER).contains("Agility 10"));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(10);
		var camp = new RegionalRoute(client, null, new WorldPoint(2740, 3650, 0)).extend(empty(), Set.of());
		assertTrue(camp.chains.stream().anyMatch(chain -> chain.contains(MD_HAMAL)));
		assertTrue(camp.blocked.get(MD_VAULT).contains("Agility 20"));
		statuses.put(MOUNTAIN_DAUGHTER, 0);
		when(client.getVarbitValue(VarbitID.MDAUGHTER_QUEST_VAR)).thenReturn(10);
		var island = new RegionalRoute(client, null, MD_BRIDGE.destination).extend(empty(), Set.of());
		assertTrue(island.chains.stream().anyMatch(chain -> chain.get(0) == MD_BRIDGE && chain.contains(MD_SPIRIT)));
		var equipment = new TripSupplies.Snapshot(List.of(stack(ItemID.WOODPLANK)), List.of(stack(ItemID.STAFF_OF_AIR)),
			Optional.empty(), true);
		var equipped = new RegionalRoute(client, equipment, MD_VAULT.destination);
		var vault = TripSupplies.regionalPack(equipment, MD_VAULT, equipped);
		assertEquals(1, vault.leaveFree);
		assertFalse(vault.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void mountainDaughterResumesTheBodyAndBurialWithoutRepeatingCombatOrGathering()
	{
		statuses.put(MOUNTAIN_DAUGHTER, 0);
		when(client.getVarbitValue(VarbitID.MDAUGHTER_QUEST_VAR)).thenReturn(50);
		var corpse = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.MDAUGHTER_DAUGHTER_CORPSE))), false);
		var resuming = new RegionalRoute(client, corpse, MD_BODY_REPORT.destination).extend(empty(), Set.of());
		var itinerary = resuming.chains.stream().filter(chain -> chain.contains(MD_FINISH)).findFirst().orElseThrow();
		assertEquals(MD_BODY_REPORT, itinerary.get(0));
		assertFalse(itinerary.contains(MD_FIGHT));
		when(client.getVarbitValue(VarbitID.MDAUGHTER_QUEST_VAR)).thenReturn(60);
		when(client.getVarbitValue(VarbitID.MDAUGHTER_BURIAL_STATE)).thenReturn(1);
		var mud = new TripSupplies.Snapshot(java.util.Collections.nCopies(3, stack(ItemID.MDAUGHTER_ROCK)),
			List.of(), Optional.empty(), true, false);
		var buried = new RegionalRoute(client, mud, MD_FINISH.destination);
		assertTrue(buried.extend(empty(), Set.of()).chains.contains(List.of(MD_LEAVE, MD_STONES, MD_FINISH)));
		assertTrue(TripSupplies.regionalPack(mud, MD_STONES, buried).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.MDAUGHTER_ROCK && entry.getQuantity() == 2
				&& entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void fremennikIslesUsesBaseMiningAndAcceptsNotedOre()
	{
		statuses.put(THE_FREMENNIK_ISLES, 0);
		when(client.getVarbitValue(VarbitID.FRIS_QUEST)).thenReturn(30);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(54);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(56);
		var notes = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.Cert.COAL, 7, true)),
			List.of(), Optional.empty(), true, false);
		var coal = new RegionalRoute(client, notes, FI_ORE.destination);
		assertEquals(7, coal.fremennikIsles.oreCount);
		assertEquals(ItemID.COAL, coal.fremennikIsles.ore);
		assertFalse(TripSupplies.regionalPack(notes, FI_ORE, coal).entries.stream()
			.anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN || entry.getAction() == TripSupplies.Action.BUY));
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(55);
		var mithril = new RegionalRoute(client, notes, FI_ORE.destination);
		assertTrue(TripSupplies.regionalPack(notes, FI_ORE, mithril).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.MITHRIL_ORE && entry.getQuantity() == 6
				&& entry.getAction() == TripSupplies.Action.OBTAIN));
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(1);
		var tin = new RegionalRoute(client, notes, FI_ORE.destination);
		assertEquals(ItemID.TIN_ORE, tin.fremennikIsles.ore);
		assertEquals(8, tin.fremennikIsles.oreCount);
	}

	@Test
	void fremennikIslesResumesOneBridgeAndUsesCurrentConstruction()
	{
		statuses.put(THE_FREMENNIK_ISLES, 0);
		when(client.getVarbitValue(VarbitID.FRIS_QUEST)).thenReturn(140);
		when(client.getVarbitValue(VarbitID.FRIS_M_B3)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.CONSTRUCTION)).thenReturn(20);
		when(client.getSkillExperience(Skill.CONSTRUCTION)).thenReturn(Experience.getXpForLevel(19));
		var supplies = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.ARCTIC_PINE_SPLIT, 4, false),
			new TripSupplies.Stack(ItemID.ROPE, 3, false), stack(ItemID.KNIFE)), List.of(), Optional.empty(), true, false);
		var model = new RegionalRoute(client, supplies, FI_BRIDGE_E.destination);
		var chain = model.extend(empty(), Set.of()).chains.stream().filter(steps -> steps.contains(FI_BRIDGE_E)).findFirst().orElseThrow();
		assertEquals(FI_BRIDGE_E, chain.get(0));
		assertFalse(chain.contains(FI_BRIDGE_W));
		assertTrue(TripSupplies.regionalPack(supplies, FI_BRIDGE_E, model).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.ROPE && entry.getQuantity() == 1
				&& entry.getAction() == TripSupplies.Action.OBTAIN));
		when(client.getBoostedSkillLevel(Skill.CONSTRUCTION)).thenReturn(19);
		var blocked = new RegionalRoute(client, supplies, FI_BRIDGE_E.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(FI_BRIDGE_E).contains("Construction 20"));
	}

	@Test
	void fremennikIslesUsesTheCurrentTaxRoundAndReturnsViaRellekka()
	{
		when(client.getVarbitValue(VarbitID.FRISD_ARMOURMERCHANT_TAXCOLLECTED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FRISD_FISHMONGER_TAXCOLLECTED)).thenReturn(1);
		var progress = new FremennikIslesProgress(client, FI_TAX_REPORT.destination, item -> 0, false);
		var windows = progress.remaining(200);
		assertFalse(windows.contains(FI_TAX_HRING));
		assertFalse(windows.contains(FI_TAX_KEEPA));
		assertTrue(windows.containsAll(List.of(FI_TAX_SKULI, FI_TAX_VANLIGGA, FI_TAX_REPORT)));
		var beards = progress.remaining(210);
		assertFalse(beards.contains(FI_BEARD_RAUM));
		assertFalse(beards.contains(FI_BEARD_FLOSI));
		assertTrue(beards.containsAll(List.of(FI_BEARD_HRING, FI_BEARD_KEEPA, FI_BEARD_REPORT)));
		var returnLeg = FremennikIslesProgress.ferry(FremennikIslesProgress.JATIZSO_DOCK,
			FremennikIslesProgress.NEITIZNOT_DOCK, true);
		assertEquals(FremennikIslesProgress.MORD_MAINLAND, returnLeg.arrival);
		var onward = FremennikIslesProgress.ferry(returnLeg.arrival, FremennikIslesProgress.NEITIZNOT_DOCK, true);
		assertEquals(FremennikIslesProgress.MARIA_MAINLAND, onward.departure);
		assertEquals(FremennikIslesProgress.NEITIZNOT_DOCK, onward.arrival);
	}

	@Test
	void fremennikIslesRecoversTheHeadAndFinishesInDialogue()
	{
		statuses.put(THE_FREMENNIK_ISLES, 0);
		when(client.getVarbitValue(VarbitID.FRIS_QUEST)).thenReturn(325);
		var model = new RegionalRoute(client, null, FI_CAVE.destination);
		assertTrue(model.extend(empty(), Set.of()).chains.contains(List.of(FI_CAVE, FI_HEAD, FI_HEAD_REPORT, FI_FINISH)));
		var carried = new TripSupplies.Snapshot(List.of(stack(ItemID.FRISR_TROLLKINGHEAD)), List.of(), Optional.empty(), false);
		var resuming = new RegionalRoute(client, carried, FI_HEAD_REPORT.destination);
		assertTrue(resuming.extend(empty(), Set.of()).chains.contains(List.of(FI_HEAD_REPORT, FI_FINISH)));
		when(client.getVarbitValue(VarbitID.FRIS_QUEST)).thenReturn(331);
		assertTrue(new RegionalRoute(client, null, FI_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(FI_FINISH)));
		statuses.put(THE_FREMENNIK_ISLES, 2);
		var unrelatedLamp = new TripSupplies.Snapshot(List.of(stack(ItemID.THOSF_REWARD_LAMP)), List.of(), Optional.empty(), false);
		assertFalse(new RegionalRoute(client, unrelatedLamp, FI_FINISH.destination).extend(empty(), Set.of()).chains
			.stream().anyMatch(steps -> steps.contains(FI_FINISH)));
	}

	@Test
	void fremennikExilesProjectsPrerequisitesAndRequiresBaseStartSkills()
	{
		statuses.put(THE_FREMENNIK_EXILES, 1);
		statuses.put(THE_FREMENNIK_ISLES, 0);
		when(client.getVarbitValue(VarbitID.FRIS_QUEST)).thenReturn(331);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(64);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(66);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(65) - 4500);
		var forecast = new RegionalRoute(client, null, FX_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(FI_FINISH), forecast.requires.get(FX_KEGS));
		assertTrue(forecast.chains.stream().anyMatch(chain -> chain.contains(FX_FINISH)));
		var paused = new RegionalRoute(client, null, FX_START.destination).extend(empty(), Set.of(FI_FINISH));
		assertTrue(paused.blocked.get(FX_START).contains("base Crafting 65"));
	}

	@Test
	void fremennikExilesGatesOnlyMissingOreAndJoinsTheIndependentComponents()
	{
		statuses.put(THE_FREMENNIK_EXILES, 0);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE)).thenReturn(50);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE_SHIELD_INFO)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE_GLASS_INFO)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE_SIGIL_INFO)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_INFO)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_GONE)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(59);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(59);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(Experience.getXpForLevel(59));
		var partial = new TripSupplies.Snapshot(List.of(stack(ItemID.VIKING_SHIELD),
			stack(ItemID.VIKINGEXILE_LUNARGLASS_IMBUED), stack(ItemID.QUEST_LUNAR_MAGIC_ORE),
			stack(ItemID.QUEST_LUNAR_MAGIC_BAR)), List.of(), Optional.empty(), true, false);
		var model = new RegionalRoute(client, partial, FX_FISH.destination);
		var blocked = model.extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(FX_ORE).contains("Mining 60"));
		assertTrue(blocked.blocked.containsKey(FX_COMBINE));
		assertTrue(blocked.chains.contains(List.of(FX_ALTAR)));
		assertTrue(blocked.chains.contains(List.of(FX_FISH)));
		assertEquals(Set.of(FX_SEAL), blocked.requires.get(FX_ALTAR));
		assertEquals(FX_FISH, CheckpointPlanner.plan(blocked.chains, FX_FISH.destination, partial, 0, 0, false, false,
			null, null, null, null, null, null, model, blocked.requires).stops.get(0));
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(60);
		var boosted = new RegionalRoute(client, partial, FX_ORE.destination).extend(empty(), Set.of());
		assertEquals(Set.of(FX_ALTAR, FX_BLESS, FX_FISH), boosted.requires.get(FX_COMBINE));
		assertTrue(boosted.chains.contains(List.of(FX_ORE, FX_BAR, FX_SIGIL, FX_BLESS)));
		var stocked = new TripSupplies.Snapshot(List.of(stack(ItemID.QUEST_LUNAR_MAGIC_BAR),
			new TripSupplies.Stack(ItemID.QUEST_LUNAR_MAGIC_ORE, 2, false)), List.of(), Optional.empty(), true, false);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(59);
		var smelt = new RegionalRoute(client, stocked, FX_BAR.destination).extend(empty(), Set.of());
		assertTrue(smelt.chains.contains(List.of(FX_BAR, FX_SIGIL, FX_BLESS)));
		assertFalse(smelt.blocked.containsKey(FX_ORE));
	}

	@Test
	void fremennikExilesCountsOnlyAstralsInACarriedPouchAndChecksTheDiary()
	{
		statuses.put(THE_FREMENNIK_EXILES, 0);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE)).thenReturn(50);
		when(client.getVarbitValue(VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE)).thenReturn(1);
		var runeTypes = mock(EnumComposition.class);
		when(client.getEnum(EnumID.RUNEPOUCH_RUNE)).thenReturn(runeTypes);
		when(runeTypes.getIntValue(7)).thenReturn(ItemID.ASTRALRUNE);
		when(client.getVarbitValue(VarbitID.RUNE_POUCH_TYPE_1)).thenReturn(7);
		when(client.getVarbitValue(VarbitID.RUNE_POUCH_QUANTITY_1)).thenReturn(75);
		var astralTrip = List.of(stack(ItemID.VIKINGEXILE_LUNARGLASS_IMBUED),
			new TripSupplies.Stack(ItemID.ASTRALRUNE, 15, false));
		var pouch = new TripSupplies.Snapshot(List.of(astralTrip.get(0), astralTrip.get(1), stack(ItemID.BH_RUNE_POUCH)),
			List.of(), Optional.empty(), true, false);
		var pack = TripSupplies.regionalPack(pouch, FX_ALTAR, new RegionalRoute(client, pouch, FX_ALTAR.destination));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ASTRALRUNE && entry.getQuantity() == 10
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LUNAR_SEAL_OF_PASSAGE));
		when(client.getVarbitValue(VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE)).thenReturn(0);
		var noPouch = new TripSupplies.Snapshot(astralTrip, List.of(), Optional.of(List.of(stack(ItemID.BH_RUNE_POUCH))), false);
		var without = TripSupplies.regionalPack(noPouch, FX_ALTAR, new RegionalRoute(client, noPouch, FX_ALTAR.destination));
		assertTrue(without.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ASTRALRUNE && entry.getQuantity() == 85
			&& entry.getAction() == TripSupplies.Action.BUY));
		assertTrue(without.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LUNAR_SEAL_OF_PASSAGE));
	}

	@Test
	void fremennikExilesChoosesBardurWhenTheFeeAndRouteAreCovered()
	{
		statuses.put(THE_FREMENNIK_EXILES, 0);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE)).thenReturn(50);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(85);
		var ring = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.RING_OF_CHAROS_UNLOCKED)),
			Optional.empty(), true, false);
		var model = new RegionalRoute(client, ring, FX_BARDUR.destination);
		assertTrue(model.fremennikExiles.components().contains(List.of(FX_BARDUR)));
		var pack = TripSupplies.regionalPack(ring, FX_BARDUR, model);
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS
			|| entry.getItemId() == ItemID.RUNE_THROWNAXE || entry.getItemId() == ItemID.VT_USELESS_ROCK));
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(84);
		var missingTools = new RegionalRoute(client, ring, FX_BARDUR.destination);
		assertTrue(missingTools.fremennikExiles.components().contains(List.of(FX_SHIELD)));
	}

	@Test
	void fremennikExilesResumesTheInvasionAndDoesNotRepeatTyphor()
	{
		statuses.put(THE_FREMENNIK_EXILES, 0);
		when(client.isInInstancedRegion()).thenReturn(true);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE)).thenReturn(80);
		when(client.getVarbitValue(VarbitID.VIKINGEXILE_BASILISK_KILLS)).thenReturn(23);
		var defence = new RegionalRoute(client, null, FX_DEFEND.destination).extend(empty(), Set.of());
		assertEquals(FX_DEFEND, defence.chains.get(0).get(0));
		when(client.getVarbitValue(VarbitID.VIKINGEXILE)).thenReturn(105);
		var boss = new RegionalRoute(client, null, FX_JORM.destination).extend(empty(), Set.of());
		assertTrue(boss.chains.contains(List.of(FX_JORM, FX_FINALE, FX_FINISH)));
		when(client.isInInstancedRegion()).thenReturn(false);
		var returned = new RegionalRoute(client, null, FX_ISLE.destination).extend(empty(), Set.of());
		assertTrue(returned.chains.contains(List.of(FX_ENTER, FX_JORM, FX_FINALE, FX_FINISH)));
		var ferry = FremennikExilesProgress.ferry(FX_ISLE.destination, FX_FINISH.destination);
		assertEquals(FX_SAIL.destination, ferry.arrival);
		assertNull(FremennikExilesProgress.ferry(FX_ISLE.destination, FX_ENTER.destination));
	}

	@Test
	void olafsQuestChecksTemporaryBoostsAtTheTreeAndFire()
	{
		statuses.put(OLAFS_QUEST, 1);
		when(client.getRealSkillLevel(Skill.WOODCUTTING)).thenReturn(49);
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(49);
		when(client.getSkillExperience(Skill.WOODCUTTING)).thenReturn(Experience.getXpForLevel(49));
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(39);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(39);
		when(client.getSkillExperience(Skill.FIREMAKING)).thenReturn(Experience.getXpForLevel(39));
		var notReady = new RegionalRoute(client, null, OL_START.destination).extend(empty(), Set.of());
		assertTrue(notReady.chains.contains(List.of(OL_START)));
		assertTrue(notReady.blocked.get(OL_LOG).contains("Woodcutting 50"));

		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(50);
		var boosted = new RegionalRoute(client, null, OL_START.destination).extend(empty(), Set.of());
		assertTrue(boosted.chains.stream().anyMatch(chain -> chain.contains(OL_LOG) && chain.contains(OL_REPORT)));
		assertTrue(boosted.blocked.get(OL_FIRE).contains("Firemaking 40"));
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(40);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(1);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(1);
		var full = new RegionalRoute(client, null, OL_START.destination).extend(empty(), Set.of());
		assertTrue(full.chains.stream().anyMatch(chain -> chain.contains(OL_FIRE) && chain.contains(OL_FINISH)));
	}

	@Test
	void olafsQuestResumesAnIndividualDeliveryAndDoesNotRequireFood()
	{
		statuses.put(OLAFS_QUEST, 0);
		when(client.getVarbitValue(VarbitID.OLAF_QUEST_VAR)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.OLAF_INGRID_QUEST)).thenReturn(1);
		var emptyPack = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true, false);
		var recovering = new RegionalRoute(client, emptyPack, OL_REPLACE.destination).extend(empty(), Set.of());
		var missing = recovering.chains.stream().filter(chain -> chain.contains(OL_VOLF)).findFirst().orElseThrow();
		assertEquals(List.of(OL_REPLACE, OL_VOLF), missing.subList(0, 2));
		assertFalse(missing.contains(OL_INGRID));
		var carving = new TripSupplies.Snapshot(List.of(stack(ItemID.OLAF_WOODCARVINGB)), List.of(), Optional.empty(), true, false);
		var ready = new RegionalRoute(client, carving, OL_VOLF.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.stream().anyMatch(chain -> chain.get(0) == OL_VOLF));
		when(client.getVarbitValue(VarbitID.OLAF_QUEST_VAR)).thenReturn(50);
		var map = new RegionalRoute(client, emptyPack, OL_MAP.destination);
		assertTrue(map.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == OL_MAP));
		assertTrue(TripSupplies.regionalPack(emptyPack, OL_MAP, map).entries.isEmpty());
	}

	@Test
	void olafsQuestPacksOnlyTheOutstandingRepairAndReopensTheGateAfterAFall()
	{
		statuses.put(OLAFS_QUEST, 0);
		when(client.getVarbitValue(VarbitID.OLAF_QUEST_VAR)).thenReturn(70);
		when(client.getVarbitValue(VarbitID.OLAF2_WALKWAY_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.OLAF2_GATE_COMPLETED)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.OLAF2_WALKWAY_REPAIR_BARREL_INV),
			stack(ItemID.OLAF2_WALKWAY_REPAIR_ROPE), stack(ItemID.ROPE), stack(ItemID.OLAF2_GATE_KEY_5)),
			List.of(), Optional.empty(), true, false);
		var repair = new RegionalRoute(client, supplies, OL_REPAIR_E.destination);
		assertTrue(repair.extend(empty(), Set.of()).chains.contains(List.of(OL_SUPPLIES, OL_REPAIR_E, OL_GATE, OL_BOSS, OL_FINISH)));
		var pack = TripSupplies.regionalPack(supplies, OL_SUPPLIES, repair);
		assertEquals(1, pack.leaveFree);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ROPE && entry.getQuantity() == 1
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.OLAF2_WALKWAY_REPAIR_BARREL_INV
			&& entry.getAction() == TripSupplies.Action.OBTAIN));

		when(client.getVarbitValue(VarbitID.OLAF2_WALKWAY_2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.OLAF2_KILLED_ULFRIC)).thenReturn(1);
		var washedAshore = new TripSupplies.Snapshot(List.of(stack(ItemID.SPADE), stack(ItemID.OLAF_TREASUREMAP)),
			List.of(), Optional.empty(), true, false);
		var retry = new RegionalRoute(client, washedAshore, OL_START.destination);
		assertTrue(retry.extend(empty(), Set.of()).chains.contains(List.of(OL_ENTER, OL_KEY, OL_WALL, OL_GATE, OL_FINISH)));
		var lostMap = new RegionalRoute(client, null, OL_START.destination);
		assertTrue(lostMap.extend(empty(), Set.of()).chains.contains(List.of(OL_MAP, OL_ENTER, OL_KEY, OL_WALL, OL_GATE, OL_FINISH)));
		var coast = new RegionalRoute(client, washedAshore, OL_COAST_KEY.destination);
		assertTrue(coast.extend(empty(), Set.of()).chains.contains(List.of(OL_COAST_KEY, OL_GATE, OL_FINISH)));
		var atChest = new RegionalRoute(client, washedAshore, OL_FINISH.destination);
		assertTrue(atChest.extend(empty(), Set.of()).chains.contains(List.of(OL_FINISH)));
	}

	@Test
	void graveyardRequiresBaseSailingAndForecastsTheOlafParchment()
	{
		statuses.put(THE_GRAVEYARD, 1);
		statuses.put(OLAFS_QUEST, 0);
		when(client.getVarbitValue(VarbitID.OLAF_QUEST_VAR)).thenReturn(70);
		when(client.getVarbitValue(VarbitID.OLAF2_KILLED_ULFRIC)).thenReturn(1);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(70);
		when(client.getSkillExperience(any(Skill.class))).thenReturn(Experience.getXpForLevel(70));
		when(client.getRealSkillLevel(Skill.SAILING)).thenReturn(64);
		when(client.getBoostedSkillLevel(Skill.SAILING)).thenReturn(65);
		when(client.getSkillExperience(Skill.SAILING)).thenReturn(Experience.getXpForLevel(64));
		var blocked = new RegionalRoute(client, null, OL_FINISH.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(GY_START).contains("base Sailing 65"));
		int remainingSailingXp = Experience.getXpForLevel(65) - Experience.getXpForLevel(64);
		assertTrue(blocked.skillGaps.stream().anyMatch(gap -> gap.getCheckpoint() == GY_START
			&& gap.getSkill() == Skill.SAILING && gap.getLevel() == 65 && gap.getXpAfterRewards() == remainingSailingXp));
		assertTrue(blocked.blocked.get(GY_START).contains(SkillGap.xpNeeded(remainingSailingXp)));
		when(client.getRealSkillLevel(Skill.SAILING)).thenReturn(65);
		var ready = new RegionalRoute(client, null, OL_FINISH.destination).extend(empty(), Set.of());
		assertEquals(Set.of(OL_FINISH), ready.requires.get(GY_START));
		var quest = ready.chains.stream().filter(chain -> chain.contains(GY_FINISH)).findFirst().orElseThrow();
		assertFalse(quest.contains(GY_PARCHMENT));
		assertTrue(quest.containsAll(List.of(GY_START, GY_VOLF, GY_WARBAND, GY_FINISH, GY_CLAIM, GY_LAMP)));
	}

	@Test
	void graveyardRecoversTheParchmentThroughTheExistingCavern()
	{
		statuses.put(THE_GRAVEYARD, 0);
		when(client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.GRAVEYARD_RETRIEVE_PARCHMENT)).thenReturn(1);
		var outside = new RegionalRoute(client, null, GY_DIG.destination).extend(empty(), Set.of());
		var first = outside.chains.stream().filter(chain -> chain.contains(GY_PARCHMENT)).findFirst().orElseThrow();
		assertEquals(List.of(GY_DIG, GY_KEY, GY_WALL, GY_GATE, GY_PARCHMENT, GY_OLAF), first.subList(0, 6));
		var across = new RegionalRoute(client, null, GY_PARCHMENT.destination).extend(empty(), Set.of());
		var wreck = across.chains.stream().filter(chain -> chain.contains(GY_PARCHMENT)).findFirst().orElseThrow();
		assertEquals(GY_PARCHMENT, wreck.get(0));
		assertFalse(wreck.contains(GY_KEY));
		var item = new TripSupplies.Snapshot(List.of(stack(ItemID.OLAF2_ULFRIC_NOTE)), List.of(), Optional.empty(), true, false);
		var found = new RegionalRoute(client, item, GY_OLAF.destination).extend(empty(), Set.of());
		assertTrue(found.chains.stream().anyMatch(chain -> chain.get(0) == GY_OLAF));
		assertFalse(found.chains.stream().anyMatch(chain -> chain.contains(GY_PARCHMENT)));
	}

	@Test
	void graveyardUsesTheExactOutstandingStakesAndAvailableAltar()
	{
		statuses.put(THE_GRAVEYARD, 0);
		when(client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(40);
		var materials = List.of(new TripSupplies.Stack(ItemID.GRAVEYARD_ENCHANTED_STAKE, 2, false),
			stack(ItemID.GRAVEYARD_INFUSED_STAKE), new TripSupplies.Stack(ItemID.GRAVEYARD_BASIC_STAKE, 2, false),
			new TripSupplies.Stack(ItemID.GRAVEYARD_SOUL_ESSENCE, 4, false), stack(ItemID.ARCTIC_PINE_LOG),
			stack(ItemID.GRAVEYARD_LOGBOOK_STORMBROW_ENCHANTED), stack(ItemID.CHISEL));
		var pack = new TripSupplies.Snapshot(materials, List.of(), Optional.empty(), true, false);
		var model = new RegionalRoute(client, pack, GY_FIRE.destination);
		assertEquals(2, model.graveyard.stakesToCarve);
		assertEquals(4, model.graveyard.stakesToInfuse);
		assertEquals(5, model.graveyard.stakesToEnchant);
		assertEquals(8, model.graveyard.essenceToMake);
		assertTrue(TripSupplies.regionalPack(pack, GY_ESSENCE, model).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.SOULRUNE && entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 8));
		assertTrue(TripSupplies.regionalPack(pack, GY_CARVE, model).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.ARCTIC_PINE_LOG && entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 1));
		assertTrue(model.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.contains(GY_FIRE)));
		when(client.getVarbitValue(VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE)).thenReturn(1);
		var astral = new RegionalRoute(client, pack, GY_FIRE.destination);
		assertTrue(astral.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.contains(GY_ASTRAL)));
		assertTrue(TripSupplies.regionalPack(pack, GY_ASTRAL, astral).entries.stream().noneMatch(entry ->
			entry.getItemId() == ItemID.FIRE_TALISMAN || entry.getItemId() == ItemID.LUNAR_SEAL_OF_PASSAGE));
		var atAltar = new RegionalRoute(client, pack, GY_ASTRAL.destination);
		var remaining = atAltar.graveyard.remaining();
		assertTrue(remaining.indexOf(GY_ASTRAL) < remaining.indexOf(GY_ESSENCE));
		assertEquals(1, atAltar.graveyard.stakesReadyAtAltar());
		assertTrue(TripSupplies.regionalPack(pack, GY_ASTRAL, atAltar).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.GRAVEYARD_SOUL_ESSENCE && entry.getAction() == TripSupplies.Action.KEEP
				&& entry.getQuantity() == 3));
	}

	@Test
	void graveyardResumesTheOutstandingEchoesAndReturnsAfterRaeun()
	{
		statuses.put(THE_GRAVEYARD, 0);
		when(client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(47);
		when(client.getVarbitValue(VarbitID.GRAVEYARD_ECHO_STAKED_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.GRAVEYARD_ECHO_STAKED_2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_3)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.GRAVEYARD_ENCHANTED_STAKE, 5, false), stack(ItemID.BRONZE_AXE)),
			List.of(), Optional.empty(), true, false);
		var model = new RegionalRoute(client, supplies, GY_STAKE_3.destination);
		var assault = model.extend(empty(), Set.of()).chains.get(0);
		assertEquals(GY_STAKE_3, assault.get(0));
		assertFalse(assault.contains(GY_STAKE_1));
		assertFalse(assault.contains(GY_CARVE));
		assertTrue(model.graveyard.captainDefeated(GY_STAKE_3));
		var left = new RegionalRoute(client, supplies, GY_WARBAND.destination).extend(empty(), Set.of());
		assertTrue(left.chains.stream().anyMatch(chain -> chain.get(0) == GY_WARBAND && chain.get(1) == GY_STAKE_3));
		var lostStakes = new RegionalRoute(client, null, GY_STAKE_3.destination).extend(empty(), Set.of());
		var resupply = lostStakes.chains.get(0);
		assertEquals(GY_EVAC, resupply.get(0));
		assertTrue(resupply.indexOf(GY_ENCHANT) < resupply.indexOf(GY_WARBAND));
		assertTrue(resupply.contains(GY_CAVE));
		when(client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(60);
		var returning = new RegionalRoute(client, null, GY_BOSS.destination).extend(empty(), Set.of());
		assertEquals(GY_RETURN, returning.chains.get(0).get(0));
		assertFalse(returning.chains.get(0).contains(GY_BOSS));
		assertEquals(GY_WARBAND.destination, GraveyardProgress.crossing(GY_RETURN.destination, GY_REPORT.destination).arrival);
	}

	@Test
	void graveyardTracksOneSpentLampAndSeparatesReclaimingFromUsingIt()
	{
		when(client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(68);
		when(client.getVarbitValue(VarbitID.GRAVEYARD_REWARD_LAMPS)).thenReturn(1);
		var lamp = new TripSupplies.Snapshot(List.of(stack(ItemID.GRAVEYARD_REWARD_LAMP)), List.of(), Optional.empty(), false);
		var carrying = new RegionalRoute(client, lamp, GY_CLAIM.destination);
		assertTrue(carrying.extend(empty(), Set.of()).chains.contains(List.of(GY_LAMP)));
		assertEquals(1, carrying.graveyard.carriedLamps);
		var missing = new RegionalRoute(client, null, GY_CLAIM.destination);
		assertTrue(missing.extend(empty(), Set.of()).chains.contains(List.of(GY_CLAIM, GY_LAMP)));
		assertEquals(1, missing.graveyard.missingLamps);
		when(client.getVarbitValue(VarbitID.GRAVEYARD_REWARD_LAMPS)).thenReturn(2);
		assertTrue(new RegionalRoute(client, null, GY_CLAIM.destination).extend(empty(), Set.of()).chains.isEmpty());
	}

	@Test
	void throneOfMiscellaniaResumesTheChosenHeirAndUsesObservedApproval()
	{
		statuses.put(THRONE_OF_MISCELLANIA, 0);
		int quest = QuestVarPlayer.QUEST_THRONE_OF_MISCELLANIA.getId();
		when(client.getVarpValue(quest)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.MISC_PARTNER_MULTIVAR)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MISC_S1_GIVE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MISC_S2_D1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MISC_S2_D2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MISC_S2_D3)).thenReturn(1);
		var court = new RegionalRoute(client, null, THR_CAKE.destination).extend(empty(), Set.of());
		var heirRoute = court.chains.stream().filter(chain -> chain.contains(THR_FINISH)).findFirst().orElseThrow();
		assertEquals(THR_CAKE, heirRoute.get(0));
		assertFalse(heirRoute.contains(THR_BOW));
		assertFalse(heirRoute.contains(THR_FLOWERS));

		when(client.getVarpValue(quest)).thenReturn(90);
		when(client.getVarbitValue(VarbitID.MISC_APPROVAL)).thenReturn(95);
		assertTrue(new RegionalRoute(client, null, THR_MINE.destination).extend(empty(), Set.of()).chains
			.contains(List.of(THR_MINE, THR_FINISH)));
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(34);
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(44);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true, false);
		var buying = new RegionalRoute(client, bag, THR_APPROVAL.destination);
		assertTrue(buying.extend(empty(), Set.of()).chains.contains(List.of(THR_APPROVAL, THR_FINISH)));
		assertTrue(TripSupplies.regionalPack(bag, THR_APPROVAL, buying).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.COINS && e.getQuantity() == 45));
		when(client.getVarbitValue(VarbitID.MISC_APPROVAL)).thenReturn(96);
		assertTrue(new RegionalRoute(client, bag, THR_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(THR_FINISH)));
	}

	@Test
	void royalTroubleResumesPartlyFuelledLiftAndClearedDiaryFires()
	{
		statuses.put(ROYAL_TROUBLE, 0);
		when(client.getVarbitValue(VarbitID.ROYAL_QUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.ROYAL_MISC)).thenReturn(80);
		when(client.getVarbitValue(VarbitID.ROYAL_ETC)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.ROYAL_MISC_USEDMININGPROP)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ROYAL_LIFTSTAGE)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.ROYAL_COALINENGINE)).thenReturn(3);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.COAL)), List.of(), Optional.empty(), true);
		var lift = new RegionalRoute(client, bag, ROY_FUEL.destination);
		var repairs = lift.extend(empty(), Set.of()).chains.stream().filter(chain -> chain.contains(ROY_FINISH)).findFirst().orElseThrow();
		assertEquals(List.of(ROY_FUEL, ROY_LIFT, ROY_TUNNEL, ROY_SWING), repairs.subList(0, 4));
		assertTrue(TripSupplies.regionalPack(bag, ROY_FUEL, lift).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.COAL && e.getQuantity() == 1 && e.getAction() == TripSupplies.Action.OBTAIN));
		assertFalse(repairs.contains(ROY_SCROLL));
		when(client.getVarbitValue(VarbitID.ROYAL_LIFTSTAGE)).thenReturn(7);
		when(client.getVarbitValue(VarbitID.ROYAL_COALINENGINE)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.ROYAL_MISC_ROPELOC)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ROYAL_MISC_NUMBEROFCHAPTERS)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.ROYAL_MISC_DIARYCHAPTER1READ)).thenReturn(1);
		var path = new RegionalRoute(client, bag, ROY_FIRE4.destination).extend(empty(), Set.of());
		var remaining = path.chains.stream().filter(chain -> chain.contains(ROY_FINISH)).findFirst().orElseThrow();
		assertEquals(List.of(ROY_FIRE4, ROY_FIRE5, ROY_DIARY, ROY_KIDS, ROY_BOSS), remaining.subList(0, 5));
		assertFalse(remaining.contains(ROY_SWING));
		var reentry = new RegionalRoute(client, bag, ROY_DONAL.destination).extend(empty(), Set.of());
		var replay = reentry.chains.stream().filter(chain -> chain.contains(ROY_FINISH)).findFirst().orElseThrow();
		assertEquals(List.of(ROY_CREVICE, ROY_LIFT, ROY_TUNNEL, ROY_SWING, ROY_FIRE4), replay.subList(0, 5));
		assertFalse(replay.contains(ROY_SCAFFOLD));
		when(client.getVarbitValue(VarbitID.ROYAL_MISC)).thenReturn(120);
		var forgotten = new RegionalRoute(client, bag, ROY_RECOVER_BOX.destination).extend(empty(), Set.of());
		assertTrue(forgotten.chains.contains(List.of(ROY_RECOVER_BOX, ROY_BOX, ROY_FINISH)));
	}

	@Test
	void royalTroubleChecksLateBoostedLevelsAndProjectsSlayerForRagThree()
	{
		statuses.put(ROYAL_TROUBLE, 1);
		statuses.put(RAG_AND_BONE_MAN_III, 1);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(57);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(Experience.getXpForLevel(58) - 5000);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(39);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(40);
		var ready = new RegionalRoute(client, null, ROY_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(ROY_FINISH), ready.requires.get(RAG3_START));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(39);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(Experience.getXpForLevel(39));
		var blocked = new RegionalRoute(client, null, ROY_START.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(ROY_CREVICE).contains("Agility 40"));
		assertTrue(blocked.chains.stream().anyMatch(chain -> chain.contains(ROY_DONAL)));
		assertFalse(blocked.chains.stream().anyMatch(chain -> chain.contains(ROY_FINISH)));
	}

	@Test
	void miscellaniaTravelUsesTheCorrectFerryDirectionAndOnlyUsesAnUnlockedRing()
	{
		var mainland = new WorldPoint(3222, 3218, 0);
		var island = THR_START.destination;
		assertNull(MiscellaniaProgress.arrival(mainland, island, false, false));
		var ferry = MiscellaniaProgress.arrival(mainland, island, true, false);
		assertEquals(MiscellaniaProgress.RELLEKKA_DOCK, ferry.departure);
		assertEquals(MiscellaniaProgress.ISLAND_DOCK, ferry.arrival);
		assertEquals(MiscellaniaProgress.RELLEKKA_DOCK, MiscellaniaProgress.arrival(island, mainland, true, true).arrival);
		assertEquals("Ring of wealth", MiscellaniaProgress.arrival(mainland, island, true, true).location);
		assertNull(MiscellaniaProgress.arrival(ROY_DONAL.destination, mainland, true, true));
	}

	@Test
	void ragBoneManThreeForecastRequiresBaseSlayerAndEveryDirectQuestPrerequisite()
	{
		statuses.put(RAG_AND_BONE_MAN_III, 1);
		statuses.put(RAG_AND_BONE_MAN_II, 1);
		statuses.put(TOWER_OF_LIFE, 1);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(57);
		when(client.getBoostedSkillLevel(Skill.SLAYER)).thenReturn(60);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(Experience.getXpForLevel(57));
		var blocked = new RegionalRoute(client, null, RAG3_START.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(RAG3_START).contains("base Slayer 58"));
		assertFalse(blocked.chains.stream().anyMatch(chain -> chain.contains(RAG3_START)));

		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(58);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(Experience.getXpForLevel(58));
		var ready = new RegionalRoute(client, null, RAG3_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(RAG2_FINISH, TOL_FINISH), ready.requires.get(RAG3_START));
		assertEquals(Set.of(RAG3_FINISH), ready.requires.get(RAG3_PRAYER));
		assertEquals(Set.of(RAG3_FINISH), ready.requires.get(RAG3_SLAYER));
	}

	@Test
	void ragBoneManThreeUsesTheCurrentIllusionAndRecoversOnlyOutstandingAsylumSteps()
	{
		statuses.put(RAG_AND_BONE_MAN_III, 0);
		when(client.getVarbitValue(VarbitID.RAG_QUEST_3)).thenReturn(14);
		when(client.getVarbitValue(VarbitID.RAG_QUEST_3_IN_ILLUSION)).thenReturn(5);
		var illusion = new RegionalRoute(client, null, RAG3_WIZARDS.destination).extend(empty(), Set.of());
		var wizardRoute = illusion.chains.stream().filter(chain -> chain.contains(RAG3_FINISH)).findFirst().orElseThrow();
		assertEquals(List.of(RAG3_WIZARDS, RAG3_PIT, RAG3_CREATURE), wizardRoute.subList(0, 3));
		assertFalse(wizardRoute.contains(RAG3_DEATH));

		when(client.getVarbitValue(VarbitID.RAG_QUEST_3)).thenReturn(22);
		when(client.getVarbitValue(VarbitID.RAG_QUEST_3_GATESTONE_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.RAG_QUEST_3_GATESTONE_2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.RAG3_BANSHEE_KILLED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.RAG3_ASYLUM_GATE_CODE)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.RAG3_KEY)), List.of(), Optional.empty(), true);
		var outside = new RegionalRoute(client, bag, RAG3_REENTER.destination).extend(empty(), Set.of());
		assertTrue(outside.chains.contains(List.of(RAG3_REENTER, RAG3_STONE3, RAG3_STONE4, RAG3_DESCEND, RAG3_BOSS, RAG3_FINISH)));
		when(client.getVarbitValue(VarbitID.RAG_QUEST_3_IN_ASYLUM)).thenReturn(1);
		var instance = new RegionalRoute(client, bag, new WorldPoint(8000, 8000, 0));
		var inside = instance.extend(empty(), Set.of());
		assertTrue(inside.chains.contains(List.of(RAG3_STONE3, RAG3_STONE4, RAG3_DESCEND, RAG3_BOSS, RAG3_FINISH)));
		assertEquals(RAG3_STONE3, instance.interiorStop(inside.chains));
	}

	@Test
	void ragBoneManThreeOffersOnlyTheUnspentRewardItemsAfterCompletion()
	{
		statuses.put(RAG_AND_BONE_MAN_III, 2);
		var owned = new TripSupplies.Snapshot(List.of(stack(ItemID.RAG3_SLAYER_LAMP)), List.of(), Optional.empty(), false);
		var held = new RegionalRoute(client, owned, RAG3_FINISH.destination).extend(empty(), Set.of());
		assertTrue(held.chains.contains(List.of(RAG3_SLAYER)));
		assertFalse(held.chains.contains(List.of(RAG3_PRAYER)));
		assertFalse(held.requires.containsKey(RAG3_SLAYER));
		var spent = new RegionalRoute(client, null, RAG3_FINISH.destination).extend(empty(), Set.of());
		assertFalse(spent.chains.contains(List.of(RAG3_SLAYER)));
		assertEquals(3, RegionalRoute.questPointsAt(RAG3_FINISH));
		var full = new TripSupplies.Snapshot(java.util.Collections.nCopies(28, stack(ItemID.SHARK)), List.of(), Optional.empty(), true, false);
		var pack = TripSupplies.regionalPack(full, RAG3_FINISH, new RegionalRoute(client, full, RAG3_FINISH.destination));
		assertEquals(2, pack.leaveFree);
	}

	@Test
	void ragBoneManKeepsTheBoilerAndBankedBonesWithoutRepeatingConfirmedDrops()
	{
		statuses.put(RAG_AND_BONE_MAN_I, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_RAG_AND_BONE_MAN_I.getId())).thenReturn(2);
		when(client.getVarbitValue(VarbitID.RAG_BOILER)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.RAG_POTBOILER)).thenReturn(RagBoneState.BEAR_RIBS.getBoilerVarbitValue());
		long journal = ragJournal(mock(ConfigManager.class), RAG_AND_BONE_MAN_I, "<str>Giant Rat Bone</str>");
		var bank = new TripSupplies.Snapshot(List.of(stack(ItemID.RAG_RAM_BONE), stack(ItemID.RAG_POT_VINEGAR)),
			List.of(), Optional.of(List.of(stack(ItemID.RAG_POT_GOBLIN_BONE))), true);
		var model = ragRoute(bank, RAG1_BOIL.destination, journal);
		var route = model.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(RAG1_FINISH)).findFirst().orElseThrow();
		assertFalse(route.contains(RAG1_REVIEW));
		assertFalse(route.contains(RAG1_RAT));
		assertFalse(route.contains(RAG1_BEAR));
		assertFalse(route.contains(RAG1_GOBLIN));
		assertTrue(route.contains(RAG1_UNICORN));
		assertEquals(List.of(RagBoneState.BEAR_RIBS), model.ragFirst.bones(RagBoneProgress.State.IN_BOILER));
		assertEquals(1, model.ragFirst.logsNeeded());
		assertEquals(0, model.ragFirst.vinegarNeeded());
	}

	@Test
	void ragBoneManTwoPreparesAnInventoryBatchBeforeReturningForMoreDrops()
	{
		statuses.put(RAG_AND_BONE_MAN_II, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_RAG_AND_BONE_MAN_II.getId())).thenReturn(4);
		long journal = ragJournal(mock(ConfigManager.class), RAG_AND_BONE_MAN_II, "I still need the other bones.");
		var batch = new java.util.ArrayList<TripSupplies.Stack>();
		RagBoneGroups.getRagBoneIIStates().subList(0, 8).forEach(bone -> batch.add(stack(bone.getBoneItem().getId())));
		for (int pot = 0; pot < 8; pot++) batch.add(stack(ItemID.RAG_POT_VINEGAR));
		var bag = new TripSupplies.Snapshot(batch, List.of(), Optional.empty(), true, false);
		var model = ragRoute(bag, RAG2_BOIL.destination, journal);
		var route = model.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(RAG2_FINISH)).findFirst().orElseThrow();
		assertEquals(List.of(RAG2_MIX, RAG2_BOIL, RAG2_HAND), route.subList(0, 3));
		assertFalse(route.contains(RAG2_BAT));
		assertTrue(route.contains(RAG2_LIZARD));
		var pack = TripSupplies.regionalPack(bag, RAG2_MIX, model);
		assertFalse(pack.entries.stream().anyMatch(e -> e.getAction() == TripSupplies.Action.OBTAIN));
		assertTrue(pack.withdrawals.isEmpty());
	}

	@Test
	void ragBoneJournalEvidenceStaysWithTheCurrentProfileAndRequiresTheMatchingJournal()
	{
		var firstProfile = mock(ConfigManager.class);
		long journal = ragJournal(firstProfile, RAG_AND_BONE_MAN_II, "<str>Bat</str>");
		assertTrue(RagBoneState.BAT_WING.isAccepted(journal));
		assertFalse(RagBoneState.GIANT_BAT_WING.isAccepted(journal));
		verify(firstProfile).setRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "ragBoneJournal", Long.toString(journal));
		when(firstProfile.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "ragBoneJournal"))
			.thenReturn(Long.toString(journal));
		when(client.getWidget(InterfaceID.Questjournal.TITLE)).thenReturn(null);
		assertEquals(journal, RagBoneState.observeJournal(client, firstProfile));
		assertEquals(0, RagBoneState.observeJournal(client, mock(ConfigManager.class)));
		RagBoneState.requestJournalRefresh(firstProfile, true);
		verify(firstProfile).setRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "ragBoneJournal",
			Long.toString(1L << RagBoneState.BAT_WING.getBoilerVarbitValue()));
	}

	private long ragJournal(ConfigManager config, QuestHelperQuest quest, String text)
	{
		var title = mock(Widget.class);
		var body = mock(Widget.class);
		when(title.getText()).thenReturn(quest.getName());
		when(body.getText()).thenReturn(text);
		when(body.getStaticChildren()).thenReturn(new Widget[0]);
		when(client.getWidget(InterfaceID.Questjournal.TITLE)).thenReturn(title);
		when(client.getWidget(InterfaceID.Questjournal.TEXTLAYER)).thenReturn(body);
		int bodyId = InterfaceID.Questjournal.TEXTLAYER;
		when(client.getWidget(bodyId >>> 16, bodyId & 0xffff)).thenReturn(body);
		when(client.macroExpand(anyString())).thenAnswer(call -> call.getArgument(0));
		return RagBoneState.observeJournal(client, config);
	}

	private RegionalRoute ragRoute(TripSupplies.Snapshot items, WorldPoint point, long journal)
	{
		return new RegionalRoute(client, items, point, true, Evidence.UNKNOWN, false, PlanningProgress.UNKNOWN,
			PlanningEvidence.UNKNOWN, 0, false, null,
			com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress.UNKNOWN, journal);
	}

	@Test
	void soulBaneResumesTheCurrentRoomAndOnlyReturnsToTheRiftWhenNeeded()
	{
		statuses.put(QuestHelperQuest.A_SOULS_BANE, 0);
		when(client.getVarbitValue(VarbitID.SOULBANE_PROG)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.SOULBANE_RIFTROPE_PRES)).thenReturn(1);
		var inside = new RegionalRoute(client, null, SOUL_CONFUSION.destination).extend(empty(), Set.of());
		assertTrue(inside.chains.contains(List.of(SOUL_CONFUSION, SOUL_HOPELESS, SOUL_TOLNA, SOUL_RESCUE, SOUL_FINISH)));
		var outside = new RegionalRoute(client, null, SOUL_START.destination).extend(empty(), Set.of());
		assertTrue(outside.chains.contains(List.of(SOUL_ENTER, SOUL_CONFUSION, SOUL_HOPELESS, SOUL_TOLNA, SOUL_RESCUE, SOUL_FINISH)));
		when(client.getVarbitValue(VarbitID.SOULBANE_PROG)).thenReturn(12);
		assertTrue(new RegionalRoute(client, null, SOUL_START.destination).extend(empty(), Set.of()).chains.contains(List.of(SOUL_FINISH)));
	}

	@Test
	void towerOfLifeResumesIndependentMachineStatesAndPacksOnlyMissingParts()
	{
		statuses.put(QuestHelperQuest.TOWER_OF_LIFE, 0);
		when(client.getVarbitValue(VarbitID.TOL_PROG)).thenReturn(8);
		when(client.getVarbitValue(VarbitID.TOL_PRES_PROG)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.TOL_PIPE_PROG)).thenReturn(1);
		var supplies = new java.util.ArrayList<TripSupplies.Stack>();
		supplies.add(stack(ItemID.HAMMER));
		supplies.add(stack(ItemID.POH_SAW));
		for (int bar = 0; bar < 5; bar++) supplies.add(stack(ItemID.TOL_BAR));
		var bag = new TripSupplies.Snapshot(supplies, List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, TOL_CAGE_PARTS.destination);
		var route = model.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(TOL_FINISH)).findFirst().orElseThrow();
		assertEquals(List.of(TOL_PIPE_FIX, TOL_CAGE_PARTS, TOL_CAGE_BUILD, TOL_CAGE_FIX, TOL_REPORT), route.subList(0, 5));
		var pack = TripSupplies.regionalPack(bag, TOL_CAGE_PARTS, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getAction() == TripSupplies.Action.OBTAIN
			&& e.getItemId() == ItemID.TOL_GLUE && e.getQuantity() == 4));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getAction() == TripSupplies.Action.OBTAIN
			&& e.getItemId() == ItemID.TOL_BAR));
	}

	@Test
	void cabinFeverRepairsOnlyOutstandingHullStagesAndUsesShipStockAtSea()
	{
		statuses.put(QuestHelperQuest.CABIN_FEVER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CABIN_FEVER.getId())).thenReturn(50);
		when(client.getVarbitValue(VarbitID.FEVER_HOLE_1)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.FEVER_HOLE_2)).thenReturn(1);
		var bank = new TripSupplies.Snapshot(List.of(stack(ItemID.HAMMER)), List.of(),
			Optional.of(List.of(stack(ItemID.FEVER_REPAIR_PLANK), stack(ItemID.SWAMPPASTE))), false);
		var model = new RegionalRoute(client, bank, CFV_REPAIR_KIT.destination);
		var route = model.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(CFV_REPAIR_REPORT)).findFirst().orElseThrow();
		assertEquals(List.of(CFV_REPAIR_KIT, CFV_SEAL_TWO, CFV_PLANK_THREE, CFV_SEAL_THREE, CFV_REPAIR_REPORT),
			route.subList(0, 5));
		var pack = TripSupplies.regionalPack(bank, CFV_REPAIR_KIT, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.FEVER_REPAIR_PLANK && e.getQuantity() == 2));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.FEVER_TACK && e.getQuantity() == 10));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.SWAMPPASTE && e.getQuantity() == 2));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void cabinFeverRespectsLoadedAmmunitionAndSeparatesCleaningFromRestocking()
	{
		statuses.put(QuestHelperQuest.CABIN_FEVER, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_CABIN_FEVER.getId())).thenReturn(110);
		when(client.getVarbitValue(VarbitID.FEVER_CANNON)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.FEVER_CANNON_AMMO)).thenReturn(2);
		var noTinderbox = new TripSupplies.Snapshot(List.of(stack(ItemID.FEVER_CANNON_PROD)), List.of(), Optional.empty(), false);
		var missing = new RegionalRoute(client, noTinderbox, CFV_CANISTER.destination);
		var missingRoute = missing.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(CFV_CANISTER)).findFirst().orElseThrow();
		assertEquals(CFV_CANISTER_KIT, missingRoute.get(0));
		assertEquals(List.of(ItemID.TINDERBOX), TripSupplies.regionalPack(noTinderbox, CFV_CANISTER_KIT, missing).entries.stream()
			.filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN).map(TripSupplies.Entry::getItemId)
			.collect(java.util.stream.Collectors.toList()));
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.FEVER_CANNON_PROD), stack(ItemID.TINDERBOX)),
			List.of(), Optional.empty(), false);
		var loaded = new RegionalRoute(client, bag, CFV_CANISTER.destination).extend(empty(), Set.of());
		assertEquals(CFV_CANISTER, loaded.chains.stream().filter(c -> c.contains(CFV_CANISTER)).findFirst().orElseThrow().get(0));
		when(client.getVarbitValue(VarbitID.FEVER_CANNON_CLEAN)).thenReturn(1);
		var dirty = new RegionalRoute(client, bag, CFV_CANISTER.destination).extend(empty(), Set.of());
		assertEquals(CFV_CLEAN, dirty.chains.stream().filter(c -> c.contains(CFV_CANISTER)).findFirst().orElseThrow().get(0));
	}

	@Test
	void brainRobberyResumesTheCrateAndCountsOnlyMissingWoodenCats()
	{
		statuses.put(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_GREAT_BRAIN_ROBBERY.getId())).thenReturn(60);
		when(client.getVarbitValue(VarbitID.BRAIN_FENK_PUZZLE)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.BRAIN_CRATE)).thenReturn(3);
		var carried = new java.util.ArrayList<TripSupplies.Stack>();
		for (int i = 0; i < 8; i++) carried.add(stack(ItemID.BRAIN_INV_WOODEN_CAT));
		var bag = new TripSupplies.Snapshot(carried, List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, BRA_FILL.destination);
		var route = model.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(BRA_FILL)).findFirst().orElseThrow();
		assertEquals(List.of(BRA_CATS, BRA_FILL, BRA_WHISTLE, BRA_SHIP), route.subList(0, 4));
		assertFalse(route.contains(BRA_RUFUS));
		assertFalse(route.contains(BRA_WALLS));
		assertFalse(route.contains(BRA_BOTTOM));
		assertTrue(TripSupplies.regionalPack(bag, BRA_CATS, model).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.WOODPLANK && e.getQuantity() == 2));
		assertTrue(TripSupplies.regionalPack(bag, BRA_FILL, model).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.BRAIN_INV_WOODEN_CAT && e.getAction() == TripSupplies.Action.OBTAIN
				&& e.getQuantity() == 2 && e.getDetail().isEmpty()));
	}

	@Test
	void brainRobberyUsesOwnedCatMaterialsOnAStandardAccountThatCanCraftThem()
	{
		statuses.put(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_GREAT_BRAIN_ROBBERY.getId())).thenReturn(60);
		when(client.getVarbitValue(VarbitID.BRAIN_FENK_PUZZLE)).thenReturn(3);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(16);
		var supplies = new java.util.ArrayList<TripSupplies.Stack>();
		for (int i = 0; i < 10; i++)
		{
			supplies.add(stack(ItemID.WOODPLANK));
			supplies.add(stack(ItemID.FUR));
		}
		var items = new TripSupplies.Snapshot(supplies, List.of(), Optional.empty(), false, true);
		var ready = new RegionalRoute(client, items, BRA_FILL.destination);
		var craft = TripSupplies.regionalPack(items, BRA_CATS, ready);
		assertTrue(craft.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOODPLANK && entry.getQuantity() == 10));
		assertTrue(craft.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.FUR && entry.getQuantity() == 10));
		assertFalse(craft.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRAIN_INV_WOODEN_CAT));
		assertTrue(craft.instructions.stream().noneMatch(instruction -> instruction.contains("crafting table")));

		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(15);
		var partlyStocked = new TripSupplies.Snapshot(supplies, List.of(), Optional.of(List.of(
			stack(ItemID.BRAIN_INV_WOODEN_CAT), stack(ItemID.BRAIN_INV_WOODEN_CAT))), false, true);
		var underLevel = new RegionalRoute(client, partlyStocked, BRA_FILL.destination);
		var buy = TripSupplies.regionalPack(partlyStocked, BRA_CATS, underLevel);
		assertTrue(buy.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRAIN_INV_WOODEN_CAT
			&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 2));
		assertTrue(buy.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRAIN_INV_WOODEN_CAT
			&& entry.getAction() == TripSupplies.Action.BUY && entry.getQuantity() == 8 && entry.getDetail().isEmpty()));
	}

	@Test
	void brainRobberyUsesCommittedToolsAndTheActualBlessedLampId()
	{
		statuses.put(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_GREAT_BRAIN_ROBBERY.getId())).thenReturn(90);
		when(client.getVarbitValue(VarbitID.BRAIN_BARREL_SETUP)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.BRAIN_CLAMP_GIVEN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BRAIN_TONGS_GIVEN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BRAIN_JARS_GIVEN)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.BRAIN_STAPLES_GIVEN)).thenReturn(30);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.BRAIN_INV_BELL_JAR)), List.of(), Optional.empty(), false);
		var model = new RegionalRoute(client, bag, BRA_TOOLS_HAND_IN.destination);
		assertEquals(BRA_TOOLS_HAND_IN, model.extend(empty(), Set.of()).chains.stream()
			.filter(c -> c.contains(BRA_FINISH)).findFirst().orElseThrow().get(0));
		var pack = TripSupplies.regionalPack(bag, BRA_TOOLS_HAND_IN, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.BRAIN_INV_BELL_JAR && e.getQuantity() == 1));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.BRAIN_INV_SKULL_STAPLE));

		statuses.put(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, 2);
		var lamp = new TripSupplies.Snapshot(List.of(stack(ItemID.BRAIN_BLESSED_LAMP)), List.of(), Optional.empty(), false);
		assertTrue(new RegionalRoute(client, lamp, BRA_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(BRA_LAMP)));
		assertFalse(new RegionalRoute(client, null, BRA_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(BRA_LAMP)));
	}

	@Test
	void rumDealUsesThePlantedPatchAndCreditsMixedCreaturesAgainstTheBarrelCount()
	{
		statuses.put(QuestHelperQuest.RUM_DEAL, 0);
		when(client.getVarbitValue(VarbitID.DEAL_FARMING)).thenReturn(4);
		when(client.getVarpValue(QuestVarPlayer.QUEST_RUM_DEAL.getId())).thenReturn(4);
		var growing = new RegionalRoute(client, null, RUM_PLANT.destination);
		var growRoute = growing.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(RUM_WAIT)).findFirst().orElseThrow();
		assertEquals(RUM_WAIT, growRoute.get(0));
		assertTrue(growing.passiveWait(RUM_WAIT));
		assertFalse(growRoute.contains(RUM_PLANT));

		when(client.getVarpValue(QuestVarPlayer.QUEST_RUM_DEAL.getId())).thenReturn(11);
		when(client.getVarbitValue(VarbitID.DEAL_BARREL)).thenReturn(3);
		when(client.getBoostedSkillLevel(Skill.FISHING)).thenReturn(49);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.DEAL_SLUGLING), stack(ItemID.DEAL_KARAMTHULHU)),
			List.of(), Optional.empty(), true);
		var deposited = new RegionalRoute(client, bag, RUM_ADD_SLUGS.destination).extend(empty(), Set.of());
		assertEquals(RUM_ADD_SLUGS, deposited.chains.stream().filter(c -> c.contains(RUM_LEVER)).findFirst().orElseThrow().get(0));
		var drops = new RegionalRoute(client, null, RUM_SWABS.destination).extend(empty(), Set.of());
		assertEquals(RUM_SWABS, drops.chains.stream().filter(c -> c.contains(RUM_LEVER)).findFirst().orElseThrow().get(0));
	}

	@Test
	void rumDealChecksPrayerPointsBeforeBlessingAndKeepsAnAlreadyBlessedWrench()
	{
		statuses.put(QuestHelperQuest.RUM_DEAL, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_RUM_DEAL.getId())).thenReturn(13);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(46);
		var drained = new RegionalRoute(client, null, RUM_BLESS.destination).extend(empty(), Set.of());
		assertTrue(drained.blocked.get(RUM_BLESS).contains("47 current Prayer points"));

		var blessed = new TripSupplies.Snapshot(List.of(stack(ItemID.DEAL_WRENCH_BLESSED)), List.of(), Optional.empty(), true);
		var ready = new RegionalRoute(client, blessed, RUM_CONTROL.destination).extend(empty(), Set.of());
		assertEquals(RUM_CONTROL, ready.chains.stream().filter(c -> c.contains(RUM_SPIRIT)).findFirst().orElseThrow().get(0));
	}

	@Test
	void pirateTreasureUsesObservedShipmentProgressAndPreservesUncertainState()
	{
		statuses.put(QuestHelperQuest.PIRATES_TREASURE, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_PIRATES_TREASURE.getId())).thenReturn(1);
		var unknown = new RegionalRoute(client, null, PTR_RETURN.destination, false).extend(empty(), Set.of());
		assertTrue(unknown.chains.contains(List.of(PTR_SYNC)));
		assertFalse(RegionalRoute.inventoryAction(PTR_SYNC));

		var resumed = new PirateTreasureProgress(com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress.RETURN,
			item -> item == ItemID.WHITE_APRON ? 1 : 0);
		assertEquals(List.of(PTR_RETURN, PTR_SHOP, PTR_DELIVER, PTR_CHEST, PTR_READ, PTR_FINISH), resumed.remaining(1));
		var partial = new PirateTreasureProgress(com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress.FILL,
			item -> item == ItemID.BANANA ? 10 : 0);
		assertEquals(PTR_FILL, partial.remaining(1).get(0));
	}

	@Test
	void zogreFleshEatersUsesTheEvidenceFlagsAndSkipsTheFightWithAnObservedArtefact()
	{
		statuses.put(QuestHelperQuest.ZOGRE_FLESH_EATERS, 0);
		when(client.getVarbitValue(VarbitID.ZOGRE)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.THZFE_PRISMSEARCH)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.THZFE_SHOWNHAMBOOK)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.THZFE_SHOWNNECROBOOK)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.THZFE_SHOWNSIGNEDPORTRAIT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.THZFE_SHOWNTANKARD)).thenReturn(1);
		var proof = new RegionalRoute(client, null, ZOG_PROOF.destination).extend(empty(), Set.of());
		var route = proof.chains.stream().filter(c -> c.contains(ZOG_FINISH)).findFirst().orElseThrow();
		assertEquals(ZOG_PROOF, route.get(0));
		assertFalse(route.contains(ZOG_PRISM));
		assertFalse(route.contains(ZOG_DRAW));
		assertTrue(route.contains(ZOG_FIGHT));

		when(client.getVarbitValue(VarbitID.ZOGRE)).thenReturn(12);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.ZOGRE_ARTIFACTS)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, bag, ZOG_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(ZOG_FINISH)));
	}

	@Test
	void zogreFleshEatersOpensTheRecoveredBackpackAndPacksTheRemainingTankard()
	{
		statuses.put(QuestHelperQuest.ZOGRE_FLESH_EATERS, 0);
		when(client.getVarbitValue(VarbitID.ZOGRE)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.THZFE_PRISMSEARCH)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.THZFE_SHOWNHAMBOOK)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.THZFE_SHOWNNECROBOOK)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.THZFE_SHOWNSIGNEDPORTRAIT)).thenReturn(1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.ZOGRE_BRENTLE_VAHN_BACKPACK)),
			List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, bag, ZOG_PROOF.destination);
		var remaining = model.zogre.remaining(3);
		assertEquals(List.of(ZOG_BACKPACK, ZOG_PROOF), remaining.subList(0, 2));
		assertFalse(remaining.contains(ZOG_ENTER));
		assertFalse(remaining.contains(ZOG_SKELETON));
		var pack = TripSupplies.regionalPack(bag, ZOG_PROOF, model);
		assertEquals(1, pack.entries.size());
		assertEquals(ItemID.ZOGRE_DRAGON_TANKARD, pack.entries.get(0).getItemId());
	}

	@Test
	void impCatcherCreditsBankedBeadsAndSourcesOnlyTheMissingColourForAnIronman()
	{
		statuses.put(QuestHelperQuest.IMP_CATCHER, 1);
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.BLACK_BEAD)), List.of(),
			Optional.of(List.of(stack(ItemID.WHITE_BEAD), stack(ItemID.YELLOW_BEAD))), true);
		var model = new RegionalRoute(client, bag, MIZGOG_FINISH.destination, false);
		assertTrue(model.extend(empty(), Set.of()).chains.contains(List.of(MIZGOG_BEADS, MIZGOG_FINISH)));
		var pack = TripSupplies.regionalPack(bag, MIZGOG_BEADS, model);
		assertEquals(List.of(ItemID.RED_BEAD), pack.entries.stream().filter(e -> e.getAction() == TripSupplies.Action.OBTAIN)
			.map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
		assertTrue(pack.entries.stream().noneMatch(e -> e.getAction() == TripSupplies.Action.BUY));
	}

	@Test
	void knightsSwordProjectsDoricForBluriteAndUsesObservedOreWithoutFurtherMining()
	{
		statuses.put(QuestHelperQuest.THE_KNIGHTS_SWORD, 0);
		statuses.put(QuestHelperQuest.DORICS_QUEST, 1);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_KNIGHTS_SWORD.getId())).thenReturn(6);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(9);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(9);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(Experience.getXpForLevel(9));
		var gated = new RegionalRoute(client, null, KNIGHT_FORGE.destination, false).extend(empty(), Set.of());
		assertEquals(Set.of(DORIC_DELIVER), gated.requires.get(KNIGHT_ORE));
		var bag = new TripSupplies.Snapshot(List.of(stack(ItemID.BLURITE_ORE)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, bag, KNIGHT_FORGE.destination, false).extend(empty(), Set.of())
			.chains.contains(List.of(KNIGHT_FORGE, KNIGHT_FINISH)));
	}

	@Test
	void witchsPotionKeepsOrdinaryIngredientsInThePackUntilHettyAcceptsThem()
	{
		statuses.put(QuestHelperQuest.WITCHS_POTION, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_WITCHS_POTION.getId())).thenReturn(1);
		var carried = List.of(stack(ItemID.RATS_TAIL), stack(ItemID.BURNT_MEAT));
		var banked = Optional.of(List.of(stack(ItemID.EYE_OF_NEWT)));
		var bag = new TripSupplies.Snapshot(carried, List.of(), banked, true);
		var model = new RegionalRoute(client, bag, HETTY_START.destination, false);
		assertTrue(model.extend(empty(), Set.of()).chains.contains(List.of(HETTY_HAND_IN, HETTY_FINISH)));
		var pack = TripSupplies.regionalPack(bag, HETTY_HAND_IN, model);
		assertEquals(List.of(ItemID.ONION), pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN)
			.map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
		assertEquals(List.of(ItemID.EYE_OF_NEWT), pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW)
			.map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
		var standard = new TripSupplies.Snapshot(carried, List.of(), banked, false);
		var standardPack = TripSupplies.regionalPack(standard, HETTY_HAND_IN,
			new RegionalRoute(client, standard, HETTY_START.destination, false));
		assertEquals(List.of(ItemID.ONION), standardPack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.BUY)
			.map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
		when(client.getVarpValue(QuestVarPlayer.QUEST_WITCHS_POTION.getId())).thenReturn(2);
		assertTrue(new RegionalRoute(client, null, HETTY_START.destination, false).extend(empty(), Set.of())
			.chains.contains(List.of(HETTY_FINISH)));
	}

	@Test
	void skippyRecognisesPreparedTeaAndTheAcceptedTeaHandIn()
	{
		statuses.put(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, 0);
		when(client.getVarbitValue(VarbitID.SKIPPY_STATE)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(19);
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(Experience.getXpForLevel(19));
		var prepared = new TripSupplies.Snapshot(List.of(stack(ItemID.BOWL_NETTLETEA), stack(ItemID.HANGOVER_CURE)),
			List.of(), Optional.empty(), true);
		var ready = new RegionalRoute(client, prepared, SKIP_SOBER.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.contains(List.of(SKIP_TEA, SKIP_FINISH)));
		when(client.getVarbitValue(VarbitID.SKIPPY_STATE)).thenReturn(2);
		var teaAccepted = new RegionalRoute(client, prepared, SKIP_SOBER.destination).extend(empty(), Set.of());
		assertTrue(teaAccepted.chains.contains(List.of(SKIP_FINISH)));
		when(client.getVarbitValue(VarbitID.SKIPPY_STATE)).thenReturn(1);
		var missing = new RegionalRoute(client, null, SKIP_SOBER.destination).extend(empty(), Set.of());
		assertTrue(missing.blocked.get(SKIP_BREW).contains("Cooking 20"));
	}

	@Test
	void feastOpeningUsesBaseCookingAndCanProjectTheOriginalCookHandIn()
	{
		statuses.put(COOKS_ASSISTANT, 0);
		statuses.put(RECIPE_FOR_DISASTER_START, 1);
		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(9);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(12);
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(Experience.getXpForLevel(9));
		var model = new RegionalRoute(client, null, RFO_START.destination);
		assertTrue(model.extend(empty(), Set.of()).blocked.get(RFO_START).contains("Cook's Assistant"));
		assertTrue(model.extend(empty(), Set.of()).blocked.get(RFO_START).contains("base Cooking 10"));
		var cook = new HouseRoute.Plan(List.of(List.of(FINISH_COOK)), Map.of(), Map.of());
		var route = model.extend(cook, Set.of());
		assertEquals(Set.of(FINISH_COOK), route.requires.get(RFO_START));
		assertEquals(Set.of(RFO_START), route.requires.get(RFO_ALE));
		assertEquals(Set.of(RFO_ALE, RFO_NEWT, RFO_TOMATO, RFO_DIRTY), route.requires.get(RFO_HAND_IN));
		assertEquals(Set.of(RFO_FRUIT, RFO_ASHES), route.requires.get(RFO_DIRTY));
	}

	@Test
	void feastOpeningResumesPreparedIngredientsAndStopsSourcingAfterHandIn()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 0);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(1);
		var prepared = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_FRUIT_BLAST), stack(ItemID.EYE_OF_NEWT),
			stack(ItemID.GREENMANS_ALE), stack(ItemID.ROTTEN_TOMATO)), List.of(), Optional.empty(), true);
		var underway = new RegionalRoute(client, prepared, RFO_START.destination).extend(empty(), Set.of());
		assertTrue(underway.chains.contains(List.of(RFO_HAND_IN, RFO_FINISH)));
		assertFalse(underway.chains.stream().anyMatch(c -> c.contains(RFO_START) || c.contains(RFO_FRUIT)));
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(2);
		assertTrue(new RegionalRoute(client, null, RFO_START.destination).extend(empty(), Set.of()).chains.contains(List.of(RFO_FINISH)));
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		assertFalse(new RegionalRoute(client, null, RFO_START.destination).extend(empty(), Set.of()).chains.stream().anyMatch(c -> c.contains(RFO_FINISH)));
	}

	@Test
	void feastOpeningRejectsPremadeDrinksAndResumesAMixedCocktail()
	{
		statuses.put(RECIPE_FOR_DISASTER_START, 0);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(1);
		var mixed = new TripSupplies.Snapshot(List.of(stack(ItemID.PREMADE_FRUIT_BLAST), stack(ItemID.UNFINISHED_FRUIT_BLAST1),
			stack(ItemID.LEMON_SLICES)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, mixed, RFO_FRUIT.destination);
		assertTrue(model.extend(empty(), Set.of()).chains.contains(List.of(RFO_FRUIT)));
		var pack = TripSupplies.regionalPack(mixed, RFO_FRUIT, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.COCKTAIL_GLASS_EMPTY));
		assertFalse(pack.entries.stream().anyMatch(e -> Set.of(ItemID.PREMADE_FRUIT_BLAST, ItemID.COCKTAIL_SHAKER, ItemID.PINEAPPLE,
			ItemID.ORANGE, ItemID.LEMON, ItemID.KNIFE, ItemID.COINS).contains(e.getItemId())));
	}

	@Test
	void uzerGolemResumesAPartialClayRepairAndAcceptsTheVisibleCraftingBoost()
	{
		statuses.put(THE_GOLEM, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_THE_GOLEM.getId())).thenReturn(1);
		when(client.getVarbitValue(VarbitID.GOLEM_CLAY)).thenReturn(2);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(18);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(19);
		var clay = new TripSupplies.Snapshot(List.of(stack(ItemID.SOFTCLAY)), List.of(), Optional.empty(), true);
		var blocked = new RegionalRoute(client, clay, GLM_REPAIR.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(GLM_REPAIR).contains("Crafting 20"));
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(20);
		var ready = new RegionalRoute(client, clay, GLM_REPAIR.destination);
		assertFalse(ready.extend(empty(), Set.of()).blocked.containsKey(GLM_REPAIR));
		var entries = TripSupplies.regionalPack(clay, GLM_REPAIR, ready).entries;
		assertTrue(entries.stream().anyMatch(e -> e.getItemId() == ItemID.SOFTCLAY && e.getAction() == TripSupplies.Action.OBTAIN && e.getQuantity() == 1));
	}

	@Test
	void uzerGolemUsesLiveMuseumAndTempleEvidence()
	{
		statuses.put(THE_GOLEM, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_THE_GOLEM.getId())).thenReturn(3);
		when(client.getVarbitValue(VarbitID.GOLEM_RETRIEVED_STATUETTE)).thenReturn(1);
		var key = new TripSupplies.Snapshot(List.of(stack(ItemID.GOLEM_STATUETTEKEY)), List.of(), Optional.of(List.of()), true);
		var replacement = new RegionalRoute(client, key, GLM_CABINET.destination).extend(empty(), Set.of());
		assertEquals(GLM_CABINET, replacement.chains.stream().filter(c -> c.contains(GLM_FINISH)).findFirst().orElseThrow().get(0));
		when(client.getVarbitValue(QuestVarbits.QUEST_THE_GOLEM.getId())).thenReturn(4);
		when(client.getVarbitValue(VarbitID.GOLEM_STATUETTESTATUSD)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.GOLEM_STATUETTESTATUSB)).thenReturn(1);
		var model = new RegionalRoute(client, key, GLM_EAST_S.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(GLM_WEST_N, model.interiorStop(plan.chains));
		assertFalse(plan.chains.stream().anyMatch(c -> c.contains(GLM_EAST_S) || c.contains(GLM_WEST_S)));
	}

	@Test
	void uzerStormProjectsGolemCraftingXpAndWaitsForItsCompletedHandIn()
	{
		statuses.put(THE_GOLEM, 0);
		statuses.put(SHADOW_OF_THE_STORM, 1);
		when(client.getVarbitValue(QuestVarbits.QUEST_THE_GOLEM.getId())).thenReturn(7);
		when(client.getVarbitValue(VarbitID.GOLEM_HEAD_OPEN)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(29);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(29);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(30) - 800);
		var program = new TripSupplies.Snapshot(List.of(stack(ItemID.GOLEM_PROGRAM)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, program, GLM_FINISH.destination);
		var plan = model.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(GLM_FINISH)));
		assertEquals(Set.of(GLM_FINISH), plan.requires.get(STORM_START));
		assertEquals(Set.of(GLM_FINISH), plan.requires.get(STORM_SIGIL));
		assertTrue(model.extend(empty(), Set.of(GLM_FINISH)).blocked.get(STORM_START).contains("The Golem"));
		assertEquals(Map.of(Skill.CRAFTING, 1000, Skill.THIEVING, 1000), RegionalRoute.rewards(THE_GOLEM));
	}

	@Test
	void uzerStormCountsUsableBlackClothesInDistinctSlots()
	{
		statuses.put(SHADOW_OF_THE_STORM, 0);
		when(client.getVarbitValue(VarbitID.AGRITH_QUEST)).thenReturn(20);
		when(client.getRealSkillLevel(Skill.DEFENCE)).thenReturn(1);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.AGRITH_SILVERLIGHT_DYED), stack(ItemID.BLACK_PLATEBODY),
			stack(ItemID.PRIEST_GOWN), stack(ItemID.BLACKROBETOP)), List.of(stack(ItemID.BLACK_CAPE)), Optional.of(List.of()), true);
		var model = new RegionalRoute(client, stock, STORM_DAVE.destination);
		var pack = TripSupplies.regionalPack(stock, STORM_DAVE, model);
		assertEquals(1, pack.entries.stream().filter(e -> e.getAction() == TripSupplies.Action.OBTAIN).count());
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.BLACKWIZHAT));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.BLACK_PLATEBODY || e.getItemId() == ItemID.BLACKROBETOP));
	}

	@Test
	void uzerStormKeepsASigilForThePlayerAndSkipsARecruitWhoAlreadyReturned()
	{
		statuses.put(SHADOW_OF_THE_STORM, 0);
		when(client.getVarbitValue(VarbitID.AGRITH_QUEST)).thenReturn(90);
		when(client.getVarbitValue(VarbitID.AGRITH_CONVINCED_DAVE)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.AGRITH_BADDEN_UZER)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.AGRITH_CONVINCED_GOLEM)).thenReturn(2);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.AGRITH_SIGIL), stack(ItemID.AGRITH_SILVERLIGHT_DYED)),
			List.of(), Optional.of(List.of()), true);
		var model = new RegionalRoute(client, stock, STORM_REEN_BACK.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(List.of(STORM_GATHER_SIGILS, STORM_REEN_BACK, STORM_INVITE_GOLEM, STORM_READY,
			STORM_SUMMON, STORM_BOSS, STORM_FINISH), plan.chains.stream().filter(c -> c.contains(STORM_FINISH)).findFirst().orElseThrow());
		assertEquals(1, model.uzer.sigilsToCollect());
		assertTrue(RegionalRoute.rewards(SHADOW_OF_THE_STORM).isEmpty());
	}

	@Test
	void uzerCarpetRequiresTheGolemAndEnoughCoins()
	{
		var from = new WorldPoint(3310, 3108, 0);
		var coins = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.COINS, 200, false)), List.of(), Optional.empty(), false);
		statuses.put(THE_GOLEM, 1);
		var locked = new RegionalRoute(client, coins, from).desert;
		assertNull(locked.firstLeg(from, DesertTravel.UZER_RUG, true));
		var projected = locked.withUzer(true).firstLeg(from, DesertTravel.UZER_RUG, true);
		assertEquals(DesertTravel.UZER_RUG, projected.arrival);
		assertEquals(200, projected.coins);
		statuses.put(THE_GOLEM, 2);
		assertEquals(DesertTravel.UZER_RUG, new RegionalRoute(client, coins, from).desert.firstLeg(from, DesertTravel.UZER_RUG, true).arrival);
		assertNull(new RegionalRoute(client, null, from).desert.firstLeg(from, DesertTravel.UZER_RUG, true));
	}

	@Test
	void witchHouseRecoversTheBallAfterBeingCaughtWithoutRepeatingTheFight()
	{
		statuses.put(WITCHS_HOUSE, 0);
		when(client.getVarpValue(VarPlayerID.BALLQUEST)).thenReturn(6);
		var lost = new RegionalRoute(client, null, WH_START.destination).extend(empty(), Set.of());
		assertTrue(lost.chains.contains(List.of(WH_KEY, WH_ENTER, WH_FOUNTAIN, WH_SHED, WH_BALL, WH_FINISH)));
		var returned = new TripSupplies.Snapshot(List.of(stack(ItemID.BALL)), List.of(), Optional.empty(), false);
		var ready = new RegionalRoute(client, returned, WH_START.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.contains(List.of(WH_FINISH)));
		assertEquals(Map.of(Skill.HITPOINTS, 6325), RegionalRoute.rewards(WITCHS_HOUSE));
		assertEquals(4, RegionalRoute.questPointsAt(WH_FINISH));
	}

	@Test
	void witchHouseResumesFromTheMagnetAndPacksCheeseWithoutAnotherPairOfGloves()
	{
		statuses.put(WITCHS_HOUSE, 0);
		when(client.getVarpValue(VarPlayerID.BALLQUEST)).thenReturn(2);
		var magnet = new TripSupplies.Snapshot(List.of(stack(ItemID.MAGNET)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, magnet, WH_MOUSE.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(WH_MOUSE, model.interiorStop(plan.chains));
		var pack = TripSupplies.regionalPack(magnet, WH_MOUSE, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.CHEESE));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.LEATHER_GLOVES));
	}

	@Test
	void desertTwoRequiresBaseLevelsAndOrdersTheProjectedPrerequisiteHandIn()
	{
		statuses.put(DESERT_TREASURE_II, 1);
		statuses.put(ENAKHRAS_LAMENT, 0);
		when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(65);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(80);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(80);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(69);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(69));
		var blocked = new RegionalRoute(client, null, DT2_START.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(DT2_START).contains("base Thieving 70"));
		var thieving = blocked.skillGaps.stream().filter(gap -> gap.getCheckpoint() == DT2_START && gap.getSkill() == Skill.THIEVING)
			.findFirst().orElseThrow();
		assertEquals(Experience.getXpForLevel(70) - Experience.getXpForLevel(69), thieving.getXpAfterRewards());

		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(70);
		var forecast = new RegionalRoute(client, null, DT2_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(EL_FINISH), forecast.requires.get(DT2_BOOK));
		assertEquals(Set.of(DT2_FROST), forecast.requires.get(DT2_V_ELISSA));
		assertEquals(Set.of(DT2_V_RETURN, DT2_L_RETURN, DT2_D_RETURN, DT2_W_RETURN), forecast.requires.get(DT2_AMBUSH));
		assertEquals(5, RegionalRoute.questPointsAt(DT2_FINISH));
	}

	@Test
	void desertTwoResumesOnlyMissingTotemsAndBudgetsTheirRemainingRunes()
	{
		statuses.put(DESERT_TREASURE_II, 0);
		when(client.getVarbitValue(VarbitID.DT2)).thenReturn(30);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DT2_WAR_ROOM_BLOOD_TOTEM)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DT2_WAR_ROOM_SHADOW_TOTEM)).thenReturn(1);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.DT2_UNCHARGED_CELL)),
			List.of(stack(ItemID.STAFF_OF_AIR)), Optional.empty(), true);
		var model = new RegionalRoute(client, stock, DT2_GOLEM.destination);
		var branch = model.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(DT2_FROST)).findFirst().orElseThrow();
		assertEquals(List.of(DT2_SMOKE, DT2_ICE, DT2_IMBUE, DT2_CHARGE), branch.subList(0, 4));
		var pack = TripSupplies.regionalPack(stock, DT2_SMOKE, model);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.CHAOSRUNE && e.getQuantity() == 8));
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.WATERRUNE && e.getQuantity() == 4));
		assertFalse(pack.entries.stream().anyMatch(e -> Set.of(ItemID.BLOODRUNE, ItemID.SOULRUNE, ItemID.AIRRUNE).contains(e.getItemId())));

		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		assertEquals(DT2_BOOK, new RegionalRoute(client, stock, DT2_GOLEM.destination).desertTwo.opening().get(0));
	}

	@Test
	void desertTwoUsesScarPuzzleFlagsOnlyInTheCurrentChamber()
	{
		statuses.put(DESERT_TREASURE_II, 0);
		when(client.getVarbitValue(VarbitID.DT2)).thenReturn(60);
		when(client.getVarbitValue(VarbitID.DT2_SCAR)).thenReturn(26);
		when(client.getVarbitValue(VarbitID.DT2_SCAR_MAZE_CHALLENGE_1_DONE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DT2_SCAR_MAZE_CHALLENGE_2_DONE)).thenReturn(1);
		var model = new RegionalRoute(client, null, DT2_L_NERVES.destination);
		var plan = model.extend(empty(), Set.of());
		var branch = plan.chains.stream().filter(c -> c.contains(DT2_L_RETURN)).findFirst().orElseThrow();
		assertEquals(List.of(DT2_L_SUMMON, DT2_L_BOAT2, DT2_L_TABLET3, DT2_L_MEMORY, DT2_L_LEECH), branch.subList(0, 5));
		assertEquals(DT2_L_SUMMON, model.interiorStop(plan.chains));
	}

	@Test
	void desertTwoUsesTheObservedPrisonKeyAndCanContinueOtherExpeditionsWhenOneIsSkipped()
	{
		statuses.put(DESERT_TREASURE_II, 0);
		when(client.getVarbitValue(VarbitID.DT2)).thenReturn(42);
		when(client.getVarbitValue(VarbitID.DT2_GHORROCK)).thenReturn(24);
		when(client.getVarbitValue(VarbitID.DT2_STRANGLEWOOD)).thenReturn(56);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.DT2_GHORROCK_RUBY_KEY)), List.of(), Optional.empty(), false);
		var model = new RegionalRoute(client, stock, DT2_D_DIAMOND.destination);
		var plan = model.extend(empty(), Set.of(DT2_L_TEMPLE));
		assertEquals(DT2_D_DIAMOND, model.interiorStop(plan.chains));
		assertFalse(plan.chains.stream().anyMatch(c -> c.contains(DT2_V_RETURN) || c.contains(DT2_FINISH)));
		assertTrue(plan.chains.stream().anyMatch(c -> c.contains(DT2_W_RETURN)));
		assertTrue(plan.blocked.get(DT2_FINISH).contains("medallion expedition"));
	}

	@Test
	void desertTwoCanResumeThePrisonCellAndFindTheVaultFairyRing()
	{
		statuses.put(DESERT_TREASURE_II, 0);
		when(client.getVarbitValue(VarbitID.DT2)).thenReturn(42);
		when(client.getVarbitValue(VarbitID.DT2_GHORROCK)).thenReturn(8);
		var jailed = new RegionalRoute(client, null, DT2_D_CELL.destination);
		assertEquals(DT2_D_CELL, jailed.interiorStop(jailed.extend(empty(), Set.of()).chains));
		assertFalse(jailed.desertTwo.travellingToWeiss(DT2_D_CELL));
		var mainland = new RegionalRoute(client, null, DT2_START.destination);
		assertTrue(mainland.desertTwo.travellingToWeiss(DT2_D_CELL));
		assertEquals(WeissProgress.LANDING, WeissProgress.arrival(WeissProgress.DOCK, false).arrival);
		assertEquals(NORTH_SNOWFLAKE.destination, WeissProgress.arrival(DT2_START.destination, true).arrival);
		var ring = FairyTravel.best(FairyTravel.SHED, DT2_START.destination, new FairyTravel.Access(true, true, false, false));
		assertNotNull(ring);
		assertTrue(ring.instruction.contains("DLQ"));
	}

	@Test
	void desertTwoDistinguishesCapturedEquipmentAndTheFinalVaultFight()
	{
		statuses.put(DESERT_TREASURE_II, 0);
		when(client.getVarbitValue(VarbitID.DT2)).thenReturn(90);
		when(client.getVarbitValue(VarbitID.DT2_HIDEOUT_GATE_UNLOCKED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HOLDING_INVENTORY_LOCATION)).thenReturn(1);
		var capture = new RegionalRoute(client, null, DT2_GEAR.destination);
		assertEquals(DT2_GEAR, capture.interiorStop(capture.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.HOLDING_INVENTORY_LOCATION)).thenReturn(0);
		var escaped = new RegionalRoute(client, null, DT2_ALTAR.destination);
		assertEquals(DT2_ALTAR, escaped.interiorStop(escaped.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(VarbitID.DT2)).thenReturn(112);
		var end = new RegionalRoute(client, null, DT2_FINISH.destination);
		assertTrue(end.extend(empty(), Set.of()).chains.contains(List.of(DT2_FINISH, DT2_LAMPS)));
	}

	@Test
	void desertTwoRetainsOnlyObservedUnspentLampsAfterCompletion()
	{
		statuses.put(DESERT_TREASURE_II, 2);
		var lamp = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.DT2_REWARD_LAMP, 2, false)),
			List.of(), Optional.empty(), false);
		var carrying = new RegionalRoute(client, lamp, DT2_FINISH.destination).extend(empty(), Set.of());
		assertTrue(carrying.chains.contains(List.of(DT2_LAMPS)));
		assertTrue(RegionalRoute.inventoryAction(DT2_LAMPS));
		assertFalse(new RegionalRoute(client, null, DT2_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(DT2_LAMPS)));
		assertTrue(RegionalRoute.rewards(DESERT_TREASURE_II).isEmpty());
	}

	@Test
	void enakhraStartsBeforeItsCraftingGateAndRejectsATemporaryCraftingBoost()
	{
		statuses.put(ENAKHRAS_LAMENT, 1);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(49);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(52);
		var plan = new RegionalRoute(client, null, EL_START.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(EL_START, EL_BASE_STONE)));
		assertTrue(plan.blocked.get(EL_BASE_CARVE).contains("base Crafting 50"));
		assertTrue(plan.blocked.containsKey(EL_FINISH));
	}

	@Test
	void enakhraResumesTheBodyFromAnObservedBankedIntermediate()
	{
		statuses.put(ENAKHRAS_LAMENT, 0);
		when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.ENAKH_STATUE_MULTIVAR)).thenReturn(1);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.CHISEL)), List.of(),
			Optional.of(List.of(stack(ItemID.ENAKH_SANDSTONE_HUGE_BODY))), true);
		var model = new RegionalRoute(client, stock, EL_START.destination);
		var chain = model.extend(empty(), Set.of()).chains.stream().filter(c -> c.contains(EL_FINISH)).findFirst().orElseThrow();
		assertEquals(List.of(EL_BODY_CARVE, EL_BODY_PLACE, EL_SHAPE), chain.subList(0, 3));
		assertTrue(TripSupplies.regionalPack(stock, EL_BODY_CARVE, model).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.ENAKH_SANDSTONE_HUGE_BODY && e.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void enakhraDistinguishesIronmanGraniteStockFromKnownShortage()
	{
		statuses.put(ENAKHRAS_LAMENT, 0);
		when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.ENAKH_STATUE_MULTIVAR)).thenReturn(3);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(44);
		var iron = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var standard = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), false);
		assertTrue(new RegionalRoute(client, iron, EL_START.destination).extend(empty(), Set.of()).blocked.get(EL_GRANITE).contains("Mining 45"));
		var standardRoute = new RegionalRoute(client, standard, EL_START.destination);
		assertFalse(standardRoute.extend(empty(), Set.of()).blocked.containsKey(EL_GRANITE));
		assertTrue(TripSupplies.regionalPack(standard, EL_GRANITE, standardRoute).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.ENAKH_GRANITE_MEDIUM && entry.getQuantity() == 2
				&& entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));
		var granite = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.ENAKH_GRANITE_MEDIUM, 2, false))), true);
		assertFalse(new RegionalRoute(client, granite, EL_START.destination).extend(empty(), Set.of()).blocked.containsKey(EL_GRANITE));
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(45);
		assertFalse(new RegionalRoute(client, iron, EL_START.destination).extend(empty(), Set.of()).blocked.containsKey(EL_GRANITE));
	}

	@Test
	void enakhraReentersViaTheCentralLadderAfterVisitingThePedestal()
	{
		statuses.put(ENAKHRAS_LAMENT, 0);
		when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.ENAKH_SEEN_PEDESTAL)).thenReturn(1);
		var plan = new RegionalRoute(client, null, EL_ENTER.destination).extend(empty(), Set.of());
		var chain = plan.chains.stream().filter(c -> c.contains(EL_FINISH)).findFirst().orElseThrow();
		assertEquals(List.of(EL_ENTER, EL_CENTRE, EL_MOULD, EL_CAMEL), chain.subList(0, 4));
		assertFalse(chain.contains(EL_DOOR_ARM_R));
		assertFalse(chain.contains(EL_SIGIL_Z));
		assertEquals(EL_ENTER.destination, EnakhraProgress.surface(EL_CAMEL.destination));
	}

	@Test
	void enakhraSkipsCompletedPuzzlesAndUsesTheBypassForFiremaking()
	{
		statuses.put(ENAKHRAS_LAMENT, 0);
		when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(30);
		when(client.getVarbitValue(VarbitID.ENAKH_BLOOD_ROOM)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ENAKH_ICE_ROOM)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ENAKH_SMOKE_ROOM)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ENAKH_BRAZIER_1_MULTIVAR)).thenReturn(1);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(1);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.LIT_CANDLE)), List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, stock, EL_MAPLE.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(EL_OAK, model.interiorStop(plan.chains));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.containsAll(List.of(EL_MAPLE, EL_CANDLE, EL_BONEGUARD, EL_FINISH))));
		var supplies = TripSupplies.regionalPack(stock, EL_CANDLE, model);
		assertTrue(supplies.entries.stream().anyMatch(e -> e.getItemId() == ItemID.LIT_CANDLE));
		assertFalse(supplies.entries.stream().anyMatch(e -> e.getItemId() == ItemID.TINDERBOX));
	}

	@Test
	void enakhraRequiresTheStandardSpellbookAndVisibleMagicForCrumbleUndead()
	{
		statuses.put(ENAKHRAS_LAMENT, 0);
		when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		var stock = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.STAFF_OF_AIR)), Optional.empty(), false);
		var point = EL_BONEGUARD.destination;
		var plan = new RegionalRoute(client, stock, point).extend(empty(), Set.of());
		assertTrue(plan.blocked.get(EL_BONEGUARD).contains("standard spellbook"));
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(36);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(38);
		assertTrue(new RegionalRoute(client, stock, point).extend(empty(), Set.of()).blocked.get(EL_BONEGUARD).contains("Magic 39"));
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(39);
		var ready = new RegionalRoute(client, stock, point);
		assertEquals(EL_BONEGUARD, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(stock, EL_BONEGUARD, ready);
		assertTrue(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.EARTHRUNE && e.getQuantity() == 10));
		assertFalse(pack.entries.stream().anyMatch(e -> e.getItemId() == ItemID.AIRRUNE));
	}

	@Test
	void enakhraCanScheduleProtectFromMeleeAfterTheBarrowsLamp()
	{
		statuses.put(ENAKHRAS_LAMENT, 0);
		when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(50);
		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(40);
		when(client.getSkillExperience(Skill.PRAYER)).thenReturn(Experience.getXpForLevel(40));
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.HFS_REWARD_LAMP)), List.of(), Optional.empty(), false);
		var model = new RegionalRoute(client, stock, EL_PROTECT.destination);
		assertEquals(Set.of(HFS_LAMP), model.extend(empty(), Set.of()).requires.get(EL_PROTECT));
		assertTrue(model.extend(empty(), Set.of(HFS_LAMP)).blocked.get(EL_PROTECT).contains("base Prayer 43"));
	}

	@Test
	void enakhraUsesLiveWallEvidenceAndRecordsRewardsAtTheLastConversation()
	{
		statuses.put(ENAKHRAS_LAMENT, 0);
		when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(60);
		when(client.getVarbitValue(VarbitID.ENAKH_LARGEWALL_NEEDS_TRIMMING)).thenReturn(1);
		var chamber = EL_TRIM.destination;
		var trimming = new RegionalRoute(client, null, chamber);
		assertTrue(trimming.extend(empty(), Set.of()).chains.contains(List.of(EL_TRIM, EL_FINISH)));
		when(client.getVarbitValue(VarbitID.ENAKH_LARGEWALL_MULTIVAR)).thenReturn(3);
		assertTrue(new RegionalRoute(client, null, chamber).extend(empty(), Set.of()).chains.contains(List.of(EL_FINISH)));
		assertEquals(2, RegionalRoute.questPointsAt(EL_FINISH));
		assertEquals(Map.of(Skill.CRAFTING, 7000, Skill.MAGIC, 7000, Skill.MINING, 7000, Skill.FIREMAKING, 7000),
			RegionalRoute.rewards(ENAKHRAS_LAMENT));
	}

	@Test
	void gardenDeathRequiresBaseFarmingAndOffersTheKebosFairyRing()
	{
		statuses.put(THE_GARDEN_OF_DEATH, 1);
		when(client.getRealSkillLevel(Skill.FARMING)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.FARMING)).thenReturn(20);
		when(client.getSkillExperience(Skill.FARMING)).thenReturn(Experience.getXpForLevel(19));
		var locked = new RegionalRoute(client, null, GD_START.destination).extend(empty(), Set.of());
		assertTrue(locked.blocked.get(GD_START).contains("base Farming 20"));
		when(client.getRealSkillLevel(Skill.FARMING)).thenReturn(20);
		var ready = new RegionalRoute(client, null, GD_START.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.stream().anyMatch(chain -> chain.subList(0, 4)
			.equals(List.of(GD_START, GD_JOURNAL, GD_SECATEURS, GD_FIRST_IN))));
		var approach = FairyTravel.best(new WorldPoint(2740, 3351, 0), GD_START.destination,
			new FairyTravel.Access(true, true, false, true));
		assertEquals(new WorldPoint(1295, 3493, 0), approach.arrival);
	}

	@Test
	void gardenDeathResumesAtMolchWithMagicSecateursAndAFinishedVineCut()
	{
		statuses.put(THE_GARDEN_OF_DEATH, 0);
		when(client.getVarbitValue(VarbitID.TGOD)).thenReturn(24);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.TGOD_TRANSLATIONS)), List.of(stack(ItemID.FAIRY_ENCHANTED_SECATEURS)),
			Optional.of(List.of()), true);
		var region = new RegionalRoute(client, stock, GD_VINES_CUT.destination);
		var resumed = region.extend(empty(), Set.of());
		assertEquals(GD_MOLCH_TABLET, region.interiorStop(resumed.chains));
		assertFalse(resumed.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == GD_SECATEURS || stop == GD_VINES_CUT));
		assertTrue(resumed.chains.stream().anyMatch(chain -> chain.subList(0, 4)
			.equals(List.of(GD_MOLCH_TABLET, GD_MOLCH_TRANSLATE, GD_MOLCH_OUT, GD_SHRINE_IN))));
	}

	@Test
	void gardenDeathRecoversMissingSecateursBeforeCuttingAndCarriesTheWarningNoteToFinish()
	{
		statuses.put(THE_GARDEN_OF_DEATH, 0);
		when(client.getVarbitValue(VarbitID.TGOD)).thenReturn(22);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.TGOD_TRANSLATIONS)), List.of(), Optional.of(List.of()), true);
		var island = new RegionalRoute(client, stock, GardenDeathProgress.ISLAND);
		assertTrue(island.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.subList(0, 4)
			.equals(List.of(GD_SECATEURS, GD_MOLCH_BOAT, GD_MOLCH_IN, GD_VINES_CUT))));
		assertEquals(GardenDeathProgress.MOLCH_SHORE_ESTIMATE, island.deathGarden.leaveIslandFor(GD_SECATEURS).arrival);

		when(client.getVarbitValue(VarbitID.TGOD)).thenReturn(52);
		var note = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.TGOD_FINAL_NOTE))), false);
		var morra = new RegionalRoute(client, note, GD_MORRA_IN.destination);
		assertTrue(morra.extend(empty(), Set.of()).chains.contains(List.of(GD_FINISH)));
		assertTrue(TripSupplies.regionalPack(note, GD_FINISH, morra).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.TGOD_FINAL_NOTE && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertEquals(1, RegionalRoute.questPointsAt(GD_FINISH));
		assertEquals(Map.of(Skill.FARMING, 10000), RegionalRoute.rewards(THE_GARDEN_OF_DEATH));
	}

	@Test
	void barrowsChecksTheSalvePassageAndUsesACarriedTablet()
	{
		statuses.put(HIS_FAITHFUL_SERVANTS, 1);
		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(0);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.TELETAB_BARROWS)), List.of(), Optional.empty(), false);
		var locked = new RegionalRoute(client, stock, ROMEO_START.destination);
		assertEquals(Set.of(PIP_BLESS), locked.extend(empty(), Set.of()).requires.get(HFS_START));
		assertTrue(locked.extend(empty(), Set.of(PIP_BLESS)).blocked.get(HFS_START).contains("Drezel"));
		assertNull(locked.barrows.teleport(HFS_START));
		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
		var ready = new RegionalRoute(client, stock, ROMEO_START.destination);
		assertEquals(HFS_START.destination, ready.barrows.teleport(HFS_START).arrival);
	}

	@Test
	void barrowsSkipsKilledBrothersAndDelaysTheObservedTunnelMound()
	{
		statuses.put(HIS_FAITHFUL_SERVANTS, 0);
		when(client.getVarbitValue(VarbitID.HFS)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.BARROWS_KILLED_DHAROK)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BARROWS_KILLED_TORAG)).thenReturn(1);
		var region = new RegionalRoute(client, null, new WorldPoint(3573, 9706, 3), true, Evidence.UNKNOWN, false,
			PlanningProgress.UNKNOWN, PlanningEvidence.UNKNOWN, 0, false, BarrowsBrother.AHRIM);
		var plan = region.extend(empty(), Set.of());
		assertEquals(HFS_VERAC, region.interiorStop(plan.chains));
		assertTrue(plan.chains.contains(List.of(HFS_VERAC, HFS_KARIL, HFS_GUTHAN, HFS_TUNNEL, HFS_LAST, HFS_LOOT,
			HFS_EXIT, HFS_FINISH, HFS_LAMP, HFS_MAP)));
		assertEquals(BarrowsBrother.AHRIM.mound, region.barrows.approach(HFS_TUNNEL));
	}

	@Test
	void barrowsReturnsToTheMoundsBeforeLootingWhenSeveralBrothersRemain()
	{
		statuses.put(HIS_FAITHFUL_SERVANTS, 0);
		when(client.getVarbitValue(VarbitID.HFS)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.BARROWS_KILLED_DHAROK)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BARROWS_KILLED_TORAG)).thenReturn(1);
		var early = new RegionalRoute(client, null, HFS_LOOT.destination);
		assertEquals(HFS_EXIT_EARLY, early.interiorStop(early.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.BARROWS_KILLED_GUTHAN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BARROWS_KILLED_VERAC)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.BARROWS_KILLED_AHRIM)).thenReturn(1);
		var last = new RegionalRoute(client, null, HFS_LOOT.destination);
		assertEquals(HFS_LAST, last.interiorStop(last.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.BARROWS_KILLED_KARIL)).thenReturn(1);
		var full = new TripSupplies.Snapshot(java.util.Collections.nCopies(25, stack(ItemID.LOBSTER)), List.of(), Optional.empty(), true, false);
		var loot = new RegionalRoute(client, full, HFS_LOOT.destination);
		assertEquals(HFS_LOOT, loot.interiorStop(loot.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(full, HFS_LOOT, loot);
		assertEquals(6, pack.leaveFree);
		assertEquals(3, pack.deposit);
	}

	@Test
	void barrowsRetainsACollectedIconAndOnlyProjectsPrayerFromRubbingTheLamp()
	{
		statuses.put(HIS_FAITHFUL_SERVANTS, 0);
		when(client.getVarbitValue(VarbitID.HFS)).thenReturn(4);
		var icon = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.BARROWS_ICON))), true);
		var finish = new RegionalRoute(client, icon, HFS_START.destination).extend(empty(), Set.of());
		assertTrue(finish.chains.contains(List.of(HFS_FINISH, HFS_LAMP, HFS_MAP)));
		assertTrue(RegionalRoute.rewards(HIS_FAITHFUL_SERVANTS).isEmpty());
		assertEquals(0, RegionalRoute.questPointsAt(HFS_FINISH));

		statuses.put(HIS_FAITHFUL_SERVANTS, 2);
		statuses.put(ANOTHER_SLICE_OF_HAM, 1);
		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(20);
		when(client.getSkillExperience(Skill.PRAYER)).thenReturn(Experience.getXpForLevel(20));
		var lamp = new TripSupplies.Snapshot(List.of(stack(ItemID.HFS_REWARD_LAMP), stack(ItemID.BARROWS_MAP)), List.of(), Optional.empty(), true);
		var region = new RegionalRoute(client, lamp, HFS_START.destination);
		var after = region.extend(empty(), Set.of());
		assertTrue(after.chains.contains(List.of(HFS_LAMP, HFS_MAP)));
		assertEquals(Set.of(HFS_LAMP), after.requires.get(SLICE_START));
		assertTrue(region.extend(empty(), Set.of(HFS_LAMP)).blocked.get(SLICE_START).contains("base Prayer 25"));
	}

	@Test
	void secretsStartsAfterEitherHazeelEndingAndUsesBaseSkills()
	{
		statuses.put(SECRETS_OF_THE_NORTH, 1);
		statuses.put(HAZEEL_CULT, 0);
		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.HAZEELCULT_GIVEN_SCROLL)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(68);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(69);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(64);
		var restricted = new RegionalRoute(client, null, NORTH_START.destination).extend(empty(), Set.of());
		assertTrue(restricted.blocked.get(NORTH_START).contains("base Agility 69"));

		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(69);
		var cult = new RegionalRoute(client, null, NORTH_HAZEEL.destination).extend(empty(), Set.of());
		assertEquals(Set.of(HC_HAZEEL_FINISH), cult.requires.get(NORTH_START));
		when(client.getVarbitValue(VarbitID.HAZEELCULT_CLIVET_LOCATION)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HAZEELCULT_GIVEN_ARMOUR)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HAZEELCULT_JONES_CUTSCENE)).thenReturn(1);
		var family = new RegionalRoute(client, null, NORTH_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(HC_CERIL_FINISH), family.requires.get(NORTH_START));
	}

	@Test
	void secretsResumesObservedCrimeSceneEvidenceAndTrailClues()
	{
		statuses.put(SECRETS_OF_THE_NORTH, 0);
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.SOTN_INSPECTED_BODY)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SOTN_INSPECTED_WALL)).thenReturn(1);
		var scene = new RegionalRoute(client, null, NORTH_WINDOW.destination).extend(empty(), Set.of());
		assertTrue(scene.chains.stream().anyMatch(chain -> chain.subList(0, 3).equals(List.of(NORTH_WINDOW, NORTH_CHEST, NORTH_REPORT))));

		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(24);
		when(client.getVarbitValue(VarbitID.SOTN_HUNTING_TRAIL_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SOTN_HUNTING_TRAIL_2)).thenReturn(1);
		var trail = new RegionalRoute(client, null, NORTH_BUSH_ONE.destination).extend(empty(), Set.of());
		assertTrue(trail.chains.stream().anyMatch(chain -> chain.subList(0, 5)
			.equals(List.of(NORTH_BUSH_ONE, NORTH_STUMP, NORTH_BOULDER_TWO, NORTH_BUSH_TWO, NORTH_EVELOT))));
		assertFalse(trail.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == NORTH_BAR));
	}

	@Test
	void secretsBudgetsOnlyTheBarmanShortfallAndAcceptsAnOwnedHairClip()
	{
		statuses.put(SECRETS_OF_THE_NORTH, 0);
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(18);
		var stock = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.COINS, 80, false)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.COINS, 10, false), stack(ItemID.KR_HAIRCLIP))), true);
		var region = new RegionalRoute(client, stock, NORTH_BAR.destination);
		var bribe = TripSupplies.regionalPack(stock, NORTH_BAR, region);
		assertEquals(List.of("Withdraw 10 coins"), bribe.withdrawals);
		assertTrue(bribe.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 10));
		var lock = TripSupplies.regionalPack(stock, NORTH_LOCK, region);
		assertTrue(lock.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.KR_HAIRCLIP
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(lock.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LOCKPICK));
		var emptyStock = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var noLockpick = new RegionalRoute(client, emptyStock, NORTH_LOCK.destination);
		assertTrue(TripSupplies.regionalPack(emptyStock, NORTH_LOCK, noLockpick).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.LOCKPICK && entry.getQuantity() == 1
				&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getDetail().isEmpty()));
	}

	@Test
	void secretsTriesUnknownRaftAccessBeforeSchedulingRemainingDeniedValves()
	{
		statuses.put(SECRETS_OF_THE_NORTH, 0);
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(30);
		var unknown = new RegionalRoute(client, null, NORTH_RAFT.destination);
		assertEquals(NORTH_RAFT, unknown.interiorStop(unknown.extend(empty(), Set.of()).chains));
		var denied = new RegionalRoute(client, null, NORTH_RAFT.destination, true, Evidence.UNKNOWN, false,
			PlanningProgress.UNKNOWN, PlanningEvidence.UNKNOWN, 0b11011, true);
		var plan = denied.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.subList(0, 3)
			.equals(List.of(NORTH_VALVE_EAST, NORTH_RAFT, NORTH_CULTIST))));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == NORTH_VALVE_WEST));

		var crossed = new RegionalRoute(client, null, NORTH_HAZEEL.destination, true, Evidence.UNKNOWN, false,
			PlanningProgress.UNKNOWN, PlanningEvidence.UNKNOWN, 0, true);
		assertEquals(NORTH_CULTIST, crossed.interiorStop(crossed.extend(empty(), Set.of()).chains));
	}

	@Test
	void secretsReopensTheScrollChestOnlyWhenTheScrollIsKnownMissing()
	{
		statuses.put(SECRETS_OF_THE_NORTH, 0);
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(50);
		var hidden = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var missing = new RegionalRoute(client, hidden, NORTH_LOCK.destination);
		assertTrue(missing.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.subList(0, 4)
			.equals(List.of(NORTH_LOCK, NORTH_READ, NORTH_RAFT_RETURN, NORTH_SCROLL))));
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.SOTN_CREST_SKETCH))), true);
		var retained = new RegionalRoute(client, banked, NORTH_RAFT_RETURN.destination).extend(empty(), Set.of());
		assertTrue(retained.chains.stream().anyMatch(chain -> chain.subList(0, 2).equals(List.of(NORTH_RAFT_RETURN, NORTH_SCROLL))));
	}

	@Test
	void secretsVisitsTheNorthernCluesBeforeTheCentreAndResumesAnInstalledLever()
	{
		statuses.put(SECRETS_OF_THE_NORTH, 0);
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(72);
		var handle = new TripSupplies.Snapshot(List.of(stack(ItemID.SOTN_GHORROCK_LEVER)), List.of(), Optional.empty(), true);
		var region = new RegionalRoute(client, handle, NORTH_HANDLE.destination);
		assertTrue(region.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.subList(0, 5)
			.equals(List.of(NORTH_NORTH_GATE, NORTH_LEVER, NORTH_PULL, NORTH_PILLAR, NORTH_CENTRE))));
		when(client.getVarbitValue(VarbitID.SOTN_GHORROCK_GATE_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SOTN_GHORROCK_LEVER)).thenReturn(1);
		var installed = new RegionalRoute(client, null, NORTH_LEVER.destination);
		assertEquals(NORTH_PULL, installed.interiorStop(installed.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.SOTN_GHORROCK_GATE_2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SOTN_GHORROCK_LEVER)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SOTN_GHORROCK_BRAZIER_CHEST)).thenReturn(1);
		var chest = new TripSupplies.Snapshot(List.of(stack(ItemID.SOTN_GHORROCK_ICY_CHEST), stack(ItemID.SOTN_GHORROCK_SHARD_1)),
			List.of(), Optional.empty(), true);
		var brasierDone = new RegionalRoute(client, chest, NORTH_WEST_CHEST.destination);
		assertEquals(NORTH_WEST_CHEST, brasierDone.interiorStop(brasierDone.extend(empty(), Set.of()).chains));
	}

	@Test
	void secretsRecoversALostIcyKeyAndPreservesTheOpenGateAfterBossReentry()
	{
		statuses.put(SECRETS_OF_THE_NORTH, 0);
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(76);
		var emptyStock = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var missing = new RegionalRoute(client, emptyStock, NORTH_ICY_CHEST.destination);
		assertEquals(NORTH_KEY_REPLACE, missing.interiorStop(missing.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(80);
		var reentry = new RegionalRoute(client, emptyStock, NORTH_CREVICE.destination);
		assertEquals(NORTH_CREVICE, reentry.interiorStop(reentry.extend(empty(), Set.of()).chains));
		assertFalse(reentry.extend(empty(), Set.of()).chains.stream().flatMap(List::stream).anyMatch(stop -> stop == NORTH_SOUTH));
		var inside = new RegionalRoute(client, emptyStock, NORTH_CREATURE.destination);
		assertEquals(NORTH_CREATURE, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void secretsUsesCarriedBasaltAndOnlyGrantsRewardsAtTheGuard()
	{
		statuses.put(SECRETS_OF_THE_NORTH, 0);
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(54);
		var basalt = new TripSupplies.Snapshot(List.of(stack(ItemID.WEISS_TELEPORT_BASALT)), List.of(), Optional.empty(), true);
		var ardy = new RegionalRoute(client, basalt, NORTH_START.destination);
		assertEquals(NORTH_SNOWFLAKE.destination, ardy.north.toWeiss(NORTH_BIG_FISH).arrival);
		assertEquals(0, RegionalRoute.questPointsAt(NORTH_CREATURE));
		assertEquals(2, RegionalRoute.questPointsAt(NORTH_FINISH));
		assertEquals(Map.of(Skill.AGILITY, 60000, Skill.THIEVING, 50000, Skill.HUNTER, 40000), RegionalRoute.rewards(SECRETS_OF_THE_NORTH));
		when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(88);
		assertTrue(new RegionalRoute(client, basalt, NORTH_START.destination).extend(empty(), Set.of()).chains.contains(List.of(NORTH_FINISH)));
	}

	@Test
	void weissRouteCanUseCursedSandsAgilityForSecretsOfTheNorth()
	{
		statuses.put(BENEATH_CURSED_SANDS, 1);
		statuses.put(SECRETS_OF_THE_NORTH, 1);
		int afterWeiss = 655_032;
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(afterWeiss);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(68);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(68);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(64);
		var forecast = new RegionalRoute(client, null, NORTH_START.destination).extend(empty(), Set.of());
		assertTrue(forecast.requires.getOrDefault(NORTH_START, Set.of()).contains(BCS_FINISH),
			() -> "Secrets of the North start: " + forecast.blocked.get(NORTH_START));
		assertFalse(forecast.blocked.containsKey(NORTH_START));
		assertEquals(afterWeiss, client.getSkillExperience(Skill.AGILITY));

		statuses.put(BENEATH_CURSED_SANDS, 2);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(afterWeiss + 50_000);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(69);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(69);
		var observed = new RegionalRoute(client, null, NORTH_START.destination).extend(empty(), Set.of());
		assertFalse(observed.requires.getOrDefault(NORTH_START, Set.of()).contains(BCS_FINISH));
		assertFalse(observed.blocked.containsKey(NORTH_START));
	}

	@Test
	void weissStartUsesTheProjectedColdWarClaimAndRequiresBaseFiremaking()
	{
		statuses.put(MAKING_FRIENDS_WITH_MY_ARM, 1);
		statuses.put(COLD_WAR, 0);
		when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(130);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(65);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(66);
		var locked = new RegionalRoute(client, null, WEISS_START.destination).extend(empty(), Set.of());
		assertTrue(locked.blocked.get(WEISS_START).contains("base Firemaking 66"));
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(66);
		var opened = new RegionalRoute(client, null, WEISS_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(COLD_FINISH), opened.requires.get(WEISS_START));
		assertTrue(opened.chains.stream().anyMatch(chain -> chain.get(0) == WEISS_START && chain.contains(WEISS_MINE_ATTEMPT)));
		assertTrue(opened.blocked.get(WEISS_CLIMB).contains("Agility 68"));
	}

	@Test
	void weissUsesTheWreckWhenTheToolsAreStillBankedAndChecksAgilityOnlyAtTheCliff()
	{
		statuses.put(MAKING_FRIENDS_WITH_MY_ARM, 0);
		when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(35);
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.ROPE), stack(ItemID.RUNE_PICKAXE))), true);
		var arrival = new RegionalRoute(client, banked, WeissProgress.LANDING);
		var plan = arrival.extend(empty(), Set.of());
		assertEquals(WEISS_WRECK, arrival.interiorStop(plan.chains));
		var pack = TripSupplies.regionalPack(banked, WEISS_WRECK, arrival);
		assertTrue(pack.withdrawals.isEmpty());
		assertEquals(Set.of(ItemID.BRONZE_PICKAXE, ItemID.ROPE),
			pack.entries.stream().map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toSet()));
		assertTrue(plan.blocked.get(WEISS_CLIMB).contains("Agility 68"));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(68);
		var boosted = new RegionalRoute(client, banked, WeissProgress.LANDING).extend(empty(), Set.of());
		assertTrue(boosted.chains.stream().anyMatch(chain -> chain.contains(WEISS_LEDGE)));
	}

	@Test
	void weissDetectsATurningStonePathAndSeparatelyChecksTheMiningBoost()
	{
		statuses.put(MAKING_FRIENDS_WITH_MY_ARM, 0);
		when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(70);
		WorldView view = mock(WorldView.class);
		Scene scene = mock(Scene.class);
		when(client.getTopLevelWorldView()).thenReturn(view);
		when(view.getScene()).thenReturn(scene);
		when(view.getBaseX()).thenReturn(4800);
		when(view.getBaseY()).thenReturn(6000);
		when(view.getSizeX()).thenReturn(16);
		when(view.getSizeY()).thenReturn(16);
		when(view.isInstance()).thenReturn(true);
		// The template's two 8-tile chunks occupy the west column of this instance.
		int caveChunk = (2736 / 8) << 14;
		when(view.getInstanceTemplateChunks()).thenReturn(new int[][][] {
			{{caveChunk | ((5800 / 8) << 3), caveChunk | ((5808 / 8) << 3)}, {-1, -1}}
		});
		Tile[][][] tiles = new Tile[1][16][16];
		when(scene.getTiles()).thenReturn(tiles);
		for (WorldPoint point : List.of(new WorldPoint(2737, 5804, 0), new WorldPoint(2737, 5805, 0),
			new WorldPoint(2738, 5805, 0), new WorldPoint(2738, 5806, 0),
			new WorldPoint(2738, 5807, 0), new WorldPoint(2738, 5808, 0)))
		{
			Tile tile = mock(Tile.class);
			GameObject stone = mock(GameObject.class);
			when(stone.getId()).thenReturn(ObjectID.MY2ARM_CAVE_STEPPINGSTONE_0);
			when(tile.getGameObjects()).thenReturn(new GameObject[]{stone});
			tiles[0][point.getX() - 2736][point.getY() - 5800] = tile;
		}
		var waiting = new RegionalRoute(client, null, WEISS_CLEAR.destination).extend(empty(), Set.of());
		assertTrue(waiting.blocked.get(WEISS_CLEAR).contains("Mining 72"));
		assertFalse(waiting.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == WEISS_STONES));
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(72);
		var ready = new RegionalRoute(client, null, WEISS_CLEAR.destination);
		assertEquals(WEISS_CLEAR, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
		tiles[0][2][5] = null;
		var broken = new RegionalRoute(client, null, WEISS_CLEAR.destination);
		assertEquals(WEISS_STONES, broken.interiorStop(broken.extend(empty(), Set.of()).chains));
	}

	@Test
	void weissDistinguishesCoffinAndPotionPreparationAndPacksExactPlanks()
	{
		statuses.put(MAKING_FRIENDS_WITH_MY_ARM, 0);
		when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(125);
		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(33);
		when(client.getBoostedSkillLevel(Skill.CONSTRUCTION)).thenReturn(35);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.MY2ARM_POTION), new TripSupplies.Stack(ItemID.PLANK_MAHOGANY, 2, false)),
			List.of(stack(ItemID.WEARABLE_SAW), stack(ItemID.IMCANDO_HAMMER)), Optional.of(List.of(new TripSupplies.Stack(ItemID.PLANK_MAHOGANY, 3, false))), true);
		var carpenter = new RegionalRoute(client, stock, WEISS_BUILD_COFFIN.destination);
		var plan = carpenter.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.subList(0, 3).equals(List.of(WEISS_BUILD_COFFIN, WEISS_WISE_POTION, WEISS_COFFIN))));
		var pack = TripSupplies.regionalPack(stock, WEISS_BUILD_COFFIN, carpenter);
		assertEquals(List.of("Withdraw 3 × mahogany planks (unnoted)"), pack.withdrawals);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.CLOTH && entry.getQuantity() == 1
			&& entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.POH_SAW || entry.getItemId() == ItemID.HAMMER));

		when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(132);
		var lost = new TripSupplies.Snapshot(List.of(stack(ItemID.CADAVABERRIES)), List.of(), Optional.empty(), true, false);
		var replacement = new RegionalRoute(client, lost, WEISS_POTION.destination);
		assertTrue(replacement.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == WEISS_POTION));
		assertEquals(List.of(ItemID.CADAVABERRIES), TripSupplies.regionalPack(lost, WEISS_POTION, replacement)
			.entries.stream().map(TripSupplies.Entry::getItemId).collect(java.util.stream.Collectors.toList()));
	}

	@Test
	void weissReusesTheClearedCaveAfterTheCoffinIsCollected()
	{
		statuses.put(MAKING_FRIENDS_WITH_MY_ARM, 0);
		when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(135);
		var beforeCollection = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var draynor = new RegionalRoute(client, beforeCollection, WEISS_COFFIN.destination);
		assertTrue(draynor.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.subList(0, 2).equals(List.of(WEISS_COFFIN, WEISS_CAVE_RETURN))));
		var stock = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.MY2ARM_COFFIN))), true);
		var coast = new RegionalRoute(client, stock, WeissProgress.DOCK);
		var plan = coast.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.subList(0, 2).equals(List.of(WEISS_CAVE_RETURN, WEISS_DELIVERY))));
		assertEquals(WeissProgress.LANDING, coast.weiss.boat(WEISS_CAVE_RETURN).arrival);
		assertEquals(List.of("Withdraw 1 × Old Man’s coffin (unnoted)"), TripSupplies.regionalPack(stock, WEISS_CAVE_RETURN, coast).withdrawals);
	}

	@Test
	void weissResumesMotherWithoutRepeatingTheFirstBossOrTheExtinguishedFire()
	{
		statuses.put(MAKING_FRIENDS_WITH_MY_ARM, 0);
		when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(165);
		when(client.isInInstancedRegion()).thenReturn(true);
		var water = new TripSupplies.Snapshot(List.of(stack(ItemID.BUCKET_WATER)), List.of(), Optional.empty(), true);
		var region = new RegionalRoute(client, water, WEISS_FIGHT_MOTHER.destination);
		var plan = region.extend(empty(), Set.of());
		assertEquals(WEISS_EXTINGUISH, region.interiorStop(plan.chains));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == WEISS_DONT_KNOW || stop == WEISS_FILL));
		when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(170);
		var afterFire = new RegionalRoute(client, water, WEISS_FIGHT_MOTHER.destination);
		assertEquals(WEISS_FIGHT_MOTHER, afterFire.interiorStop(afterFire.extend(empty(), Set.of()).chains));
		when(client.isInInstancedRegion()).thenReturn(false);
		var returned = new RegionalRoute(client, water, WEISS_PRISON.destination);
		assertEquals(WEISS_PRISON, returned.interiorStop(returned.extend(empty(), Set.of()).chains));
	}

	@Test
	void weissProjectsFixedRewardsOnlyAfterReadingTheNotesAndClaimingFromSnowflake()
	{
		statuses.put(MAKING_FRIENDS_WITH_MY_ARM, 0);
		when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(195);
		var finale = new RegionalRoute(client, null, WEISS_FINISH.destination).extend(empty(), Set.of());
		assertTrue(finale.chains.contains(List.of(WEISS_NOTES, WEISS_FINISH)));
		assertEquals(0, RegionalRoute.questPointsAt(WEISS_NOTES));
		assertEquals(2, RegionalRoute.questPointsAt(WEISS_FINISH));
		assertEquals(Map.of(Skill.CONSTRUCTION, 10000, Skill.FIREMAKING, 40000, Skill.MINING, 50000, Skill.AGILITY, 50000),
			RegionalRoute.rewards(MAKING_FRIENDS_WITH_MY_ARM));
	}

	@Test
	void coldWarAllowsCraftingBoostAtTheStartButRequiresBaseConstructionAndBaseCraftingForBongos()
	{
		statuses.put(COLD_WAR, 1);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(29);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(30);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(29));
		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(33);
		when(client.getSkillExperience(Skill.CONSTRUCTION)).thenReturn(Experience.getXpForLevel(33));
		var locked = new RegionalRoute(client, null, COLD_START.destination).extend(empty(), Set.of());
		assertTrue(locked.blocked.get(COLD_START).contains("base Construction 34"));
		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(34);
		var ready = new RegionalRoute(client, null, COLD_START.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.stream().anyMatch(chain -> chain.get(0) == COLD_START && chain.contains(COLD_SUIT)));
		assertTrue(ready.blocked.get(COLD_BONGOS).contains("base Crafting 30"));
	}

	@Test
	void coldWarResumesACamouflagingJobWithoutRepackingTheConsumedPlanks()
	{
		statuses.put(COLD_WAR, 0);
		when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.PENG_MULTI_HIDE)).thenReturn(1);
		var stock = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.SPADE))), true);
		var onIce = new RegionalRoute(client, stock, COLD_BUILD.destination);
		var plan = onIce.extend(empty(), Set.of());
		assertEquals(COLD_CAMOUFLAGE, onIce.interiorStop(plan.chains));
		assertEquals(List.of("Withdraw 1 × spade (unnoted)"), TripSupplies.regionalPack(stock, COLD_CAMOUFLAGE, onIce).withdrawals);
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == COLD_BUILD || stop == COLD_TELEPORT));
		var coast = new RegionalRoute(client, stock, COLD_DOCK.destination);
		assertEquals(ColdWarProgress.LANDING, coast.coldWar.boat(COLD_CAMOUFLAGE).arrival);
	}

	@Test
	void coldWarPacksUnnotedLookoutMaterialsAndUsesTheShortfallFromTheBank()
	{
		statuses.put(COLD_WAR, 0);
		when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(5);
		var stock = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.PLANK_OAK, 3, false),
			new TripSupplies.Stack(ItemID.PLANK_OAK, 50, true), new TripSupplies.Stack(ItemID.NAILS, 8, false)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.PLANK_OAK, 7, false))), true);
		var region = new RegionalRoute(client, stock, COLD_BUILD.destination);
		var pack = TripSupplies.regionalPack(stock, COLD_BUILD, region);
		assertEquals(List.of("Withdraw 7 × oak planks (unnoted)"), pack.withdrawals);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NAILS
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 2));
	}

	@Test
	void coldWarUsesOwnedClockworkAndAcceptsEitherSuitForm()
	{
		statuses.put(COLD_WAR, 0);
		when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(25);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.POH_CLOCKWORK_MECHANISM)), List.of(), Optional.of(List.of()), true);
		var region = new RegionalRoute(client, stock, COLD_SUIT.destination);
		var plan = region.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == COLD_SUIT));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == COLD_CLOCKWORK));
		assertTrue(TripSupplies.regionalPack(stock, COLD_SUIT, region).instructions.stream()
			.anyMatch(s -> s.contains("your own crafting table")));

		var wound = new TripSupplies.Snapshot(List.of(stack(ItemID.PENG_SUIT_WOUND)), List.of(), Optional.empty(), false);
		var ready = new RegionalRoute(client, wound, COLD_SHOW_SUIT.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.stream().anyMatch(chain -> chain.get(0) == COLD_SHOW_SUIT));
	}

	@Test
	void coldWarUsesAnActivatedRingAndReplacesMissingNoodleDocuments()
	{
		statuses.put(COLD_WAR, 0);
		when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(50);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.PENG_SUIT_UNWOUND)), List.of(stack(ItemID.RING_OF_CHAROS_UNLOCKED)),
			Optional.of(List.of()), true);
		var zoo = new RegionalRoute(client, stock, COLD_PHRASE.destination);
		assertFalse(TripSupplies.regionalPack(stock, COLD_PHRASE, zoo).entries.stream().anyMatch(e -> e.getItemId() == ItemID.RAW_COD));
		when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(85);
		var missing = new TripSupplies.Snapshot(List.of(stack(ItemID.PENG_SUIT_UNWOUND), stack(ItemID.PENG_ID),
			stack(ItemID.PENG_REPORT_1), stack(ItemID.PENG_REPORT_2)), List.of(), Optional.of(List.of()), true);
		var iceberg = new RegionalRoute(client, missing, COLD_NOODLE.destination);
		assertEquals(COLD_TRADE, iceberg.interiorStop(iceberg.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(missing, COLD_TRADE, iceberg).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.FEATHER && e.getQuantity() == 5 && e.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void coldWarResumesTheEscapeWithoutReplacingTheConfiscatedSuitOrForecastingKillXp()
	{
		statuses.put(COLD_WAR, 0);
		var emptyPacks = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), false);
		when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(125);
		var cage = new RegionalRoute(client, emptyPacks, COLD_ICELORDS.destination);
		assertTrue(cage.extend(empty(), Set.of()).chains.contains(List.of(COLD_ICELORDS, COLD_ESCAPE, COLD_FINISH)));
		when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(130);
		var chasm = new RegionalRoute(client, emptyPacks, COLD_ESCAPE.destination);
		assertTrue(chasm.extend(empty(), Set.of()).chains.contains(List.of(COLD_ESCAPE, COLD_FINISH)));
		assertTrue(new RegionalRoute(client, emptyPacks, ColdWarProgress.LANDING).extend(empty(), Set.of()).chains.contains(List.of(COLD_FINISH)));
		assertEquals(0, RegionalRoute.questPointsAt(COLD_ICELORDS));
		assertEquals(1, RegionalRoute.questPointsAt(COLD_FINISH));
		assertEquals(Map.of(Skill.CRAFTING, 2000, Skill.AGILITY, 5000, Skill.CONSTRUCTION, 1500), RegionalRoute.rewards(COLD_WAR));
	}

	@Test
	void swanSongStartsWithQuestPointsAndQuestPrerequisitesBeforeCheckingSkills()
	{
		statuses.put(SWAN_SONG, 1);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(99);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(41);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(41);
		when(client.getSkillExperience(Skill.FIREMAKING)).thenReturn(Experience.getXpForLevel(41));
		var unavailable = new RegionalRoute(client, null, SWAN_START.destination).extend(empty(), Set.of());
		assertTrue(unavailable.blocked.get(SWAN_START).contains("100 quest points"));

		statuses.put(GARDEN_OF_TRANQUILLITY, 0);
		when(client.getVarbitValue(VarbitID.GARDEN_QUEST)).thenReturn(50);
		var projected = new RegionalRoute(client, null, SWAN_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(GOT_FINISH), projected.requires.get(SWAN_START));
		assertTrue(projected.chains.stream().anyMatch(chain -> chain.get(0) == SWAN_START && chain.contains(SWAN_FRANKLIN)));
		assertTrue(projected.blocked.get(SWAN_FIREBOX).contains("Firemaking 42"));
	}

	@Test
	void swanSongReplaysPartialRepairsAndPacksOnlyTheMissingBars()
	{
		statuses.put(SWAN_SONG, 0);
		when(client.getVarbitValue(VarbitID.SWANSONG)).thenReturn(70);
		when(client.getVarbitValue(VarbitID.SWANSONG_FRANKLIN)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.SWANSONG_WALL_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SWANSONG_WALL_4)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SWANSONG_ARNOLD)).thenReturn(6);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.IRON_BAR), stack(ItemID.IRON_SHEET)), List.of(),
			Optional.of(List.of()), false);
		var region = new RegionalRoute(client, stock, SWAN_PRESS.destination);
		var plan = region.extend(empty(), Set.of());
		assertEquals(SWAN_PRESS, region.interiorStop(plan.chains));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.subList(0, 4)
			.equals(List.of(SWAN_PRESS, SWAN_WALL, SWAN_WALL_REPORT, SWAN_TASKS))));
		var pack = TripSupplies.regionalPack(stock, SWAN_PRESS, region);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.BUY
			&& entry.getItemId() == ItemID.IRON_BAR && entry.getQuantity() == 1));
		var ironStock = new TripSupplies.Snapshot(stock.inventory, stock.equipment, Optional.of(List.of()), true);
		var ironRegion = new RegionalRoute(client, ironStock, SWAN_PRESS.destination);
		var ironPack = TripSupplies.regionalPack(ironStock, SWAN_PRESS, ironRegion);
		assertTrue(ironPack.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
			&& entry.getItemId() == ItemID.IRON_BAR && entry.getQuantity() == 1));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == SWAN_FIREBOX || stop == SWAN_ARNOLD));
	}

	@Test
	void swanSongResumesPartlyDeliveredFishWithABoostAndSkipsFishingWhenStockIsReady()
	{
		statuses.put(SWAN_SONG, 0);
		when(client.getVarbitValue(VarbitID.SWANSONG)).thenReturn(70);
		when(client.getVarbitValue(VarbitID.SWANSONG_FRANKLIN)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.SWANSONG_ARNOLD)).thenReturn(4);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(62);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.SWAN_MONKFISH), stack(ItemID.SWAN_RAW_MONKFISH)), List.of(),
			Optional.empty(), true, false);
		var region = new RegionalRoute(client, stock, SWAN_COOK.destination);
		var plan = region.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.subList(0, 3).equals(List.of(SWAN_COOK, SWAN_FEED, SWAN_TASKS))));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == SWAN_FISH || stop == SWAN_ARNOLD));
		var pack = TripSupplies.regionalPack(stock, SWAN_FEED, region);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
			&& entry.getItemId() == ItemID.SWAN_MONKFISH && entry.getQuantity() == 1));

		var noRaw = new TripSupplies.Snapshot(List.of(stack(ItemID.NET)), List.of(), Optional.empty(), true, false);
		assertTrue(new RegionalRoute(client, noRaw, SWAN_FISH.destination).extend(empty(), Set.of())
			.blocked.get(SWAN_FISH).contains("Fishing 62"));
		when(client.getBoostedSkillLevel(Skill.FISHING)).thenReturn(62);
		assertEquals(SWAN_FISH, new RegionalRoute(client, noRaw, SWAN_FISH.destination)
			.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void swanSongShowsOnlyRuneAndBoneShortfalls()
	{
		statuses.put(SWAN_SONG, 0);
		when(client.getVarbitValue(VarbitID.SWANSONG)).thenReturn(10);
		var stock = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.LAVARUNE, 6, false)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.MISTRUNE, 10, false))), true);
		var region = new RegionalRoute(client, stock, SWAN_RUNES.destination);
		var pack = TripSupplies.regionalPack(stock, SWAN_RUNES, region);
		assertEquals(List.of("Withdraw 10 × mist runes (unnoted)"), pack.withdrawals);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
			&& entry.getItemId() == ItemID.LAVARUNE && entry.getQuantity() == 4
			&& entry.getDetail().isEmpty()));

		when(client.getVarbitValue(VarbitID.SWANSONG)).thenReturn(110);
		when(client.getVarbitValue(VarbitID.SWANSONG_BONES)).thenReturn(5);
		var bones = new TripSupplies.Snapshot(List.of(stack(ItemID.BONES)), List.of(), Optional.of(List.of()), false);
		var mortifer = new RegionalRoute(client, bones, SWAN_MORTIFER.destination);
		assertTrue(TripSupplies.regionalPack(bones, SWAN_MORTIFER, mortifer).entries.stream()
			.anyMatch(entry -> entry.getAction() == TripSupplies.Action.BUY && entry.getItemId() == ItemID.BONES
				&& entry.getQuantity() == 1));
		assertEquals(0, RegionalRoute.questPointsAt(SWAN_MORTIFER));
	}

	@Test
	void swanSongRecoversLostSeedsAndKeepsQuestRewardsAtTheFinalConversation()
	{
		statuses.put(SWAN_SONG, 0);
		when(client.getVarbitValue(VarbitID.SWANSONG)).thenReturn(140);
		var stock = new TripSupplies.Snapshot(List.of(stack(ItemID.POT_EMPTY), stack(ItemID.POTLID)), List.of(),
			Optional.of(List.of()), true);
		var region = new RegionalRoute(client, stock, SWAN_CRAFTER.destination);
		assertTrue(region.extend(empty(), Set.of()).chains.contains(
			List.of(SWAN_SEAL, SWAN_REPLACE_SEEDS, SWAN_ARMY, SWAN_READY, SWAN_QUEEN, SWAN_FINISH)));
		assertEquals(SWAN_START.destination, region.swan.approach(SWAN_ARMY));
		assertEquals(0, RegionalRoute.questPointsAt(SWAN_QUEEN));
		assertEquals(2, RegionalRoute.questPointsAt(SWAN_FINISH));
		assertEquals(Map.of(Skill.MAGIC, 15000, Skill.PRAYER, 10000, Skill.FISHING, 50000), RegionalRoute.rewards(SWAN_SONG));

		when(client.getVarbitValue(VarbitID.SWANSONG)).thenReturn(180);
		var defeated = new RegionalRoute(client, stock, SWAN_QUEEN.destination);
		assertTrue(defeated.extend(empty(), Set.of()).chains.contains(List.of(SWAN_FINISH)));
	}

	@Test
	void swanSongUsesTheWizardsGuildEntranceAndFairyRingWhenAvailable()
	{
		statuses.put(SWAN_SONG, 0);
		when(client.getVarbitValue(VarbitID.SWANSONG)).thenReturn(90);
		var region = new RegionalRoute(client, null, SWAN_TASKS.destination);
		assertEquals(SwanSongProgress.WIZARDS_GUILD, region.swan.approach(SWAN_FRUMSCONE));
		assertTrue(region.extend(empty(), Set.of()).blocked.get(SWAN_FRUMSCONE).contains("Magic 66"));
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(66);
		assertTrue(new RegionalRoute(client, null, SWAN_TASKS.destination).extend(empty(), Set.of())
			.chains.stream().anyMatch(chain -> chain.get(0) == SWAN_FRUMSCONE));
		var from = new WorldPoint(2740, 3351, 0);
		var leg = FairyTravel.best(from, SWAN_START.destination, new FairyTravel.Access(true, true, false, false));
		assertEquals(new WorldPoint(2319, 3619, 0), leg.arrival);
		assertNull(FairyTravel.best(from, SWAN_START.destination, FairyTravel.Access.NONE));
	}

	@Test
	void myArmSchedulesFavourAndQuestPrerequisitesAndAcceptsBoostedFarming()
	{
		statuses.put(MY_ARMS_BIG_ADVENTURE, 1);
		statuses.put(EADGARS_RUSE, 0);
		when(client.getVarbitValue(VarbitID.FAVOUR_PERCENTAGE)).thenReturn(45);
		when(client.getRealSkillLevel(Skill.FARMING)).thenReturn(28);
		when(client.getBoostedSkillLevel(Skill.FARMING)).thenReturn(29);
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.MACHETTE)), List.of(stack(ItemID.DEATH_CLIMBINGBOOTS)),
			Optional.of(List.of()), false);
		var region = new RegionalRoute(client, supplies, ARM_FAVOUR.destination);
		var plan = region.extend(empty(), Set.of());
		assertEquals(Set.of(EAD_FINISH), plan.requires.get(ARM_FAVOUR));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == ARM_FAVOUR && chain.contains(ARM_START)));
		assertTrue(TripSupplies.regionalPack(supplies, ARM_FAVOUR, region).instructions.stream().anyMatch(s -> s.contains("15 more")));
	}

	@Test
	void myArmRejectsBoostedWoodcuttingForFavourAndOnlyUsesObservedFavourAtTheGate()
	{
		statuses.put(MY_ARMS_BIG_ADVENTURE, 1);
		when(client.getVarbitValue(VarbitID.FAVOUR_PERCENTAGE)).thenReturn(59);
		when(client.getRealSkillLevel(Skill.WOODCUTTING)).thenReturn(9);
		when(client.getBoostedSkillLevel(Skill.WOODCUTTING)).thenReturn(15);
		when(client.getSkillExperience(Skill.WOODCUTTING)).thenReturn(Experience.getXpForLevel(9));
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.MACHETTE_OPAL)), List.of(stack(ItemID.DEATH_CLIMBINGBOOTS)),
			Optional.of(List.of()), true);
		var locked = new RegionalRoute(client, supplies, ARM_FAVOUR.destination).extend(empty(), Set.of());
		assertTrue(locked.blocked.get(ARM_FAVOUR).contains("base Woodcutting 10"));
		when(client.getRealSkillLevel(Skill.WOODCUTTING)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.FAVOUR_PERCENTAGE)).thenReturn(60);
		var ready = new RegionalRoute(client, supplies, ARM_FAVOUR.destination).extend(empty(), Set.of());
		assertTrue(ready.chains.stream().anyMatch(chain -> chain.get(0) == ARM_START));
		assertFalse(ready.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == ARM_MACHETE || stop == ARM_FAVOUR));
	}

	@Test
	void myArmPacksOnlyTheRemainingDungAndUnnotedSupercompost()
	{
		statuses.put(MY_ARMS_BIG_ADVENTURE, 0);
		when(client.getVarbitValue(VarbitID.MYARM)).thenReturn(110);
		when(client.getVarbitValue(VarbitID.MYARM_DUNG)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.MYARM_SUPERCOMPOST)).thenReturn(5);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.FEUD_CAMEL_POOH_BUCKET), stack(ItemID.BUCKET_ULTRACOMPOST)), List.of(),
			Optional.of(List.of(stack(ItemID.BUCKET_SUPERCOMPOST))), true);
		var region = new RegionalRoute(client, items, ARM_DUNG_PATCH.destination);
		assertEquals(ARM_DUNG_PATCH, region.interiorStop(region.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(items, ARM_COMPOST_PATCH, region);
		assertEquals(List.of("Withdraw 1 × buckets of supercompost (unnoted)"), pack.withdrawals);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BUCKET_SUPERCOMPOST
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 1));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BUCKET_ULTRACOMPOST));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SPADE
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		assertTrue(TripSupplies.regionalPack(items, ARM_DUNG_PATCH, region).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.SPADE));
	}

	@Test
	void myArmUsesAnOwnedCamuletOrTheFeudSourceForMissingDung()
	{
		statuses.put(MY_ARMS_BIG_ADVENTURE, 0);
		when(client.getVarbitValue(VarbitID.MYARM)).thenReturn(110);
		when(client.getVarbitValue(VarbitID.MYARM_DUNG)).thenReturn(2);
		var camulet = new TripSupplies.Snapshot(List.of(stack(ItemID.BUCKET_EMPTY), stack(ItemID.SPADE)),
			List.of(stack(ItemID.CAMULET)), Optional.empty(), true, false);
		var alKharid = new RegionalRoute(client, camulet, ARM_DUNG_CAMEL.destination);
		assertTrue(alKharid.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == ARM_DUNG_CAMEL));
		var pack = TripSupplies.regionalPack(camulet, ARM_DUNG_CAMEL, alKharid);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BUCKET_EMPTY && entry.getQuantity() == 1));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SUPERHOT_KEBAB_SAUCE));

		var noCamulet = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.SUPERHOT_KEBAB_SAUCE))), true);
		var desert = new RegionalRoute(client, noCamulet, ARM_DUNG_DESERT.destination).extend(empty(), Set.of());
		assertTrue(desert.chains.stream().anyMatch(chain -> chain.get(0) == ARM_DUNG_DESERT && !chain.contains(ARM_SAUCE)));
	}

	@Test
	void myArmDoesNotRepeatCleanupOnceMurcailyHasDeductedFavour()
	{
		statuses.put(MY_ARMS_BIG_ADVENTURE, 0);
		when(client.getVarbitValue(VarbitID.MYARM)).thenReturn(180);
		when(client.getVarbitValue(VarbitID.FAVOUR_PERCENTAGE)).thenReturn(59);
		var before = new RegionalRoute(client, null, ARM_TUBERS.destination).extend(empty(), Set.of());
		assertTrue(before.chains.stream().anyMatch(chain -> chain.subList(0, 3).equals(List.of(ARM_MACHETE, ARM_FAVOUR, ARM_TUBERS))));

		when(client.getVarbitValue(VarbitID.MYARM)).thenReturn(190);
		when(client.getVarbitValue(VarbitID.FAVOUR_PERCENTAGE)).thenReturn(0);
		var after = new RegionalRoute(client, null, ARM_TUBERS.destination).extend(empty(), Set.of());
		assertTrue(after.chains.stream().anyMatch(chain -> chain.get(0) == ARM_TUBERS));
		assertFalse(after.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == ARM_FAVOUR));
	}

	@Test
	void myArmResumesAfterPlantingAndSeparatesTheHarvestFromTheReward()
	{
		statuses.put(MY_ARMS_BIG_ADVENTURE, 0);
		when(client.getVarbitValue(VarbitID.MYARM)).thenReturn(240);
		when(client.getVarbitValue(VarbitID.MYARM_FAKEPATCH)).thenReturn(9);
		when(client.getVarbitValue(VarbitID.MYARM_TUBERS)).thenReturn(1);
		var care = new TripSupplies.Snapshot(List.of(stack(ItemID.BUCKET_ULTRACOMPOST)), List.of(), Optional.empty(), true);
		var region = new RegionalRoute(client, care, ARM_CARE.destination);
		var planned = region.extend(empty(), Set.of());
		assertTrue(planned.chains.contains(List.of(ARM_CARE, ARM_BABY, ARM_GIANT, ARM_SPADE, ARM_HARVEST, ARM_BURNT, ARM_FINISH)));
		assertTrue(TripSupplies.regionalPack(care, ARM_CARE, region).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.BUCKET_ULTRACOMPOST && entry.getAction() == TripSupplies.Action.KEEP));
		when(client.getVarbitValue(VarbitID.MYARM)).thenReturn(260);
		var fight = new RegionalRoute(client, care, ARM_GIANT.destination);
		assertEquals(ARM_GIANT, fight.interiorStop(fight.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.MYARM)).thenReturn(310);
		assertTrue(new RegionalRoute(client, care, ARM_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(ARM_FINISH)));
		assertEquals(0, RegionalRoute.questPointsAt(ARM_BURNT));
		assertEquals(1, RegionalRoute.questPointsAt(ARM_FINISH));
		assertEquals(Map.of(Skill.FARMING, 5000, Skill.HERBLORE, 10000), RegionalRoute.rewards(MY_ARMS_BIG_ADVENTURE));
	}

	@Test
	void hazeelCultOffersTheChoiceWithoutProjectingEitherEnding()
	{
		statuses.put(HAZEEL_CULT, 1);
		var plan = new RegionalRoute(client, null, HC_START.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(HC_START, HC_CAVE_INTRO, HC_CHOOSE)));
		assertTrue(plan.chains.stream().flatMap(List::stream).noneMatch(stop -> stop == HC_CERIL_FINISH || stop == HC_HAZEEL_FINISH));
		statuses.put(HAZEEL_CULT, 0);
		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(3);
		var inside = new RegionalRoute(client, null, HC_CHOOSE.destination);
		assertEquals(HC_CHOOSE, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void hazeelCultUsesConfirmedValvesAndRequiresEveryOutstandingTurnBeforeTheRaft()
	{
		statuses.put(HAZEEL_CULT, 0);
		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.HAZEELCULT_CLIVET_LOCATION)).thenReturn(1);
		var cave = hazeelAt(null, HC_CHOOSE.destination, 0b00011);
		var plan = cave.extend(empty(), Set.of());
		assertEquals(Set.of(HC_EXIT_VALVES), plan.requires.get(HC_EAST));
		assertEquals(Set.of(HC_EAST, HC_ZOO, HC_MONASTERY), plan.requires.get(HC_CAVE_VISIT));
		assertTrue(plan.chains.contains(List.of(HC_MONASTERY)));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == HC_WEST || stop == HC_BRIDGE));
		assertTrue(cave.extend(empty(), Set.of(HC_EAST)).blocked.get(HC_CAVE_VISIT).contains("outstanding valve"));
	}

	@Test
	void hazeelCultResumesCerilsArmourRecoveryAndTheRealRewardAfterTheFalseEnding()
	{
		statuses.put(HAZEEL_CULT, 0);
		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.HAZEELCULT_CLIVET_LOCATION)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.HAZEELCULT_ALOMONE_VIS)).thenReturn(2);
		var cave = hazeelAt(null, HC_ARMOUR.destination, 0);
		var recovery = cave.extend(empty(), Set.of());
		assertEquals(HC_ARMOUR, cave.interiorStop(recovery.chains));
		assertTrue(recovery.chains.contains(List.of(HC_ARMOUR, HC_RETURN_RAFT, HC_CAVE_OUT,
			HC_HAND_ARMOUR, HC_EVIDENCE, HC_CERIL_FINISH)));
		assertEquals(0, RegionalRoute.questPointsAt(HC_HAND_ARMOUR));

		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(7);
		when(client.getVarbitValue(VarbitID.HAZEELCULT_GIVEN_ARMOUR)).thenReturn(1);
		assertTrue(hazeelAt(null, HC_EVIDENCE.destination, 0).extend(empty(), Set.of()).chains
			.contains(List.of(HC_EVIDENCE, HC_CERIL_FINISH)));
		when(client.getVarbitValue(VarbitID.HAZEELCULT_JONES_CUTSCENE)).thenReturn(1);
		assertTrue(hazeelAt(null, HC_EVIDENCE.destination, 0).extend(empty(), Set.of()).chains
			.contains(List.of(HC_CERIL_FINISH)));
	}

	@Test
	void hazeelCultReusesBankedPoisonAndResumesTheCultBranchAfterTheKitchen()
	{
		statuses.put(HAZEEL_CULT, 0);
		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(4);
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.POISON))), true);
		var region = hazeelAt(banked, HC_KITCHEN_POISON.destination, 31);
		var plan = region.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == HC_KITCHEN_POISON && chain.contains(HC_RANGE)));
		assertFalse(plan.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == HC_POISON));
		assertEquals(List.of("Withdraw 1 × Clivet’s quest poison (unnoted)"),
			TripSupplies.regionalPack(banked, HC_KITCHEN_POISON, region).withdrawals);

		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.CARNILLEAN_DOG_VIS)).thenReturn(1);
		var kitchen = hazeelAt(banked, HC_RANGE.destination, 31);
		assertEquals(HC_EXIT_KITCHEN, kitchen.interiorStop(kitchen.extend(empty(), Set.of()).chains));
		assertTrue(kitchen.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.contains(HC_MARK)
			&& chain.indexOf(HC_MARK) < chain.indexOf(HC_RAFT)));
	}

	@Test
	void hazeelCultReusesTheBankedScrollAndResumesTheFinalDialogue()
	{
		statuses.put(HAZEEL_CULT, 0);
		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(6);
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.HAZEEL_SCROLL))), true);
		var region = hazeelAt(banked, HC_RETURN_CAVE.destination, 31);
		var plan = region.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(HC_RETURN_CAVE, HC_RETURN_SCROLL_RAFT, HC_HAZEEL_FINISH)));
		assertEquals(List.of("Withdraw 1 × Hazeel scroll (unnoted)"),
			TripSupplies.regionalPack(banked, HC_RETURN_CAVE, region).withdrawals);
		when(client.getVarbitValue(VarbitID.HAZEELCULT_GIVEN_SCROLL)).thenReturn(1);
		var inside = hazeelAt(null, HC_HAZEEL_FINISH.destination, 0);
		assertEquals(HC_HAZEEL_FINISH, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
		assertEquals(1, RegionalRoute.questPointsAt(HC_HAZEEL_FINISH));
	}

	@Test
	void hazeelCultProjectsThievingOnlyAtTheChosenEnding()
	{
		statuses.put(HAZEEL_CULT, 0);
		statuses.put(DESERT_TREASURE, 0);
		when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(11);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(52);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(52);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(53) - 1200);
		var region = hazeelAt(null, HC_POISON_CAVE.destination, 31);
		assertEquals(Set.of(HC_HAZEEL_FINISH), region.extend(empty(), Set.of()).requires.get(DT1_SHADOW_CROSS));
		assertTrue(region.extend(empty(), Set.of(HC_HAZEEL_FINISH)).blocked.get(DT1_SHADOW_CROSS).contains("base Thieving 53"));
		assertEquals(Map.of(Skill.THIEVING, 1500), RegionalRoute.rewards(HAZEEL_CULT));
	}

	private RegionalRoute hazeelAt(TripSupplies.Snapshot items, WorldPoint player, int confirmed)
	{
		return new RegionalRoute(client, items, player, true, Evidence.UNKNOWN, false, PlanningProgress.UNKNOWN,
			PlanningEvidence.UNKNOWN, confirmed);
	}

	@Test
	void generalsShadowStartsAfterFightArenaAndTheAssignedFinalGhost()
	{
		statuses.put(FIGHT_ARENA, 1);
		statuses.put(THE_GENERALS_SHADOW, 1);
		statuses.put(CURSE_OF_THE_EMPTY_LORD, 0);
		when(client.getVarbitValue(VarbitID.SECRET_GHOST_RANDOMISER)).thenReturn(2);
		for (int flag : List.of(VarbitID.SECRET_GHOST1_BACKSTORY, VarbitID.SECRET_GHOST2_BACKSTORY,
			VarbitID.SECRET_GHOST3_BACKSTORY, VarbitID.SECRET_GHOST4_BACKSTORY, VarbitID.SECRET_GHOST5_BACKSTORY))
			when(client.getVarbitValue(flag)).thenReturn(1);

		var route = new RegionalRoute(client, shadowItems(List.of()), GSH_START.destination);
		var plan = route.extend(empty(), Set.of());
		assertEquals(Set.of(FA_FINISH, CURSE_VIGGORA_SLAYER), plan.requires.get(GSH_START));
		assertEquals(Set.of(GSH_NOTE), plan.requires.get(GSH_KARAMJA));
		assertEquals(Set.of(GSH_KARAMJA, GSH_GNOME, GSH_FALADOR, GSH_SHANTAY), plan.requires.get(GSH_REPORT));
		assertTrue(route.extend(empty(), Set.of(CURSE_VIGGORA_SLAYER)).blocked.get(GSH_START).contains("ghostly robe"));
	}

	@Test
	void generalsShadowRoutesUnvisitedScoutsIndependentlyAndBlocksTheReportIfOneIsSkipped()
	{
		statuses.put(THE_GENERALS_SHADOW, 0);
		when(client.getVarbitValue(VarbitID.SHADOW_MAJ_MAIN)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.SHADOW_MAJ_SCOUT1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SHADOW_MAJ_SCOUT4)).thenReturn(1);
		var items = shadowItems(List.of());
		for (var first : List.of(GSH_GNOME, GSH_FALADOR))
		{
			var region = new RegionalRoute(client, items, first.destination);
			var plan = region.extend(empty(), Set.of());
			assertEquals(Set.of(GSH_GNOME, GSH_FALADOR), plan.requires.get(GSH_REPORT));
			var route = CheckpointPlanner.plan(plan.chains, first.destination, items, 0, 0, false, false,
				null, null, null, null, null, null, region, plan.requires);
			assertEquals(first, route.stops.get(0));
			var paused = region.extend(empty(), Set.of(GSH_GNOME));
			assertTrue(paused.chains.contains(List.of(GSH_FALADOR)));
			assertTrue(paused.blocked.get(GSH_REPORT).contains("outstanding scout"));
		}
	}

	@Test
	void generalsShadowBudgetsTheBribeOnceAndReusesTheBankedNote()
	{
		statuses.put(THE_GENERALS_SHADOW, 0);
		when(client.getVarbitValue(VarbitID.SHADOW_MAJ_MAIN)).thenReturn(5);
		var items = shadowItems(List.of(new TripSupplies.Stack(ItemID.COINS, 40, false)));
		var route = new RegionalRoute(client, items, GSH_SEER.destination);
		assertEquals(GSH_SEER, route.interiorStop(route.extend(empty(), Set.of()).chains));
		var bribe = TripSupplies.regionalPack(items, GSH_SEER, route);
		assertTrue(bribe.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 40));

		when(client.getVarbitValue(VarbitID.SHADOW_MAJ_SEER)).thenReturn(1);
		var paid = new RegionalRoute(client, items, GSH_SEER.destination);
		assertFalse(TripSupplies.regionalPack(items, GSH_SEER, paid).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS));
		assertTrue(TripSupplies.regionalPack(items, GSH_SEER, paid).instructions.stream().anyMatch(line -> line.contains("replacement note")));

		var bankedNote = shadowItems(List.of(stack(ItemID.SHADOW_MAJ_SEERS_NOTE)));
		var banked = new RegionalRoute(client, bankedNote, GSH_NOTE.destination);
		assertTrue(banked.extend(empty(), Set.of()).chains.contains(List.of(GSH_NOTE)));
		assertEquals(List.of("Withdraw 1 × Sin Seer’s note (unnoted)"), TripSupplies.regionalPack(bankedNote, GSH_NOTE, banked).withdrawals);
	}

	@Test
	void generalsShadowBudgetsTheKaramjaFerryAndRequiresTheAmuletInsteadOfMorytaniaLegs()
	{
		statuses.put(THE_GENERALS_SHADOW, 0);
		when(client.getVarbitValue(VarbitID.SHADOW_MAJ_MAIN)).thenReturn(15);
		var equipped = new java.util.ArrayList<TripSupplies.Stack>();
		GhostlyRobesProgress.ROBES.forEach(id -> equipped.add(stack(id)));
		equipped.add(stack(ItemID.RING_OF_SHADOWS_UNCHARGED));
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.MORYTANIA_LEGS_MEDIUM)), equipped,
			Optional.of(List.of(new TripSupplies.Stack(ItemID.COINS, 30, false))), false);
		var region = new RegionalRoute(client, items, KaramjaTravel.SARIM);
		assertEquals(Set.of(CURSE_AMULET), region.extend(empty(), Set.of()).requires.get(GSH_KARAMJA));
		var pack = TripSupplies.regionalPack(items, GSH_KARAMJA, region);
		assertArrayEquals(new int[]{30}, pack.entries.stream().filter(entry -> entry.getItemId() == ItemID.COINS)
			.mapToInt(TripSupplies.Entry::getQuantity).toArray());
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.AMULET_OF_GHOSTSPEAK
			&& entry.getAction() == TripSupplies.Action.OBTAIN));

		var island = new RegionalRoute(client, items, GSH_KARAMJA.destination);
		assertFalse(TripSupplies.regionalPack(items, GSH_KARAMJA, island).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS));
	}

	@Test
	void generalsShadowRecoversTheLegOutsideAndContinuesAnActiveFightWithoutIt()
	{
		statuses.put(THE_GENERALS_SHADOW, 0);
		when(client.getVarbitValue(VarbitID.SHADOW_MAJ_MAIN)).thenReturn(25);
		var missing = shadowItems(List.of());
		var cave = new RegionalRoute(client, missing, GSH_CRACK.destination);
		assertTrue(cave.extend(empty(), Set.of()).chains.contains(List.of(GSH_LEG, GSH_CAVE, GSH_CRACK, GSH_BOUNCER)));
		var banked = shadowItems(List.of(stack(ItemID.SHADOW_MAJ_SEVERED_LEG_INV)));
		var entrance = new RegionalRoute(client, banked, GSH_CAVE.destination);
		assertTrue(entrance.extend(empty(), Set.of()).chains.contains(List.of(GSH_CAVE, GSH_CRACK, GSH_BOUNCER)));
		assertEquals(List.of("Withdraw 1 × severed leg (unnoted)"), TripSupplies.regionalPack(banked, GSH_CAVE, entrance).withdrawals);
		var arena = new RegionalRoute(client, missing, GSH_BOUNCER.destination);
		assertEquals(GSH_BOUNCER, arena.interiorStop(arena.extend(empty(), Set.of()).chains));
		var fightPack = TripSupplies.regionalPack(missing, GSH_BOUNCER, arena);
		assertTrue(fightPack.entries.isEmpty());
		assertTrue(fightPack.instructions.stream().anyMatch(line -> line.contains("Prayer is disabled")));
	}

	@Test
	void generalsShadowProjectsTheSlayerRewardOnlyAfterBouncer()
	{
		statuses.put(THE_GENERALS_SHADOW, 0);
		statuses.put(PERILOUS_MOON, 1);
		when(client.getVarbitValue(VarbitID.SHADOW_MAJ_MAIN)).thenReturn(25);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(47);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(Experience.getXpForLevel(48) - 1500);
		var region = new RegionalRoute(client, shadowItems(List.of()), GSH_BOUNCER.destination);
		assertEquals(Set.of(GSH_BOUNCER), region.extend(empty(), Set.of()).requires.get(MOON_START));
		assertTrue(region.extend(empty(), Set.of(GSH_BOUNCER)).blocked.get(MOON_START).contains("1500 XP"));
		assertEquals(Map.of(Skill.SLAYER, 2000), RegionalRoute.rewards(THE_GENERALS_SHADOW));
		assertEquals(0, RegionalRoute.questPointsAt(GSH_BOUNCER));
	}

	private static TripSupplies.Snapshot shadowItems(List<TripSupplies.Stack> bank)
	{
		var equipment = new java.util.ArrayList<TripSupplies.Stack>();
		GhostlyRobesProgress.ROBES.forEach(id -> equipment.add(stack(id)));
		equipment.add(stack(ItemID.FD_RING_VISIBILITY));
		equipment.add(stack(ItemID.AMULET_OF_GHOSTSPEAK_ENCHANTED));
		return new TripSupplies.Snapshot(List.of(), equipment, Optional.of(bank), false);
	}

	@Test
	void deviousMindsUsesProjectedPrerequisitesAndDefersSmithingToTheWhetstone()
	{
		statuses.put(DEVIOUS_MINDS, 1);
		statuses.put(DORICS_QUEST, 1);
		when(client.getRealSkillLevel(Skill.SMITHING)).thenReturn(64);
		when(client.getBoostedSkillLevel(Skill.SMITHING)).thenReturn(64);
		when(client.getSkillExperience(Skill.SMITHING)).thenReturn(Experience.getXpForLevel(64));
		var region = new RegionalRoute(client, null, DEV_START.destination);
		var beforeBoost = region.extend(empty(), Set.of());
		assertEquals(Set.of(DORIC_DELIVER), beforeBoost.requires.get(DEV_START));
		assertTrue(beforeBoost.chains.contains(List.of(DEV_START)));
		assertTrue(beforeBoost.blocked.get(DEV_BLADE).contains("Temporary boosts count"));

		when(client.getBoostedSkillLevel(Skill.SMITHING)).thenReturn(65);
		var boosted = new RegionalRoute(client, null, DEV_START.destination).extend(empty(), Set.of());
		assertTrue(boosted.chains.stream().anyMatch(chain -> chain.containsAll(List.of(DEV_START, DEV_BLADE, DEV_FINISH))));
		assertEquals(Map.of(Skill.RUNECRAFT, 5000, Skill.FLETCHING, 5000, Skill.SMITHING, 6500),
			RegionalRoute.rewards(DEVIOUS_MINDS));
		assertEquals(1, RegionalRoute.questPointsAt(DEV_FINISH));
	}

	@Test
	void deviousMindsRequiresBaseRunecraftAndAcceptsAProjectedReward()
	{
		statuses.put(DEVIOUS_MINDS, 1);
		when(client.getRealSkillLevel(Skill.RUNECRAFT)).thenReturn(49);
		when(client.getBoostedSkillLevel(Skill.RUNECRAFT)).thenReturn(52);
		when(client.getSkillExperience(Skill.RUNECRAFT)).thenReturn(Experience.getXpForLevel(50) - 800);
		var region = new RegionalRoute(client, null, DEV_START.destination);
		assertTrue(region.extend(empty(), Set.of()).blocked.get(DEV_START).contains("base Runecraft 50"));
		var support = new HouseRoute.Plan(List.of(List.of(ABYSS_RETURN)), Map.of(), Map.of());
		assertEquals(Set.of(ABYSS_RETURN), region.extend(support, Set.of()).requires.get(DEV_START));
	}

	@Test
	void deviousMindsResumesAtTheCarriedOrBankedWeaponAndAcceptsTheSpool()
	{
		statuses.put(DEVIOUS_MINDS, 0);
		when(client.getVarbitValue(VarbitID.DEVIOUS_MAIN)).thenReturn(20);
		var blade = new TripSupplies.Snapshot(List.of(stack(ItemID.BOWSTRING_SPOOL), stack(ItemID.RCU_POUCH_LARGE)),
			List.of(), Optional.of(List.of(stack(ItemID.DEVIOUS_SLENDERBLADE))), true);
		var region = new RegionalRoute(client, blade, DEV_BLADE.destination);
		var plan = region.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.size() >= 2 && chain.subList(0, 2).equals(List.of(DEV_STRING, DEV_WEAPON))));
		var pack = TripSupplies.regionalPack(blade, DEV_STRING, region);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BOWSTRING_SPOOL));
		assertEquals(List.of("Withdraw 1 × slender blade (unnoted)"), pack.withdrawals);
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BOW_STRING));
	}

	@Test
	void deviousMindsRepairsDegradedPouchesAndReplacesAnOrbBeforeReloading()
	{
		statuses.put(DEVIOUS_MINDS, 0);
		when(client.getVarbitValue(VarbitID.DEVIOUS_MAIN)).thenReturn(30);
		var damaged = new TripSupplies.Snapshot(List.of(stack(ItemID.RCU_POUCH_LARGE_DEGRADE)), List.of(),
			Optional.of(List.of()), true);
		var region = new RegionalRoute(client, damaged, DEV_ORB.destination);
		var plan = region.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.size() >= 4 && chain.subList(0, 4)
			.equals(List.of(DEV_REPAIR, DEV_ORB, DEV_ILLUMINATE, DEV_ABYSS))));
		assertTrue(TripSupplies.regionalPack(damaged, DEV_REPAIR, region).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.RCU_POUCH_LARGE_DEGRADE));
		var banked = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.RCU_POUCH_LARGE_DEGRADE))), true);
		assertTrue(TripSupplies.regionalPack(banked, DEV_REPAIR, region).withdrawals.isEmpty());
		var emptyInventory = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		assertEquals(3, TripSupplies.regionalPack(emptyInventory, DEV_POUCH, region).leaveFree);

		var ultimate = new TripSupplies.Snapshot(List.of(stack(ItemID.RCU_POUCH_LARGE), stack(ItemID.DEVIOUS_GLOWINGORB)),
			List.of(), Optional.empty(), true, false);
		var equipped = new RegionalRoute(client, ultimate, DEV_ORB.destination);
		assertTrue(equipped.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == DEV_ILLUMINATE));
		assertTrue(TripSupplies.regionalPack(ultimate, DEV_ILLUMINATE, equipped).instructions.stream()
			.anyMatch(instruction -> instruction.contains("before combining")));
	}

	@Test
	void deviousMindsResumesWithTheBankedColossalPouchAndObservedLawAltar()
	{
		statuses.put(DEVIOUS_MINDS, 0);
		when(client.getVarbitValue(VarbitID.DEVIOUS_MAIN)).thenReturn(40);
		var banked = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.DEVIOUS_GLOWINGPOUCH_COLOSSAL))), false);
		var departure = new RegionalRoute(client, banked, DEV_ABYSS.destination);
		assertTrue(departure.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == DEV_ABYSS));
		assertEquals(List.of("Withdraw 1 × illuminated large or colossal pouch (unnoted)"),
			TripSupplies.regionalPack(banked, DEV_ABYSS, departure).withdrawals);
		var carried = new TripSupplies.Snapshot(List.of(stack(ItemID.DEVIOUS_GLOWINGPOUCH_COLOSSAL)),
			List.of(), Optional.empty(), true);
		var inside = new RegionalRoute(client, carried, DEV_EXIT.destination);
		assertEquals(DEV_EXIT, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void deviousMindsSendsThePlayerToTheHighPriestAfterTheAltarCutscene()
	{
		statuses.put(DEVIOUS_MINDS, 0);
		when(client.getVarbitValue(VarbitID.DEVIOUS_MAIN)).thenReturn(40);
		var spent = new TripSupplies.Snapshot(List.of(stack(ItemID.RCU_POUCH_LARGE)), List.of(),
			Optional.of(List.of()), true);
		var plan = new RegionalRoute(client, spent, DEV_ALTAR.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.size() >= 3 && chain.subList(0, 3)
			.equals(List.of(DEV_ALTAR, DEV_LEAVE, DEV_BODY))));
	}

	@Test
	void deviousMindsUsesTheFreeBoatAfterSearchingTheMonkAndOmitsItOnEntrana()
	{
		statuses.put(DEVIOUS_MINDS, 0);
		when(client.getVarbitValue(VarbitID.DEVIOUS_MAIN)).thenReturn(60);
		var mainland = new RegionalRoute(client, null, DEV_BODY.destination).extend(empty(), Set.of());
		assertTrue(mainland.chains.contains(List.of(DEV_SAIL, DEV_PRIEST, DEV_RETURN, DEV_FINISH)));
		var island = new RegionalRoute(client, null, SandProgress.ENTRANA_DOCK);
		var local = island.extend(empty(), Set.of());
		assertEquals(DEV_PRIEST, island.interiorStop(local.chains));
		assertTrue(local.chains.contains(List.of(DEV_PRIEST, DEV_RETURN, DEV_FINISH)));
	}

	@Test
	void desertTreasureStartsAfterTouristTrapAndFansOutAfterTheMirrors()
	{
		statuses.put(DESERT_TREASURE, 1);
		statuses.put(THE_TOURIST_TRAP, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId())).thenReturn(27);
		var route = new RegionalRoute(client, null, DT1_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(TOUR_FINISH), route.requires.get(DT1_START));
		for (var branch : List.of(DT1_SMOKE_ENTRY, DT1_SHADOW_RASOLO, DT1_BLOOD_MALAK, DT1_ICE_BOOTS))
			assertEquals(Set.of(DT1_MIRRORS), route.requires.get(branch));
		assertEquals(Set.of(DT1_SMOKE_FIGHT, DT1_SHADOW_RECOVER, DT1_BLOOD_CLAIM, DT1_ICE_BLOCKS, DT1_MIRRORS),
			route.requires.get(DT1_PLACE_BLOOD));
		assertEquals(Set.of(DT1_PLACE_SHADOW), route.requires.get(DT1_PYRAMID));
		assertEquals(Map.of(Skill.MAGIC, 20006), RegionalRoute.rewards(DESERT_TREASURE));
		assertEquals(3, RegionalRoute.questPointsAt(DT1_FINISH));
	}

	@Test
	void desertTreasureCountsPartlyDeliveredAndNotedMirrorSupplies()
	{
		statuses.put(DESERT_TREASURE, 0);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(9);
		when(client.getVarbitValue(VarbitID.FD_MAGICLOG)).thenReturn(7);
		when(client.getVarbitValue(VarbitID.FD_STEELBAR)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.FD_GLASS)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.FD_BONES)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.Cert.MAGIC_LOGS, 2, true)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.MAGIC_LOGS, 3, false))), true);
		var model = new RegionalRoute(client, items, DT1_MATERIALS.destination);
		var pack = TripSupplies.regionalPack(items, DT1_MATERIALS, model);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MAGIC_LOGS && entry.getQuantity() == 2
			&& entry.getAction() == TripSupplies.Action.KEEP));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MAGIC_LOGS && entry.getQuantity() == 3
			&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.withdrawalAdvice().endsWith("(noted)")));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BONES || entry.getItemId() == ItemID.STEEL_BAR));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MOLTEN_GLASS && entry.getQuantity() == 1
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void desertTreasureKeepsPlacedAndBankedDiamondsAndRecoversOnlyOutstandingOnes()
	{
		statuses.put(DESERT_TREASURE, 0);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(12);
		when(client.getVarbitValue(VarbitID.FD_COLUMN_ICE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FD_SHADOWWARRIOR_QUEST)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.FDVW_SUBQUEST)).thenReturn(2);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.FD_SILVER_POT_BLOOD_SPICED_BLESSED),
			stack(ItemID.FD_RING_VISIBILITY)), List.of(), Optional.of(List.of(stack(ItemID.FD_DIAMOND_FIRE))), true);
		var region = new RegionalRoute(client, items, DT1_BLOOD_MALAK.destination);
		var plan = region.extend(empty(), Set.of());
		var route = plan.chains.stream().flatMap(List::stream).collect(java.util.stream.Collectors.toSet());
		assertTrue(route.containsAll(Set.of(DT1_SHADOW_RECOVER, DT1_BLOOD_GARLIC, DT1_PLACE_SMOKE)));
		assertFalse(route.contains(DT1_SHADOW_FIGHT) || route.contains(DT1_BLOOD_SPICE) || route.contains(DT1_SMOKE_ENTRY)
			|| route.contains(DT1_PLACE_ICE));
		assertTrue(TripSupplies.regionalPack(items, DT1_PLACE_SMOKE, region).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.FD_DIAMOND_FIRE && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(region.extend(empty(), Set.of(DT1_SHADOW_RECOVER)).blocked.get(DT1_FINISH).contains("outstanding diamond"));
	}

	@Test
	void desertTreasureLetsAnUltimateIronmanPlaceAnOwnedDiamondIndependently()
	{
		statuses.put(DESERT_TREASURE, 0);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(11);
		var ultimate = new TripSupplies.Snapshot(List.of(stack(ItemID.FD_DIAMOND_FIRE)), List.of(), Optional.empty(), true, false);
		var plan = new RegionalRoute(client, ultimate, DT1_PLACE_SMOKE.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(DT1_PLACE_SMOKE)));
		assertFalse(plan.requires.containsKey(DT1_PLACE_SMOKE));
		assertEquals(Set.of(DT1_PLACE_BLOOD, DT1_PLACE_SMOKE, DT1_PLACE_ICE, DT1_PLACE_SHADOW), plan.requires.get(DT1_PYRAMID));
	}

	@Test
	void desertTreasureObservesTorchAndGateProgress()
	{
		statuses.put(DESERT_TREASURE, 0);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(11);
		when(client.getVarbitValue(VarbitID.FD_TORCH_COUNT1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FD_TORCH_COUNT2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FD_TORCH_COUNT3)).thenReturn(1);
		var mask = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.GASMASK)), Optional.of(List.of()), true);
		var cave = new RegionalRoute(client, mask, new WorldPoint(3318, 9388, 0));
		var plan = cave.extend(empty(), Set.of());
		assertEquals(DT1_SMOKE_NW, cave.interiorStop(plan.chains));
		assertTrue(plan.chains.contains(List.of(DT1_SMOKE_NW, DT1_SMOKE_KEY, DT1_SMOKE_GATE, DT1_SMOKE_FIGHT)));

		when(client.getVarbitValue(VarbitID.FD_FIREWARGATE)).thenReturn(1);
		var forecourt = new RegionalRoute(client, mask, new WorldPoint(3302, 9376, 0));
		assertTrue(forecourt.extend(empty(), Set.of()).chains.contains(List.of(DT1_SMOKE_GATE, DT1_SMOKE_FIGHT)));
		assertFalse(TripSupplies.regionalPack(mask, DT1_SMOKE_GATE, forecourt).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.FD_FIREKEY));
	}

	@Test
	void desertTreasureDefersBoostableAndBaseSkillGatesToTheirActions()
	{
		statuses.put(DESERT_TREASURE, 0);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(11);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(49);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(50);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(52);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(55);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(52));
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(49);
		when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(53);
		when(client.getSkillExperience(Skill.MAGIC)).thenReturn(Experience.getXpForLevel(49));
		var result = new RegionalRoute(client, null, DT1_MIRRORS.destination).extend(empty(), Set.of());
		assertTrue(result.chains.stream().anyMatch(chain -> chain.contains(DT1_SMOKE_NE)));
		assertTrue(result.blocked.get(DT1_SHADOW_CROSS).contains("base Thieving 53"));
		assertTrue(result.blocked.get(DT1_PLACE_SMOKE).contains("base Magic 50"));
	}

	@Test
	void desertTreasureCanSourceTheGasMaskFromPlagueCityBelowSlayerTen()
	{
		statuses.put(DESERT_TREASURE, 0);
		statuses.put(PLAGUE_CITY, 1);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(11);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(1);
		when(client.getBoostedSkillLevel(Skill.SLAYER)).thenReturn(1);
		var supplies = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var region = new RegionalRoute(client, supplies, DT1_SMOKE_ENTRY.destination);
		assertEquals(Set.of(PL_MASK), region.extend(empty(), Set.of()).requires.get(DT1_SMOKE_ENTRY));
		assertTrue(TripSupplies.regionalPack(supplies, DT1_SMOKE_ENTRY, region).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.GASMASK && entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void desertTreasureResumesThePyramidAfterAnEjectionOrRelog()
	{
		statuses.put(DESERT_TREASURE, 0);
		when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(13);
		var inside = new RegionalRoute(client, null, DT1_PYRAMID_2.destination);
		var plan = inside.extend(empty(), Set.of());
		assertEquals(DT1_PYRAMID_2, inside.interiorStop(plan.chains));
		assertTrue(plan.chains.contains(List.of(DT1_PYRAMID_2, DT1_PYRAMID_3, DT1_PYRAMID_DOOR, DT1_FINISH)));
		assertTrue(new RegionalRoute(client, null, DT1_PYRAMID.destination).extend(empty(), Set.of()).chains
			.contains(List.of(DT1_PYRAMID, DT1_PYRAMID_1, DT1_PYRAMID_2, DT1_PYRAMID_3, DT1_PYRAMID_DOOR, DT1_FINISH)));
	}

	@Test
	void feudChecksRealThievingAndModelsItsFixedReward()
	{
		statuses.put(THE_FEUD, 1);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(29);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(32);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(29));
		var blocked = new RegionalRoute(client, null, FEUD_START.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(FEUD_START).contains("base Thieving 30"));
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(30);
		var plan = new RegionalRoute(client, null, FEUD_START.destination).extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == FEUD_START && chain.contains(FEUD_FINISH)));
		assertEquals(1, RegionalRoute.questPointsAt(FEUD_FINISH));
		assertEquals(Map.of(Skill.THIEVING, 15000), RegionalRoute.rewards(THE_FEUD));
	}

	@Test
	void feudPacksTheRemainingBeerAndReusesAnOwnedDisguise()
	{
		statuses.put(THE_FEUD, 0);
		when(client.getVarbitValue(VarbitID.FEUD_VAR)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FEUD_VAR_DRINK)).thenReturn(2);
		var disguise = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.FEUD_DESERT_DISGUISE)), Optional.of(List.of()), true);
		var route = new RegionalRoute(client, disguise, FEUD_BEER.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == FEUD_BEER && !chain.contains(FEUD_DISGUISE)));
		var pack = TripSupplies.regionalPack(disguise, FEUD_BEER, route).entries;
		assertTrue(pack.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 2));
		assertTrue(pack.stream().anyMatch(entry -> entry.getItemId() == ItemID.BEER && entry.getQuantity() == 1));
		when(client.getVarbitValue(VarbitID.FEUD_VAR_DRINK)).thenReturn(3);
		var lastDialogue = new RegionalRoute(client, disguise, FEUD_BEER.destination);
		assertFalse(TripSupplies.regionalPack(disguise, FEUD_BEER, lastDialogue).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.BEER || entry.getItemId() == ItemID.COINS));
	}

	@Test
	void feudResumesTheHagFromHeldIngredientsAndTheVillaFromInside()
	{
		statuses.put(THE_FEUD, 0);
		when(client.getVarbitValue(VarbitID.FEUD_VAR)).thenReturn(17);
		when(client.getVarbitValue(VarbitID.FEUD_VAR_DRINK_FOUND)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FEUD_HAG_LIST)).thenReturn(1);
		var snake = new TripSupplies.Snapshot(List.of(stack(ItemID.BASKET_WITH_SNAKE)), List.of(), Optional.of(List.of()), true);
		assertTrue(new RegionalRoute(client, snake, FEUD_HAG.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == FEUD_SNAKE_HANDIN && !chain.contains(FEUD_CHARM) && !chain.contains(FEUD_SNAKE)));
		when(client.getVarbitValue(VarbitID.FEUD_VAR)).thenReturn(18);
		var dung = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.FEUD_CAMEL_POOH_BUCKET))), true);
		var hag = new RegionalRoute(client, dung, FEUD_HAG.destination);
		assertTrue(hag.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == FEUD_DUNG_HANDIN && !chain.contains(FEUD_SAUCE) && !chain.contains(FEUD_DUNG)));
		assertTrue(TripSupplies.regionalPack(dung, FEUD_DUNG_HANDIN, hag).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.FEUD_CAMEL_POOH_BUCKET && entry.getAction() == TripSupplies.Action.WITHDRAW));
		when(client.getVarbitValue(VarbitID.FEUD_VAR)).thenReturn(14);
		var villa = new RegionalRoute(client, null, FEUD_SAFE.destination);
		assertEquals(FEUD_SAFE, villa.interiorStop(villa.extend(empty(), Set.of()).chains));
	}

	@Test
	void touristTrapStartsBeforeItsBoostablePrototypeSkills()
	{
		statuses.put(THE_TOURIST_TRAP, 1);
		when(client.getRealSkillLevel(Skill.SMITHING)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.SMITHING)).thenReturn(19);
		when(client.getSkillExperience(Skill.SMITHING)).thenReturn(Experience.getXpForLevel(19));
		when(client.getRealSkillLevel(Skill.FLETCHING)).thenReturn(9);
		when(client.getBoostedSkillLevel(Skill.FLETCHING)).thenReturn(9);
		when(client.getSkillExperience(Skill.FLETCHING)).thenReturn(Experience.getXpForLevel(9));
		var early = new RegionalRoute(client, null, TOUR_START.destination).extend(empty(), Set.of());
		assertTrue(early.chains.stream().anyMatch(chain -> chain.get(0) == TOUR_START && chain.contains(TOUR_REPORT_PLANS)));
		assertTrue(early.blocked.get(TOUR_SMITH).contains("Smithing 20"));
		statuses.put(THE_TOURIST_TRAP, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId())).thenReturn(13);
		when(client.getBoostedSkillLevel(Skill.SMITHING)).thenReturn(20);
		var unboosted = new RegionalRoute(client, null, TOUR_SMITH.destination).extend(empty(), Set.of());
		int fletchingShortfall = Experience.getXpForLevel(10) - Experience.getXpForLevel(9);
		assertTrue(unboosted.skillGaps.contains(new SkillGap(TOUR_FLETCH, Skill.FLETCHING, 10, fletchingShortfall)));
		assertTrue(unboosted.blocked.get(TOUR_FLETCH).contains(SkillGap.xpNeeded(fletchingShortfall)));
		when(client.getBoostedSkillLevel(Skill.FLETCHING)).thenReturn(10);
		var boosted = new RegionalRoute(client, null, TOUR_SMITH.destination).extend(empty(), Set.of());
		assertTrue(boosted.chains.stream().anyMatch(chain -> chain.get(0) == TOUR_SMITH && chain.contains(TOUR_FLETCH)));
		assertEquals(2, RegionalRoute.questPointsAt(TOUR_FINISH));
		assertTrue(RegionalRoute.rewards(THE_TOURIST_TRAP).isEmpty());
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId())).thenReturn(27);
		var stores = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var irena = new RegionalRoute(client, stores, TOUR_FINISH.destination);
		assertTrue(TripSupplies.regionalPack(stores, TOUR_FINISH, irena).instructions.stream()
			.anyMatch(advice -> advice.contains("choose the same skill twice")));
	}

	@Test
	void touristTrapDoesNotRepackBarsOnceThePrototypeTipIsPresent()
	{
		statuses.put(THE_TOURIST_TRAP, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId())).thenReturn(13);
		var tip = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.FEATHER, 20, false)), List.of(),
			Optional.of(List.of(stack(ItemID.THPROTODARTTIP))), true);
		var bedabin = new RegionalRoute(client, tip, TOUR_SMITH.destination);
		assertTrue(bedabin.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == TOUR_FLETCH && !chain.contains(TOUR_SMITH)));
		var pack = TripSupplies.regionalPack(tip, TOUR_FLETCH, bedabin).entries;
		assertTrue(pack.stream().anyMatch(entry -> entry.getItemId() == ItemID.THPROTODARTTIP
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.stream().anyMatch(entry -> entry.getItemId() == ItemID.FEATHER && entry.getQuantity() == 10
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		assertFalse(pack.stream().anyMatch(entry -> entry.getItemId() == ItemID.BRONZE_BAR));
	}

	@Test
	void touristTrapUsesDifferentRecoveryRoutesInsideAndOutsideTheGate()
	{
		statuses.put(THE_TOURIST_TRAP, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId())).thenReturn(7);
		var emptyStores = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var outside = new RegionalRoute(client, emptyStores, TouristProgress.CAMP_GATE);
		assertTrue(outside.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == TOUR_RECOVER_GATE && chain.get(1) == TOUR_GATE));
		var inOffice = new RegionalRoute(client, emptyStores, new WorldPoint(3291, 3033, 1));
		assertEquals(TOUR_RECOVER_KEY, inOffice.interiorStop(inOffice.extend(empty(), Set.of()).chains));
		var jailed = new RegionalRoute(client, emptyStores, new WorldPoint(3284, 3034, 0));
		assertEquals(TOUR_CAST_OFF, jailed.interiorStop(jailed.extend(empty(), Set.of()).chains));
		var banked = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.METAL_KEY))), true);
		assertTrue(new RegionalRoute(client, banked, TouristProgress.CAMP_GATE).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == TOUR_GATE && !chain.contains(TOUR_RECOVER_GATE)));
	}

	@Test
	void touristTrapTracksAnasBarrelThroughTheMineAndSurfaceCarts()
	{
		statuses.put(THE_TOURIST_TRAP, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId())).thenReturn(19);
		when(client.getVarbitValue(VarbitID.TOURTRAP_QIP_ANA_STATE)).thenReturn(1);
		var mine = new RegionalRoute(client, null, TOUR_CART_BACK.destination);
		var plan = mine.extend(empty(), Set.of());
		assertEquals(TOUR_CART_BACK, mine.interiorStop(plan.chains));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == TOUR_CART_BACK && chain.get(1) == TOUR_FETCH_BARREL
			&& !chain.contains(TOUR_FIND_ANA)));
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId())).thenReturn(22);
		when(client.getVarbitValue(VarbitID.TOURTRAP_QIP_ANA_WINCHSIDE_BARREL)).thenReturn(1);
		var winch = new RegionalRoute(client, null, TOUR_FETCH_SURFACE.destination);
		assertEquals(TOUR_FETCH_SURFACE, winch.interiorStop(winch.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.TOURTRAP_QIP_FLATBACK_CART_ANA)).thenReturn(1);
		Widget response = mock(Widget.class);
		when(response.getText()).thenReturn("Now get in the cart or I'll go without you!");
		when(client.getWidget(InterfaceID.ChatLeft.TEXT)).thenReturn(response);
		var cart = new RegionalRoute(client, null, TOUR_ESCAPE.destination);
		assertEquals(TOUR_ESCAPE, cart.interiorStop(cart.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.TOURTRAP_ANA_VISIBLE_SHANTY_PASS)).thenReturn(1);
		assertTrue(new RegionalRoute(client, null, TOUR_FINISH.destination).extend(empty(), Set.of()).chains
			.contains(List.of(TOUR_FINISH)));
	}

	@Test
	void desertTravelChoosesAvailablePassesAndCarpetsWithoutSpendingUnobservedFunds()
	{
		var funded = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.COINS, 105, false),
			stack(ItemID.RING_OF_CHAROS_UNLOCKED)), List.of(), Optional.empty(), true);
		var access = DesertTravel.observe(client, funded, true);
		var alKharid = new WorldPoint(3304, 3131, 0);
		var rug = new WorldPoint(3310, 3108, 0);
		var pollnivneach = FEUD_BEER.destination;
		var pass = access.firstLeg(alKharid, pollnivneach, true);
		assertEquals(5, pass.coins);
		assertEquals(DesertTravel.PASS_SOUTH, pass.arrival);
		assertEquals(100, access.firstLeg(rug, pollnivneach, true).coins);
		assertNull(access.firstLeg(rug, pollnivneach, false));
		assertEquals(0, access.firstLeg(DesertTravel.PASS_SOUTH, alKharid, false).coins);
		when(client.getVarbitValue(VarbitID.DESERT_DIARY_HARD_COMPLETE)).thenReturn(1);
		var freeRide = DesertTravel.observe(client, null, true);
		assertEquals(0, freeRide.firstLeg(rug, pollnivneach, false).coins);
		assertNull(freeRide.firstLeg(alKharid, pollnivneach, false));
		when(client.getVarbitValue(VarbitID.DESERT_DIARY_ELITE_COMPLETE)).thenReturn(1);
		assertEquals(0, DesertTravel.observe(client, null, true).firstLeg(alKharid, pollnivneach, false).coins);
		var desertRing = FairyTravel.best(new WorldPoint(3108, 3149, 0), TOUR_SHABIM.destination,
			new FairyTravel.Access(true, true, false, true));
		assertTrue(desertRing.instruction.contains("Dial BIQ"));
	}

	@Test
	void whileGuthixSleepsForecastsTheLastThreePrerequisitesAndTheirQuestPoints()
	{
		statuses.put(WHILE_GUTHIX_SLEEPS, 1);
		statuses.put(FIGHT_ARENA, 1);
		statuses.put(THE_HAND_IN_THE_SAND, 1);
		statuses.put(TEMPLE_OF_THE_EYE, 0);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(176);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(80);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(80);
		when(client.getVarbitValue(VarbitID.TOTE)).thenReturn(125);
		var temple = new HouseRoute.Plan(List.of(List.of(TEMPLE_FINISH)), Map.of(), Map.of());
		var plan = new RegionalRoute(client, null, WGS_START.destination).extend(temple, Set.of());
		assertEquals(Set.of(FA_FINISH, SAND_FINISH, TEMPLE_FINISH), plan.requires.get(WGS_START));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == WGS_START && chain.contains(WGS_FINISH)));
		assertEquals(5, RegionalRoute.questPointsAt(WGS_FINISH));
		assertEquals(Map.of(Skill.THIEVING, 80000, Skill.FARMING, 75000, Skill.HERBLORE, 75000, Skill.HUNTER, 50000),
			RegionalRoute.rewards(WHILE_GUTHIX_SLEEPS));
	}

	@Test
	void whileGuthixSleepsRequiresObservedPointsAndUnboostedStartSkills()
	{
		statuses.put(WHILE_GUTHIX_SLEEPS, 1);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(179);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(80);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(80);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(71);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(71));
		var plan = new RegionalRoute(client, null, WGS_START.destination).extend(empty(), Set.of());
		assertTrue(plan.blocked.get(WGS_START).contains("180 quest points"));
		assertTrue(plan.blocked.get(WGS_START).contains("base Thieving 72"));
	}

	@Test
	void whileGuthixSleepsUsesEachQuestLiftAtMostOnce()
	{
		statuses.put(WHILE_GUTHIX_SLEEPS, 0);
		when(client.getVarbitValue(VarbitID.WGS)).thenReturn(30);
		var orb = new TripSupplies.Snapshot(List.of(stack(ItemID.WGS_COM_TELE_ORB)), List.of(), Optional.of(List.of()), true);
		var atCastle = new RegionalRoute(client, orb, GuthixProgress.FALADOR);
		assertTrue(atCastle.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == WGS_DRAYNOR_LIFT));
		when(client.getVarbitValue(VarbitID.WGS_DRAYNOR_TELEPORT_USED)).thenReturn(1);
		atCastle = new RegionalRoute(client, orb, GuthixProgress.FALADOR);
		assertTrue(atCastle.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WGS_SPY && !chain.contains(WGS_DRAYNOR_LIFT)));

		when(client.getVarbitValue(VarbitID.WGS)).thenReturn(35);
		var seed = new TripSupplies.Snapshot(List.of(stack(ItemID.SNAPDRAGON_SEED), stack(ItemID.HANDSAND_ROSE_LENS)),
			List.of(), Optional.of(List.of()), true);
		atCastle = new RegionalRoute(client, seed, GuthixProgress.FALADOR);
		assertTrue(atCastle.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == WGS_SARIM_LIFT));
		when(client.getVarbitValue(VarbitID.WGS_SARIM_TELEPORT_USED)).thenReturn(1);
		var port = new RegionalRoute(client, seed, GuthixProgress.SARIM);
		assertTrue(port.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WGS_BETTY && !chain.contains(WGS_SARIM_LIFT)));
		assertFalse(TripSupplies.regionalPack(seed, WGS_BETTY, port).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS || entry.getItemId() == ItemID.BULLSEYE_LANTERN_LENS));
	}

	@Test
	void whileGuthixSleepsPacksOnlyTheRemainingNpcContactCasts()
	{
		statuses.put(WHILE_GUTHIX_SLEEPS, 0);
		when(client.getVarbitValue(VarbitID.WGS)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.WGS_CYRISUS_RECRUIT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.WGS_TURAEL_RECRUIT)).thenReturn(1);
		var runes = new TripSupplies.Snapshot(List.of(stack(ItemID.ASTRALRUNE)), List.of(), Optional.of(List.of()), true);
		var standard = new RegionalRoute(client, runes, GuthixProgress.FALADOR);
		assertTrue(standard.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WGS_LUNAR && chain.get(1) == WGS_CONTACT));
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(2);
		var lunar = new RegionalRoute(client, runes, GuthixProgress.FALADOR);
		assertTrue(lunar.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == WGS_CONTACT));
		var pack = TripSupplies.regionalPack(runes, WGS_CONTACT, lunar);
		assertEquals(Map.of(ItemID.ASTRALRUNE, 1, ItemID.COSMICRUNE, 2, ItemID.AIRRUNE, 4),
			pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN)
				.collect(java.util.stream.Collectors.toMap(TripSupplies.Entry::getItemId, TripSupplies.Entry::getQuantity)));
		var altarPack = TripSupplies.regionalPack(runes, WGS_LUNAR, standard);
		assertEquals(pack.entries, altarPack.entries.stream()
			.filter(entry -> entry.getItemId() != ItemID.LUNAR_SEAL_OF_PASSAGE).collect(java.util.stream.Collectors.toList()));
		assertTrue(altarPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LUNAR_SEAL_OF_PASSAGE
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		when(client.getVarbitValue(VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE)).thenReturn(1);
		var elite = new RegionalRoute(client, runes, GuthixProgress.FALADOR);
		assertEquals(pack.entries, TripSupplies.regionalPack(runes, WGS_LUNAR, elite).entries);
	}

	@Test
	void whileGuthixSleepsGuildAccessCanUseProjectedAttackXp()
	{
		statuses.put(WHILE_GUTHIX_SLEEPS, 0);
		when(client.getVarbitValue(VarbitID.WGS)).thenReturn(440);
		when(client.getVarbitValue(VarbitID.WGS_GHOMMAL_RECRUIT)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.ATTACK)).thenReturn(65);
		when(client.getRealSkillLevel(Skill.STRENGTH)).thenReturn(64);
		when(client.getBoostedSkillLevel(Skill.STRENGTH)).thenReturn(70);
		when(client.getSkillExperience(Skill.ATTACK)).thenReturn(Experience.getXpForLevel(66) - 300);
		var model = new RegionalRoute(client, null, WGS_HARRALLAK.destination);
		assertTrue(model.extend(empty(), Set.of()).blocked.get(WGS_HARRALLAK).contains("base Attack and Strength of 130"));
		statuses.put(FIGHT_ARENA, 1);
		model = new RegionalRoute(client, null, WGS_HARRALLAK.destination);
		assertEquals(Set.of(FA_FINISH), model.extend(empty(), Set.of()).requires.get(WGS_HARRALLAK));
	}

	@Test
	void whileGuthixSleepsResumesSuroksOrbWithoutRepeatingTheFightOrChargeOrb()
	{
		statuses.put(WHILE_GUTHIX_SLEEPS, 0);
		when(client.getVarbitValue(VarbitID.WGS)).thenReturn(597);
		var robes = GuthixProgress.SQUALL_ROBES.stream().map(RegionalRouteTest::stack).collect(java.util.stream.Collectors.toList());
		var items = new TripSupplies.Snapshot(List.of(), robes, Optional.of(List.of(stack(ItemID.WGS_COM_TELE_ORB_2))), true);
		var outside = new RegionalRoute(client, items, GuthixProgress.FORTRESS_ENTRY);
		assertTrue(outside.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == WGS_FORTRESS
			&& chain.get(1) == WGS_SUROK_ORB && !chain.contains(WGS_CHARGE) && !chain.contains(WGS_SUROK)));
		var gear = TripSupplies.regionalPack(items, WGS_FORTRESS, outside);
		assertTrue(gear.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WGS_COM_TELE_ORB_2
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(gear.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.STAFFORB));
		var inside = new RegionalRoute(client, items, new WorldPoint(4145, 4850, 2));
		assertEquals(WGS_SUROK_ORB, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void whileGuthixSleepsResumesTempleWithTheObservedLanternState()
	{
		statuses.put(WHILE_GUTHIX_SLEEPS, 0);
		when(client.getVarbitValue(VarbitID.WGS)).thenReturn(800);
		var lantern = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.TOG_SAPPHIRE_LANTERN_UNLIT))), true);
		var atBank = new RegionalRoute(client, lantern, GuthixProgress.FALADOR);
		var plan = atBank.extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == WGS_LANTERN_LIGHT && chain.get(1) == WGS_ABYSS
			&& chain.get(2) == WGS_BALANCE && !chain.contains(WGS_LANTERN_SAPPHIRE)));
		assertTrue(TripSupplies.regionalPack(lantern, WGS_LANTERN_LIGHT, atBank).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.TOG_SAPPHIRE_LANTERN_UNLIT && entry.getAction() == TripSupplies.Action.WITHDRAW));
		var inside = new RegionalRoute(client, null, new WorldPoint(4139, 4383, 0));
		plan = inside.extend(empty(), Set.of());
		assertEquals(WGS_BALANCE, inside.interiorStop(plan.chains));
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == WGS_BALANCE && !chain.contains(WGS_ABYSS)));
	}

	@Test
	void whileGuthixSleepsLeavesTheTempleAfterTheDemons()
	{
		statuses.put(WHILE_GUTHIX_SLEEPS, 0);
		when(client.getVarbitValue(VarbitID.WGS)).thenReturn(890);
		var temple = new RegionalRoute(client, null, new WorldPoint(4133, 4381, 0));
		assertEquals(WGS_RETURN, temple.interiorStop(temple.extend(empty(), Set.of()).chains));
		assertTrue(temple.extend(empty(), Set.of()).chains.contains(List.of(WGS_RETURN, WGS_FINISH)));
		var falador = new RegionalRoute(client, null, GuthixProgress.FALADOR);
		assertTrue(falador.extend(empty(), Set.of()).chains.contains(List.of(WGS_FINISH)));
	}

	@Test
	void fightArenaReusesOwnedSuppliesAndSkipsTheOptionalGeneral()
	{
		statuses.put(FIGHT_ARENA, 1);
		var gear = new TripSupplies.Snapshot(List.of(stack(ItemID.KHALI_BREW)),
			List.of(stack(ItemID.KHAZARD_HELMET)), Optional.of(List.of(stack(ItemID.KHAZARD_PLATEMAIL))), true);
		var model = new RegionalRoute(client, gear, FA_START.destination);
		var quest = model.extend(empty(), Set.of()).chains.stream().filter(chain -> chain.contains(FA_START)).findFirst().orElseThrow();
		assertFalse(quest.contains(FA_ARMOUR));
		assertFalse(quest.contains(FA_BREW));
		assertTrue(quest.contains(FA_BRIBE));
		assertEquals(List.of(FA_BOUNCER, FA_EXIT, FA_FINISH), quest.subList(quest.size() - 3, quest.size()));
		assertEquals(2, RegionalRoute.questPointsAt(FA_FINISH));
		assertEquals(Map.of(Skill.ATTACK, 12175, Skill.THIEVING, 2175), RegionalRoute.rewards(FIGHT_ARENA));

		var emptyStores = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		assertTrue(TripSupplies.regionalPack(emptyStores, FA_BREW, model).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 5));
	}

	@Test
	void fightArenaResumesBouncerFromInsideAndDirectsReentryFromOutside()
	{
		statuses.put(FIGHT_ARENA, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_FIGHT_ARENA.getId())).thenReturn(10);
		var outside = new RegionalRoute(client, null, FightArenaProgress.ENTRANCE);
		assertTrue(outside.extend(empty(), Set.of()).chains.contains(List.of(FA_REENTER, FA_BOUNCER, FA_EXIT, FA_FINISH)));
		var inside = new RegionalRoute(client, null, FightArenaProgress.ARENA);
		assertEquals(FA_BOUNCER, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
		when(client.getVarpValue(QuestVarPlayer.QUEST_FIGHT_ARENA.getId())).thenReturn(11);
		inside = new RegionalRoute(client, null, FightArenaProgress.ARENA);
		assertEquals(FA_EXIT, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
		assertTrue(new RegionalRoute(client, null, FightArenaProgress.ENTRANCE)
			.extend(empty(), Set.of()).chains.contains(List.of(FA_FINISH)));
	}

	@Test
	void handInTheSandChecksBaseCraftingAndPlansTheOnceOnlyTeleport()
	{
		statuses.put(THE_HAND_IN_THE_SAND, 1);
		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(48);
		when(client.getBoostedSkillLevel(Skill.CRAFTING)).thenReturn(51);
		when(client.getSkillExperience(Skill.CRAFTING)).thenReturn(Experience.getXpForLevel(48));
		assertTrue(new RegionalRoute(client, null, SandProgress.BERT).extend(empty(), Set.of())
			.blocked.get(SAND_START).contains("base Crafting 49"));
		assertEquals(1, RegionalRoute.questPointsAt(SAND_FINISH));
		assertEquals(Map.of(Skill.CRAFTING, 9000, Skill.THIEVING, 1000), RegionalRoute.rewards(THE_HAND_IN_THE_SAND));

		when(client.getRealSkillLevel(Skill.CRAFTING)).thenReturn(49);
		statuses.put(THE_HAND_IN_THE_SAND, 0);
		when(client.getVarbitValue(VarbitID.HANDSAND_QUEST)).thenReturn(70);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.HANDSAND_SAND)), List.of(), Optional.of(List.of()), true);
		var before = new RegionalRoute(client, items, SandProgress.BELL);
		assertTrue(before.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == SAND_TELEPORT));
		assertTrue(TripSupplies.regionalPack(items, SAND_TELEPORT, before).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.VIAL_EMPTY && entry.getQuantity() == 2));
		when(client.getVarbitValue(VarbitID.HANDSAND_TELE)).thenReturn(1);
		var after = new RegionalRoute(client, items, SandProgress.BELL);
		assertTrue(after.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == SAND_BETTY && !chain.contains(SAND_TELEPORT)));
		assertTrue(TripSupplies.regionalPack(items, SAND_BETTY, after).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.VIAL_EMPTY && entry.getQuantity() == 1));
	}

	@Test
	void handInTheSandResumesPartialSerumAndRecoversOnlyMissingOrb()
	{
		statuses.put(THE_HAND_IN_THE_SAND, 0);
		when(client.getVarbitValue(VarbitID.HANDSAND_QUEST)).thenReturn(70);
		when(client.getVarbitValue(VarbitID.HANDSAND_COUNTER_MULTI)).thenReturn(1);
		var mixed = new TripSupplies.Snapshot(List.of(stack(ItemID.HANDSAND_ROSE_LENS), stack(ItemID.HANDSAND_SAND)),
			List.of(), Optional.of(List.of()), true);
		var atBetty = new RegionalRoute(client, mixed, SandProgress.BETTY);
		assertTrue(atBetty.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == SAND_LIGHT && !chain.contains(SAND_SET_VIAL) && !chain.contains(SAND_SAND_AGAIN)));
		assertFalse(TripSupplies.regionalPack(mixed, SAND_SET_VIAL, atBetty).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.VIAL_EMPTY));

		when(client.getVarbitValue(VarbitID.HANDSAND_QUEST)).thenReturn(90);
		var serum = new TripSupplies.Snapshot(List.of(stack(ItemID.HANDSAND_TRUTHSERUM)), List.of(), Optional.of(List.of()), true);
		assertTrue(new RegionalRoute(client, serum, SandProgress.SANDY).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == SAND_RECOVER_ORB && chain.get(1) == SAND_COFFEE));
		when(client.getVarbitValue(VarbitID.HANDSAND_QUEST)).thenReturn(100);
		var recorded = new TripSupplies.Snapshot(List.of(stack(ItemID.HANDSAND_ORB_RECORDING)),
			List.of(), Optional.of(List.of()), true);
		assertTrue(new RegionalRoute(client, recorded, SandProgress.SANDY).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == SAND_QUESTIONS && !chain.contains(SAND_RECOVER_SERUM)));
	}

	@Test
	void handInTheSandPacksOnlyMissingRunesAndResumesOnEntrana()
	{
		statuses.put(THE_HAND_IN_THE_SAND, 0);
		when(client.getVarbitValue(VarbitID.HANDSAND_QUEST)).thenReturn(130);
		var runes = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.EARTHRUNE, 3, false)),
			List.of(), Optional.of(List.of()), true);
		var yanille = new RegionalRoute(client, runes, SandProgress.BELL);
		assertTrue(TripSupplies.regionalPack(runes, SAND_RUNES, yanille).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.EARTHRUNE && entry.getQuantity() == 2
				&& entry.getAction() == TripSupplies.Action.OBTAIN));
		when(client.getVarbitValue(VarbitID.HANDSAND_QUEST)).thenReturn(140);
		assertTrue(new RegionalRoute(client, runes, SandProgress.SARIM).extend(empty(), Set.of()).chains
			.contains(List.of(SAND_ENTRANA, SAND_MAZION, SAND_RETURN, SAND_FINISH)));
		var island = new RegionalRoute(client, runes, SandProgress.MAZION);
		assertEquals(SAND_MAZION, island.interiorStop(island.extend(empty(), Set.of()).chains));

		when(client.getVarbitValue(VarbitID.HANDSAND_QUEST)).thenReturn(150);
		var head = new TripSupplies.Snapshot(List.of(stack(ItemID.HANDSAND_WIZHEAD)), List.of(), Optional.of(List.of()), true);
		island = new RegionalRoute(client, head, SandProgress.MAZION);
		assertEquals(SAND_RETURN, island.interiorStop(island.extend(empty(), Set.of()).chains));
		assertTrue(new RegionalRoute(client, head, SandProgress.SARIM).extend(empty(), Set.of()).chains.contains(List.of(SAND_FINISH)));
	}

	@Test
	void curseOfArravForecastsBothPrerequisitesAndChecksTheBaseSkillGates()
	{
		statuses.put(THE_CURSE_OF_ARRAV, 1);
		statuses.put(DEFENDER_OF_VARROCK, 1);
		statuses.put(TROLL_ROMANCE, 1);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(80);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(80);
		var route = new RegionalRoute(client, null, COA_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(DOV_FINISH, ROMANCE_FINISH), route.requires.get(COA_START));
		assertEquals(2, RegionalRoute.questPointsAt(COA_FINISH));
		assertEquals(Map.of(Skill.MINING, 40000, Skill.THIEVING, 40000, Skill.AGILITY, 40000),
			RegionalRoute.rewards(THE_CURSE_OF_ARRAV));
		statuses.put(DEFENDER_OF_VARROCK, 2);
		statuses.put(TROLL_ROMANCE, 2);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(60);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(63);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(Experience.getXpForLevel(60));
		assertTrue(new RegionalRoute(client, null, COA_START.destination).extend(empty(), Set.of())
			.blocked.get(COA_START).contains("base Agility 61"));
	}

	@Test
	void curseOfArravKeepsTheUnlockedLeverAndPreservesItsConsumedKey()
	{
		statuses.put(THE_CURSE_OF_ARRAV, 0);
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(8);
		when(client.getVarbitValue(VarbitID.COA_MASTABA_LEVER_1)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.COA_MASTABA_KEY_2)), List.of(), Optional.empty(), true);
		var tomb = new RegionalRoute(client, items, new WorldPoint(3880, 4585, 0));
		var replay = tomb.extend(empty(), Set.of());
		assertEquals(COA_SOUTH_LEVER, tomb.interiorStop(replay.chains));
		assertTrue(replay.chains.stream().anyMatch(chain -> chain.contains(COA_NORTH_LEVER) && !chain.contains(COA_NORTH_KEY)
			&& !chain.contains(COA_SOUTH_KEY)));
		assertFalse(TripSupplies.regionalPack(items, COA_NORTH_LEVER, tomb).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COA_MASTABA_KEY_1));
	}

	@Test
	void curseOfArravDoesNotRepackBerriesAlreadyInTheJar()
	{
		statuses.put(THE_CURSE_OF_ARRAV, 0);
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(16);
		when(client.getVarbitValue(VarbitID.COA_FLOOR_PUZZLE_DISABLED)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.COA_CANOPIC_JAR_OIL_BERRIES)), List.of(stack(ItemID.RING_OF_LIFE)),
			Optional.empty(), true);
		var route = new RegionalRoute(client, items, new WorldPoint(3854, 4722, 0));
		assertEquals(COA_RING, route.interiorStop(route.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(items, COA_RING, route);
		assertEquals(1, pack.leaveFree);
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.RING_OF_LIFE || entry.getItemId() == ItemID.DWELLBERRIES));
	}

	@Test
	void curseOfArravResumesRubbleAndRecoversPlansOnlyWhenMissing()
	{
		statuses.put(THE_CURSE_OF_ARRAV, 0);
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(26);
		var tunnels = new RegionalRoute(client, null, new WorldPoint(2811, 10267, 0));
		assertEquals(COA_RUBBLE_THREE, tunnels.interiorStop(tunnels.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(36);
		var missing = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		assertTrue(new RegionalRoute(client, missing, COA_PLANS.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == COA_RECOVER_PLANS));
		var held = new TripSupplies.Snapshot(List.of(stack(ItemID.COA_BASE_PLANS), stack(ItemID.COA_BASE_KEY)),
			List.of(), Optional.of(List.of()), true);
		assertTrue(new RegionalRoute(client, held, COA_PLANS.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == COA_PLANS));
	}

	@Test
	void curseOfArravKeepsObservedDecoderItemsWhileResumingInStorage()
	{
		statuses.put(THE_CURSE_OF_ARRAV, 0);
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(50);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.COA_CODE_KEY), stack(ItemID.COA_CANOPIC_JAR_COMPLETE)),
			List.of(), Optional.of(List.of(stack(ItemID.COA_DECODER_STRIPS))), true);
		var base = new RegionalRoute(client, items, new WorldPoint(3609, 4565, 0));
		assertEquals(COA_DECODER, base.interiorStop(base.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(items, COA_DECODER, base).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COA_DECODER_STRIPS && entry.getAction() == TripSupplies.Action.WITHDRAW));
	}

	@Test
	void curseOfArravDoesNotRequireGrappleGearForTheRematch()
	{
		statuses.put(THE_CURSE_OF_ARRAV, 0);
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(52);
		var kit = new TripSupplies.Snapshot(List.of(stack(ItemID.COA_CANOPIC_JAR_COMPLETE)), List.of(), Optional.empty(), true);
		var approaching = new RegionalRoute(client, kit, new WorldPoint(3616, 4582, 0));
		assertEquals(COA_GRAPPLE, approaching.interiorStop(approaching.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(kit, COA_GRAPPLE, approaching).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE));
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(54);
		var rematch = new RegionalRoute(client, kit, COA_FIGHT.destination);
		var pack = TripSupplies.regionalPack(kit, COA_FIGHT, rematch);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SLAYER_BOOTS));
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE
			|| entry.getItemId() == ItemID.XBOWS_CROSSBOW_BRONZE));
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(56);
		var victory = new RegionalRoute(client, kit, new WorldPoint(3638, 4582, 0));
		assertEquals(COA_VICTORY, victory.interiorStop(victory.extend(empty(), Set.of()).chains));
	}

	@Test
	void curseOfArravFlagsAnIronmanGrappleSourceBeforeEnteringTheBase()
	{
		statuses.put(THE_CURSE_OF_ARRAV, 0);
		when(client.getVarbitValue(VarbitID.COA)).thenReturn(42);
		when(client.getBoostedSkillLevel(Skill.FLETCHING)).thenReturn(50);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(34);
		var iron = new TripSupplies.Snapshot(List.of(stack(ItemID.COA_BASE_KEY), stack(ItemID.COA_CANOPIC_JAR_COMPLETE)),
			List.of(), Optional.of(List.of()), true);
		var blocked = new RegionalRoute(client, iron, COA_BASE.destination).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(COA_BASE).contains("mith grapple"));
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(35);
		assertTrue(new RegionalRoute(client, iron, COA_BASE.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == COA_BASE && chain.contains(COA_GRAPPLE)));
	}

	@Test
	void defenderOfVarrockRequiresTheEightDirectQuestsAndBaseSkills()
	{
		for (QuestHelperQuest quest : List.of(DEFENDER_OF_VARROCK, SHIELD_OF_ARRAV_PHOENIX_GANG, TEMPLE_OF_IKOV,
			BELOW_ICE_MOUNTAIN, FAMILY_CREST, GARDEN_OF_TRANQUILLITY, WHAT_LIES_BELOW, ROMEO__JULIET, DEMON_SLAYER))
			statuses.put(quest, 1);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(220);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(80);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(80);
		var ready = new RegionalRoute(client, null, DOV_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(ARRAV_FINISH, IKOV_FINISH, BIM_FINISH, FC_FINISH, GOT_FINISH, WLB_FINISH, ROMEO_FINISH, DEMON_BANISH),
			ready.requires.get(DOV_START));
		assertEquals(2, RegionalRoute.questPointsAt(DOV_FINISH));
		assertEquals(Map.of(Skill.HUNTER, 15000, Skill.SMITHING, 15000), RegionalRoute.rewards(DEFENDER_OF_VARROCK));
		statuses.replaceAll((quest, state) -> quest == DEFENDER_OF_VARROCK ? 1 : 2);
		when(client.getRealSkillLevel(Skill.HUNTER)).thenReturn(51);
		when(client.getBoostedSkillLevel(Skill.HUNTER)).thenReturn(55);
		when(client.getSkillExperience(Skill.HUNTER)).thenReturn(Experience.getXpForLevel(51));
		assertTrue(new RegionalRoute(client, null, DOV_START.destination).extend(empty(), Set.of())
			.blocked.get(DOV_START).contains("base Hunter 52"));
	}

	@Test
	void defenderOfVarrockResumesTheObservedTrailWithoutRepeatingSearches()
	{
		statuses.put(DEFENDER_OF_VARROCK, 0);
		when(client.getVarbitValue(VarbitID.DOV)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.DOV_HUNTING_TRAIL_1)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DOV_HUNTING_TRAIL_2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DOV_HUNTING_TRAIL_3)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DOV_HUNTING_TRAIL_4)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var lostFollower = new RegionalRoute(client, items, DOV_BUSH.destination);
		assertTrue(lostFollower.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == DOV_FOLLOWER));
		when(client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(net.runelite.api.gameval.NpcID.DOV_ELIAS_WHITE_FOLLOWER << 16);
		var resumed = new RegionalRoute(client, items, DOV_BUSH.destination).extend(empty(), Set.of());
		assertTrue(resumed.chains.stream().anyMatch(chain -> chain.get(0) == DOV_BUSH && !chain.contains(DOV_KEY)));
	}

	@Test
	void defenderOfVarrockAccountsForPartialMistAndReentryAtBothGates()
	{
		statuses.put(DEFENDER_OF_VARROCK, 0);
		when(client.getVarbitValue(VarbitID.DOV)).thenReturn(18);
		var base = new WorldPoint(3538, 4572, 0);
		var oneEach = new TripSupplies.Snapshot(List.of(stack(ItemID.DOV_MIST_BOTTLE_FULL), stack(ItemID.DOV_MIST_BOTTLE_EMPTY)),
			List.of(), Optional.empty(), true);
		var collecting = new RegionalRoute(client, oneEach, base);
		assertEquals(DOV_BOTTLES_ONE, collecting.interiorStop(collecting.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(oneEach, DOV_BOTTLES_ONE, collecting).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.DOV_MIST_BOTTLE_EMPTY
				&& entry.getQuantity() == 1 && entry.getAction() == TripSupplies.Action.OBTAIN));
		var full = new TripSupplies.Snapshot(List.of(stack(ItemID.DOV_MIST_BOTTLE_FULL), stack(ItemID.DOV_MIST_BOTTLE_FULL),
			stack(ItemID.DOV_MIST_BOTTLE_FULL)), List.of(), Optional.empty(), true);
		var firstGate = new RegionalRoute(client, full, base);
		assertEquals(DOV_GATE_ONE, firstGate.interiorStop(firstGate.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.DOV)).thenReturn(24);
		var stageTwo = new RegionalRoute(client, full, base);
		assertEquals(DOV_GATE_TWO, stageTwo.interiorStop(stageTwo.extend(empty(), Set.of()).chains));
		assertTrue(new RegionalRoute(client, oneEach, DOV_ENTER.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == DOV_ENTER && chain.contains(DOV_BOTTLES_TWO) && !chain.contains(DOV_GATE_ONE)));
	}

	@Test
	void defenderOfVarrockRequiresMiningOnlyForAnUnobtainedDeposit()
	{
		statuses.put(DEFENDER_OF_VARROCK, 0);
		when(client.getVarbitValue(VarbitID.DOV)).thenReturn(34);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(13);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(13);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(Experience.getXpForLevel(13));
		var forge = new WorldPoint(2957, 5811, 0);
		var blocked = new RegionalRoute(client, null, forge).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(DOV_MINE).contains("Mining 14"));
		var bank = new TripSupplies.Snapshot(List.of(stack(ItemID.CAMDOZAAL_GOLEM_CORE_CHAOS)), List.of(),
			Optional.of(List.of(stack(ItemID.CAMDOZAAL_BARRONITE_DEPOSIT))), true);
		var ready = new RegionalRoute(client, bank, forge);
		assertEquals(DOV_IMBUE, ready.interiorStop(ready.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(bank, DOV_IMBUE, ready).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.CAMDOZAAL_BARRONITE_DEPOSIT && entry.getAction() == TripSupplies.Action.WITHDRAW));
		when(client.getVarbitValue(VarbitID.CUTSCENE_STATUS)).thenReturn(1);
		var dream = new RegionalRoute(client, null, forge);
		assertEquals(DOV_DREAM, dream.interiorStop(dream.extend(empty(), Set.of()).chains));
	}

	@Test
	void defenderOfVarrockResumesTheInvasionAndStopsInterviewsOnceTheFamilyIsKnown()
	{
		statuses.put(DEFENDER_OF_VARROCK, 0);
		when(client.getVarbitValue(VarbitID.DOV)).thenReturn(46);
		when(client.getVarbitValue(VarbitID.DOV_SHIELD_ROALD)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DOV_SHIELD_AEONISIG)).thenReturn(1);
		var invasion = new WorldPoint(3926, 4945, 0);
		var held = new TripSupplies.Snapshot(List.of(stack(ItemID.DOV_SHIELD_OF_ARRAV)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, held, invasion);
		assertEquals(DOV_PRYSIN, route.interiorStop(route.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.DOV)).thenReturn(48);
		var found = new RegionalRoute(client, held, invasion);
		assertEquals(DOV_DIM, found.interiorStop(found.extend(empty(), Set.of()).chains));
		var missing = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), true);
		var recover = new RegionalRoute(client, missing, invasion);
		assertEquals(DOV_SHIELD, recover.interiorStop(recover.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.DOV)).thenReturn(52);
		assertTrue(new RegionalRoute(client, missing, DOV_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(DOV_FINISH)));
	}

	@Test
	void defenderOfVarrockMuseumReportHonoursObservedCompletionAndClaim()
	{
		statuses.put(BONE_VOYAGE, 1);
		when(client.getVarbitValue(VarbitID.VM_KUDOS)).thenReturn(95);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var eligible = new RegionalRoute(client, items, BV_KUDOS_HISTORY.destination);
		assertTrue(eligible.museum.readyReports.stream().anyMatch(report -> report.finish == DOV_FINISH));
		assertTrue(TripSupplies.regionalPack(items, BV_KUDOS_HISTORY, eligible).instructions.stream()
			.anyMatch(instruction -> instruction.contains("5,000 XP") && instruction.contains("base level 30")));
		when(client.getVarbitValue(VarbitID.VM_DOV)).thenReturn(1);
		assertFalse(new RegionalRoute(client, items, BV_KUDOS_HISTORY.destination).museum.readyReports.stream()
			.anyMatch(report -> report.finish == DOV_FINISH));
	}

	@Test
	void whatLiesBelowRequiresRuneMysteriesAndBaseRunecraft()
	{
		statuses.put(WHAT_LIES_BELOW, 1);
		statuses.put(RUNE_MYSTERIES, 1);
		var base = new HouseRoute.Plan(List.of(List.of(RETURN_NOTES)), Map.of(), Map.of());
		var planned = new RegionalRoute(client, null, WLB_START.destination).extend(base, Set.of());
		assertEquals(Set.of(RETURN_NOTES), planned.requires.get(WLB_START));
		assertEquals(Map.of(Skill.RUNECRAFT, 8000, Skill.DEFENCE, 2000), RegionalRoute.rewards(WHAT_LIES_BELOW));
		assertEquals(1, RegionalRoute.questPointsAt(WLB_FINISH));
		when(client.getRealSkillLevel(Skill.RUNECRAFT)).thenReturn(34);
		when(client.getBoostedSkillLevel(Skill.RUNECRAFT)).thenReturn(38);
		when(client.getSkillExperience(Skill.RUNECRAFT)).thenReturn(Experience.getXpForLevel(34));
		assertTrue(new RegionalRoute(client, null, WLB_START.destination).extend(base, Set.of())
			.blocked.get(WLB_START).contains("base Runecraft 35"));
	}

	@Test
	void whatLiesBelowCreditsFiledAndLoosePapersSeparately()
	{
		statuses.put(WHAT_LIES_BELOW, 0);
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.SUROK_FOLDERCHECK)).thenReturn(3);
		var partial = new TripSupplies.Snapshot(List.of(stack(ItemID.SUROK_RAT_HALFFOLDER), stack(ItemID.SUROK_PAPER)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, partial, WLB_OUTLAWS.destination);
		assertEquals(1, route.whatLies.papersNeeded);
		assertTrue(route.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == WLB_OUTLAWS));
		var loose = new TripSupplies.Snapshot(List.of(stack(ItemID.SUROK_RAT_HALFFOLDER), stack(ItemID.SUROK_PAPER),
			stack(ItemID.SUROK_PAPER)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, loose, WLB_OUTLAWS.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WLB_FILE && !chain.contains(WLB_OUTLAWS)));
		var full = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.SUROK_RAT_FULLFOLDER))), false);
		assertTrue(new RegionalRoute(client, full, WLB_DOCUMENTS.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WLB_DOCUMENTS));
	}

	@Test
	void whatLiesBelowRecoversConfirmedMissingQuestItems()
	{
		statuses.put(WHAT_LIES_BELOW, 0);
		var emptyBank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of()), false);
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(10);
		assertTrue(new RegionalRoute(client, emptyBank, WLB_START.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WLB_FOLDER));
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(50);
		assertTrue(new RegionalRoute(client, emptyBank, WLB_SUROK.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WLB_WAND));
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(110);
		assertTrue(new RegionalRoute(client, emptyBank, WLB_ZAFF.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WLB_REPLACE_RING));
	}

	@Test
	void whatLiesBelowChoosesAnAvailableChaosAltarApproach()
	{
		statuses.put(WHAT_LIES_BELOW, 0);
		statuses.put(TEMPLE_OF_THE_EYE, 1);
		statuses.put(ENTER_THE_ABYSS, 1);
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(50);
		var wand = new TripSupplies.Snapshot(List.of(stack(ItemID.SUROK_METALWAND)), List.of(), Optional.empty(), false);
		assertEquals(WLB_RUINS, new RegionalRoute(client, wand, WLB_SUROK.destination).whatLies.access);
		statuses.put(ENTER_THE_ABYSS, 2);
		assertEquals(WLB_ABYSS, new RegionalRoute(client, wand, WLB_SUROK.destination).whatLies.access);
		statuses.put(TEMPLE_OF_THE_EYE, 2);
		assertEquals(WLB_RIFT, new RegionalRoute(client, wand, WLB_SUROK.destination).whatLies.access);
		var chaos = new TripSupplies.Snapshot(wand.inventory, List.of(stack(ItemID.TIARA_CHAOS)), Optional.empty(), true);
		assertEquals(WLB_TUNNEL, new RegionalRoute(client, chaos, WLB_SUROK.destination).whatLies.access);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(41);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(44);
		assertEquals(WLB_RIFT, new RegionalRoute(client, chaos, WLB_SUROK.destination).whatLies.access);
		when(client.getVarbitValue(VarbitID.SUROK_TUNNELCHECK)).thenReturn(1);
		assertEquals(WLB_TUNNEL, new RegionalRoute(client, chaos, WLB_SUROK.destination).whatLies.access);
	}

	@Test
	void whatLiesBelowResumesAtTheAltarAndOnlyPacksMissingRunes()
	{
		statuses.put(WHAT_LIES_BELOW, 0);
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(50);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.SUROK_METALWAND),
			new TripSupplies.Stack(ItemID.CHAOSRUNE, 11, false)), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, WhatLiesProgress.ALTAR);
		assertEquals(WLB_INFUSE, route.interiorStop(route.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(items, WLB_INFUSE, route);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.CHAOSRUNE
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 4 && entry.getDetail().isEmpty()));
		assertFalse(pack.entries.stream().anyMatch(entry -> ItemCollections.CHAOS_ALTAR.getItems().contains(entry.getItemId())));
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(55);
		assertTrue(new RegionalRoute(client, null, WLB_HAND_WAND.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == WLB_HAND_WAND && !chain.contains(WLB_INFUSE)));
	}

	@Test
	void whatLiesBelowKeepsTheFightActiveAndSkipsItAfterZaffIntervenes()
	{
		statuses.put(WHAT_LIES_BELOW, 0);
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(115);
		when(client.getVarbitValue(VarbitID.MINIMAP_STATE)).thenReturn(2);
		var items = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.SUROK_RING)), Optional.empty(), false);
		var fight = new RegionalRoute(client, items, WLB_ROALD.destination);
		assertEquals(WLB_ROALD, fight.interiorStop(fight.extend(empty(), Set.of()).chains));
		assertFalse(TripSupplies.regionalPack(items, WLB_ROALD, fight).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.SUROK_RING));
		when(client.getVarbitValue(VarbitID.SUROK_QUEST)).thenReturn(140);
		assertTrue(new RegionalRoute(client, items, WLB_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(WLB_FINISH)));
	}

	@Test
	void belowIceMountainChecksQuestPointsInFreeToPlayAndProjectsTheMiningReward()
	{
		statuses.put(BELOW_ICE_MOUNTAIN, 1);
		when(client.getVarpValue(VarPlayerID.QP)).thenReturn(15);
		var blocked = new RegionalRoute(client, null, BIM_START.destination, false).extend(empty(), Set.of());
		assertTrue(blocked.blocked.get(BIM_START).contains("16 quest points"));
		statuses.put(DORICS_QUEST, 0);
		var projected = new RegionalRoute(client, null, BIM_START.destination, false).extend(empty(), Set.of());
		assertEquals(Set.of(DORIC_DELIVER), projected.requires.get(BIM_START));
		assertEquals(Set.of(BIM_START), projected.requires.get(BIM_BURNTOF));
		assertEquals(Set.of(BIM_FLEX, BIM_MARLEY_CONFIRM, BIM_RPS), projected.requires.get(BIM_ENTER));
		assertEquals(1, RegionalRoute.questPointsAt(BIM_FINISH));
		assertEquals(Map.of(Skill.MINING, 1200), RegionalRoute.rewards(BELOW_ICE_MOUNTAIN));
	}

	@Test
	void belowIceMountainWeavesUnfinishedRecruitsAndHonoursPartialHandIns()
	{
		statuses.put(BELOW_ICE_MOUNTAIN, 0);
		when(client.getVarbitValue(VarbitID.BIM)).thenReturn(15);
		when(client.getVarbitValue(VarbitID.BIM_CHECKAL)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.BIM_MARLEY)).thenReturn(35);
		when(client.getVarbitValue(VarbitID.BIM_BURNTOF)).thenReturn(10);
		var model = new RegionalRoute(client, null, BIM_BURNTOF.destination);
		var replay = model.extend(empty(), Set.of());
		assertTrue(replay.chains.contains(List.of(BIM_MARLEY_CONFIRM)));
		assertTrue(replay.chains.contains(List.of(BIM_RPS)));
		assertTrue(replay.chains.stream().noneMatch(chain -> chain.contains(BIM_FLEX) || chain.contains(BIM_FEED) || chain.contains(BIM_BEER)));
		assertEquals(Set.of(BIM_MARLEY_CONFIRM, BIM_RPS), replay.requires.get(BIM_ENTER));
		var route = CheckpointPlanner.plan(replay.chains, BIM_BURNTOF.destination, null, 0, 0, false,
			false, null, null, null, null, null, null, model, replay.requires);
		assertEquals(BIM_RPS, route.stops.get(0));
		assertTrue(model.extend(empty(), Set.of(BIM_MARLEY_CONFIRM)).blocked.containsKey(BIM_FINISH));
	}

	@Test
	void belowIceMountainReusesASandwichAndAcceptedDrinks()
	{
		statuses.put(BELOW_ICE_MOUNTAIN, 0);
		when(client.getVarbitValue(VarbitID.BIM)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.BIM_MARLEY)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.BIM_BURNTOF)).thenReturn(5);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.BIM_STEAK_SANDWICH), stack(ItemID.DWARVEN_STOUT)),
			List.of(), Optional.empty(), true);
		var model = new RegionalRoute(client, items, BIM_FEED.destination);
		assertTrue(model.extend(empty(), Set.of()).chains.contains(List.of(BIM_FEED, BIM_MARLEY_CONFIRM)));
		assertFalse(TripSupplies.regionalPack(items, BIM_BEER, model).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS));
		var empty = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var unprepared = new RegionalRoute(client, empty, BIM_BEER.destination);
		assertTrue(TripSupplies.regionalPack(empty, BIM_BEER, unprepared).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 3));
		assertTrue(TripSupplies.regionalPack(empty, BIM_MAKE, unprepared).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COOKED_MEAT && entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void belowIceMountainUsesCurrentMiningAndPreservesTheCombatAlternative()
	{
		statuses.put(BELOW_ICE_MOUNTAIN, 0);
		when(client.getVarbitValue(VarbitID.BIM)).thenReturn(25);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(9);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(10);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var boosted = new RegionalRoute(client, items, BIM_ENTER.destination);
		assertTrue(TripSupplies.regionalPack(items, BIM_ENTER, boosted).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.BRONZE_PICKAXE));
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(9);
		var combat = new RegionalRoute(client, items, BIM_ENTER.destination);
		var pack = TripSupplies.regionalPack(items, BIM_ENTER, combat);
		assertTrue(pack.entries.isEmpty());
		assertTrue(pack.instructions.get(0).contains("combat gear"));
	}

	@Test
	void belowIceMountainReentersAfterLeavingAndStaysForTheCutscene()
	{
		statuses.put(BELOW_ICE_MOUNTAIN, 0);
		when(client.getVarbitValue(VarbitID.BIM)).thenReturn(35);
		var outside = new RegionalRoute(client, null, BIM_REENTER.destination);
		assertTrue(outside.extend(empty(), Set.of()).chains.contains(List.of(BIM_REENTER, BIM_GUARDIAN, BIM_FINISH)));
		when(client.getVarbitValue(VarbitID.BIM)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.CUTSCENE_STATUS)).thenReturn(1);
		var inside = new RegionalRoute(client, null, BIM_FINISH.destination);
		assertEquals(BIM_FINISH, inside.interiorStop(inside.extend(empty(), Set.of()).chains));
	}

	@Test
	void pandemoniumIsAvailableBeforeSailingAndForecastsTheUnlock()
	{
		statuses.put(PANDEMONIUM, 1);
		when(client.getRealSkillLevel(Skill.SAILING)).thenReturn(1);
		when(client.getSkillExperience(Skill.SAILING)).thenReturn(0);
		var result = new RegionalRoute(client, null, PAND_START.destination).extend(empty(), Set.of());
		var sailing = result.chains.stream().filter(chain -> chain.get(0) == PAND_START).findFirst().orElseThrow();
		assertEquals(PAND_FINISH, sailing.get(sailing.size() - 1));
		assertTrue(sailing.indexOf(PAND_DELIVER) < sailing.indexOf(PAND_FINISH));
		assertFalse(result.blocked.containsKey(PAND_START));
		assertEquals(Map.of(Skill.SAILING, 300), RegionalRoute.rewards(PANDEMONIUM));
		assertEquals(1, RegionalRoute.questPointsAt(PAND_FINISH));
	}

	@Test
	void pandemoniumResumesTheWreckOrSalvagingCutscene()
	{
		statuses.put(PANDEMONIUM, 0);
		when(client.getVarbitValue(VarbitID.SAILING_INTRO)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_HELM_STATUS)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_BOAT_MOVE_MODE)).thenReturn(1);
		var approach = new RegionalRoute(client, null, PandemoniumProgress.WRECK);
		assertEquals(PAND_WRECK, approach.interiorStop(approach.extend(empty(), Set.of()).chains));
		assertNull(approach.pandemoniumRecovery(PAND_STEVE));
		when(client.getVarbitValue(VarbitID.SAILING_INTRO_REACHED_WRECK)).thenReturn(1);
		var wreck = new RegionalRoute(client, null, PandemoniumProgress.WRECK);
		assertEquals(PAND_WRECK_BRIEF, wreck.interiorStop(wreck.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.SAILING_INTRO)).thenReturn(14);
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(0);
		when(client.getVarbitValue(VarbitID.CUTSCENE_STATUS)).thenReturn(1);
		var cutscene = new RegionalRoute(client, null, PandemoniumProgress.WRECK);
		assertEquals(PAND_SALVAGE, cutscene.interiorStop(cutscene.extend(empty(), Set.of()).chains));
	}

	@Test
	void pandemoniumRecoversTheCupAndBudgetsOnlyTheNecessaryFare()
	{
		statuses.put(PANDEMONIUM, 0);
		when(client.getVarbitValue(VarbitID.SAILING_INTRO)).thenReturn(26);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var mainland = new RegionalRoute(client, items, PAND_START.destination);
		assertTrue(mainland.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == PAND_REPLACE_CUP));
		assertEquals(30, mainland.pandemoniumRecovery(PAND_REPLACE_CUP).coins);
		assertTrue(TripSupplies.regionalPack(items, PAND_REPLACE_CUP, mainland).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 30));
		var charmed = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.RING_OF_CHAROS_UNLOCKED)), Optional.empty(), true);
		assertEquals(0, new RegionalRoute(client, charmed, PAND_START.destination).pandemoniumRecovery(PAND_REPLACE_CUP).coins);
		var heldCup = new TripSupplies.Snapshot(List.of(stack(ItemID.SAILING_INTRO_CUP)), List.of(), Optional.empty(), true);
		var island = new RegionalRoute(client, heldCup, PandemoniumProgress.PUB);
		assertEquals(PAND_RAFT, island.interiorStop(island.extend(empty(), Set.of()).chains));
		assertNull(island.pandemoniumRecovery(PAND_RAFT));
	}

	@Test
	void pandemoniumPacksOnlyMissingShipyardToolsAndResumesAfterConstruction()
	{
		statuses.put(PANDEMONIUM, 0);
		when(client.getVarbitValue(VarbitID.SAILING_INTRO)).thenReturn(28);
		when(client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_SHIPYARD_MODE)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.HAMMER)), List.of(), Optional.empty(), true);
		var yard = new RegionalRoute(client, items, new WorldPoint(3900, 6400, 1));
		assertEquals(PAND_BUILD, yard.interiorStop(yard.extend(empty(), Set.of()).chains));
		var tools = TripSupplies.regionalPack(items, PAND_BUILD, yard);
		assertEquals(1, tools.leaveFree);
		assertTrue(tools.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.POH_SAW
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		when(client.getVarbitValue(VarbitID.SAILING_INTRO)).thenReturn(30);
		var built = new RegionalRoute(client, items, new WorldPoint(3900, 6400, 1));
		assertEquals(PAND_LOG, built.interiorStop(built.extend(empty(), Set.of()).chains));
	}

	@Test
	void pandemoniumSeparatesDockingLoadingUnloadingAndDelivery()
	{
		statuses.put(PANDEMONIUM, 0);
		when(client.getVarbitValue(VarbitID.SAILING_INTRO)).thenReturn(36);
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
		assertEquals(PAND_SHORE_SARIM, new RegionalRoute(client, null, PandemoniumProgress.SARIM_DOCK).pandemonium.next(null));
		when(client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(0);
		assertEquals(PAND_COLLECT, new RegionalRoute(client, null, PandemoniumProgress.SARIM_LEDGER).pandemonium.next(null));
		when(client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_CARGO_TAKEN)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO)).thenReturn(1);
		assertEquals(PAND_LOAD, new RegionalRoute(client, null, PandemoniumProgress.SARIM_DOCK).pandemonium.next(null));
		when(client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO)).thenReturn(0);
		assertEquals(PAND_SAIL_HOME, new RegionalRoute(client, null, PandemoniumProgress.SARIM_DOCK).pandemonium.next(null));
		assertEquals(PAND_UNLOAD, new RegionalRoute(client, null, PandemoniumProgress.ISLAND_LEDGER).pandemonium.next(null));
		when(client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO)).thenReturn(1);
		assertEquals(PAND_DELIVER, new RegionalRoute(client, null, PandemoniumProgress.ISLAND_LEDGER).pandemonium.next(null));
		when(client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_CARGO_DELIVERED)).thenReturn(1);
		assertEquals(PAND_REPORT, new RegionalRoute(client, null, PandemoniumProgress.ISLAND_LEDGER).pandemonium.next(null));
	}

	@Test
	void landOfTheGoblinsForecastsBothPrerequisitesAndRequiresBaseLevels()
	{
		statuses.put(LAND_OF_THE_GOBLINS, 1);
		statuses.put(ANOTHER_SLICE_OF_HAM, 1);
		statuses.put(FISHING_CONTEST, 1);
		var forecast = new RegionalRoute(client, null, LOTG_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(SLICE_FINISH, FISHCON_FINISH), forecast.requires.get(LOTG_START));
		assertTrue(forecast.chains.stream().anyMatch(chain -> chain.get(0) == LOTG_START
			&& chain.indexOf(LOTG_BLEACH) < chain.indexOf(LOTG_WHITE) && chain.contains(LOTG_FINISH)));
		assertEquals(2, RegionalRoute.questPointsAt(LOTG_FINISH));
		assertEquals(Map.of(Skill.AGILITY, 8000, Skill.FISHING, 8000, Skill.THIEVING, 8000, Skill.HERBLORE, 8000),
			RegionalRoute.rewards(LAND_OF_THE_GOBLINS));
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(44);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(48);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(44));
		assertTrue(new RegionalRoute(client, null, LOTG_START.destination).extend(empty(), Set.of())
			.blocked.get(LOTG_START).contains("base Thieving 45"));
	}

	@Test
	void landOfTheGoblinsRestoresAnEmptyPotionAndHonoursAnOpenTransformation()
	{
		statuses.put(LAND_OF_THE_GOBLINS, 0);
		when(client.getVarbitValue(VarbitID.LOTG)).thenReturn(28);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var cave = new WorldPoint(2580, 9851, 0);
		var route = new RegionalRoute(client, items, cave);
		assertTrue(route.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == LOTG_POTION));
		assertTrue(TripSupplies.regionalPack(items, LOTG_POTION, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.TOADFLAXVIAL && entry.getAction() == TripSupplies.Action.OBTAIN));
		var widget = mock(Widget.class);
		when(client.getWidget(InterfaceID.LotgMakeover.CONFIRM)).thenReturn(widget);
		var choosing = new RegionalRoute(client, items, cave);
		assertEquals(LOTG_BIGHEAD, choosing.interiorStop(choosing.extend(empty(), Set.of()).chains));
	}

	@Test
	void landOfTheGoblinsResumesWhitefishAndBleachingSeparately()
	{
		statuses.put(LAND_OF_THE_GOBLINS, 0);
		when(client.getVarbitValue(VarbitID.LOTG)).thenReturn(34);
		var mail = new TripSupplies.Snapshot(List.of(stack(ItemID.LOTG_KEY_BLACK),
			stack(ItemID.GOBLIN_ARMOUR_BLACK)), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, mail, LOTG_AGGIE.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == LOTG_AGGIE));
		when(client.getVarbitValue(VarbitID.LOTG_KNOW_ABOUT_FISH)).thenReturn(1);
		var fishing = new RegionalRoute(client, mail, LOTG_WHITEFISH.destination);
		assertTrue(fishing.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == LOTG_WHITEFISH));
		assertTrue(TripSupplies.regionalPack(mail, LOTG_WHITEFISH, fishing).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.MORT_SLIMEY_EEL && entry.getAction() == TripSupplies.Action.OBTAIN
				&& entry.getDetail().isEmpty()));
		var caught = new TripSupplies.Snapshot(List.of(stack(ItemID.LOTG_KEY_BLACK),
			stack(ItemID.GOBLIN_ARMOUR_BLACK), stack(ItemID.LOTG_WHITEFISH)), List.of(), Optional.empty(), false);
		var bleaching = new RegionalRoute(client, caught, LOTG_BLEACH.destination);
		assertTrue(bleaching.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == LOTG_BLEACH));
		assertTrue(TripSupplies.regionalPack(caught, LOTG_BLEACH, bleaching).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 5));
	}

	@Test
	void landOfTheGoblinsKeepsTribalKeysAndUsesAlreadyDyedMail()
	{
		statuses.put(LAND_OF_THE_GOBLINS, 0);
		when(client.getVarbitValue(VarbitID.LOTG)).thenReturn(34);
		when(client.getVarbitValue(VarbitID.LOTG_KNOW_ABOUT_FISH)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.LOTG_PLAYER_IS_A_GOBLIN)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.LOTG_KEY_BLACK), stack(ItemID.LOTG_KEY_PURPLE),
			stack(ItemID.GOBLIN_ARMOUR_WHITE)), List.of(stack(ItemID.GOBLIN_ARMOUR_ORANGE)), Optional.empty(), true);
		var temple = new WorldPoint(3747, 4322, 0);
		var route = new RegionalRoute(client, items, temple);
		var forecast = route.extend(empty(), Set.of());
		assertEquals(LOTG_ORANGE, route.interiorStop(forecast.chains));
		assertTrue(forecast.chains.stream().noneMatch(chain -> chain.contains(LOTG_PURPLE) || chain.contains(LOTG_WHITEFISH)));
		var pack = TripSupplies.regionalPack(items, LOTG_ORANGE, route);
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ORANGEDYE
			|| entry.getItemId() == ItemID.PURPLEDYE || GoblinTempleProgress.POTIONS.contains(entry.getItemId())));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BLUEDYE
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
	}

	@Test
	void landOfTheGoblinsResumesTheCurrentPriestOrFinalScene()
	{
		statuses.put(LAND_OF_THE_GOBLINS, 0);
		when(client.getVarbitValue(VarbitID.LOTG)).thenReturn(44);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var crypt = new RegionalRoute(client, items, new WorldPoint(3742, 4389, 0));
		assertEquals(LOTG_REDEYES, crypt.interiorStop(crypt.extend(empty(), Set.of()).chains));
		var outside = new RegionalRoute(client, items, LOTG_TEMPLE.destination);
		assertTrue(outside.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == LOTG_POTION));
		when(client.getVarbitValue(VarbitID.LOTG)).thenReturn(52);
		var yubiusk = new RegionalRoute(client, items, new WorldPoint(3537, 4389, 0));
		assertEquals(LOTG_FINISH, yubiusk.interiorStop(yubiusk.extend(empty(), Set.of()).chains));
	}

	@Test
	void anotherSliceRequiresItsThreeQuestsAndBaseCombatLevels()
	{
		statuses.put(ANOTHER_SLICE_OF_HAM, 1);
		statuses.put(DEATH_TO_THE_DORGESHUUN, 1);
		statuses.put(THE_DIG_SITE, 1);
		statuses.put(THE_GIANT_DWARF, 1);
		var forecast = new RegionalRoute(client, null, SLICE_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(DORG_FINISH, DG_FINISH, GIANT_FINISH), forecast.requires.get(SLICE_START));
		assertTrue(forecast.chains.stream().anyMatch(chain -> chain.get(0) == SLICE_START && chain.contains(SLICE_FINISH)));
		assertEquals(Map.of(Skill.MINING, 3000, Skill.PRAYER, 3000), RegionalRoute.rewards(ANOTHER_SLICE_OF_HAM));
		assertEquals(1, RegionalRoute.questPointsAt(SLICE_FINISH));

		when(client.getRealSkillLevel(Skill.PRAYER)).thenReturn(24);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(27);
		when(client.getSkillExperience(Skill.PRAYER)).thenReturn(Experience.getXpForLevel(24));
		assertTrue(new RegionalRoute(client, null, SLICE_START.destination).extend(empty(), Set.of())
			.blocked.get(SLICE_START).contains("base Prayer 25"));
	}

	@Test
	void anotherSliceCombinesPartialArtefactProgressAndWithdrawsOnlyOutstandingFinds()
	{
		statuses.put(ANOTHER_SLICE_OF_HAM, 0);
		when(client.getVarbitValue(VarbitID.SLICE_QUEST)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SLICE_ARTIFACT_1)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SLICE_ARTIFACT_2)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SLICE_ARTIFACT_4)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.SLICE_ARTIFACT_5)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SLICE_ARTIFACT_6)).thenReturn(2);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.TROWEL, 1, false),
			new TripSupplies.Stack(ItemID.SPECIMEN_BRUSH, 1, false), new TripSupplies.Stack(ItemID.SLICE_ARTIFACT_2_CLEAN, 1, false)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.SLICE_ARTIFACT_4_DIRTY, 1, false))), true);
		var station = new WorldPoint(2512, 5564, 0);
		var digging = new RegionalRoute(client, items, station);
		assertEquals(SLICE_DIG, digging.interiorStop(digging.extend(empty(), Set.of()).chains));
		assertEquals(1, digging.slice.missing.size());
		var pack = TripSupplies.regionalPack(items, SLICE_DIG, digging);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SLICE_ARTIFACT_4_DIRTY
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SLICE_ARTIFACT_1_DIRTY
			|| entry.getItemId() == ItemID.SLICE_ARTIFACT_1_CLEAN));

		when(client.getVarbitValue(VarbitID.SLICE_ARTIFACT_2)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SLICE_ARTIFACT_3)).thenReturn(2);
		var cleaning = new RegionalRoute(client, items, station);
		assertEquals(SLICE_CLEAN, cleaning.interiorStop(cleaning.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(items, SLICE_CLEAN, cleaning).entries.stream()
			.noneMatch(entry -> entry.getItemId() == ItemID.SLICE_ARTIFACT_2_CLEAN));
	}

	@Test
	void anotherSliceRecoversZanikWithoutRepeatingTheScribe()
	{
		statuses.put(ANOTHER_SLICE_OF_HAM, 0);
		when(client.getVarbitValue(VarbitID.SLICE_QUEST)).thenReturn(5);
		when(client.getVarbitValue(VarbitID.SLICE_ZANIK_AT_DIG)).thenReturn(1);
		var plan = new RegionalRoute(client, null, DorgeshTransit.CITY_STATION).extend(empty(), Set.of());
		assertTrue(plan.chains.stream().anyMatch(chain -> chain.subList(0, 3).equals(List.of(SLICE_ZANIK, SLICE_OLDAK, SLICE_GENERALS))
			&& !chain.contains(SLICE_SCRIBE)));
		when(client.getVarpValue(VarPlayerID.FOLLOWER_NPC))
			.thenReturn(net.runelite.api.gameval.NpcID.SLICE_ZANIK_FOLLOWER << 16);
		var followed = new RegionalRoute(client, null, SliceProgress.GOBLIN_VILLAGE).extend(empty(), Set.of());
		assertTrue(followed.chains.stream().anyMatch(chain -> chain.get(0) == SLICE_GENERALS));
	}

	@Test
	void anotherSliceRecognisesTheSniperTowerAndPacksTheMissingMaceAndRope()
	{
		statuses.put(ANOTHER_SLICE_OF_HAM, 0);
		when(client.getVarbitValue(VarbitID.SLICE_QUEST)).thenReturn(6);
		var tower = new RegionalRoute(client, null, new WorldPoint(2447, 5417, 2));
		assertEquals(SLICE_SNIPERS, tower.interiorStop(tower.extend(empty(), Set.of()).chains));
		var outdoors = new RegionalRoute(client, null, new WorldPoint(2438, 5429, 0));
		assertEquals(SLICE_COVER, outdoors.interiorStop(outdoors.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.SLICE_QUEST)).thenReturn(8);
		var items = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var lost = new RegionalRoute(client, items, SLICE_SERGEANTS.destination);
		assertTrue(lost.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == SLICE_MACE_RECOVERY));
		assertTrue(TripSupplies.regionalPack(items, SLICE_MACE_RECOVERY, lost).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 1000));
		assertTrue(TripSupplies.regionalPack(items, SLICE_SERGEANTS, lost).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.ROPE));
		when(client.getVarbitValue(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE)).thenReturn(1);
		var alreadyRoped = new RegionalRoute(client, items, SLICE_SERGEANTS.destination);
		assertFalse(TripSupplies.regionalPack(items, SLICE_SERGEANTS, alreadyRoped).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.ROPE));
	}

	@Test
	void anotherSliceWaitsForSpecialEnergyAndResumesTheObservedSigmundPhase()
	{
		statuses.put(ANOTHER_SLICE_OF_HAM, 0);
		when(client.getVarbitValue(VarbitID.SLICE_QUEST)).thenReturn(9);
		when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(900);
		var mace = new TripSupplies.Stack(ItemID.ANCIENT_GOBLIN_MACE, 1, false);
		var items = new TripSupplies.Snapshot(List.of(), List.of(mace), Optional.empty(), true);
		var preFight = new RegionalRoute(client, items, SliceProgress.SWAMP_ENTRANCE);
		assertTrue(preFight.extend(empty(), Set.of()).chains.contains(List.of(SLICE_RECHARGE)));
		when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(1000);
		var ready = new RegionalRoute(client, items, SliceProgress.SWAMP_ENTRANCE);
		assertTrue(ready.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == SLICE_SWAMP));

		var finalRoom = new WorldPoint(2543, 5511, 0);
		var protectedSigmund = new RegionalRoute(client, items, finalRoom);
		assertEquals(SLICE_BREAK_PRAYER, protectedSigmund.interiorStop(protectedSigmund.extend(empty(), Set.of()).chains));
		var world = mock(net.runelite.api.WorldView.class, RETURNS_DEEP_STUBS);
		var npc = mock(net.runelite.api.NPC.class);
		when(npc.getId()).thenReturn(net.runelite.api.gameval.NpcID.SLICE_SIGMUND_NOPRAYER);
		when(world.npcs().iterator()).thenAnswer(call -> List.of(npc).iterator());
		when(client.getTopLevelWorldView()).thenReturn(world);
		var fighting = new RegionalRoute(client, items, finalRoom);
		assertEquals(SLICE_FIGHT, fighting.interiorStop(fighting.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.SLICE_QUEST)).thenReturn(10);
		var rescue = new RegionalRoute(client, items, finalRoom);
		assertEquals(SLICE_FINISH, rescue.interiorStop(rescue.extend(empty(), Set.of()).chains));
	}

	@Test
	void dorgeshRailwayRequiresCompletionAndCarriesPlayersBothWaysForFree()
	{
		var dorgesh = DorgeshTransit.CITY_STATION;
		var keldagrim = DorgeshTransit.KELDAGRIM_STATION;
		var locked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false,
			false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(DORG_FINISH, GIANT_START), true);
		assertEquals(DorgeshTransit.LUMBRIDGE_CELLAR, CheckpointPlanner.travelLeg(dorgesh, keldagrim, locked).arrival);

		var unlocked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false,
			false, false, FairyTravel.Access.NONE, ElfTravel.NONE,
			CheckpointPlanner.transportUnlocks(Set.of(), false, true, false, true, true), true);
		var north = CheckpointPlanner.travelLeg(dorgesh, keldagrim, unlocked);
		assertEquals(keldagrim, north.arrival);
		assertEquals(0, north.coins);
		var south = CheckpointPlanner.travelLeg(keldagrim, dorgesh, unlocked);
		assertEquals(dorgesh, south.arrival);
		assertEquals(0, south.coins);
	}

	@Test
	void betweenARockGatesOnlyTheCityVisitOnEnteringKeldagrim()
	{
		statuses.put(BETWEEN_A_ROCK, 1);
		statuses.put(DWARF_CANNON, 1);
		statuses.put(FISHING_CONTEST, 1);
		statuses.put(THE_GIANT_DWARF, 1);
		var route = new RegionalRoute(client, null, BetweenRockProgress.FERRY_OUT);
		var forecast = route.extend(empty(), Set.of());
		assertEquals(Set.of(CANNON_FINISH, FISHCON_FINISH), forecast.requires.get(ROCK_START));
		assertEquals(Set.of(GIANT_START), forecast.requires.get(ROCK_ENGINEER));
		assertTrue(route.extend(empty(), Set.of(GIANT_START)).blocked.get(ROCK_ENGINEER).contains("Start The Giant Dwarf"));
		assertEquals(Map.of(Skill.DEFENCE, 5000, Skill.MINING, 5000, Skill.SMITHING, 5000),
			RegionalRoute.rewards(BETWEEN_A_ROCK));
		assertEquals(2, RegionalRoute.questPointsAt(ROCK_FINISH));
	}

	@Test
	void betweenARockReusesCollectedPagesBeforeReturningToRolad()
	{
		statuses.put(BETWEEN_A_ROCK, 0);
		when(client.getVarbitValue(VarbitID.DWARFROCK_QUEST)).thenReturn(30);
		var first = new TripSupplies.Stack(ItemID.DWARF_ROCK_PAGE1, 1, false);
		var second = new TripSupplies.Stack(ItemID.DWARF_ROCK_PAGE2, 1, false);
		var items = new TripSupplies.Snapshot(List.of(first), List.of(), Optional.of(List.of(second)), true);
		var route = new RegionalRoute(client, items, new WorldPoint(3030, 9800, 0));
		assertEquals(ROCK_MINING_PAGE, route.interiorStop(route.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(items, ROCK_MINING_PAGE, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.DWARF_ROCK_PAGE2 && entry.getAction() == TripSupplies.Action.WITHDRAW));

		var collected = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.DWARF_ROCK_PAGEX3, 1, false)),
			List.of(), Optional.empty(), true);
		var returning = new RegionalRoute(client, collected, new WorldPoint(3030, 9800, 0));
		assertEquals(ROCK_BOOK, returning.interiorStop(returning.extend(empty(), Set.of()).chains));
	}

	@Test
	void betweenARockPacksTheAppropriateCannonballRecipeAndSkipsACompletedShot()
	{
		statuses.put(BETWEEN_A_ROCK, 0);
		when(client.getVarbitValue(VarbitID.DWARFROCK_QUEST)).thenReturn(60);
		when(client.getVarbitValue(VarbitID.DWARFROCK_GOLD_CANNONBALL)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.DOUBLE_AMMO_MOULD, 1, false)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, ROCK_CANNONBALL.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == ROCK_CANNONBALL));
		assertTrue(TripSupplies.regionalPack(items, ROCK_CANNONBALL, route).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.GOLD_BAR && entry.getQuantity() == 2));
		var ordinary = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.AMMO_MOULD, 1, false))), true);
		assertTrue(TripSupplies.regionalPack(ordinary, ROCK_CANNONBALL, new RegionalRoute(client, ordinary, ROCK_CANNONBALL.destination))
			.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.GOLD_BAR && entry.getQuantity() == 1));

		when(client.getVarbitValue(VarbitID.DWARFROCK_FIRED_GOLD_CANNONBALL)).thenReturn(1);
		var shot = new RegionalRoute(client, items, BetweenRockProgress.DONDAKAN).extend(empty(), Set.of());
		assertTrue(shot.chains.stream().anyMatch(chain -> chain.get(0) == ROCK_SHOT_REPORT));
	}

	@Test
	void riverKeldaFerryDistinguishesItsTwoFaresAndTheEquippedCharm()
	{
		statuses.put(BETWEEN_A_ROCK, 0);
		var shore = BetweenRockProgress.FERRY_OUT;
		var across = BetweenRockProgress.DONDAKAN;
		var coin = new TripSupplies.Stack(ItemID.COINS, 1, false);
		var money = new TripSupplies.Snapshot(List.of(coin), List.of(), Optional.empty(), true);
		var inbound = new RegionalRoute(client, money, shore);
		assertEquals(2, BetweenRockProgress.ferry(shore, across, inbound.betweenRock).coins);
		var outbound = new RegionalRoute(client, money, across);
		assertEquals(1, BetweenRockProgress.ferry(across, shore, outbound.betweenRock).coins);
		var none = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		assertEquals(0, BetweenRockProgress.ferry(across, shore, new RegionalRoute(client, none, across).betweenRock).coins);
		var ring = new TripSupplies.Stack(ItemID.RING_OF_CHAROS_UNLOCKED, 1, false);
		var charmed = new TripSupplies.Snapshot(List.of(), List.of(ring), Optional.empty(), true);
		assertEquals(0, BetweenRockProgress.ferry(shore, across, new RegionalRoute(client, charmed, shore).betweenRock).coins);

		var shortFare = TripSupplies.regionalPack(money, ROCK_START, inbound);
		assertTrue(shortFare.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 1));
		assertFalse(TripSupplies.regionalPack(money, ROCK_SHOW_GOLD, outbound).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.COINS));
	}

	@Test
	void betweenARockResumesTheRealmAndOnlyOffersTheWealthTeleportAfterCompletion()
	{
		statuses.put(BETWEEN_A_ROCK, 0);
		when(client.getVarbitValue(VarbitID.DWARFROCK_QUEST)).thenReturn(90);
		var helmet = new TripSupplies.Stack(ItemID.DWARF_GOLDROCK_HELMET, 1, false);
		var ring = new TripSupplies.Stack(ItemID.RING_OF_WEALTH_I1, 1, false);
		var realm = ROCK_MINE_GOLD.destination;
		var sixOres = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.GOLD_ORE, 6, false), ring),
			List.of(helmet), Optional.empty(), true);
		var active = new RegionalRoute(client, sixOres, realm);
		assertEquals(ROCK_FLAME, active.interiorStop(active.extend(empty(), Set.of()).chains));
		assertTrue(TripSupplies.regionalPack(sixOres, ROCK_FLAME, active).instructions.get(0).contains("15"));
		var world = mock(net.runelite.api.WorldView.class, RETURNS_DEEP_STUBS);
		var avatar = mock(net.runelite.api.NPC.class);
		when(avatar.getId()).thenReturn(net.runelite.api.gameval.NpcID.DWARF_ROCK_AVATAR_MAGE_YELLOW);
		when(world.npcs().iterator()).thenAnswer(call -> List.of(avatar).iterator());
		when(client.getTopLevelWorldView()).thenReturn(world);
		var fighting = new RegionalRoute(client, sixOres, realm);
		assertEquals(ROCK_AVATAR, fighting.interiorStop(fighting.extend(empty(), Set.of()).chains));

		var from = new WorldPoint(3210, 3210, 0);
		var locked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false, false,
			false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, false, 0, false, false, false, active.betweenRock);
		var unlocked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false, false,
			false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(ROCK_FINISH), true, false, 0, false, false, false, active.betweenRock);
		assertEquals(BetweenRockProgress.FERRY_BACK, CheckpointPlanner.travelLeg(from, BetweenRockProgress.DONDAKAN, locked).arrival);
		assertEquals(BetweenRockProgress.DONDAKAN, CheckpointPlanner.travelLeg(from, BetweenRockProgress.DONDAKAN, unlocked).arrival);
	}

	@Test
	void betweenARockChecksDefenceAndMiningAtTheLaunch()
	{
		statuses.put(BETWEEN_A_ROCK, 0);
		when(client.getVarbitValue(VarbitID.DWARFROCK_QUEST)).thenReturn(80);
		when(client.getVarbitValue(VarbitID.DWARFROCK_SCHEMATICS_SOLVED)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.DEFENCE)).thenReturn(28);
		when(client.getBoostedSkillLevel(Skill.DEFENCE)).thenReturn(30);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(39);
		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(39);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(Experience.getXpForLevel(39));
		var helmet = new TripSupplies.Stack(ItemID.DWARF_GOLDROCK_HELMET, 1, false);
		var items = new TripSupplies.Snapshot(List.of(), List.of(helmet), Optional.empty(), true);
		var prospect = new RegionalRoute(client, items, BetweenRockProgress.DONDAKAN).extend(empty(), Set.of());
		assertTrue(prospect.blocked.get(ROCK_LAUNCH).contains("Mining 40"));

		when(client.getBoostedSkillLevel(Skill.MINING)).thenReturn(40);
		var ready = new RegionalRoute(client, items, BetweenRockProgress.DONDAKAN);
		assertTrue(ready.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == ROCK_LAUNCH));
		assertTrue(TripSupplies.regionalPack(items, ROCK_LAUNCH, ready).leaveFree >= 15);
	}

	@Test
	void forgettableTaleUsesBothQuestPrerequisitesBeforeStarting()
	{
		statuses.put(FORGETTABLE_TALE, 1);
		statuses.put(FISHING_CONTEST, 1);
		statuses.put(THE_GIANT_DWARF, 1);
		var forecast = new RegionalRoute(client, null, FORGET_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(FISHCON_FINISH, GIANT_FINISH), forecast.requires.get(FORGET_START));
		assertTrue(forecast.chains.stream().anyMatch(chain -> chain.get(0) == FORGET_START && chain.containsAll(
			List.of(FORGET_WOLF_OUT, FORGET_GROW_WAIT, FORGET_BREW_WAIT, FORGET_TRACKS_THREE, FORGET_FINISH))));
		assertEquals(Map.of(Skill.COOKING, 5000, Skill.FARMING, 5000), RegionalRoute.rewards(FORGETTABLE_TALE));
		assertEquals(2, RegionalRoute.questPointsAt(FORGET_FINISH));
	}

	@Test
	void forgettableTaleCombinesSeedCollectionAndBudgetsOnlyTheMissingCartFares()
	{
		statuses.put(FORGETTABLE_TALE, 0);
		when(client.getVarbitValue(VarbitID.FORGET_QUEST)).thenReturn(30);
		var ticket = new TripSupplies.Stack(ItemID.DWARF_MINECART_TICKET_KELDA_WHITEWOLF, 1, false);
		var ring = new TripSupplies.Stack(ItemID.RING_OF_CHAROS_UNLOCKED, 1, false);
		var supplies = new TripSupplies.Snapshot(List.of(ticket), List.of(ring), Optional.empty(), true);
		var awaitingRequest = new RegionalRoute(client, supplies, FORGET_ROWDY_ASK.destination).extend(empty(), Set.of());
		assertTrue(awaitingRequest.chains.stream().anyMatch(chain -> chain.get(0) == FORGET_ROWDY_ASK));

		when(client.getVarbitValue(VarbitID.FORGET_SEED2_TOLD)).thenReturn(1);
		var route = new RegionalRoute(client, supplies, FORGET_WOLF_OUT.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == FORGET_WOLF_OUT && chain.indexOf(FORGET_GAUSS) < chain.indexOf(FORGET_ROWDY)));
		var fare = TripSupplies.regionalPack(supplies, FORGET_WOLF_OUT, route);
		assertTrue(fare.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 50));
		assertTrue(fare.entries.stream().anyMatch(entry -> entry.getItemId() == ticket.itemId
			&& entry.getAction() == TripSupplies.Action.KEEP));

		when(client.getVarbitValue(VarbitID.FORGET_SEED4_GIVEN)).thenReturn(1);
		var wolf = new RegionalRoute(client, supplies, FORGET_KHORVAK.destination);
		assertEquals(FORGET_WOLF_BACK, wolf.interiorStop(wolf.extend(empty(), Set.of()).chains));
		assertEquals(50, TripSupplies.regionalPack(supplies, FORGET_WOLF_BACK, wolf).entries.stream()
			.filter(entry -> entry.getItemId() == ItemID.COINS).findFirst().orElseThrow().getQuantity());
	}

	@Test
	void forgettableTaleDefersTheObservedGrowingWaitToReadyWork()
	{
		statuses.put(FORGETTABLE_TALE, 0);
		when(client.getVarbitValue(VarbitID.FORGET_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.FORGET_FARMING)).thenReturn(5);
		var model = new RegionalRoute(client, null, FORGET_PLANT.destination);
		assertTrue(model.extend(empty(), Set.of()).chains.contains(List.of(FORGET_GROW_WAIT)));
		var chores = new HouseRoute.Plan(List.of(List.of(HELP_FRED)), Map.of(), Map.of());
		var chains = model.extend(chores, Set.of());
		var next = CheckpointPlanner.plan(chains.chains, FORGET_PLANT.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, model, chains.requires);
		assertEquals(HELP_FRED, next.stops.get(0));
		assertFalse(next.stops.contains(FORGET_HARVEST));
	}

	@Test
	void forgettableTalePlantsWithABoostAndHarvestsAfterTheBoostExpires()
	{
		statuses.put(FORGETTABLE_TALE, 0);
		when(client.getVarbitValue(VarbitID.FORGET_QUEST)).thenReturn(40);
		when(client.getVarbitValue(VarbitID.FORGET_FARMING)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.BRUT_FARMING_PLANTING)).thenReturn(1);
		when(client.getRealSkillLevel(Skill.FARMING)).thenReturn(14);
		when(client.getBoostedSkillLevel(Skill.FARMING)).thenReturn(17);
		when(client.getSkillExperience(Skill.FARMING)).thenReturn(Experience.getXpForLevel(14));
		var seed = new TripSupplies.Stack(ItemID.KELDA_HOP_SEED, 4, false);
		var supplies = new TripSupplies.Snapshot(List.of(seed), List.of(), Optional.empty(), true);
		var planting = new RegionalRoute(client, supplies, FORGET_PLANT.destination);
		assertTrue(planting.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == FORGET_PLANT));
		assertTrue(TripSupplies.regionalPack(supplies, FORGET_PLANT, planting).entries.stream()
			.noneMatch(entry -> entry.getItemId() == ItemID.DIBBER || entry.getItemId() == ItemID.RAKE));

		when(client.getBoostedSkillLevel(Skill.FARMING)).thenReturn(14);
		when(client.getVarbitValue(VarbitID.FORGET_FARMING)).thenReturn(8);
		var grown = new RegionalRoute(client, supplies, FORGET_HARVEST.destination).extend(empty(), Set.of());
		assertTrue(grown.chains.stream().anyMatch(chain -> chain.get(0) == FORGET_HARVEST));
	}

	@Test
	void forgettableTaleDoesNotRepeatVatIngredientsOrTreatOrdinaryAleAsKelda()
	{
		statuses.put(FORGETTABLE_TALE, 0);
		when(client.getVarbitValue(VarbitID.FORGET_QUEST)).thenReturn(50);
		var hops = new TripSupplies.Stack(ItemID.KELDA_HOPS, 1, false);
		var supplies = new TripSupplies.Snapshot(List.of(hops), List.of(), Optional.empty(), true);
		when(client.getVarbitValue(VarbitID.BREWING_VAT_VARBIT_1)).thenReturn(1);
		var loaded = new RegionalRoute(client, supplies, FORGET_MALT.destination);
		assertTrue(loaded.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == FORGET_MALT));
		var pack = TripSupplies.regionalPack(supplies, FORGET_MALT, loaded);
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BUCKET_WATER));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BARLEY_MALT && entry.getQuantity() == 2));

		for (var phase : Map.of(42, FORGET_CLEAR_VAT, 68, FORGET_YEAST, 69, FORGET_BREW_WAIT, 70, FORGET_BREW_WAIT,
			71, FORGET_VALVE).entrySet())
		{
			when(client.getVarbitValue(VarbitID.BREWING_VAT_VARBIT_1)).thenReturn(phase.getKey());
			var route = new RegionalRoute(client, supplies, FORGET_YEAST.destination).extend(empty(), Set.of());
			assertTrue(route.chains.stream().anyMatch(chain -> chain.get(0) == phase.getValue()));
			if (phase.getValue() == FORGET_BREW_WAIT) assertFalse(route.chains.stream().anyMatch(chain -> chain.contains(FORGET_DRAW)));
		}
		when(client.getVarbitValue(VarbitID.BREWING_VAT_VARBIT_1)).thenReturn(0);
		when(client.getVarbitValue(VarbitID.BREWING_BARREL_VARBIT_1)).thenReturn(3);
		assertTrue(new RegionalRoute(client, supplies, FORGET_DRAW.destination).extend(empty(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == FORGET_DRAW));
	}

	@Test
	void forgettableTaleHandsOffInsideTheObservedPuzzleSection()
	{
		statuses.put(FORGETTABLE_TALE, 0);
		var tunnels = new WorldPoint(1862, 4954, 1);
		for (var phase : Map.of(100, FORGET_TRACKS_ONE, 105, FORGET_LISTEN, 110, FORGET_TRACKS_TWO, 115, FORGET_LIBRARY,
			118, FORGET_TRACKS_THREE, 119, FORGET_CUTSCENE).entrySet())
		{
			when(client.getVarbitValue(VarbitID.FORGET_QUEST)).thenReturn(phase.getKey());
			var route = new RegionalRoute(client, null, tunnels);
			assertEquals(phase.getValue(), route.interiorStop(route.extend(empty(), Set.of()).chains));
		}
		when(client.getVarbitValue(VarbitID.FORGET_QUEST)).thenReturn(100);
		var outside = new RegionalRoute(client, null, ForgettableProgress.SECRET_CART).extend(empty(), Set.of());
		assertTrue(outside.chains.stream().anyMatch(chain -> chain.get(0) == FORGET_TUNNEL));
		var supplies = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var ready = new RegionalRoute(client, supplies, ForgettableProgress.SECRET_CART);
		assertEquals(2, TripSupplies.regionalPack(supplies, FORGET_TUNNEL, ready).leaveFree);
	}

	@Test
	void giantDwarfCanStartBeforeItsBoostableCheckpointGates()
	{
		statuses.put(THE_GIANT_DWARF, 1);
		when(client.getRealSkillLevel(Skill.FIREMAKING)).thenReturn(12);
		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(15);
		when(client.getSkillExperience(Skill.FIREMAKING)).thenReturn(Experience.getXpForLevel(12));
		var blocked = new RegionalRoute(client, null, GIANT_START.destination).extend(empty(), Set.of());
		assertTrue(blocked.chains.stream().anyMatch(chain -> chain.get(0) == GIANT_START && chain.contains(GIANT_FUEL)));
		assertTrue(blocked.blocked.get(GIANT_LIGHT).contains("Firemaking 16"));
		assertTrue(blocked.chains.stream().noneMatch(chain -> chain.contains(GIANT_FINISH)));

		when(client.getBoostedSkillLevel(Skill.FIREMAKING)).thenReturn(16);
		var forecast = new RegionalRoute(client, null, GIANT_START.destination).extend(empty(), Set.of());
		assertTrue(forecast.chains.stream().anyMatch(chain -> chain.containsAll(List.of(GIANT_LIGHT, GIANT_RIGHT_BOOT,
			GIANT_GEMS, GIANT_ORDERS, GIANT_FINISH))));
	}

	@Test
	void giantDwarfResumesFromTheLoadedMachineInTheQuestJournal()
	{
		statuses.put(THE_GIANT_DWARF, 0);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_QUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_VERMUNDI_GIVENBOOK)).thenReturn(1);
		var title = mock(Widget.class);
		var content = mock(Widget.class);
		var line = mock(Widget.class);
		when(client.getWidget(InterfaceID.Questjournal.TITLE >>> 16, InterfaceID.Questjournal.TITLE & 0xffff)).thenReturn(title);
		when(client.getWidget(InterfaceID.Questjournal.TEXTLAYER >>> 16, InterfaceID.Questjournal.TEXTLAYER & 0xffff)).thenReturn(content);
		when(title.getText()).thenReturn("The Giant Dwarf");
		when(content.getStaticChildren()).thenReturn(new Widget[]{line});
		when(line.getText()).thenReturn("I have to start up the dwarven <col=800000>spinning machine</col> in the market.");
		var route = new RegionalRoute(client, null, GIANT_LIGHT.destination);
		assertEquals(GIANT_LIGHT, route.interiorStop(route.extend(empty(), Set.of()).chains));
	}

	@Test
	void giantDwarfUsesTheDeliveredClothesFlagAndLeftBoot()
	{
		statuses.put(THE_GIANT_DWARF, 0);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_QUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_MODEL_STATE)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.DWARF_PERFECT_LEFT_BOOT, 1, false)),
			List.of(new TripSupplies.Stack(ItemID.STAFF_OF_AIR, 1, false)), Optional.empty(), true);
		var next = GIANT_RIGHT_BOOT.destination;
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		assertTrue(new RegionalRoute(client, items, next).extend(empty(), Set.of()).blocked.get(GIANT_RIGHT_BOOT)
			.contains("standard spellbook"));

		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		var route = new RegionalRoute(client, items, next);
		assertEquals(GIANT_RIGHT_BOOT, route.interiorStop(route.extend(empty(), Set.of()).chains));
		var pack = TripSupplies.regionalPack(items, GIANT_RIGHT_BOOT, route);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LAWRUNE));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.AIRRUNE));
	}

	@Test
	void giantDwarfUsesObservedRikiHandInsAndThurgosSeparatePieFlag()
	{
		statuses.put(THE_GIANT_DWARF, 0);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_QUEST)).thenReturn(20);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_MODEL_STATE)).thenReturn(3);
		when(client.getVarpValue(QuestVarPlayer.QUEST_THE_KNIGHTS_SWORD.getId())).thenReturn(7);
		var axe = new TripSupplies.Stack(ItemID.DWARF_BATTLEAXE_SAPPHIRES, 1, false);
		var items = new TripSupplies.Snapshot(List.of(axe), List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, items, GIANT_THURGO.destination);
		assertTrue(route.extend(empty(), Set.of()).chains.contains(List.of(GIANT_THURGO, GIANT_RIKI, GIANT_SCULPTOR_REPORT,
			GIANT_ORDERS, GIANT_SUPPORT, GIANT_FINISH)));
		assertTrue(TripSupplies.regionalPack(items, GIANT_THURGO, route).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.REDBERRY_PIE));
		when(client.getVarbitValue(VarbitID.GIANTDWARF_PIE_GIVEN)).thenReturn(1);
		var revisiting = new RegionalRoute(client, items, GIANT_THURGO.destination);
		assertFalse(TripSupplies.regionalPack(items, GIANT_THURGO, revisiting).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.REDBERRY_PIE));

		when(client.getVarbitValue(VarbitID.GIANTDWARF_MODEL_STATE)).thenReturn(7);
		assertTrue(new RegionalRoute(client, items, GIANT_SCULPTOR_REPORT.destination).extend(empty(), Set.of()).chains
			.contains(List.of(GIANT_SCULPTOR_REPORT, GIANT_ORDERS, GIANT_SUPPORT, GIANT_FINISH)));
	}

	@Test
	void giantDwarfPacksOnlyTheObservedOrderAndRecognisesCompanyMembership()
	{
		statuses.put(THE_GIANT_DWARF, 0);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_QUEST)).thenReturn(30);
		var name = mock(Widget.class);
		var dialogue = mock(Widget.class);
		when(client.getWidget(InterfaceID.ChatLeft.NAME >>> 16, InterfaceID.ChatLeft.NAME & 0xffff)).thenReturn(name);
		when(client.getWidget(InterfaceID.ChatLeft.TEXT >>> 16, InterfaceID.ChatLeft.TEXT & 0xffff)).thenReturn(dialogue);
		when(name.getText()).thenReturn("Blue Opal Secretary");
		when(dialogue.getText()).thenReturn("Bring me<br>three iron ores.");
		var ore = new TripSupplies.Stack(ItemID.IRON_ORE, 1, false);
		var items = new TripSupplies.Snapshot(List.of(ore), List.of(), Optional.of(List.of(ore)), true);
		var route = new RegionalRoute(client, items, GIANT_ORDERS.destination);
		var pack = TripSupplies.regionalPack(items, GIANT_ORDERS, route);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.IRON_ORE
			&& entry.getQuantity() == 1 && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.IRON_ORE
			&& entry.getQuantity() == 1 && entry.getAction() == TripSupplies.Action.OBTAIN));

		when(dialogue.isHidden()).thenReturn(true);
		var noEvidence = new RegionalRoute(client, items, GIANT_ORDERS.destination);
		assertTrue(TripSupplies.regionalPack(items, GIANT_ORDERS, noEvidence).entries.isEmpty());
		when(client.getVarbitValue(VarbitID.GIANTDWARF_CURRENT_COMPANY)).thenReturn(4);
		var company = new RegionalRoute(client, items, GIANT_SUPPORT.destination);
		assertTrue(company.extend(empty(), Set.of()).chains.contains(List.of(GIANT_SUPPORT, GIANT_FINISH)));
		assertTrue(TripSupplies.regionalPack(items, GIANT_SUPPORT, company).instructions.contains("Your company is Green Gemstone."));
	}

	@Test
	void keldagrimCartsUnlockFromStartingTheQuest()
	{
		statuses.put(THE_GIANT_DWARF, 1);
		var from = GiantDwarfProgress.EXCHANGE;
		var locked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false);
		assertNull(CheckpointPlanner.travelLeg(from, GIANT_RIKI.destination, locked));
		statuses.put(THE_GIANT_DWARF, 0);
		when(client.getVarbitValue(VarbitID.GIANTDWARF_QUEST)).thenReturn(5);
		var landed = new RegionalRoute(client, null, GIANT_VELDABAN.destination);
		assertTrue(landed.giantDwarf.started);
		var unlocked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false, false, false,
			FairyTravel.Access.NONE, ElfTravel.NONE, CheckpointPlanner.transportUnlocks(Set.of(), false, landed.giantDwarf.started), true);
		assertEquals(GiantDwarfProgress.CARTS, CheckpointPlanner.travelLeg(from, GIANT_RIKI.destination, unlocked).arrival);
		assertEquals(from, CheckpointPlanner.travelLeg(GIANT_RIKI.destination, from, unlocked).arrival);
		assertEquals(2, RegionalRoute.questPointsAt(GIANT_FINISH));
		assertEquals(Map.of(Skill.MINING, 2500, Skill.SMITHING, 2500, Skill.CRAFTING, 2500,
			Skill.MAGIC, 1500, Skill.THIEVING, 1500, Skill.FIREMAKING, 1500), RegionalRoute.rewards(THE_GIANT_DWARF));
	}

	@Test
	void fishingContestRequiresBaseFishingAndCreditsTheReviewedReward()
	{
		statuses.put(FISHING_CONTEST, 1);
		when(client.getRealSkillLevel(Skill.FISHING)).thenReturn(9);
		when(client.getBoostedSkillLevel(Skill.FISHING)).thenReturn(12);
		when(client.getSkillExperience(Skill.FISHING)).thenReturn(Experience.getXpForLevel(9));
		var trial = new RegionalRoute(client, null, DwarvenProgress.EAST_TUNNEL).extend(empty(), Set.of());
		assertTrue(trial.blocked.get(FISHCON_START).contains("base Fishing 10"));

		when(client.getRealSkillLevel(Skill.FISHING)).thenReturn(10);
		when(client.getSkillExperience(Skill.FISHING)).thenReturn(Experience.getXpForLevel(10));
		var eligible = new RegionalRoute(client, null, DwarvenProgress.EAST_TUNNEL).extend(empty(), Set.of());
		assertTrue(eligible.chains.contains(List.of(FISHCON_START, FISHCON_GARLIC, FISHCON_WORMS, FISHCON_ROD,
			FISHCON_ENTER, FISHCON_PIPE, FISHCON_FEE, FISHCON_CATCH, FISHCON_CARP, FISHCON_FINISH)));
		assertEquals(Map.of(Skill.FISHING, 2437), RegionalRoute.rewards(FISHING_CONTEST));
		assertEquals(1, RegionalRoute.questPointsAt(FISHCON_FINISH));
	}

	@Test
	void fishingContestUsesABankedPearlRodAndRecoversAMissingPass()
	{
		statuses.put(FISHING_CONTEST, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_FISHING_CONTEST.getId())).thenReturn(1);
		when(client.getVarbitValue(VarbitID.FISHINGCOMPO_STRANGER)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.RED_VINE_WORM, 1, false),
			new TripSupplies.Stack(ItemID.COINS, 5, false)), List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.FISHINGROD_PEARL, 1, false))), true);
		var route = new RegionalRoute(client, items, new WorldPoint(2643, 3441, 0));
		assertTrue(route.extend(empty(), Set.of()).chains.contains(List.of(FISHCON_PASS, FISHCON_ENTER, FISHCON_FEE,
			FISHCON_CATCH, FISHCON_CARP, FISHCON_FINISH)));
		var pack = TripSupplies.regionalPack(items, FISHCON_FEE, route);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.FISHINGROD_PEARL
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 5));
		var entrance = TripSupplies.regionalPack(items, FISHCON_ENTER, route);
		assertTrue(entrance.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.FISHINGROD_PEARL
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(entrance.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.RED_VINE_WORM));
		assertFalse(entrance.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.GARLIC));

		var noRod = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var buying = TripSupplies.regionalPack(noRod, FISHCON_ROD, new RegionalRoute(client, noRod, FISHCON_ROD.destination));
		assertTrue(buying.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS && entry.getQuantity() == 10));
	}

	@Test
	void fishingContestResumesFromTheCarpOrRecoversTheTrophy()
	{
		statuses.put(FISHING_CONTEST, 0);
		int quest = QuestVarPlayer.QUEST_FISHING_CONTEST.getId();
		when(client.getVarpValue(quest)).thenReturn(3);
		var fish = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.RAW_GIANT_CARP, 1, false)),
			List.of(), Optional.empty(), true);
		var route = new RegionalRoute(client, fish, FISHCON_CARP.destination);
		assertEquals(FISHCON_CARP, route.interiorStop(route.extend(empty(), Set.of()).chains));
		var passingWithCarp = TripSupplies.regionalPack(fish, FISHCON_ENTER, route);
		assertTrue(passingWithCarp.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.RAW_GIANT_CARP));
		assertFalse(passingWithCarp.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.RED_VINE_WORM
			|| entry.getItemId() == ItemID.FISHING_ROD));

		when(client.getVarpValue(quest)).thenReturn(4);
		assertTrue(new RegionalRoute(client, fish, FISHCON_CARP.destination).extend(empty(), Set.of())
			.chains.contains(List.of(FISHCON_TROPHY, FISHCON_FINISH)));
		var trophy = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.HEMENSTER_FISHING_TROPHY, 1, false)),
			List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, trophy, DwarvenProgress.EAST_TUNNEL).extend(empty(), Set.of())
			.chains.contains(List.of(FISHCON_FINISH)));
	}

	@Test
	void whiteWolfTunnelRequiresTheRewardAndSupportsBothDirections()
	{
		var west = new WorldPoint(2807, 3482, 0);
		var east = new WorldPoint(2890, 3480, 0);
		var locked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false);
		var unlocked = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false, false,
			false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(FISHCON_FINISH), true);
		assertNull(CheckpointPlanner.travelLeg(west, east, locked));
		assertEquals(DwarvenProgress.EAST_TUNNEL, CheckpointPlanner.travelLeg(west, east, unlocked).arrival);
		assertEquals(DwarvenProgress.WEST_TUNNEL, CheckpointPlanner.travelLeg(east, west, unlocked).arrival);
		var tunnel = new WorldPoint(2865, 9876, 0);
		assertEquals(DwarvenProgress.EAST_TUNNEL, CheckpointPlanner.travelLeg(tunnel, east, unlocked).arrival);
		assertEquals(DwarvenProgress.EAST_TUNNEL, DwarvenProgress.fishingSide(east));
	}

	@Test
	void dwarfCannonResumesAfterFenceRepairsAndRecognisesBothHandInItems()
	{
		statuses.put(DWARF_CANNON, 0);
		int quest = QuestVarPlayer.QUEST_DWARF_CANNON.getId();
		when(client.getVarpValue(quest)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MCANNON_RAILING1_FIXED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MCANNON_RAILING2_FIXED)).thenReturn(1);
		var emptyBag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var partial = new RegionalRoute(client, emptyBag, CANNON_FENCE.destination);
		assertTrue(partial.extend(empty(), Set.of()).chains.stream().anyMatch(chain -> chain.get(0) == CANNON_FENCE));
		var fencePack = TripSupplies.regionalPack(emptyBag, CANNON_FENCE, partial);
		assertTrue(fencePack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MCANNONRAILING1_OBJ
			&& entry.getQuantity() == 4 && entry.getAction() == TripSupplies.Action.OBTAIN));
		assertEquals(2, fencePack.leaveFree);
		when(client.getVarbitValue(VarbitID.MCANNON_RAILING3_FIXED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MCANNON_RAILING4_FIXED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MCANNON_RAILING5_FIXED)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MCANNON_RAILING6_FIXED)).thenReturn(1);
		var fenceDone = new RegionalRoute(client, emptyBag, CANNON_FENCE.destination).extend(empty(), Set.of());
		assertTrue(fenceDone.chains.stream().anyMatch(chain -> chain.get(0) == CANNON_REPORT_FENCE));

		when(client.getVarpValue(quest)).thenReturn(2);
		var tower = new RegionalRoute(client, emptyBag, CANNON_TOWER.destination).extend(empty(), Set.of());
		assertTrue(tower.chains.stream().anyMatch(chain -> chain.get(0) == CANNON_TOWER));

		when(client.getVarpValue(quest)).thenReturn(6);
		var cave = new RegionalRoute(client, emptyBag, new WorldPoint(2571, 9850, 0));
		assertEquals(CANNON_TOOLKIT, cave.interiorStop(cave.extend(empty(), Set.of()).chains));

		when(client.getVarpValue(quest)).thenReturn(10);
		var notes = new TripSupplies.Stack(ItemID.NULODIONS_NOTES, 1, false);
		var mould = new TripSupplies.Stack(ItemID.AMMO_MOULD, 1, false);
		var oneItem = new TripSupplies.Snapshot(List.of(mould), List.of(), Optional.empty(), true);
		assertTrue(new RegionalRoute(client, oneItem, CANNON_NULODION.destination).extend(empty(), Set.of())
			.chains.contains(List.of(CANNON_NULODION, CANNON_FINISH)));
		var bothItems = new TripSupplies.Snapshot(List.of(mould), List.of(), Optional.of(List.of(notes)), true);
		var ready = new RegionalRoute(client, bothItems, CANNON_NULODION.destination);
		assertTrue(ready.extend(empty(), Set.of()).chains.contains(List.of(CANNON_FINISH)));
		assertTrue(TripSupplies.regionalPack(bothItems, CANNON_FINISH, ready).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.NULODIONS_NOTES && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertEquals(Map.of(Skill.CRAFTING, 750), RegionalRoute.rewards(DWARF_CANNON));
		assertEquals(1, RegionalRoute.questPointsAt(CANNON_FINISH));
	}

	@Test
	void bloodMoonRisesRequiresBothBranchesAndUnboostedLevels()
	{
		statuses.put(THE_BLOOD_MOON_RISES, 1);
		statuses.put(A_NIGHT_AT_THE_THEATRE, 1);
		statuses.put(SINS_OF_THE_FATHER, 1);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(80);
		var projected = new RegionalRoute(client, null, BLOOD_START.destination).extend(empty(), Set.of());
		assertEquals(Set.of(NIGHT_FINISH, SIN_FINISH), projected.requires.get(BLOOD_START));
		assertEquals(4, RegionalRoute.questPointsAt(BLOOD_FINISH));
		assertTrue(projected.chains.stream().anyMatch(chain -> chain.containsAll(List.of(
			BLOOD_START, BLOOD_STOCKPILE, BLOOD_DRAKAN_ONE, BLOOD_DRAKAN_TWO, BLOOD_DRAKAN_THREE, BLOOD_FINAL_FIGHT, BLOOD_FINISH))));

		when(client.getRealSkillLevel(Skill.HUNTER)).thenReturn(64);
		when(client.getBoostedSkillLevel(Skill.HUNTER)).thenReturn(66);
		when(client.getSkillExperience(Skill.HUNTER)).thenReturn(Experience.getXpForLevel(64));
		var unready = new RegionalRoute(client, null, BLOOD_START.destination).extend(empty(), Set.of());
		assertTrue(unready.blocked.get(BLOOD_START).contains("base Hunter 65"));
	}

	@Test
	void bloodMoonRisesUsesObservedShrineAccessForTheCastleTeleport()
	{
		statuses.put(THE_BLOOD_MOON_RISES, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_THE_BLOOD_MOON_RISES.getId())).thenReturn(68);
		var lobby = BloodMoonProgress.CASTLE_ARRIVAL;
		var locked = new RegionalRoute(client, null, lobby);
		assertEquals(BLOOD_CASTLE_SHRINE, locked.interiorStop(locked.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(VarbitID.CASTLE_DRAKAN_TELEPORT)).thenReturn(1);
		var unlocked = new RegionalRoute(client, null, lobby);
		assertEquals(BLOOD_PORTAL, unlocked.interiorStop(unlocked.extend(empty(), Set.of()).chains));

		var from = new WorldPoint(3210, 3210, 0);
		var ordinary = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false,
			false, false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, false, 0, true, true, false);
		var castle = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false,
			false, false, false, FairyTravel.Access.NONE, ElfTravel.NONE, Set.of(), true, false, 0, true, true, true);
		var noUnlock = CheckpointPlanner.travelLeg(from, BLOOD_PORTAL.destination, ordinary);
		assertTrue(noUnlock == null || !lobby.equals(noUnlock.arrival));
		assertEquals(lobby, CheckpointPlanner.travelLeg(from, BLOOD_PORTAL.destination, castle).arrival);
	}

	@Test
	void bloodMoonRisesPreservesTheCurrentVampyriumLegAndTheRecoveredCog()
	{
		statuses.put(THE_BLOOD_MOON_RISES, 0);
		int quest = QuestVarbits.QUEST_THE_BLOOD_MOON_RISES.getId();
		when(client.getVarbitValue(quest)).thenReturn(84);
		when(client.getVarbitValue(VarbitID.IN_VAMPYRIUM)).thenReturn(1);
		WorldPoint smithy = new WorldPoint(2582, 7817, 0);
		var seeking = new RegionalRoute(client, null, smithy);
		assertEquals(BLOOD_COG, seeking.interiorStop(seeking.extend(empty(), Set.of()).chains));

		var cog = new TripSupplies.Snapshot(List.of(stack(ItemID.SANGVESTI_COG)), List.of(), Optional.empty(), true);
		var returning = new RegionalRoute(client, cog, smithy);
		assertEquals(BLOOD_BRIDGE, returning.interiorStop(returning.extend(empty(), Set.of()).chains));
		when(client.getVarbitValue(quest)).thenReturn(94);
		var forest = new RegionalRoute(client, null, new WorldPoint(2960, 7864, 0));
		assertEquals(BLOOD_FOREST, forest.interiorStop(forest.extend(empty(), Set.of()).chains));
	}

	@Test
	void bloodMoonRisesResumesTheFlailAtTheObservedIntermediate()
	{
		statuses.put(THE_BLOOD_MOON_RISES, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_THE_BLOOD_MOON_RISES.getId())).thenReturn(110);
		when(client.getVarbitValue(VarbitID.IN_VAMPYRIUM)).thenReturn(1);
		WorldPoint workshop = new WorldPoint(3179, 7842, 1);
		for (var phase : Map.of(ItemID.SILVER_SICKLE_DIAMOND, BLOOD_ENCHANT,
			ItemID.SILVER_SICKLE_DIAMOND_ENCHANTED, BLOOD_CARVE,
			ItemID.BLISTERWOOD_SICKLE_ENHANCED, BLOOD_HALLOWED_FLAIL,
			ItemID.HALLOWED_FLAIL, BLOOD_HELP_ALLIES).entrySet())
		{
			var items = new TripSupplies.Snapshot(List.of(stack(phase.getKey())), List.of(stack(ItemID.BLISTERWOOD_FLAIL)),
				Optional.empty(), true);
			var progress = new RegionalRoute(client, items, workshop);
			assertEquals(phase.getValue(), progress.interiorStop(progress.extend(empty(), Set.of()).chains));
			if (phase.getValue() == BLOOD_HALLOWED_FLAIL)
			{
				var pack = TripSupplies.regionalPack(items, BLOOD_HALLOWED_FLAIL, progress);
				assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MYQ6_HALLOWED_MARKS));
				assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.DIAMOND));
			}
		}
	}

	@Test
	void bloodMoonRisesKeepsTheFinalFightActiveUntilTheGameConfirmsTheReward()
	{
		statuses.put(THE_BLOOD_MOON_RISES, 0);
		int quest = QuestVarbits.QUEST_THE_BLOOD_MOON_RISES.getId();
		when(client.getVarbitValue(quest)).thenReturn(170);
		when(client.getVarbitValue(VarbitID.IN_VAMPYRIUM)).thenReturn(1);
		var equipped = new TripSupplies.Snapshot(List.of(), List.of(stack(ItemID.HALLOWED_FLAIL)), Optional.empty(), false);
		var arena = new RegionalRoute(client, equipped, new WorldPoint(2506, 7835, 3));
		assertEquals(BLOOD_FINAL_FIGHT, arena.interiorStop(arena.extend(empty(), Set.of()).chains));
		assertFalse(TripSupplies.regionalPack(equipped, BLOOD_FINAL_FIGHT, arena).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.HALLOWED_FLAIL));

		when(client.getVarbitValue(quest)).thenReturn(174);
		when(client.getVarbitValue(VarbitID.IN_VAMPYRIUM)).thenReturn(0);
		assertTrue(new RegionalRoute(client, equipped, BLOOD_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(BLOOD_FINISH)));
		statuses.put(THE_BLOOD_MOON_RISES, 2);
		var tome = new TripSupplies.Snapshot(List.of(stack(ItemID.MYQ6_XP_TOME)), List.of(), Optional.empty(), false);
		assertTrue(new RegionalRoute(client, tome, BLOOD_FINISH.destination).extend(empty(), Set.of()).chains.contains(List.of(BLOOD_TOME)));
	}
}
