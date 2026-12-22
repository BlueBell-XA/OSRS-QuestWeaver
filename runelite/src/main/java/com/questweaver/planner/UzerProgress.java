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
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Repair and ritual progress in the shared Uzer temple. Intermediate items can be recovered after a bank visit. */
final class UzerProgress
{
	static final Map<Skill, Integer> GOLEM_XP = Map.of(Skill.CRAFTING, 1000, Skill.THIEVING, 1000);
	private final Client client;
	private final WorldPoint player;
	private final IntUnaryOperator owned;
	private final boolean storesKnown;
	final int golemPhase;
	final int stormPhase;

	UzerProgress(Client client, WorldPoint player, TripSupplies.Snapshot items, IntUnaryOperator owned, int golemPhase, int stormPhase)
	{
		this.client = client;
		this.player = player;
		this.owned = owned;
		this.golemPhase = golemPhase;
		this.stormPhase = stormPhase;
		storesKnown = items != null && (!items.bankAccess || items.bank.isPresent());
	}

	int clayNeeded()
	{
		return golemPhase >= 2 ? 0 : Math.max(0, 4 - value(VarbitID.GOLEM_CLAY));
	}

	List<Stop> golem()
	{
		var route = new ArrayList<Stop>();
		if (golemPhase == 0) route.add(GLM_START);
		if (clayNeeded() > 0) route.add(GLM_REPAIR);
		boolean earlyFeather = golemPhase < 2 && !has(ItemID.GOLEM_PHOENIXFEATHER)
			&& client.getBoostedSkillLevel(Skill.THIEVING) >= 25;
		if (earlyFeather) route.add(GLM_FEATHER);
		if (golemPhase < 3) golemResearch(route);
		if (golemPhase < 4)
		{
			if (!has(ItemID.GOLEM_STATUETTE) && value(VarbitID.GOLEM_RETRIEVED_STATUETTE) == 0
				|| golemPhase == 3 && storesKnown && !has(ItemID.GOLEM_STATUETTE))
			{
				if (!has(ItemID.GOLEM_STATUETTEKEY)) route.add(GLM_KEY);
				route.add(GLM_CABINET);
			}
			route.add(GLM_INSTALL);
		}
		if (golemPhase < 5)
		{
			if (golemPhase < 4 || value(VarbitID.GOLEM_STATUETTESTATUSD) != 2) route.add(GLM_EAST_S);
			if (golemPhase < 4 || value(VarbitID.GOLEM_STATUETTESTATUSC) != 0) route.add(GLM_EAST_N);
			if (golemPhase < 4 || value(VarbitID.GOLEM_STATUETTESTATUSB) != 1) route.add(GLM_WEST_S);
			if (golemPhase < 4 || value(VarbitID.GOLEM_STATUETTESTATUSA) != 1) route.add(GLM_WEST_N);
		}
		if (golemPhase < 6) route.add(GLM_THRONE);
		if (golemPhase < 7) route.add(GLM_REPORT);
		writeProgram(route, earlyFeather);
		return route;
	}

	private void golemResearch(List<Stop> route)
	{
		int research = value(VarbitID.GOLEM_B);
		if (research == 0)
		{
			if (!has(ItemID.GOLEM_LETTER)) route.add(GLM_LETTER);
			route.add(GLM_READ_LETTER);
		}
		if (value(VarbitID.GOLEM_SEEN_UNDERGROUND) == 0 && !inside(player)) route.add(GLM_ENTER);
		if (research < 2)
		{
			if (!has(ItemID.GOLEM_GOLEMKEY)) route.add(GLM_IMPLEMENT);
			route.add(GLM_ELISSA);
		}
		if (research < 3)
		{
			if (!has(ItemID.GOLEM_NOTES)) route.add(GLM_NOTES);
			route.add(GLM_READ_NOTES);
		}
		if (research < 4) route.add(GLM_CURATOR);
	}

	private void writeProgram(List<Stop> route, boolean earlyFeather)
	{
		boolean hasProgram = has(ItemID.GOLEM_PROGRAM);
		boolean headOpen = value(VarbitID.GOLEM_HEAD_OPEN) > 0;
		if (!headOpen && !has(ItemID.GOLEM_GOLEMKEY) && !route.contains(GLM_IMPLEMENT)) route.add(GLM_IMPLEMENT);
		if (!hasProgram)
		{
			if (!has(ItemID.GOLEM_PEN))
			{
				if (!has(ItemID.GOLEM_INK))
				{
					if (!has(ItemID.GOLEM_MUSHROOM)) route.add(GLM_MUSHROOM);
					route.add(GLM_INK);
				}
				if (!earlyFeather && !has(ItemID.GOLEM_PHOENIXFEATHER)) route.add(GLM_FEATHER);
				route.add(GLM_QUILL);
			}
			route.add(GLM_PROGRAM);
		}
		if (!headOpen) route.add(GLM_HEAD);
		route.add(GLM_FINISH);
	}

	List<Stop> storm()
	{
		var route = new ArrayList<Stop>();
		if (stormPhase == 0) route.add(STORM_START);
		boolean dyed = has(ItemID.AGRITH_SILVERLIGHT_DYED);
		if (stormPhase >= 10 && stormPhase <= 120 && storesKnown && !dyed && !has(ItemID.SILVERLIGHT))
			route.add(STORM_REPLACE);
		before(route, stormPhase, 20, STORM_BADDEN);
		if (!dyed && (stormPhase < 30 || storesKnown && stormPhase <= 120))
		{
			if (!has(ItemID.GOLEM_MUSHROOM) && !has(ItemID.GOLEM_INK)) route.add(STORM_MUSHROOM);
			route.add(STORM_DYE);
		}
		if (stormPhase < 30)
		{
			if (!has(ItemID.GOLEM_GOLEMKEY)) route.add(STORM_IMPLEMENT);
			route.add(STORM_DAVE);
		}
		before(route, stormPhase, 40, STORM_DENATH);
		if (stormPhase < 70)
		{
			if (!has(ItemID.AGRITH_SIGIL))
			{
				if (!has(ItemID.AGRITH_SIGIL_MOULD)) route.add(STORM_MOULD);
				before(route, stormPhase, 50, STORM_MATTHEW);
				route.add(STORM_SIGIL);
			}
			before(route, stormPhase, 60, STORM_GOLEM);
			if (!has(ItemID.AGRITH_BOOK)) route.add(STORM_BOOK);
			route.add(STORM_SHOW_BOOK);
		}
		before(route, stormPhase, 90, STORM_FIRST_RITUAL);
		if (stormPhase < 110) recruit(route);
		else if (stormPhase < 120 && storesKnown && !has(ItemID.AGRITH_SIGIL)) route.add(STORM_GATHER_SIGILS);
		before(route, stormPhase, 120, STORM_SUMMON);
		before(route, stormPhase, 124, STORM_BOSS);
		route.add(STORM_FINISH);
		return route;
	}

	private void recruit(List<Stop> route)
	{
		boolean dave = value(VarbitID.AGRITH_CONVINCED_DAVE) >= 2;
		boolean badden = value(VarbitID.AGRITH_BADDEN_UZER) >= 2;
		boolean reen = value(VarbitID.AGRITH_REEN_UZER) >= 2;
		if (stormPhase < 90 || sigilsToCollect() > 0) route.add(STORM_GATHER_SIGILS);
		if (!dave) route.add(STORM_DAVE_BACK);
		if (!badden) route.add(STORM_BADDEN_BACK);
		if (!reen) route.add(STORM_REEN_BACK);
		int golem = value(VarbitID.AGRITH_CONVINCED_GOLEM);
		if (golem < 1) route.add(STORM_GOLEM_BACK);
		if (golem < 2)
		{
			if (!has(ItemID.GOLEM_GOLEMKEY) && !route.contains(STORM_IMPLEMENT)) route.add(STORM_IMPLEMENT);
			route.add(STORM_REPROGRAM);
		}
		if (golem < 3) route.add(STORM_INVITE_GOLEM);
		route.add(STORM_READY);
	}

	int sigilsToCollect()
	{
		int badden = value(VarbitID.AGRITH_BADDEN_UZER) < 2 ? 1 : 0;
		int reen = value(VarbitID.AGRITH_REEN_UZER) < 2 ? 1 : 0;
		// Dave supplies one sigil as he returns. Each priest still outside needs an additional one.
		int fromDave = value(VarbitID.AGRITH_CONVINCED_DAVE) < 2 ? 1 : 0;
		return Math.max(0, 1 + badden + reen - fromDave - owned.applyAsInt(ItemID.AGRITH_SIGIL));
	}

	boolean canWearDisguise(int id)
	{
		int defence = client.getRealSkillLevel(Skill.DEFENCE);
		switch (id)
		{
			case ItemID.BLACK_CHAINBODY: case ItemID.BLACK_PLATEBODY: case ItemID.BLACK_PLATELEGS:
			case ItemID.BLACK_FULL_HELM: case ItemID.BLACK_MED_HELM:
				return defence >= 10;
			case ItemID.MYSTIC_HAT_DARK: case ItemID.MYSTIC_ROBE_BOTTOM_DARK: case ItemID.MYSTIC_ROBE_TOP_DARK:
				return defence >= 20 && client.getRealSkillLevel(Skill.MAGIC) >= 40;
			case ItemID.BLACK_DRAGONHIDE_BODY:
				return defence >= 40 && client.getRealSkillLevel(Skill.RANGED) >= 70;
			case ItemID.BLACK_DRAGONHIDE_CHAPS: case ItemID.BLACK_DRAGON_VAMBRACES:
				return client.getRealSkillLevel(Skill.RANGED) >= 70;
			default:
				return true;
		}
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GLM_REPAIR: return Map.of(Skill.CRAFTING, 20);
			case CheckpointId.GLM_KEY: case CheckpointId.GLM_FEATHER: return Map.of(Skill.THIEVING, 25);
			case CheckpointId.STORM_SIGIL: return Map.of(Skill.CRAFTING, 30);
			default: return Map.of();
		}
	}

	private static void before(List<Stop> route, int value, int threshold, Stop stop)
	{
		if (value < threshold) route.add(stop);
	}

	private int value(int varbit)
	{
		return client.getVarbitValue(varbit);
	}

	private boolean has(int id)
	{
		return owned.applyAsInt(id) > 0;
	}

	boolean insideFor(Stop stop)
	{
		return inside(player) && inside(stop.destination);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inside(point) ? GLM_ENTER.destination : point;
	}

	private static boolean inside(WorldPoint point)
	{
		return point != null && (point.getPlane() == 0 && LunarProgress.in(point, 2706, 4881, 2738, 4918)
			|| point.getPlane() == 2 && LunarProgress.in(point, 2709, 4879, 2731, 4919));
	}
}
