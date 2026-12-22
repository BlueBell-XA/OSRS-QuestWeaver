package com.questhelper.helpers;

import com.questhelper.QuestHelperConfig;
import com.questhelper.config.SkillFiltering;
import com.questhelper.MockedTest;
import com.questhelper.collections.ItemCollections;
import com.questhelper.managers.QuestContainerManager;
import com.questhelper.questhelpers.BasicQuestHelper;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.requirements.item.ItemRequirement;
import com.questhelper.requirements.npc.DialogRequirement;
import com.questhelper.steps.ConditionalStep;
import com.questhelper.steps.QuestStep;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Item;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** Covers fixes for problems reported against Quest Helper that also affected the guides we inherited from it. */
class OpenIssueRegressionTest extends MockedTest
{
	private BasicQuestHelper helper;
	private Map<Integer, QuestStep> steps;

	@AfterEach
	void clearItems()
	{
		QuestContainerManager.clear();
	}

	@Test
	void heartOfDarknessCanNameEachSuspectAsTheTraitor()
	{
		load(QuestHelperQuest.THE_HEART_OF_DARKNESS);
		var suspects = List.of("Tenoch", "Silia", "Adrius", "Eleuia");
		for (var suspect : suspects)
		{
			var guilty = (DialogRequirement) field(suspect.toLowerCase() + "Guilty");
			for (var other : suspects)
			{
				if (!other.equals(suspect)) guilty.validateCondition(dialogue(other, "I worship Mictl."));
			}
			assertFalse(guilty.check(client), suspect + " must not be blamed for what someone else said");
			guilty.validateCondition(dialogue(suspect, "I worship Mictl."));
			assertTrue(guilty.check(client), suspect);
		}
	}

	@Test
	void deviousMindsSendsThePlayerToTheHighPriestOnceThePouchIsUsed()
	{
		load(QuestHelperQuest.DEVIOUS_MINDS);
		assertActive("talkToEntranaMonk", 40);
		carry(ItemID.DEVIOUS_GLOWINGPOUCH);
		assertActive("teleToAbyss", 40);
	}

	@Test
	void dragonSlayerNeverAsksForASecondVoyage()
	{
		load(QuestHelperQuest.DRAGON_SLAYER_I);
		assertActive("goDownIntoKaramjaVolcano", 8);
	}

	@Test
	void icthlarinKeepsPointingAtTheLakeOutsideTheCity()
	{
		load(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER);
		when(client.getVarbitValue(VarbitID.ICS_METEMBALMER)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.ICS_GOTLINEN)).thenReturn(1);
		carry(ItemID.BUCKET_EMPTY);
		assertActive("fillBucketWithWater", 15);
		carry(ItemID.ICS_LITTLE_SALTWATERBUCKET);
		assertActive("enterRockWithItems", 15);
	}

	@Test
	void atFirstLightMovesOnOnceTheTrimmedFurIsCarried()
	{
		load(QuestHelperQuest.AT_FIRST_LIGHT);
		carry(ItemID.AFL_FUR_PREPPED);
		assertActive("returnToFoxAfterTrim", 8);
	}

	@Test
	void sleepingGiantsStopsListingMaterialsOnceTheRepairsAreDone()
	{
		load(QuestHelperQuest.SLEEPING_GIANTS);
		var logs = (ItemRequirement) field("oakLogs");
		assertTrue(logs.shouldDisplayText(client));
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_REPAIR_POLISH)).thenReturn(2);
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_REPAIR_GRIND)).thenReturn(2);
		assertTrue(logs.shouldDisplayText(client), "The hammer still has to be repaired");
		when(client.getVarbitValue(VarbitID.SLEEPING_GIANTS_REPAIR_HAMMER)).thenReturn(2);
		assertFalse(logs.shouldDisplayText(client));
	}

	@Test
	void hidingDefenceQuestsKeepsKaramjaMediumAndHidesLumbridgeElite()
	{
		when(configManager.getConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "skillfilterDefence")).thenReturn("true");
		for (var quest : QuestHelperQuest.values()) injector.injectMembers(quest.getQuestHelper());
		for (var diary : List.of(QuestHelperQuest.KARAMJA_MEDIUM, QuestHelperQuest.LUMBRIDGE_ELITE))
		{
			diary.getQuestHelper().init();
		}
		assertTrue(SkillFiltering.passesSkillFilter(QuestHelperQuest.KARAMJA_MEDIUM.getQuestHelper()));
		assertFalse(SkillFiltering.passesSkillFilter(QuestHelperQuest.LUMBRIDGE_ELITE.getQuestHelper()));
	}

	@Test
	void itemListsMatchTheGame()
	{
		assertTrue(ItemCollections.KERIS.getItems().contains(ItemID.KERIS_PARTISAN_BREACH));
		assertTrue(ItemCollections.FIRELIGHTING_BOWS.getItems().contains(ItemID.SHORTBOW));
		assertFalse(ItemCollections.FIRELIGHTING_BOWS.getItems().contains(ItemID.DARKBOW));
		assertTrue(ItemCollections.BOWS.getItems().contains(ItemID.DARKBOW));
	}

	private void load(QuestHelperQuest quest)
	{
		QuestContainerManager.clear();
		helper = (BasicQuestHelper) quest.getQuestHelper();
		helper.uninitializeRequirements();
		helper.setQuest(quest);
		injector.injectMembers(helper);
		helper.setInjector(injector);
		helper.setQuestHelperPlugin(questHelperPlugin);
		helper.setConfig(questHelperConfig);
		steps = helper.loadSteps();
		try
		{
			var instantiate = QuestHelper.class.getDeclaredMethod("instantiateSteps", Collection.class);
			instantiate.setAccessible(true);
			instantiate.invoke(helper, steps.values());
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}

	private Object field(String name)
	{
		try
		{
			var field = helper.getClass().getDeclaredField(name);
			field.setAccessible(true);
			return field.get(helper);
		}
		catch (ReflectiveOperationException e)
		{
			throw new AssertionError(e);
		}
	}

	private void assertActive(String expected, int stage)
	{
		var step = (ConditionalStep) steps.get(stage);
		step.startUp();
		var active = step.getActiveStep();
		step.shutDown();
		assertSame(field(expected), active, () -> "Showing: " + active.getText());
	}

	private static void carry(int... ids)
	{
		QuestContainerManager.getInventoryData().update(
			Arrays.stream(ids).mapToObj(id -> new Item(id, 1)).toArray(Item[]::new));
	}

	private static ChatMessage dialogue(String speaker, String text)
	{
		return new ChatMessage(null, ChatMessageType.DIALOG, "", speaker + "|" + text, "", 0);
	}
}
