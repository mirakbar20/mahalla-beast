package uz.mahalla.beast.domain.usecase

import uz.mahalla.beast.domain.model.ReportReason
import uz.mahalla.beast.domain.model.ReportTarget
import uz.mahalla.beast.domain.repository.ReportRepository
import javax.inject.Inject

class ReportUseCase @Inject constructor(private val repository: ReportRepository) {
    suspend operator fun invoke(target: ReportTarget, reason: ReportReason): Result<Unit> = repository.report(target, reason)
}
