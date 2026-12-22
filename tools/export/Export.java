package com.questweaver.planner;

import com.google.gson.*;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import net.runelite.api.Skill;
import net.runelite.api.QuestState;
import net.runelite.api.coords.WorldPoint;

/** Writes the stripped-down plugin's data files from the full planner. */
class Export
{
	static WorldPoint p(int x, int y) { return new WorldPoint(x, y, 0); }

	static Object get(Class<?> c, Object o, String name)
	{
		try { var f = c.getDeclaredField(name); f.setAccessible(true); return f.get(o); }
		catch (ReflectiveOperationException e) { throw new IllegalStateException(c + "." + name, e); }
	}

	static final List<Method> SURFACE = new ArrayList<>();
	static final Map<String, Method> TESTS = new HashMap<>();
	static final int LAST = 1000;

	static void loadClassifiers() throws Exception
	{
		var dir = Path.of(CheckpointPlanner.class.getProtectionDomain().getCodeSource().getLocation().toURI()).resolve("com/questweaver/planner");
		try (var files = Files.list(dir))
		{
			for (var f : files.sorted().collect(Collectors.toList()))
			{
				String n = f.getFileName().toString();
				if (!n.endsWith(".class") || n.contains("$")) continue;
				var c = Class.forName("com.questweaver.planner." + n.replace(".class", ""));
				for (var m : c.getDeclaredMethods())
				{
					if (!Modifier.isStatic(m.getModifiers()) || m.getParameterCount() != 1 || m.getParameterTypes()[0] != WorldPoint.class) continue;
					m.setAccessible(true);
					if (m.getReturnType() == WorldPoint.class && (m.getName().toLowerCase().contains("surface") || m.getName().equals("entrance")
						|| m.getName().equals("prerequisiteCaveEntrance") || m.getName().equals("westernQuestAnchor"))
						&& !(c == LunarProgress.class)) SURFACE.add(m);
					if (m.getReturnType() == boolean.class) TESTS.put(c.getSimpleName() + "." + m.getName(), m);
				}
			}
		}
	}

	static boolean is(String test, WorldPoint q)
	{
		var m = TESTS.get(test);
		if (m == null) throw new IllegalStateException(test);
		try { return (Boolean) m.invoke(null, q); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
	}

	static boolean box(WorldPoint q, int a, int b, int c, int d) { return q.getX() >= a && q.getY() >= b && q.getX() <= c && q.getY() <= d; }

	/** The connected area a point belongs to, or null when nothing in the travel map reaches it. */
	static String region(WorldPoint q)
	{
		if (is("FairyTravel.inZanaris", q)) return "zanaris";
		if (is("GiantDwarfProgress.inCity", q)) return "keldagrim";
		if (is("BetweenRockProgress.acrossFerry", q)) return "keldagrim-mine";
		if (is("GiantDwarfProgress.inCaves", q)) return "keldagrim-caves";
		if (is("DorgeshTransit.dorgeshSide", q)) return "dorgesh-kaan";
		if (box(q, 3200, 5956, 3391, 6111)) return "prifddinas";
		if (is("LunarTravel.island", q)) return "lunar-isle";
		if (is("LunarTravel.cove", q)) return "pirates-cove";
		if (is("FossilIslandTravel.onIsland", q)) return "fossil-island";
		if (is("WeissProgress.inWeiss", q)) return "weiss";
		if (is("GraveyardProgress.weissmere", q)) return "weissmere";
		if (is("ColdWarProgress.island", q)) return "iceberg";
		if (is("FremennikExilesProgress.island", q)) return "island-of-stone";
		if (is("MiscellaniaProgress.onIslands", q)) return "miscellania";
		if (FremennikIslesProgress.side(q) == FremennikIslesProgress.Side.JATIZSO) return "jatizso";
		if (FremennikIslesProgress.side(q) == FremennikIslesProgress.Side.NEITIZNOT) return "neitiznot";
		if (is("CorsairProgress.cove", q) || box(q, 2440, 2845, 2494, 2878)) return "corsair-cove";
		if (is("MonkeyRoute.onApeAtoll", q)) return "ape-atoll";
		if (is("ConchProgress.conch", q)) return "great-conch";
		if (is("RegionalRoute.entranaIsland", q)) return "entrana";
		if (is("DragonProgress.atCrandor", q)) return "crandor";
		if (is("DragonSlayerTwoProgress.onUngael", q)) return "ungael";
		if (is("DragonSlayerTwoProgress.onLithkren", q)) return "lithkren";
		if (is("RumDealProgress.onIsland", q)) return "braindeath-island";
		if (is("BrainRobberyProgress.harmony", q)) return "harmony-island";
		if (is("BrainRobberyProgress.mos", q)) return "mos-le-harmless";
		if (is("CursedSandsProgress.necropolis", q) || is("CursedSandsProgress.akpIsland", q)) return "necropolis";
		if (is("KourendRoute.inKourend", q)) return "kourend";
		if (is("VarlamoreTravel.inAldarin", q)) return "aldarin";
		if (is("VarlamoreTravel.inVarlamore", q)) return "varlamore";
		if (is("KaramjaTravel.island", q)) return "karamja";
		if (is("SinsProgress.graveyard", q)) return "icyene-graveyard";
		if (is("HallowvaleProgress.insideMeiyerditch", q)) return "meiyerditch";
		if (is("MorytaniaRoute.onDragontooth", q)) return "dragontooth";
		if (is("ManorMysteryProgress.island", q)) return null;
		if (is("ElfTravel.insideTirannwn", q)) return "tirannwn";
		if (is("MorytaniaRoute.eastOfSalve", q)) return "morytania";
		if (box(q, 3120, 2720, 3600, 3115)) return "desert";
		if (q.getX() >= 2300 && q.getX() <= 3420 && q.getY() >= 2950 && q.getY() < 4000) return "mainland";
		return null;
	}

	static WorldPoint surface(WorldPoint q)
	{
		for (int i = 0; i < 4; i++)
		{
			WorldPoint before = q;
			for (var m : SURFACE)
			{
				try { var r = (WorldPoint) m.invoke(null, q); if (r != null) q = r; }
				catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
			}
			if (is("ArravProgress.inPhoenixBase", q)) q = Stop.ARRAV_STRAVEN.destination;
			if (is("CatQuestProgress.inPyramid", q)) q = Stop.IC_MEMORY.destination;
			if (is("SoulBaneProgress.inRift", q)) q = Stop.SOUL_ENTER.destination;
			if (is("RagThirdProgress.inAsylum", q)) q = Stop.RAG3_REENTER.destination;
			if (is("MountainDaughterProgress.inCave", q)) q = Stop.MD_CAVE.destination;
			if (is("FremennikIslesProgress.inCaves", q)) q = Stop.FI_CAVE.destination;
			if (is("TowerOfLifeProgress.inBasement", q)) q = Stop.TOL_ENTER.destination;
			if (is("CabinFeverProgress.atSea", q)) q = Stop.CFV_SAIL.destination;
			if (is("EarlyQuestProgress.iceDungeon", q)) q = EarlyQuestProgress.ICE_DUNGEON_ENTRANCE;
			if (is("FoundryProgress.inside", q)) q = FoundryProgress.ENTRANCE;
			if (is("CorsairProgress.cavern", q)) q = CorsairProgress.TESS_ENTRANCE;
			if (q.getY() >= 10000 && FremennikProgress.interior(q) != null) q = FremennikProgress.interior(q).destination;
			if (is("BoneVoyageProgress.sailing", q)) q = FossilIslandTravel.DIGSITE;
			if (is("ElfTravel.undergroundPass", q)) q = Stop.UP_ENTER.destination;
			if (q.equals(before)) break;
		}
		// Dungeons sit 6,400 tiles north of the ground above them.
		if (region(q) == null && q.getY() >= 9000 && q.getY() < 10500)
		{
			var above = new WorldPoint(q.getX(), q.getY() - 6400, 0);
			if (region(above) != null && !is("ElfTravel.undergroundPass", q)) return above;
		}
		return q;
	}

	static JsonArray xyz(WorldPoint q) { var a = new JsonArray(); a.add(q.getX()); a.add(q.getY()); if (q.getPlane() != 0) a.add(q.getPlane()); return a; }

	static JsonObject skills(Map<Skill, Integer> m) { var o = new JsonObject(); new TreeMap<>(m).forEach((s, l) -> o.addProperty(s.name(), l)); return o; }

	static final class Node { Stop stop; int last; Map<Skill, Integer> gate = Map.of(); }

	public static void main(String[] args) throws Exception
	{
		loadClassifiers();
		var out = Path.of(args[0]);
		var all = Sweep.all();
		var fresh = new Probe().plan();
		var visit = Arrays.stream(CheckpointPlanner.class.getDeclaredMethods()).filter(m -> m.getName().equals("visit")).findFirst().get();
		visit.setAccessible(true);
		var visitClass = visit.getReturnType();
		var gates = RegionalRoute.class.getDeclaredMethod("checkpointSkills", Stop.class);
		gates.setAccessible(true);
		var probe = new Probe();
		probe.plan();

		// Fixed facts about each quest.
		var definitions = new HashMap<QuestHelperQuest, Object>();
		for (Object d : (List<?>) get(RegionalRoute.class, null, "QUESTS")) definitions.put((QuestHelperQuest) get(d.getClass(), d, "quest"), d);
		var houses = new HashMap<QuestHelperQuest, HouseRoute.Definition>();
		for (Object d : (List<?>) get(HouseRoute.class, null, "DEFINITIONS")) houses.put(((HouseRoute.Definition) d).quest, (HouseRoute.Definition) d);

		// Lanes per quest, with the last progress number at which each stop is still open.
		var lanes = new TreeMap<QuestHelperQuest, List<List<Node>>>();
		var nodes = new TreeMap<Stop, Node>();
		int pulled = 0;
		for (var e : all.entrySet())
		{
			var quest = e.getKey();
			var r = e.getValue();
			var last = new HashMap<Stop, Integer>();
			r.at.forEach((v, cs) -> cs.forEach(c -> c.forEach(s -> last.put(s, v == 260 ? LAST : v))));
			List<List<Stop>> chains = r.fresh;
			if (quest == QuestHelperQuest.HAZEEL_CULT)
			{
				var order = new LinkedHashSet<Stop>(r.fresh.get(0));
				r.at.forEach((v, cs) -> cs.forEach(c -> c.forEach(s -> { if (last.get(s) == (v == 260 ? LAST : v)) order.add(s); })));
				chains = List.of(List.copyOf(order));
			}
			var built = new ArrayList<List<Node>>();
			for (var chain : chains)
			{
				var lane = new ArrayList<Node>();
				for (var s : chain) { var n = new Node(); n.stop = s; n.last = last.getOrDefault(s, -1); lane.add(n); nodes.put(s, n); }
				// Stops the planner only re-adds to replace a lost item must not outlive the steps after them.
				int bound = LAST;
				for (int i = lane.size() - 1; i >= 0; i--)
				{
					var n = lane.get(i);
					if (n.last < 0 && i > 0 && bound < LAST) n.last = -2;
					if (n.last == -2) { n.last = bound; continue; }
					if (n.last > bound) { pulled++; n.last = bound; }
					else if (n.last >= 0) bound = n.last;
				}
				built.add(lane);
			}
			lanes.put(quest, built);
		}
		System.out.println("stops " + nodes.size() + " pulled " + pulled);

		// Which stop must come before another.
		var requires = new TreeMap<Stop, TreeSet<Stop>>();
		var dropped = new TreeSet<String>();
		java.util.function.BiConsumer<Stop, Collection<Stop>> need = (s, ns) -> {
			if (!nodes.containsKey(s)) { dropped.add(s.name()); return; }
			for (var x : ns)
			{
				// The other ending of the same quest opens the same things.
				var n = x == Stop.HC_CERIL_FINISH ? nodes.keySet().stream().filter(y -> y.quest == x.quest && RegionalRoute.questPointsAt(y) > 0).findFirst().orElse(x) : x;
				if (nodes.containsKey(n)) { if (n != s) requires.computeIfAbsent(s, k -> new TreeSet<>()).add(n); } else dropped.add(s.name() + "<-" + n.name());
			}
		};
		fresh.requires.forEach(need::accept);
		all.values().forEach(r -> r.requires.forEach(need::accept));
		RegionalRoute.checkpointAccessPrerequisites().forEach(need::accept);
		RegionalRoute.declaredPrerequisites().forEach((q, ns) -> { if (lanes.containsKey(q) && !lanes.get(q).isEmpty()) need.accept(lanes.get(q).get(0).get(0).stop, ns); });
		System.out.println("requires " + requires.size() + " dropped " + dropped);

		var finish = new TreeMap<QuestHelperQuest, Stop>();
		for (var e : lanes.entrySet())
		{
			if (e.getValue().isEmpty()) continue;
			Stop end = null;
			for (var lane : e.getValue()) for (var n : lane) if (RegionalRoute.questPointsAt(n.stop) > 0) end = n.stop;
			var d = definitions.get(e.getKey());
			if (end == null && d != null)
			{
				var m = d.getClass().getDeclaredMethod("finish"); m.setAccessible(true);
				var f = (Stop) m.invoke(d);
				if (nodes.containsKey(f)) end = f;
			}
			if (end == null) { var lane = e.getValue().get(e.getValue().size() - 1); end = lane.get(lane.size() - 1).stop; }
			finish.put(e.getKey(), end);
		}
		var lanePrev = new HashMap<Stop, Stop>();
		lanes.values().forEach(ls -> ls.forEach(l -> { for (int i = 1; i < l.size(); i++) lanePrev.put(l.get(i).stop, l.get(i - 1).stop); }));
		// transitive: a quest prerequisite that no step waits for holds back the start of the quest.
		for (var e : lanes.entrySet()) for (var p : CapeRewards.PREREQUISITES.getOrDefault(e.getKey(), Set.of()))
		{
			var end = finish.get(p);
			if (end == null) { if (p != QuestHelperQuest.LEARNING_THE_ROPES) System.out.println("no finish for " + p); continue; }
			var seen = new HashSet<Stop>(); var queue = new ArrayDeque<Stop>();
			e.getValue().forEach(l -> l.forEach(n -> queue.add(n.stop)));
			while (!queue.isEmpty()) { var s = queue.pop(); if (!seen.add(s)) continue; if (lanePrev.containsKey(s)) queue.add(lanePrev.get(s)); queue.addAll(requires.getOrDefault(s, new TreeSet<>())); }
			if (seen.contains(end)) continue;
			System.out.println("start gate " + e.getKey() + " <- " + p);
			e.getValue().forEach(l -> need.accept(l.get(0).stop, List.of(end)));
		}
		var colour = new HashMap<Stop, Integer>();
		for (var s : nodes.keySet()) cycle(s, lanePrev, requires, colour, new ArrayDeque<>());

		// Quests.
		var quests = new JsonArray();
		var index = new TreeMap<QuestHelperQuest, Integer>();
		var used = new TreeSet<QuestHelperQuest>(lanes.keySet());
		used.addAll(CapeRewards.quests());
		CapeRewards.PREREQUISITES.forEach((q, ps) -> { used.add(q); used.addAll(ps); });
		int emptyQuests = 0;
		for (var q : used)
		{
			index.put(q, quests.size());
			var o = new JsonObject();
			o.addProperty("id", q.name());
			o.addProperty("name", q.getName());
			boolean feast = FeastRescueProgress.covers(q) && q != QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE || q == QuestHelperQuest.RECIPE_FOR_DISASTER_START;
			if (q.getId() != -1 && !feast) o.addProperty("script", q.getId());
			var b = Probe.field(q, "varbit"); var v = Probe.field(q, "varPlayer");
			if (b != null) o.addProperty("varbit", Probe.id(b)); else if (v != null) o.addProperty("varp", Probe.id(v));
			int done = (Integer) Probe.field(q, "completeValue");
			if (q == QuestHelperQuest.RECIPE_FOR_DISASTER_START) done = 3;
			else if (feast)
			{
				for (done = 1; done < 400; done++)
				{
					var pr = new Probe(); pr.defaultStatus = 0; pr.varbits.put(net.runelite.api.gameval.VarbitID.HUNDRED_MAIN_QUEST_VAR, 3); pr.setVar(q, done);
					if (q.getQuestHelper().getState(pr.client) == QuestState.FINISHED) break;
				}
				if (done == 400) System.out.println("no completion value: " + q);
			}
			if (done != -1) o.addProperty("done", done);
			if ("F2P".equals(String.valueOf(q.getQuestType().name()))) o.addProperty("free", true);
			int points = CapeRewards.QUEST_POINTS.getOrDefault(q, 0);
			if (points > 0) o.addProperty("points", points);
			int required = RegionalRoute.requiredQuestPoints(q);
			if (required > 0) o.addProperty("needPoints", required);
			int capeRequired = CapeRewards.REQUIRED_POINTS.getOrDefault(q, 0);
			if (capeRequired != required) o.addProperty("rewardPoints", capeRequired);
			var levels = new TreeMap<>(CapeRewards.LEVELS.getOrDefault(q, Map.of()));
			if (!levels.isEmpty()) o.add("levels", skills(levels));
			var xp = CapeRewards.FIXED_XP.get(q);
			if (xp != null) o.add("xp", skills(xp));
			var after = CapeRewards.PREREQUISITES.get(q);
			if (after != null && !after.isEmpty()) { var a = new JsonArray(); new TreeSet<>(after).forEach(x -> a.add(x.name())); o.add("after", a); }
			if (finish.containsKey(q)) o.addProperty("finish", finish.get(q).name());
			// Levels needed to start. Levels only checked partway through sit on their own stop.
			var start = new TreeMap<Skill, Integer>();
			var d = definitions.get(q);
			@SuppressWarnings("unchecked") var own = d != null ? (Map<Skill, Integer>) get(d.getClass(), d, "levels") : houses.containsKey(q) ? houses.get(q).levels : Map.<Skill, Integer>of();
			start.putAll(own);
			var mid = new TreeMap<Skill, Integer>();
			for (var lane : lanes.getOrDefault(q, List.of())) for (var n : lane)
			{
				try { @SuppressWarnings("unchecked") var g = (Map<Skill, Integer>) gates.invoke(probe.regional, n.stop); n.gate = g; g.forEach((s, l) -> mid.merge(s, l, Math::max)); }
				catch (InvocationTargetException x) { n.gate = Map.of(); }
			}
			levels.forEach((s, l) -> { if (start.getOrDefault(s, 0) < l && mid.getOrDefault(s, 0) < l) start.merge(s, l, Math::max); });
			if (!start.isEmpty()) o.add("start", skills(start));
			if (lanes.getOrDefault(q, List.of()).isEmpty()) emptyQuests++;
			quests.add(o);
		}
		System.out.println("quests " + quests.size() + " without a lane " + emptyQuests);

		// Stops, grouped in lanes.
		var stops = new JsonArray();
		var regions = new TreeMap<String, Integer>();
		var unknown = new TreeMap<String, Integer>();
		for (var e : lanes.entrySet()) for (var lane : e.getValue())
		{
			var l = new JsonArray();
			WorldPoint anchor = null; String anchorRegion = null;
			// An isolated quest area borrows the way in from the nearest connected stop before or after it.
			for (var n : lane) if (n.stop.destination != null) { var s = surface(n.stop.destination); if (region(s) != null) { anchor = s; anchorRegion = region(s); break; } }
			for (var n : lane)
			{
				var o = new JsonObject();
				var s = n.stop;
				o.addProperty("id", s.name());
				o.addProperty("title", s.title);
				o.addProperty("place", s.location);
				o.addProperty("text", s.instruction);
				if (n.last != LAST) o.addProperty("last", n.last);
				if (!n.gate.isEmpty()) o.add("levels", skills(n.gate));
				if (requires.containsKey(s)) { var a = new JsonArray(); requires.get(s).forEach(x -> a.add(x.name())); o.add("after", a); }
				Object v = visit.invoke(null, s, null, 0, null, null, probe.regional, null, false);
				@SuppressWarnings("unchecked") var approach = new ArrayList<>((List<WorldPoint>) get(visitClass, v, "approach"));
				var end = (WorldPoint) get(visitClass, v, "end");
				int prep = (Integer) get(visitClass, v, "preparation");
				approach.removeIf(Objects::isNull);
				if (s == Stop.EJ_FLIGHT) end = BalloonTravel.TAVERLEY;
				if (approach.isEmpty() && s.destination != null && !RegionalRoute.inventoryAction(s)) approach.add(s.destination);
				if (end != null && !approach.isEmpty() && !approach.get(approach.size() - 1).equals(end)) approach.add(end);
				if (prep > 0) o.addProperty("prep", prep);
				// Each point is written as x, y, plane, region, entrance x, entrance y.
				var path = new JsonArray();
				for (var q : approach)
				{
					var ground = surface(q);
					String region = region(ground);
					boolean inside = !ground.equals(q) && (q.getY() >= 4200 || region(q) == null || ground.distanceTo2D(q) > 60);
					if (region == null) { unknown.merge(s.quest.name(), 1, Integer::sum); if (anchor != null) { ground = anchor; region = anchorRegion; } else { ground = p(3222, 3218); region = "mainland"; } inside = true; }
					else { anchor = ground; anchorRegion = region; }
					var a = new JsonArray();
					a.add(q.getX()); a.add(q.getY()); a.add(q.getPlane()); a.add(regions.computeIfAbsent(region, k -> regions.size()));
					if (inside) { a.add(ground.getX()); a.add(ground.getY()); }
					path.add(a);
				}
				if (path.size() > 0) o.add("path", path);
				if (s.destination != null) o.add("at", xyz(s.destination));
				l.add(o);
			}
			var lo = new JsonObject(); lo.addProperty("quest", e.getKey().name()); lo.add("stops", l); stops.add(lo);
		}
		System.out.println("regions " + regions.keySet());
		System.out.println("isolated points " + unknown);

		var root = new JsonObject(); root.add("quests", quests); root.add("lanes", stops);
		var names = new String[regions.size()]; regions.forEach((n, i) -> names[i] = n);
		root.add("regions", new Gson().toJsonTree(names));
		root.add("links", Links.build(regions));
		Files.createDirectories(out);
		var gson = new GsonBuilder().disableHtmlEscaping().create();
		var text = new StringBuilder("{\n\"regions\":" + gson.toJson(root.get("regions")) + ",\n\"links\":[\n");
		rows(text, root.getAsJsonArray("links"), gson); text.append("],\n\"quests\":[\n"); rows(text, quests, gson); text.append("],\n\"lanes\":[\n");
		for (int i = 0; i < stops.size(); i++)
		{
			var lane = stops.get(i).getAsJsonObject();
			text.append("{\"quest\":").append(lane.get("quest")).append(",\"stops\":[\n"); rows(text, lane.getAsJsonArray("stops"), gson);
			text.append(i + 1 < stops.size() ? "]},\n" : "]}\n");
		}
		text.append("]\n}\n");
		Files.writeString(out.resolve("route.json"), text.toString());
		Files.writeString(out.resolve("rewards.json"), rewards(gson));
		System.out.println("bytes " + Files.size(out.resolve("route.json")));
	}

	static JsonArray names(Set<Skill> skills) { var a = new JsonArray(); new TreeSet<>(skills).forEach(x -> a.add(x.name())); return a; }

	static String rewards(Gson gson) throws Exception
	{
		var awards = new JsonArray();
		for (var w : CapeRewards.AWARDS)
		{
			var o = new JsonObject(); o.addProperty("quest", w.getQuest().name()); o.addProperty("xp", w.getXp()); o.addProperty("count", w.getCount());
			o.addProperty("level", w.getMinimumLevel()); o.add("skills", names(w.getSkills())); awards.add(o);
		}
		var held = new JsonArray();
		var free = Set.of("X_MARKS", "ERNEST", "ARRAV", "ROMEO", "DEMON", "KNIGHTS", "MUDFOOT", "MILK");
		for (var r : QuestLampPlan.Reward.values())
		{
			var o = new JsonObject(); o.addProperty("name", r.name);
			var items = new JsonArray(); if (r.itemId >= 0) items.add(r.itemId);
			if (r == QuestLampPlan.Reward.KINGDOM) items.add(net.runelite.api.gameval.ItemID.ARCHITECTURAL_ALLIANCE_LAMP);
			// A Hallowvale tome with fewer chapters left is a different item.
			if (r == QuestLampPlan.Reward.HALLOW_TOME) { o.addProperty("chapters", true); items.add(net.runelite.api.gameval.ItemID.MYQ3_XP_TOME_2); items.add(net.runelite.api.gameval.ItemID.MYQ3_XP_TOME_1); }
			o.add("items", items);
			o.addProperty("xp", r.xp); o.addProperty("count", r.maximumCount); o.addProperty("level", r.minimumLevel); o.add("skills", names(r.allowedSkills));
			if (free.contains(r.name())) o.addProperty("free", true);
			// The item stays in the inventory after use, so a varbit counts the uses.
			var used = Map.of(QuestLampPlan.Reward.MILK, net.runelite.api.gameval.VarbitID.COWBOSS_REWARD_LAMP,
				QuestLampPlan.Reward.LEAF, net.runelite.api.gameval.VarbitID.ANL_REWARD_LAMP_USED,
				QuestLampPlan.Reward.GRAVEYARD, net.runelite.api.gameval.VarbitID.GRAVEYARD_REWARD_LAMPS);
			if (used.containsKey(r)) o.addProperty("used", used.get(r));
			var after = Map.of(QuestLampPlan.Reward.MILK, QuestHelperQuest.THE_IDES_OF_MILK, QuestLampPlan.Reward.LEAF, QuestHelperQuest.A_NEW_LEAF,
				QuestLampPlan.Reward.DAWN, QuestHelperQuest.THE_FINAL_DAWN, QuestLampPlan.Reward.X_MARKS, QuestHelperQuest.X_MARKS_THE_SPOT);
			if (after.containsKey(r)) o.addProperty("after", after.get(r).name());
			if (r.itemId < 0)
			{
				o.addProperty("quest", r.checkpoint.quest.name());
				int[] d = r == QuestLampPlan.Reward.ISLES ? new int[]{330, 332, 332, 1} : r == QuestLampPlan.Reward.TOURIST ? new int[]{27, 29, 29, 1}
					: r == QuestLampPlan.Reward.STORM ? new int[]{124, 124, 125, 1} : new int[]{50, 65, 74, 5};
				o.addProperty("from", d[0]); o.addProperty("to", d[1]); o.addProperty("end", d[2]); o.addProperty("step", d[3]);
			}
			held.add(o);
		}
		var text = new StringBuilder("{\n\"awards\":[\n"); rows(text, awards, gson); text.append("],\n\"held\":[\n"); rows(text, held, gson); return text.append("]\n}\n").toString();
	}

	static void rows(StringBuilder text, JsonArray rows, Gson gson)
	{
		for (int i = 0; i < rows.size(); i++) text.append(gson.toJson(rows.get(i))).append(i + 1 < rows.size() ? ",\n" : "\n");
	}

	static void cycle(Stop s, Map<Stop, Stop> prev, Map<Stop, TreeSet<Stop>> requires, Map<Stop, Integer> colour, Deque<Stop> path)
	{
		if (colour.getOrDefault(s, 0) == 2) return;
		if (colour.getOrDefault(s, 0) == 1) { System.out.println("CYCLE at " + s + " via " + path.stream().limit(12).map(Stop::name).collect(Collectors.joining(","))); return; }
		colour.put(s, 1); path.push(s);
		if (prev.containsKey(s)) cycle(prev.get(s), prev, requires, colour, path);
		for (var r : requires.getOrDefault(s, new TreeSet<>())) cycle(r, prev, requires, colour, path);
		path.pop(); colour.put(s, 2);
	}
}
