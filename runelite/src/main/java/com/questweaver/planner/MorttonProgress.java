package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarPlayerID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Tracks temporary and permanent cures separately from the communal temple state. */
final class MorttonProgress
{
	static final WorldPoint TEMPLE = new WorldPoint(3506, 3316, 0);
	static final int OIL_SANCTITY = 10;
	static final List<Integer> SERUM_207 = List.of(ItemID.MORT_SERUM1, ItemID.MORT_SERUM2, ItemID.MORT_SERUM3, ItemID.MORT_SERUM4);
	static final List<Integer> SERUM_208 = List.of(ItemID.MORT_SERUM_PERM1, ItemID.MORT_SERUM_PERM2, ItemID.MORT_SERUM_PERM3,
		ItemID.MORT_SERUM_PERM4);
	static final List<Integer> OLIVE_OIL = List.of(ItemID.OLIVEOIL1, ItemID.OLIVEOIL2, ItemID.OLIVEOIL3, ItemID.OLIVEOIL4);
	static final List<Integer> SACRED_OIL = List.of(ItemID.SACRED_OIL1, ItemID.SACRED_OIL2, ItemID.SACRED_OIL3, ItemID.SACRED_OIL4);
	static final int[] PYRE_LEVELS = {5, 20, 35, 50, 55, 65, 80, 95};
	static final List<Integer> PYRE_LOGS = List.of(ItemID.LOGS_PYRE, ItemID.OAK_LOGS_PYRE, ItemID.WILLOW_LOGS_PYRE,
		ItemID.MAPLE_LOGS_PYRE, ItemID.MAHOGANY_LOGS_PYRE, ItemID.YEW_LOGS_PYRE, ItemID.MAGIC_LOGS_PYRE, ItemID.REDWOOD_LOGS_PYRE);

	enum Flame { LIT, UNLIT, UNOBSERVED }

	final int stage, repair, sanctity, serumDoses, permanentDoses, firemaking, oilDoses, sacredDoses;
	final boolean razmireReady, ulsquireReady, ulsquireCured;
	final Flame flame;
	private final IntUnaryOperator owned;

	MorttonProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned, int firemaking)
	{
		this.owned = owned;
		this.stage = stage;
		this.firemaking = firemaking;
		int cures = client.getVarpValue(VarPlayerID.MORTTONMULTI);
		razmireReady = (cures & ((1 << 3) | (1 << 6))) != 0;
		ulsquireCured = (cures & 1 << 5) != 0;
		ulsquireReady = ulsquireCured || (cures & 1 << 1) != 0;
		repair = client.getVarpValue(VarPlayerID.TEMPLE_REPAIRED_P);
		sanctity = client.getVarpValue(VarPlayerID.TEMPLE_SANCTITY_P);
		serumDoses = doses(SERUM_207, owned);
		permanentDoses = doses(SERUM_208, owned);
		oilDoses = doses(OLIVE_OIL, owned);
		sacredDoses = doses(SACRED_OIL, owned);
		flame = observeFlame(client, player);
	}

	static int doses(List<Integer> types, IntUnaryOperator quantity)
	{
		int out = 0;
		for (int i = 0; i < types.size(); i++) out += (i + 1) * quantity.applyAsInt(types.get(i));
		return out;
	}

	boolean hasDiary() { return owned.applyAsInt(ItemID.SERUM_BOOK) > 0; }

	List<Integer> eligiblePyreLogs()
	{
		var available = new ArrayList<Integer>();
		for (int i = 0; i < PYRE_LEVELS.length; i++)
			if (firemaking >= PYRE_LEVELS[i]) available.add(PYRE_LOGS.get(i));
		// A temporary drain must not erase the normal level-five route from the forecast.
		return available.isEmpty() ? List.of(ItemID.LOGS_PYRE) : available;
	}

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage == 0)
		{
			if (!hasDiary()) out.add(MOR_DIARY);
			out.add(MOR_READ);
		}
		if (stage <= 5 || neededDoses() > serumDoses + permanentDoses) out.add(MOR_BREW);
		if (stage <= 10)
		{
			if (!razmireReady) out.add(MOR_RAZ_CURE);
			out.add(MOR_RAZ_START);
		}
		if (stage <= 35) out.add(MOR_SHADES);
		if (stage <= 40)
		{
			if (stage < 40 || !razmireReady) out.add(MOR_RAZ_RECURE);
			out.add(MOR_RAZ_REPORT);
		}
		if (stage <= 47)
		{
			if (!ulsquireReady) out.add(MOR_ULS_CURE);
			if (stage <= 45) out.add(MOR_ULS_REMAINS);
			out.add(MOR_ULS_TEMPLE);
		}
		boolean hasPyre = eligiblePyreLogs().stream().anyMatch(id -> owned.applyAsInt(id) > 0);
		boolean needsPyreLog = stage <= 65 || stage == 70 && !hasPyre;
		boolean needsOil = stage < 65 || needsPyreLog && sacredDoses < 2;
		if (needsOil)
		{
			if (oilDoses < 2)
			{
				if (stage > 40 && !razmireReady) out.add(MOR_RAZ_RECURE);
				out.add(MOR_OIL_SUPPLY);
			}
			if (repair < 100) out.add(MOR_REPAIR);
			if (flame != Flame.LIT) out.add(MOR_LIGHT);
			if (sanctity < OIL_SANCTITY) out.add(MOR_SANCTITY);
			out.add(MOR_SACRED);
		}
		if (needsPyreLog) out.add(MOR_PYRE_LOG);
		if (stage <= 75) out.add(MOR_BURN);
		if (stage < 80 && !ulsquireCured || !ulsquireReady) out.add(MOR_FINISH_CURE);
		out.add(MOR_FINISH);
		return out;
	}

	int neededDoses()
	{
		int count = 0;
		if (stage <= 10 && !razmireReady) count++;
		if (stage < 40 || stage == 40 && !razmireReady) count++;
		if (stage <= 47 && !ulsquireReady) count++;
		if (stage < 80 && !ulsquireCured || stage >= 80 && !ulsquireReady) count++;
		// Buying supplies from Razmire may involve another temporary cure once the quest dialogue ends.
		if (stage < 65 && oilDoses < 2 && (stage < 40 || !razmireReady)) count++;
		return count;
	}

	static int shadesLeft(int stage) { return Math.max(0, Math.min(5, (40 - stage + 4) / 5)); }

	private static Flame observeFlame(Client client, WorldPoint player)
	{
		if (player == null || player.distanceTo(TEMPLE) > 22) return Flame.UNOBSERVED;
		var view = client.getTopLevelWorldView();
		if (view == null || view.getScene() == null) return Flame.UNOBSERVED;
		var point = LocalPoint.fromWorld(view, TEMPLE);
		if (point == null) return Flame.UNOBSERVED;
		var tile = view.getScene().getTiles()[TEMPLE.getPlane()][point.getSceneX()][point.getSceneY()];
		if (tile == null) return Flame.UNOBSERVED;
		for (var object : tile.getGameObjects())
		{
			if (object == null) continue;
			if (object.getId() == ObjectID.TEMPLEFIRE_ALTAR) return Flame.LIT;
			if (object.getId() == ObjectID.TEMPLEFIRE_ALTAR_NOFIRE) return Flame.UNLIT;
		}
		return Flame.UNOBSERVED;
	}
}
