package ua.edu.nuos.bk9_lab6_client;

import ua.edu.nuos.bk9_lab6_client.api.ApiException;
import ua.edu.nuos.bk9_lab6_client.api.CarApiClient;
import ua.edu.nuos.bk9_lab6_client.model.Car;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Консольний клієнт для REST API автомобілів.
 * Запуск:  java -jar car-client.jar [базова-адреса-API]
 * За замовчуванням: http://localhost:8080/api/cars
 */
public class Bk9Lab6ClientApplication {

    private static final String DEFAULT_URL = "http://localhost:8080/api/cars";

    private final CarApiClient api;
    private final Scanner in = new Scanner(System.in, StandardCharsets.UTF_8);

    public Bk9Lab6ClientApplication(CarApiClient api) {
        this.api = api;
    }

    public static void main(String[] args) {
        String url = args.length > 0 ? args[0] : DEFAULT_URL;
        new Bk9Lab6ClientApplication(new CarApiClient(url)).run();
    }

    private void run() {
        System.out.println("=== Cars REST client ===");
        System.out.println("Server: " + api.getBaseUrl());

        while (true) {
            printMenu();
            String choice;
            try {
                choice = readLine("Choose: ");
            } catch (EndOfInput e) {
                break;
            }
            try {
                switch (choice) {
                    case "1" -> listCars(null);
                    case "2" -> showCar();
                    case "3" -> searchByBrand();
                    case "4" -> addCar();
                    case "5" -> updateCar();
                    case "6" -> deleteCar();
                    case "0" -> {
                        System.out.println("Bye!");
                        return;
                    }
                    default -> System.out.println("Unknown option, enter a number from 0 to 6.");
                }
            } catch (ApiException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (EndOfInput e) {
                break;
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("1. List all cars");
        System.out.println("2. Find car by id");
        System.out.println("3. Search by brand");
        System.out.println("4. Add car");
        System.out.println("5. Update car");
        System.out.println("6. Delete car");
        System.out.println("0. Exit");
    }

    // ---------------- actions ----------------

    private void listCars(String brand) {
        List<Car> cars = api.getAll(brand);
        if (cars.isEmpty()) {
            System.out.println("No cars found.");
            return;
        }
        printTable(cars);
    }

    private void showCar() {
        int id = readInt("Car id", null, 1, Integer.MAX_VALUE);
        Optional<Car> car = api.getById(id);
        if (car.isEmpty()) {
            System.out.println("Car with id " + id + " not found.");
            return;
        }
        Car c = car.get();
        System.out.println("Id:        " + c.id());
        System.out.println("Brand:     " + c.brand());
        System.out.println("Model:     " + c.model());
        System.out.println("Year:      " + c.productionYear());
        System.out.println("Fuel:      " + c.fuelType());
        System.out.println("Color:     " + (c.color() == null ? "-" : c.color()));
        System.out.println("Mileage:   " + c.mileage() + " km");
        System.out.println("Price:     $" + String.format("%.2f", c.price()));
    }

    private void searchByBrand() {
        String brand = readText("Brand (part of name)", null, true);
        listCars(brand);
    }

    private void addCar() {
        System.out.println("-- New car --");
        Car car = readCar(null);
        Car created = api.create(car);
        System.out.println("Created: id = " + created.id() + ", " + created.brand() + " " + created.model());
    }

    private void updateCar() {
        int id = readInt("Id of the car to update", null, 1, Integer.MAX_VALUE);
        Optional<Car> current = api.getById(id);
        if (current.isEmpty()) {
            System.out.println("Car with id " + id + " not found.");
            return;
        }
        System.out.println("-- Update car #" + id + " (press Enter to keep the current value) --");
        Car updated = api.update(id, readCar(current.get()));
        System.out.println("Updated: " + updated.brand() + " " + updated.model());
    }

    private void deleteCar() {
        int id = readInt("Id of the car to delete", null, 1, Integer.MAX_VALUE);
        String answer = readLine("Delete car #" + id + "? (y/n): ");
        if (!answer.equalsIgnoreCase("y")) {
            System.out.println("Cancelled.");
            return;
        }
        System.out.println(api.delete(id) ? "Deleted." : "Car with id " + id + " not found.");
    }

    // ---------------- input helpers ----------------

    /** Питає всі поля авто. Якщо current != null, Enter залишає поточне значення. */
    private Car readCar(Car current) {
        String brand = readText("Brand", current == null ? null : current.brand(), true);
        String model = readText("Model", current == null ? null : current.model(), true);
        int year = readInt("Production year", current == null ? null : current.productionYear(), 1886, 2100);
        String fuel = readText("Fuel type (Petrol/Diesel/Hybrid/Electric...)",
                current == null ? null : current.fuelType(), true);
        String color = readText("Color (optional)", current == null ? null : current.color(), false);
        int mileage = readInt("Mileage, km", current == null ? null : current.mileage(), 0, Integer.MAX_VALUE);
        BigDecimal price = readPrice("Price, $", current == null ? null : current.price());
        return new Car(current == null ? null : current.id(), brand, model, year, fuel,
                color.isBlank() ? null : color, mileage, price);
    }

    private String readText(String label, String current, boolean required) {
        while (true) {
            String line = readLine(label + (current != null ? " [" + current + "]" : "") + ": ");
            if (!line.isEmpty()) {
                return line;
            }
            if (current != null) {
                return current;
            }
            if (!required) {
                return "";
            }
            System.out.println("  Value is required.");
        }
    }

    private int readInt(String label, Integer current, int min, int max) {
        while (true) {
            String line = readLine(label + (current != null ? " [" + current + "]" : "") + ": ");
            if (line.isEmpty() && current != null) {
                return current;
            }
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("  Enter a number from " + min + (max == Integer.MAX_VALUE ? " and up." : " to " + max + "."));
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a whole number.");
            }
        }
    }

    private BigDecimal readPrice(String label, BigDecimal current) {
        while (true) {
            String line = readLine(label + (current != null ? " [" + current + "]" : "") + ": ");
            if (line.isEmpty() && current != null) {
                return current;
            }
            try {
                BigDecimal value = new BigDecimal(line.replace(',', '.'));
                if (value.signum() >= 0) {
                    return value;
                }
                System.out.println("  Price cannot be negative.");
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a number, e.g. 15000 or 15000.50");
            }
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        if (!in.hasNextLine()) {
            throw new EndOfInput();
        }
        return in.nextLine().trim();
    }

    private static void printTable(List<Car> cars) {
        String head = "%-4s %-12s %-12s %-5s %-10s %-9s %9s %11s%n";
        String row = "%-4s %-12s %-12s %-5s %-10s %-9s %9s %11.2f%n";
        System.out.printf(head, "ID", "Brand", "Model", "Year", "Fuel", "Color", "Mileage", "Price");
        System.out.println("-".repeat(80));
        for (Car c : cars) {
            System.out.printf(row, c.id(), cut(c.brand(), 12), cut(c.model(), 12), c.productionYear(),
                    cut(c.fuelType(), 10), cut(c.color() == null ? "-" : c.color(), 9),
                    c.mileage(), c.price());
        }
        System.out.println("Total: " + cars.size());
    }

    private static String cut(String s, int max) {
        if (s == null) return "-";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    /** Кінець вводу (Ctrl+D / Ctrl+Z) - тихо виходимо з програми. */
    private static class EndOfInput extends RuntimeException {
        EndOfInput() {
            super(null, null, false, false);
        }
    }
}
