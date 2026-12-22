package com.questweaver;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import org.junit.jupiter.api.Test;

class PlannerTest
{
	private final Catalogue catalogue = new Catalogue(new Gson());
	private final Planner planner = new Planner(catalogue);

	private Planner.Result plan(Progress progress, Set<String> ticked, Set<Skill> starred) throws Exception
	{
		var result = new CompletableFuture<Planner.Result>();
		planner.plan(progress, new int[]{3222, 3218, 0}, Set.copyOf(ticked), starred, false, result::complete);
		return result.get(30, TimeUnit.SECONDS);
	}

	@Test
	void theRestOfTheRouteStaysPutWhileThePlayerFollowsIt() throws Exception
	{
		var progress = RouteTest.account(40, Map.of(), Set.of());
		var ticked = new LinkedHashSet<String>();
		var before = plan(progress, ticked, Set.of()).getRoute();
		for (int i = 0; i < 20; i++)
		{
			ticked.add(before.get(i).id);
			assertEquals(before.subList(i + 1, before.size()), plan(progress, ticked, Set.of()).getRoute());
		}
	}

	@Test
	void aStarSendsRewardXpToThatSkillFirst() throws Exception
	{
		var progress = RouteTest.account(50, Map.of(), Set.of());
		var starred = plan(progress, Set.of(), Set.of(Skill.FIREMAKING)).getRewards();
		var plain = plan(progress, Set.of(), Set.of()).getRewards();
		assertEquals(Skill.FIREMAKING, starred.getNeeds().get(0).getSkill());
		int without = plain.getNeeds().stream().filter(need -> need.getSkill() == Skill.FIREMAKING).findFirst().orElseThrow().getTrainingXp();
		assertTrue(starred.getNeeds().get(0).getTrainingXp() < without);
	}

	@Test
	void aLampInHandGetsAdvice() throws Exception
	{
		var base = RouteTest.account(50, Map.of(), Set.of());
		Lamp lamp = catalogue.lamps.stream().filter(held -> held.name.equals("King’s Ransom lamp")).findFirst().orElseThrow();
		var progress = new Progress(Map.of(), Set.of(), base.getExperience(), 0, 357, true, Map.of(lamp, 1), Set.of());
		var ready = plan(progress, Set.of(), Set.of()).getRewards().getReady();
		assertEquals(1, ready.size());
		assertEquals(1, ready.get(0).count());
		assertTrue(Experience.getLevelForXp(base.getExperience().get(Skill.MAGIC)) >= lamp.level);
	}
}
