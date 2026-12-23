package com.questweaver;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import java.lang.reflect.Proxy;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import org.junit.jupiter.api.Test;

class ProgressReaderTest
{
	private final Catalogue catalogue = new Catalogue(new Gson());
	private final Map<Integer, Integer> varbits = new HashMap<>();
	private final Map<Integer, Integer> varps = new HashMap<>();
	private final Map<Integer, Integer> inventory = new HashMap<>();
	private final Map<Integer, Integer> bank = new HashMap<>();
	/** Quest list IDs that the game reports as finished. Every other quest is not started. */
	private final Map<Integer, Integer> status = new HashMap<>();
	private boolean members = true;
	private final int[] stack = new int[1];

	private Progress read()
	{
		var items = (ItemContainer) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{ItemContainer.class},
			(proxy, method, args) -> method.getName().equals("count") ? inventory.getOrDefault((Integer) args[0], 0)
				: method.getName().equals("getItems") ? inventory.entrySet().stream().map(e -> new Item(e.getKey(), e.getValue())).toArray(Item[]::new) : null);
		var client = (Client) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{Client.class}, (proxy, method, args) -> {
			switch (method.getName())
			{
				case "getVarbitValue": return varbits.getOrDefault((Integer) args[0], 0);
				case "getVarpValue": return varps.getOrDefault((Integer) args[0], 0);
				case "runScript":
					stack[0] = status.getOrDefault((Integer) ((Object[]) args[0])[1], 1);
					return null;
				case "getIntStack": return stack;
				case "getSkillExperience": return 0;
				case "getWorldType": return members ? EnumSet.of(WorldType.MEMBERS) : EnumSet.noneOf(WorldType.class);
				case "getItemContainer": return (Integer) args[0] == InventoryID.INV ? items : null;
				default: return null;
			}
		});
		return new ProgressReader(client, catalogue, new Memory()).read(bank);
	}

	private Lamp lamp(String name)
	{
		return catalogue.lamps.stream().filter(lamp -> lamp.name.equals(name)).findFirst().orElseThrow();
	}

	private void finish(String quest)
	{
		status.put(catalogue.quest(quest).script, 2);
	}

	@Test
	void aLampThatStaysInTheInventoryCountsOnlyUntilUsed()
	{
		inventory.put(ItemID.COWBOSS_REWARD_LAMP, 1);
		assertFalse(read().getHeld().containsKey(lamp("Gillie’s combat lamp")), "needs the quest finished");
		finish("THE_IDES_OF_MILK");
		assertEquals(1, read().getHeld().get(lamp("Gillie’s combat lamp")));
		varbits.put(VarbitID.COWBOSS_REWARD_LAMP, 1);
		assertFalse(read().getHeld().containsKey(lamp("Gillie’s combat lamp")));
	}

	@Test
	void theGraveyardLampHasTwoUses()
	{
		inventory.put(ItemID.GRAVEYARD_REWARD_LAMP, 1);
		assertEquals(1, read().getHeld().get(lamp("salt-crusted lamp")));
		inventory.put(ItemID.GRAVEYARD_REWARD_LAMP, 2);
		varbits.put(VarbitID.GRAVEYARD_REWARD_LAMPS, 1);
		assertEquals(1, read().getHeld().get(lamp("salt-crusted lamp")));
	}

	@Test
	void tomesCountTheirChaptersAndDialogueChoicesCountWhatIsLeft()
	{
		inventory.put(ItemID.MYQ3_XP_TOME_3, 1);
		inventory.put(ItemID.MYQ3_XP_TOME_1, 1);
		assertEquals(3, read().getHeld().get(lamp("Darkness of Hallowvale tome")), "at most three chapters");
		var legends = catalogue.quest("LEGENDS_QUEST");
		status.put(legends.script, 0);
		varps.put(legends.varp, 55);
		assertEquals(3, read().getHeld().get(lamp("Legends’ Quest reward")));
		assertEquals(55, read().getStarted().get(legends));
	}

	@Test
	void membersRewardsDoNotCountOnAFreeWorld()
	{
		inventory.put(ItemID.DREAM_LANTERN, 1);
		inventory.put(ItemID.MBA_LAMP, 2);
		members = false;
		var held = read().getHeld();
		assertFalse(held.containsKey(lamp("dreamy lamp")));
		assertEquals(2, held.get(lamp("Mudfoot combat lamp")));
	}

	/** Starts the step's quest at the first progress value where the check counts. */
	private Step.Check start(Step step, Step.Check check)
	{
		status.put(step.quest.script, 0);
		int value = Math.max(1, check.from);
		if (step.quest.varbit >= 0) varbits.put(step.quest.varbit, value);
		else varps.put(step.quest.varp, value);
		return check;
	}

	private Step first(java.util.function.Predicate<Step.Check> kind)
	{
		return catalogue.steps.stream().filter(step -> step.quest.script >= 0 && step.done.stream().anyMatch(kind)
			&& step.done.stream().filter(kind).anyMatch(check -> Math.max(1, check.from) <= step.last)).findFirst().orElseThrow();
	}

	@Test
	void aGameValueCanShowAStepIsDone()
	{
		java.util.function.Predicate<Step.Check> kind = check -> check.varbit != null && check.ge != null;
		Step step = first(kind);
		var check = start(step, step.done.stream().filter(kind).filter(c -> Math.max(1, c.from) <= step.last).findFirst().orElseThrow());
		assertFalse(read().getChecked().contains(step));
		varbits.put(check.varbit, check.ge);
		assertTrue(read().getChecked().contains(step));
		assertTrue(read().done(step));
		assertFalse(read().passed(step), "a check does not move the quest on");
	}

	@Test
	void anItemInTheBankCanShowAStepIsDone()
	{
		java.util.function.Predicate<Step.Check> kind = check -> check.item != null && check.where == null;
		Step step = first(kind);
		var check = start(step, step.done.stream().filter(kind).filter(c -> Math.max(1, c.from) <= step.last).findFirst().orElseThrow());
		assertFalse(read().getChecked().contains(step));
		bank.put(check.item, check.min);
		assertTrue(read().getChecked().contains(step));
	}

	@Test
	void carriedItemsAndTheBankAreReported()
	{
		inventory.put(ItemID.BALL_OF_WOOL, 20);
		bank.put(ItemID.SHEARS, 1);
		var progress = read();
		assertEquals(20, progress.getCarried().get(ItemID.BALL_OF_WOOL));
		assertEquals(1, progress.getBanked().get(ItemID.SHEARS));
		var fred = catalogue.step("HELP_FRED");
		assertTrue(fred.bring.stream().anyMatch(item -> item.item == ItemID.BALL_OF_WOOL && item.qty == 20));
	}

	@Test
	void sheepShearerFollowsItsQuestHelperGuide()
	{
		var quest = catalogue.quest("SHEEP_SHEARER");
		status.put(quest.script, 0);
		varps.put(quest.varp, 1);
		java.util.function.Supplier<String> now = () -> {
			var position = read().getGuides().get(quest);
			return quest.guide.get(position.get(0)).parts.get(position.get(1)).text;
		};
		assertTrue(now.get().startsWith("Pickup the shears"), now.get());
		inventory.put(ItemID.SHEARS, 1);
		assertTrue(now.get().startsWith("Shear sheep"), now.get());
		inventory.put(ItemID.WOOL, 20);
		assertTrue(now.get().startsWith("Climb the staircase"), now.get());
		inventory.remove(ItemID.WOOL);
		inventory.put(ItemID.BALL_OF_WOOL, 20);
		assertTrue(now.get().startsWith("Bring Fred"), now.get());
		var fred = catalogue.step("HELP_FRED");
		assertNotNull(fred.guide, "our step is linked to the guide's hand-in");
		assertFalse(read().done(fred));
	}

	@Test
	void questsWithoutAScriptUseTheirProgressValue()
	{
		var part = catalogue.quest("RECIPE_FOR_DISASTER_DWARF");
		varbits.put(part.varbit, part.done - 1);
		assertTrue(read().getStarted().containsKey(part));
		varbits.put(part.varbit, part.done);
		assertTrue(read().getFinished().contains(part));
	}
}
