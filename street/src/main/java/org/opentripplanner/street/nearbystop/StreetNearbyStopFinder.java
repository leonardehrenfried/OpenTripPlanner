package org.opentripplanner.street.nearbystop;

import static java.util.Objects.requireNonNull;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.locationtech.jts.geom.Coordinate;
import org.opentripplanner.astar.spi.SkipEdgeStrategy;
import org.opentripplanner.astar.spi.TraverseVisitor;
import org.opentripplanner.astar.strategy.DurationSkipEdgeStrategy;
import org.opentripplanner.astar.strategy.MaxCountTerminationStrategy;
import org.opentripplanner.core.model.id.FeedScopedId;
import org.opentripplanner.street.api.nearbystop.CoordinateLinker;
import org.opentripplanner.street.api.nearbystop.CoordinateNearbyStopFinder;
import org.opentripplanner.street.api.nearbystop.NearbyStop;
import org.opentripplanner.street.api.nearbystop.NearbyStopFinder;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.linking.TemporaryVerticesContainer;
import org.opentripplanner.street.model.StreetMode;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.model.edge.ExtensionRequestContext;
import org.opentripplanner.street.model.vertex.TemporaryStreetLocation;
import org.opentripplanner.street.model.vertex.TransitStopVertex;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.street.search.StreetSearchBuilder;
import org.opentripplanner.street.search.state.State;
import org.opentripplanner.street.search.strategy.DominanceFunctions;

public class StreetNearbyStopFinder implements NearbyStopFinder, CoordinateNearbyStopFinder {

  @Nullable
  private final CoordinateLinker coordinateLinker;

  private final Collection<ExtensionRequestContext> extensionRequestContexts;
  private final Set<FeedScopedId> ignoreStops;
  private final boolean includeAreaStops;
  private final Runnable timeoutCheck;

  /**
   * Construct a NearbyStopFinder for the given graph and search radius.
   *
   * @param ignoreStops A set of stop ids to ignore and not return NearbyStops for.
   */
  private StreetNearbyStopFinder(
    @Nullable CoordinateLinker coordinateLinker,
    Collection<ExtensionRequestContext> extensionRequestContexts,
    Set<FeedScopedId> ignoreStops,
    boolean includeAreaStops,
    Runnable timeoutCheck
  ) {
    // This is temporarily nullable as we don't need it when we don't link coordinates, but soon
    // setting this everywhere will be easier once construction is moved to dagger
    this.coordinateLinker = coordinateLinker;
    this.extensionRequestContexts = requireNonNull(extensionRequestContexts);
    this.ignoreStops = requireNonNull(ignoreStops);
    this.includeAreaStops = includeAreaStops;
    this.timeoutCheck = requireNonNull(timeoutCheck);
  }

  /**
   * @param coordinateLinker links the origin of {@link #findNearbyStops(Coordinate, double)}, may
   *                         be {@code null} if that method is not used.
   */
  public static Builder of(@Nullable CoordinateLinker coordinateLinker) {
    return new Builder(coordinateLinker);
  }

  @Override
  public List<NearbyStop> findNearbyStops(Coordinate coordinate, double radiusMeters) {
    StopFinderTraverseVisitor visitor = new StopFinderTraverseVisitor(radiusMeters);
    findClosestUsingStreets(
      coordinate.getY(),
      coordinate.getX(),
      visitor,
      visitor.getSkipEdgeStrategy()
    );
    return visitor.stopsFound();
  }

  /**
   * Return all stops within a certain radius of the given vertex, using network distance along
   * streets. If the origin vertex is a StopVertex, the result will include it; this characteristic
   * is essential for associating the correct stop with each trip pattern in the vicinity.
   */
  @Override
  public Collection<NearbyStop> findNearbyStops(
    Vertex vertex,
    StreetSearchRequest request,
    StreetMode streetMode,
    boolean reverseDirection,
    Duration durationLimit,
    int maxStopCount
  ) {
    return findNearbyStops(
      Set.of(vertex),
      request,
      streetMode,
      reverseDirection,
      durationLimit,
      maxStopCount
    );
  }

  /**
   * TODO we probably should get rid of this method and use the one below this. This is copied from
   * {@code StreetNearbyPlaceFinder} in the application module.
   */
  private void findClosestUsingStreets(
    double lat,
    double lon,
    TraverseVisitor<State, Edge> visitor,
    SkipEdgeStrategy<State, Edge> skipEdgeStrategy
  ) {
    // RR dateTime defaults to currentTime.
    // If elapsed time is not capped, searches are very slow.
    try (var temporaryVerticesContainer = new TemporaryVerticesContainer()) {
      var fromVertices = requireNonNull(coordinateLinker).linkForWalking(
        temporaryVerticesContainer,
        new Coordinate(lon, lat)
      );
      // Make a normal OTP routing request so we can traverse edges and use GenericAStar
      // TODO make a function that builds normal routing requests from profile requests
      // TODO: This is incorrect, the configured defaults are not used.
      var request = StreetSearchRequest.of()
        .withWalk(it -> it.withSpeed(1))
        .build();
      StreetSearchBuilder.of()
        .withPreStartHook(timeoutCheck)
        .withSkipEdgeStrategy(skipEdgeStrategy)
        .withTraverseVisitor(visitor)
        .withDominanceFunction(new DominanceFunctions.ShortestDistance())
        .withRequest(request)
        .withFrom(fromVertices)
        .run();
    }
  }

  /**
   * Return all stops within a certain radius of the given vertex, using network distance along
   * streets. If the origin vertex is a StopVertex, the result will include it.
   *
   * @param originVertices   the origin point of the street search.
   * @param reverseDirection if true the paths returned instead originate at the nearby stops and
   *                         have the originVertex as the destination.
   * @param maxStopCount     The maximum stops to return. 0 means no limit. Regardless of the
   *                         maxStopCount we will always return all the directly connected stops.
   */
  public Collection<NearbyStop> findNearbyStops(
    Set<Vertex> originVertices,
    StreetSearchRequest request,
    StreetMode streetMode,
    boolean reverseDirection,
    Duration durationLimit,
    int maxStopCount
  ) {
    timeoutCheck.run();

    var stopsFound = NearbyStopFactory.nearbyStopsForTransitStopVertices(
      getFilteredTransitStopVertices(originVertices),
      reverseDirection,
      request,
      streetMode
    );

    // Return only the origin vertices if there are no valid street modes
    if (
      streetMode == StreetMode.NOT_SET || (maxStopCount > 0 && stopsFound.size() >= maxStopCount)
    ) {
      return stopsFound;
    }
    stopsFound = new ArrayList<>(stopsFound);

    var visitor = new NearbyStopFinderVisitor(
      originVertices,
      ignoreStops,
      reverseDirection,
      includeAreaStops
    );

    var streetSearch = StreetSearchBuilder.of()
      .withPreStartHook(timeoutCheck)
      .withSkipEdgeStrategy(new DurationSkipEdgeStrategy<>(durationLimit))
      .withDominanceFunction(new DominanceFunctions.MinimumWeight())
      .withTraverseVisitor(visitor)
      .withRequest(
        StreetSearchRequest.copyOf(request)
          .withMode(streetMode)
          .withExtensionRequestContexts(extensionRequestContexts)
          .withArriveBy(reverseDirection)
          .build()
      )
      .withFrom(reverseDirection ? null : originVertices)
      .withTo(reverseDirection ? originVertices : null);

    if (maxStopCount > 0) {
      streetSearch.withTerminationStrategy(
        new MaxCountTerminationStrategy<>(maxStopCount, this::hasReachedStop)
      );
    }

    streetSearch.getShortestPathTree();

    stopsFound.addAll(visitor.transitStopsFound());

    if (includeAreaStops) {
      for (var statesForAreaStopIds : visitor.statesForAreaStopIds()) {
        var areaStopId = statesForAreaStopIds.getKey();
        var min = statesForAreaStopIds.getValue();

        // If the best state for this AreaStop is a SplitterVertex, we want to get the
        // TemporaryStreetLocation instead. This allows us to reach SplitterVertices in both
        // directions when routing later.
        if (min.getBackState().getVertex() instanceof TemporaryStreetLocation) {
          min = min.getBackState();
        }

        stopsFound.add(NearbyStop.nearbyStopForState(min, areaStopId));
      }
    }

    return stopsFound;
  }

  /**
   * Checks if the {@code state} is at a transit vertex and if it's final, which means that the
   * state can actually board a vehicle.
   * <p>
   * This is important because there can be cases where states that cannot actually board the
   * vehicle can dominate those that can thereby leading to zero found stops when this predicate is
   * used with the {@link MaxCountTerminationStrategy}.
   * <p>
   * An example of this would be an egress/reverse search with a very high walk reluctance where
   * the states that speculatively rent a vehicle move the walk states down the A* priority queue
   * until the required number of stops are reached to abort the search, leading to zero egress
   * results.
   */
  private boolean hasReachedStop(State state) {
    var vertex = state.getVertex();
    if (vertex instanceof TransitStopVertex tsv && state.isFinal()) {
      return !ignoreStops.contains(tsv.getId());
    } else {
      return false;
    }
  }

  private Set<TransitStopVertex> getFilteredTransitStopVertices(Set<Vertex> vertices) {
    return vertices
      .stream()
      .filter(TransitStopVertex.class::isInstance)
      .map(TransitStopVertex.class::cast)
      .filter(v -> !ignoreStops.contains(v.getId()))
      .collect(Collectors.toSet());
  }

  public static class Builder {

    @Nullable
    private final CoordinateLinker coordinateLinker;

    private Collection<ExtensionRequestContext> extensionRequestContexts = List.of();
    private Set<FeedScopedId> ignoreStops = Set.of();
    private boolean includeAreaStops = false;
    private Runnable timeoutCheck = () -> {};

    public Builder(@Nullable CoordinateLinker coordinateLinker) {
      this.coordinateLinker = coordinateLinker;
    }

    /**
     * The search can adjusted using extensions. Each extention may provide its own request context.
     * Set the context here.
     * <p>
     *
     * @see org.opentripplanner.street.model.edge.StreetEdgeCostExtension
     */
    public Builder withExtensionRequestContexts(
      Collection<ExtensionRequestContext> extensionRequestContexts
    ) {
      this.extensionRequestContexts = extensionRequestContexts;
      return this;
    }

    /**
     * Specify a set of stop ids to ignore and not return NearbyStops for.
     */
    public Builder withIgnoreStops(Set<FeedScopedId> ignoreStops) {
      this.ignoreStops = ignoreStops;
      return this;
    }

    /**
     * Also return the area stops of flex trips, reachable from a street vertex where a car can
     * board. Off by default.
     */
    public Builder withAreaStops(boolean includeAreaStops) {
      this.includeAreaStops = includeAreaStops;
      return this;
    }

    /**
     * A check run before each search, which throws to abort a search whose request has timed out.
     * Does nothing by default.
     */
    public Builder withTimeoutCheck(Runnable timeoutCheck) {
      this.timeoutCheck = timeoutCheck;
      return this;
    }

    public StreetNearbyStopFinder build() {
      return new StreetNearbyStopFinder(
        coordinateLinker,
        extensionRequestContexts,
        ignoreStops,
        includeAreaStops,
        timeoutCheck
      );
    }
  }
}
