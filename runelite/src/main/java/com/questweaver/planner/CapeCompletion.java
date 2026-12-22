package com.questweaver.planner;

import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** The reward purchase is a player action after the game confirms the live quest-point maximum. */
final class CapeCompletion
{
	static final int PRICE = 99_000;
	static final int REWARD_SLOTS = 2;
	static final WorldPoint SELLER = new WorldPoint(3088, 3253, 0);
	static final WorldPoint DRAYNOR_BANK = new WorldPoint(3092, 3245, 0);
	private static final List<Integer> CAPES = List.of(ItemID.SKILLCAPE_QP, ItemID.SKILLCAPE_QP_TRIMMED);

	private CapeCompletion() {}

	static boolean eligible(Client client)
	{
		int maximum = client.getVarbitValue(VarbitID.QP_MAX);
		return maximum > 0 && client.getVarpValue(VarPlayerID.QP) == maximum;
	}

	static boolean observedCape(TripSupplies.Snapshot items)
	{
		return items != null && CAPES.stream().anyMatch(id -> items.carried(id) > 0 || items.banked(id) > 0
			|| items.equipment.stream().anyMatch(stack -> stack.itemId == id));
	}
}
