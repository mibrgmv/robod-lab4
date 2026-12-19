package ru.itmo.lab4.format;

import java.util.Locale;
import java.util.function.Function;

public enum MaratType {
    LONG(Long.class, Long::valueOf),
    STRING(String.class, value -> value),
    DOUBLE(Double.class, Double::valueOf);

    private final Class<?> javaType;
    private final Function<String, ?> parser;

    MaratType(Class<?> javaType, Function<String, ?> parser) {
        this.javaType = javaType;
        this.parser = parser;
    }

    public String token() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MaratType fromToken(String token) {
        for (MaratType type : values()) {
            if (type.token().equals(token)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Неизвестный тип " + token);
    }

    Object parse(String text) {
        return parser.apply(text);
    }

    String format(Object value) {
        if (!javaType.isInstance(value)) {
            throw new IllegalArgumentException("Ожидается " + token() + ", получено " + value);
        }
        return value.toString();
    }
}
