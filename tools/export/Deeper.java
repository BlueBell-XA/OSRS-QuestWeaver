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

/**
 * A second pass for steps that still share their progress value with the next step and have no check.
 * It tries every value from 1 to 300 for each game value the quest reads, at both ends of the stage,
 * then pairs of signals that must hold together.
 */
class Deeper
{
	/** A single signal: a varbit, varp or item, with the value to set. */
	static final class Signal
	{
		final String kind; final int id; final int value;
		Signal(String kind, int id, int value) { this.kind = kind; this.id = id; this.value = value; }
		void apply(Probe p, List<Stack> inventory)
		{
			if (kind.equals("varbit")) p.varbits.put(id, value);
			else if (kind.equals("varp")) p.varps.put(id, value);
			else inventory.add(new Stack(id, value, false));
		}
		JsonObject json(int from)
		{
			var o = new JsonObject();
			if (from > 0) o.addProperty("from", from);
			if (kind.equals("item")) { o.addProperty("item", id); if (value > 1) o.addProperty("min", value); o.addProperty("where", "inv"); }
			else { o.addProperty(kind, id); o.addProperty("eq", value); }
			return o;
		}
	}

	static Set<Stop> run(QuestHelperQuest q, int v, Set<Stop> mine, List<Signal> signals)
	{
		var p = Discover.probe(q, v, null);
		var inventory = new ArrayList<Stack>();
		signals.forEach(s -> s.apply(p, inventory));
		p.items = new Snapshot(inventory, List.of(), Optional.of(List.of()), false);
		return Discover.open(p, q, mine);
	}

	public static void main(String[] a) throws Exception
	{
		var route = new JsonParser().parse(Files.readString(Path.of(a[0]))).getAsJsonObject();
		new Probe().plan();
		var byQuest = new TreeMap<String, List<JsonObject>>();
		var lanes = new ArrayList<List<JsonObject>>();
		for (var l : route.getAsJsonArray("lanes"))
		{
			var lane = new ArrayList<JsonObject>();
			for (var s : l.getAsJsonObject().getAsJsonArray("stops")) { lane.add(s.getAsJsonObject()); byQuest.computeIfAbsent(l.getAsJsonObject().get("quest").getAsString(), k -> new ArrayList<>()).add(s.getAsJsonObject()); }
			lanes.add(lane);
		}
		// Steps the first pass left hidden.
		var hidden = new HashSet<String>();
		for (var lane : lanes)
			for (int i = 0; i + 1 < lane.size(); i++)
				if (Objects.equals(lane.get(i).get("last"), lane.get(i + 1).get("last")) && !lane.get(i).has("done")) hidden.add(lane.get(i).get("id").getAsString());
		System.out.println("hidden without a check " + hidden.size());
		var found = new ConcurrentHashMap<String, JsonArray>();
		var pool = Executors.newFixedThreadPool(6); var tasks = new ArrayList<Future<?>>();
		for (var e : byQuest.entrySet())
		{
			var targets = e.getValue().stream().filter(o -> hidden.contains(o.get("id").getAsString())).collect(Collectors.toList());
			if (targets.isEmpty()) continue;
			tasks.add(pool.submit(() -> {
				var q = QuestHelperQuest.valueOf(e.getKey());
				var mine = e.getValue().stream().map(o -> Stop.valueOf(o.get("id").getAsString())).collect(Collectors.toSet());
				var lasts = new TreeSet<Integer>(); lasts.add(-1);
				e.getValue().forEach(o -> { if (o.has("last")) lasts.add(o.get("last").getAsInt()); });
				var done = Discover.probe(q, 0, Discover.empty()); int complete = (Integer) Probe.field(q, "completeValue"); done.state(q, 2, complete == -1 ? 0 : complete);
				Log.ITEMS.get().clear(); Discover.open(done, q, mine);
				var baseV = new HashSet<>(done.readVarbits); var baseP = new HashSet<>(done.readVarps); var baseI = new HashSet<>(Log.ITEMS.get());
				Object own = Probe.field(q, "varbit"); Object ownP = Probe.field(q, "varPlayer");
				for (var t : targets)
				{
					var step = Stop.valueOf(t.get("id").getAsString());
					if (found.containsKey(step.name())) continue;
					int last = t.has("last") ? t.get("last").getAsInt() : 260;
					Integer below = lasts.lower(t.has("last") ? last : 1000);
					int first = below == null ? 0 : below + 1;
					for (int v : new TreeSet<>(List.of(first, Math.min(260, Math.max(first, last)))))
					{
						Log.ITEMS.get().clear();
						var p = Discover.probe(q, v, Discover.empty());
						var base = Discover.open(p, q, mine);
						if (base == null || !base.contains(step)) continue;
						var varbits = new TreeSet<>(p.readVarbits); varbits.removeAll(baseV); if (own != null) varbits.remove(Probe.id(own));
						var varps = new TreeSet<>(p.readVarps); varps.removeAll(baseP); if (ownP != null) varps.remove(Probe.id(ownP)); varps.remove(net.runelite.api.gameval.VarPlayerID.QP);
						var items = new TreeSet<>(Log.ITEMS.get()); items.removeAll(baseI);
						// Every value up to 300, one at a time.
						var singles = new ArrayList<Signal>();
						for (int id : varbits) for (int x = 1; x <= 300; x++) singles.add(new Signal("varbit", id, x));
						for (int id : varps) for (int x = 1; x <= 300; x++) singles.add(new Signal("varp", id, x));
						for (int id : items) for (int x : new int[]{1, 5, 30, 100}) singles.add(new Signal("item", id, x));
						var rules = new JsonArray();
						var moving = new ArrayList<Signal>();
						for (var s : singles)
						{
							var o = run(q, v, mine, List.of(s));
							if (o == null) continue;
							if (!o.contains(step)) rules.add(s.json(v));
							else if (!o.equals(base) && moving.size() < 40) moving.add(s);
						}
						// Pairs of signals that each change something, but not this step on their own.
						for (int i = 0; i < moving.size() && rules.size() == 0; i++)
							for (int j = i + 1; j < moving.size(); j++)
							{
								var x = moving.get(i); var y = moving.get(j);
								if (x.kind.equals(y.kind) && x.id == y.id) continue;
								var o = run(q, v, mine, List.of(x, y));
								if (o != null && !o.contains(step))
								{
									var both = new JsonObject(); if (v > 0) both.addProperty("from", v);
									var all = new JsonArray(); all.add(x.json(0)); all.add(y.json(0)); both.add("all", all); rules.add(both);
								}
							}
						if (rules.size() > 0) { found.put(step.name(), compact(rules)); break; }
					}
				}
				return null;
			}));
		}
		for (var t : tasks) t.get();
		pool.shutdown();
		System.out.println("newly checked " + found.size());
		for (var lane : lanes) for (var o : lane) { var f = found.get(o.get("id").getAsString()); if (f != null) o.add("done", f); }
		Files.writeString(Path.of(a[1]), Discover.merge(route, List.of(), true));
	}

	/** Runs of consecutive values for one varbit become a single range test, ge when it reaches 300. */
	static JsonArray compact(JsonArray rules)
	{
		var out = new JsonArray();
		var byVar = new TreeMap<String, TreeSet<Integer>>();
		var from = new HashMap<String, JsonElement>();
		for (var r : rules)
		{
			var o = r.getAsJsonObject();
			if (o.has("eq") && (o.has("varbit") || o.has("varp")))
			{
				String key = (o.has("varbit") ? "varbit:" + o.get("varbit").getAsInt() : "varp:" + o.get("varp").getAsInt());
				byVar.computeIfAbsent(key, k -> new TreeSet<>()).add(o.get("eq").getAsInt());
				if (o.has("from")) from.put(key, o.get("from"));
			}
			else if (!out.contains(o)) out.add(o);
		}
		byVar.forEach((key, values) -> {
			var parts = key.split(":");
			var o = new JsonObject();
			if (from.containsKey(key)) o.add("from", from.get(key));
			o.addProperty(parts[0], Integer.parseInt(parts[1]));
			int lowest = values.first();
			if (values.size() == 300 - lowest + 1) o.addProperty("ge", lowest);
			else if (values.size() <= 6) { var in = new JsonArray(); values.forEach(in::add); o.add("in", in); }
			else return;
			out.add(o);
		});
		return out;
	}
}
