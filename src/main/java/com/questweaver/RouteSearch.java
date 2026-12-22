package com.questweaver;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * Weaves the lanes of an itinerary into one short route.
 *
 * <p>A beam search: it adds one step at a time and keeps only the best partial routes at each length.
 */
final class RouteSearch
{
	private static final int BEAM_WIDTH = 48;
	/** How much shorter a route must be before it changes the step the player is following. */
	private static final int SWITCH_MARGIN = 18;

	/** The steps taken so far, linked back to the first. */
	private static final class Trail
	{
		final Trail previous;
		final Step first;
		final Step step;

		Trail(Trail previous, Step step)
		{
			this.previous = previous;
			this.first = previous == null ? step : previous.first;
			this.step = step;
		}
	}

	/** A partial route that is worth continuing. */
	private static final class Route
	{
		Trail trail;
		BitSet visited;
		int[] heads;
		int[] position;
		BitSet open;
		long key;
		int cost;
	}

	private static final class Candidate
	{
		Route parent;
		int lane;
		Step step;
		int[] position;
		/** Which steps it has visited, in any order, as a hash. */
		long key;
		int cost;
		int rank;
		int order;
	}

	private static final Comparator<Candidate> WORST_FIRST = Comparator.<Candidate>comparingInt(candidate -> candidate.rank)
		.thenComparingInt(candidate -> candidate.order).reversed();

	private final Travel travel;
	private final long[] keys;

	RouteSearch(Catalogue catalogue, Travel travel)
	{
		this.travel = travel;
		keys = new Random(1).longs(catalogue.steps.size()).toArray();
	}

	/**
	 * @param start where the player is, or null when unknown
	 * @param following the step the player is on now, or null
	 * @return every step in order, or null when cancelled
	 */
	List<Step> solve(Itinerary itinerary, int[] start, Step following, BooleanSupplier cancelled)
	{
		var lanes = itinerary.lanes;
		var requires = new HashMap<Step, int[]>();
		itinerary.requires.forEach((step, before) -> requires.put(step, before.stream().mapToInt(other -> other.index).toArray()));
		var first = new Route();
		first.visited = new BitSet();
		first.heads = new int[lanes.size()];
		first.position = start;
		first.open = itinerary.open;
		var routes = List.of(first);
		int total = lanes.stream().mapToInt(List::size).sum();
		for (int depth = 0; depth < total; depth++)
		{
			if (cancelled.getAsBoolean()) return null;
			var best = new PriorityQueue<Candidate>(BEAM_WIDTH, WORST_FIRST);
			var states = new HashMap<List<Object>, Candidate>();
			int order = 0;
			for (Route route : routes)
			{
				var network = travel.network(route.open);
				for (int lane = 0; lane < route.heads.length; lane++)
				{
					if (route.heads[lane] == lanes.get(lane).size()) continue;
					Step step = lanes.get(lane).get(route.heads[lane]);
					if (!ready(requires.get(step), route.visited)) continue;
					var next = new Candidate();
					next.parent = route;
					next.lane = lane;
					next.step = step;
					next.order = order++;
					next.position = route.position;
					next.cost = route.cost + step.prep;
					for (int[] place : step.path)
					{
						next.cost += network.distance(next.position, place);
						next.position = place;
					}
					Step begins = route.trail == null ? step : route.trail.first;
					next.rank = next.cost + (following != null && begins != following ? SWITCH_MARGIN : 0);
					if (best.size() == BEAM_WIDTH && next.rank >= best.element().rank) continue;
					// Routes that took the same steps and end in the same place continue the same way. Keep the cheapest.
					next.key = route.key ^ keys[step.index];
					var state = state(next);
					var same = states.get(state);
					if (same != null)
					{
						if (same.rank <= next.rank) continue;
						best.remove(same);
					}
					else if (best.size() == BEAM_WIDTH)
					{
						states.remove(state(best.remove()));
					}
					best.add(next);
					states.put(state, next);
				}
			}
			if (best.isEmpty()) break;
			var kept = new LinkedList<Route>();
			while (!best.isEmpty()) kept.addFirst(extend(best.remove(), itinerary.opens));
			routes = kept;
		}
		var steps = new ArrayList<Step>();
		for (Trail trail = routes.get(0).trail; trail != null; trail = trail.previous) steps.add(trail.step);
		Collections.reverse(steps);
		return steps;
	}

	private static boolean ready(int[] before, BitSet visited)
	{
		return before == null || Arrays.stream(before).allMatch(visited::get);
	}

	private static List<Object> state(Candidate candidate)
	{
		int[] position = candidate.position;
		return List.of(candidate.key, position == null ? 0 : position[0], position == null ? 0 : position[1]);
	}

	private static Route extend(Candidate candidate, Map<Step, BitSet> opens)
	{
		var parent = candidate.parent;
		var route = new Route();
		route.trail = new Trail(parent.trail, candidate.step);
		route.visited = (BitSet) parent.visited.clone();
		route.visited.set(candidate.step.index);
		route.heads = parent.heads.clone();
		route.heads[candidate.lane]++;
		route.position = candidate.position;
		route.open = parent.open;
		var opened = opens.get(candidate.step);
		if (opened != null)
		{
			route.open = (BitSet) parent.open.clone();
			route.open.or(opened);
		}
		route.key = candidate.key;
		route.cost = candidate.cost;
		return route;
	}

	/** The nearest known place to a tile, which says what region the player is in. */
	static int[] locate(Catalogue catalogue, int x, int y, int plane)
	{
		int[] nearest = null;
		int distance = Integer.MAX_VALUE;
		for (Step step : catalogue.steps)
			for (int[] place : step.path)
			{
				int away = Math.max(Math.abs(place[0] - x), Math.abs(place[1] - y)) * 4 + Math.abs(place[2] - plane);
				if (away >= distance) continue;
				distance = away;
				nearest = place;
			}
		if (nearest == null) return null;
		var here = nearest.clone();
		here[0] = x;
		here[1] = y;
		here[2] = plane;
		return here;
	}
}
