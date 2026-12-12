package org.opentripplanner.ext.flex.flexpathcalculator;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.opentripplanner.framework.application.OTPRequestTimeoutException;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.api.search.StreetSearchTree;
import org.opentripplanner.street.model.StreetMode;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.street.search.StreetSearchBuilder;
import org.opentripplanner.street.search.strategy.DominanceFunctions;

/**
 * StreetFlexPathCalculator calculates the driving times and distances based on the street network
 * using the AStar algorithm.
 * <p>
 * Note that it caches the whole search tree the first time it encounters a new fromVertex.
 * Subsequent requests from the same fromVertex can fetch the path to the toVertex from the existing
 * search tree. This one-to-many approach is needed to make the performance acceptable.
 * <p>
 * Because we will have lots of searches with the same origin when doing access searches and a
 * lot of searches with the same destination when doing egress searches, the calculator needs to be
 * configured so that the caching is done with either the origin or destination vertex as the key.
 * The one-to-many search will then either be done in the forward or the reverse direction depending
 * on this configuration.
 */
public class StreetFlexPathCalculator implements FlexPathCalculator {

  private final Map<Vertex, StreetSearchTree> cache = new HashMap<>();
  private final boolean reverseDirection;
  private final Duration maxFlexTripDuration;

  public StreetFlexPathCalculator(boolean reverseDirection, Duration maxFlexTripDuration) {
    this.reverseDirection = reverseDirection;
    this.maxFlexTripDuration = maxFlexTripDuration;
  }

  @Override
  public FlexPath calculateFlexPath(
    Vertex fromv,
    Vertex tov,
    int boardStopPosition,
    int alightStopPosition
  ) {
    // These are the origin and destination vertices from the perspective of the one-to-many search,
    // which may be reversed
    Vertex originVertex = reverseDirection ? tov : fromv;
    Vertex destinationVertex = reverseDirection ? fromv : tov;

    var tree = cache.computeIfAbsent(originVertex, this::routeToMany);
    var arrival = tree.arrivalAt(destinationVertex);
    if (arrival == null) {
      return null;
    }

    // Computing the geometry is a surprisingly expensive operation, so it is delayed until it's
    // actually needed. Most flex paths are never shown to the user, so this improves performance
    // quite a bit.
    return new FlexPath(
      (int) arrival.traversalDistance(),
      (int) arrival.duration().toSeconds(),
      () -> arrival.toSerializable().geometry()
    );
  }

  private StreetSearchTree routeToMany(Vertex vertex) {
    // TODO: This is incorrect, the configured defaults are not used.
    var streetRequest = StreetSearchRequest.of()
      .withMode(StreetMode.CAR)
      .withArriveBy(reverseDirection)
      .withMaxDuration(maxFlexTripDuration)
      .build();

    return StreetSearchBuilder.of()
      .withPreStartHook(OTPRequestTimeoutException::checkForTimeout)
      .withDominanceFunction(new DominanceFunctions.EarliestArrival())
      .withRequest(streetRequest)
      .withFrom(reverseDirection ? null : vertex)
      .withTo(reverseDirection ? vertex : null)
      .getSearchTree();
  }
}
