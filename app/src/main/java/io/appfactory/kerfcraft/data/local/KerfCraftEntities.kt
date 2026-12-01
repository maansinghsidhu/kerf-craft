package io.appfactory.kerfcraft.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.EdgeBandingSpec
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem

@Entity(tableName = "cut_projects")
data class CutProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val materialName: String,
    val stockLengthMm: Double,
    val stockWidthMm: Double,
    val sheetCost: Double,
    val kerfMm: Double,
    val edgeTrimMm: Double,
    val hardwareCost: Double,
    val edgeBandingCostPerMeter: Double,
    val notes: String,
    val updatedAtMillis: Long,
) {
    fun toDomain(): CutProject =
        CutProject(
            id = id,
            name = name,
            materialName = materialName,
            stockLengthMm = stockLengthMm,
            stockWidthMm = stockWidthMm,
            sheetCost = sheetCost,
            kerfMm = kerfMm,
            edgeTrimMm = edgeTrimMm,
            hardwareCost = hardwareCost,
            edgeBandingCostPerMeter = edgeBandingCostPerMeter,
            notes = notes,
            updatedAtMillis = updatedAtMillis,
        )
}

fun CutProject.toEntity(): CutProjectEntity =
    CutProjectEntity(
        id = id,
        name = name,
        materialName = materialName,
        stockLengthMm = stockLengthMm,
        stockWidthMm = stockWidthMm,
        sheetCost = sheetCost,
        kerfMm = kerfMm,
        edgeTrimMm = edgeTrimMm,
        hardwareCost = hardwareCost,
        edgeBandingCostPerMeter = edgeBandingCostPerMeter,
        notes = notes,
        updatedAtMillis = updatedAtMillis,
    )

@Entity(
    tableName = "cut_parts",
    foreignKeys = [
        ForeignKey(
            entity = CutProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("projectId")],
)
data class CutPartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val projectId: Long,
    val label: String,
    val lengthMm: Double,
    val widthMm: Double,
    val quantity: Int,
    val grainLock: String,
    val bandTop: Boolean,
    val bandBottom: Boolean,
    val bandLeft: Boolean,
    val bandRight: Boolean,
    val colorIndex: Int,
) {
    fun toDomain(): CutPart =
        CutPart(
            id = id,
            projectId = projectId,
            label = label,
            lengthMm = lengthMm,
            widthMm = widthMm,
            quantity = quantity,
            grainLock = runCatching { GrainDirection.valueOf(grainLock) }.getOrDefault(GrainDirection.NONE),
            edgeBanding =
                EdgeBandingSpec(
                    top = bandTop,
                    bottom = bandBottom,
                    left = bandLeft,
                    right = bandRight,
                ),
            colorIndex = colorIndex,
        )
}

fun CutPart.toEntity(): CutPartEntity =
    CutPartEntity(
        id = id,
        projectId = projectId,
        label = label,
        lengthMm = lengthMm,
        widthMm = widthMm,
        quantity = quantity,
        grainLock = grainLock.name,
        bandTop = edgeBanding.top,
        bandBottom = edgeBanding.bottom,
        bandLeft = edgeBanding.left,
        bandRight = edgeBanding.right,
        colorIndex = colorIndex,
    )

@Entity(tableName = "offcut_items")
data class OffcutItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val materialName: String,
    val lengthMm: Double,
    val widthMm: Double,
    val thicknessMm: Double,
    val quantity: Int,
    val estimatedValue: Double,
) {
    fun toDomain(): OffcutItem =
        OffcutItem(
            id = id,
            label = label,
            materialName = materialName,
            lengthMm = lengthMm,
            widthMm = widthMm,
            thicknessMm = thicknessMm,
            quantity = quantity,
            estimatedValue = estimatedValue,
        )
}

fun OffcutItem.toEntity(): OffcutItemEntity =
    OffcutItemEntity(
        id = id,
        label = label,
        materialName = materialName,
        lengthMm = lengthMm,
        widthMm = widthMm,
        thicknessMm = thicknessMm,
        quantity = quantity,
        estimatedValue = estimatedValue,
    )

@Entity(tableName = "lumber_items")
data class LumberItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val species: String,
    val thicknessQuarters: Int,
    val widthMm: Double,
    val lengthMm: Double,
    val quantity: Int,
    val pricePerBoardFoot: Double,
    val wastePercent: Double,
) {
    fun toDomain(): LumberLineItem =
        LumberLineItem(
            id = id,
            label = label,
            species = species,
            thicknessQuarters = thicknessQuarters,
            widthMm = widthMm,
            lengthMm = lengthMm,
            quantity = quantity,
            pricePerBoardFoot = pricePerBoardFoot,
            wastePercent = wastePercent,
        )
}

fun LumberLineItem.toEntity(): LumberItemEntity =
    LumberItemEntity(
        id = id,
        label = label,
        species = species,
        thicknessQuarters = thicknessQuarters,
        widthMm = widthMm,
        lengthMm = lengthMm,
        quantity = quantity,
        pricePerBoardFoot = pricePerBoardFoot,
        wastePercent = wastePercent,
    )
