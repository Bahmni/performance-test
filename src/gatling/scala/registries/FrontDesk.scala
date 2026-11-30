package registries

import api.Constants.{IMAGES_ENCOUNTER_UUID, LOGIN_LOCATION_UUID, LOGIN_USER, PROVIDER_UUID, REGISTRATION_CARD_TEMPLATE_ID}
import api.DoctorHttpRequests._
import api.FrontdeskHttpRequests._
import api.HttpRequests._
import api.fhir.FhirHttpRequests
import io.gatling.core.Predef._
import io.gatling.core.structure.ChainBuilder
import io.gatling.http.Predef._

object FrontDesk {

  def goToRegistrationSearchPage: ChainBuilder = exec(
    getVisitLocation(LOGIN_LOCATION_UUID)
      .resources(
        getUser(LOGIN_USER).check(
          jsonPath("$..results[0].uuid").find.saveAs("runTimeUuid")
        ),
        getSession.check(jsonPath("$.currentProvider.uuid").find.saveAs("providerUuid")),
        getProviderForUser("#{runTimeUuid}"),
        getGlobalProperty("mrs.genders"),
        getGlobalProperty("bahmni.relationshipTypeMap"),
        getAddressHierarchyLevel,
        getIdentifierTypes,
        getRelationshipTypes.check(
          jsonPath("$.results[0].uuid").optional.saveAs("relationshipTypeUuid")
        ),
        getEntityMapping("loginlocation_visittype"),
        getPersonAttributeTypes,
        getRegistrationConcepts.check(jsonPath("$.visitTypes.OPD").find.exists.saveAs("visit_type_id")),
        getByVisitLocation(LOGIN_LOCATION_UUID),
        getGlobalProperty("bahmni.enableAuditLog"),
        postAuditLog
      )
  )

  def performNameSearch(searchTerm: String): ChainBuilder = {
    exec(
      searchPatientByCustomAttribute(LOGIN_LOCATION_UUID, searchTerm, "phoneNumber")
        .check(jsonPath("$..uuid").find.saveAs("pt_uuID"))
    ).exec(getPatientProfileAfterRegistration("#{pt_uuID}"))
  }

  def performIdSearch(patientIdentifier: String): ChainBuilder = {
    exec(
      searchPatientQuick(LOGIN_LOCATION_UUID, patientIdentifier)
        .check(jsonPath("$..uuid").find.saveAs("p_uuID"))
    )
      .exec(getPatientProfileAfterRegistration("#{p_uuID}"))
  }

  def startVisitForID: ChainBuilder = {
    exec(
      startVisitRequest("#{p_uuID}", "#{visit_type_id}", LOGIN_LOCATION_UUID)
    )
  }

  def startVisitForName: ChainBuilder = {
    exec(
      startVisitRequest("#{pt_uuID}", "#{visit_type_id}", LOGIN_LOCATION_UUID)
    )
  }

  def startVisitForCreatePatient: ChainBuilder = {
    exec(
      startVisitRequest("#{patient_uuid}", "#{visit_type_id}", LOGIN_LOCATION_UUID)
    )
  }

  def gotoCreatePatientPage: ChainBuilder = exec(
    exec(getVisitLocation(LOGIN_LOCATION_UUID))
      .exec(getSession.check(jsonPath("$.currentProvider.uuid").find.saveAs("providerUuid")))
      .exec(
        getUser(LOGIN_USER)
          .check(
            jsonPath("$..results[0].uuid").find.saveAs("runTimeUuid")
          )
      )
      .exec(getProviderForUser("#{runTimeUuid}"))
      .exec(getRegistrationConcepts.check(jsonPath("$.visitTypes.OPD").find.exists.saveAs("visit_type_id")))
      .exec(
        getPersonaAttributeType
          .resources(
            getIdentifierTypes.check(
              jsonPath("$[?(@.name==\"Patient Identifier\")].uuid").find.saveAs("identifier_type"),
              jsonPath("$[?(@.name==\"Patient Identifier\")].identifierSources..uuid").find.saveAs(
                "identifier_sources_id"
              )
            ),
            getGlobalProperty("mrs.genders"),
            getRelationshipTypes,
            getGlobalProperty("bahmni.relationshipTypeMap"),
            getGlobalProperty("bahmni.primaryIdentifierType"),
            getEntityMapping("loginlocation_visittype")
          )
      )
  )
    .exec(getByVisitLocation(LOGIN_LOCATION_UUID))
    .exec(getGlobalProperty("bahmni.enableAuditLog"))
    .exec(postAuditLog)

  def searchAddress(searchTerm: String): ChainBuilder = {
    exec(getAddressHierarchyEntries("ADDRESS FIELD", searchTerm))
  }

  def manageVisit(patientUuid: String): ChainBuilder = {
    exec(getRegistrationConcepts.check(jsonPath("$.visitTypes.OPD").find.exists.saveAs("visit_type_id")))
      .exec(getVisitLocation(LOGIN_LOCATION_UUID))
      .exec(
        getVisitByAttributes("false", patientUuid, "custom:(uuid,visitType,startDatetime,stopDatetime)")
          .check(jsonPath("$.results[0].uuid").optional.saveAs("activeVisitUuid"))
      )
      .doIf("#{activeVisitUuid.isUndefined()}") {
        exec(createVisit(patientUuid, "#{visit_type_id}", LOGIN_LOCATION_UUID))
      }
  }

  // episodeOfCare linkage is environment-dependent (requires program-enrolled visits); guarded
  // so it's a no-op where no episodeOfCare references come back on the visits lookup.
  def viewPatientDashboard(patientUuid: String): ChainBuilder = {
    exec(FhirHttpRequests.getPatientDetails(patientUuid))
      .exec(
        FhirHttpRequests
          .getPatientVisits(patientUuid)
          .check(
            jsonPath("$.entry[*].resource.episodeOfCare[*].reference").findAll.optional.saveAs("episodeOfCareRefs")
          )
      )
      .exec(FhirHttpRequests.getPatientEncounters(patientUuid, 10, 0))
      .doIf("#{episodeOfCareRefs.exists()}") {
        exec(session => {
          val ids = session("episodeOfCareRefs").as[Vector[String]].map(_.stripPrefix("EpisodeOfCare/")).mkString(",")
          session.set("episodeOfCareIds", ids)
        }).exec(FhirHttpRequests.getEpisodesOfCare("#{episodeOfCareIds}"))
      }
      .exec(getRegistrationConcepts.check(jsonPath("$.visitTypes.OPD").find.exists.saveAs("visit_type_id")))
      .exec(getProviderForUser("#{runTimeUuid}", "custom:(uuid,display,person)"))
      .exec(postAuditLog("VIEWED_CLINICAL_DASHBOARD", "Clinical dashboard viewed via performance test", patientUuid))
  }

  def editPatient(patientUuid: String): ChainBuilder = {
    exec(
      FhirHttpRequests
        .getPatient(patientUuid)
        .check(
          jsonPath("$.id").saveAs("edit_patient_uuid"),
          jsonPath("$.gender").saveAs("edit_gender"),
          jsonPath("$.birthDate").saveAs("edit_birthDate")
        )
        .resources(
          getPatientProfileAfterRegistration(patientUuid),
          getPatientPhoto(patientUuid),
          FhirHttpRequests.getRelatedPersons(patientUuid)
        )
    ).doIf("#{relationshipTypeUuid.exists()}") {
      exec(FhirHttpRequests.createRelatedPerson)
    }.exec(FhirHttpRequests.updatePatient("#{edit_patient_uuid}"))
      .exec(postAuditLog("EDIT_PATIENT_DETAILS", "Patient details edited via performance test", "#{edit_patient_uuid}"))
      .exec(
        renderRegistrationCard(
          REGISTRATION_CARD_TEMPLATE_ID,
          "#{edit_patient_uuid}",
          "#{providerUuid}",
          LOGIN_LOCATION_UUID
        )
      )
      .exec(manageVisit("#{edit_patient_uuid}"))
      .exec(viewPatientDashboard("#{edit_patient_uuid}"))
  }

  def preGenerateIdentifier: ChainBuilder = {
    exec(
      getPreGeneratedIdentifier("#{identifier_sources_id}")
        .check(jsonPath("$.identifier").saveAs("generated_identifier"))
    )
  }

  def createPatient: ChainBuilder = {
    exec(preGenerateIdentifier)
      .exec(
        FhirHttpRequests.createPatient
          .check(
            jsonPath("$.id").saveAs("patient_uuid")
          )
          .resources(
            findEncounter("#{patient_uuid}"),
            activateVisit("#{patient_uuid}"),
            getNutrition,
            getObservation(Seq("Height", "Weight"), Map("patientUuid" -> "#{patient_uuid}")),
            getFeeInformation,
            getPatientProfileAfterRegistration("#{patient_uuid}")
          )
      )
      .exec(postAuditLog("REGISTER_NEW_PATIENT", "Patient registered via performance test", "#{patient_uuid}"))
      .exec(
        renderRegistrationCard(
          REGISTRATION_CARD_TEMPLATE_ID,
          "#{patient_uuid}",
          "#{providerUuid}",
          LOGIN_LOCATION_UUID
        )
      )
  }

  def getActivePatients: ChainBuilder = {
    exec(
      getActiveOpdPatients(LOGIN_LOCATION_UUID, PROVIDER_UUID, "emrapi.sqlSearch.activePatients")
        .check(
          jsonPath("$..uuid").findAll.saveAs("patientUUIDs")
        )
        .resources(
          getUser(LOGIN_USER)
            .check(
              jsonPath("$..results[0].uuid").find.saveAs("runTimeUuid")
            ),
          getSession,
          getRegistrationConcepts,
          getGlobalProperty("mrs.genders"),
          getIdentifierTypes
        )
    )
      .exec(getProviderForUser("#{runTimeUuid}"))
  }

  def getPatientAvatars: ChainBuilder = {
    val maxVisiblePatientTiles = 54
    exec(session => {
      val opdPatients = session("patientUUIDs").as[Vector[String]]
      val size = if (opdPatients.size > maxVisiblePatientTiles) maxVisiblePatientTiles else opdPatients.size
      session.set("opdPatients", opdPatients.slice(0, size))
    }).foreach("#{opdPatients}", "patientUuid") {
      exec(getPatientAvatar("#{patientUuid}"))
    }
  }

  def goToPatientDocumentUpload = {
    exec(
      getVisitByPatient("#{pt_uuID}")
        .check(
          jsonPath("$..results[0].uuid").find.saveAs("visitUUID"),
          jsonPath("$..results[0].visitType.uuid").find.saveAs("visitTypeUUID")
        )
        .resources(
          getVisitType,
          findEncounter("#{pt_uuID}", PROVIDER_UUID, IMAGES_ENCOUNTER_UUID),
          getPatientDocumentConcept,
          getPatientFull("#{pt_uuID}"),
          getEncounterByEncounterTypeUuid("#{pt_uuID}", IMAGES_ENCOUNTER_UUID)
        )
    )
  }

  def uploadPatientDocument = {
    exec(postUploadDocument("#{pt_uuID}"))
  }

  def verifyPatientDocument = {
    exec(
      postVisitDocument
        .resources(
          getGlobalProperty("bahmni.enableAuditLog"),
          postAuditLog("#{pt_uuID}"),
          getEncounterByEncounterTypeUuid("#{pt_uuID}", IMAGES_ENCOUNTER_UUID),
          findEncounter("#{pt_uuID}", PROVIDER_UUID, IMAGES_ENCOUNTER_UUID)
        )
    )
  }
}
