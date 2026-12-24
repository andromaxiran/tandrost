package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PersianFormatters
import com.example.model.EquipmentType
import com.example.model.FitnessGoal
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorkoutDay
import com.example.model.WorkoutExercise
import com.example.model.WorkoutPlan
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(
    profile: UserProfile,
    plans: List<WorkoutPlan>,
    aiWorkoutState: UiState<Unit?>,
    onGenerateAiPlan: (String) -> Unit,
    onUpdateExercise: (WorkoutPlan, Int, Int, WorkoutExercise) -> Unit,
    onAddExercise: (WorkoutPlan, Int, WorkoutExercise) -> Unit,
    onCompleteWorkout: (String, WorkoutDay, Int, Int) -> Unit
) {
    val activePlan = remember(plans) { plans.firstOrNull { it.active } ?: plans.firstOrNull() }
    var selectedDayIndex by remember(activePlan?.id) { mutableIntStateOf(0) }
    var focusNote by remember { mutableStateOf("") }
    var editingTarget by remember { mutableStateOf<Pair<Int, WorkoutExercise>?>(null) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var activeSessionDay by remember { mutableStateOf<WorkoutDay?>(null) }

    val safeDayIdx = if (activePlan != null && activePlan.days.isNotEmpty()) {
        selectedDayIndex.coerceIn(0, activePlan.days.lastIndex)
    } else 0
    val currentDay = activePlan?.days?.getOrNull(safeDayIdx)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // AI Workout Coach Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_workout_banner),
                        contentDescription = "مربی تمرین هوشمند",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Text(
                        text = "مربی تمرین هوشمند تندرست",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "بر اساس هدف (${FitnessGoal.fromRaw(profile.goal).titleFa})، تجهیزات (${EquipmentType.fromRaw(profile.equipment).titleFa}) و ${PersianFormatters.formatLong(profile.workoutDaysPerWeek)} روز در هفته",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = focusNote,
                        onValueChange = { focusNote = it },
                        label = { Text("درخواست ویژه (اختیاری، مثلاً تمرکز روی شکم و بالاتنه)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workout_focus_input")
                    )

                    Button(
                        onClick = { onGenerateAiPlan(focusNote) },
                        enabled = aiWorkoutState !is UiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("generate_ai_workout_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (aiWorkoutState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("در حال طراحی برنامه...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.ai_workout_generate))
                        }
                    }

                    if (aiWorkoutState is UiState.Error) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiWorkoutState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (activePlan == null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "هنوز برنامه تمرینی فعالی ندارید",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "روی دکمه بالا بزنید تا هوش مصنوعی در چند ثانیه برنامه اختصاصی شما را آماده کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(activePlan.title, style = MaterialTheme.typography.titleLarge)
                    if (activePlan.summary.isNotBlank()) {
                        Text(
                            text = activePlan.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activePlan.days.forEachIndexed { idx, day ->
                            FilterChip(
                                selected = safeDayIdx == idx,
                                onClick = { selectedDayIndex = idx },
                                label = { Text("روز ${PersianFormatters.formatInt(idx + 1)}") }
                            )
                        }
                    }
                }
            }

            if (currentDay != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(currentDay.dayTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${currentDay.focusArea} • ${PersianFormatters.formatLong(currentDay.estimatedMinutes)} دقیقه • ~${PersianFormatters.formatLong(currentDay.estimatedCalories)} kcal",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = { activeSessionDay = currentDay },
                                modifier = Modifier.testTag("start_workout_session_btn")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("شروع تمرین")
                            }
                        }
                    }
                }

                itemsIndexed(currentDay.exercises) { exIdx, ex ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(ex.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${ex.muscleGroup} • ${PersianFormatters.formatLong(ex.sets)} ست × ${PersianFormatters.toPersianDigits(ex.reps)} • استراحت ${PersianFormatters.formatLong(ex.restSeconds)} ثانیه",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (ex.notes.isNotBlank()) {
                                    Text(
                                        text = ex.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { editingTarget = exIdx to ex }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "ویرایش حرکت",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { showAddExerciseDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("افزودن حرکت دلخواه به این روز")
                    }
                }
            }
        }
    }

    if (editingTarget != null && activePlan != null) {
        val (exIdx, ex) = editingTarget!!
        ExerciseEditorDialog(
            initial = ex,
            title = "ویرایش حرکت تمرینی",
            onDismiss = { editingTarget = null },
            onSave = { updated ->
                onUpdateExercise(activePlan, safeDayIdx, exIdx, updated)
                editingTarget = null
            }
        )
    }

    if (showAddExerciseDialog && activePlan != null) {
        ExerciseEditorDialog(
            initial = WorkoutExercise(name = "", muscleGroup = "فول‌بادی", sets = 3L, reps = "12", restSeconds = 60L),
            title = "افزودن حرکت جدید",
            onDismiss = { showAddExerciseDialog = false },
            onSave = { created ->
                if (created.name.isNotBlank()) {
                    onAddExercise(activePlan, safeDayIdx, created)
                }
                showAddExerciseDialog = false
            }
        )
    }

    if (activeSessionDay != null && activePlan != null) {
        ActiveWorkoutSheet(
            planTitle = activePlan.title,
            day = activeSessionDay!!,
            onDismiss = { activeSessionDay = null },
            onFinishWorkout = { durationMin, completedCount ->
                onCompleteWorkout(activePlan.title, activeSessionDay!!, durationMin, completedCount)
                activeSessionDay = null
            }
        )
    }
}

@Composable
private fun ExerciseEditorDialog(
    initial: WorkoutExercise,
    title: String,
    onDismiss: () -> Unit,
    onSave: (WorkoutExercise) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var muscle by remember { mutableStateOf(initial.muscleGroup) }
    var setsText by remember { mutableStateOf(initial.sets.toString()) }
    var reps by remember { mutableStateOf(initial.reps) }
    var restText by remember { mutableStateOf(initial.restSeconds.toString()) }
    var notes by remember { mutableStateOf(initial.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام حرکت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = muscle,
                    onValueChange = { muscle = it },
                    label = { Text("عضله هدف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter(Char::isDigit).take(2) },
                        label = { Text("ست") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { reps = it.take(20) },
                        label = { Text("تکرار") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it.filter(Char::isDigit).take(3) },
                        label = { Text("استراحت (ث)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("نکته اجرایی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        name = name.trim().ifBlank { initial.name },
                        muscleGroup = muscle.trim().ifBlank { "عمومی" },
                        sets = (setsText.toLongOrNull() ?: 3L).coerceIn(1L, 12L),
                        reps = reps.trim().ifBlank { "12" },
                        restSeconds = (restText.toLongOrNull() ?: 60L).coerceIn(15L, 240L),
                        notes = notes.trim()
                    )
                )
            }) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveWorkoutSheet(
    planTitle: String,
    day: WorkoutDay,
    onDismiss: () -> Unit,
    onFinishWorkout: (Int, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val completedExercises = remember { mutableStateMapOf<Int, Boolean>() }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var restRemaining by remember { mutableIntStateOf(0) }
    var restRunning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    LaunchedEffect(restRunning, restRemaining) {
        if (restRunning && restRemaining > 0) {
            delay(1000L)
            restRemaining -= 1
            if (restRemaining == 0) {
                restRunning = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(day.dayTitle, style = MaterialTheme.typography.titleLarge)
                    Text(planTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${PersianFormatters.formatInt(elapsedSeconds / 60)}:${PersianFormatters.toPersianDigits("%02d".format(elapsedSeconds % 60))}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Built-in Rest Timer
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(
                            text = if (restRemaining > 0) {
                                "تایمر استراحت: ${PersianFormatters.formatInt(restRemaining)} ثانیه"
                            } else {
                                "تایمر استراحت بین ست‌ها"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(onClick = {
                            if (restRunning) {
                                restRunning = false
                            } else {
                                if (restRemaining <= 0) restRemaining = 60
                                restRunning = true
                            }
                        }) {
                            Icon(
                                imageVector = if (restRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalButton(onClick = {
                            restRemaining += 30
                            restRunning = true
                        }) {
                            Text("+۳۰ث")
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(day.exercises) { idx, ex ->
                    val checked = completedExercises[idx] == true
                    Surface(
                        onClick = {
                            val next = !checked
                            completedExercises[idx] = next
                            if (next) {
                                restRemaining = ex.restSeconds.toInt()
                                restRunning = true
                            }
                        },
                        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        completedExercises[idx] = it
                                        if (it) {
                                            restRemaining = ex.restSeconds.toInt()
                                            restRunning = true
                                        }
                                    }
                                )
                                Column {
                                    Text(ex.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${PersianFormatters.formatLong(ex.sets)} ست × ${PersianFormatters.toPersianDigits(ex.reps)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (checked) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val doneCount = completedExercises.values.count { it }
                    val minutes = (elapsedSeconds / 60).coerceAtLeast(day.estimatedMinutes.toInt().coerceAtMost(20))
                    onFinishWorkout(minutes, doneCount)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("finish_workout_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("پایان و ثبت تمرین در کارنامه امروز")
            }
        }
    }
}
