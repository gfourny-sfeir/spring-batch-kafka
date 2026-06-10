package fr.example.config;

import java.sql.Types;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

import javax.sql.DataSource;

import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.item.support.CompositeItemWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.model.BlobRecord;
import com.example.model.OutputFile;

import fr.example.FileWriter;

@Configuration
class StorageWriterConfig {

    @Bean
    JdbcBatchItemWriter<OutputFile> updateFournitureTreated(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<OutputFile>()
                .sql(/*language=PostgreSQL*/ """
                        update fourniture SET treated = true WHERE id = ?
                        """
                ).itemPreparedStatementSetter((item, ps) -> ps.setInt(1, item.id()))
                .dataSource(dataSource)
                .build();
    }

    @Bean
    JdbcBatchItemWriter<BlobRecord> blobRecordWriter(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<BlobRecord>()
                .sql(/*language=PostgreSQL*/ """
                        INSERT INTO blob_record (name, bucket_name, generation, fourniture_id)
                        VALUES (?, ?, ?, ?)
                        """)
                .itemPreparedStatementSetter((item, ps) -> {
                    ps.setString(1, item.name());
                    ps.setString(2, item.bucketName());
                    if (item.generation() != null) {
                        ps.setLong(3, item.generation());
                    } else {
                        ps.setNull(3, Types.BIGINT);
                    }
                    ps.setInt(4, item.fournitureId());
                })
                .dataSource(dataSource)
                .build();
    }

    @Bean
    ItemWriter<OutputFile> gcpWithBlobRecordWriter(
            FileWriter fileWriter,
            JdbcBatchItemWriter<BlobRecord> blobRecordWriter) {
        return chunk -> {
            var futures = new CopyOnWriteArrayList<CompletableFuture<BlobRecord>>();
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                for (var item : chunk.getItems()) {
                    futures.add(CompletableFuture.supplyAsync(() -> {
                        var blobId = fileWriter.write(item);
                        return new BlobRecord(blobId.getName(), blobId.getBucket(),
                                blobId.getGeneration(), item.id());
                    }, executor));
                }
            }
            var records = futures.stream().map(CompletableFuture::join).toList();
            blobRecordWriter.write(new Chunk<>(records));
        };
    }

    @Bean
    CompositeItemWriter<OutputFile> compositeItemWriter(
            ItemWriter<OutputFile> gcpWithBlobRecordWriter,
            JdbcBatchItemWriter<OutputFile> updateFournitureTreated) {
        var compositeItemWriter = new CompositeItemWriter<OutputFile>();
        compositeItemWriter.setDelegates(List.of(gcpWithBlobRecordWriter, updateFournitureTreated));
        return compositeItemWriter;
    }
}
