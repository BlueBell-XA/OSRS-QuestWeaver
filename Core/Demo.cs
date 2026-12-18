namespace QuestWeaver;

public static class Demo
{
    public static Snapshot Create(bool advanced = false)
    {
        var now = DateTimeOffset.UtcNow;
        var finished = new HashSet<string>(StringComparer.Ordinal) { "Plague City", "Biohazard", "Underground Pass",
            "Sheep Herder", "Big Chompy Bird Hunting" };
        var quests = Catalogue.RuneLite.Select(q => new Progress(q.Id, q.Name,
            advanced && finished.Contains(q.Name) ? QuestState.FINISHED : QuestState.NOT_STARTED)).ToArray();
        var levels = new[] { "Agility", "Crafting", "Cooking", "Herblore", "Farming", "Hunter",
            "Hitpoints", "Magic", "Mining", "Ranged", "Thieving", "Prayer", "Attack", "Strength", "Smithing", "Firemaking" };
        var stats = levels.ToDictionary(s => s, s => new Stat(advanced ? 70 : 12, advanced ? 70 : 12,
            Experience.At(advanced ? 70 : 12)));
        Item[] bank = advanced
            ? [new(0, 453, 40, "Coal"), new(1, 954, 5, "Rope"), new(2, 952, 1, "Spade")]
            : [new(0, 1944, 1, "Egg"), new(1, 1927, 1, "Bucket of milk"), new(2, 1933, 1, "Pot of flour")];
        return new(new(stats, now, "Ready"), new(quests, now, "Ready"),
            new(bank, now, "Ready"), new([], now, "Ready"), new([], now, "Ready"));
    }
}
