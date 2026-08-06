package com.example.goldprice.retention;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.goldprice.config.AppTimeProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class DayRetentionPolicyTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test
    void createsCurrentVietnameseCalendarDayWindowAndRejectsOtherDays() {
        DayRetentionPolicy policy = new DayRetentionPolicy(
                Clock.fixed(Instant.parse("2026-08-06T03:15:00Z"), ZONE),
                new AppTimeProperties(ZONE.getId()));

        RetentionWindow window = policy.currentWindow();

        assertThat(window.type()).isEqualTo(RetentionMode.DAY);
        assertThat(window.windowId()).isEqualTo("2026-08-06");
        assertThat(window.start()).isEqualTo(Instant.parse("2026-08-05T17:00:00Z"));
        assertThat(window.end()).isEqualTo(Instant.parse("2026-08-06T17:00:00Z"));
        assertThat(window.contains(Instant.parse("2026-08-06T03:15:00Z"))).isTrue();
        assertThat(window.contains(Instant.parse("2026-08-05T16:59:59Z"))).isFalse();
        assertThat(window.contains(Instant.parse("2026-08-06T17:00:00Z"))).isFalse();
    }

    @Test
    void rollsOverExactlyAtMidnightInConfiguredTimezone() {
        DayRetentionPolicy policy = new DayRetentionPolicy(
                Clock.fixed(Instant.parse("2026-08-06T17:00:00Z"), ZONE),
                new AppTimeProperties(ZONE.getId()));

        RetentionWindow window = policy.currentWindow();

        assertThat(window.windowId()).isEqualTo("2026-08-07");
        assertThat(window.start()).isEqualTo(Instant.parse("2026-08-06T17:00:00Z"));
    }
}
