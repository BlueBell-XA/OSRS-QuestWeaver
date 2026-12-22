/*
 * Copyright (c) 2026, pajlada <https://github.com/pajlada>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package com.questhelper.helpers.quests.fairytalei;

import com.questhelper.requirements.item.ItemRequirement;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.Value;
import net.runelite.api.Client;
import net.runelite.api.annotations.Varbit;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

public class MaligniusItem extends ItemRequirement
{
	@Varbit
	private final int varbitID;
	private final String fallbackName;

	/// The value as received by the given varbit ID
	private int itemIndex = -1;

	/// The value from the FAIRY_NATURE_ALLITEMS varbit, used as an anchor to know whether we can trust itemIndex
	private int allItemsValue = 0;

	public MaligniusItem(@Varbit int varbitID, String name)
	{
		super(name, -1);

		this.varbitID = varbitID;
		this.fallbackName = name;
	}

	@Override
	public boolean check(Client client)
	{
		int assigned = client.getVarbitValue(VarbitID.FAIRY_NATURE_ALLITEMS);
		int index = client.getVarbitValue(varbitID);
		if (itemIndex != index || allItemsValue != assigned)
		{
			itemIndex = index;
			allItemsValue = assigned;
			rebuild();
		}

		return super.check(client);
	}

	@Value
	public static class Ingredient
	{
		int id;
		String name;
	}

	private static final List<Ingredient> INGREDIENTS = List.of(
		new Ingredient(ItemID.WHITE_BERRIES, "White berries"),
		new Ingredient(ItemID.MORTMYREPEAR, "Mort myre pear"),
		new Ingredient(ItemID.MORTMYREBUDDINGSTEM, "Mort myre stem"),
		new Ingredient(ItemID.MORTMYREMUSHROOM, "Mort myre fungus"),
		new Ingredient(ItemID.NATURE_TALISMAN, "Nature talisman"),
		new Ingredient(ItemID.AVANTOE, "Avantoe"),
		new Ingredient(ItemID.IRIT_LEAF, "Irit leaf"),
		new Ingredient(ItemID.BLUE_DRAGON_SCALE, "Blue dragon scale"),
		new Ingredient(ItemID.MOSQUITO_PROBOSCIS, "Proboscis"),
		new Ingredient(ItemID.JANGERBERRIES, "Jangerberries"),
		new Ingredient(ItemID.CACTUS_POTATO, "Potato cactus"),
		new Ingredient(ItemID.CRUSHED_GEMSTONE, "Crushed gem"),
		new Ingredient(ItemID.SNAPDRAGON, "Snapdragon"),
		new Ingredient(ItemID.BUCKET_SUPERCOMPOST, "Supercompost"),
		new Ingredient(ItemID.VOLENCIA_MOSS, "Volencia moss"),
		new Ingredient(ItemID.BABYDRAGON_BONES, "Babydragon bones"),
		new Ingredient(ItemID.UNCUT_DIAMOND, "Uncut diamond"),
		new Ingredient(ItemID.RAW_CAVE_EEL, "Raw cave eel"),
		new Ingredient(ItemID.EDIBLE_SEAWEED, "Edible seaweed"),
		new Ingredient(ItemID.OYSTERSHELL, "Oyster (unopened)"),
		new Ingredient(ItemID.CHARCOAL, "Charcoal"),
		new Ingredient(ItemID.RED_VINE_WORM, "Red vine worm"),
		new Ingredient(ItemID.SNAIL_CORPSE3, "Fat snail"),
		new Ingredient(ItemID.RED_SPIDERS_EGGS, "Red spiders' eggs"),
		new Ingredient(ItemID.MORT_SLIMEY_EEL, "Raw slimy eel"),
		new Ingredient(ItemID.GRAPES, "Grapes"),
		new Ingredient(ItemID.UNCUT_RUBY, "Uncut ruby"),
		new Ingredient(ItemID.TBWT_JOGRE_BONES, "Jogre bones"),
		new Ingredient(ItemID.KING_WORM, "King worm"),
		new Ingredient(ItemID.SNAPE_GRASS, "Snape grass"),
		new Ingredient(ItemID.LIME, "Lime"));

	/** The assignment marker distinguishes index zero (white berries) from an unset slot. */
	public static List<Ingredient> assigned(Client client)
	{
		if (client.getVarbitValue(VarbitID.FAIRY_NATURE_ALLITEMS) == 0) return List.of();
		return IntStream.of(VarbitID.FAIRY_NATURE_ITEM1, VarbitID.FAIRY_NATURE_ITEM2, VarbitID.FAIRY_NATURE_ITEM3)
			.map(client::getVarbitValue).mapToObj(MaligniusItem::ingredient).filter(Objects::nonNull)
			.collect(Collectors.toList());
	}

	private static Ingredient ingredient(int index)
	{
		return index >= 0 && index < INGREDIENTS.size() ? INGREDIENTS.get(index) : null;
	}

	private void rebuild()
	{
		Ingredient item = allItemsValue == 0 ? null : ingredient(itemIndex);
		setName(item == null ? fallbackName : item.getName());
		setId(item == null ? -1 : item.getId());
	}

	public void varbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.FAIRY_NATURE_ALLITEMS)
		{
			allItemsValue = event.getValue();
			rebuild();
		}
		else if (event.getVarbitId() == varbitID)
		{
			itemIndex = event.getValue();
			rebuild();
		}
	}
}
