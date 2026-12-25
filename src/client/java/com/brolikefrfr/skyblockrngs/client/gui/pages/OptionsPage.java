package com.brolikefrfr.skyblockrngs.client.gui.pages;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.detection.DropFilter;
import com.brolikefrfr.skyblockrngs.client.detection.Helmet;
import com.brolikefrfr.skyblockrngs.client.gui.HudEditorScreen;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Scope;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.gui.components.OptionRow;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.gui.editor.KeyframeEditor;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.Category;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.sound.Sounds;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

/** A page made from option definitions: sections that fold, with rarely needed options hidden at first. */
public final class OptionsPage extends Page {
	private static final Set<String> STYLE_PAGES = Set.of("Animation Studio", "Appearance", "Text", "Effects", "Sounds");
	private final String title;
	private final Map<String, List<Option>> sections;
	private final Set<String> folded = new HashSet<>();
	private final Set<String> advanced = new HashSet<>();
	private final KeyframeEditor keyframes = new KeyframeEditor();
	private String textSection = "Item name";

	public OptionsPage(String title) {
		this.title = title;
		sections = RngsScreen.options(title).stream().collect(Collectors.groupingBy(o -> o.section, LinkedHashMap::new, Collectors.toList()));
	}

	@Override
	public String title() {
		return title;
	}

	@Override
	public boolean usesScope() {
		return STYLE_PAGES.contains(title);
	}

	@Override
	public boolean wantsPreview() {
		return !title.equals(Settings.MISC);
	}

	@Override
	public int draw(RngsScreen screen, Ui ui, int x, int y, int w) {
		int at = y;

		if (usesScope()) {
			at += scopeBar(screen, ui, x, at, w);
		}

		at += header(screen, ui, x, at, w);

		for (Map.Entry<String, List<Option>> section : sections.entrySet()) {
			String name = section.getKey();

			if (title.equals("Text") && !name.equals(textSection) || name.equals("Keyframes") && !Config.get().settings.on(Settings.KEYFRAME_EDITOR)) {
				continue;
			}

			at += section(screen, ui, name, section.getValue(), x, at, w);
		}

		return at - y;
	}

	private int section(RngsScreen screen, Ui ui, String name, List<Option> all, int x, int y, int w) {
		List<Option> options = all.stream().filter(o -> StyleOptions.used(o, screen.scope().resolved())).toList();

		if (options.isEmpty()) {
			return 0;
		}

		boolean fold = folded.contains(name);
		boolean more = advanced.contains(name);
		List<Option> shown = fold ? List.of() : options.stream().filter(o -> (!o.advanced || more || name.equals("Keyframes")) && o != StyleOptions.KEYFRAME_DATA).toList();
		boolean hasMore = !fold && !name.equals("Keyframes") && options.stream().anyMatch(o -> o.advanced);
		int extra = name.equals("Keyframes") && !fold && screen.scope().resolved().on(StyleOptions.KEYFRAMES) ? KeyframeEditor.HEIGHT : 0;
		int status = name.equals(Settings.HELMET_SECTION) && !fold ? OptionRow.HEIGHT : 0;
		int height = 18 + status + shown.size() * OptionRow.HEIGHT + (hasMore ? 14 : 0) + extra + (fold ? 0 : 3);
		ui.card(x, y, w, height);
		ui.text((fold ? "\u25B8 " : "\u25BE ") + name, x + 6, y + 5, Theme.ACCENT);
		ui.mark("section " + name, x, y, w, 17);

		if (ui.clicked(x, y, w, 17)) {
			flip(folded, name);
		}

		int at = y + 18;

		if (status > 0) {
			boolean worn = Helmet.INSTANCE.worn();
			ui.text("Wearing it right now", x + 8, at + 6, w - 40, 0xFFD0D0DC);
			ui.tip(x, at, w, OptionRow.HEIGHT, "Ticks itself while the helmet is on your head.");
			Shapes.panel(ui.g, x + w - 38, at + 4, 12, 12, 3, Theme.FIELD, worn ? Theme.SUCCESS : Theme.BORDER);

			if (worn) {
				ui.centered("\u2714", x + w - 38, at + 6, 12, Theme.SUCCESS);
			}

			at += status;
		}

		for (Option option : shown) {
			screen.row(option, x + 2, at, w - 4);
			at += OptionRow.HEIGHT;
		}

		if (extra > 0) {
			keyframes.draw(screen, ui, x + 6, at, w - 12);
			at += extra;
		}

		if (hasMore) {
			boolean over = ui.hover(x + 4, at, w - 8, 13);
			ui.text(more ? "Fewer options" : "More options...", x + 8, at + 2, over ? Theme.TEXT : Theme.FAINT);
			ui.mark("more " + name, x + 4, at, w - 8, 13);

			if (ui.clicked(x + 4, at, w - 8, 13)) {
				flip(advanced, name);
			}
		}

		return height + 6;
	}

	private static void flip(Set<String> set, String name) {
		if (!set.remove(name)) {
			set.add(name);
		}
	}

	private int scopeBar(RngsScreen screen, Ui ui, int x, int y, int w) {
		Scope scope = screen.scope();
		boolean item = scope.item() != null;
		ui.text("Editing", x + 4, y + 5, Theme.MUTED);
		List<String> choices = new ArrayList<>(List.of("All drops"));
		Category.ALL.forEach(c -> choices.add(c.name()));

		if (item) {
			choices.add(1, scope.name());
		}

		ui.dropdown("Editing", scope.name(), choices, x + 46, y, Math.min(170, w - 70), 17, choice -> {
			if (!choice.equals(scope.name())) {
				Category category = Category.ALL.stream().filter(c -> c.name().equals(choice)).findFirst().orElse(null);
				screen.edit(category == null ? Scope.GLOBAL : new Scope(category, null), title);
			}
		});

		int count = scope.target().count();

		if (scope != Scope.GLOBAL && count > 0) {
			ui.text(count + " changed", x + 52 + Math.min(170, w - 70), y + 5, w - 58 - Math.min(170, w - 70), Theme.FAINT);
		}

		return 23;
	}

	private int header(RngsScreen screen, Ui ui, int x, int y, int w) {
		switch (title) {
			case "Text" -> {
				ui.text("Line", x + 4, y + 5, Theme.MUTED);
				ui.dropdown("Line", textSection, StyleOptions.TEXTS.stream().map(t -> t.title).toList(), x + 46, y, Math.min(170, w - 60), 17, v -> textSection = v);
				return 23;
			}
			case "Appearance", Settings.MISC -> {
				if (ui.button("Move things on the screen", x, y, Math.min(180, w), 18, true, "Opens the editor, where everything can be dragged. The same as /srng guis.")) {
					screen.client().gui.setScreen(new HudEditorScreen(screen, screen.scope()));
				}

				return 25;
			}
			case "Sounds" -> {
				if (ui.button("Read sounds folder", x, y, Math.min(120, w), 18, false, "Put .ogg files into config/skyblockrngs/sounds, then press this.")) {
					Sounds.refresh();
					screen.say(Sounds.custom().size() + " custom sounds found.", Theme.SUCCESS);
				}

				return 25;
			}
			case "Filters" -> {
				long on = Registry.all().stream().filter(i -> DropFilter.enabled(i, Config.get())).count();
				String text = on + " of " + Registry.all().size() + " drops get a reveal. Items you turn on or off yourself on the Items page always win over these rules.";
				return ui.paragraph(text, x + 4, y + 2, w - 8, Theme.MUTED) + 8;
			}
			case "Advanced" -> {
				return ui.paragraph(Prices.INSTANCE.status(), x + 4, y + 2, w - 8, Theme.MUTED) + 8;
			}
			default -> {
				return 0;
			}
		}
	}
}
