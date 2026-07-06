package br.com.leorvergani.escalasoc.data.demo

import android.content.Context
import br.com.leorvergani.escalasoc.data.storage.PlantaoLocalStorage
import br.com.leorvergani.escalasoc.domain.model.PlantaoData
import br.com.leorvergani.escalasoc.domain.model.PlantaoShift
import java.time.LocalDate
import java.time.LocalDateTime

fun demoPlantaoData(): PlantaoData {
    val today = LocalDate.now()
    val shifts = listOf(
        plantaoShift(
            id = "demo-plantao-01",
            plantonista = DemoUser.REQUESTER.scaleName,
            start = today.plusDays(1).atTime(7, 0),
            end = today.plusDays(1).atTime(19, 0)
        ),
        plantaoShift(
            id = "demo-plantao-02",
            plantonista = DemoUser.TARGET.scaleName,
            start = today.plusDays(2).atTime(19, 0),
            end = today.plusDays(3).atTime(7, 0)
        ),
        plantaoShift(
            id = "demo-plantao-03",
            plantonista = DemoUser.APPROVER.scaleName,
            start = today.plusDays(4).atTime(7, 0),
            end = today.plusDays(4).atTime(19, 0)
        ),
        plantaoShift(
            id = "demo-plantao-04",
            plantonista = DemoUser.REQUESTER.scaleName,
            start = today.plusDays(5).atTime(19, 0),
            end = today.plusDays(6).atTime(7, 0)
        )
    )

    return PlantaoData(
        shifts = shifts,
        startDateTime = shifts.minOf { it.startDateTime },
        endDateTime = shifts.maxOf { it.endDateTime },
        importDateTime = LocalDateTime.now(),
        source = DemoSource
    )
}

fun loadDemoPlantao(context: Context) {
    PlantaoLocalStorage(context).save(demoPlantaoData())
}

private fun plantaoShift(
    id: String,
    plantonista: String,
    start: LocalDateTime,
    end: LocalDateTime
): PlantaoShift {
    return PlantaoShift(
        id = id,
        plantonista = plantonista,
        startDateTime = start,
        endDateTime = end,
        durationHours = java.time.Duration.between(start, end).toMinutes() / 60.0,
        source = DemoSource
    )
}

private const val DemoSource = "Modo demo"

