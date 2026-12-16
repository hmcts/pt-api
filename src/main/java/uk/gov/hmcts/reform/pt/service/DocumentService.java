package uk.gov.hmcts.reform.pt.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.reform.pt.ccd.domain.CaseFileCategory;
import uk.gov.hmcts.reform.pt.ccd.domain.RentDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.DocumentType;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordResponse;
import uk.gov.hmcts.reform.pt.ccd.domain.NoticeOfRentIncreaseDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyAgreementDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.UploadedDocument;
import uk.gov.hmcts.reform.pt.entity.DocumentEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.repository.DocumentRepository;
import uk.gov.hmcts.reform.pt.service.document.CaseDocumentService;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static uk.gov.hmcts.reform.pt.util.NullSafeSetter.setIfNotNull;

@Service
@RequiredArgsConstructor
public class DocumentService {
    private final DocumentRepository documentRepository;
    private final CaseDocumentService caseDocumentService;
    private final CasePartyService casePartyService;

    @Transactional
    public void updateDocumentsForNoticeOfRentIncrease(NoticeOfRentIncreaseDetails details,
                                                       PTCaseEntity ptCaseEntity) {
        this.updateSingleDocument(
            DocumentType.NEW_RENT_INCREASE_NOTICE,
            details.getLandlordNoticeProposingNewRentDocument(),
            ptCaseEntity
        );
        this.updateMultipleDocuments(
            DocumentType.NOTICE_NOT_LEGALLY_VALID_EVIDENCE,
            details.getNoticeNotLegallyValidDocuments(),
            ptCaseEntity
        );
        this.updateMultipleDocuments(
            DocumentType.HARDSHIP_EVIDENCE,
            details.getRentIncreaseHardshipDocuments(),
            ptCaseEntity
        );
    }

    @Transactional
    public void updateDocumentsForPropertyDetails(PropertyDetails details, PTCaseEntity ptCaseEntity) {
        this.updateMultipleDocuments(
            DocumentType.PROPERTY_FLOOR_PLAN,
            details.getFloorPlanDocuments(),
            ptCaseEntity
        );
        this.updateMultipleDocuments(
            DocumentType.OUTSIDE_PROPERTY,
            details.getOutsidePropertyDocuments(),
            ptCaseEntity
        );
        this.updateMultipleDocuments(
            DocumentType.TENANT_REPAIRS_EVIDENCE,
            details.getRepairsEvidenceDocuments(),
            ptCaseEntity
        );
        this.updateMultipleDocuments(
            DocumentType.PROPERTY_ROOMS,
            details.getRoomsDocuments(),
            ptCaseEntity
        );
    }

    @Transactional
    public void updateDocumentsForRentDetails(RentDetails details, PTCaseEntity ptCaseEntity) {
        this.updateMultipleDocuments(
            DocumentType.TENANT_PROPOSED_MARKET_RENT_EVIDENCE,
            details.getSuggestedMarketRentEvidence(),
            ptCaseEntity
        );
    }

    @Transactional
    public void updateDocumentsForLandlordResponse(LandlordResponse details, PTCaseEntity ptCaseEntity) {
        this.updateMultipleDocuments(
            DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS,
            details.getTenancyDetailsResponseEvidence(),
            ptCaseEntity
        );
        this.updateMultipleDocuments(
            DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_PROPERTY_DETAILS,
            details.getPropertyDetailsResponseEvidence(),
            ptCaseEntity
        );
        this.updateMultipleDocuments(
            DocumentType.EVIDENCE_SUPPORTING_RESPONDENT_PROPOSED_RENT_AND_REASONS,
            details.getProposedRentResponseEvidence(),
            ptCaseEntity
        );
    }

    @Transactional
    public void updateDocumentsForTenancyAgreementDetails(TenancyAgreementDetails details, PTCaseEntity ptCaseEntity) {
        this.updateSingleDocument(
            DocumentType.TENANCY_AGREEMENT,
            details.getTenancyAgreementDocument(),
            ptCaseEntity
        );
    }

    @Transactional
    protected void updateSingleDocument(
        DocumentType documentType,
        UploadedDocument uploadedDocument,
        PTCaseEntity ptCaseEntity
    ) {
        if (uploadedDocument == null) {
            return;
        }

        Optional<DocumentEntity> existing = getDocumentsOfTypeForCase(documentType, ptCaseEntity)
            .stream()
            .findFirst();

        DocumentEntity documentEntity = existing.orElseGet(DocumentEntity::new);
        saveDocument(documentEntity, uploadedDocument, documentType, ptCaseEntity);
    }

    @Transactional
    protected void updateMultipleDocuments(
        DocumentType documentType,
        List<ListValue<UploadedDocument>> uploadedDocuments,
        PTCaseEntity ptCaseEntity
    ) {
        if (uploadedDocuments == null) {
            return;
        }

        List<DocumentEntity> existingEntities = getDocumentsOfTypeForCase(documentType, ptCaseEntity);

        for (ListValue<UploadedDocument> item : uploadedDocuments) {
            UploadedDocument uploadedDocument = item == null ? null : item.getValue();
            if (uploadedDocument == null || uploadedDocument.getDocument() == null) {
                continue;
            }

            DocumentEntity documentEntity = existingEntities.stream()
                .filter(entity -> uploadedDocument.getDocument().getUrl().equals(entity.getUrl()))
                .findFirst()
                .orElseGet(DocumentEntity::new);

            saveDocument(documentEntity, uploadedDocument, documentType, ptCaseEntity);
        }
    }

    public List<DocumentEntity> findAllForCase(long caseReference) {
        return documentRepository.findAllByPtCaseCaseReference(caseReference);
    }

    @Transactional
    public boolean deleteDocument(long documentId, long caseReference) {
        return deleteDocument(documentId, caseReference, EnumSet.allOf(DocumentType.class));
    }

    @Transactional
    public boolean deleteDocument(long documentId, long caseReference, Set<DocumentType> allowedTypes) {
        Optional<DocumentEntity> document =
            documentRepository.findByIdAndPtCaseCaseReference(documentId, caseReference);

        if (document.isEmpty() || !allowedTypes.contains(document.get().getDocumentType())) {
            return false;
        }

        documentRepository.deleteByIdAndPtCaseCaseReference(documentId, caseReference);
        caseDocumentService.deleteDocument(document.get().getUrl());

        return true;
    }

    @Transactional
    public boolean deleteDocumentsOfTypeForCase(PTCaseEntity ptCaseEntity, DocumentType documentType) {
        long caseReference = ptCaseEntity
            .getCaseReference();
        ptCaseEntity.getDocuments().removeIf(document -> document.getDocumentType() == documentType);

        return findAllForCase(caseReference).stream()
            .filter(document -> document.getDocumentType() == documentType)
            .map(document -> deleteDocument(document.getId(), caseReference))
            .reduce(false, Boolean::logicalOr);
    }

    private void saveDocument(
        DocumentEntity entity,
        UploadedDocument uploadedDocument,
        DocumentType documentType,
        PTCaseEntity ptCaseEntity
    ) {
        Document document = uploadedDocument.getDocument();

        setIfNotNull(document.getUrl(), entity::setUrl);
        setIfNotNull(document.getFilename(), entity::setFileName);
        setIfNotNull(document.getBinaryUrl(), entity::setBinaryUrl);
        setIfNotNull(uploadedDocument.getSizeInBytes(), entity::setSize);
        setIfNotNull(uploadedDocument.getContentType(), entity::setContentType);
        setIfNotNull(documentType.getLabel(), entity::setDescription);
        entity.setDocumentType(documentType);
        entity.setPtCase(ptCaseEntity);
        entity.setCategoryId(CaseFileCategory.UNCATEGORISED_DOCUMENTS.getId());

        if (entity.getCaseParty() == null) {
            casePartyService.getPartyForCurrentUser(ptCaseEntity).ifPresent(entity::setCaseParty);
        }

        documentRepository.save(entity);
    }

    private List<DocumentEntity> getDocumentsOfTypeForCase(DocumentType type, PTCaseEntity ptCaseEntity) {
        return ptCaseEntity.getDocuments().stream()
            .filter(document -> document.getDocumentType() == type)
            .toList();
    }
}
