package org.opentripplanner.street.nearbystop;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.opentripplanner.core.model.id.FeedScopedId;
import org.opentripplanner.street.api.nearbystop.CoordinateNearbyStopFinder;
import org.opentripplanner.street.api.nearbystop.NearbyStop;
import org.opentripplanner.street.api.nearbystop.NearbyStopFinder;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.geometry.SphericalDistanceLibrary;
import org.opentripplanner.street.geometry.WgsCoordinate;
import org.opentripplanner.street.model.StreetMode;
import org.opentripplanner.street.model.vertex.Vertex;

public class StraightLineNearbyStopFinder implements NearbyStopFinder, CoordinateNearbyStopFinder {

  /**
   * The default walk speed of the routing request preferences, used to turn the duration limit
   * into a distance.
   */
  private static final double DEFAULT_WALK_SPEED = 1.35;

  private final Function<Envelope, Collection<StopPosition>> queryNearbyStops;

  private StraightLineNearbyStopFinder(
    Function<Envelope, Collection<StopPosition>> queryNearbyStops
  ) {
    this.queryNearbyStops = queryNearbyStops;
  }

  /**
   * @param queryNearbyStops returns the stops within an envelope
   * @param stopId           the id of a stop
   * @param coordinate       the coordinate of a stop
   */
  public static <T> StraightLineNearbyStopFinder of(
    Function<Envelope, ? extends Collection<? extends T>> queryNearbyStops,
    Function<T, FeedScopedId> stopId,
    Function<T, WgsCoordinate> coordinate
  ) {
    return new StraightLineNearbyStopFinder(envelope ->
      queryNearbyStops
        .apply(envelope)
        .stream()
        .map(stop -> new StopPosition(stopId.apply(stop), coordinate.apply(stop)))
        .toList()
    );
  }

  /**
   * Return all stops within a certain radius of the given vertex, using straight-line distance
   * independent of streets. If the origin vertex is a StopVertex, the result will include it.
   */
  @Override
  public List<NearbyStop> findNearbyStops(Coordinate coordinate, double radiusMeters) {
    List<NearbyStop> stopsFound = new ArrayList<>();
    Envelope envelope = new Envelope(coordinate);
    envelope.expandBy(
      SphericalDistanceLibrary.metersToLonDegrees(radiusMeters, coordinate.y),
      SphericalDistanceLibrary.metersToDegrees(radiusMeters)
    );
    for (StopPosition it : queryNearbyStops.apply(envelope)) {
      double distance = Math.round(
        SphericalDistanceLibrary.distance(coordinate, it.coordinate().asJtsCoordinate())
      );
      if (distance < radiusMeters) {
        NearbyStop sd = new NearbyStop(it.stopId(), distance, null, null);
        stopsFound.add(sd);
      }
    }

    stopsFound.sort(NearbyStop::compareTo);

    return stopsFound;
  }

  /**
   * Find nearby stops using straight line distance.
   */
  @Override
  public List<NearbyStop> findNearbyStops(
    Vertex vertex,
    StreetSearchRequest request,
    StreetMode streetMode,
    boolean reverseDirection,
    Duration durationLimit,
    int maxStopCount
  ) {
    return findNearbyStopsViaDirectTransfers(vertex, durationLimit, maxStopCount);
  }

  private List<NearbyStop> findNearbyStopsViaDirectTransfers(
    Vertex vertex,
    Duration durationLimit,
    int maxStopCount
  ) {
    // TODO why we use default speed here?
    double limitMeters = durationLimit.toSeconds() * DEFAULT_WALK_SPEED;
    Coordinate c0 = vertex.getCoordinate();
    List<NearbyStop> stopsFound = findNearbyStops(c0, limitMeters);

    if (maxStopCount > 0 && stopsFound.size() > maxStopCount) {
      return List.copyOf(stopsFound.subList(0, maxStopCount));
    }

    return stopsFound;
  }

  private record StopPosition(FeedScopedId stopId, WgsCoordinate coordinate) {}
}
