package com.questweaver;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import org.junit.jupiter.api.Test;

class RouteTest
{
	private static final Catalogue CATALOGUE = new Catalogue(new Gson());
	private static final RouteSearch SEARCH = new RouteSearch(CATALOGUE, new Travel(CATALOGUE));

	static Progress account(int level, Map<Quest, Integer> started, Set<Quest> finished)
	{
		var xp = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : Skill.values()) xp.put(skill, Experience.getXpForLevel(skill == Skill.HITPOINTS ? Math.max(10, level) : level));
		int points = finished.stream().mapToInt(quest -> quest.points).sum();
		return new Progress(started, finished, xp, points, 357, true, false, Map.of(), Set.of(), Map.of(), Map.of(), Map.of());
	}

	private static List<Step> route(Itinerary itinerary)
	{
		return SEARCH.solve(itinerary, RouteSearch.locate(CATALOGUE, 3222, 3218, 0), null, () -> false);
	}

	@Test
	void everyReferenceInTheDataResolves()
	{
		for (Quest quest : CATALOGUE.quests)
		{
			assertTrue(quest.varbit >= 0 || quest.varp >= 0, quest.id);
			assertTrue(quest.script >= 0 || quest.done > 0, quest.id);
			quest.after.forEach(id -> assertNotNull(CATALOGUE.quest(id), id));
			if (quest.finish != null) assertEquals(quest, CATALOGUE.step(quest.finish).quest);
		}
		for (Step step : CATALOGUE.steps)
		{
			step.after.forEach(id -> assertNotNull(CATALOGUE.step(id), id));
			for (int[] place : step.path) assertTrue((place.length == 4 || place.length == 6) && place[3] < CATALOGUE.regions, step.id);
			assertFalse(step.title.isEmpty() || step.text.isEmpty() || step.place.isEmpty(), step.id);
			for (Step.Check check : step.done)
			{
				checkShape(check, step.id);
				assertTrue(check.from <= step.last, step.id + " check starts after the step ends");
			}
			if (step.guide != null)
			{
				assertNotNull(step.quest.guide, step.id);
				assertTrue(step.guide[1] < step.quest.guide.get(step.guide[0]).parts.size(), step.id);
			}
		}
		for (Quest quest : CATALOGUE.quests)
		{
			if (quest.guide == null) continue;
			for (var block : quest.guide)
				for (var part : block.parts)
					if (part.when != null) checkShape(part.when, quest.id);
		}
		CATALOGUE.links.stream().filter(link -> link.need != null).forEach(link -> assertNotNull(CATALOGUE.step(link.need), link.name));
		assertEquals(357, CATALOGUE.quests.stream().mapToInt(quest -> quest.points).sum());
	}

	/** Exactly one kind of check, with one test for a game value, and areas the right way round. */
	private static void checkShape(Step.Check check, String where)
	{
		Object[] kinds = {check.varbit, check.varp, check.item, check.area, check.all, check.any, check.not, check.of, check.npc,
			check.talking, check.object, check.ground, check.widget, check.dialog, check.chat, check.instance, check.loaded};
		assertEquals(1, java.util.Arrays.stream(kinds).filter(java.util.Objects::nonNull).count(), where);
		Object[] tests = {check.ge, check.eq, check.bit, check.in, check.gt, check.lt, check.le, check.ne};
		boolean value = check.varbit != null || check.varp != null || check.of != null;
		assertEquals(value ? 1 : 0, java.util.Arrays.stream(tests).filter(java.util.Objects::nonNull).count(), where);
		for (int[] area : new int[][]{check.area, check.within})
			assertTrue(area == null || (area.length == 5 || area.length == 6) && area[0] <= area[2] && area[1] <= area[3], where);
		var parts = check.all != null ? check.all : check.any != null ? check.any : check.of != null ? check.of : java.util.List.<Step.Check>of();
		for (var part : parts) checkShape(part, where);
		if (check.not != null) checkShape(check.not, where);
	}

	@Test
	void aMaxedAccountCanReachEveryQuest()
	{
		var itinerary = new Itinerary(CATALOGUE, account(99, Map.of(), Set.of(CATALOGUE.quest("LEARNING_THE_ROPES"))), Set.of());
		assertEquals(Map.of(), itinerary.locked);
		assertEquals(CATALOGUE.steps.size(), route(itinerary).size());
	}

	/** Plays each route from start to end and checks that nothing comes before what it needs. */
	@Test
	void routesNeverAskForAQuestTheAccountCannotDoYet()
	{
		var random = new Random(3);
		for (int round = 0; round < 20; round++)
		{
			int level = 1 + random.nextInt(80);
			var finished = new HashSet<Quest>(Set.of(CATALOGUE.quest("LEARNING_THE_ROPES")));
			for (Quest quest : CATALOGUE.quests)
				if (random.nextInt(4) == 0 && finished.containsAll(CATALOGUE.prerequisites(quest))) finished.add(quest);
			var progress = account(level, Map.of(), finished);
			replay(progress, route(new Itinerary(CATALOGUE, progress, Set.of())));
		}
	}

	private static void replay(Progress progress, List<Step> route)
	{
		assertEquals(route.size(), new HashSet<>(route).size());
		var xp = new HashMap<>(progress.getExperience());
		var finished = new HashSet<>(progress.getFinished());
		var seen = new HashSet<Step>();
		int points = progress.getQuestPoints();
		for (Step step : route)
		{
			Quest quest = step.quest;
			for (String id : step.after)
				assertTrue(seen.contains(CATALOGUE.step(id)) || finished.contains(CATALOGUE.step(id).quest), step + " before " + id);
			quest.start.forEach((skill, level) -> assertTrue(Experience.getLevelForXp(xp.get(skill)) >= level, step + " " + skill));
			step.levels.forEach((skill, level) -> assertTrue(Experience.getLevelForXp(xp.get(skill)) >= level, step + " " + skill));
			assertTrue(points >= quest.needPoints, step.id);
			seen.add(step);
			if (!step.id.equals(quest.finish)) continue;
			quest.levels.forEach((skill, level) -> assertTrue(Experience.getLevelForXp(xp.get(skill)) >= level, quest + " " + skill));
			for (Quest before : CATALOGUE.prerequisites(quest)) assertTrue(finished.contains(before), quest + " before " + before);
			for (var lane : CATALOGUE.lanes)
				if (lane.contains(step)) assertTrue(seen.containsAll(lane.subList(0, lane.indexOf(step))), quest + " finishes early");
			quest.xp.forEach((skill, amount) -> xp.merge(skill, amount, Integer::sum));
			points += quest.points;
			finished.add(quest);
		}
	}

	@Test
	void progressRemovesStepsTheGameHasPassed()
	{
		for (var lane : CATALOGUE.lanes)
		{
			Quest quest = lane.get(0).quest;
			var stages = lane.stream().map(step -> step.last).filter(last -> last != Integer.MAX_VALUE && last >= 0).distinct().collect(Collectors.toList());
			var left = new ArrayList<Integer>();
			for (int stage : stages)
			{
				var progress = account(99, Map.of(quest, stage), Set.of());
				left.add((int) lane.stream().filter(step -> !progress.done(step)).count());
			}
			assertEquals(left.stream().sorted((a, b) -> b - a).collect(Collectors.toList()), left, quest.id);
		}
	}

	@Test
	void tickedStepsLeaveTheRouteAndFreePlayersSeeFreeQuests()
	{
		var progress = account(1, Map.of(), Set.of());
		var step = CATALOGUE.step("MEET_COOK");
		assertTrue(route(new Itinerary(CATALOGUE, progress, Set.of())).contains(step));
		assertFalse(route(new Itinerary(CATALOGUE, progress, Set.of(step.id))).contains(step));
		var free = new Progress(Map.of(), Set.of(), progress.getExperience(), 0, 357, false, false, Map.of(), Set.of(), Map.of(), Map.of(), Map.of());
		var route = route(new Itinerary(CATALOGUE, free, Set.of()));
		assertFalse(route.isEmpty());
		assertTrue(route.stream().allMatch(stop -> stop.quest.free));
	}
}
