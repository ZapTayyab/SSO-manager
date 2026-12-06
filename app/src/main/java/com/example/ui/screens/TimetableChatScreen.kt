package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ChatAppliedChange
import com.example.domain.ChatMessage
import com.example.domain.ChatRole
import com.example.ui.theme.BentoLavender
import com.example.ui.theme.BentoLavenderInk
import com.example.ui.theme.BentoLime
import com.example.ui.theme.BentoLimeInk
import com.example.ui.theme.BentoPink
import com.example.ui.theme.BentoPinkInk
import com.example.ui.theme.BrandLogoNavy
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ChatSurfaceMode {
    HUB,
    ORB,
    THREAD
}

private data class BentoHistoryItem(
    val tag: String,
    val label: String,
    val prompt: String,
    val badgeColor: Color,
    val iconTint: Color,
    val icon: ImageVector
)

@Composable
fun TimetableChatScreen(
    uiState: MainUiState,
    isDarkMode: Boolean,
    onSendInstruction: (String) -> Unit,
    onClearHistory: () -> Unit,
    onUndoLastChange: () -> Unit,
    onViewTimetable: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var surfaceMode by rememberSaveable {
        mutableStateOf(if (uiState.chatMessages.isEmpty()) ChatSurfaceMode.HUB else ChatSurfaceMode.THREAD)
    }
    val listState = rememberLazyListState()
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.US) }

    val facultyName = uiState.activeFaculty?.fullName ?: "Faculty"
    val firstName = remember(facultyName) {
        val parts = facultyName.split(" ").filter { it.isNotBlank() }
        if (parts.size >= 2 && (parts[0].endsWith(".") || parts[0].equals("Dr", true) || parts[0].equals("Prof", true))) {
            "${parts[0]} ${parts[1]}"
        } else {
            parts.firstOrNull() ?: "Faculty"
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ai_buddy_online_dot")
    val onlineDotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "online_dot_alpha"
    )

    // Automatically enter THREAD when new messages arrive from HUB
    LaunchedEffect(uiState.chatMessages.size) {
        if (uiState.chatMessages.isNotEmpty() && surfaceMode == ChatSurfaceMode.HUB) {
            surfaceMode = ChatSurfaceMode.THREAD
        }
        val total = listState.layoutInfo.totalItemsCount
        if (total > 0 && surfaceMode == ChatSurfaceMode.THREAD) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val triggerPrompt: (String) -> Unit = { prompt ->
        val trimmed = prompt.trim()
        if (trimmed.isNotEmpty() && !uiState.isChatSending) {
            surfaceMode = ChatSurfaceMode.THREAD
            onSendInstruction(trimmed)
        }
    }

    val sendCurrent: () -> Unit = {
        val trimmed = inputText.trim()
        if (trimmed.isNotEmpty() && !uiState.isChatSending) {
            inputText = ""
            triggerPrompt(trimmed)
        }
    }

    val historyItems = remember(uiState.chatMessages, uiState.conflicts.size) {
        val recentUserPrompts = uiState.chatMessages
            .filter { it.role == ChatRole.USER }
            .takeLast(3)
            .reversed()
        if (recentUserPrompts.isNotEmpty()) {
            val palettes = listOf(
                Triple(BentoLime, BentoLimeInk, Icons.Filled.AutoFixHigh),
                Triple(BentoLavender, BentoLavenderInk, Icons.Filled.Forum),
                Triple(BentoPink, BentoPinkInk, Icons.Filled.CalendarMonth)
            )
            recentUserPrompts.mapIndexed { idx, msg ->
                val (bg, tint, icon) = palettes[idx % palettes.size]
                BentoHistoryItem(
                    tag = "chat_history_item_$idx",
                    label = msg.text,
                    prompt = msg.text,
                    badgeColor = bg,
                    iconTint = tint,
                    icon = icon
                )
            }
        } else {
            listOf(
                BentoHistoryItem(
                    tag = "prompt_remove_clashes_row",
                    label = if (uiState.conflicts.isNotEmpty()) {
                        "Fix all ${uiState.conflicts.size} clash(es) in my week automatically"
                    } else {
                        "Check my timetable for tight room transits"
                    },
                    prompt = "Remove all clashes and overlapping rooms from my current timetable while keeping locked classes unchanged.",
                    badgeColor = BentoLime,
                    iconTint = BentoLimeInk,
                    icon = Icons.Filled.AutoFixHigh
                ),
                BentoHistoryItem(
                    tag = "prompt_add_course_row",
                    label = "Add CS-410 Deep Learning Mon & Wed 10:30 AM",
                    prompt = "Add CS-410 Deep Learning lecture on Monday and Wednesday at 10:30 AM for 90 minutes in an available room.",
                    badgeColor = BentoLavender,
                    iconTint = BentoLavenderInk,
                    icon = Icons.Filled.Schedule
                ),
                BentoHistoryItem(
                    tag = "prompt_friday_free_row",
                    label = "Build a 5-course CS schedule with Friday free",
                    prompt = "Create a fresh, conflict-free 5-course computer science weekly timetable spread evenly across Monday to Thursday with Friday free.",
                    badgeColor = BentoPink,
                    iconTint = BentoPinkInk,
                    icon = Icons.Filled.CalendarMonth
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Subtle ambient lime top-left atmosphere (echoing the shared template)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            BentoLime.copy(alpha = if (isDarkMode) 0.14f else 0.16f),
                            Color.Transparent
                        ),
                        radius = 680f
                    )
                )
        )

        // Delicate concentric topographic contour lines in top-right corner
        TopographicContourOverlay(
            lineColor = if (isDarkMode) Color.White else BrandLogoNavy,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxWidth(0.75f)
                .height(210.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Template-inspired top status row with Electric Lime "AI Buddy" pill + Online dot + quick mode switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            if (surfaceMode != ChatSurfaceMode.HUB) {
                                surfaceMode = ChatSurfaceMode.HUB
                            } else {
                                onViewTimetable()
                            }
                        }
                        .testTag("chat_mode_back_button"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (surfaceMode != ChatSurfaceMode.HUB) {
                                Icons.Filled.GridView
                            } else {
                                Icons.AutoMirrored.Filled.ArrowBack
                            },
                            contentDescription = if (surfaceMode != ChatSurfaceMode.HUB) "Open AI Hub" else "Back to Timetable",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Centered Electric Lime "AI Buddy" pill + Online indicator
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BentoLime,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                surfaceMode = if (surfaceMode == ChatSurfaceMode.ORB) {
                                    if (uiState.chatMessages.isNotEmpty()) ChatSurfaceMode.THREAD else ChatSurfaceMode.HUB
                                } else {
                                    ChatSurfaceMode.ORB
                                }
                            }
                            .testTag("ai_buddy_pill")
                    ) {
                        Text(
                            text = "AI Buddy",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BentoLimeInk,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(onlineDotAlpha)
                                .clip(CircleShape)
                                .background(if (uiState.isGroqConfigured) BentoLime else MaterialTheme.colorScheme.error)
                        )
                        Text(
                            text = if (uiState.isGroqConfigured) "Online · Groq" else "Key needed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (uiState.chatMessages.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClearHistory)
                            .testTag("chat_clear_button"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = stringResource(R.string.chat_clear_content_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                surfaceMode = if (surfaceMode == ChatSurfaceMode.ORB) ChatSurfaceMode.HUB else ChatSurfaceMode.ORB
                            }
                            .testTag("chat_orb_toggle_button"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Toggle Orb View",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = surfaceMode,
                transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(160))) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "chat_surface_mode"
            ) { mode ->
                when (mode) {
                    ChatSurfaceMode.ORB -> {
                        OrbFocusView(
                            uiState = uiState,
                            onOpenHub = { surfaceMode = ChatSurfaceMode.HUB },
                            onOpenThread = { surfaceMode = ChatSurfaceMode.THREAD },
                            onQuickResolve = {
                                triggerPrompt("Remove all clashes and overlapping rooms from my current timetable while keeping locked classes unchanged.")
                            }
                        )
                    }

                    ChatSurfaceMode.HUB -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "hub_greeting") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Hi, $firstName",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "How may I help\nyou today?",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 31.sp,
                                            lineHeight = 37.sp,
                                            letterSpacing = (-0.6).sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }

                            item(key = "hub_context") {
                                LiveScheduleContextStrip(
                                    semesterName = uiState.selectedSemester?.name ?: "Active Term",
                                    sessionCount = uiState.sessions.size,
                                    conflictCount = uiState.conflicts.size,
                                    onViewTimetable = onViewTimetable
                                )
                            }

                            if (!uiState.isGroqConfigured) {
                                item(key = "hub_missing_key") {
                                    GroqKeySetupBanner()
                                }
                            }

                            // Asymmetric 3-card Bento Grid mirroring the second shared template
                            item(key = "hub_bento_grid") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(188.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Tall Left Electric Lime Card
                                    BentoActionCard(
                                        title = if (uiState.conflicts.isNotEmpty()) {
                                            "Remove\n${uiState.conflicts.size} Clash${if (uiState.conflicts.size == 1) "" else "es"}"
                                        } else {
                                            "Optimize\nTimetable"
                                        },
                                        containerColor = BentoLime,
                                        contentColor = BentoLimeInk,
                                        icon = Icons.Filled.AutoFixHigh,
                                        isTall = true,
                                        enabled = !uiState.isChatSending,
                                        onClick = {
                                            triggerPrompt("Remove all clashes and overlapping rooms from my current timetable while keeping locked classes unchanged.")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("prompt_remove_clashes")
                                    )

                                    // Right Column: Stacked Soft Lavender + Blush Pink Cards
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        BentoActionCard(
                                            title = "Create Timetable",
                                            containerColor = BentoLavender,
                                            contentColor = BentoLavenderInk,
                                            icon = Icons.Filled.CalendarMonth,
                                            isTall = false,
                                            enabled = !uiState.isChatSending,
                                            onClick = {
                                                triggerPrompt("Create a fresh, conflict-free 5-course computer science weekly timetable spread evenly across Monday to Thursday with Friday free.")
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .testTag("prompt_create_timetable")
                                        )
                                        BentoActionCard(
                                            title = "Morning Focus",
                                            containerColor = BentoPink,
                                            contentColor = BentoPinkInk,
                                            icon = Icons.Filled.WbSunny,
                                            isTall = false,
                                            enabled = !uiState.isChatSending,
                                            onClick = {
                                                triggerPrompt("Reorganize my unlocked classes to prioritize morning slots between 8:30 AM and 12:30 PM with zero conflicts.")
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .testTag("prompt_morning_focus")
                                        )
                                    }
                                }
                            }

                            // History / Quick Prompts Header
                            item(key = "hub_history_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (uiState.chatMessages.isNotEmpty()) "History" else "Quick Instructions",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = if (uiState.chatMessages.isNotEmpty()) "Open chat" else "View grid",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (uiState.chatMessages.isNotEmpty()) {
                                                    surfaceMode = ChatSurfaceMode.THREAD
                                                } else {
                                                    onViewTimetable()
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            items(historyItems, key = { it.tag }) { item ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable(
                                            enabled = !uiState.isChatSending,
                                            role = Role.Button,
                                            onClick = { triggerPrompt(item.prompt) }
                                        )
                                        .testTag(item.tag),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(item.badgeColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = null,
                                                tint = item.iconTint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.NorthEast,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            item(key = "hub_bottom_pad") { Spacer(modifier = Modifier.height(8.dp)) }
                        }
                    }

                    ChatSurfaceMode.THREAD -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "thread_context") {
                                LiveScheduleContextStrip(
                                    semesterName = uiState.selectedSemester?.name ?: "Active Term",
                                    sessionCount = uiState.sessions.size,
                                    conflictCount = uiState.conflicts.size,
                                    onViewTimetable = onViewTimetable
                                )
                            }

                            if (!uiState.isGroqConfigured) {
                                item(key = "thread_missing_key") {
                                    GroqKeySetupBanner()
                                }
                            }

                            items(uiState.chatMessages, key = { it.id }) { message ->
                                ChatMessageBubble(
                                    message = message,
                                    isDarkMode = isDarkMode,
                                    timeLabel = timeFormatter.format(Date(message.timestampMillis)),
                                    onUndo = onUndoLastChange,
                                    onViewTimetable = onViewTimetable
                                )
                            }

                            if (uiState.isChatSending) {
                                item(key = "chat_orb_typing") {
                                    OrbThinkingBubble()
                                }
                            }

                            item(key = "thread_bottom_pad") { Spacer(modifier = Modifier.height(6.dp)) }
                        }
                    }
                }
            }

            // Sleek floating pill composer with signature Electric Lime Send button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.chat_input_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            disabledBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendCurrent() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_instruction_input")
                    )

                    val canSend = inputText.isNotBlank() && !uiState.isChatSending
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(
                                enabled = canSend,
                                role = Role.Button,
                                onClick = sendCurrent
                            )
                            .testTag("chat_send_button"),
                        shape = CircleShape,
                        color = if (canSend) BentoLime else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.chat_send_content_desc),
                                tint = if (canSend) BentoLimeInk else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoActionCard(
    title: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector,
    isTall: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = if (isTall) 18.dp else 13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isTall) 38.dp else 30.dp)
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(if (isTall) 20.dp else 16.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Filled.NorthEast,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (isTall) 20.dp else 17.dp)
                )
            }

            Text(
                text = title,
                style = if (isTall) {
                    MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        lineHeight = 25.sp,
                        letterSpacing = (-0.4).sp
                    )
                } else {
                    MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        letterSpacing = (-0.1).sp
                    )
                },
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OrbFocusView(
    uiState: MainUiState,
    onOpenHub: () -> Unit,
    onOpenThread: () -> Unit,
    onQuickResolve: () -> Unit
) {
    val lastPrompt = uiState.chatMessages.lastOrNull { it.role == ChatRole.USER }?.text
        ?: if (uiState.conflicts.isNotEmpty()) {
            "Tap the lime button to remove all ${uiState.conflicts.size} clash(es) in one instruction"
        } else {
            "Type below to create a fresh weekly timetable or rebalance your teaching hours"
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        IridescentAiOrb(
            isActive = uiState.isChatSending,
            size = 210.dp
        )

        Text(
            text = lastPrompt,
            style = MaterialTheme.typography.titleLarge.copy(
                lineHeight = 28.sp,
                letterSpacing = (-0.2).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        // Centered template action dock (Hub icon | Large Electric Lime Auto-Fix | Close)
        Row(
            horizontalArrangement = Arrangement.spacedBy(26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenHub),
                shape = CircleShape,
                color = BentoLavender.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, BentoLavender.copy(alpha = 0.5f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.GridView,
                        contentDescription = "Open Bento Hub",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(BentoLime.copy(alpha = 0.14f))
                )
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(66.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !uiState.isChatSending, role = Role.Button, onClick = onQuickResolve)
                        .testTag("orb_quick_resolve_button"),
                    shape = CircleShape,
                    color = BentoLime,
                    shadowElevation = 8.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = "Auto-resolve clashes with Groq AI",
                            tint = BentoLimeInk,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = {
                        if (uiState.chatMessages.isNotEmpty()) onOpenThread() else onOpenHub()
                    }),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Exit Orb focus",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveScheduleContextStrip(
    semesterName: String,
    sessionCount: Int,
    conflictCount: Int,
    onViewTimetable: () -> Unit
) {
    val hasConflicts = conflictCount > 0
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onViewTimetable),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (hasConflicts) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (hasConflicts) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (hasConflicts) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "$semesterName · $sessionCount classes · " +
                        if (hasConflicts) "$conflictCount clash${if (conflictCount == 1) "" else "es"}" else "Conflict-free",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Grid ↗",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun GroqKeySetupBanner() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("groq_missing_key_banner"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, BentoLime.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(BentoLime),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = BentoLimeInk,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.chat_missing_key_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.chat_missing_key_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isDarkMode: Boolean,
    timeLabel: String,
    onUndo: () -> Unit,
    onViewTimetable: () -> Unit
) {
    val isUser = message.role == ChatRole.USER
    val userContainer = if (isDarkMode) BentoLime else BrandLogoNavy
    val userContent = if (isDarkMode) BentoLimeInk else Color.White

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.widthIn(max = 340.dp),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 20.dp,
                    bottomStart = if (isUser) 20.dp else 6.dp,
                    bottomEnd = if (isUser) 6.dp else 20.dp
                ),
                color = when {
                    isUser -> userContainer
                    message.isError -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surface
                },
                border = if (isUser) {
                    null
                } else {
                    BorderStroke(
                        1.dp,
                        if (message.isError) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                },
                shadowElevation = if (isUser) 2.dp else 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isUser) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (message.isError) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF070A12)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MiniBlinkingBotGlyph(size = 16.dp)
                                }
                            }
                            Text(
                                text = if (message.isError) "GROQ NOTICE" else "AI BUDDY · GROQ",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 0.9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (message.isError) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }

                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isUser && isDarkMode) FontWeight.Medium else FontWeight.Normal,
                        color = when {
                            isUser -> userContent
                            message.isError -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )

                    message.appliedChange?.let { change ->
                        AppliedChangeSummaryCard(
                            change = change,
                            onUndo = onUndo,
                            onViewTimetable = onViewTimetable
                        )
                    }
                }
            }
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun AppliedChangeSummaryCard(
    change: ChatAppliedChange,
    onUndo: () -> Unit,
    onViewTimetable: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_applied_change_card"),
        shape = RoundedCornerShape(16.dp),
        color = BentoLime.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, BentoLime.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = change.summaryTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "${change.affectedSessionCount} session(s) updated · Clashes: ${change.conflictsBefore} → ${change.conflictsAfter}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onViewTimetable,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BentoLime,
                        contentColor = BentoLimeInk
                    ),
                    modifier = Modifier.testTag("chat_view_timetable_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Timetable", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                if (change.canUndo) {
                    OutlinedButton(
                        onClick = onUndo,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("chat_undo_change_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Undo", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbThinkingBubble() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IridescentAiOrb(isActive = true, size = 34.dp)
            Text(
                text = "Groq AI Buddy is updating your timetable…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
