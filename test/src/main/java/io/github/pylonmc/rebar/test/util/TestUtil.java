package io.github.pylonmc.rebar.test.util;

import com.destroystokyo.paper.util.SneakyThrow;
import io.github.pylonmc.rebar.async.TaskChain;
import io.github.pylonmc.rebar.test.RebarTest;
import io.github.pylonmc.rebar.util.position.ChunkPosition;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.jetbrains.annotations.CheckReturnValue;
import org.jetbrains.annotations.NotNull;


public final class TestUtil {

    private static final Random random = new Random();

    private TestUtil() {
    }

    public static void setTickRate(int tickRate) {
        Bukkit.getServerTickManager().setTickRate(tickRate);
    }

    public static void resetTickRate() {
        Bukkit.getServerTickManager().setTickRate(20);
    }

    public static void tickSprint(int durationTicks) {
        Bukkit.getServerTickManager().requestGameToSprint(durationTicks);
    }

    public static void stopTickSprint() {
        Bukkit.getServerTickManager().stopSprinting();
    }

    @CheckReturnValue
    public static <T> @NotNull CompletableFuture<T> runSync(@NotNull Callable<T> callable, int delayTicks) {
        return RebarTest.instance().getExecutor().schedule(TaskChain.builder()
                .thenDelay(delayTicks)
                .thenApplySync(_ -> {
                    try {
                        return callable.call();
                    } catch (Exception e) {
                        SneakyThrow.sneaky(e);
                        throw new AssertionError();
                    }
                })
                .build()
        ).getFuture();
    }

    @CheckReturnValue
    public static <T> @NotNull CompletableFuture<T> runSync(@NotNull Callable<T> callable) {
        return runSync(callable, 0);
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> runSync(@NotNull Runnable runnable, int delayTicks) {
        return runSync(() -> {
            runnable.run();
            return null;
        }, delayTicks);
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> runSync(@NotNull Runnable runnable) {
        return runSync(runnable, 0);
    }

    @CheckReturnValue
    public static <T> @NotNull CompletableFuture<T> runAsync(@NotNull Callable<T> callable, int delayTicks) {
        return RebarTest.instance().getExecutor().schedule(TaskChain.builder()
                .thenDelay(delayTicks)
                .thenApplyAsync(_ -> {
                    try {
                        return callable.call();
                    } catch (Exception e) {
                        SneakyThrow.sneaky(e);
                        throw new AssertionError();
                    }
                }).build()
        ).getFuture();
    }

    @CheckReturnValue
    public static <T> @NotNull CompletableFuture<T> runAsync(@NotNull Callable<T> callable) {
        return runAsync(callable, 0);
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> runAsync(@NotNull Runnable runnable, int delayTicks) {
        return runAsync(() -> {
            runnable.run();
            return null;
        }, delayTicks);
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> runAsync(@NotNull Runnable runnable) {
        return runAsync(runnable, 0);
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Chunk> getRandomChunk(boolean waitForUnload) {
        return runAsync(() -> {
            double max = 10000;
            int x = (int) random.nextDouble(-max, max);
            int z = (int) random.nextDouble(-max, max);
            Chunk chunk = RebarTest.testWorld.getChunkAt(x, z);

            if (waitForUnload) {
                while (chunk.isLoaded()) {
                    try {
                        Thread.sleep(5);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                }
            } else {
                chunk.setForceLoaded(true);
            }

            return chunk;
        });
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<List<Chunk>> getRandomChunks(int count, boolean waitForUnload) {
        return runAsync(() -> {
            List<CompletableFuture<Chunk>> futures = new ArrayList<>();
            //noinspection Convert2streamapi
            for (int i = 0; i < count; i++) {
                futures.add(getRandomChunk(waitForUnload));
            }

            return futures.stream()
                    .map(CompletableFuture::join)
                    .toList();
        });
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> sleepTicks(int ticks) {
        return runAsync(() -> null, ticks);
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> sleepAndSprintTicks(int ticks) {
        tickSprint(ticks);
        return sleepTicks(ticks).thenAcceptAsync(_ -> stopTickSprint());
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> waitUntil(BooleanSupplier supplier, int intervalTicks) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTaskTimer(RebarTest.instance(), task -> {
            if (supplier.getAsBoolean()) {
                future.complete(null);
                task.cancel();
            }
        }, 0, intervalTicks);
        return future;
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> waitUntil(BooleanSupplier supplier) {
        return waitUntil(supplier, 1);
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> loadChunk(@NotNull Chunk chunk) {
        return runAsync(() -> {
            runSync(() -> {
                chunk.load();
                chunk.setForceLoaded(true);
            }).join();
            waitUntil(chunk::isLoaded).join();
        });
    }

    @CheckReturnValue
    public static @NotNull CompletableFuture<Void> unloadChunk(@NotNull Chunk chunk) {
        return runAsync(() -> {
            ChunkPosition chunkPosition = new ChunkPosition(chunk);
            runSync(() -> {
                chunk.setForceLoaded(false);
                chunk.unload();
            }).join();
            waitUntil(() -> !chunkPosition.isLoaded()).join();
        });
    }
}
