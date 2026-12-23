package com.questhelper;

import com.google.gson.*;
import com.questhelper.questhelpers.BasicQuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.requirements.Requirement;
import com.questhelper.requirements.conditional.Conditions;
import com.questhelper.requirements.item.ItemRequirement;
import com.questhelper.requirements.item.ItemRequirements;
import com.questhelper.requirements.util.LogicType;
import com.questhelper.requirements.util.Operation;
import com.questhelper.requirements.var.VarbitRequirement;
import com.questhelper.requirements.var.VarplayerRequirement;
import com.questhelper.requirements.zone.Zone;
import com.questhelper.requirements.zone.ZoneRequirement;
import com.questhelper.steps.ConditionalStep;
import com.questhelper.steps.DetailedQuestStep;
import com.questhelper.steps.QuestStep;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import net.runelite.api.coords.WorldPoint;

/** Writes each Quest Helper guide's steps, with the conditions that choose between them, as data. */
public class QhWalk extends MockedTest
{
	static final Map<String, Integer> unknown = new TreeMap<>();
	static int converted;

	static Object get(Object o, String name)
	{
		for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass())
		{
			try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f.get(o); }
			catch (NoSuchFieldException e) { continue; }
			catch (IllegalAccessException e) { throw new IllegalStateException(e); }
		}
		throw new IllegalStateException(o.getClass() + " has no " + name);
	}

	static String op(Operation operation)
	{
		switch (operation)
		{
			case GREATER: return "gt";
			case LESS: return "lt";
			case LESS_EQUAL: return "le";
			case EQUAL: return "eq";
			case GREATER_EQUAL: return "ge";
			default: return "ne";
		}
	}

	static JsonArray wrap(JsonObject o)
	{
		var a = new JsonArray(); a.add(o); return a;
	}

	static JsonObject not(JsonElement e)
	{
		var o = new JsonObject(); o.add("not", e); return o;
	}

	static JsonObject group(String kind, List<JsonElement> parts)
	{
		if (parts.size() == 1) return parts.get(0).getAsJsonObject();
		var o = new JsonObject(); var a = new JsonArray(); parts.forEach(a::add); o.add(kind, a); return o;
	}

	/** The condition as data, or null when it cannot be written as data. */
	static JsonObject convert(Requirement r)
	{
		var o = new JsonObject();
		if (r instanceof Conditions || r.getClass().getSimpleName().equals("ConditionForStep"))
		{
			var parts = new ArrayList<JsonElement>();
			for (Object c : (List<?>) get(r, "conditions")) { if (c == null) continue; var x = convert((Requirement) c); if (x == null) return null; parts.add(x); }
			if (get(r, "operation") != null)
			{
				// Quest Helper counts how many of the conditions hold.
				var a = new JsonArray(); parts.forEach(a::add); o.add("of", a);
				o.addProperty(op((Operation) get(r, "operation")), (Integer) get(r, "quantity"));
				converted++;
				return o;
			}
			var logic = (LogicType) get(r, "logicType");
			JsonObject result;
			switch (logic)
			{
				case AND: result = group("all", parts); break;
				case OR: result = group("any", parts); break;
				case NOR: result = not(group("any", parts)); break;
				case NAND: result = not(group("all", parts)); break;
				default: return miss(r, "logic " + logic);
			}
			// Some conditions stay met once they have been met.
			if ((Boolean) get(r, "onlyNeedToPassOnce")) { var sticky = new JsonObject(); sticky.add("all", wrap(result)); sticky.addProperty("once", true); return sticky; }
			return result;
		}
		if (r.getClass() == ItemRequirements.class)
		{
			var parts = new ArrayList<JsonElement>();
			for (var c : (List<?>) get(r, "itemRequirements")) { var x = convert((Requirement) c); if (x == null) return null; parts.add(x); }
			var logic = (LogicType) get(r, "logicType");
			return logic == LogicType.OR ? group("any", parts) : logic == LogicType.AND ? group("all", parts) : miss(r, "items " + logic);
		}
		if (r.getClass() == ItemRequirement.class)
		{
			o.addProperty("item", (Integer) get(r, "id"));
			var alternates = (List<?>) get(r, "alternateItems");
			if (!alternates.isEmpty()) { var a = new JsonArray(); alternates.forEach(x -> a.add((Integer) x)); o.add("items", a); }
			int qty = (Integer) get(r, "quantity");
			if (qty > 1) o.addProperty("min", qty);
			boolean equipped = (Boolean) get(r, "mustBeEquipped"), unequipped = (Boolean) get(r, "mustBeUnequipped"), bank = (Boolean) get(r, "shouldCheckBank");
			o.addProperty("where", (equipped ? "worn" : unequipped ? "inv" : "inv,worn") + (bank ? ",bank" : ""));
			Object extra = get(r, "additionalOptions");
			converted++;
			if (extra != null) { var x = convert((Requirement) extra); if (x == null) return null; return group("any", List.of(o, x)); }
			return o;
		}
		if (r.getClass() == ZoneRequirement.class)
		{
			var areas = new ArrayList<JsonElement>();
			for (var z : (List<?>) get(r, "zones"))
			{
				var zone = (Zone) z;
				// A zone whose corners are the wrong way round never matches in Quest Helper either.
				if ((Integer) get(zone, "minX") > (Integer) get(zone, "maxX") || (Integer) get(zone, "minY") > (Integer) get(zone, "maxY")) continue;
				for (int p = (Integer) get(zone, "minPlane"); p <= (Integer) get(zone, "maxPlane"); p++)
				{
					var a = new JsonArray(); for (String f : new String[]{"minX", "minY", "maxX", "maxY"}) a.add((Integer) get(zone, f)); a.add(p);
					var x = new JsonObject(); x.add("area", a); areas.add(x);
				}
			}
			converted++;
			var in = group("any", areas);
			return (Boolean) get(r, "checkInZone") ? in : not(in);
		}
		if (r.getClass() == VarbitRequirement.class)
		{
			o.addProperty("varbit", (Integer) get(r, "varbitID"));
			int bit = (Integer) get(r, "bitPosition");
			converted++;
			if (bit >= 0) { o.addProperty("bit", 1 << bit); return (Boolean) get(r, "bitIsSet") ? o : not(o); }
			o.addProperty(op((Operation) get(r, "operation")), (Integer) get(r, "requiredValue"));
			return o;
		}
		if (r.getClass() == VarplayerRequirement.class)
		{
			int id = (Integer) get(r, "varPlayerID");
			int bit = (Integer) get(r, "bitPosition");
			int shift = (Integer) get(r, "bitShiftRight");
			converted++;
			if (bit >= 0) { o.addProperty("varp", id); o.addProperty("bit", 1 << bit); return (Boolean) get(r, "bitIsSet") ? o : not(o); }
			var parts = new ArrayList<JsonElement>();
			for (var v : (List<?>) get(r, "values"))
			{
				var x = new JsonObject(); x.addProperty("varp", id);
				if (shift >= 0) x.addProperty("shift", shift);
				x.addProperty(op((Operation) get(r, "operation")), (Integer) v); parts.add(x);
			}
			return group("any", parts);
		}
		String kind = r.getClass().getSimpleName();
		if (kind.equals("ShipInPortRequirement"))
		{
			int port = (Integer) get(get(r, "port"), "id");
			converted++;
			if ((Boolean) get(r, "strictOnRecentShip")) { o.addProperty("varbit", net.runelite.api.gameval.VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK); o.addProperty("eq", port); return o; }
			var any = new ArrayList<JsonElement>();
			for (int b : new int[]{net.runelite.api.gameval.VarbitID.SAILING_BOAT_1_PORT, net.runelite.api.gameval.VarbitID.SAILING_BOAT_2_PORT, net.runelite.api.gameval.VarbitID.SAILING_BOAT_3_PORT, net.runelite.api.gameval.VarbitID.SAILING_BOAT_4_PORT, net.runelite.api.gameval.VarbitID.SAILING_BOAT_5_PORT})
			{ var x = new JsonObject(); x.addProperty("varbit", b); x.addProperty("eq", port); any.add(x); }
			return group("any", any);
		}
		if (kind.equals("NpcRequirement") || kind.equals("NpcCondition"))
		{
			o.add("npc", ints(List.of((Integer) get(r, "npcID"))));
			var zone = (Zone) get(r, "zone");
			if (zone != null && box(zone) == null) { var never = new JsonObject(); never.add("any", new JsonArray()); return never; }
			if (zone != null) o.add("within", box(zone));
			if (kind.equals("NpcRequirement") && (Boolean) get(r, "checkNotInZone")) o.addProperty("outside", true);
			converted++;
			return o;
		}
		if (kind.equals("NpcInteractingRequirement")) { o.add("talking", ints((List<?>) get(r, "npcIDs"))); converted++; return o; }
		if (kind.equals("ObjectCondition"))
		{
			o.add("object", ints(new ArrayList<>((Set<?>) get(r, "objectIDs"))));
			var zone = (Zone) get(r, "zone");
			if (zone != null && box(zone) == null) { var never = new JsonObject(); never.add("any", new JsonArray()); return never; }
			if (zone != null) o.add("within", box(zone));
			converted++;
			return o;
		}
		if (kind.equals("ItemOnTileRequirement") || kind.equals("ItemOnTileConsideringSceneLoadRequirement"))
		{
			o.add("ground", ints((List<?>) get(r, "itemID")));
			var point = get(r, "definedPoint");
			var w = point == null ? null : (WorldPoint) get(point, "worldPoint");
			if (w != null) o.add("on", ints(List.of(w.getX(), w.getY(), w.getPlane())));
			converted++;
			return o;
		}
		if (kind.equals("WidgetTextRequirement") || kind.equals("WidgetPresenceRequirement"))
		{
			o.add("widget", ints(List.of((Integer) get(r, "groupId"), (Integer) get(r, "childId"), (Integer) get(r, "childChildId"))));
			if (kind.equals("WidgetTextRequirement"))
			{
				// Some lists put each line in a child widget, from min up to max.
				if ((Boolean) get(r, "checkChildren")) o.add("children", ints(List.of((Integer) get(r, "min"), (Integer) get(r, "max"))));
				var a = new JsonArray(); ((List<?>) get(r, "text")).forEach(t -> a.add((String) t)); o.add("text", a);
			}
			converted++;
			return o;
		}
		if (kind.equals("DialogRequirement"))
		{
			var a = new JsonArray(); ((List<?>) get(r, "text")).forEach(t -> a.add((String) t)); o.add("dialog", a);
			if (get(r, "talkerName") != null) o.addProperty("talker", (String) get(r, "talkerName"));
			converted++;
			return o;
		}
		if (kind.equals("ChatMessageRequirement"))
		{
			if (get(r, "condition") != null) return miss(r, "chat with a condition");
			var a = new JsonArray(); ((List<?>) get(r, "messages")).forEach(t -> a.add((String) t)); o.add("chat", a);
			var reset = get(r, "invalidateRequirement");
			if (reset != null) { var b = new JsonArray(); ((List<?>) get(reset, "messages")).forEach(t -> b.add((String) t)); o.add("reset", b); }
			converted++;
			return o;
		}
		if (kind.equals("InInstanceRequirement")) { o.addProperty("instance", true); converted++; return o; }
		if (kind.equals("TileIsLoadedRequirement"))
		{
			var w = (WorldPoint) get(get(r, "definedPoint"), "worldPoint");
			o.add("loaded", ints(List.of(w.getX(), w.getY(), w.getPlane())));
			converted++;
			return o;
		}
		if (kind.equals("RuneliteRequirement"))
		{
			// Quest Helper remembers here what a dialogue or message told it. Watch for the same thing.
			@SuppressWarnings("unchecked") var sources = (Map<String, Requirement>) get(r, "requirements");
			var source = sources == null ? null : sources.get((String) get(r, "expectedValue"));
			if (source != null) return convert(source);
		}
		// The guide's own settings and choices, such as a selected errand, do not depend on the game. Use their defaults.
		Boolean fixed = constant(r);
		if (fixed != null) { o.add(fixed ? "all" : "any", new JsonArray()); defaults++; defaulted.merge(r.getClass().getName(), 1, Integer::sum); return o; }
		// A flag Quest Helper sets from its own state, such as a full inventory. Treat it as not met.
		if (r.getClass().getSimpleName().equals("ManualRequirement")) { o.add("any", new JsonArray()); return o; }
		return miss(r, r.getClass().getName());
	}

	static int defaults;
	static final Map<String, Integer> defaulted = new TreeMap<>();
	static QhWalk active;

	static JsonArray ints(List<?> values)
	{
		var a = new JsonArray(); values.forEach(v -> a.add((Integer) v)); return a;
	}

	static JsonArray box(Zone zone)
	{
		if ((Integer) get(zone, "minX") > (Integer) get(zone, "maxX") || (Integer) get(zone, "minY") > (Integer) get(zone, "maxY")) return null;
		return ints(List.of(get(zone, "minX"), get(zone, "minY"), get(zone, "maxX"), get(zone, "maxY"), get(zone, "minPlane"), get(zone, "maxPlane")));
	}

	/** The requirement's answer when it does not change with the game's state, or null when it does. */
	static Boolean constant(Requirement r)
	{
		var client = active.client;
		Boolean first = null;
		for (int value : new int[]{0, 1, 7})
		{
			org.mockito.Mockito.reset(client);
			org.mockito.Mockito.when(client.getVarbitValue(org.mockito.ArgumentMatchers.anyInt())).thenReturn(value);
			org.mockito.Mockito.when(client.getVarpValue(org.mockito.ArgumentMatchers.anyInt())).thenReturn(value);
			org.mockito.Mockito.when(client.getIntStack()).thenReturn(new int[]{1, 1, 1, 1});
			boolean answer;
			org.mockito.Mockito.clearInvocations(client);
			try { answer = r.check(client); } catch (RuntimeException e) { return null; }
			// Anything that asks the game is game state, not a setting.
			if (!org.mockito.Mockito.mockingDetails(client).getInvocations().isEmpty()) return null;
			if (first == null) first = answer; else if (first != answer) return null;
		}
		return first;
	}

	static JsonObject miss(Requirement r, String why)
	{
		unknown.merge(why, 1, Integer::sum);
		return null;
	}

	/** Every leaf step under a step, first match first, with the conditions that lead to it. */
	static void flatten(QuestStep step, List<Requirement> path, List<Object[]> out)
	{
		Object children = step instanceof ConditionalStep ? get(step, "steps") : null;
		if (children instanceof LinkedHashMap)
		{
			@SuppressWarnings("unchecked") var steps = (LinkedHashMap<Requirement, QuestStep>) children;
			for (var e : steps.entrySet())
			{
				if (e.getKey() == null) continue;
				var next = new ArrayList<>(path); next.add(e.getKey());
				flatten(e.getValue(), next, out);
			}
			if (steps.get(null) != null) flatten(steps.get(null), path, out);
			return;
		}
		out.add(new Object[]{step, path});
	}

	public static void main(String[] a) throws Exception
	{
		var walk = new QhWalk();
		walk.setUp();
		active = walk;
		org.mockito.Mockito.when(walk.client.getIntStack()).thenReturn(new int[]{1, 1, 1, 1});
		org.mockito.Mockito.when(walk.questHelperConfig.solvePuzzles()).thenReturn(true);
		var out = new JsonObject();
		for (String id : a[1].split(","))
		{
			try { walkOne(walk, id, out); } catch (Exception ex) { System.out.println(id + ": FAILED " + ex); }
		}
		System.out.println("parts " + parts + " with a condition we cannot read " + open + " conditions converted " + converted + " defaults " + defaults + " " + defaulted + " missed " + unknown);
		Files.writeString(Path.of(a[0]), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(out));
		Runtime.getRuntime().halt(0);
	}

	static int parts, open;

	static void walkOne(QhWalk walk, String id, JsonObject out) throws Exception
	{
		{
			var quest = QuestHelperQuest.valueOf(id);
			var helper = quest.getQuestHelper();
			helper.setQuest(quest);
			walk.injector.injectMembers(helper);
			helper.setQuestHelperPlugin(walk.questHelperPlugin);
			helper.setConfig(walk.questHelperConfig);
			helper.init();
			Map<Integer, QuestStep> steps;
			try { @SuppressWarnings("unchecked") var found = (Map<Integer, QuestStep>) get(helper, "steps"); steps = found; }
			catch (IllegalStateException noMap)
			{
				// A guide that picks its step from game state alone, at every progress value.
				var single = (QuestStep) helper.getClass().getMethod("loadStep").invoke(helper);
				steps = new TreeMap<>();
				for (int v = 0; v <= 300; v++) steps.put(v, single);
				System.out.println(id + ": one step tree for every progress value");
			}
			var order = new HashMap<QuestStep, Integer>();
			for (var panel : helper.getPanels()) for (var step : panel.getSteps()) order.putIfAbsent(step, order.size());
			var byStep = new LinkedHashMap<QuestStep, List<Integer>>();
			new TreeMap<>(steps).forEach((v, s) -> byStep.computeIfAbsent(s, k -> new ArrayList<>()).add(v));
			var blocks = new JsonArray();
			for (var e : byStep.entrySet())
			{
				var flat = new ArrayList<Object[]>();
				flatten(e.getKey(), List.of(), flat);
				// Show the parts in the order of Quest Helper's sidebar. Parts it does not list come last, latest first.
				for (int r = 0; r < flat.size(); r++) flat.set(r, new Object[]{flat.get(r)[0], flat.get(r)[1], r});
				var ordered = new ArrayList<>(flat);
				ordered.sort(Comparator.<Object[]>comparingInt(f -> order.getOrDefault(f[0], Integer.MAX_VALUE)).thenComparing(f -> -(Integer) f[2]));
				var list = new JsonArray();
				for (var f : ordered)
				{
					var leaf = (QuestStep) f[0];
					@SuppressWarnings("unchecked") var conds = (List<Requirement>) f[1];
					var p = new JsonObject();
					var text = leaf.getText();
					p.addProperty("text", text == null ? "" : String.join(" ", text));
					if (leaf instanceof DetailedQuestStep)
					{
						var point = get(leaf, "definedPoint");
						WorldPoint w = point == null ? null : (WorldPoint) get(point, "worldPoint");
						if (w != null) { var at = new JsonArray(); at.add(w.getX()); at.add(w.getY()); at.add(w.getPlane()); p.add("at", at); }
					}
					if (!conds.isEmpty())
					{
						var all = new ArrayList<JsonElement>();
						boolean ok = true;
						for (var c : conds) { var x = convert(c); if (x == null) { ok = false; break; } all.add(x); }
						if (ok) p.add("when", group("all", all)); else { p.addProperty("unknown", true); open++; }
					}
					// Quest Helper picks the first part, by rank, whose condition holds.
					p.addProperty("rank", (Integer) f[2]);
					parts++;
					list.add(p);
				}
				var block = new JsonObject();
				var stages = new JsonArray(); e.getValue().forEach(stages::add);
				block.add("stages", stages); block.add("parts", list); blocks.add(block);
			}
			out.add(id, blocks);
			int[] counts = new int[2];
			blocks.forEach(b -> b.getAsJsonObject().getAsJsonArray("parts").forEach(x -> { counts[0]++; if (x.getAsJsonObject().has("unknown")) counts[1]++; }));
			System.out.println(id + ": " + counts[0] + " Quest Helper steps, " + counts[1] + " chosen by a condition we cannot read");
		}
	}
}
