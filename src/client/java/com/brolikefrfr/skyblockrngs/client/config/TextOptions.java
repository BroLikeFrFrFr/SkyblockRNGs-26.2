package com.brolikefrfr.skyblockrngs.client.config;

import java.util.List;

/** The options of one line of text on the reveal. Every line can be styled and placed on its own. */
public final class TextOptions {
	public static final List<String> ANCHORS = List.of("Item", "Screen");
	public static final List<String> ALIGNMENTS = List.of("Center", "Left", "Right");
	public static final List<String> COLOR_MODES = List.of("Auto", "Drop rarity", "Fixed", "Gradient", "Rainbow", "Dye gradient");
	public static final List<String> ENTRANCES = List.of("Fade", "Pop", "Slide up", "Slide down", "Typewriter", "None");
	public static final List<String> EXITS = List.of("Fade", "Shrink", "Slide up", "None");

	public final String key;
	public final String title;
	public final Option enabled;
	public final Option template;
	public final Option anchor;
	public final Option x;
	public final Option y;
	public final Option size;
	public final Option align;
	public final Option colorMode;
	public final Option color;
	public final Option color2;
	public final Option colorSpeed;
	public final Option opacity;
	public final Option shadow;
	public final Option bold;
	public final Option outline;
	public final Option outlineColor;
	public final Option spacing;
	public final Option follow;
	public final Option entrance;
	public final Option exit;
	public final Option delay;
	public final Option duration;
	public final Option locked;

	TextOptions(OptionSet set, String key, String title, boolean on, String text, double posY, double textSize, String mode, int fixed) {
		this.key = key;
		this.title = title;
		String p = "text." + key + ".";
		set.at("Text", title);
		enabled = set.toggle(p + "enabled", "Show", on, "Show this line. Lines whose information is not known stay hidden.");
		template = set.text(p + "template", "Text", text, "Placeholders: " + StyleOptions.PLACEHOLDERS);
		size = set.num(p + "size", "Size", textSize, 0.5, 6, 0.1, "Text size.");
		colorMode = set.choice(p + "color_mode", "Colour from", mode, COLOR_MODES,
				"Auto uses the dye colour for dyes and the item's rarity colour for everything else.");
		color = set.color(p + "color", "Colour", fixed, "Used by Fixed and as the first gradient colour.");
		color2 = set.color(p + "color2", "Second colour", 0xFFE79BFF, "The second gradient colour.");
		colorSpeed = set.num(p + "color_speed", "Colour movement", 0, 0, 4, 0.1, "How fast gradients and rainbows move. 0 keeps them still.");
		bold = set.toggle(p + "bold", "Bold", false, "Draw in bold.");
		shadow = set.toggle(p + "shadow", "Shadow", true, "Draw a drop shadow.");
		outline = set.toggle(p + "outline", "Outline", false, "Draw an outline. Dark and very bright dye names get one automatically.");
		follow = set.toggle(p + "follow", "Move with the item", key.equals("rarity") || key.equals("name") || key.equals("custom"),
				"Grows and shrinks together with the item. Entrance, exit and timing are then not used.");
		set.advanced();
		outlineColor = set.color(p + "outline_color", "Outline colour", 0xFF000000, "Colour of the outline.");
		opacity = set.num(p + "opacity", "Opacity", 1, 0, 1, 0.05, "How visible the line is.");
		spacing = set.num(p + "spacing", "Letter spacing", 0, -1, 8, 0.5, "Extra space between letters.");
		align = set.choice(p + "align", "Alignment", "Center", ALIGNMENTS, "Which side stays in place.");
		entrance = set.choice(p + "entrance", "Entrance", "Fade", ENTRANCES, "How the line appears.");
		exit = set.choice(p + "exit", "Exit", "Fade", EXITS, "How the line leaves.");
		delay = set.num(p + "delay", "Extra delay (ms)", 0, 0, 5000, 10, "Added to the shared text delay.");
		duration = set.num(p + "duration", "Duration (ms)", 0, 0, 20000, 50, "0 keeps it until the item leaves.");
		anchor = set.choice(p + "anchor", "Position from", "Item", ANCHORS, "Item moves together with the item. Screen stays put.");
		x = set.num(p + "x", "X", 0, -400, 400, 1, "Distance from the anchor. The screen is 360 units high.");
		y = set.num(p + "y", "Y", posY, -300, 300, 1, "Distance from the anchor. The screen is 360 units high.");
		locked = set.toggle(p + "locked", "Lock position", false, "Stops the HUD editor from moving it.");
	}
}
