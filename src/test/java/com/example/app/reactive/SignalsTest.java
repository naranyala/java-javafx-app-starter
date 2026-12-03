package com.example.app.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.example.app.reactive.Signals.Effect;
import com.example.app.reactive.Signals.ReadSignal;
import com.example.app.reactive.Signals.WritableSignal;

class SignalsTest {

    @Test
    void computedIsLazyCachedAndInvalidated() {
        WritableSignal<Integer> count = Signals.signal(2);
        AtomicInteger calculations = new AtomicInteger();
        ReadSignal<Integer> doubled = Signals.computed(() -> {
            calculations.incrementAndGet();
            return count.get() * 2;
        });

        assertEquals(0, calculations.get());
        assertEquals(4, doubled.get());
        assertEquals(4, doubled.get());
        assertEquals(1, calculations.get());
        count.set(3);
        assertEquals(6, doubled.get());
        assertEquals(2, calculations.get());
    }

    @Test
    void effectTracksOnlyDependenciesReadInLatestRun() {
        WritableSignal<Boolean> chooseLeft = Signals.signal(true);
        WritableSignal<String> left = Signals.signal("left");
        WritableSignal<String> right = Signals.signal("right");
        List<String> observed = new ArrayList<>();
        Effect effect = Signals.effect(() -> {
            observed.add(chooseLeft.get() ? left.get() : right.get());
            return null;
        });

        chooseLeft.set(false);
        left.set("ignored");
        right.set("selected");

        assertEquals(List.of("left", "right", "selected"), observed);
        effect.close();
    }

    @Test
    void batchCoalescesEffectsAndNestedUpdates() {
        WritableSignal<Integer> value = Signals.signal(0);
        AtomicInteger runs = new AtomicInteger();
        Effect effect = Signals.effect(() -> {
            value.get();
            runs.incrementAndGet();
            return null;
        });

        Signals.batch(() -> {
            value.set(1);
            Signals.batch(() -> value.set(2));
            value.set(3);
        });

        assertEquals(2, runs.get());
        effect.close();
    }

    @Test
    void effectCleanupRunsBeforeRerunAndOnDispose() {
        WritableSignal<Integer> value = Signals.signal(0);
        List<String> events = new ArrayList<>();
        Effect effect = Signals.effect(() -> {
            int current = value.get();
            events.add("run:" + current);
            return () -> events.add("cleanup:" + current);
        });

        value.set(1);
        effect.close();
        value.set(2);

        assertEquals(List.of("run:0", "cleanup:0", "run:1", "cleanup:1"), events);
        assertTrue(effect.isDisposed());
        effect.close();
        assertEquals(4, events.size());
    }

    @Test
    void computedCycleFailsClearly() {
        AtomicReference<ReadSignal<Integer>> reference = new AtomicReference<>();
        ReadSignal<Integer> computed = Signals.computed(() -> reference.get().get());
        reference.set(computed);

        IllegalStateException error = assertThrows(IllegalStateException.class, computed::get);

        assertTrue(error.getMessage().contains("Circular computed"));
    }

    @Test
    void failingEffectDoesNotPreventOtherQueuedEffects() {
        WritableSignal<Integer> value = Signals.signal(0);
        AtomicInteger healthyRuns = new AtomicInteger();
        Effect failing = Signals.effect(() -> {
            if (value.get() == 1) throw new IllegalArgumentException("broken effect");
            return null;
        });
        Effect healthy = Signals.effect(() -> {
            value.get();
            healthyRuns.incrementAndGet();
            return null;
        });

        assertThrows(IllegalArgumentException.class, () -> value.set(1));

        assertEquals(2, healthyRuns.get());
        failing.close();
        healthy.close();
    }

    @Test
    void batchFlushesEffectsEvenWhenChangesThrow() {
        WritableSignal<Integer> value = Signals.signal(0);
        AtomicInteger runs = new AtomicInteger();
        Effect effect = Signals.effect(() -> {
            value.get();
            runs.incrementAndGet();
            return null;
        });

        assertThrows(IllegalStateException.class, () -> Signals.batch(() -> {
            value.set(1);
            throw new IllegalStateException("batch failed");
        }));

        assertEquals(2, runs.get());
        effect.close();
    }

    @Test
    void readsAndWritesAreConfinedToCreatingThread() throws InterruptedException {
        WritableSignal<Integer> value = Signals.signal(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread other = new Thread(() -> {
            try {
                value.set(2);
            } catch (Throwable error) {
                failure.set(error);
            }
        });

        other.start();
        other.join();

        assertFalse(failure.get() == null);
        assertTrue(failure.get() instanceof IllegalStateException);
        assertTrue(failure.get().getMessage().contains("thread-confined"));
        assertEquals(1, value.get());
    }
}
