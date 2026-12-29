package net.forshen.createtrucksandstuff.waterjet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CutPlannerTest {
    private static final int TANK_SIZE = 1000;

    private final Map<String, List<Cut<String, String>>> cuts = new HashMap<>();

    @BeforeEach
    void addFenderCuts() {
        addCut("casing", "full");
        addCut("full", "half");
        addCut("half", "fender");
    }

    @Test
    void singleCutsAreOneCutEach() {
        addCut("casing", "saddle");

        assertEquals(List.of("full", "saddle"), singleCuts("casing", TANK_SIZE));
    }

    @Test
    void aCutThatLeavesSeveralPartsCountsOnce() {
        cuts.put("casing", List.of(new Cut<>("saddle", 1, 250, 240, "saddle and kingpin"),
            new Cut<>("kingpin", 1, 250, 240, "saddle and kingpin")));

        assertEquals(List.of("saddle"), singleCuts("casing", TANK_SIZE));
    }

    @Test
    void noSingleCutsWithoutARecipe() {
        assertEquals(List.of(), singleCuts("stone", TANK_SIZE));
    }

    @Test
    void towardsAddsUpEveryCut() {
        CutPlan<String, String> plan = towards("casing", "fender", TANK_SIZE).orElseThrow();

        assertEquals(3, plan.cuts().size());
        assertEquals("fender", plan.part());
        assertEquals(750, plan.water());
        assertEquals(720, plan.duration());
    }

    @Test
    void towardsIsEmptyWhenTheItemIsWanted() {
        assertTrue(towards("half", "half", TANK_SIZE).isEmpty());
    }

    @Test
    void towardsIsEmptyWhenOutOfReach() {
        assertTrue(towards("half", "full", TANK_SIZE).isEmpty());
    }

    @Test
    void towardsTakesTheShortestWay() {
        addCut("casing", "half");

        assertEquals(1, towards("casing", "half", TANK_SIZE).orElseThrow().cuts().size());
    }

    @Test
    void towardsEndsInACircle() {
        addCut("fender", "casing");

        assertTrue(towards("casing", "stone", TANK_SIZE).isEmpty());
    }

    @Test
    void tooMuchWaterForTheTankIsNoPlan() {
        assertTrue(towards("casing", "fender", 500).isEmpty());
        assertEquals(List.of(), singleCuts("casing", 200));
    }

    // the parts it does not cut on would be lost
    @Test
    void towardsNeverCutsOnFromSeveralParts() {
        cuts.put("casing", List.of(new Cut<>("full", 8, 250, 240, "casing to panels")));

        assertEquals(1, towards("casing", "full", TANK_SIZE).orElseThrow().cuts().size());
        assertTrue(towards("casing", "half", TANK_SIZE).isEmpty());
    }

    @Test
    void partsOfListsEveryPartOnceNearestFirst() {
        addCut("casing", "saddle");
        addCut("fender", "casing");

        assertEquals(List.of("full", "saddle", "half", "fender"), CutPlanner.partsOf("casing", this::cutsOf));
        assertEquals(List.of(), CutPlanner.partsOf("stone", this::cutsOf));
    }

    @Test
    void partsOfNeverCutsOnFromSeveralParts() {
        cuts.put("casing", List.of(new Cut<>("full", 8, 250, 240, "casing to panels")));

        assertEquals(List.of("full"), CutPlanner.partsOf("casing", this::cutsOf));
    }

    private void addCut(String item, String part) {
        cuts.computeIfAbsent(item, key -> new ArrayList<>()).add(new Cut<>(part, 1, 250, 240, item + " to " + part));
    }

    private List<Cut<String, String>> cutsOf(String item) {
        return cuts.getOrDefault(item, List.of());
    }

    private List<String> singleCuts(String item, int tankSize) {
        return CutPlanner.singleCuts(item, this::cutsOf, tankSize).stream().map(CutPlan::part).toList();
    }

    private Optional<CutPlan<String, String>> towards(String item, String wanted, int tankSize) {
        return CutPlanner.towards(item, this::cutsOf, wanted::equals, tankSize);
    }
}
