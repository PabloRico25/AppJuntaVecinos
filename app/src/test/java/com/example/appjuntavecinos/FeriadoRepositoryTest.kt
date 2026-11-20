package com.example.appjuntavecinos

import com.example.appjuntavecinos.data.model.Feriado
import com.example.appjuntavecinos.data.remote.FeriadosApiService
import com.example.appjuntavecinos.data.repository.FeriadoRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException

class FeriadoRepositoryTest : StringSpec({

    val feriados2026 = listOf(
        Feriado("2026-09-18", "Independencia Nacional"),
        Feriado("2026-06-07", "Asalto y Toma del Morro de Arica", global = false),
        Feriado("2026-12-08", "Inmaculada Concepción")
    )

    "devuelve el feriado de la fecha" {
        val api = mockk<FeriadosApiService>()
        coEvery { api.obtenerFeriados(2026) } returns feriados2026

        FeriadoRepository(api).feriadoDe("2026-09-18")?.localName shouldBe "Independencia Nacional"
    }

    "un día normal no es feriado" {
        val api = mockk<FeriadosApiService>()
        coEvery { api.obtenerFeriados(2026) } returns feriados2026

        FeriadoRepository(api).feriadoDe("2026-09-17").shouldBeNull()
    }

    "un feriado solo regional no cuenta para la sede de Cerrillos" {
        val api = mockk<FeriadosApiService>()
        coEvery { api.obtenerFeriados(2026) } returns feriados2026

        FeriadoRepository(api).feriadoDe("2026-06-07").shouldBeNull()
    }

    "los feriados de un año se piden una sola vez" {
        val api = mockk<FeriadosApiService>()
        coEvery { api.obtenerFeriados(2026) } returns feriados2026
        val repo = FeriadoRepository(api)

        repo.feriadoDe("2026-09-18")
        repo.feriadoDe("2026-12-08")

        coVerify(exactly = 1) { api.obtenerFeriados(2026) }
    }

    "pide el año de la fecha consultada" {
        val api = mockk<FeriadosApiService>()
        coEvery { api.obtenerFeriados(2027) } returns listOf(Feriado("2027-01-01", "Año Nuevo"))

        FeriadoRepository(api).feriadoDe("2027-01-01")?.localName shouldBe "Año Nuevo"
    }

    "sin conexión lanza el error para que la pantalla avise" {
        val api = mockk<FeriadosApiService>()
        coEvery { api.obtenerFeriados(any()) } throws IOException("sin red")

        shouldThrow<IOException> { FeriadoRepository(api).feriadoDe("2026-09-18") }
    }
})
