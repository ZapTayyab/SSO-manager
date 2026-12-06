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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode
import com.example.domain.TimetableFormatters
import com.example.ui.theme.BentoLavender
import com.example.ui.theme.BentoLavenderInk
import com.example.ui.theme.BentoLime
import com.example.ui.theme.BentoLimeInk
import com.example.ui.theme.BentoPink
import com.example.ui.theme.BentoPinkInk
import com.example.ui.viewmodel.MainUiState
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    uiState: MainUiState,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSavePreferences: (
        maxWeeklyHours: Int,
        preferredStartHour: Int,
        preferredEndHour: Int,
        avoidBackToBackBuildings: Boolean,
        preferMorningLectures: Boolean
    ) -> Unit,
    onSaveAndReoptimize: (
        maxWeeklyHours: Int,
        preferredStartHour: Int,
        preferredEndHour: Int,
        avoidBackToBackBuildings: Boolean,
        preferMorningLectures: Boolean
    ) -> Unit,
    onSignOut: (clearSavedCredentials: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val faculty = uiState.activeFaculty ?: return

    var maxHours by remember(faculty) { mutableFloatStateOf(faculty.maxWeeklyHours.toFloat()) }
    var startHour by remember(faculty) { mutableFloatStateOf(faculty.preferredStartHour.toFloat()) }
    var endHour by remember(faculty) { mutableFloatStateOf(faculty.preferredEndHour.toFloat()) }
    var avoidBuildings by remember(faculty) { mutableStateOf(faculty.avoidBackToBackBuildings) }
    var preferMorning by remember(faculty) { mutableStateOf(faculty.preferMorningLectures) }

    // Progressive disclosure: hide details & sliders until the user clicks a row
    var showIdentityDetails by rememberSaveable { mutableStateOf(false) }
    var showThemeModes by rememberSaveable { mutableStateOf(false) }
    var showRules by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tap-to-expand Faculty Identity card
        item(key = "faculty_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button) { showIdentityDetails = !showIdentityDetails },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(BentoLime),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = faculty.fullName
                                    .split(" ")
                                    .takeLast(2)
                                    .joinToString("") { it.take(1) },
                                style = MaterialTheme.typography.titleMedium,
                                color = BentoLimeInk,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = faculty.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = "SSO Verified",
                                    tint = BentoLime,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = faculty.department,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (showIdentityDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showIdentityDetails) "Hide details" else "Show details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = showIdentityDetails,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${faculty.academicTitle} · ${faculty.ssoId}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = faculty.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (uiState.savedCredential != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = BentoPink
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DataObject,
                                            contentDescription = null,
                                            tint = BentoPinkInk,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "JSON credentials saved",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = BentoPinkInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Appearance pill row — inline switch, tap to expand Light/Dark/System chips
        item(key = "appearance_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button) { showThemeModes = !showThemeModes },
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(BentoLavender),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                    contentDescription = null,
                                    tint = BentoLavenderInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Appearance",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = uiState.themeMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { onToggleTheme() },
                            modifier = Modifier.testTag("profile_dark_mode_switch")
                        )
                    }

                    AnimatedVisibility(
                        visible = showThemeModes,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = uiState.themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                    modifier = Modifier.weight(1f),
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scheduling Rules pill row — collapsed by default, tap to reveal sliders & toggles
        item(key = "constraints_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button) { showRules = !showRules }
                    .testTag("toggle_rules_row"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(BentoPink),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = BentoPinkInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Scheduling Rules",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${maxHours.roundToInt()}h max · ${TimetableFormatters.formatHourShort(startHour.roundToInt())}–${TimetableFormatters.formatHourShort(endHour.roundToInt())}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showRules) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showRules) "Hide rules" else "Edit rules",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = showRules,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Weekly Target", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "${maxHours.roundToInt()}h",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = maxHours,
                                    onValueChange = { maxHours = it },
                                    valueRange = 8f..20f,
                                    steps = 11
                                )
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Earliest Start", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        TimetableFormatters.formatHourShort(startHour.roundToInt()),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = startHour,
                                    onValueChange = { startHour = it },
                                    valueRange = 7f..12f,
                                    steps = 4
                                )
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Latest Finish", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        TimetableFormatters.formatHourShort(endHour.roundToInt()),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = endHour,
                                    onValueChange = { endHour = it },
                                    valueRange = 15f..20f,
                                    steps = 4
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Avoid Building Rush", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = avoidBuildings, onCheckedChange = { avoidBuildings = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Morning Lectures", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = preferMorning, onCheckedChange = { preferMorning = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSavePreferences(
                                            maxHours.roundToInt(),
                                            startHour.roundToInt(),
                                            endHour.roundToInt(),
                                            avoidBuildings,
                                            preferMorning
                                        )
                                        showRules = false
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("save_preferences_button")
                                ) {
                                    Text("Save")
                                }
                                Button(
                                    onClick = {
                                        onSaveAndReoptimize(
                                            maxHours.roundToInt(),
                                            startHour.roundToInt(),
                                            endHour.roundToInt(),
                                            avoidBuildings,
                                            preferMorning
                                        )
                                        showRules = false
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BentoLime,
                                        contentColor = BentoLimeInk
                                    ),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("save_reoptimize_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoFixHigh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apply", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "sign_out_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSignOut(false) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sso_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out")
                }
                OutlinedButton(
                    onClick = { onSignOut(true) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sso_clear_json_sign_out_button")
                ) {
                    Text("Clear & Exit")
                }
            }
        }

        item(key = "profile_bottom_spacer") { Spacer(modifier = Modifier.height(104.dp)) }
    }
}
