package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.ticket.LegalDocumentResponse;
import vn.unipass.entity.LegalDocument;

@Mapper(componentModel = "spring")
public interface LegalDocumentMapper {

    LegalDocumentResponse toResponse(LegalDocument document);
}
