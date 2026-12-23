package com.questweaver;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Skill;

/** Plans the route and the rewards on its own thread. It never touches the RuneLite client. */
@Slf4j
final class Planner
{
	private static final Set<Skill> FREE_SKILLS = EnumSet.of(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS,
		Skill.RANGED, Skill.PRAYER, Skill.MAGIC, Skill.COOKING, Skill.WOODCUTTING, Skill.FISHING, Skill.FIREMAKING,
		Skill.CRAFTING, Skill.SMITHING, Skill.MINING, Skill.RUNECRAFT);

	/** Everything the sidebar shows. */
	@Value
	static class Result
	{
		Progress progress;
		List<Step> route;
		/** The first step of each quest lane that is out of reach, with the reason. */
		Map<Step, String> locked;
		CapeRewards.Plan rewards;
		boolean ticked;
		/** Quest points towards the goal, out of {@code goalPoints}. */
		int points;
		/** All quest points for a members account, or the free quests' points for a free account. */
		int goalPoints;

		/** The goal in a few words. */
		String goal()
		{
			return progress.isFreeAccount() ? "every free quest" : "the Quest point cape";
		}
	}

	private final Catalogue catalogue;
	private final Travel travel;
	private final RouteSearch search;
	private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
		var thread = new Thread(task, "questweaver-planner");
		thread.setDaemon(true);
		return thread;
	});
	/** Goes up with each request or cancellation, so an older request can stop early. */
	private final AtomicInteger latest = new AtomicInteger();

	// Only the worker uses these.
	private List<Step> route = List.of();
	private List<List<Step>> lanes;
	private Map<Step, Set<Step>> requires;
	private BitSet open;
	private List<Object> rewardInputs;
	private CapeRewards.Plan rewardPlan;

	Planner(Catalogue catalogue)
	{
		this.catalogue = catalogue;
		travel = new Travel(catalogue);
		search = new RouteSearch(catalogue, travel);
	}

	/**
	 * @param tile the player's x, y and plane
	 * @param restart plan again from here, even if the current route still works
	 * @param done gets the result, or null when planning failed. It is not called after {@link #cancel()}.
	 */
	void plan(Progress progress, int[] tile, Set<String> ticked, Set<Skill> starred, boolean restart, Consumer<Result> done)
	{
		int request = latest.incrementAndGet();
		worker.execute(() -> {
			Result result = null;
			try
			{
				if (restart) lanes = null;
				result = plan(progress, tile, ticked, starred, request);
			}
			catch (RuntimeException e)
			{
				log.warn("Unable to plan the quest route", e);
			}
			if (latest.get() == request) done.accept(result);
		});
	}

	private Result plan(Progress progress, int[] tile, Set<String> ticked, Set<Skill> starred, int request)
	{
		var itinerary = new Itinerary(catalogue, progress, ticked);
		if (!itinerary.lanes.equals(lanes) || !itinerary.requires.equals(requires) || !itinerary.open.equals(open))
		{
			var next = continued(itinerary);
			if (next == null)
			{
				int[] start = RouteSearch.locate(catalogue, tile[0], tile[1], tile[2]);
				travel.forget();
				next = search.solve(itinerary, start, route.isEmpty() ? null : route.get(0), () -> latest.get() != request);
				if (next == null) return null;
			}
			route = List.copyOf(next);
			lanes = itinerary.lanes;
			requires = itinerary.requires;
			open = itinerary.open;
		}
		var unfinished = new TreeSet<>(catalogue.planned());
		unfinished.removeAll(progress.getFinished());
		// A free account works towards every free quest instead of the cape.
		if (progress.isFreeAccount()) unfinished.removeIf(quest -> !quest.free);
		var usable = progress.isMembers() ? EnumSet.allOf(Skill.class) : FREE_SKILLS;
		// A members account on a free world can still claim later rewards on a members world. A free account cannot.
		var claimable = progress.isFreeAccount() ? FREE_SKILLS : EnumSet.allOf(Skill.class);
		// The reward plan takes the longest and depends on few inputs, so most plans can reuse the last one.
		var inputs = List.of(progress.getExperience(), unfinished, progress.getQuestPoints(), progress.getHeld(), usable, claimable, starred);
		if (!inputs.equals(rewardInputs))
		{
			rewardPlan = CapeRewards.plan(catalogue, progress.getExperience(), unfinished, progress.getQuestPoints(),
				progress.getHeld(), usable, claimable, starred);
			rewardInputs = inputs;
		}
		var rewards = rewardPlan;
		int goal = progress.isFreeAccount() ? catalogue.quests.stream().filter(quest -> quest.free).mapToInt(quest -> quest.points).sum()
			: progress.getMaximumPoints();
		int points = progress.isFreeAccount() ? progress.getFinished().stream().filter(quest -> quest.free).mapToInt(quest -> quest.points).sum()
			: progress.getQuestPoints();
		return new Result(progress, route, itinerary.locked, rewards, !ticked.isEmpty(), points, goal);
	}

	/** The rest of the current route, when the player simply followed it. Otherwise null. */
	private List<Step> continued(Itinerary itinerary)
	{
		if (lanes == null) return null;
		var left = new HashSet<Step>();
		itinerary.lanes.forEach(left::addAll);
		int skip = 0;
		while (skip < route.size() && !left.contains(route.get(skip))) skip++;
		var rest = new ArrayList<>(route.subList(skip, route.size()));
		return rest.size() == left.size() && left.containsAll(rest) ? rest : null;
	}

	void cancel()
	{
		latest.incrementAndGet();
	}

	void stop()
	{
		cancel();
		worker.shutdown();
	}
}
