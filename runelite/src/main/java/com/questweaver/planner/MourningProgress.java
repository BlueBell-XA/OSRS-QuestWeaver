package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.collections.KeyringCollection;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;

/** Quest substeps recorded outside the main quest varplayers. */
final class MourningProgress
{
	static final List<Integer> DISGUISE = List.of(ItemID.GASMASK, ItemID.MOURNING_MOURNER_TOP,
		ItemID.MOURNING_MOURNER_LEGS, ItemID.MOURNING_MOURNER_BOOTS, ItemID.MOURNING_MOURNER_GLOVES,
		ItemID.MOURNING_MOURNER_CLOAK);
	static final List<Integer> BELLOWS = List.of(ItemID.EMPTY_OGRE_BELLOWS, ItemID.FILLED_OGRE_BELLOW1,
		ItemID.FILLED_OGRE_BELLOW2, ItemID.FILLED_OGRE_BELLOW3);

	private static final List<Sheep> SHEEP = List.of(
		new Sheep("red", VarbitID.SHEEPHERDER_SHEEP_A, ItemID.SHEEPBONESA),
		new Sheep("green", VarbitID.SHEEPHERDER_SHEEP_B, ItemID.SHEEPBONESB),
		new Sheep("blue", VarbitID.SHEEPHERDER_SHEEP_C, ItemID.SHEEPBONESC),
		new Sheep("yellow", VarbitID.SHEEPHERDER_SHEEP_D, ItemID.SHEEPBONESD));
	private static final int[] POISON_FLAGS = {VarbitID.MOURNING_FOOD_POISON1, VarbitID.MOURNING_FOOD_POISON2,
		VarbitID.MOURNING_FOOD_POISON3};
	private static final int[] TEMPLE_CHESTS = {VarbitID.MOURNING_TEMPLE_PARTS_2, VarbitID.MOURNING_TEMPLE_PARTS_3,
		VarbitID.MOURNING_TEMPLE_PARTS_5, VarbitID.MOURNING_TEMPLE_PARTS_4, VarbitID.MOURNING_TEMPLE_PARTS_6};
	private static final List<Paint> PAINT = List.of(
		new Paint("green", ItemID.GREENDYE, ItemID.MOURNING_BLOATED_TOAD_GREEN, ItemID.MOURNING_OGRE_BELLOWS_GREEN,
			VarbitID.MOURNING_SHEEP_GREEN, 2),
		new Paint("red", ItemID.REDDYE, ItemID.MOURNING_BLOATED_TOAD_RED, ItemID.MOURNING_OGRE_BELLOWS_RED,
			VarbitID.MOURNING_SHEEP_RED, 1),
		new Paint("yellow", ItemID.YELLOWDYE, ItemID.MOURNING_BLOATED_TOAD_YELLOW, ItemID.MOURNING_OGRE_BELLOWS_YELLOW,
			VarbitID.MOURNING_SHEEP_YELLOW, 4),
		new Paint("blue", ItemID.BLUEDYE, ItemID.MOURNING_BLOATED_TOAD_BLUE, ItemID.MOURNING_OGRE_BELLOWS_BLUE,
			VarbitID.MOURNING_SHEEP_BLUE, 3));

	final List<String> sheepToHerd;
	final List<Sheep> sheepToIncinerate;
	final boolean sheepNeedsFeed;
	final boolean sheepFinished;
	final List<Paint> paintNeeded;
	final List<Paint> toadsNeeded;
	final boolean ammoKnown;
	final int gnome;
	final int elena;
	final int foodStores;
	final int templeChests;
	final boolean altarBarrier;
	final boolean ropeInTemple;
	final boolean deathAccess;
	final boolean excavationKeyOnRing;
	final boolean hasDisguiseLoot;

	MourningProgress(Client client, ConfigManager config, IntPredicate owns)
	{
		var loose = new ArrayList<String>();
		var toIncinerate = new ArrayList<Sheep>();
		boolean needsFeed = false;
		for (var sheep : SHEEP)
		{
			int state = client.getVarbitValue(sheep.flag);
			if (state == 0) loose.add(sheep.colour);
			if (state < 2) needsFeed = true;
			if (state < 6) toIncinerate.add(sheep);
		}
		sheepToHerd = List.copyOf(loose);
		sheepToIncinerate = List.copyOf(toIncinerate);
		sheepNeedsFeed = needsFeed;
		sheepFinished = sheepToIncinerate.isEmpty();
		var outstanding = new ArrayList<Paint>();
		var toads = new ArrayList<Paint>();
		int loaded = client.getVarbitValue(VarbitID.MOURNING_GUN_AMMO);
		for (var paint : PAINT)
		{
			if (client.getVarbitValue(paint.sheepFlag) != 0) continue;
			outstanding.add(paint);
			if (loaded != paint.loadedValue && !owns.test(paint.toad)) toads.add(paint);
		}
		paintNeeded = List.copyOf(outstanding);
		toadsNeeded = List.copyOf(toads);
		ammoKnown = client.getVarbitValue(VarbitID.MOURNING_DYE_CHAT) == 1;
		gnome = client.getVarbitValue(VarbitID.MOURNING_GNOME);
		elena = client.getVarbitValue(VarbitID.MOURNING_ELENA);
		foodStores = (int) java.util.Arrays.stream(POISON_FLAGS).filter(id -> client.getVarbitValue(id) == 1).count();
		int firstUnsolved = 0;
		while (firstUnsolved < TEMPLE_CHESTS.length && client.getVarbitValue(TEMPLE_CHESTS[firstUnsolved]) == 1)
			firstUnsolved++;
		templeChests = firstUnsolved;
		altarBarrier = client.getVarbitValue(VarbitID.MOURNING_LIGHT_DOOR_1_C_FIRST_TIME) == 1;
		ropeInTemple = client.getVarbitValue(VarbitID.MOURNING_TEMPLE_ROPE) == 1;
		deathAccess = ItemCollections.DEATH_ALTAR.getItems().stream().anyMatch(owns::test);
		excavationKeyOnRing = config != null && owns.test(ItemID.FAVOUR_KEY_RING)
			&& KeyringCollection.NEW_KEY.hasKeyOnKeyRing(config);
		hasDisguiseLoot = owns.test(ItemID.MOURNING_MOURNER_MESSAGE)
			&& owns.test(ItemID.GASMASK) && owns.test(ItemID.MOURNING_MOURNER_BOOTS)
			&& owns.test(ItemID.MOURNING_MOURNER_GLOVES) && owns.test(ItemID.MOURNING_MOURNER_CLOAK)
			&& (owns.test(ItemID.MOURNING_MOURNER_TOP) || owns.test(ItemID.MOURNING_BLOODY_MOURNER_TOP))
			&& (owns.test(ItemID.MOURNING_MOURNER_LEGS) || owns.test(ItemID.MOURNING_RIPPED_MOURNER_LEGS));
	}

	static boolean insideTemple(WorldPoint point)
	{
		return point != null && (point.getX() >= 1848 && point.getX() <= 2058 && point.getY() >= 4598 && point.getY() <= 4666
			|| point.getX() >= 2176 && point.getX() <= 2239 && point.getY() >= 4800 && point.getY() <= 4863);
	}

	static int templeTravelCost(WorldPoint from, WorldPoint to)
	{
		boolean fromTemple = insideTemple(from);
		boolean toTemple = insideTemple(to);
		if (fromTemple && toTemple && Math.abs(from.getX() - to.getX()) > 200)
		{
			return 55; // The Death Altar itself is mapped away from the cave and Temple of Light.
		}
		if (fromTemple == toTemple) return -1;
		WorldPoint outside = fromTemple ? to : from;
		if (outside.getY() < 2950 || outside.getY() >= 3800) return -1;
		return outside.distanceTo2D(LumbridgeTrip.Stop.ME2_KEY.destination) + 115;
	}

	static final class Sheep
	{
		final String colour;
		final int flag;
		final int bones;

		Sheep(String colour, int flag, int bones)
		{
			this.colour = colour;
			this.flag = flag;
			this.bones = bones;
		}
	}

	static final class Paint
	{
		final String colour;
		final int dye;
		final int toad;
		final int bellows;
		final int sheepFlag;
		final int loadedValue;

		Paint(String colour, int dye, int toad, int bellows, int sheepFlag, int loadedValue)
		{
			this.colour = colour;
			this.dye = dye;
			this.toad = toad;
			this.bellows = bellows;
			this.sheepFlag = sheepFlag;
			this.loadedValue = loadedValue;
		}
	}
}
