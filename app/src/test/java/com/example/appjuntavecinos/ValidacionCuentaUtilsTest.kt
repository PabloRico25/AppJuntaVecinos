package com.example.appjuntavecinos

import com.example.appjuntavecinos.utils.validacion.errorDeClave
import com.example.appjuntavecinos.utils.validacion.errorDeCorreo
import com.example.appjuntavecinos.utils.validacion.errorDeNombre
import com.example.appjuntavecinos.utils.validacion.errorDeRepetirClave
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class ValidacionCuentaUtilsTest : StringSpec({

    "el nombre vacío, corto o muy largo se rechaza" {
        errorDeNombre("") shouldBe "Escribe tu nombre"
        errorDeNombre("  ") shouldBe "Escribe tu nombre"
        errorDeNombre("Al") shouldBe "El nombre debe tener al menos 3 caracteres"
        errorDeNombre("A".repeat(61)) shouldBe "El nombre no puede pasar de 60 caracteres"
    }

    "un nombre normal es válido" {
        errorDeNombre("Rosa Díaz").shouldBeNull()
    }

    "el correo vacío o sin forma de correo se rechaza" {
        errorDeCorreo("") shouldBe "Escribe tu correo"
        errorDeCorreo("rosa") shouldBe "Escribe un correo válido"
        errorDeCorreo("rosa@zaror.test").shouldBeNull()
    }

    "la clave vacía o de menos de 4 caracteres se rechaza" {
        errorDeClave("") shouldBe "Escribe tu clave"
        errorDeClave("123") shouldBe "La clave debe tener al menos 4 caracteres"
        errorDeClave("1234").shouldBeNull()
    }

    "repetir la clave: vacía o distinta se rechaza, igual se acepta" {
        errorDeRepetirClave("1234", "") shouldBe "Repite tu clave"
        errorDeRepetirClave("1234", "12345") shouldBe "Las claves no coinciden"
        errorDeRepetirClave("1234", "1234").shouldBeNull()
    }
})
