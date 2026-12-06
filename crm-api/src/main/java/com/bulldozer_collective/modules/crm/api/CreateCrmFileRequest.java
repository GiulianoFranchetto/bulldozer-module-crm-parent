package com.bulldozer_collective.modules.crm.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * @param fridgeId   the fridge file to send, uploaded by the caller.
 * @param fileName   the file's name in the CRM, extension included; the fridge file's own name when absent.
 * @param folderPath the CRM folder to put it in, created if missing; {@code /bulldozer} when absent.
 */
public record CreateCrmFileRequest(@NonNull @NotNull UUID fridgeId,
                                   @Nullable @Size(max = CrmConstraints.SHORT_TEXT) String fileName,
                                   @Nullable @Size(max = CrmConstraints.SHORT_TEXT)
                                   @Pattern(regexp = "/.*", message = "must start with '/'") String folderPath) {
}
