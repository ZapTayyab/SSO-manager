package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CourseSession
import com.example.domain.ScheduleConflict
import com.example.domain.SessionType
import com.example.domain.TimetableFormatters
import com.example.ui.theme.BentoLavender
import com.example.ui.theme.BentoLavenderInk
import com.example.ui.theme.BentoLime
import com.example.ui.theme.BentoLimeInk
import com.example.ui.theme.BentoPink
import com.example.ui.theme.BentoPinkInk
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.TimetableViewMode
import java.util.Locale

@Composable
fun TimetableScreen(
    uiState: MainUiState,
    onSelectSemester: (String) -> Unit,
    onViewModeChange: (TimetableViewMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAutoResolveClick: () -> Unit,
    onSessionClick: (CourseSession) -> Unit,
    onToggleLock: (CourseSession) -> Unit,
    onAddManualClick: () -> Unit,
    onNavigateToAdvisor: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.activeFaculty == null) return
    val workload = uiState.workloadSummary

    var showSemesterPicker by rememberSaveable { mutableStateOf(false) }
    var showSearchBar by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotBlank()) }
    var showConflictsDrawer by rememberSaveable { mutableStateOf(false) }
    var expandedSessionId by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredSessions by remember(uiState.sessions, uiState.searchQuery) {
        derivedStateOf {
            val q = uiState.searchQuery.trim()
            if (q.isBlank()) uiState.sessions
            else uiState.sessions.filter {
                it.courseCode.contains(q, ignoreCase = true) ||
                    it.courseTitle.contains(q, ignoreCase = true) ||
                    it.roomCode.contains(q, ignoreCase = true) ||
                    it.building.contains(q, ignoreCase = true)
            }
        }
    }

    val conflictingSessionIds = remember(uiState.conflicts) {
        uiState.conflicts.flatMap { listOfNotNull(it.primarySessionId, it.secondarySessionId) }.toSet()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal control bar: Term pill (tap to expand picker) + Search icon + View toggle
        item(key = "compact_toolbar") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { showSemesterPicker = !showSemesterPicker }
                            .testTag("semester_picker_toggle"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = uiState.selectedSemester?.name ?: "Term",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = if (showSemesterPicker) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Switch semester",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Collapsible Search trigger
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    if (showSearchBar && uiState.searchQuery.isNotEmpty()) {
                                        onSearchQueryChange("")
                                    }
                                    showSearchBar = !showSearchBar
                                }
                                .testTag("toggle_search_button"),
                            shape = CircleShape,
                            color = if (showSearchBar || uiState.searchQuery.isNotBlank()) {
                                BentoLime
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (showSearchBar || uiState.searchQuery.isNotBlank()) BentoLime
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
                                    contentDescription = if (showSearchBar) "Close search" else "Search classes",
                                    tint = if (showSearchBar || uiState.searchQuery.isNotBlank()) {
                                        BentoLimeInk
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Compact Grid / Agenda segmented capsule
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                ViewModePillIcon(
                                    selected = uiState.viewMode == TimetableViewMode.WEEK_GRID,
                                    icon = Icons.Filled.CalendarViewWeek,
                                    contentDescription = "Week Grid View",
                                    onClick = { onViewModeChange(TimetableViewMode.WEEK_GRID) },
                                    tag = "view_mode_grid"
                                )
                                ViewModePillIcon(
                                    selected = uiState.viewMode == TimetableViewMode.AGENDA_LIST,
                                    icon = Icons.Filled.ViewAgenda,
                                    contentDescription = "Agenda List View",
                                    onClick = { onViewModeChange(TimetableViewMode.AGENDA_LIST) },
                                    tag = "view_mode_agenda"
                                )
                            }
                        }
                    }
                }

                // Hidden semester selector strip — revealed on tap
                AnimatedVisibility(
                    visible = showSemesterPicker,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    SemesterSelectorStrip(
                        semesters = uiState.semesters,
                        selectedSemesterId = uiState.selectedSemester?.id,
                        onSelectSemester = { id ->
                            onSelectSemester(id)
                            showSemesterPicker = false
                        }
                    )
                }

                // Hidden search field — revealed on tap
                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Course or room…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timetable_search_input")
                    )
                }
            }
        }

        // Neo-editorial Bento KPI strip (mirrors AI Buddy Lime / Lavender / Pink cards, zero clutter)
        if (uiState.sessions.isNotEmpty() && workload != null) {
            item(key = "bento_kpi_strip") {
                val hasConflicts = uiState.conflicts.isNotEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoMiniMetricCard(
                        value = if (hasConflicts) "${uiState.conflicts.size}" else "${String.format(Locale.US, "%.0f", workload.totalWeeklyHours)}h",
                        label = if (hasConflicts) "Clashes" else "Weekly",
                        icon = if (hasConflicts) Icons.Filled.Warning else Icons.Filled.Schedule,
                        containerColor = if (hasConflicts) MaterialTheme.colorScheme.errorContainer else BentoLime,
                        contentColor = if (hasConflicts) MaterialTheme.colorScheme.onErrorContainer else BentoLimeInk,
                        showArrow = hasConflicts,
                        onClick = if (hasConflicts) {
                            { showConflictsDrawer = !showConflictsDrawer }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_primary_card")
                    )
                    BentoMiniMetricCard(
                        value = "${uiState.sessions.size}",
                        label = "Classes",
                        icon = Icons.Filled.School,
                        containerColor = BentoLavender,
                        contentColor = BentoLavenderInk,
                        modifier = Modifier.weight(1f)
                    )
                    BentoMiniMetricCard(
                        value = "${workload.balanceScore}%",
                        label = "Balance",
                        icon = Icons.Filled.Balance,
                        containerColor = BentoPink,
                        contentColor = BentoPinkInk,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Expandable Conflict Drawer — hidden until user taps Clashes card
            if (uiState.conflicts.isNotEmpty()) {
                item(key = "collapsible_conflicts") {
                    AnimatedVisibility(
                        visible = showConflictsDrawer,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        CollapsibleConflictDrawer(
                            conflicts = uiState.conflicts,
                            sessions = uiState.sessions,
                            onAutoResolveClick = {
                                onAutoResolveClick()
                                showConflictsDrawer = false
                            },
                            onSessionClick = onSessionClick
                        )
                    }
                }
            }
        }

        if (filteredSessions.isEmpty()) {
            item(key = "empty_state") {
                EmptyScheduleStateCard(
                    onPrepareSemesterClick = onNavigateToAdvisor,
                    onAddManualClick = onAddManualClick
                )
            }
        } else if (uiState.viewMode == TimetableViewMode.WEEK_GRID) {
            item(key = "week_grid") {
                WeeklyTimetableGrid(
                    sessions = filteredSessions,
                    conflictingIds = conflictingSessionIds,
                    onSessionClick = onSessionClick
                )
            }
        } else {
            val grouped = filteredSessions.groupBy { it.dayOfWeek }.toSortedMap()
            grouped.forEach { (day, daySessions) ->
                item(key = "header_$day") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TimetableFormatters.dayFull(day),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${daySessions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(daySessions, key = { it.id }) { session ->
                    val isExpanded = expandedSessionId == session.id
                    ExpandableAgendaRow(
                        session = session,
                        hasConflict = session.id in conflictingSessionIds,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedSessionId = if (isExpanded) null else session.id
                        },
                        onEditClick = { onSessionClick(session) },
                        onToggleLock = { onToggleLock(session) }
                    )
                }
            }
        }

        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(104.dp)) }
    }
}

@Composable
private fun ViewModePillIcon(
    selected: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(tag),
        shape = CircleShape,
        color = if (selected) BentoLime else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) BentoLimeInk else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun BentoMiniMetricCard(
    value: String,
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    showArrow: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(22.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        .background(contentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
                if (showArrow) {
                    Icon(
                        imageVector = Icons.Filled.NorthEast,
                        contentDescription = "Inspect",
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(letterSpacing = (-0.5).sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CollapsibleConflictDrawer(
    conflicts: List<ScheduleConflict>,
    sessions: List<CourseSession>,
    onAutoResolveClick: () -> Unit,
    onSessionClick: (CourseSession) -> Unit
) {
    var expandedConflictIndex by remember { mutableStateOf<Int?>(null) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${conflicts.size} Active Clash${if (conflicts.size == 1) "" else "es"}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Button(
                    onClick = onAutoResolveClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoLime,
                        contentColor = BentoLimeInk
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("auto_resolve_conflicts_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Auto-Fix",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            conflicts.forEachIndexed { idx, conflict ->
                val isOpen = expandedConflictIndex == idx
                val target = sessions.firstOrNull { it.id == conflict.primarySessionId }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { expandedConflictIndex = if (isOpen) null else idx }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = conflict.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = isOpen) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = conflict.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (conflict.suggestedDayOfWeek != null && conflict.suggestedStartMinute != null) {
                                    Text(
                                        text = "Try ${TimetableFormatters.formatSlotLabel(conflict.suggestedDayOfWeek, conflict.suggestedStartMinute)} · ${conflict.suggestedRoomCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (target != null) {
                                    OutlinedButton(
                                        onClick = { onSessionClick(target) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Edit ${target.courseCode}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyTimetableGrid(
    sessions: List<CourseSession>,
    conflictingIds: Set<String>,
    onSessionClick: (CourseSession) -> Unit
) {
    val startHour = 8
    val endHour = 18
    val hourHeight = 60.dp
    val totalHeight = hourHeight * (endHour - startHour)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(24.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            val availableWidth = maxWidth
            val timeColumnWidth = 44.dp
            val dayColumnWidth: Dp = ((availableWidth - timeColumnWidth) / 5f).coerceAtLeast(96.dp)
            val horizontalScroll = rememberScrollState()

            Column {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.width(timeColumnWidth))
                    Row(modifier = Modifier.horizontalScroll(horizontalScroll)) {
                        (1..5).forEach { day ->
                            val count = sessions.count { it.dayOfWeek == day }
                            Column(
                                modifier = Modifier
                                    .width(dayColumnWidth)
                                    .padding(bottom = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = TimetableFormatters.dayShort(day),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 3.dp)
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(BentoLime)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(450.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(modifier = Modifier.width(timeColumnWidth)) {
                        (startHour until endHour).forEach { hr ->
                            Box(
                                modifier = Modifier
                                    .height(hourHeight)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopStart
                            ) {
                                Text(
                                    text = TimetableFormatters.formatHourShort(hr),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .height(totalHeight)
                            .horizontalScroll(horizontalScroll)
                    ) {
                        (1..5).forEach { day ->
                            val daySessions = sessions.filter { it.dayOfWeek == day }
                            Box(
                                modifier = Modifier
                                    .width(dayColumnWidth)
                                    .height(totalHeight)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Column {
                                    (startHour until endHour).forEach { _ ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(hourHeight)
                                                .border(
                                                    width = 0.5.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                                )
                                        )
                                    }
                                }

                                daySessions.forEach { session ->
                                    val offsetHours = ((session.startMinuteOfDay - startHour * 60) / 60f).coerceAtLeast(0f)
                                    val durationHours = (session.durationMinutes / 60f).coerceAtLeast(0.75f)
                                    val topOffset = hourHeight * offsetHours
                                    val blockHeight = (hourHeight * durationHours).coerceAtLeast(48.dp)
                                    val type = SessionType.fromString(session.sessionType)
                                    val (bentoBg, bentoInk) = bentoColorsForType(type)
                                    val isConflict = session.id in conflictingIds

                                    Surface(
                                        modifier = Modifier
                                            .offset(y = topOffset)
                                            .padding(horizontal = 3.dp, vertical = 1.5.dp)
                                            .fillMaxWidth()
                                            .height(blockHeight)
                                            .testTag("grid_session_${session.id}")
                                            .clickable { onSessionClick(session) },
                                        color = if (isConflict) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            bentoBg
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = if (isConflict) {
                                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
                                        } else null
                                    ) {
                                        val ink = if (isConflict) MaterialTheme.colorScheme.onErrorContainer else bentoInk
                                        Column(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = session.courseCode,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ink,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1
                                                )
                                                if (isConflict) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Warning,
                                                        contentDescription = "Conflict",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                } else if (session.isLocked) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Lock,
                                                        contentDescription = "Locked",
                                                        tint = ink.copy(alpha = 0.75f),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = session.roomCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ink.copy(alpha = 0.82f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact AI Buddy history-style row: shows only icon badge, course code, and start time at rest.
 * Tapping reveals full title, building, student count, lock toggle, and Edit button.
 */
@Composable
private fun ExpandableAgendaRow(
    session: CourseSession,
    hasConflict: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditClick: () -> Unit,
    onToggleLock: () -> Unit
) {
    val type = SessionType.fromString(session.sessionType)
    val (badgeBg, badgeInk) = if (hasConflict) {
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    } else {
        bentoColorsForType(type)
    }
    val typeIcon = when (type) {
        SessionType.LECTURE -> Icons.Filled.School
        SessionType.LAB -> Icons.Filled.Science
        SessionType.SEMINAR -> Icons.Filled.Groups
        SessionType.OFFICE_HOURS -> Icons.Filled.Schedule
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onToggleExpand)
            .testTag("agenda_session_${session.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (hasConflict) 1.5.dp else 1.dp,
            color = if (hasConflict) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        imageVector = if (hasConflict) Icons.Filled.Warning else typeIcon,
                        contentDescription = type.label,
                        tint = badgeInk,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.courseCode,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "${TimetableFormatters.formatMinuteOfDay(session.startMinuteOfDay)} · ${session.roomCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                if (session.isLocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse details" else "Expand details",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${session.courseTitle} (${session.section})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TimetableFormatters.formatTimeRange(session.startMinuteOfDay, session.durationMinutes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = session.building,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.People,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${session.enrolledStudents}/${session.capacity}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onToggleLock,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("lock_toggle_${session.id}")
                            ) {
                                Icon(
                                    imageVector = if (session.isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = if (session.isLocked) "Unlock session" else "Lock session",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = BentoLime,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button, onClick = onEditClick)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit session",
                                        tint = BentoLimeInk,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BentoLimeInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun bentoColorsForType(type: SessionType): Pair<Color, Color> = when (type) {
    SessionType.LECTURE -> BentoLime to BentoLimeInk
    SessionType.LAB -> BentoLavender to BentoLavenderInk
    SessionType.SEMINAR -> BentoPink to BentoPinkInk
    SessionType.OFFICE_HOURS -> Color(0xFFD7ECFF) to Color(0xFF0A1D33)
}
