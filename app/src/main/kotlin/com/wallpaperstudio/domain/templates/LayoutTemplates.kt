package com.wallpaperstudio.domain.templates

import com.wallpaperstudio.core.model.Frame
import com.wallpaperstudio.core.model.NormalizedRect
import com.wallpaperstudio.core.model.Project
import java.util.UUID

/**
 * Pre-defined layout templates demonstrating grids, cascading offsets, and asymmetrical arrangements.
 */
object LayoutTemplates {

    fun createBlankProject(title: String = "Blank Canvas"): Project {
        return Project(
            id = UUID.randomUUID().toString(),
            title = title,
            frames = emptyList()
        )
    }

    /**
     * Cascading Staggered Layout (as described in README: offset columns/rows).
     */
    fun createCascadingStaggered(margin: Float = 0.04f, spacing: Float = 0.02f): Project {
        val colWidth = (1f - (margin * 2f) - spacing) / 2f
        val frameHeight = 0.40f

        val frames = listOf(
            // Column 1, item 1 (starts higher)
            Frame(
                id = "col1_top",
                bounds = NormalizedRect(
                    left = margin,
                    top = margin + 0.04f,
                    right = margin + colWidth,
                    bottom = margin + 0.04f + frameHeight
                )
            ),
            // Column 1, item 2
            Frame(
                id = "col1_bottom",
                bounds = NormalizedRect(
                    left = margin,
                    top = margin + 0.04f + frameHeight + spacing,
                    right = margin + colWidth,
                    bottom = margin + 0.04f + (frameHeight * 2f) + spacing
                )
            ),
            // Column 2, item 1 (staggered down)
            Frame(
                id = "col2_top",
                bounds = NormalizedRect(
                    left = margin + colWidth + spacing,
                    top = margin + 0.12f,
                    right = 1f - margin,
                    bottom = margin + 0.12f + frameHeight
                )
            ),
            // Column 2, item 2
            Frame(
                id = "col2_bottom",
                bounds = NormalizedRect(
                    left = margin + colWidth + spacing,
                    top = margin + 0.12f + frameHeight + spacing,
                    right = 1f - margin,
                    bottom = margin + 0.12f + (frameHeight * 2f) + spacing
                )
            )
        )

        return Project(
            id = UUID.randomUUID().toString(),
            title = "Cascading Staggered",
            frames = frames
        )
    }

    /**
     * Asymmetrical Hero Layout: Large upper-center feature with lower strips.
     */
    fun createAsymmetricalHero(margin: Float = 0.04f, spacing: Float = 0.02f): Project {
        val heroHeight = 0.52f
        val bottomHeight = 0.32f
        val halfWidth = (1f - (margin * 2f) - spacing) / 2f

        val frames = listOf(
            // Hero top frame
            Frame(
                id = "hero",
                bounds = NormalizedRect(
                    left = margin,
                    top = margin + 0.05f,
                    right = 1f - margin,
                    bottom = margin + 0.05f + heroHeight
                )
            ),
            // Bottom left
            Frame(
                id = "bottom_left",
                bounds = NormalizedRect(
                    left = margin,
                    top = margin + 0.05f + heroHeight + spacing,
                    right = margin + halfWidth,
                    bottom = margin + 0.05f + heroHeight + spacing + bottomHeight
                )
            ),
            // Bottom right
            Frame(
                id = "bottom_right",
                bounds = NormalizedRect(
                    left = margin + halfWidth + spacing,
                    top = margin + 0.05f + heroHeight + spacing,
                    right = 1f - margin,
                    bottom = margin + 0.05f + heroHeight + spacing + bottomHeight
                )
            )
        )

        return Project(
            id = UUID.randomUUID().toString(),
            title = "Asymmetrical Hero",
            frames = frames
        )
    }

    /**
     * 3-Strip Vertical Panorama Layout.
     */
    fun createVerticalStrips(margin: Float = 0.04f, spacing: Float = 0.02f): Project {
        val stripWidth = (1f - (margin * 2f) - (spacing * 2f)) / 3f

        val frames = (0 until 3).map { index ->
            val left = margin + index * (stripWidth + spacing)
            Frame(
                id = "strip_$index",
                bounds = NormalizedRect(
                    left = left,
                    top = 0.10f,
                    right = left + stripWidth,
                    bottom = 0.90f
                )
            )
        }

        return Project(
            id = UUID.randomUUID().toString(),
            title = "Vertical Strips",
            frames = frames
        )
    }
}
