package ru.itmo.lab4;

import org.apache.spark.SparkConf;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.types.DataTypes;

import static org.apache.spark.sql.functions.count;
import static org.apache.spark.sql.functions.max;

public final class App {
    private App() {
    }

    public static void main(String[] paths) {
        if (paths.length == 0) {
            throw new IllegalArgumentException("Укажите один или несколько путей к файлам .marat");
        }
        SparkConf conf = new SparkConf()
                .setAppName("Marat DataSource V2")
                .setIfMissing("spark.master", "local[2]");

        try (SparkSession spark = SparkSession.builder().config(conf).getOrCreate()) {
            spark.sparkContext().setLogLevel("WARN");
            for (String path : paths) {
                showFile(spark, path);
            }
        }
    }

    private static void showFile(SparkSession spark, String path) {
        System.out.println("\n=== " + path + " ===");
        Dataset<Row> data = spark.read().format("marat").load(path);
        data.printSchema();
        data.explain();
        data.show(false);

        for (var field : data.schema().fields()) {
            if (field.dataType().equals(DataTypes.DoubleType)) {
                data.agg(count("*").alias("rows"), max(field.name()).alias("max_" + field.name()))
                        .show(false);
                break;
            }
        }
    }
}
