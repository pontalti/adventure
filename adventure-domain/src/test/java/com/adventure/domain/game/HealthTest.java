package com.adventure.domain.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class HealthTest {

	@Test
	void starts_with_ten_points() {
		assertThat(Health.initial().points()).isEqualTo(10);
	}

	@Test
	void never_goes_below_zero() {
		var health = new Health(3).lose(6);

		assertThat(health.points()).isZero();
		assertThat(health.isDepleted()).isTrue();
	}

	@Test
	void gains_points() {
		assertThat(new Health(4).gain(3).points()).isEqualTo(7);
	}

	@Test
	void rejects_negative_points() {
		assertThatIllegalArgumentException().isThrownBy(() -> new Health(-1));
	}
}
