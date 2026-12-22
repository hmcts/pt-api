package uk.gov.hmcts.reform.pt.util;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;

import static org.assertj.core.api.Assertions.assertThat;

class CaseFormatterTest {

    @Test
    void shouldFormatCaseNameWithIndividualLandlordName() {
        CasePartyEntity applicant = CasePartyEntity.builder()
            .firstName("Jane")
            .lastName("Doe")
            .build();

        CasePartyEntity respondent = CasePartyEntity.builder()
            .firstName("John")
            .lastName("Smith")
            .build();

        String caseName = CaseFormatter.formatCaseName(applicant, respondent);

        assertThat(caseName).isEqualTo("Jane Doe vs John Smith");
    }

    @Test
    void shouldFormatCaseNameWithLandlordOrganisationNameWhenFirstAndLastNameAreBlank() {
        CasePartyEntity applicant = CasePartyEntity.builder()
            .firstName("Jane")
            .lastName("Doe")
            .build();

        CasePartyEntity respondent = CasePartyEntity.builder()
            .firstName("")
            .lastName("")
            .organisationName("Acme Estates Ltd")
            .build();

        String caseName = CaseFormatter.formatCaseName(applicant, respondent);

        assertThat(caseName).isEqualTo("Jane Doe vs Acme Estates Ltd");
    }

    @Test
    void shouldFormatCaseNameWithTenantOrganisationNameWhenFirstAndLastNameAreBlank() {
        CasePartyEntity applicant = CasePartyEntity.builder()
            .organisationName("Tenant Co Ltd")
            .build();

        CasePartyEntity respondent = CasePartyEntity.builder()
            .organisationName("Treetops Housing")
            .build();

        assertThat(CaseFormatter.formatCaseName(applicant, respondent))
            .isEqualTo("Tenant Co Ltd vs Treetops Housing");
    }

    @Test
    void shouldFormatCaseReferenceAsFourHyphenatedGroups() {
        assertThat(CaseFormatter.formatCaseReference(5678912345671241L)).isEqualTo("5678-9123-4567-1241");
    }

    @Test
    void shouldFormatCaseTitleOnThreeLines() {
        String title = CaseFormatter.formatCaseTitle(
            5678912345671241L,
            "15 Garden Drive, Luton, Bedfordshire, LU1 1AB",
            "Billy Wright vs Treetops Housing"
        );

        assertThat(title.split("\n"))
            .containsExactly(
                "<p class=\"govuk-!-font-size-24 govuk-!-margin-top-0 govuk-!-margin-bottom-1\">"
                    + "Case Number: 5678-9123-4567-1241</p>",
                "<p class=\"govuk-!-font-size-24 govuk-!-margin-top-0 govuk-!-margin-bottom-1\">"
                    + "15 Garden Drive, Luton, Bedfordshire, LU1 1AB</p>",
                "<p class=\"govuk-!-font-size-24 govuk-!-margin-top-0 govuk-!-margin-bottom-1\">"
                    + "Billy Wright vs Treetops Housing</p>"
            );
    }

    @Test
    void shouldOmitMissingLinesAndEscapeHtmlInCaseTitle() {
        String title = CaseFormatter.formatCaseTitle(1234567890123456L, null, "<b>Jane</b> vs Bob & Co");

        assertThat(title.split("\n")).hasSize(2);
        assertThat(title)
            .contains("Case Number: 1234-5678-9012-3456")
            .contains("&lt;b&gt;Jane&lt;/b&gt; vs Bob &amp; Co")
            .doesNotContain("<b>");
    }

    @Test
    void shouldReturnEmptyStringWhenApplicantOrRespondentIsNull() {
        CasePartyEntity applicant = CasePartyEntity.builder()
            .firstName("Jane")
            .lastName("Doe")
            .build();

        CasePartyEntity respondent = CasePartyEntity.builder()
            .firstName("John")
            .lastName("Smith")
            .build();

        assertThat(CaseFormatter.formatCaseName(null, respondent)).isEmpty();
        assertThat(CaseFormatter.formatCaseName(applicant, null)).isEmpty();
        assertThat(CaseFormatter.formatCaseName(null, null)).isEmpty();
    }
}
