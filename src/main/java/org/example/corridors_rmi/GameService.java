package org.example.corridors_rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface GameService extends Remote {
    GameState getGameState() throws RemoteException;
    MoveResult makeMove(int row, int col, String side, String clientId) throws RemoteException;
    void resetGame() throws RemoteException;
    ClientRegistration registerClient(Player preferredPlayer) throws RemoteException;
    void unregisterClient(String clientId) throws RemoteException;
    boolean isPlayerAvailable(Player player) throws RemoteException;
}