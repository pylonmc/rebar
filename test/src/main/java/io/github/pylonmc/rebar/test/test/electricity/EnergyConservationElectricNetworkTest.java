package io.github.pylonmc.rebar.test.test.electricity;

import com.google.common.util.concurrent.AtomicDouble;
import io.github.pylonmc.rebar.config.RebarConfig;
import io.github.pylonmc.rebar.electricity.ElectricNetwork;
import io.github.pylonmc.rebar.electricity.ElectricityManager;
import io.github.pylonmc.rebar.electricity.nodes.ElectricAcceptorNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConnectorNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConsumerNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricProducerNode;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/**
 * Native Rebar integration regressions for producer-debit conservation.
 * Use the exact native tick interval rather than assuming a 20-tick second.
 * No Slimeworks code or second electricity network is involved.
 */
public final class EnergyConservationElectricNetworkTest extends ElectricityTest {
    private static final double EPSILON = 1e-5;

    @Override
    @SuppressWarnings("deprecation")
    protected void test() {
        double seconds = RebarConfig.ELECTRICITY_TICK_INTERVAL / 20.0;
        assertThat(seconds).isPositive();
        rejectedConsumerIsNotDebited(seconds);
        partialStorageIsBilledInEnergyUnits(seconds);
        fundedLoadAndStorageConserveTogether(seconds);
        partialStorageDoesNotOverbookSharedWire(seconds);
        exhaustedWireCannotSpinOrChargeFailedConsumer();
        invalidAcceptorReceiptMustStopNetwork();
        ElectricityManager.clear();
    }

    @SuppressWarnings("deprecation")
    private static void rejectedConsumerIsNotDebited(double seconds) {
        ElectricityManager.clear();
        var source = new ElectricProducerNode("conservation_source", POSITION, 20.0);
        var small = new ElectricConsumerNode("conservation_small", POSITION, 10.0);
        var large = new ElectricConsumerNode("conservation_large", POSITION, 15.0);
        var debit = new AtomicDouble();
        source.onPowerTake(debit::addAndGet);
        ElectricityManager.addNode(source);
        ElectricityManager.addNode(small);
        ElectricityManager.addNode(large);
        source.connect(small);
        source.connect(large);

        // The failed 15 W candidate must not consume the 10 W remaining
        // after the fully funded 10 W load, including on a cached tick.
        for (int tick = 0; tick < 2; tick++) {
            debit.set(0);
            ElectricityManager.tick();
            assertThat(small.isPowered()).isTrue();
            assertThat(large.isPowered()).isFalse();
            assertThat(debit.get()).isCloseTo(10.0 * seconds, within(EPSILON));
        }

        source.setPower(25.0);
        debit.set(0);
        ElectricityManager.tick();
        assertThat(small.isPowered()).isTrue();
        assertThat(large.isPowered()).isTrue();
        assertThat(debit.get()).isCloseTo(25.0 * seconds, within(EPSILON));

        source.setPower(0.0);
        debit.set(0);
        ElectricityManager.tick();
        assertThat(small.isPowered()).isFalse();
        assertThat(large.isPowered()).isFalse();
        assertThat(debit.get()).isCloseTo(0.0, within(EPSILON));
    }

    @SuppressWarnings("deprecation")
    private static void partialStorageIsBilledInEnergyUnits(double seconds) {
        ElectricityManager.clear();
        var source = new ElectricProducerNode("partial_storage_source", POSITION, 20.0);
        var storage = new ElectricAcceptorNode("partial_storage_sink", POSITION);
        var debit = new AtomicDouble();
        var accepted = new AtomicDouble();
        var offered = new AtomicDouble();
        var calls = new AtomicInteger();
        source.onPowerTake(debit::addAndGet);
        storage.onAccept(energy -> {
            if (calls.getAndIncrement() != 0) return 0.0;
            offered.set(energy);
            double value = Math.min(1.0, energy);
            accepted.addAndGet(value);
            return value;
        });
        ElectricityManager.addNode(source);
        ElectricityManager.addNode(storage);
        source.connect(storage);
        ElectricityManager.tick();
        assertThat(offered.get()).isCloseTo(20.0 * seconds, within(EPSILON));
        assertThat(debit.get()).isCloseTo(accepted.get(), within(EPSILON));
        assertThat(accepted.get()).isPositive();
        assertThat(debit.get()).isLessThanOrEqualTo(20.0 * seconds + EPSILON);
    }

    @SuppressWarnings("deprecation")
    private static void fundedLoadAndStorageConserveTogether(double seconds) {
        ElectricityManager.clear();
        var source = new ElectricProducerNode("mixed_source", POSITION, 20.0);
        var load = new ElectricConsumerNode("mixed_load", POSITION, 10.0);
        var storage = new ElectricAcceptorNode("mixed_storage", POSITION);
        var debit = new AtomicDouble();
        var accepted = new AtomicDouble();
        var offered = new AtomicDouble();
        var calls = new AtomicInteger();
        source.onPowerTake(debit::addAndGet);
        storage.onAccept(energy -> {
            if (calls.getAndIncrement() != 0) return 0.0;
            offered.set(energy);
            double value = Math.min(1.0, energy);
            accepted.addAndGet(value);
            return value;
        });
        ElectricityManager.addNode(source);
        ElectricityManager.addNode(load);
        ElectricityManager.addNode(storage);
        source.connect(load);
        source.connect(storage);
        ElectricityManager.tick();
        assertThat(load.isPowered()).isTrue();
        assertThat(offered.get()).isCloseTo(10.0 * seconds, within(EPSILON));
        assertThat(debit.get()).isCloseTo(10.0 * seconds + accepted.get(), within(EPSILON));
        assertThat(debit.get()).isLessThanOrEqualTo(20.0 * seconds + EPSILON);
    }

    @SuppressWarnings("deprecation")
    private static void partialStorageDoesNotOverbookSharedWire(double seconds) {
        ElectricityManager.clear();
        var source = new ElectricProducerNode("wire_source", POSITION, 20.0);
        var connector = new ElectricConnectorNode("wire_connector", POSITION);
        var partial = new ElectricAcceptorNode("wire_partial", POSITION);
        var full = new ElectricAcceptorNode("wire_full", POSITION);
        var debit = new AtomicDouble();
        var first = new AtomicDouble();
        var second = new AtomicDouble();
        var partialCalls = new AtomicInteger();
        source.onPowerTake(debit::addAndGet);
        partial.onAccept(energy -> {
            if (partialCalls.getAndIncrement() != 0) return 0.0;
            double value = Math.min(1.0, energy);
            first.addAndGet(value);
            return value;
        });
        full.onAccept(energy -> {
            second.addAndGet(energy);
            return energy;
        });
        ElectricityManager.addNode(source);
        ElectricityManager.addNode(connector);
        ElectricityManager.addNode(partial);
        ElectricityManager.addNode(full);
        source.connect(connector);
        connector.connect(partial);
        connector.connect(full);
        var edge = new ElectricNetwork.Edge(source, connector);
        edge.setPowerLimit(20);
        try {
            ElectricityManager.tick();
            assertThat(first.get()).isPositive();
            assertThat(second.get()).isPositive();
            assertThat(first.get() + second.get()).isCloseTo(20.0 * seconds, within(EPSILON));
            assertThat(debit.get()).isCloseTo(first.get() + second.get(), within(EPSILON));
        } finally {
            edge.clearData();
        }
    }

    @SuppressWarnings("deprecation")
    private static void exhaustedWireCannotSpinOrChargeFailedConsumer() {
        ElectricityManager.clear();
        var source = new ElectricProducerNode("limited_source", POSITION, 20.0);
        var connector = new ElectricConnectorNode("limited_connector", POSITION);
        var load = new ElectricConsumerNode("limited_load", POSITION, 10.0);
        var debit = new AtomicDouble();
        source.onPowerTake(debit::addAndGet);
        ElectricityManager.addNode(source);
        ElectricityManager.addNode(connector);
        ElectricityManager.addNode(load);
        source.connect(connector);
        connector.connect(load);
        var edge = new ElectricNetwork.Edge(connector, load);
        edge.setPowerLimit(5);
        try {
            ElectricityManager.tick();
            assertThat(load.isPowered()).isFalse();
            assertThat(debit.get()).isCloseTo(0.0, within(EPSILON));
        } finally {
            edge.clearData();
        }
    }

    @SuppressWarnings("deprecation")
    private static void invalidAcceptorReceiptMustStopNetwork() {
        ElectricityManager.clear();
        var source = new ElectricProducerNode("bad_storage_source", POSITION, 20.0);
        var storage = new ElectricAcceptorNode("bad_storage_sink", POSITION);
        source.onPowerTake(energy -> {
            throw new AssertionError("An invalid acceptor cannot debit a producer");
        });
        storage.onAccept(energy -> energy * 2);
        ElectricityManager.addNode(source);
        ElectricityManager.addNode(storage);
        source.connect(storage);
        assertThatThrownBy(ElectricityManager::tick)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("over-offered");
    }
}
