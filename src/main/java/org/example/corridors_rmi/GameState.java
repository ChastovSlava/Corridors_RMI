package org.example.corridors_rmi;

import java.io.Serializable;

public class GameState implements Serializable {
    private Cell[][] grid;
    private Player currentPlayer;
    private int redScore;
    private int blueScore;
    private boolean hasBonusMove;
    private boolean gameFinished;
    private Player winner;
    private int size;

    public GameState(Cell[][] grid, Player currentPlayer, int redScore,
                     int blueScore, boolean hasBonusMove,
                     boolean gameFinished, Player winner, int size) {
        this.size = size;
        this.currentPlayer = currentPlayer;
        this.redScore = redScore;
        this.blueScore = blueScore;
        this.hasBonusMove = hasBonusMove;
        this.gameFinished = gameFinished;
        this.winner = winner;

        this.grid = new Cell[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                Cell original = grid[i][j];
                Cell copy = new Cell();
                copy.top = original.top;
                copy.right = original.right;
                copy.bottom = original.bottom;
                copy.left = original.left;
                copy.owner = original.owner;
                this.grid[i][j] = copy;
            }
        }
    }

    public Cell[][] getGrid() { return grid; }
    public Player getCurrentPlayer() { return currentPlayer; }
    public int getRedScore() { return redScore; }
    public int getBlueScore() { return blueScore; }
    public boolean hasBonusMove() { return hasBonusMove; }
    public boolean isGameFinished() { return gameFinished; }
    public Player getWinner() { return winner; }
    public int getSize() { return size; }
}