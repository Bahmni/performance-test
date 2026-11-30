package api

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import io.gatling.http.request.builder.HttpRequestBuilder

object FrontdeskHttpRequests {
  def getAddressHierarchyLevel: HttpRequestBuilder = {
    http("get address hierarchy level")
      .get("/openmrs/module/addresshierarchy/ajax/getOrderedAddressHierarchyLevels.form")
  }

  // A patient without an uploaded photo yet legitimately 404s here; that's not a failure.
  def getPatientPhoto(patientUuid: String): HttpRequestBuilder = {
    http("get patient photo")
      .get("/openmrs/ws/rest/v2/patientImage")
      .queryParam("patientUuid", patientUuid)
      .check(status.in(200, 404))
  }

  def renderRegistrationCard(
      templateId: String,
      patientUuid: String,
      providerUuid: String,
      locationUuid: String
  ): HttpRequestBuilder = {
    http("render registration card")
      .post("/openmrs/ws/rest/v1/bahmnicore/template/api/render")
      .body(
        StringBody(
          s"""{"templateId":"$templateId","format":"html","locale":"en","context":{"patientUuid":"$patientUuid","patientUUID":"$patientUuid","providerUuid":"$providerUuid","locationUuid":"$locationUuid"}}"""
        )
      )
      .asJson
  }

  def getRelationshipTypes: HttpRequestBuilder = {
    http("get relationship types")
      .get("/openmrs/ws/rest/v1/relationshiptype?v=custom:(aIsToB,bIsToA,uuid)&limit=150")
  }

  def getPreGeneratedIdentifier(sourceUuid: String): HttpRequestBuilder = {
    http("pre-generate identifier")
      .post("/openmrs/ws/rest/v1/idgen/identifiersource/" + sourceUuid + "/identifier")
      .body(StringBody("{}"))
      .asJson
  }

  def getAddressHierarchyEntries(addressField: String, searchString: String): HttpRequestBuilder = {
    http("get address hierarchy entries")
      .get("/openmrs/module/addresshierarchy/ajax/getPossibleAddressHierarchyEntriesWithParents.form")
      .queryParam("addressField", addressField)
      .queryParam("searchString", searchString)
      .queryParam("limit", "20")
  }

  def getPersonAttributeTypes: HttpRequestBuilder = {
    http("get person attribute types")
      .get("/openmrs/ws/rest/v1/personattributetype?v=custom:(uuid,name,sortWeight,description,format,concept)")
  }

  def getByVisitLocation(visitLocationUuid: String): HttpRequestBuilder = {
    http("get visit location")
      .get("/openmrs/ws/rest/v1/location/" + visitLocationUuid)
  }

  def getPatientProfileAfterRegistration(patientUuid: String): HttpRequestBuilder = {
    http("get patient")
      .get("/openmrs/ws/rest/v1/patientprofile/" + patientUuid)
      .queryParam("v", "full")
  }

  def searchPatientQuick(loginLocationUuid: String, searchTerm: String): HttpRequestBuilder = {
    http("Search Patient by Identifier")
      .get("/openmrs/ws/rest/v1/bahmni/search/patient/lucene")
      .queryParam("filterOnAllIdentifiers", "false")
      .queryParam("identifier", searchTerm)
      .queryParam("q", searchTerm)
      .queryParam("loginLocationUuid", loginLocationUuid)
      .queryParam("s", "byIdOrNameOrVillage")
      .queryParam("startIndex", "0")
  }

  def searchPatientByCustomAttribute(loginLocationUuid: String, searchTerm: String, field: String): HttpRequestBuilder = {
    http("Search Patient by Name")
      .get("/openmrs/ws/rest/v1/bahmni/search/patient")
      .queryParam("loginLocationUuid", loginLocationUuid)
      .queryParam("startIndex", "0")
      .queryParam("s", "byIdOrNameOrVillage")
      .queryParam("filterOnAllIdentifiers", "false")
      .queryParam("customAttribute", searchTerm)
      .queryParam("patientAttributes", field)
      .queryParam("patientSearchResultsConfig", field)
  }

  def startVisitRequest(
      patient_uuid: String,
      opd_visit_type_id: String,
      login_location_id: String
  ): HttpRequestBuilder = {
    http("start visit")
      .post("/openmrs/ws/rest/v1/visit")
      .body(
        StringBody(s"""{"patient":"$patient_uuid","visitType":"$opd_visit_type_id","location":"$login_location_id"}""")
      )
      .asJson
  }

  def createVisit(
      patient_uuid: String,
      visit_type_id: String,
      login_location_id: String
  ): HttpRequestBuilder = {
    http("create visit")
      .post("/openmrs/ws/rest/v1/visit")
      .queryParam("v", "custom:(uuid,startDatetime)")
      .body(
        StringBody(s"""{"patient":"$patient_uuid","visitType":"$visit_type_id","location":"$login_location_id"}""")
      )
      .asJson
  }

  def getReasonForDeath: HttpRequestBuilder = {
    http("Get reason for death")
      .get(
        "/openmrs/ws/rest/v1/concept?s=byFullySpecifiedName&name=Reason+For+Death&v=custom:(uuid,name,set,names,setMembers:(uuid,display,name:(uuid,name),names,retired))"
      )
  }

  def getNutrition: HttpRequestBuilder = {
    http("get Nutrition")
      .get("/openmrs/ws/rest/v1/concept")
      .queryParam("s", "byFullySpecifiedName")
      .queryParam("locale", "en")
      .queryParam("name", "Nutritional+Values")
      .queryParam("v", "bahmni")
  }

  def getVital: HttpRequestBuilder = {
    http("get Vital")
      .get("/openmrs/ws/rest/v1/concept")
      .queryParam("s", "byFullySpecifiedName")
      .queryParam("locale", "en")
      .queryParam("name", "Vitals")
      .queryParam("v", "bahmni")
  }
  def getFeeInformation: HttpRequestBuilder = {
    http("get fee information")
      .get("/openmrs/ws/rest/v1/concept")
      .queryParam("s", "byFullySpecifiedName")
      .queryParam("locale", "en")
      .queryParam("name", "Fee+Information")
      .queryParam("v", "bahmni")
  }

  def getPatientDocumentConcept = {
    http("get patient document concept")
      .get("/openmrs/ws/rest/v1/concept")
      .queryParam("s", "byFullySpecifiedName")
      .queryParam("name", "Patient Document")
      .queryParam("v", "custom:(uuid,setMembers:(uuid,name:(name)))")
  }

  def getVisitByPatient(patientUuid: String) = {
    http("get visit by patient")
      .get("/openmrs/ws/rest/v1/visit")
      .queryParam("includeInactive", "true")
      .queryParam("patient", patientUuid)
      .queryParam("v", "custom:(uuid,startDatetime,stopDatetime,visitType,patient)")
  }

  def postVisitDocument = {
    http("post visit document")
      .post("/openmrs/ws/rest/v1/bahmnicore/visitDocument")
      .body(ElFileBody("bodies/postVisitDocument.json"))
      .asJson
  }
}
