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

import metrics.Metrics
import models.{NoData, SchemeInfo}
import play.api.libs.json.*
import play.api.mvc.*
import services.PresubmissionService
import services.audit.AuditEvents
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController
import utils.{CorrelationIdHelper, ErrorHandlerHelper}
import utils.LoggingAndExceptions.ErsLogger

import java.util.concurrent.TimeUnit
import javax.inject.Inject
import scala.concurrent.ExecutionContext

class PresubmissionController @Inject() (
  presubmissionService: PresubmissionService,
  auditEvents: AuditEvents,
  metrics: Metrics,
  cc: ControllerComponents
)(using ec: ExecutionContext)
    extends BackendController(cc) with ErsLogger with ErrorHandlerHelper with CorrelationIdHelper {

  override val className: String = getClass.getSimpleName

  def removePresubmissionJson(): Action[JsObject] = Action.async(parse.json[JsObject]) { implicit request =>
    given hc: HeaderCarrier = getOrCreateCorrelationID(request)
    val correlationId       = getCorrelationId(hc)
    request.body.validate[SchemeInfo] match {
      case JsSuccess(schemeInfo, _) =>
        val startTime = System.currentTimeMillis()
        presubmissionService.removeJson(schemeInfo).value.map {
          case Right(true)    =>
            logInfo(
              s"[PresubmissionController][removePresubmissionJson] Old presubmission data is successfully deleted for: ${schemeInfo.basicLogMessage}"
            )
            metrics.removePresubmission(System.currentTimeMillis() - startTime, TimeUnit.MILLISECONDS)
            auditEvents.sendAuditEvent(
              "RemovePresubmissionJson",
              Map(
                "method"     -> "removePresubmissionJson",
                "SchemeInfo" -> schemeInfo.basicLogMessage
              ) ++ correlationId.map(id => "correlationId" -> id)
            )
            Ok("Old presubmission data is successfully deleted.")
          case Left(NoData()) =>
            logWarn(
              s"[PresubmissionController][removePresubmissionJson] No data to delete found for: ${schemeInfo.basicLogMessage}"
            )
            auditEvents.auditADRTransferFailure(
              schemeInfo,
              Map(
                "method" -> "removePresubmissionJson",
                "reason" -> "No data to delete found"
              ) ++ correlationId.map(id => "correlationId" -> id)
            )
            Ok("No data to delete found.")
          case Right(false)   =>
            logError(
              s"[PresubmissionController][removePresubmissionJson] Deleting old presubmission data failed. for: ${schemeInfo.basicLogMessage}"
            )
            metrics.failedRemovePresubmission()
            auditEvents.auditADRTransferFailure(
              schemeInfo,
              Map(
                "method" -> "removePresubmissionJson",
                "reason" -> "Deleting old presubmission data failed"
              ) ++ correlationId.map(id => "correlationId" -> id)
            )
            InternalServerError("Deleting old presubmission data failed.")
          case Left(error)    =>
            logError(
              s"[PresubmissionController][removePresubmissionJson] Deleting old presubmission data failed for: ${schemeInfo.basicLogMessage} with [$error]"
            )
            metrics.failedRemovePresubmission()
            auditEvents.auditADRTransferFailure(
              schemeInfo,
              Map(
                "method" -> "removePresubmissionJson",
                "reason" -> "Deleting old presubmission data failed"
              ) ++ correlationId.map(id => "correlationId" -> id)
            )
            InternalServerError("Deleting old presubmission data failed.")
        }
      case JsError(jsonErrors)      => handleBadRequest(jsonErrors)
    }
  }

  def checkForExistingPresubmission(validatedSheets: Int): Action[JsObject] = Action.async(parse.json[JsObject]) {
    implicit request =>
      given hc: HeaderCarrier = getOrCreateCorrelationID(request)
      val correlationId       = getCorrelationId(hc)
      request.body.validate[SchemeInfo] match {
        case JsSuccess(schemeInfo, _) =>
          val startTime = System.currentTimeMillis()
          presubmissionService.compareSheetsNumber(validatedSheets, schemeInfo).value.map {
            case Right((true, _))                   =>
              metrics.checkForPresubmission(System.currentTimeMillis() - startTime, TimeUnit.MILLISECONDS)
              auditEvents.sendAuditEvent(
                "CheckForExistingPresubmission",
                Map(
                  "method"     -> "checkForExistingPresubmission",
                  "SchemeInfo" -> schemeInfo.toString
                ) ++ correlationId.map(id => "correlationId" -> id)
              )
              logInfo(
                s"[PresubmissionController][checkForExistingPresubmission] All presubmission records are found for: ${schemeInfo.basicLogMessage}"
              )
              Ok("All presubmission records are found.")
            case Right((false, sheetsInRepository)) =>
              val errorMsg =
                s"Found $sheetsInRepository presubmission records of expected $validatedSheets records for: ${schemeInfo.basicLogMessage}"
              logError(
                s"[PresubmissionController][checkForExistingPresubmission] $errorMsg"
              )
              auditEvents.auditADRTransferFailure(
                schemeInfo,
                Map(
                  "method" -> "checkForExistingPresubmission",
                  "reason" -> s"$errorMsg"
                ) ++ correlationId.map(id => "correlationId" -> id)
              )
              InternalServerError(
                s"[PresubmissionController][checkForExistingPresubmission] Not all $validatedSheets records are found for ${schemeInfo.toString}."
              )
            case Left(error)                        =>
              val errorMsg =
                s"Check existing presubmission failed for: ${schemeInfo.basicLogMessage} with error: [$error]"
              logError(
                s"[PresubmissionController][checkForExistingPresubmission] $errorMsg"
              )
              auditEvents.auditADRTransferFailure(
                schemeInfo,
                Map(
                  "method" -> "checkForExistingPresubmission",
                  "reason" -> s"$errorMsg"
                ) ++ correlationId.map(id => "correlationId" -> id)
              )
              InternalServerError(
                s"[PresubmissionController][checkForExistingPresubmission] Not all $validatedSheets records are found for ${schemeInfo.toString}."
              )
          }
        case JsError(jsonErrors)      => handleBadRequest(jsonErrors)
      }
  }

}
