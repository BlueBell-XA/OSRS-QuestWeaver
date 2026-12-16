namespace QuestWeaver;

internal sealed class Supplies
{
    public static readonly TimeSpan BankAge = TimeSpan.FromHours(12);
    private record Carry(string Name, int Count, int Slots, bool Ambiguous);
    private readonly Preferences prefs;
    private readonly bool freshBank;
    private readonly bool knownInventory;
    private readonly Dictionary<string, Carry> inventory;
    private readonly Dictionary<string, long> bank;
    private readonly Dictionary<string, long> equipped;
    private static string Key(string name) => Catalogue.Normalize(name);
    private static Dictionary<string, long> Totals(Item[]? items) => (items ?? [])
        .GroupBy(i => Key(i.Name)).ToDictionary(g => g.Key, g => g.Sum(i => (long)i.Quantity));

    public Supplies(Snapshot snapshot, Preferences preferences, DateTimeOffset now)
    {
        prefs = preferences;
        freshBank = snapshot.Bank.Fresh(now, BankAge);
        knownInventory = snapshot.Inventory.Fresh(now, TimeSpan.FromHours(12));
        inventory = (snapshot.Inventory.Data ?? []).GroupBy(i => Key(i.Name)).ToDictionary(g => g.Key,
            g => new Carry(g.First().Name, (int)Math.Min(int.MaxValue, g.Sum(x => (long)x.Quantity)),
                g.Count(), g.Any(i => i.Quantity > 1)));
        bank = Totals(snapshot.Bank.Data);
        equipped = Totals(snapshot.Equipment.Data);
    }

    private Supplies(Supplies other)
    {
        prefs = other.prefs;
        freshBank = other.freshBank;
        knownInventory = other.knownInventory;
        inventory = new(other.inventory);
        bank = new(other.bank);
        equipped = new(other.equipped);
    }

    internal record Result(Supplies Ledger, Line[] Lines, bool Bank, int FreeSlots);

    public Result? Prepare(Objective[] objectives) =>
        Simulate(objectives, false) ?? Simulate(objectives, true);

    private Result? Simulate(Objective[] objectives, bool deposit)
    {
        var copy = new Supplies(this);
        var lines = new List<Line>();
        var staged = new Dictionary<string, Supply>();
        var available = new Dictionary<string, int>();
        bool bankVisit = objectives.Any(o => o.Stop.Bank);
        int peak = 0;
        if (!knownInventory) lines.Add(new("Unknown / verify", "Current inventory and free slots", 0));
        foreach (var objective in objectives)
        {
            foreach (var need in objective.Stop.Needs ?? [])
            {
                var names = new[] { need.Name }.Concat(need.Alternatives ?? []);
                var choice = names.OrderByDescending(n => copy.inventory.GetValueOrDefault(Key(n))?.Count ?? 0)
                    .ThenByDescending(n => freshBank ? copy.bank.GetValueOrDefault(Key(n)) : 0).First();
                var key = Key(choice);
                if (need.Worn && copy.equipped.GetValueOrDefault(key) >= need.Quantity)
                {
                    lines.Add(new("Keep equipped", choice, need.Quantity));
                    continue;
                }
                var count = Math.Max(0, need.Quantity - available.GetValueOrDefault(key));
                if (count > 0)
                {
                    var prior = staged.GetValueOrDefault(key)?.Quantity ?? 0;
                    staged[key] = need with { Name = choice, Quantity = prior + count };
                    available[key] = available.GetValueOrDefault(key) + count;
                }
                if (need.Consume)
                {
                    available[key] -= need.Quantity;
                }
            }
            foreach (var drop in objective.Stop.Produces ?? [])
                available[Key(drop.Name)] = available.GetValueOrDefault(Key(drop.Name)) + drop.Quantity;
        }
        if (deposit)
        {
            foreach (var pair in copy.inventory.ToArray())
            {
                var item = pair.Value;
                int keep = Math.Min(item.Count, staged.GetValueOrDefault(pair.Key)?.Quantity ?? 0);
                int surplus = item.Count - keep;
                if (surplus == 0) continue;
                lines.Add(new("Deposit", item.Name, surplus));
                copy.bank[pair.Key] = copy.bank.GetValueOrDefault(pair.Key) + surplus;
                if (keep == 0) copy.inventory.Remove(pair.Key);
                else copy.inventory[pair.Key] = item with { Count = keep, Slots = Math.Min(keep, item.Slots) };
                bankVisit = true;
            }
        }
        foreach (var (key, need) in staged)
        {
            var existing = copy.inventory.GetValueOrDefault(key);
            int held = existing?.Count ?? 0;
            if (existing is { Ambiguous: true } && !need.Stack)
            {
                lines.Add(new("Unknown / verify", $"Unnote {need.Name} before leaving", Math.Min(held, need.Quantity)));
                copy.inventory[key] = existing with { Slots = held, Ambiguous = false };
                bankVisit = true;
            }
            if (held > 0) lines.Add(new("Keep", need.Name, Math.Min(held, need.Quantity)));
            int missing = Math.Max(0, need.Quantity - held);
            if (missing == 0) continue;
            int withdraw = freshBank ? (int)Math.Min(copy.bank.GetValueOrDefault(key), missing) : 0;
            if (withdraw > 0)
            {
                copy.bank[key] -= withdraw;
                lines.Add(new("Withdraw", need.Name, withdraw));
                bankVisit = true;
            }
            if (missing > withdraw)
                lines.Add(new(!freshBank ? "Unknown / verify" :
                    prefs.Ironman || !need.Ge ? "Obtain elsewhere" : "Buy on GE", need.Name, missing - withdraw));
            copy.Add(need with { Quantity = missing });
        }
        bool Fits()
        {
            long used = copy.inventory.Values.Sum(i => (long)i.Slots);
            if (used + Math.Clamp(prefs.ReserveSlots, 0, 27) > 28) return false;
            peak = Math.Max(peak, (int)used);
            return true;
        }
        if (!Fits()) return null;
        foreach (var objective in objectives)
        {
            foreach (var need in (objective.Stop.Needs ?? []).Where(n => n.Consume))
            {
                var match = new[] { need.Name }.Concat(need.Alternatives ?? [])
                    .Select(Key).Where(k => copy.inventory.GetValueOrDefault(k)?.Count >= need.Quantity)
                    .OrderByDescending(k => copy.inventory[k].Count).FirstOrDefault();
                if (match == null) return null;
                var item = copy.inventory[match];
                if (item.Count == need.Quantity) copy.inventory.Remove(match);
                else copy.inventory[match] = item with { Count = item.Count - need.Quantity,
                    Slots = need.Stack ? 1 : Math.Max(1, item.Slots - need.Quantity) };
            }
            foreach (var item in objective.Stop.Produces ?? []) copy.Add(item);
            if (!Fits()) return null;
        }
        return new(copy, [.. lines], bankVisit, 28 - peak);
    }

    private void Add(Supply item)
    {
        var key = Key(item.Name);
        var current = inventory.GetValueOrDefault(key);
        int count = checked((current?.Count ?? 0) + item.Quantity);
        inventory[key] = new(item.Name, count, item.Stack ? 1 : checked((current?.Slots ?? 0) + item.Quantity), false);
    }
}
