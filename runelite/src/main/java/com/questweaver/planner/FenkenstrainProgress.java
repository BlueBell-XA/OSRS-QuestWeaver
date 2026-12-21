package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class FenkenstrainProgress
{
	static final Map<Integer, Integer> BODY_PARTS = Map.of(
		ItemID.FENK_HEAD_FULL, VarbitID.FENK_HEAD, ItemID.FENK_TORSO, VarbitID.FENK_TORSO,
		ItemID.FENK_ARMS, VarbitID.FENK_ARMS, ItemID.FENK_LEGS, VarbitID.FENK_LEGS);
	private final Set<Integer> partsGiven;
	private final IntPredicate owns;
	private final int stage;
	private final boolean foundGrave;
	private final boolean cavernUnlocked;
	final boolean memorialOpen;
	final boolean shedOpen;
	final boolean towerOpen;
	final int brushLength;
	final int threadNeeded;
	final boolean needleNeeded;

	FenkenstrainProgress(Client client, IntPredicate owns, int stage)
	{
		this.owns = owns;
		this.stage = stage;
		partsGiven = BODY_PARTS.entrySet().stream().filter(part -> client.getVarbitValue(part.getValue()) > 0)
			.map(Map.Entry::getKey).collect(Collectors.toUnmodifiableSet());
		foundGrave = client.getVarbitValue(VarbitID.FENK_GARDENER_DIRECTIONS) > 0;
		cavernUnlocked = client.getVarbitValue(VarbitID.FENK_UNLOCKED_CAVERN) > 0;
		memorialOpen = client.getVarbitValue(VarbitID.FENK_COFFIN) > 0 || cavernUnlocked || stage >= 2;
		shedOpen = client.getVarbitValue(VarbitID.FENK_UNLOCKED_SHED) > 0;
		towerOpen = client.getVarbitValue(VarbitID.FENK_UNLOCKED_TOWER) > 0;
		brushLength = owns.test(ItemID.FENK_BRUSH3) ? 3 : owns.test(ItemID.FENK_BRUSH2) ? 2
			: owns.test(ItemID.FENK_BRUSH1) ? 1 : 0;
		threadNeeded = Math.max(0, 5 - client.getVarbitValue(VarbitID.FENK_THREADS_GIVEN));
		needleNeeded = client.getVarbitValue(VarbitID.FENK_NEEDLE) == 0;
	}

	boolean given(int item)
	{
		return partsGiven.contains(item);
	}

	boolean havePart(int item)
	{
		return given(item) || owns.test(item);
	}

	List<Stop> remaining(List<Stop> stops, Stop defaultHead)
	{
		Stop head = defaultHead;
		boolean recoverBrain = false;
		if (stage == 0) head = owns.test(ItemID.FENK_BRAIN) ? FEN_START : FEN_BRAIN;
		if (stage == 1)
		{
			head = FEN_STAR;
			if (havePart(ItemID.FENK_HEAD_FULL))
			{
				boolean keyReady = owns.test(ItemID.FENK_MAUSOLEUM_KEY) || cavernUnlocked;
				head = keyReady ? FEN_GRAVES : FEN_EXPERIMENT;
				if (BODY_PARTS.keySet().stream().allMatch(this::havePart)) head = FEN_BODY;
			}
			else if (owns.test(ItemID.FENK_HEAD_EMPTY) || foundGrave)
			{
				head = FEN_HEAD;
				recoverBrain = !owns.test(ItemID.FENK_BRAIN);
			}
			else if (memorialOpen) head = FEN_GARDENER;
			else if (owns.test(ItemID.FENK_STAR_AMULET)) head = FEN_MEMORIAL;
		}
		if (stage == 3)
		{
			head = owns.test(ItemID.FENK_CONDUCTOR) ? FEN_REPAIR : owns.test(ItemID.FENK_LIGHTNING_MOULD) ? FEN_CAST
				: brushLength == 3 ? FEN_MOULD : FEN_SHED;
		}
		var tail = new ArrayList<>(stops.subList(stops.indexOf(head), stops.size()));
		if (memorialOpen)
		{
			tail.remove(FEN_MEMORIAL);
		}
		else if (stage == 1 && tail.contains(FEN_EXPERIMENT) && !tail.contains(FEN_MEMORIAL))
		{
			// Digging up the head can precede opening the memorial.
			tail.add(0, FEN_MEMORIAL);
			if (!owns.test(ItemID.FENK_STAR_AMULET)) tail.add(0, FEN_STAR);
		}
		if (recoverBrain) tail.add(0, FEN_BRAIN);
		return tail;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.FEN_SHED: return Map.of(Skill.CRAFTING, 20);
			case CheckpointId.FEN_FINISH: return Map.of(Skill.THIEVING, 25);
			default: return Map.of();
		}
	}

	static boolean inCave(WorldPoint point)
	{
		return LunarProgress.in(point, 3466, 9921, 3582, 9982);
	}
}
