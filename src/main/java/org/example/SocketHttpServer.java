package org.example;

import freemarker.cache.StringTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.Template;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.StringWriter;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class SocketHttpServer {

    private static final int PORT = 8081;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface Route {
        String value();
    }

    @Route("/hello")
    public Map<String, Object> helloRoute() {
        return createModel(
                "Маршрут /hello",
                "Приветствие",
                "Привет! Это HTTP-сервер на сокетах с маршрутизацией через аннотации."
        );
    }

    @Route("/time")
    public Map<String, Object> timeRoute() {
        String now = LocalDateTime.now().format(TIME_FORMAT);
        return createModel(
                "Маршрут /time",
                "Текущее время сервера",
                "Актуальная дата и время: " + now
        );
    }

    @Route("/random")
    public Map<String, Object> randomRoute() {
        int number = ThreadLocalRandom.current().nextInt(1, 101);
        return createModel(
                "Маршрут /random",
                "Случайное число",
                "Сгенерированное случайное число (1–100): " + number
        );
    }

    private static Map<String, Object> createModel(String title, String heading, String message) {
        Map<String, Object> model = new HashMap<>();
        model.put("title", title);
        model.put("heading", heading);
        model.put("message", message);
        model.put("currentTime", LocalDateTime.now().format(TIME_FORMAT));
        return model;
    }

    private static Configuration buildFreemarkerConfig() {
        Configuration cfg = new Configuration(Configuration.VERSION_2_3_32);
        StringTemplateLoader loader = new StringTemplateLoader();
        String htmlTemplate = "<!DOCTYPE html>\n" +
                "<html>\n" +
                "<head>\n" +
                "    <meta charset=\"UTF-8\">\n" +
                "    <title>${title}</title>\n" +
                "    <style>\n" +
                "        body { font-family: Arial, sans-serif; background-color: #f9f9f9; padding: 40px; }\n" +
                "        .card { background: white; padding: 25px; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.1); width: 520px; }\n" +
                "        h1 { color: #333; margin-top: 0; }\n" +
                "        .nav { margin-bottom: 18px; padding-bottom: 10px; border-bottom: 1px solid #eee; }\n" +
                "        .nav a { margin-right: 14px; color: #0066cc; text-decoration: none; font-weight: bold; }\n" +
                "        .msg { font-size: 17px; color: #222; }\n" +
                "        .time { color: #888; font-size: 14px; margin-top: 16px; }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "    <div class=\"card\">\n" +
                "        <div class=\"nav\">\n" +
                "            <a href=\"/hello\">/hello</a>\n" +
                "            <a href=\"/time\">/time</a>\n" +
                "            <a href=\"/random\">/random</a>\n" +
                "        </div>\n" +
                "        <h1>${heading}</h1>\n" +
                "        <p class=\"msg\">${message}</p>\n" +
                "        <p class=\"time\">Сформировано сервером: ${currentTime}</p>\n" +
                "    </div>\n" +
                "</body>\n" +
                "</html>";
        loader.putTemplate("pageTemplate", htmlTemplate);
        cfg.setTemplateLoader(loader);
        cfg.setDefaultEncoding("UTF-8");
        return cfg;
    }

    private static Map<String, Method> collectRoutes() {
        Map<String, Method> routes = new HashMap<>();
        for (Method method : SocketHttpServer.class.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Route.class)) {
                Route route = method.getAnnotation(Route.class);
                routes.put(route.value(), method);
            }
        }
        return routes;
    }

    private static String extractPath(String requestLine) {
        String[] parts = requestLine.split(" ");
        if (parts.length < 2) {
            return "/";
        }
        String rawPath = parts[1];
        int queryIdx = rawPath.indexOf('?');
        return queryIdx >= 0 ? rawPath.substring(0, queryIdx) : rawPath;
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        Configuration cfg = buildFreemarkerConfig();
        Map<String, Method> routes = collectRoutes();
        SocketHttpServer serverInstance = new SocketHttpServer();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Сервер на сокетах запущен! Доступные маршруты:");
            System.out.println("http://localhost:" + PORT + "/hello");
            System.out.println("http://localhost:" + PORT + "/time");
            System.out.println("http://localhost:" + PORT + "/random");

            while (true) {
                try (Socket socket = serverSocket.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     OutputStream out = socket.getOutputStream()) {

                    String requestLine = in.readLine();
                    if (requestLine == null) {
                        continue;
                    }
                    String headerLine;
                    while ((headerLine = in.readLine()) != null && !headerLine.isEmpty()) {
                    }

                    if (!requestLine.startsWith("GET ")) {
                        continue;
                    }

                    String path = extractPath(requestLine);
                    if ("/".equals(path)) {
                        path = "/hello";
                    }

                    Method handler = routes.get(path);
                    String statusLine;
                    Map<String, Object> dataModel;
                    if (handler != null) {
                        statusLine = "HTTP/1.1 200 OK";
                        dataModel = (Map<String, Object>) handler.invoke(serverInstance);
                    } else {
                        statusLine = "HTTP/1.1 404 Not Found";
                        dataModel = createModel(
                                "404 — Не найдено",
                                "Ошибка 404",
                                "Маршрут " + path + " не найден. Используйте /hello, /time или /random."
                        );
                    }

                    Template template = cfg.getTemplate("pageTemplate");
                    StringWriter writer = new StringWriter();
                    template.process(dataModel, writer);
                    byte[] contentBytes = writer.toString().getBytes(StandardCharsets.UTF_8);

                    String headers = statusLine + "\r\n" +
                            "Content-Type: text/html; charset=UTF-8\r\n" +
                            "Content-Length: " + contentBytes.length + "\r\n" +
                            "Connection: close\r\n\r\n";

                    out.write(headers.getBytes(StandardCharsets.UTF_8));
                    out.write(contentBytes);
                    out.flush();
                } catch (Exception e) {
                    System.out.println("Ошибка обработки запроса: " + e.getMessage());
                }
            }
        }
    }
}
