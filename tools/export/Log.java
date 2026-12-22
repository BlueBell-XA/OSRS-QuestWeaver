package com.questweaver.planner;
import java.util.*;
/** Records which items the full version asks about, per thread. */
public final class Log {
	static final ThreadLocal<Set<Integer>> ITEMS = ThreadLocal.withInitial(HashSet::new);
	static void item(int id) { ITEMS.get().add(id); }
}
