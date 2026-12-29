package dev.knoir.toolbox.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.knoir.toolbox.ui.main.CategorySortingOption
import dev.knoir.toolbox.ui.main.CategoryToolSortingOption
import dev.knoir.toolbox.ui.main.MAX_TOOLS_PER_ROW
import dev.knoir.toolbox.ui.main.MIN_TOOLS_PER_ROW
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolCategory
import dev.knoir.toolbox.ui.main.ToolSortOrder
import dev.knoir.toolbox.ui.main.ToolSortingOption
import dev.knoir.toolbox.ui.main.addToolToHomeScreen
import dev.knoir.toolbox.ui.main.coerceToolsPerRow
import dev.knoir.toolbox.ui.theme.Card
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.SegmentedButton
import dev.knoir.toolbox.ui.theme.SingleChoiceSegmentedButtonRow
import dev.knoir.toolbox.ui.theme.currentBackgroundTexture
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import dev.knoir.toolbox.ui.tools.SteppedStopSlider
import dev.knoir.toolbox.ui.tools.ToolboxTopBar

/**
 * Full-screen **Navigation & Tools** sub-page (multi-tool apps only).
 * Automatically adapts to the module's tool count & category count:
 * - Multi-category apps (e.g. Toolbox, Guitarist Studio, Files Pro): offers the `Categories` sort
 *   mode and collapsible category accordions.
 * - Single-category bundles (e.g. Productivity, Math & Measure, Board Games): hides the redundant
 *   `Categories` sort mode and shows a clean flat list of included tools.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsNavigationToolsSubpage(
  config: AppSettingsConfig,
  preferencesRepository: NavigationPreferencesRepository,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  initialCollapsedCategories: Set<ToolCategory> = remember(config) {
    config.availableCategories.toSet()
  },
  onSelectTool: ((Tool) -> Unit)? = null,
) {
  BackHandler { onNavigateBack() }

  val context = LocalContext.current
  val backgroundTexture = currentBackgroundTexture()

  val hiddenTools by preferencesRepository.hiddenToolsFlow.collectAsState()
  val toolSorting by preferencesRepository.toolSortingFlow.collectAsState()
  val toolSortOrder by preferencesRepository.toolSortOrderFlow.collectAsState()
  val categorySorting by preferencesRepository.categorySortingFlow.collectAsState()
  val categoryToolSorting by preferencesRepository.categoryToolSortingFlow.collectAsState()
  val toolUsageCounts by preferencesRepository.toolUsageCountsFlow.collectAsState()
  val toolsPerRow by preferencesRepository.toolsPerRowFlow.collectAsState()

  val configurableTools = remember(config) { config.configurableTools }
  val availableCategories = remember(config) { config.availableCategories }
  val supportsCategories = config.supportsCategorySorting

  val hiddenCount = configurableTools.count { it in hiddenTools }
  val visibleCount = configurableTools.size - hiddenCount
  val totalToolUses = configurableTools.sumOf { toolUsageCounts[it] ?: 0 }

  var collapsedCategories by rememberSaveable { mutableStateOf(initialCollapsedCategories) }

  val sortingOptions = remember(supportsCategories) {
    buildList {
      add(Triple(ToolSortingOption.USER_CHOICE, "Manual", Icons.Default.TouchApp))
      if (supportsCategories) {
        add(Triple(ToolSortingOption.TOOL_CATEGORIES, "Categories", Icons.Default.Category))
      }
      add(Triple(ToolSortingOption.USAGE, "Usage", Icons.AutoMirrored.Filled.TrendingUp))
      add(Triple(ToolSortingOption.ALPHABETICAL, "Alpha", Icons.Default.SortByAlpha))
    }
  }

  val effectiveToolSorting = if (!supportsCategories && toolSorting == ToolSortingOption.TOOL_CATEGORIES) {
    ToolSortingOption.USER_CHOICE
  } else {
    toolSorting
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture)
      .testTag("settings_navigation_tools_subpage"),
  ) {
    ToolboxTopBar(
      title = "Navigation & Tools",
      subtext = buildString {
        append("${configurableTools.size} tools")
        if (supportsCategories) {
          append(" • ${availableCategories.size} categories")
        }
      },
      icon = Icons.Default.Tune,
      onNavigateBack = onNavigateBack,
      backContentDescription = "Back to Settings",
      backButtonTestTag = "action_navigate_back",
      showSettingsAction = false,
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // 1. Default Sorting & Grid Density Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("toolbox_sorting_card"),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Sort,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "Default Sorting",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Text(
            text = "Choose how tools are ordered and paginated in the navigation panel",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth(),
          ) {
            sortingOptions.forEachIndexed { index, (option, label, icon) ->
              SegmentedButton(
                selected = effectiveToolSorting == option,
                onClick = { preferencesRepository.setToolSorting(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = sortingOptions.size),
                icon = {},
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                modifier = Modifier
                  .testTag("sorting_option_${option.name.lowercase()}")
                  .then(
                    if (option == ToolSortingOption.ALPHABETICAL) {
                      Modifier.testTag("sorting_option_alpha")
                    } else {
                      Modifier
                    },
                  ),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    maxLines = 1,
                  )
                }
              }
            }
          }

          AnimatedVisibility(
            visible = supportsCategories && effectiveToolSorting == ToolSortingOption.TOOL_CATEGORIES,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Category order",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                SingleChoiceSegmentedButtonRow(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_sorting_selector"),
                ) {
                  val categoryOptions = listOf(
                    Triple(CategorySortingOption.MANUAL, "Manual", Icons.Default.TouchApp),
                    Triple(CategorySortingOption.ALPHABETICAL, "Alpha", Icons.Default.SortByAlpha),
                    Triple(CategorySortingOption.USAGE, "Usage", Icons.AutoMirrored.Filled.TrendingUp),
                  )

                  categoryOptions.forEachIndexed { index, (option, label, icon) ->
                    SegmentedButton(
                      selected = categorySorting == option,
                      onClick = { preferencesRepository.setCategorySorting(option) },
                      shape = SegmentedButtonDefaults.itemShape(index = index, count = categoryOptions.size),
                      icon = {},
                      contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                      modifier = Modifier
                        .testTag("category_sorting_${option.name.lowercase()}")
                        .then(
                          if (option == CategorySortingOption.ALPHABETICAL) {
                            Modifier.testTag("category_sorting_alpha")
                          } else {
                            Modifier
                          },
                        ),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        Icon(
                          imageVector = icon,
                          contentDescription = null,
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = label,
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }

                Text(
                  text = when (categorySorting) {
                    CategorySortingOption.MANUAL -> "Categories appear in standard predefined order."
                    CategorySortingOption.ALPHABETICAL -> "Categories appear alphabetically from A to Z."
                    CategorySortingOption.USAGE -> "Categories appear with your most frequently used categories first."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Tools within categories",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                SingleChoiceSegmentedButtonRow(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_tool_sorting_selector"),
                ) {
                  val toolOptions = listOf(
                    Triple(CategoryToolSortingOption.MANUAL, "Manual", Icons.Default.TouchApp),
                    Triple(CategoryToolSortingOption.ALPHABETICAL, "Alpha", Icons.Default.SortByAlpha),
                    Triple(CategoryToolSortingOption.USAGE, "Usage", Icons.AutoMirrored.Filled.TrendingUp),
                  )

                  toolOptions.forEachIndexed { index, (option, label, icon) ->
                    SegmentedButton(
                      selected = categoryToolSorting == option,
                      onClick = { preferencesRepository.setCategoryToolSorting(option) },
                      shape = SegmentedButtonDefaults.itemShape(index = index, count = toolOptions.size),
                      icon = {},
                      contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                      modifier = Modifier
                        .testTag("category_tool_sorting_${option.name.lowercase()}")
                        .then(
                          if (option == CategoryToolSortingOption.ALPHABETICAL) {
                            Modifier.testTag("category_tool_sorting_alpha")
                          } else {
                            Modifier
                          },
                        ),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        Icon(
                          imageVector = icon,
                          contentDescription = null,
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = label,
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }

                Text(
                  text = when (categoryToolSorting) {
                    CategoryToolSortingOption.MANUAL -> "Tools within each category appear in manual order. Touch and hold a tool to drag and drop it within its category."
                    CategoryToolSortingOption.ALPHABETICAL -> "Tools within each category appear alphabetically from A to Z."
                    CategoryToolSortingOption.USAGE -> "Tools within each category appear with your most used tools first."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          AnimatedVisibility(
            visible = effectiveToolSorting == ToolSortingOption.ALPHABETICAL,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("alphabetical_sort_order_selector"),
              ) {
                val sortOrders = listOf(
                  Triple(ToolSortOrder.ASCENDING, "Ascending", Icons.Default.ArrowUpward),
                  Triple(ToolSortOrder.DESCENDING, "Descending", Icons.Default.ArrowDownward),
                )

                sortOrders.forEachIndexed { index, (order, label, icon) ->
                  SegmentedButton(
                    selected = toolSortOrder == order,
                    onClick = { preferencesRepository.setToolSortOrder(order) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = sortOrders.size),
                    icon = {},
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sort_order_${order.name.lowercase()}"),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        maxLines = 1,
                      )
                    }
                  }
                }
              }

              Text(
                text = if (toolSortOrder == ToolSortOrder.ASCENDING) {
                  "Tools will appear alphabetically from A to Z."
                } else {
                  "Tools will appear reverse alphabetically from Z to A."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          if (effectiveToolSorting == ToolSortingOption.USAGE) {
            Text(
              text = "Tools will appear with your most frequently used tools first.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.GridView,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "Tools per row",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Text(
              text = "$toolsPerRow",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("settings_tools_per_row_count"),
            )
          }

          Text(
            text = if (supportsCategories && effectiveToolSorting == ToolSortingOption.TOOL_CATEGORIES) {
              "Small categories will share a single row when their combined tool count fits within this setting."
            } else {
              "Number of tool icons displayed per row in the navigation panel."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          SteppedStopSlider(
            value = coerceToolsPerRow(toolsPerRow),
            minValue = MIN_TOOLS_PER_ROW,
            maxValue = MAX_TOOLS_PER_ROW,
            onValueChange = { newValue ->
              preferencesRepository.setToolsPerRow(coerceToolsPerRow(newValue))
            },
            modifier = Modifier.testTag("settings_tools_per_row_slider"),
          )
        }
      }

      // 2. Tool Visibility & Home Shortcuts Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tool_settings_card")
          .testTag("tool_visibility_card"),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Tune,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Tools & Shortcuts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (hiddenCount == 0) {
                  "All $visibleCount tools visible • Pin to Home screen"
                } else {
                  "$hiddenCount hidden • $visibleCount visible • Pin to Home screen"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Text(
            text = "Manage tool visibility in navigation and add standalone shortcuts to your Home screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          if (supportsCategories) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              availableCategories.forEach { category ->
                val categoryTools = remember(config, category) {
                  configurableTools.filter { it.category == category }.sortedBy { it.title }
                }
                val categoryHiddenCount = categoryTools.count { it in hiddenTools }
                val isCatCollapsed = category in collapsedCategories
                val catRotationAngle by animateFloatAsState(
                  targetValue = if (isCatCollapsed) 0f else 180f,
                  label = "category_${category.name}_chevron",
                )

                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                      .clickable {
                        collapsedCategories = if (isCatCollapsed) {
                          collapsedCategories - category
                        } else {
                          collapsedCategories + category
                        }
                      }
                      .padding(horizontal = 12.dp, vertical = 8.dp)
                      .testTag("category_header_${category.name.lowercase()}")
                      .testTag("tool_settings_category_${category.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.testTag("category_tool_count_${category.name.lowercase()}"),
                      ) {
                        Text(
                          text = "${categoryTools.size}",
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                      Surface(
                        shape = CircleShape,
                        color = if (categoryHiddenCount > 0) {
                          MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                          MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (categoryHiddenCount > 0) {
                          MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                          MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("category_hidden_count_${category.name.lowercase()}"),
                      ) {
                        Text(
                          text = "$categoryHiddenCount hidden",
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }

                    Icon(
                      imageVector = Icons.Default.ExpandMore,
                      contentDescription = if (isCatCollapsed) "Expand ${category.title}" else "Collapse ${category.title}",
                      modifier = Modifier
                        .size(20.dp)
                        .rotate(catRotationAngle),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }

                  AnimatedVisibility(
                    visible = !isCatCollapsed,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 2.dp, bottom = 6.dp),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      categoryTools.forEach { tool ->
                        ToolVisibilityRow(
                          tool = tool,
                          isVisible = tool !in hiddenTools,
                          usageCount = toolUsageCounts[tool] ?: 0,
                          onToggleVisibility = {
                            val updated = if (tool !in hiddenTools) hiddenTools + tool else hiddenTools - tool
                            preferencesRepository.setHiddenTools(updated)
                          },
                          onSelectTool = onSelectTool,
                          onAddToHome = { addToolToHomeScreen(context, tool) },
                        )
                      }
                    }
                  }
                }
              }
            }
          } else {
            // Single-category bundle: clean flat list without redundant category accordions
            val sortedTools = remember(configurableTools) { configurableTools.sortedBy { it.title } }
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("flat_tool_visibility_list"),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              sortedTools.forEach { tool ->
                ToolVisibilityRow(
                  tool = tool,
                  isVisible = tool !in hiddenTools,
                  usageCount = toolUsageCounts[tool] ?: 0,
                  onToggleVisibility = {
                    val updated = if (tool !in hiddenTools) hiddenTools + tool else hiddenTools - tool
                    preferencesRepository.setHiddenTools(updated)
                  },
                  onSelectTool = onSelectTool,
                  onAddToHome = { addToolToHomeScreen(context, tool) },
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Total tool uses: $totalToolUses",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("tool_settings_total_uses_text"),
            )

            OutlinedButton(
              onClick = { preferencesRepository.resetToolUsage() },
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier
                .testTag("tool_settings_reset_stats_button")
                .testTag("reset_tool_usage_button"),
            ) {
              Icon(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Reset Stats",
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun ToolVisibilityRow(
  tool: Tool,
  isVisible: Boolean,
  usageCount: Int,
  onToggleVisibility: () -> Unit,
  onSelectTool: ((Tool) -> Unit)?,
  onAddToHome: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .padding(vertical = 2.dp, horizontal = 2.dp)
      .testTag("tool_visibility_row_${tool.name}")
      .testTag("tool_settings_row_${tool.name}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    val eyeColor by animateColorAsState(
      targetValue = if (isVisible) {
        MaterialTheme.colorScheme.primary
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
      },
      animationSpec = tween(200),
      label = "eye_color_${tool.name}",
    )

    IconButton(
      onClick = onToggleVisibility,
      modifier = Modifier
        .testTag("tool_visibility_checkbox_${tool.name}")
        .testTag("tool_settings_checkbox_${tool.name}")
        .testTag("tool_visibility_eye_${tool.name}"),
    ) {
      AnimatedContent(
        targetState = isVisible,
        transitionSpec = {
          (expandVertically(
            animationSpec = tween(220, easing = FastOutSlowInEasing),
            expandFrom = Alignment.CenterVertically,
          ) + fadeIn(animationSpec = tween(220)) + scaleIn(
            initialScale = 0.8f,
            animationSpec = tween(220),
          )).togetherWith(
            shrinkVertically(
              animationSpec = tween(180, easing = FastOutSlowInEasing),
              shrinkTowards = Alignment.CenterVertically,
            ) + fadeOut(animationSpec = tween(180)) + scaleOut(
              targetScale = 0.8f,
              animationSpec = tween(180),
            ),
          )
        },
        label = "eye_toggle_${tool.name}",
      ) { visible ->
        Icon(
          imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
          contentDescription = if (visible) {
            "Hide ${tool.title} from navigation"
          } else {
            "Show ${tool.title} in navigation"
          },
          tint = eyeColor,
          modifier = Modifier.size(24.dp),
        )
      }
    }

    Surface(
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .clickable { onSelectTool?.invoke(tool) }
        .testTag("tool_settings_icon_${tool.name}"),
      shape = CircleShape,
      color = if (isVisible) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.surfaceVariant
      },
      contentColor = if (isVisible) {
        MaterialTheme.colorScheme.onPrimaryContainer
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant
      },
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = tool.icon,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .clip(RoundedCornerShape(8.dp))
        .clickable { onSelectTool?.invoke(tool) }
        .padding(vertical = 6.dp, horizontal = 4.dp)
        .testTag("tool_settings_text_${tool.name}"),
    ) {
      Text(
        text = tool.title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (isVisible) FontWeight.Medium else FontWeight.Normal,
        color = if (isVisible) {
          MaterialTheme.colorScheme.onSurface
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        },
      )
    }

    if (usageCount > 0) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      ) {
        Text(
          text = "$usageCount ${if (usageCount == 1) "use" else "uses"}",
          style = MaterialTheme.typography.labelSmall,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    }

    IconButton(
      onClick = onAddToHome,
      modifier = Modifier.testTag("add_to_home_${tool.name}"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
        contentDescription = "Add ${tool.title} to Home screen",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

/**
 * Formats the concise summary line shown on the **Navigation & Tools** hub row.
 */
internal fun buildNavigationToolsHubSummary(
  config: AppSettingsConfig,
  toolSorting: ToolSortingOption,
  toolSortOrder: ToolSortOrder,
  categorySorting: CategorySortingOption,
  toolsPerRow: Int,
): String {
  val effectiveSorting = if (!config.supportsCategorySorting && toolSorting == ToolSortingOption.TOOL_CATEGORIES) {
    ToolSortingOption.USER_CHOICE
  } else {
    toolSorting
  }
  val sortModeLabel = when (effectiveSorting) {
    ToolSortingOption.USER_CHOICE -> "Manual"
    ToolSortingOption.TOOL_CATEGORIES -> {
      val catOrder = when (categorySorting) {
        CategorySortingOption.MANUAL -> "Manual"
        CategorySortingOption.ALPHABETICAL -> "Alpha"
        CategorySortingOption.USAGE -> "Usage"
      }
      "Categories ($catOrder)"
    }
    ToolSortingOption.USAGE -> "Usage"
    ToolSortingOption.ALPHABETICAL -> {
      val dir = if (toolSortOrder == ToolSortOrder.ASCENDING) "A–Z" else "Z–A"
      "Alpha ($dir)"
    }
  }
  return "$sortModeLabel • $toolsPerRow per row"
}
