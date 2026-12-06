package com.bulldozer_collective.modules.crm.gateway.hubspot;

import com.bulldozer_collective.modules.crm.api.CrmContainerType;
import com.bulldozer_collective.modules.crm.api.CrmObjectRef;
import com.bulldozer_collective.modules.crm.api.CrmObjectType;
import com.bulldozer_collective.modules.crm.files.services.UploadCrmFileBuilder;
import com.bulldozer_collective.modules.crm.gateway.CrmPropertyFilter;
import com.bulldozer_collective.modules.crm.gateway.CrmSession;
import com.bulldozer_collective.modules.crm.gateway.CrmStageOption;
import com.bulldozer_collective.modules.crm.gateway.ListCrmObjectsBuilder;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotFile;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotModificationMetadata;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotObject;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotProperty;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotPropertyOption;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotResults;
import com.bulldozer_collective.shared.IntegrationPlatform;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpEntity;
import org.springframework.util.MultiValueMap;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A stage source must be a property Bulldozer can write a stage to; a file goes up public, named as asked. */
class HubSpotCrmGatewayTest {

    private static final CrmSession SESSION = CrmSession.builder().customerId(UUID.randomUUID())
            .projectId(UUID.randomUUID()).connectionId(UUID.randomUUID())
            .platform(IntegrationPlatform.INTEGRATION_PLATFORM_HUBSPOT).accessToken("token").build();

    private final HubSpotClient client = mock(HubSpotClient.class);
    private final HubSpotCrmGateway gateway;

    HubSpotCrmGatewayTest() {
        var clientFactory = mock(HubSpotClientFactory.class);
        when(clientFactory.create(SESSION)).thenReturn(this.client);
        this.gateway = new HubSpotCrmGateway(clientFactory);
    }

    @Test
    @DisplayName("property filters join the association in one search group, under HubSpot's value shapes")
    @SuppressWarnings("unchecked")
    void searchesWithPropertyFilters() {
        when(this.client.search(any(), any(), any())).thenReturn(new HubSpotResults<>(List.of(
                new HubSpotObject("9", Map.of("name", "Acme", "lifecyclestage", "lead"), null, null)), null));

        var page = this.gateway.listCompanies(SESSION, ListCrmObjectsBuilder.builder().limit(20)
                .associatedTo(new CrmObjectRef(CrmObjectType.CRM_OBJECT_TYPE_CONTACT, "51"))
                .properties(List.of("lifecyclestage"))
                .filters(List.of(CrmPropertyFilter.parse("lifecyclestage:NOT_IN:customer,evangelist"),
                        CrmPropertyFilter.parse("country:EQ:France"),
                        CrmPropertyFilter.parse("hs_lead_status:HAS_PROPERTY")))
                .build());

        var body = ArgumentCaptor.forClass(Object.class);
        verify(this.client).search(eq(List.of("crm", "objects", "2026-09", "companies", "search")), body.capture(),
                any());
        var sent = (Map<String, Object>) body.getValue();
        assertThat((List<String>) sent.get("properties")).contains("name", "lifecyclestage");
        var groups = (List<Map<String, List<Map<String, Object>>>>) sent.get("filterGroups");
        assertThat(groups).hasSize(1);
        assertThat(groups.get(0).get("filters")).containsExactlyInAnyOrder(
                Map.of("propertyName", "lifecyclestage", "operator", "NOT_IN",
                        "values", List.of("customer", "evangelist")),
                Map.of("propertyName", "country", "operator", "EQ", "value", "France"),
                Map.of("propertyName", "hs_lead_status", "operator", "HAS_PROPERTY"),
                Map.of("propertyName", "associations.contact", "operator", "EQ", "value", "51"));
        assertThat(page.items().get(0).properties()).containsEntry("lifecyclestage", "lead");
    }

    @Test
    @DisplayName("an unfiltered listing stays a GET, reading the named properties on top of the record's own")
    @SuppressWarnings("unchecked")
    void listsWithNamedProperties() {
        when(this.client.get(any(), any(), any())).thenReturn(new HubSpotResults<>(List.of(), null));

        this.gateway.listContacts(SESSION, ListCrmObjectsBuilder.builder().limit(20)
                .properties(List.of("lifecyclestage", "email")).build());

        var query = ArgumentCaptor.forClass(Map.class);
        verify(this.client).get(eq(List.of("crm", "objects", "2026-09", "contacts")), query.capture(), any());
        var properties = List.of(((String) query.getValue().get("properties")).split(","));
        assertThat(properties).contains("firstname", "lifecyclestage").containsOnlyOnce("email");
    }

    @Test
    @DisplayName("a writable enumerated property gives its options as stages")
    void readsAWritableProperty() {
        this.given(property("status", false));

        assertThat(this.gateway.listStageOptions(SESSION, CrmContainerType.CRM_CONTAINER_TYPE_DEAL, "default",
                "status")).extracting(CrmStageOption::value).containsExactly("demo", "signed");
    }

    @Test
    @DisplayName("a read-only property is refused: every stage write to it would fail")
    void refusesAReadOnlyProperty() {
        this.given(property("hs_is_closed", true));

        assertThatThrownBy(() -> this.gateway.listStageOptions(SESSION, CrmContainerType.CRM_CONTAINER_TYPE_DEAL,
                "default", "hs_is_closed"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("read-only");
    }

    @Test
    @DisplayName("a file is uploaded public and indexable, in its folder, under its name; its public url comes back")
    @SuppressWarnings("unchecked")
    void uploadsAFile() {
        when(this.client.upload(any(), any(), any())).thenReturn(new HubSpotFile("42", "hero", "png",
                "https://1.fs1.hubspotusercontent-eu1.net/hubfs/1/bulldozer/hero.png"));

        var file = this.gateway.uploadFile(SESSION, UploadCrmFileBuilder.builder().fileName("hero.png")
                .contentType("image/png").content(new byte[]{1, 2}).folderPath("/bulldozer").build());

        var parts = ArgumentCaptor.forClass(MultiValueMap.class);
        verify(this.client).upload(eq(List.of("files", "2026-09", "files")), parts.capture(), any());
        MultiValueMap<String, Object> sent = parts.getValue();
        assertThat(sent.getFirst("folderPath")).isEqualTo("/bulldozer");
        assertThat((String) sent.getFirst("options")).contains("PUBLIC_INDEXABLE");
        var part = (HttpEntity<?>) sent.getFirst("file");
        assertThat(part.getHeaders().getContentDisposition().getFilename()).isEqualTo("hero.png");
        assertThat(part.getHeaders().getContentType()).hasToString("image/png");
        assertThat(file.id()).isEqualTo("42");
        assertThat(file.name()).isEqualTo("hero.png");
        assertThat(file.url()).endsWith("/hero.png");
    }

    @Test
    @DisplayName("an upload answered without a url is an unusable answer")
    void uploadWithoutUrl() {
        when(this.client.upload(any(), any(), any())).thenReturn(new HubSpotFile("42", "hero", "png", null));

        assertThatThrownBy(() -> this.gateway.uploadFile(SESSION, UploadCrmFileBuilder.builder().fileName("hero.png")
                .contentType("image/png").content(new byte[]{1}).folderPath("/bulldozer").build()))
                .hasMessageContaining("without an id or a url");
    }

    private void given(HubSpotProperty property) {
        when(this.client.get(any(), any(), any())).thenReturn(new HubSpotResults<>(List.of(property), null));
    }

    private static HubSpotProperty property(String name, boolean readOnly) {
        return new HubSpotProperty(name, name, "enumeration", "select", "dealinformation", false, false,
                new HubSpotModificationMetadata(readOnly),
                List.of(new HubSpotPropertyOption("Demo", "demo", 0, false),
                        new HubSpotPropertyOption("Signed", "signed", 1, false)));
    }
}
