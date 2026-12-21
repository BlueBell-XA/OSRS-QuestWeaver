package com.questweaver.planner;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Folder contents, altar access and the active encounter are observable independently of the main quest stage. */
final class WhatLiesProgress
{
	static final WorldPoint STATUE = new WorldPoint(3293, 3463, 0);
	static final WorldPoint TOWER = new WorldPoint(3104, 3162, 0);
	static final WorldPoint ALTAR = new WorldPoint(2271, 4842, 0);
	static final List<Integer> FOLDERS = List.of(ItemID.SUROK_RAT_FULLFOLDER, ItemID.SUROK_RAT_HALFFOLDER, ItemID.SUROK_RAT_EMPTYFOLDER);
	static final List<Integer> TUNNEL_FOCUS = ItemCollections.CHAOS_ALTAR.getItems().stream()
		.filter(id -> id != ItemID.CATALYTIC_TALISMAN).collect(java.util.stream.Collectors.toUnmodifiableList());

	final boolean inMaze;
	final boolean atAltar;
	final boolean inRift;
	final boolean inFight;
	final boolean tunnelOpen;
	final boolean fullFolder;
	final int unfiled;
	final int papersNeeded;
	final boolean lostFolder;
	final boolean lostRing;
	final boolean lostWand;
	final boolean hasInfusedWand;
	final boolean needsReplacementInfusion;
	final Stop access;

	WhatLiesProgress(Client client, WorldPoint point, TripSupplies.Snapshot items, IntPredicate owns,
		boolean temple, boolean abyss)
	{
		inMaze = LunarProgress.in(point, 2240, 4800, 2303, 4863);
		atAltar = point != null && point.getPlane() == 0 && LunarProgress.in(point, 2265, 4835, 2278, 4848);
		inRift = LunarProgress.in(point, 2368, 5632, 2431, 5695);
		inFight = client.getVarbitValue(VarbitID.MINIMAP_STATE) == 2;
		tunnelOpen = client.getVarbitValue(VarbitID.SUROK_TUNNELCHECK) != 0;
		boolean hasTunnelFocus = TUNNEL_FOCUS.stream().anyMatch(owns::test);
		if (hasTunnelFocus && (tunnelOpen || client.getRealSkillLevel(Skill.MINING) >= 42)) access = WLB_TUNNEL;
		else if (temple) access = WLB_RIFT;
		else if (abyss && ItemCollections.CHAOS_ALTAR.getItems().stream().noneMatch(owns::test)) access = WLB_ABYSS;
		else access = WLB_RUINS;
		boolean folder = FOLDERS.stream().anyMatch(owns::test);
		int filed = folder ? Math.min(5, client.getVarbitValue(VarbitID.SUROK_FOLDERCHECK)) : 0;
		fullFolder = owns.test(ItemID.SUROK_RAT_FULLFOLDER) || filed == 5;
		unfiled = items == null ? 0 : Math.min(5 - filed, items.carried(ItemID.SUROK_PAPER) + items.banked(ItemID.SUROK_PAPER));
		papersNeeded = fullFolder ? 0 : 5 - filed - unfiled;
		boolean searchable = items != null && (items.bank.isPresent() || !items.bankAccess);
		lostFolder = searchable && !folder;
		lostRing = searchable && !owns.test(ItemID.SUROK_RING);
		hasInfusedWand = owns.test(ItemID.SUROK_GLOWINGWAND);
		lostWand = searchable && !owns.test(ItemID.SUROK_METALWAND) && !hasInfusedWand;
		needsReplacementInfusion = !hasInfusedWand && (searchable || owns.test(ItemID.SUROK_METALWAND));
	}

}
