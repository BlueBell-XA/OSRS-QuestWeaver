package com.questweaver.planner;

import com.questhelper.helpers.quests.watchtower.Watchtower.Milestone;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class WatchtowerProgress
{
	static final List<Integer> CRYSTALS = List.of(ItemID.POWERING_CRYSTAL1, ItemID.POWERING_CRYSTAL2,
		ItemID.POWERING_CRYSTAL3, ItemID.POWERING_CRYSTAL4);
	static final List<Integer> PILLARS = List.of(VarbitID.WATCHTOWER_PILLAR_2, VarbitID.WATCHTOWER_PILLAR_3,
		VarbitID.WATCHTOWER_PILLAR_1, VarbitID.WATCHTOWER_PILLAR_4);
	private final Client client;
	private final IntUnaryOperator owned;
	private final WorldPoint player;
	final int stage;
	final boolean atEnclave, atToban, atGrew, atCityGuard, pastCake, acrossBridge, hasMap, hasMix,
		hasPartialMix, hasGroundBones, sawScene;
	final boolean rockMined, shamansDone;
	final int missingShamans, nightshade, unplaced;
	private final boolean metGrew, knowsSkavid;

	WatchtowerProgress(Client client, ConfigManager config, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.client = client;
		this.owned = owned;
		this.stage = stage;
		this.player = player;
		atToban = within(player, 2569, 3021, 2582, 3038);
		atGrew = within(player, 2504, 3078, 2520, 3092);
		atEnclave = within(player, 2570, 9426, 2617, 9477);
		atCityGuard = within(player, 2526, 3027, 2546, 3036);
		acrossBridge = flag(VarbitID.WATCHTOWER_PUZZLE_CHAT) || atCityGuard;
		pastCake = acrossBridge || within(player, 2507, 3004, 2532, 3026);
		hasMap = has(ItemID.SKAVIDMAP);
		hasMix = has(ItemID.OGRE_POTION);
		hasPartialMix = has(ItemID.GUAMJANGERVIAL);
		hasGroundBones = has(ItemID.GROUND_BAT_BONES);
		nightshade = Math.min(2, owned.applyAsInt(ItemID.NIGHTSHADE));
		sawScene = stage >= 9 || flag(VarbitID.WATCHTOWER_NIGHTSHADE_USED);
		rockMined = flag(VarbitID.WATCHTOWER_ROCK_MINED);
		missingShamans = (int) List.of(VarbitID.WATCHTOWER_SHAMAN_1, VarbitID.WATCHTOWER_SHAMAN_2,
			VarbitID.WATCHTOWER_SHAMAN_3, VarbitID.WATCHTOWER_SHAMAN_4, VarbitID.WATCHTOWER_SHAMAN_5,
			VarbitID.WATCHTOWER_SHAMAN_6).stream().filter(id -> !flag(id)).count();
		shamansDone = stage >= 11 || missingShamans == 0 || rockMined;
		unplaced = (int) PILLARS.stream().filter(id -> !flag(id)).count();
		metGrew = stage == 2 && Milestone.GREW.confirmed(client, config);
		knowsSkavid = stage == 6 && List.of(Milestone.SKAVID_1, Milestone.SKAVID_2, Milestone.SKAVID_3, Milestone.SKAVID_4)
			.stream().allMatch(fact -> fact.confirmed(client, config));
	}

	private boolean flag(int id) { return client.getVarbitValue(id) > 0; }
	boolean has(int id) { return owned.applyAsInt(id) > 0; }
	boolean placed(int index) { return flag(PILLARS.get(index)); }

	static boolean within(WorldPoint point, int x1, int y1, int x2, int y2)
	{
		return point != null && point.getX() >= x1 && point.getX() <= x2 && point.getY() >= y1 && point.getY() <= y2;
	}

	static boolean underground(WorldPoint point)
	{
		return within(point, 2488, 9407, 2620, 9478);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (within(point, 2570, 9426, 2617, 9477)) return WT_REENTER.destination;
		if (underground(point)) return WT_CAVES.destination;
		return point;
	}

	boolean insideFor(Stop stop)
	{
		return underground(player) || atToban || atGrew || player != null && player.getPlane() > 0
			&& within(player, 2543, 3111, 2550, 3118) && within(stop.destination, 2543, 3111, 2550, 3119);
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.WT_START: return Map.of(Skill.AGILITY, 18);
			case CheckpointId.WT_CAKE: return Map.of(Skill.THIEVING, 15);
			case CheckpointId.WT_BRIDGE: return Map.of(Skill.AGILITY, 25);
			case CheckpointId.WT_MIX: return Map.of(Skill.HERBLORE, 14);
			case CheckpointId.WT_ENCHANT: return Map.of(Skill.MAGIC, 14);
			case CheckpointId.WT_MINE: return Map.of(Skill.MINING, 40);
			default: return Map.of();
		}
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0) stops.add(WT_START);
		if (stage < 2)
		{
			if (!has(ItemID.FINGERNAILS)) stops.add(WT_NAILS);
			stops.add(WT_CLUE);
		}
		if (stage <= 2) relic(stops);
		if (stage < 4) stops.add(WT_GATE);
		if (stage < 6)
		{
			if (!acrossBridge)
			{
				if (!has(ItemID.ROCKCAKE) && !pastCake) stops.add(WT_CAKE);
				stops.add(WT_BRIDGE);
			}
			stops.add(WT_MAP);
		}
		else if (stage <= 8 && !hasMap && (!sawScene || stage == 6)) stops.add(WT_MAP);
		if (stage <= 6)
		{
			if (!knowsSkavid) stops.add(WT_CAVES);
			stops.add(WT_MAD);
		}
		if (stage <= 8)
		{
			if (!sawScene)
			{
				if (nightshade < 2) stops.add(WT_NIGHTSHADE);
				stops.add(WT_SCOUT);
			}
			stops.add(WT_REPORT);
		}
		if (stage <= 10 && !shamansDone && !has(ItemID.MAGIC_OGRE_POTION))
		{
			if (!hasMix) stops.add(WT_MIX);
			stops.add(WT_ENCHANT);
		}
		finish(stops);
		return stops;
	}

	private void relic(List<Stop> stops)
	{
		boolean og = has(ItemID.RELICPART1);
		boolean grew = has(ItemID.RELICPART2);
		boolean toban = has(ItemID.RELICPART3);
		boolean tooth = has(ItemID.OGRETOOTH);
		boolean gold = has(ItemID.STOLEN_GOLD);
		if (!og && !gold && !has(ItemID.TOBAN_KEY)) stops.add(WT_OG);
		if (!grew && !metGrew && !tooth && !toban && !atToban) stops.add(WT_GREW);
		if (!grew && !tooth || !toban || !og && !gold)
		{
			if (!atToban) stops.add(WT_TOBAN_ENTER);
			if (!grew && !tooth) stops.add(WT_TOOTH);
			if (!toban) stops.add(WT_BONES);
			if (!og && !gold) stops.add(WT_GOLD);
		}
		if (!grew) stops.add(WT_GREW_RETURN);
		if (!og) stops.add(WT_OG_RETURN);
		stops.add(WT_RELIC);
	}

	private void finish(List<Stop> stops)
	{
		// Earlier planned quest steps supply their crystals. Check each actual crystal independently on late resumes.
		boolean cyan = shamansDone && !placed(2) && !has(CRYSTALS.get(2));
		boolean mine = !placed(3) && !has(CRYSTALS.get(3));
		if (stage <= 10 || cyan || mine)
		{
			if ((!atEnclave || stops.contains(WT_ENCHANT)) && (!shamansDone || cyan || mine))
			{
				if (nightshade == 0 && !stops.contains(WT_NIGHTSHADE) && stage >= 7)
				{
					if (!hasMap && !stops.contains(WT_MAP)) stops.add(WT_MAP);
					stops.add(WT_NIGHTSHADE);
				}
				stops.add(WT_REENTER);
			}
			if (!shamansDone) stops.add(WT_SHAMANS);
			if (cyan) stops.add(WT_CYAN);
			if (mine) stops.add(WT_MINE);
		}
		if (stage >= 3 && !placed(0) && !has(CRYSTALS.get(0))) stops.add(WT_YELLOW);
		if (stage >= 7 && !placed(1) && !has(CRYSTALS.get(1)))
		{
			if (!hasMap && !stops.contains(WT_MAP)) stops.add(WT_MAP);
			stops.add(WT_MAGENTA);
		}
		if (stage <= 10) stops.add(WT_CRYSTALS);
		if (unplaced != 0) stops.add(WT_PILLARS);
		stops.add(WT_FINISH);
	}
}
