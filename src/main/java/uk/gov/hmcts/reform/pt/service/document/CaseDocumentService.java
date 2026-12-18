package uk.gov.hmcts.reform.pt.service.document;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.ccd.document.am.feign.CaseDocumentClientApi;
import uk.gov.hmcts.reform.ccd.document.am.model.CaseDocumentsMetadata;
import uk.gov.hmcts.reform.ccd.document.am.model.DocumentHashToken;
import uk.gov.hmcts.reform.pt.ccd.CaseType;
import uk.gov.hmcts.reform.pt.exception.DocumentDeletionException;
import uk.gov.hmcts.reform.pt.security.IdamTokenProvider;
import uk.gov.hmcts.reform.pt.security.SecurityContextService;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class CaseDocumentService {

    private static final boolean PERMANENT_DELETE = true;

    private final CaseDocumentClientApi caseDocumentClientApi;
    private final IdamTokenProvider systemUpdateUserTokenProvider;
    private final AuthTokenGenerator authTokenGenerator;
    private final SecurityContextService securityContextService;

    public CaseDocumentService(
        CaseDocumentClientApi caseDocumentClientApi,
        @Qualifier("systemUpdateUserTokenProvider") IdamTokenProvider systemUpdateUserTokenProvider,
        AuthTokenGenerator authTokenGenerator,
        SecurityContextService securityContextService
    ) {
        this.caseDocumentClientApi = caseDocumentClientApi;
        this.systemUpdateUserTokenProvider = systemUpdateUserTokenProvider;
        this.authTokenGenerator = authTokenGenerator;
        this.securityContextService = securityContextService;
    }

    public void attachToCase(String documentUrl, long caseReference) {
        UUID documentId = extractDocumentId(documentUrl);
        if (documentId == null) {
            throw new IllegalArgumentException("Cannot attach document to case " + caseReference
                                                   + ": no document id in URL " + documentUrl);
        }

        CaseDocumentsMetadata metadata = CaseDocumentsMetadata.builder()
            .caseId(String.valueOf(caseReference))
            .caseTypeId(CaseType.getCaseType())
            .jurisdictionId(CaseType.getJurisdictionId())
            .documentHashTokens(List.of(DocumentHashToken.builder().id(documentId.toString()).build()))
            .build();

        caseDocumentClientApi.patchDocument(
            systemUpdateUserTokenProvider.getAuthToken(),
            authTokenGenerator.generate(),
            metadata
        );
    }

    public void deleteDocument(String documentUrl) {
        UUID documentId = extractDocumentId(documentUrl);
        if (documentId == null) {
            log.error("Could not determine a document id from URL, leaving the stored file in place");
            return;
        }

        try {
            caseDocumentClientApi.deleteDocument(
                securityContextService.getCurrentUserAuthToken(),
                authTokenGenerator.generate(),
                documentId,
                PERMANENT_DELETE
            );
        } catch (FeignException.NotFound e) {
            log.warn("Document {} was already absent from CDAM", documentId);
        } catch (FeignException e) {
            log.error("Failed to delete document {} from CDAM", documentId, e);
            throw new DocumentDeletionException("Failed to delete document " + documentId + " from CDAM", e);
        }
    }

    private UUID extractDocumentId(String documentUrl) {
        if (documentUrl == null) {
            return null;
        }

        int lastSlash = documentUrl.lastIndexOf('/');
        if (lastSlash < 0) {
            return null;
        }

        try {
            return UUID.fromString(documentUrl.substring(lastSlash + 1));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
