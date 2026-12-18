package com.questweaver.planner;

/** Only deliberate player choices are persisted. The game determines quest progress after login. */
final class TripPreferences
{
	boolean active = true;
	int skipped;
	int cookDeliveries;
	boolean useSlayerLamp;

	static TripPreferences read(String stored)
	{
		TripPreferences preferences = new TripPreferences();
		if (stored == null || stored.length() != 3)
		{
			return preferences;
		}
		int flags = Character.digit(stored.charAt(0), 10);
		int skipped = Character.digit(stored.charAt(1), 10);
		int deliveries = Character.digit(stored.charAt(2), 10);
		if (flags < 0 || flags > 3 || skipped < 0 || skipped > 7 || deliveries < 0 || deliveries > 7)
		{
			return preferences;
		}
		preferences.active = (flags & 1) != 0;
		preferences.useSlayerLamp = (flags & 2) != 0;
		preferences.skipped = skipped;
		preferences.cookDeliveries = deliveries;
		return preferences;
	}

	String encode()
	{
		return Integer.toString((active ? 1 : 0) | (useSlayerLamp ? 2 : 0)) + skipped + cookDeliveries;
	}
}
