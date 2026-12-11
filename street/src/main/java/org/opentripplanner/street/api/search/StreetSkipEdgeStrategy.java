package org.opentripplanner.street.api.search;

import java.time.Duration;
import org.opentripplanner.street.model.edge.Edge;
import org.opentripplanner.street.search.StreetSearchBuilder;

/// Decides which edges a street search doesn't traverse, from what it knows about the vertex it
/// has reached, see [StreetSearchBuilder#withSkipEdgeStrategy(StreetSkipEdgeStrategy)].
@FunctionalInterface
public interface StreetSkipEdgeStrategy {
  /// A strategy which skips every edge once the search has been running for longer than `limit`.
  static StreetSkipEdgeStrategy maxDuration(Duration limit) {
    long limitSeconds = limit.toSeconds();
    return (current, _) -> current.getElapsedTimeSeconds() > limitSeconds;
  }

  /// Whether the search shouldn't traverse `edge` from the vertex of `current`.
  boolean shouldSkip(VertexArrivalView current, Edge edge);

  /// A strategy which skips an edge if this or `other` skips it.
  default StreetSkipEdgeStrategy or(StreetSkipEdgeStrategy other) {
    return (current, edge) -> shouldSkip(current, edge) || other.shouldSkip(current, edge);
  }
}
