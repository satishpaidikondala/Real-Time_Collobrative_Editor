package com.example.demo.websocket;

import lombok.Data;
import java.util.List;

@Data
public class MessageDTO {
    private String type;
    
    // JOIN / LEAVE / CURSOR / OPERATION
    private String documentId;
    private String userId;
    private String username;
    
    // CURSOR
    private Integer position;
    
    // OPERATION (Client)
    private OperationDTO operation;
    private Integer clientVersion;
    
    // OPERATION (Server Broadcast)
    private Integer serverVersion;
    
    // INIT
    private String content;
    private Integer version;
    private List<UserDTO> users;
}
