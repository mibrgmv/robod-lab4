package ru.itmo.lab4.datasource;

import org.apache.spark.sql.connector.catalog.Table;
import org.apache.spark.sql.connector.catalog.TableProvider;
import org.apache.spark.sql.connector.expressions.Transform;
import org.apache.spark.sql.sources.DataSourceRegister;
import org.apache.spark.sql.types.StructType;
import org.apache.spark.sql.util.CaseInsensitiveStringMap;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class MaratDataSource implements TableProvider, DataSourceRegister {
    @Override
    public String shortName() {
        return "marat";
    }

    @Override
    public StructType inferSchema(CaseInsensitiveStringMap options) {
        Path path = pathOf(options);
        try (var reader = Files.newBufferedReader(path)) {
            return MaratRows.sparkSchema(MaratRows.readHeader(reader, path));
        } catch (IOException e) {
            throw new UncheckedIOException("Ошибка чтения " + path, e);
        }
    }

    @Override
    public Table getTable(StructType schema, Transform[] partitioning, Map<String, String> properties) {
        Path path = pathOf(new CaseInsensitiveStringMap(properties));
        return new MaratTable(path.toString(), schema);
    }

    private static Path pathOf(CaseInsensitiveStringMap options) {
        String path = options.get("path");
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Укажите путь к файлу .marat через load(path)");
        }
        return Path.of(path).toAbsolutePath().normalize();
    }
}
