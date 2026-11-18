package vn.unipass.service.impl;

import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.ticket.LegalDocumentResponse;
import vn.unipass.mapper.LegalDocumentMapper;
import vn.unipass.repository.LegalDocumentRepository;
import vn.unipass.service.LegalDocumentService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LegalDocumentServiceImpl implements LegalDocumentService {

    LegalDocumentRepository legalDocumentRepository;
    LegalDocumentMapper legalDocumentMapper;

    // The legal basis shown beside the terms of use; the rows come from tblLegalDocument, nothing is typed in the screen (UNI-90 Q14).
    @Override
    @Transactional(readOnly = true)
    public List<LegalDocumentResponse> listTicketPriceBasis() {
        log.info("[LegalDocumentService.listTicketPriceBasis] Listing the legal documents behind the ticket prices");
        return legalDocumentRepository.findOfficialBehindTicketPrices().stream().map(legalDocumentMapper::toResponse).toList();
    }
}
