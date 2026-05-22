package com.example.dashboard.ui

import com.example.dashboard.service.AuthService
import com.github.mvysny.karibudsl.v10.button
import com.github.mvysny.karibudsl.v10.emailField
import com.github.mvysny.karibudsl.v10.h1
import com.github.mvysny.karibudsl.v10.horizontalLayout
import com.github.mvysny.karibudsl.v10.passwordField
import com.github.mvysny.karibudsl.v10.verticalLayout
import com.vaadin.flow.component.Key
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.router.BeforeEnterEvent
import com.vaadin.flow.router.BeforeEnterObserver
import com.vaadin.flow.router.Route

@Route("")
class LoginView(
    private val authService: AuthService,
) : Div(), BeforeEnterObserver {
    init {
        addClassName("login-view")
        verticalLayout {
            addClassName("login-panel")
            h1("User Dashboard")
            val email = emailField("Email") {
                isClearButtonVisible = true
                addClassName("login-field")
            }
            val password = passwordField("Password") {
                addClassName("login-field")
            }
            horizontalLayout {
                addClassName("credentials-list")
                credentialsRow("Admin", "admin@example.com", "admin") {
                    email.value = "admin@example.com"
                    password.value = "admin"
                }
                credentialsRow("User", "user@example.com", "user") {
                    email.value = "user@example.com"
                    password.value = "user"
                }
            }
            button("Sign in") {
                addClassName("login-submit")
                addClickShortcut(Key.ENTER)
                addClickListener {
                    if (authService.login(email.value, password.value)) {
                        ui.ifPresent { ui -> ui.navigate(DashboardView::class.java) }
                    } else {
                        Notification.show("Invalid email or password", 3000, Notification.Position.TOP_CENTER)
                    }
                }
            }
        }
    }

    override fun beforeEnter(event: BeforeEnterEvent) {
        if (authService.currentUser() != null) {
            event.forwardTo(DashboardView::class.java)
        }
    }

    private fun com.vaadin.flow.component.HasComponents.credentialsRow(
        role: String,
        credentialEmail: String,
        credentialPassword: String,
        applyCredentials: () -> Unit,
    ) {
        horizontalLayout {
            addClassName("credentials-row")
                add(Div().apply {
                    addClassName("credentials-text")
                    add(Div().apply {
                        addClassName("credentials-header")
                        add(Span(role).apply { addClassName("credentials-role") })
                    add(com.vaadin.flow.component.button.Button("Paste").apply {
                        addClassName("credentials-use")
                        addClickListener { applyCredentials() }
                    })
                })
            })
        }
    }
}
