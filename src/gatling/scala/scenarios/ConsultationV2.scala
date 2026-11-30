package scenarios

import configurations.{Scenario, ScenarioWorkLoad, UserFlow}
import io.gatling.core.Predef._
import io.gatling.core.structure.PopulationBuilder
import registries.Common._
import registries.ClinicalV2._
import registries.Doctor._
import scenarios.BaseScenario.{handleWorkLoad, setupScenario}

import scala.language.postfixOps

// Doctor consultation flow for the new React clinical UI (FHIR EncounterBundle save),
// run alongside the legacy Consultation scenario against the same OPD patient queue.
object ConsultationV2 {
  private val scenarios = List(
    Scenario(
      doctor_ConsultationV2_Average_Patient,
      UserFlow.ConsultationV2.averagePatient
    )
  )

  def scenario(trafficSharePercentage: Int): List[PopulationBuilder] = {
    scenarios.map(scn => setupScenario(scn, trafficSharePercentage))
  }

  def doctor_ConsultationV2_Average_Patient(workLoad: ScenarioWorkLoad) = {
    handleWorkLoad(
      exec(waitBeforeNextStep(0, 60))
        .exec(login)
        .exec(goToHomePage)
        .exec(waitBeforeNextStep(0, 30))
        .exec(goToClinicalApp)
        .exec(setProviderUuid)
        .exec(waitBeforeNextStep(0, 30))
        .exec(refreshInMemoryOpdPatientQueue)
        .exec(selectNextPatientFromOpdQueue)
        .exec(doctorConsultationV2("#{opdPatientId}"))
        .exec(waitBeforeNextStep(0, 30)),
      workLoad
    )
  }
}
