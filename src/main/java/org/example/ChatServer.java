package org.example;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Сервер рассылает сообщения только активным клиентам.
 */
public class ChatServer {
    private static final int PORT = 8080;  // порт для подключения клиентов
    private static final Map<ClientHandler, String> clients = new ConcurrentHashMap<>();  // список клиентов (обработчик -> имя)
    private static ExecutorService threadPool = Executors.newCachedThreadPool();  // пул потоков для обработки клиентов

    public static void main(String[] args) {
        System.out.println("Сервер запущен на порту " + PORT);

        System.out.println("\nРазработчик: Парамонов С.В.");
        System.out.println("Дата получения: 09.05.2026");
        System.out.println("Дата сдачи: 14.05.2026");

        // Поток для чтения сообщений из консоли сервера и рассылки всем клиентам
        new Thread(() -> {
            try (BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in))) {
                String serverMessage;
                while ((serverMessage = consoleReader.readLine()) != null) {
                    broadcast("Сервер: " + serverMessage);  // отправляем сообщение от сервера всем
                }
            } catch (IOException e) {
                System.err.println("Ошибка чтения с консоли сервера: " + e.getMessage());
            }
        }).start();

        // Основной цикл сервера: ожидание подключения новых клиентов
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();  // ждём нового клиента
                ClientHandler handler = new ClientHandler(clientSocket);
                threadPool.execute(handler);  // запускаем обработчик клиента в отдельном потоке
            }
        } catch (IOException e) {
            System.err.println("Ошибка сервера: " + e.getMessage());
        }
    }

    /**
     * Рассылка сообщения всем активным клиентам
     * @param message сообщение для рассылки
     */
    static void broadcast(String message) {
        for (ClientHandler client : clients.keySet()) {
            client.sendMessage(message);
        }
    }

    /**
     * Добавить нового клиента в список и оповестить всех
     * @param client обработчик клиента
     * @param name имя клиента
     */
    static void addClient(ClientHandler client, String name) {
        clients.put(client, name);
        broadcast("*** " + name + " присоединился к чату ***");
        System.out.println(name + " подключился. Всего онлайн: " + clients.size());
    }

    /**
     * Удалить клиента из списка и оповестить всех
     * @param client обработчик клиента
     */
    static void removeClient(ClientHandler client) {
        String name = clients.remove(client);
        if (name != null) {
            broadcast("*** " + name + " покинул чат ***");
            System.out.println(name + " отключился. Всего онлайн: " + clients.size());
        }
    }

    /**
     * Обработчик каждого клиента (работает в отдельном потоке)
     */
    static class ClientHandler implements Runnable {
        private final Socket socket;
        private PrintWriter out;      // для отправки сообщений клиенту
        private BufferedReader in;    // для чтения сообщений от клиента
        private String clientName;    // имя клиента

        ClientHandler(Socket socket) {
            this.socket = socket;
            try {
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            } catch (IOException e) {
                System.err.println("Ошибка инициализации потоков клиента: " + e.getMessage());
                close();
            }
        }

        @Override
        public void run() {
            try {
                // Первое сообщение от клиента — его имя
                clientName = in.readLine();
                if (clientName == null || clientName.trim().isEmpty()) {
                    clientName = "Аноним";
                }
                addClient(this, clientName);  // регистрируем клиента

                // Цикл приёма сообщений от клиента
                String message;
                while ((message = in.readLine()) != null) {
                    if (message.equalsIgnoreCase("/exit")) {
                        break;  // клиент хочет выйти
                    }
                    System.out.println(clientName + ": " + message);
                    broadcast(clientName + ": " + message);  // рассылаем сообщение всем
                }
            } catch (IOException e) {
                // Клиент отключился (обрабатываем в finally)
            } finally {
                close();
            }
        }

        /**
         * Отправить сообщение этому клиенту
         * @param message сообщение для отправки
         */
        void sendMessage(String message) {
            if (out != null) {
                out.println(message);
            }
        }

        /**
         * Закрыть соединение с клиентом и освободить ресурсы
         */
        void close() {
            try {
                if (out != null) out.close();
                if (in != null) in.close();
                if (socket != null && !socket.isClosed()) socket.close();
            } catch (IOException e) {
                System.err.println("Ошибка закрытия клиента: " + e.getMessage());
            } finally {
                removeClient(this);
            }
        }
    }
}