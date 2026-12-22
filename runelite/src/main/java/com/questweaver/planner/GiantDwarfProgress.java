package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.util.Text;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class GiantDwarfProgress
{
	static final WorldPoint ENTRANCE = new WorldPoint(2732, 3713, 0);
	static final WorldPoint BOATMAN = new WorldPoint(2842, 10129, 0);
	static final WorldPoint CITY_DOCK = new WorldPoint(2826, 10217, 0);
	static final WorldPoint CARTS = new WorldPoint(2919, 10169, 0);
	static final WorldPoint EXCHANGE = new WorldPoint(3140, 3504, 0);
	static final WorldPoint BANK = new WorldPoint(2839, 10209, 0);
	static final List<Integer> LOGS = List.of(ItemID.LOGS, ItemID.OAK_LOGS, ItemID.WILLOW_LOGS, ItemID.TEAK_LOGS,
		ItemID.MAPLE_LOGS, ItemID.MAHOGANY_LOGS, ItemID.YEW_LOGS, ItemID.MAGIC_LOGS);
	private static final Map<String, Integer> MATERIALS = Map.ofEntries(
		Map.entry("clay", ItemID.CLAY), Map.entry("copper ore", ItemID.COPPER_ORE), Map.entry("tin ore", ItemID.TIN_ORE),
		Map.entry("iron ore", ItemID.IRON_ORE), Map.entry("silver ore", ItemID.SILVER_ORE), Map.entry("gold ore", ItemID.GOLD_ORE),
		Map.entry("mithril ore", ItemID.MITHRIL_ORE), Map.entry("coal", ItemID.COAL), Map.entry("bronze bar", ItemID.BRONZE_BAR),
		Map.entry("iron bar", ItemID.IRON_BAR), Map.entry("steel bar", ItemID.STEEL_BAR), Map.entry("silver bar", ItemID.SILVER_BAR),
		Map.entry("gold bar", ItemID.GOLD_BAR), Map.entry("mithril bar", ItemID.MITHRIL_BAR));
	private static final Pattern ORDER = Pattern.compile("\\b([2-5]|two|three|four|five) (?:pieces? of |lumps? of |bars? of )?("
		+ String.join("|", MATERIALS.keySet()) + ")s?\\b");
	private static final Map<String, Integer> NUMBERS = Map.of("two", 2, "three", 3, "four", 4, "five", 5);
	private static final List<String> COMPANIES = List.of("", "Purple Pewter", "Yellow Fortune", "Blue Opal", "Green Gemstone",
		"White Chisel", "Silver Cog", "Brown Engine", "Red Axe");

	static final class Order
	{
		final String name;
		final int item;
		final int quantity;

		Order(String name, int item, int quantity)
		{
			this.name = name;
			this.item = item;
			this.quantity = quantity;
		}

		boolean ore()
		{
			return !name.endsWith(" bar");
		}
	}

	final boolean started;
	final boolean knowsThurgo;
	final boolean pieGiven;
	final boolean clothesGiven;
	final boolean bootsGiven;
	final boolean axeGiven;
	final String company;
	final Order order;
	private final boolean bookGiven;
	private final String journal;
	private final IntPredicate owns;

	GiantDwarfProgress(Client client, int stage, boolean finished, boolean knowsThurgo, IntPredicate owns, WorldPoint player)
	{
		this.started = finished || stage >= 5;
		this.knowsThurgo = knowsThurgo;
		this.owns = owns;
		pieGiven = client.getVarbitValue(VarbitID.GIANTDWARF_PIE_GIVEN) == 1;
		int model = client.getVarbitValue(VarbitID.GIANTDWARF_MODEL_STATE);
		clothesGiven = (model & 1) != 0;
		bootsGiven = (model & 2) != 0;
		axeGiven = (model & 4) != 0;
		bookGiven = client.getVarbitValue(VarbitID.GIANTDWARF_VERMUNDI_GIVENBOOK) == 1;
		int membership = client.getVarbitValue(VarbitID.GIANTDWARF_CURRENT_COMPANY);
		company = membership > 0 && membership < COMPANIES.size() ? COMPANIES.get(membership) : "";
		journal = stage == 20 && widgetText(client, InterfaceID.Questjournal.TITLE).contains("the giant dwarf")
			? journalText(client) : "";
		// Timed orders can expire or change. An open company dialogue is the evidence for its quantity.
		order = stage == 30 && atConsortium(player) ? readOrder(client) : null;
	}

	List<Stop> sculpture()
	{
		var stops = new ArrayList<Stop>();
		if (!clothesGiven && !owns.test(ItemID.DWARF_CLOTHES))
		{
			boolean startedMachine = journal.contains("i should ask vermundi, the owner of the clothes stall");
			boolean loadedMachine = journal.contains("start up the dwarven spinning machine");
			boolean hasBook = owns.test(ItemID.DWARF_LIBRARY_BOOK);
			if (!bookGiven && !hasBook)
			{
				if (!journal.contains("librarian") && !journal.contains("bookcase")) stops.add(GIANT_VERMUNDI);
				stops.add(GIANT_LIBRARY);
			}
			if (!bookGiven) stops.add(GIANT_BOOK);
			if (!startedMachine)
			{
				if (!loadedMachine) stops.add(GIANT_FUEL);
				stops.add(GIANT_LIGHT);
			}
			stops.add(GIANT_CLOTHES);
		}
		if (!bootsGiven && !owns.test(ItemID.DWARF_PERFECT_PAIR_OF_BOOTS))
		{
			if (!owns.test(ItemID.DWARF_PERFECT_LEFT_BOOT))
			{
				stops.add(GIANT_SARO);
				stops.add(GIANT_LEFT_BOOT);
			}
			stops.add(GIANT_RIGHT_BOOT);
		}
		if (!axeGiven && !owns.test(ItemID.DWARF_BATTLEAXE_NEW))
		{
			if (!owns.test(ItemID.DWARF_BATTLEAXE_SAPPHIRES))
			{
				if (!owns.test(ItemID.DWARF_BATTLEAXE_OLD) && !owns.test(ItemID.DWARF_BATTLEAXE_SHARPENED))
					stops.add(GIANT_SANTIRI);
				stops.add(GIANT_GEMS);
			}
			if (!knowsThurgo && !pieGiven && !journal.contains("mudskipper point")) stops.add(GIANT_IMCANDO);
			stops.add(GIANT_THURGO);
		}
		if (!clothesGiven || !bootsGiven || !axeGiven) stops.add(GIANT_RIKI);
		stops.add(GIANT_SCULPTOR_REPORT);
		stops.addAll(List.of(GIANT_ORDERS, GIANT_SUPPORT, GIANT_FINISH));
		return stops;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GIANT_LIGHT: return Map.of(Skill.FIREMAKING, 16);
			case CheckpointId.GIANT_LEFT_BOOT: return Map.of(Skill.THIEVING, 14);
			case CheckpointId.GIANT_RIGHT_BOOT: return Map.of(Skill.MAGIC, 33);
			case CheckpointId.GIANT_GEMS: return Map.of(Skill.CRAFTING, 12);
			default: return Map.of();
		}
	}

	private static Order readOrder(Client client)
	{
		String name = widgetText(client, InterfaceID.ChatLeft.NAME);
		boolean secretary = name.contains("secretary");
		if (!secretary && !name.contains("director")) return null;
		var matches = ORDER.matcher(widgetText(client, InterfaceID.ChatLeft.TEXT));
		if (!matches.find()) return null;
		String amount = matches.group(1);
		int quantity = amount.length() == 1 ? Integer.parseInt(amount) : NUMBERS.get(amount);
		String material = matches.group(2);
		// Decline ambiguous text and keep ore and bar orders within their verified ranges.
		if (matches.find()) return null;
		var order = new Order(material, MATERIALS.get(material), quantity);
		return secretary == order.ore() && (secretary ? quantity >= 3 : quantity <= 4) ? order : null;
	}

	private static String widgetText(Client client, int id)
	{
		return widgetText(client.getWidget(id >>> 16, id & 0xffff));
	}

	private static String journalText(Client client)
	{
		int id = InterfaceID.Questjournal.TEXTLAYER;
		Widget layer = client.getWidget(id >>> 16, id & 0xffff);
		if (layer == null || layer.isHidden()) return "";
		var text = new StringBuilder(widgetText(layer));
		Widget[] lines = layer.getStaticChildren();
		if (lines != null)
		{
			for (Widget line : lines) text.append(' ').append(widgetText(line));
		}
		return text.toString();
	}

	private static String widgetText(Widget widget)
	{
		if (widget == null || widget.isHidden() || widget.getText() == null) return "";
		return Text.removeTags(widget.getText().replaceAll("(?i)<br\\s*/?>", " ")).toLowerCase(Locale.ROOT).trim();
	}

	static boolean inCity(WorldPoint point)
	{
		return within(point, 2816, 10177, 2943, 10239) || within(point, 2901, 10150, 2943, 10177);
	}

	static boolean inCaves(WorldPoint point)
	{
		return within(point, 2762, 10121, 2804, 10164) || within(point, 2814, 10121, 2884, 10139);
	}

	static boolean atConsortium(WorldPoint point)
	{
		return point != null && point.getPlane() == 1 && within(point, 2861, 10186, 2897, 10212);
	}

	static TravelLeg crossing(WorldPoint from, WorldPoint to, boolean started)
	{
		if (from == null || to == null) return null;
		if (inCity(from))
		{
			if (inCity(to)) return null;
			if (inCaves(to) || to.distanceTo2D(ENTRANCE) < to.distanceTo2D(EXCHANGE))
				return new TravelLeg(CITY_DOCK, inCaves(to) ? BOATMAN : ENTRANCE, "River Kelda",
					"Take the boat back to the cave. Continue out through the cave to Rellekka if heading to the surface.",
					"Take the Dwarven Boatman’s boat", inCaves(to) ? 25 : 65);
			return new TravelLeg(CARTS, EXCHANGE, "Keldagrim minecart",
				"Use the Grand Exchange cart at Keldagrim’s south-east station.", "Ride the free Grand Exchange cart", 20);
		}
		if (inCity(to) && started)
		{
			if (inCaves(from))
				return new TravelLeg(BOATMAN, CITY_DOCK, "River Kelda",
					"Take the free boat to Keldagrim.", "Speak to the Dwarven Boatman", 25);
			if (from.getY() >= 6400) return null;
			var cart = new TravelLeg(EXCHANGE, CARTS, "Keldagrim minecart",
				"Use the trapdoor north-west of the Grand Exchange for the free minecart to Keldagrim.",
				"Take the free Keldagrim minecart", 20);
			var boat = new TravelLeg(ENTRANCE, CITY_DOCK, "River Kelda",
				"Enter the cave east of Rellekka and use the passage between the statues. Take the boat to Keldagrim.",
				"Take the Dwarven Boatman’s boat", 65);
			return cart.cost(from, to) <= boat.cost(from, to) ? cart : boat;
		}
		if (inCaves(from) && to.getY() < 6400)
			return new TravelLeg(from, ENTRANCE, "Keldagrim entrance cave",
				"Walk out of the passage between the statues and leave the main cave.", "Leave the Keldagrim entrance cave", 35);
		return null;
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX && point.getY() >= minY && point.getY() <= maxY;
	}
}
