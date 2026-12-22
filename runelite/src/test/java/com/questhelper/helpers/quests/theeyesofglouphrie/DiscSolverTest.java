package com.questhelper.helpers.quests.theeyesofglouphrie;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscSolverTest
{
	@Test
	void valuesFollowColourTimesSides()
	{
		assertEquals(1, DiscSolver.value(DiscSolver.FIRST_ID), "Red circle");
		assertEquals(12, DiscSolver.value(DiscSolver.idFor(3, 1)), "Green triangle");
		assertEquals(35, DiscSolver.value(DiscSolver.LAST_ID), "Violet pentagon");
	}

	@Test
	void everyExchangePaysOutTheFullValueWithChancesAddingUpToOne()
	{
		for (int total = 1; total <= DiscSolver.MAX_EXCHANGE_VALUE; total++)
		{
			double chance = 0;
			for (var outcome : DiscSolver.exchange(total).entrySet())
			{
				assertEquals(total, outcome.getKey().stream().mapToInt(DiscSolver::value).sum(), "Total " + total);
				assertTrue(outcome.getKey().stream().allMatch(DiscSolver::isDisc));
				chance += outcome.getValue();
			}
			assertEquals(1.0, chance, 1e-9, "Total " + total);
		}
	}

	@Test
	void smallExchangesAreFixed()
	{
		assertEquals(List.of(DiscSolver.idFor(3, 0)), DiscSolver.exchange(4).keySet().iterator().next(), "Green circle");
		assertEquals(List.of(DiscSolver.idFor(0, 1)), DiscSolver.exchange(3).keySet().iterator().next(), "Red triangle");
	}
}
