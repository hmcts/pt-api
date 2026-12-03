package uk.gov.hmcts.reform.pt.ccd.accesscontrol;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.SetMultimap;
import uk.gov.hmcts.ccd.sdk.api.HasAccessControl;
import uk.gov.hmcts.ccd.sdk.api.HasRole;
import uk.gov.hmcts.ccd.sdk.api.Permission;

import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.CIRCUIT_JUDGE;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.FEE_PAID_JUDGE;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.JUDGE;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.LEADERSHIP_JUDGE;
import static uk.gov.hmcts.reform.pt.ccd.accesscontrol.UserRole.PT_CASE_WORKER;


public class PaymentTabAccess implements HasAccessControl {

    @Override
    public SetMultimap<HasRole, Permission> getGrants() {
        SetMultimap<HasRole, Permission> grants = HashMultimap.create();
        grants.put(PT_CASE_WORKER, Permission.R);
        grants.put(HEARING_CENTRE_ADMIN, Permission.R);
        grants.put(JUDGE, Permission.R);
        grants.put(FEE_PAID_JUDGE, Permission.R);
        grants.put(CIRCUIT_JUDGE, Permission.R);
        grants.put(LEADERSHIP_JUDGE, Permission.R);
        return grants;
    }
}
