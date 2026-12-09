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
import fixtures.{Fixtures, OTHER}
import helpers.ERSTestHelper
import io.circe.Json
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

  def readJsonResource(path: String): Json =
    parse(Using.resource(Source.fromResource(path))((t: BufferedSource) => t.mkString))
      .value

  def parseJsObjectToCirceJson(jsObject: JsObject) =
    parse(jsObject.toString)
      .value

  "calling generateSubmissionReturn for Non-TASS" should {

    "create valid json for NilReturn" in {

      when(mockPresubmissionService.getJson(any[SchemeInfo]())(using any())).thenReturn(ERSEnvelope(Future.successful(List())))
      val result: JsObject = await(mockAdrSubmission.generateSubmission(OTHER.metadataNilReturn)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource("Non_TASSTestCasesJson/NilReturn.json")

    }

    "create valid json for not NilReturn without data" in {

      when(mockPresubmissionService.getJson(any[SchemeInfo]())(using any())).thenReturn(ERSEnvelope(List()))
      val result: JsObject = await(mockAdrSubmission.generateSubmission(OTHER.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource("Non_TASSTestCasesJson/NilReturnWithoutData.json")

    }

    "create valid json for not Nil return with all sheets" in {

      when(
        mockPresubmissionService.getJson(any[SchemeInfo]())(using any())
      ).thenReturn(
        ERSEnvelope(
          List(
            SchemeData(OTHER.schemeInfo, "Other_Grants_V4", None, Some(ListBuffer(OTHER.buildGrantedV4()))),
            SchemeData(
              OTHER.schemeInfo,
              "Other_Options_V4",
              None,
              Some(ListBuffer(OTHER.buildOptionV4("yes", "yes", "yes", "yes", "yes")))
            ),
            SchemeData(
              OTHER.schemeInfo,
              "Other_Acquisition_V4",
              None,
              Some(ListBuffer(OTHER.buildAquisitionV4("yes", "yes", "yes", "yes", "yes", "yes", "yes")))
            ),
            SchemeData(
              OTHER.schemeInfo,
              "Other_RestrictedSecurities_V4",
              None,
              Some(ListBuffer(OTHER.buildRestrictedSecuritiesV4("yes", "yes", "no")))
            ),
            SchemeData(
              OTHER.schemeInfo,
              "Other_OtherBenefits_V4",
              None,
              Some(ListBuffer(OTHER.buildBenefitsV4("yes")))
            ),
            SchemeData(
              OTHER.schemeInfo,
              "Other_Convertible_V4",
              None,
              Some(ListBuffer(OTHER.buildConvertableV4("yes")))
            ),
            SchemeData(OTHER.schemeInfo, "Other_Notional_V4", None, Some(ListBuffer(OTHER.buildNotionalV4("yes")))),
            SchemeData(
              OTHER.schemeInfo,
              "Other_Enhancement_V4",
              None,
              Some(ListBuffer(OTHER.buildEnchancementV4("yes")))
            ),
            SchemeData(OTHER.schemeInfo, "Other_Sold_V4", None, Some(ListBuffer(OTHER.buildSoldV4("yes"))))
          )
        )
      )

      val result = await(mockAdrSubmission.generateSubmission(OTHER.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource("Non_TASSTestCasesJson/NilReturnWithAllSheetData.json")

    }

    "create valid json for not Nil return with all sheets from 2 records of sheet data" in {

      when(
        mockPresubmissionService.getJson(any[SchemeInfo]())(using any())
      ).thenReturn(
        ERSEnvelope(
          Future.successful(
            List(
              SchemeData(OTHER.schemeInfo, "Other_Grants_V4", None, Some(ListBuffer(OTHER.buildGrantedV4()))),
              SchemeData(OTHER.schemeInfo, "Other_Grants_V4", None, Some(ListBuffer(OTHER.buildGrantedV4()))),
              SchemeData(
                OTHER.schemeInfo,
                "Other_Options_V4",
                None,
                Some(ListBuffer(OTHER.buildOptionV4("yes", "yes", "yes", "yes", "yes")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_Options_V4",
                None,
                Some(ListBuffer(OTHER.buildOptionV4("yes", "yes", "yes", "yes", "yes")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_Acquisition_V4",
                None,
                Some(ListBuffer(OTHER.buildAquisitionV4("yes", "yes", "yes", "yes", "yes", "yes", "yes")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_Acquisition_V4",
                None,
                Some(ListBuffer(OTHER.buildAquisitionV4("yes", "yes", "yes", "yes", "yes", "yes", "yes")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_RestrictedSecurities_V4",
                None,
                Some(ListBuffer(OTHER.buildRestrictedSecuritiesV4("yes", "yes", "no")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_RestrictedSecurities_V4",
                None,
                Some(ListBuffer(OTHER.buildRestrictedSecuritiesV4("yes", "yes", "no")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_OtherBenefits_V4",
                None,
                Some(ListBuffer(OTHER.buildBenefitsV4("yes")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_OtherBenefits_V4",
                None,
                Some(ListBuffer(OTHER.buildBenefitsV4("yes")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_Convertible_V4",
                None,
                Some(ListBuffer(OTHER.buildConvertableV4("yes")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_Convertible_V4",
                None,
                Some(ListBuffer(OTHER.buildConvertableV4("yes")))
              ),
              SchemeData(OTHER.schemeInfo, "Other_Notional_V4", None, Some(ListBuffer(OTHER.buildNotionalV4("yes")))),
              SchemeData(OTHER.schemeInfo, "Other_Notional_V4", None, Some(ListBuffer(OTHER.buildNotionalV4("yes")))),
              SchemeData(
                OTHER.schemeInfo,
                "Other_Enhancement_V4",
                None,
                Some(ListBuffer(OTHER.buildEnchancementV4("yes")))
              ),
              SchemeData(
                OTHER.schemeInfo,
                "Other_Enhancement_V4",
                None,
                Some(ListBuffer(OTHER.buildEnchancementV4("yes")))
              ),
              SchemeData(OTHER.schemeInfo, "Other_Sold_V4", None, Some(ListBuffer(OTHER.buildSoldV4("yes")))),
              SchemeData(OTHER.schemeInfo, "Other_Sold_V4", None, Some(ListBuffer(OTHER.buildSoldV4("yes"))))
            )
          )
        )
      )

      val result = await(mockAdrSubmission.generateSubmission(OTHER.metadata)(using request, hc).value).value
      parseJsObjectToCirceJson(result - "acknowledgementReference") shouldBe readJsonResource("Non_TASSTestCasesJson/NilReturnWithTwoRecordsPerSheet.json")
    }

  }
}

