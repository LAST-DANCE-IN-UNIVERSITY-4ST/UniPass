package vn.unipass.entity;

import java.io.Serializable;
import lombok.*;

/** Composite key of tblRouteVariantStop. Source: docs/database/02-organization-network.md §4.8. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class RouteVariantStopId implements Serializable {

    Integer routeVariantId;
    Short seqNo;
}
