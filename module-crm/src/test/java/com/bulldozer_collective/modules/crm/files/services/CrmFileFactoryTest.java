package com.bulldozer_collective.modules.crm.files.services;

import com.bulldozer_collective.logging.BulldozerLogger;
import com.bulldozer_collective.modules.crm.api.CrmFile;
import com.bulldozer_collective.modules.crm.gateway.CrmGateway;
import com.bulldozer_collective.modules.crm.gateway.CrmGatewayResolver;
import com.bulldozer_collective.modules.crm.gateway.CrmSession;
import com.bulldozer_collective.modules.crm.gateway.CrmSessionOpener;
import com.bulldozer_collective.modules.crm.gateway.NoTokenException;
import com.bulldozer_collective.shared.IntegrationPlatform;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The fridge file goes to the CRM under its own name by default, and is never downloaded without a token. */
class CrmFileFactoryTest {

    private static final UUID CUSTOMER = UUID.randomUUID();
    private static final UUID PROJECT = UUID.randomUUID();
    private static final UUID CONNECTION = UUID.randomUUID();
    private static final UUID USER = UUID.randomUUID();
    private static final UUID FRIDGE = UUID.randomUUID();

    private final CrmSessionOpener sessionOpener = mock(CrmSessionOpener.class);
    private final CrmGatewayResolver gatewayResolver = mock(CrmGatewayResolver.class);
    private final FridgeFileFetcher fridgeFileFetcher = mock(FridgeFileFetcher.class);
    private final CrmFileFactory factory = new CrmFileFactory(this.sessionOpener, this.gatewayResolver,
            this.fridgeFileFetcher, mock(BulldozerLogger.class));

    @Test
    @DisplayName("without a name or a folder, the fridge file's name and /bulldozer are used")
    void defaults() throws Exception {
        var session = CrmSession.builder().customerId(CUSTOMER).projectId(PROJECT).connectionId(CONNECTION)
                .platform(IntegrationPlatform.INTEGRATION_PLATFORM_HUBSPOT).accessToken("token").build();
        var gateway = mock(CrmGateway.class);
        when(this.sessionOpener.open(CUSTOMER, PROJECT, CONNECTION)).thenReturn(session);
        when(this.gatewayResolver.resolve(session)).thenReturn(gateway);
        when(this.fridgeFileFetcher.fetch(FRIDGE, USER))
                .thenReturn(new FridgeFileFetcher.FridgeFile("photo.jpg", "image/jpeg", new byte[]{1}));
        when(gateway.uploadFile(any(), any())).thenReturn(new CrmFile("1", "photo.jpg", "https://x/photo.jpg"));

        this.factory.upload(CUSTOMER, PROJECT, CONNECTION, USER, FRIDGE, null, null);

        verify(gateway).uploadFile(eq(session), argThat(file -> file.fileName().equals("photo.jpg")
                && file.folderPath().equals("/bulldozer") && file.contentType().equals("image/jpeg")));
    }

    @Test
    @DisplayName("without a CRM token, the fridge file is not downloaded")
    void noTokenNoDownload() throws Exception {
        when(this.sessionOpener.open(any(), any(), any()))
                .thenThrow(new NoTokenException(CUSTOMER, PROJECT, IntegrationPlatform.INTEGRATION_PLATFORM_HUBSPOT));

        assertThatThrownBy(() -> this.factory.upload(CUSTOMER, PROJECT, CONNECTION, USER, FRIDGE, null, null))
                .isInstanceOf(NoTokenException.class);
        verify(this.fridgeFileFetcher, never()).fetch(any(), any());
    }
}
