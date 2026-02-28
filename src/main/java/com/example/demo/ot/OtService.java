package com.example.demo.ot;

import com.example.demo.domain.Document;
import com.example.demo.service.DocumentService;
import com.example.demo.websocket.OperationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class OtService {

    private final DocumentService documentService;

    private final Map<String, List<OperationWithVersion>> documentOperations = new ConcurrentHashMap<>();

    public record OperationWithVersion(OperationDTO op, int version) {}

    public int getServerVersion(String documentId) {
        Document doc = documentService.getDocument(documentId).orElseThrow();
        return doc.getVersion();
    }

    public synchronized OperationDTO processOperation(String documentId, OperationDTO incomingOp, int clientVersion) {
        Document doc = documentService.getDocument(documentId).orElseThrow();
        int serverVersion = doc.getVersion();

        List<OperationWithVersion> history = documentOperations.computeIfAbsent(documentId, k -> new ArrayList<>());

        OperationDTO transformedOp = incomingOp;

        if (clientVersion < serverVersion) {
            for (OperationWithVersion pastOpWrapper : history) {
                if (pastOpWrapper.version >= clientVersion) {
                    transformedOp = transform(transformedOp, pastOpWrapper.op);
                }
            }
        }

        applyOperation(doc, transformedOp);

        doc.setVersion(serverVersion + 1);
        documentService.updateDocument(doc);

        history.add(new OperationWithVersion(transformedOp, serverVersion));

        return transformedOp;
    }

    private void applyOperation(Document doc, OperationDTO op) {
        String content = doc.getContent();
        if (content == null) content = "";

        if ("insert".equals(op.getType())) {
            int pos = Math.min(op.getPosition(), content.length());
            String newContent = content.substring(0, pos) + op.getText() + content.substring(pos);
            doc.setContent(newContent);
        } else if ("delete".equals(op.getType())) {
            int pos = Math.min(op.getPosition(), content.length());
            int len = Math.min(op.getLength(), content.length() - pos);
            String newContent = content.substring(0, pos) + content.substring(pos + len);
            doc.setContent(newContent);
        }
    }

    private OperationDTO transform(OperationDTO op1, OperationDTO op2) {
        OperationDTO result = new OperationDTO();
        result.setType(op1.getType());
        result.setText(op1.getText());
        result.setLength(op1.getLength());
        result.setPosition(op1.getPosition());

        if ("insert".equals(op1.getType()) && "insert".equals(op2.getType())) {
            if (op1.getPosition() < op2.getPosition()) {
                // p1 < p2
            } else if (op1.getPosition() > op2.getPosition()) {
                result.setPosition(op1.getPosition() + op2.getText().length());
            } else {
                result.setPosition(op1.getPosition() + op2.getText().length());
            }
        } else if ("insert".equals(op1.getType()) && "delete".equals(op2.getType())) {
            if (op1.getPosition() <= op2.getPosition()) {
                // p1 <= p2
            } else if (op1.getPosition() > op2.getPosition()) {
                int overlap = op1.getPosition() - op2.getPosition();
                if (overlap > op2.getLength()) {
                    result.setPosition(op1.getPosition() - op2.getLength());
                } else {
                    result.setPosition(op2.getPosition());
                }
            }
        } else if ("delete".equals(op1.getType()) && "insert".equals(op2.getType())) {
            if (op1.getPosition() < op2.getPosition()) {
                int overlap = op1.getPosition() + op1.getLength() - op2.getPosition();
                if (overlap > 0) {
                    result.setLength(op1.getLength() + op2.getText().length());
                }
            } else {
                result.setPosition(op1.getPosition() + op2.getText().length());
            }
        } else if ("delete".equals(op1.getType()) && "delete".equals(op2.getType())) {
            if (op1.getPosition() < op2.getPosition()) {
                int overlap = op1.getPosition() + op1.getLength() - op2.getPosition();
                if (overlap > 0) {
                    if (overlap >= op2.getLength()) {
                        result.setLength(op1.getLength() - op2.getLength());
                    } else {
                        result.setLength(op1.getLength() - overlap);
                    }
                }
            } else if (op1.getPosition() > op2.getPosition()) {
                int overlap = op2.getPosition() + op2.getLength() - op1.getPosition();
                if (overlap > 0) {
                    if (overlap >= op1.getLength()) {
                        result.setLength(0);
                    } else {
                        result.setPosition(op2.getPosition());
                        result.setLength(op1.getLength() - overlap);
                    }
                } else {
                    result.setPosition(op1.getPosition() - op2.getLength());
                }
            } else {
                if (op1.getLength() > op2.getLength()) {
                    result.setLength(op1.getLength() - op2.getLength());
                } else {
                    result.setLength(0);
                }
            }
        }

        return result;
    }
}
