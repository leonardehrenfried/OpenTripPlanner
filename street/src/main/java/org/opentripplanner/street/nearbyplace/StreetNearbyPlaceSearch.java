package org.opentripplanner.street.nearbyplace;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.locationtech.jts.geom.Coordinate;
import org.opentripplanner.astar.spi.TraverseVisitor;
import org.opentripplanner.street.api.nearbyplace.NearbyPlaceSearch;
import org.opentripplanner.street.api.nearbyplace.PlaceAtDistance;
import org.opentripplanner.street.api.nearbyplace.PlacesAtVertex;
import org.opentripplanner.street.api.nearbystop.CoordinateLinker;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.api.search.StreetSkipEdgeStrategy;
import org.opentripplanner.street.linking.TemporaryVerticesContainer;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.search.StreetSearchBuilder;
import org.opentripplanner.street.search.state.State;
import org.opentripplanner.street.search.strategy.DominanceFunctions;

/// A [NearbyPlaceSearch] which walks the street graph from the coordinate, which it links to the
/// graph for the duration of the search.
public class StreetNearbyPlaceSearch implements NearbyPlaceSearch {

  private final CoordinateLinker coordinateLinker;
  private final Runnable timeoutCheck;

  /// @param timeoutCheck run before the search, throws to abort a search whose request has timed
  ///                     out
  public StreetNearbyPlaceSearch(CoordinateLinker coordinateLinker, Runnable timeoutCheck) {
    this.coordinateLinker = requireNonNull(coordinateLinker);
    this.timeoutCheck = requireNonNull(timeoutCheck);
  }

  @Override
  public <T> List<PlaceAtDistance<T>> findNearestPlaces(
    Coordinate coordinate,
    double radiusMeters,
    int maxResults,
    PlacesAtVertex<T> placesAtVertex
  ) {
    var collector = new PlaceCollector<>(placesAtVertex, radiusMeters, maxResults);
    try (var temporaryVerticesContainer = new TemporaryVerticesContainer()) {
      var fromVertices = coordinateLinker.linkForWalking(temporaryVerticesContainer, coordinate);
      // TODO: This is incorrect, the configured defaults are not used.
      var request = StreetSearchRequest.of()
        .withWalk(it -> it.withSpeed(1))
        .withMaxTraversalDistance(radiusMeters)
        .build();
      StreetSearchBuilder.of()
        .withPreStartHook(timeoutCheck)
        .withSkipEdgeStrategy(collector.skipEdgeStrategy())
        .withTraverseVisitor(collector)
        .withDominanceFunction(new DominanceFunctions.ShortestDistance())
        .withRequest(request)
        .withFrom(fromVertices)
        .run();
    }
    return collector.nearestPlaces();
  }

  /// Collects the places at the vertices the search reaches.
  static final class PlaceCollector<T> implements TraverseVisitor<State, Edge> {

    private final PlacesAtVertex<T> placesAtVertex;
    private final double radiusMeters;
    private final int maxResults;
    private final List<PlaceAtDistance<T>> placesFound = new ArrayList<>();

    PlaceCollector(PlacesAtVertex<T> placesAtVertex, double radiusMeters, int maxResults) {
      this.placesAtVertex = requireNonNull(placesAtVertex);
      this.radiusMeters = radiusMeters;
      this.maxResults = maxResults;
    }

    @Override
    public void visitEdge(Edge edge) {}

    @Override
    public void visitVertex(State state) {
      double distance = state.getTraversalDistanceMeters();
      for (T place : placesAtVertex.placesAt(state.getVertex())) {
        placesFound.add(new PlaceAtDistance<>(place, distance));
      }
    }

    @Override
    public void visitEnqueue() {}

    /// Skips edges when the furthest distance has been reached. Once the maximum number of places
    /// has been found, the furthest distance is the distance of the place furthest away, and the
    /// search continues along other paths until it. This is to account for the fact that A* does
    /// not traverse edges ordered by distance.
    StreetSkipEdgeStrategy skipEdgeStrategy() {
      return (current, edge) -> current.getTraversalDistanceMeters() > furthestDistance();
    }

    private double furthestDistance() {
      if (placesFound.size() < maxResults) {
        return radiusMeters;
      }
      double furthest = 0;
      for (var place : placesFound) {
        furthest = Math.max(furthest, place.distanceMeters());
      }
      return furthest;
    }

    /// The places found, nearest first, at most `maxResults` of them.
    List<PlaceAtDistance<T>> nearestPlaces() {
      return placesFound
        .stream()
        .sorted(Comparator.comparingDouble(PlaceAtDistance::distanceMeters))
        .limit(maxResults)
        .toList();
    }
  }
}
