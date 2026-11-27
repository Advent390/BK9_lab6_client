package ua.edu.nuos.bk9_lab6_client.api;

import ua.edu.nuos.bk9_lab6_client.json.Json;
import ua.edu.nuos.bk9_lab6_client.model.Car;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Клієнт REST API: по одному методу на кожну CRUD-операцію. */
public class CarApiClient {

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String baseUrl;

    public CarApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    // READ (all) - GET /api/cars[?brand=...]
    public List<Car> getAll(String brand) {
        String url = baseUrl;
        if (brand != null && !brand.isBlank()) {
            url += "?brand=" + URLEncoder.encode(brand.trim(), StandardCharsets.UTF_8);
        }
        HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(url)).GET());
        checkOk(r, 200);

        List<Car> cars = new ArrayList<>();
        for (Object o : (List<?>) parse(r.body())) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) o;
            cars.add(Car.fromMap(m));
        }
        return cars;
    }

    // READ (one) - GET /api/cars/{id}; 404 -> Optional.empty()
    public Optional<Car> getById(int id) {
        HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(baseUrl + "/" + id)).GET());
        if (r.statusCode() == 404) {
            return Optional.empty();
        }
        checkOk(r, 200);
        return Optional.of(toCar(r.body()));
    }

    // CREATE - POST /api/cars
    public Car create(Car car) {
        HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(baseUrl))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(Json.stringify(car.toMap()), StandardCharsets.UTF_8)));
        checkOk(r, 201);
        return toCar(r.body());
    }

    // UPDATE - PUT /api/cars/{id}
    public Car update(int id, Car car) {
        HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(baseUrl + "/" + id))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(Json.stringify(car.toMap()), StandardCharsets.UTF_8)));
        checkOk(r, 200);
        return toCar(r.body());
    }

    // DELETE - DELETE /api/cars/{id}; true - видалено, false - такого id немає
    public boolean delete(int id) {
        HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(baseUrl + "/" + id)).DELETE());
        if (r.statusCode() == 404) {
            return false;
        }
        checkOk(r, 204);
        return true;
    }

    // ---------------- internals ----------------

    private HttpResponse<String> send(HttpRequest.Builder builder) {
        HttpRequest request = builder
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .build();
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ApiException(0, "Cannot connect to the server at " + baseUrl
                    + ". Is it running? (" + e.getClass().getSimpleName() + ")");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Request was interrupted");
        }
    }

    private void checkOk(HttpResponse<String> r, int expected) {
        if (r.statusCode() == expected) {
            return;
        }
        throw new ApiException(r.statusCode(), describeError(r));
    }

    /** Дістає з JSON-відповіді сервера "message" та "errors" (якщо вони є). */
    private String describeError(HttpResponse<String> r) {
        String text = "HTTP " + r.statusCode();
        try {
            if (r.body() != null && !r.body().isBlank() && parse(r.body()) instanceof Map<?, ?> m) {
                if (m.get("message") instanceof String msg && !msg.isBlank()) {
                    text += ": " + msg;
                }
                if (m.get("errors") instanceof Map<?, ?> errors && !errors.isEmpty()) {
                    List<String> parts = new ArrayList<>();
                    errors.forEach((field, err) -> parts.add(field + " - " + err));
                    text += " (" + String.join("; ", parts) + ")";
                }
            }
        } catch (RuntimeException ignored) {
            // тіло відповіді не JSON - залишаємо лише код статусу
        }
        return text;
    }

    @SuppressWarnings("unchecked")
    private Car toCar(String body) {
        return Car.fromMap((Map<String, Object>) parse(body));
    }

    private Object parse(String body) {
        try {
            return Json.parse(body);
        } catch (IllegalArgumentException e) {
            throw new ApiException(0, "Server returned invalid JSON: " + e.getMessage());
        }
    }
}
