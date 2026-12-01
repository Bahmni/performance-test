package simulations

import api.Constants._
import configurations.{TrafficLoad, UserFlow}
import io.gatling.core.Predef._
import scenarios.{ConsultationV2, PatientDocumentsV2, Registration}

import scala.concurrent.duration._
import scala.language.postfixOps

// Exercises only the new FHIR-based flows built this session: Registration's FHIR
// create/edit/search patient flows, the new React clinical UI's EncounterBundle-based
// ConsultationV2 flow, and the new Patient Documents React UI's EncounterBundle-based
// upload flow. Excludes the legacy bahmnicore/bahmniencounter Consultation flow and the
// legacy bahmnicore/visitDocument upload flow.
//This name will be used as title for report - hence prefixing it with Bahmni
class BahmniV2 extends Simulation {
  setUp(
      Registration.scenario(UserFlow.Registration.trafficLoadShare) ++
      ConsultationV2.scenario(UserFlow.ConsultationV2.trafficLoadShare) ++
      PatientDocumentsV2.scenario(UserFlow.PatientDocumentsV2.trafficLoadShare)
  ).assertions(
    forAll.responseTime.percentile(PERCENTILE1).lt(PERCENTILE1_EXPECTED_RESPONSE_TIME),
    forAll.responseTime.percentile(PERCENTILE2).lt(PERCENTILE2_EXPECTED_RESPONSE_TIME),
    forAll.responseTime.max.lt(MAX_EXPECTED_RESPONSE_TIME)
  ).maxDuration(TrafficLoad.getTrafficShareConfiguration(OVERALL_LOAD_SHARE).totalDuration + ADDITIONAL_HARD_STOP_TIME)
}
