# Reusable Spring Batch Module

Each reusable module (kafka-reader, postgres-writer, etc.) is a Spring Boot
starter. The app only provides the domain-specific beans; the module handles
the wiring.

## Structure

```
<module>/
  XxxAutoConfiguration.java   ← @AutoConfiguration entry point
  config/
    XxxConfig.java            ← @Configuration(proxyBeanMethods = false)
    XxxProperties.java        ← @ConfigurationProperties record
  resources/META-INF/spring/
    org.springframework.boot.autoconfigure.AutoConfiguration.imports
```

## Rules

- `@AutoConfiguration` + `@EnableConfigurationProperties` + `@Import` —
  never `@ComponentScan` inside a reusable module.
- Config class: always `@Configuration(proxyBeanMethods = false)`.
- Generic type parameters on Config (`<T>`, `<T, R>`) keep the module
  reusable without modification.
- Properties: Java record annotated `@ConfigurationProperties`,
  `@Validated`, JSR-303 on each field.
- Module exposes contracts via interfaces or `Consumer<QueryProvider>` /
  `Supplier<String>` / `RowMapper<T>` — the app implements them.

## Example

```java
@AutoConfiguration
@EnableConfigurationProperties(KafkaItemReaderProperties.class)
@Import(KafkaItemReaderConfig.class)
public class KafkaReaderAutoConfiguration {}
```

```java
@Configuration(proxyBeanMethods = false)
public class KafkaItemReaderConfig<T, R> {
    @Bean
    KafkaItemReader<T, R> itemReader(KafkaProperties kp,
                                     KafkaItemReaderProperties p) { ... }
}
```
