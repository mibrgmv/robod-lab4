package ru.itmo.lab4.format;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.regex.Pattern;

public record MaratSchema(List<Column> columns) {
    private static final String PREFIX = "#MARAT|1|";
    private static final Pattern SEPARATOR = Pattern.compile("\\|");

    public record Column(String name, MaratType type) {
        public Column {
            Objects.requireNonNull(type);
            if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                throw new IllegalArgumentException("Некорректное имя колонки " + name);
            }
        }

        private static Column parse(String field) {
            String[] parts = field.split(":", -1);
            if (parts.length != 2) {
                throw new IllegalArgumentException("Ожидается имя:тип, получено " + field);
            }
            return new Column(parts[0], MaratType.fromToken(parts[1]));
        }
    }

    public MaratSchema {
        columns = List.copyOf(columns);
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Пустая схема");
        }
        var names = new HashSet<String>();
        for (Column column : columns) {
            if (!names.add(column.name().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Повторяется колонка " + column.name());
            }
        }
    }

    public static MaratSchema parseHeader(String header) {
        if (header == null || !header.startsWith(PREFIX)) {
            throw new IllegalArgumentException("Ожидается заголовок " + PREFIX);
        }
        String[] fields = SEPARATOR.split(header.substring(PREFIX.length()), -1);
        return new MaratSchema(Arrays.stream(fields).map(Column::parse).toList());
    }

    public String header() {
        var header = new StringJoiner("|", PREFIX, "");
        for (Column column : columns) {
            header.add(column.name() + ":" + column.type().token());
        }
        return header.toString();
    }

    public String formatRow(List<?> values) {
        checkWidth(values.size());
        var row = new StringJoiner("|");
        for (int i = 0; i < columns.size(); i++) {
            Column column = columns.get(i);
            String text = column.type().format(values.get(i));
            if (text.contains("|") || text.contains("\n") || text.contains("\r")) {
                throw new IllegalArgumentException("Недопустимый символ в колонке " + column.name());
            }
            row.add(text);
        }
        return row.toString();
    }

    public Object[] parseRow(String line) {
        String[] fields = SEPARATOR.split(line, -1);
        checkWidth(fields.length);
        Object[] values = new Object[fields.length];
        for (int i = 0; i < fields.length; i++) {
            Column column = columns.get(i);
            try {
                values[i] = column.type().parse(fields[i]);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Колонка " + column.name() + ", ожидается "
                        + column.type().token() + ", получено " + fields[i], e);
            }
        }
        return values;
    }

    private void checkWidth(int size) {
        if (size != columns.size()) {
            throw new IllegalArgumentException("Ожидается полей " + columns.size() + ", получено " + size);
        }
    }
}
