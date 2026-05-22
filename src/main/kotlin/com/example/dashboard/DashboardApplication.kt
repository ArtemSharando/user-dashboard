package com.example.dashboard

import com.vaadin.flow.component.page.AppShellConfigurator
import com.vaadin.flow.theme.Theme
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
@Theme("user-dashboard")
class DashboardApplication : AppShellConfigurator

fun main(args: Array<String>) {
    runApplication<DashboardApplication>(*args)
}
