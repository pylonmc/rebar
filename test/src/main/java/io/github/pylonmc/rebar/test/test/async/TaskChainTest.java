package io.github.pylonmc.rebar.test.test.async;

import io.github.pylonmc.rebar.async.TaskChain;
import io.github.pylonmc.rebar.test.base.SyncTest;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class TaskChainTest extends SyncTest {

    @Override
    protected void test() {
        assertThat(TaskChain.builder().thenDelay(0).build().getTasks())
                .isEmpty();

        assertThatThrownBy(() -> TaskChain.builder().thenDelay(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ticks must be positive");

        TaskChain<Integer> chain = TaskChain.builder()
                .thenDelay(5)
                .thenApplySync(context -> 1)
                .thenApplyAsync(context -> context.getValue() + 1)
                .thenRunSync(context -> {})
                .build();

        List<TaskChain.Task<?, ?>> tasks = chain.getTasks();
        assertThat(tasks).hasSize(4);

        assertThat(tasks.get(0).getAsync()).isFalse();
        assertThat(tasks.get(0).getDelay()).isEqualTo(4);
        assertThat(tasks.get(1).getAsync()).isFalse();
        assertThat(tasks.get(1).getDelay()).isZero();
        assertThat(tasks.get(2).getAsync()).isTrue();
        assertThat(tasks.get(2).getDelay()).isZero();
        assertThat(tasks.get(3).getAsync()).isFalse();
        assertThat(tasks.get(3).getDelay()).isZero();

        TaskChain<Integer> delayedBetweenTasks = TaskChain.builder()
                .thenApplySync(context -> 1)
                .thenDelay(3)
                .thenApplySync(context -> context.getValue() + 1)
                .build();

        List<TaskChain.Task<?, ?>> delayedTasks = delayedBetweenTasks.getTasks();
        assertThat(delayedTasks).hasSize(3);
        assertThat(delayedTasks.get(0).getDelay()).isZero();
        assertThat(delayedTasks.get(1).getDelay()).isEqualTo(2);
        assertThat(delayedTasks.get(2).getDelay()).isZero();
    }
}
