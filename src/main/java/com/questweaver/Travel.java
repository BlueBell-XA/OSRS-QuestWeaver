package com.questweaver;

import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;

/**
 * Estimates how far apart two places are, counting the transport the player has opened.
 *
 * <p>Within a region the distance is the straight line in tiles. Regions only connect through transport.
 */
final class Travel
{
	/** Stands in for a crossing the map does not know. */
	private static final int UNREACHABLE = 300;
	private static final int DOORWAY = 10;
	private static final int FAR = 1 << 20;

	private final Catalogue catalogue;
	/** Every transport stop as x, y and region, and the ones in each region. */
	private final int[][] nodes;
	private final int[][] byRegion;
	private final int[] firstNode;
	private final Map<BitSet, Network> networks = new HashMap<>();

	Travel(Catalogue catalogue)
	{
		this.catalogue = catalogue;
		nodes = catalogue.links.stream().flatMap(link -> Arrays.stream(link.at)).toArray(int[][]::new);
		firstNode = new int[catalogue.links.size()];
		for (int i = 1; i < firstNode.length; i++) firstNode[i] = firstNode[i - 1] + catalogue.links.get(i - 1).at.length;
		byRegion = new int[catalogue.regions][];
		for (int region = 0; region < byRegion.length; region++)
		{
			int wanted = region;
			byRegion[region] = java.util.stream.IntStream.range(0, nodes.length).filter(node -> nodes[node][2] == wanted).toArray();
		}
	}

	/** Drops what earlier searches worked out, so memory does not grow over a long session. */
	void forget()
	{
		networks.clear();
	}

	/** The transport network once the given links are open. */
	Network network(BitSet open)
	{
		return networks.computeIfAbsent(open, Network::new);
	}

	private static int straight(int x1, int y1, int x2, int y2)
	{
		return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
	}

	private static int groundX(int[] place)
	{
		return place.length > 4 ? place[4] : place[0];
	}

	private static int groundY(int[] place)
	{
		return place.length > 4 ? place[5] : place[1];
	}

	final class Network
	{
		private final int[][] cost;
		/** The cheapest way from a place to every transport stop. Places are shared arrays, so identity is enough. */
		private final Map<int[], int[]> reach = new HashMap<>();

		private Network(BitSet open)
		{
			int size = nodes.length;
			cost = new int[size][size];
			for (int i = 0; i < size; i++)
				for (int j = 0; j < size; j++)
					cost[i][j] = nodes[i][2] == nodes[j][2] ? straight(nodes[i][0], nodes[i][1], nodes[j][0], nodes[j][1]) : FAR;
			for (int link = 0; link < firstNode.length; link++)
			{
				if (!open.get(link)) continue;
				var spec = catalogue.links.get(link);
				for (int i = firstNode[link]; i < firstNode[link] + spec.at.length; i++)
					for (int j = firstNode[link]; j < firstNode[link] + spec.at.length; j++)
						if (i != j) cost[i][j] = Math.min(cost[i][j], spec.cost);
			}
			for (int via = 0; via < size; via++)
				for (int i = 0; i < size; i++)
					for (int j = 0; j < size; j++)
						cost[i][j] = Math.min(cost[i][j], cost[i][via] + cost[via][j]);
		}

		int distance(int[] from, int[] to)
		{
			if (from == null) return 0;
			int x = groundX(to);
			int y = groundY(to);
			boolean indoors = to.length > 4;
			boolean sameRegion = from[3] == to[3];
			int doorways = (from.length > 4 ? DOORWAY : 0) + (indoors ? DOORWAY : 0);
			int best = sameRegion ? straight(groundX(from), groundY(from), x, y) : UNREACHABLE;
			var toStops = reach.computeIfAbsent(from, this::reach);
			for (int node : byRegion[to[3]])
				best = Math.min(best, toStops[node] + straight(nodes[node][0], nodes[node][1], x, y));
			best += doorways;
			// Two places behind the same entrance can be walked between directly.
			if (indoors && from.length > 4 && groundX(from) == x && groundY(from) == y)
				best = Math.min(best, straight(from[0], from[1], to[0], to[1]));
			return best;
		}

		private int[] reach(int[] from)
		{
			var reach = new int[nodes.length];
			Arrays.fill(reach, FAR);
			for (int start : byRegion[from[3]])
			{
				int walk = straight(groundX(from), groundY(from), nodes[start][0], nodes[start][1]);
				for (int node = 0; node < reach.length; node++) reach[node] = Math.min(reach[node], walk + cost[start][node]);
			}
			return reach;
		}
	}
}
