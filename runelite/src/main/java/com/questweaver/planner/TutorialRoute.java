package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.QuestState;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** A read-only handoff to the game's Tutorial Island controls, hints and account choices. */
public final class TutorialRoute
{
	private static final Set<Integer> ISLAND_REGIONS = Set.of(12336, 12335, 12592, 12080, 12079, 12436);
	private static final int[] HINT_LABELS = {
		InterfaceID.TutorialOverlay.HINT_TEXT_1, InterfaceID.TutorialOverlay.HINT_TEXT_2,
		InterfaceID.TutorialOverlay.HINT_TEXT_3, InterfaceID.TutorialOverlay.HINT_TEXT_4
	};
	public static final List<Stop> LESSONS = List.of(TUTORIAL_BASICS, TUTORIAL_SURVIVAL, TUTORIAL_COOKING,
		TUTORIAL_JOURNAL, TUTORIAL_MINING, TUTORIAL_COMBAT, TUTORIAL_BANK, TUTORIAL_PRAYER, TUTORIAL_MAGIC,
		TUTORIAL_DEPART, TUTORIAL_GROUP, TUTORIAL_RESUME);

	private TutorialRoute() {}

	public static Stop observe(Client client, Stop previous)
	{
		var player = client.getLocalPlayer();
		if (player == null || player.getWorldLocation() == null)
		{
			return null;
		}
		var npc = client.getHintArrowNpc();
		Stop tutor = npc == null ? null : lessonForTutor(npc.getId());
		boolean onIsland = ISLAND_REGIONS.contains(player.getWorldLocation().getRegionID());
		boolean setup = visible(client.getWidget(InterfaceID.PlayerDesign.UNIVERSE))
			|| visible(client.getWidget(InterfaceID.TutorialPlayerExperience.MAIN));
		boolean nativeHint = visible(client.getWidget(InterfaceID.TutorialOverlay.HINT_LAYER));
		if (!onIsland && tutor == null && !nativeHint)
		{
			return null;
		}
		Stop hint = lessonForHint(readHint(client));
		if (QuestHelperQuest.LEARNING_THE_ROPES.getState(client) == QuestState.FINISHED)
		{
			// Other quests can revisit the island. A live tutorial cue or an ongoing tutorial
			// session distinguishes the initial departure from a later visit.
			if (!onIsland && tutor == null || !setup && !nativeHint && hint == null && tutor == null && previous == null)
			{
				return null;
			}
			return client.getAccountType().isGroupIronman() ? TUTORIAL_GROUP : TUTORIAL_DEPART;
		}
		if (setup) return TUTORIAL_BASICS;
		if (hint != null) return hint;
		if (tutor != null) return tutor;
		return onIsland && previous != null ? previous : TUTORIAL_RESUME;
	}

	private static String readHint(Client client)
	{
		var text = new StringBuilder();
		for (int id : HINT_LABELS)
		{
			Widget widget = client.getWidget(id);
			if (visible(widget) && widget.getText() != null)
			{
				text.append(' ').append(Text.removeTags(widget.getText()));
			}
		}
		return text.toString().toLowerCase(Locale.ROOT);
	}

	private static boolean visible(Widget widget)
	{
		return widget != null && !widget.isHidden();
	}

	private static Stop lessonForTutor(int id)
	{
		switch (id)
		{
			case NpcID.NEWBIE_BASICS_INSTRUCTOR: case NpcID.TUT2_BASICS_TUTOR: return TUTORIAL_BASICS;
			case NpcID.NEWBIE_SURVIVAL_INSTRUCTOR: case NpcID.TUT2_SURVIVAL_TUTOR:
			case NpcID._0_48_48_NEWBIEFISHING: case NpcID._0_26_95_TUT2_FISHING: return TUTORIAL_SURVIVAL;
			case NpcID.NEWBIE_COOK_INSTRUCTOR: return TUTORIAL_COOKING;
			case NpcID.NEWBIE_QUEST_INSTRUCTOR: case NpcID.TUT2_QUEST_TUTOR: return TUTORIAL_JOURNAL;
			case NpcID.NEWBIE_MINING_INSTRUCTOR: case NpcID.TUT2_MINING_TUTOR: return TUTORIAL_MINING;
			case NpcID.NEWBIE_COMBAT_INSTRUCTOR: case NpcID.TUT2_COMBAT_TUTOR: case NpcID.TUT2_GIANTRAT:
			case NpcID.NEWBIEGIANTRAT: case NpcID.NEWBIEGIANTRAT2: case NpcID.NEWBIEGIANTRAT3: return TUTORIAL_COMBAT;
			case NpcID.NEWBIE_ACCOUNT_INSTRUCTOR: case NpcID.TUT2_BANK_TUTOR: return TUTORIAL_BANK;
			case NpcID.TUT2_PRAYER_TUTOR: return TUTORIAL_PRAYER;
			case NpcID.NEWBIE_MAGIC_INSTRUCTOR: case NpcID.TUT2_MAGIC_TUTOR:
			case NpcID.NEWBIECHICKEN: case NpcID.TUT2_CHICKEN: return TUTORIAL_MAGIC;
			case NpcID.IRONMAN_TUTOR_2_VISIBLE: case NpcID.TUT2_IRONMAN_TUTOR: return TUTORIAL_DEPART;
			case NpcID.IRONMAN_TUTOR_NODE: case NpcID.GIM_TUTOR_SHARED_STORAGE: return TUTORIAL_GROUP;
			default: return null;
		}
	}

	private static Stop lessonForHint(String hint)
	{
		if (hint.contains("lumbridge home teleport") || hint.contains("ironman tutor")) return TUTORIAL_DEPART;
		if (hint.contains("gielinor guide") || hint.contains("settings menu")) return TUTORIAL_BASICS;
		if (hint.contains("survival expert") || hint.contains("shrimp") || hint.contains("tinderbox")) return TUTORIAL_SURVIVAL;
		if (hint.contains("master chef") || hint.contains("bread") || hint.contains("cooking range")) return TUTORIAL_COOKING;
		if (hint.contains("quest guide") || hint.contains("quest journal") || hint.contains("quest list")) return TUTORIAL_JOURNAL;
		if (hint.contains("mining instructor") || hint.contains("copper ore") || hint.contains("tin ore")
			|| hint.contains("bronze bar") || hint.contains("anvil")) return TUTORIAL_MINING;
		if (hint.contains("combat instructor") || hint.contains("giant rat") || hint.contains("shortbow")) return TUTORIAL_COMBAT;
		if (hint.contains("account guide") || hint.contains("bank booth") || hint.contains("poll booth")) return TUTORIAL_BANK;
		if (hint.contains("brother brace") || hint.contains("prayer interface") || hint.contains("prayer tab")) return TUTORIAL_PRAYER;
		if (hint.contains("magic instructor") || hint.contains("wind strike") || hint.contains("spellbook")) return TUTORIAL_MAGIC;
		return null;
	}

	static List<Stop> remaining(Stop current)
	{
		if (current == TUTORIAL_RESUME || current == TUTORIAL_GROUP) return List.of(current);
		return LESSONS.subList(LESSONS.indexOf(current), LESSONS.indexOf(TUTORIAL_GROUP));
	}
}
