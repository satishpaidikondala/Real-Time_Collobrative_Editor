package com.example.demo.websocket;

import lombok.Data;

@Data
public class OperationDTO {
    private String type; // "insert" or "delete"
    private Integer position;
    private String text; // for insert
    private Integer length; // for delete
}
