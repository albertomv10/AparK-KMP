package com.albertomedina.apark.terms

import com.albertomedina.apark.domain.model.User
import com.albertomedina.apark.domain.repository.UserRepository
import com.albertomedina.apark.domain.settings.SettingsRepository
import com.albertomedina.apark.domain.settings.ThemeMode
import com.albertomedina.apark.domain.terms.TERMS_VERSION
import com.albertomedina.apark.domain.terms.TermsStatus
import com.albertomedina.apark.domain.terms.termsStatus
import com.albertomedina.apark.domain.usecase.AcceptTermsUseCase
import com.albertomedina.apark.domain.usecase.CheckTermsUseCase
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** La puerta de las normas de uso (spec 037): a quién se le pide aceptarlas y a quién se deja pasar. */
class TermsTest {

    private val users = FakeUsers()
    private val settings = FakeSettings()
    private val check = CheckTermsUseCase(users, settings)
    private val accept = AcceptTermsUseCase(users, settings)

    @Test
    fun `lo aceptado vale hasta que sube la versión`() {
        assertEquals(TermsStatus.PENDING, termsStatus(0))
        assertEquals(TermsStatus.PENDING, termsStatus(TERMS_VERSION - 1))
        assertEquals(TermsStatus.ACCEPTED, termsStatus(TERMS_VERSION))
        assertEquals(TermsStatus.ACCEPTED, termsStatus(TERMS_VERSION + 1))
        assertEquals(TermsStatus.UNKNOWN, termsStatus(null))
    }

    @Test
    fun `si el móvil lo sabe no se pregunta al servidor`() = runTest {
        settings.accepted["me"] = TERMS_VERSION
        assertEquals(TermsStatus.ACCEPTED, check("me"))
        assertEquals(0, users.asked)
    }

    @Test
    fun `aceptadas en otro móvil no se vuelven a pedir y este lo apunta`() = runTest {
        users.answer = { Result.success(TERMS_VERSION) }
        assertEquals(TermsStatus.ACCEPTED, check("me"))
        assertEquals(TERMS_VERSION, settings.accepted["me"])
    }

    @Test
    fun `una cuenta que no las ha aceptado tiene que hacerlo`() = runTest {
        users.answer = { Result.success(0) }
        assertEquals(TermsStatus.PENDING, check("me"))
        assertEquals(null, settings.accepted["me"])
    }

    @Test
    fun `que las aceptara otra cuenta en este móvil no cuenta`() = runTest {
        settings.accepted["otra"] = TERMS_VERSION
        users.answer = { Result.success(0) }
        assertEquals(TermsStatus.PENDING, check("me"))
    }

    @Test
    fun `sin conexión se deja pasar y no se apunta nada`() = runTest {
        users.answer = { Result.failure(IllegalStateException("offline")) }
        assertEquals(TermsStatus.UNKNOWN, check("me"))
        assertEquals(null, settings.accepted["me"])
    }

    @Test
    fun `si el servidor no contesta tampoco se espera para siempre`() = runTest {
        users.answer = { awaitCancellation() }
        assertEquals(TermsStatus.UNKNOWN, check("me"))
        assertEquals(CheckTermsUseCase.ANSWER_TIMEOUT.inWholeMilliseconds, testScheduler.currentTime)
    }

    @Test
    fun `al aceptar sin conexión el móvil lo sabe ya aunque la escritura no termine`() = runTest {
        users.write = { awaitCancellation() }
        val writing = launch { accept("me") }
        runCurrent()
        assertEquals(TermsStatus.ACCEPTED, check("me"))
        writing.cancel()
    }

    @Test
    fun `si el servidor la rechaza se vuelve a pedir`() = runTest {
        users.write = { Result.failure(IllegalStateException("denied")) }
        users.answer = { Result.success(0) }
        accept("me")
        assertEquals(TermsStatus.PENDING, check("me"))
    }

    private class FakeUsers : UserRepository {
        var asked = 0
        var answer: suspend () -> Result<Int> = { Result.success(0) }
        var write: suspend () -> Result<Unit> = { Result.success(Unit) }

        override suspend fun acceptedTermsVersion(userId: String): Result<Int> {
            asked++
            return answer()
        }

        override suspend fun acceptTerms(userId: String, version: Int): Result<Unit> = write()

        override fun getUser(userId: String): Flow<User> = error("no se usa")
        override suspend fun createUser(user: User) = error("no se usa")
        override suspend fun setVehicleOrder(userId: String, vehicleIds: List<String>) = error("no se usa")
        override suspend fun updateName(userId: String, name: String) = error("no se usa")
        override suspend fun syncEmail(userId: String, email: String) = error("no se usa")
    }

    private class FakeSettings : SettingsRepository {
        val accepted = mutableMapOf<String, Int>()

        override suspend fun acceptedTerms(userId: String): Int = accepted[userId] ?: 0
        override suspend fun setAcceptedTerms(userId: String, version: Int) {
            accepted[userId] = version
        }

        override val themeMode: Flow<ThemeMode> get() = error("no se usa")
        override suspend fun setThemeMode(mode: ThemeMode) = error("no se usa")
        override val welcomeSeen: Flow<Boolean> get() = error("no se usa")
        override suspend fun setWelcomeSeen() = error("no se usa")
        override suspend fun installId(): String = error("no se usa")
        override val notificationsAsked: Flow<Boolean> get() = error("no se usa")
        override suspend fun setNotificationsAsked() = error("no se usa")
        override suspend fun lastDeviceRegistration(): String? = error("no se usa")
        override suspend fun setLastDeviceRegistration(value: String?) = error("no se usa")
        override suspend fun lastParkedVehicle(userId: String): String? = error("no se usa")
        override suspend fun setLastParkedVehicle(userId: String, vehicleId: String?) = error("no se usa")
    }
}
