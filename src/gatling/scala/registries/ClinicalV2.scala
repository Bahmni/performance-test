package registries

import api.Constants._
import api.DoctorHttpRequests._
import api.HttpRequests._
import api.fhir.FhirHttpRequests
import configurations.Feeders.getCurrentDateAndTime
import io.gatling.core.Predef._
import io.gatling.core.structure.ChainBuilder
import io.gatling.http.Predef._

// Doctor consultation flow for the new React clinical UI, backed by FHIR R4 resources
// (Encounter/Condition/Observation via EncounterBundle) rather than the legacy
// bahmnicore/bahmniencounter endpoint used by registries.Doctor.
object ClinicalV2 {

  def setProviderUuid: ChainBuilder = {
    exec(getSession.check(jsonPath("$.currentProvider.uuid").find.saveAs("providerUuid")))
      .exec(session => session.set("locationUuid", LOGIN_LOCATION_UUID))
  }

  def goToPatientChart(patientUuid: String): ChainBuilder = {
    exec(FhirHttpRequests.getPatientVisits(patientUuid))
      .exec(FhirHttpRequests.getPatientEncounters(patientUuid, 10, 0))
      .exec(getRegistrationConcepts)
      .exec(getLatestPublishedForms)
      .exec(getDrugOrderConfig)
      .exec(
        getVisitByAttributes("false", patientUuid, "custom:(uuid,visitType,startDatetime,stopDatetime)")
          .check(jsonPath("$.results[0].uuid").optional.saveAs("v2_activeVisitUuid"))
      )
  }

  def searchConceptsAndMedication: ChainBuilder = {
    exec(
      searchTerminologyConcepts("Fever", 10, "en")
        .check(jsonPath("$[0].conceptUuid").optional.saveAs("v2_diagnosisConceptUuid"))
    ).exec(
      searchTerminologyConcepts("Pulse", 10, "en")
        .check(jsonPath("$[0].conceptUuid").optional.saveAs("v2_observationConceptUuid"))
    ).exec(FhirHttpRequests.searchMedication("Reglan", 10))
  }

  def saveConsultation(patientUuid: String): ChainBuilder = {
    exec(getEncounterType("Consultation").check(jsonPath("$.results[0].uuid").find.saveAs("v2_encounterTypeUuid")))
      .exec(session =>
        session
          .set("v2_bundleId", java.util.UUID.randomUUID().toString)
          .set("v2_encounterUuid", "urn:uuid:" + java.util.UUID.randomUUID().toString)
          .set("v2_conditionUuid", "urn:uuid:" + java.util.UUID.randomUUID().toString)
          .set("v2_observationUuid", "urn:uuid:" + java.util.UUID.randomUUID().toString)
          .set("v2_timestamp", getCurrentDateAndTime())
      )
      .doIf("#{v2_activeVisitUuid.exists()}") {
        doIf("#{v2_diagnosisConceptUuid.exists()}") {
          doIf("#{v2_observationConceptUuid.exists()}") {
            exec(FhirHttpRequests.createEncounterBundle)
              .exec(postAuditLog("SAVE_CONSULTATION", "Consultation saved via performance test", patientUuid))
          }
        }
      }
  }

  def doctorConsultationV2(patientUuid: String): ChainBuilder = {
    exec(goToPatientChart(patientUuid))
      .exec(searchConceptsAndMedication)
      .exec(saveConsultation(patientUuid))
  }
}
