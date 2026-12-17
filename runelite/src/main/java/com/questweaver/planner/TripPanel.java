package com.questweaver.planner;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.function.IntConsumer;
import javax.swing.JButton;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;

/** Compact trip controls above the imported detailed guide. Updates arrive on the EDT. */
public final class TripPanel extends JPanel
{
	private final JTextArea text = new JTextArea(2, 16);
	private final JPanel actions = new JPanel(new GridLayout(1, 2, 4, 2));
	private final JButton toggle = new JButton("Start trip");
	private final JButton skip = new JButton("Skip stop");
	private final JButton reset = new JButton("Restore skipped");
	private final JButton confirm = new JButton("Confirm Cook's list");
	private final JCheckBox lamp = new JCheckBox("X Marks lamp for Slayer");
	private String profile;

	public TripPanel(TripController controller)
	{
		super(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setBorder(new EmptyBorder(4, 4, 4, 4));
		text.setEditable(false);
		text.setLineWrap(true);
		text.setWrapStyleWord(true);
		text.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		add(new JScrollPane(text), BorderLayout.CENTER);

		actions.setBackground(ColorScheme.DARK_GRAY_COLOR);
		actions.add(toggle);
		actions.add(skip);
		JPanel options = new JPanel();
		options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));
		options.setBackground(ColorScheme.DARK_GRAY_COLOR);
		options.add(actions);
		options.add(reset);
		options.add(confirm);
		options.add(lamp);
		for (Component control : options.getComponents())
		{
			((javax.swing.JComponent) control).setAlignmentX(Component.LEFT_ALIGNMENT);
		}
		add(options, BorderLayout.SOUTH);

		toggle.addActionListener(e -> controller.toggle(profile));
		skip.addActionListener(e -> controller.skip(profile));
		reset.addActionListener(e -> controller.resetSkipped(profile));
		lamp.addActionListener(e -> controller.useLamp(profile, lamp.isSelected()));
		confirm.addActionListener(e -> {
			String promptedProfile = profile;
			confirmCookList(value -> controller.confirmCook(promptedProfile, value));
		});
		update(null, "Sign in to plan your trip.", false, false, false, false, false);
	}

	void update(String profile, String content, boolean active, boolean hasStops, boolean skipped,
		boolean needsConfirmation, boolean useLamp)
	{
		boolean newProfile = !java.util.Objects.equals(this.profile, profile);
		this.profile = profile;
		text.setRows(profile == null ? 2 : 9);
		if (!text.getText().equals(content))
		{
			int position = newProfile ? 0 : text.getCaretPosition();
			text.setText(content);
			text.setCaretPosition(Math.min(content.length(), position));
		}
		toggle.setText(active ? "Pause" : "Continue");
		actions.setVisible(profile != null);
		toggle.setEnabled(profile != null && (active || hasStops));
		skip.setEnabled(profile != null && hasStops);
		reset.setVisible(skipped);
		confirm.setVisible(needsConfirmation);
		lamp.setVisible(profile != null);
		lamp.setSelected(useLamp);
	}

	private void confirmCookList(IntConsumer accept)
	{
		JCheckBox egg = new JCheckBox("Egg already delivered");
		JCheckBox milk = new JCheckBox("Milk already delivered");
		JCheckBox flour = new JCheckBox("Flour already delivered");
		Object[] fields = {"Ask the Cook which ingredients he still needs. Tick only the ones already delivered.",
			egg, milk, flour};
		if (JOptionPane.showConfirmDialog(this, fields, "Cook's Assistant", JOptionPane.OK_CANCEL_OPTION)
			== JOptionPane.OK_OPTION)
		{
			int delivered = (egg.isSelected() ? TripSupplies.EGG_DELIVERED : 0)
				| (milk.isSelected() ? TripSupplies.MILK_DELIVERED : 0)
				| (flour.isSelected() ? TripSupplies.FLOUR_DELIVERED : 0);
			accept.accept(delivered);
		}
	}
}
