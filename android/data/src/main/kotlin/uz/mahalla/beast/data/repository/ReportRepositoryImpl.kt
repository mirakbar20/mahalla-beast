package uz.mahalla.beast.data.repository

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.safeSupabaseCall
import uz.mahalla.beast.domain.model.ReportReason
import uz.mahalla.beast.domain.model.ReportTarget
import uz.mahalla.beast.domain.repository.ReportRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepositoryImpl @Inject constructor(private val gateway: SupabaseGateway) : ReportRepository {

    override suspend fun report(target: ReportTarget, reason: ReportReason): Result<Unit> = safeSupabaseCall {
        val params = buildJsonObject {
            put("p_target_type", target.kind.wire)
            put("p_target_id", target.id)
            put("p_reason", reason.wire)
            // The name as it was when somebody complained: it may be changed before a moderator looks.
            put("p_details", target.name)
        }
        gateway.rpcRaw("report_content", params)
        Unit
    }
}
