package com.questweaver.planner;

import com.questweaver.planner.CheckpointPlanner.Route;
import com.questweaver.planner.CheckpointPlanner.SearchInput;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;

/** Owns one search at a time. The worker never reads or updates the RuneLite client. */
@Slf4j
final class TripRouteSearch
{
	private static final int WALKING_MARGIN = 12;
	private final Executor executor;
	private SearchInput submitted;
	private CompletableFuture<Route> pending;
	private AtomicBoolean cancelled;
	private Route result;
	private boolean failed;

	TripRouteSearch(Executor executor)
	{
		this.executor = executor;
	}

	Route routeFor(SearchInput current, Stop previous)
	{
		if (submitted == null || !submitted.canReuseAt(current, WALKING_MARGIN))
		{
			clear();
			submitted = current;
			var token = new AtomicBoolean();
			cancelled = token;
			pending = CompletableFuture.supplyAsync(() -> CheckpointPlanner.solve(current, previous, token::get), executor);
		}
		if (pending != null && pending.isDone())
		{
			try
			{
				result = pending.join();
			}
			catch (CompletionException e)
			{
				failed = true;
				log.warn("Unable to calculate QuestWeaver route", e.getCause());
			}
			pending = null;
			cancelled = null;
		}
		return result;
	}

	boolean failed()
	{
		return failed;
	}

	boolean unresolved()
	{
		return submitted != null && result == null;
	}

	void clear()
	{
		if (pending != null)
		{
			cancelled.set(true);
			pending.cancel(false);
		}
		pending = null;
		cancelled = null;
		submitted = null;
		result = null;
		failed = false;
	}
}
