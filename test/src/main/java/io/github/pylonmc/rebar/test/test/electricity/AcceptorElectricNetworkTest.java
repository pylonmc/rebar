package io.github.pylonmc.rebar.test.test.electricity;

import com.google.common.util.concurrent.AtomicDouble;
import io.github.pylonmc.rebar.config.RebarConfig;
import io.github.pylonmc.rebar.electricity.ElectricityManager;
import io.github.pylonmc.rebar.electricity.nodes.ElectricAcceptorNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricProducerNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.withinPercentage;

public class AcceptorElectricNetworkTest extends ElectricityTest {

    @SuppressWarnings("deprecation")
    @Override
    protected void test() {
        ElectricityManager.clear();
        ElectricProducerNode producer = new ElectricProducerNode("", POSITION, 0);
        ElectricAcceptorNode acceptor = new ElectricAcceptorNode("", POSITION);
        ElectricityManager.addNode(producer);
        ElectricityManager.addNode(acceptor);

        // atomic cause java requires lambda captures to be effectively final
        AtomicDouble acceptedPower = new AtomicDouble();
        AtomicDouble debitedEnergy = new AtomicDouble();
        producer.onPowerTake(debitedEnergy::addAndGet);
        acceptor.onAccept(power -> {
            acceptedPower.addAndGet(power);
            return power;
        });

        producer.setPower(50);
        producer.connect(acceptor);
        ElectricityManager.tick();
        // The acceptor callback receives energy for ONE Rebar network tick,
        // not an unscaled 50 W power rate. At five ticks this is 12.5 units.
        double expectedEnergy = 50.0 * RebarConfig.ELECTRICITY_TICK_INTERVAL / 20.0;
        assertThat(acceptedPower.get()).isCloseTo(expectedEnergy, withinPercentage(1));
        assertThat(debitedEnergy.get()).isCloseTo(acceptedPower.get(), withinPercentage(1));
    }
}
