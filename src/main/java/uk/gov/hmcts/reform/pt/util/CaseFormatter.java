package uk.gov.hmcts.reform.pt.util;

import lombok.experimental.UtilityClass;
import org.springframework.web.util.HtmlUtils;
import uk.gov.hmcts.reform.pt.entity.CasePartyEntity;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@UtilityClass
public class CaseFormatter {

    private static final String CASE_TITLE_LINE =
        "<p class=\"govuk-!-font-size-24 govuk-!-margin-top-0 govuk-!-margin-bottom-1\">%s</p>";

    public static String formatCaseName(CasePartyEntity applicant, CasePartyEntity respondent) {
        if (applicant == null || respondent == null) {
            return "";
        }

        return "%s vs %s".formatted(getDisplayName(applicant), getDisplayName(respondent));
    }

    /**
     * Formats a 16-digit CCD case reference as four hyphenated groups of four, e.g. 5678-9123-4567-1241.
     */
    public static String formatCaseReference(long caseReference) {
        String digits = String.format("%016d", caseReference);
        return String.join("-",
            digits.substring(0, 4), digits.substring(4, 8), digits.substring(8, 12), digits.substring(12, 16));
    }

    /**
     * Builds the case title shown by XUI above every case tab (the state's TitleDisplay, via
     * {@code ${caseHeaderMarkdown}}): the case number, the property address and "[Tenant] vs [Landlord]",
     * one per line. Lines with no value are omitted.
     */
    public static String formatCaseTitle(long caseReference, String propertyAddress, String caseName) {
        return Stream.of(
                "Case Number: " + formatCaseReference(caseReference),
                propertyAddress,
                caseName)
            .filter(line -> line != null && !line.isBlank())
            .map(line -> CASE_TITLE_LINE.formatted(HtmlUtils.htmlEscape(line)))
            .collect(Collectors.joining("\n"));
    }

    private static String getDisplayName(CasePartyEntity party) {
        String name = getFullName(party::getFirstName, party::getLastName);
        return name.isBlank() && party.getOrganisationName() != null ? party.getOrganisationName() : name;
    }

    private static String getFullName(Supplier<String> firstNameSupplier, Supplier<String> lastNameSupplier) {
        return Stream.of(firstNameSupplier, lastNameSupplier)
            .filter(Objects::nonNull)
            .map(Supplier::get)
            .filter(Objects::nonNull)
            .filter(name -> !name.isBlank())
            .collect(Collectors.joining(" "));
    }
}
