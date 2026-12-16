package uk.gov.hmcts.reform.pt.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.reform.pt.ccd.domain.DocumentType;
import uk.gov.hmcts.reform.pt.ccd.domain.LandlordResponse;
import uk.gov.hmcts.reform.pt.ccd.domain.NoticeOfRentIncreaseDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.PropertyDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.RentDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.TenancyAgreementDetails;
import uk.gov.hmcts.reform.pt.ccd.domain.UploadedDocument;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;
import uk.gov.hmcts.reform.pt.entity.DocumentEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.exception.DocumentDeletionException;
import uk.gov.hmcts.reform.pt.repository.DocumentRepository;
import uk.gov.hmcts.reform.pt.service.document.CaseDocumentService;
import uk.gov.hmcts.reform.pt.testsupport.TestFixture;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.pt.ccd.domain.CaseFileCategory.UNCATEGORISED_DOCUMENTS;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    private static final long CASE_REFERENCE = 1234567890123456L;
    private static final String CDAM_URL = "http://cdam/cases/documents/6f1b1c2e-3a4d-4b5c-8d9e-0f1a2b3c4d5e";

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private CaseDocumentService caseDocumentService;

    @Mock
    private CasePartyService casePartyService;

    @InjectMocks
    private DocumentService documentService;

    @Nested
    class DocumentServiceTestUpdateDocuments {
        @Test
        @DisplayName("Should create new DocumentEntity when single document does not already exist")
        void updateSingleDocumentCreatesNew() {
            PTCaseEntity ptCase = caseWithDocuments();

            UploadedDocument newUploadDoc = TestFixture.newUploadDoc("notice", DocumentType.NEW_RENT_INCREASE_NOTICE);

            documentService.updateSingleDocument(DocumentType.NEW_RENT_INCREASE_NOTICE, newUploadDoc, ptCase);

            DocumentEntity saved = captureSingleSave();

            assertThat(saved.getCategoryId()).isEqualTo(UNCATEGORISED_DOCUMENTS.getId());
            assertRequiredDocumentEntityProperties(
                ptCase,
                newUploadDoc,
                saved
            );
        }

        @Test
        @DisplayName("Should set case party from the current user when saving a document")
        void saveDocumentSetsCasePartyForCurrentUser() {
            PTCaseEntity ptCase = caseWithDocuments();
            CasePartyEntity caseParty = CasePartyEntity.builder().build();

            when(casePartyService.getPartyForCurrentUser(ptCase)).thenReturn(Optional.of(caseParty));

            UploadedDocument newUploadDoc = TestFixture.newUploadDoc(
                "notice", DocumentType.NEW_RENT_INCREASE_NOTICE);

            documentService.updateSingleDocument(DocumentType.NEW_RENT_INCREASE_NOTICE, newUploadDoc, ptCase);

            assertThat(captureSingleSave().getCaseParty()).isEqualTo(caseParty);
        }

        @Test
        @DisplayName("Should leave case party null when the current user is not a party on the case")
        void saveDocumentLeavesCasePartyNullWhenUnresolved() {
            PTCaseEntity ptCase = caseWithDocuments();

            when(casePartyService.getPartyForCurrentUser(ptCase)).thenReturn(Optional.empty());

            UploadedDocument newUploadDoc = TestFixture.newUploadDoc(
                "notice", DocumentType.NEW_RENT_INCREASE_NOTICE);

            documentService.updateSingleDocument(DocumentType.NEW_RENT_INCREASE_NOTICE, newUploadDoc, ptCase);

            assertThat(captureSingleSave().getCaseParty()).isNull();
        }

        @Test
        @DisplayName("Should keep the original case party when updating an existing document")
        void saveDocumentKeepsExistingCaseParty() {
            CasePartyEntity originalParty = CasePartyEntity.builder().build();
            DocumentEntity existing = TestFixture.newDocumentEntity(
                "old", DocumentType.NEW_RENT_INCREASE_NOTICE);
            existing.setCaseParty(originalParty);

            PTCaseEntity ptCase = caseWithDocuments(existing);

            UploadedDocument newUploadDoc = TestFixture.newUploadDoc(
                "new_notice", DocumentType.NEW_RENT_INCREASE_NOTICE);

            documentService.updateSingleDocument(DocumentType.NEW_RENT_INCREASE_NOTICE, newUploadDoc, ptCase);

            assertThat(existing.getCaseParty()).isEqualTo(originalParty);
            verify(casePartyService, never()).getPartyForCurrentUser(any());
        }

        @Test
        @DisplayName("Should update existing DocumentEntity when single document of that type already exists")
        void updateSingleDocumentUpdatesExisting() {
            DocumentEntity existing = TestFixture.newDocumentEntity(
                "old", DocumentType.NEW_RENT_INCREASE_NOTICE);

            PTCaseEntity ptCase = caseWithDocuments(existing);

            UploadedDocument newUploadDoc = TestFixture.newUploadDoc(
                "new_notice", DocumentType.NEW_RENT_INCREASE_NOTICE);

            documentService.updateSingleDocument(DocumentType.NEW_RENT_INCREASE_NOTICE, newUploadDoc, ptCase);

            verify(documentRepository).save(existing);
            assertRequiredDocumentEntityProperties(
                ptCase,
                newUploadDoc,
                existing
            );
            assertThat(existing.getCategoryId()).isEqualTo(UNCATEGORISED_DOCUMENTS.getId());
        }

        @Test
        @DisplayName("Should leave an existing document alone when the incoming field is null")
        void updateSingleDocumentLeavesExistingWhenUploadedDocumentIsNull() {
            DocumentEntity existing = TestFixture.newDocumentEntity("hardship", DocumentType.HARDSHIP_EVIDENCE);
            PTCaseEntity ptCase = caseWithDocuments(existing);

            documentService.updateSingleDocument(DocumentType.HARDSHIP_EVIDENCE, null, ptCase);

            verify(documentRepository, never()).delete(existing);
            verify(documentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should update nothing when single uploaded document is null and no existing document exists")
        void updateSingleDocumentDoesNothingWhenUploadedDocumentIsNullAndNoExistingDocument() {
            PTCaseEntity ptCase = caseWithDocuments();

            documentService.updateSingleDocument(DocumentType.HARDSHIP_EVIDENCE, null, ptCase);

            verify(documentRepository, never()).delete(any());
            verify(documentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should upsert multiple documents and leave ones absent from the list alone")
        void updateMultipleDocuments() {
            DocumentEntity existingRoom1 = TestFixture.newDocumentEntity("room1",
                                                                         DocumentType.PROPERTY_ROOMS);
            DocumentEntity existingUntouched = TestFixture.newDocumentEntity("untouched_room",
                                                                             DocumentType.PROPERTY_ROOMS);

            PTCaseEntity ptCase = caseWithDocuments(existingRoom1, existingUntouched);

            UploadedDocument room1Upload = TestFixture.newUploadDocWithSize("room1new",
                                                                            DocumentType.PROPERTY_ROOMS, 500L);
            UploadedDocument room2Upload = TestFixture.newUploadDocWithSize("second_room",
                                                                            DocumentType.PROPERTY_ROOMS, 600L);

            documentService.updateMultipleDocuments(
                DocumentType.PROPERTY_ROOMS,
                List.of(new ListValue<>("1", room1Upload), new ListValue<>("2", room2Upload)),
                ptCase
            );

            verify(documentRepository, never()).delete(existingUntouched);
            verify(documentRepository, never()).delete(existingRoom1);

            List<DocumentEntity> saved = captureSaves(2);
            assertThat(saved).hasSize(2);

            DocumentEntity firstSaved = saved.get(0);
            assertRequiredDocumentEntityProperties(ptCase, room1Upload, firstSaved);

            DocumentEntity secondSaved = saved.get(1);
            assertRequiredDocumentEntityProperties(ptCase, room2Upload, secondSaved);
        }

        @Test
        @DisplayName("Should update all documents for notice of rent increase")
        void updateDocumentsForNoticeOfRentIncreaseUpdatesAllDocuments() {
            PTCaseEntity ptCase = caseWithDocuments();

            UploadedDocument noticeDoc = TestFixture.newUploadDoc("notice",
                                                                  DocumentType.NEW_RENT_INCREASE_NOTICE);
            UploadedDocument legalDoc = TestFixture.newUploadDoc("invalid",
                                                                 DocumentType.NOTICE_NOT_LEGALLY_VALID_EVIDENCE);
            UploadedDocument hardshipDoc = TestFixture.newUploadDoc("hardship",
                                                                    DocumentType.HARDSHIP_EVIDENCE);

            NoticeOfRentIncreaseDetails details = NoticeOfRentIncreaseDetails.builder()
                .landlordNoticeProposingNewRentDocument(noticeDoc)
                .noticeNotLegallyValidDocuments(singleItemList(legalDoc))
                .rentIncreaseHardshipDocuments(singleItemList(hardshipDoc))
                .build();

            documentService.updateDocumentsForNoticeOfRentIncrease(details, ptCase);

            List<DocumentEntity> savedDocs = captureSaves(3);
            assertThat(savedDocs).extracting(DocumentEntity::getDocumentType)
                .containsExactlyInAnyOrder(
                    DocumentType.NEW_RENT_INCREASE_NOTICE,
                    DocumentType.NOTICE_NOT_LEGALLY_VALID_EVIDENCE,
                    DocumentType.HARDSHIP_EVIDENCE);
        }

        @Test
        @DisplayName("Should update all documents for property details")
        void updateDocumentsForPropertyDetailsUpdatesAllDocuments() {
            PTCaseEntity ptCase = caseWithDocuments();

            UploadedDocument floorPlanDoc = TestFixture.newUploadDoc("floor",
                                                                     DocumentType.PROPERTY_FLOOR_PLAN);
            UploadedDocument outsidePropertyDoc = TestFixture.newUploadDoc("outside",
                                                                           DocumentType.OUTSIDE_PROPERTY);
            UploadedDocument repairsDoc = TestFixture.newUploadDoc("repairs",
                                                                   DocumentType.TENANT_REPAIRS_EVIDENCE);
            UploadedDocument roomDoc = TestFixture.newUploadDoc("room",
                                                                DocumentType.PROPERTY_ROOMS);

            PropertyDetails details = PropertyDetails.builder()
                .floorPlanDocuments(singleItemList(floorPlanDoc))
                .outsidePropertyDocuments(singleItemList(outsidePropertyDoc))
                .repairsEvidenceDocuments(singleItemList(repairsDoc))
                .roomsDocuments(singleItemList(roomDoc))
                .build();

            documentService.updateDocumentsForPropertyDetails(details, ptCase);

            List<DocumentEntity> savedDocs = captureSaves(4);
            assertThat(savedDocs).extracting(DocumentEntity::getDocumentType)
                .containsExactlyInAnyOrder(
                    DocumentType.PROPERTY_FLOOR_PLAN,
                    DocumentType.OUTSIDE_PROPERTY,
                    DocumentType.TENANT_REPAIRS_EVIDENCE,
                    DocumentType.PROPERTY_ROOMS);
        }

        @Test
        @DisplayName("Should update document for rent details when evidence document is present")
        void updateDocumentsForRentDetailsUpdatesDocument() {
            PTCaseEntity ptCase = caseWithDocuments();

            UploadedDocument rentDoc = TestFixture.newUploadDoc("market-rent",
                                                                DocumentType.TENANT_PROPOSED_MARKET_RENT_EVIDENCE);

            RentDetails details = RentDetails.builder()
                .suggestedMarketRentEvidence(singleItemList(rentDoc))
                .build();

            documentService.updateDocumentsForRentDetails(details, ptCase);

            DocumentEntity savedDoc = captureSingleSave();
            assertRequiredDocumentEntityProperties(
                ptCase,
                rentDoc,
                savedDoc
            );
        }

        @Test
        @DisplayName("Should update document for landlord response when tenancy details evidence is present")
        void updateDocumentsForLandlordResponseUpdatesDocument() {
            PTCaseEntity ptCase = caseWithDocuments();

            UploadedDocument responseDoc = TestFixture.newUploadDoc(
                "tenancy",
                         DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS);

            LandlordResponse details = LandlordResponse.builder()
                .tenancyDetailsResponseEvidence(singleItemList(responseDoc))
                .build();

            documentService.updateDocumentsForLandlordResponse(details, ptCase);

            DocumentEntity savedDoc = captureSingleSave();
            assertRequiredDocumentEntityProperties(
                ptCase,
                responseDoc,
                savedDoc
            );
        }

        @Test
        @DisplayName("Should update document for landlord response when property details evidence is present")
        void updateDocumentsForLandlordResponseUpdatesPropertyDetailsDocument() {
            PTCaseEntity ptCase = caseWithDocuments();

            UploadedDocument evidenceDoc =
                TestFixture.newUploadDoc("property",
                                         DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_PROPERTY_DETAILS);

            LandlordResponse details = LandlordResponse.builder()
                .propertyDetailsResponseEvidence(singleItemList(evidenceDoc))
                .build();

            documentService.updateDocumentsForLandlordResponse(details, ptCase);

            DocumentEntity savedDoc = captureSingleSave();
            assertRequiredDocumentEntityProperties(
                ptCase,
                evidenceDoc,
                savedDoc
            );
        }

        @Test
        @DisplayName("Should update document for landlord response when proposed rent evidence is present")
        void updateDocumentsForLandlordResponseUpdatesProposedRentDocument() {
            PTCaseEntity ptCase = caseWithDocuments();

            UploadedDocument evidenceDoc =
                TestFixture.newUploadDoc("proposed-rent",
                                         DocumentType.EVIDENCE_SUPPORTING_RESPONDENT_PROPOSED_RENT_AND_REASONS);

            LandlordResponse details = LandlordResponse.builder()
                .proposedRentResponseEvidence(singleItemList(evidenceDoc))
                .build();

            documentService.updateDocumentsForLandlordResponse(details, ptCase);

            DocumentEntity savedDoc = captureSingleSave();
            assertRequiredDocumentEntityProperties(
                ptCase,
                evidenceDoc,
                savedDoc
            );
        }

        @Test
        @DisplayName("Should update document for tenancy agreement details when evidence document is present")
        void updateDocumentsForTenancyAgreementDetailsUpdatesDocument() {
            PTCaseEntity ptCase = caseWithDocuments();

            UploadedDocument agreementDoc = TestFixture.newUploadDoc("tenancy-agreement",
                                                                     DocumentType.TENANCY_AGREEMENT);

            TenancyAgreementDetails details = TenancyAgreementDetails.builder()
                .tenancyAgreementDocument(agreementDoc)
                .build();

            documentService.updateDocumentsForTenancyAgreementDetails(details, ptCase);

            DocumentEntity savedDoc = captureSingleSave();

            assertRequiredDocumentEntityProperties(
                ptCase,
                agreementDoc,
                savedDoc
            );
        }
    }

    @Nested
    class DocumentServiceTestDeleteDocuments {
        @Test
        @DisplayName("Should delete the row and the stored file, scoped to the case")
        void deleteDocumentRemovesRowAndStoredFile() {
            DocumentEntity stored = givenStoredDocument(1L, DocumentType.PROPERTY_FLOOR_PLAN);

            assertThat(documentService.deleteDocument(1L, CASE_REFERENCE)).isTrue();

            verify(documentRepository).deleteByIdAndPtCaseCaseReference(1L, CASE_REFERENCE);
            verify(caseDocumentService).deleteDocument(stored.getUrl());
        }

        @Test
        @DisplayName("Should read the URL before deleting the row")
        void deleteDocumentReadsUrlBeforeDeletingRow() {
            givenStoredDocument(1L, DocumentType.PROPERTY_FLOOR_PLAN);

            documentService.deleteDocument(1L, CASE_REFERENCE);

            InOrder inOrder = inOrder(documentRepository, caseDocumentService);
            inOrder.verify(documentRepository).findByIdAndPtCaseCaseReference(1L, CASE_REFERENCE);
            inOrder.verify(documentRepository).deleteByIdAndPtCaseCaseReference(1L, CASE_REFERENCE);
            inOrder.verify(caseDocumentService).deleteDocument(anyString());
        }

        @Test
        @DisplayName("Should delete a document of any type without knowing which type it is")
        void deleteDocumentIsTypeAgnostic() {
            givenStoredDocument(7L, DocumentType.TENANCY_AGREEMENT);

            assertThat(documentService.deleteDocument(7L, CASE_REFERENCE)).isTrue();
        }

        @Test
        @DisplayName("Should touch nothing when the document is not on this case")
        void deleteDocumentDoesNothingWhenNotOnCase() {
            when(documentRepository.findByIdAndPtCaseCaseReference(999L, CASE_REFERENCE))
                .thenReturn(Optional.empty());

            assertThat(documentService.deleteDocument(999L, CASE_REFERENCE)).isFalse();

            verify(documentRepository, never()).deleteByIdAndPtCaseCaseReference(anyLong(), anyLong());
            verify(caseDocumentService, never()).deleteDocument(anyString());
        }

        @Test
        @DisplayName("Should propagate the failure when CDAM delete fails so the transaction rolls back")
        void deleteDocumentPropagatesCdamFailure() {
            DocumentEntity stored = givenStoredDocument(1L, DocumentType.PROPERTY_FLOOR_PLAN);
            DocumentDeletionException failure = new DocumentDeletionException("CDAM down", new RuntimeException());
            doThrow(failure).when(caseDocumentService).deleteDocument(stored.getUrl());

            assertThatThrownBy(() -> documentService.deleteDocument(1L, CASE_REFERENCE))
                .isSameAs(failure);
        }

        @Test
        @DisplayName("Should delete a document whose type is one of the allowed types")
        void deleteDocumentOfAllowedTypeRemovesRowAndStoredFile() {
            DocumentEntity stored = givenStoredDocument(3L,
                DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS);

            Set<DocumentType> allowed = Set.of(DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS);

            assertThat(documentService.deleteDocument(3L, CASE_REFERENCE, allowed)).isTrue();

            verify(documentRepository).deleteByIdAndPtCaseCaseReference(3L, CASE_REFERENCE);
            verify(caseDocumentService).deleteDocument(stored.getUrl());
        }

        @Test
        @DisplayName("Should not delete when the document type is not one of the allowed types")
        void deleteDocumentOfOtherTypeDoesNothing() {
            givenStoredDocument(4L, DocumentType.TENANCY_AGREEMENT);

            Set<DocumentType> allowed = Set.of(DocumentType.EVIDENCE_SUPPORTING_RESPONSE_TO_TENANCY_DETAILS);

            assertThat(documentService.deleteDocument(4L, CASE_REFERENCE, allowed)).isFalse();

            verify(documentRepository, never()).deleteByIdAndPtCaseCaseReference(anyLong(), anyLong());
            verify(caseDocumentService, never()).deleteDocument(anyString());
        }

        private DocumentEntity givenListedDocument(long id) {
            DocumentEntity stored = DocumentEntity.builder()
                .id(id)
                .documentType(DocumentType.PROPERTY_FLOOR_PLAN)
                .url(CDAM_URL)
                .build();
            when(documentRepository.findByIdAndPtCaseCaseReference(id, CASE_REFERENCE))
                .thenReturn(Optional.of(stored));
            return stored;
        }

        private PTCaseEntity caseHolding(DocumentEntity... documents) {
            PTCaseEntity ptCaseEntity = PTCaseEntity.builder().caseReference(CASE_REFERENCE).build();
            ptCaseEntity.getDocuments().addAll(List.of(documents));
            when(documentRepository.findAllByPtCaseCaseReference(CASE_REFERENCE)).thenReturn(List.of(documents));
            return ptCaseEntity;
        }

        @Test
        @DisplayName("Should delete every document of the type on the case and return true")
        void deleteDocumentsOfTypeOnCaseDeletesEveryMatchingDocument() {
            DocumentEntity firstFloorPlan = givenListedDocument(1L);
            DocumentEntity secondFloorPlan = givenListedDocument(2L);
            DocumentEntity outsidePhoto = DocumentEntity.builder()
                .id(3L)
                .documentType(DocumentType.OUTSIDE_PROPERTY)
                .build();
            PTCaseEntity ptCaseEntity = caseHolding(firstFloorPlan, secondFloorPlan, outsidePhoto);

            boolean deleted = documentService.deleteDocumentsOfTypeForCase(ptCaseEntity,
                                                                          DocumentType.PROPERTY_FLOOR_PLAN);

            assertThat(deleted).isTrue();
            assertThat(ptCaseEntity.getDocuments()).containsExactly(outsidePhoto);
            verify(documentRepository).deleteByIdAndPtCaseCaseReference(1L, CASE_REFERENCE);
            verify(documentRepository).deleteByIdAndPtCaseCaseReference(2L, CASE_REFERENCE);
            verify(documentRepository, never()).deleteByIdAndPtCaseCaseReference(3L, CASE_REFERENCE);
            verify(caseDocumentService, times(2)).deleteDocument(CDAM_URL);
        }

        @Test
        @DisplayName("Should return false and delete nothing when the case has no documents of the type")
        void deleteDocumentsOfTypeOnCaseReturnsFalseWhenNoneOfType() {
            DocumentEntity outsidePhoto = DocumentEntity.builder()
                .id(3L)
                .documentType(DocumentType.OUTSIDE_PROPERTY)
                .build();
            PTCaseEntity ptCaseEntity = caseHolding(outsidePhoto);

            boolean deleted = documentService.deleteDocumentsOfTypeForCase(ptCaseEntity,
                                                                          DocumentType.PROPERTY_FLOOR_PLAN);

            assertThat(deleted).isFalse();
            assertThat(ptCaseEntity.getDocuments()).containsExactly(outsidePhoto);
            verify(documentRepository, never()).deleteByIdAndPtCaseCaseReference(anyLong(), anyLong());
            verify(caseDocumentService, never()).deleteDocument(anyString());
        }
    }

    private static void assertRequiredDocumentEntityProperties(PTCaseEntity existingPtCase,
                                                               UploadedDocument uploaded,
                                                               DocumentEntity theDocument) {
        assertThat(existingPtCase).isEqualTo(theDocument.getPtCase());
        assertThat(theDocument.getDocumentType()).isEqualTo(uploaded.getDocumentType());
        assertThat(theDocument.getDescription()).isEqualTo(uploaded.getDocumentType().getLabel());
        assertThat(theDocument.getUrl()).isEqualTo(uploaded.getDocument().getUrl());
        assertThat(theDocument.getFileName()).isEqualTo(uploaded.getDocument().getFilename());
        assertThat(theDocument.getBinaryUrl()).isEqualTo(uploaded.getDocument().getBinaryUrl());
        assertThat(theDocument.getSize()).isEqualTo(uploaded.getSizeInBytes());
        assertThat(theDocument.getContentType()).isEqualTo(uploaded.getContentType());
    }

    private static PTCaseEntity caseWithDocuments(DocumentEntity... documents) {
        return PTCaseEntity.builder()
            .documents(List.of(documents))
            .build();
    }

    private static List<ListValue<UploadedDocument>> singleItemList(UploadedDocument document) {
        return List.of(new ListValue<>("1", document));
    }

    private DocumentEntity givenStoredDocument(long id, DocumentType type) {
        DocumentEntity stored = DocumentEntity.builder()
            .documentType(type)
            .url(CDAM_URL)
            .build();
        when(documentRepository.findByIdAndPtCaseCaseReference(id, CASE_REFERENCE))
            .thenReturn(Optional.of(stored));
        return stored;
    }

    private DocumentEntity captureSingleSave() {
        ArgumentCaptor<DocumentEntity> captor = ArgumentCaptor.forClass(DocumentEntity.class);
        verify(documentRepository).save(captor.capture());
        return captor.getValue();
    }

    private List<DocumentEntity> captureSaves(int expectedSaves) {
        ArgumentCaptor<DocumentEntity> captor = ArgumentCaptor.forClass(DocumentEntity.class);
        verify(documentRepository, times(expectedSaves)).save(captor.capture());
        return captor.getAllValues();
    }
}
