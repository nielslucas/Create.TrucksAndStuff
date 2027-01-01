package net.forshen.createtrucksandstuff.track;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Each rut of a road block shows mud when the block under that rut is mud, and dirt otherwise. */
class RutFacesTest {
    /** Two ruts along z, as in the straight road: the middle of each lies over the block beside the road block. */
    private static final List<RutFaces.Face<String>> STRAIGHT = List.of(
        new RutFaces.Face<>("dirt left", -0.62, 0.5, false),
        new RutFaces.Face<>("dirt right", 1.62, 0.5, false),
        new RutFaces.Face<>("mud left outer", -1.06, 0.5, true),
        new RutFaces.Face<>("mud left inner", -0.18, 0.5, true),
        new RutFaces.Face<>("mud right inner", 1.18, 0.5, true),
        new RutFaces.Face<>("mud right outer", 2.06, 0.5, true));

    @Test
    void onFirmGroundIsDirt() {
        assertEquals(List.of("dirt left", "dirt right"), RutFaces.onGround(STRAIGHT, (x, z) -> false));
    }

    @Test
    void onMudIsMud() {
        assertEquals(List.of("mud left outer", "mud left inner", "mud right inner", "mud right outer"),
            RutFaces.onGround(STRAIGHT, (x, z) -> true));
    }

    /** The outer edge hangs over the next block, but the whole rut goes by the block under its middle. */
    @Test
    void eachRutGoesByItsOwnGround() {
        assertEquals(List.of("dirt left", "mud right inner", "mud right outer"),
            RutFaces.onGround(STRAIGHT, (x, z) -> x == 1 && z == 0));
    }

    @Test
    void mudUnderTheMiddleOfTheRoadChangesNothing() {
        assertEquals(List.of("dirt left", "dirt right"),
            RutFaces.onGround(STRAIGHT, (x, z) -> x == 0 && z == 0));
    }

    /** The slope has no mud faces: it lies on its own earth. */
    @Test
    void withoutMudFacesStaysDirt() {
        List<RutFaces.Face<String>> slope = List.of(new RutFaces.Face<>("dirt", 1.5, 0.5, false));

        assertEquals(List.of("dirt"), RutFaces.onGround(slope, (x, z) -> true));
    }
}
