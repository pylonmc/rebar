package io.github.pylonmc.rebar.test.test.entity;

import io.github.pylonmc.rebar.test.base.AsyncTest;
import io.github.pylonmc.rebar.util.BinaryBvhTree;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

// tests mostly ChatGPT generated
public class BinaryBvhTreeTest extends AsyncTest {
    @Override
    protected void test() {
        farAwayElementsDoNotProduceFalsePositives();
        insertingEqualElementReturnsFalse();
        insertReturnsFalseForDuplicateElement();
        insertReturnsTrueForNewElement();
        multipleInsertsUpdateSize();
        rayLengthIsRespected();
        rayParallelToFaceCanIntersect();
        rayStartingInsideElementReturnsOrigin();
        rayThatMissesElementReturnsNoIntersections();
        rayTooShortToReachElementReturnsNoIntersections();
        removeExistingElementRemovesItsIntersections();
        removeExistingElementReturnsTrue();
        removeNonexistentElementReturnsFalse();
        removeFindsElementWhenBoundingBoxesOverlap();
        removeOnlyElementLeavesTreeEmpty();
        removeFromEmptyTreeReturnsFalse();
        rotatedBoundingBoxCanBeIntersected();
        scaledBoundingBoxIsIntersectedCorrectly();
        translatedElementIsIntersectedAtCorrectPosition();
        singleElementIsIntersected();
        startsEmpty();

//        TestElement testElement = element();
//        BinaryBvhTree<TestElement> tree = new BinaryBvhTree<>();
//        tree.insert(testElement);
//
//        for (int i = 0; i < 10_000; i++) {
//            tree.insert(element(ThreadLocalRandom.current().nextdouble(1_000), ThreadLocalRandom.current().nextdouble(1_000), ThreadLocalRandom.current().nextdouble(1_000)));
//        }
//        println("Inserted");
//
//        long time = System.nanoTime();
//        assertThat(tree.getClosestIntersection(new Vector3d(0, 0, 0), new Vector3d(0.5, 0, 0))).isNotNull();
//        println(System.nanoTime() - time);
//
//        time = System.nanoTime();
//        tree = BinaryBvhTree.buildFromElements(tree);
//        println(System.nanoTime() - time);
//
//        time = System.nanoTime();
//        assertThat(tree.getClosestIntersection(new Vector3d(0, 0, 0), new Vector3d(0.5, 0, 0))).isNotNull();
//        println(System.nanoTime() - time);
    }

    private record TestElement(
            Vector3d position,
            Matrix4d boundingBoxTransform
    ) implements BinaryBvhTree.Element {

        @Override
        public @NotNull Vector3dc getPosition() {
            return position;
        }

        @Override
        public @NotNull Matrix4dc getBoundingBoxTransform() {
            return boundingBoxTransform;
        }
    }

    private static TestElement element() {
        return element(0, 0, 0);
    }

    private static TestElement element(double x, double y, double z) {
        return element(x, y, z, new Matrix4d());
    }

    private static TestElement element(
            double x,
            double y,
            double z,
            Matrix4d transform
    ) {
        return new TestElement(
                new Vector3d(x, y, z),
                transform
        );
    }

    void startsEmpty() {
        var tree = new BinaryBvhTree<TestElement>();

        assertThat(tree.getSize()).isZero();
        assertThat(tree.getClosestIntersection(
                new Vector3d(0, 0, -5),
                new Vector3d(0, 0, 10)
        )).isNull();
    }

    void insertReturnsTrueForNewElement() {
        var tree = new BinaryBvhTree<TestElement>();

        assertThat(tree.insert(element())).isTrue();
        assertThat(tree.getSize()).isOne();
    }

    void insertReturnsFalseForDuplicateElement() {
        var tree = new BinaryBvhTree<TestElement>();
        var element = element();

        assertThat(tree.insert(element)).isTrue();
        assertThat(tree.insert(element)).isFalse();

        assertThat(tree.getSize()).isOne();
    }

    void insertingEqualElementReturnsFalse() {
        var tree = new BinaryBvhTree<TestElement>();

        assertThat(tree.insert(element(1, 2, 3))).isTrue();
        assertThat(tree.insert(element(1, 2, 3))).isFalse();

        assertThat(tree.getSize()).isOne();
    }

    void multipleInsertsUpdateSize() {
        var tree = new BinaryBvhTree<TestElement>();

        assertThat(tree.insert(element(0, 0, 1))).isTrue();
        assertThat(tree.insert(element(0, 0, 2))).isTrue();
        assertThat(tree.insert(element(0, 0, 3))).isTrue();

        assertThat(tree.getSize()).isEqualTo(3);
    }

    void singleElementIsIntersected() {
        var tree = new BinaryBvhTree<TestElement>();
        tree.insert(element());

        var intersections = tree.getClosestIntersection(
                new Vector3d(0, 0, -2),
                new Vector3d(0, 0, 4)
        );

        assertThat(intersections).isNotNull();
        assertThat(intersections.getSecond().x())
                .isCloseTo(0, offset(1e-6));
        assertThat(intersections.getSecond().y())
                .isCloseTo(0, offset(1e-6));
        assertThat(intersections.getSecond().z())
                .isCloseTo(-0.5, offset(1e-6));
    }

    void rayThatMissesElementReturnsNoIntersections() {
        var tree = new BinaryBvhTree<TestElement>();
        tree.insert(element());

        var intersections = tree.getClosestIntersection(
                new Vector3d(2, 0, -2),
                new Vector3d(0, 0, 4)
        );

        assertThat(intersections).isNull();
    }

    void rayTooShortToReachElementReturnsNoIntersections() {
        var tree = new BinaryBvhTree<TestElement>();
        tree.insert(element());

        var intersections = tree.getClosestIntersection(
                new Vector3d(0, 0, -2),
                new Vector3d(0, 0, 1)
        );

        assertThat(intersections).isNull();
    }

    void rayLengthIsRespected() {
        var tree = new BinaryBvhTree<TestElement>();
        tree.insert(element());

        var intersections = tree.getClosestIntersection(
                new Vector3d(0, 0, -2),
                new Vector3d(0, 0, 2)
        );

        assertThat(intersections).isNotNull();
        assertThat(intersections.getSecond().z())
                .isCloseTo(-0.5, offset(1e-6));
    }

    void translatedElementIsIntersectedAtCorrectPosition() {
        var tree = new BinaryBvhTree<TestElement>();
        tree.insert(element(0, 0, 5));

        var intersections = tree.getClosestIntersection(
                new Vector3d(0, 0, 0),
                new Vector3d(0, 0, 10)
        );

        assertThat(intersections).isNotNull();
        assertThat(intersections.getSecond().z())
                .isCloseTo(4.5, offset(1e-6));
    }

    void scaledBoundingBoxIsIntersectedCorrectly() {
        var tree = new BinaryBvhTree<TestElement>();

        var transform = new Matrix4d()
                .scale(2, 1, 1);

        tree.insert(element(0, 0, 0, transform));

        var intersections = tree.getClosestIntersection(
                new Vector3d(-3, 0, 0),
                new Vector3d(5, 0, 0)
        );

        assertThat(intersections).isNotNull();
        assertThat(intersections.getSecond().x())
                .isCloseTo(-1, offset(1e-6));
    }

    void removeExistingElementReturnsTrue() {
        var tree = new BinaryBvhTree<TestElement>();
        var element = element(0, 0, 2);

        tree.insert(element);

        assertThat(tree.remove(element)).isTrue();
        assertThat(tree.getSize()).isZero();
    }

    void removeExistingElementRemovesItsIntersections() {
        var tree = new BinaryBvhTree<TestElement>();
        var element = element(0, 0, 2);

        tree.insert(element);
        tree.remove(element);

        assertThat(tree.getClosestIntersection(
                new Vector3d(0, 0, 0),
                new Vector3d(0, 0, 10)
        )).isNull();
    }

    void removeNonexistentElementReturnsFalse() {
        var tree = new BinaryBvhTree<TestElement>();

        tree.insert(element(0, 0, 2));

        assertThat(tree.remove(element(0, 0, 5))).isFalse();
        assertThat(tree.getSize()).isOne();
    }

    void removeFromEmptyTreeReturnsFalse() {
        var tree = new BinaryBvhTree<TestElement>();

        assertThat(tree.remove(element())).isFalse();
        assertThat(tree.getSize()).isZero();
    }

    void removeOnlyElementLeavesTreeEmpty() {
        var tree = new BinaryBvhTree<TestElement>();
        var element = element();

        tree.insert(element);

        assertThat(tree.remove(element)).isTrue();
        assertThat(tree.getSize()).isZero();
        assertThat(tree.getClosestIntersection(
                new Vector3d(0, 0, -2),
                new Vector3d(0, 0, 4)
        )).isNull();
    }

    void rayStartingInsideElementReturnsOrigin() {
        var tree = new BinaryBvhTree<TestElement>();
        tree.insert(element());

        var intersections = tree.getClosestIntersection(
                new Vector3d(0, 0, 0),
                new Vector3d(0, 0, 2)
        );

        assertThat(intersections).isNotNull();
        assertThat(intersections.getSecond().x())
                .isCloseTo(0, offset(1e-6));
        assertThat(intersections.getSecond().y())
                .isCloseTo(0, offset(1e-6));
        assertThat(intersections.getSecond().z())
                .isCloseTo(0, offset(1e-6));
    }

    void rayParallelToFaceCanIntersect() {
        var tree = new BinaryBvhTree<TestElement>();
        tree.insert(element());

        var intersections = tree.getClosestIntersection(
                new Vector3d(-2, 0, 0),
                new Vector3d(4, 0, 0)
        );

        assertThat(intersections).isNotNull();
        assertThat(intersections.getSecond().x())
                .isCloseTo(-0.5, offset(1e-6));
    }

    void rotatedBoundingBoxCanBeIntersected() {
        var tree = new BinaryBvhTree<TestElement>();

        var transform = new Matrix4d()
                .rotateZ((double) Math.toRadians(45));

        tree.insert(element(0, 0, 0, transform));

        var intersections = tree.getClosestIntersection(
                new Vector3d(-2, 0, 0),
                new Vector3d(4, 0, 0)
        );

        assertThat(intersections).isNotNull();
    }

    void farAwayElementsDoNotProduceFalsePositives() {
        var tree = new BinaryBvhTree<TestElement>();

        tree.insert(element(100, 0, 10));
        tree.insert(element(200, 0, 20));
        tree.insert(element(300, 0, 30));

        var intersections = tree.getClosestIntersection(
                new Vector3d(0, 0, 0),
                new Vector3d(0, 0, 40)
        );

        assertThat(intersections).isNull();
    }

    void removeFindsElementWhenBoundingBoxesOverlap() {
        var tree = new BinaryBvhTree<TestElement>();

        var first = element(0, 0, 0);
        var second = element(0.75, 0, 0);

        tree.insert(first);
        tree.insert(second);

        assertThat(tree.remove(second)).isTrue();
        assertThat(tree.getSize()).isOne();

        var intersections = tree.getClosestIntersection(
                new Vector3d(-2, 0, 0),
                new Vector3d(4, 0, 0)
        );

        assertThat(intersections).isNotNull();
    }
}

