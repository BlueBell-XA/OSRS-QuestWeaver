package com.questweaver.planner;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.DefaultCaret;
import javax.swing.text.View;
import net.runelite.api.Skill;
import net.runelite.api.SpriteID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;

/** QuestWeaver colours and controls. Game sprites come from the running RuneLite client. */
public final class JusticiarTheme
{
	public static final Color BASE = new Color(0x0A1424);
	public static final Color SURFACE = new Color(0x111F34);
	public static final Color HEADER = new Color(0x192A42);
	public static final Color SELECTED = new Color(0x1B3E70);
	public static final Color STEEL = new Color(0x536780);
	public static final Color SILVER = new Color(0xA8BACF);
	public static final Color TEXT = new Color(0xEFF4FC);
	public static final Color MUTED = new Color(0xB7C7DC);
	public static final Color GOLD = new Color(0xF3CA73);
	public static final Color BLUE = new Color(0x87C5FF);
	public static final Color GREEN = new Color(0xA0E0A8);
	public static final Color AMBER = new Color(0xFFD58E);
	public static final int GAP = 6;
	public static final ImageIcon SHIELD = emblem(28);
	static final Icon QUEST = fit(com.questhelper.tools.Icon.QUEST_ICON.getImage(), 18);
	private static final Icon FALLBACK = emblem(15);

	private JusticiarTheme() {}

	public static JPanel column()
	{
		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setOpaque(false);
		return panel;
	}

	public static JPanel surface(LayoutManager layout)
	{
		JPanel panel = new JPanel(layout);
		panel.setBackground(SURFACE);
		return panel;
	}

	public static JLabel label(String text, Color colour, boolean bold)
	{
		JLabel label = new JLabel(text);
		label.setForeground(colour);
		label.setFont(new Font(Font.DIALOG, bold ? Font.BOLD : Font.PLAIN, 12));
		return label;
	}

	/** A wrapping text label with a width measured from its actual allocated column. */
	public static JTextArea prose(String text, Color colour, Font font)
	{
		JTextArea label = new JTextArea(text)
		{
			@Override
			public Dimension getPreferredSize()
			{
				int width = getWidth() > 0 ? getWidth() : 145;
				Insets insets = getInsets();
				View root = getUI().getRootView(this);
				root.setSize(Math.max(1, width - insets.left - insets.right), Integer.MAX_VALUE);
				return new Dimension(1, Math.max(getFontMetrics(getFont()).getHeight(),
					(int) Math.ceil(root.getPreferredSpan(View.Y_AXIS))) + insets.top + insets.bottom);
			}

			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}

			@Override
			public void setBounds(int x, int y, int width, int height)
			{
				int oldWidth = getWidth();
				super.setBounds(x, y, width, height);
				if (width != oldWidth && width > 0)
				{
					revalidate();
				}
			}
		};
		// A default caret asks the enclosing scroll pane to validate the sidebar and scroll to it once per label.
		// These labels are never edited, so opening a long view must not trigger that work or move the reader.
		label.setCaret(new DefaultCaret()
		{
			@Override protected void adjustVisibility(Rectangle location) {}
		});
		label.setEditable(false);
		label.setFocusable(false);
		label.setOpaque(false);
		label.setLineWrap(true);
		label.setWrapStyleWord(true);
		label.setMargin(new Insets(0, 0, 0, 0));
		label.setBorder(null);
		label.setForeground(colour);
		label.setFont(font);
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		return label;
	}

	public static JTextArea prose(String text)
	{
		return prose(text, TEXT, new Font(Font.DIALOG, Font.PLAIN, 12));
	}

	public static void button(AbstractButton button)
	{
		button.setUI(new BasicButtonUI());
		button.setBackground(HEADER);
		button.setForeground(TEXT);
		button.setFont(new Font(Font.DIALOG, Font.BOLD, 12));
		button.setBorder(BorderFactory.createCompoundBorder(new LineBorder(STEEL, 1, true),
			new EmptyBorder(4, 5, 4, 5)));
		button.addChangeListener(event -> button.setBackground(button.isSelected() ? SELECTED
			: button.getModel().isRollover() ? HEADER.brighter() : HEADER));
		button.setRolloverEnabled(true);
	}

	public static JButton button(String text)
	{
		JButton button = new JButton(text);
		button(button);
		return button;
	}

	/** A text-only control for secondary actions inside a card. */
	public static JButton link(String text)
	{
		JButton link = new JButton(text);
		link.setUI(new BasicButtonUI());
		link.setOpaque(false);
		link.setContentAreaFilled(false);
		link.setBorder(new EmptyBorder(2, 0, 2, 0));
		link.setForeground(BLUE);
		link.setFont(new Font(Font.DIALOG, Font.PLAIN, 11));
		link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		link.addChangeListener(event -> link.setForeground(
			link.getModel().isRollover() || link.isFocusOwner() ? TEXT : BLUE));
		return link;
	}

	/** Replaces the pixel font. Popups and dialogs paint outside the sidebar, so they also need their own smoothing. */
	public static <T extends JComponent> T smoothText(T component, int size)
	{
		component.setFont(new Font(Font.DIALOG, Font.PLAIN, size));
		component.putClientProperty(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		return component;
	}

	public static void styleScrollbar(JScrollBar scrollBar)
	{
		scrollBar.setUI(new BasicScrollBarUI()
		{
			private JButton spacer()
			{
				JButton button = new JButton();
				button.setPreferredSize(new Dimension(0, 0));
				button.setFocusable(false);
				return button;
			}

			@Override protected JButton createDecreaseButton(int orientation) { return spacer(); }
			@Override protected JButton createIncreaseButton(int orientation) { return spacer(); }

			@Override
			protected void configureScrollBarColors()
			{
				trackColor = BASE;
				thumbColor = STEEL;
			}

			@Override
			protected void paintThumb(Graphics g, JComponent component, Rectangle bounds)
			{
				g.setColor(isThumbRollover() ? SILVER : thumbColor);
				g.fillRoundRect(bounds.x + 2, bounds.y, Math.max(1, bounds.width - 4), bounds.height, 5, 5);
			}
		});
		scrollBar.setPreferredSize(new Dimension(10, 0));
	}

	public static JPanel section(String name, JComponent body)
	{
		JPanel card = surface(new BorderLayout());
		card.setBorder(new LineBorder(STEEL, 1, true));
		JLabel title = label(name, TEXT, true);
		title.setOpaque(true);
		title.setBackground(HEADER);
		title.setBorder(new EmptyBorder(4, 7, 4, 7));
		card.add(title, BorderLayout.NORTH);
		card.add(body, BorderLayout.CENTER);
		card.setAlignmentX(Component.LEFT_ALIGNMENT);
		return card;
	}

	/** A keyboard-accessible disclosure whose body stays mounted when closed. */
	public static final class Disclosure extends JPanel
	{
		private final JToggleButton toggle = new JToggleButton();
		private final JComponent body;
		private final JPanel header = new JPanel(new BorderLayout(3, 0));
		private String title;

		public Disclosure(String title, JComponent body)
		{
			super(new BorderLayout());
			this.body = body;
			setBackground(SURFACE);
			setAlignmentX(Component.LEFT_ALIGNMENT);
			button(toggle);
			toggle.setHorizontalAlignment(SwingConstants.LEFT);
			toggle.setToolTipText("Show or hide " + title + ".");
			toggle.addItemListener(event -> update());
			header.setOpaque(false);
			header.add(toggle);
			add(header, BorderLayout.NORTH);
			add(body, BorderLayout.CENTER);
			setTitle(title);
		}

		/** Adds a question mark button that shows or hides an explanation, whether or not the body is open. */
		public void setHelp(JComponent help, String name)
		{
			JToggleButton question = new JToggleButton("?");
			button(question);
			question.setToolTipText(name);
			question.getAccessibleContext().setAccessibleName(name);
			question.addItemListener(event -> {
				help.setVisible(question.isSelected());
				revalidate();
				repaint();
			});
			help.setVisible(false);
			header.add(question, BorderLayout.EAST);
			header.add(help, BorderLayout.SOUTH);
		}

		public void setTitle(String title)
		{
			if (title.equals(this.title)) return;
			this.title = title;
			update();
		}

		public void describe(String text)
		{
			toggle.setToolTipText(text);
		}

		public void setExpanded(boolean expanded)
		{
			toggle.setSelected(expanded);
		}

		public boolean isExpanded()
		{
			return toggle.isSelected();
		}

		public void onToggle(Runnable action)
		{
			toggle.addItemListener(event -> action.run());
		}

		private void update()
		{
			body.setVisible(isExpanded());
			toggle.setText(title + (isExpanded() ? "  ▾" : "  ›"));
			revalidate();
			repaint();
		}
	}

	public static BufferedImage shieldImage()
	{
		return (BufferedImage) SHIELD.getImage();
	}

	/** Apply the local palette to inherited panel surfaces left at the RuneLite LAF default. */
	public static void styleSurfaces(Component component)
	{
		if (component instanceof JPanel && component.getBackground().equals(UIManager.getColor("Panel.background")))
		{
			component.setBackground(SURFACE);
		}
		if (component instanceof Container)
		{
			for (Component child : ((Container) component).getComponents())
			{
				styleSurfaces(child);
			}
		}
	}

	public static void onEdt(Runnable update)
	{
		if (SwingUtilities.isEventDispatchThread())
		{
			update.run();
		}
		else
		{
			SwingUtilities.invokeLater(update);
		}
	}

	private static ImageIcon emblem(int size)
	{
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.scale(size / 32.0, size / 32.0);
		Path2D shield = new Path2D.Double();
		shield.moveTo(16, 2);
		shield.quadTo(21, 6, 29, 6);
		shield.curveTo(28, 18, 25, 25, 16, 30);
		shield.curveTo(7, 25, 4, 18, 3, 6);
		shield.quadTo(11, 6, 16, 2);
		shield.closePath();
		g.setPaint(new GradientPaint(4, 4, SELECTED.brighter(), 25, 28, BASE));
		g.fill(shield);
		g.setStroke(new BasicStroke(1.6f));
		g.setPaint(new GradientPaint(5, 5, TEXT, 24, 25, STEEL));
		g.draw(shield);
		g.setPaint(GOLD);
		g.fillPolygon(new int[]{16, 18, 25, 18, 16, 14, 7, 14},
			new int[]{6, 13, 16, 18, 25, 18, 16, 13}, 8);
		g.dispose();
		return new ImageIcon(image);
	}

	static Icon fit(Image image, int size)
	{
		return new Icon()
		{
			@Override public int getIconWidth() { return size; }
			@Override public int getIconHeight() { return size; }

			@Override
			public void paintIcon(Component c, Graphics g, int x, int y)
			{
				double scale = Math.min((double) size / image.getWidth(c), (double) size / image.getHeight(c));
				int width = (int) Math.round(image.getWidth(c) * scale);
				int height = (int) Math.round(image.getHeight(c) * scale);
				if (g instanceof Graphics2D)
				{
					((Graphics2D) g).setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				}
				g.drawImage(image, x + (size - width) / 2, y + (size - height) / 2, width, height, c);
			}
		};
	}

	public static Icon itemSprite(ItemManager items, int id, Runnable repaint)
	{
		return itemSprite(items, id, 1, 18, repaint);
	}

	static Icon itemSprite(ItemManager items, int id, int quantity, int size, Runnable repaint)
	{
		if (items == null || id <= 0) return null;
		var image = quantity > 1 ? items.getImage(id, quantity, false) : items.getImage(id);
		if (image == null) return null;
		image.onLoaded(() -> SwingUtilities.invokeLater(repaint));
		return fit(image, size);
	}

	public static final class Sprites
	{
		private final Map<Integer, Icon> items = new HashMap<>();
		private final Map<Skill, Icon> skills = new java.util.EnumMap<>(Skill.class);
		private ItemManager itemManager;
		private SkillIconManager skillManager;
		private Runnable repaint;
		private Icon quest = QUEST;

		public void use(ItemManager itemManager, SkillIconManager skillManager, SpriteManager spriteManager, Runnable repaint)
		{
			this.itemManager = itemManager;
			this.skillManager = skillManager;
			this.repaint = repaint;
			if (spriteManager != null)
			{
				spriteManager.getSpriteAsync(SpriteID.TAB_QUESTS, 0, sprite -> {
					if (sprite != null)
					{
						SwingUtilities.invokeLater(() -> {
							quest = fit(sprite, 18);
							repaint.run();
						});
					}
				});
			}
		}

		public Icon quest()
		{
			return new Icon()
			{
				@Override public int getIconWidth() { return 18; }
				@Override public int getIconHeight() { return 18; }

				@Override
				public void paintIcon(Component component, Graphics g, int x, int y)
				{
					quest.paintIcon(component, g, x, y);
				}
			};
		}

		Icon item(int id)
		{
			return items.computeIfAbsent(id, key -> itemSprite(itemManager, key, repaint));
		}

		public Icon item(int id, int quantity, int size)
		{
			return itemSprite(itemManager, id, quantity, size, repaint);
		}

		public Icon skill(Skill skill)
		{
			return skills.computeIfAbsent(skill, key -> {
				Image image = skillManager == null ? null : skillManager.getSkillImage(key, true);
				return image == null ? FALLBACK : fit(image, 16);
			});
		}
	}
}
