package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.requirements.item.ItemOnTileRequirement;
import com.questhelper.requirements.item.ItemRequirement;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class ContactProgress
{
	static final List<Skill> LAMP_SKILLS = List.of(Skill.MAGIC, Skill.RANGED, Skill.DEFENCE, Skill.ATTACK,
		Skill.STRENGTH, Skill.HITPOINTS);
	static final int LAMP_XP = 7000;
	static final List<Integer> LIT = ItemCollections.LIGHT_SOURCES.getItems().stream()
		.filter(item -> item != ItemID.LEAGUE_CLUE_COMPASS_TELEPORT).collect(Collectors.toUnmodifiableList());
	static final List<Integer> UNLIT = List.of(ItemID.BULLSEYE_LANTERN_UNLIT, ItemID.BULLSEYE_LANTERN_UNLIT_LUNAR_QUEST,
		ItemID.OIL_LANTERN_UNLIT, ItemID.CANDLE_LANTERN_UNLIT, ItemID.CANDLE_LANTERN_BLACK_UNLIT, ItemID.OIL_LAMP_UNLIT,
		ItemID.CAVE_GOBLIN_MINING_HELMET_UNLIT, ItemID.TORCH_UNLIT);
	static final WorldPoint TEMPLE = new WorldPoint(3315, 2797, 0);
	static final WorldPoint BANK = new WorldPoint(2764, 5140, 0);
	private static final ItemOnTileRequirement KERIS_ON_GROUND = new ItemOnTileRequirement(
		new ItemRequirement("Keris", ItemID.CONTACT_KERIS));

	enum Layer
	{
		SURFACE(0), BANK(6), MAZE(18), LOWER(43), CHASM(31);

		final int approachCost;

		Layer(int approachCost)
		{
			this.approachCost = approachCost;
		}
	}

	final Layer layer;
	final boolean finished;
	final boolean torchNeeded;
	final boolean tinderboxNeeded;
	final int wishes;
	final Skill lampSkill;
	private final int stage;
	private final boolean lampOwned;
	private final boolean lampAbsenceConfirmed;
	private final boolean kerisOnGround;
	private final boolean parchment;
	private final boolean lit;
	private final boolean canRelight;

	ContactProgress(Client client, int stage, boolean finished, WorldPoint player, IntUnaryOperator owned,
		IntUnaryOperator ready, boolean lampAbsenceConfirmed, Skill lampSkill)
	{
		this.stage = stage;
		this.finished = finished;
		this.lampAbsenceConfirmed = lampAbsenceConfirmed;
		this.lampSkill = lampSkill;
		layer = layer(player);
		lampOwned = owned.applyAsInt(ItemID.CONTACT_LANTERN) > 0;
		wishes = finished ? Math.max(0, 2 - client.getVarbitValue(VarbitID.CONTACT_USED_REWARD_LAMP)) : 2;
		parchment = (layer == Layer.SURFACE ? owned : ready).applyAsInt(ItemID.CONTACT_KALEEF_SCROLL) > 0;

		// Once below the bank, banked equipment cannot illuminate the next tile.
		var accessible = layer == Layer.MAZE || layer == Layer.LOWER ? ready : owned;
		lit = LIT.stream().anyMatch(item -> accessible.applyAsInt(item) > 0);
		boolean unlit = UNLIT.stream().anyMatch(item -> accessible.applyAsInt(item) > 0);
		torchNeeded = !lit && !unlit;
		boolean safeLight = LIT.stream()
			.anyMatch(item -> inextinguishable(item) && accessible.applyAsInt(item) > 0);
		tinderboxNeeded = !safeLight && accessible.applyAsInt(ItemID.TINDERBOX) == 0;
		canRelight = unlit && !tinderboxNeeded;
		var view = client.getTopLevelWorldView();
		kerisOnGround = !finished && stage >= 110 && layer == Layer.CHASM && view != null && view.getScene() != null
			&& client.getLocalPlayer() != null && KERIS_ON_GROUND.check(client);
	}

	static boolean inextinguishable(int item)
	{
		switch (item)
		{
			case ItemID.SKILLCAPE_FIREMAKING: case ItemID.SKILLCAPE_FIREMAKING_TRIMMED: case ItemID.SKILLCAPE_MAX:
			case ItemID.WINT_TORCH: case ItemID.WINT_TORCH_OFFHAND: case ItemID.SEERS_HEADBAND_EASY:
			case ItemID.SEERS_HEADBAND_MEDIUM: case ItemID.SEERS_HEADBAND_HARD: case ItemID.SEERS_HEADBAND_ELITE:
				return true;
			default:
				return item >= ItemID.ABYSSAL_LANTERN_NORMAL && item <= ItemID.ABYSSAL_LANTERN_REDWOOD && LIT.contains(item);
		}
	}

	static Layer layer(WorldPoint point)
	{
		if (point == null) return Layer.SURFACE;
		if (point.getRegionID() == 8516) return point.getPlane() == 2 ? Layer.MAZE : Layer.LOWER;
		if (point.getRegionID() == 9027 || point.getX() >= 3216 && point.getX() <= 3265
			&& point.getY() >= 9217 && point.getY() <= 9277) return Layer.CHASM;
		if (point.getX() >= 2758 && point.getX() <= 2772 && point.getY() >= 5129 && point.getY() <= 5145) return Layer.BANK;
		return Layer.SURFACE;
	}

	static boolean nearSophanem(WorldPoint point)
	{
		return point != null && surface(point).distanceTo2D(TEMPLE) <= 52;
	}

	static int transitionCost(Layer from, Layer to)
	{
		// These weights represent ladder interactions and the short walk between disconnected map layers.
		return Math.abs(from.approachCost - to.approachCost);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return layer(point) == Layer.SURFACE ? point : TEMPLE;
	}

	List<Stop> remaining()
	{
		if (finished) return rewards();
		var route = new ArrayList<Stop>();
		if (stage < 30) route.add(CT_START);
		if (stage < 40) route.add(CT_JEX);
		if (stage < 60)
		{
			if (stage < 50 && parchment) route.add(CT_READ);
			appendDescent(route, false, layer, true);
			if (stage < 50 && !parchment)
			{
				route.add(CT_NOTES);
				route.add(CT_READ);
			}
			route.add(CT_MAISA);
		}
		if (stage < 70)
		{
			appendExit(route, stage < 60 ? Layer.CHASM : layer, false);
			route.add(CT_OSMAN);
		}
		if (stage < 80) route.add(CT_PLAN);
		if (stage < 120)
		{
			appendDescent(route, true, stage < 80 ? Layer.SURFACE : layer, stage >= 60);
			if (stage < 110) route.add(CT_SCARAB);
			if (kerisOnGround) route.add(CT_KERIS);
			route.add(CT_REPORT);
		}
		else if (kerisOnGround) route.add(CT_KERIS);
		appendExit(route, stage < 120 ? Layer.CHASM : layer, true);
		route.add(CT_FINISH);
		route.add(CT_LAMP);
		return route;
	}

	private void appendDescent(List<Stop> route, boolean combat, Layer start, boolean checkLight)
	{
		if (start == Layer.CHASM) return;
		if (start == Layer.LOWER)
		{
			if (!lit && canRelight) route.add(CT_IGNITE);
			route.add(CT_PIT);
			start = Layer.MAZE;
		}
		if (start == Layer.MAZE && checkLight && !lit && !canRelight)
		{
			// Resupply at the guard in the upper room after a failed relight or an empty inventory.
			route.add(CT_RESUPPLY);
			start = Layer.BANK;
		}
		if (start == Layer.SURFACE) route.add(combat ? CT_RETURN : CT_ENTER);
		if (checkLight && (start == Layer.SURFACE || start == Layer.BANK) && (torchNeeded || tinderboxNeeded)) route.add(CT_LIGHT);
		if (checkLight && !lit && !route.contains(CT_IGNITE)) route.add(CT_IGNITE);
		if (start == Layer.SURFACE || start == Layer.BANK) route.add(combat ? CT_BOSS_MAZE : CT_MAZE);
		route.add(combat ? CT_BOSS_LADDER : CT_LADDER);
	}

	private void appendExit(List<Stop> route, Layer start, boolean finalVisit)
	{
		if ((start == Layer.LOWER || start == Layer.MAZE) && !lit && canRelight) route.add(CT_IGNITE);
		if (start == Layer.LOWER) route.add(CT_PIT);
		if (start == Layer.CHASM) route.add(finalVisit ? CT_CHASM_UP : CT_FIRST_CHASM_UP);
		if (start == Layer.CHASM || start == Layer.MAZE || start == Layer.LOWER)
			route.add(finalVisit ? CT_MAZE_UP : CT_FIRST_MAZE_UP);
		if (start != Layer.SURFACE) route.add(finalVisit ? CT_BANK_UP : CT_FIRST_BANK_UP);
	}

	List<Stop> rewards()
	{
		if (wishes == 0) return List.of();
		if (lampOwned) return List.of(CT_LAMP);
		// Confirm recovery for an unused lamp. A missing partly spent lamp does not fund a new forecast.
		return wishes == 2 && stage >= 130 && lampAbsenceConfirmed ? List.of(CT_REPLACE_LAMP, CT_LAMP) : List.of();
	}
}
