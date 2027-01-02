package id.kkn.corndisease.shared

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Does not retain any pixel buffer after inspection. */
data class PhotoValidation(
    val plant: PlantType,
    val severity: Severity,
    val reason: ValidationReason? = null,
    val quality: ImageQualityResult? = null,
    val leaf: LeafValidationResult? = null,
) {
    fun allows(selected: PlantType, confirmed: Boolean): Boolean = plant == selected &&
        (severity == Severity.PASS || (severity == Severity.WARNING &&
            reason == ValidationReason.APPEARANCE && confirmed))
}

data class AnalysisDecision(
    val status: ValidationStatus,
    val reasons: List<ValidationReason>,
    val prediction: Prediction? = null,
    val metrics: PredictionMetrics? = null,
    val appearanceWarning: Boolean = false,
) {
    fun record(id: String, timeText: String, timestampMillis: Long): DetectionRecord {
        check(status.accepted && prediction != null)
        return DetectionRecord(
            id, timeText, prediction, timestampMillis, prediction.best.disease.modelLabel,
            validationStatus = status, appearanceWarning = appearanceWarning,
        )
    }
}

/** One gate for both photo sources. Call inspect on a worker using an oriented thumbnail. */
class ValidationDecisionEngine(
    config: ValidationConfig = ValidationConfig(),
    private val leafValidator: LeafValidator = HeuristicLeafValidator(config.appearance),
) {
    private val qualityValidator = ImageQualityValidator(config.quality)
    private val predictionValidator = PredictionValidator(config)

    suspend fun inspect(
        image: ValidationImage,
        plant: PlantType,
        onQuality: suspend (ImageQualityResult) -> Unit = {},
    ): PhotoValidation {
        val quality = qualityValidator.validate(image)
        onQuality(quality)
        if (quality.severity == Severity.REJECT) {
            return PhotoValidation(plant, Severity.REJECT, quality.reason ?: ValidationReason.INVALID_IMAGE, quality)
        }
        currentCoroutineContext().ensureActive()
        val leaf = try {
            leafValidator.validate(image, plant)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            LeafValidationResult.ValidationFailed(ValidationReason.VALIDATION_FAILED)
        }
        currentCoroutineContext().ensureActive()
        fun reject(reason: ValidationReason) = PhotoValidation(plant, Severity.REJECT, reason, quality, leaf)
        return when (leaf) {
            is LeafValidationResult.Plausible -> if (leaf.detectedPlant != null && leaf.detectedPlant != plant) {
                reject(ValidationReason.PLANT_MISMATCH)
            } else PhotoValidation(plant, Severity.PASS, quality = quality, leaf = leaf)
            is LeafValidationResult.Uncertain -> {
                // An unreadable photo or a failed future validator must never offer an override.
                if (leaf.reasons.isNotEmpty() && leaf.reasons.all { it == ValidationReason.APPEARANCE }) {
                    PhotoValidation(plant, Severity.WARNING, ValidationReason.APPEARANCE, quality, leaf)
                } else reject(ValidationReason.VALIDATION_FAILED)
            }
            is LeafValidationResult.NonLeaf -> reject(ValidationReason.NON_LEAF)
            is LeafValidationResult.PlantMismatch -> reject(ValidationReason.PLANT_MISMATCH)
            is LeafValidationResult.ValidationFailed -> reject(leaf.reason)
        }
    }

    /** Null means blocked or awaiting explicit confirmation. Only accepted results reach persist. */
    suspend fun analyze(
        photo: PhotoValidation,
        selected: PlantType,
        confirmed: Boolean,
        classify: suspend (PlantType) -> Prediction,
        onEvaluating: () -> Unit = {},
        persist: suspend (AnalysisDecision) -> Unit,
    ): AnalysisDecision? {
        if (!photo.allows(selected, confirmed)) return null
        currentCoroutineContext().ensureActive()
        val override = photo.severity == Severity.WARNING
        fun invalid(reason: ValidationReason) =
            AnalysisDecision(ValidationStatus.INVALID, listOf(reason), appearanceWarning = override)
        val prediction = try {
            classify(selected)
        } catch (e: CancellationException) {
            throw e
        } catch (_: InvalidOutputException) {
            return invalid(ValidationReason.INVALID_OUTPUT)
        } catch (_: Exception) {
            return invalid(ValidationReason.ANALYSIS_FAILED)
        } catch (_: LinkageError) {
            return invalid(ValidationReason.ANALYSIS_FAILED)
        } catch (_: OutOfMemoryError) {
            return invalid(ValidationReason.INSUFFICIENT_MEMORY)
        }
        currentCoroutineContext().ensureActive()
        onEvaluating()
        if (prediction.plant != selected) return invalid(ValidationReason.INVALID_OUTPUT)
        val evaluation = predictionValidator.validate(prediction)
        if (evaluation.status == ValidationStatus.INVALID) return invalid(ValidationReason.INVALID_OUTPUT)
        val result = AnalysisDecision(
            status = if (override && evaluation.status.accepted) ValidationStatus.ACCEPTED_WITH_WARNING
                else evaluation.status,
            reasons = if (override) evaluation.reasons + ValidationReason.APPEARANCE else evaluation.reasons,
            prediction = prediction,
            metrics = evaluation.metrics,
            appearanceWarning = override,
        )
        currentCoroutineContext().ensureActive()
        if (result.status.accepted) persist(result)
        return result
    }
}
