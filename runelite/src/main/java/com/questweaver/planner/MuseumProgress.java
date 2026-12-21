package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.stream.Collectors;
import net.runelite.api.Client;
import net.runelite.api.QuestState;
import net.runelite.api.gameval.VarbitID;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class MuseumProgress
{
	static final int BONE_VOYAGE_KUDOS = 100;

	private static final List<Report> REPORTS = List.of(
		new Report(RUNE_MYSTERIES, VarbitID.VM_RUNES, RETURN_NOTES),
		new Report(DEMON_SLAYER, VarbitID.VM_SILVERLIGHT, DEMON_BANISH),
		new Report(SHIELD_OF_ARRAV_PHOENIX_GANG, VarbitID.VM_SOA, ARRAV_FINISH),
		new Report(PRIEST_IN_PERIL, VarbitID.VM_SALVEKNIGHTS, PIP_REWARD),
		new Report(MERLINS_CRYSTAL, VarbitID.VM_EXCALIBUR, MC_FINISH),
		new Report(THE_GRAND_TREE, VarbitID.VM_GLIDER, GRAND_STONE),
		new Report(MAKING_HISTORY, VarbitID.VM_ARDY, HISTORY_FINISH),
		new Report(A_TAIL_OF_TWO_CATS, VarbitID.VM_ROBERT, TC_FINISH),
		new Report(HAZEEL_CULT, VarbitID.VM_LATHAS, null),
		new Report(OBSERVATORY_QUEST, VarbitID.VM_OBSERVATORY, OBS_FINISH),
		new Report(TEMPLE_OF_IKOV, VarbitID.VM_STAFF_OF_ARMADYL, IKOV_FINISH),
		new Report(DEFENDER_OF_VARROCK, VarbitID.VM_DOV, DOV_FINISH));

	private static final List<Find> FINDS = List.of(
		new Find(VarbitID.VM_DIGSITE_POTTERY, "pottery (22)"),
		new Find(VarbitID.VM_DIGSITE_SYMBOL_OLD, "old symbol (36)"),
		new Find(VarbitID.VM_DIGSITE_SYMBOL_ANC, "ancient symbol (37)"),
		new Find(VarbitID.VM_DIGSITE_COIN_SENN, "ancient coin (44)"),
		new Find(VarbitID.VM_DIGSITE_COIN_SARA, "old coin (45)"));

	final int kudos;
	final int remainingDisplays;
	final boolean quizRewardClaimed;
	final List<String> outstandingFinds;
	final List<Report> unreported;
	final List<Report> readyReports;

	MuseumProgress(Client client, boolean needsVoyage)
	{
		kudos = client.getVarbitValue(VarbitID.VM_KUDOS);
		quizRewardClaimed = client.getVarbitValue(VarbitID.VM_NATHIS_REWARD_GIVEN) != 0;
		int unanswered = 0;
		if (client.getVarbitValue(VarbitID.VM_NATHIS_DISPLAY_ALLDONE) == 0 && !quizRewardClaimed)
		{
			// These fourteen contiguous varbits mark the completed displays, one per creature.
			for (int display = VarbitID.VM_NATHIS_DRAGON_DISPLAY; display <= VarbitID.VM_NATHIS_LEECH_DISPLAY; display++)
			{
				if (client.getVarbitValue(display) == 0) unanswered++;
			}
		}
		remainingDisplays = unanswered;
		boolean needsKudos = needsVoyage && kudos < BONE_VOYAGE_KUDOS;
		outstandingFinds = needsKudos
			? FINDS.stream().filter(find -> client.getVarbitValue(find.flag) == 0).map(find -> find.label)
				.collect(Collectors.toList()) : List.of();
		unreported = needsKudos
			? REPORTS.stream().filter(report -> client.getVarbitValue(report.flag) == 0).collect(Collectors.toList()) : List.of();
		readyReports = unreported.stream().filter(report -> report.quest.getState(client) == QuestState.FINISHED)
			.collect(Collectors.toList());
	}

	static final class Report
	{
		final QuestHelperQuest quest;
		final int flag;
		final Stop finish;

		Report(QuestHelperQuest quest, int flag, Stop finish)
		{
			this.quest = quest;
			this.flag = flag;
			this.finish = finish;
		}
	}

	private static final class Find
	{
		final int flag;
		final String label;

		Find(int flag, String label)
		{
			this.flag = flag;
			this.label = label;
		}
	}
}
