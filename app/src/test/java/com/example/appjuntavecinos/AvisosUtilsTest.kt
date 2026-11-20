package com.example.appjuntavecinos

import com.example.appjuntavecinos.data.model.ReservaEntity
import com.example.appjuntavecinos.utils.notificaciones.avisosNuevos
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

class AvisosUtilsTest : StringSpec({

    val salas = mapOf(1 to "Salón Principal")

    fun reserva(id: Int, estado: String) = ReservaEntity(
        id = id, dependenciaId = 1, vecinoId = 7, fecha = "2026-12-08",
        horaInicio = "14:00", horaFin = "16:00", estado = estado, fechaSolicitud = "2026-11-19"
    )

    "la primera revisión no avisa nada, solo deja la foto de partida" {
        avisosNuevos("DIRECTIVA", null, listOf(reserva(1, "PENDIENTE")), null, emptySet(), salas).shouldBeEmpty()
    }

    "la directiva recibe aviso de una solicitud nueva, con sala, fecha y horario" {
        val avisos = avisosNuevos("DIRECTIVA", emptyList(), listOf(reserva(1, "PENDIENTE")), null, emptySet(), salas)

        avisos.map { it.titulo } shouldBe listOf("Nueva solicitud de reserva")
        avisos.first().texto shouldBe "Salón Principal, 08-12-2026 de 14:00 a 16:00"
    }

    "la directiva recibe aviso cuando un vecino cancela" {
        val avisos = avisosNuevos("DIRECTIVA", listOf(reserva(1, "PENDIENTE")), listOf(reserva(1, "CANCELADA")), null, emptySet(), salas)

        avisos.map { it.titulo } shouldBe listOf("Un vecino canceló su reserva")
    }

    "la directiva no recibe aviso de lo que ella misma confirma" {
        avisosNuevos("DIRECTIVA", listOf(reserva(1, "PENDIENTE")), listOf(reserva(1, "CONFIRMADA")), null, emptySet(), salas)
            .shouldBeEmpty()
    }

    "el vecino recibe aviso cuando le confirman la reserva" {
        val avisos = avisosNuevos("VECINO", listOf(reserva(1, "PENDIENTE")), listOf(reserva(1, "CONFIRMADA")), emptySet(), emptySet(), salas)

        avisos.map { it.titulo } shouldBe listOf("Tu reserva fue confirmada")
    }

    "el vecino recibe aviso cuando se la rechazan" {
        val avisos = avisosNuevos("VECINO", listOf(reserva(1, "PENDIENTE")), listOf(reserva(1, "RECHAZADA")), emptySet(), emptySet(), salas)

        avisos.map { it.titulo } shouldBe listOf("Tu reserva fue rechazada")
    }

    "el vecino no recibe aviso de la solicitud que él mismo crea ni de su propia cancelación" {
        avisosNuevos("VECINO", emptyList(), listOf(reserva(1, "PENDIENTE")), emptySet(), emptySet(), salas).shouldBeEmpty()
        avisosNuevos("VECINO", listOf(reserva(1, "PENDIENTE")), listOf(reserva(1, "CANCELADA")), emptySet(), emptySet(), salas)
            .shouldBeEmpty()
    }

    "el vecino recibe aviso cuando Tesorería registra el pago de su arriendo" {
        val confirmada = listOf(reserva(1, "CONFIRMADA"))
        val avisos = avisosNuevos("VECINO", confirmada, confirmada, emptySet(), setOf(1), salas)

        avisos.map { it.titulo } shouldBe listOf("Pago registrado")
        avisos.first().texto shouldBe "Salón Principal, 08-12-2026 de 14:00 a 16:00. Tu ticket QR ya está disponible"
    }

    "un pago que ya estaba no vuelve a avisar" {
        val confirmada = listOf(reserva(1, "CONFIRMADA"))
        avisosNuevos("VECINO", confirmada, confirmada, setOf(1), setOf(1), salas).shouldBeEmpty()
    }

    "avisos de distinto tipo tienen ids distintos para no reemplazarse" {
        val nueva = avisosNuevos("DIRECTIVA", emptyList(), listOf(reserva(1, "PENDIENTE")), null, emptySet(), salas).first()
        val cancelada = avisosNuevos("DIRECTIVA", listOf(reserva(1, "PENDIENTE")), listOf(reserva(1, "CANCELADA")), null, emptySet(), salas).first()

        (nueva.id == cancelada.id) shouldBe false
    }

    "si la sala no está en la lista se usa un nombre genérico" {
        val avisos = avisosNuevos("DIRECTIVA", emptyList(), listOf(reserva(1, "PENDIENTE")), null, emptySet(), emptyMap())

        avisos.first().texto shouldBe "Sala, 08-12-2026 de 14:00 a 16:00"
    }
})
