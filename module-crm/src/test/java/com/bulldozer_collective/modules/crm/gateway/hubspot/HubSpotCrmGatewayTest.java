package com.bulldozer_collective.modules.crm.gateway.hubspot;

import com.bulldozer_collective.modules.crm.api.CrmContainerType;
import com.bulldozer_collective.modules.crm.files.services.UploadCrmFileBuilder;
import com.bulldozer_collective.modules.crm.gateway.CrmSession;
import com.bulldozer_collective.modules.crm.gateway.CrmStageOption;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotFile;
import com.bulldozer_collective.modules.crm.gateway.hubspot.dto.HubSpotModificationMetadata;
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
