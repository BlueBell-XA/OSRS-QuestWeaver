package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Live story, inventory and location evidence shared by both Witchaven quests. */
final class WitchavenProgress
{
	static final WorldPoint DOCK = new WorldPoint(2717, 3303, 0);
	private static final WorldPoint PLATFORM_DOCK = new WorldPoint(2781, 3274, 0);
	private static final WorldPoint PLATFORM_LADDER = new WorldPoint(2784, 3286, 0);
	static final WorldPoint RUINS = new WorldPoint(2696, 3283, 0);
	static final WorldPoint ABYSS_MAGE = new WorldPoint(3106, 3556, 0);
	static final List<Integer> COMMORBS = List.of(ItemID.SLUG2_CRYSTAL_BALL, ItemID.WANTED_CRYSTAL_BALL);
	static final List<Integer> FRAGMENTS = List.of(ItemID.SLUG2_PAGE4A, ItemID.SLUG2_PAGE4B, ItemID.SLUG2_PAGE4C);
	static final int ESSENCE_ALLOWANCE = 3;

	enum Altar
	{
		AIR(SM_AIR, ItemID.SLUG2_RUNE_AIR_BLANK, ItemID.SLUG2_RUNE_AIR, ItemID.SLUG2_PAGE1, ItemID.AIR_TALISMAN,
			VarbitID.SLUG2_USED_AIR_RUNE, ItemCollections.AIR_ALTAR, 2816, 2985, 3292),
		MIND(SM_MIND, ItemID.SLUG2_RUNE_MIND_BLANK, ItemID.SLUG2_RUNE_MIND, ItemID.SLUG2_PAGE3, ItemID.MIND_TALISMAN,
			VarbitID.SLUG2_USED_MIND_RUNE, ItemCollections.MIND_ALTAR, 2752, 2982, 3514),
		WATER(SM_WATER, ItemID.SLUG2_RUNE_WATER_BLANK, ItemID.SLUG2_RUNE_WATER, ItemID.SLUG2_PAGE2, ItemID.WATER_TALISMAN,
			VarbitID.SLUG2_USED_WATER_RUNE, ItemCollections.WATER_ALTAR, 2688, 3185, 3165),
		FIRE(SM_FIRE, ItemID.SLUG2_RUNE_FIRE_BLANK, ItemID.SLUG2_RUNE_FIRE, ItemID.SLUG2_PAGE2, ItemID.FIRE_TALISMAN,
			VarbitID.SLUG2_USED_FIRE_RUNE, ItemCollections.FIRE_ALTAR, 2560, 3313, 3255),
		EARTH(SM_EARTH, ItemID.SLUG2_RUNE_EARTH_BLANK, ItemID.SLUG2_RUNE_EARTH, ItemID.SLUG2_PAGE1, ItemID.EARTH_TALISMAN,
			VarbitID.SLUG2_USED_EARTH_RUNE, ItemCollections.EARTH_ALTAR, 2624, 3306, 3474);

		final Stop charge;
		final int blank, charged, page, talisman, appliedFlag, west;
		final List<Integer> access;
		final WorldPoint entrance;

		Altar(Stop charge, int blank, int charged, int page, int talisman, int appliedFlag, ItemCollections access,
			int west, int x, int y)
		{
			this.charge = charge;
			this.blank = blank;
			this.charged = charged;
			this.page = page;
			this.talisman = talisman;
			this.appliedFlag = appliedFlag;
			this.access = access.getItems();
			this.west = west;
			entrance = new WorldPoint(x, y, 0);
		}

		boolean inside(WorldPoint point) { return within(point, west, 4800, west + 63, 4863); }
	}

	final int seaStage, menaceStage;
	final WorldPoint player;
	final boolean abyssUnlocked;
	private final boolean holgart, hobb, maledict, wallOpen, torn, fixed;
	private final boolean[] applied = new boolean[Altar.values().length];
	private final IntUnaryOperator owned;

	WitchavenProgress(Client client, int seaStage, int menaceStage, WorldPoint player, IntUnaryOperator owned, boolean abyssUnlocked)
	{
		this.seaStage = seaStage;
		this.menaceStage = menaceStage;
		this.player = player;
		this.owned = owned;
		this.abyssUnlocked = abyssUnlocked;
		holgart = flag(client, VarbitID.SLUG2_NPC_TRACK1);
		hobb = flag(client, VarbitID.SLUG2_NPC_TRACK2);
		maledict = flag(client, VarbitID.SLUG2_NPC_TRACK3);
		wallOpen = flag(client, VarbitID.SLUG2_DOORBIT);
		torn = flag(client, VarbitID.SLUG2_TORNPAGES);
		fixed = flag(client, VarbitID.SLUG2_FIXED_PAGE);
		for (Altar altar : Altar.values()) applied[altar.ordinal()] = flag(client, altar.appliedFlag);
	}

	private static boolean flag(Client client, int id) { return client.getVarbitValue(id) > 0; }
	boolean owns(int id) { return owned.applyAsInt(id) > 0; }
	private boolean litTorchReady() { return owns(ItemID.TORCH_LIT); }
	boolean applied(Altar altar) { return applied[altar.ordinal()]; }

	List<Stop> sea()
	{
		var out = new ArrayList<Stop>();
		if (seaStage == 0) out.add(SEA_START);
		if (seaStage <= 1) out.add(SEA_HOLGART);
		if (seaStage <= 2) out.add(SEA_PASTE);
		if (seaStage <= 3)
		{
			if (!platform(player)) out.add(SEA_SAIL);
			if (!upperPlatform()) out.add(SEA_LADDER);
			out.add(SEA_KENNITH);
		}
		if (seaStage <= 4) out.add(SEA_KENT_SAIL);
		if (seaStage <= 5) out.add(SEA_KENT);
		if (seaStage >= 6 && seaStage < 11 && !platform(player) && !island(player)) out.add(SEA_SAIL);
		if (seaStage <= 6)
		{
			if (island(player) || seaStage < 6) out.add(SEA_KENT_RETURN);
			if (!litTorchReady())
			{
				if (!owns(ItemID.TORCH_UNLIT)) out.add(SEA_BAILEY);
				if (!owns(ItemID.DRY_STICKS))
				{
					if (!owns(ItemID.BROKEN_GLASS)) out.add(SEA_GLASS);
					if (!owns(ItemID.DAMP_STICKS)) out.add(SEA_STICKS);
					out.add(SEA_DRY);
				}
				out.add(SEA_LIGHT);
			}
			if (!upperPlatform() || !litTorchReady()) out.add(SEA_RESCUE_LADDER);
		}
		if (seaStage <= 7) out.add(SEA_RESCUE);
		if (seaStage <= 8) out.add(SEA_WALL);
		if (seaStage <= 9) out.add(SEA_TELL);
		if (seaStage <= 10) out.add(SEA_CRANE);
		if (seaStage < 11 || platform(player)) out.add(SEA_RETURN);
		out.add(SEA_FINISH);
		return out;
	}

	boolean needsFiremaking(Stop stop)
	{
		// Keep a player who went ashore for training on the mainland until the torch can be lit.
		return stop == SEA_LIGHT || stop == SEA_SAIL && seaStage == 6 && !litTorchReady();
	}

	TravelLeg leaveFishingPlatform()
	{
		if (!platform(player) || seaStage < 3 || seaStage > 11) return null;
		if (upperPlatform())
		{
			return new TravelLeg(new WorldPoint(2784, 3286, 1), PLATFORM_LADDER, "Upper Fishing Platform",
				"Climb down the ladder in the north-east corner.", "Climb down to Holgart’s boat.", 6);
		}
		return new TravelLeg(PLATFORM_DOCK, DOCK, "Fishing Platform",
			"Ask Holgart to row you to Witchaven.", "Return to Witchaven with Holgart.", 35);
	}

	static TravelLeg boardFishingPlatform()
	{
		return new TravelLeg(DOCK, PLATFORM_DOCK, "Witchaven landing",
			"Ask Holgart to take you to the Fishing Platform.", "Take Holgart’s boat to the Fishing Platform.", 35);
	}

	List<Stop> menacePrefix()
	{
		if (menaceStage >= 12) return List.of();
		var out = new ArrayList<Stop>();
		if (menaceStage == 0) out.add(SM_START);
		if (menaceStage == 1 || menaceStage == 0) out.add(SM_NIALL);
		if (menaceStage <= 2)
		{
			if (!maledict) out.add(SM_MALEDICT);
			if (!hobb) out.add(SM_HOBB);
			if (!holgart) out.add(SM_HOLGART);
			out.add(SM_REPORT);
		}
		if (menaceStage <= 3 || menaceStage == 4 && !owns(ItemID.SLUG2_TRANSCRIPT))
		{
			if (!inRuins(player)) out.add(SM_RUINS);
			if (!shrine(player) && !wallOpen) out.add(SM_WALL);
			out.add(SM_SCAN);
		}
		if (menaceStage <= 4)
		{
			if (!owns(ItemID.SLUG2_SEASLUG_YOUNG)) out.add(SM_SLUG);
			out.add(SM_JORRAL);
		}
		if (menaceStage <= 6) out.add(SM_TRANSLATION);
		if (menaceStage <= 8) out.add(SM_BOOK);
		if (menaceStage <= 9)
		{
			if (!owns(ItemID.SLUG2_PAGE1)) out.add(SM_PAGE_ONE);
			if (!owns(ItemID.SLUG2_PAGE2)) out.add(SM_PAGE_TWO);
			if (!torn) out.add(SM_FRAGMENTS);
			out.add(SM_PASTE);
		}
		if (!fixed)
		{
			if (!owns(ItemID.SLUG2_SLUG_PASTE))
			{
				boolean recoverSlug = menaceStage > 4 && !owns(ItemID.SLUG2_SEASLUG_YOUNG);
				if (recoverSlug) out.add(SM_SLUG);
				if (!platform(player) || menaceStage < 10 || recoverSlug) out.add(SM_SAIL);
				out.add(SM_GLUE);
			}
			out.add(SM_REPAIR);
		}
		if (platform(player) || out.contains(SM_SAIL)) out.add(SM_RETURN);
		return out;
	}

	int missingBlanks()
	{
		int missing = 0;
		for (Altar altar : Altar.values())
			if (needsBlank(altar)) missing++;
		return missing;
	}

	boolean needsBlank(Altar altar) { return !applied(altar) && !owns(altar.charged) && !owns(altar.blank); }

	List<Stop> altars()
	{
		var out = new ArrayList<Stop>();
		if (menaceStage < 12)
			for (Altar altar : Altar.values())
				if (!applied(altar) && !owns(altar.charged)) out.add(altar.charge);
		return out;
	}

	List<Stop> menaceSuffix()
	{
		if (menaceStage >= 12) return List.of(SM_FINISH);
		return List.of(Altar.values()).stream().allMatch(this::applied)
			? List.of(SM_BOSS, SM_FINISH) : List.of(SM_SEAL, SM_BOSS, SM_FINISH);
	}

	static Altar altar(Stop stop)
	{
		for (Altar altar : Altar.values()) if (altar.charge == stop) return altar;
		return null;
	}

	boolean useAbyss(Altar altar)
	{
		return abyss(player) || abyssUnlocked && altar.access.stream().noneMatch(this::owns);
	}

	boolean upperPlatform() { return platform(player) && player.getPlane() == 1; }
	static boolean platform(WorldPoint point) { return within(point, 2760, 3271, 2795, 3293); }
	static boolean island(WorldPoint point) { return within(point, 2787, 3312, 2802, 3327); }
	static boolean shrine(WorldPoint point) { return within(point, 2304, 5059, 2377, 5124); }
	static boolean inRuins(WorldPoint point) { return shrine(point) || within(point, 2691, 9665, 2749, 9720); }
	static boolean abyss(WorldPoint point) { return within(point, 3008, 4800, 3071, 4863); }
	static boolean covers(Stop stop)
	{
		switch (stop.quest)
		{
			case SEA_SLUG: case THE_SLUG_MENACE: return true;
			default: return false;
		}
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (platform(point) || island(point)) return DOCK;
		if (inRuins(point)) return RUINS;
		if (abyss(point)) return ABYSS_MAGE;
		for (Altar altar : Altar.values()) if (altar.inside(point)) return altar.entrance;
		return point;
	}

	boolean insideFor(Stop stop)
	{
		if (stop.quest == com.questhelper.questinfo.QuestHelperQuest.SEA_SLUG) return platform(player) || island(player);
		Altar altar = altar(stop);
		return (stop == SM_GLUE || stop == SM_REPAIR || stop == SM_SHAPE || stop == SM_RETURN || stop == SM_SLUG) && platform(player)
			|| altar != null && (abyss(player) || altar.inside(player))
			|| (stop == SM_WALL || stop == SM_SCAN || stop == SM_SLUG || stop == SM_SEAL || stop == SM_BOSS) && inRuins(player);
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
