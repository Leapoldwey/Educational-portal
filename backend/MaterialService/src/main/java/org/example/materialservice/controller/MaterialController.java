package org.example.materialservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.materialservice.dto.attachment.AttachmentCompleteRequest;
import org.example.materialservice.dto.attachment.AttachmentCompleteResponse;
import org.example.materialservice.dto.attachment.AttachmentInitRequest;
import org.example.materialservice.dto.attachment.AttachmentInitResponse;
import org.example.materialservice.dto.material.*;
import org.example.materialservice.dto.recipient.CreatedMaterialRecipient;
import org.example.materialservice.dto.recipient.CreatingMaterialRecipient;
import org.example.materialservice.dto.recipient.MaterialRecipientDto;
import org.example.materialservice.enums.ActorType;
import org.example.materialservice.service.AttachmentService;
import org.example.materialservice.service.MaterialRecipientService;
import org.example.materialservice.service.MaterialService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/materials")
@Tag(name = "Учебные материалы", description = "Загрузка, назначение, просмотр материалов")
public class MaterialController {
    private final MaterialService materialService;
    private final AttachmentService attachmentService;
    private final MaterialRecipientService materialRecipientService;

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

    @GetMapping("/{materialId}/open")
    public ResponseEntity<Void> openMaterial(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable("materialId") UUID materialId,
                                             @RequestHeader("X-Actor-Type") ActorType actorType) {

        String url = attachmentService.openMaterialById(
                materialId,
                UUID.fromString(jwt.getSubject()),
                actorType,
                isAdmin(jwt));

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(url))
                .build();
    }

    @GetMapping("/{materialId}/url")
    public ResponseEntity<Map<String,String>> getUrl(@AuthenticationPrincipal Jwt jwt,
                                                     @PathVariable("materialId") UUID materialId,
                                                     @RequestHeader("X-Actor-Type") ActorType actorType) {
        String url = attachmentService.openMaterialById(
                materialId,
                UUID.fromString(jwt.getSubject()),
                actorType,
                isAdmin(jwt));
        return ResponseEntity.ok(Map.of("url", url));
    }

    @GetMapping("/{materialId}/download")
    public ResponseEntity<StreamingResponseBody> downloadMaterial(@AuthenticationPrincipal Jwt jwt,
                                                                  @PathVariable("materialId") UUID materialId,
                                                                  @RequestHeader("X-Actor-Type") ActorType actorType) {
        DownloadMaterialResult result = attachmentService
                .downloadMaterial(materialId, UUID.fromString(jwt.getSubject()), actorType, isAdmin(jwt));

        return new ResponseEntity<>(result.body(), result.headers(), HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<CreatedMaterial> create(@AuthenticationPrincipal Jwt jwt,
                                                  @Valid
                                                  @RequestBody CreatingMaterial creatingMaterial,
                                                  BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(materialService.create(
                UUID.fromString(jwt.getSubject()),
                creatingMaterial),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{materialId}")
    public ResponseEntity<UpdatedMaterial> update(@AuthenticationPrincipal Jwt jwt,
                                                  @PathVariable("materialId") UUID materialId,
                                                  @Valid
                                                  @RequestBody UpdatingMaterial updatingMaterial,
                                                  BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(materialService.updateById(
                materialId,
                UUID.fromString(jwt.getSubject()),
                updatingMaterial),
                HttpStatus.OK
        );
    }

    @GetMapping("/{materialId}")
    public ResponseEntity<MaterialDto> findById(@AuthenticationPrincipal Jwt jwt,
                                                @PathVariable("materialId") UUID materialId,
                                                @RequestHeader("X-Actor-Type") ActorType actorType) {
        return new ResponseEntity<>(materialService.findById(
                materialId,
                UUID.fromString(jwt.getSubject()),
                actorType,
                isAdmin(jwt)),
                HttpStatus.OK
        );
    }

    @GetMapping
    public ResponseEntity<Page<MaterialDto>> findAll(
            @AuthenticationPrincipal Jwt jwt, @RequestHeader("X-Actor-Type") ActorType actorType,
            @PageableDefault(size = 20, sort = "assignedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(materialService.findAll(
                UUID.fromString(jwt.getSubject()),
                actorType,
                pageable),
                HttpStatus.OK
        );
    }

    @GetMapping("/by-tutor/{tutorId}")
    public ResponseEntity<Page<MaterialDto>> findAllByTutor(
            @AuthenticationPrincipal Jwt jwt, @PathVariable("tutorId") UUID tutorId,
            @PageableDefault(size = 20, sort = "createdAt",  direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(materialService.findAllByTutorId(
                UUID.fromString(jwt.getSubject()),
                tutorId,
                pageable),
                HttpStatus.OK
        );
    }

    @DeleteMapping("/{materialId}")
    public ResponseEntity<Void> deleteById(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable("materialId") UUID materialId) {
        materialService.deleteById(materialId, UUID.fromString(jwt.getSubject()), isAdmin(jwt));

        return ResponseEntity.noContent().build();
    }


    @PostMapping("/assign-recipient")
    public ResponseEntity<List<CreatedMaterialRecipient>> addMaterialRecipient(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatingMaterialRecipient dto,
            BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(materialRecipientService.addRecipient(
                UUID.fromString(jwt.getSubject()),
                dto),
                HttpStatus.CREATED
        );
    }

    @DeleteMapping("/{materialId}/{recipientId}")
    public ResponseEntity<Void> deleteMaterialRecipientById(@AuthenticationPrincipal Jwt jwt,
                                                            @PathVariable("materialId") UUID materialId,
                                                            @PathVariable("recipientId") UUID recipientId) {
        materialRecipientService.removeRecipientById(UUID.fromString(jwt.getSubject()), recipientId, materialId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/recipients/{recipientId}")
    public ResponseEntity<MaterialRecipientDto> findRecipientById(@AuthenticationPrincipal Jwt jwt,
                                                                  @PathVariable("recipientId") UUID recipientId) {
        return new ResponseEntity<>(materialRecipientService.findById(
                UUID.fromString(jwt.getSubject()),
                recipientId),
                HttpStatus.OK
        );
    }

    @GetMapping("/{materialId}/recipients")
    public ResponseEntity<Page<MaterialRecipientDto>> findAllByMaterialId(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("materialId") UUID materialId,
            @PageableDefault(size = 20, sort = "assignedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(materialRecipientService.findByMaterialId(
                UUID.fromString(jwt.getSubject()),
                materialId,
                pageable),
                HttpStatus.OK
        );
    }

    @PostMapping("/{materialId}/mark-seen")
    public ResponseEntity<Void> markSeenById(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable("materialId") UUID materialId) {
        materialRecipientService.markSeen(UUID.fromString(jwt.getSubject()), materialId);

        return ResponseEntity.noContent().build();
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
