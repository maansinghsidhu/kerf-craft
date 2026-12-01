package io.appfactory.kerfcraft.platform

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.engine.HeuristicShopAdvisor
import io.appfactory.kerfcraft.domain.model.AdvisorRecommendation
import io.appfactory.kerfcraft.domain.model.AdvisorReport
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.UnitSystem
import java.util.Locale

/**
 * Play-flavor Pro AI Shop Cut & Joinery Advisor powered by Firebase AI Logic (Gemini).
 * Automatically falls back to the deterministic local HeuristicShopAdvisor when
 * `src/play/google-services.json` is not provisioned yet or the workshop is offline.
 */
class PlatformAiAdvisorRepository(
    private val context: Context,
    private val fallbackAdvisor: HeuristicShopAdvisor = HeuristicShopAdvisor(),
) : AiAdvisorRepository {
    override val supportsCloudAi: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override suspend fun analyzeCutPlan(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        offcuts: List<OffcutItem>,
        unitSystem: UnitSystem,
    ): AdvisorReport {
        if (!supportsCloudAi) {
            return fallbackAdvisor.analyze(
                project = project,
                parts = parts,
                plan = plan,
                offcuts = offcuts,
                unitSystem = unitSystem,
                engineLabel = "Gemini AI Preview (Offline Fallback)",
            )
        }

        return runCatching {
            val model = Firebase.ai.generativeModel(MODEL_NAME)
            val prompt = buildWorkshopPrompt(project, parts, plan, offcuts, unitSystem)
            val text = model.generateContent(prompt).text.orEmpty().trim()
            parseGeminiResponse(text, project, parts, plan, offcuts, unitSystem)
        }.getOrElse {
            fallbackAdvisor.analyze(
                project = project,
                parts = parts,
                plan = plan,
                offcuts = offcuts,
                unitSystem = unitSystem,
                engineLabel = "Gemini AI (Offline Fallback)",
            )
        }
    }

    private fun buildWorkshopPrompt(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        offcuts: List<OffcutItem>,
        unitSystem: UnitSystem,
    ): String {
        val partLines =
            parts.take(12).joinToString("; ") { p ->
                val dims = DimensionFormatter.formatPair(p.lengthMm, p.widthMm, unitSystem)
                "${p.label} x${p.quantity} ($dims, grain=${p.grainLock.shortCode})"
            }
        return buildString {
            appendLine("You are a master cabinetmaker reviewing a 2D sheet-goods cut list.")
            appendLine("Project: ${project.name}, Stock: ${project.materialName}")
            appendLine(
                String.format(
                    Locale.US,
                    "Sheets: %d, Yield: %.1f%%, Waste: %.1f%%, Kerf: %s, Offcuts in shop: %d",
                    plan.sheets.size,
                    plan.yieldPercent,
                    plan.wastePercent,
                    DimensionFormatter.formatKerf(project.kerfMm, unitSystem),
                    offcuts.size,
                ),
            )
            appendLine("Parts: $partLines")
            appendLine("Return 3 concise bullet tips separated by ' | ' as: TITLE :: IMPACT :: DETAIL")
        }
    }

    private fun parseGeminiResponse(
        raw: String,
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        offcuts: List<OffcutItem>,
        unitSystem: UnitSystem,
    ): AdvisorReport {
        if (raw.isBlank()) {
            return fallbackAdvisor.analyze(
                project = project,
                parts = parts,
                plan = plan,
                offcuts = offcuts,
                unitSystem = unitSystem,
                engineLabel = "Gemini AI (Offline Fallback)",
            )
        }
        val parsed =
            raw
                .lines()
                .map { it.trim().trimStart('-', '*', '•', '1', '2', '3', '.', ')').trim() }
                .filter { it.isNotBlank() }
                .take(4)
                .mapIndexed { idx, line ->
                    val segments = line.split("::").map { it.trim() }
                    if (segments.size >= 3) {
                        AdvisorRecommendation(
                            title = segments[0],
                            category = "Gemini Advice",
                            impactSummary = segments[1],
                            detail = segments.drop(2).joinToString(": "),
                        )
                    } else {
                        AdvisorRecommendation(
                            title = "Shop Tip #${idx + 1}",
                            category = "Gemini Advice",
                            impactSummary = "AI Insight",
                            detail = line,
                        )
                    }
                }
        return AdvisorReport(
            engineLabel = "Firebase AI Logic · Gemini",
            isCloudAi = true,
            headline =
            String.format(
                Locale.US,
                "Gemini reviewed %.1f%% yield across %d sheet(s).",
                plan.yieldPercent,
                plan.sheets.size,
            ),
            recommendations = parsed,
        )
    }

    companion object {
        private const val MODEL_NAME = "gemini-2.5-flash"
    }
}
