package org.example;

import java.io.*;
import java.net.*;

/**
 * Клиент чата. Подключается к серверу, отправляет и получает сообщения.
 */
public class ChatClient {
    private static final String SERVER_HOST = "localhost";  // адрес сервера
    private static final int SERVER_PORT = 8080;            // порт сервера

    public static void main(String[] args) {
        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in))) {

            System.out.println("Подключен к серверу " + SERVER_HOST + ":" + SERVER_PORT);

            // Запрос имени пользователя
            System.out.print("Введите ваше имя: ");
            String userName = consoleReader.readLine();
            if (userName == null || userName.trim().isEmpty()) {
                userName = "Аноним";
            }
            out.println(userName);  // отправляем имя серверу
            System.out.println("Добро пожаловать, " + userName + "!");
            System.out.println("Введите сообщение (или '/exit' для выхода):");

            // Поток для чтения сообщений от сервера (фоновый)
            Thread receiver = new Thread(() -> {
                try {
                    String serverMsg;
                    while ((serverMsg = in.readLine()) != null) {
                        System.out.println(serverMsg);  // выводим сообщения от сервера
                    }
                } catch (IOException e) {
                    System.err.println("Соединение с сервером прервано.");
                }
            });
            receiver.setDaemon(true);  // поток завершится при выходе из main
            receiver.start();

            // Основной поток – отправка сообщений на сервер
            String userInput;
            while ((userInput = consoleReader.readLine()) != null) {
                if ("/exit".equalsIgnoreCase(userInput)) {
                    out.println("/exit");  // сообщаем серверу о выходе
                    System.out.println("Вы покидаете чат...");
                    break;
                }
                out.println(userInput);  // отправляем сообщение на сервер
            }
        } catch (IOException e) {
            System.err.println("Не удалось подключиться к серверу: " + e.getMessage());
        }
        System.out.println("Клиент завершил работу.");
    }
}