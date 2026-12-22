package com.questweaver.planner;

import com.questhelper.managers.QuestManager;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.TripSupplies.Action;
import com.questweaver.planner.TripSupplies.Entry;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.IMP_CATCHER;
import static com.questhelper.questinfo.QuestHelperQuest.SHEEP_SHEARER;
import static com.questhelper.questinfo.QuestHelperQuest.THE_CORSAIR_CURSE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Drives the client adapter from a synthetic near-Cape account. The scenario owns the game rules and
 * mutations. A planner recommendation cannot itself award XP, provide items, move the player or finish a quest.
 */
class CapeRouteReplayTest
{
	private static final int MAX_POINTS = 357;
	private static final int CAPE_PRICE = 99_000;
	private static final int ORDINARY_BEAD_PRICE = 1_200; // Deterministic fixture price, not a live quote.
	private static final List<Integer> BEADS = List.of(ItemID.BLACK_BEAD, ItemID.RED_BEAD, ItemID.WHITE_BEAD, ItemID.YELLOW_BEAD);
	private static final WorldPoint SHIP = new WorldPoint(2578, 2839, 0);
	private static final WorldPoint COVE_BANK = new WorldPoint(2569, 2865, 0);
	private static final WorldPoint RIMMINGTON = new WorldPoint(2910, 3226, 0);
	private static final WorldPoint EXCHANGE = new WorldPoint(3164, 3487, 0);
	private static final WorldPoint FALADOR_IMPS = new WorldPoint(3011, 3318, 0);
	private static final WorldPoint FRED = new WorldPoint(3190, 3273, 0);
	private static final WorldPoint MIZGOG = new WorldPoint(3103, 3163, 2);
	private static final WorldPoint BANK = new WorldPoint(3092, 3245, 0);
	private static final WorldPoint WISE_OLD_MAN = new WorldPoint(3088, 3253, 0);

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void nearCapeFinishesThreeRealQuestTailsAndObtainsTheCape(AccountType account) throws Exception
	{
		var game = new Scenario(account, directory);
		var plan = game.observe();
		assertEquals(THE_CORSAIR_CURSE, plan.getCurrent().getQuest());
		assertEquals("Corsair ship", plan.getCurrent().getLocation());
		assertEquals(MAX_POINTS - 4, game.points);
		game.finishCorsair();

		for (int actions = 0; !game.quests.isEmpty() && actions < 8; actions++)
		{
			plan = game.observe();
			assertNotNull(plan.getCurrent(), "A required quest is still incomplete");
			var quest = plan.getCurrent().getQuest();
			if (quest == SHEEP_SHEARER)
			{
				game.walkTo(BANK);
				game.openBank();
				var bankPlan = game.observe();
				assertEquals(SHEEP_SHEARER, bankPlan.getCurrent().getQuest());
				game.withdraw(bankPlan.getPacking().getPack(), ItemID.BALL_OF_WOOL, 2);
				game.bankOpen = false;
				game.walkTo(FRED);
				game.deliverWool();
			}
			else if (quest == IMP_CATCHER && !game.hasAllBeads())
			{
				assertEquals("Supplies", plan.getCurrent().getLocation());
				assertTrue(game.controller.inGameAdvice().contains("Check the packing list for any missing bead colours."));
				game.sourceMissingBeads(plan.getPacking().getPack());
			}
			else if (quest == IMP_CATCHER)
			{
				game.walkTo(MIZGOG);
				game.finishImpCatcher();
			}
			else
			{
				fail("Unexpected recommendation while required quests remain: " + plan.getCurrent());
			}
		}

		assertTrue(game.quests.isEmpty());
		assertEquals(MAX_POINTS, game.points);
		assertEquals(1, game.crossings);
		assertEquals(1200, game.gains.get(Skill.FIREMAKING).intValue());
		assertEquals(150, game.gains.get(Skill.CRAFTING).intValue());
		assertEquals(875, game.gains.get(Skill.MAGIC).intValue());
		assertEquals(account.isIronman() ? 2 : 0, game.impDrops);
		assertEquals(account.isIronman() ? 0 : 2, game.beadPurchases);

		game.walkTo(BANK);
		game.openBank();
		plan = game.observe();
		assertEquals("Quest point cape", plan.getCurrent().title());
		int banked = game.bank.put(ItemID.COINS, CAPE_PRICE - game.inBag(ItemID.COINS) - 855);
		plan = game.observe();
		assertEquals("Make another 855 GP.", plan.getPacking().getPack().coinShortfallAdvice(false));
		assertTrue(game.controller.inGameAdvice().contains("Make another 855 GP."));
		assertTrue(game.controller.bankAdvice().contains("Make another 855 GP."));
		game.bank.put(ItemID.COINS, banked); // A later observed bank balance covers the price.
		plan = game.observe();
		assertEquals("", plan.getPacking().getPack().coinShortfallAdvice(false));
		assertEquals(CAPE_PRICE - game.inBag(ItemID.COINS),
			quantity(plan.getPacking().getPack(), Action.WITHDRAW, ItemID.COINS));
		game.withdraw(plan.getPacking().getPack(), ItemID.COINS, CAPE_PRICE - game.inBag(ItemID.COINS));
		game.bankOpen = false;
		assertTrue(game.controller.bankAdvice().isEmpty(), "Closing the bank must invalidate the withdrawal immediately");
		game.walkTo(WISE_OLD_MAN);
		game.fillUntilOneSlotRemains();
		var full = game.observe();
		assertEquals(1, full.getPacking().getPack().deposit);
		assertFalse(game.canBuyCape(), "Two reward slots are reserved before the purchase");
		game.walkTo(BANK);
		game.openBank();
		game.depositFiller();
		game.bankOpen = false;
		game.walkTo(WISE_OLD_MAN);
		var ready = game.observe();
		assertEquals(0, ready.getPacking().getPack().deposit);
		assertTrue(ready.getCurrent().getInstruction().contains("99,000"));
		game.buyCape();
		var complete = game.observe();
		assertEquals(TripPresentation.Phase.COMPLETE, complete.getPhase());
		assertNull(complete.getCurrent());
		assertEquals(1, game.inBag(ItemID.SKILLCAPE_QP));
		assertEquals(1, game.inBag(ItemID.SKILLCAPE_QP_HOOD));
		assertTrue(game.controller.inGameAdvice().isEmpty());
		assertTrue(game.controller.bankAdvice().isEmpty());
	}

	@Test
	void capeUsesLivePointEligibilityAndTheUnlockedCorsairFerry() throws Exception
	{
		var game = new Scenario(AccountType.IRONMAN, directory);
		game.quests.clear();
		game.points = MAX_POINTS;
		game.worldMaximum = MAX_POINTS + 1;
		assertNull(game.observe().getCurrent());
		game.worldMaximum = MAX_POINTS;
		game.members = false;
		assertNull(game.observe().getCurrent(), "A free world cannot sell the members-only cape");
		game.members = true;
		var bankCheck = game.observe();
		assertEquals("Corsair Cove bank", bankCheck.getCurrent().getLocation());
		game.walkTo(COVE_BANK);
		game.openBank();
		var packing = game.observe().getPacking().getPack();
		game.withdraw(packing, ItemID.COINS, CAPE_PRICE - game.inBag(ItemID.COINS));
		game.bankOpen = false;
		var departure = game.observe();
		assertEquals("Corsair Cove ship", departure.getCurrent().getLocation());
		assertTrue(game.controller.inGameAdvice().stream().anyMatch(line -> line.contains("Colin")));
		game.walkTo(WISE_OLD_MAN);
		assertTrue(game.observe().getCurrent().getInstruction().contains("Wise Old Man"));
	}

	@Test
	void anObservedBankedCapeEndsTheTripAndDoesNotCarryAcrossProfiles() throws Exception
	{
		var game = new Scenario(AccountType.NORMAL, directory);
		game.quests.clear();
		game.points = MAX_POINTS;
		game.walkTo(COVE_BANK);
		game.bankOpen = true;
		game.bank.put(ItemID.SKILLCAPE_QP_TRIMMED, 1);
		assertEquals(TripPresentation.Phase.COMPLETE, game.observe().getPhase());
		game.bankOpen = false;
		assertEquals(TripPresentation.Phase.COMPLETE, game.observe().getPhase());
		game.profile = "another-fixture";
		assertEquals("Quest point cape", game.observe().getCurrent().title());
	}

	private static int quantity(TripSupplies.Pack pack, Action action, int id)
	{
		return pack.entries.stream().filter(entry -> entry.getAction() == action && entry.getItemId() == id)
			.mapToInt(Entry::getQuantity).sum();
	}

	private static final class Scenario
	{
		private final TripController controller;
		private final AccountType account;
		private final Set<QuestHelperQuest> quests = EnumSet.of(THE_CORSAIR_CURSE, SHEEP_SHEARER, IMP_CATCHER);
		private final Map<Integer, Integer> bag = new LinkedHashMap<>();
		private final Map<Integer, Integer> bank = new LinkedHashMap<>();
		private final Map<Skill, Integer> gains = new EnumMap<>(Skill.class);
		private WorldPoint position = SHIP;
		private String profile = "cape-fixture";
		private boolean bankOpen;
		private boolean members = true;
		private int points = MAX_POINTS - 4;
		private int worldMaximum = MAX_POINTS;
		private int crossings;
		private int impDrops;
		private int beadPurchases;

		Scenario(AccountType account, Path directory)
		{
			this.account = account;
			var client = mock(Client.class);
			var config = mock(ConfigManager.class);
			var player = mock(Player.class);
			var item = mock(ItemComposition.class);
			var inventory = mock(ItemContainer.class);
			var bankContainer = mock(ItemContainer.class);
			var equipment = mock(ItemContainer.class);
			var bankWidget = mock(Widget.class);
			when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
			when(client.getWorldType()).thenAnswer(call -> members ? EnumSet.of(WorldType.MEMBERS) : EnumSet.noneOf(WorldType.class));
			when(client.getAccountType()).thenReturn(account);
			when(client.getLocalPlayer()).thenReturn(player);
			when(player.getWorldLocation()).thenAnswer(call -> position);
			when(config.getRSProfileKey()).thenAnswer(call -> profile);
			when(client.getItemDefinition(anyInt())).thenReturn(item);
			when(item.getNote()).thenReturn(-1);
			when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
			when(client.getItemContainer(InventoryID.WORN)).thenReturn(equipment);
			when(client.getItemContainer(InventoryID.BANK)).thenReturn(bankContainer);
			when(client.getWidget(InterfaceID.Bankmain.ITEMS)).thenReturn(bankWidget);
			when(bankWidget.isHidden()).thenAnswer(call -> !bankOpen);
			when(inventory.getItems()).thenAnswer(call -> liveInventory());
			when(equipment.getItems()).thenReturn(new Item[0]);
			when(bankContainer.getItems()).thenAnswer(call -> bank.entrySet().stream()
				.map(e -> new Item(e.getKey(), e.getValue())).toArray(Item[]::new));
			when(client.getRealSkillLevel(any(Skill.class))).thenAnswer(call -> Experience.getLevelForXp(xp(call.getArgument(0))));
			when(client.getBoostedSkillLevel(any(Skill.class))).thenAnswer(call -> Experience.getLevelForXp(xp(call.getArgument(0))));
			when(client.getSkillExperience(any(Skill.class))).thenAnswer(call -> xp(call.getArgument(0)));
			when(client.getVarpValue(VarPlayerID.QP)).thenAnswer(call -> points);
			when(client.getVarpValue(VarPlayerID.SHEEP)).thenReturn(18);
			when(client.getVarbitValue(VarbitID.QP_MAX)).thenAnswer(call -> worldMaximum);
			when(client.getVarbitValue(VarbitID.CORSCURS_PROGRESS)).thenReturn(53);
			when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
			when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
			int[] stack = {0};
			when(client.getIntStack()).thenReturn(stack);
			doAnswer(call -> {
				int id = call.getArgument(1, Integer.class);
				stack[0] = quests.stream().anyMatch(quest -> quest.getId() == id) ? 0 : 2;
				return null;
			}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
			bag.put(ItemID.COINS, 98_000);
			bag.put(ItemID.BALL_OF_WOOL, 1);
			bag.put(ItemID.RED_BEAD, 1);
			bag.put(ItemID.WHITE_BEAD, 1);
			bank.put(ItemID.BALL_OF_WOOL, 2);
			bank.put(ItemID.COINS, 10_000);
			controller = new TripController(client, mock(ClientThread.class), config, mock(QuestManager.class),
				new LocalTripStore(Filepath.Unchecked.getRooted(directory)));
		}

		private int xp(Skill skill)
		{
			return Experience.getXpForLevel(85) + gains.getOrDefault(skill, 0);
		}

		private TripPresentation observe() throws Exception
		{
			var before = Map.copyOf(gains);
			int pointsBefore = points;
			controller.tick(false);
			var snapshot = new AtomicReference<TripPresentation>();
			SwingUtilities.invokeAndWait(() -> snapshot.set(controller.panel().model()));
			assertEquals(before, gains);
			assertEquals(pointsBefore, points);
			return snapshot.get();
		}

		private Item[] liveInventory()
		{
			var items = new ArrayList<Item>();
			for (var entry : bag.entrySet())
			{
				if (entry.getKey() == ItemID.COINS)
				{
					items.add(new Item(ItemID.COINS, entry.getValue()));
				}
				else
				{
					for (int count = 0; count < entry.getValue(); count++)
						items.add(new Item(entry.getKey(), 1));
				}
			}
			return items.toArray(new Item[0]);
		}

		private int inBag(int id)
		{
			return bag.getOrDefault(id, 0);
		}

		private void receive(int id, int count)
		{
			bag.merge(id, count, Integer::sum);
			assertTrue(liveInventory().length <= 28, "Inventory capacity exceeded after acquiring item " + id);
		}

		private void spend(Map<Integer, Integer> items, int id, int count)
		{
			int held = items.getOrDefault(id, 0);
			assertTrue(count > 0 && held >= count, "Insufficient item " + id + " for this action");
			if (count == held) items.remove(id);
			else items.put(id, held - count);
		}

		private void walkTo(WorldPoint target)
		{
			assertFalse(bankOpen, "Close the bank before travelling");
			if (position.getY() < 2900 && target.getY() > 3000)
			{
				assertFalse(quests.contains(THE_CORSAIR_CURSE), "Colin's return crossing requires the completed quest");
				position = RIMMINGTON;
				crossings++;
			}
			assertFalse(position.getY() > 3000 && target.getY() < 2900, "This scenario does not board the outbound boat");
			position = target;
		}

		private void openBank()
		{
			assertTrue(position.equals(BANK) || position.equals(COVE_BANK) && !quests.contains(THE_CORSAIR_CURSE));
			bankOpen = true;
		}

		private void withdraw(TripSupplies.Pack pack, int id, int count)
		{
			assertTrue(bankOpen);
			assertEquals(count, quantity(pack, Action.WITHDRAW, id));
			spend(bank, id, count);
			receive(id, count);
		}

		private void finishCorsair()
		{
			assertEquals(SHIP, position);
			// Phase 53 establishes that the player defeated Ithoi before the replay began.
			complete(THE_CORSAIR_CURSE, 2, Skill.FIREMAKING, 1_200);
		}

		private void deliverWool()
		{
			assertEquals(FRED, position);
			// Seventeen of the twenty balls of wool were accepted before the snapshot.
			spend(bag, ItemID.BALL_OF_WOOL, 3);
			receive(ItemID.COINS, 60);
			complete(SHEEP_SHEARER, 1, Skill.CRAFTING, 150);
		}

		private boolean hasAllBeads()
		{
			return BEADS.stream().allMatch(bead -> inBag(bead) > 0);
		}

		private void sourceMissingBeads(TripSupplies.Pack pack)
		{
			var missing = BEADS.stream().filter(id -> inBag(id) == 0).collect(Collectors.toList());
			assertEquals(2, missing.size());
			var source = account.isIronman() ? Action.OBTAIN : Action.BUY;
			walkTo(account.isIronman() ? FALADOR_IMPS : EXCHANGE);
			for (int id : missing)
			{
				assertEquals(1, quantity(pack, source, id));
				if (account.isIronman())
				{
					assertEquals(0, quantity(pack, Action.BUY, id));
					impDrops++;
				}
				else
				{
					spend(bag, ItemID.COINS, ORDINARY_BEAD_PRICE);
					beadPurchases++;
				}
				receive(id, 1);
			}
		}

		private void finishImpCatcher()
		{
			assertEquals(MIZGOG, position);
			for (int id : BEADS) spend(bag, id, 1);
			receive(ItemID.AMULET_OF_ACCURACY, 1);
			complete(IMP_CATCHER, 1, Skill.MAGIC, 875);
		}

		private void complete(QuestHelperQuest quest, int pointsAwarded, Skill skill, int xpAwarded)
		{
			assertTrue(quests.remove(quest), "A quest reward can only be granted once");
			points += pointsAwarded;
			gains.merge(skill, xpAwarded, Integer::sum);
		}

		private void fillUntilOneSlotRemains()
		{
			receive(ItemID.BUCKET_EMPTY, 27 - liveInventory().length);
		}

		private void depositFiller()
		{
			assertTrue(bankOpen);
			spend(bag, ItemID.BUCKET_EMPTY, 1);
			bank.merge(ItemID.BUCKET_EMPTY, 1, Integer::sum);
		}

		private boolean canBuyCape()
		{
			return quests.isEmpty() && points == worldMaximum && position.equals(WISE_OLD_MAN)
				&& inBag(ItemID.COINS) >= CAPE_PRICE && liveInventory().length <= 26;
		}

		private void buyCape()
		{
			assertTrue(canBuyCape());
			spend(bag, ItemID.COINS, CAPE_PRICE);
			receive(ItemID.SKILLCAPE_QP, 1);
			receive(ItemID.SKILLCAPE_QP_HOOD, 1);
		}
	}
}
