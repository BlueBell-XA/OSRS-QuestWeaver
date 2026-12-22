package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Local evidence for hand-ins with several actions at the same quest journal stage. */
final class FeudProgress
{
	private final WorldPoint player;
	private final IntPredicate owns;
	private final boolean observedStores;
	final int beersLeft;
	private final int gangs;
	private final boolean banditTold;
	private final boolean jewelsHandedIn;
	private final boolean spokeBarman;
	private final int hagStage;

	FeudProgress(Client client, TripSupplies.Snapshot items, IntPredicate owns, WorldPoint player)
	{
		this.player = player;
		this.owns = owns;
		observedStores = items != null && (items.bank.isPresent() || !items.bankAccess);
		beersLeft = 3 - Math.min(3, Math.max(0, client.getVarbitValue(VarbitID.FEUD_VAR_DRINK)));
		gangs = client.getVarbitValue(VarbitID.FEUD_VAR_TALK_GANGS);
		banditTold = client.getVarbitValue(VarbitID.FEUD_VAR_COMP_GANGS) > 0;
		jewelsHandedIn = client.getVarbitValue(VarbitID.FEUD_GIVEN_JEWELS) > 0;
		spokeBarman = client.getVarbitValue(VarbitID.FEUD_VAR_DRINK_FOUND) > 0;
		hagStage = client.getVarbitValue(VarbitID.FEUD_HAG_LIST);
	}

	List<Stop> remaining(int stage)
	{
		var route = new ArrayList<Stop>();
		if (stage == 0) route.add(FEUD_START);
		if (stage < 2 || stage == 13 && observedStores)
		{
			if (!owns.test(ItemID.FEUD_DESERT_DISGUISE))
			{
				if (!owns.test(ItemID.FEUD_KARIDIAN_TURBAN) || !owns.test(ItemID.FEUD_KARIDIAN_FAKEBEARD))
					route.add(stage == 0 || player == null || player.getY() >= DesertTravel.PASS_GATE.getY() ? FEUD_GEAR : FEUD_LOCAL_GEAR);
				route.add(FEUD_DISGUISE);
			}
		}
		if (stage < 2) route.add(FEUD_BEER);
		if (stage < 3 && gangs < 2) route.add(FEUD_MENAPHITE);
		if (stage < 3 && gangs < 3) route.add(FEUD_BANDIT);
		if (stage < 4) route.add(FEUD_CAMELS);
		if (stage < 5 && !banditTold) route.add(FEUD_BANDIT_DEAL);
		if (stage < 5) route.add(FEUD_MENAPHITE_DEAL);
		if (stage < 6) route.add(FEUD_OPERATOR);
		if (stage < 7) route.add(FEUD_PICKPOCKET);
		if (stage < 9) route.add(FEUD_URCHIN);
		if (stage < 12)
		{
			if (!owns.test(ItemID.BLACKJACK_OAK)) route.add(FEUD_BLACKJACK);
			route.add(FEUD_KNOCKOUT);
		}
		if (stage < 13) route.add(FEUD_HEIST);
		if (stage < 14) route.add(FEUD_HIDE);
		if (stage < 15 && !owns.test(ItemID.FEUD_MAYORS_JEWELS)) route.add(FEUD_SAFE);
		if (stage < 16 && !jewelsHandedIn) route.add(FEUD_JEWELS);
		if (stage < 17) route.add(FEUD_TRAITOR);
		if (stage < 18 && hagStage < 2)
		{
			if (!spokeBarman) route.add(FEUD_BARMAN);
			if (hagStage == 0) route.add(FEUD_HAG);
			if (!owns.test(ItemID.BASKET_WITH_SNAKE))
			{
				if (!owns.test(ItemID.SNAKE_FLUTE) || !owns.test(ItemID.BASKET_FOR_SNAKE)) route.add(FEUD_CHARM);
				route.add(FEUD_SNAKE);
			}
			route.add(FEUD_SNAKE_HANDIN);
		}
		if (stage < 22 && !owns.test(ItemID.POISON_FROM_HAG))
		{
			if (!owns.test(ItemID.FEUD_CAMEL_POOH_BUCKET))
			{
				if (!owns.test(ItemID.SUPERHOT_KEBAB_SAUCE)) route.add(FEUD_SAUCE);
				route.add(FEUD_DUNG);
			}
			route.add(FEUD_DUNG_HANDIN);
		}
		if (stage < 23) route.add(FEUD_DRINK);
		if (stage < 24) route.add(FEUD_REPORT);
		if (stage < 25) route.add(FEUD_TOUGH_GUY);
		if (stage < 26) route.add(FEUD_CHAMPION);
		if (stage < 27) route.add(FEUD_MAYOR);
		route.add(FEUD_FINISH);
		return route;
	}

	static boolean inVilla(WorldPoint point)
	{
		return point != null && point.getPlane() == 1 && LunarProgress.in(point, 3366, 2965, 3375, 2979);
	}
}
