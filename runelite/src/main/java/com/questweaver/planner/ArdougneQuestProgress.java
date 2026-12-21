package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Observations for the Clock Tower, Ardougne Monastery and Handelmort mansion routes. */
final class ArdougneQuestProgress
{
	static final WorldPoint TOWER = new WorldPoint(2566, 3242, 0);
	static final WorldPoint ZOO = new WorldPoint(2621, 3261, 0);
	static final WorldPoint DEN = new WorldPoint(2561, 3222, 0);
	static final WorldPoint MANSION = new WorldPoint(2639, 3324, 0);
	static final List<Integer> COOLING_GLOVES = List.of(ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE);
	static final List<Integer> COOLANTS = List.of(ItemID.BUCKET_WATER, ItemID.JUG_WATER,
		ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE);
	static final List<Integer> CART_WOOD = List.of(ItemID.LOGS, ItemID.WOODPLANK);
	private static final String COGS_KEY = "clockTowerFittedCogs";

	enum Cog
	{
		RED(ItemID.REDCOG, ObjectID.CLOCKPOLE_RED, CW_RED, CW_RED_FIT),
		BLACK(ItemID.BLACKCOG, ObjectID.CLOCKPOLE_BLACK, CW_BLACK, CW_BLACK_FIT),
		WHITE(ItemID.WHITECOG, ObjectID.CLOCKPOLE_WHITE, CW_WHITE, CW_WHITE_FIT),
		BLUE(ItemID.BLUECOG, ObjectID.CLOCKPOLE_BLUE, CW_BLUE, CW_BLUE_FIT);

		final int item, spindle;
		final Stop collect, fit;

		Cog(int item, int spindle, Stop collect, Stop fit)
		{
			this.item = item;
			this.spindle = spindle;
			this.collect = collect;
			this.fit = fit;
		}

		int bit() { return 1 << ordinal(); }
	}

	final int towerStage, monkStage, totemStage;
	final WorldPoint player;
	private final IntUnaryOperator owned, carried;
	private final int fitted;
	private final boolean cogsKnown;

	ArdougneQuestProgress(Client client, ConfigManager config, WorldPoint player, IntUnaryOperator owned,
		IntUnaryOperator carried, int towerStage, int monkStage, int totemStage)
	{
		this.player = player;
		this.owned = owned;
		this.carried = carried;
		this.towerStage = towerStage;
		this.monkStage = monkStage;
		this.totemStage = totemStage;
		fitted = towerStage > 1 && towerStage < 5 ? fittedCogs(client, config) : 0;
		cogsKnown = Integer.bitCount(fitted) == towerStage - 1;
	}

	List<Stop> tower()
	{
		if (towerStage >= 5) return List.of(CW_FINISH);
		if (towerStage > 1 && !cogsKnown) return List.of(CW_JOURNAL);
		var stops = new ArrayList<Stop>();
		if (towerStage == 0) stops.add(CW_START);
		var cogs = new ArrayList<>(List.of(Cog.values()));
		cogs.removeIf(cog -> (fitted & cog.bit()) != 0);
		// The quest allows one cog at a time. Finish the carried cog first, then recover any banked cog.
		// Within the zoo-side tunnel, keep working on blue even after leaving the surface waypoint.
		cogs.sort(java.util.Comparator.comparingInt(cog -> carried.applyAsInt(cog.item) > 0 ? 0
			: owned.applyAsInt(cog.item) > 0 ? 1 : cog == Cog.BLUE && nearZooLadder() ? 2 : 3));
		boolean needsWater = cogs.contains(Cog.BLACK) && owned.applyAsInt(ItemID.BLACKCOG) == 0
			&& COOLANTS.stream().noneMatch(id -> owned.applyAsInt(id) > 0);
		for (Cog cog : cogs)
		{
			if (owned.applyAsInt(cog.item) == 0)
			{
				if (needsWater && (cog == Cog.BLUE || cog == Cog.BLACK))
				{
					stops.add(CW_WATER);
					needsWater = false;
				}
				if (cog == Cog.BLUE && !blueTunnel()) stops.add(CW_BLUE_LADDER);
				stops.add(cog.collect);
			}
			stops.add(cog.fit);
		}
		stops.add(CW_FINISH);
		return stops;
	}

	List<Stop> monk()
	{
		var stops = new ArrayList<Stop>();
		if (monkStage < 10) stops.add(MONK_START);
		if (monkStage <= 10)
		{
			if (owned.applyAsInt(ItemID.CHILDS_BLANKET) == 0)
			{
				if (!thievesDen(player)) stops.add(MONK_DEN);
				stops.add(MONK_BLANKET);
			}
			if (thievesDen(player) || owned.applyAsInt(ItemID.CHILDS_BLANKET) == 0) stops.add(MONK_DEN_EXIT);
			stops.add(MONK_BLANKET_HAND);
		}
		if (monkStage <= 20) stops.add(MONK_STORY);
		if (monkStage <= 30) stops.add(MONK_CEDRIC);
		if (monkStage <= 40) stops.add(MONK_WATER);
		if (monkStage <= 50) stops.add(MONK_CART);
		if (monkStage <= 60) stops.add(MONK_WOOD);
		stops.add(MONK_FINISH);
		return stops;
	}

	List<Stop> totem()
	{
		var stops = new ArrayList<Stop>();
		if (totemStage == 0) stops.add(TOT_START);
		if (totemStage <= 1)
		{
			if (owned.applyAsInt(ItemID.TRIBAL_TOTEM_LABEL) == 0) stops.add(TOT_LABEL);
			stops.add(TOT_CRATE);
		}
		if (totemStage <= 2) stops.add(TOT_DISPATCH);
		if (owned.applyAsInt(ItemID.TRIBAL_TOTEM) == 0)
		{
			if (totemStage >= 4 && sewers(player)) stops.add(TOT_SEWER_EXIT);
			if (totemStage < 4 || !mansion(player)) stops.add(TOT_TELEPORT);
			if (!mansion(player) || player.getPlane() == 0)
			{
				if (!stairway(player)) stops.add(TOT_DOOR);
				stops.add(TOT_STAIRS);
			}
			stops.add(TOT_CHEST);
		}
		if (mansion(player) || owned.applyAsInt(ItemID.TRIBAL_TOTEM) == 0) stops.add(TOT_EXIT);
		stops.add(TOT_FINISH);
		return stops;
	}

	private int fittedCogs(Client client, ConfigManager config)
	{
		int mask = 0;
		Integer previous = config == null ? null : config.getRSProfileConfiguration("questweaver", COGS_KEY, Integer.class);
		if (previous != null && previous >= 0 && previous < 16) mask = previous;
		// Read only positive, account-specific evidence. A spindle outside the scene cannot be inspected.
		if (widgetText(client, InterfaceID.Questjournal.TITLE).trim().equalsIgnoreCase("Clock Tower"))
		{
			Widget layer = widget(client, InterfaceID.Questjournal.TEXTLAYER);
			if (layer != null && !layer.isHidden())
			{
				var journal = new StringBuilder(widgetText(layer));
				for (Widget[] rows : new Widget[][] {layer.getStaticChildren(), layer.getDynamicChildren()})
					if (rows != null)
						for (Widget row : rows) journal.append(' ').append(widgetText(row));
				String text = journal.toString().toLowerCase(Locale.ROOT).replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ");
				for (Cog cog : Cog.values())
					if (text.contains("successfully placed the " + cog.name().toLowerCase(Locale.ROOT) + " cog")) mask |= cog.bit();
			}
		}
		for (Cog cog : Cog.values())
			if (visibleSpindle(client, cog)) mask |= cog.bit();
		if (config != null && mask != 0 && (previous == null || mask != previous))
			config.setRSProfileConfiguration("questweaver", COGS_KEY, mask);
		return mask;
	}

	private boolean visibleSpindle(Client client, Cog cog)
	{
		var anchor = cog.fit.destination;
		if (player == null || player.distanceTo(anchor) > 16) return false;
		var view = client.getTopLevelWorldView();
		if (view == null || view.getScene() == null) return false;
		var local = LocalPoint.fromWorld(view, anchor);
		if (local == null) return false;
		var tile = view.getScene().getTiles()[anchor.getPlane()][local.getSceneX()][local.getSceneY()];
		if (tile == null) return false;
		if (tile.getWallObject() != null && tile.getWallObject().getId() == cog.spindle) return true;
		if (tile.getDecorativeObject() != null && tile.getDecorativeObject().getId() == cog.spindle) return true;
		if (tile.getGroundObject() != null && tile.getGroundObject().getId() == cog.spindle) return true;
		for (var object : tile.getGameObjects())
			if (object != null && object.getId() == cog.spindle) return true;
		return false;
	}

	private static Widget widget(Client client, int id) { return client.getWidget(id >>> 16, id & 0xffff); }
	private static String widgetText(Client client, int id) { return widgetText(widget(client, id)); }
	private static String widgetText(Widget widget)
	{
		return widget == null || widget.isHidden() || widget.getText() == null ? "" : widget.getText();
	}

	private boolean nearZooLadder() { return blueTunnel() || player != null && player.distanceTo(ZOO) <= 14; }
	private boolean blueTunnel()
	{
		return in(player, 2614, 9625, 2622, 9662, 0) || in(player, 2611, 9647, 2613, 9661, 0)
			|| in(player, 2596, 9600, 2613, 9631, 0) || in(player, 2580, 9600, 2595, 9603, 0)
			|| in(player, 2580, 9600, 2580, 9628, 0) || in(player, 2571, 9629, 2580, 9633, 0);
	}

	boolean insideTower()
	{
		return inClockTowerCellar(player) || in(player, 2563, 3239, 2573, 3245, 1)
			|| in(player, 2563, 3239, 2573, 3245, 2);
	}

	static boolean inClockTowerCellar(WorldPoint p)
	{
		return !thievesDen(p) && in(p, 2563, 9600, 2622, 9668, 0);
	}

	static boolean covers(Stop stop)
	{
		switch (stop.quest)
		{
			case CLOCK_TOWER: case MONKS_FRIEND: case TRIBAL_TOTEM: return true;
			default: return false;
		}
	}

	static WorldPoint travelTarget(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.CW_BLACK: case CheckpointId.CW_BLACK_FIT: case CheckpointId.CW_RED: case CheckpointId.CW_WHITE: case CheckpointId.CW_WHITE_FIT: case CheckpointId.CW_BLUE_FIT:
				return TOWER;
			case CheckpointId.CW_BLUE: return ZOO;
			case CheckpointId.MONK_BLANKET: case CheckpointId.MONK_DEN_EXIT: return DEN;
			case CheckpointId.TOT_DOOR: case CheckpointId.TOT_STAIRS: case CheckpointId.TOT_CHEST: case CheckpointId.TOT_EXIT: return MANSION;
			default: return stop.destination;
		}
	}

	WorldPoint surface()
	{
		if (insideTower()) return blueTunnel() && !in(player, 2571, 9630, 2575, 9633, 0) ? ZOO : TOWER;
		if (thievesDen(player)) return DEN;
		if (mansion(player)) return MANSION;
		if (totemStage >= 4 && sewers(player)) return TOT_TELEPORT.destination;
		return player;
	}

	static boolean thievesDen(WorldPoint point) { return in(point, 2559, 9597, 2582, 9623, 0); }
	static boolean sewers(WorldPoint point) { return in(point, 2496, 9669, 2687, 9791, 0); }
	static boolean mansion(WorldPoint point)
	{
		return in(point, 2637, 3320, 2639, 3325, 0) || in(point, 2634, 3322, 2636, 3324, 0)
			|| stairway(point) || in(point, 2630, 3318, 2639, 3325, 1);
	}
	private static boolean stairway(WorldPoint point) { return in(point, 2629, 3321, 2633, 3325, 0); }

	private static boolean in(WorldPoint point, int west, int south, int east, int north, int plane)
	{
		return point != null && point.getPlane() == plane && point.getX() >= west && point.getX() <= east
			&& point.getY() >= south && point.getY() <= north;
	}
}
