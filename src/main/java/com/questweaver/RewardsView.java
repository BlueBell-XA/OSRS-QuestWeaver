package com.questweaver;

import static com.questweaver.Theme.*;

import java.awt.*;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import net.runelite.api.Skill;

/** The Rewards tab: where to put quest XP, and which skills still need training. */
final class RewardsView extends JPanel
{
	private static final int SKILLS_SHOWN = 6;
	private final Sprites sprites;
	private final Actions actions;
	private final JPanel readyRewards = column();
	private final JPanel neededSkills = column();
	private final JPanel moreSkills = column();
	private final JPanel coveredSkills = column();
	private final JPanel upcomingRewards = paddedColumn();
	private final Disclosure moreSkillsCard = new Disclosure("More skills", moreSkills);
	private final Disclosure coveredCard = new Disclosure("Covered by rewards", coveredSkills);
	private final Disclosure upcomingCard = new Disclosure("Rewards to come", upcomingRewards);
	private final EnumSet<Skill> expandedSources = EnumSet.noneOf(Skill.class);
	private CapeRewards.Plan shown;
	private String goal = "";

	RewardsView(Sprites sprites, Actions actions)
	{
		this.sprites = sprites;
		this.actions = actions;
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);
		moreSkillsCard.describe("Show or hide the skills with less XP left to train.");
		coveredCard.describe("Show or hide skills that your remaining quest rewards already cover.");
		upcomingCard.describe("Show or hide where to put choose-a-skill rewards from unfinished quests.");
		for (JComponent row : List.of(readyRewards, neededSkills, moreSkillsCard, coveredCard, upcomingCard)) addRow(this, row);
	}

	void reset()
	{
		shown = null;
		expandedSources.clear();
		for (Disclosure card : List.of(moreSkillsCard, coveredCard, upcomingCard)) card.setExpanded(false);
	}

	void update(CapeRewards.Plan plan, String goal)
	{
		if (plan.equals(shown) && goal.equals(this.goal)) return;
		shown = plan;
		this.goal = goal;
		for (JPanel section : List.of(readyRewards, neededSkills, moreSkills, coveredSkills, upcomingRewards)) section.removeAll();

		if (!plan.getReady().isEmpty())
		{
			JPanel choices = paddedColumn();
			plan.getReady().forEach(choice -> addChoice(choices, choice, true));
			addRow(readyRewards, section("XP to assign now", choices));
			gap(readyRewards);
		}

		// Starred skills stay in view even when rewards cover them, so the player can see what the star did.
		var covered = plan.getNeeds().stream().filter(need -> need.getTrainingXp() == 0
			&& !plan.getPreferred().contains(need.getSkill())).collect(Collectors.toList());
		var listed = plan.getNeeds().stream().filter(need -> !covered.contains(need)).collect(Collectors.toList());
		addRow(neededSkills, prose("Skills for " + goal, TEXT, STRONG));
		addRow(neededSkills, prose(plan.getNeeds().isEmpty() ? "You have every skill level your remaining quests need."
			: listed.isEmpty() ? "Your remaining quest rewards cover every skill level you need."
			: "Star a skill to send reward XP there first.", MUTED, SMALL));
		gap(neededSkills);
		for (int i = 0; i < listed.size(); i++)
		{
			JPanel target = i < SKILLS_SHOWN ? neededSkills : moreSkills;
			addRow(target, skillCard(listed.get(i), plan.getPreferred()));
			gap(target);
		}
		showGroup(moreSkillsCard, "More skills", listed.size() - SKILLS_SHOWN);
		for (var need : covered)
		{
			addRow(coveredSkills, skillCard(need, plan.getPreferred()));
			gap(coveredSkills);
		}
		showGroup(coveredCard, "Covered by rewards", covered.size());
		plan.getUpcoming().forEach(choice -> addChoice(upcomingRewards, choice, false));
		showGroup(upcomingCard, "Rewards to come", plan.getUpcoming().size());
		revalidate();
		repaint();
	}

	private static void showGroup(Disclosure group, String title, int size)
	{
		group.setVisible(size > 0);
		if (size > 0) group.setTitle(title + " · " + size);
	}

	private void addChoice(JPanel target, CapeRewards.Choice choice, boolean ready)
	{
		if (target.getComponentCount() > 0) gap(target);
		addRow(target, prose(choice.getName(), TEXT, STRONG));
		choice.getSkills().forEach((skill, count) -> addRow(target, sprites.row(skill,
			amount(count, choice.getXp()) + " to " + skill.getName(), ready ? GOLD : MUTED)));
		choice.getSpare().forEach((skill, count) -> addRow(target, sprites.row(skill,
			amount(count, choice.getXp()) + " to " + skill.getName() + ", your lowest skill", ready ? GOLD : MUTED)));
		choice.getKeep().forEach((skill, count) -> addRow(target, sprites.row(skill,
			"Keep " + amount(count, choice.getXp()) + " for " + skill.getName() + (choice.getMinimumLevel() > 1
				? ". It needs level " + choice.getMinimumLevel() + "." : " until you unlock it."), MUTED)));
	}

	private static String amount(int count, int xp)
	{
		return (count > 1 ? count + " × " : "") + String.format(Locale.ENGLISH, "%,d XP", xp);
	}

	private JPanel skillCard(CapeRewards.SkillNeed need, Set<Skill> preferred)
	{
		Skill skill = need.getSkill();
		JPanel body = paddedColumn();
		JPanel heading = new JPanel(new BorderLayout(5, 0));
		heading.setOpaque(false);
		heading.add(new JLabel(sprites.skill(skill)), BorderLayout.WEST);
		heading.add(prose(skill.getName() + " " + need.currentLevel() + " → " + need.getLevel(), TEXT, STRONG));
		heading.add(star(skill, preferred.contains(skill)), BorderLayout.EAST);
		addRow(body, heading);
		addRow(body, prose("For " + need.reason(), MUTED, SMALL));
		int rewardXp = need.questXp() + need.getChoiceXp();
		var bar = progress(need.targetXp(), need.getXp(), rewardXp);
		bar.setToolTipText(String.format(Locale.ENGLISH, "Blue is your %s XP now. Gold is XP from quest rewards. Full is level %d.",
			skill.getName(), need.getLevel()));
		addRow(body, bar);
		if (rewardXp > 0)
		{
			JPanel projected = new JPanel(new BorderLayout(GAP, 0));
			projected.setOpaque(false);
			projected.add(prose("With rewards: level " + need.projectedLevel(), GOLD, SMALL));
			projected.add(label(String.format(Locale.ENGLISH, "+%,d XP", rewardXp), MUTED, false), BorderLayout.EAST);
			projected.getComponent(1).setFont(SMALL);
			projected.setToolTipText("The level your quest rewards and the suggested reward choices would bring "
				+ skill.getName() + " to, before any training.");
			addRow(body, projected);
		}
		addRow(body, prose(need.getTrainingXp() == 0 ? "No training needed"
			: String.format(Locale.ENGLISH, "%,d XP left to train", need.getTrainingXp()),
			need.getTrainingXp() == 0 ? GREEN : TEXT, STRONG));
		if (need.getMilestone() != null)
		{
			addRow(body, prose("Needed first: level " + need.getMilestone().getLevel() + " for "
				+ need.getMilestone().getQuest().name, MUTED, SMALL));
		}
		if (need.questXp() > 0 || need.getChoiceXp() > 0)
		{
			JPanel entries = paddedColumn();
			for (var source : need.getSources()) addRow(entries, xpLine(source.getQuest().name, source.getXp(), MUTED));
			if (need.getChoiceXp() > 0) addRow(entries, xpLine("Suggested reward choices", need.getChoiceXp(), GOLD));
			gap(body);
			Disclosure sources = new Disclosure("Reward XP", entries);
			sources.describe("Show or hide the quest rewards counted for " + skill.getName() + ".");
			sources.setExpanded(expandedSources.contains(skill));
			sources.onToggle(() -> {
				if (sources.isExpanded()) expandedSources.add(skill);
				else expandedSources.remove(skill);
			});
			addRow(body, sources);
		}
		JPanel card = surface(new BorderLayout());
		card.setBorder(new LineBorder(preferred.contains(skill) ? GOLD : STEEL, 1, true));
		card.add(body);
		return card;
	}

	private JToggleButton star(Skill skill, boolean selected)
	{
		var star = new JToggleButton(selected ? "★" : "☆", selected);
		button(star);
		star.setForeground(selected ? GOLD : MUTED);
		star.setBorder(new EmptyBorder(1, 4, 1, 4));
		String action = selected ? "Stop prioritising " + skill.getName() : "Prioritise " + skill.getName();
		star.setToolTipText(action + " for lamps and other choose-a-skill rewards.");
		star.getAccessibleContext().setAccessibleName(action);
		star.addActionListener(event -> {
			star.setText(star.isSelected() ? "★" : "☆");
			star.setForeground(star.isSelected() ? GOLD : MUTED);
			actions.star(skill, star.isSelected());
		});
		return star;
	}

	private static JPanel xpLine(String title, int value, Color colour)
	{
		JPanel row = new JPanel(new BorderLayout(GAP, 0));
		row.setOpaque(false);
		row.add(prose(title, colour, SMALL));
		row.add(label(String.format("%,d", value), TEXT, false), BorderLayout.EAST);
		return row;
	}
}
