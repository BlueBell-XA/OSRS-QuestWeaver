package com.questweaver;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.concurrent.CompletableFuture;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "QuestWeaver",
	description = "Weaves every quest you have left into one route, and shows where to use quest XP rewards",
	tags = {"quest", "quests", "route", "planner", "cape", "lamp", "xp", "rewards", "quest helper"}
)
@Slf4j
public class QuestWeaverPlugin extends Plugin implements Actions
{
	private static final String GROUP = QuestWeaverConfig.GROUP;
	/** Saved for each character. */
	private static final String DONE = "doneSteps";
	private static final String STARS = "starredSkills";
	/** Reading every quest takes a moment, so it does not happen on every tick. */
	private static final int TICKS_BETWEEN_READS = 3;
	private static final String TUTORIAL = "LEARNING_THE_ROPES";

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ClientToolbar toolbar;
	@Inject
	private ConfigManager config;
	@Inject
	private Gson gson;
	@Inject
	private EventBus eventBus;
	@Inject
	private QuestWeaverConfig settings;
	@Inject
	private ItemManager items;
	@Inject
	private SkillIconManager skills;
	@Inject
	private SpriteManager sprites;

	private CompletableFuture<Catalogue> loading;
	private Catalogue catalogue;
	private ProgressReader reader;
	private Planner planner;
	private QuestWeaverPanel panel;
	private NavigationButton button;

	// The client thread owns these.
	/** Steps the player marked as done, in order. */
	private final Set<String> ticked = new LinkedHashSet<>();
	private final Set<Skill> starred = EnumSet.noneOf(Skill.class);
	/** Item counts from the last time the bank was open. */
	private final Map<Integer, Integer> bank = new HashMap<>();
	/** Messages and dialogue some guide steps watch for. */
	private final Memory memory = new Memory();
	private String profile;
	private Progress planned;
	private boolean planning;
	private boolean changed;
	private boolean restart;
	private int ticks;
	private QuestHelperLink questHelper;
	/** The quest the route starts with, whose guide is followed even before it starts. */
	private Quest focus;

	@Override
	protected void startUp()
	{
		// The data takes a moment to read, so it loads in the background while the client starts.
		loading = CompletableFuture.supplyAsync(() -> new Catalogue(gson));
		questHelper = new QuestHelperLink(eventBus::post, settings::openInQuestHelper);
		panel = new QuestWeaverPanel(this, items, skills, sprites);
		button = NavigationButton.builder().tooltip("QuestWeaver").icon(Theme.shieldImage()).priority(5).panel(panel).build();
		toolbar.addNavigation(button);
		clientThread.invoke(() -> signOut());
	}

	@Override
	protected void shutDown()
	{
		toolbar.removeNavigation(button);
		loading.cancel(false);
		if (planner != null) planner.stop();
		planner = null;
		reader = null;
		catalogue = null;
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (!loaded()) return;
		String key = config.getRSProfileKey();
		if (key == null || client.getLocalPlayer() == null) return;
		if (!key.equals(profile)) signIn(key);
		if (planning || ++ticks < TICKS_BETWEEN_READS && !changed) return;
		ticks = 0;
		Progress progress = reader.read(bank, focus);
		if (!changed && progress.equals(planned)) return;
		planned = progress;
		if (!progress.getFinished().contains(catalogue.quest(TUTORIAL)))
		{
			changed = false;
			SwingUtilities.invokeLater(() -> panel.disconnected("Your route starts when you reach the mainland."));
			return;
		}
		// A check can stop holding, such as when the player leaves an area, so only a quest moving on clears a tick.
		if (ticked.removeIf(id -> catalogue.step(id) == null || progress.passed(catalogue.step(id)))) save(DONE, ticked);
		var tile = WorldPoint.fromLocalInstance(client, client.getLocalPlayer().getLocalLocation());
		planning = true;
		planner.plan(progress, new int[]{tile.getX(), tile.getY(), tile.getPlane()}, Set.copyOf(ticked), Set.copyOf(starred), restart,
			result -> clientThread.invoke(() -> finish(key, result)));
		changed = false;
		restart = false;
	}

	/** Sets up the reader and planner once the data has loaded. */
	private boolean loaded()
	{
		if (catalogue != null) return true;
		if (!loading.isDone()) return false;
		try
		{
			catalogue = loading.join();
		}
		catch (RuntimeException e)
		{
			log.error("QuestWeaver could not read its quest data", e);
			loading = CompletableFuture.supplyAsync(() -> new Catalogue(gson));
			return false;
		}
		reader = new ProgressReader(client, catalogue, memory);
		planner = new Planner(catalogue);
		return true;
	}

	private void finish(String key, Planner.Result result)
	{
		if (!key.equals(profile)) return;
		planning = false;
		if (result != null)
		{
			Quest next = result.getRoute().isEmpty() ? null : result.getRoute().get(0).quest;
			if (next != focus)
			{
				// Follow the new quest's guide from the next read, before the quest has started.
				focus = next;
				changed = true;
			}
			questHelper.follow(result.getRoute().isEmpty() ? null : result.getRoute().get(0).quest);
			SwingUtilities.invokeLater(() -> panel.update(result));
		}
		else
		{
			// Planning is repeatable, so the same progress would fail again. Wait for a change.
			SwingUtilities.invokeLater(() -> panel.disconnected("QuestWeaver couldn’t plan your route. It will try again when your progress changes."));
		}
	}

	@Provides
	QuestWeaverConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(QuestWeaverConfig.class);
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.BANK || profile == null) return;
		bank.clear();
		for (Item item : event.getItemContainer().getItems())
			if (item.getId() >= 0) bank.merge(item.getId(), item.getQuantity(), Integer::sum);
		changed = true;
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		switch (event.getType())
		{
			case GAMEMESSAGE:
			case ENGINE:
			case SPAM:
				memory.add(false, event.getMessage());
				break;
			case DIALOG:
			case MESBOX:
				memory.add(true, Text.sanitize(event.getMessage()));
				break;
			default:
				break;
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN) signOut();
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invoke(() -> {
			if (profile != null && !profile.equals(config.getRSProfileKey())) signOut();
		});
	}

	private void signIn(String key)
	{
		signOut();
		profile = key;
		restart = true;
		ticked.addAll(saved(DONE));
		for (Skill skill : Skill.values()) if (saved(STARS).contains(skill.name())) starred.add(skill);
		SwingUtilities.invokeLater(() -> panel.disconnected("Planning your route…"));
	}

	private void signOut()
	{
		if (planner != null) planner.cancel();
		profile = null;
		planned = null;
		planning = false;
		changed = false;
		ticked.clear();
		starred.clear();
		bank.clear();
		memory.clear();
		focus = null;
		questHelper.forget();
		SwingUtilities.invokeLater(() -> panel.reset());
	}

	private List<String> saved(String key)
	{
		String value = config.getRSProfileConfiguration(GROUP, key);
		return value == null ? List.of() : Text.fromCSV(value);
	}

	private void save(String key, Set<?> values)
	{
		config.setRSProfileConfiguration(GROUP, key, values.stream().map(Object::toString).collect(Collectors.joining(",")));
	}

	/** Runs a change from the sidebar on the client thread, then plans again. */
	private void change(Runnable action)
	{
		clientThread.invoke(() -> {
			if (profile == null) return;
			action.run();
			changed = true;
		});
	}

	@Override
	public void markDone(Step step)
	{
		change(() -> {
			ticked.add(step.id);
			save(DONE, ticked);
		});
	}

	@Override
	public void undo()
	{
		change(() -> {
			var ids = new ArrayList<>(ticked);
			if (ids.isEmpty()) return;
			ticked.remove(ids.get(ids.size() - 1));
			save(DONE, ticked);
		});
	}

	@Override
	public void planFromHere()
	{
		change(() -> restart = true);
	}

	@Override
	public void star(Skill skill, boolean star)
	{
		change(() -> {
			if (star) starred.add(skill);
			else starred.remove(skill);
			save(STARS, starred);
		});
	}
}
