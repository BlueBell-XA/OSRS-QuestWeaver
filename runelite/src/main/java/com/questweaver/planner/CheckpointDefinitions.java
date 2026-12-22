package com.questweaver.planner;

import static com.questweaver.planner.LumbridgeTrip.*;

import com.questhelper.helpers.quests.clientofkourend.ClientOfKourend.Store;
import com.questhelper.questinfo.QuestHelperQuest;
import net.runelite.api.coords.WorldPoint;

/** Checkpoint metadata grouped by name to keep JVM method sizes below the bytecode limit. */
final class CheckpointDefinitions
{
	private CheckpointDefinitions() {}

	static final class Definition
	{
		final QuestHelperQuest quest;
		final String title;
		final String location;
		final String instruction;
		final WorldPoint destination;

		Definition(QuestHelperQuest quest, String title, String location, String instruction, WorldPoint destination)
		{
			this.quest = quest;
			this.title = title;
			this.location = location;
			this.instruction = instruction;
			this.destination = destination;
		}
	}

	static Definition forName(String name)
	{
		if (name.startsWith("FFG_") || name.startsWith("GRIM_") || name.startsWith("TRIO_")) return finalCapeDefinitions(name);
		if (name.startsWith("GA_") || name.startsWith("MBA_") || name.startsWith("WOTW_")) return kebosAndLumbridgeDefinitions(name);
		if (name.startsWith("LEAF_") || name.startsWith("ANTI_") || name.startsWith("MILK_")) return leafAndMuseumsDefinitions(name);
		if (name.startsWith("SOUL_") || name.startsWith("TOL_")) return soulAndTowerDefinitions(name);
		if (name.startsWith("RAG1_") || name.startsWith("RAG2_")) return RagBoneProgress.definition(name);
		if (name.startsWith("RAG3_")) return ragThirdDefinitions(name);
		if (name.startsWith("THR_") || name.startsWith("ROY_")) return miscDefinitions(name);
		if (name.startsWith("MD_")) return mountainDefinitions(name);
		if (name.startsWith("FI_")) return islesDefinitions(name);
		if (name.startsWith("FX_")) return exilesDefinitions(name);
		if (name.startsWith("OL_")) return olafDefinitions(name);
		if (name.startsWith("GY_")) return graveyardDefinitions(name);
		if (name.startsWith("ALI_")) return princeAliDefinitions(name);
		if (name.startsWith("CT_")) return contactDefinitions(name);
		if (name.startsWith("BCS_")) return cursedSandsDefinitions(name);
		if (name.startsWith("ELID_")) return elidDefinitions(name);
		if (name.startsWith("EJ_")) return journeyDefinitions(name);
		if (name.startsWith("WT_")) return watchtowerDefinitions(name);
		if (name.startsWith("MM2_")) return monkeyMadnessTwoDefinitions(name);
		if (name.startsWith("EP_")) return eaglesPeakDefinitions(name);
		if (name.startsWith("AFL_")) return atFirstLightDefinitions(name);
		if (name.startsWith("EW1_")) return elementalWorkshopOneDefinitions(name);
		if (name.startsWith("EW2_")) return elementalWorkshopTwoDefinitions(name);
		if (name.startsWith("CW_") || name.startsWith("MONK_") || name.startsWith("TOT_")) return ardougneDefinitions(name);
		if (name.startsWith("SEA_") || name.startsWith("SM_")) return witchavenDefinitions(name);
		if (name.startsWith("TT_") || name.startsWith("RR_")) return conchDefinitions(name);
		if (name.startsWith("PT_") || name.startsWith("CA_") || name.startsWith("CQ_")) return earlySailingDefinitions(name);
		if (name.startsWith("HMI_") || name.startsWith("MOR_") || name.startsWith("SHF_")) return southernMorytaniaDefinitions(name);
		if (name.startsWith("DAD_") || name.startsWith("RUFF_") || name.startsWith("BAW_")) return varrockDefinitions(name);
		if (name.startsWith("MYS_") || name.startsWith("CORS_") || name.startsWith("FDR_")) return southernMainlandDefinitions(name);
		if (name.startsWith("OBS_") || name.startsWith("SCR_") || name.startsWith("RAT_")) return observatoryAndAnimalsDefinitions(name);
		switch (name.charAt(0))
		{
			case 'A': return definitionsA(name);
			case 'B': return definitionsB(name);
			case 'C': return definitionsC(name);
			case 'D': return definitionsD(name);
			case 'E': return definitionsE(name);
			case 'F': return definitionsF(name);
			case 'G': return definitionsG(name);
			case 'H': return definitionsH(name);
			case 'I': return definitionsI(name);
			case 'J': return definitionsJ(name);
			case 'K': return definitionsK(name);
			case 'L': return definitionsL(name);
			case 'M': return definitionsM(name);
			case 'N': return definitionsN(name);
			case 'P': return definitionsP(name);
			case 'Q': return definitionsQ(name);
			case 'R': return definitionsR(name);
			case 'S': return definitionsS(name);
			case 'T': return definitionsT(name);
			case 'U': return definitionsU(name);
			case 'V': return definitionsV(name);
			case 'W': return definitionsW(name);
			case 'Z': return zogreDefinitions(name);
			default: throw unknown(name);
		}
	}

	private static Definition finalCapeDefinitions(String name)
	{
		switch (name)
		{
			case "FFG_VOYAGE": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Sail to Wyrmscraig", "Wyrmscraig north dock",
				"Use your own raft or skiff and sail to the north dock. A sloop cannot enter the quest cavern.", new WorldPoint(2569, 2298, 0));
			case "FFG_FFION": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Ask Ffion for permission", "Wyrmscraig north dock",
				"Disembark and speak to Ffion before walking to Auchrie.", new WorldPoint(2575, 2296, 0));
			case "FFG_START": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Speak to Cormac", "Auchrie village",
				"Ask Cormac about the disappearances.", new WorldPoint(2576, 2255, 0));
			case "FFG_MURIEL": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Speak to Muriel", "Auchrie village",
				"Ask Muriel about Keenan and the sunstone.", new WorldPoint(2587, 2256, 0));
			case "FFG_TOOLS": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Collect missing tools", "Wyrmscraig crafting tent",
				"Search the coastal tent for any missing pickaxe, hammer or chisel.", new WorldPoint(2599, 2223, 0));
			case "FFG_MONOLITH": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Inspect the sunstone monolith", "Wyrmscraig east coast",
				"Inspect the coastal monolith near the crafting tent.", new WorldPoint(2598, 2247, 0));
			case "FFG_MINE": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Mine a piece of sunstone", "Wyrmscraig east coast",
				"Mine a fragment from the monolith.", new WorldPoint(2598, 2247, 0));
			case "FFG_CORE": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Make a sunstone core", "Inventory",
				"Use a chisel on the fragment with a hammer in your inventory.", null);
			case "FFG_HAT": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Investigate Keenan’s hat", "Wyrmscraig south-west coast",
				"Investigate the hat on the basalt column. Bring the sunstone core.", new WorldPoint(2556, 2198, 0));
			case "FFG_CORMAC": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Report the hat to Cormac", "Auchrie village",
				"Speak to Cormac after investigating the hat.", new WorldPoint(2576, 2255, 0));
			case "FFG_CAVERN": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Sail into Wyrmscraig Cavern", "Wyrmscraig south-west coast",
				"Take your own raft or skiff into the cavern alone and disembark at the gangplank.", new WorldPoint(2562, 2203, 0));
			case "FFG_MORTIMER": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Meet Mortimer", "Wyrmscraig Cavern dock",
				"Speak to Mortimer on the gangplank.", new WorldPoint(2601, 8608, 0));
			case "FFG_TROLLS": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Defeat the three trolls", "Wyrmscraig Cavern",
				"Defeat the three trolls near Mortimer.", new WorldPoint(2592, 8607, 0));
			case "FFG_TROLL_REPORT": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Report the trolls to Mortimer", "Wyrmscraig Cavern dock",
				"Speak to Mortimer after the three kills.", new WorldPoint(2601, 8608, 0));
			case "FFG_GOLEM": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Inspect the broken golem", "Wyrmscraig Cavern cathedral",
				"Investigate the inactive golem north of the dock.", new WorldPoint(2573, 8650, 0));
			case "FFG_REPAIR": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Repair the broken golem", "Wyrmscraig Cavern cathedral",
				"Use your sunstone core on the golem.", new WorldPoint(2573, 8650, 0));
			case "FFG_CHEST": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Investigate the cathedral chest", "Wyrmscraig Cavern cathedral",
				"Use the guide for the directional lock, then collect the ancient core and primer.", new WorldPoint(2567, 8660, 0));
			case "FFG_EXTRACT": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Recover the staircase key", "Inventory",
				"Use a chisel on the ancient sunstone core, or use its Destroy option, to recover the staircase key.", null);
			case "FFG_STAIRS": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Climb the cathedral staircase", "Wyrmscraig Cavern cathedral",
				"Bring combat gear. Take the staircase to the Mad Angel.", new WorldPoint(2576, 8657, 0));
			case "FFG_ANGEL": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Defeat the Mad Angel", "Wyrmscraig cathedral",
				"Use the encounter guide for combat cues and mechanics.", new WorldPoint(2533, 2216, 0));
			case "FFG_BODY": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Search the body in the church", "Wyrmscraig cathedral",
				"Search Keenan’s body to obtain the final letter.", new WorldPoint(2529, 2215, 0));
			case "FFG_LETTER": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Read the final letter", "Inventory",
				"Read the final letter from the church.", null);
			case "FFG_FINISH": return new Definition(QuestHelperQuest.FALLEN_FROM_GRACE, "Report back to Cormac", "Auchrie village",
				"Return to Cormac after reading the letter.", new WorldPoint(2576, 2255, 0));
			case "GRIM_START": return new Definition(QuestHelperQuest.GRIM_TALES, "Speak to Sylas", "Taverley",
				"Agree to help Sylas.", new WorldPoint(2892, 3454, 0));
			case "GRIM_GRIFFIN": return new Definition(QuestHelperQuest.GRIM_TALES, "Speak to Grimgnash", "White Wolf Mountain",
				"Tell the story that puts Grimgnash to sleep.", new WorldPoint(2862, 3511, 0));
			case "GRIM_FEATHER": return new Definition(QuestHelperQuest.GRIM_TALES, "Take a griffin feather", "White Wolf Mountain",
				"Steal a feather while Grimgnash sleeps. Thieving 58 is needed here.", new WorldPoint(2864, 3510, 0));
			case "GRIM_FEATHER_REPORT": return new Definition(QuestHelperQuest.GRIM_TALES, "Give Sylas the feather", "Taverley",
				"Hand the griffin feather to Sylas.", new WorldPoint(2892, 3454, 0));
			case "GRIM_WALL": return new Definition(QuestHelperQuest.GRIM_TALES, "Climb the crumbling wall", "Rupert’s tower",
				"Use the wall south-east of Goblin Village. Agility 59 is needed.", new WorldPoint(2971, 3462, 0));
			case "GRIM_PIPE": return new Definition(QuestHelperQuest.GRIM_TALES, "Speak through the drainpipe", "Rupert’s tower",
				"Speak to Rupert through the pipe until he drops his beard.", new WorldPoint(2966, 3465, 0));
			case "GRIM_BEARD": return new Definition(QuestHelperQuest.GRIM_TALES, "Climb the beard", "Rupert’s tower",
				"Use the dropped beard to reach Rupert.", new WorldPoint(2968, 3464, 0));
			case "GRIM_RUPERT": return new Definition(QuestHelperQuest.GRIM_TALES, "Speak to Rupert", "Rupert’s tower window",
				"Speak to Rupert at the window and climb back down.", new WorldPoint(2968, 3467, 2));
			case "GRIM_MIAZRQA": return new Definition(QuestHelperQuest.GRIM_TALES, "Speak to Miazrqa", "Rupert’s tower",
				"Ask Miazrqa about her pendant.", new WorldPoint(2968, 3473, 0));
			case "GRIM_BASEMENT": return new Definition(QuestHelperQuest.GRIM_TALES, "Enter the witch’s basement", "Witch’s house in Taverley",
				"Use the house key if needed, then go down the ladder.", new WorldPoint(2907, 3476, 0));
			case "GRIM_PIANO": return new Definition(QuestHelperQuest.GRIM_TALES, "Open the piano compartment", "Witch’s basement",
				"Use the guide at the piano, then search the compartment.", new WorldPoint(2908, 9870, 0));
			case "GRIM_SEARCH": return new Definition(QuestHelperQuest.GRIM_TALES, "Search the opened piano", "Witch’s basement",
				"Take the recipe and ingredients from the opened compartment.", new WorldPoint(2908, 9870, 0));
			case "GRIM_ROOT": return new Definition(QuestHelperQuest.GRIM_TALES, "Recover replacement ogleroot", "Witch’s house sewer",
				"Enter the manhole near the front door and collect shrunk ogleroot from Experiment No. 2.", new WorldPoint(2900, 3473, 0));
			case "GRIM_BREW": return new Definition(QuestHelperQuest.GRIM_TALES, "Make the remaining shrinking potions", "Inventory",
				"Add shrunk ogleroot to each required unfinished tarromin potion. Keep one shrinking potion for the beanstalk.", null);
			case "GRIM_SHRINK": return new Definition(QuestHelperQuest.GRIM_TALES, "Shrink inside the witch’s house", "Witch’s house in Taverley",
				"Drink one shrinking potion in the southern room. Keep the second potion.", new WorldPoint(2903, 3466, 0));
			case "GRIM_MOUSE": return new Definition(QuestHelperQuest.GRIM_TALES, "Retrieve the pendant from the mouse area", "Witch’s house mouse area",
				"Use the guide for the nail climbs and recover Miazrqa’s pendant.", new WorldPoint(2279, 5555, 3));
			case "GRIM_PENDANT": return new Definition(QuestHelperQuest.GRIM_TALES, "Return the pendant to Miazrqa", "Rupert’s tower",
				"Return the pendant and ask Miazrqa to release Rupert.", new WorldPoint(2968, 3473, 0));
			case "GRIM_HELMET": return new Definition(QuestHelperQuest.GRIM_TALES, "Collect Rupert’s helmet", "Rupert’s tower",
				"Speak to the freed Rupert for his helmet.", new WorldPoint(2968, 3475, 0));
			case "GRIM_HELMET_REPORT": return new Definition(QuestHelperQuest.GRIM_TALES, "Give Sylas the helmet", "Taverley",
				"Give Sylas Rupert’s helmet and continue for the magic beans.", new WorldPoint(2892, 3454, 0));
			case "GRIM_BEANS": return new Definition(QuestHelperQuest.GRIM_TALES, "Collect the magic beans", "Taverley",
				"Continue talking to Sylas until he gives you the beans.", new WorldPoint(2892, 3454, 0));
			case "GRIM_PLANT": return new Definition(QuestHelperQuest.GRIM_TALES, "Plant the magic beans", "South-east Taverley",
				"Plant them in the earth mound with a seed dibber if required.", new WorldPoint(2922, 3425, 0));
			case "GRIM_WATER": return new Definition(QuestHelperQuest.GRIM_TALES, "Water the magic beans", "South-east Taverley",
				"Water the planted beans.", new WorldPoint(2922, 3425, 0));
			case "GRIM_CLOUD": return new Definition(QuestHelperQuest.GRIM_TALES, "Climb the beanstalk", "South-east Taverley",
				"Climb with combat gear and food for Glod.", new WorldPoint(2922, 3425, 0));
			case "GRIM_GLOD": return new Definition(QuestHelperQuest.GRIM_TALES, "Defeat Glod", "Above the beanstalk",
				"Defeat the level 138 cloud giant, who can drain Prayer and switch off protection prayers.", new WorldPoint(2144, 5533, 3));
			case "GRIM_GOBLIN": return new Definition(QuestHelperQuest.GRIM_TALES, "Collect the golden goblin", "Above the beanstalk",
				"Take the golden goblin after the fight.", new WorldPoint(2144, 5533, 3));
			case "GRIM_GOLD_REPORT": return new Definition(QuestHelperQuest.GRIM_TALES, "Bring Sylas the golden goblin", "Taverley",
				"Give Sylas the golden goblin.", new WorldPoint(2892, 3454, 0));
			case "GRIM_SHRINK_BEAN": return new Definition(QuestHelperQuest.GRIM_TALES, "Shrink the beanstalk", "South-east Taverley",
				"Use the saved shrinking potion on the stalk.", new WorldPoint(2922, 3425, 0));
			case "GRIM_CHOP": return new Definition(QuestHelperQuest.GRIM_TALES, "Chop the beanstalk", "South-east Taverley",
				"Use an axe and Woodcutting 71 to chop the shrunken stalk.", new WorldPoint(2922, 3425, 0));
			case "GRIM_FINISH": return new Definition(QuestHelperQuest.GRIM_TALES, "Return to Sylas", "Taverley",
				"Speak to Sylas for the quest reward.", new WorldPoint(2892, 3454, 0));
			case "TRIO_START": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Speak to Timfraku", "Tai Bwo Wannai north-west house",
				"Climb the ladder and ask Timfraku about his three sons.", new WorldPoint(2782, 3087, 1));
			case "TRIO_JOURNAL": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Check the quest journal for hand-ins", "Quest journal",
				"Open the Tai Bwo Wannai Trio quest journal to confirm which brothers and supplies have already been handled.", null);
			case "TRIO_BAIT": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Net karambwanji", "Karambwanji pond",
				"Use a small fishing net, allowing 20 fish for Lubufu and bait for the vessels and bones.", new WorldPoint(2791, 3019, 0));
			case "TRIO_LUBUFU": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Get two vessels from Lubufu", "South of Brimhaven",
				"Give Lubufu 20 raw karambwanji. Get two vessels and bait one for Tiadeche. Keep the spare for Tinsay.", new WorldPoint(2769, 3171, 0));
			case "TRIO_TIADECHE": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Help Tiadeche try a vessel", "North-east Karamja coast",
				"Give Tiadeche a loaded vessel. Keep another for Tinsay and ask about researching it.", new WorldPoint(2912, 3116, 0));
			case "TRIO_FISH": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Replace wasted raw karambwan", "North-east Karamja coast",
				"Fish another raw karambwan with a baited vessel. Fishing 65 is needed here.", new WorldPoint(2912, 3116, 0));
			case "TRIO_POISON": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Cook a poison karambwan and make paste", "Brimhaven range",
				"Cook the quest fish as poison karambwan, then grind it with a pestle and mortar. Cook at a range to reduce burn risk.", new WorldPoint(2809, 3178, 0));
			case "TRIO_SPEAR": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Prepare the karambwan-poisoned spear", "Inventory",
				"Grind the poison karambwan if needed, then apply the paste to a suitable iron or better spear.", null);
			case "TRIO_TAMAYU": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Watch Tamayu’s first hunt", "Tai Bwo Wannai mine",
				"Ask Tamayu about his hunt and watch the first attempt.", new WorldPoint(2845, 3041, 0));
			case "TRIO_POTION": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Give Tamayu an agility potion", "Tai Bwo Wannai mine",
				"Use a full four-dose agility potion on Tamayu.", new WorldPoint(2845, 3041, 0));
			case "TRIO_GIVE_SPEAR": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Give Tamayu the poisoned spear", "Tai Bwo Wannai mine",
				"Use the karambwan-poisoned spear on Tamayu.", new WorldPoint(2845, 3041, 0));
			case "TRIO_HUNT": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Join Tamayu’s second hunt", "Tai Bwo Wannai mine",
				"Join Tamayu after he has both supplies.", new WorldPoint(2845, 3041, 0));
			case "TRIO_MONKEY": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Collect a monkey corpse", "Tai Bwo Wannai mine area",
				"Bring Ranged or Magic gear to kill a nearby monkey and pick up the corpse.", new WorldPoint(2845, 3041, 0));
			case "TRIO_SKIN": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Ask Tamayu to skin the monkey", "Tai Bwo Wannai mine",
				"Use the corpse on Tamayu to obtain the skin.", new WorldPoint(2845, 3041, 0));
			case "TRIO_SANDWICH": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Make the seaweed sandwich", "Inventory",
				"Use ordinary seaweed on the monkey skin.", null);
			case "TRIO_JOGRE": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Get jogre bones", "East Karamja jungle",
				"Defeat a jogre and collect its bones.", new WorldPoint(2925, 3062, 0));
			case "TRIO_BURN": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Burn the jogre bones", "Tai Bwo Wannai fire",
				"Use a tinderbox on the bones at base Firemaking 30, then collect them after they burn.", new WorldPoint(2790, 3048, 0));
			case "TRIO_FURNACE": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Burn the jogre bones at a furnace", "Al Kharid furnace",
				"Use a furnace to burn the bones if below base Firemaking 30.", new WorldPoint(3275, 3186, 0));
			case "TRIO_MARINATE": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Marinate the burnt bones", "Brimhaven range",
				"Grind a raw karambwanji, apply the paste to the burnt bones and cook them at the range.", new WorldPoint(2809, 3178, 0));
			case "TRIO_RUM": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Buy Karamjan rum", "Musa Point bar",
				"Buy rum for 30 coins and add the sliced banana before leaving the island.", new WorldPoint(2925, 3143, 0));
			case "TRIO_BANANA": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Add sliced banana to the rum", "Inventory",
				"Use a knife on a banana for slices, then add the slices to the Karamjan rum.", null);
			case "TRIO_TINSAY": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Deliver the remaining supplies to Tinsay", "Cairn Isle",
				"Cross to Cairn Isle and give Tinsay any outstanding rum, sandwich and marinated jogre bones.", new WorldPoint(2764, 2975, 0));
			case "TRIO_MANUAL": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Get Tinsay’s crafting manual", "Cairn Isle",
				"Use the spare vessel on Tinsay to get the crafting manual.", new WorldPoint(2764, 2975, 0));
			case "TRIO_MANUAL_REPORT": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Deliver the manual to Tiadeche", "North-east Karamja coast",
				"Bring the crafting manual to Tiadeche.", new WorldPoint(2912, 3116, 0));
			case "TRIO_FINISH": return new Definition(QuestHelperQuest.TAI_BWO_WANNAI_TRIO, "Report all three brothers to Timfraku", "Tai Bwo Wannai north-west house",
				"Talk to Timfraku upstairs to finish. Then speak to Tinsay, Tiadeche and Tamayu in the village for their separate rewards.", new WorldPoint(2782, 3087, 1));
			default: throw unknown(name);
		}
	}

	private static Definition kebosAndLumbridgeDefinitions(String name)
	{
		switch (name)
		{
			case "GA_START": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Speak to Gordon", "Farm south of the Farming Guild",
				"Agree to investigate what has frightened the cattle.", new WorldPoint(1248, 3686, 0));
			case "GA_MARY": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Speak to Mary", "Gordon’s farmhouse",
				"Ask Mary about the incident.", new WorldPoint(1237, 3678, 0));
			case "GA_FLOUR": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Get a pot of flour", "Gordon’s farmhouse upstairs",
				"Take the pot of flour upstairs or fill a pot from the flour barrel.", new WorldPoint(1240, 3686, 1));
			case "GA_TRACK": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Reveal the beast’s tracks", "Gordon’s cattle gate",
				"Use a pot of flour on the gate to reveal the tracks.", new WorldPoint(1257, 3686, 0));
			case "GA_ENTER": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Enter the Headless Beast’s cave", "Kebos Lowlands mine",
				"Bring combat gear and follow the tracks to the cave entrance.", new WorldPoint(1212, 3647, 0));
			case "GA_FIGHT": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Defeat the Headless Beast", "Headless Beast’s cave",
				"Defeat the level 82 beast. Ranged or Magic can use the south-west corner of the pond as a safespot.", new WorldPoint(1191, 10021, 0));
			case "GA_EXIT": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Leave the Headless Beast’s cave", "Headless Beast’s cave",
				"Use the cave exit to return to the Kebos Lowlands mine.", new WorldPoint(1190, 10029, 0));
			case "GA_CLAY": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Collect clay", "Kebos Lowlands mine",
				"Mine one clay. A bronze pickaxe is available by the rocks.", new WorldPoint(1217, 3657, 0));
			case "GA_PLANKS": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Collect two ordinary planks", "Outside the beast’s cave",
				"Take the ordinary planks by the entrance.", new WorldPoint(1202, 3649, 0));
			case "GA_REPORT": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Report the hunt to Gordon", "Gordon’s farm",
				"Speak to Gordon about the Headless Beast.", new WorldPoint(1248, 3686, 0));
			case "GA_MARY_PLAN": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Ask Mary about the head", "Gordon’s farmhouse",
				"Ask Mary how to make a head to show Gordon.", new WorldPoint(1237, 3678, 0));
			case "GA_SOFTEN": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Soften the clay", "Gordon’s farmhouse",
				"Fill the farmhouse bucket at the sink and use the water on ordinary clay.", new WorldPoint(1240, 3677, 0));
			case "GA_SHAPE": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Shape the clay head", "Gordon’s farmhouse",
				"Use a knife on soft clay. Mary has a knife nearby.", new WorldPoint(1241, 3679, 0));
			case "GA_SHOW_CLAY": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Show Gordon the clay head", "Gordon’s farm",
				"Show Gordon the head made from clay.", new WorldPoint(1248, 3686, 0));
			case "GA_FUR": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Cover the clay head with fur", "Gordon’s farmhouse",
				"Use a suitable fur on the clay head with a needle and thread or a costume needle.", new WorldPoint(1244, 3685, 1));
			case "GA_SHOW_FUR": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Show Gordon the fur head", "Gordon’s farm",
				"Show Gordon the head covered in fur.", new WorldPoint(1248, 3686, 0));
			case "GA_DYE": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Dye the fur head", "Gordon’s farmhouse",
				"Take red dye from the shelves and use it on the fur head.", new WorldPoint(1240, 3688, 0));
			case "GA_SHOW_DYE": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Show Gordon the dyed head", "Gordon’s farm",
				"Show Gordon the dyed head.", new WorldPoint(1248, 3686, 0));
			case "GA_MOUNT": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Mount the head", "Gordon’s farmhouse",
				"Build the mounted head with the dyed head, two planks, a hammer, a saw and at least six nails.", new WorldPoint(1240, 3683, 0));
			case "GA_FINISH": return new Definition(QuestHelperQuest.GETTING_AHEAD, "Finish with Gordon", "Gordon’s farm",
				"Speak to Gordon to complete the quest.", new WorldPoint(1248, 3686, 0));
			case "MBA_START": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Speak to Captain Harlan", "North of Lumbridge Castle",
				"Accept Harlan’s quest about the outlaws.", new WorldPoint(3216, 3240, 0));
			case "MBA_MUDFOOT": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Find Mudfoot and bring him along", "East of the River Lum",
				"Speak to Mudfoot before confronting the ranger.", new WorldPoint(3247, 3250, 0));
			case "MBA_CONFRONT": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Confront the ranger outlaw", "Lumbridge general store",
				"Approach the ranger with Mudfoot following.", new WorldPoint(3219, 3247, 0));
			case "MBA_HARLAN": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Report to Harlan", "North of Lumbridge Castle",
				"Tell Harlan about the ranger and obtain a bronze sword if needed.", new WorldPoint(3216, 3240, 0));
			case "MBA_RANGER": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Defeat the ranger outlaw", "Lumbridge windmill",
				"Speak to Mudfoot to start the encounter. Melee is effective against the ranger.", new WorldPoint(3170, 3287, 0));
			case "MBA_RANGER_REPORT": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Speak to Mudfoot after the ranger", "Lumbridge windmill",
				"Collect the ranger’s shortbow and 80 bronze arrows, then speak to Mudfoot. Harlan can replace basic gear if needed.", new WorldPoint(3170, 3287, 0));
			case "MBA_WINDMILL": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Rejoin Mudfoot at the windmill", "Lumbridge windmill",
				"Ask Mudfoot to follow before confronting the mage.", new WorldPoint(3170, 3287, 0));
			case "MBA_MAGE": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Defeat the mage outlaw", "H.A.M. hideout entrance",
				"Confront the mage with Mudfoot. Ranged is effective against this outlaw.", new WorldPoint(3171, 3241, 0));
			case "MBA_MAGE_REPORT": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Speak to Mudfoot after the mage", "H.A.M. hideout entrance",
				"Collect the mage’s staff, 80 air runes and 80 mind runes, then speak to Mudfoot. Harlan can replace basic gear if needed.", new WorldPoint(3171, 3241, 0));
			case "MBA_HIDEOUT": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Rejoin Mudfoot by the hideout", "H.A.M. hideout entrance",
				"Ask Mudfoot to follow before confronting the warrior.", new WorldPoint(3174, 3240, 0));
			case "MBA_WARRIOR": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Defeat the melee outlaw", "Lumbridge graveyard",
				"Confront the melee outlaw with Mudfoot. Use Ranged or Magic when the outlaw uses Protect from Melee.", new WorldPoint(3244, 3195, 0));
			case "MBA_WARRIOR_REPORT": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Speak to Mudfoot after the warrior", "Lumbridge graveyard",
				"Tell Mudfoot the melee outlaw has been defeated.", new WorldPoint(3244, 3195, 0));
			case "MBA_GRAVEYARD": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Rejoin Mudfoot at the graveyard", "Lumbridge graveyard",
				"Ask Mudfoot to follow when you return to Captain Harlan.", new WorldPoint(3243, 3198, 0));
			case "MBA_FINISH": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Report all three outlaws", "North of Lumbridge Castle",
				"Speak to Captain Harlan after the three fights.", new WorldPoint(3216, 3240, 0));
			case "MBA_LAMPS": return new Definition(QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE, "Use the carried Mudfoot lamps", "Inventory",
				"Use each carried lamp and choose an eligible skill for its 500 XP.", null);
			case "WOTW_START": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Speak to Betty", "Land’s End",
				"Speak to Betty about the investigation.", new WorldPoint(1518, 3437, 0));
			case "WOTW_HUDSON": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Speak to Sergeant Hudson", "Land’s End",
				"Offer to help with the investigation.", new WorldPoint(1521, 3441, 0));
			case "WOTW_BODY": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Inspect the scene in Betty’s house", "Land’s End",
				"Inspect the body, wall and papers. Use the guide for the outstanding clues in the house.", new WorldPoint(1514, 3438, 0));
			case "WOTW_BUTCHER": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Follow up with Lan the Butcher", "Land’s End",
				"Ask Lan about the victim and investigate the clue in his house.", new WorldPoint(1498, 3422, 0));
			case "WOTW_HUGOR": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Question Hugor", "Land’s End",
				"Ask Hugor what he saw.", new WorldPoint(1510, 3420, 0));
			case "WOTW_BETTY_CLUES": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Ask Betty about the victim", "Land’s End",
				"Ask Betty for her account and the victim’s history.", new WorldPoint(1518, 3437, 0));
			case "WOTW_LANDS_REPORT": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Present the Land’s End evidence", "Land’s End",
				"Report your findings to Hudson and complete the conversation or cutscene.", new WorldPoint(1521, 3441, 0));
			case "WOTW_LANDS_BETTY": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Speak to Betty after the report", "Land’s End",
				"Speak to Betty after Hudson leaves.", new WorldPoint(1518, 3437, 0));
			case "WOTW_UNCLE_HOUSE": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Meet Betty at her uncle’s house", "Hosidius",
				"Meet Betty outside the house north-west of Tithe Farm.", new WorldPoint(1784, 3519, 0));
			case "WOTW_WINDOW": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Enter through the open window", "Hosidius",
				"Use the west window and open the front door for Betty.", new WorldPoint(1783, 3525, 0));
			case "WOTW_BASEMENT": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Meet Betty in the basement", "Hosidius basement",
				"Climb down the ladder and speak to Betty.", new WorldPoint(1789, 3521, 0));
			case "WOTW_BASEMENT_CLUES": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Inspect the basement and question Betty", "Hosidius basement",
				"Investigate the remaining basement clues and discuss the uncle with Betty.", new WorldPoint(1789, 3521, 0));
			case "WOTW_CERTIFICATE": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Retrieve and inspect the certificate", "Hosidius",
				"Search the upstairs bookcase and read the certificate.", new WorldPoint(1784, 3523, 0));
			case "WOTW_COMPOST": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Investigate the compost bin", "Hosidius",
				"Search the compost bin and inspect the evidence recovered there.", new WorldPoint(1786, 3531, 0));
			case "WOTW_FARMER": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Question the farmer", "Hosidius",
				"Speak to the farmer west of the house.", new WorldPoint(1772, 3529, 0));
			case "WOTW_MONK": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Question the monk", "Hosidius",
				"Speak to the monk south of the house.", new WorldPoint(1783, 3516, 0));
			case "WOTW_HOS_REPORT": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Discuss the Hosidius evidence", "Hosidius basement",
				"Return to Betty in the basement and present what you found.", new WorldPoint(1789, 3521, 0));
			case "WOTW_PISC_TRAVEL": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Head to Piscarilius with Betty", "Hosidius basement",
				"Speak to Betty in the basement to continue to Port Piscarilius.", new WorldPoint(1789, 3521, 0));
			case "WOTW_PISC_HUDSON": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Speak to Hudson in Piscarilius", "Port Piscarilius",
				"Speak to Hudson about the case.", new WorldPoint(1751, 3783, 0));
			case "WOTW_CELL": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Speak to Betty in the cell", "Port Piscarilius prison",
				"Speak to Betty about getting out of the cell.", new WorldPoint(1786, 3781, 0));
			case "WOTW_PLANK": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Remove the prison plank", "Port Piscarilius prison",
				"Remove the loose plank from the north wall.", new WorldPoint(1787, 3782, 0));
			case "WOTW_ESCAPE": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Leave the cell and enter the house", "Port Piscarilius prison",
				"Climb through the gap, avoid the guards and use the ladder in the north-western house.", new WorldPoint(1787, 3782, 0));
			case "WOTW_PISC_BODY": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Inspect the Piscarilius body", "North-western Piscarilius house",
				"Inspect the body in the upstairs room and examine the clues it reveals.", new WorldPoint(1754, 3779, 1));
			case "WOTW_PISC_DRAWERS": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Inspect the bloody drawers", "North-western Piscarilius house",
				"Inspect the drawers and check the evidence inside them.", new WorldPoint(1756, 3782, 1));
			case "WOTW_PISC_UPPER": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Inspect the top-floor furniture", "North-western Piscarilius house",
				"Check the bed and wardrobe on the top floor.", new WorldPoint(1754, 3775, 2));
			case "WOTW_PISC_REPORT": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Finish the Piscarilius investigation", "Port Piscarilius prison",
				"Follow the in-game case prompts after leaving the house.", new WorldPoint(1751, 3781, 0));
			case "WOTW_EXIT_CELL": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Leave the Piscarilius cell", "Port Piscarilius prison",
				"Climb out through the opening in the north wall.", new WorldPoint(1787, 3782, 0));
			case "WOTW_SHAY_TENT": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Enter the Shayzien war tent", "Shayzien Encampment",
				"Leave the cell if needed and enter the war tent.", new WorldPoint(1485, 3635, 0));
			case "WOTW_SHAY_BODY": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Investigate the Shayzien scene", "Shayzien Encampment",
				"Inspect the remaining evidence in the building.", new WorldPoint(1452, 3642, 0));
			case "WOTW_KYLE": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Question Kyle", "Shayzien Encampment",
				"Question Kyle outside the building.", new WorldPoint(1453, 3630, 0));
			case "WOTW_SHAY_HUDSON": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Report to Hudson in Shayzien", "Shayzien Encampment",
				"Speak to Hudson about the victim and your findings.", new WorldPoint(1449, 3638, 0));
			case "WOTW_ISLAND": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Enter the island hideout", "Island west of Watson’s house",
				"Inspect the plant and enter the trapdoor.", new WorldPoint(1615, 3582, 0));
			case "WOTW_HIDEOUT": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Finish the hideout investigation", "Island hideout",
				"Follow the in-game investigation prompts inside the hideout.", new WorldPoint(1625, 9942, 0));
			case "WOTW_FINISH": return new Definition(QuestHelperQuest.THE_WRITINGS_ON_THE_WALL, "Report to Hudson on the island", "Island west of Watson’s house",
				"Speak to Sergeant Hudson to finish the investigation and receive the amulet of sight.", new WorldPoint(1617, 3581, 0));
			default: throw unknown(name);
		}
	}

	private static Definition leafAndMuseumsDefinitions(String name)
	{
		switch (name)
		{
			case "LEAF_PICK": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Pick communication cabbage", "South of Hosidius",
				"Pick cabbage until you get a communication cabbage and keep two ordinary cabbages.", new WorldPoint(1747, 3555, 0));
			case "LEAF_EAT": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Eat the communication cabbage", "Inventory",
				"Eat the special cabbage and accept its invitation.", null);
			case "LEAF_START": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Speak to Dishop Dennis", "Brassican farmhouse",
				"Ask how you can help the Church of Brassica.", new WorldPoint(1296, 3722, 0));
			case "LEAF_STEW": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Ask about the stew", "Brassican farmhouse",
				"Make six inventory spaces for the prayer, seeds and compost.", new WorldPoint(1296, 3722, 0));
			case "LEAF_CONTRACT": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Get a farming contract", "Farming Guild",
				"Ask Jane for an easy contract and note the assigned crop.", new WorldPoint(1247, 3727, 0));
			case "LEAF_CONTRACT_WORK": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Grow the assigned contract crop", "Farming Guild",
				"Check Jane’s assignment. Plant and tend the requested crop or check its health when ready. Do stew and other route work while it grows.", new WorldPoint(1247, 3727, 0));
			case "LEAF_CONTRACT_TURN": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Report the completed contract", "Farming Guild",
				"Tell Jane the assigned crop is ready and collect the seed pack.", new WorldPoint(1247, 3727, 0));
			case "LEAF_GROW": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Grow the missing stew crops", "Farming Guild",
				"Plant cabbage and potato in the allotments and rosemary in the flower patch. Add compost and read the Prayer to Brassica for immediate growth. Harvest the ingredients you still need.", new WorldPoint(1267, 3727, 0));
			case "LEAF_COOK": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Cook the perfect stew", "Brassican farmhouse",
				"Use the perfect cabbage on the pot with the perfect potato and perfect rosemary in your inventory.", new WorldPoint(1293, 3722, 0));
			case "LEAF_RECIPIENTS": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Ask who needs stew", "Brassican farmhouse",
				"Ask Dennis who should receive a bowl.", new WorldPoint(1296, 3722, 0));
			case "LEAF_FILL": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Fill the remaining stew bowls", "Brassican farmhouse",
				"Use empty bowls from the farmhouse crates on the pot. Fill only enough for the remaining recipients.", new WorldPoint(1293, 3722, 0));
			case "LEAF_JANE": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Give Jane stew", "Farming Guild",
				"Give Guildmaster Jane a bowl of perfect stew.", new WorldPoint(1247, 3727, 0));
			case "LEAF_SERGEANT": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Give the Sergeant stew", "Farming Guild entrance",
				"Give the Sergeant a bowl of perfect stew.", new WorldPoint(1250, 3716, 0));
			case "LEAF_MARY": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Give Mary stew", "Farmhouse south of the guild",
				"Give Mary a bowl of perfect stew.", new WorldPoint(1240, 3678, 0));
			case "LEAF_KONAR": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Give Konar stew", "Mount Karuulm",
				"Give Konar a bowl of perfect stew.", new WorldPoint(1308, 3786, 0));
			case "LEAF_STEW_REPORT": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Report the stew deliveries", "Brassican farmhouse",
				"Tell Dennis the four recipients have been served.", new WorldPoint(1296, 3722, 0));
			case "LEAF_POTION_ASK": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Ask about the potion", "Brassican farmhouse",
				"Ask Dennis about communicating with Brassica Prime.", new WorldPoint(1296, 3722, 0));
			case "LEAF_CABBAGE": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Give Dennis a cabbage", "Brassican farmhouse",
				"Give Dennis an ordinary cabbage and keep a second for the potion.", new WorldPoint(1296, 3722, 0));
			case "LEAF_BOOK_ASK": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Ask Dennis about the potion book", "Brassican farmhouse",
				"Continue discussing the potion until Dennis sends you to Allanna.", new WorldPoint(1296, 3722, 0));
			case "LEAF_BOOK": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Get Allanna’s book", "Farming Guild",
				"Ask Allanna for her potion book after turning in a farming contract.", new WorldPoint(1250, 3733, 0));
			case "LEAF_WATER": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Make cabbage water", "Inventory",
				"Use an ordinary cabbage on a vial of water.", null);
			case "LEAF_BLESS": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Bless a bucket of compost", "Brassican farmhouse",
				"Ask Dennis to bless ordinary compost.", new WorldPoint(1296, 3722, 0));
			case "LEAF_MIX": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Mix the sentience potion", "Inventory",
				"Use the blessed compost on the cabbage water.", null);
			case "LEAF_POTION": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Deliver the sentience potion", "Brassican farmhouse",
				"Give the Brassican sentience potion to Dennis.", new WorldPoint(1296, 3722, 0));
			case "LEAF_SPIES": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Collect the sprout spies", "Brassican farmhouse",
				"Discuss the next task with Dennis and collect the sprout spies.", new WorldPoint(1296, 3722, 0));
			case "LEAF_REPLACE_SPIES": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Ask Dennis about missing sprout spies", "Brassican farmhouse",
				"Check your bank first. If a sprout spy is missing, discuss the spy task with Dennis.", new WorldPoint(1296, 3722, 0));
			case "LEAF_FALADOR": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Plant the Falador sprout spy", "White Knights’ Castle",
				"Use a sprout spy on the cooking range.", new WorldPoint(2967, 3331, 0));
			case "LEAF_HOSIDIUS": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Plant the Hosidius sprout spy", "Hosidius mess hall",
				"Use a sprout spy on the clay oven.", new WorldPoint(1648, 3627, 0));
			case "LEAF_GNOME": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Plant the Stronghold sprout spy", "Grand Tree restaurant",
				"Use a sprout spy on the gnome cooker upstairs.", new WorldPoint(2447, 3510, 1));
			case "LEAF_PHASMATYS": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Plant the Phasmatys sprout spy", "Sarah’s house",
				"Use a sprout spy on the range in Port Phasmatys.", new WorldPoint(3676, 3467, 0));
			case "LEAF_AL_KHARID": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Plant the Al Kharid sprout spy", "Al Kharid kebab shop",
				"Use a sprout spy on the cooking range.", new WorldPoint(3271, 3180, 0));
			case "LEAF_SPIES_REPORT": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Report the sprout spies", "Brassican farmhouse",
				"Tell Dennis all the spies are planted.", new WorldPoint(1296, 3722, 0));
			case "LEAF_ENTER": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Enter the chefs and farmers fight", "Brassican farmhouse",
				"Bring combat gear and food. Ask Dennis to send you into the fight.", new WorldPoint(1296, 3722, 0));
			case "LEAF_FIGHT": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Defeat the five chefs and farmers", "Brassican farmhouse instance",
				"Protect from Melee blocks their damage if available. Leaving resets the fight.", new WorldPoint(1296, 3722, 0));
			case "LEAF_FINISH": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Report the fight to Dennis", "Brassican farmhouse",
				"Report your victory to Dennis.", new WorldPoint(1296, 3722, 0));
			case "LEAF_LAMP": return new Definition(QuestHelperQuest.A_NEW_LEAF, "Use the Brassican combat lamp", "Inventory",
				"Use the carried lamp and choose a combat skill for 2,500 XP.", null);
			case "ANTI_START": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Inspect the empty display", "Fortis Grand Museum",
				"Examine the empty diadem display.", new WorldPoint(1721, 3165, 0));
			case "ANTI_CURATOR": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Speak to Curator Herminius", "Fortis Grand Museum",
				"Ask Herminius about the missing exhibit.", new WorldPoint(1712, 3163, 0));
			case "ANTI_TOOLS": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Inspect the tools", "Fortis Grand Museum",
				"Investigate the tools behind the empty display case.", new WorldPoint(1722, 3167, 0));
			case "ANTI_DISPLAY": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Inspect the display again", "Fortis Grand Museum",
				"Return to the empty case to investigate it again.", new WorldPoint(1721, 3165, 0));
			case "ANTI_CITIZEN": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Question a citizen", "Fortis Grand Museum",
				"Question any citizen in the room about the theft.", new WorldPoint(1712, 3165, 0));
			case "ANTI_ACADEMIC": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Question an academic", "Fortis Grand Museum",
				"Question any academic in the room about the theft.", new WorldPoint(1712, 3165, 0));
			case "ANTI_TOURIST": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Question a tourist", "Fortis Grand Museum",
				"Question any tourist in the room about the theft.", new WorldPoint(1712, 3165, 0));
			case "ANTI_REGULUS": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Speak to Regulus Cento", "South of the Grand Museum",
				"Ask Regulus what he saw.", new WorldPoint(1701, 3143, 0));
			case "ANTI_SAIL": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Get the tattered sails", "Fortis Cothon",
				"Ask a charter crewmember about the thief and their favour.", new WorldPoint(1742, 3135, 0));
			case "ANTI_REPAIR": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Have Artima repair the sails", "Artima’s crafting shop",
				"Bring the tattered sails to Artima. She supplies the repair materials.", new WorldPoint(1766, 3101, 0));
			case "ANTI_RETURN_SAIL": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Report to the charter crewmember", "Fortis Cothon",
				"Return to the crewmember about the repaired sails and ask about the suspect.", new WorldPoint(1742, 3135, 0));
			case "ANTI_STAN": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Speak to Trader Stan", "Port Sarim charter dock",
				"Speak to Stan or a charter crewmember. From Fortis, Primio’s bird to Varrock offers a free alternative to the charter.", new WorldPoint(3036, 3194, 0));
			case "ANTI_BETTY": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Get Betty’s notes", "Port Sarim rune shop",
				"Speak to Betty about the suspect’s rune order.", new WorldPoint(3011, 3260, 0));
			case "ANTI_NOTES": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Read Betty’s notes", "Inventory",
				"Read the rune order Betty gave you.", null);
			case "ANTI_HAIG": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Question Curator Haig Halen", "Varrock Museum",
				"Speak to Haig Halen about the stolen exhibit.", new WorldPoint(3257, 3449, 0));
			case "ANTI_KEY": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Pickpocket the storeroom key", "Varrock Museum",
				"Pickpocket Haig Halen for his storeroom key.", new WorldPoint(3257, 3449, 0));
			case "ANTI_CRATE": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Search the storeroom crate", "Varrock Museum",
				"Open the north-east storeroom and search the large crate.", new WorldPoint(3266, 3458, 0));
			case "ANTI_CONFRONT": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Confront Haig Halen", "Varrock Museum",
				"Speak to Haig after searching the crate.", new WorldPoint(3257, 3449, 0));
			case "ANTI_SHAME": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Complete the conversation challenge", "Varrock Museum",
				"Use the live prompts to raise Haig’s shame meter to 100%.", new WorldPoint(3257, 3449, 0));
			case "ANTI_SCENE_START": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Speak to Haig after the challenge", "Varrock Museum",
				"Speak to Haig to start the cutscene.", new WorldPoint(3257, 3449, 0));
			case "ANTI_SCENE": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Watch the museum cutscene", "Varrock Museum",
				"Let the museum cutscene finish.", new WorldPoint(3257, 3449, 0));
			case "ANTI_FINISH": return new Definition(QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES, "Report to Curator Herminius", "Fortis Grand Museum",
				"Return to Herminius in the Grand Museum.", new WorldPoint(1712, 3163, 0));
			case "MILK_START": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Speak to Cassius", "Farm pond north-west of Lumbridge",
				"Accept Cassius’s request.", new WorldPoint(3171, 3277, 0));
			case "MILK_GILLIE": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Question Gillie Groats", "Lumbridge cow field",
				"Ask Gillie what makes her cows productive.", new WorldPoint(3253, 3270, 0));
			case "MILK_SETH": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Question Seth Groats", "Seth’s farmhouse",
				"Ask Seth about his family’s husbandry practices.", new WorldPoint(3228, 3291, 0));
			case "MILK_BOOK": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Search Seth’s shelf", "Seth’s farmhouse",
				"Search the shelf for The Groats Principles.", new WorldPoint(3227, 3287, 0));
			case "MILK_CASSIUS_BOOK": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Return to Cassius with the book", "Farm pond north-west of Lumbridge",
				"Give Cassius the husbandry book and accept the first milk sample.", new WorldPoint(3171, 3277, 0));
			case "MILK_SAMPLE_ONE": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Drink the first sample", "Farm pond north-west of Lumbridge",
				"Drink the first sample near Cassius.", new WorldPoint(3171, 3277, 0));
			case "MILK_SAMPLE_REPORT": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Report to Cassius", "Farm pond north-west of Lumbridge",
				"Tell Cassius what happened and collect the second sample.", new WorldPoint(3171, 3277, 0));
			case "MILK_REPLACE": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Ask Cassius for a replacement sample", "Farm pond north-west of Lumbridge",
				"Ask Cassius to replace the missing milk sample.", new WorldPoint(3171, 3277, 0));
			case "MILK_DUKE": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Speak to Duke Horacio", "Lumbridge Castle first floor",
				"Bring the second sample when you speak to the Duke.", new WorldPoint(3210, 3220, 1));
			case "MILK_GILLIE_REPORT": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Speak to Gillie again", "Lumbridge cow field",
				"Report back to Gillie Groats.", new WorldPoint(3253, 3270, 0));
			case "MILK_SAMPLE_TWO": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Drink the second sample", "Lumbridge cow field",
				"Drink the second sample near Gillie.", new WorldPoint(3253, 3270, 0));
			case "MILK_GILLIE_FIGHT": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Speak to Gillie after drinking", "Lumbridge cow field",
				"Tell Gillie what happened when you drank the second sample.", new WorldPoint(3253, 3270, 0));
			case "MILK_ENTER": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Enter the bull pen", "North-east Lumbridge cow field",
				"Bring combat gear and food. Open the gate and confirm entry.", new WorldPoint(3262, 3294, 0));
			case "MILK_FIGHT": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Defeat Brutus", "Lumbridge bull pen",
				"Brutus is level 30. On a snort, move two tiles to either side or one tile back. On a growl, move two tiles to either side. Protect from Melee blocks basic attacks.", new WorldPoint(3262, 3294, 0));
			case "MILK_VICTORY": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Report Brutus’s defeat", "Lumbridge cow field",
				"Tell Gillie that you defeated Brutus.", new WorldPoint(3253, 3270, 0));
			case "MILK_FINISH": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Report back to Cassius", "Farm pond north-west of Lumbridge",
				"Finish the quest with Cassius.", new WorldPoint(3171, 3277, 0));
			case "MILK_CLAIM": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Collect Gillie’s optional reward", "Lumbridge cow field",
				"Speak to Gillie after completing the quest for a cowbell and combat lamp.", new WorldPoint(3253, 3270, 0));
			case "MILK_LAMP": return new Definition(QuestHelperQuest.THE_IDES_OF_MILK, "Use Gillie’s combat lamp", "Inventory",
				"Use the carried lamp and choose a combat skill for 1,000 XP.", null);
			default: throw unknown(name);
		}
	}

	private static Definition observatoryAndAnimalsDefinitions(String name)
	{
		switch (name)
		{
			case "OBS_START": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Speak to the Observatory professor", "Observatory reception",
				"Agree to help repair the telescope.", new WorldPoint(2442, 3186, 0));
			case "OBS_PLANKS": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Deliver three ordinary planks", "Observatory reception",
				"Give the professor three ordinary planks.", new WorldPoint(2442, 3186, 0));
			case "OBS_BRONZE": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Deliver a bronze bar", "Observatory reception",
				"Give the professor a bronze bar for the lens mould.", new WorldPoint(2442, 3186, 0));
			case "OBS_GLASS": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Deliver molten glass", "Observatory reception",
				"Give the professor one molten glass.", new WorldPoint(2442, 3186, 0));
			case "OBS_DESCEND": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Enter the goblin tunnels", "Observatory reception",
				"Descend the stairs east of the professor.", new WorldPoint(2458, 3186, 0));
			case "OBS_KEY": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Find the goblin kitchen key", "Observatory tunnels",
				"Search the chests for the kitchen key. The other chests can release poisonous spiders.", new WorldPoint(2351, 9361, 0));
			case "OBS_GATE": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Unlock the goblin kitchen", "Observatory tunnels",
				"Open the kitchen gate with the goblin kitchen key.", new WorldPoint(2327, 9393, 0));
			case "OBS_GUARD": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Clear the kitchen guard", "Observatory tunnels",
				"Prod the guard, then defeat it or lure it north and trap it behind the gate.", new WorldPoint(2327, 9394, 0));
			case "OBS_MOULD": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Recover the lens mould", "Goblin kitchen",
				"Search the stove for the lens mould once the guard is out of the way.", new WorldPoint(2327, 9389, 0));
			case "OBS_SURFACE": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Return to reception", "Observatory tunnels",
				"Take the northern staircase back to the professor’s reception.", new WorldPoint(2355, 9396, 0));
			case "OBS_MOULD_REPORT": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Show the professor the mould", "Observatory reception",
				"Bring the mould to the professor and get the molten glass for the lens.", new WorldPoint(2442, 3186, 0));
			case "OBS_MAKE_LENS": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Make the telescope lens", "At your current location",
				"Use the molten glass on the lens mould.", null);
			case "OBS_LENS_REPORT": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Deliver the finished lens", "Observatory reception",
				"Give the professor the finished lens and the mould.", new WorldPoint(2442, 3186, 0));
			case "OBS_DESCEND_TOWER": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Re-enter the tunnels", "Observatory reception",
				"Go back underground to reach the Observatory tower.", new WorldPoint(2458, 3186, 0));
			case "OBS_ASCEND_TOWER": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Take the staircase to the Observatory", "Observatory tunnels",
				"Follow the tunnels around the kitchen to the south staircase.", new WorldPoint(2335, 9352, 0));
			case "OBS_REPAIR_SCENE": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Watch the telescope repair", "Observatory tower",
				"Finish the scene showing the professor repair the telescope.", new WorldPoint(2444, 3160, 0));
			case "OBS_VIEW": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "View the constellation", "Observatory tower",
				"Go upstairs and look through the repaired telescope.", new WorldPoint(2441, 3162, 1));
			case "OBS_FINISH": return new Definition(QuestHelperQuest.OBSERVATORY_QUEST, "Identify the constellation", "Observatory tower",
				"Tell the professor which constellation you saw. The guide highlights the observed answer.", new WorldPoint(2440, 3159, 1));
			case "SCR_START": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Speak to Thormac", "Sorcerer’s Tower",
				"Climb the tower south of Seers’ Village and accept Thormac’s scorpion cage.", new WorldPoint(2701, 3408, 0));
			case "SCR_CAGE": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Replace the scorpion cage", "Sorcerer’s Tower",
				"Ask Thormac for a replacement if none of your cages are available.", new WorldPoint(2701, 3408, 0));
			case "SCR_SEER": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Ask a Seer about the scorpions", "Seers’ Village",
				"Ask a Seer for the first clue to open the hidden room in Taverley Dungeon.", new WorldPoint(2710, 3484, 0));
			case "SCR_KEY_SHOP": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Buy a dusty key", "Legends’ Guild",
				"On the top floor, buy a dusty key for one coin from the Shop of Useful Items.", new WorldPoint(2728, 3347, 0));
			case "SCR_DUNGEON": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Enter Taverley Dungeon", "Taverley Dungeon ladder",
				"Take the ladder south of Taverley with the cage and gear for your chosen path.", new WorldPoint(2884, 3397, 0));
			case "SCR_JAILER": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Get a jail key", "Taverley Dungeon jail",
				"Defeat the Jailer in the Black Knights’ base and pick up the jail key.", new WorldPoint(2930, 9692, 0));
			case "SCR_VELRAK": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Ask Velrak for a dusty key", "Taverley Dungeon jail",
				"Open Velrak’s cell and ask him for somewhere to explore.", new WorldPoint(2930, 9685, 0));
			case "SCR_DUSTY_GATE": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Unlock the deeper dungeon gate", "Taverley Dungeon",
				"Use the dusty key or the key ring holding it at the gate near the blue dragons.", new WorldPoint(2924, 9803, 0));
			case "SCR_PIPE": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Squeeze through the pipe", "Taverley Dungeon shortcut",
				"Use the pipe with current Agility 70, then pass the blue dragons and demons.", new WorldPoint(2888, 9799, 0));
			case "SCR_SPIKES": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Cross the strange floor", "Taverley Dungeon shortcut",
				"Use the strange floor with current Agility 80 to bypass the blue dragons.", new WorldPoint(2879, 9813, 0));
			case "SCR_WALL": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Search the old wall", "Taverley Dungeon spider area",
				"Search the old wall south of the coffins once you have the Seer’s clue.", new WorldPoint(2875, 9799, 0));
			case "SCR_TAVERLEY": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Catch the dungeon scorpion", "Taverley Dungeon secret room",
				"Use your cage on the scorpion behind the old wall.", new WorldPoint(2877, 9796, 0));
			case "SCR_MONASTERY": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Catch the monastery scorpion", "Edgeville Monastery",
				"Climb upstairs with base Prayer 31. Ask Abbot Langley to join if needed, then use the cage on the scorpion.", new WorldPoint(3057, 3483, 0));
			case "SCR_OUTPOST": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Catch the outpost scorpion", "Barbarian Outpost",
				"Enter the north-east gated building and use the cage on the scorpion inside.", new WorldPoint(2545, 3570, 0));
			case "SCR_FINISH": return new Definition(QuestHelperQuest.SCORPION_CATCHER, "Return the full cage to Thormac", "Sorcerer’s Tower",
				"Climb the tower and hand Thormac one cage containing all three scorpions.", new WorldPoint(2701, 3408, 0));
			case "RAT_CAT": return new Definition(QuestHelperQuest.RATCATCHERS, "Bring a hunting cat", "Gertrude’s house",
				"Take a usable cat from the bank or ask Gertrude for a replacement kitten. For rat catching, bring a cat that can hunt.", new WorldPoint(3151, 3413, 0));
			case "RAT_AMULET": return new Definition(QuestHelperQuest.RATCATCHERS, "Recover a catspeak amulet", "Sophanem",
				"Take your cat to the Sphinx to replace the catspeak amulet.", new WorldPoint(3302, 2784, 0));
			case "RAT_START": return new Definition(QuestHelperQuest.RATCATCHERS, "Speak to Gertrude about ratcatching", "Gertrude’s house",
				"Ask Gertrude about ratcatching with your catspeak amulet equipped.", new WorldPoint(3151, 3413, 0));
			case "RAT_SEWER": return new Definition(QuestHelperQuest.RATCATCHERS, "Enter the Varrock sewers", "Varrock manhole",
				"Open and descend the manhole south-east of the castle with your cat.", new WorldPoint(3237, 3458, 0));
			case "RAT_PHING": return new Definition(QuestHelperQuest.RATCATCHERS, "Speak to Phingspet", "Varrock sewers",
				"Ask Phingspet to teach your cat ratcatching.", new WorldPoint(3243, 9867, 0));
			case "RAT_SEWER_CATCH": return new Definition(QuestHelperQuest.RATCATCHERS, "Catch the remaining sewer rats", "Varrock sewers",
				"With your cat following, have it catch eight rats for Phingspet in total.", new WorldPoint(3243, 9867, 0));
			case "RAT_PHING_REPORT": return new Definition(QuestHelperQuest.RATCATCHERS, "Report the sewer catches", "Varrock sewers",
				"Speak to Phingspet after the eighth rat.", new WorldPoint(3243, 9867, 0));
			case "RAT_JIMMY": return new Definition(QuestHelperQuest.RATCATCHERS, "Get directions from Jimmy Dazzler", "East Ardougne",
				"Speak to Jimmy north of Ardougne Castle to obtain or recover the directions.", new WorldPoint(2563, 3320, 0));
			case "RAT_DIRECTIONS": return new Definition(QuestHelperQuest.RATCATCHERS, "Follow Jimmy’s directions", "East Ardougne",
				"Read the directions and choose to follow them to the mansion.", null);
			case "RAT_TRELLIS": return new Definition(QuestHelperQuest.RATCATCHERS, "Enter the guarded mansion", "Mansion grounds",
				"Avoid the guards and climb the trellis around the back with your cat.", new WorldPoint(2844, 5105, 0));
			case "RAT_UPSTAIRS": return new Definition(QuestHelperQuest.RATCATCHERS, "Catch the remaining upstairs rats", "Mansion upper floor",
				"Use your cat to catch the remaining upstairs rats. Watch the guards and use the guide’s markers.", new WorldPoint(2835, 5098, 1));
			case "RAT_DOWNSTAIRS": return new Definition(QuestHelperQuest.RATCATCHERS, "Catch the remaining downstairs rats", "Mansion ground floor",
				"Climb down the ladder and catch the remaining rats downstairs.", new WorldPoint(2860, 5093, 0));
			case "RAT_JIMMY_REPORT": return new Definition(QuestHelperQuest.RATCATCHERS, "Report the mansion catches", "East Ardougne",
				"Return to Jimmy after catching all six mansion rats.", new WorldPoint(2563, 3320, 0));
			case "RAT_POISON_CELLAR": return new Definition(QuestHelperQuest.RATCATCHERS, "Collect rat poison", "Clock Tower cellar",
				"Descend the Clock Tower ladder and collect the rat poison in the north-west cellar.", new WorldPoint(2564, 9662, 0));
			case "RAT_JACK": return new Definition(QuestHelperQuest.RATCATCHERS, "Speak to Hooknosed Jack", "South-east Varrock",
				"Ask Jack about the warehouse. If needed, bring a clean kwuarm, an empty vial and red spiders’ eggs for poison.", new WorldPoint(3268, 3401, 0));
			case "RAT_MIX_CHEESE": return new Definition(QuestHelperQuest.RATCATCHERS, "Prepare the remaining poisoned cheese", "At your current location",
				"Use rat poison on enough cheese for the unbaited holes.", null);
			case "RAT_BAIT": return new Definition(QuestHelperQuest.RATCATCHERS, "Poison the remaining rat holes", "Varrock warehouse",
				"Climb the warehouse ladder and use poisoned cheese on each unbaited hole.", new WorldPoint(3268, 3379, 0));
			case "RAT_JACK_POISON": return new Definition(QuestHelperQuest.RATCATCHERS, "Report the poisoned holes", "South-east Varrock",
				"Return to Jack after baiting the four holes.", new WorldPoint(3268, 3401, 0));
			case "RAT_APOTHECARY": return new Definition(QuestHelperQuest.RATCATCHERS, "Get cat antipoison", "Varrock Apothecary",
				"Bring clean marrentill, unicorn horn dust and milk to the Apothecary, or request a replacement.", new WorldPoint(3196, 3404, 0));
			case "RAT_CURE": return new Definition(QuestHelperQuest.RATCATCHERS, "Return the cat antipoison", "South-east Varrock",
				"Give the cat antipoison to Jack and finish his dialogue.", new WorldPoint(3268, 3401, 0));
			case "RAT_KING": return new Definition(QuestHelperQuest.RATCATCHERS, "Have your cat fight the King rat", "Varrock warehouse",
				"Use your cat on the upstairs wall opening. Choose the careful option and use fish on the opening to heal your cat.", new WorldPoint(3268, 3379, 0));
			case "RAT_JACK_KING": return new Definition(QuestHelperQuest.RATCATCHERS, "Report the King rat victory", "South-east Varrock",
				"Return to Jack after your cat defeats the King rat.", new WorldPoint(3268, 3401, 0));
			case "RAT_JOE": return new Definition(QuestHelperQuest.RATCATCHERS, "Speak to Smokin’ Joe", "East Keldagrim",
				"Ask Joe how to smoke the rats from the hole beside him.", new WorldPoint(2929, 10213, 0));
			case "RAT_WEEDS": return new Definition(QuestHelperQuest.RATCATCHERS, "Make a pot of weeds", "At your current location",
				"Use weeds on an empty pot.", null);
			case "RAT_LIGHT": return new Definition(QuestHelperQuest.RATCATCHERS, "Light the pot of weeds", "At your current location",
				"Use a tinderbox on the pot of weeds.", null);
			case "RAT_SMOKE": return new Definition(QuestHelperQuest.RATCATCHERS, "Smoke out the Keldagrim rats", "East Keldagrim",
				"Use the smouldering pot on the hole by Joe. Put down your cat and speak to it after the first attempt, then smoke the hole again.", new WorldPoint(2933, 10212, 0));
			case "RAT_JOE_REPORT": return new Definition(QuestHelperQuest.RATCATCHERS, "Report the cleared hole", "East Keldagrim",
				"Tell Smokin’ Joe that your cat caught the rats.", new WorldPoint(2929, 10213, 0));
			case "RAT_FELKRASH": return new Definition(QuestHelperQuest.RATCATCHERS, "Speak to Felkrash", "Port Sarim Rat Pits",
				"Go down the manhole by The Face and ask Felkrash about the rats.", new WorldPoint(3018, 3232, 0));
			case "RAT_FACE": return new Definition(QuestHelperQuest.RATCATCHERS, "Ask The Face about animal charming", "Port Sarim",
				"Climb out of the Rat Pits and ask The Face about a different way to remove the rats.", new WorldPoint(3019, 3232, 0));
			case "RAT_CHARMER": return new Definition(QuestHelperQuest.RATCATCHERS, "Buy the rat-charming music", "Pollnivneach",
				"Put a coin in the Snake Charmer’s pot, then bargain for the music and snake charm.", new WorldPoint(3355, 2953, 0));
			case "RAT_PLAY": return new Definition(QuestHelperQuest.RATCATCHERS, "Play the rat-charming tune", "Port Sarim dock",
				"Stand on the dock and play the tune from the music scroll using the snake charm.", new WorldPoint(3019, 3232, 0));
			case "RAT_FINISH": return new Definition(QuestHelperQuest.RATCATCHERS, "Report the result to Felkrash", "Port Sarim Rat Pits",
				"Return through the manhole to Felkrash to finish the quest.", new WorldPoint(3018, 3232, 0));
			default: throw unknown(name);
		}
	}

	private static Definition southernMainlandDefinitions(String name)
	{
		switch (name)
		{
			case "MYS_START": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Speak to Abigale", "Lumbridge Swamp",
				"Agree to help Abigale in the south-east swamp.", new WorldPoint(3237, 3155, 0));
			case "MYS_BOARD": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Take the manor rowboat", "Lumbridge Swamp",
				"Board the rowboat south of Abigale to reach the manor island.", new WorldPoint(3240, 3140, 0));
			case "MYS_BUCKET": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect a bucket", "Manor fountain",
				"Take an empty bucket from beside the fountain.", new WorldPoint(1619, 4816, 0));
			case "MYS_BARREL_SCENE": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Investigate the rain barrel", "Manor courtyard",
				"Search the rain barrel north of the fountain and watch the scene.", new WorldPoint(1615, 4829, 0));
			case "MYS_DRAIN": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Empty the rain barrel", "Manor courtyard",
				"Use the empty bucket on the barrel.", new WorldPoint(1615, 4829, 0));
			case "MYS_MANOR_KEY": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect the manor key", "Manor courtyard",
				"Search the emptied barrel for the manor key.", new WorldPoint(1615, 4829, 0));
			case "MYS_ENTRY": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Unlock the manor", "Manor entrance",
				"Open the front door with the manor key.", new WorldPoint(1636, 4824, 0));
			case "MYS_KNIFE": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Pick up the knife", "Manor entrance hall",
				"Take the knife from the table.", new WorldPoint(1639, 4831, 0));
			case "MYS_TOPAZ": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Try the pink-handled door", "Manor corridor",
				"Try the pink-handled door and finish the scene.", new WorldPoint(1635, 4838, 0));
			case "MYS_NOTE_LIBRARY": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect the library note", "Manor corridor",
				"Pick up the note near the pink-handled door.", new WorldPoint(1635, 4839, 0));
			case "MYS_READ_LIBRARY": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Read the library note", "At your current location",
				"Read the note in your inventory before investigating the painting.", null);
			case "MYS_PAINTING": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Cut open the painting", "Manor library",
				"Use the knife on the painting of the mountains and river.", new WorldPoint(1632, 4833, 0));
			case "MYS_RUBY_KEY": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect the ruby key", "Manor library",
				"Search the cut painting for its ruby key.", new WorldPoint(1632, 4833, 0));
			case "MYS_RUBY_DOOR": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Open the ruby door", "Manor east room",
				"Use the door with the ruby handle to enter the candle room.", new WorldPoint(1640, 4828, 0));
			case "MYS_TINDERBOX": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect a tinderbox", "Manor east room",
				"Search the shelves for a tinderbox.", new WorldPoint(1646, 4826, 0));
			case "MYS_CANDLES": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Light the remaining candles", "Manor east room",
				"Light the unlit candles around the room to dry the fuse.", new WorldPoint(1644, 4828, 0));
			case "MYS_FUSE": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Light the barrel fuse", "Manor east room",
				"Light the dry fuse with a tinderbox.", new WorldPoint(1647, 4830, 0));
			case "MYS_EXPLOSION": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Leave the candle room", "Manor east room",
				"Leave through the ruby door to trigger the explosion.", new WorldPoint(1640, 4828, 0));
			case "MYS_TREE": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Observe Lacey by the trees", "Manor garden",
				"Climb the damaged east wall and observe Lacey by the trees.", new WorldPoint(1630, 4849, 0));
			case "MYS_NOTE_GARDEN": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect the garden note", "Manor garden",
				"Pick up the note by the garden fence.", new WorldPoint(1632, 4850, 0));
			case "MYS_READ_GARDEN": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Read the garden note", "At your current location",
				"Read the note before playing the piano.", null);
			case "MYS_PIANO": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Solve the piano puzzle", "Manor outbuilding",
				"Play D, E, A, D on the piano. The guide follows partial input.", new WorldPoint(1647, 4841, 0));
			case "MYS_EMERALD_KEY": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect the emerald key", "Manor outbuilding",
				"Search the piano after solving the riddle.", new WorldPoint(1647, 4842, 0));
			case "MYS_EMERALD_DOOR": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Open the emerald door", "Manor corridor",
				"Return over the damaged wall and open the emerald-handled door.", new WorldPoint(1633, 4837, 0));
			case "MYS_DIAMOND_DOOR": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Try the diamond door", "Manor west corridor",
				"Try to enter the room with the godsword.", new WorldPoint(1629, 4842, 0));
			case "MYS_NOTE_KITCHEN": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect the third note", "Manor west corridor",
				"Pick up the note by the diamond door.", new WorldPoint(1630, 4842, 0));
			case "MYS_READ_KITCHEN": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Read the third note", "At your current location",
				"Read the note before inspecting the fireplace.", null);
			case "MYS_FIREPLACE": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Expose the fireplace switches", "Manor fireplace room",
				"Use a knife on the unlit fireplace.", new WorldPoint(1647, 4836, 0));
			case "MYS_GEMS": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Solve the fireplace puzzle", "Manor fireplace room",
				"Use the guide’s gemstone sequence and reset if a wrong switch was pressed.", new WorldPoint(1647, 4836, 0));
			case "MYS_SAPPHIRE_KEY": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect the sapphire key", "Manor fireplace room",
				"Search the solved fireplace for the sapphire key.", new WorldPoint(1647, 4836, 0));
			case "MYS_SAPPHIRE_DOOR": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Enter the sapphire room", "Manor west corridor",
				"Open the sapphire-handled door.", new WorldPoint(1628, 4829, 0));
			case "MYS_MIRROR": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Reflect the killer’s knives", "Manor sapphire room",
				"Move the mirror between you and the wardrobe marked by a black swirl.", new WorldPoint(1623, 4829, 0));
			case "MYS_REVEAL": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Watch the reveal", "Manor sapphire room",
				"Continue through the sapphire doorway if prompted and watch the reveal.", new WorldPoint(1623, 4829, 0));
			case "MYS_KILLER_KNIFE": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Pick up the killer’s knife", "Manor sapphire room",
				"Pick up the knife dropped in the room.", new WorldPoint(1623, 4829, 0));
			case "MYS_ABIGALE": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Confront Abigale", "Manor sapphire room",
				"Equip the killer’s knife and select Fight on Abigale.", new WorldPoint(1623, 4829, 0));
			case "MYS_EXIT_ROOM": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Leave the sapphire room", "Manor sapphire room",
				"Try the sapphire door and finish the last scene.", new WorldPoint(1628, 4829, 0));
			case "MYS_FINISH": return new Definition(QuestHelperQuest.MISTHALIN_MYSTERY, "Collect Mandy’s reward", "Manor entrance",
				"Speak to Mandy outside with three empty slots for the gems.", new WorldPoint(1636, 4817, 0));
			case "CORS_START": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Speak to Captain Tock", "North of Port Sarim",
				"Ask the captain about his cursed crew and agree to help.", new WorldPoint(3030, 3273, 0));
			case "CORS_SAIL": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Sail to Corsair Cove", "West Rimmington dock",
				"Speak to Captain Tock to take his boat to Corsair Cove.", new WorldPoint(2910, 3226, 0));
			case "CORS_ITHOI": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Ask Ithoi about the curse", "Ithoi’s hut",
				"Climb the south-west hut’s stairs and ask Ithoi about the curse.", new WorldPoint(2531, 2833, 0));
			case "CORS_ARSEN": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Hear Arsen’s account", "Central hut",
				"Climb upstairs and ask Arsen about the curse and ogre relic.", new WorldPoint(2555, 2856, 0));
			case "CORS_COLIN": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Hear Colin’s account", "Central hut",
				"Ask Colin upstairs about the curse and the telescope.", new WorldPoint(2555, 2856, 0));
			case "CORS_GNOCCI": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Hear Gnocci’s account", "North-west hut",
				"Ask Gnocci upstairs about the curse. Take the nearby tinderbox if needed.", new WorldPoint(2549, 2862, 0));
			case "CORS_RELIC": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Collect the ogre relic", "Corsair ship",
				"Board the ship and ask Captain Tock for the relic Arsen mentioned.", new WorldPoint(2578, 2839, 0));
			case "CORS_TESS": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Show Chief Tess the relic", "Corsair Cove Dungeon",
				"Climb down the hole west of the Cove and speak to Chief Tess with the relic.", new WorldPoint(2523, 2861, 0));
			case "CORS_SPADE": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Collect a spade", "Corsair Cove beach",
				"Pick up the spade south of Gnocci’s hut.", new WorldPoint(2552, 2846, 0));
			case "CORS_DOLL": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Dig up Gnocci’s doll", "Corsair Cove beach",
				"Dig by the tree south-west of the Cove and choose to search for the doll.", new WorldPoint(2504, 2840, 0));
			case "CORS_TELESCOPE": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Look through Ithoi’s telescope", "Ithoi’s hut",
				"Climb upstairs and use Ithoi’s telescope to investigate Colin’s account.", new WorldPoint(2531, 2833, 0));
			case "CORS_DOLL_REPORT": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Report the doll to Gnocci", "North-west hut",
				"Tell Gnocci upstairs what you found at the beach.", new WorldPoint(2549, 2862, 0));
			case "CORS_RELIC_REPORT": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Report the relic to Arsen", "Central hut",
				"Tell Arsen upstairs what Chief Tess said about the relic.", new WorldPoint(2555, 2856, 0));
			case "CORS_TELESCOPE_REPORT": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Report to Colin", "Central hut",
				"Tell Colin upstairs what you saw through the telescope.", new WorldPoint(2555, 2856, 0));
			case "CORS_THEORIES": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Report the three theories", "Corsair ship",
				"Tell Captain Tock that you ruled out the crew’s theories.", new WorldPoint(2578, 2839, 0));
			case "CORS_MEAL": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Ask Gnocci about the meal", "North-west hut",
				"Ask Gnocci who cooked the dinner.", new WorldPoint(2549, 2862, 0));
			case "CORS_MOTIVE": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Ask Arsen about Ithoi", "Central hut",
				"Ask Arsen upstairs why Ithoi might have poisoned the crew.", new WorldPoint(2555, 2856, 0));
			case "CORS_CONFESSION": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Confront Ithoi", "Ithoi’s hut",
				"Challenge Ithoi about the meal and tell him you can prove he is faking.", new WorldPoint(2531, 2833, 0));
			case "CORS_TINDERBOX": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Collect a tinderbox", "North-west hut",
				"Pick up the tinderbox beside Gnocci upstairs.", new WorldPoint(2549, 2862, 0));
			case "CORS_FIRE": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Light the driftwood", "Below Ithoi’s hut",
				"Use a tinderbox on the driftwood under the hut.", new WorldPoint(2531, 2838, 0));
			case "CORS_SCENE": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Watch Ithoi put out the fire", "Ithoi’s hut",
				"Finish the scene and speak to Ithoi again if prompted.", new WorldPoint(2531, 2838, 0));
			case "CORS_ACCUSATION": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Tell Captain Tock what happened", "Corsair ship",
				"Report that Ithoi is faking the curse. Prepare for the fight before climbing his stairs.", new WorldPoint(2578, 2839, 0));
			case "CORS_FIGHT": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Defeat Ithoi", "Ithoi’s hut",
				"Climb the stairs with food and combat gear and defeat Ithoi, who uses Magic.", new WorldPoint(2531, 2833, 0));
			case "CORS_FINISH": return new Definition(QuestHelperQuest.THE_CORSAIR_CURSE, "Collect the captain’s reward", "Corsair ship",
				"Tell Captain Tock that Ithoi has been defeated. Yusuf’s bank then opens.", new WorldPoint(2578, 2839, 0));
			case "FDR_HAMMER_PICKUP": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Take a hammer", "Giants’ Plateau",
				"Pick up a hammer from the plateau if you need one.", new WorldPoint(3350, 3162, 0));
			case "FDR_START": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Strike the hill giant", "Giants’ Plateau",
				"Use a hammer to get the injured hill giant’s attention with base Smithing 15.", new WorldPoint(3361, 3147, 0));
			case "FDR_KOVAC": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Speak to Kovac", "Giants’ Plateau",
				"Talk to Kovac and agree to investigate the cave.", new WorldPoint(3361, 3147, 0));
			case "FDR_ENTER": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Enter the Foundry", "Giants’ Plateau",
				"Enter the cave with Kovac or re-enter it if you left.", new WorldPoint(3361, 3150, 0));
			case "FDR_REPAIR_WHEEL": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Repair the polishing wheel", "Giants’ Foundry",
				"Repair the wheel with two oak logs, five nails, raw wool and a hammer.", new WorldPoint(3363, 11485, 0));
			case "FDR_REPAIR_GRIND": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Repair the grindstone", "Giants’ Foundry",
				"Use a chisel to repair the grindstone.", new WorldPoint(3362, 11492, 0));
			case "FDR_REPAIR_HAMMER": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Repair the trip hammer", "Giants’ Foundry",
				"Use an oak log, five nails and a hammer to repair the trip hammer.", new WorldPoint(3364, 11497, 0));
			case "FDR_REPAIRS_DONE": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Report the repairs", "Giants’ Foundry",
				"Speak to Kovac once the three stations are repaired.", new WorldPoint(3366, 11485, 0));
			case "FDR_COMMISSION": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Accept the tutorial commission", "Giants’ Foundry",
				"Ask Kovac for the first commission.", new WorldPoint(3366, 11485, 0));
			case "FDR_CRATE": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Collect commission metal", "Giants’ Foundry",
				"Search the supply crate with 20 free slots. Use the bank chest if needed.", new WorldPoint(3370, 11483, 0));
			case "FDR_FILL": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Fill the crucible", "Giants’ Foundry",
				"Add the supplied bars and metal items to the crucible until it is full.", new WorldPoint(3370, 11487, 0));
			case "FDR_MOULD_TALK": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Ask Kovac about moulds", "Giants’ Foundry",
				"Ask Kovac how to set the mould after filling the crucible.", new WorldPoint(3366, 11485, 0));
			case "FDR_MOULD": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Set the commission mould", "Giants’ Foundry",
				"Choose the forte, blade and tip for the commission, then set the mould.", new WorldPoint(3370, 11486, 0));
			case "FDR_POUR_TALK": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Ask Kovac about the pour", "Giants’ Foundry",
				"Ask Kovac how to pour the metal after setting the mould.", new WorldPoint(3366, 11485, 0));
			case "FDR_POUR": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Pour molten metal into the mould", "Giants’ Foundry",
				"Pour the full crucible into the set mould.", new WorldPoint(3370, 11487, 0));
			case "FDR_WATER": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Prepare a bucket of water", "Giants’ Foundry",
				"Take a bucket from the pile and fill it at the waterfall.", new WorldPoint(3372, 11501, 0));
			case "FDR_TAKE": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Lift the preform from the mould", "Giants’ Foundry",
				"Clear both hands, then take the preform with a bucket of water or equipped ice gloves.", new WorldPoint(3370, 11486, 0));
			case "FDR_STORAGE": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Retrieve the stored preform", "Giants’ Foundry",
				"Recover the current preform from the storage rack.", new WorldPoint(3369, 11501, 0));
			case "FDR_RECOVER": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Ask Kovac about a missing preform", "Giants’ Foundry",
				"Check the mould and storage, then speak to Kovac if the preform is missing.", new WorldPoint(3366, 11485, 0));
			case "FDR_SHAPE_HAMMER": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Hammer the heated preform", "Giants’ Foundry",
				"Keep the heat in the red range and use the trip hammer until the next section.", new WorldPoint(3364, 11497, 0));
			case "FDR_SHAPE_GRIND": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Grind the preform", "Giants’ Foundry",
				"Keep the heat in the yellow range and use the grindstone until the next section.", new WorldPoint(3362, 11492, 0));
			case "FDR_SHAPE_POLISH": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Polish the preform", "Giants’ Foundry",
				"Keep the heat in the green range and use the polishing wheel to finish the sword.", new WorldPoint(3363, 11485, 0));
			case "FDR_FINISH": return new Definition(QuestHelperQuest.SLEEPING_GIANTS, "Hand the sword to Kovac", "Giants’ Foundry",
				"Give Kovac the finished sword and finish the tutorial dialogue.", new WorldPoint(3366, 11485, 0));
			default: throw unknown(name);
		}
	}

	private static Definition varrockDefinitions(String name)
	{
		switch (name)
		{
			case "DAD_START": return new Definition(QuestHelperQuest.DADDYS_HOME, "Speak to Marlo", "Varrock estate agent",
				"Start the quest with Marlo. You can pick up a saw here.", new WorldPoint(3241, 3471, 0));
			case "DAD_YARLO": return new Definition(QuestHelperQuest.DADDYS_HOME, "Speak to Old Man Yarlo", "Yarlo’s house",
				"Visit Yarlo’s house west of Aubury’s Rune Shop.", new WorldPoint(3240, 3395, 0));
			case "DAD_REMOVE": return new Definition(QuestHelperQuest.DADDYS_HOME, "Remove the remaining old furniture", "Yarlo’s house",
				"Remove the remaining broken furniture. Right-click the carpet to find Remove.", new WorldPoint(3240, 3395, 0));
			case "DAD_REPORT": return new Definition(QuestHelperQuest.DADDYS_HOME, "Report the cleared house", "Yarlo’s house",
				"Speak to Yarlo after clearing the furniture and finish or skip the construction cutscene.", new WorldPoint(3240, 3395, 0));
			case "DAD_LOGS": return new Definition(QuestHelperQuest.DADDYS_HOME, "Collect waxwood logs", "Yarlo’s kitchen",
				"Search the kitchen crates for any missing waxwood logs.", new WorldPoint(3243, 3398, 0));
			case "DAD_MILL": return new Definition(QuestHelperQuest.DADDYS_HOME, "Mill the waxwood", "Varrock sawmill",
				"Speak to the Sawmill Operator to convert the waxwood free of charge. Buy or mill any regular supplies you still need.", new WorldPoint(3302, 3492, 0));
			case "DAD_CARPET": return new Definition(QuestHelperQuest.DADDYS_HOME, "Lay the carpet", "Yarlo’s house",
				"Right-click the carpet spot and build the carpet with three bolts of cloth.", new WorldPoint(3239, 3395, 0));
			case "DAD_WEST_STOOL": return new Definition(QuestHelperQuest.DADDYS_HOME, "Build the western stool", "Yarlo’s house",
				"Build the western stool with one plank and at least two nails.", new WorldPoint(3239, 3394, 0));
			case "DAD_WEST_TABLE": return new Definition(QuestHelperQuest.DADDYS_HOME, "Build the western table", "Yarlo’s house",
				"Build the western table with three planks and at least four nails.", new WorldPoint(3240, 3394, 0));
			case "DAD_CHAIR": return new Definition(QuestHelperQuest.DADDYS_HOME, "Build the chair", "Yarlo’s house",
				"Build the chair with two planks and at least two nails.", new WorldPoint(3241, 3393, 0));
			case "DAD_EAST_STOOL": return new Definition(QuestHelperQuest.DADDYS_HOME, "Build the eastern stool", "Yarlo’s house",
				"Build the eastern stool with one plank and at least two nails.", new WorldPoint(3244, 3394, 0));
			case "DAD_EAST_TABLE": return new Definition(QuestHelperQuest.DADDYS_HOME, "Build the eastern table", "Yarlo’s house",
				"Build the eastern table with three planks and at least four nails.", new WorldPoint(3245, 3394, 0));
			case "DAD_BED": return new Definition(QuestHelperQuest.DADDYS_HOME, "Build the waxwood bed", "Yarlo’s house",
				"Build the bed with three waxwood planks and two bolts of cloth.", new WorldPoint(3242, 3398, 0));
			case "DAD_INSPECT": return new Definition(QuestHelperQuest.DADDYS_HOME, "Show Yarlo the finished house", "Yarlo’s house",
				"Speak to Yarlo after all seven pieces of furniture are built.", new WorldPoint(3240, 3395, 0));
			case "DAD_FINISH": return new Definition(QuestHelperQuest.DADDYS_HOME, "Collect Marlo’s reward", "Varrock estate agent",
				"Report to Marlo and collect the reward. Keep the crate contents you can use on later quests.", new WorldPoint(3241, 3471, 0));
			case "DAD_CRATE": return new Definition(QuestHelperQuest.DADDYS_HOME, "Open Marlo’s crate", "At your current location",
				"Open Marlo’s crate to collect the construction supplies. Unnote the materials you need when you next use a bank.", null);
			case "RUFF_START": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Speak to Talia", "Dog Shelter",
				"Agree to help Talia at the shelter south-west of Edgeville Monastery.", new WorldPoint(3037, 3457, 0));
			case "RUFF_GERTRUDE": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Ask Gertrude about the missing dogs", "Gertrude’s house",
				"Speak to Gertrude about the lost dogs.", new WorldPoint(3151, 3413, 0));
			case "RUFF_GUARD": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Find the stray dog", "West Varrock",
				"Interact with the stray dog barking at the guard south of the western bank.", new WorldPoint(3180, 3425, 0));
			case "RUFF_DEN_TRAIL": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Follow the stray dog to its den", "Varrock",
				"Follow the dog to the house west of Thessalia’s shop.", new WorldPoint(3180, 3425, 0));
			case "RUFF_BOX": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Inspect the chewed box", "Stray dog’s den",
				"Inspect the chewed box and finish the dialogue.", new WorldPoint(3195, 3413, 0));
			case "RUFF_NEWS": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Inspect the torn newspaper", "Stray dog’s den",
				"Inspect the newspaper and finish the dialogue.", new WorldPoint(3197, 3413, 0));
			case "RUFF_BEDDING": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Inspect the rough bedding", "Stray dog’s den",
				"Inspect the bedding and finish the dialogue.", new WorldPoint(3195, 3416, 0));
			case "RUFF_SCENT": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Ask the dog to pick up the trail", "Stray dog’s den",
				"Interact with the dog in the den once the three clues have been inspected.", new WorldPoint(3196, 3414, 0));
			case "RUFF_RECOVER_DOG": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Find the stray dog again", "Stray dog’s den",
				"Speak to the stray dog in its den to restore it as your follower.", new WorldPoint(3196, 3414, 0));
			case "RUFF_GUILD_TRAIL": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Follow the dog towards the Cooks’ Guild", "North of the Cooks’ Guild",
				"Follow the dog north of the guild and interact there if the cutscene needs prompting.", new WorldPoint(3146, 3456, 0));
			case "RUFF_GUILD_DOG": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Take the stray dog with you", "North of the Cooks’ Guild",
				"Ask the stray dog to follow you. Dismiss your current pet if it is taking the follower slot.", new WorldPoint(3146, 3456, 0));
			case "RUFF_PICKLENOSE": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Speak to Picklenose", "West of Varrock",
				"Bring the stray dog to Picklenose and ask about the puppy.", new WorldPoint(3130, 3436, 0));
			case "RUFF_SEW": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Make a stuffed dog", "At your current location",
				"Use grain on fur with a needle and thread, or with a costume needle.", null);
			case "RUFF_TRADE": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Finish the trade with Picklenose", "West of Varrock",
				"Speak to Picklenose with the stray dog following. Hand over the stuffed dog if you have not yet given it to him.", new WorldPoint(3130, 3436, 0));
			case "RUFF_PUG": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Collect the puppy", "West of Varrock",
				"Pick up the stray puppy near Picklenose.", new WorldPoint(3131, 3435, 0));
			case "RUFF_LAST_SCENT": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Ask the dog for the last trail", "West of Varrock",
				"Talk to the stray dog near Picklenose to find the last puppy.", new WorldPoint(3132, 3436, 0));
			case "RUFF_WALL": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Follow the dog to the broken wall", "North-west Varrock wall",
				"Follow the dog to the gap and watch the cutscene.", new WorldPoint(3136, 3467, 0));
			case "RUFF_CHALLENGE": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Enter the outlaws’ camp", "North-west Varrock wall",
				"Tell the dog you are ready to fight the two outlaws.", new WorldPoint(3136, 3467, 0));
			case "RUFF_OUTLAWS": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Defeat both outlaws", "Outlaws’ camp",
				"Defeat the level 22 and 23 outlaws in the camp, then watch the cutscene.", new WorldPoint(3135, 3475, 0));
			case "RUFF_REUNITE": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Speak to the dog after the fight", "North-west Varrock wall",
				"Speak to the dog by the outlaws’ camp and finish the reunion dialogue.", new WorldPoint(3136, 3467, 0));
			case "RUFF_PUPPIES": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Collect the remaining puppies", "Stray dog’s den",
				"Gather any of the three puppies you are missing from the den.", new WorldPoint(3196, 3414, 0));
			case "RUFF_DEN_GOODBYE": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Speak to the dog in the den", "Stray dog’s den",
				"Speak to the stray dog once all three puppies are in your inventory.", new WorldPoint(3197, 3414, 0));
			case "RUFF_FINISH": return new Definition(QuestHelperQuest.A_RUFF_SITUATION, "Bring the puppies to Talia", "Dog Shelter",
				"Take the three puppies to Talia to finish the quest.", new WorldPoint(3037, 3457, 0));
			case "BAW_START": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Speak to Farmer Bea", "Farm near the Digsite",
				"Agree to collect bees for Farmer Bea.", new WorldPoint(3313, 3376, 0));
			case "BAW_DEALER": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Collect the bee box", "Grand Exchange",
				"Speak to the Bee Dealer to receive the box or replace it if it went missing.", new WorldPoint(3188, 3494, 0));
			case "BAW_RETURN_BEES": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Deliver the bee box", "Farm near the Digsite",
				"Return the box to Farmer Bea. Shake the box if the insects become agitated.", new WorldPoint(3313, 3376, 0));
			case "BAW_BEE_SCENE": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Continue after the bee delivery", "Farm near the Digsite",
				"Speak to Farmer Bea after delivering the box and watch the cutscene.", new WorldPoint(3313, 3376, 0));
			case "BAW_WASP_TASK": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Ask about catching wasps", "Farm near the Digsite",
				"Speak to Farmer Bea after the cutscene to start the wasp task.", new WorldPoint(3313, 3376, 0));
			case "BAW_EQUIPMENT": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Take the hunting equipment", "Farm equipment crate",
				"Take the missing equipment from the crate beside Farmer Bea.", new WorldPoint(3315, 3376, 0));
			case "BAW_EQUIP": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Equip the hat and insect net", "At your current location",
				"Equip the bee hunter’s hat and insect net.", null);
			case "BAW_CATCH_WASPS": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Catch wasps for their stings", "Bee farm wasp swarms",
				"Net wasps and calm the swarm when it becomes enraged. Gather any stings still needed.", new WorldPoint(3316, 3363, 0));
			case "BAW_WASP_REPORT": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Report the wasp catch", "Farm near the Digsite",
				"Speak to Farmer Bea with 50 wasp stings.", new WorldPoint(3313, 3376, 0));
			case "BAW_BIRD_TASK": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Ask about the honey buzzards", "Farm near the Digsite",
				"Continue Farmer Bea’s dialogue after the wasp cutscene.", new WorldPoint(3313, 3376, 0));
			case "BAW_SNARES": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Get bird snares", "Farm near the Digsite",
				"Ask Farmer Bea for snares or bring a replacement if yours are missing.", new WorldPoint(3313, 3376, 0));
			case "BAW_CATCH_BIRDS": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Catch honey buzzards", "Bee farm bird traps",
				"Set the available bird snares and collect the brown feathers from the catches.", new WorldPoint(3324, 3361, 0));
			case "BAW_BIRD_REPORT": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Report the honey buzzard catch", "Farm near the Digsite",
				"Speak to Farmer Bea once you have caught five birds and have 50 brown feathers.", new WorldPoint(3313, 3376, 0));
			case "BAW_BIRD_SCENE": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Speak to Bea after the cutscene", "Farm near the Digsite",
				"Speak to Farmer Bea again before making the darts.", new WorldPoint(3313, 3376, 0));
			case "BAW_DARTS": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Make the remaining wasp darts", "At your current location",
				"Use wasp stings on brown feathers until you have 50 wasp darts.", null);
			case "BAW_FINISH": return new Definition(QuestHelperQuest.THE_BIRDS_AND_THE_WASPS, "Deliver the wasp darts", "Farm near the Digsite",
				"Bring 50 wasp darts to Farmer Bea to finish the quest.", new WorldPoint(3313, 3376, 0));
			default: throw unknown(name);
		}
	}

	private static Definition southernMorytaniaDefinitions(String name)
	{
		switch (name)
		{
			case "HMI_ZEALOT": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Speak to the Zealot", "Abandoned Mine",
				"Ask the Zealot about the mine and how its lift is operated.", new WorldPoint(3443, 3258, 0));
			case "HMI_LIFT_KEY": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Obtain the Zealot’s key", "Abandoned Mine",
				"Pickpocket the Zealot for the lift key after asking about the mine.", new WorldPoint(3443, 3258, 0));
			case "HMI_SOUTH": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Enter the mine by the south cart tunnel", "Abandoned Mine",
				"Use the south cart tunnel and descend towards the fungus and cart controls.", new WorldPoint(3429, 3225, 0));
			case "HMI_FUNGUS": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Pick a glowing fungus", "Abandoned Mine south workings",
				"Pick a glowing fungus beside the stagnant pool. It crumbles if carried outside.", new WorldPoint(2793, 4493, 0));
			case "HMI_CART_LOAD": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Load the fungus into the cart", "Abandoned Mine cart room",
				"Use the glowing fungus on the puzzle cart.", new WorldPoint(2778, 4506, 0));
			case "HMI_CART_SEND": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Send the loaded cart to the north workings", "Abandoned Mine cart room",
				"Use the guide’s lever settings and start the cart from the Points Settings panel. Check that the cart reaches the north side.", new WorldPoint(2770, 4522, 0));
			case "HMI_NORTH": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Take the north cart tunnel", "Abandoned Mine",
				"Return by the ladders and take the north cart tunnel to the fungus collection ladder.", new WorldPoint(3430, 3233, 0));
			case "HMI_COLLECT": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Collect the delivered fungus", "Abandoned Mine north workings",
				"Use the north-west ladder, search the delivered cart and take the glowing fungus.", new WorldPoint(2774, 4537, 0));
			case "HMI_CHISEL": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Collect the spare chisel", "Abandoned Mine lift room",
				"Pick up the spare chisel beside the water valve. Take the lift back up first if you have already descended.", new WorldPoint(2800, 4500, 0));
			case "HMI_VALVE": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Turn on the water valve", "Abandoned Mine lift room",
				"Unlock the valve with the Zealot’s key if needed. Turn it and be ready to run to the lift.", new WorldPoint(2808, 4496, 0));
			case "HMI_LIFT": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Descend the lift with the fungus", "Abandoned Mine lift room",
				"Take the lift before the valve closes. Keep the glowing fungus in your inventory.", new WorldPoint(2807, 4492, 0));
			case "HMI_DAYTH_STAIRS": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Enter the eastern chamber", "Abandoned Mine flooded level",
				"Follow the flooded passage and take the east stairs with the fungus as a light source.", new WorldPoint(2748, 4437, 0));
			case "HMI_DAYTH": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Defeat Treus Dayth", "Abandoned Mine eastern chamber",
				"Try to take the key, then defeat Treus Dayth while avoiding the moving machinery.", new WorldPoint(2788, 4455, 0));
			case "HMI_CRYSTAL_KEY": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Take the crystal-mine key", "Abandoned Mine eastern chamber",
				"Pick up the key after defeating Treus Dayth.", new WorldPoint(2788, 4455, 0));
			case "HMI_CRYSTAL_STAIRS": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Enter the crystal workings", "Abandoned Mine flooded level",
				"Return to the flooded level and take the west stairs with the fungus and crystal-mine key.", new WorldPoint(2694, 4437, 0));
			case "HMI_FINISH": return new Definition(QuestHelperQuest.HAUNTED_MINE, "Cut a salve crystal", "Abandoned Mine crystal workings",
				"Use a chisel on the crystal outcrop with current Crafting 35.", new WorldPoint(2787, 4428, 0));
			case "MOR_DIARY": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Find Herbi Flax’s diary", "Mort’ton south house",
				"Search the shelf in the south building for the diary.", new WorldPoint(3481, 3279, 0));
			case "MOR_READ": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Read Herbi Flax’s diary", "At your current location",
				"Read the diary to learn to make Serum 207.", null);
			case "MOR_BREW": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Brew Serum 207", "At your current location",
				"Add ashes to an unfinished tarromin potion with current Herblore 15. Brew at least one yourself for the quest.", null);
			case "MOR_RAZ_CURE": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Cure Razmire temporarily", "Mort’ton general store",
				"Use one dose of Serum 207 on Razmire to make him coherent.", new WorldPoint(3488, 3296, 0));
			case "MOR_RAZ_START": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Ask Razmire about the shades", "Mort’ton general store",
				"Speak to Razmire and agree to kill five Loar Shades.", new WorldPoint(3488, 3296, 0));
			case "MOR_SHADES": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Kill the outstanding Loar Shades", "Mort’ton",
				"Kill the remaining Loar Shades for Razmire and pick up their remains.", new WorldPoint(3488, 3287, 0));
			case "MOR_RAZ_RECURE": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Restore Razmire before reporting", "Mort’ton general store",
				"If Razmire has become afflicted again, use another dose of Serum 207.", new WorldPoint(3488, 3296, 0));
			case "MOR_RAZ_REPORT": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Bring the shade remains to Razmire", "Mort’ton general store",
				"Report the kills to Razmire and hand over the remains for his experiments.", new WorldPoint(3488, 3296, 0));
			case "MOR_ULS_CURE": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Cure Ulsquire temporarily", "Mort’ton priest’s house",
				"Use a dose of Serum 207 on Ulsquire if he is afflicted.", new WorldPoint(3496, 3289, 0));
			case "MOR_ULS_REMAINS": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Show the remains to Ulsquire", "Mort’ton priest’s house",
				"Bring Ulsquire a set of Loar remains and let him examine it.", new WorldPoint(3496, 3289, 0));
			case "MOR_ULS_TEMPLE": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Ask Ulsquire about the temple", "Mort’ton priest’s house",
				"Finish Ulsquire’s dialogue about cremating the shades and repairing the temple.", new WorldPoint(3496, 3289, 0));
			case "MOR_OIL_SUPPLY": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Get olive oil and temple supplies", "Mort’ton general store",
				"Use Razmire’s stores while he is coherent, or bring the supplies you already own.", new WorldPoint(3488, 3296, 0));
			case "MOR_REPAIR": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Help repair the Flamtaer temple", "Flamtaer temple",
				"Repair the temple with beams, bricks and swamp paste. Use the Shades of Mort’ton world if you want help finishing it.", new WorldPoint(3506, 3316, 0));
			case "MOR_LIGHT": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Light the temple altar", "Flamtaer temple",
				"Use a tinderbox on the rebuilt altar if no one has lit it.", new WorldPoint(3506, 3316, 0));
			case "MOR_SANCTITY": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Build the sanctity needed for sacred oil", "Flamtaer temple",
				"Repair or reinforce the temple until you have at least 10 percent sanctity to bless the oil.", new WorldPoint(3506, 3316, 0));
			case "MOR_SACRED": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Bless olive oil at the flame", "Flamtaer temple",
				"Use olive oil on the lit altar with at least 10 percent sanctity.", new WorldPoint(3506, 3316, 0));
			case "MOR_PYRE_LOG": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Prepare a pyre log", "At your current location",
				"Use at least two doses of sacred oil on an ordinary log.", null);
			case "MOR_BURN": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Cremate Loar remains", "Mort’ton funeral pyre",
				"Place the pyre log and Loar remains on a pyre, then light it with a tinderbox.", new WorldPoint(3507, 3277, 0));
			case "MOR_FINISH_CURE": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Restore Ulsquire for the final dialogue", "Mort’ton priest’s house",
				"If Ulsquire is afflicted, use a dose of Serum 207 or an available Serum 208.", new WorldPoint(3496, 3289, 0));
			case "MOR_FINISH": return new Definition(QuestHelperQuest.SHADES_OF_MORTTON, "Report the cremation to Ulsquire", "Mort’ton priest’s house",
				"Speak to Ulsquire after the cremation to finish the quest.", new WorldPoint(3496, 3289, 0));
			case "SHF_CROSS": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Cross to the snail’s island", "Haunted Woods",
				"Use the stepping stone west of fairy ring ALQ.", new WorldPoint(3568, 3488, 0));
			case "SHF_START": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Speak to the juvenile snail", "Haunted Woods island",
				"Speak to the snail and offer to help it.", new WorldPoint(3564, 3493, 0));
			case "SHF_LEAVES": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Gather fresh leaves for the snail", "Haunted Woods",
				"Cross off the island if needed and collect five fresh leaves to its north-east.", new WorldPoint(3575, 3508, 0));
			case "SHF_LEECH": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Defeat the leech", "Haunted Woods island",
				"Return across the stepping stone and defeat the leech attacking the snail.", new WorldPoint(3565, 3493, 0));
			case "SHF_FEED": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Feed the snail", "Haunted Woods island",
				"Speak to the snail with five fresh leaves.", new WorldPoint(3564, 3493, 0));
			case "SHF_BRANCHES": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Gather dew-covered branches", "Haunted Woods",
				"Gather the remaining branches to the south-east. Each produces two restorative dew.", new WorldPoint(3575, 3483, 0));
			case "SHF_STRIP": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Strip the dew from the branches", "At your current location",
				"Strip the branches until you have ten restorative dew.", null);
			case "SHF_HEAL": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Heal the snail with restorative dew", "Haunted Woods island",
				"Return to the island and speak to the snail with ten restorative dew.", new WorldPoint(3564, 3493, 0));
			case "SHF_NAME": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Name the snail", "Haunted Woods island",
				"Speak to the snail and choose a name.", new WorldPoint(3564, 3493, 0));
			case "SHF_AXE": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Pick up the nearby bronze axe", "Haunted Woods",
				"Pick up the bronze axe east of the island if you need one.", new WorldPoint(3581, 3486, 0));
			case "SHF_STICKS": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Gather strong sticks for the shelter", "Haunted Woods",
				"Collect five strong sticks east of the island.", new WorldPoint(3581, 3486, 0));
			case "SHF_SHELTER": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Build the snail’s shelter", "Haunted Woods island",
				"Use an axe and five strong sticks at the buildable tree.", new WorldPoint(3563, 3492, 0));
			case "SHF_SHELTER_TALK": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Speak to the snail about the shelter", "Haunted Woods island",
				"Find the snail at its shelter and finish the conversation.", new WorldPoint(3564, 3493, 0));
			case "SHF_SECOND_LEAVES": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Gather the second batch of leaves", "Haunted Woods",
				"Cross off the island and bring back five fresh leaves.", new WorldPoint(3575, 3508, 0));
			case "SHF_RETURN_FOOD": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Return with the second batch", "Haunted Woods island",
				"Take the leaves across the stepping stone and speak to the snail.", new WorldPoint(3564, 3493, 0));
			case "SHF_FINISH": return new Definition(QuestHelperQuest.A_SHELL_OF_A_FRIEND, "Defeat SnelmLover500", "Haunted Woods island",
				"Defeat SnelmLover500 on the island to finish the quest.", new WorldPoint(3564, 3493, 0));
			default: throw unknown(name);
		}
	}

	private static Definition earlySailingDefinitions(String name)
	{
		switch (name)
		{
			case "PT_START_PASSAGE": return new Definition(QuestHelperQuest.PRYING_TIMES, "Reach the Pandemonium", "The Pandemonium docks",
				"Take Captain Tobias’s crossing or sail your own boat to the Pandemonium.", new WorldPoint(3070, 2987, 0));
			case "PT_START": return new Definition(QuestHelperQuest.PRYING_TIMES, "Ask Steve about Old Grog", "The Pandemonium bar",
				"Talk to Steve Beanie with your captain’s log.", new WorldPoint(3050, 2966, 0));
			case "PT_TASK": return new Definition(QuestHelperQuest.PRYING_TIMES, "Accept Steve’s courier task", "The Pandemonium bar",
				"Ask Steve about his delivery and accept the pirate looty task. Make room in the task list if needed.", new WorldPoint(3050, 2966, 0));
			case "PT_SARIM": return new Definition(QuestHelperQuest.PRYING_TIMES, "Bring your boat to Port Sarim", "Port Sarim docks",
				"Sail to Port Sarim, moor and disembark to collect the quest cargo.", new WorldPoint(3051, 3193, 0));
			case "PT_COLLECT": return new Definition(QuestHelperQuest.PRYING_TIMES, "Collect the quest cargo", "Port Sarim ledger",
				"Take the crate of pirate looty from the ledger table.", new WorldPoint(3028, 3194, 0));
			case "PT_LOAD": return new Definition(QuestHelperQuest.PRYING_TIMES, "Stow the quest cargo", "Your sailing vessel",
				"Board your boat if needed and put the crate of pirate looty into its cargo hold.", new WorldPoint(3051, 3193, 0));
			case "PT_CARGO_SAIL": return new Definition(QuestHelperQuest.PRYING_TIMES, "Deliver the cargo by boat", "The Pandemonium docks",
				"Sail the boat containing the quest cargo back to the Pandemonium and dock.", new WorldPoint(3070, 2987, 0));
			case "PT_UNLOAD": return new Definition(QuestHelperQuest.PRYING_TIMES, "Take the crate out of the hold", "The Pandemonium docks",
				"Take out the quest crate and disembark with it.", new WorldPoint(3070, 2987, 0));
			case "PT_DELIVER": return new Definition(QuestHelperQuest.PRYING_TIMES, "Hand the looty to the dock ledger", "The Pandemonium ledger",
				"Disembark with the crate if still aboard, then deposit it at the ledger table.", new WorldPoint(3061, 2985, 0));
			case "PT_REPORT": return new Definition(QuestHelperQuest.PRYING_TIMES, "Report the delivery to Steve", "The Pandemonium bar",
				"Tell Steve that you delivered the cargo.", new WorldPoint(3050, 2966, 0));
			case "PT_TO_THURGO": return new Definition(QuestHelperQuest.PRYING_TIMES, "Sail back to the mainland", "Port Sarim docks",
				"Return to Port Sarim, then go south to Thurgo’s hut.", new WorldPoint(3051, 3193, 0));
			case "PT_THURGO": return new Definition(QuestHelperQuest.PRYING_TIMES, "Ask Thurgo to make the crowbar", "Mudskipper Point",
				"Bring Thurgo a redberry pie, steel bar and hammer for the special key.", new WorldPoint(3000, 3145, 0));
			case "PT_KEY_PASSAGE": return new Definition(QuestHelperQuest.PRYING_TIMES, "Bring the crowbar across to Steve", "The Pandemonium docks",
				"Take the crossing or sail back with Thurgo’s crowbar.", new WorldPoint(3070, 2987, 0));
			case "PT_KEY": return new Definition(QuestHelperQuest.PRYING_TIMES, "Show the special key to Steve", "The Pandemonium bar",
				"Give Steve the news that you made the crowbar.", new WorldPoint(3050, 2966, 0));
			case "PT_TEST_SAIL": return new Definition(QuestHelperQuest.PRYING_TIMES, "Sail to the sealed crate", "Waters north-west of the Pandemonium",
				"Board your boat with the crowbar and sail to the sealed crate north-west of the island.", new WorldPoint(3013, 2998, 0));
			case "PT_TEST": return new Definition(QuestHelperQuest.PRYING_TIMES, "Pry open the sealed crate", "Waters north-west of the Pandemonium",
				"Use the crowbar to open the sealed crate and take the stout.", new WorldPoint(3013, 2998, 0));
			case "PT_STOUT_BOARD": return new Definition(QuestHelperQuest.PRYING_TIMES, "Board a boat before drinking the stout", "An available Sailing dock",
				"Board your boat at an accessible dock. Stop navigating before you drink the stout.", null);
			case "PT_STOUT": return new Definition(QuestHelperQuest.PRYING_TIMES, "Sample the fish bladder stout", "Your sailing vessel",
				"Release the helm and drink the stout aboard your boat. A level-14 Drink Troll can appear.", null);
			case "PT_TROLL": return new Definition(QuestHelperQuest.PRYING_TIMES, "Deal with the Drink Troll", "Waters north-west of the Pandemonium",
				"Defeat the Drink Troll if it is still attacking you.", new WorldPoint(3013, 2998, 0));
			case "PT_RETURN": return new Definition(QuestHelperQuest.PRYING_TIMES, "Return to the Pandemonium", "The Pandemonium docks",
				"Return to the Pandemonium with the crowbar.", new WorldPoint(3070, 2987, 0));
			case "PT_TEST_REPORT": return new Definition(QuestHelperQuest.PRYING_TIMES, "Tell Steve the crowbar works", "The Pandemonium bar",
				"Tell Steve about opening the crate.", new WorldPoint(3050, 2966, 0));
			case "PT_FINISH": return new Definition(QuestHelperQuest.PRYING_TIMES, "Open Steve’s crate", "The Pandemonium bar",
				"Open the sealed crate in the corner with the crowbar to finish the quest.", new WorldPoint(3048, 2965, 0));
			case "CA_CATHERBY": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Reach Catherby by boat", "Catherby dock",
				"Take your boat to Catherby, moor and disembark to speak to Arhein.", new WorldPoint(2796, 3412, 0));
			case "CA_START": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Ask Arhein about the duck", "Catherby docks",
				"Speak to Arhein about the duck and offer to help.", new WorldPoint(2803, 3430, 0));
			case "CA_COUNCIL": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Speak to Councillor Catherine", "Catherby council office",
				"Ask Catherine for form cr-4p or a replacement if needed.", new WorldPoint(2825, 3454, 0));
			case "CA_CHARCOAL": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Collect charcoal for the form", "Catherby council office",
				"Search the cabinet for charcoal.", new WorldPoint(2827, 3453, 0));
			case "CA_FILL": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Fill out form cr-4p", "Catherby council office",
				"Complete all eight questions. Your later audit responses must match.", null);
			case "CA_FORM": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Hand in form cr-4p", "Catherby council office",
				"Give Catherine the completed form and continue the conversation.", new WorldPoint(2825, 3454, 0));
			case "CA_FORM_REPORT": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Continue the council discussion", "Catherby council office",
				"Speak to Catherine after handing in cr-4p.", new WorldPoint(2825, 3454, 0));
			case "CA_MAYOR_ASK": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Ask Arhein about the mayor", "Catherby docks",
				"Ask Arhein how to contact the mayor.", new WorldPoint(2803, 3430, 0));
			case "CA_KIT": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Get the mayoral fishing kit", "Catherby fishing shop",
				"Ask Harry for the fishbowl and tiny net. The initial kit costs 50 coins.", new WorldPoint(2831, 3444, 0));
			case "CA_CATCH": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Fish the mayor from the aquarium", "Catherby fishing shop",
				"Use Harry’s fishbowl and tiny net at the aquarium.", new WorldPoint(2831, 3444, 0));
			case "CA_MAYOR_SHOW": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Introduce the mayor to Arhein", "Catherby docks",
				"Show Arhein the mayor you caught.", new WorldPoint(2803, 3430, 0));
			case "CA_MAYOR_RECOVER": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Recover the mayor", "Catherby docks",
				"Ask Arhein for a replacement mayor.", new WorldPoint(2803, 3430, 0));
			case "CA_BYLAW": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Ask to change the by-law", "Catherby council office",
				"Bring the mayor and ask Catherine about changing the by-law.", new WorldPoint(2825, 3454, 0));
			case "CA_AUDIT": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Complete Catherine’s audit", "Catherby council office",
				"Use the embedded guide to match your answers to the submitted form.", new WorldPoint(2825, 3454, 0));
			case "CA_SECOND_FORM": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Collect form 7r4-5h", "Catherby council office",
				"Ask Catherine for form 7r4-5h.", new WorldPoint(2825, 3454, 0));
			case "CA_SIGN": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Get the mayor’s signature", "Catherby council office",
				"Use the second form on the mayor.", null);
			case "CA_RETURN_FORM": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Hand in the signed form", "Catherby council office",
				"Show Councillor Catherine the signed form.", new WorldPoint(2825, 3454, 0));
			case "CA_NEWS": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Tell Arhein about the amended by-law", "Catherby docks",
				"Give Arhein the good news and ask about charting the current.", new WorldPoint(2803, 3430, 0));
			case "CA_DUCK": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Collect the current duck", "Catherby docks",
				"Check your cargo hold or ask Arhein for a replacement duck.", new WorldPoint(2803, 3430, 0));
			case "CA_BOARD": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Board your boat for charting", "Catherby dock",
				"Board your boat with the current duck.", new WorldPoint(2796, 3412, 0));
			case "CA_DUCK_SAIL": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Sail to the start of the Catherby current", "Catherby Bay",
				"Sail to the small island east of Catherby with the current duck.", new WorldPoint(2835, 3418, 0));
			case "CA_RELEASE": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Release the current duck", "Catherby Bay",
				"Release the duck at the start of the current.", new WorldPoint(2835, 3418, 0));
			case "CA_FOLLOW": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Follow the Catherby current", "Catherby Bay",
				"Follow the duck to where it stops south-west of Entrana. If you lose it, check the finish first.", new WorldPoint(2802, 3322, 0));
			case "CA_DUCK_COLLECT": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Collect the duck where the current ends", "South-west of Entrana",
				"Pick up the stopped duck to record the charted current.", new WorldPoint(2802, 3322, 0));
			case "CA_SAIL_RETURN": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Return to Catherby by boat", "Catherby dock",
				"Dock at Catherby and disembark.", new WorldPoint(2796, 3412, 0));
			case "CA_FINISH": return new Definition(QuestHelperQuest.CURRENT_AFFAIRS, "Report the charted current to Arhein", "Catherby docks",
				"Tell Arhein you charted the Catherby current.", new WorldPoint(2803, 3430, 0));
			case "CQ_SAIL": return new Definition(QuestHelperQuest.CRAB_QUEST, "Sail to Dognose Island", "Dognose Island",
				"Sail to Dognose Island and use its mooring to disembark.", new WorldPoint(3048, 2648, 0));
			case "CQ_BOTTLE": return new Definition(QuestHelperQuest.CRAB_QUEST, "Drink from the bottle", "Dognose Island beach",
				"Drink from the strange bottle to enter or resume the quest instance.", new WorldPoint(3055, 2639, 0));
			case "CQ_TALK": return new Definition(QuestHelperQuest.CRAB_QUEST, "Talk to the crab on the beach", "Dognose Island beach",
				"Continue the beach crab’s dialogue until it asks for seashells.", new WorldPoint(3055, 2639, 0));
			case "CQ_SHELL_BATCH": return new Definition(QuestHelperQuest.CRAB_QUEST, "Hand in a batch of shells", "Dognose Island beach",
				"Show the crab the shells you already hold to free inventory space.", new WorldPoint(3055, 2639, 0));
			case "CQ_SHELL_ONE": return new Definition(QuestHelperQuest.CRAB_QUEST, "Pick up a usable seashell", "Dognose Island",
				"Collect the marked seashell. Hand shells to the crab in batches when your inventory is full.", new WorldPoint(3059, 2648, 0));
			case "CQ_SHELL_TWO": return new Definition(QuestHelperQuest.CRAB_QUEST, "Pick up a usable seashell", "Dognose Island",
				"Collect the marked seashell. Hand shells to the crab in batches when your inventory is full.", new WorldPoint(3044, 2652, 0));
			case "CQ_SHELL_THREE": return new Definition(QuestHelperQuest.CRAB_QUEST, "Pick up a usable seashell", "Dognose Island",
				"Collect the marked seashell. Hand shells to the crab in batches when your inventory is full.", new WorldPoint(3051, 2634, 0));
			case "CQ_SHELL_FOUR": return new Definition(QuestHelperQuest.CRAB_QUEST, "Pick up a usable seashell", "Dognose Island",
				"Collect the marked seashell. Hand shells to the crab in batches when your inventory is full.", new WorldPoint(3036, 2643, 0));
			case "CQ_SHELL_FIVE": return new Definition(QuestHelperQuest.CRAB_QUEST, "Pick up a usable seashell", "Dognose Island",
				"Collect the marked seashell. Hand shells to the crab in batches when your inventory is full.", new WorldPoint(3050, 2655, 0));
			case "CQ_SHELL_SIX": return new Definition(QuestHelperQuest.CRAB_QUEST, "Pick up a usable seashell", "Dognose Island",
				"Collect the marked seashell. Hand shells to the crab in batches when your inventory is full.", new WorldPoint(3063, 2642, 0));
			case "CQ_SHELL_SEVEN": return new Definition(QuestHelperQuest.CRAB_QUEST, "Pick up a usable seashell", "Dognose Island",
				"Collect the marked seashell. Hand shells to the crab in batches when your inventory is full.", new WorldPoint(3040, 2636, 0));
			case "CQ_SHELLS_HAND": return new Definition(QuestHelperQuest.CRAB_QUEST, "Hand the shells to the crab", "Dognose Island beach",
				"Talk to the crab with the remaining usable shells.", new WorldPoint(3055, 2639, 0));
			case "CQ_NET": return new Definition(QuestHelperQuest.CRAB_QUEST, "Pick up the big fishing net", "Dognose Island beach",
				"Pick up the net on the north-east beach.", new WorldPoint(3061, 2646, 0));
			case "CQ_FLOTSAM": return new Definition(QuestHelperQuest.CRAB_QUEST, "Ask the crab to reset the flotsam", "Dognose Island beach",
				"Talk to the crab if the flotsam disappeared before you gathered all three parts.", new WorldPoint(3055, 2639, 0));
			case "CQ_BOWSTRING": return new Definition(QuestHelperQuest.CRAB_QUEST, "Fish up a sea-soaked bowstring", "Dognose Island shore",
				"Use the big fishing net on flotsam to retrieve the bowstring.", new WorldPoint(3055, 2639, 0));
			case "CQ_BARREL": return new Definition(QuestHelperQuest.CRAB_QUEST, "Fish up a battered barrel", "Dognose Island shore",
				"Use the big fishing net on flotsam to retrieve the barrel.", new WorldPoint(3055, 2639, 0));
			case "CQ_PLANK": return new Definition(QuestHelperQuest.CRAB_QUEST, "Fish up a weathered rosewood plank", "Dognose Island shore",
				"Use the big fishing net on flotsam to retrieve the plank.", new WorldPoint(3055, 2639, 0));
			case "CQ_INSTRUMENT": return new Definition(QuestHelperQuest.CRAB_QUEST, "Assemble the instrument", "Dognose Island",
				"Combine the bowstring, barrel and plank in your inventory.", null);
			case "CQ_SHOW": return new Definition(QuestHelperQuest.CRAB_QUEST, "Show the crab the instrument", "Dognose Island beach",
				"Bring the assembled instrument back to the beach crab.", new WorldPoint(3055, 2639, 0));
			case "CQ_PLAY": return new Definition(QuestHelperQuest.CRAB_QUEST, "Discuss the instrument with the crab", "Dognose Island beach",
				"Continue the conversation until the crab asks you to find ceremonial leaders.", new WorldPoint(3055, 2639, 0));
			case "CQ_SHY": return new Definition(QuestHelperQuest.CRAB_QUEST, "Find the shy crab", "Dognose Island",
				"Check the palm north of the bottle and speak to the shy crab.", new WorldPoint(3044, 2653, 0));
			case "CQ_PENGUIN": return new Definition(QuestHelperQuest.CRAB_QUEST, "Investigate the northern palm", "Dognose Island",
				"Investigate the northern palm and deal with the disguised penguin before talking to the crab.", new WorldPoint(3048, 2658, 0));
			case "CQ_BAND_ONE": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3042, 2637, 0));
			case "CQ_BAND_TWO": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3057, 2640, 0));
			case "CQ_BAND_THREE": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3040, 2649, 0));
			case "CQ_BAND_FOUR": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3054, 2656, 0));
			case "CQ_BAND_FIVE": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3037, 2647, 0));
			case "CQ_BAND_SIX": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3043, 2640, 0));
			case "CQ_BAND_SEVEN": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3049, 2657, 0));
			case "CQ_BAND_EIGHT": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3050, 2636, 0));
			case "CQ_BAND_NINE": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3037, 2644, 0));
			case "CQ_BAND_TEN": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3047, 2656, 0));
			case "CQ_BAND_ELEVEN": return new Definition(QuestHelperQuest.CRAB_QUEST, "Recruit a ceremonial leader", "Dognose Island",
				"Check the marked hiding place, then speak to the crab. Use the sit emote if the crab is too shy to appear.", new WorldPoint(3039, 2647, 0));
			case "CQ_FINISH": return new Definition(QuestHelperQuest.CRAB_QUEST, "Return to the crab on the beach", "Dognose Island beach",
				"Return to the beach, wait for the leaders if prompted and finish the ceremony.", new WorldPoint(3055, 2639, 0));
			default: throw unknown(name);
		}
	}

	private static Definition conchDefinitions(String name)
	{
		switch (name)
		{
			case "TT_REMOTE": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Sail to the injured Tortugan’s island", "Remote Island",
				"Board your boat at an accessible dock, sail to the island north-west of The Great Conch and disembark.", new WorldPoint(2962, 2605, 0));
			case "TT_START": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Speak to the injured Tortugan", "Remote Island",
				"Offer to help the injured Tortugan.", new WorldPoint(2962, 2605, 0));
			case "TT_PALM": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Find a palm leaf", "Remote Island",
				"Shake a nearby palm and pick up the leaf.", new WorldPoint(2964, 2604, 0));
			case "TT_SEAWEED": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Gather seaweed", "Remote Island",
				"Pick up seaweed on the shore.", new WorldPoint(2962, 2605, 0));
			case "TT_BANDAGE": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Make makeshift bandages", "Remote Island",
				"Use seaweed on the palm leaf.", null);
			case "TT_HEAL": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Give the Tortugan the bandages", "Remote Island",
				"Talk to the injured Tortugan with the makeshift bandages.", new WorldPoint(2962, 2605, 0));
			case "TT_FLOOPA": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Speak to Floopa", "Remote Island",
				"Talk to Floopa after treating her injuries.", new WorldPoint(2962, 2605, 0));
			case "TT_CONCH_SAIL": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Dock at The Great Conch", "The Summer Shore dock",
				"Take your boat to the southern dock of The Great Conch and disembark. Bring Floopa when leaving Remote Island.", new WorldPoint(3174, 2367, 0));
			case "TT_KOREL": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Speak to Elder Korel", "The Summer Shore dock",
				"Meet Elder Korel by the dock.", new WorldPoint(3185, 2371, 0));
			case "TT_RALEY": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Speak to Elder Raley", "The Summer Shore",
				"Visit Elder Raley in the south-east house and ask how you can help.", new WorldPoint(3186, 2405, 0));
			case "TT_SHELLS": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Gather sea shells for the next repairs", "The Summer Shore beach",
				"Collect the remaining shells for the repairs you can carry materials for.", new WorldPoint(3184, 2384, 0));
			case "TT_SCUTES": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Gather Tortugan scutes", "The Summer Shore",
				"Collect scutes around the village for the planned repairs.", new WorldPoint(3169, 2408, 0));
			case "TT_LOGS": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Gather jatoba logs", "The Great Conch forest",
				"Chop jatoba west of town. A bronze axe is available north of the calquat patch.", new WorldPoint(3111, 2412, 0));
			case "TT_KRILL_STALL": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Repair Elder Krill’s stall", "The Summer Shore",
				"Repair the fish stall with two jatoba logs, a shell and a scute.", new WorldPoint(3164, 2415, 0));
			case "TT_KRILL_WALL": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Repair Elder Krill’s wall", "The Summer Shore",
				"Repair the wall with two jatoba logs and two scutes.", new WorldPoint(3166, 2419, 0));
			case "TT_STROM_WALL": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Repair Elder Strom’s wall", "The Summer Shore",
				"Repair the wall with two jatoba logs and two scutes.", new WorldPoint(3153, 2410, 0));
			case "TT_STROM_CRATES": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Repair Elder Strom’s crate", "The Summer Shore",
				"Repair the crate with one jatoba log and two shells.", new WorldPoint(3156, 2403, 0));
			case "TT_COCO_STALL": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Repair Elder Coco’s stall", "The Summer Shore",
				"Repair the stall with two jatoba logs, a shell and a scute.", new WorldPoint(3170, 2406, 0));
			case "TT_COCO_CRATES": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Repair Elder Coco’s crate", "The Summer Shore",
				"Repair the crate with one jatoba log and two shells.", new WorldPoint(3168, 2402, 0));
			case "TT_REPAIR_REPORT": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Report the town repairs", "The Summer Shore",
				"Tell Elder Raley once all six repairs are complete.", new WorldPoint(3186, 2405, 0));
			case "TT_MONUMENT": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Inspect the hunting monument", "The Summer Shore",
				"Inspect the monument to reveal the gryphon’s trail.", new WorldPoint(3167, 2411, 0));
			case "TT_PLANT_WEST": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Inspect the red plant", "The Great Conch",
				"Follow the tracks west and inspect the red plant.", new WorldPoint(3128, 2423, 0));
			case "TT_ROCKSLIDE": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Inspect the rockslide", "The Great Conch",
				"Follow the tracks north and inspect the rockslide.", new WorldPoint(3127, 2448, 0));
			case "TT_PLANT_NORTH": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Inspect the plant on the hill", "The Great Conch",
				"Follow the tracks north and inspect the plant east of the path.", new WorldPoint(3138, 2469, 0));
			case "TT_PLANT_EAST": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Inspect the last plant", "The Great Conch",
				"Follow the tracks east and inspect the last plant.", new WorldPoint(3151, 2474, 0));
			case "TT_CLEAR": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Clear the gryphon cave entrance", "The Great Conch",
				"Bring a usable axe and clear the cave entrance.", new WorldPoint(3177, 2477, 0));
			case "TT_LAIR": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Enter the gryphon cave", "The Great Conch",
				"Enter the cave with your combat supplies.", new WorldPoint(3177, 2477, 0));
			case "TT_GRYPHON": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Defeat the gryphon", "Gryphon cave",
				"Defeat the gryphon and use the guide’s combat cues.", new WorldPoint(3167, 8874, 0));
			case "TT_GRYPHON_REPORT": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Report the first gryphon kill", "The Summer Shore",
				"Leave the cave and report to Elder Raley.", new WorldPoint(3186, 2405, 0));
			case "TT_SHIELD": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Collect a Tortugan shield", "The Summer Shore",
				"Ask Elder Blunn for the Tortugan shield. It goes in the cape slot.", new WorldPoint(3172, 2417, 0));
			case "TT_PEARL_SAIL": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Sail to The Little Pearl", "The Little Pearl mooring",
				"Equip the shield and take your boat to The Little Pearl, south-east of the Conch.", new WorldPoint(3354, 2216, 0));
			case "TT_SHELLBANE": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Defeat the Shellbane gryphon", "The Little Pearl",
				"Wear the Tortugan shield for the fight and move away from the attacks marked by the guide.", new WorldPoint(3352, 2211, 0));
			case "TT_PEARL_REPORT": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Speak to Korel after the fight", "The Little Pearl",
				"Talk to Elder Korel after defeating Shellbane.", new WorldPoint(3352, 2211, 0));
			case "TT_RETURN": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Sail back to The Great Conch", "The Summer Shore dock",
				"Board your boat and sail back to the southern dock of The Great Conch.", new WorldPoint(3174, 2367, 0));
			case "TT_FINISH": return new Definition(QuestHelperQuest.TROUBLED_TORTUGANS, "Report back to Elder Raley", "The Summer Shore",
				"Speak to Elder Raley to complete the quest.", new WorldPoint(3186, 2405, 0));
			case "RR_CONCH": return new Definition(QuestHelperQuest.THE_RED_REEF, "Reach The Great Conch", "The Summer Shore dock",
				"Sail to the southern dock of The Great Conch, or use fairy ring CJQ if already unlocked and available.", new WorldPoint(3174, 2367, 0));
			case "RR_START": return new Definition(QuestHelperQuest.THE_RED_REEF, "Speak to Elder Raley", "The Summer Shore",
				"Ask Elder Raley about Floopa.", new WorldPoint(3186, 2405, 0));
			case "RR_FINN": return new Definition(QuestHelperQuest.THE_RED_REEF, "Ask Finn where Floopa went", "The Summer Shore",
				"Speak to Finn to the south-east of Elder Raley’s house.", new WorldPoint(3197, 2401, 0));
			case "RR_KATT": return new Definition(QuestHelperQuest.THE_RED_REEF, "Speak to Elder Katt", "Sacred Grove",
				"Speak to the grove guardian.", new WorldPoint(3196, 2466, 0));
			case "RR_FLOOPA": return new Definition(QuestHelperQuest.THE_RED_REEF, "Speak to Floopa in the grove", "Sacred Grove",
				"Find Floopa and offer to investigate the traders.", new WorldPoint(3194, 2490, 0));
			case "RR_ROCK": return new Definition(QuestHelperQuest.THE_RED_REEF, "Sail to Red Rock", "Red Rock dock",
				"Sail north-west from the Conch to Red Rock and disembark.", new WorldPoint(2809, 2509, 0));
			case "RR_RECEPTION": return new Definition(QuestHelperQuest.THE_RED_REEF, "Speak to the Red Rock receptionist", "Red Rock",
				"Ask the receptionist about the Red Reef Trading Company.", new WorldPoint(2792, 2522, 0));
			case "RR_CASE_ONE": return new Definition(QuestHelperQuest.THE_RED_REEF, "Inspect the eastern display", "Red Rock",
				"Read the display nearest the eastern wall.", new WorldPoint(2796, 2522, 0));
			case "RR_CASE_TWO": return new Definition(QuestHelperQuest.THE_RED_REEF, "Inspect the northern display", "Red Rock",
				"Read the display on the north side of the room.", new WorldPoint(2794, 2524, 0));
			case "RR_CASE_THREE": return new Definition(QuestHelperQuest.THE_RED_REEF, "Inspect the western display", "Red Rock",
				"Read the display on the west side of the room.", new WorldPoint(2789, 2523, 0));
			case "RR_CASE_FOUR": return new Definition(QuestHelperQuest.THE_RED_REEF, "Inspect the southern display", "Red Rock",
				"Read the southern display to finish the exhibit.", new WorldPoint(2789, 2519, 0));
			case "RR_PAXTON": return new Definition(QuestHelperQuest.THE_RED_REEF, "Speak to Theodore Paxton", "Red Rock",
				"Ask Paxton about the pirates after completing the exhibit.", new WorldPoint(2795, 2517, 0));
			case "RR_SHIPS": return new Definition(QuestHelperQuest.THE_RED_REEF, "Deal with Bethel’s fleet", "Waters north of Last Light",
				"Engage the fleet with cannons and ammunition or defeat the crews with Ranged or Magic.", new WorldPoint(2834, 2357, 0));
			case "RR_LIGHT": return new Definition(QuestHelperQuest.THE_RED_REEF, "Disembark at Last Light", "Last Light mooring",
				"After defeating the fleet, dock at Last Light and disembark.", new WorldPoint(2849, 2327, 0));
			case "RR_PIRATES": return new Definition(QuestHelperQuest.THE_RED_REEF, "Defeat the pirates ashore", "Last Light",
				"Defeat the six pirates on Last Light.", new WorldPoint(2855, 2325, 0));
			case "RR_BETHEL": return new Definition(QuestHelperQuest.THE_RED_REEF, "Defeat Black Eye Bethel", "Last Light tower",
				"Climb the tower and defeat Bethel. Avoid her charge and restore protection prayers when disabled.", new WorldPoint(2862, 2323, 2));
			case "RR_BACK_ROCK": return new Definition(QuestHelperQuest.THE_RED_REEF, "Return by boat to Red Rock", "Red Rock dock",
				"Go back down the tower, board your boat at Last Light and return to Red Rock.", new WorldPoint(2809, 2509, 0));
			case "RR_BACK_PAXTON": return new Definition(QuestHelperQuest.THE_RED_REEF, "Tell Paxton the outcome", "Red Rock",
				"Speak to Paxton about defeating Bethel.", new WorldPoint(2795, 2517, 0));
			case "RR_ZENITH": return new Definition(QuestHelperQuest.THE_RED_REEF, "Sail to the Zenith", "Waters east of Red Rock",
				"Sail to the Zenith in the Red Reef and board it.", new WorldPoint(2874, 2506, 0));
			case "RR_GEAR": return new Definition(QuestHelperQuest.THE_RED_REEF, "Collect diving equipment", "The Zenith",
				"Borrow a helmet and breathing apparatus from Spencer if you lack the Medallion of the Deep or diving gear.", new WorldPoint(2878, 2505, 0));
			case "RR_DIVE": return new Definition(QuestHelperQuest.THE_RED_REEF, "Dive from the Zenith", "The Zenith",
				"Equip the Medallion of the Deep or both pieces of diving gear, dismiss any follower and ask Spencer to dive.", new WorldPoint(2878, 2505, 0));
			case "RR_SPENCER": return new Definition(QuestHelperQuest.THE_RED_REEF, "Speak to Spencer underwater", "Red Reef seabed",
				"Listen to Spencer’s instructions for the coral dredgers.", new WorldPoint(2836, 8922, 1));
			case "RR_FIRST_DREDGER": return new Definition(QuestHelperQuest.THE_RED_REEF, "Start the northern dredger repair", "Red Reef seabed",
				"Interact with the northern dredger and prepare to fight the giant lobster.", new WorldPoint(2844, 8942, 1));
			case "RR_LOBSTER": return new Definition(QuestHelperQuest.THE_RED_REEF, "Defeat the giant lobster", "Red Reef seabed",
				"Fight the giant lobster and move away from the blue particles.", new WorldPoint(2844, 8942, 1));
			case "RR_NORTH_DREDGER": return new Definition(QuestHelperQuest.THE_RED_REEF, "Finish the northern dredger repair", "Red Reef seabed",
				"Repair the northern dredger after defeating the lobster.", new WorldPoint(2844, 8942, 1));
			case "RR_EAST_DREDGER": return new Definition(QuestHelperQuest.THE_RED_REEF, "Meet Spencer at the eastern dredger", "Red Reef seabed",
				"Speak to Spencer at the eastern dredger and complete the repair sequence.", new WorldPoint(2857, 8915, 1));
			case "RR_ZENITH_REPORT": return new Definition(QuestHelperQuest.THE_RED_REEF, "Report the dredger repairs on deck", "The Zenith",
				"Return to the Zenith and speak to Spencer about his plans.", new WorldPoint(2878, 2505, 0));
			case "RR_DISEMBARK": return new Definition(QuestHelperQuest.THE_RED_REEF, "Return to your boat from the Zenith", "The Zenith",
				"Ask Spencer to let you disembark back onto your boat.", new WorldPoint(2878, 2505, 0));
			case "RR_RETURN": return new Definition(QuestHelperQuest.THE_RED_REEF, "Return to The Great Conch", "The Summer Shore dock",
				"Sail back to The Great Conch and disembark.", new WorldPoint(3174, 2367, 0));
			case "RR_FINISH": return new Definition(QuestHelperQuest.THE_RED_REEF, "Tell Floopa what happened", "The Summer Shore",
				"Find Floopa in Elder Raley’s house to finish the quest.", new WorldPoint(3185, 2405, 0));
			default: throw unknown(name);
		}
	}

	private static Definition witchavenDefinitions(String name)
	{
		switch (name)
		{
			case "SEA_START": return new Definition(QuestHelperQuest.SEA_SLUG, "Speak to Caroline", "Witchaven landing",
				"Offer to find Caroline’s family.", new WorldPoint(2717, 3303, 0));
			case "SEA_HOLGART": return new Definition(QuestHelperQuest.SEA_SLUG, "Ask about the damaged boat", "Witchaven landing",
				"Ask Holgart about getting to the Fishing Platform.", new WorldPoint(2717, 3303, 0));
			case "SEA_PASTE": return new Definition(QuestHelperQuest.SEA_SLUG, "Repair Holgart’s boat", "Witchaven landing",
				"Give Holgart one swamp paste.", new WorldPoint(2717, 3303, 0));
			case "SEA_SAIL": return new Definition(QuestHelperQuest.SEA_SLUG, "Sail to the Fishing Platform", "Witchaven landing",
				"Ask Holgart to take you to the Fishing Platform.", new WorldPoint(2717, 3303, 0));
			case "SEA_LADDER": return new Definition(QuestHelperQuest.SEA_SLUG, "Climb to the upper platform", "Fishing Platform",
				"Climb the ladder at the north-east corner.", new WorldPoint(2784, 3286, 0));
			case "SEA_KENNITH": return new Definition(QuestHelperQuest.SEA_SLUG, "Find Kennith", "Upper Fishing Platform",
				"Speak to Kennith in the western cabin.", new WorldPoint(2765, 3289, 1));
			case "SEA_KENT_SAIL": return new Definition(QuestHelperQuest.SEA_SLUG, "Find passage to Kent’s island", "Fishing Platform",
				"Climb down and ask Holgart to take you to the island.", new WorldPoint(2781, 3274, 0));
			case "SEA_KENT": return new Definition(QuestHelperQuest.SEA_SLUG, "Speak to Kent", "Island off Witchaven",
				"Find Kent on the island and ask about Kennith.", new WorldPoint(2794, 3322, 0));
			case "SEA_KENT_RETURN": return new Definition(QuestHelperQuest.SEA_SLUG, "Return to the Fishing Platform", "Island off Witchaven",
				"Ask Holgart to row you back to the platform.", new WorldPoint(2801, 3320, 0));
			case "SEA_BAILEY": return new Definition(QuestHelperQuest.SEA_SLUG, "Get an unlit torch from Bailey", "Fishing Platform",
				"Ask Bailey in the south-west hut for an unlit torch.", new WorldPoint(2764, 3275, 0));
			case "SEA_GLASS": return new Definition(QuestHelperQuest.SEA_SLUG, "Pick up broken glass", "Fishing Platform",
				"Pick up the broken glass beside Bailey.", new WorldPoint(2764, 3275, 0));
			case "SEA_STICKS": return new Definition(QuestHelperQuest.SEA_SLUG, "Gather damp sticks", "Fishing Platform",
				"Pick up damp sticks near the north-east ladder.", new WorldPoint(2784, 3289, 0));
			case "SEA_DRY": return new Definition(QuestHelperQuest.SEA_SLUG, "Dry the sticks", "Fishing Platform",
				"Use the broken glass on the damp sticks.", null);
			case "SEA_LIGHT": return new Definition(QuestHelperQuest.SEA_SLUG, "Light Bailey’s torch", "Fishing Platform",
				"Rub the dry sticks together with Bailey’s unlit torch in your inventory. You need current Firemaking 30.", null);
			case "SEA_RESCUE_LADDER": return new Definition(QuestHelperQuest.SEA_SLUG, "Bring the lit torch upstairs", "Fishing Platform",
				"Climb the ladder with the lit torch.", new WorldPoint(2784, 3286, 0));
			case "SEA_RESCUE": return new Definition(QuestHelperQuest.SEA_SLUG, "Speak to Kennith with the torch", "Upper Fishing Platform",
				"Return to Kennith with the lit torch.", new WorldPoint(2765, 3289, 1));
			case "SEA_WALL": return new Definition(QuestHelperQuest.SEA_SLUG, "Open an escape route for Kennith", "Upper Fishing Platform",
				"Kick the damaged wall beside Kennith’s hiding place.", new WorldPoint(2768, 3289, 1));
			case "SEA_TELL": return new Definition(QuestHelperQuest.SEA_SLUG, "Tell Kennith about the opening", "Upper Fishing Platform",
				"Speak to Kennith again after opening the wall.", new WorldPoint(2765, 3289, 1));
			case "SEA_CRANE": return new Definition(QuestHelperQuest.SEA_SLUG, "Turn the crane", "Upper Fishing Platform",
				"Rotate the crane to let Kennith escape.", new WorldPoint(2772, 3289, 1));
			case "SEA_RETURN": return new Definition(QuestHelperQuest.SEA_SLUG, "Return to Witchaven", "Fishing Platform",
				"Climb down and ask Holgart to row you back to Witchaven.", new WorldPoint(2781, 3274, 0));
			case "SEA_FINISH": return new Definition(QuestHelperQuest.SEA_SLUG, "Report back to Caroline", "Witchaven landing",
				"Speak to Caroline to finish the quest.", new WorldPoint(2717, 3303, 0));
			case "SM_START": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Accept Sir Tiffy’s investigation", "Falador Park",
				"Ask Sir Tiffy for work and bring or recover a Commorb so he can upgrade it.", new WorldPoint(2996, 3373, 0));
			case "SM_NIALL": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Meet Col. O’Niall", "Witchaven pier",
				"Ask Col. O’Niall about the people worth questioning.", new WorldPoint(2740, 3310, 0));
			case "SM_MALEDICT": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Question Brother Maledict", "Witchaven church",
				"Ask Brother Maledict about events in Witchaven.", new WorldPoint(2724, 3283, 0));
			case "SM_HOBB": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Question Mayor Hobb", "Witchaven mayor’s house",
				"Speak with Mayor Hobb and follow Savant’s scan prompt.", new WorldPoint(2709, 3291, 0));
			case "SM_HOLGART": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Question Holgart", "Witchaven landing",
				"Talk to Holgart about unusual activity in the village.", new WorldPoint(2721, 3304, 0));
			case "SM_REPORT": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Report the interviews to O’Niall", "Witchaven pier",
				"Return to Col. O’Niall after interviewing all three villagers.", new WorldPoint(2740, 3310, 0));
			case "SM_RUINS": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Enter the ruins", "West Witchaven",
				"Climb down the ruin entrance west of Witchaven.", new WorldPoint(2696, 3283, 0));
			case "SM_WALL": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Push the false wall", "Witchaven dungeon",
				"Push the wall just east of the entrance and go through.", new WorldPoint(2701, 9688, 0));
			case "SM_SCAN": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Scan the imposing door", "Slug shrine",
				"Try the imposing door, scan with the Commorb v2 and leave space for the transcription.", new WorldPoint(2351, 5093, 0));
			case "SM_SLUG": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Collect a dead sea slug", "Slug shrine",
				"If you are on the Fishing Platform, return to Witchaven with Jeb. Enter the ruins and pick up a dead sea slug near the imposing door.", new WorldPoint(2351, 5093, 0));
			case "SM_JORRAL": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Ask Jorral for a translation", "Outpost north of West Ardougne",
				"Bring the transcription and use the translation dialogue.", new WorldPoint(2436, 3347, 0));
			case "SM_TRANSLATION": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Report Jorral’s translation", "Witchaven pier",
				"Return to Col. O’Niall with Jorral’s findings.", new WorldPoint(2740, 3310, 0));
			case "SM_BOOK": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Ask for Maledict’s book", "Witchaven church",
				"Follow the conversation with Brother Maledict until he sends you to recover the missing pages.", new WorldPoint(2724, 3283, 0));
			case "SM_PAGE_ONE": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Retrieve the page from the mayor’s desk", "Witchaven mayor’s house",
				"Search the study desk until you obtain the first page.", new WorldPoint(2709, 3294, 0));
			case "SM_PAGE_TWO": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Retrieve Lovecraft’s page", "Witchaven fishing shop",
				"Speak to Ezekial Lovecraft for the second page.", new WorldPoint(2734, 3291, 0));
			case "SM_FRAGMENTS": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Retrieve O’Niall’s page fragments", "Witchaven pier",
				"Talk to Col. O’Niall with enough free space for the torn pieces.", new WorldPoint(2740, 3310, 0));
			case "SM_PASTE": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Ask Savant about repairing the page", "Witchaven pier",
				"With the Commorb v2, try applying swamp paste to a page fragment. Savant will suggest a different glue.", null);
			case "SM_SAIL": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Sail with Jeb", "Witchaven landing",
				"Ask Jeb to take you to the Fishing Platform.", new WorldPoint(2721, 3304, 0));
			case "SM_GLUE": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Ask Bailey for sea-slug glue", "Fishing Platform",
				"Bring the dead sea slug to Bailey so he can make glue.", new WorldPoint(2764, 3275, 0));
			case "SM_REPAIR": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Reassemble the torn page", "At your current location",
				"Use Bailey’s glue on a fragment and use the guide’s puzzle steps to reassemble the page.", null);
			case "SM_SHAPE": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Shape the outstanding blank runes", "At your current location",
				"Use the Shape options on the pages with a chisel and essence. Make spares for runes that can break at the altar.", null);
			case "SM_RETURN": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Leave the Fishing Platform", "Fishing Platform",
				"Ask Jeb to row you back to Witchaven, or use an available teleport.", new WorldPoint(2781, 3274, 0));
			case "SM_AIR": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Charge an air quest rune", "Air Altar",
				"Use a blank air rune on the Air Altar until a charge succeeds.", new WorldPoint(2985, 3292, 0));
			case "SM_MIND": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Charge a mind quest rune", "Mind Altar",
				"Use a blank mind rune on the Mind Altar until a charge succeeds.", new WorldPoint(2982, 3514, 0));
			case "SM_WATER": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Charge a water quest rune", "Water Altar",
				"Use a blank water rune on the Water Altar until a charge succeeds.", new WorldPoint(3185, 3165, 0));
			case "SM_FIRE": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Charge a fire quest rune", "Fire Altar",
				"Use a blank fire rune on the Fire Altar until a charge succeeds.", new WorldPoint(3313, 3255, 0));
			case "SM_EARTH": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Charge an earth quest rune", "Earth Altar",
				"Use a blank earth rune on the Earth Altar until a charge succeeds.", new WorldPoint(3306, 3474, 0));
			case "SM_SEAL": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Apply the charged runes to the door", "Slug shrine",
				"Return through the ruins and apply each outstanding quest rune to the imposing door.", new WorldPoint(2351, 5093, 0));
			case "SM_BOSS": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Defeat the Slug Prince", "Slug shrine",
				"Enter the shrine and defeat the level-62 Slug Prince using melee.", new WorldPoint(2351, 5093, 0));
			case "SM_FINISH": return new Definition(QuestHelperQuest.THE_SLUG_MENACE, "Report to Sir Tiffy", "Falador Park",
				"Return to Sir Tiffy and report the outcome of the Slug Menace investigation.", new WorldPoint(2996, 3373, 0));
			default: throw unknown(name);
		}
	}

	private static Definition ardougneDefinitions(String name)
	{
		switch (name)
		{
			case "CW_START": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Speak to Brother Kojo", "Clock Tower",
				"Offer to repair the clock.", new WorldPoint(2570, 3245, 0));
			case "CW_JOURNAL": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Read the Clock Tower journal", "Quest journal",
				"Open the Clock Tower quest journal to identify which coloured cogs are already fitted.", null);
			case "CW_WATER": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Get water for the black cog", "Cedric’s well",
				"Pick up the bucket beside Cedric and fill it at the well. Keep the water for the black cog.", new WorldPoint(2612, 3254, 0));
			case "CW_RED": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Collect the red cog", "Clock Tower cellar",
				"Descend under the Clock Tower. Pass through the south-east door and run past the ogres to collect the red cog.", new WorldPoint(2583, 9613, 0));
			case "CW_RED_FIT": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Fit the red cog", "Clock Tower ground floor",
				"Return by the cellar ladder and use the red cog on the red spindle on the ground floor.", new WorldPoint(2568, 3243, 0));
			case "CW_BLACK": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Cool and collect the black cog", "Clock Tower cellar",
				"Enter the north-east chamber. Use water from a bucket or jug to cool the cog, or equip ice gloves or smiths gloves (i) and take it.", new WorldPoint(2613, 9639, 0));
			case "CW_BLACK_FIT": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Fit the black cog", "Clock Tower cellar",
				"Use the black cog on the matching spindle beside the Clock Tower cellar ladder.", new WorldPoint(2570, 9642, 0));
			case "CW_WHITE": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Poison the rats and collect the white cog", "Clock Tower cellar",
				"Take rat poison from the north-west chamber. Open the approach to the trough with the lever, poison the trough and wait for the rats to die. Pass the loose gate and take the cog.", new WorldPoint(2577, 9655, 0));
			case "CW_WHITE_FIT": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Fit the white cog", "Clock Tower second floor",
				"Take the ladder by the white cog, return to the tower and climb to the second floor. Use the white cog on its spindle.", new WorldPoint(2567, 3241, 2));
			case "CW_BLUE_LADDER": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Enter the blue-cog tunnel", "South of Ardougne Zoo",
				"Climb down the ladder east of Cedric, behind the camel enclosure.", new WorldPoint(2621, 3261, 0));
			case "CW_BLUE": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Collect the blue cog", "Blue-cog tunnel",
				"Follow the tunnel, push the wall at its end and take the blue cog from the cell.", new WorldPoint(2574, 9633, 0));
			case "CW_BLUE_FIT": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Fit the blue cog", "Clock Tower first floor",
				"Use the ladder in the blue-cog cell to reach the surface. Return to the Clock Tower and use the cog on the first-floor spindle.", new WorldPoint(2569, 3240, 1));
			case "CW_FINISH": return new Definition(QuestHelperQuest.CLOCK_TOWER, "Report the repaired clock", "Clock Tower",
				"Return to Brother Kojo on the ground floor once all four cogs have been fitted.", new WorldPoint(2570, 3245, 0));
			case "MONK_START": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Speak to Brother Omad", "Ardougne Monastery",
				"Ask Brother Omad why he cannot sleep and offer to find the child’s blanket.", new WorldPoint(2607, 3211, 0));
			case "MONK_DEN": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Enter the thieves’ den", "Ring of stones",
				"Walk into the ring of stones west of the monastery and climb down the ladder that appears.", new WorldPoint(2561, 3222, 0));
			case "MONK_BLANKET": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Retrieve the child’s blanket", "Thieves’ den",
				"Take the blanket from the room to the south. The thieves can be run past.", new WorldPoint(2570, 9604, 0));
			case "MONK_DEN_EXIT": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Leave the thieves’ den", "Thieves’ den ladder",
				"Return to the entrance ladder and climb out with the blanket.", new WorldPoint(2561, 9622, 0));
			case "MONK_BLANKET_HAND": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Return the child’s blanket", "Ardougne Monastery",
				"Give the blanket to Brother Omad.", new WorldPoint(2607, 3211, 0));
			case "MONK_STORY": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Ask about the party", "Ardougne Monastery",
				"Speak to Brother Omad again and ask where to find Brother Cedric.", new WorldPoint(2607, 3211, 0));
			case "MONK_CEDRIC": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Find Brother Cedric", "Cedric’s cart",
				"Speak to Brother Cedric by his broken cart north of the monastery.", new WorldPoint(2614, 3258, 0));
			case "MONK_WATER": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Give Cedric water", "Cedric’s cart",
				"Talk to Brother Cedric with a jug of water so he can sober up.", new WorldPoint(2614, 3258, 0));
			case "MONK_CART": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Ask about the cart", "Cedric’s cart",
				"Speak again and agree to help repair the cart.", new WorldPoint(2614, 3258, 0));
			case "MONK_WOOD": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Give Cedric wood for the repair", "Cedric’s cart",
				"Give Cedric regular logs or a plank for his cart.", new WorldPoint(2614, 3258, 0));
			case "MONK_FINISH": return new Definition(QuestHelperQuest.MONKS_FRIEND, "Return to Brother Omad", "Ardougne Monastery",
				"Tell Brother Omad that Cedric is on the way and watch the party.", new WorldPoint(2607, 3211, 0));
			case "TOT_START": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Speak to Kangai Mau", "Brimhaven",
				"Offer to retrieve the tribal totem for Kangai Mau at the Shrimp and Parrot.", new WorldPoint(2794, 3182, 0));
			case "TOT_LABEL": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Recover the address label", "Ardougne depot",
				"Investigate the north-eastern crate at the depot to obtain Lord Handelmort’s address label.", new WorldPoint(2650, 3273, 0));
			case "TOT_CRATE": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Label the teleport crate", "Ardougne depot",
				"Use the address label on the teleport crate.", new WorldPoint(2650, 3271, 0));
			case "TOT_DISPATCH": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Ask the depot to send the crate", "Ardougne depot",
				"Speak to a depot employee and ask when the labelled crate will be delivered.", new WorldPoint(2647, 3272, 0));
			case "TOT_TELEPORT": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Ask Cromperty to send you to the mansion", "North-east Ardougne",
				"Talk to Cromperty about his invention and ask to try it. Use the conversation options for the crate experiment.", new WorldPoint(2683, 3326, 0));
			case "TOT_DOOR": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Open the combination door", "Handelmort mansion",
				"Use the combination lock on the west door, then pass through it to the stairway.", new WorldPoint(2634, 3323, 0));
			case "TOT_STAIRS": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Investigate and climb the trapped stairs", "Handelmort mansion",
				"Right-click Investigate to identify the trap, then climb the stairs. The investigation needs current Thieving 21.", new WorldPoint(2632, 3323, 0));
			case "TOT_CHEST": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Recover the tribal totem", "Handelmort mansion upper floor",
				"Open and search the chest upstairs for the totem.", new WorldPoint(2638, 3324, 1));
			case "TOT_EXIT": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Leave Handelmort mansion", "Handelmort mansion",
				"Go downstairs and leave the mansion with the totem, or use an available teleport.", new WorldPoint(2639, 3324, 0));
			case "TOT_SEWER_EXIT": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Climb out of the Ardougne sewers", "Ardougne sewers",
				"Use a ladder to leave the sewers and return to Cromperty for another trip to the mansion.", null);
			case "TOT_FINISH": return new Definition(QuestHelperQuest.TRIBAL_TOTEM, "Return the totem to Kangai Mau", "Brimhaven",
				"Speak to Kangai Mau with the recovered totem.", new WorldPoint(2794, 3182, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsA(String name)
	{
		switch (name)
		{
			case "ARM_MACHETE": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Get a machete", "Jiminua’s Jungle Store",
				"Buy a machete for 60 coins or bring an owned machete.", new WorldPoint(2777, 3123, 0));
			case "ARM_FAVOUR": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Earn Tai Bwo Wannai favour", "Tai Bwo Wannai hardwood grove",
				"Speak to Murcaily, cut jungle and repair the fence until favour reaches 60%. Check the diary task before spending the favour.", new WorldPoint(2815, 3083, 0));
			case "ARM_BOOTS": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Get climbing boots", "Tenzing’s hut",
				"Buy climbing boots from Tenzing for 12 coins if you do not have a usable pair.", new WorldPoint(2820, 3555, 0));
			case "ARM_START": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Speak to Burntmeat", "Troll Stronghold kitchen",
				"Speak to Burntmeat and watch the introductory scene.", new WorldPoint(2845, 10057, 1));
			case "ARM_MYARM": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Speak to My Arm in the kitchen", "Troll Stronghold kitchen",
				"Ask My Arm what he needs from the Death Plateau cooking pot.", new WorldPoint(2855, 10053, 1));
			case "ARM_LUMP": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Collect the goutweedy lump", "Death Plateau cooking pot",
				"Use an empty bucket on the cooking pot. A bucket is available nearby.", new WorldPoint(2864, 3591, 0));
			case "ARM_LUMP_HAND": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Hand the lump to My Arm", "Troll Stronghold kitchen",
				"Return to My Arm with the goutweedy lump.", new WorldPoint(2855, 10053, 1));
			case "ARM_ROOF": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Meet My Arm on the roof", "Troll Stronghold roof",
				"Climb to the roof and ask for the farming manual.", new WorldPoint(2835, 3694, 0));
			case "ARM_MANUAL_REPLACE": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Get another farming manual", "Troll Stronghold roof",
				"Ask My Arm for a replacement if you no longer have the manual.", new WorldPoint(2835, 3694, 0));
			case "ARM_MANUAL": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Read the farming manual", "At your current location",
				"Read the manual My Arm provided.", new WorldPoint(2835, 3694, 0));
			case "ARM_BOOK_REPORT": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Discuss the farming manual", "Troll Stronghold roof",
				"Talk to My Arm after reading the manual.", new WorldPoint(2835, 3694, 0));
			case "ARM_SAUCE": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Get hot sauce for the camels", "Pollnivneach kebab shop",
				"Ask Ali the Kebab Seller for red-hot sauce.", new WorldPoint(3352, 2975, 0));
			case "ARM_DUNG_DESERT": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Gather buckets of Ugthanki dung", "Pollnivneach camel pen",
				"Use red-hot sauce on the trough and fill empty buckets at the brown dung pile.", new WorldPoint(3343, 2960, 0));
			case "ARM_DUNG_CAMEL": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Gather buckets of Ugthanki dung", "Al the Camel by Al Kharid bank",
				"Equip the Camulet, speak to Al the Camel and use empty buckets on the dung.", new WorldPoint(3272, 3168, 0));
			case "ARM_DUNG_PATCH": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Add the remaining Ugthanki dung", "Troll Stronghold roof",
				"Apply the remaining buckets of dung to My Arm’s patch.", new WorldPoint(2833, 3694, 0));
			case "ARM_COMPOST_PATCH": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Add the remaining supercompost", "Troll Stronghold roof",
				"Apply ordinary buckets of supercompost until the patch has received seven.", new WorldPoint(2833, 3694, 0));
			case "ARM_TRIP": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Plan the Karamja trip with My Arm", "Troll Stronghold roof",
				"Speak to My Arm after treating the patch.", new WorldPoint(2835, 3694, 0));
			case "ARM_BARNABY": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Sail with Captain Barnaby", "East Ardougne dock",
				"Speak to Captain Barnaby and follow the quest sailing dialogue.", new WorldPoint(2683, 3275, 0));
			case "ARM_BRIMHAVEN": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Meet My Arm at Brimhaven", "Brimhaven dock",
				"Speak to My Arm after arriving.", new WorldPoint(2772, 3223, 0));
			case "ARM_TAI": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Meet My Arm in Tai Bwo Wannai", "East of Jiminua’s Jungle Store",
				"Speak to My Arm about the hardy gout tubers.", new WorldPoint(2781, 3123, 0));
			case "ARM_TUBERS": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Get hardy gout tubers from Murcaily", "Tai Bwo Wannai hardwood grove",
				"Talk to Murcaily and continue the scene. The tuber exchange costs 60% favour.", new WorldPoint(2815, 3083, 0));
			case "ARM_TUBERS_REPLACE": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Replace the hardy gout tubers", "Tai Bwo Wannai hardwood grove",
				"Ask Murcaily for another set of hardy gout tubers if yours are missing.", new WorldPoint(2815, 3083, 0));
			case "ARM_RETURN": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Finish the Karamja visit with My Arm", "Tai Bwo Wannai",
				"Talk to My Arm and follow the quest’s return to Ardougne.", new WorldPoint(2781, 3123, 0));
			case "ARM_ROC_PREP": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Return to the roof prepared for the Rocs", "Troll Stronghold roof",
				"Bring combat gear, food, hardy tubers and the remaining farming tools.", new WorldPoint(2829, 3695, 0));
			case "ARM_RAKE": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Hand over a rake", "Troll Stronghold roof",
				"Give My Arm a rake. If it breaks, recover both pieces and combine them.", new WorldPoint(2829, 3695, 0));
			case "ARM_PLANT": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Hand over hardy gout tubers", "Troll Stronghold roof",
				"Give My Arm the hardy tubers.", new WorldPoint(2829, 3695, 0));
			case "ARM_DIBBER": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Hand over a seed dibber", "Troll Stronghold roof",
				"Give My Arm a seed dibber to plant the tubers.", new WorldPoint(2829, 3695, 0));
			case "ARM_CARE": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Tend the planted goutweed", "Troll Stronghold roof",
				"Offer supercompost or ultracompost while the plant grows, or plant cure if it becomes diseased.", new WorldPoint(2829, 3695, 0));
			case "ARM_BABY": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Defeat the Baby Roc", "Troll Stronghold roof",
				"Talk to My Arm if the level-75 Baby Roc has not appeared.", new WorldPoint(2829, 3695, 0));
			case "ARM_GIANT": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Defeat the Giant Roc", "Troll Stronghold roof",
				"Talk to My Arm to begin or re-enter the encounter. Bring food and prepare for the level-172 Giant Roc.", new WorldPoint(2829, 3695, 0));
			case "ARM_SPADE": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Give My Arm a spade", "Troll Stronghold roof",
				"Give My Arm a spade for the harvest.", new WorldPoint(2829, 3695, 0));
			case "ARM_HARVEST": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Speak to My Arm after the harvest", "Troll Stronghold roof",
				"Finish the harvest conversation.", new WorldPoint(2829, 3695, 0));
			case "ARM_BURNT": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Report back to Burntmeat", "Troll Stronghold kitchen",
				"Speak to Burntmeat. Then return to My Arm for the quest reward.", new WorldPoint(2845, 10057, 1));
			case "ARM_FINISH": return new Definition(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, "Claim My Arm’s reward", "Troll Stronghold roof",
				"Speak to My Arm after reporting to Burntmeat.", new WorldPoint(2829, 3695, 0));
			case "ABYSS_CONTACT": return new Definition(QuestHelperQuest.ENTER_THE_ABYSS, "Abyss · Contact the mage", "Wilderness north of Edgeville",
				"Bank valuables before crossing the Wilderness ditch to meet the Mage of Zamorak.", WILDERNESS_MAGE);
			case "ABYSS_ORB": return new Definition(QuestHelperQuest.ENTER_THE_ABYSS, "Abyss · Collect the orb", "South-east Varrock chapel",
				"Collect a scrying orb from the Mage of Zamorak.", VARROCK_MAGE);
			case "ABYSS_AUBURY": return new Definition(QuestHelperQuest.ENTER_THE_ABYSS, "Abyss · Aubury reading", "South-east Varrock rune shop",
				"Take the scrying orb on Aubury's essence mine teleport. Leave through the portal.", AUBURY);
			case "ABYSS_SEDRIDOR": return new Definition(QuestHelperQuest.ENTER_THE_ABYSS, "Abyss · Sedridor reading", "Wizards' Tower basement",
				"Take the scrying orb on Sedridor's essence mine teleport. Leave through the portal.", TOWER);
			case "ABYSS_CROMPERTY": return new Definition(QuestHelperQuest.ENTER_THE_ABYSS, "Abyss · Cromperty reading", "East Ardougne",
				"Take the scrying orb on Cromperty's essence mine teleport. Leave through the portal.", new WorldPoint(2684, 3323, 0));
			case "ABYSS_RETURN": return new Definition(QuestHelperQuest.ENTER_THE_ABYSS, "Abyss · Hand in the orb", "South-east Varrock chapel",
				"Take the charged orb to the Mage of Zamorak and finish the miniquest.", VARROCK_MAGE);
			case "ASCENT_MORI": return new Definition(QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, "Ascent · Speak to Mori", "Arceuus",
				"Find Mori and learn why she needs the Council's help.", new WorldPoint(1698, 3742, 0));
			case "ASCENT_COUNCIL": return new Definition(QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, "Ascent · Consult Andrews", "Kourend Castle",
				"Speak to Councillor Andrews upstairs in the castle.", new WorldPoint(1620, 3673, 0));
			case "ASCENT_RETURN": return new Definition(QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, "Ascent · Report to Mori", "Arceuus",
				"Return to Mori with the Council's answer.", new WorldPoint(1698, 3742, 0));
			case "ASCENT_TOWER": return new Definition(QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, "Ascent · Defend the tower", "Tower of Magic",
				"Follow the guide through the fight and the conversation upstairs.", new WorldPoint(1596, 3820, 0));
			case "ASCENT_TASAKAAL": return new Definition(QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, "Ascent · Consult the Tasakaal", "Mount Karuulm",
				"Take the lift and speak to Kaal-Ket-Jor.", new WorldPoint(1311, 3807, 0));
			case "ASCENT_TRACK": return new Definition(QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, "Ascent · Follow the trail", "Kebos Lowlands",
				"Inspect the grave, follow the trail, defeat the Trapped Soul and report back to Kaal-Ket-Jor.", new WorldPoint(1349, 3737, 0));
			case "ASCENT_DEVICE": return new Definition(QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, "Ascent · Break the device", "Dark Altar",
				"Inspect the rocks for the device and break it.", new WorldPoint(1710, 3882, 0));
			case "ASCENT_FINISH": return new Definition(QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, "Ascent · Report to Lord Arceuus", "Tower of Magic",
				"Report to Lord Arceuus upstairs and collect the memoirs page.", new WorldPoint(1585, 3821, 0));
			case "AHOY_START": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Meet Velorina", "Port Phasmatys",
				"Meet Velorina.", new WorldPoint(3677, 3508, 0));
			case "AHOY_NECRO": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Speak to Necrovarus", "Ectofuntus",
				"Speak to Necrovarus.", new WorldPoint(3660, 3516, 0));
			case "AHOY_RETURN": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Report to Velorina", "Port Phasmatys",
				"Report to Velorina.", new WorldPoint(3677, 3508, 0));
			case "AHOY_TEA": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Prepare the crone's nettle tea", "Old Crone's house",
				"Prepare the crone's nettle tea.", new WorldPoint(3462, 3558, 0));
			case "AHOY_SHIP": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Repair the model and explore the wreck", "Shipwreck",
				"Repair the model and explore the wreck.", new WorldPoint(3613, 3543, 0));
			case "AHOY_ISLAND": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Recover the book on Dragontooth Island", "Port Phasmatys docks",
				"Recover the book on Dragontooth Island.", new WorldPoint(3703, 3487, 0));
			case "AHOY_MANUAL": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Obtain Ak-Haranu's translation manual", "Port Phasmatys",
				"Obtain Ak-Haranu's translation manual.", new WorldPoint(3689, 3499, 0));
			case "AHOY_ROBES": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Recover Necrovarus's robes", "Port Phasmatys",
				"Recover Necrovarus's robes.", new WorldPoint(3660, 3508, 0));
			case "AHOY_CHARM": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Have the crone enchant the amulet", "Old Crone's house",
				"Have the crone enchant the amulet.", new WorldPoint(3462, 3558, 0));
			case "AHOY_COMMAND": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Speak to Necrovarus with the enchanted amulet", "Ectofuntus",
				"Speak to Necrovarus with the enchanted amulet.", new WorldPoint(3660, 3516, 0));
			case "AHOY_FINISH": return new Definition(QuestHelperQuest.GHOSTS_AHOY, "Return to Velorina for the Ectophial", "Port Phasmatys",
				"Return to Velorina for the Ectophial.", new WorldPoint(3677, 3508, 0));
			case "ARRAV_START": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Read about the Shield of Arrav", "Varrock library",
				"Speak to Reldo, read the book and discuss it with him. Arrange a partner from the opposite gang before committing.", new WorldPoint(3210, 3494, 0));
			case "ARRAV_BARAEK": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Ask Baraek about the Phoenix Gang", "Varrock Square",
				"Pay Baraek 20 coins for the hideout lead, or follow the Black Arm lead from Charlie if your partner is Phoenix.", new WorldPoint(3218, 3435, 0));
			case "ARRAV_STRAVEN": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Ask Straven for a Phoenix Gang task", "Phoenix hideout",
				"Enter the hideout and ask Straven to join.", new WorldPoint(3244, 3383, 0));
			case "ARRAV_REPORT": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Recover Jonny’s intelligence report", "Blue Moon Inn",
				"Defeat Jonny the Beard and collect the intelligence report.", new WorldPoint(3222, 3395, 0));
			case "ARRAV_JOIN": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Return the report to Straven", "Phoenix hideout",
				"Give Straven the report to join the gang and get the weapon store key for your partner.", new WorldPoint(3244, 3383, 0));
			case "ARRAV_PHOENIX_SHIELD": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Collect the Phoenix shield half", "Phoenix hideout",
				"Search the chest in the Phoenix hideout. Give the weapon store key to your Black Arm partner.", new WorldPoint(3235, 9761, 0));
			case "ARRAV_CHARLIE": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Ask Charlie about the Black Arm Gang", "South Varrock",
				"Ask Charlie the Tramp about the gang in the west alley.", new WorldPoint(3208, 3392, 0));
			case "ARRAV_KATRINE": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Ask Katrine for a Black Arm Gang task", "Black Arm hideout",
				"Speak to Katrine about joining and arrange a Phoenix partner for the storeroom key.", new WorldPoint(3185, 3385, 0));
			case "ARRAV_STOREROOM": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Recover two Phoenix crossbows", "Phoenix weapon storeroom",
				"Receive a weapon store key from your partner, defeat the Weaponsmaster and pick up two crossbows.", new WorldPoint(3252, 3384, 0));
			case "ARRAV_CROSSBOWS": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Give Katrine the two crossbows", "Black Arm hideout",
				"Return to Katrine to join the gang.", new WorldPoint(3185, 3385, 0));
			case "ARRAV_BLACK_SHIELD": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Collect the Black Arm shield half", "Black Arm hideout",
				"Search the upstairs cupboard in the Black Arm hideout.", new WorldPoint(3189, 3386, 1));
			case "ARRAV_CURATOR": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Take the shield half to Curator Haig", "Varrock Museum",
				"Give your shield half to the curator for certificate halves.", new WorldPoint(3255, 3449, 0));
			case "ARRAV_TRADE": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Exchange certificate halves", "Varrock",
				"Exchange one of your certificate halves with your partner.", new WorldPoint(3255, 3449, 0));
			case "ARRAV_COMBINE": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Combine the certificate halves", "Inventory",
				"Use one certificate half on the other.", null);
			case "ARRAV_FINISH": return new Definition(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, "Give the full certificate to King Roald", "Varrock Castle",
				"Speak to King Roald with the combined certificate.", new WorldPoint(3222, 3473, 0));
			case "AN_START": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Ask Ava about her project", "Draynor Manor",
				"Speak to Ava in the manor’s west room.", new WorldPoint(3093, 3357, 0));
			case "AN_HUSBAND": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Speak to Alice’s husband", "Alice’s farm",
				"Wear your ghostspeak amulet and ask Alice’s husband about the undead chickens.", new WorldPoint(3618, 3526, 0));
			case "AN_ALICE": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Pass messages between Alice and her husband", "Alice’s farm",
				"Finish their conversations until the guide sends you to the Old Crone.", new WorldPoint(3627, 3526, 0));
			case "AN_CRONE": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Ask the Old Crone to make the amulet", "Old Crone’s cottage",
				"Keep your ghostspeak amulet equipped and ask the Old Crone to make her version.", new WorldPoint(3461, 3558, 0));
			case "AN_HAND_AMULET": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Give the crone-made amulet to the farmer", "Alice’s farm",
				"Give him the amulet and stay for the chicken cutscene.", new WorldPoint(3618, 3526, 0));
			case "AN_ECTO": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Make up the ecto-token shortfall", "Ectofuntus",
				"Offer bonemeal and buckets of slime, then speak to a ghost disciple for the tokens.", new WorldPoint(3660, 3522, 0));
			case "AN_CHICKENS": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Buy the remaining undead chickens", "Alice’s farm",
				"Buy the chickens you still need from Alice’s husband for ten ecto-tokens each.", new WorldPoint(3618, 3526, 0));
			case "AN_DELIVER_CHICKENS": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Give Ava two undead chickens", "Draynor Manor",
				"Return to Ava with both chickens.", new WorldPoint(3093, 3357, 0));
			case "AN_WITCH": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Give the witch five iron bars", "Draynor Manor",
				"Bring five unnoted iron bars to the witch for a selected iron bar.", new WorldPoint(3099, 3370, 0));
			case "AN_MAGNET": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Make the magnet", "Rimmington mine",
				"Face north and use a hammer on the selected iron bar in the mine.", new WorldPoint(2978, 3240, 0));
			case "AN_DELIVER_MAGNET": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Hand Ava the magnet", "Draynor Manor",
				"Take the magnet to Ava.", new WorldPoint(3093, 3357, 0));
			case "AN_TEST_TREE": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Try cutting an undead tree", "Draynor Manor grounds",
				"Attempt to chop an undead tree outside the manor.", new WorldPoint(3092, 3346, 0));
			case "AN_TURAEL": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Ask Turael to bless the axe", "Burthorpe",
				"Give Turael a mithril axe and holy symbol for the blessed axe.", new WorldPoint(2931, 3536, 0));
			case "AN_TWIGS": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Cut undead twigs", "Draynor Manor grounds",
				"Use the blessed axe to chop an undead tree.", new WorldPoint(3092, 3346, 0));
			case "AN_NOTES": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Give Ava the twigs and get her notes", "Draynor Manor",
				"Bring Ava the undead twigs and collect the research notes.", new WorldPoint(3093, 3357, 0));
			case "AN_TRANSLATE": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Translate Ava’s research notes", "Draynor Manor",
				"Follow the guide’s notes puzzle to translate the research.", new WorldPoint(3093, 3357, 0));
			case "AN_PATTERN": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Exchange the translated notes for the pattern", "Draynor Manor",
				"Return Ava’s translated notes and get the pattern.", new WorldPoint(3093, 3357, 0));
			case "AN_CONTAINER": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Make Ava’s container", "Inventory",
				"Use hard leather and polished buttons with Ava’s pattern.", null);
			case "AN_FINISH": return new Definition(QuestHelperQuest.ANIMAL_MAGNETISM, "Give Ava the container", "Draynor Manor",
				"Return the container to Ava to receive the device for your Ranged level.", new WorldPoint(3093, 3357, 0));
			case "AID_START": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Ask Veliaf about the new base", "Myreque hideout",
				"Enter from Canifis or the Hollows and ask Veliaf about Burgh de Rott.", new WorldPoint(3506, 9837, 0));
			case "AID_CHEST": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Get into Burgh de Rott", "Burgh de Rott entrance",
				"Offer food in the chest and talk to the villagers.", new WorldPoint(3483, 3246, 0));
			case "AID_RAZVAN": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Ask Razvan about the pub", "Burgh de Rott",
				"Ask Razvan where the Myreque can set up their base.", new WorldPoint(3493, 3235, 0));
			case "AID_TRAPDOOR": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Uncover and open the pub trapdoor", "Burgh de Rott pub",
				"Mine the rubble above the trapdoor and enter.", new WorldPoint(3490, 3232, 0));
			case "AID_RUBBLE": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Clear the pub basement", "Burgh de Rott pub",
				"Use a pickaxe, spade and bucket. Empty the bucket outside as often as needed.", new WorldPoint(3490, 3232, 0));
			case "AID_BASE": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Report the cleared basement", "Burgh de Rott",
				"Speak to Razvan after emptying the basement.", new WorldPoint(3493, 3235, 0));
			case "AID_ROOF": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Repair the shop roof", "Burgh de Rott shop",
				"Use the shop ladder and repair the roof.", new WorldPoint(3513, 3238, 0));
			case "AID_SHOP_WALL": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Repair the shop wall", "Burgh de Rott shop",
				"Repair the wall beside Aurel’s shop.", new WorldPoint(3517, 3238, 0));
			case "AID_GET_CRATE": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Get the supply crate", "Burgh de Rott shop",
				"Ask Aurel for the crate and your supply order.", new WorldPoint(3515, 3241, 0));
			case "AID_CRATE": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Fill and return Aurel’s crate", "Burgh de Rott shop",
				"Use the remaining axes, tinderboxes and requested food on the crate before returning it.", new WorldPoint(3515, 3241, 0));
			case "AID_BOOTH": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Repair the bank booth", "Burgh de Rott bank",
				"Repair the booth with planks, nails and swamp paste.", new WorldPoint(3494, 3211, 0));
			case "AID_BANK_WALL": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Repair the bank wall", "Burgh de Rott bank",
				"Fix the outside wall after the booth.", new WorldPoint(3491, 3211, 0));
			case "AID_BANKER": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Recruit Cornelius", "Burgh de Rott bank",
				"Ask Cornelius to run the bank.", new WorldPoint(3496, 3211, 0));
			case "AID_RETURN_RAZVAN": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Report the repairs", "Burgh de Rott",
				"Tell Razvan about the repairs.", new WorldPoint(3493, 3235, 0));
			case "AID_FURNACE": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Repair the furnace", "Burgh de Rott furnace",
				"Use a hammer and two steel bars to repair the furnace.", new WorldPoint(3528, 3210, 0));
			case "AID_COAL": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Fuel the furnace", "Burgh de Rott furnace",
				"Add coal to the furnace.", new WorldPoint(3528, 3210, 0));
			case "AID_LIGHT": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Light the furnace", "Burgh de Rott furnace",
				"Light the furnace with a tinderbox.", new WorldPoint(3528, 3210, 0));
			case "AID_SHOP_FIGHT": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Deal with Gadderanks", "Burgh de Rott shop",
				"Investigate the shop. Defeat Gadderanks and the juvinates, then speak to the survivors.", new WorldPoint(3515, 3241, 0));
			case "AID_HIDEOUT": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Return to the old hideout", "Myreque hideout",
				"Find Veliaf in the old hideout under the Hollows.", new WorldPoint(3506, 9837, 0));
			case "AID_POLMAFI": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Speak to Polmafi", "Myreque hideout",
				"Ask Polmafi about escorting Ivan.", new WorldPoint(3506, 9837, 0));
			case "AID_IVAN": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Escort Ivan to Paterdomus", "Myreque hideout",
				"Take the route you prefer and protect Ivan from the juvinates.", new WorldPoint(3506, 9837, 0));
			case "AID_DREZEL": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Ask Drezel about the rod", "Paterdomus",
				"Ask Drezel about Ivandis and the library key.", new WorldPoint(3422, 3485, 0));
			case "AID_LIBRARY": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Read The Sleeping Seven", "Paterdomus library",
				"Unlock the library and find and read The Sleeping Seven.", new WorldPoint(3422, 3485, 0));
			case "AID_MOULD": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Make a mould of the rod", "Myreque tunnels",
				"Open the boarded tomb and use soft clay on Ivandis’s coffin.", new WorldPoint(3484, 9832, 0));
			case "AID_CAST_ROD": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Cast the silvthrill rod", "Burgh de Rott furnace",
				"Use a furnace with the mould, a silver bar, a mithril bar and a sapphire.", new WorldPoint(3528, 3210, 0));
			case "AID_ENCHANT": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Enchant the silvthrill rod", "Current location",
				"Use Lvl-1 Enchant from the standard spellbook.", null);
			case "AID_WELL": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Lower the rod into the well", "Paterdomus",
				"Use the enchanted rod and a rope at the Paterdomus well.", new WorldPoint(3422, 3485, 0));
			case "AID_FINISH": return new Definition(QuestHelperQuest.IN_AID_OF_THE_MYREQUE, "Deliver the Rod of Ivandis", "Burgh de Rott pub",
				"Give the rod to Veliaf in the pub basement.", new WorldPoint(3490, 3232, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsB(String name)
	{
		if (name.startsWith("BRA_")) return brainRobberyDefinitions(name);
		if (name.startsWith("BC_")) return bcDefinitions(name);
		switch (name)
		{
			case "BIM_START": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Speak to Willow about the excavation", "South of Ice Mountain",
				"Agree to recruit Willow’s old team.", new WorldPoint(3003, 3435, 0));
			case "BIM_CHECKAL": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Ask Checkal to join", "Barbarian Village",
				"Speak to Checkal by the pottery building.", new WorldPoint(3087, 3415, 0));
			case "BIM_ATLAS": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Unlock the Flex emote with Atlas", "Barbarian Village Long Hall",
				"Complete Atlas’s quest activity to unlock the Flex emote.", new WorldPoint(3076, 3440, 0));
			case "BIM_FLEX": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Show Checkal the Flex emote", "Barbarian Village",
				"Speak to Checkal, use Flex and finish his dialogue.", new WorldPoint(3087, 3415, 0));
			case "BIM_MARLEY": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Ask Marley to join", "Edgeville ruins",
				"Speak to Marley before asking the cook for the recipe.", new WorldPoint(3088, 3470, 0));
			case "BIM_RECIPE": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Learn the steak sandwich recipe", "Blue Moon Inn, Varrock",
				"Ask the cook about a steak sandwich.", new WorldPoint(3230, 3401, 0));
			case "BIM_MAKE": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Make the steak sandwich", "Inventory",
				"With bread, cooked meat and a knife in your inventory, use the bread on the cooked meat.", null);
			case "BIM_FEED": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Give Marley his steak sandwich", "Edgeville ruins",
				"Hand over the sandwich and finish speaking to Marley.", new WorldPoint(3088, 3470, 0));
			case "BIM_MARLEY_CONFIRM": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Finish recruiting Marley", "Edgeville ruins",
				"Speak to Marley again after the hand-in so he leaves for the excavation.", new WorldPoint(3088, 3470, 0));
			case "BIM_BURNTOF": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Ask Burntof to join", "Rising Sun Inn, Falador",
				"Speak to Burntof about the excavation.", new WorldPoint(2956, 3367, 0));
			case "BIM_BEER": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Give Burntof a drink", "Rising Sun Inn, Falador",
				"Give Burntof an accepted beer or buy one from a barmaid for three coins.", new WorldPoint(2956, 3367, 0));
			case "BIM_RPS": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Play rock–paper–scissors with Burntof", "Rising Sun Inn, Falador",
				"Finish the game with Burntof to recruit him.", new WorldPoint(2956, 3367, 0));
			case "BIM_ENTER": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Meet the assembled crew", "Ruins of Camdozaal entrance",
				"Speak to Willow at the ancient doors west of Ice Mountain.", BelowIceProgress.ENTRANCE);
			case "BIM_REENTER": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Return to the guardian chamber", "Ruins of Camdozaal entrance",
				"Enter the ruins again and resume the remaining encounter.", BelowIceProgress.ENTRANCE);
			case "BIM_GUARDIAN": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Defeat the Ancient Guardian", "Ruins of Camdozaal",
				"Defeat the guardian in combat or mine the four support pillars with a pickaxe and Mining 10.", BelowIceProgress.ENTRANCE);
			case "BIM_FINISH": return new Definition(QuestHelperQuest.BELOW_ICE_MOUNTAIN, "Finish the Camdozaal cutscene", "Ruins of Camdozaal",
				"Stay for the closing scene with Ramarno to finish the quest.", BelowIceProgress.ENTRANCE);
			case "BIO_START": return new Definition(QuestHelperQuest.BIOHAZARD, "Speak to Elena", "East Ardougne",
				"Ask Elena about her distillator.", new WorldPoint(2592, 3336, 0));
			case "BIO_JERICO": return new Definition(QuestHelperQuest.BIOHAZARD, "Ask Jerico about entering West Ardougne", "East Ardougne",
				"Speak to Jerico and collect bird feed and a pigeon cage.", new WorldPoint(2612, 3324, 0));
			case "BIO_BIRDS": return new Definition(QuestHelperQuest.BIOHAZARD, "Distract the watchtower guards", "Ardougne west gate",
				"Scatter the feed and release the pigeons at the watchtower.", new WorldPoint(2562, 3301, 0));
			case "BIO_OMART": return new Definition(QuestHelperQuest.BIOHAZARD, "Cross the wall with Omart", "South Ardougne wall",
				"Meet Omart and wear your gas mask.", new WorldPoint(2559, 3266, 0));
			case "BIO_POISON": return new Definition(QuestHelperQuest.BIOHAZARD, "Use the rotten apple on the stew", "Mourner headquarters yard",
				"Get the rotten apple and squeeze through the fence to contaminate the stew.", new WorldPoint(2541, 3331, 0));
			case "BIO_DISGUISE": return new Definition(QuestHelperQuest.BIOHAZARD, "Get the medical gown", "Sarah's house, West Ardougne",
				"Search Sarah's cupboard for the disguise.", new WorldPoint(2518, 3276, 0));
			case "BIO_DISTILLATOR": return new Definition(QuestHelperQuest.BIOHAZARD, "Recover Elena's distillator", "Mourner headquarters",
				"Wear the medical gown, defeat the mourner upstairs and search the crate behind the locked gate.", new WorldPoint(2551, 3320, 0));
			case "BIO_ELENA": return new Definition(QuestHelperQuest.BIOHAZARD, "Return the distillator to Elena", "East Ardougne",
				"Ask Kilron for the way out or use a teleport, then speak to Elena.", new WorldPoint(2592, 3336, 0));
			case "BIO_CHEMIST": return new Definition(QuestHelperQuest.BIOHAZARD, "Get touch paper and give out the chemicals", "Rimmington",
				"Talk to the Chemist. Give Ethenea to Da Vinci, Sulphuric broline to Hops and Liquid honey to Chancy.", new WorldPoint(2933, 3210, 0));
			case "BIO_VARROCK": return new Definition(QuestHelperQuest.BIOHAZARD, "Arrange for Guidor to test the sample", "South-east Varrock",
				"Collect the chemicals at the pub. Wear priest robes when speaking to Guidor.", new WorldPoint(3270, 3390, 0));
			case "BIO_REPORT": return new Definition(QuestHelperQuest.BIOHAZARD, "Tell Elena the test result", "East Ardougne",
				"Return to Elena to learn who is behind the hoax.", new WorldPoint(2592, 3336, 0));
			case "BIO_FINISH": return new Definition(QuestHelperQuest.BIOHAZARD, "Tell King Lathas about the hoax", "Ardougne Castle",
				"Speak to King Lathas upstairs.", new WorldPoint(2572, 3296, 0));
			case "BK_START": return new Definition(QuestHelperQuest.BLACK_KNIGHTS_FORTRESS, "Speak to Sir Amik Varze", "Falador Castle",
				"Speak to Sir Amik upstairs in Falador Castle.", new WorldPoint(2959, 3339, 2));
			case "BK_LISTEN": return new Definition(QuestHelperQuest.BLACK_KNIGHTS_FORTRESS, "Infiltrate the fortress and listen at the grill", "Black Knights’ Fortress",
				"Wear the bronze med helm and iron chainbody at the door and follow the guide to the grill.", new WorldPoint(3016, 3514, 0));
			case "BK_CABBAGE": return new Definition(QuestHelperQuest.BLACK_KNIGHTS_FORTRESS, "Sabotage the potion with a cabbage", "Black Knights’ Fortress",
				"Use a regular cabbage on the hole above the potion room.", new WorldPoint(3031, 3507, 1));
			case "BK_FINISH": return new Definition(QuestHelperQuest.BLACK_KNIGHTS_FORTRESS, "Report to Sir Amik Varze", "Falador Castle",
				"Return to Sir Amik to claim the reward.", new WorldPoint(2959, 3339, 2));
			case "BV_KUDOS_HISTORY": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Report completed quests to Historian Minas", "Varrock Museum, upstairs",
				"Climb the museum stairs and tell Historian Minas about the completed quests from the trip list.", new WorldPoint(3257, 3448, 0));
			case "BV_KUDOS_QUIZ": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Complete the natural history quiz", "Varrock Museum, basement",
				"Speak to Orlando Smith downstairs. Use the plaques and ask the nearby historians for help with the answers.", new WorldPoint(3257, 3448, 0));
			case "BV_KUDOS_REWARD": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Claim the natural history quiz experience", "Varrock Museum, basement",
				"After answering three questions at all fourteen displays, return to Orlando Smith downstairs.", new WorldPoint(3257, 3448, 0));
			case "BV_KUDOS_FINDS": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Clean and display the museum finds", "Varrock Museum, specimen room",
				"Take tools from the rack and equip leather boots and gloves. Clean finds at the tables, then ask an archaeologist where to display them.", new WorldPoint(3257, 3448, 0));
			case "BV_START": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Start Bone Voyage", "Varrock Museum",
				"Speak to Curator Haig Halen after The Dig Site and at least 100 Kudos.", new WorldPoint(3257, 3448, 0));
			case "BV_FOREMAN": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Talk to the barge foreman", "Digsite barge",
				"Ask the foreman north of the Digsite about the missing lumber.", new WorldPoint(3364, 3445, 0));
			case "BV_PROPOSAL": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Collect the sawmill proposal", "Varrock Lumber Yard",
				"Speak to the sawmill operator north-east of Varrock.", new WorldPoint(3302, 3492, 0));
			case "BV_GATE": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Get the Woodcutting Guild’s agreement", "Woodcutting Guild east gate",
				"Try to open the east gate. Berry can sign for the guild.", new WorldPoint(1657, 3504, 0));
			case "BV_GUILD": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Get the Woodcutting Guild’s agreement", "Woodcutting Guild sawmill",
				"Speak to the guild’s sawmill operator inside.", new WorldPoint(1620, 3499, 0));
			case "BV_AGREEMENT": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Return the signed agreement", "Varrock Lumber Yard",
				"Give the signed agreement to the Varrock sawmill operator.", new WorldPoint(3302, 3492, 0));
			case "BV_LUMBER": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Report the lumber deal", "Digsite barge",
				"Tell the barge foreman the result.", new WorldPoint(3364, 3445, 0));
			case "BV_NAVIGATOR": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Board and speak to the lead navigator", "Digsite barge",
				"Ask the guard to board and speak to the lead navigator.", new WorldPoint(3362, 3446, 0));
			case "BV_JACK": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Ask Jack Seagull about cursed voyages", "Port Sarim pub",
				"Speak to Jack Seagull about previous voyages.", new WorldPoint(3050, 3257, 0));
			case "BV_RETURN_NAV": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Report Jack’s advice", "Digsite barge",
				"Return to the lead navigator and ask what the crew needs.", new WorldPoint(3362, 3446, 0));
			case "BV_CHARM": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Get the bone charm", "Silvarea",
				"Ask the Odd Old Man about lucky charms and the cursed voyage.", new WorldPoint(3360, 3505, 0));
			case "BV_POTION": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Get the potion of sealegs", "Varrock Apothecary",
				"Bring two vodka and an unfinished marrentill potion to the Apothecary.", new WorldPoint(3195, 3405, 0));
			case "BV_HAND_CHARM": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Give the junior navigator the charm", "Digsite barge",
				"Board the barge and give the bone charm to the junior navigator.", new WorldPoint(3362, 3446, 0));
			case "BV_HAND_POTION": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Give the lead navigator the potion", "Digsite barge",
				"Board the barge and give the potion of sealegs to the lead navigator.", new WorldPoint(3362, 3446, 0));
			case "BV_FINISH": return new Definition(QuestHelperQuest.BONE_VOYAGE, "Steer the barge to Fossil Island", "Digsite barge",
				"Board the barge, tell the navigator you are ready and steer using the sailing controls until you land.", new WorldPoint(3362, 3446, 0));
			case "BLOOD_START": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Meet Sarius Guile", "Icyene Graveyard",
				"Talk to Sarius Guile to begin the quest.", new WorldPoint(3697, 3184, 0));
			case "BLOOD_IVAN": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Find Ivan under Ral’s house", "Meiyerditch hideout",
				"Talk to Ivan. The hideout chest contains the disguise, and Ivan can replace a missing blisterwood flail for 40,000 coins.", new WorldPoint(3605, 3215, 0));
			case "BLOOD_HIDEOUT_SHRINE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Inspect the makeshift shrine", "Meiyerditch hideout",
				"Inspect the shrine and finish the dialogue.", new WorldPoint(3605, 3215, 0));
			case "BLOOD_AMBUSH": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Defend Ivan in the courtyard", "Castle Drakan courtyard",
				"Wear the noble disguise to set out. Protect Ivan and use a ranged attack against the acidic bloodvelds.", new WorldPoint(3605, 3215, 0));
			case "BLOOD_AMBUSH_REPORT": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Speak to Ivan after escaping", "Meiyerditch hideout",
				"Return to Ivan beneath Ral’s house.", new WorldPoint(3605, 3215, 0));
			case "BLOOD_SLEPE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Meet Ivan in Slepe", "Slepe church",
				"Speak to Ivan in the graveyard outside the church.", new WorldPoint(3727, 3310, 0));
			case "BLOOD_ROY": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Ask Roy about Veliaf", "Slepe inn",
				"Ask Roy where Veliaf went.", new WorldPoint(3750, 3296, 0));
			case "BLOOD_MANOR": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Help Veliaf at Crombwick Manor", "Slepe church",
				"Reach the manor through the church dungeon. Defeat the vampyres and speak to Veliaf.", new WorldPoint(3727, 3301, 0));
			case "BLOOD_PATER": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Find Ivan under Paterdomus", "Paterdomus",
				"Speak to Ivan beneath the temple and take the squire’s journal.", new WorldPoint(3422, 3485, 0));
			case "BLOOD_JOURNAL": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Read the squire’s journal", "Inventory",
				"Read the journal and speak to Ivan again.", null);
			case "BLOOD_DISCUSS_JOURNAL": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Discuss the journal with Ivan", "Paterdomus",
				"Talk to Ivan below the temple after reading the journal.", new WorldPoint(3422, 3485, 0));
			case "BLOOD_PATER_MONKS": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Clear the temple of monks", "Paterdomus temple",
				"Defeat the monks on the ground floor, then find Ivan upstairs.", new WorldPoint(3408, 3489, 0));
			case "BLOOD_PATER_BOOKS": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Solve the Paterdomus book puzzle", "Paterdomus upper floor",
				"Collect the available books and follow the active plinth clues.", new WorldPoint(3417, 3487, 1));
			case "BLOOD_WRITINGS": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Read Ivandis’s writings", "Paterdomus upper floor",
				"Speak to Ivan, read the writings and finish the conversation.", new WorldPoint(3417, 3487, 1));
			case "BLOOD_TOMB": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Enter Ivandis’s tomb with Ivan", "Paterdomus",
				"Bring the blisterwood flail, a pickaxe and combat supplies. Ivan can provide a pickaxe.", new WorldPoint(3422, 3485, 0));
			case "BLOOD_TUNNEL": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Open the blocked tunnel", "Ivandis’s tomb",
				"Inspect and mine the blockage south-west of the coffin, then enter.", new WorldPoint(3505, 9857, 0));
			case "BLOOD_DAEYALT": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Reach the castle cellar", "Castle Drakan mines",
				"Enter the processing room, defeat the vampyres and head to the cellar.", new WorldPoint(3178, 7459, 0));
			case "BLOOD_CASTLE_SHRINE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Unlock the Castle Drakan teleport", "Castle Drakan lobby",
				"Pray at the shrine before using the portal. Bring Drakan’s medallion.", new WorldPoint(3168, 7707, 0));
			case "BLOOD_PORTAL": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Enter Vampyrium at Castle Drakan", "Castle Drakan lobby",
				"Use the red portal beside the shrine.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_CASTLE_GALLERY": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Reach Veliaf in the castle gallery", "Castle Drakan, Vampyrium",
				"Solve the active castle puzzles and keep the puzzle items you collect.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_CASTLE_FREE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Free Safalaan and Vanescula", "Castle Drakan, Vampyrium",
				"Follow the guide through the unlocked wings and complete the rescue.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_CASTLE_IVAN": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Reach Ivan in the castle", "Castle Drakan, Vampyrium",
				"Continue through the castle puzzles and talk to Ivan.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_STOCKPILE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Destroy the blood stockpile", "Castle Drakan, Vampyrium",
				"Use the castle keys and local supplies to reach and burn the stockpile.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_LEAVE_CASTLE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Leave Castle Drakan", "Vampyrium",
				"Leave through the castle door and continue into Vampyrium.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_COG": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Recover the drawbridge cog", "Sanguinesti, Vampyrium",
				"Follow the local key and crank trail to the smithy. If you died with a quest item, follow the recovery hint.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_BRIDGE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Repair the drawbridge and resupply", "Sanguinesti, Vampyrium",
				"Take the cog to Vanescula. Use Ivan’s supplies before crossing.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_DRAKAN_ONE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Survive the first Drakan encounter", "Vampyrium drawbridge",
				"Cross the bridge and follow the encounter cues.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_FOREST": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Escape through the Darkwood", "Vampyrium forest",
				"Use the local resupply shelters and follow the guide for the current forest section.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_EFARITAY": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Meet Efaritay at the refuge", "Vampyrium refuge",
				"Speak to the mysterious woman and enter the refuge.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_STEW": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Prepare amitire stew", "Vampyrium refuge",
				"Gather amitire leaves and use the kitchen supplies to make stew for Safalaan.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_FEED": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Give Safalaan the stew", "Vampyrium refuge",
				"Give Safalaan the finished amitire stew and finish the conversations.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_DIAMOND": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Set a diamond in the blessed sickle", "Vampyrium refuge",
				"Collect the chisel, blessed silver sickle and diamond from the workbench and crates.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_ENCHANT": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Enchant the diamond sickle", "Vampyrium refuge",
				"Take the diamond enchantment tablet from the western chest and use it on the sickle.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_CARVE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Make an enhanced blisterwood sickle", "Vampyrium refuge",
				"Use the enchanted diamond sickle with blisterwood logs and a knife.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_HALLOWED_FLAIL": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Smith the hallowed flail", "Vampyrium refuge",
				"Ask Efaritay for the hallowed marks. Unequip your blisterwood flail before using the anvil.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_HELP_ALLIES": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Help Ivan and Veliaf", "Vampyrium refuge",
				"Craft stakes if needed, speak to Veliaf and Vanescula downstairs, then talk to Sugadinti.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_DEFEND": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Defend the refuge", "Vampyrium refuge",
				"Use the kitchen supply table, attack the portals and repair damage during the defence.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_DRAKAN_TWO": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Defeat Drakan at the refuge", "Vampyrium refuge",
				"Resupply before crossing the barricade and fighting Drakan.", new WorldPoint(3161, 7710, 0));
			case "BLOOD_WOODS": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Meet Ivan after leaving the refuge", "Haunted Woods",
				"Finish the cutscene and speak to Ivan in the Haunted Woods.", new WorldPoint(3606, 3416, 0));
			case "BLOOD_BURGH": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Report to Veliaf and Sugadinti", "Burgh de Rott hideout",
				"Speak to Veliaf and Sugadinti under the pub.", new WorldPoint(3490, 3232, 0));
			case "BLOOD_THEATRE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Meet Sugadinti at the Theatre", "Ver Sinhaza",
				"Bring melee gear and ranged and magic switches before speaking to Sugadinti.", new WorldPoint(3668, 3220, 0));
			case "BLOOD_THEATRE_FIGHT": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Protect Sugadinti in the Theatre", "Theatre of Blood",
				"Match attack styles to the Nylocas and defeat the Maiden and her healers.", new WorldPoint(3668, 3220, 0));
			case "BLOOD_THEATRE_REPORT": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Speak to Sugadinti after the fights", "Ver Sinhaza",
				"Finish speaking to Sugadinti outside the Theatre.", new WorldPoint(3667, 3218, 0));
			case "BLOOD_WYRD": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Find Vanescula and fight the Wyrd", "Abandoned lab north-east of Burgh de Rott",
				"Bring the hallowed flail and combat supplies for the Wyrd encounter.", new WorldPoint(3543, 3257, 0));
			case "BLOOD_FENCE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Follow the Wyrd’s trail", "North of Barrows",
				"Inspect the broken fence and report back to Veliaf.", new WorldPoint(3562, 3323, 0));
			case "BLOOD_DRAKAN_THREE": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Prepare for the third Drakan fight", "Burgh de Rott hideout",
				"Speak to Veliaf and Sugadinti to return to the encounter with the hallowed flail.", new WorldPoint(3490, 3232, 0));
			case "BLOOD_DRAKAN_REPORT": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Speak to Veliaf after the encounter", "Burgh de Rott hideout",
				"Finish the conversation with Veliaf.", new WorldPoint(3490, 3232, 0));
			case "BLOOD_CASTLE_REPORT": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Speak to Ivan and Sugadinti", "Castle Drakan",
				"Return to Castle Drakan and finish speaking to Ivan and Sugadinti.", new WorldPoint(3168, 7707, 0));
			case "BLOOD_FINAL_PORTAL": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Meet Efaritay at the final portal", "Icyene Graveyard",
				"Speak to Efaritay and use her portal to Vampyrium.", new WorldPoint(3703, 3185, 0));
			case "BLOOD_FINAL_SUPPLIES": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Prepare at the final supply chest", "Castle Drakan, Vampyrium",
				"Use the chest beside the roof door to resupply and deposit excess items.", new WorldPoint(3703, 3185, 0));
			case "BLOOD_FINAL_FIGHT": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Defeat Lowerniel Drakan", "Castle Drakan roof",
				"Enter with the hallowed flail and follow the mechanics across all three phases.", new WorldPoint(3703, 3185, 0));
			case "BLOOD_FINISH": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Finish with Efaritay", "Icyene Graveyard",
				"Finish the last cutscene and speak to Efaritay if the journal still asks for her.", new WorldPoint(3702, 3182, 0));
			case "BLOOD_TOME": return new Definition(QuestHelperQuest.THE_BLOOD_MOON_RISES, "Read the Blood Moon Rises tome", "Inventory",
				"Each chapter grants 30,000 XP to a skill at base level 70 or higher.", null);
			default: throw unknown(name);
		}
	}

	private static Definition bcDefinitions(String name)
	{
		switch (name)
		{
			case "BC_START": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Barcrawl card", "Barbarian Outpost",
				"Speak to a guard and leave one inventory slot for the card.", new WorldPoint(2544, 3568, 0));
			case "BC_REPLACE": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Recover a missing Barcrawl card", "Barbarian Outpost",
				"Check your bank for the card first. If it was lost, ask the guard for a replacement and check which signatures remain.", new WorldPoint(2544, 3568, 0));
			case "BC_BLUE_MOON": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Blue Moon Inn signature", "Varrock",
				"Bring the Barcrawl card and pay 50 coins for the Barcrawl drink.", new WorldPoint(3226, 3399, 0));
			case "BC_JOLLY_BOAR": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Jolly Boar Inn signature", "Varrock Lumber Yard",
				"Bring the Barcrawl card and pay 10 coins for the Barcrawl drink.", new WorldPoint(3279, 3488, 0));
			case "BC_RISING_SUN": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Rising Sun Inn signature", "Falador",
				"Bring the Barcrawl card and pay 70 coins for the Barcrawl drink.", new WorldPoint(2956, 3370, 0));
			case "BC_RUSTY_ANCHOR": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Rusty Anchor signature", "Port Sarim",
				"Bring the Barcrawl card and pay 8 coins for the Barcrawl drink.", new WorldPoint(3046, 3257, 0));
			case "BC_KARAMJA": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Karamja Spirits Bar signature", "Musa Point",
				"Bring the Barcrawl card and pay 7 coins for the Barcrawl drink.", new WorldPoint(2927, 3144, 0));
			case "BC_DEAD_MANS_CHEST": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Dead Man’s Chest signature", "Brimhaven",
				"Bring the Barcrawl card and pay 15 coins for the Barcrawl drink.", new WorldPoint(2796, 3156, 0));
			case "BC_FLYING_HORSE": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Flying Horse Inn signature", "East Ardougne",
				"Bring the Barcrawl card and pay 8 coins for the Barcrawl drink.", new WorldPoint(2574, 3323, 0));
			case "BC_FORESTERS": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Forester’s Arms signature", "Seers’ Village",
				"Bring the Barcrawl card and pay 18 coins for the Barcrawl drink.", new WorldPoint(2690, 3494, 0));
			case "BC_BLURBERRY": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Blurberry Bar signature", "Grand Tree upstairs",
				"Bring the Barcrawl card and pay 10 coins for the Barcrawl drink.", new WorldPoint(2482, 3491, 1));
			case "BC_DRAGON_INN": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Get the Dragon Inn signature", "Yanille",
				"Bring the Barcrawl card and pay 12 coins for the Barcrawl drink.", new WorldPoint(2556, 3079, 0));
			case "BC_FINISH": return new Definition(QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL, "Hand in the signed Barcrawl card", "Barbarian Outpost",
				"Give the card with all ten signatures to a Barbarian Guard.", new WorldPoint(2544, 3568, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsC(String name)
	{
		if (name.startsWith("CFV_")) return cabinFeverDefinitions(name);
		switch (name)
		{
			case "COLD_START": return new Definition(QuestHelperQuest.COLD_WAR, "Meet Larry", "Ardougne Zoo",
				"Speak to Larry about the penguins and accept the quest.", new WorldPoint(2597, 3266, 0));
			case "COLD_TELEPORT": return new Definition(QuestHelperQuest.COLD_WAR, "Travel with Larry", "Ardougne Zoo",
				"Show Larry the lookout materials and accept his trip to the Iceberg. Pick up any follower first. If the offer is unavailable, take the rowboat north-east of Rellekka.", new WorldPoint(2597, 3266, 0));
			case "COLD_BUILD": return new Definition(QuestHelperQuest.COLD_WAR, "Build the bird hide", "Iceberg lookout",
				"Use an oak plank on the firm snow with ten oak planks, ten steel nails and a hammer.", new WorldPoint(2666, 3991, 1));
			case "COLD_CAMOUFLAGE": return new Definition(QuestHelperQuest.COLD_WAR, "Camouflage the bird hide", "Iceberg lookout",
				"Use a spade on the built hide to cover it with snow.", new WorldPoint(2666, 3991, 1));
			case "COLD_WATCH": return new Definition(QuestHelperQuest.COLD_WAR, "Watch the penguins", "Iceberg lookout",
				"Speak to Larry and watch the three gestures in order. Record them for the later greetings.", new WorldPoint(2670, 3988, 1));
			case "COLD_REPORT_HIDE": return new Definition(QuestHelperQuest.COLD_WAR, "Discuss the penguins with Larry", "Iceberg lookout",
				"Speak to Larry again after seeing the greeting.", new WorldPoint(2670, 3988, 1));
			case "COLD_DOCK": return new Definition(QuestHelperQuest.COLD_WAR, "Meet Larry on the mainland", "North-east of Rellekka",
				"Return by rowboat and speak to Larry about building a disguise.", new WorldPoint(2707, 3732, 0));
			case "COLD_CLOCKWORK": return new Definition(QuestHelperQuest.COLD_WAR, "Make a clockwork", "Player-owned house workshop",
				"Turn a steel bar into a clockwork at a crafting table 2 or better. The suit needs table 3 or 4.", new WorldPoint(2954, 3224, 0));
			case "COLD_SUIT": return new Definition(QuestHelperQuest.COLD_WAR, "Make the penguin suit", "Player-owned house workshop",
				"Make a clockwork penguin at crafting table 3 or 4 using a clockwork, a regular plank and silk.", new WorldPoint(2954, 3224, 0));
			case "COLD_SHOW_SUIT": return new Definition(QuestHelperQuest.COLD_WAR, "Show Larry the disguise", "Ardougne Zoo",
				"Show Larry the completed suit and travel to the Iceberg with him.", new WorldPoint(2597, 3266, 0));
			case "COLD_RUINS": return new Definition(QuestHelperQuest.COLD_WAR, "Investigate the destroyed lookout", "Iceberg landing",
				"Speak to Larry at the ruined hide, then accept his offer to test the disguise at the zoo.", new WorldPoint(2670, 3988, 1));
			case "COLD_ZOO": return new Definition(QuestHelperQuest.COLD_WAR, "Infiltrate the zoo penguin pen", "Ardougne Zoo",
				"Clear both hand slots and your cape slot. Ask Larry for Tuxedo-time, then enter the penguin pen and use the greeting.", new WorldPoint(2596, 3270, 0));
			case "COLD_ZOO_EXIT": return new Definition(QuestHelperQuest.COLD_WAR, "Discuss the zoo penguin’s report", "Ardougne Zoo",
				"Leave the pen, remove the disguise and speak to Larry about investigating the Lumbridge sheep.", new WorldPoint(2597, 3266, 0));
			case "COLD_SHEEP": return new Definition(QuestHelperQuest.COLD_WAR, "Greet the penguins disguised as sheep", "Lumbridge sheep pen",
				"Ask Larry for Tuxedo-time and greet the Thing using the same three gestures.", new WorldPoint(3201, 3266, 0));
			case "COLD_ZOO_TRAVEL": return new Definition(QuestHelperQuest.COLD_WAR, "Return to the zoo with Larry", "Lumbridge sheep pen",
				"Leave the disguise and ask Larry at the sheep pen to take you to the zoo.", new WorldPoint(3212, 3263, 0));
			case "COLD_PHRASE": return new Definition(QuestHelperQuest.COLD_WAR, "Get the secret phrase", "Ardougne Zoo",
				"Wear a ring of charos(a) or bring raw cod, then ask the zoo penguin for the phrase while disguised.", new WorldPoint(2596, 3270, 0));
			case "COLD_TELL_SHEEP": return new Definition(QuestHelperQuest.COLD_WAR, "Give the phrase to the sheep-penguins", "Lumbridge sheep pen",
				"Return to Lumbridge, use the disguise again and give the phrase to the Thing.", new WorldPoint(3201, 3266, 0));
			case "COLD_FRED": return new Definition(QuestHelperQuest.COLD_WAR, "Question Fred the Farmer", "Lumbridge sheep farm",
				"Leave the suit before speaking to Fred about penguins.", new WorldPoint(3189, 3273, 0));
			case "COLD_COWBELL": return new Definition(QuestHelperQuest.COLD_WAR, "Steal a cowbell", "Dairy cows north of Lumbridge",
				"Take a cowbell on the way to the next interview. Spare the trip if you already have one.", new WorldPoint(3172, 3318, 0));
			case "COLD_OUTPOST": return new Definition(QuestHelperQuest.COLD_WAR, "Learn about the outpost", "Lumbridge sheep pen",
				"Suit up and ask the Thing about the outpost after speaking to Fred.", new WorldPoint(3201, 3266, 0));
			case "COLD_LARRY_ICE": return new Definition(QuestHelperQuest.COLD_WAR, "Travel to the outpost with Larry", "Lumbridge sheep pen",
				"Remove the disguise, tell Larry what you learnt and accept the trip to the Iceberg.", new WorldPoint(3212, 3263, 0));
			case "COLD_KGP": return new Definition(QuestHelperQuest.COLD_WAR, "Greet the KGP agent", "Iceberg avalanche entrance",
				"Put on the suit with Larry, greet the agent and give the password from the Lumbridge penguins.", new WorldPoint(2639, 4008, 1));
			case "COLD_NOODLE": return new Definition(QuestHelperQuest.COLD_WAR, "Ask Noodle about a KGP ID", "Iceberg avalanche entrance",
				"Speak to Noodle about obtaining the identity papers.", new WorldPoint(2644, 4008, 1));
			case "COLD_TRADE": return new Definition(QuestHelperQuest.COLD_WAR, "Trade for the ID and the report", "Iceberg avalanche entrance",
				"Give Noodle one swamp tar and five ordinary feathers. Leave room in your pack for both documents.", new WorldPoint(2644, 4008, 1));
			case "COLD_PAPERS": return new Definition(QuestHelperQuest.COLD_WAR, "Show the KGP agent the papers", "Iceberg avalanche entrance",
				"Show the ID and bring all three mission reports for the debrief.", new WorldPoint(2639, 4008, 1));
			case "COLD_DEBRIEF": return new Definition(QuestHelperQuest.COLD_WAR, "Get debriefed inside the avalanche", "Penguin outpost",
				"Enter disguised and give the three mission reports to the KGP agent in the west room.", new WorldPoint(2647, 10384, 0));
			case "COLD_COURSE": return new Definition(QuestHelperQuest.COLD_WAR, "Complete the Penguin Agility Course", "Iceberg agility course",
				"Enter the west door, follow the signs and finish the course. Speak to the instructor when you reach the end.", new WorldPoint(2633, 10404, 0));
			case "COLD_ARMY": return new Definition(QuestHelperQuest.COLD_WAR, "Tell Larry about the army", "Iceberg landing",
				"Remove the suit to return to Larry, then report what you saw.", new WorldPoint(2670, 3988, 1));
			case "COLD_BARDS": return new Definition(QuestHelperQuest.COLD_WAR, "Speak to Ping and Pong", "Penguin outpost east room",
				"Re-enter the avalanche in disguise and ask the bards about distracting the guard.", new WorldPoint(2668, 10396, 0));
			case "COLD_BONGOS": return new Definition(QuestHelperQuest.COLD_WAR, "Make penguin bongos", "Current location",
				"Leave the penguin disguise and combine a mahogany plank with one piece of leather.", new WorldPoint(2670, 3988, 1));
			case "COLD_INSTRUMENTS": return new Definition(QuestHelperQuest.COLD_WAR, "Deliver the instruments", "Penguin outpost east room",
				"Bring the bongos and a cowbell to Ping or Pong while disguised.", new WorldPoint(2668, 10396, 0));
			case "COLD_CONTROLS": return new Definition(QuestHelperQuest.COLD_WAR, "Open the security doors", "Penguin outpost control booth",
				"When the guard is distracted, operate the panel near the large doors.", new WorldPoint(2668, 10410, 0));
			case "COLD_WAR_ROOM": return new Definition(QuestHelperQuest.COLD_WAR, "Investigate the war room", "Penguin outpost war room",
				"Walk into the war room in disguise. The guards will take the suit and put you in the Icelord cage.", new WorldPoint(2671, 10418, 0));
			case "COLD_ICELORDS": return new Definition(QuestHelperQuest.COLD_WAR, "Fight the Icelords", "Icelord cage",
				"Defeat enough level-51 Icelords for the west cage door to open. A return to the Iceberg after leaving can put you back in the cage.", new WorldPoint(2647, 10425, 0));
			case "COLD_ESCAPE": return new Definition(QuestHelperQuest.COLD_WAR, "Escape through the chasm", "Icelord cavern",
				"Leave through the cage door to the west, then use the chasm outside the cage.", new WorldPoint(2657, 10423, 0));
			case "COLD_FINISH": return new Definition(QuestHelperQuest.COLD_WAR, "Report the war plans to Larry", "Iceberg landing",
				"Speak to Larry after leaving the cavern to claim the quest reward.", new WorldPoint(2670, 3988, 1));
			case "CURSE_RING": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Reclaim a ring of visibility", "Rasolo, south of Baxtorian Falls",
				"Ask Rasolo for a replacement ring of visibility.", new WorldPoint(2531, 3420, 0));
			case "CURSE_AMULET": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Reclaim a Ghostspeak amulet", "Father Urhney’s hut, Lumbridge Swamp",
				"Ask Father Urhney for another Ghostspeak amulet.", new WorldPoint(3147, 3175, 0));
			case "CURSE_VALDEZ": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Hear Valdez’s story", "Glarial’s Tomb entrance",
				"Wear the visibility ring and a Ghostspeak item. Hear Valdez’s story and collect the robe top.", new WorldPoint(2556, 3445, 0));
			case "CURSE_RENNARD_SHIP": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Rennard at the Wilderness shipwreck", "Wilderness shipwreck near the Agility Course",
				"Find Rennard by the shipwreck and collect the gloves.", new WorldPoint(3019, 3946, 0));
			case "CURSE_RENNARD_BANDITS": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Rennard at the Wilderness Bandit Camp", "Wilderness Bandit Camp",
				"Speak to Rennard in the Wilderness camp and collect the gloves.", new WorldPoint(3031, 3703, 0));
			case "CURSE_RENNARD_DESERT": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Rennard at the desert Bandit Camp", "Kharidian Desert Bandit Camp",
				"Speak to Rennard in the desert camp and collect the gloves.", new WorldPoint(3163, 2981, 0));
			case "CURSE_KHARRIM_ALTAR": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Kharrim at the Chaos Temple", "Wilderness Chaos Temple",
				"Speak to Kharrim at the Chaos Temple and collect the boots.", new WorldPoint(2954, 3821, 0));
			case "CURSE_KHARRIM_GRAVEYARD": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Kharrim at the Graveyard of Shadows", "Wilderness Graveyard of Shadows",
				"Speak to Kharrim in the graveyard and collect the boots.", new WorldPoint(3160, 3670, 0));
			case "CURSE_KHARRIM_MAZE": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Kharrim in the Lava Maze", "Wilderness Lava Maze",
				"Bring a knife or another way to slash the webs. Speak to Kharrim and collect the boots.", new WorldPoint(3076, 3861, 0));
			case "CURSE_SAIL": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Travel to Entrana", "Port Sarim dock",
				"Take the free boat. Bring the Ghostspeak amulet and visibility ring. Store the ghostly robe top and other prohibited gear before boarding.", new WorldPoint(3045, 3236, 0));
			case "CURSE_LENNISSA_ENTRANA": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Lennissa on Entrana", "Entrana church",
				"Wear the Ghostspeak amulet and visibility ring. Speak to Lennissa and collect the robe bottom.", new WorldPoint(2846, 3349, 0));
			case "CURSE_LENNISSA_SARIM": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Lennissa in Port Sarim", "South Port Sarim dock",
				"Speak to Lennissa at the dock and collect the robe bottom.", new WorldPoint(3041, 3203, 0));
			case "CURSE_LENNISSA_GNOMES": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Lennissa near the Gnome Stronghold", "West Tree Gnome Stronghold",
				"Speak to Lennissa west of the stronghold and collect the robe bottom.", new WorldPoint(2396, 3476, 0));
			case "CURSE_RETURN": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Leave Entrana", "Entrana dock",
				"Take the boat to Port Sarim or use an available teleport.", new WorldPoint(2834, 3335, 0));
			case "CURSE_DHALAK_TOWER": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Dhalak at the Wizards’ Tower", "Wizards’ Tower ground floor",
				"Speak to Dhalak on the ground floor and collect the hood.", new WorldPoint(3109, 3163, 0));
			case "CURSE_DHALAK_MONASTERY": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Dhalak at the Edgeville Monastery", "Edgeville Monastery, upstairs",
				"Climb the monastery ladder with base Prayer 31. Speak to Dhalak and collect the hood.", new WorldPoint(3052, 3497, 1));
			case "CURSE_DHALAK_PARTY": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Dhalak at the Falador Party Room", "Falador Party Room, upstairs",
				"Go upstairs and speak to Dhalak to collect the hood.", new WorldPoint(3052, 3378, 1));
			case "CURSE_VIGGORA_CASTLE": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Viggora at the Rogues’ Castle", "Wilderness Rogues’ Castle, upstairs",
				"Find Viggora upstairs and collect the cloak.", new WorldPoint(3295, 3934, 1));
			case "CURSE_VIGGORA_SLAYER": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Viggora at the Slayer Tower", "Slayer Tower, upstairs",
				"Follow the stairs and speak to Viggora near the infernal mages to collect the cloak.", new WorldPoint(3447, 3547, 1));
			case "CURSE_VIGGORA_DUNGEON": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Meet Viggora in the Edgeville Dungeon", "Edgeville Wilderness Dungeon",
				"Enter via the Edgeville trapdoor. Speak to Viggora near the earth warriors and collect the cloak.", new WorldPoint(3121, 9995, 0));
			case "CURSE_RECLAIM": return new Definition(QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD, "Reclaim missing ghostly robes", "Valdez, outside Glarial’s Tomb",
				"Ask Valdez for the missing robe pieces, or retrieve stored pieces before making the trip.", new WorldPoint(2556, 3445, 0));
			case "COA_START": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Meet Elias at Uzer Oasis", "Uzer Oasis",
				"Speak to Elias about recovering and preserving Arrav’s heart.", CurseArravProgress.OASIS);
			case "COA_TOMB": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Enter the Uzer Mastaba", "Ruins of Uzer",
				"Enter the tomb with combat gear and space for the two keys.", CurseArravProgress.MASTABA);
			case "COA_NORTH_KEY": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Recover the key for the north lever", "Uzer Mastaba",
				"Search the skeleton in the southern cave for the first Mastaba key.", CurseArravProgress.MASTABA);
			case "COA_SOUTH_KEY": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Recover the key for the south lever", "Uzer Mastaba",
				"Search the skeleton east of the entrance for the second Mastaba key.", CurseArravProgress.MASTABA);
			case "COA_SOUTH_LEVER": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Unlock and pull the south lever", "Uzer Mastaba",
				"Search the odd markings, use the second key if needed and pull the south lever.", CurseArravProgress.MASTABA);
			case "COA_NORTH_LEVER": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Unlock and pull the north lever", "Uzer Mastaba",
				"Search the odd markings, use the first key if needed and pull the north lever.", CurseArravProgress.MASTABA);
			case "COA_GOLEM": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Defeat the Golem guard", "Uzer Mastaba",
				"Open the imposing doors and defeat the guardian. Use crush and step away when the screen shakes.", CurseArravProgress.MASTABA);
			case "COA_BASEMENT": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Enter the burial chamber approach", "Uzer Mastaba",
				"Take the stairs down beyond the Golem guard’s room.", CurseArravProgress.MASTABA);
			case "COA_TILES": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Cross and disable the floor puzzle", "Uzer Mastaba",
				"Follow the tile guide and pull the lever on the far side.", CurseArravProgress.MASTABA);
			case "COA_JAR": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Take the oil-filled canopic jar", "Uzer Mastaba",
				"Search the shelves in the burial chamber for the jar.", CurseArravProgress.MASTABA);
			case "COA_MURAL": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Inspect the mural about preserving the heart", "Uzer Mastaba",
				"Inspect the southern chamber’s mural for the recipe.", CurseArravProgress.MASTABA);
			case "COA_BERRIES": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Add three dwellberries to the jar", "Inventory",
				"Put three dwellberries into the jar of sacred oil.", null);
			case "COA_RING": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Add the ring of life to the jar", "Inventory",
				"Add the ring of life to the jar after the dwellberries.", null);
			case "COA_JAR_REPORT": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Show Elias the completed jar", "Uzer Oasis",
				"Return to Elias at the oasis with the filled canopic jar.", CurseArravProgress.OASIS);
			case "COA_TROLLHEIM": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Enter the cave north-west of Trollheim", "Trollheim",
				"Bring a usable pickaxe and follow the cave towards the north-west crevasse.", CurseArravProgress.TROLLHEIM);
			case "COA_RUBBLE_ONE": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Clear the first section of Trollweiss rubble", "Trollweiss tunnels",
				"Follow the first rubble puzzle towards the fort.", CurseArravProgress.TROLLHEIM);
			case "COA_RUBBLE_TWO": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Clear the second section of Trollweiss rubble", "Trollweiss tunnels",
				"Follow the next rubble puzzle and clear rocks from the necessary sides.", CurseArravProgress.TROLLHEIM);
			case "COA_RUBBLE_THREE": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Clear the third section of Trollweiss rubble", "Trollweiss tunnels",
				"Continue through the third rubble puzzle.", CurseArravProgress.TROLLHEIM);
			case "COA_RUBBLE_FOUR": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Clear the final section of Trollweiss rubble", "Trollweiss tunnels",
				"Clear the remaining rubble to reach the basement stairs.", CurseArravProgress.TROLLHEIM);
			case "COA_FORT": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Climb into Zemouregal’s Fort", "Trollweiss tunnels",
				"Take the stairs from the basement room with the red floor.", CurseArravProgress.TROLLHEIM);
			case "COA_ARRAV": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Talk to Arrav in the fort", "Zemouregal’s Fort",
				"Finish speaking to Arrav about his heart and the tapestry.", CurseArravProgress.TROLLHEIM);
			case "COA_TAPESTRY": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Find the base plans and key", "Zemouregal’s Fort",
				"Search the tapestry in the eastern room.", CurseArravProgress.TROLLHEIM);
			case "COA_RECOVER_PLANS": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Recover the missing plans or base key", "Zemouregal’s Fort",
				"Return through the Trollweiss tunnels and search the tapestry again.", CurseArravProgress.TROLLHEIM);
			case "COA_PLANS": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Interpret the base plans with Elias", "Uzer Oasis",
				"Show Elias the plans and keep the base key for the heist.", CurseArravProgress.OASIS);
			case "COA_BASE": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Meet Elias outside Zemouregal’s base", "Trapdoor north-east of Varrock",
				"Bring insulated boots, a crossbow and a mith grapple. Ask Elias to start the heist.", CurseArravProgress.BASE);
			case "COA_RECOVER_JAR": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Ask Elias for a replacement jar", "Trapdoor north-east of Varrock",
				"Ask Elias to replace the filled canopic jar before returning to the vault.", CurseArravProgress.BASE);
			case "COA_BASE_KEY": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Open the entrance to the kitchen wing", "Zemouregal’s base",
				"Follow the base gates and use the key on the locked door.", CurseArravProgress.BASE);
			case "COA_SEWER": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Cross the electrically trapped sewer", "Zemouregal’s base",
				"Wear insulated boots and take the sewer from the kitchen to the storage area.", CurseArravProgress.BASE);
			case "COA_CODE_KEY": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Recover the code key from storage", "Zemouregal’s base",
				"Search the storage-room chest for the code key.", CurseArravProgress.BASE);
			case "COA_STRIPS": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Collect the decoder strips", "Zemouregal’s base",
				"Search the table for the decoder strips.", CurseArravProgress.BASE);
			case "COA_DECODER": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Open the metal vault door", "Zemouregal’s base",
				"Use the code key and decoder strips to open the vault.", CurseArravProgress.BASE);
			case "COA_GRAPPLE": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Grapple across the fire traps", "Zemouregal’s vault",
				"Equip a compatible crossbow and the mith grapple. Use the pipe above the traps.", CurseArravProgress.BASE);
			case "COA_HEART": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Attempt to take Arrav’s heart", "Zemouregal’s vault",
				"Check combat supplies and an emergency teleport, then approach the pedestal.", CurseArravProgress.BASE);
			case "COA_FIGHT": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Defeat Arrav", "Zemouregal’s vault",
				"Pray against melee, move out of the thrown axe’s path, and kill the toxic zombies before they reach you.", CurseArravProgress.BASE);
			case "COA_VICTORY": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Finish the scene after defeating Arrav", "Zemouregal’s vault",
				"Continue the dialogue and let Elias take you back to Uzer Oasis.", CurseArravProgress.BASE);
			case "COA_FINISH": return new Definition(QuestHelperQuest.THE_CURSE_OF_ARRAV, "Finish speaking to Elias", "Uzer Oasis",
				"Speak to Elias after the return from the vault.", CurseArravProgress.OASIS);
			case "CHOMPY_START": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Ask Rantz about his hunt", "Feldip Hills",
				"Speak to Rantz.", new WorldPoint(2631, 2982, 0));
			case "CHOMPY_ARROWS": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Give Rantz six ogre arrows", "Feldip Hills",
				"Make the six arrows yourself after speaking to Rantz. Make a few extra for the hunt.", new WorldPoint(2631, 2982, 0));
			case "CHOMPY_QUESTIONS": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Ask Rantz about the hunt", "Feldip Hills",
				"Ask Rantz all the questions about bait and the hunt.", new WorldPoint(2631, 2982, 0));
			case "CHOMPY_BELLOWS": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Collect the ogre bellows", "Rantz's cave",
				"Search the chest in the cave for bellows.", new WorldPoint(2630, 2999, 0));
			case "CHOMPY_BAIT": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Inflate some toads", "Feldip swamp",
				"Fill the bellows at the swamp, inflate toads and take them to Rantz.", new WorldPoint(2602, 2967, 0));
			case "CHOMPY_LURE": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Bait the clearing", "Feldip Hills clearing",
				"Drop a bloated toad and wait for a chompy. Replace the bait if it despawns.", new WorldPoint(2635, 2967, 0));
			case "CHOMPY_BOW": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Get the ogre bow from Rantz", "Feldip Hills",
				"Speak to Rantz after he tries the first shot.", new WorldPoint(2631, 2982, 0));
			case "CHOMPY_HUNT": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Hunt and pluck a chompy", "Feldip Hills clearing",
				"Use the ogre bow and spare ogre arrows. Pluck the bird and take the raw chompy.", new WorldPoint(2635, 2967, 0));
			case "CHOMPY_SEASON": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Find the three requested seasonings", "Rantz's cave",
				"Take the raw chompy to Rantz, then ask Rantz, Fycie and Bugs what ingredients they want.", new WorldPoint(2631, 2982, 0));
			case "CHOMPY_COOK": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Cook the seasoned chompy", "Rantz's spit-roast",
				"With all three requested ingredients in your backpack, cook the raw chompy on Rantz's spit-roast.", new WorldPoint(2631, 2990, 0));
			case "CHOMPY_FINISH": return new Definition(QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING, "Give Rantz the seasoned chompy", "Feldip Hills",
				"Hand the cooked bird to Rantz.", new WorldPoint(2631, 2982, 0));
			case "CANNON_START": return new Definition(QuestHelperQuest.DWARF_CANNON, "Meet Captain Lawgof", "Coal Trucks outpost",
				"Talk to Captain Lawgof and accept the railings.", new WorldPoint(2567, 3460, 0));
			case "CANNON_FENCE": return new Definition(QuestHelperQuest.DWARF_CANNON, "Repair the damaged railings", "Coal Trucks outpost",
				"Inspect each remaining damaged railing with a hammer and a replacement railing in your inventory.", new WorldPoint(2567, 3460, 0));
			case "CANNON_REPORT_FENCE": return new Definition(QuestHelperQuest.DWARF_CANNON, "Report the fence repairs", "Coal Trucks outpost",
				"Tell Captain Lawgof that all six railings are repaired.", new WorldPoint(2567, 3460, 0));
			case "CANNON_TOWER": return new Definition(QuestHelperQuest.DWARF_CANNON, "Recover the dwarf’s remains", "Watchtower south of the outpost",
				"Climb both ladders and collect the dwarf’s remains.", new WorldPoint(2570, 3441, 0));
			case "CANNON_REMAINS": return new Definition(QuestHelperQuest.DWARF_CANNON, "Return the dwarf’s remains", "Coal Trucks outpost",
				"Bring the dwarf’s remains to Captain Lawgof.", new WorldPoint(2567, 3460, 0));
			case "CANNON_CAVE": return new Definition(QuestHelperQuest.DWARF_CANNON, "Find Lollk in the Goblin Cave", "Fishing Guild Goblin Cave entrance",
				"Enter the cave and search the crate in the north-west chamber for Lollk.", new WorldPoint(2622, 3392, 0));
			case "CANNON_TOOLKIT": return new Definition(QuestHelperQuest.DWARF_CANNON, "Report Lollk’s rescue", "Coal Trucks outpost",
				"Leave the cave and talk to Captain Lawgof for a toolkit.", new WorldPoint(2567, 3460, 0));
			case "CANNON_REPAIR": return new Definition(QuestHelperQuest.DWARF_CANNON, "Repair the multicannon", "Coal Trucks outpost",
				"Use the toolkit on the cannon. Use the hook on the spring, pliers on the safety switch and toothed tool on the gear.", new WorldPoint(2563, 3462, 0));
			case "CANNON_REPORT": return new Definition(QuestHelperQuest.DWARF_CANNON, "Report the cannon repair", "Coal Trucks outpost",
				"Finish the conversation with Captain Lawgof about the repaired cannon.", new WorldPoint(2567, 3460, 0));
			case "CANNON_NULODION": return new Definition(QuestHelperQuest.DWARF_CANNON, "Collect Nulodion’s notes and mould", "Black Guard camp",
				"Speak to Nulodion in the western building at the Dwarven Mine camp south of Ice Mountain.", new WorldPoint(3012, 3453, 0));
			case "CANNON_FINISH": return new Definition(QuestHelperQuest.DWARF_CANNON, "Deliver Nulodion’s notes and mould", "Coal Trucks outpost",
				"Return both items to Captain Lawgof to unlock the multicannon and cannonball smithing.", new WorldPoint(2567, 3460, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsD(String name)
	{
		if (name.startsWith("DT2_")) return desertTreasureTwo(name);
		switch (name)
		{
			case "DEV_START": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Speak to the hooded monk", "West of Paterdomus",
				"Ask what he needs to make the weapon.", new WorldPoint(3406, 3494, 0));
			case "DEV_BLADE": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Grind the mithril sword", "Doric’s whetstone",
				"Use an unnoted mithril two-handed sword on Doric’s whetstone.", new WorldPoint(2953, 3452, 0));
			case "DEV_STRING": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "String the slender blade", "At your current location",
				"Attach a bow string or use a bow string spool.", new WorldPoint(2953, 3452, 0));
			case "DEV_WEAPON": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Deliver the bow-sword", "West of Paterdomus",
				"Give the bow-sword to the monk and take the orb.", new WorldPoint(3406, 3494, 0));
			case "DEV_ORB": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Recover the missing orb", "West of Paterdomus",
				"Ask the monk for a replacement orb.", new WorldPoint(3406, 3494, 0));
			case "DEV_POUCH": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Source a large essence pouch", "Mage of Zamorak, Wilderness",
				"Collect smaller pouches first, then obtain a large pouch from Abyssal creatures.", new WorldPoint(3106, 3556, 0));
			case "DEV_GUARDIAN": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Search for a large essence pouch", "Guardians of the Rift",
				"Enter the Temple of the Eye via the Wizards’ Tower basement. Play Guardians of the Rift and search the Rewards Guardian.", new WorldPoint(3103, 3162, 0));
			case "DEV_REPAIR": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Repair the essence pouch", "Dark mage, Abyss",
				"Ask the dark mage to repair the pouch in the Abyss. NPC Contact is an alternative if available.", new WorldPoint(3039, 4835, 0));
			case "DEV_ILLUMINATE": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Protect the orb in an essence pouch", "At your current location",
				"Use the orb on a working large or colossal essence pouch. Prepare your Entrana loadout before this step.", new WorldPoint(3406, 3494, 0));
			case "DEV_ABYSS": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Teleport into the Abyss", "Mage of Zamorak, Wilderness",
				"Use the mage’s teleport north of Edgeville. Prepare for Wilderness and Abyss enemies.", new WorldPoint(3106, 3556, 0));
			case "DEV_RIFT": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Enter the Law Rift", "Abyss, inner ring",
				"Pass an obstacle to reach the inner ring, then enter the Law Rift.", new WorldPoint(3049, 4839, 0));
			case "DEV_EXIT": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Leave the Law Altar", "Law Altar portal",
				"Take the surface portal to Entrana.", new WorldPoint(2464, 4817, 0));
			case "DEV_ALTAR": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Place the illuminated pouch", "Entrana church",
				"Use the illuminated pouch on the altar, watch the ceremony, then speak to the High Priest. If the ceremony is over, sail from Port Sarim and speak to him.", new WorldPoint(2853, 3349, 0));
			case "DEV_LEAVE": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Return to Port Sarim", "Entrana dock",
				"Take the boat back to Port Sarim.", new WorldPoint(2834, 3335, 0));
			case "DEV_BODY": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Search the dead monk", "West of Paterdomus",
				"Search the monk’s body and return to the High Priest.", new WorldPoint(3406, 3494, 0));
			case "DEV_SAIL": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Take the boat to Entrana", "Port Sarim dock",
				"Travel with the Monks of Entrana. Stow prohibited weapons and armour before boarding.", new WorldPoint(3045, 3236, 0));
			case "DEV_PRIEST": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Report to the High Priest", "Entrana church",
				"Speak to the High Priest about what happened at Paterdomus.", new WorldPoint(2851, 3349, 0));
			case "DEV_RETURN": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Return for Sir Tiffy’s report", "Entrana dock",
				"Take the boat to Port Sarim or use an available teleport to Falador.", new WorldPoint(2834, 3335, 0));
			case "DEV_FINISH": return new Definition(QuestHelperQuest.DEVIOUS_MINDS, "Report to Sir Tiffy", "Falador Park",
				"Choose Devious Minds when talking to Sir Tiffy Cashien.", new WorldPoint(2997, 3373, 0));
			case "DT1_START": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Speak to the archaeologist", "Bedabin Camp",
				"Accept Asgarnia Smith’s request and take the etchings.", new WorldPoint(3177, 3043, 0));
			case "DT1_ETCHINGS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Replace the etchings", "Bedabin Camp",
				"Ask Asgarnia Smith for another copy of the etchings.", new WorldPoint(3177, 3043, 0));
			case "DT1_EXPERT": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Translate the etchings", "Exam Centre",
				"Give Terry Balando the etchings. Speak to him again to get the translation.", new WorldPoint(3359, 3334, 0));
			case "DT1_TRANSLATION": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Deliver the translation", "Bedabin Camp",
				"Give the translation to Asgarnia Smith and agree to help.", new WorldPoint(3177, 3043, 0));
			case "DT1_TAVERN": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Question the Bandit Camp bartender", "Bandit Camp tavern",
				"Remove god-aligned equipment, buy the 650-coin drink and ask about the diamonds.", new WorldPoint(3159, 2978, 0));
			case "DT1_EBLIS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Speak to Eblis", "Bandit Camp",
				"Ask Eblis what he needs to make the mirrors.", new WorldPoint(3184, 2989, 0));
			case "DT1_MATERIALS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Bring Eblis the remaining materials", "Bandit Camp",
				"Hand in the outstanding items. Logs, steel bars and glass can be noted.", new WorldPoint(3184, 2989, 0));
			case "DT1_MIRRORS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Meet Eblis at the mirrors", "South-east of Bandit Camp",
				"Ask Eblis about the four diamond locations.", new WorldPoint(3214, 2954, 0));
			case "DT1_SMOKE_ENTRY": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Enter the Smoke Dungeon", "Smoky Well, west of Pollnivneach",
				"Wear a suitable mask before descending. Bring a tinderbox if the gate still needs opening.", new WorldPoint(3310, 2962, 0));
			case "DT1_SMOKE_SPELLBOOK": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Switch to the standard spellbook", "Available spellbook altar",
				"Switch to the standard spellbook to cast water spells without an equipped weapon.", null);
			case "DT1_SMOKE_NE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Light the north-east torch", "Smoke Dungeon",
				"Light the torch at Firemaking 50 and continue before the torches go out.", new WorldPoint(3323, 9398, 0));
			case "DT1_SMOKE_SE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Light the south-east torch", "Smoke Dungeon",
				"Light the next torch while the others are still burning.", new WorldPoint(3321, 9355, 0));
			case "DT1_SMOKE_NW": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Light the north-west torch", "Smoke Dungeon",
				"Keep enough run energy to reach the remaining torch and chest in time.", new WorldPoint(3207, 9395, 0));
			case "DT1_SMOKE_SW": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Light the south-west torch", "Smoke Dungeon",
				"Light the south-west torch and head straight to the chest.", new WorldPoint(3204, 9350, 0));
			case "DT1_SMOKE_KEY": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Take the warm key", "Smoke Dungeon chest",
				"Search the central chest for the key. On the first visit, open it while all four torches are lit.", new WorldPoint(3248, 9364, 0));
			case "DT1_SMOKE_GATE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Open Fareed’s gate", "Smoke Dungeon east gate",
				"Use the warm key if needed, then enter the chamber.", new WorldPoint(3305, 9376, 0));
			case "DT1_SMOKE_FIGHT": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Defeat Fareed", "Smoke Dungeon, Fareed’s chamber",
				"Manually cast water spells without a weapon, or wear ice gloves to keep an equipped weapon.", new WorldPoint(3315, 9375, 0));
			case "DT1_SMOKE_RECOVER": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Recover the smoke diamond", "Smoke Dungeon, Fareed’s chamber",
				"Return through the gate and pick up the replacement in the chamber.", new WorldPoint(3315, 9375, 0));
			case "DT1_SHADOW_RASOLO": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Ask Rasolo about the shadow diamond", "South of Baxtorian Falls",
				"Agree to retrieve the gilded cross in exchange for the ring of visibility.", new WorldPoint(2531, 3420, 0));
			case "DT1_SHADOW_CROSS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Recover the gilded cross", "Bandit Camp secure chest",
				"Use lockpicks at base Thieving 53. If the chest was opened earlier, search it for the cross.", new WorldPoint(3169, 2967, 0));
			case "DT1_SHADOW_RING": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Take the cross to Rasolo", "South of Baxtorian Falls",
				"Give Rasolo the gilded cross for the ring of visibility.", new WorldPoint(2531, 3420, 0));
			case "DT1_SHADOW_REPLACE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Replace the ring of visibility", "South of Baxtorian Falls",
				"Ask Rasolo for another ring.", new WorldPoint(2531, 3420, 0));
			case "DT1_SHADOW_ENTER": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Enter the Shadow Dungeon", "East of Rasolo",
				"Equip the ring of visibility and climb down the hidden ladder.", new WorldPoint(2547, 3421, 0));
			case "DT1_SHADOW_FIGHT": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Defeat both forms of Damis", "Shadow Dungeon east room",
				"Prepare for the second form’s prayer drain and leave a slot for the diamond.", new WorldPoint(2745, 5115, 0));
			case "DT1_SHADOW_RECOVER": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Pick up the shadow diamond", "Shadow Dungeon east room",
				"Collect the diamond from the floor where Damis fell.", new WorldPoint(2745, 5115, 0));
			case "DT1_BLOOD_MALAK": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Ask Malak how to reach Dessous", "Canifis pub",
				"Ask about the blood diamond and how to summon Dessous.", new WorldPoint(3496, 3479, 0));
			case "DT1_BLOOD_SEWER": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Enter the Draynor sewers", "Draynor Village",
				"Bring a silver bar to the trapdoor near the bank.", new WorldPoint(3084, 3272, 0));
			case "DT1_BLOOD_POT": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Have Ruantun make a silver pot", "Draynor sewers",
				"Give Ruantun the silver bar.", new WorldPoint(3112, 9690, 0));
			case "DT1_BLOOD_SAIL": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Take the boat to Entrana", "Port Sarim monks’ dock",
				"Store restricted equipment before boarding the free boat with the silver pot.", new WorldPoint(3047, 3236, 0));
			case "DT1_BLOOD_BLESS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Have the silver pot blessed", "Entrana church",
				"Give the pot to the High Priest of Entrana to bless.", new WorldPoint(2851, 3350, 0));
			case "DT1_BLOOD_RETURN": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Leave Entrana with the blessed pot", "Entrana dock",
				"Take the free boat back to Port Sarim or use an available teleport.", new WorldPoint(2833, 3335, 0));
			case "DT1_BLOOD_FILL": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Bring the blessed pot to Malak", "Canifis pub",
				"Have Malak fill the blessed pot. Leave enough Hitpoints for his bite.", new WorldPoint(3496, 3479, 0));
			case "DT1_BLOOD_GARLIC": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Add crushed garlic", "Inventory",
				"Crush garlic with a pestle and mortar before adding it to the blood-filled pot.", null);
			case "DT1_BLOOD_SPICE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Add spice", "Inventory",
				"Add spice to the blood-filled pot to complete the mix.", null);
			case "DT1_BLOOD_FIGHT": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Summon and defeat Dessous", "Morytania graveyard",
				"If Dessous has not appeared, use the prepared pot on the tomb. Stay close enough to keep the encounter active.", new WorldPoint(3570, 3402, 0));
			case "DT1_BLOOD_CLAIM": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Claim the blood diamond from Malak", "Canifis pub",
				"Report Dessous’s defeat and take or replace the blood diamond.", new WorldPoint(3496, 3479, 0));
			case "DT1_ICE_BOOTS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Make spiked boots", "Dunstan, Burthorpe",
				"Take Dunstan climbing boots and an iron bar.", new WorldPoint(2925, 3561, 0));
			case "DT1_ICE_CHILD": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Speak to the troll child", "North of Trollheim",
				"Give the child a sweet treat and ask how to help the parents.", new WorldPoint(2835, 3740, 0));
			case "DT1_ICE_ENTRY": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Enter the ice gate", "North of Trollheim",
				"Bring food, restores and gear for the trolls and Kamil. The area drains stats and run energy.", new WorldPoint(2838, 3740, 0));
			case "DT1_ICE_TROLLS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Defeat the remaining ice trolls", "Ice path approach",
				"Kill enough ice trolls to reach five total and open the eastern passage.", new WorldPoint(2854, 3733, 0));
			case "DT1_ICE_CAVE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Continue through the trolls’ cave", "Ice path approach",
				"Enter the eastern cave once the five trolls are defeated.", new WorldPoint(2869, 3719, 0));
			case "DT1_ICE_KAMIL": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Defeat Kamil", "Ice path",
				"Prepare for the stat drain. Bring fire spells or another compatible attack style.", new WorldPoint(2863, 3757, 0));
			case "DT1_ICE_LEDGE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Climb the ice ledge", "Ice path ledge",
				"Equip spiked boots and climb to the upper path.", new WorldPoint(2837, 3804, 0));
			case "DT1_ICE_BRIDGE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Cross to the frozen parents", "Upper ice path",
				"Go through the upper gate and follow the path to the parents.", new WorldPoint(2854, 3811, 1));
			case "DT1_ICE_BLOCKS": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Free the troll parents", "Ice bridge",
				"Break the remaining ice and speak to the parents.", new WorldPoint(2826, 3810, 2));
			case "DT1_ICE_RECOVER": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Recover the ice diamond", "Troll child, north of Trollheim",
				"Ask the troll child for a replacement after freeing the parents.", new WorldPoint(2835, 3740, 0));
			case "DT1_PLACE_BLOOD": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Place the blood diamond", "Ancient Pyramid, north-west obelisk",
				"Take the blood diamond to its obelisk at base Magic 50.", new WorldPoint(3221, 2910, 0));
			case "DT1_PLACE_SMOKE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Place the smoke diamond", "Ancient Pyramid, north-east obelisk",
				"Take the smoke diamond to its obelisk at base Magic 50.", new WorldPoint(3245, 2910, 0));
			case "DT1_PLACE_ICE": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Place the ice diamond", "Ancient Pyramid, south-east obelisk",
				"Take the ice diamond to its obelisk at base Magic 50.", new WorldPoint(3245, 2886, 0));
			case "DT1_PLACE_SHADOW": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Place the shadow diamond", "Ancient Pyramid, south-west obelisk",
				"Take the shadow diamond to its obelisk at base Magic 50.", new WorldPoint(3221, 2886, 0));
			case "DT1_PYRAMID": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Enter the Ancient Pyramid", "Ancient Pyramid summit",
				"Bring food, antipoison and run restoration. Enter after placing all four diamonds.", new WorldPoint(3233, 2897, 0));
			case "DT1_PYRAMID_1": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Descend the first pyramid floor", "Ancient Pyramid, floor 1",
				"Follow the guide to the next ladder. If a trap ejects you, re-enter at the summit.", new WorldPoint(2909, 4964, 3));
			case "DT1_PYRAMID_2": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Descend the second pyramid floor", "Ancient Pyramid, floor 2",
				"Follow the guide to the next ladder.", new WorldPoint(2846, 4973, 2));
			case "DT1_PYRAMID_3": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Descend the third pyramid floor", "Ancient Pyramid, floor 3",
				"Follow the guide to the next ladder.", new WorldPoint(2784, 4941, 1));
			case "DT1_PYRAMID_DOOR": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Enter Azzanadra’s chamber", "Ancient Pyramid, lower floor",
				"Follow the passage to the central chamber.", new WorldPoint(3234, 9324, 0));
			case "DT1_FINISH": return new Definition(QuestHelperQuest.DESERT_TREASURE, "Speak to Azzanadra", "Ancient Pyramid, central chamber",
				"Complete the quest and unlock Ancient Magicks.", new WorldPoint(3232, 9317, 0));
			case "DOV_START": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Meet Elias White", "Jolly Boar Inn",
				"Talk to Elias and agree to follow the trail.", DefenderProgress.INN);
			case "DOV_FOLLOWER": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Rejoin Elias White", "Jolly Boar Inn",
				"Speak to Elias to resume the trail with him following you.", DefenderProgress.INN);
			case "DOV_PLANT": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Inspect the first plant", "North of the Jolly Boar Inn",
				"Inspect the plant north of the inn with Elias.", new WorldPoint(3280, 3516, 0));
			case "DOV_ROCK": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Inspect the small rocks", "Trail west of the inn",
				"Follow the trail west to the rocks.", new WorldPoint(3260, 3514, 0));
			case "DOV_SOUTH_PLANT": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Inspect the plant south of the inn", "Trail south of the inn",
				"Follow the trail south and inspect the plant.", new WorldPoint(3269, 3480, 0));
			case "DOV_KEY": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Search the spiny bush for the key", "Trail near the Saradomin statue",
				"Search the spiny bush for the grubby key.", new WorldPoint(3293, 3463, 0));
			case "DOV_BUSH": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Inspect the bush by the Silvarea gate", "Silvarea gate",
				"Search the bush by the eastern gate.", new WorldPoint(3325, 3470, 0));
			case "DOV_NORTH_BUSH": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Inspect the last bush", "Trail north-east of Varrock",
				"Inspect the small bush and follow the trail north.", new WorldPoint(3349, 3495, 0));
			case "DOV_ENTER": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Enter Zemouregal’s base", "Trapdoor north-east of Varrock",
				"Use the trapdoor and talk to Elias inside the base.", DefenderProgress.TRAPDOOR);
			case "DOV_BALCONY": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Look over the first balcony", "Zemouregal’s base",
				"Follow Elias to the balcony and watch the conversation below.", DefenderProgress.TRAPDOOR);
			case "DOV_BOTTLES_ONE": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Collect empty bottles for the first gate", "Zemouregal’s base",
				"Collect enough bottles to hold three portions of mist.", DefenderProgress.TRAPDOOR);
			case "DOV_MIST_ONE": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Fill bottles for the first gate", "Zemouregal’s base",
				"Defeat armoured zombies and collect enough of their red mist for three full bottles.", DefenderProgress.TRAPDOOR);
			case "DOV_GATE_ONE": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Open the first gate and meet Arrav", "Zemouregal’s base",
				"Use the three full bottles at the first gate and finish the Arrav scene.", DefenderProgress.TRAPDOOR);
			case "DOV_BOTTLES_TWO": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Collect empty bottles for the second gate", "Zemouregal’s base",
				"Collect only the bottles needed for the second gate.", DefenderProgress.TRAPDOOR);
			case "DOV_MIST_TWO": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Fill bottles for the second gate", "Zemouregal’s base",
				"Refill the bottles with red mist from the remaining armoured zombies.", DefenderProgress.TRAPDOOR);
			case "DOV_GATE_TWO": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Open the second gate", "Zemouregal’s base",
				"Use three full bottles to pass through the second gate.", DefenderProgress.TRAPDOOR);
			case "DOV_ARMY": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Look over the second balcony", "Zemouregal’s base",
				"Look across the chamber and finish the scene before reporting back.", DefenderProgress.TRAPDOOR);
			case "DOV_REPORT": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Report to Elias at Varrock Palace", "Varrock Palace",
				"Tell Elias what you saw at the base.", new WorldPoint(3208, 3475, 0));
			case "DOV_ROVIN": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Talk to Captain Rovin about the shield", "Varrock Palace north-west tower",
				"Climb two flights of stairs and speak to Captain Rovin.", DefenderProgress.ROVIN);
			case "DOV_RAMARNO": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Ask Ramarno about the shield", "Ruins of Camdozaal",
				"Find Ramarno at the Sacred Forge or near the Camdozaal entrance.", DefenderProgress.CAMDOZAAL_ENTRANCE);
			case "DOV_MINE": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Mine one barronite deposit", "Ruins of Camdozaal",
				"Mine barronite rock west of the forge until you have a deposit. The barrel supplies a bronze pickaxe.", DefenderProgress.CAMDOZAAL_ENTRANCE);
			case "DOV_CORE": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Obtain a chaos core", "Ruins of Camdozaal",
				"Defeat chaos golems in the eastern cavern until one drops a chaos core.", DefenderProgress.CAMDOZAAL_ENTRANCE);
			case "DOV_IMBUE": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Combine the chaos core and barronite deposit", "Inventory",
				"Use the chaos core on the barronite deposit to imbue it.", null);
			case "DOV_FORGE": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Use imbued barronite at the Sacred Forge", "Ruins of Camdozaal",
				"Use the imbued barronite on the forge and finish the Dream Theatre scene.", DefenderProgress.CAMDOZAAL_ENTRANCE);
			case "DOV_INVASION": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Find Captain Rovin during the invasion", "Varrock Palace north-west tower",
				"Enter the palace and use the north-west stairs to collect the Shield of Arrav from Rovin.", DefenderProgress.ROVIN);
			case "DOV_SHIELD": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Recover the Shield of Arrav from Rovin", "Varrock Palace north-west tower",
				"Return to Captain Rovin for a replacement shield before continuing.", DefenderProgress.ROVIN);
			case "DOV_RELDO": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Talk to Reldo about the elders", "Varrock Palace library",
				"Go downstairs to the library and ask Reldo about the founding elders.", DefenderProgress.LIBRARY);
			case "DOV_SCROLLS": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Find the list of elders", "Varrock Palace library",
				"Search the loose scrolls near the overturned table in the north-east library.", DefenderProgress.LIBRARY);
			case "DOV_LIST": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Read the list of elders", "Inventory",
				"Read the list recovered from the scrolls.", null);
			case "DOV_CENSUS": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Read the Varrock Census", "Varrock Palace library",
				"Read the census beside the scrolls.", DefenderProgress.LIBRARY);
			case "DOV_ROALD": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Ask King Roald about the elders", "Varrock Palace throne room",
				"Finish the conversation so the interview is recorded.", new WorldPoint(3221, 3473, 0));
			case "DOV_AEONISIG": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Ask Aeonisig Raispher about the elders", "Varrock Palace throne room",
				"Finish the conversation so the interview is recorded.", new WorldPoint(3221, 3473, 0));
			case "DOV_PRYSIN": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Ask Sir Prysin about the elders", "Varrock Palace south-west wing",
				"Finish the conversation so the interview is recorded.", new WorldPoint(3203, 3472, 0));
			case "DOV_ROMEO": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Ask Romeo about the elders", "Varrock Square",
				"Finish the conversation so the interview is recorded.", new WorldPoint(3211, 3422, 0));
			case "DOV_HORVIK": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Ask Horvik about the elders", "Varrock armour shop",
				"Finish the conversation so the interview is recorded.", new WorldPoint(3229, 3436, 0));
			case "DOV_HALEN": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Ask Curator Haig Halen about the elders", "Varrock Museum",
				"Finish the conversation so the interview is recorded.", new WorldPoint(3257, 3448, 0));
			case "DOV_DIM": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Take the Shield of Arrav to Dimintheis", "South-east Varrock",
				"Find Dimintheis in the gated area and hand him the Shield of Arrav.", new WorldPoint(3280, 3404, 0));
			case "DOV_FINISH": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Finish the report to Captain Rovin", "Varrock Palace north-west tower",
				"Finish the closing conversation to complete Defender of Varrock.", DefenderProgress.ROVIN);
			case "DOV_DREAM": return new Definition(QuestHelperQuest.DEFENDER_OF_VARROCK, "Finish the Dream Theatre scene", "Dream Theatre",
				"Continue the scene with Arrav and Zemouregal.", null);
			case "DIG_AT_BOB": return new Definition(QuestHelperQuest.X_MARKS_THE_SPOT, "Dig · Bob's Brilliant Axes", "Lumbridge",
				"Bring a spade to the dig spot behind Bob's shop.", new WorldPoint(3230, 3209, 0));
			case "DIG_AT_CASTLE": return new Definition(QuestHelperQuest.X_MARKS_THE_SPOT, "Dig · Castle kitchen", "Lumbridge Castle",
				"Dig behind the castle kitchen.", new WorldPoint(3203, 3212, 0));
			case "DIG_AT_JAIL": return new Definition(QuestHelperQuest.X_MARKS_THE_SPOT, "Dig · Draynor jail", "East Draynor",
				"Dig north-west of the jail by the wheat field.", new WorldPoint(3109, 3264, 0));
			case "DIG_AT_MARKET": return new Definition(QuestHelperQuest.X_MARKS_THE_SPOT, "Dig · Draynor market", "Draynor pig pen",
				"Dig in the pig pen to recover the casket.", new WorldPoint(3078, 3259, 0));
			case "DEPTHS_START": return new Definition(QuestHelperQuest.THE_DEPTHS_OF_DESPAIR, "Depths · Ask about Artur", "Hosidius",
				"Talk to Lord Kandur and ask Chef Olivia about Artur.", new WorldPoint(1782, 3572, 0));
			case "DEPTHS_BOOK": return new Definition(QuestHelperQuest.THE_DEPTHS_OF_DESPAIR, "Depths · Read the Envoy", "Arceuus Library",
				"Ask Galana for help locating Varlamore Envoy and read it before leaving.", new WorldPoint(1649, 3824, 0));
			case "DEPTHS_CAVE": return new Definition(QuestHelperQuest.THE_DEPTHS_OF_DESPAIR, "Depths · Recover the Accord", "Crabclaw Caves",
				"Find Artur, defeat the Sand Snake and take the original Accord from the chest.", new WorldPoint(1645, 3450, 0));
			case "DEPTHS_RETURN": return new Definition(QuestHelperQuest.THE_DEPTHS_OF_DESPAIR, "Depths · Deliver the Accord", "Hosidius",
				"Take the original Royal Accord of Twill to Lord Kandur.", new WorldPoint(1782, 3572, 0));
			case "DIV_START": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Start the investigation", "Kourend Castle",
				"Meet Martin Holt and Commander Fullore.", new WorldPoint(1664, 3670, 0));
			case "DIV_SEARCH_HOME": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Search Hughes's home", "Kingstown",
				"Find and read the receipt, question Tomas Lawry and follow the search in Hughes's house.", new WorldPoint(1676, 3680, 0));
			case "DIV_FUGGY": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Identify Hughes's ship", "The Deeper Lode",
				"Ask Fuggy where to find the ship.", new WorldPoint(1569, 3758, 0));
			case "DIV_JUDGE": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Board the ship", "Port Piscarilius docks",
				"Meet Cabin Boy Herbert and bring melee gear for the Judge of Yama. The scene returns you to Kourend Castle.", new WorldPoint(1826, 3691, 0));
			case "DIV_JUDGE_REPORT": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Report the attack", "Kourend Castle",
				"Speak to Fullore and report back to Martin Holt.", new WorldPoint(1614, 3668, 0));
			case "DIV_DIARY": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Find Rose's diary", "Arceuus Library",
				"Ask Archeio to take you to the archive. Get the bluish key from Istoria and open the diary case.", new WorldPoint(1625, 3808, 0));
			case "DIV_READ_DIARY": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Take the diary to Martin", "Kingstown",
				"Bring Rose's diary and follow the dialogue about her first note.", new WorldPoint(1664, 3670, 0));
			case "DIV_FORTHOS": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Investigate the Forthos panel", "Forthos Ruins",
				"Bring an axe for the vines, solve the panel and read Rose's next note.", new WorldPoint(1673, 3580, 0));
			case "DIV_ICE": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Explore the Settlement Ruins", "Settlement Ruins",
				"Bring gear for the assassin and a standard spellbook Fire Bolt cast for the ice.", new WorldPoint(1545, 3895, 0));
			case "DIV_STATUES": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Investigate the statue panel", "Legless Faun",
				"Meet Martin Holt and solve the statue puzzle.", new WorldPoint(1775, 3681, 0));
			case "DIV_SHACK": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Investigate Rose's shack", "Karuulm Foothills",
				"Inspect the crates and follow Fullore into the basement.", new WorldPoint(1281, 3763, 0));
			case "DIV_KAHT": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Find Kaht B'alam", "Molch lizard dwelling",
				"Speak to Kaht B'alam and follow his directions towards the eggs.", new WorldPoint(1292, 3657, 0));
			case "DIV_EGG": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Collect the egg", "Kebos Lowlands",
				"Recover a lizardman egg. Bring combat supplies and antipoison.", new WorldPoint(1238, 3618, 0));
			case "DIV_TEMPLE": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Open the laboratory", "Molch lizard dwelling",
				"Bring the egg to Kaht B'alam, get the key and enter the laboratory.", new WorldPoint(1292, 3657, 0));
			case "DIV_XAMPHUR": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Defeat Xamphur and search the lab", "Molch lizard dwelling",
				"Prepare for Xamphur and read the note on the laboratory table.", new WorldPoint(1292, 3657, 0));
			case "DIV_BURIAL": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Return to Fullore", "Karuulm Foothills",
				"Return to the shack and attend the burial.", new WorldPoint(1273, 3760, 0));
			case "DIV_INVITE_ARCEUUS": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Invite Lord Arceuus", "Tower of Magic",
				"Speak to Lord Arceuus upstairs.", new WorldPoint(1585, 3821, 0));
			case "DIV_INVITE_HOSIDIUS": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Invite Lord Hosidius", "Hosidius",
				"Speak to Lord Hosidius at his home.", new WorldPoint(1782, 3572, 0));
			case "DIV_INVITE_LOVAKENGJ": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Invite Lady Lovakengj", "Lovakengj Assembly",
				"Invite Lady Lovakengj to the meeting.", new WorldPoint(1484, 3748, 0));
			case "DIV_INVITE_PISCARILIUS": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Invite Lady Piscarilius", "The Warrens",
				"Speak to Lady Piscarilius below Port Piscarilius.", new WorldPoint(1813, 3745, 0));
			case "DIV_INVITE_SHAYZIEN": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Invite Lord Shayzien", "Shayzien Encampment",
				"Speak to Lord Shayzien upstairs in the war tent.", new WorldPoint(1481, 3633, 0));
			case "DIV_BRIEFINGS": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Meet and brief the houses", "Xeric's Lookout",
				"Speak to Fullore and get an assignment from each house leader.", new WorldPoint(1591, 3528, 0));
			case "DIV_SHIELDING": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Prepare the shielding potion", "Mount Karuulm",
				"Bring the redirector, volcanic sulphur and a suitable defence potion to the Tasakaal.", new WorldPoint(1311, 3807, 0));
			case "DIV_DOORS": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Shield the Doors of Dinh", "Wintertodt Camp",
				"Use the shielding potion on the doors.", new WorldPoint(1630, 3965, 0));
			case "DIV_ARCEUUS_REPORT": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Report to Lord Arceuus", "Xeric's Lookout",
				"Speak to Lord Arceuus about the doors.", new WorldPoint(1591, 3528, 0));
			case "DIV_RESCUE": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Rescue Phileas Rimor", "Kourend Woodland",
				"Follow the guide through the underground camp and speak to Phileas.", new WorldPoint(1582, 3428, 0));
			case "DIV_HOSIDIUS_REPORT": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Report to Lord Hosidius", "Xeric's Lookout",
				"Tell Lord Hosidius about the rescue.", new WorldPoint(1591, 3528, 0));
			case "DIV_FULLORE_LOVA": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Ask Fullore about Lovakengj", "Xeric's Lookout",
				"Speak to Fullore about Lady Lovakengj's request.", new WorldPoint(1591, 3528, 0));
			case "DIV_PRISON": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Speak to Martin in prison", "Shayzien Prison",
				"Enter the prison west of the Graveyard of Heroes and question Martin.", new WorldPoint(1464, 3568, 0));
			case "DIV_DECLARATION": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Find Jorra and read the declaration", "Shayzien",
				"Prepare for the assassin, then read Jorra's declaration.", new WorldPoint(1496, 3557, 0));
			case "DIV_LOVA_REPORT": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Report to Lady Lovakengj", "Xeric's Lookout",
				"Take the declaration to Lady Lovakengj.", new WorldPoint(1591, 3528, 0));
			case "DIV_NULLIFIER": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Make the dark nullifier", "Arceuus Church",
				"Bring Mori molten glass and a dark essence block.", new WorldPoint(1680, 3784, 0));
			case "DIV_CHASM": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Take the nullifier to the chasm", "Chasm of Fire",
				"Use the nullifier and finish the disciple dialogue.", new WorldPoint(1436, 3671, 0));
			case "DIV_PISCARILIUS_REPORT": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Report to Lady Piscarilius", "Xeric's Lookout",
				"Speak to Lady Piscarilius when the chasm work is done.", new WorldPoint(1591, 3528, 0));
			case "DIV_JOURNAL": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Recover the Shayzien journal", "Hosidius Vinery",
				"Enter the eastern barrel and pick the lock on the chest.", new WorldPoint(1809, 3544, 0));
			case "DIV_SHAYZIEN_REPORT": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Deliver the Shayzien journal", "Xeric's Lookout",
				"Take the journal back to Lord Shayzien.", new WorldPoint(1591, 3528, 0));
			case "DIV_CORONATION": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Finish the house meeting", "Xeric's Lookout",
				"Follow Fullore and Lord Hosidius through the remaining conversations and cutscenes.", new WorldPoint(1591, 3528, 0));
			case "DIV_FINISH": return new Definition(QuestHelperQuest.A_KINGDOM_DIVIDED, "Kingdom · Claim the Book of the Dead", "Kourend Castle",
				"Speak to Commander Fullore and leave space for the book and lamps.", new WorldPoint(1612, 3669, 0));
			case "DAWN_START": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Meet Servius in the palace", "Sunrise Palace",
				"Meet Servius in the palace.", new WorldPoint(1681, 3168, 0));
			case "DAWN_TEMPLE": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Infiltrate the Twilight Temple", "Twilight Temple",
				"Infiltrate the Twilight Temple.", new WorldPoint(1677, 3248, 0));
			case "DAWN_ENFORCER": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Defeat the enforcer and read the scroll", "Twilight Temple",
				"Defeat the enforcer and read the scroll.", new WorldPoint(1677, 3248, 0));
			case "DAWN_QUEEN": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Take the report to the queen", "Sunrise Palace",
				"Take the report to the queen.", new WorldPoint(1672, 3164, 0));
			case "DAWN_HIDEOUT": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Meet Vibia and enter the hideout", "Outer Fortis",
				"Meet Vibia and enter the hideout.", new WorldPoint(1652, 3088, 0));
			case "DAWN_JANUS": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Investigate the hideout and find Janus", "Outer Fortis",
				"Investigate the hideout and find Janus.", new WorldPoint(1652, 3093, 0));
			case "DAWN_CAM": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Meet Attala and Servius in Cam Torum", "Cam Torum entrance",
				"Meet Attala and Servius in Cam Torum.", new WorldPoint(1436, 3129, 0));
			case "DAWN_GALNA": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Find and follow Galna's clues", "Cam Torum",
				"Find and follow Galna's clues.", new WorldPoint(1436, 3129, 0));
			case "DAWN_EYAT": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Meet Eyatlalli below Cam Torum", "Neypotzli",
				"Meet Eyatlalli below Cam Torum.", new WorldPoint(1436, 3129, 0));
			case "DAWN_KEYSTONE": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Recover the keystone and survive the fight", "Neypotzli",
				"Recover the keystone and survive the fight.", new WorldPoint(1436, 3129, 0));
			case "DAWN_TAL": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Meet Servius in Tal Teklan", "Tal Teklan",
				"Meet Servius in Tal Teklan.", new WorldPoint(1236, 3105, 0));
			case "DAWN_CRYPT": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Enter Tonali and defeat the cultists", "Crypt of Tonali",
				"Enter Tonali and defeat the cultists.", new WorldPoint(1305, 3034, 0));
			case "DAWN_ENNIUS": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Defeat Ennius Tullus", "Crypt of Tonali",
				"Defeat Ennius Tullus.", new WorldPoint(1305, 3034, 0));
			case "DAWN_TONALI": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Solve the deeper Tonali puzzles", "Crypt of Tonali",
				"Solve the deeper Tonali puzzles.", new WorldPoint(1305, 3034, 0));
			case "DAWN_METZLI": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Defeat Augur Metzli", "Crypt of Tonali",
				"Defeat Augur Metzli.", new WorldPoint(1305, 3034, 0));
			case "DAWN_FINISH": return new Definition(QuestHelperQuest.THE_FINAL_DAWN, "Inspect the final chamber and speak to Itzla", "Crypt of Tonali",
				"Inspect the final chamber and speak to Itzla.", new WorldPoint(1305, 3034, 0));
			case "DRUID_START": return new Definition(QuestHelperQuest.DRUIDIC_RITUAL, "Meet Kaqemeex", "Taverley stone circle",
				"Speak to Kaqemeex.", new WorldPoint(2925, 3486, 0));
			case "DRUID_SANFEW": return new Definition(QuestHelperQuest.DRUIDIC_RITUAL, "Speak to Sanfew", "Taverley herblore shop",
				"Speak to Sanfew upstairs.", new WorldPoint(2899, 3429, 0));
			case "DRUID_CAULDRON": return new Definition(QuestHelperQuest.DRUIDIC_RITUAL, "Enchant the four meats", "Taverley Dungeon",
				"Use each remaining raw meat on the Cauldron of Thunder.", new WorldPoint(2884, 3397, 0));
			case "DRUID_HAND_IN": return new Definition(QuestHelperQuest.DRUIDIC_RITUAL, "Deliver the enchanted meats", "Taverley herblore shop",
				"Take all four enchanted meats to Sanfew.", new WorldPoint(2899, 3429, 0));
			case "DRUID_FINISH": return new Definition(QuestHelperQuest.DRUIDIC_RITUAL, "Report to Kaqemeex", "Taverley stone circle",
				"Return to Kaqemeex to unlock Herblore.", new WorldPoint(2925, 3486, 0));
			case "DORIC_DELIVER": return new Definition(QuestHelperQuest.DORICS_QUEST, "Bring Doric the ore and clay", "Doric's house north of Falador",
				"Bring six clay, four copper ore and two iron ore to Doric.", new WorldPoint(2951, 3451, 0));
			case "DEATH_START": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Ask Denulth about the raid", "Burthorpe",
				"Speak to Denulth.", new WorldPoint(2896, 3529, 0));
			case "DEATH_EOHRIC": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Ask Eohric about the guard", "Burthorpe Castle",
				"Speak to Eohric upstairs.", new WorldPoint(2898, 3567, 0));
			case "DEATH_HAROLD": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Find Harold", "Burthorpe pub",
				"Ask Harold about the combination.", new WorldPoint(2915, 3540, 0));
			case "DEATH_ADVICE": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Ask Eohric about Harold", "Burthorpe Castle",
				"Ask Eohric how to persuade Harold.", new WorldPoint(2898, 3567, 0));
			case "DEATH_DRINK": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Give Harold an ale", "Burthorpe pub",
				"Bring an Asgarnian ale to Harold.", new WorldPoint(2915, 3540, 0));
			case "DEATH_DICE": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Win Harold's IOU", "Burthorpe pub",
				"Follow the guide to win the IOU. A Blurberry special can help.", new WorldPoint(2915, 3540, 0));
			case "DEATH_IOU": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Read Harold's IOU", "Inventory",
				"Read the IOU to discover the combination.", null);
			case "DEATH_LOCK": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Open the equipment room", "Burthorpe Castle",
				"Use the combination to place the five stones.", new WorldPoint(2896, 3563, 0));
			case "DEATH_PATH": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Find the secret approach", "West of Burthorpe",
				"Follow the guide from Saba to Tenzing and Dunstan. Use the quest journal to resume the boot and certificate work.", new WorldPoint(2858, 3579, 0));
			case "DEATH_SPIKES": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Have Dunstan spike the boots", "Burthorpe smithy",
				"Take the certificate, climbing boots and iron bar to Dunstan.", new WorldPoint(2919, 3574, 0));
			case "DEATH_MAP": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Take supplies to Tenzing", "Tenzing's hut",
				"Bring spiked boots, ten unnoted bread and ten unnoted cooked trout.", new WorldPoint(2820, 3555, 0));
			case "DEATH_FINISH": return new Definition(QuestHelperQuest.DEATH_PLATEAU, "Scout the path and report to Denulth", "Burthorpe",
				"Scout the path beyond Tenzing's hut, then return to Denulth with the combination. Follow the guide if the scouting is already recorded.", new WorldPoint(2896, 3529, 0));
			case "DS_START": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Ask the Guildmaster about a quest", "Champions’ Guild",
				"Speak to the Guildmaster after reaching 32 quest points.", new WorldPoint(3190, 3360, 0));
			case "DS_OZIACH": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Speak to Oziach", "Edgeville",
				"Ask Oziach about buying a rune platebody and take his quest.", new WorldPoint(3068, 3517, 0));
			case "DS_BRIEF": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Ask about the shield, ship and map pieces", "Champions’ Guild",
				"Finish the Guildmaster’s dialogue on Elvarg, the shield, ship and all three map pieces.", new WorldPoint(3190, 3360, 0));
			case "DS_ORACLE": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Ask the Oracle about Thalzar’s map piece", "Ice Mountain",
				"Speak to the Oracle before entering the Dwarven Mine.", new WorldPoint(3014, 3501, 0));
			case "DS_THALZAR": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Open the magic door and collect Thalzar’s piece", "Dwarven Mine",
				"Use the remaining door offerings and search the chest.", new WorldPoint(3019, 3450, 0));
			case "DS_LOZAR": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Get Lozar’s map piece from Wormbrain", "Port Sarim jail",
				"Pay Wormbrain 10,000 coins, or defeat him from outside the cell and use Telekinetic Grab.", new WorldPoint(3015, 3195, 0));
			case "DS_MELZAR": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Recover Melzar’s map piece", "Melzar’s Maze",
				"Bring the maze key and fight through the marked enemies to reach the chest.", new WorldPoint(2941, 3248, 0));
			case "DS_SHIELD": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Collect an anti-dragon shield", "Lumbridge Castle",
				"Ask Duke Horacio for an anti-dragon shield.", new WorldPoint(3210, 3220, 1));
			case "DS_BUY_SHIP": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Buy the Lady Lumbridge", "Port Sarim",
				"Pay Klarense 2,000 coins for the ship.", new WorldPoint(3044, 3203, 0));
			case "DS_REPAIR": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Repair the hull", "Port Sarim",
				"Board the ship and repair each remaining section with a plank and 30 steel nails.", new WorldPoint(3047, 3205, 0));
			case "DS_NED": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Give Ned the Crandor map", "Draynor Village",
				"Combine the three map pieces, then ask Ned to captain the repaired ship.", new WorldPoint(3098, 3257, 0));
			case "DS_SAIL": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Sail to Crandor", "Port Sarim",
				"Bring dragonfire protection and combat supplies. Board the ship and speak to Ned.", new WorldPoint(3047, 3205, 0));
			case "DS_SHORTCUT": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Open the shortcut before fighting Elvarg", "Crandor",
				"Enter the ruins, then open the secret wall from the Crandor side for a return route from Karamja.", new WorldPoint(2834, 3256, 0));
			case "DS_VOLCANO": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Return through the secret wall", "Karamja Volcano",
				"Enter Karamja Volcano and use the secret wall to reach Elvarg’s side of the tunnel.", new WorldPoint(2857, 3169, 0));
			case "DS_ELVARG": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Defeat Elvarg", "Crandor tunnel",
				"Equip the anti-dragon shield and defeat Elvarg, then carry her head to Oziach.", new WorldPoint(2855, 9637, 0));
			case "DS_FINISH": return new Definition(QuestHelperQuest.DRAGON_SLAYER_I, "Report Elvarg’s defeat to Oziach", "Edgeville",
				"Return to Oziach to claim the quest rewards.", new WorldPoint(3068, 3517, 0));
			case "DG_START": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Ask about the archaeology exam", "Exam Centre",
				"Ask an examiner for permission to sit the archaeology exams.", new WorldPoint(3362, 3337, 0));
			case "DG_LETTER": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Get the curator’s recommendation", "Varrock Museum",
				"Take the unstamped letter to Curator Haig Halen.", new WorldPoint(3257, 3448, 0));
			case "DG_FIRST_ATTEMPT": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Return the stamped letter", "Exam Centre",
				"Give the stamped letter to the examiner and attempt the first exam.", new WorldPoint(3362, 3337, 0));
			case "DG_STUDY_ONE": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Find the students’ lost items", "Digsite",
				"Return the teddy, special cup and skull, then ask each student for their answer.", new WorldPoint(3384, 3381, 0));
			case "DG_EXAM_ONE": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Pass the first exam", "Exam Centre",
				"Return to an examiner after learning all three answers.", new WorldPoint(3362, 3337, 0));
			case "DG_STUDY_TWO": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Learn the second set of answers", "Digsite",
				"Speak to the three students again for the second exam.", new WorldPoint(3360, 3419, 0));
			case "DG_EXAM_TWO": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Pass the second exam", "Exam Centre",
				"Return to the examiner with the students’ second set of answers.", new WorldPoint(3362, 3337, 0));
			case "DG_STUDY_THREE": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Learn the final set of answers", "Digsite",
				"Give the student in purple an opal, then learn all three final answers.", new WorldPoint(3345, 3425, 0));
			case "DG_EXAM_THREE": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Pass the final exam", "Exam Centre",
				"Complete the final exam and collect the trowel.", new WorldPoint(3362, 3337, 0));
			case "DG_TALISMAN": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Dig for the ancient talisman", "Digsite",
				"Use your trowel at a level 3 dig spot with a specimen brush and jar.", new WorldPoint(3374, 3438, 0));
			case "DG_INVITATION": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Show the expert the talisman", "Exam Centre",
				"Bring the ancient talisman to Terry Balando for the invitation.", new WorldPoint(3357, 3334, 0));
			case "DG_WINCH": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Inspect the blocked passage", "West winch",
				"Show the invitation to a workman. Attach a rope to the west winch, climb down and search the bricks.", new WorldPoint(3353, 3417, 0));
			case "DG_DOUG": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Speak to Doug Deeping", "North-east winch",
				"Attach a rope if needed, climb down and ask Doug about the rocks.", new WorldPoint(3370, 3429, 0));
			case "DG_REAGENTS": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Collect the quest reagents", "Digsite tent",
				"Unlock the chest for the powder and use a vial on the opened barrel for the liquid.", new WorldPoint(3374, 3378, 0));
			case "DG_ANALYSE": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Identify the powder and liquid", "Exam Centre",
				"Use both unidentified materials on Terry Balando. Right-click Use on the liquid.", new WorldPoint(3357, 3334, 0));
			case "DG_MIX": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Prepare the quest compound", "Digsite",
				"Combine the identified ingredients, ground charcoal and arcenia root as directed by the guide.", new WorldPoint(3374, 3378, 0));
			case "DG_CLEAR": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Open the blocked passage", "West winch",
				"Use the prepared quest compound on the bricks and ignite it with the tinderbox.", new WorldPoint(3353, 3417, 0));
			case "DG_TABLET": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Take the stone tablet", "West winch",
				"Follow the opened passage to the altar chamber and take the stone tablet.", new WorldPoint(3353, 3417, 0));
			case "DG_FINISH": return new Definition(QuestHelperQuest.THE_DIG_SITE, "Give Terry the stone tablet", "Exam Centre",
				"Return upstairs and use the tablet on Terry Balando.", new WorldPoint(3357, 3334, 0));
			case "DM_SEAL": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Replace the seal of passage", "Rellekka longhall",
				"Ask Brundt for a seal of passage. Bring it to Lunar Isle.", new WorldPoint(2658, 3667, 0));
			case "DM_START": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Find the fallen man", "Lunar Isle mine",
				"Enter the Lunar Isle mine and crawl through the cave opening to speak to the fallen man.", new WorldPoint(2142, 3944, 0));
			case "DM_FEED20": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Feed Cyrisus to 20% health", "Cyrisus’s cave",
				"Feed Cyrisus three different foods in rotation until he can talk.", new WorldPoint(2346, 10360, 2));
			case "DM_TALK20": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Speak to Cyrisus after the first feeding", "Cyrisus’s cave",
				"Talk to Cyrisus before giving him more food.", new WorldPoint(2346, 10360, 2));
			case "DM_FEED40": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Feed Cyrisus to 40% health", "Cyrisus’s cave",
				"Use different foods in rotation until Cyrisus reaches 40% health.", new WorldPoint(2346, 10360, 2));
			case "DM_TALK40": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Encourage Cyrisus after the second feeding", "Cyrisus’s cave",
				"Speak to Cyrisus and choose encouraging responses.", new WorldPoint(2346, 10360, 2));
			case "DM_FEED70": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Feed Cyrisus to 70% health", "Cyrisus’s cave",
				"Continue feeding three different foods in rotation until his health reaches 70%.", new WorldPoint(2346, 10360, 2));
			case "DM_TALK70": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Find out what equipment Cyrisus needs", "Cyrisus’s cave",
				"Encourage Cyrisus until he requests equipment from his bank.", new WorldPoint(2346, 10360, 2));
			case "DM_JACK": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Collect Cyrisus’s equipment", "Lunar Isle bank",
				"Ask Birds-Eye Jack to open Cyrisus’s bank. Use the guide to select the five required items.", new WorldPoint(2099, 3921, 0));
			case "DM_GIVE": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Return Cyrisus’s equipment", "Cyrisus’s cave",
				"Take the equipment chest back to Cyrisus and discuss his armament.", new WorldPoint(2346, 10360, 2));
			case "DM_FEED100": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Feed Cyrisus to full health", "Cyrisus’s cave",
				"Feed Cyrisus until he reaches 100% health.", new WorldPoint(2346, 10360, 2));
			case "DM_RECOVER": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Finish encouraging Cyrisus", "Cyrisus’s cave",
				"Keep talking to Cyrisus until he is ready to meet the Oneiromancer.", new WorldPoint(2346, 10360, 2));
			case "DM_ONEIRO": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Get the dream vial from the Oneiromancer", "Lunar Isle",
				"Speak to the Oneiromancer south-east of town about Cyrisus’s dream.", new WorldPoint(2151, 3867, 0));
			case "DM_GOUTWEED": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Collect goutweed for the dream potion", "Troll Stronghold storeroom",
				"Use the storeroom key from the kitchen drawers and take one goutweed from the shelves.", new WorldPoint(2839, 3690, 0));
			case "DM_WATER": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Fill the dream vial with water", "Lunar Isle town",
				"Fill the Oneiromancer’s vial at a sink or other water source.", new WorldPoint(2091, 3922, 0));
			case "DM_POTION": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Mix Cyrisus’s dream potion", "Inventory",
				"Add goutweed to the water vial. Break an astral rune with a hammer, grind the shards and mix them in.", null);
			case "DM_ENTER": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Enter Cyrisus’s dream", "Lunar Isle Dream Hall",
				"Bring combat supplies and the dream potion. Light the brazier if needed and speak to Cyrisus to enter.", new WorldPoint(2073, 3912, 0));
			case "DM_FIGHT": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Defeat the four dream bosses", "Cyrisus’s dream",
				"Defeat the four bosses without Prayer. Use the lectern if you need to leave and restock.", new WorldPoint(1824, 5150, 2));
			case "DM_FINISH": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Report to the Oneiromancer", "Lunar Isle",
				"Return to the Oneiromancer with your seal of passage and finish Dream Mentor.", new WorldPoint(2151, 3867, 0));
			case "DM_RECLAIM": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Recover the dreamy lamp", "Lunar Isle",
				"Withdraw the dreamy lamp if it is banked. Ask the Oneiromancer for a replacement if it was lost before use.", new WorldPoint(2151, 3867, 0));
			case "DM_LAMP": return new Definition(QuestHelperQuest.DREAM_MENTOR, "Use the 15,000 XP dreamy lamp", "Inventory",
				"Rub the dreamy lamp and choose Strength, Defence, Hitpoints, Ranged or Magic.", null);
			case "D2_START": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Start Dragon Slayer II", "Myths’ Guild",
				"Ask Alec Kincade how to enter the guild.", new WorldPoint(2458, 2869, 0));
			case "D2_MUSA": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Meet Dallas Jones", "Musa Point",
				"Speak to Dallas in the pub.", new WorldPoint(2924, 3146, 0));
			case "D2_CRANDOR": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Meet Dallas in Elvarg’s lair", "Karamja volcano",
				"Use the Crandor shortcut under the volcano and meet Dallas.", new WorldPoint(2857, 3169, 0));
			case "D2_MINE": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Mine through the blockage", "Elvarg’s lair",
				"Use a pickaxe on the blocked passage and enter.", new WorldPoint(2860, 9648, 0));
			case "D2_MURAL": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Inspect the Dragonkin mural", "Dragonkin laboratory",
				"Inspect the mural in the laboratory.", new WorldPoint(2867, 9680, 0));
			case "D2_SPAWN": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Defeat the Spawn", "Dragonkin laboratory",
				"Defeat the Spawn and continue examining the laboratory.", new WorldPoint(2867, 9676, 0));
			case "D2_MURAL_RETURN": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Finish investigating the mural", "Dragonkin laboratory",
				"Examine the mural again and speak to Dallas.", new WorldPoint(2867, 9680, 0));
			case "D2_HOUSE": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Meet Dallas beneath the House on the Hill", "Fossil Island",
				"Reach the House on the Hill and descend to the basement.", new WorldPoint(3755, 3869, 0));
			case "D2_CHEST_ONE": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Search the basement map chest", "House on the Hill",
				"Search the north chest for the first five map pieces.", new WorldPoint(3765, 3873, 0));
			case "D2_CHEST_TWO": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Search the upstairs map chest", "House on the Hill",
				"Search the upstairs chest for three map pieces.", new WorldPoint(3767, 3874, 1));
			case "D2_FUNGI": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Search the fungi for map pieces", "Fossil Island",
				"Search the fungi by the west steps.", new WorldPoint(3755, 3873, 0));
			case "D2_BRIAR": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Search the hook briar", "Fossil Island",
				"Search the hook briar south of the house.", new WorldPoint(3765, 3862, 0));
			case "D2_MUSHTREE": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Search the mushtree", "Fossil Island",
				"Search the mushtree east of the house.", new WorldPoint(3791, 3877, 0));
			case "D2_MAP_HAND": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Give Dallas the outstanding map pieces", "House on the Hill",
				"Take the collected pieces to Dallas in the basement. Hand in a partial batch earlier if you need inventory room.", new WorldPoint(3762, 3868, 0));
			case "D2_MAP_PUZZLE": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Assemble the Fossil Island map", "House on the Hill",
				"Use the map interface to place and rotate the pieces, then speak to Dallas.", new WorldPoint(3764, 3869, 0));
			case "D2_JARDRIC": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Ask Jardric about reaching Lithkren", "Museum Camp",
				"Speak to Jardric by the general store.", new WorldPoint(3719, 3812, 0));
			case "D2_ROWBOAT": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Build the boat to Lithkren", "West Fossil Island",
				"Build the rowboat and bring spare nails in case they bend.", new WorldPoint(3659, 3849, 0));
			case "D2_ROWBOAT_DALLAS": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Meet Dallas at the new boat", "West Fossil Island",
				"Speak to Dallas beside the rowboat.", new WorldPoint(3663, 3849, 0));
			case "D2_LITHKREN": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Explore Lithkren with Dallas", "Lithkren rowboat",
				"Cross in the rowboat and follow Dallas beneath the ruins.", new WorldPoint(3659, 3849, 0));
			case "D2_DIARY": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Read the diary beneath Lithkren", "Lithkren dungeon",
				"Search the skeleton, read the diary and report to Dallas.", new WorldPoint(3549, 10419, 0));
			case "D2_BOB": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Find Bob with the catspeak amulet", "Bob’s current location",
				"Use the enchanted catspeak amulet to find Bob. Wear it when you speak to him.", null);
			case "D2_SPHINX": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Ask the Sphinx about Bob’s memories", "Sophanem",
				"Speak to the Sphinx about Bob’s memories.", new WorldPoint(3301, 2785, 0));
			case "D2_ONEIRO": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Get the dream vial", "Lunar Isle",
				"Ask the Oneiromancer how to restore Bob’s memories.", new WorldPoint(2151, 3867, 0));
			case "D2_HERB": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Collect goutweed for the dream potion", "Troll Stronghold",
				"Search the drawers in the Troll Stronghold kitchen for a storeroom key. Go down the nearby stairs and avoid the guards to reach the goutweed crates.", new WorldPoint(2839, 3690, 0));
			case "D2_DREAM_POTION": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Prepare Bob’s dream potion", "Lunar Isle",
				"Fill the dream vial and mix it with goutweed and a ground astral rune.", new WorldPoint(2091, 3922, 0));
			case "D2_DREAM_ENTER": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Enter Bob’s dream", "Lunar Isle Dream Hall",
				"Light the brazier and use the potion, or speak to Bob if the dream is already unlocked.", new WorldPoint(2073, 3912, 0));
			case "D2_ROBERT": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Defeat Robert the Strong", "Bob’s dream",
				"Talk to Bob by the Lunar Isle brazier to return to the dream. Use the pillars for cover when Robert prepares his special attack.", new WorldPoint(1824, 5224, 2));
			case "D2_DREAM_BOB": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Ask Bob about the dragon key", "Lunar Isle Dream Hall",
				"Talk to Bob by the brazier after the fight.", new WorldPoint(2074, 3912, 0));
			case "D2_AMELIA": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Ask Amelia about Camorra", "Shayzien",
				"Speak to Amelia near the archery store.", new WorldPoint(1540, 3545, 0));
			case "D2_CRYPT": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Find Camorra’s key piece", "Shayzien crypt",
				"Bring light, open Camorra’s tomb and solve its puzzle.", new WorldPoint(1483, 3548, 0));
			case "D2_RELDO": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Trace Tristan in the Varrock records", "Varrock Palace library",
				"Speak to Reldo and search the library for the census records.", new WorldPoint(3209, 3492, 0));
			case "D2_SARAH": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Ask Sarah Corvo about Tristan", "Port Phasmatys",
				"Speak to Sarah using a ghostspeak amulet or eligible Morytania legs.", new WorldPoint(3674, 3469, 0));
			case "D2_AVA": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Make a locator orb with Ava", "Draynor Manor",
				"Ask Ava to help you build and activate a locator orb.", new WorldPoint(3093, 3357, 0));
			case "D2_SWAMP": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Find Tristan’s key piece", "Mort Myre",
				"Enter Mort Myre and use the locator orb to find where to dig.", new WorldPoint(3444, 3458, 0));
			case "D2_BRUNDT": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Ask Brundt about the Fremennik key", "Rellekka",
				"Speak to Brundt about the key and the island of Ungael.", new WorldPoint(2658, 3666, 0));
			case "D2_TORFINN": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Sail to Ungael", "Rellekka docks",
				"Ask Torfinn to take you to Ungael and bring supplies for Vorkath.", new WorldPoint(2640, 3696, 0));
			case "D2_VORKATH": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Defeat Vorkath", "Ungael",
				"Defeat quest Vorkath and bring dragonfire protection and a Crumble Undead cast.", new WorldPoint(2273, 4065, 0));
			case "D2_UNGAEL_KEY": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Open the chest below Ungael", "Ungael laboratory",
				"Pull the lever and run east before the door shuts, then search the chest.", new WorldPoint(2249, 4078, 0));
			case "D2_JUNGLE": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Find the Karamja key piece", "Kharazi Jungle temple",
				"Reach the southern jungle temple and follow the maze to the key.", new WorldPoint(2944, 2895, 0));
			case "D2_OTTO": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Learn pyre-ship construction", "Otto’s Grotto",
				"Learn bow firemaking from Otto, light the required logs and ask him what follows. Hear his pyre-ship instructions to gain entry.", new WorldPoint(2501, 3489, 0));
			case "D2_FORGE_LIGHT": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Light the dragon forge", "Ancient Cavern",
				"Open the mithril door with the ancient key and cast Fire Wave or Fire Surge on the unlit heads.", new WorldPoint(2512, 3508, 0));
			case "D2_FORGE": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Forge the dragon key", "Ancient Cavern",
				"Smith the four pieces together on a dragon forge anvil.", new WorldPoint(2512, 3508, 0));
			case "D2_VAULT": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Open the Lithkren vault", "Lithkren rowboat",
				"Return through the Lithkren dungeon, open the vault and speak to Dallas.", new WorldPoint(3659, 3849, 0));
			case "D2_VAULT_BOB": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Speak to Bob after the vault opens", "Lithkren dungeon",
				"Find Bob beneath Lithkren and talk to him.", new WorldPoint(3548, 10480, 0));
			case "D2_ROALD": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Tell King Roald about the dragons", "Varrock Palace",
				"Speak to King Roald about the dragon threat.", new WorldPoint(3222, 3473, 0));
			case "D2_RECRUIT_BRUNDT": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Recruit Brundt", "Rellekka longhall",
				"Ask Brundt to attend the meeting about the dragons.", new WorldPoint(2658, 3666, 0));
			case "D2_RECRUIT_AMIK": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Recruit Sir Amik Varze", "Falador Castle",
				"Speak to Sir Amik Varze upstairs about the dragon threat.", new WorldPoint(2962, 3338, 2));
			case "D2_RECRUIT_ARDY": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Recruit the ruler of East Ardougne", "East Ardougne castle",
				"Speak to King Lathas or King Thoros about the dragon threat.", new WorldPoint(2578, 3293, 1));
			case "D2_COUNCIL": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Attend the council and speak to Bob", "Varrock Palace",
				"Enter the dining room and speak to Bob after the council.", new WorldPoint(3222, 3479, 0));
			case "D2_FLEET": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Join the fleet at Ungael", "Rellekka docks",
				"Take Torfinn’s boat with combat supplies and four empty inventory slots.", new WorldPoint(2640, 3696, 0));
			case "D2_REPAIR": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Keep the ship afloat", "Fremennik fleet",
				"Repair the damage, put out fires, plug leaks and help wounded crew.", null);
			case "D2_BOARD_FLEET": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Fight through to the main ship", "Fremennik fleet",
				"Cross to the main ship and use the guide for the dragons and obstacles.", null);
			case "D2_WAVES": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Defeat the dragons on the main ship", "Fremennik fleet",
				"Clear the dragon waves and avoid Galvek’s incoming fireballs.", null);
			case "D2_GALVEK": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Defeat Galvek", "Fremennik flagship",
				"Survive the four phases and move away from Galvek’s targeted attacks.", null);
			case "D2_FINISH": return new Definition(QuestHelperQuest.DRAGON_SLAYER_II, "Report back to Alec Kincade", "Myths’ Guild",
				"Speak to Alec Kincade to finish Dragon Slayer II.", new WorldPoint(2458, 2869, 0));
			case "DORG_START": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Accept Mistag’s request", "Dorgeshuun mines",
				"Bring a light source and travel with Kazgar to speak to Mistag.", new WorldPoint(3319, 9615, 0));
			case "DORG_ROBES": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Obtain missing H.A.M. pieces", "Quest supplies",
				"Obtain the quantities shown on the packing list.", new WorldPoint(3166, 3252, 0));
			case "DORG_BUY": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Buy missing H.A.M. pieces", "Quest supplies",
				"Buy the quantities shown on the packing list.", new WorldPoint(3164, 3487, 0));
			case "DORG_ZANIK": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Give Zanik a disguise", "Lumbridge Castle cellar",
				"Bring both outfits, dismiss any current follower and speak to Zanik.", new WorldPoint(3212, 9620, 0));
			case "DORG_DUKE": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Introduce Zanik to Duke Horacio", "Lumbridge Castle",
				"Bring Zanik upstairs to speak to Duke Horacio.", new WorldPoint(3210, 3222, 1));
			case "DORG_SUN": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Take Zanik outside", "Lumbridge Castle courtyard",
				"Leave through the castle entrance and finish Zanik’s daylight cutscene.", new WorldPoint(3217, 3219, 0));
			case "DORG_CITIZEN": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Introduce Zanik to a citizen", "Lumbridge",
				"Speak to a man or woman until Zanik joins the conversation.", new WorldPoint(3224, 3218, 0));
			case "DORG_CHURCH": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Visit Father Aereck with Zanik", "Lumbridge church",
				"Take Zanik to the church and speak to Father Aereck.", new WorldPoint(3244, 3210, 0));
			case "DORG_GOBLIN": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Show Zanik a surface goblin", "East of the River Lum",
				"Approach a goblin with Zanik until they speak.", new WorldPoint(3247, 3235, 0));
			case "DORG_SHOP": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Visit the general store with Zanik", "Lumbridge general store",
				"Speak to the shopkeeper or shop assistant with Zanik.", new WorldPoint(3211, 3247, 0));
			case "DORG_MARK": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Ask Zanik about her mark", "Lumbridge",
				"Ask Zanik if she has seen enough of Lumbridge. Visit other townspeople if she asks to see more.", null);
			case "DORG_HAM": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Infiltrate the H.A.M. hideout", "H.A.M. hideout",
				"Wear your remaining full disguise and bring Zanik. Pick the entrance lock and speak to Johanhus.", new WorldPoint(3166, 3252, 0));
			case "DORG_DEACON": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Listen near the stage", "H.A.M. hideout",
				"Let Zanik listen to the speaker and find the concealed trapdoor south of the stage.", new WorldPoint(3166, 9623, 0));
			case "DORG_STORE": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Enter the H.A.M. storeroom", "H.A.M. hideout",
				"Pick the concealed trapdoor and climb down with Zanik.", new WorldPoint(3166, 9622, 0));
			case "DORG_GUARD_ONE": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Distract the first storeroom guard", "H.A.M. storeroom",
				"Stand behind the first guard and speak to him while Zanik is in position.", new WorldPoint(2569, 5189, 0));
			case "DORG_GUARD_TWO": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Distract the second storeroom guard", "H.A.M. storeroom",
				"Use the wall cracks and speak to the second guard from behind.", new WorldPoint(2566, 5192, 0));
			case "DORG_GUARD_THREE": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Signal Zanik at the central guard", "H.A.M. storeroom",
				"Wait until the central guard looks away, then signal Zanik.", null);
			case "DORG_GUARD_FOUR": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Lure the fourth guard past Zanik", "H.A.M. storeroom",
				"Have Zanik wait near the east passage and lure the guard across her line of sight.", new WorldPoint(2576, 5195, 0));
			case "DORG_GUARD_FIVE": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Lure the final guard past Zanik", "H.A.M. storeroom",
				"Have Zanik wait in the north-east and approach the guard from the opposite passage.", new WorldPoint(2577, 5200, 0));
			case "DORG_LISTEN": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Listen at the storeroom door", "H.A.M. storeroom",
				"Let Zanik hear the meeting. Continue through the arrest scene.", new WorldPoint(2571, 5204, 0));
			case "DORG_BODY": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Escape and recover Zanik", "H.A.M. hideout",
				"Speak to Jimmy in jail and pick the exit lock. Inspect and take Zanik just outside the hideout.", new WorldPoint(3161, 3246, 0));
			case "DORG_RUBBLE": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Open the route to the swamp", "Lumbridge cellar tunnels",
				"Mine the southern blockage and cross into the swamp caves with Zanik and a lit light source.", new WorldPoint(3224, 9602, 0));
			case "DORG_JUNA": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Bring Zanik to Juna", "Chasm of Tears",
				"Bring Zanik and a lit light source to Juna.", new WorldPoint(3252, 9517, 2));
			case "DORG_TEARS": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Collect 20 tears to revive Zanik", "Chasm of Tears",
				"Free both hands, speak to Juna, and collect 20 tears from the blue streams.", new WorldPoint(3252, 9517, 2));
			case "DORG_STORY": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Speak to Zanik after the revival", "Chasm of Tears",
				"Let the scene finish and ask Zanik what she heard.", new WorldPoint(3252, 9517, 2));
			case "DORG_CRATE": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Hide Zanik in a crate", "Lumbridge watermill",
				"Bring Zanik, a full H.A.M. disguise and melee or magic gear. Search an empty crate on the south side of the farm.", new WorldPoint(3228, 3280, 0));
			case "DORG_MILL": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Carry Zanik into the mill cellar", "Lumbridge watermill",
				"Carry the crate into the farm’s trapdoor while wearing your disguise.", new WorldPoint(3230, 3286, 0));
			case "DORG_MILL_GUARDS": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Clear the mill guards", "Mill cellar",
				"Deal with the guards and continue to Sigmund.", new WorldPoint(2000, 5087, 0));
			case "DORG_SIGMUND": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Defeat Sigmund", "Mill cellar",
				"Use melee or magic and let Zanik interrupt Sigmund’s protection.", new WorldPoint(2000, 5087, 0));
			case "DORG_DRILL": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Destroy the drilling machine", "Mill cellar",
				"Smash the drilling machine after defeating Sigmund.", new WorldPoint(1998, 5088, 0));
			case "DORG_FINISH": return new Definition(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, "Leave through the Dorgeshuun tunnel", "Mill cellar",
				"Use the southern passage to finish the quest with Zanik.", new WorldPoint(2028, 5056, 0));
			case "DEMON_START": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Ask Aris about Delrith", "Varrock Square",
				"Pay Aris one coin, watch her vision and ask how Wally defeated Delrith.", new WorldPoint(3204, 3424, 0));
			case "DEMON_PRYSIN": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Ask Sir Prysin about Silverlight", "Varrock Palace",
				"Ask Sir Prysin about Silverlight and the three keys.", new WorldPoint(3203, 3472, 0));
			case "DEMON_ROVIN": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Collect Captain Rovin’s key", "Varrock Palace north-west tower",
				"Climb the north-west stairs and persuade Captain Rovin to hand over his key.", new WorldPoint(3205, 3498, 2));
			case "DEMON_DRAIN": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Flush Sir Prysin’s key down the drain", "Varrock Palace kitchen",
				"Fill an empty bucket at the kitchen sink if needed, then pour water into the drain outside.", new WorldPoint(3225, 3496, 0));
			case "DEMON_SEWER": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Recover Sir Prysin’s rusty key", "Varrock sewers",
				"Use the manhole south-east of the palace and search the mud below the drain.", new WorldPoint(3225, 9897, 0));
			case "DEMON_TRAIBORN": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Bring bones to Wizard Traiborn", "Wizards’ Tower",
				"Ask Traiborn for his key and hand in regular unnoted bones. The ritual needs 25 in total.", new WorldPoint(3114, 3163, 1));
			case "DEMON_SWORD": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Exchange the keys for Silverlight", "Varrock Palace",
				"Give the three keys to Sir Prysin and take Silverlight. Ask him for a replacement if you already unlocked it.", new WorldPoint(3203, 3472, 0));
			case "DEMON_FIGHT": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Defeat Delrith with Silverlight", "Varrock stone circle",
				"Equip Silverlight, enter the circle and defeat Delrith.", new WorldPoint(3227, 3370, 0));
			case "DEMON_BANISH": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Say Aris’s incantation", "Varrock stone circle",
				"Use the observed incantation order to banish Delrith.", null);
			case "DEMON_CLAIM": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Claim the combat lamps from Aris", "Varrock Square",
				"Ask Aris for the two Demon Slayer combat lamps and leave two inventory slots free.", new WorldPoint(3204, 3424, 0));
			case "DEMON_LAMPS": return new Definition(QuestHelperQuest.DEMON_SLAYER, "Use the Demon Slayer combat lamps", "Wherever you have the lamps",
				"Choose a combat skill in the lamp dialogue. Each lamp grants 1,000 XP.", null);
			default: throw unknown(name);
		}
	}

	private static Definition desertTreasureTwo(String name)
	{
		switch (name)
		{
			case "DT2_BOOK": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Switch to Ancient Magicks", "Ancient altar",
				"Switch to Ancient Magicks at the Jaldraocht Pyramid altar or an altar you can access in a player-owned house.", new WorldPoint(3232, 9317, 0));
			case "DT2_START": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Enter the Ancient Vault", "North-east of Nardah",
				"Attempt to enter the vault. Bring the Ancient Magicks spellbook.", new WorldPoint(3511, 2971, 0));
			case "DT2_ASGARNIA": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Speak to Asgarnia Smith", "Ancient Vault",
				"Enter the vault and talk to Asgarnia Smith.", new WorldPoint(3932, 9631, 1));
			case "DT2_PLAQUE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Inspect the vault plaque", "Ancient Vault",
				"Read the central plaque.", new WorldPoint(3944, 9631, 1));
			case "DT2_STATUE_V": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Inspect Vardorvis’s statue", "Ancient Vault",
				"Inspect the north-east statue.", new WorldPoint(3942, 9636, 1));
			case "DT2_STATUE_W": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Inspect the Whisperer’s statue", "Ancient Vault",
				"Inspect the north-west statue.", new WorldPoint(3932, 9636, 1));
			case "DT2_STATUE_D": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Inspect Sucellus’s statue", "Ancient Vault",
				"Inspect the south-west statue.", new WorldPoint(3932, 9626, 1));
			case "DT2_STATUE_L": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Inspect Perseriya’s statue", "Ancient Vault",
				"Inspect the south-east statue.", new WorldPoint(3942, 9626, 1));
			case "DT2_REPORT": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Report the statues to Asgarnia", "Ancient Vault",
				"Speak to Asgarnia Smith after examining the plaque and statues.", new WorldPoint(3932, 9631, 1));
			case "DT2_BALANDO": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Ask Terry Balando about the temple", "Exam Centre",
				"Talk to Terry Balando at the Exam Centre.", new WorldPoint(3359, 3334, 0));
			case "DT2_WINCH": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Descend the east Digsite winch", "Digsite",
				"Operate the eastern winch to reach Banikan’s cavern.", new WorldPoint(3384, 3418, 0));
			case "DT2_BANIKAN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Speak to Dr Banikan", "Digsite cavern",
				"Speak to Banikan and follow his directions to the opening.", new WorldPoint(3409, 9815, 0));
			case "DT2_PICKAXE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Collect the spare pickaxe", "Digsite cavern",
				"Search the north-east crate for a bronze pickaxe.", new WorldPoint(3414, 9819, 0));
			case "DT2_MINE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Mine the blocked crevice", "Digsite cavern",
				"Mine the rocks in the south-east and squeeze through when ready.", new WorldPoint(3411, 9811, 0));
			case "DT2_GUARDIAN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defeat the Ancient Guardian", "Digsite war room",
				"Bring melee gear and a pickaxe in your inventory to break the guardian’s shield.", new WorldPoint(2783, 6431, 0));
			case "DT2_BANIKAN_DOWN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Speak to Banikan after the fight", "Digsite war room",
				"Report back to Banikan in the war room.", new WorldPoint(2783, 6431, 0));
			case "DT2_GOLEM": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Inspect the golem and its altar", "Digsite war room",
				"Inspect the golem and examine the altar to identify the spell ritual.", new WorldPoint(2783, 6444, 0));
			case "DT2_BLOOD": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Cast Blood Burst on its totem", "Digsite war room",
				"Use Blood Burst or an appropriate stronger Ancient spell on the blood totem.", new WorldPoint(2775, 6445, 0));
			case "DT2_SHADOW": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Cast Shadow Burst on its totem", "Digsite war room",
				"Use Shadow Burst or an appropriate stronger Ancient spell on the shadow totem.", new WorldPoint(2771, 6445, 0));
			case "DT2_SMOKE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Cast Smoke Burst on its totem", "Digsite war room",
				"Use Smoke Burst or an appropriate stronger Ancient spell on the smoke totem.", new WorldPoint(2771, 6439, 0));
			case "DT2_ICE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Cast Ice Burst on its totem", "Digsite war room",
				"Use Ice Burst or an appropriate stronger Ancient spell on the ice totem.", new WorldPoint(2775, 6439, 0));
			case "DT2_CELLS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Collect uncharged cells", "Digsite war room",
				"Search the crate for the uncharged cells.", new WorldPoint(2780, 6440, 0));
			case "DT2_IMBUE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Imbue the cells", "Digsite war room",
				"Use the altar to charge the cells.", new WorldPoint(2773, 6442, 0));
			case "DT2_CHARGE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Power the golem", "Digsite war room",
				"Use the charged cells on the golem.", new WorldPoint(2783, 6444, 0));
			case "DT2_PUZZLE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Solve the golem puzzle", "Digsite war room",
				"Use the golem’s interface and follow the puzzle guide.", new WorldPoint(2783, 6444, 0));
			case "DT2_OPERATE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Operate the golem", "Digsite war room",
				"Operate the repaired golem and review the records.", new WorldPoint(2783, 6444, 0));
			case "DT2_RECORD_V": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Read the record about Vardorvis", "Digsite war room",
				"Search the golem’s Vardorvis record and question Banikan when prompted.", new WorldPoint(2783, 6444, 0));
			case "DT2_RECORD_L": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Read the record about Perseriya", "Digsite war room",
				"Search the golem’s Perseriya record and question Banikan when prompted.", new WorldPoint(2783, 6444, 0));
			case "DT2_RECORD_D": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Read the record about Sucellus", "Digsite war room",
				"Search the golem’s Sucellus record and question Banikan when prompted.", new WorldPoint(2783, 6444, 0));
			case "DT2_RECORD_W": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Read the record about the Whisperer", "Digsite war room",
				"Search the golem’s Whisperer record and question Banikan when prompted.", new WorldPoint(2783, 6444, 0));
			case "DT2_FROST": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Ask the golem about the Frostenhorn", "Digsite war room",
				"Finish the research with Banikan and operate the golem again.", new WorldPoint(2783, 6444, 0));
			case "DT2_V_ELISSA": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Speak to Elissa", "Digsite",
				"Ask Elissa how to find Vardorvis.", new WorldPoint(3378, 3428, 0));
			case "DT2_V_BARUS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Speak to Barus", "Lovakengj",
				"Speak to Barus about the expedition.", new WorldPoint(1459, 3782, 0));
			case "DT2_V_NOTE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Read the potion note", "Kourend Castle",
				"Search the desk and read the potion note.", new WorldPoint(1781, 3619, 0));
			case "DT2_V_DRINK": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Drink the strange potion", "Inventory",
				"Drink the strange potion recovered from the desk in Kourend Castle.", null);
			case "DT2_V_BOAT": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Board the Stranglewood boat", "South of Mount Quidamortem",
				"Board the boat to the Stranglewood and follow the guide through the opening scene.", new WorldPoint(1227, 3470, 0));
			case "DT2_V_KASONDE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Meet Kasonde", "Stranglewood",
				"Follow the Stranglewood guide to reach Kasonde.", new WorldPoint(1191, 3404, 0));
			case "DT2_V_DEFEND": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defend Kasonde", "Stranglewood ruin",
				"Protect Kasonde during the first defence encounter.", new WorldPoint(1191, 3411, 0));
			case "DT2_V_REPORT": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Ask Kasonde about the serum", "Stranglewood",
				"Speak to Kasonde after the first defence.", new WorldPoint(1191, 3404, 0));
			case "DT2_V_HERB": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Gather a Stranglewood herb", "Stranglewood",
				"Gather the herb from a usable bush. Use the guide for the nearest available patch.", new WorldPoint(1155, 3447, 0));
			case "DT2_V_BERRY": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Gather a Stranglewood berry", "Stranglewood",
				"Gather the berry and bring both ingredients to the pyramid.", new WorldPoint(1126, 3323, 0));
			case "DT2_V_DEFEND_HERB": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defend Kasonde in the pyramid", "Stranglewood pyramid",
				"Bring the ingredients to Kasonde and protect him in the pyramid.", new WorldPoint(1183, 9824, 0));
			case "DT2_V_SERUM": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Mix and drink the serum", "Stranglewood pyramid",
				"Get the serum from Kasonde, add the ingredients and drink it before approaching the ritual site.", new WorldPoint(1183, 9824, 0));
			case "DT2_V_BOSS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defeat Vardorvis", "Stranglewood ritual site",
				"Take the ritual-site route and defeat Vardorvis with melee gear.", new WorldPoint(1129, 3419, 0));
			case "DT2_V_KEY": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Recover the temple key", "Stranglewood ritual site",
				"Search the rocks for the key and give it to Kasonde in the pyramid.", new WorldPoint(1118, 3428, 0));
			case "DT2_V_FIGHT_K": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defeat Kasonde", "Stranglewood pyramid",
				"Prepare for and defeat Kasonde after returning the key.", new WorldPoint(1183, 9824, 0));
			case "DT2_V_MEDALLION": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Find Vardorvis’s medallion", "Stranglewood ruin",
				"Question Kasonde, then search the chest he reveals.", new WorldPoint(1196, 3411, 0));
			case "DT2_V_RETURN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Return Vardorvis’s medallion", "Ancient Vault",
				"Return to the north-east statue with the medallion and follow the vault guide.", new WorldPoint(3942, 9636, 1));
			case "DT2_L_TEMPLE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Reach the Temple of the Eye", "Wizards’ Tower",
				"Take the basement portal and follow the guide to the catalytic guardian.", new WorldPoint(3104, 3162, 0));
			case "DT2_L_DEMONS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defeat the demons in the Scar", "The Scar",
				"Enter the Scar and defeat the demons before crossing to the tent.", new WorldPoint(2021, 6433, 0));
			case "DT2_L_PERSTEN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Meet Persten", "The Scar base camp",
				"Cross the stepping stone and speak to Persten.", new WorldPoint(2051, 6443, 0));
			case "DT2_L_TABLET1": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Read the first Scar tablet", "Scar base camp",
				"Enter the first passage and read the tablet when prompted.", new WorldPoint(2043, 6441, 0));
			case "DT2_L_TETHER": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Break the first room’s tether", "Scar chamber one",
				"Follow the guided path to destroy the tether.", new WorldPoint(2196, 6454, 0));
			case "DT2_L_CATALYST": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Solve the catalyst challenge", "Scar chamber one",
				"Complete the catalyst puzzle.", new WorldPoint(2190, 6412, 0));
			case "DT2_L_GROWTH": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Repair and solve the growth lights", "Scar chamber one",
				"Collect the leeches’ lures, repair the growths and solve the lights.", new WorldPoint(2225, 6421, 0));
			case "DT2_L_BOAT1": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Burn the first boat", "Scar chamber one",
				"Collect the key, gunpowder, tinderbox and tablet. Read the tablet, then burn the boat.", new WorldPoint(2235, 6409, 0));
			case "DT2_L_TABLET2": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Read the second Scar tablet", "Scar base camp",
				"Check in with Persten and enter the second passage.", new WorldPoint(2047, 6427, 0));
			case "DT2_L_AXON": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Complete the axon challenge", "Scar chamber two",
				"Use the marked axons to solve the room’s first challenge.", new WorldPoint(1756, 6420, 0));
			case "DT2_L_NERVES": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Complete the nerve challenge", "Scar chamber two",
				"Combine the nerves to unlock the next passage.", new WorldPoint(1782, 6420, 0));
			case "DT2_L_SUMMON": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Complete the summoning challenge", "Scar chamber two",
				"Follow the guide for the summoning room and its enemies.", new WorldPoint(1744, 6457, 0));
			case "DT2_L_BOAT2": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Burn the second boat", "Scar chamber two",
				"Collect the room’s supplies and read its tablet before burning the boat.", new WorldPoint(1787, 6455, 0));
			case "DT2_L_TABLET3": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Read the third Scar tablet", "Scar base camp",
				"Speak to Persten and enter the middle passage.", new WorldPoint(2051, 6434, 0));
			case "DT2_L_MEMORY": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Complete the memory challenge", "Scar chamber three",
				"Repeat the pattern shown by the abyssal growths.", new WorldPoint(1897, 6436, 0));
			case "DT2_L_LEECH": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Complete the light leech challenge", "Scar chamber three",
				"Use the dropped lures and complete the light leech puzzle.", new WorldPoint(1862, 6421, 0));
			case "DT2_L_TREE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Complete the abyssal tree challenge", "Scar chamber three",
				"Follow the guide to defeat the tree room’s monsters and repair the veins.", new WorldPoint(1902, 6411, 0));
			case "DT2_L_BOAT3": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Burn the third boat", "Scar chamber three",
				"Read the final tablet and burn the boat using supplies from the room.", new WorldPoint(1914, 6455, 0));
			case "DT2_L_READY": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Report to Persten after the three rooms", "Scar base camp",
				"Speak to Persten to arrange the boat to the Leviathan.", new WorldPoint(2051, 6443, 0));
			case "DT2_L_BOSS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defeat the Leviathan", "The Scar",
				"Board the boat with a ranged setup, food and a shadow spell for the fight.", new WorldPoint(2091, 6380, 0));
			case "DT2_L_MEDALLION": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Find Perseriya’s medallion", "The Scar shipwreck",
				"Follow Persten to the shipwreck and search the debris.", new WorldPoint(2099, 6374, 0));
			case "DT2_L_RETURN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Return Perseriya’s medallion", "Ancient Vault",
				"Return to the south-east statue with the medallion and follow the vault guide.", new WorldPoint(3942, 9626, 1));
			case "DT2_D_WEISS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Reach the cave by Weiss", "Weiss",
				"Travel to Weiss and enter the cave towards Ghorrock Prison.", new WorldPoint(2867, 3940, 0));
			case "DT2_D_PRISON": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Enter Ghorrock Prison", "Ghorrock Dungeon",
				"Enter the prison and proceed to the capture sequence.", new WorldPoint(2927, 10354, 0));
			case "DT2_D_CELL": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Escape the prison cell", "Ghorrock Prison cell",
				"Talk to the soldier, use the letter and knife, then recover the lockpick to escape.", new WorldPoint(3039, 6368, 0));
			case "DT2_D_GATE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Open the lockpick gate", "Ghorrock Prison",
				"Speak to the assassin and pick the gate lock.", new WorldPoint(2945, 6389, 2));
			case "DT2_D_SAPPHIRE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Recover the sapphire key", "Ghorrock Prison",
				"Use the prison guide and the chest clues to obtain the sapphire key.", new WorldPoint(2980, 6346, 2));
			case "DT2_D_EMERALD": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Recover the emerald key", "Ghorrock Prison",
				"Follow the clues in the administration room to obtain the emerald key.", new WorldPoint(2902, 6445, 2));
			case "DT2_D_RUBY": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Recover the ruby key", "Ghorrock Prison",
				"Follow the arrows and open the chest.", new WorldPoint(2968, 6414, 2));
			case "DT2_D_DIAMOND": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Recover the diamond key", "Ghorrock Prison",
				"Use the prison guide to reach and solve the diamond key chest.", new WorldPoint(2890, 6375, 2));
			case "DT2_D_RECORDS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Retrieve your confiscated equipment", "Ghorrock Prison",
				"Use the diamond key and retrieve your equipment.", new WorldPoint(2899, 6376, 2));
			case "DT2_D_FIREWORK": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Use the firecrackers", "Ghorrock Prison",
				"Speak to the assassin with your gear and light the firecrackers.", new WorldPoint(2972, 6367, 2));
			case "DT2_D_JHALLAN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Survive the Jhallan encounter", "Ghorrock Prison",
				"Use the guide to survive Jhallan’s timed encounter and report to the assassin.", new WorldPoint(2975, 6362, 2));
			case "DT2_D_BOSS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defeat Duke Sucellus", "Ghorrock Prison",
				"Reach the asylum and prepare a poison from the local supplies before fighting Duke Sucellus.", new WorldPoint(3039, 6454, 0));
			case "DT2_D_MEDALLION": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Find Sucellus’s medallion", "Ghorrock Prison",
				"Retrieve the odd key if needed and open the chest after speaking to the assassin.", new WorldPoint(3021, 6420, 0));
			case "DT2_D_RETURN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Return Sucellus’s medallion", "Ancient Vault",
				"Return to the south-west statue with the medallion and follow the vault guide.", new WorldPoint(3932, 9626, 1));
			case "DT2_W_CAMDOZAAL": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Meet Ramarno and Prescott", "Ruins of Camdozaal",
				"Enter Camdozaal and speak to Ramarno and Prescott.", new WorldPoint(3000, 3494, 0));
			case "DT2_W_ROPE": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Attach the rope to the descent", "Ruins of Camdozaal",
				"Use the rope at Prescott’s descent when the guide directs.", new WorldPoint(2922, 5827, 0));
			case "DT2_W_KETLA": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Reach Ketla in Lassar", "Lassar Undercity",
				"Follow the district teleporters and cathedral events to speak to Ketla.", new WorldPoint(2558, 6432, 0));
			case "DT2_W_BLOCKER": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Recover the shadow-blocker schematic", "Lassar Undercity",
				"Unlock the first districts and recover the schematic and keys for Ketla.", new WorldPoint(2606, 6359, 0));
			case "DT2_W_TORCH": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Unlock the basic shadow torch", "Lassar Undercity",
				"Use the guide to retrieve the torch schematic and claim the torch from Ketla.", new WorldPoint(2350, 6359, 0));
			case "DT2_W_IDOL": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Unlock the revitalising idol", "Lassar Undercity",
				"Use the torch to reach the idol schematic and show it to Ketla.", new WorldPoint(2689, 6415, 0));
			case "DT2_W_SUPERIOR": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Unlock the superior shadow torch", "Lassar Undercity",
				"Find the blue key, enter the pub and deliver its schematic to Ketla.", new WorldPoint(2377, 6428, 0));
			case "DT2_W_ANIMA": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Unlock the anima portal", "Lassar Undercity",
				"Use the superior torch to reach the anima portal schematic and bring it to Ketla.", new WorldPoint(2351, 6386, 0));
			case "DT2_W_PERFECT": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Recover the perfected schematic", "Lassar Undercity",
				"Use the white key, follow the remnant clues and return the perfected schematic to Ketla.", new WorldPoint(2645, 6440, 0));
			case "DT2_W_VISION": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Complete the Silent Choir vision", "Lassar Undercity",
				"Follow the remnant memories and escape the vision to unlock the perfected torch.", new WorldPoint(3230, 6304, 0));
			case "DT2_W_BOSS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Enter the cathedral and defeat the Whisperer", "Lassar Undercity",
				"Use the perfected torch to clear the entrance, then prepare a magic setup and defeat the Whisperer.", new WorldPoint(2656, 6370, 0));
			case "DT2_W_MEDALLION": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Find the Whisperer’s medallion", "Lassar Undercity",
				"Search the remains after defeating the Whisperer.", new WorldPoint(2656, 6370, 0));
			case "DT2_W_RETURN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Return the Whisperer’s medallion", "Ancient Vault",
				"Return to the north-west statue with the medallion and follow the vault guide.", new WorldPoint(3932, 9636, 1));
			case "DT2_AMBUSH": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Return with the final medallion", "Ancient Vault entrance",
				"Approach the vault with the final medallion and follow the resulting scene.", new WorldPoint(3511, 2971, 0));
			case "DT2_HAIRPIN": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Search the cell bed", "Mysterious Figure’s hideout",
				"Find the hair clip in the bed.", new WorldPoint(3103, 9246, 0));
			case "DT2_CELL": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Unlock the cell", "Mysterious Figure’s hideout",
				"Use the hair clip to open the cell.", new WorldPoint(3107, 9248, 0));
			case "DT2_GEAR": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Retrieve your equipment", "Mysterious Figure’s hideout",
				"Get your equipment from the chest east of the cell.", new WorldPoint(3115, 9263, 0));
			case "DT2_ALTAR": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Inspect the hideout altar", "Mysterious Figure’s hideout",
				"Investigate the altar west of the cell.", new WorldPoint(3086, 9260, 0));
			case "DT2_STRANGER": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defeat the Mysterious Figure", "Mysterious Figure’s hideout",
				"Bring food and combat gear. Use the quarry portal if returning after leaving.", new WorldPoint(3175, 2887, 0));
			case "DT2_FINAL_MED": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Recover the last medallion", "Mysterious Figure’s hideout",
				"Collect the medallion from the fight or the hideout chest and return to the vault.", new WorldPoint(3115, 9263, 0));
			case "DT2_DESCEND": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Descend into the final chamber", "Ancient Vault",
				"Enter the vault with the final medallion and go down the steps.", new WorldPoint(3169, 6431, 1));
			case "DT2_WIGHTS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Defeat Sliske’s four wights", "Ancient Vault final chamber",
				"Prepare two combat styles and enough supplies for all four wights. The guide follows the active fight.", new WorldPoint(3296, 6444, 0));
			case "DT2_FINISH": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Speak to Azzanadra", "Ancient Vault final chamber",
				"Finish the conversation after the wight gauntlet to claim the quest rewards.", new WorldPoint(3298, 6441, 0));
			case "DT2_LAMPS": return new Definition(QuestHelperQuest.DESERT_TREASURE_II, "Use the ancient reward lamps", "Inventory",
				"Choose Attack, Strength, Defence, Hitpoints, Ranged, Magic or Prayer at level 60 or higher for each 100,000 XP lamp.", null);
			default: throw unknown(name);
		}
	}

	private static Definition definitionsE(String name)
	{
		switch (name)
		{
			case "EL_START": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Meet Lazim", "Desert Quarry",
				"Speak to Lazim north-east of the quarry.", new WorldPoint(3190, 2925, 0));
			case "EL_BASE_STONE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Supply the base sandstone", "Desert Quarry",
				"Speak to Lazim to check the balance. Hand in sandstone until he has exactly 32 kg for the base.", new WorldPoint(3190, 2925, 0));
			case "EL_BASE_CARVE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Carve the base", "Desert Quarry",
				"Chisel the combined 32 kg sandstone block.", new WorldPoint(3190, 2925, 0));
			case "EL_BASE_PLACE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Place the base", "Desert Quarry",
				"Place the finished base on the flat ground and speak to Lazim.", new WorldPoint(3190, 2926, 0));
			case "EL_BODY_STONE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Supply the body sandstone", "Desert Quarry",
				"Speak to Lazim to check the balance. Hand in sandstone until he has exactly 20 kg for the body.", new WorldPoint(3190, 2925, 0));
			case "EL_BODY_CARVE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Carve the body", "Desert Quarry",
				"Chisel the combined 20 kg sandstone block.", new WorldPoint(3190, 2925, 0));
			case "EL_BODY_PLACE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Place the body", "Desert Quarry",
				"Attach the finished body to the base.", new WorldPoint(3190, 2926, 0));
			case "EL_SHAPE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Finish shaping the statue", "Desert Quarry",
				"Use the chisel on the headless statue.", new WorldPoint(3190, 2926, 0));
			case "EL_CHOOSE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Choose a statue head", "Desert Quarry",
				"Ask Lazim which head to carve and remember your choice.", new WorldPoint(3190, 2925, 0));
			case "EL_GRANITE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Get two 5 kg granite blocks", "Desert Quarry",
				"Bring two unnoted 5 kg blocks of granite or mine them at the quarry.", new WorldPoint(3167, 2911, 0));
			case "EL_HEAD": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Carve the statue head", "Desert Quarry",
				"Chisel one 5 kg granite block into the head you chose. Keep the other block for the temple.", new WorldPoint(3190, 2925, 0));
			case "EL_HANDOVER": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Give Lazim the head", "Desert Quarry",
				"Hand over the matching head to advance to the temple.", new WorldPoint(3190, 2925, 0));
			case "EL_ENTER": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Enter the temple", "Enakhra’s Temple entrance",
				"Enter through the opening by the statue, then climb down.", new WorldPoint(3194, 2925, 0));
			case "EL_LAZIM": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Speak to Lazim underground", "Enakhra’s Temple lower floor",
				"Speak to Lazim near the fallen statue.", new WorldPoint(3127, 9324, 0));
			case "EL_LIMBS": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Recover the statue limbs", "Enakhra’s Temple lower floor",
				"Chisel the fallen statue to recover the limbs for the outer doors.", new WorldPoint(3130, 9326, 0));
			case "EL_RECOVER_HEAD": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Retrieve the stone head", "Enakhra’s Temple lower floor",
				"Ask Lazim to return the statue head for the pedestal.", new WorldPoint(3127, 9324, 0));
			case "EL_SIGIL_M": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Collect the M sigil", "Enakhra’s Temple east room",
				"Take the M sigil from the pedestal south of Lazim.", new WorldPoint(3128, 9319, 0));
			case "EL_DOOR_ARM_R": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Open the right-arm door", "Enakhra’s Temple north-east door",
				"Use the right arm on the matching door and watch the flashback.", new WorldPoint(3126, 9337, 0));
			case "EL_SIGIL_Z": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Collect the Z sigil", "Enakhra’s Temple north room",
				"Take the Z sigil from the north pedestal.", new WorldPoint(3097, 9336, 0));
			case "EL_DOOR_LEG_L": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Open the left-leg door", "Enakhra’s Temple north-west door",
				"Use the left leg on the matching door.", new WorldPoint(3079, 9334, 0));
			case "EL_SIGIL_K": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Collect the K sigil", "Enakhra’s Temple west room",
				"Take the K sigil from the west pedestal.", new WorldPoint(3080, 9305, 0));
			case "EL_DOOR_ARM_L": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Open the left-arm door", "Enakhra’s Temple south-west door",
				"Use the left arm on the matching door.", new WorldPoint(3082, 9287, 0));
			case "EL_SIGIL_R": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Collect the R sigil", "Enakhra’s Temple south room",
				"Take the R sigil from the south pedestal.", new WorldPoint(3111, 9288, 0));
			case "EL_DOOR_LEG_R": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Open the right-leg door", "Enakhra’s Temple south-east door",
				"Use the right leg on the matching door.", new WorldPoint(3129, 9290, 0));
			case "EL_CENTRE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Reach the central ladder", "Enakhra’s Temple lower floor",
				"Open a matching sigil door, then climb the ladder in the centre room.", new WorldPoint(3104, 9309, 0));
			case "EL_MOULD": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Make the camel-head mould", "Enakhra’s Temple middle floor",
				"Try the original head on the pedestal, speak to Lazim if prompted, then use soft clay on the pedestal.", new WorldPoint(3104, 9312, 1));
			case "EL_CAMEL": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Carve and place the camel head", "Enakhra’s Temple middle floor",
				"Use the mould and a 5 kg granite block to carve a camel head, then place it on the pedestal.", new WorldPoint(3104, 9312, 1));
			case "EL_FOOD": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Feed Pentyn", "Enakhra’s Temple blood room",
				"Use whole, unburnt food such as bread on Pentyn.", new WorldPoint(3091, 9324, 1));
			case "EL_FIRE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Thaw the fountain", "Enakhra’s Temple ice room",
				"Cast Fire Bolt or stronger on the frozen fountain using the standard spellbook.", new WorldPoint(3092, 9308, 1));
			case "EL_AIR": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Clear the blocked furnace", "Enakhra’s Temple smoke room",
				"Cast Wind Bolt or stronger on the furnace using the standard spellbook.", new WorldPoint(3116, 9323, 1));
			case "EL_LOG": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Light the normal-log brazier", "Enakhra’s Temple shadow room",
				"Use a regular log on the south-west brazier.", new WorldPoint(3114, 9306, 1));
			case "EL_OAK": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Light the oak brazier", "Enakhra’s Temple shadow room",
				"Use an oak log on the south brazier.", new WorldPoint(3116, 9306, 1));
			case "EL_WILLOW": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Light the willow brazier", "Enakhra’s Temple shadow room",
				"Use a willow log on the south-east brazier.", new WorldPoint(3118, 9306, 1));
			case "EL_MAPLE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Light the maple brazier", "Enakhra’s Temple shadow room",
				"Use a maple log on the north-west brazier.", new WorldPoint(3114, 9309, 1));
			case "EL_CANDLE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Light the candle brazier", "Enakhra’s Temple shadow room",
				"Use a lit ordinary candle on the north brazier.", new WorldPoint(3116, 9309, 1));
			case "EL_COAL": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Light the coal brazier", "Enakhra’s Temple shadow room",
				"Use coal on the north-east brazier.", new WorldPoint(3118, 9309, 1));
			case "EL_BARRIER": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Go through the opened barrier", "Enakhra’s Temple middle floor",
				"Cross the magic barrier and climb the north ladder.", new WorldPoint(3104, 9319, 1));
			case "EL_BONEGUARD": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Defeat the Boneguard", "Enakhra’s Temple upper floor",
				"Cast Crumble Undead until the Boneguard falls.", new WorldPoint(3104, 9307, 2));
			case "EL_BONES": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Reach the final chamber", "Enakhra’s Temple upper floor",
				"Climb over the pile of bones then go down the stone ladder.", new WorldPoint(3105, 9300, 2));
			case "EL_PROTECT": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Speak to Akthanakos safely", "Enakhra’s Temple final chamber",
				"Activate Protect from Melee before speaking to Akthanakos. Keep enough Prayer points for about five seconds.", new WorldPoint(3105, 9297, 1));
			case "EL_RUBBLE": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Get wall-repair sandstone", "Enakhra’s Temple final chamber",
				"Take a 5 kg sandstone block from the rubble by the wall.", new WorldPoint(3108, 9295, 1));
			case "EL_REPAIR": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Fill the damaged wall", "Enakhra’s Temple final chamber",
				"Use a 5 kg sandstone block to repair the damaged wall.", new WorldPoint(3107, 9291, 1));
			case "EL_TRIM": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Trim the repaired wall", "Enakhra’s Temple final chamber",
				"Use the chisel on the repaired wall.", new WorldPoint(3107, 9291, 1));
			case "EL_FINISH": return new Definition(QuestHelperQuest.ENAKHRAS_LAMENT, "Finish with Akthanakos", "Enakhra’s Temple final chamber",
				"Speak to Akthanakos after trimming the wall.", new WorldPoint(3105, 9297, 1));
			case "EYES_START": return new Definition(QuestHelperQuest.THE_EYES_OF_GLOUPHRIE, "Meet Brimstail", "Tree Gnome Stronghold",
				"Enter Brimstail's cave and inspect the devices.", new WorldPoint(2404, 3419, 0));
			case "EYES_HAZELMERE": return new Definition(QuestHelperQuest.THE_EYES_OF_GLOUPHRIE, "Speak to Hazelmere again", "Hazelmere's house",
				"Consult Hazelmere about the illusion.", new WorldPoint(2677, 3087, 0));
			case "EYES_REPAIR": return new Definition(QuestHelperQuest.THE_EYES_OF_GLOUPHRIE, "Repair the machine", "Brimstail's cave",
				"Bring the repair supplies to Brimstail.", new WorldPoint(2404, 3419, 0));
			case "EYES_MACHINE": return new Definition(QuestHelperQuest.THE_EYES_OF_GLOUPHRIE, "Decode the machine", "Brimstail's cave",
				"Use the guide to solve the token puzzle and operate the machine.", new WorldPoint(2404, 3419, 0));
			case "EYES_CREATURES": return new Definition(QuestHelperQuest.THE_EYES_OF_GLOUPHRIE, "Defeat the disguised creatures", "Tree Gnome Stronghold",
				"Use the guide for the six creature locations.", new WorldPoint(2404, 3419, 0));
			case "EYES_REPORT": return new Definition(QuestHelperQuest.THE_EYES_OF_GLOUPHRIE, "Report to King Narnode", "Grand Tree",
				"Speak to the king to finish the quest.", new WorldPoint(2465, 3496, 0));
			case "EGG_START": return new Definition(QuestHelperQuest.SCRAMBLED, "Meet Alan at Tal Teok Temple", "Tal Teok Temple",
				"Meet Alan at Tal Teok Temple.", new WorldPoint(1247, 3167, 0));
			case "EGG_KING": return new Definition(QuestHelperQuest.SCRAMBLED, "Tell King what happened at the temple", "Tal Teklan",
				"Tell King what happened at the temple.", new WorldPoint(1224, 3119, 0));
			case "EGG_HELP": return new Definition(QuestHelperQuest.SCRAMBLED, "Help King's three companions", "Tal Teklan",
				"Help King's three companions.", new WorldPoint(1224, 3119, 0));
			case "EGG_RETURN_HELPERS": return new Definition(QuestHelperQuest.SCRAMBLED, "Meet the companions at the temple", "Tal Teok Temple",
				"Return to King's companions at the temple.", new WorldPoint(1247, 3166, 0));
			case "EGG_GATHER": return new Definition(QuestHelperQuest.SCRAMBLED, "Collect the three eggs", "Tal Teok Temple",
				"Collect the three eggs.", new WorldPoint(1247, 3166, 0));
			case "EGG_JUDGE": return new Definition(QuestHelperQuest.SCRAMBLED, "Bring the eggs for judging", "Tal Teok Temple",
				"Bring the eggs for judging.", new WorldPoint(1247, 3166, 0));
			case "EGG_REASSESS": return new Definition(QuestHelperQuest.SCRAMBLED, "Speak to the companions after judging", "Tal Teok Temple",
				"Speak to King's companions after judging the eggs.", new WorldPoint(1247, 3166, 0));
			case "EGG_REPAIR": return new Definition(QuestHelperQuest.SCRAMBLED, "Reassemble the egg", "Tal Teok Temple",
				"Reassemble the egg.", new WorldPoint(1247, 3166, 0));
			case "EGG_FINISH": return new Definition(QuestHelperQuest.SCRAMBLED, "Report to King and Alan", "Tal Teok Temple",
				"Report to King and Alan.", new WorldPoint(1247, 3166, 0));
			case "ERNEST_START": return new Definition(QuestHelperQuest.ERNEST_THE_CHICKEN, "Speak to Veronica", "Draynor Manor gates",
				"Speak to Veronica.", new WorldPoint(3109, 3329, 0));
			case "ERNEST_GAUGE": return new Definition(QuestHelperQuest.ERNEST_THE_CHICKEN, "Recover the pressure gauge", "Draynor Manor fountain",
				"Find the fish food and poison inside. Use the prepared food on the fountain and recover the gauge.", new WorldPoint(3088, 3335, 0));
			case "ERNEST_TUBE": return new Definition(QuestHelperQuest.ERNEST_THE_CHICKEN, "Find the key and rubber tube", "Draynor Manor compost heap",
				"Dig in the compost with a spade and use the key to recover the tube in the manor.", new WorldPoint(3085, 3361, 0));
			case "ERNEST_OIL": return new Definition(QuestHelperQuest.ERNEST_THE_CHICKEN, "Recover the oil can", "Draynor Manor basement entrance",
				"Use the embedded guide for the basement levers and collect the oil can.", new WorldPoint(3092, 3362, 0));
			case "ERNEST_FINISH": return new Definition(QuestHelperQuest.ERNEST_THE_CHICKEN, "Deliver the three parts", "Draynor Manor staircase",
				"Bring the parts to Professor Oddenstein upstairs.", new WorldPoint(3109, 3364, 0));
			case "ERNEST_LAMP": return new Definition(QuestHelperQuest.ERNEST_THE_CHICKEN, "Use Veronica's reward lamp", "Inventory",
				"Rub the carried 500 XP lamp and choose a skill.", null);
			case "EAD_START": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Ask Sanfew about goutweed", "Taverley herblore shop",
				"Talk to Sanfew upstairs.", new WorldPoint(2899, 3429, 0));
			case "EAD_FIRST": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Find Eadgar", "Trollheim",
				"Get Eadgar out of prison if needed and speak to him in his cave.", new WorldPoint(2893, 3673, 0));
			case "EAD_COOK": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Ask Burntmeat about goutweed", "Troll Stronghold",
				"Talk to Burntmeat in the kitchen.", new WorldPoint(2839, 3690, 0));
			case "EAD_IDEA": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Make a plan with Eadgar", "Trollheim",
				"Return to Eadgar to arrange the disguise.", new WorldPoint(2893, 3673, 0));
			case "EAD_ZOO": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Collect a drunk parrot", "East Ardougne Zoo",
				"Ask Parroty Pete about the parrot. Use vodka on pineapple chunks and give the result to a parrot.", new WorldPoint(2612, 3285, 0));
			case "EAD_PARROT": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Take the parrot to Eadgar", "Trollheim",
				"Bring the drunk parrot to Eadgar.", new WorldPoint(2893, 3673, 0));
			case "EAD_RACK": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Hide the parrot", "Troll Stronghold prison",
				"Put the parrot on the prison rack.", new WorldPoint(2839, 3690, 0));
			case "EAD_ROBE": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Get a dirty robe from Tegid", "South Taverley",
				"Ask Tegid for a dirty robe.", new WorldPoint(2910, 3417, 0));
			case "EAD_SUPPLIES": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Deliver the disguise ingredients", "Trollheim",
				"Bring the robe, ten grain, five raw chickens and one ordinary log. Check the journal for any delivery already recorded.", new WorldPoint(2893, 3673, 0));
			case "EAD_POTION": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Make the troll potion", "Trollheim",
				"Dry a troll thistle, grind it and mix it with an unfinished ranarr potion. Give the potion to Eadgar.", new WorldPoint(2893, 3673, 0));
			case "EAD_FETCH": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Fetch the trained parrot", "Troll Stronghold prison",
				"Retrieve the parrot when the guide signals that it is ready.", new WorldPoint(2839, 3690, 0));
			case "EAD_MAN": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Collect the fake man", "Trollheim",
				"Bring the trained parrot back to Eadgar.", new WorldPoint(2893, 3673, 0));
			case "EAD_DISTRACT": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Distract Burntmeat", "Troll Stronghold",
				"Take the fake man to Burntmeat.", new WorldPoint(2839, 3690, 0));
			case "EAD_GOUTWEED": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Steal goutweed", "Troll Stronghold storeroom",
				"Get the storeroom key from the kitchen drawers, then avoid the guards and take goutweed.", new WorldPoint(2839, 3690, 0));
			case "EAD_FINISH": return new Definition(QuestHelperQuest.EADGARS_RUSE, "Bring goutweed to Sanfew", "Taverley herblore shop",
				"Take goutweed to Sanfew upstairs to unlock Trollheim Teleport.", new WorldPoint(2899, 3429, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsF(String name)
	{
		switch (name)
		{
			case "FEUD_START": return new Definition(QuestHelperQuest.THE_FEUD, "Speak to Ali Morrisane", "Al Kharid",
				"Take Ali Morrisane’s request to find his nephew.", new WorldPoint(3304, 3211, 0));
			case "FEUD_GEAR": return new Definition(QuestHelperQuest.THE_FEUD, "Buy the disguise pieces", "Ali’s Discount Wares, Al Kharid",
				"Get the fake beard and Kharidian headpiece if they are missing.", new WorldPoint(3304, 3211, 0));
			case "FEUD_LOCAL_GEAR": return new Definition(QuestHelperQuest.THE_FEUD, "Replace the disguise pieces in town", "Pollnivneach general store",
				"Get missing disguise pieces from the market seller.", new WorldPoint(3351, 2976, 0));
			case "FEUD_DISGUISE": return new Definition(QuestHelperQuest.THE_FEUD, "Make the desert disguise", "Inventory",
				"Combine the fake beard and Kharidian headpiece.", null);
			case "FEUD_BEER": return new Definition(QuestHelperQuest.THE_FEUD, "Ask Drunken Ali about the missing man", "Pollnivneach tavern",
				"Buy any beer still needed and speak to Drunken Ali between drinks.", new WorldPoint(3360, 2957, 0));
			case "FEUD_MENAPHITE": return new Definition(QuestHelperQuest.THE_FEUD, "Hear the Menaphites’ side", "Pollnivneach, Menaphite tent",
				"Ask a Menaphite about the missing camel.", new WorldPoint(3347, 2955, 0));
			case "FEUD_BANDIT": return new Definition(QuestHelperQuest.THE_FEUD, "Hear the bandits’ side", "North Pollnivneach",
				"Ask a bandit about the dispute.", new WorldPoint(3362, 2993, 0));
			case "FEUD_CAMELS": return new Definition(QuestHelperQuest.THE_FEUD, "Offer 500 coins for the camels", "Pollnivneach camel pen",
				"Negotiate for both camels with Ali the Camel Man.", new WorldPoint(3350, 2966, 0));
			case "FEUD_BANDIT_DEAL": return new Definition(QuestHelperQuest.THE_FEUD, "Report the deal to the bandits", "North Pollnivneach",
				"Tell the bandits the Menaphites agreed to return their camel.", new WorldPoint(3362, 2993, 0));
			case "FEUD_MENAPHITE_DEAL": return new Definition(QuestHelperQuest.THE_FEUD, "Report the deal to the Menaphites", "Pollnivneach, Menaphite tent",
				"Tell the Menaphites the bandits agreed to return their camel.", new WorldPoint(3347, 2955, 0));
			case "FEUD_OPERATOR": return new Definition(QuestHelperQuest.THE_FEUD, "Get the first job from Ali the Operator", "South Pollnivneach",
				"Talk to the Operator about working for the Menaphites.", new WorldPoint(3332, 2948, 0));
			case "FEUD_PICKPOCKET": return new Definition(QuestHelperQuest.THE_FEUD, "Pickpocket the first villager", "Pollnivneach",
				"Pick an ordinary villager’s pocket.", new WorldPoint(3356, 2962, 0));
			case "FEUD_URCHIN": return new Definition(QuestHelperQuest.THE_FEUD, "Pickpocket the distracted villager", "Pollnivneach tavern area",
				"Pay an urchin if needed and pickpocket the highlighted villager from behind.", new WorldPoint(3356, 2962, 0));
			case "FEUD_BLACKJACK": return new Definition(QuestHelperQuest.THE_FEUD, "Get an oak blackjack", "South Pollnivneach",
				"Ask Ali the Operator for advice and take the blackjack.", new WorldPoint(3332, 2948, 0));
			case "FEUD_KNOCKOUT": return new Definition(QuestHelperQuest.THE_FEUD, "Pickpocket the third villager", "Pollnivneach",
				"Wield the oak blackjack, lure a villager away, knock them out and pick their pocket.", new WorldPoint(3356, 2962, 0));
			case "FEUD_HEIST": return new Definition(QuestHelperQuest.THE_FEUD, "Collect the mayor’s house key", "South Pollnivneach",
				"Report the three pickpockets and accept the Operator’s next job.", new WorldPoint(3332, 2948, 0));
			case "FEUD_HIDE": return new Definition(QuestHelperQuest.THE_FEUD, "Watch the mayor’s villa from the cactus", "Pollnivneach villa",
				"Wear the disguise and suitable gloves, then hide until the coast is clear.", new WorldPoint(3364, 2968, 0));
			case "FEUD_SAFE": return new Definition(QuestHelperQuest.THE_FEUD, "Take the jewels from the safe", "Pollnivneach villa",
				"Use the key, go upstairs and reveal the safe behind the painting. Leave one slot for the jewels.", new WorldPoint(3371, 2971, 1));
			case "FEUD_JEWELS": return new Definition(QuestHelperQuest.THE_FEUD, "Deliver the jewels", "South Pollnivneach",
				"Return to Ali the Operator with the jewels.", new WorldPoint(3332, 2948, 0));
			case "FEUD_TRAITOR": return new Definition(QuestHelperQuest.THE_FEUD, "Identify the traitor", "Pollnivneach, Menaphite tent",
				"Ask a Menaphite about the traitor and report back to the Operator.", new WorldPoint(3347, 2955, 0));
			case "FEUD_BARMAN": return new Definition(QuestHelperQuest.THE_FEUD, "Ask the barman about Traitorous Ali", "Pollnivneach tavern",
				"Find out about the drink at Traitorous Ali’s table.", new WorldPoint(3361, 2956, 0));
			case "FEUD_HAG": return new Definition(QuestHelperQuest.THE_FEUD, "Ask Ali the Hag for help", "North Pollnivneach",
				"Ask what she needs for the quest potion.", new WorldPoint(3345, 2986, 0));
			case "FEUD_CHARM": return new Definition(QuestHelperQuest.THE_FEUD, "Get the snake-catching kit", "Pollnivneach",
				"Put a coin in the snake charmer’s money pot for the charm and basket.", new WorldPoint(3355, 2953, 0));
			case "FEUD_SNAKE": return new Definition(QuestHelperQuest.THE_FEUD, "Catch a snake", "West Pollnivneach",
				"Use the charm on a snake with the basket ready.", new WorldPoint(3332, 2958, 0));
			case "FEUD_SNAKE_HANDIN": return new Definition(QuestHelperQuest.THE_FEUD, "Bring the snake to the Hag", "North Pollnivneach",
				"Give her the full basket.", new WorldPoint(3345, 2986, 0));
			case "FEUD_SAUCE": return new Definition(QuestHelperQuest.THE_FEUD, "Get red-hot sauce", "Pollnivneach kebab shop",
				"Ask Ali the Kebab Seller for his sauce.", new WorldPoint(3352, 2975, 0));
			case "FEUD_DUNG": return new Definition(QuestHelperQuest.THE_FEUD, "Collect a bucket of Ugthanki dung", "Pollnivneach camel pen",
				"Use the sauce on the trough and fill a bucket from the brown pile.", new WorldPoint(3343, 2960, 0));
			case "FEUD_DUNG_HANDIN": return new Definition(QuestHelperQuest.THE_FEUD, "Bring the dung to the Hag", "North Pollnivneach",
				"Give the Hag the bucket to finish the quest potion.", new WorldPoint(3345, 2986, 0));
			case "FEUD_DRINK": return new Definition(QuestHelperQuest.THE_FEUD, "Use the Hag’s potion on the quest drink", "Pollnivneach tavern",
				"Use the quest item on Traitorous Ali’s glass.", new WorldPoint(3356, 2957, 0));
			case "FEUD_REPORT": return new Definition(QuestHelperQuest.THE_FEUD, "Report to the Operator", "South Pollnivneach",
				"Tell the Operator what happened at the tavern.", new WorldPoint(3332, 2948, 0));
			case "FEUD_TOUGH_GUY": return new Definition(QuestHelperQuest.THE_FEUD, "Defeat the Menaphite tough guy", "Pollnivneach, Menaphite tent",
				"Speak to the leader and fight the tough guy. The chair can be used as a safespot.", new WorldPoint(3347, 2955, 0));
			case "FEUD_CHAMPION": return new Definition(QuestHelperQuest.THE_FEUD, "Defeat the bandit champion", "North Pollnivneach",
				"Talk to a villager, then the bandit leader, and defeat the champion.", new WorldPoint(3353, 3002, 0));
			case "FEUD_MAYOR": return new Definition(QuestHelperQuest.THE_FEUD, "Speak to the mayor", "Pollnivneach",
				"Speak to a villager and then the mayor.", new WorldPoint(3360, 2972, 0));
			case "FEUD_FINISH": return new Definition(QuestHelperQuest.THE_FEUD, "Claim the reward from Ali Morrisane", "Al Kharid",
				"Report back to Ali Morrisane.", new WorldPoint(3304, 3211, 0));
			case "FA_START": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Talk to Lady Servil", "North-west of Fight Arena",
				"Agree to rescue the Servils.", FightArenaProgress.LADY);
			case "FA_ARMOUR": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Get the missing Khazard disguise", "North of Fight Arena",
				"Search the chest in the north-eastern building for the helmet and platebody.", new WorldPoint(2613, 3189, 0));
			case "FA_GUARD": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Talk to the prison guard", "Fight Arena prison",
				"Wear the Khazard helmet and platebody and ask the guard about the captives.", FightArenaProgress.PRISON);
			case "FA_BREW": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Buy Khali brew", "Fight Arena pub",
				"Buy a Khali brew for five coins.", new WorldPoint(2567, 3140, 0));
			case "FA_BRIBE": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Bring Khali brew to the guard", "Fight Arena prison",
				"Take the brew to the guard while wearing the disguise.", FightArenaProgress.PRISON);
			case "FA_KEYS": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Recover the cell keys", "Fight Arena prison",
				"Ask the guard for another set of cell keys.", FightArenaProgress.PRISON);
			case "FA_FREE": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Unlock Sammy’s cell", "Fight Arena prison",
				"Use the keys on Sammy’s door and go into the arena prepared to fight.", new WorldPoint(2617, 3167, 0));
			case "FA_REENTER": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Return to the arena", "Fight Arena prison entrance",
				"Speak to the Khazard guard by the prison door to resume the current round.", FightArenaProgress.ENTRANCE);
			case "FA_OGRE": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Defeat the Khazard ogre", "Fight Arena",
				"Fight the ogre. The skeletons provide cover for ranged or magic.", FightArenaProgress.ARENA);
			case "FA_SURRENDER": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Speak to General Khazard", "Fight Arena",
				"Finish Khazard’s dialogue after defeating the ogre.", FightArenaProgress.ARENA);
			case "FA_HENGRAD": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Speak to Hengrad", "Fight Arena cell",
				"Speak to Hengrad so the guard brings you back to the arena.", FightArenaProgress.ARENA);
			case "FA_SCORPION": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Defeat the Khazard scorpion", "Fight Arena",
				"Fight the scorpion. Use the skeleton safespot if attacking from range.", FightArenaProgress.ARENA);
			case "FA_BOUNCER": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Defeat Bouncer", "Fight Arena",
				"Fight Bouncer from the safespot or use Protect from Melee in close combat.", FightArenaProgress.ARENA);
			case "FA_EXIT": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Leave after defeating Bouncer", "Fight Arena exit",
				"Use Quick-escape. The fight with General Khazard is optional.", FightArenaProgress.ARENA);
			case "FA_FINISH": return new Definition(QuestHelperQuest.FIGHT_ARENA, "Report to Lady Servil", "North-west of Fight Arena",
				"Tell Lady Servil that the Servils escaped.", FightArenaProgress.LADY);
			case "FINISH_COOK": return new Definition(QuestHelperQuest.COOKS_ASSISTANT, "Cook · Hand in supplies", "Lumbridge Castle kitchen",
				"Gather the remaining ingredients and return to the Cook.", Stop.MEET_COOK.destination);
			case "FALL_START": return new Definition(QuestHelperQuest.WATERFALL_QUEST, "Talk to Almera and Hudon", "Baxtorian Falls",
				"Take the raft from Almera's house and speak to Hudon.", new WorldPoint(2509, 3494, 0));
			case "FALL_BOOK": return new Definition(QuestHelperQuest.WATERFALL_QUEST, "Read Hadley's book", "Hadley's house",
				"Reach Hadley's bookcase and read about Baxtorian.", new WorldPoint(2518, 3428, 0));
			case "FALL_PEBBLE": return new Definition(QuestHelperQuest.WATERFALL_QUEST, "Recover Glarial's pebble", "Tree Gnome Village",
				"Go to the village dungeon and speak to Golrie.", new WorldPoint(2533, 3155, 0));
			case "FALL_TOMB": return new Definition(QuestHelperQuest.WATERFALL_QUEST, "Recover the amulet and urn", "Glarial's Tomb",
				"Bring the pebble and comply with the tomb's equipment restrictions.", new WorldPoint(2559, 3445, 0));
			case "FALL_ENTRY": return new Definition(QuestHelperQuest.WATERFALL_QUEST, "Enter the waterfall", "Baxtorian Falls",
				"Take the amulet, urn, rope and runes into the falls.", new WorldPoint(2509, 3494, 0));
			case "FALL_PILLARS": return new Definition(QuestHelperQuest.WATERFALL_QUEST, "Complete the waterfall pillars", "Waterfall dungeon",
				"Use the guide for the locked doors and six pillars.", new WorldPoint(2511, 3464, 0));
			case "FALL_CHALICE": return new Definition(QuestHelperQuest.WATERFALL_QUEST, "Use the urn on the chalice", "Waterfall dungeon",
				"Use Glarial's urn on the chalice to finish the quest.", new WorldPoint(2511, 3464, 0));
			case "FROG_START": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Meet Marcellus", "Locus Oasis",
				"Meet Marcellus.", new WorldPoint(1683, 2973, 0));
			case "FROG_TALK": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Speak to both groups of frogs", "Locus Oasis",
				"Speak to both groups of frogs.", new WorldPoint(1694, 2996, 0));
			case "FROG_PAD": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Chop the orange tree and sabotage the lily pad", "Locus Oasis",
				"Chop the orange tree and sabotage the lily pad.", new WorldPoint(1695, 2980, 0));
			case "FROG_REPORT": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Start the frog election", "Locus Oasis",
				"Speak to Gary or Sue to start the election.", new WorldPoint(1694, 2996, 0));
			case "FROG_OFFER": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Take the offer to Marcellus", "Locus Oasis",
				"Tell Marcellus what the frogs offered.", new WorldPoint(1683, 2973, 0));
			case "FROG_BLAME": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Discuss the flies with Gary or Sue", "Locus Oasis",
				"Return to Gary or Sue to discuss the flies.", new WorldPoint(1694, 2996, 0));
			case "FROG_PLUSH": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Recover the plush toy", "Locus Oasis",
				"Recover the plush toy from Marcellus’s chest.", new WorldPoint(1676, 2974, 0));
			case "FROG_PLANT": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Plant the plush toy", "Locus Oasis",
				"Plant the plush toy in the capybara dung.", new WorldPoint(1694, 2976, 0));
			case "FROG_FIGHT": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Defeat Cuthbert", "Locus Oasis",
				"Defeat Cuthbert.", new WorldPoint(1688, 2977, 0));
			case "FROG_RECONCILE": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Report back to Marcellus", "Locus Oasis",
				"Speak to Marcellus after defeating Cuthbert.", new WorldPoint(1683, 2973, 0));
			case "FROG_FINISH": return new Definition(QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, "Resolve the dispute with Gary or Sue", "Locus Oasis",
				"Speak to Gary or Sue to finish the quest.", new WorldPoint(1694, 2996, 0));
			case "FAVOUR_START": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Meet Yanni Salika", "Shilo Village",
				"Meet Yanni Salika.", new WorldPoint(2836, 2983, 0));
			case "FAVOUR_FORESTER": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Collect the forester's axe", "South of Shilo Village",
				"Collect the forester's axe.", new WorldPoint(2861, 2942, 0));
			case "FAVOUR_BRIAN": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Take the axe to Brian", "Port Sarim",
				"Take the axe to Brian.", new WorldPoint(3027, 3249, 0));
			case "FAVOUR_AGGIE": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Speak to Aggie", "Draynor Village",
				"Speak to Aggie.", new WorldPoint(3086, 3258, 0));
			case "FAVOUR_HAM": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Ask Johanhus for help", "H.A.M. hideout entrance",
				"Ask Johanhus for help.", new WorldPoint(3166, 3252, 0));
			case "FAVOUR_FRED": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Speak to Fred", "North Lumbridge",
				"Speak to Fred.", new WorldPoint(3190, 3273, 0));
			case "FAVOUR_SETH": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Speak to Seth Groats", "Lumbridge chicken farm",
				"Speak to Seth Groats.", new WorldPoint(3228, 3291, 0));
			case "FAVOUR_HORVIK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Deliver three steel bars", "Varrock armour shop",
				"Deliver three steel bars.", new WorldPoint(3229, 3437, 0));
			case "FAVOUR_APOTH": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Request the medicine", "Varrock Apothecary",
				"Request the medicine.", new WorldPoint(3196, 3404, 0));
			case "FAVOUR_TASSIE": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Speak to Tassie", "Barbarian Village pottery",
				"Speak to Tassie.", new WorldPoint(3085, 3409, 0));
			case "FAVOUR_DWARF": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Meet Hammerspike", "Dwarven Mine entrance",
				"Meet Hammerspike.", new WorldPoint(3019, 3450, 0));
			case "FAVOUR_SANFEW": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Get Sanfew's tea recipe", "Taverley herblore shop",
				"Get Sanfew's tea recipe.", new WorldPoint(2899, 3429, 0));
			case "FAVOUR_TEA": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Prepare Guthix rest", "Taverley",
				"Use the guide to prepare Guthix rest with 18 Herblore and take it to Captain Bleemadge.", new WorldPoint(2899, 3429, 0));
			case "FAVOUR_CAPTAIN": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Arrange Sanfew's transport", "White Wolf Mountain",
				"Arrange Sanfew's transport.", new WorldPoint(2847, 3498, 0));
			case "FAVOUR_ARHEIN": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Speak to Arhein", "Catherby",
				"Speak to Arhein.", new WorldPoint(2804, 3432, 0));
			case "FAVOUR_SEER": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Investigate Petra's disappearance", "Seers' Village",
				"Investigate Petra's disappearance.", new WorldPoint(2702, 3473, 0));
			case "FAVOUR_WIZARD": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Ask Cromperty to free Petra", "East Ardougne",
				"Ask Cromperty to free Petra.", new WorldPoint(2684, 3323, 0));
			case "FAVOUR_TINDEL": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Speak to Tindel", "Port Khazard",
				"Speak to Tindel.", new WorldPoint(2678, 3153, 0));
			case "FAVOUR_RANTZ": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Speak to Rantz", "Eastern Feldip Hills",
				"Speak to Rantz.", new WorldPoint(2631, 2969, 0));
			case "FAVOUR_LIGHTS": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Repair the glider landing lights", "Feldip Hills landing site",
				"Repair the glider landing lights.", new WorldPoint(2542, 2968, 0));
			case "FAVOUR_RANTZ_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Take the mattress to Rantz", "Eastern Feldip Hills",
				"Take the mattress to Rantz.", new WorldPoint(2631, 2975, 0));
			case "FAVOUR_TINDEL_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Deliver the mattress", "Port Khazard",
				"Deliver the mattress.", new WorldPoint(2678, 3153, 0));
			case "FAVOUR_WIZARD_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Return the iron oxide", "East Ardougne",
				"Return the iron oxide.", new WorldPoint(2684, 3323, 0));
			case "FAVOUR_SLAGILITH": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Defeat Slagilith and free Petra", "Goblin Cave entrance",
				"Use the guide to reach Petra from the Fishing Guild cave entrance. Bring a pickaxe.", new WorldPoint(2624, 3393, 0));
			case "FAVOUR_VANE": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Repair the weather vane", "Seers' Village",
				"Repair the weather vane.", new WorldPoint(2702, 3473, 0));
			case "FAVOUR_ARHEIN_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Deliver the weather report", "Catherby",
				"Deliver the weather report.", new WorldPoint(2804, 3432, 0));
			case "FAVOUR_CAPTAIN_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Report to Captain Bleemadge", "White Wolf Mountain",
				"Report to Captain Bleemadge.", new WorldPoint(2847, 3498, 0));
			case "FAVOUR_SANFEW_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Report to Sanfew", "Taverley herblore shop",
				"Report to Sanfew.", new WorldPoint(2899, 3429, 0));
			case "FAVOUR_GANG": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Deal with the dwarf gang", "Dwarven Mine entrance",
				"Deal with the dwarf gang.", new WorldPoint(3019, 3450, 0));
			case "FAVOUR_TASSIE_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Learn to make pot lids", "Barbarian Village pottery",
				"Learn to make pot lids.", new WorldPoint(3085, 3409, 0));
			case "FAVOUR_POT": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Make the airtight pot", "Barbarian Village pottery",
				"Make the pot lid with 25 Crafting and take the airtight pot to the Apothecary.", new WorldPoint(3085, 3409, 0));
			case "FAVOUR_HORVIK_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Deliver the cages and medicine", "Varrock armour shop",
				"Deliver the cages and medicine.", new WorldPoint(3229, 3437, 0));
			case "FAVOUR_SETH_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Take the chicken cages to Seth", "Lumbridge chicken farm",
				"Take the chicken cages to Seth.", new WorldPoint(3228, 3291, 0));
			case "FAVOUR_HAM_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Report to Johanhus", "H.A.M. hideout entrance",
				"Report to Johanhus.", new WorldPoint(3166, 3252, 0));
			case "FAVOUR_AGGIE_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Report to Aggie", "Draynor Village",
				"Report to Aggie.", new WorldPoint(3086, 3258, 0));
			case "FAVOUR_BRIAN_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Collect the sharpened axe", "Port Sarim",
				"Collect the sharpened axe.", new WorldPoint(3027, 3249, 0));
			case "FAVOUR_FORESTER_BACK": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Return the sharpened axe", "South of Shilo Village",
				"Return the sharpened axe.", new WorldPoint(2861, 2942, 0));
			case "FAVOUR_FINISH": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Deliver the red mahogany to Yanni", "Shilo Village",
				"Speak to Yanni to hand in the log or reclaim any outstanding lamps.", new WorldPoint(2836, 2983, 0));
			case "FAVOUR_LAMPS": return new Definition(QuestHelperQuest.ONE_SMALL_FAVOUR, "Spend Yanni's reward lamps", "Inventory",
				"Use the remaining reward lamps for 10,000 XP each in an eligible skill.", null);
			case "FT1_START": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Ask Martin about his crops", "Draynor Market",
				"Talk to Martin the Master Gardener.", new WorldPoint(3078, 3256, 0));
			case "FT1_FARMERS": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Ask five gardeners about crop failures", "Asgarnia and Misthalin",
				"Visit five gardeners, then report back to Martin. Open the quest journal if the guide needs to recover previous conversations.", new WorldPoint(3078, 3256, 0));
			case "FT1_GODFATHER": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Ask the Fairy Godfather about the queen", "Zanaris throne room",
				"Take your fairy staff and speak to the Fairy Godfather.", new WorldPoint(2447, 4430, 0));
			case "FT1_NUFF": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Find Fairy Nuff", "North-west Zanaris",
				"Speak to Fairy Nuff and collect the symptoms list.", new WorldPoint(2386, 4472, 0));
			case "FT1_ZANDAR": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Show the symptoms to Zandar", "Dark Wizards' Tower",
				"Take the symptoms list to Zandar upstairs.", new WorldPoint(2908, 3335, 0));
			case "FT1_SKULL": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Dig for a skull", "Draynor Manor",
				"Take a spade and dig at the grave north of the manor.", new WorldPoint(3106, 3383, 0));
			case "FT1_MORTIFER": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Learn which ingredients Mortifer needs", "West of Port Sarim",
				"Bring the skull to Malignius Mortifer. He assigns three ingredients to this character.", new WorldPoint(2991, 3270, 0));
			case "FT1_ENCHANT": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Enchant the secateurs", "Nature Spirit grotto",
				"Bring secateurs, a Ghostspeak amulet and Mortifer's three assigned ingredients to Filliman.", new WorldPoint(3440, 3337, 0));
			case "FT1_FIGHT": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Defeat Tanglefoot", "South Zanaris",
				"Use the magic secateurs to defeat Tanglefoot and pick up the queen's secateurs.", new WorldPoint(2375, 4385, 0));
			case "FT1_FINISH": return new Definition(QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS, "Return the queen's secateurs", "Zanaris throne room",
				"Hand the queen's secateurs to the Fairy Godfather.", new WorldPoint(2447, 4430, 0));
			case "FT2_START": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Ask Martin how his crops are doing", "Draynor Market",
				"Speak to Martin. His crops take about five and a half minutes of logged-in time to grow.", new WorldPoint(3078, 3256, 0));
			case "FT2_RETURN": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Return when Martin's crops have grown", "Draynor Market",
				"When the quest journal says the crops have grown, ask Martin about the trouble.", new WorldPoint(3078, 3256, 0));
			case "FT2_CERT": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Investigate Fairy Nuff's room", "North-west Zanaris",
				"Take Nuff's certificate and study it.", new WorldPoint(2389, 4471, 0));
			case "FT2_SIGN": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Read the sign at the Cosmic altar approach", "South Zanaris",
				"Take the certificate to the strange sign near the Cosmic altar.", new WorldPoint(2409, 4369, 0));
			case "FT2_PERMISSION": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Unlock the fairy-ring network", "Zanaris throne room",
				"Ask the Fairy Godfather for permission and follow his directions to learn about the rings.", new WorldPoint(2447, 4430, 0));
			case "FT2_HIDEOUT": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Find the Fairy Queen's hideout", "Fairy Queen's hideout",
				"Bring Nuff's certificate and use the guide's AIR, DLR, DJQ and AJS sequence.", new WorldPoint(2328, 4426, 0));
			case "FT2_STEAL": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Recover the queen's secateurs", "Zanaris throne room",
				"Pickpocket the Fairy Godfather at base Thieving 40. Stay out of sight of his guards.", new WorldPoint(2447, 4430, 0));
			case "FT2_NUFF": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Bring the queen's secateurs to Nuff", "Fairy Queen's hideout",
				"Return using the fairy-ring sequence and speak to Fairy Nuff.", new WorldPoint(2355, 4455, 0));
			case "FT2_FLOWER": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Pick a star flower", "Cosmic plane, CKP",
				"Use ring code CKP. Wait for a star flower to grow and pick it at Farming 49.", new WorldPoint(2070, 4841, 0));
			case "FT2_CLAW": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Get a gorak claw", "Gorak plane, DIR",
				"Use ring code DIR and defeat goraks until you get a claw.", new WorldPoint(3038, 5349, 0));
			case "FT2_POTION": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Make magic essence", "Inventory",
				"Use a star flower on a vial of water. Grind a gorak claw and add the powder at Herblore 57.", null);
			case "FT2_QUEEN": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Use magic essence on the Fairy Queen", "Fairy Queen's hideout",
				"Return using the hideout sequence and use the potion on the queen.", new WorldPoint(2352, 4457, 0));
			case "FT2_FINISH": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Speak to the Fairy Queen", "Fairy Queen's hideout",
				"Talk to the queen to complete the quest.", new WorldPoint(2354, 4455, 0));
			case "FT2_ESSENCE": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Ask Fairy Nuff about magic essence", "Fairy Queen's hideout",
				"Speak to Fairy Nuff about the potion after delivering the secateurs.", new WorldPoint(2355, 4455, 0));
			case "FT2_LAMP": return new Definition(QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN, "Use the 2,500 XP antique lamp", "Inventory",
				"Rub the carried lamp and choose a skill with base level 30 or higher.", null);
			case "FC_START": return new Definition(QuestHelperQuest.FAMILY_CREST, "Speak to Dimintheis", "South-east Varrock",
				"Ask Dimintheis where to find his family crest.", new WorldPoint(3280, 3402, 0));
			case "FC_CALEB": return new Definition(QuestHelperQuest.FAMILY_CREST, "Give Caleb five cooked fish", "Catherby",
				"Bring cooked shrimps, salmon, tuna, bass and swordfish. Ask Caleb about the other crest pieces.", new WorldPoint(2819, 3452, 0));
			case "FC_TRADER": return new Definition(QuestHelperQuest.FAMILY_CREST, "Ask the Gem Trader about Avan", "Al Kharid",
				"Ask where to find Avan Fitzharmon.", new WorldPoint(3286, 3211, 0));
			case "FC_AVAN": return new Definition(QuestHelperQuest.FAMILY_CREST, "Speak to Avan", "Al Kharid mine",
				"Ask Avan about his crest piece and the jewellery he wants.", new WorldPoint(3295, 3275, 0));
			case "FC_BOOT": return new Definition(QuestHelperQuest.FAMILY_CREST, "Ask Boot about perfect gold", "Dwarven Mine",
				"Enter the mine and ask Boot where to find ore suitable for Avan’s jewellery.", new WorldPoint(3019, 3450, 0));
			case "FC_MINE": return new Definition(QuestHelperQuest.FAMILY_CREST, "Mine the remaining perfect gold", "Witchaven Dungeon",
				"Enter the old ruin, follow the lever puzzle and mine the perfect gold still needed.", new WorldPoint(2696, 3283, 0));
			case "FC_SMELT": return new Definition(QuestHelperQuest.FAMILY_CREST, "Smelt the perfect gold", "Al Kharid furnace",
				"Smelt the remaining perfect gold ore into perfect gold bars.", new WorldPoint(3273, 3186, 0));
			case "FC_CRAFT": return new Definition(QuestHelperQuest.FAMILY_CREST, "Craft Avan’s remaining jewellery", "Al Kharid furnace",
				"Make one perfect ruby ring and one perfect ruby necklace. Skip any piece already made.", new WorldPoint(3273, 3186, 0));
			case "FC_DELIVER": return new Definition(QuestHelperQuest.FAMILY_CREST, "Give Avan the perfect jewellery", "Al Kharid mine",
				"Give Avan the ring and necklace to get his piece of the crest.", new WorldPoint(3295, 3275, 0));
			case "FC_JOHN": return new Definition(QuestHelperQuest.FAMILY_CREST, "Help Johnathon", "Jolly Boar Inn",
				"Go upstairs, speak to Johnathon and give him an antipoison vial. He takes the whole vial.", new WorldPoint(3277, 3504, 1));
			case "FC_CHRONOZON": return new Definition(QuestHelperQuest.FAMILY_CREST, "Defeat Chronozon for the final crest piece", "Edgeville Dungeon",
				"Loot the crest piece after landing each of the four elemental Blast spells and defeating Chronozon.", new WorldPoint(3097, 3468, 0));
			case "FC_ASSEMBLE": return new Definition(QuestHelperQuest.FAMILY_CREST, "Assemble the three crest pieces", "Inventory",
				"Use the crest pieces on each other to assemble the crest.", null);
			case "FC_FINISH": return new Definition(QuestHelperQuest.FAMILY_CREST, "Return the crest to Dimintheis", "South-east Varrock",
				"Give Dimintheis the assembled crest and leave room for the steel gauntlets.", new WorldPoint(3280, 3402, 0));
			case "FR_START": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Ask Brundt about the trials", "Rellekka longhall",
				"Speak to Brundt the Chieftain and ask how to become a Fremennik.", new WorldPoint(2658, 3669, 0));
			case "FR_SYNC": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Read the Fremennik Trials journal", "Quest journal",
				"Open The Fremennik Trials in the game’s Quest List to identify the votes you already have.", null);
			case "FR_OLAF": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Ask Olaf about the bard’s trial", "Rellekka",
				"Speak to Olaf near the longhall and agree to perform.", new WorldPoint(2673, 3683, 0));
			case "FR_LYRE_DROP": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Obtain a lyre from a Fremennik", "Rellekka",
				"Bring combat gear and obtain a lyre from Lanzig, Freidir, Lensa or Borrokar.", new WorldPoint(2664, 3650, 0));
			case "FR_LALLI": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Ask Lalli about golden fleece", "East of Rellekka",
				"Ask Lalli who persuaded him to give away his golden fleece.", new WorldPoint(2771, 3621, 0));
			case "FR_ROCK": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Get a pet rock from Askeladden", "Rellekka longhall",
				"Get a pet rock from Askeladden and collect a potato, onion and cabbage for Lalli.", new WorldPoint(2658, 3660, 0));
			case "FR_STEW": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Make Lalli’s stew", "East of Rellekka",
				"Add the remaining vegetables and pet rock and ask Lalli for the golden fleece.", new WorldPoint(2773, 3624, 0));
			case "FR_BRANCH": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Cut a swaying-tree branch", "Swaying tree",
				"Cut a branch from the swaying tree east of Rellekka.", new WorldPoint(2739, 3639, 0));
			case "FR_SPIN": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Spin the golden fleece", "Seers’ Village spinning wheel",
				"Go upstairs in the house south-west of the bank and spin the fleece.", new WorldPoint(2710, 3470, 1));
			case "FR_ENCHANT": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Enchant the lyre with a raw fish", "Strange Altar",
				"Offer a raw shark, raw sea turtle or raw manta ray to Fossegrimen at the altar.", new WorldPoint(2626, 3598, 0));
			case "FR_PERFORM": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Play the enchanted lyre on stage", "Rellekka longhall",
				"Enter from the north-east and play the enchanted lyre on the stage for Olaf’s vote.", new WorldPoint(2658, 3683, 0));
			case "FR_MANNI": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Attempt Manni’s drinking contest", "Rellekka longhall",
				"Challenge Manni and take a keg from the table for the first attempt.", new WorldPoint(2658, 3675, 0));
			case "FR_OBJECT": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Exchange beer for the strange object", "Rellekka bridge",
				"Give a beer or full beer tankard to the council workman at the bridge.", new WorldPoint(2654, 3593, 0));
			case "FR_LOW_KEG": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Buy the low-alcohol keg", "Seers’ Village pub",
				"Buy a low-alcohol keg from the Poison Salesman for 250 coins.", new WorldPoint(2695, 3491, 0));
			case "FR_PIPE": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Place the lit strange object in the pipe", "Rellekka longhall",
				"Light the strange object with a tinderbox and place it in the pipe on the east wall.", new WorldPoint(2663, 3674, 0));
			case "FR_DRINK": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Win Manni’s rematch", "Rellekka longhall",
				"Use the low-alcohol keg on a keg of beer in the longhall, then challenge Manni again.", new WorldPoint(2658, 3675, 0));
			case "FR_SIGLI": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Collect the hunter’s talisman", "Rellekka longhall",
				"Get a hunter’s talisman from Sigli.", new WorldPoint(2658, 3650, 0));
			case "FR_DRAUGEN": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Track and defeat the Draugen", "Around Rellekka",
				"Start the search around Rellekka. Check the talisman to locate the Draugen and defeat it.", new WorldPoint(2658, 3650, 0));
			case "FR_RETURN_TALISMAN": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Bring Sigli the charged talisman", "Rellekka longhall",
				"Return the charged talisman to Sigli for the hunter’s vote.", new WorldPoint(2658, 3650, 0));
			case "FR_SIGMUND": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Follow Sigmund’s trading requests", "Rellekka market",
				"Ask Sigmund about his flower and follow the trail of requests to Askeladden.", new WorldPoint(2642, 3680, 0));
			case "FR_NOTE": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Buy the promissory note", "Rellekka longhall",
				"Pay Askeladden 5,000 coins when he asks for a deposit on the promissory note.", new WorldPoint(2659, 3660, 0));
			case "FR_THORA": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Thora the note", "Rellekka longhall",
				"Give the promissory note to Thora the barkeep for the cocktail.", new WorldPoint(2662, 3673, 0));
			case "FR_COCKTAIL": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Manni the cocktail", "Rellekka longhall",
				"Exchange the cocktail with Manni for the champion’s token.", new WorldPoint(2658, 3675, 0));
			case "FR_TOKEN": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Thorvald the token", "Rellekka helmet shop",
				"Exchange the token with Thorvald for the warrior’s contract.", new WorldPoint(2666, 3693, 0));
			case "FR_CONTRACT": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Peer the contract", "Rellekka",
				"Exchange the contract with Peer for the weather forecast.", new WorldPoint(2633, 3667, 0));
			case "FR_FORECAST": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Swensen the forecast", "Swensen’s house",
				"Exchange the weather forecast with Swensen for his fishing map.", new WorldPoint(2646, 3660, 0));
			case "FR_FISH_MAP": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give the fisherman the fishing map", "Rellekka pier",
				"Exchange the fishing map with the fisherman for the unusual fish.", new WorldPoint(2641, 3699, 0));
			case "FR_FISH": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Skulgrimen the unusual fish", "Rellekka helmet shop",
				"Exchange the unusual fish for the custom bowstring.", new WorldPoint(2663, 3692, 0));
			case "FR_BOWSTRING": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Sigli the bowstring", "Rellekka longhall",
				"Exchange the bowstring with Sigli for the hunting map.", new WorldPoint(2658, 3650, 0));
			case "FR_HUNT_MAP": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Brundt the hunting map", "Rellekka longhall",
				"Exchange the hunting map with Brundt for the fiscal statement.", new WorldPoint(2658, 3669, 0));
			case "FR_STATEMENT": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Yrsa the fiscal statement", "Rellekka clothes shop",
				"Exchange the fiscal statement for the sturdy boots.", new WorldPoint(2624, 3675, 0));
			case "FR_TRADE_BOOTS": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Olaf the sturdy boots", "Rellekka",
				"Exchange the boots with Olaf for his ballad.", new WorldPoint(2673, 3683, 0));
			case "FR_BALLAD": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give the sailor Olaf’s ballad", "Rellekka docks",
				"Exchange the ballad with the sailor for the exotic flower.", new WorldPoint(2629, 3693, 0));
			case "FR_FLOWER": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Give Sigmund the exotic flower", "Rellekka market",
				"Take the flower to Sigmund for his vote.", new WorldPoint(2642, 3680, 0));
			case "FR_THORVALD": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Complete Thorvald’s combat trial", "Rellekka helmet shop",
				"Leave weapons, armour, spell runes and looting bags outside. Bring permitted food and supplies for the first three forms.", new WorldPoint(2666, 3693, 0));
			case "FR_SWENSEN": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Complete Swensen’s maze", "Swensen’s house",
				"Speak to Swensen and follow the embedded guide through the maze.", new WorldPoint(2646, 3660, 0));
			case "FR_PEER": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Solve Peer’s house puzzle", "Peer’s house",
				"Enter with your inventory and equipment empty. Follow the guide and leave through the far door.", new WorldPoint(2633, 3667, 0));
			case "FR_FINISH": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Report all seven votes to Brundt", "Rellekka longhall",
				"Return to Brundt after all seven trials for the quest rewards and Fremennik access.", new WorldPoint(2658, 3669, 0));
			case "FR_SHAPE": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "Shape the branch into an unstrung lyre", "Inventory",
				"Use a knife on the branch from the swaying tree.", null);
			case "FR_STRING": return new Definition(QuestHelperQuest.THE_FREMENNIK_TRIALS, "String the lyre", "Inventory",
				"Use golden wool on the unstrung lyre.", null);
			case "FEN_BRAIN": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Buy a pickled brain", "Canifis pub",
				"Buy a pickled brain from Roavar for 50 coins.", new WorldPoint(3492, 3474, 0));
			case "FEN_START": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Speak to Dr Fenkenstrain", "Fenkenstrain’s Castle",
				"Ask Dr Fenkenstrain for the job.", new WorldPoint(3551, 3548, 0));
			case "FEN_STAR": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Find and join the amulet pieces", "Fenkenstrain’s Castle",
				"Search the two upstairs bookcases and combine the amulet pieces.", new WorldPoint(3549, 3558, 1));
			case "FEN_MEMORIAL": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Unlock the Experiment Cave", "Memorial east of Fenkenstrain’s Castle",
				"Use the star amulet on the eastern memorial to unlock the Experiment Cave.", new WorldPoint(3578, 3528, 0));
			case "FEN_GARDENER": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Speak to the Gardener Ghost", "Fenkenstrain’s Castle",
				"Equip your Ghostspeak amulet or eligible Morytania legs and ask the gardener about his head.", new WorldPoint(3548, 3562, 0));
			case "FEN_HEAD": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Recover the gardener’s head", "Haunted Woods",
				"Follow the gardener to his grave. Dig and combine the head with the pickled brain.", new WorldPoint(3608, 3490, 0));
			case "FEN_EXPERIMENT": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Recover the experiment’s key", "Experiment cave",
				"Push the unlocked memorial to enter the cave, defeat the level 51 Experiment and pick up its key.", new WorldPoint(3578, 3528, 0));
			case "FEN_GRAVES": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Recover the body parts", "Mausoleum graves",
				"Head through the cave and dig at the three graves north of the mausoleum ladder.", new WorldPoint(3504, 3576, 0));
			case "FEN_BODY": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Deliver the body parts", "Fenkenstrain’s Castle",
				"Give the prepared head, torso, arms and legs to Dr Fenkenstrain.", new WorldPoint(3551, 3548, 0));
			case "FEN_SEW": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Deliver the sewing supplies", "Fenkenstrain’s Castle",
				"Give Dr Fenkenstrain a needle and any thread he is still missing.", new WorldPoint(3551, 3548, 0));
			case "FEN_SHED": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Prepare the extended brush", "Fenkenstrain’s Castle",
				"Ask the gardener about the shed. Find the brush and attach three canes with bronze wire.", new WorldPoint(3548, 3562, 0));
			case "FEN_MOULD": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Sweep the fireplace", "Fenkenstrain’s Castle",
				"Use the extended brush on the upstairs fireplace to recover the conductor mould.", new WorldPoint(3544, 3555, 1));
			case "FEN_CAST": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Cast a lightning rod", "Furnace",
				"Use a silver bar and the conductor mould at any furnace.", new WorldPoint(3109, 3499, 0));
			case "FEN_REPAIR": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Repair the lightning conductor", "Fenkenstrain’s Castle",
				"Take the lightning rod to the tower and repair the conductor.", new WorldPoint(3549, 3537, 2));
			case "FEN_REPORT": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Report to Dr Fenkenstrain", "Fenkenstrain’s Castle",
				"Return downstairs and ask Dr Fenkenstrain about the repaired conductor.", new WorldPoint(3551, 3548, 0));
			case "FEN_CREATURE": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Speak to the creature", "Fenkenstrain’s Castle",
				"Use the tower key and climb to the creature.", new WorldPoint(3548, 3555, 2));
			case "FEN_FINISH": return new Definition(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN, "Recover the Ring of Charos", "Fenkenstrain’s Castle",
				"Pickpocket Dr Fenkenstrain for the Ring of Charos.", new WorldPoint(3551, 3548, 0));
			case "FORGET_START": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Ask Veldaban about the Red Axe", "West Keldagrim",
				"Talk to Commander Veldaban and agree to investigate.", new WorldPoint(2827, 10214, 0));
			case "FORGET_DWARF": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Meet the Drunken Dwarf", "East Keldagrim",
				"Ask the Drunken Dwarf at his house about the Red Axe.", new WorldPoint(2913, 10221, 0));
			case "FORGET_BEER": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Bring the Drunken Dwarf a beer", "East Keldagrim",
				"Give the dwarf a beer and finish asking about the Red Axe.", new WorldPoint(2913, 10221, 0));
			case "FORGET_FIRST_SEED": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Ask the dwarf about Kelda stout", "East Keldagrim",
				"Finish talking about Kelda stout and take the first seed.", new WorldPoint(2913, 10221, 0));
			case "FORGET_ROWDY_ASK": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Find out what the Rowdy Dwarf wants", "Laughing Miner pub",
				"Ask the Rowdy Dwarf which item he wants for his seed.", new WorldPoint(2914, 10198, 0));
			case "FORGET_ROWDY": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Trade for the Rowdy Dwarf’s seed", "Laughing Miner pub",
				"Ask the Rowdy Dwarf which item he wants or bring back the item he named.", new WorldPoint(2914, 10198, 0));
			case "FORGET_WOLF_OUT": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Take the White Wolf Mountain cart", "Keldagrim station",
				"Buy a ticket to White Wolf Mountain and board its cart.", GiantDwarfProgress.CARTS);
			case "FORGET_KHORVAK": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Ask Khorvak for his seed", "White Wolf Tunnel pub",
				"Ask Khorvak to lend you his seed, or give him a dwarven stout from the nearby table.", new WorldPoint(2864, 9878, 0));
			case "FORGET_WOLF_BACK": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Take the cart back to Keldagrim", "White Wolf Tunnel station",
				"Use the Keldagrim ticket at the east end of the tunnel, or buy one from the conductor first.", ForgettableProgress.WOLF_CART);
			case "FORGET_GAUSS": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Share a beer with Gauss", "King’s Axe Inn",
				"Toast with Gauss and get his Kelda seed.", new WorldPoint(2839, 10196, 0));
			case "FORGET_RIND": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Ask Rind to use the patch", "Keldagrim hops patch",
				"Show Rind the seeds and ask to plant them in the underground plot.", new WorldPoint(2854, 10196, 0));
			case "FORGET_SEED_RECOVERY": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Replace missing Kelda seeds", "East Keldagrim",
				"Ask the Drunken Dwarf to replace your missing Kelda seeds.", new WorldPoint(2913, 10221, 0));
			case "FORGET_PLANT": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Plant four Kelda seeds", "Keldagrim hops patch",
				"Clear the weeds if present and plant four seeds at Farming 17. The crop needs no water or compost.", ForgettableProgress.GARDEN);
			case "FORGET_GROW_WAIT": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Wait for Kelda hops to grow", "Waiting for Kelda hops",
				"The hops normally take 15–20 minutes. Continue another quest while they grow.", null);
			case "FORGET_HARVEST": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Harvest the Kelda hops", "Keldagrim hops patch",
				"Pick the hops once the patch shows they are ready.", ForgettableProgress.GARDEN);
			case "FORGET_HOPS_RECOVERY": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Replace missing Kelda hops", "Keldagrim hops patch",
				"Ask Rind for replacement hops if you have already harvested them.", new WorldPoint(2854, 10196, 0));
			case "FORGET_CLEAR_VAT": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Check the brewery’s occupied vat or barrel", "Laughing Miner brewery",
				"Identify the existing brew. Collect a finished batch to clear it, or choose to discard an unfinished batch at the valve.", ForgettableProgress.VAT);
			case "FORGET_WATER": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Add water to the vat", "Laughing Miner brewery",
				"Use two buckets of water on the empty Keldagrim vat.", ForgettableProgress.VAT);
			case "FORGET_MALT": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Add the barley malt", "Laughing Miner brewery",
				"Add two barley malt after the water.", ForgettableProgress.VAT);
			case "FORGET_ADD_HOPS": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Add Kelda hops", "Laughing Miner brewery",
				"Add your harvested Kelda hops after the barley malt.", ForgettableProgress.VAT);
			case "FORGET_YEAST": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Start fermenting Kelda stout", "Laughing Miner brewery",
				"Add ale yeast. Blandebir fills an empty pot for 25 coins if you need yeast.", ForgettableProgress.VAT);
			case "FORGET_BREW_WAIT": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Wait for the Kelda stout to ferment", "Waiting for Kelda stout",
				"Fermentation normally takes 15–20 minutes. Continue another quest while the batch ferments.", null);
			case "FORGET_VALVE": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Drain Kelda stout into the barrel", "Laughing Miner brewery",
				"Turn the valve once the Kelda stout is ready and the barrel is empty.", ForgettableProgress.VAT);
			case "FORGET_DRAW": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Fill a beer glass with Kelda stout", "Laughing Miner brewery",
				"Check that the barrel contains Kelda stout, then use an empty beer glass on it.", ForgettableProgress.VAT);
			case "FORGET_STOUT_RECOVERY": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Replace the Kelda stout", "Laughing Miner pub",
				"Ask the Laughing Miner barmaid to replace the missing glass of Kelda stout.", new WorldPoint(2915, 10193, 0));
			case "FORGET_STOUT": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Give the dwarf the Kelda stout", "East Keldagrim",
				"Give the Drunken Dwarf the quest stout.", new WorldPoint(2913, 10221, 0));
			case "FORGET_STORY": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Hear the dwarf’s story", "East Keldagrim",
				"Finish speaking with the Drunken Dwarf about the Red Axe tunnel.", new WorldPoint(2913, 10221, 0));
			case "FORGET_CONDUCTOR": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Ask about the boarded tunnel", "Keldagrim station",
				"Speak to the southernmost conductor about the closed tunnel.", new WorldPoint(2922, 10166, 0));
			case "FORGET_DIRECTOR": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Get the director’s permission", "Keldagrim consortium upstairs",
				"Speak to the director of the company you joined in The Giant Dwarf.", new WorldPoint(2895, 10210, 1));
			case "FORGET_TUNNEL": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Board the secret cart", "Keldagrim station",
				"Unequip your weapon and shield and leave two free inventory slots, then board the southernmost cart.", ForgettableProgress.SECRET_CART);
			case "FORGET_TRACKS_ONE": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Solve the first three cart routes", "Red Axe tunnel",
				"Search the crates for the track pieces and follow the junction guide through the first three routes.", ForgettableProgress.SECRET_CART);
			case "FORGET_LISTEN": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Overhear the Red Axe meeting", "Red Axe tunnel",
				"Finish listening to the conversation and leave by the east exit.", ForgettableProgress.SECRET_CART);
			case "FORGET_TRACKS_TWO": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Solve the next three cart routes", "Red Axe tunnel",
				"Follow the junction guide through routes four to six.", ForgettableProgress.SECRET_CART);
			case "FORGET_LIBRARY": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Search the Red Axe library", "Red Axe tunnel",
				"Read the bookcase and search both crates, then leave the library.", ForgettableProgress.SECRET_CART);
			case "FORGET_TRACKS_THREE": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Solve the final three cart routes", "Red Axe tunnel",
				"Follow the junction guide through routes seven to nine.", ForgettableProgress.SECRET_CART);
			case "FORGET_CUTSCENE": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Watch the final tunnel scene", "Red Axe tunnel",
				"Finish the cutscene after the last cart ride.", null);
			case "FORGET_REPORT": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Report to Veldaban", "West Keldagrim",
				"Return to Commander Veldaban after leaving the tunnel.", new WorldPoint(2827, 10214, 0));
			case "FORGET_FINISH": return new Definition(QuestHelperQuest.FORGETTABLE_TALE, "Have a beer and kebab at the pub", "Laughing Miner pub",
				"Bring a beer and kebab to the east Keldagrim pub, then eat the kebab to start the final scene.", new WorldPoint(2915, 10193, 0));
			case "FISHCON_START": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Accept the fishing challenge", "White Wolf Mountain",
				"Talk to Vestri by the Catherby stairs or Austri by the Taverley stairs for a fishing pass.", DwarvenProgress.WEST_TUNNEL);
			case "FISHCON_PASS": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Replace the fishing pass", "White Wolf Mountain",
				"Ask either dwarf by the tunnel stairs for another fishing pass.", DwarvenProgress.WEST_TUNNEL);
			case "FISHCON_GARLIC": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Collect garlic", "Seers’ Village",
				"Pick up garlic from the table southwest of Seers’ Village bank.", new WorldPoint(2714, 3478, 0));
			case "FISHCON_WORMS": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Dig for red vine worms", "McGrubor’s Wood",
				"Enter via the loose north railing or fairy ring ALS. Check the red vine with a spade and collect a spare worm.", new WorldPoint(2631, 3496, 0));
			case "FISHCON_ROD": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Buy a fishing rod", "Grandpa Jack’s house",
				"Buy a fishing rod from Grandpa Jack for five coins.", new WorldPoint(2649, 3451, 0));
			case "FISHCON_ENTER": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Show Morris the fishing pass", "Hemenster gate",
				"Show Morris your fishing pass and enter Hemenster.", DwarvenProgress.CONTEST_GATE);
			case "FISHCON_FEE": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Enter the Fishing Contest", "Hemenster",
				"Pay Bonzo the five-coin contest fee.", new WorldPoint(2641, 3437, 0));
			case "FISHCON_PIPE": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Move the Sinister Stranger", "Hemenster",
				"Put garlic in the third pipe along the north building from the gate.", new WorldPoint(2638, 3446, 0));
			case "FISHCON_CATCH": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Catch the giant carp", "Hemenster",
				"Fish beside the pipes with a red vine worm and a regular or pearl fishing rod.", new WorldPoint(2637, 3444, 0));
			case "FISHCON_CARP": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Show Bonzo the carp", "Hemenster",
				"Show your giant carp to Bonzo and collect the fishing trophy.", new WorldPoint(2641, 3437, 0));
			case "FISHCON_TROPHY": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Recover the fishing trophy", "Hemenster",
				"Ask Bonzo for a replacement trophy.", new WorldPoint(2641, 3437, 0));
			case "FISHCON_FINISH": return new Definition(QuestHelperQuest.FISHING_CONTEST, "Give the trophy to a dwarf", "White Wolf Mountain",
				"Give the trophy to either dwarf to unlock the White Wolf Tunnel.", DwarvenProgress.WEST_TUNNEL);
			default: throw unknown(name);
		}
	}

	private static Definition definitionsG(String name)
	{
		if (name.startsWith("GLM")) return glmDefinitions(name);
		switch (name)
		{
			case "GD_START": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Search Kasonde’s tent", "Southern Kebos campsite",
				"Search the tent for Kasonde’s journal.", new WorldPoint(1314, 3470, 0));
			case "GD_JOURNAL": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Read Kasonde’s journal", "Current location",
				"Read the journal to learn why Kasonde came to Kebos.", new WorldPoint(1314, 3470, 0));
			case "GD_SECATEURS": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Collect the campsite secateurs", "Southern Kebos campsite",
				"Search the camping equipment if you do not have ordinary or magic secateurs.", new WorldPoint(1312, 3470, 0));
			case "GD_FIRST_IN": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Enter the first ruin", "Southern Kebos campsite",
				"Climb down the hole beside the tents.", new WorldPoint(1308, 3467, 0));
			case "GD_FIRST_TABLET": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Find the first stone tablet", "First Kebos ruin",
				"Search the north-west stone table and read the tablet to start the word translations.", new WorldPoint(1306, 9885, 0));
			case "GD_FIRST_TRANSLATE": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Translate the first tablet", "First Kebos ruin",
				"Use the two tables, vase and stone chest to find the clues. Continue the translation through the guide.", new WorldPoint(1306, 9885, 0));
			case "GD_MOLCH_BOAT": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Take Boaty to Molch Island", "Lake Molch east dock",
				"Board Boaty and choose Molch Island. Bring secateurs and the word translations.", new WorldPoint(1406, 3612, 0));
			case "GD_MOLCH_IN": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Enter the Molch Island ruin", "Molch Island",
				"Take the hole behind the building.", new WorldPoint(1364, 3637, 0));
			case "GD_VINES_SEARCH": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Search the vines", "Molch Island ruin",
				"Inspect the vines to find the dirty note.", new WorldPoint(1375, 10024, 0));
			case "GD_VINES_CUT": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Cut through the vines", "Molch Island ruin",
				"Use ordinary or magic secateurs to cut the vines and pass through.", new WorldPoint(1375, 10024, 0));
			case "GD_MOLCH_TABLET": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Find the second stone tablet", "Molch Island ruin",
				"Search the south-west stone table and read the tablet.", new WorldPoint(1373, 10014, 0));
			case "GD_MOLCH_TRANSLATE": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Translate the second tablet", "Molch Island ruin",
				"Use the table, vases, chest and rubble as clues. Finish the new translations through the guide.", new WorldPoint(1373, 10014, 0));
			case "GD_MOLCH_OUT": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Sail back to the Molch shore", "Molch Island jetty",
				"Leave the ruin and ask Boaty to take you to Molch.", new WorldPoint(1369, 3641, 0));
			case "GD_SHRINE_IN": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Enter the ruin at Xeric’s Shrine", "Xeric’s Shrine",
				"Climb down the hole east of the shrine.", new WorldPoint(1314, 3617, 0));
			case "GD_SHRINE_TABLET": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Find the third stone tablet", "Xeric’s Shrine ruin",
				"Search the south-east stone table and read the tablet.", new WorldPoint(1311, 10018, 0));
			case "GD_SHRINE_TRANSLATE": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Translate the third tablet", "Xeric’s Shrine ruin",
				"Check the compass in the stone chest, plus the carvings in the room, and finish the next set of translations.", new WorldPoint(1311, 10018, 0));
			case "GD_MORRA_IN": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Enter the Ruins of Morra", "Ruins of Morra",
				"Climb down the hole in front of the pyramid south-west of Shayzien.", new WorldPoint(1450, 3511, 0));
			case "GD_MORRA_TABLET": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Find the final stone tablet", "Morra ruin",
				"Search the southern stone table and read the tablet.", new WorldPoint(1440, 9816, 0));
			case "GD_MORRA_TRANSLATE": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Translate the last tablet", "Morra ruin",
				"Use the tables, vase, stone chest and rubble as clues and finish translating the final tablet.", new WorldPoint(1440, 9816, 0));
			case "GD_NOTE": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Read the final tablet again", "Morra ruin",
				"Read the final tablet to receive the warning note.", new WorldPoint(1440, 9816, 0));
			case "GD_FINISH": return new Definition(QuestHelperQuest.THE_GARDEN_OF_DEATH, "Read Kasonde’s warning note", "Current location",
				"Read the warning note to complete The Garden of Death.", new WorldPoint(1440, 9816, 0));
			case "GSH_START": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Speak to General Khazard", "Fremennik forest, south-east of Rellekka",
				"Wear all six ghostly robe pieces, the Ghostspeak amulet and a visibility ring. Find Khazard along the path.", new WorldPoint(2718, 3628, 0));
			case "GSH_SEER": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Get the Sin Seer’s note", "Seers’ Village, upstairs",
				"Talk to Sin Seer upstairs and pay the 40-coin bribe. If you already paid, ask for your note.", new WorldPoint(2702, 3473, 1));
			case "GSH_NOTE": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Report back to General Khazard", "Fremennik forest",
				"Give Khazard the note if needed, then get the message for his scouts.", new WorldPoint(2718, 3628, 0));
			case "GSH_GNOME": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Speak to the gnomish scout", "Near the Outpost",
				"In ghostly robes, speak to the scout south of the Tree Gnome Stronghold.", new WorldPoint(2458, 3358, 0));
			case "GSH_FALADOR": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Speak to the Falador scout", "West of Draynor Manor",
				"In ghostly robes, speak to the scout between Falador’s eastern wall and Draynor Manor.", new WorldPoint(3073, 3336, 0));
			case "GSH_SHANTAY": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Speak to the Kharidian scout", "South of Shantay Pass",
				"In ghostly robes, speak to the scout among the rock formations south of the pass.", new WorldPoint(3304, 3084, 0));
			case "GSH_KARAMJA": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Speak to the Karamjan scout", "East of Tai Bwo Wannai",
				"In ghostly robes, speak to the scout near the hardwood grove.", new WorldPoint(2825, 3053, 0));
			case "GSH_REPORT": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Deliver the scouts’ message", "Fremennik forest",
				"Report all four conversations to Khazard and take the severed leg.", new WorldPoint(2718, 3628, 0));
			case "GSH_LEG": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Replace the severed leg", "Fremennik forest",
				"Ask Khazard for another severed leg if you no longer have yours.", new WorldPoint(2718, 3628, 0));
			case "GSH_CAVE": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Enter the Goblin Cave", "South-east of the Fishing Guild",
				"Bring the severed leg, food and combat gear. Enter the cave and head north-east.", new WorldPoint(2624, 3393, 0));
			case "GSH_CRACK": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Enter Bouncer’s lair", "Goblin Cave, south wall of the large cavern",
				"Enter through the crack once ready for the fight.", new WorldPoint(2617, 9827, 0));
			case "GSH_BOUNCER": return new Definition(QuestHelperQuest.THE_GENERALS_SHADOW, "Defeat Bouncer’s ghost", "Bouncer’s lair",
				"Defeat level-160 Bouncer. Prayer is disabled. The severed leg is used automatically near the end of the fight.",
				com.questhelper.helpers.miniquests.thegeneralsshadow.TheGeneralsShadow.BOUNCER_LAIR);
			case "GET_PACKAGE": return new Definition(QuestHelperQuest.RUNE_MYSTERIES, "Sedridor · Research package", "Wizards' Tower basement",
				"Take the air talisman to Sedridor and collect his research package.", TOWER);
			case "GET_NOTES": return new Definition(QuestHelperQuest.RUNE_MYSTERIES, "Aubury · Research notes", "South-east Varrock rune shop",
				"Deliver the package to Aubury and collect the research notes.", AUBURY);
			case "GRAND_START": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Investigate the Grand Tree", "Tree Gnome Stronghold",
				"Speak to King Narnode Shareen.", new WorldPoint(2466, 3495, 0));
			case "GRAND_HAZELMERE": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Consult Hazelmere", "Hazelmere's house",
				"Take the bark sample and translation book to Hazelmere.", new WorldPoint(2677, 3087, 0));
			case "GRAND_REPORT": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Report to the king", "Grand Tree",
				"Bring the translated message back to the Grand Tree.", new WorldPoint(2466, 3495, 0));
			case "GRAND_GLOUGH": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Investigate Glough", "Tree Gnome Stronghold",
				"Follow Glough, Charlie and the journal clues.", new WorldPoint(2476, 3463, 0));
			case "GRAND_ESCAPE": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Take the quest glider", "Grand Tree",
				"Speak to the pilot at the top of the Grand Tree.", new WorldPoint(2466, 3495, 0));
			case "GRAND_SHIPYARD": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Find the foreman", "Shipyard",
				"Use the guide at the shipyard and obtain the lumber order.", new WorldPoint(2945, 3041, 0));
			case "GRAND_ANITA": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Trace the lumber order", "Tree Gnome Stronghold",
				"Show the lumber order to the king, then follow Charlie's lead to Anita.", new WorldPoint(2466, 3495, 0));
			case "GRAND_PLANS": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Retrieve the invasion plans", "Glough's house",
				"Open Glough's chest with the key from Anita.", new WorldPoint(2476, 3463, 0));
			case "GRAND_TWIGS": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Collect the four twigs", "Grand Tree",
				"Take the invasion plans to the king with room for the twigs.", new WorldPoint(2465, 3496, 0));
			case "GRAND_WATCHTOWER": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Open the watchtower trapdoor", "Glough's house",
				"Climb the watchtower at Agility 25 and arrange the twigs.", new WorldPoint(2476, 3463, 0));
			case "GRAND_DEMON": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Defeat the Black demon", "Grand Tree tunnels",
				"Prepare for the fight and follow the guide into the tunnels.", new WorldPoint(2476, 3463, 0));
			case "GRAND_STONE": return new Definition(QuestHelperQuest.THE_GRAND_TREE, "Return the Daconia stone", "Grand Tree tunnels",
				"Return through the watchtower trapdoor if you left. Find the stone and give it to the king.", new WorldPoint(2476, 3463, 0));
			case "GOBLIN_DYES": return new Definition(QuestHelperQuest.GOBLIN_DIPLOMACY, "Prepare dyes for the goblins", "Aggie's house in Draynor",
				"Prepare orange and blue dye, or take the corresponding dyed mail.", new WorldPoint(3086, 3258, 0));
			case "GOBLIN_ORANGE": return new Definition(QuestHelperQuest.GOBLIN_DIPLOMACY, "Show the generals orange armour", "Goblin Village",
				"Gather uncoloured mail from the crates and show the generals the orange set.", new WorldPoint(2958, 3512, 0));
			case "GOBLIN_BLUE": return new Definition(QuestHelperQuest.GOBLIN_DIPLOMACY, "Show the generals blue armour", "Goblin Village",
				"Dye a spare set blue and show it to the generals.", new WorldPoint(2958, 3512, 0));
			case "GOBLIN_FINISH": return new Definition(QuestHelperQuest.GOBLIN_DIPLOMACY, "Show the generals brown armour", "Goblin Village",
				"Show the generals a plain set of goblin mail.", new WorldPoint(2958, 3512, 0));
			case "GC_START": return new Definition(QuestHelperQuest.GERTRUDES_CAT, "Speak to Gertrude", "Gertrude’s house",
				"Ask Gertrude about Fluffs, then collect a milk bucket and a seasoned sardine for the lumberyard.", new WorldPoint(3148, 3413, 0));
			case "GC_CHILDREN": return new Definition(QuestHelperQuest.GERTRUDES_CAT, "Ask the children about Fluffs", "Varrock Square",
				"Pay Shilop or Wilough 100 coins to learn where Fluffs went.", new WorldPoint(3222, 3435, 0));
			case "GC_MILK": return new Definition(QuestHelperQuest.GERTRUDES_CAT, "Give Fluffs milk", "Lumberyard",
				"Climb the ladder, try to pick Fluffs up, then give her a bucket of milk.", new WorldPoint(3310, 3509, 0));
			case "GC_FISH": return new Definition(QuestHelperQuest.GERTRUDES_CAT, "Give Fluffs the seasoned sardine", "Lumberyard",
				"Use doogle leaves on a raw sardine, then give it to Fluffs.", new WorldPoint(3310, 3509, 0));
			case "GC_NEST": return new Definition(QuestHelperQuest.GERTRUDES_CAT, "Find Fluffs’ kitten", "Lumberyard",
				"Search the crates the guide highlights downstairs. Leave a slot for the kitten.", new WorldPoint(3306, 3505, 0));
			case "GC_REUNITE": return new Definition(QuestHelperQuest.GERTRUDES_CAT, "Bring the kitten to Fluffs", "Lumberyard",
				"Take the kitten upstairs and use it on Fluffs.", new WorldPoint(3308, 3511, 1));
			case "GC_FINISH": return new Definition(QuestHelperQuest.GERTRUDES_CAT, "Report to Gertrude", "Gertrude’s house",
				"Speak to Gertrude and leave room for her kitten and food rewards.", new WorldPoint(3148, 3413, 0));
			case "GOT_START": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Ask Ellamaria about the garden", "Varrock Palace garden",
				"Accept Queen Ellamaria’s gardening request.", new WorldPoint(3230, 3478, 0));
			case "GOT_ACTIVATE": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Activate the Ring of Charos", "Draynor Village",
				"Bring the ring to the Wise Old Man and complete his diplomacy test.", new WorldPoint(3089, 3254, 0));
			case "GOT_ELSTAN": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Ask Elstan for delphinium seeds", "South Falador allotments",
				"Equip the activated ring and agree to grow a marigold for Elstan.", new WorldPoint(3056, 3311, 0));
			case "GOT_MARIGOLD": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Plant a marigold for Elstan", "South Falador allotments",
				"Clear the flower patch if needed and plant a marigold after accepting Elstan’s request.", new WorldPoint(3055, 3308, 0));
			case "GOT_CURE_MARIGOLD": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Treat Elstan’s marigold", "South Falador allotments",
				"Use plant cure on the diseased marigold.", new WorldPoint(3055, 3308, 0));
			case "GOT_PICK_MARIGOLD": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Harvest Elstan’s marigold", "South Falador allotments",
				"Check the marigold and pick it once fully grown.", new WorldPoint(3055, 3308, 0));
			case "GOT_DELPHINIUMS": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Give Elstan the marigold", "South Falador allotments",
				"Give Elstan the marigold and take his delphinium seeds.", new WorldPoint(3056, 3311, 0));
			case "GOT_LYRA": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Ask Lyra for orchid seeds", "Port Phasmatys allotments",
				"Equip the activated ring and agree to grow onions for Lyra.", new WorldPoint(3608, 3528, 0));
			case "GOT_ONIONS": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Plant onions for Lyra", "Port Phasmatys allotments",
				"Plant three onion seeds in a clear allotment after Lyra agrees. Leave mature onions in the patch for her.", new WorldPoint(3601, 3529, 0));
			case "GOT_CURE_ONIONS": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Treat Lyra’s onions", "Port Phasmatys allotments",
				"Use plant cure on the diseased onion crop.", new WorldPoint(3601, 3529, 0));
			case "GOT_ORCHIDS": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Collect Lyra’s orchid seeds", "Port Phasmatys allotments",
				"Speak to Lyra once her onions have grown. Leave them in the patch.", new WorldPoint(3608, 3528, 0));
			case "GOT_KRAGEN": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Ask Kragen for snowdrop seeds", "Ardougne allotments",
				"Equip the activated ring and agree to grow cabbages for Kragen.", new WorldPoint(2668, 3376, 0));
			case "GOT_CABBAGES": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Plant cabbages for Kragen", "Ardougne allotments",
				"Plant three cabbage seeds in a clear allotment after Kragen agrees. Leave mature cabbages in the patch for him.", new WorldPoint(2669, 3378, 0));
			case "GOT_CURE_CABBAGES": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Treat Kragen’s cabbages", "Ardougne allotments",
				"Use plant cure on the diseased cabbage crop.", new WorldPoint(2669, 3378, 0));
			case "GOT_SNOWDROPS": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Collect Kragen’s snowdrop seeds", "Ardougne allotments",
				"Speak to Kragen once his cabbages have grown. Leave them in the patch.", new WorldPoint(2668, 3376, 0));
			case "GOT_DANTAERA": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Ask Dantaera about the white tree", "Catherby allotments",
				"Equip the activated ring and ask Dantaera about the white tree on Ice Mountain.", new WorldPoint(2812, 3464, 0));
			case "GOT_SHOOT": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Take a white tree cutting", "Ice Mountain",
				"Use secateurs on the white tree after speaking to Dantaera.", new WorldPoint(3008, 3498, 0));
			case "GOT_POT": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Pot the white tree cutting", "Wherever you have the materials",
				"Put the cutting into a filled plant pot with a gardening trowel.", null);
			case "GOT_WATER": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Water the white tree cutting", "Wherever you have the materials",
				"Water the potted cutting and let it grow into a sapling.", null);
			case "GOT_ALTHRIC": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Ask Brother Althric for rose seeds", "Edgeville Monastery",
				"Wear the activated ring and charm Brother Althric while asking for rose seeds.", new WorldPoint(3052, 3502, 0));
			case "GOT_WELL": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Temporarily put the ring in the well", "Edgeville well",
				"Use the Ring of Charos(a) on the well after Althric asks you to remove it.", new WorldPoint(3085, 3503, 0));
			case "GOT_ROSES": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Collect the rose seeds", "Edgeville Monastery",
				"Collect four seeds from each outstanding colour after Althric permits it.", new WorldPoint(3052, 3502, 0));
			case "GOT_FISH": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Fish the Ring of Charos out of the well", "Edgeville well",
				"Use a fishing rod or fly fishing rod on the well. Try again if the ring slips free.", new WorldPoint(3085, 3503, 0));
			case "GOT_BERNALD": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Speak to Bernald about his vines", "Burthorpe",
				"Equip the activated ring and ask Bernald about his diseased vines.", new WorldPoint(2915, 3534, 0));
			case "GOT_FIRST_CURE": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Try ordinary plant cure on the vines", "Burthorpe",
				"Use one ordinary plant cure on Bernald’s vines.", new WorldPoint(2915, 3534, 0));
			case "GOT_ALAIN": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Ask Alain about stronger plant cure", "Taverley tree patch",
				"Speak to Alain after the ordinary cure fails. End the conversation if asked to buy the recipe.", new WorldPoint(2933, 3441, 0));
			case "GOT_MIX_CURE": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Make the strengthened plant cure", "Wherever you have the materials",
				"Crush rune or pure essence with a hammer, grind the shards and add the dust to plant cure.", null);
			case "GOT_VINE_CURE": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Use strengthened plant cure", "Burthorpe",
				"Use the strengthened cure on Bernald’s vines.", new WorldPoint(2915, 3534, 0));
			case "GOT_VINE_SEEDS": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Collect Bernald’s vine seeds", "Burthorpe",
				"Speak to Bernald after treating the vines and collect the seeds.", new WorldPoint(2915, 3534, 0));
			case "GOT_TREE": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Plant the white tree sapling", "Varrock Palace garden",
				"Clear the tree patch and plant the sapling. Other work can continue while it grows.", new WorldPoint(3230, 3475, 0));
			case "GOT_PLANT": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Plant the remaining palace crops", "Varrock Palace garden",
				"Use a bucket of compost in each empty orchid pot, then plant the remaining seeds in their marked patches.", new WorldPoint(3230, 3478, 0));
			case "GOT_TROLLEY": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Ask Ellamaria for the trolley", "Varrock Palace garden",
				"Ask Ellamaria how to move the statues and take her trolley.", new WorldPoint(3230, 3478, 0));
			case "GOT_KING_LOAD": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Load the king’s statue", "Lumbridge Castle entrance",
				"Use the trolley on the king’s statue near the bridge.", new WorldPoint(3231, 3217, 0));
			case "GOT_KING_PLACE": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Deliver the king’s statue", "Varrock Palace garden",
				"Push the trolley along the guide’s route and place the statue on the north-east plinth. Walk with the trolley.", new WorldPoint(3233, 3487, 0));
			case "GOT_SARA_LOAD": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Load the Saradomin statue", "Falador square",
				"Use the trolley on the Saradomin statue.", new WorldPoint(2965, 3381, 0));
			case "GOT_SARA_PLACE": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Deliver the Saradomin statue", "Varrock Palace garden",
				"Push the trolley along the guide’s route and place the statue on the south plinth. Walk with the trolley.", new WorldPoint(3230, 3479, 0));
			case "GOT_REVIEW": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Show Ellamaria the completed garden", "Varrock Palace garden",
				"Speak to Ellamaria once the plants are mature and both statues are in place.", new WorldPoint(3230, 3478, 0));
			case "GOT_FINISH": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Bring King Roald to the garden", "Varrock Palace",
				"Fetch King Roald, watch the tour and finish speaking to Ellamaria.", new WorldPoint(3221, 3473, 0));
			case "GOT_REPLACE_RING": return new Definition(QuestHelperQuest.GARDEN_OF_TRANQUILLITY, "Recover the Ring of Charos", "Dr Fenkenstrain",
				"Pickpocket Dr Fenkenstrain for a replacement ring. Look in his castle, or on Harmony Island if he has moved.", null);
			case "GIANT_START": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Take the boat into Keldagrim", "Cave east of Rellekka",
				"Enter the passage between the statues and talk to the Dwarven Boatman. You can skip the introductory cutscene.", GiantDwarfProgress.ENTRANCE);
			case "GIANT_VELDABAN": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Speak to Commander Veldaban", "West Keldagrim",
				"Finish the conversation with Commander Veldaban about the statue.", new WorldPoint(2827, 10214, 0));
			case "GIANT_SCULPTOR": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Meet the sculptor", "East Keldagrim",
				"Ask Blasidar about restoring the statue.", new WorldPoint(2907, 10205, 0));
			case "GIANT_VERMUNDI": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Ask Vermundi about the clothes", "Keldagrim market",
				"Ask Vermundi how to source the statue’s clothes.", new WorldPoint(2887, 10188, 0));
			case "GIANT_LIBRARY": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Find the book on costumes", "Keldagrim library",
				"Speak to the librarian and climb a bookcase while carrying no more than 30 kg.", new WorldPoint(2859, 10228, 0));
			case "GIANT_BOOK": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Show Vermundi the book", "Keldagrim market",
				"Bring Vermundi the book on costumes and ask how to fuel the spinning machine.", new WorldPoint(2887, 10188, 0));
			case "GIANT_FUEL": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Load the spinning machine", "Keldagrim market",
				"Load Vermundi’s spinning machine with coal and suitable logs.", new WorldPoint(2885, 10189, 0));
			case "GIANT_LIGHT": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Light the spinning machine", "Keldagrim market",
				"Light the loaded machine with a tinderbox at Firemaking 16.", new WorldPoint(2885, 10189, 0));
			case "GIANT_CLOTHES": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Buy the statue’s clothes", "Keldagrim market",
				"Pay Vermundi 200 coins for the clothes after starting the spinning machine.", new WorldPoint(2887, 10188, 0));
			case "GIANT_SARO": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Find Dromund’s boots", "West Keldagrim",
				"Ask Saro about the boots, then speak to Dromund.", new WorldPoint(2827, 10198, 0));
			case "GIANT_LEFT_BOOT": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Take the left boot", "Dromund’s house",
				"Take the left boot while Dromund looks away. Requires Thieving 14.", new WorldPoint(2838, 10220, 0));
			case "GIANT_RIGHT_BOOT": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Telegrab the right boot", "Dromund’s house",
				"Cast Telekinetic Grab through the window when Dromund looks away. Bring the left boot.", new WorldPoint(2836, 10226, 0));
			case "GIANT_SANTIRI": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Collect the damaged battleaxe", "Keldagrim sword shop",
				"Ask Santiri for the battleaxe so you can repair it.", new WorldPoint(2828, 10231, 0));
			case "GIANT_GEMS": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Fit sapphires to the battleaxe", "Inventory",
				"Use three cut sapphires on the damaged battleaxe at Crafting 12.", null);
			case "GIANT_IMCANDO": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Find an Imcando dwarf", "Keldagrim library and Varrock Palace",
				"Ask the Keldagrim librarian about Imcando dwarves, then ask Reldo in Varrock Palace.", new WorldPoint(2861, 10226, 0));
			case "GIANT_THURGO": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Have Thurgo repair the axe", "Mudskipper Point",
				"Bring Thurgo the sapphire-set axe, an iron bar and a redberry pie if he still wants one. Accept his return to Keldagrim.", new WorldPoint(3001, 3144, 0));
			case "GIANT_RIKI": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Deliver the statue’s items", "East Keldagrim",
				"Give Riki any remaining clothes, boots and restored battleaxe.", new WorldPoint(2904, 10207, 0));
			case "GIANT_SCULPTOR_REPORT": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Report the finished model", "East Keldagrim",
				"Speak to Blasidar after giving Riki all three items.", new WorldPoint(2907, 10205, 0));
			case "GIANT_ORDERS": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Complete company orders", "Keldagrim consortium upstairs",
				"Work for a single company. Complete its secretary’s ore orders and director’s bar orders, then ask to join.", new WorldPoint(2869, 10205, 1));
			case "GIANT_SUPPORT": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Support the company director", "Keldagrim consortium upstairs",
				"Tell your own director that Blasidar sent you, and agree to support the director at the meeting.", new WorldPoint(2879, 10199, 1));
			case "GIANT_FINISH": return new Definition(QuestHelperQuest.THE_GIANT_DWARF, "Report to Veldaban for the meeting", "West Keldagrim",
				"Return to Commander Veldaban. You can decline the cutscene and read the meeting notes afterwards.", new WorldPoint(2827, 10214, 0));
			default: throw unknown(name);
		}
	}

	private static Definition glmDefinitions(String name)
	{
		switch (name)
		{
			case "GLM_START": return new Definition(QuestHelperQuest.THE_GOLEM, "Meet the clay golem", "Ruins of Uzer",
				"Talk to the broken clay golem.", new WorldPoint(3485, 3088, 0));
			case "GLM_REPAIR": return new Definition(QuestHelperQuest.THE_GOLEM, "Repair the clay golem", "Ruins of Uzer",
				"Apply the remaining pieces of soft clay to the golem.", new WorldPoint(3485, 3088, 0));
			case "GLM_LETTER": return new Definition(QuestHelperQuest.THE_GOLEM, "Collect the letter", "Ruins of Uzer",
				"Pick up the letter west of the golem.", new WorldPoint(3479, 3092, 0));
			case "GLM_READ_LETTER": return new Definition(QuestHelperQuest.THE_GOLEM, "Read Elissa’s letter", "Inventory",
				"Read the letter for Elissa’s name.", null);
			case "GLM_ENTER": return new Definition(QuestHelperQuest.THE_GOLEM, "Enter the Uzer ruins", "Ruins of Uzer",
				"Go down the steps and inspect the ruined temple.", new WorldPoint(3493, 3090, 0));
			case "GLM_IMPLEMENT": return new Definition(QuestHelperQuest.THE_GOLEM, "Collect a strange implement", "Uzer temple",
				"Pick up the strange implement in the north-west of the ruins.", new WorldPoint(2713, 4913, 0));
			case "GLM_ELISSA": return new Definition(QuestHelperQuest.THE_GOLEM, "Speak to Elissa", "Digsite",
				"Speak to Elissa at the north-east of the Digsite about the letter.", new WorldPoint(3378, 3428, 0));
			case "GLM_NOTES": return new Definition(QuestHelperQuest.THE_GOLEM, "Find Varmen’s notes", "Exam Centre",
				"Search the bookcase in the Exam Centre for Varmen’s notes.", new WorldPoint(3367, 3332, 0));
			case "GLM_READ_NOTES": return new Definition(QuestHelperQuest.THE_GOLEM, "Read Varmen’s notes", "Inventory",
				"Read Varmen’s notes before speaking to the curator.", null);
			case "GLM_CURATOR": return new Definition(QuestHelperQuest.THE_GOLEM, "Speak to the curator", "Varrock Museum",
				"Ask Curator Haig Halen about the missing statuette.", new WorldPoint(3256, 3449, 0));
			case "GLM_KEY": return new Definition(QuestHelperQuest.THE_GOLEM, "Pickpocket the cabinet key", "Varrock Museum",
				"Pickpocket the curator for the display cabinet key.", new WorldPoint(3256, 3449, 0));
			case "GLM_CABINET": return new Definition(QuestHelperQuest.THE_GOLEM, "Retrieve the statuette", "Varrock Museum upstairs",
				"Use the key on the display cabinet upstairs and take the statuette.", new WorldPoint(3257, 3453, 1));
			case "GLM_INSTALL": return new Definition(QuestHelperQuest.THE_GOLEM, "Replace the missing statuette", "Uzer temple",
				"Place the statuette in the empty alcove.", new WorldPoint(2725, 4896, 0));
			case "GLM_EAST_S": return new Definition(QuestHelperQuest.THE_GOLEM, "Turn the south-east statuette", "Uzer temple",
				"Turn this statue until it faces the northern doors.", new WorldPoint(2725, 4896, 0));
			case "GLM_EAST_N": return new Definition(QuestHelperQuest.THE_GOLEM, "Turn the north-east statuette", "Uzer temple",
				"Turn this statue until it faces the northern doors.", new WorldPoint(2725, 4899, 0));
			case "GLM_WEST_S": return new Definition(QuestHelperQuest.THE_GOLEM, "Turn the south-west statuette", "Uzer temple",
				"Turn this statue until it faces the northern doors.", new WorldPoint(2718, 4896, 0));
			case "GLM_WEST_N": return new Definition(QuestHelperQuest.THE_GOLEM, "Turn the north-west statuette", "Uzer temple",
				"Turn this statue until it faces the northern doors.", new WorldPoint(2718, 4899, 0));
			case "GLM_THRONE": return new Definition(QuestHelperQuest.THE_GOLEM, "Inspect the demon’s lair", "Uzer temple",
				"Enter the unlocked throne room to discover the demon’s fate.", new WorldPoint(2720, 4912, 0));
			case "GLM_REPORT": return new Definition(QuestHelperQuest.THE_GOLEM, "Report the demon’s fate", "Ruins of Uzer",
				"Return to the clay golem and report the demon’s death.", new WorldPoint(3485, 3088, 0));
			case "GLM_MUSHROOM": return new Definition(QuestHelperQuest.THE_GOLEM, "Collect a black mushroom", "Ruins of Uzer",
				"Collect a black mushroom near the ruin steps.", new WorldPoint(3495, 3088, 0));
			case "GLM_INK": return new Definition(QuestHelperQuest.THE_GOLEM, "Grind the mushroom into ink", "Inventory",
				"Grind the mushroom with a pestle and mortar while carrying an empty vial.", null);
			case "GLM_FEATHER": return new Definition(QuestHelperQuest.THE_GOLEM, "Obtain a desert phoenix feather", "North-west of Uzer",
				"Steal a feather from the desert phoenix. Current Thieving 25 is required.", new WorldPoint(3414, 3154, 0));
			case "GLM_QUILL": return new Definition(QuestHelperQuest.THE_GOLEM, "Make a phoenix quill", "Inventory",
				"Use the feather on the vial of black mushroom ink.", null);
			case "GLM_PROGRAM": return new Definition(QuestHelperQuest.THE_GOLEM, "Write the golem’s program", "Inventory",
				"Use the phoenix quill on papyrus.", null);
			case "GLM_HEAD": return new Definition(QuestHelperQuest.THE_GOLEM, "Open the golem’s head", "Ruins of Uzer",
				"Use the strange implement to open the golem’s head.", new WorldPoint(3485, 3088, 0));
			case "GLM_FINISH": return new Definition(QuestHelperQuest.THE_GOLEM, "Reprogram the clay golem", "Ruins of Uzer",
				"Use the written program on the open golem to complete the quest.", new WorldPoint(3485, 3088, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsH(String name)
	{
		if (name.startsWith("HETTY_")) return earlyQuestDefinitions(name);
		if (name.startsWith("HFD_")) return hfdDefinitions(name);
		switch (name)
		{
			case "HFS_START": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Speak to the Strange Old Man", "Barrows",
				"Ask about the strange icon and accept the miniquest.", new WorldPoint(3564, 3294, 0));
			case "HFS_DHAROK": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Investigate Dharok’s mound", "Barrows",
				"Dig and search the sarcophagus. Defeat Dharok if he appears, or leave the tunnel for later.", new WorldPoint(3575, 3299, 0));
			case "HFS_AHRIM": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Investigate Ahrim’s mound", "Barrows",
				"Dig and search the sarcophagus. Defeat Ahrim if he appears, or leave the tunnel for later.", new WorldPoint(3564, 3291, 0));
			case "HFS_KARIL": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Investigate Karil’s mound", "Barrows",
				"Dig and search the sarcophagus. Defeat Karil if he appears, or leave the tunnel for later.", new WorldPoint(3567, 3274, 0));
			case "HFS_GUTHAN": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Investigate Guthan’s mound", "Barrows",
				"Dig and search the sarcophagus. Defeat Guthan if he appears, or leave the tunnel for later.", new WorldPoint(3578, 3281, 0));
			case "HFS_TORAG": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Investigate Torag’s mound", "Barrows",
				"Dig and search the sarcophagus. Defeat Torag if he appears, or leave the tunnel for later.", new WorldPoint(3553, 3281, 0));
			case "HFS_VERAC": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Investigate Verac’s mound", "Barrows",
				"Dig and search the sarcophagus. Defeat Verac if he appears, or leave the tunnel for later.", new WorldPoint(3556, 3297, 0));
			case "HFS_EXIT_EARLY": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Return to the remaining mounds", "Barrows tunnels",
				"Leave by the ladder to defeat the remaining brothers at their mounds. Keep your current run by leaving the chest unsearched.", new WorldPoint(3551, 9695, 0));
			case "HFS_TUNNEL": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Enter the tunnel under Barrows", "Barrows",
				"Return to the sarcophagus with the hidden tunnel. Follow the guide to the central chest.", new WorldPoint(3564, 3294, 0));
			case "HFS_LAST": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Defeat the last Barrows brother", "Barrows tunnels",
				"Open the central chest if the final brother has not appeared. Defeat him before searching the chest.", new WorldPoint(3551, 9695, 0));
			case "HFS_LOOT": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Retrieve the strange icon", "Barrows tunnels",
				"Check all six kills and leave six slots free before searching the chest.", new WorldPoint(3551, 9695, 0));
			case "HFS_EXIT": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Leave the Barrows tunnels", "Barrows tunnels",
				"Leave the tunnels with the strange icon and return to the Strange Old Man.", new WorldPoint(3551, 9695, 0));
			case "HFS_FINISH": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Give the Strange Old Man the icon", "Barrows",
				"Hand over the strange icon and finish the conversation to receive the lamp and crypt map.", new WorldPoint(3564, 3294, 0));
			case "HFS_LAMP": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Rub the dusty lamp", "Current location",
				"Rub the dusty lamp to receive 20,000 Prayer XP. You can also destroy and reclaim it from the Strange Old Man later.", new WorldPoint(3564, 3294, 0));
			case "HFS_MAP": return new Definition(QuestHelperQuest.HIS_FAITHFUL_SERVANTS, "Study the crypt map", "Current location",
				"Study the crypt map to unlock the Barrows tunnel minimap permanently.", new WorldPoint(3564, 3294, 0));
			case "HC_START": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Speak to Ceril Carnillean", "Carnillean Mansion",
				"Ask Ceril about the stolen armour.", new WorldPoint(2569, 3275, 0));
			case "HC_CAVE_INTRO": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Enter the cult cave", "East of the Clock Tower",
				"Enter the cave to meet Clivet.", new WorldPoint(2587, 3235, 0));
			case "HC_CHOOSE": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Choose a side with Clivet", "Cult cave entrance",
				"Refuse Clivet to help Ceril, or accept to help Hazeel. Helping Ceril requires defeating Alomone at level 13.", new WorldPoint(2569, 9682, 0));
			case "HC_EXIT_VALVES": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Leave the cave to reach the valves", "Cult cave stairs",
				"Take the stairs back to the surface.", new WorldPoint(2571, 9684, 0));
			case "HC_WEST": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Set the western valve right", "West of the Clock Tower",
				"Turn the valve to the right.", new WorldPoint(2562, 3247, 0));
			case "HC_BRIDGE": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Set the bridge valve right", "Carnillean bridge",
				"Turn the valve to the right.", new WorldPoint(2572, 3263, 0));
			case "HC_EAST": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Set the eastern valve left", "East of the Clock Tower",
				"Turn the valve to the left.", new WorldPoint(2585, 3245, 0));
			case "HC_ZOO": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Set the zoo valve right", "South of the Ardougne Zoo",
				"Turn the valve to the right.", new WorldPoint(2597, 3263, 0));
			case "HC_MONASTERY": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Set the monastery valve right", "North of Ardougne Monastery",
				"Turn the valve to the right.", new WorldPoint(2611, 3242, 0));
			case "HC_CAVE_VISIT": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Return to the cult cave", "East of the Clock Tower",
				"Enter the cave once the valves are set.", new WorldPoint(2587, 3235, 0));
			case "HC_RAFT": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Cross to Alomone’s hideout", "Cult cave raft",
				"Board the raft. If the current prevents departure, check the outside valves again.", new WorldPoint(2568, 9679, 0));
			case "HC_RETURN_RAFT": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Take the raft back to the entrance", "Alomone’s hideout raft",
				"Board the raft to return to the cave entrance.", new WorldPoint(2607, 9693, 0));
			case "HC_CAVE_OUT": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Return to the surface", "Cult cave stairs",
				"Leave the cave through the stairs.", new WorldPoint(2571, 9684, 0));
			case "HC_POISON_CAVE": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Return to Clivet", "East of the Clock Tower",
				"Enter the cave and ask Clivet for the quest item.", new WorldPoint(2587, 3235, 0));
			case "HC_POISON": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Collect the quest poison", "Clivet, cult cave entrance",
				"Ask Clivet for the quest item. Leave one inventory slot free.", new WorldPoint(2569, 9682, 0));
			case "HC_EXIT_POISON": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Leave with the quest item", "Cult cave stairs",
				"Take the stairs and head to Carnillean Mansion.", new WorldPoint(2571, 9684, 0));
			case "HC_KITCHEN_POISON": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Enter the mansion kitchen", "Carnillean Mansion, kitchen ladder",
				"Climb down to the basement kitchen.", new WorldPoint(2570, 3267, 0));
			case "HC_RANGE": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Use the quest item on the range", "Carnillean Mansion, basement",
				"Use Clivet’s quest item on the cooking range.", new WorldPoint(2538, 9699, 0));
			case "HC_EXIT_KITCHEN": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Go upstairs from the kitchen", "Carnillean Mansion, basement ladder",
				"Climb out of the kitchen and find Ceril.", new WorldPoint(2544, 9694, 0));
			case "HC_TELL": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Speak to Ceril after the kitchen", "Carnillean Mansion",
				"Talk to Ceril about what happened in the kitchen.", new WorldPoint(2569, 3275, 0));
			case "HC_MARK": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Report back to Clivet", "Cult cave entrance",
				"Ask Clivet about the next task and receive Hazeel’s mark.", new WorldPoint(2569, 9682, 0));
			case "HC_ALOMONE": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Receive Alomone’s instructions", "Alomone’s hideout",
				"Talk to Alomone about recovering the scroll.", new WorldPoint(2607, 9673, 0));
			case "HC_KEY_LADDER": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Enter the kitchen for the key", "Carnillean Mansion, kitchen ladder",
				"Go down to the kitchen and look for the crate.", new WorldPoint(2570, 3267, 0));
			case "HC_KEY": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Find the chest key", "Carnillean Mansion, basement crate",
				"Search the crate to obtain the key for the hidden chest.", new WorldPoint(2545, 9696, 0));
			case "HC_KEY_EXIT": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Leave the kitchen with the key", "Carnillean Mansion, basement ladder",
				"Take the ladder back upstairs.", new WorldPoint(2544, 9694, 0));
			case "HC_WALL": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Open the hidden room", "Carnillean Mansion, first floor",
				"Go upstairs, knock on the wall, then climb the hidden ladder.", new WorldPoint(2572, 3270, 1));
			case "HC_SCROLL": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Retrieve Hazeel’s scroll", "Carnillean Mansion, hidden chest",
				"Use the chest key on the chest to collect the scroll.", new WorldPoint(2571, 3269, 2));
			case "HC_RETURN_CAVE": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Bring the scroll to the cave", "East of the Clock Tower",
				"Leave the hidden room and return to the cave with the scroll.", new WorldPoint(2587, 3235, 0));
			case "HC_RETURN_SCROLL_RAFT": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Cross the sewer with the scroll", "Cult cave raft",
				"Board the raft and bring the scroll to Alomone.", new WorldPoint(2568, 9679, 0));
			case "HC_HAZEEL_FINISH": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Deliver the scroll to Alomone", "Alomone’s hideout",
				"Hand over the scroll and complete the dialogue to claim the reward.", new WorldPoint(2607, 9673, 0));
			case "HC_CONFRONT": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Confront Alomone about the armour", "Alomone’s hideout",
				"Speak to Alomone and ask about the stolen armour.", new WorldPoint(2607, 9673, 0));
			case "HC_FIGHT": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Defeat Alomone", "Alomone’s hideout",
				"Defeat the level-13 cultist before searching the armour chest.", new WorldPoint(2607, 9673, 0));
			case "HC_ARMOUR": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Retrieve the Carnillean armour", "Alomone’s hideout chest",
				"Search the chest for the stolen armour.", new WorldPoint(2611, 9674, 0));
			case "HC_HAND_ARMOUR": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Return the stolen armour", "Carnillean Mansion",
				"Give Ceril the armour. Continue investigating after the first reward screen.", new WorldPoint(2569, 3275, 0));
			case "HC_EVIDENCE": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Search for proof against Jones", "Carnillean Mansion, upstairs cupboard",
				"Search the first-floor cupboard for the cult evidence.", new WorldPoint(2574, 3267, 1));
			case "HC_CERIL_FINISH": return new Definition(QuestHelperQuest.HAZEEL_CULT, "Report the evidence to Ceril", "Carnillean Mansion",
				"Finish the conversation and claim the real quest reward.", new WorldPoint(2569, 3275, 0));
			case "HELP_FRED": return new Definition(QuestHelperQuest.SHEEP_SHEARER, "Fred · Sheep Shearer", "Lumbridge farm",
				"Help Fred the Farmer north of Lumbridge.", new WorldPoint(3190, 3273, 0));
			case "HEART_START": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Meet the prince at the Teomat", "The Teomat",
				"Meet the prince at the Teomat.", new WorldPoint(1454, 3173, 0));
			case "HEART_INN": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Investigate the inn and shop", "Quetzacalli Gorge",
				"Investigate the inn and shop.", new WorldPoint(1499, 3224, 0));
			case "HEART_TOWER": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Find the prince and the recruits", "Tower of Ascension",
				"Find the prince and the recruits.", new WorldPoint(1656, 3219, 0));
			case "HEART_FIRST": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Complete the first tower trial", "Tower of Ascension",
				"Complete the first tower trial.", new WorldPoint(1635, 3221, 0));
			case "HEART_SECOND": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Complete the combat trial", "Tower of Ascension",
				"Complete the combat trial.", new WorldPoint(1635, 3221, 0));
			case "HEART_THIRD": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Complete the investigation trial", "Tower of Ascension",
				"Complete the investigation trial.", new WorldPoint(1635, 3221, 0));
			case "HEART_FOURTH": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Complete the final trial", "Tower of Ascension",
				"Complete the final trial.", new WorldPoint(1635, 3221, 0));
			case "HEART_ROBES": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Collect the Emissary disguise", "Tower of Ascension",
				"Collect the Emissary disguise.", new WorldPoint(1638, 3217, 0));
			case "HEART_TEMPLE": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Attend the sermon and see Fides", "Twilight Temple",
				"Attend the sermon and see Fides.", new WorldPoint(1687, 3247, 0));
			case "HEART_RUINS": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Enter and clear the icy ruins", "Tapoyauik",
				"Enter and clear the icy ruins.", new WorldPoint(1693, 3231, 0));
			case "HEART_LEVERS": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Operate the four levers", "Tapoyauik",
				"Operate the four levers.", new WorldPoint(1693, 3231, 0));
			case "HEART_STATUES": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Repair and activate the statues", "Tapoyauik",
				"Repair and activate the statues.", new WorldPoint(1693, 3231, 0));
			case "HEART_BOSS": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Defeat the frost nagua", "Tapoyauik",
				"Defeat the frost nagua.", new WorldPoint(1693, 3231, 0));
			case "HEART_FINISH": return new Definition(QuestHelperQuest.THE_HEART_OF_DARKNESS, "Report to Teokan Servius", "Sunrise Palace",
				"Report to Teokan Servius.", new WorldPoint(1681, 3168, 0));
			case "HISTORY_START": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Meet Jorral", "Outpost",
				"Meet Jorral.", new WorldPoint(2436, 3346, 0));
			case "HISTORY_MERCHANT": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Speak to the silver merchant", "East Ardougne market",
				"Speak to the silver merchant.", new WorldPoint(2658, 3316, 0));
			case "HISTORY_DIG": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Find the journal with the enchanted key", "North of Castle Wars",
				"Find the journal with the enchanted key.", new WorldPoint(2442, 3140, 0));
			case "HISTORY_BLANIN": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Ask Blanin about Dron", "Rellekka",
				"Ask Blanin about Dron.", new WorldPoint(2673, 3670, 0));
			case "HISTORY_DRON": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Speak to Dron", "Rellekka",
				"Speak to Dron.", new WorldPoint(2661, 3698, 0));
			case "HISTORY_DROALAK": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Speak to Droalak", "Port Phasmatys",
				"Speak to Droalak.", new WorldPoint(3659, 3468, 0));
			case "HISTORY_MELINA": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Deliver a sapphire amulet to Melina", "Port Phasmatys",
				"Deliver a sapphire amulet to Melina.", new WorldPoint(3674, 3479, 0));
			case "HISTORY_SCROLL": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Collect Droalak's scroll", "Port Phasmatys",
				"Collect Droalak's scroll.", new WorldPoint(3659, 3468, 0));
			case "HISTORY_EVIDENCE": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Deliver the evidence to Jorral", "Outpost",
				"Deliver the evidence to Jorral.", new WorldPoint(2436, 3346, 0));
			case "HISTORY_KING": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Take the letter to King Lathas", "East Ardougne castle",
				"Take the letter to King Lathas.", new WorldPoint(2572, 3296, 0));
			case "HISTORY_FINISH": return new Definition(QuestHelperQuest.MAKING_HISTORY, "Deliver the king's reply", "Outpost",
				"Deliver the king's reply.", new WorldPoint(2436, 3346, 0));
			case "HERD_START": return new Definition(QuestHelperQuest.SHEEP_HERDER, "Ask Councillor Halgrive about the sheep", "East Ardougne church",
				"Talk to Halgrive to get the poisoned feed.", new WorldPoint(2615, 3298, 0));
			case "HERD_OUTFIT": return new Definition(QuestHelperQuest.SHEEP_HERDER, "Buy the protective outfit from Orbon", "East Ardougne church",
				"Give Doctor Orbon 100 coins for the protective jacket and trousers.", new WorldPoint(2616, 3306, 0));
			case "HERD_PEN": return new Definition(QuestHelperQuest.SHEEP_HERDER, "Herd and feed the loose sheep", "North Ardougne sheep pen",
				"Equip the outfit, take the cattle prod, herd any remaining colours into the pen and feed them.", new WorldPoint(2594, 3362, 0));
			case "HERD_BONES": return new Definition(QuestHelperQuest.SHEEP_HERDER, "Collect and burn the remaining bones", "North Ardougne incinerator",
				"Collect and incinerate one set of bones at a time. Check the guide for the remaining colours.", new WorldPoint(2607, 3361, 0));
			case "HERD_FINISH": return new Definition(QuestHelperQuest.SHEEP_HERDER, "Report the work to Halgrive", "East Ardougne church",
				"Return to Halgrive when all four sets of bones are incinerated.", new WorldPoint(2615, 3298, 0));
			case "HG_START": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Ask King Arthur about the Holy Grail", "Camelot",
				"Accept the quest and go upstairs to consult Merlin.", new WorldPoint(2763, 3513, 0));
			case "HG_PRIEST": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Sail to Entrana and speak to the High Priest", "Port Sarim",
				"Bank restricted weapons and armour before boarding, then speak to the High Priest on Entrana.", new WorldPoint(3048, 3235, 0));
			case "HG_HIGH_PRIEST": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Speak to the High Priest", "Entrana",
				"Speak to the High Priest in the church and follow the guide’s dialogue.", new WorldPoint(2851, 3348, 0));
			case "HG_NAPKIN": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Collect the table napkin", "Galahad’s house",
				"Speak to Galahad west of McGrubor’s Wood.", new WorldPoint(2612, 3475, 0));
			case "HG_WHISTLES": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Collect two magic whistles", "Draynor Manor",
				"Bring the holy table napkin and follow the guide to the top floor.", new WorldPoint(3107, 3359, 2));
			case "HG_TITAN": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Enter the Fisher Realm and defeat the Titan", "Brimhaven tower",
				"Blow a whistle under the tower, then deal the final blow to the Titan with Excalibur.", new WorldPoint(2742, 3236, 0));
			case "HG_FISHER": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Speak to the Fisher King", "Fisher Realm",
				"Ask the fisherman about the castle, ring the bell at the wall and finish the Fisher King’s dialogue.", new WorldPoint(2762, 4694, 0));
			case "HG_FEATHER": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Collect the magic gold feather", "Camelot",
				"Speak to King Arthur with an empty inventory slot.", new WorldPoint(2763, 3513, 0));
			case "HG_PERCIVAL": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Find Sir Percival", "Goblin Village",
				"Open the sacks and give Percival one whistle. Keep the other for your return.", new WorldPoint(2962, 3506, 0));
			case "HG_GRAIL": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Return to the Fisher Realm for the Grail", "Brimhaven tower",
				"Blow your whistle and collect the Grail from the restored castle’s east tower.", new WorldPoint(2742, 3236, 0));
			case "HG_FINISH": return new Definition(QuestHelperQuest.HOLY_GRAIL, "Deliver the Holy Grail", "Camelot",
				"Speak to King Arthur with the Grail.", new WorldPoint(2763, 3513, 0));
			case "HE_START": return new Definition(QuestHelperQuest.HEROES_QUEST, "Speak to Achietties", "Heroes’ Guild",
				"Apply to join the Heroes’ Guild. Arrange an opposite-gang partner for the armband.", new WorldPoint(2904, 3511, 0));
			case "HE_GERRANT": return new Definition(QuestHelperQuest.HEROES_QUEST, "Ask Gerrant for snail slime", "Port Sarim",
				"Ask how to catch a lava eel and collect blamish snail slime.", new WorldPoint(3013, 3224, 0));
			case "HE_OIL": return new Definition(QuestHelperQuest.HEROES_QUEST, "Prepare an oily fishing rod", "Inventory",
				"Combine blamish snail slime with an unfinished harralander potion, then apply the oil to your fishing rod.", null);
			case "HE_TAV_ENTRY": return new Definition(QuestHelperQuest.HEROES_QUEST, "Enter Taverley Dungeon for the lava eel", "Taverley Dungeon entrance",
				"Bring an oily rod, bait and dragonfire protection. Use the pipe at Agility 70 or the dusty-key route.", new WorldPoint(2884, 3397, 0));
			case "HE_DUSTY": return new Definition(QuestHelperQuest.HEROES_QUEST, "Obtain a dusty key", "Taverley Dungeon jail",
				"Get a jail key from the jailer, free Velrak and ask him for a dusty key.", new WorldPoint(2930, 9685, 0));
			case "HE_FISH": return new Definition(QuestHelperQuest.HEROES_QUEST, "Catch a raw lava eel", "Taverley Dungeon",
				"Pass through the blue-dragon area and use an oily rod with fishing bait at the lava.", new WorldPoint(2898, 9764, 0));
			case "HE_COOK": return new Definition(QuestHelperQuest.HEROES_QUEST, "Cook the lava eel", "Available cooking fire or range",
				"Cook the raw lava eel on a fire or range and keep it for Achietties.", null);
			case "HE_KATRINE": return new Definition(QuestHelperQuest.HEROES_QUEST, "Ask Katrine for the master thief assignment", "Black Arm hideout",
				"Ask Katrine about the rank of master thief and get the Brimhaven password.", new WorldPoint(3185, 3385, 0));
			case "HE_TROBERT": return new Definition(QuestHelperQuest.HEROES_QUEST, "Collect the mansion papers", "Brimhaven hideout",
				"Enter the Brimhaven hideout and get the identity papers from Trobert.", new WorldPoint(2811, 3170, 0));
			case "HE_MANSION": return new Definition(QuestHelperQuest.HEROES_QUEST, "Enter the mansion in disguise", "Scarface Pete’s mansion",
				"Wear the plain black full helm, platebody and platelegs and show the identity papers.", new WorldPoint(2774, 3187, 0));
			case "HE_BLACK_GRIP": return new Definition(QuestHelperQuest.HEROES_QUEST, "Set up the key exchange and lure Grip", "Scarface Pete’s mansion",
				"Get the miscellaneous key from Grip and give it to your Phoenix partner. Lure Grip to the cupboard when your partner is ready.", new WorldPoint(2776, 3196, 0));
			case "HE_CHEST": return new Definition(QuestHelperQuest.HEROES_QUEST, "Collect the candlesticks", "Scarface Pete’s mansion",
				"Use Grip’s keyring to open the treasure room and take two candlesticks. Give one to your partner.", new WorldPoint(2766, 3199, 0));
			case "HE_KATRINE_RETURN": return new Definition(QuestHelperQuest.HEROES_QUEST, "Claim the armband from Katrine", "Black Arm hideout",
				"Take your candlestick to Katrine, or ask her for a replacement armband if already earned.", new WorldPoint(3185, 3385, 0));
			case "HE_STRAVEN": return new Definition(QuestHelperQuest.HEROES_QUEST, "Ask Straven for the master thief assignment", "Phoenix hideout",
				"Ask Straven about the rank of master thief and get the Brimhaven password.", new WorldPoint(3244, 3383, 0));
			case "HE_ALFONSE": return new Definition(QuestHelperQuest.HEROES_QUEST, "Speak to Alfonse and Charlie", "Brimhaven restaurant",
				"Use the password in the restaurant and learn how to get to the side entrance.", new WorldPoint(2792, 3186, 0));
			case "HE_PHOENIX_KEY": return new Definition(QuestHelperQuest.HEROES_QUEST, "Receive the miscellaneous key", "Brimhaven restaurant",
				"Meet your Black Arm partner and receive Grip’s miscellaneous key from them.", new WorldPoint(2792, 3186, 0));
			case "HE_PHOENIX_GRIP": return new Definition(QuestHelperQuest.HEROES_QUEST, "Reach the side room and defeat Grip", "Scarface Pete’s side entrance",
				"Unlock the side door and fight Grip from the side room once your partner has lured him.", new WorldPoint(2781, 3197, 0));
			case "HE_PHOENIX_CANDLE": return new Definition(QuestHelperQuest.HEROES_QUEST, "Receive Pete’s candlestick", "Scarface Pete’s mansion",
				"Wait for your partner to retrieve the candlesticks and give you one.", new WorldPoint(2781, 3197, 0));
			case "HE_STRAVEN_RETURN": return new Definition(QuestHelperQuest.HEROES_QUEST, "Claim the armband from Straven", "Phoenix hideout",
				"Take your candlestick to Straven, or ask him for a replacement armband if already earned.", new WorldPoint(3244, 3383, 0));
			case "HE_ICE": return new Definition(QuestHelperQuest.HEROES_QUEST, "Obtain ice gloves", "White Wolf Mountain",
				"Mine through the rockslide and follow the guide to defeat the Ice Queen and take her gloves.", new WorldPoint(2839, 3518, 0));
			case "HE_ENTRANA": return new Definition(QuestHelperQuest.HEROES_QUEST, "Sail to Entrana with your gloves", "Port Sarim dock",
				"Bank restricted equipment and keep your ice gloves or Smiths gloves (i). Sail with the monks.", new WorldPoint(3047, 3236, 0));
			case "HE_FIREBIRD": return new Definition(QuestHelperQuest.HEROES_QUEST, "Collect a fire feather", "Entrana",
				"Defeat the firebird and equip your ice gloves or Smiths gloves (i) before picking up the feather.", new WorldPoint(2840, 3374, 0));
			case "HE_FINISH": return new Definition(QuestHelperQuest.HEROES_QUEST, "Deliver all three proofs to Achietties", "Heroes’ Guild",
				"Bring the cooked lava eel, master thieves’ armband and fire feather.", new WorldPoint(2904, 3511, 0));
			case "HALLOW_START": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Ask Veliaf about the Sanguinesti Myreque", "Burgh de Rott pub",
				"Speak to Veliaf in the basement about getting into Meiyerditch.", new WorldPoint(3490, 3232, 0));
			case "HALLOW_BOAT": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Repair the boat", "Burgh de Rott boathouse",
				"Use a plank on the boat, then repair the chute.", new WorldPoint(3524, 3178, 0));
			case "HALLOW_CHUTE": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Repair the boat chute", "Burgh de Rott boathouse",
				"Use the remaining plank and four nails on the chute.", new WorldPoint(3523, 3175, 0));
			case "HALLOW_LAUNCH": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Launch the boat to Meiyerditch", "Burgh de Rott boathouse",
				"Push the boat, then board it for Meiyerditch.", new WorldPoint(3523, 3170, 0));
			case "HALLOW_ENTER": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Get through the Meiyerditch wall", "Meiyerditch landing",
				"Kick down the marked floorboard, climb down and go over the rubble.", new WorldPoint(3589, 3173, 1));
			case "HALLOW_CITIZEN": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Ask a resident about the Myreque", "Southern Meiyerditch",
				"Speak to a resident and get a referral to Old Man Ral.", new WorldPoint(3601, 3189, 0));
			case "HALLOW_RAL": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Talk to Old Man Ral", "Southern Meiyerditch",
				"Tell Ral that a friend called him the Sage of Sanguinesti.", new WorldPoint(3604, 3208, 0));
			case "HALLOW_POTS": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Find the key on the rooftop route", "Meiyerditch rooftop course",
				"Follow the sickle marks until you can search the pots for a door key.", new WorldPoint(3608, 3222, 0));
			case "HALLOW_LADDER": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Recover the top of the ladder", "Meiyerditch rooftop course",
				"Open the door with the key and follow the guide to the ladder piece.", new WorldPoint(3625, 3240, 2));
			case "HALLOW_REPAIR": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Repair the rooftop ladder", "Meiyerditch rooftop course",
				"Fit the ladder top to the damaged ladder.", new WorldPoint(3629, 3240, 1));
			case "HALLOW_HIDEOUT": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Reach Vertida in the hideout", "Meiyerditch Myreque hideout",
				"Use a knife or sickle at the secret wall, press the symbol and enter through the rug.", new WorldPoint(3639, 3249, 0));
			case "HALLOW_RECOVER_LETTER": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Replace Vertida’s message", "Meiyerditch Myreque hideout",
				"Speak to Vertida for a replacement message.", new WorldPoint(3639, 3249, 0));
			case "HALLOW_VELIAF_LETTER": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Take Vertida’s message to Veliaf", "Burgh de Rott pub",
				"Give Veliaf the message and ask what to do next.", new WorldPoint(3490, 3232, 0));
			case "HALLOW_DREZEL": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Ask Drezel about the disturbance", "Paterdomus",
				"Speak to Drezel underneath the temple.", new WorldPoint(3422, 3485, 0));
			case "HALLOW_BUSH": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Investigate the bushes", "West of Paterdomus",
				"Leave by the west ladder, then search the bushes west of the temple.", new WorldPoint(3390, 3480, 0));
			case "HALLOW_WITNESS": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Report the sighting to Drezel", "Paterdomus",
				"Return through the west trapdoor and tell Drezel what you saw.", new WorldPoint(3405, 3507, 0));
			case "HALLOW_ROALD": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Warn King Roald", "Varrock Palace",
				"Speak to King Roald and finish the dialogue.", new WorldPoint(3222, 3473, 0));
			case "HALLOW_WARN": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Report back to Veliaf", "Burgh de Rott pub",
				"Report what happened at Paterdomus and ask Veliaf where to go next.", new WorldPoint(3490, 3232, 0));
			case "HALLOW_RETURN": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Return to Vertida in Meiyerditch", "Meiyerditch Myreque hideout",
				"Cross on the repaired boat. Follow the guide through the mine or use the rooftop route to Vertida.", new WorldPoint(3639, 3249, 0));
			case "HALLOW_SAFALAAN": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Meet Safalaan on the walls", "Castle Drakan walls",
				"Follow the western wall to Safalaan and collect your sketching supplies.", new WorldPoint(3585, 3331, 0));
			case "HALLOW_NORTH": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Sketch the north wall", "North of Castle Drakan",
				"Use the charcoal on papyrus at the sickle mark.", new WorldPoint(3556, 3379, 0));
			case "HALLOW_WEST": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Sketch the west wall", "West of Castle Drakan",
				"Use the charcoal on papyrus at the sickle mark.", new WorldPoint(3522, 3357, 0));
			case "HALLOW_SOUTH": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Attempt the south-wall sketch", "South of Castle Drakan",
				"Use charcoal and papyrus at the mark. Be ready to survive five attacks from Vanstrom.", new WorldPoint(3572, 3331, 0));
			case "HALLOW_SARIUS": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Speak to Sarius after the ambush", "South of Castle Drakan",
				"Speak to Sarius, then finish the last sketch if it is still missing.", new WorldPoint(3572, 3331, 0));
			case "HALLOW_LAST_SKETCH": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Finish the south-wall sketch", "South of Castle Drakan",
				"Use the charcoal and papyrus again at the south-wall sickle mark.", new WorldPoint(3572, 3331, 0));
			case "HALLOW_FIREPLACE": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Read the hidden message", "Northern Meiyerditch",
				"Use a knife on the fireplace and read the message.", new WorldPoint(3627, 3253, 0));
			case "HALLOW_HAND_SKETCHES": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Take the sketches to Safalaan", "Meiyerditch Myreque hideout",
				"Show Safalaan the three sketches and follow the portrait clue.", new WorldPoint(3639, 3249, 0));
			case "HALLOW_LAB_KEY": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Recover the ornate key", "Northern Meiyerditch",
				"Use a knife on the portrait near the fireplace and inspect it.", new WorldPoint(3627, 3248, 0));
			case "HALLOW_LAB_OPEN": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Unlock the laboratory", "Northern Meiyerditch",
				"Slash the tapestry and use the ornate key on the statue.", new WorldPoint(3643, 3305, 0));
			case "HALLOW_BOOK": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Telegrab the Haemalchemy book", "Meiyerditch laboratory",
				"Search the broken rune case if needed, then cast Telekinetic Grab on the book.", new WorldPoint(3643, 3305, 0));
			case "HALLOW_HAND_BOOK": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Take the book to Safalaan", "Meiyerditch Myreque hideout",
				"Give Safalaan the book and take the sealed message.", new WorldPoint(3639, 3249, 0));
			case "HALLOW_RECOVER_SEALED": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Replace Safalaan’s sealed message", "Meiyerditch Myreque hideout",
				"Speak to Safalaan for a replacement sealed message.", new WorldPoint(3639, 3249, 0));
			case "HALLOW_FINISH": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Deliver the sealed message", "Burgh de Rott pub",
				"Give Safalaan’s message to Veliaf to finish the quest.", new WorldPoint(3490, 3232, 0));
			case "HALLOW_TOME": return new Definition(QuestHelperQuest.DARKNESS_OF_HALLOWVALE, "Read the remaining tome chapters", "Inventory",
				"Choose a skill with base level 30 or higher for each chapter.", null);
			case "HOPE_START": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Talk to Garth at Ver Sinhaza", "Theatre of Blood entrance",
				"Talk to Garth and watch the arrival at the Theatre.", new WorldPoint(3668, 3217, 0));
			case "HOPE_SAFALAAN": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Report to Safalaan", "Meiyerditch Myreque hideout",
				"Enter the old Myreque hideout and tell Safalaan what happened.", new WorldPoint(3639, 3249, 0));
			case "HOPE_RUBBLE": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Find the route above the bank", "Meiyerditch bank",
				"Climb over the bank rubble and reach Harpert.", new WorldPoint(3642, 3207, 0));
			case "HOPE_HARPERT": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Pay Harpert for the route", "Meiyerditch rooftops",
				"Bring 1,000 coins to pay Harpert for the route to the Theatre window.", new WorldPoint(3644, 3211, 0));
			case "HOPE_SPY": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Spy through the Theatre window", "Theatre of Blood rooftops",
				"Follow the vents and rooftop obstacles to the red window.", new WorldPoint(3687, 3221, 2));
			case "HOPE_REPORT": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Tell Safalaan what you saw", "Meiyerditch Myreque hideout",
				"Return to the hideout and report the conversation.", new WorldPoint(3639, 3249, 0));
			case "HOPE_FLAYGIAN": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Speak to Flaygian", "Meiyerditch Myreque hideout",
				"Ask Flaygian about the recovered research.", new WorldPoint(3639, 3249, 0));
			case "HOPE_SAFALAAN_NOTES": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Follow up with Safalaan", "Meiyerditch Myreque hideout",
				"Speak to Safalaan before heading to Serafina’s house.", new WorldPoint(3639, 3249, 0));
			case "HOPE_SERAFINA": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Meet Safalaan at Serafina’s house", "Western Meiyerditch",
				"Go downstairs and examine the locked door with Safalaan.", new WorldPoint(3593, 3274, 0));
			case "HOPE_WATER": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Fill the vial at the broken fountain", "Western Meiyerditch",
				"Search for an empty vial in Serafina’s cellar if needed. Fill it at the broken fountain just north of the house.", new WorldPoint(3593, 3274, 0));
			case "HOPE_TEST_POTION": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Try the water-based potion", "Serafina’s cellar",
				"Search the cellar for the missing ingredients and tools, mix the potion and try it on the door.", new WorldPoint(3593, 3274, 0));
			case "HOPE_BLOOD": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Make and use the blood potion", "Serafina’s cellar",
				"Ask Safalaan for blood in an empty vial, then make the second potion and use it on the door.", new WorldPoint(3593, 3274, 0));
			case "HOPE_OLD_NOTES": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Recover the old notes", "Serafina’s cellar",
				"Search the chest and give the notes to Safalaan.", new WorldPoint(3593, 3274, 0));
			case "HOPE_ABOMINATION": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Defeat the Abomination", "Meiyerditch Myreque hideout",
				"Speak to Safalaan when equipped for the fight. Use the pillars as cover and bring food and a restore if available.", new WorldPoint(3639, 3249, 0));
			case "HOPE_AFTER_ABOMINATION": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Speak to Safalaan after the fight", "Meiyerditch Myreque hideout",
				"Speak to Safalaan after defeating the Abomination.", new WorldPoint(3639, 3249, 0));
			case "HOPE_RAL": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Meet Safalaan below Ral’s house", "Southern Meiyerditch",
				"Use the trapdoor in Ral’s house to reach the new hideout.", new WorldPoint(3605, 3215, 0));
			case "HOPE_VERTIDA": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Read Flaygian’s notes", "Old Man Ral’s basement",
				"Speak to Vertida, read the notes and ask about the Rod of Ivandis.", new WorldPoint(3605, 3215, 0));
			case "HOPE_RECLAIM_ROD": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Reclaim a Rod of Ivandis", "Burgh de Rott pub",
				"Ask Veliaf for the rod after learning about it from Vertida. If you already received the replacement, recover your rod or make another.", new WorldPoint(3490, 3232, 0));
			case "HOPE_GEM": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Fit the emerald to the blessed sickle", "Old Man Ral’s basement",
				"Search the crates for the blessed sickle and silver chain. Fit the emerald using a chisel.", new WorldPoint(3605, 3215, 0));
			case "HOPE_ENCHANT": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Enchant the emerald sickle", "Current location",
				"Use Lvl-2 Enchant or an enchant emerald or jade tablet.", null);
			case "HOPE_ASSEMBLE": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Assemble the Ivandis flail", "Old Man Ral’s basement",
				"Combine the chain, enchanted sickle and Rod of Ivandis.", new WorldPoint(3605, 3215, 0));
			case "HOPE_ARM": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Report to Safalaan with the flail", "Old Man Ral’s basement",
				"Show Safalaan the finished flail and prepare to confront Ranis.", new WorldPoint(3605, 3215, 0));
			case "HOPE_KAEL": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Meet Kael for the fight", "Theatre of Blood entrance",
				"Equip the Ivandis flail and speak to Kael to prepare for Ranis.", new WorldPoint(3659, 3218, 0));
			case "HOPE_RANIS": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Defeat Ranis Drakan", "Ver Sinhaza arena",
				"Fight Ranis with the Ivandis flail, move away from his charged attack and clear the summoned vyrewatch.", new WorldPoint(3659, 3218, 0));
			case "HOPE_DEBRIEF": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Report to Kael after Ranis", "Theatre of Blood entrance",
				"Leave the arena and speak to Kael near the Theatre.", new WorldPoint(3659, 3218, 0));
			case "HOPE_FINISH": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Return to Safalaan", "Old Man Ral’s basement",
				"Return to the hideout under Old Man Ral’s house to finish the quest.", new WorldPoint(3605, 3215, 0));
			case "HOPE_TOME": return new Definition(QuestHelperQuest.A_TASTE_OF_HOPE, "Read the A Taste of Hope tome", "Inventory",
				"Choose a skill with base level 35 or higher. Each chapter gives 2,500 XP.", null);
			default: throw unknown(name);
		}
	}

	private static Definition hfdDefinitions(String name)
	{
		switch (name)
		{
			case "HFD_START": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Speak to Larrissa", "Lighthouse",
				"Speak to Larrissa outside the lighthouse.", new WorldPoint(2507, 3634, 0));
			case "HFD_BRIDGE_W": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Repair the west side of the bridge", "Lighthouse bridge",
				"Use a plain plank with 30 steel nails and a hammer on the west side.", new WorldPoint(2596, 3608, 0));
			case "HFD_BRIDGE_E": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Repair the east side of the bridge", "Lighthouse bridge",
				"Cross carefully and use a plain plank with 30 steel nails and a hammer on the east side.", new WorldPoint(2598, 3608, 0));
			case "HFD_KEY": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Get the lighthouse key from Gunnjorn", "Barbarian Outpost",
				"Enter the agility course with Barcrawl access and current Agility 35, then speak to Gunnjorn.", new WorldPoint(2547, 3553, 0));
			case "HFD_ENTER": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Unlock the lighthouse", "Lighthouse",
				"Use Gunnjorn’s key to enter the lighthouse.", new WorldPoint(2509, 3636, 0));
			case "HFD_TAR": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Add swamp tar to the lamp", "Lighthouse top floor",
				"Climb to the top floor and add swamp tar to the lighting mechanism.", new WorldPoint(2445, 4601, 2));
			case "HFD_LIGHT": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Light the lamp", "Lighthouse top floor",
				"Use a tinderbox on the mechanism.", new WorldPoint(2445, 4601, 2));
			case "HFD_GLASS": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Repair the lamp’s glass", "Lighthouse top floor",
				"Use molten glass on the mechanism to finish the repair.", new WorldPoint(2445, 4601, 2));
			case "HFD_AIR": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Use the air rune on the strange wall", "Lighthouse basement",
				"Use one air rune on the strange wall.", new WorldPoint(2515, 4627, 0));
			case "HFD_WATER": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Use the water rune on the strange wall", "Lighthouse basement",
				"Use one water rune on the strange wall.", new WorldPoint(2515, 4627, 0));
			case "HFD_EARTH": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Use the earth rune on the strange wall", "Lighthouse basement",
				"Use one earth rune on the strange wall.", new WorldPoint(2515, 4627, 0));
			case "HFD_FIRE": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Use the fire rune on the strange wall", "Lighthouse basement",
				"Use one fire rune on the strange wall.", new WorldPoint(2515, 4627, 0));
			case "HFD_ARROW": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Use an arrow on the strange wall", "Lighthouse basement",
				"Offer one ordinary metal arrow.", new WorldPoint(2515, 4627, 0));
			case "HFD_SWORD": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Use a sword on the strange wall", "Lighthouse basement",
				"Offer a sword you are willing to lose, such as a bronze sword.", new WorldPoint(2515, 4627, 0));
			case "HFD_JOSSIK": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Find Jossik beyond the wall", "Lighthouse cave",
				"Enter the unlocked cave and speak to Jossik. Bring supplies for the dagannoths.", new WorldPoint(2518, 4634, 0));
			case "HFD_DAGANNOTH": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Defeat the first dagannoth", "Lighthouse cave",
				"Defeat the dagannoth before attempting its mother.", new WorldPoint(2518, 4640, 0));
			case "HFD_MOTHER": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Defeat the Dagannoth Mother", "Lighthouse cave",
				"Attack with a style or spell that matches her current colour. Use the in-game guide to follow the changes.", new WorldPoint(2518, 4640, 0));
			case "HFD_BOOK": return new Definition(QuestHelperQuest.HORROR_FROM_THE_DEEP, "Choose a damaged god book", "Lighthouse upstairs",
				"Take the rusty casket to Jossik upstairs and choose a damaged god book.", new WorldPoint(2445, 4601, 1));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsI(String name)
	{
		switch (name)
		{
			case "ISLE_START": return new Definition(QuestHelperQuest.DEATH_ON_THE_ISLE, "Meet Patzi", "Aldarin",
				"Meet Patzi.", new WorldPoint(1414, 2937, 0));
			case "ISLE_UNIFORM": return new Definition(QuestHelperQuest.DEATH_ON_THE_ISLE, "Take the butler uniform and enter Villa Lucens", "Aldarin",
				"Take the butler uniform and enter Villa Lucens.", new WorldPoint(1401, 2967, 0));
			case "ISLE_INTRO": return new Definition(QuestHelperQuest.DEATH_ON_THE_ISLE, "Introduce yourself at the villa", "Villa Lucens",
				"Introduce yourself at the villa.", new WorldPoint(1426, 2919, 0));
			case "ISLE_CELLAR": return new Definition(QuestHelperQuest.DEATH_ON_THE_ISLE, "Investigate the wine cellar", "Villa Lucens",
				"Investigate the wine cellar.", new WorldPoint(1449, 2938, 0));
			case "ISLE_EVIDENCE": return new Definition(QuestHelperQuest.DEATH_ON_THE_ISLE, "Inspect the evidence with the guards", "Villa Lucens",
				"Inspect the evidence with the guards.", new WorldPoint(1449, 2938, 0));
			case "ISLE_SUSPECTS": return new Definition(QuestHelperQuest.DEATH_ON_THE_ISLE, "Interview the suspects", "Villa Lucens",
				"Interview the suspects.", new WorldPoint(1439, 2938, 0));
			case "ISLE_THEATRE": return new Definition(QuestHelperQuest.DEATH_ON_THE_ISLE, "Investigate the theatre", "Aldarin",
				"Investigate the theatre.", new WorldPoint(1414, 2937, 0));
			case "ISLE_FINISH": return new Definition(QuestHelperQuest.DEATH_ON_THE_ISLE, "Confront the suspect and report to the guards", "Aldarin",
				"Confront the suspect and report to the guards.", new WorldPoint(1443, 2932, 0));
			case "IC_CAT": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Take a cat or kitten", "Gertrude’s house",
				"Check your bank for a cat. If you need a replacement, ask Gertrude about buying a kitten.", new WorldPoint(3148, 3413, 0));
			case "IC_START": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Speak to the Wanderer", "Wanderer’s camp",
				"Bring a cat, offer a full waterskin and tinderbox, then follow the Wanderer’s directions.", new WorldPoint(3316, 2849, 0));
			case "IC_ROCK": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Enter Sophanem through the rock", "Sophanem rock passage",
				"Use the rock passage north of Sophanem.", new WorldPoint(3324, 2858, 0));
			case "IC_MEMORY": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Complete the first flashback", "Sophanem pyramid",
				"Enter the pyramid, follow the trap route and solve the western door puzzle.", new WorldPoint(3295, 2779, 0));
			case "IC_SPHINX": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Speak to the Sphinx", "Sophanem",
				"Let your cat out and answer the Sphinx’s riddle for the token.", new WorldPoint(3301, 2785, 0));
			case "IC_PRIEST": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Show the token to the High Priest", "Sophanem",
				"Speak to the High Priest about the pyramid.", new WorldPoint(3281, 2772, 0));
			case "IC_JAR": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Recover the assigned canopic jar", "Sophanem pyramid",
				"Follow the guide to the assigned jar and defeat its guardian.", new WorldPoint(3286, 9194, 0));
			case "IC_RETURN_JAR": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Replace the canopic jar", "Sophanem pyramid",
				"Follow the guide through the flashback and return the assigned jar to its place.", new WorldPoint(3286, 9194, 0));
			case "IC_REPORT": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Report to the High Priest", "Sophanem",
				"Leave the pyramid and speak to the High Priest.", new WorldPoint(3281, 2772, 0));
			case "IC_LINEN": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Buy linen for the embalmer", "Sophanem cloth shop",
				"Buy linen from Raetul if you have none.", new WorldPoint(3311, 2787, 0));
			case "IC_SALTWATER": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Collect salt water", "Lake north of Sophanem",
				"Fill an empty bucket at the lake, or use a bag of salt from a Slayer Master instead.", new WorldPoint(3286, 2840, 0));
			case "IC_SUNTRAP": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Dry the salt water", "Sophanem suntrap",
				"Use the bucket of salt water on the suntrap to obtain salt.", new WorldPoint(3305, 2756, 0));
			case "IC_EMBALMER": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Bring the embalmer the remaining supplies", "Sophanem",
				"Give the embalmer the remaining salt, sap and linen.", new WorldPoint(3287, 2755, 0));
			case "IC_CARPENTER": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Collect the carpenter’s holy symbol", "Sophanem",
				"Give the carpenter a willow log if needed and finish his dialogue.", new WorldPoint(3313, 2770, 0));
			case "IC_RITUAL": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Enter the ritual chamber", "Sophanem pyramid",
				"Return to the pyramid with your cat and the holy symbol.", new WorldPoint(3295, 2779, 0));
			case "IC_SYMBOL": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Complete the symbol flashback", "Sophanem pyramid",
				"Follow the guide’s east-room steps and return to the ceremony.", new WorldPoint(3306, 9199, 0));
			case "IC_POSSESSED": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Defeat the possessed priest", "Sophanem pyramid",
				"Follow the guide to defeat the priest and speak to the High Priest after the ceremony.", new WorldPoint(3306, 9196, 0));
			case "IC_EXIT": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Leave the pyramid", "Sophanem pyramid",
				"Leave by the ladder and finish the cutscene.", new WorldPoint(3277, 9172, 0));
			case "IC_FINISH": return new Definition(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER, "Finish with the High Priest", "Sophanem",
				"Speak to the High Priest and leave room for the catspeak amulet.", new WorldPoint(3281, 2772, 0));
			case "IKOV_START": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Accept Lucien’s request", "Flying Horse Inn, Ardougne",
				"Speak to Lucien and take his pendant.", new WorldPoint(2573, 3321, 0));
			case "IKOV_BOOTS": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Collect Boots of Lightness", "Temple of Ikov entrance",
				"Bring a lit light source and a knife. Go down the west stairs and cut the web to reach the boots.", new WorldPoint(2677, 3405, 0));
			case "IKOV_LIGHTEN": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Prepare to cross the temple bridge", "Temple of Ikov entrance",
				"Equip weight-reducing gear and bank heavy items until the client shows −1 kg or less.", new WorldPoint(2677, 3405, 0));
			case "IKOV_BRIDGE": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Cross the bridge and collect the lever", "Temple of Ikov",
				"Wear Lucien’s pendant and cross only when the weight requirement is satisfied.", new WorldPoint(2637, 9819, 0));
			case "IKOV_LEVER": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Install and pull the lever", "Temple of Ikov entrance room",
				"Fit the loose lever in the bracket and pull it to open the south gate.", new WorldPoint(2671, 9804, 0));
			case "IKOV_ARROWS": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Collect ice arrows", "Temple of Ikov ice cavern",
				"Search the chests. One equipped ice arrow suffices with a thrown weapon. Take spares if using a bow.", new WorldPoint(2662, 9803, 0));
			case "IKOV_DISARM": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Search the trap lever", "Temple of Ikov north room",
				"Search the north lever to disarm the trap using Thieving 42.", new WorldPoint(2665, 9855, 0));
			case "IKOV_PULL_TRAP": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Pull the disarmed lever", "Temple of Ikov north room",
				"Pull the lever after confirming the trap is disarmed.", new WorldPoint(2665, 9855, 0));
			case "IKOV_LESARKUS": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Defeat the Fire Warrior", "Temple of Ikov",
				"Equip ice arrows and a usable bow or thrown weapon before entering Lesarkus’s room.", new WorldPoint(2646, 9866, 0));
			case "IKOV_WINELDA": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Give Winelda the limpwurt roots", "Temple of Ikov",
				"Give Winelda 20 unnoted roots together so she takes you across the lava.", new WorldPoint(2655, 9876, 0));
			case "IKOV_KEY": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Collect the shiny key", "Temple of Ikov",
				"Follow the western corridor past the demons and take the shiny key for the return shortcut.", new WorldPoint(2628, 9859, 0));
			case "IKOV_WALL": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Enter the Guardians’ chamber", "Temple of Ikov",
				"Push the secret wall to reach the Guardians of Armadyl.", new WorldPoint(2643, 9892, 0));
			case "IKOV_CHOICE": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Choose between the Guardians and Lucien", "Temple of Ikov",
				"For the Guardians, remove Lucien’s pendant and speak to a Guardian. For Lucien, recover the staff.", new WorldPoint(2643, 9897, 0));
			case "IKOV_PENDANT": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Recover the Armadyl pendant", "Temple of Ikov",
				"Ask the Guardians to replace a lost pendant. Use the McGrubor’s Wood shortcut if you have the shiny key.", new WorldPoint(2643, 9897, 0));
			case "IKOV_FINISH": return new Definition(QuestHelperQuest.TEMPLE_OF_IKOV, "Resolve your choice with Lucien", "Lucien’s house, west of the Grand Exchange",
				"Deliver the staff if you helped Lucien, or equip the Armadyl pendant and defeat him if you sided with the Guardians.", new WorldPoint(3122, 3484, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsJ(String name)
	{
		switch (name)
		{
			case "JUNGLE_START": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Meet Trufitus", "Tai Bwo Wannai",
				"Speak to Trufitus.", new WorldPoint(2809, 3085, 0));
			case "JUNGLE_SNAKE": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Find snake weed", "Marsh south of Tai Bwo Wannai",
				"Search the marked spot for snake weed.", new WorldPoint(2763, 3044, 0));
			case "JUNGLE_SNAKE_RETURN": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Deliver snake weed", "Tai Bwo Wannai",
				"Clean the snake weed and give it to Trufitus.", new WorldPoint(2809, 3085, 0));
			case "JUNGLE_PALM": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Find ardrigal", "Karamja coast",
				"Search the marked spot for ardrigal.", new WorldPoint(2871, 3116, 0));
			case "JUNGLE_PALM_RETURN": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Deliver ardrigal", "Tai Bwo Wannai",
				"Clean the ardrigal and give it to Trufitus.", new WorldPoint(2809, 3085, 0));
			case "JUNGLE_SOIL": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Find sito foil", "Tribesmen's camp",
				"Search the marked spot for sito foil.", new WorldPoint(2791, 3047, 0));
			case "JUNGLE_SOIL_RETURN": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Deliver sito foil", "Tai Bwo Wannai",
				"Clean the sito foil and give it to Trufitus.", new WorldPoint(2809, 3085, 0));
			case "JUNGLE_MOSS": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Find volencia moss", "Tai Bwo Wannai mine",
				"Search the marked spot for volencia moss.", new WorldPoint(2851, 3036, 0));
			case "JUNGLE_MOSS_RETURN": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Deliver volencia moss", "Tai Bwo Wannai",
				"Clean the volencia moss and give it to Trufitus.", new WorldPoint(2809, 3085, 0));
			case "JUNGLE_PURSE": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Find rogue's purse", "Pothole Dungeon",
				"Search the fungus inside the cave for quest-eligible rogue's purse.", new WorldPoint(2825, 3119, 0));
			case "JUNGLE_PURSE_RETURN": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Deliver rogue's purse", "Tai Bwo Wannai",
				"Clean the rogue's purse and give it to Trufitus.", new WorldPoint(2809, 3085, 0));
			case "JUNGLE_FINISH": return new Definition(QuestHelperQuest.JUNGLE_POTION, "Finish the ritual", "Tai Bwo Wannai",
				"Finish speaking with Trufitus.", new WorldPoint(2809, 3085, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsK(String name)
	{
		if (name.startsWith("KNIGHT_")) return earlyQuestDefinitions(name);
		switch (name)
		{
			case "KOUREND_START": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Meet Veos", "Port Piscarilius docks",
				"Bring a feather and ask Veos about his client.", PISCARILIUS_DOCK);
			case "KOUREND_QUILL": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Prepare the scroll and quill", "Port Piscarilius",
				"Use a feather on the enchanted scroll. Return to Veos to replace missing quest items.", PISCARILIUS_DOCK);
			case "KOUREND_PISCARILIUS": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Interview Leenz", "Port Piscarilius general store",
				"Bring the scroll and quill to Leenz.", Store.PISCARILIUS.point);
			case "KOUREND_ARCEUUS": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Interview Regath", "Arceuus general store",
				"Bring the scroll and quill to Regath.", Store.ARCEUUS.point);
			case "KOUREND_LOVAKENGJ": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Interview Munty", "Lovakengj general store",
				"Bring the scroll and quill to Munty.", Store.LOVAKENGJ.point);
			case "KOUREND_SHAYZIEN": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Interview Jennifer", "Shayzien general store",
				"Bring the scroll and quill to Jennifer.", Store.SHAYZIEN.point);
			case "KOUREND_HOSIDIUS": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Interview Horace", "Hosidius general store",
				"Bring the scroll and quill to Horace.", Store.HOSIDIUS.point);
			case "KOUREND_GET_ORB": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Report the interviews", "Port Piscarilius docks",
				"Return the scroll and quill to Veos and accept the mysterious orb.", PISCARILIUS_DOCK);
			case "KOUREND_ALTAR": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Activate the orb", "Dark Altar",
				"Take the mysterious orb to the Dark Altar and activate it.", DARK_ALTAR);
			case "KOUREND_FINISH": return new Definition(QuestHelperQuest.CLIENT_OF_KOUREND, "Kourend · Report to Veos", "Port Piscarilius docks",
				"Return to Veos and leave space for the memoirs and two lamps.", PISCARILIUS_DOCK);
			case "KR_START": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Speak to Gossip about the Sinclairs", "Sinclair Mansion",
				"Speak to Gossip about the Sinclairs’ disappearance.", new WorldPoint(2741, 3557, 0));
			case "KR_GUARD": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Offer to help the guard", "Sinclair Mansion courtyard",
				"Speak to the guard before searching the mansion for clues.", new WorldPoint(2741, 3561, 0));
			case "KR_CLUES": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Collect and deliver the mansion clues", "Sinclair Mansion",
				"Enter through the east window and bring the three clues to the guard.", new WorldPoint(2748, 3577, 0));
			case "KR_GOSSIP": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Ask Gossip about the accusations", "Sinclair Mansion",
				"Finish all of Gossip’s dialogue options.", new WorldPoint(2741, 3557, 0));
			case "KR_TRIAL": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Defend Anna at the trial", "Seers’ Village courthouse",
				"Speak to Anna. Follow the guide for the witnesses and report the verdict to her.", new WorldPoint(2737, 3466, 0));
			case "KR_STATUE": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Enter the keep through the statue", "Camelot",
				"Search the statue east of Camelot and speak to Merlin in the cell.", new WorldPoint(2780, 3508, 0));
			case "KR_ESCAPE": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Free Merlin and pick the lock", "Keep prison",
				"Help Merlin escape, then obtain a lockpick or use Telekinetic Grab for a hair clip.", new WorldPoint(1904, 4283, 0));
			case "KR_GRAIL": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Retrieve the Holy Grail", "Keep tower",
				"Reach the top floor and select the round purple box.", new WorldPoint(1696, 4259, 2));
			case "KR_SCROLL": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Speak to Wizard Cromperty", "East Ardougne",
				"Finish his dialogue about the Animate Rock scroll.", new WorldPoint(2684, 3323, 0));
			case "KR_ARTHUR": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Free King Arthur", "Black Knights’ Fortress",
				"Wear the bronze med helm and iron chainbody at the outer door. Change into black armour at the secret wall. Bring the Grail, granite and Animate Rock scroll to Arthur.", new WorldPoint(3016, 3514, 0));
			case "KR_UNIFORM": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Give King Arthur the guard uniform", "Fortress basement",
				"Give Arthur the bronze med helm and iron chainbody. If returning from outside, use both disguises to enter again.", new WorldPoint(1867, 4235, 0));
			case "KR_FINISH": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Meet King Arthur in Camelot", "Camelot",
				"Speak to King Arthur and leave room for the reward lamp.", new WorldPoint(2763, 3512, 0));
			case "KR_LAMP": return new Definition(QuestHelperQuest.KINGS_RANSOM, "Spend King Arthur’s reward lamp", "Inventory",
				"Choose a skill at base level 50 or higher for 5,000 XP.", null);
			default: throw unknown(name);
		}
	}

	private static Definition definitionsL(String name)
	{
		switch (name)
		{
			case "LC_START": return new Definition(QuestHelperQuest.LOST_CITY, "Ask the adventurers about Zanaris", "Lumbridge Swamp",
				"Speak to the warrior about the lost city.", new WorldPoint(3151, 3207, 0));
			case "LC_SHAMUS": return new Definition(QuestHelperQuest.LOST_CITY, "Find Shamus", "Lumbridge Swamp",
				"Try to chop the marked tree, then talk to the leprechaun.", new WorldPoint(3139, 3213, 0));
			case "LC_ENTRANA": return new Definition(QuestHelperQuest.LOST_CITY, "Sail to Entrana and defeat the Tree Spirit", "Port Sarim",
				"Bank weapons and armour. Bring legal spell supplies, food and an escape teleport. Get an axe from the zombies inside the dungeon.", new WorldPoint(3047, 3236, 0));
			case "LC_BRANCH": return new Definition(QuestHelperQuest.LOST_CITY, "Cut a dramen branch", "Entrana dungeon",
				"Cut a branch from the dramen tree. Consider spare branches for replacement staves.", new WorldPoint(2861, 9735, 0));
			case "LC_STAFF": return new Definition(QuestHelperQuest.LOST_CITY, "Make a dramen staff", "Inventory",
				"Use a knife on a dramen branch. Teleport out of the dungeon before heading to the swamp shed.", null);
			case "LC_FINISH": return new Definition(QuestHelperQuest.LOST_CITY, "Enter Zanaris with the dramen staff", "Lumbridge Swamp shed",
				"Equip the dramen staff and enter the shed.", new WorldPoint(3202, 3169, 0));
			case "LG_START": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Start Radimus Erkle’s assignment", "Legends’ Guild",
				"Speak to the Legends’ Guards and get the assignment notes from Radimus.", new WorldPoint(2729, 3348, 0));
			case "LG_WEST": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Map the western jungle", "Western Kharazi",
				"Enter Kharazi with an axe and machete and complete the western section of the Radimus notes.", new WorldPoint(2791, 2917, 0));
			case "LG_MIDDLE": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Map the central jungle", "Central Kharazi",
				"Complete the middle section of the notes with charcoal and papyrus.", new WorldPoint(2852, 2915, 0));
			case "LG_EAST": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Map the eastern jungle", "Eastern Kharazi",
				"Complete the eastern section of the notes.", new WorldPoint(2910, 2916, 0));
			case "LG_ROARER": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Show the map to a Jungle Forester", "Kharazi boundary",
				"Show the completed notes to a forester and collect the bullroarer.", new WorldPoint(2867, 2942, 0));
			case "LG_GUJUO": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Contact Gujuo", "Kharazi Jungle",
				"Spin the bullroarer in the jungle and speak to Gujuo about the cave.", new WorldPoint(2852, 2917, 0));
			case "LG_CAVE": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Investigate the fire wall", "Mossy rocks",
				"Enter the cave and investigate the fire wall to speak to Ungadulu.", new WorldPoint(2782, 2937, 0));
			case "LG_SKETCH": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Ask Gujuo about pure water", "Western Kharazi",
				"Return to the surface, call Gujuo and obtain the gold-bowl sketch.", new WorldPoint(2782, 2937, 0));
			case "LG_BOOKCASE": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Squeeze through the bookcase", "Shaman’s cave",
				"Search the bookcase and squeeze through the crevice to the old gates.", new WorldPoint(2796, 9339, 0));
			case "LG_LOCK": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Pick the first ancient gate", "Shaman’s cave",
				"Search the gate and use a lockpick to get through.", new WorldPoint(2810, 9332, 0));
			case "LG_BOULDERS": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Clear the boulders and force the heavy gate", "Shaman’s cave",
				"Mine the three boulders, then push through the heavy gate.", new WorldPoint(2810, 9324, 0));
			case "LG_RUNES": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Open the marked wall with the remaining runes", "Marked wall",
				"Search the wall and use a soul, mind, earth and two law runes in order.", new WorldPoint(2779, 9305, 0));
			case "LG_GEMS": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Place the gems and recover the binding book", "Carved rocks",
				"Follow the guide to place the seven gems, then pick up the book.", new WorldPoint(2774, 9287, 0));
			case "LG_BOWL": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Smith a gold bowl", "Tai Bwo Wannai anvil",
				"Bring Gujuo’s sketch and a hammer. Use two gold bars per attempt.", new WorldPoint(2791, 3101, 0));
			case "LG_BLESS": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Ask Gujuo to bless the bowl", "Kharazi Jungle",
				"Call Gujuo with the gold bowl and at least 42 current Prayer points.", new WorldPoint(2852, 2917, 0));
			case "LG_WATER": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Fill the blessed bowl with pure water", "Kharazi pool",
				"Cut a hollow reed from the tall reeds and use it to fill the bowl.", new WorldPoint(2838, 2916, 0));
			case "LG_FREE": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Free Ungadulu", "Shaman’s cave",
				"Use pure water at the fire wall, then use the binding book on Ungadulu and defeat Nezikchened.", new WorldPoint(2792, 9328, 0));
			case "LG_SEEDS": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Collect and germinate the Yommi seeds", "Shaman’s cave",
				"Ask Ungadulu for seeds and use the bowl’s pure water to germinate them.", new WorldPoint(2792, 9328, 0));
			case "LG_DRY_POOL": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Check the drying pool", "Kharazi pool",
				"Use a hollow reed at the pool and investigate why it will no longer fill the bowl.", new WorldPoint(2838, 2916, 0));
			case "LG_POOL_LEAD": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Ask Gujuo about the source", "Kharazi Jungle",
				"Call Gujuo and learn what is needed to reach the source of the water.", new WorldPoint(2852, 2917, 0));
			case "LG_ARDRIGAL": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Gather ardrigal", "Karamja coast",
				"Search the palm trees on the east coast for ardrigal.", new WorldPoint(2871, 3116, 0));
			case "LG_SNAKEWEED": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Gather snake weed", "Marsh south of Tai Bwo Wannai",
				"Search the marked vines in the marsh for snake weed.", new WorldPoint(2763, 3044, 0));
			case "LG_BREW": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Mix a bravery potion", "Inventory",
				"Mix ardrigal and snake weed into a vial of water.", null);
			case "LG_ORB": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Open the ancient gate with an orb spell", "Shaman’s cave",
				"Bring an unpowered orb and cast a Charge Orb spell from the standard spellbook on the gate.", new WorldPoint(2763, 9314, 0));
			case "LG_WINCH": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Descend into Viyeldi’s cave", "Cave winch",
				"Attach a rope if needed, drink the bravery potion and descend.", new WorldPoint(2761, 9331, 0));
			case "LG_CRYSTALS": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Collect the three crystals and use the furnace", "Viyeldi’s cave",
				"Follow the guide to defeat the three warriors and combine their crystals at the furnace.", new WorldPoint(2427, 4727, 0));
			case "LG_HEART": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Unlock the heart crystal recess", "Viyeldi’s cave",
				"Charge the heart on the carved rock and place it in the recess.", new WorldPoint(2422, 4691, 0));
			case "LG_ECHNED": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Investigate the blocked water source", "Viyeldi’s cave",
				"Push the boulder and speak to Echned Zekin. Take the dagger to advance his dialogue.", new WorldPoint(2385, 4681, 0));
			case "LG_SOURCE_FIGHT": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Defeat Nezikchened at the source", "Viyeldi’s cave",
				"Follow the guide for your dagger or Holy Force choice and defeat Nezikchened.", new WorldPoint(2385, 4681, 0));
			case "LG_SOURCE": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Restore the water and refill the bowl", "Viyeldi’s cave",
				"Move the boulder and refill the blessed bowl from the restored source.", new WorldPoint(2393, 4679, 0));
			case "LG_TREE": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Grow and shape a Yommi totem", "Kharazi clearing",
				"Plant and water the germinated seeds, then fell and shape the tree with a suitable axe.", new WorldPoint(2779, 2917, 0));
			case "LG_TOTEM": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Defeat the final enemies", "Kharazi totem",
				"Use the totem at a corrupted pole and defeat Nezikchened and any warriors that appear.", new WorldPoint(2852, 2917, 0));
			case "LG_REPLACE": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Replace the corrupted totem", "Kharazi totem",
				"Use the new totem on a corrupted pole after the fight.", new WorldPoint(2852, 2917, 0));
			case "LG_TOKEN": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Collect Gujuo’s token", "Kharazi Jungle",
				"Call Gujuo and receive the gilded totem.", new WorldPoint(2852, 2917, 0));
			case "LG_REPORT": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Return the completed map and gilded totem", "Legends’ Guild",
				"Take the completed notes and gilded totem to Radimus.", new WorldPoint(2725, 3368, 0));
			case "LG_TRAIN": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Choose the remaining training rewards", "Legends’ Guild",
				"Speak to Radimus and choose a skill for each remaining 30,000 XP award.", new WorldPoint(2729, 3382, 0));
			case "LG_FINISH": return new Definition(QuestHelperQuest.LEGENDS_QUEST, "Finish with Radimus", "Legends’ Guild",
				"Speak to Radimus once more after choosing all four rewards to claim the quest points.", new WorldPoint(2729, 3382, 0));
			case "LD_START": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Ask Lokar about Moonclan Island", "Rellekka docks",
				"Speak to Lokar Searunner on the westernmost dock.", new WorldPoint(2620, 3693, 0));
			case "LD_SEAL": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Get a seal of passage", "Rellekka longhall",
				"Ask Brundt the Chieftain for a seal of passage.", new WorldPoint(2658, 3667, 0));
			case "LD_BOARD": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Cross to Pirates’ Cove", "Rellekka docks",
				"Travel with Lokar. Climb the pier stairs and board the Lady Zay.", new WorldPoint(2620, 3693, 0));
			case "LD_CAPTAIN": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Speak to Captain Bentley", "Lady Zay",
				"Find Captain Bentley on the main deck.", new WorldPoint(2222, 3796, 2));
			case "LD_JACK": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Speak to Birds-Eye Jack", "Lady Zay",
				"Ask the navigator below deck about the voyage.", new WorldPoint(2222, 3788, 1));
			case "LD_BENTLEY": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Report to Bentley", "Lady Zay",
				"Return to the main deck and speak to Captain Bentley.", new WorldPoint(2222, 3796, 2));
			case "LD_JACK_BACK": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Ask Jack about the jinx", "Lady Zay",
				"Return downstairs to the navigator.", new WorldPoint(2222, 3788, 1));
			case "LD_SHULTZ": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Ask Shultz about the jinx", "Lady Zay",
				"Speak to Eagle-eye Shultz at the north end of the main deck.", new WorldPoint(2224, 3813, 2));
			case "LD_BURNS": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Speak to Beefy Burns", "Lady Zay",
				"Find the cook on the lowest deck.", new WorldPoint(2221, 3788, 0));
			case "LD_LEE": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Speak to Lecherous Lee", "Lady Zay",
				"Find Lee on the top deck.", new WorldPoint(2224, 3788, 3));
			case "LD_DAVEY": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Speak to Davey-boy", "Lady Zay",
				"Ask the first mate on the main deck.", new WorldPoint(2223, 3791, 2));
			case "LD_CABIN": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Collect the cabin boy’s lens", "Lady Zay",
				"Speak to the cabin boy on the top deck for the emerald lens and any lantern frame he offers.", new WorldPoint(2225, 3789, 3));
			case "LD_TAR": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Collect swamp tar for the lamp oil", "Lady Zay",
				"Collect one swamp tar from the barrel in Jack’s room or next to the gangway.", new WorldPoint(2222, 3788, 1));
			case "LD_OIL": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Fill the emerald lantern with lamp oil", "Rimmington Chemist",
				"Combine the quest lens with the frame. At the Chemist’s house, use swamp tar on the lamp oil still, then fill the lantern from it.", new WorldPoint(2934, 3210, 0));
			case "LD_LANTERN": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Prepare and light the emerald lantern", "Inventory",
				"Fit the emerald lens to an unlit, fuelled bullseye lantern and light it with a tinderbox. Refuel at the still if needed.", null);
			case "LD_CANNON": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Clear the cannon symbol", "Lady Zay, top deck",
				"Use the lit emerald lantern on the east cannon and wipe the revealed symbol.", new WorldPoint(2227, 3786, 3));
			case "LD_CHART": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Clear the wallchart symbol", "Lady Zay, main deck",
				"Use the lantern on the wallchart in the first mate’s cabin and wipe the symbol.", new WorldPoint(2222, 3790, 2));
			case "LD_CHEST": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Clear the chest symbol", "Lady Zay, lowest deck",
				"Reveal and wipe the symbol on the northern chest.", new WorldPoint(2223, 3811, 0));
			case "LD_PILLAR": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Clear the support symbol", "Lady Zay, lowest deck",
				"Reveal and wipe the symbol on the support column near the cook.", new WorldPoint(2224, 3793, 0));
			case "LD_CRATE": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Clear the crate symbol", "Lady Zay, lowest deck",
				"Reveal and wipe the symbol on the crate near the cook.", new WorldPoint(2226, 3790, 0));
			case "LD_SAIL": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Sail to Lunar Isle", "Lady Zay",
				"Speak to Captain Bentley after wiping all five symbols.", new WorldPoint(2222, 3796, 2));
			case "LD_TOWN": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Enter the Moon Clan town", "Lunar Isle",
				"Climb down to the island and enter the town with the seal of passage.", new WorldPoint(2100, 3914, 0));
			case "LD_ONEIRO": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Speak to the Oneiromancer", "Lunar Isle",
				"Speak to the Oneiromancer south-east of town.", new WorldPoint(2151, 3867, 0));
			case "LD_YAGA": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Get the special vial from Baba Yaga", "Lunar Isle town",
				"Enter the walking house and ask Baba Yaga for the special vial.", new WorldPoint(2085, 3931, 0));
			case "LD_TOOTH": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Obtain a Suqah tooth", "Lunar Isle",
				"Fight Suqahs for a tooth. Keep spare hides for the clothes later.", new WorldPoint(2130, 3871, 0));
			case "LD_POTION": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Make the waking sleep potion", "Lunar Isle town",
				"Fill the special vial with water. Add guam, marrentill and a ground Suqah tooth.", new WorldPoint(2091, 3922, 0));
			case "LD_POTION_REPORT": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Show the Oneiromancer the potion", "Lunar Isle",
				"Return with the completed waking sleep potion.", new WorldPoint(2151, 3867, 0));
			case "LD_AIR": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Charge the staff at the Air Altar", "Air Altar",
				"Enter the Air Altar and use the dramen staff on it.", new WorldPoint(2985, 3292, 0));
			case "LD_FIRE": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Charge the staff at the Fire Altar", "Fire Altar",
				"Use the air-charged staff on the Fire Altar.", new WorldPoint(3313, 3255, 0));
			case "LD_WATER": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Charge the staff at the Water Altar", "Water Altar",
				"Use the fire-charged staff on the Water Altar.", new WorldPoint(3185, 3165, 0));
			case "LD_EARTH": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Complete the staff at the Earth Altar", "Earth Altar",
				"Use the water-charged staff on the Earth Altar.", new WorldPoint(3306, 3474, 0));
			case "LD_STAFF_REPORT": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Show the Oneiromancer the lunar staff", "Lunar Isle",
				"Return to the Oneiromancer with the completed staff.", new WorldPoint(2151, 3867, 0));
			case "LD_ORE": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Mine lunar ore", "Lunar Isle mine",
				"Enter the north-east mine and mine a stalagmite for one lunar ore.", new WorldPoint(2142, 3944, 0));
			case "LD_BAR": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Smelt the lunar ore", "Rellekka furnace",
				"Smelt the lunar ore at the furnace or use Superheat Item if you can cast it.", new WorldPoint(2617, 3667, 0));
			case "LD_HELM": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Smith the lunar helm", "Rellekka anvil",
				"Use a hammer and lunar bar at an anvil to make the lunar helm.", new WorldPoint(2620, 3663, 0));
			case "LD_CAPE": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Get the lunar cape from Pauline", "Lunar Isle town",
				"Speak to Pauline Polaris and answer her name riddle.", new WorldPoint(2070, 3917, 0));
			case "LD_METEORA": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Ask Meteora about the lunar amulet", "Lunar Isle town",
				"Speak to Meteora before looking for her missing tiara.", new WorldPoint(2083, 3890, 0));
			case "LD_TIARA": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Recover Meteora’s tiara", "Lunar Isle",
				"Fight Suqahs for the missing tiara and keep any hides still needed.", new WorldPoint(2130, 3871, 0));
			case "LD_AMULET": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Return the tiara to Meteora", "Lunar Isle town",
				"Exchange the special tiara for the lunar amulet.", new WorldPoint(2083, 3890, 0));
			case "LD_SELENE": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Ask Selene about the lunar ring", "Lunar Isle town",
				"Speak to Selene to learn where the ring is hidden.", new WorldPoint(2079, 3912, 0));
			case "LD_RING": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Dig up the lunar ring", "South-west of Lunar Isle",
				"Use a spade at the blue flowers and continue the dialogue to collect the ring.", new WorldPoint(2078, 3863, 0));
			case "LD_HIDES": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Gather the remaining Suqah hides", "Lunar Isle",
				"Bring combat supplies and collect one hide for each outstanding garment.", new WorldPoint(2130, 3871, 0));
			case "LD_CLOTHES": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Tan and craft the remaining ceremonial clothes", "Lunar Isle town",
				"Have Rimae tan the missing hides, then craft the remaining lunar clothes.", new WorldPoint(2104, 3909, 0));
			case "LD_OUTFIT": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Show the Oneiromancer the complete outfit", "Lunar Isle",
				"Bring your lunar gear and make room for the returned outfit and dream supplies.", new WorldPoint(2151, 3867, 0));
			case "LD_DREAM": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Enter the Dream World", "Lunar Isle town",
				"Equip the lunar outfit. Soak the kindling, light the brazier and add the soaked kindling.", new WorldPoint(2073, 3912, 0));
			case "LD_CHALLENGES": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Complete the six dream challenges", "Dream World",
				"Speak to the Ethereal Being and complete the remaining challenges.", new WorldPoint(1762, 5088, 2));
			case "LD_ME": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Defeat Me", "Dream World",
				"Speak to the Ethereal Being and defeat your reflection. Bring food and runes you can cast while using the lunar staff.", new WorldPoint(1823, 5087, 2));
			case "LD_FINISH": return new Definition(QuestHelperQuest.LUNAR_DIPLOMACY, "Report back to the Oneiromancer", "Lunar Isle",
				"Read My life to leave the dream and speak to the Oneiromancer.", new WorldPoint(2151, 3867, 0));
			case "LOTG_START": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Speak to Grubfoot", "Dorgeshuun Mines",
				"Find Grubfoot in the mine and agree to take him to Zanik.", new WorldPoint(3318, 9611, 0));
			case "LOTG_ZANIK": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Speak to Zanik in Oldak’s workshop", "Dorgesh-Kaan",
				"Follow the conversation and cutscene, then agree to meet Zanik at the cave.", new WorldPoint(2704, 5365, 0));
			case "LOTG_GUARDS": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Take Zanik to the temple guard", "Goblin Cave",
				"Meet Zanik inside the cave and take her to the guard in the northwest.", new WorldPoint(2624, 3393, 0));
			case "LOTG_RECIPE": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Ask the Makeover Mage for the goblin potion recipe", "South-west of Falador",
				"Ask the Makeover Mage how to turn into a goblin.", new WorldPoint(2917, 3322, 0));
			case "LOTG_POTION": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Make a goblin potion", "Makeover Mage’s house",
				"Pick pharmakos berries from the bush and use them on an unfinished toadflax potion. One mix makes three doses.", new WorldPoint(2917, 3322, 0));
			case "LOTG_TEMPLE": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Enter the Goblin Temple in disguise", "Goblin Cave",
				"Take off your gear and drink the goblin potion by the guards. Dismiss or bank any pet first.", new WorldPoint(2624, 3393, 0));
			case "LOTG_BLACK_MAIL": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Prepare black goblin mail", "Goblin Temple",
				"Make black dye from a cave mushroom with a vial and pestle and mortar, then dye mail from the temple crate.", new WorldPoint(2624, 3393, 0));
			case "LOTG_ZANIK_CELL": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Free Zanik with the sphere from the crate", "Goblin Temple",
				"Wear black goblin mail to enter the north-eastern enclave. Search the crate and give Zanik a Dorgesh-Kaan sphere.", new WorldPoint(2624, 3393, 0));
			case "LOTG_BIGHEAD": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Answer High Priest Bighead’s questions", "Goblin Temple",
				"Answer True, False, False, then ask to speak to the former high priests.", new WorldPoint(2624, 3393, 0));
			case "LOTG_BLACK_KEY": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Pickpocket the Huzamogaarb key", "Goblin Temple",
				"Wear black mail and pickpocket the priest in the north-eastern enclave.", new WorldPoint(2624, 3393, 0));
			case "LOTG_AGGIE": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Ask Aggie about white goblin mail", "Draynor Village",
				"Ask about black and white dyes to learn how to catch the whitefish.", new WorldPoint(3086, 3258, 0));
			case "LOTG_WHITEFISH": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Catch a Hemenster whitefish", "Hemenster",
				"Tell Morris you need to catch a whitefish. Fish with a rod and a raw slimy eel.", new WorldPoint(2637, 3444, 0));
			case "LOTG_BLEACH": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Have Aggie bleach the black mail", "Draynor Village",
				"Bring the whitefish, black goblin mail and five coins to Aggie.", new WorldPoint(3086, 3258, 0));
			case "LOTG_PURPLE": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Pickpocket the Horogothgar key", "Goblin Temple",
				"Wear purple goblin mail to enter the south-western enclave and pickpocket the priest.", new WorldPoint(2624, 3393, 0));
			case "LOTG_ORANGE": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Pickpocket the Narogoshuun key", "Goblin Temple",
				"Wear orange goblin mail to enter the south-eastern enclave and pickpocket the priest.", new WorldPoint(2624, 3393, 0));
			case "LOTG_BLUE": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Pickpocket the Ekeleshuun key", "Goblin Temple",
				"Wear blue goblin mail to enter the eastern enclave and pickpocket the priest.", new WorldPoint(2624, 3393, 0));
			case "LOTG_YELLOW": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Pickpocket the Yurkolgokh key", "Goblin Temple",
				"Wear yellow goblin mail to enter the north-western enclave and pickpocket the priest.", new WorldPoint(2624, 3393, 0));
			case "LOTG_WHITE": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Pickpocket the Saragorgak key", "Goblin Temple",
				"Wear white goblin mail to enter the western enclave and pickpocket the priest.", new WorldPoint(2624, 3393, 0));
			case "LOTG_CRYPT": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Unlock the crypt", "Goblin Temple",
				"Use the six keys at the large door. Bring combat equipment and food for the crypt.", new WorldPoint(2624, 3393, 0));
			case "LOTG_SNOTHEAD": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Defeat Snothead and speak to him", "Goblin Temple crypt",
				"Call the priest at his grave, defeat him and ask him about the next clue.", new WorldPoint(2624, 3393, 0));
			case "LOTG_SNAILFEET": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Defeat Snailfeet and speak to him", "Goblin Temple crypt",
				"Call the priest at his grave, defeat him and ask him about the next clue.", new WorldPoint(2624, 3393, 0));
			case "LOTG_MOSSCHIN": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Defeat Mosschin and speak to him", "Goblin Temple crypt",
				"Call the priest at his grave, defeat him and ask him about the next clue.", new WorldPoint(2624, 3393, 0));
			case "LOTG_REDEYES": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Defeat Redeyes and speak to him", "Goblin Temple crypt",
				"Call the priest at his grave, defeat him and ask him about the next clue.", new WorldPoint(2624, 3393, 0));
			case "LOTG_STRONGBONES": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Defeat Strongbones and speak to him", "Goblin Temple crypt",
				"Call the priest at his grave, defeat him and ask him about the next clue.", new WorldPoint(2624, 3393, 0));
			case "LOTG_OLDAK": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Report the discovery to Oldak", "Dorgesh-Kaan",
				"Speak to Oldak at his workshop about reaching Yu’biusk.", new WorldPoint(2703, 5366, 0));
			case "LOTG_MACHINE": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Repair Oldak’s fairy ring machine", "Dorgesh-Kaan south dungeon",
				"Use the south dungeon stairs and ladder. Set the three connectors to 9, 4 and 1.", GoblinTempleProgress.SOUTH_STAIRS);
			case "LOTG_FINISH": return new Definition(QuestHelperQuest.LAND_OF_THE_GOBLINS, "Inspect the strange box on Yu’biusk", "Yu’biusk",
				"Travel with Oldak and approach the strange box to finish the quest.", GoblinTempleProgress.SOUTH_STAIRS);
			default: throw unknown(name);
		}
	}

	private static Definition definitionsM(String name)
	{
		if (name.startsWith("MIZGOG_")) return earlyQuestDefinitions(name);
		switch (name)
		{
			case "MEET_COOK": return new Definition(QuestHelperQuest.COOKS_ASSISTANT, "Cook · Start quest", "Lumbridge Castle kitchen",
				"Accept the Cook's request in Lumbridge Castle.", new WorldPoint(3206, 3214, 0));
			case "MEET_DUKE": return new Definition(QuestHelperQuest.RUNE_MYSTERIES, "Duke Horacio · Air talisman", "Lumbridge Castle · first floor",
				"Accept the air talisman from Duke Horacio.", new WorldPoint(3209, 3222, 0));
			case "MEET_VEOS": return new Definition(QuestHelperQuest.X_MARKS_THE_SPOT, "Veos · Treasure scroll", "The Sheared Ram",
				"Accept Veos's treasure scroll in Lumbridge.", new WorldPoint(3228, 3242, 0));
			case "MM_START": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Start Monkey Madness I", "Grand Tree",
				"Talk to King Narnode for the royal seal.", new WorldPoint(2465, 3496, 0));
			case "MM_SHIPYARD": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Investigate the Karamja Shipyard", "Karamja Shipyard",
				"Take the royal seal to the Shipyard and speak to Caranock.", new WorldPoint(2945, 3041, 0));
			case "MM_ORDERS": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Report to King Narnode", "Grand Tree",
				"Return to Narnode for his orders.", new WorldPoint(2465, 3496, 0));
			case "MM_DAERO": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Find Daero", "Grand Tree",
				"Bring the orders to Daero and enter the hangar.", new WorldPoint(2482, 3486, 0));
			case "MM_HANGAR": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Solve the hangar puzzle", "Grand Tree hangar",
				"Use the guide for the reinitialisation puzzle.", new WorldPoint(2482, 3486, 0));
			case "MM_CROSSING": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Travel to Ape Atoll", "Ape Atoll air route",
				"Follow the Waydar and Lumdo hand-offs through Crash Island.", new WorldPoint(2763, 2703, 0));
			case "MM_GARKOR": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Find Garkor", "Ape Atoll",
				"Reach Garkor in Marim using the guide's prison escape route.", new WorldPoint(2807, 2762, 0));
			case "MM_AMULET_PARTS": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Find the dentures and mould", "Marim",
				"Search the building and the room below for the amulet parts.", new WorldPoint(2764, 2764, 0));
			case "MM_BAR": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Enchant the gold bar", "Ape Atoll Dungeon",
				"Bring Zooknock the gold bar, dentures and mould.", new WorldPoint(2763, 2703, 0));
			case "MM_AMULET": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Make the M'speak amulet", "Temple of Marimbo",
				"Use the enchanted bar at the temple and string the amulet.", new WorldPoint(2807, 2785, 0));
			case "MM_TALISMAN": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Obtain a monkey talisman", "Marim banana plantation",
				"Take five bananas to the Monkey Child.", new WorldPoint(2743, 2794, 0));
			case "MM_GREEGREE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Make the Karamjan greegree", "Ape Atoll Dungeon",
				"Bring Zooknock a talisman and ordinary monkey remains.", new WorldPoint(2763, 2703, 0));
			case "MM_ZOO": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Rescue a monkey from the zoo", "Ardougne Zoo",
				"Use the Karamjan disguise and M'speak amulet at the zoo.", new WorldPoint(2608, 3278, 0));
			case "MM_AUDIENCE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Take the monkey to Awowogei", "Marim throne room",
				"Bring the rescued monkey and disguise back to Ape Atoll.", new WorldPoint(2803, 2765, 0));
			case "MM_SIGIL": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Collect the 10th squad sigil", "Marim",
				"Speak to Garkor for the sigil.", new WorldPoint(2807, 2762, 0));
			case "MM_DEMON": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Defeat the Jungle Demon", "Jungle Demon arena",
				"Prepare for the fight before wearing the sigil.", new WorldPoint(2763, 2703, 0));
			case "MM_REWARD": return new Definition(QuestHelperQuest.MONKEY_MADNESS_I, "Finish Monkey Madness I", "Grand Tree",
				"Report to Narnode to receive the quest rewards. Daero offers optional quest XP separately.", new WorldPoint(2465, 3496, 0));
			case "MOON_START": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Talk to Attala", "Cam Torum entrance",
				"Talk to Attala.", new WorldPoint(1435, 3124, 0));
			case "MOON_NAGUA": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Defeat the Sulphur Nagua", "Ralos' Rise",
				"Defeat the Sulphur Nagua.", new WorldPoint(1453, 3129, 0));
			case "MOON_REPORT": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Report to Attala", "Cam Torum entrance",
				"Report to Attala.", new WorldPoint(1435, 3124, 0));
			case "MOON_ENTER": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Enter Cam Torum and Neypotzli", "Cam Torum entrance",
				"Enter Cam Torum and Neypotzli.", new WorldPoint(1436, 3129, 0));
			case "MOON_CAMPS": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Build the three Neypotzli camps", "Neypotzli",
				"Build the three Neypotzli camps.", new WorldPoint(1436, 3129, 0));
			case "MOON_TALISMANS": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Collect and enchant the talismans", "Cam Torum",
				"Collect and enchant the talismans.", new WorldPoint(1436, 3129, 0));
			case "MOON_WARDEN": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Locate Eyatlalli", "Neypotzli",
				"Locate Eyatlalli.", new WorldPoint(1436, 3129, 0));
			case "MOON_RITUAL": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Gather the scales, tail and paste", "Neypotzli",
				"Gather the scales, tail and paste.", new WorldPoint(1436, 3129, 0));
			case "MOON_BOSSES": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Defeat the three Moons", "Neypotzli",
				"Defeat the three Moons.", new WorldPoint(1436, 3129, 0));
			case "MOON_FINISH": return new Definition(QuestHelperQuest.PERILOUS_MOON, "Report to Zuma and Eyatlalli", "Neypotzli",
				"Report to Zuma and Eyatlalli.", new WorldPoint(1436, 3129, 0));
			case "MEAT_START": return new Definition(QuestHelperQuest.MEAT_AND_GREET, "Meet Emelio", "Outer Fortis",
				"Meet Emelio.", new WorldPoint(1753, 3074, 0));
			case "MEAT_SUPPLY": return new Definition(QuestHelperQuest.MEAT_AND_GREET, "Resolve the supply problems", "Fortis Bazaar",
				"Resolve the supply problems.", new WorldPoint(1685, 3101, 0));
			case "MEAT_RECIPE": return new Definition(QuestHelperQuest.MEAT_AND_GREET, "Test and finalise the kebab recipe", "Outer Fortis",
				"Test and finalise the kebab recipe.", new WorldPoint(1753, 3074, 0));
			case "MEAT_LELIA": return new Definition(QuestHelperQuest.MEAT_AND_GREET, "Take the kebab to Lelia", "Fortis Colosseum",
				"Take the kebab to Lelia.", new WorldPoint(1796, 3106, 0));
			case "MEAT_ARENA": return new Definition(QuestHelperQuest.MEAT_AND_GREET, "Defeat the Minotaur", "Fortis Colosseum",
				"Defeat the Minotaur.", new WorldPoint(1796, 3106, 0));
			case "MEAT_REPORT_LELIA": return new Definition(QuestHelperQuest.MEAT_AND_GREET, "Report the victory to Lelia", "Fortis Colosseum",
				"Speak to Lelia after defeating the Minotaur.", new WorldPoint(1796, 3106, 0));
			case "MEAT_FINISH": return new Definition(QuestHelperQuest.MEAT_AND_GREET, "Report the result to Emelio", "Outer Fortis",
				"Report the result to Emelio.", new WorldPoint(1753, 3074, 0));
			case "ME1_START": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Speak to Eluned about Lletya", "Isafdar elf clearing",
				"Find Eluned at the active clearing to start the quest.", new WorldPoint(2207, 3159, 0));
			case "ME1_ARIANWYN": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Learn about the Mourners", "Lletya",
				"Talk to Arianwyn and keep the charged teleport crystal.", new WorldPoint(2354, 3170, 0));
			case "ME1_DISGUISE": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Obtain the Mourner disguise", "Arandar pass",
				"Defeat a mourner and collect the outfit and letter. Leave seven free inventory spaces for the loot.", new WorldPoint(2385, 3326, 0));
			case "ME1_SOAP": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Clean the bloody top", "Taverley",
				"Get soap from Tegid's laundry basket and use it with water to clean the top.", new WorldPoint(2912, 3418, 0));
			case "ME1_REPAIR": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Have Oronwen repair the trousers", "Lletya",
				"Give Oronwen the ripped trousers, two silk and a bear fur. Complete her follow-up dialogue when she is ready.", new WorldPoint(2327, 3176, 0));
			case "ME1_ASSIGN": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Report to Essyllt in disguise", "Mourner headquarters",
				"Wear the complete disguise and take the letter to Essyllt in the basement.", new WorldPoint(2551, 3320, 0));
			case "ME1_GNOME": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Get the device repaired", "Mourner headquarters",
				"Help the captive gnome repair the device, then ask him about ammunition.", new WorldPoint(2551, 3320, 0));
			case "ME1_TOADS": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Collect dyed toads for the device", "Feldip swamp",
				"Use dyed bellows to inflate toads for each sheep colour still outstanding.", new WorldPoint(2599, 2966, 0));
			case "ME1_SHEEP": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Dye the remaining sheep", "North Ardougne fields",
				"Load the appropriate toads into the repaired device and use the guide to aim at the remaining colours.", new WorldPoint(2611, 3344, 0));
			case "ME1_REPORT": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Report the sheep work to Essyllt", "Mourner headquarters",
				"Wear the full disguise and report back in the basement.", new WorldPoint(2551, 3320, 0));
			case "ME1_APPLE": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Ask Elena about the rotten apple", "East Ardougne",
				"Get an apple from outside Mourner headquarters and speak to Elena until she gives you a sieve.", new WorldPoint(2592, 3335, 0));
			case "ME1_MUSH": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Collect apple mush", "West Ardougne orchard",
				"Use a barrel on the rotten apples and work the apple press.", new WorldPoint(2484, 3374, 0));
			case "ME1_DISTIL": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Get naphtha from the Chemist", "Rimmington",
				"Distil a barrel of coal tar if you have no naphtha left from Regicide.", new WorldPoint(2927, 3212, 0));
			case "ME1_TOXIN": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Make the toxic powder", "Rimmington range",
				"Mix apple mush with naphtha, use Elena's sieve and evaporate the mixture on a range.", new WorldPoint(2970, 3210, 0));
			case "ME1_POISON": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Apply powder to two food stores", "West Ardougne",
				"Use the toxic powder on the two food stores still required by the quest.", new WorldPoint(2529, 3307, 0));
			case "ME1_SECRET": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Hear Essyllt's plans", "Mourner headquarters",
				"Return in disguise and speak to Essyllt in the basement.", new WorldPoint(2551, 3320, 0));
			case "ME1_FINISH": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_I, "Report to Arianwyn", "Lletya",
				"Speak to Arianwyn to finish.", new WorldPoint(2354, 3170, 0));
			case "ME2_START": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Speak to Arianwyn about the excavation", "Lletya",
				"Ask Arianwyn about the Temple of Light.", new WorldPoint(2354, 3170, 0));
			case "ME2_KEY": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Get the excavation key", "Mourner headquarters",
				"Wear the disguise and speak to Essyllt for access to the caves.", new WorldPoint(2551, 3320, 0));
			case "ME2_SAMPLE": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Take a sample of the blackened crystal", "Temple of Light approach",
				"Search the guard for the journal and use a chisel to take the crystal sample.", new WorldPoint(1903, 4639, 0));
			case "ME2_RETURN": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Take the crystal sample to Arianwyn", "Lletya",
				"Bring the blackened crystal back to Arianwyn.", new WorldPoint(2354, 3170, 0));
			case "ME2_ELUNED": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Have Eluned make a new crystal", "Lletya",
				"Speak to Eluned beside Arianwyn.", new WorldPoint(2354, 3169, 0));
			case "ME2_LIGHT1": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Open the first light barrier", "Temple of Light dispenser",
				"Use the embedded guide to lay out the mirrors and claim the first chest.", new WorldPoint(1913, 4639, 0));
			case "ME2_LIGHT2": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Open the second light barrier", "Temple of Light",
				"Continue at the guide's next unsolved chest.", new WorldPoint(1913, 4639, 0));
			case "ME2_LIGHT3": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Open the third light barrier", "Temple of Light",
				"Continue at the guide's next unsolved chest. Use a rope if opening the western shortcut.", new WorldPoint(1913, 4639, 0));
			case "ME2_LIGHT4": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Open the fourth light barrier", "Temple of Light",
				"Continue at the guide's next unsolved chest.", new WorldPoint(1913, 4639, 0));
			case "ME2_LIGHT5": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Open the fifth light barrier", "Temple of Light",
				"Complete the next mirror layout and claim the fifth chest.", new WorldPoint(1913, 4639, 0));
			case "ME2_LIGHT6": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Open the route to the Death Altar", "Temple of Light",
				"Follow the final mirror layout and cross the red barrier to reach Thorgel.", new WorldPoint(1913, 4639, 0));
			case "ME2_DEATH": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Gain entry to the Death Altar", "Death Altar entrance",
				"Use a compatible talisman or tiara, or follow Thorgel's list for a death talisman.", new WorldPoint(1863, 4639, 0));
			case "ME2_CHARGE": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Charge the crystal at the Death Altar", "Death Altar",
				"Use the new crystal on the Death Altar.", new WorldPoint(2205, 4836, 0));
			case "ME2_SEAL": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Seal the Temple of Light", "Temple of Light",
				"Turn the mirror to restore the exit route and use the charged crystal on the large crystal.", new WorldPoint(1909, 4639, 0));
			case "ME2_FINISH": return new Definition(QuestHelperQuest.MOURNINGS_END_PART_II, "Report to Arianwyn", "Lletya",
				"Tell Arianwyn the temple is sealed.", new WorldPoint(2354, 3170, 0));
			case "MC_START": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Ask King Arthur about Merlin", "Camelot",
				"Speak to King Arthur, then ask Gawain and Lancelot about the stronghold.", new WorldPoint(2763, 3513, 0));
			case "MC_KEEP": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Reach Keep Le Faye", "Catherby docks",
				"Hide in the crate behind the candle shop, then defeat Sir Mordred and speak to Morgan.", new WorldPoint(2801, 3442, 0));
			case "MC_BONES": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Collect bat bones", "Keep Le Faye",
				"Collect bat bones from a giant bat outside the keep.", new WorldPoint(2757, 3401, 0));
			case "MC_CANDLE": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Obtain a black candle", "Catherby",
				"Collect wax from a hive with insect repellent and a bucket, then take it to the Candle Maker.", new WorldPoint(2797, 3440, 0));
			case "MC_LADY": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Ask the Lady of the Lake about Excalibur", "Taverley lake",
				"Speak to the Lady of the Lake before visiting the Port Sarim jeweller.", new WorldPoint(2924, 3404, 0));
			case "MC_BREAD": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Give bread to the beggar", "Port Sarim",
				"Try the jeweller’s door after speaking to the Lady, then give the beggar bread to receive Excalibur.", new WorldPoint(3016, 3247, 0));
			case "MC_WORDS": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Read the altar inscription", "South-east Varrock",
				"Check the altar for the words used to summon Thrantax.", new WorldPoint(3260, 3381, 0));
			case "MC_RITUAL": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Perform the ritual", "Camelot",
				"Light the black candle in the star, drop the bat bones and say the words from the altar.", new WorldPoint(2780, 3515, 0));
			case "MC_CRYSTAL": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Break Merlin’s crystal", "Castle tower",
				"Follow the guide upstairs and use Excalibur on the crystal.", new WorldPoint(2768, 3494, 2));
			case "MC_FINISH": return new Definition(QuestHelperQuest.MERLINS_CRYSTAL, "Report to King Arthur", "Camelot",
				"Speak to King Arthur after freeing Merlin.", new WorldPoint(2763, 3513, 0));
			case "MURDER_START": return new Definition(QuestHelperQuest.MURDER_MYSTERY, "Ask the guard about the murder", "Sinclair Mansion",
				"Speak to the guard and leave space for evidence.", new WorldPoint(2741, 3561, 0));
			case "MM_PRINTS": return new Definition(QuestHelperQuest.MURDER_MYSTERY, "Collect evidence and compare the fingerprints", "Sinclair Mansion",
				"Use the guide to collect the thread and pot, then compare the dagger print with the suspect’s item.", new WorldPoint(2748, 3577, 0));
			case "MM_POISON": return new Definition(QuestHelperQuest.MURDER_MYSTERY, "Ask the poison salesman about the evidence", "Seers’ Village pub",
				"Follow the guide’s dialogue for the lead from Gossip and the poison sale.", new WorldPoint(2694, 3493, 0));
			case "MM_SUSPECT": return new Definition(QuestHelperQuest.MURDER_MYSTERY, "Check the suspect’s story", "Sinclair Mansion",
				"Talk to the suspect, inspect where they used the poison and report your findings to the guard.", new WorldPoint(2741, 3561, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsN(String name)
	{
		switch (name)
		{
			case "NORTH_START": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Speak to the Carnillean guard", "Outside Carnillean Mansion",
				"Agree to investigate Ceril Carnillean’s death.", new WorldPoint(2570, 3276, 0));
			case "NORTH_UPSTAIRS": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Meet the guard at the crime scene", "Carnillean Mansion upstairs",
				"Climb the main stairs and speak to the guard on the first floor.", new WorldPoint(2571, 3267, 1));
			case "NORTH_BODY": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect Ceril’s body", "Carnillean Mansion upstairs",
				"Inspect the body and note where Ceril was stabbed.", new WorldPoint(2570, 3268, 1));
			case "NORTH_WINDOW": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the broken window", "Carnillean Mansion upstairs",
				"Inspect the window and note which side it broke from.", new WorldPoint(2576, 3269, 1));
			case "NORTH_WALL": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Open the false wall", "Carnillean Mansion upstairs",
				"Knock on the false wall and enter the hiding place.", new WorldPoint(2571, 3271, 1));
			case "NORTH_CHEST": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the chest above the false wall", "Carnillean Mansion hidden room",
				"Take the hidden ladder up and inspect the broken chest.", new WorldPoint(2572, 3271, 2));
			case "NORTH_REPORT": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Report the evidence to the guard", "Carnillean Mansion upstairs",
				"Explain the body, window and hidden room findings, then finish your report.", new WorldPoint(2571, 3267, 1));
			case "NORTH_BAR": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Ask the barman about Evelot", "Fight Arena bar",
				"Bring 100 coins and ask the Khazard Barman about Evelot.", new WorldPoint(2566, 3140, 0));
			case "NORTH_BARRELS": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the barrels outside the bar", "Fight Arena",
				"Start following Evelot’s trail at the barrels.", new WorldPoint(2568, 3152, 0));
			case "NORTH_BOULDER_ONE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the boulder north of the bar", "Trail north of Fight Arena",
				"Inspect the boulder to reveal the next part of the trail.", new WorldPoint(2573, 3180, 0));
			case "NORTH_BUSH_ONE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the bush north of the boulder", "Trail north of Fight Arena",
				"Follow the trail and inspect the bush.", new WorldPoint(2567, 3202, 0));
			case "NORTH_STUMP": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the tree stump", "Trail east of Fight Arena",
				"Examine the stump east of the bush.", new WorldPoint(2584, 3197, 0));
			case "NORTH_BOULDER_TWO": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the second boulder", "Trail east of Fight Arena",
				"Follow the trail south-east from the stump and inspect the boulder.", new WorldPoint(2605, 3188, 0));
			case "NORTH_BUSH_TWO": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the eastern bush", "Trail east of Fight Arena",
				"Inspect the last bush to locate Evelot.", new WorldPoint(2621, 3193, 0));
			case "NORTH_EVELOT": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Defeat Evelot", "East of Fight Arena",
				"Approach Evelot prepared to fight. Reactivate your protection prayer after her special attack.", new WorldPoint(2643, 3202, 0));
			case "NORTH_EVELOT_REPORT": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Question Evelot after the fight", "East of Fight Arena",
				"Finish the conversation with Evelot to learn where to look next.", new WorldPoint(2643, 3202, 0));
			case "NORTH_VALVE_WEST": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Set the valve west of the Clock Tower", "West of Clock Tower",
				"Set the sewer valve to the right.", new WorldPoint(2562, 3247, 0));
			case "NORTH_VALVE_BRIDGE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Set the valve at the Carnillean bridge", "Carnillean bridge",
				"Set the sewer valve to the right.", new WorldPoint(2572, 3263, 0));
			case "NORTH_VALVE_EAST": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Set the valve east of the Clock Tower", "East of Clock Tower",
				"Set the sewer valve to the left.", new WorldPoint(2585, 3245, 0));
			case "NORTH_VALVE_ZOO": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Set the valve near the zoo", "Ardougne Zoo",
				"Set the sewer valve to the right.", new WorldPoint(2597, 3263, 0));
			case "NORTH_VALVE_MONASTERY": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Set the valve near the monastery", "Ardougne Monastery",
				"Set the sewer valve to the right.", new WorldPoint(2611, 3242, 0));
			case "NORTH_RAFT": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Take the raft to the hideout", "Ardougne sewers",
				"Enter the cave east of the Clock Tower and board the raft.", new WorldPoint(2567, 9679, 0));
			case "NORTH_CULTIST": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Speak to Alomone or Clivet", "Hazeel’s hideout",
				"Speak to the cultist available after the branch you chose in Hazeel Cult.", new WorldPoint(2607, 9671, 0));
			case "NORTH_HAZEEL": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Speak to Hazeel in the hideout", "Hazeel’s hideout",
				"Ask Hazeel what happened and agree to return to the mansion.", new WorldPoint(2607, 9672, 0));
			case "NORTH_GUARD": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Update the guard outside the mansion", "Outside Carnillean Mansion",
				"Return via the raft and speak to the guard before questioning the family.", new WorldPoint(2570, 3276, 0));
			case "NORTH_CLAUS": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Question Claus the Chef", "Carnillean Mansion basement",
				"Go down the mansion ladder and speak to Claus about the disturbance.", new WorldPoint(2542, 9696, 0));
			case "NORTH_SHELVES": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Press the hidden button", "Carnillean Mansion basement",
				"Search the south-west shelves and press the button.", new WorldPoint(2540, 9694, 0));
			case "NORTH_LOCK": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Pick the lock on the hidden chest", "Carnillean Mansion hidden passage",
				"Enter the hidden passage and use a lockpick or hair clip. Adjust the pins using the feedback shown in the game.", new WorldPoint(2535, 9621, 0));
			case "NORTH_READ": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Inspect the dusty scroll", "Current location",
				"Inspect the scroll from the hidden chest to reveal its faded symbol.", new WorldPoint(2535, 9621, 0));
			case "NORTH_RAFT_RETURN": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Return to Hazeel by raft", "Ardougne sewers",
				"Take the raft back into Hazeel’s hideout.", new WorldPoint(2567, 9679, 0));
			case "NORTH_SCROLL": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Show Hazeel the dusty scroll", "Hazeel’s hideout",
				"Finish the conversation with Hazeel and Khazard about travelling north.", new WorldPoint(2607, 9672, 0));
			case "NORTH_BIG_FISH": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Speak to Big Fish in Weiss", "Weiss north gate",
				"Find Big Fish by the north gate. Travel with Larry or use icy basalt if you have it.", new WorldPoint(2880, 3946, 0));
			case "NORTH_SNOWFLAKE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Ask Snowflake about the visitors", "Weiss throne room",
				"Ask Snowflake what she has seen near Weiss recently.", new WorldPoint(2872, 3934, 0));
			case "NORTH_QUESTIONS": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Question Big Fish about the ritual", "Weiss north gate",
				"Ask about both Ghorrock and the ritual, then finish the conversation.", new WorldPoint(2880, 3946, 0));
			case "NORTH_DESCEND": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Enter the Weiss salt mine", "Weiss staircase",
				"Prepare for the assassin and descend the stairs in the centre of Weiss.", new WorldPoint(2867, 3940, 0));
			case "NORTH_PRISON": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Enter Ghorrock Dungeon", "Weiss salt mine",
				"Enter the southern cave with combat supplies and poison protection.", new WorldPoint(2846, 10332, 0));
			case "NORTH_ASSASSIN": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Defeat the assassin", "Ghorrock Dungeon",
				"Attack while the assassin is in smoke and dodge the poison vials he throws.", new WorldPoint(2927, 10348, 0));
			case "NORTH_KHAZARD": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Speak to General Khazard", "Ghorrock Dungeon",
				"Speak to General Khazard after defeating the assassin.", new WorldPoint(2927, 10348, 0));
			case "NORTH_VAULT_HAZEEL": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Ask Hazeel about the vault", "Ghorrock Dungeon entrance",
				"Return to Hazeel to start investigating the vault.", new WorldPoint(2903, 10335, 0));
			case "NORTH_HANDLE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Recover the lever handle", "Ghorrock Dungeon south corridor",
				"Search the weapon barrel south of the central room.", new WorldPoint(2923, 10322, 0));
			case "NORTH_CENTRE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Unlock the centre room", "Ghorrock Dungeon centre gate",
				"Work out the centre gate’s code. The guide can show the solution if puzzle solutions are enabled.", new WorldPoint(2924, 10329, 0));
			case "NORTH_ICY_CHEST": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Open the centre room’s north chest", "Ghorrock Dungeon centre room",
				"Solve the lock on the northern chest to obtain the icy chest.", new WorldPoint(2919, 10331, 0));
			case "NORTH_TINDERBOX": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Get a tinderbox from the crate", "Ghorrock Dungeon centre room",
				"Search the crate in the west of the centre room for a tinderbox.", new WorldPoint(2916, 10329, 0));
			case "NORTH_BRAZIERS": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Light the braziers", "Ghorrock Dungeon centre room",
				"Complete the brazier sequence. Follow the guide as it advances through the lit braziers.", new WorldPoint(2918, 10328, 0));
			case "NORTH_WEST_CHEST": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Open the west chest", "Ghorrock Dungeon centre room",
				"Take the first jewel shard from the unlocked west chest.", new WorldPoint(2916, 10327, 0));
			case "NORTH_NORTH_GATE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Unlock the northern room", "Ghorrock Dungeon north gate",
				"Solve the directional lock on the northern gate.", new WorldPoint(2916, 10338, 0));
			case "NORTH_LEVER": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Install the lever handle", "Ghorrock Dungeon north room",
				"Use the lever handle on the mechanism.", new WorldPoint(2917, 10342, 0));
			case "NORTH_PULL": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Pull the repaired lever", "Ghorrock Dungeon north room",
				"Pull the lever to expose the pillar compartment.", new WorldPoint(2917, 10342, 0));
			case "NORTH_PILLAR": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Take the shard from the pillar", "Ghorrock Dungeon assassin room",
				"Inspect the south-west pillar to recover the other jewel shard.", new WorldPoint(2924, 10346, 0));
			case "NORTH_JEWEL": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Combine the two jewel shards", "Current location",
				"Use one jewel shard on the other to make the ancient jewel.", new WorldPoint(2924, 10346, 0));
			case "NORTH_KEY": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Open the icy chest", "Current location",
				"Use the ancient jewel on the icy chest to obtain the icy key.", new WorldPoint(2919, 10331, 0));
			case "NORTH_KEY_REPLACE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Recover the icy key", "Ghorrock Dungeon centre room",
				"Search the north chest again for a replacement icy key.", new WorldPoint(2919, 10331, 0));
			case "NORTH_SOUTH": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Open the southern gate", "Ghorrock Dungeon south gate",
				"Use the icy key on the gate near the weapon barrel.", new WorldPoint(2918, 10321, 0));
			case "NORTH_CREVICE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Prepare for the Strange Creature", "Ghorrock Dungeon crevice",
				"Stock up on combat supplies and enter the crevice when ready.", new WorldPoint(2908, 10317, 0));
			case "NORTH_CREATURE": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Defeat the Strange Creature", "Ghorrock Dungeon boss chamber",
				"Defeat the creature. Take cover behind spikes for the shockwave and use your chosen approach to the prayer shield.", new WorldPoint(2849, 4259, 0));
			case "NORTH_JHALLAN": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Speak to Jhallan", "Ghorrock Dungeon boss chamber",
				"Approach Jhallan after the fight and continue through the cutscene.", new WorldPoint(2849, 4259, 0));
			case "NORTH_TELEPORT": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Accept Hazeel’s teleport", "Ghorrock Dungeon",
				"Speak to Hazeel after the cutscene and accept his teleport to Ardougne.", new WorldPoint(2926, 10350, 0));
			case "NORTH_FINISH": return new Definition(QuestHelperQuest.SECRETS_OF_THE_NORTH, "Report back to the Carnillean guard", "Outside Carnillean Mansion",
				"Speak to the guard to close the investigation and claim the reward.", new WorldPoint(2570, 3276, 0));
			case "NATURE_START": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Take Drezel's request", "Paterdomus east trapdoor",
				"Take Drezel's request.", new WorldPoint(3422, 3485, 0));
			case "NATURE_FILLIMAN": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Meet Filliman at the grotto", "Mort Myre Swamp",
				"Meet Filliman at the grotto.", new WorldPoint(3440, 3337, 0));
			case "NATURE_MIRROR": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Show Filliman the mirror", "Grotto",
				"Show Filliman the mirror.", new WorldPoint(3437, 3337, 0));
			case "NATURE_JOURNAL": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Recover the journal", "Grotto",
				"Recover the journal.", new WorldPoint(3440, 3337, 0));
			case "NATURE_OFFER": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Offer to help Filliman", "Grotto",
				"Offer to help Filliman.", new WorldPoint(3440, 3337, 0));
			case "NATURE_BLESS": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Return to Drezel for a blessing", "Paterdomus east trapdoor",
				"Return to Drezel for a blessing.", new WorldPoint(3422, 3485, 0));
			case "NATURE_RITUAL": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Perform the grotto ritual", "Grotto",
				"Perform the grotto ritual.", new WorldPoint(3440, 3337, 0));
			case "NATURE_SICKLE": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Bless the sickle and collect the pouch", "Grotto",
				"Bless the sickle and collect the pouch.", new WorldPoint(3440, 3337, 0));
			case "NATURE_GHASTS": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Reveal and defeat three ghasts", "Mort Myre Swamp",
				"Reveal and defeat three ghasts.", new WorldPoint(3440, 3337, 0));
			case "NATURE_FINISH": return new Definition(QuestHelperQuest.NATURE_SPIRIT, "Report to the Nature Spirit", "Grotto",
				"Report to the Nature Spirit.", new WorldPoint(3440, 3337, 0));
			case "NIGHT_START": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Speak to the Mysterious Stranger", "Ver Sinhaza",
				"Ask about the Theatre and finish the opening dialogue.", new WorldPoint(3673, 3223, 0));
			case "NIGHT_CRYPT": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Get the crypt key", "Ver Sinhaza crypt",
				"Bring a vampyrebane flail and saw. Defeat the Vyrewatch, take the key and unlock the inner gate.", new WorldPoint(3682, 3231, 0));
			case "NIGHT_COFFIN": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Recover Ranis’s head", "Ver Sinhaza crypt",
				"Use a saw on the coffin to recover the head.", new WorldPoint(3682, 3231, 0));
			case "NIGHT_HEAD": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Deliver Ranis’s head", "Ver Sinhaza",
				"Speak to the Mysterious Stranger and finish the first memories.", new WorldPoint(3673, 3223, 0));
			case "NIGHT_NOTE": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Find and read the sticky note", "Araxyte cave",
				"Enter the cave, search the skeleton near the egg sac and read the note.", new WorldPoint(3658, 3409, 0));
			case "NIGHT_READ_NOTE": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Read the sticky note", "Inventory",
				"Read the note from the skeleton to learn where to find Daer Krand.", null);
			case "NIGHT_ACID": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Get sulphuric acid from Daer Krand", "Sisterhood Sanctuary, Slepe",
				"Enter below the church and speak to Daer Krand upstairs.", new WorldPoint(3728, 3300, 0));
			case "NIGHT_EGGS": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Recover the strange spider eggs", "Araxyte cave",
				"Use sulphuric acid on the egg sac. Bring venom protection and food for the cave.", new WorldPoint(3658, 3409, 0));
			case "NIGHT_EGG_REPORT": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Deliver the spider eggs", "Ver Sinhaza",
				"Give the eggs to the Mysterious Stranger and finish the memories.", new WorldPoint(3673, 3223, 0));
			case "NIGHT_GROTTO": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Speak to the Nature Spirit", "Nature Grotto",
				"Bring a ghostspeak amulet or eligible Morytania legs and speak to the spirit.", new WorldPoint(3440, 3337, 0));
			case "NIGHT_HESPORI": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Defeat the quest Hespori", "East of Nature Grotto",
				"Cross the stepping stone, activate the fight and defeat the flowers as they open.", new WorldPoint(3499, 3355, 0));
			case "NIGHT_BARK": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Chop the Hespori for bark", "Hespori clearing",
				"Use a usable woodcutting axe to take the bark.", new WorldPoint(3507, 3357, 0));
			case "NIGHT_BARK_REPORT": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Deliver the Hespori bark", "Ver Sinhaza",
				"Give the bark to the Mysterious Stranger and finish the final memories.", new WorldPoint(3673, 3223, 0));
			case "NIGHT_RAID": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Enter the Theatre of Blood", "Ver Sinhaza noticeboard",
				"Create an Entry Mode party if learning the encounters. Pack all three attack styles, food, prayer supplies and a poison weapon.", new WorldPoint(3662, 3218, 0));
			case "NIGHT_RECOGNISE_CLEAR": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Tell the Stranger about your Theatre clear", "Ver Sinhaza",
				"Ask the Mysterious Stranger to recognise your existing Theatre of Blood clear.", new WorldPoint(3673, 3223, 0));
			case "NIGHT_MAIDEN": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Defeat the Maiden", "Theatre of Blood",
				"Avoid blood splats and stop the blood spawns.", null);
			case "NIGHT_BLOAT": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Defeat the Pestilent Bloat", "Theatre of Blood",
				"Keep out of sight while Bloat moves. Attack when he stops, then check the supply chest.", null);
			case "NIGHT_NYLOCAS": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Clear the Nylocas", "Theatre of Blood",
				"Protect the pillars and match the combat style of the Nylocas and their boss.", null);
			case "NIGHT_SOTETSEG": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Defeat Sotetseg", "Theatre of Blood",
				"Use the correct protection prayers and follow the marked maze path. Check the supply chest afterwards.", null);
			case "NIGHT_XARPUS": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Defeat Xarpus", "Theatre of Blood",
				"Stand on exhumed tiles and stop attacking while Xarpus faces you in the final phase.", null);
			case "NIGHT_VERZIK": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Defeat Verzik Vitur", "Theatre of Blood",
				"Use Dawnbringer’s special against the shield. Save a poison weapon for the purple Nylocas.", null);
			case "NIGHT_CHEST": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Collect the Theatre reward", "Theatre of Blood treasury",
				"Collect your reward before leaving the Theatre.", null);
			case "NIGHT_RAID_CONTINUE": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Continue the active Theatre run", "Theatre of Blood",
				"Proceed through the current encounter or to the next chamber when your party is ready.", null);
			case "NIGHT_SPECTATE": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Wait for the active Theatre party", "Theatre of Blood",
				"Follow the spectator or retry prompts and check the quest after the run ends.", null);
			case "NIGHT_FINISH": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Report the Theatre result", "Ver Sinhaza",
				"Speak to the Mysterious Stranger to complete the quest and claim the lamps.", new WorldPoint(3673, 3223, 0));
			case "NIGHT_LAMPS": return new Definition(QuestHelperQuest.A_NIGHT_AT_THE_THEATRE, "Use the Theatre reward lamps", "Inventory",
				"Choose an eligible combat skill at base level 50 or higher. Each lamp gives 20,000 XP.", null);
			default: throw unknown(name);
		}
	}

	private static Definition definitionsP(String name)
	{
		if (name.startsWith("PTR_")) return piratesTreasureDefinitions(name);
		switch (name)
		{
			case "PAND_START": return new Definition(QuestHelperQuest.PANDEMONIUM, "Speak to Will or Anne", "Port Sarim",
				"Accept the salvaging job on the dock east of the food store.", new WorldPoint(3025, 3208, 0));
			case "PAND_BOARD": return new Definition(QuestHelperQuest.PANDEMONIUM, "Board Will and Anne’s vessel", "Port Sarim",
				"Speak to Will or Anne when ready to board.", new WorldPoint(3025, 3208, 0));
			case "PAND_BRIEF": return new Definition(QuestHelperQuest.PANDEMONIUM, "Listen to the salvage briefing", "Salvage vessel",
				"Talk to Will or Anne on deck about the job.", new WorldPoint(3056, 3190, 0));
			case "PAND_HELM": return new Definition(QuestHelperQuest.PANDEMONIUM, "Take the helm and raise the sails", "Salvage vessel",
				"Take the helm and raise the sails to start moving.", new WorldPoint(3056, 3190, 0));
			case "PAND_WRECK": return new Definition(QuestHelperQuest.PANDEMONIUM, "Sail to the wreck", "Bay of Sarim",
				"Sail south to the wreck north of the Pandemonium.", PandemoniumProgress.WRECK);
			case "PAND_WRECK_BRIEF": return new Definition(QuestHelperQuest.PANDEMONIUM, "Ask about the wreck", "Ardent Ocean wreck",
				"Talk to Will or Anne about the next part of the job.", PandemoniumProgress.WRECK);
			case "PAND_SALVAGE": return new Definition(QuestHelperQuest.PANDEMONIUM, "Deploy the salvaging hook", "Ardent Ocean wreck",
				"Use the salvaging hook and watch the cutscene.", PandemoniumProgress.WRECK);
			case "PAND_STEVE": return new Definition(QuestHelperQuest.PANDEMONIUM, "Meet Steve Beanie", "The Pandemonium pub",
				"Talk to Steve to learn where you are.", PandemoniumProgress.PUB);
			case "PAND_ANNE": return new Definition(QuestHelperQuest.PANDEMONIUM, "Ask Steve about Will and Anne", "The Pandemonium pub",
				"Tell Steve about Will and Anne and ask about the wreck.", PandemoniumProgress.PUB);
			case "PAND_RIBS": return new Definition(QuestHelperQuest.PANDEMONIUM, "Talk to Ribs", "The Pandemonium pub",
				"Ask Ribs about the map.", new WorldPoint(3051, 2973, 0));
			case "PAND_CUP": return new Definition(QuestHelperQuest.PANDEMONIUM, "Get Steve’s old cup", "The Pandemonium pub",
				"Ask about Will and Anne’s whereabouts and collect the cup for Junior Jim.", PandemoniumProgress.PUB);
			case "PAND_JIM": return new Definition(QuestHelperQuest.PANDEMONIUM, "Speak to Junior Jim about a raft", "The Pandemonium",
				"Speak to Junior Jim on the dock about a ship.", PandemoniumProgress.JIM);
			case "PAND_RAFT": return new Definition(QuestHelperQuest.PANDEMONIUM, "Give Junior Jim the cup", "The Pandemonium",
				"Hand the old cup to Jim to receive your raft.", PandemoniumProgress.JIM);
			case "PAND_BUILD": return new Definition(QuestHelperQuest.PANDEMONIUM, "Build the raft’s cargo hold", "The Pandemonium shipyard",
				"Collect a saw and hammer from the shipyard crates, board the raft and build the cargo hold.", PandemoniumProgress.JIM);
			case "PAND_LOG": return new Definition(QuestHelperQuest.PANDEMONIUM, "Collect the Captain’s log", "The Pandemonium",
				"Disembark in the shipyard, leave and talk to Junior Jim.", PandemoniumProgress.JIM);
			case "PAND_JOB": return new Definition(QuestHelperQuest.PANDEMONIUM, "Accept the courier job", "The Pandemonium",
				"Speak to Junior Jim for a delivery from Port Sarim.", PandemoniumProgress.JIM);
			case "PAND_RAFT_BOARD": return new Definition(QuestHelperQuest.PANDEMONIUM, "Board the raft", "The Pandemonium dock",
				"Cross the gangplank to your raft.", PandemoniumProgress.ISLAND_DOCK);
			case "PAND_SAIL_SARIM": return new Definition(QuestHelperQuest.PANDEMONIUM, "Sail and dock at Port Sarim", "Bay of Sarim",
				"Take the helm, raise the sails and dock at the marked buoy south of Port Sarim.", PandemoniumProgress.SARIM_DOCK);
			case "PAND_SHORE_SARIM": return new Definition(QuestHelperQuest.PANDEMONIUM, "Disembark at Port Sarim", "Port Sarim dock",
				"Leave the helm and cross the gangplank to the ledger.", PandemoniumProgress.SARIM_DOCK);
			case "PAND_COLLECT": return new Definition(QuestHelperQuest.PANDEMONIUM, "Collect the courier crate", "Port Sarim ledger",
				"Unequip any weapon and shield, then collect the crate from the ledger table.", PandemoniumProgress.SARIM_LEDGER);
			case "PAND_LOAD": return new Definition(QuestHelperQuest.PANDEMONIUM, "Load the crate onto the raft", "Port Sarim dock",
				"Board the raft with the crate and deposit it in the cargo hold.", PandemoniumProgress.SARIM_DOCK);
			case "PAND_SAIL_HOME": return new Definition(QuestHelperQuest.PANDEMONIUM, "Sail the loaded raft to the Pandemonium", "Ardent Ocean",
				"Navigate south and dock at the Pandemonium buoy with the crate in the hold.", PandemoniumProgress.ISLAND_DOCK);
			case "PAND_UNLOAD": return new Definition(QuestHelperQuest.PANDEMONIUM, "Withdraw the crate from the cargo hold", "The Pandemonium dock",
				"Release the helm and take the crate from the hold with both hands free.", PandemoniumProgress.ISLAND_DOCK);
			case "PAND_SHORE_HOME": return new Definition(QuestHelperQuest.PANDEMONIUM, "Carry the crate ashore", "The Pandemonium dock",
				"Cross the gangplank with the crate.", PandemoniumProgress.ISLAND_DOCK);
			case "PAND_DELIVER": return new Definition(QuestHelperQuest.PANDEMONIUM, "Deliver the crate at the ledger", "The Pandemonium ledger",
				"Use the ledger table on the dock to complete the delivery.", PandemoniumProgress.ISLAND_LEDGER);
			case "PAND_REPORT": return new Definition(QuestHelperQuest.PANDEMONIUM, "Report the delivery to Junior Jim", "The Pandemonium",
				"Tell Junior Jim that you delivered the crate.", PandemoniumProgress.JIM);
			case "PAND_GROG": return new Definition(QuestHelperQuest.PANDEMONIUM, "Meet Old Grog at the pub", "The Pandemonium pub",
				"Talk to Steve Beanie and meet Old Grog.", PandemoniumProgress.PUB);
			case "PAND_FINISH": return new Definition(QuestHelperQuest.PANDEMONIUM, "Finish speaking to Steve Beanie", "The Pandemonium pub",
				"Finish the conversation to unlock Sailing.", PandemoniumProgress.PUB);
			case "PAND_REPLACE_CUP": return new Definition(QuestHelperQuest.PANDEMONIUM, "Recover the old cup from Steve Beanie", "The Pandemonium pub",
				"Ask Steve to replace the cup, then take it to Junior Jim.", PandemoniumProgress.PUB);
			case "PORC_NOTICE": return new Definition(QuestHelperQuest.A_PORCINE_OF_INTEREST, "Read the Sourhog notice", "Draynor Village",
				"Read the Sourhog notice.", new WorldPoint(3086, 3251, 0));
			case "PORC_SARAH": return new Definition(QuestHelperQuest.A_PORCINE_OF_INTEREST, "Ask Sarah about the attack", "Falador Farm",
				"Ask Sarah about the attack.", new WorldPoint(3033, 3293, 0));
			case "PORC_CAVE": return new Definition(QuestHelperQuest.A_PORCINE_OF_INTEREST, "Investigate the strange hole", "North of Draynor",
				"Investigate the strange hole.", new WorldPoint(3151, 3348, 0));
			case "PORC_SPRIA": return new Definition(QuestHelperQuest.A_PORCINE_OF_INTEREST, "Get Spria's advice and goggles", "Draynor Village",
				"Get Spria's advice and goggles.", new WorldPoint(3092, 3267, 0));
			case "PORC_FIGHT": return new Definition(QuestHelperQuest.A_PORCINE_OF_INTEREST, "Defeat the Sourhog and take its foot", "North of Draynor",
				"Defeat the Sourhog and take its foot.", new WorldPoint(3151, 3348, 0));
			case "PORC_TROPHY": return new Definition(QuestHelperQuest.A_PORCINE_OF_INTEREST, "Cut off the Sourhog foot", "North of Draynor",
				"Use a suitable blade to collect the Sourhog foot.", new WorldPoint(3151, 3348, 0));
			case "PORC_SARAH_RETURN": return new Definition(QuestHelperQuest.A_PORCINE_OF_INTEREST, "Show Sarah the Sourhog foot", "Falador Farm",
				"Show Sarah the Sourhog foot.", new WorldPoint(3033, 3293, 0));
			case "PORC_REWARD": return new Definition(QuestHelperQuest.A_PORCINE_OF_INTEREST, "Claim the Slayer XP from Spria", "Draynor Village",
				"Claim the Slayer XP from Spria.", new WorldPoint(3092, 3267, 0));
			case "PROM_START": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Meet Ennius at the palace", "Sunrise Palace",
				"Meet Ennius at the palace.", new WorldPoint(1687, 3141, 0));
			case "PROM_TEMPLE": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Meet Metzli and Prince Itzla", "Fortis temple",
				"Meet Metzli and Prince Itzla.", new WorldPoint(1692, 3088, 0));
			case "PROM_CREST": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Collect the Varlamore crest", "Sunrise Palace",
				"Collect the Varlamore crest.", new WorldPoint(1684, 3156, 0));
			case "PROM_KNIGHTS": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Help the knights around Fortis", "Fortis Bazaar",
				"Help the knights around Fortis.", new WorldPoint(1682, 3104, 0));
			case "PROM_REPORT": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Report on the knights", "Sunrise Palace",
				"Report on the knights.", new WorldPoint(1684, 3156, 0));
			case "PROM_LETTER": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Find and read the incriminating letter", "Kualti Headquarters",
				"Find and read the incriminating letter.", new WorldPoint(1638, 3155, 0));
			case "PROM_DELIVER": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Take the letter to Ennius", "Sunrise Palace",
				"Take the letter to Ennius.", new WorldPoint(1684, 3156, 0));
			case "PROM_RENU": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Feed Renu and prepare to fly", "Fortis landing site",
				"Feed Renu and prepare to fly.", new WorldPoint(1697, 3142, 0));
			case "PROM_TEOMAT": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Meet Prince Itzla at the Teomat", "The Teomat",
				"Meet Prince Itzla at the Teomat.", new WorldPoint(1454, 3173, 0));
			case "PROM_CULTISTS": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Defeat the cultists", "The Teomat",
				"Defeat the cultists.", new WorldPoint(1448, 3196, 0));
			case "PROM_FINISH": return new Definition(QuestHelperQuest.TWILIGHTS_PROMISE, "Finish the meeting at the Teomat", "The Teomat",
				"Finish the meeting at the Teomat.", new WorldPoint(1454, 3173, 0));
			case "PATH_START": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Speak to King Bolren", "Tree Gnome Village",
				"Speak to King Bolren.", new WorldPoint(2542, 3169, 0));
			case "PATH_GOLRIE": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Reach Golrie in the dungeon", "Tree Gnome Village",
				"Reach Golrie in the dungeon.", new WorldPoint(2533, 3155, 0));
			case "PATH_MONOLITHS": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Explore the storeroom and move the monoliths", "Tree Gnome Village",
				"Explore the storeroom and move the monoliths.", new WorldPoint(2533, 3155, 0));
			case "PATH_MACHINE": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Unmask the watcher with Yewnock's machine", "Tree Gnome Village",
				"Unmask the watcher with Yewnock's machine.", new WorldPoint(2533, 3155, 0));
			case "PATH_BOLREN": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Defeat the watcher and report to Bolren", "Tree Gnome Village",
				"Defeat the watcher and report to Bolren.", new WorldPoint(2542, 3169, 0));
			case "PATH_GIANNE": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Ask Gianne about Longramble", "Grand Tree",
				"Ask Gianne about Longramble.", new WorldPoint(2466, 3495, 0));
			case "PATH_LONGRAMBLE": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Grapple across to Longramble", "Poison Waste",
				"Grapple across to Longramble.", new WorldPoint(2333, 3081, 0));
			case "PATH_TREE": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Speak to the ill spirit tree", "Poison Waste",
				"Speak to the ill spirit tree.", new WorldPoint(2339, 3111, 0));
			case "PATH_CHIME": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Use the crystal chime on Incomitatus", "Poison Waste",
				"Use the crystal chime on Incomitatus.", new WorldPoint(2339, 3111, 0));
			case "PATH_SEWER": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Explore the sewers and defeat the warped terrorbirds", "Poison Waste dungeon",
				"Explore the sewers and defeat the warped terrorbirds.", new WorldPoint(2322, 3101, 0));
			case "PATH_HAZELMERE": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Finish with Hazelmere", "Poison Waste dungeon",
				"Follow the cutscene and speak to Hazelmere at his house.", new WorldPoint(2678, 3086, 0));
			case "PATH_LAMPS": return new Definition(QuestHelperQuest.THE_PATH_OF_GLOUPHRIE, "Use the carried Path of Glouphrie lamps", "Inventory",
				"Use the carried Path of Glouphrie lamps.", new WorldPoint(2322, 3101, 0));
			case "PIP_START": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Take King Roald's request", "Varrock Palace",
				"Take King Roald's request.", new WorldPoint(3222, 3473, 0));
			case "PIP_DOOR": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Investigate the temple", "Paterdomus west door",
				"Investigate the temple.", new WorldPoint(3408, 3488, 0));
			case "PIP_GUARDIAN": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Defeat the temple guardian", "Paterdomus west trapdoor",
				"Bring melee or ranged gear for the guardian and use the trapdoor north of the temple.", new WorldPoint(3405, 3507, 0));
			case "PIP_REPORT": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Report to King Roald", "Varrock Palace",
				"Report to King Roald.", new WorldPoint(3222, 3473, 0));
			case "PIP_DREZEL": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Speak to Drezel upstairs", "Paterdomus",
				"Speak to Drezel upstairs.", new WorldPoint(3408, 3488, 0));
			case "PIP_KEYS": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Exchange the keys and fill the bucket", "Paterdomus west trapdoor",
				"Exchange the keys and fill the bucket.", new WorldPoint(3405, 3507, 0));
			case "PIP_COFFIN": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Bless the water and seal the coffin", "Paterdomus",
				"Bless the water and seal the coffin.", new WorldPoint(3408, 3488, 0));
			case "PIP_RELEASE": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Speak to Drezel after sealing the coffin", "Paterdomus",
				"Speak to Drezel after sealing the coffin.", new WorldPoint(3418, 3489, 0));
			case "PIP_MAUSOLEUM": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Meet Drezel in the mausoleum", "Paterdomus west trapdoor",
				"Meet Drezel in the mausoleum.", new WorldPoint(3405, 3507, 0));
			case "PIP_LOAD_ONE": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Deliver the next load of essence", "Paterdomus west trapdoor",
				"Bring unnoted rune or pure essence. Drezel accepts a mix.", new WorldPoint(3405, 3507, 0));
			case "PIP_LOAD_TWO": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Deliver the next load of essence", "Paterdomus west trapdoor",
				"Bring unnoted rune or pure essence. Drezel accepts a mix.", new WorldPoint(3405, 3507, 0));
			case "PIP_ESSENCE": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Bring the last load of essence", "Paterdomus west trapdoor",
				"Deliver the remaining unnoted essence and finish speaking to Drezel.", new WorldPoint(3405, 3507, 0));
			case "PIP_REWARD": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Finish speaking to Drezel", "Paterdomus west trapdoor",
				"Finish speaking to Drezel.", new WorldPoint(3405, 3507, 0));
			case "PIP_BLESS": return new Definition(QuestHelperQuest.PRIEST_IN_PERIL, "Ask Drezel for passage into Morytania", "Paterdomus west trapdoor",
				"Ask whether you may pass through the barrier and wait for Drezel's blessing.", new WorldPoint(3405, 3507, 0));
			case "PL_SCROLL": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Read Edmond's teleport scroll", "Inventory",
				"Read the Ardougne teleport scroll to learn the spell.", null);
			case "PL_START": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Ask Edmond about Elena", "North-west East Ardougne",
				"Speak to Edmond in his garden.", new WorldPoint(2568, 3333, 0));
			case "PL_MASK": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Get a gas mask from Alrena", "North-west East Ardougne",
				"Give Alrena dwellberries.", new WorldPoint(2573, 3333, 0));
			case "PL_PHOTO": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Collect Elena's picture and speak to Edmond", "North-west East Ardougne",
				"Take the picture from the house, then speak to Edmond.", new WorldPoint(2568, 3333, 0));
			case "PL_WATER": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Soften the mud patch", "Edmond's garden",
				"Use the remaining buckets of water on the mud patch.", new WorldPoint(2566, 3332, 0));
			case "PL_DIG": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Dig down to the sewer", "Edmond's garden",
				"Dig the softened mud with a spade.", new WorldPoint(2566, 3332, 0));
			case "PL_GRILL": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Open the sewer grill", "Ardougne sewer",
				"Use a rope on the grill and get Edmond to help pull it off.", new WorldPoint(2514, 9739, 0));
			case "PL_JETHICK": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Show Elena's picture to Jethick", "West Ardougne",
				"Equip the mask, climb through the pipe and meet Jethick.", new WorldPoint(2540, 3305, 0));
			case "PL_FAMILY": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Speak to the Rehnisons", "North West Ardougne",
				"Speak to Martha or Ted, then Milli upstairs.", new WorldPoint(2531, 3328, 0));
			case "PL_HOUSE": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Try the plague house door", "South-east West Ardougne",
				"Attempt to enter the plague house to locate Elena.", new WorldPoint(2540, 3273, 0));
			case "PL_CLERK": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Ask the clerk to see Bravek", "West Ardougne town hall",
				"Tell the clerk someone has been kidnapped.", new WorldPoint(2528, 3317, 0));
			case "PL_BRAVEK": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Get a warrant from Bravek", "West Ardougne town hall",
				"Make the hangover cure, give it to Bravek and collect the warrant.", new WorldPoint(2534, 3314, 0));
			case "PL_ELENA": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Free Elena", "South-east West Ardougne",
				"Use the warrant to enter. Get the key from the barrel and free Elena downstairs.", new WorldPoint(2540, 3273, 0));
			case "PL_FINISH": return new Definition(QuestHelperQuest.PLAGUE_CITY, "Report back to Edmond", "North-west East Ardougne",
				"Leave the plague house and return via the sewer manhole or a teleport.", new WorldPoint(2568, 3333, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsQ(String name)
	{
		switch (name)
		{
			case "QUEEN_START": return new Definition(QuestHelperQuest.THE_QUEEN_OF_THIEVES, "Thieves · Investigate the Warrens", "Port Piscarilius",
				"Speak to Tomas Lawry, bring a stew to Robert O'Reilly and follow the guide to Lady Shauna.", new WorldPoint(1796, 3781, 0));
			case "QUEEN_EVIDENCE": return new Definition(QuestHelperQuest.THE_QUEEN_OF_THIEVES, "Thieves · Find the letter", "Kingstown",
				"Pick the lock on Hughes's upstairs chest and take the letter.", new WorldPoint(1672, 3681, 0));
			case "QUEEN_HAND_IN": return new Definition(QuestHelperQuest.THE_QUEEN_OF_THIEVES, "Thieves · Deliver the letter", "Port Piscarilius",
				"Give Hughes's letter to Tomas, then return to Shauna in the Warrens.", new WorldPoint(1796, 3781, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsR(String name)
	{
		if (name.startsWith("RUM_")) return rumDealDefinitions(name);
		if (name.startsWith("RFO_")) return rfoDefinitions(name);
		if (name.startsWith("RFD_")) return rescueDefinitions(name);
		switch (name)
		{
			case "RETURN_NOTES": return new Definition(QuestHelperQuest.RUNE_MYSTERIES, "Sedridor · Return notes", "Wizards' Tower basement",
				"Return Aubury's research notes to Sedridor.", TOWER);
			case "RETURN_CASKET": return new Definition(QuestHelperQuest.X_MARKS_THE_SPOT, "Veos · Hand in casket", "Port Sarim north dock",
				"Bring the casket to Veos on the north dock.", PORT_SARIM_DOCK);
			case "REST_START": return new Definition(QuestHelperQuest.THE_RESTLESS_GHOST, "Speak to Father Aereck", "Lumbridge church",
				"Speak to Father Aereck.", new WorldPoint(3243, 3206, 0));
			case "REST_AMULET": return new Definition(QuestHelperQuest.THE_RESTLESS_GHOST, "Collect the Ghostspeak amulet", "Lumbridge Swamp",
				"Ask Father Urhney for a Ghostspeak amulet.", new WorldPoint(3147, 3175, 0));
			case "REST_GHOST": return new Definition(QuestHelperQuest.THE_RESTLESS_GHOST, "Speak to the restless ghost", "Lumbridge graveyard",
				"Speak to the restless ghost.", new WorldPoint(3250, 3193, 0));
			case "REST_SKULL": return new Definition(QuestHelperQuest.THE_RESTLESS_GHOST, "Recover the ghost's skull", "Wizards' Tower basement entrance",
				"Recover the ghost's skull.", new WorldPoint(3104, 3162, 0));
			case "REST_FINISH": return new Definition(QuestHelperQuest.THE_RESTLESS_GHOST, "Return the skull to the coffin", "Lumbridge graveyard",
				"Return the skull to the coffin.", new WorldPoint(3250, 3193, 0));
			case "ROMEO_START": return new Definition(QuestHelperQuest.ROMEO__JULIET, "Meet Romeo", "Varrock Square",
				"Meet Romeo.", new WorldPoint(3211, 3422, 0));
			case "ROMEO_JULIET": return new Definition(QuestHelperQuest.ROMEO__JULIET, "Speak to Juliet", "House west of Varrock",
				"Speak to Juliet.", new WorldPoint(3157, 3436, 0));
			case "ROMEO_LETTER": return new Definition(QuestHelperQuest.ROMEO__JULIET, "Deliver Juliet's letter", "Varrock Square",
				"Deliver Juliet's letter.", new WorldPoint(3211, 3422, 0));
			case "ROMEO_LAWRENCE": return new Definition(QuestHelperQuest.ROMEO__JULIET, "Speak to Father Lawrence", "Varrock church",
				"Speak to Father Lawrence.", new WorldPoint(3254, 3483, 0));
			case "ROMEO_APOTHECARY": return new Definition(QuestHelperQuest.ROMEO__JULIET, "Have the cadava potion made", "Varrock Apothecary",
				"Have the cadava potion made.", new WorldPoint(3195, 3405, 0));
			case "ROMEO_POTION": return new Definition(QuestHelperQuest.ROMEO__JULIET, "Bring the potion to Juliet", "House west of Varrock",
				"Bring the potion to Juliet.", new WorldPoint(3157, 3436, 0));
			case "ROMEO_FINISH": return new Definition(QuestHelperQuest.ROMEO__JULIET, "Report back to Romeo", "Varrock Square",
				"Report back to Romeo.", new WorldPoint(3211, 3422, 0));
			case "ROMEO_LAMP": return new Definition(QuestHelperQuest.ROMEO__JULIET, "Use Romeo's reward lamp", "Inventory",
				"Rub the carried 500 XP lamp and choose a skill.", null);
			case "ROMANCE_START": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Ask Ug about Aga", "Troll Stronghold",
				"Speak to Ug inside the stronghold.", new WorldPoint(2839, 3690, 0));
			case "ROMANCE_AGA": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Ask Aga about trollweiss", "Troll Stronghold",
				"Speak to Aga.", new WorldPoint(2839, 3690, 0));
			case "ROMANCE_TENZING": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Ask Tenzing about trollweiss", "Tenzing's hut",
				"Ask Tenzing how to reach trollweiss.", new WorldPoint(2820, 3555, 0));
			case "ROMANCE_SLED": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Have Dunstan make a sled", "Burthorpe smithy",
				"Talk to Dunstan with an iron bar, rope and either maple or yew logs.", new WorldPoint(2919, 3574, 0));
			case "ROMANCE_WAX": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Wax the sled", "Inventory",
				"Mix swamp tar with a bucket of wax while carrying a cake tin, then apply the wax to the sled.", null);
			case "ROMANCE_FLOWER": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Collect trollweiss", "Trollweiss cave entrance",
				"Enter the ice cave and use the waxed sled on the slope to reach the flowers.", new WorldPoint(2821, 3744, 0));
			case "ROMANCE_UG": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Give Ug the flower", "Troll Stronghold",
				"Deliver the trollweiss to Ug.", new WorldPoint(2839, 3690, 0));
			case "ROMANCE_ARRG": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Fight Arrg", "Troll Stronghold",
				"Bring your combat supplies and challenge Arrg. The guide shows the fight and safespot.", new WorldPoint(2839, 3690, 0));
			case "ROMANCE_FINISH": return new Definition(QuestHelperQuest.TROLL_ROMANCE, "Report back to Ug", "Troll Stronghold",
				"Speak to Ug after defeating Arrg.", new WorldPoint(2839, 3690, 0));
			case "REG_START": return new Definition(QuestHelperQuest.REGICIDE, "Accept Lathas's assignment", "Ardougne Castle",
				"Speak to King Lathas upstairs after completing Underground Pass.", new WorldPoint(2572, 3296, 0));
			case "REG_PASS": return new Definition(QuestHelperQuest.REGICIDE, "Cross the Underground Pass into Tirannwn", "West Ardougne cave",
				"Bring supplies for the pass again and follow the guide to Tirannwn. Wait for Idris, then speak to Iorwerth.", new WorldPoint(2435, 3314, 0));
			case "REG_TRACKER": return new Definition(QuestHelperQuest.REGICIDE, "Meet the Elf Tracker", "Old camp, Isafdar",
				"Speak to the Elf Tracker.", new WorldPoint(2258, 3148, 0));
			case "REG_PENDANT": return new Definition(QuestHelperQuest.REGICIDE, "Show the tracker Iorwerth's pendant", "Iorwerth's camp and the old camp",
				"Get a pendant from Iorwerth and show it to the Elf Tracker.", new WorldPoint(2203, 3255, 0));
			case "REG_TRACKS": return new Definition(QuestHelperQuest.REGICIDE, "Search for tracks and report to the tracker", "Old camp, Isafdar",
				"Inspect the tracks, then ask the Elf Tracker about the dense forest.", new WorldPoint(2258, 3148, 0));
			case "REG_GUARD": return new Definition(QuestHelperQuest.REGICIDE, "Get through the dense forest and defeat the guard", "Tyras Camp approach",
				"Have Agility 56 at the dense forest and bring combat supplies for the Tyras guard.", new WorldPoint(2188, 3170, 0));
			case "REG_TYRAS": return new Definition(QuestHelperQuest.REGICIDE, "Speak to General Hining", "Tyras Camp",
				"Cross the dense forest and speak to the general.", new WorldPoint(2190, 3144, 0));
			case "REG_RECIPE": return new Definition(QuestHelperQuest.REGICIDE, "Report to Iorwerth and learn the recipe", "Iorwerth's camp",
				"Get the Big Book of Bangs, read it and ask about the ingredients and fuse.", new WorldPoint(2203, 3255, 0));
			case "REG_TAR": return new Definition(QuestHelperQuest.REGICIDE, "Collect coal tar and sulphur", "Poison Waste, Isafdar",
				"Collect an empty barrel at Tyras Camp, fill it with coal tar, then collect sulphur.", new WorldPoint(2263, 3127, 0));
			case "REG_STILL": return new Definition(QuestHelperQuest.REGICIDE, "Prepare quicklime and distil the tar", "Rimmington",
				"Heat limestone while wearing gloves, grind it into a pot, then distil coal tar with coal at the Chemist's still.", new WorldPoint(2927, 3212, 0));
			case "REG_ASSEMBLE": return new Definition(QuestHelperQuest.REGICIDE, "Assemble the barrel bomb", "Inventory",
				"Add pot of quicklime and ground sulphur to the naphtha and attach the strip of cloth.", null);
			case "REG_CATAPULT": return new Definition(QuestHelperQuest.REGICIDE, "Use the barrel bomb on the catapult", "Tyras Camp catapult",
				"Return through the pass, give a cooked rabbit to the guard if needed and use the fused bomb on the catapult.", new WorldPoint(2184, 3185, 0));
			case "REG_MESSAGE": return new Definition(QuestHelperQuest.REGICIDE, "Get Iorwerth's message", "Iorwerth's camp",
				"Report back to Lord Iorwerth.", new WorldPoint(2203, 3255, 0));
			case "REG_ARIANWYN": return new Definition(QuestHelperQuest.REGICIDE, "Hear Arianwyn's warning", "Outside Ardougne Castle",
				"Speak to Arianwyn outside Ardougne Castle before reporting upstairs.", new WorldPoint(2582, 3298, 0));
			case "REG_FINISH": return new Definition(QuestHelperQuest.REGICIDE, "Report to King Lathas", "Ardougne Castle",
				"Deliver the message to Lathas upstairs to unlock inbound charters to Port Tyras.", new WorldPoint(2572, 3296, 0));
			case "ROV_START": return new Definition(QuestHelperQuest.ROVING_ELVES, "Find Islwyn in Isafdar", "Isafdar elf clearing",
				"Use the guide to find Islwyn at his active clearing.", new WorldPoint(2207, 3159, 0));
			case "ROV_ELUNED": return new Definition(QuestHelperQuest.ROVING_ELVES, "Speak to Eluned", "Isafdar elf clearing",
				"Ask Eluned how to consecrate Glarial's tomb.", new WorldPoint(2207, 3159, 0));
			case "ROV_PEBBLE": return new Definition(QuestHelperQuest.ROVING_ELVES, "Replace Glarial’s pebble", "Tree Gnome Village dungeon",
				"Check the bank for the pebble. If it’s missing, find Golrie in the village dungeon and ask him for another.", new WorldPoint(2533, 3155, 0));
			case "ROV_GUARD": return new Definition(QuestHelperQuest.ROVING_ELVES, "Defeat the Moss Guardian", "Glarial's tomb",
				"Take Glarial's pebble. Bank weapons, armour and runes, then defeat the guardian with permitted supplies.", new WorldPoint(2559, 3445, 0));
			case "ROV_BLESS": return new Definition(QuestHelperQuest.ROVING_ELVES, "Bring the seed back to Eluned", "Isafdar elf clearing",
				"Take the consecration seed to Eluned for her blessing.", new WorldPoint(2207, 3159, 0));
			case "ROV_PLANT": return new Definition(QuestHelperQuest.ROVING_ELVES, "Plant the seed in Glarial's burial chamber", "Baxtorian Falls raft",
				"Bring the blessed seed, rope and spade. Search the falls crate for the key and plant the seed in the burial chamber.", new WorldPoint(2509, 3494, 0));
			case "ROV_FINISH": return new Definition(QuestHelperQuest.ROVING_ELVES, "Report to Islwyn", "Isafdar elf clearing",
				"Return to Islwyn and choose your crystal equipment reward.", new WorldPoint(2207, 3159, 0));
			case "RECRUIT_START": return new Definition(QuestHelperQuest.RECRUITMENT_DRIVE, "Ask Sir Amik about recruitment", "White Knights’ Castle",
				"Speak to Sir Amik Varze in the western tower, two floors above ground.", new WorldPoint(2955, 3339, 0));
			case "RECRUIT_CLEAR": return new Definition(QuestHelperQuest.RECRUITMENT_DRIVE, "Prepare for the recruitment trials", "Falador Park",
				"Empty your inventory and equipment before asking Sir Tiffy to admit you.", new WorldPoint(2997, 3373, 0));
			case "RECRUIT_FINISH": return new Definition(QuestHelperQuest.RECRUITMENT_DRIVE, "Complete the recruitment trials", "Temple Knight training grounds",
				"Follow the guide for the room you are in. Pass five trials in a row to return to Sir Tiffy.", null);
			case "ROCK_START": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Meet Dondakan", "Keldagrim south-west mine",
				"Cross with the Dwarven Ferryman and ask Dondakan about his cannon and the rock.", BetweenRockProgress.DONDAKAN);
			case "ROCK_ENGINEER": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Ask the Dwarven Engineer about the rock", "West Keldagrim",
				"Return across the river and take the boat into Keldagrim. Speak to the engineer by the palace anvil.", new WorldPoint(2870, 10199, 0));
			case "ROCK_MOULD": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Buy an ammo mould", "Quest supplies",
				"Buy one ammo mould for 5 GP if you still need one.", new WorldPoint(3012, 3453, 0));
			case "ROCK_ROLAD": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Ask Rolad about the lore", "Dwarven Mine entrance",
				"Talk to Rolad above the mine about the missing pages.", new WorldPoint(3022, 3453, 0));
			case "ROCK_CART_PAGE": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Search the mine carts for a page", "Dwarven Mine",
				"Go down the trapdoor beside Rolad and search carts along the tracks for page two.", BetweenRockProgress.DWARVEN_MINE);
			case "ROCK_SCORPION_PAGE": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Recover the scorpion page", "Dwarven Mine",
				"Defeat scorpions in the south-east part of the mine until one drops page one.", BetweenRockProgress.DWARVEN_MINE);
			case "ROCK_MINING_PAGE": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Mine the last page", "Dwarven Mine",
				"Mine a low-level clay, copper, tin or iron rock for page three.", BetweenRockProgress.DWARVEN_MINE);
			case "ROCK_BOOK": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Give Rolad the pages", "Dwarven Mine entrance",
				"Return the collected pages to Rolad. Keep the Dwarven lore book for later.", new WorldPoint(3022, 3453, 0));
			case "ROCK_LORE_RECOVERY": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Replace the Dwarven lore book", "Dwarven Mine entrance",
				"Ask Rolad for another copy of the Dwarven lore book.", new WorldPoint(3022, 3453, 0));
			case "ROCK_READ_BOOK": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Read Dwarven lore", "Inventory",
				"Read the entire book and keep it for the schematic.", null);
			case "ROCK_LORE_REPORT": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Return to Dondakan with the lore", "Keldagrim south-west mine",
				"Speak to Dondakan about the book and finish the scene at the rock.", BetweenRockProgress.DONDAKAN);
			case "ROCK_SHOW_GOLD": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Show Dondakan ordinary gold", "Keldagrim south-west mine",
				"Use an ordinary gold bar or gold ore on Dondakan.", BetweenRockProgress.DONDAKAN);
			case "ROCK_CANNONBALL": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Smith a golden cannonball", "Edgeville furnace",
				"Use a gold bar on any ordinary furnace with an ammo mould at Smithing 35.", new WorldPoint(3109, 3499, 0));
			case "ROCK_SHOOT_GOLD": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Test the golden cannonball", "Keldagrim south-west mine",
				"Use the golden cannonball on Dondakan and let him fire it.", BetweenRockProgress.DONDAKAN);
			case "ROCK_SHOT_REPORT": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Discuss firing a person through the rock", "Keldagrim south-west mine",
				"Finish talking to Dondakan about changing the cannon.", BetweenRockProgress.DONDAKAN);
			case "ROCK_BASE_PLAN": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Recover the base schematic", "Inventory",
				"Read the last page of Dwarven lore again and accept the base schematic.", null);
			case "ROCK_ENGINEER_PLAN": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Get the engineer’s schematic", "West Keldagrim",
				"Show the base schematic to the engineer near the palace anvil and obtain their piece.", new WorldPoint(2870, 10199, 0));
			case "ROCK_HELMET": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Smith the gold helmet", "Keldagrim palace anvil",
				"Use an anvil and hammer with three gold bars at Smithing 50.", new WorldPoint(2869, 10202, 0));
			case "ROCK_KHORVAK": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Get Khorvak’s schematic", "White Wolf Mountain tunnel",
				"Use the Catherby stairs to enter White Wolf Tunnel and ask Khorvak for his piece.", DwarvenProgress.WEST_TUNNEL);
			case "ROCK_ASSEMBLE": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Assemble the cannon schematic", "Inventory",
				"Use the pieces and solve the schematic puzzle in the quest guide.", null);
			case "ROCK_REMAKE_HELMET": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Replace the gold helmet", "Keldagrim palace anvil",
				"Smith a replacement helmet with three gold bars and a hammer, or reclaim the original from the bank.", new WorldPoint(2869, 10202, 0));
			case "ROCK_LAUNCH": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Enter the Arzinian Mine", "Dondakan’s rock",
				"Equip the gold helmet and take a usable pickaxe, combat gear and food. Leave space to mine the gold before fighting.", BetweenRockProgress.DONDAKAN);
			case "ROCK_MINE_GOLD": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Mine gold for the encounter", "Arzinian Mine",
				"Mine at least six gold ore and keep it. Fifteen makes the weakest avatar. The eight-minute limit covers mining and combat.", new WorldPoint(2373, 4956, 0));
			case "ROCK_FLAME": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Cross the flames to the avatar", "Arzinian Mine",
				"Once ready, keep the gold ore and talk to the central flame to start the fight.", new WorldPoint(2373, 4956, 0));
			case "ROCK_AVATAR": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Defeat the Arzinian Avatar", "Arzinian Mine",
				"Keep the mined gold and react to the avatar’s attack style. Remove the gold helmet only if you need to escape.", new WorldPoint(2375, 4953, 0));
			case "ROCK_FINISH": return new Definition(QuestHelperQuest.BETWEEN_A_ROCK, "Report to Dondakan", "Keldagrim south-west mine",
				"Tell Dondakan that you defeated the avatar and claim your reward.", BetweenRockProgress.DONDAKAN);
			default: throw unknown(name);
		}
	}

	private static Definition rescueDefinitions(String name)
	{
		switch (name)
		{
			case "RFD_D_INSPECT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Inspect the Mountain Dwarf", "Lumbridge banquet",
				"Inspect the frozen dwarf to learn which dish he needs.", new WorldPoint(1862, 5321, 0));
			case "RFD_D_RECIPE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Get Rohak’s recipe from Kaylee", "Rising Sun Inn, Falador",
				"Buy Rohak’s secret recipe for 200 coins, or use the activated ring of charos dialogue.", new WorldPoint(2957, 3371, 0));
			case "RFD_D_ALES": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Make four Asgoldian ales", "Current location",
				"Add one coin to each of four Asgarnian ales.", null);
			case "RFD_D_ROHAK": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Give Rohak four Asgoldian ales", "White Wolf Mountain tunnel",
				"Bring four Asgoldian ales and give them to Rohak in quick succession.", new WorldPoint(2865, 9876, 0));
			case "RFD_D_ORDER": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Ask Rohak for a rock cake", "White Wolf Mountain tunnel",
				"Ask Rohak to make a dwarven rock cake.", new WorldPoint(2865, 9876, 0));
			case "RFD_D_PAY": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Pay Rohak and supply ingredients", "White Wolf Mountain tunnel",
				"Give Rohak 100 coins, an egg, flour, milk and a bowl of water.", new WorldPoint(2865, 9876, 0));
			case "RFD_D_CAKE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Collect the dwarven rock cake", "White Wolf Mountain tunnel",
				"Wear gloves to pick up the cake. Ice gloves cool it immediately. Ask Rohak for a replacement if the table is empty.", new WorldPoint(2865, 9876, 0));
			case "RFD_D_ICE_GLOVES": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Cool the hot rock cake with ice gloves", "Current location",
				"Wear ice gloves, drop the hot rock cake and pick it up again.", null);
			case "RFD_D_ICEFIEND": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Cool the rock cake at Ice Mountain", "Ice Mountain",
				"Kill an icefiend while carrying the hot rock cake to cool it.", new WorldPoint(3008, 3471, 0));
			case "RFD_D_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF, "Give the dwarf a cooled rock cake", "Lumbridge banquet",
				"Use the cooled rock cake on the Mountain Dwarf.", new WorldPoint(1862, 5321, 0));
			case "RFD_G_INSPECT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Inspect the goblin generals", "Lumbridge banquet",
				"Inspect Wartface and Bentnoze at the banquet.", new WorldPoint(1862, 5325, 0));
			case "RFD_G_CHEF": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Find Mudknuckles", "Goblin Village kitchen",
				"Pack the charcoal and remaining food ingredients before climbing down to Mudknuckles.", new WorldPoint(2981, 9909, 0));
			case "RFD_G_CHARCOAL": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Give Mudknuckles charcoal", "Goblin Village kitchen",
				"Bring charcoal or ground charcoal for the cooking fire.", new WorldPoint(2981, 9909, 0));
			case "RFD_G_REQUEST": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Ask about the compromise dish", "Goblin Village kitchen",
				"Speak to Mudknuckles after the cooking fire explodes.", new WorldPoint(2981, 9868, 0));
			case "RFD_G_BREAD": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Make soggy bread", "Current location",
				"Use a bucket of water on bread.", null);
			case "RFD_G_ORANGE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Make dyed orange slices", "Current location",
				"Use a knife to slice an orange, then use an acceptable dye on the slices.", null);
			case "RFD_G_BAIT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Make spicy maggots", "Current location",
				"Use spice or gnome spice on fishing bait.", null);
			case "RFD_G_SLOP": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Get the slop of compromise", "Goblin Village kitchen",
				"Give Mudknuckles the soggy bread, dyed orange slices and spicy maggots.", new WorldPoint(2981, 9868, 0));
			case "RFD_G_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, "Give the generals the slop", "Lumbridge banquet",
				"Use the slop of compromise on the goblin generals.", new WorldPoint(1862, 5325, 0));
			case "RFD_P_INSPECT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Inspect Pirate Pete", "Lumbridge banquet",
				"Inspect frozen Pirate Pete to learn which dish he needs.", new WorldPoint(1862, 5323, 0));
			case "RFD_P_COOK": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Learn the fishcake ingredients", "Lumbridge Castle kitchen",
				"Ask the Cook about the cod, kelp, crab meat and breadcrumbs.", new WorldPoint(3209, 3215, 0));
			case "RFD_P_GEAR": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Get diving equipment", "Port Khazard",
				"Talk to Murphy. Bring an empty fishbowl if you need a helmet and diving apparatus.", new WorldPoint(2664, 3160, 0));
			case "RFD_P_DIVE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Dive into the Mogre Camp", "Port Khazard",
				"Equip your diving gear and speak to Murphy. Pack light and leave room for five rocks.", new WorldPoint(2664, 3160, 0));
			case "RFD_P_NUNG": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Find Nung", "Mogre Camp",
				"Talk to Nung at the crab pen.", new WorldPoint(2971, 9513, 1));
			case "RFD_P_ROCKS": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Collect the remaining rocks", "Mogre Camp",
				"Collect rocks near the mudskipper cave until you have five.", new WorldPoint(2950, 9511, 1));
			case "RFD_P_CAVE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Enter the mudskipper cave", "Mogre Camp",
				"Use the underwater cave entrance with five rocks.", new WorldPoint(2950, 9516, 1));
			case "RFD_P_HIDES": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Collect five mudskipper hides", "Mudskipper cave",
				"Kill mudskippers until you have five hides.", new WorldPoint(2951, 9526, 1));
			case "RFD_P_REPORT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Hand the hides to Nung", "Mogre Camp",
				"Bring Nung the five mudskipper hides and finish his dialogue.", new WorldPoint(2971, 9513, 1));
			case "RFD_P_WIRE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Give Nung needle and wire", "Mogre Camp",
				"Give Nung a regular needle and three bronze wires.", new WorldPoint(2971, 9513, 1));
			case "RFD_P_CRAB": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Collect raw crab meat", "Mogre Camp",
				"Enter Nung’s pen and kill a crab for raw crab meat.", new WorldPoint(2977, 9518, 1));
			case "RFD_P_KELP": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Collect kelp", "Mogre Camp",
				"Pick kelp while you are underwater.", new WorldPoint(2966, 9490, 1));
			case "RFD_P_EXIT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Return to the surface", "Mogre Camp",
				"Use the anchor to return to Port Khazard.", new WorldPoint(2963, 9477, 1));
			case "RFD_P_RECIPE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Learn how to assemble the fishcake", "Lumbridge Castle kitchen",
				"Speak to the Cook with the ingredients. Use a pestle and mortar on cod, crab and kelp, and a knife on bread.", new WorldPoint(3209, 3215, 0));
			case "RFD_P_MIX": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Assemble an uncooked fishcake", "Current location",
				"Combine ground cod, ground kelp, ground crab meat and breadcrumbs.", null);
			case "RFD_P_BAKE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Cook the fishcake", "Lumbridge Castle kitchen",
				"Use the uncooked fishcake on the range at current Cooking 31 or higher.", new WorldPoint(3209, 3215, 0));
			case "RFD_P_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE, "Give Pirate Pete the fishcake", "Lumbridge banquet",
				"Use a cooked fishcake on Pirate Pete.", new WorldPoint(1862, 5323, 0));
			case "RFD_L_INSPECT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, "Inspect the Lumbridge Guide", "Lumbridge banquet",
				"Inspect the Lumbridge Guide at current Cooking 40 or higher.", new WorldPoint(1865, 5325, 0));
			case "RFD_L_TRAILBORN": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, "Ask Traiborn about the cake", "Wizards’ Tower upstairs",
				"Take the remaining ingredients and a cake tin to Wizard Traiborn so you can mix the cake there.", new WorldPoint(3112, 3162, 1));
			case "RFD_L_EGG": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, "Enchant the egg", "Wizards’ Tower upstairs",
				"Ask Traiborn to enchant an egg. Answer his character quiz if prompted.", new WorldPoint(3112, 3162, 1));
			case "RFD_L_MILK": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, "Enchant the milk", "Wizards’ Tower upstairs",
				"Ask Traiborn to enchant a bucket of milk. Answer his trivia quiz if prompted.", new WorldPoint(3112, 3162, 1));
			case "RFD_L_FLOUR": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, "Enchant the flour", "Wizards’ Tower upstairs",
				"Ask Traiborn to enchant flour. Answer his item memory quiz if prompted.", new WorldPoint(3112, 3162, 1));
			case "RFD_L_MIX": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, "Mix a cake of guidance", "Current location",
				"Combine the enchanted egg, milk and flour with a cake tin.", null);
			case "RFD_L_BAKE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, "Bake the cake of guidance", "Lumbridge Castle kitchen",
				"Use the uncooked cake of guidance on the range at current Cooking 40 or higher.", new WorldPoint(3209, 3215, 0));
			case "RFD_L_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, "Give the Guide the cake", "Lumbridge banquet",
				"Use the cake of guidance on the Lumbridge Guide.", new WorldPoint(1865, 5325, 0));
			case "RFD_E_INSPECT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE, "Inspect Evil Dave", "Lumbridge banquet",
				"Inspect Evil Dave and ask what he ate.", new WorldPoint(1865, 5323, 0));
			case "RFD_E_DAVE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE, "Ask Evil Dave about his meal", "Edgeville basement",
				"Enter the cellar west of Edgeville bank and ask Dave what he ate at the meeting.", new WorldPoint(3080, 9889, 0));
			case "RFD_E_DORIS": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE, "Ask Doris about the spices", "Edgeville",
				"Ask Doris upstairs where to find the spices for Dave’s stew.", new WorldPoint(3079, 3494, 0));
			case "RFD_E_SPICES": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE, "Catch hellrats for spices", "Edgeville basement",
				"Use a hunting cat or kitten to catch hellrats. Collect the four colours and refill as needed.", new WorldPoint(3080, 9889, 0));
			case "RFD_E_TEST": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE, "Find the correct spice doses", "Edgeville basement",
				"Test one colour at a time. If one and two doses fail, use three. Combine the four correct doses and have Dave approve the full stew.", new WorldPoint(3080, 9889, 0));
			case "RFD_E_APPROVE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE, "Have Evil Dave taste the stew", "Edgeville basement",
				"Use the prepared stew on Dave. Record the result of a single-colour test or finish the dialogue if he approves the full recipe.", new WorldPoint(3080, 9889, 0));
			case "RFD_E_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE, "Give the approved stew to Evil Dave", "Lumbridge banquet",
				"Use the approved leftover stew on frozen Evil Dave.", new WorldPoint(1865, 5323, 0));
			case "RFD_S_INSPECT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Inspect Skrach Uglogwee", "Lumbridge banquet",
				"Inspect Skrach Uglogwee to learn what dish he needs.", new WorldPoint(1864, 5329, 0));
			case "RFD_S_RANTZ": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Ask Rantz about jubbly hunting", "Feldip Hills",
				"Speak to Rantz outside his cave in Feldip Hills.", new WorldPoint(2630, 2984, 0));
			case "RFD_S_COAST": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Meet Rantz on the south coast", "Feldip coast",
				"Follow Rantz south and speak to him beside the coast.", new WorldPoint(2649, 2964, 0));
			case "RFD_S_FELL": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Fell the old tree", "Feldip coast",
				"Use an axe on the marked tree to fell it.", new WorldPoint(2655, 2963, 0));
			case "RFD_S_BOAT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Carve the old tree into a boat", "Feldip coast",
				"Use the axe again to hollow out the tree.", new WorldPoint(2655, 2963, 0));
			case "RFD_S_SIGNAL": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Ask Rantz to mark the destination", "Feldip coast",
				"Talk to Rantz again. Watch where he fires his arrow across the water.", new WorldPoint(2649, 2964, 0));
			case "RFD_S_CHOMPY": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Roast a chompy to call Rantz’s children", "West Karamja",
				"Go to the marked tree, light a fire and cook a raw chompy on an iron spit.", new WorldPoint(2760, 3080, 0));
			case "RFD_S_RETURN": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Return with Rantz’s children", "West Karamja",
				"Speak to Rantz’s children and take their boat back to Feldip Hills.", new WorldPoint(2760, 3080, 0));
			case "RFD_S_REPORT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Ask Rantz how to hunt jubblies", "Feldip coast",
				"Speak to Rantz after returning to Feldip Hills.", new WorldPoint(2649, 2964, 0));
			case "RFD_S_BELLOWS": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Recover ogre bellows", "Rantz’s cave",
				"Search the chest in Rantz’s cave for ogre bellows.", new WorldPoint(2630, 2999, 0));
			case "RFD_S_SWAMP": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Fill bellows and inflate a toad", "Feldip swamp",
				"Fill ogre bellows from the swamp and use one dose to inflate a toad. Keep another dose for the balloon.", new WorldPoint(2601, 2967, 0));
			case "RFD_S_ROCK": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Mine a small rock", "Feldip Hills",
				"Mine a rock from the rocks near the Feldip Hills fairy ring.", new WorldPoint(2567, 2960, 0));
			case "RFD_S_BALLOON": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Make a balloon toad", "Feldip Hills",
				"Use filled bellows on the bloated toad while holding a ball of wool and the rock.", null);
			case "RFD_S_JUBBLY": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Lure and hunt a jubbly", "Feldip Hills",
				"Drop the balloon toad, shoot the jubbly with an ogre bow, then pluck and collect the meat.", new WorldPoint(2635, 2965, 0));
			case "RFD_S_COOK": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Roast the jubbly at Rantz’s spit", "Feldip Hills",
				"Cook the raw jubbly on Rantz’s spit at current Cooking 41 or higher.", new WorldPoint(2631, 2990, 0));
			case "RFD_S_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, "Give Skrach the cooked jubbly", "Lumbridge banquet",
				"Use the cooked jubbly on Skrach Uglogwee.", new WorldPoint(1864, 5329, 0));
			case "RFD_A_INSPECT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Inspect Sir Amik Varze", "Lumbridge banquet",
				"Inspect Sir Amik to find out which dish he needs.", new WorldPoint(1865, 5321, 0));
			case "RFD_A_COOK": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Ask the Cook about the brulee", "Lumbridge Castle kitchen",
				"Ask the Cook how to prepare a brulee supreme.", new WorldPoint(3209, 3215, 0));
			case "RFD_A_WOM": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Ask about the Evil Chicken", "Draynor Village",
				"Ask the Wise Old Man about strange beasts, then the Evil Chicken.", new WorldPoint(3088, 3255, 0));
			case "RFD_A_VANILLA": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Pick vanilla from Kharazi Jungle", "Southwestern Kharazi Jungle",
				"Take jungle tools and pick a vanilla pod near the small pool. Bring the Radimus notes if Legends’ Quest is unfinished.", new WorldPoint(2784, 2901, 0));
			case "RFD_A_BRANCH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Collect a dramen branch", "Entrana dungeon",
				"Take the boat to Entrana, enter the dungeon and cut a branch from the dramen tree. Store prohibited gear before boarding.", new WorldPoint(2861, 9735, 0));
			case "RFD_A_SHRINE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Enter the Evil Chicken’s lair", "Zanaris",
				"Enter Zanaris and use raw chicken on the Evil Chicken’s shrine.", new WorldPoint(2453, 4477, 0));
			case "RFD_A_EGG": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Recover the Evil Chicken’s egg", "Evil Chicken’s lair",
				"Kill the Evil Chicken and collect its egg at the north end of the lair.", new WorldPoint(2455, 4399, 0));
			case "RFD_A_DRAGON": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Get a dragon token", "Evil Chicken’s lair",
				"Kill a black dragon with dragonfire protection and pick up the dropped token.", new WorldPoint(2461, 4367, 0));
			case "RFD_A_MILK": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Mix the milk and cream", "Inventory",
				"Use a bucket of milk on a pot of cream.", null);
			case "RFD_A_CORN": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Add the cornflour", "Inventory",
				"Add a pot of cornflour to the milky mixture.", null);
			case "RFD_A_POD": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Add the vanilla pod", "Inventory",
				"Add a vanilla pod to the cornflour mixture.", null);
			case "RFD_A_MIX_EGG": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Add the Evil Chicken’s egg", "Inventory",
				"Combine the incomplete brulee with the Evil Chicken’s egg.", null);
			case "RFD_A_CINNAMON": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Add cinnamon to the brulee", "Inventory",
				"Grind a dramen branch with a pestle and mortar, then add the cinnamon.", null);
			case "RFD_A_FLAMBE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Have the fairy dragon cook the brulee", "Lumbridge Castle",
				"Rub the dragon token while carrying the brulee. Equip ice gloves before summoning the fairy dragon if you have them.", new WorldPoint(3209, 3215, 0));
			case "RFD_A_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, "Give Sir Amik the brulee supreme", "Lumbridge banquet",
				"Use the brulee supreme on the frozen knight.", new WorldPoint(1865, 5321, 0));
			case "RFD_M_INSPECT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Inspect King Awowogei", "Lumbridge banquet",
				"Inspect King Awowogei to start the rescue.", new WorldPoint(1865, 5319, 0));
			case "RFD_M_ATOLL": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Return to Ape Atoll", "Grand Tree",
				"Use any available Ape Atoll transport, or speak to Daero and travel with Waydar and Lumdo.", new WorldPoint(2466, 3495, 0));
			case "RFD_M_AMULET_PARTS": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Recover the M’speak amulet parts", "Marim",
				"Search the crate for monkey dentures. Climb into the room below and search its north-west crate for the mould. Collect only the parts you’re missing.", new WorldPoint(2767, 2769, 0));
			case "RFD_M_ENCHANT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Enchant a replacement gold bar", "Ape Atoll Dungeon",
				"Take the gold bar, monkey dentures and mould to Zooknock at the end of the dungeon. Keep the mould.", new WorldPoint(2763, 2703, 0));
			case "RFD_M_FLAME": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Cast a replacement M’speak amulet", "Temple of Marimbo",
				"Descend the temple trapdoor. Use the enchanted gold bar on a wall of flame while carrying the mould.", new WorldPoint(2807, 2785, 0));
			case "RFD_M_STRING": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "String the replacement M’speak amulet", "Inventory",
				"Use a ball of wool on the unstrung M’speak amulet.", null);
			case "RFD_M_TALISMAN": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Replace the first monkey talisman", "Marim banana plantation",
				"Wear the M’speak amulet. When the Monkey’s Aunt walks away, tell the Monkey Child you lost his toy and ask again after he stops crying.", new WorldPoint(2743, 2794, 0));
			case "RFD_M_FIRST_DISGUISE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Make the first monkey disguise", "Ape Atoll Dungeon",
				"Bring the talisman and zombie monkey bones to Zooknock. Zombie monkeys in the dungeon drop the bones, and this disguise also lets you cook the snake later.", new WorldPoint(2763, 2703, 0));
			case "RFD_M_KING": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Ask Awowogei about his favourite food", "Ape Atoll palace",
				"Wear the M’speak amulet and a greegree and speak to Awowogei on his throne.", new WorldPoint(2803, 2765, 0));
			case "RFD_M_MONKEYS": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Find the three wise monkeys", "Ape Atoll temple",
				"Speak to the three wise monkeys in the north-west corner of the temple.", new WorldPoint(2789, 2795, 0));
			case "RFD_M_BANANA_TIP": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Show the monkeys a normal banana", "Ape Atoll temple",
				"Use a normal banana on one of the three monkeys and finish the dialogue.", new WorldPoint(2789, 2795, 0));
			case "RFD_M_NUTS_TIP": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Show the monkeys standard monkey nuts", "Ape Atoll temple",
				"Use monkey nuts on one of the three monkeys and finish the dialogue.", new WorldPoint(2789, 2795, 0));
			case "RFD_M_DISGUISES": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Prepare the required monkey disguises", "Ape Atoll",
				"Take a monkey talisman and bones from each missing form to Zooknock. Use a guard for gorilla bones, an archer for ninja bones and a monkey zombie for zombie bones.", new WorldPoint(2763, 2703, 0));
			case "RFD_M_CRASH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Sail to Crash Island", "Ape Atoll south beach",
				"Take the boat with Lumdo to Crash Island.", new WorldPoint(2802, 2706, 0));
			case "RFD_M_SNAKE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Collect a big snake corpse", "Crash Island snake pit",
				"Enter the pit and kill a big snake. Collect extra corpses if you expect to burn the dish.", new WorldPoint(3019, 5485, 0));
			case "RFD_M_RETURN": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Return to Ape Atoll", "Crash Island",
				"Climb out of the snake pit and take Lumdo’s return boat.", new WorldPoint(2892, 2723, 0));
			case "RFD_M_BANANA": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Collect a red banana", "Ape Atoll",
				"Equip a gorilla greegree and use a rope on the red banana tree on the north-west coast.", new WorldPoint(2697, 2786, 0));
			case "RFD_M_NUTS": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Collect Tchiki monkey nuts", "Ape Atoll Agility course",
				"Wear a ninja greegree, clear the course at base Agility 48 and enter the nut hole.", new WorldPoint(2758, 2729, 0));
			case "RFD_M_PREP": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Stuff the snake", "Inventory",
				"Slice the red banana, grind the nuts to a paste and use both on the snake corpse.", null);
			case "RFD_M_COOK": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Cook the stuffed snake", "Ape Atoll temple dungeon",
				"Equip a zombie greegree and use the cooking rock at current Cooking 70 or higher.", new WorldPoint(3056, 5485, 0));
			case "RFD_M_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, "Give Awowogei the cooked snake", "Lumbridge banquet",
				"Use the cooked stuffed snake on frozen King Awowogei.", new WorldPoint(1865, 5319, 0));
			case "RFD_F_PORTAL": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE, "Enter the Culinaromancer’s portal", "Lumbridge Castle",
				"Gear for the next remaining fight and enter the portal. The boss sequence allows no prayers.", new WorldPoint(3209, 3218, 0));
			case "RFD_F_AGRITH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE, "Defeat Agrith-Na-Na", "Culinaromancer’s arena",
				"Defeat Agrith-Na-Na. It uses magic at range and melee up close.", new WorldPoint(1900, 5355, 2));
			case "RFD_F_FLAMBEED": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE, "Defeat Flambeed", "Culinaromancer’s arena",
				"Equip ice gloves to hold your weapon against Flambeed. Water spells are effective.", new WorldPoint(1900, 5355, 2));
			case "RFD_F_KARAMEL": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE, "Defeat Karamel", "Culinaromancer’s arena",
				"Bring restore potions for Karamel’s stat drains. Fire spells are effective.", new WorldPoint(1900, 5355, 2));
			case "RFD_F_DESSOURT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE, "Defeat Dessourt", "Culinaromancer’s arena",
				"Defeat Dessourt and restock between fights if needed.", new WorldPoint(1900, 5355, 2));
			case "RFD_F_MOTHER": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE, "Defeat the Gelatinnoth Mother", "Culinaromancer’s arena",
				"Change attacks with her colour. White air, brown earth, red fire, blue water, orange melee and green ranged.", new WorldPoint(1900, 5355, 2));
			case "RFD_F_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE, "Defeat the Culinaromancer", "Culinaromancer’s arena",
				"Leave an inventory space for the reward lamp and defeat the Culinaromancer.", new WorldPoint(1900, 5355, 2));
			case "RFD_F_LAMP": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE, "Use the Recipe for Disaster lamp", "Inventory",
				"Use the lamp for 20,000 XP in an eligible skill at base level 50 or higher.", null);
			default: throw new IllegalArgumentException(name);
		}
	}

	private static Definition rfoDefinitions(String name)
	{
		switch (name)
		{
			case "RFO_START": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Ask the cook about the feast", "Lumbridge Castle kitchen",
				"Talk to the cook about the centennial feast.", new WorldPoint(3209, 3215, 0));
			case "RFO_NEWT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Get an eye of newt", "Port Sarim",
				"Buy an eye of newt from Betty or bring one from another supplier.", new WorldPoint(3013, 3259, 0));
			case "RFO_ALE": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Get a Greenman’s ale", "Dragon Inn, Yanille",
				"Buy a Greenman’s ale from the bartender for 10 coins.", new WorldPoint(2556, 3079, 0));
			case "RFO_TOMATO": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Get a rotten tomato", "Varrock pillory",
				"Buy a rotten tomato from the crate by the pillory, or bring one from another seller.", new WorldPoint(3227, 3408, 0));
			case "RFO_FRUIT": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Get a regular fruit blast", "Grand Tree upstairs",
				"Mix a regular fruit blast or bring an existing one. The premade drink from the bar cannot be used.", new WorldPoint(2485, 3490, 1));
			case "RFO_ASHES": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Collect ashes", "Current location",
				"Collect ashes from a burnt-out fire or bring a pair from your bank.", null);
			case "RFO_DIRTY": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Make a dirty blast", "Inventory",
				"Use ashes on a regular fruit blast.", null);
			case "RFO_HAND_IN": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Hand in the feast ingredients", "Lumbridge Castle kitchen",
				"Give the cook an eye of newt, Greenman’s ale, rotten tomato and dirty blast.", new WorldPoint(3209, 3215, 0));
			case "RFO_FINISH": return new Definition(QuestHelperQuest.RECIPE_FOR_DISASTER_START, "Enter the banquet and watch the cutscene", "Lumbridge Castle dining room",
				"Enter the banquet room and watch the scene to unlock the rescue chapters and the chest.", new WorldPoint(3207, 3217, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsS(String name)
	{
		if (name.startsWith("STORM")) return stormDefinitions(name);
		if (name.startsWith("SKIP_")) return skippyDefinitions(name);
		switch (name)
		{
			case "SWAN_START": return new Definition(QuestHelperQuest.SWAN_SONG, "Speak to Herman Caranos", "Piscatoris colony entrance",
				"Agree to recruit the Wise Old Man. Walk in from the hunter area, use fairy ring AKQ if available, or pay Kathy Corkat 50 coins for the initial boat ride.", new WorldPoint(2345, 3651, 0));
			case "SWAN_RUNES": return new Definition(QuestHelperQuest.SWAN_SONG, "Recruit the Wise Old Man", "Draynor Village",
				"Bring 10 mist, 10 lava and 5 blood runes and ask the Wise Old Man to help the colony.", new WorldPoint(3089, 3253, 0));
			case "SWAN_MEET": return new Definition(QuestHelperQuest.SWAN_SONG, "Meet the Wise Old Man at Piscatoris", "Piscatoris colony entrance",
				"Speak to the Wise Old Man when you are ready to fight the sea troll ambush.", new WorldPoint(2345, 3651, 0));
			case "SWAN_AMBUSH": return new Definition(QuestHelperQuest.SWAN_SONG, "Defeat the sea troll ambush", "Piscatoris colony entrance",
				"Enter through the colony opening and defeat eight level-79 sea trolls. Pick up normal bones for Malignius if you have room.", new WorldPoint(2343, 3657, 0));
			case "SWAN_HERMAN": return new Definition(QuestHelperQuest.SWAN_SONG, "Report to Herman inside the colony", "Piscatoris east building",
				"Talk to Herman and the Wise Old Man to learn which jobs need doing.", new WorldPoint(2354, 3683, 0));
			case "SWAN_FRANKLIN": return new Definition(QuestHelperQuest.SWAN_SONG, "Ask Franklin about the west wall", "Piscatoris centre",
				"Talk to Franklin. If you need tools, collect the nearby pickaxe, axe or tinderbox.", new WorldPoint(2341, 3667, 0));
			case "SWAN_FIREBOX": return new Definition(QuestHelperQuest.SWAN_SONG, "Load and light the firebox", "Piscatoris press room",
				"Add one set of logs and light it with a tinderbox when your Firemaking is at least 42.", new WorldPoint(2344, 3676, 0));
			case "SWAN_PRESS": return new Definition(QuestHelperQuest.SWAN_SONG, "Press the remaining iron sheets", "Piscatoris press room",
				"Make up the shortfall of iron bars, then flatten them into sheets at the heated press.", new WorldPoint(2342, 3676, 0));
			case "SWAN_WALL": return new Definition(QuestHelperQuest.SWAN_SONG, "Repair the remaining wall sections", "Piscatoris west wall",
				"Get a hammer from Franklin if needed. Use a sheet on each damaged wall section.", new WorldPoint(2311, 3688, 0));
			case "SWAN_WALL_REPORT": return new Definition(QuestHelperQuest.SWAN_SONG, "Report the wall repairs", "Piscatoris centre",
				"Tell Franklin you have repaired the west wall.", new WorldPoint(2341, 3667, 0));
			case "SWAN_ARNOLD": return new Definition(QuestHelperQuest.SWAN_SONG, "Ask Arnold about the food shortage", "Piscatoris bank building",
				"Talk to Arnold for the fishing task and a small fishing net. His bank service opens after the quest.", new WorldPoint(2329, 3688, 0));
			case "SWAN_FISH": return new Definition(QuestHelperQuest.SWAN_SONG, "Catch fresh monkfish", "Piscatoris north-west shore",
				"Fish with a small net at Fishing 62. Kill the three trolls that interrupt fishing and keep enough free slots for the remaining fish.", new WorldPoint(2311, 3696, 0));
			case "SWAN_COOK": return new Definition(QuestHelperQuest.SWAN_SONG, "Cook the fresh monkfish", "Piscatoris range",
				"Cook fresh monkfish at Cooking 62. Catch more if any burn.", new WorldPoint(2316, 3669, 0));
			case "SWAN_FEED": return new Definition(QuestHelperQuest.SWAN_SONG, "Deliver cooked fresh monkfish", "Piscatoris bank building",
				"Give Arnold the cooked quest monkfish you have. You can deliver them in batches.", new WorldPoint(2329, 3688, 0));
			case "SWAN_TASKS": return new Definition(QuestHelperQuest.SWAN_SONG, "Report the colony work", "Piscatoris east building",
				"Talk to Herman and the Wise Old Man after reporting the repairs and delivering all five monkfish.", new WorldPoint(2354, 3683, 0));
			case "SWAN_FRUMSCONE": return new Definition(QuestHelperQuest.SWAN_SONG, "Ask Wizard Frumscone for help", "Wizards’ Guild basement",
				"Enter the Wizards’ Guild at Magic 66 and take the ladder down to speak to Wizard Frumscone.", new WorldPoint(2587, 9488, 0));
			case "SWAN_MORTIFER": return new Definition(QuestHelperQuest.SWAN_SONG, "Give Malignius the remaining bones", "North-west of Port Sarim",
				"Approach without Saradomin items, hand over the remaining ordinary bones and get a brown apron.", new WorldPoint(2993, 3269, 0));
			case "SWAN_APRON": return new Definition(QuestHelperQuest.SWAN_SONG, "Replace the brown apron", "North-west of Port Sarim",
				"Ask Malignius for another brown apron if yours is missing. Leave Saradomin items at the bank.", new WorldPoint(2993, 3269, 0));
			case "SWAN_CRAFTER": return new Definition(QuestHelperQuest.SWAN_SONG, "Ask the master crafter about the container", "Crafting Guild",
				"Wear a brown apron and enter at Crafting 40. Ask the master crafter with dreadlocks about Swan Song.", new WorldPoint(2937, 3290, 0));
			case "SWAN_POTTERY": return new Definition(QuestHelperQuest.SWAN_SONG, "Make the missing pottery", "Crafting Guild",
				"Use clay with water if needed, shape the missing pot or lid on the wheel, then fire it in the pottery oven.", new WorldPoint(2937, 3290, 0));
			case "SWAN_SEAL": return new Definition(QuestHelperQuest.SWAN_SONG, "Make an airtight pot", "Current location",
				"Use the fired pot lid on the empty pot.", new WorldPoint(2937, 3290, 0));
			case "SWAN_SEEDS": return new Definition(QuestHelperQuest.SWAN_SONG, "Collect the bone seeds", "North-west of Port Sarim",
				"Give Malignius the airtight pot. Bring your combat kit first because he sends you straight to Piscatoris.", new WorldPoint(2993, 3269, 0));
			case "SWAN_REPLACE_SEEDS": return new Definition(QuestHelperQuest.SWAN_SONG, "Replace lost bone seeds", "North-west of Port Sarim",
				"Bring Malignius another airtight pot. Check your bank before replacing the bone seeds.", new WorldPoint(2993, 3269, 0));
			case "SWAN_ARMY": return new Definition(QuestHelperQuest.SWAN_SONG, "Deliver the bone seeds", "Piscatoris east building",
				"Give Herman the seeds to raise the skeleton army.", new WorldPoint(2354, 3683, 0));
			case "SWAN_READY": return new Definition(QuestHelperQuest.SWAN_SONG, "Prepare for the Sea Troll Queen", "Piscatoris east building",
				"Tell Herman you are ready once your gear, food and prayer supplies are prepared.", new WorldPoint(2354, 3683, 0));
			case "SWAN_QUEEN": return new Definition(QuestHelperQuest.SWAN_SONG, "Defeat the Sea Troll Queen", "Piscatoris north shore",
				"Defeat the level-170 Queen. Bring melee or ranged gear, food and prayer restoration.", new WorldPoint(2347, 3704, 0));
			case "SWAN_FINISH": return new Definition(QuestHelperQuest.SWAN_SONG, "Claim the Swan Song rewards", "Piscatoris east building",
				"Speak to Herman after the Queen is dead to claim your quest points, XP and coins.", new WorldPoint(2354, 3683, 0));
			case "SAND_START": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Speak to Bert", "Yanille sandpit",
				"Agree to take the evidence to the guard captain.", SandProgress.BERT);
			case "SAND_CAPTAIN": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Give the captain a beer", "Ye Olde Dragon Inn, Yanille",
				"Bring Bert’s hand and give the captain a beer. The bartender sells one for two coins.", new WorldPoint(2552, 3080, 0));
			case "SAND_FIRST_BELL": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Show the hand to Zavistic Rarve", "Wizards’ Guild bell, Yanille",
				"Ring the bell outside and speak to Zavistic with the beer-soaked hand.", SandProgress.BELL);
			case "SAND_ROTA": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Get Bert’s rota", "Yanille sandpit",
				"Return to Bert and ask about his work schedule.", SandProgress.BERT);
			case "SAND_DESK": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Find Sandy’s rota", "Sandy’s office, Brimhaven",
				"Search the desk for the original rota.", SandProgress.SANDY);
			case "SAND_SAND": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Pickpocket Sandy for sand", "Sandy’s office, Brimhaven",
				"Keep the handful of sand for Betty’s serum.", SandProgress.SANDY);
			case "SAND_SCROLL": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Compare the rotas with Bert", "Yanille sandpit",
				"Show Bert both rotas and collect the magic scroll.", SandProgress.BERT);
			case "SAND_ORB": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Show the scroll to Zavistic", "Wizards’ Guild bell, Yanille",
				"Ring the bell, show the scroll and take the recording orb.", SandProgress.BELL);
			case "SAND_TELEPORT": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Take Zavistic’s lift to Port Sarim", "Wizards’ Guild bell, Yanille",
				"Ask Zavistic for help again and accept his one-time teleport.", SandProgress.BELL);
			case "SAND_BETTY": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Get bottled water from Betty", "Betty’s Magic Emporium, Port Sarim",
				"Ask Betty for help making the truth serum.", SandProgress.BETTY);
			case "SAND_RED": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Add the redberries", "Inventory",
				"Use redberries on Betty’s bottled water to make redberry juice.", null);
			case "SAND_WHITE": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Add the white berries", "Inventory",
				"Use white berries on the redberry juice to make pink dye.", null);
			case "SAND_LENS": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Tint the lantern lens", "Inventory",
				"Use the pink dye on a lantern lens.", null);
			case "SAND_SET_VIAL": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Ask Betty to set up the vial", "Betty’s Magic Emporium, Port Sarim",
				"Show Betty the rose-tinted lens so she can place the vial.", SandProgress.BETTY);
			case "SAND_LIGHT": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Shine the lens onto Betty’s counter", "Betty’s Magic Emporium doorway",
				"Stand in the open doorway and use the rose-tinted lens on the counter.", new WorldPoint(3016, 3259, 0));
			case "SAND_SAND_AGAIN": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Recover sand from Sandy", "Sandy’s office, Brimhaven",
				"Pickpocket Sandy again so Betty can finish the serum.", SandProgress.SANDY);
			case "SAND_FINISH_SERUM": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Have Betty finish the serum", "Betty’s Magic Emporium, Port Sarim",
				"Give Betty the handful of Sandy’s sand.", SandProgress.BETTY);
			case "SAND_RECOVER_SERUM": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Replace the truth serum", "Betty’s Magic Emporium, Port Sarim",
				"Ask Betty for another truth serum.", SandProgress.BETTY);
			case "SAND_RECOVER_ORB": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Replace the recording orb", "Wizards’ Guild bell, Yanille",
				"Ring the bell and ask Zavistic Rarve to replace the orb.", SandProgress.BELL);
			case "SAND_DISTRACT": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Distract Sandy", "Sandy’s office, Brimhaven",
				"Try a distraction that makes Sandy look away from his coffee.", SandProgress.SANDY);
			case "SAND_COFFEE": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Put the serum in Sandy’s coffee", "Sandy’s office, Brimhaven",
				"Use the finished serum on the mug while Sandy is distracted.", SandProgress.SANDY);
			case "SAND_RECORD": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Activate the recording orb", "Sandy’s office, Brimhaven",
				"Activate the orb next to Sandy after he drinks the serum.", SandProgress.SANDY);
			case "SAND_QUESTIONS": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Record Sandy’s confession", "Sandy’s office, Brimhaven",
				"Ask each available question with the orb active.", SandProgress.SANDY);
			case "SAND_REPORT": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Take the recording to Zavistic", "Wizards’ Guild bell, Yanille",
				"Report what Sandy said and keep the earth runes and sand ready.", SandProgress.BELL);
			case "SAND_RUNES": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Give Zavistic the sand and earth runes", "Wizards’ Guild bell, Yanille",
				"Hand over one bucket of sand and five earth runes.", SandProgress.BELL);
			case "SAND_ENTRANA": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Take the monks’ boat to Entrana", "Port Sarim monks’ dock",
				"Store weapons and armour before boarding the free boat.", SandProgress.SARIM);
			case "SAND_MAZION": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Speak to Mazion at the sandpit", "Entrana",
				"Collect the wizard’s head from Mazion.", SandProgress.MAZION);
			case "SAND_RETURN": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Return from Entrana", "Entrana dock",
				"Take the monks’ boat to Port Sarim or teleport directly to Yanille.", SandProgress.ENTRANA_DOCK);
			case "SAND_FINISH": return new Definition(QuestHelperQuest.THE_HAND_IN_THE_SAND, "Give Zavistic the final evidence", "Wizards’ Guild bell, Yanille",
				"Ring the bell and hand over the wizard’s head.", SandProgress.BELL);
			case "SUN_START": return new Definition(QuestHelperQuest.CHILDREN_OF_THE_SUN, "Meet the Varlamorian delegation", "Varrock Square",
				"Meet the Varlamorian delegation.", new WorldPoint(3225, 3426, 0));
			case "SUN_FOLLOW": return new Definition(QuestHelperQuest.CHILDREN_OF_THE_SUN, "Follow the suspicious guard", "Varrock",
				"Follow the suspicious guard.", new WorldPoint(3225, 3426, 0));
			case "SUN_REPORT": return new Definition(QuestHelperQuest.CHILDREN_OF_THE_SUN, "Report the suspicious house", "Varrock Square",
				"Report the suspicious house.", new WorldPoint(3211, 3437, 0));
			case "SUN_MARK": return new Definition(QuestHelperQuest.CHILDREN_OF_THE_SUN, "Mark the four disguised guards", "Varrock Square",
				"Mark the four disguised guards.", new WorldPoint(3211, 3437, 0));
			case "SUN_FINISH": return new Definition(QuestHelperQuest.CHILDREN_OF_THE_SUN, "Report to Tobyn at the castle", "Varrock Castle",
				"Report to Tobyn at the castle.", new WorldPoint(3212, 3474, 0));
			case "SHAD_START": return new Definition(QuestHelperQuest.SHADOWS_OF_CUSTODIA, "Read the missing persons notice", "Auburnvale",
				"Read the missing persons notice.", new WorldPoint(1396, 3356, 0));
			case "SHAD_LOCALS": return new Definition(QuestHelperQuest.SHADOWS_OF_CUSTODIA, "Interview the locals and the parents", "Auburnvale",
				"Interview the locals and the parents.", new WorldPoint(1394, 3354, 0));
			case "SHAD_TRAIL": return new Definition(QuestHelperQuest.SHADOWS_OF_CUSTODIA, "Recover the scrap by the river", "Custodia Pass",
				"Recover the scrap by the river.", new WorldPoint(1347, 3354, 0));
			case "SHAD_BOY": return new Definition(QuestHelperQuest.SHADOWS_OF_CUSTODIA, "Find the injured boy in the cave", "Custodia Pass",
				"Find the injured boy in the cave.", new WorldPoint(1295, 3373, 0));
			case "SHAD_WALL": return new Definition(QuestHelperQuest.SHADOWS_OF_CUSTODIA, "Reinforce the wall and supply the captain", "Auburnvale",
				"Reinforce the wall and supply the captain.", new WorldPoint(1378, 3358, 0));
			case "SHAD_ETZ": return new Definition(QuestHelperQuest.SHADOWS_OF_CUSTODIA, "Speak to Etz upstairs", "Auburnvale",
				"Speak to Etz upstairs.", new WorldPoint(1381, 3360, 0));
			case "SHAD_FIGHT": return new Definition(QuestHelperQuest.SHADOWS_OF_CUSTODIA, "Defeat the creatures and save Antos", "Custodia Pass",
				"Defeat the creatures and save Antos.", new WorldPoint(1295, 3373, 0));
			case "SHAD_FINISH": return new Definition(QuestHelperQuest.SHADOWS_OF_CUSTODIA, "Report to Captain Ariadna", "Auburnvale",
				"Report to Captain Ariadna.", new WorldPoint(1368, 3343, 0));
			case "SHILO_START": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Meet Mosol Rei", "Shilo Village gate",
				"Ask Mosol Rei about the undead and take the wampum belt.", new WorldPoint(2884, 2951, 0));
			case "SHILO_BELT": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Show Trufitus the wampum belt", "Tai Bwo Wannai",
				"Show the wampum belt to Trufitus and offer to investigate.", new WorldPoint(2809, 3085, 0));
			case "SHILO_FISSURE": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Open Ah Za Rhoon", "Ah Za Rhoon entrance",
				"Expose the fissure, add the light and attach the rope.", new WorldPoint(2922, 3000, 0));
			case "SHILO_SCROLLS": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Recover the scrolls and Zadimus", "Ah Za Rhoon entrance",
				"Use the guide to recover both scrolls and Zadimus's corpse.", new WorldPoint(2922, 3000, 0));
			case "SHILO_BURY": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Bury Zadimus", "Tai Bwo Wannai",
				"Bury Zadimus and recover the bone shard.", new WorldPoint(2795, 3089, 0));
			case "SHILO_CAIRN": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Investigate the Cairn Isle tomb", "Cairn Isle",
				"Read the scrolls, recover the pommel and assemble the Beads of the Dead.", new WorldPoint(2762, 2990, 0));
			case "SHILO_DOOR": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Open Rashiliyia's tomb", "Rashiliyia's tomb entrance",
				"Wear the Beads of the Dead and use the bone key to enter.", new WorldPoint(2916, 3091, 0));
			case "SHILO_OFFERING": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Make the bone offering", "Rashiliyia's tomb entrance",
				"Inside the tomb, use three bones on the inner door.", new WorldPoint(2916, 3091, 0));
			case "SHILO_FIGHT": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Defeat Nazastarool", "Rashiliyia's tomb entrance",
				"Defeat all three forms and collect Rashiliyia's corpse.", new WorldPoint(2916, 3091, 0));
			case "SHILO_FINISH": return new Definition(QuestHelperQuest.SHILO_VILLAGE, "Lay Rashiliyia to rest", "Cairn Isle",
				"Use Rashiliyia's corpse on the Cairn Isle dolmen to open Shilo Village.", new WorldPoint(2762, 2990, 0));
			case "SONG_START": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Speak to Edmond", "North-west East Ardougne",
				"Ask Edmond about the king and the missing villagers.", new WorldPoint(2566, 3337, 0));
			case "SONG_KING": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Question King Lathas", "Ardougne Castle",
				"Speak to Lathas upstairs. Remove the full Mourner disguise first.", new WorldPoint(2572, 3296, 0));
			case "SONG_PLAN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Return to Edmond", "North-west East Ardougne",
				"Tell Edmond what happened and agree to obtain a knight disguise.", new WorldPoint(2566, 3337, 0));
			case "SONG_DISGUISE": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Make the Ardougne knight disguise", "Alrena's house",
				"Redye the steel full helm. Give Alrena purple dye and silk for the tabard, then fit it to the steel platebody.", new WorldPoint(2574, 3334, 0));
			case "SONG_PRISON": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Speak to Elena in the castle prison", "Ardougne Castle",
				"Wear the knight helm, platebody and suitable platelegs. Speak to Elena through her cell door.", new WorldPoint(2572, 3296, 0));
			case "SONG_LIQUID": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Collect the clear liquid", "Elena's house, East Ardougne",
				"Search Elena's cabinet and collect the thick clear liquid.", new WorldPoint(2590, 3338, 0));
			case "SONG_RESCUE": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Use the liquid to free Elena", "Ardougne Castle",
				"Return to Elena in the prison with the clear liquid.", new WorldPoint(2572, 3296, 0));
			case "SONG_REPORT": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Tell Edmond that Elena is free", "North-west East Ardougne",
				"Return to Edmond in his garden.", new WorldPoint(2566, 3337, 0));
			case "SONG_HIDEOUT": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Find Elena in the Rehnison hideout", "West Ardougne",
				"Search the Rehnison bed to enter the hideout. Speak to Elena about the uprising.", new WorldPoint(2533, 3333, 0));
			case "SONG_WEST": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Gather support in West Ardougne", "West Ardougne",
				"Wear the Mourner disguise where needed. Use a tinderbox at each grain store and speak to the nearby villagers.", new WorldPoint(2533, 3333, 0));
			case "SONG_EAST": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Gather support in East Ardougne", "East Ardougne market",
				"Use the guide to speak to the remaining merchants, townspeople and Orbon.", new WorldPoint(2661, 3305, 0));
			case "SONG_UPRISING": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Start the uprising against the Mourners", "Rehnison hideout",
				"Gear up, enter the hideout and speak to Elena to start the fight.", new WorldPoint(2533, 3333, 0));
			case "SONG_BASEMENT": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Fight through the Mourner basement", "Mourner headquarters",
				"Continue the West Ardougne fight in the basement. Re-enter through Elena if you leave.", new WorldPoint(2551, 3320, 0));
			case "SONG_KNIGHTS": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Fight the Ardougne knights", "East Ardougne battle",
				"Continue the uprising in East Ardougne and the castle.", new WorldPoint(2572, 3296, 0));
			case "SONG_CONFRONT": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Confront King Lathas", "Rehnison hideout",
				"Follow the cutscene or speak to Elena in the hideout if you have left the instance.", new WorldPoint(2533, 3333, 0));
			case "SONG_LLETYA": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Meet Arianwyn and the elves", "Lletya",
				"Talk to Arianwyn, Ysgawyn and Elena, then return to Arianwyn for the next lead.", new WorldPoint(2354, 3170, 0));
			case "SONG_FALLS": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Meet Arianwyn at Baxtorian Falls", "Baxtorian Falls raft",
				"Bring a rope and the six pillar offerings. Enter the Waterfall Dungeon and get the key from the crate if needed.", new WorldPoint(2509, 3494, 0));
			case "SONG_PILLARS": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Solve Baxtorian's six pillars", "Waterfall Dungeon throne room",
				"Read the book, inspect the clues and place the six offerings in the arrangement for your character.", new WorldPoint(2605, 9915, 0));
			case "SONG_BAX": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Speak to Baxtorian", "Waterfall Dungeon throne room",
				"Speak to Baxtorian after completing the pillars.", new WorldPoint(2605, 9915, 0));
			case "SONG_PLANT": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Plant cadantine for Elena", "Lletya herb patch",
				"Speak to Arianwyn and Elena, then plant cadantine. Continue looking for the elders while the herb grows.", new WorldPoint(2322, 3152, 0));
			case "SONG_AMLODD": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Find Lord Amlodd", "Lletya and the Enchanted Valley",
				"Get Baxtorian’s seed and ask Eluned to enchant it. Rub the seed, then ask the Mysterious Figure to return you to Lletya.", new WorldPoint(2352, 3170, 0));
			case "SONG_TRAHAEARN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Find Lady Trahaearn", "Western Underground Pass entrance",
				"Bring a pickaxe to clear the wall and a hammer and runite bar to repair the exoskeleton.", new WorldPoint(2314, 3217, 0));
			case "SONG_ELDER_HERB": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Ask Elena for elder cadantine", "Lletya herb patch",
				"When the herb is ready, speak to Elena for elder cadantine.", new WorldPoint(2324, 3152, 0));
			case "SONG_POTION": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Make the inversion potion", "Lletya",
				"Get the old crystal from Arianwyn, grind it, then combine the dust and unfinished elder cadantine potion.", new WorldPoint(2354, 3170, 0));
			case "SONG_LIBRARY": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Enter the Grand Library", "Lletya",
				"Give Arianwyn the potion, then ask Amlodd to take you into the library.", new WorldPoint(2352, 3182, 0));
			case "SONG_FORGOTTEN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Touch the Seal of the Forgotten", "Grand Library",
				"Follow the guide to the first seal and listen to its memory.", new WorldPoint(2623, 6135, 1));
			case "SONG_ITHELL": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Complete the Ithell seal", "Grand Library",
				"Follow the mirror route to open the Ithell seal, then touch it and listen to the memory.", new WorldPoint(2676, 6102, 1));
			case "SONG_CADARN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Complete the Cadarn seal", "Grand Library",
				"Solve the Cadarn light layout and listen to its memory.", new WorldPoint(2623, 6097, 0));
			case "SONG_CRWYS": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Complete the Crwys seal", "Grand Library",
				"Solve the Crwys light layout and listen to its memory.", new WorldPoint(2576, 6172, 1));
			case "SONG_AMLODD_SEAL": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Complete the Amlodd seal", "Grand Library",
				"Solve the Amlodd light layout and listen to its memory.", new WorldPoint(2614, 6158, 0));
			case "SONG_MEILYR": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Complete the Meilyr seal", "Grand Library",
				"Solve the Meilyr light layout and listen to its memory.", new WorldPoint(2581, 6163, 2));
			case "SONG_HEFIN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Complete the Hefin seal", "Grand Library",
				"Solve the Hefin light layout and listen to its memory.", new WorldPoint(2562, 6130, 2));
			case "SONG_TRAHAEARN_SEAL": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Complete the Trahaearn seal", "Grand Library",
				"Solve the Trahaearn light layout and listen to its memory.", new WorldPoint(2646, 6144, 2));
			case "SONG_IORWERTH": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Complete the Iorwerth seal", "Grand Library",
				"Solve the Iorwerth light layout and listen to its memory.", new WorldPoint(2651, 6167, 1));
			case "SONG_LIBRARY_RETURN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Report what the library revealed", "Lletya",
				"Leave the library and speak to Arianwyn and Baxtorian.", new WorldPoint(2354, 3170, 0));
			case "SONG_ELDER_LEADS": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Ask where to find Hefin and Crwys", "Lletya",
				"Ask Baxtorian for both leads before leaving.", new WorldPoint(2352, 3170, 0));
			case "SONG_FIND_HEFIN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Find Lady Hefin", "Southern Isafdar",
				"Follow the guide across the stepping stones to Lady Hefin.", new WorldPoint(2276, 3094, 0));
			case "SONG_FIND_CRWYS": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Find Lord Crwys", "Western Isafdar",
				"Bring an axe to reveal Lord Crwys and speak to him.", new WorldPoint(2176, 3211, 0));
			case "SONG_ELDER_REPORT": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Report to Baxtorian after finding the elders", "Lletya",
				"Speak to Baxtorian before recovering the orb.", new WorldPoint(2352, 3170, 0));
			case "SONG_ORB": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Recover the orb from Iorwerth's cave", "Iorwerth camp cave",
				"Defeat the guards, then open the chest for the orb.", new WorldPoint(2202, 3263, 0));
			case "SONG_ORB_RETURN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Bring the orb to Baxtorian", "Lletya",
				"Return to Baxtorian, then speak to Elena.", new WorldPoint(2352, 3170, 0));
			case "SONG_TRAIL": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Track Ysgawyn", "Isafdar trail",
				"Inspect the mushrooms and follow the remaining trail to Ysgawyn.", new WorldPoint(2302, 3195, 0));
			case "SONG_CHILDREN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Find the children in Lletya", "Lletya entrance",
				"Follow the guide into the attacked village and search for both children.", new WorldPoint(2330, 3171, 0));
			case "SONG_VILLAGE": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Defend Lletya", "Lletya entrance",
				"Continue the fight and defeat Arianwyn when he appears.", new WorldPoint(2330, 3171, 0));
			case "SONG_ITHELL_CLUE": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Ask Baxtorian about Ithell and Meilyr", "Damaged Lletya",
				"Speak to Baxtorian and learn both clues.", new WorldPoint(2330, 3171, 0));
			case "SONG_SYMBOLS": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Find Ithell's symbols", "Damaged Lletya",
				"Use the guide to inspect each of the five symbols around the village.", new WorldPoint(2330, 3171, 0));
			case "SONG_STATUE": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Build Ithell's statue", "Damaged Lletya",
				"Bring eight limestone bricks, a hammer and a saw to build the statue. Speak to Ithell afterwards.", new WorldPoint(2330, 3171, 0));
			case "SONG_ITHELL_TALK": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Speak to Lady Ithell", "Damaged Lletya",
				"Speak to Lady Ithell at the finished statue.", new WorldPoint(2330, 3171, 0));
			case "SONG_DIG_TYRAS": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Dig for Meilyr near Port Tyras", "Isafdar swamp",
				"Use a spade at the guide's marked spot near the swamp.", new WorldPoint(2225, 3133, 0));
			case "SONG_DIG_ZUL": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Dig for Meilyr near Zul-Andra", "Zul-Andra",
				"Dig at the marked spot near the STASH unit.", new WorldPoint(2203, 3061, 0));
			case "SONG_DIG_PRIF": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Dig for Meilyr at the south gate", "Prifddinas south gate",
				"Use your spade outside the south gate.", new WorldPoint(2240, 3269, 0));
			case "SONG_MEILYR_FINISH": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Find Lady Meilyr outside the pass", "Western Underground Pass entrance",
				"Remove equipped items and spin at the marked spot, then speak to Lady Meilyr.", new WorldPoint(2309, 3215, 0));
			case "SONG_CAMP": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Meet Baxtorian in the dwarven camp", "Western Underground Pass entrance",
				"Enter the pass from Isafdar and follow the guide to the dwarves. Prepare for combat.", new WorldPoint(2314, 3217, 0));
			case "SONG_EXPLOSIVES": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Collect the explosive potions", "Dwarven camp",
				"Speak to Elena and leave an inventory slot for the potions.", new WorldPoint(2452, 6091, 0));
			case "SONG_HOLES": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Fill the remaining holes", "Dwarven camp",
				"Follow the guide to use the explosive potions on the unfilled holes.", new WorldPoint(2457, 6109, 0));
			case "SONG_DEFEND": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Defend the dwarven camp", "Dwarven camp",
				"Report to Baxtorian, then defend the camp from the attackers.", new WorldPoint(2444, 6092, 0));
			case "SONG_ESSYLLT": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Defeat Essyllt", "Dwarven camp",
				"Bring combat supplies and restores. Follow the guide to handle Essyllt's attacks.", new WorldPoint(2442, 6094, 0));
			case "SONG_SEREN_PREP": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Prepare for the Fragment of Seren", "Dwarven camp",
				"Bring a magic setup, enough healing for the final special attack, and a way to leave and resupply.", new WorldPoint(2444, 6092, 0));
			case "SONG_SEREN": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Defeat the Fragment of Seren", "Temple of Light",
				"Use magic for damage. Follow the guide for the fragments, healing whirlwinds and high-damage special attack.", new WorldPoint(2314, 3217, 0));
			case "SONG_FINISH": return new Definition(QuestHelperQuest.SONG_OF_THE_ELVES, "Report to Baxtorian", "Prifddinas south gate",
				"Speak to Baxtorian outside the city to unlock Prifddinas and claim the quest rewards.", new WorldPoint(2241, 3266, 0));
			case "SEARCH_START": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Ask Vanstrom about the Myreque", "Canifis pub",
				"Offer to deliver weapons to the Myreque.", new WorldPoint(3503, 3477, 0));
			case "SEARCH_CYREG": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Arrange passage with Cyreg", "Eastern Mort’ton",
				"Bring the full steel weapon delivery, a charged druid pouch and the bridge supplies.", new WorldPoint(3522, 3284, 0));
			case "SEARCH_BOAT": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Take the swamp boat", "Eastern Mort’ton",
				"Board the boat to the Hollows.", new WorldPoint(3524, 3285, 0));
			case "SEARCH_BRIDGE": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Repair and cross the rope bridge", "The Hollows bridge",
				"Repair each remaining section with one plank and 75 steel nails.", new WorldPoint(3502, 3426, 0));
			case "SEARCH_CURPILE": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Answer Curpile Fyod’s questions", "The Hollows",
				"Talk to Curpile and answer his questions before entering the hollow tree.", new WorldPoint(3508, 3440, 0));
			case "SEARCH_INTRO": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Meet Veliaf", "Myreque hideout",
				"Enter the cave off the Myreque tunnels and talk to Veliaf.", new WorldPoint(3506, 9837, 0));
			case "SEARCH_CREW": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Meet the Myreque members", "Myreque hideout",
				"Talk to the members you have yet to meet.", new WorldPoint(3506, 9837, 0));
			case "SEARCH_WEAPONS": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Deliver the steel weapons", "Myreque hideout",
				"Give Veliaf the six weapons and prepare for the Skeleton Hellhound.", new WorldPoint(3506, 9837, 0));
			case "SEARCH_FIGHT": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Defeat the Skeleton Hellhound", "Myreque hideout",
				"Fight the hellhound. Use the chair as a safespot if ranging or casting.", new WorldPoint(3506, 9837, 0));
			case "SEARCH_EXIT": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Ask Veliaf about the exit", "Myreque hideout",
				"Learn how to reach Canifis from the tunnels.", new WorldPoint(3506, 9837, 0));
			case "SEARCH_WALL": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Open the shortcut to Canifis", "Myreque tunnels",
				"Use the tunnel wall passage and climb the ladder to Canifis.", new WorldPoint(3477, 9846, 0));
			case "SEARCH_FINISH": return new Definition(QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE, "Report to the stranger", "Canifis pub",
				"Speak to the stranger where you met Vanstrom to finish the quest.", new WorldPoint(3503, 3477, 0));
			case "SIN_START": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Meet Veliaf in Slepe", "Slepe church",
				"Talk to Veliaf outside the church.", new WorldPoint(3729, 3318, 0));
			case "SIN_HAMELN": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Ask Hameln about the town", "Slepe church",
				"Speak to Hameln and find out what has been happening.", new WorldPoint(3736, 3316, 0));
			case "SIN_CARL": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Investigate Carl and the barrel", "Slepe inn",
				"Talk to Carl and inspect the barrel behind the inn.", new WorldPoint(3749, 3291, 0));
			case "SIN_TAIL": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Follow Carl to the crypt", "Slepe",
				"Stay far enough behind Carl while following him to the crypt.", new WorldPoint(3714, 3328, 0));
			case "SIN_KROY": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Defeat Kroy and destroy the equipment", "Slepe crypt",
				"Enter the crypt, defeat Kroy and destroy both tables.", new WorldPoint(3728, 3301, 0));
			case "SIN_SLEPE_REPORT": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Report to Veliaf in Slepe", "Slepe church",
				"Return to Veliaf after destroying Kroy’s equipment.", new WorldPoint(3729, 3318, 0));
			case "SIN_PATER": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Speak to Veliaf in Paterdomus", "Paterdomus",
				"Enter through the east trapdoor and talk to Veliaf.", new WorldPoint(3422, 3485, 0));
			case "SIN_MEETING": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Attend the meeting with Ivan", "Canifis",
				"Meet Ivan and listen to the meeting.", new WorldPoint(3548, 3516, 0));
			case "SIN_TREK": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Escort Ivan to Burgh de Rott", "East of Paterdomus",
				"Talk to Ivan and follow the guide for each trek encounter. Bring the Ivandis flail.", new WorldPoint(3444, 3485, 0));
			case "SIN_IVAN": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Report to Ivan after the trek", "Burgh de Rott entrance",
				"Speak to Ivan again at the entrance.", new WorldPoint(3486, 3241, 0));
			case "SIN_BOATHOUSE": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Meet Veliaf at the boat", "Burgh de Rott dock",
				"Talk to Veliaf near the boat.", new WorldPoint(3529, 3168, 0));
			case "SIN_GRAVE_BOAT": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Sail to Icyene Graveyard", "Burgh de Rott dock",
				"Choose Icyene Graveyard when you board the boat.", new WorldPoint(3523, 3170, 0));
			case "SIN_GRAVE_REPORT": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Speak to the Myreque at the graveyard", "Icyene Graveyard",
				"Talk to Safalaan and the group, then find Vanescula by the mausoleum.", new WorldPoint(3684, 3181, 0));
			case "SIN_VANESCULA": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Speak to Vanescula", "Icyene Graveyard",
				"Talk to Vanescula beside the mausoleum.", new WorldPoint(3705, 3188, 0));
			case "SIN_PUZZLE": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Solve the mausoleum puzzle", "Icyene Graveyard",
				"Inspect the door and use the puzzle information for your current arrangement.", new WorldPoint(3704, 3190, 0));
			case "SIN_TEAM": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Convince the Myreque", "Icyene Graveyard",
				"Talk to Vanescula and persuade the remaining team members.", new WorldPoint(3694, 3185, 0));
			case "SIN_LAB": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Enter the Meiyerditch laboratory", "Northern Meiyerditch",
				"Meet Safalaan and follow him deeper into the laboratory.", new WorldPoint(3643, 3305, 0));
			case "SIN_BLOODVELD": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Deal with the mutated bloodveld", "Meiyerditch Laboratories",
				"Bring an attack style that can hit from range and follow the combat guide.", new WorldPoint(3611, 9737, 0));
			case "SIN_BOOK": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Find the second Haemalchemy volume", "Meiyerditch Laboratories",
				"Search the western bookcase and take the book to Safalaan.", new WorldPoint(3589, 9745, 0));
			case "SIN_REPORT_LAB": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Report the lab findings to Vanescula", "Icyene Graveyard",
				"Return to Vanescula by the mausoleum.", new WorldPoint(3708, 3187, 0));
			case "SIN_DISGUISE": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Get the disguise from Polmafi", "Old Man Ral’s basement",
				"Bring the three Vyrewatch pieces or enough coins to buy the missing pieces.", new WorldPoint(3605, 3215, 0));
			case "SIN_DISGUISE_REPORT": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Show the disguise to Vanescula", "Icyene Graveyard",
				"Take the three unscented pieces to Vanescula.", new WorldPoint(3708, 3187, 0));
			case "SIN_DAMIEN": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Meet Veliaf and confront Damien", "Slepe",
				"Speak to Veliaf and defeat Damien with the Ivandis flail.", new WorldPoint(3729, 3318, 0));
			case "SIN_DAMIEN_REPORT": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Report Damien’s defeat", "Icyene Graveyard",
				"Finish speaking with Veliaf, then take the result to Vanescula.", new WorldPoint(3708, 3187, 0));
			case "SIN_DARKMEYER": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Enter Darkmeyer in disguise", "Darkmeyer lower wall",
				"Wear the scented noble disguise, use the mine route and enter the crack in the outer wall.", new WorldPoint(3627, 3329, 0));
			case "SIN_DESMODUS": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Ask Desmodus for access", "Darkmeyer Arboretum",
				"Speak to Desmodus about permission to enter.", new WorldPoint(3612, 3362, 0));
			case "SIN_MORDAN": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Speak to Mordan Nikazsi", "Darkmeyer",
				"Follow Desmodus’s request and speak to Mordan.", new WorldPoint(3662, 3347, 0));
			case "SIN_MARIA": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Find Maria Gadderanks", "Darkmeyer prison",
				"Find Maria, finish the conversation and return to Desmodus.", new WorldPoint(3618, 3378, 0));
			case "SIN_ARBORETUM": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Return to Desmodus", "Darkmeyer Arboretum",
				"Report back to Desmodus and obtain access.", new WorldPoint(3612, 3362, 0));
			case "SIN_VALVES": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Read the note and restore blood flow", "Darkmeyer Arboretum",
				"Read the note on the shelves and complete the current valve puzzle.", new WorldPoint(3625, 3358, 0));
			case "SIN_LOGS": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Gather eight blisterwood logs", "Darkmeyer Arboretum",
				"Wear the disguise and use an axe to gather eight unnoted logs.", new WorldPoint(3635, 3362, 0));
			case "SIN_VERTIDA": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Take the logs to Vertida", "Old Man Ral’s basement",
				"Bring eight logs and speak to Vertida about the new flail.", new WorldPoint(3605, 3215, 0));
			case "SIN_RUBY": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Set a ruby in the blessed sickle", "Old Man Ral’s basement",
				"Take a sickle from the crate if needed and fit a cut ruby with a chisel.", new WorldPoint(3605, 3215, 0));
			case "SIN_ENCHANT": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Enchant the ruby sickle", "Current location",
				"Use Lvl-3 Enchant or a ruby enchantment tablet.", null);
			case "SIN_CARVE": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Make the blisterwood sickle", "Old Man Ral’s basement",
				"Combine the enchanted ruby sickle and a blisterwood log with a knife.", new WorldPoint(3605, 3215, 0));
			case "SIN_FLAIL": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Upgrade the Ivandis flail", "Old Man Ral’s basement",
				"Combine the blisterwood sickle and Ivandis flail.", new WorldPoint(3605, 3215, 0));
			case "SIN_ARM": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Show Vanescula the flail", "Icyene Graveyard",
				"Take the new flail to Vanescula.", new WorldPoint(3708, 3187, 0));
			case "SIN_SAFALAAN": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Speak to Safalaan", "East of Ver Sinhaza",
				"Speak to Safalaan before returning to Vanescula.", new WorldPoint(3719, 3215, 0));
			case "SIN_BRIEF": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Finish the fight briefing", "Icyene Graveyard",
				"Speak to Vanescula and Veliaf. Equip the blisterwood flail before confirming.", new WorldPoint(3708, 3187, 0));
			case "SIN_VANSTROM": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Defeat Vanstrom Klause", "Castle Drakan encounter",
				"Use the blisterwood flail. Follow the fight guide and avoid the special attacks and lightning.", new WorldPoint(3707, 3188, 0));
			case "SIN_AFTERMATH": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Speak to Veliaf after the encounter", "Icyene Graveyard",
				"Finish speaking with Veliaf about what happened.", new WorldPoint(3707, 3188, 0));
			case "SIN_FINISH": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Finish with the Myreque", "Old Man Ral’s basement",
				"Return to the hideout, finish the conversation and leave room for the tome.", new WorldPoint(3605, 3215, 0));
			case "SIN_TOME": return new Definition(QuestHelperQuest.SINS_OF_THE_FATHER, "Read the Sins of the Father tome", "Inventory",
				"Each chapter grants 15,000 XP in a skill at base level 60 or higher.", null);
			case "SLICE_START": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Speak to Ur-tag or Alvijar", "Dorgesh-Kaan, north-east upstairs",
				"Ask Ur-tag or Ambassador Alvijar about the railway excavation.", new WorldPoint(2733, 5366, 1));
			case "SLICE_TEGDAK": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Collect the excavation tools", "Dorgesh-Kaan railway",
				"Take the south-west upstairs doorway and speak to Tegdak for a trowel and specimen brush.", DorgeshTransit.CITY_STATION);
			case "SLICE_TOOLS": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Recover the excavation tools", "Dorgesh-Kaan railway",
				"Ask Tegdak to replace the missing trowel or specimen brush.", DorgeshTransit.CITY_STATION);
			case "SLICE_DIG": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Excavate the remaining artefacts", "Dorgesh-Kaan railway",
				"Use the trowel on the remaining marked artefact sites.", DorgeshTransit.CITY_STATION);
			case "SLICE_CLEAN": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Clean the excavated artefacts", "Dorgesh-Kaan railway",
				"Bring the specimen brush and use the dirty artefacts on the specimen table.", DorgeshTransit.CITY_STATION);
			case "SLICE_HANDIN": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Hand the artefacts to Tegdak", "Dorgesh-Kaan railway",
				"Show Tegdak the remaining cleaned artefacts.", DorgeshTransit.CITY_STATION);
			case "SLICE_ZANIK": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Rejoin Zanik at the excavations", "Dorgesh-Kaan railway",
				"Ask Zanik to follow you from the railway tracks.", DorgeshTransit.CITY_STATION);
			case "SLICE_SCRIBE": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Take Zanik to the scribe", "North Dorgesh-Kaan upstairs",
				"Bring Zanik to the Goblin Scribe to identify the mace.", new WorldPoint(2716, 5369, 1));
			case "SLICE_OLDAK": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Ask Oldak to teleport you and Zanik", "North-west Dorgesh-Kaan",
				"Speak to Oldak with Zanik and take his teleport to Goblin Village.", new WorldPoint(2704, 5365, 0));
			case "SLICE_GENERALS": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Take Zanik to the goblin generals", "Goblin Village",
				"Talk to General Wartface and General Bentnoze with Zanik.", SliceProgress.GOBLIN_VILLAGE);
			case "SLICE_COVER": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Reach the tower under cover", "Goblin Village",
				"Use the buildings to avoid the ranged attacks and climb the tower ladder.", SliceProgress.GOBLIN_VILLAGE);
			case "SLICE_SNIPERS": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Defeat the mage and archer", "Goblin Village tower",
				"Use Ranged or Magic against the two H.A.M. enemies in the tower.", SliceProgress.GOBLIN_VILLAGE);
			case "SLICE_MACE": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Collect the ancient mace", "Goblin Village",
				"Report back to the goblin generals and take the ancient mace.", SliceProgress.GOBLIN_VILLAGE);
			case "SLICE_MACE_RECOVERY": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Replace the ancient mace", "Goblin Village",
				"If you lost the mace, ask the goblin generals for a replacement and bring 1,000 coins.", SliceProgress.GOBLIN_VILLAGE);
			case "SLICE_SERGEANTS": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Meet the goblin sergeants", "Lumbridge Swamp",
				"Bring the ancient mace, a lit light source, food and rope if the cave entrance needs it.", new WorldPoint(3170, 3170, 0));
			case "SLICE_RECHARGE": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Recharge special attack energy", "Waiting for special attack",
				"Wait for 100% special attack energy before going down to Sigmund.", null);
			case "SLICE_SWAMP": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Enter the swamp caves", "Lumbridge Swamp",
				"Use the roped entrance and take the nearby ladder to the H.A.M. tunnel.", SliceProgress.SWAMP_ENTRANCE);
			case "SLICE_STEALTH": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Get past the guards with the sergeants", "H.A.M. tunnel",
				"Follow the hiding and lure steps. Climb down after a sergeant engages the guard by the ladder.", SliceProgress.SWAMP_ENTRANCE);
			case "SLICE_BREAK_PRAYER": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Break Sigmund’s protection prayer", "H.A.M. tunnel",
				"Wait for Sigmund’s protection prayer, then hit him with the ancient mace’s special attack.", SliceProgress.SWAMP_ENTRANCE);
			case "SLICE_FIGHT": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Defeat Sigmund", "H.A.M. tunnel",
				"Finish the fight after the ancient mace has removed Sigmund’s protection prayers.", SliceProgress.SWAMP_ENTRANCE);
			case "SLICE_FINISH": return new Definition(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, "Untie Zanik and open the railway", "H.A.M. tunnel",
				"Untie Zanik after defeating Sigmund and finish the railway opening scene.", SliceProgress.SWAMP_ENTRANCE);
			default: throw unknown(name);
		}
	}

	private static Definition soulAndTowerDefinitions(String name)
	{
		switch (name)
		{
			case "SOUL_START": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Speak to Launa", "Tolna’s rift",
				"Speak to Launa near the rift east of Varrock.", new WorldPoint(3307, 3454, 0));
			case "SOUL_ROPE": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Secure a rope to the rift", "Tolna’s rift",
				"Attach a rope to the rift entrance.", new WorldPoint(3310, 3452, 0));
			case "SOUL_ENTER": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Enter Tolna’s rift", "Tolna’s rift",
				"Climb into the rift with food and suitable combat equipment.", new WorldPoint(3310, 3452, 0));
			case "SOUL_ANGER": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Clear the Anger room", "Tolna’s rift",
				"Use a spear against bears, a battleaxe against goblins, a sword against unicorns and a mace against rats.", new WorldPoint(3027, 5232, 0));
			case "SOUL_FEAR": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Clear the Fear room", "Tolna’s rift",
				"Search the dark holes and defeat the Fear Reapers that emerge.", new WorldPoint(3058, 5230, 0));
			case "SOUL_CONFUSION": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Clear the Confusion room", "Tolna’s rift",
				"Find and defeat the real Confusion Beast until the exit remains.", new WorldPoint(3055, 5199, 0));
			case "SOUL_HOPELESS": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Clear the Hopelessness room", "Tolna’s rift",
				"Defeat each Hopeless Creature through all three forms.", new WorldPoint(3087, 5198, 0));
			case "SOUL_TOLNA": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Defeat Tolna’s three heads", "Tolna’s chamber",
				"Pass through the final exit and defeat each of Tolna’s three heads.", new WorldPoint(2984, 5212, 1));
			case "SOUL_RESCUE": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Speak to Tolna inside the rift", "Tolna’s chamber",
				"Speak to Tolna after defeating all three heads.", new WorldPoint(2984, 5212, 1));
			case "SOUL_FINISH": return new Definition(QuestHelperQuest.A_SOULS_BANE, "Speak to Tolna outside the rift", "Tolna’s rift",
				"Finish the conversation with Tolna at the surface.", new WorldPoint(3307, 3454, 0));
			case "TOL_START": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Speak to Effigy", "Tower of Life",
				"Speak to Effigy outside the tower.", new WorldPoint(2637, 3218, 0));
			case "TOL_FOREMAN": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Speak to Bonafido", "Tower of Life",
				"Ask Bonafido why the builders stopped working.", new WorldPoint(2651, 3228, 0));
			case "TOL_HAT": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Get the builder’s hard hat", "Tower of Life",
				"Answer Black-eye’s building questions for the hard hat.", new WorldPoint(2645, 3225, 0));
			case "TOL_SHIRT": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Get the builder’s shirt", "Tower of Life",
				"Give The Guns a beer and obtain the builder’s shirt.", new WorldPoint(2643, 3226, 0));
			case "TOL_TROUSERS": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Get the builder’s trousers", "Tower of Life",
				"Talk to Gummy about the trousers and search the marked plant when instructed.", new WorldPoint(2647, 3228, 0));
			case "TOL_BOOTS": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Get the builder’s boots", "Tower of Life",
				"Ask No fingers about his boots, then pickpocket him for the pair.", new WorldPoint(2645, 3224, 0));
			case "TOL_DISGUISE": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Show Bonafido your outfit", "Tower of Life",
				"Wear all four pieces and answer Bonafido’s questions.", new WorldPoint(2651, 3228, 0));
			case "TOL_ENTER": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Enter the tower", "Tower of Life",
				"Go through the tower door after Bonafido lets you pass.", new WorldPoint(2649, 3225, 0));
			case "TOL_PRESSURE_PARTS": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Gather pressure machine parts", "Tower ground floor",
				"Search the ground-floor crates for three metal sheets, four coloured balls and four valve wheels.", new WorldPoint(2644, 3218, 0));
			case "TOL_PRESSURE_BUILD": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Build the pressure machine", "Tower first floor",
				"Use the pressure machine with its parts and a hammer.", new WorldPoint(2649, 3223, 1));
			case "TOL_PRESSURE_FIX": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Calibrate the pressure machine", "Tower first floor",
				"Use the native guide to set the pressure controls.", new WorldPoint(2649, 3223, 1));
			case "TOL_PIPE_PARTS": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Gather pipe machine parts", "Tower ground floor",
				"Search the ground-floor crates for four pipes, five rings and six rivets.", new WorldPoint(2651, 3222, 0));
			case "TOL_PIPE_BUILD": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Build the pipe machine", "Tower second floor",
				"Use the machine with the pipes, rings and rivets.", new WorldPoint(2650, 3214, 2));
			case "TOL_PIPE_FIX": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Solve the pipe puzzle", "Tower second floor",
				"Follow the guide to connect the machine’s pipes.", new WorldPoint(2650, 3214, 2));
			case "TOL_CAGE_PARTS": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Gather cage materials", "Tower ground floor",
				"Take five metal bars and four binding fluid from the ground-floor crates.", new WorldPoint(2650, 3213, 0));
			case "TOL_CAGE_BUILD": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Build the cage", "Tower top floor",
				"Use the cage with the metal bars and binding fluid.", new WorldPoint(2649, 3218, 3));
			case "TOL_CAGE_FIX": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Solve the cage puzzle", "Tower top floor",
				"Follow the guide to connect the cage bars.", new WorldPoint(2649, 3218, 3));
			case "TOL_REPORT": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Tell Effigy about the repairs", "Tower of Life",
				"Report the completed machines to Effigy.", new WorldPoint(2637, 3218, 0));
			case "TOL_FOLLOW": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Follow the alchemists upstairs", "Tower top floor",
				"Follow the alchemists to the top floor and see what the machines have created.", new WorldPoint(2649, 3218, 3));
			case "TOL_CONFRONT": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Confront Effigy outside", "Tower of Life",
				"Go back downstairs and confront Effigy about the Homunculus.", new WorldPoint(2637, 3218, 0));
			case "TOL_HOMUNCULUS": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Help the Homunculus", "Tower top floor",
				"Talk to the Homunculus and answer its questions using the guide.", new WorldPoint(2649, 3218, 3));
			case "TOL_SCARE": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Return outside to the alchemists", "Tower of Life",
				"Return to the alchemists and let the Homunculus confront them.", new WorldPoint(2637, 3218, 0));
			case "TOL_FINISH": return new Definition(QuestHelperQuest.TOWER_OF_LIFE, "Speak to the Homunculus in the basement", "Tower basement",
				"Enter the trapdoor and speak to the Homunculus to finish.", new WorldPoint(3040, 4400, 0));
			default: throw unknown(name);
		}
	}

	private static Definition brainRobberyDefinitions(String name)
	{
		switch (name)
		{
			case "BRA_PASSAGE": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Take Bill Teach’s ship to Mos Le’Harmless", "Port Phasmatys docks",
				"Speak to Bill Teach on the Adventurous and travel to Mos Le’Harmless.", new WorldPoint(3714, 3497, 1));
			case "BRA_START": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Speak to Brother Tranquillity", "Mos Le’Harmless harbour",
				"Speak to Brother Tranquillity and agree to help the monks on Harmony Island.", new WorldPoint(3681, 2963, 0));
			case "BRA_TUNNEL": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Enter the passage under Harmony", "Harmony Island",
				"Move the Saradomin statue and enter the passage. Equip diving gear or the medallion of the deep and dismiss any follower before diving.", new WorldPoint(3795, 2844, 0));
			case "BRA_STAIRS": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Repair the underwater stairs", "Harmony underwater tunnel",
				"Repair the stairs with four normal planks, nails and a hammer.", new WorldPoint(3829, 9254, 1));
			case "BRA_SPY": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Look through the peephole", "Harmony monastery secret room",
				"Climb out of the water using the repaired stairs, then use the secret ladder and spyhole.", new WorldPoint(3817, 2844, 0));
			case "BRA_REPORT": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Report what you saw", "Harmony windmill",
				"Return through the tunnel and speak to Brother Tranquillity.", new WorldPoint(3787, 2825, 0));
			case "BRA_BOOK": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Find the prayer book", "Edgeville Monastery",
				"Search the south-west ground-floor bookcase for the prayer book.", new WorldPoint(3049, 3484, 0));
			case "BRA_READ": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Read the prayer book", "Inventory",
				"Read the prayer book before returning to Harmony.", null);
			case "BRA_BOOK_RETURN": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Return to Harmony with the prayer book", "Mos Le’Harmless harbour",
				"Speak to Brother Tranquillity to reach Harmony Island again.", new WorldPoint(3681, 2963, 0));
			case "BRA_PRAY": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Recite the prayer for the monks", "Harmony windmill",
				"Equip a holy symbol and recite from the prayer book with base Prayer 50.", new WorldPoint(3787, 2825, 0));
			case "BRA_CURE_REPORT": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Talk to Brother Tranquillity after the prayer", "Harmony windmill",
				"Ask Brother Tranquillity about getting help for the monks.", new WorldPoint(3787, 2825, 0));
			case "BRA_DOCTOR": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Speak to Dr Fenkenstrain", "Fenkenstrain’s castle upstairs",
				"Speak to Dr Fenkenstrain about transporting him to Harmony.", new WorldPoint(3548, 3554, 2));
			case "BRA_RUFUS": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Get a shipping order from Rufus", "Canifis",
				"Equip the ring of charos and ask Rufus about the meat shipment.", new WorldPoint(3507, 3494, 0));
			case "BRA_CATS": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Prepare the remaining wooden cats", "Supply sourcing",
				"Bring ten wooden cats in total for Rufus’s crate.", null);
			case "BRA_WALLS": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Assemble the crate walls", "Fenkenstrain’s castle upstairs",
				"Use the crate parts to assemble the crate.", new WorldPoint(3550, 3554, 2));
			case "BRA_BOTTOM": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Add a base to the shipping crate", "Fenkenstrain’s castle upstairs",
				"Use normal planks and nails to add a bottom to the crate.", new WorldPoint(3550, 3554, 2));
			case "BRA_FILL": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Put ten wooden cats in the crate", "Fenkenstrain’s castle upstairs",
				"Fill the crate with the ten wooden cats for Rufus’s inspection.", new WorldPoint(3550, 3554, 2));
			case "BRA_WHISTLE": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Call Rufus to inspect the crate", "Fenkenstrain’s castle upstairs",
				"Blow the wolf whistle beside the crate.", new WorldPoint(3550, 3554, 2));
			case "BRA_SHIP": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Attach the shipping order", "Fenkenstrain’s castle upstairs",
				"Use Rufus’s order on the crate after Fenkenstrain gets inside.", new WorldPoint(3550, 3554, 2));
			case "BRA_DOCTOR_RETURN": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Return to Harmony after shipping the crate", "Mos Le’Harmless harbour",
				"Ask Brother Tranquillity to take you to Harmony to meet the doctor.", new WorldPoint(3681, 2963, 0));
			case "BRA_TOOLS_LIST": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Ask Fenkenstrain which tools he needs", "Harmony windmill basement",
				"Speak to Fenkenstrain in the basement about the operation.", new WorldPoint(3785, 9225, 0));
			case "BRA_SHIP_SUPPLIES": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Collect the supplies from the wreck", "Harmony wreck",
				"Collect the fuse, keg and a tinderbox if needed from the wreck.", new WorldPoint(3791, 2873, 0));
			case "BRA_PLACE_KEG": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Place the quest keg by the church door", "Harmony monastery",
				"Place the quest keg at the barricaded monastery entrance.", new WorldPoint(3805, 2844, 0));
			case "BRA_PLACE_FUSE": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Attach the fuse", "Harmony monastery",
				"Attach the quest fuse to the keg.", new WorldPoint(3805, 2844, 0));
			case "BRA_OPEN_DOOR": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Open the barricaded church", "Harmony monastery",
				"Use the tinderbox on the fuse and follow the guide into the church.", new WorldPoint(3803, 2844, 0));
			case "BRA_SOREBONES": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Recover the missing surgical tools", "Harmony monastery",
				"Fight the Sorebones and collect the surgical tools still needed by Fenkenstrain.", new WorldPoint(3815, 2843, 0));
			case "BRA_TOOLS_HAND_IN": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Give Fenkenstrain the outstanding tools", "Harmony windmill basement",
				"Hand over the remaining clamp, tongs, bell jars, staples and hammer.", new WorldPoint(3785, 9225, 0));
			case "BRA_MONKS_REPORT": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Report the surgery to Brother Tranquillity", "Harmony windmill",
				"Speak to Brother Tranquillity after Fenkenstrain finishes helping the monks.", new WorldPoint(3787, 2825, 0));
			case "BRA_MIGOR": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Confront Mi-Gor", "Harmony monastery",
				"Enter the church and confront Mi-Gor when ready for the fight.", new WorldPoint(3815, 2844, 0));
			case "BRA_BOSS": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Defeat Barrelchest", "Harmony monastery",
				"Defeat Barrelchest and collect the broken anchor if you want it. The guide shows a ranged safespot.", new WorldPoint(3815, 2844, 0));
			case "BRA_FINISH": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Report the defeat to Brother Tranquillity", "Harmony windmill",
				"Speak to Brother Tranquillity to complete the quest and collect the lamp.", new WorldPoint(3787, 2825, 0));
			case "BRA_LAMP": return new Definition(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, "Use the blessed lamp", "Inventory",
				"Use the blessed lamp for 5,000 XP in an eligible skill.", null);
			default: throw unknown(name);
		}
	}

	private static Definition cabinFeverDefinitions(String name)
	{
		switch (name)
		{
			case "CFV_START": return new Definition(QuestHelperQuest.CABIN_FEVER, "Meet Bill Teach", "Port Phasmatys",
				"Ask Bill Teach in the Green Ghost inn to take you on as crew.", new WorldPoint(3678, 3494, 0));
			case "CFV_SAIL": return new Definition(QuestHelperQuest.CABIN_FEVER, "Board the Adventurous and set sail", "Port Phasmatys docks",
				"Board the eastern ship and speak to Bill Teach to start the voyage.", new WorldPoint(3714, 3496, 1));
			case "CFV_SABOTAGE_KIT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Collect supplies from the ship lockers", "Adventurous hull",
				"Take four ropes and a fuse from the lockers and pick up the tinderbox if needed.", new WorldPoint(1814, 4832, 0));
			case "CFV_SWING_OUT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Cross to the pirate ship", "Adventurous mast",
				"Climb the net and use a rope to cross to the enemy deck.", new WorldPoint(1817, 4830, 2));
			case "CFV_ATTACH": return new Definition(QuestHelperQuest.CABIN_FEVER, "Attach the fuse to the enemy supply barrel", "Enemy deck",
				"Use the quest fuse on the marked barrel.", new WorldPoint(1822, 4831, 1));
			case "CFV_LIGHT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Trigger the sabotage", "Enemy deck",
				"Use the tinderbox on the attached fuse.", new WorldPoint(1824, 4831, 1));
			case "CFV_SWING_BACK": return new Definition(QuestHelperQuest.CABIN_FEVER, "Cross back to the Adventurous", "Enemy mast",
				"Collect a spare rope from the enemy deck if needed, then use the mast crossing.", new WorldPoint(1822, 4835, 2));
			case "CFV_SABOTAGE_REPORT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Report the sabotage to Bill", "Adventurous deck",
				"Tell Bill Teach the enemy supply barrel is destroyed.", new WorldPoint(1815, 4834, 1));
			case "CFV_REPAIR_KIT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Collect the outstanding hull supplies", "Adventurous hull",
				"Get a hammer and enough repair planks, tacks and swamp paste for the unfinished holes.", new WorldPoint(1814, 4832, 0));
			case "CFV_PLANK_ONE": return new Definition(QuestHelperQuest.CABIN_FEVER, "Plank the first hull hole", "Adventurous hull",
				"Repair the first hole with two repair planks and ten tacks.", new WorldPoint(1817, 4834, 0));
			case "CFV_SEAL_ONE": return new Definition(QuestHelperQuest.CABIN_FEVER, "Seal the first hull hole", "Adventurous hull",
				"Waterproof the planked first hole with swamp paste.", new WorldPoint(1817, 4834, 0));
			case "CFV_PLANK_TWO": return new Definition(QuestHelperQuest.CABIN_FEVER, "Plank the second hull hole", "Adventurous hull",
				"Repair the second hole with two repair planks and ten tacks.", new WorldPoint(1817, 4832, 0));
			case "CFV_SEAL_TWO": return new Definition(QuestHelperQuest.CABIN_FEVER, "Seal the second hull hole", "Adventurous hull",
				"Waterproof the planked second hole with swamp paste.", new WorldPoint(1817, 4832, 0));
			case "CFV_PLANK_THREE": return new Definition(QuestHelperQuest.CABIN_FEVER, "Plank the third hull hole", "Adventurous hull",
				"Repair the third hole with two repair planks and ten tacks.", new WorldPoint(1817, 4830, 0));
			case "CFV_SEAL_THREE": return new Definition(QuestHelperQuest.CABIN_FEVER, "Seal the third hull hole", "Adventurous hull",
				"Waterproof the planked third hole with swamp paste.", new WorldPoint(1817, 4830, 0));
			case "CFV_REPAIR_REPORT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Report the hull repairs to Bill", "Adventurous deck",
				"Speak to Bill Teach after patching and sealing all three holes.", new WorldPoint(1815, 4834, 1));
			case "CFV_LOOT_CROSS": return new Definition(QuestHelperQuest.CABIN_FEVER, "Cross to the enemy ship for plunder", "Adventurous mast",
				"Carry enough rope for a return trip and swing across to the enemy ship.", new WorldPoint(1817, 4830, 2));
			case "CFV_LOOT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Collect the remaining plunder", "Enemy hull",
				"Search the chest, crate and barrel. Wait or switch worlds if all three containers need to respawn.", new WorldPoint(1824, 4829, 0));
			case "CFV_LOOT_RETURN": return new Definition(QuestHelperQuest.CABIN_FEVER, "Return to the Adventurous with the plunder", "Enemy mast",
				"Use a rope on the mast crossing to return to Bill’s ship.", new WorldPoint(1822, 4835, 2));
			case "CFV_DEPOSIT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Store the plunder", "Adventurous hull",
				"Deposit the plunder in the storage chest.", new WorldPoint(1815, 4824, 0));
			case "CFV_LOOT_REPORT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Tell Bill the plunder is stored", "Adventurous deck",
				"Report the delivery to Bill Teach.", new WorldPoint(1815, 4834, 1));
			case "CFV_BARREL": return new Definition(QuestHelperQuest.CABIN_FEVER, "Collect the replacement cannon barrel", "Adventurous hull",
				"Take a replacement barrel from the weapons locker.", new WorldPoint(1816, 4833, 0));
			case "CFV_RESTORE": return new Definition(QuestHelperQuest.CABIN_FEVER, "Repair the ship’s cannon", "Adventurous deck",
				"Use the replacement barrel on the cannon.", new WorldPoint(1817, 4833, 1));
			case "CFV_GUN_REPORT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Ask Bill about the first ammunition", "Adventurous deck",
				"Speak to Bill after repairing the cannon.", new WorldPoint(1815, 4834, 1));
			case "CFV_CANISTER_KIT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Collect canisters and cannon tools", "Adventurous hull",
				"Get a ramrod, canisters and fuses from the gun locker. Bring a tinderbox.", new WorldPoint(1816, 4833, 0));
			case "CFV_RESET": return new Definition(QuestHelperQuest.CABIN_FEVER, "Empty the incorrectly loaded cannon", "Adventurous deck",
				"Empty the cannon before following the guide’s loading sequence again.", new WorldPoint(1817, 4833, 1));
			case "CFV_CLEAN": return new Definition(QuestHelperQuest.CABIN_FEVER, "Clean the cannon after firing", "Adventurous deck",
				"Use the ramrod to clean the cannon before loading again.", new WorldPoint(1817, 4833, 1));
			case "CFV_CANISTER": return new Definition(QuestHelperQuest.CABIN_FEVER, "Land the canister shot", "Adventurous deck",
				"Follow the guide’s in-game loading steps and fire until a canister hits.", new WorldPoint(1817, 4833, 1));
			case "CFV_BALL_REPORT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Ask Bill about the final shots", "Adventurous deck",
				"Speak to Bill after landing the canister shot.", new WorldPoint(1815, 4834, 1));
			case "CFV_BALL_KIT": return new Definition(QuestHelperQuest.CABIN_FEVER, "Collect cannonballs and fuses", "Adventurous hull",
				"Take cannonballs and spare fuses from the gun locker.", new WorldPoint(1816, 4833, 0));
			case "CFV_FINISH": return new Definition(QuestHelperQuest.CABIN_FEVER, "Sink the enemy ship", "Adventurous deck",
				"Follow the guide’s in-game loading steps for cannonballs. Clean between shots and land three hits to finish the voyage.", new WorldPoint(1817, 4833, 1));
			default: throw unknown(name);
		}
	}

	private static Definition rumDealDefinitions(String name)
	{
		switch (name)
		{
			case "RUM_START": return new Definition(QuestHelperQuest.RUM_DEAL, "Speak to Pirate Pete and travel to Braindeath Island", "North of Port Phasmatys",
				"Speak to Pirate Pete on the dock to start the quest or return to Braindeath Island.", new WorldPoint(3680, 3537, 0));
			case "RUM_SEED": return new Definition(QuestHelperQuest.RUM_DEAL, "Get the blindweed seed", "Braindeath brewery",
				"Speak to Captain Braindeath and leave space to receive the blindweed seed.", new WorldPoint(2145, 5108, 1));
			case "RUM_RAKE": return new Definition(QuestHelperQuest.RUM_DEAL, "Clear the blindweed patch", "Braindeath Island",
				"Rake the south-eastern farming patch.", new WorldPoint(2163, 5070, 0));
			case "RUM_PLANT": return new Definition(QuestHelperQuest.RUM_DEAL, "Plant the blindweed seed", "Braindeath Island",
				"Plant the seed at current Farming 40 or higher.", new WorldPoint(2163, 5070, 0));
			case "RUM_WAIT": return new Definition(QuestHelperQuest.RUM_DEAL, "Wait for the blindweed to grow", "Braindeath Island",
				"Wait for the game to indicate the blindweed has grown. Allow about five minutes from planting.", null);
			case "RUM_HARVEST": return new Definition(QuestHelperQuest.RUM_DEAL, "Pick the grown blindweed", "Braindeath Island",
				"Harvest the grown blindweed from the patch.", new WorldPoint(2163, 5070, 0));
			case "RUM_PLANT_REPORT": return new Definition(QuestHelperQuest.RUM_DEAL, "Show Captain Braindeath the blindweed", "Braindeath brewery",
				"Bring the blindweed to Captain Braindeath.", new WorldPoint(2145, 5108, 1));
			case "RUM_ADD_PLANT": return new Definition(QuestHelperQuest.RUM_DEAL, "Add the blindweed to the hopper", "Braindeath brewery top floor",
				"Put the blindweed in the hopper.", new WorldPoint(2142, 5102, 2));
			case "RUM_WATER_REPORT": return new Definition(QuestHelperQuest.RUM_DEAL, "Get the next instruction", "Braindeath brewery",
				"Speak to Captain Braindeath about the water supply.", new WorldPoint(2145, 5108, 1));
			case "RUM_WATER": return new Definition(QuestHelperQuest.RUM_DEAL, "Collect stagnant water", "North Braindeath Island",
				"Pass the north gate and fill a bucket at the stagnant pool.", new WorldPoint(2135, 5161, 0));
			case "RUM_ADD_WATER": return new Definition(QuestHelperQuest.RUM_DEAL, "Add stagnant water to the hopper", "Braindeath brewery top floor",
				"Pour the bucket of stagnant water into the hopper.", new WorldPoint(2142, 5102, 2));
			case "RUM_SLUG_REPORT": return new Definition(QuestHelperQuest.RUM_DEAL, "Ask about the sea creatures", "Braindeath brewery",
				"Talk to Captain Braindeath to receive the fishing equipment.", new WorldPoint(2145, 5108, 1));
			case "RUM_FISH": return new Definition(QuestHelperQuest.RUM_DEAL, "Catch the remaining sea creatures", "Braindeath Island coast",
				"Fish with the fishbowl net at current Fishing 50. Fill the gap between five and the total already supplied or held.", new WorldPoint(2173, 5073, 0));
			case "RUM_SWABS": return new Definition(QuestHelperQuest.RUM_DEAL, "Collect Karamthulhus from zombie drops", "Braindeath Island",
				"Kill zombie swabs or pirates for missing Karamthulhus if you cannot fish for sluglings.", new WorldPoint(2161, 5077, 0));
			case "RUM_ADD_SLUGS": return new Definition(QuestHelperQuest.RUM_DEAL, "Add the sea creatures", "Braindeath brewery top floor",
				"Add sluglings or Karamthulhus to the pressure barrel until it contains five.", new WorldPoint(2142, 5102, 2));
			case "RUM_LEVER": return new Definition(QuestHelperQuest.RUM_DEAL, "Pull the pressure lever", "Braindeath brewery top floor",
				"Pull the lever after depositing all five sea creatures.", new WorldPoint(2141, 5103, 2));
			case "RUM_SPIRIT_REPORT": return new Definition(QuestHelperQuest.RUM_DEAL, "Ask about the shaking controls", "Braindeath brewery",
				"Speak to Captain Braindeath about the evil spirit and take the wrench.", new WorldPoint(2145, 5108, 1));
			case "RUM_BLESS": return new Definition(QuestHelperQuest.RUM_DEAL, "Have Davey bless the wrench", "Braindeath brewery",
				"Ask Davey to bless the wrench with at least 47 current Prayer points.", new WorldPoint(2132, 5100, 1));
			case "RUM_CONTROL": return new Definition(QuestHelperQuest.RUM_DEAL, "Use the holy wrench on the brewing control", "Braindeath brewery",
				"Use the holy wrench on the shaking brewing control and prepare to fight.", new WorldPoint(2144, 5101, 1));
			case "RUM_SPIRIT": return new Definition(QuestHelperQuest.RUM_DEAL, "Defeat the evil spirit", "Braindeath brewery",
				"Defeat the evil spirit beside the brewing control.", new WorldPoint(2144, 5101, 1));
			case "RUM_SPIDER_REPORT": return new Definition(QuestHelperQuest.RUM_DEAL, "Report the spirit’s defeat", "Braindeath brewery",
				"Speak to Captain Braindeath about the last ingredient.", new WorldPoint(2145, 5108, 1));
			case "RUM_SPIDER": return new Definition(QuestHelperQuest.RUM_DEAL, "Collect a fever spider carcass", "Braindeath brewery basement",
				"Take Slayer gloves or disease protection and kill a fever spider in the basement.", new WorldPoint(2139, 5105, 0));
			case "RUM_ADD_SPIDER": return new Definition(QuestHelperQuest.RUM_DEAL, "Add the fever spider carcass", "Braindeath brewery top floor",
				"Put the carcass into the hopper.", new WorldPoint(2142, 5102, 2));
			case "RUM_BREW_REPORT": return new Definition(QuestHelperQuest.RUM_DEAL, "Ask about the finished brew", "Braindeath brewery",
				"Speak to Captain Braindeath after adding the carcass.", new WorldPoint(2145, 5108, 1));
			case "RUM_TAP": return new Definition(QuestHelperQuest.RUM_DEAL, "Fill a bucket with the finished swill", "Braindeath brewery",
				"Use an empty bucket on the brewing vat’s output tap.", new WorldPoint(2142, 5093, 1));
			case "RUM_DONNIE": return new Definition(QuestHelperQuest.RUM_DEAL, "Give the swill to Captain Donnie", "Braindeath Island",
				"Give Captain Donnie the swill south of the brewery.", new WorldPoint(2152, 5078, 0));
			case "RUM_FINISH": return new Definition(QuestHelperQuest.RUM_DEAL, "Report back to Captain Braindeath", "Braindeath brewery",
				"Return to Captain Braindeath for the final report and holy wrench.", new WorldPoint(2145, 5108, 1));
			default: throw unknown(name);
		}
	}

	private static Definition piratesTreasureDefinitions(String name)
	{
		switch (name)
		{
			case "PTR_START": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Ask Redbeard Frank about his treasure", "Port Sarim",
				"Talk to Redbeard Frank on the dock and agree to bring him Karamjan rum.", new WorldPoint(3053, 3251, 0));
			case "PTR_SYNC": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Check the Pirate’s Treasure journal", "Quest journal",
				"Open Pirate’s Treasure in the quest list so the guide can recover your current crate progress.", null);
			case "PTR_SAIL": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Take the ferry to Musa Point", "Port Sarim",
				"Pay the fare or use an available free passage option to reach Musa Point.", new WorldPoint(3027, 3222, 0));
			case "PTR_BUY": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Buy Karamjan rum", "Musa Point",
				"Buy one plain Karamjan rum from Zembo.", new WorldPoint(2929, 3145, 0));
			case "PTR_JOB": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Get a job on the banana plantation", "Musa Point",
				"Ask Luthas for work packing the banana crate.", new WorldPoint(2938, 3154, 0));
			case "PTR_STASH": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Put the rum in Luthas’s crate", "Musa Point",
				"Use the plain rum on the banana crate outside Luthas’s hut.", new WorldPoint(2939, 3149, 0));
			case "PTR_BANANAS": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Collect the remaining bananas", "Musa Point plantation",
				"Pick up to ten bananas from the plantation. Use ten to fill Luthas’s crate.", new WorldPoint(2930, 3157, 0));
			case "PTR_FILL": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Fill the shipment crate", "Musa Point",
				"Fill Luthas’s crate with ten bananas after adding the rum.", new WorldPoint(2939, 3149, 0));
			case "PTR_REPORT": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Report the shipment to Luthas", "Musa Point",
				"Speak to Luthas to send the filled crate and receive 30 coins.", new WorldPoint(2938, 3154, 0));
			case "PTR_RETURN": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Take the ferry back to Port Sarim", "Musa Point",
				"Sail back after Luthas sends the shipment.", new WorldPoint(2955, 3146, 0));
			case "PTR_APRON": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Collect a white apron", "Port Sarim fish shop",
				"Pick up a white apron from Gerrant’s shop and put it on.", new WorldPoint(3016, 3229, 0));
			case "PTR_SHOP": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Recover the rum from Wydin’s crate", "Port Sarim grocery",
				"Wear the white apron, ask Wydin for work and search the banana-marked crate in the storeroom.", new WorldPoint(3009, 3207, 0));
			case "PTR_DELIVER": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Deliver the rum to Redbeard Frank", "Port Sarim",
				"Give Frank the plain Karamjan rum and take his chest key.", new WorldPoint(3053, 3251, 0));
			case "PTR_CHEST": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Open the chest at the Blue Moon Inn", "Varrock upstairs",
				"Use Frank’s key on the chest upstairs at the Blue Moon Inn.", new WorldPoint(3219, 3396, 1));
			case "PTR_READ": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Read the pirate message", "Inventory",
				"Read the message from the chest to learn where to dig.", null);
			case "PTR_FINISH": return new Definition(QuestHelperQuest.PIRATES_TREASURE, "Dig up the treasure", "Falador Park",
				"Dig in the middle of the cross. Defeat the gardener if he appears, then dig again.", new WorldPoint(2999, 3383, 0));
			default: throw unknown(name);
		}
	}

	private static Definition zogreDefinitions(String name)
	{
		switch (name)
		{
			case "ZOG_START": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Ask Grish about the attack", "Jiggig outskirts",
				"Ask Grish what happened at the ogre burial ground. Leave five inventory spaces for the early quest items.", new WorldPoint(2447, 3049, 0));
			case "ZOG_GUARD": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Get permission to search the tomb", "Jiggig barricade",
				"Speak to the guard east of Grish, then cross the barricade.", new WorldPoint(2454, 3048, 0));
			case "ZOG_ENTER": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Enter the ogre tomb", "Jiggig",
				"Cross the barricade and descend the stairs on the east side of the burial ground.", new WorldPoint(2486, 3043, 0));
			case "ZOG_SKELETON": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Recover Brentle Vahn’s backpack", "Jiggig tomb",
				"Search the skeleton, defeat the zombie if it appears and pick up the ruined backpack.", new WorldPoint(2442, 9459, 2));
			case "ZOG_BACKPACK": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Open Brentle Vahn’s backpack", "Inventory",
				"Open the backpack for the tankard and knife. Leave space for its contents.", null);
			case "ZOG_PAGE": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Inspect the broken lectern", "Jiggig tomb",
				"Search the lectern beside the skeleton to recover the torn page.", new WorldPoint(2443, 9459, 2));
			case "ZOG_PRISM": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Open the ogre coffin", "Jiggig tomb",
				"Search the coffin, pry it with a knife and search again until you recover the black prism.", new WorldPoint(2439, 9459, 2));
			case "ZOG_WIZARD": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Show Zavistic the evidence", "Yanille Wizards’ Guild",
				"Show Zavistic the tankard, torn page and prism. Ring the bell outside if you need him to come out.", new WorldPoint(2598, 3087, 0));
			case "ZOG_SITHIK": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Ask to search Sithik’s room", "Yanille upstairs",
				"Speak to Sithik in the upstairs room across from the guild and ask to look around.", new WorldPoint(2591, 3104, 1));
			case "ZOG_HAM": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Search Sithik’s wardrobe", "Yanille upstairs",
				"Search the wardrobe for the H.A.M. book.", new WorldPoint(2590, 3103, 1));
			case "ZOG_NECRO": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Search Sithik’s cupboard", "Yanille upstairs",
				"Search the cupboard for the necromancy book.", new WorldPoint(2593, 3105, 1));
			case "ZOG_DRAW": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Draw Sithik’s portrait", "Yanille upstairs",
				"Get papyrus and charcoal from the room. Use the papyrus on Sithik until the portrait looks accurate.", new WorldPoint(2591, 3104, 1));
			case "ZOG_MUG": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Show the tankard to the bartender", "Dragon Inn, Yanille",
				"Use the Dragon Inn tankard on the bartender.", new WorldPoint(2555, 3080, 0));
			case "ZOG_SIGN": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Have the bartender sign the portrait", "Dragon Inn, Yanille",
				"Use the accurate portrait on the bartender and get it signed.", new WorldPoint(2555, 3080, 0));
			case "ZOG_PROOF": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Give Zavistic the proof", "Yanille Wizards’ Guild",
				"Show the remaining books, tankard and signed portrait to Zavistic. Take the potion he gives you.", new WorldPoint(2598, 3087, 0));
			case "ZOG_TEA": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Add the strange potion to Sithik’s tea", "Yanille upstairs",
				"Use Zavistic’s strange potion on the tea in Sithik’s room.", new WorldPoint(2593, 3103, 1));
			case "ZOG_TRANSFORM": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Leave Sithik’s room and return", "Yanille upstairs",
				"Go down the ladder and return to see the transformation.", new WorldPoint(2597, 3107, 1));
			case "ZOG_ANSWERS": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Question transformed Sithik", "Yanille upstairs",
				"Ask about the attack, defeating undead ogres and the disease cure before returning to Grish.", new WorldPoint(2591, 3104, 1));
			case "ZOG_KEY": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Get the tomb key and ask about ogre bows", "Jiggig outskirts",
				"Talk to Grish about your findings, collect the gate key and finish the ogre bow dialogue.", new WorldPoint(2447, 3049, 0));
			case "ZOG_GATE": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Reach Slash Bash’s chamber", "Jiggig tomb",
				"Use the key on the west gate, then descend the stairs to the boss chamber.", new WorldPoint(2442, 9433, 2));
			case "ZOG_FIGHT": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Defeat Slash Bash", "Jiggig boss chamber",
				"Search the stand and defeat Slash Bash. Brutal arrows are effective. Crumble Undead deals reduced damage.", new WorldPoint(2483, 9445, 0));
			case "ZOG_RELIC": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Collect the ogre artefact", "Jiggig boss chamber",
				"Pick up the artefact after defeating Slash Bash.", new WorldPoint(2483, 9445, 0));
			case "ZOG_FINISH": return new Definition(QuestHelperQuest.ZOGRE_FLESH_EATERS, "Deliver the artefact to Grish", "Jiggig outskirts",
				"Take the ogre artefact to Grish outside the burial ground.", new WorldPoint(2447, 3049, 0));
			default: throw unknown(name);
		}
	}

	private static Definition earlyQuestDefinitions(String name)
	{
		switch (name)
		{
			case "MIZGOG_BEADS": return new Definition(QuestHelperQuest.IMP_CATCHER, "Prepare four imp beads", "Supplies",
				"Check the packing list for any missing bead colours.",
				EarlyQuestProgress.FALADOR_IMPS);
			case "MIZGOG_FINISH": return new Definition(QuestHelperQuest.IMP_CATCHER, "Give four beads to Wizard Mizgog", "Wizards’ Tower, top floor",
				"Take the four different beads to Wizard Mizgog at the top of the tower.", new WorldPoint(3103, 3163, 2));
			case "KNIGHT_SQUIRE": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Ask the Squire about his sword", "Falador Castle",
				"Talk to the Squire in the courtyard of Falador Castle.", new WorldPoint(2978, 3341, 0));
			case "KNIGHT_RELDO": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Research the Imcando dwarves", "Varrock Palace library",
				"Ask Reldo about the Imcando dwarves.", new WorldPoint(3211, 3494, 0));
			case "KNIGHT_PIE": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Take a redberry pie to Thurgo", "Mudskipper Point",
				"Give Thurgo a redberry pie.", new WorldPoint(3000, 3145, 0));
			case "KNIGHT_ASK": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Ask Thurgo to make the sword", "Mudskipper Point",
				"Talk to Thurgo about the sword after giving him the pie.", new WorldPoint(3000, 3145, 0));
			case "KNIGHT_PORTRAIT_TIP": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Ask the Squire about the portrait", "Falador Castle",
				"Return to the Squire and ask where you can find a portrait of the sword.", new WorldPoint(2978, 3341, 0));
			case "KNIGHT_PORTRAIT": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Collect the sword portrait", "Falador Castle upstairs",
				"Go upstairs and search the cupboard while Sir Vyvin is out of the bedroom.", new WorldPoint(2985, 3336, 2));
			case "KNIGHT_SHOW": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Show Thurgo the portrait", "Mudskipper Point",
				"Give the portrait to Thurgo. He will ask for a blurite ore and two iron bars.", new WorldPoint(3000, 3145, 0));
			case "KNIGHT_ORE": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Mine blurite ore", "Asgarnian Ice Dungeon",
				"Take a pickaxe into the Ice Dungeon and mine a blurite rock at current Mining 10 or higher.", new WorldPoint(3049, 9566, 0));
			case "KNIGHT_FORGE": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Have Thurgo forge the sword", "Mudskipper Point",
				"Give Thurgo one blurite ore and two iron bars.", new WorldPoint(3000, 3145, 0));
			case "KNIGHT_FINISH": return new Definition(QuestHelperQuest.THE_KNIGHTS_SWORD, "Return the sword to the Squire", "Falador Castle",
				"Give the replacement sword to the Squire.", new WorldPoint(2978, 3341, 0));
			case "HETTY_START": return new Definition(QuestHelperQuest.WITCHS_POTION, "Ask Hetty about the potion", "Rimmington",
				"Ask Hetty what goes into the potion.", new WorldPoint(2968, 3205, 0));
			case "HETTY_TAIL": return new Definition(QuestHelperQuest.WITCHS_POTION, "Collect a rat’s tail", "Rimmington",
				"Kill a small rat in the house west of Hetty after starting the quest.", new WorldPoint(2956, 3203, 0));
			case "HETTY_HAND_IN": return new Definition(QuestHelperQuest.WITCHS_POTION, "Give Hetty the ingredients", "Rimmington",
				"Give Hetty a rat’s tail, burnt meat, an eye of newt and an onion.", new WorldPoint(2968, 3205, 0));
			case "HETTY_FINISH": return new Definition(QuestHelperQuest.WITCHS_POTION, "Drink Hetty’s potion", "Rimmington",
				"Drink from Hetty’s cauldron.", new WorldPoint(2967, 3205, 0));
			default: throw new IllegalArgumentException(name);
		}
	}

	private static Definition skippyDefinitions(String name)
	{
		switch (name)
		{
			case "SKIP_SOBER": return new Definition(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, "Sober Skippy up", "South-west of Port Sarim",
				"Use Skippy’s sober-up option with a bucket of water.", new WorldPoint(2982, 3194, 0));
			case "SKIP_NETTLES": return new Definition(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, "Pick nettles", "South of Draynor jail",
				"Wear gloves and pick nettles south of the jail. Take spares if your Cooking level is low.", new WorldPoint(3124, 3220, 0));
			case "SKIP_WATER": return new Definition(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, "Mix nettle-water", "Inventory",
				"Use nettles on a bowl of water.", null);
			case "SKIP_BREW": return new Definition(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, "Brew nettle tea", "Rimmington range",
				"Heat nettle-water at current Cooking 20 or higher. Use a spare bowl if the tea boils over.", new WorldPoint(2970, 3209, 0));
			case "SKIP_TEA": return new Definition(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, "Give Skippy nettle tea", "South-west of Port Sarim",
				"Give Skippy the bowl of nettle tea.", new WorldPoint(2982, 3194, 0));
			case "SKIP_MILK": return new Definition(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, "Make chocolatey milk", "Inventory",
				"Use chocolate dust on a bucket of milk.", null);
			case "SKIP_CURE": return new Definition(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, "Mix a hangover cure", "Inventory",
				"Use snape grass on chocolatey milk.", null);
			case "SKIP_FINISH": return new Definition(QuestHelperQuest.SKIPPY_AND_THE_MOGRES, "Give Skippy the hangover cure", "South-west of Port Sarim",
				"Use the hangover cure on Skippy to learn how to lure Mogres.", new WorldPoint(2982, 3194, 0));
			default: throw new IllegalArgumentException(name);
		}
	}

	private static Definition stormDefinitions(String name)
	{
		switch (name)
		{
			case "STORM_START": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Speak to Father Reen", "Al Kharid",
				"Speak to Father Reen south of the bank. Ask him for a replacement Silverlight if needed.", new WorldPoint(3270, 3159, 0));
			case "STORM_REPLACE": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Replace a missing Silverlight", "Al Kharid",
				"Speak to Father Reen to replace a missing Silverlight.", new WorldPoint(3270, 3159, 0));
			case "STORM_BADDEN": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Speak to Father Badden", "Ruins of Uzer",
				"Speak to Father Badden near the ruin entrance with Silverlight.", new WorldPoint(3490, 3090, 0));
			case "STORM_MUSHROOM": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Collect a black mushroom", "Ruins of Uzer",
				"Pick a black mushroom by the ruin entrance to dye Silverlight.", new WorldPoint(3495, 3088, 0));
			case "STORM_DYE": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Dye Silverlight black", "Inventory",
				"Use the black mushroom or black mushroom ink on Silverlight.", null);
			case "STORM_IMPLEMENT": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Collect a strange implement", "Uzer temple",
				"Collect the strange implement from the north-west of the temple.", new WorldPoint(2713, 4913, 0));
			case "STORM_DAVE": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Get past Evil Dave", "Uzer temple",
				"Wear dyed Silverlight and three compatible black clothing pieces in different equipment slots.", new WorldPoint(2721, 4911, 0));
			case "STORM_DENATH": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Speak to Denath", "Uzer throne room",
				"Enter the portal and speak to Denath.", new WorldPoint(2720, 4912, 2));
			case "STORM_MOULD": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Get the sigil mould", "Uzer throne room",
				"Ask Jennifer for the demonic sigil mould.", new WorldPoint(2723, 4901, 2));
			case "STORM_MATTHEW": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Speak to Matthew", "Uzer throne room",
				"Ask Matthew about the cult before leaving to make the sigil.", new WorldPoint(2727, 4897, 2));
			case "STORM_SIGIL": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Make a demonic sigil", "Al Kharid furnace",
				"Use a silver bar and the mould at a furnace. Crafting 30 can be boosted.", new WorldPoint(3273, 3186, 0));
			case "STORM_GOLEM": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Ask the golem about last night", "Ruins of Uzer",
				"Return to the golem wearing any combat gear you need later.", new WorldPoint(3485, 3088, 0));
			case "STORM_BOOK": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Search the Uzer kilns", "Ruins of Uzer",
				"Search the four kilns for the demonic tome. The guide tracks which kilns you have searched.", new WorldPoint(3485, 3090, 0));
			case "STORM_SHOW_BOOK": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Show the tome to Matthew", "Uzer throne room",
				"Read the tome and show it to Matthew.", new WorldPoint(2727, 4897, 2));
			case "STORM_FIRST_RITUAL": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Perform the first ritual", "Uzer throne room",
				"Stand in the marked spot and use the sigil to enter the incantation. Record the incantation to use again.", new WorldPoint(2718, 4902, 2));
			case "STORM_GATHER_SIGILS": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Collect the missing demonic sigils", "Uzer ruins",
				"Recover sigils from the ritual and fleeing cultists. Forge replacements with the mould and silver bars if the drops are gone.", new WorldPoint(2720, 4883, 2));
			case "STORM_DAVE_BACK": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Bring Evil Dave back", "Uzer temple",
				"Find Evil Dave outside the throne room and ask him to return.", new WorldPoint(2721, 4900, 0));
			case "STORM_BADDEN_BACK": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Bring Father Badden back", "Ruins of Uzer",
				"Speak to Father Badden above the ruins.", new WorldPoint(3490, 3090, 0));
			case "STORM_REEN_BACK": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Bring Father Reen back", "Ruins of Uzer",
				"Speak to Father Reen above the ruins.", new WorldPoint(3490, 3090, 0));
			case "STORM_GOLEM_BACK": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Ask the golem to join the ritual", "Ruins of Uzer",
				"Ask the golem to join the second ritual.", new WorldPoint(3485, 3088, 0));
			case "STORM_REPROGRAM": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Reprogram the golem", "Ruins of Uzer",
				"Use the strange implement if the golem refuses to move.", new WorldPoint(3485, 3088, 0));
			case "STORM_INVITE_GOLEM": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Send the golem downstairs", "Ruins of Uzer",
				"Speak to the reprogrammed golem so it joins the circle.", new WorldPoint(3485, 3088, 0));
			case "STORM_READY": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Prepare the second ritual", "Uzer throne room",
				"Return to Matthew with the participants in place and gear for Agrith-Naar.", new WorldPoint(2727, 4897, 2));
			case "STORM_SUMMON": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Summon Agrith-Naar", "Uzer throne room",
				"Stand in the second marked spot and use the sigil to repeat the incantation as the guide directs.", new WorldPoint(2720, 4903, 2));
			case "STORM_BOSS": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Defeat Agrith-Naar", "Uzer throne room",
				"Prepare food and weapons. Land the final blow with dyed Silverlight.", new WorldPoint(2720, 4903, 2));
			case "STORM_FINISH": return new Definition(QuestHelperQuest.SHADOW_OF_THE_STORM, "Choose the combat XP reward", "Uzer throne room",
				"Choose a combat skill other than Prayer for 10,000 XP. Unequip Darklight if the reward dialogue was interrupted.", new WorldPoint(2720, 4903, 2));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsT(String name)
	{
		switch (name)
		{
			case "TOUR_START": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Speak to Irena", "South of Shantay Pass",
				"Take Irena’s request to find Ana. Prepare water and a tradeable set of ordinary desert clothes at Shantay’s shop.", new WorldPoint(3304, 3112, 0));
			case "TOUR_CAPTAIN": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Challenge the Mercenary Captain", "Desert Mining Camp gate",
				"Challenge the captain through dialogue, defeat him and take the metal gate key.", new WorldPoint(3271, 3029, 0));
			case "TOUR_GATE": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Enter the mining camp", "Desert Mining Camp gate",
				"Stow weapons and combat armour. Use the metal key to enter and leave enough space to change outfits.", new WorldPoint(3273, 3029, 0));
			case "TOUR_CAST_OFF": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Leave the camp jail", "Desert Mining Camp jail",
				"Use the cell key if held. Otherwise bend the window bars and climb along the cliff to escape.", new WorldPoint(3283, 3034, 0));
			case "TOUR_PRISON_WORK": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Leave the underground punishment room", "Desert Mining Camp underground jail",
				"Mine the required 15 rocks, or use an available teleport and return with the slave clothes worn underground.", new WorldPoint(3288, 9438, 0));
			case "TOUR_RECOVER_KEY": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Recover the metal gate key", "Desert Mining Camp",
				"Search the west table upstairs for the confiscated gate key.", new WorldPoint(3288, 3034, 1));
			case "TOUR_RECOVER_GATE": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Recover the key from the Mercenary Captain", "Desert Mining Camp gate",
				"Challenge the Mercenary Captain through dialogue. Defeat him and take the gate key.", new WorldPoint(3271, 3029, 0));
			case "TOUR_CLOTHES": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Trade the desert clothes for slave robes", "Desert Mining Camp, east wall",
				"Help the miner remove his bracelets and trade a complete ordinary desert clothing set.", new WorldPoint(3302, 3027, 0));
			case "TOUR_MINE": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Speak to the restricted-area guard", "Desert Mining Camp upper mine",
				"Wear all three slave pieces and ask to mine in a different area.", new WorldPoint(3278, 9415, 0));
			case "TOUR_SHABIM": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Ask Al Shabim for a pineapple", "Bedabin Camp",
				"Leave the mine and camp, then accept Al Shabim’s offer and take his key.", new WorldPoint(3171, 3028, 0));
			case "TOUR_SIAD": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Distract Captain Siad", "Desert Mining Camp upper office",
				"Search the bookcase and talk to Siad about sailing.", new WorldPoint(3292, 3032, 1));
			case "TOUR_PLANS": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Take the technical plans", "Desert Mining Camp upper office",
				"Use Al Shabim’s key to search the chest while Siad is distracted.", new WorldPoint(3292, 3033, 1));
			case "TOUR_REPORT_PLANS": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Show the technical plans to Al Shabim", "Bedabin Camp",
				"Bring the plans to Al Shabim so he can grant access to the prototype anvil.", new WorldPoint(3171, 3028, 0));
			case "TOUR_SMITH": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Smith a prototype dart tip", "Bedabin Camp anvil",
				"Use a bronze bar on the anvil with Smithing 20 and a hammer. A temporary boost counts.", new WorldPoint(3171, 3048, 0));
			case "TOUR_FLETCH": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Feather the prototype dart", "Inventory",
				"Use 10 feathers on the prototype tip at Fletching 10. A temporary boost counts and failed attempts can use feathers.", null);
			case "TOUR_PINEAPPLE": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Trade the dart for a tenti pineapple", "Bedabin Camp",
				"Give the prototype and plans to Al Shabim.", new WorldPoint(3171, 3028, 0));
			case "TOUR_BRIBE_GUARD": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Give the guard the pineapple", "Desert Mining Camp upper mine",
				"Wear the slave clothes and give the pineapple to the guard above the deep mine.", new WorldPoint(3278, 9415, 0));
			case "TOUR_DEEP": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Enter the deeper mine", "Desert Mining Camp upper mine",
				"Go through the doors past the bribed guard.", new WorldPoint(3281, 9414, 0));
			case "TOUR_BARREL": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Collect an empty barrel", "Desert Mining Camp west cart",
				"Search a barrel by the mine cart and keep room to carry it.", new WorldPoint(3303, 9418, 0));
			case "TOUR_CART_IN": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Ride the mine cart to Ana’s side", "Desert Mining Camp west cart",
				"Search the mine cart to ride across.", new WorldPoint(3303, 9417, 0));
			case "TOUR_FIND_ANA": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Put Ana into the barrel", "Desert Mining Camp east workings",
				"Follow the path to Ana and use the empty barrel on her.", new WorldPoint(3297, 9464, 0));
			case "TOUR_SEND_CART": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Send Ana across in the mine cart", "Desert Mining Camp east cart",
				"Use Ana’s barrel on the mine cart.", new WorldPoint(3318, 9430, 0));
			case "TOUR_CART_BACK": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Ride back after Ana’s barrel", "Desert Mining Camp east cart",
				"Wait for the cart to return before riding it back.", new WorldPoint(3318, 9430, 0));
			case "TOUR_FETCH_BARREL": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Recover Ana’s barrel after the mine cart", "Desert Mining Camp west cart",
				"Search the barrels by the cart to retrieve Ana.", new WorldPoint(3303, 9418, 0));
			case "TOUR_SEND_WINCH": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Send Ana to the surface", "Desert Mining Camp underground winch",
				"Use her barrel on the winch bucket and talk the guard through the lift.", new WorldPoint(3292, 9423, 0));
			case "TOUR_ASCEND": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Return to the surface", "Desert Mining Camp exit",
				"Keep the slave clothes on until you leave the mine.", new WorldPoint(3278, 9426, 0));
			case "TOUR_WINCH": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Operate the surface winch", "Desert Mining Camp surface winch",
				"Operate the winch to unload Ana’s barrel.", new WorldPoint(3279, 3018, 0));
			case "TOUR_FETCH_SURFACE": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Retrieve Ana’s barrel on the surface", "Desert Mining Camp surface winch",
				"Search the barrel beside the surface winch.", new WorldPoint(3278, 3017, 0));
			case "TOUR_LOAD_CART": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Load Ana onto the wooden cart", "Desert Mining Camp wooden cart",
				"Use Ana’s barrel on the wooden cart.", new WorldPoint(3288, 3024, 0));
			case "TOUR_DRIVER": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Get the driver’s agreement", "Desert Mining Camp wooden cart",
				"Follow the guide’s dialogue sequence. The driver also accepts a 100-coin bribe at the relevant choice.", new WorldPoint(3287, 3021, 0));
			case "TOUR_ESCAPE": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Leave the camp in the cart", "Desert Mining Camp wooden cart",
				"Search the wooden cart after the driver agrees.", new WorldPoint(3288, 3024, 0));
			case "TOUR_FINISH": return new Definition(QuestHelperQuest.THE_TOURIST_TRAP, "Claim Irena’s reward", "South of Shantay Pass",
				"Speak to Irena and choose two 4,650 XP rewards from Agility, Fletching, Smithing and Thieving.", new WorldPoint(3304, 3112, 0));
			case "TEMPLE_START": return new Definition(QuestHelperQuest.TEMPLE_OF_THE_EYE, "Temple · Get the Eye Amulet", "Al Kharid",
				"Speak to Wizard Persten. Walk around the north side of the Lumbridge toll gate if needed.", PERSTEN);
			case "TEMPLE_TEA": return new Definition(QuestHelperQuest.TEMPLE_OF_THE_EYE, "Temple · Prepare for the Abyss", "South-east Varrock chapel",
				"Bring the Eye Amulet and a bucket of water. Ask the Tea Seller for strong tea.", VARROCK_MAGE);
			case "TEMPLE_ABYSS": return new Definition(QuestHelperQuest.TEMPLE_OF_THE_EYE, "Temple · Get the incantation", "Inner Abyss",
				"Use Herbert's quest teleport if available. Follow the guide to obtain the incantation.", VARROCK_MAGE);
			case "TEMPLE_RETURN": return new Definition(QuestHelperQuest.TEMPLE_OF_THE_EYE, "Temple · Return to Persten", "Al Kharid",
				"Return to Persten with the incantation. Take the quest teleport to the Wizards' Tower if offered.", PERSTEN);
			case "TEMPLE_TOWER": return new Definition(QuestHelperQuest.TEMPLE_OF_THE_EYE, "Temple · Wizards' Tower", "Wizards' Tower",
				"Show Sedridor the incantation and investigate the portal with the apprentices.", TOWER);
			case "TEMPLE_TUTORIAL": return new Definition(QuestHelperQuest.TEMPLE_OF_THE_EYE, "Temple · Rift tutorial", "Temple of the Eye",
				"Follow the in-game tutorial. Pick up the available chisel and pickaxe if needed.", TOWER);
			case "TEMPLE_FINISH": return new Definition(QuestHelperQuest.TEMPLE_OF_THE_EYE, "Temple · Report to Sedridor", "Wizards' Tower basement",
				"Speak to Sedridor to complete the quest and unlock Guardians of the Rift.", TOWER);
			case "TOWER_START": return new Definition(QuestHelperQuest.THE_FORSAKEN_TOWER, "Tower · Speak to Vulcana", "Lovakengj Assembly",
				"Ask Lady Vulcana about the Doors of Dinh.", new WorldPoint(1483, 3747, 0));
			case "TOWER_UNDOR": return new Definition(QuestHelperQuest.THE_FORSAKEN_TOWER, "Tower · Speak to Undor", "Wintertodt Camp",
				"Speak to Ignisia if needed, then ask Undor about the doors.", new WorldPoint(1624, 3942, 0));
			case "TOWER_PUZZLES": return new Definition(QuestHelperQuest.THE_FORSAKEN_TOWER, "Tower · Release Dinh's hammer", "Forsaken Tower",
				"Use the tower's supplies and follow the guide through the puzzles.", new WorldPoint(1382, 3817, 0));
			case "TOWER_HAMMER": return new Definition(QuestHelperQuest.THE_FORSAKEN_TOWER, "Tower · Deliver the hammer", "Wintertodt Camp",
				"Take Dinh's hammer to Undor and complete his dialogue.", new WorldPoint(1624, 3942, 0));
			case "TOWER_REPORT": return new Definition(QuestHelperQuest.THE_FORSAKEN_TOWER, "Tower · Report to Vulcana", "Lovakengj Assembly",
				"Return to Lady Vulcana to unlock free Lovakengj minecart travel.", new WorldPoint(1483, 3747, 0));
			case "TALE_START": return new Definition(QuestHelperQuest.TALE_OF_THE_RIGHTEOUS, "Tale · Meet Phileas Rimor", "Shayzien",
				"Agree to investigate the earlier expedition.", new WorldPoint(1542, 3570, 0));
			case "TALE_ARCHIVE": return new Definition(QuestHelperQuest.TALE_OF_THE_RIGHTEOUS, "Tale · Search the archive", "Arceuus Library",
				"Ask Archeio for access, speak to Pagida and follow the guide through the crystal prison.", new WorldPoint(1625, 3808, 0));
			case "TALE_RIMOR": return new Definition(QuestHelperQuest.TALE_OF_THE_RIGHTEOUS, "Tale · Report to Phileas", "Shayzien",
				"Tell Phileas Rimor what you found in the archive.", new WorldPoint(1542, 3570, 0));
			case "TALE_PERMISSION": return new Definition(QuestHelperQuest.TALE_OF_THE_RIGHTEOUS, "Tale · Ask Lord Shiro", "Shayzien Encampment",
				"Ask Lord Shiro to authorise the expedition to Mount Quidamortem.", new WorldPoint(1481, 3633, 0));
			case "TALE_EXPEDITION": return new Definition(QuestHelperQuest.TALE_OF_THE_RIGHTEOUS, "Tale · Investigate the crevice", "Mount Quidamortem",
				"Meet Duffy, take a rope and usable pickaxe, and follow the guide through the excavation and fight.", new WorldPoint(1278, 3561, 0));
			case "TALE_REPORT": return new Definition(QuestHelperQuest.TALE_OF_THE_RIGHTEOUS, "Tale · Report to Lord Shiro", "Shayzien Encampment",
				"Report the expedition's findings to Lord Shiro.", new WorldPoint(1481, 3633, 0));
			case "TALE_SEARCH": return new Definition(QuestHelperQuest.TALE_OF_THE_RIGHTEOUS, "Tale · Check Phileas's house", "Shayzien",
				"Return to Phileas's house and investigate what happened.", new WorldPoint(1542, 3570, 0));
			case "TALE_FINISH": return new Definition(QuestHelperQuest.TALE_OF_THE_RIGHTEOUS, "Tale · Finish with Lord Shiro", "Shayzien Encampment",
				"Return to Lord Shiro to complete the quest.", new WorldPoint(1481, 3633, 0));
			case "TREE_VILLAGE": return new Definition(QuestHelperQuest.TREE_GNOME_VILLAGE, "Start Tree Gnome Village", "Tree Gnome Village",
				"Find King Bolren in the centre of the maze.", new WorldPoint(2541, 3170, 0));
			case "TREE_LOGS": return new Definition(QuestHelperQuest.TREE_GNOME_VILLAGE, "Deliver the logs", "Khazard Battlefield",
				"Bring six ordinary logs to Commander Montai.", new WorldPoint(2523, 3208, 0));
			case "TREE_TRACKERS": return new Definition(QuestHelperQuest.TREE_GNOME_VILLAGE, "Locate the trackers and fire the ballista", "Khazard Battlefield",
				"Use the guide to locate the trackers and retrieve the first orb.", new WorldPoint(2509, 3211, 0));
			case "TREE_FIRST_ORB": return new Definition(QuestHelperQuest.TREE_GNOME_VILLAGE, "Return the first orb", "Tree Gnome Village",
				"Follow Elkoy through the maze and give the orb to Bolren.", new WorldPoint(2505, 3191, 0));
			case "TREE_WARLORD": return new Definition(QuestHelperQuest.TREE_GNOME_VILLAGE, "Recover the stolen orbs", "West of West Ardougne",
				"Bring combat gear to defeat the Khazard warlord.", new WorldPoint(2456, 3301, 0));
			case "TREE_REWARD": return new Definition(QuestHelperQuest.TREE_GNOME_VILLAGE, "Return the orbs", "Tree Gnome Village",
				"Return the orbs to King Bolren to unlock spirit tree travel.", new WorldPoint(2505, 3191, 0));
			case "TUTORIAL_BASICS": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Meet the Gielinor Guide", "Tutorial Island · Starting house",
				"Finish the setup choices, then speak to the Gielinor Guide and open Settings when prompted.", null);
			case "TUTORIAL_SURVIVAL": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Complete the survival lesson", "Tutorial Island · Pond",
				"Collect the Survival Expert's tools. Follow the game prompts to catch shrimp, light a fire and cook the catch.", null);
			case "TUTORIAL_COOKING": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Make a loaf of bread", "Tutorial Island · Kitchen",
				"Take the chef's flour and water, make bread dough and cook it on the range.", null);
			case "TUTORIAL_JOURNAL": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Open the quest journal", "Tutorial Island · Quest house",
				"Speak to the Quest Guide, inspect the journal and continue to the cave when directed.", null);
			case "TUTORIAL_MINING": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Smith a bronze dagger", "Tutorial Island · Training cave",
				"Use the instructor's tools to mine copper and tin, smelt a bronze bar and smith the dagger.", null);
			case "TUTORIAL_COMBAT": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Finish the melee and ranged lessons", "Tutorial Island · Training cave",
				"Use the instructor's loaned gear. Choose your own combat style and follow the prompts for each rat.", null);
			case "TUTORIAL_BANK": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Finish the account lesson", "Tutorial Island · Bank",
				"Use the bank booth and examine the poll booth when prompted, then speak to the Account Guide.", null);
			case "TUTORIAL_PRAYER": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Finish the Prayer lesson", "Tutorial Island · Chapel",
				"Speak to Brother Brace and open the Prayer interface when prompted.", null);
			case "TUTORIAL_MAGIC": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Finish the Magic lesson", "Tutorial Island · Magic house",
				"Open the spellbook and use the instructor's air and mind runes to cast Wind Strike on the practice chicken.", null);
			case "TUTORIAL_DEPART": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Choose your account mode and leave the island", "Tutorial Island · Departure",
				"Speak to the Ironman tutor before leaving if you want account restrictions. Follow the Magic Instructor to Lumbridge.", null);
			case "TUTORIAL_GROUP": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Complete the Group Ironman departure", "Tutorial Island · The Node",
				"Take the southern boat if you are still on Tutorial Island. At The Node, form or join your group and use the portal to Lumbridge.", null);
			case "TUTORIAL_RESUME": return new Definition(QuestHelperQuest.LEARNING_THE_ROPES, "Continue the current tutorial lesson", "Tutorial Island",
				"Follow the game's tutorial hint or flashing arrow to continue the current lesson.", null);
			case "TS_START": return new Definition(QuestHelperQuest.TROLL_STRONGHOLD, "Report to Denulth", "Burthorpe",
				"Ask Denulth about the captured soldier.", new WorldPoint(2895, 3528, 0));
			case "TS_DAD": return new Definition(QuestHelperQuest.TROLL_STRONGHOLD, "Cross the mountain and get past Dad", "Dad's arena approach",
				"Equip climbing boots for the rocks. Fight Dad until he surrenders, then continue through the cave.", new WorldPoint(2897, 3619, 0));
			case "TS_GENERAL": return new Definition(QuestHelperQuest.TROLL_STRONGHOLD, "Find the prison key", "Troll Stronghold",
				"Defeat a Troll General for the prison key and open the prison door.", new WorldPoint(2839, 3690, 0));
			case "TS_RESCUE": return new Definition(QuestHelperQuest.TROLL_STRONGHOLD, "Release the prisoners", "Troll Stronghold prison",
				"Get the cell keys from Berry and Twig. Pickpocket at Thieving 30 or defeat the guards, then release Eadgar and Godric.", new WorldPoint(2839, 3690, 0));
			case "TS_FINISH": return new Definition(QuestHelperQuest.TROLL_STRONGHOLD, "Report to Dunstan", "Burthorpe smithy",
				"Talk to Dunstan after freeing the prisoners.", new WorldPoint(2919, 3574, 0));
			case "TC_CAT": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Bring a cat or kitten", "Gertrude’s house",
				"Check your bank for a cat, or ask Gertrude about buying a replacement kitten.", new WorldPoint(3148, 3413, 0));
			case "TC_REPLACE": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Replace a lost catspeak amulet", "Sophanem",
				"Take your cat to the Sphinx for a replacement catspeak amulet.", new WorldPoint(3302, 2784, 0));
			case "TC_REENCHANT": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Re-enchant the replacement catspeak amulet", "Burthorpe",
				"Take the replacement amulet and five death runes to Hild.", new WorldPoint(2930, 3568, 0));
			case "TC_START": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Speak to Unferth", "Burthorpe",
				"Bring a cat and your catspeak amulet.", new WorldPoint(2919, 3559, 0));
			case "TC_HILD": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Ask Hild to enchant the amulet", "Burthorpe",
				"Take your catspeak amulet and five death runes to Hild.", new WorldPoint(2930, 3568, 0));
			case "TC_BOB_FIRST": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Find Bob with the enchanted amulet", "Bob’s current location",
				"Operate the enchanted amulet to locate Bob, then wear it to speak to him.", null);
			case "TC_GERTRUDE": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Ask Gertrude about Bob", "Gertrude’s house",
				"Speak to Gertrude about Bob’s past.", new WorldPoint(3151, 3413, 0));
			case "TC_RELDO": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Ask Reldo about Robert the Strong", "Varrock library",
				"Speak to Reldo in Varrock library.", new WorldPoint(3211, 3494, 0));
			case "TC_BOB_SECOND": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Speak to Bob about Robert the Strong", "Bob’s current location",
				"Locate Bob again and tell him what you learnt.", null);
			case "TC_SPHINX": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Ask the Sphinx about Bob", "Sophanem",
				"Speak to the Sphinx with your cat and follow the memory dialogue.", new WorldPoint(3302, 2784, 0));
			case "TC_GARDEN": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Plant Unferth’s potatoes", "Unferth’s garden",
				"Rake the patch and plant four potato seeds. Do the remaining chores while they grow.", new WorldPoint(2919, 3562, 0));
			case "TC_CHORES": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Finish Unferth’s remaining chores", "Unferth’s house",
				"Make the bed, light the fire, place the food and milk, and tidy Unferth as needed.", new WorldPoint(2919, 3559, 0));
			case "TC_WAIT": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Wait for Unferth’s potatoes", "Waiting for potatoes",
				"The patch is growing. You can work on other quests until the game marks it ready.", null);
			case "TC_REPORT": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Report that the chores are done", "Burthorpe",
				"Speak to Unferth after the chores and potatoes are ready.", new WorldPoint(2919, 3559, 0));
			case "TC_APOTH": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Get a doctor’s or nurse’s hat", "Varrock",
				"Speak to the Apothecary about Unferth.", new WorldPoint(3195, 3405, 0));
			case "TC_CURE": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Give Unferth the pretend cure", "Burthorpe",
				"Wear the hat and a suitable outfit, remove weapons and shield, then give Unferth a vial of water.", new WorldPoint(2919, 3559, 0));
			case "TC_BOB_LAST": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Tell Bob that Unferth is better", "Bob’s current location",
				"Use the amulet to find Bob and finish the cutscene.", null);
			case "TC_FINISH": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Return to Unferth for the present", "Burthorpe",
				"Speak to Unferth and leave a slot for his present.", new WorldPoint(2919, 3559, 0));
			case "TC_PRESENT": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Open Unferth’s present", "Inventory",
				"Leave two additional free slots for the two lamps and mouse toy.", null);
			case "TC_LAMP": return new Definition(QuestHelperQuest.A_TAIL_OF_TWO_CATS, "Spend the available antique lamps", "Inventory",
				"Choose a skill at base level 30 or above for 2,500 XP per lamp.", null);
			case "TRIBE_START": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Speak to Sigmund", "Lumbridge Castle",
				"Ask Sigmund about the cellar damage.", new WorldPoint(3210, 3222, 1));
			case "TRIBE_WITNESS": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Question the Lumbridge witnesses", "Lumbridge",
				"Ask Hans, Bob, Father Aereck or the cook about the cellar.", new WorldPoint(3222, 3218, 0));
			case "TRIBE_DUKE": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Report the sighting", "Lumbridge Castle",
				"Tell Duke Horacio what the witness saw.", new WorldPoint(3210, 3222, 1));
			case "TRIBE_RUBBLE": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Mine the cellar rubble", "Lumbridge Castle cellar",
				"Use a pickaxe on the rubble in the east wall.", new WorldPoint(3209, 3216, 0));
			case "TRIBE_BROOCH": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Recover the goblin brooch", "Lumbridge cellar tunnels",
				"Squeeze through with a lit light source and pick up the brooch.", new WorldPoint(3230, 9610, 0));
			case "TRIBE_BROOCH_DUKE": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Show the brooch to the Duke", "Lumbridge Castle",
				"Take the brooch to Duke Horacio.", new WorldPoint(3210, 3222, 1));
			case "TRIBE_BOOK": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Research the brooch", "Varrock Palace library",
				"Search the north-west bookcase and read the goblin symbol book.", new WorldPoint(3207, 3496, 0));
			case "TRIBE_READ": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Read the goblin symbol book", "Wherever you have the book",
				"Read the goblin symbol book to identify the Dorgeshuun symbol.", null);
			case "TRIBE_GENERALS": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Learn the goblin emotes", "Goblin Village",
				"Ask the generals about the Dorgeshuun and learn both greetings.", new WorldPoint(2957, 3512, 0));
			case "TRIBE_MISTAG": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Follow the tunnels to Mistag", "Dorgeshuun mines",
				"Follow the marked cave path and perform Goblin Bow beside Mistag.", new WorldPoint(3319, 9615, 0));
			case "TRIBE_REPORT": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Report first contact to the Duke", "Lumbridge Castle",
				"Take Mistag’s shortcut back and tell Duke Horacio about the Dorgeshuun.", new WorldPoint(3210, 3222, 1));
			case "TRIBE_KEY": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Get Sigmund’s chest key", "Lumbridge Castle",
				"Pickpocket Sigmund for his key.", new WorldPoint(3210, 3222, 1));
			case "TRIBE_CHEST": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Search Sigmund’s chest", "Lumbridge Castle",
				"Unlock the chest in the spinning-wheel room.", new WorldPoint(3209, 3217, 1));
			case "TRIBE_HAM": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Recover the silverware", "H.A.M. hideout",
				"Open the hideout trapdoor and search the crates by the entrance.", new WorldPoint(3166, 3252, 0));
			case "TRIBE_TREATY": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Hand over the silverware", "Lumbridge Castle",
				"Give the silverware to Duke Horacio and take the peace treaty.", new WorldPoint(3210, 3222, 1));
			case "TRIBE_FINISH": return new Definition(QuestHelperQuest.THE_LOST_TRIBE, "Deliver the peace treaty to Mistag", "Dorgeshuun mines",
				"Take a lit light source and travel with Kazgar, then give Mistag the treaty.", new WorldPoint(3319, 9615, 0));
			case "TOG_START": return new Definition(QuestHelperQuest.TEARS_OF_GUTHIX, "Accept Juna’s request", "Chasm of Tears",
				"Bring a light source and speak to Juna once you have 43 quest points.", new WorldPoint(3252, 9517, 2));
			case "TOG_LENS": return new Definition(QuestHelperQuest.TEARS_OF_GUTHIX, "Fit the sapphire lens", "Wherever you have the materials",
				"Use a cut sapphire on a bullseye lantern or unfinished lantern frame.", null);
			case "TOG_OIL": return new Definition(QuestHelperQuest.TEARS_OF_GUTHIX, "Fuel the sapphire lantern", "Rimmington Chemist",
				"Use swamp tar on the small lamp still, then use the empty sapphire lantern on it.", new WorldPoint(2933, 3210, 0));
			case "TOG_LIGHT": return new Definition(QuestHelperQuest.TEARS_OF_GUTHIX, "Light the sapphire lantern", "Wherever you have the materials",
				"Use a tinderbox on the fuelled sapphire lantern.", null);
			case "TOG_CROSS": return new Definition(QuestHelperQuest.TEARS_OF_GUTHIX, "Cross with a light creature", "Chasm of Tears",
				"Use a lit sapphire lantern on a light creature to cross to the magic rocks.", new WorldPoint(3228, 9518, 2));
			case "TOG_MINE": return new Definition(QuestHelperQuest.TEARS_OF_GUTHIX, "Mine a magic stone", "Chasm of Tears",
				"Mine the magic rocks on the far side of the chasm.", new WorldPoint(3229, 9497, 2));
			case "TOG_CARVE": return new Definition(QuestHelperQuest.TEARS_OF_GUTHIX, "Carve the stone bowl", "Wherever you have the stone",
				"Use a chisel on the magic stone.", null);
			case "TOG_FINISH": return new Definition(QuestHelperQuest.TEARS_OF_GUTHIX, "Deliver the bowl to Juna", "Chasm of Tears",
				"Take the stone bowl to Juna to finish the quest.", new WorldPoint(3252, 9517, 2));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsU(String name)
	{
		switch (name)
		{
			case "UP_START": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Speak to King Lathas", "Ardougne Castle",
				"Talk to Lathas upstairs.", new WorldPoint(2572, 3296, 0));
			case "UP_ENTER": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Meet Koftik at the western cave", "West Ardougne",
				"Pack for the pass before meeting Koftik outside.", new WorldPoint(2435, 3314, 0));
			case "UP_BRIDGE": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Shoot the bridge guide rope", "Underground Pass entrance",
				"Use a suitable bow and a lit arrow to lower the bridge.", new WorldPoint(2447, 9722, 0));
			case "UP_ORBS": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Cross the pit and grid, then destroy the orbs", "Underground Pass well",
				"Bring rope and a plank. Follow Koftik's route, destroy the four orbs and descend the well.", new WorldPoint(2417, 9675, 0));
			case "UP_MAZE": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Get through the maze", "Underground Pass maze",
				"Use a spade, or the Thieving 50 shortcut if available.", new WorldPoint(2404, 9621, 0));
			case "UP_WELL": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Pass the unicorn and paladins", "Underground Pass blood well",
				"Take the horn and three paladin badges to the blood well.", new WorldPoint(2374, 9719, 0));
			case "UP_DWARFS": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Talk to the dwarfs", "Underground Pass dwarf cavern",
				"Speak to Niloof and use the dwarfs to resupply if needed.", new WorldPoint(2313, 9806, 0));
			case "UP_WITCH": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Help the witch and take the doll", "Underground Pass bridges",
				"Retrieve the witch's cat and take the doll of Iban from her chest.", new WorldPoint(2131, 4602, 1));
			case "UP_DOLL": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Imbue Iban's doll", "Underground Pass bridges",
				"Follow the guide for Iban's shadow, ashes, Kalrag's blood and the dove.", new WorldPoint(2133, 4555, 1));
			case "UP_IBAN": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Destroy the doll in Iban's well", "Iban's temple",
				"Obtain and wear both Zamorak monk robes, then use the imbued doll on the well.", new WorldPoint(2144, 4648, 1));
			case "UP_FINISH": return new Definition(QuestHelperQuest.UNDERGROUND_PASS, "Report to King Lathas", "Ardougne Castle",
				"Speak to Koftik after leaving the temple, then report to Lathas upstairs.", new WorldPoint(2572, 3296, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsV(String name)
	{
		switch (name)
		{
			case "VAMP_START": return new Definition(QuestHelperQuest.VAMPYRE_SLAYER, "Meet Morgan", "Draynor Village",
				"Talk to Morgan about the vampyre in the manor.", new WorldPoint(3098, 3268, 0));
			case "VAMP_GARLIC": return new Definition(QuestHelperQuest.VAMPYRE_SLAYER, "Collect garlic upstairs", "Morgan’s house",
				"Search the cupboard upstairs for garlic to weaken the Count.", new WorldPoint(3098, 3268, 0));
			case "VAMP_HARLOW": return new Definition(QuestHelperQuest.VAMPYRE_SLAYER, "Get a stake from Dr Harlow", "Blue Moon Inn, Varrock",
				"Talk to Harlow and give him a beer. The inn sells one for two coins.", new WorldPoint(3222, 3399, 0));
			case "VAMP_FIGHT": return new Definition(QuestHelperQuest.VAMPYRE_SLAYER, "Defeat Count Draynor", "Draynor Manor basement",
				"Bring a hammer and stake, open the coffin and defeat the Count. Garlic weakens him.", new WorldPoint(3108, 3353, 0));
			default: throw unknown(name);
		}
	}

	private static Definition definitionsW(String name)
	{
		if (name.startsWith("WH_")) return whDefinitions(name);
		switch (name)
		{
			case "WEISS_START": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Speak to Burntmeat and Wolfbone", "Troll Stronghold kitchen",
				"Agree to help Wolfbone and ask why the Stronghold chose My Arm.", new WorldPoint(2845, 10057, 1));
			case "WEISS_MY_ARM": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Meet My Arm on the roof", "Troll Stronghold roof",
				"Ask My Arm to meet you by Larry’s boat north-east of Rellekka.", new WorldPoint(2830, 3698, 0));
			case "WEISS_LARRY": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Ask Larry to lend you his boat", "Coast north-east of Rellekka",
				"Speak to Larry and arrange transport for My Arm.", new WorldPoint(2707, 3733, 0));
			case "WEISS_LARRY_READY": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Tell Larry you are ready", "Coast north-east of Rellekka",
				"Speak to Larry again once My Arm has arrived.", new WorldPoint(2707, 3733, 0));
			case "WEISS_SAIL": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Sail to Weiss", "Larry’s boat",
				"Select Travel to Weiss on Larry’s boat.", new WorldPoint(2709, 3735, 0));
			case "WEISS_MINE_ATTEMPT": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Inspect the blocked cave", "Weiss landing",
				"Try mining the cave entrance to see why the shore route is blocked. Save boosts for the later climb and exit.", new WorldPoint(2859, 3967, 0));
			case "WEISS_WRECK": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Collect tools from the wreck", "Weiss landing",
				"Search the wreck for a rope or a bronze pickaxe if you need one.", new WorldPoint(2856, 3971, 0));
			case "WEISS_CLIMB": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Reach the rope tree", "Weiss cliff",
				"Climb the first rockslides with current Agility 68 and tie the rope to the tree.", new WorldPoint(2852, 3965, 0));
			case "WEISS_LEDGE": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Finish climbing to Weiss", "Weiss cliff",
				"Climb the rope, cross the ledge, climb the final rockslide and pass the fallen tree.", new WorldPoint(2857, 3956, 0));
			case "WEISS_BOULDER": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Ask Boulder to admit My Arm", "Weiss north gate",
				"Speak to Boulder at the gate and ask him to let My Arm in.", new WorldPoint(2865, 3947, 0));
			case "WEISS_SNEAK": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Reach the hidden cave in Weiss", "Weiss broken fence",
				"Enter through the eastern fence, follow the guide past the rock throwers and use the hole in the north-west.", new WorldPoint(2890, 3948, 0));
			case "WEISS_STONES": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Form a path across the water", "Weiss cave",
				"Swim to the far side and use the trolls’ throws to form one straight row of five stepping stones.", new WorldPoint(2737, 5807, 0));
			case "WEISS_CLEAR": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Mine the blocked cave exit", "Weiss cave exit",
				"Use a pickaxe with current Mining 72 to clear the exit after the stepping stones are in place.", new WorldPoint(2737, 5817, 0));
			case "WEISS_MOTHER": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Speak to Mother in his throne room", "Weiss throne room",
				"Go through the dialogue options with Mother to find out what interests him.", new WorldPoint(2872, 3932, 0));
			case "WEISS_PLAN": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Make a plan with My Arm and Odd Mushroom", "Weiss north gate",
				"Speak to My Arm and Odd Mushroom outside the hall until they ask you to find the Wise Old Man.", new WorldPoint(2877, 3947, 0));
			case "WEISS_WISE": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Recruit the Wise Old Man", "Draynor Village",
				"Remind him of Swan Song and agree to prepare the coffin and reduced cadava potion.", new WorldPoint(3088, 3255, 0));
			case "WEISS_BUILD_COFFIN": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Build the mahogany coffin", "Draynor Village",
				"Use five mahogany planks, a bolt of cloth, a hammer and a saw at the coffin space. Current Construction 35 is required.", new WorldPoint(3090, 3254, 0));
			case "WEISS_POTION": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Have the Apothecary brew the potion", "Varrock Apothecary",
				"Give the Apothecary cadava berries and choose the Making Friends with My Arm dialogue.", new WorldPoint(3196, 3403, 0));
			case "WEISS_WISE_POTION": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Give the Wise Old Man the potion", "Draynor Village",
				"Bring the reduced cadava potion to the Wise Old Man and wait for him to get into the coffin.", new WorldPoint(3088, 3255, 0));
			case "WEISS_COFFIN": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Collect the Old Man’s coffin", "Draynor Village",
				"Pick up the Old Man’s coffin. Bring combat equipment before travelling back to Weiss.", new WorldPoint(3090, 3254, 0));
			case "WEISS_CAVE_RETURN": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Enter Weiss through the cleared cave", "Weiss landing",
				"Walk through the cleared cave to reach town without climbing the rockslides again.", new WorldPoint(2859, 3967, 0));
			case "WEISS_DELIVERY": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Deliver the coffin to My Arm", "Weiss north gate",
				"Speak to My Arm while carrying the coffin and let the meeting with Mother play out.", new WorldPoint(2877, 3947, 0));
			case "WEISS_PRISON_PLAN": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Speak to My Arm after the meeting", "Weiss north gate",
				"Ask My Arm what to do after the meeting with Mother.", new WorldPoint(2877, 3947, 0));
			case "WEISS_PRISON": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Ask Boulder to let you into the prison", "Weiss north gate",
				"Bring food, prayer restoration and melee or ranged gear before speaking to Boulder.", new WorldPoint(2865, 3947, 0));
			case "WEISS_MUSHROOM": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Speak to Odd Mushroom", "Weiss prison",
				"Find Odd Mushroom in the prison and speak to him.", new WorldPoint(2852, 10332, 0));
			case "WEISS_SNOWFLAKE": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Speak to Snowflake in the prison", "Weiss prison",
				"Speak to Snowflake when you are ready for the first fight.", new WorldPoint(2852, 10334, 0));
			case "WEISS_DONT_KNOW": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Defeat Don’t Know What", "Weiss prison",
				"Use melee or ranged attacks. Protect from Missiles and keep moving to avoid the targeted rocks.", new WorldPoint(2852, 10332, 0));
			case "WEISS_FILL": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Fill a bucket for the fire", "Weiss throne room",
				"Take a bucket from the pile if needed, then fill it at the barrel by the throne room.", new WorldPoint(2869, 3933, 0));
			case "WEISS_EXTINGUISH": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Extinguish the Fire of Domination", "Weiss throne room",
				"Use the bucket of water on the Fire of Domination so that Mother can take damage.", new WorldPoint(2876, 3933, 0));
			case "WEISS_FIGHT_MOTHER": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Defeat Mother", "Weiss throne room",
				"Use melee or ranged. Protect from Missiles and keep enough distance to avoid his prayer-draining melee attack.", new WorldPoint(2876, 3933, 0));
			case "WEISS_AFTER_MY_ARM": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Speak to My Arm after the fight", "Weiss throne room",
				"Talk to My Arm after defeating Mother.", new WorldPoint(2874, 3934, 0));
			case "WEISS_AFTER_WISE": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Speak to the Wise Old Man after the fight", "Weiss throne room",
				"Talk to the Wise Old Man before leaving Weiss.", new WorldPoint(2873, 3936, 0));
			case "WEISS_AFTER_SNOW": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Ask Snowflake about growing herbs", "Weiss throne room",
				"Speak to Snowflake about setting up herb patches.", new WorldPoint(2872, 3934, 0));
			case "WEISS_DUNG": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Collect goat dung", "North-east building in Weiss",
				"Use an empty bucket to take goat dung. If needed, pick up a bucket of water here and empty it.", new WorldPoint(2888, 3944, 0));
			case "WEISS_DUNG_HAND": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Give Snowflake the goat dung", "Weiss throne room",
				"Give Snowflake the bucket of goat dung and speak to her again for the fire notes.", new WorldPoint(2872, 3934, 0));
			case "WEISS_NOTES": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Read the Weiss fire notes", "Current location",
				"Read Odd Mushroom’s fire notes. Ask Snowflake for a copy if they are missing.", new WorldPoint(2872, 3934, 0));
			case "WEISS_FINISH": return new Definition(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, "Claim the quest reward from Snowflake", "Weiss throne room",
				"Speak to Snowflake again after reading the notes to complete the quest.", new WorldPoint(2872, 3934, 0));
			case "WGS_START": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Speak to Ivy Sophista", "Taverley",
				"Accept Ivy’s request near the witch’s house.", new WorldPoint(2907, 3450, 0));
			case "WGS_ASSASSINS": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Meet Thaerisk and defeat the assassins", "Thaerisk’s house, Taverley",
				"Go upstairs, speak to Thaerisk and defeat the two assassins.", new WorldPoint(2909, 3449, 1));
			case "WGS_THAERISK": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Get Thaerisk’s instructions", "Thaerisk’s house, Taverley",
				"Speak to Thaerisk again to investigate Movario.", new WorldPoint(2909, 3449, 1));
			case "WGS_LAUNDERER": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Question the Khazard Launderer", "West of Fight Arena",
				"Wear an activated ring of charos or pay 500 coins to get the dirty shirt and the hunting lead.", new WorldPoint(2564, 3172, 0));
			case "WGS_HUNTER": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Speak to the Hunting Expert", "Feldip Hills",
				"Ask how to catch a broav. Bring a knife, a log and Mort Myre fungus.", new WorldPoint(2525, 2916, 0));
			case "WGS_TRAP": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Catch a broav", "Feldip Hills trap",
				"Build and bait the pit trap, then wait nearby for the broav to be caught.", new WorldPoint(2499, 2910, 0));
			case "WGS_BROAV": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Have the broav trained", "Feldip Hills",
				"Give the unconscious broav to the Hunting Expert.", new WorldPoint(2525, 2916, 0));
			case "WGS_SHIRT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Recover Movario’s shirt", "West of Fight Arena",
				"Ask the launderer for Movario’s dirty shirt if it is missing.", new WorldPoint(2564, 3172, 0));
			case "WGS_TRACK": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Track Movario to the broken table", "Khazard Battlefield",
				"Drop the trained broav and use the shirt on it by the broken table. Search the table once the broav squeals.", new WorldPoint(2519, 3248, 0));
			case "WGS_BASE": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Enter Movario’s base", "Khazard Battlefield",
				"Climb down through the broken table.", new WorldPoint(2519, 3249, 0));
			case "WGS_DOOR": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Solve Movario’s rune door", "Movario’s base",
				"Collect the spare runes from the chest and follow the guide to solve the rune clue. Keep at least 2 kg of weight for the library.", new WorldPoint(4210, 4978, 0));
			case "WGS_LIBRARY": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Open the library’s wired gate", "Movario’s library",
				"Follow the lit wires between the bookcases. Search the spiral staircase for traps before climbing.", new WorldPoint(4181, 4953, 0));
			case "WGS_STUDY": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Recover the first notes and unlock the staircase", "Movario’s study",
				"Search the desk and read the notes, then search the wastebasket for the ruby key and use it on the bookcase.", new WorldPoint(4178, 4955, 1));
			case "WGS_NOTES": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Recover the second volume", "Movario’s bedroom",
				"Search the bed, unlock and disarm its chest, then collect and read the notes.", new WorldPoint(4179, 4954, 2));
			case "WGS_WEIGHT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Leave through the weight puzzle", "Movario’s study",
				"Inspect the painting and balance the room’s pressure gauge before opening the exit with both volumes.", new WorldPoint(4179, 4948, 1));
			case "WGS_REPORT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Report Movario’s research", "Thaerisk’s house, Taverley",
				"Bring Thaerisk both volumes and continue his dialogue.", new WorldPoint(2909, 3449, 1));
			case "WGS_MERCENARIES": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Defeat the mercenaries", "North of McGrubor’s Wood",
				"Prepare for the two axemen and the mage, then protect the Guardians.", new WorldPoint(2657, 3501, 0));
			case "WGS_IDRIA": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Speak to Idria", "North of McGrubor’s Wood",
				"Report to Idria after the ambush.", new WorldPoint(2657, 3501, 0));
			case "WGS_AKRISAE": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Get Akrisae’s tracking orb", "White Knights’ Castle, Falador",
				"Speak to Akrisae and get the teleorb. Accept the Draynor teleport if offered.", new WorldPoint(2989, 3342, 0));
			case "WGS_SPY": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Plant the orb on the stranger", "Draynor Village",
				"Use Akrisae’s orb on the shady stranger near the bank.", new WorldPoint(3085, 3243, 0));
			case "WGS_DRAYNOR_LIFT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Take Akrisae’s lift to Draynor", "White Knights’ Castle, Falador",
				"Ask Akrisae to teleport you near the stranger in Draynor.", GuthixProgress.FALADOR);
			case "WGS_SPY_REPORT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Report the tracked stranger", "White Knights’ Castle, Falador",
				"Speak to Akrisae about the tracked stranger and continue the investigation.", new WorldPoint(2989, 3342, 0));
			case "WGS_SEED": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Get a snapdragon seed from Thaerisk", "White Knights’ Castle, Falador",
				"Ask Thaerisk for the free quest seed and accept his Port Sarim teleport if useful.", new WorldPoint(2989, 3342, 0));
			case "WGS_BETTY": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Give Betty the snapdragon seed", "Betty’s shop, Port Sarim",
				"Get Betty to place the seed on her counter and buy pink dye if needed.", new WorldPoint(3014, 3258, 0));
			case "WGS_SARIM_LIFT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Take Thaerisk’s lift to Port Sarim", "White Knights’ Castle, Falador",
				"Take the snapdragon seed and ask Thaerisk to teleport you near Betty.", GuthixProgress.FALADOR);
			case "WGS_LENS": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Enrich the seed at Betty’s counter", "Betty’s shop, Port Sarim",
				"Tint a lantern lens, use it from the doorway and collect the enriched seed from the counter.", new WorldPoint(3016, 3259, 0));
			case "WGS_PLANT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Plant the enriched snapdragon", "White Knights’ Castle rooftop",
				"Show Thaerisk the seed, then plant it in the rooftop patch.", new WorldPoint(2962, 3338, 3));
			case "WGS_RECRUIT_ORDER": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Get Idria’s recruitment list", "White Knights’ Castle, Falador",
				"Speak to Idria while the snapdragon grows.", new WorldPoint(2989, 3342, 0));
			case "WGS_LUNAR": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Switch to the Lunar spellbook", "Astral Altar, Lunar Isle",
				"Use the Astral Altar or another available Lunar spellbook switch.", new WorldPoint(2158, 3864, 0));
			case "WGS_CONTACT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Recruit the four contacts", "Current location",
				"Use NPC Contact for each remaining recruit while the snapdragon grows.", null);
			case "WGS_HARVEST": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Harvest the enriched snapdragon", "White Knights’ Castle rooftop",
				"Return to the rooftop and harvest the quest herb when the game allows it.", new WorldPoint(2962, 3338, 3));
			case "WGS_SERUM": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Prepare the super truth serum", "White Knights’ Castle, Falador",
				"Get truth serum from Thaerisk and add the enriched snapdragon.", new WorldPoint(2989, 3342, 0));
			case "WGS_INTERROGATE": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Interrogate the captured spy", "White Knights’ Castle cells",
				"Use the super truth serum and collect charcoal and papyrus to sketch the suspect.", new WorldPoint(2989, 3345, 0));
			case "WGS_SKETCH": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Sketch the suspect and brief Idria", "White Knights’ Castle, Falador",
				"Draw the suspect with the captured spy’s help, show the sketch to Idria and continue her briefing.", new WorldPoint(2989, 3342, 0));
			case "WGS_GHOMMAL": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Recruit Ghommal", "Warriors’ Guild entrance",
				"Speak to Ghommal about Lucien.", new WorldPoint(2878, 3546, 0));
			case "WGS_HARRALLAK": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Recruit Harrallak Menarous", "Warriors’ Guild entrance",
				"Speak to Harrallak about Lucien.", new WorldPoint(2868, 3546, 0));
			case "WGS_SLOANE": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Recruit Sloane", "Warriors’ Guild upper floor",
				"Go upstairs and speak to Sloane about Lucien.", new WorldPoint(2856, 3552, 1));
			case "WGS_INFILTRATION": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Get Akrisae’s infiltration briefing", "White Knights’ Castle, Falador",
				"Report the recruits to Akrisae and prepare to enter the Black Knights’ Fortress.", new WorldPoint(2989, 3342, 0));
			case "WGS_STANDARD": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Switch to the standard spellbook", "Available spellbook altar",
				"Use an available altar to switch back for Charge Orb and the Surok fight.", null);
			case "WGS_FORTRESS": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Enter the Black Knights’ Fortress", "Black Knights’ Fortress",
				"Wear the entrance disguise, push the hidden wall and inspect the carved tile in the basement.", new WorldPoint(3016, 3514, 0));
			case "WGS_CHARGE": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Open the trapdoor with Charge Orb", "Black Knights’ Fortress basement",
				"Cast a Charge Orb spell on the tile with an unpowered orb.", new WorldPoint(1867, 4234, 0));
			case "WGS_CATACOMBS": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Reach the catacomb headquarters", "Black Knights’ catacombs",
				"Follow the guide through the bridge and solid doors, opening the shortcut as you go.", new WorldPoint(3016, 3514, 0));
			case "WGS_DISGUISES": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Collect catacomb disguises and supplies", "Catacomb headquarters",
				"Defeat the knights for armour and search the wardrobe, key rack and tables. Keep spare slots for the items.", new WorldPoint(3016, 3514, 0));
			case "WGS_SILIF": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Open Silif’s cell and restore his strength", "Black Knights’ catacombs",
				"Use the cell key, give Silif a lobster and restore potion, then give him an elite black armour set.", new WorldPoint(3016, 3514, 0));
			case "WGS_ESCORT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Escort Silif to the map", "Catacomb headquarters",
				"Get Silif to follow, find the map and speak to him in the headquarters.", new WorldPoint(3016, 3514, 0));
			case "WGS_SUROK": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Defeat Surok Magis", "Catacomb headquarters",
				"Wear the Dark Squall robes to reach Surok. Use standard combat spells and prepare his special-attack counters.", new WorldPoint(3016, 3514, 0));
			case "WGS_SUROK_ORB": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Use the orb on Surok", "Catacomb headquarters",
				"Use Silif’s teleorb on the fallen Surok. Recover the orb before returning if it was left behind.", new WorldPoint(3016, 3514, 0));
			case "WGS_SILIF_REPORT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Report Surok’s defeat", "White Knights’ Castle, Falador",
				"Return to Akrisae and report what happened.", new WorldPoint(2989, 3342, 0));
			case "WGS_CELL": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Question Surok in the cell", "White Knights’ Castle cells",
				"Wear the Dark Squall robes and enter the cell. Ask Silif for replacement robes if needed.", new WorldPoint(2989, 3345, 0));
			case "WGS_TELEORB": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Use the strange teleorb", "Catacomb headquarters",
				"Collect the strange teleorb and activate it at the marked spot with a loose law rune and death rune.", new WorldPoint(3016, 3514, 0));
			case "WGS_CHAPEL": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Witness the confrontation at the chapel", "Lucien’s camp",
				"Climb the ice wall, cross the ledge and watch the cutscene.", new WorldPoint(2943, 3822, 1));
			case "WGS_CHAPEL_REPORT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Report back to Idria", "White Knights’ Castle, Falador",
				"Tell Idria what happened at the chapel.", new WorldPoint(2989, 3342, 0));
			case "WGS_LANTERN_SAPPHIRE": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Fit a sapphire to the lantern", "Current location",
				"Use a cut sapphire on an appropriate bullseye lantern.", null);
			case "WGS_LANTERN_OIL": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Fuel the sapphire lantern", "Rimmington chemist",
				"Use the lamp still with swamp tar to add oil to the sapphire lantern.", new WorldPoint(2933, 3210, 0));
			case "WGS_LANTERN_LIGHT": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Light the sapphire lantern", "Current location",
				"Light a fuelled sapphire lantern with a tinderbox at Firemaking 49.", null);
			case "WGS_MOVARIO": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Meet Movario at the chasm", "Chasm of Tears",
				"Wear the Dark Squall robes and speak to Movario above Juna.", new WorldPoint(3228, 9525, 2));
			case "WGS_ABYSS": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Enter the chasm with the light creature", "Chasm of Tears",
				"Use a lit sapphire lantern on a light creature to descend.", new WorldPoint(3228, 9525, 2));
			case "WGS_SKULL": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Open the skull passage", "Chasm of Tears",
				"Recover tools, uncover and carve the braziers, and place the elemental orbs and blocks using the guide.", new WorldPoint(3228, 9525, 2));
			case "WGS_DOLMENS": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Solve the Guthixian temple’s dolmens", "Ancient Guthixian Temple",
				"Collect the druid pouch and supplies, recharge with Bloom as needed, and finish the remaining statues.", new WorldPoint(3228, 9525, 2));
			case "WGS_BALANCE": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Defeat the Balance Elemental", "Ancient Guthixian Temple",
				"Bring all three combat styles, food and restores. Use the guide’s prayer cues.", new WorldPoint(3228, 9525, 2));
			case "WGS_STONE": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Touch the Stone of Jas", "Ancient Guthixian Temple",
				"Touch the stone and speak to Movario through the cutscene.", new WorldPoint(3228, 9525, 2));
			case "WGS_DEMONS": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Survive the Tormented Demons", "Ancient Guthixian Temple",
				"Use the Stone of Jas boost to fight the demons, or shelter behind the south-west pillar while the Guardians fight.", new WorldPoint(3228, 9525, 2));
			case "WGS_RETURN": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Leave the temple with Idria", "Ancient Guthixian Temple",
				"Ask Idria to take you back to White Knights’ Castle.", new WorldPoint(3228, 9525, 2));
			case "WGS_FINISH": return new Definition(QuestHelperQuest.WHILE_GUTHIX_SLEEPS, "Claim the reward at White Knights’ Castle", "White Knights’ Castle, Falador",
				"Speak to the quest party after returning to Falador.", new WorldPoint(2989, 3342, 0));
			case "WLB_START": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Talk to Rat Burgiss", "South of Varrock",
				"Agree to recover his papers and collect the folder.", new WorldPoint(3266, 3333, 0));
			case "WLB_FOLDER": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Recover the folder from Rat Burgiss", "South of Varrock",
				"Ask Rat to replace the missing folder before collecting any more papers.", new WorldPoint(3266, 3333, 0));
			case "WLB_OUTLAWS": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Recover Rat’s remaining papers", "Outlaw camp west of the Grand Exchange",
				"Defeat outlaws for the missing papers and add each paper to the folder.", new WorldPoint(3118, 3472, 0));
			case "WLB_FILE": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Put Rat’s papers into the folder", "Inventory",
				"Use the recovered papers on Rat’s folder.", null);
			case "WLB_DOCUMENTS": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Return the completed folder", "South of Varrock",
				"Give Rat the filled folder and collect the letter to Surok.", new WorldPoint(3266, 3333, 0));
			case "WLB_SUROK": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Speak to Surok Magis", "Varrock Palace library",
				"Speak to Surok, hand over Rat’s letter and collect the wand and diary.", new WorldPoint(3211, 3493, 0));
			case "WLB_WAND": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Recover the wand from Surok", "Varrock Palace library",
				"Ask Surok for another wand and diary if needed.", new WorldPoint(3211, 3493, 0));
			case "WLB_TUNNEL": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Take the Tunnel of Chaos", "Saradomin statue east of Varrock",
				"Read the diary. If the statue is sealed, get a bronze pickaxe from Anna Jones and excavate it at base Mining 42. Use the tunnel portal and descend the maze.", WhatLiesProgress.STATUE);
			case "WLB_RIFT": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Use the Guardian of Chaos", "Guardians of the Rift",
				"Enter through the Wizards’ Tower basement portal or the minigame teleport. Use an active Guardian of Chaos or a Chaos portal talisman.", WhatLiesProgress.TOWER);
			case "WLB_ABYSS": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Reach the Chaos Altar through the Abyss", "Mage of Zamorak, north of Edgeville",
				"The Abyss entrance is in the Wilderness. Ask the mage to teleport you, then enter the Chaos rift from the inner ring.", new WorldPoint(3104, 3557, 0));
			case "WLB_RUINS": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Enter the Chaos ruins", "Chaos ruins south-east of the Dark Warriors’ Fortress",
				"Cross the Wilderness with a compatible talisman or tiara and descend the maze to the altar.", new WorldPoint(3059, 3590, 0));
			case "WLB_MAZE": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Descend to the Chaos Altar", "Chaos maze",
				"Follow the ladders down through the maze to the altar.", null);
			case "WLB_INFUSE": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Infuse Surok’s wand at the altar", "Chaos Altar",
				"Use the wand on the Chaos Altar with 15 chaos runes in your inventory.", WhatLiesProgress.ALTAR);
			case "WLB_HAND_WAND": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Bring Surok the infused wand and bowl", "Varrock Palace library",
				"Give Surok the infused wand and an empty bowl.", new WorldPoint(3211, 3493, 0));
			case "WLB_REPORT": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Report to Rat Burgiss", "South of Varrock",
				"Bring Surok’s letter to Rat and finish the instructions for contacting Zaff.", new WorldPoint(3266, 3333, 0));
			case "WLB_ZAFF": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Get the Beacon ring from Zaff", "Varrock staff shop",
				"Tell Zaff that Rat sent you and collect the Beacon ring.", new WorldPoint(3202, 3434, 0));
			case "WLB_REPLACE_RING": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Recover a Beacon ring from Zaff", "Varrock staff shop",
				"Ask Zaff to replace the Beacon ring before fighting King Roald.", new WorldPoint(3202, 3434, 0));
			case "WLB_ROALD": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Find Surok and stop King Roald", "Varrock Palace library",
				"Fight King Roald until the game tells you to summon Zaff, then operate the Beacon ring.", new WorldPoint(3211, 3493, 0));
			case "WLB_FINISH": return new Definition(QuestHelperQuest.WHAT_LIES_BELOW, "Finish the report to Rat Burgiss", "South of Varrock",
				"Talk to Rat after Zaff has stopped Surok.", new WorldPoint(3266, 3333, 0));
			case "WANTED_START": return new Definition(QuestHelperQuest.WANTED, "Ask about a Temple Knight assignment", "Falador Park",
				"Ask Sir Tiffy Cashien for a job.", new WorldPoint(2997, 3373, 0));
			case "WANTED_SQUIRE": return new Definition(QuestHelperQuest.WANTED, "Speak to Sir Amik about becoming a squire", "White Knights’ Castle",
				"Ask Sir Amik to join the White Knights and decline the squire position.", new WorldPoint(2955, 3339, 0));
			case "WANTED_TIFFY": return new Definition(QuestHelperQuest.WANTED, "Report back to Sir Tiffy", "Falador Park",
				"Ask Sir Tiffy about the assignment again.", new WorldPoint(2997, 3373, 0));
			case "WANTED_AMIK": return new Definition(QuestHelperQuest.WANTED, "Return to Sir Amik", "White Knights’ Castle",
				"Speak to Sir Amik about your assignment.", new WorldPoint(2955, 3339, 0));
			case "WANTED_ASSIGN": return new Definition(QuestHelperQuest.WANTED, "Get your assignment from Sir Tiffy", "Falador Park",
				"Report back to Sir Tiffy and ask about the assignment.", new WorldPoint(2997, 3373, 0));
			case "WANTED_ORB": return new Definition(QuestHelperQuest.WANTED, "Get a Commorb", "Falador Park",
				"Bring the three components for a Commorb or pay Sir Tiffy 10,000 coins.", new WorldPoint(2997, 3373, 0));
			case "WANTED_SAVANT": return new Definition(QuestHelperQuest.WANTED, "Get your instructions from Savant", "Current location",
				"Use Contact on the Commorb and finish the assignment dialogue.", null);
			case "WANTED_DAQUARIUS": return new Definition(QuestHelperQuest.WANTED, "Investigate Lord Daquarius", "Black Knights’ base, Taverley Dungeon",
				"Speak to Lord Daquarius before fighting a Black Knight.", new WorldPoint(2884, 3397, 0));
			case "WANTED_KNIGHT": return new Definition(QuestHelperQuest.WANTED, "Defeat a Black Knight for the investigation", "Black Knights’ base, Taverley Dungeon",
				"Defeat a Black Knight here and speak to Daquarius again before leaving.", new WorldPoint(2884, 3397, 0));
			case "WANTED_DEBRIEF": return new Definition(QuestHelperQuest.WANTED, "Follow up with Lord Daquarius", "Black Knights’ base, Taverley Dungeon",
				"Tell Lord Daquarius what happened and finish the dialogue.", new WorldPoint(2884, 3397, 0));
			case "WANTED_ESSENCE": return new Definition(QuestHelperQuest.WANTED, "Get the Zamorak mage’s tip", "Chaos Temple, Varrock",
				"Talk to the Mage of Zamorak with 20 unnoted essence of one type. Remove any Guthix or Saradomin equipment.", new WorldPoint(3258, 3388, 0));
			case "WANTED_CANIFIS": return new Definition(QuestHelperQuest.WANTED, "Make the first Commorb scan", "Canifis",
				"Finish Savant’s call, then scan in Canifis. If the call was interrupted, leave the town and re-enter.", new WorldPoint(3485, 3481, 0));
			case "WANTED_GUILD": return new Definition(QuestHelperQuest.WANTED, "Scan inside the Champions’ Guild", "Champions’ Guild",
				"Follow the blue cape clue and scan inside the guild.", new WorldPoint(3190, 3359, 0));
			case "WANTED_MINE": return new Definition(QuestHelperQuest.WANTED, "Scan in the Dorgeshuun mine", "Dorgeshuun mine",
				"Bring a light source. Ask Kazgar in Lumbridge to take you into the mine, then scan near the Dorgesh-Kaan entrance.", new WorldPoint(3209, 3216, 0));
			case "WANTED_MUSA": return new Definition(QuestHelperQuest.WANTED, "Scan at Musa Point", "Musa Point",
				"Scan with the Commorb on Musa Point.", new WorldPoint(2916, 3160, 0));
			case "WANTED_DRAYNOR": return new Definition(QuestHelperQuest.WANTED, "Scan near Diango", "Draynor Market",
				"Scan with the Commorb in Draynor Market.", new WorldPoint(3082, 3249, 0));
			case "WANTED_GOBLIN": return new Definition(QuestHelperQuest.WANTED, "Scan in Goblin Village", "Goblin Village",
				"Scan with the Commorb in Goblin Village.", new WorldPoint(2956, 3506, 0));
			case "WANTED_ARDOUGNE": return new Definition(QuestHelperQuest.WANTED, "Scan in Ardougne Market", "Ardougne Market",
				"Scan with the Commorb in the market.", new WorldPoint(2662, 3305, 0));
			case "WANTED_TREE": return new Definition(QuestHelperQuest.WANTED, "Scan in the Grand Tree", "Grand Tree",
				"Scan with the Commorb inside the Grand Tree.", new WorldPoint(2465, 3496, 0));
			case "WANTED_SHRINE": return new Definition(QuestHelperQuest.WANTED, "Scan at Scorpius’s shrine", "Shrine of Scorpius",
				"Scan with the Commorb north of the Observatory.", new WorldPoint(2465, 3227, 0));
			case "WANTED_ALI": return new Definition(QuestHelperQuest.WANTED, "Scan near Ali Morrisane", "Al Kharid",
				"Scan with the Commorb near Ali Morrisane.", new WorldPoint(3304, 3211, 0));
			case "WANTED_WIZARDS": return new Definition(QuestHelperQuest.WANTED, "Scan in the Wizards’ Tower", "Wizards’ Tower",
				"Scan with the Commorb inside the Wizards’ Tower.", new WorldPoint(3109, 3164, 0));
			case "WANTED_BRIMHAVEN": return new Definition(QuestHelperQuest.WANTED, "Scan inside the Brimhaven pub", "Brimhaven",
				"Scan with the Commorb inside the pub.", new WorldPoint(2795, 3162, 0));
			case "WANTED_CASTLE_WARS": return new Definition(QuestHelperQuest.WANTED, "Scan at Castle Wars", "Castle Wars",
				"Scan with the Commorb at Castle Wars.", new WorldPoint(2441, 3090, 0));
			case "WANTED_RELLEKKA": return new Definition(QuestHelperQuest.WANTED, "Scan in Rellekka", "Rellekka",
				"Scan with the Commorb in Rellekka.", new WorldPoint(2660, 3657, 0));
			case "WANTED_WOOD": return new Definition(QuestHelperQuest.WANTED, "Scan in McGrubor’s Wood", "McGrubor’s Wood",
				"Enter through the loose railing or use an available fairy ring, then scan.", new WorldPoint(2662, 3500, 0));
			case "WANTED_TOWER": return new Definition(QuestHelperQuest.WANTED, "Scan at the Slayer Tower", "Slayer Tower",
				"Scan with the Commorb at the Slayer Tower.", new WorldPoint(3428, 3537, 0));
			case "WANTED_YANILLE": return new Definition(QuestHelperQuest.WANTED, "Scan inside the Dragon Inn", "Yanille",
				"Scan with the Commorb inside the Dragon Inn.", new WorldPoint(2551, 3081, 0));
			case "WANTED_SWAMP": return new Definition(QuestHelperQuest.WANTED, "Scan in the Lumbridge Swamp caves", "Lumbridge Swamp caves",
				"Bring a light source and scan near the entrance to the Tears of Guthix cavern.", new WorldPoint(3169, 3172, 0));
			case "WANTED_SOLUS": return new Definition(QuestHelperQuest.WANTED, "Confront Solus Dellagar", "Rune essence mine",
				"Use an essence-mine teleport provider, such as Aubury, and defeat Solus in the instance.", new WorldPoint(3253, 3402, 0));
			case "WANTED_HAT": return new Definition(QuestHelperQuest.WANTED, "Recover Solus’s hat", "Current location",
				"Contact Savant through the Commorb and ask about the current assignment to recover the hat.", null);
			case "WANTED_FINISH": return new Definition(QuestHelperQuest.WANTED, "Show Sir Amik Solus’s hat", "White Knights’ Castle",
				"Show Sir Amik the hat in the western tower to claim the reward.", new WorldPoint(2955, 3339, 0));
			case "WANTED_RECLAIM": return new Definition(QuestHelperQuest.WANTED, "Replace the lost Commorb", "Falador Park",
				"Ask Sir Tiffy Cashien to lend you his Commorb.", new WorldPoint(2997, 3373, 0));
			default: throw unknown(name);
		}
	}

	private static Definition whDefinitions(String name)
	{
		switch (name)
		{
			case "WH_START": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Speak to the boy", "Taverley",
				"Speak to the boy next to the hedge about his missing ball.", new WorldPoint(2928, 3456, 0));
			case "WH_KEY": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Recover the house key", "Taverley witch’s house",
				"Look under the pot just north of the front door.", new WorldPoint(2900, 3474, 0));
			case "WH_ENTER": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Enter the witch’s house", "Taverley witch’s house",
				"Use the door key to enter the house.", new WorldPoint(2900, 3473, 0));
			case "WH_MAGNET": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Get the magnet from the basement", "Witch’s basement",
				"Wear suitable gloves to pass the basement gate and search the cupboard for the magnet.", new WorldPoint(2898, 9874, 0));
			case "WH_MOUSE": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Unlock the garden with the mouse", "Taverley witch’s house",
				"Lure the mouse with cheese and use the magnet on it before it disappears.", new WorldPoint(2903, 3466, 0));
			case "WH_DIARY": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Read the witch’s diary", "Taverley witch’s house",
				"Read the entire diary on the table before searching the garden fountain.", new WorldPoint(2904, 3470, 0));
			case "WH_FOUNTAIN": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Search the garden fountain", "Taverley witch’s garden",
				"Use the perimeter and hedges to avoid the witch. Search the fountain for the shed key.", new WorldPoint(2910, 3471, 0));
			case "WH_SHED": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Open the garden shed", "Taverley witch’s garden",
				"Use the shed key to open the shed when it is locked.", new WorldPoint(2934, 3463, 0));
			case "WH_EXPERIMENT": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Defeat the four forms of the experiment", "Witch’s garden shed",
				"Defeat all four forms in one visit. The fight resets if you leave.", new WorldPoint(2935, 3463, 0));
			case "WH_BALL": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Collect the ball", "Witch’s garden shed",
				"Pick up the ball. A teleport can avoid crossing the garden again.", new WorldPoint(2935, 3460, 0));
			case "WH_FINISH": return new Definition(QuestHelperQuest.WITCHS_HOUSE, "Return the ball to the boy", "Taverley",
				"Give the ball to the boy to complete the quest.", new WorldPoint(2928, 3456, 0));
			default: throw unknown(name);
		}
	}

	private static Definition ragThirdDefinitions(String name)
	{
		switch (name)
		{
			case "RAG3_START": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Speak to the Odd Old Man", "Silvarea",
				"Ask the Odd Old Man about his displays.", new WorldPoint(3361, 3506, 0));
			case "RAG3_COW": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Collect a first quest bone", "Lumbridge cow field",
				"Defeat a cow for the first quest bone. A different eligible bone may already count.", new WorldPoint(3255, 3263, 0));
			case "RAG3_CHICKEN": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Collect a second quest bone", "Lumbridge chicken farm",
				"Defeat a chicken for the second quest bone. The journal advances when two different eligible bones count.", new WorldPoint(3232, 3294, 0));
			case "RAG3_RETURN": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Return to the Odd Old Man", "Silvarea",
				"Tell the Odd Old Man you have had enough of collecting bones.", new WorldPoint(3361, 3506, 0));
			case "RAG3_ILLUSION": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Continue the death illusion", "Death’s illusion",
				"Follow the guide through the current scene and its dialogue.", null);
			case "RAG3_DEATH": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Speak to Death", "Death’s office",
				"Speak to Death to continue the illusion.", new WorldPoint(3179, 5727, 0));
			case "RAG3_ROMEO": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Speak to Romeo", "Void",
				"Speak to Romeo when he appears.", new WorldPoint(3299, 5914, 1));
			case "RAG3_TUTORIAL": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Follow the illusion lessons", "Illusion of Tutorial Island",
				"Follow the instructors through the current lesson.", new WorldPoint(1375, 4631, 0));
			case "RAG3_CAMDOZAAL": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Resolve the Camdozaal scene", "Illusion of Camdozaal",
				"Help King Roald or speak to Traiborn, as indicated by the guide.", new WorldPoint(2954, 5800, 0));
			case "RAG3_WIZARDS": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Resolve the Wizards’ Tower scene", "Illusion of the Wizards’ Tower",
				"Follow the current dialogue or encounter, then take Sedridor’s staff when it becomes available.", new WorldPoint(3116, 9564, 0));
			case "RAG3_TOLNA": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Break the Tolna scene", "Tolna’s illusion",
				"Follow the current scene. Use Sedridor’s staff against the heads when the guide indicates you have it.", null);
			case "RAG3_PIT": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Enter the Ancient Asylum", "Illusion pit",
				"Jump into the pit after breaking the illusion.", null);
			case "RAG3_REENTER": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Ask to return to the asylum", "Silvarea",
				"Talk to the Odd Old Man to return to the asylum. Restock combat supplies first if needed.", new WorldPoint(3361, 3506, 0));
			case "RAG3_CREATURE": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Speak to the Horrifying Creature", "Ancient Asylum",
				"Talk to the creature in the north-west chamber.", new WorldPoint(1359, 4785, 0));
			case "RAG3_STONE1": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Destroy the first gatestone", "Ancient Asylum",
				"Destroy the gatestone near the Horrifying Creature.", new WorldPoint(1364, 4790, 0));
			case "RAG3_DESK": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Search the asylum desk", "Ancient Asylum",
				"Take the asylum key and recover earmuffs if you need ear protection.", new WorldPoint(1353, 4787, 0));
			case "RAG3_BANSHEE": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Defeat the Ancient Banshee", "Ancient Asylum",
				"Equip ear protection and use the asylum key for the eastern chamber.", new WorldPoint(1379, 4781, 0));
			case "RAG3_STONE2": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Destroy the second gatestone", "Ancient Asylum",
				"Destroy the second gatestone in the eastern chamber.", new WorldPoint(1384, 4789, 0));
			case "RAG3_LOCK": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Open the combination door", "Ancient Asylum",
				"Use the guide to open the locked door in the south-east.", new WorldPoint(1400, 4746, 0));
			case "RAG3_STONE3": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Destroy the third gatestone", "Ancient Asylum",
				"Destroy the gatestone behind the combination door.", new WorldPoint(1397, 4745, 0));
			case "RAG3_STONE4": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Destroy the final gatestone", "Ancient Asylum",
				"Follow the marked path around the shadows to the final gatestone.", new WorldPoint(1356, 4739, 0));
			case "RAG3_DESCEND": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Descend to the Skeletal Horror", "Ancient Asylum",
				"Climb down the northern stairs with combat supplies ready.", new WorldPoint(1371, 4790, 0));
			case "RAG3_BOSS": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Defeat the Skeletal Horror", "Ancient Asylum",
				"Follow the guide for the boss and move off the rifts as they appear.", new WorldPoint(1374, 4830, 0));
			case "RAG3_FINISH": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Finish with the Odd Old Man", "Silvarea",
				"Speak to the Odd Old Man to complete the quest and receive the lamps.", new WorldPoint(3361, 3506, 0));
			case "RAG3_PRAYER": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Use the Prayer lamp", "Inventory",
				"Use the reward lamp for 10,000 Prayer XP.", null);
			case "RAG3_SLAYER": return new Definition(QuestHelperQuest.RAG_AND_BONE_MAN_III, "Use the Slayer lamp", "Inventory",
				"Use the reward lamp for 10,000 Slayer XP.", null);
			default: throw unknown(name);
		}
	}

	private static Definition miscDefinitions(String name)
	{
		switch (name)
		{
			case "THR_FLOWERS": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Get flowers for the royal heir", "Miscellania market",
				"Buy flowers from the Flower Girl if you do not already have suitable flowers.", new WorldPoint(2511, 3865, 0));
			case "THR_START": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Speak to King Vargas", "Miscellania Castle",
				"Ask King Vargas about becoming regent and choose a royal heir to befriend or court.", new WorldPoint(2501, 3860, 1));
			case "THR_COURT": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Gain the heir’s trust", "Miscellania Castle",
				"Talk to the heir and follow the guide’s dialogue, flowers and emote steps.", new WorldPoint(2502, 3860, 1));
			case "THR_CAKE": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Give Brand a cake", "Miscellania Castle",
				"Give Prince Brand a cake when the guide indicates he is ready.", new WorldPoint(2502, 3852, 1));
			case "THR_BOW": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Give Astrid a bow", "Miscellania Castle",
				"Give Princess Astrid an accepted shortbow or longbow.", new WorldPoint(2502, 3867, 1));
			case "THR_RING": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Finish the agreement with the heir", "Miscellania Castle",
				"Follow the final dialogue and emote, then offer an accepted ring.", new WorldPoint(2502, 3860, 1));
			case "THR_SIGRID": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Open talks with Queen Sigrid", "Etceteria Castle",
				"Speak to Queen Sigrid about peace.", new WorldPoint(2612, 3875, 1));
			case "THR_VARGAS": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Report Sigrid’s terms to Vargas", "Miscellania Castle",
				"Return to King Vargas with Sigrid’s terms.", new WorldPoint(2501, 3860, 1));
			case "THR_SIGRID_TERMS": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Ask Sigrid about a treaty", "Etceteria Castle",
				"Speak to Queen Sigrid again to learn what remains to settle.", new WorldPoint(2612, 3875, 1));
			case "THR_ANTHEM": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Get Prince Brand’s anthem", "Miscellania Castle",
				"Ask Brand for an anthem, or replace the draft if you lost it.", new WorldPoint(2502, 3852, 1));
			case "THR_TRANSLATE": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Have Ghrim rewrite the anthem", "Miscellania Castle",
				"Take Brand’s draft anthem to Advisor Ghrim.", new WorldPoint(2499, 3857, 1));
			case "THR_TREATY": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Give Sigrid the revised anthem", "Etceteria Castle",
				"Deliver the revised anthem and obtain the treaty.", new WorldPoint(2612, 3875, 1));
			case "THR_REPORT": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Take the treaty to King Vargas", "Miscellania Castle",
				"Give King Vargas the treaty.", new WorldPoint(2501, 3860, 1));
			case "THR_NIB": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Get a giant nib", "Miscellania smithy",
				"Give Derrik an iron bar for a giant nib.", new WorldPoint(2550, 3895, 0));
			case "THR_PEN": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Make the giant pen", "Inventory",
				"Use the giant nib on ordinary logs.", null);
			case "THR_PEN_REPORT": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Give Vargas the giant pen", "Miscellania Castle",
				"Hand King Vargas the completed pen.", new WorldPoint(2501, 3860, 1));
			case "THR_MINE": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Raise approval by mining coal", "Miscellania mine",
				"Mine at the kingdom coal rocks until Ghrim reports at least 75% approval.", new WorldPoint(2537, 3894, 0));
			case "THR_CHOP": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Raise approval by chopping maples", "Miscellania maple trees",
				"Chop the kingdom maples until approval reaches 75%.", new WorldPoint(2534, 3863, 0));
			case "THR_APPROVAL": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Raise approval by buying flowers", "Miscellania market",
				"Buy mixed flowers one at a time until approval reaches 75%. Check progress with Ghrim.", new WorldPoint(2511, 3865, 0));
			case "THR_FINISH": return new Definition(QuestHelperQuest.THRONE_OF_MISCELLANIA, "Finish with King Vargas", "Miscellania Castle",
				"Speak to King Vargas once public approval reaches 75%.", new WorldPoint(2501, 3860, 1));
			case "ROY_START": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Speak to Advisor Ghrim", "Miscellania Castle",
				"Ask Advisor Ghrim what has been happening in the kingdom.", new WorldPoint(2499, 3857, 1));
			case "ROY_PARTNER": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Speak to the royal heir", "Miscellania Castle",
				"Speak to Astrid or Brand, according to your choice in Throne of Miscellania.", new WorldPoint(2502, 3860, 1));
			case "ROY_VARGAS": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Ask Vargas about the thefts", "Miscellania Castle",
				"Speak to King Vargas to start the investigation.", new WorldPoint(2501, 3860, 1));
			case "ROY_GARDENER": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Speak to Gardener Gunnhild", "Miscellania Castle grounds",
				"Ask Gunnhild about the missing goods.", new WorldPoint(2527, 3855, 0));
			case "ROY_SIGRID": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Discuss the thefts with Sigrid", "Etceteria Castle",
				"Talk to Queen Sigrid about the reports.", new WorldPoint(2612, 3875, 1));
			case "ROY_MATILDA": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Speak to Matilda", "Etceteria Castle grounds",
				"Ask Matilda about the thefts.", new WorldPoint(2606, 3869, 0));
			case "ROY_REPORT_EAST": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Report to Sigrid", "Etceteria Castle",
				"Tell Queen Sigrid what you learnt.", new WorldPoint(2612, 3875, 1));
			case "ROY_REPORT_WEST": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Report to King Vargas", "Miscellania Castle",
				"Tell King Vargas about the investigation.", new WorldPoint(2501, 3860, 1));
			case "ROY_GHRIM": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Ask Ghrim about the sailor", "Miscellania Castle",
				"Talk to Advisor Ghrim to continue the investigation.", new WorldPoint(2499, 3857, 1));
			case "ROY_SAILOR": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Ask the island sailor about the thefts", "Miscellania docks",
				"Speak to the sailor on the Miscellania docks.", new WorldPoint(2578, 3845, 0));
			case "ROY_SCROLL": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Collect the letter of authority", "Miscellania Castle",
				"Ask King Vargas for the scroll that allows dungeon entry.", new WorldPoint(2501, 3860, 1));
			case "ROY_ENTER": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Enter the Miscellania dungeon", "Miscellania Castle grounds",
				"Show the scroll on the first visit and descend the courtyard ladder.", new WorldPoint(2509, 3846, 0));
			case "ROY_DONAL": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Speak to Donal", "Miscellania dungeon",
				"Find Donal in the underground pub and ask for the mining prop.", new WorldPoint(2528, 10257, 0));
			case "ROY_CREVICE": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Open the crevice", "Miscellania dungeon",
				"Fit Donal’s mining prop if needed, then enter the crevice.", new WorldPoint(2505, 10281, 0));
			case "ROY_SCAFFOLD": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Repair the lift scaffold", "Lift chamber",
				"Use parts from the crates and the guide to resume the scaffold and platform repair.", new WorldPoint(2508, 10286, 0));
			case "ROY_FUEL": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Fuel the lift engine", "Lift chamber",
				"Read the lift manual and add the outstanding coal.", new WorldPoint(2508, 10287, 0));
			case "ROY_LIFT": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Take the repaired lift", "Lift chamber",
				"Take spare rope for the later swing and use the lift.", new WorldPoint(2508, 10288, 0));
			case "ROY_TUNNEL": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Enter the tunnel", "Plank chamber",
				"Take a plank in the lift room and enter the small tunnel.", new WorldPoint(2511, 10287, 1));
			case "ROY_SWING": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Cross the water", "Dungeon water crossing",
				"Attach a spare rope if needed and swing over the water.", new WorldPoint(2540, 10299, 0));
			case "ROY_FIRE1": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Search the first fire", "Dungeon path",
				"Search the remains for the first diary chapter.", new WorldPoint(2555, 10295, 0));
			case "ROY_FIRE2": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Search the second fire", "Dungeon path",
				"Use the plank over the rocks and search the next fire.", new WorldPoint(2534, 10281, 0));
			case "ROY_FIRE3": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Search the third fire", "Dungeon path",
				"Search the remains for the next diary chapter.", new WorldPoint(2555, 10279, 0));
			case "ROY_FIRE4": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Search the fourth fire", "Dungeon path",
				"Search the remains for the next diary chapter.", new WorldPoint(2548, 10261, 0));
			case "ROY_FIRE5": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Search the fifth fire", "Dungeon path",
				"Search the last fire and read the complete diary.", new WorldPoint(2573, 10246, 0));
			case "ROY_DIARY": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Read the complete burnt diary", "Inventory",
				"Read the assembled diary to continue.", null);
			case "ROY_KIDS": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Find Armod", "Sea snake caves",
				"Enter the crevice beyond the path and speak to Armod.", new WorldPoint(2572, 10277, 0));
			case "ROY_BOSS": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Defeat the Giant Sea Snake", "Sea snake chamber",
				"Bring food and a poison cure. Keep your Slayer level at least 40 during the encounter.", new WorldPoint(2615, 10280, 0));
			case "ROY_ESCAPE": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Leave the dungeon with the box", "Etceteria exit",
				"Pick up the heavy box if it is still on the ground. Leave the boss chamber and climb the exit rope.", new WorldPoint(2618, 10265, 0));
			case "ROY_RECOVER_BOX": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Recover the heavy box", "Etceteria dungeon entrance",
				"Speak to the guard outside the dungeon to recover the box left behind after the fight.", new WorldPoint(2612, 3868, 0));
			case "ROY_BOX": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Give Sigrid the heavy box", "Etceteria Castle",
				"Give the recovered box to Queen Sigrid for her letter and 20,000 GP.", new WorldPoint(2612, 3875, 1));
			case "ROY_FINISH": return new Definition(QuestHelperQuest.ROYAL_TROUBLE, "Deliver Sigrid’s letter to Vargas", "Miscellania Castle",
				"Return to King Vargas with the letter to finish Royal Trouble.", new WorldPoint(2501, 3860, 1));
			default: throw unknown(name);
		}
	}

	private static Definition mountainDefinitions(String name)
	{
		switch (name)
		{
			case "MD_ENTER": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Enter the Mountain Camp", "Cliff west of Mountain Camp",
				"Use a rope on the boulder to descend into the camp.", new WorldPoint(2766, 3667, 0));
			case "MD_HAMAL": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Speak to Hamal the Chieftain", "Mountain Camp",
				"Offer to look for Hamal’s missing daughter.", new WorldPoint(2810, 3672, 0));
			case "MD_MUD": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Collect mud for the lakeside tree", "Mountain Camp",
				"Take mud from the roots at the bubbling pond. Swamp paste also works.", new WorldPoint(2805, 3661, 0));
			case "MD_POLE": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Collect a pole", "Mountain Camp goat pen",
				"Take the pole near Jokul, or use a compatible staff you already have.", new WorldPoint(2813, 3685, 0));
			case "MD_TREE": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Climb onto the first lake island", "Shining Pool",
				"Rub the mud onto the tall tree if needed, climb it, and cross the branch.", new WorldPoint(2772, 3681, 0));
			case "MD_VAULT": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Pole-vault to the second island", "Shining Pool",
				"Use the pole or an accepted staff on the rocks.", new WorldPoint(2773, 3688, 0));
			case "MD_BRIDGE": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Cross to the Shining Pool island", "Shining Pool",
				"Use the plank on the flat stone and keep it for later visits.", new WorldPoint(2775, 3691, 0));
			case "MD_SPIRIT": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Listen to Asleif", "Shining Pool",
				"Listen to the bubbling pool and offer to help the camp.", new WorldPoint(2781, 3689, 0));
			case "MD_LEAVE": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Return to the shore", "Shining Pool",
				"Use the plank to cross the flat stone back towards the camp.", new WorldPoint(2777, 3691, 0));
			case "MD_REQUESTS": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Ask Hamal about peace and food", "Mountain Camp",
				"Ask Hamal about the dispute and how to find food for the camp.", new WorldPoint(2810, 3672, 0));
			case "MD_JOKUL": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Ask Jokul about food", "Mountain Camp",
				"Ask Jokul where to find a new food source.", new WorldPoint(2812, 3680, 0));
			case "MD_SVIDI": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Find Svidi", "Path east of Rellekka",
				"Find Svidi and ask what would let him enter Rellekka safely.", new WorldPoint(2717, 3666, 0));
			case "MD_BRUNDT": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Ask Brundt for safe passage", "Rellekka longhall",
				"Speak to Brundt about Svidi and the ancient rock.", new WorldPoint(2658, 3669, 0));
			case "MD_ROCK": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Take a piece of the ancient rock", "Mountain Camp",
				"Use a pickaxe on the ancient rock in the southern tent.", new WorldPoint(2799, 3660, 0));
			case "MD_GUARANTEE": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Exchange the rock for a guarantee", "Rellekka longhall",
				"Give Brundt the rock fragment and obtain the written guarantee.", new WorldPoint(2658, 3669, 0));
			case "MD_DELIVER": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Give Svidi the guarantee", "Path east of Rellekka",
				"Give Svidi Brundt’s guarantee of safe passage.", new WorldPoint(2717, 3666, 0));
			case "MD_FRUIT": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Pick a white pearl fruit", "White Wolf Mountain",
				"Wear suitable gloves and pick a white pearl fruit from the thorny bush.", new WorldPoint(2849, 3497, 0));
			case "MD_PEEL": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Eat the white pearl fruit", "Inventory",
				"Eat the fruit to recover the white pearl seed.", null);
			case "MD_SEED": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Give Hamal the white pearl seed", "Mountain Camp",
				"Show Hamal a new source of food for the camp.", new WorldPoint(2810, 3672, 0));
			case "MD_REPORT": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Report the peace agreement", "Mountain Camp",
				"Tell Hamal that Svidi can enter Rellekka safely.", new WorldPoint(2810, 3672, 0));
			case "MD_POOL_BACK": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Return to Asleif at the pool", "Shining Pool",
				"Use the tall tree, pole and plank to reach the centre island, then speak to Asleif.", new WorldPoint(2781, 3689, 0));
			case "MD_NORTH_EXIT": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Leave the lake for the cave", "Shining Pool",
				"Cross towards the north shore to reach the Kendal’s cave.", new WorldPoint(2777, 3691, 0));
			case "MD_CAVE": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Enter the Kendal’s lair", "Mountain Camp north path",
				"Chop through the dead trees blocking the cave entrance.", new WorldPoint(2809, 3703, 0));
			case "MD_KENDAL": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Confront the Kendal", "Kendal’s Lair",
				"Speak to the Kendal and follow the dialogue into the confrontation.", new WorldPoint(2788, 10081, 0));
			case "MD_FIGHT": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Defeat the Kendal", "Kendal’s Lair",
				"Defeat the Kendal and leave space for the bearhead and Asleif’s remains.", new WorldPoint(2788, 10081, 0));
			case "MD_CORPSE": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Recover Asleif’s remains", "Kendal’s Lair",
				"Pick up Asleif’s remains in the south-eastern part of the cavern.", new WorldPoint(2784, 10078, 0));
			case "MD_BODY_REPORT": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Bring Asleif’s remains to Hamal", "Mountain Camp",
				"Return to Hamal with her remains and ask about a burial.", new WorldPoint(2810, 3672, 0));
			case "MD_STONES": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Collect muddy rocks", "Mountain Camp goat pen",
				"Collect the outstanding muddy rocks for the cairn. You need five in total.", new WorldPoint(2813, 3685, 0));
			case "MD_NECKLACE": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Ask Ragnar for Asleif’s necklace", "Mountain Camp",
				"Speak to Ragnar for Asleif’s necklace.", new WorldPoint(2766, 3676, 0));
			case "MD_BURY": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Bury Asleif on the lake island", "Shining Pool",
				"Use the tree, pole and plank if needed, then bury Asleif with her necklace.", new WorldPoint(2782, 3694, 0));
			case "MD_FINISH": return new Definition(QuestHelperQuest.MOUNTAIN_DAUGHTER, "Build Asleif’s cairn", "Shining Pool",
				"Use the five muddy rocks on the burial mound to complete the quest.", new WorldPoint(2783, 3694, 0));
			default: throw unknown(name);
		}
	}

	private static Definition elementalWorkshopOneDefinitions(String name)
	{
		switch (name)
		{
			case "EW1_BOOK": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Find the battered book", "Seers’ Village",
				"Search the bookcase south-west of the bank.", new WorldPoint(2716, 3482, 0));
			case "EW1_READ": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Read the battered book", "Inventory",
				"Read the battered book to learn about the workshop.", null);
			case "EW1_SLASH": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Open the book to recover the key", "Inventory",
				"Use a knife or slash weapon on the battered book. Keep the slashed book and key.", null);
			case "EW1_KEY": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Replace the battered key", "Seers’ Village",
				"Search the original bookcase for another battered key.", new WorldPoint(2716, 3482, 0));
			case "EW1_SLASHED_BOOK": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Replace the slashed book", "Seers’ Village",
				"Search the original bookcase for another slashed book before smithing the shield.", new WorldPoint(2716, 3482, 0));
			case "EW1_ENTER": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Open the Elemental Workshop", "Seers’ Village smithy",
				"Use the battered key or its steel key ring at the odd wall, then descend the stairs.", new WorldPoint(2711, 3498, 0));
			case "EW1_WATER_EAST": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Open the east water control", "Elemental Workshop",
				"Turn the east water control in the north room before the west one.", new WorldPoint(2711, 3498, 0));
			case "EW1_WATER_RESET": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Close the west water control", "Elemental Workshop",
				"Close the west control before turning on the east control.", new WorldPoint(2711, 3498, 0));
			case "EW1_WATER_WEST": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Open the west water control", "Elemental Workshop",
				"Turn the west water control after setting the east control.", new WorldPoint(2711, 3498, 0));
			case "EW1_WHEEL": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Start the water wheel", "Elemental Workshop",
				"Pull the north-room lever to run the water wheel.", new WorldPoint(2711, 3498, 0));
			case "EW1_NEEDLE": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Find a needle", "Elemental Workshop",
				"Search the stacked crates in the western chamber for a needle.", new WorldPoint(2711, 3498, 0));
			case "EW1_LEATHER": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Find leather", "Elemental Workshop",
				"Search the crate north-west of the hatch for leather.", new WorldPoint(2711, 3498, 0));
			case "EW1_BELLOWS": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Repair the bellows", "Elemental Workshop",
				"Bring leather, thread and a needle. Repair the bellows at Crafting 20.", new WorldPoint(2711, 3498, 0));
			case "EW1_AIR": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Start the bellows", "Elemental Workshop",
				"Pull the lever next to the repaired bellows in the east room.", new WorldPoint(2711, 3498, 0));
			case "EW1_BOWL": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Find the stone bowl", "Elemental Workshop",
				"Search the crates north-east of the hatch.", new WorldPoint(2711, 3498, 0));
			case "EW1_LAVA": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Fill the stone bowl", "Elemental Workshop",
				"Use the bowl on the lava trough in the south chamber.", new WorldPoint(2711, 3498, 0));
			case "EW1_FIRE": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Light the furnace", "Elemental Workshop",
				"Use the bowl of lava on the workshop furnace.", new WorldPoint(2711, 3498, 0));
			case "EW1_ORE": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Gather elemental ore", "Elemental Workshop",
				"Mine elemental rocks and defeat the elementals that emerge. Pick up the ore.", new WorldPoint(2711, 3498, 0));
			case "EW1_SMELT": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Smelt the required elemental metal", "Elemental Workshop",
				"Use elemental ore on the lit furnace. Each bar also needs four coal.", new WorldPoint(2711, 3498, 0));
			case "EW1_FINISH": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_I, "Smith the elemental shield", "Elemental Workshop",
				"Use one elemental metal at the central workbench with a hammer and the slashed book.", new WorldPoint(2711, 3498, 0));
			default: throw new IllegalArgumentException("Unknown Elemental Workshop I checkpoint " + name);
		}
	}

	private static Definition elementalWorkshopTwoDefinitions(String name)
	{
		switch (name)
		{
			case "EW2_BOOK": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Find the beaten book", "Exam Centre",
				"Search the bookcase in the Exam Centre library.", new WorldPoint(3367, 3335, 0));
			case "EW2_READ": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Read the beaten book", "Inventory",
				"Read the beaten book to retrieve the scroll. Keep the book for the helmet.", null);
			case "EW2_SCROLL": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Read the workshop scroll", "Inventory",
				"Read the scroll before searching the north-room machinery.", null);
			case "EW2_KEY": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Replace the battered workshop key", "Seers’ Village",
				"Recover a battered key from the original bookcase south-west of the bank.", new WorldPoint(2716, 3482, 0));
			case "EW2_ENTER": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Return to the Elemental Workshop", "Seers’ Village smithy",
				"Open the odd wall using the battered key and go down the staircase.", new WorldPoint(2711, 3498, 0));
			case "EW2_HATCH_KEY": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Find the lower workshop key", "Elemental Workshop",
				"Search the machinery in the north room after reading the scroll.", new WorldPoint(2711, 3498, 0));
			case "EW2_HATCH": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Unlock the workshop hatch", "Elemental Workshop",
				"Use the lower workshop key to open the hatch in the central chamber.", new WorldPoint(2711, 3498, 0));
			case "EW2_SCHEMATICS": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Find the crane schematic", "Lower workshop",
				"Search the schematic crate by the crane and take the plans.", new WorldPoint(2711, 3498, 0));
			case "EW2_ORE": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Gather the missing elemental ore", "Elemental Workshop",
				"Mine elemental rocks and defeat the awakened elementals for ore.", new WorldPoint(2711, 3498, 0));
			case "EW2_SMELT": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Smelt the remaining elemental metal", "Elemental Workshop",
				"Use one ore and four coal per missing bar. Keep one bar for the crane if it still needs a claw.", new WorldPoint(2711, 3498, 0));
			case "EW2_CLAW": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Smith the crane claw", "Elemental Workshop",
				"Make a single claw at the central workbench at Smithing 30.", new WorldPoint(2711, 3498, 0));
			case "EW2_CRANE": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Fit the crane claw", "Lower workshop",
				"Lower the crane using its lever, then fit the claw.", new WorldPoint(2711, 3498, 0));
			case "EW2_PIPES": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Reconnect the junction box", "Workshop catwalk",
				"Climb onto the catwalk and follow the junction-box guide to repair the press controls.", new WorldPoint(2711, 3498, 0));
			case "EW2_PARTS": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Find the outstanding workshop parts", "Workshop catwalk",
				"Search the catwalk crates for the missing pipe or cogs.", new WorldPoint(2711, 3498, 0));
			case "EW2_TANK_PIPE": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Repair the tank’s pipe", "Workshop catwalk",
				"Fit the spare pipe to the broken blue pipe.", new WorldPoint(2711, 3498, 0));
			case "EW2_COGS": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Fit the fan’s cogs", "Lower workshop",
				"Fit the small, medium and large cogs to the correct pegs. Remove misplaced cogs first.", new WorldPoint(2711, 3498, 0));
			case "EW2_LOAD": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Load the priming jig", "Lower workshop",
				"Bring the jig to the crane and place one elemental metal on it.", new WorldPoint(2711, 3498, 0));
			case "EW2_HEAT": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Heat the elemental metal", "Lower workshop",
				"Follow the crane guide to dip the metal in the lava and put it back on the jig.", new WorldPoint(2711, 3498, 0));
			case "EW2_PRESS": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Press the heated metal", "Lower workshop",
				"Advance the jig to the press and flatten the heated metal.", new WorldPoint(2711, 3498, 0));
			case "EW2_QUENCH": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Cool the flattened metal", "Lower workshop",
				"Use the tank controls to cool the bar, then return it to the jig.", new WorldPoint(2711, 3498, 0));
			case "EW2_DRY": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Dry the metal in the wind tunnel", "Lower workshop",
				"Advance the jig to the wind tunnel and operate the fan.", new WorldPoint(2711, 3498, 0));
			case "EW2_PRIMED": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Collect the primed bar", "Lower workshop",
				"Turn the fan off, advance the jig to the crane and take the primed bar.", new WorldPoint(2711, 3498, 0));
			case "EW2_EXTRACTOR": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Load the mind extractor", "Mind workshop",
				"Go down to the mind room and place the primed bar on the extractor gun.", new WorldPoint(2711, 3498, 0));
			case "EW2_POWER": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Power the mind bar", "Mind workshop",
				"Operate the extractor chair at current Magic 20. This drains 20 Magic levels.", new WorldPoint(2711, 3498, 0));
			case "EW2_MIND_BAR": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Collect the primed mind bar", "Mind workshop",
				"Take the primed mind bar from the extractor.", new WorldPoint(2711, 3498, 0));
			case "EW2_FINISH": return new Definition(QuestHelperQuest.ELEMENTAL_WORKSHOP_II, "Smith the mind helmet", "Elemental Workshop",
				"Return to the central workbench with the beaten book, hammer and primed mind bar. Choose the mind helmet.", new WorldPoint(2711, 3498, 0));
			default: throw new IllegalArgumentException("Unknown Elemental Workshop II checkpoint " + name);
		}
	}

	private static Definition eaglesPeakDefinitions(String name)
	{
		switch (name)
		{
			case "EP_START": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Start Eagles’ Peak", "Ardougne Zoo",
				"Ask Charlie about the missing hunter.", new WorldPoint(2607, 3264, 0));
			case "EP_BOOK": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Search Nickolaus’s camp", "Camp north of Eagles’ Peak",
				"Search the books at the abandoned camp.", new WorldPoint(2319, 3506, 0));
			case "EP_READ": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Read the bird book", "Inventory",
				"Read the bird book and take the metal feather.", null);
			case "EP_ENTER": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Enter Eagles’ Peak", "Eagles’ Peak entrance",
				"Use the metal feather on the stone entrance. Walk around the peak if you cannot use the shortcut.", new WorldPoint(2329, 3495, 0));
			case "EP_CALL": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Call to Nickolaus", "Main cavern",
				"Call across to Nickolaus and ask about reaching his nest.", new WorldPoint(2329, 3495, 0));
			case "EP_FEATHERS": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Collect feathers for the disguise", "Main cavern",
				"Gather up to ten eagle feathers from the piles in the main cavern.", new WorldPoint(2329, 3495, 0));
			case "EP_TAILOR": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Have the eagle disguise made", "Varrock Fancy Clothes Store",
				"Take the eagle feathers, yellow dye, swamp tar and the fee shown in the packing advice to Azyff.", new WorldPoint(3281, 3398, 0));
			case "EP_BRONZE_TRAP": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Trigger the bronze feather trap", "Bronze chamber",
				"Enter the south-west chamber and try to lift the bronze feather.", new WorldPoint(2329, 3495, 0));
			case "EP_WINCHES": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Operate the remaining winches", "Bronze chamber",
				"Use each remaining corner winch to lower the pedestal.", new WorldPoint(2329, 3495, 0));
			case "EP_BRONZE_TAKE": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Take the bronze feather", "Bronze chamber",
				"Take the bronze feather from the lowered pedestal.", new WorldPoint(2329, 3495, 0));
			case "EP_TRACK": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Inspect the silver pedestal", "Silver chamber",
				"Inspect the empty pedestal at current Hunter 27 and follow the first tracks.", new WorldPoint(2329, 3495, 0));
			case "EP_ROCKS_WEST": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Inspect the first heap of rocks", "Silver chamber",
				"Inspect the rocks east of the pedestal to expose the next tracks.", new WorldPoint(2329, 3495, 0));
			case "EP_ROCKS_EAST": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Inspect the second heap of rocks", "Silver chamber",
				"Inspect the next rocks north-east of the first heap.", new WorldPoint(2329, 3495, 0));
			case "EP_OPENING": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Inspect the kebbit opening", "Silver chamber",
				"Follow the tracks and inspect the opening in the wall.", new WorldPoint(2329, 3495, 0));
			case "EP_KEBBIT": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Deal with the giant kebbit", "Silver chamber",
				"Use Threaten to get the silver feather without combat XP, or defeat the kebbit.", new WorldPoint(2329, 3495, 0));
			case "EP_SILVER_TAKE": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Take the silver feather", "Silver chamber",
				"Pick up the silver feather or inspect the opening again if it despawned.", new WorldPoint(2329, 3495, 0));
			case "EP_GOLD_PUZZLE": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Open the path to the gold feather", "Gold chamber",
				"Collect birdseed in the chamber. Follow the guide for the feeders and levers.", new WorldPoint(2329, 3495, 0));
			case "EP_GOLD_TAKE": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Take the gold feather", "Gold chamber",
				"Take the gold feather from the pedestal beyond the final gate.", new WorldPoint(2329, 3495, 0));
			case "EP_DOOR": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Open the eagle door", "Main cavern",
				"Insert the remaining bronze, silver and gold feathers into the stone door.", new WorldPoint(2329, 3495, 0));
			case "EP_RESCUE": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Reach Nickolaus in the nest", "Eagle nest",
				"Wear a fake beak and eagle cape, walk past the eagle, then speak to Nickolaus.", new WorldPoint(2329, 3495, 0));
			case "EP_TRAIN": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Learn to catch ferrets", "Camp north of Eagles’ Peak",
				"Talk to Nickolaus at the camp and let the demonstration finish.", new WorldPoint(2317, 3504, 0));
			case "EP_FERRET": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Replace the missing ferret", "Camp north of Eagles’ Peak",
				"Use a box trap north of Eagles’ Peak to catch a replacement ferret.", new WorldPoint(2317, 3504, 0));
			case "EP_FINISH": return new Definition(QuestHelperQuest.EAGLES_PEAK, "Return the ferret to Charlie", "Ardougne Zoo",
				"Take the ferret to Charlie to complete Eagles’ Peak.", new WorldPoint(2607, 3264, 0));
			default: throw new IllegalArgumentException("Unknown Eagles' Peak checkpoint " + name);
		}
	}

	private static Definition atFirstLightDefinitions(String name)
	{
		switch (name)
		{
			case "AFL_START": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Start At First Light", "Hunter Guild",
				"Speak to Guildmaster Apatura in the building with the oven.", new WorldPoint(1554, 3033, 0));
			case "AFL_VERITY": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Speak to Guild Scribe Verity", "Hunter Guild burrow",
				"Take the stairs down the tree and speak to Verity behind the bar.", new WorldPoint(1557, 3048, 0));
			case "AFL_WOLF": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Ask Wolf about the bed", "Hunter Guild burrow",
				"Ask Guild Hunter Wolf about Fox and the cat bed. Collect the toy mouse.", new WorldPoint(1557, 3048, 0));
			case "AFL_MOUSE": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Wind up the toy mouse", "Inventory",
				"Wind the toy mouse for Kiko. Ask Wolf for another if you lost it.", null);
			case "AFL_DISTRACT": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Distract Kiko", "Hunter Guild burrow",
				"Use the wound toy mouse on Kiko near the bar.", new WorldPoint(1557, 3048, 0));
			case "AFL_CHECK_BED": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Inspect Kiko’s bed", "Hunter Guild burrow",
				"Examine the cat bed while Kiko is distracted.", new WorldPoint(1557, 3048, 0));
			case "AFL_WOLF_REPORT": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Discuss the bed with Wolf", "Hunter Guild burrow",
				"Talk to Wolf again to learn where to look for Fox.", new WorldPoint(1557, 3048, 0));
			case "AFL_TRAP": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Get a box trap", "Hunter Guild shop",
				"Bring a box trap. The shop price is 41 GP.", new WorldPoint(1562, 3060, 0));
			case "AFL_FOX": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Find Guild Hunter Fox", "Avium Savannah crevice",
				"Speak to the injured Fox beside the crevice south-east of the Hunter Guild.", new WorldPoint(1623, 2982, 0));
			case "AFL_SMOOTH": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Pick the smooth leaf", "Avium Savannah crevice",
				"Search the leafy bush south-west of Fox.", new WorldPoint(1618, 2979, 0));
			case "AFL_STICKY": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Pick the sticky leaf", "Locus Oasis",
				"Search the rough-looking bush on the west side of the oasis.", new WorldPoint(1673, 2992, 0));
			case "AFL_TAILS": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Get the remaining jerboa tails", "Locus Oasis",
				"Get the remaining jerboa tails for the poultice and the bed.", new WorldPoint(1664, 3003, 0));
			case "AFL_MIX": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Make the poultice", "Inventory",
				"Combine the two leaves and one jerboa tail. Keep a second tail for the bed.", null);
			case "AFL_HEAL": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Treat Fox", "Avium Savannah crevice",
				"Give Fox the makeshift poultice.", new WorldPoint(1623, 2982, 0));
			case "AFL_SAMPLE": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Get Fox’s fur sample", "Avium Savannah crevice",
				"Finish speaking to Fox and take his fur sample for Atza.", new WorldPoint(1623, 2982, 0));
			case "AFL_ATZA": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Deliver the fur sample", "Outer Fortis",
				"Talk to Atza just outside Fortis’s south gate.", new WorldPoint(1696, 3063, 0));
			case "AFL_HAMMER": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Get a hammer", "Outer Fortis",
				"Pick up the hammer from the house north of Atza.", new WorldPoint(1696, 3070, 0));
			case "AFL_REPAIR": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Set up Atza’s equipment", "Outer Fortis",
				"Use a hammer to set up the equipment next to Atza.", new WorldPoint(1697, 3063, 0));
			case "AFL_TRIM": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Collect the trimmed fur", "Outer Fortis",
				"Talk to Atza again when the equipment is ready.", new WorldPoint(1696, 3063, 0));
			case "AFL_REPORT": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Get Fox’s report", "Avium Savannah crevice",
				"Bring the trimmed fur to Fox and collect his report for Verity.", new WorldPoint(1623, 2982, 0));
			case "AFL_NEEDLE": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Get a needle", "Hunter Guild",
				"Pick up the needle in the Hunter Guild’s fur shop.", new WorldPoint(1566, 3035, 0));
			case "AFL_DELIVER": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Deliver Fox’s report", "Hunter Guild burrow",
				"Take Fox’s report to Guild Scribe Verity.", new WorldPoint(1557, 3048, 0));
			case "AFL_BED": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Repair Kiko’s bed", "Hunter Guild burrow",
				"Use the remaining jerboa tail on the bed with the trimmed fur and a needle.", new WorldPoint(1557, 3048, 0));
			case "AFL_FINISH": return new Definition(QuestHelperQuest.AT_FIRST_LIGHT, "Finish At First Light", "Hunter Guild",
				"Return upstairs to Guildmaster Apatura.", new WorldPoint(1554, 3033, 0));
			default: throw new IllegalArgumentException("Unknown At First Light checkpoint " + name);
		}
	}

	private static Definition monkeyMadnessTwoDefinitions(String name)
	{
		switch (name)
		{
			case "MM2_START": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Start Monkey Madness II", "Grand Tree",
				"Talk to King Narnode. The Grand Tree balloon route must be unlocked.", new WorldPoint(2465, 3496, 0));
			case "MM2_HANDKERCHIEF": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Investigate Glough’s tree", "Glough’s house",
				"Climb the tree from Glough’s house and investigate the branch for Anita’s handkerchief.", new WorldPoint(2476, 3463, 0));
			case "MM2_ANITA": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Ask Anita about the handkerchief", "Anita’s house",
				"Show Anita the handkerchief north of the Gnome Ball field.", new WorldPoint(2390, 3513, 0));
			case "MM2_SEARCH": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Search Glough’s hidden room", "Glough’s house",
				"Turn the bust. Search the cupboard, crates and fireplace for the clue items.", new WorldPoint(2476, 3463, 0));
			case "MM2_LEMON": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Treat the mysterious note", "Inventory",
				"Use a pestle and mortar with a lemon to treat the mysterious note.", null);
			case "MM2_HEAT": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Warm the treated note", "Glough’s house",
				"Use the lemon-treated note on the candles upstairs.", new WorldPoint(2476, 3463, 0));
			case "MM2_GRAPES": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Expose the hidden writing", "Inventory",
				"Use a pestle and mortar with grapes and the brush. Apply the coated brush to the heated note, then read it.", null);
			case "MM2_TRANSLATE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Translate the note", "Inventory",
				"Try the translation book on the scrawled note. Ask King Narnode for a replacement book if needed.", null);
			case "MM2_BOOK": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Get the translation book", "Grand Tree",
				"Ask King Narnode for a copy of the translation book.", new WorldPoint(2465, 3496, 0));
			case "MM2_KING_NOTE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Show Narnode the note", "Grand Tree",
				"Show King Narnode the partially translated note.", new WorldPoint(2465, 3496, 0));
			case "MM2_ANITA_NOTE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Ask Anita to finish the translation", "Anita’s house",
				"Show Anita the note, then read her translation.", new WorldPoint(2390, 3513, 0));
			case "MM2_RETURN_NOTE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Report the translation", "Grand Tree",
				"Take the translated note back to King Narnode.", new WorldPoint(2465, 3496, 0));
			case "MM2_LORI": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Speak to Assistant Lori", "Grand Tree balloon",
				"Ask the balloon assistant about Assistant Le Smith.", new WorldPoint(2480, 3462, 0));
			case "MM2_AUGUSTE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Investigate Entrana", "Entrana balloon",
				"Travel without prohibited weapons or armour and ask Auguste about Assistant Le Smith.", new WorldPoint(2809, 3354, 0));
			case "MM2_ENTRANA_REPORT": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Report back from Entrana", "Grand Tree",
				"Return to King Narnode with Auguste’s information.", new WorldPoint(2465, 3496, 0));
			case "MM2_GARKOR": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Meet Garkor on Ape Atoll", "Marim",
				"Wear a suitable monkey greegree and speak to Garkor.", new WorldPoint(2807, 2762, 0));
			case "MM2_AWOW": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Speak to Awowogei", "Marim palace",
				"Wear a monkey greegree and m’speak amulet. Ask about military strategy.", new WorldPoint(2803, 2765, 0));
			case "MM2_PLAN": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Report to Garkor", "Marim",
				"Speak to Garkor about Awowogei’s plans.", new WorldPoint(2807, 2762, 0));
			case "MM2_ARCHER": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Find Kruk’s trail", "Ape Atoll west hill",
				"Ask the monkey archer about Kruk. Buy a talisman in Marim if you need one.", new WorldPoint(2713, 2758, 0));
			case "MM2_TRACK": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Follow the tracks", "Kruk’s Dungeon entrance",
				"Follow the footprints to the trapdoor under the jungle grass. Leave a slot for your greegree.", new WorldPoint(2714, 2788, 0));
			case "MM2_AGILITY": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Cross Kruk’s agility route", "Kruk’s Dungeon",
				"Follow the agility guide. Keep a light source and carry food and prayer supplies for falls.", new WorldPoint(2714, 2788, 0));
			case "MM2_TANK": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Cross Kruk’s tank route", "Kruk’s Dungeon",
				"Take the southern route with a light source, web-cutting weapon, pickaxe, plank and protective supplies.", new WorldPoint(2714, 2788, 0));
			case "MM2_KRUK": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Defeat Kruk", "Kruk’s Dungeon",
				"Open the shortcut for later re-entry if it is still closed, then defeat Kruk.", new WorldPoint(2714, 2788, 0));
			case "MM2_PAW": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Recover Kruk’s paw", "Kruk’s Dungeon",
				"Search Kruk’s remains before heading to Zooknock.", new WorldPoint(2714, 2788, 0));
			case "MM2_GREEGREE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Make the Kruk greegree", "Marim Dungeon entrance",
				"Take Kruk’s paw and a monkey talisman to Zooknock.", new WorldPoint(2763, 2703, 0));
			case "MM2_AWOW_KRUK": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Speak to Awowogei as Kruk", "Marim palace",
				"Equip Kruk’s greegree and your m’speak amulet before speaking to Awowogei.", new WorldPoint(2803, 2765, 0));
			case "MM2_GARKOR_KRUK": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Discuss the two commanders", "Marim",
				"Tell Garkor what Awowogei said.", new WorldPoint(2807, 2762, 0));
			case "MM2_KOB": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Challenge Kob", "Troll Stronghold",
				"Enter the stronghold, prepare Protect from Melee and challenge Kob.", new WorldPoint(2839, 3690, 0));
			case "MM2_KEEF": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Challenge Keef", "Gu’Tanoth",
				"Take the Agility 71 shortcut or use the western approach with 20 coins. Defeat Keef and speak to him.", new WorldPoint(2542, 3031, 0));
			case "MM2_LEADERS": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Report the two commanders", "Marim",
				"Return to Garkor with both commanders dealt with.", new WorldPoint(2807, 2762, 0));
			case "MM2_SMITH": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Find Assistant Le Smith", "Marim rooftops",
				"Search the rooftops for Le Smith. Speak to him disguised as Kruk.", new WorldPoint(2806, 2769, 0));
			case "MM2_FLEET": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Report the fleet’s location", "Marim",
				"Speak to Garkor about the offshore fleet.", new WorldPoint(2807, 2762, 0));
			case "MM2_PLATFORM": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Reach the construction platform", "Ape Atoll north-west dock",
				"Wear Kruk’s greegree and m’speak amulet. Ask the guard for access.", new WorldPoint(2694, 2784, 0));
			case "MM2_CHARGES": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Disable the airships", "Airship platform",
				"Follow the platform guide. Collect and place the remaining charges while avoiding guards.", new WorldPoint(2694, 2784, 0));
			case "MM2_GARKOR_LAB": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Report the sabotage", "Marim",
				"Return to Garkor for the laboratory assignment.", new WorldPoint(2807, 2762, 0));
			case "MM2_BARS": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Enter Kruk’s laboratory", "Kruk’s Dungeon",
				"Return beneath the trapdoor and use the monkey bars while disguised as Kruk.", new WorldPoint(2714, 2788, 0));
			case "MM2_LAB": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Fight the laboratory gorillas", "Laboratory",
				"Mount the stunted gorilla, defeat the laboratory gorillas and finish the scene.", new WorldPoint(2714, 2788, 0));
			case "MM2_ONYX": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Sabotage the laboratory device", "Laboratory",
				"Gather a hammer and chisel from the crate if needed. Tamper with the onyx and replace it.", new WorldPoint(2714, 2788, 0));
			case "MM2_INCUBATOR": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Inspect the incubation chamber", "Laboratory",
				"Inspect an incubation chamber before leaving the laboratory.", new WorldPoint(2714, 2788, 0));
			case "MM2_GARKOR_REPORT": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Report from the laboratory", "Marim",
				"Tell Garkor what you found in the laboratory.", new WorldPoint(2807, 2762, 0));
			case "MM2_AWOW_REPORT": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Report to Awowogei as Kruk", "Marim palace",
				"Disguise yourself as Kruk and report to Awowogei.", new WorldPoint(2803, 2765, 0));
			case "MM2_GARKOR_LAST": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Speak to Garkor again", "Marim",
				"Finish Garkor’s dialogue before heading back to the Grand Tree.", new WorldPoint(2807, 2762, 0));
			case "MM2_NARNODE_SIEGE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Warn Narnode about the invasion", "Grand Tree",
				"Speak to King Narnode. Bring equipment for two combat styles and the fighting ahead.", new WorldPoint(2465, 3496, 0));
			case "MM2_NIEVE": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Recruit Nieve", "Tree Gnome Stronghold",
				"Speak to Nieve before fighting the gorillas in the Stronghold.", new WorldPoint(2432, 3424, 0));
			case "MM2_BREACH": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Defend the Stronghold", "Tree Gnome Stronghold",
				"Defeat the remaining attacking gorillas with Nieve, then follow her to the north-west breach.", new WorldPoint(2435, 3520, 0));
			case "MM2_CAVERN": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Defeat Glough’s gorillas", "Crash Site Cavern",
				"Enter the cave and defeat the tortured and demonic gorillas using two combat styles.", new WorldPoint(2435, 3520, 0));
			case "MM2_GLOUGH": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Defeat Glough", "Crash Site Cavern",
				"Fight Glough through his three phases. Use the guide to move between the chambers.", new WorldPoint(2435, 3520, 0));
			case "MM2_EXIT": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Leave the crash site", "Crash Site",
				"Speak to Zooknock to return to the Grand Tree.", new WorldPoint(2435, 3520, 0));
			case "MM2_FINISH": return new Definition(QuestHelperQuest.MONKEY_MADNESS_II, "Finish Monkey Madness II", "Grand Tree",
				"Speak to King Narnode. Duke’s optional combat training is a separate reward on Ape Atoll.", new WorldPoint(2465, 3496, 0));
			default: throw new IllegalArgumentException("Unknown Monkey Madness II checkpoint " + name);
		}
	}

	private static Definition watchtowerDefinitions(String name)
	{
		switch (name)
		{
			case "WT_START": return new Definition(QuestHelperQuest.WATCHTOWER, "Start Watchtower", "Watchtower trellis",
				"Climb the trellis north of the Watchtower at Agility 18, then climb to the wizard.", new WorldPoint(2548, 3119, 0));
			case "WT_NAILS": return new Definition(QuestHelperQuest.WATCHTOWER, "Find the fingernails", "Bushes north of the Watchtower",
				"Search the north-west bush for the fingernails.", new WorldPoint(2544, 3134, 0));
			case "WT_CLUE": return new Definition(QuestHelperQuest.WATCHTOWER, "Report the fingernails", "Watchtower",
				"Take the fingernails upstairs to the wizard.", new WorldPoint(2544, 3111, 0));
			case "WT_OG": return new Definition(QuestHelperQuest.WATCHTOWER, "Meet Og", "North-west of Yanille",
				"Speak to Og and collect Toban’s key.", new WorldPoint(2506, 3115, 0));
			case "WT_GREW": return new Definition(QuestHelperQuest.WATCHTOWER, "Meet Grew", "Grew’s island",
				"Use a rope on the branch and ask Grew what he wants. Gather jangerberries for later.", new WorldPoint(2502, 3087, 0));
			case "WT_TOBAN_ENTER": return new Definition(QuestHelperQuest.WATCHTOWER, "Reach Toban’s island", "Hole south of Gu’Tanoth",
				"Enter the hole that leads to Toban’s island. Collect a death rune nearby if needed.", new WorldPoint(2500, 2990, 0));
			case "WT_TOOTH": return new Definition(QuestHelperQuest.WATCHTOWER, "Defeat Gorad", "Toban’s island",
				"Defeat Gorad and leave room for his tooth.", new WorldPoint(2578, 3022, 0));
			case "WT_BONES": return new Definition(QuestHelperQuest.WATCHTOWER, "Give Toban dragon bones", "Toban’s island",
				"Speak to Toban and exchange dragon bones for his relic piece.", new WorldPoint(2574, 3027, 0));
			case "WT_GOLD": return new Definition(QuestHelperQuest.WATCHTOWER, "Recover Og’s stolen gold", "Toban’s island",
				"Open the chest with Toban’s key. Take the spare rope if you need it.", new WorldPoint(2575, 3031, 0));
			case "WT_GREW_RETURN": return new Definition(QuestHelperQuest.WATCHTOWER, "Trade Gorad’s tooth", "Grew’s island",
				"Use a rope to reach Grew. Trade the tooth for a relic piece and the yellow crystal.", new WorldPoint(2502, 3087, 0));
			case "WT_OG_RETURN": return new Definition(QuestHelperQuest.WATCHTOWER, "Return Og’s gold", "North-west of Yanille",
				"Give Og the stolen gold to collect his relic piece.", new WorldPoint(2506, 3115, 0));
			case "WT_RELIC": return new Definition(QuestHelperQuest.WATCHTOWER, "Assemble the ogre relic", "Watchtower",
				"Take all three pieces to the wizard. Collect a lit candle at the tower if needed.", new WorldPoint(2544, 3111, 0));
			case "WT_GATE": return new Definition(QuestHelperQuest.WATCHTOWER, "Enter Gu’Tanoth", "North-west Gu’Tanoth gate",
				"Show the assembled ogre relic to the guards.", new WorldPoint(2504, 3063, 0));
			case "WT_CAKE": return new Definition(QuestHelperQuest.WATCHTOWER, "Steal an ogre rock cake", "Gu’Tanoth market",
				"Steal from the rock cake stall at Thieving 15. Keep the cake for the guard.", new WorldPoint(2514, 3036, 0));
			case "WT_BRIDGE": return new Definition(QuestHelperQuest.WATCHTOWER, "Cross the broken bridge", "Gu’Tanoth battlement",
				"Give the guard the rock cake. Pay 20 coins and cross the broken bridge at Agility 25.", new WorldPoint(2530, 3026, 0));
			case "WT_MAP": return new Definition(QuestHelperQuest.WATCHTOWER, "Get the Skavid map", "Gu’Tanoth city guards",
				"Answer the city guard’s riddle and trade a death rune for the map.", new WorldPoint(2543, 3032, 0));
			case "WT_CAVES": return new Definition(QuestHelperQuest.WATCHTOWER, "Learn the Skavid language", "Skavid caves",
				"Bring a Skavid map and a light source. Learn the language from the scared Skavid and its four neighbours.", new WorldPoint(2554, 3035, 0));
			case "WT_MAD": return new Definition(QuestHelperQuest.WATCHTOWER, "Speak to the Mad Skavid", "East Gu’Tanoth gate",
				"Use a gold bar at the east gate. Answer the Mad Skavid for the magenta crystal.", new WorldPoint(2550, 3028, 0));
			case "WT_NIGHTSHADE": return new Definition(QuestHelperQuest.WATCHTOWER, "Collect cave nightshade", "Skavid cave south of Yanille",
				"Bring a lit light source and the Skavid map. Pick cave nightshade and keep it for the Enclave guards.", new WorldPoint(2524, 3069, 0));
			case "WT_SCOUT": return new Definition(QuestHelperQuest.WATCHTOWER, "Scout the Ogre Enclave", "Gu’Tanoth market",
				"Use a cave nightshade on an Enclave guard. Enter and watch the scene.", new WorldPoint(2507, 3036, 0));
			case "WT_REPORT": return new Definition(QuestHelperQuest.WATCHTOWER, "Report the ogre shamans", "Watchtower",
				"Leave the Enclave and report what you saw to the wizard.", new WorldPoint(2544, 3111, 0));
			case "WT_MIX": return new Definition(QuestHelperQuest.WATCHTOWER, "Mix the ogre potion", "Inventory",
				"Add jangerberries to unfinished guam potion. Grind bat bones and add the powder last.", null);
			case "WT_ENCHANT": return new Definition(QuestHelperQuest.WATCHTOWER, "Enchant the ogre potion", "Watchtower",
				"Take the mixed potion to the wizard at Magic 14.", new WorldPoint(2544, 3111, 0));
			case "WT_REENTER": return new Definition(QuestHelperQuest.WATCHTOWER, "Re-enter the Ogre Enclave", "Gu’Tanoth market",
				"Use one cave nightshade on a guard. Bring dragonfire protection and food.", new WorldPoint(2507, 3036, 0));
			case "WT_SHAMANS": return new Definition(QuestHelperQuest.WATCHTOWER, "Treat the remaining ogre shamans", "Ogre Enclave",
				"Use magic ogre potion on each remaining shaman. Collect the cyan crystal.", new WorldPoint(2591, 9450, 0));
			case "WT_MINE": return new Definition(QuestHelperQuest.WATCHTOWER, "Mine the Rock of Dalgroth", "Ogre Enclave",
				"Use a pickaxe at Mining 40 to get the grey crystal.", new WorldPoint(2591, 9450, 0));
			case "WT_YELLOW": return new Definition(QuestHelperQuest.WATCHTOWER, "Recover the yellow crystal", "Grew’s island",
				"Ask Grew for a replacement yellow crystal.", new WorldPoint(2502, 3087, 0));
			case "WT_MAGENTA": return new Definition(QuestHelperQuest.WATCHTOWER, "Recover the magenta crystal", "Mad Skavid’s cave",
				"Return through the east gate and ask the Mad Skavid for another crystal.", new WorldPoint(2550, 3028, 0));
			case "WT_CYAN": return new Definition(QuestHelperQuest.WATCHTOWER, "Recover the cyan crystal", "Ogre Enclave",
				"Search the shaman robes on the east side for a replacement cyan crystal.", new WorldPoint(2608, 9450, 0));
			case "WT_CRYSTALS": return new Definition(QuestHelperQuest.WATCHTOWER, "Report to the Watchtower Wizard", "Watchtower",
				"Bring all four crystals to the wizard.", new WorldPoint(2544, 3111, 0));
			case "WT_PILLARS": return new Definition(QuestHelperQuest.WATCHTOWER, "Restore the crystal pillars", "Watchtower",
				"Place yellow south-west, grey south-east, cyan north-west and magenta north-east.", new WorldPoint(2544, 3111, 0));
			case "WT_FINISH": return new Definition(QuestHelperQuest.WATCHTOWER, "Activate the Watchtower", "Watchtower",
				"Pull the lever to complete Watchtower.", new WorldPoint(2544, 3111, 0));
			case "WT_SCROLL": return new Definition(QuestHelperQuest.WATCHTOWER, "Read the Watchtower spell scroll", "Inventory",
				"Read the wizard’s scroll. Casting Watchtower Teleport later needs Magic 58 and a standard spellbook.", null);
			default: throw new IllegalArgumentException("Unknown Watchtower checkpoint " + name);
		}
	}

	private static Definition journeyDefinitions(String name)
	{
		switch (name)
		{
			case "EJ_START": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Start Enlightened Journey", "Auguste's workshop, Entrana",
				"Talk to Auguste and agree to his experiment.", new WorldPoint(2809, 3354, 0));
			case "EJ_STRUCTURE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Make the balloon structure", "Inventory",
				"Use a sheet of papyrus on a ball of wool.", null);
			case "EJ_CANDLE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Add the candle", "Inventory",
				"Use an unlit candle on the balloon structure at Crafting 36.", null);
			case "EJ_PROTOTYPE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Show Auguste the prototype", "Auguste's workshop, Entrana",
				"Give Auguste the origami balloon.", new WorldPoint(2809, 3354, 0));
			case "EJ_POTATO": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Bring the second test supplies", "Auguste's workshop, Entrana",
				"Give Auguste two papyrus and a full sack of ten potatoes.", new WorldPoint(2809, 3354, 0));
			case "EJ_AFTER": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Speak to Auguste after the test", "Auguste's workshop, Entrana",
				"Talk to Auguste again. He can supply the willow sapling.", new WorldPoint(2809, 3354, 0));
			case "EJ_SAND": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Fill the remaining sandbags", "Sandpit, Entrana",
				"Use empty sacks on the sandpit south of Auguste.", new WorldPoint(2817, 3342, 0));
			case "EJ_MATERIALS": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Deliver the outstanding materials", "Auguste's workshop, Entrana",
				"Give Auguste the remaining dyes, sandbags, silk and bowl.", new WorldPoint(2809, 3354, 0));
			case "EJ_BUY_BRANCHES": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Obtain the remaining willow branches", "Grand Exchange",
				"Buy enough unnoted willow branches for the basket.", new WorldPoint(3164, 3489, 0));
			case "EJ_SAPLING": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Get a willow sapling", "Auguste's workshop, Entrana",
				"Ask Auguste about the sapling or bring an ordinary willow sapling.", new WorldPoint(2809, 3354, 0));
			case "EJ_CHECK_TREE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Check the tree patch", "Tree patch",
				"Look for an existing willow or an empty patch before planting.", new WorldPoint(2936, 3438, 0));
			case "EJ_CLEAR_TREE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Clear the dead willow", "Tree patch",
				"Remove the dead willow with a spade before replanting.", new WorldPoint(2936, 3438, 0));
			case "EJ_PLANT": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Plant a willow", "Tree patch",
				"Rake the empty patch and plant the sapling. Pay the gardener a basket of apples if available.", new WorldPoint(2936, 3438, 0));
			case "EJ_WAIT_TREE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Wait for willow growth", "Tree patch",
				"Do other quests while the willow grows. Return when it is ready for a health check.", null);
			case "EJ_CURE_TREE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Prune the diseased willow", "Tree patch",
				"Use secateurs to prune the diseased willow.", new WorldPoint(2936, 3438, 0));
			case "EJ_CHECK_HEALTH": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Check the willow's health", "Tree patch",
				"Check the grown tree's health so branches can start growing.", new WorldPoint(2936, 3438, 0));
			case "EJ_WAIT_BRANCHES": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Wait for willow branches", "Tree patch",
				"Do other quests as branches regrow. A willow grows up to six at a time.", null);
			case "EJ_PRUNE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Prune willow branches", "Tree patch",
				"Use secateurs on the healthy willow. Keep the tree for more branches.", new WorldPoint(2936, 3438, 0));
			case "EJ_BASKET": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Weave the balloon basket", "Balloon platform, Entrana",
				"Use the twelve willow branches on the basket frame.", new WorldPoint(2807, 3356, 0));
			case "EJ_LAUNCH": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Launch the Taverley flight", "Auguste's workshop, Entrana",
				"Bring ten regular logs and a tinderbox. Ask Auguste to launch the balloon.", new WorldPoint(2809, 3354, 0));
			case "EJ_FLIGHT": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Fly to Taverley", "Balloon controls",
				"Follow the flight guide to land safely at Taverley.", null);
			case "EJ_FINISH": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Finish Enlightened Journey", "Balloon landing, Taverley",
				"Speak to Auguste at the landing area.", new WorldPoint(2937, 3421, 0));
			case "EJ_GRAND_TREE": return new Definition(QuestHelperQuest.ENLIGHTENED_JOURNEY, "Unlock the Grand Tree balloon route", "Auguste's workshop, Entrana",
				"Bring three magic logs and complete the flight at Firemaking 60.", new WorldPoint(2809, 3354, 0));
			default: throw new IllegalArgumentException("Unknown Enlightened Journey checkpoint " + name);
		}
	}

	private static Definition elidDefinitions(String name)
	{
		switch (name)
		{
			case "ELID_START": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Ask the mayor about Nardah's water", "Mayor's house",
				"Speak to Awusah the Mayor.", new WorldPoint(3443, 2915, 0));
			case "ELID_BALLAD": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Get the ballad", "Ghaslor's house, Nardah",
				"Speak to Ghaslor and bring his ballad to the waterfall.", new WorldPoint(3441, 2932, 0));
			case "ELID_CUPBOARD": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Recover the missing torn robe pieces", "Nardah shrine",
				"Search the cupboard in the north-west corner.", new WorldPoint(3420, 2930, 0));
			case "ELID_SEW_TOP": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Repair the robe top", "Inventory",
				"Use a normal needle and thread on the torn top.", null);
			case "ELID_SEW_BOTTOM": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Repair the robe bottom", "Inventory",
				"Use a normal needle and thread on the torn bottom.", null);
			case "ELID_KEY": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Telegrab the ancestral key", "Nardah shrine",
				"Cast Telekinetic Grab on the key behind the railing.", new WorldPoint(3432, 2929, 0));
			case "ELID_SOURCE_RESTOCK": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Leave the cave for missing supplies", "River Elid source cave",
				"Climb out to collect the missing robes, key or ballad.", new WorldPoint(3348, 9537, 0));
			case "ELID_ENTER": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Enter the Water Ravine Dungeon", "River Elid waterfall",
				"Use a rope on the root, or climb down an attached rope.", new WorldPoint(3370, 3132, 0));
			case "ELID_ROBE_DOOR": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Open the robe door", "Water Ravine Dungeon",
				"Wear both repaired robes. Bring the ballad and use the ancestral key.", new WorldPoint(3353, 9544, 0));
			case "ELID_WHITE": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Defeat the white golem", "Southern golem room",
				"Open the southern door and use stab attacks.", new WorldPoint(3365, 9542, 0));
			case "ELID_WHITE_DOOR": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Enter the southern room", "Southern golem room",
				"After the white golem dies, open the southern door again.", new WorldPoint(3365, 9542, 0));
			case "ELID_THIEVE": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Clear the trap from the channel", "Southern golem room",
				"Clear the trap with current Thieving 37.", new WorldPoint(3365, 9538, 0));
			case "ELID_GREY": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Defeat the grey golem", "Eastern golem room",
				"Open the eastern door and use slash attacks.", new WorldPoint(3374, 9547, 0));
			case "ELID_GREY_DOOR": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Enter the eastern room", "Eastern golem room",
				"After the grey golem dies, open the eastern door again.", new WorldPoint(3374, 9547, 0));
			case "ELID_MINE": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Clear the rocks from the channel", "Eastern golem room",
				"Mine the obstruction with current Mining 37 and a usable pickaxe.", new WorldPoint(3378, 9547, 0));
			case "ELID_BLACK": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Defeat the black golem", "North-eastern golem room",
				"Open the north-eastern door and use crush attacks.", new WorldPoint(3372, 9556, 0));
			case "ELID_BLACK_DOOR": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Enter the north-eastern room", "North-eastern golem room",
				"After the black golem dies, open the door again.", new WorldPoint(3372, 9556, 0));
			case "ELID_SHOOT": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Hit the target across the channel", "North-eastern golem room",
				"Hit the target with Ranged or Magic. Have current Ranged 37 either way.", new WorldPoint(3376, 9557, 0));
			case "ELID_NORTH": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Open the lake door", "Water Ravine Dungeon",
				"After clearing all three channels, open the northern door.", new WorldPoint(3354, 9558, 0));
			case "ELID_SPIRITS": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Speak to the water spirits", "Lake, Water Ravine Dungeon",
				"Talk to the spirits on the north side of the lake.", new WorldPoint(3364, 9589, 0));
			case "ELID_SOURCE_OUT": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Leave the Water Ravine Dungeon", "River Elid waterfall",
				"Retrace your steps to the rope and climb to the surface.", new WorldPoint(3348, 9537, 0));
			case "ELID_MAYOR": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Ask the mayor about the statuette", "Mayor's house, Nardah",
				"Speak to Awusah about the missing statuette.", new WorldPoint(3443, 2915, 0));
			case "ELID_SHOES": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Collect the mayor's shoes", "Mayor's house, Nardah",
				"Take the shoes when the mayor is away from them.", new WorldPoint(3439, 2913, 0));
			case "ELID_SOLE": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Remove the sole from the shoes", "Inventory",
				"Step outside and use a knife on the mayor's shoes.", null);
			case "ELID_CREVICE_RESTOCK": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Climb out for the shoe sole", "Crevice west of Nardah",
				"Climb out and collect the sole before returning.", new WorldPoint(3373, 9318, 0));
			case "ELID_CREVICE": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Enter the crevice", "West of Nardah",
				"Bring a lit light source and the sole. Attach a rope if needed.", new WorldPoint(3373, 2905, 0));
			case "ELID_GENIE": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Speak to the genie", "Crevice west of Nardah",
				"Ask the genie about the statuette.", new WorldPoint(3371, 9320, 0));
			case "ELID_TRADE": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Trade the sole for the statuette", "Crevice west of Nardah",
				"Give the shoe sole to the genie.", new WorldPoint(3371, 9320, 0));
			case "ELID_CREVICE_OUT": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Leave the crevice", "Crevice west of Nardah",
				"Climb the rope and return to the shrine.", new WorldPoint(3373, 9318, 0));
			case "ELID_FINISH": return new Definition(QuestHelperQuest.SPIRITS_OF_THE_ELID, "Restore Elidinis's statuette", "Nardah shrine",
				"Place the statuette on its plinth to restore the shrine and fountain.", new WorldPoint(3427, 2930, 0));
			default: throw new IllegalArgumentException("Unknown Spirits of the Elid checkpoint " + name);
		}
	}

	private static Definition cursedSandsDefinitions(String name)
	{
		switch (name)
		{
			case "BCS_START": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Start Beneath Cursed Sands", "Sophanem market",
				"Speak to Jamila.", new WorldPoint(3311, 2779, 0));
			case "BCS_MESSAGE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Get Maisa's message", "Sophanem market",
				"Speak to Jamila for Maisa's message.", new WorldPoint(3311, 2779, 0));
			case "BCS_READ_MESSAGE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Read Maisa's message", "Inventory",
				"Read the message from Jamila.", null);
			case "BCS_MAISA": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Meet Maisa at camp", "Campsite east of Sophanem",
				"Agree to investigate the Necropolis with Maisa.", new WorldPoint(3378, 2792, 0));
			case "BCS_COMMUNE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Unlock the Jaltevas teleport", "Necropolis obelisk",
				"Commune with the obelisk with a Pharaoh's sceptre in your inventory.", new WorldPoint(3313, 2720, 0));
			case "BCS_PYRAMID": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Investigate the blocked pyramid", "Jaltevas Pyramid",
				"Inspect the blocked entrance.", new WorldPoint(3358, 2712, 0));
			case "BCS_GUARD_START": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Confront the Menaphite guards", "Necropolis excavation",
				"Speak to a citizen or guard when ready for the fight.", new WorldPoint(3347, 2718, 0));
			case "BCS_GUARD": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Defeat the Head Menaphite Guard", "Necropolis excavation",
				"Fight the guard with your protection prayers off.", new WorldPoint(3347, 2718, 0));
			case "BCS_AFTER_GUARD": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Speak to Maisa after the fight", "Necropolis",
				"Continue the investigation with Maisa.", new WorldPoint(3327, 2740, 0));
			case "BCS_CLIFFS": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Return to Maisa's camp", "Campsite east of Sophanem",
				"Ask Maisa about the Ruins of Ullek.", new WorldPoint(3378, 2792, 0));
			case "BCS_RUINS_OUT_LIGHT": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Leave the ruins for tools", "Ruins of Ullek steps",
				"Climb down the south-east steps to collect the missing tool.", new WorldPoint(3417, 2805, 0));
			case "BCS_TINDERBOX": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Get a tinderbox", "Maisa's campsite",
				"Search the camping equipment beside the tent.", new WorldPoint(3379, 2791, 0));
			case "BCS_SPADE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Get a spade", "South of Maisa's campsite",
				"Pick up the spade.", new WorldPoint(3355, 2758, 0));
			case "BCS_RUINS_IN": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Climb to the Ruins of Ullek", "South-east steps, Ullek",
				"Approach around the cliffs and climb the steps.", new WorldPoint(3419, 2803, 0));
			case "BCS_FURNACE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Inspect the furnace", "Ruins of Ullek",
				"Inspect the furnace near the well.", new WorldPoint(3404, 2824, 0));
			case "BCS_COAL": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Fuel the furnace", "Ruins of Ullek",
				"Use one coal on the furnace.", new WorldPoint(3404, 2824, 0));
			case "BCS_FIRE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Light the furnace", "Ruins of Ullek",
				"Use a tinderbox on the fuelled furnace.", new WorldPoint(3404, 2824, 0));
			case "BCS_WELL": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Find the stone tablet", "Ruins of Ullek well",
				"Search the well for the tablet.", new WorldPoint(3400, 2828, 0));
			case "BCS_READ_TABLET": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Read the stone tablet", "Inventory",
				"Read the tablet before digging for the chest.", null);
			case "BCS_RUINS_OUT_DIG": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Descend to the ritual pillars", "South-east steps, Ullek",
				"Leave the ruins using the south-east steps.", new WorldPoint(3417, 2805, 0));
			case "BCS_DIG": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Recover the buried chest", "Southern ritual pillar, Ullek",
				"Dig in front of the southernmost pillar with a spade.", new WorldPoint(3411, 2786, 0));
			case "BCS_OPEN_CHEST": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Unlock the chest", "Inventory",
				"Open the chest and enter the tablet's code.", null);
			case "BCS_RUINS_BACK": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Return to the Ruins of Ullek", "South-east steps, Ullek",
				"Climb the steps back into the ruins.", new WorldPoint(3419, 2803, 0));
			case "BCS_CAST": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Craft the scarab emblem", "Ruins of Ullek furnace",
				"Use an iron bar with the scarab mould at the furnace.", new WorldPoint(3404, 2824, 0));
			case "BCS_PILLAR": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Fit the scarab emblem", "Northern pillar, Ullek",
				"Inspect the pillar and fit the emblem.", new WorldPoint(3418, 2848, 0));
			case "BCS_ROTATE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Rotate the scarab", "Northern pillar, Ullek",
				"Point the scarab down and confirm.", new WorldPoint(3418, 2848, 0));
			case "BCS_ENTER": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Enter the mage chamber", "Ullek tomb entrance",
				"Prepare for two Scarab Mages before descending.", new WorldPoint(3409, 2848, 0));
			case "BCS_REENTER": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Re-enter the tomb", "Ullek tomb entrance",
				"Climb down into the upper chamber.", new WorldPoint(3409, 2848, 0));
			case "BCS_MAGES": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Defeat the Scarab Mages", "Ullek upper tomb",
				"Defeat both mages. Use Protect from Magic if available.", new WorldPoint(3439, 9248, 2));
			case "BCS_DOWN": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Descend to the lever maze", "Ullek upper tomb",
				"Climb down to the trap corridors.", new WorldPoint(3439, 9248, 2));
			case "BCS_LEVER_S": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Pull the southern lever", "Ullek lower tomb",
				"Avoid the projectiles and pull the southern lever.", new WorldPoint(3439, 9225, 0));
			case "BCS_LEVER_N": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Pull the northern lever", "Ullek lower tomb",
				"Reach the northern lever before the first lever resets.", new WorldPoint(3439, 9271, 0));
			case "BCS_RIDDLE_DOOR": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Enter the riddle room", "Ullek lower tomb",
				"Cross the door west of the junction while the traps are disabled.", new WorldPoint(3405, 9248, 0));
			case "BCS_RIDDLE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Solve the tomb riddle", "Ullek riddle room",
				"Read the clues and place the four emblems at their matching positions.", new WorldPoint(3399, 9248, 0));
			case "BCS_TOMB_DOOR": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Enter the inner tomb", "Ullek riddle room",
				"Go through the western door after the riddle is solved.", new WorldPoint(3389, 9248, 0));
			case "BCS_SPIRIT": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Speak to the spirit", "Ullek inner tomb",
				"Speak to the spirit in the inner tomb.", new WorldPoint(3377, 9248, 0));
			case "BCS_KEY": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Retrieve the rusty key", "Ullek inner tomb",
				"Search the urn at the back for the rusty key.", new WorldPoint(3368, 9248, 0));
			case "BCS_TOMB_BACK": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Leave the inner tomb", "Ullek inner tomb",
				"Return through the eastern door.", new WorldPoint(3389, 9248, 0));
			case "BCS_RIDDLE_BACK": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Leave the riddle room", "Ullek riddle room",
				"Return to the trap corridors through the eastern door.", new WorldPoint(3405, 9248, 0));
			case "BCS_UP": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Climb to the upper tomb", "Ullek lower tomb",
				"Use the stairway back to the upper chamber.", new WorldPoint(3438, 9248, 0));
			case "BCS_UNLOCK_BOSS": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Unlock the Champion's door", "Ullek upper tomb",
				"Bring ranged gear and supplies. Unlock the door with the rusty key.", new WorldPoint(3433, 9248, 2));
			case "BCS_BOSS_DOOR": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Re-enter the Champion's room", "Ullek upper tomb",
				"Open the unlocked door when ready to fight.", new WorldPoint(3433, 9248, 2));
			case "BCS_CHAMPION": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Defeat the Champion of Scabaras", "Ullek boss room",
				"Keep your distance and deal with scarab swarms and shadow rifts.", new WorldPoint(3413, 9248, 2));
			case "BCS_PRIEST_OUTER": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Open the outer door to the priest", "Ullek upper tomb",
				"Enter the outer passage after defeating the Champion.", new WorldPoint(3433, 9248, 2));
			case "BCS_PRIEST_INNER": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Enter the priest's chamber", "Ullek upper passage",
				"Pass through the inner door to the High Priest.", new WorldPoint(3427, 9248, 2));
			case "BCS_SCABARAS": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Speak to the High Priest of Scabaras", "Ullek boss room",
				"Speak to the priest about the cure.", new WorldPoint(3413, 9248, 2));
			case "BCS_LEAVE_ARENA": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Leave the priest's chamber", "Ullek boss room",
				"Pass back into the upper passage.", new WorldPoint(3427, 9248, 2));
			case "BCS_LEAVE_PASSAGE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Return to the upper tomb", "Ullek upper passage",
				"Go through the outer door towards the dungeon stairs.", new WorldPoint(3433, 9248, 2));
			case "BCS_LEAVE_DUNGEON": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Leave the dungeon", "Ullek upper tomb",
				"Use the exit to return to the ruins.", new WorldPoint(3439, 9248, 2));
			case "BCS_RUINS_OUT": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Descend from the Ruins of Ullek", "South-east steps, Ullek",
				"Climb down the steps before travelling to Nardah.", new WorldPoint(3417, 2805, 0));
			case "BCS_NARDAH": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Meet Maisa and Zahur", "Nardah",
				"Ask about making a cure.", new WorldPoint(3425, 2909, 0));
			case "BCS_BEEF": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Buy meat for the crocodile", "Nardah General Store",
				"Buy cooked meat if you have no suitable meat.", new WorldPoint(3415, 2908, 0));
			case "BCS_STONES": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Attempt the River Elid crossing", "River Elid stepping stones",
				"Bring one suitable meat portion and attempt the crossing.", new WorldPoint(3353, 2923, 0));
			case "BCS_LILY": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Gather the Lily of the Elid", "River Elid stepping stones",
				"Cross the stones again and pick the lily.", new WorldPoint(3353, 2927, 0));
			case "BCS_ZAHUR_LILY": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Bring the lily to Zahur", "Nardah",
				"Give Zahur the Lily of the Elid.", new WorldPoint(3425, 2909, 0));
			case "BCS_ZAHUR": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Ask Zahur to prepare the cure", "Nardah",
				"Speak to Zahur to begin warming the equipment.", new WorldPoint(3425, 2909, 0));
			case "BCS_CHEMISTRY": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Warm the chemistry equipment", "Zahur's chemistry table",
				"Use the guide to adjust the three valves to the marked temperature.", new WorldPoint(3424, 2905, 0));
			case "BCS_GET_CURE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Collect the cure crate", "Nardah",
				"Speak to Zahur to collect the cure.", new WorldPoint(3425, 2909, 0));
			case "BCS_DELIVER_CURE": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Deliver the cure", "Great Temple, Sophanem",
				"Give the cure crate to the High Priest.", new WorldPoint(3281, 2772, 0));
			case "BCS_SOPHANEM": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Speak to the High Priest again", "Great Temple, Sophanem",
				"Ask the High Priest about the next step.", new WorldPoint(3281, 2772, 0));
			case "BCS_AKH_START": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Prepare for the Menaphite Akh", "Necropolis",
				"Bring melee gear and speak to Maisa when ready.", new WorldPoint(3327, 2740, 0));
			case "BCS_AKH": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Defeat the Menaphite Akh", "Necropolis encounter",
				"Move behind the Akh to avoid lightning. Defeat shadow copies promptly.", new WorldPoint(3327, 2740, 0));
			case "BCS_OSMAN": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Speak to Osman", "Maisa's campsite",
				"Speak to Osman after the Akh fight.", new WorldPoint(3369, 2799, 0));
			case "BCS_FINISH": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Finish Beneath Cursed Sands", "Great Temple, Sophanem",
				"Speak to Maisa or the High Priest and leave space for the two rewards.", new WorldPoint(3281, 2772, 0));
			case "BCS_PARTISAN": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Claim the Keris partisan", "Al Kharid palace",
				"Ask Selim for the Keris partisan owed to you.", new WorldPoint(3287, 3179, 0));
			case "BCS_CIRCLET": return new Definition(QuestHelperQuest.BENEATH_CURSED_SANDS, "Claim the circlet of water", "Great Temple, Sophanem",
				"Ask the High Priest for the circlet owed to you.", new WorldPoint(3281, 2772, 0));
			default: throw new IllegalArgumentException("Unknown Beneath Cursed Sands checkpoint " + name);
		}
	}

	private static Definition contactDefinitions(String name)
	{
		switch (name)
		{
			case "CT_START": return new Definition(QuestHelperQuest.CONTACT, "Ask the High Priest about Menaphos", "Great Temple, Sophanem",
				"Speak to the High Priest and suggest an underground route.", new WorldPoint(3281, 2772, 0));
			case "CT_JEX": return new Definition(QuestHelperQuest.CONTACT, "Ask Jex about the tunnels", "Temple of the Lesser Gods, Sophanem",
				"Talk to Jex northeast of the city.", new WorldPoint(3312, 2799, 0));
			case "CT_ENTER": return new Definition(QuestHelperQuest.CONTACT, "Enter the ruined bank", "Temple of the Lesser Gods",
				"Climb down the trapdoor east of Jex.", ContactProgress.TEMPLE);
			case "CT_LIGHT": return new Definition(QuestHelperQuest.CONTACT, "Get missing light supplies", "Ruined Sophanem bank",
				"Buy the missing torch or tinderbox from the guard.", ContactProgress.BANK);
			case "CT_IGNITE": return new Definition(QuestHelperQuest.CONTACT, "Light or relight the lamp", "Inventory",
				"Use a tinderbox on your unlit light source.", null);
			case "CT_MAZE": return new Definition(QuestHelperQuest.CONTACT, "Enter the Sophanem dungeon", "Ruined Sophanem bank",
				"Bring a lit light source and descend into the maze.", new WorldPoint(2766, 5130, 0));
			case "CT_LADDER": return new Definition(QuestHelperQuest.CONTACT, "Cross the trap maze", "Sophanem dungeon upper level",
				"Follow the marked route to the correct south-west ladder.", new WorldPoint(2116, 4365, 2));
			case "CT_PIT": return new Definition(QuestHelperQuest.CONTACT, "Climb back to the trap maze", "Sophanem dungeon lower level",
				"Relight your light source if possible. Climb the nearest ladder out of the lower cavern.", null);
			case "CT_RESUPPLY": return new Definition(QuestHelperQuest.CONTACT, "Return to the guard for light supplies", "Sophanem dungeon upper level",
				"Return through the maze to the entrance ladder. Resupply in the room above.", new WorldPoint(2166, 4409, 2));
			case "CT_NOTES": return new Definition(QuestHelperQuest.CONTACT, "Search Kaleef's body", "Sophanem chasm",
				"Search Kaleef for his written orders.", new WorldPoint(2284, 4315, 0));
			case "CT_READ": return new Definition(QuestHelperQuest.CONTACT, "Read Kaleef's orders", "Inventory",
				"Read the parchment recovered from Kaleef.", null);
			case "CT_MAISA": return new Definition(QuestHelperQuest.CONTACT, "Talk to Maisa across the chasm", "Sophanem chasm",
				"Tell Maisa Prince Ali was held in Draynor Village and Leela helped.", new WorldPoint(2258, 4317, 0));
			case "CT_FIRST_CHASM_UP": return new Definition(QuestHelperQuest.CONTACT, "Climb out of the chasm", "Sophanem chasm",
				"Retrace your steps to the ladder back into the upper maze.", new WorldPoint(2284, 4315, 0));
			case "CT_FIRST_MAZE_UP": return new Definition(QuestHelperQuest.CONTACT, "Return through the trap maze", "Sophanem dungeon upper level",
				"Follow the return route to the entrance ladder.", new WorldPoint(2166, 4409, 2));
			case "CT_FIRST_BANK_UP": return new Definition(QuestHelperQuest.CONTACT, "Return to the surface", "Ruined Sophanem bank",
				"Climb the ladder from the ruined bank to the temple.", ContactProgress.BANK);
			case "CT_OSMAN": return new Definition(QuestHelperQuest.CONTACT, "Ask Osman to meet Maisa", "Al Kharid palace",
				"Tell Osman it could drive a wedge between the Menaphite cities.", new WorldPoint(3287, 3179, 0));
			case "CT_PLAN": return new Definition(QuestHelperQuest.CONTACT, "Show Osman the secret entrance", "North of Sophanem",
				"Tell Osman about the entrance north of Sophanem.", new WorldPoint(3285, 2812, 0));
			case "CT_RETURN": return new Definition(QuestHelperQuest.CONTACT, "Return prepared for the Giant Scarab", "Temple of the Lesser Gods",
				"Bring a light and combat supplies, then climb down east of Jex.", ContactProgress.TEMPLE);
			case "CT_BOSS_MAZE": return new Definition(QuestHelperQuest.CONTACT, "Re-enter the trap maze", "Ruined Sophanem bank",
				"Descend with your light and Giant Scarab supplies.", new WorldPoint(2766, 5130, 0));
			case "CT_BOSS_LADDER": return new Definition(QuestHelperQuest.CONTACT, "Enter the Giant Scarab instance", "Sophanem dungeon upper level",
				"Check your supplies before taking the south-west ladder. The fight starts after the cutscene.", new WorldPoint(2116, 4365, 2));
			case "CT_SCARAB": return new Definition(QuestHelperQuest.CONTACT, "Defeat the Giant Scarab", "Sophanem chasm",
				"Defeat the Giant Scarab. Watch your health, prayer and poison.", new WorldPoint(2272, 4323, 0));
			case "CT_REPORT": return new Definition(QuestHelperQuest.CONTACT, "Speak to Osman after the fight", "Sophanem chasm",
				"Talk to Osman after defeating the Giant Scarab.", new WorldPoint(2272, 4323, 0));
			case "CT_KERIS": return new Definition(QuestHelperQuest.CONTACT, "Collect Kaleef's Keris", "Sophanem chasm",
				"Pick up the Keris while it is on the ground.", new WorldPoint(2272, 4323, 0));
			case "CT_CHASM_UP": return new Definition(QuestHelperQuest.CONTACT, "Climb out of the chasm", "Sophanem chasm",
				"Retrace your steps to the ladder back into the upper maze.", new WorldPoint(2284, 4315, 0));
			case "CT_MAZE_UP": return new Definition(QuestHelperQuest.CONTACT, "Return through the trap maze", "Sophanem dungeon upper level",
				"Follow the return route to the entrance ladder.", new WorldPoint(2166, 4409, 2));
			case "CT_BANK_UP": return new Definition(QuestHelperQuest.CONTACT, "Return to the surface", "Sophanem bank",
				"Climb the ladder to the Temple of the Lesser Gods.", ContactProgress.BANK);
			case "CT_FINISH": return new Definition(QuestHelperQuest.CONTACT, "Report back to the High Priest", "Great Temple, Sophanem",
				"Report to the High Priest to complete Contact! and open the bank.", new WorldPoint(3281, 2772, 0));
			case "CT_REPLACE_LAMP": return new Definition(QuestHelperQuest.CONTACT, "Reclaim the combat lamp", "Great Temple, Sophanem",
				"Ask the High Priest for a replacement combat lamp.", new WorldPoint(3281, 2772, 0));
			case "CT_LAMP": return new Definition(QuestHelperQuest.CONTACT, "Use the remaining combat lamp wishes", "Inventory",
				"Rub the combat lamp and choose a listed combat skill.", null);
			default: throw new IllegalArgumentException("Unknown Contact! checkpoint " + name);
		}
	}

	private static Definition princeAliDefinitions(String name)
	{
		switch (name)
		{
			case "ALI_START": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Ask Hassan about the rescue", "Al Kharid palace",
				"Speak to Chancellor Hassan about rescuing Prince Ali.", new WorldPoint(3298, 3163, 0));
			case "ALI_OSMAN": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Get the rescue instructions", "Al Kharid palace",
				"Talk to Osman outside the palace.", new WorldPoint(3286, 3180, 0));
			case "ALI_WIG": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Ask Ned to make a wig", "Ned’s house, Draynor",
				"Give Ned three balls of wool for a plain wig.", new WorldPoint(3097, 3257, 0));
			case "ALI_YELLOW": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Get yellow dye from Aggie", "Aggie’s house, Draynor",
				"Ask Aggie for yellow dye using two onions and five coins.", new WorldPoint(3086, 3257, 0));
			case "ALI_DYE": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Dye the disguise wig", "Inventory",
				"Use yellow dye on the plain wig.", null);
			case "ALI_PASTE": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Have Aggie make skin paste", "Aggie’s house, Draynor",
				"Bring redberries, ashes, flour and a bucket or jug of water.", new WorldPoint(3086, 3257, 0));
			case "ALI_PRINT": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Take a print of Lady Keli’s key", "Draynor jail",
				"Talk to Lady Keli, ask to touch her key and take a print with soft clay.", new WorldPoint(3127, 3244, 0));
			case "ALI_KEY_LUM": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Cast the bronze key", "Lumbridge furnace",
				"Use the key print on the furnace with a bronze bar.", new WorldPoint(3227, 3256, 0));
			case "ALI_KEY_EDGE": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Cast the bronze key", "Edgeville furnace",
				"Use the key print on the furnace with a bronze bar.", new WorldPoint(3109, 3500, 0));
			case "ALI_REPLACE": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Replace the missing bronze key", "Leela, east of Draynor",
				"Ask Leela to replace the bronze key for 15 coins.", new WorldPoint(3113, 3262, 0));
			case "ALI_LEELA": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Review the escape plan with Leela", "Leela, east of Draynor",
				"Take the disguise, bronze key, rope and beer to Leela.", new WorldPoint(3113, 3262, 0));
			case "ALI_JOE": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Distract Joe", "Draynor jail",
				"Offer Joe the remaining beers and finish the conversation.", new WorldPoint(3124, 3245, 0));
			case "ALI_TIE": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Tie up Lady Keli", "Draynor jail",
				"Use rope on Lady Keli after Joe is distracted.", new WorldPoint(3127, 3244, 0));
			case "ALI_DOOR": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Open Prince Ali’s cell", "Draynor jail",
				"Use the bronze key on the cell door. Tie up Lady Keli again if she has returned.", new WorldPoint(3123, 3243, 0));
			case "ALI_FREE": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Give Prince Ali his disguise", "Draynor jail cell",
				"Take the yellow wig, skin paste and pink skirt to Prince Ali.", new WorldPoint(3123, 3240, 0));
			case "ALI_FINISH": return new Definition(QuestHelperQuest.PRINCE_ALI_RESCUE, "Report the rescue to Hassan", "Al Kharid palace",
				"Return to Hassan to claim the reward.", new WorldPoint(3298, 3163, 0));
			default: throw new IllegalArgumentException("Unknown Prince Ali Rescue checkpoint " + name);
		}
	}

	private static Definition graveyardDefinitions(String name)
	{
		switch (name)
		{
			case "GY_START": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Speak to Olaf about the parchment", "Olaf’s camp",
				"Ask Olaf about Ulfric’s parchment. If it is missing, tell him before going to the wreck.", new WorldPoint(2724, 3729, 0));
			case "GY_DIG": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Dig into the Brine Rat Cavern", "Windswept tree",
				"Dig by the windswept tree to recover the parchment.", new WorldPoint(2748, 3732, 0));
			case "GY_KEY": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Get a skeleton gate key", "Brine Rat Cavern",
				"Defeat a skeleton Fremennik and pick up its shaped key.", new WorldPoint(2727, 10141, 0));
			case "GY_WALL": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Pass the picture wall", "Brine Rat Cavern",
				"Open the picture wall to reach the walkway.", new WorldPoint(2707, 10147, 0));
			case "GY_COAST_KEY": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Get a gate key beyond the wall", "Brine Rat Cavern coast",
				"Defeat a skeleton on the coast for the walkway gate key.", new WorldPoint(2717, 10159, 0));
			case "GY_GATE": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Open the walkway gate", "Brine Rat Cavern walkway",
				"Walk to the gate and match the key to its keyhole.", new WorldPoint(2725, 10168, 0));
			case "GY_PARCHMENT": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Recover Ulfric’s parchment", "Brine Rat Cavern wreck",
				"Search the chest for a replacement parchment.", new WorldPoint(2740, 10164, 0));
			case "GY_OLAF": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Show the parchment to Olaf", "Olaf’s camp",
				"Take the recovered parchment back to Olaf.", new WorldPoint(2724, 3729, 0));
			case "GY_VOLF": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Discuss the expedition with Volf", "Rellekka helmet shop",
				"Show Volf the parchment and arrange the voyage. Volf offers a boat for 5,000 coins.", new WorldPoint(2654, 3694, 0));
			case "GY_BOARD": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Board the expedition boat", "Rellekka",
				"Board Volf’s boat or use your own suitable boat if you chose that option.", new WorldPoint(2654, 3694, 0));
			case "GY_SAIL": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Sail to Weissmere", "Weissmere dock",
				"Sail to Weissmere and disembark. Follow the in-game guide to avoid the kraken.", new WorldPoint(2754, 3968, 0));
			case "GY_AXE": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Collect a bronze axe", "Weissmere supply crate",
				"Search the supply crate if you arrived without an axe.", new WorldPoint(2758, 3979, 0));
			case "GY_PROW": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Clear the blocked prow", "Weissmere wreck",
				"Chop the blocked prow with an axe.", new WorldPoint(2762, 3970, 0));
			case "GY_INTRO": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Meet Volf on Weissmere", "Weissmere wreck",
				"Talk to Volf after landing.", new WorldPoint(2758, 3975, 0));
			case "GY_CHEST": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Recover the captain’s log", "Weissmere wreck",
				"Pass the prow and open the chest.", new WorldPoint(2766, 3970, 0));
			case "GY_SHOW": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Show the sealed log to Volf", "Weissmere wreck",
				"Bring the log back to Volf.", new WorldPoint(2758, 3975, 0));
			case "GY_SPY": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Get a spyglass", "Weissmere wreck",
				"Ask Volf for a spyglass if you left yours on the boat.", new WorldPoint(2758, 3975, 0));
			case "GY_MAST": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Climb the mast", "Weissmere wreck",
				"Use the spyglass at the mast and follow the scene.", new WorldPoint(2762, 3975, 0));
			case "GY_MINIONS": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Defend Volf from the skeletons", "Weissmere wreck",
				"Defeat the skeleton minions and finish the scene with Volf.", new WorldPoint(2759, 3974, 0));
			case "GY_FIRST_RETURN": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Finish the first Weissmere scene", "Weissmere wreck",
				"Finish the scene to return to Rellekka.", new WorldPoint(2759, 3974, 0));
			case "GY_BRUNDT": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Report the first visit to Brundt", "Rellekka longhall",
				"Tell Brundt what happened at Weissmere.", new WorldPoint(2659, 3670, 0));
			case "GY_LOG_REPLACE": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Recover the captain’s log from Brundt", "Rellekka longhall",
				"Ask Brundt for a replacement logbook.", new WorldPoint(2659, 3670, 0));
			case "GY_READ": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Read the captain’s log", "Rellekka longhall",
				"Read the unsealed log in your inventory.", new WorldPoint(2659, 3670, 0));
			case "GY_REPORT_LOG": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Discuss the log with Brundt", "Rellekka longhall",
				"Ask Brundt about Weissmere after reading the log.", new WorldPoint(2659, 3670, 0));
			case "GY_FOSS": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Ask Fossegrimen about binding stakes", "Fossegrimen’s altar",
				"Ask how to stop Ræun and have Fossegrimen enchant the log.", new WorldPoint(2626, 3598, 0));
			case "GY_EVAC": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Leave Weissmere to replace the missing stakes", "Inventory",
				"Use an available teleport to leave the encounter so you can prepare more binding stakes.", null);
			case "GY_ENCHANT_LOG": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Have Fossegrimen enchant the log", "Fossegrimen’s altar",
				"Bring the captain’s log to Fossegrimen for enchantment.", new WorldPoint(2626, 3598, 0));
			case "GY_CARVE": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Carve the remaining stakes", "Inventory",
				"Use a knife on arctic pine logs with the enchanted logbook.", null);
			case "GY_ESSENCE": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Prepare the remaining soul essence", "Inventory",
				"Use a chisel or hammer on soul runes to make the required essence.", null);
			case "GY_FIRE": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Infuse the stakes at the Fire Altar", "Fire Altar",
				"Take your stakes and soul essence into the altar. Use the essence on the stakes.", new WorldPoint(3312, 3254, 0));
			case "GY_ASTRAL": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Infuse the stakes at the Astral Altar", "Astral Altar",
				"Use the soul essence on the remaining basic stakes at the Astral Altar.", new WorldPoint(2158, 3864, 0));
			case "GY_ENCHANT": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Enchant the infused stakes", "Inventory",
				"Use the infused stakes and follow Fossegrimen’s dialogue. Keep food for the enchantment effects.", null);
			case "GY_SHOW_STAKES": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Show the binding stakes to Brundt", "Rellekka longhall",
				"Show Brundt the seven enchanted stakes before joining the warband.", new WorldPoint(2659, 3670, 0));
			case "GY_WARBAND": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Sail with the Fremennik warrior", "Rellekka long dock",
				"Speak to the Fremennik warrior to land on or return to Weissmere.", new WorldPoint(2632, 3704, 0));
			case "GY_STAKE_1": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Secure and stake the first echo", "Weissmere north-west wreck",
				"Follow the wrecks, defeat the guards if present, and plant the first stake.", new WorldPoint(2763, 4025, 0));
			case "GY_STAKE_2": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Secure and stake the second echo", "Weissmere north-east wreck",
				"Cross the wrecks and plant a binding stake at the second echo.", new WorldPoint(2809, 4025, 0));
			case "GY_STAKE_3": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Secure and stake the third echo", "Weissmere east wreck",
				"Follow the wrecks south and plant the third binding stake.", new WorldPoint(2811, 3973, 0));
			case "GY_SHORTCUT": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Open the shortcut to the cave", "Weissmere central wreck",
				"Use an axe to clear the shortcut for easier re-entry.", new WorldPoint(2770, 3991, 0));
			case "GY_CAVE": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Enter the Prison of Ræun", "Weissmere cave entrance",
				"Follow the open route into the cave.", new WorldPoint(2801, 3995, 0));
			case "GY_STAKE_4": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Secure and stake the fourth echo", "Prison of Ræun",
				"Defeat the guards if present and plant the fourth stake.", new WorldPoint(2767, 10502, 0));
			case "GY_STAKE_5": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Secure and stake the fifth echo", "Prison of Ræun",
				"Follow the obstacle route and plant the fifth stake.", new WorldPoint(2768, 10565, 0));
			case "GY_STAKE_6": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Secure and stake the sixth echo", "Prison of Ræun",
				"Follow the obstacle route and plant the sixth stake.", new WorldPoint(2668, 10552, 0));
			case "GY_STAKE_7": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Plant the final binding stake", "Ræun’s chamber",
				"Plant the last binding stake and prepare to fight.", new WorldPoint(2719, 10528, 0));
			case "GY_BOSS": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Defeat Ræun", "Ræun’s chamber",
				"Follow the combat guide to defeat Ræun.", new WorldPoint(2719, 10528, 0));
			case "GY_RETURN": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Return to Rellekka from Weissmere", "Weissmere dock",
				"After the fight, find the Fremennik warrior on the dock for the return trip, or use an available teleport.", new WorldPoint(2754, 3968, 0));
			case "GY_REPORT": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Report Ræun’s defeat", "Rellekka longhall",
				"Report back to Brundt.", new WorldPoint(2659, 3670, 0));
			case "GY_BARD": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Request a memorial song", "Rellekka market",
				"Ask Olaf the Bard for a song about Weissmere.", new WorldPoint(2672, 3684, 0));
			case "GY_MEMORIAL": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Tell Brundt the bard is ready", "Rellekka longhall",
				"Return to Brundt to begin the memorial.", new WorldPoint(2659, 3670, 0));
			case "GY_VISION": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Resolve the vision", "Weissmere vision",
				"Follow the dialogue with Volf, Olaf and Brundt, then free Ræun.", new WorldPoint(1312, 6437, 0));
			case "GY_FINISH": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Finish with Brundt after the vision", "Rellekka longhall",
				"Speak to Brundt after leaving the vision to finish the quest.", new WorldPoint(2659, 3670, 0));
			case "GY_CLAIM": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Claim remaining salt-crusted lamps", "Rellekka longhall",
				"Ask Brundt for the unspent lamps you are missing.", new WorldPoint(2659, 3670, 0));
			case "GY_LAMP": return new Definition(QuestHelperQuest.THE_GRAVEYARD, "Use the carried salt-crusted lamps", "Inventory",
				"Use the lamps for 75,000 XP each in Attack, Strength, Defence, Hitpoints or Prayer.", null);
			default: throw new IllegalArgumentException("Unknown Graveyard checkpoint " + name);
		}
	}

	private static Definition olafDefinitions(String name)
	{
		switch (name)
		{
			case "OL_START": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Speak to Olaf Hradson", "North-east of Rellekka",
				"Ask Olaf about his shipwreck and the carvings.", new WorldPoint(2722, 3727, 0));
			case "OL_LOG": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Cut a windswept log", "Windswept tree",
				"Use an axe at the windswept tree east of Olaf with at least 50 current Woodcutting.", new WorldPoint(2749, 3735, 0));
			case "OL_CARVE": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Take the log to Olaf", "Olaf’s camp",
				"Give the windswept log to Olaf and collect both carvings.", new WorldPoint(2722, 3727, 0));
			case "OL_REPLACE": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Recover the missing carvings", "Olaf’s camp",
				"Ask Olaf for a replacement for each missing carving before returning to Rellekka.", new WorldPoint(2722, 3727, 0));
			case "OL_INGRID": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Deliver Ingrid’s carving", "Rellekka well",
				"Give the crude carving to Ingrid Hradson.", new WorldPoint(2670, 3670, 0));
			case "OL_VOLF": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Deliver Volf’s carving", "Rellekka helmet shop",
				"Give the cruder carving to Volf Olafson.", new WorldPoint(2662, 3700, 0));
			case "OL_REPORT": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Return to Olaf for damp planks", "Olaf’s camp",
				"Ask Olaf for the planks for his fire.", new WorldPoint(2722, 3727, 0));
			case "OL_FIRE": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Light Olaf’s fire", "Olaf’s campfire",
				"Use the damp planks on the embers with a tinderbox and at least 40 current Firemaking.", new WorldPoint(2724, 3728, 0));
			case "OL_MAP": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Collect Sven’s map", "Olaf’s camp",
				"Speak to Olaf for the map. Giving him food is optional.", new WorldPoint(2722, 3727, 0));
			case "OL_ENTER": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Dig into the Brine Rat Cavern", "Windswept tree",
				"Read Sven’s map if you still have it, then dig beside the windswept tree with a spade.", new WorldPoint(2748, 3732, 0));
			case "OL_KEY": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Obtain a gate key", "Brine Rat Cavern, east tunnel",
				"Defeat a skeleton Fremennik and pick up its gate key.", new WorldPoint(2727, 10141, 0));
			case "OL_WALL": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Pass the picture wall", "Brine Rat Cavern, picture wall",
				"Solve the skull puzzle or open the wall again if it is already solved.", new WorldPoint(2707, 10147, 0));
			case "OL_COAST_KEY": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Recover a gate key beyond the wall", "Brine Rat Cavern, first coast",
				"Defeat a skeleton on this side of the picture wall and pick up its key.", new WorldPoint(2717, 10159, 0));
			case "OL_SUPPLIES": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Gather walkway repair materials", "Brine Rat Cavern, first coast",
				"Collect the missing loose rope and rotten barrels from the room before the walkway.", new WorldPoint(2717, 10159, 0));
			case "OL_REPAIR_W": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Repair the first walkway gap", "Brine Rat Cavern, walkway",
				"Walk to the first gap and repair it with one barrel and three ropes.", new WorldPoint(2722, 10168, 0));
			case "OL_REPAIR_E": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Repair the second walkway gap", "Brine Rat Cavern, walkway",
				"Walk to the second gap and repair it with one barrel and three ropes.", new WorldPoint(2724, 10168, 0));
			case "OL_GATE": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Unlock the walkway gate", "Brine Rat Cavern, rusty gate",
				"Walk to the gate and select the keyhole matching the shape of your key.", new WorldPoint(2725, 10168, 0));
			case "OL_BOSS": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Defeat Ulfric", "Brine Rat Cavern, wreck",
				"Search the chest to summon Ulfric, then defeat him.", new WorldPoint(2740, 10164, 0));
			case "OL_FINISH": return new Definition(QuestHelperQuest.OLAFS_QUEST, "Claim the treasure", "Brine Rat Cavern, wreck",
				"Search the chest after defeating Ulfric. Keep Sven’s parchment for The Graveyard.", new WorldPoint(2740, 10164, 0));
			default: throw new IllegalArgumentException("Unknown Olaf’s Quest checkpoint " + name);
		}
	}

	private static Definition exilesDefinitions(String name)
	{
		switch (name)
		{
			case "FX_KEGS": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Buy beer for the feast", "Rellekka longhall",
				"Buy two kegs from Thora while she will still trade with you.", new WorldPoint(2662, 3673, 0));
			case "FX_START": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Speak to Brundt", "Rellekka longhall",
				"Ask Brundt about the disturbance in Rellekka.", new WorldPoint(2658, 3669, 0));
			case "FX_FREY": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Question Freygerd", "North Rellekka",
				"Ask Freygerd what happened by the sandpit.", new WorldPoint(2668, 3703, 0));
			case "FX_YOUNG": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Investigate the sandpit", "North Rellekka sandpit",
				"Search the sandpit and defeat the basilisk youngling with a mirror shield equipped.", new WorldPoint(2668, 3708, 0));
			case "FX_LETTER": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Recover and read the letter", "North Rellekka sandpit",
				"Pick up the unsealed letter or search the sandpit again for it, then read it.", new WorldPoint(2668, 3708, 0));
			case "FX_FANG": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Recover the fang", "North Rellekka rockslide",
				"Search the rockslide west of the sandpit.", new WorldPoint(2659, 3704, 0));
			case "FX_GLAND": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Recover the venom gland", "Freygerd’s house",
				"Search the boxes south of Freygerd’s house.", new WorldPoint(2668, 3699, 0));
			case "FX_EVIDENCE": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Show Freygerd the evidence", "Freygerd’s house",
				"Take the letter, fang and venom gland to Freygerd.", new WorldPoint(2668, 3703, 0));
			case "FX_BRUNDT": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Report the investigation to Brundt", "Rellekka longhall",
				"Read the note from Brundt and finish the conversation about the investigation.", new WorldPoint(2658, 3669, 0));
			case "FX_EXILE": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Learn how to restore V’s shield", "South-east of Rellekka",
				"Ask Brundt about all four parts of V’s shield.", new WorldPoint(2705, 3634, 0));
			case "FX_SHIELD": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Obtain a Fremennik shield", "Rellekka marketplace",
				"Fight market guards or Rellekka warriors for the original Fremennik shield. Waterbirth dagannoth and Bardur are alternatives.", new WorldPoint(2659, 3675, 0));
			case "FX_BARDUR": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Collect a Fremennik shield from Bardur", "Rellekka Waterbirth ferry",
				"Take Jarvald’s boat and follow the Waterbirth Dungeon route to Bardur. Bring his fee or an activated ring of charos.", new WorldPoint(2621, 3693, 0));
			case "FX_SEAL": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Replace the seal of passage", "Brundt’s camp",
				"Ask the exiled Brundt south-east of Rellekka for a seal before leaving for Lunar Isle.", new WorldPoint(2705, 3634, 0));
			case "FX_GLASS": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Ask Baba Yaga to imbue the glass", "Lunar Isle chicken house",
				"Bring molten glass to Baba Yaga in the walking house.", new WorldPoint(2085, 3931, 0));
			case "FX_ALTAR": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Make lunar glass", "Astral Altar",
				"Use the imbued glass at the altar with 100 astral runes.", new WorldPoint(2158, 3864, 0));
			case "FX_ORE": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Mine the remaining lunar ore", "Lunar Isle mine",
				"Mine enough lunar ore so that your ores and bars add up to three.", new WorldPoint(2142, 3944, 0));
			case "FX_BAR": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Smelt the remaining lunar bars", "Edgeville furnace",
				"Smelt the remaining ore at a furnace. Use the bars you already have.", new WorldPoint(3109, 3500, 0));
			case "FX_SIGIL": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Smith V’s sigil", "West Varrock anvil",
				"Use three lunar bars and a hammer at an anvil.", new WorldPoint(3188, 3424, 0));
			case "FX_BLESS": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Enchant V’s sigil", "Fossegrimen’s altar",
				"Ask Fossegrimen to enchant the sigil.", new WorldPoint(2626, 3598, 0));
			case "FX_GEYSER": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Test the Mountain Camp geyser", "Mountain Camp geyser",
				"Bring your pet rock and attempt to put it into the large geyser.", new WorldPoint(2766, 3675, 0));
			case "FX_PEER": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Ask Peer about the pet rock", "Rellekka marketplace",
				"Ask Peer the Seer to erase your attachment to the pet rock.", new WorldPoint(2633, 3667, 0));
			case "FX_SOAK": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Put the rock into the geyser", "Mountain Camp geyser",
				"Put the pet rock into the geyser after speaking to Peer.", new WorldPoint(2766, 3675, 0));
			case "FX_FISH": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Fish out the polishing rock", "Mountain Camp geyser",
				"Wear ice gloves or smiths gloves (i) and retrieve the rock with a rod.", new WorldPoint(2766, 3675, 0));
			case "FX_COMBINE": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Recreate V’s shield", "Brundt’s camp",
				"Combine the Fremennik shield, lunar glass, enchanted sigil and polishing rock with a glassblowing pipe.", new WorldPoint(2705, 3634, 0));
			case "FX_REPORT": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Show V’s shield to Brundt", "Brundt’s camp",
				"Show Brundt the restored shield.", new WorldPoint(2705, 3634, 0));
			case "FX_RASOLO": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Replace the missing beer", "Rasolo’s camp",
				"Buy the remaining kegs from Rasolo south-east of Baxtorian Falls.", new WorldPoint(2531, 3420, 0));
			case "FX_TOAST": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Give Brundt the two kegs", "Brundt’s camp",
				"Bring two kegs of beer to Brundt for the feast.", new WorldPoint(2705, 3634, 0));
			case "FX_LONGHALL": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Meet Brundt in Rellekka again", "Rellekka longhall",
				"Speak to Brundt with V’s shield and your combat equipment ready.", new WorldPoint(2658, 3669, 0));
			case "FX_DEFEND": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Defend the Rellekka marketplace", "Rellekka marketplace",
				"Equip V’s shield and help defeat basilisks until the defence is complete.", new WorldPoint(2644, 3677, 0));
			case "FX_SAIL": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Take the boat to the Island of Stone", "North-west Rellekka docks",
				"Board the Fremennik boat at the north-west dock.", new WorldPoint(2623, 3693, 0));
			case "FX_ISLE": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Speak to Brundt on the island", "Island of Stone cave",
				"Meet Brundt at the sealed cave entrance.", new WorldPoint(2466, 4010, 0));
			case "FX_PUZZLE": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Open the rune lock", "Island of Stone cave",
				"Solve the rune lock. Green ticks mark an exact match and red ticks mark a correct rune in the wrong place.", new WorldPoint(2465, 4012, 0));
			case "FX_ENTER": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Enter the sealed cave", "Island of Stone cave",
				"Enter with V’s shield, combat gear, food and stat restores.", new WorldPoint(2465, 4012, 0));
			case "FX_TYPHOR": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Defeat Typhor", "Island of Stone boss chamber",
				"Fight Typhor with V’s shield equipped.", new WorldPoint(2457, 10384, 0));
			case "FX_JORM": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Defeat the Jormungand", "Island of Stone boss chamber",
				"Keep V’s shield equipped, turn away from the red gaze and break free from stone.", new WorldPoint(2457, 10384, 0));
			case "FX_FINALE": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Complete the cave cutscene", "Island of Stone boss chamber",
				"Finish the conversation with Brundt after the battles.", new WorldPoint(2457, 10384, 0));
			case "FX_FINISH": return new Definition(QuestHelperQuest.THE_FREMENNIK_EXILES, "Finish with Brundt", "Rellekka longhall",
				"Speak to Brundt in the longhall to complete the quest.", new WorldPoint(2658, 3669, 0));
			default: throw new IllegalArgumentException("Unknown Exiles checkpoint " + name);
		}
	}

	private static Definition islesDefinitions(String name)
	{
		switch (name)
		{
			case "FI_START": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Speak to Mord Gunnars", "North Rellekka dock",
				"Ask Mord Gunnars about work on Jatizso.", new WorldPoint(2644, 3709, 0));
			case "FI_TUNA": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Bring a raw tuna to Gjuki", "Jatizso longhall",
				"Speak to King Gjuki and give his cat a raw tuna when asked.", new WorldPoint(2407, 3804, 0));
			case "FI_ASK_ORE": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Ask Gjuki about the ore shipment", "Jatizso longhall",
				"Continue speaking with Gjuki to learn which ore he wants.", new WorldPoint(2407, 3804, 0));
			case "FI_ORE": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Deliver the requested ore", "Jatizso longhall",
				"Give Gjuki the ore for your Mining tier. He accepts noted ore.", new WorldPoint(2407, 3804, 0));
			case "FI_JESTER_ORDER": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Speak to Gjuki about spying", "Jatizso longhall",
				"Finish Gjuki’s orders for the trip to Neitiznot.", new WorldPoint(2407, 3804, 0));
			case "FI_OUTFIT": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect the jester outfit", "Jatizso longhall",
				"Search the chest behind Gjuki for any missing pieces.", new WorldPoint(2407, 3800, 0));
			case "FI_SLUG_ONE": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Brief with Slug", "Neitiznot",
				"Wear only the complete jester outfit and speak to Slug.", new WorldPoint(2335, 3811, 0));
			case "FI_SPY_ONE": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Perform for Mawnis", "Neitiznot longhall",
				"Follow the guide through the first performance.", new WorldPoint(2335, 3800, 0));
			case "FI_REPORT_ONE": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Report the first performance", "Neitiznot",
				"Report what you heard to Slug.", new WorldPoint(2335, 3811, 0));
			case "FI_MAWNIS": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Offer to help Mawnis", "Neitiznot longhall",
				"Remove the jester outfit and speak to Mawnis about the bridges.", new WorldPoint(2335, 3800, 0));
			case "FI_ROPES": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Show Mawnis eight ropes", "Neitiznot longhall",
				"Show Mawnis the ropes and keep them for the bridge repairs.", new WorldPoint(2335, 3800, 0));
			case "FI_SPLIT": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Prepare split logs", "Neitiznot woodcutting stump",
				"Split arctic pine logs at the stump, or acquire the outstanding split logs.", new WorldPoint(2322, 3798, 0));
			case "FI_LOGS": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Show Mawnis eight split logs", "Neitiznot longhall",
				"Show Mawnis the split logs and keep them for the repairs.", new WorldPoint(2335, 3800, 0));
			case "FI_BRIEF": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Get the bridge repair instructions", "Neitiznot longhall",
				"Finish the briefing with Mawnis and Thakkrad.", new WorldPoint(2335, 3800, 0));
			case "FI_BRIDGE_W": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Repair the western bridge", "Western troll bridge",
				"Repair the bridge with a knife, four ropes and four split logs.", new WorldPoint(2314, 3840, 0));
			case "FI_BRIDGE_E": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Repair the eastern bridge", "Eastern troll bridge",
				"Repair the bridge with a knife, four ropes and four split logs.", new WorldPoint(2355, 3840, 0));
			case "FI_BRIDGE_REPORT": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Report the repairs to Mawnis", "Neitiznot longhall",
				"Return to Mawnis after repairing both bridges.", new WorldPoint(2335, 3800, 0));
			case "FI_TAX_START": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Take the tax collector assignment", "Jatizso longhall",
				"Speak to Gjuki about taxes and take the tax bag.", new WorldPoint(2407, 3804, 0));
			case "FI_TAX_HRING": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect the armourer’s window tax", "Jatizso ore shop",
				"Collect the building’s window tax from Hring or Raum.", new WorldPoint(2397, 3797, 0));
			case "FI_TAX_SKULI": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect Skuli’s window tax", "Jatizso weapons shop",
				"Collect the window tax from Skuli.", new WorldPoint(2395, 3804, 0));
			case "FI_TAX_KEEPA": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect the fish shop window tax", "Jatizso fish shop",
				"Collect the building’s window tax from Keepa or Flosi.", new WorldPoint(2417, 3816, 0));
			case "FI_TAX_VANLIGGA": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Settle Vanligga’s window tax", "Jatizso eating hall",
				"Collect the tax or pay the optional 5,000 coins for her.", new WorldPoint(2405, 3813, 0));
			case "FI_TAX_REPORT": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Report the window tax", "Jatizso longhall",
				"Bring the window tax bag back to Gjuki.", new WorldPoint(2407, 3804, 0));
			case "FI_BEARD_RAUM": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect Raum’s beard tax", "Jatizso armour shop",
				"Collect the beard tax from Raum.", new WorldPoint(2395, 3797, 0));
			case "FI_BEARD_HRING": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect Hring’s beard tax", "Jatizso ore shop",
				"Collect the beard tax from Hring.", new WorldPoint(2397, 3797, 0));
			case "FI_BEARD_SKULI": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect Skuli’s beard tax", "Jatizso weapons shop",
				"Collect the beard tax from Skuli.", new WorldPoint(2395, 3804, 0));
			case "FI_BEARD_KEEPA": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect Keepa’s beard tax", "Jatizso fish shop",
				"Collect the beard tax from Keepa.", new WorldPoint(2417, 3816, 0));
			case "FI_BEARD_FLOSI": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect Flosi’s beard tax", "Jatizso fish shop",
				"Collect the beard tax from Flosi.", new WorldPoint(2418, 3813, 0));
			case "FI_BEARD_REPORT": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Report the beard tax", "Jatizso longhall",
				"Return the tax bag to Gjuki.", new WorldPoint(2407, 3804, 0));
			case "FI_SLUG_TWO": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Brief with Slug again", "Neitiznot",
				"Equip the complete jester outfit and ask Slug about the second performance.", new WorldPoint(2335, 3811, 0));
			case "FI_SPY_TWO": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Perform for Mawnis again", "Neitiznot longhall",
				"Follow the guide through the second performance.", new WorldPoint(2335, 3800, 0));
			case "FI_REPORT_TWO": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Report the second performance", "Neitiznot",
				"Tell Slug what you heard in the second performance.", new WorldPoint(2335, 3811, 0));
			case "FI_DECREE": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Collect Gjuki’s decree", "Jatizso longhall",
				"Report back to Gjuki and leave a free slot for the decree.", new WorldPoint(2407, 3804, 0));
			case "FI_DELIVER_DECREE": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Deliver the royal decree", "Neitiznot longhall",
				"Remove the jester outfit and give the decree to Mawnis.", new WorldPoint(2335, 3800, 0));
			case "FI_RITES": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Speak to Mawnis about the rites", "Neitiznot longhall",
				"Talk to Mawnis about the gear needed to confront the trolls.", new WorldPoint(2335, 3800, 0));
			case "FI_HIDES": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Prepare the missing yak-hide pieces", "Neitiznot",
				"Obtain the missing pieces or cure yak hides and sew them.", new WorldPoint(2335, 3800, 0));
			case "FI_ARMOUR": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Show Mawnis the yak-hide armour", "Neitiznot longhall",
				"Bring the yak-hide top and legs to Mawnis.", new WorldPoint(2335, 3800, 0));
			case "FI_MAKE_SHIELD": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Prepare a Neitiznot shield", "Neitiznot woodcutting stump",
				"Make the shield from two arctic pine logs, a bronze nail and rope, or bring a bought shield.", new WorldPoint(2322, 3798, 0));
			case "FI_SHIELD": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Show Mawnis the shield", "Neitiznot longhall",
				"Show Mawnis the Neitiznot shield before leaving for the cave.", new WorldPoint(2335, 3800, 0));
			case "FI_CAVE": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Enter the Ice Troll Caves", "Northern troll island",
				"Follow the safe approach to the north-eastern cave with combat supplies.", new WorldPoint(2402, 3890, 0));
			case "FI_TROLLS": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Clear the ten ice trolls", "Ice Troll Caves",
				"Defeat the remaining trolls, using the militia’s optional supplies if helpful.", new WorldPoint(2385, 10274, 1));
			case "FI_KING": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Defeat the Ice Troll King", "Ice Troll King’s lair",
				"Cross into the king’s room after the trolls are cleared and defeat the Ice Troll King.", new WorldPoint(2386, 10249, 1));
			case "FI_HEAD": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Recover the Ice Troll King’s head", "Ice Troll King’s lair",
				"Take the head from the defeated king. Return to the lair for a replacement if needed.", new WorldPoint(2386, 10249, 1));
			case "FI_HEAD_REPORT": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Show Mawnis the Ice Troll King’s head", "Neitiznot longhall",
				"Bring the head back to Mawnis and leave space for the helm.", new WorldPoint(2335, 3800, 0));
			case "FI_FINISH": return new Definition(QuestHelperQuest.THE_FREMENNIK_ISLES, "Claim Mawnis’s combat experience rewards", "Neitiznot longhall",
				"Finish the dialogue and choose Attack, Strength, Defence or Hitpoints for each remaining 10,000 XP choice.", new WorldPoint(2335, 3800, 0));
			default: throw unknown(name);
		}
	}

	private static IllegalArgumentException unknown(String name)
	{
		return new IllegalArgumentException("No definition for checkpoint " + name);
	}
}
