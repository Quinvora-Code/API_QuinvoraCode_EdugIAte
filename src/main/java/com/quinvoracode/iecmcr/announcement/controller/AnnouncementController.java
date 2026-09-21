package com.quinvoracode.iecmcr.announcement.controller;

import com.quinvoracode.iecmcr.announcement.dto.AnnouncementRequest;
import com.quinvoracode.iecmcr.announcement.dto.AnnouncementResponse;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementAudience;
import com.quinvoracode.iecmcr.announcement.enums.AnnouncementStatus;
import com.quinvoracode.iecmcr.announcement.service.AnnouncementService;
import com.quinvoracode.iecmcr.shared.dto.MessageResponse;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Anuncios")
@RestController
@RequestMapping("/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementService announcementService;

    @Operation(summary = "Anuncios visibles para el usuario autenticado")
    @GetMapping("/feed")
    public ResponseEntity<PageResponse<AnnouncementResponse>> feed(
            @PageableDefault(size = 20, sort = {"pinned", "publishedAt"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(announcementService.feed(pageable));
    }

    @Operation(summary = "Anuncios administrados por secretaria y direccion")
    @GetMapping
    @PreAuthorize("@access.canView('ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<PageResponse<AnnouncementResponse>> manage(
            @RequestParam(required = false) AnnouncementStatus status,
            @RequestParam(required = false) AnnouncementAudience audience,
            @PageableDefault(size = 20, sort = "publishedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(announcementService.manage(status, audience, pageable));
    }

    @Operation(summary = "Anuncios publicados por el usuario autenticado")
    @GetMapping("/mine")
    @PreAuthorize("@access.canViewAny('TEACHER_ANNOUNCEMENTS', 'ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<PageResponse<AnnouncementResponse>> mine(
            @RequestParam(required = false) AnnouncementStatus status,
            @PageableDefault(size = 20, sort = "publishedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(announcementService.mine(status, pageable));
    }

    @Operation(summary = "Detalle de un anuncio")
    @GetMapping("/{announcementId}")
    public ResponseEntity<AnnouncementResponse> get(@PathVariable Long announcementId) {
        return ResponseEntity.ok(announcementService.get(announcementId));
    }

    @Operation(summary = "Crea un anuncio en borrador")
    @PostMapping
    @PreAuthorize("@access.canCreateAny('TEACHER_ANNOUNCEMENTS', 'ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<AnnouncementResponse> create(@Valid @RequestBody AnnouncementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(announcementService.create(request));
    }

    @Operation(summary = "Actualiza un anuncio")
    @PutMapping("/{announcementId}")
    @PreAuthorize("@access.canUpdateAny('TEACHER_ANNOUNCEMENTS', 'ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<AnnouncementResponse> update(@PathVariable Long announcementId,
                                                       @Valid @RequestBody AnnouncementRequest request) {
        return ResponseEntity.ok(announcementService.update(announcementId, request));
    }

    @Operation(summary = "Publica un anuncio")
    @PatchMapping("/{announcementId}/publish")
    @PreAuthorize("@access.canUpdateAny('TEACHER_ANNOUNCEMENTS', 'ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<AnnouncementResponse> publish(@PathVariable Long announcementId) {
        return ResponseEntity.ok(announcementService.publish(announcementId));
    }

    @Operation(summary = "Archiva un anuncio")
    @PatchMapping("/{announcementId}/archive")
    @PreAuthorize("@access.canUpdateAny('TEACHER_ANNOUNCEMENTS', 'ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<AnnouncementResponse> archive(@PathVariable Long announcementId) {
        return ResponseEntity.ok(announcementService.archive(announcementId));
    }

    @Operation(summary = "Carga la imagen opcional del anuncio")
    @PostMapping(value = "/{announcementId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@access.canUpdateAny('TEACHER_ANNOUNCEMENTS', 'ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<AnnouncementResponse> uploadImage(@PathVariable Long announcementId,
                                                            @RequestPart("image") MultipartFile image) {
        return ResponseEntity.ok(announcementService.uploadImage(announcementId, image));
    }

    @Operation(summary = "Elimina la imagen del anuncio")
    @DeleteMapping("/{announcementId}/image")
    @PreAuthorize("@access.canUpdateAny('TEACHER_ANNOUNCEMENTS', 'ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<MessageResponse> removeImage(@PathVariable Long announcementId) {
        announcementService.removeImage(announcementId);
        return ResponseEntity.ok(MessageResponse.of("Imagen eliminada"));
    }

    @Operation(summary = "Marca un anuncio como leido")
    @PatchMapping("/{announcementId}/read")
    public ResponseEntity<MessageResponse> markAsRead(@PathVariable Long announcementId) {
        announcementService.markAsRead(announcementId);
        return ResponseEntity.ok(MessageResponse.of("Anuncio marcado como leido"));
    }

    @Operation(summary = "Elimina un anuncio")
    @DeleteMapping("/{announcementId}")
    @PreAuthorize("@access.canDeleteAny('TEACHER_ANNOUNCEMENTS', 'ADMIN_ANNOUNCEMENTS')")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long announcementId) {
        announcementService.delete(announcementId);
        return ResponseEntity.ok(MessageResponse.of("Anuncio eliminado"));
    }
}
