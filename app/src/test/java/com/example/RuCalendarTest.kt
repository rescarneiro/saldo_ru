package com.example

import com.example.domain.Closure
import com.example.domain.RuCalendar
import com.example.domain.RuSchedule
import com.example.domain.nextReminder
import com.example.domain.ruNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RuCalendarTest {
    private val recesso = Closure(LocalDate.of(2026, 12, 17), LocalDate.of(2027, 1, 6), "Recesso de fim de ano")

    @Test fun `arquivo do repositorio e valido`() {
        // O mesmo arquivo que vai no APK e que o app baixa do GitHub.
        val closures = RuCalendar.parse(File("../calendario/calendario-ru.json").readText())
        assertTrue(closures.isNotEmpty())
        closures.forEach { assertFalse(it.end.isBefore(it.start)) }
        val info = RuCalendar.info(File("../calendario/calendario-ru.json").readText())
        assertTrue(info.source.isNotBlank())
        assertTrue(info.updated != null)
    }

    @Test fun leitura() {
        val json = """{"atualizado":"2026-12-14","pausas":[
            {"inicio":"2027-04-21","fim":"2027-04-21","motivo":"Tiradentes"},
            {"inicio":"2026-12-17","fim":"2027-01-06","motivo":"Recesso de fim de ano"}]}"""
        val c = RuCalendar.parse(json)
        assertEquals(listOf(recesso, Closure(LocalDate.of(2027, 4, 21), LocalDate.of(2027, 4, 21), "Tiradentes")), c)
    }

    @Test(expected = Exception::class) fun `arquivo invalido e recusado`() {
        RuCalendar.parse("""{"pausas":[{"inicio":"2027-01-06","fim":"2026-12-17"}]}""")
    }

    @Test fun `lembretes respeitam o calendario oficial`() {
        val s = RuSchedule(closures = listOf(recesso))
        assertFalse(s.isRuDay(LocalDate.of(2026, 12, 17)))
        assertEquals(
            LocalDateTime.of(2027, 1, 7, 14, 0),
            nextReminder(LocalDateTime.of(2026, 12, 16, 15, 0), listOf(LocalTime.of(14, 0)), s)
        )
    }

    @Test fun avisos() {
        val s = RuSchedule(closures = listOf(recesso))
        assertNull(ruNotice(s, LocalDate.of(2026, 12, 9)))                       // 8 dias antes: nada
        assertEquals("RU fecha de 17/12 a 06/01", ruNotice(s, LocalDate.of(2026, 12, 14))?.title)
        val during = ruNotice(s, LocalDate.of(2026, 12, 20))!!
        assertEquals("RU fechado até 06/01", during.title)
        assertTrue(during.text.contains("Volta em 07/01"))
        assertNull(ruNotice(s, LocalDate.of(2027, 1, 7)))
        // Pausa da própria pessoa
        val own = RuSchedule(pauseStart = LocalDate.of(2026, 12, 14), pauseEnd = LocalDate.of(2026, 12, 15))
        assertEquals("Lembretes pausados até 15/12", ruNotice(own, LocalDate.of(2026, 12, 14))?.title)
    }

    @Test fun `volta pula fim de semana e feriado emendado`() {
        // Pausa até sexta 12/02/2027 e feriado na segunda 15/02: volta na terça 16/02.
        val s = RuSchedule(closures = listOf(
            Closure(LocalDate.of(2027, 2, 8), LocalDate.of(2027, 2, 12), "Carnaval"),
            Closure(LocalDate.of(2027, 2, 15), LocalDate.of(2027, 2, 15), "Feriado")
        ))
        assertEquals(LocalDate.of(2027, 2, 16), s.nextOpenAfter(LocalDate.of(2027, 2, 12)))
        assertTrue(ruNotice(s, LocalDate.of(2027, 2, 9))!!.text.contains("Volta em 16/02"))
    }

    @Test fun `motivo do dia sem RU`() {
        val s = RuSchedule(
            pauseStart = LocalDate.of(2027, 3, 1), pauseEnd = LocalDate.of(2027, 3, 2),
            closures = listOf(Closure(LocalDate.of(2027, 4, 21), LocalDate.of(2027, 4, 21), "Tiradentes"))
        )
        assertEquals("Tiradentes", s.closedReason(LocalDate.of(2027, 4, 21)))
        assertEquals("Pausa sua", s.closedReason(LocalDate.of(2027, 3, 1)))
        assertNull(s.closedReason(LocalDate.of(2027, 4, 24)))   // sábado
        assertNull(s.closedReason(LocalDate.of(2027, 4, 22)))
    }
}
