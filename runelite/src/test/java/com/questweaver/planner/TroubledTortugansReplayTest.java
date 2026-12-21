package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Experience;
import net.runelite.api.Item;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.THE_RED_REEF;
import static com.questhelper.questinfo.QuestHelperQuest.TROUBLED_TORTUGANS;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static com.questweaver.planner.TripSupplies.Action.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class TroubledTortugansReplayTest
{
	private static final WorldPoint DOGNOSE = new WorldPoint(3048, 2648, 0);
	private static final WorldPoint REMOTE = new WorldPoint(2962, 2605, 0);
	private static final WorldPoint CONCH_DOCK = new WorldPoint(3174, 2367, 0);
	private static final WorldPoint RALEY_HOUSE = new WorldPoint(3186, 2405, 0);
	private static final WorldPoint CAVE_ENTRANCE = new WorldPoint(3177, 2477, 0);
	private static final WorldPoint CAVE = new WorldPoint(3167, 8874, 0);
	private static final WorldPoint PEARL = new WorldPoint(3354, 2216, 0);
	private static final WorldPoint BANK = new WorldPoint(3181, 2419, 0);
	static final List<Material> MATERIALS = List.of(
		new Material(TT_SHELLS, ItemID.SEA_SHELL, new WorldPoint(3184, 2384, 0)),
		new Material(TT_SCUTES, ItemID.TORTUGAN_SCUTE, new WorldPoint(3169, 2408, 0)),
		new Material(TT_LOGS, ItemID.JATOBA_LOGS, new WorldPoint(3111, 2412, 0)));
	// The in-game repair list supplies the recipes independently of the planner's repair definitions.
	static final List<Repair> REPAIRS = List.of(
		new Repair(TT_KRILL_STALL, VarbitID.TT_REPAIR_KRILL_STALL, 1, 1, 2),
		new Repair(TT_KRILL_WALL, VarbitID.TT_REPAIR_KRILL_WALL, 0, 2, 2),
		new Repair(TT_STROM_WALL, VarbitID.TT_REPAIR_STROM_WALL, 0, 2, 2),
		new Repair(TT_STROM_CRATES, VarbitID.TT_REPAIR_STROM_CRATES, 2, 0, 1),
		new Repair(TT_COCO_STALL, VarbitID.TT_REPAIR_COCO_STALL, 1, 1, 2),
		new Repair(TT_COCO_CRATES, VarbitID.TT_REPAIR_COCO_CRATES, 2, 0, 1));
	static final List<TrailClue> TRAIL = List.of(
		new TrailClue(TT_MONUMENT, VarbitID.TT_HUNTING_TRAIL_1, new WorldPoint(3167, 2411, 0)),
		new TrailClue(TT_PLANT_WEST, VarbitID.TT_HUNTING_TRAIL_2, new WorldPoint(3128, 2423, 0)),
		new TrailClue(TT_ROCKSLIDE, VarbitID.TT_HUNTING_TRAIL_3, new WorldPoint(3127, 2448, 0)),
		new TrailClue(TT_PLANT_NORTH, VarbitID.TT_HUNTING_TRAIL_4, new WorldPoint(3138, 2469, 0)),
		new TrailClue(TT_PLANT_EAST, VarbitID.TT_HUNTING_TRAIL_5, new WorldPoint(3151, 2474, 0)));

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void restoresTheGreatConchAndUnlocksTheRedReefFromObservedRewards(AccountType account) throws Exception
	{
		var run = new Replay(account);
		int sailing = Experience.getXpForLevel(52) - 1_500;
		int construction = Experience.getXpForLevel(48);
		int slayer = Experience.getXpForLevel(51);
		run.game.xp.put(Skill.SAILING, sailing);
		run.game.xp.put(Skill.CONSTRUCTION, construction);
		run.game.xp.put(Skill.SLAYER, slayer);
		run.game.questStates.put(TROUBLED_TORTUGANS, 1);
		run.game.questStates.put(THE_RED_REEF, 1);
		run.game.worn = new Item[]{new Item(ItemID.MAGIC_SHORTBOW, 1), new Item(ItemID.RUNE_ARROW, 150)};

		run.at(TT_REMOTE, DOGNOSE);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 1);
		run.at(TT_REMOTE, REMOTE);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 0);
		run.at(TT_START, REMOTE);
		run.game.questStates.put(TROUBLED_TORTUGANS, 0);
		run.stage(4);
		run.at(TT_PALM, new WorldPoint(2964, 2604, 0));
		run.add(ItemID.PALM_LEAF, 1);
		run.at(TT_SEAWEED, REMOTE);
		run.add(ItemID.SEAWEED, 1);
		run.at(TT_BANDAGE, REMOTE);
		run.consume(ItemID.PALM_LEAF, 1);
		run.consume(ItemID.SEAWEED, 1);
		run.add(ItemID.TT_BANDAGES, 1);
		run.at(TT_HEAL, REMOTE);
		run.consume(ItemID.TT_BANDAGES, 1);
		run.stage(6);
		run.at(TT_FLOOPA, REMOTE);
		run.stage(8);
		run.at(TT_CONCH_SAIL, REMOTE);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 1);
		run.at(TT_CONCH_SAIL, CONCH_DOCK);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 0);
		run.stage(12);
		run.at(TT_KOREL, new WorldPoint(3185, 2371, 0));
		run.stage(14);

		// A full backpack blocks Raley from giving the unbankable repair list.
		run.add(ItemID.POT_EMPTY, 28);
		assertEquals(1, run.at(TT_RALEY, RALEY_HOUSE).getPacking().getPack().deposit);
		run.game.position = BANK;
		run.game.bankOpen = true;
		run.consume(ItemID.POT_EMPTY, account.isIronman() ? 8 : 28);
		run.game.bankOpen = false;
		run.at(TT_RALEY, RALEY_HOUSE);
		run.add(ItemID.TT_REPAIRS_LIST, 1);
		run.stage(18);

		// The standard character has tools in the bank. The Ironman picks up the local tools.
		run.game.bank = new Item[]{new Item(ItemID.HAMMER, 1), new Item(ItemID.POH_SAW, 1), new Item(ItemID.BRONZE_AXE, 1)};
		run.game.bankOpen = !account.isIronman();
		run.game.position = BANK;
		var firstPack = run.game.observe().getPacking().getPack();
		var toolAction = account.isIronman() ? OBTAIN : WITHDRAW;
		assertEquals(1, quantity(firstPack, toolAction, ItemID.HAMMER));
		assertEquals(1, quantity(firstPack, toolAction, ItemID.POH_SAW));
		run.add(ItemID.HAMMER, 1);
		run.add(ItemID.POH_SAW, 1);
		run.add(ItemID.BRONZE_AXE, 1);
		run.game.bankOpen = false;
		run.repairTown(account.isIronman());
		assertEquals(construction + 480, run.game.observedXp(Skill.CONSTRUCTION));
		run.stage(20);
		run.at(TT_REPAIR_REPORT, RALEY_HOUSE);
		run.stage(22);
		for (var clue : TRAIL)
		{
			run.at(clue.stop, clue.site);
			run.set(clue.flag, 1);
		}
		run.stage(26);
		run.at(TT_CLEAR, CAVE_ENTRANCE);
		assertTrue(run.has(ItemID.BRONZE_AXE));
		run.stage(28);
		assertEquals(1, quantity(run.at(TT_LAIR, CAVE_ENTRANCE).getPacking().getPack(), OBTAIN, ItemID.LOBSTER));
		run.add(ItemID.LOBSTER, 4);
		run.stage(30);
		run.at(TT_GRYPHON, CAVE);
		run.at(TT_LAIR, CAVE_ENTRANCE);
		run.at(TT_GRYPHON, CAVE);
		run.consume(ItemID.LOBSTER, 1);
		run.stage(32);
		run.at(TT_GRYPHON_REPORT, CAVE);
		run.at(TT_GRYPHON_REPORT, RALEY_HOUSE);
		run.stage(34);
		run.at(TT_SHIELD, new WorldPoint(3172, 2417, 0));
		run.add(ItemID.TORTUGAN_SHIELD, 1);
		run.set(VarbitID.TT_FREE_SHIELD, 1);
		run.stage(36);
		run.consume(ItemID.TORTUGAN_SHIELD, 1);
		run.game.worn = new Item[]{new Item(ItemID.MAGIC_SHORTBOW, 1), new Item(ItemID.RUNE_ARROW, 130),
			new Item(ItemID.TORTUGAN_SHIELD, 1)};
		run.at(TT_PEARL_SAIL, CONCH_DOCK);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 1);
		run.at(TT_PEARL_SAIL, PEARL);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 0);
		run.stage(38);
		run.at(TT_SHELLBANE, PEARL);
		run.consume(ItemID.LOBSTER, 1);
		run.stage(40);
		run.at(TT_PEARL_REPORT, new WorldPoint(3352, 2211, 0));
		run.stage(42);
		run.at(TT_RETURN, PEARL);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 1);
		run.at(TT_RETURN, CONCH_DOCK);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 0);
		run.at(TT_FINISH, RALEY_HOUSE);
		assertEquals(slayer, run.game.observedXp(Skill.SLAYER));
		assertEquals(sailing, run.game.observedXp(Skill.SAILING));
		run.game.questStates.put(TROUBLED_TORTUGANS, 2);
		run.game.assertSkillGap(THE_RED_REEF, Skill.SAILING, 52,
			Experience.getXpForLevel(52) - sailing);
		when(run.game.client.getVarpValue(VarPlayerID.QP)).thenReturn(1);
		run.game.xp.merge(Skill.SAILING, 10_000, Integer::sum);
		run.game.xp.merge(Skill.SLAYER, 8_000, Integer::sum);
		assertEquals(THE_RED_REEF, run.game.observe().getCurrent().getQuest());
	}

	private static int quantity(TripSupplies.Pack pack, TripSupplies.Action action, int id)
	{
		return pack.entries.stream().filter(entry -> entry.getAction() == action && entry.getItemId() == id)
			.mapToInt(TripSupplies.Entry::getQuantity).sum();
	}

	private final class Replay
	{
		final SkillGapReplayTest.Scenario game;
		private final List<Item> bag = new ArrayList<>();

		Replay(AccountType account) { game = new SkillGapReplayTest.Scenario(account, directory); }

		void stage(int stage) { set(VarbitID.TT, stage); }
		void set(int flag, int value) { when(game.client.getVarbitValue(flag)).thenReturn(value); }
		boolean has(int id) { return bag.stream().anyMatch(item -> item.getId() == id); }

		TripPresentation at(Stop expected, WorldPoint position) throws Exception
		{
			game.position = position;
			var view = game.observe();
			assertNotNull(view.getCurrent(), () -> "Expected " + expected);
			assertEquals(TROUBLED_TORTUGANS, view.getCurrent().getQuest());
			assertEquals(expected.title, currentCheckpoint(view));
			return view;
		}

		String currentCheckpoint(TripPresentation view)
		{
			return view.getRoute().stream().filter(entry -> entry.getQuest() == TROUBLED_TORTUGANS
				&& entry.getState() == TripPresentation.RouteState.CURRENT).findFirst().orElseThrow().getTitle();
		}

		void add(int id, int count)
		{
			assertTrue(bag.size() + count <= 28, "The next acquisition must fit in the backpack");
			for (int i = 0; i < count; i++) bag.add(new Item(id, 1));
			game.bag = bag.toArray(new Item[0]);
		}

		void consume(int id, int count)
		{
			for (int i = 0; i < count; i++)
			{
				assertTrue(has(id), () -> "Missing required backpack item " + id);
				bag.remove(bag.stream().filter(item -> item.getId() == id).findFirst().orElseThrow());
			}
			game.bag = bag.toArray(new Item[0]);
		}

		void repairTown(boolean batch) throws Exception
		{
			var outstanding = new ArrayList<>(REPAIRS);
			int[] acquired = new int[MATERIALS.size()];
			int gathers = 0;
			while (!outstanding.isEmpty())
			{
				String step = currentCheckpoint(game.observe());
				var material = MATERIALS.stream().filter(item -> item.stop.title.equals(step)).findFirst();
				if (material.isPresent())
				{
					assertTrue(++gathers <= 18, "Each gather must advance one of the six repairs");
					var source = material.orElseThrow();
					if (source.id == ItemID.JATOBA_LOGS) assertTrue(has(ItemID.BRONZE_AXE));
					var pack = at(source.stop, source.site).getPacking().getPack();
					int requested = quantity(pack, OBTAIN, source.id);
					assertTrue(requested > 0);
					add(source.id, requested);
					acquired[MATERIALS.indexOf(source)] += requested;
				}
				else
				{
					var repair = outstanding.stream().filter(work -> work.stop.title.equals(step)).findFirst().orElseThrow();
					assertTrue(has(ItemID.HAMMER) && has(ItemID.POH_SAW));
					consume(ItemID.SEA_SHELL, repair.shells);
					consume(ItemID.TORTUGAN_SCUTE, repair.scutes);
					consume(ItemID.JATOBA_LOGS, repair.logs);
					set(repair.flag, 2);
					game.xp.merge(Skill.CONSTRUCTION, 80, Integer::sum);
					outstanding.remove(repair);
					game.position = repair.stop.destination;
				}
			}
			assertArrayEquals(new int[]{6, 6, 10}, acquired);
			if (batch) assertTrue(gathers > 3);
			else assertEquals(3, gathers);
		}
	}

	static final class Repair
	{
		final Stop stop;
		final int flag, shells, scutes, logs;

		Repair(Stop stop, int flag, int shells, int scutes, int logs)
		{
			this.stop = stop;
			this.flag = flag;
			this.shells = shells;
			this.scutes = scutes;
			this.logs = logs;
		}
	}

	static final class Material
	{
		final Stop stop;
		final int id;
		final WorldPoint site;

		Material(Stop stop, int id, WorldPoint site)
		{
			this.stop = stop;
			this.id = id;
			this.site = site;
		}
	}

	static final class TrailClue
	{
		final Stop stop;
		final int flag;
		final WorldPoint site;

		TrailClue(Stop stop, int flag, WorldPoint site)
		{
			this.stop = stop;
			this.flag = flag;
			this.site = site;
		}
	}
}
