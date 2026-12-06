package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.HistoricalExperience
import com.example.domain.OptimizationGoal
import com.example.domain.RecommendationCategory
import com.example.domain.ScheduleRecommendation
import com.example.domain.TimetableFormatters
import com.example.ui.theme.BentoLavender
import com.example.ui.theme.BentoLavenderInk
import com.example.ui.theme.BentoLime
import com.example.ui.theme.BentoLimeInk
import com.example.ui.theme.BentoPink
import com.example.ui.theme.BentoPinkInk
import com.example.ui.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    uiState: MainUiState,
    onRefreshRecommendations: () -> Unit,
    onApplyRecommendation: (ScheduleRecommendation) -> Unit,
    onDismissRecommendation: (String) -> Unit,
    onPrepareNewSemester: (sourceId: String, targetId: String, goal: OptimizationGoal) -> Unit,
    onNavigateToTimetable: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.selectedSemester?.id, uiState.activeFaculty?.id) {
        if (uiState.aiResult == null && !uiState.isGeneratingAi) {
            onRefreshRecommendations()
        }
    }

    val semestersWithHistory = remember(uiState.semesters) {
        uiState.semesters.filter { it.id != "sem_2027_sp" }.ifEmpty { uiState.semesters }
    }
    val draftTargetDefault = remember(uiState.semesters) {
        uiState.semesters.firstOrNull { it.status == "DRAFT" }?.id
            ?: uiState.semesters.firstOrNull()?.id
            ?: "sem_2027_sp"
    }

    var selectedSourceId by remember(semestersWithHistory) {
        mutableStateOf(
            semestersWithHistory.firstOrNull { it.status == "HISTORICAL" }?.id
                ?: semestersWithHistory.firstOrNull()?.id
                ?: "sem_2026_sp"
        )
    }
    var selectedTargetId by remember(draftTargetDefault) { mutableStateOf(draftTargetDefault) }
    var selectedGoal by remember { mutableStateOf(OptimizationGoal.BALANCE_WORKLOAD) }

    // Progressive disclosure toggles — keep long copy hidden until tapped
    var showPreparer by rememberSaveable { mutableStateOf(false) }
    var showSummary by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var expandedRecId by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedExpId by rememberSaveable { mutableStateOf<String?>(null) }

    val recs = uiState.aiResult?.recommendations.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Asymmetric 3-Card Bento Grid directly mirroring the AI Buddy template
        item(key = "advisor_bento_grid") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tall left Electric Lime card: Prepare Next Term
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .height(172.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(role = Role.Button) { showPreparer = !showPreparer }
                        .testTag("toggle_preparer_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = BentoLime
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(BentoLimeInk.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoFixHigh,
                                    contentDescription = null,
                                    tint = BentoLimeInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Icon(
                                imageVector = if (showPreparer) Icons.Filled.ExpandLess else Icons.Filled.NorthEast,
                                contentDescription = "Toggle semester preparer",
                                tint = BentoLimeInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Prepare\nTerm",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                lineHeight = 28.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = BentoLimeInk
                        )
                    }
                }

                // Right column: Lavender (Refresh AI) + Pink (Summary)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                enabled = !uiState.isGeneratingAi,
                                role = Role.Button,
                                onClick = onRefreshRecommendations
                            )
                            .testTag("refresh_ai_button"),
                        shape = RoundedCornerShape(22.dp),
                        color = BentoLavender
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(BentoLavenderInk.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (uiState.isGeneratingAi) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = BentoLavenderInk
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "Refresh recommendations",
                                            tint = BentoLavenderInk,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Filled.NorthEast,
                                    contentDescription = null,
                                    tint = BentoLavenderInk,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (uiState.isGeneratingAi) "Scanning…" else "Refresh AI",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BentoLavenderInk,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(role = Role.Button) { showSummary = !showSummary }
                            .testTag("toggle_summary_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = BentoPink
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(BentoPinkInk.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = BentoPinkInk,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (showSummary) Icons.Filled.ExpandLess else Icons.Filled.NorthEast,
                                    contentDescription = "Toggle AI summary",
                                    tint = BentoPinkInk,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "AI Brief",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BentoPinkInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Hidden AI Summary & Notice — revealed when user taps "AI Brief"
        item(key = "collapsible_summary") {
            AnimatedVisibility(
                visible = showSummary,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = uiState.aiResult?.executiveSummary
                                ?: "Tap Refresh AI to analyze your schedule.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val notice = uiState.aiResult?.noticeMessage
                        if (!notice.isNullOrBlank()) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Hidden New Semester Preparer — revealed when user taps "Prepare Term"
        item(key = "collapsible_preparer") {
            AnimatedVisibility(
                visible = showPreparer,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, BentoLime.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("From", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            semestersWithHistory.forEach { sem ->
                                FilterChip(
                                    selected = selectedSourceId == sem.id,
                                    onClick = { selectedSourceId = sem.id },
                                    label = { Text(sem.name) }
                                )
                            }
                        }

                        Text("To", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.semesters.filter { it.status != "HISTORICAL" }.forEach { sem ->
                                FilterChip(
                                    selected = selectedTargetId == sem.id,
                                    onClick = { selectedTargetId = sem.id },
                                    label = { Text(sem.name) }
                                )
                            }
                        }

                        Text("Priority", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OptimizationGoal.entries.forEach { goal ->
                                FilterChip(
                                    selected = selectedGoal == goal,
                                    onClick = { selectedGoal = goal },
                                    label = { Text(goal.label) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onPrepareNewSemester(selectedSourceId, selectedTargetId, selectedGoal)
                                showPreparer = false
                                onNavigateToTimetable()
                            },
                            enabled = !uiState.isPreparingSemester && selectedSourceId != selectedTargetId,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BentoLime,
                                contentColor = BentoLimeInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("prepare_semester_button")
                        ) {
                            if (uiState.isPreparingSemester) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = BentoLimeInk
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.action_prepare_semester),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Suggestions list — single-line pill rows, tap to expand rationale & actions
        item(key = "recs_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Suggestions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${recs.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (recs.isNotEmpty()) {
            items(recs, key = { it.id }) { rec ->
                val isOpen = expandedRecId == rec.id
                ExpandableRecommendationRow(
                    recommendation = rec,
                    isExpanded = isOpen,
                    onToggleExpand = { expandedRecId = if (isOpen) null else rec.id },
                    onApply = { onApplyRecommendation(rec) },
                    onDismiss = { onDismissRecommendation(rec.id) }
                )
            }
        } else if (!uiState.isGeneratingAi) {
            item(key = "no_recs") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(BentoLime),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = BentoLimeInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Schedule looks balanced",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Past Terms — collapsed by default, tap header to reveal
        if (uiState.historicalExperiences.isNotEmpty()) {
            item(key = "history_toggle") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { showHistory = !showHistory }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "History (${uiState.historicalExperiences.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (showHistory) "Hide" else "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showHistory) {
                items(uiState.historicalExperiences, key = { it.id }) { exp ->
                    val isOpen = expandedExpId == exp.id
                    ExpandableHistoryRow(
                        experience = exp,
                        isExpanded = isOpen,
                        onToggle = { expandedExpId = if (isOpen) null else exp.id }
                    )
                }
            }
        }

        item(key = "insights_bottom_spacer") { Spacer(modifier = Modifier.height(104.dp)) }
    }
}

@Composable
private fun ExpandableRecommendationRow(
    recommendation: ScheduleRecommendation,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val (badgeBg, badgeInk) = when (recommendation.category) {
        RecommendationCategory.CONFLICT_RESOLUTION -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        RecommendationCategory.HISTORICAL_OPTIMIZATION -> BentoLime to BentoLimeInk
        RecommendationCategory.WORKLOAD_BALANCE -> BentoLavender to BentoLavenderInk
        RecommendationCategory.ROOM_FIT -> BentoPink to BentoPinkInk
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onToggleExpand),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = badgeInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recommendation.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = if (isExpanded) 3 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${recommendation.impactBadge} · ${recommendation.confidencePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(start = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = recommendation.rationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = recommendation.historicalPrecedent,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("dismiss_rec_${recommendation.id}")
                        ) {
                            Text("Dismiss")
                        }
                        Button(
                            onClick = onApply,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BentoLime,
                                contentColor = BentoLimeInk
                            ),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("apply_rec_${recommendation.id}")
                        ) {
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableHistoryRow(
    experience: HistoricalExperience,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onToggle),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${experience.courseCode} · ${experience.semesterName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = BentoLime,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${experience.satisfactionScore}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${TimetableFormatters.formatSlotLabel(experience.dayOfWeek, experience.startMinuteOfDay)} · ${experience.roomCode} (${experience.attendanceRate}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = experience.lessonLearnedNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
