package com.bulldozer_collective.modules.crm.files.services;

import com.bulldozer_collective.modules.fridge.api.GetFridgeUrlResponse;
import com.bulldozer_collective.modules.fridge.api.clients.InternalGetFridgeUrlClient;
import com.bulldozer_collective.shared.exceptions.ForbiddenException;
import com.bulldozer_collective.shared.exceptions.InternalException;
import com.bulldozer_collective.shared.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.UUID;

/**
 * Reads a fridge file: its name and type from the fridge module, then its bytes from the presigned URL. Owner-only:
 * the fridge answers 403 when {@code requesterId} did not upload it. The presigned URL is a credential: never logged.
 */
@Service
@RequiredArgsConstructor
public class FridgeFileFetcher {

    /** Larger files are refused: they are held in memory on their way to the CRM. */
    static final int MAX_BYTES = 20 * 1024 * 1024;

    private final RestTemplate restTemplate;

    public record FridgeFile(@NonNull String fileName, @NonNull String contentType, byte @NonNull [] content) {
    }

    public @NonNull FridgeFile fetch(@NonNull UUID fridgeId, @NonNull UUID requesterId) {
        GetFridgeUrlResponse response;
        try {
            response = InternalGetFridgeUrlClient.builder()
                    .fridgeId(fridgeId)
                    .requesterId(requesterId)
                    .build()
                    .execute();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == 403) {
                throw new ForbiddenException();
            }
            if (e.getStatusCode().value() == 404) {
                throw new NotFoundException("Fridge file not found: " + fridgeId);
            }
            throw e;
        }
        if (response == null) {
            throw new NotFoundException("Fridge file not found: " + fridgeId);
        }
        byte[] content;
        try {
            // URI.create: the presigned query string is already encoded, and its signature breaks if re-encoded.
            content = this.restTemplate.execute(URI.create(response.url()), HttpMethod.GET, null,
                    download -> download.getBody().readNBytes(MAX_BYTES + 1));
        } catch (RestClientException e) {
            // Its message carries the presigned URL, which the exception handlers would log: dropped, cause too.
            throw new InternalException("Could not download fridge file " + fridgeId);
        }
        if (content == null || content.length > MAX_BYTES) {
            throw new IllegalArgumentException(content == null ? "fridgeId: the fridge file is empty"
                    : "fridgeId: the file is larger than %d MB".formatted(MAX_BYTES / 1024 / 1024));
        }
        return new FridgeFile(response.fileName(), response.contentType(), content);
    }
}
