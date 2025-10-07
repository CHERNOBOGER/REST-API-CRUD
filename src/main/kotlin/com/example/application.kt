package com.example

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val age: Int? = null
)

@Serializable
data class CreateUserRequest(
    val name: String,
    val email: String,
    val age: Int? = null
)

@Serializable
data class ApiResponse(
    val success: Boolean,
    val message: String,
    val data: List<User>? = null
)

@Serializable
data class ApiResponseWithUser(
    val success: Boolean,
    val message: String,
    val data: User? = null
)

@Serializable
data class HealthResponse(
    val success: Boolean,
    val message: String,
    val data: HealthData? = null
)

@Serializable
data class HealthData(
    val status: String,
    val timestamp: Long,
    val version: String
)

@Serializable
data class ProfileResponse(
    val success: Boolean,
    val message: String,
    val data: ProfileData? = null
)

@Serializable
data class ProfileData(
    val user: User,
    val profileViews: Int,
    val isActive: Boolean,
    val joinedAt: String,
    val lastLogin: String
)

@Serializable
data class ApiResponseSimple(
    val success: Boolean,
    val message: String
)

@Serializable
data class RootResponse(
    val success: Boolean,
    val message: String,
    val data: RootData? = null
)

@Serializable
data class RootData(
    val version: String,
    val description: String,
    val endpoints: List<EndpointInfo>
)

@Serializable
data class EndpointInfo(
    val method: String,
    val path: String,
    val description: String
)

@Serializable
data class ErrorResponse(
    val success: Boolean = false,
    val message: String,
    val errorCode: String
)

class UserService {
    private val users = mutableListOf(
        User(1, "Aboba", "Aboba@gamil.com", 15),
        User(2, "Bebra", "Bebra@yandex.ru", 42),
        User(3, "Roblox", "Roblox@newlxp.ru", 0)
    )
    private var nextId = 4

    fun getAllUsers(): List<User> = users

    fun getUserById(id: Int): User? = users.find { it.id == id }

    fun createUser(request: CreateUserRequest): User {
        val user = User(nextId++, request.name, request.email, request.age)
        users.add(user)
        return user
    }

    fun deleteUser(id: Int): Boolean = users.removeIf { it.id == id }

    fun searchUsers(name: String?): List<User> {
        return if (!name.isNullOrBlank()) {
            users.filter { it.name.contains(name, ignoreCase = true) }
        } else {
            users
        }
    }
}

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::main) //не знаб что такое netty, но менять не буду
        .start(wait = true)
}

fun Application.main() {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            isLenient = true
            ignoreUnknownKeys = true
        })
    }

    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(
                    message = "Внутренняя ошибка: ${cause.message}",
                    errorCode = "INTERNAL_ERROR"
                )
            )
        }

        status(HttpStatusCode.NotFound) { call, status ->
            call.respond(
                status,
                ErrorResponse(
                    message = "Страница не найдена",
                    errorCode = "NOT_FOUND"
                )
            )
        }

        status(HttpStatusCode.BadRequest) { call, status ->
            call.respond(
                status,
                ErrorResponse(
                    message = "Неверный запрос",
                    errorCode = "BAD_REQUEST"
                )
            )
        }
    }

    val userService = UserService()

    routing {
        get("/") {
            call.respond(
                RootResponse(
                    success = true,
                    message = "Уро оно работаит",
                    data = RootData(
                        version = "1.0.0",
                        description = "REST API CRUD manager",
                        endpoints = listOf(
                            EndpointInfo("GET", "/", "API documentation"),
                            EndpointInfo("GET", "/health", "Health checker (пусть будет на всякий)"),
                            EndpointInfo("GET", "/users", "Get all users"),
                            EndpointInfo("GET", "/users?search={name}", "Search users by name"),
                            EndpointInfo("GET", "/users/{id}", "Get user by ID"),
                            EndpointInfo("POST", "/users", "Create user"),
                            EndpointInfo("DELETE", "/users/{id}", "Delete user by ID"),
                            EndpointInfo("GET", "/users/{id}/profile", "Get user profile (тоже пусть будет)")
                        )
                    )
                )
            )
        }

        get("/health") {
            call.respond(
                HealthResponse(
                    success = true,
                    message = "Сервер запущен",
                    data = HealthData(
                        status = "OK",
                        timestamp = System.currentTimeMillis(),
                        version = "1.0.0"
                    )
                )
            )
        }

        get("/users") {
            val searchName = call.request.queryParameters["search"]
            val users = userService.searchUsers(searchName)

            call.respond(
                ApiResponse(
                    success = true,
                    message = if (searchName != null)
                        "Найдено: ${users.size} пользователей с именем '$searchName'"
                    else
                        "Наши пользователи",
                    data = users
                )
            )
        }

        get("/users/{id}") {
            val id = call.parameters["id"]?.toIntOrNull()

            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        message = "Неправильный ID",
                        errorCode = "INVALID_ID"
                    )
                )
                return@get
            }

            val user = userService.getUserById(id)
            if (user == null) {
                call.respond(
                    HttpStatusCode.NotFound,
                    ErrorResponse(
                        message = "Пользователь с ID $id не найден",
                        errorCode = "USER_NOT_FOUND"
                    )
                )
            } else {
                call.respond(
                    ApiResponseWithUser(
                        success = true,
                        message = "Нашли кого искали",
                        data = user
                    )
                )
            }
        }

        post("/users") {
            try {
                val request = call.receive<CreateUserRequest>()

                if (request.name.isBlank() || request.email.isBlank()) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            message = "Имя или почта пусты",
                            errorCode = "VALIDATION_ERROR"
                        )
                    )
                    return@post
                }

                if (!request.email.contains("@")) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            message = "Почта введена неверно",
                            errorCode = "INVALID_EMAIL"
                        )
                    )
                    return@post
                }

                val newUser = userService.createUser(request)
                call.respond(
                    HttpStatusCode.Created,
                    ApiResponseWithUser(
                        success = true,
                        message = "Пользователь создан",
                        data = newUser
                    )
                )
            } catch (e: Exception) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        message = "Ошибка: ${e.message}",
                        errorCode = "INVALID_REQUEST"
                    )
                )
            }
        }

        delete("/users/{id}") {
            val id = call.parameters["id"]?.toIntOrNull()

            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        message = "Неверный ID",
                        errorCode = "INVALID_ID"
                    )
                )
                return@delete
            }

            val deleted = userService.deleteUser(id)
            if (deleted) {
                call.respond(
                    ApiResponseSimple(
                        success = true,
                        message = "Пользователь с ID $id удалён"
                    )
                )
            } else {
                call.respond(
                    HttpStatusCode.NotFound,
                    ErrorResponse(
                        message = "Пользователь с ID $id не найден",
                        errorCode = "USER_NOT_FOUND"
                    )
                )
            }
        }

        get("/users/{id}/profile") {
            val id = call.parameters["id"]?.toIntOrNull()

            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        message = "Неверный ID",
                        errorCode = "INVALID_ID"
                    )
                )
                return@get
            }

            val user = userService.getUserById(id)
            if (user == null) {
                call.respond(
                    HttpStatusCode.NotFound,
                    ErrorResponse(
                        message = "Пользователь с ID $id не найден",
                        errorCode = "USER_NOT_FOUND"
                    )
                )
            } else {
                call.respond(
                    ProfileResponse(
                        success = true,
                        message = "Профиль активен",
                        data = ProfileData(
                            user = user,
                            profileViews = 150 + id * 10, //хз прост прикольно, я оставлю
                            isActive = true,
                            joinedAt = "2024-01-15", //впадлу менять
                            lastLogin = "2024-03-20"
                        )
                    )
                )
            }
        }
    }
}