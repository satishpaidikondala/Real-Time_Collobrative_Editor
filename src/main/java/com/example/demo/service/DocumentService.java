package com.example.demo.service;

import com.example.demo.domain.Document;
import com.example.demo.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DocumentService {
    
    private final DocumentRepository documentRepository;
    
    @Transactional
    public Document createDocument(String title, String content) {
        Document document = new Document();
        document.setTitle(title);
        document.setContent(content);
        document.setVersion(0);
        return documentRepository.save(document);
    }
    
    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }
    
    public Optional<Document> getDocument(String id) {
        return documentRepository.findById(id);
    }
    
    @Transactional
    public void deleteDocument(String id) {
        documentRepository.deleteById(id);
    }
    
    @Transactional
    public Document updateDocument(Document document) {
        return documentRepository.save(document);
    }
}
