package ru.itmo.lab4.datasource;

import org.apache.spark.sql.catalyst.InternalRow;
import org.apache.spark.sql.connector.read.PartitionReader;
import ru.itmo.lab4.format.MaratSchema;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

final class MaratPartitionReader implements PartitionReader<InternalRow> {
    private final Path path;
    private final BufferedReader reader;
    private final MaratSchema schema;
    private long lineNumber = 1;
    private InternalRow current;

    private MaratPartitionReader(Path path, BufferedReader reader, MaratSchema schema) {
        this.path = path;
        this.reader = reader;
        this.schema = schema;
    }

    static MaratPartitionReader open(MaratScan.FilePartition partition) {
        Path path = Path.of(partition.path());
        try {
            BufferedReader reader = Files.newBufferedReader(path);
            try {
                MaratSchema schema = MaratRows.readHeader(reader, path);
                if (!MaratRows.sparkSchema(schema).equals(partition.schema())) {
                    throw new IOException("Схема файла изменилась после планирования");
                }
                return new MaratPartitionReader(path, reader, schema);
            } catch (IOException | RuntimeException e) {
                reader.close();
                throw e;
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Ошибка открытия " + path, e);
        }
    }

    @Override
    public boolean next() throws IOException {
        String line = reader.readLine();
        if (line == null) {
            current = null;
            return false;
        }
        lineNumber++;
        try {
            current = MaratRows.toInternalRow(schema.parseRow(line));
            return true;
        } catch (IllegalArgumentException e) {
            throw new IOException(path + ":" + lineNumber + ": " + e.getMessage(), e);
        }
    }

    @Override
    public InternalRow get() {
        return current;
    }

    @Override
    public void close() throws IOException {
        reader.close();
    }
}
