package org.example.corridors_rmi;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class GameLogic extends UnicastRemoteObject implements GameService {
    private Cell[][] grid;
    private Player currentPlayer;
    private Player winner;
    private boolean gameFinished;
    private int redScore;
    private int blueScore;
    private boolean bonusMove;
    private final int size;

    private Map<String, Player> clients = new ConcurrentHashMap<>();
    private Player redPlayer = null;
    private Player bluePlayer = null;
    private Random random = new Random();

    public GameLogic(int size) throws RemoteException {
        super();
        this.size = size;
        resetGame();
    }

    @Override
    public synchronized GameState getGameState() {
        return new GameState(grid, currentPlayer, redScore, blueScore,
                bonusMove, gameFinished, winner, size);
    }

    @Override
    public synchronized MoveResult makeMove(int row, int col, String side, String clientId) {
        if (gameFinished || row < 0 || row >= size || col < 0 || col >= size) {
            return new MoveResult(false, "Недопустимый ход", getGameState(), null);
        }

        Player clientPlayer = clients.get(clientId);
        if (clientPlayer == null) {
            return new MoveResult(false, "Клиент не зарегистрирован", getGameState(), null);
        }

        if (clientPlayer != currentPlayer) {
            return new MoveResult(false, "Сейчас ходит другой игрок", getGameState(), clientPlayer);
        }

        Cell cell = grid[row][col];
        boolean moveMade = false;

        switch (side) {
            case "top":
                if (cell.top == LineState.EMPTY) {
                    cell.top = (currentPlayer == Player.RED) ? LineState.RED : LineState.BLUE;
                    moveMade = true;
                    if (row > 0) {
                        grid[row-1][col].bottom = cell.top;
                    }
                }
                break;
            case "right":
                if (cell.right == LineState.EMPTY) {
                    cell.right = (currentPlayer == Player.RED) ? LineState.RED : LineState.BLUE;
                    moveMade = true;
                    if (col < size-1) {
                        grid[row][col+1].left = cell.right;
                    }
                }
                break;
            case "bottom":
                if (cell.bottom == LineState.EMPTY) {
                    cell.bottom = (currentPlayer == Player.RED) ? LineState.RED : LineState.BLUE;
                    moveMade = true;
                    if (row < size-1) {
                        grid[row+1][col].top = cell.bottom;
                    }
                }
                break;
            case "left":
                if (cell.left == LineState.EMPTY) {
                    cell.left = (currentPlayer == Player.RED) ? LineState.RED : LineState.BLUE;
                    moveMade = true;
                    if (col > 0) {
                        grid[row][col-1].right = cell.left;
                    }
                }
                break;
        }

        if (moveMade) {
            checkCompletedCells();

            if (!bonusMove) {
                currentPlayer = (currentPlayer == Player.RED) ? Player.BLUE : Player.RED;
            } else {
                bonusMove = false;
            }

            checkGameFinished();

            return new MoveResult(true, "Ход выполнен", getGameState(), clientPlayer);
        }

        return new MoveResult(false, "Сторона уже закрашена", getGameState(), clientPlayer);
    }

    private void checkCompletedCells() {
        boolean cellCompleted = false;

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                Cell cell = grid[i][j];
                if (cell.isCompleted() && cell.owner == Player.NONE) {
                    cell.owner = currentPlayer;
                    if (currentPlayer == Player.RED) {
                        redScore++;
                    } else {
                        blueScore++;
                    }
                    cellCompleted = true;
                }
            }
        }

        if (cellCompleted) {
            bonusMove = true;
        }
    }

    private void checkGameFinished() {
        boolean allLinesFilled = true;

        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                Cell cell = grid[i][j];
                if (cell.top == LineState.EMPTY ||
                        cell.right == LineState.EMPTY ||
                        cell.bottom == LineState.EMPTY ||
                        cell.left == LineState.EMPTY) {
                    allLinesFilled = false;
                    break;
                }
            }
            if (!allLinesFilled) break;
        }

        if (allLinesFilled) {
            gameFinished = true;
            winner = (redScore > blueScore) ? Player.RED :
                    (blueScore > redScore) ? Player.BLUE : Player.NONE;
        }
    }

    @Override
    public synchronized void resetGame() {
        grid = new Cell[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                grid[i][j] = new Cell();
            }
        }
        currentPlayer = Player.RED;
        redScore = 0;
        blueScore = 0;
        bonusMove = false;
        gameFinished = false;
        winner = Player.NONE;
    }

    @Override
    public synchronized ClientRegistration registerClient(Player preferredPlayer) {
        String clientId = generateClientId();

        if (preferredPlayer != Player.NONE) {
            if (preferredPlayer == Player.RED && redPlayer == null) {
                redPlayer = Player.RED;
                clients.put(clientId, Player.RED);
                return new ClientRegistration(true, "Зарегистрирован как красный игрок", Player.RED, clientId);
            } else if (preferredPlayer == Player.BLUE && bluePlayer == null) {
                bluePlayer = Player.BLUE;
                clients.put(clientId, Player.BLUE);
                return new ClientRegistration(true, "Зарегистрирован как синий игрок", Player.BLUE, clientId);
            } else {
                return new ClientRegistration(false, "Выбранный игрок уже занят", Player.NONE, null);
            }
        }

        List<Player> availablePlayers = new ArrayList<>();
        if (redPlayer == null) availablePlayers.add(Player.RED);
        if (bluePlayer == null) availablePlayers.add(Player.BLUE);

        if (availablePlayers.isEmpty()) {
            return new ClientRegistration(false, "Все игроки заняты", Player.NONE, null);
        }

        Player assignedPlayer = availablePlayers.get(random.nextInt(availablePlayers.size()));
        if (assignedPlayer == Player.RED) {
            redPlayer = Player.RED;
        } else {
            bluePlayer = Player.BLUE;
        }

        clients.put(clientId, assignedPlayer);
        return new ClientRegistration(true, "Зарегистрирован как " +
                (assignedPlayer == Player.RED ? "красный" : "синий") + " игрок",
                assignedPlayer, clientId);
    }

    @Override
    public synchronized void unregisterClient(String clientId) {
        Player player = clients.remove(clientId);
        if (player == Player.RED) {
            redPlayer = null;
        } else if (player == Player.BLUE) {
            bluePlayer = null;
        }
    }

    @Override
    public synchronized boolean isPlayerAvailable(Player player) {
        if (player == Player.RED) {
            return redPlayer == null;
        } else if (player == Player.BLUE) {
            return bluePlayer == null;
        }
        return false;
    }

    private String generateClientId() {
        return "CLIENT_" + System.currentTimeMillis() + "_" + random.nextInt(1000);
    }
}