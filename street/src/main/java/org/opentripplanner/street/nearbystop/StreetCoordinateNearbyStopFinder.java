package org.opentripplanner.street.nearbystop;

import static java.util.Objects.requireNonNull;

import java.util.List;
import org.locationtech.jts.geom.Coordinate;
import org.opentripplanner.street.api.nearbystop.CoordinateLinker;
import org.opentripplanner.street.api.nearbystop.CoordinateNearbyStopFinder;
import org.opentripplanner.street.api.nearbystop.NearbyStop;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.linking.TemporaryVerticesContainer;
import org.opentripplanner.street.search.StreetSearchBuilder;
import org.opentripplanner.street.search.strategy.DominanceFunctions;

/// Finds the stops within a walking distance of a coordinate, using the street network. The
/// coordinate is linked to the street graph for the duration of the search.
public class StreetCoordinateNearbyStopFinder implements CoordinateNearbyStopFinder {

  private final CoordinateLinker coordinateLinker;
  private final Runnable timeoutCheck;

  /// @param timeoutCheck run before the search, throws to abort a search whose request has timed
  ///                     out
  public StreetCoordinateNearbyStopFinder(
    CoordinateLinker coordinateLinker,
    Runnable timeoutCheck
  ) {
    this.coordinateLinker = requireNonNull(coordinateLinker);
    this.timeoutCheck = requireNonNull(timeoutCheck);
  }

  @Override
  public List<NearbyStop> findNearbyStops(Coordinate coordinate, double radiusMeters) {
    var visitor = new StopFinderTraverseVisitor(radiusMeters);
    try (var temporaryVerticesContainer = new TemporaryVerticesContainer()) {
      var fromVertices = coordinateLinker.linkForWalking(temporaryVerticesContainer, coordinate);
      // TODO: This is incorrect, the configured defaults are not used.
      var request = StreetSearchRequest.of()
        .withWalk(it -> it.withSpeed(1))
        .build();
      StreetSearchBuilder.of()
        .withPreStartHook(timeoutCheck)
        .withSkipEdgeStrategy(visitor.getSkipEdgeStrategy())
        .withTraverseVisitor(visitor)
        .withDominanceFunction(new DominanceFunctions.ShortestDistance())
        .withRequest(request)
        .withFrom(fromVertices)
        .run();
    }
    return visitor.stopsFound();
  }
}
