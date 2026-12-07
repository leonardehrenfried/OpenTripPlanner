package org.opentripplanner.street.nearbystop;

import java.util.List;
import java.util.Set;
import org.opentripplanner.street.api.nearbystop.NearbyStop;
import org.opentripplanner.street.api.path.VertexArrival;
import org.opentripplanner.street.model.vertex.TransitStopVertex;

public class NearbyStopFactory {

  /**
   * Create zero distance NearbyStops given a list of TransitStopVertices. The states are created
   * with the rules of a transfer request: they start at the epoch and have no envelopes.
   */
  public static List<NearbyStop> nearbyStopsForTransitStopVertices(
    Set<TransitStopVertex> stopVertices
  ) {
    if (stopVertices.isEmpty()) {
      return List.of();
    }

    return stopVertices
      .stream()
      .map(s -> new NearbyStop(s.getId(), 0d, s, VertexArrival.EMPTY))
      .toList();
  }
}
