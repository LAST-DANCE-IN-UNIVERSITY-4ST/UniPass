package vn.unipass.entity;

import java.io.Serializable;
import java.time.LocalDate;
import lombok.*;

/** Composite key of tblRouteOperator. Source: docs/database/02-organization-network.md §4.5. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class RouteOperatorId implements Serializable {

    Integer routeId;
    Integer organizationId;
    LocalDate validFrom;
}
