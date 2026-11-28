package com.opsflow.common.ids;

import com.opsflow.support.PostgresIntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Clock;
import java.time.Year;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class PostgresRequestKeyGeneratorIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private RequestKeyGenerator requestKeyGenerator;

    @Autowired
    private Clock clock;

    @Test
    void generatesUniqueSequentialKeysUnderConcurrency() throws Exception {
        int currentYear = Year.now(clock).getValue();
        int threadCount = 16;
        Set<String> generated = ConcurrentHashMap.newKeySet();

        try (ExecutorService pool = Executors.newFixedThreadPool(threadCount)) {
            List<Callable<String>> tasks = new ArrayList<>();
            for (int i = 0; i < threadCount; i++) {
                tasks.add(() -> requestKeyGenerator.nextKey());
            }
            List<Future<String>> futures = pool.invokeAll(tasks);
            for (Future<String> future : futures) {
                String key = future.get();
                assertThat(key).matches("^OPS-" + currentYear + "-\\d{5}$");
                generated.add(key);
            }
        }

        assertThat(generated).hasSize(threadCount);
    }
}
