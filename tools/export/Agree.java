package com.questweaver.planner;

import com.google.gson.*;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import com.questweaver.planner.TripSupplies.Snapshot;
import com.questweaver.planner.TripSupplies.Stack;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import net.runelite.api.coords.WorldPoint;

/** Sets two found signals at once and compares the full version's open steps with what the checks say. */
class Agree
{
	public static void main(String[] a) throws Exception
	{
		var route = new JsonParser().parse(Files.readString(Path.of(a[0]))).getAsJsonObject();
		var byQuest = new TreeMap<String, List<JsonObject>>();
		for (var l : route.getAsJsonArray("lanes"))
			for (var s : l.getAsJsonObject().getAsJsonArray("stops")) byQuest.computeIfAbsent(l.getAsJsonObject().get("quest").getAsString(), k -> new ArrayList<>()).add(s.getAsJsonObject());
		new Probe().plan();
		var agree = new AtomicLong(); var falseDone = new AtomicLong(); var missed = new AtomicLong(); var states = new AtomicLong();
		var examples = new ConcurrentLinkedQueue<String>();
		var pool = Executors.newFixedThreadPool(6); var tasks = new ArrayList<Future<?>>();
		for (var e : byQuest.entrySet()) tasks.add(pool.submit(() -> {
			var q = QuestHelperQuest.valueOf(e.getKey()); var random = new Random(e.getKey().hashCode());
			var mine = new HashSet<Stop>(); var last = new HashMap<Stop, Integer>(); var checks = new HashMap<Stop, JsonArray>();
			for (var o : e.getValue()) { var s = Stop.valueOf(o.get("id").getAsString()); mine.add(s); last.put(s, o.has("last") ? o.get("last").getAsInt() : 1000); if (o.has("done")) checks.put(s, o.getAsJsonArray("done")); }
			var froms = new TreeSet<Integer>(); checks.values().forEach(cs -> cs.forEach(c -> froms.add(c.getAsJsonObject().has("from") ? c.getAsJsonObject().get("from").getAsInt() : 0)));
			for (int v : froms)
			{
				var signals = new ArrayList<JsonObject>(); checks.forEach((s, cs) -> cs.forEach(c -> { var o = c.getAsJsonObject(); if ((o.has("from") ? o.get("from").getAsInt() : 0) == v) signals.add(o); }));
				for (int n = 0; n < 12 && signals.size() >= 2; n++)
				{
					var x = signals.get(random.nextInt(signals.size())); var y = signals.get(random.nextInt(signals.size()));
					if (x.equals(y) || x.has("area") && y.has("area")) continue;
					var inv = new ArrayList<Stack>(); var p = Discover.probe(q, v, null); WorldPoint at = null;
					for (var o : List.of(x, y))
					{
						if (o.has("varbit")) p.varbits.put(o.get("varbit").getAsInt(), value(o));
						if (o.has("varp")) p.varps.put(o.get("varp").getAsInt(), value(o));
						if (o.has("item")) inv.add(new Stack(o.get("item").getAsInt(), o.has("min") ? o.get("min").getAsInt() : 1, false));
						if (o.has("area")) { var r = o.getAsJsonArray("area"); at = new WorldPoint((r.get(0).getAsInt() + r.get(2).getAsInt()) / 2, (r.get(1).getAsInt() + r.get(3).getAsInt()) / 2, r.get(4).getAsInt()); }
					}
					p.items = new Snapshot(inv, List.of(), Optional.of(List.of()), false); if (at != null) p.at = at;
					var open = Discover.open(p, q, mine); if (open == null) continue;
					states.incrementAndGet();
					for (Stop s : mine)
					{
						if (last.get(s) < v) continue;
						boolean ours = checks.getOrDefault(s, new JsonArray()).size() > 0 && holds(checks.get(s), v, p, inv, at);
						boolean theirs = !open.contains(s);
						if (ours == theirs) agree.incrementAndGet();
						else if (ours) { falseDone.incrementAndGet(); if (examples.size() < 12) examples.add("false done " + s + " with " + x + " + " + y); }
						else missed.incrementAndGet();
					}
				}
			}
			return null;
		}));
		for (var t : tasks) t.get();
		pool.shutdown();
		System.out.println("mixed states " + states + " step decisions " + (agree.get() + falseDone.get() + missed.get()) + " agree " + agree + " we tick but full keeps open " + falseDone + " full ticks but we keep open " + missed);
		examples.forEach(System.out::println);
	}

	static int value(JsonObject o)
	{
		return o.has("ge") ? o.get("ge").getAsInt() : o.has("eq") ? o.get("eq").getAsInt() : o.has("bit") ? o.get("bit").getAsInt() : o.getAsJsonArray("in").get(0).getAsInt();
	}

	static boolean holds(JsonArray checks, int v, Probe p, List<Stack> inv, WorldPoint at)
	{
		for (var c : checks)
		{
			var o = c.getAsJsonObject();
			if ((o.has("from") ? o.get("from").getAsInt() : 0) > v) continue;
			if (o.has("area")) { var r = o.getAsJsonArray("area"); if (at != null && at.getPlane() == r.get(4).getAsInt() && at.getX() >= r.get(0).getAsInt() && at.getY() >= r.get(1).getAsInt() && at.getX() <= r.get(2).getAsInt() && at.getY() <= r.get(3).getAsInt()) return true; continue; }
			if (o.has("item")) { int id = o.get("item").getAsInt(); int min = o.has("min") ? o.get("min").getAsInt() : 1; if (inv.stream().anyMatch(s -> s.itemId == id && s.quantity >= min) && (!o.has("where") || o.get("where").getAsString().contains("inv"))) return true; continue; }
			int value = o.has("varbit") ? p.varbits.getOrDefault(o.get("varbit").getAsInt(), 0) : p.varps.getOrDefault(o.get("varp").getAsInt(), 0);
			if (o.has("ge") && value >= o.get("ge").getAsInt() || o.has("eq") && value == o.get("eq").getAsInt() || o.has("bit") && (value & o.get("bit").getAsInt()) != 0) return true;
			if (o.has("in")) for (var x : o.getAsJsonArray("in")) if (x.getAsInt() == value) return true;
		}
		return false;
	}
}
