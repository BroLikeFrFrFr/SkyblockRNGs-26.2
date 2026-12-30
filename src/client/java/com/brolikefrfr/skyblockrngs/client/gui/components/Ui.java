package com.brolikefrfr.skyblockrngs.client.gui.components;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import org.lwjgl.glfw.GLFW;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.util.Colors;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;

/**
 * A small immediate-mode toolkit: a control is drawn and handles its input in one call, every frame. Controls
 * only need an ID when they keep a state, such as a slider being dragged.
 */
public final class Ui {
	public record Rect(int x, int y, int w, int h) {
		public boolean has(double px, double py) {
			return px >= x && py >= y && px < x + w && py < y + h;
		}
	}

	/** Something drawn above everything else that takes all input until it is closed. */
	public interface Popup {
		void draw(Ui ui, Rect area);
	}

	private record Open(Rect area, Popup popup) {
	}

	public GuiGraphicsExtractor g;
	public final Font font = Minecraft.getInstance().font;
	public int mouseX;
	public int mouseY;
	public boolean held;
	public boolean animations = true;
	private boolean pressed;
	private boolean pressedRight;
	private boolean pressedMiddle;
	private double scroll;
	private boolean blocked;
	private long lastFrame;
	private float delta;
	private int width;
	private int height;
	private String dragging;
	private String focus;
	private String edit = "";
	private int caret;
	private boolean selectAll;
	private Consumer<String> commit;
	private boolean focusDrawn;
	private Open open;
	private boolean openedNow;
	private String tooltip;
	private final Deque<Rect> clips = new ArrayDeque<>();
	private final Map<String, Float> motion = new HashMap<>();
	private final Map<String, Double> scrolls = new HashMap<>();
	private Map<String, Rect> hits = new LinkedHashMap<>();
	private Map<String, Rect> lastHits = Map.of();

	// Frame

	public void begin(GuiGraphicsExtractor graphics, int mx, int my, int w, int h) {
		g = graphics;
		Theme.use(Config.get().settings.str(Settings.UI_STYLE));
		mouseX = mx;
		mouseY = my;
		width = w;
		height = h;
		long now = System.nanoTime();
		delta = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1e9f);
		lastFrame = now;
		blocked = open != null;
		openedNow = false;
		tooltip = null;
		focusDrawn = false;
		hits = new LinkedHashMap<>();
		clips.clear();
	}

	public void end() {
		blocked = false;

		if (open != null && !openedNow) {
			Open current = open;
			g.nextStratum();
			Shapes.panel(g, current.area.x, current.area.y, current.area.w, current.area.h, 5, Theme.SECONDARY, Theme.BORDER);
			current.popup.draw(this, current.area);

			if (pressed && !current.area.has(mouseX, mouseY) && open == current) {
				open = null;
			}
		}

		if (tooltip != null) {
			drawTooltip();
		}

		if (focus != null && (!focusDrawn || pressed && dragging == null && !focus.equals(pressedField))) {
			blur(true);
		}

		if (!held) {
			dragging = null;
		}

		pressedField = null;
		pressed = false;
		pressedRight = false;
		pressedMiddle = false;
		scroll = 0;
		lastHits = hits;
	}

	private String pressedField;

	public void press() {
		pressed = true;
		held = true;
	}

	public void pressRight() {
		pressedRight = true;
	}

	public void pressMiddle() {
		pressedMiddle = true;
	}

	public void release() {
		held = false;
	}

	public void scroll(double amount) {
		scroll += amount;
	}

	/** Where a label was drawn in the last frame, so tests can click like a player would. */
	public Rect find(String label) {
		return lastHits.get(label);
	}

	private void hit(String label, int x, int y, int w, int h) {
		if (clips.isEmpty() || clips.getLast().has(x + w / 2.0, y + h / 2.0)) {
			hits.putIfAbsent(label, new Rect(x, y, w, h));
		}
	}

	/** Names an area for tests. */
	public void mark(String label, int x, int y, int w, int h) {
		hit(label, x, y, w, h);
	}

	// Input helpers

	public boolean hover(int x, int y, int w, int h) {
		return !blocked && dragging == null && mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h
				&& (clips.isEmpty() || clips.getLast().has(mouseX, mouseY));
	}

	public boolean clicked(int x, int y, int w, int h) {
		return pressed && hover(x, y, w, h);
	}

	public boolean rightClicked(int x, int y, int w, int h) {
		return pressedRight && hover(x, y, w, h);
	}

	public boolean middleClicked(int x, int y, int w, int h) {
		return pressedMiddle && hover(x, y, w, h);
	}

	/** Whether the area with this ID is being dragged. */
	public boolean drag(String id, int x, int y, int w, int h) {
		if (clicked(x, y, w, h)) {
			dragging = id;
		}

		return held && id.equals(dragging);
	}

	public boolean isDragging() {
		return dragging != null;
	}

	public void tip(int x, int y, int w, int h, String text) {
		if (hover(x, y, w, h) && !text.isEmpty()) {
			tooltip = text;
		}
	}

	public float ease(String id, boolean on) {
		float target = on ? 1 : 0;
		float value = motion.getOrDefault(id, target);
		value = animations ? value + (target - value) * Math.min(1, delta * 14) : target;
		value = Math.abs(target - value) < 0.01f ? target : value;
		motion.put(id, value);
		return value;
	}

	// Drawing helpers

	public void text(String text, int x, int y, int color) {
		g.text(font, text, x, y, color, false);
	}

	/** Shortens the text when it does not fit. */
	public void text(String text, int x, int y, int maxWidth, int color) {
		if (font.width(text) > maxWidth) {
			text(font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("..."))) + "...", x, y, color);
			tip(x, y - 1, maxWidth, 10, text);
		} else {
			text(text, x, y, color);
		}
	}

	public void centered(String text, int x, int y, int w, int color) {
		int textWidth = Math.min(w, font.width(text));
		text(text, x + (w - textWidth) / 2, y, w, color);
	}

	/** Draws text over several lines. @return the height used */
	public int paragraph(String text, int x, int y, int w, int color) {
		int row = 0;

		for (String line : wrap(text, w)) {
			text(line, x, y + row * 10, color);
			row++;
		}

		return row * 10;
	}

	/** The height that {@link #paragraph} would use. */
	public int height(String text, int w) {
		return wrap(text, w).size() * 10;
	}

	private List<String> wrap(String text, int w) {
		List<String> lines = new ArrayList<>();
		String line = "";

		for (String word : text.split(" ")) {
			String longer = line.isEmpty() ? word : line + " " + word;

			if (font.width(longer) > w && !line.isEmpty()) {
				lines.add(line);
				line = word;
			} else {
				line = longer;
			}
		}

		lines.add(line);
		return lines;
	}

	public void big(String text, int x, int y, float scale, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.text(font, text, 0, 0, color, false);
		g.pose().popMatrix();
	}

	public void card(int x, int y, int w, int h) {
		Shapes.roundRect(g, x, y, w, h, 5, Theme.PANEL);
	}

	public void item(ItemStack stack, int x, int y, float scale) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.fakeItem(stack, 0, 0);
		g.pose().popMatrix();
	}

	public void clip(int x, int y, int w, int h) {
		g.enableScissor(x, y, x + w, y + h);
		Rect next = new Rect(x, y, w, h);

		if (!clips.isEmpty()) {
			Rect old = clips.getLast();
			int left = Math.max(x, old.x);
			int top = Math.max(y, old.y);
			next = new Rect(left, top, Math.min(x + w, old.x + old.w) - left, Math.min(y + h, old.y + old.h) - top);
		}

		clips.addLast(next);
	}

	public void unclip() {
		clips.removeLast();
		g.disableScissor();
	}

	/** Whether a row can be seen; hidden rows do not need to be drawn. */
	public boolean visible(int y, int h) {
		return clips.isEmpty() || y + h > clips.getLast().y && y < clips.getLast().y + clips.getLast().h;
	}

	/** Scroll offset of an area for this frame. Call before drawing its contents. */
	public int scrollArea(String id, int x, int y, int w, int h, int contentHeight) {
		double max = Math.max(0, contentHeight - h);
		double value = scrolls.getOrDefault(id, 0d);

		if (hover(x, y, w, h) && scroll != 0) {
			value -= scroll * 24;
			scroll = 0;
		}

		if (max > 0) {
			int bar = Math.max(16, (int) (h * (double) h / contentHeight));
			int barX = x + w - 4;

			if (drag(id + "/bar", barX - 2, y, 6, h)) {
				value = max * (mouseY - y - bar / 2.0) / Math.max(1, h - bar);
			}

			value = Math.max(0, Math.min(max, value));
			int barY = y + (int) ((h - bar) * value / max);
			Shapes.roundRect(g, barX, barY, 3, bar, 1, (id + "/bar").equals(dragging) ? Theme.ACCENT : Theme.SCROLL);
		} else {
			value = 0;
		}

		scrolls.put(id, value);
		return (int) value;
	}

	public double scrolled(String id) {
		return scrolls.getOrDefault(id, 0d);
	}

	public void scrollTo(String id, double value) {
		scrolls.put(id, value);
	}

	private void drawTooltip() {
		List<String> lines = wrap(tooltip, 190);
		int w = lines.stream().mapToInt(font::width).max().orElse(0) + 10;
		int h = lines.size() * 10 + 8;
		int x = Math.max(2, Math.min(width - w - 2, mouseX + 10));
		int y = mouseY + 12 + h > height ? mouseY - h - 4 : mouseY + 12;
		g.nextStratum();
		Shapes.panel(g, x, y, w, h, 4, Theme.FIELD, Theme.BORDER);

		for (int i = 0; i < lines.size(); i++) {
			text(lines.get(i), x + 5, y + 5 + i * 10, Theme.TEXT);
		}
	}

	// Controls

	public boolean button(String label, int x, int y, int w, int h) {
		return button(label, x, y, w, h, false, "");
	}

	/** @param primary highlighted, for the most important action or the selected choice */
	public boolean button(String label, int x, int y, int w, int h, boolean primary, String tip) {
		boolean over = hover(x, y, w, h);
		float t = ease("b/" + label + x + "/" + w, over);
		int fill = primary ? Colors.mix(Theme.ACCENT_2, Theme.ACCENT, t) : Colors.mix(Theme.CONTROL, Colors.mix(Theme.CONTROL, 0xFFFFFFFF, 0.1f), t);
		Shapes.roundRect(g, x, y, w, h, 4, fill);
		centered(label, x + 3, y + (h - 8) / 2, w - 6, primary ? 0xFF17171D : Theme.TEXT);
		tip(x, y, w, h, tip);
		hit(label, x, y, w, h);
		return clicked(x, y, w, h);
	}

	/** A symbol without a background. */
	/** Symbols that are too small in the font of the game. */
	private static final Map<String, String[]> ICONS = Map.of(
			"\u21B6", new String[] {"..#......", ".##......", "#######..", ".##....#.", "..#.....#", "........#", ".......#.", "...####.."},
			"\u21B7", new String[] {"......#..", "......##.", "..#######", ".#....##.", "#.....#..", "#........", ".#.......", "..####..."},
			"\u21BB", new String[] {"..####..#", ".#....#.#", "#......##", "#.....###", "#........", "#.......#", ".#.....#.", "..#####.."},
			"\u21BA", new String[] {"#..####..", "#.#....#.", "##......#", "###.....#", "........#", "#.......#", ".#.....#.", "..#####.."},
			"\u25E8", new String[] {"#########", "#....####", "#....####", "#....####", "#....####", "#....####", "#########"},
			"\u2605", new String[] {"....#....", "...###...", "...###...", "#########", ".#######.", "..#####..", "..#####..", ".###.###.", ".#.....#."});

	public boolean icon(String symbol, String name, int x, int y, int size, int color) {
		boolean over = hover(x, y, size, size);

		if (over) {
			Shapes.roundRect(g, x, y, size, size, 3, Theme.CONTROL);
		}

		String[] rows = ICONS.get(symbol);

		if (rows == null) {
			text(symbol, x + (size - font.width(symbol) + 1) / 2, y + (size - 8) / 2, over ? Theme.TEXT : color);
		} else {
			Shapes.pixels(g, rows, x + (size - rows[0].length()) / 2, y + (size - rows.length) / 2, over ? Theme.TEXT : color);
		}

		tip(x, y, size, size, name);
		hit(name, x, y, size, size);
		return clicked(x, y, size, size);
	}

	public boolean toggle(String label, boolean on, int x, int y) {
		return toggle(label, label, on, x, y);
	}

	/** @param id must be different for every switch on the page, because it remembers how far the switch has moved */
	public boolean toggle(String label, String id, boolean on, int x, int y) {
		float t = ease("t/" + id, on);
		Shapes.roundRect(g, x, y, 24, 12, 6, Colors.mix(Theme.BORDER, Theme.ACCENT_2, t));
		Shapes.roundRect(g, x + 2 + Math.round(12 * t), y + 2, 8, 8, 4, on ? 0xFFFFFFFF : 0xFFB8B8C6);
		hit(label, x, y, 24, 12);
		return clicked(x, y, 24, 12);
	}

	private static final String[] CHECK = {".......##", "......##.", "##...##..", ".##.##...", "..###....", "...#....."};

	/** Only draws the box, so that the whole row around it can be clicked. */
	public void checkbox(boolean on, int x, int y) {
		Shapes.panel(g, x, y, 14, 14, 4, on ? Theme.ACCENT_2 : Theme.FIELD, on ? Theme.ACCENT_2 : Theme.FAINT);

		if (on) {
			Shapes.pixels(g, CHECK, x + 2, y + 4, 0xFF17171D);
		}
	}

	/** @return the new value, or NaN when it did not change */
	public double slider(String id, double value, double min, double max, double step, int x, int y, int w) {
		boolean active = drag("s/" + id, x - 2, y, w + 4, 12);
		double shown = value;
		double result = Double.NaN;

		if (active) {
			double raw = min + (max - min) * Math.max(0, Math.min(1, (mouseX - x) / (double) w));
			shown = Math.max(min, Math.min(max, Math.round(raw / step) * step));
			result = shown != value ? shown : Double.NaN;
		}

		int filled = (int) Math.round(w * Math.max(0, Math.min(1, (shown - min) / (max - min))));
		Shapes.roundRect(g, x, y + 4, w, 4, 2, Theme.BORDER);
		Shapes.roundRect(g, x, y + 4, filled, 4, 2, Theme.ACCENT_2);
		Shapes.roundRect(g, x + filled - 4, y + 2, 8, 8, 4, active || hover(x - 2, y, w + 4, 12) ? Theme.ACCENT : 0xFFE6E6F0);
		hit(id, x, y, w, 12);
		return result;
	}

	/**
	 * A text field. {@code done} receives the text when the player presses Enter or clicks elsewhere; with
	 * {@code live} it is called for every change.
	 */
	public void field(String id, String value, String placeholder, int x, int y, int w, int h, boolean live, Consumer<String> done) {
		field(id, value, placeholder, x, y, w, h, live, !live, done);
	}

	/** @param select select the old text at the first click, so that typing replaces it */
	public void field(String id, String value, String placeholder, int x, int y, int w, int h, boolean live, boolean select, Consumer<String> done) {
		boolean active = id.equals(focus);

		if (clicked(x, y, w, h)) {
			if (!active) {
				blur(true);
				focus = id;
				edit = value;
				caret = edit.length();
				selectAll = select && !edit.isEmpty();
				active = true;
			}

			pressedField = id;
		}

		if (active) {
			focusDrawn = true;
			commit = done;
			liveField = live;
		}

		Shapes.panel(g, x, y, w, h, 4, Theme.FIELD, active ? Theme.ACCENT_2 : hover(x, y, w, h) ? Theme.FAINT : Theme.BORDER);
		String shown = active ? edit : value;
		int inner = w - 10;
		int textY = y + (h - 8) / 2;
		hit(id, x, y, w, h);

		if (shown.isEmpty() && !active) {
			text(placeholder, x + 5, textY, inner, Theme.FAINT);
			return;
		}

		if (!active) {
			text(shown, x + 5, textY, inner, Theme.TEXT);
			return;
		}

		int before = font.width(edit.substring(0, caret));
		int shift = Math.max(0, before - inner + 2);
		clip(x + 4, y + 1, w - 8, h - 2);

		if (selectAll) {
			g.fill(x + 5 - shift, textY - 1, x + 5 - shift + font.width(edit), textY + 9, 0xFF5A4A8A);
		}

		text(edit, x + 5 - shift, textY, Theme.TEXT);

		if (System.currentTimeMillis() / 500 % 2 == 0) {
			g.fill(x + 5 - shift + before, textY - 1, x + 6 - shift + before, textY + 9, Theme.ACCENT);
		}

		unclip();
	}

	private boolean liveField;

	public boolean typing() {
		return focus != null;
	}

	private void blur(boolean apply) {
		Consumer<String> done = commit;
		String text = edit;
		boolean wasActive = focus != null;
		focus = null;
		commit = null;

		if (apply && wasActive && done != null && !liveField) {
			done.accept(text);
		}
	}

	public void type(String text) {
		if (focus != null) {
			if (selectAll) {
				edit = "";
				caret = 0;
			}

			selectAll = false;
			String clean = text.replaceAll("[\\p{Cntrl}\u00A7]", "");
			edit = edit.substring(0, caret) + clean + edit.substring(caret);
			caret += clean.length();
			changed();
		}
	}

	private void changed() {
		if (liveField && commit != null) {
			commit.accept(edit);
		}
	}

	/** @return whether the key was used */
	public boolean key(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ESCAPE && (focus != null || open != null)) {
			if (focus != null) {
				blur(false);
			} else {
				open = null;
			}

			return true;
		}

		if (focus == null) {
			return false;
		}

		var keyboard = Minecraft.getInstance().keyboardHandler;

		if (event.isSelectAll()) {
			selectAll = true;
		} else if (event.isCopy() || event.isCut()) {
			keyboard.setClipboard(edit);

			if (event.isCut()) {
				edit = "";
				caret = 0;
				changed();
			}
		} else if (event.isPaste()) {
			type(keyboard.getClipboard());
		} else {
			switch (event.key()) {
				case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_TAB -> blur(true);
				case GLFW.GLFW_KEY_BACKSPACE, GLFW.GLFW_KEY_DELETE -> {
					boolean back = event.key() == GLFW.GLFW_KEY_BACKSPACE;

					if (selectAll) {
						edit = "";
						caret = 0;
					} else if (back && caret > 0) {
						caret--;
						edit = edit.substring(0, caret) + edit.substring(caret + 1);
					} else if (!back && caret < edit.length()) {
						edit = edit.substring(0, caret) + edit.substring(caret + 1);
					}

					changed();
				}
				case GLFW.GLFW_KEY_LEFT -> caret = selectAll ? 0 : Math.max(0, caret - 1);
				case GLFW.GLFW_KEY_RIGHT -> caret = Math.min(edit.length(), caret + 1);
				case GLFW.GLFW_KEY_HOME -> caret = 0;
				case GLFW.GLFW_KEY_END -> caret = edit.length();
				default -> {
					return true;
				}
			}

			selectAll = false;
		}

		return true;
	}

	public void dropdown(String id, String value, List<String> choices, int x, int y, int w, int h, Consumer<String> choose) {
		boolean over = hover(x, y, w, h);
		Shapes.panel(g, x, y, w, h, 4, over ? Theme.FIELD_HOVER : Theme.FIELD, over ? Theme.FAINT : Theme.BORDER);
		text(value, x + 5, y + (h - 8) / 2, w - 18, Theme.TEXT);
		text("\u25BE", x + w - 11, y + (h - 8) / 2, Theme.MUTED);
		hit(id, x, y, w, h);

		if (clicked(x, y, w, h)) {
			choose(x, y + h + 1, Math.max(w, 90), choices, value, choose);
		}
	}

	/** Opens a list of choices. Long lists can be searched. */
	public void choose(int x, int y, int w, List<String> choices, String current, Consumer<String> choose) {
		boolean search = choices.size() > 12;
		// Tall enough for every category at once, when the window allows it.
		int listHeight = Math.min(choices.size() * 14, Math.max(154, Math.min(266, height - 60)));
		String[] query = {""};
		popup(x, y, w, listHeight + 6 + (search ? 18 : 0), (ui, area) -> {
			int top = area.y + 3;

			if (search) {
				ui.field("popup search", query[0], "Search", area.x + 3, top, area.w - 6, 15, true, t -> query[0] = t);
				top += 18;
			}

			List<String> shown = choices.stream().filter(c -> c.toLowerCase(Locale.ROOT).contains(query[0].toLowerCase(Locale.ROOT))).toList();
			int offset = ui.scrollArea("popup", area.x, top, area.w, listHeight, shown.size() * 14);
			ui.clip(area.x + 2, top, area.w - 4, listHeight);

			for (int i = 0; i < shown.size(); i++) {
				int rowY = top + i * 14 - offset;
				String choice = shown.get(i);

				if (!ui.visible(rowY, 14)) {
					continue;
				}

				if (ui.hover(area.x + 3, rowY, area.w - 10, 14)) {
					Shapes.roundRect(ui.g, area.x + 3, rowY, area.w - 10, 14, 3, Theme.HOVER);
				}

				ui.text(choice, area.x + 7, rowY + 3, area.w - 18, choice.equals(current) ? Theme.ACCENT : Theme.TEXT);
				ui.hit("choice " + choice, area.x + 3, rowY, area.w - 10, 14);

				if (ui.clicked(area.x + 3, rowY, area.w - 10, 14)) {
					ui.closePopup();
					choose.accept(choice);
				}
			}

			ui.unclip();
		});
	}

	/** Opens a popup near a point, moved so that it stays on the screen. */
	public void popup(int x, int y, int w, int h, Popup popup) {
		blur(true);
		scrolls.remove("popup");
		open = new Open(new Rect(Math.max(4, Math.min(width - w - 4, x)), Math.max(4, Math.min(height - h - 4, y)), w, h), popup);
		openedNow = true;
	}

	public void closePopup() {
		blur(true);
		open = null;
	}

	/** Asks before something that cannot be taken back. */
	public void confirm(String question, String yes, Runnable action) {
		popup(width / 2 - 110, height / 2 - 40, 220, 78, (ui, area) -> {
			ui.paragraph(question, area.x + 10, area.y + 10, area.w - 20, Theme.TEXT);

			if (ui.button("Cancel", area.x + 10, area.y + area.h - 26, 95, 18)) {
				ui.closePopup();
			}

			if (ui.button(yes, area.x + area.w - 105, area.y + area.h - 26, 95, 18, true, "")) {
				ui.closePopup();
				action.run();
			}
		});
	}
}
