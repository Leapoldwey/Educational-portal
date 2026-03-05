package org.example.tutorservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.dto.attachment.AttachmentCompleteRequest;
import org.example.tutorservice.dto.attachment.AttachmentCompleteResponse;
import org.example.tutorservice.dto.attachment.AttachmentInitRequest;
import org.example.tutorservice.dto.attachment.AttachmentInitResponse;
import org.example.tutorservice.dto.credential.*;
import org.example.tutorservice.service.AttachmentService;
import org.example.tutorservice.service.TutorCredentialService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/credentials")
@Tag(name = "Учёные степени", description = "Дипломы и сертификаты репетиторов")
public class TutorCredentialController {
    private final AttachmentService attachmentService;
    private final TutorCredentialService tutorCredentialService;

    @PostMapping("/attachments/init")
    public ResponseEntity<AttachmentInitResponse> init(@AuthenticationPrincipal Jwt jwt,
                                                       @Valid @RequestBody AttachmentInitRequest request,
                                                       BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(attachmentService.initFile(
                UUID.fromString(jwt.getSubject()),
                request),
                HttpStatus.CREATED
        );
    }

    @PostMapping("/attachments/complete")
    public ResponseEntity<AttachmentCompleteResponse> complete(@AuthenticationPrincipal Jwt jwt,
                                                               @Valid @RequestBody AttachmentCompleteRequest req,
                                                               BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(attachmentService.completeInitFile(
                UUID.fromString(jwt.getSubject()),
                req),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/{credentialId}/open")
    public ResponseEntity<Void> openCredential(@PathVariable("credentialId") UUID credentialId) {

        String url = attachmentService.openCredentialById(credentialId);

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(url))
                .build();
    }

    @GetMapping("/{credentialId}/download")
    public ResponseEntity<StreamingResponseBody> downloadCredential(@PathVariable("credentialId") UUID credentialId) {
        DownloadMaterialResult result = attachmentService
                .downloadMaterial(credentialId);

        return new ResponseEntity<>(result.body(), result.headers(), HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<CreatedTutorCredential> create(@AuthenticationPrincipal Jwt jwt,
                                                         @Valid
                                                         @RequestBody CreatingTutorCredential creatingTutorCredential,
                                                         BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(tutorCredentialService.create(
                UUID.fromString(jwt.getSubject()),
                creatingTutorCredential),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<UpdatedTutorCredential> update(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable("id") UUID id,
                                                         @Valid
                                                         @RequestBody UpdatingTutorCredential updatingTutorCredential,
                                                         BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(tutorCredentialService.update(
                UUID.fromString(jwt.getSubject()),
                isAdmin(jwt),
                id,
                updatingTutorCredential),
                HttpStatus.OK
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<TutorCredentialDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(tutorCredentialService.findById(id), HttpStatus.OK);
    }

    @GetMapping("/tutor/{id}")
    public ResponseEntity<Page<TutorCredentialDto>> findAllByTutorId(@PathVariable("id") UUID id,
            @PageableDefault(size = 20, sort = "uploadedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(tutorCredentialService.findAllByTutorId(id, pageable), HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable("id") UUID id) {
        tutorCredentialService.deleteById(UUID.fromString(jwt.getSubject()), isAdmin(jwt), id);

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    private boolean isAdmin(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            return false;
        }

        return roles.stream()
                .anyMatch(r -> r.equals("ROLE_ADMIN") || r.equals("ROLE_SUPERADMIN")
        );
    }
}
