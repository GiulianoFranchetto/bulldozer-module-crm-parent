package com.bulldozer_collective.modules.crm.landingpages.services;

import com.bulldozer_collective.modules.crm.api.CrmLandingPage;
import com.bulldozer_collective.modules.crm.gateway.CrmGatewayResolver;
import com.bulldozer_collective.modules.crm.gateway.CrmSessionOpener;
import com.bulldozer_collective.modules.crm.gateway.NoTokenException;
import com.bulldozer_collective.logging.BulldozerLogger;
import com.bulldozer_collective.modules.crm.sensitive.services.CrmSensitiveOperationDescriber;
import com.bulldozer_collective.sensitive_operation.SensitiveOperation;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static com.bulldozer_collective.modules.crm.configurations.CrmLogContext.op;

@Service
@RequiredArgsConstructor
public class CrmLandingPageUpdater {

    /**
     * How far ahead "now" is scheduled. HubSpot publishes only through its schedule, and refuses a date already past
     * when it validates the call ("Errors validating ContentScheduleRequest"): {@code Instant.now()} always is. The
     * smallest lead seen accepted in production was 76 seconds; two minutes keeps a margin over it.
     */
    static final Duration PUBLISH_NOW_LEAD = Duration.ofMinutes(2);

    private final CrmSessionOpener sessionOpener;
    private final CrmGatewayResolver gatewayResolver;
    private final BulldozerLogger logger;

    /**
     * Writes the non-null fields to the CRM, then reads the page back. Content operations are applied to the page's
     * current content, read first, and the whole result is written: two concurrent updates, the last one wins.
     */
    @SensitiveOperation(type = CrmSensitiveOperationDescriber.UPDATE_LANDING_PAGE,
            target = "'crm-landing-page:' + #connectionId + ':' + #id",
            when = "@crmSensitiveOperations.landingPageLive(#customerId, #projectId, #connectionId, #id)")
    public @NonNull CrmLandingPage update(@NonNull UUID customerId,
                                          @NonNull UUID projectId,
                                          @NonNull UUID connectionId,
                                          @NonNull String id,
                                          @NonNull SaveCrmLandingPageBuilder page) throws NoTokenException {
        if (page.isEmpty()) {
            throw new IllegalArgumentException("Nothing to update: every field is null");
        }
        if (page.templatePath() != null) {
            throw new IllegalArgumentException("templatePath: a landing page keeps the template it was created on");
        }
        if (page.content() != null && page.contentOperations() != null) {
            throw new IllegalArgumentException("content and contentOperations: give one or the other");
        }
        var session = this.sessionOpener.open(customerId, projectId, connectionId);
        var gateway = this.gatewayResolver.resolve(session);
        var write = page;
        if (page.contentOperations() != null) {
            var current = gateway.getLandingPage(session, id).content();
            write = page.toBuilder()
                    .content(CrmContentPatcher.apply(current == null ? Map.of() : current, page.contentOperations()))
                    .contentOperations(null)
                    .build();
        }
        gateway.updateLandingPage(session, id, write);
        this.logger.info(op("CRM-008", customerId, projectId) + "Updated landing page %s on connection %s",
                id, connectionId);
        return gateway.getLandingPage(session, id);
    }

    /**
     * Schedules the page at {@code publishAt}, or {@link #PUBLISH_NOW_LEAD} from now when {@code null}, then reads it
     * back: right after a publication "now", the page is still {@code SCHEDULED}.
     */
    @SensitiveOperation(type = CrmSensitiveOperationDescriber.PUBLISH_LANDING_PAGE,
            target = "'crm-landing-page:' + #connectionId + ':' + #id")
    public @NonNull CrmLandingPage publish(@NonNull UUID customerId,
                                           @NonNull UUID projectId,
                                           @NonNull UUID connectionId,
                                           @NonNull String id,
                                           @Nullable Instant publishAt) throws NoTokenException {
        var at = publishDate(publishAt, Instant.now());
        var session = this.sessionOpener.open(customerId, projectId, connectionId);
        var gateway = this.gatewayResolver.resolve(session);
        gateway.publishLandingPage(session, id, at);
        this.logger.info(op("CRM-008", customerId, projectId) + "Scheduled landing page %s for %s on connection %s",
                id, at, connectionId);
        return gateway.getLandingPage(session, id);
    }

    /** The date sent to the CRM, to the second: a past {@code publishAt} is refused before the CRM is reached. */
    static @NonNull Instant publishDate(@Nullable Instant publishAt, @NonNull Instant now) {
        if (publishAt == null) {
            return now.plus(PUBLISH_NOW_LEAD).truncatedTo(ChronoUnit.SECONDS);
        }
        if (!publishAt.isAfter(now)) {
            throw new IllegalArgumentException("publishAt: %s is not in the future; leave it out to publish now"
                    .formatted(publishAt));
        }
        return publishAt.truncatedTo(ChronoUnit.SECONDS);
    }
}
