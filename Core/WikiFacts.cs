using System.Globalization;
using System.Net;
using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;

namespace QuestWeaver;

public sealed partial class WikiCatalogue
{
    private static readonly TimeSpan MatchLimit = TimeSpan.FromSeconds(1);
    private const RegexOptions IgnoreCase = RegexOptions.IgnoreCase | RegexOptions.CultureInvariant;
    private static readonly Regex IndexRow = new(
        """<tr\b[^>]*\bdata-rowid="[^"]*"[^>]*>\s*<td\b[^>]*>\s*(?:(?<number>[0-9]+(?:\.[0-9]+)?)\s*</td>\s*<td\b[^>]*>\s*)?<a\b[^>]*\btitle="(?<title>[^"]+)"[^>]*>""",
        IgnoreCase, MatchLimit);
    private static readonly Regex IndexRowMarker = new(@"<tr\b[^>]*\bdata-rowid=", IgnoreCase, MatchLimit);
    private static readonly Regex IndexPointCells = new(
        """^[^<]*</a>\s*</td>\s*<td\b[^>]*>[^<]*</td>\s*<td\b[^>]*>[^<]*</td>\s*<td\b[^>]*>\s*(?<points>[0-9]{1,2})\s*</td>""",
        IgnoreCase, MatchLimit);
    private static readonly Regex RequirementsField = new(@"^\|\s*requirements\s*=", IgnoreCase, MatchLimit);
    private static readonly Regex ItemsField = new(@"^\|\s*items\s*=", IgnoreCase, MatchLimit);
    private static readonly Regex PlainItem = new(
        @"^\*\s*(?:(?<quantity>[1-9][0-9,]*)\s+)?\[\[(?<name>[^|\]#]+)(?:\|[^\]]+)?\]\]\s*\.?\s*$",
        IgnoreCase, MatchLimit);
    private static readonly Regex NewField = new(@"^\|\s*[\w ]+\s*=", IgnoreCase, MatchLimit);
    private static readonly Regex SkillGate = new(
        @"\{\{\s*SCP\s*\|\s*([A-Za-z]+)\s*\|\s*([1-9][0-9]{0,2})\s*(?:\|[^{}]*)?\}\}",
        IgnoreCase, MatchLimit);
    private static readonly Regex Boostable = new(
        @"\{\{\s*Boostable\s*\|\s*(yes|no)\s*\}\}", IgnoreCase, MatchLimit);
    private const string QuestLink = @"\[\[([^|\]#]+)(?:\|[^\]]+)?\]\]";
    private const string QuestMarker = @"(?:\{\{\s*SCP\s*\|\s*Quest\s*\}\}\s*)?";
    private static readonly Regex DirectPrerequisite = new(
        @"^(?:completion\s+of|completed|complete)\s+(?:the\s+)?" + QuestMarker + QuestLink +
        @"(?:\s+quest)?(?:(?<list>,\s*which\s+requires\s+the\s+following\s+quests?\s*:)|\.?)$",
        IgnoreCase, MatchLimit);
    private static readonly Regex ListedPrerequisite = new("^" + QuestMarker + QuestLink + "$", IgnoreCase, MatchLimit);
    private static readonly Regex PrerequisiteList = new(
        @"^(?:completions?(?:\s*\(or partial completion where stated\))?\s+of|complete|must have completed)\s+(?:(?:all\s+of\s+)?the\s+)?following\s+quests?\s*:\s*$",
        IgnoreCase, MatchLimit);
    private static readonly Regex FixedReward = new(
        @"^\*\s*\{\{\s*SCP\s*\|\s*([A-Za-z]+)\s*\|\s*([0-9,]+)\s*(?:\|[^{}]*)?\}\}\s+(?:\[\[\1\]\]\s+)?(?:\[\[experience\]\]|experience)\s*\.?\s*$",
        IgnoreCase, MatchLimit);
    private static readonly Regex RewardsField = new(@"\|\s*rewards\s*=\s*", IgnoreCase, MatchLimit);
    private const string AccessTarget =
        @"\[\[(?<target>[\p{L}\p{N}][\p{L}\p{N} '\u2019_/().-]{0,79})(?:\|[^\[\]\r\n]{1,100})?\]\]";
    private static readonly Regex QuestDetails = new(@"^\{\{\s*Quest details\s*$", IgnoreCase, MatchLimit);
    private static readonly Regex StartField = new(@"^\|\s*start\s*=\s*(?<description>.*)$", IgnoreCase, MatchLimit);
    private static readonly Regex StartAreaLink = new(
        @"\b(?:in|inside|at|within|on)\s+(?:the\s+)?" + AccessTarget,
        IgnoreCase, MatchLimit);
    private static readonly Regex AlternativeStart = new(@"\b(?:or|then)\b|<br\s*/?>", IgnoreCase, MatchLimit);
    private static readonly Regex AccessReward = new(
        @"^\*\s*(?:(?:permanent\s+)?access\s+to|(?:the\s+)?ability\s+to\s+(?:enter|access))\s+(?:the\s+)?" +
        AccessTarget + @"s?(?:\s+and\s+(?:the\s+)?" + AccessTarget + @"s?)?\s*\.?$",
        IgnoreCase, MatchLimit);
    private static readonly Regex CharterReward = new(
        @"^\*\s*(?:the\s+)?ability\s+to\s+charter\s+a\s+\[\[Charter ship(?:\|ship)?\]\]\s+to\s+" +
        AccessTarget + @"(?:\s+or\s+dock\s+a\s+boat\s+there\s+with\s+\d{1,2}\s+\[\[Sailing\]\])?\s*\.?$",
        IgnoreCase, MatchLimit);
    private static readonly Regex ChoiceReward = new(
        @"\b(?:lamps?|tomes?|books? of (?:knowledge|experience)|experience books?)\b", IgnoreCase, MatchLimit);
    private static readonly Regex PipedRewardLink = new(
        @"\[\[[^|\]\r\n]+\|([^\]\r\n]+)\]\]", IgnoreCase, MatchLimit);
    private static readonly Regex RewardFormatting = new(
        @"[^\p{L}\p{N}+<>=≤≥.]|(?<!\d)\.|\.(?!\d)", RegexOptions.CultureInvariant, MatchLimit);
    private static readonly Regex QuestPoints = new(@"\|\s*qp\s*=\s*(\d+)\s*(?:$|\|)", IgnoreCase, MatchLimit);
    private static readonly Regex GuideHeading = new(
        @"^(?<level>={2,6})\s*(?<heading>[\p{L}\p{N}][\p{L}\p{N} \-–'’!,?:.()/]{0,79}?)\s*\k<level>$",
        IgnoreCase, MatchLimit);

    private static (string Name, bool Chapter, int? Points)[] ReadIndex(string html)
    {
        var rows = IndexRow.Matches(html);
        if (rows.Count != IndexRowMarker.Matches(html).Count)
            throw new InvalidDataException("Some Wiki quest index rows could not be read.");
        return rows.Select(match =>
        {
            var number = match.Groups["number"];
            int? points = null;
            if (number.Success)
            {
                int start = match.Index + match.Length;
                int end = html.IndexOf("</tr>", start, StringComparison.OrdinalIgnoreCase);
                if (end > start && end - start <= 4096 &&
                    int.TryParse(IndexPointCells.Match(html[start..end]).Groups["points"].Value, out int value))
                    points = value;
            }
            return (WebUtility.HtmlDecode(match.Groups["title"].Value), number.Value.Contains('.'), points);
        }).ToArray();
    }

    public static string[] ExtractKnownSkillGates(string wikitext) =>
        ReadFacts(wikitext, new Dictionary<string, string>()).SkillGates;

    public static WikiFacts ReadFacts(string source, IReadOnlyDictionary<string, string> questNames)
    {
        var gates = new SortedSet<string>(StringComparer.OrdinalIgnoreCase);
        var prerequisites = new HashSet<string>(StringComparer.Ordinal);
        var rewards = new List<Award>();
        var access = new List<WikiUnlock>();
        var choices = new List<string>();
        var choiceText = new StringBuilder();
        var items = new List<WikiItem>();
        var structured = new HashSet<WikiSkillGate>();
        var inRequirements = false;
        var inItems = false;
        var foundRequirements = false;
        var inRewardSection = false;
        bool inQuestDetails = false, foundStart = false;
        string? startRegion = null;
        int? points = null;
        int? minimumPoints = null;
        int? questListDepth = null;
        int choiceDepth = 0;

        foreach (var line in source.Split('\n'))
        {
            var value = line.Trim();
            if (QuestDetails.IsMatch(value)) inQuestDetails = true;
            else if (value.StartsWith("}}", StringComparison.Ordinal)) inQuestDetails = false;
            if (inQuestDetails && !foundStart && StartField.Match(value) is { Success: true } start)
            {
                foundStart = true;
                string description = start.Groups["description"].Value;
                // Use only an unambiguous mapped area in the quest's start field.
                // NPC links, alternate starts and walkthrough prose are not locations.
                if (!AlternativeStart.IsMatch(description))
                {
                    var regions = StartAreaLink.Matches(description)
                        .Select(link => Travel.ResolveGuideRegion(WebUtility.HtmlDecode(link.Groups["target"].Value)))
                        .OfType<string>().Distinct(StringComparer.Ordinal).Take(2).ToArray();
                    if (regions is [var region]) startRegion = region;
                }
            }
            if (value.StartsWith("==", StringComparison.Ordinal))
            {
                FinishChoice();
                var heading = value.Trim('=', ' ');
                inRequirements = heading.Equals("Requirements", StringComparison.OrdinalIgnoreCase);
                questListDepth = null;
                inRewardSection = heading.Equals("Rewards", StringComparison.OrdinalIgnoreCase) ||
                    heading.Equals("Reward", StringComparison.OrdinalIgnoreCase);
                inItems = heading.Equals("Items required", StringComparison.OrdinalIgnoreCase);
            }
            else if (NewField.IsMatch(value) || value.StartsWith("}}", StringComparison.Ordinal))
            {
                inRequirements = RequirementsField.IsMatch(value);
                questListDepth = null;
                inItems = ItemsField.IsMatch(value);
            }

            if (inRequirements)
            {
                foundRequirements = true;
                // A single leading SCP is an explicit listed gate. Skip prose with several
                // alternatives, such as the different ways to enter the Warriors' Guild.
                var requirementLine = RequirementsField.Replace(value, "").TrimStart();
                var requirement = requirementLine.TrimStart('*').TrimStart();
                int depth = requirementLine.Length - requirementLine.TrimStart('*').Length;
                var skill = SkillGate.Match(requirement);
                if (skill.Success && skill.Index == 0 && SkillGate.Matches(requirement).Count == 1)
                {
                    var boost = Boostable.Match(requirement);
                    var questPointGate = skill.Groups[1].Value.Equals("Quest", StringComparison.OrdinalIgnoreCase);
                    int level = int.Parse(skill.Groups[2].Value, CultureInfo.InvariantCulture);
                    bool? permitsBoost = boost.Success
                        ? boost.Groups[1].Value.Equals("yes", StringComparison.OrdinalIgnoreCase) : null;
                    if (questPointGate) minimumPoints = Math.Max(minimumPoints ?? 0, level);
                    else if (level <= 99) structured.Add(new(skill.Groups[1].Value, level, permitsBoost));
                    var label = questPointGate
                        ? skill.Groups[2].Value + " quest points"
                        : skill.Groups[1].Value + " " + skill.Groups[2].Value;
                    if (permitsBoost is bool allowed) label += allowed
                        ? " (boostable)" : " (base level)";
                    gates.Add(label);
                }
                if (PrerequisiteList.IsMatch(requirement))
                {
                    questListDepth = depth;
                    continue;
                }
                if (requirement.Length == 0) continue;
                if (questListDepth >= depth) questListDepth = null;
                var quest = DirectPrerequisite.Match(requirement);
                if (!quest.Success && questListDepth != null)
                    quest = ListedPrerequisite.Match(requirement);
                if (quest.Success && questNames.TryGetValue(Catalogue.Normalize(quest.Groups[1].Value), out var name))
                    prerequisites.Add(name);
                if (quest.Groups["list"].Success) questListDepth = depth;
            }

            // Keep standalone item bullets with a definite quantity. Conditional, local
            // pickup and alternative supplies stay in the guide until modelled by hand.
            if (inItems)
            {
                var item = PlainItem.Match(ItemsField.Replace(value, "").TrimStart());
                if (item.Success)
                {
                    var quantity = item.Groups["quantity"];
                    if (!quantity.Success) items.Add(new(item.Groups["name"].Value, 1));
                    else if (int.TryParse(quantity.Value, NumberStyles.AllowThousands,
                        CultureInfo.InvariantCulture, out var number))
                        items.Add(new(item.Groups["name"].Value, number));
                }
            }

            if (!inRewardSection) continue;
            var qp = QuestPoints.Match(value);
            if (qp.Success && int.TryParse(qp.Groups[1].Value, out var count)) points = count;
            var inlineRewards = RewardsField.Match(value);
            var reward = inlineRewards.Success ? value[(inlineRewards.Index + inlineRewards.Length)..] : value;
            var xp = FixedReward.Match(reward);
            if (xp.Success && int.TryParse(xp.Groups[2].Value, NumberStyles.AllowThousands,
                CultureInfo.InvariantCulture, out var amount))
                rewards.Add(new(xp.Groups[1].Value, amount));
            // Extract only explicit completion rewards. In particular, a
            // conditional sailing unlock must not become unconditional access.
            var accessReward = AccessReward.Match(reward);
            if (accessReward.Success)
                foreach (Capture target in accessReward.Groups["target"].Captures)
                    access.Add(new(WikiUnlockKind.Access, target.Value.Replace('_', ' ').Trim()));
            else if (CharterReward.Match(reward) is { Success: true } charter)
                access.Add(new(WikiUnlockKind.Charter, charter.Groups["target"].Value.Replace('_', ' ').Trim()));
            // Keep a signature of the published choice and its nested restrictions.
            // Only curated route data can turn a choice into an XP allocation.
            var bullet = reward.TrimStart('*');
            int bulletDepth = reward.Length - bullet.Length;
            if (bulletDepth == 0)
            {
                if (value.StartsWith('|') || value.StartsWith("}}", StringComparison.Ordinal)) FinishChoice();
                continue;
            }
            if (bulletDepth <= choiceDepth) FinishChoice();
            if (choiceDepth == 0 && ChoiceReward.IsMatch(bullet)) choiceDepth = bulletDepth;
            if (choiceDepth > 0)
            {
                var label = PipedRewardLink.Replace(WebUtility.HtmlDecode(bullet), "$1");
                choiceText.Append(RewardFormatting.Replace(label.ToLowerInvariant(), "")).Append('\n');
            }
        }
        FinishChoice();
        return new([.. gates], prerequisites.Order(StringComparer.Ordinal).ToArray(), [.. rewards], points,
            foundRequirements, [.. items.Distinct()], ReadGuideSections(source, quick: false),
            structured.OrderBy(g => g.Skill, StringComparer.OrdinalIgnoreCase).ThenBy(g => g.Level).ToArray(),
            minimumPoints, choices.Order(StringComparer.Ordinal).ToArray(),
            [.. access.DistinctBy(reward => (reward.Kind, Catalogue.Normalize(reward.Target)))
                .OrderBy(reward => reward.Kind).ThenBy(reward => reward.Target, StringComparer.Ordinal)], startRegion);

        void FinishChoice()
        {
            if (choiceDepth == 0) return;
            choices.Add(Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(choiceText.ToString()))));
            choiceText.Clear();
            choiceDepth = 0;
        }
    }

    private static string[] ReadGuideSections(string source, bool quick)
    {
        var headings = new List<string>();
        var inWalkthrough = quick;
        foreach (var line in source.Split('\n'))
        {
            var match = GuideHeading.Match(line.Trim());
            if (!match.Success) continue;
            var title = match.Groups["heading"].Value.Trim();
            var normalized = Catalogue.Normalize(title);
            if (normalized is "walkthrough" or "guide" or "quickguide")
            {
                inWalkthrough = true;
                continue;
            }
            if (normalized is "rewards" or "requiredforcompleting" or "changes" or "trivia") break;
            if (normalized is "details" or "requirements" or "itemsrequired" or "recommended" or "enemies")
                continue;
            if (inWalkthrough && !headings.Contains(title, StringComparer.OrdinalIgnoreCase))
                headings.Add(title);
            if (headings.Count == 8) break;
        }
        // Titles are display-only navigation context. Only versioned local models supply
        // checkpoint transitions, inventory effects and completion XP.
        return [.. headings];
    }

    internal static string DescribeRequirements(WikiFacts facts)
    {
        var summary = new List<string>();
        if (facts.SkillGates.Length > 0) summary.Add("Known gates: " + string.Join(", ", facts.SkillGates) + ".");
        if (facts.Prerequisites.Length > 0) summary.Add("Listed prerequisites: " + string.Join(", ", facts.Prerequisites) + ".");
        summary.Add(summary.Count == 0 ? "Requirements need manual verification in the guide."
            : "Check the guide for remaining requirements.");
        return string.Join(' ', summary);
    }
}
