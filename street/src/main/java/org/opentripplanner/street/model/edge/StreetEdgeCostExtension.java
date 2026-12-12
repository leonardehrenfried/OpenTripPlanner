package org.opentripplanner.street.model.edge;

import org.opentripplanner.street.api.request.StreetSearchRequest;
import org.opentripplanner.street.search.TraverseMode;

/**
 * This interface allows us to set ONE extension for adding extra cost to an {@link StreetEdge}.
 */
public interface StreetEdgeCostExtension {
  /**
   * This is method is called from the street edge and allows an extension to add extra cost.
   *
   * @param request The request of the search which traverses the edge.
   *
   * @return zero(0) - no extra cost is added, or a positive value.
   */
  double calculateExtraCost(StreetSearchRequest request, int edgeLength, TraverseMode traverseMode);
}
