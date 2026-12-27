package net.swofty.type.generic.data;

import org.tinylog.Logger;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DataWriteQueue {
    private static final long IDLE_POLL_MILLIS = 250;

    private static final Map<UUID, PlayerQueue> queues = new ConcurrentHashMap<>();

    private DataWriteQueue() {}

    public static void submit(UUID uuid, String key, Runnable write) {
        if (uuid == null) {
            write.run();
            return;
        }
        queues.computeIfAbsent(uuid, PlayerQueue::new).submit(key, write);
    }

    public static void drain(UUID uuid) {
        if (uuid == null) return;
        PlayerQueue queue = queues.get(uuid);
        if (queue != null) queue.awaitIdle();
    }

    public static void drainAll() {
        IllegalStateException failure = null;
        for (PlayerQueue queue : queues.values()) {
            try {
                queue.awaitIdle();
            } catch (IllegalStateException exception) {
                if (failure == null) failure = new IllegalStateException("Failed to drain player data writes");
                failure.addSuppressed(exception);
            }
        }
        if (failure != null) throw failure;
    }

    public static void remove(UUID uuid) {
        if (uuid == null) return;
        PlayerQueue queue = queues.get(uuid);
        if (queue != null) {
            queue.awaitIdle();
            queues.remove(uuid, queue);
        }
    }

    private record PendingWrite(String key, Runnable write) {}
    private record FailedWrite(PendingWrite write, Exception cause) {}

    private static final class PlayerQueue {
        private final UUID uuid;
        private final Deque<PendingWrite> pending = new ArrayDeque<>();
        private final Map<String, FailedWrite> failed = new LinkedHashMap<>();
        private Thread worker;

        private PlayerQueue(UUID uuid) {
            this.uuid = uuid;
        }

        private synchronized void submit(String key, Runnable write) {
            pending.add(new PendingWrite(key, write));
            if (worker == null) worker = Thread.startVirtualThread(this::run);
        }

        private void run() {
            while (true) {
                PendingWrite next;
                synchronized (this) {
                    next = pending.poll();
                    if (next == null) {
                        worker = null;
                        notifyAll();
                        return;
                    }
                }
                try {
                    next.write().run();
                    synchronized (this) {
                        failed.remove(next.key());
                    }
                } catch (Exception exception) {
                    synchronized (this) {
                        failed.put(next.key(), new FailedWrite(next, exception));
                    }
                    Logger.error(exception, "Failed to write datapoint {} for user {}", next.key(), uuid);
                }
            }
        }

        private synchronized void awaitIdle() {
            if (Thread.currentThread() == worker) return;
            awaitPending();
            if (failed.isEmpty()) return;

            // These writes assign complete field values. Retry only the latest failed
            // assignment per key, before allowing a save, transfer or unload to proceed.
            failed.values().forEach(failure -> pending.add(failure.write()));
            worker = Thread.startVirtualThread(this::run);
            awaitPending();
            if (!failed.isEmpty()) {
                IllegalStateException failure = new IllegalStateException("Unsaved datapoints for user " + uuid);
                failed.values().forEach(write -> failure.addSuppressed(write.cause()));
                throw failure;
            }
        }

        private void awaitPending() {
            while (worker != null || !pending.isEmpty()) {
                try {
                    wait(IDLE_POLL_MILLIS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for player data writes", e);
                }
            }
        }
    }
}
