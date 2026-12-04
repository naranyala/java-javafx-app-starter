package com.example.app.reactive;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.function.Supplier;

/**
 * Small synchronous, thread-confined signal runtime. Values should be read and
 * written on the thread where they were created (normally the JavaFX thread).
 */
public final class Signals {

    private static final int MAX_EFFECT_RUNS_PER_FLUSH = 10_000;
    private static final ThreadLocal<Computation> ACTIVE = new ThreadLocal<>();
    private static final ThreadLocal<Scheduler> SCHEDULER = ThreadLocal.withInitial(Scheduler::new);

    private Signals() { }

    public interface ReadSignal<T> {
        T get();
    }

    public interface WritableSignal<T> extends ReadSignal<T> {
        void set(T value);
        void update(UnaryOperator<T> updater);
    }

    @FunctionalInterface
    public interface EffectBody {
        /** Runs the effect and optionally returns cleanup to run before its next run or disposal. */
        Runnable run();
    }

    public interface Effect extends AutoCloseable {
        boolean isDisposed();
        @Override void close();
    }

    /** Owns effects together so a view or workflow can dispose them as one unit. */
    public static final class Scope implements AutoCloseable {
        private final Thread owner = Thread.currentThread();
        private final Set<Effect> effects = new LinkedHashSet<>();
        private boolean closed;

        private Scope() { }

        public Effect effect(EffectBody body) {
            checkOpen();
            Effect effect = Signals.effect(body);
            effects.add(effect);
            return effect;
        }

        public Scope child() {
            checkOpen();
            Scope child = new Scope();
            effects.add(new Effect() {
                @Override public boolean isDisposed() { return child.closed; }
                @Override public void close() { child.close(); }
            });
            return child;
        }

        private void checkOpen() {
            if (Thread.currentThread() != owner) {
                throw new IllegalStateException("Signal scopes are thread-confined");
            }
            if (closed) throw new IllegalStateException("Signal scope is closed");
        }

        @Override public void close() {
            checkThread();
            if (closed) return;
            closed = true;
            RuntimeException failure = null;
            for (Effect effect : effects) {
                try {
                    effect.close();
                } catch (RuntimeException error) {
                    if (failure == null) failure = error;
                    else failure.addSuppressed(error);
                }
            }
            effects.clear();
            if (failure != null) throw failure;
        }

        private void checkThread() {
            if (Thread.currentThread() != owner) {
                throw new IllegalStateException("Signal scopes are thread-confined");
            }
        }
    }

    public static Scope scope() {
        return new Scope();
    }

    /** Reads signals without subscribing the current computation to them. */
    public static <T> T untracked(Supplier<? extends T> read) {
        Objects.requireNonNull(read, "read");
        Computation previous = ACTIVE.get();
        ACTIVE.remove();
        try {
            return read.get();
        } finally {
            if (previous != null) ACTIVE.set(previous);
        }
    }

    public static <T> WritableSignal<T> signal(T initialValue) {
        return new MutableSignal<>(initialValue);
    }

    public static <T> ReadSignal<T> computed(java.util.function.Supplier<? extends T> calculation) {
        return new ComputedSignal<>(calculation);
    }

    public static Effect effect(EffectBody body) {
        return new ReactiveEffect(body);
    }

    /** Defers and coalesces effects until the outermost batch completes. */
    public static void batch(Runnable changes) {
        Objects.requireNonNull(changes, "changes");
        Scheduler scheduler = SCHEDULER.get();
        scheduler.batchDepth++;
        Throwable actionFailure = null;
        try {
            changes.run();
        } catch (RuntimeException | Error failure) {
            actionFailure = failure;
            throw failure;
        } finally {
            scheduler.batchDepth--;
            if (scheduler.batchDepth == 0) {
                try {
                    scheduler.flush();
                } catch (RuntimeException | Error flushFailure) {
                    if (actionFailure != null) actionFailure.addSuppressed(flushFailure);
                    else throw flushFailure;
                }
            }
        }
    }

    private static void track(Node node) {
        Computation active = ACTIVE.get();
        if (active != null) {
            active.addDependency(node);
        }
    }

    private interface Observer {
        void dependencyChanged();
    }

    private abstract static class Node {
        private final Thread owner = Thread.currentThread();
        private final Set<Observer> observers = new LinkedHashSet<>();

        final void checkThread() {
            if (Thread.currentThread() != owner) {
                throw new IllegalStateException("Signals are thread-confined; access them on their creating thread");
            }
        }

        final void addObserver(Observer observer) { observers.add(observer); }
        final void removeObserver(Observer observer) { observers.remove(observer); }

        final void notifyObservers() {
            Scheduler scheduler = SCHEDULER.get();
            scheduler.batchDepth++;
            try {
                for (Observer observer : new ArrayList<>(observers)) {
                    observer.dependencyChanged();
                }
            } finally {
                scheduler.batchDepth--;
                if (scheduler.batchDepth == 0) scheduler.flush();
            }
        }
    }

    private abstract static class Computation extends Node implements Observer {
        private final Set<Node> dependencies = new LinkedHashSet<>();
        private boolean disposed;

        final void addDependency(Node dependency) {
            checkThread();
            if (dependencies.add(dependency)) {
                dependency.addObserver(this);
            }
        }

        final void clearDependencies() {
            for (Node dependency : dependencies) {
                dependency.removeObserver(this);
            }
            dependencies.clear();
        }

        final void beginTracking() {
            checkThread();
            clearDependencies();
        }

        final Computation previousTracker() {
            Computation previous = ACTIVE.get();
            ACTIVE.set(this);
            return previous;
        }

        final void restoreTracker(Computation previous) {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }

        final boolean disposed() { return disposed; }

        final void disposeDependencies() {
            disposed = true;
            clearDependencies();
        }
    }

    private static final class MutableSignal<T> extends Node implements WritableSignal<T> {
        private T value;

        private MutableSignal(T initialValue) { value = initialValue; }

        @Override public T get() {
            checkThread();
            track(this);
            return value;
        }

        @Override public void set(T next) {
            checkThread();
            if (Objects.equals(value, next)) return;
            value = next;
            notifyObservers();
        }

        @Override public void update(UnaryOperator<T> updater) {
            Objects.requireNonNull(updater, "updater");
            set(updater.apply(get()));
        }
    }

    private static final class ComputedSignal<T> extends Computation implements ReadSignal<T> {
        private final java.util.function.Supplier<? extends T> calculation;
        private boolean dirty = true;
        private boolean computing;
        private T value;

        private ComputedSignal(java.util.function.Supplier<? extends T> calculation) {
            this.calculation = Objects.requireNonNull(calculation, "calculation");
        }

        @Override public T get() {
            checkThread();
            if (computing) throw new IllegalStateException("Circular computed signal dependency");
            track(this);
            if (dirty) recompute();
            return value;
        }

        private void recompute() {
            if (computing) throw new IllegalStateException("Circular computed signal dependency");
            computing = true;
            beginTracking();
            Computation previous = previousTracker();
            try {
                value = calculation.get();
                dirty = false;
            } finally {
                restoreTracker(previous);
                computing = false;
            }
        }

        @Override public void dependencyChanged() {
            checkThread();
            if (!dirty) {
                dirty = true;
                notifyObservers();
            }
        }
    }

    private static final class ReactiveEffect extends Computation implements Effect {
        private final EffectBody body;
        private Runnable cleanup;
        private boolean running;

        private ReactiveEffect(EffectBody body) {
            this.body = Objects.requireNonNull(body, "body");
            try {
                runEffect();
            } catch (RuntimeException | Error failure) {
                disposeDependencies();
                throw failure;
            }
        }

        @Override public void dependencyChanged() {
            checkThread();
            if (!disposed()) SCHEDULER.get().enqueue(this);
        }

        private void runEffect() {
            checkThread();
            if (disposed() || running) return;
            running = true;
            try {
                if (cleanup != null) {
                    Runnable oldCleanup = cleanup;
                    cleanup = null;
                    oldCleanup.run();
                }
                beginTracking();
                Computation previous = previousTracker();
                try {
                    cleanup = body.run();
                } finally {
                    restoreTracker(previous);
                }
            } finally {
                running = false;
            }
        }

        @Override public boolean isDisposed() { return disposed(); }

        @Override public void close() {
            checkThread();
            if (disposed()) return;
            disposeDependencies();
            if (cleanup != null) {
                Runnable oldCleanup = cleanup;
                cleanup = null;
                oldCleanup.run();
            }
        }
    }

    private static final class Scheduler {
        private final Deque<ReactiveEffect> queue = new ArrayDeque<>();
        private final Set<ReactiveEffect> queued = new LinkedHashSet<>();
        private int batchDepth;
        private boolean flushing;

        void enqueue(ReactiveEffect effect) {
            if (queued.add(effect)) queue.addLast(effect);
            if (batchDepth == 0 && !flushing) flush();
        }

        void flush() {
            if (flushing) return;
            flushing = true;
            int runs = 0;
            RuntimeException firstFailure = null;
            try {
                while (!queue.isEmpty()) {
                    if (++runs > MAX_EFFECT_RUNS_PER_FLUSH) {
                        queue.clear();
                        queued.clear();
                        throw new IllegalStateException("Reactive effect cycle exceeded " + MAX_EFFECT_RUNS_PER_FLUSH + " runs");
                    }
                    ReactiveEffect effect = queue.removeFirst();
                    queued.remove(effect);
                    try {
                        effect.runEffect();
                    } catch (RuntimeException failure) {
                        if (firstFailure == null) firstFailure = failure;
                        else firstFailure.addSuppressed(failure);
                    }
                }
            } finally {
                flushing = false;
            }
            if (firstFailure != null) throw firstFailure;
        }
    }
}
