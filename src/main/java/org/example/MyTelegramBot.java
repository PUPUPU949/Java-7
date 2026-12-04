package org.example;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ThreadLocalRandom;

public class MyTelegramBot extends TelegramLongPollingBot {

    private static final Map<String, String> COMMANDS = new LinkedHashMap<>();
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    static {
        COMMANDS.put("/start", "запуск бота и приветствие");
        COMMANDS.put("/help", "список доступных команд");
        COMMANDS.put("/random", "случайное число от 1 до 100 (или /random <мин> <макс>)");
        COMMANDS.put("/time", "текущая дата и время сервера");
    }

    private final String botUsername;

    public MyTelegramBot(String botUsername, String botToken) {
        super(botToken);
        this.botUsername = botUsername;
    }

    @Override
    public String getBotUsername() {
        return this.botUsername;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        String messageText = update.getMessage().getText().trim();
        long chatId = update.getMessage().getChatId();
        String reply = processCommand(messageText);
        if (reply != null) {
            sendResponse(chatId, reply);
        }
    }

    public String processCommand(String messageText) {
        if (messageText == null || messageText.isBlank()) {
            return null;
        }
        String[] parts = messageText.trim().split("\\s+");
        String command = parts[0].split("@")[0].toLowerCase();

        return switch (command) {
            case "/start" -> "Привет! Я учебный Telegram-бот.\nВведите /help, чтобы увидеть список доступных команд.";
            case "/help" -> buildHelpText();
            case "/time" -> "Текущее время сервера: " + LocalDateTime.now().format(TIME_FORMAT);
            case "/random" -> handleRandomCommand(parts);
            default -> "Неизвестная команда. Используйте /help для просмотра списка доступных команд.";
        };
    }

    private String buildHelpText() {
        StringBuilder sb = new StringBuilder("Список доступных команд:\n");
        for (Map.Entry<String, String> entry : COMMANDS.entrySet()) {
            sb.append(entry.getKey()).append(" — ").append(entry.getValue()).append("\n");
        }
        return sb.toString().trim();
    }

    private String handleRandomCommand(String[] parts) {
        if (parts.length == 1) {
            int number = ThreadLocalRandom.current().nextInt(1, 101);
            return "Случайное число (от 1 до 100): " + number;
        }
        if (parts.length == 3) {
            try {
                int min = Integer.parseInt(parts[1]);
                int max = Integer.parseInt(parts[2]);
                if (min >= max) {
                    return "Ошибка: минимальное число должно быть меньше максимального!";
                }
                int number = ThreadLocalRandom.current().nextInt(min, max + 1);
                return "Случайное число (от " + min + " до " + max + "): " + number;
            } catch (NumberFormatException e) {
                return "Ошибка: параметры должны быть целыми числами! Пример: /random 10 50";
            }
        }
        return "Формат команды:\n/random (от 1 до 100)\n/random <мин> <макс>";
    }

    private void sendResponse(long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);
        try {
            execute(message);
        } catch (Exception e) {
            System.out.println("Ошибка отправки: " + e.getMessage());
        }
    }

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in, "UTF-8");

        System.out.println("=== Запуск Telegram Бота ===");
        System.out.print("Введите имя бота (Username из BotFather): ");
        String username = scanner.nextLine().trim();

        System.out.print("Введите API токен бота: ");
        String token = scanner.nextLine().trim();

        TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
        botsApi.registerBot(new MyTelegramBot(username, token));

        System.out.println("Бот успешно запущен и ожидает сообщений в Telegram!");
    }
}
