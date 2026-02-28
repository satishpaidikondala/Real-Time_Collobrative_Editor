package com.example.demo.controller;

import com.example.demo.domain.Document;
import com.example.demo.service.DocumentService;
import com.example.demo.websocket.CollaborationHandler;
import com.example.demo.websocket.UserDTO;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DocumentController {

    private final DocumentService documentService;
    private final CollaborationHandler collaborationHandler;

    @PostMapping
    public ResponseEntity<DocumentResponse> createDocument(@RequestBody CreateDocumentRequest request) {
        Document doc = documentService.createDocument(request.getTitle(), request.getContent());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(doc));
    }

    @GetMapping
    public ResponseEntity<List<DocumentListResponse>> getAllDocuments() {
        List<DocumentListResponse> response = documentService.getAllDocuments().stream()
                .map(doc -> new DocumentListResponse(doc.getId(), doc.getTitle()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<DocumentResponse> getDocument(@PathVariable String documentId) {
        return documentService.getDocument(documentId)
                .map(doc -> ResponseEntity.ok(toResponse(doc)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{documentId}/users")
    public ResponseEntity<List<UserDTO>> getActiveUsers(@PathVariable String documentId) {
        return ResponseEntity.ok(collaborationHandler.getActiveUsers(documentId));
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String documentId) {
        documentService.deleteDocument(documentId);
        return ResponseEntity.noContent().build();
    }

    private DocumentResponse toResponse(Document doc) {
        return new DocumentResponse(doc.getId(), doc.getTitle(), doc.getContent(), doc.getVersion());
    }

    @Data
    public static class CreateDocumentRequest {
        private String title;
        private String content;
    }

    @Data
    public static class DocumentResponse {
        private final String id;
        private final String title;
        private final String content;
        private final int version;
    }

    @Data
    public static class DocumentListResponse {
        private final String id;
        private final String title;
    }
}
