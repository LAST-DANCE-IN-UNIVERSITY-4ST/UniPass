package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.clearing.SettlementTaskResponse;

/**
 * The work waiting for the caller, by what the caller may do. Read-only; nothing is sent.
 * Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §13.1 mục 6, §8; UNI-73 B19.
 */
public interface SettlementTaskService {

    /** Lists the caller's pending work: statements to answer, runs to calculate or submit, runs to approve. Source: QT §8; UNI-73 B19. */
    List<SettlementTaskResponse> listTasks();
}
