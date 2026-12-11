package org.opentripplanner.ext.carpooling.street;

import java.time.Duration;
import org.jspecify.annotations.Nullable;
import org.opentripplanner.framework.application.OTPRequestTimeoutException;
import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.api.search.StreetSearchTree;
import org.opentripplanner.street.api.search.StreetSkipEdgeStrategy;
import org.opentripplanner.street.model.StreetMode;
import org.opentripplanner.street.model.vertex.Vertex;
import org.opentripplanner.street.search.StreetSearchBuilder;
import org.opentripplanner.street.search.strategy.DominanceFunctions;

/** The car search that builds a shortest-path tree. */
public final class CarTreeSearch {

  private CarTreeSearch() {}

  /**
   * A car shortest-path tree from {@code root}, or to it when {@code reverse}. Nothing is expanded
   * past {@code searchLimit}, nor where {@code alsoSkip}, if given, skips.
   */
  public static StreetSearchTree carTree(
    Vertex root,
    boolean reverse,
    Duration searchLimit,
    @Nullable StreetSkipEdgeStrategy alsoSkip
  ) {
    var streetSearchRequest = reverse
      ? StreetSearchRequest.of().withMode(StreetMode.CAR).withArriveBy(true).build()
      : StreetSearchRequest.of().withMode(StreetMode.CAR).build();
    var skipEdgeStrategy = StreetSkipEdgeStrategy.maxDuration(searchLimit);
    if (alsoSkip != null) {
      skipEdgeStrategy = skipEdgeStrategy.or(alsoSkip);
    }
    var builder = StreetSearchBuilder.of()
      .withPreStartHook(OTPRequestTimeoutException::checkForTimeout)
      .withSkipEdgeStrategy(skipEdgeStrategy)
      .withDominanceFunction(new DominanceFunctions.EarliestArrival())
      .withRequest(streetSearchRequest);

    if (reverse) {
      return builder.withTo(root).getSearchTree();
    }

    return builder.withFrom(root).getSearchTree();
  }
}
