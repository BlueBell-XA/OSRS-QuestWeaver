package com.questhelper.helpers.miniquests.alfredgrimhandsbarcrawl;

/** The signed card flags and the fixed prices for the ten Barcrawl drinks. */
public enum BarcrawlPub
{
	BLUE_MOON(3, 50),
	JOLLY_BOAR(9, 10),
	RISING_SUN(11, 70),
	RUSTY_ANCHOR(12, 8),
	KARAMJA(10, 7),
	DEAD_MANS_CHEST(5, 15),
	FLYING_HORSE(7, 8),
	FORESTERS(8, 18),
	BLURBERRY(4, 10),
	DRAGON_INN(6, 12);

	public final int bit;
	public final int fare;

	BarcrawlPub(int bit, int fare)
	{
		this.bit = bit;
		this.fare = fare;
	}

	public boolean signed(int card)
	{
		return (card & (1 << bit)) != 0;
	}
}
