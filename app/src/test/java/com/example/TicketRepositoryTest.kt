package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupCodec
import com.example.data.local.TicketDatabase
import com.example.data.model.LogType
import com.example.data.model.Meal
import com.example.data.repository.TicketRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TicketRepositoryTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val today = LocalDate.of(2026, 12, 14)
    private var now = TestData.ts(today, LocalTime.of(12, 30), zone)
    private lateinit var db: TicketDatabase
    private lateinit var repo: TicketRepository

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TicketDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = TicketRepository(db, zone) { now }
    }

    @After fun tearDown() = db.close()

    private fun at(date: LocalDate, h: Int, m: Int = 0) = TestData.ts(date, LocalTime.of(h, m), zone)

    @Test fun `saldo acompanha recargas e refeicoes`() = runBlocking {
        repo.recharge(10, at(today, 8))
        repo.addMeal(Meal.LUNCH, at(today, 12))
        repo.addMeal(Meal.DINNER, at(today, 19))
        assertEquals(8, repo.currentBalance())
    }

    @Test fun `excluir lancamento antigo recalcula os seguintes`() = runBlocking {
        repo.recharge(10, at(today.minusDays(2), 8))
        val lunch = repo.addMeal(Meal.LUNCH, at(today.minusDays(1), 12))
        repo.addMeal(Meal.LUNCH, at(today, 12))
        assertEquals(8, repo.currentBalance())
        val removed = repo.delete(lunch.id)
        assertNotNull(removed)
        assertEquals(9, repo.currentBalance())
        repo.restore(removed!!)
        assertEquals(8, repo.currentBalance())
    }

    @Test fun `refeicao esquecida com data passada entra na posicao cronologica`() = runBlocking {
        repo.recharge(10, at(today.minusDays(3), 8))
        repo.addMeal(Meal.LUNCH, at(today, 12))
        val past = repo.addMeal(Meal.DINNER, at(today.minusDays(1), 19))
        assertEquals("saldo logo após a refeição esquecida", 9, past.balanceAfter)
        assertEquals(8, repo.currentBalance())
    }

    @Test fun `correcao de saldo funciona como ancora`() = runBlocking {
        repo.recharge(10, at(today.minusDays(5), 8))
        repo.addMeal(Meal.LUNCH, at(today.minusDays(4), 12))
        now = at(today.minusDays(2), 9)
        val adj = repo.setBalance(6, "conferido")
        assertEquals(-3, adj.amount) // 9 -> 6
        // Esquecida ANTES da correção: já estava refletida no saldo conferido; nada muda depois dela
        repo.addMeal(Meal.LUNCH, at(today.minusDays(3), 12))
        assertEquals(6, repo.currentBalance())
        // Esquecida DEPOIS da correção: desconta normalmente
        repo.addMeal(Meal.LUNCH, at(today.minusDays(1), 12))
        assertEquals(5, repo.currentBalance())
    }

    @Test fun `saldo pode ficar negativo e continua visivel`() = runBlocking {
        repo.addMeal(Meal.LUNCH, at(today, 12))
        assertEquals(-1, repo.currentBalance())
    }

    @Test fun `encontra refeicao do mesmo tipo no dia`() = runBlocking {
        repo.addMeal(Meal.LUNCH, at(today, 12))
        assertNotNull(repo.findMealOn(Meal.LUNCH, today))
        assertNull(repo.findMealOn(Meal.DINNER, today))
        assertNull(repo.findMealOn(Meal.LUNCH, today.minusDays(1)))
    }

    @Test fun `backup json ida e volta preserva saldo`() = runBlocking {
        repo.recharge(20, at(today.minusDays(10), 8))
        repo.addMeal(Meal.LUNCH, at(today.minusDays(9), 12))
        now = at(today.minusDays(5), 9)
        repo.setBalance(15, "ok")
        repo.addMeal(Meal.DINNER, at(today.minusDays(1), 19))
        val json = BackupCodec.toJson(repo.getAllChronological())
        repo.clearAll()
        assertEquals(0, repo.currentBalance())
        repo.replaceAll(BackupCodec.fromJson(json))
        assertEquals(14, repo.currentBalance())
        assertEquals(4, repo.getAllChronological().size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `backup invalido e rejeitado`() { BackupCodec.fromJson("{\"format\":\"outro\"}") }

    @Test fun `csv usa ponto e virgula e tipos legiveis`() = runBlocking {
        repo.recharge(5, at(today, 8))
        repo.addMeal(Meal.LUNCH, at(today, 12))
        val csv = BackupCodec.toCsv(repo.getAllChronological(), zone)
        val lines = csv.trim().lines()
        assertEquals(3, lines.size)
        assertEquals("14/12/2026;12:00;almoco;Almoço;-1;4;", lines[2])
        assertEquals(LogType.RECHARGE, repo.getAllChronological().first().type)
    }
}
