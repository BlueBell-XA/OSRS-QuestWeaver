package com.questweaver.planner;

import com.google.gson.*;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.*;
import net.runelite.api.coords.WorldPoint;

/** Transport between or within regions, with the stop that opens each one. */
class Links
{
	static final JsonArray OUT = new JsonArray();
	static Map<String, Integer> regions;

	static JsonArray at(WorldPoint q)
	{
		var a = new JsonArray();
		var ground = Export.surface(q);
		String r = Export.region(ground);
		if (r == null) throw new IllegalStateException("no region " + q);
		// The planner measures to the ground position.
		a.add(ground.getX()); a.add(ground.getY());
		a.add(regions.computeIfAbsent(r, k -> regions.size()));
		return a;
	}

	static void net(String name, int cost, Stop need, WorldPoint... at)
	{
		var o = new JsonObject(); o.addProperty("name", name); o.addProperty("cost", cost);
		if (need != null) o.addProperty("need", need.name());
		var a = new JsonArray(); for (var q : at) a.add(at(q)); o.add("at", a); OUT.add(o);
	}

	static void raw(String name, int cost, Stop need, Object... xyr)
	{
		var o = new JsonObject(); o.addProperty("name", name); o.addProperty("cost", cost);
		if (need != null) o.addProperty("need", need.name());
		var a = new JsonArray();
		for (int i = 0; i < xyr.length; i += 3) { var b = new JsonArray(); b.add((Integer) xyr[i]); b.add((Integer) xyr[i + 1]); b.add(regions.computeIfAbsent((String) xyr[i + 2], k -> regions.size())); a.add(b); }
		o.add("at", a); OUT.add(o);
	}

	static JsonArray build(Map<String, Integer> known)
	{
		regions = known;
		int[][] rings = {{3108, 3149}, {2996, 3114}, {3251, 3095}, {3423, 3016}, {2740, 3351}, {2780, 3613}, {2319, 3619}, {2503, 3636},
			{2744, 3719}, {2705, 3576}, {3469, 3431}, {3597, 3495}, {3447, 3470}, {2801, 3003}, {2412, 4434}};
		net("Fairy ring", 16, Stop.FT2_PERMISSION, Arrays.stream(rings).map(r -> Export.p(r[0], r[1])).toArray(WorldPoint[]::new));
		net("Fairy ring to Kourend", 16, Stop.KOUREND_FINISH, Export.p(2412, 4434), Export.p(1455, 3658), Export.p(1295, 3493));
		net("Lumbridge Swamp shed", 12, Stop.LC_FINISH, Export.p(3202, 3169), Export.p(2452, 4473));
		net("Spirit tree", 14, Stop.TREE_REWARD, Export.p(3183, 3509), Export.p(2554, 3260), Export.p(2540, 3170), Export.p(2462, 3443));
		net("Gnome glider", 30, Stop.GRAND_STONE, Export.p(2465, 3501), Export.p(2972, 2965));
		net("Karamja ferry", 30, null, Export.p(3027, 3222), Export.p(2954, 3147));
		net("Brimhaven ferry", 30, null, Export.p(2683, 3275), Export.p(2772, 3228));
		net("Kourend ferry", 30, null, LumbridgeTrip.PORT_SARIM_DOCK, LumbridgeTrip.PISCARILIUS_DOCK, Export.p(1504, 3399));
		net("Kourend minecart", 60, Stop.TOWER_REPORT, Export.p(1670, 3833), Export.p(1699, 3660), Export.p(1518, 3733), Export.p(1255, 3548), Export.p(1647, 3930), Export.p(1761, 3710), Export.p(1590, 3620));
		net("Quetzal from Varrock", 45, Stop.SUN_FINISH, Export.p(3281, 3413), Export.p(1699, 3141));
		net("Quetzal", 16, Stop.PROM_FINISH, Export.p(1697, 3140), Export.p(1437, 3171), Export.p(1584, 3055), Export.p(1411, 3361), Export.p(1510, 3222), Export.p(1389, 2901), Export.p(1226, 3091));
		net("Aldarin boat", 26, null, Export.p(1514, 2970), Export.p(1455, 2968));
		net("Entrana monks", 38, null, Export.p(3047, 3236), Export.p(2834, 3335));
		net("Digsite barge", 20, Stop.BV_FINISH, FossilIslandTravel.DIGSITE, FossilIslandTravel.CAMP);
		net("Lokar's rowboat", 24, Stop.LD_BOARD, LunarTravel.RELLEKKA, LunarTravel.COVE);
		net("Lady Zay", 30, Stop.LD_SAIL, LunarTravel.CAPTAIN, LunarTravel.DOCK);
		net("Miscellania longboat", 18, null, Export.p(2629, 3693), Export.p(2578, 3845));
		net("Jatizso ferry", 18, null, Export.p(2644, 3709), Export.p(2420, 3781));
		net("Neitiznot ferry", 18, null, Export.p(2644, 3710), Export.p(2311, 3781));
		net("Island of Stone boat", 22, null, Stop.FX_SAIL.destination, Export.p(2468, 3992));
		net("Weissmere boat", 45, null, Stop.GY_WARBAND.destination, Stop.GY_SAIL.destination);
		net("Weiss boat", 40, null, (WorldPoint) Export.get(WeissProgress.class, null, "DOCK"), (WorldPoint) Export.get(WeissProgress.class, null, "LANDING"));
		raw("Iceberg boat", 40, null, ((WorldPoint) Export.get(ColdWarProgress.class, null, "COAST")).getX(), ((WorldPoint) Export.get(ColdWarProgress.class, null, "COAST")).getY(), "mainland",
			((WorldPoint) Export.get(ColdWarProgress.class, null, "LANDING")).getX(), ((WorldPoint) Export.get(ColdWarProgress.class, null, "LANDING")).getY(), "iceberg");
		net("Corsair Cove ship", 60, Stop.CORS_FINISH, Export.p(2910, 3226), Export.p(2578, 2839));
		net("Lumdo's boat", 120, null, MonkeyMadnessTwoProgress.DAERO, MonkeyMadnessTwoProgress.LUMDO);
		net("Paterdomus passage", 42, Stop.PIP_BLESS, MorytaniaRoute.TEMPLE_WEST, MorytaniaRoute.TEMPLE_EAST);
		net("Dragontooth boat", 30, null, Stop.AHOY_ISLAND.destination, Export.p(3791, 3559));
		net("Meiyerditch boat", 16, null, Export.p(3523, 3170), Export.p(3590, 3166));
		net("Icyene Graveyard boat", 16, null, Stop.SIN_GRAVE_BOAT.destination, Export.p(3681, 3180));
		net("Shantay Pass", 10, null, Export.p(3304, 3116), Export.p(3304, 3115));
		net("Arandar pass", 130, Stop.REG_FINISH, Export.p(2396, 3306), Export.p(2288, 3271));
		raw("Underground Pass", 170, null, Stop.UP_ENTER.destination.getX(), Stop.UP_ENTER.destination.getY(), "mainland", 2335, 3171, "tirannwn");
		raw("Prifddinas gate", 30, null, 2288, 3271, "tirannwn", 3264, 6066, "prifddinas");
		raw("Keldagrim minecart", 20, Stop.GIANT_START, 3140, 3504, "mainland", 2919, 10169, "keldagrim");
		raw("River Kelda boat", 65, null, 2732, 3713, "mainland", 2826, 10217, "keldagrim");
		raw("Keldagrim cave", 40, null, 2732, 3713, "mainland", 2842, 10129, "keldagrim-caves");
		raw("Dwarven ferry", 16, null, 2829, 10129, "keldagrim-caves", 2854, 10142, "keldagrim-mine");
		raw("Dorgesh-Kaan railway", 50, Stop.SLICE_FINISH, 2919, 10169, "keldagrim", 2695, 5277, "dorgesh-kaan");
		raw("Dorgeshuun tunnels", 65, null, 3209, 3216, "mainland", 2721, 5360, "dorgesh-kaan");
		net("White Wolf tunnel", 40, Stop.FISHCON_FINISH, Export.p(2821, 3486), Export.p(2877, 3481));
		// Quest boats with no public service. The cost stands in for the crossing.
		raw("Quest boat to Mos Le'Harmless", 50, null, 3710, 3496, "morytania", 3684, 2953, "mos-le-harmless");
		raw("Boat to Harmony Island", 30, null, 3680, 2963, "mos-le-harmless", 3794, 2836, "harmony-island");
		raw("Boat to Braindeath Island", 40, null, 3679, 3535, "morytania", 2163, 5112, "braindeath-island");
		raw("Boat to Crandor", 60, null, 3047, 3204, "mainland", 2853, 3238, "crandor");
		raw("Boat to Ungael", 45, null, 2640, 3696, "mainland", 2277, 4034, "ungael");
		raw("Boat to Lithkren", 45, null, 3659, 3849, "fossil-island", 3582, 3973, "lithkren");
		raw("Boat to The Great Conch", 120, null, 3027, 3222, "mainland", ConchProgress.CONCH.getX(), ConchProgress.CONCH.getY(), "great-conch");
		raw("Necropolis crossing", 20, null, 3300, 2790, "desert", 3341, 2730, "necropolis");
		return OUT;
	}
}
