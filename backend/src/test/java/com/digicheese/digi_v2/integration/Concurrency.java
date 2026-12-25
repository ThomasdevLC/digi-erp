package com.digicheese.digi_v2.integration;

import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

final class Concurrency {

    private Concurrency() {}

    // Starts both actions at the same time and returns whether each one succeeded
    static List<Boolean> runTogether(Runnable first, Runnable second) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CyclicBarrier start = new CyclicBarrier(2);
            List<Future<Boolean>> results = List.of(first, second).stream()
                    .map(action -> executor.submit(() -> {
                        start.await();
                        return succeeds(action);
                    }))
                    .toList();
            return List.of(results.getFirst().get(), results.getLast().get());
        }
    }

    // Only a business refusal is a failure: a deadlock would raise another exception and fail the test
    static boolean succeeds(Runnable action) {
        try {
            action.run();
            return true;
        } catch (BusinessRuleException | BusinessConflictException exception) {
            return false;
        }
    }
}
