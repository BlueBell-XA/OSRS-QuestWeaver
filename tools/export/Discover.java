package com.questweaver.planner;

import com.google.gson.*;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import com.questweaver.planner.TripSupplies.Snapshot;
import com.questweaver.planner.TripSupplies.Stack;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.*;
import net.runelite.api.coords.WorldPoint;

/**
 * Finds what else, besides the quest's own progress number, makes the full version drop a step.
 * It changes one game value, item or position at a time and records which steps disappear.
 */
class Discover
{
	static final int[] VALUES = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 15, 16, 20, 24, 25, 30, 31, 32, 40, 50, 60, 63, 64, 100, 127, 128, 255};
	static final int LAST = 1000;

	static final class Rule
	{
		String step; int from; String kind; int id; String op; int value; int[] values; String in; int min = 1; int[] area;
	}

	static final class Group { int v; List<Stop> open; }

	static Probe probe(QuestHelperQuest q, int v, Snapshot items)
	{
		var p = Sweep.alone(q);
		p.state(q, 0, v);
		p.items = items;
		return p;
	}

	static Snapshot empty()
	{
		return new Snapshot(List.of(), List.of(), Optional.of(List.of()), false);
	}

	static Set<Stop> open(Probe p, QuestHelperQuest q, Set<Stop> mine)
	{
		try
		{
			var r = new HashSet<Stop>();
			p.plan().chains.forEach(c -> c.forEach(s -> { if (mine.contains(s)) r.add(s); }));
			return r;
		}
		catch (Exception e) { return null; }
	}

	static List<Rule> quest(QuestHelperQuest q, List<JsonArray> lanes, Map<String, Integer> last, StringBuilder note)
	{
		var rules = new ArrayList<Rule>();
		var steps = new LinkedHashMap<Stop, JsonObject>();
		var order = new HashMap<Stop, Integer>();
		var laneOf = new HashMap<Stop, List<Stop>>();
		for (var lane : lanes)
		{
			var list = new ArrayList<Stop>();
			for (var e : lane) { var o = e.getAsJsonObject(); var s = Stop.valueOf(o.get("id").getAsString()); steps.put(s, o); order.put(s, list.size()); list.add(s); }
			list.forEach(s -> laneOf.put(s, list));
		}
		var mine = steps.keySet();
		var lasts = new TreeSet<Integer>(); lasts.add(-1);
		mine.forEach(s -> { int l = last.get(s.name()); if (l >= 0 && l < LAST) lasts.add(l); });
		// One test per stage: the first value at which each group of steps is open.
		var stages = lasts.stream().map(l -> l + 1).filter(v -> v <= 260).collect(Collectors.toList());
		var done = probe(q, 0, empty()); done.state(q, 2, (Integer) Probe.field(q, "completeValue") == -1 ? 0 : (Integer) Probe.field(q, "completeValue"));
		Log.ITEMS.get().clear();
		open(done, q, mine);
		var baseVarbits = new HashSet<>(done.readVarbits); var baseVarps = new HashSet<>(done.readVarps); var baseItems = new HashSet<>(Log.ITEMS.get());
		Object own = Probe.field(q, "varbit"); Object ownP = Probe.field(q, "varPlayer");
		for (int v : stages)
		{
			var data = mine.stream().filter(s -> last.get(s.name()) >= v).collect(Collectors.toSet());
			if (data.isEmpty()) continue;
			Log.ITEMS.get().clear();
			var p = probe(q, v, empty());
			var base = open(p, q, mine);
			if (base == null) { note.append(" v").append(v).append(" fails"); continue; }
			var shared = new HashSet<>(data); shared.retainAll(base);
			if (shared.size() < data.size()) note.append(" v").append(v).append(" base-missing ").append(data.size() - shared.size());
			var varbits = new TreeSet<>(p.readVarbits); varbits.removeAll(baseVarbits); if (own != null) varbits.remove(Probe.id(own));
			var varps = new TreeSet<>(p.readVarps); varps.removeAll(baseVarps); if (ownP != null) varps.remove(Probe.id(ownP));
			varps.remove(net.runelite.api.gameval.VarPlayerID.QP);
			var items = new TreeSet<>(Log.ITEMS.get()); items.removeAll(baseItems);
			for (String kind : List.of("varbit", "varp"))
				for (int id : kind.equals("varbit") ? varbits : varps)
				{
					var dropped = new HashMap<Stop, TreeSet<Integer>>();
					for (int value : VALUES)
					{
						var t = probe(q, v, empty());
						if (kind.equals("varbit")) t.varbits.put(id, value); else t.varps.put(id, value);
						var o = open(t, q, mine);
						if (o == null) continue;
						for (Stop s : shared) if (!o.contains(s)) dropped.computeIfAbsent(s, k -> new TreeSet<>()).add(value);
					}
					dropped.forEach((s, vals) -> { var r = valueRule(vals); if (r == null) { note.append(" mixed ").append(s).append(vals); return; } r.step = s.name(); r.from = v; r.kind = kind; r.id = id; rules.add(r); });
				}
			for (int id : items)
				for (String in : List.of("inv", "worn", "bank"))
					for (int qty : new int[]{1, 60})
					{
						var stack = List.of(new Stack(id, qty, false));
						var snap = new Snapshot(in.equals("inv") ? stack : List.of(), in.equals("worn") ? stack : List.of(), Optional.of(in.equals("bank") ? stack : List.of()), false);
						var o = open(probe(q, v, snap), q, mine);
						if (o == null) continue;
						var gone = shared.stream().filter(s -> !o.contains(s)).collect(Collectors.toList());
						final int min = qty;
						for (Stop s : gone)
						{
							var same = rules.stream().filter(r -> r.step.equals(s.name()) && r.kind.equals("item") && r.id == id).findFirst();
							if (same.isPresent()) { if (!same.get().in.contains(in)) same.get().in += "," + in; continue; }
							var r = new Rule(); r.step = s.name(); r.from = v; r.kind = "item"; r.id = id; r.in = in; r.min = min; rules.add(r);
						}
						if (!gone.isEmpty()) break;
					}
			// Standing at a later step's place can show that earlier steps are done, such as being inside a cave.
			var points = new LinkedHashSet<WorldPoint>();
			for (Stop s : shared)
			{
				if (s.destination != null) points.add(s.destination);
				for (var a : steps.get(s).has("path") ? steps.get(s).getAsJsonArray("path") : new JsonArray())
				{ var x = a.getAsJsonArray(); points.add(new WorldPoint(x.get(0).getAsInt(), x.get(1).getAsInt(), x.get(2).getAsInt())); }
			}
			for (var at : points)
			{
				var o = openAt(q, v, mine, at);
				if (o == null) continue;
				for (Stop s : shared)
				{
					if (o.contains(s)) continue;
					// Accept only steps just before an open step whose place is here, as in "enter the cave" once inside.
					var lane = laneOf.get(s);
					int next = order.get(s) + 1;
					while (next < lane.size() && !o.contains(lane.get(next))) next++;
					if (next == lane.size() || !near(steps.get(lane.get(next)), lane.get(next), at)) continue;
					boolean run = lane.subList(order.get(s), next).stream().noneMatch(o::contains);
					if (!run || next - order.get(s) > 3) continue;
					if (rules.stream().anyMatch(r -> r.step.equals(s.name()) && r.kind.equals("area") && inside(r.area, at))) continue;
					var r = new Rule(); r.step = s.name(); r.from = v; r.kind = "area"; r.area = box(q, v, mine, s, at); rules.add(r);
				}
			}
		}
		return rules;
	}

	static boolean near(JsonObject o, Stop s, WorldPoint at)
	{
		if (s.destination != null && s.destination.getPlane() == at.getPlane() && s.destination.distanceTo2D(at) <= 2) return true;
		if (!o.has("path")) return false;
		for (var a : o.getAsJsonArray("path")) { var x = a.getAsJsonArray(); if (x.get(2).getAsInt() == at.getPlane() && Math.abs(x.get(0).getAsInt() - at.getX()) <= 2 && Math.abs(x.get(1).getAsInt() - at.getY()) <= 2) return true; }
		return false;
	}

	static boolean inside(int[] a, WorldPoint p)
	{
		return p.getX() >= a[0] && p.getY() >= a[1] && p.getX() <= a[2] && p.getY() <= a[3] && p.getPlane() == a[4];
	}

	static Set<Stop> openAt(QuestHelperQuest q, int v, Set<Stop> mine, WorldPoint at)
	{
		var t = probe(q, v, empty());
		t.at = at;
		return open(t, q, mine);
	}

	/** The box around a place where the step still counts as done. */
	static int[] box(QuestHelperQuest q, int v, Set<Stop> mine, Stop s, WorldPoint at)
	{
		int[] reach = new int[4];
		int[][] dirs = {{-1, 0}, {0, -1}, {1, 0}, {0, 1}};
		for (int d = 0; d < 4; d++)
		{
			int good = 0, step = 1;
			while (step <= 64)
			{
				int e = good + step;
				var o = openAt(q, v, mine, new WorldPoint(at.getX() + dirs[d][0] * e, at.getY() + dirs[d][1] * e, at.getPlane()));
				if (o != null && !o.contains(s)) { good = e; step *= 2; } else if (step == 1) break; else step = 1;
				if (good >= 64) break;
			}
			reach[d] = good;
		}
		return new int[]{at.getX() - reach[0], at.getY() - reach[1], at.getX() + reach[2], at.getY() + reach[3], at.getPlane()};
	}

	static Rule valueRule(TreeSet<Integer> dropped)
	{
		var r = new Rule();
		int first = dropped.first();
		var above = Arrays.stream(VALUES).filter(x -> x >= first).boxed().collect(Collectors.toSet());
		if (dropped.equals(above)) { r.op = "ge"; r.value = first; return r; }
		if (dropped.size() == 1) { r.op = "eq"; r.value = first; return r; }
		for (int bit = 0; bit < 9; bit++)
		{
			int m = 1 << bit;
			var with = Arrays.stream(VALUES).filter(x -> (x & m) != 0).boxed().collect(Collectors.toSet());
			if (dropped.equals(with)) { r.op = "bit"; r.value = m; return r; }
		}
		if (dropped.size() <= 4) { r.op = "in"; r.values = dropped.stream().mapToInt(Integer::intValue).toArray(); return r; }
		return null;
	}

	/** Adds each step's checks to the route data, keeping one row per step as the exporter writes it. */
	static String merge(JsonObject route, List<Rule> rules)
	{
		return merge(route, rules, false);
	}

	/** @param keep leave the steps' existing checks in place */
	static String merge(JsonObject route, List<Rule> rules, boolean keep)
	{
		var byStep = new HashMap<String, JsonArray>();
		for (var r : rules)
		{
			var o = new JsonObject();
			if (r.from > 0) o.addProperty("from", r.from);
			switch (r.kind)
			{
				case "varbit": case "varp":
					o.addProperty(r.kind, r.id);
					if (r.op.equals("in")) { var v = new JsonArray(); for (int x : r.values) v.add(x); o.add("in", v); }
					else o.addProperty(r.op, r.value);
					break;
				case "item":
					o.addProperty("item", r.id);
					if (!r.in.equals("inv,worn,bank")) o.addProperty("where", r.in);
					if (r.min > 1) o.addProperty("min", r.min);
					break;
				default:
					var v = new JsonArray(); for (int x : r.area) v.add(x); o.add("area", v);
			}
			var list = byStep.computeIfAbsent(r.step, k -> new JsonArray());
			if (!list.contains(o)) list.add(o);
		}
		var gson = new GsonBuilder().disableHtmlEscaping().create();
		var text = new StringBuilder("{\n\"regions\":" + gson.toJson(route.get("regions")) + ",\n\"links\":[\n");
		Export.rows(text, route.getAsJsonArray("links"), gson);
		text.append("],\n\"quests\":[\n");
		Export.rows(text, route.getAsJsonArray("quests"), gson);
		text.append("],\n\"lanes\":[\n");
		var lanes = route.getAsJsonArray("lanes");
		for (int i = 0; i < lanes.size(); i++)
		{
			var lane = lanes.get(i).getAsJsonObject();
			var stops = new JsonArray();
			for (var e : lane.getAsJsonArray("stops"))
			{
				var stop = e.getAsJsonObject().deepCopy();
				var checks = byStep.get(stop.get("id").getAsString());
				if (!keep) stop.remove("done");
				if (checks != null) stop.add("done", checks);
				stops.add(stop);
			}
			text.append("{\"quest\":").append(lane.get("quest")).append(",\"stops\":[\n");
			Export.rows(text, stops, gson);
			text.append(i + 1 < lanes.size() ? "]},\n" : "]}\n");
		}
		return text.append("]\n}\n").toString();
	}

	public static void main(String[] a) throws Exception
	{
		var route = new JsonParser().parse(Files.readString(Path.of(a[0]))).getAsJsonObject();
		var only = a.length > 2 ? Set.of(a[2].split(",")) : null;
		var byQuest = new TreeMap<String, List<JsonArray>>();
		var last = new HashMap<String, Integer>();
		for (var l : route.getAsJsonArray("lanes"))
		{
			var lane = l.getAsJsonObject();
			byQuest.computeIfAbsent(lane.get("quest").getAsString(), k -> new ArrayList<>()).add(lane.getAsJsonArray("stops"));
			for (var s : lane.getAsJsonArray("stops")) last.put(s.getAsJsonObject().get("id").getAsString(), s.getAsJsonObject().has("last") ? s.getAsJsonObject().get("last").getAsInt() : LAST);
		}
		new Probe().plan();
		var pool = Executors.newFixedThreadPool(Integer.parseInt(System.getProperty("threads", "6")));
		var futures = new TreeMap<String, Future<List<Rule>>>();
		var notes = new ConcurrentHashMap<String, String>();
		long start = System.nanoTime();
		for (var e : byQuest.entrySet())
		{
			if (only != null && !only.contains(e.getKey())) continue;
			futures.put(e.getKey(), pool.submit(() -> { var n = new StringBuilder(); var r = quest(QuestHelperQuest.valueOf(e.getKey()), e.getValue(), last, n); if (n.length() > 0) notes.put(e.getKey(), n.toString()); return r; }));
		}
		var all = new ArrayList<Rule>();
		for (var f : futures.entrySet())
		{
			try { all.addAll(f.getValue().get()); } catch (ExecutionException ex) { notes.put(f.getKey(), "EX " + ex.getCause()); }
		}
		pool.shutdown();
		System.out.println("rules " + all.size() + " in " + (System.nanoTime() - start) / 1000000000 + " s");
		notes.forEach((k, n) -> System.out.println("note " + k + ":" + n.substring(0, Math.min(300, n.length()))));
		Files.writeString(Path.of(a[1]), merge(route, all));
	}
}
