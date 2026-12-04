package com.example.app.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.example.app.reactive.Signals.Effect;
import com.example.app.reactive.Signals.ReadSignal;
import com.example.app.reactive.Signals.WritableSignal;

/** Larger graph examples for exercising scheduling, invalidation, and disposal. */
class SignalsStressTest {

    @Test
    void largeFanOutBatchedWritesRunEachEffectOnlyOnce() {
        int fanOut = 1_000;
        WritableSignal<Integer> source = Signals.signal(0);
        AtomicInteger effectRuns = new AtomicInteger();
        List<Effect> effects = new ArrayList<>(fanOut);

        for (int i = 0; i < fanOut; i++) {
            ReadSignal<Integer> view = Signals.computed(() -> source.get() + 1);
            effects.add(Signals.effect(() -> {
                view.get();
                effectRuns.incrementAndGet();
                return null;
            }));
        }

        Signals.batch(() -> {
            for (int value = 1; value <= 1_000; value++) {
                source.set(value);
            }
        });

        assertEquals(fanOut * 2, effectRuns.get(), "initial run plus one coalesced rerun per effect");
        effects.forEach(Effect::close);
        source.set(-1);
        assertEquals(fanOut * 2, effectRuns.get(), "closed effects must no longer observe changes");
    }

    @Test
    void diamondGraphRecomputesSharedComputedOncePerBatch() {
        WritableSignal<Integer> source = Signals.signal(1);
        AtomicInteger sharedCalculations = new AtomicInteger();
        ReadSignal<Integer> shared = Signals.computed(() -> {
            sharedCalculations.incrementAndGet();
            return source.get() * 2;
        });
        ReadSignal<Integer> diamond = Signals.computed(() -> shared.get() + shared.get());
        List<Integer> observed = new ArrayList<>();
        Effect effect = Signals.effect(() -> {
            observed.add(diamond.get());
            return null;
        });

        Signals.batch(() -> {
            source.set(2);
            source.set(3);
            source.set(4);
        });

        assertEquals(List.of(4, 16), observed);
        assertEquals(2, sharedCalculations.get());
        effect.close();
    }

    @Test
    void dynamicDependencySwitchingSurvivesRepeatedBranchChanges() {
        WritableSignal<Boolean> useLeft = Signals.signal(true);
        WritableSignal<Integer> left = Signals.signal(1);
        WritableSignal<Integer> right = Signals.signal(10);
        List<Integer> observed = new ArrayList<>();
        Effect effect = Signals.effect(() -> {
            observed.add(useLeft.get() ? left.get() : right.get());
            return null;
        });

        for (int i = 0; i < 500; i++) {
            useLeft.set((i & 1) != 0);
            left.set(i + 2);
            right.set(i + 20);
        }

        assertEquals(1 + 500 * 2, observed.size());
        assertEquals(501, observed.get(observed.size() - 1));
        effect.close();
    }
}
