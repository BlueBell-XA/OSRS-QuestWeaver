package com.questweaver.planner;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

import com.questhelper.requirements.util.Port;
import com.questweaver.planner.LumbridgeTrip.Stop;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Sailing tutorial observations used by the route, travel handoff and supply advice. */
final class PandemoniumProgress
{
	static final WorldPoint WRECK = new WorldPoint(3031, 3039, 0);
	static final WorldPoint PUB = new WorldPoint(3050, 2966, 0);
	static final WorldPoint JIM = new WorldPoint(3059, 2979, 0);
	static final WorldPoint CAPTAIN = new WorldPoint(3027, 3218, 0);
	static final WorldPoint SARIM_DOCK = Port.PORT_SARIM.getGangplankLocation();
	static final WorldPoint SARIM_LEDGER = new WorldPoint(3028, 3194, 0);
	static final WorldPoint ISLAND_DOCK = Port.PANDEMONIUM.getGangplankLocation();
	static final WorldPoint ISLAND_LEDGER = new WorldPoint(3061, 2985, 0);
	// Approximate weight of a crossing in land-route cost units.
	static final int ISLAND_PASSAGE = 210;

	final boolean boarded;
	final boolean shipyard;
	final boolean salvagingCutscene;
	final boolean holdingCargo;
	final int occupiedHands;
	final int unclaimedRepairKitSlots;
	private final boolean cargoTaken;
	private final boolean cargoDelivered;
	private final boolean reachedWreck;
	private final boolean sailing;
	private final boolean atSarim;
	private final boolean atHomeDock;
	private final boolean onIsland;
	private final boolean useCharm;
	private final int stage;

	PandemoniumProgress(Client client, WorldPoint point, int stage, boolean useCharm)
	{
		this.stage = stage;
		this.useCharm = useCharm;
		boarded = client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT) == 1;
		shipyard = client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_SHIPYARD_MODE) == 1;
		salvagingCutscene = stage >= 14 && stage < 16 && client.getVarbitValue(VarbitID.CUTSCENE_STATUS) == 1;
		int lastDock = client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK);
		atSarim = lastDock == Port.PORT_SARIM.getId() && atSarimDock(point);
		atHomeDock = lastDock == Port.PANDEMONIUM.getId() && atIslandDock(point);
		onIsland = onIsland(point);
		reachedWreck = client.getVarbitValue(VarbitID.SAILING_INTRO_REACHED_WRECK) == 1;
		sailing = client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_HELM_STATUS) == 2
			&& client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_BOAT_MOVE_MODE) > 0;
		holdingCargo = client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO) == 1;
		cargoTaken = client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_CARGO_TAKEN) > 0;
		cargoDelivered = client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_CARGO_DELIVERED) > 0;
		occupiedHands = TripSupplies.occupiedHands(client);
		unclaimedRepairKitSlots = client.getVarbitValue(VarbitID.SAILING_INTRO_RECEIVED_REPAIRKITS) == 0 ? 2 : 0;
	}

	Stop next(TripSupplies.Snapshot items)
	{
		if (stage < 4) return PAND_START;
		if (stage < 6) return PAND_BOARD;
		if (stage < 8) return boarded ? PAND_BRIEF : PAND_BOARD;
		if (stage < 16)
		{
			if (salvagingCutscene) return PAND_SALVAGE;
			if (!boarded) return PAND_BOARD;
			if (reachedWreck) return stage >= 14 ? PAND_SALVAGE : PAND_WRECK_BRIEF;
			return sailing ? PAND_WRECK : PAND_HELM;
		}
		switch (stage)
		{
			case 16: case 17: return PAND_STEVE;
			case 18: case 19: return PAND_ANNE;
			case 20: case 21: return PAND_RIBS;
			case 22: case 23: return PAND_CUP;
			case 24: case 25: case 26: case 27:
				if (items != null && items.carried(ItemID.SAILING_INTRO_CUP) == 0
					&& items.banked(ItemID.SAILING_INTRO_CUP) == 0) return PAND_REPLACE_CUP;
				return stage < 26 ? PAND_JIM : PAND_RAFT;
			case 28: case 29: return PAND_BUILD;
			case 30: case 31: return PAND_LOG;
			case 32: case 33: return PAND_JOB;
			case 34: case 35: return PAND_RAFT_BOARD;
			case 36: case 37: case 38: case 39: case 40: case 41: case 42: case 43: return cargo();
			case 44: case 45: return PAND_REPORT;
			case 46: case 47: return PAND_GROG;
			default: return PAND_FINISH;
		}
	}

	private Stop cargo()
	{
		if (cargoDelivered) return PAND_REPORT;
		if (holdingCargo)
		{
			if (atHomeDock || onIsland) return boarded ? PAND_SHORE_HOME : PAND_DELIVER;
			return PAND_LOAD;
		}
		if (cargoTaken) return atHomeDock || onIsland && !boarded ? PAND_UNLOAD : PAND_SAIL_HOME;
		if (atSarim) return boarded ? PAND_SHORE_SARIM : PAND_COLLECT;
		return PAND_SAIL_SARIM;
	}

	TravelLeg recovery(Stop stop, WorldPoint from)
	{
		if (stage < 16 || boarded || shipyard || onIsland || from == null || !onIsland(stop.destination)
			|| stop == PAND_SAIL_HOME) return null;
		int fare = useCharm ? 0 : 30;
		return new TravelLeg(CAPTAIN, ISLAND_DOCK, "Captain Tobias at Port Sarim",
			useCharm ? "Equip your activated ring of charos and ask to sail to the Pandemonium."
				: "Ask one of the Port Sarim sailors for passage to the Pandemonium for 30 coins.",
			"Take the boat to the Pandemonium", 35, fare);
	}

	boolean interior()
	{
		return boarded || shipyard || salvagingCutscene;
	}

	static boolean onIsland(WorldPoint point)
	{
		return LunarProgress.in(point, 3028, 2963, 3069, 3005) || atIslandDock(point);
	}

	static boolean atIslandDock(WorldPoint point)
	{
		return LunarProgress.in(point, 3065, 2974, 3084, 2998);
	}

	static boolean atSarimDock(WorldPoint point)
	{
		return LunarProgress.in(point, 3025, 3183, 3061, 3208);
	}
}
