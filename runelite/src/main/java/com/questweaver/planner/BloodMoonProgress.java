package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Observations that change the next route visit through the final Myreque quest. */
final class BloodMoonProgress
{
	static final WorldPoint CASTLE_ARRIVAL = new WorldPoint(3168, 7707, 0);
	private static final WorldPoint COURTYARD = new WorldPoint(3567, 3358, 0);

	private final int stage;
	private final boolean inVampyrium;
	private final boolean inCutscene;
	private final boolean foundCog;
	private final boolean hasStew;
	private final boolean hasDiamondSickle;
	private final boolean hasEnchantedSickle;
	private final boolean hasEnhancedSickle;
	private final boolean hasHallowedFlail;
	final boolean castleTeleportUnlocked;

	BloodMoonProgress(Client client, int stage, IntPredicate owns)
	{
		this.stage = stage;
		inVampyrium = client.getVarbitValue(VarbitID.IN_VAMPYRIUM) == 1;
		inCutscene = client.getVarbitValue(VarbitID.CUTSCENE_STATUS) == 1;
		foundCog = client.getVarbitValue(VarbitID.MYQ6_VANESCULA_DRAKAN_FOUND_THE_COG) == 1
			|| owns.test(ItemID.SANGVESTI_COG);
		hasStew = owns.test(ItemID.MYQ6_STEW);
		hasDiamondSickle = owns.test(ItemID.SILVER_SICKLE_DIAMOND);
		hasEnchantedSickle = owns.test(ItemID.SILVER_SICKLE_DIAMOND_ENCHANTED);
		hasEnhancedSickle = owns.test(ItemID.BLISTERWOOD_SICKLE_ENHANCED);
		hasHallowedFlail = owns.test(ItemID.HALLOWED_FLAIL);
		castleTeleportUnlocked = client.getVarbitValue(VarbitID.CASTLE_DRAKAN_TELEPORT) > 0;
	}

	Stop next()
	{
		if (stage == 66 || stage == 68) return castleTeleportUnlocked ? BLOOD_PORTAL : BLOOD_CASTLE_SHRINE;
		if (stage == 84 && foundCog) return BLOOD_BRIDGE;
		if ((stage == 102 || stage == 104) && hasStew) return BLOOD_FEED;
		if (stage == 110)
		{
			if (hasHallowedFlail) return BLOOD_HELP_ALLIES;
			if (hasEnhancedSickle) return BLOOD_HALLOWED_FLAIL;
			if (hasEnchantedSickle) return BLOOD_CARVE;
			return hasDiamondSickle ? BLOOD_ENCHANT : BLOOD_DIAMOND;
		}
		return null;
	}

	static boolean castleLobby(WorldPoint point)
	{
		return within(point, 3146, 7699, 3172, 7724);
	}

	static TravelLeg medallion(WorldPoint from, WorldPoint to)
	{
		if (!castleLobby(to) || castleLobby(from) || from == null || from.getPlane() != 0
			|| from.getY() < 2900 || from.getY() >= 3520) return null;
		return new TravelLeg(from, CASTLE_ARRIVAL, "Drakan’s medallion", "Teleport to Castle Drakan with the medallion.",
			"Teleport to Castle Drakan", 12);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (within(point, 3088, 7433, 3119, 7479) || within(point, 3164, 7447, 3196, 7469)
			|| within(point, 3142, 7569, 3187, 7595) || within(point, 2838, 7380, 2853, 7400))
			return CASTLE_ARRIVAL;
		return point;
	}

	boolean interior(Stop stop, WorldPoint player)
	{
		if (player == null) return false;
		if (inCutscene) return true;
		switch (stop.ordinal())
		{
			case CheckpointId.BLOOD_IVAN: case CheckpointId.BLOOD_HIDEOUT_SHRINE: case CheckpointId.BLOOD_AMBUSH_REPORT:
				return within(player, 3588, 9609, 3606, 9619);
			case CheckpointId.BLOOD_AMBUSH:
				return within(player, 3561, 3347, 3589, 3367) || within(player, 3588, 9609, 3606, 9619);
			case CheckpointId.BLOOD_MANOR:
				return within(player, 3714, 3351, 3737, 3366)
					|| TheatreProgress.surface(player).equals(Stop.NIGHT_ACID.destination);
			case CheckpointId.BLOOD_PATER: case CheckpointId.BLOOD_JOURNAL: case CheckpointId.BLOOD_DISCUSS_JOURNAL: case CheckpointId.BLOOD_PATER_MONKS: case CheckpointId.BLOOD_PATER_BOOKS: case CheckpointId.BLOOD_WRITINGS:
				return within(player, 3402, 9880, 3443, 9907) || within(player, 3408, 3483, 3419, 3494);
			case CheckpointId.BLOOD_TOMB: case CheckpointId.BLOOD_TUNNEL:
				return within(player, 3485, 9853, 3516, 9879) || within(player, 3402, 9880, 3443, 9907);
			case CheckpointId.BLOOD_DAEYALT: case CheckpointId.BLOOD_CASTLE_SHRINE: case CheckpointId.BLOOD_PORTAL:
				return inVampyrium || castleLobby(player) || surface(player) != player || within(player, 3485, 9853, 3516, 9879);
			case CheckpointId.BLOOD_CASTLE_GALLERY: case CheckpointId.BLOOD_CASTLE_FREE: case CheckpointId.BLOOD_CASTLE_IVAN: case CheckpointId.BLOOD_STOCKPILE:
			case CheckpointId.BLOOD_LEAVE_CASTLE: case CheckpointId.BLOOD_COG: case CheckpointId.BLOOD_BRIDGE: case CheckpointId.BLOOD_DRAKAN_ONE: case CheckpointId.BLOOD_FOREST:
			case CheckpointId.BLOOD_EFARITAY: case CheckpointId.BLOOD_STEW: case CheckpointId.BLOOD_FEED: case CheckpointId.BLOOD_DIAMOND: case CheckpointId.BLOOD_ENCHANT:
			case CheckpointId.BLOOD_CARVE: case CheckpointId.BLOOD_HALLOWED_FLAIL: case CheckpointId.BLOOD_HELP_ALLIES: case CheckpointId.BLOOD_DEFEND: case CheckpointId.BLOOD_DRAKAN_TWO:
			case CheckpointId.BLOOD_FINAL_SUPPLIES: case CheckpointId.BLOOD_FINAL_FIGHT:
				return inVampyrium;
			case CheckpointId.BLOOD_CASTLE_REPORT:
				return castleLobby(player) || within(player, 2838, 7380, 2853, 7400);
			case CheckpointId.BLOOD_BURGH: case CheckpointId.BLOOD_DRAKAN_THREE: case CheckpointId.BLOOD_DRAKAN_REPORT:
				return within(player, 3489, 9622, 3500, 9632) || player.getRegionID() == 15858;
			case CheckpointId.BLOOD_THEATRE_FIGHT: return within(player, 3155, 7960, 3180, 7980);
			case CheckpointId.BLOOD_WYRD: return player.getRegionID() == 11892;
			case CheckpointId.BLOOD_WOODS: case CheckpointId.BLOOD_FINISH: return inVampyrium || SinsProgress.graveyard(player);
			default: return false;
		}
	}

	static WorldPoint ambushArrival()
	{
		return COURTYARD;
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
