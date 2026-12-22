package uk.gov.hmcts.reform.pt.ccd.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.SuperBuilder;
import lombok.ToString;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.pt.ccd.accesscontrol.CitizenAccess;

import java.util.ArrayList;
import java.util.List;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PropertyDetails extends AddressDetails {
    @CCD(
        label = "Property type",
        access = {CitizenAccess.class}
    )
    private PropertyType propertyType;

    @CCD(
        label = "Details about the flat being rented",
        access = {CitizenAccess.class},
        max = 500
    )
    private String rentingFlatDetails;

    @CCD(
        label = "Details about the room being rented",
        access = {CitizenAccess.class},
        max = 500
    )
    private String rentingRoomDetails;

    @CCD(
        label = "Details about renting via other method",
        access = {CitizenAccess.class},
        max = 500
    )
    private String otherMethodRentingDetails;

    @CCD(
        label = "Is there a property floor plan available",
        access = {CitizenAccess.class}
    )
    private YesOrNo propertyFloorPlanAvailable;

    @CCD(
        label = "Floor plan manual details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String floorPlanManualDetails;

    @CCD(
        label = "Floor plan documents",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> floorPlanDocuments = new ArrayList<>();

    @CCD(
        label = "Indoor features of the property",
        access = {CitizenAccess.class},
        max = 500
    )
    private String indoorFeatures;

    @CCD(
        label = "Has other facilities",
        access = {CitizenAccess.class}
    )
    private YesOrNo otherFacilitiesAvailable;

    @CCD(
        label = "Other facilities of the property",
        access = {CitizenAccess.class},
        max = 500
    )
    private String otherFacilitiesDetails;

    @CCD(
        label = "Outside property documents",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> outsidePropertyDocuments = new ArrayList<>();

    @CCD(
        label = "Property rooms documents",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> roomsDocuments = new ArrayList<>();

    @CCD(
        label = "Has furniture provided in tenancy",
        access = {CitizenAccess.class}
    )
    private YesOrNo furnitureProvidedInTenancy;

    @CCD(
        label = "Furniture provided in tenancy details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String furnitureProvidedInTenancyDetails;

    @CCD(
        label = "Has additional services provided in tenancy",
        access = {CitizenAccess.class}
    )
    private YesOrNo additionalServicesProvidedInTenancy;

    @CCD(
        label = "Additional services provided in tenancy details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String additionalServicesProvidedInTenancyDetails;

    @CCD(
        label = "Tenant shares property with landlord",
        access = {CitizenAccess.class}
    )
    private YesOrNo sharePropertyWithLandlord;

    @CCD(
        label = "Property shared with landlord details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String sharePropertyWithLandlordDetails;

    @CCD(
        label = "Landlord repairs responsibilities details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String landlordRepairsDetails;

    @CCD(
        label = "Tenant repairs responsibilities details",
        access = {CitizenAccess.class},
        max = 500
    )
    private String tenantRepairsDetails;

    @CCD(
        label = "Have any tenants made property repairs",
        access = {CitizenAccess.class}
    )
    private YesNoNotSure anyTenantsMadePropertyRepairs;

    @CCD(
        label = "Repairs made by tenants",
        access = {CitizenAccess.class},
        max = 500
    )
    private String tenantsPropertyRepairsDetails;

    @CCD(
        label = "Repairs evidence documents",
        access = {CitizenAccess.class}
    )
    @Builder.Default
    private List<ListValue<UploadedDocument>> repairsEvidenceDocuments = new ArrayList<>();
}
