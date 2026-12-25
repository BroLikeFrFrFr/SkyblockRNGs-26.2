package com.brolikefrfr.skyblockrngs.client.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EquationTest {
	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"1 + 2 * 3 | 7", "(1 + 2) * 3 | 9", "10 - 4 - 3 | 3", "100 / 10 / 5 | 2", "2 ^ 3 ^ 2 | 512", "-2 ^ 2 | -4", "2 ^ -1 | 0.5", "5 - -3 | 8", "2*-3 | -6",
			"5x3 | 15", "5 X 3 | 15", "6 \u00D7 7 \u00F7 2 | 21", "2(3 + 4) | 14", "(1 + 1)(2 + 2) | 8", "2pi | 6.28318530717959",
			"0.1 + 0.2 | 0.3", ".5 + .5 | 1", "1 / 3 | 0.333333333333333", "0 * -1 | 0",
			"1.5m * 3 + 20k | 4,520,000", "1B | 1,000,000,000", "2t / 1m | 2,000,000", "5kx3 | 15,000", "1,234,567 + 1 | 1,234,568", "1,000.5 | 1,000.5",
			"50% | 0.5", "200 + 10% | 220", "300m - 5% | 285,000,000", "50% * 200 | 100", "20% of 50 | 10", "100 + 10% * 50 | 105", "10 % 4 | 2", "100 + (10%) * 2 | 100.2",
			"10% + 1 | 1.1", "10% - 5 | -4.9",
			"sqrt(16) + abs(-2) | 6", "round(2.5) | 3", "floor(2.9) | 2", "ceil(2.1) | 3", "log(1000) | 3", "ln(1) | 0", "2sqrt(9) | 6",
			"10 ^ 20 | 1E20", "1 / 10 ^ 9 | 1E-9"})
	void solves(String equation, String result) throws Equation.Mistake {
		assertEquals(result, Equation.format(Equation.solve(equation)));
	}

	@ParameterizedTest
	@ValueSource(strings = {"", " ", "1 +", "* 2", "(1 + 2", "1 + 2)", "1 / 0", "5 % 0", "1..2", "1,5", "hello", "sqrt 4", "sqrt(-1)", "10 ^ 999", "2 $ 3", "5 = 5"})
	void saysWhatIsWrong(String equation) {
		assertThrows(Equation.Mistake.class, () -> Equation.solve(equation));
	}
}