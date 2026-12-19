package ru.itmo.lab4.format;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class MaratWriter {
    private MaratWriter() {
    }

    public static void write(Path path, MaratSchema schema, Iterable<? extends List<?>> rows) throws IOException {
        try (var writer = Files.newBufferedWriter(path)) {
            writer.write(schema.header());
            writer.newLine();
            for (List<?> row : rows) {
                writer.write(schema.formatRow(row));
                writer.newLine();
            }
        }
    }
}
