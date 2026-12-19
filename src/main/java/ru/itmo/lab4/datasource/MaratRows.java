package ru.itmo.lab4.datasource;

import org.apache.spark.sql.catalyst.InternalRow;
import org.apache.spark.sql.catalyst.expressions.GenericInternalRow;
import org.apache.spark.sql.types.DataType;
import org.apache.spark.sql.types.DataTypes;
import org.apache.spark.sql.types.StructType;
import org.apache.spark.unsafe.types.UTF8String;
import ru.itmo.lab4.format.MaratSchema;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Path;

final class MaratRows {
    private MaratRows() {
    }

    static MaratSchema readHeader(BufferedReader reader, Path path) throws IOException {
        try {
            return MaratSchema.parseHeader(reader.readLine());
        } catch (IllegalArgumentException e) {
            throw new IOException(path + ":1: " + e.getMessage(), e);
        }
    }

    static StructType sparkSchema(MaratSchema schema) {
        StructType result = new StructType();
        for (var column : schema.columns()) {
            DataType type = switch (column.type()) {
                case LONG -> DataTypes.LongType;
                case STRING -> DataTypes.StringType;
                case DOUBLE -> DataTypes.DoubleType;
            };
            result = result.add(column.name(), type, false);
        }
        return result;
    }

    static InternalRow toInternalRow(Object[] values) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] instanceof String text) {
                values[i] = UTF8String.fromString(text);
            }
        }
        return new GenericInternalRow(values);
    }
}
