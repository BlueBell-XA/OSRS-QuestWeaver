namespace QuestWeaver;

internal sealed class Supplies
{
    private record Carry(string Name, int Count, int Slots, int Loose, bool Bankable = true);
    private record Stock(string Name, long Carried, long ReadyCarried, long Bank, long Equipped);
    private readonly Preferences prefs;
    private readonly bool freshBank;
    private readonly bool knownInventory;
    private readonly bool knownEquipment;
    private readonly Dictionary<string, Carry> inventory;
    private readonly Dictionary<string, long> bank;
    private readonly Dictionary<string, long> deposits;
    private readonly Dictionary<string, long> equipped;
    private static readonly Dictionary<int, string> NonBankableLamps = Catalogue.Models.Values
        .Where(model => model.Lamp is { Bankable: false, ItemIds: not null })
        .SelectMany(model => model.Lamp!.ItemIds!.Select(id => (Id: id, Name: $"Antique lamp ({model.Name})")))
        .Append((Id: 2528, Name: "Lamp"))
        .ToDictionary(item => item.Id, item => item.Name);
    private static string Key(string name) => Catalogue.Normalize(name);
    // Distinguish quest items which have the same name in RuneLite exports.
    private static string StockName(Item item) => item.Id switch
    {
        21261 => "Mysterious orb (Client of Kourend)",
        21758 => "Royal Accord of Twill (The Depths of Despair)",
        21774 => "Letter (The Queen of Thieves)",
        _ => item.Name
    };
    private static Dictionary<string, long> Totals(Item[]? items) => (items ?? [])
        .Where(i => !NonBankableLamps.ContainsKey(i.Id))
        .GroupBy(i => Key(StockName(i))).ToDictionary(g => g.Key, g => g.Sum(i => (long)i.Quantity));

    public Supplies(Snapshot snapshot, Preferences preferences, DateTimeOffset now)
    {
        prefs = preferences;
        (freshBank, knownInventory, knownEquipment) = snapshot.ContainerFreshness(now);
        // A previous inventory remains visible in Setup for its timestamp. Only a
        // current export can justify telling the player to keep or deposit an item.
        var carried = knownInventory ? snapshot.Inventory.Data ?? [] : [];
        inventory = carried
            .Select(i => (Item: i, Protected: NonBankableLamps.GetValueOrDefault(i.Id)))
            .GroupBy(row => row.Protected == null ? Key(StockName(row.Item)) : "held-lamp:" + row.Protected)
            .ToDictionary(g => g.Key, g =>
            {
                var (first, protectedName) = g.First();
                return new Carry(protectedName ?? StockName(first), (int)Math.Min(int.MaxValue, g.Sum(row => (long)row.Item.Quantity)),
                    g.Count(), g.Count(row => row.Item.Quantity == 1), Bankable: protectedName == null);
            });
        bank = Totals(snapshot.Bank.Data);
        deposits = new();
        equipped = Totals(snapshot.Equipment.Data);
    }

    private Supplies(Supplies other)
    {
        prefs = other.prefs;
        freshBank = other.freshBank;
        knownInventory = other.knownInventory;
        knownEquipment = other.knownEquipment;
        inventory = new(other.inventory);
        bank = new(other.bank);
        deposits = new(other.deposits);
        equipped = new(other.equipped);
    }

    internal record Result(Supplies Ledger, Line[] Lines, bool Bank, int FreeSlots);

    internal int NonBankableSlots => inventory.Values.Where(item => !item.Bankable).Sum(item => item.Slots);

    public Result? Prepare(Objective[] objectives, Journey? journey = null) =>
        Simulate(objectives, journey, false) ?? Simulate(objectives, journey, true);

    public bool Has(string name, int quantity, bool includeBank)
    {
        var key = Key(name);
        long carried = inventory.GetValueOrDefault(key)?.Count ?? 0;
        return carried + (includeBank ? AvailableInBank(key) : 0) >= quantity;
    }

    private Result? Simulate(Objective[] objectives, Journey? journey, bool deposit)
    {
        var copy = new Supplies(this);
        var lines = new List<Line>();
        var equippedLines = new Dictionary<string, Line>();
        var staged = new Dictionary<string, Supply>();
        var available = new Dictionary<string, int>();
        var resolved = new List<Supply[]>(objectives.Length);
        bool bankVisit = objectives.Any(o => o.Stop.Bank);
        if (objectives.Length > 1 && objectives.Any(o => o.Stop.DepositItems is { Length: > 0 }))
            return null;
        int peak = 0;
        if (!knownInventory) lines.Add(new("Unknown / verify", "Current inventory and free slots", 0));
        foreach (var item in inventory.Values.Where(item => !item.Bankable))
            lines.Add(new("Keep", item.Name + " · cannot bank", item.Count));
        // A named deposit belongs to the bank stop before departure. Record
        // known equipment separately so banking it cannot free an inventory slot.
        foreach (var name in objectives.SelectMany(o => o.Stop.DepositItems ?? []).DistinctBy(Key))
        {
            var key = Key(name);
            if (copy.inventory.TryGetValue(key, out var item)) DepositSurplus(key, item, 0);
            if (knownEquipment && copy.equipped.TryGetValue(key, out long worn))
            {
                copy.equipped.Remove(key);
                if (worn > 0)
                {
                    copy.deposits[key] = copy.deposits.GetValueOrDefault(key) + worn;
                    lines.Add(new("Deposit equipped", name, (int)Math.Min(int.MaxValue, worn)));
                    bankVisit = true;
                }
            }
        }
        // Spend transport supplies before staging the first quest objective.
        var travelNeeds = new List<Supply>();
        if (journey is { FareCoins: > 0, PrepareAfterArrival: true })
        {
            // Port Tyras has no bank. Pay with carried cash and then pack at
            // the destination, where an empty coin slot is available again.
            if (!copy.inventory.TryGetValue("coins", out var cash) || cash.Count < journey.FareCoins) return null;
            lines.Add(new("Keep for fare", "Coins", journey.FareCoins));
            int balance = cash.Count - journey.FareCoins;
            if (balance == 0) copy.inventory.Remove("coins");
            else copy.inventory["coins"] = cash with { Count = balance, Slots = 1, Loose = balance == 1 ? 1 : 0 };
        }
        else if (journey is { FareCoins: > 0 })
            Stage(new("Coins", journey.FareCoins, Ge: false, Stack: true), travelNeeds);
        if (journey is { Spell: not TravelSpell.None })
            foreach (var rune in Travel.SpellRunes(journey.Spell)) Stage(rune, travelNeeds);
        foreach (var objective in objectives)
        {
            var stopNeeds = new List<Supply>();
            foreach (var need in objective.Stop.Needs ?? [])
            {
                var stocks = new[] { need.Name }.Concat(need.Alternatives ?? []).Select(name =>
                {
                    var key = Key(name);
                    long equippedCount = need.Worn && knownEquipment ? copy.equipped.GetValueOrDefault(key) : 0L;
                    var item = copy.inventory.GetValueOrDefault(key);
                    long inventoryCount = item?.Count ?? 0;
                    long stagedCount = staged.GetValueOrDefault(key)?.Quantity ?? 0;
                    long carried = equippedCount + available.GetValueOrDefault(key) + Math.Max(0L, inventoryCount - stagedCount);
                    long reservedBank = Math.Max(0L, stagedCount - inventoryCount);
                    // The export gives notes and loose items the same ID. Count only
                    // single-unit rows as loose until a staged withdrawal or unnote.
                    long ready = need.Stack ? carried : equippedCount + available.GetValueOrDefault(key) +
                        Math.Max(0L, (item?.Loose ?? 0) - stagedCount);
                    return new Stock(name, carried, ready,
                        Math.Max(0L, copy.AvailableInBank(key) - reservedBank), equippedCount);
                }).ToArray();
                if (need.MixAlternatives)
                {
                    foreach (var portion in Mix(need, stocks)) Stage(portion, stopNeeds);
                    continue;
                }

                var choice = stocks.MaxBy(stock => (Math.Min(need.Quantity, stock.Carried + stock.Bank),
                    Math.Min(need.Quantity, stock.ReadyCarried),
                    Math.Min(need.Quantity, stock.Carried), Math.Min(need.Quantity, stock.Equipped),
                    stock.Carried + stock.Bank > 0 && need.Remainders?.Any(r => Key(r.Output) == Key(stock.Name)) == true))!;
                Stage(need with { Name = choice.Name }, stopNeeds);
            }
            resolved.Add([.. stopNeeds]);
            foreach (var drop in (objective.Stop.Produces ?? []).Concat(RemaindersAfterUse(stopNeeds)))
                available[Key(drop.Name)] = available.GetValueOrDefault(Key(drop.Name)) + drop.Quantity;
        }
        lines.AddRange(equippedLines.Values);

        void Stage(Supply need, List<Supply> stopNeeds)
        {
            var key = Key(need.Name);
            int fromEquipment = need.Worn && knownEquipment
                ? (int)Math.Min(need.Quantity, copy.equipped.GetValueOrDefault(key)) : 0;
            if (fromEquipment > 0)
            {
                // Retained gear can cover several stops. Ammo already fired
                // must be counted in addition to what the later stop still needs.
                long spent = equipped[key] - copy.equipped[key];
                int departureQuantity = (int)Math.Min(int.MaxValue, spent + fromEquipment);
                if (departureQuantity > (equippedLines.GetValueOrDefault(key)?.Quantity ?? 0))
                    equippedLines[key] = new("Keep equipped", need.Name, departureQuantity);
                if (need.Consume) copy.equipped[key] -= fromEquipment;
            }
            var packNeed = need with { Quantity = need.Quantity - fromEquipment };
            if (packNeed.Quantity == 0) return;
            stopNeeds.Add(packNeed);
            var count = Math.Max(0, packNeed.Quantity - available.GetValueOrDefault(key));
            if (count > 0)
            {
                var prior = staged.GetValueOrDefault(key)?.Quantity ?? 0;
                staged[key] = packNeed with { Quantity = prior + count };
                available[key] = available.GetValueOrDefault(key) + count;
            }
            if (packNeed.Consume) available[key] -= packNeed.Quantity;
        }
        if (deposit)
        {
            foreach (var pair in copy.inventory.ToArray())
                DepositSurplus(pair.Key, pair.Value, Math.Min(pair.Value.Count, staged.GetValueOrDefault(pair.Key)?.Quantity ?? 0));
        }
        foreach (var (key, need) in staged)
        {
            var existing = copy.inventory.GetValueOrDefault(key);
            int held = Math.Min(existing?.Count ?? 0, need.Quantity);
            int ready = need.Stack ? held : Math.Min(held, existing?.Loose ?? 0);
            if (ready > 0) lines.Add(new("Keep", need.Name, ready));
            if (existing != null && held > ready)
            {
                DepositSurplus(key, existing, held);
                lines.Add(new("Unknown / verify", $"Unnote {need.Name} before leaving", held - ready));
                copy.inventory[key] = existing with { Count = held, Slots = held, Loose = held };
                bankVisit = true;
            }
            int missing = need.Quantity - held;
            if (missing == 0) continue;
            int withdraw = (int)Math.Min(copy.AvailableInBank(key), missing);
            if (withdraw > 0)
            {
                var previouslyDeposited = Math.Min(copy.deposits.GetValueOrDefault(key), withdraw);
                copy.deposits[key] = copy.deposits.GetValueOrDefault(key) - previouslyDeposited;
                if (previouslyDeposited < withdraw) copy.bank[key] -= withdraw - previouslyDeposited;
                lines.Add(new("Withdraw", need.Name, withdraw));
                bankVisit = true;
            }
            if (missing > withdraw)
                lines.Add(new(!freshBank || !knownInventory || (need.Worn && !knownEquipment) ? "Unknown / verify" :
                    prefs.Ironman || !need.Ge ? "Obtain elsewhere" : "Buy on GE", need.Name, missing - withdraw));
            if (!copy.TryAdd(need with { Quantity = missing })) return null;
        }

        void DepositSurplus(string key, Carry item, int keep)
        {
            int surplus = item.Count - keep;
            if (surplus == 0 || !item.Bankable) return;
            lines.Add(new("Deposit", item.Name, surplus));
            copy.deposits[key] = copy.deposits.GetValueOrDefault(key) + surplus;
            if (keep == 0) copy.inventory.Remove(key);
            else
            {
                int loose = Math.Min(keep, item.Loose);
                int stackedSlots = Math.Min(keep - loose, item.Slots - item.Loose);
                copy.inventory[key] = item with { Count = keep, Slots = loose + stackedSlots, Loose = loose };
            }
            bankVisit = true;
        }

        bool Fits(int extra = 0)
        {
            long used = copy.inventory.Values.Sum(i => (long)i.Slots) + extra;
            if (used + Math.Clamp(prefs.ReserveSlots, 0, 27) > 28) return false;
            peak = Math.Max(peak, (int)used);
            return true;
        }
        if (!Fits() || !ApplyNeeds(travelNeeds)) return null;
        for (int i = 0; i < objectives.Length; i++)
        {
            var objective = objectives[i];
            if (!Fits(objective.Stop.TemporarySlots)) return null;
            if (!ApplyNeeds(resolved[i])) return null;
            foreach (var item in (objective.Stop.Produces ?? []).Concat(RemaindersAfterUse(resolved[i])))
                if (!copy.TryAdd(item)) return null;
            if (!Fits()) return null;
        }
        return new(copy, [.. lines], bankVisit, 28 - peak);

        bool ApplyNeeds(IEnumerable<Supply> needs)
        {
            foreach (var need in needs)
            {
                var match = Key(need.Name);
                if (!copy.inventory.TryGetValue(match, out var item) ||
                    (need.Stack ? item.Count : item.Loose) < need.Quantity) return false;
                if (!need.Consume) continue;
                int remaining = item.Count - need.Quantity;
                if (remaining == 0) copy.inventory.Remove(match);
                else copy.inventory[match] = item with { Count = remaining,
                    Slots = need.Stack ? 1 : item.Slots - need.Quantity,
                    Loose = need.Stack ? (remaining == 1 ? 1 : 0) : item.Loose - need.Quantity };
            }
            return true;
        }
    }

    private static IEnumerable<Supply> RemaindersAfterUse(IEnumerable<Supply> needs)
    {
        // Use the item actually chosen from the alternatives. The remainder
        // becomes available after the checkpoint has consumed its supplies.
        foreach (var need in needs)
            if (need.Consume && need.Remainders?.FirstOrDefault(r => Key(r.Input) == Key(need.Name)) is { } remainder)
                yield return new(remainder.Output, need.Quantity);
    }

    private static IEnumerable<Supply> Mix(Supply need, Stock[] stocks)
    {
        int remaining = need.Quantity;
        var quantities = new int[stocks.Length];
        // Use loose or equipped stock first. Using the noted balance requires
        // a bank stop, just as withdrawing the same item would.
        for (int i = 0; i < stocks.Length && remaining > 0; i++)
        {
            quantities[i] = (int)Math.Min(remaining, stocks[i].ReadyCarried);
            remaining -= quantities[i];
        }
        for (int i = 0; i < stocks.Length && remaining > 0; i++)
        {
            int unnote = (int)Math.Min(remaining, stocks[i].Carried - stocks[i].ReadyCarried);
            quantities[i] += unnote;
            remaining -= unnote;
        }
        for (int i = 0; i < stocks.Length && remaining > 0; i++)
        {
            int withdraw = (int)Math.Min(remaining, stocks[i].Bank);
            quantities[i] += withdraw;
            remaining -= withdraw;
        }
        quantities[0] += remaining;
        for (int i = 0; i < stocks.Length; i++)
        {
            if (quantities[i] > 0)
                yield return need with { Name = stocks[i].Name, Quantity = quantities[i] };
        }
    }

    // Deposits simulated in this itinerary are known stock. A stale original export
    // cannot make those items vanish or turn them into a purchase later in the route.
    private long AvailableInBank(string key) =>
        deposits.GetValueOrDefault(key) + (freshBank ? bank.GetValueOrDefault(key) : 0);

    private bool TryAdd(Supply item)
    {
        var key = Key(item.Name);
        var current = inventory.GetValueOrDefault(key);
        long count = (long)(current?.Count ?? 0) + item.Quantity;
        long slots = item.Stack ? 1 : (long)(current?.Slots ?? 0) + item.Quantity;
        if (count > int.MaxValue || slots > 28) return false;
        int loose = item.Stack ? (count == 1 ? 1 : 0) : (current?.Loose ?? 0) + item.Quantity;
        inventory[key] = new(item.Name, (int)count, (int)slots, loose);
        return true;
    }
}
