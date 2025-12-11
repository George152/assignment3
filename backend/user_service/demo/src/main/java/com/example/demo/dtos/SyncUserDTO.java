package com.example.demo.dtos;

import java.io.Serializable;
import java.util.UUID;

public class SyncUserDTO implements Serializable {
    private String action; // CREATE, DELETE, UPDATE
    private UUID id;
    private String username;

    public SyncUserDTO() {
    }

    public SyncUserDTO(String action, UUID id, String username) {
        this.action = action;
        this.id = id;
        this.username = username;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
