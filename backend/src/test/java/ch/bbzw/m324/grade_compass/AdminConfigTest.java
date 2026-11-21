package ch.bbzw.m324.grade_compass;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdminConfigTest {

    @Test
    void isAdmin_correctUserAndPassword_returnsTrue() {
        assertThat(new AdminConfig("secret").isAdmin("admin", "secret")).isTrue();
    }

    @Test
    void isAdmin_wrongPassword_returnsFalse() {
        assertThat(new AdminConfig("secret").isAdmin("admin", "wrong")).isFalse();
    }

    @Test
    void isAdmin_wrongUser_returnsFalse() {
        assertThat(new AdminConfig("secret").isAdmin("bob", "secret")).isFalse();
    }

    @Test
    void isAdmin_noPasswordConfigured_returnsFalse() {
        assertThat(new AdminConfig("").isAdmin("admin", "")).isFalse();
    }
}
