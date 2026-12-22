package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class GrimTalesProgress
{
	private final Client client;
	private final int stage;
	private final IntUnaryOperator owned;
	final boolean basement, mouseArea, cloud, barbarianPlanting, pendantHandedIn;
	private final boolean tower;
	private final boolean window;
	final boolean searchedPiano;
	final int potionsNeeded;

	GrimTalesProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.client = client;
		this.stage = stage;
		this.owned = owned;
		basement = within(player, 2897, 9870, 2909, 9878);
		mouseArea = within(player, 2262, 5513, 2286, 5560);
		cloud = within(player, 2130, 5522, 2156, 5547);
		tower = within(player, 2966, 3460, 2970, 3465);
		window = within(player, 2966, 3465, 2972, 3473) && player.getPlane() == 2;
		barbarianPlanting = client.getVarbitValue(VarbitID.BRUT_FARMING_PLANTING) >= 3;
		pendantHandedIn = value(VarbitID.GRIM_DWARFQUEST) >= 25;
		searchedPiano = stage > 10 || value(VarbitID.GRIM_HEAD_FOUND) > 0;
		int trials = mouseArea || value(VarbitID.GRIM_HAVE_PENDANT) > 0 || value(VarbitID.GRIM_DWARFQUEST) >= 25
			|| stage >= 12 ? 1 : 2;
		potionsNeeded = Math.max(0, trials - owned.applyAsInt(ItemID.GRIM_SHRINKING_POTION));
	}

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage < 10) out.add(GRIM_START);
		if (stage <= 10)
		{
			if (value(VarbitID.GRIM_GIVEN_FEATHER) == 0)
			{
				if (!owns(ItemID.GRIM_GRIFFIN_FEATHER))
				{
					if (value(VarbitID.GRIM_GRIFFIN_ASLEEP) == 0) out.add(GRIM_GRIFFIN);
					out.add(GRIM_FEATHER);
				}
				out.add(GRIM_FEATHER_REPORT);
			}
			addTower(out);
			if (value(VarbitID.GRIM_GIVEN_HELMET) == 0) out.add(GRIM_HELMET_REPORT);
		}
		if (stage < 20) out.add(GRIM_BEANS);
		if (stage <= 20)
		{
			int stalk = value(VarbitID.GRIM_STALK_STATE);
			if (stalk == 0) out.add(GRIM_PLANT);
			if (stalk < 2) out.add(GRIM_WATER);
		}
		if (stage <= 30)
		{
			if (!owns(ItemID.GRIM_GOLDEN_GOBLIN))
			{
				if (!cloud) out.add(GRIM_CLOUD);
				if (value(VarbitID.GRIM_GIANT_DEAD) == 0) out.add(GRIM_GLOD);
				out.add(GRIM_GOBLIN);
			}
			out.add(GRIM_GOLD_REPORT);
		}
		if (stage <= 40)
		{
			if (value(VarbitID.GRIM_STALK_STATE) < 3)
			{
				if (stage == 40 && potionsNeeded > 0)
				{
					addRootSource(out);
					out.add(GRIM_BREW);
				}
				out.add(GRIM_SHRINK_BEAN);
			}
			out.add(GRIM_CHOP);
		}
		out.add(GRIM_FINISH);
		return out;
	}

	private void addTower(List<Stop> out)
	{
		if (owns(ItemID.GRIM_HELMET) || value(VarbitID.GRIM_GIVEN_HELMET) > 0) return;
		int dwarf = value(VarbitID.GRIM_DWARFQUEST);
		boolean released = value(VarbitID.GRIM_DWARF_VIS) > 0;
		if (dwarf < 15)
		{
			if (!tower && !window) out.add(GRIM_WALL);
			if (dwarf < 10) out.add(GRIM_PIPE);
			if (!window) out.add(GRIM_BEARD);
			out.add(GRIM_RUPERT);
		}
		if (dwarf < 20) out.add(GRIM_MIAZRQA);
		if (!released && dwarf < 25 && value(VarbitID.GRIM_HAVE_PENDANT) == 0 && !owns(ItemID.GRIM_PENDANT))
		{
			if (!mouseArea)
			{
				if (potionsNeeded > 0)
				{
					addRootSource(out);
					out.add(GRIM_BREW);
				}
				out.add(GRIM_SHRINK);
			}
			out.add(GRIM_MOUSE);
		}
		if (!released) out.add(GRIM_PENDANT);
		out.add(GRIM_HELMET);
	}

	private void addRootSource(List<Stop> out)
	{
		if (owned.applyAsInt(ItemID.GRIM_TURNIP) >= potionsNeeded) return;
		// The piano yields two roots once. A resumed quest needs a repeatable source.
		if (searchedPiano)
		{
			out.add(GRIM_ROOT);
			return;
		}
		if (!basement) out.add(GRIM_BASEMENT);
		if (value(VarbitID.GRIM_PIANO_USED) == 0) out.add(GRIM_PIANO);
		out.add(GRIM_SEARCH);
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GRIM_FEATHER: return Map.of(Skill.THIEVING, 58);
			case CheckpointId.GRIM_WALL: case CheckpointId.GRIM_MOUSE: return Map.of(Skill.AGILITY, 59);
			case CheckpointId.GRIM_BREW: return Map.of(Skill.HERBLORE, 52);
			case CheckpointId.GRIM_PLANT: return Map.of(Skill.FARMING, 45);
			case CheckpointId.GRIM_CHOP: return Map.of(Skill.WOODCUTTING, 71);
			default: return Map.of();
		}
	}

	private int value(int varbit)
	{
		return client.getVarbitValue(varbit);
	}

	private boolean owns(int item)
	{
		return owned.applyAsInt(item) > 0;
	}

	private static boolean within(WorldPoint point, int x1, int y1, int x2, int y2)
	{
		return point != null && point.getX() >= x1 && point.getX() <= x2 && point.getY() >= y1 && point.getY() <= y2;
	}
}
