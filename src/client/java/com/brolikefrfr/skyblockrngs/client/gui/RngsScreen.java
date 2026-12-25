package com.brolikefrfr.skyblockrngs.client.gui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.lwjgl.glfw.GLFW;

import com.brolikefrfr.skyblockrngs.client.animation.AnimationQueue;
import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.commands.RngsCommands;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.OptionSet;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.gui.components.OptionRow;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.gui.pages.HistoryPage;
import com.brolikefrfr.skyblockrngs.client.gui.pages.ItemsPage;
import com.brolikefrfr.skyblockrngs.client.gui.pages.OptionsPage;
import com.brolikefrfr.skyblockrngs.client.gui.pages.Page;
import com.brolikefrfr.skyblockrngs.client.gui.pages.PresetsPage;
import com.brolikefrfr.skyblockrngs.client.gui.pages.TestingPage;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The menu: a sidebar, the current page, and a live preview. */
public final class RngsScreen extends Screen {
	private static final int SIDEBAR = 112;
	private static final int UNDO_LIMIT = 100;

	private final Screen parent;
	public final Ui ui = new Ui();
	public final PreviewPane preview = new PreviewPane();
	private final List<Page> pages = List.of(new TestingPage(), new OptionsPage("General"), new OptionsPage("Animation Studio"), new OptionsPage("Appearance"),
			new OptionsPage("Text"), new OptionsPage("Effects"), new OptionsPage("Sounds"), new ItemsPage(), new OptionsPage("Filters"), new PresetsPage(),
			new HistoryPage(), new OptionsPage("Advanced"), new OptionsPage(Settings.MISC));
	private Page page = pages.getFirst();
	private Scope scope = Scope.GLOBAL;
	private String search = "";
	private String status = "";
	private int statusColor;
	private long statusUntil;

	private final Deque<Config.Snapshot> undo = new ArrayDeque<>();
	private final Deque<Config.Snapshot> redo = new ArrayDeque<>();
	private Config.Snapshot saved = Config.get().snapshot();
	private Config.Snapshot last = saved;
	private boolean dirty;
	private boolean unsaved;
	private float k = 1;
	private boolean fullscreen;
	private int virtualW;
	private int virtualH;

	public RngsScreen(Screen parent) {
		super(Component.literal("SkyblockRNGs"));
		this.parent = parent;
	}

	// State used by pages

	public Scope scope() {
		return scope;
	}

	public void edit(Scope next, String pageTitle) {
		scope = next;

		if (next.item() != null) {
			preview.show(next.item());
		} else if (next.category() != null) {
			preview.show(Registry.all().stream().filter(i -> i.category() == next.category()).findFirst().orElseThrow());
		}

		preview.refresh();
		open(pageTitle);
	}

	public void open(String pageTitle) {
		page = pages.stream().filter(p -> p.title().equals(pageTitle)).findFirst().orElseThrow();
		search = "";
	}

	public boolean fullscreen() {
		return fullscreen;
	}

	public String page() {
		return page.title();
	}

	/** Call after changing any setting. */
	public void changed() {
		dirty = true;
		unsaved = true;
		preview.refresh();
	}

	public void say(String text, int color) {
		status = text;
		statusColor = color;
		statusUntil = System.currentTimeMillis() + 4000;
	}

	/** Shows an error, or {@code success} when there is none. */
	public void result(String error, String success) {
		say(error != null ? error : success, error != null ? Theme.ERROR : Theme.SUCCESS);
	}

	/** Closes the menu and plays on the real screen. */
	public void playOnScreen(Drop drop, Values style) {
		if (leave()) {
			AnimationQueue.INSTANCE.preview(drop, style);
		}
	}

	public void playList(List<Drop> drops) {
		if (drops.isEmpty()) {
			say("There is nothing to preview here.", Theme.WARNING);
		} else if (leave()) {
			AnimationQueue.INSTANCE.tests.start(drops);
		}
	}

	private boolean leave() {
		save();
		minecraft.gui.setScreen(null);
		return true;
	}

	private void save() {
		boolean ok = Config.get().save();
		saved = Config.get().snapshot();
		unsaved = false;
		result(ok ? null : "The settings could not be saved.", "Saved.");
	}

	private void discard() {
		Config.get().restore(saved);
		undo.clear();
		redo.clear();
		last = Config.get().snapshot();
		unsaved = false;
		preview.refresh();
		say("Changes discarded.", Theme.MUTED);
	}

	private void step(Deque<Config.Snapshot> from, Deque<Config.Snapshot> to) {
		if (!from.isEmpty()) {
			to.addLast(last);
			last = from.removeLast();
			Config.get().restore(last);
			unsaved = true;
			preview.refresh();
		}
	}

	private void remember() {
		// A slider that is still being dragged is one step.
		if (dirty && !ui.held) {
			undo.addLast(last);
			redo.clear();
			last = Config.get().snapshot();
			dirty = false;

			if (undo.size() > UNDO_LIMIT) {
				undo.removeFirst();
			}
		}
	}

	// Drawing

	/** Size of a menu pixel in real pixels: whole numbers keep the text sharp at every GUI scale. */
	static int pixelScale(int width, int height, String size) {
		int scale = Math.max(1, Math.min(width / 640, height / 360));
		scale = scale >= 3 ? scale - 1 : scale;
		return Math.max(1, size.equals("Small") ? scale - 1 : size.equals("Large") && width / (scale + 1) >= 560 && height / (scale + 1) >= 315 ? scale + 1 : scale);
	}

	/** The fullscreen preview shows the blurred view of the player, without the usual dark menu background. */
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		if (!fullscreen) {
			super.extractBackground(graphics, mouseX, mouseY, delta);
		} else if (minecraft.level == null) {
			graphics.fill(0, 0, width, height, 0xFF000000);
		} else {
			extractBlurredBackground(graphics);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		var window = minecraft.getWindow();
		Values settings = Config.get().settings;
		k = (float) pixelScale(window.getWidth(), window.getHeight(), settings.str(Settings.UI_SCALE)) / window.getGuiScale();
		virtualW = (int) (width / k);
		virtualH = (int) (height / k);
		ui.animations = settings.on(Settings.UI_ANIMATIONS);
		graphics.pose().pushMatrix();
		graphics.pose().scale(k, k);
		ui.begin(graphics, (int) (mouseX / k), (int) (mouseY / k), virtualW, virtualH);

		if (fullscreen) {
			drawFullscreen(graphics);
		} else {
			drawWindow(settings);
		}

		ui.end();
		graphics.pose().popMatrix();
		remember();
	}

	private void drawFullscreen(GuiGraphicsExtractor graphics) {
		preview.drawFullscreen(graphics, scope.resolved(), width, height);
		Shapes.roundRect(ui.g, 8, 8, 20, 20, 5, 0xA0101014);

		if (ui.icon("\u2715", "Exit fullscreen", 10, 10, 16, 0xFFFFFFFF)) {
			fullscreen = false;
		}

		int w = Math.min(260, virtualW - 16);
		int x = (virtualW - w) / 2;
		boolean world = minecraft.level != null;
		int h = world ? 64 : 48;
		int y = virtualH - h - 6;
		Shapes.roundRect(ui.g, x, y, w, h, 5, 0xE8101014);
		preview.controls(ui, x + 6, y + 4, w - 12);
		preview.scrubber(ui, x + 6, y + 23, w - 12);

		if (world) {
			Values settings = Config.get().settings;
			int blur = settings.integer(Settings.UI_BLUR);
			ui.text("Blur", x + 6, y + 50, Theme.MUTED);
			double next = ui.slider("Blur", blur, Settings.UI_BLUR.min, Settings.UI_BLUR.max, 1, x + 34, y + 48, w - 62);
			ui.text("" + blur, x + w - 20, y + 50, Theme.TEXT);

			if (!Double.isNaN(next)) {
				settings.set(Settings.UI_BLUR, next);
				changed();
			}
		}
	}

	private void drawWindow(Values settings) {
		int w = Math.min(1100, virtualW * (virtualW < 720 ? 96 : 88) / 100);
		int h = Math.min(680, virtualH * (virtualH < 420 ? 94 : 88) / 100);
		int x = (virtualW - w) / 2;
		int y = (virtualH - h) / 2;
		Shapes.window(ui.g, x, y, w, h, 8, Theme.BACKGROUND, Theme.BORDER);
		sidebar(settings, x, y, h);
		int cx = x + SIDEBAR + 8;
		int cw = w - SIDEBAR - 16;
		topBar(settings, cx, y + 7, cw);
		int top = y + 32;
		int bottom = y + h - 28;
		boolean showPreview = settings.on(Settings.UI_PREVIEW) && page.wantsPreview() && search.isBlank();

		if (showPreview) {
			int pw = Math.max(150, Math.min(260, cw * 36 / 100));
			previewPanel(cx + cw - pw, top, pw, bottom - top);
			cw -= pw + 8;
		}

		preview.everyLine(page.title().equals("Text"));
		String id = search.isBlank() ? page.title() : "search";
		int offset = ui.scrollArea(id, cx, top, cw, bottom - top, page.lastHeight);
		ui.clip(cx, top, cw, bottom - top);
		int inner = cw - 8;
		page.lastHeight = (search.isBlank() ? page.draw(this, ui, cx, top - offset, inner) : results(cx, top - offset, inner)) + 6;
		ui.unclip();
		bottomBar(cx, y + h - 23, w - SIDEBAR - 16);
	}

	private void sidebar(Values settings, int x, int y, int h) {
		// Only its left corners are round, so the right ones are cut off.
		ui.clip(x + 1, y + 1, SIDEBAR, h - 2);
		Shapes.roundRect(ui.g, x + 1, y + 1, SIDEBAR + 10, h - 2, 7, Theme.SECONDARY);
		ui.unclip();
		ui.item(ItemStacks.of(Registry.find("warden_heart")), x + 8, y + 9, 1);
		ui.text("SkyblockRNGs", x + 28, y + 9, SIDEBAR - 32, Theme.TEXT);
		ui.text("v" + RngsCommands.version().replaceFirst("\\+.*", ""), x + 28, y + 19, Theme.FAINT);
		int row = Math.min(20, (h - 56) / pages.size());

		for (int i = 0; i < pages.size(); i++) {
			Page p = pages.get(i);
			int rowY = y + 33 + i * row;
			boolean selected = p == page && search.isBlank();

			if (selected || ui.hover(x + 5, rowY, SIDEBAR - 10, row - 1)) {
				Shapes.roundRect(ui.g, x + 5, rowY, SIDEBAR - 10, row - 1, 4, selected ? Theme.SELECTED : Theme.HOVER);
			}

			if (selected) {
				Shapes.roundRect(ui.g, x + 5, rowY + 3, 2, row - 7, 1, Theme.ACCENT);
			}

			if (ui.clicked(x + 5, rowY, SIDEBAR - 10, row - 1)) {
				open(p.title());
			}

			ui.mark("page " + p.title(), x + 5, rowY, SIDEBAR - 10, row - 1);
			ui.text(p.title(), x + 13, rowY + (row - 9) / 2, selected ? Theme.ACCENT : Theme.MUTED);
		}

		boolean on = settings.on(Settings.ENABLED);
		Shapes.roundRect(ui.g, x + 10, y + h - 15, 6, 6, 3, on ? Theme.SUCCESS : Theme.ERROR);
		ui.text(on ? "Enabled" : "Disabled", x + 20, y + h - 16, Theme.MUTED);
	}

	private void topBar(Values settings, int x, int y, int w) {
		ui.big(search.isBlank() ? page.title() : "Search", x, y + 3, 1.3f, Theme.TEXT);
		int right = x + w - 16;

		if (ui.icon("\u2715", "Close", right, y + 1, 16, Theme.MUTED)) {
			onClose();
		}

		boolean shown = settings.on(Settings.UI_PREVIEW);

		if (ui.icon("\u25E8", shown ? "Hide the preview" : "Show the preview", right -= 18, y + 1, 16, shown ? Theme.ACCENT : Theme.MUTED)) {
			settings.set(Settings.UI_PREVIEW, !shown);
			changed();
		}

		if (ui.icon("\u21B7", "Redo", right -= 18, y + 1, 16, redo.isEmpty() ? Theme.FAINT : Theme.TEXT)) {
			step(redo, undo);
		}

		if (ui.icon("\u21B6", "Undo", right -= 18, y + 1, 16, undo.isEmpty() ? Theme.FAINT : Theme.TEXT)) {
			step(undo, redo);
		}

		int space = right - x - 130;
		int presetW = Math.min(90, space * 45 / 100);
		ui.dropdown("Active preset", Config.get().preset, Presets.names(), right -= presetW + 6, y, presetW, 18, this::usePreset);
		int searchW = Math.min(150, space - presetW - 12);
		ui.field("Search settings", search, "Search...", right - searchW - 6, y, searchW, 18, true, t -> search = t);
	}

	public void usePreset(String name) {
		Config config = Config.get();
		config.preset = name;
		config.style.clear();
		changed();
		say("Now using " + name + ".", Theme.SUCCESS);
	}

	private void bottomBar(int x, int y, int w) {
		if (ui.button("Reset page", x, y, 70, 17, false, "Puts everything on this page back to its preset or default value.")) {
			ui.confirm("Reset everything on the page " + page.title() + (page.usesScope() ? " for " + scope.name() : "") + "?", "Reset", () -> {
				options(page.title()).forEach(o -> (isStyle(o) ? scope.target() : Config.get().settings).unset(o));
				changed();
			});
		}

		if (System.currentTimeMillis() < statusUntil) {
			ui.text(status, x + 78, y + 5, w - 78 - 206, statusColor);
		} else if (unsaved) {
			ui.text("Unsaved changes", x + 78, y + 5, w - 78 - 206, Theme.WARNING);
		}

		int right = x + w;

		if (ui.button("Play", right - 54, y, 54, 17, false, "Saves, closes the menu and plays the reveal on the real screen.")) {
			playOnScreen(preview.drop(), scope.resolved().flatten());
		}

		if (ui.button("Save", right - 112, y, 54, 17, unsaved, "Keeps your changes.")) {
			save();
		}

		if (ui.button("Discard", right - 170, y, 54, 17, false, "Goes back to the last saved settings.") && unsaved) {
			ui.confirm("Discard all changes since the last save?", "Discard", this::discard);
		}
	}

	private void previewPanel(int x, int y, int w, int h) {
		ui.card(x, y, w, h);
		int boxH = Math.max(60, Math.min(h - 84, w * 11 / 10));
		preview.draw(ui.g, ui, scope.resolved(), x + 4, y + 4, w - 8, boxH, k);
		int cy = y + boxH + 9;
		preview.controls(ui, x + 6, cy, w - 12);

		if (ui.icon("\u26F6", "Fullscreen preview", x + w - 70, cy, 16, Theme.TEXT)) {
			fullscreen = true;
		}

		preview.scrubber(ui, x + 6, cy + 20, w - 12);
		List<String> names = Registry.all().stream().map(RngItem::id).toList();
		ui.dropdown("Preview item", preview.item().name(), names, x + 6, cy + 46, w - 12, 16, id -> preview.show(Registry.find(id)));
	}

	// Search

	private static boolean isStyle(Option option) {
		return StyleOptions.SET.byId(option.id) == option;
	}

	/** Every option of a page, from the mod settings first and then from the style. */
	public static List<Option> options(String page) {
		String name = page.equals("Animation Studio") ? "Animation" : page;
		return Stream.of(Settings.SET, StyleOptions.SET).map(OptionSet::all).flatMap(List::stream).filter(o -> o.page.equals(name)).toList();
	}

	public void row(Option option, int x, int y, int w) {
		if (isStyle(option)) {
			OptionRow.draw(ui, x, y, w, option, scope.target(), scope.resolved(), scope.source(option), this::changed);
		} else {
			Values settings = Config.get().settings;
			OptionRow.draw(ui, x, y, w, option, settings, settings, "", this::changed);
		}
	}

	private int results(int x, int y, int w) {
		String query = search.toLowerCase(Locale.ROOT).strip();
		int at = y;
		List<RngItem> items = Registry.all().stream().filter(i -> i.name().toLowerCase(Locale.ROOT).contains(query)).limit(6).toList();

		if (!items.isEmpty()) {
			ui.text("Items", x + 2, at + 2, Theme.ACCENT);
			at += 14;

			for (RngItem item : items) {
				ui.item(ItemStacks.of(item), x + 4, at + 1, 1);
				ui.text(item.name(), x + 26, at + 6, w - 110, 0xFF000000 | item.rarityColor());

				if (ui.button("Customise", x + w - 70, at + 1, 66, 16)) {
					edit(new Scope(null, item), "Items");
				}

				at += 20;
			}
		}

		String section = "";

		for (Option option : Stream.of(Settings.SET, StyleOptions.SET).map(OptionSet::all).flatMap(List::stream)
				.filter(o -> (o.label + " " + o.section + " " + o.tip).toLowerCase(Locale.ROOT).contains(query)).limit(40).toList()) {
			String title = option.page + " / " + option.section;

			if (!title.equals(section)) {
				ui.text(title, x + 2, at + 5, Theme.ACCENT);
				section = title;
				at += 17;
			}

			row(option, x, at, w);
			at += OptionRow.HEIGHT;
		}

		if (at == y) {
			ui.text("Nothing found for \"" + search + "\".", x + 4, at + 6, w, Theme.MUTED);
			at += 20;
		}

		return at - y;
	}

	// Input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			ui.press();
		}

		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			ui.release();
		}

		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		ui.scroll(scrollY);
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		ui.type(event.codepointAsString());
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (ui.key(event)) {
			return true;
		}

		if (fullscreen && event.key() == GLFW.GLFW_KEY_ESCAPE) {
			fullscreen = false;
			return true;
		}

		if (event.hasControlDownWithQuirk()) {
			if (event.key() == GLFW.GLFW_KEY_Z) {
				step(event.hasShiftDown() ? redo : undo, event.hasShiftDown() ? undo : redo);
				return true;
			} else if (event.key() == GLFW.GLFW_KEY_Y) {
				step(redo, undo);
				return true;
			} else if (event.key() == GLFW.GLFW_KEY_S) {
				save();
				return true;
			}
		}

		if (event.key() == GLFW.GLFW_KEY_SPACE) {
			preview.toggle();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		if (!unsaved) {
			minecraft.gui.setScreen(parent);
			return;
		}

		ui.popup(virtualW / 2 - 150, virtualH / 2 - 35, 300, 70, (u, area) -> {
			u.paragraph("Keep the changes you made?", area.x() + 10, area.y() + 10, area.w() - 20, Theme.TEXT);

			if (u.button("Keep editing", area.x() + 8, area.y() + 44, 84, 18)) {
				u.closePopup();
			}

			if (u.button("Discard changes", area.x() + 96, area.y() + 44, 100, 18)) {
				u.closePopup();
				discard();
				minecraft.gui.setScreen(parent);
			}

			if (u.button("Save and close", area.x() + 200, area.y() + 44, 92, 18, true, "")) {
				u.closePopup();
				save();
				minecraft.gui.setScreen(parent);
			}
		});
	}

	/** Position of a control in interface pixels, or null when it is not visible. For automated tests. */
	public double[] locate(String label) {
		Ui.Rect r = ui.find(label);
		return r == null ? null : new double[] {(r.x() + r.w() / 2.0) * k, (r.y() + r.h() / 2.0) * k};
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	public Minecraft client() {
		return minecraft;
	}
}
