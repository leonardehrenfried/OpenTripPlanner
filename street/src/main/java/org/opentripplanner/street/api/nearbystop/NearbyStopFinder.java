package org.opentripplanner.street.api.nearbystop;

import java.time.Duration;
import java.util.Collection;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.model.StreetMode;
import org.opentripplanner.street.model.vertex.Vertex;

/**
 * Interface for finding nearby stops from a given vertex. It is used by access and egress searches,
 * and in transfer generation.
 * <p>
 * To find the stops around a coordinate, use a {@link CoordinateNearbyStopFinder}.
 */
public interface NearbyStopFinder {
  /**
   * Return all stops within a certain distance from the given vertex.
   *
   * @param request      The street search parameters. The mode and the direction are taken from
   *                     {@code streetMode} and {@code reverseDirection} instead.
   * @param maxStopCount The maximum stops to return. 0 means no limit.
   */
  Collection<NearbyStop> findNearbyStops(
    Vertex vertex,
    StreetSearchRequest request,
    StreetMode streetMode,
    boolean reverseDirection,
    Duration durationLimit,
    int maxStopCount
  );
}
