package com.bulldozer_collective.modules.crm.files.controllers;

import com.bulldozer_collective.modules.crm.api.CreateCrmFileRequest;
import com.bulldozer_collective.modules.crm.api.CreateCrmFileResponse;
import com.bulldozer_collective.modules.crm.files.security.CreateCrmFileAccessChecker;
import com.bulldozer_collective.modules.crm.files.services.CrmFileFactory;
import com.bulldozer_collective.modules.crm.gateway.NoTokenException;
import com.bulldozer_collective.security.annotations.JwtRequestContext;
import com.bulldozer_collective.security.resolvers.RequestContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/crm/{connectionId}/files")
public class CreateCrmFileController {

    private final CrmFileFactory factory;
    private final CreateCrmFileAccessChecker accessChecker;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateCrmFileResponse create(@JwtRequestContext RequestContext context,
                                        @PathVariable @NonNull UUID connectionId,
                                        @Valid @RequestBody @NonNull CreateCrmFileRequest request) throws NoTokenException {
        this.accessChecker.checkAccess(context);
        var file = this.factory.upload(
                Objects.requireNonNull(context.targetCustomerId()),
                Objects.requireNonNull(context.projectId()),
                connectionId,
                Objects.requireNonNull(context.userId()),
                request.fridgeId(),
                request.fileName(),
                request.folderPath());
        return new CreateCrmFileResponse(file);
    }
}
