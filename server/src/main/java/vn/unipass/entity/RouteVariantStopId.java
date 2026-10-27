package vn.unipass.entity;

import java.io.Serializable;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class RouteVariantStopId implements Serializable {

    Integer routeVariantId;
    Short seqNo;
}
