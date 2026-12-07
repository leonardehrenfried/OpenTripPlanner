package org.opentripplanner.street.api.nearbystop;

import java.util.Set;
import org.locationtech.jts.geom.Coordinate;
import org.opentripplanner.street.linking.TemporaryVerticesContainer;
import org.opentripplanner.street.model.vertex.Vertex;

/// Links a coordinate to the street graph, so that a nearby stop search can start there.
@FunctionalInterface
public interface CoordinateLinker {
  /// Return the vertices a walk from `coordinate` starts at. Temporary vertices and edges created
  /// for this are added to `container`, which removes them again when it is closed.
  Set<Vertex> linkForWalking(TemporaryVerticesContainer container, Coordinate coordinate);
}
