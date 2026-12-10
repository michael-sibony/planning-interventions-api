package io.github.michaelsibony.planning

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class PlanningApplication

fun main(args: Array<String>) {
    runApplication<PlanningApplication>(*args)
}
