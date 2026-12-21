package com.questhelper.helpers.quests.makingfriendswithmyarm;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;

/** Observes only the 15 possible stone positions in the Weiss cave's instanced scene. */
public final class WeissSteppingStones
{
	private static final Set<Integer> STONES = Set.of(ObjectID.MY2ARM_CAVE_STEPPINGSTONE_0,
		ObjectID.MY2ARM_CAVE_STEPPINGSTONE_1, ObjectID.MY2ARM_CAVE_STEPPINGSTONE_2, ObjectID.MY2ARM_CAVE_STEPPINGSTONE_3,
		ObjectID.MY2ARM_CAVE_STEPPINGSTONE_4, ObjectID.MY2ARM_CAVE_STEPPINGSTONE_5);

	private WeissSteppingStones() {}

	public static boolean hasCompletePath(Client client)
	{
		WorldView view = client.getTopLevelWorldView();
		if (view == null || view.getScene() == null || view.getScene().getTiles() == null) return false;
		Tile[][][] tiles = view.getScene().getTiles();
		var stones = new HashSet<WorldPoint>();
		for (int x = 2737; x <= 2739; x++)
		{
			for (int y = 5804; y <= 5808; y++)
			{
				var point = new WorldPoint(x, y, 0);
				if (hasStone(view, tiles, point)) stones.add(point);
			}
		}
		// A straight row works, but a solid path can also turn within the three columns.
		var pending = new ArrayDeque<WorldPoint>();
		stones.removeIf(point -> {
			if (point.getY() != 5804) return false;
			pending.add(point);
			return true;
		});
		while (!pending.isEmpty())
		{
			var point = pending.removeFirst();
			if (point.getY() == 5808) return true;
			for (var next : java.util.List.of(point.dx(-1), point.dx(1), point.dy(-1), point.dy(1)))
			{
				if (stones.remove(next)) pending.addLast(next);
			}
		}
		return false;
	}

	private static boolean hasStone(WorldView view, Tile[][][] tiles, WorldPoint template)
	{
		for (WorldPoint point : WorldPoint.toLocalInstance(view, template))
		{
			LocalPoint local = LocalPoint.fromWorld(view, point);
			if (local == null || point.getPlane() != view.getPlane()) continue;
			var tile = tiles[point.getPlane()][local.getSceneX()][local.getSceneY()];
			if (tile == null || tile.getGameObjects() == null) continue;
			for (var object : tile.getGameObjects())
			{
				if (object != null && STONES.contains(object.getId())) return true;
			}
		}
		return false;
	}
}
