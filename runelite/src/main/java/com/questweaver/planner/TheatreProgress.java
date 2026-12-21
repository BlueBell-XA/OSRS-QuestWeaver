package com.questweaver.planner;

import com.questhelper.requirements.conditional.ObjectCondition;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.gameval.VarPlayerID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Quest hand-ins and Theatre progress, separate from player-controlled raid mechanics. */
final class TheatreProgress
{
	static final List<Skill> LAMP_SKILLS = List.of(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS, Skill.RANGED, Skill.MAGIC);
	static final int LAMP_MIN_LEVEL = 50;
	private final int stage;
	private final boolean crypt;
	private final boolean cave;
	private final boolean previousClear;
	private final int raidStatus;
	private final Stop room;
	private final boolean missingHead;
	private final boolean missingEggs;
	private final boolean missingBark;
	private final boolean hasAcid;
	private final boolean hasNote;
	final List<Skill> lampSkills;

	TheatreProgress(Client client, int stage, TripSupplies.Snapshot items, IntPredicate owns, WorldPoint player)
	{
		this.stage = stage;
		raidStatus = stage >= 54 ? client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS) : 0;
		previousClear = client.getVarbitValue(VarbitID.TOBQUEST_DONE_TOB) > 0
			|| client.getVarpValue(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD) > 0
			|| client.getVarpValue(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_HARD) > 0
			|| client.getVarpValue(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_STORY) > 0;
		room = raidStatus == 2 ? observeRoom(client, player) : null;
		crypt = stage >= 8 && stage <= 14 && (new ObjectCondition(ObjectID.TOBQUEST_CRYPT_EXIT).check(client)
			|| new ObjectCondition(ObjectID.TOBQUEST_CRYPT_COFFIN_OP).check(client));
		cave = stage >= 20 && stage <= 30 && (client.getVarbitValue(VarbitID.TOBQUEST_IN_INSTANCED_CAVE) == 1
			|| new ObjectCondition(ObjectID.EGGS_SPIDER02_FALLOFF03).check(client));
		boolean knownStock = items != null && (items.bank.isPresent() || !items.bankAccess);
		missingHead = knownStock && !owns.test(ItemID.TOBQUEST_HEAD);
		missingEggs = knownStock && !owns.test(ItemID.TOBQUEST_ARAXYTE_EGGS);
		missingBark = knownStock && !owns.test(ItemID.TOBQUEST_BARK);
		hasAcid = owns.test(ItemID.TOBQUEST_ACID);
		hasNote = owns.test(ItemID.TOBQUEST_NOTE);
		lampSkills = items == null || items.carried(ItemID.TOBQUEST_LAMP) == 0 ? List.of()
			: LAMP_SKILLS.stream().filter(skill -> client.getRealSkillLevel(skill) >= LAMP_MIN_LEVEL)
				.collect(java.util.stream.Collectors.toUnmodifiableList());
	}

	List<Stop> remaining(List<Stop> route)
	{
		if (stage < 54)
		{
			Stop next = nextInvestigation();
			if (!previousClear) return tail(route, next);
			var remaining = new java.util.ArrayList<>(route.subList(route.indexOf(next), route.indexOf(NIGHT_RAID)));
			remaining.add(NIGHT_RECOGNISE_CLEAR);
			remaining.add(NIGHT_FINISH);
			return List.copyOf(remaining);
		}
		if (raidStatus == 3) return List.of(NIGHT_SPECTATE, NIGHT_FINISH);
		if (raidStatus == 2)
		{
			if (stage >= 80) return List.of(NIGHT_CHEST, NIGHT_FINISH);
			return room == null ? List.of(NIGHT_RAID_CONTINUE, NIGHT_CHEST, NIGHT_FINISH) : tail(route, room);
		}
		if (stage >= 80) return List.of(NIGHT_FINISH);
		return previousClear ? List.of(NIGHT_RECOGNISE_CLEAR, NIGHT_FINISH) : tail(route, NIGHT_RAID);
	}

	private Stop nextInvestigation()
	{
		if (stage >= 46) return stage == 46 && missingBark ? NIGHT_BARK : NIGHT_BARK_REPORT;
		if (stage >= 44) return NIGHT_BARK;
		if (stage >= 40) return NIGHT_HESPORI;
		if (stage >= 38) return NIGHT_GROTTO;
		if (stage >= 30) return stage == 30 && missingEggs ? hasAcid ? NIGHT_EGGS : NIGHT_ACID : NIGHT_EGG_REPORT;
		if (stage >= 28) return hasAcid ? NIGHT_EGGS : NIGHT_ACID;
		if (stage >= 26) return NIGHT_ACID;
		if (stage >= 20) return stage >= 22 && hasNote ? NIGHT_READ_NOTE : NIGHT_NOTE;
		if (stage >= 14) return stage == 14 && missingHead ? NIGHT_COFFIN : NIGHT_HEAD;
		if (stage >= 12) return NIGHT_COFFIN;
		return stage >= 8 ? NIGHT_CRYPT : NIGHT_START;
	}

	private static List<Stop> tail(List<Stop> route, Stop start)
	{
		return route.subList(route.indexOf(start), route.size());
	}

	private static Stop observeRoom(Client client, WorldPoint player)
	{
		var local = client.getLocalPlayer();
		var world = local == null ? client.getTopLevelWorldView() : local.getWorldView();
		if (world == null || world.npcs() == null || player == null) return null;

		int nearest = 25;
		Stop room = null;
		for (var npc : world.npcs())
		{
			if (npc.getName() == null || npc.getWorldLocation() == null) continue;
			int distance = player.distanceTo(npc.getWorldLocation());
			if (distance >= nearest) continue;
			var candidate = roomFor(npc.getName());
			if (candidate == null) continue;
			room = candidate;
			nearest = distance;
		}
		return room;
	}

	static Stop roomFor(String name)
	{
		switch (name)
		{
			case "The Maiden of Sugadinti": return NIGHT_MAIDEN;
			case "Pestilent Bloat": return NIGHT_BLOAT;
			case "Nylocas Ischyros": case "Nylocas Hagios": case "Nylocas Toxobolos": case "Nylocas Vasilias":
				return NIGHT_NYLOCAS;
			case "Sotetseg": return NIGHT_SOTETSEG;
			case "Xarpus": return NIGHT_XARPUS;
			case "Verzik Vitur": return NIGHT_VERZIK;
			default: return null;
		}
	}

	boolean interior(Stop stop, WorldPoint player)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.NIGHT_CRYPT: case CheckpointId.NIGHT_COFFIN: return crypt;
			case CheckpointId.NIGHT_NOTE: case CheckpointId.NIGHT_EGGS: return cave;
			case CheckpointId.NIGHT_ACID: return sanctuary(player);
			case CheckpointId.NIGHT_GROTTO: return grotto(player);
			case CheckpointId.NIGHT_HESPORI: case CheckpointId.NIGHT_BARK: return within(player, 3500, 3350, 3514, 3364);
			case CheckpointId.NIGHT_MAIDEN: case CheckpointId.NIGHT_BLOAT: case CheckpointId.NIGHT_NYLOCAS: case CheckpointId.NIGHT_SOTETSEG: case CheckpointId.NIGHT_XARPUS:
			case CheckpointId.NIGHT_VERZIK: case CheckpointId.NIGHT_CHEST: case CheckpointId.NIGHT_RAID_CONTINUE: case CheckpointId.NIGHT_SPECTATE:
				return raidStatus >= 2;
			default: return false;
		}
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (sanctuary(point)) return NIGHT_ACID.destination;
		if (grotto(point)) return NIGHT_GROTTO.destination;
		return point;
	}

	private static boolean sanctuary(WorldPoint point)
	{
		return within(point, 3702, 9600, 3899, 9834) && point.getPlane() == 1
			|| within(point, 3785, 9765, 3840, 9805) && point.getPlane() == 2;
	}

	private static boolean grotto(WorldPoint point)
	{
		return within(point, 3430, 9731, 3451, 9748) && point.getPlane() == 1;
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
