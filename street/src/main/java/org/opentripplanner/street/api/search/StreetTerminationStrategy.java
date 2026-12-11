package org.opentripplanner.street.api.search;

import java.time.Duration;
import java.util.function.Predicate;
import org.opentripplanner.street.search.StreetSearchBuilder;

/// Decides when a street search stops, from what it knows about the vertex it has just reached,
/// see [StreetSearchBuilder#withTerminationStrategy(StreetTerminationStrategy)].
@FunctionalInterface
public interface StreetTerminationStrategy {
  /// A strategy which stops the search once it has been running for longer than `limit`.
  static StreetTerminationStrategy maxDuration(Duration limit) {
    long limitSeconds = limit.toSeconds();
    return current -> current.getElapsedTimeSeconds() > limitSeconds;
  }

  /// A strategy which stops the search once it has reached `maxCount` vertices which `counts`
  /// accepts. A vertex which the search reaches more than once counts more than once.
  static StreetTerminationStrategy maxCount(int maxCount, Predicate<VertexArrivalView> counts) {
    return new StreetTerminationStrategy() {
      private int count = 0;

      @Override
      public boolean shouldTerminate(VertexArrivalView current) {
        if (counts.test(current)) {
          count++;
        }
        return count >= maxCount;
      }
    };
  }

  /// Whether the search should stop after reaching the vertex of `current`. The search reaches
  /// vertices in the order of their weight, so the first vertex it stops at is the cheapest one.
  boolean shouldTerminate(VertexArrivalView current);
}
