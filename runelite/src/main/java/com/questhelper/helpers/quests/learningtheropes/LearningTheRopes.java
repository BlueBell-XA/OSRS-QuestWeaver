package com.questhelper.helpers.quests.learningtheropes;

import com.questhelper.questhelpers.BasicQuestHelper;
import com.questhelper.rewards.QuestPointReward;
import com.questhelper.steps.DetailedQuestStep;
import com.questhelper.steps.QuestStep;
import com.questweaver.planner.LumbridgeTrip.Stop;
import com.questweaver.planner.TutorialRoute;
import java.util.LinkedHashMap;
import java.util.Map;

/** Provides an embedded outline while the game's tutorial owns the actual highlights. */
public final class LearningTheRopes extends BasicQuestHelper
{
	private Stop lesson;

	@Override
	protected void setupRequirements()
	{
		// The tutorial supplies its own tools, ingredients and equipment.
	}

	@Override
	public int getVar()
	{
		var observed = TutorialRoute.observe(client, lesson == Stop.TUTORIAL_RESUME ? null : lesson);
		lesson = observed == null ? Stop.TUTORIAL_RESUME : observed;
		return TutorialRoute.LESSONS.indexOf(lesson);
	}

	@Override
	public Map<Integer, QuestStep> loadSteps()
	{
		var steps = new LinkedHashMap<Integer, QuestStep>();
		for (int i = 0; i < TutorialRoute.LESSONS.size(); i++)
		{
			steps.put(i, new DetailedQuestStep(this, TutorialRoute.LESSONS.get(i).instruction));
		}
		return steps;
	}

	@Override
	public void shutDown()
	{
		lesson = null;
		super.shutDown();
	}

	@Override
	public QuestPointReward getQuestPointReward()
	{
		return new QuestPointReward(1);
	}
}
