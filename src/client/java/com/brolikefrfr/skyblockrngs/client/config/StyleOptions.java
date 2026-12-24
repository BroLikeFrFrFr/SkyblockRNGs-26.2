package com.brolikefrfr.skyblockrngs.client.config;

import java.util.List;

/** Every property of the reveal animation. Presets, category styles and item overrides hold these values. */
public final class StyleOptions {
	public static final String PLACEHOLDERS = "{item} {item_id} {rarity} {drop} {category} {price} {price_full} {quantity} {magic_find} {chance} {odds} "
			+ "{player} {source} {lootshare} {meter} {dye} {time} {date} {total_drops} {item_count}";
	public static final List<String> EASINGS = List.of("Linear", "Ease in", "Ease out", "Ease in out", "Cubic in", "Cubic out", "Cubic in out",
			"Quartic out", "Quintic out", "Back in", "Back out", "Elastic out", "Bounce out", "Sine in out", "Exponential in", "Exponential out");
	public static final List<String> DIRECTIONS = List.of("None", "Below", "Above", "Left", "Right", "Random");
	public static final List<String> COLOR_SOURCES = List.of("Auto", "Item rarity", "Drop rarity", "Dye", "Fixed", "Rainbow");
	public static final List<String> PARTICLE_STYLES = List.of("Sparkles", "Stars", "Diamonds", "Small squares", "Confetti", "Magical dust",
			"Soft light", "Circular burst", "Floating hearts");
	public static final List<String> BACKGROUNDS = List.of("None", "Soft shadow", "Rounded rectangle", "Gradient", "Vignette");

	public static final OptionSet SET = new OptionSet();
	private static final List<String> CUSTOM_ONLY = List.of("Scale", "Rotation", "Movement", "Opacity", "Easing");
	private static final String COLOR_TIP = "Auto uses the dye colour for dyes and the item's SkyBlock rarity colour for everything else.";

	// Animation
	public static final String TOTEM = "Totem of Undying";
	public static final Option MOTION = SET.at("Animation", "Motion").choice("motion.type", "Movement", TOTEM, List.of(TOTEM, "Custom"),
			"Totem of Undying moves exactly like the game's own Totem. Custom shows options for size, rotation, movement and easing.");

	public static final Option APPEAR = timing().num("time.appear", "Appear (ms)", 600, 20, 5000, 10, "Time to grow in.");
	public static final Option IMPACT = SET.num("time.impact", "Impact (ms)", 300, 0, 5000, 10, "Time to settle at full size.");
	public static final Option DISPLAY = SET.num("time.display", "Display (ms)", 1500, 0, 20000, 50, "Time the item stays.");
	public static final Option DISAPPEAR = SET.num("time.disappear", "Disappear (ms)", 600, 20, 5000, 10, "Time to leave.");
	public static final Option SOUND_AT = SET.num("time.sound", "Sound at (ms)", 150, 0, 10000, 10, "When the sound plays.");
	public static final Option PARTICLES_AT = SET.num("time.particles", "Particles at (ms)", 550, 0, 10000, 10, "When the burst happens.");
	public static final Option TEXT_AT = SET.num("time.text", "Text at (ms)", 750, 0, 10000, 10, "When text starts to appear.");

	public static final Option ITEM_SIZE = SET.at("Animation", "Scale").num("scale.size", "Item size", 125, 10, 320, 1, "Size at rest. The screen is 360 units high.");
	public static final Option SCALE_START = SET.num("scale.start", "Starting scale", 0.05, 0, 4, 0.01, "Size when it first appears.");
	public static final Option SCALE_OVER = SET.num("scale.overshoot", "Overshoot", 1.15, 0.1, 4, 0.01, "Largest size, reached at impact.");
	public static final Option SCALE_REST = SET.num("scale.rest", "Resting scale", 1, 0.1, 4, 0.01, "Size while displayed.");
	public static final Option SCALE_END = SET.num("scale.end", "Final scale", 0.15, 0, 4, 0.01, "Size when it is gone.");
	public static final Option BOUNCE = SET.num("scale.bounce", "Bounce", 0.04, 0, 0.6, 0.01, "Strength of the bounce after impact.");
	public static final Option BOUNCES = SET.num("scale.bounces", "Bounce count", 2, 0, 8, 1, "Number of bounces.");

	public static final Option ROT_X = SET.at("Animation", "Rotation").num("rotate.start_x", "Start pitch", -25, -720, 720, 1, "Degrees, up and down.");
	public static final Option ROT_Y = SET.num("rotate.start_y", "Start turn", -540, -2160, 2160, 5, "Degrees around the vertical axis. This is the Totem spin.");
	public static final Option ROT_Z = SET.num("rotate.start_z", "Start roll", 12, -720, 720, 1, "Degrees, tilting sideways.");
	public static final Option ROT_END = SET.num("rotate.exit", "Turn while leaving", 200, -1440, 1440, 5, "Degrees turned while disappearing.");
	public static final Option SPIN = SET.num("rotate.spin", "Continuous turn", 0, -720, 720, 5, "Degrees per second while displayed.");
	public static final Option SWAY = SET.num("rotate.sway", "Sway", 16, 0, 90, 1, "Gentle turning left and right, in degrees.");
	public static final Option SWAY_TIME = SET.num("rotate.sway_time", "Sway time (ms)", 3000, 300, 20000, 50, "Length of one sway.");
	public static final Option TILT = SET.num("rotate.tilt", "Totem wobble", 6, 0, 45, 1, "The wobble of a Totem of Undying, in degrees.");
	public static final Option REST_X = SET.advanced().num("rotate.rest_x", "Resting pitch", 0, -180, 180, 1, "Angle while displayed.");
	public static final Option REST_Y = SET.num("rotate.rest_y", "Resting turn", 0, -180, 180, 1, "Angle while displayed.");
	public static final Option REST_Z = SET.num("rotate.rest_z", "Resting roll", 0, -180, 180, 1, "Angle while displayed.");

	public static final Option ENTER_FROM = SET.at("Animation", "Movement").choice("move.enter_from", "Enter from", "Below", DIRECTIONS, "Where the item comes from.");
	public static final Option ENTER_DISTANCE = SET.num("move.enter_distance", "Enter distance", 45, 0, 500, 5, "How far it travels in.");
	public static final Option EXIT_TO = SET.choice("move.exit_to", "Leave towards", "None", DIRECTIONS, "Where the item goes.");
	public static final Option EXIT_DISTANCE = SET.num("move.exit_distance", "Leave distance", 60, 0, 500, 5, "How far it travels out.");
	public static final Option FLOAT = SET.num("move.float", "Float height", 4, 0, 60, 0.5, "Gentle movement up and down.");
	public static final Option FLOAT_TIME = SET.num("move.float_time", "Float time (ms)", 2400, 300, 20000, 50, "Length of one float.");

	public static final Option FADE_START = SET.at("Animation", "Opacity").num("fade.start", "Starting opacity", 0, 0, 1, 0.05, "Opacity when it first appears.");
	public static final Option FADE_REST = SET.num("fade.rest", "Opacity", 1, 0, 1, 0.05, "Opacity while displayed.");
	public static final Option FADE_END = SET.num("fade.end", "Final opacity", 0, 0, 1, 0.05, "Opacity when it leaves.");

	public static final Option EASE_APPEAR = SET.at("Animation", "Easing").choice("ease.appear", "Appear", "Cubic out", EASINGS, "Curve of the growth.");
	public static final Option EASE_ROTATE = SET.choice("ease.rotate", "Rotation", "Quartic out", EASINGS, "Curve of the opening spin.");
	public static final Option EASE_IMPACT = SET.choice("ease.impact", "Impact", "Sine in out", EASINGS, "Curve of the settling.");
	public static final Option EASE_DISAPPEAR = SET.choice("ease.disappear", "Disappear", "Cubic in", EASINGS, "Curve of the exit.");

	public static final Option KEYFRAMES = SET.at("Animation", "Keyframes").advanced().toggle("keyframes.enabled", "Use keyframes", false,
			"Replaces the movement above with your own keyframes.");
	public static final Option KEYFRAME_DATA = SET.text("keyframes.data", "Keyframes", "", "Edited in the keyframe editor.");

	// Effects
	public static final Option GLOW = SET.at("Effects", "Glow").toggle("glow.enabled", "Glow", true, "A soft glow behind the item.");
	public static final Option GLOW_SOURCE = SET.choice("glow.source", "Glow colour from", "Auto", COLOR_SOURCES, COLOR_TIP);
	public static final Option GLOW_COLOR = SET.color("glow.color", "Glow colour", 0xFFE79BFF, "Used when the colour source is Fixed.");
	public static final Option GLOW_INTENSITY = SET.num("glow.intensity", "Glow strength", 0.75, 0, 1, 0.05, "How visible the glow is.");
	public static final Option GLOW_RADIUS = SET.num("glow.radius", "Glow size", 1.9, 0.5, 6, 0.1, "Size compared with the item.");
	public static final Option GLOW_PULSE = SET.num("glow.pulse", "Glow pulse", 0.12, 0, 1, 0.02, "How much the glow breathes.");
	public static final Option GLOW_PULSE_TIME = SET.num("glow.pulse_time", "Pulse time (ms)", 1400, 200, 10000, 50, "Length of one pulse.");

	public static final Option RAYS = SET.at("Effects", "Light rays").toggle("rays.enabled", "Light rays", true, "Slowly turning rays in the rarity colour.");
	public static final Option RAY_COUNT = SET.num("rays.count", "Rays", 10, 2, 32, 1, "Number of rays.");
	public static final Option RAY_OPACITY = SET.num("rays.opacity", "Ray strength", 0.3, 0, 1, 0.05, "How visible the rays are.");
	public static final Option RAY_LENGTH = SET.num("rays.length", "Ray length", 1.5, 0.5, 5, 0.1, "Length compared with the item.");
	public static final Option RAY_SPEED = SET.num("rays.speed", "Ray speed", 18, -180, 180, 1, "Degrees per second.");
	public static final Option RING = SET.toggle("ring.enabled", "Impact ring", true, "A ring that spreads out at impact.");

	public static final Option PARTICLES = SET.at("Effects", "Particles").toggle("particles.enabled", "Particles", true, "A burst of particles around the item.");
	public static final Option PARTICLE_STYLE = SET.choice("particles.style", "Style", "Sparkles", PARTICLE_STYLES, "Shape of the particles.");
	public static final Option PARTICLE_SOURCE = SET.choice("particles.source", "Particle colour from", "Auto", COLOR_SOURCES, COLOR_TIP);
	public static final Option PARTICLE_COLOR = SET.color("particles.color", "Particle colour", 0xFFE79BFF, "Used when the colour source is Fixed.");
	public static final Option PARTICLE_COUNT = SET.num("particles.count", "Burst amount", 36, 0, 300, 1, "Particles in the burst.");
	public static final Option PARTICLE_AMBIENT = SET.num("particles.ambient", "Ambient amount", 14, 0, 120, 1, "Particles that keep twinkling around the item.");
	public static final Option PARTICLE_SIZE = SET.num("particles.size", "Size", 9, 1, 60, 0.5, "Particle size.");
	public static final Option PARTICLE_LIFE = SET.num("particles.life", "Lifetime (ms)", 1100, 100, 8000, 50, "How long each one lives.");
	public static final Option PARTICLE_SPEED = SET.num("particles.speed", "Speed", 150, 0, 900, 5, "How fast they fly out.");
	public static final Option PARTICLE_SPREAD = SET.num("particles.spread", "Spread", 1, 0, 1, 0.05, "1 sends them in every direction, lower values mostly upwards.");
	public static final Option PARTICLE_GRAVITY = SET.num("particles.gravity", "Gravity", 40, -400, 800, 5, "Pull downwards. Negative values rise.");
	public static final Option PARTICLE_ROTATION = SET.num("particles.rotation", "Rotation", 120, 0, 1080, 5, "Degrees per second.");
	public static final Option PARTICLE_OPACITY = SET.num("particles.opacity", "Particle opacity", 1, 0, 1, 0.05, "How visible they are.");

	public static final Option BACKGROUND = SET.at("Effects", "Background").choice("background.style", "Background", "None", BACKGROUNDS,
			"Drawn behind everything. None keeps the game fully visible.");
	public static final Option BACKGROUND_COLOR = SET.color("background.color", "Background colour", 0xFF101014, "Colour of the background.");
	public static final Option BACKGROUND_OPACITY = SET.num("background.opacity", "Background opacity", 0.45, 0, 1, 0.05, "How visible the background is.");
	public static final Option BACKGROUND_ACCENT = SET.toggle("background.accent", "Coloured border", true, "Border in the item's colour.");
	public static final Option BACKGROUND_WIDTH = SET.num("background.width", "Background width", 220, 20, 640, 5, "Width of the background.");
	public static final Option BACKGROUND_HEIGHT = SET.num("background.height", "Background height", 210, 20, 360, 5, "Height of the background.");
	public static final Option DIM = SET.num("background.dim", "Darken screen", 0, 0, 0.8, 0.05, "Darkens the game. Off by default.");

	// Position
	public static final Option POS_X = SET.at("Appearance", "Position").num("layout.x", "Horizontal position", 0, -0.5, 0.5, 0.005, "0 is the centre of the screen.");
	public static final Option POS_Y = SET.num("layout.y", "Vertical position", -0.07, -0.5, 0.5, 0.005, "0 is the centre of the screen.");
	public static final Option GROUP_SCALE = SET.num("layout.scale", "Overall size", 1, 0.2, 3, 0.05, "Scales the item, text and effects together.");
	public static final Option GROUP_OPACITY = SET.num("layout.opacity", "Overall opacity", 1, 0.1, 1, 0.05, "Fades the whole reveal.");
	public static final Option ITEM_LOCKED = SET.toggle("layout.locked", "Lock item position", false, "Stops the HUD editor from moving it.");

	// Sound
	public static final Option SOUND = SET.at("Sounds", "Reveal sound").toggle("sound.enabled", "Play a sound", true, "Plays with the impact.");
	public static final Option SOUND_ID = SET.text("sound.id", "Sound", "minecraft:ui.toast.challenge_complete", "A game sound ID, or custom:file.ogg from the sounds folder.");
	public static final Option SOUND_VOLUME = SET.num("sound.volume", "Volume", 0.7, 0, 2, 0.05, "Above 1 only makes your own sounds louder. Multiplied by the master volume.");
	public static final Option SOUND_PITCH = SET.num("sound.pitch", "Pitch", 1, 0.5, 2, 0.05, "Higher is brighter.");
	public static final Option SOUND_VARIATION = SET.num("sound.variation", "Pitch variation", 0, 0, 0.5, 0.01, "Random change each time.");

	// Text
	public static final List<TextOptions> TEXTS = List.of(
			new TextOptions(SET, "rarity", "Drop title", true, "{drop}", -80, 1.6, "Drop rarity", 0xFFFFFFFF),
			new TextOptions(SET, "name", "Item name", true, "{item}", 92, 3.6, "Auto", 0xFFFFFFFF),
			new TextOptions(SET, "price", "Price", false, "{price} coins", 152, 1.2, "Fixed", 0xFFFFC66D),
			new TextOptions(SET, "magic_find", "Magic Find", true, "+{magic_find} Magic Find", 119, 1, "Fixed", 0xFF55FFFF),
			new TextOptions(SET, "chance", "Drop chance", true, "{chance} chance ({odds})", 131, 1.3, "Fixed", 0xFFFFE08A),
			new TextOptions(SET, "lootshare", "Loot share", true, "{lootshare}", 143, 1, "Fixed", 0xFF74E6A0),
			new TextOptions(SET, "source", "Source", false, "{source}", 163, 1, "Fixed", 0xFFA4A4B4),
			new TextOptions(SET, "secondary", "Secondary information", false, "{category} - drop number {item_count}", 173, 1, "Fixed", 0xFFA4A4B4),
			new TextOptions(SET, "custom", "Custom text", false, "Nice one, {player}!", -100, 1.4, "Gradient", 0xFFE79BFF));

	private StyleOptions() {
	}

	/** Whether {@code option} does anything with the chosen kind of movement. */
	public static boolean used(Option option, Values style) {
		return option == ITEM_SIZE || !option.page.equals("Animation") || !CUSTOM_ONLY.contains(option.section) || !style.str(MOTION).equals(TOTEM);
	}

	private static OptionSet timing() {
		return SET.at("Animation", "Timing");
	}

	public static TextOptions text(String key) {
		return TEXTS.stream().filter(t -> t.key.equals(key)).findFirst().orElseThrow();
	}
}
