package org.opentripplanner.ext.carpooling;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;
import org.opentripplanner.ext.carpooling.street.RoutedSegment;
import org.opentripplanner.street.api.path.StreetPath;
import org.opentripplanner.street.api.path.TestStreetLeg;
import org.opentripplanner.street.api.path.TestStreetPath;
import org.opentripplanner.street.model.StreetModelForTest;
import org.opentripplanner.street.model.StreetTraversalPermission;

/**
 * Builder for creating StreetPath objects for carpooling tests.
 */
public class CarpoolStreetPathBuilder {

  // Walking speed in m/s (OTP default from WalkPreferences)
  private static final double WALKING_SPEED_MPS = 1.33;

  /**
   * Creates a StreetPath with default 5-minute duration.
   */
  public static StreetPath createStreetPath() {
    return createStreetPath(Duration.ofMinutes(5));
  }

  /**
   * Creates a StreetPath with a single walking leg of the given duration along a street named
   * "segment-0".
   *
   * @param duration Total duration for the path
   */
  public static StreetPath createStreetPath(Duration duration) {
    double distanceMeters = duration.toSeconds() * WALKING_SPEED_MPS;
    // The street edge between the vertices names the first one, see
    // StreetVertex#getIntersectionName().
    var from = StreetModelForTest.intersectionVertex(1, 1);
    var to = StreetModelForTest.intersectionVertex(2, 2);
    StreetModelForTest.streetEdgeBuilder(
      from,
      to,
      distanceMeters,
      StreetTraversalPermission.PEDESTRIAN
    )
      .withName("segment-0")
      .buildAndConnect();
    return TestStreetPath.of(
      TestStreetLeg.of()
        .withFrom(from)
        .withTo(to)
        .withDuration(duration)
        .withDistanceMeters(distanceMeters)
        .build()
    );
  }

  /** A driver route segment of the given duration, wrapping {@link #createStreetPath(Duration)}. */
  public static RoutedSegment createSegment(Duration duration) {
    return RoutedSegment.of(createStreetPath(duration));
  }

  /** {@link #createStreetPaths(int)} wrapped as driver route segments. */
  public static List<RoutedSegment> createSegments(int count) {
    return createStreetPaths(count).stream().map(RoutedSegment::of).toList();
  }

  /**
   * Creates multiple StreetPaths with varying durations. Each path has duration = 5 minutes + index
   * minutes.
   *
   * @param count Number of paths to create
   * @return List of StreetPaths with incrementing durations
   */
  public static List<StreetPath> createStreetPaths(int count) {
    return IntStream.range(0, count)
      .mapToObj(i -> createStreetPath(Duration.ofMinutes(5 + i)))
      .toList();
  }
}
