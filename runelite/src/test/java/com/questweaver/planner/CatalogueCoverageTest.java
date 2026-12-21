package com.questweaver.planner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.questhelper.QuestHelperConfig.QuestFilter;
import com.questhelper.questhelpers.QuestDetails.Difficulty;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.runelite.api.Skill;
import org.junit.jupiter.api.Test;

class CatalogueCoverageTest
{
	@Test
	void retiredTrainingFiltersStillAllowManualQuestSelection()
	{
		var quest = QuestHelperQuest.COOKS_ASSISTANT;
		assertSame(quest.getQuestHelper(), QuestHelperQuest.getByName(quest.getName()));
		for (String removed : List.of("Agility", "Mining", "Woodcutting", "Woodcutting - Member", "Herb run", "Tree run"))
		{
			assertNull(QuestHelperQuest.getByName(removed), removed);
		}
		var displayFilters = Arrays.asList(QuestFilter.displayFilters());
		for (var filter : List.of(QuestFilter.SKILL_HELPER, QuestFilter.SKILL_FREE_TO_PLAY, QuestFilter.SKILL_MEMBERS))
		{
			assertFalse(displayFilters.contains(filter));
			assertSame(QuestFilter.SHOW_ALL, filter.displaySelection());
			assertTrue(filter.test(quest.getQuestHelper()));
		}
		assertSame(Difficulty.ALL, Difficulty.SKILL.displaySelection());
		assertTrue(Difficulty.SKILL.test(quest.getQuestHelper()));
	}

	private static final Path REFERENCE = Path.of("..", "Data");
	private static final Map<String, Integer> REVIEWED_REVISIONS = Map.ofEntries(
		Map.entry("Fallen From Grace", 15438078), Map.entry("Grim Tales", 15414083),
		Map.entry("Tai Bwo Wannai Trio", 15385720),
		Map.entry("Getting Ahead", 15408298), Map.entry("Mudfoot's Big Adventure", 15420607),
		Map.entry("The Writing's on the Wall", 15437819),
		Map.entry("A New Leaf", 15427690), Map.entry("Ethically Acquired Antiquities", 15391666),
		Map.entry("The Ides of Milk", 15401692),
		Map.entry("Cook's Assistant", 15421926), Map.entry("Sheep Shearer", 15421927), Map.entry("Rune Mysteries", 15430324), Map.entry("X Marks the Spot", 15367156),
		Map.entry("Merlin's Crystal", 15393586), Map.entry("Holy Grail", 15359857),
		Map.entry("Black Knights' Fortress", 15412927), Map.entry("Murder Mystery", 15430322),
		Map.entry("King's Ransom", 15389125),
		Map.entry("Dragon Slayer I", 15425343), Map.entry("Shield of Arrav", 15421875),
		Map.entry("Heroes' Quest", 15385698),
		Map.entry("Family Crest", 15423476), Map.entry("Legends' Quest", 15385832),
		Map.entry("Gertrude's Cat", 15374007), Map.entry("Icthlarin's Little Helper", 15431048),
		Map.entry("A Tail of Two Cats", 15394232), Map.entry("Animal Magnetism", 15395095),
		Map.entry("The Dig Site", 15432883), Map.entry("Bone Voyage", 15411977),
		Map.entry("The Fremennik Trials", 15437795),
		Map.entry("Lunar Diplomacy", 15432035),
		Map.entry("Dream Mentor", 15350904),
		Map.entry("Dragon Slayer II", 15430767),
		Map.entry("Creature of Fenkenstrain", 15385731), Map.entry("The Lost Tribe", 15409910),
		Map.entry("Death to the Dorgeshuun", 15396862),
		Map.entry("Tears of Guthix", 15292296),
		Map.entry("Garden of Tranquillity", 15419128),
		Map.entry("The Blood Moon Rises", 15436903),
		Map.entry("Dwarf Cannon", 15421952),
		Map.entry("The Giant Dwarf", 15430115),
		Map.entry("Forgettable Tale...", 15413443),
		Map.entry("Between a Rock...", 15409695),
		Map.entry("Another Slice of H.A.M.", 15292360),
		Map.entry("Land of the Goblins", 15397552),
		Map.entry("Pandemonium", 15432059),
		Map.entry("Below Ice Mountain", 15401472),
		Map.entry("What Lies Below", 15433913),
		Map.entry("Defender of Varrock", 15437693),
		Map.entry("The Curse of Arrav", 15429622),
		Map.entry("Fight Arena", 15437946),
		Map.entry("While Guthix Sleeps", 15431226),
		Map.entry("The Feud", 15376145),
		Map.entry("The Tourist Trap", 15438146),
		Map.entry("Desert Treasure I", 15436801),
		Map.entry("Devious Minds", 15292315),
		Map.entry("Curse of the Empty Lord", 15365488),
		Map.entry("The General's Shadow", 15404136),
		Map.entry("Hazeel Cult", 15328196),
		Map.entry("My Arm's Big Adventure", 15326710),
		Map.entry("Swan Song", 15377580),
		Map.entry("Cold War", 15436517),
		Map.entry("Making Friends with My Arm", 15424676),
		Map.entry("Secrets of the North", 15430818),
		Map.entry("The Garden of Death", 15413397),
		Map.entry("Enakhra's Lament", 15411975),
		Map.entry("Desert Treasure II - The Fallen Empire", 15401542),
		Map.entry("The Golem", 15404399),
		Map.entry("Shadow of the Storm", 15420238),
		Map.entry("Witch's House", 15386155),
		Map.entry("Alfred Grimhand's Barcrawl", 15438063),
		Map.entry("Horror from the Deep", 15437798),
		Map.entry("Recipe for Disaster/Another Cook's Quest", 15430323),
		Map.entry("Recipe for Disaster/Freeing the Mountain Dwarf", 15430315),
		Map.entry("Recipe for Disaster/Freeing the Goblin generals", 15432105),
		Map.entry("Recipe for Disaster/Freeing Pirate Pete", 15431181),
		Map.entry("Recipe for Disaster/Freeing the Lumbridge Guide", 15430320),
		Map.entry("Recipe for Disaster/Freeing Evil Dave", 15430317),
		Map.entry("Recipe for Disaster/Freeing Skrach Uglogwee", 15430316),
		Map.entry("Recipe for Disaster/Freeing Sir Amik Varze", 15430312),
		Map.entry("Recipe for Disaster/Freeing King Awowogei", 15430311),
		Map.entry("Recipe for Disaster/Defeating the Culinaromancer", 15430314),
		Map.entry("Recipe for Disaster", 15430306),
		Map.entry("Skippy and the Mogres", 15396629),
		Map.entry("Imp Catcher", 15375330),
		Map.entry("The Knight's Sword", 15389667),
		Map.entry("Witch's Potion", 15367062),
		Map.entry("Zogre Flesh Eaters", 15395522),
		Map.entry("Pirate's Treasure", 15430504),
		Map.entry("Rum Deal", 15375150),
		Map.entry("Cabin Fever", 15365342),
		Map.entry("The Great Brain Robbery", 15433934),
		Map.entry("A Soul's Bane", 15421011),
		Map.entry("Tower of Life", 15405357),
		Map.entry("Rag and Bone Man I", 15432885),
		Map.entry("Rag and Bone Man II", 15413780),
		Map.entry("Rag and Bone Man III", 15438046),
		Map.entry("Throne of Miscellania", 15414544),
		Map.entry("Royal Trouble", 15375087),
		Map.entry("Mountain Daughter", 15389202),
		Map.entry("The Fremennik Isles", 15413385),
		Map.entry("The Fremennik Exiles", 15415518),
		Map.entry("Olaf's Quest", 15423645),
		Map.entry("The Graveyard", 15436281),
		Map.entry("Prince Ali Rescue", 15430752),
		Map.entry("Contact!", 15431017),
		Map.entry("Beneath Cursed Sands", 15375048),
		Map.entry("Spirits of the Elid", 15420469),
		Map.entry("Enlightened Journey", 15375125),
		Map.entry("Watchtower", 15367228),
		Map.entry("Monkey Madness II", 15430632),
		Map.entry("Eagles' Peak", 15389796),
		Map.entry("At First Light", 15391671),
		Map.entry("Elemental Workshop I", 15432274),
		Map.entry("Elemental Workshop II", 15271178),
		Map.entry("Clock Tower", 15411229),
		Map.entry("Monk's Friend", 15240952),
		Map.entry("Tribal Totem", 15240951),
		Map.entry("Sea Slug", 15421953),
		Map.entry("The Slug Menace", 15437004),
		Map.entry("Troubled Tortugans", 15401691),
		Map.entry("The Red Reef", 15434858),
		Map.entry("Prying Times", 15418341),
		Map.entry("Current Affairs", 15400402),
		Map.entry("Crab Quest", 15416484),
		Map.entry("Haunted Mine", 15423529),
		Map.entry("Shades of Mort'ton", 15292280),
		Map.entry("A Shell of a Friend", 15418709),
		Map.entry("Daddy's Home", 15430506),
		Map.entry("A Ruff Situation", 15437381),
		Map.entry("The Birds and the Wasps", 15437956),
		Map.entry("Misthalin Mystery", 15367068),
		Map.entry("The Corsair Curse", 15401520),
		Map.entry("Sleeping Giants", 15241064),
		Map.entry("Observatory Quest", 15437719),
		Map.entry("Scorpion Catcher", 15418532),
		Map.entry("Ratcatchers", 15430355),
		Map.entry("His Faithful Servants", 15167680),
		Map.entry("The Hand in the Sand", 15355846),
		Map.entry("Fishing Contest", 15421950),
		Map.entry("A Night at the Theatre", 15424739),
		Map.entry("Vampyre Slayer", 15422073), Map.entry("Sins of the Father", 15414134),
		Map.entry("A Taste of Hope", 15437472), Map.entry("Darkness of Hallowvale", 15419221),
		Map.entry("In Search of the Myreque", 15399379), Map.entry("In Aid of the Myreque", 15438095),
		Map.entry("Recruitment Drive", 15430309), Map.entry("Wanted!", 15430307),
		Map.entry("Temple of Ikov", 15363124), Map.entry("Demon Slayer", 15422068),
		Map.entry("Enter the Abyss", 15292255), Map.entry("Temple of the Eye", 15304735), Map.entry("Client of Kourend", 15384473),
		Map.entry("The Queen of Thieves", 15380705), Map.entry("The Depths of Despair", 15428000),
		Map.entry("The Ascent of Arceuus", 15366179), Map.entry("The Forsaken Tower", 15316647),
		Map.entry("Tale of the Righteous", 15402882), Map.entry("A Kingdom Divided", 15380978),
		Map.entry("Tree Gnome Village", 15351851), Map.entry("The Grand Tree", 15343831),
		Map.entry("Waterfall Quest", 15438234), Map.entry("The Eyes of Glouphrie", 15292355),
		Map.entry("Monkey Madness I", 15435446), Map.entry("A Porcine of Interest", 15367468),
		Map.entry("Children of the Sun", 15431140), Map.entry("Twilight's Promise", 15391672),
		Map.entry("Perilous Moons", 15422216), Map.entry("The Heart of Darkness", 15438225),
		Map.entry("Shadows of Custodia", 15391626), Map.entry("The Path of Glouphrie", 15374620),
		Map.entry("The Final Dawn", 15437928), Map.entry("Death on the Isle", 15375163),
		Map.entry("Meat and Greet", 15391667), Map.entry("Scrambled!", 15373706),
		Map.entry("The Ribbiting Tale of a Lily Pad Labour Dispute", 15270097),
		Map.entry("Druidic Ritual", 15405943), Map.entry("Jungle Potion", 15390159),
		Map.entry("Shilo Village", 15402098), Map.entry("One Small Favour", 15421826),
		Map.entry("The Restless Ghost", 15422071), Map.entry("Priest in Peril", 15430313),
		Map.entry("Nature Spirit", 15372142), Map.entry("Ghosts Ahoy", 15437252), Map.entry("Making History", 15423882),
		Map.entry("Learning the Ropes", 15432818), Map.entry("Doric's Quest", 15421947),
		Map.entry("Ernest the Chicken", 15422072), Map.entry("Goblin Diplomacy", 15422069),
		Map.entry("Romeo & Juliet", 15421921), Map.entry("Death Plateau", 15382205),
		Map.entry("Troll Stronghold", 15410562), Map.entry("Eadgar's Ruse", 15376618), Map.entry("Troll Romance", 15433956),
		Map.entry("Lost City", 15398217), Map.entry("Fairytale I - Growing Pains", 15432795),
		Map.entry("Fairytale II - Cure a Queen", 15372454), Map.entry("Plague City", 15421949),
		Map.entry("Biohazard", 15395681), Map.entry("Underground Pass", 15438179),
		Map.entry("Regicide", 15422372), Map.entry("Roving Elves", 15401434),
		Map.entry("Sheep Herder", 15422087), Map.entry("Big Chompy Bird Hunting", 15411096),
		Map.entry("Mourning's End Part I", 15432886), Map.entry("Mourning's End Part II", 15432887),
		Map.entry("Song of the Elves", 15386173));
	private static final Set<String> FORECAST = Set.of("A Porcine of Interest", "Perilous Moons",
		"Shadows of Custodia", "The Heart of Darkness", "The Path of Glouphrie", "X Marks the Spot");
	// These reviewed miniquest requirements were omitted by the reference parser.
	// The Desert Treasure and Restless Ghost links require progress to the relevant items.
	private static final Map<String, Integer> SUPPORTING_LINK_REVISIONS =
		Map.of("The General's Shadow", 15404136, "Curse of the Empty Lord", 15365488, "His Faithful Servants", 15167680,
			"Horror from the Deep", 15437798, "Scorpion Catcher", 15418532, "Ratcatchers", 15430355);
	private static final Map<String, List<String>> SUPPORTING_LINKS =
		Map.of("The General's Shadow", List.of("Curse of the Empty Lord", "Fight Arena"),
			"Curse of the Empty Lord", List.of("Desert Treasure I", "The Restless Ghost"),
			"His Faithful Servants", List.of("Priest in Peril"),
			"Horror from the Deep", List.of("Alfred Grimhand's Barcrawl"),
			"Scorpion Catcher", List.of("Alfred Grimhand's Barcrawl"),
			"Ratcatchers", List.of("The Giant Dwarf"));

	// The pinned extract misses some rewards with decimals, footnotes or additional text.
	// RuneLite observes whole XP. Forecast each fractional award at its lower whole-XP value.
	private static final Map<String, Map<String, Integer>> REVIEWED_FIXED_XP = Map.of(
		"Desert Treasure I", Map.of("magic", 20006),
		"Horror from the Deep", Map.of("magic", 4662, "ranged", 4662, "strength", 4662),
		"Recruitment Drive", Map.of("agility", 1000, "herblore", 1000, "prayer", 1000),
		"Sheep Shearer", Map.of("crafting", 150),
		"Shilo Village", Map.of("crafting", 3875),
		"The Fremennik Trials", Map.of("agility", 2812, "attack", 2812, "crafting", 2812, "defence", 2812,
			"fishing", 2812, "fletching", 2812, "hitpoints", 2812, "strength", 2812, "thieving", 2812, "woodcutting", 2812));

	@Test
	void auditsCapeAndSupportingContentAgainstThePinnedReference() throws Exception
	{
		var catalogue = new LinkedHashMap<String, JsonObject>();
		for (var entry : read(REFERENCE.resolve("wiki-index.json")).getAsJsonObject().getAsJsonArray("entries"))
		{
			var quest = entry.getAsJsonObject();
			catalogue.put(quest.get("name").getAsString(), quest);
		}
		var windowsStops = new LinkedHashMap<String, Integer>();
		for (var entry : read(REFERENCE.resolve("routes.json")).getAsJsonArray())
		{
			var route = entry.getAsJsonObject();
			windowsStops.put(route.get("name").getAsString(), stringsOrEmpty(route, "stops").size());
		}
		var guidesById = Arrays.stream(QuestHelperQuest.values()).map(QuestHelperQuest::getId)
			.filter(id -> id != -1).collect(Collectors.toSet());
		var guidesByName = Arrays.stream(QuestHelperQuest.values()).map(CatalogueCoverageTest::referenceName)
			.collect(Collectors.toSet());
		var javaStops = Arrays.stream(LumbridgeTrip.Stop.values()).collect(Collectors.groupingBy(stop ->
			referenceName(stop.quest),
			Collectors.counting()));
		var javaPointClaims = new LinkedHashMap<String, Integer>();
		var ordered = LumbridgeTrip.Stop.values();
		for (int index = 0; index < ordered.length; index++)
		{
			var stop = ordered[index];
			assertEquals(index, stop.ordinal());
			assertSame(stop, LumbridgeTrip.Stop.valueOf(stop.name()));
			int predictedPoints = RegionalRoute.questPointsAt(stop);
			if (predictedPoints > 0)
			{
				String name = referenceName(stop.quest);
				assertEquals(catalogue.get(name).getAsJsonObject("facts").get("quest_points").getAsInt(),
					predictedPoints, () -> "Review the scheduled point award at " + stop);
				// Alternate hand-ins can award the same quest points. Chapters have independent reference rows.
				javaPointClaims.put(name, predictedPoints);
			}
		}

		var needed = new LinkedHashSet<String>();
		catalogue.forEach((name, quest) -> {
			if (quest.get("cape").getAsBoolean() || quest.has("parent") && !quest.get("parent").isJsonNull())
			{
				needed.add(name);
			}
		});
		var unresolved = new ArrayList<String>();
		var queue = new ArrayList<>(needed);
		for (int index = 0; index < queue.size(); index++)
		{
			String name = queue.get(index);
			var quest = catalogue.get(name);
			for (var link : prerequisites(name, quest))
			{
				String prerequisite = link.getAsString();
				if (!catalogue.containsKey(prerequisite))
				{
					unresolved.add(name + " → " + prerequisite);
				}
				else if (needed.add(prerequisite))
				{
					queue.add(prerequisite);
				}
			}
		}

		int cape = 0;
		int referenceCapePoints = 0;
		int plannedCapePoints = 0;
		var missing = new ArrayList<String>();
		var drift = new ArrayList<String>();
		var missingCapeCheckpoints = new ArrayList<String>();
		var missingSupportingCheckpoints = new ArrayList<String>();
		var unmodelledPointAwards = new ArrayList<String>();
		var fixedRewardDifferences = new ArrayList<String>();
		var declaredPrerequisites = new TreeMap<String, Set<String>>();
		RegionalRoute.declaredPrerequisites().forEach((quest, stops) -> addPrerequisiteSources(declaredPrerequisites, quest, stops));
		RegionalRoute.checkpointAccessPrerequisites().forEach((stop, sources) -> addPrerequisiteSources(declaredPrerequisites, stop.quest, sources));
		addPrerequisiteSources(declaredPrerequisites, Stop.KOUREND_START.quest, Set.of(KourendRoute.TREASURE_HAND_IN));
		addPrerequisiteSources(declaredPrerequisites, Stop.MM_START.quest,
			Set.of(GnomeRoute.GRAND_TREE_HAND_IN, GnomeRoute.TREE_VILLAGE_HAND_IN));
		addPrerequisiteSources(declaredPrerequisites, Stop.EYES_START.quest, Set.of(GnomeRoute.GRAND_TREE_HAND_IN));
		HouseRoute.quests().forEach(quest -> addPrerequisiteSources(declaredPrerequisites, quest, Set.of(HouseRoute.CLIENT_HAND_IN)));
		addPrerequisiteSources(declaredPrerequisites, Stop.DIV_FINISH.quest, KingdomRoute.prerequisiteStops());
		addPrerequisiteSources(declaredPrerequisites, Stop.ABYSS_RETURN.quest, Set.of(RunecraftRoute.MYSTERIES_HAND_IN));
		addPrerequisiteSources(declaredPrerequisites, Stop.TEMPLE_START.quest, Set.of(RunecraftRoute.ABYSS_HAND_IN));
		declaredPrerequisites.put("Recipe for Disaster", Set.of(referenceName(Stop.RFD_F_FINISH.quest)));
		var prerequisiteDifferences = new ArrayList<String>();
		var javaFixedRewards = new LinkedHashMap<String, Map<Skill, Integer>>();
		RegionalRoute.completionRewards().forEach((quest, reward) -> {
			String name = referenceName(quest);
			var alternative = javaFixedRewards.putIfAbsent(name, reward);
			if (alternative != null) assertEquals(alternative, reward, () -> "Conflicting fixed rewards for " + name);
		});
		var plannedEntries = new LinkedHashSet<>(javaStops.keySet());
		var replays = namedReplayEvidence();
		assertTrue(needed.containsAll(replays.keySet()), "Replay evidence must resolve to a Cape or supporting entry.");
		var csv = new ArrayList<String>();
		csv.add("Quest,Scope,Reference revision,Embedded guide,Java checkpoints,Windows checkpoints,"
			+ "Java quest point claim,Java fixed completion XP,Reference fixed completion XP,"
			+ "Java requirement and reward review,Java replay evidence,Reference prerequisite links,Java prerequisite source quests");
		for (String name : needed.stream().sorted().collect(Collectors.toList()))
		{
			var quest = catalogue.get(name);
			var id = quest.get("rune_lite_id");
			boolean guided = id != null && !id.isJsonNull() && guidesById.contains(id.getAsInt())
				|| guidesByName.contains(name);
			boolean mandatory = quest.get("cape").getAsBoolean();
			if (mandatory)
			{
				cape++;
				if (!guided)
				{
					missing.add(name);
				}
			}
			long checkpoints = javaStops.getOrDefault(name, 0L);
			// Parent quests are covered by their chapters. Keep their checkpoint counts in the chapter rows.
			var chapters = catalogue.values().stream().filter(entry -> entry.has("parent") && !entry.get("parent").isJsonNull()
				&& name.equals(entry.get("parent").getAsString())).collect(Collectors.toList());
			boolean plannedChapters = !chapters.isEmpty() && chapters.stream()
				.allMatch(entry -> javaStops.getOrDefault(entry.get("name").getAsString(), 0L) > 0);
			if (plannedChapters) plannedEntries.add(name);
			int revision = quest.get("revision").getAsInt();
			if (mandatory && checkpoints == 0 && !plannedChapters)
			{
				missingCapeCheckpoints.add(name);
			}
			if (!mandatory && checkpoints == 0)
			{
				missingSupportingCheckpoints.add(name);
			}
			var points = quest.getAsJsonObject("facts").get("quest_points");
			int expectedPoints = points == null || points.isJsonNull() ? 0 : points.getAsInt();
			int claimedPoints = plannedChapters ? chapters.stream().mapToInt(entry ->
				javaPointClaims.getOrDefault(entry.get("name").getAsString(), 0)).sum()
				: javaPointClaims.getOrDefault(name, 0);
			if (claimedPoints != expectedPoints)
			{
				unmodelledPointAwards.add(name + " (" + claimedPoints + " of " + expectedPoints + " QP)");
			}
			if (mandatory)
			{
				referenceCapePoints += expectedPoints;
				plannedCapePoints += claimedPoints;
			}
			boolean reviewed = REVIEWED_REVISIONS.containsKey(name);
			if (reviewed && REVIEWED_REVISIONS.get(name) != revision)
			{
				drift.add(name + " revision " + revision);
			}
			if (SUPPORTING_LINK_REVISIONS.containsKey(name) && SUPPORTING_LINK_REVISIONS.get(name) != revision)
			{
				drift.add(name + " prerequisite links at revision " + revision);
			}
			var referencePrerequisites = prerequisites(name, quest);
			var directPrerequisites = declaredPrerequisites.get(name);
			if (directPrerequisites != null || referencePrerequisites.size() != 0)
			{
				var reachable = prerequisiteClosure(name, declaredPrerequisites);
				assertTrue(!reachable.contains(name), () -> "Cycle in declared quest prerequisites for " + name);
				var unrepresented = new TreeSet<String>();
				referencePrerequisites.forEach(prerequisite -> {
					if (!reachable.contains(prerequisite.getAsString())) unrepresented.add(prerequisite.getAsString());
				});
				if (!unrepresented.isEmpty())
					prerequisiteDifferences.add(name + " · absent from declared prerequisite graph " + unrepresented);
			}
			var expectedXp = referenceFixedRewards(name, quest);
			var plannedXp = namedRewards(javaFixedRewards.getOrDefault(name, Map.of()));
			if (!plannedXp.equals(expectedXp))
			{
				fixedRewardDifferences.add(name + " · Java " + plannedXp + " · reference " + expectedXp);
			}
			csv.add(String.join(",", cell(name), mandatory ? "Cape" : "Supporting", Integer.toString(revision),
				guided ? "Yes" : "Missing", Long.toString(checkpoints), Integer.toString(windowsStops.getOrDefault(name, 0)),
				Integer.toString(claimedPoints), cell(plannedXp.toString()), cell(expectedXp.toString()),
				reviewed ? "Pinned reference" : FORECAST.contains(name) ? "Slayer forecast subset" : "Pending",
				cell(replays.containsKey(name) ? String.join("; ", replays.get(name))
					: plannedChapters ? "See chapter rows" : "See verification.md for checkpoint evidence"),
				cell(referencePrerequisites.toString()), cell(directPrerequisites == null ? "" : directPrerequisites.toString())));
		}
		Path report = Path.of("build", "reports", "cape-coverage");
		Files.createDirectories(report);
		Files.write(report.resolve("matrix.csv"), csv);
		Files.write(report.resolve("fixed-xp-differences.txt"), fixedRewardDifferences);
		Files.write(report.resolve("prerequisite-differences.txt"), prerequisiteDifferences);
		Files.write(report.resolve("summary.txt"), List.of("Cape entries: " + cape, "Supporting entries: " + (needed.size() - cape),
			"Entries with named replay evidence: " + replays.size(),
			"Missing Cape guides: " + missing, "Unresolved reference prerequisite links: " + unresolved,
			"Cape entries without Java checkpoints: " + missingCapeCheckpoints.size(),
			"Missing Cape checkpoints: " + missingCapeCheckpoints,
			"Supporting entries without Java checkpoints: " + missingSupportingCheckpoints, "Reviewed reference drift: " + drift,
			"Cape quest points with claim checkpoints: " + plannedCapePoints + " of " + referenceCapePoints,
			"Quest point rewards without Java claim checkpoints: " + unmodelledPointAwards,
			"Fixed completion XP entries with reviewed reference additions: " + new TreeSet<>(REVIEWED_FIXED_XP.keySet()),
			"Fixed completion XP entries with differences: " + fixedRewardDifferences.size(),
			"Entries with prerequisite links outside the planner graph: " + prerequisiteDifferences.size()));
		assertEquals(192, cape, "Reference membership changed. Review the Cape list and coverage claims.");
		assertTrue(missing.isEmpty(), "Every Cape entry needs an embedded guide.");
		assertTrue(unresolved.isEmpty(), () -> "Resolve prerequisite links: " + unresolved);
		assertTrue(missingCapeCheckpoints.isEmpty(), () -> "Missing Cape checkpoints: " + missingCapeCheckpoints);
		assertTrue(missingSupportingCheckpoints.isEmpty(), () -> "Missing supporting checkpoints: " + missingSupportingCheckpoints);
		assertEquals(Set.copyOf(REVIEWED_REVISIONS.keySet()), plannedEntries, "New checkpoints need a pinned review.");
		assertTrue(drift.isEmpty(), () -> "Review updated rules or rewards: " + drift);
		assertTrue(unmodelledPointAwards.isEmpty(), () -> "Review and model missing quest point awards: " + unmodelledPointAwards);
		assertTrue(fixedRewardDifferences.isEmpty(), () -> "Review mismatched fixed rewards: " + fixedRewardDifferences);
		assertTrue(prerequisiteDifferences.isEmpty(), () -> "Review prerequisite links outside the planner graph: " + prerequisiteDifferences);
	}

	private static Map<String, List<String>> namedReplayEvidence()
	{
		var evidence = new LinkedHashMap<String, List<String>>();
		recordReplay(evidence, EarlyCapeReplayTest.class, "opening to completion",
			QuestHelperQuest.COOKS_ASSISTANT, QuestHelperQuest.SHEEP_SHEARER, QuestHelperQuest.RUNE_MYSTERIES,
			QuestHelperQuest.THE_RESTLESS_GHOST, QuestHelperQuest.IMP_CATCHER, QuestHelperQuest.X_MARKS_THE_SPOT,
			QuestHelperQuest.CLIENT_OF_KOUREND, QuestHelperQuest.THE_FORSAKEN_TOWER, QuestHelperQuest.FISHING_CONTEST,
			QuestHelperQuest.DWARF_CANNON, QuestHelperQuest.DRUIDIC_RITUAL, QuestHelperQuest.JUNGLE_POTION,
			QuestHelperQuest.MURDER_MYSTERY, QuestHelperQuest.OBSERVATORY_QUEST, QuestHelperQuest.SHILO_VILLAGE,
			QuestHelperQuest.PRIEST_IN_PERIL, QuestHelperQuest.NATURE_SPIRIT, QuestHelperQuest.GERTRUDES_CAT,
			QuestHelperQuest.RECIPE_FOR_DISASTER_START, QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF,
			QuestHelperQuest.GOBLIN_DIPLOMACY, QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE,
			QuestHelperQuest.PIRATES_TREASURE, QuestHelperQuest.GHOSTS_AHOY, QuestHelperQuest.MAKING_HISTORY,
			QuestHelperQuest.MISTHALIN_MYSTERY, QuestHelperQuest.PLAGUE_CITY, QuestHelperQuest.DORICS_QUEST,
			QuestHelperQuest.HAZEEL_CULT, QuestHelperQuest.BIOHAZARD, QuestHelperQuest.THE_LOST_TRIBE,
			QuestHelperQuest.FIGHT_ARENA, QuestHelperQuest.THE_QUEEN_OF_THIEVES, QuestHelperQuest.DEATH_TO_THE_DORGESHUUN,
			QuestHelperQuest.MERLINS_CRYSTAL, QuestHelperQuest.HOLY_GRAIL, QuestHelperQuest.BLACK_KNIGHTS_FORTRESS,
			QuestHelperQuest.RECRUITMENT_DRIVE, QuestHelperQuest.THE_DIG_SITE, QuestHelperQuest.THE_KNIGHTS_SWORD,
			QuestHelperQuest.ELEMENTAL_WORKSHOP_I, QuestHelperQuest.BELOW_ICE_MOUNTAIN, QuestHelperQuest.PANDEMONIUM,
			QuestHelperQuest.MONKS_FRIEND, QuestHelperQuest.CLOCK_TOWER, QuestHelperQuest.TRIBAL_TOTEM,
			QuestHelperQuest.ERNEST_THE_CHICKEN, QuestHelperQuest.WITCHS_HOUSE, QuestHelperQuest.CHILDREN_OF_THE_SUN,
			QuestHelperQuest.TWILIGHTS_PROMISE, QuestHelperQuest.ENTER_THE_ABYSS, QuestHelperQuest.TEMPLE_OF_THE_EYE,
			QuestHelperQuest.A_PORCINE_OF_INTEREST, QuestHelperQuest.DEATH_PLATEAU, QuestHelperQuest.TROLL_STRONGHOLD,
			QuestHelperQuest.ROMEO__JULIET, QuestHelperQuest.THE_GOLEM, QuestHelperQuest.DEMON_SLAYER,
			QuestHelperQuest.SHADOW_OF_THE_STORM, QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE,
			QuestHelperQuest.SHADES_OF_MORTTON, QuestHelperQuest.EADGARS_RUSE, QuestHelperQuest.ELEMENTAL_WORKSHOP_II,
			QuestHelperQuest.WATERFALL_QUEST);
		recordReplay(evidence, MidCapeReplayTest.class, "opening to completion",
			QuestHelperQuest.DRAGON_SLAYER_II, QuestHelperQuest.ENTER_THE_ABYSS, QuestHelperQuest.TEMPLE_OF_THE_EYE,
			QuestHelperQuest.THE_GARDEN_OF_DEATH, QuestHelperQuest.THE_TOURIST_TRAP, QuestHelperQuest.TEMPLE_OF_IKOV,
			QuestHelperQuest.DESERT_TREASURE, QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, QuestHelperQuest.THE_GENERALS_SHADOW,
			QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, QuestHelperQuest.HORROR_FROM_THE_DEEP,
			QuestHelperQuest.HIS_FAITHFUL_SERVANTS, QuestHelperQuest.DORICS_QUEST, QuestHelperQuest.RECRUITMENT_DRIVE,
			QuestHelperQuest.THE_LOST_TRIBE, QuestHelperQuest.WANTED, QuestHelperQuest.DEVIOUS_MINDS, QuestHelperQuest.HAZEEL_CULT,
			QuestHelperQuest.THE_FEUD, QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, QuestHelperQuest.COLD_WAR,
			QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, QuestHelperQuest.SECRETS_OF_THE_NORTH, QuestHelperQuest.DESERT_TREASURE_II,
			QuestHelperQuest.TEARS_OF_GUTHIX, QuestHelperQuest.THE_HAND_IN_THE_SAND, QuestHelperQuest.WHAT_LIES_BELOW,
			QuestHelperQuest.DEFENDER_OF_VARROCK);
		recordReplay(evidence, MidCapeReplayTest.class, "hand-in and reward lamp", QuestHelperQuest.DREAM_MENTOR);
		recordReplay(evidence, MidCapeReplayTest.class, "opening to completion", QuestHelperQuest.WHILE_GUTHIX_SLEEPS,
			QuestHelperQuest.THE_CURSE_OF_ARRAV, QuestHelperQuest.CONTACT, QuestHelperQuest.BENEATH_CURSED_SANDS,
			QuestHelperQuest.ROVING_ELVES, QuestHelperQuest.MOURNINGS_END_PART_I);
		recordReplay(evidence, MidCapeReplayTest.class, "focused opening to completion",
			QuestHelperQuest.TROLL_ROMANCE, QuestHelperQuest.MOURNINGS_END_PART_II, QuestHelperQuest.A_KINGDOM_DIVIDED);
		recordReplay(evidence, EarlyCapeReplayTest.class, "focused opening to completion",
			QuestHelperQuest.TREE_GNOME_VILLAGE, QuestHelperQuest.THE_GRAND_TREE, QuestHelperQuest.PERILOUS_MOON,
			QuestHelperQuest.THE_HEART_OF_DARKNESS, QuestHelperQuest.THE_FINAL_DAWN, QuestHelperQuest.MEAT_AND_GREET,
			QuestHelperQuest.LUNAR_DIPLOMACY, QuestHelperQuest.DREAM_MENTOR, QuestHelperQuest.SCRAMBLED,
			QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, QuestHelperQuest.EAGLES_PEAK,
			QuestHelperQuest.AT_FIRST_LIGHT, QuestHelperQuest.THRONE_OF_MISCELLANIA, QuestHelperQuest.ROYAL_TROUBLE,
			QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, QuestHelperQuest.WITCHS_POTION, QuestHelperQuest.SHADOWS_OF_CUSTODIA,
			QuestHelperQuest.THE_IDES_OF_MILK, QuestHelperQuest.ENLIGHTENED_JOURNEY, QuestHelperQuest.THE_WRITINGS_ON_THE_WALL,
			QuestHelperQuest.A_SOULS_BANE, QuestHelperQuest.SLEEPING_GIANTS, QuestHelperQuest.VAMPYRE_SLAYER,
			QuestHelperQuest.RAG_AND_BONE_MAN_II, QuestHelperQuest.RAG_AND_BONE_MAN_III, QuestHelperQuest.SKIPPY_AND_THE_MOGRES,
			QuestHelperQuest.MONKEY_MADNESS_II, QuestHelperQuest.PRINCE_ALI_RESCUE, QuestHelperQuest.ICTHLARINS_LITTLE_HELPER,
			QuestHelperQuest.A_TAIL_OF_TWO_CATS, QuestHelperQuest.ANIMAL_MAGNETISM);
		recordReplay(evidence, EarlyCapeReplayTest.class, "focused opening to completion",
			QuestHelperQuest.MONKEY_MADNESS_I, QuestHelperQuest.SEA_SLUG, QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG,
			QuestHelperQuest.BONE_VOYAGE, QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, QuestHelperQuest.THE_SLUG_MENACE,
			QuestHelperQuest.DRAGON_SLAYER_I, QuestHelperQuest.LOST_CITY, QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS,
			QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, QuestHelperQuest.THE_TOURIST_TRAP, QuestHelperQuest.THE_FREMENNIK_TRIALS);
		recordReplay(evidence, EarlyCapeReplayTest.class, "opening to completion",
			QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, QuestHelperQuest.CREATURE_OF_FENKENSTRAIN,
			QuestHelperQuest.GARDEN_OF_TRANQUILLITY, QuestHelperQuest.GRIM_TALES, QuestHelperQuest.TAI_BWO_WANNAI_TRIO,
			QuestHelperQuest.HEROES_QUEST, QuestHelperQuest.LEGENDS_QUEST, QuestHelperQuest.TOWER_OF_LIFE,
			QuestHelperQuest.RAG_AND_BONE_MAN_I, QuestHelperQuest.SPIRITS_OF_THE_ELID, QuestHelperQuest.A_RUFF_SITUATION,
			QuestHelperQuest.A_SHELL_OF_A_FRIEND, QuestHelperQuest.WATCHTOWER, QuestHelperQuest.ENAKHRAS_LAMENT,
			QuestHelperQuest.HAUNTED_MINE, QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, QuestHelperQuest.IN_AID_OF_THE_MYREQUE,
			QuestHelperQuest.DARKNESS_OF_HALLOWVALE, QuestHelperQuest.A_TASTE_OF_HOPE, QuestHelperQuest.ONE_SMALL_FAVOUR,
			QuestHelperQuest.MOUNTAIN_DAUGHTER);
		recordReplay(evidence, EarlyCapeReplayTest.class, "focused opening to completion",
			QuestHelperQuest.DADDYS_HOME, QuestHelperQuest.THE_EYES_OF_GLOUPHRIE, QuestHelperQuest.SHEEP_HERDER,
			QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, QuestHelperQuest.UNDERGROUND_PASS, QuestHelperQuest.FAMILY_CREST,
			QuestHelperQuest.THE_CORSAIR_CURSE, QuestHelperQuest.BETWEEN_A_ROCK, QuestHelperQuest.THE_GIANT_DWARF,
			QuestHelperQuest.FORGETTABLE_TALE, QuestHelperQuest.TROLL_ROMANCE);
		recordReplay(evidence, MidCapeReplayTest.class, "focused opening to completion",
			QuestHelperQuest.SONG_OF_THE_ELVES, QuestHelperQuest.THE_FREMENNIK_ISLES, QuestHelperQuest.THE_FREMENNIK_EXILES,
			QuestHelperQuest.OLAFS_QUEST, QuestHelperQuest.PANDEMONIUM, QuestHelperQuest.PRYING_TIMES,
			QuestHelperQuest.CURRENT_AFFAIRS, QuestHelperQuest.CRAB_QUEST, QuestHelperQuest.TROUBLED_TORTUGANS,
			QuestHelperQuest.THE_RED_REEF, QuestHelperQuest.FALLEN_FROM_GRACE, QuestHelperQuest.THE_GRAVEYARD);
		recordReplay(evidence, EarlyCapeReplayTest.class, "linked opening to completion", QuestHelperQuest.SWAN_SONG);
		recordReplay(evidence, EarlyCapeReplayTest.class, "linked opening to completion",
			QuestHelperQuest.A_NEW_LEAF, QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, QuestHelperQuest.DEATH_ON_THE_ISLE,
			QuestHelperQuest.RATCATCHERS, QuestHelperQuest.REGICIDE, QuestHelperQuest.SCORPION_CATCHER,
			QuestHelperQuest.SINS_OF_THE_FATHER, QuestHelperQuest.THE_BLOOD_MOON_RISES, QuestHelperQuest.THE_PATH_OF_GLOUPHRIE);
		recordReplay(evidence, TutorialRouteTest.class, "lesson state and mainland handoff", QuestHelperQuest.LEARNING_THE_ROPES);
		recordReplay(evidence, MidCapeReplayTest.class, "opening to completion",
			QuestHelperQuest.KINGS_RANSOM, QuestHelperQuest.ZOGRE_FLESH_EATERS, QuestHelperQuest.RUM_DEAL, QuestHelperQuest.CABIN_FEVER,
			QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE);
		recordReplay(evidence, MidCapeReplayTest.class, "linked opening to completion",
			QuestHelperQuest.SEA_SLUG, QuestHelperQuest.THE_SLUG_MENACE, QuestHelperQuest.LAND_OF_THE_GOBLINS,
			QuestHelperQuest.THE_QUEEN_OF_THIEVES, QuestHelperQuest.THE_DEPTHS_OF_DESPAIR,
			QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, QuestHelperQuest.TALE_OF_THE_RIGHTEOUS,
			QuestHelperQuest.ELEMENTAL_WORKSHOP_I, QuestHelperQuest.ELEMENTAL_WORKSHOP_II);
		recordReplay(evidence, MidCapeReplayTest.class, "focused opening to completion",
			QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, QuestHelperQuest.ANOTHER_SLICE_OF_HAM, QuestHelperQuest.COOKS_ASSISTANT,
			QuestHelperQuest.RECIPE_FOR_DISASTER_START, QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE,
			QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE,
			QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, QuestHelperQuest.FISHING_CONTEST,
			QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE,
			QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR);
		recordReplay(evidence, CapeRouteReplayTest.class, "remaining steps through completion",
			QuestHelperQuest.THE_CORSAIR_CURSE, QuestHelperQuest.SHEEP_SHEARER, QuestHelperQuest.IMP_CATCHER);
		recordReplay(evidence, GettingAheadReplayTest.class, "opening to completion", QuestHelperQuest.GETTING_AHEAD);
		recordReplay(evidence, CrabQuestReplayTest.class, "voyage to completion", QuestHelperQuest.CRAB_QUEST);
		recordReplay(evidence, TroubledTortugansReplayTest.class, "opening to completion", QuestHelperQuest.TROUBLED_TORTUGANS);
		recordReplay(evidence, RedReefReplayTest.class, "opening to completion", QuestHelperQuest.THE_RED_REEF);
		recordReplay(evidence, PryingTimesReplayTest.class, "cargo to completion", QuestHelperQuest.PRYING_TIMES);
		recordReplay(evidence, CurrentAffairsReplayTest.class, "voyage to completion", QuestHelperQuest.CURRENT_AFFAIRS);
		return evidence;
	}

	private static void recordReplay(Map<String, List<String>> evidence, Class<?> suite, String scope, QuestHelperQuest... quests)
	{
		for (var quest : quests)
			evidence.computeIfAbsent(referenceName(quest), name -> new ArrayList<>()).add(suite.getSimpleName() + " (" + scope + ")");
	}

	private static Set<String> prerequisiteClosure(String name, Map<String, Set<String>> declared)
	{
		var reachable = new TreeSet<String>();
		var pending = new ArrayList<>(declared.getOrDefault(name, Set.of()));
		for (int index = 0; index < pending.size(); index++)
		{
			String prerequisite = pending.get(index);
			if (reachable.add(prerequisite)) pending.addAll(declared.getOrDefault(prerequisite, Set.of()));
		}
		return reachable;
	}

	private static void addPrerequisiteSources(Map<String, Set<String>> declared, QuestHelperQuest quest, Set<Stop> stops)
	{
		var prerequisites = declared.computeIfAbsent(referenceName(quest), name -> new TreeSet<>());
		stops.forEach(stop -> prerequisites.add(referenceName(stop.quest)));
	}

	static Map<String, Integer> referenceFixedRewards(String name, JsonObject quest)
	{
		var rewards = new TreeMap<String, Integer>();
		for (var entry : stringsOrEmpty(quest.getAsJsonObject("facts"), "fixed_rewards"))
		{
			var reward = entry.getAsJsonObject();
			rewards.merge(reward.get("skill").getAsString().toLowerCase(Locale.ROOT), reward.get("xp").getAsInt(), Integer::sum);
		}
		REVIEWED_FIXED_XP.getOrDefault(name, Map.of()).forEach(rewards::putIfAbsent);
		return rewards;
	}

	private static Map<String, Integer> namedRewards(Map<Skill, Integer> reward)
	{
		var rewards = new TreeMap<String, Integer>();
		reward.forEach((skill, xp) -> rewards.put(skill.getName().toLowerCase(Locale.ROOT), xp));
		return rewards;
	}

	private static JsonArray prerequisites(String name, JsonObject quest)
	{
		var facts = quest.has("facts") && quest.get("facts").isJsonObject()
			? quest.getAsJsonObject("facts") : new JsonObject();
		var links = new LinkedHashSet<String>();
		stringsOrEmpty(facts, "prerequisites").forEach(link -> links.add(link.getAsString()));
		links.addAll(SUPPORTING_LINKS.getOrDefault(name, List.of()));
		var result = new JsonArray();
		links.forEach(result::add);
		return result;
	}

	static String referenceName(QuestHelperQuest quest)
	{
		switch (quest)
		{
			case RECIPE_FOR_DISASTER_START: return "Recipe for Disaster/Another Cook's Quest";
			case RECIPE_FOR_DISASTER_DWARF: return "Recipe for Disaster/Freeing the Mountain Dwarf";
			case RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE: return "Recipe for Disaster/Freeing the Goblin generals";
			case RECIPE_FOR_DISASTER_PIRATE_PETE: return "Recipe for Disaster/Freeing Pirate Pete";
			case RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE: return "Recipe for Disaster/Freeing the Lumbridge Guide";
			case RECIPE_FOR_DISASTER_EVIL_DAVE: return "Recipe for Disaster/Freeing Evil Dave";
			case RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR: return "Recipe for Disaster/Freeing King Awowogei";
			case RECIPE_FOR_DISASTER_SIR_AMIK_VARZE: return "Recipe for Disaster/Freeing Sir Amik Varze";
			case RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE: return "Recipe for Disaster/Freeing Skrach Uglogwee";
			case RECIPE_FOR_DISASTER_FINALE: return "Recipe for Disaster/Defeating the Culinaromancer";
			case SHIELD_OF_ARRAV_PHOENIX_GANG: return "Shield of Arrav";
			default: return quest.getName();
		}
	}

	private static com.google.gson.JsonElement read(Path path) throws Exception
	{
		try (var reader = Files.newBufferedReader(path))
		{
			return new JsonParser().parse(reader);
		}
	}

	private static JsonArray stringsOrEmpty(JsonObject object, String name)
	{
		return object.has(name) && object.get(name).isJsonArray() ? object.getAsJsonArray(name) : new JsonArray();
	}

	private static String cell(String value)
	{
		return "\"" + value.replace("\"", "\"\"") + "\"";
	}
}
