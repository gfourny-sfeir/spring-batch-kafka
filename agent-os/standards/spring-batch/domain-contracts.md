# Domain Contracts

Business logic lives in `commande-domain`, isolated from Spring.
The batch wires it via lambda or method reference.

## Rules

- Domain interfaces have NO Spring annotations (`@Component`, `@Service`, etc.).
- Each interface is a single-method contract (effectively a `@FunctionalInterface`).
- Implementations use `requireNonNull` for defensive null checks.
- Records use compact constructors + `List.copyOf()` for immutable collections.
- The app config assigns the interface to an `ItemProcessor` via method reference:
  ```java
  ItemProcessor<Commande, List<Fourniture>> processor = filterCommand::filter;
  ```

## Record pattern

```java
public record Commande(@Nonnull List<Fourniture> fournitures) {
    public Commande(@Nonnull List<Fourniture> fournitures) {
        requireNonNull(fournitures, () -> "...");
        this.fournitures = List.copyOf(fournitures); // immutable defensive copy
    }
}
```

## Interface pattern

```java
public interface FilterCommand {
    List<Fourniture> filter(@Nonnull Commande commande);
}
```

Implementation in domain module — no Spring dependency required.
