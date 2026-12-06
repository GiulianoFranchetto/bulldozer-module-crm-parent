package com.bulldozer_collective.modules.crm.files.services;

import lombok.Builder;
import org.jspecify.annotations.NonNull;

/**
 * A file to put in the CRM's file manager, public and indexable.
 *
 * @param fileName   its name, extension included.
 * @param folderPath the folder, starting with {@code /}.
 */
@Builder
public record UploadCrmFileBuilder(@NonNull String fileName,
                                   @NonNull String contentType,
                                   byte @NonNull [] content,
                                   @NonNull String folderPath) {
}
