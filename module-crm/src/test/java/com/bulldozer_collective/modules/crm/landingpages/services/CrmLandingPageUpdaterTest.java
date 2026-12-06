package com.bulldozer_collective.modules.crm.landingpages.services;

import com.bulldozer_collective.logging.BulldozerLogger;
import com.bulldozer_collective.modules.crm.api.CrmContentOperationType;
import com.bulldozer_collective.modules.crm.api.CrmLandingPage;
import com.bulldozer_collective.modules.crm.api.CrmLandingPageState;
import com.bulldozer_collective.modules.crm.gateway.CrmGateway;
import com.bulldozer_collective.modules.crm.gateway.CrmSession;
import com.bulldozer_collective.modules.crm.gateway.CrmGatewayResolver;
import com.bulldozer_collective.modules.crm.gateway.CrmSessionOpener;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    @Test
    @DisplayName("content operations are applied to the page read from the CRM, and the whole result is written")
    void operationsOnCurrentContent() throws Exception {
        var sessionOpener = mock(CrmSessionOpener.class);
        var gatewayResolver = mock(CrmGatewayResolver.class);
        var gateway = mock(CrmGateway.class);
        var session = mock(CrmSession.class);
        when(sessionOpener.open(any(), any(), any())).thenReturn(session);
        when(gatewayResolver.resolve(session)).thenReturn(gateway);
        when(gateway.getLandingPage(session, "1")).thenReturn(CrmLandingPage.builder()
                .id("1").name("Offer").state(CrmLandingPageState.CRM_LANDING_PAGE_STATE_DRAFT)
                .content(Map.of("widgets", Map.of("hero", Map.of("title", "Old", "cta", "Go"))))
                .build());
        var updater = new CrmLandingPageUpdater(sessionOpener, gatewayResolver, mock(BulldozerLogger.class));

        updater.update(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "1", SaveCrmLandingPageBuilder.builder()
                .contentOperations(List.of(new SaveCrmLandingPageBuilder.ContentOperation(
                        CrmContentOperationType.CRM_CONTENT_OPERATION_TYPE_REPLACE, "/widgets/hero/title", "New")))
                .build());

        verify(gateway).updateLandingPage(eq(session), eq("1"), argThat(page -> page.contentOperations() == null
                && page.content().equals(Map.of("widgets", Map.of("hero", Map.of("title", "New", "cta", "Go"))))));
    }

    @Test
    @DisplayName("content and content operations together are refused")
    void contentOrOperations() {
        var updater = new CrmLandingPageUpdater(mock(CrmSessionOpener.class), mock(CrmGatewayResolver.class),
                mock(BulldozerLogger.class));

        assertThatThrownBy(() -> updater.update(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "1",
                SaveCrmLandingPageBuilder.builder()
                        .content(Map.of("widgets", Map.of()))
                        .contentOperations(List.of(new SaveCrmLandingPageBuilder.ContentOperation(
                                CrmContentOperationType.CRM_CONTENT_OPERATION_TYPE_REMOVE, "/widgets/hero", null)))
                        .build()))
                .hasMessageContaining("one or the other");
    }
}
