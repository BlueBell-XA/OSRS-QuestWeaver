package com.questweaver.planner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/** Local preferences, with one file per RuneScape profile so different accounts can save independently. */
final class LocalTripStore
{
	private final Path directory;

	LocalTripStore(Path directory)
	{
		this.directory = directory;
	}

	TripPreferences read(String profile) throws IOException
	{
		Path file = fileFor(profile);
		return TripPreferences.read(Files.exists(file) ? Files.readString(file).trim() : null);
	}

	void save(String profile, TripPreferences value) throws IOException
	{
		Files.createDirectories(directory);
		Path pending = Files.createTempFile(directory, "trip-", ".tmp");
		try
		{
			Files.writeString(pending, value.encode());
			Files.move(pending, fileFor(profile), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		}
		finally
		{
			Files.deleteIfExists(pending);
		}
	}

	private Path fileFor(String profile)
	{
		return directory.resolve(UUID.nameUUIDFromBytes(profile.getBytes(StandardCharsets.UTF_8)) + ".txt");
	}
}
