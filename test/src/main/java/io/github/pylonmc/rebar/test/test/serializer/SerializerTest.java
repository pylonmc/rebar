package io.github.pylonmc.rebar.test.test.serializer;

import io.github.pylonmc.rebar.test.RebarTest;
import io.github.pylonmc.rebar.test.base.SyncTest;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.function.BiPredicate;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

public class SerializerTest<T> extends SyncTest {
    private final NamespacedKey testKey;
    private final T value;
    private final PersistentDataType<?, T> type;
    private final BiPredicate<T, T> comparisonStrategy;
    private final Function<T, String> logger;

    public SerializerTest(String test, T value, PersistentDataType<?, T> type, BiPredicate<T, T> comparisonStrategy, Function<T, String> logger) {
        super();
        this.testKey = new NamespacedKey(RebarTest.instance(), "serializer-" + test);
        this.value = value;
        this.type = type;
        this.comparisonStrategy = comparisonStrategy;
        this.logger = logger;
    }

    @Override
    public void test() {
        NamespacedKey key = new NamespacedKey(RebarTest.instance(), "key");

        ItemStack stack = ItemStack.of(Material.ACACIA_BOAT);
        stack.editPersistentDataContainer( pdc -> pdc.set(key, type, value));

        T deserializedValue = stack.getPersistentDataContainer().get(key, type);
        assertThat(deserializedValue)
                .matches(value -> comparisonStrategy.test(value, this.value), "Serialized value should match original value\nOriginal: " + logger.apply(this.value) + "\nSerialized: " + logger.apply(deserializedValue));
    }

    @Override
    public NamespacedKey getKey() {
        return testKey;
    }

    public static <T> SerializerTest<T> of(String test, T value, PersistentDataType<?, T> type) {
        return new SerializerTest<>(test, value, type, Object::equals, Object::toString);
    }

    public static <T> SerializerTest<T> of(String test, T value, PersistentDataType<?, T> type, BiPredicate<T, T> comparisonStrategy) {
        return new SerializerTest<>(test, value, type, comparisonStrategy, Object::toString);
    }

    public static <T> SerializerTest<T> of(String test, T value, PersistentDataType<?, T> type, Function<T, String> logger) {
        return new SerializerTest<>(test, value, type, Object::equals, logger);
    }

    public static <T> SerializerTest<T> of(String test, T value, PersistentDataType<?, T> type, BiPredicate<T, T> comparisonStrategy, Function<T, String> logger) {
        return new SerializerTest<>(test, value, type, comparisonStrategy, logger);
    }
}
