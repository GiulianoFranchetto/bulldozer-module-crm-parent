package com.bulldozer_collective.modules.crm.gateway.salesforce;

import com.bulldozer_collective.modules.crm.api.CrmFile;
import com.bulldozer_collective.modules.crm.files.services.UploadCrmFileBuilder;
import com.bulldozer_collective.modules.crm.activities.services.CreateCrmActivityBuilder;
import com.bulldozer_collective.modules.crm.api.CrmActivity;
import com.bulldozer_collective.modules.crm.api.CrmActivityType;
import com.bulldozer_collective.modules.crm.api.CrmCompany;
import com.bulldozer_collective.modules.crm.api.CrmContact;
import com.bulldozer_collective.modules.crm.api.CrmContainerType;
import com.bulldozer_collective.modules.crm.api.CrmObjectType;
import com.bulldozer_collective.modules.crm.api.CrmDeal;
import com.bulldozer_collective.modules.crm.api.CrmLead;
import com.bulldozer_collective.modules.crm.api.CrmObjectRef;
import com.bulldozer_collective.modules.crm.api.CrmPage;
import com.bulldozer_collective.modules.crm.api.CrmProperty;
import com.bulldozer_collective.modules.crm.gateway.CrmRemoteContainer;
import com.bulldozer_collective.modules.crm.companies.services.SaveCrmCompanyBuilder;
import com.bulldozer_collective.modules.crm.contacts.services.SaveCrmContactBuilder;
import com.bulldozer_collective.modules.crm.containers.services.CreateCrmPropertyBuilder;
import com.bulldozer_collective.modules.crm.deals.services.SaveCrmDealBuilder;
import com.bulldozer_collective.modules.crm.gateway.CrmBulkResult;
import com.bulldozer_collective.modules.crm.gateway.CrmContainedRecord;
import com.bulldozer_collective.modules.crm.gateway.CrmGateway;
import com.bulldozer_collective.modules.crm.gateway.CrmLink;
import com.bulldozer_collective.modules.crm.gateway.CrmNote;
import com.bulldozer_collective.modules.crm.gateway.CrmSession;
import com.bulldozer_collective.modules.crm.gateway.CrmStageOption;
import com.bulldozer_collective.modules.crm.gateway.CrmStageWrite;
import com.bulldozer_collective.modules.crm.gateway.ListCrmObjectsBuilder;
import com.bulldozer_collective.modules.crm.leads.services.CreateCrmLeadBuilder;
import com.bulldozer_collective.modules.crm.api.CrmForm;
import com.bulldozer_collective.modules.crm.api.CrmLandingPage;
import com.bulldozer_collective.modules.crm.forms.services.SaveCrmFormBuilder;
import com.bulldozer_collective.modules.crm.landingpages.services.SaveCrmLandingPageBuilder;
import com.bulldozer_collective.shared.IntegrationPlatform;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Salesforce is not implemented yet: the modulith has no Salesforce OAuth flow. Every call answers {@code 501}.
 * When implementing it: a container is a business process (a sales process for opportunities, a lead process
 * for leads), reached through {@code RecordType.BusinessProcessId}; read the instance URL from
 * {@link CrmSession#instanceUrl()}; check the REST API reference rather than guessing a path.
 */
@Component
public class SalesforceCrmGateway implements CrmGateway {

    private static final String LANDING_PAGES = "landing pages";
    private static final String FORMS = "forms";

    @Override
    public @NonNull IntegrationPlatform platform() {
        return IntegrationPlatform.INTEGRATION_PLATFORM_SALESFORCE;
    }

    @Override
    public @NonNull CrmPage<CrmContact> listContacts(@NonNull CrmSession session,
                                                     @NonNull ListCrmObjectsBuilder query) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmContact getContact(@NonNull CrmSession session,
                                          @NonNull String id,
                                          @NonNull List<String> properties) {
        throw notSupported();
    }

    @Override
    public @NonNull String createContact(@NonNull CrmSession session,
                                         @NonNull SaveCrmContactBuilder contact) {
        throw notSupported();
    }

    @Override
    public void updateContact(@NonNull CrmSession session,
                              @NonNull String id,
                              @NonNull SaveCrmContactBuilder contact) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmPage<CrmCompany> listCompanies(@NonNull CrmSession session,
                                                      @NonNull ListCrmObjectsBuilder query) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmCompany getCompany(@NonNull CrmSession session,
                                          @NonNull String id,
                                          @NonNull List<String> properties) {
        throw notSupported();
    }

    @Override
    public @NonNull String createCompany(@NonNull CrmSession session,
                                         @NonNull SaveCrmCompanyBuilder company) {
        throw notSupported();
    }

    @Override
    public void updateCompany(@NonNull CrmSession session,
                              @NonNull String id,
                              @NonNull SaveCrmCompanyBuilder company) {
        throw notSupported();
    }

    @Override
    public @NonNull List<CrmRemoteContainer> listRemoteContainers(@NonNull CrmSession session,
                                                                  @NonNull CrmContainerType type) {
        throw notSupported();
    }

    @Override
    public @NonNull String nativeStageProperty(@NonNull CrmContainerType type) {
        throw notSupported();
    }

    @Override
    public @NonNull List<CrmProperty> listProperties(@NonNull CrmSession session,
                                                     @NonNull CrmObjectType type) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmProperty createProperty(@NonNull CrmSession session,
                                               @NonNull CreateCrmPropertyBuilder property) {
        throw notSupported();
    }

    @Override
    public @NonNull List<CrmStageOption> listStageOptions(@NonNull CrmSession session,
                                                          @NonNull CrmContainerType type,
                                                          @NonNull String containerRemoteId,
                                                          @NonNull String propertyName) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmPage<CrmContainedRecord<CrmDeal>> listDeals(@NonNull CrmSession session,
                                                                   @NonNull String containerRemoteId,
                                                                   @NonNull ListCrmObjectsBuilder query,
                                                                   @NonNull String stageProperty) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmContainedRecord<CrmDeal> getDeal(@NonNull CrmSession session,
                                                        @NonNull String id,
                                                        @NonNull String stageProperty) {
        throw notSupported();
    }

    @Override
    public @NonNull String createDeal(@NonNull CrmSession session,
                                      @NonNull String containerRemoteId,
                                      @NonNull SaveCrmDealBuilder deal,
                                      @NonNull List<CrmStageWrite> stages) {
        throw notSupported();
    }

    @Override
    public void updateDeal(@NonNull CrmSession session,
                           @NonNull String id,
                           @NonNull SaveCrmDealBuilder deal,
                           @Nullable CrmStageWrite stage) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmPage<CrmContainedRecord<CrmLead>> listLeads(@NonNull CrmSession session,
                                                                   @NonNull String containerRemoteId,
                                                                   @NonNull ListCrmObjectsBuilder query,
                                                                   @NonNull String stageProperty) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmContainedRecord<CrmLead> getLead(@NonNull CrmSession session,
                                                        @NonNull String id,
                                                        @NonNull String stageProperty) {
        throw notSupported();
    }

    @Override
    public @NonNull String createLead(@NonNull CrmSession session,
                                      @NonNull String containerRemoteId,
                                      @NonNull CreateCrmLeadBuilder lead,
                                      @NonNull List<CrmStageWrite> stages) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmPage<CrmActivity> listActivities(@NonNull CrmSession session,
                                                        @NonNull CrmActivityType type,
                                                        @NonNull ListCrmObjectsBuilder query) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmActivity getActivity(@NonNull CrmSession session,
                                            @NonNull CrmActivityType type,
                                            @NonNull String id) {
        throw notSupported();
    }

    @Override
    public @NonNull String createActivity(@NonNull CrmSession session,
                                          @NonNull CreateCrmActivityBuilder activity) {
        throw notSupported();
    }

    @Override
    public void associate(@NonNull CrmSession session,
                          @NonNull CrmObjectRef from,
                          @NonNull CrmObjectRef to) {
        throw notSupported();
    }

    @Override
    public void dissociate(@NonNull CrmSession session,
                           @NonNull CrmObjectRef from,
                           @NonNull CrmObjectRef to) {
        throw notSupported();
    }

    @Override
    public @NonNull List<CrmContact> findContactsByEmail(@NonNull CrmSession session,
                                                         @NonNull Collection<String> emails) {
        throw notSupported();
    }

    @Override
    public @NonNull List<CrmContact> findContactsByName(@NonNull CrmSession session,
                                                        @NonNull String firstName,
                                                        @NonNull String lastName) {
        throw notSupported();
    }

    @Override
    public @NonNull List<CrmCompany> findCompaniesByDomain(@NonNull CrmSession session,
                                                           @NonNull Collection<String> domains) {
        throw notSupported();
    }

    @Override
    public @NonNull List<CrmCompany> findCompaniesByName(@NonNull CrmSession session, @NonNull String name) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmBulkResult<CrmContact> createContacts(@NonNull CrmSession session,
                                                            @NonNull List<SaveCrmContactBuilder> contacts) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmBulkResult<String> updateContacts(@NonNull CrmSession session,
                                                         @NonNull List<String> ids,
                                                         @NonNull List<SaveCrmContactBuilder> contacts) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmBulkResult<CrmCompany> createCompanies(@NonNull CrmSession session,
                                                             @NonNull List<SaveCrmCompanyBuilder> companies) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmBulkResult<String> updateCompanies(@NonNull CrmSession session,
                                                          @NonNull List<String> ids,
                                                          @NonNull List<SaveCrmCompanyBuilder> companies) {
        throw notSupported();
    }

    @Override
    public @NonNull Map<String, Set<String>> listAssociatedIds(@NonNull CrmSession session,
                                                               @NonNull CrmObjectType from,
                                                               @NonNull Collection<String> fromIds,
                                                               @NonNull CrmObjectType to) {
        throw notSupported();
    }

    @Override
    public @NonNull List<String> associateAll(@NonNull CrmSession session,
                                              @NonNull CrmObjectType from,
                                              @NonNull CrmObjectType to,
                                              @NonNull List<CrmLink> links) {
        throw notSupported();
    }

    @Override
    public @NonNull CrmBulkResult<String> createNotes(@NonNull CrmSession session, @NonNull List<CrmNote> notes) {
        throw notSupported();
    }

    // Landing pages and forms are not in Salesforce's CRM but in Account Engagement (Pardot), a separate product with
    // its own API, whose v5 only reads landing pages and reads and creates forms.

    @Override
    public @NonNull CrmPage<CrmLandingPage> listLandingPages(@NonNull CrmSession session,
                                                             @Nullable String cursor,
                                                             int limit) {
        throw notSupported(LANDING_PAGES);
    }

    @Override
    public @NonNull CrmLandingPage getLandingPage(@NonNull CrmSession session, @NonNull String id) {
        throw notSupported(LANDING_PAGES);
    }

    @Override
    public @NonNull String createLandingPage(@NonNull CrmSession session, @NonNull SaveCrmLandingPageBuilder page) {
        throw notSupported(LANDING_PAGES);
    }

    @Override
    public void updateLandingPage(@NonNull CrmSession session,
                                  @NonNull String id,
                                  @NonNull SaveCrmLandingPageBuilder page) {
        throw notSupported(LANDING_PAGES);
    }

    @Override
    public @NonNull CrmFile uploadFile(@NonNull CrmSession session, @NonNull UploadCrmFileBuilder file) {
        throw notSupported();
    }

    @Override
    public void publishLandingPage(@NonNull CrmSession session, @NonNull String id, @NonNull Instant at) {
        throw notSupported(LANDING_PAGES);
    }

    @Override
    public void deleteLandingPage(@NonNull CrmSession session, @NonNull String id) {
        throw notSupported(LANDING_PAGES);
    }

    @Override
    public @NonNull CrmPage<CrmForm> listForms(@NonNull CrmSession session, @Nullable String cursor, int limit) {
        throw notSupported(FORMS);
    }

    @Override
    public @NonNull CrmForm getForm(@NonNull CrmSession session, @NonNull String id) {
        throw notSupported(FORMS);
    }

    @Override
    public @NonNull String createForm(@NonNull CrmSession session, @NonNull SaveCrmFormBuilder form) {
        throw notSupported(FORMS);
    }

    @Override
    public void updateForm(@NonNull CrmSession session, @NonNull String id, @NonNull SaveCrmFormBuilder form) {
        throw notSupported(FORMS);
    }

    @Override
    public void deleteForm(@NonNull CrmSession session, @NonNull String id) {
        throw notSupported(FORMS);
    }

    private static UnsupportedOperationException notSupported() {
        return new UnsupportedOperationException("Salesforce is not supported yet");
    }

    private static UnsupportedOperationException notSupported(@NonNull String what) {
        return new UnsupportedOperationException(("Salesforce: %s are not supported — on Salesforce they live in "
                + "Account Engagement (Pardot), which the CRM bridge does not handle").formatted(what));
    }
}
