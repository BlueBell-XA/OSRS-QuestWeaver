package com.questhelper.helpers.miniquests.hisfaithfulservants;

import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarbitID;

/** The surface and crypt anchors for each brother, in the guide's default run order. */
public enum BarrowsBrother
{
	DHAROK(VarbitID.BARROWS_KILLED_DHAROK, 3575, 3299, 3547, 9709, 3560, 9719),
	AHRIM(VarbitID.BARROWS_KILLED_AHRIM, 3564, 3291, 3549, 9693, 3562, 9705),
	KARIL(VarbitID.BARROWS_KILLED_KARIL, 3567, 3274, 3544, 9678, 3559, 9690),
	GUTHAN(VarbitID.BARROWS_KILLED_GUTHAN, 3578, 3281, 3533, 9698, 3548, 9711),
	TORAG(VarbitID.BARROWS_KILLED_TORAG, 3553, 3281, 3563, 9682, 3577, 9694),
	VERAC(VarbitID.BARROWS_KILLED_VERAC, 3556, 3297, 3567, 9701, 3580, 9712);

	public final int killedVarbit;
	public final WorldPoint mound;
	private final WorldPoint roomSouthWest;
	private final WorldPoint roomNorthEast;

	BarrowsBrother(int killedVarbit, int x, int y, int west, int south, int east, int north)
	{
		this.killedVarbit = killedVarbit;
		mound = new WorldPoint(x, y, 0);
		roomSouthWest = new WorldPoint(west, south, 3);
		roomNorthEast = new WorldPoint(east, north, 3);
	}

	public boolean inRoom(WorldPoint point)
	{
		return point != null && point.getPlane() == 3
			&& point.getX() >= roomSouthWest.getX() && point.getX() <= roomNorthEast.getX()
			&& point.getY() >= roomSouthWest.getY() && point.getY() <= roomNorthEast.getY();
	}
}
