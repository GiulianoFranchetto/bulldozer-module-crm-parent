package com.bulldozer_collective.modules.crm.landingpages.services;

import com.bulldozer_collective.logging.BulldozerLogger;
import com.bulldozer_collective.modules.crm.gateway.CrmGatewayResolver;
import com.bulldozer_collective.modules.crm.gateway.CrmSessionOpener;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** HubSpot refuses a schedule already past: "now" is sent a little ahead, and a past date never reaches the CRM. */
class CrmLandingPageUpdaterTest {

    private static final Instant NOW = Instant.parse("2026-12-05T14:40:02.502123456Z");

    @Test
    @DisplayName("publishing now schedules the page two minutes ahead, to the second")
    void nowIsAhead() {
        assertThat(CrmLandingPageUpdater.publishDate(null, NOW)).isEqualTo(Instant.parse("2026-12-05T14:42:02Z"));
    }

    @Test
    @DisplayName("a future date is kept, to the second")
    void futureKept() {
        assertThat(CrmLandingPageUpdater.publishDate(Instant.parse("2026-12-05T15:00:00.900Z"), NOW))
                .isEqualTo(Instant.parse("2026-12-05T15:00:00Z"));
    }

    @Test
    @DisplayName("a past date is refused before a session is opened")
    void pastRefused() throws Exception {
        var sessionOpener = mock(CrmSessionOpener.class);
        var updater = new CrmLandingPageUpdater(sessionOpener, mock(CrmGatewayResolver.class),
                mock(BulldozerLogger.class));

        assertThatThrownBy(() -> updater.publish(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "1",
                Instant.parse("2020-01-01T00:00:00Z")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not in the future");
        verify(sessionOpener, never()).open(any(), any(), any());
    }
}
