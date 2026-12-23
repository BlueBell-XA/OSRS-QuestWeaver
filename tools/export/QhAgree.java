package com.questhelper;

import com.google.gson.*;
import com.questhelper.managers.QuestContainerManager;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.requirements.Requirement;
import com.questhelper.steps.ConditionalStep;
import com.questhelper.steps.QuestStep;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import net.runelite.api.*;
import net.runelite.api.gameval.InventoryID;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Sets random game values and items, then compares each converted guide condition with Quest Helper's own answer.
 * Conditions that look at places, NPCs, scenery, widgets or messages are left out: the mocked game has none.
 */
public class QhAgree extends MockedTest
{
	static final Set<String> SKIP = Set.of("area", "npc", "talking", "object", "ground", "widget", "dialog", "chat", "instance", "loaded");

	static boolean pure(JsonElement e)
	{
		if (e.isJsonArray()) { for (var x : e.getAsJsonArray()) if (!pure(x)) return false; return true; }
		if (!e.isJsonObject()) return true;
		for (var entry : e.getAsJsonObject().entrySet()) { if (SKIP.contains(entry.getKey())) return false; if (!pure(entry.getValue())) return false; }
		return true;
	}

	/** Clears what Quest Helper's conditions remember from earlier checks, so each random state stands alone. */
	static void forget(Object r)
	{
		if (r == null) return;
		for (Class<?> c = r.getClass(); c != null && c != Object.class; c = c.getSuperclass())
			for (Field f : c.getDeclaredFields())
			{
				if (Modifier.isStatic(f.getModifiers())) continue;
				try
				{
					f.setAccessible(true);
					if (f.getName().equals("hasPassed") && f.getType() == boolean.class) f.setBoolean(r, false);
					else if (Requirement.class.isAssignableFrom(f.getType())) forget(f.get(r));
					else if (List.class.isAssignableFrom(f.getType()) && f.get(r) != null) for (Object x : (List<?>) f.get(r)) if (x instanceof Requirement) forget(x);
				}
				catch (ReflectiveOperationException | RuntimeException e) { }
			}
	}

	static void ids(JsonElement e, Set<Integer> varbits, Set<Integer> varps, Set<Integer> items)
	{
		if (e.isJsonArray()) { for (var x : e.getAsJsonArray()) ids(x, varbits, varps, items); return; }
		if (!e.isJsonObject()) return;
		var o = e.getAsJsonObject();
		if (o.has("varbit")) varbits.add(o.get("varbit").getAsInt());
		if (o.has("varp")) varps.add(o.get("varp").getAsInt());
		if (o.has("item")) items.add(o.get("item").getAsInt());
		if (o.has("items")) o.getAsJsonArray("items").forEach(x -> items.add(x.getAsInt()));
		for (var entry : o.entrySet()) ids(entry.getValue(), varbits, varps, items);
	}

	public static void main(String[] a) throws Exception
	{
		var guides = new JsonParser().parse(Files.readString(Path.of(a[0]))).getAsJsonObject();
		var walk = new QhAgree();
		walk.setUp();
		when(walk.client.getIntStack()).thenReturn(new int[]{1, 1, 1, 1});
		when(walk.questHelperConfig.solvePuzzles()).thenReturn(true);
		var gson = new Gson();
		var checkClass = Class.forName("com.questweaver.Step$Check");
		var checkerClass = Class.forName("com.questweaver.Checker");
		var memoryClass = Class.forName("com.questweaver.Memory");
		var memoryMake = memoryClass.getDeclaredConstructor(); memoryMake.setAccessible(true);
		var make = checkerClass.getDeclaredConstructor(Client.class, Map.class, memoryClass); make.setAccessible(true);
		var holds = checkerClass.getDeclaredMethod("holds", checkClass); holds.setAccessible(true);
		var random = new Random(11);
		long compared = 0, same = 0, skipped = 0;
		var differ = new TreeMap<String, Integer>();
		var examples = new ArrayList<String>();
		for (var quest : QuestHelperQuest.values())
		{
			if (!guides.has(quest.name())) continue;
			var helper = quest.getQuestHelper();
			helper.setQuest(quest); walk.injector.injectMembers(helper); helper.setQuestHelperPlugin(walk.questHelperPlugin); helper.setConfig(walk.questHelperConfig);
			try { helper.init(); } catch (Exception e) { continue; }
			Map<Integer, QuestStep> steps;
			try { @SuppressWarnings("unchecked") var s = (Map<Integer, QuestStep>) QhWalk.get(helper, "steps"); steps = s; }
			catch (IllegalStateException e) { continue; }
			// The same leaves and conditions, in the same order, as QhWalk wrote them.
			var byStep = new LinkedHashMap<QuestStep, List<Integer>>();
			new TreeMap<>(steps).forEach((v, s) -> byStep.computeIfAbsent(s, k -> new ArrayList<>()).add(v));
			var blocks = guides.getAsJsonArray(quest.name());
			int b = 0;
			for (var e : byStep.entrySet())
			{
				var flat = new ArrayList<Object[]>();
				QhWalk.flatten(e.getKey(), List.of(), flat);
				var parts = blocks.get(b++).getAsJsonObject().getAsJsonArray("parts");
				for (var p : parts)
				{
					var part = p.getAsJsonObject();
					if (!part.has("when")) continue;
					if (!pure(part.get("when"))) { skipped++; continue; }
					@SuppressWarnings("unchecked") var conds = (List<Requirement>) flat.get(part.get("rank").getAsInt())[1];
					var check = gson.fromJson(part.get("when"), checkClass);
					var varbits = new HashSet<Integer>(); var varps = new HashSet<Integer>(); var items = new HashSet<Integer>();
					ids(part.get("when"), varbits, varps, items);
					for (int n = 0; n < 12; n++)
					{
						var vb = new HashMap<Integer, Integer>(); var vp = new HashMap<Integer, Integer>(); var inv = new HashMap<Integer, Integer>();
						for (int id : varbits) vb.put(id, random.nextInt(8) == 0 ? random.nextInt(200) : random.nextInt(12));
						for (int id : varps) vp.put(id, random.nextInt(8) == 0 ? random.nextInt(200) : random.nextInt(12));
						for (int id : items) if (random.nextBoolean()) inv.put(id, 1 + random.nextInt(random.nextBoolean() ? 3 : 30));
						reset(walk.client);
						when(walk.client.getIntStack()).thenReturn(new int[]{1, 1, 1, 1});
						when(walk.client.getVarbitValue(anyInt())).thenAnswer(i -> vb.getOrDefault((Integer) i.getArgument(0), 0));
						when(walk.client.getVarpValue(anyInt())).thenAnswer(i -> vp.getOrDefault((Integer) i.getArgument(0), 0));
						var container = mock(ItemContainer.class);
						when(container.count(anyInt())).thenAnswer(i -> inv.getOrDefault((Integer) i.getArgument(0), 0));
						when(walk.client.getItemContainer(InventoryID.INV)).thenReturn(container);
						QuestContainerManager.getInventoryData().update(inv.entrySet().stream().map(x -> new Item(x.getKey(), x.getValue())).toArray(Item[]::new));
						QuestContainerManager.getEquippedData().update(new Item[0]);
						conds.forEach(QhAgree::forget);
						boolean theirs = conds.stream().allMatch(c -> c.check(walk.client));
						var checker = make.newInstance(walk.client, Map.of(), memoryMake.newInstance());
						boolean ours = (Boolean) holds.invoke(checker, check);
						compared++;
						if (ours == theirs) same++;
						else { differ.merge(quest.name(), 1, Integer::sum); if (examples.size() < 10) examples.add(quest.name() + ": " + part.get("text").getAsString() + " ours=" + ours + " " + part.get("when")); }
					}
				}
			}
		}
		System.out.printf("compared %d, same %d (%.2f%%), left out %d conditions that need a live scene%n", compared, same, 100.0 * same / compared, skipped);
		System.out.println("differ " + differ);
		examples.forEach(x -> System.out.println(x.substring(0, Math.min(400, x.length()))));
		Runtime.getRuntime().halt(0);
	}
}
