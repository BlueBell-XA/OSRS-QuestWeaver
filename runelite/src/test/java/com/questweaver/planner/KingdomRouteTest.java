package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.QuestState;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import org.junit.jupiter.api.Test;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class KingdomRouteTest
{
	private final Client client = mock(Client.class);
	private final Map<QuestHelperQuest, Integer> statuses = new HashMap<>();

	KingdomRouteTest()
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
	}

	@Test
	void plansAfterThreeRewardHandInsAndRequiresLiveBaseLevelsAfterTheyFinish()
	{
		statuses.put(A_KINGDOM_DIVIDED, 1);
		statuses.put(THE_DEPTHS_OF_DESPAIR, 1);
		statuses.put(THE_QUEEN_OF_THIEVES, 1);
		statuses.put(THE_FORSAKEN_TOWER, 1);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(53);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(51);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(41);
		when(client.getSkillExperience(Skill.AGILITY)).thenReturn(Experience.getXpForLevel(54) - 1500);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(52) - 2000);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(Experience.getXpForLevel(42) - 500);

		var houses = houses();
		var kingdom = new KingdomRoute(client, houses);
		var plan = kingdom.extend(houses.extend(List.of(), Set.of()), Set.of());
		assertEquals(Set.of(DEPTHS_RETURN, QUEEN_HAND_IN, TOWER_REPORT), plan.requires.get(DIV_START));
		var route = CheckpointPlanner.plan(plan.chains, DIV_START.destination, null, 0, 0, false, false, null,
			null, null, houses, kingdom, plan.requires).stops;
		assertEquals(plan.chains.stream().mapToInt(List::size).sum(), route.size());
		for (var prerequisite : plan.requires.get(DIV_START))
		{
			assertTrue(route.indexOf(prerequisite) < route.indexOf(DIV_START));
		}
		var skipped = kingdom.extend(houses.extend(List.of(), Set.of(QUEEN_HAND_IN)), Set.of(QUEEN_HAND_IN));
		assertTrue(skipped.blocked.get(DIV_START).contains("Finish The Queen of Thieves"));

		statuses.replaceAll((quest, state) -> quest == A_KINGDOM_DIVIDED ? state : 2);
		assertTrue(observe(Set.of()).blocked.get(DIV_START).contains("1500 XP after planned rewards"));
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(54);
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(52);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(42);
		assertEquals(DIV_START, observe(Set.of()).chains.get(0).get(0));
	}

	@Test
	void countsMiningRewardsFromBothHouseQuestsAndReportsTheRemainingGap()
	{
		statuses.put(A_KINGDOM_DIVIDED, 1);
		statuses.put(THE_FORSAKEN_TOWER, 1);
		statuses.put(TALE_OF_THE_RIGHTEOUS, 1);
		int mining42 = Experience.getXpForLevel(42);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(40);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(mining42 - 2_150);
		var shortfall = observe(Set.of());
		assertTrue(shortfall.blocked.get(DIV_START).contains("150 XP after planned rewards"));
		assertEquals(List.of(new SkillGap(DIV_START, Skill.MINING, 42, 150)), shortfall.skillGaps);

		when(client.getSkillExperience(Skill.MINING)).thenReturn(mining42 - 2_000);
		var projected = observe(Set.of());
		assertEquals(Set.of(TOWER_REPORT, TALE_FINISH), projected.requires.get(DIV_START));
		assertTrue(projected.skillGaps.isEmpty());
		var skipped = observe(Set.of(TALE_FINISH));
		assertTrue(skipped.blocked.get(DIV_START).contains("Finish Tale of the Righteous"));
		assertTrue(skipped.skillGaps.isEmpty());

		statuses.put(THE_FORSAKEN_TOWER, 2);
		statuses.put(TALE_OF_THE_RIGHTEOUS, 2);
		assertEquals(List.of(new SkillGap(DIV_START, Skill.MINING, 42, 2_000)), observe(Set.of()).skillGaps);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(42);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(mining42);
		var observed = observe(Set.of());
		assertTrue(observed.chains.stream().anyMatch(chain -> chain.get(0) == DIV_START));
		assertTrue(observed.skillGaps.isEmpty());
	}

	@Test
	void recommendsCombatStylesThatCanDamageXamphur()
	{
		var houses = houses();
		var kingdom = new KingdomRoute(client, houses);
		var bag = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false);
		var pack = TripSupplies.kingdomPack(bag, DIV_XAMPHUR, kingdom);
		assertTrue(pack.instructions.stream().anyMatch(line -> line.contains("ranged or melee")));
	}

	@Test
	void resumesAtTheLocalErrandAndKeepsTheFinaleBehindOutstandingReports()
	{
		statuses.put(A_KINGDOM_DIVIDED, 0);
		when(client.getVarbitValue(VarbitID.AKD)).thenReturn(126);
		when(client.getVarbitValue(VarbitID.AKD_ARCEUUS_HELPED)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.AKD_HOSIDIUS_HELPED)).thenReturn(10);
		when(client.getVarbitValue(VarbitID.AKD_LOVAKENGJ_HELPED)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.AKD_PISCARILIUS_HELPED)).thenReturn(8);
		when(client.getVarbitValue(VarbitID.AKD_SHAYZIEN_HELPED)).thenReturn(2);

		var houses = houses();
		var kingdom = new KingdomRoute(client, houses);
		var plan = kingdom.extend(houses.extend(List.of(), Set.of()), Set.of());
		assertEquals(Set.of(DIV_ARCEUUS_REPORT, DIV_LOVA_REPORT, DIV_PISCARILIUS_REPORT, DIV_SHAYZIEN_REPORT),
			plan.requires.get(DIV_CORONATION));
		var insideVinery = new WorldPoint(1898, 9957, 0);
		var route = CheckpointPlanner.plan(plan.chains, insideVinery, null, 0, 0, false, false, DIV_SHIELDING,
			null, null, houses, kingdom, plan.requires).stops;
		assertEquals(DIV_JOURNAL, route.get(0));
		assertEquals(DIV_FINISH, route.get(route.size() - 1));
		var skipped = observe(Set.of(DIV_CHASM));
		assertFalse(skipped.requires.containsKey(DIV_CORONATION));
		assertTrue(skipped.chains.stream().anyMatch(chain -> chain.contains(DIV_SHAYZIEN_REPORT)));
		assertTrue(skipped.chains.stream().noneMatch(chain -> chain.contains(DIV_FINISH)));
	}

	@Test
	void reservesSlotsForRuneStacksAndHonoursTheSpellbookAndEquippedStaff()
	{
		statuses.put(A_KINGDOM_DIVIDED, 0);
		when(client.getVarbitValue(VarbitID.AKD)).thenReturn(60);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(1);
		var kingdom = new KingdomRoute(client, houses());
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.FIRERUNE, 1, false)),
			List.of(new TripSupplies.Stack(ItemID.STAFF_OF_AIR, 1, false)),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.FIRERUNE, 3, false),
				new TripSupplies.Stack(ItemID.CHAOSRUNE, 1, false))), true);
		var pack = TripSupplies.kingdomPack(items, DIV_ICE, kingdom);
		assertTrue(kingdom.needsStandardSpellbook(DIV_ICE));
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.AIRRUNE));
		assertEquals(2, pack.withdrawals.size());
		assertEquals(1, pack.leaveFree);
		when(client.getVarbitValue(VarbitID.SPELLBOOK)).thenReturn(0);
		assertFalse(new KingdomRoute(client, houses()).needsStandardSpellbook(DIV_ICE));
	}

	private HouseRoute houses()
	{
		return new HouseRoute(client, QuestState.FINISHED, null);
	}

	private HouseRoute.Plan observe(Set<LumbridgeTrip.Stop> skipped)
	{
		var houses = houses();
		return new KingdomRoute(client, houses).extend(houses.extend(List.of(), skipped), skipped);
	}
}
