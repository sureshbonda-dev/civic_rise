package com.civicrise.report.controller;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.mongodb.client.gridfs.model.GridFSFile;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/reports/images")
@Tag(name = "Report images", description = "Upload and display photos attached to civic reports.")
@SecurityRequirement(name = "bearerAuth")
public class ReportImageController {
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            MediaType.IMAGE_JPEG_VALUE,
            MediaType.IMAGE_PNG_VALUE,
            "image/webp");

    private final GridFsTemplate gridFsTemplate;

    public ReportImageController(GridFsTemplate gridFsTemplate) {
        this.gridFsTemplate = gridFsTemplate;
    }

    @Operation(summary = "Upload a report photo", description = "Accepts a JPG, PNG, or WebP multipart file up to 5 MB and returns its photo URL.")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Image stored."),
            @ApiResponse(responseCode = "400", description = "No image was supplied."),
            @ApiResponse(responseCode = "413", description = "Image exceeds 5 MB."),
            @ApiResponse(responseCode = "415", description = "Image type is unsupported.")})
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> upload(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an image before uploading.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Images must be 5 MB or smaller.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Use a JPG, PNG, or WebP image.");
        }

        String extension = switch (contentType.toLowerCase()) {
            case MediaType.IMAGE_JPEG_VALUE -> ".jpg";
            case MediaType.IMAGE_PNG_VALUE -> ".png";
            default -> ".webp";
        };
        String storedName = UUID.randomUUID() + extension;
        Document metadata = new Document("contentType", contentType.toLowerCase())
                .append("reporterId", jwt.getSubject());
        ObjectId id = gridFsTemplate.store(file.getInputStream(), storedName, contentType.toLowerCase(), metadata);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("photoUrl", "/api/reports/images/" + id.toHexString()));
    }

    @Operation(summary = "Read a report photo", description = "Returns image bytes inline. The owner or an administrator must be authenticated.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Image returned."),
            @ApiResponse(responseCode = "404", description = "Image does not exist or is not visible to this citizen.")})
    @GetMapping("/{id}")
    public ResponseEntity<byte[]> read(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) throws IOException {
        ObjectId objectId;
        try {
            objectId = new ObjectId(id);
        } catch (IllegalArgumentException invalidId) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found.");
        }

        GridFSFile file = gridFsTemplate.findOne(Query.query(Criteria.where("_id").is(objectId)));
        if (file == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found.");
        }

        Document metadata = file.getMetadata();
        String ownerId = metadata == null ? null : metadata.getString("reporterId");
        boolean admin = "ADMIN".equals(jwt.getClaimAsString("role"));
        if (!admin && !jwt.getSubject().equals(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found.");
        }

        String contentType = metadata == null ? null : metadata.getString("contentType");
        MediaType mediaType = MediaType.IMAGE_JPEG;
        if (StringUtils.hasText(contentType) && ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            mediaType = MediaType.parseMediaType(contentType.toLowerCase());
        }
        GridFsResource resource = gridFsTemplate.getResource(file);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(ContentDisposition.inline().filename(file.getFilename()).build());
        headers.setCacheControl(CacheControl.noStore());
        return new ResponseEntity<>(resource.getInputStream().readAllBytes(), headers, HttpStatus.OK);
    }
}
