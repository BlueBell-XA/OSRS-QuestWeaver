package com.questweaver.planner;

import com.google.gson.*;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import com.questweaver.planner.TripSupplies.Pack;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import net.runelite.api.QuestState;

/** Adds to each step what the full version's packing list says to bring, and where to get it, for a player who owns nothing. */
class ExportPack
{
	static Pack pack(Probe p, Stop s)
	{
		var items = p.items;
		if (RunecraftRoute.isRunecraftContinuation(s)) return TripSupplies.runecraftPack(items, s, p.runecraft.progress(s));
		if (KourendRoute.supports(s)) return TripSupplies.kourendPack(items, s, p.kourend.progress, s.destination != null && KourendRoute.inKourend(s.destination));
		if (HouseRoute.supports(s)) return TripSupplies.housePack(items, s, p.houses);
		if (KingdomRoute.supports(s)) return TripSupplies.kingdomPack(items, s, p.kingdom);
		if (GnomeRoute.supports(s)) return TripSupplies.gnomePack(items, s, p.gnome);
		if (RegionalRoute.supports(s)) return TripSupplies.regionalPack(items, s, p.regional);
		if (s == Stop.RETURN_CASKET) return TripSupplies.treasurePack(items, s, true);
		Stop as = s == Stop.MEET_COOK ? Stop.FINISH_COOK : s;
		return CheckpointPlanner.makePack(as, items, LumbridgeTrip.remainingWool(QuestState.NOT_STARTED, 0), 0, CheckpointPlanner.requiredRuneItem(as, true, true));
	}

	public static void main(String[] a) throws Exception
	{
		var route = new JsonParser().parse(Files.readString(Path.of(a[0]))).getAsJsonObject();
		new Probe().plan();
		var byQuest = new TreeMap<String, List<JsonObject>>();
		for (var l : route.getAsJsonArray("lanes"))
			for (var s : l.getAsJsonObject().getAsJsonArray("stops")) byQuest.computeIfAbsent(l.getAsJsonObject().get("quest").getAsString(), k -> new ArrayList<>()).add(s.getAsJsonObject());
		var bring = new ConcurrentHashMap<String, JsonArray>();
		var failed = new ConcurrentLinkedQueue<String>();
		var pool = Executors.newFixedThreadPool(6); var tasks = new ArrayList<Future<?>>();
		for (var e : byQuest.entrySet()) tasks.add(pool.submit(() -> {
			var q = QuestHelperQuest.valueOf(e.getKey());
			var byStage = new TreeMap<Integer, List<JsonObject>>();
			int previous = -1;
			// Steps are open from just after the previous group's last value.
			var lasts = new TreeSet<Integer>(); lasts.add(-1);
			for (var o : e.getValue()) if (o.has("last") && o.get("last").getAsInt() >= 0) lasts.add(o.get("last").getAsInt());
			for (var o : e.getValue())
			{
				int last = o.has("last") ? o.get("last").getAsInt() : 1000;
				Integer below = lasts.lower(last);
				byStage.computeIfAbsent(last < 0 ? -1 : (below == null ? -1 : below) + 1, k -> new ArrayList<>()).add(o);
			}
			for (var g : byStage.entrySet())
			{
				var p = g.getKey() < 0 ? Sweep.alone(q) : Discover.probe(q, Math.min(260, g.getKey()), null);
				if (g.getKey() < 0) p.state(q, 1, 0);
				p.items = Discover.empty();
				try { p.plan(); } catch (Exception ex) { failed.add(e.getKey() + " v" + g.getKey()); continue; }
				for (var o : g.getValue())
				{
					var s = Stop.valueOf(o.get("id").getAsString());
					Pack pack;
					try { pack = pack(p, s); } catch (RuntimeException ex) { failed.add(s + " " + ex); continue; }
					if (pack == null) continue;
					var list = new JsonArray();
					for (var entry : pack.entries)
					{
						if (entry.getQuantity() <= 0) continue;
						var x = new JsonObject();
						x.addProperty("item", entry.getItemId());
						if (entry.getQuantity() > 1) x.addProperty("qty", entry.getQuantity());
						x.addProperty("name", entry.getName());
						String how = entry.getDetail();
						if (how != null && !how.isEmpty() && !how.equals("Unnoted") && !how.equals("Noted")) x.addProperty("how", how);
						list.add(x);
					}
					// A container listed just before what it holds, such as a pot before a pot of flour, is ticked off by either.
					for (int i = 0; i + 1 < list.size(); i++)
					{
						var vessel = list.get(i).getAsJsonObject(); var product = list.get(i + 1).getAsJsonObject();
						if (product.get("name").getAsString().startsWith(vessel.get("name").getAsString() + " ")) vessel.addProperty("for", product.get("item").getAsInt());
					}
					// Fred takes balls of wool. The list names the raw wool to shear first.
					for (var x : list)
					{
						var w = x.getAsJsonObject();
						if (w.has("item") && w.get("item").getAsInt() == net.runelite.api.gameval.ItemID.WOOL && w.get("name").getAsString().equals("wool"))
						{ w.addProperty("item", net.runelite.api.gameval.ItemID.BALL_OF_WOOL); w.addProperty("name", "ball of wool"); }
						// Shears are only needed until the wool is spun.
						if (w.has("item") && w.get("item").getAsInt() == net.runelite.api.gameval.ItemID.SHEARS) w.addProperty("for", net.runelite.api.gameval.ItemID.BALL_OF_WOOL);
					}
					for (String tip : pack.instructions) { var x = new JsonObject(); x.addProperty("tip", tip); list.add(x); }
					if (list.size() > 0) bring.put(s.name(), list);
				}
			}
			return null;
		}));
		for (var t : tasks) t.get();
		pool.shutdown();
		System.out.println("steps with a bring list " + bring.size() + ", items " + bring.values().stream().mapToInt(JsonArray::size).sum() + ", failures " + failed.size());
		failed.stream().limit(8).forEach(System.out::println);
		for (var l : route.getAsJsonArray("lanes"))
			for (var s : l.getAsJsonObject().getAsJsonArray("stops"))
			{
				var o = s.getAsJsonObject(); o.remove("bring");
				var b = bring.get(o.get("id").getAsString());
				if (b != null) o.add("bring", b);
			}
		Files.writeString(Path.of(a[1]), Discover.merge(route, List.of(), true));
	}
}
