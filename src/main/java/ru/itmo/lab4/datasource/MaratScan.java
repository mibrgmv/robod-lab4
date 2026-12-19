package ru.itmo.lab4.datasource;

import org.apache.spark.sql.connector.read.Batch;
import org.apache.spark.sql.connector.read.InputPartition;
import org.apache.spark.sql.connector.read.PartitionReaderFactory;
import org.apache.spark.sql.connector.read.Scan;
import org.apache.spark.sql.types.StructType;

record MaratScan(String path, StructType readSchema) implements Scan, Batch {
    record FilePartition(String path, StructType schema) implements InputPartition {
    }

    @Override
    public String description() {
        return "MaratScan(" + path + ")";
    }

    @Override
    public Batch toBatch() {
        return this;
    }

    @Override
    public InputPartition[] planInputPartitions() {
        return new InputPartition[]{new FilePartition(path, readSchema)};
    }

    @Override
    public PartitionReaderFactory createReaderFactory() {
        return partition -> MaratPartitionReader.open((FilePartition) partition);
    }
}
