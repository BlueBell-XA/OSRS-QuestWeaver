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
			if (get(r, "operation") != null) return miss(r, "Conditions with a count");
			var parts = new ArrayList<JsonElement>();
			for (Object c : (List<?>) get(r, "conditions")) { if (c == null) continue; var x = convert((Requirement) c); if (x == null) return null; parts.add(x); }
			var logic = (LogicType) get(r, "logicType");
			switch (logic)
			{
				case AND: return group("all", parts);
				case OR: return group("any", parts);
				case NOR: return not(group("any", parts));
				case NAND: return not(group("all", parts));
				default: return miss(r, "logic " + logic);
			}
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
			if ((Integer) get(r, "bitShiftRight") >= 0) return miss(r, "varp shift");
			converted++;
			if (bit >= 0) { o.addProperty("varp", id); o.addProperty("bit", 1 << bit); return (Boolean) get(r, "bitIsSet") ? o : not(o); }
			var parts = new ArrayList<JsonElement>();
			for (var v : (List<?>) get(r, "values")) { var x = new JsonObject(); x.addProperty("varp", id); x.addProperty(op((Operation) get(r, "operation")), (Integer) v); parts.add(x); }
			return group("any", parts);
		}
		// A flag Quest Helper sets from its own state, such as a full inventory. Treat it as not met.
		if (r.getClass().getSimpleName().equals("ManualRequirement")) { o.add("any", new JsonArray()); return o; }
		return miss(r, r.getClass().getName());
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
		org.mockito.Mockito.when(walk.client.getIntStack()).thenReturn(new int[]{1, 1, 1, 1});
		org.mockito.Mockito.when(walk.questHelperConfig.solvePuzzles()).thenReturn(true);
		var out = new JsonObject();
		for (String id : a[1].split(","))
		{
			try { walkOne(walk, id, out); } catch (Exception ex) { System.out.println(id + ": FAILED " + ex); }
		}
		System.out.println("parts " + parts + " with a condition we cannot read " + open + " conditions converted " + converted + " missed " + unknown);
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
