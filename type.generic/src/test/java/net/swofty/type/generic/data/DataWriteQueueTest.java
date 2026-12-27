package net.swofty.type.generic.data;

import net.swofty.type.generic.data.domain.PlayerDataService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DataWriteQueueTest {
    @Test
    void failedWritesBlockTransitionsAndCanRecoverAfterStorageReturns() {
        UUID uuid = UUID.randomUUID();
        AtomicBoolean unavailable = new AtomicBoolean(true);
        AtomicInteger stored = new AtomicInteger();
        DataWriteQueue.submit(uuid, "coins", () -> {
            if (unavailable.get()) throw new IllegalStateException("Storage unavailable");
            stored.set(17);
        });

        AtomicBoolean transitioned = new AtomicBoolean();
        assertThrows(IllegalStateException.class,
                () -> PlayerDataService.runLifecycleTransition(uuid, () -> transitioned.set(true)));
        assertFalse(transitioned.get());
        assertEquals(0, stored.get());

        unavailable.set(false);
        PlayerDataService.runLifecycleTransition(uuid, () -> transitioned.set(true));
        assertTrue(transitioned.get());
        assertEquals(17, stored.get());
        DataWriteQueue.remove(uuid);
    }

    @Test
    void laterSuccessfulAssignmentSupersedesTheFailedValue() {
        UUID uuid = UUID.randomUUID();
        AtomicInteger stored = new AtomicInteger();
        DataWriteQueue.submit(uuid, "coins", () -> { throw new IllegalStateException("Storage unavailable"); });
        DataWriteQueue.submit(uuid, "coins", () -> stored.set(42));

        assertDoesNotThrow(() -> DataWriteQueue.drain(uuid));
        assertEquals(42, stored.get());
        DataWriteQueue.remove(uuid);
    }

    @Test
    void removeDoesNotForgetUnwrittenData() {
        UUID uuid = UUID.randomUUID();
        AtomicBoolean unavailable = new AtomicBoolean(true);
        AtomicInteger stored = new AtomicInteger();
        DataWriteQueue.submit(uuid, "inventory", () -> {
            if (unavailable.get()) throw new IllegalStateException("Storage unavailable");
            stored.set(64);
        });
        assertThrows(IllegalStateException.class, () -> DataWriteQueue.remove(uuid));
        unavailable.set(false);
        DataWriteQueue.remove(uuid);
        assertEquals(64, stored.get());
    }

    @Test
    void retriesOnlyLatestFailedAssignmentForEachField() {
        UUID uuid = UUID.randomUUID();
        AtomicBoolean unavailable = new AtomicBoolean(true);
        List<Integer> written = new ArrayList<>();
        for (int value = 1; value <= 3; value++) {
            int snapshot = value;
            DataWriteQueue.submit(uuid, "coins", () -> {
                if (unavailable.get()) throw new IllegalStateException("Storage unavailable");
                written.add(snapshot);
            });
        }
        assertThrows(IllegalStateException.class, () -> DataWriteQueue.drain(uuid));
        unavailable.set(false);
        DataWriteQueue.drain(uuid);
        assertEquals(List.of(3), written);
        DataWriteQueue.remove(uuid);
    }

    @Test
    void interruptedDrainCannotReportSuccessfulPersistence() throws Exception {
        UUID uuid = UUID.randomUUID();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        DataWriteQueue.submit(uuid, "inventory", () -> {
            started.countDown();
            try {
                finish.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                throw new IllegalStateException(exception);
            }
        });
        assertTrue(started.await(5, TimeUnit.SECONDS));
        try {
            Thread.currentThread().interrupt();
            assertThrows(IllegalStateException.class, () -> DataWriteQueue.drain(uuid));
        } finally {
            Thread.interrupted();
            finish.countDown();
            DataWriteQueue.remove(uuid);
        }
    }
}
