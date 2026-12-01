package registries

import api.Constants._
import api.DoctorHttpRequests._
import api.HttpRequests._
import api.fhir.FhirHttpRequests
import configurations.Feeders.getCurrentDateAndTime
import io.gatling.core.Predef._
import io.gatling.core.structure.ChainBuilder
import io.gatling.http.Predef._

// Patient Documents page for the new React UI (apps/patient-documents), backed by FHIR
// Encounter/DocumentReference resources saved via EncounterBundle, rather than the legacy
// bahmnicore/visitDocument flow used by registries.FrontDesk's patient_Document_Upload.
object PatientDocumentsV2 {

  def goToPatientDocumentsPage(patientUuid: String): ChainBuilder = {
    exec(FhirHttpRequests.getPatientDetails(patientUuid))
      .exec(
        getEncounterType("Patient Document")
          .check(jsonPath("$.results[0].uuid").find.saveAs("pd_encounterTypeUuid"))
      )
      .exec(FhirHttpRequests.getPatientVisits(patientUuid))
      .exec(FhirHttpRequests.getPatientEncounters(patientUuid, 100, 0))
      .exec(FhirHttpRequests.getDocumentReferences(patientUuid, 100, 0))
      .exec(
        getDocumentTypes("Patient Document")
          .check(jsonPath("$.results[0].setMembers[0].uuid").optional.saveAs("pd_documentTypeConceptUuid"))
      )
      .exec(getMaxUploadFileSize)
      .exec(
        getVisitByAttributes("false", patientUuid, "custom:(uuid,visitType,startDatetime,stopDatetime)")
          .check(jsonPath("$.results[0].uuid").optional.saveAs("pd_activeVisitUuid"))
      )
  }

  def uploadDocument(patientUuid: String): ChainBuilder = {
    exec(postUploadDocument(patientUuid).check(jsonPath("$.url").find.saveAs("pd_uploadedFileUrl")))
      .exec(session =>
        session
          .set("pd_bundleId", java.util.UUID.randomUUID().toString)
          .set("pd_encounterUuid", "urn:uuid:" + java.util.UUID.randomUUID().toString)
          .set("pd_documentRefUuid", "urn:uuid:" + java.util.UUID.randomUUID().toString)
          .set("pd_timestamp", getCurrentDateAndTime())
          .set("locationUuid", LOGIN_LOCATION_UUID)
      )
      .doIf("#{pd_activeVisitUuid.exists()}") {
        doIf("#{pd_encounterTypeUuid.exists()}") {
          doIf("#{pd_documentTypeConceptUuid.exists()}") {
            exec(FhirHttpRequests.createDocumentBundle)
              .exec(postAuditLog("UPLOAD_PATIENT_DOCUMENT", "Patient document uploaded via performance test", patientUuid))
          }
        }
      }
  }

  def patientDocumentsV2Flow(patientUuid: String): ChainBuilder = {
    exec(goToPatientDocumentsPage(patientUuid))
      .exec(uploadDocument(patientUuid))
  }
}
