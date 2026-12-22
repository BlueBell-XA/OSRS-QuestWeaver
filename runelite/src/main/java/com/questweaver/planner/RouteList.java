package com.questweaver.planner;

import static com.questweaver.planner.JusticiarTheme.*;

import com.questweaver.planner.TripPresentation.RouteState;
import com.questweaver.planner.TripPresentation.RouteStop;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.Icon;
import javax.swing.JPanel;
import javax.swing.ToolTipManager;

/**
 * Paints route steps under the quest they belong to.
 * One component draws every row, so a Cape route with thousands of steps adds nothing to Swing's component tree.
 */
final class RouteList extends JPanel
{
	private static final Font QUEST_FONT = new Font(Font.DIALOG, Font.BOLD, 11);
	private static final Font STEP_FONT = new Font(Font.DIALOG, Font.PLAIN, 12);
	private static final int MARKER = 18;
	private static final int PAD = 3;
	private static final int SCROLL = 13;
	private static final Color PARCHMENT = new Color(0xC9B27C);

	private final Icon questIcon;
	private List<RouteStop> stops = List.of();
	private List<Row> rows = List.of();
	private int measuredWidth = -1;
	private int measuredHeight;

	RouteList(Icon questIcon)
	{
		super(null);
		this.questIcon = questIcon;
		setOpaque(false);
		setAlignmentX(LEFT_ALIGNMENT);
		ToolTipManager.sharedInstance().registerComponent(this);
	}

	void setStops(List<RouteStop> next)
	{
		if (stops.equals(next)) return;
		stops = List.copyOf(next);
		measuredWidth = -1;
		getAccessibleContext().setAccessibleName(stops.stream()
			.map(stop -> stop.getQuest().getName() + ": " + text(stop) + (stop.isQuestEnd() ? " (last step of this quest)" : "")).collect(Collectors.joining("\n")));
		revalidate();
		repaint();
	}

	static String text(RouteStop stop)
	{
		return stop.getTitle() + (stop.getState() == RouteState.SKIPPED ? " (skipped)"
			: stop.getState() == RouteState.PENDING ? " (waiting for its prerequisite)" : "");
	}

	@Override
	public String getToolTipText(MouseEvent event)
	{
		return rows.stream().filter(row -> row.stop.isQuestEnd() && event.getX() >= getWidth() - SCROLL - PAD
				&& event.getY() >= row.y + row.headingHeight && event.getY() < row.y + row.height)
			.map(row -> "Last step of " + row.stop.getQuest().getName() + ".").findFirst().orElse(null);
	}

	private void measure(int width)
	{
		if (width == measuredWidth) return;
		var questMetrics = getFontMetrics(QUEST_FONT);
		var stepMetrics = getFontMetrics(STEP_FONT);
		int textWidth = Math.max(1, width - MARKER - PAD);
		int y = 0;
		var next = new ArrayList<Row>(stops.size());
		for (int i = 0; i < stops.size(); i++)
		{
			var stop = stops.get(i);
			boolean heading = i == 0 || stops.get(i - 1).getQuest() != stop.getQuest();
			var questLines = heading ? wrap(stop.getQuest().getName(), questMetrics, textWidth - questIcon.getIconWidth() - PAD)
				: List.<String>of();
			int headingHeight = heading ? PAD + Math.max(questIcon.getIconHeight(), questLines.size() * questMetrics.getHeight()) : 0;
			var lines = wrap(text(stop), stepMetrics, textWidth - (stop.isQuestEnd() ? SCROLL + 2 * PAD : 0));
			int height = headingHeight + lines.size() * stepMetrics.getHeight() + 2 * PAD;
			next.add(new Row(stop, questLines, lines, y, headingHeight, height));
			y += height;
		}
		rows = next;
		measuredWidth = width;
		measuredHeight = y;
	}

	private static List<String> wrap(String text, FontMetrics metrics, int width)
	{
		var lines = new ArrayList<String>();
		var line = new StringBuilder();
		for (String word : text.split(" "))
		{
			if (line.length() > 0 && metrics.stringWidth(line + " " + word) > width)
			{
				lines.add(line.toString());
				line.setLength(0);
			}
			if (line.length() > 0) line.append(' ');
			line.append(word);
		}
		lines.add(line.toString());
		return lines;
	}

	@Override
	public Dimension getPreferredSize()
	{
		measure(getWidth() > 0 ? getWidth() : 190);
		return new Dimension(1, measuredHeight);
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
		if (width != oldWidth && width > 0) revalidate();
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		measure(getWidth());
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		Rectangle clip = g.getClipBounds();
		var questMetrics = getFontMetrics(QUEST_FONT);
		var stepMetrics = getFontMetrics(STEP_FONT);
		for (int i = 0; i < rows.size(); i++)
		{
			Row row = rows.get(i);
			if (clip != null && row.y + row.height < clip.y) continue;
			if (clip != null && row.y > clip.y + clip.height) break;
			paintRow(g, row, i > 0, i + 1 < rows.size(), questMetrics, stepMetrics);
		}
		g.dispose();
	}

	private void paintRow(Graphics2D g, Row row, boolean before, boolean after, FontMetrics questMetrics, FontMetrics stepMetrics)
	{
		var state = row.stop.getState();
		int stepTop = row.y + row.headingHeight;
		if (state == RouteState.CURRENT)
		{
			g.setColor(SELECTED);
			g.fillRoundRect(MARKER - PAD, stepTop, getWidth() - MARKER + PAD, row.height - row.headingHeight, 5, 5);
		}

		int marker = stepTop + PAD + stepMetrics.getHeight() / 2;
		g.setColor(STEEL);
		if (before) g.drawLine(7, row.y, 7, marker - 5);
		if (after) g.drawLine(7, marker + 5, 7, row.y + row.height);
		g.setColor(state == RouteState.CURRENT ? BLUE : state == RouteState.SKIPPED ? STEEL : GOLD);
		g.drawOval(3, marker - 4, 8, 8);
		if (state == RouteState.CURRENT) g.fillOval(5, marker - 2, 5, 5);
		if (state == RouteState.SKIPPED) g.drawLine(3, marker, 11, marker);

		if (!row.questLines.isEmpty())
		{
			questIcon.paintIcon(this, g, MARKER, row.y + PAD);
			drawLines(g, row.questLines, MARKER + questIcon.getIconWidth() + PAD,
				row.y + PAD + Math.max(0, (questIcon.getIconHeight() - row.questLines.size() * questMetrics.getHeight()) / 2),
				GOLD, QUEST_FONT, questMetrics);
		}
		drawLines(g, row.lines, MARKER, stepTop + PAD, state == RouteState.SKIPPED ? MUTED : TEXT, STEP_FONT, stepMetrics);
		if (row.stop.isQuestEnd()) paintScroll(g, getWidth() - SCROLL - PAD, marker - SCROLL / 2);
	}

	/** An open scroll, like the one the game shows when a quest is complete. */
	private static void paintScroll(Graphics2D g, int x, int y)
	{
		g.setColor(PARCHMENT);
		g.fillRect(x + 2, y + 2, 9, 9);
		g.fillRoundRect(x, y, SCROLL, 3, 3, 3);
		g.fillRoundRect(x, y + SCROLL - 3, SCROLL, 3, 3, 3);
		g.setColor(BASE);
		g.drawLine(x + 4, y + 5, x + 8, y + 5);
		g.drawLine(x + 4, y + 7, x + 8, y + 7);
	}

	private static void drawLines(Graphics2D g, List<String> lines, int x, int top, Color colour, Font font, FontMetrics metrics)
	{
		g.setColor(colour);
		g.setFont(font);
		for (int i = 0; i < lines.size(); i++)
		{
			g.drawString(lines.get(i), x, top + i * metrics.getHeight() + metrics.getAscent());
		}
	}

	private static final class Row
	{
		final RouteStop stop;
		final List<String> questLines;
		final List<String> lines;
		final int y;
		final int headingHeight;
		final int height;

		Row(RouteStop stop, List<String> questLines, List<String> lines, int y, int headingHeight, int height)
		{
			this.stop = stop;
			this.questLines = questLines;
			this.lines = lines;
			this.y = y;
			this.headingHeight = headingHeight;
			this.height = height;
		}
	}
}
