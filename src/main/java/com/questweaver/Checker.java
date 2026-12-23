package com.questweaver;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import net.runelite.api.Client;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

/** Tests checks against the game as it is now. Make one per read, on the client thread. Scene scans happen only when asked. */
final class Checker
{
	private final Client client;
	private final Map<Integer, Integer> bank;
	private final Memory memory;
	private final ItemContainer inventory;
	private final ItemContainer worn;
	private final WorldPoint at;
	/** Objects and ground items in the loaded scene, by ID, with where they are. */
	private Map<Integer, List<WorldPoint>> objects;
	private Map<Integer, List<WorldPoint>> ground;

	Checker(Client client, Map<Integer, Integer> bank, Memory memory)
	{
		this.client = client;
		this.bank = bank;
		this.memory = memory;
		inventory = client.getItemContainer(InventoryID.INV);
		worn = client.getItemContainer(InventoryID.WORN);
		Player player = client.getLocalPlayer();
		at = player == null ? null : WorldPoint.fromLocalInstance(client, player.getLocalLocation());
	}

	boolean holds(Step.Check check)
	{
		if (!check.once) return test(check);
		if (memory.met(check)) return true;
		boolean now = test(check);
		if (now) memory.meet(check);
		return now;
	}

	private boolean test(Step.Check check)
	{
		if (check.all != null) return check.all.stream().allMatch(this::holds);
		if (check.any != null) return check.any.stream().anyMatch(this::holds);
		if (check.not != null) return !holds(check.not);
		if (check.of != null) return compare(check, (int) check.of.stream().filter(this::holds).count());
		if (check.area != null) return inside(check.area, at);
		if (check.item != null) return items(check);
		if (check.npc != null) return npc(check);
		if (check.talking != null) return talking(check.talking);
		if (check.object != null) return placed(scanObjects(), check.object, check.within, null);
		if (check.ground != null) return placed(scanGround(), check.ground, null, check.on);
		if (check.widget != null) return widget(check);
		if (check.dialog != null) return memory.latest(true, check.talker, check.dialog) > 0;
		if (check.chat != null)
		{
			long seen = memory.latest(false, null, check.chat);
			return seen > 0 && (check.reset == null || memory.latest(false, null, check.reset) < seen);
		}
		if (check.instance != null) return client.getTopLevelWorldView().isInstance() == check.instance;
		if (check.loaded != null)
		{
			var point = new WorldPoint(check.loaded[0], check.loaded[1], check.loaded[2]);
			return LocalPoint.fromWorld(client.getTopLevelWorldView(), point) != null;
		}
		int value = check.varbit != null ? client.getVarbitValue(check.varbit) : client.getVarpValue(check.varp);
		if (check.shift != null) value >>= check.shift;
		return compare(check, value);
	}

	private static boolean compare(Step.Check check, int value)
	{
		if (check.ge != null) return value >= check.ge;
		if (check.eq != null) return value == check.eq;
		if (check.bit != null) return (value & check.bit) != 0;
		if (check.gt != null) return value > check.gt;
		if (check.lt != null) return value < check.lt;
		if (check.le != null) return value <= check.le;
		if (check.ne != null) return value != check.ne;
		return check.in != null && Arrays.stream(check.in).anyMatch(x -> x == value);
	}

	/** Areas are x1, y1, x2, y2 and a plane, or a lowest and highest plane. */
	private static boolean inside(int[] area, WorldPoint point)
	{
		if (point == null) return false;
		int low = area[4];
		int high = area.length > 5 ? area[5] : area[4];
		return point.getPlane() >= low && point.getPlane() <= high && point.getX() >= area[0] && point.getY() >= area[1]
			&& point.getX() <= area[2] && point.getY() <= area[3];
	}

	private boolean items(Step.Check check)
	{
		String where = check.where == null ? "inv,worn,bank" : check.where;
		int[] ids = check.items == null ? new int[]{check.item} : IntStream.concat(IntStream.of(check.item), Arrays.stream(check.items)).distinct().toArray();
		int count = 0;
		for (int item : ids)
		{
			count += (where.contains("inv") ? count(inventory, item) : 0) + (where.contains("worn") ? count(worn, item) : 0)
				+ (where.contains("bank") ? bank.getOrDefault(item, 0) : 0);
		}
		return count >= check.min;
	}

	private static int count(ItemContainer container, int item)
	{
		return container == null ? 0 : container.count(item);
	}

	private boolean npc(Step.Check check)
	{
		for (NPC npc : client.getTopLevelWorldView().npcs())
		{
			if (Arrays.stream(check.npc).noneMatch(id -> id == npc.getId())) continue;
			if (check.within == null) return true;
			boolean in = inside(check.within, npc.getWorldLocation());
			if (in != Boolean.TRUE.equals(check.outside)) return true;
		}
		return false;
	}

	private boolean talking(int[] ids)
	{
		Player player = client.getLocalPlayer();
		for (NPC npc : client.getTopLevelWorldView().npcs())
			if (npc.getInteracting() == player && Arrays.stream(ids).anyMatch(id -> id == npc.getId())) return true;
		return false;
	}

	private static boolean placed(Map<Integer, List<WorldPoint>> found, int[] ids, int[] within, int[] on)
	{
		for (int id : ids)
			for (WorldPoint point : found.getOrDefault(id, List.of()))
			{
				if (within != null && !inside(within, point)) continue;
				if (on != null && (point.getX() != on[0] || point.getY() != on[1] || point.getPlane() != on[2])) continue;
				return true;
			}
		return false;
	}

	private Map<Integer, List<WorldPoint>> scanObjects()
	{
		if (objects == null) scan();
		return objects;
	}

	private Map<Integer, List<WorldPoint>> scanGround()
	{
		if (ground == null) scan();
		return ground;
	}

	private void scan()
	{
		objects = new HashMap<>();
		ground = new HashMap<>();
		Scene scene = client.getTopLevelWorldView().getScene();
		if (scene == null) return;
		Tile[][] tiles = scene.getTiles()[client.getTopLevelWorldView().getPlane()];
		for (Tile[] row : tiles)
			for (Tile tile : row)
			{
				if (tile == null) continue;
				WorldPoint point = WorldPoint.fromLocalInstance(client, tile.getLocalLocation());
				Set<TileObject> found = new HashSet<>();
				if (tile.getGameObjects() != null) for (TileObject object : tile.getGameObjects()) if (object != null) found.add(object);
				for (TileObject object : new TileObject[]{tile.getWallObject(), tile.getDecorativeObject(), tile.getGroundObject()})
					if (object != null) found.add(object);
				for (TileObject object : found) objects.computeIfAbsent(object.getId(), id -> new java.util.ArrayList<>()).add(point);
				List<TileItem> items = tile.getGroundItems();
				if (items != null) for (TileItem item : items) ground.computeIfAbsent(item.getId(), id -> new java.util.ArrayList<>()).add(point);
			}
	}

	private boolean widget(Step.Check check)
	{
		Widget widget = client.getWidget(check.widget[0], check.widget[1]);
		if (widget != null && check.widget[2] >= 0) widget = widget.getChild(check.widget[2]);
		if (widget == null || widget.isHidden()) return false;
		if (check.text == null) return true;
		var texts = new java.util.ArrayList<String>();
		texts.add(widget.getText());
		if (check.children != null)
		{
			Widget[] children = widget.getStaticChildren();
			int from = check.children[0] < 0 ? 0 : check.children[0];
			int to = check.children[1] < 0 ? children.length : Math.min(children.length, check.children[1]);
			for (int i = from; i < to; i++) texts.add(children[i].getText());
		}
		for (String text : texts)
		{
			if (text == null) continue;
			String shown = Text.removeTags(client.macroExpand(text));
			for (String wanted : check.text) if (shown.contains(Text.removeTags(wanted))) return true;
		}
		return false;
	}
}
