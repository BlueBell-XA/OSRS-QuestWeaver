package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.collections.ItemCollections;
import com.questhelper.collections.NpcCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Plans the remaining rescues from the chapter varbits, recovered items and the player's current scene. */
final class FeastRescueProgress
{
	private static final WorldPoint BANQUET_DOOR = new WorldPoint(3213, 3221, 0);
	private static final WorldPoint GOBLIN_LADDER = new WorldPoint(2960, 3507, 0);
	private static final WorldPoint TOWER_DOOR = new WorldPoint(3104, 3160, 0);
	private static final WorldPoint DAVE_TRAPDOOR = new WorldPoint(3077, 3493, 0);
	private static final WorldPoint CHICKEN_SHRINE = RFD_A_SHRINE.destination;
	static final List<Integer> GORILLAS = List.of(ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_GORILLA, ItemID.MM_MONKEY_GREEGREE_FOR_BEARDED_GORILLA,
		ItemID.MM_MONKEY_GREEGREE_FOR_ANCIENT_MONKEY_SKULL);
	static final List<Integer> NINJAS = List.of(ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_NINJA_MONKEY, ItemID.MM_MONKEY_GREEGREE_FOR_MEDIUM_NINJA_MONKEY,
		ItemID.MM2_KRUK_GREEGREE);
	static final List<Integer> ZOMBIES = List.of(ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_ZOMBIE_MONKEY, ItemID.MM_MONKEY_GREEGREE_FOR_LARGE_ZOMBIE_MONKEY);
	static final List<Integer> ZOMBIE_BONES = List.of(ItemID.MM_SMALL_ZOMBIE_MONKEY_BONES, ItemID.MM_LARGE_ZOMBIE_MONKEY_BONES);
	private static final List<Stop> FINALE_FIGHTS = List.of(RFD_F_AGRITH, RFD_F_FLAMBEED, RFD_F_KARAMEL,
		RFD_F_DESSOURT, RFD_F_MOTHER, RFD_F_FINISH);
	static final List<List<Integer>> DAVE_SPICES = List.of(
		List.of(ItemID.HUNDRED_DAVE_SPICE_RED_1, ItemID.HUNDRED_DAVE_SPICE_RED_2, ItemID.HUNDRED_DAVE_SPICE_RED_3, ItemID.HUNDRED_DAVE_SPICE_RED_4),
		List.of(ItemID.HUNDRED_DAVE_SPICE_ORANGE_1, ItemID.HUNDRED_DAVE_SPICE_ORANGE_2, ItemID.HUNDRED_DAVE_SPICE_ORANGE_3, ItemID.HUNDRED_DAVE_SPICE_ORANGE_4),
		List.of(ItemID.HUNDRED_DAVE_SPICE_YELLOW_1, ItemID.HUNDRED_DAVE_SPICE_YELLOW_2, ItemID.HUNDRED_DAVE_SPICE_YELLOW_3, ItemID.HUNDRED_DAVE_SPICE_YELLOW_4),
		List.of(ItemID.HUNDRED_DAVE_SPICE_BROWN_1, ItemID.HUNDRED_DAVE_SPICE_BROWN_2, ItemID.HUNDRED_DAVE_SPICE_BROWN_3, ItemID.HUNDRED_DAVE_SPICE_BROWN_4));
	static final int DAVE_MAX_TEST_DOSES = 6;
	private final WorldPoint player;
	private final IntUnaryOperator quantity;
	final boolean huntingCat;
	private final boolean jubblyNearby;
	private final boolean aleRecipe;
	private final boolean gaveAle;
	private final boolean cookIntroduction;
	private final boolean walkingUnderwater;
	private final int pirateRocks;
	private final boolean askedChicken;
	private final boolean stafflessFairyTravel;
	private final boolean askedBanana;
	private final boolean askedNuts;
	private final int defeatedMinions;

	FeastRescueProgress(Client client, WorldPoint player, IntUnaryOperator quantity)
	{
		this.player = player;
		this.quantity = quantity;
		var follower = client.getFollower();
		huntingCat = follower != null && NpcCollections.getHuntingCats().contains(follower.getId());
		jubblyNearby = jubblyNearby(client, player);
		aleRecipe = client.getVarbitValue(VarbitID.HUNDRED_DWARF_BEER) == 1;
		gaveAle = client.getVarbitValue(VarbitID.HUNDRED_DWARF_DRUNK) == 1;
		cookIntroduction = client.getVarbitValue(VarbitID.HUNDRED_PIRATE_MEAT_INTRO) == 1
			&& client.getVarbitValue(VarbitID.HUNDRED_PIRATE_CRUMB_INTRO) == 1
			&& client.getVarbitValue(VarbitID.HUNDRED_PIRATE_COD_INTRO) == 1;
		walkingUnderwater = client.getVarbitValue(VarbitID.HUNDRED_PIRATE_UNDERWATER_ONFLOOR) == 1;
		pirateRocks = client.getVarbitValue(VarbitID.HUNDRED_PIRATE_ROCKS);
		askedChicken = client.getVarbitValue(VarbitID.CHICKENQUEST_WOM_WARNING) >= 1;
		stafflessFairyTravel = client.getVarbitValue(VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE) == 1;
		askedBanana = client.getVarbitValue(VarbitID.HUNDRED_ILM_BANANA) >= 10;
		askedNuts = client.getVarbitValue(VarbitID.HUNDRED_ILM_NUTS) >= 10;
		defeatedMinions = Math.max(0, Math.min(client.getVarbitValue(VarbitID.HUNDRED_MINIONSKILLED_TALLY), FINALE_FIGHTS.size() - 1));
	}

	static boolean covers(QuestHelperQuest quest)
	{
		switch (quest)
		{
			case RECIPE_FOR_DISASTER_DWARF:
			case RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE:
			case RECIPE_FOR_DISASTER_PIRATE_PETE:
			case RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE:
			case RECIPE_FOR_DISASTER_EVIL_DAVE:
			case RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE:
			case RECIPE_FOR_DISASTER_SIR_AMIK_VARZE:
			case RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR:
			case RECIPE_FOR_DISASTER_FINALE: return true;
			default: return false;
		}
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.RFD_P_BAKE: return Map.of(Skill.COOKING, 31);
			case CheckpointId.RFD_L_INSPECT: case CheckpointId.RFD_L_MIX: case CheckpointId.RFD_L_BAKE:
				return Map.of(Skill.COOKING, 40);
			case CheckpointId.RFD_S_CHOMPY: return Map.of(Skill.FIREMAKING, 20, Skill.COOKING, 30);
			case CheckpointId.RFD_S_JUBBLY: return Map.of(Skill.RANGED, 30);
			case CheckpointId.RFD_S_COOK: return Map.of(Skill.COOKING, 41);
			case CheckpointId.RFD_A_BRANCH: return Map.of(Skill.WOODCUTTING, 36);
			case CheckpointId.RFD_M_NUTS: return Map.of(Skill.AGILITY, 48);
			case CheckpointId.RFD_M_COOK: return Map.of(Skill.COOKING, 70);
			default: return Map.of();
		}
	}

	List<Stop> remaining(QuestHelperQuest quest, int phase)
	{
		switch (quest)
		{
			case RECIPE_FOR_DISASTER_DWARF: return dwarf(phase);
			case RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE: return goblins(phase);
			case RECIPE_FOR_DISASTER_PIRATE_PETE: return pirate(phase);
			case RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE: return guide(phase);
			case RECIPE_FOR_DISASTER_EVIL_DAVE: return dave(phase);
			case RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE: return skrach(phase);
			case RECIPE_FOR_DISASTER_SIR_AMIK_VARZE: return amik(phase);
			case RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR: return awowogei(phase);
			case RECIPE_FOR_DISASTER_FINALE: return finale();
			default: throw new IllegalArgumentException(quest.name());
		}
	}

	private List<Stop> dwarf(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFD_D_INSPECT);
		if (has(ItemID.HUNDRED_DWARF_COOL_ROCKCAKE))
		{
			route.add(RFD_D_FINISH);
			return route;
		}
		boolean hot = has(ItemID.HUNDRED_DWARF_HOT_ROCKCAKE);
		if (!hot)
		{
			if (phase < 30 && !gaveAle)
			{
				if (!aleRecipe) route.add(RFD_D_RECIPE);
				if (quantity.applyAsInt(ItemID.HUNDRED_DWARF_ASGARNIAN_ALE) < 4) route.add(RFD_D_ALES);
				route.add(RFD_D_ROHAK);
			}
			if (phase < 40) route.add(RFD_D_ORDER);
			if (phase < 50) route.add(RFD_D_PAY);
			route.add(RFD_D_CAKE);
		}
		boolean iceGloves = has(ItemID.ICE_GLOVES) || has(ItemID.SMITHING_UNIFORM_GLOVES_ICE);
		if (hot || !iceGloves) route.add(iceGloves ? RFD_D_ICE_GLOVES : RFD_D_ICEFIEND);
		route.add(RFD_D_FINISH);
		return route;
	}

	private List<Stop> goblins(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFD_G_INSPECT);
		if (phase < 10) route.add(RFD_G_CHEF);
		if (phase < 15) route.add(RFD_G_CHARCOAL);
		if (phase < 30) route.add(RFD_G_REQUEST);
		if (!has(ItemID._100GOBLIN_COMPROMISE_MUSH))
		{
			if (!has(ItemID._100GOBLIN_SOGGY_BREAD)) route.add(RFD_G_BREAD);
			if (!has(ItemID._100GOBLIN_DYED_ORANGES)) route.add(RFD_G_ORANGE);
			if (!has(ItemID._100GOBLIN_SPICEY_MAGGOTS)) route.add(RFD_G_BAIT);
			route.add(RFD_G_SLOP);
		}
		route.add(RFD_G_FINISH);
		return route;
	}

	private List<Stop> pirate(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFD_P_INSPECT);
		if (phase < 30 && !cookIntroduction) route.add(RFD_P_COOK);
		boolean submerged = underwater(player);
		boolean cooked = has(ItemID.HUNDRED_PIRATE_FISHCAKE);
		boolean raw = has(ItemID.HUNDRED_PIRATE_RAW_FISHCAKE);
		boolean kelp = has(ItemID.HUNDRED_PIRATE_KELP) || has(ItemID.HUNDRED_PIRATE_GROUND_KELP);
		boolean crab = has(ItemID.HUNDRED_PIRATE_GIANT_CRAB_MEAT) || has(ItemID.CERT_HUNDRED_PIRATE_GIANT_CRAB_MEAT)
			|| has(ItemID.HUNDRED_PIRATE_GROUND_GIANT_CRAB_MEAT);
		if (!cooked && !raw)
		{
			boolean needsDive = phase < 80 || !kelp || !crab;
			if (needsDive && !submerged)
			{
				if (!has(ItemID.MEDALLION_OF_THE_DEEP)
					&& (!has(ItemID.HUNDRED_PIRATE_DIVING_HELMET) || !has(ItemID.HUNDRED_PIRATE_DIVING_BACKPACK)))
					route.add(RFD_P_GEAR);
				route.add(RFD_P_DIVE);
			}
			if (!kelp) route.add(RFD_P_KELP);
			if (phase < 50) route.add(RFD_P_NUNG);
			if (phase < 60 && quantity.applyAsInt(ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE) < 5)
			{
				if (!submerged || !walkingUnderwater)
				{
					if (!submerged || pirateRocksMissing() > 0) route.add(RFD_P_ROCKS);
					route.add(RFD_P_CAVE);
				}
				route.add(RFD_P_HIDES);
			}
			if (phase < 70) route.add(RFD_P_REPORT);
			if (phase < 80) route.add(RFD_P_WIRE);
			if (!crab)
			{
				if (phase >= 60 && (!submerged || pirateRocksMissing() > 0)) route.add(RFD_P_ROCKS);
				route.add(RFD_P_CRAB);
			}
			if (needsDive || submerged) route.add(RFD_P_EXIT);
			boolean ground = has(ItemID.HUNDRED_PIRATE_GROUND_KELP) && has(ItemID.HUNDRED_PIRATE_GROUND_GIANT_CRAB_MEAT)
				&& has(ItemID.HUNDRED_PIRATE_GROUND_COD) && has(ItemID.HUNDRED_PIRATE_BREADCRUMBS);
			if (phase < 100 || !ground) route.add(RFD_P_RECIPE);
			route.add(RFD_P_MIX);
		}
		else if (submerged) route.add(RFD_P_EXIT);
		if (!cooked) route.add(RFD_P_BAKE);
		route.add(RFD_P_FINISH);
		return route;
	}

	int pirateRocksMissing()
	{
		return 5 - Math.max(0, Math.min(5, pirateRocks));
	}

	private List<Stop> guide(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFD_L_INSPECT);
		if (!has(ItemID._100GUIDE_GUIDECAKE))
		{
			if (!has(ItemID._100GUIDE_GUIDECAKE_UNCOOKED))
			{
				if (phase < 2) route.add(RFD_L_TRAILBORN);
				if (!has(ItemID._100GUIDE_EGG)) route.add(RFD_L_EGG);
				if (!has(ItemID._100GUIDE_BUCKET_MILK)) route.add(RFD_L_MILK);
				if (!has(ItemID._100GUIDE_POT_FLOUR)) route.add(RFD_L_FLOUR);
				route.add(RFD_L_MIX);
			}
			route.add(RFD_L_BAKE);
		}
		route.add(RFD_L_FINISH);
		return route;
	}

	private boolean has(int item)
	{
		return quantity.applyAsInt(item) > 0;
	}

	private List<Stop> dave(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFD_E_INSPECT);
		if (phase < 2) route.add(RFD_E_DAVE);
		if (phase < 3) route.add(RFD_E_DORIS);
		boolean hasStew = has(ItemID.HUNDRED_DAVE_STEW);
		if (!hasStew)
		{
			if (missingDaveColours() > 0) route.add(RFD_E_SPICES);
			route.add(RFD_E_TEST);
		}
		if (phase < 4 || !hasStew) route.add(RFD_E_APPROVE);
		route.add(RFD_E_FINISH);
		return route;
	}

	int missingDaveColours()
	{
		return (int) DAVE_SPICES.stream().filter(colour -> colour.stream().noneMatch(this::has)).count();
	}

	private List<Stop> skrach(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFD_S_INSPECT);
		if (phase < 30) route.add(RFD_S_RANTZ);
		if (phase < 50) route.add(RFD_S_COAST);
		if (phase < 60) route.add(RFD_S_FELL);
		if (phase < 70) route.add(RFD_S_BOAT);
		if (phase < 80) route.add(RFD_S_SIGNAL);
		if (phase < 90) route.add(RFD_S_CHOMPY);
		if (phase < 90 || phase < 110 && in(player, 2755, 3076, 2768, 3087, 0)) route.add(RFD_S_RETURN);
		if (phase < 110) route.add(RFD_S_REPORT);
		// Bought meat has the same item ID. The quest advances to 160 when the player cooks a jubbly.
		if (phase < 160 || !has(ItemID._100_JUBBLY_MEAT_COOKED))
		{
			if (!has(ItemID._100_JUBBLY_MEAT_RAW))
			{
				if (!jubblyNearby && !has(ItemID._100_JUBBLY_BALLOON_TOAD_BROWN))
				{
					int doses = bellowsDoses();
					if (doses == 0 && !has(ItemID.EMPTY_OGRE_BELLOWS)) route.add(RFD_S_BELLOWS);
					if (doses == 0 || !has(ItemID.BLOATED_TOAD)) route.add(RFD_S_SWAMP);
					if (!has(ItemID.SWAMPROCKS1)) route.add(RFD_S_ROCK);
					route.add(RFD_S_BALLOON);
				}
				route.add(RFD_S_JUBBLY);
			}
			route.add(RFD_S_COOK);
		}
		route.add(RFD_S_FINISH);
		return route;
	}

	private static boolean jubblyNearby(Client client, WorldPoint player)
	{
		if (!in(player, 2560, 2950, 2665, 3005, 0)) return false;
		var world = client.getTopLevelWorldView();
		if (world == null || world.npcs() == null) return false;
		for (var npc : world.npcs())
		{
			if (npc.getId() == NpcID._100_JUBBLY_BIRD || npc.getId() == NpcID._100_JUBBLY_BIRD_DEAD) return true;
		}
		return false;
	}

	private int bellowsDoses()
	{
		if (has(ItemID.FILLED_OGRE_BELLOW3)) return 3;
		if (has(ItemID.FILLED_OGRE_BELLOW2)) return 2;
		return has(ItemID.FILLED_OGRE_BELLOW1) ? 1 : 0;
	}

	private List<Stop> amik(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFD_A_INSPECT);
		if (phase < 10) route.add(RFD_A_COOK);
		if (has(ItemID.CHICKENQUEST_BRULEE_MIXTURE_SUPREME))
		{
			route.add(RFD_A_FINISH);
			return route;
		}

		// Each intermediate carries the earlier ingredients. A lost intermediate resumes with only what remains observed.
		boolean cinnamonMixed = has(ItemID.CHICKENQUEST_BRULEE_MIXTURE_CINAMON);
		boolean eggMixed = cinnamonMixed || has(ItemID.CHICKENQUEST_BRULEE_MIXTURE_EGG);
		boolean vanillaMixed = eggMixed || has(ItemID.CHICKENQUEST_BRULEE_MIXTURE);
		boolean cornMixed = vanillaMixed || has(ItemID.CHICKENQUEST_CORNFLOUR_MILKY_MIXTURE);
		boolean milkMixed = cornMixed || has(ItemID.CHICKENQUEST_MILKY_MIXTURE);
		boolean eggNeeded = !eggMixed && !has(ItemID.CHICKENQUEST_EVIL_CHICKEN_EGG);
		boolean tokenNeeded = !has(ItemID.CHICKENQUEST_DRAGON_COIN);
		boolean alreadyInLair = inChickenLair(player);
		boolean shrineNeeded = (eggNeeded || tokenNeeded) && !alreadyInLair;
		if (shrineNeeded && !askedChicken) route.add(RFD_A_WOM);
		var drops = new ArrayList<Stop>(2);
		if (eggNeeded) drops.add(RFD_A_EGG);
		if (tokenNeeded) drops.add(RFD_A_DRAGON);
		// Finish any outstanding drops while inside. Leaving means bringing another offering to re-enter.
		if (alreadyInLair) route.addAll(drops);
		if (!vanillaMixed && !has(ItemID.CHICKENQUEST_VANILLA_POD)) route.add(RFD_A_VANILLA);
		if (quantity.applyAsInt(ItemID.DRAMEN_BRANCH) < amikBranchesNeeded()) route.add(RFD_A_BRANCH);
		if (shrineNeeded)
		{
			route.add(RFD_A_SHRINE);
			route.addAll(drops);
		}
		if (!milkMixed) route.add(RFD_A_MILK);
		if (!cornMixed) route.add(RFD_A_CORN);
		if (!vanillaMixed) route.add(RFD_A_POD);
		if (!eggMixed) route.add(RFD_A_MIX_EGG);
		if (!cinnamonMixed) route.add(RFD_A_CINNAMON);
		route.add(RFD_A_FLAMBE);
		route.add(RFD_A_FINISH);
		return route;
	}

	int amikBranchesNeeded()
	{
		boolean cinnamonMixed = has(ItemID.CHICKENQUEST_BRULEE_MIXTURE_CINAMON)
			|| has(ItemID.CHICKENQUEST_BRULEE_MIXTURE_SUPREME);
		boolean haveEgg = cinnamonMixed || has(ItemID.CHICKENQUEST_BRULEE_MIXTURE_EGG)
			|| has(ItemID.CHICKENQUEST_EVIL_CHICKEN_EGG);
		int cinnamon = cinnamonMixed || has(ItemID.CHICKENQUEST_CINAMON) ? 0 : 1;
		boolean shrineNeeded = (!haveEgg || !has(ItemID.CHICKENQUEST_DRAGON_COIN)) && !inChickenLair(player);
		boolean needsStaff = shrineNeeded && amikNeedsStaff();
		return cinnamon + (needsStaff ? 1 : 0);
	}

	boolean usesZanarisStaff()
	{
		return !stafflessFairyTravel && !in(player, 2368, 4353, 2495, 4479, 0);
	}

	boolean amikNeedsStaff()
	{
		return usesZanarisStaff() && ItemCollections.FAIRY_STAFF.getItems().stream().noneMatch(this::has);
	}

	private List<Stop> awowogei(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFD_M_INSPECT);
		boolean cooked = has(ItemID.HUNDRED_ILM_COOKED_STUFFED_SNAKE);
		boolean stuffed = has(ItemID.HUNDRED_ILM_CORRECTLY_STUFFED_SNAKE);
		boolean snake = has(ItemID.HUNDRED_ILM_SNAKE_CORPSE);
		var recovery = awowogeiRecovery(cooked);
		if (has(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING) && recovery.remove(RFD_M_STRING))
		{
			// A recovered unstrung amulet can be finished before any island crossing.
			route.add(RFD_M_STRING);
		}
		boolean onCrash = crashIsland(player) || snakePit(player);
		if (onCrash && (cooked ? !recovery.isEmpty() : stuffed || snake || phase < 15 || !askedBanana || !askedNuts))
		{
			route.add(RFD_M_RETURN);
			onCrash = false;
		}
		else if ((!cooked || !recovery.isEmpty()) && !MonkeyRoute.onApeAtoll(player) && !MonkeyRoute.inTunnel(player) && !onCrash
			&& !monkeyKitchen(player) && !monkeyNutHole(player) && !amuletMouldRoom(player))
			route.add(RFD_M_ATOLL);
		if (!onCrash) route.addAll(recovery);
		if (phase < 10) route.add(RFD_M_KING);
		if (phase < 15) route.add(RFD_M_MONKEYS);
		if (!cooked)
		{
			boolean needBanana = !has(ItemID.HUNDRED_ILM_RED_BANANA) && !has(ItemID.HUNDRED_ILM_SLICED_RED_BANANA);
			boolean needNuts = !has(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUTS) && !has(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUT_PASTE);
			if (!stuffed)
			{
				if (!askedBanana) route.add(RFD_M_BANANA_TIP);
				if (!askedNuts) route.add(RFD_M_NUTS_TIP);
				boolean needDisguises = missingDisguises() > 0;
				if (!onCrash && needDisguises) route.add(RFD_M_DISGUISES);
				if (!snake)
				{
					if (!onCrash) route.add(RFD_M_CRASH);
					route.add(RFD_M_SNAKE);
					route.add(RFD_M_RETURN);
				}
				// A player already in the snake pit can finish the hunt before returning for gear.
				if (onCrash) route.addAll(recovery);
				if (onCrash && needDisguises) route.add(RFD_M_DISGUISES);
				if (needBanana) route.add(RFD_M_BANANA);
				if (needNuts) route.add(RFD_M_NUTS);
				route.add(RFD_M_PREP);
			}
			else if (needsZombieDisguise()) route.add(RFD_M_DISGUISES);
			route.add(RFD_M_COOK);
		}
		route.add(RFD_M_FINISH);
		return route;
	}

	private List<Stop> awowogeiRecovery(boolean cooked)
	{
		var recovery = new ArrayList<Stop>();
		if (!has(ItemID.MM_AMULET_OF_MONKEY_SPEAK))
		{
			if (!has(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING))
			{
				boolean enchanted = has(ItemID.MM_ENCHANTED_GOLD_BAR);
				if (!has(ItemID.MM_MONKEY_AMULET_MOULD) || (!enchanted && !has(ItemID.MM_MONKEY_DENTURES)))
					recovery.add(RFD_M_AMULET_PARTS);
				if (!enchanted) recovery.add(RFD_M_ENCHANT);
				recovery.add(RFD_M_FLAME);
			}
			recovery.add(RFD_M_STRING);
		}
		if (!cooked && needsFirstMonkeyDisguise())
		{
			if (!has(ItemID.MM_MONKEY_TALISMAN)) recovery.add(RFD_M_TALISMAN);
			recovery.add(RFD_M_FIRST_DISGUISE);
		}
		return recovery;
	}

	int missingDisguises()
	{
		return (needsGorillaDisguise() ? 1 : 0) + (needsNinjaDisguise() ? 1 : 0) + (needsZombieDisguise() ? 1 : 0);
	}

	boolean needsGorillaDisguise()
	{
		return !has(ItemID.HUNDRED_ILM_CORRECTLY_STUFFED_SNAKE) && !has(ItemID.HUNDRED_ILM_RED_BANANA)
			&& !has(ItemID.HUNDRED_ILM_SLICED_RED_BANANA) && GORILLAS.stream().noneMatch(this::has);
	}

	boolean needsNinjaDisguise()
	{
		return !has(ItemID.HUNDRED_ILM_CORRECTLY_STUFFED_SNAKE) && !has(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUTS)
			&& !has(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUT_PASTE) && NINJAS.stream().noneMatch(this::has);
	}

	boolean needsZombieDisguise()
	{
		return ZOMBIES.stream().noneMatch(this::has);
	}

	boolean needsOrdinaryMonkeyNuts()
	{
		return !askedNuts;
	}

	boolean needsFirstMonkeyDisguise()
	{
		return ItemCollections.GREEGREES.getItems().stream().noneMatch(this::has);
	}

	private List<Stop> finale()
	{
		var route = new ArrayList<Stop>();
		if (!inFinale(player)) route.add(RFD_F_PORTAL);
		route.addAll(FINALE_FIGHTS.subList(defeatedMinions, FINALE_FIGHTS.size()));
		return route;
	}

	Stop nextFight()
	{
		return FINALE_FIGHTS.get(defeatedMinions);
	}

	static boolean inFinale(WorldPoint point)
	{
		return in(point, 1889, 5345, 1910, 5366, 2);
	}

	private static boolean inChickenLair(WorldPoint point)
	{
		return in(point, 2430, 4355, 2492, 4407, 0);
	}

	private static boolean crashIsland(WorldPoint point)
	{
		return in(point, 2883, 2693, 2941, 2747, 0);
	}

	private static boolean snakePit(WorldPoint point)
	{
		return in(point, 3019, 5484, 3028, 5492, 0);
	}

	private static boolean monkeyKitchen(WorldPoint point)
	{
		return in(point, 3049, 5477, 3069, 5492, 0) || in(point, 2777, 9185, 2818, 9219, 0);
	}

	private static boolean monkeyNutHole(WorldPoint point)
	{
		return in(point, 3014, 5451, 3030, 5462, 0);
	}

	private static boolean amuletMouldRoom(WorldPoint point)
	{
		return in(point, 2752, 9156, 2806, 9183, 0);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (point == null) return null;
		if (in(point, 1856, 5313, 1870, 5333, 0)) return BANQUET_DOOR;
		if (in(point, 2974, 9906, 2990, 9917, 0) || in(point, 2974, 9866, 2990, 9877, 0)) return GOBLIN_LADDER;
		if (underwater(point)) return RFD_P_DIVE.destination;
		if (in(point, 3068, 9874, 3086, 9904, 0)) return DAVE_TRAPDOOR;
		if (in(point, 3100, 3152, 3117, 3168, 1) || in(point, 2579, 4625, 2579, 4625, 0)) return TOWER_DOOR;
		if (inChickenLair(point)) return CHICKEN_SHRINE;
		if (snakePit(point)) return RFD_M_RETURN.destination;
		if (monkeyNutHole(point)) return RFD_M_NUTS.destination;
		if (amuletMouldRoom(point)) return RFD_M_AMULET_PARTS.destination;
		if (monkeyKitchen(point))
			return new WorldPoint(2807, 2785, 0);
		if (inFinale(point)) return RFD_F_PORTAL.destination;
		return point;
	}

	private static boolean underwater(WorldPoint point)
	{
		return in(point, 2944, 9472, 3007, 9534, 1);
	}

	private static boolean in(WorldPoint point, int west, int south, int east, int north, int plane)
	{
		return point != null && point.getPlane() == plane && point.getX() >= west && point.getX() <= east
			&& point.getY() >= south && point.getY() <= north;
	}

	boolean insideFor(Stop stop)
	{
		return stop.destination != null && surface(player) != player && surface(player).equals(surface(stop.destination))
			|| DwarvenProgress.inTunnel(player) && DwarvenProgress.inTunnel(stop.destination);
	}
}
