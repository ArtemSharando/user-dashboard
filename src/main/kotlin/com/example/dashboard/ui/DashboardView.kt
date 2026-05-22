package com.example.dashboard.ui

import com.example.dashboard.model.AppRole
import com.example.dashboard.model.AppUser
import com.example.dashboard.service.AuthService
import com.example.dashboard.service.UserCommand
import com.example.dashboard.service.UserService
import com.github.mvysny.karibudsl.v10.button
import com.github.mvysny.karibudsl.v10.comboBox
import com.github.mvysny.karibudsl.v10.emailField
import com.github.mvysny.karibudsl.v10.h2
import com.github.mvysny.karibudsl.v10.horizontalLayout
import com.github.mvysny.karibudsl.v10.passwordField
import com.github.mvysny.karibudsl.v10.textField
import com.github.mvysny.karibudsl.v10.verticalLayout
import com.vaadin.flow.component.button.ButtonVariant
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.dialog.Dialog
import com.vaadin.flow.component.grid.Grid
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.icon.VaadinIcon
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.select.Select
import com.vaadin.flow.data.value.ValueChangeMode
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import com.vaadin.flow.router.BeforeEnterEvent
import com.vaadin.flow.router.BeforeEnterObserver
import com.vaadin.flow.router.Route
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Route("dashboard")
class DashboardView(
    private val authService: AuthService,
    private val userService: UserService,
) : Div(), BeforeEnterObserver {
    private val grid = Grid(AppUser::class.java, false)
    private var filter = ""
    private var pageIndex = 0
    private var pageSize = 25
    private var sortProperty = "name"
    private var sortDirection = Sort.Direction.ASC
    private lateinit var pageStatus: Span
    private lateinit var previousPage: Button
    private lateinit var nextPage: Button
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        .withZone(ZoneId.systemDefault())

    init {
        addClassName("dashboard-view")
    }

    override fun beforeEnter(event: BeforeEnterEvent) {
        val currentUser = authService.currentUser()
        if (currentUser == null) {
            event.forwardTo(LoginView::class.java)
            return
        }
        if (componentCount == 0) {
            buildContent()
        }
    }

    private fun buildContent() {
        val currentUser = authService.requireUser()
        verticalLayout {
            addClassName("dashboard-shell")
            horizontalLayout {
                addClassName("top-bar")
                h2("Users")
                add(Span("${currentUser.name} (${currentUser.role})").apply { addClassName("current-user") })
                button("Logout") {
                    addClickListener {
                        authService.logout()
                        ui.ifPresent { ui -> ui.page.setLocation("/") }
                    }
                }
            }
            horizontalLayout {
                addClassName("toolbar")
                textField("Search") {
                    placeholder = "Name or email"
                    isClearButtonVisible = true
                    valueChangeMode = ValueChangeMode.EAGER
                    addValueChangeListener {
                        filter = it.value.orEmpty()
                        pageIndex = 0
                        refreshGrid()
                    }
                }
                add(Select<String>().apply {
                    label = "Sort by"
                    setItems("Name", "Email", "Creation date", "Last update date")
                    value = "Name"
                    addValueChangeListener {
                        sortProperty = when (it.value) {
                            "Email" -> "email"
                            "Creation date" -> "createdAt"
                            "Last update date" -> "updatedAt"
                            else -> "name"
                        }
                        pageIndex = 0
                        refreshGrid()
                    }
                })
                add(Select<String>().apply {
                    label = "Direction"
                    setItems("Ascending", "Descending")
                    value = "Ascending"
                    addValueChangeListener {
                        sortDirection = if (it.value == "Descending") Sort.Direction.DESC else Sort.Direction.ASC
                        pageIndex = 0
                        refreshGrid()
                    }
                })
                if (currentUser.admin) {
                    button("Create user") {
                        addThemeVariants(ButtonVariant.LUMO_PRIMARY)
                        addClickListener { openUserDialog(null) }
                    }
                }
            }
            configureGrid(currentUser.admin)
            add(grid)
            horizontalLayout {
                addClassName("pagination")
                horizontalLayout {
                    addClassName("pagination-controls")
                    previousPage = button {
                        addClassName("pagination-arrow")
                        icon = VaadinIcon.ARROW_LEFT.create()
                        element.setAttribute("aria-label", "Previous page")
                        addClickListener {
                            pageIndex = (pageIndex - 1).coerceAtLeast(0)
                            refreshGrid()
                        }
                    }
                    pageStatus = Span()
                    add(pageStatus)
                    nextPage = button {
                        addClassName("pagination-arrow")
                        icon = VaadinIcon.ARROW_RIGHT.create()
                        element.setAttribute("aria-label", "Next page")
                        addClickListener {
                            pageIndex += 1
                            refreshGrid()
                        }
                    }
                }
                add(Select<Int>().apply {
                    addClassName("rows-select")
                    label = "Rows"
                    setItems(10, 25, 50, 100)
                    value = pageSize
                    addValueChangeListener {
                        pageSize = it.value ?: 25
                        pageIndex = 0
                        refreshGrid()
                    }
                })
            }
            refreshGrid()
        }
    }

    private fun configureGrid(admin: Boolean) {
        grid.addClassName("user-grid")
        grid.setSizeFull()
        grid.addColumn(AppUser::name).setHeader("Name").setSortable(true).setAutoWidth(true)
        grid.addColumn(AppUser::email).setHeader("Email").setSortable(true).setAutoWidth(true)
        grid.addColumn { dateFormatter.format(it.createdAt) }.setHeader("Created At").setSortable(true).setComparator(AppUser::createdAt)
        grid.addColumn { dateFormatter.format(it.updatedAt) }.setHeader("Updated At").setSortable(true).setComparator(AppUser::updatedAt)
        if (admin) {
            grid.addComponentColumn { user ->
                HorizontalLayout(
                    com.vaadin.flow.component.button.Button("Edit").apply {
                        addClickListener { openUserDialog(user) }
                    },
                    com.vaadin.flow.component.button.Button("Delete").apply {
                        addThemeVariants(ButtonVariant.LUMO_ERROR)
                        addClickListener {
                            runCatching {
                                userService.delete(user)
                                refreshGrid()
                                Notification.show("User deleted", 2500, Notification.Position.TOP_CENTER).apply {
                                    element.themeList.add("error")
                                }
                            }.onFailure { Notification.show(it.message ?: "Delete failed", 3000, Notification.Position.TOP_CENTER) }
                        }
                    }
                ).apply {
                    isPadding = false
                    isSpacing = true
                }
            }.setHeader("Actions").setAutoWidth(true)
        }
    }

    private fun refreshGrid() {
        val page = userService.findUsers(filter, PageRequest.of(pageIndex, pageSize, Sort.by(sortDirection, sortProperty)))
        grid.setItems(page.content)
        pageStatus.text = "Page ${page.number + 1} of ${page.totalPages.coerceAtLeast(1)} (${page.totalElements} users)"
        previousPage.isEnabled = page.hasPrevious()
        nextPage.isEnabled = page.hasNext()
    }

    private fun openUserDialog(user: AppUser?) {
        val dialog = Dialog()
        dialog.headerTitle = if (user == null) "Create user" else "Edit user"
        dialog.verticalLayout {
            width = "420px"
            val name = textField("Name") {
                value = user?.name.orEmpty()
                width = "100%"
            }
            val email = emailField("Email") {
                value = user?.email.orEmpty()
                width = "100%"
            }
            val password = passwordField(if (user == null) "Password" else "New password") {
                width = "100%"
                placeholder = if (user == null) "" else "Leave empty to keep current password"
            }
            val role = Select<AppRole>().apply {
                label = "Role"
                setItems(AppRole.entries)
                value = user?.role ?: AppRole.USER
                width = "100%"
            }
            add(role)
            horizontalLayout {
                button("Save") {
                    addThemeVariants(ButtonVariant.LUMO_PRIMARY)
                    addClickListener {
                        runCatching {
                            val command = UserCommand(name.value, email.value, password.value.ifBlank { null }, role.value)
                            if (user == null) userService.create(command) else userService.update(user, command)
                            dialog.close()
                            refreshGrid()
                        }.onFailure { Notification.show(it.message ?: "Save failed", 3000, Notification.Position.TOP_CENTER) }
                    }
                }
                button("Cancel") {
                    addClickListener { dialog.close() }
                }
            }
        }
        dialog.open()
    }
}
