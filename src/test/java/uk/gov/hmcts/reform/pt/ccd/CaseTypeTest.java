package uk.gov.hmcts.reform.pt.ccd;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.Search;
import uk.gov.hmcts.ccd.sdk.api.SearchCases;
import uk.gov.hmcts.ccd.sdk.api.Tab.TabBuilder;
import uk.gov.hmcts.reform.pt.ccd.domain.PTCase;
import uk.gov.hmcts.reform.pt.ccd.domain.State;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaseTypeTest {

    @InjectMocks
    private CaseType caseType;

    @Mock
    private ConfigBuilderImpl<PTCase, State, UserRole> builder;

    @Mock
    private Search.SearchBuilder<PTCase, UserRole> searchBuilder;

    @Mock
    private SearchCases.SearchCasesBuilder<PTCase> searchCasesBuilder;

    @Mock(answer = Answers.RETURNS_SELF)
    private TabBuilder<PTCase, UserRole> tabBuilder;

    @AfterEach
    void tearDown() {
        System.clearProperty("CASE_TYPE_SUFFIX");
    }

    @Test
    void shouldGetCaseType() {
        String result = CaseType.getCaseType();

        assertThat(result).isEqualTo("PT");
    }

    @Test
    void shouldGetCaseTypeName() {
        String result = CaseType.getCaseTypeName();

        assertThat(result).isEqualTo("Property Tribunal");
    }

    @Test
    void shouldConfigureCaseType() {
        when(builder.searchInputFields()).thenReturn(searchBuilder);
        when(builder.searchCasesFields()).thenReturn(searchCasesBuilder);
        when(builder.searchResultFields()).thenReturn(searchBuilder);
        when(builder.workBasketInputFields()).thenReturn(searchBuilder);
        when(builder.workBasketResultFields()).thenReturn(searchBuilder);
        when(builder.tab(anyString(), anyString())).thenReturn(tabBuilder);

        caseType.configure(builder);

        verify(builder).caseType("PT", "Property Tribunal", "Property Tribunal Case Type");
        verify(builder).jurisdiction("PT", "Property Tribunal", "Property Tribunal Jurisdiction");

        verify(builder).searchInputFields();
        verify(builder).searchCasesFields();
        verify(builder).searchResultFields();
        verify(builder).workBasketInputFields();
        verify(builder).workBasketResultFields();

        verify(builder).tab("Example", "Example Tab");
        verify(builder).tab("serviceRequest", "Service Request");
        verify(builder).tab("paymentHistory", "Payment History");
        verify(tabBuilder, times(2)).showCondition("[STATE]!=\"AWAITING_SUBMISSION_TO_HMCTS\"");
        verify(tabBuilder).field("waysToPay");
    }
}
