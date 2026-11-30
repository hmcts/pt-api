package uk.gov.hmcts.reform.pt.testsupport;

import org.springframework.http.MediaType;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.reform.pt.ccd.domain.DocumentType;
import uk.gov.hmcts.reform.pt.ccd.domain.UploadedDocument;
import uk.gov.hmcts.reform.pt.dto.DocumentDto;
import uk.gov.hmcts.reform.pt.entity.DocumentEntity;

import static uk.gov.hmcts.reform.pt.ccd.domain.CaseFileCategory.UNCATEGORISED_DOCUMENTS;

public class TestFixture {

    public static final String DM_STORE_DOCUMENTS = "http://dm-store/documents/";
    public static final String DM_STORE_BINARY = "http://dm-store/binary/binary-";

    public static String urlWith(String rootName) {
        return DM_STORE_DOCUMENTS + rootName;
    }

    public static String binaryUrlWith(String rootName) {
        return DM_STORE_BINARY + rootName;
    }

    public static UploadedDocument uploadDoc(String rootName, DocumentType documentType) {
        return uploadDocWithSize(rootName, documentType, 1024L);
    }

    public static UploadedDocument uploadDocWithSize(String rootName, DocumentType documentType, long size) {
        String url = DM_STORE_DOCUMENTS + rootName;
        String binaryUrl = DM_STORE_BINARY + rootName;
        String filename = rootName + ".pdf";

        return UploadedDocument.builder()
            .document(Document.builder().url(url).filename(filename).binaryUrl(binaryUrl).build())
            .contentType(MediaType.APPLICATION_PDF_VALUE)
            .documentType(documentType)
            .sizeInBytes(size)
            .build();
    }

    public static DocumentEntity documentEntity(String rootName, DocumentType documentType) {
        String url = DM_STORE_DOCUMENTS + rootName;
        String binaryUrl = DM_STORE_BINARY + rootName;
        String filename = rootName + ".pdf";

        return DocumentEntity.builder()
            .documentType(documentType)
            .description(documentType.getLabel())
            .categoryId(UNCATEGORISED_DOCUMENTS.getId())
            .binaryUrl(binaryUrl)
            .url(url)
            .fileName(filename)
            .contentType(MediaType.APPLICATION_PDF_VALUE)
            .size(2048L)
            .build();
    }

    public static DocumentDto documentDto(String rootName) {
        String url = DM_STORE_DOCUMENTS + rootName;
        String binaryUrl = DM_STORE_BINARY + rootName;
        String filename = rootName + ".pdf";

        return DocumentDto.builder()
            .url(url)
            .binaryUrl(binaryUrl)
            .filename(filename)
            .contentType(MediaType.APPLICATION_PDF_VALUE)
            .size(2048L)
            .build();
    }
}
