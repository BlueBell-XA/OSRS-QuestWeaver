package com.questweaver;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.runelite.api.Skill;

/** The quests, steps, transport and rewards shipped with the plugin. */
final class Catalogue
{
	/** A way to travel between places, such as a boat or the fairy rings. */
	static final class Link
	{
		String name;
		int cost;
		/** The step that opens it. */
		String need;
		/** The stops as x, y and region. */
		int[][] at;
	}

	/** Quest rewards whose skill the player chooses. */
	static final class Award
	{
		String quest;
		int xp;
		int count;
		int level;
		Set<Skill> skills;
		transient Quest source;
	}

	private static final class Lane
	{
		String quest;
		List<Step> stops;
	}

	private static final class RouteFile
	{
		List<String> regions;
		List<Link> links;
		List<Quest> quests;
		List<Lane> lanes;
		Map<String, List<Guide.Block>> guides = Map.of();
	}

	private static final class RewardFile
	{
		List<Award> awards;
		List<Lamp> held;
	}

	final List<Quest> quests;
	final List<Link> links;
	final List<Award> awards;
	final List<Lamp> lamps;
	final int regions;
	/** Steps that follow each other within one quest. */
	final List<List<Step>> lanes = new ArrayList<>();
	final List<Step> steps = new ArrayList<>();
	private final Map<Quest, List<Step>> stepsByQuest = new HashMap<>();
	private final Map<String, Quest> questsById = new HashMap<>();
	private final Map<String, Step> stepsById = new HashMap<>();
	private final Map<Quest, Set<Quest>> prerequisites = new HashMap<>();

	Catalogue(Gson gson)
	{
		var route = read(gson, "route.json", RouteFile.class);
		var rewards = read(gson, "rewards.json", RewardFile.class);
		quests = Collections.unmodifiableList(route.quests);
		links = route.links;
		awards = rewards.awards;
		lamps = rewards.held;
		regions = route.regions.size();
		for (Quest quest : quests)
		{
			quest.index = questsById.size();
			questsById.put(quest.id, quest);
		}
		for (Quest quest : quests)
		{
			var before = new TreeSet<Quest>();
			quest.after.forEach(id -> before.add(quest(id)));
			prerequisites.put(quest, before);
		}
		for (Lane lane : route.lanes)
		{
			for (Step step : lane.stops)
			{
				step.quest = quest(lane.quest);
				step.index = steps.size();
				steps.add(step);
				stepsById.put(step.id, step);
				stepsByQuest.computeIfAbsent(step.quest, key -> new ArrayList<>()).add(step);
			}
			lanes.add(Collections.unmodifiableList(lane.stops));
		}
		route.guides.forEach((id, blocks) -> quest(id).guide = blocks);
		awards.forEach(award -> award.source = quest(award.quest));
		for (int i = 0; i < lamps.size(); i++) lamps.get(i).index = i;
	}

	private static <T> T read(Gson gson, String name, Class<T> type)
	{
		try (Reader reader = new InputStreamReader(Catalogue.class.getResourceAsStream(name), StandardCharsets.UTF_8))
		{
			return gson.fromJson(reader, type);
		}
		catch (IOException e)
		{
			throw new UncheckedIOException(e);
		}
	}

	Quest quest(String id)
	{
		return questsById.get(id);
	}

	Step step(String id)
	{
		return stepsById.get(id);
	}

	List<Step> steps(Quest quest)
	{
		return stepsByQuest.getOrDefault(quest, List.of());
	}

	/** Quests that must be finished before this one can be. */
	Set<Quest> prerequisites(Quest quest)
	{
		return prerequisites.get(quest);
	}

	/** Quests the quest cape needs, with the miniquests that lead to them. */
	Collection<Quest> planned()
	{
		var planned = new TreeSet<>(quests);
		planned.removeIf(quest -> quest.id.equals("LEARNING_THE_ROPES"));
		return planned;
	}
}
