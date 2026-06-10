# Batch Assembly (application module)

`BatchConfig` is the sole wiring point. It assembles the Job from Steps;
it does NOT contain business logic.

## Rules

- One `@Configuration` class per logical group (BatchConfig, PgWriterConfig,
  StorageWriterConfig, PgReaderConfig).
- `BatchConfig` is package-private (no `public`) — not part of any public API.
- `ItemProcessor` is always a lambda/method-reference inline in the Step
  builder — never a separate `@Bean`.
- `CompositeItemWriter` chains writers when a step must write to multiple
  destinations (e.g. GCP bucket + DB update).
- TODO: chunk size should be externalized to properties, not hardcoded.

## SQL inline hint

SQL text blocks use `/*language=PostgreSQL*/` before the string literal
so IntelliJ highlights the SQL:

```java
.sql(/*language=PostgreSQL*/ """
    insert into fourniture (nom, prix_ht, fournisseur) values (?, ?, ?)
    """)
```

## GCP async write pattern

GcpStorageItemWriterConfig uses virtual threads + CompletableFuture for
parallel file writes per chunk:

```java
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (var item : chunk.getItems()) {
        futures.add(CompletableFuture.runAsync(() -> writer.write(item), executor));
    }
}
futures.forEach(CompletableFuture::join);
```
