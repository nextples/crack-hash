//package org.nextples.crackhash.manager.controller
//
//import jakarta.validation.Valid
//import org.nextples.crackhash.manager.constant.ManagerConstants.MANAGER_CALLBACK_BASE_PATH
//import org.nextples.crackhash.manager.constant.ManagerConstants.RESULT_PATH
//import org.nextples.crackhash.manager.model.WorkerTaskResultCallbackRequest
//import org.nextples.crackhash.manager.service.WorkerResultService
//import org.springframework.http.ResponseEntity
//import org.springframework.web.bind.annotation.PostMapping
//import org.springframework.web.bind.annotation.RequestBody
//import org.springframework.web.bind.annotation.RequestMapping
//import org.springframework.web.bind.annotation.RestController
//
//@RestController
//@RequestMapping(MANAGER_CALLBACK_BASE_PATH)
//class WorkerResultCallbackController(
//    private val workerResultService: WorkerResultService
//) {
//    @PostMapping(RESULT_PATH)
//    fun acceptResult(@Valid @RequestBody request: WorkerTaskResultCallbackRequest): ResponseEntity<Void> {
//        workerResultService.acceptResult(request)
//        return ResponseEntity.accepted().build()
//    }
//}
