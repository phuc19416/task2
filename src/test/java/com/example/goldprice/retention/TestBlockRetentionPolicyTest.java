package com.example.goldprice.retention;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.goldprice.config.AppTimeProperties;
import com.example.goldprice.config.RetentionProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class TestBlockRetentionPolicyTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test
    void alignsFiveMinuteWindowAndUsesInclusiveExclusiveBounds() {
        TestBlockRetentionPolicy policy = policyAt("2026-08-06T03:16:45Z");

        RetentionWindow window = policy.currentWindow();

        assertThat(window.type()).isEqualTo(RetentionMode.TEST_BLOCK);
        assertThat(window.windowId()).isEqualTo("2026-08-06T10:15:00+07:00");
        assertThat(window.start()).isEqualTo(Instant.parse("2026-08-06T03:15:00Z"));
        assertThat(window.end()).isEqualTo(Instant.parse("2026-08-06T03:20:00Z"));
        assertThat(window.contains(Instant.parse("2026-08-06T03:14:59Z"))).isFalse();
        assertThat(window.contains(Instant.parse("2026-08-06T03:19:59Z"))).isTrue();
        assertThat(window.contains(Instant.parse("2026-08-06T03:20:00Z"))).isFalse();
    }

    @Test
    void beginsANewWindowAtBlockBoundary() {
        RetentionWindow window = policyAt("2026-08-06T03:20:00Z").currentWindow();

        assertThat(window.windowId()).isEqualTo("2026-08-06T10:20:00+07:00");
    }

    @Test
    void rejectsInvalidBlockLength() {
        assertThatThrownBy(() -> new RetentionProperties(RetentionMode.TEST_BLOCK, 0, 1_000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("test-block-minutes");
    }

    private TestBlockRetentionPolicy policyAt(String instant) {
        return new TestBlockRetentionPolicy(
                Clock.fixed(Instant.parse(instant), ZONE),
                new AppTimeProperties(ZONE.getId()),
                new RetentionProperties(RetentionMode.TEST_BLOCK, 5, 1_000));
    }
}
