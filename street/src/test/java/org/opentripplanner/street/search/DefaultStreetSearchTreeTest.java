package org.opentripplanner.street.search;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.model.StreetModelFactory;

class DefaultStreetSearchTreeTest {

  private static final StreetSearchRequest REQUEST = StreetSearchRequest.of().build();

  private final StreetSearchBuilder search = StreetSearchBuilder.of()
    .withPreStartHook(() -> {})
    .withRequest(REQUEST);

  @Test
  void terminatedByTerminationStrategy() {
    var a = StreetModelFactory.intersectionVertex(0, 0);
    var b = StreetModelFactory.intersectionVertex(0, 0.001);
    var c = StreetModelFactory.intersectionVertex(0, 0.002);
    StreetModelFactory.streetEdge(a, b);
    StreetModelFactory.streetEdge(b, c);

    // The search adds the neighbours of a vertex before it checks whether to terminate there
    var tree = search
      .withFrom(a)
      .withTerminationStrategy(current -> current.getVertex() == a)
      .getSearchTree();

    assertTrue(tree.isTerminated());
    assertNull(tree.durationAt(c));
  }

  @Test
  void notTerminatedWhenTheSearchRunsOut() {
    var a = StreetModelFactory.intersectionVertex(0, 0);
    var b = StreetModelFactory.intersectionVertex(0, 0.001);
    StreetModelFactory.streetEdge(a, b);

    var tree = search
      .withFrom(a)
      .withTerminationStrategy(_ -> false)
      .getSearchTree();

    assertFalse(tree.isTerminated());
    assertNotNull(tree.durationAt(b));
    assertNotNull(tree.pathAt(b));
  }
}
