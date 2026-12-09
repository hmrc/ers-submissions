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

package controllers

import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.http.scaladsl.model.{HttpRequest, HttpResponse}
import org.apache.pekko.stream.scaladsl.Source
import org.apache.pekko.testkit.TestKit
import org.apache.pekko.util.ByteString
import common.ERSEnvelope
import common.ERSEnvelope.ERSEnvelope
import config.ApplicationConfig
import controllers.auth.AuthAction
import fixtures.{Fixtures, SIP, WithMockedAuthActions}
import helpers.ERSTestHelper
import metrics.Metrics
import models.*
import org.mockito.ArgumentMatchers.*
import org.mockito.Mockito.*
import org.mockito.internal.verification.VerificationModeFactory
import org.scalatest.BeforeAndAfterEach
import play.api.http.Status
import play.api.mvc.PlayBodyParsers
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.audit.AuditEvents
import services.{FileDownloadService, PresubmissionService}
import uk.gov.hmrc.auth.core.AuthConnector
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.Future

class ReceivePresubmissionControllerSpec
    extends TestKit(ActorSystem("ReceivePresubmissionControllerSpec"))
    with ERSTestHelper
    with BeforeAndAfterEach
    with WithMockedAuthActions {

  val mockAuthAction: AuthAction                     = mock[AuthAction]
  val mockPresubmissionService: PresubmissionService = mock[PresubmissionService]
  val mockAuthConnector: AuthConnector               = mock[AuthConnector]
  val mockAuditEvents: AuditEvents                   = mock[AuditEvents]
  val mockBodyParser: PlayBodyParsers                = mock[PlayBodyParsers]
  val mockApplicationConfig: ApplicationConfig       = mock[ApplicationConfig]

  def testFileDownloadService(downloadResponse: String): FileDownloadService = new FileDownloadService(
    mockApplicationConfig
  ) {
    override def makeRequest(request: HttpRequest): Future[HttpResponse] =
      Future.successful(HttpResponse(entity = downloadResponse))

    when(mockApplicationConfig.uploadFileSizeLimit).thenReturn(209715200)
    when(mockApplicationConfig.maxGroupSize).thenReturn(10000)
  }

  val mockMetrics: Metrics = mock[Metrics]

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockMetrics)
    reset(mockAuthAction)
    reset(mockAuthConnector)
    reset(mockAuditEvents)
  }

  def buildPresubmissionController(
    storeJsonResult: Option[Boolean] = Some(true),
    downloadResponse: String = Fixtures.submissionsSchemeData.toString,
    mockSubmissionResult: Boolean = false,
    failSubmitJson: Option[ERSError] = None
  ): ReceivePresubmissionController =
    new ReceivePresubmissionController(
      mockPresubmissionService,
      testFileDownloadService(downloadResponse),
      mockAuthConnector,
      mockAuditEvents,
      mockMetrics,
      mockCc,
      mockBodyParser,
      mockApplicationConfig
    ) {
      mockJsValueAuthAction

      when(mockApplicationConfig.submissionParallelism).thenReturn(2)
      when(mockPresubmissionService.storeJson(any[SchemeData])(using any[HeaderCarrier]()))
        .thenReturn(ERSEnvelope(storeJsonResult.toRight(MongoUnavailableError("mongo error"))))

      override def authorisedAction(empRef: String): AuthAction = mockAuthAction

      override def submitJson(
        fileSource: Source[(Seq[Seq[ByteString]], Long), ?],
        submissionsSchemeData: SubmissionsSchemeData
      )(using hc: HeaderCarrier): ERSEnvelope[(Boolean, Long)] =
        (mockSubmissionResult, failSubmitJson) match {
          case (true, _)           => ERSEnvelope[(Boolean, Long)]((false, 3L))
          case (_, Some(ersError)) => ERSEnvelope[(Boolean, Long)](ersError)
          case _                   => super.submitJson(fileSource, submissionsSchemeData)
        }
    }

  "calling receivePresubmissionJson" should {
    "return BadRequest if invalid json is given" in {
      val presubmissionController = buildPresubmissionController()
      val result                  = presubmissionController.receivePresubmissionJson("")(FakeRequest().withBody(Fixtures.invalidJson))
      status(result) shouldBe BAD_REQUEST
      verify(mockMetrics, VerificationModeFactory.times(0)).storePresubmission(anyLong(), any())
      verify(mockMetrics, VerificationModeFactory.times(0)).failedStorePresubmission()
    }

    "return InvalidServerError if valid json is given but storage fails" in {
      val presubmissionController = buildPresubmissionController(storeJsonResult = Some(false))
      val result                  = presubmissionController.receivePresubmissionJson("")(
        FakeRequest().withHeaders("X-Correlation-Id" -> "test-corr-id").withBody(Fixtures.schemeDataJson)
      )
      status(result) shouldBe INTERNAL_SERVER_ERROR
      verify(mockMetrics, VerificationModeFactory.times(0)).storePresubmission(anyLong(), any())
      verify(mockMetrics, VerificationModeFactory.times(1)).failedStorePresubmission()
    }

    "return InvalidServerError if valid json is given but service returns error" in {
      val presubmissionController = buildPresubmissionController(storeJsonResult = None)
      val result                  = presubmissionController.receivePresubmissionJson("")(
        FakeRequest().withHeaders("X-Correlation-Id" -> "test-corr-id").withBody(Fixtures.schemeDataJson)
      )
      status(result) shouldBe INTERNAL_SERVER_ERROR
      verify(mockMetrics, VerificationModeFactory.times(0)).storePresubmission(anyLong(), any())
      verify(mockMetrics, VerificationModeFactory.times(1)).failedStorePresubmission()
    }

    "return OK if valid json is given and storage succeeds" in {
      val presubmissionController = buildPresubmissionController()
      val result                  = presubmissionController.receivePresubmissionJson("")(
        FakeRequest().withHeaders("X-Correlation-Id" -> "test-corr-id").withBody(Fixtures.schemeDataJson)
      )
      status(result) shouldBe OK
      verify(mockMetrics, VerificationModeFactory.times(1)).storePresubmission(anyLong(), any())
      verify(mockMetrics, VerificationModeFactory.times(0)).failedStorePresubmission()
    }
  }

  "calling receivePresubmissionJsonV2" should {

    "return BadRequest if invalid json is given" in {
      val presubmissionController = buildPresubmissionController()
      val result                  = presubmissionController.receivePresubmissionJsonV2("")(
        FakeRequest().withHeaders("X-Correlation-Id" -> "test-corr-id").withBody(Fixtures.invalidJson)
      )
      status(result) shouldBe BAD_REQUEST
      verify(mockMetrics, VerificationModeFactory.times(0)).storePresubmission(anyLong(), any())
      verify(mockMetrics, VerificationModeFactory.times(0)).failedStorePresubmission()
    }

    "return INTERNAL_SERVER_ERROR if valid json is given but storage fails" in {
      val presubmissionController = buildPresubmissionController(storeJsonResult = Some(false))
      when(mockPresubmissionService.removeJson(any())(using any())).thenReturn(ERSEnvelope(Future(true)))
      val result                  = presubmissionController.receivePresubmissionJsonV2("")(
        FakeRequest().withHeaders("X-Correlation-Id" -> "test-corr-id").withBody(Fixtures.submissionsSchemeDataJson)
      )
      status(result) shouldBe INTERNAL_SERVER_ERROR
      verify(mockMetrics, VerificationModeFactory.times(0)).storePresubmission(anyLong(), any())
      verify(mockMetrics, VerificationModeFactory.times(1)).failedStorePresubmission()
    }

    "return INTERNAL_SERVER_ERROR and log a warning if valid json is given, some data is stored and then failed to be removed" in {
      val presubmissionController = buildPresubmissionController(mockSubmissionResult = true)
      when(mockPresubmissionService.removeJson(any())(using any())).thenReturn(ERSEnvelope(Future(false)))
      val result                  = presubmissionController.receivePresubmissionJsonV2("")(
        FakeRequest().withHeaders("X-Correlation-Id" -> "test-corr-id").withBody(Fixtures.submissionsSchemeDataJson)
      )
      status(result) shouldBe INTERNAL_SERVER_ERROR
      verify(mockMetrics, VerificationModeFactory.times(0)).storePresubmission(anyLong(), any())
      verify(mockMetrics, VerificationModeFactory.times(1)).failedStorePresubmission()
    }

    "return OK if valid json and storage succeeds" in {
      val presubmissionController = buildPresubmissionController()
      val result                  = presubmissionController.receivePresubmissionJsonV2("")(
        FakeRequest().withHeaders("X-Correlation-Id" -> "test-corr-id").withBody(Fixtures.submissionsSchemeDataJson)
      )
      status(result) shouldBe OK
      verify(mockMetrics, VerificationModeFactory.times(1)).storePresubmission(anyLong(), any())
      verify(mockMetrics, VerificationModeFactory.times(0)).failedStorePresubmission()
    }

  }

  "calling storePresubmission" should {
    "return InternalServerError when receiving an MongoGenericError from submitJson" in {
      val submissionsSchemeData: SubmissionsSchemeData =
        SubmissionsSchemeData(SIP.schemeInfo, "sip sheet name", UpscanCallback("name", "/download/url"), 1)

      val presubmissionController = buildPresubmissionController(failSubmitJson = Some(MongoGenericError("Failed")))
      val result                  = await(presubmissionController.storePresubmission(submissionsSchemeData)(using HeaderCarrier.apply()))

      result.header.status shouldBe Status.INTERNAL_SERVER_ERROR
      bodyOf(result)       shouldBe "Storing presubmission data failed."
    }

    "return InternalServerError when receiving an error from submitJson" in {
      val submissionsSchemeData: SubmissionsSchemeData =
        SubmissionsSchemeData(SIP.schemeInfo, "sip sheet name", UpscanCallback("name", "/download/url"), 1)

      val presubmissionController =
        buildPresubmissionController(failSubmitJson = Some(JsonFromSheetsCreationError("could not parse csv")))
      val result                  = await(presubmissionController.storePresubmission(submissionsSchemeData)(using HeaderCarrier.apply()))

      result.header.status shouldBe Status.INTERNAL_SERVER_ERROR
      bodyOf(result)       shouldBe "Storing presubmission data failed."
    }
  }

}
