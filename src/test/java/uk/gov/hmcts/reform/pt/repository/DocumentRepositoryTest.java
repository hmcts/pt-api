package uk.gov.hmcts.reform.pt.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uk.gov.hmcts.reform.pt.ccd.domain.DocumentType;
import uk.gov.hmcts.reform.pt.entity.DocumentEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.testsupport.TestFixture;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.reform.pt.ccd.domain.CaseFileCategory.UNCATEGORISED_DOCUMENTS;

class DocumentRepositoryTest extends AbstractRepositoryTest<DocumentRepository> {

    private final PTCaseRepository ptCaseRepository;

    @Autowired
    protected DocumentRepositoryTest(
        DocumentRepository repository,
        PTCaseRepository ptCaseRepository
    ) {
        super(repository);
        this.ptCaseRepository = ptCaseRepository;
    }

    @Test
    @DisplayName("Should save and retrieve document entity")
    void saveAndFindDocument() {
        long caseReference = 1234567890123456L;
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .caseReference(caseReference)
            .build();
        ptCaseRepository.save(ptCase);

        DocumentEntity document = TestFixture.newDocumentEntity("rent-notice", DocumentType.NEW_RENT_INCREASE_NOTICE);
        document.setPtCase(ptCase);

        DocumentEntity saved = repository.save(document);

        Optional<DocumentEntity> result = repository.findById(saved.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getUrl()).isEqualTo(TestFixture.docStoreUrlFor("rent-notice"));
        assertThat(result.get().getFileName()).isEqualTo("rent-notice.pdf");
        assertThat(result.get().getBinaryUrl()).isEqualTo(TestFixture.binaryStoreUrlFor("rent-notice"));
        assertThat(result.get().getContentType()).isEqualTo("application/pdf");
        assertThat(result.get().getDescription()).isEqualTo("New rent increase notice");
        assertThat(result.get().getSize()).isEqualTo(2048L);
        assertThat(result.get().getCategoryId()).isEqualTo(UNCATEGORISED_DOCUMENTS.getId());
        assertThat(result.get().getDocumentType()).isEqualTo(DocumentType.NEW_RENT_INCREASE_NOTICE);
        assertThat(result.get().getPtCase().getCaseReference()).isEqualTo(caseReference);
    }
}
