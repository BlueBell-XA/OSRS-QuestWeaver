package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class IdesOfMilkProgress
{
	private final Client client;
	private final int stage;
	private final IntUnaryOperator owned;
	final boolean inFight;

	IdesOfMilkProgress(Client client, int stage, IntUnaryOperator owned)
	{
		this.client = client;
		this.stage = stage;
		this.owned = owned;
		var view = stage == 18 ? client.getTopLevelWorldView() : null;
		inFight = view != null && view.isInstance();
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage <= 2) stops.add(MILK_START);
		if (stage <= 3)
		{
			if (client.getVarbitValue(VarbitID.COWQUEST_GILLIE_INFORMATION) == 0) stops.add(MILK_GILLIE);
			stops.add(MILK_SETH);
		}
		if (stage <= 4 && owned.applyAsInt(ItemID.COWQUEST_HUSBANDRY_BOOK) == 0) stops.add(MILK_BOOK);
		if (stage <= 5) stops.add(MILK_CASSIUS_BOOK);
		if (stage <= 6)
		{
			if (stage == 6 && owned.applyAsInt(ItemID.COWQUEST_MILK_SAMPLE_1) == 0) stops.add(MILK_REPLACE);
			stops.add(MILK_SAMPLE_ONE);
		}
		if (stage <= 8) stops.add(MILK_SAMPLE_REPORT);
		if (stage >= 10 && stage <= 14 && owned.applyAsInt(ItemID.COWQUEST_MILK_SAMPLE_2) == 0)
			stops.add(MILK_REPLACE);
		if (stage <= 10) stops.add(MILK_DUKE);
		if (stage <= 12) stops.add(MILK_GILLIE_REPORT);
		if (stage <= 14) stops.add(MILK_SAMPLE_TWO);
		if (stage <= 16) stops.add(MILK_GILLIE_FIGHT);
		if (stage <= 18)
		{
			if (!inFight) stops.add(MILK_ENTER);
			stops.add(MILK_FIGHT);
		}
		if (stage <= 20) stops.add(MILK_VICTORY);
		stops.add(MILK_FINISH);
		return stops;
	}
}
