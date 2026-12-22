package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.collections.KeyringCollection;
import com.questhelper.helpers.quests.demonslayer.DemonSlayer;
import com.questhelper.helpers.quests.templeofikov.TempleOfIkov;
import com.questhelper.helpers.quests.akingdomdivided.AKingdomDivided;
import com.questhelper.helpers.quests.makinghistory.MakingHistory;
import com.questhelper.helpers.quests.monkeymadnessi.MonkeyMadnessI;
import com.questhelper.helpers.quests.murdermystery.MurderMystery;
import com.questhelper.helpers.quests.mountaindaughter.MountainDaughter;
import com.questhelper.helpers.quests.heroesquest.HeroesQuest;
import com.questhelper.helpers.quests.legendsquest.LegendsQuest;
import com.questhelper.helpers.quests.dragonslayerii.DragonSlayerII;
import com.questhelper.helpers.quests.deserttreasureii.DesertTreasureII;
import com.questhelper.helpers.miniquests.alfredgrimhandsbarcrawl.AlfredGrimhandsBarcrawl;
import com.questhelper.helpers.quests.deserttreasure.DesertTreasure;
import com.questhelper.helpers.miniquests.thegeneralsshadow.TheGeneralsShadow;
import com.questhelper.helpers.quests.hazeelcult.HazeelCult;
import com.questhelper.helpers.miniquests.hisfaithfulservants.HisFaithfulServants;
import com.questhelper.helpers.quests.hazeelcult.HazeelValves;
import com.questhelper.helpers.quests.gardenoftranquility.GardenOfTranquillity;
import com.questhelper.helpers.quests.belowicemountain.BelowIceMountain;
import com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials;
import com.questhelper.helpers.quests.thefremennikisles.TheFremennikIsles;
import com.questhelper.helpers.quests.thefremennikexiles.TheFremennikExiles;
import com.questhelper.helpers.quests.olafsquest.OlafsQuest;
import com.questhelper.helpers.quests.thegraveyard.TheGraveyard;
import com.questhelper.helpers.quests.princealirescue.PrinceAliRescue;
import com.questhelper.helpers.quests.contact.Contact;
import com.questhelper.helpers.quests.beneathcursedsands.BeneathCursedSands;
import com.questhelper.helpers.quests.spiritsoftheelid.SpiritsOfTheElid;
import com.questhelper.helpers.quests.enlightenedjourney.EnlightenedJourney;
import com.questhelper.helpers.quests.watchtower.Watchtower;
import com.questhelper.helpers.quests.monkeymadnessii.MonkeyMadnessII;
import com.questhelper.helpers.quests.eaglespeak.EaglesPeak;
import com.questhelper.helpers.quests.clocktower.ClockTower;
import com.questhelper.helpers.quests.theslugmenace.TheSlugMenace;
import com.questhelper.steps.tools.QuestPerspective;
import com.questhelper.helpers.quests.atfirstlight.AtFirstLight;
import com.questhelper.helpers.quests.elementalworkshopi.ElementalWorkshopI;
import com.questhelper.helpers.quests.elementalworkshopii.ElementalWorkshopII;
import com.questhelper.helpers.quests.cooksassistant.CooksAssistant;
import com.questhelper.helpers.quests.clientofkourend.ClientOfKourend;
import com.questhelper.managers.QuestManager;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.questinfo.QuestVarPlayer;
import com.questhelper.steps.DetailedQuestStep;
import com.questweaver.planner.TripPresentation.*;
import com.questhelper.helpers.quests.ragandboneman.RagAndBoneManI;
import com.questhelper.helpers.quests.ragandboneman.RagAndBoneManII;
import com.questhelper.helpers.quests.ragandboneman.RagBoneState;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import net.runelite.client.util.Filepath;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Text;

/** Client-thread adapter. A selected Quest Helper owns its own steps, conditions and map points. */
@Slf4j
public final class TripController
{
	private final Client client;
	private final ClientThread thread;
	private final ConfigManager config;
	private final QuestManager guides;
	private final LocalTripStore store;
	private final TripPanel panel;
	private final TripRouteSearch routeSearch;

	private String profile;
	private TripPreferences preferences;
	private QuestHelper ownedGuide;
	private Stop ownedStop;
	private Stop tutorialStop;
	private List<Stop> stops = List.of();
	private List<TripSupplies.Stack> observedBank;
	private boolean capeBankChecked;
	private boolean capeOwned;
	private boolean capePending;
	private boolean skillGatePending;
	private boolean enteredWithCookInProgress;
	private boolean checkedCookThisSession;
	private boolean needsCookConfirmation;
	private boolean waitingForCookInventory;
	private long firstPolishedBones;
	private long secondPolishedBones;
	private boolean saveFailed;
	private List<String> bankAdvice = List.of();
	private List<String> inGameAdvice = List.of();

	public TripController(Client client, ClientThread thread, ConfigManager config, QuestManager guides, Filepath tripDirectory)
	{
		this(client, thread, config, guides,
			new LocalTripStore(tripDirectory),
			new TripRouteSearch(java.util.concurrent.ForkJoinPool.commonPool()));
	}

	TripController(Client client, ClientThread thread, ConfigManager config, QuestManager guides, LocalTripStore store)
	{
		this(client, thread, config, guides, store, null);
	}

	TripController(Client client, ClientThread thread, ConfigManager config, QuestManager guides, LocalTripStore store,
		TripRouteSearch routeSearch)
	{
		this.client = client;
		this.thread = thread;
		this.config = config;
		this.guides = guides;
		this.store = store;
		this.routeSearch = routeSearch;
		panel = new TripPanel(this);
	}

	public TripPanel panel()
	{
		return panel;
	}

	public void clearSession(String message)
	{
		if (routeSearch != null) routeSearch.clear();
		releaseGuide();
		profile = null;
		preferences = null;
		observedBank = null;
		capeBankChecked = false;
		capeOwned = false;
		capePending = false;
		skillGatePending = false;
		bankAdvice = List.of();
		inGameAdvice = List.of();
		checkedCookThisSession = false;
		needsCookConfirmation = false;
		waitingForCookInventory = false;
		firstPolishedBones = 0;
		secondPolishedBones = 0;
		saveFailed = false;
		stops = List.of();
		tutorialStop = null;
		cook().uninitializeRequirements();
		cook().setConfirmedDeliveries(0);
		SwingUtilities.invokeLater(() -> panel.update(TripPresentation.disconnected(message)));
	}

	public void tick(boolean stockHelperEnabled)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		if (!isSupportedWorld())
		{
			clearSession("Sign in on a regular world to plan a trip.");
			return;
		}
		String liveProfile = config.getRSProfileKey();
		if (liveProfile == null || client.getLocalPlayer() == null)
		{
			clearSession("Waiting for your RuneScape profile.");
			return;
		}
		boolean profileChanged = !liveProfile.equals(profile);
		if (profileChanged && profile != null)
		{
			clearSession("Reading your current quest progress.");
		}
		List<TripSupplies.Stack> inventory = read(InventoryID.INV);
		List<TripSupplies.Stack> equipment = read(InventoryID.WORN);
		QuestState cookState = QuestHelperQuest.COOKS_ASSISTANT.getState(client);
		QuestState sheepState = QuestHelperQuest.SHEEP_SHEARER.getState(client);
		var rune = QuestHelperQuest.RUNE_MYSTERIES;
		QuestState runeState = rune.getState(client);
		if (profileChanged)
		{
			profile = liveProfile;
			try
			{
				preferences = store.read(profile);
			}
			catch (IOException e)
			{
				preferences = new TripPreferences();
				saveFailed = true;
				log.warn("Unable to read local QuestWeaver preferences", e);
			}
			enteredWithCookInProgress = cookState == QuestState.IN_PROGRESS;
		}

		skillGatePending = false;
		tutorialStop = TutorialRoute.observe(client, tutorialStop);
		if (tutorialStop != null)
		{
			if (routeSearch != null) routeSearch.clear();
			publishTutorial(stockHelperEnabled);
			return;
		}

		if (ownedGuide == cook() && guides.getSelectedQuest() == ownedGuide)
		{
			int observed = cook().observedDeliveries();
			if ((observed & ~preferences.cookDeliveries) != 0)
			{
				preferences.cookDeliveries |= observed;
				save();
			}
		}
		cook().setConfirmedDeliveries(preferences.cookDeliveries);
		boolean bankAccess = client.getAccountType() != AccountType.ULTIMATE_IRONMAN;
		boolean bankOpen = bankAccess && bankOpen();
		var liveBank = bankOpen ? read(InventoryID.BANK) : null;
		if (!bankAccess) observedBank = null;
		else if (liveBank != null) observedBank = liveBank;
		BankState bankState = bankState(bankAccess, bankOpen, liveBank != null);
		int wool = LumbridgeTrip.remainingWool(sheepState, client.getVarpValue(VarPlayerID.SHEEP));
		// Container availability is independent of login and quest state.
		var supplies = inventory == null ? null : new TripSupplies.Snapshot(inventory,
			equipment == null ? List.of() : equipment, Optional.ofNullable(observedBank), client.getAccountType().isIronman(),
			bankAccess, liveBank != null);
		int runeProgress = runeState == QuestState.IN_PROGRESS ? rune.getVar(client) : 0;
		boolean packageClaimed = client.getVarbitValue(VarbitID.RUNEMYSTERIES_PACKAGE) != 0;
		boolean notesClaimed = client.getVarbitValue(VarbitID.RUNEMYSTERIES_NOTES) != 0;
		boolean needTalisman = runeProgress < 2;
		boolean needNotes = client.getVarbitValue(VarbitID.RUNEMYSTERIES_NOTES_GIVEN) == 0;
		var treasure = QuestHelperQuest.X_MARKS_THE_SPOT;
		QuestState treasureState = treasure.getState(client);
		int treasureProgress = treasureState == QuestState.IN_PROGRESS ? treasure.getVar(client) : 0;
		var chains = LumbridgeTrip.withTreasure(LumbridgeTrip.chains(cookState, sheepState, runeState, runeProgress,
			packageClaimed, notesClaimed, Set.of()), treasureState, treasureProgress, Set.of());
		var eligible = preferences.skipped.isEmpty() ? chains : LumbridgeTrip.withTreasure(LumbridgeTrip.chains(cookState,
			sheepState, runeState, runeProgress, packageClaimed, notesClaimed, preferences.skipped), treasureState,
			treasureProgress, preferences.skipped);
		RunecraftRoute runecraft = client.getWorldType().contains(WorldType.MEMBERS) ? RunecraftRoute.observe(client) : null;
		Map<Stop, String> gated = new TreeMap<>();
		if (runecraft != null)
		{
			chains = runecraft.extend(chains, runeState, Set.of());
			eligible = preferences.skipped.isEmpty() ? chains : runecraft.extend(eligible, runeState, preferences.skipped);
			for (Stop stop : runecraft.unscheduled(chains))
			{
				gated.put(stop, "Requires base Runecraft 10.");
			}
		}
		Stop previous = stops.isEmpty() ? null : stops.get(0);
		var player = client.getLocalPlayer().getWorldLocation();
		if (client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT) == 1)
		{
			var seaPosition = QuestPerspective.getWorldPointConsideringWorldView(client, client.getLocalPlayer().getLocalLocation());
			if (seaPosition != null) player = seaPosition;
		}
		boolean instanced = client.isInInstancedRegion();
		if (instanced && client.getLocalPlayer().getLocalLocation() != null)
		{
			var template = WorldPoint.fromLocalInstance(client, client.getLocalPlayer().getLocalLocation());
			if (SongProgress.inQuestArea(template)
				|| SongProgress.inArdougneBattle(template, QuestHelperQuest.SONG_OF_THE_ELVES.getVar(client))
				|| CamelotProgress.surfaceAnchor(template) != template
				|| BloodMoonProgress.castleLobby(template) || BloodMoonProgress.surface(template) != template
				|| BetweenRockProgress.inRealm(template)
				|| SliceProgress.inBase(template) || SliceProgress.insideVillageScene(template)
				|| GoblinTempleProgress.inCaveOrTemple(template) || GoblinTempleProgress.inYubiusk(template)
				|| DefenderProgress.inBase(template) || DefenderProgress.inForge(template) || DefenderProgress.inInvasion(template)
				|| CurseArravProgress.interior(template)
				|| RagThirdProgress.inAsylum(template)
				|| MiscellaniaProgress.inDungeon(template)
				|| DragonSlayerTwoProgress.inDream(template)
				|| DragonSlayerTwoProgress.inShayzienCrypt(template)
				|| DragonSlayerTwoProgress.onUngael(template) || DragonSlayerTwoProgress.onLithkren(template)
				|| DragonSlayerTwoProgress.inFleet(template)
				|| MountainDaughterProgress.inCave(template)
				|| FremennikIslesProgress.inCaves(template)
				|| FremennikExilesProgress.chamber(template) || FremennikExilesProgress.invasion(template)
				|| OlafsQuestProgress.inCave(template) || ContactProgress.layer(template) != ContactProgress.Layer.SURFACE
				|| CursedSandsProgress.area(template) != CursedSandsProgress.Area.SURFACE
				|| ElidProgress.internal(template)
				|| CursedSandsProgress.necropolis(template) && (previous == Stop.BCS_GUARD || previous == Stop.BCS_GUARD_START
					|| previous == Stop.BCS_AKH || previous == Stop.BCS_AKH_START)
				|| GraveyardProgress.weissmere(template) || GraveyardProgress.inCave(template) || GraveyardProgress.vision(template)
				|| FightArenaProgress.insideArena(template)
				|| GuthixProgress.interior(template)
				|| TouristProgress.inMine(template)
				|| AncientTreasureProgress.interior(template)
				|| GeneralsShadowProgress.inBouncerCave(template)
				|| MorytaniaRoute.inPaterdomusUnderground(template)
				|| MyArmProgress.onRoof(template)
				|| SwanSongProgress.insideColony(template)
				|| ColdWarProgress.island(template)
				|| WeissProgress.inWeiss(template)
				|| SecretsNorthProgress.inNorth(template) || SecretsNorthProgress.inSaltMine(template)
				|| SinsProgress.inFight(template) || TasteOfHopeProgress.inRanisArena(template) || HallowvaleProgress.onCastleWall(template) || TempleKnightProgress.inTrials(template) || TempleKnightProgress.isInterior(Stop.WANTED_SOLUS, template))
				player = template;
		}
		KourendRoute kourend = runecraft == null ? null : KourendRoute.observe(client, supplies);
		if (kourend != null)
		{
			chains = kourend.extend(chains, treasureState, player, previous, Set.of());
			eligible = preferences.skipped.isEmpty() ? chains : kourend.extend(eligible, treasureState, player, previous,
				preferences.skipped);
		}
		var houses = kourend == null ? null : new HouseRoute(client, kourend.state, supplies);
		var kingdom = houses == null ? null : new KingdomRoute(client, houses);
		var gnome = houses == null ? null : new GnomeRoute(client, supplies, player, MonkeyMadnessI.observedZooMonkeyDelivery(config));
		boolean potMayRemain = supplies == null || supplies.carried(ItemID.MURDERPOT2) > 0
			|| supplies.bank.isEmpty() || supplies.banked(ItemID.MURDERPOT2) > 0;
		var evidence = MurderMystery.observedEvidence(config, potMayRemain);
		var legendsGuide = (LegendsQuest) QuestHelperQuest.LEGENDS_QUEST.getQuestHelper();
		var legendsEvidence = houses == null ? LegendsQuest.PlanningProgress.UNKNOWN
			: legendsGuide.planningProgress(client, config, ownedGuide == legendsGuide && guides.getSelectedQuest() == ownedGuide);
		int hazeelStage = client.getVarpValue(VarPlayerID.HAZEELCULTQUEST);
		int secretsStage = client.getVarbitValue(VarbitID.SOTN);
		boolean usesSewer = hazeelStage >= 4 && hazeelStage < 8 || secretsStage >= 30 && secretsStage < 54;
		if (usesSewer) HazeelValves.observeCrossing(config, player);
		if (houses != null && supplies != null && RagBoneProgress.atHandIn(player))
		{
			long first = RagBoneProgress.carriedPolished(supplies, false);
			long second = RagBoneProgress.carriedPolished(supplies, true);
			// A missing polished bone could have been handed in or discarded. Use the journal to distinguish them.
			if ((firstPolishedBones & ~first) != 0) RagBoneState.requestJournalRefresh(config, false);
			if ((secondPolishedBones & ~second) != 0) RagBoneState.requestJournalRefresh(config, true);
			firstPolishedBones = first;
			secondPolishedBones = second;
		}
		else
		{
			firstPolishedBones = 0;
			secondPolishedBones = 0;
		}
		var regional = new RegionalRoute(client, supplies, player, houses != null, evidence,
			KeyringCollection.DUSTY_KEY.hasKeyOnKeyRing(config), legendsEvidence, houses == null
				? TheFremennikTrials.PlanningEvidence.UNKNOWN
				: TheFremennikTrials.planningEvidence(client, config, client.getVarpValue(VarPlayerID.VIKING)),
			usesSewer ? HazeelValves.confirmed(config) : 0, usesSewer && HazeelValves.wasDenied(config),
			ownedGuide instanceof HisFaithfulServants && guides.getSelectedQuest() == ownedGuide
				? ((HisFaithfulServants) ownedGuide).knownTunnel() : null,
			ownedGuide instanceof com.questhelper.helpers.quests.piratestreasure.PiratesTreasure && guides.getSelectedQuest() == ownedGuide
				? ((com.questhelper.helpers.quests.piratestreasure.PiratesTreasure) ownedGuide).planningProgress()
				: com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress.UNKNOWN,
			houses == null ? 0 : RagBoneState.observeJournal(client, config),
			PrinceAliRescue.observeKeyMade(client, config, QuestHelperQuest.PRINCE_ALI_RESCUE.getVar(client),
				supplies != null && (supplies.carried(ItemID.PRINCESKEY) > 0 || supplies.banked(ItemID.PRINCESKEY) > 0)),
			config, preferences.preferredRewardSkills);
		if (runecraft != null && CapeCompletion.eligible(client))
		{
			if (routeSearch != null) routeSearch.clear();
			publishCape(stockHelperEnabled, supplies, equipment, bankOpen, bankState, player, houses, gnome, regional, instanced);
			return;
		}
		capePending = false;
		var all = extendRegional(chains, houses, kingdom, gnome, regional, Set.of());
		var available = preferences.skipped.isEmpty() ? all
			: extendRegional(eligible, houses, kingdom, gnome, regional, preferences.skipped);
		chains = all.chains;
		eligible = available.chains;
		var requires = available.requires;
		gated.putAll(all.blocked);
		var skillGaps = new ArrayList<>(available.skillGaps);
		if (runecraft != null && gated.containsKey(Stop.TEMPLE_START)
			&& runecraft.abyss == QuestState.FINISHED && runeState == QuestState.FINISHED
			&& runecraft.runecraftXp < RunecraftRoute.TEMPLE_START_XP)
		{
			int missingXp = RunecraftRoute.TEMPLE_START_XP - runecraft.runecraftXp;
			skillGaps.add(new SkillGap(Stop.TEMPLE_START, Skill.RUNECRAFT, 10, missingXp));
		}
		var observedRoute = CheckpointPlanner.prepare(eligible, player, supplies, wool, preferences.cookDeliveries,
			needTalisman, needNotes, runecraft, kourend, houses, kingdom, gnome, regional, requires);
		var calculated = routeSearch == null ? CheckpointPlanner.solve(observedRoute, previous)
			: routeSearch.routeFor(observedRoute, previous);
		if (calculated == null)
		{
			publishPlanning(stockHelperEnabled, routeSearch.failed(), observedRoute);
			return;
		}
		stops = calculated.stops;
		Stop current = stops.isEmpty() ? null : stops.get(0);
		TravelLeg fishingExit = regional.witchaven != null && !regional.finished(QuestHelperQuest.SEA_SLUG)
			? regional.witchaven.leaveFishingPlatform() : null;
		boolean wrongSpellbook = kingdom != null && kingdom.needsStandardSpellbook(current);
		boolean inventoryAction = RegionalRoute.inventoryAction(current);
		WorldPoint target = current == null || inventoryAction ? null : current == Stop.GRAND_SHIPYARD && GnomeRoute.atQuestGlider(player)
			? Stop.GRAND_ESCAPE.destination : current.destination;
		if (current == Stop.GRAND_STONE && GnomeRoute.inGrandTunnels(player)) target = new WorldPoint(2465, 9895, 0);
		if (current == Stop.SONG_AMLODD && regional.song.atAmlodd(player)) target = SongProgress.AMLODD_FIGURE;
		WorldPoint trahaearnApproach = current == Stop.SONG_TRAHAEARN ? regional.song.trahaearnApproach(player) : null;
		if (trahaearnApproach != null) target = trahaearnApproach;
		if (current == Stop.SONG_ORB_RETURN && regional.song.orbDelivered()) target = SongProgress.ELENA_AFTER_ORB;
		if (current != null && current.quest == QuestHelperQuest.SONG_OF_THE_ELVES)
			target = regional.song.libraryApproach(player, target);
		if (current == Stop.TEMPLE_ABYSS && runecraft != null) target = runecraft.abyssApproach(player);
		if (current == Stop.AHOY_ISLAND && regional.morytania != null && regional.morytania.onDragontooth())
			target = MorytaniaRoute.DRAGONTOOTH_DIG;
		if (DwarvenProgress.atEitherDwarf(current)) target = DwarvenProgress.fishingSide(player);
		if (current != null && MonkeyRoute.supports(current))
		{
			target = MonkeyRoute.approach(current, player);
		}
		if (current == Stop.GOT_REPLACE_RING && regional.garden != null && !regional.garden.movedDoctor)
			target = new WorldPoint(3548, 3554, 2);
		if (target != null && current.quest == QuestHelperQuest.TEMPLE_OF_IKOV && regional.ikov != null
			&& regional.ikov.hasShortcut && IkovProgress.inDungeon(target) && regional.ikov.stage >= 60)
			target = IkovProgress.WOODS_ENTRANCE;
		if (current != null && current.quest == QuestHelperQuest.TEARS_OF_GUTHIX
			&& regional.tears.cellarShortcut && DorgeshuunProgress.inJunaRoom(target))
			target = Stop.TRIBE_RUBBLE.destination;
		else
			target = CheckpointPlanner.prerequisiteCaveEntrance(target);
		if (current != null && current.quest == QuestHelperQuest.WHILE_GUTHIX_SLEEPS)
			target = GuthixProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.THE_TOURIST_TRAP)
			target = TouristProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.DESERT_TREASURE)
			target = AncientTreasureProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.DEVIOUS_MINDS)
			target = DeviousMindsProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD)
			target = GhostlyRobesProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.THE_GENERALS_SHADOW)
			target = GeneralsShadowProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.HAZEEL_CULT)
			target = HazeelCultProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.MY_ARMS_BIG_ADVENTURE)
			target = MyArmProgress.surface(target);
		if (target != null && current.quest == QuestHelperQuest.SWAN_SONG)
			target = regional.swan.approach(current);
		boolean coldWar = current != null && current.quest == QuestHelperQuest.COLD_WAR;
		boolean workshop = coldWar && (current == Stop.COLD_CLOCKWORK || current == Stop.COLD_SUIT);
		if (target != null && coldWar) target = regional.coldWar.approach(current);
		var icebergBoat = coldWar && target != null ? regional.coldWar.boat(current) : null;
		boolean weissQuest = current != null && current.quest == QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM;
		if (target != null && weissQuest) target = regional.weiss.approach(current);
		var weissBoat = weissQuest && target != null ? regional.weiss.boat(current) : null;
		boolean northQuest = current != null && current.quest == QuestHelperQuest.SECRETS_OF_THE_NORTH;
		if (target != null && northQuest) target = regional.north.approach(current);
		var northJourney = northQuest && target != null ? regional.north.toWeiss(current) : null;
		boolean deathGarden = current != null && current.quest == QuestHelperQuest.THE_GARDEN_OF_DEATH;
		boolean barrows = current != null && current.quest == QuestHelperQuest.HIS_FAITHFUL_SERVANTS;
		boolean enakhra = current != null && current.quest == QuestHelperQuest.ENAKHRAS_LAMENT;
		if (target != null && enakhra) target = EnakhraProgress.surface(target);
		boolean uzerQuest = current != null && (current.quest == QuestHelperQuest.THE_GOLEM || current.quest == QuestHelperQuest.SHADOW_OF_THE_STORM);
		if (target != null && uzerQuest) target = UzerProgress.surface(target);
		boolean witchHouse = current != null && current.quest == QuestHelperQuest.WITCHS_HOUSE;
		if (target != null && witchHouse) target = WitchHouseProgress.surface(target);
		boolean lighthouse = current != null && current.quest == QuestHelperQuest.HORROR_FROM_THE_DEEP;
		if (target != null && lighthouse && LighthouseProgress.inside(target))
			target = LighthouseProgress.inside(player) ? null : LighthouseProgress.surface(target);
		boolean feastRescue = current != null && FeastRescueProgress.covers(current.quest);
		if (target != null && feastRescue)
			target = DwarvenProgress.inTunnel(target) ? DwarvenProgress.EAST_TUNNEL : FeastRescueProgress.surface(target);
		if (current == Stop.RFD_A_BRANCH && !RegionalRoute.entranaDungeon(player))
			target = RegionalRoute.entranaIsland(player) ? new WorldPoint(2820, 3374, 0) : Stop.LC_ENTRANA.destination;
		if (current == Stop.KNIGHT_ORE)
			target = EarlyQuestProgress.iceDungeon(player) ? null : EarlyQuestProgress.ICE_DUNGEON_ENTRANCE;
		boolean zogre = current != null && current.quest == QuestHelperQuest.ZOGRE_FLESH_EATERS;
		if (zogre && target != null) target = ZogreProgress.surface(target);
		boolean onBraindeath = current != null && current.quest == QuestHelperQuest.RUM_DEAL && RumDealProgress.onIsland(player);
		if (onBraindeath && RumDealProgress.onIsland(target)) target = null;
		if (current != null && current.quest == QuestHelperQuest.CABIN_FEVER && CabinFeverProgress.atSea(target))
			target = CabinFeverProgress.atSea(player) ? null : Stop.CFV_SAIL.destination;
		boolean brain = current != null && current.quest == QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY;
		if (brain && target != null) target = BrainRobberyProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.A_SOULS_BANE && SoulBaneProgress.inRift(target))
			target = SoulBaneProgress.inRift(player) ? null : Stop.SOUL_ENTER.destination;
		if (current != null && current.quest == QuestHelperQuest.RAG_AND_BONE_MAN_III)
		{
			if (RagThirdProgress.illusionStop(current)) target = null;
			if (RagThirdProgress.inAsylum(target))
				target = regional.ragThird != null && regional.ragThird.inAsylum ? null : Stop.RAG3_REENTER.destination;
		}
		if (MiscellaniaProgress.inDungeon(target))
			target = MiscellaniaProgress.inDungeon(player) ? null : Stop.ROY_ENTER.destination;
		if (current != null && current.quest == QuestHelperQuest.MOUNTAIN_DAUGHTER)
		{
			if (MountainDaughterProgress.inCave(player)) target = null;
			else if (MountainDaughterProgress.inCave(target)) target = Stop.MD_CAVE.destination;
		}
		if (FremennikIslesProgress.inCaves(target))
			target = FremennikIslesProgress.inCaves(player) ? null : Stop.FI_CAVE.destination;
		if (current != null && current.quest == QuestHelperQuest.THE_FREMENNIK_EXILES)
			target = FremennikExilesProgress.chamber(player) || current == Stop.FX_DEFEND && instanced ? null
				: FremennikExilesProgress.surface(target);
		var exilesJourney = FremennikExilesProgress.ferry(player, target);
		if (OlafsQuestProgress.inCave(target))
			target = OlafsQuestProgress.inCave(player) ? null : Stop.OL_ENTER.destination;
		TravelLeg graveyardReturn = null;
		if (current != null && current.quest == QuestHelperQuest.THE_GRAVEYARD)
		{
			if (current == Stop.GY_RETURN && GraveyardProgress.weissmere(player))
				graveyardReturn = GraveyardProgress.crossing(player, Stop.GY_REPORT.destination);
			else if (current == Stop.GY_SAIL && regional.graveyard.onBoat || current == Stop.GY_RETURN && GraveyardProgress.inCave(player)
				|| GraveyardProgress.vision(player) || GraveyardProgress.inFireAltar(player) && current == Stop.GY_FIRE)
				target = null;
			else
				target = GraveyardProgress.inCave(player) && GraveyardProgress.inCave(target) ? null : GraveyardProgress.surface(target);
		}
		if (current != null && current.quest == QuestHelperQuest.CONTACT)
			target = regional.contact.layer != ContactProgress.Layer.SURFACE ? null : ContactProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.SPIRITS_OF_THE_ELID)
			target = ElidProgress.internal(player) ? null : ElidProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.WATCHTOWER && regional.watchtower != null)
			target = regional.watchtower.insideFor(current) ? null : WatchtowerProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.MONKEY_MADNESS_II
			&& regional.monkeyTwo != null && regional.monkeyTwo.insideFor(current))
			target = null;
		if (current != null && current.quest == QuestHelperQuest.EAGLES_PEAK
			&& EaglesPeakProgress.chamber(player) != EaglesPeakProgress.Chamber.OUTSIDE)
			target = null;
		if (current != null && current.quest == QuestHelperQuest.AT_FIRST_LIGHT && AtFirstLightProgress.burrow(player))
			target = null;
		if (current != null && (current.quest == QuestHelperQuest.ELEMENTAL_WORKSHOP_I
			|| current.quest == QuestHelperQuest.ELEMENTAL_WORKSHOP_II)
			&& regional.elementalWorkshop != null && regional.elementalWorkshop.downstairs())
			target = null;
		if (current != null && ArdougneQuestProgress.covers(current))
		{
			var progress = regional.ardougneQuests;
			boolean inside = current.quest == QuestHelperQuest.CLOCK_TOWER && progress.insideTower()
				|| current.quest == QuestHelperQuest.MONKS_FRIEND && ArdougneQuestProgress.thievesDen(player)
				|| current.quest == QuestHelperQuest.TRIBAL_TOTEM && ArdougneQuestProgress.mansion(player);
			target = inside ? null : ArdougneQuestProgress.travelTarget(current);
		}
		var slugAltar = current == null ? null : WitchavenProgress.altar(current);
		boolean slugViaAbyss = slugAltar != null && regional.witchaven.useAbyss(slugAltar) && !slugAltar.inside(player);
		boolean lunarViaAbyss = current != null && regional != null && regional.lunarViaAbyss(current);
		if (current != null && WitchavenProgress.covers(current))
		{
			target = regional.witchaven.insideFor(current) ? null
				: slugViaAbyss ? WitchavenProgress.ABYSS_MAGE : WitchavenProgress.surface(target);
		}
		if (lunarViaAbyss) target = WitchavenProgress.ABYSS_MAGE;
		if (current != null && ConchProgress.covers(current))
			target = regional.conch.insideFor(current) || ConchProgress.voyage(current) ? null : ConchProgress.surface(target);
		if (current != null && EarlySailingProgress.covers(current)
			&& (regional.earlySailing.insideFor(current) || EarlySailingProgress.voyage(current)))
			target = null;
		if (current != null && current.quest == QuestHelperQuest.HAUNTED_MINE)
			target = HauntedMineProgress.inside(player) ? null : HauntedMineProgress.surface(target);
		if (current != null && current.quest == QuestHelperQuest.A_SHELL_OF_A_FRIEND)
			target = regional.snail.onIsland ? null : SnailProgress.island(target) ? SnailProgress.ISLAND_ENTRY : target;
		if (current == Stop.RUFF_OUTLAWS && regional.ruff.inFight)
			target = null;
		if (current != null && current.quest == QuestHelperQuest.THE_CORSAIR_CURSE && CorsairProgress.cavern(player))
			target = current == Stop.CORS_TESS ? new WorldPoint(2012, 9006, 1) : CorsairProgress.TESS_EXIT;
		if ((current == Stop.CORS_FIGHT || current == Stop.LEAF_FIGHT || current == Stop.MILK_FIGHT) && instanced)
			target = null;
		if (current != null && current.quest == QuestHelperQuest.SLEEPING_GIANTS && FoundryProgress.inside(player))
			target = null;
		if (current == Stop.RAT_POISON_CELLAR && !ArdougneQuestProgress.inClockTowerCellar(player))
			target = ArdougneQuestProgress.TOWER;
		if (current == Stop.OBS_ASCEND_TOWER && ObservatoryProgress.dungeon(player))
			target = ObservatoryProgress.TOWER_STAIRS;
		if (current != null && JourneyProgress.atTree(current) && regional.journey != null)
			target = regional.journey.patch.point;
		if (current == Stop.EJ_GRAND_TREE && regional.grandTreeFlightActive)
			target = null;
		if (current != null && current.quest == QuestHelperQuest.BENEATH_CURSED_SANDS)
			target = regional.cursedSands.area != CursedSandsProgress.Area.SURFACE || regional.cursedSands.insideSurfaceFight()
				? null : CursedSandsProgress.surface(target);
		boolean needLockedNeitiznot = FremennikIslesProgress.side(target) == FremennikIslesProgress.Side.NEITIZNOT
			&& !regional.neitiznotFerryUnlocked();
		var islesJourney = FremennikIslesProgress.ferry(player, target,
			regional.finished(QuestHelperQuest.THE_FREMENNIK_TRIALS) && !needLockedNeitiznot);
		boolean chargedMiscRing = supplies != null && regional.finished(QuestHelperQuest.THRONE_OF_MISCELLANIA)
			&& ItemCollections.RING_OF_WEALTHS.getItems().stream().anyMatch(id -> supplies.carried(id) > 0
				|| supplies.equipment.stream().anyMatch(stack -> stack.itemId == id));
		var miscJourney = MiscellaniaProgress.arrival(player, target,
			regional.finished(QuestHelperQuest.THE_FREMENNIK_TRIALS), chargedMiscRing);
		if (current == Stop.TOL_FINISH)
			target = TowerOfLifeProgress.inBasement(player) || TowerOfLifeProgress.insideTower(player) ? null : Stop.TOL_ENTER.destination;
		if (current == Stop.BRA_START && BrainRobberyProgress.harmony(player)) target = Stop.BRA_REPORT.destination;
		if ((current == Stop.BRA_BOOK_RETURN || current == Stop.BRA_DOCTOR_RETURN) && !BrainRobberyProgress.mos(player))
			target = Stop.BRA_PASSAGE.destination;
		var harmonyReturn = brain && target != null && BrainRobberyProgress.harmony(player) && !BrainRobberyProgress.harmony(target)
			? new TravelLeg(Stop.BRA_REPORT.destination, BrainRobberyProgress.MOS_HARBOUR, "Brother Tranquillity",
				"Speak to Brother Tranquillity in the windmill to return to Mos Le’Harmless.",
				"Return from Harmony Island", 16) : null;
		boolean outpost = current == Stop.BC_START || current == Stop.BC_REPLACE || current == Stop.BC_FINISH || current == Stop.HFD_KEY;
		var outpostJourney = outpost ? BarcrawlProgress.outpostJourney(player, supplies) : null;
		boolean desertTwo = current != null && current.quest == QuestHelperQuest.DESERT_TREASURE_II;
		if (target != null && desertTwo) target = DesertTwoProgress.surface(target);
		boolean desertTwoWeiss = desertTwo && regional.desertTwo != null && regional.desertTwo.travellingToWeiss(current);
		var desertTwoJourney = desertTwoWeiss ? WeissProgress.arrival(player,
			supplies != null && supplies.carried(ItemID.WEISS_TELEPORT_BASALT) > 0
				&& regional.finished(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM)) : null;
		if (desertTwoWeiss) target = WeissProgress.DOCK;
		if (target != null && deathGarden) target = GardenDeathProgress.surface(target);
		if (target != null && barrows) target = regional.barrows.approach(current);
		var molchBoat = deathGarden && target != null ? regional.deathGarden.leaveIslandFor(current) : null;
		var barrowsTeleport = barrows && target != null ? regional.barrows.teleport(current) : null;
		var pandemoniumReturn = regional.pandemoniumRecovery(current);
		var pack = pack(current, supplies, wool, needTalisman, needNotes, treasureProgress == 6,
			runecraft, kourend, houses, kingdom, gnome, regional, player);
		if (current == Stop.MIZGOG_BEADS) target = null;
		// Bob roams on the mainland, so route off the islands without inventing a destination for him.
		if (current == Stop.D2_BOB && (DragonSlayerTwoProgress.onLithkren(player) || FossilIslandTravel.onIsland(player)))
			target = FossilIslandTravel.DIGSITE;
		if (!DragonSlayerTwoProgress.inFleet(player)
			&& (current == Stop.D2_REPAIR || current == Stop.D2_BOARD_FLEET || current == Stop.D2_WAVES || current == Stop.D2_GALVEK))
			target = Stop.D2_FLEET.destination;
		TravelLeg transport = current == Stop.D2_VAULT && DragonSlayerTwoProgress.inCavern(player)
			? DragonSlayerTwoProgress.leaveAncientCavern(player)
			: current != null && current != Stop.D2_CRYPT && !wrongSpellbook && DragonSlayerTwoProgress.inShayzienCrypt(player)
			? DragonSlayerTwoProgress.leaveShayzienCrypt(player)
			: target == null || wrongSpellbook || gnome != null && gnome.monkey.carryingZooMonkey()
			|| current == Stop.SONG_AMLODD && regional.song.atAmlodd(player) || trahaearnApproach != null
			|| instanced && (current.quest == QuestHelperQuest.SONG_OF_THE_ELVES || workshop) ? null
			: fishingExit != null ? fishingExit
			: current == Stop.D2_BOB ? CheckpointPlanner.travelLeg(player, target, travelAccess(houses, gnome, regional, instanced, pack))
			: gnome == null ? AlKharidTravel.crossing(player, target, regional.hasFreeAlKharidGate(),
				Math.max(0, regional.desert.coins - AlKharidTravel.committedCoins(pack)))
			: icebergBoat != null ? icebergBoat
			: weissBoat != null ? weissBoat
			: northJourney != null ? northJourney
			: desertTwoJourney != null ? desertTwoJourney
			: molchBoat != null ? molchBoat
			: barrowsTeleport != null ? barrowsTeleport
			: deathGarden && GardenDeathProgress.inRuin(player) ? null
			: barrows && regional.barrows.staysInside(current) ? null
			: enakhra && EnakhraProgress.inside(player) ? null
			: outpostJourney != null ? outpostJourney
			: lighthouse && regional.lighthouse != null && regional.lighthouse.insideFor(current) ? null
			: feastRescue && regional.feastRescue != null && regional.feastRescue.insideFor(current) ? null
			: zogre && regional.zogre != null && regional.zogre.insideFor(current) ? null
			: harmonyReturn != null ? harmonyReturn
			: miscJourney != null ? miscJourney
			: islesJourney != null ? islesJourney
			: exilesJourney != null ? exilesJourney
			: graveyardReturn != null ? graveyardReturn
			: uzerQuest && regional.uzer != null && regional.uzer.insideFor(current) ? null
			: witchHouse && regional.witchHouse != null && regional.witchHouse.insideFor(current) ? null
			: desertTwo && regional.desertTwo != null && regional.desertTwo.insideFor(current) ? null
			: northQuest && regional.north.staysInside(current) ? null
			: weissQuest && regional.weiss.staysInside(current) ? null
			: coldWar && regional.coldWar.staysInside(current) ? null
			: pandemoniumReturn != null ? pandemoniumReturn
			: current.quest == QuestHelperQuest.FIGHT_ARENA && regional.fightArena.inside && current != Stop.FA_FINISH ? null
			: current.quest == QuestHelperQuest.THE_HAND_IN_THE_SAND && regional.handSand.onEntrana ? null
			: current.quest == QuestHelperQuest.WHILE_GUTHIX_SLEEPS && regional.guthix.staysInside(current) ? null
			: current.quest == QuestHelperQuest.THE_TOURIST_TRAP && regional.tourist.staysInside(current) ? null
			: current.quest == QuestHelperQuest.THE_FEUD && FeudProgress.inVilla(player) ? null
			: current.quest == QuestHelperQuest.DESERT_TREASURE && regional.ancient.staysInside(current) ? null
			: current.quest == QuestHelperQuest.DEVIOUS_MINDS && regional.devious.staysInside(current) ? null
			: current.quest == QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD && regional.curse.staysInside(current) ? null
			: current.quest == QuestHelperQuest.THE_GENERALS_SHADOW && regional.generalsShadow.staysInside(current) ? null
			: current.quest == QuestHelperQuest.HAZEEL_CULT && regional.hazeel.staysInside(current) ? null
			: current.quest == QuestHelperQuest.MY_ARMS_BIG_ADVENTURE && regional.myArm.staysInside(current) ? null
			: current.quest == QuestHelperQuest.SWAN_SONG && regional.swan.staysInside(current) ? null
			: current.quest == QuestHelperQuest.THE_CURSE_OF_ARRAV && CurseArravProgress.interior(player)
				&& current != Stop.COA_RECOVER_JAR && current != Stop.COA_RECOVER_PLANS ? null
			: current.quest == QuestHelperQuest.DEFENDER_OF_VARROCK && (regional.defender.inBase || regional.defender.inInvasion
				|| regional.defender.forgeScene || regional.defender.inForge && current != Stop.DOV_INVASION) ? null
			: current.quest == QuestHelperQuest.WHAT_LIES_BELOW && (regional.whatLies.inMaze
				|| regional.whatLies.inFight || regional.whatLies.inRift && current == Stop.WLB_RIFT) ? null
			: current.quest == QuestHelperQuest.BELOW_ICE_MOUNTAIN && regional.belowIce.chamber ? null
			: current.quest == QuestHelperQuest.PANDEMONIUM && (regional.pandemonium.interior()
				|| current == Stop.PAND_SAIL_SARIM || current == Stop.PAND_SAIL_HOME) ? null
			: regional.garden != null && regional.garden.activeStatue() != null ? null
			: current.quest == QuestHelperQuest.DEATH_TO_THE_DORGESHUUN && regional.dorgeshuun != null
				&& regional.dorgeshuun.following ? null
			: current.quest == QuestHelperQuest.LAND_OF_THE_GOBLINS
				&& (GoblinTempleProgress.inCaveOrTemple(player) && GoblinTempleProgress.CAVE_ENTRANCE.equals(target)
					|| regional.goblinTemple.inMachineArea && (current == Stop.LOTG_MACHINE || current == Stop.LOTG_FINISH)) ? null
			: current.quest == QuestHelperQuest.ANOTHER_SLICE_OF_HAM && (SliceProgress.inBase(player)
				|| SliceProgress.insideVillageScene(player) || DorgeshTransit.inStation(player)
				|| (current == Stop.SLICE_SCRIBE || current == Stop.SLICE_OLDAK || current == Stop.SLICE_GENERALS)
					&& regional.slice.following) ? null
			: CamelotProgress.surfaceAnchor(player) != player ? null
			: current.quest == QuestHelperQuest.DRAGON_SLAYER_I && DragonProgress.inQuestInterior(player) ? null
			: current.quest == ArravProgress.QUEST && ArravProgress.inPhoenixBase(player) ? null
			: current.quest == QuestHelperQuest.HEROES_QUEST && HeroesProgress.surfaceAnchor(player) != player ? null
			: current.quest == QuestHelperQuest.FAMILY_CREST && CrestProgress.underground(player) ? null
			: current.quest == QuestHelperQuest.LEGENDS_QUEST && LegendsProgress.underground(player) ? null
			: DigsiteProgress.surface(player) != player || BoneVoyageProgress.sailing(player) ? null
			: current.quest == QuestHelperQuest.THE_FREMENNIK_TRIALS && FremennikProgress.interior(player) != null ? null
			: current.quest == QuestHelperQuest.WANTED && TempleKnightProgress.isInterior(current, player) ? null
			: current.quest == QuestHelperQuest.DARKNESS_OF_HALLOWVALE && HallowvaleProgress.interior(current, player) ? null
			: current.quest == QuestHelperQuest.A_TASTE_OF_HOPE && TasteOfHopeProgress.interior(current, player) ? null
			: current.quest == QuestHelperQuest.SINS_OF_THE_FATHER && regional.sins.interior(current, player) ? null
			: current.quest == QuestHelperQuest.A_NIGHT_AT_THE_THEATRE && regional.theatre.interior(current, player) ? null
			: current.quest == QuestHelperQuest.FORGETTABLE_TALE && ForgettableProgress.inTunnels(player) ? null
			: current.quest == QuestHelperQuest.BETWEEN_A_ROCK && (BetweenRockProgress.inRealm(player)
				|| BetweenRockProgress.dwarvenMine(player) && (current == Stop.ROCK_CART_PAGE || current == Stop.ROCK_SCORPION_PAGE
					|| current == Stop.ROCK_MINING_PAGE || current == Stop.ROCK_BOOK)
				|| current == Stop.ROCK_KHORVAK && DwarvenProgress.inTunnel(player)) ? null
			: current == Stop.GIANT_START && GiantDwarfProgress.inCaves(player) || current == Stop.GIANT_IMCANDO ? null
			: current.quest == QuestHelperQuest.THE_BLOOD_MOON_RISES && regional.bloodMoon.interior(current, player) ? null
			: VarlamoreTravel.staysInInterior(current, player) ? null
			: (current.quest == QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE || current.quest == QuestHelperQuest.IN_AID_OF_THE_MYREQUE)
				&& MyrequeProgress.interior(current, player) ? null
			: LunarProgress.surface(player) != player ? null
			: DreamMentorProgress.surface(player) != player ? null
			: DragonSlayerTwoProgress.surface(player) != player
				&& (current == Stop.D2_LITHKREN || current == Stop.D2_VAULT || !DragonSlayerTwoProgress.onLithkren(player))
				&& (!DragonSlayerTwoProgress.onUngael(player) || DragonSlayerTwoProgress.onUngael(target)) ? null
			: CheckpointPlanner.prerequisiteCaveEntrance(player) != player ? null
			: CheckpointPlanner.travelLeg(player, LegendsProgress.surfaceAnchor(HeroesProgress.surfaceAnchor(
				CamelotProgress.surfaceAnchor(DragonProgress.surfaceAnchor(target)))),
				travelAccess(houses, gnome, regional, instanced, pack));
		if (current == Stop.SEA_SAIL && transport == null)
			transport = WitchavenProgress.boardFishingPlatform();
		if (transport != null && CursedSandsProgress.AKP.equals(transport.departure) && !CursedSandsProgress.akpIsland(player))
			transport = CursedSandsProgress.akpCrossing(false);
		if ((slugViaAbyss || lunarViaAbyss) && (transport == null || WitchavenProgress.abyss(player)))
		{
			var abyssAltar = lunarViaAbyss ? LunarProgress.altar(current) : slugAltar;
			boolean insideAbyss = WitchavenProgress.abyss(player);
			String location = insideAbyss ? "Abyss inner ring" : "Mage of Zamorak, north of Edgeville";
			String action = insideAbyss ? "Enter the " + current.location + " rift in the inner ring."
				: "Ask the Mage of Zamorak to teleport you into the Abyss for the " + current.location + ".";
			transport = new TravelLeg(insideAbyss ? player : WitchavenProgress.ABYSS_MAGE,
				abyssAltar.entrance, location, action, action, 80);
		}
		if (current != null && ConchProgress.voyage(current))
		{
			if (EarlySailingProgress.voyage(current))
			{
				var early = regional.earlySailing;
				if (current != Stop.CA_FOLLOW || !early.aboard)
				{
					var sailing = ConchProgress.sailingLeg(player, current, early.aboard);
					var passenger = early.passage(current);
					transport = passenger != null && player != null
						&& passenger.cost(player, current.destination) <= sailing.cost(player, current.destination)
						? passenger : sailing;
				}
			}
			else
			{
				var conch = regional.conch;
				transport = conch.alternative(current, regional.fairyTravel(Set.of()));
				if (transport == null && !conch.nativeSeaTarget(current))
					transport = ConchProgress.sailingLeg(player, current, conch.boarded);
			}
		}
		// The Foundry exit must precede surface transport, including any sailing leg chosen above.
		WorldPoint destination = transport == null ? target : transport.arrival;
		if (destination != null && !wrongSpellbook && FoundryProgress.inside(player) && !FoundryProgress.inside(destination))
		{
			transport = leaveFoundry(player);
		}
		bankAdvice = bankOpen && current != null && !stockHelperEnabled
			? prepareBankAdvice(liveBank == null ? null : pack) : List.of();

		boolean checkCook = preferences.active && current == Stop.FINISH_COOK && enteredWithCookInProgress
			&& !checkedCookThisSession;
		waitingForCookInventory = checkCook && supplies == null;
		needsCookConfirmation = checkCook && supplies != null && !supplies.hasAllIngredients(preferences.cookDeliveries);
		boolean pirateShipment = current != null && current.quest == QuestHelperQuest.PIRATES_TREASURE && regional.progress(current) == 1;
		boolean witchavenRecovery = current == Stop.SM_SLUG && regional.witchaven.menaceStage > 4
			|| current == Stop.SM_SCAN && regional.witchaven.menaceStage == 4;
		boolean pryingRecovery = current == Stop.PT_THURGO && regional.earlySailing.pryingStage >= 25
			|| current == Stop.PT_REPORT && regional.earlySailing.pryingStage == 5 && regional.earlySailing.cargoDelivered;
		boolean replacementTortuganShield = current == Stop.TT_SHIELD && regional.conch.freeShieldClaimed;
		boolean beeFarmRecovery = regional != null && regional.beeFarm != null && regional.beeFarm.stage >= 45
			&& (current == Stop.BAW_EQUIPMENT || current == Stop.BAW_CATCH_WASPS || current == Stop.BAW_CATCH_BIRDS);
		if (!preferences.active || current == null || stockHelperEnabled || needsCookConfirmation
			|| waitingForCookInventory || wrongSpellbook || inventoryAction || current == Stop.PIP_BLESS
			|| current == Stop.GOBLIN_DYES || RegionalRoute.plannerGuidance(current) || witchavenRecovery
			|| replacementTortuganShield || pryingRecovery || beeFarmRecovery || transport != null && !pirateShipment
			|| workshop && regional.coldWar.phase > 25 || coldWar && current == Stop.COLD_TRADE && regional.coldWar.phase >= 85)
		{
			releaseGuide();
		}
		else
		{
			guide(current, current == Stop.EJ_GRAND_TREE ? QuestHelperQuest.BALLOON_TRANSPORT_GRAND_TREE
				: current.quest == ArravProgress.QUEST && regional.arrav != null ? regional.arrav.guide() : current.quest);
		}
		publish(current, stockHelperEnabled, chains, pack, bankOpen, bankState, inventory == null ? 0 : inventory.size(),
			equipment == null ? null : equipment.size(),
			treasureState == QuestState.FINISHED && supplies != null && supplies.carried(ItemID.CLUEQUEST_LAMP) > 0,
			gated, runecraft, runeState, transport, wrongSpellbook, supplies == null ? 0 : supplies.carried(ItemID.VEOS_LAMP),
			current == Stop.TOWER_REPORT && requires.getOrDefault(Stop.TALE_START, Set.of()).contains(Stop.TOWER_REPORT),
			skillGaps, supplies, regional);
	}

	private void publishPlanning(boolean conflict, boolean failed, CheckpointPlanner.SearchInput observedRoute)
	{
		// The embedded guide still observes its own quest while the itinerary is being calculated.
		// Keeping a ready guide avoids losing dialogue or instance evidence when the next stop changes within that quest.
		if (conflict || failed || !preferences.active || ownedStop == null || guides.getSelectedQuest() != ownedGuide
			|| !observedRoute.hasReadyQuest(ownedStop.quest))
		{
			releaseGuide();
		}
		bankAdvice = List.of();
		waitingForCookInventory = false;
		needsCookConfirmation = false;
		var phase = conflict || failed ? Phase.BLOCKED : Phase.PLANNING;
		String notice = conflict ? "Quest Helper is active. Disable it to use QuestWeaver guidance."
			: failed ? "QuestWeaver could not calculate this itinerary." : "Calculating the itinerary from your current progress.";
		inGameAdvice = preferences.active && !conflict ? List.of(notice) : List.of();
		var view = new TripPresentation(profile, phase, notice, null, List.of(), null, null,
			preferences.active, !preferences.skipped.isEmpty(), false, saveFailed, List.of(), questPointProgress(), preferences.preferredRewardSkills);
		SwingUtilities.invokeLater(() -> panel.update(view));
	}

	private void publishTutorial(boolean conflict)
	{
		// The mainland itinerary starts after the player leaves the tutorial area.
		stops = TutorialRoute.remaining(tutorialStop);
		bankAdvice = List.of();
		Phase phase = conflict ? Phase.BLOCKED : preferences.active ? Phase.GUIDING : Phase.PAUSED;
		boolean useGuide = phase == Phase.GUIDING && tutorialStop != Stop.TUTORIAL_DEPART && tutorialStop != Stop.TUTORIAL_GROUP;
		if (useGuide)
		{
			guide(tutorialStop);
		}
		else
		{
			releaseGuide();
		}
		inGameAdvice = phase == Phase.GUIDING && (!useGuide || guides.getSelectedQuest() != ownedGuide)
			? List.of(tutorialStop.instruction) : List.of();
		var action = new CurrentAction(tutorialStop.quest, tutorialStop.instruction, tutorialStop.location);
		var route = new ArrayList<RouteStop>();
		for (Stop stop : stops)
		{
			route.add(new RouteStop(stop.quest, stop.title, stop == tutorialStop ? RouteState.CURRENT : RouteState.UPCOMING));
		}
		String notice = conflict ? "Turn off stock Quest Helper to use QuestWeaver guidance." : "";
		var snapshot = new TripPresentation(profile, phase, notice, action, List.copyOf(route), null, null,
			preferences.active, !preferences.skipped.isEmpty(), false, saveFailed, List.of(), questPointProgress(), preferences.preferredRewardSkills);
		SwingUtilities.invokeLater(() -> panel.update(snapshot));
	}

	private static HouseRoute.Plan extendRegional(List<List<Stop>> chains, HouseRoute houses, KingdomRoute kingdom,
		GnomeRoute gnome, RegionalRoute regional, Set<Stop> skipped)
	{
		var prior = houses == null ? new HouseRoute.Plan(chains, Map.of(), Map.of())
			: gnome.extend(kingdom.extend(houses.extend(chains, skipped), skipped), skipped, regional.canScheduleYarloReward(skipped));
		return regional.extend(prior, skipped, houses);
	}

	private TripSupplies.Pack pack(Stop current, TripSupplies.Snapshot supplies, int wool, boolean needTalisman, boolean needNotes,
		boolean needCasket, RunecraftRoute runecraft, KourendRoute kourend, HouseRoute houses, KingdomRoute kingdom,
		GnomeRoute gnome, RegionalRoute regional, WorldPoint player)
	{
		if (current == null || supplies == null)
		{
			return null;
		}
		if (RunecraftRoute.isRunecraftContinuation(current))
		{
			return TripSupplies.runecraftPack(supplies, current, runecraft.progress(current));
		}
		if (KourendRoute.supports(current))
		{
			return TripSupplies.kourendPack(supplies, current, kourend.progress, KourendRoute.inKourend(player));
		}
		if (HouseRoute.supports(current))
		{
			return TripSupplies.housePack(supplies, current, houses);
		}
		if (KingdomRoute.supports(current))
		{
			return TripSupplies.kingdomPack(supplies, current, kingdom);
		}
		if (GnomeRoute.supports(current))
		{
			return TripSupplies.gnomePack(supplies, current, gnome);
		}
		if (RegionalRoute.supports(current))
		{
			return TripSupplies.regionalPack(supplies, current, regional);
		}
		if (current == Stop.RETURN_CASKET)
		{
			return TripSupplies.treasurePack(supplies, current, needCasket);
		}
		// Two adjacent Lumbridge hand-ins can share a departure, provided the combined peak fits.
		// Fred's wool and reward are accounted for before the Cook's remaining gatherings.
		if (current == Stop.HELP_FRED && stops.size() > 1 && stops.get(1) == Stop.FINISH_COOK)
		{
			var combined = TripSupplies.pack(supplies, wool, true, preferences.cookDeliveries);
			if (combined.deposit == 0)
			{
				return combined;
			}
		}
		if (current == Stop.MEET_COOK && stops.size() > 1 && stops.get(1) == Stop.FINISH_COOK)
		{
			current = Stop.FINISH_COOK;
		}
		return CheckpointPlanner.makePack(current, supplies, wool, preferences.cookDeliveries,
			CheckpointPlanner.requiredRuneItem(current, needTalisman, needNotes));
	}

	private boolean isSupportedWorld()
	{
		var worlds = client.getWorldType();
		return !worlds.contains(WorldType.QUEST_SPEEDRUNNING) && !worlds.contains(WorldType.SEASONAL)
			&& !worlds.contains(WorldType.DEADMAN);
	}

	private void guide(Stop stop)
	{
		guide(stop, stop.quest);
	}

	private void guide(Stop stop, QuestHelperQuest selected)
	{
		QuestHelper helper = selected.getQuestHelper();
		if (helper instanceof MountainDaughter)
			((MountainDaughter) helper).setTripFoodBranch(MountainDaughterProgress.FOOD.contains(stop));
		if (helper instanceof TheFremennikIsles)
			((TheFremennikIsles) helper).setTripCheckpoint(FremennikIslesProgress.taxVisit(stop),
				stop == Stop.FI_HEAD || stop == Stop.FI_CAVE);
		if (helper instanceof TheFremennikExiles)
			((TheFremennikExiles) helper).setTripCheckpoint(stop.name());
		if (helper instanceof OlafsQuest)
			((OlafsQuest) helper).setTripRecovery(stop == Stop.OL_REPLACE, stop == Stop.OL_REPORT, stop == Stop.OL_MAP);
		if (helper instanceof Contact)
			((Contact) helper).setTripCheckpoint(stop.name());
		if (helper instanceof BeneathCursedSands)
			((BeneathCursedSands) helper).setTripCheckpoint(stop.name());
		if (helper instanceof SpiritsOfTheElid)
			((SpiritsOfTheElid) helper).setTripCheckpoint(stop.name());
		if (helper instanceof EnlightenedJourney)
			((EnlightenedJourney) helper).setTripCheckpoint(stop.name());
		if (helper instanceof Watchtower)
			((Watchtower) helper).setTripCheckpoint(stop.name());
		if (helper instanceof MonkeyMadnessII)
			((MonkeyMadnessII) helper).setTripCheckpoint(stop.name());
		if (helper instanceof EaglesPeak)
			((EaglesPeak) helper).setTripCheckpoint(stop.name());
		if (helper instanceof ClockTower)
			((ClockTower) helper).setTripCheckpoint(stop.name());
		if (helper instanceof TheSlugMenace)
		{
			var altar = WitchavenProgress.altar(stop);
			((TheSlugMenace) helper).setTripAltar(altar == null ? null : altar.name());
		}
		if (helper instanceof AtFirstLight)
			((AtFirstLight) helper).setTripCheckpoint(stop.name());
		if (helper instanceof ElementalWorkshopI)
			((ElementalWorkshopI) helper).setTripCheckpoint(stop.name());
		if (helper instanceof ElementalWorkshopII)
			((ElementalWorkshopII) helper).setTripCheckpoint(stop.name());
		if (helper instanceof PrinceAliRescue)
			((PrinceAliRescue) helper).setTripCheckpoint(stop.name());
		if (helper instanceof TheGraveyard)
			((TheGraveyard) helper).setTripCheckpoint(stop.name());
		if (helper instanceof RagAndBoneManI)
			((RagAndBoneManI) helper).setTripWork(RagBoneProgress.tripWork(stop));
		if (helper instanceof RagAndBoneManII)
			((RagAndBoneManII) helper).setTripWork(RagBoneProgress.tripWork(stop), RagBoneProgress.sourceBone(stop));
		if (helper instanceof DesertTreasure)
		{
			var diamond = AncientTreasureProgress.diamond(stop);
			var route = diamond == null ? null : DesertTreasure.Route.valueOf(diamond.name());
			((DesertTreasure) helper).setTripRoute(route, diamond != null && diamond.placement == stop);
		}
		if (helper instanceof TheGeneralsShadow)
			((TheGeneralsShadow) helper).setPreferredScout(GeneralsShadowProgress.scout(stop));
		if (helper instanceof HazeelCult)
			((HazeelCult) helper).setPreferredValve(HazeelCultProgress.valve(stop));
		if (helper instanceof ClientOfKourend)
		{
			((ClientOfKourend) helper).setPreferredStore(KourendRoute.store(stop));
		}
		if (helper instanceof AKingdomDivided)
		{
			var house = KingdomRoute.house(stop);
			((AKingdomDivided) helper).setPreferredErrand(house == null ? null : AKingdomDivided.Errand.valueOf(house.name()));
		}
		if (helper instanceof MonkeyMadnessI)
		{
			((MonkeyMadnessI) helper).setCapeTrip(true);
		}
		if (helper instanceof HeroesQuest)
		{
			((HeroesQuest) helper).setPreferredProof(HeroesProgress.proof(stop));
		}
		if (helper instanceof DragonSlayerII)
		{
			var key = DragonSlayerTwoProgress.key(stop);
			((DragonSlayerII) helper).setTripPreference(key == null ? null : DragonSlayerII.KeyRoute.valueOf(key.name()),
				stop == Stop.D2_MAP_HAND);
		}
		if (helper instanceof DesertTreasureII)
		{
			var expedition = DesertTwoProgress.expedition(stop);
			((DesertTreasureII) helper).setTripExpedition(expedition == null ? null : expedition.ordinal());
		}
		if (helper instanceof AlfredGrimhandsBarcrawl)
			((AlfredGrimhandsBarcrawl) helper).setTripPub(BarcrawlProgress.pub(stop));
		if (helper instanceof GardenOfTranquillity)
			((GardenOfTranquillity) helper).setTripCheckpoint(stop.name());
		if (helper instanceof TempleOfIkov)
			((TempleOfIkov) helper).setTripCheckpoint(stop.name());
		if (helper instanceof DemonSlayer)
		{
			DemonSlayer.KeyRoute key;
			switch (stop.ordinal())
			{
				case CheckpointId.DEMON_ROVIN: key = DemonSlayer.KeyRoute.ROVIN; break;
				case CheckpointId.DEMON_DRAIN: case CheckpointId.DEMON_SEWER: key = DemonSlayer.KeyRoute.PRYSIN; break;
				case CheckpointId.DEMON_TRAIBORN: key = DemonSlayer.KeyRoute.TRAIBORN; break;
				default: key = null; break;
			}
			((DemonSlayer) helper).setPreferredKey(key);
		}
		if (helper instanceof TheFremennikTrials)
		{
			((TheFremennikTrials) helper).setTripTrial(FremennikProgress.trial(stop), stop == Stop.FR_LYRE_DROP);
		}
		if (helper instanceof BelowIceMountain)
			((BelowIceMountain) helper).setPreferredRecruit(BelowIceProgress.recruit(stop));
		if (helper instanceof MakingHistory)
		{
			MakingHistory.Errand errand = null;
			switch (stop.ordinal())
			{
				case CheckpointId.HISTORY_MERCHANT:
				case CheckpointId.HISTORY_DIG:
					errand = MakingHistory.Errand.MERCHANT;
					break;
				case CheckpointId.HISTORY_BLANIN:
				case CheckpointId.HISTORY_DRON:
					errand = MakingHistory.Errand.WARRIOR;
					break;
				case CheckpointId.HISTORY_DROALAK:
				case CheckpointId.HISTORY_MELINA:
				case CheckpointId.HISTORY_SCROLL:
					errand = MakingHistory.Errand.GHOST;
					break;
				default:
					break;
			}
			((MakingHistory) helper).setPreferredErrand(errand);
		}
		if (ownedGuide != helper || guides.getSelectedQuest() != helper)
		{
			if (ownedGuide != helper) resetGuidePreference();
			guides.startTripQuest(helper);
			ownedGuide = helper;
		}
		ownedStop = stop;
	}

	private void releaseGuide()
	{
		resetGuidePreference();
		if (ownedGuide != null && guides.getSelectedQuest() == ownedGuide)
		{
			guides.shutDownQuest(false);
		}
		ownedGuide = null;
		ownedStop = null;
	}

	private void resetGuidePreference()
	{
		if (ownedGuide instanceof MountainDaughter)
			((MountainDaughter) ownedGuide).setTripFoodBranch(false);
		if (ownedGuide instanceof TheFremennikIsles)
			((TheFremennikIsles) ownedGuide).setTripCheckpoint(null, false);
		if (ownedGuide instanceof TheFremennikExiles)
			((TheFremennikExiles) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof OlafsQuest)
			((OlafsQuest) ownedGuide).setTripRecovery(false, false, false);
		if (ownedGuide instanceof Contact)
			((Contact) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof BeneathCursedSands)
			((BeneathCursedSands) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof SpiritsOfTheElid)
			((SpiritsOfTheElid) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof EnlightenedJourney)
			((EnlightenedJourney) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof Watchtower)
			((Watchtower) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof MonkeyMadnessII)
			((MonkeyMadnessII) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof EaglesPeak)
			((EaglesPeak) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof ClockTower)
			((ClockTower) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof TheSlugMenace)
			((TheSlugMenace) ownedGuide).setTripAltar(null);
		if (ownedGuide instanceof AtFirstLight)
			((AtFirstLight) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof ElementalWorkshopI)
			((ElementalWorkshopI) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof ElementalWorkshopII)
			((ElementalWorkshopII) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof PrinceAliRescue)
			((PrinceAliRescue) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof TheGraveyard)
			((TheGraveyard) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof RagAndBoneManI)
			((RagAndBoneManI) ownedGuide).setTripWork(null);
		if (ownedGuide instanceof RagAndBoneManII)
			((RagAndBoneManII) ownedGuide).setTripWork(null, null);
		if (ownedGuide instanceof AlfredGrimhandsBarcrawl)
			((AlfredGrimhandsBarcrawl) ownedGuide).setTripPub(null);
		if (ownedGuide instanceof DesertTreasureII)
			((DesertTreasureII) ownedGuide).setTripExpedition(null);
		if (ownedGuide instanceof DesertTreasure)
			((DesertTreasure) ownedGuide).setTripRoute(null, false);
		if (ownedGuide instanceof TheGeneralsShadow)
			((TheGeneralsShadow) ownedGuide).setPreferredScout(null);
		if (ownedGuide instanceof HazeelCult)
			((HazeelCult) ownedGuide).setPreferredValve(null);
		if (ownedGuide instanceof TheFremennikTrials)
			((TheFremennikTrials) ownedGuide).setTripTrial(null, false);
		if (ownedGuide instanceof BelowIceMountain)
			((BelowIceMountain) ownedGuide).setPreferredRecruit(null);
		if (ownedGuide instanceof DragonSlayerII)
			((DragonSlayerII) ownedGuide).setTripPreference(null, false);
		if (ownedGuide instanceof GardenOfTranquillity)
			((GardenOfTranquillity) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof TempleOfIkov)
			((TempleOfIkov) ownedGuide).setTripCheckpoint(null);
		if (ownedGuide instanceof DemonSlayer)
			((DemonSlayer) ownedGuide).setPreferredKey(null);
	}

	/** A manual guide selection gives control back to the player until they Continue the trip. */
	public boolean suspendForManualGuide()
	{
		if (preferences == null || !preferences.active) return false;
		preferences.active = false;
		resetGuidePreference();
		ownedGuide = null;
		ownedStop = null;
		save();
		return true;
	}

	/** Undo a suspension when the selected guide had nothing to show. The next tick restores trip guidance. */
	public void resumeAfterFailedGuide()
	{
		if (preferences == null) return;
		preferences.active = true;
		save();
	}

	public boolean isActive()
	{
		return preferences != null && preferences.active;
	}

	public List<String> bankAdvice()
	{
		if (!isActive() || bankAdvice.isEmpty() || client.getGameState() != GameState.LOGGED_IN)
		{
			return List.of();
		}
		return bankOpen() ? bankAdvice : List.of();
	}

	private boolean bankOpen()
	{
		var bankWidget = client.getWidget(InterfaceID.Bankmain.ITEMS);
		return bankWidget != null && !bankWidget.isHidden();
	}

	/** Accept confirmed server updates to a bank already read during this character's session. */
	public void observeBankChange(Item[] items)
	{
		if (profile != null && profile.equals(config.getRSProfileKey()) && client.getGameState() == GameState.LOGGED_IN
			&& client.getAccountType() != AccountType.ULTIMATE_IRONMAN && (observedBank != null || bankOpen()))
		{
			observedBank = readStacks(items);
		}
	}

	private BankState bankState(boolean access, boolean open, boolean live)
	{
		return !access ? BankState.UNAVAILABLE : live ? BankState.LIVE : open ? BankState.LOADING
			: observedBank != null ? BankState.REMEMBERED : BankState.UNCHECKED;
	}

	public boolean hasRemainingStops()
	{
		return capePending || skillGatePending || !stops.isEmpty() || routeSearch != null && routeSearch.unresolved();
	}

	public List<String> inGameAdvice()
	{
		return isActive() && client.getGameState() == GameState.LOGGED_IN ? inGameAdvice : List.of();
	}

	private List<String> prepareInGameAdvice(Phase phase, String notice, Stop current, TripSupplies.Pack pack, TravelLeg transport)
	{
		if (phase == Phase.BLOCKED && !notice.isEmpty())
		{
			return List.of(notice);
		}
		if (phase != Phase.GUIDING)
		{
			return List.of();
		}
		var advice = new ArrayList<String>();
		if (transport != null)
		{
			advice.addAll(transport.overlay);
		}
		else if (RegionalRoute.plannerGuidance(current))
		{
			advice.add(current.location);
			advice.add(current.instruction);
		}
		appendPackingAdvice(advice, pack);
		return List.copyOf(advice);
	}

	private void appendPackingAdvice(List<String> advice, TripSupplies.Pack pack)
	{
		if (pack == null)
		{
			return;
		}
		if (pack.deposit > 0)
		{
			advice.add("Free " + pack.deposit + " inventory slots.");
		}
		boolean bankUnavailable = client.getAccountType() == AccountType.ULTIMATE_IRONMAN;
		String coinAdvice = pack.coinShortfallAdvice(bankUnavailable);
		if (!coinAdvice.isEmpty()) advice.add(coinAdvice);
		appendMissingSupply(advice, pack, pack.bankConfirmed || bankUnavailable);
		advice.addAll(pack.instructions);
	}

	private static void appendMissingSupply(List<String> advice, TripSupplies.Pack pack, boolean sourceKnown)
	{
		for (var entry : pack.entries)
		{
			if (!entry.isCoinShortfall() && (entry.getAction() == TripSupplies.Action.OBTAIN || entry.getAction() == TripSupplies.Action.BUY))
			{
				String quantity = entry.getQuantity() + " × " + entry.getName();
				advice.add(sourceKnown ? entry.getAction().label + " " + quantity : "Need " + quantity + " (bank stock unconfirmed)");
				break;
			}
		}
	}

	private static List<String> prepareBankAdvice(TripSupplies.Pack pack)
	{
		if (pack == null || !pack.bankConfirmed)
		{
			return List.of("Waiting for bank and inventory data.");
		}
		List<String> advice = new ArrayList<>();
		if (pack.deposit > 0)
		{
			advice.add("Free " + pack.deposit + " inventory slots first.");
		}
		advice.addAll(pack.withdrawals);
		if (pack.withdrawals.isEmpty())
		{
			advice.add("No withdrawals needed for this trip.");
		}
		String coinAdvice = pack.coinShortfallAdvice(false);
		if (!coinAdvice.isEmpty()) advice.add(coinAdvice);
		appendMissingSupply(advice, pack, true);
		return List.copyOf(advice);
	}

	private List<TripSupplies.Stack> read(int containerId)
	{
		ItemContainer container = client.getItemContainer(containerId);
		if (container == null)
		{
			return null;
		}
		return readStacks(container.getItems());
	}

	private List<TripSupplies.Stack> readStacks(Item[] contents)
	{
		List<TripSupplies.Stack> items = new ArrayList<>();
		for (Item item : contents)
		{
			if (item.getId() > 0 && item.getQuantity() > 0)
			{
				boolean noted = client.getItemDefinition(item.getId()).getNote() != -1;
				items.add(new TripSupplies.Stack(item.getId(), item.getQuantity(), noted));
			}
		}
		return items;
	}

	private static CheckpointPlanner.TravelAccess travelAccess(HouseRoute houses, GnomeRoute gnome, RegionalRoute regional,
		boolean instanced, TripSupplies.Pack pack)
	{
		return CheckpointPlanner.observeTravel(houses, gnome, regional, instanced).project(Set.of(), true)
			.reserveCheckpointCoins(AlKharidTravel.committedCoins(pack));
	}

	private static TravelLeg leaveFoundry(WorldPoint player)
	{
		return new TravelLeg(player, FoundryProgress.ENTRANCE, "Giants’ Foundry exit",
			"Leave Giants’ Foundry through the cave entrance to return to the plateau.", "Leave Giants’ Foundry", 12);
	}

	private void publishCape(boolean conflict, TripSupplies.Snapshot supplies, List<TripSupplies.Stack> equipment,
		boolean bankOpen, BankState bankState, WorldPoint player, HouseRoute houses, GnomeRoute gnome, RegionalRoute regional, boolean instanced)
	{
		releaseGuide();
		stops = List.of();
		needsCookConfirmation = false;
		waitingForCookInventory = false;
		bankAdvice = List.of();
		inGameAdvice = List.of();
		capeOwned |= CapeCompletion.observedCape(supplies);
		capePending = !capeOwned;
		if (capeOwned)
		{
			var complete = new TripPresentation(profile, Phase.COMPLETE, "Quest point cape confirmed.", null, List.of(),
				null, null, preferences.active, false, false, saveFailed, List.of(), questPointProgress(), preferences.preferredRewardSkills);
			SwingUtilities.invokeLater(() -> panel.update(complete));
			return;
		}

		boolean bankAvailable = supplies != null && supplies.bank.isPresent();
		capeBankChecked |= bankAvailable;
		boolean containersReady = supplies != null && equipment != null;
		boolean checkBank = containersReady && supplies.bankAccess && !capeBankChecked;
		boolean coinsShort = containersReady && !checkBank && (bankAvailable || !supplies.bankAccess)
			&& (long) supplies.carried(ItemID.COINS) + (bankAvailable ? supplies.banked(ItemID.COINS) : 0) < CapeCompletion.PRICE;
		boolean bankCoins = containersReady && supplies.bankAccess && bankState != BankState.LIVE
			&& !coinsShort && supplies.carried(ItemID.COINS) < CapeCompletion.PRICE;
		boolean goingToBank = checkBank || bankCoins;
		var pack = !containersReady || checkBank ? null : TripSupplies.capePack(supplies);
		String location = goingToBank && CorsairProgress.cove(player) ? "Corsair Cove bank"
			: goingToBank ? "Draynor Village bank" : "Wise Old Man’s house, Draynor Village";
		var target = goingToBank && CorsairProgress.cove(player) ? CorsairProgress.YUSUF_BANK
			: goingToBank ? CapeCompletion.DRAYNOR_BANK : CapeCompletion.SELLER;
		String instruction = !containersReady ? "Wait for inventory and equipment data."
			: checkBank ? "Open your bank to check for a stored Quest point cape and confirm your coins."
			: coinsShort ? "Earn the remaining coins, then buy the Quest point cape and hood for 99,000 coins."
			: bankCoins ? "Open a bank to withdraw the coins needed to buy the cape."
			: "Talk to the Wise Old Man to buy the Quest point cape and hood for 99,000 coins.";
		var transport = !containersReady || bankOpen || coinsShort ? null
			: CheckpointPlanner.travelLeg(player, target, travelAccess(houses, gnome, regional, instanced, pack));
		if (transport != null)
		{
			location = transport.location;
			instruction = transport.instruction;
		}
		Phase phase = conflict ? Phase.BLOCKED : preferences.active ? Phase.GUIDING : Phase.PAUSED;
		if (phase == Phase.GUIDING)
		{
			if (bankOpen) bankAdvice = prepareBankAdvice(bankState == BankState.LIVE ? pack : null);
			var advice = new ArrayList<String>();
			if (transport != null) advice.addAll(transport.overlay);
			else advice.addAll(List.of(location, instruction));
			appendPackingAdvice(advice, pack);
			inGameAdvice = List.copyOf(advice);
		}
		var packing = new Packing(pack, bankState, bankOpen, supplies == null ? 0 : supplies.inventory.size(),
			equipment == null ? null : equipment.size());
		var snapshot = new TripPresentation(profile, phase, conflict ? "Turn off stock Quest Helper to use QuestWeaver guidance." : "",
			new CurrentAction(null, instruction, location), List.of(), packing, null, preferences.active, false, false, saveFailed, List.of(), questPointProgress(), preferences.preferredRewardSkills);
		SwingUtilities.invokeLater(() -> panel.update(snapshot));
	}

	private QuestPointProgress questPointProgress()
	{
		return new QuestPointProgress(client.getVarpValue(VarPlayerID.QP), client.getVarbitValue(VarbitID.QP_MAX));
	}

	private void publish(Stop current, boolean conflict, List<List<Stop>> chains,
		TripSupplies.Pack pack, boolean bankOpen, BankState bankState, int slots, Integer equipped, boolean heldLamp,
		Map<Stop, String> gated, RunecraftRoute runecraft, QuestState runeState, TravelLeg transport,
		boolean wrongSpellbook, int heldKourendLamps, boolean miningRewardUnlocksTale, List<SkillGap> skillGaps,
		TripSupplies.Snapshot supplies, RegionalRoute regional)
	{
		Phase phase;
		String notice = miningRewardUnlocksTale ? "The 500 Mining XP reward projects level 10 for Tale of the Righteous."
			: runecraft == null ? "" : runecraft.notice(runeState, current);
		boolean canRestore = !preferences.skipped.isEmpty();
		if (current == null)
		{
			phase = !chains.isEmpty() && canRestore ? Phase.SKIPPED
				: !gated.isEmpty() || !chains.isEmpty() ? Phase.BLOCKED : Phase.COMPLETE;
			if (phase == Phase.BLOCKED && notice.isEmpty())
			{
				if (gated.isEmpty()) notice = "The remaining route is waiting for a prerequisite.";
				else
				{
					Stop blocked = skillGaps.stream().map(SkillGap::getCheckpoint).filter(gated::containsKey).min(Stop::compareTo)
						.orElseGet(() -> gated.keySet().iterator().next());
					notice = blocked.quest.getName() + ". " + gated.get(blocked);
				}
			}
		}
		else if (conflict || needsCookConfirmation || waitingForCookInventory)
		{
			phase = Phase.BLOCKED;
			notice = conflict ? "Turn off stock Quest Helper to use QuestWeaver guidance."
				: needsCookConfirmation ? "Ask what the Cook still needs, then confirm his list."
				: "Waiting for inventory data to check the Cook’s ingredients.";
		}
		else if (wrongSpellbook)
		{
			phase = Phase.BLOCKED;
			notice = "Switch to the standard spellbook to cast Fire Bolt or a stronger fire spell on the ice.";
		}
		else
		{
			phase = preferences.active ? Phase.GUIDING : Phase.PAUSED;
		}

		var held = heldRewards(heldLamp, heldKourendLamps, supplies, regional);
		var capeRewards = capeRewards(regional);
		var lamps = lampRecommendations(skillGaps, capeRewards.gaps(), held, regional);
		// Without inventory data, a held reward would look new once the inventory loads.
		var rewards = supplies == null ? null : capeRewards.plan(lamps, held, preferences.preferredRewardSkills);
		skillGatePending = current == null && phase == Phase.BLOCKED && !skillGaps.isEmpty() && !conflict;
		inGameAdvice = conflict ? List.of() : prepareInGameAdvice(phase, notice, current, pack, transport);
		var currentLamp = current != null && phase == Phase.GUIDING && transport == null
			? lamps.stream().filter(lamp -> lamp.getReward().checkpoint == current
				|| current == Stop.TC_LAMP && lamp.getReward() == QuestLampPlan.Reward.ANTIQUE).findFirst().orElse(null) : null;
		// Interrupt the skill gate message only for a reward that helps with it or goes to a starred skill.
		var gateLamp = !skillGatePending ? null : lamps.stream().filter(lamp ->
			preferences.preferredRewardSkills.contains(lamp.getTarget().getSkill())
				|| skillGaps.stream().anyMatch(gap -> gap.getSkill() == lamp.getTarget().getSkill())).findFirst().orElse(null);
		if (gateLamp != null)
		{
			inGameAdvice = List.of(gateLamp.instruction(), gateLamp.outcome());
		}
		else if (currentLamp != null)
		{
			inGameAdvice = List.of(currentLamp.instruction(), currentLamp.outcome());
		}
		CurrentAction action = current == null ? null : transport != null
			? new CurrentAction(current.quest, transport.instruction, transport.location) : currentLamp != null
				? new CurrentAction(current.quest, currentLamp.instruction(), current.location) : currentAction(current);
		var route = TripPresentation.route(chains, stops, preferences.skipped, gated);
		Packing packing = current == null ? null : new Packing(pack, bankState, bankOpen, slots, equipped);
		var snapshot = new TripPresentation(profile, phase, notice, action, route, packing, rewards,
			preferences.active, canRestore, needsCookConfirmation && !conflict, saveFailed, lamps, questPointProgress(), preferences.preferredRewardSkills);
		SwingUtilities.invokeLater(() -> panel.update(snapshot));
	}

	private CurrentAction currentAction(Stop current)
	{
		String instruction = current.instruction;
		String location = current.location;
		QuestHelper helper = guides.getSelectedQuest();
		if (ownedStop == current && helper == ownedGuide && helper != null && helper.getCurrentStep() != null)
		{
			var step = helper.getCurrentStep().getActiveStep();
			if (step != null && step.getText() != null && !step.getText().isEmpty())
			{
				instruction = Text.removeTags(String.join(" ", step.getText()));
			}
			if (step instanceof DetailedQuestStep)
			{
				var point = ((DetailedQuestStep) step).getDefinedPoint();
				if (point != null)
				{
					location = TripPresentation.location(current, point.getWorldPoint());
				}
			}
		}
		return new CurrentAction(current.quest, instruction, location);
	}

	private CapeRewards capeRewards(RegionalRoute regional)
	{
		var unfinished = EnumSet.noneOf(QuestHelperQuest.class);
		for (var quest : CapeRewards.quests())
		{
			// The regional route has already read most of these quests this tick.
			var state = regional == null ? null : regional.observedState(quest);
			if ((state == null ? quest.getState(client) : state) != QuestState.FINISHED) unfinished.add(quest);
		}
		var experience = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : Skill.values()) experience.put(skill, client.getSkillExperience(skill));
		return new CapeRewards(experience, unfinished);
	}

	/** Rewards in the inventory, plus dialogue choices the player can claim now. */
	private Map<QuestLampPlan.Reward, Integer> heldRewards(boolean heldLamp, int heldKourendLamps,
		TripSupplies.Snapshot supplies, RegionalRoute regional)
	{
		if (supplies == null) return Map.of();
		boolean members = client.getWorldType().contains(WorldType.MEMBERS);
		var carried = new EnumMap<QuestLampPlan.Reward, Integer>(QuestLampPlan.Reward.class);
		for (var reward : QuestLampPlan.Reward.values())
		{
			int count;
			switch (reward)
			{
				case X_MARKS:
					count = heldLamp ? 1 : 0;
					break;
				case KOUREND:
					count = members ? heldKourendLamps : 0;
					break;
				case ERNEST:
				case ARRAV:
				case ROMEO:
				case DEMON:
				case KNIGHTS:
				case MUDFOOT:
					count = supplies.carried(reward.itemId);
					break;
				case MILK:
					count = regional.milkLamp ? 1 : 0;
					break;
				case LEAF:
					count = regional.leafLamp ? 1 : 0;
					break;
				case STORM:
					count = members && client.getVarbitValue(VarbitID.AGRITH_QUEST) == 124
						&& QuestHelperQuest.SHADOW_OF_THE_STORM.getState(client) == QuestState.IN_PROGRESS ? 1 : 0;
					break;
				case ISLES:
					// Present one choice at a time so the next one uses the XP observed after the first.
					int islesStage = client.getVarbitValue(VarbitID.FRIS_QUEST);
					count = members && islesStage >= 330 && islesStage <= 332
						&& QuestHelperQuest.THE_FREMENNIK_ISLES.getState(client) == QuestState.IN_PROGRESS ? 1 : 0;
					break;
				case TOURIST:
					int touristStage = client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId());
					count = members && touristStage >= 27 && touristStage <= 29
						&& QuestHelperQuest.THE_TOURIST_TRAP.getState(client) == QuestState.IN_PROGRESS ? 1 : 0;
					break;
				case GRAVEYARD:
					count = regional != null && regional.graveyard != null ? regional.graveyard.carriedLamps : 0;
					break;
				case HALLOW_TOME:
					count = members ? HallowvaleProgress.chaptersIn(supplies) : 0;
					break;
				case LEGENDS:
					// Read the next choice from Radimus's dialogue progress after each observed award.
					int legendsStage = client.getVarpValue(QuestVarPlayer.QUEST_LEGENDS_QUEST.getId());
					count = members && legendsStage >= 50 && legendsStage <= 65
						&& QuestHelperQuest.LEGENDS_QUEST.getState(client) == QuestState.IN_PROGRESS ? 1 : 0;
					break;
				case KINGDOM:
					// Fullore can hand out a second lamp using the former miniquest's separate item ID.
					count = members ? supplies.carried(reward.itemId) + supplies.carried(ItemID.ARCHITECTURAL_ALLIANCE_LAMP) : 0;
					break;
				case DAWN:
					count = members && supplies.carried(reward.itemId) > 0
						&& QuestHelperQuest.THE_FINAL_DAWN.getState(client) == QuestState.FINISHED ? 1 : 0;
					break;
				default:
					count = members ? supplies.carried(reward.itemId) : 0;
					break;
			}
			if (count > 0) carried.put(reward, count);
		}
		return carried;
	}

	private List<QuestLampPlan.Recommendation> lampRecommendations(List<SkillGap> gaps, List<SkillGap> capeGaps,
		Map<QuestLampPlan.Reward, Integer> carried, RegionalRoute regional)
	{
		if (carried.isEmpty()) return List.of();
		boolean members = client.getWorldType().contains(WorldType.MEMBERS);
		var eligible = members ? EnumSet.allOf(Skill.class) : EnumSet.of(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE,
			Skill.HITPOINTS, Skill.RANGED, Skill.PRAYER, Skill.MAGIC, Skill.COOKING, Skill.WOODCUTTING, Skill.FISHING,
			Skill.FIREMAKING, Skill.CRAFTING, Skill.SMITHING, Skill.MINING, Skill.RUNECRAFT);
		eligible.remove(Skill.OVERALL);
		// Keep skill choices conservative until the character has unlocked the corresponding skill.
		if (QuestHelperQuest.RUNE_MYSTERIES.getState(client) != QuestState.FINISHED) eligible.remove(Skill.RUNECRAFT);
		if (QuestHelperQuest.DRUIDIC_RITUAL.getState(client) != QuestState.FINISHED) eligible.remove(Skill.HERBLORE);
		if (QuestHelperQuest.PANDEMONIUM.getState(client) != QuestState.FINISHED) eligible.remove(Skill.SAILING);
		var targets = new ArrayList<>(gaps);
		if (regional != null && !preferences.preferredRewardSkills.isEmpty())
		{
			// A preferred skill can open a ready quest now, even if another quest projects the same XP later.
			for (var target : regional.preferredRewardGaps(preferences.preferredRewardSkills))
				if (gaps.stream().noneMatch(gap -> gap.getCheckpoint() == target.getCheckpoint() && gap.getSkill() == target.getSkill()))
					targets.add(target);
		}
		var advice = QuestLampPlan.plan(targets, capeGaps, eligible, carried, client::getRealSkillLevel, preferences.preferredRewardSkills);
		if (regional == null || !carried.containsKey(QuestLampPlan.Reward.TOURIST)) return advice;

		// An available dialogue reward can target a future skill gate even while that quest still has prerequisites.
		var tourist = advice.stream().filter(recommendation -> recommendation.getReward() == QuestLampPlan.Reward.TOURIST)
			.findFirst().orElse(null);
		boolean helpsRoute = tourist != null && targets.contains(tourist.getTarget());
		if (tourist != null && (preferences.preferredRewardSkills.contains(tourist.getTarget().getSkill())
			|| helpsRoute && preferences.preferredRewardSkills.isEmpty())) return advice;
		int stage = client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId());
		var future = QuestLampPlan.plan(regional.touristFutureGaps(stage), eligible, Map.of(QuestLampPlan.Reward.TOURIST, 1),
			client::getRealSkillLevel, preferences.preferredRewardSkills);
		if (future.isEmpty() || helpsRoute && !preferences.preferredRewardSkills.contains(future.get(0).getTarget().getSkill()))
			return advice;
		var recommendations = new ArrayList<QuestLampPlan.Recommendation>();
		for (var recommendation : advice)
		{
			if (recommendation.getReward() != QuestLampPlan.Reward.TOURIST) recommendations.add(recommendation);
		}
		recommendations.add(future.get(0));
		return List.copyOf(recommendations);
	}

	void toggle(String expected)
	{
		change(expected, prefs -> {
			if (prefs.active) prefs.active = false;
			else resumeFromManualGuide(prefs);
		});
	}

	void resume(String expected)
	{
		change(expected, this::resumeFromManualGuide);
	}

	private void resumeFromManualGuide(TripPreferences prefs)
	{
		if (!prefs.active && ownedGuide == null && guides.getSelectedQuest() != null)
		{
			guides.stopGuidance();
		}
		prefs.active = true;
	}

	void skip(String expected)
	{
		change(expected, prefs -> {
			if (tutorialStop == null && !stops.isEmpty() && (routeSearch == null || !routeSearch.unresolved()))
			{
				prefs.skipped.add(stops.get(0));
			}
		});
	}

	void resetSkipped(String expected)
	{
		change(expected, prefs -> prefs.skipped.clear());
	}

	void confirmCook(String expected, int delivered)
	{
		change(expected, prefs -> {
			if (needsCookConfirmation)
			{
				checkedCookThisSession = true;
				prefs.cookDeliveries |= delivered;
			}
		});
	}

	/** Changes one skill at a time so quick clicks on several stars all count. */
	void starRewardSkill(String expected, Skill skill, boolean starred)
	{
		change(expected, prefs -> {
			var skills = EnumSet.noneOf(Skill.class);
			skills.addAll(prefs.preferredRewardSkills);
			if (starred) skills.add(skill);
			else skills.remove(skill);
			prefs.preferredRewardSkills = Set.copyOf(skills);
		});
	}

	void preferRewardSkills(String expected, Set<Skill> selected)
	{
		var skills = Set.copyOf(selected);
		change(expected, prefs -> prefs.preferredRewardSkills = skills);
	}

	private void change(String expected, Consumer<TripPreferences> action)
	{
		thread.invokeLater(() -> {
			if (expected != null && expected.equals(profile) && Objects.equals(profile, config.getRSProfileKey())
				&& client.getGameState() == GameState.LOGGED_IN)
			{
				action.accept(preferences);
				if (!preferences.active)
				{
					releaseGuide();
				}
				save();
			}
		});
	}

	private void save()
	{
		try
		{
			store.save(profile, preferences);
			saveFailed = false;
		}
		catch (IOException e)
		{
			saveFailed = true;
			log.warn("Unable to save local QuestWeaver preferences", e);
		}
	}

	private static CooksAssistant cook()
	{
		return (CooksAssistant) QuestHelperQuest.COOKS_ASSISTANT.getQuestHelper();
	}
}
