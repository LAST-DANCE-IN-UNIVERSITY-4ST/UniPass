package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.ticket.LegalDocumentResponse;
import vn.unipass.service.LegalDocumentService;

@Tag(name = "Fare", description = "Thu (Collect): the legal documents the ticket prices rest on (UNI-90).")
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LegalDocumentController {

    LegalDocumentService legalDocumentService;

    @Operation(summary = "Legal documents behind the ticket prices",
            description = "Official documents from tblLegalDocument that at least one ticket price rests on. Public, like the fare catalog.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document list, newest first.")
    })
    @GetMapping("/fares/legal-basis")
    public ApiResponse<List<LegalDocumentResponse>> listLegalBasis() {
        return ApiResponse.success(ResponseMessage.LEGAL_BASIS_SUCCESS, legalDocumentService.listTicketPriceBasis());
    }
}
