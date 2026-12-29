package dev.knoir.toolbox.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class OctagonCardShapeTest {

  @Test
  fun createOctagonCardVertices_producesEightClockwiseVerticesWithRequestedChamfer() {
    val vertices = createOctagonCardVertices(size = Size(200f, 100f), topStartPx = 14f)
    assertEquals(8, vertices.size)
    // Top edge
    assertEquals(14f, vertices[0].x, 0.01f)
    assertEquals(0f, vertices[0].y, 0.01f)
    assertEquals(186f, vertices[1].x, 0.01f)
    assertEquals(0f, vertices[1].y, 0.01f)
    // Right edge
    assertEquals(200f, vertices[2].x, 0.01f)
    assertEquals(14f, vertices[2].y, 0.01f)
    assertEquals(200f, vertices[3].x, 0.01f)
    assertEquals(86f, vertices[3].y, 0.01f)
    // Bottom edge
    assertEquals(186f, vertices[4].x, 0.01f)
    assertEquals(100f, vertices[4].y, 0.01f)
    assertEquals(14f, vertices[5].x, 0.01f)
    assertEquals(100f, vertices[5].y, 0.01f)
    // Left edge
    assertEquals(0f, vertices[6].x, 0.01f)
    assertEquals(86f, vertices[6].y, 0.01f)
    assertEquals(0f, vertices[7].x, 0.01f)
    assertEquals(14f, vertices[7].y, 0.01f)
  }

  @Test
  fun createOctagonCardVertices_clampsChamferToRegularOctagonRatioOnShortCards() {
    // 40px tall card with 28px requested chamfer should clamp to ~11.72px so vertical edges remain
    val vertices = createOctagonCardVertices(size = Size(200f, 40f), topStartPx = 28f)
    val expectedMax = 40f * 0.29289322f
    assertEquals(expectedMax, vertices[0].x, 0.01f)
    assertTrue(vertices[3].y > vertices[2].y + 15f)
  }

  @Test
  fun resolveCardShape_returnsOriginalShapeWhenHexagonifyDisabled() {
    val rounded = RoundedCornerShape(14.dp)
    assertSame(rounded, resolveCardShape(rounded, hexagonEnabled = false))
  }

  @Test
  fun resolveCardShape_convertsRoundedCornerShapeToOctagonCardShapeWhenHexagonifyEnabled() {
    val rounded = RoundedCornerShape(14.dp)
    val resolved = resolveCardShape(rounded, hexagonEnabled = true)
    assertTrue(resolved is OctagonCardShape)
    val octagon = resolved as OctagonCardShape
    assertEquals(rounded.topStart, octagon.topStart)
    assertEquals(rounded.topEnd, octagon.topEnd)
    assertEquals(rounded.bottomEnd, octagon.bottomEnd)
    assertEquals(rounded.bottomStart, octagon.bottomStart)
    assertEquals(OctagonCardShape(14.dp), octagon)
    assertEquals(Outline.Rectangle(androidx.compose.ui.geometry.Rect.Zero), octagon.createOutline(Size.Zero, LayoutDirection.Ltr, Density(1f)))
  }

  @Test
  fun resolveCardShape_preservesNonCardShapesWhenHexagonifyEnabled() {
    assertSame(RectangleShape, resolveCardShape(RectangleShape, hexagonEnabled = true))
    assertSame(HexagonShape, resolveCardShape(HexagonShape, hexagonEnabled = true))
    assertSame(HorizontalHexagonShape, resolveCardShape(HorizontalHexagonShape, hexagonEnabled = true))
    assertSame(CircleShape, resolveCardShape(CircleShape, hexagonEnabled = true))
    assertSame(
      androidx.compose.foundation.shape.CircleShape,
      resolveCardShape(androidx.compose.foundation.shape.CircleShape, hexagonEnabled = true),
    )
  }

  @Test
  fun widgetOctagonChamfer_matchesRegularOctagonCapAndRequestedRadius() {
    assertEquals(
      32f,
      dev.knoir.toolbox.ui.tools.ToolboxWidgetKit.computeOctagonChamferPx(400f, 200f, 32f),
      0.01f,
    )
    assertEquals(
      100f * dev.knoir.toolbox.ui.tools.ToolboxWidgetKit.OCTAGON_MAX_CHAMFER_RATIO,
      dev.knoir.toolbox.ui.tools.ToolboxWidgetKit.computeOctagonChamferPx(400f, 100f, 48f),
      0.01f,
    )
    assertEquals(
      0f,
      dev.knoir.toolbox.ui.tools.ToolboxWidgetKit.computeOctagonChamferPx(400f, 100f, -10f),
      0.01f,
    )
  }
}
