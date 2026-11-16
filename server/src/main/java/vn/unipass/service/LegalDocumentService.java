package vn.unipass.service;

import java.util.List;
import vn.unipass.dto.response.ticket.LegalDocumentResponse;

/** Reads the legal documents behind the ticket prices. Source: docs/database/06-fare-catalog.md; UNI-90 Q14. */
public interface LegalDocumentService {

    /** The official documents the ticket prices rest on, for the "Căn cứ pháp lý" lines of the order confirmation. */
    List<LegalDocumentResponse> listTicketPriceBasis();
}
