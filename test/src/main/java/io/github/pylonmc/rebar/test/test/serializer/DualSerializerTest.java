package io.github.pylonmc.rebar.test.test.serializer;

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType;
import io.github.pylonmc.rebar.test.RebarTest;
import io.github.pylonmc.rebar.test.base.SyncTest;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.function.BiPredicate;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

public class DualSerializerTest<T> extends SyncTest {
    private final NamespacedKey testKey;
    private final T value;
    private final PersistentDataType<?, T> type;
    private final BytesPersistentDataType<T> bytesType;
    private final BiPredicate<T, T> comparisonStrategy;
    private final Function<T, String> logger;

    public DualSerializerTest(String test, T value, PersistentDataType<?, T> type, BytesPersistentDataType<T> bytesType, BiPredicate<T, T> comparisonStrategy, Function<T, String> logger) {
        super();
        this.testKey = new NamespacedKey(RebarTest.instance(), "dual-serializer-" + test);
        this.value = value;
        this.type = type;
        this.bytesType = bytesType;
        this.comparisonStrategy = comparisonStrategy;
        this.logger = logger;
    }

    @Override
    public void test() {
        NamespacedKey key = new NamespacedKey(RebarTest.instance(), "key");
        NamespacedKey bytesKey = new NamespacedKey(RebarTest.instance(), "bytes_key");

        ItemStack stack = ItemStack.of(Material.ACACIA_BOAT);
        stack.editPersistentDataContainer( pdc -> {
            pdc.set(key, type, value);
            pdc.set(bytesKey, bytesType, value);
        });

        T deserializedValue = stack.getPersistentDataContainer().get(key, type);
        assertThat(deserializedValue)
                .matches(value -> comparisonStrategy.test(value, this.value), "Serialized value should match original value\nOriginal: " + logger.apply(this.value) + "\nSerialized: " + logger.apply(deserializedValue));

        T deserializedBytesValue = stack.getPersistentDataContainer().get(bytesKey, bytesType);
        assertThat(deserializedBytesValue)
                .matches(value -> comparisonStrategy.test(value, this.value), "Serialized bytes value should match original value\nOriginal: " + logger.apply(this.value) + "\nSerialized: " + logger.apply(deserializedBytesValue));
    }

    @Override
    public NamespacedKey getKey() {
        return testKey;
    }

    public static <T> DualSerializerTest<T> of(String test, T value, PersistentDataType<?, T> type, BytesPersistentDataType<T> bytesType) {
        return new DualSerializerTest<>(test, value, type, bytesType, Object::equals, Object::toString);
    }

    public static <T> DualSerializerTest<T> of(String test, T value, PersistentDataType<?, T> type, BytesPersistentDataType<T> bytesType, BiPredicate<T, T> comparisonStrategy) {
        return new DualSerializerTest<>(test, value, type, bytesType, comparisonStrategy, Object::toString);
    }

    public static <T> DualSerializerTest<T> of(String test, T value, PersistentDataType<?, T> type, BytesPersistentDataType<T> bytesType, Function<T, String> logger) {
        return new DualSerializerTest<>(test, value, type, bytesType, Object::equals, logger);
    }

    public static <T> DualSerializerTest<T> of(String test, T value, PersistentDataType<?, T> type, BytesPersistentDataType<T> bytesType, BiPredicate<T, T> comparisonStrategy, Function<T, String> logger) {
        return new DualSerializerTest<>(test, value, type, bytesType, comparisonStrategy, logger);
    }
}
