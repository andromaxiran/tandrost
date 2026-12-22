package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PersianFormatters
import com.example.data.IranianFoodCatalog
import com.example.model.FoodCatalogItem
import com.example.model.FoodEntry
import com.example.model.FoodSourceType
import com.example.model.MealType
import com.example.model.MicronutrientTarget
import com.example.model.NutritionCalculator
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.BurnCoral
import com.example.ui.theme.CarbsColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(
    profile: UserProfile,
    foodEntries: List<FoodEntry>,
    aiFoodState: UiState<FoodCatalogItem?>,
    onLogFood: (FoodCatalogItem, Double, MealType, FoodSourceType) -> Unit,
    onDeleteFoodEntry: (String) -> Unit,
    onEstimateFoodWithAi: (String) -> Unit,
    onResetAiEstimate: () -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }
    var targetMealForSheet by remember { mutableStateOf(MealType.LUNCH) }

    val micronutrients = remember(profile, foodEntries) {
        NutritionCalculator.computeMicronutrients(profile, foodEntries)
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    targetMealForSheet = MealType.LUNCH
                    showAddSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("fab_add_food")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "افزودن غذا")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedSubTab) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text("وعده‌های غذایی") }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text("ریزمغذی‌ها (کرونومتر)") }
                )
            }

            if (selectedSubTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(MealType.entries) { meal ->
                        val entriesForMeal = foodEntries.filter { it.mealType == meal.name }
                        val mealCalories = entriesForMeal.sumOf { it.calories }.roundToInt()

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(meal.titleFa, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${PersianFormatters.formatInt(mealCalories)} کیلوکالری",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            targetMealForSheet = meal
                                            showAddSheet = true
                                        },
                                        modifier = Modifier.testTag("add_food_${meal.name}")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("افزودن")
                                    }
                                }

                                if (entriesForMeal.isEmpty()) {
                                    Text(
                                        text = "هنوز غذایی در این وعده ثبت نشده است.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    entriesForMeal.forEach { entry ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = entry.foodName,
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = "${PersianFormatters.formatDecimal(entry.servings, 1)} × ${entry.servingLabel} • پروتئین ${PersianFormatters.formatDecimal(entry.proteinG, 0)}g • کربو ${PersianFormatters.formatDecimal(entry.carbsG, 0)}g",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "${PersianFormatters.formatInt(entry.calories.roundToInt())} kcal",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    IconButton(
                                                        onClick = { onDeleteFoodEntry(entry.id) }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = "حذف غذا",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(20.dp)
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
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "گزارش دقیق ویتامین‌ها و مواد معدنی دریافتی امروز بر اساس استاندارد تغذیه روزانه (DRI)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    items(micronutrients, key = { it.key }) { micro ->
                        MicronutrientRowCard(micro)
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddFoodBottomSheet(
            initialMeal = targetMealForSheet,
            aiFoodState = aiFoodState,
            onDismiss = {
                onResetAiEstimate()
                showAddSheet = false
            },
            onLogFood = { item, servings, meal, source ->
                onLogFood(item, servings, meal, source)
                onResetAiEstimate()
                showAddSheet = false
            },
            onEstimateFoodWithAi = onEstimateFoodWithAi
        )
    }
}

@Composable
private fun MicronutrientRowCard(micro: MicronutrientTarget) {
    val pct = PersianFormatters.formatPercent(micro.consumed, micro.target)
    val progress = (micro.consumed / micro.target.coerceAtLeast(0.1)).toFloat().coerceIn(0f, 1f)
    val barColor = when {
        micro.isUpperLimit && pct > 100 -> MaterialTheme.colorScheme.error
        micro.isUpperLimit -> MaterialTheme.colorScheme.secondary
        pct >= 75 -> MaterialTheme.colorScheme.primary
        pct >= 35 -> CarbsColor
        else -> BurnCoral
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(micro.nameFa, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${PersianFormatters.formatDecimal(micro.consumed, 1)} / ${PersianFormatters.formatDecimal(micro.target, 1)} ${micro.unitFa} (${PersianFormatters.formatInt(pct)}٪)",
                    style = MaterialTheme.typography.labelMedium,
                    color = barColor,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddFoodBottomSheet(
    initialMeal: MealType,
    aiFoodState: UiState<FoodCatalogItem?>,
    onDismiss: () -> Unit,
    onLogFood: (FoodCatalogItem, Double, MealType, FoodSourceType) -> Unit,
    onEstimateFoodWithAi: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMeal by remember { mutableStateOf(initialMeal) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("همه") }
    var selectedFood by remember { mutableStateOf<FoodCatalogItem?>(null) }
    var selectedSource by remember { mutableStateOf(FoodSourceType.CATALOG) }
    var servingsMultiplier by remember { mutableDoubleStateOf(1.0) }

    val categories = remember {
        listOf("همه") + IranianFoodCatalog.items.map { it.categoryFa }.distinct()
    }
    val filteredFoods = remember(searchQuery, selectedCategory) {
        IranianFoodCatalog.items.filter { item ->
            val matchCat = selectedCategory == "همه" || item.categoryFa == selectedCategory
            val matchQuery = searchQuery.isBlank() || item.nameFa.contains(searchQuery.trim(), ignoreCase = true)
            matchCat && matchQuery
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
            Text("افزودن ماده غذایی", style = MaterialTheme.typography.titleLarge)

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { meal ->
                    FilterChip(
                        selected = selectedMeal == meal,
                        onClick = { selectedMeal = meal },
                        label = { Text(meal.titleFa) }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("جستجوی غذا یا نوشتن غذای دلخواه (مثلاً باقالی‌پلو)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_search_input")
            )

            // AI Food Estimator Option
            if (searchQuery.trim().length >= 2) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "محاسبه کالری و ریزمغذی‌های «${searchQuery.trim()}»",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onEstimateFoodWithAi(searchQuery) },
                                enabled = aiFoodState !is UiState.Loading,
                                modifier = Modifier.testTag("ai_estimate_food_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.ai_food_estimate))
                            }
                        }

                        when (aiFoodState) {
                            is UiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("در حال تحلیل ارزش غذایی...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = aiFoodState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            is UiState.Success -> {
                                val est = aiFoodState.data
                                if (est != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(est.nameFa, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "${est.servingLabel} • ${PersianFormatters.formatInt(est.calories.roundToInt())} kcal • پروتئین ${PersianFormatters.formatDecimal(est.proteinG, 1)}g",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            Button(onClick = {
                                                selectedFood = est
                                                selectedSource = FoodSourceType.AI_ESTIMATE
                                                servingsMultiplier = 1.0
                                            }) {
                                                Text("انتخاب")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedFood != null) {
                val food = selectedFood!!
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(food.nameFa, style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { selectedFood = null }) {
                                Text("تغییر")
                            }
                        }
                        Text(
                            text = "واحد: ${food.servingLabel} • ${PersianFormatters.formatInt((food.calories * servingsMultiplier).roundToInt())} کالری",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.5, 1.0, 1.5, 2.0).forEach { mult ->
                                FilterChip(
                                    selected = servingsMultiplier == mult,
                                    onClick = { servingsMultiplier = mult },
                                    label = { Text("${PersianFormatters.formatDecimal(mult, 1)}×") }
                                )
                            }
                        }
                        Button(
                            onClick = { onLogFood(food, servingsMultiplier, selectedMeal, selectedSource) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_log_food_btn")
                        ) {
                            Text("ثبت در ${selectedMeal.titleFa}")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredFoods, key = { it.id }) { item ->
                        Surface(
                            onClick = {
                                selectedFood = item
                                selectedSource = FoodSourceType.CATALOG
                                servingsMultiplier = 1.0
                            },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.nameFa, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${item.servingLabel} • پروتئین ${PersianFormatters.formatDecimal(item.proteinG, 0)}g",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${PersianFormatters.formatInt(item.calories.roundToInt())} kcal",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
