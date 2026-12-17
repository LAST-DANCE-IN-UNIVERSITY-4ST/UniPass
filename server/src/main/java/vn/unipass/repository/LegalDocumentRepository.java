package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.unipass.entity.LegalDocument;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, Integer> {

    // The official documents that at least one ticket price rests on, newest first.
    @Query("select d from LegalDocument d where d.documentStatus = 'OFFICIAL' "
            + "and d.legalDocumentId in (select p.legalDocumentId from TicketPrice p) order by d.effectiveDate desc, d.legalDocumentId")
    List<LegalDocument> findOfficialBehindTicketPrices();
}
