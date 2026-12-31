package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.model.ReportReason
import com.albertomedina.apark.domain.repository.MemberRepository

/** Denuncia a otro miembro de un vehículo (spec 037). Sin conexión falla: no se encola nada. */
class ReportMemberUseCase(
    private val memberRepository: MemberRepository
) {
    suspend operator fun invoke(vehicleId: String, memberId: String, reason: ReportReason, comment: String): Result<Unit> =
        memberRepository.reportMember(vehicleId, memberId, reason, comment.trim())
}
