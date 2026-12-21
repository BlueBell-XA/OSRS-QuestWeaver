package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.EnumSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.runelite.api.Skill;

/** Only deliberate player choices are persisted. The game determines quest progress after login. */
final class TripPreferences
{
	boolean active = true;
	final TreeSet<Stop> skipped = new TreeSet<Stop>();
	int cookDeliveries;
	boolean useSlayerLamp;
	boolean useKourendSlayerLamps;
	Set<Skill> preferredRewardSkills = Set.of();

	static TripPreferences read(String stored)
	{
		TripPreferences preferences = new TripPreferences();
		String[] fields = stored == null ? new String[0] : stored.split("\\|", 2);
		stored = fields.length == 0 ? null : fields[0];
		if (stored == null || !stored.matches("[0-7](?:[0-7]|:[0-9]{1,9}:|:[A-Z][A-Z0-9_]*(?:,[A-Z][A-Z0-9_]*)*:)[0-7]"))
		{
			return preferences;
		}
		int flags = stored.charAt(0) - '0';
		int deliveries = stored.charAt(stored.length() - 1) - '0';
		if (stored.length() == 3 || Character.isDigit(stored.charAt(2)))
		{
			// Legacy versions used ordinal masks with at most 26 checkpoints.
			int mask = stored.length() == 3 ? stored.charAt(1) - '0'
				: Integer.parseInt(stored.substring(2, stored.length() - 2));
			if ((mask >>> 26) != 0)
			{
				return preferences;
			}
			for (int index = 0; index < 26; index++)
			{
				if ((mask & (1 << index)) != 0)
				{
					preferences.skipped.add(Stop.values()[index]);
				}
			}
		}
		else
		{
			var names = java.util.Arrays.asList(stored.substring(2, stored.length() - 2).split(","));
			for (Stop stop : Stop.values())
			{
				if (names.contains(stop.name()))
				{
					preferences.skipped.add(stop);
				}
			}
		}
		preferences.active = (flags & 1) != 0;
		preferences.useSlayerLamp = (flags & 2) != 0;
		preferences.useKourendSlayerLamps = (flags & 4) != 0;
		preferences.cookDeliveries = deliveries;
		if (fields.length == 2)
		{
			var selected = EnumSet.noneOf(Skill.class);
			var names = Set.copyOf(java.util.Arrays.asList(fields[1].split(",")));
			for (Skill skill : Skill.values())
			{
				if (skill != Skill.OVERALL && names.contains(skill.name())) selected.add(skill);
			}
			preferences.preferredRewardSkills = Set.copyOf(selected);
		}
		return preferences;
	}

	String encode()
	{
		String flags = Integer.toString((active ? 1 : 0) | (useSlayerLamp ? 2 : 0) | (useKourendSlayerLamps ? 4 : 0));
		String names = skipped.isEmpty() ? "0" : ":" + skipped.stream().map(Stop::name).collect(Collectors.joining(",")) + ":";
		String preferred = preferredRewardSkills.isEmpty() ? "" : "|" + preferredRewardSkills.stream().sorted()
			.map(Skill::name).collect(Collectors.joining(","));
		return flags + names + cookDeliveries + preferred;
	}
}
