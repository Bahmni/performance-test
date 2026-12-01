package api.fhir

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import io.gatling.http.request.builder.HttpRequestBuilder

object FhirHttpRequests {

  def createPatient: HttpRequestBuilder = {
    http("create patient (FHIR)")
      .post("/openmrs/ws/fhir2/R4/Patient")
      .body(ElFileBody("bodies/fhir/patient_create.json"))
      .asJson
  }

  def getPatient(patientUuid: String): HttpRequestBuilder = {
    http("load patient for edit (FHIR)")
      .get("/openmrs/ws/fhir2/R4/Patient/" + patientUuid)
  }

  def getRelatedPersons(patientUuid: String): HttpRequestBuilder = {
    http("get related persons (FHIR)")
      .get("/openmrs/ws/fhir2/R4/RelatedPerson")
      .queryParam("patient", "Patient/" + patientUuid)
  }

  def updatePatient(patientUuid: String): HttpRequestBuilder = {
    http("update patient (FHIR)")
      .put("/openmrs/ws/fhir2/R4/Patient/" + patientUuid)
      .body(ElFileBody("bodies/fhir/patient_update.json"))
      .asJson
  }

  def createRelatedPerson: HttpRequestBuilder = {
    http("create related person (FHIR)")
      .post("/openmrs/ws/fhir2/R4/RelatedPerson")
      .body(ElFileBody("bodies/fhir/related_person_create.json"))
      .asJson
  }

  def getPatientDetails(patientUuid: String): HttpRequestBuilder = {
    http("get patient details (FHIR)")
      .get("/openmrs/ws/fhir2/R4/Patient/" + patientUuid)
  }

  def getPatientVisits(patientUuid: String): HttpRequestBuilder = {
    http("get patient visits (FHIR)")
      .get("/openmrs/ws/fhir2/R4/Encounter")
      .queryParam("subject:Patient", patientUuid)
      .queryParam("_tag", "visit")
      .queryParam("_sort", "-_lastUpdated")
  }

  def getPatientEncounters(patientUuid: String, count: Int, offset: Int): HttpRequestBuilder = {
    http("get patient encounters (FHIR)")
      .get("/openmrs/ws/fhir2/R4/Encounter")
      .queryParam("subject:Patient", patientUuid)
      .queryParam("_sort", "-_lastUpdated")
      .queryParam("_count", count)
      .queryParam("_getpagesoffset", offset)
  }

  def getEpisodesOfCare(episodeOfCareIds: String): HttpRequestBuilder = {
    http("get episodes of care (FHIR)")
      .get("/openmrs/ws/fhir2/R4/EpisodeOfCare")
      .queryParam("_revinclude", "Encounter:episode-of-care")
      .queryParam("_id", episodeOfCareIds)
  }

  def searchMedication(term: String, count: Int): HttpRequestBuilder = {
    http("search medication (FHIR)")
      .get("/openmrs/ws/fhir2/R4/Medication")
      .queryParam("name", term)
      .queryParam("_count", count)
      .queryParam("_sort", "-_lastUpdated")
  }

  def createEncounterBundle: HttpRequestBuilder = {
    http("save encounter bundle (FHIR)")
      .post("/openmrs/ws/fhir2/R4/EncounterBundle")
      .body(ElFileBody("bodies/fhir/encounter_bundle.json"))
      .asJson
  }

  def getDocumentReferences(patientUuid: String, count: Int, offset: Int): HttpRequestBuilder = {
    http("get patient document references (FHIR)")
      .get("/openmrs/ws/fhir2/R4/DocumentReference")
      .queryParam("patient", patientUuid)
      .queryParam("_sort", "-_lastUpdated")
      .queryParam("_count", count)
      .queryParam("_getpagesoffset", offset)
  }

  def createDocumentBundle: HttpRequestBuilder = {
    http("save patient document bundle (FHIR)")
      .post("/openmrs/ws/fhir2/R4/EncounterBundle")
      .body(ElFileBody("bodies/fhir/patient_document_bundle.json"))
      .asJson
  }
}
