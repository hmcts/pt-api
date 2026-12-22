package uk.gov.hmcts.reform.pt.ccd.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CitizenAccess;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NoticeOfRentIncreaseDetails {
    @CCD(
        label = "Has received landlord notice proposing new rent",
        access = {CitizenAccess.class}
    )
    private YesOrNo receivedLandlordNoticeProposingNewRent;

    @CCD(
        label = "Reason for no upload of notice proposing new rent",
        access = {CitizenAccess.class},
        max = 500
    )
    private String noUploadOfNoticeProposingNewRentReason;

    @CCD(
        label = "Landlord notice proposing new rent",
        access = {CitizenAccess.class}
    )
    private UploadedDocument landlordNoticeProposingNewRentDocument;

    @CCD(
        label = "Is notice legally valid",
        access = {CitizenAccess.class}
    )
    private YesOrNo noticeLegallyValid;

    @CCD(
        label = "Details why notice is not legally valid",
        access = {CitizenAccess.class},
        max = 500
    )
    private String noticeNotLegallyValidDetails;

    @CCD(
        label = "Notice for not legally valid document",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> noticeNotLegallyValidDocuments = new ArrayList<>();

    @CCD(
        label = "Will rent increase cause hardship",
        access = {CitizenAccess.class}
    )
    private YesOrNo rentIncreaseToCauseHardship;

    @CCD(
        label = "Details why rent increase will cause hardship",
        access = {CitizenAccess.class},
        max = 500
    )
    private String rentIncreaseToCauseHardshipDetails;

    @CCD(
        label = "Rent increase to cause hardship document",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> rentIncreaseHardshipDocuments = new ArrayList<>();
}
