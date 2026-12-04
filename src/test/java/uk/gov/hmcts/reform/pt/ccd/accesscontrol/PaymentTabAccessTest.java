package uk.gov.hmcts.reform.pt.ccd.accesscontrol;

import com.google.common.collect.SetMultimap;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.HasRole;
import uk.gov.hmcts.ccd.sdk.api.Permission;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.CIRCUIT_JUDGE;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.FEE_PAID_JUDGE;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.JUDGE;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.LEADERSHIP_JUDGE;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.PT_CASE_WORKER;

class PaymentTabAccessTest {

    private final PaymentTabAccess underTest = new PaymentTabAccess();

    @Test
    void shouldGrantReadAccessOnlyToPaymentRoles() {
        SetMultimap<HasRole, Permission> grants = underTest.getGrants();

        assertThat(grants.keySet()).containsExactlyInAnyOrder(
            PT_CASE_WORKER, HEARING_CENTRE_ADMIN,
            JUDGE, FEE_PAID_JUDGE, CIRCUIT_JUDGE, LEADERSHIP_JUDGE
        );
        grants.keySet().forEach(role ->
                                    assertThat(grants.get(role)).containsExactly(Permission.R));
    }
}
