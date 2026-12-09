package uk.gov.hmcts.reform.pt.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.reform.pt.ccd.domain.NoticeOfRentIncreaseDetails;
import uk.gov.hmcts.reform.pt.entity.CasePropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.NoticeOfRentIncreaseEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;
import uk.gov.hmcts.reform.pt.repository.NoticeOfRentIncreaseRepository;

import static uk.gov.hmcts.reform.pt.util.NullSafeSetter.setIfNotNull;

@Service
@RequiredArgsConstructor
public class NoticeOfRentIncreaseService {
    private final NoticeOfRentIncreaseRepository noticeOfRentIncreaseRepository;
    private final CasePropertyDetailsService casePropertyDetailsService;

    @Transactional
    public void updateNoticeOfRentIncreaseDetails(NoticeOfRentIncreaseDetails details, PTCaseEntity ptCaseEntity) {
        CasePropertyDetailsEntity casePropertyDetails =
            casePropertyDetailsService.getOrCreateCasePropertyDetails(ptCaseEntity);
        NoticeOfRentIncreaseEntity noticeOfRentIncreaseEntity = casePropertyDetails.getNoticeOfRentIncrease();
        if (noticeOfRentIncreaseEntity == null) {
            noticeOfRentIncreaseEntity = new NoticeOfRentIncreaseEntity();
            casePropertyDetails.setNoticeOfRentIncrease(noticeOfRentIncreaseEntity);
        }

        setIfNotNull(
            details.getReceivedLandlordNoticeProposingNewRent(),
            noticeOfRentIncreaseEntity::setReceivedLandlordNoticeProposingNewRent
        );
        setIfNotNull(
            details.getNoUploadOfNoticeProposingNewRentReason(),
            noticeOfRentIncreaseEntity::setNoUploadOfNoticeProposingNewRentReason
        );
        setIfNotNull(details.getNoticeLegallyValid(), noticeOfRentIncreaseEntity::setNoticeLegallyValid);
        setIfNotNull(details.getNoticeNotLegallyValidDetails(),
                     noticeOfRentIncreaseEntity::setNoticeNotLegallyValidReason);
        setIfNotNull(details.getRentIncreaseToCauseHardship(),
                     noticeOfRentIncreaseEntity::setRentIncreaseToCauseHardship);
        setIfNotNull(details.getRentIncreaseToCauseHardshipDetails(),
                     noticeOfRentIncreaseEntity::setRentIncreaseToCauseHardshipDetails);
        noticeOfRentIncreaseEntity.setCasePropertyDetails(casePropertyDetails);
        noticeOfRentIncreaseEntity.setPtCase(ptCaseEntity);

        noticeOfRentIncreaseRepository.save(noticeOfRentIncreaseEntity);
    }
}
