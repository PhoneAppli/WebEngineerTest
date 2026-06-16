package com.example.rental.controller

import com.example.rental.domain.statusName
import com.example.rental.usecase.CreateRentalCommand
import com.example.rental.usecase.RentalCreateUseCase
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

data class CreateRentalRequest(
    val itemId: String,
    val pickUpAt: LocalDateTime,
    val returnAt: LocalDateTime,
)

data class CreateRentalResponse(
    val rentalId: String,
    val status: String,
)

@RestController
@RequestMapping("/rentals")
class RentalController(
    private val useCase: RentalCreateUseCase,
) {
    @PostMapping
    fun create(@RequestBody request: CreateRentalRequest): ResponseEntity<CreateRentalResponse> {
        if (request.pickUpAt.isBefore(LocalDateTime.now())) {
            return ResponseEntity.badRequest().build()
        }
        val command = CreateRentalCommand(request.itemId, request.pickUpAt, request.returnAt)
        return useCase.handle(command).fold(
            onSuccess = { ResponseEntity.ok(CreateRentalResponse(it.id, it.statusName())) },
            onFailure = { ResponseEntity.badRequest().build() },
        )
    }
}
