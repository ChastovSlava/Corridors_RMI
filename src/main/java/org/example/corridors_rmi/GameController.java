package org.example.corridors_rmi;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import java.rmi.Naming;

public class GameController {
    private static final int GRID_SIZE = 6;
    private static final int CELL_SIZE = 80;
    private static final int LINE_THICKNESS = 4;
    private static final int DOT_SIZE = 8;
    private static final int OWNER_CIRCLE_SIZE = 20;
    private double padding = 20;

    @FXML private Canvas gameCanvas;
    @FXML private Label redScoreLabel;
    @FXML private Label blueScoreLabel;
    @FXML private Label currentPlayerLabel;
    @FXML private Label bonusMoveLabel;
    @FXML private Label gameStatusLabel;
    @FXML private Label playerInfoLabel;

    private GameService gameService;
    private GameState currentState;
    private boolean isPolling = true;
    private String clientId;
    private Player myPlayer;

    @FXML
    public void initialize() {
        showPlayerSelection();
    }

    private void showPlayerSelection() {
        Platform.runLater(() -> {
            try {
                connectToServer();

                boolean redAvailable = gameService.isPlayerAvailable(Player.RED);
                boolean blueAvailable = gameService.isPlayerAvailable(Player.BLUE);

                System.out.println("Доступные игроки:");
                if (redAvailable) System.out.println("1. Красный игрок");
                if (blueAvailable) System.out.println("2. Синий игрок");

                Player selectedPlayer = Player.NONE;
                if (redAvailable) {
                    selectedPlayer = Player.RED;
                } else if (blueAvailable) {
                    selectedPlayer = Player.BLUE;
                } else {
                    System.out.println("Все игроки заняты. Вы будете наблюдателем.");
                }

                if (selectedPlayer != Player.NONE) {
                    ClientRegistration reg = gameService.registerClient(selectedPlayer);
                    if (reg.isSuccess()) {
                        clientId = reg.getClientId();
                        myPlayer = reg.getAssignedPlayer();
                        System.out.println("Вы играете за: " +
                                (myPlayer == Player.RED ? "КРАСНОГО" : "СИНЕГО") + " игрока");

                        playerInfoLabel.setText("Вы: " +
                                (myPlayer == Player.RED ? "Красный игрок" : "Синий игрок"));
                        playerInfoLabel.setTextFill(
                                myPlayer == Player.RED ? Color.RED : Color.BLUE);

                        setupGame();
                    }
                } else {
                    myPlayer = Player.NONE;
                    playerInfoLabel.setText("Вы: Наблюдатель");
                    playerInfoLabel.setTextFill(Color.GRAY);
                    setupGame();
                }

            } catch (Exception e) {
                e.printStackTrace();
                showError("Ошибка подключения к серверу");
            }
        });
    }

    private void connectToServer() throws Exception {
        System.out.println("Подключение к серверу RMI...");
        gameService = (GameService) Naming.lookup("rmi://localhost:1099/GameService");
        System.out.println("Успешно подключено к серверу");
    }

    private void setupGame() {
        try {
            currentState = gameService.getGameState();

            gameCanvas.setOnMouseClicked(this::handleCanvasClick);

            drawGame();
            updateUI();

            startPolling();

        } catch (Exception e) {
            e.printStackTrace();
            showError("Ошибка получения состояния игры");
        }
    }

    private void startPolling() {
        Thread pollingThread = new Thread(() -> {
            while (isPolling) {
                try {
                    Thread.sleep(300);

                    if (gameService != null) {
                        GameState newState = gameService.getGameState();

                        if (isStateChanged(currentState, newState)) {
                            Platform.runLater(() -> {
                                currentState = newState;
                                drawGame();
                                updateUI();
                            });
                        }
                    }
                } catch (Exception e) {
                    System.err.println("Ошибка при опросе сервера: " + e.getMessage());
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException ex) {
                        break;
                    }
                }
            }
        });

        pollingThread.setDaemon(true);
        pollingThread.start();
    }

    private boolean isStateChanged(GameState oldState, GameState newState) {
        if (oldState == null || newState == null) return true;

        if (oldState.getRedScore() != newState.getRedScore() ||
                oldState.getBlueScore() != newState.getBlueScore() ||
                oldState.getCurrentPlayer() != newState.getCurrentPlayer() ||
                oldState.hasBonusMove() != newState.hasBonusMove() ||
                oldState.isGameFinished() != newState.isGameFinished() ||
                oldState.getWinner() != newState.getWinner()) {
            return true;
        }

        Cell[][] oldGrid = oldState.getGrid();
        Cell[][] newGrid = newState.getGrid();

        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                Cell oldCell = oldGrid[i][j];
                Cell newCell = newGrid[i][j];

                if (oldCell.top != newCell.top ||
                        oldCell.right != newCell.right ||
                        oldCell.bottom != newCell.bottom ||
                        oldCell.left != newCell.left ||
                        oldCell.owner != newCell.owner) {
                    return true;
                }
            }
        }

        return false;
    }

    private void handleCanvasClick(MouseEvent event) {
        if (myPlayer == Player.NONE) {
            showError("Вы наблюдатель и не можете ходить");
            return;
        }

        if (currentState == null || currentState.isGameFinished()) {
            return;
        }

        if (currentState.getCurrentPlayer() != myPlayer) {
            showError("Сейчас не ваш ход!");
            return;
        }

        double x = event.getX();
        double y = event.getY();
        double adjustedX = x - padding;
        double adjustedY = y - padding;

        if (adjustedX < 0 || adjustedX >= GRID_SIZE * CELL_SIZE ||
                adjustedY < 0 || adjustedY >= GRID_SIZE * CELL_SIZE) {
            return;
        }

        int col = (int) (adjustedX / CELL_SIZE);
        int row = (int) (adjustedY / CELL_SIZE);

        if (col < 0 || col >= GRID_SIZE || row < 0 || row >= GRID_SIZE) {
            return;
        }

        double cellX = col * CELL_SIZE;
        double cellY = row * CELL_SIZE;
        double relativeX = adjustedX - cellX;
        double relativeY = adjustedY - cellY;

        String side = null;
        int clickMargin = 15;

        if (relativeY < clickMargin) {
            side = "top";
        } else if (relativeY > CELL_SIZE - clickMargin) {
            side = "bottom";
        } else if (relativeX < clickMargin) {
            side = "left";
        } else if (relativeX > CELL_SIZE - clickMargin) {
            side = "right";
        }

        if (side != null) {
            try {
                MoveResult result = gameService.makeMove(row, col, side, clientId);
                if (result.isSuccess()) {
                    currentState = result.getGameState();
                    drawGame();
                    updateUI();
                } else {
                    showError(result.getMessage());
                }
            } catch (Exception e) {
                e.printStackTrace();
                showError("Ошибка при выполнении хода");
            }
        }
    }

    private void drawGame() {
        if (currentState == null) return;

        GraphicsContext gc = gameCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, gameCanvas.getWidth(), gameCanvas.getHeight());

        gc.setFill(Color.WHITE);
        gc.fillRoundRect(0, 0, gameCanvas.getWidth(), gameCanvas.getHeight(), 10, 10);

        drawGridWithPadding(gc);
        drawCellOwners(gc);
    }

    private void drawGridWithPadding(GraphicsContext gc) {
        gc.setFill(Color.BLACK);
        for (int row = 0; row <= GRID_SIZE; row++) {
            for (int col = 0; col <= GRID_SIZE; col++) {
                double x = padding + col * CELL_SIZE;
                double y = padding + row * CELL_SIZE;
                gc.fillOval(x - DOT_SIZE/2, y - DOT_SIZE/2, DOT_SIZE, DOT_SIZE);
            }
        }

        for (int row = 0; row < GRID_SIZE; row++) {
            for (int col = 0; col < GRID_SIZE; col++) {
                drawCell(gc, row, col);
            }
        }
    }

    private void drawCell(GraphicsContext gc, int row, int col) {
        double x = padding + col * CELL_SIZE;
        double y = padding + row * CELL_SIZE;
        Cell cell = currentState.getGrid()[row][col];

        if (cell.top != LineState.EMPTY) {
            gc.setLineWidth(LINE_THICKNESS);
            gc.setStroke(cell.top == LineState.RED ? Color.RED : Color.BLUE);
            gc.strokeLine(x, y, x + CELL_SIZE, y);
        }

        if (cell.right != LineState.EMPTY) {
            gc.setLineWidth(LINE_THICKNESS);
            gc.setStroke(cell.right == LineState.RED ? Color.RED : Color.BLUE);
            gc.strokeLine(x + CELL_SIZE, y, x + CELL_SIZE, y + CELL_SIZE);
        }

        if (cell.bottom != LineState.EMPTY) {
            gc.setLineWidth(LINE_THICKNESS);
            gc.setStroke(cell.bottom == LineState.RED ? Color.RED : Color.BLUE);
            gc.strokeLine(x, y + CELL_SIZE, x + CELL_SIZE, y + CELL_SIZE);
        }

        if (cell.left != LineState.EMPTY) {
            gc.setLineWidth(LINE_THICKNESS);
            gc.setStroke(cell.left == LineState.RED ? Color.RED : Color.BLUE);
            gc.strokeLine(x, y, x, y + CELL_SIZE);
        }
    }

    private void drawCellOwners(GraphicsContext gc) {
        for (int row = 0; row < GRID_SIZE; row++) {
            for (int col = 0; col < GRID_SIZE; col++) {
                Cell cell = currentState.getGrid()[row][col];
                if (cell.owner != Player.NONE) {
                    double centerX = padding + col * CELL_SIZE + CELL_SIZE / 2;
                    double centerY = padding + row * CELL_SIZE + CELL_SIZE / 2;

                    gc.setFill(cell.owner == Player.RED ? Color.RED : Color.BLUE);
                    gc.fillOval(centerX - OWNER_CIRCLE_SIZE/2,
                            centerY - OWNER_CIRCLE_SIZE/2,
                            OWNER_CIRCLE_SIZE, OWNER_CIRCLE_SIZE);

                    gc.setStroke(Color.WHITE);
                    gc.setLineWidth(1);
                    gc.strokeOval(centerX - OWNER_CIRCLE_SIZE/2,
                            centerY - OWNER_CIRCLE_SIZE/2,
                            OWNER_CIRCLE_SIZE, OWNER_CIRCLE_SIZE);
                }
            }
        }
    }

    private void updateUI() {
        if (currentState == null) return;

        redScoreLabel.setText(String.valueOf(currentState.getRedScore()));
        blueScoreLabel.setText(String.valueOf(currentState.getBlueScore()));

        Player current = currentState.getCurrentPlayer();
        currentPlayerLabel.setText("Ход: " +
                (current == Player.RED ? "Красный" : "Синий"));
        currentPlayerLabel.setTextFill(
                current == Player.RED ? Color.RED : Color.BLUE);

        if (myPlayer != Player.NONE && current == myPlayer) {
            currentPlayerLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 18px;");
        } else {
            currentPlayerLabel.setStyle("-fx-font-weight: normal; -fx-font-size: 16px;");
        }

        if (currentState.hasBonusMove()) {
            bonusMoveLabel.setText("Бонусный ход!");
            bonusMoveLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
        } else {
            bonusMoveLabel.setText("");
        }

        if (currentState.isGameFinished()) {
            Player winner = currentState.getWinner();
            if (winner == Player.NONE) {
                gameStatusLabel.setText("Ничья!");
                gameStatusLabel.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
            } else {
                gameStatusLabel.setText("Победил: " +
                        (winner == Player.RED ? "Красный" : "Синий") + " игрок!");
                gameStatusLabel.setStyle(winner == Player.RED ?
                        "-fx-text-fill: red; -fx-font-weight: bold;" :
                        "-fx-text-fill: blue; -fx-font-weight: bold;");
            }
        } else {
            gameStatusLabel.setText("");
        }
    }

    @FXML
    public void newGame() {
        try {
            gameService.resetGame();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showError(String message) {
        Platform.runLater(() -> {
            gameStatusLabel.setText("Ошибка: " + message);
            gameStatusLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");

            new Thread(() -> {
                try {
                    Thread.sleep(3000);
                    Platform.runLater(() -> {
                        if (currentState != null && !currentState.isGameFinished()) {
                            gameStatusLabel.setText("");
                        }
                    });
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }).start();
        });
    }

    public void stopPolling() {
        isPolling = false;
        try {
            if (clientId != null && gameService != null) {
                gameService.unregisterClient(clientId);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}