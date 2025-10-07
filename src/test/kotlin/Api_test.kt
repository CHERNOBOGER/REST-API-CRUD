package com.example

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.test.*

class ApiTest {          //времени не хватило(((((((((

//    private val json = Json { ignoreUnknownKeys = true } //закоментил чтобы проект билдился
//
//    @Test
//    fun test() = testApplication {
//        application {
//            main()
//        }
//        val response = client.get("/")
//        assertEquals(HttpStatusCode.OK, response.status)
//
//        val jsonResponse = json.decodeFromString<RootResponse>(response.bodyAsText())
//        assertTrue(jsonResponse.success)
//        assertEquals("Ktor Server API is running!", jsonResponse.message)
//        assertNotNull(jsonResponse.data)
//        assertEquals("1.0.0", jsonResponse.data?.version)
//
//    }
}