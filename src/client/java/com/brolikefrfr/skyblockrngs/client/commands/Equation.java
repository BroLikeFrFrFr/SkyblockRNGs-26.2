package com.brolikefrfr.skyblockrngs.client.commands;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Works out what is typed after {@code /calc}: + - * / ^ and brackets, percent, a few functions, and numbers the way
 * SkyBlock players write them, such as 1.5m or 20k.
 */
public final class Equation {
	/** Says what is wrong with an equation, in words for the player. */
	public static final class Mistake extends Exception {
		private static final long serialVersionUID = 1;

		Mistake(String message) {
			super(message);
		}
	}

	private final String text;
	private int at;
	/** Whether the part that was just read is only a percentage, so that 200 + 10% can be 220. */
	private boolean percent;

	private Equation(String text) {
		this.text = text;
	}

	public static double solve(String equation) throws Mistake {
		Equation e = new Equation(equation.toLowerCase(Locale.ROOT).replace('\u00D7', '*').replace('\u00B7', '*').replace('\u00F7', '/').replace('\u2212', '-'));
		double value = e.sum();

		if (e.peek() != 0) {
			throw e.unexpected();
		}

		if (!Double.isFinite(value)) {
			throw new Mistake(Double.isNaN(value) ? "This has no result." : "The result is too big.");
		}

		return value;
	}

	/** For example "1,234,567.5". Rounded to 15 digits, because a computer is not exact after that. */
	public static String format(double value) {
		BigDecimal rounded = new BigDecimal(value).round(new MathContext(15));
		double size = Math.abs(value);
		boolean plain = size == 0 || size >= 1e-6 && size < 1e18;
		return new DecimalFormat(plain ? "#,##0.####################" : "0.##############E0", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(rounded);
	}

	private double sum() throws Mistake {
		double value = product();

		while (true) {
			boolean minus = peek() == '-';

			if (!minus && peek() != '+') {
				return value;
			}

			at++;
			double next = product();
			next = percent ? value * next : next;
			value = minus ? value - next : value + next;
			percent = false;
		}
	}

	private double product() throws Mistake {
		double value = signed();

		while (true) {
			char c = peek();

			if (c == '*' || c == 'x') {
				at++;
				value *= signed();
			} else if (c == 'o' && text.startsWith("of", at)) {
				at += 2;
				value *= signed();
			} else if (c == '/' || c == '%') {
				at++;
				double by = signed();

				if (by == 0) {
					throw new Mistake("You cannot divide by zero.");
				}

				value = c == '/' ? value / by : value % by;
			} else if (startsValue(c)) {
				// 2(3 + 4) and 2 pi
				value *= signed();
			} else {
				return value;
			}

			percent = false;
		}
	}

	private double signed() throws Mistake {
		char c = peek();

		if (c == '-' || c == '+') {
			at++;
			double value = signed();
			return c == '-' ? -value : value;
		}

		return power();
	}

	private double power() throws Mistake {
		double value = value();
		percent = false;

		if (peek() == '^') {
			at++;
			value = Math.pow(value, signed());
			percent = false;
		}

		// A percent sign with a number behind it is the rest of a division instead.
		if (peek() == '%') {
			int before = at++;

			if (startsValue(peek())) {
				at = before;
			} else {
				value /= 100;
				percent = true;
			}
		}

		return value;
	}

	private double value() throws Mistake {
		char c = peek();

		if (c == '(') {
			return brackets();
		}

		if (digit(c) || c == '.') {
			return number();
		}

		int start = at;

		while (at < text.length() && text.charAt(at) >= 'a' && text.charAt(at) <= 'z') {
			at++;
		}

		String word = text.substring(start, at);

		if (word.isEmpty()) {
			throw unexpected();
		}

		if (word.equals("pi")) {
			return Math.PI;
		}

		if (!word.matches("sqrt|abs|round|floor|ceil|log|ln")) {
			throw new Mistake("I do not know \"" + word + "\".");
		}

		if (peek() != '(') {
			throw new Mistake("Write " + word + " with brackets, like " + word + "(16).");
		}

		double value = brackets();
		return switch (word) {
			case "sqrt" -> Math.sqrt(value);
			case "abs" -> Math.abs(value);
			case "round" -> Math.rint(value) == value ? value : Math.floor(value + 0.5);
			case "floor" -> Math.floor(value);
			case "ceil" -> Math.ceil(value);
			case "log" -> Math.log10(value);
			default -> Math.log(value);
		};
	}

	private double brackets() throws Mistake {
		at++;
		double value = sum();

		if (peek() != ')') {
			throw peek() == 0 ? new Mistake("A closing bracket is missing.") : unexpected();
		}

		at++;
		return value;
	}

	private double number() throws Mistake {
		int start = at;

		while (at < text.length() && (digit(text.charAt(at)) || text.charAt(at) == '.' || thousands())) {
			at++;
		}

		String digits = text.substring(start, at).replace(",", "");
		double value;

		try {
			value = Double.parseDouble(digits);
		} catch (NumberFormatException e) {
			throw new Mistake("\"" + digits + "\" is not a number.");
		}

		int unit = at < text.length() ? "kmbt".indexOf(text.charAt(at)) : -1;
		char after = at + 1 < text.length() ? text.charAt(at + 1) : 0;

		// Not the first letter of a word.
		if (unit >= 0 && (after < 'a' || after > 'z' || after == 'x')) {
			at++;
			value *= Math.pow(1000, unit + 1);
		}

		return value;
	}

	/** Whether this is the comma of 1,000. */
	private boolean thousands() {
		return text.startsWith(",", at) && text.substring(at + 1).matches("(?s)\\d{3}(?!\\d).*");
	}

	private boolean startsValue(char c) {
		return c == '(' || c == '.' || digit(c) || c >= 'a' && c <= 'z' && c != 'x' && !text.startsWith("of", at);
	}

	private static boolean digit(char c) {
		return c >= '0' && c <= '9';
	}

	/** The next character that is not a space, or 0 at the end. */
	private char peek() {
		while (at < text.length() && text.charAt(at) == ' ') {
			at++;
		}

		return at < text.length() ? text.charAt(at) : 0;
	}

	private Mistake unexpected() {
		return new Mistake(peek() == 0 ? "The equation is not finished." : "I do not understand \"" + peek() + "\" here.");
	}
}