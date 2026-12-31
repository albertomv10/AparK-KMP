package com.albertomedina.apark.report

import com.albertomedina.apark.domain.model.ReportReason
import com.albertomedina.apark.domain.model.VehicleMember
import com.albertomedina.apark.presentation.report.ReportUiState
import com.albertomedina.apark.presentation.report.canSendReport
import com.albertomedina.apark.presentation.vehicledetail.MemberAction
import com.albertomedina.apark.presentation.vehicledetail.MemberRow
import com.albertomedina.apark.presentation.vehicledetail.memberActions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Denunciar a un miembro (spec 037): cuándo se puede enviar y a quién se le ofrece. */
class ReportMemberTest {

    @Test
    fun `hace falta un motivo`() {
        assertFalse(canSendReport(null, "algo"))
        assertTrue(canSendReport(ReportReason.OFFENSIVE, ""))
    }

    @Test
    fun `otra cosa obliga a contarlo`() {
        assertFalse(canSendReport(ReportReason.OTHER, "  "))
        assertTrue(canSendReport(ReportReason.OTHER, "Me sigue"))
    }

    @Test
    fun `mientras se envía no se puede enviar otra vez`() {
        val ready = ReportUiState(reason = ReportReason.OFFENSIVE)
        assertTrue(ready.canSend)
        assertFalse(ready.copy(isSending = true).canSend)
    }

    private fun row(isMe: Boolean = false, isOwner: Boolean = false) =
        MemberRow(VehicleMember("edu", "Edu", isOwner), isOwner = isOwner, isMe = isMe)

    @Test
    fun `el dueño puede las tres cosas con los demás`() {
        assertEquals(
            listOf(MemberAction.MAKE_OWNER, MemberAction.REMOVE, MemberAction.REPORT),
            memberActions(row(), isOwner = true)
        )
    }

    @Test
    fun `quien no es dueño solo puede denunciar - también al dueño`() {
        assertEquals(listOf(MemberAction.REPORT), memberActions(row(), isOwner = false))
        assertEquals(listOf(MemberAction.REPORT), memberActions(row(isOwner = true), isOwner = false))
    }

    @Test
    fun `a uno mismo no se le ofrece nada`() {
        assertEquals(emptyList(), memberActions(row(isMe = true), isOwner = false))
        assertEquals(emptyList(), memberActions(row(isMe = true, isOwner = true), isOwner = true))
    }
}
