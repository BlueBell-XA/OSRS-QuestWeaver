package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The quest journal, Ana's position flags and carried items can advance independently. */
final class TouristProgress
{
	static final WorldPoint CAMP_GATE = new WorldPoint(3273, 3029, 0);
	static final List<Integer> DESERT_CLOTHES = List.of(ItemID.DESERT_SHIRT, ItemID.DESERT_ROBE, ItemID.DESERT_BOOTS);
	static final List<Integer> SLAVE_CLOTHES = List.of(ItemID.SLAVE_SHIRT, ItemID.SLAVE_ROBE, ItemID.SLAVE_BOOTS);
	static final int REWARD_XP = 4650;
	static final Set<Skill> REWARD_SKILLS = Set.of(Skill.AGILITY, Skill.FLETCHING, Skill.SMITHING, Skill.THIEVING);
	private final WorldPoint player;
	private final IntPredicate owns;
	private final boolean confirmedStores;
	private final boolean anaFree;
	private final boolean anaInBarrel;
	private final boolean emptyBarrel;
	private final boolean anaSent;
	private final boolean anaAtSurfaceBarrel;
	private final boolean anaOnCart;
	private final boolean driverAgreed;
	private final boolean siadDistracted;
	final boolean gateKey;
	final boolean keyringOnly;
	final boolean inCamp;
	final boolean inMine;
	final boolean jailed;
	final boolean forcedMining;

	TouristProgress(Client client, TripSupplies.Snapshot items, IntPredicate owns, WorldPoint player)
	{
		this.player = player;
		this.owns = owns;
		confirmedStores = items != null && (items.bank.isPresent() || !items.bankAccess);
		anaFree = client.getVarbitValue(VarbitID.TOURTRAP_ANA_VISIBLE_SHANTY_PASS) > 0;
		anaInBarrel = owns.test(ItemID.THANAINABARREL);
		emptyBarrel = owns.test(ItemID.THMINEBARREL_EMPTY);
		anaSent = client.getVarbitValue(VarbitID.TOURTRAP_QIP_ANA_STATE) == 1;
		anaAtSurfaceBarrel = client.getVarbitValue(VarbitID.TOURTRAP_QIP_ANA_WINCHSIDE_BARREL) == 1;
		anaOnCart = client.getVarbitValue(VarbitID.TOURTRAP_QIP_FLATBACK_CART_ANA) == 1;
		var chat = client.getWidget(InterfaceID.ChatLeft.TEXT);
		driverAgreed = chat != null && chat.getText() != null && chat.getText().contains("get in the cart or I'll go without you");
		siadDistracted = List.of(InterfaceID.Messagebox.TEXT, InterfaceID.ChatLeft.TEXT, InterfaceID.ChatRight.TEXT)
			.stream().map(client::getWidget).filter(Objects::nonNull)
			.map(Widget::getText).filter(Objects::nonNull)
			.anyMatch(text -> text.contains("looks quite distracted") || text.contains("salty sea dog"));
		gateKey = owns.test(ItemID.METAL_KEY);
		keyringOnly = !gateKey && owns.test(ItemID.FAVOUR_KEY_RING);
		inCamp = inCamp(player);
		inMine = inMine(player);
		jailed = jailed(player);
		forcedMining = LunarProgress.in(player, 3283, 9427, 3292, 9454);
	}

	List<Stop> remaining(int stage)
	{
		if (stage >= 27 || anaFree) return List.of(TOUR_FINISH);

		var route = new ArrayList<Stop>();
		if (stage == 0) route.add(TOUR_START);
		if (jailed) route.add(TOUR_CAST_OFF);
		if (forcedMining) route.add(TOUR_PRISON_WORK);
		if (stage < 4 && !gateKey) route.add(TOUR_CAPTAIN);
		boolean replaceBedabinKey = stage >= 11 && stage < 13 && confirmedStores
			&& !owns.test(ItemID.THBEDOBINKEY) && !owns.test(ItemID.THCAPTPLANS);
		if (inCamp && !jailed && missingGateKey() && (stage == 10 || replaceBedabinKey
			|| stage >= 11 && stage < 13 && owns.test(ItemID.THCAPTPLANS)))
		{
			route.add(TOUR_RECOVER_KEY);
		}
		if (replaceBedabinKey) route.add(TOUR_SHABIM);
		boolean reenter = !inCamp && !inMine || jailed;
		if (stage < 8 || stage >= 8 && stage < 10 && reenter || stage >= 11 && stage < 13 && reenter
			&& !owns.test(ItemID.THCAPTPLANS))
		{
			prepareCamp(route, stage);
		}
		if (stage < 8 && !SLAVE_CLOTHES.stream().allMatch(owns::test)) route.add(TOUR_CLOTHES);
		if (stage < 10) route.add(TOUR_MINE);
		if (stage < 11) route.add(TOUR_SHABIM);
		if (stage < 13)
		{
			if (!owns.test(ItemID.THCAPTPLANS))
			{
				if (stage <= 11 && !siadDistracted) route.add(TOUR_SIAD);
				route.add(TOUR_PLANS);
			}
			route.add(TOUR_REPORT_PLANS);
		}
		if (stage < 16 && !owns.test(ItemID.THPROTODART))
		{
			if (!owns.test(ItemID.THPROTODARTTIP) && (stage < 14 || confirmedStores)) route.add(TOUR_SMITH);
			route.add(TOUR_FLETCH);
		}
		if (stage < 16 || stage == 16 && confirmedStores && !owns.test(ItemID.TENTIPINEAPPLE))
			route.add(TOUR_PINEAPPLE);
		if (stage <= 16)
		{
			if (stage <= 15 || reenter) prepareCamp(route, stage);
			route.add(TOUR_BRIBE_GUARD);
		}
		else if (reenter && !anaOutsideCamp()) prepareCamp(route, stage);

		addRescue(route, stage);
		route.add(TOUR_FINISH);
		return route;
	}

	private void prepareCamp(List<Stop> route, int stage)
	{
		var keyRecovery = inCamp && !jailed ? TOUR_RECOVER_KEY : TOUR_RECOVER_GATE;
		if (stage >= 4 && missingGateKey() && !route.contains(keyRecovery))
			route.add(keyRecovery);
		if ((!inCamp || jailed) && !route.contains(TOUR_GATE)) route.add(TOUR_GATE);
	}

	private boolean missingGateKey()
	{
		return confirmedStores && !gateKey && !keyringOnly;
	}

	private void addRescue(List<Stop> route, int stage)
	{
		boolean reachedSurface = stage >= 22;
		boolean west = LunarProgress.in(player, 3283, 9409, 3314, 9427);
		boolean east = LunarProgress.in(player, 3315, 9416, 3326, 9470)
			|| LunarProgress.in(player, 3293, 9429, 3314, 9470);
		boolean workingUnderground = !reachedSurface && !anaAtSurfaceBarrel && !anaOnCart && !anaOutsideCamp();
		if (workingUnderground)
		{
			if (stage < 17 || !west && !east && !forcedMining) route.add(TOUR_DEEP);
			if (!anaSent && !anaInBarrel)
			{
				if (!emptyBarrel) route.add(TOUR_BARREL);
				if (!east) route.add(TOUR_CART_IN);
				route.add(TOUR_FIND_ANA);
			}
			if (!anaSent && (!anaInBarrel || east)) route.add(TOUR_SEND_CART);
			if (east || !anaSent && !anaInBarrel) route.add(TOUR_CART_BACK);
			if (!anaInBarrel || east) route.add(TOUR_FETCH_BARREL);
			route.add(TOUR_SEND_WINCH);
		}
		if (inMine || workingUnderground)
			route.add(TOUR_ASCEND);
		if (!anaOnCart && !anaOutsideCamp())
		{
			if (workingUnderground || !anaInBarrel)
			{
				if (!anaAtSurfaceBarrel) route.add(TOUR_WINCH);
				route.add(TOUR_FETCH_SURFACE);
			}
			route.add(TOUR_LOAD_CART);
		}
		if (!anaOutsideCamp())
		{
			if (!driverAgreed) route.add(TOUR_DRIVER);
			route.add(TOUR_ESCAPE);
		}
	}

	private boolean anaOutsideCamp()
	{
		return anaInBarrel && !inCamp && !inMine && !jailed;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.TOUR_SMITH: return Map.of(Skill.SMITHING, 20);
			case CheckpointId.TOUR_FLETCH: return Map.of(Skill.FLETCHING, 10);
			default: return Map.of();
		}
	}

	boolean staysInside(Stop stop)
	{
		return (inCamp || inMine || jailed) && stop != TOUR_START && stop != TOUR_SMITH && stop != TOUR_FINISH;
	}

	static boolean inCamp(WorldPoint point)
	{
		return LunarProgress.in(point, 3274, 3014, 3305, 3037);
	}

	static boolean jailed(WorldPoint point)
	{
		if (point == null || point.getPlane() != 0) return false;
		return LunarProgress.in(point, 3282, 3031, 3287, 3037) || LunarProgress.in(point, 3273, 3037, 3281, 3039);
	}

	static boolean inMine(WorldPoint point)
	{
		return LunarProgress.in(point, 3266, 9408, 3326, 9470);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inMine(point) ? CAMP_GATE : point;
	}
}
