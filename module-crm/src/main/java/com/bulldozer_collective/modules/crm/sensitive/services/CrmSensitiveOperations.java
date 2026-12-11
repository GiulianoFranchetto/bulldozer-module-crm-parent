package com.bulldozer_collective.modules.crm.sensitive.services;

import com.bulldozer_collective.logging.BulldozerLogger;
import com.bulldozer_collective.modules.crm.api.CrmLandingPageState;
import com.bulldozer_collective.modules.crm.landingpages.services.CrmLandingPageSearcher;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;

import java.util.UUID;

import static com.bulldozer_collective.modules.crm.configurations.CrmLogContext.op;

/**
 * When a CRM write commits the customer, i.e. needs a passkey signature ({@code @SensitiveOperation} on the CRM
 * services), for the writes whose answer depends on state:
 * <ul>
 *     <li>Updating or deleting a landing page: HubSpot's PATCH on the page object changes the live page, and a
 *     delete takes it offline. The page's state is read <b>live</b> from the CRM, through the connection of the
 *     caller's customer and project; only {@code CRM_LANDING_PAGE_STATE_DRAFT} is free.</li>
 * </ul>
 * Publishing a page, updating or deleting a form are always sensitive (a HubSpot form has no draft state) and need no
 * rule here. Unknown counts as sensitive: a read that fails, a page the CRM does not return, a state this class does
 * not know — all ask for a signature. Referenced by name from the annotations: {@code @crmSensitiveOperations}.
 */
@Component("crmSensitiveOperations")
@RequiredArgsConstructor
public class CrmSensitiveOperations {

    private static final String OP = "CRM-010";

    private final CrmLandingPageSearcher landingPages;
    private final BulldozerLogger logger;

    /** True unless the CRM answers, for this very page, that it is a draft. */
    public boolean landingPageLive(@NonNull UUID customerId,
                                   @NonNull UUID projectId,
                                   @NonNull UUID connectionId,
                                   @NonNull String id) {
        try {
            var state = this.landingPages.get(customerId, projectId, connectionId, id).state();
            this.logger.debug(op(OP, customerId, projectId) + "Landing page %s on connection %s is %s",
                    id, connectionId, state);
            return state != CrmLandingPageState.CRM_LANDING_PAGE_STATE_DRAFT;
        } catch (Exception e) {
            this.logger.warn(op(OP, customerId, projectId) + "Could not read the state of landing page %s on "
                    + "connection %s; write held as sensitive", id, connectionId, e);
            return true;
        }
    }
}
