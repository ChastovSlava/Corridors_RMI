package org.example.corridors_rmi;

import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class GameServer {
    public static void main(String[] args) {
        try {
            System.setProperty("java.rmi.server.hostname", "localhost");

            Registry registry = LocateRegistry.createRegistry(1099);

            GameLogic gameLogic = new GameLogic(6);

            registry.rebind("GameService", gameLogic);

            System.out.println("=========================================");
            System.out.println("Сервер игры запущен и готов к подключениям");
            System.out.println("Имя сервиса: GameService");
            System.out.println("Адрес: rmi://localhost:1099/GameService");
            System.out.println("=========================================");
            System.out.println("Для остановки сервера нажмите Ctrl+C");

        } catch (Exception e) {
            System.err.println("Ошибка запуска сервера:");
            e.printStackTrace();
        }
    }
}