/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package utils.Schemes_ADRSubmissionSpec

import common.ERSEnvelope
import fixtures.{Fixtures, NonTASS, Common}
import helpers.ERSTestHelper
import io.circe.{Json => circeJson}
import io.circe.parser.parse
import models.{ERSError, SchemeData, SchemeInfo}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{reset, when}
import org.scalatest.{BeforeAndAfterEach, EitherValues}
import play.api.libs.json.{JsObject, Json}
import play.api.test.FakeRequest
import services.PresubmissionService
import uk.gov.hmrc.http.HeaderCarrier
import utils.{ADRSubmission, ConfigUtils, SubmissionCommon}

import scala.collection.mutable.ListBuffer
import scala.concurrent.Future
import scala.io.{BufferedSource, Source}
import scala.util.Using
import com.typesafe.config.Config

class Non_TASS_ADRSubmissionSpec extends ERSTestHelper with BeforeAndAfterEach with EitherValues {

  given hc: HeaderCarrier = new HeaderCarrier()

  given request: FakeRequest[JsObject] = FakeRequest().withBody(Fixtures.metadataJson)

  val mockSubmissionCommon: SubmissionCommon = app.injector.instanceOf[SubmissionCommon]
  val mockPresubmissionService: PresubmissionService = mock[PresubmissionService]
  val mockConfigUtils: ConfigUtils = app.injector.instanceOf[ConfigUtils]

  val mockAdrSubmission: ADRSubmission = new ADRSubmission(
    mockSubmissionCommon,
    mockPresubmissionService,
    mockConfigUtils
  )

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockPresubmissionService)
  }

  def readJsonResource(path: String): circeJson =
    parse(Using.resource(Source.fromResource(s"Non_TASSTestCasesJson/$path"))((t: BufferedSource) => t.mkString))
      .value

  def parseJsObjectToCirceJson(jsObject: JsObject) =
    parse(jsObject.toString)
      .value

  val allSheetData: Seq[SchemeData] = List(
    SchemeData(NonTASS.schemeInfo, "Non-TASS_GRANTS_V7", None, Some(ListBuffer(NonTASS.buildGrantedV7()))),
    SchemeData(
      NonTASS.schemeInfo,
      "Non-TASS_Options_V7",
      None,
      Some(ListBuffer(NonTASS.buildOptionV7("yes", "yes", "yes", "yes")))
    ),
    SchemeData(
      NonTASS.schemeInfo,
      "Non-TASS_Acquisition_V7",
      None,
      Some(ListBuffer(NonTASS.buildAquisitionV7("yes", "yes", "yes", "yes", "yes", "yes")))
    ),
    SchemeData(
      NonTASS.schemeInfo,
      "Non-TASS_Restricted_V7",
      None,
      Some(ListBuffer(NonTASS.buildRestrictedV7("yes", "yes", "no")))
    ),
    SchemeData(
      NonTASS.schemeInfo,
      "Non-TASS_Other_Benefits_V7",
      None,
      Some(ListBuffer(NonTASS.buildOtherBenefitsV7()))
    ),
    SchemeData(
      NonTASS.schemeInfo,
      "Non-TASS_Convertible_V7",
      None,
      Some(ListBuffer(NonTASS.buildConvertableV7()))
    ),
    SchemeData(NonTASS.schemeInfo, "Non-TASS_Notional_V7", None, Some(ListBuffer(NonTASS.buildNotionalV7("yes")))),
    SchemeData(
      NonTASS.schemeInfo,
      "Non-TASS_Enhancement_V7",
      None,
      Some(ListBuffer(NonTASS.buildEnchancementV7()))
    ),
    SchemeData(NonTASS.schemeInfo, "Non-TASS_Sold_V7", None, Some(ListBuffer(NonTASS.buildSoldV7("yes"))))
  )

  "calling generateSubmissionReturn for Non-TASS" should {

    "create valid json for NilReturn" in {

      when(mockPresubmissionService.getJson(any[SchemeInfo]())(using any())).thenReturn(ERSEnvelope(Future.successful(List())))
      val result: JsObject = await(mockAdrSubmission.generateSubmission(NonTASS.metadataNilReturn)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource("NilReturn.json")

    }

    "create valid json for not NilReturn without data" in {

      when(mockPresubmissionService.getJson(any[SchemeInfo]())(using any())).thenReturn(ERSEnvelope(List()))
      val result: JsObject = await(mockAdrSubmission.generateSubmission(NonTASS.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource("NilReturnWithoutData.json")

    }

    "create valid json for not Nil return with all sheets" in {

      when(
        mockPresubmissionService.getJson(any[SchemeInfo]())(using any())
      ).thenReturn(
        ERSEnvelope(allSheetData)
      )

      val result = await(mockAdrSubmission.generateSubmission(NonTASS.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource("NilReturnWithAllSheetData.json")

    }

    "create valid json for not Nil return with all sheets from 2 records of sheet data" in {

      when(
        mockPresubmissionService.getJson(any[SchemeInfo]())(using any())
      ).thenReturn(
        ERSEnvelope(allSheetData ++ allSheetData)
      )

      val result = await(mockAdrSubmission.generateSubmission(NonTASS.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource("NilReturnWithTwoRecordsPerSheet.json")
    }

    "calling generateJson for Non-TASS" should {

      // Granted V7
//
//      "create valid JSON for empty Granted V7" in {
//
//        val sheetName: String = "Non-TASS_GRANTS_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildGrantedV7Empty()
//          )
//        )
//
//        result shouldBe Json.obj()
//
//      }

//      "create valid JSON for Granted V7" in {
//
//        val sheetName: String = "Non-TASS_GRANTS_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildGrantedV7()
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"granted":{
//            |"grantEvents":[
//            |{
//            |"dateOfGrant":"2015-10-10",
//            |"numberOfEmployeesGrantedOptions":10.0,
//            |"umv":10.1234,
//            |"numberOfSharesOverWhichOptionsGranted":100.0
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }

//      // Options V7
//      "create valid JSON for Options V7 with given TaxAvoidance = yes, optionsExercised = yes, sharesListedOnSE = yes, agreedHMRC = yes, valueReceivedOnRACL = yes" in {
//
//        val sheetName: String = "Non-TASS_Options_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildOptionV7(
//              "yes",
//              "yes",
//              "yes",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"option":{
//            |"optionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-09",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateOfGrant":"2014-08-09",
//            |"grantorCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secUOPCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"optionsExercised":true,
//            |"numberOfSecuritiesAcquired":100.0,
//            |"exercisePricePerSecurity":10.1234,
//            |"marketValuePerSecurityAcquired":10.1234,
//            |"sharesListedOnSE":true,
//            |"amountDeductible":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = yes, sharesListedOnSE = yes, agreedHMRC = yes, valueReceivedOnRACL = yes" in {
//
//        val sheetName: String = "Non-TASS_Options_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildOptionV7(
//              "no",
//              "yes",
//              "yes",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"option":{
//            |"optionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-09",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateOfGrant":"2014-08-09",
//            |"grantorCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secUOPCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"optionsExercised":true,
//            |"numberOfSecuritiesAcquired":100.0,
//            |"exercisePricePerSecurity":10.1234,
//            |"marketValuePerSecurityAcquired":10.1234,
//            |"sharesListedOnSE":true,
//            |"amountDeductible":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = yes, sharesListedOnSE = no, agreedHMRC = yes, valueReceivedOnRACL = yes" in {
//
//        val sheetName: String = "Non-TASS_Options_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildOptionV7(
//              "no",
//              "yes",
//              "no",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"option":{
//            |"optionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-09",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateOfGrant":"2014-08-09",
//            |"grantorCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secUOPCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"optionsExercised":true,
//            |"numberOfSecuritiesAcquired":100.0,
//            |"exercisePricePerSecurity":10.1234,
//            |"marketValuePerSecurityAcquired":10.1234,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC": true,
//            |"hmrcRef": "aa12345678",
//            |"amountDeductible":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = yes, sharesListedOnSE = no, agreedHMRC = no, valueReceivedOnRACL = yes" in {
//
//        val sheetName: String = "Non-TASS_Options_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildOptionV7(
//              "no",
//              "yes",
//              "no",
//              "no",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"option":{
//            |"optionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-09",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateOfGrant":"2014-08-09",
//            |"grantorCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secUOPCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"optionsExercised":true,
//            |"numberOfSecuritiesAcquired":100.0,
//            |"exercisePricePerSecurity":10.1234,
//            |"marketValuePerSecurityAcquired":10.1234,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC": false,
//            |"amountDeductible":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = yes, sharesListedOnSE = no, agreedHMRC = no, valueReceivedOnRACL = no" in {
//
//        val sheetName: String = "Non-TASS_Options_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildOptionV7(
//              "no",
//              "yes",
//              "no",
//              "no",
//              "no"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"option":{
//            |"optionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-09",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateOfGrant":"2014-08-09",
//            |"grantorCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secUOPCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"optionsExercised":true,
//            |"numberOfSecuritiesAcquired":100.0,
//            |"exercisePricePerSecurity":10.1234,
//            |"marketValuePerSecurityAcquired":10.1234,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC": false,
//            |"amountDeductible":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = no, sharesListedOnSE = no, agreedHMRC = no, valueReceivedOnRACL = yes" in {
//
//        val sheetName: String = "Non-TASS_Options_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildOptionV7(
//              "no",
//              "no",
//              "no",
//              "no",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"option":{
//            |"optionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-09",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateOfGrant":"2014-08-09",
//            |"grantorCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secUOPCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"optionsExercised":false,
//            |"valueReceivedOnRACL": true,
//            |"amountReceived": 10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = no, sharesListedOnSE = no, agreedHMRC = no, valueReceivedOnRACL = no" in {
//
//        val sheetName: String = "Non-TASS_Options_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildOptionV7(
//              "no",
//              "no",
//              "no",
//              "no",
//              "no"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"option":{
//            |"optionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-09",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateOfGrant":"2014-08-09",
//            |"grantorCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secUOPCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"optionsExercised":false,
//            |"valueReceivedOnRACL": false,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      // Aquisition V7
//
//      "create valid JSON for Aquisition V7 when given taxAvoidance = yes, sharesPartOfLargestClass = yes, sharesListedOnSE = yes, marketValueAgreedHMRC = yes, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {
//
//        val sheetName: String = "Non-TASS_Acquisition_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildAquisitionV7(
//              "yes",
//              "yes",
//              "yes",
//              "yes",
//              "yes",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"acquisition":{
//            |"acquisitionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-30",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":"12345678",
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"secAwdCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secAwdDescription":"1",
//            |"sharesPartOfLargestClass":true,
//            |"sharesListedOnSE":true,
//            |"numberOfSharesIssued":100.0,
//            |"restrictedUnrestrictedConvertible":"2",
//            |"natureOfRestriction":"3",
//            |"lengthOfTimeOfRestrictionsInYears":0.6,
//            |"actualMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"unrestrictedMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"hasAnElectionBeenMadeToDisregardRestrictions":true,
//            |"allSomeRestrictionsDisregarded":"all",
//            |"marketValuePerShareIgnoringConversionRights":10.1234,
//            |"totalPricePaid":10.1234,
//            |"paidInSterling":true,
//            |"artificialReductionInValueOnAcquisition":true,
//            |"natureOfArtificialReductionByReason":"1",
//            |"sharesIssuedUnderAnEmployeeShareholderArrangement":true,
//            |"totalMarketValueOfShares2000OrMore":true,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = yes, sharesListedOnSE = yes, marketValueAgreedHMRC = yes, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {
//
//        val sheetName: String = "Non-TASS_Acquisition_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildAquisitionV7(
//              "no",
//              "yes",
//              "yes",
//              "yes",
//              "yes",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"acquisition":{
//            |"acquisitionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-30",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"secAwdCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secAwdDescription":"1",
//            |"sharesPartOfLargestClass":true,
//            |"sharesListedOnSE":true,
//            |"numberOfSharesIssued":100.0,
//            |"restrictedUnrestrictedConvertible":"2",
//            |"natureOfRestriction":"3",
//            |"lengthOfTimeOfRestrictionsInYears":0.6,
//            |"actualMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"unrestrictedMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"hasAnElectionBeenMadeToDisregardRestrictions":true,
//            |"allSomeRestrictionsDisregarded":"all",
//            |"marketValuePerShareIgnoringConversionRights":10.1234,
//            |"totalPricePaid":10.1234,
//            |"paidInSterling":true,
//            |"artificialReductionInValueOnAcquisition":true,
//            |"natureOfArtificialReductionByReason":"1",
//            |"sharesIssuedUnderAnEmployeeShareholderArrangement":true,
//            |"totalMarketValueOfShares2000OrMore":true,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = yes, sharesListedOnSE = no, marketValueAgreedHMRC = yes, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {
//
//        val sheetName: String = "Non-TASS_Acquisition_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildAquisitionV7(
//              "no",
//              "yes",
//              "no",
//              "yes",
//              "yes",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"acquisition":{
//            |"acquisitionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-30",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"secAwdCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secAwdDescription":"1",
//            |"sharesPartOfLargestClass":true,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC": true,
//            |"hmrcRef": "aa12345678",
//            |"numberOfSharesIssued":100.0,
//            |"restrictedUnrestrictedConvertible":"2",
//            |"natureOfRestriction":"3",
//            |"lengthOfTimeOfRestrictionsInYears":0.6,
//            |"actualMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"unrestrictedMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"hasAnElectionBeenMadeToDisregardRestrictions":true,
//            |"allSomeRestrictionsDisregarded":"all",
//            |"marketValuePerShareIgnoringConversionRights":10.1234,
//            |"totalPricePaid":10.1234,
//            |"paidInSterling":true,
//            |"artificialReductionInValueOnAcquisition":true,
//            |"natureOfArtificialReductionByReason":"1",
//            |"sharesIssuedUnderAnEmployeeShareholderArrangement":true,
//            |"totalMarketValueOfShares2000OrMore":true,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = yes, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {
//
//        val sheetName: String = "Non-TASS_Acquisition_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildAquisitionV7(
//              "no",
//              "yes",
//              "no",
//              "no",
//              "yes",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"acquisition":{
//            |"acquisitionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-30",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"secAwdCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secAwdDescription":"1",
//            |"sharesPartOfLargestClass":true,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC": false,
//            |"numberOfSharesIssued":100.0,
//            |"restrictedUnrestrictedConvertible":"2",
//            |"natureOfRestriction":"3",
//            |"lengthOfTimeOfRestrictionsInYears":0.6,
//            |"actualMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"unrestrictedMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"hasAnElectionBeenMadeToDisregardRestrictions":true,
//            |"allSomeRestrictionsDisregarded":"all",
//            |"marketValuePerShareIgnoringConversionRights":10.1234,
//            |"totalPricePaid":10.1234,
//            |"paidInSterling":true,
//            |"artificialReductionInValueOnAcquisition":true,
//            |"natureOfArtificialReductionByReason":"1",
//            |"sharesIssuedUnderAnEmployeeShareholderArrangement":true,
//            |"totalMarketValueOfShares2000OrMore":true,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = no, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {
//
//        val sheetName: String = "Non-TASS_Acquisition_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildAquisitionV7(
//              "no",
//              "no",
//              "no",
//              "no",
//              "yes",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"acquisition":{
//            |"acquisitionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-30",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"secAwdCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secAwdDescription":"1",
//            |"sharesPartOfLargestClass":false,
//            |"numberOfSharesIssued":100.0,
//            |"restrictedUnrestrictedConvertible":"2",
//            |"natureOfRestriction":"3",
//            |"lengthOfTimeOfRestrictionsInYears":0.6,
//            |"actualMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"unrestrictedMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"hasAnElectionBeenMadeToDisregardRestrictions":true,
//            |"allSomeRestrictionsDisregarded":"all",
//            |"marketValuePerShareIgnoringConversionRights":10.1234,
//            |"totalPricePaid":10.1234,
//            |"paidInSterling":true,
//            |"artificialReductionInValueOnAcquisition":true,
//            |"natureOfArtificialReductionByReason":"1",
//            |"sharesIssuedUnderAnEmployeeShareholderArrangement":true,
//            |"totalMarketValueOfShares2000OrMore":true,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = no, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = no, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {
//
//        val sheetName: String = "Non-TASS_Acquisition_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildAquisitionV7(
//              "no",
//              "no",
//              "no",
//              "no",
//              "no",
//              "yes",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"acquisition":{
//            |"acquisitionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-30",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"secAwdCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secAwdDescription":"1",
//            |"sharesPartOfLargestClass":false,
//            |"numberOfSharesIssued":100.0,
//            |"restrictedUnrestrictedConvertible":"2",
//            |"natureOfRestriction":"3",
//            |"lengthOfTimeOfRestrictionsInYears":0.6,
//            |"actualMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"unrestrictedMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"hasAnElectionBeenMadeToDisregardRestrictions":false,
//            |"marketValuePerShareIgnoringConversionRights":10.1234,
//            |"totalPricePaid":10.1234,
//            |"paidInSterling":true,
//            |"artificialReductionInValueOnAcquisition":true,
//            |"natureOfArtificialReductionByReason":"1",
//            |"sharesIssuedUnderAnEmployeeShareholderArrangement":true,
//            |"totalMarketValueOfShares2000OrMore":true,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = no, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = no, artificialReductionInValueOnAcquisition = no, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {
//
//        val sheetName: String = "Non-TASS_Acquisition_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildAquisitionV7(
//              "no",
//              "no",
//              "no",
//              "no",
//              "no",
//              "no",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"acquisition":{
//            |"acquisitionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-30",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"secAwdCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secAwdDescription":"1",
//            |"sharesPartOfLargestClass":false,
//            |"numberOfSharesIssued":100.0,
//            |"restrictedUnrestrictedConvertible":"2",
//            |"natureOfRestriction":"3",
//            |"lengthOfTimeOfRestrictionsInYears":0.6,
//            |"actualMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"unrestrictedMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"hasAnElectionBeenMadeToDisregardRestrictions":false,
//            |"marketValuePerShareIgnoringConversionRights":10.1234,
//            |"totalPricePaid":10.1234,
//            |"paidInSterling":true,
//            |"artificialReductionInValueOnAcquisition":false,
//            |"sharesIssuedUnderAnEmployeeShareholderArrangement":true,
//            |"totalMarketValueOfShares2000OrMore":true,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = no, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = no, artificialReductionInValueOnAcquisition = no, sharesIssuedUnderAnEmployeeShareholderArrangement = no" in {
//
//        val sheetName: String = "Non-TASS_Acquisition_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildAquisitionV7(
//              "no",
//              "no",
//              "no",
//              "no",
//              "no",
//              "no",
//              "no"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"acquisition":{
//            |"acquisitionEvents":[
//            |{
//            |"dateOfEvent":"2014-08-30",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptions":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"secAwdCompany":{
//            |"companyName":"Company Name",
//            |"companyAddress":{
//            |"addressLine1":"Company Address 1",
//            |"addressLine2":"Company Address 2",
//            |"addressLine3":"Company Address 3",
//            |"addressLine4":"Company Address 4",
//            |"country":"Company Country",
//            |"postcode":"SR77BS"
//            |},
//            |"companyCRN":"AC097609",
//            |"companyCTRef":"1234567800",
//            |"companyPAYERef":"123/XZ55555555"
//            |},
//            |"secAwdDescription":"1",
//            |"sharesPartOfLargestClass":false,
//            |"numberOfSharesIssued":100.0,
//            |"restrictedUnrestrictedConvertible":"2",
//            |"natureOfRestriction":"3",
//            |"lengthOfTimeOfRestrictionsInYears":0.6,
//            |"actualMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"unrestrictedMarketValuePerShareAtAcquisitionDate":10.1234,
//            |"hasAnElectionBeenMadeToDisregardRestrictions":false,
//            |"marketValuePerShareIgnoringConversionRights":10.1234,
//            |"totalPricePaid":10.1234,
//            |"paidInSterling":true,
//            |"artificialReductionInValueOnAcquisition":false,
//            |"sharesIssuedUnderAnEmployeeShareholderArrangement":false,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      // Restricted Securities V7
//
//      "create valid JSON for Restricted Securities V7 if TaxAvoidance and SE are given and Agreed HMRC is not" in {
//
//        val sheetName: String = "Non-TASS_RestrictedSecurities_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildRestrictedSecuritiesV7(
//              "yes",
//              "yes",
//              "no"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionRestricted":{
//            |"paRestricted":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualPAR":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2018-09-12",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"totalChargeableAmount":10.1234,
//            |"sharesListedOnSE":true,
//            |"dateOfVariation":"2018-09-12",
//            |"marketValuePerSecurityDirectlyBeforeVariation":10.1234,
//            |"marketValuePerSecuritiesDirectlyAfterVariation":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Restricted Securities V7 if TaxAvoidance and SE are not given and Agreed HMRC is given" in {
//
//        val sheetName: String = "Non-TASS_RestrictedSecurities_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildRestrictedSecuritiesV7(
//              "no",
//              "no",
//              "yes"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionRestricted":{
//            |"paRestricted":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualPAR":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2018-09-12",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"totalChargeableAmount":10.1234,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC":true,
//            |"hmrcRef":"aa12345678",
//            |"dateOfVariation":"2018-09-12",
//            |"marketValuePerSecurityDirectlyBeforeVariation":10.1234,
//            |"marketValuePerSecuritiesDirectlyAfterVariation":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Restricted Securities V7 if TaxAvoidance is given and SE and Agreed HMRC are not" in {
//
//        val sheetName: String = "Non-TASS_RestrictedSecurities_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildRestrictedSecuritiesV7(
//              "yes",
//              "no",
//              "no"
//            )
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionRestricted":{
//            |"paRestricted":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualPAR":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2018-09-12",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"totalChargeableAmount":10.1234,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC":false,
//            |"dateOfVariation":"2018-09-12",
//            |"marketValuePerSecurityDirectlyBeforeVariation":10.1234,
//            |"marketValuePerSecuritiesDirectlyAfterVariation":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      "create valid JSON for Restricted Securities V7 with different values" in {
//
//        val sheetName: String = "Non-TASS_RestrictedSecurities_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildRestrictedSecuritiesV7("yes", "yes", "no"),
//            NonTASS.buildRestrictedSecuritiesV7("no", "no", "yes"),
//            NonTASS.buildRestrictedSecuritiesV7("yes", "no", "no")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionRestricted":{
//            |"paRestricted":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualPAR":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2018-09-12",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"totalChargeableAmount":10.1234,
//            |"sharesListedOnSE":true,
//            |"dateOfVariation":"2018-09-12",
//            |"marketValuePerSecurityDirectlyBeforeVariation":10.1234,
//            |"marketValuePerSecuritiesDirectlyAfterVariation":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |},
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualPAR":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2018-09-12",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"totalChargeableAmount":10.1234,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC":true,
//            |"hmrcRef":"aa12345678",
//            |"dateOfVariation":"2018-09-12",
//            |"marketValuePerSecurityDirectlyBeforeVariation":10.1234,
//            |"marketValuePerSecuritiesDirectlyAfterVariation":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |},
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualPAR":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2018-09-12",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"totalChargeableAmount":10.1234,
//            |"sharesListedOnSE":false,
//            |"marketValueAgreedHMRC":false,
//            |"dateOfVariation":"2018-09-12",
//            |"marketValuePerSecurityDirectlyBeforeVariation":10.1234,
//            |"marketValuePerSecuritiesDirectlyAfterVariation":10.1234,
//            |"nicsElectionAgreementEnteredInto":false,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//      }
//
//      // Benefits V7
//
//      "create valid JSON for Benefits V7 if TaxAvoidance = yes" in {
//
//        val sheetName: String = "Non-TASS_NonTASSBenefits_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildBenefitsV7("yes")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionNonTASS":{
//            |"paNonTASSEvents":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualPAO":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2014-08-09",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"amountOrMarketValueOfTheBenefit":10.1234,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      "create valid JSON for Benefits V7 if TaxAvoidance = no" in {
//
//        val sheetName: String = "Non-TASS_NonTASSBenefits_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildBenefitsV7("no")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionNonTASS":{
//            |"paNonTASSEvents":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualPAO":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2014-08-09",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"amountOrMarketValueOfTheBenefit":10.1234,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      // Convertable V7
//
//      "create valid JSON for Convertable V7 if TaxAvoidance = yes" in {
//
//        val sheetName: String = "Non-TASS_Convertible_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildConvertableV7("yes")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionConvertible":{
//            |"paConvertible":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualPAC":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2014-08-09",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"amountOrMarketValueOfTheBenefit":10.1234,
//            |"totalChargeableAmount":10.1234,
//            |"nicsElectionAgreementEnteredInto":true,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      "create valid JSON for Convertable V7 if TaxAvoidance = no" in {
//
//        val sheetName: String = "Non-TASS_Convertible_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildConvertableV7("no")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionConvertible":{
//            |"paConvertible":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualPAC":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2014-08-09",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"amountOrMarketValueOfTheBenefit":10.1234,
//            |"totalChargeableAmount":10.1234,
//            |"nicsElectionAgreementEnteredInto":true,
//            |"payeOperatedApplied":true,
//            |"adjusmentMadeForUKDuties":true
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      // Notional V7
//
//      "create valid JSON for Notional V7 if TaxAvoidance = yes" in {
//
//        val sheetName: String = "Non-TASS_Notional_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildNotionalV7("yes")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionDischarge":{
//            |"paDischarge":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualPAD":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2014-08-09",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"amountOfNotionalLoanOutstanding":10.1234,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      "create valid JSON for Notional V7 if TaxAvoidance = no" in {
//
//        val sheetName: String = "Non-TASS_Notional_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildNotionalV7("no")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionDischarge":{
//            |"paDischarge":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualPAD":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2014-08-09",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"amountOfNotionalLoanOutstanding":10.1234,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      // Enchancement V7
//
//      "create valid JSON for Enchancement V7 if TaxAvoidance = yes" in {
//
//        val sheetName: String = "Non-TASS_Enhancement_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildEnchancementV7("yes")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionArtificial":{
//            |"paArtificial":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualOptionsPAA":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2014-08-09",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"totalUMVOn5AprilOrDateOfDisposalIfEarlier":10.1234,
//            |"totalUMVIgnoringArtificialIncreaseOnDateOfTaxableEvent":10.1234,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      "create valid JSON for Enchancement V7 if TaxAvoidance = no" in {
//
//        val sheetName: String = "Non-TASS_Enhancement_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildEnchancementV7("no")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionArtificial":{
//            |"paArtificial":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptionsPAA":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"dateSecuritiesOriginallyAcquired":"2014-08-09",
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"totalUMVOn5AprilOrDateOfDisposalIfEarlier":10.1234,
//            |"totalUMVIgnoringArtificialIncreaseOnDateOfTaxableEvent":10.1234,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      // Sold V7
//
//      "create valid JSON for Sold V7 if TaxAvoidance = yes" in {
//
//        val sheetName: String = "Non-TASS_Sold_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildSoldV7("yes")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionSold":{
//            |"paSold":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":true,
//            |"dotasRef":12345678,
//            |"individualOptionsPAS":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"amountReceivedOnDisposal":10.1234,
//            |"totalMarketValueOnDisposal":10.1234,
//            |"expensesIncurred":10.1234,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }
//
//      "create valid JSON for Sold V7 if TaxAvoidance = no" in {
//
//        val sheetName: String = "Non-TASS_Sold_V7"
//        val configData: Config = Common.loadConfiguration(NonTASS.NonTASSSchemeType, sheetName, mockConfigUtils)
//
//        val result = mockAdrSubmission.buildJson(
//          configData,
//          ListBuffer(
//            NonTASS.buildSoldV7("no")
//          )
//        )
//
//        result shouldBe Json.parse(
//          """{
//            |"postAcquisitionSold":{
//            |"paSold":[
//            |{
//            |"dateOfEvent":"2015-08-19",
//            |"inRelationToASchemeWithADOTASRef":false,
//            |"individualOptionsPAS":{
//            |"firstName":"First",
//            |"secondName":"Second",
//            |"surname":"Last",
//            |"nino":"NINO",
//            |"payeReference":"123/XZ55555555"
//            |},
//            |"numberOfSecuritiesOriginallyAcquired":100.0,
//            |"amountReceivedOnDisposal":10.1234,
//            |"totalMarketValueOnDisposal":10.1234,
//            |"expensesIncurred":10.1234,
//            |"payeOperatedApplied":false,
//            |"adjusmentMadeForUKDuties":false
//            |}
//            |]
//            |}
//            |}""".stripMargin)
//
//      }

    }

  }
}

