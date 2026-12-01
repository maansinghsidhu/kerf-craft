package io.appfactory.kerfcraft

import io.appfactory.kerfcraft.data.export.CutListExporter
import io.appfactory.kerfcraft.domain.engine.AdvisorInput
import io.appfactory.kerfcraft.domain.engine.BoardFootEngine
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.engine.HeuristicShopAdvisor
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.EdgeBandingSpec
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardFootAndAdvisorTest {
    private val optimizer = GuillotineCutOptimizer()
    private val advisor = HeuristicShopAdvisor(optimizer)
    private val exporter = CutListExporter()

    @Test
    fun boardFootEngine_calculatesExactFourAndEightQuartersAndTotals() {
        val fourQuarter =
            LumberLineItem(
                id = 1L,
                label = "Stile",
                species = "White Oak",
                thicknessQuarters = 4,
                widthMm = 152.4,
                lengthMm = 2438.4,
                quantity = 1,
                pricePerBoardFoot = 9.25,
                wastePercent = 0.0,
            )
        val fourSummary = BoardFootEngine.calculateItem(fourQuarter)
        assertEquals(4.0, fourSummary.netBoardFeet, 1e-4)
        assertEquals(4.0, fourSummary.grossBoardFeet, 1e-4)
        assertEquals(37.0, fourSummary.estimatedCost, 1e-4)
        assertEquals(15.6, fourSummary.estimatedWeightLbs, 1e-4)

        val eightQuarter =
            LumberLineItem(
                id = 2L,
                label = "Apron",
                species = "Black Walnut",
                thicknessQuarters = 8,
                widthMm = 304.8,
                lengthMm = 1219.2,
                quantity = 2,
                pricePerBoardFoot = 10.0,
                wastePercent = 15.0,
            )
        val eightSummary = BoardFootEngine.calculateItem(eightQuarter)
        assertEquals(16.0, eightSummary.netBoardFeet, 1e-4)
        assertEquals(18.4, eightSummary.grossBoardFeet, 1e-4)
        assertEquals(184.0, eightSummary.estimatedCost, 1e-4)
        assertEquals(58.88, eightSummary.estimatedWeightLbs, 1e-4)

        val totals = BoardFootEngine.calculateTotals(listOf(fourQuarter, eightQuarter))
        assertEquals(20.0, totals.netBoardFeet, 1e-4)
        assertEquals(22.4, totals.grossBoardFeet, 1e-4)
        assertEquals(221.0, totals.estimatedCost, 1e-4)
        assertEquals(74.48, totals.estimatedWeightLbs, 1e-4)
    }

    @Test
    fun heuristicAdvisor_suggestsGrainUnlockReusableDropAndJoineryTip() {
        val project =
            CutProject(
                id = 1L,
                name = "Cabinet",
                materialName = "Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 600.0,
                kerfMm = 0.0,
                edgeTrimMm = 0.0,
            )
        val parts =
            listOf(
                CutPart(
                    id = 1L,
                    label = "Anchor",
                    lengthMm = 700.0,
                    widthMm = 600.0,
                    grainLock = GrainDirection.LENGTH,
                    edgeBanding = EdgeBandingSpec(top = true),
                ),
                CutPart(
                    id = 2L,
                    label = "Cleat",
                    lengthMm = 500.0,
                    widthMm = 250.0,
                    grainLock = GrainDirection.LENGTH,
                ),
            )
        val plan = optimizer.optimize(project, parts)
        val report = advisor.analyze(AdvisorInput(project, parts, plan, emptyList(), UnitSystem.METRIC))

        assertTrue(
            report.recommendations.any {
                it.title == "Relax Grain Lock on Hidden Parts" &&
                    it.category == "Yield Boost" &&
                    it.impactSummary == "Save 1 sheet(s)"
            },
        )
        assertTrue(
            report.recommendations.any {
                it.title == "Bank Reusable Drop Panel" && it.category == "Scrap Reuse"
            },
        )
        val joineryTip = report.recommendations.first { it.category == "Joinery Tip" }
        assertEquals("Shop Cut & Joinery Sequence", joineryTip.title)
        assertTrue(joineryTip.detail.contains("edge banding"))
    }

    @Test
    fun heuristicAdvisor_reportsUnplacedAlertAndOffcutSavings() {
        val project =
            CutProject(
                id = 1L,
                name = "Alert Project",
                materialName = "Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 500.0,
                sheetCost = 60.0,
                kerfMm = 3.175,
                edgeTrimMm = 0.0,
            )
        val oversizedParts = listOf(CutPart(id = 1L, label = "Huge Beam", lengthMm = 2000.0, widthMm = 200.0))
        val unplacedPlan = optimizer.optimize(project, oversizedParts)
        val unplacedReport =
            advisor.analyze(AdvisorInput(project, oversizedParts, unplacedPlan, emptyList(), UnitSystem.METRIC))

        assertTrue(unplacedReport.headline.contains("exceed stock dimensions"))
        assertTrue(
            unplacedReport.recommendations.any {
                it.title == "Oversized Part Detected" &&
                    it.category == "Fit Alert" &&
                    it.impactSummary == "1 unplaced"
            },
        )

        val panels = listOf(CutPart(id = 2L, label = "Panel", lengthMm = 800.0, widthMm = 400.0, quantity = 2))
        val offcuts =
            listOf(
                OffcutItem(
                    id = 1L,
                    label = "Scrap",
                    materialName = "Ply",
                    lengthMm = 900.0,
                    widthMm = 450.0,
                    estimatedValue = 10.0,
                ),
            )
        val fullPlan = optimizer.optimize(project, panels)
        val offcutReport = advisor.analyze(AdvisorInput(project, panels, fullPlan, offcuts, UnitSystem.IMPERIAL))

        assertTrue(
            offcutReport.recommendations.any {
                it.title == "Pack Shop Offcuts First" &&
                    it.category == "Scrap Reuse" &&
                    it.impactSummary == "Save 1 full sheet"
            },
        )
    }

    @Test
    fun cutListExporter_buildsPlainTextSummaryAndEscapesCsv() {
        val project =
            CutProject(
                id = 1L,
                name = "Oak, \"Studio\" Shelf",
                materialName = "3/4\" Birch Ply",
                stockLengthMm = 1000.0,
                stockWidthMm = 500.0,
                kerfMm = 3.175,
                edgeTrimMm = 0.0,
            )
        val parts =
            listOf(
                CutPart(
                    id = 1L,
                    label = "Side, \"Left\"",
                    lengthMm = 600.0,
                    widthMm = 200.0,
                    quantity = 1,
                    grainLock = GrainDirection.LENGTH,
                    edgeBanding = EdgeBandingSpec(top = true, left = true),
                ),
                CutPart(
                    id = 2L,
                    label = "Back\nPanel",
                    lengthMm = 300.0,
                    widthMm = 200.0,
                    quantity = 1,
                    grainLock = GrainDirection.NONE,
                ),
            )
        val plan = optimizer.optimize(project, parts)

        val text = exporter.buildPlainTextSummary(project, parts, plan, UnitSystem.METRIC)
        assertTrue(text.contains("KERFCRAFT SHOP CUT LIST"))
        assertTrue(text.contains("Project: Oak, \"Studio\" Shelf"))
        assertTrue(text.contains("PARTS:"))
        assertTrue(text.contains("CUT SEQUENCE (${plan.totalCutSteps.size} cuts):"))
        assertTrue(text.contains("RIP") || text.contains("CROSS"))

        val csv = exporter.buildCsv(project, parts, UnitSystem.METRIC)
        val lines = csv.trimEnd().lines()
        assertEquals("Project,PartLabel,Quantity,Length,Width,LengthMm,WidthMm,GrainLock,EdgeBanding", lines.first())
        assertTrue(csv.contains("\"Oak, \"\"Studio\"\" Shelf\",\"Side, \"\"Left\"\"\",1,"))
        assertTrue(csv.contains("\"Back\nPanel\",1,"))
        assertTrue(csv.contains(",LEN,T+L"))
        assertTrue(csv.contains(",ANY,None"))
    }
}
