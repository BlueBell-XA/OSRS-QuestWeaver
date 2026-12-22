package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.lang.reflect.*;
import java.util.*;
import net.runelite.api.*;
import net.runelite.api.coords.WorldPoint;

/** Runs the full planner against a scripted client. */
class Probe
{
	final Map<Integer, Integer> status = new HashMap<>();
	final Map<Integer, Integer> varbits = new HashMap<>();
	final Map<Integer, Integer> varps = new HashMap<>();
	int defaultStatus = 1;
	int level = 99;
	WorldPoint at = new WorldPoint(3222, 3218, 0);
	final int[] stack = new int[1000];
	final Set<Integer> readVarbits = new HashSet<>();
	final Set<Integer> readVarps = new HashSet<>();
	TripSupplies.Snapshot items;
	final Client client;
	final net.runelite.client.config.ConfigManager config;

	Probe()
	{
		var player = (Player) Proxy.newProxyInstance(Probe.class.getClassLoader(), new Class[]{Player.class}, (p, m, a) ->
			m.getName().equals("getWorldLocation") ? at : zero(p, m, a));
		client = (Client) Proxy.newProxyInstance(Probe.class.getClassLoader(), new Class[]{Client.class}, (p, m, a) -> {
			switch (m.getName())
			{
				case "getVarbitValue": readVarbits.add((Integer) a[a.length - 1]); return varbits.getOrDefault((Integer) a[a.length - 1], 0);
				case "getVarpValue": readVarps.add((Integer) a[a.length - 1]); return varps.getOrDefault((Integer) a[a.length - 1], 0);
				case "getIntStack": return stack;
				case "runScript": {
					Object[] args = (Object[]) a[0];
					stack[0] = status.getOrDefault((Integer) args[args.length - 1], defaultStatus);
					return null;
				}
				case "getRealSkillLevel": case "getBoostedSkillLevel": return a[0] == Skill.HITPOINTS ? Math.max(10, level) : level;
				case "getSkillExperience": return level >= 99 ? 14_000_000 : a[0] == Skill.HITPOINTS ? Math.max(1154, Experience.getXpForLevel(level)) : Experience.getXpForLevel(level);
				case "getWorldType": return EnumSet.of(WorldType.MEMBERS);
				case "getAccountType": return net.runelite.api.vars.AccountType.NORMAL;
				case "getGameState": return GameState.LOGGED_IN;
				case "getLocalPlayer": return player;
				default: return zero(p, m, a);
			}
		});
		varps.put(net.runelite.api.gameval.VarPlayerID.QP, 400);
		config = org.mockito.Mockito.mock(net.runelite.client.config.ConfigManager.class, org.mockito.Mockito.withSettings().stubOnly());
	}

	static Object zero(Object p, Method m, Object[] a)
	{
		if (m.getName().equals("hashCode")) return System.identityHashCode(p);
		if (m.getName().equals("equals")) return p == a[0];
		Class<?> t = m.getReturnType();
		if (t == int.class) return 0;
		if (t == boolean.class) return false;
		if (t == long.class) return 0L;
		if (t == double.class) return 0d;
		if (t == float.class) return 0f;
		if (t == short.class) return (short) 0;
		if (t == byte.class) return (byte) 0;
		if (t == String.class) return null;
		return null;
	}

	void state(QuestHelperQuest quest, int value, Integer var)
	{
		if (quest.getId() != -1) status.put(quest.getId(), value);
		if (var != null) setVar(quest, var);
	}

	static Object field(Object o, String name)
	{
		try { var f = QuestHelperQuest.class.getDeclaredField(name); f.setAccessible(true); return f.get(o); }
		catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
	}

	static int id(Object v)
	{
		try { var m = v.getClass().getMethod("getId"); m.setAccessible(true); return (Integer) m.invoke(v); }
		catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
	}

	void setVar(QuestHelperQuest quest, int value)
	{
		Object b = field(quest, "varbit"), v = field(quest, "varPlayer");
		if (b != null) varbits.put(id(b), value);
		else if (v != null) varps.put(id(v), value);
	}

	RegionalRoute regional;
	HouseRoute houses;
	KingdomRoute kingdom;
	GnomeRoute gnome;
	RunecraftRoute runecraft;
	KourendRoute kourend;

	HouseRoute.Plan plan() throws Exception
	{
		var none = Set.<Stop>of();
		var cook = QuestHelperQuest.COOKS_ASSISTANT.getState(client);
		var sheep = QuestHelperQuest.SHEEP_SHEARER.getState(client);
		var rune = QuestHelperQuest.RUNE_MYSTERIES.getState(client);
		int runeProgress = rune == QuestState.IN_PROGRESS ? QuestHelperQuest.RUNE_MYSTERIES.getVar(client) : 0;
		var treasure = QuestHelperQuest.X_MARKS_THE_SPOT.getState(client);
		int treasureProgress = treasure == QuestState.IN_PROGRESS ? QuestHelperQuest.X_MARKS_THE_SPOT.getVar(client) : 0;
		var chains = LumbridgeTrip.withTreasure(LumbridgeTrip.chains(cook, sheep, rune, runeProgress, false, false, none),
			treasure, treasureProgress, none);
		runecraft = RunecraftRoute.observe(client);
		chains = runecraft.extend(chains, rune, none);
		kourend = KourendRoute.observe(client, items);
		chains = kourend.extend(chains, treasure, at, null, none);
		houses = new HouseRoute(client, kourend.state, items);
		kingdom = new KingdomRoute(client, houses);
		gnome = new GnomeRoute(client, items, at, false);
		regional = new RegionalRoute(client, items, at);
		var m = TripController.class.getDeclaredMethod("extendRegional", List.class, HouseRoute.class, KingdomRoute.class,
			GnomeRoute.class, RegionalRoute.class, Set.class);
		m.setAccessible(true);
		return (HouseRoute.Plan) m.invoke(null, chains, houses, kingdom, gnome, regional, none);
	}
}
