package ru.itmo.lab4;

import ru.itmo.lab4.format.MaratSchema;
import ru.itmo.lab4.format.MaratSchema.Column;
import ru.itmo.lab4.format.MaratWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static ru.itmo.lab4.format.MaratType.DOUBLE;
import static ru.itmo.lab4.format.MaratType.LONG;
import static ru.itmo.lab4.format.MaratType.STRING;

public final class SampleData {
    private SampleData() {
    }

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length == 0 ? "data" : args[0]);
        Files.createDirectories(dir);
        products(dir.resolve("products.marat"));
        weather(dir.resolve("weather.marat"));
        players(dir.resolve("players.marat"));
    }

    private static void products(Path path) throws IOException {
        var schema = new MaratSchema(List.of(
                new Column("id", LONG),
                new Column("name", STRING),
                new Column("amount", DOUBLE)));

        MaratWriter.write(path, schema, List.of(
                List.of(1L, "Laptop", 1500.50),
                List.of(2L, "Mouse", 25.99),
                List.of(3L, "Keyboard", 89.90),
                List.of(4L, "Monitor", 450.00),
                List.of(5L, "Headphones", 120.75)));
    }

    private static void weather(Path path) throws IOException {
        var schema = new MaratSchema(List.of(
                new Column("city", STRING),
                new Column("temperature", DOUBLE),
                new Column("humidity", LONG),
                new Column("sky", STRING)));

        MaratWriter.write(path, schema, List.of(
                List.of("Санкт-Петербург", -3.5, 85L, "Снег"),
                List.of("Казань", -9.0, 73L, "Ясно"),
                List.of("Сочи", 11.5, 61L, "Облачно"),
                List.of("Москва", -1.5, 90L, "Мокрый снег")));
    }

    private static void players(Path path) throws IOException {
        var schema = new MaratSchema(List.of(
                new Column("player", STRING),
                new Column("year", LONG),
                new Column("team", STRING),
                new Column("games", LONG),
                new Column("avg_points", DOUBLE)));

        MaratWriter.write(path, schema, List.of(
                List.of("Alex Hill", 2024L, "Bears", 42L, 18.7),
                List.of("Niko Lane", 2024L, "Wolves", 39L, 24.3),
                List.of("Max Bell", 2025L, "Bears", 35L, 9.8)));
    }
}
