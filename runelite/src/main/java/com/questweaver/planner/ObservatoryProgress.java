package com.questweaver.planner;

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

/** Retains both visits to the tunnels and reads the constellation only after observing the telescope. */
final class ObservatoryProgress
{
	static final WorldPoint ENTRANCE = new WorldPoint(2458, 3186, 0);
	static final WorldPoint TOWER = new WorldPoint(2444, 3160, 0);
	static final WorldPoint TOWER_STAIRS = new WorldPoint(2335, 9352, 0);
	static final WorldPoint RECEPTION_STAIRS = new WorldPoint(2355, 9396, 0);
	final int stage;
	final boolean inDungeon, inTower, openedGate;
	private final boolean mould, lens, looked, cutscene, checkGuard;
	private final int sign;
	private final IntUnaryOperator owned;

	ObservatoryProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.stage = stage;
		this.owned = owned;
		inDungeon = dungeon(player);
		inTower = tower(player);
		openedGate = client.getVarbitValue(VarbitID.OBSERVATORY_GATELOCK) > 0;
		mould = owned.applyAsInt(ItemID.LENS_MOULD) > 0;
		lens = owned.applyAsInt(ItemID.LENS) > 0;
		looked = stage >= 6 && client.getVarbitValue(VarbitID.OBSERVATORY_SCOPELOOKED) > 0;
		cutscene = client.getVarbitValue(VarbitID.OBSERVATORY_CUTSCENE_SEEN) > 0;
		sign = looked ? client.getVarbitValue(VarbitID.OBSERVATORY_STARSIGN) : -1;
		// Only infer that the guard has moved once the player is close enough to see the kitchen.
		var stove = new WorldPoint(2327, 9389, 0);
		var view = inDungeon && player.distanceTo(stove) <= 12 ? client.getTopLevelWorldView() : null;
		boolean exists = false;
		if (view != null && view.npcs() != null)
			for (var npc : view.npcs())
				if (npc.getId() == NpcID.QIP_OBS_GOBLIN_GUARD) exists = true;
		checkGuard = view == null || view.npcs() == null || exists;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0) stops.add(OBS_START);
		if (stage <= 1) stops.add(OBS_PLANKS);
		if (stage <= 2) stops.add(OBS_BRONZE);
		if (stage <= 3) stops.add(OBS_GLASS);
		if (stage <= 5 && !mould && !lens)
		{
			if (!inDungeon) stops.add(OBS_DESCEND);
			if (!openedGate && owned.applyAsInt(ItemID.KEEP_KEY) == 0) stops.add(OBS_KEY);
			if (checkGuard) stops.add(OBS_GUARD);
			if (!openedGate) stops.add(OBS_GATE);
			stops.add(OBS_MOULD);
		}
		if (stage <= 5)
		{
			if (inDungeon || !mould && !lens) stops.add(OBS_SURFACE);
			if (stage <= 4) stops.add(OBS_MOULD_REPORT);
			if (!lens) stops.add(OBS_MAKE_LENS);
			stops.add(OBS_LENS_REPORT);
		}
		if (!inTower)
		{
			if (!inDungeon || stage <= 5) stops.add(OBS_DESCEND_TOWER);
			stops.add(OBS_ASCEND_TOWER);
		}
		if (!cutscene && !looked) stops.add(OBS_REPAIR_SCENE);
		if (!looked) stops.add(OBS_VIEW);
		stops.add(OBS_FINISH);
		return stops;
	}

	Map<Skill, Integer> forecast()
	{
		Skill bonus;
		switch (sign)
		{
			case 1: bonus = Skill.STRENGTH; break;
			case 5: bonus = Skill.DEFENCE; break;
			case 6: bonus = Skill.HITPOINTS; break;
			case 10: bonus = Skill.ATTACK; break;
			default: return Map.of(Skill.CRAFTING, 2250);
		}
		return Map.of(Skill.CRAFTING, 2250, bonus, 875);
	}

	static boolean dungeon(WorldPoint p)
	{
		return p != null && p.getX() >= 2295 && p.getX() <= 2370 && p.getY() >= 9340 && p.getY() <= 9410;
	}

	static boolean tower(WorldPoint p)
	{
		return p != null && p.getX() >= 2433 && p.getX() <= 2448 && p.getY() >= 3154 && p.getY() <= 3169;
	}
}
