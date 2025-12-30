package org.example.corridors_rmi;

import java.io.Serializable;

public class MoveResult implements Serializable {
    private boolean success;
    private String message;
    private GameState gameState;
    private Player clientPlayer;

    public MoveResult(boolean success, String message, GameState gameState, Player clientPlayer) {
        this.success = success;
        this.message = message;
        this.gameState = gameState;
        this.clientPlayer = clientPlayer;
    }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public GameState getGameState() { return gameState; }
    public Player getClientPlayer() { return clientPlayer; }
}