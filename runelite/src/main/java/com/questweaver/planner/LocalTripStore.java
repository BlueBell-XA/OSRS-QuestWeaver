package com.questweaver.planner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import net.runelite.client.util.Filepath;

/** Local preferences, with one file per RuneScape profile so different accounts can save independently. */
final class LocalTripStore
{
	private final Filepath directory;

	LocalTripStore(Filepath directory)
	{
		this.directory = directory;
	}

	TripPreferences read(String profile) throws IOException
	{
		Filepath file = fileFor(profile);
		if (!file.exists()) return TripPreferences.read(null);
		try (var input = file.openInputStream())
		{
			return TripPreferences.read(new String(input.readAllBytes(), StandardCharsets.UTF_8).trim());
		}
	}

	void save(String profile, TripPreferences value) throws IOException
	{
		directory.createDirectories();
		Filepath pending = directory.createTempFile("trip-", ".tmp");
		try
		{
			pending.write(value.encode());
			pending.moveTo(fileFor(profile), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		}
		finally
		{
			pending.deleteIfExists();
		}
	}

	private Filepath fileFor(String profile)
	{
		return directory.joinSegment(UUID.nameUUIDFromBytes(profile.getBytes(StandardCharsets.UTF_8)) + ".txt");
	}
}
