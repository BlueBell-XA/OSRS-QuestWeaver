package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class TearsProgress
{
	final boolean roped;
	final boolean cellarShortcut;
	private final int frame;
	final boolean lit;
	private final WorldPoint player;
	private final int stage;
	private final IntPredicate owns;
	private final boolean sapphireLantern;
	private final boolean needsOil;

	TearsProgress(Client client, IntPredicate owns, int stage, WorldPoint player)
	{
		this.owns = owns;
		this.stage = stage;
		this.player = player;
		roped = client.getVarbitValue(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE) > 0;
		cellarShortcut = client.getVarbitValue(VarbitID.LOST_TRIBE_HOLE_2_DUG) > 0;
		lit = owns.test(ItemID.TOG_SAPPHIRE_LANTERN_LIT);
		sapphireLantern = lit || owns.test(ItemID.TOG_SAPPHIRE_LANTERN_UNLIT) || owns.test(ItemID.TOG_SAPPHIRE_LANTERN_EMPTY);
		boolean useUnfinished = client.getRealSkillLevel(Skill.CRAFTING) < 20 && owns.test(ItemID.BULLSEYE_LANTERN_NOLENS);
		var frames = List.of(ItemID.BULLSEYE_LANTERN_UNLIT, ItemID.BULLSEYE_LANTERN_LIT,
			ItemID.BULLSEYE_LANTERN_EMPTY, ItemID.BULLSEYE_LANTERN_NOLENS);
		frame = useUnfinished ? ItemID.BULLSEYE_LANTERN_NOLENS : frames.stream().filter(owns::test).findFirst().orElse(0);
		needsOil = sapphireLantern ? !lit && !owns.test(ItemID.TOG_SAPPHIRE_LANTERN_UNLIT)
			: frame == ItemID.BULLSEYE_LANTERN_EMPTY || frame == ItemID.BULLSEYE_LANTERN_NOLENS;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (stage == 0) route.add(TOG_START);
		if (owns.test(ItemID.TOG_BOWL))
		{
			route.add(TOG_FINISH);
			return route;
		}
		boolean stone = owns.test(ItemID.TOG_STONE);
		if (!stone && !atRocks(player))
		{
			route.addAll(lanternPreparation());
			route.add(TOG_CROSS);
		}
		if (!stone) route.add(TOG_MINE);
		route.add(TOG_CARVE);
		route.add(TOG_FINISH);
		return route;
	}

	// The same physical lantern is used in the two Chasm of Tears quests.
	List<Stop> lanternPreparation()
	{
		var route = new ArrayList<Stop>();
		if (!sapphireLantern) route.add(TOG_LENS);
		if (needsOil) route.add(TOG_OIL);
		if (!lit) route.add(TOG_LIGHT);
		return route;
	}

	boolean lensNeedsBase()
	{
		return frame != ItemID.BULLSEYE_LANTERN_NOLENS;
	}

	int frameItem()
	{
		return frame == 0 ? ItemID.BULLSEYE_LANTERN_UNLIT : frame;
	}

	boolean needsRope()
	{
		return !roped && !cellarShortcut && !DorgeshuunProgress.inSwamp(player) && !DorgeshuunProgress.inJunaRoom(player);
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.TOG_LENS: case CheckpointId.TOG_CARVE: return Map.of(Skill.CRAFTING, 20);
			case CheckpointId.TOG_LIGHT: return Map.of(Skill.FIREMAKING, 49);
			case CheckpointId.TOG_MINE: return Map.of(Skill.MINING, 20);
			default: return Map.of();
		}
	}

	static boolean atRocks(WorldPoint point)
	{
		return point != null && point.getPlane() == 2 && LunarProgress.in(point, 3209, 9486, 3238, 9508);
	}
}
