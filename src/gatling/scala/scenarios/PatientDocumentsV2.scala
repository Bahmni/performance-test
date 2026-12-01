package scenarios

import configurations.{Scenario, ScenarioWorkLoad, UserFlow}
import io.gatling.core.Predef._
import io.gatling.core.structure.PopulationBuilder
import registries.Common._
import registries.FrontDesk._
import registries.PatientDocumentsV2._
import scenarios.BaseScenario.{handleWorkLoad, setupScenario}

import scala.language.postfixOps

// Patient Documents page for the new React UI (apps/patient-documents), backed by FHIR
// Encounter/DocumentReference resources, run alongside the legacy Registration
// "patient_Document_Upload" scenario against the same patient queue.
object PatientDocumentsV2 {
  private val scenarios = List(
    Scenario(
      patientDocumentUpload_V2,
      UserFlow.PatientDocumentsV2.averagePatient
    )
  )

  def scenario(trafficSharePercentage: Int): List[PopulationBuilder] = {
    scenarios.map(scn => setupScenario(scn, trafficSharePercentage))
  }

  private def patientDocumentUpload_V2(workLoad: ScenarioWorkLoad) = {
    handleWorkLoad(
      exec(waitBeforeNextStep(0, 30))
        .exec(login)
        .feed(csv("registrations.csv").random)
        .exec(goToHomePage)
        .exec(waitBeforeNextStep(0, 10))
        .exec(goToRegistrationSearchPage)
        .exec(waitBeforeNextStep(0, 10))
        .exec(performNameSearch("#{Phone Number}"))
        .exec(waitBeforeNextStep(0, 10))
        .exec(startVisitForName)
        .exec(waitBeforeNextStep(0, 5))
        .exec(goToPatientDocumentsPage("#{pt_uuID}"))
        .exec(waitBeforeNextStep(0, 20))
        .exec(uploadDocument("#{pt_uuID}"))
        .exec(waitBeforeNextStep(0, 10))
        .exec(otherCloseVisit("#{pt_uuID}")),
      workLoad
    )
  }
}
