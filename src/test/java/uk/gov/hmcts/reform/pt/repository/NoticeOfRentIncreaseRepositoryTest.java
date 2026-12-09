package uk.gov.hmcts.reform.pt.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.entity.CasePropertyDetailsEntity;
import uk.gov.hmcts.reform.pt.entity.NoticeOfRentIncreaseEntity;
import uk.gov.hmcts.reform.pt.entity.PTCaseEntity;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class NoticeOfRentIncreaseRepositoryTest extends AbstractRepositoryTest<NoticeOfRentIncreaseRepository> {

    private final PTCaseRepository ptCaseRepository;
    private final CasePropertyDetailsRepository casePropertyDetailsRepository;

    @Autowired
    protected NoticeOfRentIncreaseRepositoryTest(
        NoticeOfRentIncreaseRepository repository,
        PTCaseRepository ptCaseRepository,
        CasePropertyDetailsRepository casePropertyDetailsRepository
    ) {
        super(repository);
        this.ptCaseRepository = ptCaseRepository;
        this.casePropertyDetailsRepository = casePropertyDetailsRepository;
    }

    @Test
    @DisplayName("Should save and retrieve notice of rent increase entity")
    void saveAndFindNoticeOfRentIncrease() {
        long caseReference = 1234567890123456L;
        PTCaseEntity ptCase = PTCaseEntity.builder()
            .caseReference(caseReference)
            .build();
        ptCaseRepository.save(ptCase);
        CasePropertyDetailsEntity casePropertyDetails = casePropertyDetailsRepository.save(
            CasePropertyDetailsEntity.builder().ptCase(ptCase).build()
        );

        NoticeOfRentIncreaseEntity noticeOfRentIncrease = NoticeOfRentIncreaseEntity.builder()
            .receivedLandlordNoticeProposingNewRent(YesOrNo.YES)
            .noUploadOfNoticeProposingNewRentReason("Hard copy only")
            .noticeLegallyValid(YesOrNo.NO)
            .noticeNotLegallyValidReason("Invalid notice date")
            .rentIncreaseToCauseHardship(YesOrNo.YES)
            .rentIncreaseToCauseHardshipDetails("Financial hardship")
            .casePropertyDetails(casePropertyDetails)
            .ptCase(ptCase)
            .build();
        NoticeOfRentIncreaseEntity saved = repository.save(noticeOfRentIncrease);

        Optional<NoticeOfRentIncreaseEntity> result = repository.findById(saved.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getPtCase()).isEqualTo(ptCase);
        assertThat(result.get().getReceivedLandlordNoticeProposingNewRent()).isEqualTo(YesOrNo.YES);
        assertThat(result.get().getNoUploadOfNoticeProposingNewRentReason()).isEqualTo("Hard copy only");
        assertThat(result.get().getNoticeLegallyValid()).isEqualTo(YesOrNo.NO);
        assertThat(result.get().getNoticeNotLegallyValidReason()).isEqualTo("Invalid notice date");
        assertThat(result.get().getRentIncreaseToCauseHardship()).isEqualTo(YesOrNo.YES);
        assertThat(result.get().getRentIncreaseToCauseHardshipDetails()).isEqualTo("Financial hardship");
        assertThat(result.get().getCasePropertyDetails().getPtCase().getCaseReference()).isEqualTo(caseReference);
    }
}
