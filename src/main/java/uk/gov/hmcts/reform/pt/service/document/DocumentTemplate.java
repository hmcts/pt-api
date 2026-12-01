package uk.gov.hmcts.reform.pt.service.document;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DocumentTemplate {
    //TODO: add Welsh template - enTemplateId & cyTemplateId (need to decide how language gets picked up first)
    MR1_FORM("TB-PTR-APP-ENG-MR1-Form.docx");

    private final String templateId;
}
