package org.example.corridors_rmi;

import java.io.Serializable;

public class ClientRegistration implements Serializable {
    private boolean success;
    private String message;
    private Player assignedPlayer;
    private String clientId;

    public ClientRegistration(boolean success, String message, Player assignedPlayer, String clientId) {
        this.success = success;
        this.message = message;
        this.assignedPlayer = assignedPlayer;
        this.clientId = clientId;
    }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public Player getAssignedPlayer() { return assignedPlayer; }
    public String getClientId() { return clientId; }
}