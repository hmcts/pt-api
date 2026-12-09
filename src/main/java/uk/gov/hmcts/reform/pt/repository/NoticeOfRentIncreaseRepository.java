package uk.gov.hmcts.reform.pt.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uk.gov.hmcts.reform.pt.entity.NoticeOfRentIncreaseEntity;

public interface NoticeOfRentIncreaseRepository extends JpaRepository<NoticeOfRentIncreaseEntity, Long> {
}
