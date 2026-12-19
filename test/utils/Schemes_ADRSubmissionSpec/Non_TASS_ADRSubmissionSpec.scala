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
import fixtures.{Common, Fixtures, NonTASS}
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

  val mockSubmissionCommon: SubmissionCommon         = app.injector.instanceOf[SubmissionCommon]
  val mockPresubmissionService: PresubmissionService = mock[PresubmissionService]
  val mockConfigUtils: ConfigUtils                   = app.injector.instanceOf[ConfigUtils]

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
    parse(Using.resource(Source.fromResource(s"Non_TASSTestCasesJson/$path"))((t: BufferedSource) => t.mkString)).value

  def parseJsObjectToCirceJson(jsObject: JsObject) =
    parse(jsObject.toString).value

  "calling generateSubmissionReturn for Non-TASS" should {

    "create valid json for NilReturn" in {

      when(mockPresubmissionService.getJson(any[SchemeInfo]())(using any()))
        .thenReturn(ERSEnvelope(Future.successful(List())))
      val result: JsObject =
        await(mockAdrSubmission.generateSubmission(NonTASS.metadataNilReturn)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource(
        "NilReturnTestCases/NilReturn.json"
      )

    }

    "create valid json for not NilReturn without data" in {

      when(mockPresubmissionService.getJson(any[SchemeInfo]())(using any())).thenReturn(ERSEnvelope(List()))
      val result: JsObject =
        await(mockAdrSubmission.generateSubmission(NonTASS.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource(
        "NilReturnTestCases/NilReturnWithoutData.json"
      )

    }

    "create valid json for not Nil return with all sheets" in {

      when(
        mockPresubmissionService.getJson(any[SchemeInfo]())(using any())
      ).thenReturn(
        ERSEnvelope(NonTASS.allSheetData)
      )

      val result = await(mockAdrSubmission.generateSubmission(NonTASS.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource(
        "NilReturnTestCases/NilReturnWithAllSheetData.json"
      )

    }

    "create valid json for not Nil return with all sheets from 2 records of sheet data" in {

      when(
        mockPresubmissionService.getJson(any[SchemeInfo]())(using any())
      ).thenReturn(
        ERSEnvelope(NonTASS.allSheetData ++ NonTASS.allSheetData)
      )

      val result = await(mockAdrSubmission.generateSubmission(NonTASS.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource(
        "NilReturnTestCases/NilReturnWithTwoRecordsPerSheet.json"
      )
    }

    "calling generateJson for Non-TASS" should {

      // Granted V7

      "create valid JSON for empty Granted V7" in {

        val sheetName: String  = "Non-TASS_GRANTS_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildGrantedV7Empty()
          )
        )

        result shouldBe Json.obj()

      }

      "create valid JSON for Granted V7" in {

        val sheetName: String  = "Non-TASS_GRANTS_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildGrantedV7()
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("GrantedTestCases/GrantedCaseOneV7.json")

      }

      // Options V7
      "create valid JSON for Options V7 with given TaxAvoidance = yes, optionsExercised = yes, sharesListedOnSE = yes, agreedHMRC = yes, valueReceivedOnRACL = yes" in {

        val sheetName: String  = "Non-TASS_Options_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOptionV7()
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("OptionsTestCases/OptionsCaseOneV7.json")

      }

      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = yes, sharesListedOnSE = yes, agreedHMRC = yes, valueReceivedOnRACL = yes" in {

        val sheetName: String  = "Non-TASS_Options_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOptionV7(
              taxAvoidance = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("OptionsTestCases/OptionsCaseTwoV7.json")

      }

      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = yes, sharesListedOnSE = no, agreedHMRC = yes, valueReceivedOnRACL = yes" in {

        val sheetName: String  = "Non-TASS_Options_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOptionV7(
              taxAvoidance = "no",
              sharesListedOnSE = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("OptionsTestCases/OptionsCaseThreeV7.json")

      }

      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = yes, sharesListedOnSE = no, agreedHMRC = no, valueReceivedOnRACL = yes" in {

        val sheetName: String  = "Non-TASS_Options_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOptionV7(
              taxAvoidance = "no",
              sharesListedOnSE = "no",
              agreedHMRC = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("OptionsTestCases/OptionsCaseFourV7.json")
      }

      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = yes, sharesListedOnSE = no, agreedHMRC = no, valueReceivedOnRACL = no" in {

        val sheetName: String  = "Non-TASS_Options_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOptionV7(
              taxAvoidance = "no",
              sharesListedOnSE = "no",
              agreedHMRC = "no",
              valueReceivedOnRACL = "no"
            )
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("OptionsTestCases/OptionsCaseFiveV7.json")
      }

      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = no, sharesListedOnSE = no, agreedHMRC = no, valueReceivedOnRACL = yes" in {

        val sheetName: String  = "Non-TASS_Options_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOptionV7(
              taxAvoidance = "no",
              optionsExercised = "no",
              sharesListedOnSE = "no",
              agreedHMRC = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("OptionsTestCases/OptionsCaseSixV7.json")
      }

      "create valid JSON for Options V7 with given TaxAvoidance = no, optionsExercised = no, sharesListedOnSE = no, agreedHMRC = no, valueReceivedOnRACL = no" in {

        val sheetName: String  = "Non-TASS_Options_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOptionV7(
              taxAvoidance = "no",
              optionsExercised = "no",
              sharesListedOnSE = "no",
              agreedHMRC = "no",
              valueReceivedOnRACL = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("OptionsTestCases/OptionsCaseSevenV7.json")
      }

      // Aquisition V7

      "create valid JSON for Aquisition V7 when given taxAvoidance = yes, sharesPartOfLargestClass = yes, sharesListedOnSE = yes, marketValueAgreedHMRC = yes, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {

        val sheetName: String  = "Non-TASS_Acquisition_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildAquisitionV7()
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("AquisitionTestCases/AquisitionCaseOneV7.json")

      }

      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = yes, sharesListedOnSE = yes, marketValueAgreedHMRC = yes, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {

        val sheetName: String  = "Non-TASS_Acquisition_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildAquisitionV7(
              taxAvoidance = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("AquisitionTestCases/AquisitionCaseTwoV7.json")

      }

      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = yes, sharesListedOnSE = no, marketValueAgreedHMRC = yes, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {

        val sheetName: String  = "Non-TASS_Acquisition_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildAquisitionV7(
              taxAvoidance = "no",
              sharesListedOnSE = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("AquisitionTestCases/AquisitionCaseThreeV7.json")

      }

      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = yes, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {

        val sheetName: String  = "Non-TASS_Acquisition_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildAquisitionV7(
              taxAvoidance = "no",
              sharesListedOnSE = "no",
              marketValueAgreedHMRC = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("AquisitionTestCases/AquisitionCaseFourV7.json")

      }

      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = no, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = yes, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {

        val sheetName: String  = "Non-TASS_Acquisition_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildAquisitionV7(
              taxAvoidance = "no",
              sharesPartOfLargestClass = "no",
              sharesListedOnSE = "no",
              marketValueAgreedHMRC = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("AquisitionTestCases/AquisitionCaseFiveV7.json")

      }

      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = no, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = no, artificialReductionInValueOnAcquisition = yes, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {

        val sheetName: String  = "Non-TASS_Acquisition_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildAquisitionV7(
              taxAvoidance = "no",
              sharesPartOfLargestClass = "no",
              sharesListedOnSE = "no",
              marketValueAgreedHMRC = "no",
              hasAnElectionBeenMadeToDisregardRestrictions = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("AquisitionTestCases/AquisitionCaseSixV7.json")

      }

      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = no, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = no, artificialReductionInValueOnAcquisition = no, sharesIssuedUnderAnEmployeeShareholderArrangement = yes" in {

        val sheetName: String  = "Non-TASS_Acquisition_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildAquisitionV7(
              taxAvoidance = "no",
              sharesPartOfLargestClass = "no",
              sharesListedOnSE = "no",
              marketValueAgreedHMRC = "no",
              hasAnElectionBeenMadeToDisregardRestrictions = "no",
              artificialReductionInValueOnAcquisition = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("AquisitionTestCases/AquisitionCaseSevenV7.json")

      }

      "create valid JSON for Aquisition V7 when given taxAvoidance = no, sharesPartOfLargestClass = no, sharesListedOnSE = no, marketValueAgreedHMRC = no, hasAnElectionBeenMadeToDisregardRestrictions = no, artificialReductionInValueOnAcquisition = no, sharesIssuedUnderAnEmployeeShareholderArrangement = no" in {

        val sheetName: String  = "Non-TASS_Acquisition_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildAquisitionV7(
              taxAvoidance = "no",
              sharesPartOfLargestClass = "no",
              sharesListedOnSE = "no",
              marketValueAgreedHMRC = "no",
              hasAnElectionBeenMadeToDisregardRestrictions = "no",
              artificialReductionInValueOnAcquisition = "no",
              sharesIssuedUnderAnEmployeeShareholderArrangement = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("AquisitionTestCases/AquisitionCaseEightV7.json")

      }

      // Restricted V7

      "create valid JSON for Restricted V7 if TaxAvoidance and SE are given and Agreed HMRC is not" in {

        val sheetName: String  = "Non-TASS_Restricted_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildRestrictedV7(
              agreedHMRC = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("RestrictedTestCases/RestrictedCaseOneV7.json")
      }

      "create valid JSON for Restricted V7 if TaxAvoidance and SE are not given and Agreed HMRC is given" in {

        val sheetName: String  = "Non-TASS_Restricted_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildRestrictedV7(
              taxAvoidance = "no",
              sharesListedOnSE = "no"
            )
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("RestrictedTestCases/RestrictedCaseTwoV7.json")
      }

      "create valid JSON for Restricted V7 if TaxAvoidance is given and SE and Agreed HMRC are not" in {

        val sheetName: String  = "Non-TASS_Restricted_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildRestrictedV7(
              sharesListedOnSE = "no",
              agreedHMRC = "no"
            )
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("RestrictedTestCases/RestrictedCaseThreeV7.json")

      }

      "create valid JSON for Restricted V7 with different values" in {

        val sheetName: String  = "Non-TASS_Restricted_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildRestrictedV7(agreedHMRC = "no"),
            NonTASS.buildRestrictedV7(taxAvoidance = "no", sharesListedOnSE = "no"),
            NonTASS.buildRestrictedV7(sharesListedOnSE = "no", agreedHMRC = "no")
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("RestrictedTestCases/RestrictedCaseFourV7.json")
      }

      // Benefits V7

      "create valid JSON for Benefits V7 if TaxAvoidance = yes" in {

        val sheetName: String  = "Non-TASS_Other_Benefits_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOtherBenefitsV7()
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("BenefitsTestCases/BenefitsCaseOneV7.json")

      }

      "create valid JSON for Benefits V7 if TaxAvoidance = no" in {

        val sheetName: String  = "Non-TASS_Other_Benefits_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildOtherBenefitsV7(taxAvoidance = "no")
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("BenefitsTestCases/BenefitsCaseTwoV7.json")

      }

      // Convertable V7

      "create valid JSON for Convertable V7 if TaxAvoidance = yes" in {

        val sheetName: String  = "Non-TASS_Convertible_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildConvertableV7()
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("ConvertableTestCases/ConvertableCaseOneV7.json")
      }

      "create valid JSON for Convertable V7 if TaxAvoidance = no" in {

        val sheetName: String  = "Non-TASS_Convertible_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildConvertableV7(taxAvoidance = "no")
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("ConvertableTestCases/ConvertableCaseTwoV7.json")

      }

      // Notional V7

      "create valid JSON for Notional V7 if TaxAvoidance = yes" in {

        val sheetName: String  = "Non-TASS_Notional_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildNotionalV7("yes")
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("NotionalTestCases/NotionalCaseOneV7.json")

      }

      "create valid JSON for Notional V7 if TaxAvoidance = no" in {

        val sheetName: String  = "Non-TASS_Notional_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildNotionalV7("no")
          )
        )
        parseJsObjectToCirceJson(result) shouldBe readJsonResource("NotionalTestCases/NotionalCaseTwoV7.json")

      }

      // Enchancement V7

      "create valid JSON for Enhancement V7 if TaxAvoidance = yes" in {

        val sheetName: String  = "Non-TASS_Enhancement_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildEnhancementV7("yes")
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("EnhancementTestCases/EnhancementCaseOneV7.json")
      }

      "create valid JSON for Enhancement V7 if TaxAvoidance = no" in {

        val sheetName: String  = "Non-TASS_Enhancement_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildEnhancementV7("no")
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("EnhancementTestCases/EnhancementCaseTwoV7.json")
      }

      // Sold V7

      "create valid JSON for Sold V7 if TaxAvoidance = yes" in {

        val sheetName: String  = "Non-TASS_Sold_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildSoldV7("yes")
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("SoldTestCases/SoldCaseOneV7.json")
      }

      "create valid JSON for Sold V7 if TaxAvoidance = no" in {

        val sheetName: String  = "Non-TASS_Sold_V7"
        val configData: Config = Common.loadConfiguration(NonTASS.nonTassSchemeType, sheetName, mockConfigUtils)

        val result = mockAdrSubmission.buildJson(
          configData,
          ListBuffer(
            NonTASS.buildSoldV7("no")
          )
        )

        parseJsObjectToCirceJson(result) shouldBe readJsonResource("SoldTestCases/SoldCaseTwoV7.json")
      }

    }

  }

}
