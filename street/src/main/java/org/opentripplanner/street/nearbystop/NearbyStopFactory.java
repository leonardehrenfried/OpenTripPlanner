package org.opentripplanner.street.nearbystop;

import static org.opentripplanner.street.api.nearbystop.NearbyStop.ofZeroDistance;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.opentripplanner.street.api.nearbystop.NearbyStop;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.model.StreetMode;
import org.opentripplanner.street.model.vertex.TransitStopVertex;
import org.opentripplanner.street.search.state.State;

public class NearbyStopFactory {

  /**
   * Create zero distance NearbyStops given a list of TransitStopVertices. The states are created
   * with the rules of a transfer request: they start at the epoch and have no envelopes.
   */
  public static List<NearbyStop> nearbyStopsForTransitStopVertices(
    Set<TransitStopVertex> stopVertices,
    boolean reverseDirection,
    StreetSearchRequest request,
    StreetMode mode
  ) {
    if (stopVertices.isEmpty()) {
      return List.of();
    }

    var streetSearchRequest = StreetSearchRequest.copyOf(request)
      .withFromEnvelope(null)
      .withToEnvelope(null)
      .withStartTime(Instant.EPOCH)
      .withArriveBy(reverseDirection)
      .withMode(mode)
      .build();

    return stopVertices
      .stream()
      .map(s -> ofZeroDistance(s.getId(), new State(s, streetSearchRequest)))
      .toList();
  }
}
