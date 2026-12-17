package br.com.bassi.tessera.ticket.service;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

final class ExecucaoConcorrente {

    record Resultado(int sucessos, int falhas) {
    }

    private ExecucaoConcorrente() {
    }

    static Resultado executar(int threads, Runnable tarefa) {

        var largada = new CountDownLatch(1);
        var sucessos = new AtomicInteger();
        var falhas = new AtomicInteger();

        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                executor.submit(() -> {
                    try {
                        largada.await();
                        tarefa.run();
                        sucessos.incrementAndGet();
                    } catch (Exception e) {
                        falhas.incrementAndGet();
                    }
                });
            }
            largada.countDown();
        }

        return new Resultado(sucessos.get(), falhas.get());
    }
}
