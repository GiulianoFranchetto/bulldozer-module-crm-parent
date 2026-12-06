package com.bulldozer_collective.modules.crm.files.services;

import com.bulldozer_collective.logging.BulldozerLogger;
import com.bulldozer_collective.modules.crm.api.CrmFile;
import com.bulldozer_collective.modules.crm.gateway.CrmGatewayResolver;
import com.bulldozer_collective.modules.crm.gateway.CrmSessionOpener;
import com.bulldozer_collective.modules.crm.gateway.NoTokenException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.UUID;

import static com.bulldozer_collective.modules.crm.configurations.CrmLogContext.op;

@Service
@RequiredArgsConstructor
public class CrmFileFactory {

    static final String DEFAULT_FOLDER = "/bulldozer";

    private final CrmSessionOpener sessionOpener;
    private final CrmGatewayResolver gatewayResolver;
    private final FridgeFileFetcher fridgeFileFetcher;
    private final BulldozerLogger logger;

    /** Sends a fridge file to the CRM's file manager. Nothing is kept here: the bridge stores no CRM content. */
    public @NonNull CrmFile upload(@NonNull UUID customerId,
                                   @NonNull UUID projectId,
                                   @NonNull UUID connectionId,
                                   @NonNull UUID userId,
                                   @NonNull UUID fridgeId,
                                   @Nullable String fileName,
                                   @Nullable String folderPath) throws NoTokenException {
        // The session first: without a token, the file is not downloaded for nothing.
        var session = this.sessionOpener.open(customerId, projectId, connectionId);
        var gateway = this.gatewayResolver.resolve(session);
        var fridgeFile = this.fridgeFileFetcher.fetch(fridgeId, userId);
        var file = gateway.uploadFile(session, UploadCrmFileBuilder.builder()
                .fileName(fileName == null || fileName.isBlank() ? fridgeFile.fileName() : fileName)
                .contentType(fridgeFile.contentType())
                .content(fridgeFile.content())
                .folderPath(folderPath == null || folderPath.isBlank() ? DEFAULT_FOLDER : folderPath)
                .build());
        this.logger.info(op("CRM-008", customerId, projectId) + "Uploaded file %s from fridge %s on connection %s",
                file.id(), fridgeId, connectionId);
        return file;
    }
}
