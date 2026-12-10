package org.opentripplanner.astar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AStarTest {

  @Test
  void simple() {
    var vA = vertex("A");
    var vB = vertex("B");
    var vC = vertex("C");

    edges(vA, vB, 10);
    edges(vB, vC, 10);

    var tree = TestAStarBuilder.ofDefault(vA, vC).build().getShortestPathTree();

    var state = tree.getState(vC);

    assertEquals(20, state.getWeight());
    assertEquals(vC, state.getVertex());
  }

  @Test
  void twoOptions() {
    var vA = vertex("A");
    var vB1 = vertex("B1");
    var vB2 = vertex("B2");
    var vC = vertex("C");

    edges(vA, vB1, 10);
    edges(vA, vB2, 20);
    edges(vB1, vC, 11);
    edges(vB2, vC, 11);

    var tree = TestAStarBuilder.ofDefault(vA, vC).build().getShortestPathTree();

    var state = tree.getState(vC);

    assertEquals(21, state.getWeight());
    assertEquals(vC, state.getVertex());
  }

  @Test
  void moreEdgesButLowerCost() {
    var from = vertex("A");
    var vB1 = vertex("B1");
    var vB2 = vertex("B2");
    var vC = vertex("C");
    var to = vertex("D");

    edges(from, vB1, 10);
    edges(from, vB2, 5);
    edges(vB1, to, 20);
    edges(vB2, vC, 5);
    edges(vC, to, 5);

    var tree = TestAStarBuilder.ofDefault(from, to).build().getShortestPathTree();

    var state = tree.getState(to);

    assertEquals(15, state.getWeight());
    assertEquals(to, state.getVertex());
  }

  @Test
  void terminatedByTerminationStrategy() {
    var vA = vertex("A");
    var vB = vertex("B");
    var vC = vertex("C");

    edges(vA, vB, 10);
    edges(vB, vC, 10);

    var tree = TestAStarBuilder.ofDefault(vA, vC)
      .withTerminationStrategy(state -> state.getVertex() == vA)
      .build()
      .getShortestPathTree();

    assertTrue(tree.isTerminated());
    assertNull(tree.getState(vC));
  }

  @Test
  void notTerminatedWhenReachingTheGoal() {
    var vA = vertex("A");
    var vB = vertex("B");

    edges(vA, vB, 10);

    var tree = TestAStarBuilder.ofDefault(vA, vB)
      .withTerminationStrategy(state -> false)
      .build()
      .getShortestPathTree();

    assertFalse(tree.isTerminated());
  }

  private TestVertex vertex(String label) {
    return new TestVertex(label);
  }

  private void edges(TestVertex from, TestVertex to, double weight) {
    new TestEdge(from, to, weight);
    new TestEdge(to, from, weight);
  }
}
