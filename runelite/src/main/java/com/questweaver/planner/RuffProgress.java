package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Follower and direction cues are transient. Den inspections and the quest phase are durable. */
final class RuffProgress
{
	static final List<Integer> PUPPIES = List.of(ItemID.DOGQ_PUPPY_ONE_OBJECT, ItemID.DOGQ_PUPPY_TWO_OBJECT,
		ItemID.DOGQ_PUPPY_THREE_OBJECT);
	private final int stage;
	final boolean following, inDen, inFight;
	private final boolean bedding, box, newspaper, stuffedDog;
	final int puppiesMissing;

	RuffProgress(Client client, int stage, IntUnaryOperator carried, IntUnaryOperator owned)
	{
		this.stage = stage;
		following = client.getVarpValue(VarPlayerID.FOLLOWER_NPC) >>> 16 == NpcID.DOGQ_STRAY_DOG_FOLLOWER;
		inDen = client.getVarbitValue(VarbitID.DOGQ_STRAY_FOLLOWER) == 1;
		var view = stage == 90 ? client.getTopLevelWorldView() : null;
		inFight = view != null && view.isInstance();
		bedding = client.getVarbitValue(VarbitID.DOGQ_STRAY_DEN_1) > 0;
		box = client.getVarbitValue(VarbitID.DOGQ_STRAY_DEN_3) > 0;
		newspaper = client.getVarbitValue(VarbitID.DOGQ_STRAY_DEN_2) > 0;
		stuffedDog = owned.applyAsInt(ItemID.DOGQ_STUFFED_DOG) > 0;
		puppiesMissing = (int) PUPPIES.stream().filter(id -> carried.applyAsInt(id) == 0).count();
	}

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage <= 5) out.add(RUFF_START);
		if (stage <= 10) out.add(RUFF_GERTRUDE);
		if (stage <= 15) out.add(RUFF_GUARD);
		if (stage <= 20) out.add(RUFF_DEN_TRAIL);
		if (stage <= 25)
		{
			if (!box) out.add(RUFF_BOX);
			if (!newspaper) out.add(RUFF_NEWS);
			if (!bedding) out.add(RUFF_BEDDING);
		}
		if (stage <= 30) out.add(RUFF_SCENT);
		if (stage <= 40) out.add(RUFF_GUILD_TRAIL);
		if (stage <= 50 || stage == 55 && !following) out.add(stage >= 45 && inDen ? RUFF_RECOVER_DOG : RUFF_GUILD_DOG);
		if (stage <= 55) out.add(RUFF_PICKLENOSE);
		if (stage <= 65 && !stuffedDog) out.add(RUFF_SEW);
		if (stage <= 66) out.add(RUFF_TRADE);
		if (stage <= 70) out.add(RUFF_PUG);
		if (stage <= 75) out.add(RUFF_LAST_SCENT);
		if (stage <= 85) out.add(RUFF_WALL);
		if (stage <= 90)
		{
			if (!inFight) out.add(RUFF_CHALLENGE);
			out.add(RUFF_OUTLAWS);
		}
		if (stage <= 105) out.add(RUFF_REUNITE);
		if (stage < 110 || puppiesMissing > 0) out.add(RUFF_PUPPIES);
		if (stage <= 110) out.add(RUFF_DEN_GOODBYE);
		out.add(RUFF_FINISH);
		return out;
	}
}
