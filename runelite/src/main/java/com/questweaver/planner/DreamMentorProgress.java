package com.questweaver.planner;

import com.questhelper.helpers.quests.dreammentor.DreamMentor;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static net.runelite.api.Skill.*;

final class DreamMentorProgress
{
	static final int REQUIRED_COMBAT = 85;
	static final List<Skill> COMBAT_SKILLS = List.of(ATTACK, STRENGTH, DEFENCE, HITPOINTS, MAGIC, RANGED, PRAYER);
	static final List<Integer> VIALS = List.of(ItemID.DREAM_VIAL_FULL, ItemID.DREAM_VIAL_WEED, ItemID.DREAM_VIAL_WATER, ItemID.DREAM_VIAL_EMPTY);
	final int health;
	final boolean encounterUnlocked;
	final boolean brazierLit;
	final boolean lampSpent;
	final boolean hardcore;
	private final int stage;
	private final boolean dressed;
	private final boolean gearReady;
	private final boolean lunarComplete;
	private final boolean suppliesObserved;
	private final WorldPoint player;
	private final IntPredicate owns;
	private final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);

	DreamMentorProgress(Client client, int stage, WorldPoint player, IntPredicate owns, boolean lunarComplete, boolean suppliesObserved)
	{
		this.stage = stage;
		this.player = player;
		this.owns = owns;
		this.lunarComplete = lunarComplete;
		this.suppliesObserved = suppliesObserved;
		health = client.getVarbitValue(VarbitID.DREAM_HEALTH);
		dressed = client.getVarbitValue(VarbitID.DREAM_ARMAMENT) >= 100;
		gearReady = stage == 16 && owns.test(ItemID.DREAM_CHEST) && DreamMentor.equipmentSelected(client);
		encounterUnlocked = client.getVarbitValue(VarbitID.DREAM_CUTSCENE_SEEN) > 0 || inArena(player);
		brazierLit = client.getVarbitValue(VarbitID.LUNAR_BRAZIER_LIT) > 0;
		lampSpent = client.getVarbitValue(VarbitID.DREAM_LAMPUSED) > 0;
		var account = client.getAccountType();
		hardcore = account == AccountType.HARDCORE_IRONMAN || account == AccountType.HARDCORE_GROUP_IRONMAN;
		if (stage == 0)
		{
			for (Skill skill : COMBAT_SKILLS)
			{
				levels.put(skill, client.getRealSkillLevel(skill));
				xp.put(skill, client.getSkillExperience(skill));
			}
		}
	}

	int combat(Map<Skill, Integer> gains)
	{
		return Experience.getCombatLevel(level(ATTACK, gains), level(STRENGTH, gains), level(DEFENCE, gains),
			level(HITPOINTS, gains), level(MAGIC, gains), level(RANGED, gains), level(PRAYER, gains));
	}

	private int level(Skill skill, Map<Skill, Integer> gains)
	{
		int gain = gains.getOrDefault(skill, 0);
		int base = levels.get(skill);
		if (gain <= 0) return base;
		return Math.max(base, Experience.getLevelForXp(xp.get(skill) + gain));
	}

	boolean needsSeal()
	{
		return suppliesObserved && lunarComplete && !owns.test(ItemID.LUNAR_SEAL_OF_PASSAGE) && !inArena(player);
	}

	boolean has(int item)
	{
		return owns.test(item);
	}

	// Bank for the remaining food while collecting the equipment chest, once Cyrisus reaches 70%.
	int foodBeforeEquipment()
	{
		return feedsTo(70);
	}

	int foodAfterEquipment()
	{
		return feedsTo(100);
	}

	private int feedsTo(int target)
	{
		return Math.max(0, (target - health + 4) / 5);
	}

	List<Stop> remaining(List<Stop> stops, Stop stageHead)
	{
		Stop head = stage == 4 ? DM_FEED20
			: stage == 8 || stage == 10 ? DM_FEED40
			: stage == 12 || stage == 14 ? DM_FEED70
			: stage == 16 ? DM_JACK
			: stage == 24 ? DM_GOUTWEED : stageHead;
		var result = new ArrayList<>(stops.subList(stops.indexOf(head), stops.size()));
		if (health >= 20) result.remove(DM_FEED20);
		if (health >= 40) result.remove(DM_FEED40);
		if (health >= 70) result.remove(DM_FEED70);
		if (health >= 100) result.remove(DM_FEED100);
		if (dressed) result.removeAll(List.of(DM_JACK, DM_GIVE));
		else if (gearReady) result.remove(DM_JACK);

		if (encounterUnlocked || owns.test(ItemID.DREAM_VIAL_FULL))
			result.removeAll(List.of(DM_GOUTWEED, DM_WATER, DM_POTION));
		else
		{
			if (owns.test(ItemID.EADGAR_GOUTWEED_HERB) || owns.test(ItemID.DREAM_VIAL_WEED)) result.remove(DM_GOUTWEED);
			if (owns.test(ItemID.DREAM_VIAL_WATER) || owns.test(ItemID.DREAM_VIAL_WEED)) result.remove(DM_WATER);
			if (stage == 24 && VIALS.stream().noneMatch(owns::test)) result.add(0, DM_ONEIRO);
		}
		if (inArena(player)) result.remove(DM_ENTER);
		if (needsSeal()) result.add(0, DM_SEAL);
		return result;
	}

	static boolean inArena(WorldPoint player)
	{
		return LunarProgress.in(player, 1806, 5135, 1840, 5167) && player.getPlane() == 2;
	}

	static boolean inCave(WorldPoint player)
	{
		return LunarProgress.in(player, 2337, 10356, 2350, 10363) && player.getPlane() == 2;
	}

	static WorldPoint surface(WorldPoint player)
	{
		if (inArena(player)) return DM_ENTER.destination;
		return inCave(player) ? DM_START.destination : player;
	}
}
