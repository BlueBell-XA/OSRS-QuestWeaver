package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.collections.NpcCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Keeps the rat counters, poison applications and quest item recovery separate from the major dialogue phases. */
final class RatcatchersProgress
{
	static final WorldPoint SEWER = new WorldPoint(3237, 3458, 0);
	static final WorldPoint SEWER_LADDER = new WorldPoint(3237, 9858, 0);
	static final WorldPoint SARIM = new WorldPoint(3018, 3232, 0);
	static final WorldPoint PIT_LADDER = new WorldPoint(2962, 9651, 0);
	static final WorldPoint RAT_POISON = new WorldPoint(2564, 9662, 0);
	static final WorldPoint MANSION_ARRIVAL = new WorldPoint(2847, 5066, 0);
	private static final List<Integer> UPSTAIRS_RATS = List.of(VarbitID.VC_RATON_OFF1, VarbitID.VC_RATON_OFF2, VarbitID.VC_RATON_OFF3);
	private static final List<Integer> DOWNSTAIRS_RATS = List.of(VarbitID.VC_RATON_OFF4, VarbitID.VC_RATON_OFF5, VarbitID.VC_RATON_OFF6);
	private static final List<Integer> HOLES = List.of(VarbitID.RATCATCH_RATHOLE_1, VarbitID.RATCATCH_RATHOLE_2,
		VarbitID.RATCATCH_RATHOLE_3, VarbitID.RATCATCH_RATHOLE_4);
	final int stage, sewerRats, upstairs, downstairs, holes, poisonedCheese;
	final boolean huntingFollower, anyCatFollower, huntingCat, anyCat, amulet, poison, poisonIngredients;
	final boolean smouldering, weeds, heardCat, catAntipoison, directions, charm, music;
	private final boolean canReplaceCat, canReplaceAmulet;
	private final WorldPoint player;

	RatcatchersProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned, boolean gertrude, boolean littleHelper)
	{
		this.stage = stage;
		this.player = player;
		canReplaceCat = gertrude;
		canReplaceAmulet = littleHelper;
		var follower = client.getFollower();
		huntingFollower = follower != null && NpcCollections.getHuntingCats().contains(follower.getId());
		anyCatFollower = follower != null && NpcCollections.getCats().contains(follower.getId());
		huntingCat = huntingFollower || ItemCollections.HUNTING_CATS.getItems().stream().anyMatch(id -> owned.applyAsInt(id) > 0);
		anyCat = anyCatFollower || ItemCollections.CATS.getItems().stream().anyMatch(id -> owned.applyAsInt(id) > 0);
		amulet = CatQuestProgress.CAT_AMULETS.stream().anyMatch(id -> owned.applyAsInt(id) > 0);
		sewerRats = Math.max(0, 8 - client.getVarbitValue(VarbitID.RATCATCH_OMETER));
		upstairs = outstanding(client, UPSTAIRS_RATS);
		downstairs = outstanding(client, DOWNSTAIRS_RATS);
		holes = stage >= 55 ? 0 : outstanding(client, HOLES);
		poisonedCheese = owned.applyAsInt(ItemID.RATCATCHERS_POISONEDCHEESE);
		poison = owned.applyAsInt(ItemID.RAT_POISON) > 0;
		poisonIngredients = owned.applyAsInt(ItemID.KWUARM) > 0 && owned.applyAsInt(ItemID.VIAL_EMPTY) > 0
			&& owned.applyAsInt(ItemID.RED_SPIDERS_EGGS) > 0;
		catAntipoison = owned.applyAsInt(ItemID.RATCATCHERS_CAT_ANTIPOISON) > 0;
		directions = owned.applyAsInt(ItemID.RATCATCHERS_PARTY_DIRECTIONS) > 0;
		smouldering = owned.applyAsInt(ItemID.RATCATCHERS_SMOKEY_WEEDPOT) > 0;
		weeds = owned.applyAsInt(ItemID.RATCATCHERS_WEEDPOT) > 0;
		heardCat = client.getVarbitValue(VarbitID.RATCATCH_CATKNOWSDRILL) > 0;
		charm = owned.applyAsInt(ItemID.SNAKE_FLUTE) > 0;
		music = owned.applyAsInt(ItemID.RATCATCHERS_MUSIC) > 0;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		boolean needsCatEarly = canReplaceCat && (stage <= 35 && !huntingCat || stage > 35 && stage <= 80 && !anyCat);
		if (needsCatEarly) stops.add(RAT_CAT);
		if (stage <= 95 && !amulet && canReplaceAmulet) stops.add(RAT_AMULET);
		if (stage == 0) stops.add(RAT_START);
		if (stage <= 15)
		{
			if (!sewer(player)) stops.add(RAT_SEWER);
			if (stage <= 5) stops.add(RAT_PHING);
			if (stage <= 10 && sewerRats > 0) stops.add(RAT_SEWER_CATCH);
			stops.add(RAT_PHING_REPORT);
		}
		if (stage <= 20 || stage <= 30 && !mansion(player) && !directions) stops.add(RAT_JIMMY);
		if (stage <= 30)
		{
			if (!mansion(player)) stops.add(RAT_DIRECTIONS);
			if (!mansionInside(player) && (upstairs > 0 || downstairs > 0)) stops.add(RAT_TRELLIS);
			if (upstairs > 0) stops.add(RAT_UPSTAIRS);
			if (downstairs > 0) stops.add(RAT_DOWNSTAIRS);
		}
		if (stage <= 35) stops.add(RAT_JIMMY_REPORT);
		if (holes > poisonedCheese && !poison && !poisonIngredients) stops.add(RAT_POISON_CELLAR);
		if (stage <= 45 || stage == 50 && holes > poisonedCheese && !poison && poisonIngredients) stops.add(RAT_JACK);
		if (stage <= 50 && holes > 0)
		{
			if (holes > poisonedCheese) stops.add(RAT_MIX_CHEESE);
			stops.add(RAT_BAIT);
		}
		if (stage <= 57) stops.add(RAT_JACK_POISON);
		if (stage <= 65 || stage == 70 && !catAntipoison) stops.add(RAT_APOTHECARY);
		if (stage <= 75) stops.add(RAT_CURE);
		if (stage <= 80) stops.add(RAT_KING);
		if (stage <= 85) stops.add(RAT_JACK_KING);
		if (stage <= 95 && canReplaceCat && !needsCatEarly && !huntingCat && (stage >= 80 || anyCat)) stops.add(RAT_CAT);
		if (stage <= 90) stops.add(RAT_JOE);
		if (stage <= 95)
		{
			if (!smouldering)
			{
				if (!weeds) stops.add(RAT_WEEDS);
				stops.add(RAT_LIGHT);
			}
			stops.add(RAT_SMOKE);
		}
		if (stage <= 100) stops.add(RAT_JOE_REPORT);
		if (stage <= 105) stops.add(RAT_FELKRASH);
		if (stage <= 110) stops.add(RAT_FACE);
		if (stage <= 115 || stage == 120 && (!charm || !music)) stops.add(RAT_CHARMER);
		if (stage <= 120) stops.add(RAT_PLAY);
		stops.add(RAT_FINISH);
		return stops;
	}

	private static int outstanding(Client client, List<Integer> ids)
	{
		return (int) ids.stream().filter(id -> client.getVarbitValue(id) == 0).count();
	}

	static boolean sewer(WorldPoint p) { return in(p, 3151, 9855, 3290, 9919); }
	static boolean mansion(WorldPoint p) { return in(p, 2821, 5061, 2874, 5120); }
	static boolean mansionInside(WorldPoint p)
	{
		return mansion(p) && (p.getPlane() > 0 || in(p, 2831, 5085, 2864, 5101));
	}
	static boolean warehouse(WorldPoint p) { return in(p, 3263, 3375, 3274, 3386) && p.getPlane() > 0; }
	static boolean pits(WorldPoint p) { return in(p, 2945, 9622, 3005, 9680); }

	private static boolean in(WorldPoint p, int west, int south, int east, int north)
	{
		return p != null && p.getX() >= west && p.getX() <= east && p.getY() >= south && p.getY() <= north;
	}
}
