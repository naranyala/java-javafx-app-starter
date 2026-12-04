# Signal reactivity

The starter includes an experimental, in-house reactive core in `com.example.app.reactive.Signals`. It is intentionally independent of JavaFX, so its behavior can be unit tested without starting the toolkit. It is **not wired into the app** by default; it is an optional primitive for application state.

## Quick example

```java
var firstName = Signals.signal("Ada");
var lastName = Signals.signal("Lovelace");
var fullName = Signals.computed(() -> firstName.get() + " " + lastName.get());

var lifetime = Signals.scope();
var effect = lifetime.effect(() -> {
    System.out.println(fullName.get());
    return null; // optionally return cleanup to run before the next run/disposal
});

Signals.batch(() -> {
    firstName.set("Grace");
    lastName.set("Hopper");
}); // dependent effects run once after the outer batch

lifetime.close(); // disposes owned effects and runs final cleanup
```

## API surface

```java
public interface ReadSignal<T> { T get(); }

public interface WritableSignal<T> extends ReadSignal<T> {
    void set(T value);
    void update(UnaryOperator<T> updater);
}

@FunctionalInterface
public interface EffectBody { Runnable run(); }

public interface Effect extends AutoCloseable {
    boolean isDisposed();
    void close();
}

static <T> WritableSignal<T> signal(T initialValue);
static <T> ReadSignal<T> computed(Supplier<? extends T> calculation);
static Effect effect(EffectBody body);
static Scope scope();
static <T> T untracked(Supplier<? extends T> read);
static void batch(Runnable changes);
```

## Current guarantees

- **Thread confinement.** Signals, computed values, and effects are bound to the thread that created them. Any read, write, or disposal from another thread throws `IllegalStateException`. For JavaFX, create/read/write them on the JavaFX Application Thread. Do not use them as cross-thread event buses.
- **Dependency tracking.** Dependencies are tracked dynamically on each computation/effect run; only signals read in the latest run are observed.
- **Lazy computed values.** Computed values are cached until an observed dependency changes, then recomputed on next read.
- **Effect scheduling.** Effects execute immediately once on creation, then are queued and deduplicated. During a `batch`, effects run once after the outermost batch completes; nested batches flush at the outermost boundary only.
- **Cleanup.** Effect cleanup runs before the next effect execution and when its handle is closed. Closing is idempotent and stops tracking. A `Scope` owns effects and child scopes so a screen/workflow can dispose them together.
- **Untracked reads.** `Signals.untracked(...)` reads signals without adding them to the active computation's dependencies; later tracked reads resume normal dependency tracking.
- **Cycle guards.** Direct and computed dependency cycles fail with a clear exception. Effect feedback loops have a per-flush run limit (`10_000`) as a final guard.
- **Failure isolation during flush.** If one queued effect throws, the runtime still runs the other queued effects, then rethrows the first failure; later failures are attached as suppressed exceptions. A `batch` still flushes queued effects when its body throws, and suppresses a flush failure onto the original body failure.
- **Equality.** Writable signals use `Objects.equals`; in-place mutation of a stored object does not notify observers (store a new value instead).

## Limits and non-goals

This is a foundational synchronous runtime, not a complete replacement for established reactive libraries. It does not provide:

- async resources or futures;
- cross-thread scheduling or handoff;
- custom equality;
- JavaFX property/FXML bindings;
- persistence.

An effect that throws remains subscribed and will run again on the next dependency change; there is no per-effect disable, backoff, or recovery policy. Keep effects small and side-effect cleanup explicit. Before using it for critical application workflows, define a deliberate error policy and compare its maintenance cost with an established library if those needs grow.

## Tests

`src/test/java/com/example/app/reactive/SignalsTest.java` covers lazy/cached computed values, dynamic dependency switching, batch coalescing, cleanup and idempotent disposal, computed cycles, failure isolation between effects, flush-on-batch-failure, and thread confinement. `SignalsAdvancedTest` exercises untracked reads and parent/child scope disposal. `SignalsWorkflowTest` exercises a realistic synchronous form-validation/view-model workflow using only the public API. `SignalsStressTest` adds larger examples: 1,000 dependent effects under 1,000 batched writes, a shared diamond graph, and 500 rounds of dynamic dependency switching/disposal.
